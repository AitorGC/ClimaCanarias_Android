package com.example.util

import kotlin.math.roundToInt

/**
 * Calibrated 2D affine projection mapping real WGS84 coordinates (lat, lon)
 * onto the 1000×440 vector space used by [AemetCanaryMapData].
 *
 * Calibrated by ordinary least squares over 21 unambiguous coastal landmarks
 * across all 7 main Canary Islands (RMS error ≈ 3.31 map units, ~0.3% of width).
 */
object CanaryMapProjection {
    const val MAP_WIDTH = AemetCanaryMapData.MAP_WIDTH
    const val MAP_HEIGHT = AemetCanaryMapData.MAP_HEIGHT

    // x = AX * lon + BX * lat + CX
    private const val AX = 170.413574
    private const val BX = 18.832239
    private const val CX = 2658.261636

    // y = AY * lon + BY * lat + CY
    private const val AY = 17.626032
    private const val BY = -185.587123
    private const val CY = 5778.278837

    private const val DET = AX * BY - BX * AY

    fun latLonToMap(lat: Double, lon: Double): Pair<Float, Float> {
        val x = AX * lon + BX * lat + CX
        val y = AY * lon + BY * lat + CY
        return x.toFloat() to y.toFloat()
    }

    /**
     * Exact inverse affine transform mapping canvas coordinates (x, y) back to (lat, lon).
     */
    fun mapToLatLon(x: Float, y: Float): Pair<Double, Double> {
        val dx = x.toDouble() - CX
        val dy = y.toDouble() - CY
        val lon = (BY * dx - BX * dy) / DET
        val lat = (-AY * dx + AX * dy) / DET
        return lat to lon
    }

    fun degToCardinal(degrees: Double): String {
        val normalized = ((degrees % 360.0) + 360.0) % 360.0
        val directions = arrayOf(
            "N", "NNE", "NE", "ENE",
            "E", "ESE", "SE", "SSE",
            "S", "SSO", "SO", "OSO",
            "O", "ONO", "NO", "NNO"
        )
        val index = ((normalized + 11.25) / 22.5).toInt() % 16
        return directions[index]
    }

    data class BeaufortInfo(
        val level: Int,
        val label: String,
        val colorArgb: Long
    )

    fun beaufortForKmh(kmh: Double): BeaufortInfo {
        val v = kmh.coerceAtLeast(0.0)
        return when {
            v < 1.0 -> BeaufortInfo(0, "Calma", 0xFF90CAF9)
            v < 6.0 -> BeaufortInfo(1, "Ventolina", 0xFF4FC3F7)
            v < 12.0 -> BeaufortInfo(2, "Brisa muy débil", 0xFF26C6DA)
            v < 20.0 -> BeaufortInfo(3, "Brisa débil", 0xFF26A69A)
            v < 29.0 -> BeaufortInfo(4, "Brisa moderada", 0xFF66BB6A)
            v < 39.0 -> BeaufortInfo(5, "Brisa fresca", 0xFFD4E157)
            v < 50.0 -> BeaufortInfo(6, "Viento fresco", 0xFFFFCA28)
            v < 62.0 -> BeaufortInfo(7, "Viento fuerte", 0xFFFFA726)
            v < 75.0 -> BeaufortInfo(8, "Temporal", 0xFFFF7043)
            v < 89.0 -> BeaufortInfo(9, "Temporal fuerte", 0xFFEF5350)
            v < 103.0 -> BeaufortInfo(10, "Temporal muy fuerte", 0xFFE53935)
            v < 118.0 -> BeaufortInfo(11, "Borrasca violenta", 0xFFAB47BC)
            else -> BeaufortInfo(12, "Huracanado", 0xFF7B1FA2)
        }
    }

