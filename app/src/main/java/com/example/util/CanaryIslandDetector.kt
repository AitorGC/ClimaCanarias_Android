package com.example.util

import com.example.data.AemetWarningDomainData
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class WarningTemporalStatus {
    ACTIVE,      // En curso actualmente
    TONIGHT,     // Hoy / Esta noche
    TOMORROW,    // Mañana
    UPCOMING     // Previsto para próximos días
}

data class WarningTemporalInfo(
    val status: WarningTemporalStatus,
    val badgeText: String,
    val timeRangeText: String,
    val formattedStart: String,
    val formattedEnd: String,
    val isFuture: Boolean,
    val isExpired: Boolean
)

data class IslandReference(
    val name: String,
    val mainCity: String,
    val latitude: Double,
    val longitude: Double
)

object CanaryIslandCoordinates {
    val ISLAND_CATALOG = listOf(
        IslandReference("Tenerife", "Santa Cruz de Tenerife", 28.4636, -16.2518),
        IslandReference("Gran Canaria", "Las Palmas de Gran Canaria", 28.1235, -15.4362),
        IslandReference("Lanzarote", "Arrecife", 28.9630, -13.5477),
        IslandReference("Fuerteventura", "Puerto del Rosario", 28.5004, -13.8627),
        IslandReference("La Palma", "Santa Cruz de La Palma", 28.6835, -17.7642),
        IslandReference("La Gomera", "San Sebastián de La Gomera", 28.0916, -17.1133),
        IslandReference("El Hierro", "Valverde", 27.8063, -17.9158),
        IslandReference("La Graciosa", "Caleta de Sebo", 29.2314, -13.5035)
    )

    fun getReferenceForIsland(islandName: String): IslandReference? {
        val clean = islandName.trim().lowercase(Locale.ROOT)
        return ISLAND_CATALOG.firstOrNull { it.name.lowercase(Locale.ROOT) == clean }
            ?: ISLAND_CATALOG.firstOrNull { clean.contains(it.name.lowercase(Locale.ROOT)) }
    }
}

object CanaryIslandDetector {

    /**
     * Determines the Canary Island corresponding to a given city name or coordinate set.
     */
    fun getIslandForLocation(cityName: String, lat: Double, lon: Double): String {
        // Bounding box checks for Canary Islands
        if (lon in -15.85..-15.30 && lat in 27.70..28.25) return "Gran Canaria"
        if (lon in -16.95..-16.10 && lat in 27.95..28.60) return "Tenerife"
        if (lon in -14.60..-13.80 && lat in 28.00..28.80) return "Fuerteventura"
        if (lon in -13.90..-13.30 && lat in 28.80..29.35) return "Lanzarote"
        if (lon in -18.05..-17.70 && lat in 28.40..28.90) return "La Palma"
        if (lon in -17.40..-17.05 && lat in 28.00..28.25) return "La Gomera"
        if (lon in -18.20..-17.85 && lat in 27.60..27.88) return "El Hierro"

        // Fallback: match by city name
        val nameLower = cityName.lowercase(Locale.ROOT)
        val islands = listOf("Gran Canaria", "Tenerife", "Fuerteventura", "Lanzarote", "La Palma", "La Gomera", "El Hierro")
        for (island in islands) {
            if (nameLower.contains(island.lowercase(Locale.ROOT))) return island
        }

        // Well-known municipalities in Canary Islands
        if (nameLower.contains("palmas") || nameLower.contains("telde") || nameLower.contains("maspalomas") ||
            nameLower.contains("arucas") || nameLower.contains("agüimes") || nameLower.contains("gáldar") ||
            nameLower.contains("ingenio") || nameLower.contains("mogán") || nameLower.contains("teror") ||
            nameLower.contains("san bartolomé de tirajana") || nameLower.contains("santa brígida")) {
            return "Gran Canaria"
        }

        if (nameLower.contains("cruz") || nameLower.contains("laguna") || nameLower.contains("orotava") ||
            nameLower.contains("arona") || nameLower.contains("adeje") || nameLower.contains("puerto de la cruz") ||
            nameLower.contains("los cristianos") || nameLower.contains("candelaria") || nameLower.contains("icod") ||
            nameLower.contains("realejos") || nameLower.contains("tacoronte") || nameLower.contains("guía de isora")) {
            return "Tenerife"
        }

        if (nameLower.contains("arrecife") || nameLower.contains("teguise") || nameLower.contains("tías") ||
            nameLower.contains("yaiza") || nameLower.contains("san bartolomé") || nameLower.contains("haría") ||
            nameLower.contains("playa blanca") || nameLower.contains("costa teguise")) {
            return "Lanzarote"
        }

        if (nameLower.contains("rosario") || nameLower.contains("corralejo") || nameLower.contains("oliva") ||
            nameLower.contains("pájara") || nameLower.contains("tuineje") || nameLower.contains("antigua") ||
            nameLower.contains("morro jable") || nameLower.contains("caleta de fuste")) {
            return "Fuerteventura"
        }

        if (nameLower.contains("llanos") || nameLower.contains("breña") || nameLower.contains("el paso") ||
            nameLower.contains("tazacorte") || nameLower.contains("tijarafe") || nameLower.contains("puntallana")) {
            return "La Palma"
        }

        if (nameLower.contains("san sebastián") || nameLower.contains("valle gran rey") || nameLower.contains("alajeró") ||
            nameLower.contains("hermigua") || nameLower.contains("vallehermoso")) {
            return "La Gomera"
        }

        if (nameLower.contains("valverde") || nameLower.contains("frontera") || nameLower.contains("pinar")) {
            return "El Hierro"
        }

        return ""
    }

