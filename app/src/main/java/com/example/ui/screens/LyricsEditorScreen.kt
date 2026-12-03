package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.AspectRatioFormat
import com.example.domain.model.NexaTextStyleCatalog
import com.example.domain.model.SubtitleAnimation
import com.example.domain.model.SubtitleFont
import com.example.domain.model.SubtitlePosition
import com.example.domain.model.SubtitlePreset
import com.example.domain.model.SubtitleStyle
import com.example.domain.model.TextBackdropStyle
import com.example.domain.model.TextFillStyle
import com.example.domain.model.VideoProject
import com.example.ui.components.FlameTextProControlPanel
import com.example.ui.components.LyricOverlayCanvas
import com.example.ui.components.NexaCard
import com.example.ui.components.NexaPrimaryButton
import com.example.ui.components.NexaSecondaryButton
import com.example.ui.components.NexaTopBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.TextStyleCatalogBrowser
import com.example.ui.components.WorkflowStepStrip
import com.example.ui.theme.NexaBrightCyan
import com.example.ui.theme.NexaElectricBlue
import com.example.ui.theme.NexaIceGray
import com.example.ui.theme.NexaPureWhite
import com.example.ui.theme.NexaSurfaceBorder
import com.example.ui.theme.NexaSurfaceElevated
import com.example.ui.theme.NexaVoidBlack
import kotlinx.coroutines.delay

