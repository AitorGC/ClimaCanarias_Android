package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AemetWarningDomainData
import com.example.util.AemetCanaryMapData
import com.example.util.AemetZoneDetector
import com.example.util.CanaryIslandDetector
import com.example.util.MapZonePolygon
import com.example.util.WarningTemporalStatus

@Composable
fun AemetNavigableMapView(
    warnings: List<AemetWarningDomainData>,
    isDarkTheme: Boolean,
    cardBackgroundColor: Color,
    onSurfaceColor: Color,
    modifier: Modifier = Modifier
) {
    // 1. Clasificación temporal
    val activeWarnings = remember(warnings) {
        warnings.filter { CanaryIslandDetector.isWarningActive(it) }
    }
    val tomorrowWarnings = remember(warnings) {
        warnings.filter {
            CanaryIslandDetector.getWarningTemporalInfo(it).status == WarningTemporalStatus.TOMORROW
        }
    }
    val allUpcomingWarnings = remember(warnings) {
        warnings.filter {
            CanaryIslandDetector.isWarningUpcoming(it)
        }
    }

    // Pestañas temporales condicionales:
    // "En curso", "Mañana" y "Previstos" SÓLO aparecen si existen avisos en su respectivo periodo.
    data class PeriodTab(val id: Int, val label: String, val warningsList: List<AemetWarningDomainData>)

    val availableTabs = remember(activeWarnings, tomorrowWarnings, allUpcomingWarnings) {
        val list = mutableListOf<PeriodTab>()
        if (activeWarnings.isNotEmpty()) {
            list.add(PeriodTab(0, "⚡ En curso (${activeWarnings.size})", activeWarnings))
        }
        if (tomorrowWarnings.isNotEmpty()) {
            list.add(PeriodTab(1, "☀️ Mañana (${tomorrowWarnings.size})", tomorrowWarnings))
        }
        if (allUpcomingWarnings.isNotEmpty()) {
            list.add(PeriodTab(2, "🔮 Previstos (${allUpcomingWarnings.size})", allUpcomingWarnings))
        }
        if (list.isEmpty()) {
            list.add(PeriodTab(3, "Sin avisos", emptyList()))
        }
        list
    }

    var selectedTabIndex by remember { mutableIntStateOf(0) }
    val safeIndex = selectedTabIndex.coerceIn(0, availableTabs.lastIndex)
    val currentTab = availableTabs[safeIndex]
    val currentPeriodWarnings = currentTab.warningsList

    // 2. Zona seleccionada para inspección
    val allZones = remember { AemetCanaryMapData.ZONES }
    val terrestrialZones = remember { allZones.filter { !it.isCoastal } }

    var selectedZoneCode by remember {
        // Seleccionar por defecto la primera con aviso, o Norte de Gran Canaria
        val firstWithAlert = allZones.firstOrNull { zone ->
            currentPeriodWarnings.any { AemetZoneDetector.doesWarningMatchZone(it, zone.name, zone.isCoastal) }
        }?.code ?: "659001"
        mutableStateOf(firstWithAlert)
    }

    val selectedZone = remember(selectedZoneCode) {
        allZones.firstOrNull { it.code == selectedZoneCode } ?: terrestrialZones[0]
    }

    // Si cambia el periodo temporal y la zona actual no tiene alerta, enfocar automáticamente una con alerta
    LaunchedEffect(currentTab.id, currentPeriodWarnings) {
        val currentHasAlert = currentPeriodWarnings.any { AemetZoneDetector.doesWarningMatchZone(it, selectedZone.name, selectedZone.isCoastal) }
        if (!currentHasAlert) {
            val firstWithAlert = allZones.firstOrNull { zone ->
                currentPeriodWarnings.any { AemetZoneDetector.doesWarningMatchZone(it, zone.name, zone.isCoastal) }
            }
            if (firstWithAlert != null) {
                selectedZoneCode = firstWithAlert.code
            }
        }
    }

    // Avisos asociados a la zona seleccionada
    val selectedZoneWarnings = remember(selectedZone, currentPeriodWarnings) {
        currentPeriodWarnings.filter { AemetZoneDetector.doesWarningMatchZone(it, selectedZone.name, selectedZone.isCoastal) }
    }

    val highestWarning = remember(selectedZoneWarnings) {
        selectedZoneWarnings.firstOrNull { it.nivel?.contains("rojo", ignoreCase = true) == true }
            ?: selectedZoneWarnings.firstOrNull { it.nivel?.contains("naranja", ignoreCase = true) == true }
            ?: selectedZoneWarnings.firstOrNull { it.nivel?.contains("amarillo", ignoreCase = true) == true }
            ?: selectedZoneWarnings.firstOrNull()
    }

    // Transformación para zoom y paneo
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Cabecera descriptiva
        Text(
            text = "Mapa Oficial de Avisos AEMET Canarias",
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            color = onSurfaceColor
        )
        Text(
            text = "Toca o haz zoom en cualquier zona terrestre o marítima para ver avisos en curso o previstos.",
            fontSize = 12.sp,
            color = onSurfaceColor.copy(alpha = 0.7f)
        )

        // Filtro Temporal Condicional
        if (availableTabs.size > 1) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                availableTabs.forEachIndexed { index, tab ->
                    val isSelected = selectedTabIndex == index
                    val bg = if (isSelected) {
                        if (isDarkTheme) Color(0xFF0284C7) else Color(0xFF004993)
                    } else {
                        if (isDarkTheme) Color(0xFF1E293B) else Color(0xFFE8EEF5)
                    }
                    val fg = if (isSelected) Color.White else onSurfaceColor

                    Surface(
                        onClick = { selectedTabIndex = index },
                        shape = RoundedCornerShape(16.dp),
                        color = bg,
                        border = if (!isSelected) BorderStroke(1.dp, onSurfaceColor.copy(alpha = 0.15f)) else null,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = tab.label,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = fg,
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Leyenda Oficial
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendPill("Rojo", Color(0xFFEF4444))
            LegendPill("Naranja", Color(0xFFF97316))
            LegendPill("Amarillo", Color(0xFFFACC15))
            LegendPill("Sin avisos", if (isDarkTheme) Color(0xFF334155) else Color(0xFFCBD5E1))
        }

        // CONTENEDOR DEL MAPA CANVAS NAVEGABLE
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(290.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(if (isDarkTheme) Color(0xFF0F172A) else Color(0xFFE0F2FE))
                .border(
                    BorderStroke(1.dp, if (isDarkTheme) Color(0xFF1E293B) else Color(0xFFBAE6FD)),
                    RoundedCornerShape(16.dp)
                )
        ) {
            // Lienzo interactivo del mapa oficial de Canarias
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            scale = (scale * zoom).coerceIn(1f, 4f)
                            offset = if (scale == 1f) Offset.Zero else offset + pan
                        }
                    }
                    .pointerInput(allZones, scale, offset) {
                        detectTapGestures { tapOffset ->
                            // Transformar coordenadas de pantalla al espacio base 1000x440
                            val canvasW = size.width.toFloat()
                            val canvasH = size.height.toFloat()

                            val fitScale = minOf(canvasW / AemetCanaryMapData.MAP_WIDTH, canvasH / AemetCanaryMapData.MAP_HEIGHT)
                            val originX = (canvasW - AemetCanaryMapData.MAP_WIDTH * fitScale) / 2f
                            val originY = (canvasH - AemetCanaryMapData.MAP_HEIGHT * fitScale) / 2f

                            val worldX = (tapOffset.x - originX - offset.x) / (fitScale * scale)
                            val worldY = (tapOffset.y - originY - offset.y) / (fitScale * scale)

                            val tappedZone = AemetCanaryMapData.findZoneAt(worldX, worldY)
                            if (tappedZone != null) {
                                selectedZoneCode = tappedZone.code
                            }
                        }
                    }
            ) {
                val canvasW = size.width
                val canvasH = size.height

                val fitScale = minOf(canvasW / AemetCanaryMapData.MAP_WIDTH, canvasH / AemetCanaryMapData.MAP_HEIGHT)
                val originX = (canvasW - AemetCanaryMapData.MAP_WIDTH * fitScale) / 2f
                val originY = (canvasH - AemetCanaryMapData.MAP_HEIGHT * fitScale) / 2f

                // Dibujar cuadrícula marina sutil
                val gridColor = if (isDarkTheme) Color(0xFF1E293B).copy(alpha = 0.5f) else Color(0xFFBAE6FD).copy(alpha = 0.5f)
                val step = 60f * fitScale * scale
                var xPos = (originX + offset.x) % step
                while (xPos < canvasW) {
                    drawLine(gridColor, Offset(xPos, 0f), Offset(xPos, canvasH), strokeWidth = 0.5f)
                    xPos += step
                }

                // 1. DIBUJAR ZONAS COSTERAS (Buffer marítimo exterior)
                val coastalZones = allZones.filter { it.isCoastal }
                for (zone in coastalZones) {
                    val matching = currentPeriodWarnings.filter { AemetZoneDetector.doesWarningMatchZone(it, zone.name, isCoastalZone = true) }
                    val highest = matching.firstOrNull { it.nivel?.contains("rojo", ignoreCase = true) == true }
                        ?: matching.firstOrNull { it.nivel?.contains("naranja", ignoreCase = true) == true }
                        ?: matching.firstOrNull { it.nivel?.contains("amarillo", ignoreCase = true) == true }
                        ?: matching.firstOrNull()

                    val isSelected = zone.code == selectedZoneCode

                    val fillColor = when {
                        highest?.nivel?.contains("rojo", ignoreCase = true) == true -> Color(0xFFEF4444).copy(alpha = 0.40f)
                        highest?.nivel?.contains("naranja", ignoreCase = true) == true -> Color(0xFFF97316).copy(alpha = 0.40f)
                        highest?.nivel?.contains("amarillo", ignoreCase = true) == true -> Color(0xFFFACC15).copy(alpha = 0.40f)
                        else -> if (isDarkTheme) Color(0xFF1E293B).copy(alpha = 0.25f) else Color(0xFFB0C4DE).copy(alpha = 0.25f)
                    }

                    val strokeColor = when {
                        highest?.nivel?.contains("rojo", ignoreCase = true) == true -> Color(0xFFEF4444)
                        highest?.nivel?.contains("naranja", ignoreCase = true) == true -> Color(0xFFF97316)
                        highest?.nivel?.contains("amarillo", ignoreCase = true) == true -> Color(0xFFEAB308)
                        else -> if (isDarkTheme) Color(0xFF334155).copy(alpha = 0.6f) else Color(0xFF94A3B8).copy(alpha = 0.6f)
                    }

                    for (poly in zone.polygons) {
                        if (poly.isEmpty()) continue
                        val path = Path()
                        val p0 = poly[0]
                        val sx0 = originX + offset.x + p0.first * fitScale * scale
                        val sy0 = originY + offset.y + p0.second * fitScale * scale
                        path.moveTo(sx0, sy0)

                        for (i in 1 until poly.size) {
                            val pt = poly[i]
                            val sx = originX + offset.x + pt.first * fitScale * scale
                            val sy = originY + offset.y + pt.second * fitScale * scale
                            path.lineTo(sx, sy)
                        }
                        path.close()

                        drawPath(path, fillColor, style = Fill)
                        drawPath(path, strokeColor, style = Stroke(width = if (isSelected) 2.5f else 1f))
                    }
                }

                // 2. DIBUJAR ZONAS TERRESTRES (Islas y subzonas)
                for (zone in terrestrialZones) {
                    val matching = currentPeriodWarnings.filter { AemetZoneDetector.doesWarningMatchZone(it, zone.name, isCoastalZone = false) }
                    val highest = matching.firstOrNull { it.nivel?.contains("rojo", ignoreCase = true) == true }
                        ?: matching.firstOrNull { it.nivel?.contains("naranja", ignoreCase = true) == true }
                        ?: matching.firstOrNull { it.nivel?.contains("amarillo", ignoreCase = true) == true }
                        ?: matching.firstOrNull()

                    val isSelected = zone.code == selectedZoneCode

                    val landFillColor = when {
                        highest?.nivel?.contains("rojo", ignoreCase = true) == true -> Color(0xFFEF4444)
                        highest?.nivel?.contains("naranja", ignoreCase = true) == true -> Color(0xFFF97316)
                        highest?.nivel?.contains("amarillo", ignoreCase = true) == true -> Color(0xFFFACC15)
                        else -> if (isDarkTheme) Color(0xFF334155) else Color(0xFFCBD5E1)
                    }

                    val landStrokeColor = if (isSelected) {
                        Color(0xFF38BDF8)
                    } else {
                        when {
                            highest?.nivel?.contains("rojo", ignoreCase = true) == true -> Color(0xFFB91C1C)
                            highest?.nivel?.contains("naranja", ignoreCase = true) == true -> Color(0xFFC2410C)
                            highest?.nivel?.contains("amarillo", ignoreCase = true) == true -> Color(0xFFA16207)
                            else -> if (isDarkTheme) Color(0xFF0F172A) else Color(0xFF475569)
                        }
                    }

                    for (poly in zone.polygons) {
                        if (poly.isEmpty()) continue
                        val path = Path()
                        val p0 = poly[0]
                        val sx0 = originX + offset.x + p0.first * fitScale * scale
                        val sy0 = originY + offset.y + p0.second * fitScale * scale
                        path.moveTo(sx0, sy0)

                        for (i in 1 until poly.size) {
                            val pt = poly[i]
                            val sx = originX + offset.x + pt.first * fitScale * scale
                            val sy = originY + offset.y + pt.second * fitScale * scale
                            path.lineTo(sx, sy)
                        }
                        path.close()

                        drawPath(path, landFillColor, style = Fill)
                        drawPath(path, landStrokeColor, style = Stroke(width = if (isSelected) 3.5f else 1.2f))
                    }

                    // Marcador si está seleccionada
                    if (isSelected) {
                        val cx = originX + offset.x + zone.labelX * fitScale * scale
                        val cy = originY + offset.y + zone.labelY * fitScale * scale
                        drawCircle(Color(0xFF38BDF8), radius = 6f * scale.coerceIn(1f, 2f), center = Offset(cx, cy))
                        drawCircle(Color.White, radius = 3f * scale.coerceIn(1f, 2f), center = Offset(cx, cy))
                    }
                }
            }

            // Controles de Zoom Flotantes
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SmallFloatingButton(text = "+") {
                    scale = (scale * 1.3f).coerceAtMost(4f)
                }
                SmallFloatingButton(text = "−") {
                    scale = (scale / 1.3f).coerceAtLeast(1f)
                    if (scale == 1f) offset = Offset.Zero
                }
                SmallFloatingButton(icon = true) {
                    scale = 1f
                    offset = Offset.Zero
                }
            }

            // Indicador de zona enfocada en esquina superior izquierda
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (isDarkTheme) Color(0xFF0F172A).copy(alpha = 0.85f) else Color.White.copy(alpha = 0.9f),
                border = BorderStroke(1.dp, if (isDarkTheme) Color(0xFF334155) else Color(0xFFCBD5E1)),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
            ) {
                Text(
                    text = "📍 ${selectedZone.name}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isDarkTheme) Color.White else Color(0xFF0F172A),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        // Barra Rápida de Selección de Zonas (Chips Horizontales)
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(allZones) { zone ->
                val isSelected = zone.code == selectedZoneCode
                val hasAlert = currentPeriodWarnings.any { AemetZoneDetector.doesWarningMatchZone(it, zone.name, zone.isCoastal) }
                val chipColor = if (isSelected) {
                    Color(0xFF0284C7)
                } else if (hasAlert) {
                    Color(0xFFF59E0B).copy(alpha = if (isDarkTheme) 0.25f else 0.15f)
                } else {
                    cardBackgroundColor
                }

                Surface(
                    onClick = { selectedZoneCode = zone.code },
                    shape = RoundedCornerShape(12.dp),
                    color = chipColor,
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) Color(0xFF38BDF8) else if (hasAlert) Color(0xFFF59E0B) else onSurfaceColor.copy(alpha = 0.15f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (hasAlert) Text("⚠️", fontSize = 11.sp)
                        Text(
                            text = zone.name,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) Color.White else onSurfaceColor
                        )
                    }
                }
            }
        }

        // FICHA DETALLADA DE LA ZONA SELECCIONADA
        SelectedZoneNavigableDetailCard(
            zone = selectedZone,
            highestWarning = highestWarning,
            warnings = selectedZoneWarnings,
            isDarkTheme = isDarkTheme,
            cardBackgroundColor = cardBackgroundColor,
            onSurfaceColor = onSurfaceColor
        )
    }
}

