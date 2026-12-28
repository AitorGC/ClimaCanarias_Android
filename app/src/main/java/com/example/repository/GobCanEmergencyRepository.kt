package com.example.repository

import android.content.Context
import android.util.Log
import com.example.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.TimeUnit
import java.util.regex.Pattern

/**
 * Repositorio para extraer y estructurar los avisos y resoluciones oficiales
 * de la Dirección General de Emergencias del Gobierno de Canarias y 1-1-2 Canarias.
 */
class GobCanEmergencyRepository(private val context: Context? = null) {

    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val sharedPrefs = context?.getSharedPreferences("gobcan_emergency_cache", Context.MODE_PRIVATE)

    companion object {
        private const val TAG = "GobCanEmergencyRepo"
        private const val PRIMARY_URL = "https://www.112canarias.com/112/wp-json/wp/v2/posts?per_page=20"
        private const val FALLBACK_URL = "https://www3.gobiernodecanarias.org/noticias/wp-json/wp/v2/posts?search=alerta&per_page=15"
        private const val CACHE_KEY_DATA = "cached_gobcan_declarations_json"
        private const val CACHE_KEY_TIMESTAMP = "cached_gobcan_timestamp"
    }

    suspend fun getEmergencyDeclarations(forceRefresh: Boolean = false): List<GobCanEmergencyDeclaration> {
        return withContext(Dispatchers.IO) {
            try {
                val jsonString = fetchRemoteJson(forceRefresh)
                if (!jsonString.isNullOrEmpty()) {
                    val parsed = parseDeclarations(jsonString)
                    if (parsed.isNotEmpty()) {
                        saveToCache(jsonString)
                        return@withContext parsed
                    }
                }
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                Log.e(TAG, "Error fetching live GobCan emergency data: ${e.message}", e)
                com.example.service.ErrorControlService.reportCriticalError("Repositorio GobCan 1-1-2", e)
            }

            // Fallback a caché local persistente
            loadFromCache()
        }
    }

