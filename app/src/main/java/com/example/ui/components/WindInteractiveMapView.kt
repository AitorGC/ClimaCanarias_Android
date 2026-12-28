package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.data.AemetWarningDomainData
import com.example.data.WindLayer
import com.example.data.WindMapData
import com.example.data.WindMapUiState
import com.example.data.interpolateDustAt
import com.example.data.interpolateWindAt
import com.example.util.AemetCanaryMapData
import com.example.util.AemetZoneDetector
import com.example.util.CanaryIslandDetector
import com.example.util.CanaryMapProjection
import com.example.util.MapCameraPreset
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private data class WindParticle(
    var x: Float,
    var y: Float,
    var prevX: Float,
    var prevY: Float,
    var age: Float,
    val maxAge: Float
)

@Composable
fun WindInteractiveMapView(
    state: WindMapUiState,
    warnings: List<AemetWarningDomainData>,
    onRetry: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme

    when (state) {
        is WindMapUiState.Idle, is WindMapUiState.Loading -> {
            Card(
                modifier = modifier
                    .fillMaxWidth()
                    .testTag("wind_map_loading_card"),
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
                        text = stringResource(R.string.wind_map_loading),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        is WindMapUiState.Error -> {
            Card(
                modifier = modifier
                    .fillMaxWidth()
                    .testTag("wind_map_error_card"),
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
                        text = stringResource(R.string.wind_map_error_title),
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
                        modifier = Modifier.testTag("wind_map_retry_button")
                    ) {
                        Text(stringResource(R.string.wind_map_retry))
                    }
                }
            }
        }

        is WindMapUiState.Success -> {
            WindInteractiveMapContent(
                data = state.data,
                warnings = warnings,
                onRefresh = onRefresh,
                modifier = modifier
            )
        }
    }
}

