package com.example.repository

import android.util.Log
import com.example.data.TideMapData
import com.example.data.TideMapNode
import com.example.data.TideNodeType
import com.example.data.computeCurrentTideState
import com.example.service.ErrorControlService
import com.example.util.CanaryMapProjection
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.TimeZone

data class TideCatalogEntry(
    val id: String,
    val name: String,
    val island: String,
    val type: TideNodeType,
    val lat: Double,
    val lon: Double,
    val beachId: String? = null
)

class TideMapRepository(
    private val weatherRepository: WeatherRepository
) {
    companion object {
        private const val TAG = "TideMapRepository"
        private const val CACHE_TTL_MS = 30 * 60 * 1000L // 30 minutes
        private const val MAX_CONCURRENT_REQUESTS = 4

        /**
         * Reference Canary Islands ports (one primary port per island + Los Cristianos)
         * and iconic beaches with verified IDs from assets/playas.csv.
         */
        val CATALOG: List<TideCatalogEntry> = listOf(
            // --- Puertos de referencia ---
            TideCatalogEntry("port_lpgc", "Puerto de Las Palmas", "Gran Canaria", TideNodeType.PORT, 28.140, -15.415),
            TideCatalogEntry("port_arrecife", "Puerto de Arrecife", "Lanzarote", TideNodeType.PORT, 28.958, -13.545),
            TideCatalogEntry("port_rosario", "Puerto del Rosario", "Fuerteventura", TideNodeType.PORT, 28.498, -13.855),
            TideCatalogEntry("port_sctf", "Puerto de S/C de Tenerife", "Tenerife", TideNodeType.PORT, 28.468, -16.245),
            TideCatalogEntry("port_cristianos", "Puerto de Los Cristianos", "Tenerife", TideNodeType.PORT, 28.049, -16.718),
            TideCatalogEntry("port_ssgomera", "Puerto de S/S de La Gomera", "La Gomera", TideNodeType.PORT, 28.091, -17.109),
            TideCatalogEntry("port_sclp", "Puerto de S/C de La Palma", "La Palma", TideNodeType.PORT, 28.678, -17.764),
            TideCatalogEntry("port_estaca", "Puerto de La Estaca", "El Hierro", TideNodeType.PORT, 27.783, -17.899),

            // --- Playas emblemáticas (IDs exactos de playas.csv) ---
            TideCatalogEntry("beach_canteras", "Playa de Las Canteras", "Gran Canaria", TideNodeType.BEACH, 28.140, -15.436, beachId = "323086204"),
            TideCatalogEntry("beach_maspalomas", "Playa de Maspalomas", "Gran Canaria", TideNodeType.BEACH, 27.736, -15.584, beachId = "324091700"),
            TideCatalogEntry("beach_famara", "Playa de Famara", "Lanzarote", TideNodeType.BEACH, 29.118, -13.562, beachId = "210041700"),
            TideCatalogEntry("beach_papagayo", "El Papagayo", "Lanzarote", TideNodeType.BEACH, 28.839, -13.788, beachId = "213056500"),
            TideCatalogEntry("beach_corralejo", "Playa de Corralejo", "Fuerteventura", TideNodeType.BEACH, 28.739, -13.868, beachId = "103006100"),
            TideCatalogEntry("beach_cofete", "Playa de Cofete", "Fuerteventura", TideNodeType.BEACH, 28.113, -14.382, beachId = "104015900"),
            TideCatalogEntry("beach_teresitas", "Playa de Las Teresitas", "Tenerife", TideNodeType.BEACH, 28.508, -16.187, beachId = "778235700"),
            TideCatalogEntry("beach_tejita", "Playa de La Tejita", "Tenerife", TideNodeType.BEACH, 28.032, -16.556, beachId = "765197900"),
            TideCatalogEntry("beach_calera", "Playa de La Calera", "La Gomera", TideNodeType.BEACH, 28.094, -17.341, beachId = "439119500"),
            TideCatalogEntry("beach_puerto_naos", "Playa de Puerto Naos", "La Palma", TideNodeType.BEACH, 28.585, -17.910, beachId = "648146400"),
            TideCatalogEntry("beach_nogales", "Playa de Nogales", "La Palma", TideNodeType.BEACH, 28.759, -17.741, beachId = "651151200"),
            TideCatalogEntry("beach_verodal", "Playa de El Verodal", "El Hierro", TideNodeType.BEACH, 27.748, -18.152, beachId = "541124100")
        )
    }

    @Volatile
    private var cachedData: TideMapData? = null

    suspend fun fetchTideMapData(forceRefresh: Boolean = false): Result<TideMapData> =
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val hourFrac = currentCanaryHourFraction()
            val currentCache = cachedData

            if (!forceRefresh && currentCache != null && (now - currentCache.fetchedAtMillis) < CACHE_TTL_MS) {
                val refreshedSnapshots = currentCache.nodes.map { node ->
                    node.copy(snapshot = computeCurrentTideState(node.allTides, hourFrac))
                }
                return@withContext Result.success(
                    currentCache.copy(nodes = refreshedSnapshots, isFromStaleCache = false)
                )
            }

            try {
                val semaphore = Semaphore(MAX_CONCURRENT_REQUESTS)
                val nodes = coroutineScope {
                    CATALOG.map { entry ->
                        async {
                            semaphore.withPermit {
                                fetchSingleNode(entry, hourFrac)
                            }
                        }
                    }.awaitAll().filterNotNull()
                }

                if (nodes.isEmpty()) {
                    throw IllegalStateException("No se pudieron cargar datos de mareas en Canarias")
                }

                val data = TideMapData(
                    nodes = nodes,
                    fetchedAtMillis = now,
                    isFromStaleCache = false
                )
                cachedData = data
                Result.success(data)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Error fetching tide map data", e)
                ErrorControlService.reportCriticalError("Mapa de Mareas", e)
                if (currentCache != null) {
                    val refreshed = currentCache.nodes.map { node ->
                        node.copy(snapshot = computeCurrentTideState(node.allTides, hourFrac))
                    }
                    Result.success(currentCache.copy(nodes = refreshed, isFromStaleCache = true))
                } else {
                    Result.failure(e)
                }
            }
        }

    private suspend fun fetchSingleNode(entry: TideCatalogEntry, hourFrac: Float): TideMapNode? {
        return try {
            val (_, tides) = weatherRepository.fetchMarineWeather(entry.lat, entry.lon)
            if (tides.isEmpty()) return null
            val source = tides.firstOrNull()?.source ?: "Open-Meteo"
            val (mx, my) = CanaryMapProjection.latLonToMap(entry.lat, entry.lon)
            TideMapNode(
                id = entry.id,
                name = entry.name,
                island = entry.island,
                type = entry.type,
                lat = entry.lat,
                lon = entry.lon,
                mapX = mx,
                mapY = my,
                beachId = entry.beachId,
                source = source,
                allTides = tides,
                snapshot = computeCurrentTideState(tides, hourFrac)
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Failed tide node ${entry.name}", e)
            null
        }
    }

    fun currentCanaryHourFraction(): Float {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("Atlantic/Canary"))
        return cal.get(Calendar.HOUR_OF_DAY) + cal.get(Calendar.MINUTE) / 60f
    }
}
