package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@Composable
fun AemetThresholdsModal(
    isDarkTheme: Boolean = true,
    onDismiss: () -> Unit
) {
    var selectedCategory by remember { mutableStateOf(0) }
    val categories = listOf("Niveles y Conducta", "Lluvia y Viento", "Costeros y Calima", "Temperaturas")

    val backgroundColor = if (isDarkTheme) Color(0xFF131722) else Color(0xFFF8FAFC)
    val surfaceColor = if (isDarkTheme) Color(0xFF1E293B) else Color.White
    val surfaceBorderColor = if (isDarkTheme) Color(0xFF334155) else Color(0xFFE2E8F0)
    val textPrimaryColor = if (isDarkTheme) Color.White else Color(0xFF0F172A)
    val textSecondaryColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
    val textBodyColor = if (isDarkTheme) Color(0xFFE2E8F0) else Color(0xFF334155)
    val chipUnselectedBg = if (isDarkTheme) Color(0xFF1E293B) else Color(0xFFE8EEF5)
    val chipUnselectedFg = if (isDarkTheme) Color(0xFFCBD5E1) else Color(0xFF334155)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.88f)
                .clip(RoundedCornerShape(24.dp)),
            color = backgroundColor,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFF0284C7).copy(alpha = if (isDarkTheme) 0.25f else 0.15f),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    tint = Color(0xFF0284C7),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = "Guía Oficial de Umbrales AEMET",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = textPrimaryColor
                            )
                            Text(
                                text = "Plan Meteoalerta • Comunidad Autónoma de Canarias",
                                fontSize = 11.sp,
                                color = textSecondaryColor
                            )
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Cerrar",
                            tint = textPrimaryColor
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Selector de Categoría (Chips)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.forEachIndexed { index, title ->
                        val isSelected = selectedCategory == index
                        Surface(
                            onClick = { selectedCategory = index },
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSelected) Color(0xFF0284C7) else chipUnselectedBg,
                            border = if (!isSelected) BorderStroke(1.dp, surfaceBorderColor) else null,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = title,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) Color.White else chipUnselectedFg,
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Scrollable Content
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (selectedCategory) {
                        0 -> NivelesConductaSection(surfaceColor, surfaceBorderColor, textPrimaryColor, textBodyColor)
                        1 -> LluviaVientoSection(surfaceColor, surfaceBorderColor, textPrimaryColor, textSecondaryColor)
                        2 -> CosterosCalimaSection(surfaceColor, surfaceBorderColor, textPrimaryColor, textSecondaryColor)
                        3 -> TemperaturasSection(surfaceColor, surfaceBorderColor, textPrimaryColor, textSecondaryColor)
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Nota Oficial Footer
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = surfaceColor,
                        border = BorderStroke(1.dp, surfaceBorderColor),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "ℹ️ Criterio Oficial AEMET (Meteoalerta)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0284C7)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Los avisos de AEMET advierten de fenómenos meteorológicos adversos con hasta 72 horas de antelación. En Canarias, debido a la orografía volcánica, existen umbrales específicos diferenciados por cumbres, norte, y sur/este/oeste.",
                                fontSize = 11.sp,
                                color = textSecondaryColor,
                                lineHeight = 15.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NivelesConductaSection(
    surfaceColor: Color,
    surfaceBorderColor: Color,
    textPrimaryColor: Color,
    textBodyColor: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        NivelCard(
            nivel = "VERDE - Sin Riesgo",
            color = Color(0xFF10B981),
            descripcion = "No existe riesgo meteorológico para la población en general.",
            conducta = "Vida y actividades habituales al aire libre sin precauciones especiales.",
            icono = "🟢",
            surfaceColor = surfaceColor,
            textBodyColor = textBodyColor
        )
        NivelCard(
            nivel = "AMARILLO - Riesgo",
            color = Color(0xFFD97706),
            descripcion = "No existe riesgo para la población en general, aunque sí para alguna actividad concreta o zonas muy expuestas.",
            conducta = "ESTÉ ATENTO. Manténgase informado de la predicción meteorológica más actualizada.",
            icono = "🟡",
            surfaceColor = surfaceColor,
            textBodyColor = textBodyColor
        )
        NivelCard(
            nivel = "NARANJA - Riesgo Importante",
            color = Color(0xFFEA580C),
            descripcion = "Existe un riesgo meteorológico importante por fenómenos no habituales y con peligro potencial para actividades normales.",
            conducta = "ESTÉ PREPARADO. Tome precauciones y manténgase informado. Evite desplazamientos innecesarios y zonas de costa expuestas.",
            icono = "🟠",
            surfaceColor = surfaceColor,
            textBodyColor = textBodyColor
        )
        NivelCard(
            nivel = "ROJO - Riesgo Extremo",
            color = Color(0xFFDC2626),
            descripcion = "El riesgo es extremo con fenómenos de intensidad excepcional y probabilidad de daños catastróficos para la población.",
            conducta = "ACTÚE Y TOME MEDIDAS PREVENTIVAS. Siga escrupulosamente las indicaciones de Protección Civil y autoridades de emergencia.",
            icono = "🔴",
            surfaceColor = surfaceColor,
            textBodyColor = textBodyColor
        )
    }
}

