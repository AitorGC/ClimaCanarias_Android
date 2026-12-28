package com.example.data

enum class ExtremeAlertType {
    HIGH_TEMPERATURE,
    SEVERE_CALIMA,
    AEMET_ADVERSE_WEATHER
}

data class ExtremeWeatherAlert(
    val type: ExtremeAlertType,
    val cityName: String,
    val latitude: Double,
    val longitude: Double,
    val title: String,
    val message: String,
    val severityLevel: String = "INFO", // AMARILLO, NARANJA, ROJO, ALERTA
    val timestamp: Long = System.currentTimeMillis()
)

data class ExtremeAlertSettings(
    val enabled: Boolean = true,
    val notifyHighTemp: Boolean = true,
    val tempThreshold: Double = 33.0,
    val notifyCalima: Boolean = true,
    val calimaPm10Threshold: Double = 100.0,
    val notifyAemetAlerts: Boolean = true,
    val orangeAndRedOnly: Boolean = false, // If false, notify yellow, orange and red warnings
    val quietHoursEnabled: Boolean = false, // Skip sound between 23h - 08h unless red alert
    val notifyUpcomingWarnings: Boolean = true // Avisos previstos (esta noche y mañana)
)
