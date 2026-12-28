package com.example.ui.screens

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.service.AllergyNotificationWorker
import com.example.viewmodel.WeatherViewModel
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.Scope

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: WeatherViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler {
        onNavigateBack()
    }

    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val sharedPrefs = remember { context.getSharedPreferences("clima_canarias_prefs", android.content.Context.MODE_PRIVATE) }
    var notifyGobCan by remember { mutableStateOf(sharedPrefs.getBoolean("notify_gobcan_emergencies", true)) }

    val isDarkTheme by viewModel.isDarkTheme.collectAsStateWithLifecycle()
    val isAmoledTheme by viewModel.isAmoledTheme.collectAsStateWithLifecycle()
    val isAutoDarkMode by viewModel.isAutoDarkMode.collectAsStateWithLifecycle()
    val isCelsius by viewModel.isCelsius.collectAsStateWithLifecycle()
    val selectedIslands by viewModel.selectedIslands.collectAsStateWithLifecycle()
    val selectedZones by viewModel.selectedZones.collectAsStateWithLifecycle()
    var expandedIslandZones by remember { mutableStateOf(setOf<String>()) }
    val allergySettings by viewModel.settingsManager.settings.collectAsStateWithLifecycle()
    val extremeAlertSettings by viewModel.extremeAlertSettings.collectAsStateWithLifecycle()
    val dailyNotificationSettings by viewModel.dailyNotificationSettings.collectAsStateWithLifecycle()
    var showTimePickerDialog by remember { mutableStateOf(false) }
    var showAemetThresholdsModal by remember { mutableStateOf(false) }

    // Estados de expansión de cada tarjeta de grupo (todos colapsados al abrir la pantalla)
    var aemetExpanded by remember { mutableStateOf(false) }
    var dailyExpanded by remember { mutableStateOf(false) }
    var allergyExpanded by remember { mutableStateOf(false) }
    var extremeExpanded by remember { mutableStateOf(false) }
    var appearanceExpanded by remember { mutableStateOf(false) }

    var hasNotifPermission by remember {
        mutableStateOf(com.example.service.ExtremeWeatherNotificationManager.hasNotificationPermission(context))
    }
    var pendingPermissionAction by remember { mutableStateOf<String?>(null) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasNotifPermission = com.example.service.ExtremeWeatherNotificationManager.hasNotificationPermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val openAppNotificationSettings: () -> Unit = {
        val intent = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        } else {
            android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = android.net.Uri.fromParts("package", context.packageName, null)
            }
        }
        runCatching { context.startActivity(intent) }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasNotifPermission = isGranted || com.example.service.ExtremeWeatherNotificationManager.hasNotificationPermission(context)
        if (isGranted) {
            when (pendingPermissionAction) {
                "ENABLE_DAILY" -> {
                    viewModel.updateDailyNotificationSettings(dailyNotificationSettings.copy(enabled = true))
                }
                "TEST_DAILY" -> {
                    viewModel.sendTestDailyNotification(context)
                    android.widget.Toast.makeText(
                        context,
                        "Notificación diaria de prueba enviada",
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                }
                "ENABLE_EXTREME" -> {
                    viewModel.updateExtremeAlertSettings(extremeAlertSettings.copy(enabled = true))
                }
                "TEST_EXTREME" -> {
                    viewModel.sendTestExtremeNotification(context)
                    android.widget.Toast.makeText(
                        context,
                        "Notificación de prueba enviada. Desliza la barra superior para verla.",
                        android.widget.Toast.LENGTH_LONG
                    ).show()
                }
                else -> {
                    if (extremeAlertSettings.enabled) {
                        viewModel.updateExtremeAlertSettings(extremeAlertSettings.copy(enabled = true))
                    }
                    if (dailyNotificationSettings.enabled) {
                        viewModel.updateDailyNotificationSettings(dailyNotificationSettings.copy(enabled = true))
                    }
                }
            }
        } else {
            android.widget.Toast.makeText(
                context,
                "Permiso de notificaciones denegado. Actívalo en los ajustes del sistema para recibir avisos.",
                android.widget.Toast.LENGTH_LONG
            ).show()
        }
        pendingPermissionAction = null
    }

    val userProfile by viewModel.cloudSync.userProfile.collectAsStateWithLifecycle()
    val isSyncing by viewModel.cloudSync.isSyncing.collectAsStateWithLifecycle()

    val primaryCanaryYellow = Color(0xFFFFD600)
    val primaryCanaryBlue = Color(0xFF004993)
    val accentColor = if (isDarkTheme) primaryCanaryYellow else primaryCanaryBlue

    val cardBackground = if (isDarkTheme) {
        if (isAmoledTheme) Color(0xFF0D0D0D) else Color(0xFF1E1C24)
    } else {
        Color.White
    }

    val screenBackground = if (isDarkTheme) {
        if (isAmoledTheme) Color.Black else Color(0xFF141318)
    } else {
        Color(0xFFF4F6F9)
    }

    val onSurfaceColor = if (isDarkTheme) Color.White else Color(0xFF1C1B1F)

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

    // Google Sign-In launcher (reservado para sincronización en la nube)
    val googleSignInLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
            try {
                val account = task.getResult(ApiException::class.java)
                if (account != null) {
                    viewModel.cloudSync.handleSignInResult(context, account)
                }
            } catch (e: Exception) {
                android.util.Log.w("SettingsScreen", "Google Sign-In failed", e)
            }
        }
    }

    fun toggleAllergy(allergen: String, isChecked: Boolean) {
        val current = viewModel.settingsManager.settings.value
        val newSettings = when (allergen) {
            "grass" -> current.copy(allergyGrass = isChecked)
            "olive" -> current.copy(allergyOlive = isChecked)
            "mugwort" -> current.copy(allergyMugwort = isChecked)
            "alder" -> current.copy(allergyAlder = isChecked)
            "birch" -> current.copy(allergyBirch = isChecked)
            "ragweed" -> current.copy(allergyRagweed = isChecked)
            "dust" -> current.copy(sensitiveToDust = isChecked)
            else -> current
        }
        viewModel.settingsManager.saveSettings(newSettings)
        val hasAnyActive = newSettings.allergyGrass || newSettings.allergyOlive ||
                newSettings.allergyMugwort || newSettings.allergyAlder ||
                newSettings.allergyBirch || newSettings.allergyRagweed ||
                newSettings.sensitiveToDust
        if (hasAnyActive) {
            AllergyNotificationWorker.schedule(context)
        } else {
            AllergyNotificationWorker.cancel(context)
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("settings_screen"),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Ajustes",
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = Color.White
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("settings_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver",
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = if (isDarkTheme) {
                        if (isAmoledTheme) Color.Black else Color(0xFF141318)
                    } else {
                        primaryCanaryBlue
                    },
                    titleContentColor = Color.White
                )
            )
        },
        containerColor = screenBackground
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. AVISOS OFICIALES (AEMET)
            item(key = "group_aemet") {
                val zoneCountText = if (selectedZones.isEmpty()) "Ninguna zona seleccionada" else "${selectedZones.size} zona(s) AEMET vigilada(s)"
                ExpandableSettingsCard(
                    icon = Icons.Default.Notifications,
                    title = "Avisos oficiales (AEMET)",
                    subtitle = zoneCountText,
                    accentColor = accentColor,
                    cardBackground = cardBackground,
                    onSurfaceColor = onSurfaceColor,
                    expanded = aemetExpanded,
                    onExpandChange = { aemetExpanded = it }
                ) {
                    Text(
                        text = "Configura las zonas de aviso AEMET de las que deseas recibir alertas. Puedes activar toda la isla o seleccionar zonas específicas:",
                        fontSize = 13.sp,
                        color = Color.Gray,
                        lineHeight = 18.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        islasCanarias.forEach { island ->
                            val islandZones = com.example.util.AemetZoneDetector.ISLAND_TO_ZONES[island] ?: listOf(island)
                            val isMultiZone = islandZones.size > 1
                            val selectedInIsland = islandZones.filter { selectedZones.contains(it) }
                            val allChecked = isMultiZone && selectedInIsland.size == islandZones.size
                            val someChecked = isMultiZone && selectedInIsland.isNotEmpty() && !allChecked
                            val singleChecked = !isMultiZone && selectedZones.contains(islandZones.first())
                            val isExpanded = expandedIslandZones.contains(island)

                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isDarkTheme) Color(0xFF1F1D27) else Color(0xFFFFFFFF)
                                ),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (allChecked || singleChecked || someChecked) accentColor.copy(alpha = 0.5f)
                                    else onSurfaceColor.copy(alpha = 0.1f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(8.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Checkbox(
                                            checked = allChecked || singleChecked,
                                            onCheckedChange = { viewModel.toggleIslandWithAllZones(island) },
                                            colors = CheckboxDefaults.colors(checkedColor = accentColor)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable {
                                                    if (isMultiZone) {
                                                        expandedIslandZones = if (isExpanded) expandedIslandZones - island else expandedIslandZones + island
                                                    } else {
                                                        viewModel.toggleIslandWithAllZones(island)
                                                    }
                                                }
                                        ) {
                                            Text(
                                                text = island,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = onSurfaceColor
                                            )
                                            val statusText = when {
                                                !isMultiZone && singleChecked -> "Alertas activas para esta isla"
                                                !isMultiZone -> "Sin alertas automáticas"
                                                allChecked -> "Toda la isla seleccionada (${islandZones.size} zonas)"
                                                someChecked -> "${selectedInIsland.size} de ${islandZones.size} zonas seleccionadas"
                                                else -> "Sin alertas automáticas"
                                            }
                                            Text(
                                                text = statusText,
                                                fontSize = 11.sp,
                                                color = if (someChecked || allChecked || singleChecked) accentColor else Color.Gray
                                            )
                                        }

                                        if (isMultiZone) {
                                            IconButton(
                                                onClick = {
                                                    expandedIslandZones = if (isExpanded) expandedIslandZones - island else expandedIslandZones + island
                                                },
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                                    contentDescription = if (isExpanded) "Ocultar zonas de $island" else "Ver zonas de $island",
                                                    tint = onSurfaceColor.copy(alpha = 0.7f)
                                                )
                                            }
                                        }
                                    }

                                    // Desglose de zonas para islas con múltiples zonas
                                    if (isMultiZone) {
                                        androidx.compose.animation.AnimatedVisibility(
                                            visible = isExpanded,
                                            enter = androidx.compose.animation.expandVertically() + androidx.compose.animation.fadeIn(),
                                            exit = androidx.compose.animation.shrinkVertically() + androidx.compose.animation.fadeOut()
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(start = 28.dp, top = 6.dp, bottom = 4.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                islandZones.forEach { zoneName ->
                                                    val isZoneChecked = selectedZones.contains(zoneName)
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clip(RoundedCornerShape(6.dp))
                                                            .clickable { viewModel.toggleZoneSelection(zoneName, island) }
                                                            .padding(vertical = 3.dp)
                                                    ) {
                                                        Checkbox(
                                                            checked = isZoneChecked,
                                                            onCheckedChange = { viewModel.toggleZoneSelection(zoneName, island) },
                                                            colors = CheckboxDefaults.colors(checkedColor = accentColor),
                                                            modifier = Modifier.size(32.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        Text(
                                                            text = zoneName,
                                                            fontSize = 13.sp,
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
            }

            // 2. NOTIFICACIÓN DIARIA DE CLIMA
            item(key = "group_daily") {
                val dailyStatusText = if (dailyNotificationSettings.enabled) {
                    val formatted = String.format("%02d:%02d", dailyNotificationSettings.hour, dailyNotificationSettings.minute)
                    "Activa a las $formatted"
                } else {
                    "Desactivada"
                }
                ExpandableSettingsCard(
                    icon = Icons.Default.Schedule,
                    title = "Notificación Diaria de Clima",
                    subtitle = dailyStatusText,
                    accentColor = if (isDarkTheme) primaryCanaryYellow else primaryCanaryBlue,
                    cardBackground = cardBackground,
                    onSurfaceColor = onSurfaceColor,
                    expanded = dailyExpanded,
                    onExpandChange = { dailyExpanded = it }
                ) {
                    Text(
                        text = "Recibe un informe meteorológico diario con la temperatura actual, previsión más cercana y resumen del día para tu ubicación principal o favorita:",
                        fontSize = 13.sp,
                        color = Color.Gray,
                        lineHeight = 18.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFFFF9800).copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, Color(0xFFFF9800).copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "Permiso de notificaciones desactivado en Android. Sin este permiso el sistema bloqueará los avisos diarios.",
                                    fontSize = 12.sp,
                                    color = onSurfaceColor,
                                    lineHeight = 16.sp
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextButton(
                                        onClick = {
                                            pendingPermissionAction = "ENABLE_DAILY"
                                            notificationPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                                        },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text("Permitir ahora", fontWeight = FontWeight.Bold, color = accentColor)
                                    }
                                    TextButton(
                                        onClick = openAppNotificationSettings,
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text("Abrir ajustes del móvil", fontWeight = FontWeight.Medium, color = onSurfaceColor.copy(alpha = 0.8f))
                                    }
                                }
                            }
                        }
                    }
                    SettingsSwitchRow(
                        title = "Activar notificación diaria",
                        subtitle = "Resumen del tiempo a la hora configurada",
                        checked = dailyNotificationSettings.enabled,
                        onCheckedChange = { isEnabled ->
                            if (isEnabled && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                                if (!com.example.service.ExtremeWeatherNotificationManager.hasNotificationPermission(context)) {
                                    pendingPermissionAction = "ENABLE_DAILY"
                                    notificationPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    viewModel.updateDailyNotificationSettings(dailyNotificationSettings.copy(enabled = true))
                                }
                            } else {
                                viewModel.updateDailyNotificationSettings(dailyNotificationSettings.copy(enabled = isEnabled))
                            }
                        },
                        accentColor = accentColor,
                        isDarkTheme = isDarkTheme,
                        onSurfaceColor = onSurfaceColor
                    )

                    if (dailyNotificationSettings.enabled) {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 12.dp),
                            color = Color.Gray.copy(alpha = 0.2f)
                        )

                        // Selector de hora
                        val formattedTime = String.format("%02d:%02d", dailyNotificationSettings.hour, dailyNotificationSettings.minute)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isDarkTheme) Color.White.copy(alpha = 0.05f) else Color.Black.copy(alpha = 0.04f))
                                .clickable { showTimePickerDialog = true }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(
                                    imageVector = Icons.Default.AccessTime,
                                    contentDescription = null,
                                    tint = accentColor,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column {
                                    Text(
                                        text = "Hora del aviso",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = onSurfaceColor
                                    )
                                    Text(
                                        text = "Toca para cambiar la hora de recepción",
                                        fontSize = 11.sp,
                                        color = Color.Gray
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = accentColor.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = formattedTime,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDarkTheme) primaryCanaryYellow else primaryCanaryBlue,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Días de la semana
                        Text(
                            text = "Días de emisión:",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = onSurfaceColor
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        val daysList = listOf(
                            1 to "L",
                            2 to "M",
                            3 to "X",
                            4 to "J",
                            5 to "V",
                            6 to "S",
                            7 to "D"
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            daysList.forEach { (dayId, label) ->
                                val isSelected = dailyNotificationSettings.daysOfWeek.contains(dayId)
                                val dayBg = if (isSelected) {
                                    if (isDarkTheme) primaryCanaryYellow else primaryCanaryBlue
                                } else {
                                    if (isDarkTheme) Color(0xFF2B2836) else Color(0xFFE5E9F0)
                                }
                                val dayFg = if (isSelected) {
                                    if (isDarkTheme) Color.Black else Color.White
                                } else {
                                    onSurfaceColor.copy(alpha = 0.7f)
                                }

                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(dayBg)
                                        .clickable {
                                            val currentDays = dailyNotificationSettings.daysOfWeek.toMutableSet()
                                            if (isSelected) {
                                                if (currentDays.size > 1) {
                                                    currentDays.remove(dayId)
                                                }
                                            } else {
                                                currentDays.add(dayId)
                                            }
                                            viewModel.updateDailyNotificationSettings(
                                                dailyNotificationSettings.copy(daysOfWeek = currentDays)
                                            )
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = dayFg
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        OutlinedButton(
                            onClick = {
                                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU &&
                                    !com.example.service.ExtremeWeatherNotificationManager.hasNotificationPermission(context)
                                ) {
                                    pendingPermissionAction = "TEST_DAILY"
                                    notificationPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    viewModel.sendTestDailyNotification(context)
                                    android.widget.Toast.makeText(
                                        context,
                                        "Notificación diaria de prueba enviada",
                                        android.widget.Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = if (isDarkTheme) primaryCanaryYellow else primaryCanaryBlue
                            )
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Probar notificación diaria ahora",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }

            // 3. ALERGIAS Y CALIDAD DEL AIRE
            item(key = "group_allergy") {
                val activeAllergensCount = listOf(
                    allergySettings.allergyGrass,
                    allergySettings.allergyOlive,
                    allergySettings.allergyMugwort,
                    allergySettings.allergyAlder,
                    allergySettings.allergyBirch,
                    allergySettings.allergyRagweed,
                    allergySettings.sensitiveToDust
                ).count { it }
                val allergySubtitle = if (activeAllergensCount > 0) "$activeAllergensCount alérgeno(s) vigilado(s)" else "Sin alérgenos activos"

                ExpandableSettingsCard(
                    icon = Icons.Default.Air,
                    title = "Alergias y Calidad del Aire",
                    subtitle = allergySubtitle,
                    accentColor = accentColor,
                    cardBackground = cardBackground,
                    onSurfaceColor = onSurfaceColor,
                    expanded = allergyExpanded,
                    onExpandChange = { allergyExpanded = it }
                ) {
                    Text(
                        text = "Activa los alérgenos a los que eres sensible para mostrar avisos prioritarios en la tarjeta de Calidad del Aire:",
                        fontSize = 13.sp,
                        color = Color.Gray,
                        lineHeight = 18.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    SettingsSwitchRow(
                        title = "Gramíneas",
                        subtitle = "Aviso si la concentración de polen de gramíneas es alta.",
                        checked = allergySettings.allergyGrass,
                        onCheckedChange = { toggleAllergy("grass", it) },
                        accentColor = accentColor,
                        isDarkTheme = isDarkTheme,
                        onSurfaceColor = onSurfaceColor
                    )

                    HorizontalDivider(
                        color = if (isDarkTheme) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f),
                        modifier = Modifier.padding(vertical = 8.dp)
                    )

                    SettingsSwitchRow(
                        title = "Olivo",
                        subtitle = "Vigilancia de polen de olivo.",
                        checked = allergySettings.allergyOlive,
                        onCheckedChange = { toggleAllergy("olive", it) },
                        accentColor = accentColor,
                        isDarkTheme = isDarkTheme,
                        onSurfaceColor = onSurfaceColor
                    )

                    HorizontalDivider(
                        color = if (isDarkTheme) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f),
                        modifier = Modifier.padding(vertical = 8.dp)
                    )

                    SettingsSwitchRow(
                        title = "Artemisa / Maleza",
                        subtitle = "Detección de pólenes de malezas y artemisa.",
                        checked = allergySettings.allergyMugwort,
                        onCheckedChange = { toggleAllergy("mugwort", it) },
                        accentColor = accentColor,
                        isDarkTheme = isDarkTheme,
                        onSurfaceColor = onSurfaceColor
                    )

                    HorizontalDivider(
                        color = if (isDarkTheme) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f),
                        modifier = Modifier.padding(vertical = 8.dp)
                    )

                    SettingsSwitchRow(
                        title = "Aliso",
                        subtitle = "Vigilancia de polen de aliso (Betulaceae / Alnus).",
                        checked = allergySettings.allergyAlder,
                        onCheckedChange = { toggleAllergy("alder", it) },
                        accentColor = accentColor,
                        isDarkTheme = isDarkTheme,
                        onSurfaceColor = onSurfaceColor
                    )

                    HorizontalDivider(
                        color = if (isDarkTheme) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f),
                        modifier = Modifier.padding(vertical = 8.dp)
                    )

                    SettingsSwitchRow(
                        title = "Abedul",
                        subtitle = "Detección de polen de abedul (Betula).",
                        checked = allergySettings.allergyBirch,
                        onCheckedChange = { toggleAllergy("birch", it) },
                        accentColor = accentColor,
                        isDarkTheme = isDarkTheme,
                        onSurfaceColor = onSurfaceColor
                    )

                    HorizontalDivider(
                        color = if (isDarkTheme) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f),
                        modifier = Modifier.padding(vertical = 8.dp)
                    )

                    SettingsSwitchRow(
                        title = "Ambrosía",
                        subtitle = "Vigilancia de polen de ambrosía (Asteraceae).",
                        checked = allergySettings.allergyRagweed,
                        onCheckedChange = { toggleAllergy("ragweed", it) },
                        accentColor = accentColor,
                        isDarkTheme = isDarkTheme,
                        onSurfaceColor = onSurfaceColor
                    )

                    HorizontalDivider(
                        color = if (isDarkTheme) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f),
                        modifier = Modifier.padding(vertical = 8.dp)
                    )

                    SettingsSwitchRow(
                        title = "Polvo / Calima",
                        subtitle = "Sensibilidad adicional a partículas en suspensión PM10 y PM2.5.",
                        checked = allergySettings.sensitiveToDust,
                        onCheckedChange = { toggleAllergy("dust", it) },
                        accentColor = accentColor,
                        isDarkTheme = isDarkTheme,
                        onSurfaceColor = onSurfaceColor
                    )

                    HorizontalDivider(
                        color = if (isDarkTheme) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f),
                        modifier = Modifier.padding(vertical = 8.dp)
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isDarkTheme) Color.White.copy(alpha = 0.05f) else Color.Black.copy(alpha = 0.03f))
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.HealthAndSafety,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Umbrales según la Red Española de Aerobiología (REA) y vigilancia canaria. Con alérgenos activos, se programan comprobaciones periódicas automáticas.",
                            fontSize = 11.sp,
                            color = onSurfaceColor.copy(alpha = 0.7f),
                            lineHeight = 15.sp
                        )
                    }
                }
            }

            // 4. AVISOS DE EXTREMOS EN FAVORITOS
            item(key = "group_extremes") {
                val extremeStatusText = if (extremeAlertSettings.enabled) "Activado" else "Desactivado"
                ExpandableSettingsCard(
                    icon = Icons.Default.NotificationsActive,
                    title = "Avisos de Extremos en Favoritos",
                    subtitle = extremeStatusText,
                    accentColor = Color(0xFFFF9100),
                    cardBackground = cardBackground,
                    onSurfaceColor = onSurfaceColor,
                    expanded = extremeExpanded,
                    onExpandChange = { extremeExpanded = it }
                ) {
                    Text(
                        text = "Recibe notificaciones en tu dispositivo cuando se detecten condiciones severas en tus municipios guardados (≥33°C, calima o avisos AEMET):",
                        fontSize = 13.sp,
                        color = Color.Gray,
                        lineHeight = 18.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    SettingsSwitchRow(
                        title = "Notificaciones de eventos extremos",
                        subtitle = "Escaneo inteligente en segundo plano sin consumo excesivo",
                        checked = extremeAlertSettings.enabled,
                        onCheckedChange = { isEnabled ->
                            if (isEnabled && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                                if (!com.example.service.ExtremeWeatherNotificationManager.hasNotificationPermission(context)) {
                                    pendingPermissionAction = "ENABLE_EXTREME"
                                    notificationPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    viewModel.updateExtremeAlertSettings(extremeAlertSettings.copy(enabled = true))
                                }
                            } else {
                                viewModel.updateExtremeAlertSettings(extremeAlertSettings.copy(enabled = isEnabled))
                            }
                        },
                        accentColor = Color(0xFFFF9100),
                        isDarkTheme = isDarkTheme,
                        onSurfaceColor = onSurfaceColor
                    )

                    if (extremeAlertSettings.enabled) {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 12.dp),
                            color = Color.Gray.copy(alpha = 0.2f)
                        )

                        SettingsSwitchRow(
                            title = "🌡️ Altas temperaturas (≥ 33 °C)",
                            subtitle = "Avisa si el termómetro o previsión supera los 33°C",
                            checked = extremeAlertSettings.notifyHighTemp,
                            onCheckedChange = { isChecked ->
                                viewModel.updateExtremeAlertSettings(extremeAlertSettings.copy(notifyHighTemp = isChecked))
                            },
                            accentColor = Color(0xFFFF9100),
                            isDarkTheme = isDarkTheme,
                            onSurfaceColor = onSurfaceColor
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        SettingsSwitchRow(
                            title = "🏜️ Calima severa (PM10 > 100 µg/m³)",
                            subtitle = "Alerta de intrusión densa de polvo sahariano",
                            checked = extremeAlertSettings.notifyCalima,
                            onCheckedChange = { isChecked ->
                                viewModel.updateExtremeAlertSettings(extremeAlertSettings.copy(notifyCalima = isChecked))
                            },
                            accentColor = Color(0xFFFF9100),
                            isDarkTheme = isDarkTheme,
                            onSurfaceColor = onSurfaceColor
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        SettingsSwitchRow(
                            title = "⚠️ Avisos meteorológicos AEMET",
                            subtitle = "Viento fuerte, tormentas, lluvias y oleaje adverso",
                            checked = extremeAlertSettings.notifyAemetAlerts,
                            onCheckedChange = { isChecked ->
                                viewModel.updateExtremeAlertSettings(extremeAlertSettings.copy(notifyAemetAlerts = isChecked))
                            },
                            accentColor = Color(0xFFFF9100),
                            isDarkTheme = isDarkTheme,
                            onSurfaceColor = onSurfaceColor
                        )

                        if (extremeAlertSettings.notifyAemetAlerts) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        viewModel.updateExtremeAlertSettings(
                                            extremeAlertSettings.copy(orangeAndRedOnly = !extremeAlertSettings.orangeAndRedOnly)
                                        )
                                    }
                                    .padding(vertical = 4.dp, horizontal = 4.dp)
                            ) {
                                Checkbox(
                                    checked = extremeAlertSettings.orangeAndRedOnly,
                                    onCheckedChange = { isChecked ->
                                        viewModel.updateExtremeAlertSettings(
                                            extremeAlertSettings.copy(orangeAndRedOnly = isChecked)
                                        )
                                    },
                                    colors = CheckboxDefaults.colors(checkedColor = Color(0xFFFF9100))
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Solo avisos Naranjas y Rojos (recomendado)",
                                    fontSize = 13.sp,
                                    color = onSurfaceColor
                                )
                            }

                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        viewModel.updateExtremeAlertSettings(
                                            extremeAlertSettings.copy(notifyUpcomingWarnings = !extremeAlertSettings.notifyUpcomingWarnings)
                                        )
                                    }
                                    .padding(vertical = 4.dp, horizontal = 4.dp)
                            ) {
                                Checkbox(
                                    checked = extremeAlertSettings.notifyUpcomingWarnings,
                                    onCheckedChange = { isChecked ->
                                        viewModel.updateExtremeAlertSettings(
                                            extremeAlertSettings.copy(notifyUpcomingWarnings = isChecked)
                                        )
                                    },
                                    colors = CheckboxDefaults.colors(checkedColor = Color(0xFFFF9100))
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "Incluir avisos previstos (esta noche y mañana)",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = onSurfaceColor
                                    )
                                    Text(
                                        text = "Notificación anticipada al emitirse alertas para próximas horas o mañana",
                                        fontSize = 11.sp,
                                        color = onSurfaceColor.copy(alpha = 0.7f)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        SettingsSwitchRow(
                            title = "🏛️ Emergencias Gobierno de Canarias (1-1-2)",
                            subtitle = "Alertas y Alertas Máximas oficiales (PEFMA/PLATECA/PEINCA) con pautas cívicas y movilidad",
                            checked = notifyGobCan,
                            onCheckedChange = { isChecked ->
                                notifyGobCan = isChecked
                                sharedPrefs.edit().putBoolean("notify_gobcan_emergencies", isChecked).apply()
                            },
                            accentColor = Color(0xFFDC2626),
                            isDarkTheme = isDarkTheme,
                            onSurfaceColor = onSurfaceColor
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedButton(
                            onClick = {
                                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU &&
                                    !com.example.service.ExtremeWeatherNotificationManager.hasNotificationPermission(context)
                                ) {
                                    pendingPermissionAction = "TEST_EXTREME"
                                    notificationPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    viewModel.sendTestExtremeNotification(context)
                                    android.widget.Toast.makeText(
                                        context,
                                        "Notificación de prueba enviada. Desliza la barra superior para verla.",
                                        android.widget.Toast.LENGTH_LONG
                                    ).show()
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFF9100))
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Probar notificación en este dispositivo",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }

            // 5. APARIENCIA
            item(key = "group_appearance") {
                val themeSummary = buildString {
                    append(if (isDarkTheme) "Oscuro" else "Claro")
                    if (isAutoDarkMode) append(" (Auto)")
                    if (isAmoledTheme) append(" • AMOLED")
                    append(" • ${if (isCelsius) "°C" else "°F"}")
                }

                ExpandableSettingsCard(
                    icon = Icons.Default.Palette,
                    title = "Apariencia",
                    subtitle = themeSummary,
                    accentColor = accentColor,
                    cardBackground = cardBackground,
                    onSurfaceColor = onSurfaceColor,
                    expanded = appearanceExpanded,
                    onExpandChange = { appearanceExpanded = it }
                ) {
                    SettingsSwitchRow(
                        title = "Modo noche",
                        subtitle = "Alternar manualmente entre tema claro y tema oscuro.",
                        checked = isDarkTheme,
                        onCheckedChange = { viewModel.toggleTheme() },
                        accentColor = accentColor,
                        isDarkTheme = isDarkTheme,
                        onSurfaceColor = onSurfaceColor
                    )

                    HorizontalDivider(
                        color = if (isDarkTheme) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f),
                        modifier = Modifier.padding(vertical = 8.dp)
                    )

                    SettingsSwitchRow(
                        title = "Modo noche automático",
                        subtitle = "Activar modo oscuro al anochecer y desactivar al amanecer.",
                        checked = isAutoDarkMode,
                        onCheckedChange = { viewModel.toggleAutoDarkMode() },
                        accentColor = accentColor,
                        isDarkTheme = isDarkTheme,
                        onSurfaceColor = onSurfaceColor
                    )

                    HorizontalDivider(
                        color = if (isDarkTheme) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f),
                        modifier = Modifier.padding(vertical = 8.dp)
                    )

                    SettingsSwitchRow(
                        title = "Tema AMOLED (Negro puro)",
                        subtitle = "Fondos 100% negros para optimizar batería en pantallas OLED.",
                        checked = isAmoledTheme,
                        onCheckedChange = { viewModel.toggleAmoledTheme() },
                        accentColor = accentColor,
                        isDarkTheme = isDarkTheme,
                        onSurfaceColor = onSurfaceColor
                    )

                    HorizontalDivider(
                        color = if (isDarkTheme) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f),
                        modifier = Modifier.padding(vertical = 8.dp)
                    )

                    SettingsSwitchRow(
                        title = "Unidad de temperatura (°C / °F)",
                        subtitle = if (isCelsius) "Mostrando temperaturas en grados Celsius (°C)." else "Mostrando temperaturas en Fahrenheit (°F).",
                        checked = !isCelsius,
                        onCheckedChange = { viewModel.toggleTemperatureUnit() },
                        accentColor = accentColor,
                        isDarkTheme = isDarkTheme,
                        onSurfaceColor = onSurfaceColor
                    )
                }
            }

            // SECCIÓN: APOYA EL DESARROLLO (Siempre visible, enlace externo voluntario)
            item(key = "support_app_card") {
                val supportUrl = stringResource(id = R.string.support_app_url)
                val supportErrorMsg = stringResource(id = R.string.support_app_error)
                val coffeeAccent = if (isDarkTheme) primaryCanaryYellow else Color(0xFFB45309)

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = cardBackground),
                    border = BorderStroke(
                        1.dp,
                        if (isDarkTheme) primaryCanaryYellow.copy(alpha = 0.28f) else Color(0xFFD97706).copy(alpha = 0.25f)
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("support_app_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = coffeeAccent.copy(alpha = 0.15f),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.LocalCafe,
                                        contentDescription = null,
                                        tint = coffeeAccent,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(id = R.string.support_app_title),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = onSurfaceColor
                                )
                                Text(
                                    text = stringResource(id = R.string.support_app_subtitle),
                                    fontSize = 12.sp,
                                    color = Color.Gray
                                )
                            }
                        }

                        Text(
                            text = stringResource(id = R.string.support_app_description),
                            fontSize = 12.sp,
                            color = onSurfaceColor.copy(alpha = 0.72f),
                            lineHeight = 17.sp
                        )

                        Button(
                            onClick = {
                                runCatching { uriHandler.openUri(supportUrl) }.onFailure {
                                    android.widget.Toast.makeText(
                                        context,
                                        supportErrorMsg,
                                        android.widget.Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isDarkTheme) primaryCanaryYellow else primaryCanaryBlue,
                                contentColor = if (isDarkTheme) Color.Black else Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("support_coffee_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocalCafe,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(id = R.string.support_app_button),
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = "Abrir enlace externo",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // SECCIÓN: INFORMACIÓN Y LEGAL (Siempre visible en el bottom)
            item(key = "legal_info_card") {
                val appVersion = com.example.BuildConfig.VERSION_NAME
                val privacyUrl = stringResource(id = R.string.privacy_policy_url)
                val disclaimerText = stringResource(id = R.string.disclaimer_text)

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = cardBackground),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = accentColor.copy(alpha = 0.15f),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Info,
                                        contentDescription = null,
                                        tint = accentColor,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }

                            Column {
                                Text(
                                    text = "Información y Legal",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = onSurfaceColor
                                )
                                Text(
                                    text = "Versión $appVersion • Términos y privacidad",
                                    fontSize = 12.sp,
                                    color = Color.Gray
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { uriHandler.openUri(privacyUrl) }
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Política de Privacidad",
                                    color = Color(0xFF29B6F6),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    textDecoration = TextDecoration.Underline
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Consulta el tratamiento de datos y permisos del dispositivo",
                                    fontSize = 11.sp,
                                    color = Color.Gray
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = null,
                                tint = Color(0xFF29B6F6),
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Enlace Oficial a la Guía de Umbrales y Criterios AEMET (Meteoalerta)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { showAemetThresholdsModal = true }
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Guía Oficial de Umbrales y Criterios AEMET",
                                    color = Color(0xFF29B6F6),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    textDecoration = TextDecoration.Underline
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Consulta el tratamiento técnico, umbrales y recomendaciones oficiales",
                                    fontSize = 11.sp,
                                    color = Color.Gray
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = null,
                                tint = Color(0xFF29B6F6),
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = disclaimerText,
                            fontSize = 12.sp,
                            color = Color.Gray,
                            lineHeight = 16.sp
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "ClimaCanarias v$appVersion",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = onSurfaceColor.copy(alpha = 0.7f)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Desarrollado por ",
                                    fontSize = 12.sp,
                                    color = onSurfaceColor.copy(alpha = 0.5f)
                                )
                                Text(
                                    text = "Aitor Santana",
                                    fontSize = 12.sp,
                                    color = Color(0xFF29B6F6),
                                    textDecoration = TextDecoration.Underline,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .clickable {
                                            uriHandler.openUri("https://github.com/AitorGC")
                                        }
                                        .padding(horizontal = 2.dp)
                                    )
                            }
                        }
                    }
                }
            }
            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showTimePickerDialog) {
        val timePickerState = rememberTimePickerState(
            initialHour = dailyNotificationSettings.hour,
            initialMinute = dailyNotificationSettings.minute,
            is24Hour = true
        )

        AlertDialog(
            onDismissRequest = { showTimePickerDialog = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.updateDailyNotificationSettings(
                            dailyNotificationSettings.copy(
                                enabled = true,
                                hour = timePickerState.hour,
                                minute = timePickerState.minute
                            )
                        )
                        android.widget.Toast.makeText(
                            context,
                            String.format("Notificación diaria programada a las %02d:%02d", timePickerState.hour, timePickerState.minute),
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                        showTimePickerDialog = false
                    }
                ) {
                    Text("Aceptar", fontWeight = FontWeight.Bold, color = if (isDarkTheme) primaryCanaryYellow else primaryCanaryBlue)
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePickerDialog = false }) {
                    Text("Cancelar")
                }
            },
            title = {
                Text(
                    text = "Seleccionar hora",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    TimePicker(state = timePickerState)
                }
            },
            containerColor = if (isDarkTheme) (if (isAmoledTheme) Color.Black else Color(0xFF1E1C24)) else Color.White,
            titleContentColor = onSurfaceColor,
            textContentColor = onSurfaceColor
        )
    }

    if (showAemetThresholdsModal) {
        com.example.ui.components.AemetThresholdsModal(
            isDarkTheme = isDarkTheme,
            onDismiss = { showAemetThresholdsModal = false }
        )
    }
}

