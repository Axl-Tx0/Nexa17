package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CropLandscape
import androidx.compose.material.icons.filled.CropPortrait
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.AppSettings
import com.example.domain.model.AspectRatioFormat
import com.example.domain.model.ExportQuality
import com.example.domain.model.SubtitlePreset
import com.example.domain.model.dimensionsFor
import com.example.ui.components.NexaCard
import com.example.ui.components.NexaPrimaryButton
import com.example.ui.components.NexaTopBar
import com.example.ui.components.SectionHeader
import com.example.ui.theme.NexaBrightCyan
import com.example.ui.theme.NexaDeepBlack
import com.example.ui.theme.NexaElectricBlue
import com.example.ui.theme.NexaIceGray
import com.example.ui.theme.NexaPureWhite
import com.example.ui.theme.NexaSurfaceBorder
import com.example.ui.theme.NexaSurfaceDark
import com.example.ui.theme.NexaSurfaceElevated
import com.example.ui.theme.NexaVoidBlack

@Composable
fun NewProjectScreen(
    defaults: AppSettings,
    onBack: () -> Unit,
    onCreateProject: (
        name: String,
        aspectRatio: AspectRatioFormat,
        preset: SubtitlePreset,
        quality: ExportQuality
    ) -> Unit
) {
    var projectName by remember { mutableStateOf("") }
    var selectedAspect by remember { mutableStateOf(defaults.defaultAspectRatio) }
    var selectedPreset by remember { mutableStateOf(SubtitlePreset.KARAOKE) }
    var selectedQuality by remember { mutableStateOf(defaults.defaultQuality) }

    Box(modifier = Modifier.fillMaxSize()) {
        NewProjectAtmosphericBackground(modifier = Modifier.fillMaxSize())

        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                NexaTopBar(
                    title = "Nuevo proyecto",
                    subtitle = "Configuración inicial del video musical",
                    onBack = onBack
                )
            }
        ) { innerPadding ->
            LazyColumn(
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = innerPadding.calculateTopPadding() + 12.dp,
                    bottom = innerPadding.calculateBottomPadding() + 28.dp
                ),
                verticalArrangement = Arrangement.spacedBy(18.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("new_project_screen")
            ) {
            item {
                NexaCard {
                    SectionHeader(
                        title = "Nombre del proyecto (opcional)",
                        subtitle = "Si lo dejas vacío, se pondrá automáticamente al editar"
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = projectName,
                        onValueChange = { projectName = it },
                        placeholder = { Text("Ej. Mi Nuevo Single (o déjalo vacío)", color = NexaIceGray.copy(alpha = 0.6f)) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NexaBrightCyan,
                            unfocusedBorderColor = NexaSurfaceBorder,
                            focusedTextColor = NexaPureWhite,
                            unfocusedTextColor = NexaPureWhite,
                            cursorColor = NexaBrightCyan
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("new_project_name_input")
                    )
                }
            }

            item {
                NexaCard {
                    SectionHeader(
                        title = "Formato de video",
                        subtitle = "Selecciona la relación de aspecto del proyecto"
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        AspectRatioFormat.entries.forEach { format ->
                            val selected = format == selectedAspect
                            val icon = when (format) {
                                AspectRatioFormat.VERTICAL_9_16 -> Icons.Default.CropPortrait
                                AspectRatioFormat.HORIZONTAL_16_9 -> Icons.Default.CropLandscape
                                AspectRatioFormat.SQUARE_1_1 -> Icons.Default.CropSquare
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) NexaElectricBlue.copy(alpha = 0.22f) else NexaSurfaceElevated,
                                border = BorderStroke(
                                    if (selected) 1.5.dp else 1.dp,
                                    if (selected) NexaBrightCyan else NexaSurfaceBorder
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { selectedAspect = format }
                                    .testTag("new_project_aspect_${format.name}")
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = format.label,
                                        tint = if (selected) NexaBrightCyan else NexaIceGray
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = format.ratioLabel,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = NexaPureWhite,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = format.label,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = NexaIceGray
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                NexaCard {
                    SectionHeader(
                        title = "Estilo inicial de letras",
                        subtitle = "Podrás personalizar tipografía, colores y animaciones después"
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SubtitlePreset.entries.forEach { preset ->
                            val selected = preset == selectedPreset
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) NexaElectricBlue.copy(alpha = 0.18f) else NexaSurfaceElevated,
                                border = BorderStroke(
                                    if (selected) 1.5.dp else 1.dp,
                                    if (selected) NexaBrightCyan else NexaSurfaceBorder
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { selectedPreset = preset }
                                    .testTag("new_project_preset_${preset.name}")
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        text = preset.label,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (selected) NexaBrightCyan else NexaPureWhite,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = preset.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = NexaIceGray
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                NexaCard {
                    SectionHeader(
                        title = "Calidad objetivo de exportación",
                        subtitle = "Códec H.264 + audio AAC (.mp4)"
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ExportQuality.entries.forEach { quality ->
                            val selected = quality == selectedQuality
                            val (w, h) = selectedAspect.dimensionsFor(quality)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) NexaElectricBlue.copy(alpha = 0.22f) else NexaSurfaceElevated,
                                border = BorderStroke(
                                    if (selected) 1.5.dp else 1.dp,
                                    if (selected) NexaBrightCyan else NexaSurfaceBorder
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { selectedQuality = quality }
                                    .testTag("new_project_quality_${quality.name}")
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(14.dp)
                                ) {
                                    Text(
                                        text = quality.label,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = NexaPureWhite,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${w}×${h} px",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NexaBrightCyan
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                NexaPrimaryButton(
                    text = "CONTINUAR A IMPORTACIÓN",
                    icon = Icons.AutoMirrored.Filled.ArrowForward,
                    onClick = {
                        onCreateProject(projectName.trim(), selectedAspect, selectedPreset, selectedQuality)
                    },
                    testTagName = "create_project_confirm_button",
                    modifier = Modifier.fillMaxWidth()
                )
            }
            }
        }
    }
}

@Composable
private fun NewProjectAtmosphericBackground(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        // Base deep black-to-navy studio gradient matching the reference mood
        drawRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to NexaVoidBlack,
                    0.30f to NexaDeepBlack,
                    0.68f to NexaDeepBlack,
                    1.0f to NexaVoidBlack
                )
            )
        )

        // Subtle electric-blue radial glow behind the upper workflow zone
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    NexaElectricBlue.copy(alpha = 0.22f),
                    NexaElectricBlue.copy(alpha = 0.06f),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.14f, size.height * 0.24f),
                radius = size.width * 0.85f
            ),
            radius = size.width * 0.85f,
            center = Offset(size.width * 0.14f, size.height * 0.24f)
        )

        // Soft cyan atmospheric accent on the mid-right
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    NexaBrightCyan.copy(alpha = 0.14f),
                    NexaBrightCyan.copy(alpha = 0.03f),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.90f, size.height * 0.56f),
                radius = size.width * 0.78f
            ),
            radius = size.width * 0.78f,
            center = Offset(size.width * 0.90f, size.height * 0.56f)
        )

        // Deep blue lower horizon glow framing the primary CTA button
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    NexaElectricBlue.copy(alpha = 0.18f),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.50f, size.height * 0.96f),
                radius = size.width * 0.92f
            ),
            radius = size.width * 0.92f,
            center = Offset(size.width * 0.50f, size.height * 0.96f)
        )
    }
}
