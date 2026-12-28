package com.example.data

/**
 * Niveles oficiales de emergencia según los planes de Protección Civil de Canarias (PEFMA, PLATECA, PEINCA).
 */
enum class GobCanEmergencyLevel(
    val label: String,
    val priority: Int,
    val colorHex: Long,
    val bgTintHex: Long
) {
    EMERGENCIA("Emergencia", 4, 0xFF991B1B, 0xFFFCE7F3),
    ALERTA_MAXIMA("Alerta Máxima", 3, 0xFFDC2626, 0xFFFEE2E2),
    ALERTA("Alerta", 2, 0xFFEA580C, 0xFFFFEDD5),
    PREALERTA("Prealerta", 1, 0xFFF59E0B, 0xFFFEF3C7),
    INFO("Informativo", 0, 0xFF0284C7, 0xFFE0F2FE),
    FINALIZACION("Finalizado", 0, 0xFF0284C7, 0xFFE0F2FE)
}

/**
 * Pauta o recomendación cívica para la población (movilidad, trabajo, costas, hogar).
 */
data class CivicGuideline(
    val category: String,
    val iconEmoji: String,
    val advice: String
)

/**
 * Declaración oficial de emergencia del Gobierno de Canarias (Dirección General de Emergencias / 1-1-2).
 */
data class GobCanEmergencyDeclaration(
    val id: Long,
    val title: String,
    val dateIso: String,
    val formattedDate: String,
    val level: GobCanEmergencyLevel,
    val plan: String, // ej. PEFMA, PEINCA, PLATECA, INFOCA
    val phenomenon: String = "Meteorología adversa", // ej. Viento, Lluvias, Inundaciones, Costeros
    val affectedIslands: List<String>,
    val affectedZones: List<String> = emptyList(),
    val summary: String = "",
    val civicGuidelines: List<CivicGuideline> = emptyList(),
    val hasEsAlert: Boolean = false,
    val pdfUrl: String? = null,
    val pdfTitle: String? = null,
    val webUrl: String = "",
    val isActive: Boolean,
    val isSupersededOrFinalized: Boolean = false
)

/**
 * Estado UI para la pestaña y banners de avisos del Gobierno de Canarias.
 */
sealed interface GobCanAlertsUiState {
    object Idle : GobCanAlertsUiState
    object Loading : GobCanAlertsUiState
    data class Success(
        val declarations: List<GobCanEmergencyDeclaration>,
        val lastUpdated: String
    ) : GobCanAlertsUiState
    data class Error(val message: String) : GobCanAlertsUiState
}