@Composable
private fun NivelCard(
    nivel: String,
    color: Color,
    descripcion: String,
    conducta: String,
    icono: String,
    surfaceColor: Color,
    textBodyColor: Color
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = surfaceColor,
        border = BorderStroke(1.dp, color.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(text = icono, fontSize = 18.sp)
                Text(
                    text = nivel,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = color
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = descripcion,
                fontSize = 12.sp,
                color = textBodyColor,
                lineHeight = 16.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = color.copy(alpha = 0.12f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(8.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(text = "👉", fontSize = 12.sp)
                    Text(
                        text = conducta,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = color,
                        lineHeight = 15.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun LluviaVientoSection(
    surfaceColor: Color,
    surfaceBorderColor: Color,
    textPrimaryColor: Color,
    textSecondaryColor: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ParametroTableCard(
            titulo = "🌧️ Lluvias y Chubascos (Precipitación acumulada)",
            filas = listOf(
                UmbralFila("1 hora", "15 mm", "30 mm", "60 mm"),
                UmbralFila("12 horas (Norte y Medianías)", "40 mm", "80 mm", "120 mm"),
                UmbralFila("12 horas (Cumbres/Sur)", "60 mm", "100 mm", "180 mm")
            ),
            nota = "En el archipiélago los chubascos pueden generar crecidas súbitas en barrancos sin aviso previo en la costa.",
            surfaceColor = surfaceColor,
            surfaceBorderColor = surfaceBorderColor,
            textPrimaryColor = textPrimaryColor,
            textSecondaryColor = textSecondaryColor
        )

        ParametroTableCard(
            titulo = "💨 Rachas Máximas de Viento",
            filas = listOf(
                UmbralFila("Zonas costeras y medianías", "70 km/h", "90 km/h", "130 km/h"),
                UmbralFila("Cumbres y zonas expuestas", "80 km/h", "100 km/h", "140 km/h")
            ),
            nota = "Incluye aceleraciones por efecto túnel y vientos orográficos alisios en vertientes sureste y noroeste.",
            surfaceColor = surfaceColor,
            surfaceBorderColor = surfaceBorderColor,
            textPrimaryColor = textPrimaryColor,
            textSecondaryColor = textSecondaryColor
        )
    }
}

@Composable
private fun CosterosCalimaSection(
    surfaceColor: Color,
    surfaceBorderColor: Color,
    textPrimaryColor: Color,
    textSecondaryColor: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ParametroTableCard(
            titulo = "🌊 Fenómenos Costeros (Oleaje y Viento Marino)",
            filas = listOf(
                UmbralFila("Viento en mar abierto", "Fuerza 7 (50-61 km/h)", "Fuerza 8 (62-74 km/h)", "Fuerza 9-10 (≥75 km/h)"),
                UmbralFila("Altura de ola combinada", "Mar de fondo 4 m", "Mar de fondo 5 - 6 m", "Mar combinada ≥ 7 - 8 m")
            ),
            nota = "Precaución extrema en paseos marítimos y calas rocosas ante marejada y pleamares vivas.",
            surfaceColor = surfaceColor,
            surfaceBorderColor = surfaceBorderColor,
            textPrimaryColor = textPrimaryColor,
            textSecondaryColor = textSecondaryColor
        )

        ParametroTableCard(
            titulo = "🌫️ Polvo en Suspensión (Calima Sahariana)",
            filas = listOf(
                UmbralFila("Visibilidad horizontal", "< 3.000 metros", "< 1.500 metros", "Excepcional / Severo")
            ),
            nota = "AEMET activa avisos de calima en Canarias cuando la visibilidad desciende de 3.000 m. Se recomienda el uso de mascarilla FFP2 a personas con afecciones respiratorias.",
            surfaceColor = surfaceColor,
            surfaceBorderColor = surfaceBorderColor,
            textPrimaryColor = textPrimaryColor,
            textSecondaryColor = textSecondaryColor
        )
    }
}

@Composable
private fun TemperaturasSection(
    surfaceColor: Color,
    surfaceBorderColor: Color,
    textPrimaryColor: Color,
    textSecondaryColor: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ParametroTableCard(
            titulo = "🔥 Temperaturas Máximas",
            filas = listOf(
                UmbralFila("General archipiélago", "≥ 34 °C", "≥ 37 °C", "≥ 40 °C"),
                UmbralFila("Medianías Sur GC y Tenerife", "≥ 36 °C", "≥ 38 °C", "≥ 41 °C")
            ),
            nota = "En episodios saharianos la inversión térmica sitúa las máximas en cotas medias (entre 600 y 1.200 metros).",
            surfaceColor = surfaceColor,
            surfaceBorderColor = surfaceBorderColor,
            textPrimaryColor = textPrimaryColor,
            textSecondaryColor = textSecondaryColor
        )

        ParametroTableCard(
            titulo = "❄️ Temperaturas Mínimas / Heladas en Cumbres",
            filas = listOf(
                UmbralFila("Cumbres de Tenerife y La Palma", "< 0 °C", "< -4 °C", "< -6 °C")
            ),
            nota = "Avisos por heladas aplicables a las zonas de alta montaña de Tenerife (Parque Nacional del Teide) y La Palma (Roque de los Muchachos).",
            surfaceColor = surfaceColor,
            surfaceBorderColor = surfaceBorderColor,
            textPrimaryColor = textPrimaryColor,
            textSecondaryColor = textSecondaryColor
        )
    }
}

private data class UmbralFila(
    val parametro: String,
    val amarillo: String,
    val naranja: String,
    val rojo: String
)

@Composable
private fun ParametroTableCard(
    titulo: String,
    filas: List<UmbralFila>,
    nota: String,
    surfaceColor: Color,
    surfaceBorderColor: Color,
    textPrimaryColor: Color,
    textSecondaryColor: Color
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = surfaceColor,
        border = BorderStroke(1.dp, surfaceBorderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = titulo,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = textPrimaryColor
            )
            Spacer(modifier = Modifier.height(10.dp))

            filas.forEach { fila ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    Text(
                        text = fila.parametro,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = textSecondaryColor
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        UmbralCell("Amarillo", fila.amarillo, Color(0xFFD97706), Modifier.weight(1f))
                        UmbralCell("Naranja", fila.naranja, Color(0xFFEA580C), Modifier.weight(1f))
                        UmbralCell("Rojo", fila.rojo, Color(0xFFDC2626), Modifier.weight(1f))
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
            }

            Text(
                text = "📌 $nota",
                fontSize = 10.sp,
                color = textSecondaryColor,
                lineHeight = 14.sp
            )
        }
    }
}

@Composable
private fun UmbralCell(
    label: String,
    valor: String,
    color: Color,
    modifier: Modifier
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = color.copy(alpha = 0.12f),
        border = BorderStroke(0.5.dp, color.copy(alpha = 0.4f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = color
            )
            Text(
                text = valor,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                color = color,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                maxLines = 2
            )
        }
    }
}
