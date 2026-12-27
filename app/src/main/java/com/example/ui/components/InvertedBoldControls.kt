package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.view.TextureView
import android.view.View
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.res.ResourcesCompat
import com.example.domain.model.InvertedBoldConfig
import com.example.domain.model.LyricPhrase
import com.example.domain.model.SubtitleAnimation
import com.example.domain.model.SubtitleFont
import com.example.domain.model.SubtitlePosition
import com.example.domain.model.SubtitlePreset
import com.example.domain.model.SubtitleStyle
import com.example.engine.render.InvertedBoldLayoutEngine
import com.example.engine.render.InvertedBoldPixelBlender
import com.example.engine.render.InvertedBoldRenderer
import com.example.engine.render.LyricFrameRenderer
import com.example.ui.theme.NexaBrightCyan
import com.example.ui.theme.NexaIceGray
import com.example.ui.theme.NexaPureWhite
import com.example.ui.theme.NexaSurfaceBorder
import com.example.ui.theme.NexaSurfaceElevated
import com.example.ui.theme.NexaVoidBlack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.sin

private val DEMO_INVERTED_WORDS = listOf("WHEN", "I", "HAD", "YOU", "BAD", "WRONG")

@Composable
fun InvertedBoldControlPanel(
    style: SubtitleStyle,
    onUpdateStyle: ((SubtitleStyle) -> SubtitleStyle) -> Unit,
    modifier: Modifier = Modifier
) {
    val isActive = style.isInvertedBoldActive
    val cfg = style.invertedBold

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isActive) Color(0xFF0A0F1A) else NexaSurfaceElevated.copy(alpha = 0.55f),
        border = BorderStroke(
            width = if (isActive) 1.5.dp else 1.dp,
            color = if (isActive) Color.White.copy(alpha = 0.85f) else NexaSurfaceBorder
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("inverted_bold_panel")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header + Toggle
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
                        color = if (isActive) Color.White else NexaVoidBlack
                    ) {
                        Icon(
                            imageVector = Icons.Default.Contrast,
                            contentDescription = "INVERTED BOLD",
                            tint = if (isActive) Color.Black else NexaIceGray,
                            modifier = Modifier
                                .padding(8.dp)
                                .size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "INVERTED BOLD",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Black,
                            color = NexaPureWhite
                        )
                        Text(
                            text = if (isActive) {
                                "Archivo Black ancho · Fusión Difference en vivo"
                            } else {
                                "Inversión real por píxel sobre el video (estilo edit viral)"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isActive) Color.White.copy(alpha = 0.88f) else NexaIceGray
                        )
                    }
                }
                Switch(
                    checked = isActive,
                    onCheckedChange = { enabled ->
                        onUpdateStyle { current ->
                            if (enabled) {
                                val base = SubtitleStyle.forPreset(SubtitlePreset.INVERTED_BOLD)
                                base.copy(
                                    showSpanishSubtitle = current.showSpanishSubtitle,
                                    spanishColorArgb = current.spanishColorArgb,
                                    invertedBold = base.invertedBold.copy(enabled = true)
                                )
                            } else {
                                current.copy(
                                    preset = if (current.preset == SubtitlePreset.INVERTED_BOLD) {
                                        SubtitlePreset.KARAOKE
                                    } else {
                                        current.preset
                                    },
                                    animation = if (current.animation == SubtitleAnimation.INVERTED_DIFF) {
                                        SubtitleAnimation.GLOW
                                    } else {
                                        current.animation
                                    },
                                    invertedBold = current.invertedBold.copy(enabled = false)
                                )
                            }
                        }
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.Black,
                        checkedTrackColor = Color.White
                    ),
                    modifier = Modifier.testTag("inverted_bold_toggle")
                )
            }

            if (isActive) {
                Spacer(modifier = Modifier.height(14.dp))

                // Invert ON/OFF toggle
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Inversión de color (Difference)",
                            style = MaterialTheme.typography.labelLarge,
                            color = NexaPureWhite
                        )
                        Text(
                            text = "Negro→Blanco · Blanco→Negro · Azul→Naranja · Naranja→Azul",
                            style = MaterialTheme.typography.labelSmall,
                            color = NexaIceGray
                        )
                    }
                    Switch(
                        checked = cfg.invertEnabled,
                        onCheckedChange = { enabled ->
                            onUpdateStyle { it.copy(invertedBold = it.invertedBold.copy(invertEnabled = enabled)) }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.Black,
                            checkedTrackColor = Color.White
                        ),
                        modifier = Modifier.testTag("inverted_bold_invert_toggle")
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                InvertedBoldSliderRow(
                    label = "Intensidad de inversión",
                    valueLabel = "${(cfg.invertIntensity * 100f).roundToInt()}%",
                    value = cfg.invertIntensity.coerceIn(0f, 1f),
                    valueRange = 0f..1f,
                    enabled = cfg.invertEnabled,
                    testTagName = "inverted_bold_intensity_slider",
                    onValueChange = { v ->
                        onUpdateStyle { it.copy(invertedBold = it.invertedBold.copy(invertIntensity = v)) }
                    }
                )

                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = NexaSurfaceBorder.copy(alpha = 0.6f))
                Spacer(modifier = Modifier.height(10.dp))

                // Simultaneous words (1 to 5)
                Text(
                    text = "Palabras simultáneas (${cfg.wordsPerGroup})",
                    style = MaterialTheme.typography.labelLarge,
                    color = NexaPureWhite
                )
                Text(
                    text = "Reemplazo instantáneo sin rebote ni desplazamiento",
                    style = MaterialTheme.typography.labelSmall,
                    color = NexaIceGray
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    (InvertedBoldConfig.MIN_WORDS..InvertedBoldConfig.MAX_WORDS).forEach { count ->
                        val selected = cfg.wordsPerGroup == count
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) Color.White else NexaVoidBlack.copy(alpha = 0.8f),
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) Color.White else NexaSurfaceBorder
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    onUpdateStyle {
                                        it.copy(invertedBold = it.invertedBold.copy(wordsPerGroup = count))
                                    }
                                }
                                .testTag("inverted_bold_words_$count")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 11.dp)
                            ) {
                                Text(
                                    text = count.toString(),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Black,
                                    color = if (selected) Color.Black else NexaPureWhite
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = NexaSurfaceBorder.copy(alpha = 0.6f))
                Spacer(modifier = Modifier.height(10.dp))

                // Size, Horizontal Width (100%..180%, default 142%), Letter Spacing
                InvertedBoldSliderRow(
                    label = "Tamaño de texto",
                    valueLabel = "${(cfg.sizeScale * 100f).roundToInt()}%",
                    value = cfg.sizeScale.coerceIn(0.55f, 1.65f),
                    valueRange = 0.55f..1.65f,
                    testTagName = "inverted_bold_size_slider",
                    onValueChange = { v ->
                        onUpdateStyle { it.copy(invertedBold = it.invertedBold.copy(sizeScale = v)) }
                    }
                )
                InvertedBoldSliderRow(
                    label = "Ancho horizontal (Ultra Extended)",
                    valueLabel = "${(cfg.horizontalScale * 100f).roundToInt()}%",
                    value = cfg.horizontalScale.coerceIn(1.0f, 1.80f),
                    valueRange = 1.0f..1.80f,
                    testTagName = "inverted_bold_width_slider",
                    onValueChange = { v ->
                        onUpdateStyle { it.copy(invertedBold = it.invertedBold.copy(horizontalScale = v)) }
                    }
                )
                InvertedBoldSliderRow(
                    label = "Espaciado entre letras",
                    valueLabel = String.format(Locale.US, "%.2fem", cfg.letterSpacingEm),
                    value = cfg.letterSpacingEm.coerceIn(-0.10f, 0.20f),
                    valueRange = -0.10f..0.20f,
                    testTagName = "inverted_bold_spacing_slider",
                    onValueChange = { v ->
                        onUpdateStyle {
                            it.copy(
                                letterSpacingEm = v,
                                invertedBold = it.invertedBold.copy(letterSpacingEm = v)
                            )
                        }
                    }
                )

                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = NexaSurfaceBorder.copy(alpha = 0.6f))
                Spacer(modifier = Modifier.height(10.dp))

                // Position
                Text(
                    text = "Posición del texto",
                    style = MaterialTheme.typography.labelLarge,
                    color = NexaPureWhite
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SubtitlePosition.entries.forEach { pos ->
                        FilterChip(
                            selected = style.position == pos,
                            onClick = {
                                onUpdateStyle {
                                    it.copy(
                                        position = pos,
                                        verticalOffsetPercent = pos.defaultYPercent
                                    )
                                }
                            },
                            label = { Text(pos.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color.White,
                                selectedLabelColor = Color.Black
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("inverted_bold_pos_${pos.name}")
                        )
                    }
                }
                InvertedBoldSliderRow(
                    label = "Altura vertical",
                    valueLabel = "${(style.verticalOffsetPercent * 100f).roundToInt()}%",
                    value = style.verticalOffsetPercent.coerceIn(0.14f, 0.86f),
                    valueRange = 0.14f..0.86f,
                    testTagName = "inverted_bold_vertical_slider",
                    onValueChange = { v ->
                        onUpdateStyle { it.copy(verticalOffsetPercent = v) }
                    }
                )
            }
        }
    }
}

