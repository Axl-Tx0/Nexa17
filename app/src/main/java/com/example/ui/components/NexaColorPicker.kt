package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Colorize
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.domain.model.FlameHexCodec
import com.example.engine.render.FlamePaletteResolver
import com.example.ui.theme.NexaBrightCyan
import com.example.ui.theme.NexaElectricBlue
import com.example.ui.theme.NexaIceGray
import com.example.ui.theme.NexaPureWhite
import com.example.ui.theme.NexaSurfaceBorder
import com.example.ui.theme.NexaSurfaceDark
import com.example.ui.theme.NexaSurfaceElevated
import com.example.ui.theme.NexaVoidBlack

val CURATED_STUDIO_COLOR_SWATCHES: List<Long> = listOf(
    0xFFFFFFFF, // Blanco puro
    0xFFE2E8F0, // Plata suave
    0xFFB2ECFF, // Hielo neón
    0xFF00F0FF, // Cian eléctrico
    0xFF38BDF8, // Celeste
    0xFF1F75FF, // Azul eléctrico
    0xFF4F46E5, // Índigo intenso
    0xFFA855F7, // Violeta
    0xFFD946EF, // Fucsia neón
    0xFFFF2E93, // Rosa vibrante
    0xFFFFB6E6, // Rosa pastel
    0xFFFF4D6D, // Coral rojo
    0xFFFF2436, // Rojo fuego
    0xFFFF6B00, // Naranja vivo
    0xFFF59E0B, // Ámbar dorado
    0xFFFACC15, // Amarillo oro
    0xFFFDE047, // Amarillo neón
    0xFFA3E635, // Lima brillante
    0xFF00E676, // Verde neón
    0xFF86EFAC, // Menta suave
    0xFF14B8A6, // Turquesa
    0xFFDDD6FE, // Lavanda claro
    0xFF334155, // Gris pizarra
    0xFF000000  // Negro profundo
)

@Composable
fun NexaColorSelectorRow(
    title: String,
    selectedArgb: Long,
    onColorSelected: (Long) -> Unit,
    testTagPrefix: String,
    modifier: Modifier = Modifier,
    swatches: List<Long> = CURATED_STUDIO_COLOR_SWATCHES,
    allowAlpha: Boolean = false
) {
    var showCustomDialog by remember { mutableStateOf(false) }

    val hexLabel = remember(selectedArgb) { FlameHexCodec.formatArgbToHex(selectedArgb) }
    val isCustomActive = remember(selectedArgb, swatches) {
        val masked = selectedArgb or 0xFF000000L
        swatches.none { (it or 0xFF000000L) == masked }
    }

    val rainbowRing = remember {
        Brush.sweepGradient(
            listOf(
                Color(0xFFFF2436),
                Color(0xFFFF7A00),
                Color(0xFFFACC15),
                Color(0xFF00E676),
                Color(0xFF00E5FF),
                Color(0xFF1F75FF),
                Color(0xFFA855F7),
                Color(0xFFFF2E93),
                Color(0xFFFF2436)
            )
        )
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(title, style = MaterialTheme.typography.labelLarge, color = NexaPureWhite)
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = NexaSurfaceElevated,
                    border = BorderStroke(1.dp, NexaSurfaceBorder)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(Color(selectedArgb))
                                .border(0.75.dp, NexaPureWhite.copy(alpha = 0.6f), CircleShape)
                        )
                        Text(
                            text = hexLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = NexaIceGray
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isCustomActive) NexaElectricBlue.copy(alpha = 0.25f) else NexaSurfaceElevated,
                border = BorderStroke(
                    1.dp,
                    if (isCustomActive) NexaBrightCyan else NexaSurfaceBorder
                ),
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { showCustomDialog = true }
                    .testTag("${testTagPrefix}_custom_picker_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Palette,
                        contentDescription = "Elegir cualquier color",
                        tint = NexaBrightCyan,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Elegir color",
                        style = MaterialTheme.typography.labelSmall,
                        color = NexaBrightCyan,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            item(key = "custom_wheel") {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(rainbowRing)
                        .padding(3.dp)
                        .clip(CircleShape)
                        .background(if (isCustomActive) Color(selectedArgb) else NexaVoidBlack)
                        .clickable { showCustomDialog = true }
                        .testTag("${testTagPrefix}_wheel_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Colorize,
                        contentDescription = "Selector libre de color",
                        tint = NexaPureWhite,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            items(swatches, key = { it }) { argb ->
                val targetArgb = if (allowAlpha) {
                    val alphaBits = (selectedArgb and 0xFF000000L).takeIf { it != 0L } ?: 0xCC000000L
                    (alphaBits) or (argb and 0x00FFFFFFL)
                } else {
                    argb
                }
                val selected = (selectedArgb and 0x00FFFFFFL) == (argb and 0x00FFFFFFL)
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(argb))
                        .border(
                            width = if (selected) 2.5.dp else 1.dp,
                            color = if (selected) NexaBrightCyan else NexaSurfaceBorder,
                            shape = CircleShape
                        )
                        .clickable { onColorSelected(targetArgb) }
                        .testTag("${testTagPrefix}_${argb.toString(16)}")
                )
            }
        }
    }

    if (showCustomDialog) {
        NexaCustomColorPickerDialog(
            title = title,
            initialArgb = selectedArgb,
            allowAlpha = allowAlpha,
            onDismiss = { showCustomDialog = false },
            onConfirm = { newArgb ->
                onColorSelected(newArgb)
                showCustomDialog = false
            }
        )
    }
}

