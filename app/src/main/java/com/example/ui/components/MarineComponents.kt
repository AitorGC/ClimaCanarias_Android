package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.DeviceThermostat
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.foundation.clickable
import androidx.compose.animation.animateContentSize
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Accessible
import androidx.compose.material.icons.filled.Shower
import androidx.compose.material.icons.filled.LocalParking
import androidx.compose.material.icons.filled.Tour
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.Wc
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.BeachAccess
import androidx.compose.material.icons.filled.Chair
import androidx.compose.material.icons.filled.Sailing
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BeachEntity
import com.example.data.BeachPartial
import com.example.data.InfoPlayasBeach
import com.example.data.InfoPlayasFlag
import com.example.data.LifeguardInfo
import com.example.viewmodel.MarineUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BeachSelectionDropdown(
    beaches: List<BeachPartial>,
    selectedBeach: BeachEntity?,
    onBeachSelected: (String) -> Unit,
    onClearSelection: () -> Unit = {}
) {
    var selectedProvince by remember { mutableStateOf(selectedBeach?.provincia) }
    var selectedIsland by remember { mutableStateOf(selectedBeach?.isla) }
    var selectedMunicipality by remember { mutableStateOf(selectedBeach?.municipio) }

    LaunchedEffect(selectedBeach) {
        if (selectedBeach != null) {
            selectedProvince = selectedBeach.provincia
            selectedIsland = selectedBeach.isla
            selectedMunicipality = selectedBeach.municipio
        }
    }

    val provinces = remember(beaches) { beaches.map { it.provincia }.filter { it.isNotBlank() && !it.contains("*") }.distinct().sorted() }
    val islands = remember(beaches, selectedProvince) {
        if (selectedProvince == null) emptyList()
        else beaches.filter { it.provincia == selectedProvince }.map { it.isla }.filter { it.isNotBlank() && !it.contains("*") }.distinct().sorted()
    }
    val municipalities = remember(beaches, selectedIsland) {
        if (selectedIsland == null) emptyList()
        else beaches.filter { it.isla == selectedIsland }.map { it.municipio }.filter { it.isNotBlank() && !it.contains("*") }.distinct().sorted()
    }
    val filteredBeaches = remember(beaches, selectedIsland, selectedMunicipality) {
        if (selectedMunicipality == null) emptyList()
        else beaches.filter { it.isla == selectedIsland && it.municipio == selectedMunicipality }.sortedBy { it.nombre }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Province Selector
        GenericDropdownSelector(
            label = "1. Provincia",
            options = provinces,
            selectedOption = selectedProvince,
            onOptionSelected = {
                if (selectedProvince != it) {
                    selectedProvince = it
                    selectedIsland = null
                    selectedMunicipality = null
                    onClearSelection()
                }
            }
        )

        // Island Selector
        GenericDropdownSelector(
            label = "2. Isla",
            options = islands,
            selectedOption = selectedIsland,
            enabled = islands.isNotEmpty(),
            onOptionSelected = {
                if (selectedIsland != it) {
                    selectedIsland = it
                    selectedMunicipality = null
                    onClearSelection()
                }
            }
        )

        // Municipality Selector
        GenericDropdownSelector(
            label = "3. Municipio",
            options = municipalities,
            selectedOption = selectedMunicipality,
            enabled = municipalities.isNotEmpty(),
            onOptionSelected = {
                if (selectedMunicipality != it) {
                    selectedMunicipality = it
                    onClearSelection()
                }
            }
        )

        // Beach Selector
        BeachDropdown(
            label = "4. Playa o ZBM",
            beaches = filteredBeaches,
            selectedBeach = selectedBeach,
            enabled = filteredBeaches.isNotEmpty(),
            onBeachSelected = onBeachSelected
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GenericDropdownSelector(
    label: String,
    options: List<String>,
    selectedOption: String?,
    enabled: Boolean = true,
    onOptionSelected: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded && enabled,
        onExpandedChange = { if (enabled) expanded = !expanded },
        modifier = Modifier.fillMaxWidth()
    ) {
        val display = selectedOption ?: "Seleccionar..."
        OutlinedTextField(
            value = display,
            onValueChange = {},
            readOnly = true,
            enabled = enabled,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(
                unfocusedBorderColor = Color.LightGray,
                focusedBorderColor = MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier
                .menuAnchor()
                .fillMaxWidth()
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onOptionSelected(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BeachDropdown(
    label: String,
    beaches: List<BeachPartial>,
    selectedBeach: BeachEntity?,
    enabled: Boolean,
    onBeachSelected: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded && enabled,
        onExpandedChange = { if (enabled) expanded = !expanded },
        modifier = Modifier.fillMaxWidth()
    ) {
        val display = selectedBeach?.nombre ?: "Seleccionar playa..."
        OutlinedTextField(
            value = display,
            onValueChange = {},
            readOnly = true,
            enabled = enabled,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(
                unfocusedBorderColor = Color.LightGray,
                focusedBorderColor = MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier
                .menuAnchor()
                .fillMaxWidth()
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            beaches.forEach { beach ->
                DropdownMenuItem(
                    text = { Text(beach.nombre, maxLines = 1) },
                    onClick = {
                        onBeachSelected(beach.id)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
fun MarineWeatherScreenMode(
    marineUiState: MarineUiState,
    selectedBeach: BeachEntity?,
    isDarkTheme: Boolean,
    primaryCanaryYellow: Color,
    cardBackgroundColor: Color,
    onSurfaceColor: Color
) {
    if (selectedBeach != null) {
        if (selectedBeach.clasificacion.equals("Zona de seguridad de la Base Aérea de Gando", ignoreCase = true)) {
            // ONLY show Gando Air Base security warning message
            Card(
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer
                ),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.3f))
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Security,
                        contentDescription = "Seguridad",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(
                            text = "Zona de seguridad de la Base Aérea de Gando",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Acceso restringido y baño estrictamente prohibido bajo cualquier circunstancia por motivos de seguridad militar nacional.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f)
                        )
                    }
                }
            }
            return
        }

        BeachDetailsCard(
            beach = selectedBeach,
            marineUiState = marineUiState,
            isDarkTheme = isDarkTheme,
            cardBackgroundColor = cardBackgroundColor,
            onSurfaceColor = onSurfaceColor
        )
        Spacer(modifier = Modifier.height(16.dp))
    }

    when (marineUiState) {
        is MarineUiState.Idle -> {
            Box(Modifier.fillMaxWidth().height(180.dp), contentAlignment = Alignment.Center) {
                 Text("Selecciona una playa para ver su estado marítimo.", color = Color.Gray)
            }
        }
        is MarineUiState.Loading -> {
            Box(Modifier.fillMaxWidth().height(180.dp), contentAlignment = Alignment.Center) {
                 CircularProgressIndicator(color = primaryCanaryYellow)
            }
        }
        is MarineUiState.Error -> {
            Box(Modifier.fillMaxWidth().height(180.dp), contentAlignment = Alignment.Center) {
                 Text(marineUiState.message, color = Color.Red)
            }
        }
        is MarineUiState.Success -> {
            val hourly = marineUiState.data.hourly
            val time = hourly?.time?.firstOrNull() ?: ""
            val waveHeight = hourly?.waveHeight?.firstOrNull() ?: 0.0
            val wavePeriod = hourly?.wavePeriod?.firstOrNull() ?: 0.0
            val waveDirection = hourly?.waveDirection?.firstOrNull() ?: 0.0
            val windWaveDir = hourly?.windWaveDirection?.firstOrNull() ?: 0.0
            val windWaveHeight = hourly?.windWaveHeight?.firstOrNull() ?: 0.0
            
            // Logic for Bandera (Flag)
            val isUsoProhibido = selectedBeach?.clasificacion?.contains("Uso Prohibido", ignoreCase = true) == true
            val liveFlag = marineUiState.liveFlag

            val flagState = if (isUsoProhibido) {
                FlagState("PROHIBIDO", Color(0xFFD32F2F), "Baño estrictamente prohibido bajo cualquier condición.")
            } else if (liveFlag != null) {
                when (liveFlag.flag) {
                    2 -> FlagState("ROJA", Color(0xFFD32F2F), liveFlag.reason ?: "Prohibido el baño (API Gobierno)")
                    1 -> FlagState("AMARILLA", Color(0xFFFBC02D), liveFlag.reason ?: "Precaución (API Gobierno)")
                    0 -> FlagState("VERDE", Color(0xFF388E3C), liveFlag.reason ?: "Baño libre (API Gobierno)")
                    else -> FlagState("SIN INFORMACION", Color.Gray, liveFlag.reason ?: "Estado desconocido (API Gobierno)")
                }
            } else {
                getBeachFlag(waveHeight)
            }

            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                // Flag Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = cardBackgroundColor),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isDarkTheme) Color(0xFF2C2C2C) else Color(0xFFF0F0F0)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (flagState.name == "PROHIBIDO") {
                                Box(modifier = Modifier.size(24.dp).background(flagState.color))
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Flag,
                                    contentDescription = "Bandera ${flagState.name}",
                                    tint = flagState.color,
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Column {
                            Text(
                                text = if (flagState.name == "PROHIBIDO") "PROHIBIDO EL BAÑO" else "Bandera ${flagState.name.lowercase().replaceFirstChar { it.uppercase() }}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = flagState.color
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                               text = flagState.description, 
                               color = if (isDarkTheme) Color.LightGray else Color.DarkGray, 
                               fontSize = 13.sp,
                               lineHeight = 16.sp
                            )
                        }
                    }
                }

                // Grid Stats Section 1
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    MarineStatCard(
                        title = "Altura Ola",
                        value = "${waveHeight}m",
                        modifier = Modifier.weight(1f),
                        cardBackgroundColor = cardBackgroundColor,
                        onSurfaceColor = onSurfaceColor,
                        isDarkTheme = isDarkTheme
                    )
                    MarineStatCard(
                        title = "Periodo Ola",
                        value = "${wavePeriod}s",
                        modifier = Modifier.weight(1f),
                        cardBackgroundColor = cardBackgroundColor,
                        onSurfaceColor = onSurfaceColor,
                        isDarkTheme = isDarkTheme
                    )
                    MarineStatCard(
                        title = "Dir. Ola",
                        value = "${waveDirection}°",
                        modifier = Modifier.weight(1f),
                        cardBackgroundColor = cardBackgroundColor,
                        onSurfaceColor = onSurfaceColor,
                        isDarkTheme = isDarkTheme
                    )
                }

                val weatherData = marineUiState.weatherData

                // Grid Stats Section 2
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    MarineStatCard(
                        title = "Ola de Viento",
                        value = "${windWaveHeight}m",
                        modifier = Modifier.weight(1f),
                        cardBackgroundColor = cardBackgroundColor,
                        onSurfaceColor = onSurfaceColor,
                        isDarkTheme = isDarkTheme
                    )
                    MarineStatCard(
                        title = "Dir. Viento",
                        value = "${windWaveDir}°",
                        modifier = Modifier.weight(1f),
                        cardBackgroundColor = cardBackgroundColor,
                        onSurfaceColor = onSurfaceColor,
                        isDarkTheme = isDarkTheme
                    )
                    MarineStatCard(
                        title = "Ori. Viento",
                        value = liveFlag?.windOrientation ?: weatherData?.windDirectionDegrees?.let { getCardinalDirection(it) } ?: "--",
                        modifier = Modifier.weight(1f),
                        cardBackgroundColor = cardBackgroundColor,
                        onSurfaceColor = onSurfaceColor,
                        isDarkTheme = isDarkTheme
                    )
                }

                // Grid Stats Section 3 (Atmospheric & Water parameters - relocated to bottom per user request)
                val ambTemp = (liveFlag?.temperature)?.toDoubleOrNull() ?: weatherData?.temperatureCelsius
                val windSpeed = liveFlag?.windSpeed?.toDoubleOrNull() ?: weatherData?.windSpeedKmh
                val waterTemp = liveFlag?.waterTemp

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    MarineStatCard(
                        title = "Temp. Ambiente",
                        value = if (ambTemp != null) "${ambTemp.toInt()}°C" else "--",
                        modifier = Modifier.weight(1f),
                        cardBackgroundColor = cardBackgroundColor,
                        onSurfaceColor = onSurfaceColor,
                        isDarkTheme = isDarkTheme
                    )
                    MarineStatCard(
                        title = "Viento",
                        value = if (windSpeed != null) "${windSpeed.toInt()} km/h" else "--",
                        modifier = Modifier.weight(1f),
                        cardBackgroundColor = cardBackgroundColor,
                        onSurfaceColor = onSurfaceColor,
                        isDarkTheme = isDarkTheme
                    )
                    MarineStatCard(
                        title = "Temp. Agua",
                        value = if (waterTemp != null) "${waterTemp.toInt()}°C" else "--",
                        modifier = Modifier.weight(1f),
                        cardBackgroundColor = cardBackgroundColor,
                        onSurfaceColor = onSurfaceColor,
                        isDarkTheme = isDarkTheme
                    )
                }

                // UV Index Block
                val rawUv = liveFlag?.uvdb
                val apiUvValue: Double? = when (rawUv) {
                    is Number -> rawUv.toDouble()
                    is String -> rawUv.toDoubleOrNull()
                    else -> null
                }
                val uvValue = apiUvValue ?: weatherData?.uvIndex
                val finalUv = uvValue ?: 0.0
                val uvLabel = when {
                    finalUv < 3 -> "Bajo"
                    finalUv < 6 -> "Moderado"
                    finalUv < 8 -> "Alto"
                    finalUv < 11 -> "Muy Alto"
                    else -> "Extremo"
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = cardBackgroundColor),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        Color.LightGray.copy(alpha = 0.25f)
                    )
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.WbSunny,
                                    contentDescription = "Índice UV",
                                    tint = Color(0xFFFBC02D),
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Índice UV",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp,
                                    color = onSurfaceColor
                                )
                            }
                            if (uvValue == null) {
                                Text(
                                    text = "No disponible",
                                    fontSize = 12.sp,
                                    color = if (isDarkTheme) Color.LightGray else Color.Gray
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (uvValue != null) String.format("%.1f", finalUv) else "--",
                                fontWeight = FontWeight.Bold,
                                fontSize = 28.sp,
                                color = onSurfaceColor
                            )
                            if (uvValue != null) {
                                Text(
                                    text = uvLabel,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 16.sp,
                                    color = if (isDarkTheme) Color.LightGray else Color.Gray
                                )
                            }
                        }

                        if (uvValue != null) {
                            Spacer(modifier = Modifier.height(12.dp))
                            UvGradientBar(uvValue = finalUv)
                        }
                    }
                }

                // Air Quality Classification (Positioned right under UV Index per user request)
                if (weatherData?.airQuality != null) {
                    BeachAirQualityCompact(
                        airQuality = weatherData.airQuality,
                        isDarkTheme = isDarkTheme,
                        cardBackgroundColor = cardBackgroundColor,
                        onSurfaceColor = onSurfaceColor
                    )
                }

                // Lifeguard Card from beach API
                LifeguardCard(
                    liveBeach = marineUiState.liveBeach,
                    cardBackgroundColor = cardBackgroundColor,
                    onSurfaceColor = onSurfaceColor,
                    isDarkTheme = isDarkTheme
                )

                // Tides Graph / List Section
                if (marineUiState.tides.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(16.dp))
                    TideGraphCard(
                        tides = marineUiState.tides,
                        isDarkTheme = isDarkTheme,
                        onSurfaceColor = onSurfaceColor,
                        sunrise = marineUiState.sunrise,
                        sunset = marineUiState.sunset
                    )
                }
            }
        }
    }
}