@Composable
private fun InvertedBoldSliderRow(
    label: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    testTagName: String,
    enabled: Boolean = true,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = if (enabled) NexaIceGray else NexaIceGray.copy(alpha = 0.45f)
            )
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (enabled) Color.White else NexaIceGray.copy(alpha = 0.45f)
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            enabled = enabled,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = Color.White,
                inactiveTrackColor = NexaSurfaceBorder
            ),
            modifier = Modifier.testTag(testTagName)
        )
    }
}

/**
 * Animated thumbnail card for the style selector demonstrating true per-pixel Difference
 * inversion (black->white, white->black, blue->orange, orange->blue) with instant word swap.
 */
@Composable
fun InvertedBoldAnimatedThumbnail(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val context = LocalContext.current
    val typeface = remember(context) {
        runCatching { ResourcesCompat.getFont(context, SubtitleFont.ARCHIVO_BLACK.fontRes) }.getOrNull()
            ?: Typeface.DEFAULT_BOLD
    }
    var tickMs by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        while (true) {
            tickMs += 33L
            delay(33L)
        }
    }

    val word = DEMO_INVERTED_WORDS[((tickMs / 650L) % DEMO_INVERTED_WORDS.size).toInt()]
    val bufferHolder = remember { DifferenceCompositeBuffer() }
    DisposableEffect(bufferHolder) {
        onDispose { bufferHolder.release() }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) NexaBrightCyan else Color.White.copy(alpha = 0.45f),
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .testTag("inverted_bold_animated_thumbnail")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width.roundToInt().coerceIn(2, 320)
            val h = size.height.roundToInt().coerceIn(2, 200)
            val bmp = bufferHolder.renderDemoComposite(
                width = w,
                height = h,
                timeMs = tickMs,
                text = word,
                typeface = typeface,
                baseFontSizeSp = if (compact) 28f else 32f,
                sizeScale = 1.0f,
                horizontalScale = InvertedBoldConfig.DEFAULT_HORIZONTAL_SCALE,
                letterSpacingEm = InvertedBoldConfig.DEFAULT_LETTER_SPACING_EM,
                verticalOffsetPercent = 0.46f,
                textRgb = 0xFFFFFF,
                intensity = 1.0f
            )
            drawIntoCanvas { canvas ->
                val dst = Rect(0, 0, size.width.roundToInt(), size.height.roundToInt())
                canvas.nativeCanvas.drawBitmap(bmp, null, dst, null)
            }
        }
        if (!compact) {
            Box(
                contentAlignment = Alignment.BottomCenter,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Black.copy(alpha = 0.68f),
                    border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = if (selected) "INVERTED BOLD · ACTIVO" else "INVERTED BOLD · DIFF",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) NexaBrightCyan else Color.White,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}