@Composable
private fun WindInteractiveMapContent(
    data: WindMapData,
    warnings: List<AemetWarningDomainData>,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val maxHourIndex = (data.times.size - 1).coerceAtLeast(0)

    var selectedLayer by remember { mutableStateOf(WindLayer.SUSTAINED) }
    var showAlertsAndCalima by remember { mutableStateOf(true) }
    var selectedHourIndex by remember(data.fetchedAtMillis) {
        mutableIntStateOf(data.currentHourIndex.coerceIn(0, maxHourIndex))
    }
    var isPlaying by remember { mutableStateOf(false) }

    // Camera state
    var selectedPreset by remember { mutableStateOf(MapCameraPreset.ALL) }
    var targetScale by remember { mutableFloatStateOf(1f) }
    var targetCenterX by remember { mutableFloatStateOf(CanaryMapProjection.MAP_WIDTH / 2f) }
    var targetCenterY by remember { mutableFloatStateOf(CanaryMapProjection.MAP_HEIGHT / 2f) }

    val animScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "windScale"
    )
    val animCenterX by animateFloatAsState(
        targetValue = targetCenterX,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "windCenterX"
    )
    val animCenterY by animateFloatAsState(
        targetValue = targetCenterY,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "windCenterY"
    )

    // Inspected point (defaults to Gran Canaria center)
    var inspectMapX by remember { mutableFloatStateOf(526f) }
    var inspectMapY by remember { mutableFloatStateOf(318f) }

    // Auto-pause playback & particles on lifecycle ON_PAUSE
    val lifecycleOwner = LocalLifecycleOwner.current
    var isResumed by remember { mutableStateOf(true) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            isResumed = when (event) {
                Lifecycle.Event.ON_RESUME -> true
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    isPlaying = false
                    false
                }
                else -> isResumed
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            isPlaying = false
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Hourly playback loop (~700ms per hour)
    LaunchedEffect(isPlaying, maxHourIndex) {
        while (isPlaying && maxHourIndex > 0) {
            delay(700L)
            selectedHourIndex = if (selectedHourIndex >= maxHourIndex) 0 else selectedHourIndex + 1
        }
    }

    // Build pre-rendered IDW wind heatmap bitmap (64×28 -> super fast <2ms)
    val heatmapBitmap = remember(data, selectedHourIndex, selectedLayer) {
        buildWindHeatmapBitmap(data, selectedHourIndex, selectedLayer)
    }

    // Relevant active wind/coastal/dust AEMET warnings
    val relevantWarnings = remember(warnings) {
        warnings.filter { warning ->
            CanaryIslandDetector.isWarningActive(warning) &&
                isWindOrCoastalOrDustWarning(warning)
        }
    }

    // Fixed particle pool (72 particles) for continuous airflow visualization
    val particles = remember {
        Array(72) {
            val rx = Random.nextFloat() * CanaryMapProjection.MAP_WIDTH
            val ry = Random.nextFloat() * CanaryMapProjection.MAP_HEIGHT
            WindParticle(rx, ry, rx, ry, Random.nextFloat() * 3f, 2.2f + Random.nextFloat() * 2.4f)
        }
    }
    var frameTick by remember { mutableLongStateOf(0L) }

    LaunchedEffect(isResumed, data, selectedHourIndex) {
        if (!isResumed) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                val dt = if (lastNanos == 0L) 0.016f else ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0.004f, 0.05f)
                lastNanos = nanos
                stepWindParticles(particles, data, selectedHourIndex, dt)
                frameTick = nanos
            }
        }
    }

    val inspectLatLon = remember(inspectMapX, inspectMapY) {
        CanaryMapProjection.mapToLatLon(inspectMapX, inspectMapY)
    }
    val inspectedWind = remember(inspectLatLon, data, selectedHourIndex) {
        interpolateWindAt(inspectLatLon.first, inspectLatLon.second, data.gridPoints, selectedHourIndex)
    }
    val inspectedDust = remember(inspectLatLon, data, selectedHourIndex) {
        interpolateDustAt(inspectLatLon.first, inspectLatLon.second, data.dustPoints, selectedHourIndex)
    }
    val inspectedZone = remember(inspectMapX, inspectMapY) {
        AemetCanaryMapData.findZoneAt(inspectMapX, inspectMapY)
    }
    val inspectedWarnings = remember(inspectedZone, relevantWarnings) {
        if (inspectedZone == null) emptyList()
        else relevantWarnings.filter {
            AemetZoneDetector.doesWarningMatchZone(it, inspectedZone.name, inspectedZone.isCoastal)
        }
    }

    val currentTimestampLabel = remember(data.times, selectedHourIndex, data.currentHourIndex) {
        formatWindTimestamp(data.times.getOrNull(selectedHourIndex), selectedHourIndex == data.currentHourIndex)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Layer & Overlay Toggle Row + Refresh
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = selectedLayer == WindLayer.SUSTAINED,
                    onClick = { selectedLayer = WindLayer.SUSTAINED },
                    label = { Text(stringResource(R.string.wind_map_layer_sustained), maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = colorScheme.primary,
                        selectedLabelColor = colorScheme.onPrimary
                    ),
                    modifier = Modifier.testTag("wind_layer_sustained_chip")
                )
                FilterChip(
                    selected = selectedLayer == WindLayer.GUSTS,
                    onClick = { selectedLayer = WindLayer.GUSTS },
                    label = { Text(stringResource(R.string.wind_map_layer_gusts), maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = colorScheme.primary,
                        selectedLabelColor = colorScheme.onPrimary
                    ),
                    modifier = Modifier.testTag("wind_layer_gusts_chip")
                )
                FilterChip(
                    selected = showAlertsAndCalima,
                    onClick = { showAlertsAndCalima = !showAlertsAndCalima },
                    label = {
                        val badge = if (relevantWarnings.isNotEmpty()) " (${relevantWarnings.size})" else ""
                        Text(stringResource(R.string.wind_map_overlay_alerts_calima) + badge, maxLines = 1)
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFFD98E2B),
                        selectedLabelColor = Color.White
                    ),
                    modifier = Modifier.testTag("wind_overlay_alerts_chip")
                )
            }
            IconButton(
                onClick = onRefresh,
                modifier = Modifier.testTag("wind_map_refresh_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = stringResource(R.string.wind_map_refresh_desc),
                    tint = colorScheme.onSurface
                )
            }
        }

        // Camera Presets Row (Todo, Prov. LP, Prov. TF, 7 Islands)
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
                        if (preset != MapCameraPreset.ALL && preset != MapCameraPreset.PROV_LP && preset != MapCameraPreset.PROV_TF) {
                            inspectMapX = preset.centerX
                            inspectMapY = preset.centerY
                        }
                    },
                    label = { Text(preset.shortLabel, fontSize = 12.sp, maxLines = 1) },
                    modifier = Modifier.testTag("wind_preset_${preset.name.lowercase()}")
                )
            }
        }

        if (data.isFromStaleCache) {
            Text(
                text = stringResource(R.string.wind_map_stale_notice),
                style = MaterialTheme.typography.labelSmall,
                color = colorScheme.tertiary,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

        // Interactive Wind Canvas
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(CanaryMapProjection.MAP_WIDTH / CanaryMapProjection.MAP_HEIGHT)
                .clip(RoundedCornerShape(18.dp))
                .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                .background(Color(0xFF0A1F38))
                .testTag("wind_interactive_canvas")
        ) {
            val canvasWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
            val canvasHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val newScale = (targetScale * zoom).coerceIn(1f, 4.5f)
                            targetScale = newScale
                            val baseScaleX = size.width / CanaryMapProjection.MAP_WIDTH
                            val baseScaleY = size.height / CanaryMapProjection.MAP_HEIGHT
                            val effScale = minOf(baseScaleX, baseScaleY) * newScale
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
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            val mapPt = screenToMap(offset, size.width.toFloat(), size.height.toFloat(), targetScale, targetCenterX, targetCenterY)
                            inspectMapX = mapPt.x.coerceIn(0f, CanaryMapProjection.MAP_WIDTH)
                            inspectMapY = mapPt.y.coerceIn(0f, CanaryMapProjection.MAP_HEIGHT)
                        }
                    }
            ) {
                // Consume frameTick inside draw lambda to animate particles smoothly without recomposing parent UI
                @Suppress("UNUSED_EXPRESSION")
                frameTick

                val baseScale = minOf(size.width / CanaryMapProjection.MAP_WIDTH, size.height / CanaryMapProjection.MAP_HEIGHT)
                val effectiveScale = baseScale * animScale
                val drawWidth = CanaryMapProjection.MAP_WIDTH * effectiveScale
                val drawHeight = CanaryMapProjection.MAP_HEIGHT * effectiveScale

                // Ocean gradient backdrop
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF0A1D35), Color(0xFF0E2F52), Color(0xFF091B30))
                    )
                )

                withTransform({
                    translate(
                        left = size.width / 2f - animCenterX * effectiveScale,
                        top = size.height / 2f - animCenterY * effectiveScale
                    )
                    scale(scaleX = effectiveScale, scaleY = effectiveScale, pivot = Offset.Zero)
                }) {
                    // 1. Subtle coordinate grid
                    drawGraticule()

                    // 2. Wind / Gust IDW heatmap bitmap
                    drawImage(
                        image = heatmapBitmap,
                        srcOffset = IntOffset.Zero,
                        srcSize = IntSize(heatmapBitmap.width, heatmapBitmap.height),
                        dstOffset = IntOffset.Zero,
                        dstSize = IntSize(CanaryMapProjection.MAP_WIDTH.toInt(), CanaryMapProjection.MAP_HEIGHT.toInt()),
                        alpha = 0.66f,
                        filterQuality = FilterQuality.Medium
                    )

                    // 3. Optional Calima haze halos
                    if (showAlertsAndCalima) {
                        drawCalimaOverlay(data, selectedHourIndex)
                    }

                    // 4. AEMET warning coastal/land overlays & island silhouettes
                    drawCanaryPolygons(
                        showAlerts = showAlertsAndCalima,
                        relevantWarnings = relevantWarnings
                    )

                    // 5. Animated airflow particles
                    drawWindParticles(particles, data, selectedHourIndex, selectedLayer)

                    // 6. Crisp wind direction arrows on coarse grid points
                    drawWindArrows(data, selectedHourIndex, selectedLayer, animScale)

                    // 7. Inspection pin
                    drawCircle(
                        color = Color.White,
                        radius = (8f / animScale).coerceIn(2.5f, 9f),
                        center = Offset(inspectMapX, inspectMapY),
                        style = Stroke(width = (2.5f / animScale).coerceIn(0.8f, 3f))
                    )
                    drawCircle(
                        color = Color(0xFFFFD600),
                        radius = (4f / animScale).coerceIn(1.5f, 5f),
                        center = Offset(inspectMapX, inspectMapY)
                    )
                }

                // Prevent lint warning about unused dimension helper
                if (drawWidth <= 0f || drawHeight <= 0f || canvasWidthPx <= 0f || canvasHeightPx <= 0f) {
                    return@Canvas
                }
            }

            // Compact speed legend overlay (bottom-left)
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp)
                    .background(Color.Black.copy(alpha = 0.58f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("0", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Medium)
                Box(
                    modifier = Modifier
                        .width(72.dp)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color(CanaryMapProjection.windSpeedToColorArgb(0.0, 1f)),
                                    Color(CanaryMapProjection.windSpeedToColorArgb(22.0, 1f)),
                                    Color(CanaryMapProjection.windSpeedToColorArgb(42.0, 1f)),
                                    Color(CanaryMapProjection.windSpeedToColorArgb(65.0, 1f)),
                                    Color(CanaryMapProjection.windSpeedToColorArgb(95.0, 1f))
                                )
                            )
                        )
                )
                Text("100+ km/h", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Medium)
            }
        }

        // 48h Hourly Timeline Slider with Play/Pause
        Surface(
            color = colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { isPlaying = !isPlaying },
                    modifier = Modifier.testTag("wind_timeline_play_button")
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(
                            if (isPlaying) R.string.wind_map_pause_desc else R.string.wind_map_play_desc
                        ),
                        tint = colorScheme.primary
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = currentTimestampLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onSurface
                        )
                        Text(
                            text = "Open-Meteo · 48h",
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                    Slider(
                        value = selectedHourIndex.toFloat(),
                        onValueChange = {
                            isPlaying = false
                            selectedHourIndex = it.roundToInt().coerceIn(0, maxHourIndex)
                        },
                        valueRange = 0f..maxHourIndex.toFloat().coerceAtLeast(1f),
                        colors = SliderDefaults.colors(
                            thumbColor = colorScheme.primary,
                            activeTrackColor = colorScheme.primary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("wind_timeline_slider")
                    )
                }
            }
        }

        // Inspection Detail Card
        WindInspectionCard(
            zoneName = inspectedZone?.name ?: "Aguas de Canarias",
            lat = inspectLatLon.first,
            lon = inspectLatLon.second,
            speedKmh = inspectedWind.speedKmh,
            gustKmh = inspectedWind.gustKmh,
            directionDeg = inspectedWind.directionDeg,
            dustUgM3 = inspectedDust.dustUgM3,
            pm10UgM3 = inspectedDust.pm10UgM3,
            matchingWarnings = inspectedWarnings
        )

        Text(
            text = stringResource(R.string.wind_map_tap_hint),
            style = MaterialTheme.typography.labelSmall,
            color = colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
    }
}

