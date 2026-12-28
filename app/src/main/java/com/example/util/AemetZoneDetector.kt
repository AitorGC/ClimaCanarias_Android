package com.example.util

import com.example.data.GobCanEmergencyDeclaration
import java.text.Normalizer
import java.util.Locale

data class AemetZoneInfo(
    val code: String,
    val name: String,
    val island: String,
    val municipalities: List<String>
)

object AemetZoneDetector {

    // Gran Canaria (6590)
    const val ZONE_GC_NORTE = "Norte de Gran Canaria"
    const val ZONE_GC_CUMBRES = "Cumbres de Gran Canaria"
    const val ZONE_GC_SUR = "Este, sur y oeste de Gran Canaria"

    // Tenerife (6596)
    const val ZONE_TF_NORTE = "Norte de Tenerife"
    const val ZONE_TF_METRO = "Área metropolitana de Tenerife"
    const val ZONE_TF_SUR = "Este, sur y oeste de Tenerife"
    const val ZONE_TF_CUMBRES = "Cumbres de Tenerife"

    // La Palma (6593)
    const val ZONE_LP_CUMBRES = "Cumbres de La Palma"
    const val ZONE_LP_ESTE = "Este de La Palma"
    const val ZONE_LP_OESTE = "Oeste de La Palma"

    // Single-zone islands
    const val ZONE_LANZAROTE = "Lanzarote"
    const val ZONE_FUERTEVENTURA = "Fuerteventura"
    const val ZONE_LA_GOMERA = "La Gomera"
    const val ZONE_EL_HIERRO = "El Hierro"