@Composable
fun MarineStatCard(
    title: String,
    value: String,
    modifier: Modifier,
    cardBackgroundColor: Color,
    onSurfaceColor: Color,
    isDarkTheme: Boolean
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = cardBackgroundColor),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(title, fontSize = 11.sp, color = if (isDarkTheme) Color.LightGray else Color.Gray)
            Spacer(Modifier.height(4.dp))
            Text(value, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = onSurfaceColor)
        }
    }
}

data class FlagState(val name: String, val color: Color, val description: String)
fun getBeachFlag(waveHeight: Double): FlagState {
    return when {
        waveHeight >= 1.5 -> FlagState("ROJA", Color(0xFFD32F2F), "Prohibido el baño. Fuerte oleaje.")
        waveHeight >= 0.8 -> FlagState("AMARILLA", Color(0xFFFBC02D), "Precaución. Oleaje o corrientes.")
        else -> FlagState("VERDE", Color(0xFF388E3C), "Baño libre. Buenas condiciones.")
    }
}

@Composable
fun TideGraphCard(
    tides: List<com.example.data.TideInfo>,
    isDarkTheme: Boolean,
    onSurfaceColor: Color,
    sunrise: String?,
    sunset: String?
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isDarkTheme) Color(0xFF1E1E1E) else Color(0xFFFFFFFF)
        ),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. Sunrise / Sunset Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Sunrise
                Row(verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.Icon(
                        imageVector = Icons.Filled.WbSunny,
                        contentDescription = "Amanecer",
                        modifier = Modifier.size(30.dp),
                        tint = Color(0xFFFBC02D)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = sunrise ?: "--:--",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = onSurfaceColor
                        )
                        Text(
                            text = "Amanecer",
                            fontSize = 12.sp,
                            color = if (isDarkTheme) Color.LightGray else Color.Gray
                        )
                    }
                }

                // Sunset
                Row(verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.Icon(
                        imageVector = Icons.Filled.NightsStay,
                        contentDescription = "Atardecer",
                        modifier = Modifier.size(30.dp),
                        tint = Color(0xFFFFA000)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = sunset ?: "--:--",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = onSurfaceColor
                        )
                        Text(
                            text = "Atardecer",
                            fontSize = 12.sp,
                            color = if (isDarkTheme) Color.LightGray else Color.Gray
                        )
                    }
                }
            }

            // 2. Horario de Pleamar y Bajamar (2 Pleamares y 2 Bajamares)
            val pleamares = tides.filter { it.type.equals("pleamar", ignoreCase = true) }
            val bajamares = tides.filter { it.type.equals("bajamar", ignoreCase = true) }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Card Pleamares
                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isDarkTheme) Color(0xFF0F263A) else Color(0xFFE3F2FD)
                    ),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF2196F3).copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        horizontalAlignment = Alignment.Start
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Waves,
                                contentDescription = "Pleamar",
                                modifier = Modifier.size(18.dp),
                                tint = Color(0xFF1976D2)
                            )
                            Text(
                                text = "Pleamar",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = Color(0xFF1976D2)
                            )
                            Icon(
                                imageVector = Icons.Filled.ArrowUpward,
                                contentDescription = null,
                                modifier = Modifier.size(13.dp),
                                tint = Color(0xFF1976D2)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        if (pleamares.isEmpty()) {
                            Text(
                                text = "--:--",
                                fontSize = 13.sp,
                                color = onSurfaceColor
                            )
                        } else {
                            pleamares.forEach { p ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = p.time,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = onSurfaceColor
                                    )
                                    Text(
                                        text = "${String.format(java.util.Locale.US, "%.2f", p.height).replace(".", ",")} m",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp,
                                        color = if (isDarkTheme) Color(0xFF90CAF9) else Color(0xFF1565C0)
                                    )
                                }
                            }
                        }
                    }
                }

                // Card Bajamares
                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isDarkTheme) Color(0xFF102D29) else Color(0xFFE0F2F1)
                    ),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF00897B).copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        horizontalAlignment = Alignment.Start
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.WaterDrop,
                                contentDescription = "Bajamar",
                                modifier = Modifier.size(18.dp),
                                tint = Color(0xFF00897B)
                            )
                            Text(
                                text = "Bajamar",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = Color(0xFF00897B)
                            )
                            Icon(
                                imageVector = Icons.Filled.ArrowDownward,
                                contentDescription = null,
                                modifier = Modifier.size(13.dp),
                                tint = Color(0xFF00897B)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        if (bajamares.isEmpty()) {
                            Text(
                                text = "--:--",
                                fontSize = 13.sp,
                                color = onSurfaceColor
                            )
                        } else {
                            bajamares.forEach { b ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = b.time,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = onSurfaceColor
                                    )
                                    Text(
                                        text = "${String.format(java.util.Locale.US, "%.2f", b.height).replace(".", ",")} m",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp,
                                        color = if (isDarkTheme) Color(0xFF80CBC4) else Color(0xFF00695C)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Subheader: Gráfica de Mareas
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Gráfica de Mareas",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = onSurfaceColor
                )
                val sourceLabel = when (val s = tides.firstOrNull()?.source?.trim()) {
                    "IHM" -> "IHM"
                    "AEMET" -> "AEMET"
                    else -> "OpenMeteo"
                }
                Text(
                    text = "Fuente: $sourceLabel",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (isDarkTheme) Color.LightGray else Color.Gray
                )
            }

            if (tides.isEmpty()) {
                Text(
                    text = "Predicción de mareas temporalmente no disponible.",
                    fontSize = 12.sp,
                    color = if (isDarkTheme) Color.LightGray else Color.Gray,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp)
                )
            } else {
                TideGraphCanvas(
                    tides = tides,
                    isDarkTheme = isDarkTheme
                )
            }
        }
    }
}