/**
 * Full-size live animated preview canvas for LyricsEditorScreen showing the real
 * Difference blend formula over dynamic high-contrast color bands (black/white/blue/orange).
 */
@Composable
fun InvertedBoldLiveDemoCanvas(
    currentTimeMs: Long,
    effectTimeMs: Long,
    phrases: List<LyricPhrase>,
    demoFallbackText: String,
    style: SubtitleStyle,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val typeface = remember(context, style.font) {
        runCatching { ResourcesCompat.getFont(context, style.font.fontRes) }.getOrNull()
            ?: Typeface.DEFAULT_BOLD
    }
    val bufferHolder = remember { DifferenceCompositeBuffer() }
    DisposableEffect(bufferHolder) {
        onDispose { bufferHolder.release() }
    }

    val activeChunk = remember(phrases, demoFallbackText, currentTimeMs, style.invertedBold.wordsPerGroup) {
        val activePhrase = phrases.firstOrNull { currentTimeMs in it.startMs..it.endMs }
            ?: run {
                val tokens = demoFallbackText.split(Regex("\\s+")).filter { it.isNotBlank() }
                if (tokens.isEmpty()) null else {
                    val span = 3400L
                    val ws = tokens.mapIndexed { idx, t ->
                        com.example.domain.model.WordTiming(
                            text = t,
                            startMs = (span * idx) / tokens.size,
                            endMs = (span * (idx + 1)) / tokens.size
                        )
                    }
                    LyricPhrase(text = demoFallbackText, startMs = 0L, endMs = 3600L, words = ws)
                }
            }
        activePhrase?.let {
            InvertedBoldLayoutEngine.resolveActiveChunk(it, currentTimeMs, style.invertedBold.wordsPerGroup)
        }.orEmpty()
    }

    val effectiveIntensity = if (style.invertedBold.invertEnabled) {
        style.invertedBold.invertIntensity.coerceIn(0f, 1f)
    } else {
        0f
    }

    Canvas(modifier = modifier) {
        val scale = (480f / maxOf(size.width, size.height).coerceAtLeast(1f)).coerceAtMost(1f)
        val w = (size.width * scale).roundToInt().coerceIn(2, 480)
        val h = (size.height * scale).roundToInt().coerceIn(2, 480)
        val bmp = bufferHolder.renderDemoComposite(
            width = w,
            height = h,
            timeMs = effectTimeMs,
            text = activeChunk,
            typeface = typeface,
            baseFontSizeSp = style.fontSizeSp,
            sizeScale = style.invertedBold.sizeScale,
            horizontalScale = style.invertedBold.horizontalScale,
            letterSpacingEm = style.invertedBold.letterSpacingEm,
            verticalOffsetPercent = style.verticalOffsetPercent,
            textRgb = style.primaryColorArgb.toInt() and 0xFFFFFF,
            intensity = effectiveIntensity
        )
        drawIntoCanvas { canvas ->
            val dst = Rect(0, 0, size.width.roundToInt(), size.height.roundToInt())
            canvas.nativeCanvas.drawBitmap(bmp, null, dst, null)
        }
    }
}

