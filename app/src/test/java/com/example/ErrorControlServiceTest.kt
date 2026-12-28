package com.example

import com.example.service.ErrorControlService
import com.example.service.ErrorSeverity
import kotlinx.coroutines.CancellationException
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.json.JSONException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class ErrorControlServiceTest {

    @Before
    fun setUp() {
        ErrorControlService.resetForTesting()
    }

    @Test
    fun sanitizeTextRedactsJwtApiKeyTokenAndBearerHeaders() {
        val jwt = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiIxMjM0NTY3ODkwIn0.dozjgNryP4J3jVmNHl0w5N_XgL0n3I9PlFUP0THsR8U"
        val raw = "GET https://opendata.aemet.es/api?api_key=SECRET123&token=TOK456 Authorization: Bearer mySecretBearerToken jwt=$jwt"

        val sanitized = ErrorControlService.sanitizeText(raw)

        assertFalse(sanitized.contains("SECRET123"))
        assertFalse(sanitized.contains("TOK456"))
        assertFalse(sanitized.contains("mySecretBearerToken"))
        assertFalse(sanitized.contains("dozjgNryP4J3jVmNHl0w5N_XgL0n3I9PlFUP0THsR8U"))
        assertTrue(sanitized.contains("api_key=[REDACTED]"))
        assertTrue(sanitized.contains("token=[REDACTED]"))
        assertTrue(sanitized.contains("Authorization: Bearer [REDACTED]"))
        assertTrue(sanitized.contains("[REDACTED_JWT]"))
    }

    @Test
    fun breadcrumbsKeepMax25EntriesFifo() {
        for (i in 1..30) {
            ErrorControlService.recordBreadcrumb("user", "Acción #$i")
        }

        val snapshot = ErrorControlService.getBreadcrumbsSnapshot()
        assertEquals(25, snapshot.size)
        assertFalse(snapshot.any { it.endsWith("Acción #5") })
        assertTrue(snapshot.first().contains("[USER] Acción #6"))
        assertTrue(snapshot.last().contains("[USER] Acción #30"))
    }

    @Test
    fun transientAndOfflineExceptionsAreSuppressedWhileCriticalErrorsTriggerModal() {
        val http429 = HttpException(
            Response.error<String>(429, "Too Many Requests".toResponseBody("text/plain".toMediaType()))
        )
        val http500 = HttpException(
            Response.error<String>(500, "Internal Server Error".toResponseBody("text/plain".toMediaType()))
        )

        assertFalse(ErrorControlService.shouldTriggerModal(CancellationException("cancelled"), null))
        assertFalse(ErrorControlService.shouldTriggerModal(SocketTimeoutException("timeout"), null))
        assertFalse(ErrorControlService.shouldTriggerModal(UnknownHostException("offline"), null))
        assertFalse(ErrorControlService.shouldTriggerModal(http429, null))

        assertTrue(ErrorControlService.shouldTriggerModal(http500, null))
        assertTrue(ErrorControlService.shouldTriggerModal(JSONException("Malformed JSON"), null))
        assertTrue(ErrorControlService.shouldTriggerModal(IllegalStateException("Unexpected null"), null))

        assertEquals(ErrorSeverity.CRITICAL_NETWORK_ERROR, ErrorControlService.classifyThrowable(http500))
        assertEquals(ErrorSeverity.CRITICAL_DATA_ERROR, ErrorControlService.classifyThrowable(JSONException("bad")))
    }

    @Test
    fun cooldownDeduplicatesSameSignatureWithinFiveMinutes() {
        val baseTime = 1_700_000_000_000L
        val err1 = IllegalStateException("Parse failure 1")
        val err2 = IllegalStateException("Parse failure 2")

        ErrorControlService.reportCriticalError(
            source = "WeatherRepository",
            throwable = err1,
            nowMs = baseTime
        )
        val firstReport = ErrorControlService.activeErrorReport.value
        assertNotNull(firstReport)

        ErrorControlService.dismissCurrentError()
        assertNull(ErrorControlService.activeErrorReport.value)

        // Misma firma dentro de 5 minutos
        ErrorControlService.reportCriticalError(
            source = "WeatherRepository",
            throwable = err1,
            nowMs = baseTime + 60_000L
        )
        assertNull("Error repetido dentro del cooldown no debe reabrir modal", ErrorControlService.activeErrorReport.value)

        // Después de >5 minutos debe volver a mostrarse
        ErrorControlService.reportCriticalError(
            source = "WeatherRepository",
            throwable = err1,
            nowMs = baseTime + 6 * 60_000L
        )
        assertNotNull("Pasado el cooldown debe mostrarse de nuevo", ErrorControlService.activeErrorReport.value)

        // Error en otra línea tiene distinta firma y no es bloqueado por el cooldown anterior
        ErrorControlService.dismissCurrentError()
        ErrorControlService.reportCriticalError(
            source = "WeatherRepository",
            throwable = err2,
            nowMs = baseTime + 6 * 60_000L + 1000L
        )
        assertNotNull(ErrorControlService.activeErrorReport.value)
    }

    @Test
    fun jsonRoundTripAndAppCrashPrecedenceWorkCorrectly() {
        ErrorControlService.updateActiveContext("Pantalla Principal · Santa Cruz")
        ErrorControlService.recordBreadcrumb("API", "Descargando avisos AEMET")

        val crash = ErrorControlService.buildReport(
            source = "Hilo 'main'",
            throwable = RuntimeException("Crash fatal"),
            severity = ErrorSeverity.APP_CRASH,
            userFriendlyMessage = "Cierre inesperado"
        )
        val json = ErrorControlService.serializeReportToJson(crash)
        val loaded = ErrorControlService.deserializeReportFromJson(json)
        assertNotNull(loaded)
        assertEquals(ErrorSeverity.APP_CRASH, loaded!!.severity)
        assertEquals(crash.id, loaded.id)
        assertEquals(crash.signature, loaded.signature)
        assertEquals(crash.breadcrumbs, loaded.breadcrumbs)
        assertEquals("Pantalla Principal · Santa Cruz", loaded.activeContext)

        // Simular reporte activo de tipo APP_CRASH
        ErrorControlService.reportCriticalError(
            source = "CrashTest",
            throwable = RuntimeException("Crash fatal"),
            explicitSeverity = ErrorSeverity.APP_CRASH,
            nowMs = 1_700_000_000_000L
        )
        assertEquals(ErrorSeverity.APP_CRASH, ErrorControlService.activeErrorReport.value?.severity)

        // Un error secundario de datos/red no debe sobrescribir el APP_CRASH activo
        ErrorControlService.reportCriticalError(
            source = "WeatherRepository",
            throwable = JSONException("Secondary failure"),
            explicitSeverity = ErrorSeverity.CRITICAL_DATA_ERROR,
            nowMs = 1_700_000_010_000L
        )
        assertEquals(ErrorSeverity.APP_CRASH, ErrorControlService.activeErrorReport.value?.severity)
    }

    @Test
    fun formatForSharingAndEmailIntentRespectSizeLimitAndContainUserNote() {
        ErrorControlService.updateActiveContext("Pantalla Principal · Las Palmas de Gran Canaria")
        ErrorControlService.recordBreadcrumb("NAV", "Cambio a pestaña 'Avisos'")

        val hugeStack = "at com.example.Test.method(Test.kt:1)\n".repeat(400) // > 14,000 chars
        val baseReport = ErrorControlService.buildReport(
            source = "AemetApi",
            throwable = IllegalArgumentException("Respuesta corrupta"),
            severity = ErrorSeverity.CRITICAL_DATA_ERROR,
            userFriendlyMessage = "No se pudo leer la respuesta"
        ).copy(stackTrace = hugeStack)

        val fullText = baseReport.formatForSharing(userNote = "Ocurrió al recargar")
        val emailText = baseReport.formatForEmailIntent(userNote = "Ocurrió al recargar")
        val subject = baseReport.emailSubject()

        assertTrue(subject.contains("ClimaCanarias"))
        assertTrue(subject.contains("ERROR CRÍTICO DE DATOS"))
        assertTrue(fullText.contains("Ocurrió al recargar"))
        assertTrue(fullText.contains("Las Palmas de Gran Canaria"))
        assertTrue(fullText.contains("Cambio a pestaña 'Avisos'"))
        assertTrue(fullText.length > emailText.length)
        assertTrue(emailText.contains("Traza recortada por límite de correo"))
        assertEquals("AitoR.GC89@gmail.com", ErrorControlService.DEFAULT_SUPPORT_EMAIL)
    }
}
