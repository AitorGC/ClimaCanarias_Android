package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.util.AemetZoneDetector

/**
 * Banner de Alerta Activa del Gobierno de Canarias para la parte superior de la pantalla.
 */
@Composable
fun GobCanActiveEmergencyBanner(
    declaration: GobCanEmergencyDeclaration,
    isDarkTheme: Boolean,
    onViewDetailsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val levelColor = Color(declaration.level.colorHex)
    val bgBrush = Brush.horizontalGradient(
        colors = listOf(
            levelColor.copy(alpha = if (isDarkTheme) 0.35f else 0.18f),
            levelColor.copy(alpha = if (isDarkTheme) 0.20f else 0.08f)
        )
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onViewDetailsClick() }
            .testTag("gobcan_active_emergency_banner"),
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent,
        border = BorderStroke(1.5.dp, levelColor.copy(alpha = 0.8f))
    ) {
        Box(
            modifier = Modifier
                .background(bgBrush)
                .padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Icono pulsante
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(levelColor.copy(alpha = 0.25f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = when (declaration.level) {
                            GobCanEmergencyLevel.ALERTA_MAXIMA, GobCanEmergencyLevel.EMERGENCIA -> "🚨"
                            GobCanEmergencyLevel.ALERTA -> "⚠️"
                            else -> "📢"
                        },
                        fontSize = 20.sp
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = levelColor
                        ) {
                            Text(
                                text = declaration.level.label.uppercase(),
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = declaration.plan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isDarkTheme) Color(0xFFBAE6FD) else Color(0xFF0369A1),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Text(
                        text = declaration.title,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isDarkTheme) Color.White else Color(0xFF1E293B),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    val scopeParts = mutableListOf<String>()
                    if (declaration.affectedIslands.isNotEmpty()) {
                        scopeParts.add("Islas: ${declaration.affectedIslands.joinToString(", ")}")
                    }
                    if (declaration.affectedZones.isNotEmpty()) {
                        scopeParts.add("Zonas: ${declaration.affectedZones.joinToString(", ")}")
                    }
                    if (scopeParts.isNotEmpty()) {
                        Text(
                            text = "Afecta a: ${scopeParts.joinToString(" · ")}",
                            fontSize = 11.sp,
                            color = if (isDarkTheme) Color(0xFFCBD5E1) else Color(0xFF475569),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                FilledTonalButton(
                    onClick = onViewDetailsClick,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = levelColor,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.defaultMinSize(minHeight = 36.dp)
                ) {
                    Text("Ver", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Default.ArrowForward,
                        contentDescription = "Ver detalles",
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

/**
 * Sección completa de la subpestaña del Gobierno de Canarias / 1-1-2.
 */
@Composable
fun GobCanAlertsView(
    state: GobCanAlertsUiState,
    isDarkTheme: Boolean,
    cardBackgroundColor: Color,
    onSurfaceColor: Color,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedIslandFilter by remember { mutableStateOf("Todas") }
    var selectedZoneFilter by remember { mutableStateOf("Todas las zonas") }
    var isHistoryExpanded by remember { mutableStateOf(false) }

    val islands = remember {
        listOf("Todas", "La Palma", "Tenerife", "Gran Canaria", "Lanzarote", "Fuerteventura", "La Gomera", "El Hierro")
    }

    val availableZones = remember(selectedIslandFilter) {
        if (selectedIslandFilter == "Todas") {
            emptyList()
        } else {
            AemetZoneDetector.ISLAND_TO_ZONES[selectedIslandFilter] ?: emptyList()
        }
    }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Cabecera institucional
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = if (isDarkTheme) Color(0xFF0F172A) else Color(0xFFF0FDF4),
            border = BorderStroke(1.dp, if (isDarkTheme) Color(0xFF1E293B) else Color(0xFFBBF7D0))
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(if (isDarkTheme) Color(0xFF1E293B) else Color(0xFFDCFCE7)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("🏛️", fontSize = 20.sp)
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Gobierno de Canarias · 1-1-2",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = onSurfaceColor
                    )
                    Text(
                        text = "Dirección General de Emergencias y Protección Civil (PEFMA / PEINCA). Resoluciones oficiales y pautas para la ciudadanía.",
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        color = onSurfaceColor.copy(alpha = 0.75f)
                    )
                }
            }
        }

        // Filtro horizontal por islas
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            islands.forEach { island ->
                val isSelected = selectedIslandFilter == island
                FilterChip(
                    selected = isSelected,
                    onClick = {
                        selectedIslandFilter = island
                        selectedZoneFilter = "Todas las zonas"
                    },
                    label = {
                        Text(
                            text = island,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = if (isDarkTheme) Color(0xFF0284C7) else Color(0xFF004993),
                        selectedLabelColor = Color.White,
                        containerColor = cardBackgroundColor,
                        labelColor = onSurfaceColor
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) (if (isDarkTheme) Color(0xFF38BDF8) else Color(0xFF0284C7))
                        else onSurfaceColor.copy(alpha = 0.12f)
                    ),
                    shape = RoundedCornerShape(20.dp)
                )
            }
        }

        // Filtro secundario por zonas AEMET / GobCan cuando se selecciona una isla con varias zonas
        if (availableZones.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val zoneOptions = listOf("Todas las zonas") + availableZones
                zoneOptions.forEach { zone ->
                    val isSelected = selectedZoneFilter == zone
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedZoneFilter = zone },
                        label = {
                            Text(
                                text = zone,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = if (isDarkTheme) Color(0xFF0369A1) else Color(0xFF0284C7),
                            selectedLabelColor = Color.White,
                            containerColor = cardBackgroundColor,
                            labelColor = onSurfaceColor
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) (if (isDarkTheme) Color(0xFF38BDF8) else Color(0xFF0284C7))
                            else onSurfaceColor.copy(alpha = 0.12f)
                        ),
                        shape = RoundedCornerShape(16.dp)
                    )
                }
            }
        }

        // Contenido según estado UI
        when (state) {
            is GobCanAlertsUiState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            color = if (isDarkTheme) Color(0xFF38BDF8) else Color(0xFF004993)
                        )
                        Text(
                            text = "Consultando resoluciones del Gobierno de Canarias...",
                            fontSize = 13.sp,
                            color = onSurfaceColor.copy(alpha = 0.7f)
                        )
                    }
                }
            }

            is GobCanAlertsUiState.Error -> {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = "Error",
                            tint = MaterialTheme.colorScheme.error
                        )
                        Text(
                            text = "No se pudieron cargar las alertas del 1-1-2",
                            fontWeight = FontWeight.Bold,
                            color = onSurfaceColor
                        )
                        Text(
                            text = state.message,
                            fontSize = 12.sp,
                            color = onSurfaceColor.copy(alpha = 0.7f)
                        )
                        Button(
                            onClick = onRefresh,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Reintentar")
                        }
                    }
                }
            }

            is GobCanAlertsUiState.Success -> {
                val (activeDeclarations, historicalDeclarations) = remember(
                    state.declarations,
                    selectedIslandFilter,
                    selectedZoneFilter
                ) {
                    val filtered = state.declarations.filter { item ->
                        val matchesIsland = if (selectedIslandFilter == "Todas") {
                            true
                        } else {
                            item.affectedIslands.isEmpty() || item.affectedIslands.any { island ->
                                island.contains(selectedIslandFilter, ignoreCase = true) ||
                                        island.contains("Todas las islas", ignoreCase = true) ||
                                        island.contains("Archipiélago", ignoreCase = true) ||
                                        island.contains("Canarias", ignoreCase = true)
                            }
                        }

                        val matchesZone = if (selectedIslandFilter == "Todas" || selectedZoneFilter == "Todas las zonas") {
                            true
                        } else {
                            item.affectedZones.isEmpty() || item.affectedZones.any { zone ->
                                AemetZoneDetector.doesWarningMatchZone(zone, selectedZoneFilter) ||
                                        AemetZoneDetector.doesWarningMatchZone(selectedZoneFilter, zone)
                            }
                        }

                        matchesIsland && matchesZone
                    }

                    val active = filtered.filter { it.isActive && !it.isSupersededOrFinalized }
                    val history = filtered.filter { !it.isActive || it.isSupersededOrFinalized }
                    Pair(active, history)
                }

                if (activeDeclarations.isEmpty() && historicalDeclarations.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Sin alertas",
                                tint = Color(0xFF10B981),
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                text = "Sin declaraciones registradas",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = onSurfaceColor
                            )
                            Text(
                                text = if (selectedIslandFilter == "Todas") {
                                    "No constan resoluciones de alerta o prealerta del Gobierno de Canarias en este momento."
                                } else {
                                    val zoneSuffix = if (selectedZoneFilter != "Todas las zonas") " en $selectedZoneFilter" else ""
                                    "No hay declaraciones de emergencia registradas para $selectedIslandFilter$zoneSuffix."
                                },
                                fontSize = 13.sp,
                                color = onSurfaceColor.copy(alpha = 0.7f),
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        if (activeDeclarations.isNotEmpty()) {
                            item(key = "active_alerts_header") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFF10B981))
                                        )
                                        Text(
                                            text = "Resoluciones en Vigor",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = onSurfaceColor
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color(0xFF10B981).copy(alpha = 0.15f)
                                    ) {
                                        Text(
                                            text = "${activeDeclarations.size} activas",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF10B981),
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            items(activeDeclarations, key = { it.id }) { item ->
                                GobCanAlertCard(
                                    declaration = item,
                                    isDarkTheme = isDarkTheme,
                                    cardBackgroundColor = cardBackgroundColor,
                                    onSurfaceColor = onSurfaceColor
                                )
                            }
                        } else {
                            item(key = "no_active_banner") {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isDarkTheme) Color(0xFF0F172A) else Color(0xFFF0FDF4),
                                    border = BorderStroke(1.dp, if (isDarkTheme) Color(0xFF1E293B) else Color(0xFFBBF7D0))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = "Sin alertas activas",
                                            tint = Color(0xFF10B981),
                                            modifier = Modifier.size(26.dp)
                                        )
                                        Column {
                                            Text(
                                                text = "Sin alertas en vigor en la selección actual",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = onSurfaceColor
                                            )
                                            Text(
                                                text = "No constan alertas activas en este territorio. Consulte el historial inferior para ver resoluciones finalizadas.",
                                                fontSize = 11.sp,
                                                color = onSurfaceColor.copy(alpha = 0.7f)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (historicalDeclarations.isNotEmpty()) {
                            item(key = "gobcan_history_section") {
                                GobCanHistoricalSection(
                                    historicalDeclarations = historicalDeclarations,
                                    isExpanded = isHistoryExpanded,
                                    onToggleExpand = { isHistoryExpanded = !isHistoryExpanded },
                                    isDarkTheme = isDarkTheme,
                                    cardBackgroundColor = cardBackgroundColor,
                                    onSurfaceColor = onSurfaceColor
                                )
                            }
                        }
                    }
                }
            }

            GobCanAlertsUiState.Idle -> {
                LaunchedEffect(Unit) {
                    onRefresh()
                }
            }
        }
    }
}

