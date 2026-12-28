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
import com.example.MainActivity
import com.example.data.AllergenAlertItem
import com.example.data.AllergenEvaluator
import com.example.data.AllergenSeverity
import com.example.repository.SettingsManager
import com.example.repository.WeatherRepository
import com.example.util.CanaryIslandCoordinates
import java.util.concurrent.TimeUnit

class AllergyNotificationWorker(
    private val appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        Log.d(TAG, "AllergyNotificationWorker started background evaluation...")
        return try {
            val settingsManager = SettingsManager(appContext)
            val allergySettings = settingsManager.settings.value

            val hasAnyAllergen = allergySettings.allergyGrass ||
                    allergySettings.allergyOlive ||
                    allergySettings.allergyMugwort ||
                    allergySettings.allergyAlder ||
                    allergySettings.allergyBirch ||
                    allergySettings.allergyRagweed ||
                    allergySettings.sensitiveToDust

            if (!hasAnyAllergen) {
                Log.d(TAG, "No active allergen subscriptions. Skipping.")
                return Result.success()
            }

            // Consultar las islas seleccionadas por el usuario en SharedPreferences
            val sharedPrefs = appContext.getSharedPreferences("clima_canarias_prefs", Context.MODE_PRIVATE)
            val selectedIslands = sharedPrefs.getStringSet("selected_islands", emptySet()) ?: emptySet()

            // Si el usuario no ha seleccionado islas, tomar Gran Canaria y Tenerife por defecto
            val islandsToCheck = if (selectedIslands.isNotEmpty()) {
                selectedIslands
            } else {
                setOf("Tenerife", "Gran Canaria")
            }

            val repository = WeatherRepository(appContext)
            val alertsFound = mutableListOf<Pair<String, AllergenAlertItem>>()

            for (islandName in islandsToCheck) {
                val ref = CanaryIslandCoordinates.getReferenceForIsland(islandName)
                    ?: continue

                try {
                    val weatherData = repository.fetchWeather(ref.mainCity, ref.latitude, ref.longitude)
                    val airQuality = weatherData.airQuality
                    if (airQuality != null) {
                        val alerts = AllergenEvaluator.evaluateAlerts(airQuality, allergySettings)
                        val highPriorityAlerts = alerts.filter { alertItem ->
                            alertItem.severity == AllergenSeverity.HIGH || alertItem.severity == AllergenSeverity.VERY_HIGH
                        }
                        for (a in highPriorityAlerts) {
                            alertsFound.add(Pair(ref.name, a))
                        }
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Error evaluating allergens for island $islandName", e)
                }
            }

            if (alertsFound.isNotEmpty()) {
                sendUnifiedAllergyNotification(alertsFound)
            } else {
                Log.d(TAG, "No high priority allergen alerts found for islands: $islandsToCheck")
            }

            Result.success()
        } catch (e: Exception) {
            Log.e(TAG, "General failure in AllergyNotificationWorker", e)
            Result.retry()
        }
    }

    private fun sendUnifiedAllergyNotification(alerts: List<Pair<String, AllergenAlertItem>>) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = androidx.core.content.ContextCompat.checkSelfPermission(
                appContext,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            if (!granted) {
                Log.w(TAG, "Cannot post notification: POST_NOTIFICATIONS not granted")
                return
            }
        }

        val notificationManager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Avisos de Alérgenos y Salud",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Notificaciones de concentraciones elevadas de polen o calima según tus alérgenos configurados"
                enableVibration(true)
                setShowBadge(true)
            }
            notificationManager.createNotificationChannel(channel)
        }

        val intent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("TARGET_TAB", 0)
        }
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val pendingIntent = PendingIntent.getActivity(appContext, 3001, intent, flags)

        val title: String
        val contentText: String

        if (alerts.size == 1) {
            val (island, alert) = alerts.first()
            title = "⚠️ ${alert.title} ($island)"
            contentText = alert.alertDescription
        } else {
            val affectedIslands = alerts.map { it.first }.distinct().joinToString(", ")
            title = "⚠️ Avisos de Alérgenos y Calima ($affectedIslands)"
            contentText = "${alerts.size} alérgenos en niveles altos/muy altos en tus islas seleccionadas."
        }

        val builder = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(com.example.R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(contentText)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        if (alerts.size > 1) {
            val inboxStyle = NotificationCompat.InboxStyle()
            for ((island, a) in alerts.take(5)) {
                inboxStyle.addLine("• $island: ${a.title} - ${a.severity.label}")
            }
            if (alerts.size > 5) {
                inboxStyle.setSummaryText("+${alerts.size - 5} alertas más")
            }
            builder.setStyle(inboxStyle)
        } else {
            builder.setStyle(NotificationCompat.BigTextStyle().bigText(contentText))
        }

        notificationManager.notify(NOTIFICATION_ID, builder.build())
        Log.i(TAG, "Dispatched unified allergy notification for ${alerts.size} alerts")
    }

    companion object {
        private const val TAG = "AllergyWorker"
        const val WORK_NAME = "AllergyNotificationPeriodicWork"
        const val CHANNEL_ID = "allergy_alerts_channel"
        const val NOTIFICATION_ID = 3001

        fun schedule(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val workRequest = PeriodicWorkRequestBuilder<AllergyNotificationWorker>(
                repeatInterval = 6,
                repeatIntervalTimeUnit = TimeUnit.HOURS
            )
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                workRequest
            )
            Log.d(TAG, "AllergyNotificationWorker periodic work scheduled (every 6h)")
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
            Log.d(TAG, "AllergyNotificationWorker periodic work cancelled")
        }
    }
}