@Composable
fun TideGraphCanvas(
    tides: List<com.example.data.TideInfo>,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    if (tides.isEmpty()) return

    val maxTide = (tides.maxOfOrNull { it.height } ?: 2.5) + 0.35
    val minTide = 0.0

    val textColor = if (isDarkTheme) Color(0xFFB0BEC5) else Color(0xFF546E7A)
    val gridColor = if (isDarkTheme) Color(0xFF37474F).copy(alpha = 0.6f) else Color(0xFFCFD8DC).copy(alpha = 0.7f)
    val pleamarColor = Color(0xFF1976D2)
    val bajamarColor = Color(0xFF00897B)
    val curveColor = Color(0xFF1E88E5)

    val textMeasurer = androidx.compose.ui.text.rememberTextMeasurer()
    val axisTextStyle = androidx.compose.ui.text.TextStyle(
        color = textColor,
        fontSize = 11.sp,
        fontWeight = FontWeight.Normal
    )
    val timeTextStyle = androidx.compose.ui.text.TextStyle(
        color = if (isDarkTheme) Color.White else Color(0xFF263238),
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold
    )
    val pointLabelStyle = androidx.compose.ui.text.TextStyle(
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold
    )

    androidx.compose.foundation.Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(230.dp)
    ) {
        val width = size.width
        val height = size.height

        val paddingLeft = 52.dp.toPx()
        val paddingRight = 40.dp.toPx()
        val paddingTop = 32.dp.toPx()
        val paddingBottom = 48.dp.toPx()

        val graphWidth = width - paddingLeft - paddingRight
        val graphHeight = height - paddingTop - paddingBottom

        // Draw horizontal grid lines and Y-axis labels
        val ySteps = 4
        for (i in 0..ySteps) {
            val ratio = i.toFloat() / ySteps
            val yVal = maxTide - (maxTide - minTide) * ratio
            val yPos = paddingTop + ratio * graphHeight

            // Grid line
            drawLine(
                color = gridColor,
                start = androidx.compose.ui.geometry.Offset(paddingLeft, yPos),
                end = androidx.compose.ui.geometry.Offset(width - paddingRight, yPos),
                strokeWidth = 1.dp.toPx(),
                pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
            )

            // Y label with unit "m"
            val formattedVal = String.format(java.util.Locale.US, "%.1f m", yVal).replace(".", ",")
            val labelMeas = textMeasurer.measure(
                text = formattedVal,
                style = axisTextStyle,
                softWrap = false
            )
            drawText(
                textMeasurer = textMeasurer,
                text = formattedVal,
                style = axisTextStyle,
                softWrap = false,
                topLeft = androidx.compose.ui.geometry.Offset(
                    paddingLeft - labelMeas.size.width - 6.dp.toPx(),
                    yPos - labelMeas.size.height / 2f
                )
            )
        }

        // Draw Y axis title "Altura (m)"
        drawContext.canvas.save()
        drawContext.canvas.translate(14.dp.toPx(), paddingTop + graphHeight / 2)
        drawContext.canvas.rotate(-90f)
        val yTitleMeas = textMeasurer.measure(
            text = "Altura (m)",
            style = axisTextStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Medium),
            softWrap = false
        )
        drawText(
            textMeasurer = textMeasurer,
            text = "Altura (m)",
            style = axisTextStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Medium),
            softWrap = false,
            topLeft = androidx.compose.ui.geometry.Offset(-yTitleMeas.size.width / 2f, -yTitleMeas.size.height / 2f)
        )
        drawContext.canvas.restore()

        // Calculate points
        val pointDistance = if (tides.size > 1) graphWidth / (tides.size - 1) else graphWidth / 2
        val pointsToDraw = mutableListOf<androidx.compose.ui.geometry.Offset>()

        tides.forEachIndexed { index, tide ->
            val xPos = paddingLeft + (if (tides.size > 1) index * pointDistance else pointDistance)
            val yNormalized = ((tide.height - minTide) / (maxTide - minTide)).toFloat().coerceIn(0f, 1f)
            val yPos = height - paddingBottom - yNormalized * graphHeight
            pointsToDraw.add(androidx.compose.ui.geometry.Offset(xPos, yPos))
        }

        val baselineY = height - paddingBottom

        // 1. Draw smooth gradient fill under the curve down to baseline
        if (pointsToDraw.size > 1) {
            val fillPath = androidx.compose.ui.graphics.Path()
            fillPath.moveTo(pointsToDraw.first().x, pointsToDraw.first().y)

            for (i in 0 until pointsToDraw.size - 1) {
                val p1 = pointsToDraw[i]
                val p2 = pointsToDraw[i + 1]
                val controlX = (p1.x + p2.x) / 2
                fillPath.cubicTo(controlX, p1.y, controlX, p2.y, p2.x, p2.y)
            }

            fillPath.lineTo(pointsToDraw.last().x, baselineY)
            fillPath.lineTo(pointsToDraw.first().x, baselineY)
            fillPath.close()

            drawPath(
                path = fillPath,
                brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                    colors = listOf(
                        curveColor.copy(alpha = 0.28f),
                        curveColor.copy(alpha = 0.02f)
                    ),
                    startY = paddingTop,
                    endY = baselineY
                )
            )

            // 2. Draw Curve stroke
            val strokePath = androidx.compose.ui.graphics.Path()
            strokePath.moveTo(pointsToDraw.first().x, pointsToDraw.first().y)
            for (i in 0 until pointsToDraw.size - 1) {
                val p1 = pointsToDraw[i]
                val p2 = pointsToDraw[i + 1]
                val controlX = (p1.x + p2.x) / 2
                strokePath.cubicTo(controlX, p1.y, controlX, p2.y, p2.x, p2.y)
            }
            drawPath(
                path = strokePath,
                color = curveColor,
                style = androidx.compose.ui.graphics.drawscope.Stroke(
                    width = 3.dp.toPx(),
                    cap = androidx.compose.ui.graphics.StrokeCap.Round,
                    join = androidx.compose.ui.graphics.StrokeJoin.Round
                )
            )
        }

        // 3. Draw vertical guidelines, points, value badges, and X-axis labels
        tides.forEachIndexed { index, tide ->
            val point = pointsToDraw[index]
            val isPleamar = tide.type.equals("pleamar", ignoreCase = true)
            val badgeColor = if (isPleamar) pleamarColor else bajamarColor

            // Vertical dashed line from curve point down to baseline
            drawLine(
                color = badgeColor.copy(alpha = 0.35f),
                start = androidx.compose.ui.geometry.Offset(point.x, point.y),
                end = androidx.compose.ui.geometry.Offset(point.x, baselineY),
                strokeWidth = 1.dp.toPx(),
                pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(4f, 4f), 0f)
            )

            // Outer halo
            drawCircle(
                color = Color.White,
                radius = 5.dp.toPx(),
                center = point
            )
            // Inner colored dot
            drawCircle(
                color = badgeColor,
                radius = 4.dp.toPx(),
                center = point
            )

            // Height badge directly above or below point
            val heightLabel = "${String.format(java.util.Locale.US, "%.2f", tide.height).replace(".", ",")}m"
            val badgeText = if (isPleamar) "▲ $heightLabel" else "▼ $heightLabel"
            val badgeStyle = pointLabelStyle.copy(color = badgeColor)
            val badgeMeas = textMeasurer.measure(
                text = badgeText,
                style = badgeStyle,
                softWrap = false
            )

            // Position badge: above for Pleamar, below for Bajamar
            val badgeY = if (isPleamar) {
                point.y - badgeMeas.size.height - 4.dp.toPx()
            } else {
                point.y + 6.dp.toPx()
            }
            // Ensure badge stays within horizontal bounds
            val badgeX = (point.x - badgeMeas.size.width / 2f).coerceIn(
                paddingLeft - 8.dp.toPx(),
                width - paddingRight - badgeMeas.size.width + 8.dp.toPx()
            )
            drawText(
                textMeasurer = textMeasurer,
                text = badgeText,
                style = badgeStyle,
                softWrap = false,
                topLeft = androidx.compose.ui.geometry.Offset(badgeX, badgeY)
            )

            // X-axis Time label
            val timeMeas = textMeasurer.measure(
                text = tide.time,
                style = timeTextStyle,
                softWrap = false
            )
            val timeX = (point.x - timeMeas.size.width / 2f).coerceIn(
                paddingLeft - 4.dp.toPx(),
                width - paddingRight - timeMeas.size.width + 4.dp.toPx()
            )
            drawText(
                textMeasurer = textMeasurer,
                text = tide.time,
                style = timeTextStyle,
                softWrap = false,
                topLeft = androidx.compose.ui.geometry.Offset(timeX, baselineY + 6.dp.toPx())
            )

            // X-axis Type label ("Pleamar" / "Bajamar")
            val typeTitle = if (isPleamar) "Pleamar" else "Bajamar"
            val typeStyle = axisTextStyle.copy(
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                color = badgeColor
            )
            val typeMeas = textMeasurer.measure(
                text = typeTitle,
                style = typeStyle,
                softWrap = false
            )
            val typeX = (point.x - typeMeas.size.width / 2f).coerceIn(
                paddingLeft - 6.dp.toPx(),
                width - paddingRight - typeMeas.size.width + 6.dp.toPx()
            )
            drawText(
                textMeasurer = textMeasurer,
                text = typeTitle,
                style = typeStyle,
                softWrap = false,
                topLeft = androidx.compose.ui.geometry.Offset(typeX, baselineY + 22.dp.toPx())
            )
        }

        // Baseline line
        drawLine(
            color = gridColor,
            start = androidx.compose.ui.geometry.Offset(paddingLeft, baselineY),
            end = androidx.compose.ui.geometry.Offset(width - paddingRight, baselineY),
            strokeWidth = 1.dp.toPx()
        )

        // X axis bottom label: "Hora"
        val xLegend = "Hora"
        val xLegendMeas = textMeasurer.measure(
            text = xLegend,
            style = axisTextStyle.copy(fontSize = 10.sp),
            softWrap = false
        )
        drawText(
            textMeasurer = textMeasurer,
            text = xLegend,
            style = axisTextStyle.copy(fontSize = 10.sp),
            softWrap = false,
            topLeft = androidx.compose.ui.geometry.Offset(
                paddingLeft + graphWidth / 2 - xLegendMeas.size.width / 2f,
                height - 12.dp.toPx()
            )
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BeachDetailsCard(
    beach: BeachEntity,
    marineUiState: com.example.viewmodel.MarineUiState,
    isDarkTheme: Boolean,
    cardBackgroundColor: Color,
    onSurfaceColor: Color
) {
    var expanded by remember { mutableStateOf(false) }
    
    val liveFlag = (marineUiState as? com.example.viewmodel.MarineUiState.Success)?.liveFlag
    val tides = (marineUiState as? com.example.viewmodel.MarineUiState.Success)?.tides ?: emptyList()
    val sunrise = (marineUiState as? com.example.viewmodel.MarineUiState.Success)?.sunrise
    val sunset = (marineUiState as? com.example.viewmodel.MarineUiState.Success)?.sunset

    val viewModel: com.example.viewmodel.WeatherViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    var weatherData by remember { mutableStateOf<com.example.data.WeatherDomainData?>(null) }
    var isLoadingWeather by remember { mutableStateOf(false) }

    LaunchedEffect(expanded) {
        if (expanded && weatherData == null) {
            isLoadingWeather = true
            weatherData = viewModel.fetchWeatherForBeach(beach.lat, beach.lng)
            isLoadingWeather = false
        }
    }

    val rawUv = liveFlag?.uvdb
    val apiUvValue: Double? = when (rawUv) {
        is Number -> rawUv.toDouble()
        is String -> rawUv.toDoubleOrNull()
        else -> null
    }
    val uvValue = apiUvValue ?: weatherData?.uvIndex

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded }
            .animateContentSize(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = cardBackgroundColor),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDarkTheme) 0.dp else 2.dp),
        border = if (isDarkTheme) androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)) else null
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = beach.nombre,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = onSurfaceColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = beach.municipio,
                            fontSize = 14.sp,
                            color = if (isDarkTheme) Color.LightGray else Color.DarkGray,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (uvValue != null) {
                            UvBadgeMini(uvValue = uvValue)
                        }
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = if (expanded) "Colapsar" else "Expandir",
                    tint = onSurfaceColor
                )
            }

            if (expanded) {
                Spacer(modifier = Modifier.height(16.dp))

                if (beach.clasificacion.equals("Peligrosa", ignoreCase = true)) {
                    var peligrosExpanded by remember { mutableStateOf(false) }
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                            .clickable { peligrosExpanded = !peligrosExpanded }
                            .animateContentSize(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer
                        ),
                        shape = RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.4f)
                        )
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = "Peligros",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Aviso de Playa Peligrosa",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                                Icon(
                                    imageVector = if (peligrosExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                    contentDescription = if (peligrosExpanded) "Colapsar descripción de peligros" else "Expandir descripción de peligros",
                                    tint = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                            if (peligrosExpanded) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = if (beach.peligros.isNotBlank()) beach.peligros else "Peligros: Corrientes de retorno severas, oleaje rompiente de orilla de gran energía y cambios bruscos de profundidad.",
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.9f)
                                )
                            }
                        }
                    }
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (beach.clasificacion.isNotEmpty()) {
                        val isDanger = beach.clasificacion.equals("Peligrosa", ignoreCase = true) || beach.clasificacion.equals("Uso Prohibido", ignoreCase = true)
                        AssistChip(
                            onClick = {},
                            label = { Text("Entrada: ${beach.clasificacion}") },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (isDanger) Icons.Default.Warning else Icons.Default.Info,
                                    contentDescription = null,
                                    tint = if (isDanger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                )
                            },
                            colors = AssistChipDefaults.assistChipColors(
                                labelColor = onSurfaceColor,
                                containerColor = if (isDanger) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f) else Color.Transparent
                            )
                        )
                    }
                    // Cobertura Móvil detail chip
                    val hasCobertura = !beach.condicionesEntorno.contains("Aislada", ignoreCase = true)
                    AssistChip(
                        onClick = {},
                        label = { Text("Cobertura Móvil: ${if (hasCobertura) "Sí (Probable)" else "Limitada"}") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.PhoneAndroid,
                                contentDescription = null,
                                tint = if (hasCobertura) Color(0xFF388E3C) else Color(0xFFD32F2F)
                            )
                        },
                        colors = AssistChipDefaults.assistChipColors(labelColor = onSurfaceColor)
                    )
                    if (beach.banderaAzul) {
                        AssistChip(onClick = {}, label = { Text("Bandera Azul") }, leadingIcon = { Icon(Icons.Default.Tour, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }, colors = AssistChipDefaults.assistChipColors(labelColor = onSurfaceColor))
                    }
                    if (beach.riesgo.isNotEmpty() && beach.riesgo != "No evaluado") {
                        AssistChip(onClick = {}, label = { Text("Riesgo: ${beach.riesgo}") }, leadingIcon = { Icon(Icons.Default.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.error) }, colors = AssistChipDefaults.assistChipColors(labelColor = onSurfaceColor))
                    }
                    if (beach.duchas) {
                        AssistChip(onClick = {}, label = { Text("Duchas") }, leadingIcon = { Icon(Icons.Default.Shower, contentDescription = null, tint = MaterialTheme.colorScheme.secondary) }, colors = AssistChipDefaults.assistChipColors(labelColor = onSurfaceColor))
                    }
                    if (beach.duchaAdaptada) {
                        AssistChip(onClick = {}, label = { Text("Ducha adaptada") }, leadingIcon = { Icon(Icons.Default.Accessible, contentDescription = null, tint = MaterialTheme.colorScheme.secondary) }, colors = AssistChipDefaults.assistChipColors(labelColor = onSurfaceColor))
                    }
                    if (beach.aseos) {
                        AssistChip(onClick = {}, label = { Text("Aseos") }, leadingIcon = { Icon(Icons.Default.Wc, contentDescription = null, tint = MaterialTheme.colorScheme.secondary) }, colors = AssistChipDefaults.assistChipColors(labelColor = onSurfaceColor))
                    }
                    if (beach.aseoAdaptado) {
                        AssistChip(onClick = {}, label = { Text("Aseo adaptado") }, leadingIcon = { Icon(Icons.Default.Accessible, contentDescription = null, tint = MaterialTheme.colorScheme.secondary) }, colors = AssistChipDefaults.assistChipColors(labelColor = onSurfaceColor))
                    }
                    if (beach.banoAsistido) {
                        AssistChip(onClick = {}, label = { Text("Baño asistido") }, leadingIcon = { Icon(Icons.Default.Accessible, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary) }, colors = AssistChipDefaults.assistChipColors(labelColor = onSurfaceColor))
                    }
                    if (beach.accesoPmr) {
                        AssistChip(onClick = {}, label = { Text("Acceso PMR") }, leadingIcon = { Icon(Icons.Default.Accessible, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary) }, colors = AssistChipDefaults.assistChipColors(labelColor = onSurfaceColor))
                    }
                    if (beach.sombraPmr) {
                        AssistChip(onClick = {}, label = { Text("Sombra PMR") }, leadingIcon = { Icon(Icons.Default.Accessible, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary) }, colors = AssistChipDefaults.assistChipColors(labelColor = onSurfaceColor))
                    }
                    if (beach.lavapies) {
                        AssistChip(onClick = {}, label = { Text("Lavapiés") }, leadingIcon = { Icon(Icons.Default.WaterDrop, contentDescription = null, tint = MaterialTheme.colorScheme.secondary) }, colors = AssistChipDefaults.assistChipColors(labelColor = onSurfaceColor))
                    }
                    if (beach.aparcar) {
                        AssistChip(onClick = {}, label = { Text("Aparcamiento") }, leadingIcon = { Icon(Icons.Default.LocalParking, contentDescription = null, tint = MaterialTheme.colorScheme.primaryContainer) }, colors = AssistChipDefaults.assistChipColors(labelColor = onSurfaceColor))
                    }
                    if (beach.alquilerSombrillas) {
                        AssistChip(onClick = {}, label = { Text("Sombrillas") }, leadingIcon = { Icon(Icons.Default.BeachAccess, contentDescription = null, tint = MaterialTheme.colorScheme.secondary) }, colors = AssistChipDefaults.assistChipColors(labelColor = onSurfaceColor))
                    }
                    if (beach.alquilerHamacas) {
                        AssistChip(onClick = {}, label = { Text("Hamacas") }, leadingIcon = { Icon(Icons.Default.Chair, contentDescription = null, tint = MaterialTheme.colorScheme.secondary) }, colors = AssistChipDefaults.assistChipColors(labelColor = onSurfaceColor))
                    }
                    if (beach.alquilerNautico) {
                        AssistChip(onClick = {}, label = { Text("Alquiler náutico") }, leadingIcon = { Icon(Icons.Default.Sailing, contentDescription = null, tint = MaterialTheme.colorScheme.secondary) }, colors = AssistChipDefaults.assistChipColors(labelColor = onSurfaceColor))
                    }
                    if (beach.areaInfantil) {
                        AssistChip(onClick = {}, label = { Text("Área Infantil") }, leadingIcon = { Icon(Icons.Default.ChildCare, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary) }, colors = AssistChipDefaults.assistChipColors(labelColor = onSurfaceColor))
                    }
                    if (beach.areaDeportiva) {
                        AssistChip(onClick = {}, label = { Text("Área Deportiva") }, leadingIcon = { Icon(Icons.Default.FitnessCenter, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary) }, colors = AssistChipDefaults.assistChipColors(labelColor = onSurfaceColor))
                    }
                    if (beach.tipoArena.isNotEmpty()) {
                        AssistChip(onClick = {}, label = { Text(beach.tipoArena.take(20) + if (beach.tipoArena.length > 20) "..." else "") }, leadingIcon = { Icon(Icons.Default.Landscape, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }, colors = AssistChipDefaults.assistChipColors(labelColor = onSurfaceColor))
                    }
                    if (beach.color.isNotEmpty()) {
                        AssistChip(onClick = {}, label = { Text(beach.color.take(20) + if (beach.color.length > 20) "..." else "") }, leadingIcon = { Icon(Icons.Default.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }, colors = AssistChipDefaults.assistChipColors(labelColor = onSurfaceColor))
                    }
                    if (beach.condicionesBano.isNotEmpty()) {
                        AssistChip(onClick = {}, label = { Text(beach.condicionesBano.take(20) + if (beach.condicionesBano.length > 20) "..." else "") }, leadingIcon = { Icon(Icons.Default.Waves, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }, colors = AssistChipDefaults.assistChipColors(labelColor = onSurfaceColor))
                    }
                    if (beach.condicionesEntorno.isNotEmpty()) {
                        AssistChip(onClick = {}, label = { Text(beach.condicionesEntorno.take(20) + if (beach.condicionesEntorno.length > 20) "..." else "") }, leadingIcon = { Icon(Icons.Default.Terrain, contentDescription = null, tint = MaterialTheme.colorScheme.secondary) }, colors = AssistChipDefaults.assistChipColors(labelColor = onSurfaceColor))
                    }
                    if (beach.condicionesAcceso.isNotEmpty()) {
                        AssistChip(onClick = {}, label = { Text(beach.condicionesAcceso.take(20) + if (beach.condicionesAcceso.length > 20) "..." else "") }, leadingIcon = { Icon(Icons.Default.DirectionsWalk, contentDescription = null, tint = MaterialTheme.colorScheme.secondary) }, colors = AssistChipDefaults.assistChipColors(labelColor = onSurfaceColor))
                    }
                }
            }
        }
    }
}

