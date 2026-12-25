package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.MovieFilter
import androidx.compose.material.icons.filled.RestartAlt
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.CinematicLyricsConfig
import com.example.domain.model.LyricPhrase
import com.example.domain.model.SubtitleAnimation
import com.example.domain.model.SubtitleFont
import com.example.domain.model.SubtitlePosition
import com.example.domain.model.SubtitlePreset
import com.example.domain.model.SubtitleStyle
import com.example.domain.model.WordTiming
import com.example.engine.render.CinematicLyricsLayoutEngine
import com.example.ui.theme.NexaBrightCyan
import com.example.ui.theme.NexaElectricBlue
import com.example.ui.theme.NexaIceGray
import com.example.ui.theme.NexaPureWhite
import com.example.ui.theme.NexaSurfaceBorder
import com.example.ui.theme.NexaSurfaceElevated
import com.example.ui.theme.NexaVoidBlack
import java.util.Locale

private data class GlowPresetChip(
    val id: String,
    val label: String,
    val argb: Long
)

private val CINEMATIC_GLOW_PRESETS = listOf(
    GlowPresetChip("gold", "Dorado", CinematicLyricsConfig.GOLDEN_GLOW_ARGB),
    GlowPresetChip("red", "Rojo", CinematicLyricsConfig.RED_GLOW_ARGB),
    GlowPresetChip("blue", "Azul", CinematicLyricsConfig.BLUE_GLOW_ARGB),
    GlowPresetChip("white", "Blanco", CinematicLyricsConfig.WHITE_GLOW_ARGB)
)

private val CINEMATIC_TOP_FONTS = listOf(
    SubtitleFont.CORMORANT_GARAMOND,
    SubtitleFont.CINZEL,
    SubtitleFont.PLAYFAIR_DISPLAY,
    SubtitleFont.BODONI_MODA,
    SubtitleFont.ABRIL_FATFACE,
    SubtitleFont.PLUS_JAKARTA_SANS,
    SubtitleFont.SPACE_GROTESK
)

private val CINEMATIC_HERO_FONTS = listOf(
    SubtitleFont.CINZEL,
    SubtitleFont.CINZEL_DECORATIVE,
    SubtitleFont.PLAYFAIR_DISPLAY,
    SubtitleFont.BODONI_MODA,
    SubtitleFont.CORMORANT_GARAMOND,
    SubtitleFont.ABRIL_FATFACE,
    SubtitleFont.OSWALD,
    SubtitleFont.BEBAS_NEUE
)

