package com.example.repository

import android.content.Context
import android.content.SharedPreferences
import com.example.data.ExtremeAlertSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AllergySettings(
    val allergyGrass: Boolean = false,
    val allergyOlive: Boolean = false,
    val allergyMugwort: Boolean = false,
    val allergyAlder: Boolean = false,
    val allergyBirch: Boolean = false,
    val allergyRagweed: Boolean = false,
    val sensitiveToDust: Boolean = false,
    val warningThreshold: Int = 1
)

data class DailyWeatherNotificationSettings(
    val enabled: Boolean = false,
    val hour: Int = 8,
    val minute: Int = 0,
    val daysOfWeek: Set<Int> = setOf(1, 2, 3, 4, 5, 6, 7) // 1=Lunes .. 7=Domingo
)

class SettingsManager(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("allergy_settings", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<AllergySettings> = _settings.asStateFlow()

    private val _extremeSettings = MutableStateFlow(loadExtremeSettings())
    val extremeSettings: StateFlow<ExtremeAlertSettings> = _extremeSettings.asStateFlow()

    private val _dailySettings = MutableStateFlow(loadDailySettings())
    val dailySettings: StateFlow<DailyWeatherNotificationSettings> = _dailySettings.asStateFlow()

    private fun loadSettings(): AllergySettings {
        return AllergySettings(
            allergyGrass = prefs.getBoolean("allergy_grass", false),
            allergyOlive = prefs.getBoolean("allergy_olive", false),
            allergyMugwort = prefs.getBoolean("allergy_mugwort", false),
            allergyAlder = prefs.getBoolean("allergy_alder", false),
            allergyBirch = prefs.getBoolean("allergy_birch", false),
            allergyRagweed = prefs.getBoolean("allergy_ragweed", false),
            sensitiveToDust = prefs.getBoolean("sensitive_dust", false),
            warningThreshold = prefs.getInt("warning_threshold", 1)
        )
    }

    fun saveSettings(newSettings: AllergySettings) {
        prefs.edit().apply {
            putBoolean("allergy_grass", newSettings.allergyGrass)
            putBoolean("allergy_olive", newSettings.allergyOlive)
            putBoolean("allergy_mugwort", newSettings.allergyMugwort)
            putBoolean("allergy_alder", newSettings.allergyAlder)
            putBoolean("allergy_birch", newSettings.allergyBirch)
            putBoolean("allergy_ragweed", newSettings.allergyRagweed)
            putBoolean("sensitive_dust", newSettings.sensitiveToDust)
            putInt("warning_threshold", newSettings.warningThreshold)
        }.apply()
        _settings.value = newSettings
    }

    private fun loadExtremeSettings(): ExtremeAlertSettings {
        return ExtremeAlertSettings(
            enabled = prefs.getBoolean("extreme_enabled", true),
            notifyHighTemp = prefs.getBoolean("extreme_notify_temp", true),
            tempThreshold = prefs.getFloat("extreme_temp_thresh", 33.0f).toDouble(),
            notifyCalima = prefs.getBoolean("extreme_notify_calima", true),
            calimaPm10Threshold = prefs.getFloat("extreme_calima_thresh", 100.0f).toDouble(),
            notifyAemetAlerts = prefs.getBoolean("extreme_notify_aemet", true),
            orangeAndRedOnly = prefs.getBoolean("extreme_orange_red_only", true),
            quietHoursEnabled = prefs.getBoolean("extreme_quiet_hours", false),
            notifyUpcomingWarnings = prefs.getBoolean("extreme_notify_upcoming", true)
        )
    }

    fun saveExtremeSettings(newSettings: ExtremeAlertSettings) {
        prefs.edit().apply {
            putBoolean("extreme_enabled", newSettings.enabled)
            putBoolean("extreme_notify_temp", newSettings.notifyHighTemp)
            putFloat("extreme_temp_thresh", newSettings.tempThreshold.toFloat())
            putBoolean("extreme_notify_calima", newSettings.notifyCalima)
            putFloat("extreme_calima_thresh", newSettings.calimaPm10Threshold.toFloat())
            putBoolean("extreme_notify_aemet", newSettings.notifyAemetAlerts)
            putBoolean("extreme_orange_red_only", newSettings.orangeAndRedOnly)
            putBoolean("extreme_quiet_hours", newSettings.quietHoursEnabled)
            putBoolean("extreme_notify_upcoming", newSettings.notifyUpcomingWarnings)
        }.apply()
        _extremeSettings.value = newSettings
    }

    private fun loadDailySettings(): DailyWeatherNotificationSettings {
        val daysString = prefs.getString("daily_notif_days", "1,2,3,4,5,6,7") ?: "1,2,3,4,5,6,7"
        val days = daysString.split(",").mapNotNull { it.trim().toIntOrNull() }.toSet().ifEmpty {
            setOf(1, 2, 3, 4, 5, 6, 7)
        }
        return DailyWeatherNotificationSettings(
            enabled = prefs.getBoolean("daily_notif_enabled", true),
            hour = prefs.getInt("daily_notif_hour", 8),
            minute = prefs.getInt("daily_notif_minute", 0),
            daysOfWeek = days
        )
    }

    fun saveDailySettings(newSettings: DailyWeatherNotificationSettings) {
        prefs.edit().apply {
            putBoolean("daily_notif_enabled", newSettings.enabled)
            putInt("daily_notif_hour", newSettings.hour)
            putInt("daily_notif_minute", newSettings.minute)
            putString("daily_notif_days", newSettings.daysOfWeek.joinToString(","))
        }.apply()
        _dailySettings.value = newSettings
    }
}
