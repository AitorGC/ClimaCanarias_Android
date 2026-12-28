package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Anchor
import androidx.compose.material.icons.rounded.BeachAccess
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.TideCurvePoint
import com.example.data.TideMapData
import com.example.data.TideMapNode
import com.example.data.TideMapUiState
import com.example.data.TideNodeType
import com.example.data.TideTrend
import com.example.util.AemetCanaryMapData
import com.example.util.CanaryMapProjection
import com.example.util.MapCameraPreset
import java.util.Locale
import kotlin.math.hypot

private enum class TideFilter(val labelRes: Int, val testTag: String) {
    ALL(R.string.tide_map_filter_all, "tide_filter_all_chip"),
    PORTS(R.string.tide_map_filter_ports, "tide_filter_ports_chip"),
    BEACHES(R.string.tide_map_filter_beaches, "tide_filter_beaches_chip")
}

@Composable
fun TideInteractiveMapView(
    state: TideMapUiState,
    onRetry: () -> Unit,
    onRefresh: () -> Unit,
    onOpenBeach: (beachId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme

    when (state) {
        is TideMapUiState.Idle, is TideMapUiState.Loading -> {
            Card(
                modifier = modifier
                    .fillMaxWidth()
                    .testTag("tide_map_loading_card"),
                colors = CardDefaults.cardColors(containerColor = colorScheme.surfaceContainerLow),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp, horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(color = colorScheme.primary)
                    Text(
                        text = stringResource(R.string.tide_map_loading),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        is TideMapUiState.Error -> {
            Card(
                modifier = modifier
                    .fillMaxWidth()
                    .testTag("tide_map_error_card"),
                colors = CardDefaults.cardColors(containerColor = colorScheme.errorContainer.copy(alpha = 0.55f)),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Warning,
                        contentDescription = null,
                        tint = colorScheme.error,
                        modifier = Modifier.size(36.dp)
                    )
                    Text(
                        text = stringResource(R.string.tide_map_error_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onSurface
                    )
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = onRetry,
                        modifier = Modifier.testTag("tide_map_retry_button")
                    ) {
                        Text(stringResource(R.string.tide_map_retry))
                    }
                }
            }
        }

        is TideMapUiState.Success -> {
            TideInteractiveMapContent(
                data = state.data,
                onRefresh = onRefresh,
                onOpenBeach = onOpenBeach,
                modifier = modifier
            )
        }
    }
}

@Composable
private fun TideInteractiveMapContent(
    data: TideMapData,
    onRefresh: () -> Unit,
    onOpenBeach: (beachId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme

    var activeFilter by remember { mutableStateOf(TideFilter.ALL) }
    var selectedPreset by remember { mutableStateOf(MapCameraPreset.ALL) }
    var selectedNodeId by remember(data.fetchedAtMillis) {
        mutableStateOf(data.nodes.firstOrNull()?.id)
    }

    var targetScale by remember { mutableFloatStateOf(1f) }
    var targetCenterX by remember { mutableFloatStateOf(CanaryMapProjection.MAP_WIDTH / 2f) }
    var targetCenterY by remember { mutableFloatStateOf(CanaryMapProjection.MAP_HEIGHT / 2f) }

    val animScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "tideScale"
    )
    val animCenterX by animateFloatAsState(
        targetValue = targetCenterX,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "tideCenterX"
    )
    val animCenterY by animateFloatAsState(
        targetValue = targetCenterY,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "tideCenterY"
    )

    val visibleNodes = remember(data.nodes, activeFilter) {
        when (activeFilter) {
            TideFilter.ALL -> data.nodes
            TideFilter.PORTS -> data.nodes.filter { it.type == TideNodeType.PORT }
            TideFilter.BEACHES -> data.nodes.filter { it.type == TideNodeType.BEACH }
        }
    }

    val selectedNode = remember(visibleNodes, selectedNodeId) {
        visibleNodes.firstOrNull { it.id == selectedNodeId } ?: visibleNodes.firstOrNull()
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Filter chips + refresh
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TideFilter.entries.forEach { filter ->
                    val count = when (filter) {
                        TideFilter.ALL -> data.nodes.size
                        TideFilter.PORTS -> data.nodes.count { it.type == TideNodeType.PORT }
                        TideFilter.BEACHES -> data.nodes.count { it.type == TideNodeType.BEACH }
                    }
                    FilterChip(
                        selected = activeFilter == filter,
                        onClick = { activeFilter = filter },
                        label = { Text("${stringResource(filter.labelRes)} ($count)", maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colorScheme.primary,
                            selectedLabelColor = colorScheme.onPrimary
                        ),
                        modifier = Modifier.testTag(filter.testTag)
                    )
                }
            }
            IconButton(
                onClick = onRefresh,
                modifier = Modifier.testTag("tide_map_refresh_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = stringResource(R.string.tide_map_refresh_desc),
                    tint = colorScheme.onSurface
                )
            }
        }

        // Island focus chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MapCameraPreset.entries.forEach { preset ->
                FilterChip(
                    selected = selectedPreset == preset,
                    onClick = {
                        selectedPreset = preset
                        targetScale = preset.scale
                        targetCenterX = preset.centerX
                        targetCenterY = preset.centerY
                        // Focus first visible node in that island/province
                        val match = visibleNodes.firstOrNull { preset.matchesIsland(it.island) }
                        if (match != null) {
                            selectedNodeId = match.id
                        }
                    },
                    label = { Text(preset.shortLabel, fontSize = 12.sp, maxLines = 1) },
                    modifier = Modifier.testTag("tide_preset_${preset.name.lowercase()}")
                )
            }
        }

        if (data.isFromStaleCache) {
            Text(
                text = stringResource(R.string.tide_map_stale_notice),
                style = MaterialTheme.typography.labelSmall,
                color = colorScheme.tertiary,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

        // Interactive Tides Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(CanaryMapProjection.MAP_WIDTH / CanaryMapProjection.MAP_HEIGHT)
                .clip(RoundedCornerShape(18.dp))
                .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                .background(Color(0xFF0A223D))
                .testTag("tide_interactive_canvas")
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(visibleNodes) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val newScale = (targetScale * zoom).coerceIn(1f, 4.5f)
                            targetScale = newScale
                            val baseScale = minOf(size.width / CanaryMapProjection.MAP_WIDTH, size.height / CanaryMapProjection.MAP_HEIGHT)
                            val effScale = baseScale * newScale
                            if (effScale > 0f) {
                                val nextX = targetCenterX - pan.x / effScale
                                val nextY = targetCenterY - pan.y / effScale
                                val halfW = (CanaryMapProjection.MAP_WIDTH / (2f * newScale)).coerceAtLeast(60f)
                                val halfH = (CanaryMapProjection.MAP_HEIGHT / (2f * newScale)).coerceAtLeast(30f)
                                targetCenterX = nextX.coerceIn(halfW.coerceAtMost(500f), (CanaryMapProjection.MAP_WIDTH - halfW).coerceAtLeast(500f))
                                targetCenterY = nextY.coerceIn(halfH.coerceAtMost(220f), (CanaryMapProjection.MAP_HEIGHT - halfH).coerceAtLeast(220f))
                            }
                        }
                    }
                    .pointerInput(visibleNodes, targetScale, targetCenterX, targetCenterY) {
                        detectTapGestures { tap ->
                            val baseScale = minOf(size.width / CanaryMapProjection.MAP_WIDTH, size.height / CanaryMapProjection.MAP_HEIGHT)
                            val effScale = (baseScale * targetScale).coerceAtLeast(0.001f)
                            val mx = (tap.x - size.width / 2f) / effScale + targetCenterX
                            val my = (tap.y - size.height / 2f) / effScale + targetCenterY
                            val threshold = (34f / targetScale).coerceIn(10f, 38f)
                            val closest = visibleNodes.minByOrNull { hypot(it.mapX - mx, it.mapY - my) }
                            if (closest != null && hypot(closest.mapX - mx, closest.mapY - my) <= threshold) {
                                selectedNodeId = closest.id
                            }
                        }
                    }
            ) {
                val baseScale = minOf(size.width / CanaryMapProjection.MAP_WIDTH, size.height / CanaryMapProjection.MAP_HEIGHT)
                val effScale = baseScale * animScale

                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF0A213A), Color(0xFF0E3A5E), Color(0xFF081B30))
                    )
                )

                withTransform({
                    translate(
                        left = size.width / 2f - animCenterX * effScale,
                        top = size.height / 2f - animCenterY * effScale
                    )
                    scale(scaleX = effScale, scaleY = effScale, pivot = Offset.Zero)
                }) {
                    drawTideGraticule()
                    drawTideIslands()
                    drawTideMarkers(visibleNodes, selectedNode?.id, animScale)
                }
            }

            // Legend (bottom-left)
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp)
                    .background(Color.Black.copy(alpha = 0.58f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendDot(colorForTrend(TideTrend.RISING), "↑ Subiendo")
                LegendDot(colorForTrend(TideTrend.FALLING), "↓ Bajando")
                LegendDot(colorForTrend(TideTrend.HIGH), "≈ Pleamar")
                LegendDot(colorForTrend(TideTrend.LOW), "▁ Bajamar")
            }
        }

        // Selected Node Detail Card
        if (selectedNode != null) {
            TideNodeDetailCard(
                node = selectedNode,
                onOpenBeach = onOpenBeach
            )
        }

        Text(
            text = stringResource(R.string.tide_map_tap_hint),
            style = MaterialTheme.typography.labelSmall,
            color = colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Box(modifier = Modifier.size(7.dp).background(color, CircleShape))
        Text(label, color = Color.White, fontSize = 9.sp, maxLines = 1)
    }
}