@Composable
fun LyricsEditorScreen(
    project: VideoProject,
    isOnline: Boolean,
    isTranslating: Boolean,
    onBack: () -> Unit,
    onStepNavigate: (Int) -> Unit,
    onUpdateLyrics: (String) -> Unit,
    onUpdateSpanishLyrics: (String) -> Unit,
    onTranslateToSpanish: () -> Unit,
    onApplyPreset: (SubtitlePreset) -> Unit,
    onUpdateStyle: ((SubtitleStyle) -> SubtitleStyle) -> Unit,
    onUpdateAspectRatio: (AspectRatioFormat) -> Unit,
    favoriteStyleIds: List<String> = emptyList(),
    recentStyleIds: List<String> = emptyList(),
    onToggleFavoriteStyle: (String) -> Unit = {},
    onRecordRecentStyle: (String) -> Unit = {},
    onProceedToSync: () -> Unit
) {
    val context = LocalContext.current
    val txtImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val content = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (!content.isNullOrBlank()) {
                // Strip optional LRC tags if user imports an .lrc file
                val clean = content.replace(Regex("\\[\\d{1,2}:\\d{2}(\\.\\d{1,3})?]"), "").trim()
                onUpdateLyrics(clean)
            }
        }
    }

    val spanishTxtImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val content = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (!content.isNullOrBlank()) {
                val clean = content.replace(Regex("\\[\\d{1,2}:\\d{2}(\\.\\d{1,3})?]"), "").trim()
                onUpdateSpanishLyrics(clean)
            }
        }
    }

    val lineCount = project.rawLyrics.lines().count { it.isNotBlank() }
    val spanishLineCount = project.spanishLyrics.lines().count { it.isNotBlank() }
    val wordCount = project.rawLyrics.split(Regex("\\s+")).count { it.isNotBlank() }
    val previewSampleLine = project.rawLyrics.lines().firstOrNull { it.isNotBlank() }
        ?: if (project.subtitleStyle.isFlameProActive) {
            "CAN YOU BAIL ME OUT"
        } else {
            "NEXA17 sincroniza tu voz cantada"
        }
    val previewSampleSpanish = project.spanishLyrics.lines().firstOrNull { it.isNotBlank() }
    val spanishSwatches = listOf(0xFFBAE6FD, 0xFF38BDF8, 0xFFFFFFFF, 0xFFFDE047, 0xFFF472B6, 0xFF34D399)

    Scaffold(
        containerColor = NexaVoidBlack,
        topBar = {
            NexaTopBar(
                title = "Editor de letras y estilo",
                subtitle = "$lineCount frases · $wordCount palabras",
                onBack = onBack
            )
        }
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = innerPadding.calculateTopPadding() + 4.dp,
                bottom = innerPadding.calculateBottomPadding() + 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .background(NexaVoidBlack)
                .testTag("lyrics_editor_screen")
        ) {
            item {
                WorkflowStepStrip(currentStep = 2, onStepClick = onStepNavigate)
            }

            // Paste Primary Lyrics Card (English / Sung Language)
            item {
                NexaCard {
                    SectionHeader(
                        title = "Letra principal (Inglés / idioma cantado)",
                        subtitle = "Una línea por frase o verso · Esta letra se sincroniza con la voz",
                        trailing = {
                            Row {
                                TextButton(
                                    onClick = { txtImportLauncher.launch(arrayOf("text/plain", "*/*")) },
                                    modifier = Modifier.testTag("import_txt_lyrics_button")
                                ) {
                                    Icon(Icons.Default.UploadFile, contentDescription = null, tint = NexaBrightCyan, modifier = Modifier.size(16.dp))
                                    Text(" .TXT", color = NexaBrightCyan)
                                }
                                if (project.rawLyrics.isNotBlank()) {
                                    TextButton(
                                        onClick = { onUpdateLyrics("") },
                                        modifier = Modifier.testTag("clear_lyrics_button")
                                    ) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Limpiar letra", tint = NexaIceGray, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = project.rawLyrics,
                        onValueChange = onUpdateLyrics,
                        placeholder = {
                            Text(
                                "Pega aquí la letra original (ej. en inglés)...\nCada salto de línea será una frase en pantalla.",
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
                            .testTag("lyrics_text_input")
                    )
                }
            }

            // Dedicated Spanish Lyrics / Bilingual Subtitle Card
            item {
                NexaCard(highlighted = project.spanishLyrics.isNotBlank()) {
                    SectionHeader(
                        title = "Letra en español / Traducción (Opcional)",
                        subtitle = if (spanishLineCount > 0) {
                            "$spanishLineCount / $lineCount líneas · Aparecerá debajo de la letra principal"
                        } else {
                            "Agrega la letra en español línea por línea para videos bilingües (EN + ES)"
                        },
                        trailing = {
                            Row {
                                TextButton(
                                    onClick = { spanishTxtImportLauncher.launch(arrayOf("text/plain", "*/*")) },
                                    modifier = Modifier.testTag("import_txt_spanish_lyrics_button")
                                ) {
                                    Icon(Icons.Default.UploadFile, contentDescription = null, tint = NexaBrightCyan, modifier = Modifier.size(16.dp))
                                    Text(" .TXT", color = NexaBrightCyan)
                                }
                                if (project.spanishLyrics.isNotBlank()) {
                                    TextButton(
                                        onClick = { onUpdateSpanishLyrics("") },
                                        modifier = Modifier.testTag("clear_spanish_lyrics_button")
                                    ) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Limpiar letra en español", tint = NexaIceGray, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = project.spanishLyrics,
                        onValueChange = onUpdateSpanishLyrics,
                        placeholder = {
                            Text(
                                "Escribe o pega aquí la letra en español (mismo número de líneas que la letra principal)...",
                                color = NexaIceGray.copy(alpha = 0.6f)
                            )
                        },
                        minLines = 4,
                        maxLines = 10,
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

                    Spacer(modifier = Modifier.height(10.dp))

                    if (isTranslating) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(vertical = 6.dp)
                        ) {
                            CircularProgressIndicator(
                                color = NexaBrightCyan,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Traduciendo letra al español con IA...",
                                style = MaterialTheme.typography.bodySmall,
                                color = NexaBrightCyan
                            )
                        }
                    } else {
                        NexaSecondaryButton(
                            text = if (isOnline) "Traducir letra al español con IA" else "Traducir con IA (requiere Internet)",
                            icon = if (isOnline) Icons.Default.AutoAwesome else Icons.Default.Translate,
                            enabled = project.rawLyrics.isNotBlank() && isOnline,
                            onClick = onTranslateToSpanish,
                            testTagName = "translate_spanish_ai_button",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    StyleToggleRow(
                        label = "Mostrar traducción en español en el video",
                        checked = project.subtitleStyle.showSpanishSubtitle,
                        onCheckedChange = { show -> onUpdateStyle { it.copy(showSpanishSubtitle = show) } }
                    )

                    if (project.subtitleStyle.showSpanishSubtitle) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Color de letra en español", style = MaterialTheme.typography.labelLarge, color = NexaPureWhite)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            spanishSwatches.forEach { argb ->
                                val selected = project.subtitleStyle.spanishColorArgb == argb
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(Color(argb))
                                        .border(
                                            width = if (selected) 2.5.dp else 1.dp,
                                            color = if (selected) NexaPureWhite else NexaSurfaceBorder,
                                            shape = CircleShape
                                        )
                                        .clickable { onUpdateStyle { it.copy(spanishColorArgb = argb) } }
                                )
                            }
                        }
                    }
                }
            }

            // Isolated Live Style Preview Stage (30fps clock scoped locally to avoid recomposing inputs/sliders)
            item {
                IsolatedLyricPreviewCard(
                    style = project.subtitleStyle,
                    previewSampleLine = previewSampleLine,
                    previewSampleSpanish = previewSampleSpanish
                )
            }

            // Full Subtitle Style Controls (Presets, Fonts, Colors, Outline, Shadow, Animation, Position, Size, Aspect)
            item {
                SubtitleStyleEditorCard(
                    style = project.subtitleStyle,
                    aspectRatio = project.aspectRatio,
                    onApplyPreset = onApplyPreset,
                    onUpdateStyle = onUpdateStyle,
                    onUpdateAspectRatio = onUpdateAspectRatio,
                    favoriteStyleIds = favoriteStyleIds,
                    recentStyleIds = recentStyleIds,
                    onToggleFavoriteStyle = onToggleFavoriteStyle,
                    onRecordRecentStyle = onRecordRecentStyle
                )
            }

            item {
                NexaPrimaryButton(
                    text = "IR A SINCRONIZAR",
                    icon = Icons.Default.GraphicEq,
                    enabled = project.rawLyrics.isNotBlank() || project.spanishLyrics.isNotBlank(),
                    onClick = onProceedToSync,
                    testTagName = "lyrics_go_to_sync_button",
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun IsolatedLyricPreviewCard(
    style: SubtitleStyle,
    previewSampleLine: String,
    previewSampleSpanish: String?
) {
    // Monotonic clock keeps flames burning continuously with zero loop jump at 3.6s
    var monotonicMs by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        while (true) {
            monotonicMs += 33L
            delay(33L)
        }
    }
    val demoCycleMs = monotonicMs % 3600L

    NexaCard(highlighted = true) {
        SectionHeader(
            title = "Vista previa de subtítulos",
            subtitle = buildString {
                append("${style.preset.label} · ${style.font.label}")
                if (style.isFlameProActive) {
                    append(" · Fuego ${style.flameColorPreset.label}")
                }
                if (!previewSampleSpanish.isNullOrBlank() && style.showSpanishSubtitle) {
                    append(" · Bilingüe")
                }
            }
        )
        Spacer(modifier = Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (style.isFlameProActive) 224.dp else 190.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF040A17), Color(0xFF0A1D3D), Color(0xFF05080F))
                    )
                )
                .border(1.dp, NexaSurfaceBorder, RoundedCornerShape(14.dp))
                .testTag("lyrics_live_preview_box")
        ) {
            LyricOverlayCanvas(
                currentTimeMs = demoCycleMs,
                phrases = emptyList(),
                style = style,
                demoFallbackText = previewSampleLine,
                demoFallbackSpanish = previewSampleSpanish,
                effectTimeMs = monotonicMs,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun SubtitleStyleEditorCard(
    style: SubtitleStyle,
    aspectRatio: AspectRatioFormat,
    onApplyPreset: (SubtitlePreset) -> Unit,
    onUpdateStyle: ((SubtitleStyle) -> SubtitleStyle) -> Unit,
    onUpdateAspectRatio: (AspectRatioFormat) -> Unit,
    favoriteStyleIds: List<String> = emptyList(),
    recentStyleIds: List<String> = emptyList(),
    onToggleFavoriteStyle: (String) -> Unit = {},
    onRecordRecentStyle: (String) -> Unit = {}
) {
    val textSwatches = listOf(0xFFFFFFFF, 0xFFE2E8F0, 0xFFB2ECFF, 0xFFFDE047, 0xFFFFB6E6, 0xFF86EFAC, 0xFFDDD6FE)
    val highlightSwatches = listOf(0xFF00E5FF, 0xFF1F75FF, 0xFFFF2E93, 0xFFA855F7, 0xFFFF7A00, 0xFFFACC15, 0xFF00E676, 0xFFFFFFFF)
    val accentSwatches = listOf(0xFFA855F7, 0xFF00E5FF, 0xFFFF2E93, 0xFFFFD600, 0xFF00E676, 0xFFFF5500, 0xFF38BDF8, 0xFFFFFFFF)

    NexaCard {
        SectionHeader(
            title = "Estilos de subtítulos",
            subtitle = "${NexaTextStyleCatalog.allStyles.size} estilos Pro · ${SubtitleFont.entries.size} tipografías · ${SubtitleAnimation.entries.size} efectos animados en vista previa y MP4"
        )
        Spacer(modifier = Modifier.height(12.dp))

        // Searchable & categorized 1,050-style studio catalog browser with Favorites & Recents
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

        Spacer(modifier = Modifier.height(14.dp))

        // Quick Presets Strip (FLAME TEXT PRO + Featured Studio Presets)
        Text("Presets rápidos (${SubtitlePreset.entries.size})", style = MaterialTheme.typography.labelLarge, color = NexaPureWhite)
        Spacer(modifier = Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(SubtitlePreset.entries) { preset ->
                val presetIcon = when (preset) {
                    SubtitlePreset.FLAME_TEXT_PRO -> Icons.Default.LocalFireDepartment
                    SubtitlePreset.CYBER_GLITCH -> Icons.Default.BlurOn
                    SubtitlePreset.STORM_ELECTRIC -> Icons.Default.Bolt
                    SubtitlePreset.CHROME_LUXE -> Icons.Default.AutoAwesome
                    SubtitlePreset.SYNTHWAVE_NEON -> Icons.Default.LightMode
                    SubtitlePreset.AESTHETIC_WAVE -> Icons.Default.Waves
                    SubtitlePreset.RETRO_ARCADE -> Icons.Default.Keyboard
                    else -> null
                }
                FilterChip(
                    selected = style.preset == preset,
                    onClick = { onApplyPreset(preset) },
                    leadingIcon = presetIcon?.let { iconVec ->
                        {
                            Icon(
                                imageVector = iconVec,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    },
                    label = { Text(preset.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NexaElectricBlue,
                        selectedLabelColor = NexaPureWhite,
                        selectedLeadingIconColor = NexaPureWhite
                    ),
                    modifier = Modifier.testTag("style_preset_${preset.name}")
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Dedicated FLAME TEXT PRO Engine Controls (Color, HEX, Intensity, Speed)
        FlameTextProControlPanel(
            style = style,
            onUpdateStyle = onUpdateStyle
        )

        Spacer(modifier = Modifier.height(14.dp))
        Text("Tipografía (${SubtitleFont.entries.size} fuentes)", style = MaterialTheme.typography.labelLarge, color = NexaPureWhite)
        Spacer(modifier = Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(SubtitleFont.entries) { font ->
                val previewFamily = remember(font) { FontFamily(Font(font.fontRes)) }
                val chipFontSize = when (font) {
                    SubtitleFont.PRESS_START_2P -> 9.sp
                    SubtitleFont.SILKSCREEN, SubtitleFont.RUBIK_MONO_ONE, SubtitleFont.ROCK_SALT -> 11.sp
                    else -> 13.sp
                }
                FilterChip(
                    selected = style.font == font,
                    onClick = { onUpdateStyle { it.copy(font = font) } },
                    label = {
                        Text(
                            text = font.label,
                            fontFamily = previewFamily,
                            fontSize = chipFontSize
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NexaElectricBlue.copy(alpha = 0.3f),
                        selectedLabelColor = NexaBrightCyan
                    ),
                    modifier = Modifier.testTag("style_font_${font.name}")
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Text("Efectos y animaciones (${SubtitleAnimation.entries.size})", style = MaterialTheme.typography.labelLarge, color = NexaPureWhite)
        Spacer(modifier = Modifier.height(8.dp))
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
                    else -> null
                }
                FilterChip(
                    selected = style.animation == anim,
                    onClick = {
                        onUpdateStyle { current ->
                            if (anim == SubtitleAnimation.FLAME_PRO) {
                                current.copy(
                                    animation = anim,
                                    flameEnabled = true
                                )
                            } else {
                                current.copy(
                                    animation = anim,
                                    flameEnabled = false,
                                    preset = if (current.preset == SubtitlePreset.FLAME_TEXT_PRO) {
                                        when (anim) {
                                            SubtitleAnimation.GLITCH_RGB -> SubtitlePreset.CYBER_GLITCH
                                            SubtitleAnimation.ELECTRIC_LIGHTNING -> SubtitlePreset.STORM_ELECTRIC
                                            SubtitleAnimation.CHROME_SHINE -> SubtitlePreset.CHROME_LUXE
                                            SubtitleAnimation.NEON_PULSE -> SubtitlePreset.SYNTHWAVE_NEON
                                            SubtitleAnimation.WAVE_FLOAT -> SubtitlePreset.AESTHETIC_WAVE
                                            SubtitleAnimation.TYPEWRITER -> SubtitlePreset.RETRO_ARCADE
                                            else -> SubtitlePreset.KARAOKE
                                        }
                                    } else {
                                        current.preset
                                    }
                                )
                            }
                        }
                    },
                    leadingIcon = animIcon?.let { iconVec ->
                        {
                            Icon(
                                imageVector = iconVec,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    },
                    label = { Text(anim.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NexaElectricBlue.copy(alpha = 0.3f),
                        selectedLabelColor = NexaBrightCyan,
                        selectedLeadingIconColor = NexaBrightCyan
                    ),
                    modifier = Modifier.testTag("style_anim_${anim.name}")
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Text("Color principal", style = MaterialTheme.typography.labelLarge, color = NexaPureWhite)
        Spacer(modifier = Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(textSwatches) { argb ->
                val selected = style.primaryColorArgb == argb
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
                        .clickable { onUpdateStyle { it.copy(primaryColorArgb = argb) } }
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Text("Color resaltado / efecto", style = MaterialTheme.typography.labelLarge, color = NexaPureWhite)
        Spacer(modifier = Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(highlightSwatches) { argb ->
                val selected = style.highlightColorArgb == argb
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(argb))
                        .border(
                            width = if (selected) 2.5.dp else 1.dp,
                            color = if (selected) NexaPureWhite else NexaSurfaceBorder,
                            shape = CircleShape
                        )
                        .clickable { onUpdateStyle { it.copy(highlightColorArgb = argb) } }
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Text("Posición y formato", style = MaterialTheme.typography.labelLarge, color = NexaPureWhite)
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            SubtitlePosition.entries.forEach { pos ->
                FilterChip(
                    selected = style.position == pos,
                    onClick = {
                        onUpdateStyle {
                            it.copy(position = pos, verticalOffsetPercent = pos.defaultYPercent)
                        }
                    },
                    label = { Text(pos.label) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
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

        Spacer(modifier = Modifier.height(12.dp))
        StyleSliderRow(
            label = "Tamaño de letra",
            valueLabel = "${style.fontSizeSp.toInt()} sp",
            value = style.fontSizeSp,
            valueRange = 22f..60f,
            onValueChange = { size -> onUpdateStyle { it.copy(fontSizeSp = size) } }
        )

        StyleSliderRow(
            label = "Altura vertical",
            valueLabel = "${(style.verticalOffsetPercent * 100).toInt()}%",
            value = style.verticalOffsetPercent,
            valueRange = 0.14f..0.88f,
            onValueChange = { y -> onUpdateStyle { it.copy(verticalOffsetPercent = y) } }
        )

        StyleToggleRow(
            label = "Contorno (stroke)",
            checked = style.outlineEnabled,
            onCheckedChange = { on -> onUpdateStyle { it.copy(outlineEnabled = on) } }
        )
        if (style.outlineEnabled) {
            StyleSliderRow(
                label = "Grosor de contorno",
                valueLabel = "${style.outlineWidthDp.toInt()} px",
                value = style.outlineWidthDp,
                valueRange = 1f..10f,
                onValueChange = { w -> onUpdateStyle { it.copy(outlineWidthDp = w) } }
            )
        }

        StyleToggleRow(
            label = "Sombra / brillo",
            checked = style.shadowEnabled,
            onCheckedChange = { on -> onUpdateStyle { it.copy(shadowEnabled = on) } }
        )
        if (style.shadowEnabled) {
            StyleSliderRow(
                label = "Radio de sombra",
                valueLabel = "${style.shadowRadiusDp.toInt()} px",
                value = style.shadowRadiusDp,
                valueRange = 2f..22f,
                onValueChange = { r -> onUpdateStyle { it.copy(shadowRadiusDp = r) } }
            )
        }

        StyleToggleRow(
            label = "Mostrar en MAYÚSCULAS",
            checked = style.uppercase,
            onCheckedChange = { up -> onUpdateStyle { it.copy(uppercase = up) } }
        )

        Spacer(modifier = Modifier.height(14.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Acabados avanzados (Relleno, Fondo, 3D)",
                style = MaterialTheme.typography.titleSmall,
                color = NexaPureWhite,
                fontWeight = FontWeight.Bold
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

        Spacer(modifier = Modifier.height(6.dp))
        Text("Tipo de relleno", style = MaterialTheme.typography.labelLarge, color = NexaPureWhite)
        Spacer(modifier = Modifier.height(6.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(TextFillStyle.entries) { fill ->
                FilterChip(
                    selected = style.textFillStyle == fill,
                    onClick = { onUpdateStyle { it.copy(textFillStyle = fill) } },
                    label = { Text(fill.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NexaElectricBlue.copy(alpha = 0.32f),
                        selectedLabelColor = NexaBrightCyan
                    ),
                    modifier = Modifier.testTag("style_fill_${fill.name}")
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text("Fondo / marco de texto", style = MaterialTheme.typography.labelLarge, color = NexaPureWhite)
        Spacer(modifier = Modifier.height(6.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(TextBackdropStyle.entries) { backdrop ->
                FilterChip(
                    selected = style.backdropStyle == backdrop,
                    onClick = { onUpdateStyle { it.copy(backdropStyle = backdrop) } },
                    label = { Text(backdrop.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NexaElectricBlue.copy(alpha = 0.32f),
                        selectedLabelColor = NexaBrightCyan
                    ),
                    modifier = Modifier.testTag("style_backdrop_${backdrop.name}")
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text("Color secundario / 3er tono", style = MaterialTheme.typography.labelLarge, color = NexaPureWhite)
        Spacer(modifier = Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(accentSwatches) { argb ->
                val selected = style.accentColorArgb == argb
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(argb))
                        .border(
                            width = if (selected) 2.5.dp else 1.dp,
                            color = if (selected) NexaPureWhite else NexaSurfaceBorder,
                            shape = CircleShape
                        )
                        .clickable { onUpdateStyle { it.copy(accentColorArgb = argb) } }
                        .testTag("style_accent_${argb.toString(16)}")
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        StyleSliderRow(
            label = "Relieve 3D (extrusión)",
            valueLabel = if (style.extrude3dDepthDp <= 0.1f) "Off" else String.format("%.1f dp", style.extrude3dDepthDp),
            value = style.extrude3dDepthDp.coerceIn(0f, 8f),
            valueRange = 0f..8f,
            onValueChange = { depth -> onUpdateStyle { it.copy(extrude3dDepthDp = depth) } }
        )
        StyleSliderRow(
            label = "Inclinación (itálica / skew)",
            valueLabel = String.format("%+.2f", style.skewX),
            value = style.skewX.coerceIn(-0.25f, 0.15f),
            valueRange = -0.25f..0.15f,
            onValueChange = { skew -> onUpdateStyle { it.copy(skewX = skew) } }
        )
        StyleSliderRow(
            label = "Espaciado entre letras",
            valueLabel = String.format("%+.2f em", style.letterSpacingEm),
            value = style.letterSpacingEm.coerceIn(-0.02f, 0.20f),
            valueRange = -0.02f..0.20f,
            onValueChange = { spacing -> onUpdateStyle { it.copy(letterSpacingEm = spacing) } }
        )
        StyleSliderRow(
            label = "Velocidad de animación",
            valueLabel = String.format("%.2fx", style.effectSpeed),
            value = style.effectSpeed.coerceIn(0.4f, 2.0f),
            valueRange = 0.4f..2.0f,
            onValueChange = { speed -> onUpdateStyle { it.copy(effectSpeed = speed) } }
        )
    }
}

@Composable
private fun StyleSliderRow(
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
private fun StyleToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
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