@Composable
private fun WindInspectionCard(
    zoneName: String,
    lat: Double,
    lon: Double,
    speedKmh: Double,
    gustKmh: Double,
    directionDeg: Double,
    dustUgM3: Double,
    pm10UgM3: Double,
    matchingWarnings: List<AemetWarningDomainData>
) {
    val colorScheme = MaterialTheme.colorScheme
    val beaufort = remember(speedKmh) { CanaryMapProjection.beaufortForKmh(speedKmh) }
    val calima = remember(dustUgM3, pm10UgM3) { CanaryMapProjection.classifyCalima(dustUgM3, pm10UgM3) }
    val cardinal = remember(directionDeg) { CanaryMapProjection.degToCardinal(directionDeg) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("wind_inspection_card"),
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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = zoneName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = String.format(Locale.US, "%.2f° N, %.2f° O", lat, kotlin.math.abs(lon)),
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    color = Color(beaufort.colorArgb).copy(alpha = 0.22f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = "Bft ${beaufort.level} · ${beaufort.label}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WindMetricPill(
                    label = "Sostenido",
                    value = "${speedKmh.roundToInt()} km/h",
                    modifier = Modifier.weight(1f)
                )
                WindMetricPill(
                    label = "Rachas",
                    value = "${gustKmh.roundToInt()} km/h",
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    color = colorScheme.surfaceContainerHighest,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Dirección", style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.Navigation,
                                contentDescription = null,
                                tint = colorScheme.primary,
                                modifier = Modifier
                                    .size(14.dp)
                                    .rotate((directionDeg + 180.0).toFloat())
                            )
                            Text(
                                text = "$cardinal ${directionDeg.roundToInt()}°",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.onSurface,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Calima pill
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(Color(calima.colorArgb), CircleShape)
                )
                Text(
                    text = "Calima: ${calima.label} (Polvo ${dustUgM3.roundToInt()} · PM10 ${pm10UgM3.roundToInt()} µg/m³)",
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.onSurfaceVariant
                )
            }

            // Matching AEMET warnings
            matchingWarnings.take(2).forEach { w ->
                val badgeColor = warningColorForLevel(w.nivel)
                Surface(
                    color = badgeColor.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Air,
                            contentDescription = null,
                            tint = badgeColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${w.nivel ?: "Aviso"} · ${w.fenomeno ?: "Viento/Costero"}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WindMetricPill(label: String, value: String, modifier: Modifier = Modifier) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        color = colorScheme.surfaceContainerHighest,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

private fun buildWindHeatmapBitmap(
    data: WindMapData,
    hourIndex: Int,
    layer: WindLayer
): androidx.compose.ui.graphics.ImageBitmap {
    val w = 64
    val h = 28
    val pixels = IntArray(w * h)
    for (py in 0 until h) {
        val mapY = (py + 0.5f) / h * CanaryMapProjection.MAP_HEIGHT
        for (px in 0 until w) {
            val mapX = (px + 0.5f) / w * CanaryMapProjection.MAP_WIDTH
            val (lat, lon) = CanaryMapProjection.mapToLatLon(mapX, mapY)
            val interp = interpolateWindAt(lat, lon, data.gridPoints, hourIndex)
            val value = if (layer == WindLayer.GUSTS) interp.gustKmh else interp.speedKmh
            pixels[py * w + px] = CanaryMapProjection.windSpeedToColorArgb(value, alpha = 1f)
        }
    }
    val bmp = android.graphics.Bitmap.createBitmap(pixels, w, h, android.graphics.Bitmap.Config.ARGB_8888)
    return bmp.asImageBitmap()
}

private fun stepWindParticles(
    particles: Array<WindParticle>,
    data: WindMapData,
    hourIndex: Int,
    dt: Float
) {
    for (p in particles) {
        p.prevX = p.x
        p.prevY = p.y
        val (lat, lon) = CanaryMapProjection.mapToLatLon(p.x, p.y)
        val w = interpolateWindAt(lat, lon, data.gridPoints, hourIndex)
        val speedFactor = 1.65f
        // Map space: +X is East (u > 0), -Y is North (v > 0)
        p.x += (w.uComponent * speedFactor * dt).toFloat()
        p.y -= (w.vComponent * speedFactor * dt).toFloat()
        p.age += dt
        if (p.age >= p.maxAge || p.x < -10f || p.x > CanaryMapProjection.MAP_WIDTH + 10f ||
            p.y < -10f || p.y > CanaryMapProjection.MAP_HEIGHT + 10f
        ) {
            val nx = Random.nextFloat() * CanaryMapProjection.MAP_WIDTH
            val ny = Random.nextFloat() * CanaryMapProjection.MAP_HEIGHT
            p.x = nx; p.y = ny; p.prevX = nx; p.prevY = ny; p.age = 0f
        }
    }
}

private fun DrawScope.drawGraticule() {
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

private fun DrawScope.drawCalimaOverlay(data: WindMapData, hourIndex: Int) {
    for (dp in data.dustPoints) {
        val idx = hourIndex.coerceIn(0, (dp.dustValues.size - 1).coerceAtLeast(0))
        val dust = dp.dustValues.getOrElse(idx) { 0.0 }
        val pm10 = dp.pm10Values.getOrElse(idx) { 0.0 }
        val status = CanaryMapProjection.classifyCalima(dust, pm10)
        if (status.severity <= 0) continue
        val alpha = (0.14f + status.severity * 0.09f).coerceAtMost(0.48f)
        val radius = 75f + status.severity * 24f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFD98E2B).copy(alpha = alpha), Color.Transparent),
                center = Offset(dp.mapX, dp.mapY),
                radius = radius
            ),
            radius = radius,
            center = Offset(dp.mapX, dp.mapY)
        )
    }
}