/**
 * Real-pixel live preview compositor for NexaVideoStage.
 * Reads the REAL pixels of the active TextureView video frame (or loaded background image)
 * on every frame and applies the exact Difference blend formula matching MP4 export!
 */
@Composable
fun InvertedBoldVideoPreviewOverlay(
    playerViewRef: View?,
    videoTextureView: TextureView?,
    hasVideo: Boolean,
    backgroundImageUri: String?,
    currentTimeMs: Long,
    phrases: List<LyricPhrase>,
    style: SubtitleStyle,
    demoFallbackText: String?,
    showWatermark: Boolean,
    isPlayingProvider: () -> Boolean = { true },
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val typeface = remember(context, style.font) {
        runCatching { ResourcesCompat.getFont(context, style.font.fontRes) }.getOrNull()
            ?: Typeface.DEFAULT_BOLD
    }
    val watermarkRenderer = remember(context) { LyricFrameRenderer(context) }
    val bufferHolder = remember { DifferenceCompositeBuffer() }
    DisposableEffect(bufferHolder, watermarkRenderer) {
        onDispose {
            bufferHolder.release()
            watermarkRenderer.release()
        }
    }

    // Load scaled background image bitmap once if project is audio-only with custom image
    val staticBgBitmap by produceState<Bitmap?>(initialValue = null, hasVideo, backgroundImageUri) {
        value = if (!hasVideo && !backgroundImageUri.isNullOrBlank()) {
            withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(Uri.parse(backgroundImageUri))?.use { stream ->
                        val decoded = BitmapFactory.decodeStream(stream) ?: return@use null
                        val maxSide = 540f
                        val scale = (maxSide / maxOf(decoded.width, decoded.height).coerceAtLeast(1)).coerceAtMost(1f)
                        if (scale < 0.99f) {
                            val scaled = Bitmap.createScaledBitmap(
                                decoded,
                                (decoded.width * scale).roundToInt().coerceAtLeast(2),
                                (decoded.height * scale).roundToInt().coerceAtLeast(2),
                                true
                            )
                            decoded.recycle()
                            scaled
                        } else {
                            decoded
                        }
                    }
                }.getOrNull()
            }
        } else {
            null
        }
    }

    // Keep live video frame inversion updating while playing (skip hot loop when paused to save battery/heat)
    var frameTick by remember { mutableLongStateOf(0L) }
    LaunchedEffect(hasVideo, style.isInvertedBoldActive) {
        if (hasVideo && style.isInvertedBoldActive) {
            var lastTick = 0L
            var capturedWhilePaused = false
            while (true) {
                val now = withFrameMillis { it }
                val playing = isPlayingProvider()
                if (playing) {
                    capturedWhilePaused = false
                    if (now - lastTick >= 36L) {
                        lastTick = now
                        frameTick = now
                    }
                } else if (!capturedWhilePaused && now - lastTick >= 120L) {
                    // Refresh one settled frame after pausing or seeking, then stay idle
                    capturedWhilePaused = true
                    lastTick = now
                    frameTick = now
                }
            }
        }
    }

    val activeChunk = remember(phrases, demoFallbackText, currentTimeMs, style.invertedBold.wordsPerGroup) {
        val activePhrase = phrases.firstOrNull { currentTimeMs in it.startMs..it.endMs }
            ?: phrases.firstOrNull { currentTimeMs >= it.startMs && currentTimeMs <= it.endMs + 40L }
            ?: demoFallbackText?.takeIf { it.isNotBlank() }?.let { fallback ->
                val tokens = fallback.split(Regex("\\s+")).filter { it.isNotBlank() }
                if (tokens.isEmpty()) null else {
                    val span = 3400L
                    val ws = tokens.mapIndexed { idx, t ->
                        com.example.domain.model.WordTiming(
                            text = t,
                            startMs = (span * idx) / tokens.size,
                            endMs = (span * (idx + 1)) / tokens.size
                        )
                    }
                    LyricPhrase(text = fallback, startMs = 0L, endMs = 3600L, words = ws)
                }
            }
        activePhrase?.let {
            InvertedBoldLayoutEngine.resolveActiveChunk(it, currentTimeMs, style.invertedBold.wordsPerGroup)
        }
    }

    val effectiveIntensity = if (style.invertedBold.invertEnabled) {
        style.invertedBold.invertIntensity.coerceIn(0f, 1f)
    } else {
        0f
    }

    Canvas(modifier = modifier) {
        // Read frameTick so Compose invalidates the draw phase on every frame tick
        @Suppress("UNUSED_EXPRESSION")
        frameTick

        if (!activeChunk.isNullOrBlank()) {
            // 340px sampling gives crisp Difference inversion with ~40% fewer pixels than 440px
            val maxDim = 340f
            val scale = (maxDim / maxOf(size.width, size.height).coerceAtLeast(1f)).coerceAtMost(1f)
            val w = (size.width * scale).roundToInt().coerceIn(2, 340)
            val h = (size.height * scale).roundToInt().coerceIn(2, 340)

            val captured = if (hasVideo && videoTextureView != null && videoTextureView.isAvailable) {
                bufferHolder.captureTextureFrameAligned(
                    bgW = w,
                    bgH = h,
                    playerView = playerViewRef,
                    textureView = videoTextureView
                )
            } else if (staticBgBitmap != null && !staticBgBitmap!!.isRecycled) {
                bufferHolder.copyCenterCropBackground(staticBgBitmap!!, w, h)
            } else {
                false
            }

            if (captured) {
                val outBmp = bufferHolder.compositeOverCurrentBackground(
                    width = w,
                    height = h,
                    text = activeChunk,
                    typeface = typeface,
                    baseFontSizeSp = style.fontSizeSp,
                    sizeScale = style.invertedBold.sizeScale,
                    horizontalScale = style.invertedBold.horizontalScale,
                    letterSpacingEm = style.invertedBold.letterSpacingEm,
                    verticalOffsetPercent = style.verticalOffsetPercent,
                    textRgb = style.primaryColorArgb.toInt() and 0xFFFFFF,
                    intensity = effectiveIntensity
                )
                drawIntoCanvas { canvas ->
                    bufferHolder.drawRect.set(0, 0, size.width.roundToInt(), size.height.roundToInt())
                    canvas.nativeCanvas.drawBitmap(outBmp, null, bufferHolder.drawRect, null)
                }
            } else {
                // Fallback when no video/image frame is ready yet: draw crisp white ultra-wide text
                drawIntoCanvas { canvas ->
                    val renderer = bufferHolder.renderer
                    renderer.drawChunkText(
                        canvas = canvas.nativeCanvas,
                        width = size.width,
                        height = size.height,
                        text = activeChunk,
                        typeface = typeface,
                        baseFontSizeSp = style.fontSizeSp,
                        sizeScale = style.invertedBold.sizeScale,
                        horizontalScale = style.invertedBold.horizontalScale,
                        letterSpacingEm = style.invertedBold.letterSpacingEm,
                        verticalOffsetPercent = style.verticalOffsetPercent,
                        colorInt = style.primaryColorArgb.toInt()
                    )
                }
            }
        }

        if (showWatermark) {
            drawIntoCanvas { canvas ->
                watermarkRenderer.drawWatermarkOnly(canvas.nativeCanvas, size.width, size.height)
            }
        }
    }
}