    val ALL_ZONES: List<AemetZoneInfo> = listOf(
        // Gran Canaria
        AemetZoneInfo(
            code = "659001",
            name = ZONE_GC_NORTE,
            island = "Gran Canaria",
            municipalities = listOf(
                "Agaete", "Arucas", "Firgas", "Gáldar", "Moya",
                "Las Palmas de Gran Canaria", "Las Palmas", "Las Palmas de GC",
                "Santa Brígida", "Santa María de Guía", "Santa María de Guía de Gran Canaria",
                "Guía", "Teror", "Valleseco"
            )
        ),
        AemetZoneInfo(
            code = "659003",
            name = ZONE_GC_CUMBRES,
            island = "Gran Canaria",
            municipalities = listOf(
                "Tejeda", "Vega de San Mateo", "San Mateo"
            )
        ),
        AemetZoneInfo(
            code = "659004",
            name = ZONE_GC_SUR,
            island = "Gran Canaria",
            municipalities = listOf(
                "Agüimes", "Artenara", "Ingenio", "Mogán", "Puerto de Mogán", "Puerto Rico",
                "San Bartolomé de Tirajana", "Maspalomas", "Playa del Inglés", "Meloneras", "San Agustín",
                "La Aldea de San Nicolás", "Aldea de San Nicolás",
                "Santa Lucía de Tirajana", "Santa Lucía", "Vecindario",
                "Telde", "Valsequillo de Gran Canaria", "Valsequillo"
            )
        ),

        // Tenerife
        AemetZoneInfo(
            code = "659601",
            name = ZONE_TF_NORTE,
            island = "Tenerife",
            municipalities = listOf(
                "Buenavista del Norte", "Buenavista", "Garachico", "La Guancha", "Guancha",
                "Icod de los Vinos", "Icod", "La Matanza de Acentejo", "La Matanza",
                "La Orotava", "Orotava", "Puerto de la Cruz", "Los Realejos", "Realejos",
                "San Juan de la Rambla", "Santa Úrsula", "El Sauzal", "Sauzal",
                "Los Silos", "El Tanque", "Tanque", "La Victoria de Acentejo", "La Victoria"
            )
        ),
        AemetZoneInfo(
            code = "659602",
            name = ZONE_TF_METRO,
            island = "Tenerife",
            municipalities = listOf(
                "Candelaria", "San Cristóbal de La Laguna", "La Laguna",
                "El Rosario", "Rosario", "Esperanza", "Santa Cruz de Tenerife", "Santa Cruz",
                "Tacoronte", "Tegueste", "Bajamar", "Punta del Hidalgo"
            )
        ),
        AemetZoneInfo(
            code = "659603",
            name = ZONE_TF_SUR,
            island = "Tenerife",
            municipalities = listOf(
                "Adeje", "Costa Adeje", "Arafo", "Arico", "Arona", "Los Cristianos", "Playa de las Américas",
                "Fasnia", "Granadilla de Abona", "Granadilla", "El Médano", "Los Abrigos",
                "Guía de Isora", "Playa San Juan", "Alcalá", "Güímar", "Puertito de Güímar",
                "San Miguel de Abona", "San Miguel", "Santiago del Teide", "Los Gigantes", "Puerto de Santiago"
            )
        ),
        AemetZoneInfo(
            code = "659604",
            name = ZONE_TF_CUMBRES,
            island = "Tenerife",
            municipalities = listOf(
                "Teide", "Las Cañadas del Teide", "Cañadas del Teide", "Parque Nacional del Teide",
                "Izaña", "Vilaflor de Chasna", "Vilaflor"
            )
        ),

        // La Palma
        AemetZoneInfo(
            code = "659302",
            name = ZONE_LP_CUMBRES,
            island = "La Palma",
            municipalities = listOf("El Paso", "Roque de los Muchachos", "Cumbre Vieja")
        ),
        AemetZoneInfo(
            code = "659303",
            name = ZONE_LP_ESTE,
            island = "La Palma",
            municipalities = listOf(
                "Barlovento", "Breña Alta", "Breña Baja", "Puntallana",
                "San Andrés y Sauces", "Sauces", "Santa Cruz de La Palma", "Villa de Mazo", "Mazo"
            )
        ),
        AemetZoneInfo(
            code = "659304",
            name = ZONE_LP_OESTE,
            island = "La Palma",
            municipalities = listOf(
                "Fuencaliente de La Palma", "Fuencaliente", "Garafía",
                "Los Llanos de Aridane", "Llanos de Aridane", "Puntagorda",
                "Tazacorte", "Puerto de Tazacorte", "Tijarafe"
            )
        ),

        // Lanzarote
        AemetZoneInfo(
            code = "659101",
            name = ZONE_LANZAROTE,
            island = "Lanzarote",
            municipalities = listOf(
                "Arrecife", "Haría", "San Bartolomé", "Teguise", "Costa Teguise",
                "La Graciosa", "Caleta de Sebo", "Tías", "Puerto del Carmen",
                "Tinajo", "Yaiza", "Playa Blanca"
            )
        ),

        // Fuerteventura
        AemetZoneInfo(
            code = "659201",
            name = ZONE_FUERTEVENTURA,
            island = "Fuerteventura",
            municipalities = listOf(
                "Antigua", "Caleta de Fuste", "Betancuria", "La Oliva", "Oliva", "Corralejo", "El Cotillo",
                "Pájara", "Morro Jable", "Jandía", "Costa Calma", "Puerto del Rosario", "Tuineje", "Gran Tarajal"
            )
        ),

        // La Gomera
        AemetZoneInfo(
            code = "659401",
            name = ZONE_LA_GOMERA,
            island = "La Gomera",
            municipalities = listOf(
                "Agulo", "Alajeró", "Playa Santiago", "Hermigua",
                "San Sebastián de La Gomera", "San Sebastián", "Valle Gran Rey", "Vallehermoso"
            )
        ),

        // El Hierro
        AemetZoneInfo(
            code = "659501",
            name = ZONE_EL_HIERRO,
            island = "El Hierro",
            municipalities = listOf(
                "Frontera", "La Frontera", "Valverde", "El Pinar de El Hierro", "El Pinar", "La Restinga"
            )
        )
    )

    /**
     * Map of islands to their official AEMET warning zones.
     */
    val ISLAND_TO_ZONES: Map<String, List<String>> = mapOf(
        "Gran Canaria" to listOf(ZONE_GC_NORTE, ZONE_GC_CUMBRES, ZONE_GC_SUR),
        "Tenerife" to listOf(ZONE_TF_NORTE, ZONE_TF_METRO, ZONE_TF_SUR, ZONE_TF_CUMBRES),
        "La Palma" to listOf(ZONE_LP_CUMBRES, ZONE_LP_ESTE, ZONE_LP_OESTE),
        "Lanzarote" to listOf(ZONE_LANZAROTE),
        "Fuerteventura" to listOf(ZONE_FUERTEVENTURA),
        "La Gomera" to listOf(ZONE_LA_GOMERA),
        "El Hierro" to listOf(ZONE_EL_HIERRO),
        "La Graciosa" to listOf(ZONE_LANZAROTE),
        "Lanzarote y La Graciosa" to listOf(ZONE_LANZAROTE)
    )

    private fun normalize(text: String): String {
        val n = Normalizer.normalize(text, Normalizer.Form.NFD)
        return n.replace("\\p{InCombiningDiacriticalMarks}+".toRegex(), "")
            .lowercase(Locale.ROOT)
            .trim()
    }

