package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MovieFilter
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.material3.VerticalDivider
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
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
import com.example.engine.sync.OnlineLyricCandidate
import com.example.engine.sync.OnlineLyricsFinder
import com.example.ui.components.CinematicLyricsControlPanel
import com.example.ui.components.FlameTextProControlPanel
import com.example.ui.components.FullscreenVideoPreviewDialog
import com.example.ui.components.InvertedBoldAnimatedThumbnail
import com.example.ui.components.InvertedBoldControlPanel
import com.example.ui.components.InvertedBoldLiveDemoCanvas
import com.example.ui.components.LyricOverlayCanvas
import com.example.ui.components.NexaCard
import com.example.ui.components.NexaColorSelectorRow
import com.example.ui.components.NexaSecondaryButton
import com.example.ui.components.NexaStudioCtaButton
import com.example.ui.components.NexaTopBar
import com.example.ui.components.NexaVideoStage
import com.example.ui.components.SectionHeader
import com.example.ui.components.TextStyleCatalogBrowser
import com.example.ui.components.WorkflowStepStrip
import com.example.ui.components.rememberNexaDualPlayer
import com.example.ui.theme.NexaBrightCyan
import com.example.ui.theme.NexaDeepBlack
import com.example.ui.theme.NexaElectricBlue
import com.example.ui.theme.NexaHairlineBorder
import com.example.ui.theme.NexaIceGray
import com.example.ui.theme.NexaPureWhite
import com.example.ui.theme.NexaSurfaceBorder
import com.example.ui.theme.NexaSurfaceDark
import com.example.ui.theme.NexaSurfaceElevated
import com.example.ui.theme.NexaVoidBlack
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
    waveformPeaks: List<Float> = emptyList(),
    showWatermark: Boolean = false,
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
    var activeSheet by remember { mutableStateOf(LyricsToolSheet.NONE) }
    var showAllFontsDialog by remember { mutableStateOf(false) }
    var showFullscreen by remember { mutableStateOf(false) }
    var editingVerseIndex by remember { mutableStateOf<Int?>(null) }
    var isAddingNewVerse by remember { mutableStateOf(false) }
    var selectedVerseIndex by remember { mutableIntStateOf(0) }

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

    val verseLines = remember(project.rawLyrics) {
        project.rawLyrics.lines().filter { it.isNotBlank() }
    }
    val spanishLines = remember(project.spanishLyrics) {
        project.spanishLyrics.lines().filter { it.isNotBlank() }
    }
    val clampedSelectedIdx = if (verseLines.isNotEmpty()) {
        selectedVerseIndex.coerceIn(0, verseLines.lastIndex)
    } else {
        0
    }

    val hasAnyMedia = project.effectiveAudioUri != null
    var currentPosMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember(project.videoUri, project.audioUri, project.useOriginalAudio) {
        mutableLongStateOf(project.effectiveDurationMs.coerceAtLeast(project.rawDurationMs))
    }
    var isPlaying by remember { mutableStateOf(false) }

    val playerController = rememberNexaDualPlayer(
        videoUri = project.videoUri,
        audioUri = project.audioUri,
        useOriginalAudio = project.useOriginalAudio,
        audioVolume = project.audioVolumePercent,
        audioFadeInMs = project.audioFadeInMs,
        audioFadeOutMs = project.audioFadeOutMs,
        onPositionUpdate = { pos, dur, playing ->
            currentPosMs = pos
            if (dur > 0L) durationMs = dur
            isPlaying = playing
        }
    )

    val safeDurationMs = durationMs.coerceAtLeast(project.rawDurationMs).coerceAtLeast(1L)
    val previewSampleLine = verseLines.getOrNull(clampedSelectedIdx)
        ?: when {
            project.subtitleStyle.isInvertedBoldActive -> "WHEN I HAD YOU BAD"
            project.subtitleStyle.isCinematicLyricsActive -> "En tu mirada encontré la paz"
            project.subtitleStyle.isFlameProActive -> "CAN YOU BAIL ME OUT"
            else -> "Todo vuelve a brillar"
        }
    val previewSampleSpanish = spanishLines.getOrNull(clampedSelectedIdx)

    // Keep live animated demo clock alive when no media is imported or paused without synced phrase
    var demoClockMs by remember { mutableLongStateOf(0L) }
    LaunchedEffect(hasAnyMedia, isPlaying) {
        while (!hasAnyMedia || !isPlaying) {
            demoClockMs += 40L
            delay(40L)
        }
    }

    val livePreviewPhrases = remember(
        project.phrases,
        hasAnyMedia,
        previewSampleLine,
        previewSampleSpanish,
        clampedSelectedIdx
    ) {
        if (hasAnyMedia && project.phrases.isNotEmpty()) {
            project.phrases
        } else {
            val tokens = previewSampleLine.split(Regex("\\s+")).filter { it.isNotBlank() }
            val span = 3200L
            val words = tokens.mapIndexed { idx, w ->
                WordTiming(
                    text = w,
                    startMs = (span * idx) / tokens.size.coerceAtLeast(1),
                    endMs = (span * (idx + 1)) / tokens.size.coerceAtLeast(1)
                )
            }
            listOf(
                LyricPhrase(
                    id = "editor_demo_$clampedSelectedIdx",
                    text = previewSampleLine,
                    translationText = previewSampleSpanish,
                    startMs = 0L,
                    endMs = 3600L,
                    words = words
                )
            )
        }
    }

    Scaffold(
        containerColor = NexaVoidBlack,
        topBar = {
            Column(modifier = Modifier.fillMaxWidth().background(NexaVoidBlack)) {
                NexaTopBar(
                    title = "Editor de letras",
                    showBrandWordmark = true,
                    onBack = {
                        playerController.pause()
                        onBack()
                    },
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
                            onClick = {
                                playerController.pause()
                                onGoHome()
                            },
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
                WorkflowStepStrip(
                    currentStep = 2,
                    onStepClick = {
                        playerController.pause()
                        onStepNavigate(it)
                    }
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(NexaVoidBlack)
                .padding(top = innerPadding.calculateTopPadding())
                .testTag("lyrics_editor_screen")
        ) {
            // Top preview + 4-icon action bar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF060B16), Color(0xFF0F203D), Color(0xFF05080F))
                            )
                        )
                        .testTag("lyrics_live_preview_box")
                ) {
                    if (hasAnyMedia) {
                        val effectivePreviewMs = if (project.phrases.isNotEmpty() && isPlaying) {
                            (currentPosMs - project.trimStartMs).coerceAtLeast(0L)
                        } else if (project.phrases.isNotEmpty()) {
                            project.phrases.getOrNull(clampedSelectedIdx)?.let { p ->
                                p.startMs + ((p.endMs - p.startMs) / 2L).coerceAtLeast(100L)
                            } ?: (currentPosMs - project.trimStartMs).coerceAtLeast(0L)
                        } else {
                            demoClockMs % 3600L
                        }
                        NexaVideoStage(
                            videoPlayer = playerController.videoPlayer,
                            hasVideo = project.videoUri != null,
                            aspectRatio = project.aspectRatio,
                            currentTimeMs = effectivePreviewMs,
                            phrases = livePreviewPhrases,
                            style = project.subtitleStyle,
                            showLyrics = true,
                            backgroundImageUri = project.backgroundImageUri,
                            fitMode = project.videoFitMode,
                            sourceVideoUri = project.videoUri,
                            showWatermark = showWatermark,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else if (project.subtitleStyle.isInvertedBoldActive) {
                        InvertedBoldLiveDemoCanvas(
                            currentTimeMs = demoClockMs % 3600L,
                            effectTimeMs = demoClockMs,
                            phrases = livePreviewPhrases,
                            demoFallbackText = previewSampleLine,
                            style = project.subtitleStyle,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        LyricOverlayCanvas(
                            currentTimeMs = demoClockMs % 3600L,
                            phrases = livePreviewPhrases,
                            style = project.subtitleStyle,
                            demoFallbackText = previewSampleLine,
                            demoFallbackSpanish = previewSampleSpanish,
                            effectTimeMs = demoClockMs,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    // Bottom transport scrim over preview
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .align(Alignment.BottomCenter)
                            .background(
                                Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC05070B)))
                            )
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 4.dp)
                    ) {
                        IconButton(
                            onClick = {
                                if (hasAnyMedia) playerController.togglePlayPause()
                            },
                            enabled = hasAnyMedia,
                            modifier = Modifier.testTag("lyrics_preview_play_button")
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isPlaying) "Pausar" else "Reproducir",
                                tint = if (hasAnyMedia) NexaPureWhite else NexaIceGray.copy(alpha = 0.45f),
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Slider(
                            value = if (hasAnyMedia) (currentPosMs.toFloat() / safeDurationMs.toFloat()).coerceIn(0f, 1f) else 0f,
                            onValueChange = { frac ->
                                if (hasAnyMedia) {
                                    playerController.seekTo((frac * safeDurationMs).toLong())
                                }
                            },
                            enabled = hasAnyMedia,
                            colors = SliderDefaults.colors(
                                thumbColor = NexaPureWhite,
                                activeTrackColor = NexaBrightCyan,
                                inactiveTrackColor = Color(0x66475569),
                                disabledThumbColor = NexaIceGray.copy(alpha = 0.35f),
                                disabledActiveTrackColor = NexaIceGray.copy(alpha = 0.25f)
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { showFullscreen = true },
                            enabled = hasAnyMedia,
                            modifier = Modifier.testTag("lyrics_fullscreen_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Fullscreen,
                                contentDescription = "Pantalla completa",
                                tint = if (hasAnyMedia) NexaPureWhite else NexaIceGray.copy(alpha = 0.45f),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                // 4-icon quick action row matching Image 2
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    QuickLyricsAction(
                        icon = Icons.Default.UploadFile,
                        label = "Importar",
                        onClick = { activeSheet = LyricsToolSheet.IMPORT },
                        testTag = "lyrics_quick_import_button",
                        modifier = Modifier.weight(1f)
                    )
                    QuickLyricsAction(
                        icon = Icons.Default.Search,
                        label = "Buscar",
                        enabled = isOnline && !isTranscribingAudio,
                        onClick = { showLyricsSearchDialog = true },
                        testTag = "search_online_lyrics_button",
                        modifier = Modifier.weight(1f)
                    )
                    QuickLyricsAction(
                        icon = Icons.Default.GraphicEq,
                        label = if (isTranscribingAudio) "Leyendo..." else "Transcribir",
                        isBusy = isTranscribingAudio,
                        enabled = project.effectiveAudioUri != null && isOnline && !isTranscribingAudio,
                        onClick = onTranscribeAudio,
                        testTag = "transcribe_audio_ai_button",
                        modifier = Modifier.weight(1f)
                    )
                    QuickLyricsAction(
                        icon = Icons.Default.Translate,
                        label = if (isTranslating) "Traduciendo" else "Traducir",
                        isBusy = isTranslating,
                        onClick = { activeSheet = LyricsToolSheet.TRANSLATE },
                        testTag = "lyrics_quick_translate_button",
                        modifier = Modifier.weight(1f)
                    )
                }

                if (!transcriptionStatusMessage.isNullOrBlank() && isTranscribingAudio) {
                    Text(
                        text = transcriptionStatusMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = NexaBrightCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (project.hasLyricsSyncMismatch) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFF59E0B).copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("lyrics_desync_warning_banner")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.WarningAmber,
                                contentDescription = null,
                                tint = Color(0xFFFBBF24),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (project.canUpdateSyncedTextsKeepingTiming) {
                                    "Letra editada: conserva tiempos o resincroniza."
                                } else {
                                    "Cambió la cantidad de frases. Resincronizá."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = NexaPureWhite,
                                modifier = Modifier.weight(1f),
                                maxLines = 2
                            )
                            if (project.canUpdateSyncedTextsKeepingTiming) {
                                TextButton(
                                    onClick = onApplyEditedLyricsKeepingTiming,
                                    modifier = Modifier.testTag("lyrics_keep_timing_update_button")
                                ) {
                                    Text("Conservar", color = Color(0xFFFBBF24), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }

                // Versos header + circular cyan + button
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Versos",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = NexaPureWhite
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "${verseLines.size} frases",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                        color = NexaIceGray,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(NexaBrightCyan)
                            .clickable {
                                isAddingNewVerse = true
                                editingVerseIndex = verseLines.size
                            }
                            .testTag("add_verse_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Agregar verso",
                            tint = NexaVoidBlack,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Verses scrollable list filling flexible middle space
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                if (verseLines.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = NexaSurfaceDark,
                            border = BorderStroke(1.dp, NexaHairlineBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { activeSheet = LyricsToolSheet.IMPORT }
                                .padding(vertical = 4.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(18.dp)
                            ) {
                                Text(
                                    text = "Todavía no hay versos",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = NexaPureWhite
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Tocá Importar, Buscar, Transcribir o el botón + para agregar tu letra.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NexaIceGray
                                )
                            }
                        }
                    }
                } else {
                    itemsIndexed(verseLines) { idx, line ->
                        val isSelected = idx == clampedSelectedIdx
                        val spanText = spanishLines.getOrNull(idx)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) Color(0xFF0B2542) else Color.Transparent)
                                .clickable {
                                    selectedVerseIndex = idx
                                    val targetMs = project.phrases.getOrNull(idx)?.startMs
                                    if (hasAnyMedia && targetMs != null) {
                                        playerController.seekTo(project.trimStartMs + targetMs)
                                    }
                                }
                                .testTag("verse_row_$idx")
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(if (isSelected) 36.dp else 0.dp)
                                    .background(if (isSelected) NexaBrightCyan else Color.Transparent)
                            )
                            Icon(
                                imageVector = Icons.Default.DragIndicator,
                                contentDescription = null,
                                tint = if (isSelected) NexaIceGray else NexaIceGray.copy(alpha = 0.45f),
                                modifier = Modifier
                                    .padding(start = 8.dp)
                                    .size(18.dp)
                            )
                            Text(
                                text = String.format("%02d", idx + 1),
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                                color = if (isSelected) NexaPureWhite else NexaIceGray,
                                modifier = Modifier.padding(horizontal = 10.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = line,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontSize = 15.sp,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                    ),
                                    color = if (isSelected) NexaPureWhite else NexaPureWhite.copy(alpha = 0.88f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!spanText.isNullOrBlank() && project.subtitleStyle.showSpanishSubtitle) {
                                    Text(
                                        text = spanText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = NexaBrightCyan.copy(alpha = 0.85f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (isSelected) {
                                IconButton(
                                    onClick = {
                                        isAddingNewVerse = false
                                        editingVerseIndex = idx
                                    },
                                    modifier = Modifier.testTag("edit_selected_verse_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "Editar verso",
                                        tint = NexaPureWhite,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            } else {
                                Spacer(modifier = Modifier.width(12.dp))
                            }
                        }
                        if (!isSelected && idx < verseLines.lastIndex) {
                            HorizontalDivider(
                                color = NexaHairlineBorder.copy(alpha = 0.45f),
                                modifier = Modifier.padding(start = 54.dp)
                            )
                        }
                    }
                }
            }

            // Bottom style dock matching Image 2
            Surface(
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                color = Color(0xFF0B121E),
                border = BorderStroke(1.dp, NexaHairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Subtle drag handle indicator
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(34.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(NexaIceGray.copy(alpha = 0.35f))
                    )

                    // Estilo del verso + Ver todos >
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Estilo del verso",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = NexaPureWhite,
                            modifier = Modifier.weight(1f)
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { activeSheet = LyricsToolSheet.CATALOG }
                                .padding(horizontal = 6.dp)
                                .testTag("open_all_styles_catalog_button")
                        ) {
                            Text(
                                text = "Ver todos",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = NexaBrightCyan
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = NexaBrightCyan,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Quick style tabs strip matching Image 2 (Cinematic | KARAOKE | BOLD | ...)
                    val quickTabs = remember {
                        listOf(
                            QuickStyleTab(SubtitlePreset.CINEMATIC_LYRICS, "Cinematic", FontStyle.Italic, FontFamily.Serif, FontWeight.Bold),
                            QuickStyleTab(SubtitlePreset.KARAOKE, "KARAOKE", FontStyle.Italic, FontFamily.SansSerif, FontWeight.ExtraBold),
                            QuickStyleTab(SubtitlePreset.INVERTED_BOLD, "BOLD", FontStyle.Normal, FontFamily.SansSerif, FontWeight.Black),
                            QuickStyleTab(SubtitlePreset.FLAME_TEXT_PRO, "FLAME PRO", FontStyle.Normal, FontFamily.SansSerif, FontWeight.ExtraBold),
                            QuickStyleTab(SubtitlePreset.SYNTHWAVE_NEON, "Neon", FontStyle.Italic, FontFamily.SansSerif, FontWeight.Bold),
                            QuickStyleTab(SubtitlePreset.CYBER_GLITCH, "Glitch", FontStyle.Normal, FontFamily.Monospace, FontWeight.Bold),
                            QuickStyleTab(SubtitlePreset.CHROME_LUXE, "Chrome", FontStyle.Normal, FontFamily.Serif, FontWeight.Bold),
                            QuickStyleTab(SubtitlePreset.AESTHETIC_WAVE, "Wave", FontStyle.Italic, FontFamily.SansSerif, FontWeight.SemiBold),
                            QuickStyleTab(SubtitlePreset.RETRO_ARCADE, "Retro", FontStyle.Normal, FontFamily.Monospace, FontWeight.Bold)
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        quickTabs.forEachIndexed { idx, tab ->
                            val isSelected = project.subtitleStyle.preset == tab.preset
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clickable { onApplyPreset(tab.preset) }
                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                                    .testTag("style_preset_${tab.preset.name}")
                            ) {
                                Text(
                                    text = tab.label,
                                    color = if (isSelected) NexaPureWhite else NexaPureWhite.copy(alpha = 0.85f),
                                    fontSize = if (tab.preset == SubtitlePreset.INVERTED_BOLD) 16.sp else 15.sp,
                                    fontStyle = tab.fontStyle,
                                    fontFamily = tab.fontFamily,
                                    fontWeight = tab.fontWeight,
                                    letterSpacing = if (tab.preset == SubtitlePreset.KARAOKE) 0.5.sp else 0.sp,
                                    maxLines = 1
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Box(
                                    modifier = Modifier
                                        .width(if (isSelected) 72.dp else 0.dp)
                                        .height(2.5.dp)
                                        .background(
                                            if (isSelected) NexaBrightCyan else Color.Transparent,
                                            RoundedCornerShape(999.dp)
                                        )
                                )
                            }
                            if (idx < quickTabs.lastIndex) {
                                VerticalDivider(
                                    modifier = Modifier.height(24.dp),
                                    color = NexaHairlineBorder
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = NexaHairlineBorder.copy(alpha = 0.65f))

                    // 4 style tool buttons (Aa Fuente | Color | Efectos | Ajustes)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        StyleDockToolButton(
                            label = "Fuente",
                            customGlyph = "Aa",
                            onClick = { activeSheet = LyricsToolSheet.FONT },
                            testTag = "lyrics_tool_font_button",
                            modifier = Modifier.weight(1f)
                        )
                        VerticalDivider(modifier = Modifier.height(30.dp), color = NexaHairlineBorder)
                        StyleDockToolButton(
                            label = "Color",
                            icon = Icons.Default.WaterDrop,
                            onClick = { activeSheet = LyricsToolSheet.COLOR },
                            testTag = "lyrics_tool_color_button",
                            modifier = Modifier.weight(1f)
                        )
                        VerticalDivider(modifier = Modifier.height(30.dp), color = NexaHairlineBorder)
                        StyleDockToolButton(
                            label = "Efectos",
                            icon = Icons.Default.AutoAwesome,
                            onClick = { activeSheet = LyricsToolSheet.EFFECTS },
                            testTag = "lyrics_tool_effects_button",
                            modifier = Modifier.weight(1f)
                        )
                        VerticalDivider(modifier = Modifier.height(30.dp), color = NexaHairlineBorder)
                        StyleDockToolButton(
                            label = "Ajustes",
                            icon = Icons.Default.Tune,
                            onClick = { activeSheet = LyricsToolSheet.SETTINGS },
                            testTag = "lyrics_tool_settings_button",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Bottom primary CTA matching Image 2
                    NexaStudioCtaButton(
                        text = "Ir a sincronizar",
                        leadingIcon = Icons.Default.GraphicEq,
                        enabled = project.rawLyrics.isNotBlank() || project.spanishLyrics.isNotBlank(),
                        onClick = {
                            playerController.pause()
                            onProceedToSync()
                        },
                        testTagName = "lyrics_go_to_sync_button"
                    )
                }
            }
        }
    }

    // Bottom sheets for Catalog, Font, Color, Effects, Settings, Import, Translate
    LyricsEditorModalSheet(
        activeSheet = activeSheet,
        style = project.subtitleStyle,
        aspectRatio = project.aspectRatio,
        videoFitMode = project.videoFitMode,
        hasVideo = project.videoUri != null,
        rawLyrics = project.rawLyrics,
        spanishLyrics = project.spanishLyrics,
        isOnline = isOnline,
        isTranslating = isTranslating,
        translationStatusMessage = translationStatusMessage,
        phrases = project.phrases,
        previewSampleLine = previewSampleLine,
        selectedCinematicPhraseIdx = clampedSelectedIdx,
        onSelectCinematicPhraseIdx = { selectedVerseIndex = it },
        favoriteStyleIds = favoriteStyleIds,
        recentStyleIds = recentStyleIds,
        onToggleFavoriteStyle = onToggleFavoriteStyle,
        onRecordRecentStyle = onRecordRecentStyle,
        customPresets = customPresets,
        onSaveCustomPreset = onSaveCustomPreset,
        onApplyCustomPreset = onApplyCustomPreset,
        onDeleteCustomPreset = onDeleteCustomPreset,
        onApplyPreset = onApplyPreset,
        onUpdateStyle = onUpdateStyle,
        onUpdateAspectRatio = onUpdateAspectRatio,
        onUpdateVideoFitMode = onUpdateVideoFitMode,
        onUpdateLyrics = onUpdateLyrics,
        onUpdateSpanishLyrics = onUpdateSpanishLyrics,
        onTranslateToSpanish = onTranslateToSpanish,
        onImportPrimaryTxt = { txtImportLauncher.launch(arrayOf("text/plain", "*/*")) },
        onImportSpanishTxt = { spanishTxtImportLauncher.launch(arrayOf("text/plain", "*/*")) },
        onOpenAllFontsGallery = {
            activeSheet = LyricsToolSheet.NONE
            showAllFontsDialog = true
        },
        onDismiss = { activeSheet = LyricsToolSheet.NONE }
    )

    if (showAllFontsDialog) {
        AllFontsGalleryDialog(
            selectedFont = project.subtitleStyle.font,
            onSelectFont = { chosen ->
                onUpdateStyle { it.copy(font = chosen) }
                showAllFontsDialog = false
            },
            onDismiss = { showAllFontsDialog = false }
        )
    }

    if (editingVerseIndex != null) {
        val idx = editingVerseIndex!!
        val initialText = if (isAddingNewVerse) "" else verseLines.getOrNull(idx).orEmpty()
        val initialSpanish = if (isAddingNewVerse) "" else spanishLines.getOrNull(idx).orEmpty()
        EditVerseDialog(
            index = idx,
            totalCount = verseLines.size,
            initialText = initialText,
            initialSpanish = initialSpanish,
            isNewVerse = isAddingNewVerse,
            onSave = { newText, newSpanish ->
                val updatedMain = verseLines.toMutableList()
                val updatedEs = spanishLines.toMutableList()
                if (isAddingNewVerse) {
                    updatedMain.add(newText)
                    if (newSpanish.isNotBlank() || updatedEs.isNotEmpty()) {
                        while (updatedEs.size < updatedMain.size - 1) updatedEs.add("")
                        updatedEs.add(newSpanish)
                    }
                    selectedVerseIndex = updatedMain.lastIndex
                } else if (idx in updatedMain.indices) {
                    updatedMain[idx] = newText
                    if (newSpanish.isNotBlank() || idx < updatedEs.size) {
                        while (updatedEs.size <= idx) updatedEs.add("")
                        updatedEs[idx] = newSpanish
                    }
                }
                onUpdateLyrics(updatedMain.joinToString("\n"))
                if (updatedEs.any { it.isNotBlank() }) {
                    onUpdateSpanishLyrics(updatedEs.joinToString("\n"))
                }
                editingVerseIndex = null
                isAddingNewVerse = false
            },
            onMoveUp = {
                if (!isAddingNewVerse && idx > 0 && idx < verseLines.size) {
                    val m = verseLines.toMutableList()
                    val tmp = m[idx - 1]; m[idx - 1] = m[idx]; m[idx] = tmp
                    onUpdateLyrics(m.joinToString("\n"))
                    if (idx < spanishLines.size) {
                        val s = spanishLines.toMutableList()
                        val st = s[idx - 1]; s[idx - 1] = s[idx]; s[idx] = st
                        onUpdateSpanishLyrics(s.joinToString("\n"))
                    }
                    selectedVerseIndex = idx - 1
                    editingVerseIndex = idx - 1
                }
            },
            onMoveDown = {
                if (!isAddingNewVerse && idx < verseLines.lastIndex) {
                    val m = verseLines.toMutableList()
                    val tmp = m[idx + 1]; m[idx + 1] = m[idx]; m[idx] = tmp
                    onUpdateLyrics(m.joinToString("\n"))
                    if (idx + 1 < spanishLines.size) {
                        val s = spanishLines.toMutableList()
                        val st = s[idx + 1]; s[idx + 1] = s[idx]; s[idx] = st
                        onUpdateSpanishLyrics(s.joinToString("\n"))
                    }
                    selectedVerseIndex = idx + 1
                    editingVerseIndex = idx + 1
                }
            },
            onDelete = {
                if (!isAddingNewVerse && idx in verseLines.indices) {
                    val m = verseLines.toMutableList().apply { removeAt(idx) }
                    onUpdateLyrics(m.joinToString("\n"))
                    if (idx in spanishLines.indices) {
                        val s = spanishLines.toMutableList().apply { removeAt(idx) }
                        onUpdateSpanishLyrics(s.joinToString("\n"))
                    }
                    selectedVerseIndex = (idx - 1).coerceAtLeast(0)
                }
                editingVerseIndex = null
                isAddingNewVerse = false
            },
            onDismiss = {
                editingVerseIndex = null
                isAddingNewVerse = false
            }
        )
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

    if (showFullscreen && hasAnyMedia) {
        FullscreenVideoPreviewDialog(
            videoPlayer = playerController.videoPlayer,
            hasVideo = project.videoUri != null,
            aspectRatio = project.aspectRatio,
            currentTimeMs = (currentPosMs - project.trimStartMs).coerceAtLeast(0L),
            durationMs = safeDurationMs,
            isPlaying = isPlaying,
            phrases = livePreviewPhrases,
            style = project.subtitleStyle,
            showLyrics = true,
            backgroundImageUri = project.backgroundImageUri,
            fitMode = project.videoFitMode,
            sourceVideoUri = project.videoUri,
            showWatermark = showWatermark,
            onTogglePlayPause = { playerController.togglePlayPause() },
            onDismiss = { showFullscreen = false }
        )
    }
}

private data class QuickStyleTab(
    val preset: SubtitlePreset,
    val label: String,
    val fontStyle: FontStyle,
    val fontFamily: FontFamily,
    val fontWeight: FontWeight
)

@Composable
private fun QuickLyricsAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isBusy: Boolean = false
) {
    val tint = if (enabled) NexaBrightCyan else NexaIceGray.copy(alpha = 0.45f)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .heightIn(min = 54.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 2.dp)
            .testTag(testTag)
    ) {
        if (isBusy) {
            CircularProgressIndicator(
                color = NexaBrightCyan,
                strokeWidth = 2.dp,
                modifier = Modifier.size(20.dp)
            )
        } else {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(21.dp)
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
            color = if (enabled) NexaPureWhite else NexaIceGray.copy(alpha = 0.45f),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun StyleDockToolButton(
    label: String,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    customGlyph: String? = null
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .heightIn(min = 50.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
            .testTag(testTag)
    ) {
        if (customGlyph != null) {
            Text(
                text = customGlyph,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = NexaBrightCyan
            )
        } else if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = NexaBrightCyan,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
            color = NexaPureWhite,
            maxLines = 1,
            softWrap = false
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
                            text = "Escribí el nombre de la canción y artista y presioná Buscar.",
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
                                    text = "No encontramos \"${searchState.query}\". Probá solo con el título o extraela directo del audio.",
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

/**
 * Full subtitle style editor card preserved for PreviewScreen's settings sheet
 * (with the pre-existing duplicate VideoFitMode block removed).
 */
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
            subtitle = "${NexaTextStyleCatalog.allStyles.size} estilos Pro · ${SubtitleFont.entries.size} tipografías · ${SubtitleAnimation.entries.size} efectos animados"
        )
        Spacer(modifier = Modifier.height(12.dp))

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
        Text("Presets rápidos (${SubtitlePreset.entries.size})", style = MaterialTheme.typography.labelLarge, color = NexaPureWhite)
        Spacer(modifier = Modifier.height(8.dp))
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

        Spacer(modifier = Modifier.height(12.dp))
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
                },
                modifier = Modifier.testTag("save_custom_preset_button")
            ) {
                Icon(Icons.Default.BookmarkAdd, contentDescription = null, tint = NexaBrightCyan, modifier = Modifier.size(18.dp))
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
                                Icon(Icons.Default.Close, contentDescription = "Eliminar preset ${saved.name}", tint = NexaIceGray, modifier = Modifier.size(16.dp))
                            }
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        InvertedBoldAnimatedThumbnail(
            selected = style.isInvertedBoldActive,
            onClick = { onApplyPreset(SubtitlePreset.INVERTED_BOLD) },
            modifier = Modifier.fillMaxWidth().height(84.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        InvertedBoldControlPanel(style = style, onUpdateStyle = onUpdateStyle)
        Spacer(modifier = Modifier.height(12.dp))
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
        FlameTextProControlPanel(style = style, onUpdateStyle = onUpdateStyle)

        Spacer(modifier = Modifier.height(14.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Tipografía (${SubtitleFont.entries.size} fuentes)", style = MaterialTheme.typography.labelLarge, color = NexaPureWhite)
            TextButton(onClick = { showAllFontsDialog = true }) {
                Text("Ver todas", color = NexaBrightCyan, fontWeight = FontWeight.SemiBold)
            }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(SubtitleFont.entries) { font ->
                val previewFamily = remember(font) { FontFamily(Font(font.fontRes)) }
                FilterChip(
                    selected = style.font == font,
                    onClick = { onUpdateStyle { it.copy(font = font) } },
                    label = { Text(font.label, fontFamily = previewFamily) }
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
        NexaColorSelectorRow(
            title = "Color principal",
            selectedArgb = style.primaryColorArgb,
            onColorSelected = { argb -> onUpdateStyle { it.copy(primaryColorArgb = argb) } },
            testTagPrefix = "style_primary_color"
        )
        Spacer(modifier = Modifier.height(12.dp))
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
                    onClick = { onUpdateStyle { it.copy(position = pos, verticalOffsetPercent = pos.defaultYPercent) } },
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

        Spacer(modifier = Modifier.height(12.dp))
        SheetSliderRow("Tamaño de letra", "${style.fontSizeSp.toInt()} sp", style.fontSizeSp, 22f..60f) { size ->
            onUpdateStyle { it.copy(fontSizeSp = size) }
        }
        SheetSliderRow("Altura vertical", "${(style.verticalOffsetPercent * 100).toInt()}%", style.verticalOffsetPercent, 0.14f..0.88f) { y ->
            onUpdateStyle { it.copy(verticalOffsetPercent = y) }
        }
        SheetToggleRow("Contorno (stroke)", style.outlineEnabled) { on ->
            onUpdateStyle { it.copy(outlineEnabled = on) }
        }
        SheetToggleRow("Sombra / brillo", style.shadowEnabled) { on ->
            onUpdateStyle { it.copy(shadowEnabled = on) }
        }
        SheetToggleRow("Mostrar en MAYÚSCULAS", style.uppercase) { up ->
            onUpdateStyle { it.copy(uppercase = up) }
        }
        SheetToggleRow("Mostrar traducción en español", style.showSpanishSubtitle) { show ->
            onUpdateStyle { it.copy(showSpanishSubtitle = show) }
        }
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
                            text = "Elegí cualquier tipografía con vista previa real",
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
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = NexaBrightCyan) },
                    trailingIcon = if (query.isNotEmpty()) {
                        {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Limpiar búsqueda", tint = NexaIceGray)
                            }
                        }
                    } else null,
                    placeholder = { Text("Buscar fuente...", color = NexaIceGray.copy(alpha = 0.6f)) },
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