@Composable
fun LifeguardCard(
    liveBeach: InfoPlayasBeach?,
    cardBackgroundColor: Color,
    onSurfaceColor: Color,
    isDarkTheme: Boolean
) {
    val lifeguardList = liveBeach?.lifeguard
    val hasLifeguard = !lifeguardList.isNullOrEmpty()

    Card(
        modifier = Modifier.fillMaxWidth().animateContentSize(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = cardBackgroundColor),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            Color.LightGray.copy(alpha = 0.25f)
        )
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Security,
                    contentDescription = "Socorrismo",
                    tint = if (hasLifeguard) Color(0xFF388E3C) else Color(0xFFD32F2F),
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Personal de Socorrismo",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = onSurfaceColor
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (!hasLifeguard) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.Start
                ) {
                    Text(
                        text = "SIN SOCORRISTA",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 20.sp,
                        color = Color(0xFFD32F2F)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "No se dispone de información de socorrismo activo o el servicio no está disponible en esta playa.",
                        fontSize = 13.sp,
                        color = if (isDarkTheme) Color.LightGray else Color.Gray,
                        lineHeight = 16.sp
                    )
                }
            } else {
                lifeguardList!!.forEachIndexed { index, lifeguard ->
                    if (index > 0) {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 12.dp),
                            color = Color.LightGray.copy(alpha = 0.15f)
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (!lifeguard.company.isNullOrBlank()) {
                            Row(verticalAlignment = Alignment.Top) {
                                Text(
                                    text = "Empresa: ",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = onSurfaceColor
                                )
                                Text(
                                    text = lifeguard.company,
                                    fontSize = 13.sp,
                                    color = if (isDarkTheme) Color.LightGray else Color.DarkGray
                                )
                            }
                        }

                        if (!lifeguard.period.isNullOrBlank()) {
                            Row(verticalAlignment = Alignment.Top) {
                                Text(
                                    text = "Periodo: ",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = onSurfaceColor
                                )
                                Text(
                                    text = lifeguard.period,
                                    fontSize = 13.sp,
                                    color = if (isDarkTheme) Color.LightGray else Color.DarkGray
                                )
                            }
                        }

                        val initH = formatLifeguardTime(lifeguard.initHour)
                        val endH = formatLifeguardTime(lifeguard.endHour)
                        if (initH.isNotEmpty() || endH.isNotEmpty()) {
                            Row(verticalAlignment = Alignment.Top) {
                                Text(
                                    text = "Horario: ",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = onSurfaceColor
                                )
                                Text(
                                    text = "$initH - $endH",
                                    fontSize = 13.sp,
                                    color = if (isDarkTheme) Color.LightGray else Color.DarkGray
                                )
                            }
                        }

                        val initD = formatLifeguardDate(lifeguard.initDate)
                        val endD = formatLifeguardDate(lifeguard.endDate)
                        if (initD.isNotEmpty() || endD.isNotEmpty()) {
                            Row(verticalAlignment = Alignment.Top) {
                                Text(
                                    text = "Vigencia: ",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = onSurfaceColor
                                )
                                Text(
                                    text = "Del $initD al $endD",
                                    fontSize = 13.sp,
                                    color = if (isDarkTheme) Color.LightGray else Color.DarkGray
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatLifeguardTime(isoStr: String?): String {
    if (isoStr == null) return ""
    val tIndex = isoStr.indexOf('T')
    if (tIndex != -1 && isoStr.length > tIndex + 6) {
        return isoStr.substring(tIndex + 1, tIndex + 6)
    }
    return isoStr
}

private fun formatLifeguardDate(isoStr: String?): String {
    if (isoStr == null) return ""
    val tIndex = isoStr.indexOf('T')
    val datePart = if (tIndex != -1) isoStr.substring(0, tIndex) else isoStr
    val parts = datePart.split("-")
    if (parts.size == 3) {
        return "${parts[2]}/${parts[1]}/${parts[0]}"
    }
    return datePart
}

@Composable
fun UvBadgeMini(uvValue: Double) {
    val (color, text) = when {
        uvValue < 3 -> Color(0xFF388E3C) to "Bajo"
        uvValue < 6 -> Color(0xFFFBC02D) to "Moderado"
        uvValue < 8 -> Color(0xFFF57C00) to "Alto"
        uvValue < 11 -> Color(0xFFD32F2F) to "Muy Alto"
        else -> Color(0xFF7B1FA2) to "Extremo"
    }
    Row(
        modifier = Modifier
            .background(color.copy(alpha = 0.12f), RoundedCornerShape(6.dp))
            .border(0.5.dp, color.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.WbSunny,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(11.dp)
        )
        Spacer(modifier = Modifier.width(3.dp))
        Text(
            text = "UV ${uvValue.toInt()} $text",
            color = color,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp
        )
    }
}

fun getCardinalDirection(angle: Double): String {
    val directions = arrayOf("N", "NNE", "NE", "ENE", "E", "ESE", "SE", "SSE", "S", "SSW", "SW", "WSW", "W", "WNW", "NW", "NNW")
    var a = angle + 11.25
    if (a < 0) a += 360.0
    if (a >= 360) a -= 360.0
    val index = (a / 22.5).toInt()
    return directions.getOrElse(index) { "N" }
}

@Composable
fun BeachAirQualityCompact(
    airQuality: com.example.data.AirQualityData,
    isDarkTheme: Boolean,
    cardBackgroundColor: Color,
    onSurfaceColor: Color
) {
    val aqiLevel = airQuality.canaryAqiLevel
    val levelColor = Color(aqiLevel.color)
    val isCalimaActive = airQuality.calimaSeverity != com.example.data.CalimaSeverity.NONE

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = cardBackgroundColor),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(androidx.compose.foundation.shape.CircleShape)
                        .background(levelColor.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Air,
                        contentDescription = "Calidad del Aire",
                        tint = levelColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column {
                    Text(
                        text = "Calidad del Aire",
                        fontSize = 11.sp,
                        color = if (isDarkTheme) Color.LightGray else Color.Gray,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (isCalimaActive) "Presencia de Calima" else "Índice Oficial ICA",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = onSurfaceColor
                    )
                }
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(levelColor)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = aqiLevel.title,
                    color = if (aqiLevel == com.example.data.CanaryAqiLevel.REGULAR) Color(0xFF212121) else Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