    /**
     * Detects the specific AEMET Meteoalerta warning zone for a city/location.
     */
    fun getAemetZoneForCity(cityName: String, lat: Double = 0.0, lon: Double = 0.0): String {
        val normCity = normalize(cityName)

        // 1. Direct municipality search
        for (zone in ALL_ZONES) {
            for (muni in zone.municipalities) {
                val normMuni = normalize(muni)
                if (normCity == normMuni || normCity.contains(normMuni) || normMuni.contains(normCity)) {
                    return zone.name
                }
            }
        }

        // 2. Specific heuristics for common sub-localities
        if (normCity.contains("maspalomas") || normCity.contains("meloneras") || normCity.contains("playa del ingles") ||
            normCity.contains("arguineguin") || normCity.contains("puerto rico") || normCity.contains("taurito") ||
            normCity.contains("vecindario") || normCity.contains("salinetas") || normCity.contains("jinamar")) {
            return ZONE_GC_SUR
        }
        if (normCity.contains("canteras") || normCity.contains("tafia") || normCity.contains("bandama") ||
            normCity.contains("isleta") || normCity.contains("vegueta") || normCity.contains("tamaraceite")) {
            return ZONE_GC_NORTE
        }
        if (normCity.contains("cruz de tejeda") || normCity.contains("roque nublo") || normCity.contains("pozo de las nieves")) {
            return ZONE_GC_CUMBRES
        }
        if (normCity.contains("cristianos") || normCity.contains("americas") || normCity.contains("medano") ||
            normCity.contains("callao salvaje") || normCity.contains("playa paraiso") || normCity.contains("gigantes")) {
            return ZONE_TF_SUR
        }
        if (normCity.contains("anaga") || normCity.contains("san andres") || normCity.contains("las teresitas")) {
            return ZONE_TF_METRO
        }
        if (normCity.contains("teide") || normCity.contains("canadas del teide") || normCity.contains("vilaflor")) {
            return ZONE_TF_CUMBRES
        }

        // 3. Fallback based on coordinates if available
        if (lat != 0.0 && lon != 0.0) {
            // Gran Canaria
            if (lon in -15.85..-15.30 && lat in 27.70..28.25) {
                return when {
                    lat in 27.95..28.05 && lon in -15.65..-15.53 -> ZONE_GC_CUMBRES
                    lat >= 28.05 -> ZONE_GC_NORTE
                    else -> ZONE_GC_SUR
                }
            }
            // Tenerife
            if (lon in -16.95..-16.10 && lat in 27.95..28.60) {
                return when {
                    lon >= -16.38 && lat in 28.40..28.58 -> ZONE_TF_METRO
                    lat >= 28.32 && lon <= -16.45 -> ZONE_TF_NORTE
                    else -> ZONE_TF_SUR
                }
            }
            // La Palma
            if (lon in -18.05..-17.70 && lat in 28.40..28.90) {
                return when {
                    lon in -17.89..-17.84 && lat in 28.62..28.68 -> ZONE_LP_CUMBRES
                    lon > -17.83 -> ZONE_LP_ESTE
                    else -> ZONE_LP_OESTE
                }
            }
            // Lanzarote & La Graciosa
            if (lon in -13.95..-13.30 && lat in 28.80..29.35) {
                return ZONE_LANZAROTE
            }
            // Fuerteventura
            if (lon in -14.60..-13.80 && lat in 28.00..28.80) {
                return ZONE_FUERTEVENTURA
            }
            // La Gomera
            if (lon in -17.40..-17.05 && lat in 28.00..28.25) {
                return ZONE_LA_GOMERA
            }
            // El Hierro
            if (lon in -18.20..-17.85 && lat in 27.60..27.88) {
                return ZONE_EL_HIERRO
            }
        }

        // 4. Default to island name if it's an island
        val island = CanaryIslandDetector.getIslandForLocation(cityName, lat, lon)
        return when (island) {
            "Gran Canaria" -> ZONE_GC_NORTE
            "Tenerife" -> ZONE_TF_METRO
            "La Palma" -> ZONE_LP_ESTE
            "Lanzarote", "La Graciosa" -> ZONE_LANZAROTE
            "Fuerteventura" -> ZONE_FUERTEVENTURA
            "La Gomera" -> ZONE_LA_GOMERA
            "El Hierro" -> ZONE_EL_HIERRO
            else -> ZONE_GC_NORTE
        }
    }