/**
 * Desplegable de Historial de Resoluciones Finalizadas o Superadas del Gobierno de Canarias / 1-1-2.
 */
@Composable
fun GobCanHistoricalSection(
    historicalDeclarations: List<GobCanEmergencyDeclaration>,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    isDarkTheme: Boolean,
    cardBackgroundColor: Color,
    onSurfaceColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onToggleExpand() }
            .testTag("gobcan_historical_section_header"),
        shape = RoundedCornerShape(16.dp),
        color = if (isDarkTheme) Color(0xFF0F172A).copy(alpha = 0.7f) else Color(0xFFF1F5F9),
        border = BorderStroke(1.dp, onSurfaceColor.copy(alpha = 0.12f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(onSurfaceColor.copy(alpha = 0.08f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("📁", fontSize = 16.sp)
                    }

                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Historial de Resoluciones Finalizadas",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = onSurfaceColor
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = onSurfaceColor.copy(alpha = 0.12f)
                            ) {
                                Text(
                                    text = "${historicalDeclarations.size}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = onSurfaceColor,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = if (isExpanded) "Toque para contraer el histórico" else "Avisos concluidos o rebajados por el 1-1-2 (toque para ver)",
                            fontSize = 11.sp,
                            color = onSurfaceColor.copy(alpha = 0.6f)
                        )
                    }
                }

                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (isExpanded) "Ocultar historial" else "Mostrar historial",
                    tint = onSurfaceColor.copy(alpha = 0.6f)
                )
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(
                    modifier = Modifier.padding(top = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    historicalDeclarations.forEach { decl ->
                        GobCanAlertCard(
                            declaration = decl,
                            isDarkTheme = isDarkTheme,
                            cardBackgroundColor = cardBackgroundColor,
                            onSurfaceColor = onSurfaceColor
                        )
                    }
                }
            }
        }
    }
}