    private fun fetchRemoteJson(forceRefresh: Boolean): String? {
        val userAgent = "ClimaCanariasApp/4.0 (Android; Canary Islands Weather & Emergency Service)"

        // Intentar primero el endpoint de 112 Canarias
        try {
            val req1 = Request.Builder()
                .url(PRIMARY_URL)
                .header("User-Agent", userAgent)
                .header("Accept", "application/json")
                .build()

            httpClient.newCall(req1).execute().use { response ->
                if (response.isSuccessful) {
                    val body = response.body?.string()
                    if (!body.isNullOrBlank()) {
                        Log.d(TAG, "Successfully fetched from 112canarias.com endpoint")
                        return body
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Primary 112canarias endpoint failed: ${e.message}")
        }

        // Fallback a Portal de Noticias del Gobierno de Canarias
        try {
            val req2 = Request.Builder()
                .url(FALLBACK_URL)
                .header("User-Agent", userAgent)
                .header("Accept", "application/json")
                .build()

            httpClient.newCall(req2).execute().use { response ->
                if (response.isSuccessful) {
                    val body = response.body?.string()
                    if (!body.isNullOrBlank()) {
                        Log.d(TAG, "Successfully fetched from gobiernodecanarias.org fallback endpoint")
                        return body
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Fallback gobiernodecanarias endpoint failed: ${e.message}")
        }

        return null
    }

    private fun parseDeclarations(jsonString: String): List<GobCanEmergencyDeclaration> {
        val rawList = mutableListOf<GobCanEmergencyDeclaration>()
        val jsonArray = JSONArray(jsonString)
        val nowMs = System.currentTimeMillis()

        for (i in 0 until jsonArray.length()) {
            val post = jsonArray.getJSONObject(i)
            val id = post.optLong("id", 0L)
            val dateIso = post.optString("date", "")
            val rawTitle = post.optJSONObject("title")?.optString("rendered", "") ?: post.optString("title", "")
            val title = cleanHtml(rawTitle)
            val rawContent = post.optJSONObject("content")?.optString("rendered", "") ?: post.optString("content", "")
            val cleanContent = cleanHtml(rawContent)
            val link = post.optString("link", "https://www.112canarias.com")

            // Descartar posts no relacionados con emergencias meteorológicas o protección civil
            val fullTextForSearch = (title + " " + cleanContent).lowercase(Locale.ROOT)
            val isEmergencyRelated = fullTextForSearch.contains("alerta") ||
                    fullTextForSearch.contains("prealerta") ||
                    fullTextForSearch.contains("pefma") ||
                    fullTextForSearch.contains("peinca") ||
                    fullTextForSearch.contains("plateca") ||
                    fullTextForSearch.contains("infoca") ||
                    fullTextForSearch.contains("emergencia") ||
                    fullTextForSearch.contains("borrasca") ||
                    fullTextForSearch.contains("fenómenos meteorológicos") ||
                    fullTextForSearch.contains("desprendimientos")

            if (!isEmergencyRelated && !fullTextForSearch.contains("dirección general de emergencias")) {
                continue
            }

            val level = determineLevel(title, cleanContent)
            val plan = determinePlan(fullTextForSearch)
            val phenomenon = determinePhenomenon(title, cleanContent)
            val affectedIslands = extractAffectedIslands(title + " " + cleanContent)
            val affectedZones = extractAffectedZones(title, cleanContent, affectedIslands)
            val hasEsAlert = fullTextForSearch.contains("es-alert") || fullTextForSearch.contains("mensaje de alerta a través del sistema")
            val pdfUrl = extractPdfUrl(rawContent)
            val formattedDate = formatDate(dateIso)
            val summary = extractSummary(title, cleanContent)
            val guidelines = extractCivicGuidelines(cleanContent, phenomenon, level)

            rawList.add(
                GobCanEmergencyDeclaration(
                    id = id,
                    title = title,
                    dateIso = dateIso,
                    formattedDate = formattedDate,
                    level = level,
                    plan = plan,
                    phenomenon = phenomenon,
                    affectedIslands = affectedIslands,
                    affectedZones = affectedZones,
                    summary = summary,
                    civicGuidelines = guidelines,
                    hasEsAlert = hasEsAlert,
                    pdfUrl = pdfUrl,
                    pdfTitle = if (pdfUrl != null) "Descargar Resolución Oficial (PDF)" else null,
                    webUrl = link,
                    isActive = level != GobCanEmergencyLevel.FINALIZACION
                )
            )
        }

        // Ordenar cronológicamente (más recientes primero)
        val sortedByDate = rawList.sortedByDescending { it.dateIso }

        // Reconciliar ciclo de vida: identificar avisos finalizados y superados
        return resolveAlertsLifecycle(sortedByDate, nowMs)
    }

    internal fun resolveAlertsLifecycle(
        declarations: List<GobCanEmergencyDeclaration>,
        nowMs: Long
    ): List<GobCanEmergencyDeclaration> {
        val canonicalIslands = listOf("La Palma", "Tenerife", "Gran Canaria", "Lanzarote", "Fuerteventura", "La Gomera", "El Hierro", "La Graciosa")

        fun expandIslands(islands: List<String>): List<String> {
            if (islands.any { it.contains("Archipiélago", ignoreCase = true) || it.contains("Todas las islas", ignoreCase = true) || it.equals("Canarias", ignoreCase = true) }) {
                return canonicalIslands
            }
            return islands.flatMap { isl ->
                when {
                    isl.contains("occidentales", ignoreCase = true) -> listOf("La Palma", "Tenerife", "La Gomera", "El Hierro")
                    isl.contains("orientales", ignoreCase = true) -> listOf("Gran Canaria", "Lanzarote", "Fuerteventura", "La Graciosa")
                    else -> listOf(isl)
                }
            }.distinct()
        }

        val finalizedPhenomIslands = mutableSetOf<Pair<String, String>>()
        val finalizedPhenomZones = mutableSetOf<Pair<String, String>>()
        val seenActivePhenomIslands = mutableSetOf<Pair<String, String>>()
        val resultList = mutableListOf<GobCanEmergencyDeclaration>()

        for (declaration in declarations) {
            val postTimeMs = parseDateToMillis(declaration.dateIso)
            val ageHours = if (postTimeMs > 0) (nowMs - postTimeMs) / (1000 * 60 * 60) else 0L

            val primaryPhenoms = extractPhenomenonCategories(declaration.title, declaration.summary)
            val expandedIsls = expandIslands(declaration.affectedIslands)

            val isExplicitFinal = declaration.level == GobCanEmergencyLevel.FINALIZACION ||
                    declaration.title.contains("finaliza", ignoreCase = true) ||
                    declaration.title.contains("desactiva", ignoreCase = true) ||
                    declaration.title.contains("sin efecto", ignoreCase = true)

            if (isExplicitFinal) {
                // Registrar este fenómeno e islas/zonas como finalizados
                for (ph in primaryPhenoms) {
                    for (isl in expandedIsls) {
                        finalizedPhenomIslands.add(Pair(ph, isl))
                    }
                    for (zone in declaration.affectedZones) {
                        finalizedPhenomZones.add(Pair(ph, zone))
                    }
                }
                resultList.add(declaration.copy(isActive = false, isSupersededOrFinalized = true))
            } else {
                // Comprobar si todas sus islas o zonas fueron finalizadas por un comunicado posterior más reciente
                val isCompletelyFinalizedByIslands = primaryPhenoms.isNotEmpty() && expandedIsls.isNotEmpty() && expandedIsls.all { isl ->
                    primaryPhenoms.any { ph -> finalizedPhenomIslands.contains(Pair(ph, isl)) }
                }

                val isCompletelyFinalizedByZones = primaryPhenoms.isNotEmpty() && declaration.affectedZones.isNotEmpty() && declaration.affectedZones.all { zone ->
                    primaryPhenoms.any { ph -> finalizedPhenomZones.contains(Pair(ph, zone)) }
                }

                val isFinalizedByNewerPost = isCompletelyFinalizedByIslands || isCompletelyFinalizedByZones

                // Comprobar si fue superado por una actualización más reciente
                val isSuperseded = !isFinalizedByNewerPost && primaryPhenoms.isNotEmpty() && expandedIsls.isNotEmpty() && expandedIsls.all { isl ->
                    primaryPhenoms.all { ph -> seenActivePhenomIslands.contains(Pair(ph, isl)) }
                }

                // Avisos demasiado antiguos (más de 72 horas sin actualización) caducan
                val isExpiredByAge = ageHours >= 72

                val isActive = !isFinalizedByNewerPost && !isSuperseded && !isExpiredByAge

                if (isActive) {
                    for (ph in primaryPhenoms) {
                        for (isl in expandedIsls) {
                            seenActivePhenomIslands.add(Pair(ph, isl))
                        }
                    }
                }

                resultList.add(
                    declaration.copy(
                        isActive = isActive,
                        isSupersededOrFinalized = isFinalizedByNewerPost || isSuperseded || isExpiredByAge
                    )
                )
            }
        }

        // Ordenar primero activos (por prioridad de nivel y fecha), luego finalizados (por fecha desc)
        return resultList.sortedWith(
            compareByDescending<GobCanEmergencyDeclaration> { it.isActive }
                .thenByDescending { it.level.priority }
                .thenByDescending { it.dateIso }
        )
    }

    private fun extractPhenomenonCategories(title: String, content: String): List<String> {
        val text = (title + " " + content.take(300)).lowercase(Locale.ROOT)
        val phenoms = mutableListOf<String>()
        if (text.contains("viento") || text.contains("rachas")) phenoms.add("VIENTO")
        if (text.contains("lluvia") || text.contains("precipitaci")) phenoms.add("LLUVIA")
        if (text.contains("inundaci")) phenoms.add("INUNDACION")
        if (text.contains("costero") || text.contains("oleaje") || text.contains("mar")) phenoms.add("COSTEROS")
        if (text.contains("desprendimiento")) phenoms.add("DESPRENDIMIENTOS")
        if (text.contains("tormenta")) phenoms.add("TORMENTAS")
        if (text.contains("calima")) phenoms.add("CALIMA")
        if (text.contains("calor") || text.contains("temperaturas m")) phenoms.add("CALOR")
        if (text.contains("incendio")) phenoms.add("INCENDIO")
        return if (phenoms.isNotEmpty()) phenoms else listOf("OTROS")
    }

    internal fun extractAffectedZones(title: String, content: String, affectedIslands: List<String>): List<String> {
        val fullText = (title + " " + content.take(600)).lowercase(Locale.ROOT)
        val zones = mutableSetOf<String>()

        // 1. Zonas explícitas de Tenerife
        if (fullText.contains("cumbre de tenerife") || fullText.contains("cumbres de tenerife") || fullText.contains("zona alta de tenerife") || fullText.contains("zonas altas de tenerife")) {
            zones.add(com.example.util.AemetZoneDetector.ZONE_TF_CUMBRES)
        }
        if (fullText.contains("norte de tenerife")) {
            zones.add(com.example.util.AemetZoneDetector.ZONE_TF_NORTE)
        }
        if (fullText.contains("sur de tenerife") || fullText.contains("este de tenerife") || fullText.contains("oeste de tenerife") || fullText.contains("sur, este y oeste de tenerife") || fullText.contains("este, sur y oeste de tenerife")) {
            zones.add(com.example.util.AemetZoneDetector.ZONE_TF_SUR)
        }
        if (fullText.contains("metropolitana de tenerife") || fullText.contains("área metropolitana") || fullText.contains("area metropolitana") || fullText.contains("la laguna y santa cruz")) {
            zones.add(com.example.util.AemetZoneDetector.ZONE_TF_METRO)
        }

        // 2. Zonas explícitas de Gran Canaria
        if (fullText.contains("cumbre de gran canaria") || fullText.contains("cumbres de gran canaria") || fullText.contains("zona alta de gran canaria") || fullText.contains("zonas altas de gran canaria")) {
            zones.add(com.example.util.AemetZoneDetector.ZONE_GC_CUMBRES)
        }
        if (fullText.contains("norte de gran canaria")) {
            zones.add(com.example.util.AemetZoneDetector.ZONE_GC_NORTE)
        }
        if (fullText.contains("sur de gran canaria") || fullText.contains("este de gran canaria") || fullText.contains("oeste de gran canaria") || fullText.contains("este, sur y oeste de gran canaria") || fullText.contains("sur, este y oeste de gran canaria")) {
            zones.add(com.example.util.AemetZoneDetector.ZONE_GC_SUR)
        }

        // 3. Zonas explícitas de La Palma
        if (fullText.contains("cumbre de la palma") || fullText.contains("cumbres de la palma") || fullText.contains("zona alta de la palma") || fullText.contains("zonas altas de la palma")) {
            zones.add(com.example.util.AemetZoneDetector.ZONE_LP_CUMBRES)
        }
        if (fullText.contains("este de la palma")) {
            zones.add(com.example.util.AemetZoneDetector.ZONE_LP_ESTE)
        }
        if (fullText.contains("oeste de la palma")) {
            zones.add(com.example.util.AemetZoneDetector.ZONE_LP_OESTE)
        }

        // 4. Si afecta a islas de zona única o a toda una isla sin restringir subzonas
        val isArchipelago = affectedIslands.any { it.contains("Archipiélago", ignoreCase = true) || it.contains("Todas", ignoreCase = true) }

        if (zones.isEmpty() || isArchipelago) {
            for (island in affectedIslands) {
                val islandZones = com.example.util.AemetZoneDetector.ISLAND_TO_ZONES[island]
                if (islandZones != null) {
                    zones.addAll(islandZones)
                }
            }
        } else {
            // Si se mencionan islas completas además de zonas específicas
            for (island in affectedIslands) {
                if (island == "Lanzarote" || island == "Fuerteventura" || island == "La Gomera" || island == "El Hierro" || island == "La Graciosa") {
                    val islandZones = com.example.util.AemetZoneDetector.ISLAND_TO_ZONES[island]
                    if (islandZones != null) zones.addAll(islandZones)
                } else if (!zones.any { it.contains(island, ignoreCase = true) }) {
                    val islandZones = com.example.util.AemetZoneDetector.ISLAND_TO_ZONES[island]
                    if (islandZones != null) zones.addAll(islandZones)
                }
            }
        }

        return zones.toList()
    }

    private fun determineLevel(title: String, content: String): GobCanEmergencyLevel {
        val lower = (title + " " + content.take(600)).lowercase(Locale.ROOT)

        if (lower.contains("da por finalizada") || lower.contains("finaliza la situación") || lower.contains("finaliza la alerta") || lower.contains("finaliza la prealerta") || lower.contains("finalización")) {
            return GobCanEmergencyLevel.FINALIZACION
        }
        if (lower.contains("alerta máxima") || lower.contains("alerta maxima")) {
            return GobCanEmergencyLevel.ALERTA_MAXIMA
        }
        if (lower.contains("situación de emergencia") || lower.contains("fase de emergencia")) {
            return GobCanEmergencyLevel.EMERGENCIA
        }
        if (lower.contains("alerta por") || lower.contains("pasa a alerta") || lower.contains("permanece en alerta") || lower.contains("declara la alerta") || lower.contains("activa la alerta")) {
            return GobCanEmergencyLevel.ALERTA
        }
        if (lower.contains("prealerta")) {
            return GobCanEmergencyLevel.PREALERTA
        }
        return GobCanEmergencyLevel.INFO
    }

    private fun determinePlan(text: String): String {
        return when {
            text.contains("pefma") -> "PEFMA (Fenómenos Meteorológicos Adversos)"
            text.contains("peinca") -> "PEINCA (Riesgo de Inundaciones)"
            text.contains("plateca") -> "PLATECA (Protección Civil / Desprendimientos)"
            text.contains("infoca") -> "INFOCA (Incendios Forestales)"
            text.contains("pevolca") -> "PEVOLCA (Riesgo Volcánico)"
            else -> "Plan de Protección Civil de Canarias"
        }
    }

    private fun determinePhenomenon(title: String, content: String): String {
        val lower = (title + " " + content.take(500)).lowercase(Locale.ROOT)
        val matches = mutableListOf<String>()

        if (lower.contains("viento") || lower.contains("rachas")) matches.add("Viento")
        if (lower.contains("lluvia") || lower.contains("precipitaci")) matches.add("Lluvias")
        if (lower.contains("inundaci")) matches.add("Inundaciones")
        if (lower.contains("costero") || lower.contains("oleaje") || lower.contains("mar")) matches.add("Fenómenos Costeros")
        if (lower.contains("desprendimiento")) matches.add("Desprendimientos")
        if (lower.contains("tormenta")) matches.add("Tormentas")
        if (lower.contains("calima")) matches.add("Calima")
        if (lower.contains("incendio")) matches.add("Incendio Forestal")
        if (lower.contains("calor") || lower.contains("temperaturas máximas")) matches.add("Altas Temperaturas")

        return if (matches.isNotEmpty()) matches.joinToString(", ") else "Fenómenos Adversos"
    }

    private fun extractAffectedIslands(text: String): List<String> {
        val lower = text.lowercase(Locale.ROOT)
        val islands = mutableListOf<String>()

        if (lower.contains("la palma")) islands.add("La Palma")
        if (lower.contains("tenerife")) islands.add("Tenerife")
        if (lower.contains("gran canaria")) islands.add("Gran Canaria")
        if (lower.contains("lanzarote")) islands.add("Lanzarote")
        if (lower.contains("fuerteventura")) islands.add("Fuerteventura")
        if (lower.contains("la gomera")) islands.add("La Gomera")
        if (lower.contains("el hierro")) islands.add("El Hierro")
        if (lower.contains("la graciosa")) islands.add("La Graciosa")

        if (lower.contains("islas occidentales")) {
            islands.addAll(listOf("La Palma", "Tenerife", "La Gomera", "El Hierro"))
        }
        if (lower.contains("islas orientales")) {
            islands.addAll(listOf("Gran Canaria", "Lanzarote", "Fuerteventura", "La Graciosa"))
        }

        if (lower.contains("todas las islas") || lower.contains("archipiélago") || lower.contains("archipielago") || islands.distinct().size >= 6) {
            return listOf("Archipiélago Canario (Todas las islas)")
        }

        return if (islands.isNotEmpty()) islands.distinct() else listOf("Canarias")
    }

    private fun extractPdfUrl(rawHtml: String): String? {
        val matcher = Pattern.compile("href=[\"'](https?://[^\"']+\\.pdf)[\"']", Pattern.CASE_INSENSITIVE).matcher(rawHtml)
        var bestUrl: String? = null
        while (matcher.find()) {
            val url = matcher.group(1) ?: continue
            // Preferir los PDFs que contienen "Declaracion" o "Actualizacion"
            if (url.contains("Declaracion", ignoreCase = true) || url.contains("Actualizacion", ignoreCase = true)) {
                return url
            }
            if (bestUrl == null) {
                bestUrl = url
            }
        }
        return bestUrl
    }

    private fun extractSummary(title: String, cleanContent: String): String {
        // Buscar el primer párrafo descriptivo significativo
        val sentences = cleanContent.split(Pattern.compile("(?<=[.!?])\\s+"))
        val candidate = sentences.filter { it.length > 40 && !it.startsWith("Página:") && !it.startsWith("Última actualización") }
            .take(2)
            .joinToString(" ")
        return if (candidate.isNotBlank()) candidate.take(300) else title
    }

    private fun extractCivicGuidelines(cleanContent: String, phenomenon: String, level: GobCanEmergencyLevel): List<CivicGuideline> {
        val guidelines = mutableListOf<CivicGuideline>()
        val lower = cleanContent.lowercase(Locale.ROOT)

        // 1. Movilidad y carreteras
        val roadAdvice = when {
            lower.contains("desplazamientos por carretera") || lower.contains("pistas forestales") ->
                "Evite desplazamientos innecesarios. Transite solo por vías principales, evitando carreteras secundarias, pistas forestales y zonas de desprendimiento."
            phenomenon.contains("Viento") ->
                "Extreme la precaución al volante ante fuertes rachas de viento cruzado y mantenga mayor distancia de seguridad."
            phenomenon.contains("Lluvias") || phenomenon.contains("Inundaciones") ->
                "No cruce ni estacione en cauces de barrancos habitualmente secos ni zonas inundables ante crecidas súbitas."
            else ->
                "Planifique sus trayectos y manténgase informado del estado de las vías antes de circular."
        }
        guidelines.add(CivicGuideline("Desplazamientos y Tráfico", "🚗", roadAdvice))

        // 2. Trabajo, centros escolares y actividades
        val workAdvice = when {
            level == GobCanEmergencyLevel.ALERTA_MAXIMA || level == GobCanEmergencyLevel.EMERGENCIA ->
                "Alerta máxima: Se recomienda priorizar el teletrabajo siempre que sea posible y limitar las actividades al aire libre no esenciales. Siga las órdenes de suspensión lectiva si son declaradas."
            lower.contains("actividades") || lower.contains("escolar") || lower.contains("trabajo") ->
                "Suspenda o aplace actividades multitudinarias al aire libre y siga las indicaciones oficiales de Protección Civil."
            else ->
                "Extreme las precauciones en exteriores e infórmese sobre posibles limitaciones de actividades en centros públicos y laborales."
        }
        guidelines.add(CivicGuideline("Trabajo y Actividades", "🏫", workAdvice))

        // 3. Costas y litoral (si aplica o por defecto en temporal)
        if (phenomenon.contains("Costeros") || lower.contains("mar") || lower.contains("oleaje") || lower.contains("costa")) {
            val coastalAdvice = "Aléjese de diques, escolleras, paseos marítimos y playas con fuerte oleaje. No se detenga a realizar fotografías cerca de la rompiente y aplace actividades náuticas."
            guidelines.add(CivicGuideline("Costas y Playas", "🌊", coastalAdvice))
        }

        // 4. Autoprotección en el hogar
        val homeAdvice = when {
            phenomenon.contains("Viento") ->
                "Cierre y asegure puertas, ventanas y toldos. Retire macetas, jardineras y objetos de balcones y azoteas que puedan precipitarse a la calle."
            phenomenon.contains("Inundaciones") || phenomenon.contains("Lluvias") ->
                "Revise bajantes y desagües. En caso de penetración de agua en la vivienda, desconecte el interruptor general de la electricidad."
            else ->
                "Mantenga a mano linterna, teléfono móvil cargado y siga la información emitida por el 1-1-2 y los canales oficiales."
        }
        guidelines.add(CivicGuideline("Hogar y Autoprotección", "🏠", homeAdvice))

        return guidelines
    }

    private fun cleanHtml(html: String): String {
        return html
            .replace(Regex("<[^>]*>"), " ")
            .replace("&nbsp;", " ")
            .replace("&#8211;", "-")
            .replace("&#8212;", "—")
            .replace("&#8220;", "\"")
            .replace("&#8221;", "\"")
            .replace("&#8216;", "'")
            .replace("&#8217;", "'")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun formatDate(dateIso: String): String {
        if (dateIso.isBlank()) return ""
        try {
            val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.ROOT)
            val date = parser.parse(dateIso)
            if (date != null) {
                val formatter = SimpleDateFormat("d 'de' MMMM, HH:mm 'h'", Locale("es", "ES"))
                return formatter.format(date)
            }
        } catch (_: Exception) {}
        return dateIso.replace("T", " ")
    }

    private fun parseDateToMillis(dateIso: String): Long {
        if (dateIso.isBlank()) return 0L
        try {
            val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.ROOT)
            return parser.parse(dateIso)?.time ?: 0L
        } catch (_: Exception) {}
        return 0L
    }

    private fun saveToCache(jsonString: String) {
        sharedPrefs?.edit()
            ?.putString(CACHE_KEY_DATA, jsonString)
            ?.putLong(CACHE_KEY_TIMESTAMP, System.currentTimeMillis())
            ?.apply()
    }

    private fun loadFromCache(): List<GobCanEmergencyDeclaration> {
        val cachedJson = sharedPrefs?.getString(CACHE_KEY_DATA, null)
        if (!cachedJson.isNullOrBlank()) {
            try {
                return parseDeclarations(cachedJson)
            } catch (e: Exception) {
                Log.e(TAG, "Error parsing cached GobCan data: ${e.message}")
            }
        }
        return emptyList()
    }
}
