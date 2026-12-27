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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MovieFilter
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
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
import com.example.domain.model.VideoProject
import com.example.domain.model.WordTiming
import com.example.ui.components.CinematicLyricsControlPanel
import com.example.ui.components.FlameTextProControlPanel
import com.example.ui.components.InvertedBoldAnimatedThumbnail
import com.example.ui.components.InvertedBoldControlPanel
import com.example.ui.components.InvertedBoldLiveDemoCanvas
import com.example.ui.components.LyricOverlayCanvas
import com.example.ui.components.NexaCard
import com.example.ui.components.NexaColorSelectorRow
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import com.example.engine.sync.OnlineLyricCandidate
import com.example.engine.sync.OnlineLyricsFinder
import com.example.ui.viewmodel.LyricsSearchUiState
import kotlinx.coroutines.delay

@Composable
fun LyricsEditorScreen(
    project: VideoProject,
    isOnline: Boolean,
    isTranslating: Boolean,
    isTranscribingAudio: Boolean = false,
    translationStatusMessage: String? = null,
    transcriptionStatusMessage: String? = null,
    lyricsSearchState: LyricsSearchUiState = LyricsSearchUiState.Idle,
    onBack: () -> Unit,
    onStepNavigate: (Int) -> Unit,
    onUpdateLyrics: (String) -> Unit,
    onUpdateSpanishLyrics: (String) -> Unit,
    onTranslateToSpanish: () -> Unit,
    onTranscribeAudio: () -> Unit = {},
    onSearchOnlineLyrics: (String) -> Unit = {},
    onSelectOnlineLyrics: (OnlineLyricCandidate, Boolean) -> Unit = { _, _ -> },
    onClearLyricsSearch: () -> Unit = {},
    onApplyEditedLyricsKeepingTiming: () -> Unit = {},
    onApplyPreset: (SubtitlePreset) -> Unit,
    onUpdateStyle: ((SubtitleStyle) -> SubtitleStyle) -> Unit,
    onUpdateAspectRatio: (AspectRatioFormat) -> Unit,
    onUpdateVideoFitMode: (VideoFitMode) -> Unit = {},
    favoriteStyleIds: List<String> = emptyList(),
    recentStyleIds: List<String> = emptyList(),
    onToggleFavoriteStyle: (String) -> Unit = {},
    onRecordRecentStyle: (String) -> Unit = {},
    autoSaveEnabled: Boolean = true,
    onManualSave: () -> Unit = {},
    onImportLyricsFile: (String) -> Unit = onUpdateLyrics,
    customPresets: List<CustomSubtitlePreset> = emptyList(),
    onSaveCustomPreset: (String) -> Unit = {},
    onApplyCustomPreset: (CustomSubtitlePreset) -> Unit = {},
    onDeleteCustomPreset: (String) -> Unit = {},
    onProceedToSync: () -> Unit,
    onGoHome: () -> Unit = {}
) {
    val context = LocalContext.current
    var showLyricsSearchDialog by remember { mutableStateOf(false) }
    val txtImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val content = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (!content.isNullOrBlank()) {
                onImportLyricsFile(content)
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
        ?: when {
            project.subtitleStyle.isInvertedBoldActive -> "WHEN I HAD YOU BAD"
            project.subtitleStyle.isCinematicLyricsActive -> "En tu mirada encontré la paz"
            project.subtitleStyle.isFlameProActive -> "CAN YOU BAIL ME OUT"
            else -> "NEXA17 sincroniza tu voz cantada"
        }
    val previewSampleSpanish = project.spanishLyrics.lines().firstOrNull { it.isNotBlank() }
    var selectedCinematicPhraseIdx by remember { mutableIntStateOf(0) }

    Scaffold(
        containerColor = NexaVoidBlack,
        topBar = {
            NexaTopBar(
                title = "Editor de letras y estilo",
                subtitle = "$lineCount frases · $wordCount palabras",
                onBack = onBack,
                actions = {
                    if (!autoSaveEnabled) {
                        IconButton(
                            onClick = onManualSave,
                            modifier = Modifier.testTag("lyrics_manual_save_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Save,
                                contentDescription = "Guardar proyecto",
                                tint = NexaBrightCyan
                            )
                        }
                    }
                    IconButton(
                        onClick = onGoHome,
                        modifier = Modifier.testTag("lyrics_go_home_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Home,
                            contentDescription = stringResource(R.string.cd_go_home),
                            tint = NexaPureWhite
                        )
                    }
                }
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

            if (project.hasLyricsSyncMismatch) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFFF59E0B).copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("lyrics_desync_warning_banner")
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.WarningAmber, contentDescription = null, tint = Color(0xFFFBBF24))
                                Text(
                                    text = "Editaste la letra después de sincronizar",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = NexaPureWhite,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = if (project.canUpdateSyncedTextsKeepingTiming) {
                                    "Coinciden las ${project.phrases.size} líneas: actualiza el texto conservando exactamente tus tiempos actuales."
                                } else {
                                    "Cambiaste el número de frases respecto a la sincronización guardada (${project.phrases.size} frases). Ve a Sincronizar para alinear los tiempos nuevos."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = NexaPureWhite.copy(alpha = 0.9f)
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (project.canUpdateSyncedTextsKeepingTiming) {
                                    NexaSecondaryButton(
                                        text = "Actualizar conservando tiempos",
                                        icon = Icons.Default.AutoAwesome,
                                        onClick = onApplyEditedLyricsKeepingTiming,
                                        testTagName = "lyrics_keep_timing_update_button",
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                NexaSecondaryButton(
                                    text = "Ir a Sincronizar",
                                    icon = Icons.Default.GraphicEq,
                                    onClick = onProceedToSync,
                                    testTagName = "lyrics_desync_go_sync_button",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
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
                                    Text(" .TXT/.LRC/.SRT", color = NexaBrightCyan)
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

                    Spacer(modifier = Modifier.height(10.dp))
                    NexaSecondaryButton(
                        text = if (isOnline) "Buscar letra por nombre de canción" else "Buscar letra online (requiere Internet)",
                        icon = Icons.Default.Search,
                        enabled = isOnline && !isTranscribingAudio,
                        onClick = { showLyricsSearchDialog = true },
                        testTagName = "search_online_lyrics_button",
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    if (isTranscribingAudio) {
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
                                text = transcriptionStatusMessage ?: "Escuchando canción y extrayendo letra con IA...",
                                style = MaterialTheme.typography.bodySmall,
                                color = NexaBrightCyan
                            )
                        }
                    } else {
                        NexaSecondaryButton(
                            text = when {
                                project.effectiveAudioUri == null -> "Extraer letra del audio (importa media primero)"
                                !isOnline -> "Extraer letra del audio (requiere Internet)"
                                else -> "Extraer letra automáticamente del audio con IA"
                            },
                            icon = Icons.Default.GraphicEq,
                            enabled = project.effectiveAudioUri != null && isOnline,
                            onClick = onTranscribeAudio,
                            testTagName = "transcribe_audio_ai_button",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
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
                                text = translationStatusMessage ?: "Traduciendo letra al español con IA...",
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
                        Text(
                            text = "Sincronizada palabra por palabra con la voz principal y usando automáticamente la misma fuente, colores y efecto animado.",
                            style = MaterialTheme.typography.bodySmall,
                            color = NexaIceGray
                        )
                    }
                }
            }

            // Isolated Live Style Preview Stage (30fps clock scoped locally to avoid recomposing inputs/sliders)
            item {
                IsolatedLyricPreviewCard(
                    style = project.subtitleStyle,
                    previewSampleLine = previewSampleLine,
                    previewSampleSpanish = previewSampleSpanish,
                    selectedPhrase = project.phrases.getOrNull(selectedCinematicPhraseIdx)
                )
            }

            // Full Subtitle Style Controls (Presets, Fonts, Colors, Outline, Shadow, Animation, Position, Size, Aspect)
            item {
                SubtitleStyleEditorCard(
                    style = project.subtitleStyle,
                    aspectRatio = project.aspectRatio,
                    videoFitMode = project.videoFitMode,
                    hasVideo = project.videoUri != null,
                    onApplyPreset = onApplyPreset,
                    onUpdateStyle = onUpdateStyle,
                    onUpdateAspectRatio = onUpdateAspectRatio,
                    onUpdateVideoFitMode = onUpdateVideoFitMode,
                    favoriteStyleIds = favoriteStyleIds,
                    recentStyleIds = recentStyleIds,
                    onToggleFavoriteStyle = onToggleFavoriteStyle,
                    onRecordRecentStyle = onRecordRecentStyle,
                    phrases = project.phrases,
                    previewSampleLine = previewSampleLine,
                    selectedCinematicPhraseIndex = selectedCinematicPhraseIdx,
                    onSelectCinematicPhraseIndex = { selectedCinematicPhraseIdx = it },
                    customPresets = customPresets,
                    onSaveCustomPreset = onSaveCustomPreset,
                    onApplyCustomPreset = onApplyCustomPreset,
                    onDeleteCustomPreset = onDeleteCustomPreset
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

    if (showLyricsSearchDialog) {
        val suggestedQuery = remember(project.id, project.audioDisplayName, project.videoDisplayName, project.name) {
            listOfNotNull(project.audioDisplayName, project.videoDisplayName, project.name)
                .map { OnlineLyricsFinder.suggestCleanSearchQuery(it) }
                .firstOrNull { it.isNotBlank() }
                .orEmpty()
        }
        OnlineLyricsSearchDialog(
            initialQuery = suggestedQuery,
            searchState = lyricsSearchState,
            hasAudioToTranscribe = project.effectiveAudioUri != null,
            onSearch = onSearchOnlineLyrics,
            onSelectCandidate = { candidate, withLrc ->
                onSelectOnlineLyrics(candidate, withLrc)
                showLyricsSearchDialog = false
            },
            onFallbackTranscribeAudio = {
                onClearLyricsSearch()
                showLyricsSearchDialog = false
                onTranscribeAudio()
            },
            onDismiss = {
                onClearLyricsSearch()
                showLyricsSearchDialog = false
            }
        )
    }
}

@Composable
private fun OnlineLyricsSearchDialog(
    initialQuery: String,
    searchState: LyricsSearchUiState,
    hasAudioToTranscribe: Boolean,
    onSearch: (String) -> Unit,
    onSelectCandidate: (OnlineLyricCandidate, Boolean) -> Unit,
    onFallbackTranscribeAudio: () -> Unit,
    onDismiss: () -> Unit
) {
    var queryText by remember { mutableStateOf(initialQuery) }

    LaunchedEffect(Unit) {
        if (initialQuery.isNotBlank() && searchState is LyricsSearchUiState.Idle) {
            onSearch(initialQuery)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = NexaSurfaceElevated,
            border = BorderStroke(1.dp, NexaSurfaceBorder),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .testTag("online_lyrics_search_dialog")
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Buscar letra de canción",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = NexaPureWhite
                        )
                        Text(
                            text = "Carga letra limpia o sincronizada (.LRC) al instante",
                            style = MaterialTheme.typography.bodySmall,
                            color = NexaIceGray
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Cerrar buscador", tint = NexaIceGray)
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = queryText,
                        onValueChange = { queryText = it },
                        singleLine = true,
                        placeholder = {
                            Text("Ej: Coldplay - Viva La Vida", color = NexaIceGray.copy(alpha = 0.6f))
                        },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onSearch(queryText) }),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NexaBrightCyan,
                            unfocusedBorderColor = NexaSurfaceBorder,
                            focusedTextColor = NexaPureWhite,
                            unfocusedTextColor = NexaPureWhite,
                            cursorColor = NexaBrightCyan
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("online_lyrics_query_input")
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = NexaBrightCyan,
                        modifier = Modifier
                            .size(52.dp)
                            .clickable(enabled = queryText.isNotBlank()) { onSearch(queryText) }
                            .testTag("online_lyrics_submit_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Search, contentDescription = "Buscar", tint = NexaVoidBlack)
                        }
                    }
                }

                when (searchState) {
                    is LyricsSearchUiState.Idle -> {
                        Text(
                            text = "Escribe el nombre de la canción y artista y presiona Buscar.",
                            style = MaterialTheme.typography.bodySmall,
                            color = NexaIceGray
                        )
                    }
                    is LyricsSearchUiState.Searching -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(vertical = 12.dp)
                        ) {
                            CircularProgressIndicator(
                                color = NexaBrightCyan,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = "Buscando coincidencias exactas...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = NexaPureWhite
                            )
                        }
                    }
                    is LyricsSearchUiState.Error -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = searchState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFFBBF24)
                            )
                            if (hasAudioToTranscribe) {
                                NexaSecondaryButton(
                                    text = "Extraer directo del audio con IA",
                                    icon = Icons.Default.GraphicEq,
                                    onClick = onFallbackTranscribeAudio,
                                    testTagName = "search_fallback_transcribe_button",
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                    is LyricsSearchUiState.Results -> {
                        if (searchState.items.isEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "No encontramos \"${searchState.query}\" en el catálogo. Prueba solo con el título o extráela directo del audio.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NexaIceGray
                                )
                                if (hasAudioToTranscribe) {
                                    NexaSecondaryButton(
                                        text = "Extraer letra del audio con IA",
                                        icon = Icons.Default.GraphicEq,
                                        onClick = onFallbackTranscribeAudio,
                                        testTagName = "search_empty_transcribe_button",
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        } else {
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(300.dp)
                            ) {
                                items(searchState.items.take(15), key = { it.id }) { candidate ->
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = NexaVoidBlack.copy(alpha = 0.7f),
                                        border = BorderStroke(1.dp, NexaSurfaceBorder),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.padding(12.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = candidate.trackName,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = NexaPureWhite,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    val meta = buildString {
                                                        append(candidate.artistName)
                                                        if (candidate.durationSeconds > 0) {
                                                            val m = candidate.durationSeconds / 60
                                                            val s = candidate.durationSeconds % 60
                                                            append(" · %d:%02d".format(m, s))
                                                        }
                                                    }
                                                    Text(
                                                        text = meta,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = NexaIceGray,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                if (candidate.hasSyncedLrc) {
                                                    Surface(
                                                        shape = RoundedCornerShape(8.dp),
                                                        color = NexaBrightCyan.copy(alpha = 0.18f),
                                                        border = BorderStroke(1.dp, NexaBrightCyan.copy(alpha = 0.5f))
                                                    ) {
                                                        Text(
                                                            text = "LRC listo",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = NexaBrightCyan,
                                                            fontWeight = FontWeight.Bold,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                if (candidate.hasSyncedLrc) {
                                                    NexaSecondaryButton(
                                                        text = "Cargar letra + tiempos .LRC",
                                                        icon = Icons.Default.AutoAwesome,
                                                        onClick = { onSelectCandidate(candidate, true) },
                                                        testTagName = "select_lrc_candidate_${candidate.id}",
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }
                                                TextButton(
                                                    onClick = { onSelectCandidate(candidate, false) },
                                                    modifier = Modifier.testTag("select_plain_candidate_${candidate.id}")
                                                ) {
                                                    Text(
                                                        text = if (candidate.hasSyncedLrc) "Solo letra" else "Usar letra",
                                                        color = NexaBrightCyan
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IsolatedLyricPreviewCard(
    style: SubtitleStyle,
    previewSampleLine: String,
    previewSampleSpanish: String?,
    selectedPhrase: LyricPhrase? = null
) {
    // Monotonic clock keeps flames/glow alive continuously with zero loop jump at 3.6s
    var monotonicMs by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        while (true) {
            monotonicMs += 33L
            delay(33L)
        }
    }
    val demoCycleMs = monotonicMs % 3600L

    val previewPhrases = remember(style.isCinematicLyricsActive, selectedPhrase) {
        if (style.isCinematicLyricsActive && selectedPhrase != null) {
            val tokens = if (selectedPhrase.words.isNotEmpty()) {
                selectedPhrase.words.map { it.text }
            } else {
                selectedPhrase.text.split(Regex("\\s+")).filter { it.isNotBlank() }
            }
            if (tokens.isEmpty()) {
                emptyList()
            } else {
                val span = 3000L
                val demoWords = tokens.mapIndexed { idx, w ->
                    val ws = (span * idx) / tokens.size
                    val we = (span * (idx + 1)) / tokens.size
                    WordTiming(text = w, startMs = ws, endMs = we)
                }
                listOf(
                    selectedPhrase.copy(
                        startMs = 0L,
                        endMs = 3600L,
                        words = demoWords
                    )
                )
            }
        } else {
            emptyList()
        }
    }

    NexaCard(highlighted = true) {
        SectionHeader(
            title = "Vista previa de subtítulos",
            subtitle = buildString {
                append("${style.preset.label} · ${style.font.label}")
                if (style.isInvertedBoldActive) {
                    append(" · Difference en vivo")
                } else if (style.isCinematicLyricsActive) {
                    append(" · 3 Tipografías Golden Glow")
                } else if (style.isFlameProActive) {
                    append(" · Fuego ${style.flameColorPreset.label}")
                }
                if (!previewSampleSpanish.isNullOrBlank() && style.showSpanishSubtitle) {
                    append(" · Bilingüe")
                }
            }
        )
        Spacer(modifier = Modifier.height(10.dp))
        val hasBilingualPreview = !previewSampleSpanish.isNullOrBlank() && style.showSpanishSubtitle
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(
                    when {
                        style.isInvertedBoldActive -> 208.dp
                        style.isCinematicLyricsActive && hasBilingualPreview -> 252.dp
                        style.isCinematicLyricsActive -> 228.dp
                        style.isFlameProActive && hasBilingualPreview -> 268.dp
                        style.isFlameProActive -> 224.dp
                        hasBilingualPreview -> 212.dp
                        else -> 190.dp
                    }
                )
                .clip(RoundedCornerShape(14.dp))
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF040A17), Color(0xFF0A1D3D), Color(0xFF05080F))
                    )
                )
                .border(1.dp, NexaSurfaceBorder, RoundedCornerShape(14.dp))
                .testTag("lyrics_live_preview_box")
        ) {
            if (style.isInvertedBoldActive) {
                InvertedBoldLiveDemoCanvas(
                    currentTimeMs = demoCycleMs,
                    effectTimeMs = monotonicMs,
                    phrases = previewPhrases,
                    demoFallbackText = previewSampleLine,
                    style = style,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                LyricOverlayCanvas(
                    currentTimeMs = demoCycleMs,
                    phrases = previewPhrases,
                    style = style,
                    demoFallbackText = previewSampleLine,
                    demoFallbackSpanish = previewSampleSpanish,
                    effectTimeMs = monotonicMs,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
fun SubtitleStyleEditorCard(
    style: SubtitleStyle,
    aspectRatio: AspectRatioFormat,
    videoFitMode: VideoFitMode = VideoFitMode.CROP_FILL,
    hasVideo: Boolean = false,
    onApplyPreset: (SubtitlePreset) -> Unit,
    onUpdateStyle: ((SubtitleStyle) -> SubtitleStyle) -> Unit,
    onUpdateAspectRatio: (AspectRatioFormat) -> Unit,
    onUpdateVideoFitMode: (VideoFitMode) -> Unit = {},
    favoriteStyleIds: List<String> = emptyList(),
    recentStyleIds: List<String> = emptyList(),
    onToggleFavoriteStyle: (String) -> Unit = {},
    onRecordRecentStyle: (String) -> Unit = {},
    phrases: List<LyricPhrase> = emptyList(),
    previewSampleLine: String = "En tu mirada encontré la paz",
    selectedCinematicPhraseIndex: Int = 0,
    onSelectCinematicPhraseIndex: (Int) -> Unit = {},
    customPresets: List<CustomSubtitlePreset> = emptyList(),
    onSaveCustomPreset: (String) -> Unit = {},
    onApplyCustomPreset: (CustomSubtitlePreset) -> Unit = {},
    onDeleteCustomPreset: (String) -> Unit = {}
) {
    var localCinematicPhraseIdx by remember { mutableIntStateOf(selectedCinematicPhraseIndex) }
    val activeCinematicPhraseIdx = if (phrases.isNotEmpty()) {
        selectedCinematicPhraseIndex.takeIf { it in phrases.indices }
            ?: localCinematicPhraseIdx.coerceIn(0, phrases.lastIndex)
    } else {
        0
    }
    var showAllFontsDialog by remember { mutableStateOf(false) }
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
                        "Guarda la tipografía, colores, brillo, animación y posición actuales para reutilizarlos en otros videos.",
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
                    SubtitlePreset.CINEMATIC_LYRICS -> Icons.Default.MovieFilter
                    SubtitlePreset.INVERTED_BOLD -> Icons.Default.Contrast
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

        Spacer(modifier = Modifier.height(12.dp))

        // User-saved custom presets ("Mis presets")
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
                Icon(
                    imageVector = Icons.Default.BookmarkAdd,
                    contentDescription = null,
                    tint = NexaBrightCyan,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.size(6.dp))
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
        } else {
            Text(
                text = "Guarda tu configuración exacta para reutilizarla en otros videos.",
                style = MaterialTheme.typography.bodySmall,
                color = NexaIceGray
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Animated INVERTED BOLD thumbnail card directly inside the style selector
        InvertedBoldAnimatedThumbnail(
            selected = style.isInvertedBoldActive,
            onClick = { onApplyPreset(SubtitlePreset.INVERTED_BOLD) },
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp)
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Dedicated INVERTED BOLD Controls (Difference toggle, intensity, size, width, spacing, 1-5 words, position)
        InvertedBoldControlPanel(
            style = style,
            onUpdateStyle = onUpdateStyle
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Dedicated Cinematic Lyrics 3-Tier Golden Glow Controls
        CinematicLyricsControlPanel(
            style = style,
            phrases = phrases,
            previewSampleLine = previewSampleLine,
            selectedPhraseIndex = activeCinematicPhraseIdx,
            onSelectPhraseIndex = { idx ->
                localCinematicPhraseIdx = idx
                onSelectCinematicPhraseIndex(idx)
            },
            onUpdateStyle = onUpdateStyle
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Dedicated FLAME TEXT PRO Engine Controls (Color, HEX, Intensity, Speed)
        FlameTextProControlPanel(
            style = style,
            onUpdateStyle = onUpdateStyle
        )

        Spacer(modifier = Modifier.height(14.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Tipografía (${SubtitleFont.entries.size} fuentes)",
                style = MaterialTheme.typography.labelLarge,
                color = NexaPureWhite
            )
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = NexaSurfaceElevated,
                border = BorderStroke(1.dp, NexaSurfaceBorder),
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { showAllFontsDialog = true }
                    .testTag("style_open_all_fonts_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.GridView,
                        contentDescription = "Ver todas las fuentes",
                        tint = NexaBrightCyan,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Ver todas",
                        style = MaterialTheme.typography.labelSmall,
                        color = NexaBrightCyan,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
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

        if (showAllFontsDialog) {
            AllFontsGalleryDialog(
                selectedFont = style.font,
                onSelectFont = { chosen ->
                    onUpdateStyle { it.copy(font = chosen) }
                    showAllFontsDialog = false
                },
                onDismiss = { showAllFontsDialog = false }
            )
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
                                    invertedBold = current.invertedBold.copy(enabled = false),
                                    preset = if (
                                        current.preset == SubtitlePreset.FLAME_TEXT_PRO ||
                                        current.preset == SubtitlePreset.CINEMATIC_LYRICS ||
                                        current.preset == SubtitlePreset.INVERTED_BOLD
                                    ) {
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
        NexaColorSelectorRow(
            title = "Color principal",
            selectedArgb = style.primaryColorArgb,
            onColorSelected = { argb -> onUpdateStyle { it.copy(primaryColorArgb = argb) } },
            testTagPrefix = "style_primary_color"
        )

        Spacer(modifier = Modifier.height(14.dp))
        NexaColorSelectorRow(
            title = "Color resaltado / efecto",
            selectedArgb = style.highlightColorArgb,
            onColorSelected = { argb -> onUpdateStyle { it.copy(highlightColorArgb = argb) } },
            testTagPrefix = "style_highlight_color"
        )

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

        if (hasVideo) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                VideoFitMode.entries.forEach { mode ->
                    FilterChip(
                        selected = videoFitMode == mode,
                        onClick = { onUpdateVideoFitMode(mode) },
                        label = { Text(mode.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NexaElectricBlue.copy(alpha = 0.28f),
                            selectedLabelColor = NexaBrightCyan
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("style_fit_${mode.name}")
                    )
                }
            }
        }

        if (hasVideo) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                VideoFitMode.entries.forEach { mode ->
                    FilterChip(
                        selected = videoFitMode == mode,
                        onClick = { onUpdateVideoFitMode(mode) },
                        label = { Text(mode.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NexaElectricBlue.copy(alpha = 0.28f),
                            selectedLabelColor = NexaBrightCyan
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("style_fit_${mode.name}")
                    )
                }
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
            Spacer(modifier = Modifier.height(6.dp))
            NexaColorSelectorRow(
                title = "Color de contorno",
                selectedArgb = style.outlineColorArgb,
                onColorSelected = { argb -> onUpdateStyle { it.copy(outlineColorArgb = argb) } },
                testTagPrefix = "style_outline_color"
            )
            Spacer(modifier = Modifier.height(8.dp))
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
            Spacer(modifier = Modifier.height(6.dp))
            NexaColorSelectorRow(
                title = "Color de sombra / brillo",
                selectedArgb = style.shadowColorArgb,
                onColorSelected = { argb -> onUpdateStyle { it.copy(shadowColorArgb = argb) } },
                testTagPrefix = "style_shadow_color",
                allowAlpha = true
            )
            Spacer(modifier = Modifier.height(8.dp))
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
        NexaColorSelectorRow(
            title = "Color secundario / 3er tono",
            selectedArgb = style.accentColorArgb,
            onColorSelected = { argb -> onUpdateStyle { it.copy(accentColorArgb = argb) } },
            testTagPrefix = "style_accent"
        )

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

@Composable
private fun AllFontsGalleryDialog(
    selectedFont: SubtitleFont,
    onSelectFont: (SubtitleFont) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filteredFonts = remember(query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) SubtitleFont.entries
        else SubtitleFont.entries.filter { it.label.lowercase().contains(q) }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = NexaVoidBlack,
            border = BorderStroke(1.dp, NexaSurfaceBorder),
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 28.dp)
                .testTag("all_fonts_gallery_dialog")
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Text(
                            text = "Todas las fuentes (${SubtitleFont.entries.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = NexaPureWhite,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Elige cualquier tipografía con vista previa real",
                            style = MaterialTheme.typography.bodySmall,
                            color = NexaIceGray
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = NexaIceGray)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = null, tint = NexaBrightCyan)
                    },
                    trailingIcon = if (query.isNotEmpty()) {
                        {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Limpiar búsqueda", tint = NexaIceGray)
                            }
                        }
                    } else null,
                    placeholder = {
                        Text("Buscar fuente (ej. Montserrat, Glitch, Neon, Script...)", color = NexaIceGray.copy(alpha = 0.6f))
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NexaBrightCyan,
                        unfocusedBorderColor = NexaSurfaceBorder,
                        focusedTextColor = NexaPureWhite,
                        unfocusedTextColor = NexaPureWhite,
                        cursorColor = NexaBrightCyan
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("all_fonts_search_input")
                )

                Spacer(modifier = Modifier.height(12.dp))

                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 148.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    gridItems(filteredFonts, key = { it.name }) { font ->
                        val isSelected = font == selectedFont
                        val fontFamily = remember(font) { FontFamily(Font(font.fontRes)) }
                        val sampleSize = when (font) {
                            SubtitleFont.PRESS_START_2P -> 12.sp
                            SubtitleFont.SILKSCREEN, SubtitleFont.RUBIK_MONO_ONE, SubtitleFont.ROCK_SALT, SubtitleFont.TOURNEY -> 14.sp
                            else -> 18.sp
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) NexaElectricBlue.copy(alpha = 0.24f) else NexaSurfaceElevated,
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) NexaBrightCyan else NexaSurfaceBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectFont(font) }
                                .testTag("font_gallery_card_${font.name}")
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Text(
                                    text = "NEXA17",
                                    fontFamily = fontFamily,
                                    fontSize = sampleSize,
                                    color = if (isSelected) NexaBrightCyan else NexaPureWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = font.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NexaIceGray,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