@Composable
private fun SelectedZoneNavigableDetailCard(
    zone: MapZonePolygon,
    highestWarning: AemetWarningDomainData?,
    warnings: List<AemetWarningDomainData>,
    isDarkTheme: Boolean,
    cardBackgroundColor: Color,
    onSurfaceColor: Color
) {
    val levelColor = when {
        highestWarning?.nivel?.contains("rojo", ignoreCase = true) == true -> Color(0xFFEF4444)
        highestWarning?.nivel?.contains("naranja", ignoreCase = true) == true -> Color(0xFFF97316)
        highestWarning?.nivel?.contains("amarillo", ignoreCase = true) == true -> Color(0xFFD97706)
        else -> Color(0xFF10B981)
    }

    val municipalities = remember(zone.name) {
        AemetZoneDetector.getMunicipalitiesForZone(zone.name)
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = cardBackgroundColor,
        border = BorderStroke(1.5.dp, levelColor.copy(alpha = 0.8f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Cabecera Zona
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "📍 ${zone.name}",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = onSurfaceColor
                    )
                    Text(
                        text = if (zone.isCoastal) "Zona Costera / Marítima • Código AEMET: ${zone.code}" else "Zona Terrestre Oficial • Código AEMET: ${zone.code}",
                        fontSize = 11.sp,
                        color = onSurfaceColor.copy(alpha = 0.6f)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = levelColor.copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, levelColor)
                ) {
                    Text(
                        text = if (highestWarning != null) "AVISO ${highestWarning.nivel?.uppercase()}" else "SIN AVISOS",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = levelColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Información de avisos o ausencia de avisos
            if (highestWarning != null) {
                warnings.forEach { warning ->
                    val tempInfo = CanaryIslandDetector.getWarningTemporalInfo(warning)
                    val recommendation = AemetZoneDetector.getOfficialRecommendation(warning.nivel)

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isDarkTheme) Color(0xFF0F172A) else Color(0xFFF1F5F9),
                        border = BorderStroke(0.5.dp, levelColor.copy(alpha = 0.3f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "⚠️ ${warning.fenomeno ?: "Fenómeno Adverso"}",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = levelColor
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = levelColor.copy(alpha = 0.15f)
                                ) {
                                    Text(
                                        text = tempInfo.badgeText,
                                        fontSize = 9.sp,
                                        color = levelColor,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "⏱️ Validez: ${tempInfo.timeRangeText}",
                                fontSize = 11.sp,
                                color = onSurfaceColor.copy(alpha = 0.8f)
                            )

                            if (!warning.descripcion.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = warning.descripcion,
                                    fontSize = 12.sp,
                                    color = onSurfaceColor.copy(alpha = 0.85f),
                                    lineHeight = 16.sp
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // Recomendación Oficial
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = levelColor.copy(alpha = 0.1f),
                                border = BorderStroke(0.5.dp, levelColor.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text("📢", fontSize = 13.sp)
                                    Column {
                                        Text(
                                            text = "Recomendación Oficial Plan Meteoalerta:",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = levelColor
                                        )
                                        Text(
                                            text = recommendation,
                                            fontSize = 11.sp,
                                            color = onSurfaceColor,
                                            lineHeight = 15.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isDarkTheme) Color(0xFF0F172A) else Color(0xFFF1F5F9),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("🟢", fontSize = 22.sp)
                        Column {
                            Text(
                                text = "Sin avisos meteorológicos en esta zona",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF10B981)
                            )
                            Text(
                                text = "Condiciones meteorológicas dentro de los umbrales normales.",
                                fontSize = 11.sp,
                                color = onSurfaceColor.copy(alpha = 0.7f)
                            )
                        }
                    }
                }
            }

            if (municipalities.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "🏛️ Municipios comprendidos (${municipalities.size}):",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = onSurfaceColor.copy(alpha = 0.7f)
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = municipalities.joinToString(", "),
                    fontSize = 11.sp,
                    color = onSurfaceColor.copy(alpha = 0.85f),
                    lineHeight = 15.sp
                )
            }
        }
    }
}

@Composable
private fun SmallFloatingButton(
    text: String = "",
    icon: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = Color(0xFF0F172A).copy(alpha = 0.8f),
        border = BorderStroke(1.dp, Color(0xFF334155)),
        modifier = Modifier.size(32.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (icon) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Restablecer zoom",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            } else {
                Text(
                    text = text,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
        }
    }
}

@Composable
private fun LegendPill(label: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            fontSize = 11.sp,
            color = Color.Gray
        )
    }
}
