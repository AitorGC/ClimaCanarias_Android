package com.example.ui.screens

import android.content.Context


import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.BackHandler
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import android.Manifest
import androidx.activity.result.contract.ActivityResultContracts
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.Scope
import android.app.Activity

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.*
import com.example.db.FavoriteStation
import com.example.ui.animations.WeatherAnimations
import com.example.ui.components.ClimaIcon
import com.example.ui.components.AirQualityIndicator
import com.example.ui.components.BeachSelectionDropdown
import com.example.ui.components.FavoriteCitiesManager
import com.example.ui.components.MarineWeatherScreenMode
import com.example.ui.components.TrendChart
import com.example.ui.components.DailyForecastDetailBottomSheet
import com.example.ui.components.SunAndUvBlock
import com.example.ui.components.SunCycleCard
import com.example.ui.components.UvIndexCard
import com.example.ui.components.CompactAirQualitySummary
import com.example.ui.components.AllergyWarningBanner
import com.example.ui.components.AllergyAlertsSection
import com.example.ui.components.GobCanActiveEmergencyBanner
import com.example.ui.components.GobCanAlertsView
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Badge
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import com.example.viewmodel.WeatherUiState
import com.example.viewmodel.WarningsUiState
import com.example.viewmodel.WeatherViewModel
import com.example.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalPermissionsApi::class)
@Composable
fun MainWeatherScreen(
    viewModel: WeatherViewModel,
    initialPage: Int = 0,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.weatherUiState.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val favoriteBeaches by viewModel.favoriteBeaches.collectAsStateWithLifecycle()
    val favoriteStations by viewModel.favoriteStations.collectAsStateWithLifecycle()
    val selectedCity by viewModel.selectedCity.collectAsStateWithLifecycle()
    val actualLocation by viewModel.actualLocation.collectAsStateWithLifecycle()
    val isCelsius by viewModel.isCelsius.collectAsStateWithLifecycle()
    val isDarkTheme by viewModel.isDarkTheme.collectAsStateWithLifecycle()
    val isAmoledTheme by viewModel.isAmoledTheme.collectAsStateWithLifecycle()
    val isAutoDarkMode by viewModel.isAutoDarkMode.collectAsStateWithLifecycle()
    val aemetAlert by viewModel.aemetAlert.collectAsStateWithLifecycle()

    val userProfile by viewModel.cloudSync.userProfile.collectAsStateWithLifecycle()
    val isSyncing by viewModel.cloudSync.isSyncing.collectAsStateWithLifecycle()
    val lastSyncTime by viewModel.cloudSync.lastSyncTime.collectAsStateWithLifecycle()

    val beaches by viewModel.beaches.collectAsStateWithLifecycle()
    val selectedBeach by viewModel.selectedBeach.collectAsStateWithLifecycle()
    val marineUiState by viewModel.marineUiState.collectAsStateWithLifecycle()
    val selectedIslands by viewModel.selectedIslands.collectAsStateWithLifecycle()
    val selectedZones by viewModel.selectedZones.collectAsStateWithLifecycle()

    // Base layout with custom theme colours
    val primaryCanaryYellow = Color(0xFFFFD600)
    val primaryCanaryBlue = Color(0xFF004993)
    val appBackgroundColor = if (isDarkTheme) (if (isAmoledTheme) Color.Black else Color(0xFF141318)) else Color.White
    val cardBackgroundColor = if (isDarkTheme) (if (isAmoledTheme) Color.Black else Color(0xFF1E1C24)) else Color(0xFFF4F7FA)
    val onSurfaceColor = if (isDarkTheme) Color(0xFFE6E1E5) else Color(0xFF141318)

    val tabs = listOf(
        "CLIMA" to Icons.Default.WbSunny,
        "PLAYA" to Icons.Default.BeachAccess,
        "ALERTAS" to Icons.Default.Notifications,
        "ESTACIONES" to Icons.Default.Place,
        "SATÉLITE" to Icons.Default.Public
    )
    val pagerState = rememberPagerState(
        initialPage = initialPage.coerceIn(0, tabs.size - 1),
        pageCount = { tabs.size }
    )
    val coroutineScope = rememberCoroutineScope()
    
    
    var initialAlertPopupChecked by rememberSaveable { mutableStateOf(false) }
    var showInitialAlertPopup by rememberSaveable { mutableStateOf(false) }
    var showApiStatsModal by rememberSaveable { mutableStateOf(false) }
    var stationSearchQuery by rememberSaveable { mutableStateOf("") }
    var expandedStationId by rememberSaveable { mutableStateOf<String?>(null) }
    val stationsListState = rememberLazyListState()
    val apiStatsSummary by viewModel.apiStatsSummary.collectAsStateWithLifecycle()
    val warningsState by viewModel.warningsUiState.collectAsStateWithLifecycle()
    val gobCanAlertsState by viewModel.gobCanAlertsState.collectAsStateWithLifecycle()
    val activeGobCanAlert by viewModel.activeGobCanAlert.collectAsStateWithLifecycle()
    var activeSatelliteSubTab by rememberSaveable { mutableStateOf(com.example.data.SatelliteSubTab.SATELLITE) }
    val windMapState by viewModel.windMapState.collectAsStateWithLifecycle()
    val tideMapState by viewModel.tideMapState.collectAsStateWithLifecycle()

    LaunchedEffect(pagerState.currentPage, activeSatelliteSubTab) {
        if (pagerState.currentPage == 4) {
            when (activeSatelliteSubTab) {
                com.example.data.SatelliteSubTab.WIND -> {
                    if (windMapState is com.example.data.WindMapUiState.Idle) {
                        viewModel.loadWindMap()
                    }
                }
                com.example.data.SatelliteSubTab.TIDES -> {
                    if (tideMapState is com.example.data.TideMapUiState.Idle) {
                        viewModel.loadTideMap()
                    }
                }
                com.example.data.SatelliteSubTab.SATELLITE -> Unit
            }
        }
    }

    val context = LocalContext.current
    val sharedPrefs = remember { context.getSharedPreferences("clima_canarias_prefs", Context.MODE_PRIVATE) }
    // Una vez que el usuario ha visto el onboarding, o si ya tiene islas seleccionadas/favoritos de una versión previa, no debe volver a mostrarse
    val isAlreadyConfigured = remember {
        sharedPrefs.getBoolean("has_seen_onboarding", false) || selectedIslands.isNotEmpty()
    }
    var hasSeenOnboarding by remember { mutableStateOf(isAlreadyConfigured) }
    
    // Si ya estaba configurado pero faltaba la clave en sharedPrefs (ej. tras actualizar versión), la persistimos inmediatamente
    LaunchedEffect(Unit) {
        if (isAlreadyConfigured && !sharedPrefs.getBoolean("has_seen_onboarding", false)) {
            sharedPrefs.edit().putBoolean("has_seen_onboarding", true).apply()
        }
    }
    var onboardingStep by rememberSaveable { mutableIntStateOf(1) }
    var onboardingSelectedIslands by rememberSaveable { mutableStateOf(selectedIslands.toSet()) }
    var onboardingSelectedZones by rememberSaveable { mutableStateOf(selectedZones.toSet()) }
    var onboardingExpandedIslands by rememberSaveable { mutableStateOf(setOf<String>()) }
    var onboardingAllergyGrass by rememberSaveable { mutableStateOf(false) }
    var onboardingAllergyOlive by rememberSaveable { mutableStateOf(false) }
    var onboardingAllergyMugwort by rememberSaveable { mutableStateOf(false) }
    var onboardingAllergyAlder by rememberSaveable { mutableStateOf(false) }
    var onboardingAllergyBirch by rememberSaveable { mutableStateOf(false) }
    var onboardingAllergyRagweed by rememberSaveable { mutableStateOf(false) }
    var onboardingSensitiveDust by rememberSaveable { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    val islasCanarias = remember {
        listOf(
            "Lanzarote y La Graciosa",
            "Fuerteventura",
            "Gran Canaria",
            "Tenerife",
            "La Gomera",
            "La Palma",
            "El Hierro"
        )
    }

    LaunchedEffect(initialPage) {
        if (initialPage in 0 until tabs.size && pagerState.currentPage != initialPage) {
            pagerState.scrollToPage(initialPage)
        }
    }

    LaunchedEffect(pagerState.currentPage) {
        val tabName = tabs.getOrNull(pagerState.currentPage)?.first ?: "Desconocida"
        com.example.service.ErrorControlService.recordBreadcrumb("NAV", "Navegación a pestaña: $tabName")
        val cityLabel = selectedCity?.name ?: "Sin ciudad"
        com.example.service.ErrorControlService.updateActiveContext("Pestaña: $tabName · Localidad: $cityLabel")
        when (pagerState.currentPage) {
            2 -> viewModel.loadWarnings()
            3 -> viewModel.loadAemetStations()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.loadWarnings()
    }

    LaunchedEffect(warningsState, selectedIslands) {
        if (!initialAlertPopupChecked && selectedIslands.isNotEmpty() && warningsState is com.example.viewmodel.WarningsUiState.Success) {
            val warnings = (warningsState as com.example.viewmodel.WarningsUiState.Success).warnings
            val hasAlerts = warnings.any { warning ->
                selectedIslands.any { island ->
                    warning.ambitoGeografico?.contains(island, ignoreCase = true) == true &&
                            com.example.util.CanaryIslandDetector.isWarningActive(warning)
                }
            }
            if (hasAlerts) {
                showInitialAlertPopup = true
            }
            initialAlertPopupChecked = true
        }
    }

    if (showInitialAlertPopup) {
        AlertDialog(
            onDismissRequest = { showInitialAlertPopup = false },
            containerColor = if (isDarkTheme) (if (isAmoledTheme) Color.Black else Color(0xFF1E1C24)) else Color.White,
            titleContentColor = if (isDarkTheme) Color.White else Color.Black,
            textContentColor = if (isDarkTheme) Color.LightGray else Color.DarkGray,
            title = { Text("Avisos Meteorológicos (AEMET)") },
            text = { Text("Existen avisos meteorológicos oficiales activos para las islas que has seleccionado.") },
            confirmButton = {
                Button(
                    onClick = {
                        showInitialAlertPopup = false
                        coroutineScope.launch { pagerState.animateScrollToPage(2) }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isDarkTheme) Color(0xFFFFD600) else Color(0xFF004993),
                        contentColor = if (isDarkTheme) Color.Black else Color.White
                    )
                ) {
                    Text("Aceptar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showInitialAlertPopup = false }) {
                    Text("Cerrar", color = if (isDarkTheme) Color.White else Color.Black)
                }
            }
        )
    }

    // Modal Onboarding Primer Inicio: Paso 1 (Bienvenida) y Paso 2 (Selección de Isla para Avisos AEMET)
    if (!hasSeenOnboarding) {
        if (onboardingStep == 1) {
            AlertDialog(
                onDismissRequest = { /* No descartable tocando fuera en el primer inicio */ },
                icon = {
                    Icon(
                        imageVector = Icons.Default.WbSunny,
                        contentDescription = null,
                        tint = primaryCanaryYellow,
                        modifier = Modifier.size(42.dp)
                    )
                },
                title = {
                    Text(
                        text = "¡Te damos la bienvenida a ClimaCanarias!",
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                        textAlign = TextAlign.Center
                    )
                },
                text = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Tu aplicación meteorológica diseñada exclusivamente para las Islas Canarias.",
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            color = onSurfaceColor
                        )
                        Text(
                            text = "• Pronóstico detallado por municipios y costas.\n• Estado de playas, oleaje, viento y mareas oficiales.\n• Alertas y avisos meteorológicos oficiales de AEMET en tiempo real.\n• Calidad del aire y seguimiento de calima.",
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            color = onSurfaceColor.copy(alpha = 0.8f)
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = { onboardingStep = 2 },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isDarkTheme) primaryCanaryYellow else Color(0xFF004993),
                            contentColor = if (isDarkTheme) Color.Black else Color.White
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Siguiente →", fontWeight = FontWeight.Bold)
                    }
                },
                containerColor = if (isDarkTheme) (if (isAmoledTheme) Color.Black else Color(0xFF1E1C24)) else Color.White,
                titleContentColor = onSurfaceColor,
                textContentColor = onSurfaceColor
            )
                } else if (onboardingStep == 2) {
            AlertDialog(
                onDismissRequest = { /* Debe completar o pulsar omitir */ },
                icon = {
                    Icon(
                        imageVector = Icons.Default.NotificationsActive,
                        contentDescription = null,
                        tint = if (isDarkTheme) primaryCanaryYellow else Color(0xFF004993),
                        modifier = Modifier.size(36.dp)
                    )
                },
                title = {
                    Text(
                        text = "Avisos meteorológicos (AEMET)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        textAlign = TextAlign.Center
                    )
                },
                text = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 400.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Selecciona de qué zonas o islas deseas recibir avisos oficiales en tiempo real. Puedes activar toda la isla o escoger zonas específicas:",
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            color = onSurfaceColor.copy(alpha = 0.85f)
                        )
                        Text(
                            text = "(Podrás modificar tu selección en cualquier momento desde Ajustes)",
                            fontSize = 11.sp,
                            fontStyle = FontStyle.Italic,
                            color = Color.Gray
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(islasCanarias) { island ->
                                val islandZones = com.example.util.AemetZoneDetector.ISLAND_TO_ZONES[island] ?: listOf(island)
                                val isMultiZone = islandZones.size > 1
                                val selectedInIsland = islandZones.filter { onboardingSelectedZones.contains(it) }
                                val allChecked = isMultiZone && selectedInIsland.size == islandZones.size
                                val someChecked = isMultiZone && selectedInIsland.isNotEmpty() && !allChecked
                                val singleChecked = !isMultiZone && onboardingSelectedZones.contains(islandZones.first())
                                val isExpanded = onboardingExpandedIslands.contains(island)

                                Card(
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isDarkTheme) Color(0xFF262330) else Color(0xFFF0F4F9)
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (allChecked || singleChecked || someChecked) (if (isDarkTheme) primaryCanaryYellow else Color(0xFF004993)).copy(alpha = 0.5f)
                                        else onSurfaceColor.copy(alpha = 0.12f)
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(6.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Checkbox(
                                                checked = allChecked || singleChecked,
                                                onCheckedChange = {
                                                    if (allChecked || singleChecked) {
                                                        onboardingSelectedZones = onboardingSelectedZones - islandZones.toSet()
                                                        onboardingSelectedIslands = onboardingSelectedIslands - island
                                                    } else {
                                                        onboardingSelectedZones = onboardingSelectedZones + islandZones.toSet()
                                                        onboardingSelectedIslands = onboardingSelectedIslands + island
                                                    }
                                                },
                                                colors = CheckboxDefaults.colors(
                                                    checkedColor = if (isDarkTheme) primaryCanaryYellow else Color(0xFF004993)
                                                )
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clickable {
                                                        if (isMultiZone) {
                                                            onboardingExpandedIslands = if (isExpanded) onboardingExpandedIslands - island else onboardingExpandedIslands + island
                                                        } else {
                                                            if (singleChecked) {
                                                                onboardingSelectedZones = onboardingSelectedZones - islandZones.toSet()
                                                                onboardingSelectedIslands = onboardingSelectedIslands - island
                                                            } else {
                                                                onboardingSelectedZones = onboardingSelectedZones + islandZones.toSet()
                                                                onboardingSelectedIslands = onboardingSelectedIslands + island
                                                            }
                                                        }
                                                    }
                                            ) {
                                                Text(
                                                    text = island,
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = onSurfaceColor
                                                )
                                                val statusText = when {
                                                    !isMultiZone && singleChecked -> "Alertas activas para esta isla"
                                                    !isMultiZone -> "Sin alertas"
                                                    allChecked -> "Toda la isla (${islandZones.size} zonas)"
                                                    someChecked -> "${selectedInIsland.size} de ${islandZones.size} zonas"
                                                    else -> "Toca para ver zonas"
                                                }
                                                Text(
                                                    text = statusText,
                                                    fontSize = 11.sp,
                                                    color = if (someChecked || allChecked || singleChecked) (if (isDarkTheme) primaryCanaryYellow else Color(0xFF004993)) else Color.Gray
                                                )
                                            }

                                            if (isMultiZone) {
                                                IconButton(
                                                    onClick = {
                                                        onboardingExpandedIslands = if (isExpanded) onboardingExpandedIslands - island else onboardingExpandedIslands + island
                                                    },
                                                    modifier = Modifier.size(32.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                                        contentDescription = if (isExpanded) "Ocultar zonas de $island" else "Ver zonas de $island",
                                                        tint = onSurfaceColor.copy(alpha = 0.7f)
                                                    )
                                                }
                                            }
                                        }

                                        if (isMultiZone) {
                                            AnimatedVisibility(
                                                visible = isExpanded,
                                                enter = expandVertically() + fadeIn(),
                                                exit = shrinkVertically() + fadeOut()
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(start = 24.dp, top = 4.dp, bottom = 4.dp),
                                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    islandZones.forEach { zoneName ->
                                                        val isZoneChecked = onboardingSelectedZones.contains(zoneName)
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .clip(RoundedCornerShape(6.dp))
                                                                .clickable {
                                                                    val newZones = if (isZoneChecked) {
                                                                        onboardingSelectedZones - zoneName
                                                                    } else {
                                                                        onboardingSelectedZones + zoneName
                                                                    }
                                                                    onboardingSelectedZones = newZones
                                                                    val hasAnyInIsland = islandZones.any { newZones.contains(it) }
                                                                    onboardingSelectedIslands = if (hasAnyInIsland) {
                                                                        onboardingSelectedIslands + island
                                                                    } else {
                                                                        onboardingSelectedIslands - island
                                                                    }
                                                                }
                                                                .padding(vertical = 2.dp)
                                                        ) {
                                                            Checkbox(
                                                                checked = isZoneChecked,
                                                                onCheckedChange = { checked ->
                                                                    val newZones = if (checked) {
                                                                        onboardingSelectedZones + zoneName
                                                                    } else {
                                                                        onboardingSelectedZones - zoneName
                                                                    }
                                                                    onboardingSelectedZones = newZones
                                                                    val hasAnyInIsland = islandZones.any { newZones.contains(it) }
                                                                    onboardingSelectedIslands = if (hasAnyInIsland) {
                                                                        onboardingSelectedIslands + island
                                                                    } else {
                                                                        onboardingSelectedIslands - island
                                                                    }
                                                                },
                                                                colors = CheckboxDefaults.colors(
                                                                    checkedColor = if (isDarkTheme) primaryCanaryYellow else Color(0xFF004993)
                                                                ),
                                                                modifier = Modifier.size(28.dp)
                                                            )
                                                            Spacer(modifier = Modifier.width(4.dp))
                                                            Text(
                                                                text = zoneName,
                                                                fontSize = 12.sp,
                                                                fontWeight = if (isZoneChecked) FontWeight.Medium else FontWeight.Normal,
                                                                color = onSurfaceColor
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.setSelectedZonesAndIslands(onboardingSelectedZones, onboardingSelectedIslands)
                            if (onboardingSelectedZones.isNotEmpty() || onboardingSelectedIslands.isNotEmpty()) {
                                viewModel.loadWarnings()
                                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                                    notificationPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                                }
                            }
                            onboardingStep = 3
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isDarkTheme) primaryCanaryYellow else Color(0xFF004993),
                            contentColor = if (isDarkTheme) Color.Black else Color.White
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = "Siguiente (Alergias) →",
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            onboardingSelectedIslands = emptySet()
                            onboardingSelectedZones = emptySet()
                            viewModel.setSelectedZonesAndIslands(emptySet(), emptySet())
                            onboardingStep = 3
                        }
                    ) {
                        Text("Omitir")
                    }
                },
                containerColor = if (isDarkTheme) (if (isAmoledTheme) Color.Black else Color(0xFF1E1C24)) else Color.White,
                titleContentColor = onSurfaceColor,
                textContentColor = onSurfaceColor
            )
        } else if (onboardingStep == 3) {
            AlertDialog(
                onDismissRequest = { /* Completar o finalizar */ },
                icon = {
                    Icon(
                        imageVector = Icons.Default.Air,
                        contentDescription = null,
                        tint = if (isDarkTheme) primaryCanaryYellow else Color(0xFF004993),
                        modifier = Modifier.size(36.dp)
                    )
                },
                title = {
                    Text(
                        text = "Alergias y Calidad del Aire",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        textAlign = TextAlign.Center
                    )
                },
                text = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Selecciona si tienes sensibilidad a algún tipo de polen o al polvo/calima para recibir alertas prioritarias personalizadas:",
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            color = onSurfaceColor.copy(alpha = 0.85f)
                        )
                        Text(
                            text = "(Puedes activar, desactivar o cambiar esto cuando quieras en Ajustes)",
                            fontSize = 11.sp,
                            fontStyle = FontStyle.Italic,
                            color = Color.Gray
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            item {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onboardingSensitiveDust = !onboardingSensitiveDust }
                                        .padding(vertical = 4.dp, horizontal = 4.dp)
                                ) {
                                    Checkbox(
                                        checked = onboardingSensitiveDust,
                                        onCheckedChange = { onboardingSensitiveDust = it },
                                        colors = CheckboxDefaults.colors(
                                            checkedColor = if (isDarkTheme) primaryCanaryYellow else Color(0xFF004993)
                                        )
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Column {
                                        Text(
                                            text = "Polvo en suspensión / Calima",
                                            fontSize = 14.sp,
                                            fontWeight = if (onboardingSensitiveDust) FontWeight.SemiBold else FontWeight.Normal,
                                            color = onSurfaceColor
                                        )
                                        Text(
                                            text = "Sensibilidad respiratoria a partículas saharianas",
                                            fontSize = 11.sp,
                                            color = Color.Gray
                                        )
                                    }
                                }
                            }
                            item {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onboardingAllergyGrass = !onboardingAllergyGrass }
                                        .padding(vertical = 4.dp, horizontal = 4.dp)
                                ) {
                                    Checkbox(
                                        checked = onboardingAllergyGrass,
                                        onCheckedChange = { onboardingAllergyGrass = it },
                                        colors = CheckboxDefaults.colors(
                                            checkedColor = if (isDarkTheme) primaryCanaryYellow else Color(0xFF004993)
                                        )
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Gramíneas (Césped y pastos)",
                                        fontSize = 14.sp,
                                        fontWeight = if (onboardingAllergyGrass) FontWeight.SemiBold else FontWeight.Normal,
                                        color = onSurfaceColor
                                    )
                                }
                            }
                            item {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onboardingAllergyOlive = !onboardingAllergyOlive }
                                        .padding(vertical = 4.dp, horizontal = 4.dp)
                                ) {
                                    Checkbox(
                                        checked = onboardingAllergyOlive,
                                        onCheckedChange = { onboardingAllergyOlive = it },
                                        colors = CheckboxDefaults.colors(
                                            checkedColor = if (isDarkTheme) primaryCanaryYellow else Color(0xFF004993)
                                        )
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Olivo (Oleáceas)",
                                        fontSize = 14.sp,
                                        fontWeight = if (onboardingAllergyOlive) FontWeight.SemiBold else FontWeight.Normal,
                                        color = onSurfaceColor
                                    )
                                }
                            }
                            item {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onboardingAllergyMugwort = !onboardingAllergyMugwort }
                                        .padding(vertical = 4.dp, horizontal = 4.dp)
                                ) {
                                    Checkbox(
                                        checked = onboardingAllergyMugwort,
                                        onCheckedChange = { onboardingAllergyMugwort = it },
                                        colors = CheckboxDefaults.colors(
                                            checkedColor = if (isDarkTheme) primaryCanaryYellow else Color(0xFF004993)
                                        )
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Artemisa / Artemisia",
                                        fontSize = 14.sp,
                                        fontWeight = if (onboardingAllergyMugwort) FontWeight.SemiBold else FontWeight.Normal,
                                        color = onSurfaceColor
                                    )
                                }
                            }
                            item {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onboardingAllergyAlder = !onboardingAllergyAlder }
                                        .padding(vertical = 4.dp, horizontal = 4.dp)
                                ) {
                                    Checkbox(
                                        checked = onboardingAllergyAlder,
                                        onCheckedChange = { onboardingAllergyAlder = it },
                                        colors = CheckboxDefaults.colors(
                                            checkedColor = if (isDarkTheme) primaryCanaryYellow else Color(0xFF004993)
                                        )
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Aliso",
                                        fontSize = 14.sp,
                                        fontWeight = if (onboardingAllergyAlder) FontWeight.SemiBold else FontWeight.Normal,
                                        color = onSurfaceColor
                                    )
                                }
                            }
                            item {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onboardingAllergyBirch = !onboardingAllergyBirch }
                                        .padding(vertical = 4.dp, horizontal = 4.dp)
                                ) {
                                    Checkbox(
                                        checked = onboardingAllergyBirch,
                                        onCheckedChange = { onboardingAllergyBirch = it },
                                        colors = CheckboxDefaults.colors(
                                            checkedColor = if (isDarkTheme) primaryCanaryYellow else Color(0xFF004993)
                                        )
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Abedul",
                                        fontSize = 14.sp,
                                        fontWeight = if (onboardingAllergyBirch) FontWeight.SemiBold else FontWeight.Normal,
                                        color = onSurfaceColor
                                    )
                                }
                            }
                            item {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onboardingAllergyRagweed = !onboardingAllergyRagweed }
                                        .padding(vertical = 4.dp, horizontal = 4.dp)
                                ) {
                                    Checkbox(
                                        checked = onboardingAllergyRagweed,
                                        onCheckedChange = { onboardingAllergyRagweed = it },
                                        colors = CheckboxDefaults.colors(
                                            checkedColor = if (isDarkTheme) primaryCanaryYellow else Color(0xFF004993)
                                        )
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Ambrosía",
                                        fontSize = 14.sp,
                                        fontWeight = if (onboardingAllergyRagweed) FontWeight.SemiBold else FontWeight.Normal,
                                        color = onSurfaceColor
                                    )
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.settingsManager.saveSettings(
                                com.example.repository.AllergySettings(
                                    allergyGrass = onboardingAllergyGrass,
                                    allergyOlive = onboardingAllergyOlive,
                                    allergyMugwort = onboardingAllergyMugwort,
                                    allergyAlder = onboardingAllergyAlder,
                                    allergyBirch = onboardingAllergyBirch,
                                    allergyRagweed = onboardingAllergyRagweed,
                                    sensitiveToDust = onboardingSensitiveDust
                                )
                            )
                            sharedPrefs.edit().putBoolean("has_seen_onboarding", true).apply()
                            hasSeenOnboarding = true
                            // Iniciar y programar todas las comprobaciones en segundo plano tras el primer inicio
                            viewModel.scheduleBackgroundAlertsCheck()
                            val hasAnyAllergen = onboardingAllergyGrass || onboardingAllergyOlive ||
                                onboardingAllergyMugwort || onboardingAllergyAlder ||
                                onboardingAllergyBirch || onboardingAllergyRagweed ||
                                onboardingSensitiveDust
                            if (hasAnyAllergen) {
                                com.example.service.AllergyNotificationWorker.schedule(context)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isDarkTheme) primaryCanaryYellow else Color(0xFF004993),
                            contentColor = if (isDarkTheme) Color.Black else Color.White
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = "Guardar y Comenzar",
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            sharedPrefs.edit().putBoolean("has_seen_onboarding", true).apply()
                            hasSeenOnboarding = true
                        }
                    ) {
                        Text("Omitir / Ninguna")
                    }
                },
                containerColor = if (isDarkTheme) (if (isAmoledTheme) Color.Black else Color(0xFF1E1C24)) else Color.White,
                titleContentColor = onSurfaceColor,
                textContentColor = onSurfaceColor
            )
        }
    }
    
    var showSettingsScreen by rememberSaveable { mutableStateOf(false) }

    var showFavoritesModal by remember { mutableStateOf(false) }
    var selectedDailyForecastItem by remember { mutableStateOf<com.example.data.DailyForecastItem?>(null) }
    val allergySettings by viewModel.settingsManager.settings.collectAsStateWithLifecycle()
    
    val allergenAlerts by remember(uiState, allergySettings) {
        derivedStateOf {
            val airQuality = (uiState as? WeatherUiState.Success)?.data?.airQuality
            AllergenEvaluator.evaluateAlerts(airQuality, allergySettings)
        }
    }
    
    val scrollState = rememberScrollState()

    

    // Pulse animation for alerting alerts
    

    val locationPermissionState = rememberMultiplePermissionsState(
        permissions = listOf(
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.ACCESS_FINE_LOCATION
        )
    )

    var wantsLocation by remember { mutableStateOf(false) }

    LaunchedEffect(locationPermissionState.allPermissionsGranted) {
        if (locationPermissionState.allPermissionsGranted && wantsLocation) {
            viewModel.fetchCurrentLocation(context)
            wantsLocation = false
        }
    }

    BackHandler(enabled = pagerState.currentPage != 0) {
        coroutineScope.launch {
            pagerState.animateScrollToPage(0)
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "AEMETPulsing")
    val alertPulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.6f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "AlertPulseAlpha"
    )

    if (showSettingsScreen) {
        SettingsScreen(
            viewModel = viewModel,
            onNavigateBack = { showSettingsScreen = false },
            modifier = modifier
        )
    } else {
        Scaffold(
            modifier = modifier.fillMaxSize(),
        bottomBar = {
            val currentDensity = LocalDensity.current
            val navDensity = remember(currentDensity) {
                Density(
                    density = currentDensity.density,
                    fontScale = currentDensity.fontScale.coerceIn(0.85f, 1.15f)
                )
            }
            CompositionLocalProvider(LocalDensity provides navDensity) {
                NavigationBar(
                    containerColor = if (isDarkTheme) (if (isAmoledTheme) Color.Black else Color(0xFF141318)) else Color.White,
                    contentColor = if (isDarkTheme) primaryCanaryYellow else Color(0xFF004993)
                ) {
                    val totalAemetWarningsCount = remember(warningsState) {
                        when (val state = warningsState) {
                            is com.example.viewmodel.WarningsUiState.Success -> {
                                state.warnings.count { warning ->
                                    com.example.util.CanaryIslandDetector.isWarningRelevant(warning) &&
                                        (com.example.util.CanaryIslandDetector.isWarningActive(warning) || com.example.util.CanaryIslandDetector.isWarningUpcoming(warning))
                                }
                            }
                            else -> 0
                        }
                    }
                    val totalAlertsBadgeCount = if (totalAemetWarningsCount > 0) totalAemetWarningsCount else allergenAlerts.size

                    tabs.forEachIndexed { index, (title, icon) ->
                        val showAlertBadge = index == 2 && totalAlertsBadgeCount > 0
                        NavigationBarItem(
                            icon = {
                                if (showAlertBadge) {
                                    BadgedBox(
                                        badge = {
                                            Badge(
                                                containerColor = Color(0xFFE65100),
                                                contentColor = Color.White
                                            ) {
                                                Text(
                                                    text = "$totalAlertsBadgeCount",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    ) {
                                        Icon(icon, contentDescription = title)
                                    }
                                } else {
                                    Icon(icon, contentDescription = title)
                                }
                            },
                            label = { Text(title, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            selected = pagerState.currentPage == index,
                            onClick = {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(index)
                                }
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = primaryCanaryYellow,
                                selectedTextColor = if (isDarkTheme) primaryCanaryYellow else Color(0xFF004993),
                                indicatorColor = Color(0xFF004993),
                                unselectedIconColor = if (isDarkTheme) Color.LightGray else Color.DarkGray,
                                unselectedTextColor = if (isDarkTheme) Color.LightGray else Color.DarkGray
                            )
                        )
                    }
                }
            }
        },
        topBar = {
            val currentDensity = LocalDensity.current
            val topDensity = remember(currentDensity) {
                Density(
                    density = currentDensity.density,
                    fontScale = currentDensity.fontScale.coerceIn(0.85f, 1.20f)
                )
            }
            CompositionLocalProvider(LocalDensity provides topDensity) {
                // Elegant header "ClimaCanarias 🇮🇨 con 💛 por AItor Santana"
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = "ClimaCanarias 🇮🇨",
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "con 💛 por AItor Santana",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDarkTheme) primaryCanaryYellow else Color(0xFFFFD600),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .testTag("hidden_api_stats_trigger")
                                    .clip(RoundedCornerShape(4.dp))
                                    .clickable {
                                        showApiStatsModal = true
                                    }
                            )
                        }
                    },
                actions = {
                    // 1. Selector de modo Claro/Oscuro
                    IconButton(
                        onClick = { viewModel.toggleTheme() },
                        modifier = Modifier.testTag("theme_switcher")
                    ) {
                        ClimaIcon(
                            name = if (isDarkTheme) "light_mode" else "dark_mode",
                            tint = if (isDarkTheme) primaryCanaryYellow else Color(0xFFFFD600)
                        )
                    }

                    // 2. Favoritos (Icono Estrella)
                    IconButton(
                        onClick = { showFavoritesModal = true },
                        modifier = Modifier.testTag("favorites_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "Favoritos",
                            tint = Color.White
                        )
                    }

                    // 3. Ajustes
                    IconButton(
                        onClick = { showSettingsScreen = true },
                        modifier = Modifier.testTag("settings_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Ajustes",
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = if (isDarkTheme) (if (isAmoledTheme) Color.Black else Color(0xFF141318)) else Color(0xFF004993),
                    titleContentColor = Color.White
                )
            )
            }
        },
        containerColor = appBackgroundColor
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = pagerState.currentPage != 4 || activeSatelliteSubTab == com.example.data.SatelliteSubTab.SATELLITE,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) { page ->
                Box(
                    modifier = Modifier.fillMaxSize().padding(16.dp)
                ) {
                    when (page) {
                        0 -> {
                            PullToRefreshBox(
                                isRefreshing = isRefreshing,
                                onRefresh = { viewModel.refreshData() },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("swipe_refresh_dashboard")
                            ) {
                                Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                    
                        FavoriteCitiesManager(
                            favorites = favorites,
                            selectedCity = selectedCity,
                            actualLocation = actualLocation,
                            onCitySelected = { viewModel.selectCity(it) },
                            onSearchRegion = { query, callback -> viewModel.searchAndAddLocation(query, callback) },
                            onDeleteFavorite = { viewModel.removeFavorite(it) },
                            onRemoveActualLocation = { viewModel.removeActualLocation() },
                            onDetectLocation = {
                                if (locationPermissionState.allPermissionsGranted) {
                                    viewModel.fetchCurrentLocation(context)
                                } else {
                                    wantsLocation = true
                                    locationPermissionState.launchMultiplePermissionRequest()
                                }
                            },
                            onAddExactLocation = { name, lat, lon ->
                                viewModel.addCustomFavorite(name, lat, lon)
                            }
                        )


            // 3. Highlighted regional extreme AEMET Alert card
            AnimatedVisibility(
                visible = aemetAlert != null,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                aemetAlert?.let { alertText ->
                    val isHeatRedWarning = alertText.contains("ROJA")
                    val alertColor = if (isHeatRedWarning) Color(0xFFD32F2F) else Color(0xFFE65100)

                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = alertColor.copy(alpha = 0.12f)
                        ),
                        border = androidx.compose.foundation.BorderStroke(
                            width = 1.5.dp,
                            color = alertColor.copy(alpha = alertPulseAlpha)
                        ),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = "Avisos meteorológicos (Fuente: AEMET)",
                                tint = alertColor,
                                modifier = Modifier.size(28.dp)
                            )
                            Column {
                                Text(
                                    text = if (isHeatRedWarning) "AVISO EXTREMO (AEMET)" else "AVISO REGIONAL (AEMET)",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Black,
                                    color = alertColor
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = alertText,
                                    fontSize = 12.sp,
                                    color = onSurfaceColor,
                                    lineHeight = 16.sp
                                )
                            }
                        }
                    }
                }
            }

            // 4. Central Current Weather Bento Block with Animations background
            if (favorites.isEmpty() || selectedCity == null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = cardBackgroundColor,
                        contentColor = onSurfaceColor
                    ),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.25f))
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ClimaIcon(
                            name = "cloudy",
                            tint = if (isDarkTheme) primaryCanaryYellow else Color(0xFF004993),
                            modifier = Modifier.size(64.dp)
                        )
                        Text(
                            text = "No hay ubicaciones",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = onSurfaceColor,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = if (userProfile != null) "Busca y añade una ubicación utilizando el buscador de arriba o haz clic abajo para sincronizar y restaurar tus ciudades guardadas en Google." else "Busca y añade una ubicación utilizando el buscador de arriba o haz clic abajo para restaurar las ciudades por defecto.",
                            fontSize = 12.sp,
                            color = if (isDarkTheme) Color.LightGray else Color.Gray,
                            textAlign = TextAlign.Center,
                            lineHeight = 18.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Button(
                            onClick = { 
                                if (userProfile != null) {
                                    viewModel.triggerSync()
                                } else {
                                    viewModel.restorePredefinedCities()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isDarkTheme) primaryCanaryYellow else Color(0xFF004993),
                                contentColor = if (isDarkTheme) Color.Black else Color.White
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (userProfile != null) "Restaurar desde Google" else "Restaurar Ciudades Iniciales", 
                                fontSize = 12.sp, 
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            } else {
                when (val state = uiState) {
                    is WeatherUiState.Loading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = primaryCanaryYellow)
                        }
                    }

                    is WeatherUiState.Success -> {
                        CurrentWeatherBentoBlock(
                            data = state.data,
                            isCelsius = isCelsius,
                            isDarkTheme = isDarkTheme,
                            isAmoledTheme = isAmoledTheme,
                            cardBackgroundColor = cardBackgroundColor,
                            onSurfaceColor = onSurfaceColor
                        )

                        // Dynamic prioritized aerobiological allergy warning banner (debajo del widget principal de clima)
                        AllergyWarningBanner(
                            alerts = allergenAlerts,
                            isDarkTheme = isDarkTheme,
                            isAmoledTheme = isAmoledTheme,
                            onOpenAlertsTab = {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(2)
                                }
                            }
                        )

                        // Banner de Emergencia Activa del Gobierno de Canarias (1-1-2 / PEFMA)
                        val homeGobCanAlert = remember(activeGobCanAlert, selectedCity, gobCanAlertsState) {
                            val state = gobCanAlertsState
                            val city = selectedCity
                            if (state is GobCanAlertsUiState.Success && city != null) {
                                state.declarations.firstOrNull { declaration ->
                                    declaration.isActive &&
                                    !declaration.isSupersededOrFinalized &&
                                    (declaration.level == GobCanEmergencyLevel.ALERTA_MAXIMA ||
                                     declaration.level == GobCanEmergencyLevel.ALERTA ||
                                     declaration.level == GobCanEmergencyLevel.EMERGENCIA ||
                                     declaration.level == GobCanEmergencyLevel.PREALERTA) &&
                                    com.example.util.AemetZoneDetector.doesGobCanAlertAffectLocation(
                                        declaration = declaration,
                                        cityName = city.name,
                                        lat = city.latitude,
                                        lon = city.longitude
                                    )
                                }
                            } else if (selectedCity == null) {
                                activeGobCanAlert
                            } else {
                                null
                            }
                        }
                        if (homeGobCanAlert != null) {
                            GobCanActiveEmergencyBanner(
                                declaration = homeGobCanAlert,
                                isDarkTheme = isDarkTheme,
                                onViewDetailsClick = {
                                    coroutineScope.launch {
                                        pagerState.animateScrollToPage(2)
                                    }
                                }
                            )
                        }

                        // AEMET ALERTS for Current City (Solo avisos activos de la zona meteorológica delimitada de la localidad seleccionada)
                        val currentCity = selectedCity
                        if (currentCity != null && warningsState is WarningsUiState.Success) {
                            val aemetZone = com.example.util.AemetZoneDetector.getAemetZoneForCity(
                                cityName = currentCity.name,
                                lat = currentCity.latitude,
                                lon = currentCity.longitude
                            )
                            val cityAlerts = (warningsState as WarningsUiState.Success).warnings.filter { warning ->
                                com.example.util.AemetZoneDetector.doesWarningMatchZone(warning.ambitoGeografico, aemetZone) &&
                                        com.example.util.CanaryIslandDetector.isWarningActive(warning)
                            }
                            if (cityAlerts.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    cityAlerts.forEach { warning ->
                                        val temporalInfo = com.example.util.CanaryIslandDetector.getWarningTemporalInfo(warning)
                                        val warningColor = when (warning.nivel?.lowercase()) {
                                            "rojo" -> Color(0xFFD32F2F)
                                            "naranja" -> Color(0xFFF57C00)
                                            "amarillo" -> Color(0xFFFBC02D)
                                            else -> if (isDarkTheme) Color.White else Color.Black
                                        }
                                        val badgeBg = when (temporalInfo.status) {
                                            com.example.util.WarningTemporalStatus.ACTIVE -> Color(0xFF2E7D32)
                                            com.example.util.WarningTemporalStatus.TONIGHT -> Color(0xFF512DA8)
                                            com.example.util.WarningTemporalStatus.TOMORROW -> Color(0xFF0277BD)
                                            com.example.util.WarningTemporalStatus.UPCOMING -> Color(0xFFE65100)
                                        }

                                        Card(
                                            colors = CardDefaults.cardColors(containerColor = cardBackgroundColor),
                                            border = BorderStroke(1.5.dp, warningColor.copy(alpha = 0.6f)),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.padding(12.dp)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Icon(Icons.Default.Warning, contentDescription = null, tint = warningColor, modifier = Modifier.size(20.dp))
                                                        Spacer(modifier = Modifier.width(8.dp))
                                                        Text(
                                                            text = "${warning.fenomeno ?: "Aviso"} (${warning.nivel?.uppercase() ?: "AVISO"})",
                                                            fontWeight = FontWeight.Bold,
                                                            color = warningColor
                                                        )
                                                    }
                                                    Surface(
                                                        color = badgeBg.copy(alpha = 0.15f),
                                                        border = BorderStroke(1.dp, badgeBg.copy(alpha = 0.6f)),
                                                        shape = RoundedCornerShape(12.dp)
                                                    ) {
                                                        Text(
                                                            text = temporalInfo.badgeText,
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = badgeBg,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }

                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = "Zona oficial: $aemetZone",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (isDarkTheme) primaryCanaryYellow else Color(0xFF004993)
                                                )

                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = "Validez: ${temporalInfo.timeRangeText}",
                                                    fontSize = 11.sp,
                                                    color = onSurfaceColor.copy(alpha = 0.75f)
                                                )
                                                if (!warning.descripcion.isNullOrEmpty()) {
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text(
                                                        text = warning.descripcion,
                                                        fontSize = 12.sp,
                                                        color = onSurfaceColor.copy(alpha = 0.85f)
                                                    )
                                                }

                                                // Recomendación Oficial AEMET según Plan Meteoalerta v9
                                                val recommendationHeadline = com.example.util.AemetZoneDetector.getOfficialRecommendationHeadline(warning.nivel)
                                                val recommendationText = com.example.util.AemetZoneDetector.getOfficialRecommendation(warning.nivel)
                                                Surface(
                                                    color = warningColor.copy(alpha = 0.10f),
                                                    shape = RoundedCornerShape(8.dp),
                                                    border = BorderStroke(1.dp, warningColor.copy(alpha = 0.35f)),
                                                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(8.dp),
                                                        verticalAlignment = Alignment.Top,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Info,
                                                            contentDescription = null,
                                                            tint = warningColor,
                                                            modifier = Modifier.size(16.dp).padding(top = 1.dp)
                                                        )
                                                        Column {
                                                            Text(
                                                                text = recommendationHeadline,
                                                                fontSize = 11.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = warningColor
                                                            )
                                                            Text(
                                                                text = recommendationText,
                                                                fontSize = 11.sp,
                                                                color = onSurfaceColor.copy(alpha = 0.9f),
                                                                lineHeight = 15.sp
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // 1. Pronóstico por Horas y Gráfica de Tendencia (Próximas 12 horas)
                        TrendChart(
                            hourlyItems = state.data.hourlyForecast,
                            isCelsius = isCelsius,
                            isDarkTheme = isDarkTheme,
                            isAmoledTheme = isAmoledTheme
                        )

                        // 2. Ciclo Solar (Amanecer / Cénit / Atardecer)
                        SunCycleCard(
                            sunrise = state.data.sunrise,
                            sunset = state.data.sunset,
                            isDarkTheme = isDarkTheme,
                            isAmoledTheme = isAmoledTheme
                        )

                        // 3. Índice de Radiación UV y Recomendaciones
                        UvIndexCard(
                            uvIndex = state.data.uvIndex,
                            isDarkTheme = isDarkTheme,
                            isAmoledTheme = isAmoledTheme
                        )

                        // 4. Calidad del Aire (ICA Resumido)
                        CompactAirQualitySummary(
                            airQuality = state.data.airQuality,
                            allergySettings = allergySettings,
                            isDarkTheme = isDarkTheme,
                            isAmoledTheme = isAmoledTheme
                        )

                        // 5. Pronóstico Extendido de 7 Días (Cierre)
                        DailyForecastBlock(
                            dailyForecast = state.data.dailyForecast,
                            isCelsius = isCelsius,
                            isDarkTheme = isDarkTheme,
                            isAmoledTheme = isAmoledTheme,
                            onDayClick = { dayItem ->
                                selectedDailyForecastItem = dayItem
                            }
                        )

                        // Modal BottomSheet de previsión detallada (estilo Google Weather)
                        selectedDailyForecastItem?.let { dayItem ->
                            DailyForecastDetailBottomSheet(
                                item = dayItem,
                                isCelsius = isCelsius,
                                isDarkTheme = isDarkTheme,
                                isAmoledTheme = isAmoledTheme,
                                onDismissRequest = { selectedDailyForecastItem = null }
                            )
                        }
                    }

                    is WeatherUiState.Error -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ClimaIcon(
                                name = "disconnected",
                                tint = Color.Gray,
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                text = state.errorMessage,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.Red,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = { selectedCity?.let { viewModel.fetchWeatherForCity(it) } },
                                colors = ButtonDefaults.buttonColors(containerColor = primaryCanaryYellow)
                            ) {
                                Text("Reintentar Conexión", color = Color.Black)
                            }
                        }
                    }
                }
            }
        }
    }
}
                        1 -> {
                            PullToRefreshBox(
                                isRefreshing = isRefreshing,
                                onRefresh = { viewModel.refreshData() },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("swipe_refresh_beach")
                            ) {
                                Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                BeachSelectionDropdown(
                                    beaches = beaches,
                                    selectedBeach = selectedBeach,
                                    onBeachSelected = { viewModel.selectBeachId(it) },
                                    onClearSelection = { viewModel.clearSelectedBeach() }
                                )
                            }
                            selectedBeach?.let { beach ->
                                val isFavoriteMode = favoriteBeaches.any { it.id == beach.id }
                                IconButton(
                                    onClick = {
                                        if (isFavoriteMode) {
                                            favoriteBeaches.find { it.id == beach.id }?.let { viewModel.removeFavoriteBeach(it) }
                                        } else {
                                            viewModel.addFavoriteBeach(beach.id, beach.nombre)
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (isFavoriteMode) Icons.Default.Star else Icons.Default.StarBorder,
                                        contentDescription = "Favorito",
                                        tint = if (isFavoriteMode) Color(0xFFFFD600) else Color.Gray,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                            }
                        }
                        MarineWeatherScreenMode(
                            marineUiState = marineUiState,
                            selectedBeach = selectedBeach,
                            isDarkTheme = isDarkTheme,
                            primaryCanaryYellow = primaryCanaryYellow,
                            cardBackgroundColor = cardBackgroundColor,
                            onSurfaceColor = onSurfaceColor
                        )
                            }
                        }
                    }
                        2 -> {
                            Box(modifier = Modifier.fillMaxSize()) {
                                
                            
                            val islasCanarias = listOf("Lanzarote y La Graciosa", "Fuerteventura", "Gran Canaria", "Tenerife", "La Gomera", "La Palma", "El Hierro")
                            var temporalFilter by rememberSaveable { mutableIntStateOf(0) }
                            var expandedIslands by rememberSaveable { mutableStateOf(setOf<String>()) }
                            var alertsViewMode by rememberSaveable { mutableIntStateOf(0) }

                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Banner de Emergencia Activa del Gobierno de Canarias (1-1-2 / PEFMA)
                                val currentGobCanAlert = activeGobCanAlert
                                if (currentGobCanAlert != null && alertsViewMode != 2) {
                                    GobCanActiveEmergencyBanner(
                                        declaration = currentGobCanAlert,
                                        isDarkTheme = isDarkTheme,
                                        onViewDetailsClick = { alertsViewMode = 2 }
                                    )
                                }

                                // Selector de vista: [📋 Lista AEMET] [🗺️ Mapa AEMET] [🏛️ 1-1-2 Canarias]
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    val listSelected = alertsViewMode == 0
                                    val mapSelected = alertsViewMode == 1
                                    val gobCanSelected = alertsViewMode == 2

                                    Surface(
                                        onClick = { alertsViewMode = 0 },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (listSelected) (if (isDarkTheme) Color(0xFF0284C7) else Color(0xFF004993)) else cardBackgroundColor,
                                        border = BorderStroke(1.dp, if (listSelected) Color(0xFF38BDF8) else onSurfaceColor.copy(alpha = 0.15f)),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(vertical = 10.dp),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "📋 Lista AEMET",
                                                fontWeight = if (listSelected) FontWeight.Bold else FontWeight.Medium,
                                                fontSize = 12.sp,
                                                color = if (listSelected) Color.White else onSurfaceColor
                                            )
                                        }
                                    }

                                    Surface(
                                        onClick = { alertsViewMode = 1 },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (mapSelected) (if (isDarkTheme) Color(0xFF0284C7) else Color(0xFF004993)) else cardBackgroundColor,
                                        border = BorderStroke(1.dp, if (mapSelected) Color(0xFF38BDF8) else onSurfaceColor.copy(alpha = 0.15f)),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(vertical = 10.dp),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "🗺️ Mapa AEMET",
                                                fontWeight = if (mapSelected) FontWeight.Bold else FontWeight.Medium,
                                                fontSize = 12.sp,
                                                color = if (mapSelected) Color.White else onSurfaceColor
                                            )
                                        }
                                    }

                                    Surface(
                                        onClick = { alertsViewMode = 2 },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (gobCanSelected) (if (isDarkTheme) Color(0xFF0284C7) else Color(0xFF004993)) else cardBackgroundColor,
                                        border = BorderStroke(1.dp, if (gobCanSelected) Color(0xFF38BDF8) else onSurfaceColor.copy(alpha = 0.15f)),
                                        modifier = Modifier.weight(1.15f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(vertical = 10.dp),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "🏛️ 1-1-2 Canarias",
                                                fontWeight = if (gobCanSelected) FontWeight.Bold else FontWeight.Medium,
                                                fontSize = 12.sp,
                                                color = if (gobCanSelected) Color.White else onSurfaceColor
                                            )
                                            if (currentGobCanAlert != null) {
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Box(
                                                    modifier = Modifier
                                                        .size(7.dp)
                                                        .clip(CircleShape)
                                                        .background(Color(currentGobCanAlert.level.colorHex))
                                                )
                                            }
                                        }
                                    }
                                }

                                if (alertsViewMode == 2) {
                                    GobCanAlertsView(
                                        state = gobCanAlertsState,
                                        isDarkTheme = isDarkTheme,
                                        cardBackgroundColor = cardBackgroundColor,
                                        onSurfaceColor = onSurfaceColor,
                                        onRefresh = { viewModel.loadGobCanAlerts(forceRefresh = true) }
                                    )
                                } else {
                                    when (val state = warningsState) {
                                        is WarningsUiState.Idle, is WarningsUiState.Loading -> {
                                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                                CircularProgressIndicator(color = primaryCanaryYellow)
                                            }
                                        }
                                        is WarningsUiState.Error -> {
                                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = state.message,
                                                    color = MaterialTheme.colorScheme.error,
                                                    textAlign = TextAlign.Center,
                                                    modifier = Modifier.padding(16.dp)
                                                )
                                            }
                                        }
                                        is WarningsUiState.Success -> {
                                            val warnings = state.warnings
                                            val activeWarningsCount = warnings.count { com.example.util.CanaryIslandDetector.isWarningActive(it) }
                                            val upcomingWarningsCount = warnings.count { com.example.util.CanaryIslandDetector.isWarningUpcoming(it) }
                                            val totalRelevantCount = activeWarningsCount + upcomingWarningsCount

                                            if (alertsViewMode == 1) {
                                                com.example.ui.components.AemetNavigableMapView(
                                                    warnings = warnings,
                                                    isDarkTheme = isDarkTheme,
                                                    cardBackgroundColor = cardBackgroundColor,
                                                    onSurfaceColor = onSurfaceColor
                                                )
                                            } else {
                                                LazyColumn(
                                                    modifier = Modifier.fillMaxSize(),
                                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                                ) {
                            // 1. AEMET Meteorological Warning Alerts by Island
                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    // Encabezado descriptivo alineado con el estilo del Mapa de Avisos
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = "Avisos AEMET Canarias",
                                            fontSize = 17.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = onSurfaceColor
                                        )
                                        Text(
                                            text = "Consulta el detalle y estado de los avisos meteorológicos por islas y zonas.",
                                            fontSize = 12.sp,
                                            color = onSurfaceColor.copy(alpha = 0.7f)
                                        )
                                    }

                                    // Filter chips condicionales para avisos En curso y Previstos
                                    val filterOptions = remember(totalRelevantCount, activeWarningsCount, upcomingWarningsCount) {
                                        buildList {
                                            add("Todos ($totalRelevantCount)" to 0)
                                            if (activeWarningsCount > 0) {
                                                add("⚡ En curso ($activeWarningsCount)" to 1)
                                            }
                                            if (upcomingWarningsCount > 0) {
                                                add("🔮 Previstos ($upcomingWarningsCount)" to 2)
                                            }
                                        }
                                    }

                                    if (filterOptions.none { it.second == temporalFilter }) {
                                        temporalFilter = 0
                                    }

                                    if (filterOptions.size > 1) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            filterOptions.forEach { (label, index) ->
                                                val isSelected = temporalFilter == index
                                                val bg = if (isSelected) {
                                                    if (isDarkTheme) primaryCanaryYellow else Color(0xFF004993)
                                                } else {
                                                    if (isDarkTheme) Color(0xFF262330) else Color(0xFFE8EEF5)
                                                }
                                                val fg = if (isSelected) {
                                                    if (isDarkTheme) Color.Black else Color.White
                                                } else {
                                                    onSurfaceColor
                                                }
                                                Surface(
                                                    onClick = { temporalFilter = index },
                                                    shape = RoundedCornerShape(20.dp),
                                                    color = bg,
                                                    border = if (!isSelected) BorderStroke(1.dp, onSurfaceColor.copy(alpha = 0.15f)) else null
                                                ) {
                                                    Text(
                                                        text = label,
                                                        fontSize = 12.sp,
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                        color = fg,
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            items(islasCanarias) { isla ->
                                val allIslandWarnings = warnings.filter { warning ->
                                    val islandMatches = when (isla) {
                                        "Lanzarote y La Graciosa" -> warning.ambitoGeografico?.contains("Lanzarote", ignoreCase = true) == true ||
                                                warning.ambitoGeografico?.contains("Graciosa", ignoreCase = true) == true
                                        else -> warning.ambitoGeografico?.contains(isla, ignoreCase = true) == true
                                    }
                                    val isRelevant = com.example.util.CanaryIslandDetector.isWarningRelevant(warning)
                                    islandMatches && isRelevant
                                }

                                val enCursoCount = allIslandWarnings.count { warning ->
                                    val status = com.example.util.CanaryIslandDetector.getWarningTemporalInfo(warning).status
                                    status == com.example.util.WarningTemporalStatus.ACTIVE || status == com.example.util.WarningTemporalStatus.TONIGHT
                                }
                                val previstasCount = allIslandWarnings.count { warning ->
                                    val status = com.example.util.CanaryIslandDetector.getWarningTemporalInfo(warning).status
                                    status == com.example.util.WarningTemporalStatus.TOMORROW || status == com.example.util.WarningTemporalStatus.UPCOMING
                                }
                                val totalIslandAlertsCount = allIslandWarnings.size

                                // Subtexto informativo condicional bajo el título:
                                // "Debajo de cada título de cada desplegable aparecerá un pequeño texto informativo de cuántas alertas 'en curso' o 'previstas' tiene cada isla. Si no existen alertas, no mostrará el texto."
                                val islandSubtext = when {
                                    enCursoCount > 0 && previstasCount > 0 -> "$enCursoCount en curso · $previstasCount previstas"
                                    enCursoCount > 0 -> "$enCursoCount en curso"
                                    previstasCount > 0 -> "$previstasCount previstas"
                                    else -> null
                                }

                                val filteredAlertasIsla = allIslandWarnings.filter { warning ->
                                    when (temporalFilter) {
                                        1 -> com.example.util.CanaryIslandDetector.isWarningActive(warning)
                                        2 -> com.example.util.CanaryIslandDetector.isWarningUpcoming(warning)
                                        else -> true
                                    }
                                }

                                // Ordenación cronológica estricta dentro del desplegable:
                                // primero alertas "en curso" (ACTIVE/TONIGHT), luego "mañana" (TOMORROW) y finalmente "previstas" (UPCOMING)
                                val sortedAlertasIsla = remember(filteredAlertasIsla) {
                                    filteredAlertasIsla.sortedWith(
                                        compareBy<com.example.data.AemetWarningDomainData> { warning ->
                                            val temporalInfo = com.example.util.CanaryIslandDetector.getWarningTemporalInfo(warning)
                                            when (temporalInfo.status) {
                                                com.example.util.WarningTemporalStatus.ACTIVE -> 1
                                                com.example.util.WarningTemporalStatus.TONIGHT -> 2
                                                com.example.util.WarningTemporalStatus.TOMORROW -> 3
                                                com.example.util.WarningTemporalStatus.UPCOMING -> 4
                                            }
                                        }.thenBy { warning ->
                                            com.example.util.CanaryIslandDetector.parseWarningDate(warning.fechaInicio)?.time ?: Long.MAX_VALUE
                                        }
                                    )
                                }

                                val isExpanded = expandedIslands.contains(isla)

                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            expandedIslands = if (isExpanded) {
                                                expandedIslands - isla
                                            } else {
                                                expandedIslands + isla
                                            }
                                        },
                                    colors = CardDefaults.cardColors(containerColor = cardBackgroundColor),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(
                                        width = if (enCursoCount > 0) 1.5.dp else 1.dp,
                                        color = if (enCursoCount > 0) Color(0xFFD32F2F).copy(alpha = 0.55f)
                                                else if (previstasCount > 0) Color(0xFFF57C00).copy(alpha = 0.4f)
                                                else onSurfaceColor.copy(alpha = 0.12f)
                                    )
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Text(
                                                        text = isla,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 17.sp,
                                                        color = if (isDarkTheme) primaryCanaryYellow else Color(0xFF004993)
                                                    )
                                                    if (totalIslandAlertsCount > 0) {
                                                        Surface(
                                                            shape = CircleShape,
                                                            color = if (enCursoCount > 0) Color(0xFFD32F2F) else Color(0xFFF57C00)
                                                        ) {
                                                            Text(
                                                                text = "$totalIslandAlertsCount",
                                                                color = Color.White,
                                                                fontSize = 11.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                            )
                                                        }
                                                    }
                                                }

                                                if (islandSubtext != null) {
                                                    Spacer(modifier = Modifier.height(3.dp))
                                                    Text(
                                                        text = islandSubtext,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Medium,
                                                        color = if (enCursoCount > 0) Color(0xFFE65100) else onSurfaceColor.copy(alpha = 0.7f)
                                                    )
                                                }
                                            }

                                            IconButton(
                                                onClick = {
                                                    expandedIslands = if (isExpanded) {
                                                        expandedIslands - isla
                                                    } else {
                                                        expandedIslands + isla
                                                    }
                                                },
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                                    contentDescription = if (isExpanded) "Plegar avisos de $isla" else "Desplegar avisos de $isla",
                                                    tint = onSurfaceColor.copy(alpha = 0.75f)
                                                )
                                            }
                                        }

                                        AnimatedVisibility(
                                            visible = isExpanded,
                                            enter = expandVertically() + fadeIn(),
                                            exit = shrinkVertically() + fadeOut()
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(top = 12.dp),
                                                verticalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                HorizontalDivider(
                                                    thickness = 0.8.dp,
                                                    color = onSurfaceColor.copy(alpha = 0.12f)
                                                )

                                                if (sortedAlertasIsla.isEmpty()) {
                                                    Text(
                                                        text = if (totalIslandAlertsCount == 0) {
                                                            "Sin avisos meteorológicos activos ni previstos"
                                                        } else {
                                                            "Sin avisos para el filtro seleccionado"
                                                        },
                                                        color = if (isDarkTheme) Color.LightGray else Color.DarkGray,
                                                        fontSize = 13.sp,
                                                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
                                                    )
                                                } else {
                                                    sortedAlertasIsla.forEach { warning ->
                                                        val temporalInfo = com.example.util.CanaryIslandDetector.getWarningTemporalInfo(warning)
                                                        val warningColor = when (warning.nivel?.lowercase()) {
                                                            "rojo" -> Color(0xFFD32F2F)
                                                            "naranja" -> Color(0xFFF57C00)
                                                            "amarillo" -> Color(0xFFFBC02D)
                                                            else -> if (isDarkTheme) Color.White else Color.Black
                                                        }
                                                        val badgeBg = when (temporalInfo.status) {
                                                            com.example.util.WarningTemporalStatus.ACTIVE -> Color(0xFF2E7D32)
                                                            com.example.util.WarningTemporalStatus.TONIGHT -> Color(0xFF512DA8)
                                                            com.example.util.WarningTemporalStatus.TOMORROW -> Color(0xFF0277BD)
                                                            com.example.util.WarningTemporalStatus.UPCOMING -> Color(0xFFE65100)
                                                        }

                                                        Card(
                                                            colors = CardDefaults.cardColors(
                                                                containerColor = if (isDarkTheme) Color(0xFF23212B) else Color(0xFFFFFFFF)
                                                            ),
                                                            border = BorderStroke(1.dp, warningColor.copy(alpha = 0.5f)),
                                                            shape = RoundedCornerShape(10.dp),
                                                            modifier = Modifier.fillMaxWidth()
                                                        ) {
                                                            Column(modifier = Modifier.padding(12.dp)) {
                                                                Row(
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                                    modifier = Modifier.fillMaxWidth()
                                                                ) {
                                                                    Text(
                                                                        text = warning.ambitoGeografico ?: "Zona no especificada",
                                                                        fontWeight = FontWeight.SemiBold,
                                                                        fontSize = 13.sp,
                                                                        color = onSurfaceColor,
                                                                        modifier = Modifier.weight(1f, fill = false)
                                                                    )
                                                                    Spacer(modifier = Modifier.width(6.dp))
                                                                    Surface(
                                                                        color = badgeBg.copy(alpha = 0.15f),
                                                                        border = BorderStroke(1.dp, badgeBg.copy(alpha = 0.6f)),
                                                                        shape = RoundedCornerShape(12.dp)
                                                                    ) {
                                                                        Text(
                                                                            text = temporalInfo.badgeText,
                                                                            fontSize = 10.sp,
                                                                            fontWeight = FontWeight.Bold,
                                                                            color = badgeBg,
                                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                                        )
                                                                    }
                                                                }

                                                                Spacer(modifier = Modifier.height(6.dp))
                                                                Row(
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                                ) {
                                                                    Icon(
                                                                        Icons.Default.Warning,
                                                                        contentDescription = null,
                                                                        tint = warningColor,
                                                                        modifier = Modifier.size(18.dp)
                                                                    )
                                                                    Text(
                                                                        text = "${warning.fenomeno ?: "Aviso"} (${warning.nivel?.uppercase() ?: "AVISO"})",
                                                                        fontWeight = FontWeight.Bold,
                                                                        fontSize = 13.sp,
                                                                        color = warningColor
                                                                    )
                                                                }

                                                                Spacer(modifier = Modifier.height(4.dp))
                                                                Row(
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                                ) {
                                                                    Icon(
                                                                        imageVector = Icons.Default.DateRange,
                                                                        contentDescription = null,
                                                                        tint = onSurfaceColor.copy(alpha = 0.7f),
                                                                        modifier = Modifier.size(13.dp)
                                                                    )
                                                                    Text(
                                                                        text = "Validez: ${temporalInfo.timeRangeText}",
                                                                        fontSize = 11.sp,
                                                                        fontWeight = FontWeight.Medium,
                                                                        color = onSurfaceColor.copy(alpha = 0.8f)
                                                                    )
                                                                }

                                                                if (!warning.descripcion.isNullOrEmpty()) {
                                                                    Spacer(modifier = Modifier.height(6.dp))
                                                                    Text(
                                                                        text = warning.descripcion,
                                                                        fontSize = 12.sp,
                                                                        color = onSurfaceColor.copy(alpha = 0.85f)
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // 2. Aerobiological & Allergen Warnings Section (REA & Health surveillance)
                            item {
                                Spacer(modifier = Modifier.height(8.dp))
                                AllergyAlertsSection(
                                    alerts = allergenAlerts,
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
    }
}
                        }
                        3 -> {
                            val stationsState by viewModel.aemetStationsUiState.collectAsStateWithLifecycle()

                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = stationSearchQuery,
                                    onValueChange = { stationSearchQuery = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    placeholder = { Text("Buscar estación...") },
                                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                    trailingIcon = {
                                        if (stationSearchQuery.isNotEmpty()) {
                                            IconButton(onClick = { stationSearchQuery = "" }) {
                                                Icon(Icons.Default.Close, contentDescription = "Limpiar")
                                            }
                                        }
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp)
                                )

                                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                    when (val state = stationsState) {
                                        is com.example.viewmodel.AemetStationsUiState.Idle -> {
                                            Box(
                                                modifier = Modifier.fillMaxSize(),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text("Inicializando catálogo de estaciones...", color = Color.Gray)
                                            }
                                        }
                                        is com.example.viewmodel.AemetStationsUiState.Loading -> {
                                            Box(
                                                modifier = Modifier.fillMaxSize(),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                                ) {
                                                    CircularProgressIndicator(
                                                        color = if (isDarkTheme) primaryCanaryYellow else Color(0xFF004993)
                                                    )
                                                    Text(
                                                        text = "Cargando estaciones (Fuente: AEMET)...",
                                                        fontSize = 14.sp,
                                                        color = Color.Gray,
                                                        textAlign = TextAlign.Center
                                                    )
                                                }
                                            }
                                        }
                                        is com.example.viewmodel.AemetStationsUiState.Error -> {
                                            Box(
                                                modifier = Modifier.fillMaxSize(),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                                    modifier = Modifier.padding(16.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Info,
                                                        contentDescription = "Info",
                                                        tint = if (isDarkTheme) primaryCanaryYellow else Color(0xFF004993),
                                                        modifier = Modifier.size(48.dp)
                                                    )
                                                    Text(
                                                        text = state.message,
                                                        color = if (isDarkTheme) Color.White else Color(0xFF141318),
                                                        fontSize = 14.sp,
                                                        textAlign = TextAlign.Center
                                                    )
                                                    Button(
                                                        onClick = { viewModel.loadAemetStations() },
                                                        colors = ButtonDefaults.buttonColors(
                                                            containerColor = if (isDarkTheme) primaryCanaryYellow else Color(0xFF004993)
                                                        )
                                                    ) {
                                                        Text("Reintentar")
                                                    }
                                                }
                                            }
                                        }
                                        is com.example.viewmodel.AemetStationsUiState.Success -> {
                                            val filteredStations = state.stations.filter {
                                                it.nombre.lowercase().contains(stationSearchQuery.lowercase()) ||
                                                it.provincia.lowercase().contains(stationSearchQuery.lowercase()) ||
                                                it.indicativo.lowercase().contains(stationSearchQuery.lowercase())
                                            }

                                            if (filteredStations.isEmpty()) {
                                                Box(
                                                    modifier = Modifier.fillMaxSize(),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = "No se encontraron estaciones para \"$stationSearchQuery\"",
                                                        color = Color.Gray,
                                                        fontSize = 14.sp,
                                                        textAlign = TextAlign.Center
                                                    )
                                                }
                                            } else {
                                                LaunchedEffect(expandedStationId, pagerState.currentPage) {
                                                    if (expandedStationId != null && pagerState.currentPage == 3) {
                                                        val targetIdx = filteredStations.indexOfFirst { it.indicativo == expandedStationId }
                                                        if (targetIdx >= 0) {
                                                            // +1 debido al primer item que es la cabecera con el conteo de estaciones
                                                            stationsListState.animateScrollToItem(targetIdx + 1)
                                                        }
                                                    }
                                                }

                                                LazyColumn(
                                                    state = stationsListState,
                                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                                    modifier = Modifier.fillMaxSize()
                                                ) {
                                                    item {
                                                        Text(
                                                            text = "${filteredStations.size} estaciones disponibles en Canarias",
                                                            fontSize = 12.sp,
                                                            color = Color.Gray,
                                                            modifier = Modifier.padding(start = 4.dp, bottom = 2.dp)
                                                        )
                                                    }
                                                    items(items = filteredStations, key = { it.indicativo }) { station ->
                                        val isExpanded = expandedStationId == station.indicativo
                                        
                                        LaunchedEffect(isExpanded) {
                                            if (isExpanded && station.temperatura == null && !station.isLoadingObservation && station.observationError == null) {
                                                viewModel.loadAemetStationObservation(station.indicativo)
                                            }
                                        }

                                        Card(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .animateContentSize(),
                                            colors = CardDefaults.cardColors(
                                                containerColor = if (isDarkTheme) Color(0xFF23212A) else Color(0xFFF0F3F6)
                                            ),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        expandedStationId = if (isExpanded) null else station.indicativo
                                                    }
                                                    .padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = station.nombre,
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 15.sp,
                                                            color = if (isDarkTheme) Color.White else Color(0xFF141318),
                                                            maxLines = 2,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Spacer(modifier = Modifier.height(2.dp))
                                                        Row(
                                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Text(
                                                                text = "Cod: ${station.indicativo}",
                                                                fontSize = 11.sp,
                                                                color = Color.Gray
                                                            )
                                                            Text(
                                                                text = "•",
                                                                fontSize = 11.sp,
                                                                color = Color.Gray
                                                            )
                                                            Text(
                                                                text = "${station.altitud.toInt()} msnm",
                                                                fontSize = 11.sp,
                                                                color = Color.Gray
                                                            )
                                                        }
                                                    }
                                                    
                                                    val isTenerife = station.provincia.lowercase().contains("tenerife") || station.provincia.lowercase().contains("cruz")
                                                    val isFavoriteStation = favoriteStations.any { it.indicativo == station.indicativo }
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .background(
                                                                    color = Color(0xFF004993),
                                                                    shape = RoundedCornerShape(6.dp)
                                                                )
                                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                                        ) {
                                                            Text(
                                                                text = if (isTenerife) "S.C. de Tenerife" else "Las Palmas",
                                                                fontSize = 10.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = if (isTenerife) Color.White else primaryCanaryYellow
                                                            )
                                                        }
                                                        IconButton(
                                                            onClick = {
                                                                if (isFavoriteStation) {
                                                                    favoriteStations.find { it.indicativo == station.indicativo }?.let {
                                                                        viewModel.removeFavoriteStation(it)
                                                                    }
                                                                } else {
                                                                    viewModel.addFavoriteStation(station.indicativo, station.nombre)
                                                                }
                                                            },
                                                            modifier = Modifier.size(32.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = if (isFavoriteStation) Icons.Default.Star else Icons.Default.StarBorder,
                                                                contentDescription = if (isFavoriteStation) "Quitar de favoritos" else "Añadir a favoritos",
                                                                tint = if (isFavoriteStation) Color(0xFFFFD600) else Color.Gray,
                                                                modifier = Modifier.size(22.dp)
                                                            )
                                                        }
                                                    }
                                                }

                                                if (isExpanded) {
                                                    HorizontalDivider(
                                                        color = if (isDarkTheme) Color.White.copy(alpha = 0.1f) else Color.Black.copy(alpha = 0.05f),
                                                        modifier = Modifier.padding(vertical = 4.dp)
                                                    )

                                                    if (station.isLoadingObservation) {
                                                        Column(
                                                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                                            horizontalAlignment = Alignment.CenterHorizontally,
                                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                                        ) {
                                                            LinearProgressIndicator(
                                                                modifier = Modifier.fillMaxWidth(0.5f),
                                                                color = if (isDarkTheme) primaryCanaryYellow else Color(0xFF004993)
                                                            )
                                                            Text(
                                                                text = "Consultando sensores en tiempo real...",
                                                                fontSize = 11.sp,
                                                                color = Color.Gray
                                                            )
                                                        }
                                                    } else if (station.observationError != null) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Default.Info,
                                                                contentDescription = null,
                                                                tint = Color.Gray,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                            Text(
                                                                text = station.observationError,
                                                                fontSize = 12.sp,
                                                                color = Color.Gray
                                                            )
                                                        }
                                                    } else if (station.fechaObservacion != null) {
                                                        Column(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                                        ) {
                                                            val cleanTime = try {
                                                                station.fechaObservacion.substringAfter("T").substringBeforeLast(":")
                                                            } catch (e: Exception) {
                                                                station.fechaObservacion
                                                            }
                                                            Text(
                                                                text = "Datos reportados a las $cleanTime",
                                                                fontSize = 11.sp,
                                                                color = Color.Gray,
                                                                fontStyle = FontStyle.Italic
                                                            )

                                                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                                Row(
                                                                    modifier = Modifier.fillMaxWidth(),
                                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                                ) {
                                                                    Column(
                                                                        modifier = Modifier
                                                                            .weight(1f)
                                                                            .background(
                                                                                color = if (isDarkTheme) Color(0xFF2C2935) else Color(0xFFE2E7EC),
                                                                                shape = RoundedCornerShape(8.dp)
                                                                            )
                                                                            .padding(8.dp),
                                                                        horizontalAlignment = Alignment.CenterHorizontally
                                                                    ) {
                                                                        Text("Temperatura", fontSize = 10.sp, color = Color.Gray)
                                                                        Text(
                                                                            text = if (station.temperatura != null) "${station.temperatura} °C" else "-",
                                                                            fontWeight = FontWeight.Bold,
                                                                            fontSize = 14.sp,
                                                                            color = if (isDarkTheme) primaryCanaryYellow else Color(0xFF004993)
                                                                        )
                                                                    }
                                                                    Column(
                                                                        modifier = Modifier
                                                                            .weight(1.5f)
                                                                            .background(
                                                                                color = if (isDarkTheme) Color(0xFF2C2935) else Color(0xFFE2E7EC),
                                                                                shape = RoundedCornerShape(8.dp)
                                                                            )
                                                                            .padding(8.dp),
                                                                        horizontalAlignment = Alignment.CenterHorizontally
                                                                    ) {
                                                                        Text("Viento", fontSize = 10.sp, color = Color.Gray)
                                                                        val velStr = if (station.vientoVelocidad != null) "${(station.vientoVelocidad * 3.6).toInt()} km/h" else "-"
                                                                        val dirStr = if (station.vientoDireccion != null) getWindDirectionCode(station.vientoDireccion) else ""
                                                                        val rachaStr = if (station.racha != null) "\n(Racha: ${(station.racha * 3.6).toInt()} km/h)" else ""
                                                                        Text(
                                                                            text = "$velStr $dirStr$rachaStr".trim(),
                                                                            fontWeight = FontWeight.Bold,
                                                                            fontSize = 14.sp,
                                                                            color = if (isDarkTheme) Color(0xFFB9F6CA) else Color(0xFF2E7D32),
                                                                            textAlign = TextAlign.Center
                                                                        )
                                                                    }
                                                                }
                                                                Row(
                                                                    modifier = Modifier.fillMaxWidth(),
                                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                                ) {
                                                                    Column(
                                                                        modifier = Modifier
                                                                            .weight(1f)
                                                                            .background(
                                                                                color = if (isDarkTheme) Color(0xFF2C2935) else Color(0xFFE2E7EC),
                                                                                shape = RoundedCornerShape(8.dp)
                                                                            )
                                                                            .padding(8.dp),
                                                                        horizontalAlignment = Alignment.CenterHorizontally
                                                                    ) {
                                                                        Text("Precipitación", fontSize = 10.sp, color = Color.Gray)
                                                                        Text(
                                                                            text = if (station.precipitacion != null) "${station.precipitacion} mm" else "-",
                                                                            fontWeight = FontWeight.Bold,
                                                                            fontSize = 14.sp,
                                                                            color = if (isDarkTheme) Color(0xFF80D8FF) else Color(0xFF00838F)
                                                                        )
                                                                    }
                                                                    Column(
                                                                        modifier = Modifier
                                                                            .weight(1f)
                                                                            .background(
                                                                                color = if (isDarkTheme) Color(0xFF2C2935) else Color(0xFFE2E7EC),
                                                                                shape = RoundedCornerShape(8.dp)
                                                                            )
                                                                            .padding(8.dp),
                                                                        horizontalAlignment = Alignment.CenterHorizontally
                                                                    ) {
                                                                        Text("Presión", fontSize = 10.sp, color = Color.Gray)
                                                                        Text(
                                                                            text = if (station.presion != null) "${station.presion} hPa" else "-",
                                                                            fontWeight = FontWeight.Bold,
                                                                            fontSize = 14.sp,
                                                                            color = onSurfaceColor
                                                                        )
                                                                    }
                                                                    Column(
                                                                        modifier = Modifier
                                                                            .weight(1f)
                                                                            .background(
                                                                                color = if (isDarkTheme) Color(0xFF2C2935) else Color(0xFFE2E7EC),
                                                                                shape = RoundedCornerShape(8.dp)
                                                                            )
                                                                            .padding(8.dp),
                                                                        horizontalAlignment = Alignment.CenterHorizontally
                                                                    ) {
                                                                        Text("Humedad", fontSize = 10.sp, color = Color.Gray)
                                                                        Text(
                                                                            text = if (station.humedad != null) "${station.humedad.toInt()} %" else "-",
                                                                            fontWeight = FontWeight.Bold,
                                                                            fontSize = 14.sp,
                                                                            color = if (isDarkTheme) Color(0xFF80D8FF) else Color(0xFF00838F)
                                                                        )
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
                        }
                        4 -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .then(
                                        if (activeSatelliteSubTab != com.example.data.SatelliteSubTab.SATELLITE) {
                                            Modifier.verticalScroll(rememberScrollState())
                                        } else Modifier
                                    ),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                SingleChoiceSegmentedButtonRow(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("satellite_subtab_row")
                                ) {
                                    val subTabs = com.example.data.SatelliteSubTab.entries
                                    subTabs.forEachIndexed { index, subTab ->
                                        val label = when (subTab) {
                                            com.example.data.SatelliteSubTab.SATELLITE -> stringResource(R.string.sat_subtab_satellite)
                                            com.example.data.SatelliteSubTab.WIND -> stringResource(R.string.sat_subtab_wind)
                                            com.example.data.SatelliteSubTab.TIDES -> stringResource(R.string.sat_subtab_tides)
                                        }
                                        SegmentedButton(
                                            selected = activeSatelliteSubTab == subTab,
                                            onClick = { activeSatelliteSubTab = subTab },
                                            shape = SegmentedButtonDefaults.itemShape(index = index, count = subTabs.size),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag(subTab.testTag),
                                            label = {
                                                Text(
                                                    text = label,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    fontWeight = if (activeSatelliteSubTab == subTab) FontWeight.Bold else FontWeight.Medium
                                                )
                                            }
                                        )
                                    }
                                }

                                when (activeSatelliteSubTab) {
                                    com.example.data.SatelliteSubTab.SATELLITE -> {
                                        Box(modifier = Modifier.fillMaxWidth().height(500.dp)) {
                                            var isSatelliteLoading by remember { mutableStateOf(true) }
                                            androidx.compose.ui.viewinterop.AndroidView(
                                                factory = { context ->
                                                    android.webkit.WebView(context).apply {
                                                        settings.javaScriptEnabled = true
                                                        settings.domStorageEnabled = true
                                                        settings.databaseEnabled = true
                                                        settings.cacheMode = android.webkit.WebSettings.LOAD_DEFAULT
                                                        settings.mediaPlaybackRequiresUserGesture = false
                                                        setLayerType(android.view.View.LAYER_TYPE_HARDWARE, null)
                                                        webViewClient = object : android.webkit.WebViewClient() {
                                                            override fun onRenderProcessGone(view: android.webkit.WebView?, detail: android.webkit.RenderProcessGoneDetail?): Boolean {
                                                                return true
                                                            }

                                                            override fun onPageFinished(view: android.webkit.WebView?, url: String?) {
                                                                super.onPageFinished(view, url)
                                                                isSatelliteLoading = false
                                                                view?.evaluateJavascript("""
                                                                    (function() {
                                                                        var target = document.getElementById('block-10593');
                                                                        if (target) {
                                                                            var node = target;
                                                                            while (node && node !== document.body) {
                                                                                if (node.classList) {
                                                                                    node.classList.remove('hide-mobile');
                                                                                    node.classList.remove('hide-tablet');
                                                                                    node.classList.remove('hidden');
                                                                                }
                                                                                node.style.display = 'block';
                                                                                var siblings = node.parentNode.children;
                                                                                for (var i = 0; i < siblings.length; i++) {
                                                                                    if (siblings[i] !== node && siblings[i].tagName !== 'SCRIPT' && siblings[i].tagName !== 'STYLE') {
                                                                                        siblings[i].style.display = 'none';
                                                                                    }
                                                                                }
                                                                                node = node.parentNode;
                                                                            }
                                                                            document.body.style.margin = '0';
                                                                            document.body.style.padding = '0';
                                                                        }
                                                                    })();
                                                                """.trimIndent(), null)
                                                            }
                                                        }
                                                        loadUrl("https://www.sat24.com/es-es/region/8000076")
                                                    }
                                                },
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            if (isSatelliteLoading) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.align(Alignment.Center),
                                                    color = primaryCanaryYellow
                                                )
                                            }
                                        }
                                    }

                                    com.example.data.SatelliteSubTab.WIND -> {
                                        val activeWarningsList = (warningsState as? com.example.viewmodel.WarningsUiState.Success)?.warnings.orEmpty()
                                        com.example.ui.components.WindInteractiveMapView(
                                            state = windMapState,
                                            warnings = activeWarningsList,
                                            onRetry = { viewModel.loadWindMap(forceRefresh = true) },
                                            onRefresh = { viewModel.loadWindMap(forceRefresh = true) }
                                        )
                                    }

                                    com.example.data.SatelliteSubTab.TIDES -> {
                                        com.example.ui.components.TideInteractiveMapView(
                                            state = tideMapState,
                                            onRetry = { viewModel.loadTideMap(forceRefresh = true) },
                                            onRefresh = { viewModel.loadTideMap(forceRefresh = true) },
                                            onOpenBeach = { beachId ->
                                                viewModel.selectBeachId(beachId)
                                                coroutineScope.launch {
                                                    pagerState.animateScrollToPage(1)
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    
    if (showFavoritesModal) {
        AlertDialog(
            modifier = Modifier
                .padding(vertical = 16.dp, horizontal = 16.dp)
                .fillMaxWidth(),
            titleContentColor = onSurfaceColor,
            textContentColor = onSurfaceColor,
            containerColor = if (isDarkTheme) Color.Black else Color.White,
            onDismissRequest = { showFavoritesModal = false },
            title = {
                Text(
                    text = "Tus Favoritos", color = onSurfaceColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            text = {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 400.dp)
                ) {
                    item {
                        Text("Zonas (Clima)", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                    if (favorites.isEmpty()) {
                        item { Text("No hay zonas favoritas", color = Color.Gray) }
                    } else {
                        items(favorites) { city ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        coroutineScope.launch { pagerState.animateScrollToPage(0) }
                                        viewModel.selectCity(city)
                                        showFavoritesModal = false
                                    },
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Text(
                                    text = city.name,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Playas", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                    if (favoriteBeaches.isEmpty()) {
                        item { Text("No hay playas favoritas", color = Color.Gray) }
                    } else {
                        items(favoriteBeaches) { beach ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        coroutineScope.launch { pagerState.animateScrollToPage(1) }
                                        viewModel.selectBeachId(beach.id)
                                        showFavoritesModal = false
                                    },
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Text(
                                    text = beach.name,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Estaciones AEMET", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                    if (favoriteStations.isEmpty()) {
                        item { Text("No hay estaciones favoritas", color = Color.Gray) }
                    } else {
                        items(favoriteStations) { stationFav ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        showFavoritesModal = false
                                        coroutineScope.launch {
                                            stationSearchQuery = ""
                                            expandedStationId = stationFav.indicativo
                                            pagerState.animateScrollToPage(3)
                                            viewModel.loadAemetStationObservation(stationFav.indicativo)
                                        }
                                    },
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stationFav.name,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "Cod: ${stationFav.indicativo}",
                                            fontSize = 11.sp,
                                            color = Color.Gray
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Default.Star,
                                        contentDescription = null,
                                        tint = Color(0xFFFFD600),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showFavoritesModal = false }) {
                    Text("Cerrar")
                }
            }
        )
    }

        if (showApiStatsModal) {
            ApiStatsModal(
                summary = apiStatsSummary,
                onResetStats = { viewModel.resetApiStats() },
                onDismiss = { showApiStatsModal = false },
                isDarkTheme = isDarkTheme,
                isAmoledTheme = isAmoledTheme
            )
        }
    }
}

fun getTemperatureColor(tempCelsius: Double): Color {
    return when {
        // <= 5ºC: Azul hielo
        tempCelsius <= 5.0 -> {
            Color(0xFF80DEEA) // Ice Blue / Cyan frío
        }
        // 6ºC a 16ºC: Degradado de blanco frío (azul blanquecino a blanco puro)
        tempCelsius <= 16.0 -> {
            val fraction = ((tempCelsius - 6.0) / 10.0).coerceIn(0.0, 1.0).toFloat()
            // Interpolar de 0xFFE1F5FE (hielo suave) a 0xFFFFFFFF (blanco puro)
            Color(
                red = 0.88f + (1.0f - 0.88f) * fraction,
                green = 0.96f + (1.0f - 0.96f) * fraction,
                blue = 1.0f,
                alpha = 1.0f
            )
        }
        // 17ºC a 32ºC: Amarillo calor / dorado cálido
        tempCelsius <= 32.0 -> {
            val fraction = ((tempCelsius - 17.0) / 15.0).coerceIn(0.0, 1.0).toFloat()
            // Interpolar de amarillo cálido brillante a amarillo anaranjado dorado suave
            Color(
                red = 1.0f,
                green = 0.92f - (0.12f * fraction),
                blue = 0.35f - (0.20f * fraction),
                alpha = 1.0f
            )
        }
        // 33ºC en adelante: Rojo progresivo de calor abrasador (de naranja intenso a carmesí cálido)
        else -> {
            val fraction = ((tempCelsius - 33.0) / 12.0).coerceIn(0.0, 1.0).toFloat()
            // Interpolar de naranja intenso (0xFFFF5722) a rojo carmesí abrasador (0xFFD50000)
            Color(
                red = 1.0f - (0.16f * fraction),
                green = 0.34f * (1.0f - fraction),
                blue = 0.13f * (1.0f - fraction),
                alpha = 1.0f
            )
        }
    }
}

@Composable
fun CurrentWeatherBentoBlock(
    data: WeatherDomainData,
    isCelsius: Boolean,
    isDarkTheme: Boolean,
    isAmoledTheme: Boolean = false,
    cardBackgroundColor: Color,
    onSurfaceColor: Color
) {
    val tempLabel = if (isCelsius) {
        "${data.temperatureCelsius.toInt()}°C"
    } else {
        "${(data.temperatureCelsius * 9/5 + 32).toInt()}F"
    }

    val tempColor = getTemperatureColor(data.temperatureCelsius)
    // Las demás letras son amarillas para un contraste óptimo con el fondo azul y las nubes
    val generalTextColor = Color(0xFFFFE082) // Amarillo Canario claro de alto contraste
    val secondaryTextColor = Color(0xFFFFEE58) // Amarillo brillante para datos secundarios
    val subtitleTextColor = Color(0xFFFFF59D) // Amarillo suave para leyendas

    val baseConditionName = when (data.condition) {
        WeatherCondition.SUNNY -> "Soleado / Despejado"
        WeatherCondition.CLOUDY -> "Nubosidad Variable"
        WeatherCondition.CALIMA -> "Presencia de Calima"
        WeatherCondition.RAINY -> "Lluvia de Vertiente"
        WeatherCondition.SNOWY -> "Nieve en Altas Cumbres"
        WeatherCondition.STORM -> "Tormentas Activas"
    }

    val conditionName = if (data.condition != WeatherCondition.CALIMA && data.airQuality?.calimaSeverity != null && data.airQuality.calimaSeverity != com.example.data.CalimaSeverity.NONE) {
        "$baseConditionName + Calima"
    } else {
        baseConditionName
    }

    val iconName = when (data.condition) {
        WeatherCondition.SUNNY -> "sunny"
        WeatherCondition.CLOUDY -> "cloudy"
        WeatherCondition.CALIMA -> "calima"
        WeatherCondition.RAINY -> "rainy"
        WeatherCondition.SNOWY -> "snowy"
        WeatherCondition.STORM -> "storm"
    }

    val gradientBrush = if (isDarkTheme) {
        if (isAmoledTheme) {
            Brush.linearGradient(
                colors = listOf(Color.Black, Color(0xFF0F0F0F))
            )
        } else {
            Brush.linearGradient(
                colors = listOf(Color(0xFF2C3135), Color(0xFF15181B))
            )
        }
    } else {
        Brush.linearGradient(
            colors = listOf(Color(0xFF82C8E5), Color(0xFF82C8E5))
        )
    }

    val borderTint = if (isDarkTheme) (if (isAmoledTheme) Color(0xFF222222) else Color(0xFF383C42)) else Color(0xFF82C8E5).copy(alpha = 0.5f)

    // Subtle drop shadow definition for enhanced readability against clouds and animations
    val textDropShadow = Shadow(
        color = Color.Black.copy(alpha = 0.55f),
        offset = Offset(2f, 2f),
        blurRadius = 6f
    )
    val largeTextDropShadow = Shadow(
        color = Color.Black.copy(alpha = 0.65f),
        offset = Offset(2.5f, 2.5f),
        blurRadius = 8f
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(32.dp))
            .background(gradientBrush)
            .border(1.2.dp, borderTint, RoundedCornerShape(32.dp))
            .heightIn(min = 230.dp)
    ) {
        // High fidelity canvas overlay representing moving environments (Calima/Storm/Sun/Rain)
        WeatherAnimations(
            condition = data.condition,
            windSpeedKmh = data.windSpeedKmh,
            calimaSeverity = data.airQuality?.calimaSeverity ?: com.example.data.CalimaSeverity.NONE,
            modifier = Modifier.matchParentSize()
        )

        // Text & metrics content overlaid safely with contrast shadow boxes
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Region metadata
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column {
                    Text(
                        text = data.cityName,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Black,
                        color = generalTextColor,
                        style = TextStyle(shadow = textDropShadow)
                    )
                }

                // If fallback or offline cached data is served
                if (data.isOfflineCache) {
                    Box(
                        modifier = Modifier
                            .background(Color(0xFF0288D1), RoundedCornerShape(10.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Caché Offline",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else if (data.isSynthetic) {
                    Box(
                        modifier = Modifier
                            .background(Color(0xFFE65100), RoundedCornerShape(10.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Modo Fallback",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Central thermal representation
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tempLabel,
                    fontSize = 54.sp,
                    fontWeight = FontWeight.Black,
                    color = tempColor,
                    style = TextStyle(shadow = largeTextDropShadow)
                )
                
                Spacer(modifier = Modifier.width(16.dp))

                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ClimaIcon(
                            name = iconName,
                            tint = secondaryTextColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = conditionName,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = generalTextColor,
                            style = TextStyle(shadow = textDropShadow)
                        )
                    }
                    Text(
                        text = "Viento: ${data.windSpeedKmh.toInt()} km/h (${getWindDirectionLabel(data.windDirectionDegrees)})",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = subtitleTextColor,
                        style = TextStyle(shadow = textDropShadow)
                    )
                }
            }

            // Sub-bento secondary parameters bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.20f), RoundedCornerShape(14.dp))
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                WeatherMetricItem(
                    iconName = "humidity",
                    label = "Humedad",
                    valStr = "${data.humidity.toInt()}%",
                    textColor = generalTextColor,
                    labelColor = subtitleTextColor
                )
                WeatherMetricItem(
                    iconName = "wind",
                    label = "Dir. Viento",
                    valStr = "${getWindDirectionLabel(data.windDirectionDegrees)} (${data.windDirectionDegrees.toInt()}°)",
                    textColor = generalTextColor,
                    labelColor = subtitleTextColor
                )
                val elevationStr = data.elevation?.let { "${it.toInt()}m" } ?: "N/D"
                WeatherMetricItem(
                    iconName = "gps",
                    label = "Altitud",
                    valStr = elevationStr,
                    textColor = generalTextColor,
                    labelColor = subtitleTextColor
                )
            }
        }
    }
}

@Composable
fun WeatherMetricItem(
    iconName: String,
    label: String,
    valStr: String,
    textColor: Color,
    labelColor: Color = textColor.copy(alpha = 0.85f)
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ClimaIcon(
                name = iconName,
                tint = labelColor,
                modifier = Modifier.size(16.dp)
            )
            Text(text = valStr, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = textColor)
        }
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = labelColor
        )
    }
}

fun getWindDirectionLabel(degrees: Double): String {
    val directions = listOf("N", "NE", "E", "SE", "S", "SO", "O", "NO")
    val index = (((degrees + 22.5) % 360) / 45).toInt()
    return directions[index.coerceIn(0, 7)]
}

@Composable
fun DailyForecastBlock(
    dailyForecast: List<DailyForecastItem>,
    isCelsius: Boolean,
    isDarkTheme: Boolean,
    isAmoledTheme: Boolean = false,
    modifier: Modifier = Modifier,
    onDayClick: (DailyForecastItem) -> Unit = {}
) {
    val primaryCanaryYellow = Color(0xFFFFD600)
    val cardBackgroundColor = if (isDarkTheme) (if (isAmoledTheme) Color.Black else Color(0xFF1E1C24)) else Color.White
    val onSurfaceColor = if (isDarkTheme) Color(0xFFE6E1E5) else Color(0xFF1C1B1F)

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = cardBackgroundColor,
            contentColor = onSurfaceColor
        ),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.25f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Place,
                    contentDescription = null,
                    tint = if (isDarkTheme) primaryCanaryYellow else Color(0xFF004993),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "PREDICCIÓN (7 DÍAS)",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = if (isDarkTheme) Color.LightGray else Color(0xFF004993)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Forecast days
            if (dailyForecast.isEmpty()) {
                Text(
                    text = "No hay datos de predicción disponibles",
                    fontSize = 12.sp,
                    color = Color.LightGray,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                val weekMin = dailyForecast.minOfOrNull { it.minTemp } ?: 0.0
                val weekMax = dailyForecast.maxOfOrNull { it.maxTemp } ?: 1.0
                val weekRange = maxOf(1.0, weekMax - weekMin)

                dailyForecast.forEachIndexed { index, item ->
                    val tempMaxLabel = if (isCelsius) {
                        "${item.maxTemp.toInt()}°"
                    } else {
                        "${(item.maxTemp * 9/5 + 32).toInt()}F"
                    }
                    val tempMinLabel = if (isCelsius) {
                        "${item.minTemp.toInt()}°"
                    } else {
                        "${(item.minTemp * 9/5 + 32).toInt()}F"
                    }

                    val conditionIconName = when (item.condition) {
                        WeatherCondition.SUNNY -> "sunny"
                        WeatherCondition.CLOUDY -> "cloudy"
                        WeatherCondition.CALIMA -> "calima"
                        WeatherCondition.RAINY -> "rainy"
                        WeatherCondition.SNOWY -> "snowy"
                        WeatherCondition.STORM -> "storm"
                    }

                    val conditionText = when (item.condition) {
                        WeatherCondition.SUNNY -> "Soleado"
                        WeatherCondition.CLOUDY -> "Nublado"
                        WeatherCondition.CALIMA -> "Calima"
                        WeatherCondition.RAINY -> "Lluvia"
                        WeatherCondition.SNOWY -> "Nieve"
                        WeatherCondition.STORM -> "Tormenta"
                    }

                    val iconTint = when (item.condition) {
                        WeatherCondition.SUNNY -> Color(0xFFFFD600)
                        WeatherCondition.CALIMA -> if (isDarkTheme) Color(0xFFE9D8A6) else Color(0xFFEE9B00)
                        WeatherCondition.RAINY -> Color(0xFF42A5F5)
                        WeatherCondition.STORM -> Color(0xFF7E57C2)
                        else -> if (isDarkTheme) Color.LightGray else Color.Gray
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onDayClick(item) }
                            .padding(horizontal = 6.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // 1. Day Name
                        Text(
                            text = item.dateString,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = onSurfaceColor,
                            modifier = Modifier.weight(1.1f)
                        )

                        // 2. Weather Icon & Name
                        Row(
                            modifier = Modifier.weight(1.5f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Start
                        ) {
                            ClimaIcon(
                                name = conditionIconName,
                                tint = iconTint,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = conditionText,
                                fontSize = 11.sp,
                                color = onSurfaceColor.copy(alpha = 0.8f)
                            )
                        }

                        // 3. Precipitation Probability
                        Row(
                            modifier = Modifier.weight(0.9f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            if (item.precipitationProbability > 0) {
                                Text(
                                    text = "💧 ${item.precipitationProbability}%",
                                    fontSize = 11.sp,
                                    color = Color(0xFF42A5F5),
                                    fontWeight = FontWeight.SemiBold
                                )
                            } else {
                                Text(
                                    text = "0%",
                                    fontSize = 11.sp,
                                    color = Color.Gray.copy(alpha = 0.5f)
                                )
                            }
                        }

                        // 4. Low/High Temp with dynamically scaled range bar
                        Row(
                            modifier = Modifier.weight(1.8f),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = tempMinLabel,
                                fontSize = 12.sp,
                                color = onSurfaceColor.copy(alpha = 0.5f)
                            )
                            // Dynamically scaled horizontal bar reflecting day range within weekly min-max
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 6.dp)
                                    .width(48.dp)
                                    .height(5.dp)
                                    .background(
                                        color = if (isDarkTheme) Color(0xFF2D3135) else Color(0xFFECEFF1),
                                        shape = RoundedCornerShape(2.5.dp)
                                    )
                            ) {
                                val startFraction = ((item.minTemp - weekMin) / weekRange).toFloat().coerceIn(0f, 1f)
                                val endFraction = ((item.maxTemp - weekMin) / weekRange).toFloat().coerceIn(0f, 1f)
                                val barWidthFraction = maxOf(0.12f, endFraction - startFraction)

                                val barGradient = if (item.condition == WeatherCondition.CALIMA) {
                                    androidx.compose.ui.graphics.Brush.horizontalGradient(
                                        listOf(Color(0xFFFFA726), Color(0xFFEE9B00))
                                    )
                                } else {
                                    androidx.compose.ui.graphics.Brush.horizontalGradient(
                                        listOf(
                                            if (isDarkTheme) Color(0xFF4DD0E1) else Color(0xFF0288D1),
                                            primaryCanaryYellow
                                        )
                                    )
                                }

                                val horizontalBias = ((startFraction / maxOf(0.001f, 1f - barWidthFraction)).coerceIn(0f, 1f) * 2f - 1f)

                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(barWidthFraction)
                                        .align(androidx.compose.ui.BiasAlignment(horizontalBias, 0f))
                                        .background(
                                            brush = barGradient,
                                            shape = RoundedCornerShape(2.5.dp)
                                        )
                                )
                            }
                            Text(
                                text = tempMaxLabel,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = onSurfaceColor
                            )
                        }
                    }

                    if (index < dailyForecast.size - 1) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(0.8.dp)
                                .background(if (isDarkTheme) Color(0xFF25282B) else Color(0xFFF1F5F9))
                        )
                    }
                }
            }
        }
    }
}

private fun getIslandForCity(cityName: String, lat: Double, lon: Double): String {
    // Basic coordinate boxing for Canary Islands
    if (lon in -15.82..-15.35 && lat in 27.72..28.18) return "Gran Canaria"
    if (lon in -16.93..-16.11 && lat in 27.98..28.59) return "Tenerife"
    if (lon in -14.52..-13.82 && lat in 28.02..28.75) return "Fuerteventura"
    if (lon in -13.88..-13.33 && lat in 28.82..29.28) return "Lanzarote"
    if (lon in -18.00..-17.72 && lat in 28.43..28.85) return "La Palma"
    if (lon in -17.35..-17.09 && lat in 28.01..28.23) return "La Gomera"
    if (lon in -18.17..-17.88 && lat in 27.62..27.86) return "El Hierro"
    
    // Fallback name matching
    val nameLower = cityName.lowercase()
    val islands = listOf("Gran Canaria", "Tenerife", "Fuerteventura", "Lanzarote", "La Palma", "La Gomera", "El Hierro")
    for (island in islands) {
        if (nameLower.contains(island.lowercase())) return island
    }
    // A few well-known cities
    if (nameLower.contains("palmas")) return "Gran Canaria"
    if (nameLower.contains("cruz") || nameLower.contains("laguna")) return "Tenerife"
    return ""
}

private fun isWarningActive(warning: com.example.data.AemetWarningDomainData): Boolean {
    return com.example.util.CanaryIslandDetector.isWarningActive(warning)
}
fun getWindDirectionCode(degrees: Double?): String {
    if (degrees == null) return "-"
    val normalized = ((degrees % 360) + 360) % 360
    return when (normalized) {
        in 337.5..360.0, in 0.0..22.5 -> "N"
        in 22.5..67.5 -> "NE"
        in 67.5..112.5 -> "E"
        in 112.5..157.5 -> "SE"
        in 157.5..202.5 -> "S"
        in 202.5..247.5 -> "SO"
        in 247.5..292.5 -> "O"
        in 292.5..337.5 -> "NO"
        else -> "-"
    }
}

