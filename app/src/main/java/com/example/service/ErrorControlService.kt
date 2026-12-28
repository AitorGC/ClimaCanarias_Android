package com.example.service

import android.content.Context
import android.content.SharedPreferences
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.util.Log
import com.example.BuildConfig
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONException
import retrofit2.HttpException
import java.io.IOException
import java.io.PrintWriter
import java.io.StringWriter
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

enum class ErrorSeverity(val label: String) {
    APP_CRASH("CIERRE INESPERADO"),
    CRITICAL_DATA_ERROR("ERROR CRÍTICO DE DATOS"),
    CRITICAL_NETWORK_ERROR("ERROR CRÍTICO DE RED")
}

data class BreadcrumbEntry(
    val timestamp: String,
    val category: String,
    val message: String
)

@JsonClass(generateAdapter = true)
data class CriticalErrorReport(
    val id: String,
    val signature: String,
    val severity: ErrorSeverity,
    val source: String,
    val userSummary: String,
    val exceptionClass: String,
    val exceptionMessage: String,
    val stackTrace: String,
    val timestampFormatted: String,
    val appVersionName: String,
    val appVersionCode: Int,
    val deviceInfo: String,
    val activeContext: String,
    val breadcrumbs: List<String>
) {
    fun formatForSharing(userNote: String = ""): String {
        return buildReportText(userNote = userNote, maxStackChars = Int.MAX_VALUE)
    }

    fun formatForEmailIntent(userNote: String = ""): String {
        // Keep payload well below Android Binder limits (~15 KB) when launching external email apps
        return buildReportText(userNote = userNote, maxStackChars = 8500)
    }

    fun emailSubject(): String {
        return "[ClimaCanarias v$appVersionName ($appVersionCode)] ${severity.label}: $exceptionClass"
    }

    private fun buildReportText(userNote: String, maxStackChars: Int): String {
        val sb = StringBuilder()
        sb.appendLine("=== INFORME DE ERROR · CLIMACANARIAS ===")
        sb.appendLine("ID: $id")
        sb.appendLine("Fecha: $timestampFormatted")
        sb.appendLine("Tipo: ${severity.label}")
        sb.appendLine("Origen: $source")
        sb.appendLine("Versión App: $appVersionName (Build $appVersionCode)")
        sb.appendLine("Dispositivo: $deviceInfo")
        if (activeContext.isNotBlank()) {
            sb.appendLine("Contexto Activo: $activeContext")
        }
        if (userNote.isNotBlank()) {
            sb.appendLine()
            sb.appendLine("--- COMENTARIO DEL USUARIO ---")
            sb.appendLine(userNote.trim())
        }
        sb.appendLine()
        sb.appendLine("--- RESUMEN ---")
        sb.appendLine(userSummary)
        sb.appendLine("Excepción: $exceptionClass: $exceptionMessage")
        if (breadcrumbs.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine("--- ÚLTIMAS ACCIONES (BREADCRUMBS) ---")
            breadcrumbs.forEach { sb.appendLine("• $it") }
        }
        sb.appendLine()
        sb.appendLine("--- STACK TRACE ---")
        val safeStack = if (stackTrace.length > maxStackChars) {
            stackTrace.take(maxStackChars) + "\n... [Traza recortada por límite de correo; usa 'Copiar informe' para verla completa]"
        } else {
            stackTrace
        }
        sb.appendLine(safeStack)
        sb.appendLine("==========================================")
        return sb.toString()
    }
}

/**
 * Servicio centralizado de control de errores graves y cierres inesperados.
 * Captura excepciones no controladas (JVM) y fallos críticos en red/datos,
 * sanitizando secretos antes de exponer o persistir el diagnóstico.
 */
object ErrorControlService {

    private const val TAG = "ErrorControlService"
    private const val PREFS_NAME = "clima_error_control_prefs"
    private const val KEY_PENDING_CRASH_JSON = "pending_crash_report_json"
    private const val MAX_BREADCRUMBS = 25
    private const val COOLDOWN_MS = 5 * 60 * 1000L // 5 minutos por firma de error

    const val DEFAULT_SUPPORT_EMAIL = "AitoR.GC89@gmail.com"