    /**
     * Determines whether an AEMET warning represents a coastal/maritime phenomenon ("Fenómenos costeros").
     */
    fun isCoastalWarning(warning: com.example.data.AemetWarningDomainData): Boolean {
        val f = normalize(warning.fenomeno ?: "")
        if (f.isNotEmpty()) {
            return f.contains("costero") || f.contains("maritim")
        }
        val d = normalize(warning.descripcion ?: "")
        return d.contains("fenomenos costeros") || d.contains("mar combinada") || d.contains("costeros")
    }

    /**
     * Checks if a warning matches a given target AEMET zone and zone type (coastal vs terrestrial).
     *
     * @param warning The AEMET warning domain data.
     * @param targetZone The name of the target zone (e.g., "Norte de Gran Canaria" or "Costa - Norte de Gran Canaria").
     * @param isCoastalZone Optional coastal flag:
     *   - `true`: matches ONLY coastal/maritime phenomena ("Fenómenos costeros").
     *   - `false`: matches ONLY terrestrial phenomena (lluvia, viento, temperaturas, tormentas, etc.).
     *   - `null`: if [targetZone] starts with "Costa", matches only coastal warnings.
     *             Otherwise, falls back to standard geographic matching (e.g. for general city/widget queries).
     */
    fun doesWarningMatchZone(
        warning: com.example.data.AemetWarningDomainData,
        targetZone: String,
        isCoastalZone: Boolean? = null
    ): Boolean {
        val targetIsCoastal = isCoastalZone ?: (targetZone.startsWith("Costa - ") || targetZone.startsWith("Costa "))
        if (isCoastalZone != null || targetZone.startsWith("Costa - ") || targetZone.startsWith("Costa ")) {
            val warningIsCoastal = isCoastalWarning(warning)
            if (targetIsCoastal != warningIsCoastal) {
                return false
            }
        }
        return doesWarningMatchZone(warning.ambitoGeografico, targetZone)
    }

    /**
     * Checks if a warning's geographic scope matches a given target AEMET zone.
     */
    fun doesWarningMatchZone(warningAmbito: String?, targetZone: String): Boolean {
        if (warningAmbito.isNullOrBlank()) return true
        val cleanTarget = if (targetZone.startsWith("Costa - ")) {
            targetZone.removePrefix("Costa - ")
        } else if (targetZone.startsWith("Costa ")) {
            targetZone.removePrefix("Costa ")
        } else {
            targetZone
        }

        val a = normalize(warningAmbito)
        val t = normalize(cleanTarget)

        if (a == t) return true

        // General warnings that cover whole archipelago
        if (a == "canarias" || a.contains("toda canarias") || a.contains("archipielago")) return true

        // La Palma zones - special check to avoid "oeste" matching "este" substring
        if (cleanTarget == ZONE_LP_ESTE) {
            return (("este" in a && "palma" in a) || a == "la palma" || "toda la palma" in a) && !a.contains("oeste") && !a.contains("cumbre")
        }
        if (cleanTarget == ZONE_LP_OESTE) {
            return (("oeste" in a && "palma" in a) || a == "la palma" || "toda la palma" in a) && !a.contains("cumbre")
        }
        if (cleanTarget == ZONE_LP_CUMBRES) {
            return ("cumbre" in a && "palma" in a) || a == "la palma" || "toda la palma" in a
        }

        // Gran Canaria zones
        if (cleanTarget == ZONE_GC_NORTE && (a.contains("norte") && a.contains("gran canaria") || a == "gran canaria")) return true
        if (cleanTarget == ZONE_GC_CUMBRES && (a.contains("cumbre") && a.contains("gran canaria") || a == "gran canaria")) return true
        if (cleanTarget == ZONE_GC_SUR && (((a.contains("este") || a.contains("sur") || a.contains("oeste")) && a.contains("gran canaria") && !a.contains("norte") && !a.contains("cumbre")) || a == "gran canaria")) return true

        // Tenerife zones
        if (cleanTarget == ZONE_TF_CUMBRES && (a.contains("cumbre") && a.contains("tenerife") || a == "tenerife")) return true
        if (cleanTarget == ZONE_TF_NORTE && (a.contains("norte") && a.contains("tenerife") || a == "tenerife")) return true
        if (cleanTarget == ZONE_TF_METRO && ((a.contains("metropolita") || a.contains("laguna") || a.contains("santa cruz")) && a.contains("tenerife") || a == "tenerife")) return true
        if (cleanTarget == ZONE_TF_SUR && (((a.contains("este") || a.contains("sur") || a.contains("oeste")) && a.contains("tenerife") && !a.contains("norte") && !a.contains("metropolita") && !a.contains("cumbre")) || a == "tenerife")) return true

        // Single-zone islands
        if (cleanTarget == ZONE_LANZAROTE && (a.contains("lanzarote") || a.contains("graciosa"))) return true
        if (cleanTarget == ZONE_FUERTEVENTURA && a.contains("fuerteventura")) return true
        if (cleanTarget == ZONE_LA_GOMERA && a.contains("gomera")) return true
        if (cleanTarget == ZONE_EL_HIERRO && a.contains("hierro")) return true

        if (a.contains(t) || t.contains(a)) return true

        return false
    }

