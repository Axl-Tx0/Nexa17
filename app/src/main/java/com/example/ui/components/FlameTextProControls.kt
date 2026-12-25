package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.FlameColorPreset
import com.example.domain.model.FlameHexCodec
import com.example.domain.model.SubtitleStyle
import com.example.engine.render.FlamePaletteResolver
import com.example.ui.theme.NexaBrightCyan
import com.example.ui.theme.NexaElectricBlue
import com.example.ui.theme.NexaIceGray
import com.example.ui.theme.NexaPureWhite
import com.example.ui.theme.NexaSurfaceBorder
import com.example.ui.theme.NexaSurfaceElevated
import com.example.ui.theme.NexaVoidBlack

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FlameTextProControlPanel(
    style: SubtitleStyle,
    onUpdateStyle: ((SubtitleStyle) -> SubtitleStyle) -> Unit,
    modifier: Modifier = Modifier
) {
    val isFlameActive = style.isFlameProActive

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isFlameActive) Color(0xFF071429) else NexaSurfaceElevated.copy(alpha = 0.55f),
        border = BorderStroke(
            width = if (isFlameActive) 1.5.dp else 1.dp,
            color = if (isFlameActive) NexaBrightCyan.copy(alpha = 0.65f) else NexaSurfaceBorder
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("flame_text_pro_panel")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header + Independent Toggle
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isFlameActive) NexaElectricBlue.copy(alpha = 0.28f) else NexaVoidBlack
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocalFireDepartment,
                            contentDescription = "Flame Text Pro",
                            tint = if (isFlameActive) NexaBrightCyan else NexaIceGray,
                            modifier = Modifier
                                .padding(8.dp)
                                .size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "FLAME TEXT PRO",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = NexaPureWhite
                        )
                        Text(
                            text = if (isFlameActive) {
                                "Fuego procedural activo sobre cada letra"
                            } else {
                                "Activa llamas animadas con color independiente"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isFlameActive) NexaBrightCyan else NexaIceGray
                        )
                    }
                }
                Switch(
                    checked = isFlameActive,
                    onCheckedChange = { enabled ->
                        onUpdateStyle { current ->
                            if (enabled) {
                                current.copy(
                                    flameEnabled = true,
                                    uppercase = true,
                                    cinematicLyrics = current.cinematicLyrics.copy(enabled = false),
                                    invertedBold = current.invertedBold.copy(enabled = false)
                                )
                            } else {
                                current.copy(
                                    flameEnabled = false,
                                    preset = if (current.preset == com.example.domain.model.SubtitlePreset.FLAME_TEXT_PRO) {
                                        com.example.domain.model.SubtitlePreset.KARAOKE
                                    } else {
                                        current.preset
                                    },
                                    animation = if (current.animation == com.example.domain.model.SubtitleAnimation.FLAME_PRO) {
                                        com.example.domain.model.SubtitleAnimation.GLOW
                                    } else {
                                        current.animation
                                    }
                                )
                            }
                        }
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = NexaPureWhite,
                        checkedTrackColor = NexaElectricBlue
                    ),
                    modifier = Modifier.testTag("flame_text_pro_toggle")
                )
            }

            if (isFlameActive) {
                Spacer(modifier = Modifier.height(14.dp))

                // Independent Flame Color Selector (ONLY modifies the fire layer!)
                Text(
                    text = "Color exclusivo de las llamas",
                    style = MaterialTheme.typography.labelLarge,
                    color = NexaPureWhite
                )
                Text(
                    text = "Modifica solo el fuego conservando la tipografía, movimiento y textura",
                    style = MaterialTheme.typography.labelSmall,
                    color = NexaIceGray
                )
                Spacer(modifier = Modifier.height(10.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FlameColorPreset.entries.forEach { colorPreset ->
                        val selected = style.flameColorPreset == colorPreset
                        FlameColorChip(
                            preset = colorPreset,
                            customHexArgb = style.flameCustomHexArgb,
                            selected = selected,
                            onClick = {
                                onUpdateStyle { it.copy(flameColorPreset = colorPreset) }
                            }
                        )
                    }
                }

                // Custom HEX & Rainbow Spectrum Picker when CUSTOM_HEX is active
                if (style.flameColorPreset == FlameColorPreset.CUSTOM_HEX) {
                    Spacer(modifier = Modifier.height(12.dp))
                    FlameCustomHexSelector(
                        currentArgb = style.flameCustomHexArgb,
                        onColorChanged = { newArgb ->
                            onUpdateStyle {
                                it.copy(
                                    flameColorPreset = FlameColorPreset.CUSTOM_HEX,
                                    flameCustomHexArgb = newArgb
                                )
                            }
                        }
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Flame Intensity Slider
                FlameSliderRow(
                    label = "Intensidad de llamas",
                    valueLabel = "${(style.flameIntensity * 100f).toInt()}%",
                    value = style.flameIntensity.coerceIn(0.25f, 1.80f),
                    valueRange = 0.25f..1.80f,
                    testTagName = "flame_intensity_slider",
                    onValueChange = { intensity ->
                        onUpdateStyle { it.copy(flameIntensity = intensity) }
                    }
                )

                Spacer(modifier = Modifier.height(4.dp))

                // Flame Speed Slider
                FlameSliderRow(
                    label = "Velocidad de llamas",
                    valueLabel = String.format("%.1fx", style.flameSpeed),
                    value = style.flameSpeed.coerceIn(0.30f, 2.20f),
                    valueRange = 0.30f..2.20f,
                    testTagName = "flame_speed_slider",
                    onValueChange = { speed ->
                        onUpdateStyle { it.copy(flameSpeed = speed) }
                    }
                )
            }
        }
    }
}

