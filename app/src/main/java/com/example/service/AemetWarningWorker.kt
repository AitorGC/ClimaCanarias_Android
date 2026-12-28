package com.example.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.AemetWarningDomainData
import com.example.repository.WeatherRepository
import com.example.security.AemetCredentialManager
import com.example.util.CanaryIslandDetector
import java.util.concurrent.TimeUnit

class AemetWarningWorker(
    context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    companion object {
        const val WORK_NAME = "AemetAlertsCheck"
        const val CHANNEL_ID = "aemet_alerts_channel"
        const val CHANNEL_GOBCAN_ID = "gobcan_alerts_channel"
        const val NOTIFICATION_ID = 4001
        const val NOTIFICATION_GOBCAN_ID = 4002

        fun schedule(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val workRequest = PeriodicWorkRequestBuilder<AemetWarningWorker>(2, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                workRequest
            )
            Log.d("AemetWarningWorker", "AemetWarningWorker periodic work scheduled (every 2h)")
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
            Log.d("AemetWarningWorker", "AemetWarningWorker periodic work cancelled")
        }
    }

    override suspend fun doWork(): Result {
        Log.d("AemetWarningWorker", "Background work started to check AEMET warnings.")
        
        val sharedPrefs = applicationContext.getSharedPreferences("clima_canarias_prefs", Context.MODE_PRIVATE)
        val selectedZonesPref = sharedPrefs.getStringSet("selected_zones", null)
        val selectedIslands = sharedPrefs.getStringSet("selected_islands", emptySet()) ?: emptySet()

        val activeZones: Set<String> = if (!selectedZonesPref.isNullOrEmpty()) {
            selectedZonesPref
        } else {
            selectedIslands.flatMap { com.example.util.AemetZoneDetector.ISLAND_TO_ZONES[it] ?: listOf(it) }.toSet()
        }

        if (activeZones.isEmpty()) {
            Log.d("AemetWarningWorker", "No preferred zones or islands selected for alerts. Skipping check.")
            return Result.success()
        }

        try {
            val repository = WeatherRepository(applicationContext)
            val apiKey = AemetCredentialManager.getAemetApiKey()
            val warningsList = repository.fetchAemetWarnings(apiKey)

            if (warningsList.isEmpty()) {
                Log.d("AemetWarningWorker", "No warnings returned from AEMET API.")
                return Result.success()
            }

            // Filtrar avisos relevantes que correspondan a las zonas seleccionadas por el usuario
            val relevantWarnings = warningsList.filter { warning ->
                val matchesZone = activeZones.any { zone ->
                    com.example.util.AemetZoneDetector.doesWarningMatchZone(warning.ambitoGeografico, zone)
                }
                matchesZone && CanaryIslandDetector.isWarningRelevant(warning)
            }

            if (relevantWarnings.isNotEmpty()) {
                val notifiedIds = sharedPrefs.getStringSet("notified_warnings", emptySet()) ?: emptySet()
                val newNotifiedIds = notifiedIds.toMutableSet()
                val newlyDiscoveredWarnings = mutableListOf<AemetWarningDomainData>()

                for (warning in relevantWarnings) {
                    val warningId = "${warning.fenomeno}_${warning.ambitoGeografico}_${warning.nivel}_${warning.fechaInicio}"
                    if (!notifiedIds.contains(warningId)) {
                        newlyDiscoveredWarnings.add(warning)
                        newNotifiedIds.add(warningId)
                    }
                }

                if (newlyDiscoveredWarnings.isNotEmpty()) {
                    // Notificación unificada inteligente para las islas seleccionadas
                    sendUnifiedAemetNotification(newlyDiscoveredWarnings, selectedIslands)
                    sharedPrefs.edit().putStringSet("notified_warnings", newNotifiedIds).apply()
                }
            } else {
                Log.d("AemetWarningWorker", "No warnings match user selected islands: $selectedIslands")
            }

            // Comprobación de Alertas y Alertas Máximas de la Dirección General de Emergencias (1-1-2)
            checkGobCanEmergencies(sharedPrefs)

            return Result.success()
        } catch (e: Exception) {
            Log.e("AemetWarningWorker", "Error in AEMET background warnings check", e)
            return Result.retry()
        }
    }

    private suspend fun checkGobCanEmergencies(sharedPrefs: android.content.SharedPreferences) {
        val notifyGobCan = sharedPrefs.getBoolean("notify_gobcan_emergencies", true)
        if (!notifyGobCan) {
            Log.d("AemetWarningWorker", "GobCan emergency notifications disabled in settings. Skipping.")
            return
        }

        try {
            val gobCanRepo = com.example.repository.GobCanEmergencyRepository(applicationContext)
            val declarations = gobCanRepo.getEmergencyDeclarations(forceRefresh = true)

            // Filtrar solo las que sean Alerta, Alerta Máxima o Emergencia activas
            val urgentAlerts = declarations.filter {
                it.isActive && (it.level == com.example.data.GobCanEmergencyLevel.ALERTA_MAXIMA ||
                        it.level == com.example.data.GobCanEmergencyLevel.ALERTA ||
                        it.level == com.example.data.GobCanEmergencyLevel.EMERGENCIA)
            }

            if (urgentAlerts.isNotEmpty()) {
                val notifiedGobCanIds = sharedPrefs.getStringSet("notified_gobcan_ids", emptySet()) ?: emptySet()
                val newNotified = notifiedGobCanIds.toMutableSet()
                val newUrgent = urgentAlerts.filter { !notifiedGobCanIds.contains(it.id.toString()) }

                for (alert in newUrgent) {
                    sendGobCanEmergencyNotification(alert)
                    newNotified.add(alert.id.toString())
                }

                if (newUrgent.isNotEmpty()) {
                    sharedPrefs.edit().putStringSet("notified_gobcan_ids", newNotified).apply()
                }
            }
        } catch (e: Exception) {
            Log.e("AemetWarningWorker", "Error checking GobCan emergencies: ${e.message}")
        }
    }

    private fun sendGobCanEmergencyNotification(declaration: com.example.data.GobCanEmergencyDeclaration) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = androidx.core.content.ContextCompat.checkSelfPermission(
                applicationContext,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val notificationManager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_GOBCAN_ID,
                "Emergencias Gobierno de Canarias (1-1-2)",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Declaraciones oficiales de Alerta y Alerta Máxima del Gobierno de Canarias"
                enableVibration(true)
                setShowBadge(true)
            }
            notificationManager.createNotificationChannel(channel)
        }

        val intent = Intent(applicationContext, com.example.MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("TARGET_TAB", 2) // Pestaña de avisos
            putExtra("SUB_TAB", 2) // Subpestaña Gobierno de Canarias
        }

        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val pendingIntent = PendingIntent.getActivity(applicationContext, (declaration.id % 10000).toInt(), intent, flags)

        val title = "🚨 ${declaration.level.label.uppercase()}: ${declaration.plan}"
        val text = "${declaration.title} (${declaration.affectedIslands.joinToString(", ")})"

        val builder = NotificationCompat.Builder(applicationContext, CHANNEL_GOBCAN_ID)
            .setSmallIcon(com.example.R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText("$text\n\n${declaration.summary}"))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        notificationManager.notify((declaration.id % 10000).toInt(), builder.build())
        Log.d("AemetWarningWorker", "Sent GobCan emergency notification for id ${declaration.id}")
    }

    private fun sendUnifiedAemetNotification(
        warnings: List<AemetWarningDomainData>,
        selectedIslands: Set<String>
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = androidx.core.content.ContextCompat.checkSelfPermission(
                applicationContext,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            if (!granted) {
                Log.w("AemetWarningWorker", "Cannot post notification: POST_NOTIFICATIONS not granted")
                return
            }
        }

        val channelName = "Alertas Meteorológicas Canarias"
        val notificationManager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(CHANNEL_ID, channelName, importance).apply {
                description = "Canal de avisos en tiempo real para las Islas Canarias"
                enableVibration(true)
                setShowBadge(true)
            }
            notificationManager.createNotificationChannel(channel)
        }

        val maxLevel = warnings.mapNotNull { it.nivel?.uppercase() }.maxWithOrNull(
            compareBy { level ->
                when (level) {
                    "ROJO" -> 3
                    "NARANJA" -> 2
                    "AMARILLO" -> 1
                    else -> 0
                }
            }
        ) ?: "AVISO"

        val title = if (warnings.size == 1) {
            val single = warnings.first()
            val temporal = CanaryIslandDetector.getWarningTemporalInfo(single)
            if (temporal.isFuture) {
                "🔮 Aviso $maxLevel: ${single.fenomeno ?: "Fenómeno Adverso"}"
            } else {
                "⚠️ Aviso $maxLevel AEMET: ${single.fenomeno ?: "Fenómeno Adverso"}"
            }
        } else {
            val islandsSummary = selectedIslands.joinToString(", ")
            "⚠️ Avisos AEMET Activos ($islandsSummary)"
        }

        val summaryText = if (warnings.size == 1) {
            val single = warnings.first()
            val temporal = CanaryIslandDetector.getWarningTemporalInfo(single)
            val desc = single.descripcion?.take(120) ?: "Aviso oficial de AEMET para ${single.ambitoGeografico}."
            if (temporal.isFuture) {
                "Previsto ${temporal.badgeText} en ${single.ambitoGeografico}. $desc"
            } else {
                "${single.ambitoGeografico}: $desc"
            }
        } else {
            "${warnings.size} avisos meteorológicos detectados en tus islas seleccionadas."
        }

        val intent = Intent(applicationContext, com.example.MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("TARGET_TAB", 2) // Pestaña de avisos AEMET
        }
        
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val pendingIntent = PendingIntent.getActivity(applicationContext, 4001, intent, flags)

        val inboxStyle = NotificationCompat.InboxStyle()
        for (w in warnings.take(5)) {
            val info = CanaryIslandDetector.getWarningTemporalInfo(w)
            val badge = if (info.isFuture) "[${info.badgeText}] " else ""
            inboxStyle.addLine("• ${w.ambitoGeografico}: $badge${w.fenomeno} (${w.nivel})")
        }
        if (warnings.size > 5) {
            inboxStyle.setSummaryText("+${warnings.size - 5} avisos más")
        }

        val builder = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(com.example.R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(summaryText)
            .setStyle(if (warnings.size > 1) inboxStyle else NotificationCompat.BigTextStyle().bigText(summaryText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        notificationManager.notify(NOTIFICATION_ID, builder.build())
        Log.d("AemetWarningWorker", "Sent unified notification for ${warnings.size} warnings in $selectedIslands")
    }
}
