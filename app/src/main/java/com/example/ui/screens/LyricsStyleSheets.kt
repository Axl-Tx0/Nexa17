package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MovieFilter
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.AspectRatioFormat
import com.example.domain.model.CustomSubtitlePreset
import com.example.domain.model.LyricPhrase
import com.example.domain.model.NexaTextStyleCatalog
import com.example.domain.model.SubtitleAnimation
import com.example.domain.model.SubtitleFont
import com.example.domain.model.SubtitlePosition
import com.example.domain.model.SubtitlePreset
import com.example.domain.model.SubtitleStyle
import com.example.domain.model.TextBackdropStyle
import com.example.domain.model.TextFillStyle
import com.example.domain.model.VideoFitMode
import com.example.ui.components.CinematicLyricsControlPanel
import com.example.ui.components.FlameTextProControlPanel
import com.example.ui.components.InvertedBoldAnimatedThumbnail
import com.example.ui.components.InvertedBoldControlPanel
import com.example.ui.components.NexaColorSelectorRow
import com.example.ui.components.NexaStudioOutlinedButton
import com.example.ui.components.TextStyleCatalogBrowser
import com.example.ui.theme.NexaBrightCyan
import com.example.ui.theme.NexaElectricBlue
import com.example.ui.theme.NexaHairlineBorder
import com.example.ui.theme.NexaIceGray
import com.example.ui.theme.NexaPureWhite
import com.example.ui.theme.NexaSurfaceBorder
import com.example.ui.theme.NexaSurfaceDark
import com.example.ui.theme.NexaSurfaceElevated