/**
 * Tarjeta individual para una declaración oficial de emergencia del Gobierno de Canarias.
 */
@Composable
fun GobCanAlertCard(
    declaration: GobCanEmergencyDeclaration,
    isDarkTheme: Boolean,
    cardBackgroundColor: Color,
    onSurfaceColor: Color,
    modifier: Modifier = Modifier
) {
    val uriHandler = LocalUriHandler.current
    val levelColor = Color(declaration.level.colorHex)
    val isFinalized = !declaration.isActive || declaration.isSupersededOrFinalized
    var isExpanded by remember { mutableStateOf(!isFinalized) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("gobcan_alert_card_${declaration.id}"),
        shape = RoundedCornerShape(16.dp),
        color = cardBackgroundColor,
        border = BorderStroke(
            if (!isFinalized) 1.5.dp else 1.dp,
            if (!isFinalized) levelColor.copy(alpha = 0.6f) else onSurfaceColor.copy(alpha = 0.12f)
        ),
        tonalElevation = if (!isFinalized) 4.dp else 0.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Fila superior: Nivel de Severidad, Plan y Estado de validez
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Badge nivel
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = levelColor
                    ) {
                        Text(
                            text = declaration.level.label.uppercase(),
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }

                    // Badge Plan
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isDarkTheme) Color(0xFF1E293B) else Color(0xFFF1F5F9),
                        border = BorderStroke(1.dp, onSurfaceColor.copy(alpha = 0.15f))
                    ) {
                        Text(
                            text = declaration.plan.split(" ").first(),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = onSurfaceColor.copy(alpha = 0.85f),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                }

                // Indicador de estado y fecha
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (!isFinalized) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF10B981))
                        )
                        Text(
                            text = "En vigor",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF10B981)
                        )
                    } else {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = onSurfaceColor.copy(alpha = 0.08f)
                        ) {
                            Text(
                                text = "Finalizado",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = onSurfaceColor.copy(alpha = 0.6f),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            // Título de la resolución oficial
            Text(
                text = declaration.title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = onSurfaceColor,
                lineHeight = 20.sp
            )

            // Fecha y hora formateada
            if (declaration.formattedDate.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = "Fecha",
                        modifier = Modifier.size(13.dp),
                        tint = onSurfaceColor.copy(alpha = 0.6f)
                    )
                    Text(
                        text = declaration.formattedDate,
                        fontSize = 11.sp,
                        color = onSurfaceColor.copy(alpha = 0.65f)
                    )
                }
            }

            // Fila de Islas Afectadas
            if (declaration.affectedIslands.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Islas:",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = onSurfaceColor.copy(alpha = 0.8f)
                    )
                    declaration.affectedIslands.forEach { island ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (isDarkTheme) Color(0xFF0F172A) else Color(0xFFF8FAFC),
                            border = BorderStroke(1.dp, onSurfaceColor.copy(alpha = 0.15f))
                        ) {
                            Text(
                                text = island,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = onSurfaceColor,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            // Fila de Zonas Afectadas (Zonas AEMET delimitadas por el GobCan)
            if (declaration.affectedZones.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Zonas:",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = onSurfaceColor.copy(alpha = 0.8f)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        declaration.affectedZones.forEach { zone ->
                            val zoneIcon = when {
                                zone.contains("Cumbre", ignoreCase = true) -> "🏔️"
                                zone.contains("Norte", ignoreCase = true) -> "🧭"
                                zone.contains("Sur", ignoreCase = true) -> "☀️"
                                zone.contains("Metropolitana", ignoreCase = true) -> "🏙️"
                                zone.contains("Este", ignoreCase = true) -> "🌅"
                                zone.contains("Oeste", ignoreCase = true) -> "🌄"
                                else -> "📍"
                            }
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (isDarkTheme) Color(0xFF1E293B) else Color(0xFFF1F5F9),
                                border = BorderStroke(1.dp, if (!isFinalized) levelColor.copy(alpha = 0.4f) else onSurfaceColor.copy(alpha = 0.15f))
                            ) {
                                Text(
                                    text = "$zoneIcon $zone",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (!isFinalized) onSurfaceColor else onSurfaceColor.copy(alpha = 0.6f),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Alerta especial si incluye mensaje ES-Alert
            if (declaration.hasEsAlert) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isDarkTheme) Color(0xFF3B0764) else Color(0xFFF3E8FF),
                    border = BorderStroke(1.dp, Color(0xFFA855F7).copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("📱", fontSize = 16.sp)
                        Column {
                            Text(
                                text = "Aviso Masivo ES-Alert",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDarkTheme) Color(0xFFE9D5FF) else Color(0xFF581C87)
                            )
                            Text(
                                text = "El Gobierno de Canarias activa el sistema de alerta masiva a teléfonos móviles en las zonas afectadas.",
                                fontSize = 11.sp,
                                lineHeight = 15.sp,
                                color = if (isDarkTheme) Color(0xFFDDD6FE) else Color(0xFF6B21A8)
                            )
                        }
                    }
                }
            }

            // Desplegable de Pautas y Recomendaciones a la Población
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { isExpanded = !isExpanded },
                shape = RoundedCornerShape(12.dp),
                color = if (isDarkTheme) Color(0xFF0F172A) else Color(0xFFF8FAFC),
                border = BorderStroke(1.dp, onSurfaceColor.copy(alpha = 0.1f))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("🛡️", fontSize = 14.sp)
                            Text(
                                text = "Pautas de Protección Ciudadana y Movilidad",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = onSurfaceColor
                            )
                        }
                        Icon(
                            imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (isExpanded) "Ocultar" else "Mostrar",
                            modifier = Modifier.size(18.dp),
                            tint = onSurfaceColor.copy(alpha = 0.6f)
                        )
                    }

                    AnimatedVisibility(
                        visible = isExpanded,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Column(
                            modifier = Modifier.padding(top = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            declaration.civicGuidelines.forEach { guide ->
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(guide.iconEmoji, fontSize = 14.sp)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = guide.category,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = onSurfaceColor
                                        )
                                        Text(
                                            text = guide.advice,
                                            fontSize = 11.sp,
                                            lineHeight = 15.sp,
                                            color = onSurfaceColor.copy(alpha = 0.8f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Botones de acción inferiores: PDF Oficial y Comunicado
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!declaration.pdfUrl.isNullOrBlank()) {
                    Button(
                        onClick = {
                            try {
                                uriHandler.openUri(declaration.pdfUrl)
                            } catch (_: Exception) {}
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isDarkTheme) Color(0xFF0284C7) else Color(0xFF004993),
                            contentColor = Color.White
                        ),
                        modifier = Modifier.weight(1.2f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PictureAsPdf,
                            contentDescription = "PDF Oficial",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Resolución Oficial (PDF)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                OutlinedButton(
                    onClick = {
                        try {
                            uriHandler.openUri(declaration.webUrl)
                        } catch (_: Exception) {}
                    },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, onSurfaceColor.copy(alpha = 0.2f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = onSurfaceColor),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = "Web 112",
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Web 1-1-2",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}