private class DifferenceCompositeBuffer {
    val renderer = InvertedBoldRenderer()
    private val bandPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bitmapPaint = Paint(Paint.FILTER_BITMAP_FLAG)

    private var bgBitmap: Bitmap? = null
    private var bgCanvas: AndroidCanvas? = null
    private var tvBitmap: Bitmap? = null
    private var maskBitmap: Bitmap? = null
    private var maskCanvas: AndroidCanvas? = null
    private var outBitmap: Bitmap? = null
    private var bgPixels: IntArray = IntArray(0)
    private var maskPixels: IntArray = IntArray(0)
    private var outPixels: IntArray = IntArray(0)
    private val playerLoc = IntArray(2)
    private val tvLoc = IntArray(2)
    val drawRect = Rect()
    private val workRect = Rect()
    private val workRectF = RectF()

    private fun ensureSize(w: Int, h: Int) {
        val current = bgBitmap
        if (current != null && !current.isRecycled && current.width == w && current.height == h) {
            return
        }
        releaseBitmapsOnly()
        bgBitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { bgCanvas = AndroidCanvas(it) }
        maskBitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { maskCanvas = AndroidCanvas(it) }
        outBitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val total = w * h
        bgPixels = IntArray(total)
        maskPixels = IntArray(total)
        outPixels = IntArray(total)
    }

