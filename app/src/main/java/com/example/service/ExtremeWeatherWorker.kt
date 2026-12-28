package com.example.service

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.CalimaSeverity
import com.example.data.ExtremeAlertType
import com.example.data.ExtremeWeatherAlert
import com.example.db.FavoriteDatabase
import com.example.repository.SettingsManager
import com.example.repository.WeatherRepository
import com.example.security.AemetCredentialManager
import com.example.util.CanaryIslandDetector
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

class ExtremeWeatherWorker(
    private val appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    private val prefs: SharedPreferences =
        appContext.getSharedPreferences("extreme_alert_cooldowns", Context.MODE_PRIVATE)

    override suspend fun doWork(): Result {
        Log.d(TAG, "ExtremeWeatherWorker started background scan")
        return try {
            val settingsManager = SettingsManager(appContext)
            val settings = settingsManager.extremeSettings.value

            if (!settings.enabled) {
                Log.d(TAG, "Extreme notifications disabled by user. Exiting.")
                return Result.success()
            }

            val favoriteCities = FavoriteDatabase.getDatabase(appContext)
                .favoriteDao()
                .getFavoritesListSync()

            if (favoriteCities.isEmpty()) {
                Log.d(TAG, "No favorite cities found. Skipping extreme weather check.")
                return Result.success()
            }

            val repository = WeatherRepository(appContext)
            val aemetApiKey = AemetCredentialManager.getAemetApiKey()
            val aemetWarnings = try {
                repository.fetchAemetWarnings(aemetApiKey)
            } catch (e: Exception) {
                Log.w(TAG, "Could not fetch AEMET warnings for extreme check: ${e.message}")
                emptyList()
            }

            val now = System.currentTimeMillis()
            val cooldownWindowMs = 6 * 3600 * 1000L // 6 hours

            for (city in favoriteCities) {
                try {
                    val weather = repository.fetchWeather(city.name, city.latitude, city.longitude)

                    // 1. EVALUAR TEMPERATURA EXTREMA (>= 33°C)
                    if (settings.notifyHighTemp) {
                        val currentTemp = weather.temperatureCelsius
                        val maxForecastTemp = weather.hourlyForecast.take(16).map { it.temperature }.maxOrNull() ?: currentTemp
                        val peakTemp = maxOf(currentTemp, maxForecastTemp)

                        if (peakTemp >= settings.tempThreshold) {
                            val alertKey = "${city.name}_TEMP"
                            val lastNotified = prefs.getLong(alertKey, 0L)
                            if (now - lastNotified > cooldownWindowMs) {
                                val roundedTemp = peakTemp.roundToInt()
                                val alert = ExtremeWeatherAlert(
                                    type = ExtremeAlertType.HIGH_TEMPERATURE,
                                    cityName = city.name,
                                    latitude = city.latitude,
                                    longitude = city.longitude,
                                    title = "🌡️ Calor Extremo en ${city.name} ($roundedTemp°C)",
                                    message = "Se prevén temperaturas elevadas de hasta $roundedTemp°C. Mantente hidratado, evita el sol en horas centrales y cuida a niños y mayores.",
                                    severityLevel = if (peakTemp >= 37.0) "ROJO" else "NARANJA"
                                )
                                ExtremeWeatherNotificationManager.sendNotification(appContext, alert, settings.quietHoursEnabled)
                                prefs.edit().putLong(alertKey, now).apply()
                                Log.i(TAG, "Notified HIGH_TEMPERATURE for ${city.name} ($roundedTemp°C)")
                            }
                        }
                    }

                    // 2. EVALUAR CALIMA Y POLVO EN SUSPENSIÓN SEVERO
                    if (settings.notifyCalima && weather.airQuality != null) {
                        val airQuality = weather.airQuality
                        val isSeverePm10 = airQuality.pm10 >= settings.calimaPm10Threshold
                        val isSevereDust = airQuality.dust >= 100.0
                        val isSeverePm25 = airQuality.pm25 >= 50.0
                        val isSevereLevel = airQuality.calimaSeverity == CalimaSeverity.SEVERE

                        if (isSeverePm10 || isSevereDust || isSeverePm25 || isSevereLevel) {
                            val alertKey = "${city.name}_CALIMA"
                            val lastNotified = prefs.getLong(alertKey, 0L)
                            if (now - lastNotified > cooldownWindowMs) {
                                val pm10Value = airQuality.pm10.roundToInt()
                                val alert = ExtremeWeatherAlert(
                                    type = ExtremeAlertType.SEVERE_CALIMA,
                                    cityName = city.name,
                                    latitude = city.latitude,
                                    longitude = city.longitude,
                                    title = "🏜️ Calima Severa en ${city.name}",
                                    message = "Intrusión densa de polvo sahariano (PM10: $pm10Value µg/m³). Cierra puertas y ventanas, limita actividades al aire libre y usa mascarilla si tienes afección respiratoria.",
                                    severityLevel = "NARANJA"
                                )
                                ExtremeWeatherNotificationManager.sendNotification(appContext, alert, settings.quietHoursEnabled)
                                prefs.edit().putLong(alertKey, now).apply()
                                Log.i(TAG, "Notified SEVERE_CALIMA for ${city.name} (PM10: $pm10Value)")
                            }
                        }
                    }

                    // 3. EVALUAR AVISOS OFICIALES AEMET (Viento, Lluvia, Costeros, Tormentas, etc.)
                    if (settings.notifyAemetAlerts && aemetWarnings.isNotEmpty()) {
                        val island = CanaryIslandDetector.getIslandForLocation(city.name, city.latitude, city.longitude)
                        if (island.isNotBlank()) {
                            val relevantWarning = aemetWarnings.firstOrNull { warning ->
                                val ambito = (warning.ambitoGeografico ?: "").lowercase()
                                val matchesIsland = ambito.contains(island.lowercase())
                                val isTemporalMatch = if (settings.notifyUpcomingWarnings) {
                                    CanaryIslandDetector.isWarningRelevant(warning)
                                } else {
                                    CanaryIslandDetector.isWarningActive(warning)
                                }
                                val level = (warning.nivel ?: "").uppercase()
                                val matchesSeverity = if (settings.orangeAndRedOnly) {
                                    level == "ROJO" || level == "NARANJA"
                                } else {
                                    level == "ROJO" || level == "NARANJA" || level == "AMARILLO"
                                }
                                matchesIsland && isTemporalMatch && matchesSeverity
                            }

                            if (relevantWarning != null) {
                                val temporalInfo = CanaryIslandDetector.getWarningTemporalInfo(relevantWarning)
                                val alertKey = "${city.name}_AEMET_${relevantWarning.fenomeno}_${relevantWarning.nivel}_${relevantWarning.fechaInicio}"
                                val lastNotified = prefs.getLong(alertKey, 0L)
                                if (now - lastNotified > cooldownWindowMs) {
                                    val level = relevantWarning.nivel?.uppercase() ?: "AVISO"
                                    val phenomenon = relevantWarning.fenomeno ?: "Fenómeno adverso"
                                    val desc = relevantWarning.descripcion ?: "Se ha emitido aviso oficial de AEMET para la zona de $island."

                                    val title = if (temporalInfo.isFuture) {
                                        "🔮 Aviso $level Previsto: $phenomenon ($island)"
                                    } else {
                                        "⚠️ Aviso $level AEMET: $phenomenon ($island)"
                                    }

                                    val message = if (temporalInfo.isFuture) {
                                        "Aviso previsto ${temporalInfo.badgeText} en $island. Validez: ${temporalInfo.timeRangeText}. Consulta detalles y precauciones en ClimaCanarias."
                                    } else {
                                        "$desc Consulta los detalles y recomendaciones en ClimaCanarias."
                                    }

                                    val alert = ExtremeWeatherAlert(
                                        type = ExtremeAlertType.AEMET_ADVERSE_WEATHER,
                                        cityName = city.name,
                                        latitude = city.latitude,
                                        longitude = city.longitude,
                                        title = title,
                                        message = message,
                                        severityLevel = level
                                    )
                                    ExtremeWeatherNotificationManager.sendNotification(appContext, alert, settings.quietHoursEnabled)
                                    prefs.edit().putLong(alertKey, now).apply()
                                    Log.i(TAG, "Notified AEMET warning for ${city.name} ($phenomenon - $level, isFuture=${temporalInfo.isFuture})")
                                }
                            }
                        }
                    }

                } catch (e: Exception) {
                    Log.e(TAG, "Error checking extreme weather for city ${city.name}", e)
                }
            }

            Result.success()
        } catch (e: Exception) {
            Log.e(TAG, "General failure in ExtremeWeatherWorker", e)
            Result.retry()
        }
    }

    companion object {
        private const val TAG = "ExtremeWeatherWorker"
        private const val WORK_NAME = "ExtremeWeatherPeriodicWork"

        fun schedule(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val workRequest = PeriodicWorkRequestBuilder<ExtremeWeatherWorker>(
                2, TimeUnit.HOURS // Check every 2 hours
            )
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                workRequest
            )
            Log.d(TAG, "ExtremeWeatherWorker periodic work scheduled")
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
            Log.d(TAG, "ExtremeWeatherWorker periodic work cancelled")
        }

        fun sendTestNotification(
            context: Context,
            cityName: String = "Santa Cruz de Tenerife",
            lat: Double = 28.4636,
            lon: Double = -16.2518
        ) {
            val testAlert = ExtremeWeatherAlert(
                type = ExtremeAlertType.HIGH_TEMPERATURE,
                cityName = cityName,
                latitude = lat,
                longitude = lon,
                title = "🌡️ Calor Extremo en $cityName (34°C)",
                message = "Aviso de prueba: Se registran temperaturas elevadas de 34°C con sensación térmica superior. Pulsa para ver el detalle y pronóstico.",
                severityLevel = "NARANJA"
            )
            ExtremeWeatherNotificationManager.sendNotification(context, testAlert, quietHoursEnabled = false)
        }
    }
}
