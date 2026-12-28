package com.example.data

import com.squareup.moshi.Json
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

// --- Open-Meteo Multi-Coordinate Batch DTOs ---

data class WindGridBatchResponseDto(
    val latitude: Double? = null,
    val longitude: Double? = null,
    val timezone: String? = null,
    val hourly: WindGridHourlyDto? = null
)

data class WindGridHourlyDto(
    val time: List<String>? = null,
    @Json(name = "wind_speed_10m") val windSpeed10m: List<Double?>? = null,
    @Json(name = "wind_direction_10m") val windDirection10m: List<Double?>? = null,
    @Json(name = "wind_gusts_10m") val windGusts10m: List<Double?>? = null
)

data class DustGridBatchResponseDto(
    val latitude: Double? = null,
    val longitude: Double? = null,
    val timezone: String? = null,
    val hourly: DustGridHourlyDto? = null
)

data class DustGridHourlyDto(
    val time: List<String>? = null,
    val dust: List<Double?>? = null,
    val pm10: List<Double?>? = null
)

// --- Domain Models for Interactive Wind & Tides Maps ---

enum class SatelliteSubTab(val label: String, val testTag: String) {
    SATELLITE("Satélite", "sat_subtab_satellite"),
    WIND("Viento", "sat_subtab_wind"),
    TIDES("Mareas", "sat_subtab_tides")
}

enum class WindLayer(val label: String) {
    SUSTAINED("Viento"),
    GUSTS("Rachas")
}

data class WindGridPoint(
    val lat: Double,
    val lon: Double,
    val mapX: Float,
    val mapY: Float,
    val windSpeeds: List<Double>,
    val windDirections: List<Double>,
    val windGusts: List<Double>
)

data class DustGridPoint(
    val name: String,
    val lat: Double,
    val lon: Double,
    val mapX: Float,
    val mapY: Float,
    val dustValues: List<Double>,
    val pm10Values: List<Double>
)

data class WindMapData(
    val times: List<String>,
    val currentHourIndex: Int,
    val gridPoints: List<WindGridPoint>,
    val dustPoints: List<DustGridPoint>,
    val fetchedAtMillis: Long,
    val isFromStaleCache: Boolean = false
)

data class WindInterpolationResult(
    val speedKmh: Double,
    val gustKmh: Double,
    val directionDeg: Double,
    val uComponent: Double,
    val vComponent: Double
)

data class DustInterpolationResult(
    val dustUgM3: Double,
    val pm10UgM3: Double
)

sealed interface WindMapUiState {
    data object Idle : WindMapUiState
    data object Loading : WindMapUiState
    data class Success(val data: WindMapData) : WindMapUiState
    data class Error(val message: String) : WindMapUiState
}

// --- Tides Domain Models ---

enum class TideNodeType(val label: String) {
    PORT("Puerto"),
    BEACH("Playa")
}

enum class TideTrend(val label: String, val symbol: String) {
    RISING("Subiendo", "↑"),
    FALLING("Bajando", "↓"),
    HIGH("Pleamar", "≈"),
    LOW("Bajamar", "▁")
}

data class TideCurvePoint(
    val hourOfDay: Float,
    val heightMeters: Double
)

data class TideStateSnapshot(
    val currentHeightMeters: Double,
    val trend: TideTrend,
    val nextPleamarTime: String?,
    val nextPleamarHeight: Double?,
    val nextBajamarTime: String?,
    val nextBajamarHeight: Double?,
    val curvePoints: List<TideCurvePoint>,
    val currentHourFraction: Float
)

data class TideMapNode(
    val id: String,
    val name: String,
    val island: String,
    val type: TideNodeType,
    val lat: Double,
    val lon: Double,
    val mapX: Float,
    val mapY: Float,
    val beachId: String? = null,
    val source: String, // "IHM" or "Open-Meteo"
    val allTides: List<TideInfo>,
    val snapshot: TideStateSnapshot
)

data class TideMapData(
    val nodes: List<TideMapNode>,
    val fetchedAtMillis: Long,
    val isFromStaleCache: Boolean = false
)

sealed interface TideMapUiState {
    data object Idle : TideMapUiState
    data object Loading : TideMapUiState
    data class Success(val data: TideMapData) : TideMapUiState
    data class Error(val message: String) : TideMapUiState
}

// --- Pure Spatial & Mathematical Helpers ---

/**
 * Inverse Distance Weighting (power 2) interpolation of wind vectors (u, v).
 * Uses trigonometric components so wind angles wrapping across 359° <-> 0° average properly.
 * Convention matches meteorology: `directionDeg` is where the wind blows FROM (0° = N, 90° = E).
 */