    @Volatile
    private var appContext: Context? = null
    @Volatile
    private var prefs: SharedPreferences? = null
    @Volatile
    private var isInitialized = false
    @Volatile
    private var previousUncaughtHandler: Thread.UncaughtExceptionHandler? = null
    @Volatile
    private var activeContextDescription: String = "Inicio"

    private val breadcrumbsLock = Any()
    private val breadcrumbs = ArrayDeque<BreadcrumbEntry>(MAX_BREADCRUMBS)
    private val cooldownMap = ConcurrentHashMap<String, Long>()

    private val _activeErrorReport = MutableStateFlow<CriticalErrorReport?>(null)
    val activeErrorReport: StateFlow<CriticalErrorReport?> = _activeErrorReport.asStateFlow()

    fun init(context: Context) {
        val applicationCtx = context.applicationContext ?: context
        appContext = applicationCtx
        val sharedPreferences = applicationCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = sharedPreferences

        if (!isInitialized) {
            synchronized(this) {
                if (!isInitialized) {
                    loadPendingCrashIfAny(sharedPreferences)
                    installUncaughtExceptionHandler()
                    isInitialized = true
                    recordBreadcrumb("STATE", "Servicio de control de errores inicializado (v${BuildConfig.VERSION_NAME})")
                }
            }
        }
    }

    private fun installUncaughtExceptionHandler() {
        val currentDefault = Thread.getDefaultUncaughtExceptionHandler()
        // Prevent double-wrapping if already installed
        if (currentDefault is ClimaUncaughtExceptionHandler) return
        previousUncaughtHandler = currentDefault
        Thread.setDefaultUncaughtExceptionHandler(ClimaUncaughtExceptionHandler())
    }

    private class ClimaUncaughtExceptionHandler : Thread.UncaughtExceptionHandler {
        override fun uncaughtException(thread: Thread, throwable: Throwable) {
            try {
                val report = buildReport(
                    source = "Hilo '${thread.name}'",
                    throwable = throwable,
                    severity = ErrorSeverity.APP_CRASH,
                    userFriendlyMessage = "La aplicación sufrió un cierre inesperado en la sesión anterior. Puedes enviar los datos técnicos para resolver el problema."
                )
                persistPendingCrashSync(report)
            } catch (internalErr: Throwable) {
                safeLogE("Failed to persist crash report", internalErr)
            } finally {
                previousUncaughtHandler?.uncaughtException(thread, throwable)
            }
        }
    }

    fun recordBreadcrumb(category: String, message: String) {
        val sanitizedMsg = sanitizeText(message).take(240)
        val time = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        synchronized(breadcrumbsLock) {
            if (breadcrumbs.size >= MAX_BREADCRUMBS) {
                breadcrumbs.removeFirst()
            }
            breadcrumbs.addLast(BreadcrumbEntry(time, category.uppercase(Locale.ROOT), sanitizedMsg))
        }
    }

    fun updateActiveContext(description: String) {
        activeContextDescription = sanitizeText(description).take(200)
    }

    fun getBreadcrumbsSnapshot(): List<String> {
        synchronized(breadcrumbsLock) {
            return breadcrumbs.map { "[${it.timestamp}] [${it.category}] ${it.message}" }
        }
    }

    /**
     * Evalúa y notifica un error capturado en repositorios, ViewModel o UI.
     * Filtra cancelaciones normales de corrutinas, errores offline esperados y aplica cooldown.
     */
    fun reportCriticalError(
        source: String,
        throwable: Throwable,
        userFriendlyMessage: String? = null,
        explicitSeverity: ErrorSeverity? = null,
        nowMs: Long = System.currentTimeMillis()
    ) {
        if (throwable is CancellationException) return

        val classifiedSeverity = explicitSeverity ?: classifyThrowable(throwable)
        recordBreadcrumb("ERROR", "$source: ${throwable.javaClass.simpleName} - ${throwable.message ?: "sin detalle"}")

        // Avoid popping up modal for routine offline/transient socket issues when device has no connectivity
        if (!shouldTriggerModal(throwable, appContext)) {
            safeLogW("Suppressed modal for transient/offline error from $source: ${throwable.message}")
            return
        }

        val report = buildReport(
            source = source,
            throwable = throwable,
            severity = classifiedSeverity,
            userFriendlyMessage = userFriendlyMessage ?: buildFriendlyMessage(source, classifiedSeverity),
            nowMs = nowMs
        )

        val lastShown = cooldownMap[report.signature]
        if (lastShown != null && (nowMs - lastShown) < COOLDOWN_MS) {
            safeLogD("Skipping duplicate error modal for signature=${report.signature} (cooldown active)")
            return
        }

        // Do not overwrite an unacknowledged APP_CRASH with a secondary network error
        val current = _activeErrorReport.value
        if (current != null && current.severity == ErrorSeverity.APP_CRASH) {
            return
        }

        cooldownMap[report.signature] = nowMs
        _activeErrorReport.value = report
    }