    /**
     * Smooth color ramp ARGB value for wind speed (km/h) heatmap rendering.
     */
    fun windSpeedToColorArgb(kmh: Double, alpha: Float = 0.72f): Int {
        data class Stop(val speed: Double, val r: Int, val g: Int, val b: Int)
        val stops = arrayOf(
            Stop(0.0, 24, 90, 157),     // Deep calm blue
            Stop(10.0, 38, 166, 214),   // Light breeze cyan
            Stop(22.0, 38, 198, 168),   // Moderate trade wind teal
            Stop(35.0, 156, 214, 78),   // Fresh lime
            Stop(50.0, 255, 214, 48),   // Strong yellow
            Stop(65.0, 255, 136, 32),   // Gale orange
            Stop(82.0, 235, 58, 52),    // Storm red
            Stop(105.0, 168, 42, 184)   // Violent magenta
        )
        val clamped = kmh.coerceIn(stops.first().speed, stops.last().speed)
        var lower = stops.first()
        var upper = stops.last()
        for (i in 0 until stops.lastIndex) {
            if (clamped >= stops[i].speed && clamped <= stops[i + 1].speed) {
                lower = stops[i]
                upper = stops[i + 1]
                break
            }
        }
        val span = (upper.speed - lower.speed).coerceAtLeast(0.001)
        val t = ((clamped - lower.speed) / span).coerceIn(0.0, 1.0)
        val r = (lower.r + (upper.r - lower.r) * t).roundToInt().coerceIn(0, 255)
        val g = (lower.g + (upper.g - lower.g) * t).roundToInt().coerceIn(0, 255)
        val b = (lower.b + (upper.b - lower.b) * t).roundToInt().coerceIn(0, 255)
        val a = (alpha.coerceIn(0f, 1f) * 255f).roundToInt().coerceIn(0, 255)
        return (a shl 24) or (r shl 16) or (g shl 8) or b
    }

    data class CalimaStatus(
        val label: String,
        val severity: Int, // 0..4
        val colorArgb: Long
    )

    fun classifyCalima(dustUgM3: Double?, pm10UgM3: Double?): CalimaStatus {
        val dust = dustUgM3 ?: 0.0
        val pm10 = pm10UgM3 ?: 0.0
        val effective = maxOf(dust, pm10)
        return when {
            effective >= 250.0 -> CalimaStatus("Muy intensa", 4, 0xFF8D4004)
            effective >= 120.0 -> CalimaStatus("Intensa", 3, 0xFFBF6516)
            effective >= 60.0 -> CalimaStatus("Moderada", 2, 0xFFD98E2B)
            effective >= 28.0 -> CalimaStatus("Ligera", 1, 0xFFE6BE6A)
            else -> CalimaStatus("Sin calima", 0, 0xFF4CAF50)
        }
    }
}

enum class MapCameraPreset(
    val shortLabel: String,
    val fullName: String,
    val centerX: Float,
    val centerY: Float,
    val scale: Float
) {
    ALL("Todo", "Archipiélago Canario", 500f, 220f, 1.0f),
    PROV_LP("Prov. LP", "Provincia de Las Palmas", 715f, 232f, 1.75f),
    PROV_TF("Prov. TF", "Provincia de S/C de Tenerife", 275f, 224f, 1.95f),
    GRAN_CANARIA("GC", "Gran Canaria", 526f, 318f, 3.6f),
    TENERIFE("TF", "Tenerife", 379f, 240f, 3.2f),
    LANZAROTE("LZ", "Lanzarote", 876f, 148f, 3.6f),
    FUERTEVENTURA("FV", "Fuerteventura", 777f, 260f, 2.9f),
    LA_PALMA("LP", "La Palma", 158f, 144f, 4.0f),
    LA_GOMERA("LG", "La Gomera", 252f, 257f, 4.3f),
    EL_HIERRO("EH", "El Hierro", 108f, 313f, 4.3f);

    fun matchesIsland(islandName: String): Boolean {
        val norm = islandName.lowercase()
        return when (this) {
            ALL -> true
            PROV_LP -> norm.contains("gran canaria") || norm.contains("fuerteventura") || norm.contains("lanzarote") || norm.contains("graciosa")
            PROV_TF -> norm.contains("tenerife") || norm.contains("palma") || norm.contains("gomera") || norm.contains("hierro")
            GRAN_CANARIA -> norm.contains("gran canaria")
            TENERIFE -> norm.contains("tenerife")
            LANZAROTE -> norm.contains("lanzarote") || norm.contains("graciosa")
            FUERTEVENTURA -> norm.contains("fuerteventura")
            LA_PALMA -> norm.contains("palma")
            LA_GOMERA -> norm.contains("gomera")
            EL_HIERRO -> norm.contains("hierro")
        }
    }
}