fun interpolateWindAt(
    lat: Double,
    lon: Double,
    points: List<WindGridPoint>,
    hourIndex: Int
): WindInterpolationResult {
    if (points.isEmpty()) {
        return WindInterpolationResult(0.0, 0.0, 0.0, 0.0, 0.0)
    }

    var weightSum = 0.0
    var uSum = 0.0
    var vSum = 0.0
    var speedSum = 0.0
    var gustSum = 0.0

    for (pt in points) {
        val idx = hourIndex.coerceIn(0, (pt.windSpeeds.size - 1).coerceAtLeast(0))
        val speed = pt.windSpeeds.getOrElse(idx) { 0.0 }
        val gust = pt.windGusts.getOrElse(idx) { speed }
        val fromDeg = pt.windDirections.getOrElse(idx) { 0.0 }

        // Vector pointing WHERE the wind is blowing TO
        val toRad = ((fromDeg + 180.0) * PI) / 180.0
        val u = speed * sin(toRad) // eastward component
        val v = speed * cos(toRad) // northward component

        val dLat = lat - pt.lat
        val dLon = (lon - pt.lon) * cos(lat * PI / 180.0)
        val distSq = dLat * dLat + dLon * dLon

        if (distSq < 1e-8) {
            return WindInterpolationResult(
                speedKmh = speed,
                gustKmh = gust,
                directionDeg = ((fromDeg % 360.0) + 360.0) % 360.0,
                uComponent = u,
                vComponent = v
            )
        }

        val weight = 1.0 / distSq.pow(1.0) // power 2 of distance
        weightSum += weight
        uSum += weight * u
        vSum += weight * v
        speedSum += weight * speed
        gustSum += weight * gust
    }

    if (weightSum <= 0.0) {
        return WindInterpolationResult(0.0, 0.0, 0.0, 0.0, 0.0)
    }

    val uAvg = uSum / weightSum
    val vAvg = vSum / weightSum
    val speedAvg = speedSum / weightSum
    val gustAvg = gustSum / weightSum
    val vecMag = sqrt(uAvg * uAvg + vAvg * vAvg)

    val fromDeg = if (vecMag > 0.05) {
        val toDeg = atan2(uAvg, vAvg) * 180.0 / PI
        (((toDeg + 180.0) % 360.0) + 360.0) % 360.0
    } else {
        0.0
    }

    return WindInterpolationResult(
        speedKmh = speedAvg,
        gustKmh = gustAvg,
        directionDeg = fromDeg,
        uComponent = uAvg,
        vComponent = vAvg
    )
}

fun interpolateDustAt(
    lat: Double,
    lon: Double,
    points: List<DustGridPoint>,
    hourIndex: Int
): DustInterpolationResult {
    if (points.isEmpty()) return DustInterpolationResult(0.0, 0.0)

    var weightSum = 0.0
    var dustSum = 0.0
    var pm10Sum = 0.0

    for (pt in points) {
        val idx = hourIndex.coerceIn(0, (pt.dustValues.size - 1).coerceAtLeast(0))
        val dust = pt.dustValues.getOrElse(idx) { 0.0 }
        val pm10 = pt.pm10Values.getOrElse(idx) { 0.0 }

        val dLat = lat - pt.lat
        val dLon = (lon - pt.lon) * cos(lat * PI / 180.0)
        val distSq = dLat * dLat + dLon * dLon
        if (distSq < 1e-8) {
            return DustInterpolationResult(dust, pm10)
        }
        val weight = 1.0 / distSq
        weightSum += weight
        dustSum += weight * dust
        pm10Sum += weight * pm10
    }

    if (weightSum <= 0.0) return DustInterpolationResult(0.0, 0.0)
    return DustInterpolationResult(dustSum / weightSum, pm10Sum / weightSum)
}

/**
 * Computes current estimated tide height, trend, next pleamar/bajamar, and 24h curve
 * from a list of [TideInfo] extrema (IHM or Open-Meteo extracted).
 *
 * @param tides Extrema for today (and optionally tomorrow) with times like "HH:mm" or ISO timestamps.
 * @param currentHourFraction Local Canary hour fraction in [0.0, 24.0).
 */