private fun DrawScope.drawCanaryPolygons(
    showAlerts: Boolean,
    relevantWarnings: List<AemetWarningDomainData>
) {
    // Draw coastal warning halos first
    if (showAlerts && relevantWarnings.isNotEmpty()) {
        for (zone in AemetCanaryMapData.ZONES.filter { it.isCoastal }) {
            val matched = relevantWarnings.filter {
                AemetZoneDetector.doesWarningMatchZone(it, zone.name, true)
            }
            if (matched.isNotEmpty()) {
                val c = warningColorForLevel(matched.first().nivel)
                for (poly in zone.polygons) {
                    if (poly.size < 3) continue
                    val path = buildPolygonPath(poly)
                    drawPath(path, color = c.copy(alpha = 0.22f))
                    drawPath(path, color = c.copy(alpha = 0.78f), style = Stroke(width = 2f))
                }
            }
        }
    }

    // Draw terrestrial island silhouettes on top
    for (zone in AemetCanaryMapData.ZONES.filter { !it.isCoastal }) {
        val matched = if (showAlerts) {
            relevantWarnings.filter { AemetZoneDetector.doesWarningMatchZone(it, zone.name, false) }
        } else emptyList()
        val fillColor = if (matched.isNotEmpty()) {
            warningColorForLevel(matched.first().nivel).copy(alpha = 0.48f)
        } else {
            Color(0xFF1E3242).copy(alpha = 0.72f)
        }
        val strokeColor = if (matched.isNotEmpty()) {
            warningColorForLevel(matched.first().nivel)
        } else {
            Color.White.copy(alpha = 0.78f)
        }
        for (poly in zone.polygons) {
            if (poly.size < 3) continue
            val path = buildPolygonPath(poly)
            drawPath(path, color = fillColor)
            drawPath(path, color = strokeColor, style = Stroke(width = 1.6f))
        }
    }
}