internal enum class LyricsToolSheet {
    NONE,
    CATALOG,
    FONT,
    COLOR,
    EFFECTS,
    SETTINGS,
    IMPORT,
    TRANSLATE
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LyricsEditorModalSheet(
    activeSheet: LyricsToolSheet,
    style: SubtitleStyle,
    aspectRatio: AspectRatioFormat,
    videoFitMode: VideoFitMode,
    hasVideo: Boolean,
    rawLyrics: String,
    spanishLyrics: String,
    isOnline: Boolean,
    isTranslating: Boolean,
    translationStatusMessage: String?,
    phrases: List<LyricPhrase>,
    previewSampleLine: String,
    selectedCinematicPhraseIdx: Int,
    onSelectCinematicPhraseIdx: (Int) -> Unit,
    favoriteStyleIds: List<String>,
    recentStyleIds: List<String>,
    onToggleFavoriteStyle: (String) -> Unit,
    onRecordRecentStyle: (String) -> Unit,
    customPresets: List<CustomSubtitlePreset>,
    onSaveCustomPreset: (String) -> Unit,
    onApplyCustomPreset: (CustomSubtitlePreset) -> Unit,
    onDeleteCustomPreset: (String) -> Unit,
    onApplyPreset: (SubtitlePreset) -> Unit,
    onUpdateStyle: ((SubtitleStyle) -> SubtitleStyle) -> Unit,
    onUpdateAspectRatio: (AspectRatioFormat) -> Unit,
    onUpdateVideoFitMode: (VideoFitMode) -> Unit,
    onUpdateLyrics: (String) -> Unit,
    onUpdateSpanishLyrics: (String) -> Unit,
    onTranslateToSpanish: () -> Unit,
    onImportPrimaryTxt: () -> Unit,
    onImportSpanishTxt: () -> Unit,
    onOpenAllFontsGallery: () -> Unit,
    onDismiss: () -> Unit
) {
    if (activeSheet == LyricsToolSheet.NONE) return

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showSavePresetDialog by remember { mutableStateOf(false) }
    var presetNameDraft by remember { mutableStateOf("") }

    if (showSavePresetDialog) {
        AlertDialog(
            onDismissRequest = { showSavePresetDialog = false },
            containerColor = NexaSurfaceElevated,
            title = { Text("Guardar preset personalizado", color = NexaPureWhite) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Guarda la tipografía, colores, brillo, animación y posición actuales para reutilizarlos.",
                        style = MaterialTheme.typography.bodySmall,
                        color = NexaIceGray
                    )
                    OutlinedTextField(
                        value = presetNameDraft,
                        onValueChange = { presetNameDraft = it },
                        singleLine = true,
                        placeholder = { Text("Ej. Mi estilo viral", color = NexaIceGray.copy(alpha = 0.6f)) },
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NexaBrightCyan,
                            unfocusedBorderColor = NexaSurfaceBorder,
                            focusedTextColor = NexaPureWhite,
                            unfocusedTextColor = NexaPureWhite
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_preset_name_input")
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = presetNameDraft.trim().isNotBlank(),
                    onClick = {
                        onSaveCustomPreset(presetNameDraft.trim())
                        presetNameDraft = ""
                        showSavePresetDialog = false
                    },
                    modifier = Modifier.testTag("confirm_save_custom_preset_button")
                ) {
                    Text("Guardar", color = NexaBrightCyan, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSavePresetDialog = false }) {
                    Text("Cancelar", color = NexaIceGray)
                }
            }
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = NexaSurfaceDark,
        contentColor = NexaPureWhite
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp)
        ) {
            when (activeSheet) {
                LyricsToolSheet.CATALOG -> {
                    Text(
                        text = "Estilos (${NexaTextStyleCatalog.allStyles.size})",
                        style = MaterialTheme.typography.titleLarge,
                        color = NexaPureWhite
                    )
                    TextStyleCatalogBrowser(
                        currentStyle = style,
                        favoriteStyleIds = favoriteStyleIds,
                        recentStyleIds = recentStyleIds,
                        onToggleFavorite = onToggleFavoriteStyle,
                        onSelectTemplate = { template ->
                            onRecordRecentStyle(template.id)
                            onUpdateStyle { current ->
                                template.style.copy(
                                    showSpanishSubtitle = current.showSpanishSubtitle,
                                    spanishColorArgb = current.spanishColorArgb
                                )
                            }
                        }
                    )
                    HorizontalDivider(color = NexaHairlineBorder)
                    Text("Presets rápidos (${SubtitlePreset.entries.size})", style = MaterialTheme.typography.labelLarge, color = NexaPureWhite)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(SubtitlePreset.entries) { preset ->
                            FilterChip(
                                selected = style.preset == preset,
                                onClick = { onApplyPreset(preset) },
                                label = { Text(preset.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NexaElectricBlue,
                                    selectedLabelColor = NexaPureWhite
                                ),
                                modifier = Modifier.testTag("style_preset_${preset.name}")
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Mis presets (${customPresets.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = NexaPureWhite
                        )
                        TextButton(
                            onClick = {
                                presetNameDraft = ""
                                showSavePresetDialog = true
                            },
                            modifier = Modifier.testTag("save_custom_preset_button")
                        ) {
                            Icon(Icons.Default.BookmarkAdd, contentDescription = null, tint = NexaBrightCyan, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Guardar actual", color = NexaBrightCyan, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    if (customPresets.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(customPresets, key = { it.id }) { saved ->
                                FilterChip(
                                    selected = false,
                                    onClick = { onApplyCustomPreset(saved) },
                                    label = { Text(saved.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    trailingIcon = {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .size(28.dp)
                                                .clickable { onDeleteCustomPreset(saved.id) }
                                                .testTag("delete_custom_preset_${saved.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Eliminar preset ${saved.name}",
                                                tint = NexaIceGray,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = NexaSurfaceElevated,
                                        labelColor = NexaPureWhite
                                    ),
                                    modifier = Modifier.testTag("custom_preset_chip_${saved.id}")
                                )
                            }
                        }
                    }
                }

                LyricsToolSheet.FONT -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Tipografía (${SubtitleFont.entries.size})",
                            style = MaterialTheme.typography.titleLarge,
                            color = NexaPureWhite
                        )
                        TextButton(
                            onClick = onOpenAllFontsGallery,
                            modifier = Modifier.testTag("style_open_all_fonts_button")
                        ) {
                            Icon(Icons.Default.GridView, contentDescription = null, tint = NexaBrightCyan, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Ver todas", color = NexaBrightCyan, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(SubtitleFont.entries) { font ->
                            val previewFamily = remember(font) { FontFamily(Font(font.fontRes)) }
                            val chipFontSize = when (font) {
                                SubtitleFont.PRESS_START_2P -> 9.sp
                                SubtitleFont.SILKSCREEN, SubtitleFont.RUBIK_MONO_ONE, SubtitleFont.ROCK_SALT, SubtitleFont.TOURNEY -> 11.sp
                                else -> 13.sp
                            }
                            FilterChip(
                                selected = style.font == font,
                                onClick = { onUpdateStyle { it.copy(font = font) } },
                                label = { Text(font.label, fontFamily = previewFamily, fontSize = chipFontSize) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NexaElectricBlue.copy(alpha = 0.35f),
                                    selectedLabelColor = NexaBrightCyan
                                ),
                                modifier = Modifier.testTag("style_font_${font.name}")
                            )
                        }
                    }
                    SheetSliderRow(
                        label = "Tamaño de letra",
                        valueLabel = "${style.fontSizeSp.toInt()} sp",
                        value = style.fontSizeSp,
                        valueRange = 22f..60f,
                        onValueChange = { size -> onUpdateStyle { it.copy(fontSizeSp = size) } }
                    )
                    SheetToggleRow(
                        label = "Mostrar en MAYÚSCULAS",
                        checked = style.uppercase,
                        onCheckedChange = { up -> onUpdateStyle { it.copy(uppercase = up) } }
                    )
                    SheetSliderRow(
                        label = "Inclinación (itálica / skew)",
                        valueLabel = String.format("%+.2f", style.skewX),
                        value = style.skewX.coerceIn(-0.25f, 0.15f),
                        valueRange = -0.25f..0.15f,
                        onValueChange = { skew -> onUpdateStyle { it.copy(skewX = skew) } }
                    )
                    SheetSliderRow(
                        label = "Espaciado entre letras",
                        valueLabel = String.format("%+.2f em", style.letterSpacingEm),
                        value = style.letterSpacingEm.coerceIn(-0.02f, 0.20f),
                        valueRange = -0.02f..0.20f,
                        onValueChange = { spacing -> onUpdateStyle { it.copy(letterSpacingEm = spacing) } }
                    )
                }

                LyricsToolSheet.COLOR -> {
                    Text(
                        text = "Color y acabados",
                        style = MaterialTheme.typography.titleLarge,
                        color = NexaPureWhite
                    )
                    NexaColorSelectorRow(
                        title = "Color principal",
                        selectedArgb = style.primaryColorArgb,
                        onColorSelected = { argb -> onUpdateStyle { it.copy(primaryColorArgb = argb) } },
                        testTagPrefix = "style_primary_color"
                    )
                    NexaColorSelectorRow(
                        title = "Color resaltado / efecto",
                        selectedArgb = style.highlightColorArgb,
                        onColorSelected = { argb -> onUpdateStyle { it.copy(highlightColorArgb = argb) } },
                        testTagPrefix = "style_highlight_color"
                    )
                    NexaColorSelectorRow(
                        title = "Color secundario / 3er tono",
                        selectedArgb = style.accentColorArgb,
                        onColorSelected = { argb -> onUpdateStyle { it.copy(accentColorArgb = argb) } },
                        testTagPrefix = "style_accent"
                    )
                    Text("Tipo de relleno", style = MaterialTheme.typography.labelLarge, color = NexaPureWhite)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(TextFillStyle.entries) { fill ->
                            FilterChip(
                                selected = style.textFillStyle == fill,
                                onClick = { onUpdateStyle { it.copy(textFillStyle = fill) } },
                                label = { Text(fill.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NexaElectricBlue.copy(alpha = 0.35f),
                                    selectedLabelColor = NexaBrightCyan
                                ),
                                modifier = Modifier.testTag("style_fill_${fill.name}")
                            )
                        }
                    }
                    SheetToggleRow(
                        label = "Contorno (stroke)",
                        checked = style.outlineEnabled,
                        onCheckedChange = { on -> onUpdateStyle { it.copy(outlineEnabled = on) } }
                    )
                    if (style.outlineEnabled) {
                        SheetSliderRow(
                            label = "Grosor de contorno",
                            valueLabel = "${style.outlineWidthDp.toInt()} px",
                            value = style.outlineWidthDp,
                            valueRange = 1f..10f,
                            onValueChange = { w -> onUpdateStyle { it.copy(outlineWidthDp = w) } }
                        )
                        NexaColorSelectorRow(
                            title = "Color de contorno",
                            selectedArgb = style.outlineColorArgb,
                            onColorSelected = { argb -> onUpdateStyle { it.copy(outlineColorArgb = argb) } },
                            testTagPrefix = "style_outline_color"
                        )
                    }
                    SheetToggleRow(
                        label = "Sombra / brillo",
                        checked = style.shadowEnabled,
                        onCheckedChange = { on -> onUpdateStyle { it.copy(shadowEnabled = on) } }
                    )
                    if (style.shadowEnabled) {
                        SheetSliderRow(
                            label = "Radio de sombra",
                            valueLabel = "${style.shadowRadiusDp.toInt()} px",
                            value = style.shadowRadiusDp,
                            valueRange = 2f..22f,
                            onValueChange = { r -> onUpdateStyle { it.copy(shadowRadiusDp = r) } }
                        )
                        NexaColorSelectorRow(
                            title = "Color de sombra / brillo",
                            selectedArgb = style.shadowColorArgb,
                            onColorSelected = { argb -> onUpdateStyle { it.copy(shadowColorArgb = argb) } },
                            testTagPrefix = "style_shadow_color",
                            allowAlpha = true
                        )
                    }
                }

                LyricsToolSheet.EFFECTS -> {
                    Text(
                        text = "Efectos y animaciones (${SubtitleAnimation.entries.size})",
                        style = MaterialTheme.typography.titleLarge,
                        color = NexaPureWhite
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(SubtitleAnimation.entries) { anim ->
                            val animIcon = when (anim) {
                                SubtitleAnimation.FLAME_PRO,
                                SubtitleAnimation.FIRE_EMBERS -> Icons.Default.LocalFireDepartment
                                SubtitleAnimation.GLITCH_RGB,
                                SubtitleAnimation.VHS_RETRO,
                                SubtitleAnimation.HOLOGRAM_SCAN,
                                SubtitleAnimation.CRT_SCANLINE,
                                SubtitleAnimation.CYBER_GRID -> Icons.Default.BlurOn
                                SubtitleAnimation.ELECTRIC_LIGHTNING,
                                SubtitleAnimation.SHAKE_BASS,
                                SubtitleAnimation.LASER_BEAM -> Icons.Default.Bolt
                                SubtitleAnimation.CHROME_SHINE,
                                SubtitleAnimation.CHROME_WAVE,
                                SubtitleAnimation.GOLD_LUXURY,
                                SubtitleAnimation.GOLD_SPARKLE,
                                SubtitleAnimation.RAINBOW_FLOW,
                                SubtitleAnimation.ICE_FROST,
                                SubtitleAnimation.STARDUST_GALAXY,
                                SubtitleAnimation.DIAMOND_GLINT -> Icons.Default.AutoAwesome
                                SubtitleAnimation.NEON_PULSE,
                                SubtitleAnimation.NEON_FLICKER,
                                SubtitleAnimation.SPOTLIGHT_SWEEP,
                                SubtitleAnimation.MIRROR_REFLECT -> Icons.Default.LightMode
                                SubtitleAnimation.WAVE_FLOAT,
                                SubtitleAnimation.LIQUID_MELT,
                                SubtitleAnimation.BLOOD_DRIP,
                                SubtitleAnimation.GRAFFITI_SPRAY,
                                SubtitleAnimation.SMOKE_MIST,
                                SubtitleAnimation.ECHO_TRAIL -> Icons.Default.Waves
                                SubtitleAnimation.TYPEWRITER,
                                SubtitleAnimation.MATRIX_RAIN -> Icons.Default.Keyboard
                                SubtitleAnimation.CINEMATIC_GLOW -> Icons.Default.MovieFilter
                                SubtitleAnimation.INVERTED_DIFF -> Icons.Default.Contrast
                                else -> null
                            }
                            FilterChip(
                                selected = style.animation == anim,
                                onClick = {
                                    onUpdateStyle { current ->
                                        when (anim) {
                                            SubtitleAnimation.FLAME_PRO -> current.copy(
                                                animation = anim,
                                                flameEnabled = true,
                                                cinematicLyrics = current.cinematicLyrics.copy(enabled = false),
                                                invertedBold = current.invertedBold.copy(enabled = false)
                                            )
                                            SubtitleAnimation.CINEMATIC_GLOW -> current.copy(
                                                animation = anim,
                                                preset = SubtitlePreset.CINEMATIC_LYRICS,
                                                flameEnabled = false,
                                                cinematicLyrics = current.cinematicLyrics.copy(enabled = true),
                                                invertedBold = current.invertedBold.copy(enabled = false)
                                            )
                                            SubtitleAnimation.INVERTED_DIFF -> current.copy(
                                                animation = anim,
                                                preset = SubtitlePreset.INVERTED_BOLD,
                                                font = SubtitleFont.ARCHIVO_BLACK,
                                                primaryColorArgb = 0xFFFFFFFFL,
                                                outlineEnabled = false,
                                                outlineWidthDp = 0f,
                                                shadowEnabled = false,
                                                shadowRadiusDp = 0f,
                                                uppercase = true,
                                                flameEnabled = false,
                                                cinematicLyrics = current.cinematicLyrics.copy(enabled = false),
                                                invertedBold = current.invertedBold.copy(enabled = true)
                                            )
                                            else -> current.copy(
                                                animation = anim,
                                                flameEnabled = false,
                                                cinematicLyrics = current.cinematicLyrics.copy(enabled = false),
                                                invertedBold = current.invertedBold.copy(enabled = false)
                                            )
                                        }
                                    }
                                },
                                leadingIcon = animIcon?.let { iconVec ->
                                    { Icon(iconVec, contentDescription = null, modifier = Modifier.size(15.dp)) }
                                },
                                label = { Text(anim.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NexaElectricBlue.copy(alpha = 0.35f),
                                    selectedLabelColor = NexaBrightCyan,
                                    selectedLeadingIconColor = NexaBrightCyan
                                ),
                                modifier = Modifier.testTag("style_anim_${anim.name}")
                            )
                        }
                    }

                    InvertedBoldAnimatedThumbnail(
                        selected = style.isInvertedBoldActive,
                        onClick = { onApplyPreset(SubtitlePreset.INVERTED_BOLD) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(82.dp)
                    )
                    InvertedBoldControlPanel(
                        style = style,
                        onUpdateStyle = onUpdateStyle
                    )
                    CinematicLyricsControlPanel(
                        style = style,
                        phrases = phrases,
                        previewSampleLine = previewSampleLine,
                        selectedPhraseIndex = selectedCinematicPhraseIdx.coerceIn(0, (phrases.size - 1).coerceAtLeast(0)),
                        onSelectPhraseIndex = onSelectCinematicPhraseIdx,
                        onUpdateStyle = onUpdateStyle
                    )
                    FlameTextProControlPanel(
                        style = style,
                        onUpdateStyle = onUpdateStyle
                    )
                    SheetSliderRow(
                        label = "Velocidad de animación",
                        valueLabel = String.format("%.2fx", style.effectSpeed),
                        value = style.effectSpeed.coerceIn(0.4f, 2.0f),
                        valueRange = 0.4f..2.0f,
                        onValueChange = { speed -> onUpdateStyle { it.copy(effectSpeed = speed) } }
                    )
                }

                LyricsToolSheet.SETTINGS -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Ajustes de subtítulos",
                            style = MaterialTheme.typography.titleLarge,
                            color = NexaPureWhite
                        )
                        TextButton(
                            onClick = {
                                onUpdateStyle {
                                    it.copy(
                                        textFillStyle = TextFillStyle.SOLID,
                                        backdropStyle = TextBackdropStyle.NONE,
                                        extrude3dDepthDp = 0f,
                                        skewX = 0f,
                                        letterSpacingEm = 0f,
                                        effectSpeed = 1f
                                    )
                                }
                            },
                            modifier = Modifier.testTag("style_reset_finishes_button")
                        ) {
                            Text("Restablecer", color = NexaBrightCyan, fontSize = 12.sp)
                        }
                    }

                    Text("Posición", style = MaterialTheme.typography.labelLarge, color = NexaPureWhite)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        SubtitlePosition.entries.forEach { pos ->
                            FilterChip(
                                selected = style.position == pos,
                                onClick = {
                                    onUpdateStyle { it.copy(position = pos, verticalOffsetPercent = pos.defaultYPercent) }
                                },
                                label = { Text(pos.label, maxLines = 1) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    SheetSliderRow(
                        label = "Altura vertical",
                        valueLabel = "${(style.verticalOffsetPercent * 100).toInt()}%",
                        value = style.verticalOffsetPercent,
                        valueRange = 0.14f..0.88f,
                        onValueChange = { y -> onUpdateStyle { it.copy(verticalOffsetPercent = y) } }
                    )
                    Text("Formato", style = MaterialTheme.typography.labelLarge, color = NexaPureWhite)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        AspectRatioFormat.entries.forEach { fmt ->
                            FilterChip(
                                selected = aspectRatio == fmt,
                                onClick = { onUpdateAspectRatio(fmt) },
                                label = { Text(fmt.ratioLabel) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    if (hasVideo) {
                        Text("Encuadre de video", style = MaterialTheme.typography.labelLarge, color = NexaPureWhite)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            VideoFitMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = videoFitMode == mode,
                                    onClick = { onUpdateVideoFitMode(mode) },
                                    label = { Text(mode.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = NexaElectricBlue.copy(alpha = 0.35f),
                                        selectedLabelColor = NexaBrightCyan
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("style_fit_${mode.name}")
                                )
                            }
                        }
                    }
                    Text("Fondo / marco de texto", style = MaterialTheme.typography.labelLarge, color = NexaPureWhite)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(TextBackdropStyle.entries) { backdrop ->
                            FilterChip(
                                selected = style.backdropStyle == backdrop,
                                onClick = { onUpdateStyle { it.copy(backdropStyle = backdrop) } },
                                label = { Text(backdrop.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NexaElectricBlue.copy(alpha = 0.35f),
                                    selectedLabelColor = NexaBrightCyan
                                ),
                                modifier = Modifier.testTag("style_backdrop_${backdrop.name}")
                            )
                        }
                    }
                    SheetSliderRow(
                        label = "Relieve 3D (extrusión)",
                        valueLabel = if (style.extrude3dDepthDp <= 0.1f) "Off" else String.format("%.1f dp", style.extrude3dDepthDp),
                        value = style.extrude3dDepthDp.coerceIn(0f, 8f),
                        valueRange = 0f..8f,
                        onValueChange = { depth -> onUpdateStyle { it.copy(extrude3dDepthDp = depth) } }
                    )
                    HorizontalDivider(color = NexaHairlineBorder)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Mis presets (${customPresets.size})", style = MaterialTheme.typography.labelLarge, color = NexaPureWhite)
                        TextButton(
                            onClick = {
                                presetNameDraft = ""
                                showSavePresetDialog = true
                            }
                        ) {
                            Icon(Icons.Default.BookmarkAdd, contentDescription = null, tint = NexaBrightCyan, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Guardar", color = NexaBrightCyan)
                        }
                    }
                    if (customPresets.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(customPresets, key = { it.id }) { saved ->
                                FilterChip(
                                    selected = false,
                                    onClick = { onApplyCustomPreset(saved) },
                                    label = { Text(saved.name, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                )
                            }
                        }
                    }
                }

                LyricsToolSheet.IMPORT -> {
                    Text(
                        text = "Importar y editar letra",
                        style = MaterialTheme.typography.titleLarge,
                        color = NexaPureWhite
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        NexaStudioOutlinedButton(
                            text = "Archivo .TXT / .LRC / .SRT",
                            leadingIcon = Icons.Default.UploadFile,
                            iconTint = NexaBrightCyan,
                            onClick = onImportPrimaryTxt,
                            testTagName = "import_txt_lyrics_button",
                            modifier = Modifier.weight(1f)
                        )
                        if (rawLyrics.isNotBlank()) {
                            IconButton(
                                onClick = { onUpdateLyrics("") },
                                modifier = Modifier.testTag("clear_lyrics_button")
                            ) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Limpiar letra", tint = NexaIceGray)
                            }
                        }
                    }
                    OutlinedTextField(
                        value = rawLyrics,
                        onValueChange = onUpdateLyrics,
                        placeholder = {
                            Text(
                                "Pegá o editá la letra completa (una línea por frase)...",
                                color = NexaIceGray.copy(alpha = 0.6f)
                            )
                        },
                        minLines = 6,
                        maxLines = 14,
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
                            .testTag("lyrics_text_input")
                    )
                }

                LyricsToolSheet.TRANSLATE -> {
                    Text(
                        text = "Traducción y subtítulo en español",
                        style = MaterialTheme.typography.titleLarge,
                        color = NexaPureWhite
                    )
                    SheetToggleRow(
                        label = "Mostrar traducción en el video",
                        checked = style.showSpanishSubtitle,
                        onCheckedChange = { show -> onUpdateStyle { it.copy(showSpanishSubtitle = show) } }
                    )
                    if (isTranslating) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                color = NexaBrightCyan,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = translationStatusMessage ?: "Traduciendo letra al español...",
                                style = MaterialTheme.typography.bodySmall,
                                color = NexaBrightCyan
                            )
                        }
                    } else {
                        NexaStudioOutlinedButton(
                            text = if (isOnline) "Traducir letra al español con IA" else "Traducir (requiere Internet)",
                            leadingIcon = if (isOnline) Icons.Default.AutoAwesome else Icons.Default.Translate,
                            iconTint = NexaBrightCyan,
                            enabled = rawLyrics.isNotBlank() && isOnline,
                            onClick = onTranslateToSpanish,
                            testTagName = "translate_spanish_ai_button",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        NexaStudioOutlinedButton(
                            text = "Importar español .TXT",
                            leadingIcon = Icons.Default.UploadFile,
                            borderColor = NexaHairlineBorder,
                            iconTint = NexaBrightCyan,
                            onClick = onImportSpanishTxt,
                            testTagName = "import_txt_spanish_lyrics_button",
                            modifier = Modifier.weight(1f)
                        )
                        if (spanishLyrics.isNotBlank()) {
                            IconButton(
                                onClick = { onUpdateSpanishLyrics("") },
                                modifier = Modifier.testTag("clear_spanish_lyrics_button")
                            ) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Limpiar español", tint = NexaIceGray)
                            }
                        }
                    }
                    OutlinedTextField(
                        value = spanishLyrics,
                        onValueChange = onUpdateSpanishLyrics,
                        placeholder = {
                            Text(
                                "Escribí o pegá la letra en español (una línea por frase)...",
                                color = NexaIceGray.copy(alpha = 0.6f)
                            )
                        },
                        minLines = 5,
                        maxLines = 12,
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
                            .testTag("spanish_lyrics_text_input")
                    )
                }

                LyricsToolSheet.NONE -> Unit
            }
        }
    }
}

@Composable
internal fun EditVerseDialog(
    index: Int,
    totalCount: Int,
    initialText: String,
    initialSpanish: String,
    isNewVerse: Boolean,
    onSave: (String, String) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    var draftText by remember(index, initialText) { mutableStateOf(initialText) }
    var draftSpanish by remember(index, initialSpanish) { mutableStateOf(initialSpanish) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NexaSurfaceElevated,
        title = {
            Text(
                text = if (isNewVerse) "Agregar verso" else "Editar verso ${String.format("%02d", index + 1)}",
                color = NexaPureWhite
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = draftText,
                    onValueChange = { draftText = it.replace("\n", " ") },
                    label = { Text("Letra principal") },
                    singleLine = false,
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NexaBrightCyan,
                        unfocusedBorderColor = NexaSurfaceBorder,
                        focusedTextColor = NexaPureWhite,
                        unfocusedTextColor = NexaPureWhite
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_verse_text_input")
                )
                OutlinedTextField(
                    value = draftSpanish,
                    onValueChange = { draftSpanish = it.replace("\n", " ") },
                    label = { Text("Traducción al español (opcional)") },
                    singleLine = false,
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NexaBrightCyan,
                        unfocusedBorderColor = NexaSurfaceBorder,
                        focusedTextColor = NexaPureWhite,
                        unfocusedTextColor = NexaPureWhite
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_verse_spanish_input")
                )
                if (!isNewVerse) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        IconButton(
                            onClick = onMoveUp,
                            enabled = index > 0,
                            modifier = Modifier.testTag("verse_move_up_button")
                        ) {
                            Icon(Icons.Default.ArrowUpward, contentDescription = "Subir verso", tint = if (index > 0) NexaBrightCyan else NexaIceGray.copy(alpha = 0.35f))
                        }
                        IconButton(
                            onClick = onMoveDown,
                            enabled = index < totalCount - 1,
                            modifier = Modifier.testTag("verse_move_down_button")
                        ) {
                            Icon(Icons.Default.ArrowDownward, contentDescription = "Bajar verso", tint = if (index < totalCount - 1) NexaBrightCyan else NexaIceGray.copy(alpha = 0.35f))
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.testTag("verse_delete_button")
                        ) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Eliminar verso", tint = Color(0xFFF87171))
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = draftText.isNotBlank(),
                onClick = { onSave(draftText.trim(), draftSpanish.trim()) },
                modifier = Modifier.testTag("edit_verse_save_button")
            ) {
                Text(if (isNewVerse) "Agregar" else "Guardar", color = NexaBrightCyan, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = NexaIceGray)
            }
        }
    )
}

@Composable
internal fun SheetSliderRow(
    label: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = NexaIceGray)
            Text(valueLabel, style = MaterialTheme.typography.labelMedium, color = NexaBrightCyan)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = NexaBrightCyan,
                activeTrackColor = NexaElectricBlue,
                inactiveTrackColor = NexaSurfaceElevated
            )
        )
    }
}

@Composable
internal fun SheetToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = NexaPureWhite)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = NexaPureWhite,
                checkedTrackColor = NexaElectricBlue
            )
        )
    }
}