    private val patternList = listOf(
        "HH:mm dd-MM-yyyy",
        "dd-MM-yyyy HH:mm",
        "yyyy-MM-dd'T'HH:mm:ss",
        "yyyy-MM-dd'T'HH:mm:ssXXX"
    )

    fun parseWarningDate(dateStr: String?): Date? {
        if (dateStr.isNullOrBlank()) return null
        val clean = dateStr.trim()
        for (pattern in patternList) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.getDefault())
                return sdf.parse(clean)
            } catch (_: Exception) {
                // Continue trying other formats
            }
        }
        return null
    }

    /**
     * Determines detailed temporal status, badge labels and formatted validity period for an AEMET warning.
     */
    fun getWarningTemporalInfo(warning: AemetWarningDomainData): WarningTemporalInfo {
        val startDate = parseWarningDate(warning.fechaInicio)
        val endDate = parseWarningDate(warning.fechaFin)
        val now = Date()

        val isExpired = endDate != null && now.after(endDate)
        val isFuture = startDate != null && now.before(startDate)

        val timeRange = if (!warning.fechaInicio.isNullOrBlank() && !warning.fechaFin.isNullOrBlank()) {
            "De ${warning.fechaInicio} a ${warning.fechaFin}"
        } else {
            warning.fechaInicio ?: warning.fechaFin ?: "Validez no especificada"
        }

        val startFormatted = warning.fechaInicio ?: "Próximamente"
        val endFormatted = warning.fechaFin ?: "Fin no determinado"

        if (isExpired) {
            return WarningTemporalInfo(
                status = WarningTemporalStatus.ACTIVE,
                badgeText = "FINALIZADO",
                timeRangeText = timeRange,
                formattedStart = startFormatted,
                formattedEnd = endFormatted,
                isFuture = false,
                isExpired = true
            )
        }

        if (isFuture && startDate != null) {
            val nowCal = Calendar.getInstance().apply { time = now }
            val startCal = Calendar.getInstance().apply { time = startDate }

            val isSameDay = nowCal.get(Calendar.ERA) == startCal.get(Calendar.ERA) &&
                    nowCal.get(Calendar.YEAR) == startCal.get(Calendar.YEAR) &&
                    nowCal.get(Calendar.DAY_OF_YEAR) == startCal.get(Calendar.DAY_OF_YEAR)

            nowCal.add(Calendar.DAY_OF_YEAR, 1)
            val isTomorrow = nowCal.get(Calendar.ERA) == startCal.get(Calendar.ERA) &&
                    nowCal.get(Calendar.YEAR) == startCal.get(Calendar.YEAR) &&
                    nowCal.get(Calendar.DAY_OF_YEAR) == startCal.get(Calendar.DAY_OF_YEAR)

            val timeOnlyFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
            val startTimeStr = timeOnlyFormat.format(startDate)

            return when {
                isSameDay -> {
                    val hourOfDay = startCal.get(Calendar.HOUR_OF_DAY)
                    val label = if (hourOfDay >= 18) "ESTA NOCHE ($startTimeStr h)" else "HOY ($startTimeStr h)"
                    WarningTemporalInfo(
                        status = WarningTemporalStatus.TONIGHT,
                        badgeText = label,
                        timeRangeText = timeRange,
                        formattedStart = startFormatted,
                        formattedEnd = endFormatted,
                        isFuture = true,
                        isExpired = false
                    )
                }
                isTomorrow -> {
                    WarningTemporalInfo(
                        status = WarningTemporalStatus.TOMORROW,
                        badgeText = "MAÑANA ($startTimeStr h)",
                        timeRangeText = timeRange,
                        formattedStart = startFormatted,
                        formattedEnd = endFormatted,
                        isFuture = true,
                        isExpired = false
                    )
                }
                else -> {
                    val dayMonthFormat = SimpleDateFormat("dd/MM HH:mm", Locale.getDefault())
                    WarningTemporalInfo(
                        status = WarningTemporalStatus.UPCOMING,
                        badgeText = "PREVISTO (${dayMonthFormat.format(startDate)} h)",
                        timeRangeText = timeRange,
                        formattedStart = startFormatted,
                        formattedEnd = endFormatted,
                        isFuture = true,
                        isExpired = false
                    )
                }
            }
        }

        // Active right now
        return WarningTemporalInfo(
            status = WarningTemporalStatus.ACTIVE,
            badgeText = "EN CURSO",
            timeRangeText = timeRange,
            formattedStart = startFormatted,
            formattedEnd = endFormatted,
            isFuture = false,
            isExpired = false
        )
    }

    /**
     * Checks if a warning is already in the past (expired).
     */
    fun isWarningExpired(warning: AemetWarningDomainData): Boolean {
        val endDate = parseWarningDate(warning.fechaFin) ?: return false
        return Date().after(endDate)
    }

    /**
     * Verifies if an AEMET warning is currently in its active validity window (started and not expired).
     */
    fun isWarningActive(warning: AemetWarningDomainData): Boolean {
        if (isWarningExpired(warning)) return false
        val startDate = parseWarningDate(warning.fechaInicio) ?: return true
        return !Date().before(startDate)
    }

    /**
     * Verifies if an AEMET warning is scheduled for future (tonight, tomorrow, or upcoming).
     */
    fun isWarningUpcoming(warning: AemetWarningDomainData): Boolean {
        if (isWarningExpired(warning)) return false
        val startDate = parseWarningDate(warning.fechaInicio) ?: return false
        return Date().before(startDate)
    }

    /**
     * Checks if a warning is relevant (either active right now or planned for the future, not expired).
     */
    fun isWarningRelevant(warning: AemetWarningDomainData): Boolean {
        return !isWarningExpired(warning)
    }
}