private fun DrawScope.drawWindParticles(
    particles: Array<WindParticle>,
    data: WindMapData,
    hourIndex: Int,
    layer: WindLayer
) {
    for (p in particles) {
        val lifeRatio = (p.age / p.maxAge).coerceIn(0f, 1f)
        val fade = sin(lifeRatio * PI).toFloat()
        val alpha = (fade * 0.72f).coerceIn(0f, 0.8f)
        val dx = p.x - p.prevX
        val dy = p.y - p.prevY
        val trailLen = 3.2f
        val start = Offset(p.x - dx * trailLen, p.y - dy * trailLen)
        val end = Offset(p.x, p.y)
        val speedBoost = if (layer == WindLayer.GUSTS) 1.15f else 1.0f
        if (dx * dx + dy * dy > 0.0001f && data.gridPoints.isNotEmpty()) {
            drawLine(
                color = Color.White.copy(alpha = alpha),
                start = start,
                end = end,
                strokeWidth = 1.45f * speedBoost,
                cap = StrokeCap.Round
            )
        }
    }
}

private fun DrawScope.drawWindArrows(
    data: WindMapData,
    hourIndex: Int,
    layer: WindLayer,
    scale: Float
) {
    val arrowLen = (15f / scale.coerceAtLeast(1f)).coerceIn(5.5f, 16f)
    val headLen = arrowLen * 0.36f
    val strokeW = (1.5f / scale.coerceAtLeast(1f)).coerceIn(0.6f, 1.8f)

    data.gridPoints.forEachIndexed { idx, pt ->
        // Keep zoomed-out view airy by showing every other point when scale < 1.6
        if (scale < 1.6f && (idx % 2 == 1)) return@forEachIndexed
        val hIdx = hourIndex.coerceIn(0, (pt.windDirections.size - 1).coerceAtLeast(0))
        val fromDeg = pt.windDirections.getOrElse(hIdx) { 0.0 }
        val speed = if (layer == WindLayer.GUSTS) {
            pt.windGusts.getOrElse(hIdx) { 0.0 }
        } else {
            pt.windSpeeds.getOrElse(hIdx) { 0.0 }
        }
        val toRad = ((fromDeg + 180.0) * PI) / 180.0
        val ux = sin(toRad).toFloat()
        val uy = -cos(toRad).toFloat()
        val half = arrowLen / 2f
        val start = Offset(pt.mapX - ux * half, pt.mapY - uy * half)
        val tip = Offset(pt.mapX + ux * half, pt.mapY + uy * half)

        val alpha = if (speed > 35.0) 0.92f else 0.72f
        val color = Color.White.copy(alpha = alpha)
        drawLine(color, start, tip, strokeWidth = strokeW, cap = StrokeCap.Round)

        val leftRad = toRad + 2.55
        val rightRad = toRad - 2.55
        drawLine(color, tip, Offset(tip.x + (sin(leftRad) * headLen).toFloat(), tip.y - (cos(leftRad) * headLen).toFloat()), strokeWidth = strokeW, cap = StrokeCap.Round)
        drawLine(color, tip, Offset(tip.x + (sin(rightRad) * headLen).toFloat(), tip.y - (cos(rightRad) * headLen).toFloat()), strokeWidth = strokeW, cap = StrokeCap.Round)
    }
}

