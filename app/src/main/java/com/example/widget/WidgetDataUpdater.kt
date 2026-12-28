package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.AirQualityData
import com.example.data.CalimaSeverity
import com.example.data.HourlyForecastItem
import com.example.data.WeatherCondition
import com.example.data.WeatherDomainData
import com.example.db.FavoriteBeach
import com.example.data.AemetWarningDomainData
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object WidgetDataUpdater {

    private const val PREFS_NAME = "climacanarias_widgets_prefs"

    // 1. Guardar resumen meteorológico y previsión horaria
    fun saveWeatherSummary(context: Context, data: WeatherDomainData) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val editor = prefs.edit()
            .putString("weather_city", data.cityName)
            .putFloat("weather_temp", data.temperatureCelsius.toFloat())
            .putFloat("weather_humidity", data.humidity.toFloat())
            .putFloat("weather_wind", data.windSpeedKmh.toFloat())
            .putString("weather_condition", getConditionLabel(data.condition))
            .putString("weather_icon", getConditionEmoji(data.condition))
            .putFloat("weather_max", data.dailyForecast.firstOrNull()?.maxTemp?.toFloat() ?: (data.temperatureCelsius + 2).toFloat())
            .putFloat("weather_min", data.dailyForecast.firstOrNull()?.minTemp?.toFloat() ?: (data.temperatureCelsius - 4).toFloat())
            .putLong("weather_time", System.currentTimeMillis())

        // Guardar hasta 4 horas para el widget extendido
        val hourlyList = data.hourlyForecast.take(4)
        for (i in 0 until 4) {
            val item = hourlyList.getOrNull(i)
            if (item != null) {
                editor.putString("weather_h_${i}_time", item.timeString)
                editor.putFloat("weather_h_${i}_temp", item.temperature.toFloat())
            } else {
                editor.putString("weather_h_${i}_time", "--:--")
                editor.putFloat("weather_h_${i}_temp", data.temperatureCelsius.toFloat())
            }
        }
        editor.apply()

        data.airQuality?.let { saveAirQuality(context, data.cityName, it) }

        updateWeatherWidget(context)
        updateWeatherCompactWidget(context)
        updateWeatherAndAlertsWidget(context)
        updateAirQualityWidget(context)
    }

    // 2. Guardar Calidad del Aire y Calima
    fun saveAirQuality(context: Context, cityName: String, aqi: AirQualityData) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString("aqi_city", cityName)
            .putFloat("aqi_pm25", aqi.pm25.toFloat())
            .putFloat("aqi_pm10", aqi.pm10.toFloat())
            .putInt("aqi_index", aqi.canaryAqiLevel.ordinal)
            .putString("aqi_calima", aqi.calimaSeverity.name)
            .putString("aqi_alert", aqi.calimaAlertMessage ?: "")
            .apply()

        updateAirQualityWidget(context)
    }

    // 3. Guardar Avisos AEMET
    fun saveAemetWarnings(context: Context, warnings: List<AemetWarningDomainData>) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val relevantWarnings = warnings.filter { com.example.util.CanaryIslandDetector.isWarningRelevant(it) }

        val highest = relevantWarnings.firstOrNull { com.example.util.CanaryIslandDetector.isWarningActive(it) && it.nivel.equals("Rojo", ignoreCase = true) }
            ?: relevantWarnings.firstOrNull { com.example.util.CanaryIslandDetector.isWarningActive(it) && it.nivel.equals("Naranja", ignoreCase = true) }
            ?: relevantWarnings.firstOrNull { com.example.util.CanaryIslandDetector.isWarningActive(it) && it.nivel.equals("Amarillo", ignoreCase = true) }
            ?: relevantWarnings.firstOrNull { it.nivel.equals("Rojo", ignoreCase = true) }
            ?: relevantWarnings.firstOrNull { it.nivel.equals("Naranja", ignoreCase = true) }
            ?: relevantWarnings.firstOrNull { it.nivel.equals("Amarillo", ignoreCase = true) }
            ?: relevantWarnings.firstOrNull()

        if (highest != null) {
            val temporalInfo = com.example.util.CanaryIslandDetector.getWarningTemporalInfo(highest)
            val phenomenonText = if (temporalInfo.isFuture) {
                "${highest.fenomeno ?: "Aviso"} (${temporalInfo.badgeText})"
            } else {
                highest.fenomeno ?: "Condiciones Adversas"
            }
            prefs.edit()
                .putString("alert_level", highest.nivel ?: "Amarillo")
                .putString("alert_phenomenon", phenomenonText)
                .putString("alert_zone", highest.ambitoGeografico ?: "Canarias")
                .putString("alert_desc", highest.descripcion ?: "Validez: ${temporalInfo.timeRangeText}")
                .apply()
        } else {
            prefs.edit()
                .putString("alert_level", "Verde")
                .putString("alert_phenomenon", "Sin Riesgo")
                .putString("alert_zone", "Islas Canarias")
                .putString("alert_desc", "No hay avisos meteorológicos activos ni previstos de AEMET.")
                .apply()
        }

        // Guardar aviso específico para la zona de la ubicación favorita del usuario (para el nuevo widget panorámico)
        val currentCity = prefs.getString("weather_city", "Las Palmas de GC") ?: "Las Palmas de GC"
        val userZone = com.example.util.AemetZoneDetector.getAemetZoneForCity(currentCity) ?: "Norte de Gran Canaria"
        val zoneWarnings = warnings.filter { com.example.util.AemetZoneDetector.doesWarningMatchZone(it, userZone) }

        val highestZoneWarning = zoneWarnings.firstOrNull { com.example.util.CanaryIslandDetector.isWarningActive(it) && it.nivel.equals("Rojo", ignoreCase = true) }
            ?: zoneWarnings.firstOrNull { com.example.util.CanaryIslandDetector.isWarningActive(it) && it.nivel.equals("Naranja", ignoreCase = true) }
            ?: zoneWarnings.firstOrNull { com.example.util.CanaryIslandDetector.isWarningActive(it) && it.nivel.equals("Amarillo", ignoreCase = true) }
            ?: zoneWarnings.firstOrNull { it.nivel.equals("Rojo", ignoreCase = true) }
            ?: zoneWarnings.firstOrNull { it.nivel.equals("Naranja", ignoreCase = true) }
            ?: zoneWarnings.firstOrNull { it.nivel.equals("Amarillo", ignoreCase = true) }
            ?: zoneWarnings.firstOrNull()

        if (highestZoneWarning != null) {
            val tempInfo = com.example.util.CanaryIslandDetector.getWarningTemporalInfo(highestZoneWarning)
            prefs.edit()
                .putString("combo_zone_name", userZone)
                .putString("combo_alert_level", highestZoneWarning.nivel ?: "Amarillo")
                .putString("combo_alert_phenomenon", highestZoneWarning.fenomeno ?: "Aviso Meteorológico")
                .putString("combo_alert_info", "${tempInfo.badgeText} • ${tempInfo.timeRangeText}")
                .apply()
        } else {
            prefs.edit()
                .putString("combo_zone_name", userZone)
                .putString("combo_alert_level", "Verde")
                .putString("combo_alert_phenomenon", "Sin avisos activos")
                .putString("combo_alert_info", "Zona sin riesgo meteorológico")
                .apply()
        }

        updateAemetAlertsWidget(context)
        updateWeatherAndAlertsWidget(context)
    }

    // 4. Guardar Información de Playas / Marítimo
    fun saveFavoriteBeachInfo(context: Context, beach: FavoriteBeach, waveHeight: Double, waterTemp: Double, flag: String, seaState: String, windSpeed: Double, windDir: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString("beach_name", beach.name)
            .putFloat("beach_wave", waveHeight.toFloat())
            .putFloat("beach_water_temp", waterTemp.toFloat())
            .putString("beach_flag", flag)
            .putString("beach_sea_state", seaState)
            .putFloat("beach_wind_speed", windSpeed.toFloat())
            .putString("beach_wind_dir", windDir)
            .apply()

        updateMarineWidget(context)
    }

    // --- MÉTODOS DE ACTUALIZACIÓN VISUAL ---

    // 1. Widget Clima Completo 4x2 con previsión horaria
    fun updateWeatherWidget(context: Context) {
        val appWidgetManager = AppWidgetManager.getInstance(context)
        val component = ComponentName(context, WeatherWidgetProvider::class.java)
        val appWidgetIds = appWidgetManager.getAppWidgetIds(component)
        if (appWidgetIds.isEmpty()) return

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val city = prefs.getString("weather_city", "Las Palmas de GC") ?: "Las Palmas de GC"
        val temp = prefs.getFloat("weather_temp", 23.5f)
        val humidity = prefs.getFloat("weather_humidity", 65f)
        val wind = prefs.getFloat("weather_wind", 22f)
        val condition = prefs.getString("weather_condition", "Soleado") ?: "Soleado"
        val icon = prefs.getString("weather_icon", "☀️") ?: "☀️"
        val maxTemp = prefs.getFloat("weather_max", 26f)
        val minTemp = prefs.getFloat("weather_min", 19f)

        val views = RemoteViews(context.packageName, R.layout.widget_weather_summary)
        views.setTextViewText(R.id.tv_city_name, city)
        views.setTextViewText(R.id.tv_temperature, "${temp.toInt()}°")
        views.setTextViewText(R.id.tv_condition, condition)
        views.setTextViewText(R.id.tv_feels_like, "Sensación: ${(temp + 0.8f).toInt()}°C • Máx ${maxTemp.toInt()}° / Mín ${minTemp.toInt()}°")
        views.setTextViewText(R.id.tv_weather_icon, icon)
        views.setTextViewText(R.id.tv_temp_range, "Máx ${maxTemp.toInt()}° • Mín ${minTemp.toInt()}°")
        views.setTextViewText(R.id.tv_humidity_wind, "💧 ${humidity.toInt()}% • 💨 ${wind.toInt()} km/h")

        // Asignar horas de previsión
        views.setTextViewText(R.id.tv_hour_1_time, prefs.getString("weather_h_0_time", "14:00"))
        views.setTextViewText(R.id.tv_hour_1_temp, "${prefs.getFloat("weather_h_0_temp", temp).toInt()}°")

        views.setTextViewText(R.id.tv_hour_2_time, prefs.getString("weather_h_1_time", "17:00"))
        views.setTextViewText(R.id.tv_hour_2_temp, "${prefs.getFloat("weather_h_1_temp", temp).toInt()}°")

        views.setTextViewText(R.id.tv_hour_3_time, prefs.getString("weather_h_2_time", "20:00"))
        views.setTextViewText(R.id.tv_hour_3_temp, "${prefs.getFloat("weather_h_2_temp", temp - 1).toInt()}°")

        views.setTextViewText(R.id.tv_hour_4_time, prefs.getString("weather_h_3_time", "23:00"))
        views.setTextViewText(R.id.tv_hour_4_temp, "${prefs.getFloat("weather_h_3_temp", temp - 2).toInt()}°")

        // Botón de refresco manual
        views.setOnClickPendingIntent(R.id.btn_refresh_weather, createRefreshPendingIntent(context, 100))

        // Al pulsar en el cuerpo del widget, abrir la app en la pestaña del clima
        views.setOnClickPendingIntent(R.id.widget_container, createTabPendingIntent(context, 0, 101))

        appWidgetManager.updateAppWidget(appWidgetIds, views)
    }

    // 2. Widget Clima Compacto 2x2
    fun updateWeatherCompactWidget(context: Context) {
        val appWidgetManager = AppWidgetManager.getInstance(context)
        val component = ComponentName(context, WeatherCompactWidgetProvider::class.java)
        val appWidgetIds = appWidgetManager.getAppWidgetIds(component)
        if (appWidgetIds.isEmpty()) return

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val city = prefs.getString("weather_city", "Las Palmas") ?: "Las Palmas"
        val temp = prefs.getFloat("weather_temp", 23.5f)
        val condition = prefs.getString("weather_condition", "Soleado") ?: "Soleado"
        val icon = prefs.getString("weather_icon", "☀️") ?: "☀️"
        val maxTemp = prefs.getFloat("weather_max", 26f)
        val minTemp = prefs.getFloat("weather_min", 19f)

        val views = RemoteViews(context.packageName, R.layout.widget_weather_compact)
        views.setTextViewText(R.id.tv_compact_city, city)
        views.setTextViewText(R.id.tv_compact_temp, "${temp.toInt()}°")
        views.setTextViewText(R.id.tv_compact_condition, condition)
        views.setTextViewText(R.id.tv_compact_icon, icon)
        views.setTextViewText(R.id.tv_compact_range, "Máx ${maxTemp.toInt()}° • Mín ${minTemp.toInt()}°")

        views.setOnClickPendingIntent(R.id.btn_compact_refresh, createRefreshPendingIntent(context, 110))
        views.setOnClickPendingIntent(R.id.widget_container, createTabPendingIntent(context, 0, 111))

        appWidgetManager.updateAppWidget(appWidgetIds, views)
    }

    // 3. Widget Alertas AEMET
    fun updateAemetAlertsWidget(context: Context) {
        val appWidgetManager = AppWidgetManager.getInstance(context)
        val component = ComponentName(context, AemetAlertsWidgetProvider::class.java)
        val appWidgetIds = appWidgetManager.getAppWidgetIds(component)
        if (appWidgetIds.isEmpty()) return

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val level = prefs.getString("alert_level", "Verde") ?: "Verde"
        val phenomenon = prefs.getString("alert_phenomenon", "Sin Riesgo") ?: "Sin Riesgo"
        val zone = prefs.getString("alert_zone", "Islas Canarias") ?: "Islas Canarias"
        val desc = prefs.getString("alert_desc", "Sin avisos meteorológicos activos.") ?: "Sin avisos activos."

        val views = RemoteViews(context.packageName, R.layout.widget_aemet_alerts)

        val (bgDrawable, badgeText) = when (level.lowercase()) {
            "rojo" -> Pair(R.drawable.widget_background_alert_red, "AVISO ROJO")
            "naranja" -> Pair(R.drawable.widget_background_alert_orange, "AVISO NARANJA")
            "amarillo" -> Pair(R.drawable.widget_background_alert_yellow, "AVISO AMARILLO")
            else -> Pair(R.drawable.widget_background_alert_green, "SIN AVISOS")
        }

        views.setInt(R.id.widget_container, "setBackgroundResource", bgDrawable)
        views.setTextViewText(R.id.tv_alert_badge, badgeText)
        views.setTextViewText(R.id.tv_island_zone, "📍 $zone")
        views.setTextViewText(R.id.tv_alert_phenomenon, "⚠️ $phenomenon: $desc")

        val timeStr = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        views.setTextViewText(R.id.tv_updated_time, "Actualizado: $timeStr")

        views.setOnClickPendingIntent(R.id.widget_container, createTabPendingIntent(context, 2, 102))

        appWidgetManager.updateAppWidget(appWidgetIds, views)
    }

    // 4. Widget Playas y Condición Marina
    fun updateMarineWidget(context: Context) {
        val appWidgetManager = AppWidgetManager.getInstance(context)
        val component = ComponentName(context, MarineWidgetProvider::class.java)
        val appWidgetIds = appWidgetManager.getAppWidgetIds(component)
        if (appWidgetIds.isEmpty()) return

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val beach = prefs.getString("beach_name", "Playa de Las Canteras") ?: "Playa de Las Canteras"
        val wave = prefs.getFloat("beach_wave", 1.2f)
        val waterTemp = prefs.getFloat("beach_water_temp", 21.5f)
        val flag = prefs.getString("beach_flag", "🟢 Bandera Verde") ?: "🟢 Bandera Verde"
        val seaState = prefs.getString("beach_sea_state", "Marejadilla") ?: "Marejadilla"
        val windSpeed = prefs.getFloat("beach_wind_speed", 18f)
        val windDir = prefs.getString("beach_wind_dir", "NNE (Alisio)") ?: "NNE (Alisio)"

        val views = RemoteViews(context.packageName, R.layout.widget_marine)
        views.setTextViewText(R.id.tv_beach_name, "🏖️ $beach")
        views.setTextViewText(R.id.tv_bathing_flag, flag)
        views.setTextViewText(R.id.tv_wave_height, "🌊 Olas: ${String.format(Locale.US, "%.1f", wave)} m")
        views.setTextViewText(R.id.tv_water_temp, "🌡️ Agua: ${String.format(Locale.US, "%.1f", waterTemp)}°C")
        views.setTextViewText(R.id.tv_sea_state, "$seaState • Oleaje moderado")
        views.setTextViewText(R.id.tv_wind_info, "💨 Alisio\n${windSpeed.toInt()} km/h\n$windDir")

        views.setOnClickPendingIntent(R.id.widget_container, createTabPendingIntent(context, 1, 103))

        appWidgetManager.updateAppWidget(appWidgetIds, views)
    }

    // 5. Widget Calidad del Aire y Calima
    fun updateAirQualityWidget(context: Context) {
        val appWidgetManager = AppWidgetManager.getInstance(context)
        val component = ComponentName(context, AirQualityWidgetProvider::class.java)
        val appWidgetIds = appWidgetManager.getAppWidgetIds(component)
        if (appWidgetIds.isEmpty()) return

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val city = prefs.getString("aqi_city", "Canarias") ?: "Canarias"
        val pm25 = prefs.getFloat("aqi_pm25", 8.5f)
        val pm10 = prefs.getFloat("aqi_pm10", 16.0f)
        val aqiIndex = prefs.getInt("aqi_index", 0)
        val calima = prefs.getString("aqi_calima", "NONE") ?: "NONE"
        val alertMsg = prefs.getString("aqi_alert", "") ?: ""

        val (statusText, badgeText, emoji) = when {
            calima == "SEVERE" || pm10 > 100 -> Triple("Índice ICA: Calima Intensa 🌫️", "DESFAVORABLE", "🌫️")
            calima == "MODERATE" || pm10 > 50 -> Triple("Índice ICA: Calima Moderada", "REGULAR", "🌾")
            aqiIndex >= 3 -> Triple("Índice ICA: Calima o Polvo", "REGULAR", "🌤️")
            else -> Triple("Índice ICA: Buena (Excelente)", "BUENA", "🍃")
        }

        val recText = if (alertMsg.isNotEmpty()) alertMsg else if (calima != "NONE") "Usar mascarilla al aire libre si se es sensible." else "Ideal para realizar deportes al aire libre."

        val views = RemoteViews(context.packageName, R.layout.widget_air_quality)
        views.setTextViewText(R.id.tv_aqi_title, "🌪️ Aire y Calima • $city")
        views.setTextViewText(R.id.tv_aqi_badge, badgeText)
        views.setTextViewText(R.id.tv_aqi_status, statusText)
        views.setTextViewText(R.id.tv_particles_info, "PM2.5: ${String.format(Locale.US, "%.1f", pm25)} µg/m³ • PM10: ${String.format(Locale.US, "%.1f", pm10)} µg/m³")
        views.setTextViewText(R.id.tv_aqi_recommendation, recText)
        views.setTextViewText(R.id.tv_calima_icon, emoji)
        views.setTextViewText(R.id.tv_station_name, "Red Canaria Calidad del Aire")

        views.setOnClickPendingIntent(R.id.widget_container, createTabPendingIntent(context, 3, 104))

        appWidgetManager.updateAppWidget(appWidgetIds, views)
    }

    // 6. Widget Panorámico Clima + Alerta Zonal AEMET (4x1 / 4x2)
    fun updateWeatherAndAlertsWidget(context: Context) {
        val appWidgetManager = AppWidgetManager.getInstance(context)
        val component = ComponentName(context, WeatherAndAemetAlertsWidgetProvider::class.java)
        val appWidgetIds = appWidgetManager.getAppWidgetIds(component)
        if (appWidgetIds.isEmpty()) return

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val city = prefs.getString("weather_city", "Las Palmas de GC") ?: "Las Palmas de GC"
        val temp = prefs.getFloat("weather_temp", 23.5f)
        val condition = prefs.getString("weather_condition", "Soleado") ?: "Soleado"
        val icon = prefs.getString("weather_icon", "☀️") ?: "☀️"
        val maxTemp = prefs.getFloat("weather_max", 26f)
        val minTemp = prefs.getFloat("weather_min", 19f)

        val currentZone = prefs.getString("combo_zone_name", com.example.util.AemetZoneDetector.getAemetZoneForCity(city) ?: "Norte de Gran Canaria") ?: "Canarias"
        val alertLevel = prefs.getString("combo_alert_level", "Verde") ?: "Verde"
        val phenomenon = prefs.getString("combo_alert_phenomenon", "Sin avisos activos") ?: "Sin avisos activos"
        val alertInfo = prefs.getString("combo_alert_info", "Zona sin riesgo meteorológico") ?: "Zona sin riesgo"

        val views = RemoteViews(context.packageName, R.layout.widget_weather_and_alerts)

        // Sección Clima (Izquierda)
        views.setTextViewText(R.id.tv_combo_city, city)
        views.setTextViewText(R.id.tv_combo_temp, "${temp.toInt()}°")
        views.setTextViewText(R.id.tv_combo_weather_icon, icon)
        views.setTextViewText(R.id.tv_combo_condition, condition)
        views.setTextViewText(R.id.tv_combo_temp_range, "${maxTemp.toInt()}° / ${minTemp.toInt()}°")

        // Sección Aviso Zonal (Derecha)
        views.setTextViewText(R.id.tv_combo_zone_name, currentZone)

        val (badgeText, badgeColor, phenomenonIcon) = when (alertLevel.lowercase()) {
            "rojo" -> Triple("AVISO ROJO", 0xFFEF4444.toInt(), "🔴")
            "naranja" -> Triple("AVISO NARANJA", 0xFFF97316.toInt(), "🟠")
            "amarillo" -> Triple("AVISO AMARILLO", 0xFFFACC15.toInt(), "🟡")
            else -> Triple("SIN AVISOS", 0xFF34D399.toInt(), "🟢")
        }

        views.setTextViewText(R.id.tv_combo_alert_badge, badgeText)
        views.setTextColor(R.id.tv_combo_alert_badge, badgeColor)
        views.setTextViewText(R.id.tv_combo_alert_phenomenon, "$phenomenonIcon $phenomenon")
        views.setTextViewText(R.id.tv_combo_alert_info, alertInfo)

        // Navegación interactiva por secciones
        views.setOnClickPendingIntent(R.id.ll_weather_section, createTabPendingIntent(context, 0, 120))
        views.setOnClickPendingIntent(R.id.ll_alert_section, createTabPendingIntent(context, 2, 121))

        // Botón de refresco
        val refreshIntent = Intent(WeatherAndAemetAlertsWidgetProvider.ACTION_REFRESH_COMBO_WIDGET).apply {
            `package` = context.packageName
        }
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        views.setOnClickPendingIntent(R.id.btn_combo_refresh, PendingIntent.getBroadcast(context, 122, refreshIntent, flags))

        appWidgetManager.updateAppWidget(appWidgetIds, views)
    }

    fun updateAllWidgets(context: Context) {
        updateWeatherWidget(context)
        updateWeatherCompactWidget(context)
        updateWeatherAndAlertsWidget(context)
        updateAemetAlertsWidget(context)
        updateMarineWidget(context)
        updateAirQualityWidget(context)
    }

    private fun createTabPendingIntent(context: Context, targetTab: Int, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("TARGET_TAB", targetTab)
        }
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        return PendingIntent.getActivity(context, requestCode, intent, flags)
    }

    private fun createRefreshPendingIntent(context: Context, requestCode: Int): PendingIntent {
        val intent = Intent(WeatherCompactWidgetProvider.ACTION_REFRESH_WIDGET).apply {
            `package` = context.packageName
        }
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        return PendingIntent.getBroadcast(context, requestCode, intent, flags)
    }

    private fun getConditionLabel(condition: WeatherCondition): String {
        return when (condition) {
            WeatherCondition.SUNNY -> "Despejado / Soleado"
            WeatherCondition.CLOUDY -> "Nuboso / Intervalos"
            WeatherCondition.RAINY -> "Lluvia / Chubascos"
            WeatherCondition.SNOWY -> "Nieve en cumbres"
            WeatherCondition.STORM -> "Tormenta"
            WeatherCondition.CALIMA -> "Calima / Polvo sahariano"
        }
    }

    private fun getConditionEmoji(condition: WeatherCondition): String {
        return when (condition) {
            WeatherCondition.SUNNY -> "☀️"
            WeatherCondition.CLOUDY -> "⛅"
            WeatherCondition.RAINY -> "🌧️"
            WeatherCondition.SNOWY -> "❄️"
            WeatherCondition.STORM -> "🌩️"
            WeatherCondition.CALIMA -> "🌾"
        }
    }
}