/**
 * Tarjeta de ajustes expandible (Expandable Card)
 * Muestra icono temático, título, subtítulo de resumen y flecha que rota 180° con AnimatedVisibility.
 */
@Composable
private fun ExpandableSettingsCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accentColor: Color,
    cardBackground: Color,
    onSurfaceColor: Color,
    expanded: Boolean,
    onExpandChange: (Boolean) -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "arrow_rotation"
    )

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = cardBackground),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Cabecera clicable
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onExpandChange(!expanded) }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = accentColor.copy(alpha = 0.15f),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Column {
                        Text(
                            text = title,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = onSurfaceColor
                        )
                        if (subtitle.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = subtitle,
                                fontSize = 12.sp,
                                color = Color.Gray,
                                maxLines = 1
                            )
                        }
                    }
                }

                IconButton(
                    onClick = { onExpandChange(!expanded) },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = if (expanded) "Contraer" else "Expandir",
                        tint = Color.Gray,
                        modifier = Modifier.rotate(arrowRotation)
                    )
                }
            }

            // Contenido animado
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp, top = 4.dp),
                    content = content
                )
            }
        }
    }
}

/**
 * Fila de ajuste interactiva con Switch, título clicable y subtítulo descriptivo.
 */
@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    accentColor: Color,
    isDarkTheme: Boolean,
    onSurfaceColor: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp, horizontal = 2.dp)
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = onSurfaceColor
            )
            if (subtitle.isNotEmpty()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = Color.Gray,
                    lineHeight = 16.sp
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = accentColor,
                uncheckedThumbColor = Color.Gray,
                uncheckedTrackColor = if (isDarkTheme) Color(0xFF333333) else Color(0xFFE0E0E0)
            )
        )
    }
}