    fun captureTextureFrameAligned(
        bgW: Int,
        bgH: Int,
        playerView: View?,
        textureView: TextureView
    ): Boolean {
        val tvW = textureView.width
        val tvH = textureView.height
        if (tvW <= 0 || tvH <= 0) return false
        ensureSize(bgW, bgH)

        val pvW = playerView?.width?.takeIf { it > 0 } ?: tvW
        val pvH = playerView?.height?.takeIf { it > 0 } ?: tvH
        val scaleX = bgW.toFloat() / pvW.toFloat()
        val scaleY = bgH.toFloat() / pvH.toFloat()

        val scaledTvW = (tvW * scaleX).roundToInt().coerceIn(2, 640)
        val scaledTvH = (tvH * scaleY).roundToInt().coerceIn(2, 640)
        val tvBmp = tvBitmap?.takeIf { !it.isRecycled && it.width == scaledTvW && it.height == scaledTvH }
            ?: Bitmap.createBitmap(scaledTvW, scaledTvH, Bitmap.Config.ARGB_8888).also {
                tvBitmap?.takeIf { old -> !old.isRecycled }?.recycle()
                tvBitmap = it
            }

        val captured = runCatching { textureView.getBitmap(tvBmp) }.getOrNull() ?: return false
        val c = bgCanvas ?: return false
        c.drawColor(AndroidColor.BLACK)

        if (playerView != null) {
            playerView.getLocationInWindow(playerLoc)
            textureView.getLocationInWindow(tvLoc)
            val left = (tvLoc[0] - playerLoc[0]) * scaleX
            val top = (tvLoc[1] - playerLoc[1]) * scaleY
            workRectF.set(left, top, left + scaledTvW, top + scaledTvH)
            c.drawBitmap(captured, null, workRectF, bitmapPaint)
        } else {
            workRect.set(0, 0, bgW, bgH)
            c.drawBitmap(captured, null, workRect, bitmapPaint)
        }
        return true
    }