@Composable
private fun TideNodeDetailCard(
    node: TideMapNode,
    onOpenBeach: (beachId: String) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val trendColor = colorForTrend(node.snapshot.trend)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tide_detail_card"),
        colors = CardDefaults.cardColors(containerColor = colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = trendColor.copy(alpha = 0.18f),
                        shape = CircleShape,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (node.type == TideNodeType.PORT) Icons.Rounded.Anchor else Icons.Rounded.BeachAccess,
                                contentDescription = node.type.label,
                                tint = trendColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = node.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "${node.island} · ${node.type.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onSurfaceVariant
                            )
                            Surface(
                                color = colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = node.source,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = String.format(Locale.US, "%.2f m", node.snapshot.currentHeightMeters),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = colorScheme.onSurface
                    )
                    Text(
                        text = "${node.snapshot.trend.symbol} ${node.snapshot.trend.label}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = trendColor
                    )
                }
            }

            // Mini 24h sinusoidal tide curve
            if (node.snapshot.curvePoints.isNotEmpty()) {
                MiniTideCurveChart(
                    points = node.snapshot.curvePoints,
                    currentHourFraction = node.snapshot.currentHourFraction,
                    accentColor = trendColor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(74.dp)
                )
            }

            // Next Pleamar & Next Bajamar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TideExtremaPill(
                    label = stringResource(R.string.tide_map_next_high),
                    time = node.snapshot.nextPleamarTime ?: "--:--",
                    height = node.snapshot.nextPleamarHeight,
                    accent = colorForTrend(TideTrend.HIGH),
                    modifier = Modifier.weight(1f)
                )
                TideExtremaPill(
                    label = stringResource(R.string.tide_map_next_low),
                    time = node.snapshot.nextBajamarTime ?: "--:--",
                    height = node.snapshot.nextBajamarHeight,
                    accent = colorForTrend(TideTrend.LOW),
                    modifier = Modifier.weight(1f)
                )
            }

            // Direct jump to PLAYA tab for beach nodes
            if (node.beachId != null) {
                Button(
                    onClick = { onOpenBeach(node.beachId) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tide_open_beach_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = colorScheme.primary)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Waves,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.tide_map_open_beach), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun TideExtremaPill(
    label: String,
    time: String,
    height: Double?,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        color = colorScheme.surfaceContainerHighest,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = time,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
                Text(
                    text = if (height != null) String.format(Locale.US, "%.2f m", height) else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun MiniTideCurveChart(
    points: List<TideCurvePoint>,
    currentHourFraction: Float,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val gridColor = colorScheme.outlineVariant.copy(alpha = 0.5f)
    val nowMarkerColor = Color(0xFFFFD600)

    Column(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(colorScheme.surfaceContainerHighest.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                .padding(horizontal = 6.dp, vertical = 6.dp)
        ) {
            val minH = points.minOf { it.heightMeters }
            val maxH = points.maxOf { it.heightMeters }
            val spanH = (maxH - minH).coerceAtLeast(0.2)

            fun xFor(h: Float) = (h / 24f).coerceIn(0f, 1f) * size.width
            fun yFor(m: Double) = (1f - ((m - minH) / spanH).toFloat()).coerceIn(0f, 1f) * size.height

            // Midline
            drawLine(
                color = gridColor,
                start = Offset(0f, size.height * 0.5f),
                end = Offset(size.width, size.height * 0.5f),
                strokeWidth = 1f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
            )

            val strokePath = Path()
            val fillPath = Path()
            points.forEachIndexed { idx, pt ->
                val px = xFor(pt.hourOfDay)
                val py = yFor(pt.heightMeters)
                if (idx == 0) {
                    strokePath.moveTo(px, py)
                    fillPath.moveTo(px, size.height)
                    fillPath.lineTo(px, py)
                } else {
                    strokePath.lineTo(px, py)
                    fillPath.lineTo(px, py)
                }
            }
            fillPath.lineTo(size.width, size.height)
            fillPath.close()

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(accentColor.copy(alpha = 0.35f), accentColor.copy(alpha = 0.03f))
                )
            )
            drawPath(
                path = strokePath,
                color = accentColor,
                style = Stroke(width = 2.4f, cap = StrokeCap.Round)
            )

            // Current time vertical cursor & dot
            val nowX = xFor(currentHourFraction)
            val nearest = points.minByOrNull { kotlin.math.abs(it.hourOfDay - currentHourFraction) }
            if (nearest != null) {
                val nowY = yFor(nearest.heightMeters)
                drawLine(
                    color = nowMarkerColor.copy(alpha = 0.65f),
                    start = Offset(nowX, 0f),
                    end = Offset(nowX, size.height),
                    strokeWidth = 1.6f
                )
                drawCircle(color = Color.White, radius = 5.5f, center = Offset(nowX, nowY))
                drawCircle(color = nowMarkerColor, radius = 3.5f, center = Offset(nowX, nowY))
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("00:00", fontSize = 9.sp, color = colorScheme.onSurfaceVariant)
            Text("06:00", fontSize = 9.sp, color = colorScheme.onSurfaceVariant)
            Text("12:00", fontSize = 9.sp, color = colorScheme.onSurfaceVariant)
            Text("18:00", fontSize = 9.sp, color = colorScheme.onSurfaceVariant)
            Text("24:00", fontSize = 9.sp, color = colorScheme.onSurfaceVariant)
        }
    }
}

private fun DrawScope.drawTideGraticule() {
    val lineColor = Color.White.copy(alpha = 0.08f)
    for (lon in -18..-13) {
        val (x1, y1) = CanaryMapProjection.latLonToMap(27.2, lon.toDouble())
        val (x2, y2) = CanaryMapProjection.latLonToMap(29.6, lon.toDouble())
        drawLine(lineColor, Offset(x1, y1), Offset(x2, y2), strokeWidth = 1f)
    }
    for (lat in listOf(27.5, 28.0, 28.5, 29.0)) {
        val (x1, y1) = CanaryMapProjection.latLonToMap(lat, -18.8)
        val (x2, y2) = CanaryMapProjection.latLonToMap(lat, -12.8)
        drawLine(lineColor, Offset(x1, y1), Offset(x2, y2), strokeWidth = 1f)
    }
}

private fun DrawScope.drawTideIslands() {
    for (zone in AemetCanaryMapData.ZONES.filter { !it.isCoastal }) {
        for (poly in zone.polygons) {
            if (poly.size < 3) continue
            val path = Path().apply {
                moveTo(poly[0].first, poly[0].second)
                for (i in 1 until poly.size) lineTo(poly[i].first, poly[i].second)
                close()
            }
            drawPath(path, color = Color(0xFF1F384A))
            drawPath(path, color = Color(0xFF81D4FA).copy(alpha = 0.55f), style = Stroke(width = 1.6f))
        }
    }
}

private fun DrawScope.drawTideMarkers(
    nodes: List<TideMapNode>,
    selectedId: String?,
    scale: Float
) {
    val baseRadius = (8.5f / scale.coerceAtLeast(1f)).coerceIn(2.8f, 9f)
    val haloRadius = baseRadius * 1.9f

    for (node in nodes) {
        val color = colorForTrend(node.snapshot.trend)
        val isSelected = node.id == selectedId
        val center = Offset(node.mapX, node.mapY)

        if (isSelected) {
            drawCircle(
                color = Color(0xFFFFD600).copy(alpha = 0.35f),
                radius = haloRadius,
                center = center
            )
            drawCircle(
                color = Color(0xFFFFD600),
                radius = baseRadius * 1.38f,
                center = center,
                style = Stroke(width = (2.2f / scale).coerceIn(0.8f, 2.5f))
            )
        }

        if (node.type == TideNodeType.PORT) {
            val side = baseRadius * 1.7f
            drawRect(
                color = color,
                topLeft = Offset(center.x - side / 2f, center.y - side / 2f),
                size = Size(side, side)
            )
            drawRect(
                color = Color.White,
                topLeft = Offset(center.x - side / 2f, center.y - side / 2f),
                size = Size(side, side),
                style = Stroke(width = (1.6f / scale).coerceIn(0.6f, 2f))
            )
        } else {
            drawCircle(color = color, radius = baseRadius, center = center)
            drawCircle(
                color = Color.White,
                radius = baseRadius,
                center = center,
                style = Stroke(width = (1.5f / scale).coerceIn(0.55f, 1.8f))
            )
        }
    }
}

private fun colorForTrend(trend: TideTrend): Color {
    return when (trend) {
        TideTrend.RISING -> Color(0xFF26A69A)
        TideTrend.FALLING -> Color(0xFF5C6BC0)
        TideTrend.HIGH -> Color(0xFFFFB300)
        TideTrend.LOW -> Color(0xFF90A4AE)
    }
}
