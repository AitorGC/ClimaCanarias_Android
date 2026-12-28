package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DailyForecastItem
import com.example.data.WeatherCondition

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyForecastDetailBottomSheet(
    item: DailyForecastItem,
    isCelsius: Boolean,
    isDarkTheme: Boolean,
    isAmoledTheme: Boolean = false,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    onDismissRequest: () -> Unit
) {
    val containerBg = if (isDarkTheme) {
        if (isAmoledTheme) Color.Black else Color(0xFF1E1C24)
    } else {
        Color.White
    }
    val onSurfaceColor = if (isDarkTheme) Color(0xFFE6E1E5) else Color(0xFF1C1B1F)
    val cardTonalBg = if (isDarkTheme) {
        if (isAmoledTheme) Color(0xFF121212) else Color(0xFF282631)
    } else {
        Color(0xFFF6F8FB)
    }
    val primaryCanaryYellow = Color(0xFFFFD600)

    val tempMaxLabel = if (isCelsius) "${item.maxTemp.toInt()}°" else "${(item.maxTemp * 9 / 5 + 32).toInt()}°F"
    val tempMinLabel = if (isCelsius) "${item.minTemp.toInt()}°" else "${(item.minTemp * 9 / 5 + 32).toInt()}°F"

    val conditionIconName = when (item.condition) {
        WeatherCondition.SUNNY -> "sunny"
        WeatherCondition.CLOUDY -> "cloudy"
        WeatherCondition.CALIMA -> "calima"
        WeatherCondition.RAINY -> "rainy"
        WeatherCondition.SNOWY -> "snowy"
        WeatherCondition.STORM -> "storm"
    }

    val conditionText = when (item.condition) {
        WeatherCondition.SUNNY -> "Despejado y Soleado"
        WeatherCondition.CLOUDY -> "Nuboso con Intervalos"
        WeatherCondition.CALIMA -> "Presencia de Calima"
        WeatherCondition.RAINY -> "Chubascos / Precipitación"
        WeatherCondition.SNOWY -> "Nieve en cotas altas"
        WeatherCondition.STORM -> "Riesgo de Tormenta"
    }

    val iconTint = when (item.condition) {
        WeatherCondition.SUNNY -> Color(0xFFFFD600)
        WeatherCondition.CALIMA -> if (isDarkTheme) Color(0xFFE9D8A6) else Color(0xFFEE9B00)
        WeatherCondition.RAINY -> Color(0xFF42A5F5)
        WeatherCondition.STORM -> Color(0xFF7E57C2)
        else -> if (isDarkTheme) Color.LightGray else Color.Gray
    }

    // Índice UV y color
    val uvValue = item.uvIndexMax ?: 7.0
    val uvColor = when {
        uvValue <= 2.9 -> Color(0xFF4CAF50) // Verde
        uvValue <= 5.9 -> Color(0xFFFFEB3B) // Amarillo
        uvValue <= 7.9 -> Color(0xFFFF9800) // Naranja
        uvValue <= 10.9 -> Color(0xFFF44336) // Rojo
        else -> Color(0xFF9C27B0) // Morado
    }
    val uvCategoryName = when {
        uvValue <= 2.9 -> "Bajo"
        uvValue <= 5.9 -> "Moderado"
        uvValue <= 7.9 -> "Alto"
        uvValue <= 10.9 -> "Muy Alto"
        else -> "Extremo"
    }

    // Estado para disparar la animación de entrada fluida (slide-up + fade-in)
    var isContentVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        isContentVisible = true
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = containerBg,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .size(width = 38.dp, height = 4.dp)
                    .background(
                        color = onSurfaceColor.copy(alpha = 0.25f),
                        shape = CircleShape
                    )
            )
        },
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        AnimatedVisibility(
            visible = isContentVisible,
            enter = slideInVertically(
                initialOffsetY = { fullHeight -> (fullHeight * 0.25f).toInt() },
                animationSpec = tween(durationMillis = 350, easing = FastOutSlowInEasing)
            ) + fadeIn(
                animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp)
                    .navigationBarsPadding()
                    .padding(bottom = 20.dp)
            ) {
                // Header: Día y botón de cerrar (sin texto superfluo)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = item.dateString.uppercase(),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp,
                        color = if (isDarkTheme) primaryCanaryYellow else Color(0xFF004993)
                    )

                    IconButton(
                        onClick = onDismissRequest,
                        modifier = Modifier
                            .size(36.dp)
                            .background(cardTonalBg, shape = CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Cerrar",
                            tint = onSurfaceColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Main Hero Row: Icono grande, condición y temperaturas
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(cardTonalBg)
                        .padding(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .background(
                                    color = iconTint.copy(alpha = 0.15f),
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            ClimaIcon(
                                name = conditionIconName,
                                tint = iconTint,
                                modifier = Modifier.size(34.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = conditionText,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = onSurfaceColor
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Máx $tempMaxLabel  •  Mín $tempMinLabel",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = onSurfaceColor.copy(alpha = 0.85f)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Cuadrícula 2x2 con los 4 parámetros esenciales
                // Fila 1: Tarjeta 1 (Índice UV sin badge de recomendación) + Tarjeta 2 (Viento Alisio Máximo)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Tarjeta 1: Radiación Solar e Índice UV (Sin badge de recomendación)
                    QuickDetailMetricCard(
                        modifier = Modifier.weight(1f),
                        title = "Índice UV Máx.",
                        value = String.format(java.util.Locale.US, "%.1f", uvValue),
                        secondary = uvCategoryName,
                        icon = Icons.Default.WbSunny,
                        accentColor = uvColor,
                        backgroundColor = cardTonalBg,
                        textColor = onSurfaceColor
                    )

                    // Tarjeta 2: Viento Máximo Previsto (Alisios)
                    val windSpeed = item.windSpeedMax ?: 22.0
                    QuickDetailMetricCard(
                        modifier = Modifier.weight(1f),
                        title = "Viento Máx.",
                        value = "${windSpeed.toInt()} km/h",
                        secondary = "Ráfagas / Alisio",
                        icon = Icons.Default.Air,
                        accentColor = Color(0xFF38BDF8),
                        backgroundColor = cardTonalBg,
                        textColor = onSurfaceColor
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Fila 2: Tarjeta 3 (Probabilidad de precipitación %) + Tarjeta 4 (Amanecer / Atardecer)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Tarjeta 3: Precipitación (Exclusivamente probabilidad %, sin acumulado mm)
                    val rainText = if (item.precipitationProbability > 0) {
                        "${item.precipitationProbability}%"
                    } else {
                        "0%"
                    }
                    val rainSub = when {
                        item.isRemainingDayProbability && item.precipitationProbability == 0 ->
                            "Sin lluvia hoy (resto)"
                        item.isRemainingDayProbability && item.precipitationPeakHour != null ->
                            "Resto del día · Máx. ${item.precipitationPeakHour}"
                        item.precipitationProbability > 0 && item.precipitationPeakHour != null ->
                            "Máx. previsto · ${item.precipitationPeakHour}"
                        item.precipitationProbability >= 40 -> "Lluvia probable"
                        item.precipitationProbability > 0 -> "Baja probabilidad"
                        else -> "Sin lluvia"
                    }

                    QuickDetailMetricCard(
                        modifier = Modifier.weight(1f),
                        title = "Precipitación",
                        value = rainText,
                        secondary = rainSub,
                        icon = Icons.Default.WaterDrop,
                        accentColor = Color(0xFF60A5FA),
                        backgroundColor = cardTonalBg,
                        textColor = onSurfaceColor
                    )

                    // Tarjeta 4: Salida y Puesta de Sol
                    val sunriseText = item.sunrise ?: "07:12"
                    val sunsetText = item.sunset ?: "20:35"
                    QuickDetailMetricCard(
                        modifier = Modifier.weight(1f),
                        title = "Sol y Ocaso",
                        value = "$sunriseText - $sunsetText",
                        secondary = "Amanecer • Ocaso",
                        icon = Icons.Default.WbTwilight,
                        accentColor = Color(0xFFFB923C),
                        backgroundColor = cardTonalBg,
                        textColor = onSurfaceColor
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickDetailMetricCard(
    modifier: Modifier = Modifier,
    title: String,
    value: String,
    secondary: String,
    icon: ImageVector,
    accentColor: Color,
    backgroundColor: Color,
    textColor: Color
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(backgroundColor)
            .padding(14.dp)
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .background(accentColor.copy(alpha = 0.15f), shape = CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = textColor.copy(alpha = 0.65f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = value,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = textColor
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = secondary,
                fontSize = 11.sp,
                color = textColor.copy(alpha = 0.6f)
            )
        }
    }
}