    /**
     * Official recommendations from AEMET Plan Meteoalerta v9 according to warning level.
     */
    fun getOfficialRecommendation(nivel: String?): String {
        return when (nivel?.lowercase(Locale.ROOT)?.trim()) {
            "rojo" -> "ACTÚE Y TOME MEDIDAS PREVENTIVAS. Siga las indicaciones de las autoridades. No viaje salvo que sea estrictamente necesario. Peligro extraordinario con riesgo de daños muy graves o catastróficos."
            "naranja" -> "ESTÉ PREPARADO. Tome precauciones y manténgase informado de la predicción más actualizada. Peligro importante con riesgo de daños graves."
            "amarillo" -> "ESTÉ ATENTO. Manténgase informado de la predicción meteorológica más actualizada. Posibles daños moderados en zonas expuestas."
            else -> "Consulte la predicción oficial y tome las precauciones habituales."
        }
    }

    /**
     * Short official recommendation title.
     */
    fun getOfficialRecommendationHeadline(nivel: String?): String {
        return when (nivel?.lowercase(Locale.ROOT)?.trim()) {
            "rojo" -> "ACTÚE Y TOME MEDIDAS"
            "naranja" -> "ESTÉ PREPARADO"
            "amarillo" -> "ESTÉ ATENTO"
            else -> "PRECAUCIÓN"
        }
    }

    /**
     * Returns the list of municipalities belonging to a specific AEMET zone.
     */
    fun getMunicipalitiesForZone(zoneName: String): List<String> {
        val clean = if (zoneName.startsWith("Costa - ")) {
            zoneName.removePrefix("Costa - ")
        } else if (zoneName.startsWith("Costa ")) {
            zoneName.removePrefix("Costa ")
        } else {
            zoneName
        }
        return ALL_ZONES.firstOrNull { it.name.equals(clean, ignoreCase = true) }?.municipalities ?: emptyList()
    }

    /**
     * Determines whether an official GobCan / 1-1-2 emergency declaration affects a specific city/location.
     * Evaluates island matching, whole-archipelago scope, and sub-island zone/municipality restrictions.
     */
    fun doesGobCanAlertAffectLocation(
        declaration: GobCanEmergencyDeclaration,
        cityName: String,
        lat: Double = 0.0,
        lon: Double = 0.0
    ): Boolean {
        // 1. If no specific islands are listed or it applies to all Canary Islands / Archipelago
        val isArchipelagoWide = declaration.affectedIslands.isEmpty() ||
            declaration.affectedIslands.any {
                it.equals("Todas", ignoreCase = true) ||
                it.equals("Todas las islas", ignoreCase = true) ||
                it.equals("Canarias", ignoreCase = true) ||
                it.contains("archipiélago", ignoreCase = true) ||
                it.contains("archipielago", ignoreCase = true)
            }

        if (isArchipelagoWide && declaration.affectedZones.isEmpty()) {
            return true
        }

        val cityIsland = CanaryIslandDetector.getIslandForLocation(cityName, lat, lon)
        val islandMatches = isArchipelagoWide ||
                declaration.affectedIslands.any {
                    it.contains(cityIsland, ignoreCase = true) ||
                    (cityIsland.isNotBlank() && cityIsland.contains(it, ignoreCase = true))
                }

        if (!islandMatches && cityIsland.isNotBlank()) {
            return false
        }

        // 2. If it affects this island, check whether specific zones apply
        if (declaration.affectedZones.isEmpty()) {
            return true
        }

        val cityZone = getAemetZoneForCity(cityName, lat, lon)
        val normCity = normalize(cityName)

        for (zone in declaration.affectedZones) {
            if (doesWarningMatchZone(zone, cityZone) || doesWarningMatchZone(cityZone, zone)) {
                return true
            }
            val zoneMunis = getMunicipalitiesForZone(zone)
            if (zoneMunis.any { normalize(it) == normCity || normCity.contains(normalize(it)) || normalize(it).contains(normCity) }) {
                return true
            }
        }

        return false
    }
}