@Composable
private fun FlameColorChip(
    preset: FlameColorPreset,
    customHexArgb: Long,
    selected: Boolean,
    onClick: () -> Unit
) {
    val rainbowBrush = remember {
        Brush.sweepGradient(
            listOf(
                Color(0xFF1E88FF),
                Color(0xFFA855F7),
                Color(0xFFFF2E93),
                Color(0xFFFF7A00),
                Color(0xFFFFD600),
                Color(0xFF00E676),
                Color(0xFF38BDF8),
                Color(0xFF1E88FF)
            )
        )
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) NexaElectricBlue.copy(alpha = 0.26f) else NexaVoidBlack.copy(alpha = 0.72f),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) NexaBrightCyan else NexaSurfaceBorder
        ),
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag("flame_color_${preset.name}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            when (preset) {
                FlameColorPreset.MULTICOLOR -> {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(rainbowBrush)
                            .border(1.dp, NexaPureWhite.copy(alpha = 0.6f), CircleShape)
                    )
                }
                FlameColorPreset.CUSTOM_HEX -> {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(Color(customHexArgb))
                            .border(1.dp, NexaPureWhite.copy(alpha = 0.8f), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tag,
                            contentDescription = null,
                            tint = Color.Black.copy(alpha = 0.7f),
                            modifier = Modifier.size(10.dp)
                        )
                    }
                }
                else -> {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(Color(preset.previewArgb))
                            .border(
                                width = 1.dp,
                                color = if (preset == FlameColorPreset.WHITE) NexaSurfaceBorder else NexaPureWhite.copy(alpha = 0.45f),
                                shape = CircleShape
                            )
                    )
                }
            }
            Text(
                text = preset.label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) NexaPureWhite else NexaIceGray
            )
        }
    }
}