fun computeCurrentTideState(
    tides: List<TideInfo>,
    currentHourFraction: Float
): TideStateSnapshot {
    val parsed = tides.mapNotNull { tide ->
        val hhmm = extractHourFraction(tide.time) ?: return@mapNotNull null
        val isHigh = tide.type.contains("plea", ignoreCase = true) ||
            tide.type.contains("high", ignoreCase = true)
        val formattedTime = formatTimeHhMm(tide.time)
        ParsedExtrema(
            hourFraction = hhmm,
            displayTime = formattedTime,
            height = tide.height,
            isHigh = isHigh
        )
    }.sortedBy { it.hourFraction }

    if (parsed.isEmpty()) {
        return TideStateSnapshot(
            currentHeightMeters = 0.0,
            trend = TideTrend.LOW,
            nextPleamarTime = null,
            nextPleamarHeight = null,
            nextBajamarTime = null,
            nextBajamarHeight = null,
            curvePoints = emptyList(),
            currentHourFraction = currentHourFraction
        )
    }

    // Wrap extrema by ±12.42h (semi-diurnal lunar tide) at boundaries if needed
    val extended = buildExtendedExtrema(parsed)

    val prev = extended.lastOrNull { it.hourFraction <= currentHourFraction } ?: extended.first()
    val next = extended.firstOrNull { it.hourFraction > currentHourFraction } ?: extended.last()

    val span = (next.hourFraction - prev.hourFraction).coerceAtLeast(0.01f)
    val t = ((currentHourFraction - prev.hourFraction) / span).coerceIn(0f, 1f)
    val cosWeight = (1.0 - cos(PI * t)) * 0.5
    val currentHeight = prev.height + (next.height - prev.height) * cosWeight

    val nearMinutes = minOf(
        (currentHourFraction - prev.hourFraction) * 60f,
        (next.hourFraction - currentHourFraction) * 60f
    )
    val trend = when {
        nearMinutes in 0f..22f -> {
            val closest = if ((currentHourFraction - prev.hourFraction) <= (next.hourFraction - currentHourFraction)) prev else next
            if (closest.isHigh) TideTrend.HIGH else TideTrend.LOW
        }
        next.height >= prev.height -> TideTrend.RISING
        else -> TideTrend.FALLING
    }

    val nextHigh = parsed.firstOrNull { it.isHigh && it.hourFraction >= currentHourFraction }
        ?: parsed.firstOrNull { it.isHigh }
    val nextLow = parsed.firstOrNull { !it.isHigh && it.hourFraction >= currentHourFraction }
        ?: parsed.firstOrNull { !it.isHigh }

    // Build smooth 24h sinusoidal curve (49 points: every 30 minutes)
    val curve = (0..48).map { step ->
        val h = step * 0.5f
        val p = extended.lastOrNull { it.hourFraction <= h } ?: extended.first()
        val n = extended.firstOrNull { it.hourFraction > h } ?: extended.last()
        val s = (n.hourFraction - p.hourFraction).coerceAtLeast(0.01f)
        val frac = ((h - p.hourFraction) / s).coerceIn(0f, 1f)
        val w = (1.0 - cos(PI * frac)) * 0.5
        TideCurvePoint(h, p.height + (n.height - p.height) * w)
    }

    return TideStateSnapshot(
        currentHeightMeters = currentHeight,
        trend = trend,
        nextPleamarTime = nextHigh?.displayTime,
        nextPleamarHeight = nextHigh?.height,
        nextBajamarTime = nextLow?.displayTime,
        nextBajamarHeight = nextLow?.height,
        curvePoints = curve,
        currentHourFraction = currentHourFraction
    )
}

private data class ParsedExtrema(
    val hourFraction: Float,
    val displayTime: String,
    val height: Double,
    val isHigh: Boolean
)

private fun buildExtendedExtrema(sorted: List<ParsedExtrema>): List<ParsedExtrema> {
    val result = sorted.toMutableList()
    val first = sorted.first()
    val last = sorted.last()
    val avgHigh = sorted.filter { it.isHigh }.map { it.height }.average().takeIf { !it.isNaN() } ?: first.height
    val avgLow = sorted.filter { !it.isHigh }.map { it.height }.average().takeIf { !it.isNaN() } ?: last.height

    // Add mirrored boundary ~6.21h outside first/last if day edges aren't covered
    if (first.hourFraction > 0.25f) {
        val prevIsHigh = !first.isHigh
        result.add(
            0,
            ParsedExtrema(
                hourFraction = first.hourFraction - 6.21f,
                displayTime = "",
                height = if (prevIsHigh) avgHigh else avgLow,
                isHigh = prevIsHigh
            )
        )
    }
    if (last.hourFraction < 23.75f) {
        val nextIsHigh = !last.isHigh
        result.add(
            ParsedExtrema(
                hourFraction = last.hourFraction + 6.21f,
                displayTime = "",
                height = if (nextIsHigh) avgHigh else avgLow,
                isHigh = nextIsHigh
            )
        )
    }
    return result.sortedBy { it.hourFraction }
}

private fun extractHourFraction(rawTime: String): Float? {
    val clean = rawTime.trim()
    val hhmmPart = when {
        clean.contains("T") -> clean.substringAfter("T").take(5)
        clean.contains(" ") -> clean.substringAfter(" ").take(5)
        else -> clean.take(5)
    }
    val parts = hhmmPart.split(":")
    if (parts.size < 2) return null
    val h = parts[0].toIntOrNull() ?: return null
    val m = parts[1].toIntOrNull() ?: return null
    if (h !in 0..23 || m !in 0..59) return null
    return h + m / 60f
}

private fun formatTimeHhMm(rawTime: String): String {
    val clean = rawTime.trim()
    return when {
        clean.contains("T") -> clean.substringAfter("T").take(5)
        clean.contains(" ") -> clean.substringAfter(" ").take(5)
        else -> clean.take(5)
    }
}
