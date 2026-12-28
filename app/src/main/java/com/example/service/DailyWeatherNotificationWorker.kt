package com.example.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.MainActivity
import com.example.R
import com.example.data.WeatherCondition
import com.example.data.WeatherDomainData
import com.example.db.FavoriteCity
import com.example.db.FavoriteDatabase
import com.example.receiver.DailyAlarmReceiver
import com.example.repository.DailyWeatherNotificationSettings
import com.example.repository.SettingsManager
import com.example.repository.WeatherRepository
import kotlinx.coroutines.CancellationException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

class DailyWeatherNotificationWorker(
    private val appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        Log.d(TAG, "DailyWeatherNotificationWorker executing (attempt=$runAttemptCount)...")
        val settingsManager = SettingsManager(appContext)
        val settings = settingsManager.dailySettings.value

        if (!settings.enabled) {
            Log.d(TAG, "Daily notification is disabled. Cancelling future runs.")
            cancel(appContext)
            return Result.success()
        }

        val triggeredByAlarm = inputData.getBoolean(KEY_TRIGGERED_BY_ALARM, false)
        val sharedPrefs = appContext.getSharedPreferences("clima_canarias_prefs", Context.MODE_PRIVATE)
        val nowMillis = System.currentTimeMillis()
        val lastSentDate = sharedPrefs.getString(PREF_LAST_SENT_DATE, null)

        if (!shouldSendForTimeAndDay(nowMillis, settings, triggeredByAlarm, lastSentDate)) {
            Log.d(TAG, "Skipping daily notification (day/time window/dedup not eligible)")
            return Result.success()
        }

        if (!hasNotificationPermission(appContext)) {
            Log.w(TAG, "Cannot send daily notification: POST_NOTIFICATIONS not granted")
            return Result.success()
        }

        return try {
            val weatherPosted = sendDailyWeatherNotification()
            if (weatherPosted) {
                sharedPrefs.edit().putString(PREF_LAST_SENT_DATE, formatDateKey(nowMillis)).apply()
                Result.success()
            } else if (runAttemptCount < 2) {
                Log.w(TAG, "Weather fallback was synthetic; scheduling retry")
                Result.retry()
            } else {
                Result.success()
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.e(TAG, "Error sending daily weather notification", e)
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }

    private suspend fun sendDailyWeatherNotification(): Boolean {
        val sharedPrefs = appContext.getSharedPreferences("clima_canarias_prefs", Context.MODE_PRIVATE)
        val selectedIslands = sharedPrefs.getStringSet("selected_islands", emptySet()) ?: emptySet()
        val lastSelectedCityName = sharedPrefs.getString("last_selected_city", null)

        val favoriteCities = try {
            FavoriteDatabase.getDatabase(appContext).favoriteDao().getFavoritesListSync()
        } catch (e: Exception) {
            emptyList()
        }

        val city = resolveTargetCity(
            lastSelectedCityName = lastSelectedCityName,
            selectedIslands = selectedIslands,
            favoriteCities = favoriteCities
        )

        val repository = WeatherRepository(appContext)
        val weather = repository.fetchWeather(city.name, city.latitude, city.longitude)

        // Si Open-Meteo falló en segundo plano y devolvió datos sintéticos sin caché previa,
        // reintentar antes de notificar datos estimados.
        if (weather.isSynthetic && runAttemptCount < 2) {
            return false
        }

        postDailyWeatherNotification(
            context = appContext,
            cityName = city.name,
            weather = weather,
            notificationId = NOTIFICATION_ID,
            requestCode = 2001
        )
        Log.i(TAG, "Daily weather notification successfully posted for ${city.name}")
        return true
    }

    private fun resolveTargetCity(
        lastSelectedCityName: String?,
        selectedIslands: Set<String>,
        favoriteCities: List<FavoriteCity>
    ): FavoriteCity {
        if (!lastSelectedCityName.isNullOrBlank()) {
            val activeCity = favoriteCities.firstOrNull { it.name.equals(lastSelectedCityName, ignoreCase = true) }
            if (activeCity != null) return activeCity
        }

        if (selectedIslands.isNotEmpty()) {
            val primaryIsland = selectedIslands.sorted().first()
            val favInIsland = favoriteCities.firstOrNull { fav ->
                com.example.util.CanaryIslandDetector
                    .getIslandForLocation(fav.name, fav.latitude, fav.longitude)
                    .equals(primaryIsland, ignoreCase = true)
            }
            if (favInIsland != null) return favInIsland

            val islandRef = com.example.util.CanaryIslandCoordinates.getReferenceForIsland(primaryIsland)
            if (islandRef != null) {
                return FavoriteCity(name = islandRef.mainCity, latitude = islandRef.latitude, longitude = islandRef.longitude)
            }
        }

        return favoriteCities.firstOrNull() ?: FavoriteCity(
            name = "Las Palmas de GC",
            latitude = 28.1235,
            longitude = -15.4362
        )
    }

    companion object {
        const val TAG = "DailyWeatherWorker"
        const val WORK_NAME = "DailyWeatherNotificationPeriodic"
        const val IMMEDIATE_WORK_NAME = "DailyWeatherNotificationImmediate"
        const val LEGACY_WORK_NAME = "DailyWeatherNotification"
        const val CHANNEL_ID = "daily_weather_forecast_channel"
        const val NOTIFICATION_ID = 2001

        const val KEY_TRIGGERED_BY_ALARM = "triggered_by_alarm"
        private const val PREF_LAST_SENT_DATE = "last_daily_notif_date"
        private const val PREF_LAST_SCHEDULE_SIGNATURE = "daily_notif_schedule_sig"

        internal fun hasNotificationPermission(context: Context): Boolean {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    android.Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        }

        internal fun toAppDayOfWeek(calendarDayOfWeek: Int): Int {
            return when (calendarDayOfWeek) {
                Calendar.MONDAY -> 1
                Calendar.TUESDAY -> 2
                Calendar.WEDNESDAY -> 3
                Calendar.THURSDAY -> 4
                Calendar.FRIDAY -> 5
                Calendar.SATURDAY -> 6
                Calendar.SUNDAY -> 7
                else -> 1
            }
        }

        internal fun formatDateKey(timeMillis: Long): String {
            return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(timeMillis))
        }

        internal fun shouldSendForTimeAndDay(
            nowMillis: Long,
            settings: DailyWeatherNotificationSettings,
            triggeredByAlarm: Boolean,
            lastSentDate: String?
        ): Boolean {
            if (!settings.enabled) return false

            val todayKey = formatDateKey(nowMillis)
            if (lastSentDate == todayKey) {
                return false
            }

            val calendar = Calendar.getInstance().apply { timeInMillis = nowMillis }
            val currentDayOfWeek = toAppDayOfWeek(calendar.get(Calendar.DAY_OF_WEEK))
            if (!settings.daysOfWeek.contains(currentDayOfWeek)) {
                return false
            }

            if (!triggeredByAlarm) {
                val targetToday = Calendar.getInstance().apply {
                    timeInMillis = nowMillis
                    set(Calendar.HOUR_OF_DAY, settings.hour)
                    set(Calendar.MINUTE, settings.minute)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                // Evita disparos tempranos de WorkManager antes de la ventana de 15 min de la hora elegida
                if (nowMillis < targetToday.timeInMillis - 15 * 60_000L) {
                    return false
                }
            }

            return true
        }

        internal fun computeScheduleSignature(settings: DailyWeatherNotificationSettings): String {
            val days = settings.daysOfWeek.sorted().joinToString(",")
            return "${settings.enabled}|${settings.hour}|${settings.minute}|$days"
        }

        fun clearDailySentDeduplication(context: Context) {
            val sharedPrefs = context.getSharedPreferences("clima_canarias_prefs", Context.MODE_PRIVATE)
            sharedPrefs.edit().remove(PREF_LAST_SENT_DATE).apply()
        }

        fun enqueueImmediateRun(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val workRequest = OneTimeWorkRequestBuilder<DailyWeatherNotificationWorker>()
                .setInputData(workDataOf(KEY_TRIGGERED_BY_ALARM to true))
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 5, TimeUnit.MINUTES)
                .addTag(IMMEDIATE_WORK_NAME)
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                IMMEDIATE_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                workRequest
            )
            Log.d(TAG, "Enqueued immediate daily weather notification work")
        }

        fun postDailyWeatherNotification(
            context: Context,
            cityName: String,
            weather: WeatherDomainData,
            notificationId: Int = NOTIFICATION_ID,
            requestCode: Int = 2001
        ) {
            if (!hasNotificationPermission(context)) return

            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Previsión Diaria del Clima",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Resumen diario con temperatura actual y previsión más cercana"
                    setShowBadge(true)
                }
                notificationManager.createNotificationChannel(channel)
            }

            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("TARGET_TAB", 0)
                putExtra("TARGET_CITY_NAME", cityName)
            }

            val pendingFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            } else {
                PendingIntent.FLAG_UPDATE_CURRENT
            }
            val pendingIntent = PendingIntent.getActivity(context, requestCode, intent, pendingFlags)

            val currentTemp = weather.temperatureCelsius.roundToInt()
            val minTemp = weather.dailyForecast.firstOrNull()?.minTemp?.roundToInt() ?: currentTemp
            val maxTemp = weather.dailyForecast.firstOrNull()?.maxTemp?.roundToInt() ?: currentTemp
            val desc = when (weather.condition) {
                WeatherCondition.SUNNY -> "Despejado"
                WeatherCondition.CLOUDY -> "Nuboso"
                WeatherCondition.RAINY -> "Lluvioso"
                WeatherCondition.SNOWY -> "Nieve"
                WeatherCondition.STORM -> "Tormenta"
                WeatherCondition.CALIMA -> "Calima"
            }

            val title = "🌤️ $cityName: $currentTemp°C ($desc)"
            val shortText = "Mín: $minTemp°C / Máx: $maxTemp°C • Viento: ${weather.windSpeedKmh.roundToInt()} km/h"
            val nextHoursSummary = weather.hourlyForecast.take(4).joinToString(" | ") { item ->
                "${item.timeString}: ${item.temperature.roundToInt()}°C"
            }

            val expandedText = buildString {
                append("Mín: $minTemp°C / Máx: $maxTemp°C • Humedad: ${weather.humidity.roundToInt()}% • Viento: ${weather.windSpeedKmh.roundToInt()} km/h\n")
                if (nextHoursSummary.isNotBlank()) {
                    append("Próximas horas: $nextHoursSummary\n")
                }
                append("Toca para abrir el pronóstico completo en ClimaCanarias.")
            }

            val builder = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notif_weather)
                .setContentTitle(title)
                .setContentText(shortText)
                .setStyle(NotificationCompat.BigTextStyle().bigText(expandedText))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)

            notificationManager.notify(notificationId, builder.build())
        }

        fun schedule(
            context: Context,
            settings: DailyWeatherNotificationSettings,
            forceUpdate: Boolean = false
        ) {
            if (!settings.enabled) {
                cancel(context)
                return
            }

            val workManager = WorkManager.getInstance(context)
            // Limpiar cualquier trabajo heredado con el nombre único antiguo que colisionaba
            workManager.cancelUniqueWork(LEGACY_WORK_NAME)

            val sharedPrefs = context.getSharedPreferences("clima_canarias_prefs", Context.MODE_PRIVATE)
            val newSignature = computeScheduleSignature(settings)
            val oldSignature = sharedPrefs.getString(PREF_LAST_SCHEDULE_SIGNATURE, null)
            val policy = if (forceUpdate || oldSignature != newSignature) {
                ExistingPeriodicWorkPolicy.UPDATE
            } else {
                ExistingPeriodicWorkPolicy.KEEP
            }
            sharedPrefs.edit().putString(PREF_LAST_SCHEDULE_SIGNATURE, newSignature).apply()

            val nowMillis = System.currentTimeMillis()
            val targetMillis = DailyAlarmReceiver.computeNextAlarmTargetMillis(
                nowMillis = nowMillis,
                hour = settings.hour,
                minute = settings.minute,
                forceNextDay = false
            )
            val initialDelayMs = (targetMillis - nowMillis).coerceAtLeast(5_000L)

            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val periodicWorkRequest = PeriodicWorkRequestBuilder<DailyWeatherNotificationWorker>(
                24, TimeUnit.HOURS,
                15, TimeUnit.MINUTES
            )
                .setInitialDelay(initialDelayMs, TimeUnit.MILLISECONDS)
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.MINUTES)
                .addTag(WORK_NAME)
                .build()

            workManager.enqueueUniquePeriodicWork(
                WORK_NAME,
                policy,
                periodicWorkRequest
            )

            // Programar disparador principal con AlarmManager
            DailyAlarmReceiver.scheduleExactDailyAlarm(context, settings, forceNextDay = false)

            Log.d(
                TAG,
                "DailyWeatherNotificationWorker scheduled (policy=$policy) in ${initialDelayMs / 1000 / 60} min"
            )
        }

        fun cancel(context: Context) {
            val workManager = WorkManager.getInstance(context)
            workManager.cancelUniqueWork(WORK_NAME)
            workManager.cancelUniqueWork(IMMEDIATE_WORK_NAME)
            workManager.cancelUniqueWork(LEGACY_WORK_NAME)
            DailyAlarmReceiver.cancelAlarm(context)
            val sharedPrefs = context.getSharedPreferences("clima_canarias_prefs", Context.MODE_PRIVATE)
            sharedPrefs.edit().remove(PREF_LAST_SCHEDULE_SIGNATURE).apply()
            Log.d(TAG, "Cancelled daily weather notification work and alarm")
        }
    }
}