@Composable
fun NexaCustomColorPickerDialog(
    title: String,
    initialArgb: Long,
    allowAlpha: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    val initAlpha = (((initialArgb ushr 24) and 0xFFL).toInt() / 255f).coerceIn(0.15f, 1f)
    val initHsv = remember(initialArgb) {
        val r = ((initialArgb ushr 16) and 0xFFL).toInt()
        val g = ((initialArgb ushr 8) and 0xFFL).toInt()
        val b = (initialArgb and 0xFFL).toInt()
        FlamePaletteResolver.rgbToHsv(r, g, b)
    }

    var hue by remember { mutableFloatStateOf(initHsv[0].coerceIn(0f, 360f)) }
    var sat by remember { mutableFloatStateOf(initHsv[1].coerceIn(0f, 1f)) }
    var value by remember { mutableFloatStateOf(initHsv[2].coerceIn(0f, 1f)) }
    var alphaFrac by remember { mutableFloatStateOf(if (allowAlpha) initAlpha else 1f) }
    var hexText by remember { mutableStateOf(FlameHexCodec.formatArgbToHex(initialArgb)) }

    fun currentColorArgb(): Long {
        val rgb = FlamePaletteResolver.hsvToRgb(hue, sat, value).toLong() and 0x00FFFFFFL
        val a = if (allowAlpha) (alphaFrac * 255f).toInt().coerceIn(25, 255).toLong() else 0xFFL
        return (a shl 24) or rgb
    }

    val liveArgb = currentColorArgb()
    LaunchedEffect(hue, sat, value) {
        val formatted = FlameHexCodec.formatArgbToHex(currentColorArgb())
        if (FlameHexCodec.parseHexToArgb(hexText)?.and(0x00FFFFFFL) != (currentColorArgb() and 0x00FFFFFFL)) {
            hexText = formatted
        }
    }

    val parsedHex = FlameHexCodec.parseHexToArgb(hexText)
    val isHexInvalid = hexText.isNotBlank() && parsedHex == null

    val spectrumColors = remember {
        listOf(
            Color(0xFFFF0000),
            Color(0xFFFFFF00),
            Color(0xFF00FF00),
            Color(0xFF00FFFF),
            Color(0xFF0000FF),
            Color(0xFFFF00FF),
            Color(0xFFFF0000)
        )
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = NexaSurfaceDark,
            border = BorderStroke(1.dp, NexaSurfaceBorder),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("nexa_custom_color_dialog")
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = NexaPureWhite,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Toca o desliza para elegir cualquier tono o escribe un código HEX",
                    style = MaterialTheme.typography.bodySmall,
                    color = NexaIceGray
                )

                Spacer(modifier = Modifier.height(14.dp))

                // 2D Saturation x Value Canvas
                val pureHueColor = remember(hue) {
                    Color(FlamePaletteResolver.hsvToRgb(hue, 1f, 1f).toLong() and 0xFFFFFFFFL)
                }
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(175.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, NexaSurfaceBorder, RoundedCornerShape(14.dp))
                        .pointerInput(Unit) {
                            detectTapGestures { pos ->
                                sat = (pos.x / size.width.toFloat()).coerceIn(0f, 1f)
                                value = 1f - (pos.y / size.height.toFloat()).coerceIn(0f, 1f)
                            }
                        }
                        .pointerInput(Unit) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                sat = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                value = 1f - (change.position.y / size.height.toFloat()).coerceIn(0f, 1f)
                            }
                        }
                        .testTag("color_picker_sv_box")
                ) {
                    drawRect(brush = Brush.horizontalGradient(listOf(Color.White, pureHueColor)))
                    drawRect(brush = Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))

                    val cx = sat.coerceIn(0f, 1f) * size.width
                    val cy = (1f - value.coerceIn(0f, 1f)) * size.height
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.65f),
                        radius = 10.dp.toPx(),
                        center = Offset(cx, cy),
                        style = Stroke(width = 3.5.dp.toPx())
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 10.dp.toPx(),
                        center = Offset(cx, cy),
                        style = Stroke(width = 2.dp.toPx())
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Hue Rainbow Bar
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(28.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .pointerInput(Unit) {
                            detectTapGestures { pos ->
                                hue = ((pos.x / size.width.toFloat()).coerceIn(0f, 1f)) * 360f
                            }
                        }
                        .pointerInput(Unit) {
                            detectHorizontalDragGestures { change, _ ->
                                change.consume()
                                hue = ((change.position.x / size.width.toFloat()).coerceIn(0f, 1f)) * 360f
                            }
                        }
                        .testTag("color_picker_hue_bar")
                ) {
                    drawRoundRect(
                        brush = Brush.horizontalGradient(spectrumColors),
                        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                    )
                    val tx = (hue / 360f).coerceIn(0f, 1f) * size.width
                    drawCircle(
                        color = Color.White,
                        radius = 10.dp.toPx(),
                        center = Offset(tx, size.height / 2f),
                        style = Stroke(width = 2.5.dp.toPx())
                    )
                }

                if (allowAlpha) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Opacidad", style = MaterialTheme.typography.labelMedium, color = NexaIceGray)
                        Text("${(alphaFrac * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = NexaBrightCyan)
                    }
                    Slider(
                        value = alphaFrac,
                        onValueChange = { alphaFrac = it },
                        valueRange = 0.15f..1f,
                        colors = SliderDefaults.colors(
                            thumbColor = NexaBrightCyan,
                            activeTrackColor = NexaElectricBlue,
                            inactiveTrackColor = NexaSurfaceElevated
                        )
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(liveArgb))
                                .border(1.5.dp, NexaPureWhite.copy(alpha = 0.75f), RoundedCornerShape(12.dp))
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text("Nuevo", fontSize = 10.sp, color = NexaIceGray)
                    }

                    OutlinedTextField(
                        value = hexText,
                        onValueChange = { raw ->
                            val filtered = raw.uppercase().filter { it == '#' || it in '0'..'9' || it in 'A'..'F' }.take(7)
                            val normalized = if (filtered.isNotEmpty() && !filtered.startsWith("#")) "#$filtered".take(7) else filtered
                            hexText = normalized
                            FlameHexCodec.parseHexToArgb(normalized)?.let { valid ->
                                val r = ((valid ushr 16) and 0xFFL).toInt()
                                val g = ((valid ushr 8) and 0xFFL).toInt()
                                val b = (valid and 0xFFL).toInt()
                                val hsv = FlamePaletteResolver.rgbToHsv(r, g, b)
                                hue = hsv[0]
                                sat = hsv[1]
                                value = hsv[2]
                            }
                        },
                        label = { Text("Código HEX (#RRGGBB)") },
                        singleLine = true,
                        isError = isHexInvalid,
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
                            .testTag("color_picker_hex_input")
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancelar", color = NexaIceGray)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onConfirm(currentColorArgb()) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NexaElectricBlue,
                            contentColor = NexaPureWhite
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("color_picker_apply_button")
                    ) {
                        Text("Aplicar color", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