    fun dismissCurrentError() {
        _activeErrorReport.value = null
        prefs?.edit()?.remove(KEY_PENDING_CRASH_JSON)?.apply()
    }

    internal fun shouldTriggerModal(throwable: Throwable, context: Context?): Boolean {
        if (throwable is CancellationException) return false

        val root = unwrapRootCause(throwable)
        if (root is HttpException && root.code() == 429) {
            return false
        }
        val isConnectivityError = root is UnknownHostException ||
                root is ConnectException ||
                root is SocketTimeoutException ||
                (root is IOException && root.message?.contains("Unable to resolve host", ignoreCase = true) == true)

        if (isConnectivityError) {
            // If offline, never interrupt user with a bug modal
            if (context != null && !isNetworkAvailable(context)) {
                return false
            }
            // Even if online, a single transient timeout shouldn't look like a crash unless critical
            if (root is SocketTimeoutException || root is UnknownHostException) {
                return false
            }
        }
        return true
    }

    internal fun classifyThrowable(throwable: Throwable): ErrorSeverity {
        val root = unwrapRootCause(throwable)
        return when {
            root is HttpException || root is IOException -> ErrorSeverity.CRITICAL_NETWORK_ERROR
            root is JSONException || root.javaClass.name.contains("Json", ignoreCase = true) ||
                root.javaClass.name.contains("Serialization", ignoreCase = true) -> ErrorSeverity.CRITICAL_DATA_ERROR
            else -> ErrorSeverity.CRITICAL_DATA_ERROR
        }
    }

    private fun buildFriendlyMessage(source: String, severity: ErrorSeverity): String {
        return when (severity) {
            ErrorSeverity.APP_CRASH ->
                "Se produjo un cierre inesperado en la aplicación. Envía este informe para que podamos solucionarlo."
            ErrorSeverity.CRITICAL_NETWORK_ERROR ->
                "Se ha producido un fallo grave al conectar o procesar la respuesta del servicio ($source)."
            ErrorSeverity.CRITICAL_DATA_ERROR ->
                "Se ha detectado un error grave al procesar los datos en $source. Puedes enviar el diagnóstico para corregirlo."
        }
    }

    internal fun buildReport(
        source: String,
        throwable: Throwable,
        severity: ErrorSeverity,
        userFriendlyMessage: String,
        nowMs: Long = System.currentTimeMillis()
    ): CriticalErrorReport {
        val sw = StringWriter()
        throwable.printStackTrace(PrintWriter(sw))
        val sanitizedStack = sanitizeText(sw.toString())
        val sanitizedMessage = sanitizeText(throwable.message ?: "Sin mensaje descriptivo")
        val exceptionClass = throwable.javaClass.simpleName.ifBlank { throwable.javaClass.name }

        val firstAppFrame = throwable.stackTrace
            .firstOrNull { it.className.startsWith("com.example") }
            ?.let { "${it.className}:${it.lineNumber}" }
            ?: throwable.stackTrace.firstOrNull()?.let { "${it.className}:${it.lineNumber}" }
            ?: source

        val signature = "${severity.name}|$exceptionClass|$firstAppFrame"
        val formattedTime = SimpleDateFormat("dd/MM/yyyy HH:mm:ss z", Locale.forLanguageTag("es-ES")).format(Date(nowMs))

        return CriticalErrorReport(
            id = UUID.randomUUID().toString().take(8).uppercase(Locale.ROOT),
            signature = signature,
            severity = severity,
            source = sanitizeText(source),
            userSummary = userFriendlyMessage,
            exceptionClass = exceptionClass,
            exceptionMessage = sanitizedMessage,
            stackTrace = sanitizedStack,
            timestampFormatted = formattedTime,
            appVersionName = runCatching { BuildConfig.VERSION_NAME }.getOrDefault("4.2.1"),
            appVersionCode = runCatching { BuildConfig.VERSION_CODE }.getOrDefault(52),
            deviceInfo = collectDeviceInfo(),
            activeContext = activeContextDescription,
            breadcrumbs = getBreadcrumbsSnapshot()
        )
    }

