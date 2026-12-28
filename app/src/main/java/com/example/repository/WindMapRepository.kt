package com.example.repository

import android.util.Log
import com.example.data.DustGridPoint
import com.example.data.WeatherApiClient
import com.example.data.WindGridPoint
import com.example.data.WindMapData
import com.example.service.ErrorControlService
import com.example.util.CanaryMapProjection
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class WindMapRepository {

    companion object {
        private const val TAG = "WindMapRepository"
        private const val CACHE_TTL_MS = 20 * 60 * 1000L // 20 minutes

        // 8 longitudes × 6 latitudes = 48 grid points covering the entire Canary archipelago & surrounding ocean
        val WIND_GRID_COORDS: List<Pair<Double, Double>> by lazy {
            val lats = listOf(27.50, 27.88, 28.26, 28.64, 29.02, 29.40)
            val lons = listOf(-18.30, -17.58, -16.86, -16.14, -15.42, -14.70, -13.98, -13.26)
            buildList {
                for (lat in lats) {
                    for (lon in lons) {
                        add(lat to lon)
                    }
                }
            }
        }

        // Island center stations for Saharan dust / PM10 (calima) batch query
        val ISLAND_DUST_STATIONS: List<Triple<String, Double, Double>> = listOf(
            Triple("El Hierro", 27.74, -18.02),
            Triple("La Gomera", 28.11, -17.22),
            Triple("La Palma", 28.68, -17.85),
            Triple("Tenerife", 28.30, -16.52),
            Triple("Gran Canaria", 27.95, -15.58),
            Triple("Fuerteventura", 28.35, -14.02),
            Triple("Lanzarote", 29.04, -13.63),
            Triple("La Graciosa", 29.25, -13.50)
        )
    }

    @Volatile
    private var cachedData: WindMapData? = null

    suspend fun fetchWindMapData(forceRefresh: Boolean = false): Result<WindMapData> =
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val currentCache = cachedData
            if (!forceRefresh && currentCache != null && (now - currentCache.fetchedAtMillis) < CACHE_TTL_MS) {
                return@withContext Result.success(
                    currentCache.copy(
                        currentHourIndex = resolveCurrentHourIndex(currentCache.times),
                        isFromStaleCache = false
                    )
                )
            }

            try {
                val (windRes, dustRes) = coroutineScope {
                    val windDeferred = async {
                        val url = WeatherApiClient.buildWindGridBatchUrl(WIND_GRID_COORDS)
                        WeatherApiClient.api.getWindGridBatch(url)
                    }
                    val dustDeferred = async {
                        try {
                            val coords = ISLAND_DUST_STATIONS.map { it.second to it.third }
                            val url = WeatherApiClient.buildDustGridBatchUrl(coords)
                            WeatherApiClient.api.getDustGridBatch(url)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            Log.w(TAG, "Air quality calima batch failed; continuing with wind only", e)
                            emptyList()
                        }
                    }
                    windDeferred.await() to dustDeferred.await()
                }

                if (windRes.isEmpty()) {
                    throw IllegalStateException("Open-Meteo devolvió una rejilla de viento vacía")
                }

                val referenceTimes = windRes.firstOrNull { !it.hourly?.time.isNullOrEmpty() }
                    ?.hourly?.time.orEmpty()
                if (referenceTimes.isEmpty()) {
                    throw IllegalStateException("Open-Meteo no incluyó marcas horarias de viento")
                }

                val gridPoints = windRes.mapIndexedNotNull { idx, dto ->
                    val fallbackCoord = WIND_GRID_COORDS.getOrNull(idx) ?: return@mapIndexedNotNull null
                    val lat = dto.latitude ?: fallbackCoord.first
                    val lon = dto.longitude ?: fallbackCoord.second
                    val hourly = dto.hourly ?: return@mapIndexedNotNull null
                    val speeds = hourly.windSpeed10m?.map { it ?: 0.0 } ?: return@mapIndexedNotNull null
                    val dirs = hourly.windDirection10m?.map { it ?: 0.0 } ?: List(speeds.size) { 0.0 }
                    val gusts = hourly.windGusts10m?.mapIndexed { i, g -> g ?: speeds.getOrElse(i) { 0.0 } }
                        ?: speeds
                    val (mx, my) = CanaryMapProjection.latLonToMap(fallbackCoord.first, fallbackCoord.second)
                    WindGridPoint(
                        lat = lat,
                        lon = lon,
                        mapX = mx,
                        mapY = my,
                        windSpeeds = speeds,
                        windDirections = dirs,
                        windGusts = gusts
                    )
                }

                val dustPoints = dustRes.mapIndexedNotNull { idx, dto ->
                    val station = ISLAND_DUST_STATIONS.getOrNull(idx) ?: return@mapIndexedNotNull null
                    val hourly = dto.hourly ?: return@mapIndexedNotNull null
                    val dusts = hourly.dust?.map { it ?: 0.0 } ?: List(referenceTimes.size) { 0.0 }
                    val pm10s = hourly.pm10?.map { it ?: 0.0 } ?: List(referenceTimes.size) { 0.0 }
                    val (mx, my) = CanaryMapProjection.latLonToMap(station.second, station.third)
                    DustGridPoint(
                        name = station.first,
                        lat = station.second,
                        lon = station.third,
                        mapX = mx,
                        mapY = my,
                        dustValues = dusts,
                        pm10Values = pm10s
                    )
                }

                val data = WindMapData(
                    times = referenceTimes,
                    currentHourIndex = resolveCurrentHourIndex(referenceTimes),
                    gridPoints = gridPoints,
                    dustPoints = dustPoints,
                    fetchedAtMillis = now,
                    isFromStaleCache = false
                )
                cachedData = data
                Result.success(data)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Error fetching wind grid", e)
                ErrorControlService.reportCriticalError("Mapa de Viento", e)
                if (currentCache != null) {
                    Result.success(
                        currentCache.copy(
                            currentHourIndex = resolveCurrentHourIndex(currentCache.times),
                            isFromStaleCache = true
                        )
                    )
                } else {
                    Result.failure(e)
                }
            }
        }

    fun resolveCurrentHourIndex(times: List<String>): Int {
        if (times.isEmpty()) return 0
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("Atlantic/Canary")
        }
        val currentPrefix = sdf.format(Date())
        val exact = times.indexOfFirst { it.startsWith(currentPrefix) }
        return if (exact >= 0) exact else 0
    }
}