    fun copyCenterCropBackground(source: Bitmap, w: Int, h: Int): Boolean {
        if (source.isRecycled || source.width <= 0 || source.height <= 0) return false
        ensureSize(w, h)
        val c = bgCanvas ?: return false
        c.drawColor(AndroidColor.BLACK)
        val scale = maxOf(w.toFloat() / source.width, h.toFloat() / source.height)
        val dw = source.width * scale
        val dh = source.height * scale
        val left = (w - dw) / 2f
        val top = (h - dh) / 2f
        workRectF.set(left, top, left + dw, top + dh)
        c.drawBitmap(source, null, workRectF, bitmapPaint)
        return true
    }

    fun compositeOverCurrentBackground(
        width: Int,
        height: Int,
        text: String,
        typeface: Typeface,
        baseFontSizeSp: Float,
        sizeScale: Float,
        horizontalScale: Float,
        letterSpacingEm: Float,
        verticalOffsetPercent: Float,
        textRgb: Int,
        intensity: Float
    ): Bitmap {
        ensureSize(width, height)
        val mCanvas = maskCanvas!!
        mCanvas.drawColor(AndroidColor.TRANSPARENT, PorterDuff.Mode.CLEAR)
        renderer.drawChunkText(
            canvas = mCanvas,
            width = width.toFloat(),
            height = height.toFloat(),
            text = text,
            typeface = typeface,
            baseFontSizeSp = baseFontSizeSp,
            sizeScale = sizeScale,
            horizontalScale = horizontalScale,
            letterSpacingEm = letterSpacingEm,
            verticalOffsetPercent = verticalOffsetPercent,
            colorInt = AndroidColor.WHITE
        )

        bgBitmap!!.getPixels(bgPixels, 0, width, 0, 0, width, height)
        maskBitmap!!.getPixels(maskPixels, 0, width, 0, 0, width, height)
        InvertedBoldPixelBlender.compositeMaskOverBackground(
            bgPixels = bgPixels,
            maskPixels = maskPixels,
            outPixels = outPixels,
            textRgb = textRgb,
            intensity = intensity
        )
        outBitmap!!.setPixels(outPixels, 0, width, 0, 0, width, height)
        return outBitmap!!
    }