private fun buildPolygonPath(poly: List<Pair<Float, Float>>): Path {
    return Path().apply {
        moveTo(poly[0].first, poly[0].second)
        for (i in 1 until poly.size) {
            lineTo(poly[i].first, poly[i].second)
        }
        close()
    }
}

private fun screenToMap(
    tap: Offset,
    viewW: Float,
    viewH: Float,
    scale: Float,
    centerX: Float,
    centerY: Float
): Offset {
    val baseScale = minOf(viewW / CanaryMapProjection.MAP_WIDTH, viewH / CanaryMapProjection.MAP_HEIGHT)
    val effScale = (baseScale * scale).coerceAtLeast(0.001f)
    val mx = (tap.x - viewW / 2f) / effScale + centerX
    val my = (tap.y - viewH / 2f) / effScale + centerY
    return Offset(mx, my)
}

private fun isWindOrCoastalOrDustWarning(w: AemetWarningDomainData): Boolean {
    val f = (w.fenomeno ?: "").lowercase()
    return f.contains("viento") || f.contains("coster") || f.contains("oleaje") ||
        f.contains("polvo") || f.contains("calima") || f.contains("mar")
}

private fun warningColorForLevel(nivel: String?): Color {
    return when {
        nivel?.contains("rojo", ignoreCase = true) == true -> Color(0xFFE53935)
        nivel?.contains("naranja", ignoreCase = true) == true -> Color(0xFFFF8F00)
        nivel?.contains("amarillo", ignoreCase = true) == true -> Color(0xFFFFD600)
        else -> Color(0xFF42A5F5)
    }
}

private fun formatWindTimestamp(iso: String?, isNow: Boolean): String {
    if (iso.isNullOrBlank()) return "Ahora"
    val hhmm = if (iso.contains("T")) iso.substringAfter("T").take(5) else iso.take(5)
    return if (isNow) "Ahora · $hhmm" else {
        val datePart = iso.substringBefore("T").split("-")
        if (datePart.size == 3) "${datePart[2]}/${datePart[1]} · $hhmm" else hhmm
    }
}