private val CINEMATIC_BOTTOM_FONTS = listOf(
    SubtitleFont.MR_DAFOE,
    SubtitleFont.ALLURA,
    SubtitleFont.GREAT_VIBES,
    SubtitleFont.SACRAMENTO,
    SubtitleFont.DANCING_SCRIPT,
    SubtitleFont.SATISFY,
    SubtitleFont.PACIFICO,
    SubtitleFont.YELLOWTAIL,
    SubtitleFont.KAUSHAN_SCRIPT,
    SubtitleFont.CAVEAT
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CinematicLyricsControlPanel(
    style: SubtitleStyle,
    phrases: List<LyricPhrase>,
    previewSampleLine: String,
    selectedPhraseIndex: Int,
    onSelectPhraseIndex: (Int) -> Unit,
    onUpdateStyle: ((SubtitleStyle) -> SubtitleStyle) -> Unit,
    modifier: Modifier = Modifier
) {
    val isActive = style.isCinematicLyricsActive
    val cfg = style.cinematicLyrics
    val accentGold = Color(CinematicLyricsConfig.GOLDEN_GLOW_ARGB)
    val glowColor = Color(cfg.glowColorArgb)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isActive) Color(0xFF0A1424) else NexaSurfaceElevated.copy(alpha = 0.55f),
        border = BorderStroke(
            width = if (isActive) 1.5.dp else 1.dp,
            color = if (isActive) glowColor.copy(alpha = 0.72f) else NexaSurfaceBorder
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("cinematic_lyrics_panel")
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
                        color = if (isActive) glowColor.copy(alpha = 0.20f) else NexaVoidBlack
                    ) {
                        Icon(
                            imageVector = Icons.Default.MovieFilter,
                            contentDescription = "Cinematic Lyrics",
                            tint = if (isActive) glowColor else NexaIceGray,
                            modifier = Modifier
                                .padding(8.dp)
                                .size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "CINEMATIC LYRICS",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isActive) Color(CinematicLyricsConfig.WARM_WHITE_ARGB) else NexaPureWhite
                        )
                        Text(
                            text = if (isActive) {
                                "3 tipografías + Golden Glow + manuscrito vivo"
                            } else {
                                "Edits musicales cinematográficos en 3 niveles"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isActive) glowColor.copy(alpha = 0.92f) else NexaIceGray
                        )
                    }
                }
                Switch(
                    checked = isActive,
                    onCheckedChange = { enabled ->
                        onUpdateStyle { current ->
                            if (enabled) {
                                val base = SubtitleStyle.forPreset(SubtitlePreset.CINEMATIC_LYRICS)
                                base.copy(
                                    showSpanishSubtitle = current.showSpanishSubtitle,
                                    spanishColorArgb = current.spanishColorArgb,
                                    cinematicLyrics = base.cinematicLyrics.copy(
                                        enabled = true,
                                        manualHighlightsByPhraseId = current.cinematicLyrics.manualHighlightsByPhraseId
                                    )
                                )
                            } else {
                                current.copy(
                                    preset = if (current.preset == SubtitlePreset.CINEMATIC_LYRICS) {
                                        SubtitlePreset.KARAOKE
                                    } else {
                                        current.preset
                                    },
                                    animation = if (current.animation == SubtitleAnimation.CINEMATIC_GLOW) {
                                        SubtitleAnimation.GLOW
                                    } else {
                                        current.animation
                                    },
                                    cinematicLyrics = current.cinematicLyrics.copy(enabled = false)
                                )
                            }
                        }
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color(CinematicLyricsConfig.WARM_WHITE_ARGB),
                        checkedTrackColor = glowColor.copy(alpha = 0.85f)
                    ),
                    modifier = Modifier.testTag("cinematic_lyrics_toggle")
                )
            }

            if (isActive) {
                Spacer(modifier = Modifier.height(14.dp))

                // 1. Glow Color Presets + Custom Color Picker
                Text(
                    text = "Color del resplandor (Glow)",
                    style = MaterialTheme.typography.labelLarge,
                    color = NexaPureWhite
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    CINEMATIC_GLOW_PRESETS.forEach { preset ->
                        val selected = (cfg.glowColorArgb or 0xFF000000L) == (preset.argb or 0xFF000000L)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) Color(preset.argb).copy(alpha = 0.22f) else NexaVoidBlack.copy(alpha = 0.72f),
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) Color(preset.argb) else NexaSurfaceBorder
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onUpdateStyle { current ->
                                        current.copy(
                                            highlightColorArgb = preset.argb,
                                            shadowColorArgb = preset.argb,
                                            cinematicLyrics = current.cinematicLyrics.copy(glowColorArgb = preset.argb)
                                        )
                                    }
                                }
                                .testTag("cinematic_glow_preset_${preset.id}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(Color(preset.argb))
                                        .border(1.dp, Color.White.copy(alpha = 0.65f), CircleShape)
                                )
                                Text(
                                    text = preset.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) NexaPureWhite else NexaIceGray
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                NexaColorSelectorRow(
                    title = "Color personalizado del Glow",
                    selectedArgb = cfg.glowColorArgb,
                    onColorSelected = { argb ->
                        onUpdateStyle { current ->
                            current.copy(
                                highlightColorArgb = argb,
                                shadowColorArgb = argb,
                                cinematicLyrics = current.cinematicLyrics.copy(glowColorArgb = argb)
                            )
                        }
                    },
                    testTagPrefix = "cinematic_glow_custom"
                )

                Spacer(modifier = Modifier.height(10.dp))
                NexaColorSelectorRow(
                    title = "Color del núcleo (texto)",
                    selectedArgb = style.primaryColorArgb,
                    onColorSelected = { argb ->
                        onUpdateStyle { current -> current.copy(primaryColorArgb = argb) }
                    },
                    testTagPrefix = "cinematic_core_color"
                )

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = NexaSurfaceBorder.copy(alpha = 0.6f))
                Spacer(modifier = Modifier.height(12.dp))

                // 2. Manual / AI Word Highlight Selector
                CinematicHighlightSelectorSection(
                    cfg = cfg,
                    phrases = phrases,
                    previewSampleLine = previewSampleLine,
                    selectedPhraseIndex = selectedPhraseIndex,
                    onSelectPhraseIndex = onSelectPhraseIndex,
                    accentColor = glowColor,
                    onUpdateHighlights = { phraseKey, newIndices ->
                        onUpdateStyle { current ->
                            val updatedMap = current.cinematicLyrics.manualHighlightsByPhraseId.toMutableMap()
                            if (newIndices.isNullOrEmpty()) {
                                updatedMap.remove(phraseKey)
                            } else {
                                updatedMap[phraseKey] = newIndices
                            }
                            current.copy(
                                cinematicLyrics = current.cinematicLyrics.copy(
                                    manualHighlightsByPhraseId = updatedMap
                                )
                            )
                        }
                    }
                )

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = NexaSurfaceBorder.copy(alpha = 0.6f))
                Spacer(modifier = Modifier.height(12.dp))

                // 3. Glow, Opacity, Blur In, Speed
                Text(
                    text = "Iluminación y animación",
                    style = MaterialTheme.typography.labelLarge,
                    color = NexaPureWhite
                )
                Spacer(modifier = Modifier.height(6.dp))
                CinematicSliderRow(
                    label = "Intensidad del Glow",
                    valueLabel = "${(cfg.glowIntensity * 100f).toInt()}%",
                    value = cfg.glowIntensity.coerceIn(0f, 2.0f),
                    valueRange = 0f..2.0f,
                    accentColor = glowColor,
                    testTagName = "cinematic_glow_intensity_slider",
                    onValueChange = { v -> onUpdateStyle { it.copy(cinematicLyrics = it.cinematicLyrics.copy(glowIntensity = v)) } }
                )
                CinematicSliderRow(
                    label = "Opacidad",
                    valueLabel = "${(cfg.opacity * 100f).toInt()}%",
                    value = cfg.opacity.coerceIn(0.15f, 1.0f),
                    valueRange = 0.15f..1.0f,
                    accentColor = glowColor,
                    testTagName = "cinematic_opacity_slider",
                    onValueChange = { v -> onUpdateStyle { it.copy(cinematicLyrics = it.cinematicLyrics.copy(opacity = v)) } }
                )
                CinematicSliderRow(
                    label = "Desenfoque de entrada (Blur In)",
                    valueLabel = "${(cfg.blurAmount * 100f).toInt()}%",
                    value = cfg.blurAmount.coerceIn(0f, 2.0f),
                    valueRange = 0f..2.0f,
                    accentColor = glowColor,
                    testTagName = "cinematic_blur_slider",
                    onValueChange = { v -> onUpdateStyle { it.copy(cinematicLyrics = it.cinematicLyrics.copy(blurAmount = v)) } }
                )
                CinematicSliderRow(
                    label = "Velocidad de animación",
                    valueLabel = String.format(Locale.US, "%.1fx", cfg.animationSpeed),
                    value = cfg.animationSpeed.coerceIn(0.4f, 2.5f),
                    valueRange = 0.4f..2.5f,
                    accentColor = glowColor,
                    testTagName = "cinematic_speed_slider",
                    onValueChange = { v -> onUpdateStyle { it.copy(cinematicLyrics = it.cinematicLyrics.copy(animationSpeed = v)) } }
                )

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = NexaSurfaceBorder.copy(alpha = 0.6f))
                Spacer(modifier = Modifier.height(12.dp))

                // 4. Individual Sizes for all 3 tiers
                Text(
                    text = "Tamaño por nivel",
                    style = MaterialTheme.typography.labelLarge,
                    color = NexaPureWhite
                )
                Spacer(modifier = Modifier.height(6.dp))
                CinematicSliderRow(
                    label = "Texto principal (Hero)",
                    valueLabel = "${(cfg.heroSizeScale * 100f).toInt()}%",
                    value = cfg.heroSizeScale.coerceIn(0.6f, 1.7f),
                    valueRange = 0.6f..1.7f,
                    accentColor = glowColor,
                    testTagName = "cinematic_hero_size_slider",
                    onValueChange = { v -> onUpdateStyle { it.copy(cinematicLyrics = it.cinematicLyrics.copy(heroSizeScale = v)) } }
                )
                CinematicSliderRow(
                    label = "Texto superior (rel. al principal)",
                    valueLabel = "${(cfg.topSizeRatio * 100f).toInt()}%",
                    value = cfg.topSizeRatio.coerceIn(0.20f, 0.65f),
                    valueRange = 0.20f..0.65f,
                    accentColor = glowColor,
                    testTagName = "cinematic_top_size_slider",
                    onValueChange = { v -> onUpdateStyle { it.copy(cinematicLyrics = it.cinematicLyrics.copy(topSizeRatio = v)) } }
                )
                CinematicSliderRow(
                    label = "Texto manuscrito (rel. al principal)",
                    valueLabel = "${(cfg.bottomSizeRatio * 100f).toInt()}%",
                    value = cfg.bottomSizeRatio.coerceIn(0.35f, 1.05f),
                    valueRange = 0.35f..1.05f,
                    accentColor = glowColor,
                    testTagName = "cinematic_bottom_size_slider",
                    onValueChange = { v -> onUpdateStyle { it.copy(cinematicLyrics = it.cinematicLyrics.copy(bottomSizeRatio = v)) } }
                )

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = NexaSurfaceBorder.copy(alpha = 0.6f))
                Spacer(modifier = Modifier.height(12.dp))

                // 5. Letter Spacing & Line Separation / Overlap
                Text(
                    text = "Espaciado y superposición",
                    style = MaterialTheme.typography.labelLarge,
                    color = NexaPureWhite
                )
                Spacer(modifier = Modifier.height(6.dp))
                CinematicSliderRow(
                    label = "Espaciado letras superior",
                    valueLabel = String.format(Locale.US, "%.2fem", cfg.topLetterSpacingEm),
                    value = cfg.topLetterSpacingEm.coerceIn(0f, 0.35f),
                    valueRange = 0f..0.35f,
                    accentColor = glowColor,
                    testTagName = "cinematic_top_spacing_slider",
                    onValueChange = { v -> onUpdateStyle { it.copy(cinematicLyrics = it.cinematicLyrics.copy(topLetterSpacingEm = v)) } }
                )
                CinematicSliderRow(
                    label = "Espaciado letras principal",
                    valueLabel = String.format(Locale.US, "%.2fem", cfg.heroLetterSpacingEm),
                    value = cfg.heroLetterSpacingEm.coerceIn(0f, 0.30f),
                    valueRange = 0f..0.30f,
                    accentColor = glowColor,
                    testTagName = "cinematic_hero_spacing_slider",
                    onValueChange = { v -> onUpdateStyle { it.copy(cinematicLyrics = it.cinematicLyrics.copy(heroLetterSpacingEm = v)) } }
                )
                CinematicSliderRow(
                    label = "Espaciado letras manuscrito",
                    valueLabel = String.format(Locale.US, "%.2fem", cfg.bottomLetterSpacingEm),
                    value = cfg.bottomLetterSpacingEm.coerceIn(-0.02f, 0.15f),
                    valueRange = -0.02f..0.15f,
                    accentColor = glowColor,
                    testTagName = "cinematic_bottom_spacing_slider",
                    onValueChange = { v -> onUpdateStyle { it.copy(cinematicLyrics = it.cinematicLyrics.copy(bottomLetterSpacingEm = v)) } }
                )
                CinematicSliderRow(
                    label = "Separación línea superior",
                    valueLabel = "${(cfg.topGapRatio * 100f).toInt()}%",
                    value = cfg.topGapRatio.coerceIn(-0.20f, 0.75f),
                    valueRange = -0.20f..0.75f,
                    accentColor = glowColor,
                    testTagName = "cinematic_top_gap_slider",
                    onValueChange = { v -> onUpdateStyle { it.copy(cinematicLyrics = it.cinematicLyrics.copy(topGapRatio = v)) } }
                )
                CinematicSliderRow(
                    label = "Superposición del manuscrito",
                    valueLabel = "${(cfg.bottomOverlapRatio * 100f).toInt()}%",
                    value = cfg.bottomOverlapRatio.coerceIn(-0.45f, 0.55f),
                    valueRange = -0.45f..0.55f,
                    accentColor = glowColor,
                    testTagName = "cinematic_bottom_overlap_slider",
                    onValueChange = { v -> onUpdateStyle { it.copy(cinematicLyrics = it.cinematicLyrics.copy(bottomOverlapRatio = v)) } }
                )

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = NexaSurfaceBorder.copy(alpha = 0.6f))
                Spacer(modifier = Modifier.height(12.dp))

                // 6. Position
                Text(
                    text = "Posición de subtítulos",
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
                                selectedContainerColor = glowColor.copy(alpha = 0.28f),
                                selectedLabelColor = NexaPureWhite
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("cinematic_pos_${pos.name}")
                        )
                    }
                }
                CinematicSliderRow(
                    label = "Altura vertical",
                    valueLabel = "${(style.verticalOffsetPercent * 100f).toInt()}%",
                    value = style.verticalOffsetPercent.coerceIn(0.16f, 0.84f),
                    valueRange = 0.16f..0.84f,
                    accentColor = glowColor,
                    testTagName = "cinematic_vertical_pos_slider",
                    onValueChange = { v -> onUpdateStyle { it.copy(verticalOffsetPercent = v) } }
                )

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = NexaSurfaceBorder.copy(alpha = 0.6f))
                Spacer(modifier = Modifier.height(12.dp))

                // 7. Individual Font Pickers for each tier
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Fuente superior",
                        style = MaterialTheme.typography.labelLarge,
                        color = NexaPureWhite
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Cursiva",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (cfg.topFontItalic) accentGold else NexaIceGray
                        )
                        Switch(
                            checked = cfg.topFontItalic,
                            onCheckedChange = { italic ->
                                onUpdateStyle { it.copy(cinematicLyrics = it.cinematicLyrics.copy(topFontItalic = italic)) }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color(CinematicLyricsConfig.WARM_WHITE_ARGB),
                                checkedTrackColor = glowColor.copy(alpha = 0.8f)
                            ),
                            modifier = Modifier.testTag("cinematic_top_italic_toggle")
                        )
                    }
                }
                CinematicFontPickerRow(
                    fonts = CINEMATIC_TOP_FONTS,
                    selected = cfg.topFont,
                    italic = cfg.topFontItalic,
                    accentColor = glowColor,
                    testTagPrefix = "cinematic_top_font",
                    onSelect = { font ->
                        onUpdateStyle { it.copy(cinematicLyrics = it.cinematicLyrics.copy(topFont = font)) }
                    }
                )

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Fuente principal (Hero)",
                    style = MaterialTheme.typography.labelLarge,
                    color = NexaPureWhite
                )
                Spacer(modifier = Modifier.height(4.dp))
                CinematicFontPickerRow(
                    fonts = CINEMATIC_HERO_FONTS,
                    selected = cfg.heroFont,
                    italic = false,
                    accentColor = glowColor,
                    testTagPrefix = "cinematic_hero_font",
                    onSelect = { font ->
                        onUpdateStyle {
                            it.copy(
                                font = font,
                                cinematicLyrics = it.cinematicLyrics.copy(heroFont = font)
                            )
                        }
                    }
                )

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Fuente inferior (Manuscrito)",
                    style = MaterialTheme.typography.labelLarge,
                    color = NexaPureWhite
                )
                Spacer(modifier = Modifier.height(4.dp))
                CinematicFontPickerRow(
                    fonts = CINEMATIC_BOTTOM_FONTS,
                    selected = cfg.bottomFont,
                    italic = false,
                    accentColor = glowColor,
                    testTagPrefix = "cinematic_bottom_font",
                    onSelect = { font ->
                        onUpdateStyle { it.copy(cinematicLyrics = it.cinematicLyrics.copy(bottomFont = font)) }
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CinematicHighlightSelectorSection(
    cfg: CinematicLyricsConfig,
    phrases: List<LyricPhrase>,
    previewSampleLine: String,
    selectedPhraseIndex: Int,
    onSelectPhraseIndex: (Int) -> Unit,
    accentColor: Color,
    onUpdateHighlights: (String, List<Int>?) -> Unit
) {
    val safeIndex = if (phrases.isNotEmpty()) selectedPhraseIndex.coerceIn(0, phrases.lastIndex) else 0
    val activePhrase = phrases.getOrNull(safeIndex)
    val phraseKey = activePhrase?.id ?: CinematicLyricsConfig.DEMO_PHRASE_KEY

    val activeWords: List<WordTiming> = remember(activePhrase, previewSampleLine) {
        when {
            activePhrase != null && activePhrase.words.isNotEmpty() -> activePhrase.words
            activePhrase != null -> activePhrase.text.split(Regex("\\s+")).filter { it.isNotBlank() }.map {
                WordTiming(text = it, startMs = activePhrase.startMs, endMs = activePhrase.endMs)
            }
            else -> previewSampleLine.split(Regex("\\s+")).filter { it.isNotBlank() }.mapIndexed { idx, w ->
                WordTiming(text = w, startMs = idx * 450L, endMs = (idx + 1) * 450L)
            }
        }
    }

    val manualList = cfg.manualHighlightsByPhraseId[phraseKey]
    val layout = remember(activeWords, manualList) {
        CinematicLyricsLayoutEngine.splitPhrase(activeWords, manualList)
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Palabra protagonista",
                    style = MaterialTheme.typography.labelLarge,
                    color = NexaPureWhite
                )
            }
            if (!manualList.isNullOrEmpty()) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = NexaSurfaceElevated,
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { onUpdateHighlights(phraseKey, null) }
                        .testTag("cinematic_auto_highlight_reset")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.RestartAlt,
                            contentDescription = "Restaurar selección automática",
                            tint = accentColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Auto IA",
                            style = MaterialTheme.typography.labelSmall,
                            color = accentColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Text(
            text = if (manualList.isNullOrEmpty()) {
                "Selección automática IA · Toca una o más palabras para destacarlas manualmente"
            } else {
                "Selección manual activa · Toca Auto IA para volver al análisis automático"
            },
            style = MaterialTheme.typography.labelSmall,
            color = NexaIceGray
        )

        if (phrases.size > 1) {
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                itemsIndexed(phrases, key = { _, p -> p.id }) { idx, phrase ->
                    val isSel = idx == safeIndex
                    val hasManual = !cfg.manualHighlightsByPhraseId[phrase.id].isNullOrEmpty()
                    FilterChip(
                        selected = isSel,
                        onClick = { onSelectPhraseIndex(idx) },
                        label = {
                            Text(
                                text = if (hasManual) "#${idx + 1} ★" else "#${idx + 1}",
                                maxLines = 1
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = accentColor.copy(alpha = 0.25f),
                            selectedLabelColor = NexaPureWhite
                        ),
                        modifier = Modifier.testTag("cinematic_phrase_chip_$idx")
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            activeWords.forEachIndexed { idx, word ->
                val isHero = idx in layout.heroIndices
                val tierPrefix = when {
                    isHero -> "★ "
                    idx < (layout.heroIndices.minOrNull() ?: 0) -> "↑ "
                    else -> "↓ "
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isHero) accentColor.copy(alpha = 0.24f) else NexaVoidBlack.copy(alpha = 0.72f),
                    border = BorderStroke(
                        width = if (isHero) 1.5.dp else 1.dp,
                        color = if (isHero) accentColor else NexaSurfaceBorder
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            val currentSet = (manualList ?: layout.heroIndices.toList()).toMutableSet()
                            if (currentSet.contains(idx)) {
                                if (currentSet.size > 1) {
                                    currentSet.remove(idx)
                                } else {
                                    // Clicking the sole hero word resets back to auto
                                    onUpdateHighlights(phraseKey, null)
                                    return@clickable
                                }
                            } else {
                                currentSet.add(idx)
                            }
                            onUpdateHighlights(phraseKey, currentSet.sorted())
                        }
                        .testTag("cinematic_word_chip_$idx")
                ) {
                    Text(
                        text = "$tierPrefix${word.text}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isHero) FontWeight.Bold else FontWeight.Medium,
                        color = if (isHero) Color(CinematicLyricsConfig.WARM_WHITE_ARGB) else NexaIceGray,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CinematicFontPickerRow(
    fonts: List<SubtitleFont>,
    selected: SubtitleFont,
    italic: Boolean,
    accentColor: Color,
    testTagPrefix: String,
    onSelect: (SubtitleFont) -> Unit
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(fonts, key = { it.name }) { font ->
            val family = remember(font) { FontFamily(Font(font.fontRes)) }
            FilterChip(
                selected = selected == font,
                onClick = { onSelect(font) },
                label = {
                    Text(
                        text = font.label,
                        fontFamily = family,
                        fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal,
                        fontSize = 14.sp,
                        maxLines = 1
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = accentColor.copy(alpha = 0.25f),
                    selectedLabelColor = Color(CinematicLyricsConfig.WARM_WHITE_ARGB)
                ),
                modifier = Modifier.testTag("${testTagPrefix}_${font.name}")
            )
        }
    }
}

@Composable
private fun CinematicSliderRow(
    label: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    accentColor: Color,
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
                color = accentColor
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = Color(CinematicLyricsConfig.WARM_WHITE_ARGB),
                activeTrackColor = accentColor,
                inactiveTrackColor = NexaSurfaceBorder
            ),
            modifier = Modifier.testTag(testTagName)
        )
    }
}