    fun renderDemoComposite(
        width: Int,
        height: Int,
        timeMs: Long,
        text: String,
        typeface: Typeface,
        baseFontSizeSp: Float,
        sizeScale: Float,
        horizontalScale: Float,
        letterSpacingEm: Float,
        verticalOffsetPercent: Float,
        textRgb: Int,
        intensity: Float
    ): Bitmap {
        ensureSize(width, height)
        val c = bgCanvas!!
        // Moving high-contrast color bands proving real Difference inversion:
        // Black (#06070A), Pure White (#F5F7FA), Electric Blue (#0066FF), Warm Orange (#FF6A00)
        val colors = intArrayOf(
            AndroidColor.rgb(8, 10, 14),      // Black -> White
            AndroidColor.rgb(245, 247, 250),  // White -> Black
            AndroidColor.rgb(0, 104, 255),    // Blue  -> Orange/Yellow
            AndroidColor.rgb(255, 110, 12)    // Orange -> Blue
        )
        val shift = ((timeMs / 24f) % (width * 4f))
        val bandW = width * 0.42f
        val offset = ((sin(timeMs / 950.0) * 0.5 + 0.5).toFloat()) * (bandW * 2.2f)
        var x = -bandW * 4f + (shift % (bandW * 4f)) - offset * 0.2f
        var idx = 0
        while (x < width + bandW) {
            bandPaint.color = colors[idx % colors.size]
            c.drawRect(x, 0f, x + bandW + 2f, height.toFloat(), bandPaint)
            x += bandW
            idx++
        }

        val mCanvas = maskCanvas!!
        mCanvas.drawColor(AndroidColor.TRANSPARENT, PorterDuff.Mode.CLEAR)
        if (text.isNotBlank()) {
            renderer.drawChunkText(
                canvas = mCanvas,
                width = width.toFloat(),
                height = height.toFloat(),
                text = text,
                typeface = typeface,
                baseFontSizeSp = baseFontSizeSp,
                sizeScale = sizeScale,
                horizontalScale = horizontalScale,
                letterSpacingEm = letterSpacingEm,
                verticalOffsetPercent = verticalOffsetPercent,
                colorInt = AndroidColor.WHITE
            )
        }

        bgBitmap!!.getPixels(bgPixels, 0, width, 0, 0, width, height)
        maskBitmap!!.getPixels(maskPixels, 0, width, 0, 0, width, height)
        val total = width * height
        val k = intensity.coerceIn(0f, 1f)
        val tR = (textRgb ushr 16) and 0xFF
        val tG = (textRgb ushr 8) and 0xFF
        val tB = textRgb and 0xFF

        for (i in 0 until total) {
            val maskA = (maskPixels[i] ushr 24) and 0xFF
            outPixels[i] = InvertedBoldPixelBlender.blendDifferencePixel(
                bgArgb = bgPixels[i],
                maskAlpha = maskA,
                textRgb = (tR shl 16) or (tG shl 8) or tB,
                intensity = k
            )
        }
        outBitmap!!.setPixels(outPixels, 0, width, 0, 0, width, height)
        return outBitmap!!
    }

    private fun releaseBitmapsOnly() {
        bgCanvas = null
        maskCanvas = null
        bgBitmap?.takeIf { !it.isRecycled }?.recycle()
        tvBitmap?.takeIf { !it.isRecycled }?.recycle()
        maskBitmap?.takeIf { !it.isRecycled }?.recycle()
        outBitmap?.takeIf { !it.isRecycled }?.recycle()
        bgBitmap = null
        tvBitmap = null
        maskBitmap = null
        outBitmap = null
    }

    fun release() {
        releaseBitmapsOnly()
    }
}