@Composable
private fun FlameCustomHexSelector(
    currentArgb: Long,
    onColorChanged: (Long) -> Unit
) {
    var hexInput by remember { mutableStateOf(FlameHexCodec.formatArgbToHex(currentArgb)) }
    val parsed = FlameHexCodec.parseHexToArgb(hexInput)
    val isInvalid = hexInput.isNotBlank() && parsed == null

    LaunchedEffect(currentArgb) {
        val formatted = FlameHexCodec.formatArgbToHex(currentArgb)
        if (FlameHexCodec.parseHexToArgb(hexInput) != currentArgb) {
            hexInput = formatted
        }
    }

    val hsv = remember(currentArgb) {
        val r = ((currentArgb ushr 16) and 0xFFL).toInt()
        val g = ((currentArgb ushr 8) and 0xFFL).toInt()
        val b = (currentArgb and 0xFFL).toInt()
        FlamePaletteResolver.rgbToHsv(r, g, b)
    }

    val spectrumColors = remember {
        listOf(
            Color(0xFFFF0000),
            Color(0xFFFF9900),
            Color(0xFFFFFF00),
            Color(0xFF00FF44),
            Color(0xFF00E5FF),
            Color(0xFF0066FF),
            Color(0xFF8B00FF),
            Color(0xFFFF00B8),
            Color(0xFFFF0000)
        )
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = NexaVoidBlack.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, NexaSurfaceBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("flame_custom_hex_box")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = "Selector personalizado HEX",
                style = MaterialTheme.typography.labelMedium,
                color = NexaBrightCyan,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))

            // Interactive Hue Spectrum Bar for instant tactile color selection
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                            val rgbInt = FlamePaletteResolver.hsvToRgb(frac * 360f, 0.94f, 1f)
                            val argbLong = rgbInt.toLong() and 0xFFFFFFFFL
                            hexInput = FlameHexCodec.formatArgbToHex(argbLong)
                            onColorChanged(argbLong)
                        }
                    }
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures { change, _ ->
                            change.consume()
                            val frac = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                            val rgbInt = FlamePaletteResolver.hsvToRgb(frac * 360f, 0.94f, 1f)
                            val argbLong = rgbInt.toLong() and 0xFFFFFFFFL
                            hexInput = FlameHexCodec.formatArgbToHex(argbLong)
                            onColorChanged(argbLong)
                        }
                    }
                    .testTag("flame_hue_spectrum_bar")
            ) {
                drawRoundRect(
                    brush = Brush.horizontalGradient(spectrumColors),
                    cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                )
                val thumbX = ((hsv[0] / 360f).coerceIn(0f, 1f)) * size.width
                drawCircle(
                    color = Color.White,
                    radius = 10.dp.toPx(),
                    center = Offset(thumbX, size.height / 2f),
                    style = Stroke(width = 2.5.dp.toPx())
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(currentArgb))
                        .border(1.5.dp, NexaPureWhite.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                )

                OutlinedTextField(
                    value = hexInput,
                    onValueChange = { raw ->
                        val filtered = raw.uppercase().filter { it == '#' || it in '0'..'9' || it in 'A'..'F' }.take(7)
                        val normalized = if (filtered.isNotEmpty() && !filtered.startsWith("#")) "#$filtered".take(7) else filtered
                        hexInput = normalized
                        FlameHexCodec.parseHexToArgb(normalized)?.let { validArgb ->
                            onColorChanged(validArgb)
                        }
                    },
                    label = { Text("Código HEX (#RRGGBB)") },
                    placeholder = { Text("#00B4FF", color = NexaIceGray.copy(alpha = 0.5f)) },
                    singleLine = true,
                    isError = isInvalid,
                    supportingText = if (isInvalid) {
                        { Text("Usa formato #RRGGBB (ej. #00E5FF o #FF3B00)") }
                    } else {
                        null
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NexaBrightCyan,
                        unfocusedBorderColor = NexaSurfaceBorder,
                        focusedTextColor = NexaPureWhite,
                        unfocusedTextColor = NexaPureWhite,
                        cursorColor = NexaBrightCyan,
                        focusedLabelColor = NexaBrightCyan,
                        unfocusedLabelColor = NexaIceGray
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("flame_hex_input")
                )
            }
        }
    }
}

@Composable
private fun FlameSliderRow(
    label: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    testTagName: String,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = NexaIceGray)
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = NexaBrightCyan
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = NexaBrightCyan,
                activeTrackColor = NexaElectricBlue,
                inactiveTrackColor = NexaSurfaceBorder
            ),
            modifier = Modifier.testTag(testTagName)
        )
    }
}