    private fun collectDeviceInfo(): String {
        val manufacturer = Build.MANUFACTURER ?: "Desconocido"
        val model = Build.MODEL ?: "Desconocido"
        val release = Build.VERSION.RELEASE ?: "?"
        val sdk = Build.VERSION.SDK_INT
        val locale = Locale.getDefault().toLanguageTag()
        return "$manufacturer $model · Android $release (API $sdk) · $locale"
    }

    /**
     * Enmascara tokens JWT (como claves AEMET), parámetros api_key/token/password
     * y cabeceras Authorization antes de almacenar o compartir cualquier texto diagnóstico.
     */
    internal fun sanitizeText(input: String): String {
        if (input.isEmpty()) return input
        var out = input
        // Mask JWT tokens (eyJ... . ... . ...)
        out = out.replace(Regex("eyJ[A-Za-z0-9_-]{8,}\\.[A-Za-z0-9_-]{8,}\\.[A-Za-z0-9_-]{6,}"), "[REDACTED_JWT]")
        // Mask query parameters like api_key=..., apikey=..., token=..., key=..., secret=...
        out = out.replace(Regex("(?i)(api_?key|access_?token|auth_?token|token|secret|password|key)=([^&\\s\"']+)")) { match ->
            "${match.groupValues[1]}=[REDACTED]"
        }
        // Mask Bearer headers
        out = out.replace(Regex("(?i)(Authorization\\s*:\\s*Bearer\\s+)([^\\s\"']+)")) { match ->
            "${match.groupValues[1]}[REDACTED]"
        }
        return out
    }

    private fun unwrapRootCause(throwable: Throwable): Throwable {
        var current: Throwable = throwable
        var depth = 0
        while (depth < 10) {
            val next = current.cause ?: break
            if (next === current) break
            current = next
            depth++
        }
        return current
    }

    private fun isNetworkAvailable(context: Context): Boolean {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
            val network = cm.activeNetwork ?: return false
            val capabilities = cm.getNetworkCapabilities(network) ?: return false
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Exception) {
            true
        }
    }

    private fun persistPendingCrashSync(report: CriticalErrorReport) {
        val sp = prefs ?: return
        val json = serializeReportToJson(report)
        // commit() is intentionally synchronous here because the process is terminating
        sp.edit().putString(KEY_PENDING_CRASH_JSON, json).commit()
    }

    private fun loadPendingCrashIfAny(sharedPreferences: SharedPreferences) {
        val raw = sharedPreferences.getString(KEY_PENDING_CRASH_JSON, null) ?: return
        val parsed = deserializeReportFromJson(raw)
        if (parsed != null) {
            _activeErrorReport.value = parsed
        } else {
            sharedPreferences.edit().remove(KEY_PENDING_CRASH_JSON).apply()
        }
    }

    private val reportAdapter by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
            .adapter(CriticalErrorReport::class.java)
    }

    internal fun serializeReportToJson(report: CriticalErrorReport): String {
        return reportAdapter.toJson(report)
    }

    internal fun deserializeReportFromJson(json: String): CriticalErrorReport? {
        return try {
            reportAdapter.fromJson(json)
        } catch (e: Exception) {
            safeLogE("Failed to deserialize pending crash report", e)
            null
        }
    }

    private fun safeLogD(message: String) {
        runCatching { Log.d(TAG, message) }
    }

    private fun safeLogW(message: String) {
        runCatching { Log.w(TAG, message) }
    }

    private fun safeLogE(message: String, throwable: Throwable) {
        runCatching { Log.e(TAG, message, throwable) }
    }

    internal fun resetForTesting() {
        synchronized(breadcrumbsLock) {
            breadcrumbs.clear()
        }
        cooldownMap.clear()
        _activeErrorReport.value = null
        activeContextDescription = "Inicio"
    }
}
