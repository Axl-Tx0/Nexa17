package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Merge
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay5
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.repository.OfflineModelRepository
import com.example.domain.model.DiagnosticSeverity
import com.example.domain.model.LyricPhrase
import com.example.domain.model.OfflineModelPack
import com.example.domain.model.OfflineModelStatus
import com.example.domain.model.SyncEngineType
import com.example.domain.model.SyncGranularity
import com.example.domain.model.VideoProject
import com.example.domain.model.WordTiming
import com.example.engine.sync.SyncValidator
import com.example.ui.components.FullscreenVideoPreviewDialog
import com.example.ui.components.NexaPrimaryButton
import com.example.ui.components.NexaSecondaryButton
import com.example.ui.components.NexaStudioCtaButton
import com.example.ui.components.NexaStudioOutlinedButton
import com.example.ui.components.NexaTopBar
import com.example.ui.components.NexaVideoStage
import com.example.ui.components.NexaWaveformBar
import com.example.ui.components.WorkflowStepStrip
import com.example.ui.components.formatTimeCentis
import com.example.ui.components.rememberNexaDualPlayer
import com.example.ui.theme.NexaBrightCyan
import com.example.ui.theme.NexaElectricBlue
import com.example.ui.theme.NexaErrorRed
import com.example.ui.theme.NexaHairlineBorder
import com.example.ui.theme.NexaIceGray
import com.example.ui.theme.NexaPureWhite
import com.example.ui.theme.NexaSuccessGreen
import com.example.ui.theme.NexaSurfaceBorder
import com.example.ui.theme.NexaSurfaceDark
import com.example.ui.theme.NexaSurfaceElevated
import com.example.ui.theme.NexaVoidBlack
import com.example.ui.theme.NexaWarningAmber
import com.example.ui.viewmodel.SyncUiState

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SyncScreen(
    project: VideoProject,
    isOnline: Boolean,
    offlineModels: List<OfflineModelPack>,
    syncState: SyncUiState,
    waveformPeaks: List<Float> = emptyList(),
    onBack: () -> Unit,
    onStepNavigate: (Int) -> Unit,
    onChangeGranularity: (SyncGranularity) -> Unit,
    onRunAutoSync: (SyncEngineType?) -> Unit,
    onCancelSync: () -> Unit,
    onUpdatePhraseTiming: (phraseIndex: Int, newStartMs: Long, newEndMs: Long) -> Unit,
    onUpdateWordTiming: (phraseIndex: Int, wordIndex: Int, newStartMs: Long, newEndMs: Long) -> Unit,
    onUpdateTranslationWordTiming: (phraseIndex: Int, wordIndex: Int, newStartMs: Long, newEndMs: Long) -> Unit,
    onSaveTapSyncedPhrases: (List<LyricPhrase>) -> Unit,
    onApplyEditedLyricsKeepingTiming: () -> Unit = {},
    onShiftAllPhrases: (Long) -> Unit,
    canUndoSync: Boolean,
    canRedoSync: Boolean,
    onUndoSync: () -> Unit,
    onRedoSync: () -> Unit,
    onClearSync: () -> Unit,
    onEditPhraseText: (phraseIndex: Int, newPrimary: String, newTranslation: String) -> Unit = { _, _, _ -> },
    onDeletePhrase: (phraseIndex: Int) -> Unit = {},
    onSplitPhrase: (phraseIndex: Int) -> Unit = {},
    onMergePhraseWithNext: (phraseIndex: Int) -> Unit = {},
    autoSaveEnabled: Boolean = true,
    onManualSave: () -> Unit = {},
    onOpenOfflineDownloads: () -> Unit,
    onProceedToPreview: () -> Unit,
    onGoHome: () -> Unit = {}
) {
    val hasOfflineVad = offlineModels.any {
        it.id == OfflineModelRepository.MODEL_ID_VAD_ACOUSTIC && it.status == OfflineModelStatus.INSTALLED
    }

    val currentPosMsState = remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(project.effectiveDurationMs) }
    var isPlaying by remember { mutableStateOf(false) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }
    var showSpeedMenu by remember { mutableStateOf(false) }
    var showModeMenu by remember { mutableStateOf(false) }
    var showTapSyncSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showFullscreen by remember { mutableStateOf(false) }
    var wordMode by remember(project.syncGranularity) {
        mutableStateOf(project.syncGranularity == SyncGranularity.WORD_BY_WORD)
    }

    var selectedPhraseIndex by remember { mutableIntStateOf(0) }
    var singleRetapPhraseIdx by remember { mutableIntStateOf(-1) }
    var singleRetapStartMs by remember { mutableLongStateOf(-1L) }

    val playerController = rememberNexaDualPlayer(
        videoUri = project.videoUri,
        audioUri = project.audioUri,
        useOriginalAudio = project.useOriginalAudio,
        clipStartMs = if (project.isTrimmed) project.resolvedTrimStartMs else 0L,
        clipEndMs = if (project.isTrimmed) project.resolvedTrimEndMs else 0L,
        pollIntervalMs = 80L,
        playbackSpeed = playbackSpeed,
        audioVolume = project.audioVolumePercent,
        audioFadeInMs = project.audioFadeInMs,
        audioFadeOutMs = project.audioFadeOutMs,
        onPositionUpdate = { pos, dur, playing ->
            currentPosMsState.longValue = pos
            if (dur > 0L && dur != durationMs) durationMs = dur
            if (playing != isPlaying) isPlaying = playing
        }
    )

    val rawLines = remember(project.rawLyrics, project.spanishLyrics) {
        project.rawLyrics.ifBlank { project.spanishLyrics }
            .lines()
            .map { it.trim() }
            .filter { it.isNotBlank() }
    }
    val spanishPreviewLines = remember(project.rawLyrics, project.spanishLyrics) {
        if (project.rawLyrics.isBlank()) emptyList()
        else project.spanishLyrics.lines().map { it.trim() }.filter { it.isNotBlank() }
    }
    var tapLineIndex by remember { mutableIntStateOf(0) }
    var tapStartBaseIndex by remember { mutableIntStateOf(0) }
    var activeLineStartMs by remember { mutableLongStateOf(-1L) }
    val capturedTapPhrases = remember { mutableStateListOf<LyricPhrase>() }
    var editingPhraseIndex by remember { mutableIntStateOf(-1) }
    var editPrimaryDraft by remember { mutableStateOf("") }
    var editSpanishDraft by remember { mutableStateOf("") }

    val activePlayingPhraseIndex by remember(project.phrases, showTapSyncSheet) {
        derivedStateOf {
            if (showTapSyncSheet || !isPlaying || project.phrases.isEmpty()) {
                -1
            } else {
                val pos = currentPosMsState.longValue
                project.phrases.indexOfFirst { pos in it.startMs..it.endMs }
            }
        }
    }

    val safeSelectedIdx = if (project.phrases.isNotEmpty()) {
        selectedPhraseIndex.coerceIn(0, project.phrases.lastIndex)
    } else {
        -1
    }
    val selectedPhrase = project.phrases.getOrNull(safeSelectedIdx)
    val highlightedIdx = if (activePlayingPhraseIndex >= 0) activePlayingPhraseIndex else safeSelectedIdx

    fun resetTapSyncFromZero(autoPlay: Boolean = false) {
        capturedTapPhrases.clear()
        tapLineIndex = 0
        tapStartBaseIndex = 0
        activeLineStartMs = -1L
        playerController.restartFromBeginning(autoPlay = autoPlay)
    }

    fun captureActiveTapLine(endAtMs: Long, startNextImmediately: Boolean) {
        if (tapLineIndex !in rawLines.indices || activeLineStartMs < 0L) return
        val currentLineText = rawLines[tapLineIndex]
        val endMs = endAtMs.coerceAtLeast(activeLineStartMs + 180L)
        val words = buildFastTapWords(currentLineText, activeLineStartMs, endMs)
        val esLine = spanishPreviewLines.getOrNull(tapLineIndex)
        val esWords = if (!esLine.isNullOrBlank()) {
            buildFastTapWords(esLine, activeLineStartMs, endMs)
        } else {
            emptyList()
        }
        capturedTapPhrases.add(
            LyricPhrase(
                text = currentLineText,
                startMs = activeLineStartMs,
                endMs = endMs,
                words = words,
                confidence = 1f,
                translationText = esLine,
                translationWords = esWords
            )
        )
        val nextIndex = tapLineIndex + 1
        tapLineIndex = nextIndex
        activeLineStartMs = if (startNextImmediately && nextIndex < rawLines.size) {
            endMs
        } else {
            -1L
        }
    }

    val hasAnyMedia = project.effectiveAudioUri != null

    Scaffold(
        containerColor = NexaVoidBlack,
        topBar = {
            Column(modifier = Modifier.fillMaxWidth().background(NexaVoidBlack)) {
                NexaTopBar(
                    title = "Sincronización",
                    showBrandWordmark = true,
                    onBack = {
                        playerController.pause()
                        onBack()
                    },
                    actions = {
                        if (!autoSaveEnabled) {
                            IconButton(
                                onClick = onManualSave,
                                modifier = Modifier.testTag("sync_manual_save_button")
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
                            modifier = Modifier.testTag("sync_go_home_button")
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
                    currentStep = 3,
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
                .testTag("sync_screen")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Live video + subtitle preview matching Image 3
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
                ) {
                    if (hasAnyMedia) {
                        NexaVideoStage(
                            videoPlayer = playerController.videoPlayer,
                            hasVideo = project.videoUri != null,
                            aspectRatio = project.aspectRatio,
                            currentTimeMs = currentPosMsState.longValue,
                            phrases = project.phrases,
                            style = project.subtitleStyle,
                            showLyrics = true,
                            backgroundImageUri = project.backgroundImageUri,
                            fitMode = project.videoFitMode,
                            sourceVideoUri = project.videoUri,
                            modifier = Modifier.fillMaxSize()
                        )
                        IconButton(
                            onClick = { showFullscreen = true },
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(4.dp)
                                .testTag("sync_fullscreen_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Fullscreen,
                                contentDescription = "Pantalla completa",
                                tint = NexaPureWhite,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    } else {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Text(
                                text = "Importá video o audio para sincronizar",
                                style = MaterialTheme.typography.bodyMedium,
                                color = NexaIceGray
                            )
                        }
                    }
                }

                // Transport row: blue circular play + waveform + time pill + speed pill
                SyncTransportRow(
                    positionMsProvider = { currentPosMsState.longValue },
                    durationMs = durationMs.coerceAtLeast(1L),
                    isPlaying = isPlaying,
                    playbackSpeed = playbackSpeed,
                    showSpeedMenu = showSpeedMenu,
                    waveformPeaks = waveformPeaks,
                    phrases = project.phrases,
                    enabled = hasAnyMedia,
                    onTogglePlay = { playerController.togglePlayPause() },
                    onSeekTo = { playerController.seekTo(it) },
                    onOpenSpeedMenu = { showSpeedMenu = true },
                    onDismissSpeedMenu = { showSpeedMenu = false },
                    onSelectSpeed = { spd ->
                        playbackSpeed = spd
                        showSpeedMenu = false
                    }
                )

                // Status banners when running / error / success
                when (syncState) {
                    is SyncUiState.Running -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = NexaSurfaceDark,
                            border = BorderStroke(1.dp, NexaBrightCyan.copy(alpha = 0.5f)),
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
                                    Text(
                                        text = syncState.statusMessage,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = NexaPureWhite,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    TextButton(
                                        onClick = onCancelSync,
                                        modifier = Modifier.testTag("sync_cancel_button")
                                    ) {
                                        Text("Cancelar", color = NexaErrorRed, fontSize = 12.sp)
                                    }
                                }
                                LinearProgressIndicator(
                                    color = NexaBrightCyan,
                                    trackColor = NexaSurfaceBorder,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                    is SyncUiState.Error -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = NexaErrorRed.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, NexaErrorRed.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = NexaErrorRed, modifier = Modifier.size(18.dp))
                                Text(
                                    text = syncState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NexaPureWhite,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                TextButton(
                                    onClick = {
                                        playerController.pause()
                                        onRunAutoSync(SyncEngineType.OFFLINE_ACOUSTIC_VAD)
                                    },
                                    modifier = Modifier.testTag("sync_error_fallback_vad_button")
                                ) {
                                    Text("VAD", color = NexaBrightCyan, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                    is SyncUiState.Success -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = NexaSuccessGreen.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, NexaSuccessGreen.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = NexaSuccessGreen, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "${syncState.engineUsed.label}: ${syncState.phraseCount} frases · ${syncState.wordCount} palabras",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NexaPureWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    else -> Unit
                }

                if (project.hasLyricsSyncMismatch && project.canUpdateSyncedTextsKeepingTiming) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = NexaWarningAmber.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, NexaWarningAmber.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.WarningAmber, contentDescription = null, tint = NexaWarningAmber, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Editaste la letra.",
                                style = MaterialTheme.typography.bodySmall,
                                color = NexaPureWhite,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onApplyEditedLyricsKeepingTiming) {
                                Text("Actualizar texto", color = NexaWarningAmber, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Versos header + Por frase / Por palabra dropdown pill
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
                        color = NexaPureWhite,
                        modifier = Modifier.weight(1f)
                    )
                    Box {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = NexaSurfaceDark,
                            border = BorderStroke(1.dp, NexaHairlineBorder),
                            modifier = Modifier
                                .heightIn(min = 38.dp)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { showModeMenu = true }
                                .testTag("sync_mode_dropdown_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = if (wordMode) "Por palabra" else "Por frase",
                                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                                    color = NexaPureWhite
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Default.ExpandMore,
                                    contentDescription = "Cambiar modo",
                                    tint = NexaPureWhite,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = showModeMenu,
                            onDismissRequest = { showModeMenu = false },
                            containerColor = NexaSurfaceElevated
                        ) {
                            DropdownMenuItem(
                                text = { Text("Por frase", color = NexaPureWhite) },
                                onClick = {
                                    wordMode = false
                                    showModeMenu = false
                                    onChangeGranularity(SyncGranularity.PHRASE_BY_PHRASE)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Por palabra", color = NexaPureWhite) },
                                onClick = {
                                    wordMode = true
                                    showModeMenu = false
                                    onChangeGranularity(SyncGranularity.WORD_BY_WORD)
                                }
                            )
                        }
                    }
                }
            }

            // Verses list (Por frase) or Word editor (Por palabra)
            if (project.phrases.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 16.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = NexaSurfaceDark,
                        border = BorderStroke(1.dp, NexaHairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(18.dp)
                        ) {
                            Text(
                                text = "Aún no hay frases sincronizadas",
                                style = MaterialTheme.typography.titleSmall,
                                color = NexaPureWhite
                            )
                            Text(
                                text = "Tocá \"Alinear con IA\" o \"Tap Sync\" abajo para sincronizar la letra con tu audio.",
                                style = MaterialTheme.typography.bodySmall,
                                color = NexaIceGray
                            )
                        }
                    }
                }
            } else if (!wordMode) {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    itemsIndexed(project.phrases, key = { idx, p -> "${p.id}_$idx" }) { index, phrase ->
                        val isActive = index == highlightedIdx
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isActive) NexaElectricBlue else NexaSurfaceDark,
                            border = if (isActive) null else BorderStroke(1.dp, NexaHairlineBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    selectedPhraseIndex = index
                                    playerController.seekTo(phrase.startMs)
                                }
                                .testTag("sync_phrase_row_$index")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (isActive) {
                                    Box(
                                        modifier = Modifier
                                            .width(4.dp)
                                            .height(48.dp)
                                            .background(NexaBrightCyan)
                                    )
                                }
                                Text(
                                    text = formatTimeCentis(phrase.startMs),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = 13.5.sp,
                                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (isActive) NexaPureWhite else NexaPureWhite.copy(alpha = 0.85f),
                                    modifier = Modifier.padding(horizontal = 12.dp)
                                )
                                VerticalDivider(
                                    modifier = Modifier.height(26.dp),
                                    color = if (isActive) NexaPureWhite.copy(alpha = 0.35f) else NexaHairlineBorder
                                )
                                Text(
                                    text = phrase.text,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontSize = 14.5.sp,
                                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal
                                    ),
                                    color = NexaPureWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 12.dp)
                                )
                                IconButton(
                                    onClick = {
                                        selectedPhraseIndex = index
                                        playerController.seekTo(phrase.startMs)
                                        playerController.play()
                                    },
                                    modifier = Modifier.testTag("sync_play_phrase_$index")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = "Reproducir verso",
                                        tint = NexaPureWhite,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // Por palabra interactive editor for the selected phrase
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    if (selectedPhrase != null) {
                        var selectedWordIdx by remember(selectedPhrase.id) { mutableIntStateOf(0) }
                        Text(
                            text = "Verso ${safeSelectedIdx + 1}: ${selectedPhrase.text}",
                            style = MaterialTheme.typography.titleSmall,
                            color = NexaBrightCyan,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (selectedPhrase.words.isNotEmpty()) {
                            val safeWordIdx = selectedWordIdx.coerceIn(0, selectedPhrase.words.lastIndex)
                            val selectedWord = selectedPhrase.words[safeWordIdx]
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                selectedPhrase.words.forEachIndexed { wIdx, word ->
                                    FilterChip(
                                        selected = wIdx == safeWordIdx,
                                        onClick = {
                                            selectedWordIdx = wIdx
                                            playerController.seekTo(word.startMs)
                                        },
                                        label = {
                                            Text(
                                                "${word.text} (${formatTimeCentis(word.startMs)})",
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            containerColor = NexaSurfaceDark,
                                            labelColor = NexaPureWhite,
                                            selectedContainerColor = NexaElectricBlue,
                                            selectedLabelColor = NexaPureWhite
                                        )
                                    )
                                }
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                listOf(-100L to "-0,1 s", -50L to "-50 ms", 50L to "+50 ms", 100L to "+0,1 s").forEach { (delta, label) ->
                                    NexaStudioOutlinedButton(
                                        text = label,
                                        borderColor = NexaHairlineBorder,
                                        onClick = {
                                            val ns = (selectedWord.startMs + delta).coerceAtLeast(0L)
                                            val ne = (selectedWord.endMs + delta).coerceAtLeast(ns + 50L)
                                            onUpdateWordTiming(safeSelectedIdx, safeWordIdx, ns, ne)
                                        },
                                        testTagName = "sync_word_nudge_${safeSelectedIdx}_$delta",
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        if (selectedPhrase.translationWords.isNotEmpty()) {
                            var selectedEsIdx by remember(selectedPhrase.id) { mutableIntStateOf(0) }
                            val safeEsIdx = selectedEsIdx.coerceIn(0, selectedPhrase.translationWords.lastIndex)
                            val selectedEsWord = selectedPhrase.translationWords[safeEsIdx]
                            HorizontalDivider(color = NexaHairlineBorder)
                            Text("Palabras en español", style = MaterialTheme.typography.labelLarge, color = NexaBrightCyan)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                selectedPhrase.translationWords.forEachIndexed { wIdx, word ->
                                    FilterChip(
                                        selected = wIdx == safeEsIdx,
                                        onClick = { selectedEsIdx = wIdx },
                                        label = {
                                            Text(
                                                "${word.text} (${formatTimeCentis(word.startMs)})",
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                    )
                                }
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                listOf(-100L to "-0,1 s", -50L to "-50 ms", 50L to "+50 ms", 100L to "+0,1 s").forEach { (delta, label) ->
                                    NexaStudioOutlinedButton(
                                        text = label,
                                        borderColor = NexaHairlineBorder,
                                        onClick = {
                                            val ns = (selectedEsWord.startMs + delta).coerceAtLeast(selectedPhrase.startMs)
                                            val ne = (selectedEsWord.endMs + delta).coerceAtLeast(ns + 50L)
                                            onUpdateTranslationWordTiming(safeSelectedIdx, safeEsIdx, ns, ne)
                                        },
                                        testTagName = "sync_es_word_nudge_${safeSelectedIdx}_$delta",
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        // Compact verse switcher pills
                        HorizontalDivider(color = NexaHairlineBorder)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            project.phrases.forEachIndexed { idx, _ ->
                                FilterChip(
                                    selected = idx == safeSelectedIdx,
                                    onClick = { selectedPhraseIndex = idx },
                                    label = { Text("${idx + 1}") }
                                )
                            }
                        }
                    }
                }
            }

            // Bottom adjustment + 3-tool strip + CTA matching Image 3
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(NexaVoidBlack)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Ajustar verso",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = NexaPureWhite,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onUndoSync,
                        enabled = canUndoSync,
                        modifier = Modifier.testTag("sync_undo_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Undo,
                            contentDescription = "Deshacer",
                            tint = if (canUndoSync) NexaBrightCyan else NexaIceGray.copy(alpha = 0.35f)
                        )
                    }
                    IconButton(
                        onClick = onRedoSync,
                        enabled = canRedoSync,
                        modifier = Modifier.testTag("sync_redo_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Redo,
                            contentDescription = "Rehacer",
                            tint = if (canRedoSync) NexaBrightCyan else NexaIceGray.copy(alpha = 0.35f)
                        )
                    }
                }

                // −0,1 s | 01:19.00 | +0,1 s
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    NexaStudioOutlinedButton(
                        text = "−0,1 s",
                        borderColor = NexaHairlineBorder,
                        containerColor = NexaSurfaceDark,
                        enabled = selectedPhrase != null,
                        onClick = {
                            if (selectedPhrase != null && safeSelectedIdx >= 0) {
                                val ns = (selectedPhrase.startMs - 100L).coerceAtLeast(0L)
                                val ne = (selectedPhrase.endMs - 100L).coerceAtLeast(ns + 120L)
                                onUpdatePhraseTiming(safeSelectedIdx, ns, ne)
                                playerController.seekTo(ns)
                            }
                        },
                        testTagName = "sync_nudge_minus_button",
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = NexaSurfaceDark,
                        border = BorderStroke(1.dp, NexaHairlineBorder),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = selectedPhrase?.let { formatTimeCentis(it.startMs) } ?: "00:00.00",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = NexaPureWhite
                            )
                        }
                    }
                    NexaStudioOutlinedButton(
                        text = "+0,1 s",
                        borderColor = NexaHairlineBorder,
                        containerColor = NexaSurfaceDark,
                        enabled = selectedPhrase != null,
                        onClick = {
                            if (selectedPhrase != null && safeSelectedIdx >= 0) {
                                val ns = selectedPhrase.startMs + 100L
                                val ne = (selectedPhrase.endMs + 100L).coerceAtLeast(ns + 120L)
                                onUpdatePhraseTiming(safeSelectedIdx, ns, ne)
                                playerController.seekTo(ns)
                            }
                        },
                        testTagName = "sync_nudge_plus_button",
                        modifier = Modifier.weight(1f)
                    )
                }

                HorizontalDivider(color = NexaHairlineBorder)

                // 3-tool bottom strip: Alinear con IA | Tap Sync | Ajustes
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SyncToolStripButton(
                        icon = Icons.Default.AutoAwesome,
                        label = "Alinear con IA",
                        onClick = {
                            playerController.pause()
                            onRunAutoSync(null)
                        },
                        testTag = "sync_start_button",
                        modifier = Modifier.weight(1f)
                    )
                    VerticalDivider(modifier = Modifier.height(34.dp), color = NexaHairlineBorder)
                    SyncToolStripButton(
                        icon = Icons.Default.TouchApp,
                        label = "Tap Sync",
                        onClick = {
                            showTapSyncSheet = true
                            resetTapSyncFromZero(autoPlay = false)
                        },
                        testTag = "sync_toggle_manual_tap_button",
                        modifier = Modifier.weight(1f)
                    )
                    VerticalDivider(modifier = Modifier.height(34.dp), color = NexaHairlineBorder)
                    SyncToolStripButton(
                        icon = Icons.Default.Settings,
                        label = "Ajustes",
                        onClick = { showSettingsSheet = true },
                        testTag = "sync_settings_sheet_button",
                        modifier = Modifier.weight(1f)
                    )
                }

                NexaStudioCtaButton(
                    text = "Ir a vista previa",
                    enabled = project.phrases.isNotEmpty(),
                    onClick = {
                        playerController.pause()
                        onProceedToPreview()
                    },
                    testTagName = "sync_go_to_preview_button"
                )
            }
        }
    }

    // Phrase edit dialog
    if (editingPhraseIndex in project.phrases.indices) {
        val targetIdx = editingPhraseIndex
        AlertDialog(
            onDismissRequest = { editingPhraseIndex = -1 },
            containerColor = NexaSurfaceElevated,
            title = { Text("Editar frase #${targetIdx + 1}", color = NexaPureWhite) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editPrimaryDraft,
                        onValueChange = { editPrimaryDraft = it },
                        label = { Text("Letra principal", color = NexaIceGray) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NexaBrightCyan,
                            unfocusedBorderColor = NexaSurfaceBorder,
                            focusedTextColor = NexaPureWhite,
                            unfocusedTextColor = NexaPureWhite
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editSpanishDraft,
                        onValueChange = { editSpanishDraft = it },
                        label = { Text("Traducción al español (opcional)", color = NexaIceGray) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NexaBrightCyan,
                            unfocusedBorderColor = NexaSurfaceBorder,
                            focusedTextColor = NexaPureWhite,
                            unfocusedTextColor = NexaPureWhite
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = editPrimaryDraft.isNotBlank(),
                    onClick = {
                        onEditPhraseText(targetIdx, editPrimaryDraft.trim(), editSpanishDraft.trim())
                        editingPhraseIndex = -1
                    }
                ) {
                    Text("Guardar", color = NexaBrightCyan, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingPhraseIndex = -1 }) {
                    Text("Cancelar", color = NexaIceGray)
                }
            }
        )
    }

    // Tap Sync Bottom Sheet (full manual real-time studio preserved!)
    if (showTapSyncSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = {
                playerController.pause()
                showTapSyncSheet = false
            },
            sheetState = sheetState,
            containerColor = NexaSurfaceDark,
            contentColor = NexaPureWhite
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 580.dp)
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 20.dp)
            ) {
                Text(
                    text = "Tap Sync en vivo",
                    style = MaterialTheme.typography.titleLarge,
                    color = NexaPureWhite
                )
                TapSyncTransportAndSlider(
                    positionMsProvider = { currentPosMsState.longValue },
                    durationMs = durationMs,
                    isPlaying = isPlaying,
                    playbackSpeed = playbackSpeed,
                    onChangeSpeed = { playbackSpeed = it },
                    waveformPeaks = waveformPeaks,
                    phrases = project.phrases,
                    tapLineIndex = tapLineIndex,
                    totalLines = rawLines.size,
                    onRestart = { playerController.restartFromBeginning(autoPlay = false) },
                    onReplay5s = {
                        val target = (playerController.currentPositionMs() - 5_000L).coerceAtLeast(0L)
                        playerController.seekTo(target)
                    },
                    onTogglePlayPause = { playerController.togglePlayPause() },
                    onSeekTo = { targetMs -> playerController.seekTo(targetMs) }
                )

                if (capturedTapPhrases.isEmpty() && activeLineStartMs < 0L && rawLines.size > 1) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Empezar desde verso #${tapLineIndex + 1}",
                            style = MaterialTheme.typography.labelLarge,
                            color = NexaIceGray
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                enabled = tapLineIndex > 0,
                                onClick = {
                                    val prev = (tapLineIndex - 1).coerceAtLeast(0)
                                    tapLineIndex = prev
                                    tapStartBaseIndex = prev
                                    val seekMs = project.phrases.getOrNull(prev)?.startMs ?: 0L
                                    if (seekMs > 0L) playerController.seekTo(seekMs)
                                },
                                modifier = Modifier.testTag("tap_sync_prev_start_verse")
                            ) { Text("-", color = NexaPureWhite) }
                            OutlinedButton(
                                enabled = tapLineIndex < rawLines.lastIndex,
                                onClick = {
                                    val next = (tapLineIndex + 1).coerceAtMost(rawLines.lastIndex)
                                    tapLineIndex = next
                                    tapStartBaseIndex = next
                                    val seekMs = project.phrases.getOrNull(next)?.startMs ?: 0L
                                    if (seekMs > 0L) playerController.seekTo(seekMs)
                                },
                                modifier = Modifier.testTag("tap_sync_next_start_verse")
                            ) { Text("+", color = NexaPureWhite) }
                        }
                    }
                }

                if (tapLineIndex < rawLines.size) {
                    val currentLineText = rawLines[tapLineIndex]
                    val currentEsLine = spanishPreviewLines.getOrNull(tapLineIndex)
                    val nextLineText = rawLines.getOrNull(tapLineIndex + 1)
                    val hasNextLine = nextLineText != null
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = NexaSurfaceElevated,
                        border = BorderStroke(
                            1.dp,
                            if (activeLineStartMs >= 0L) NexaSuccessGreen else NexaElectricBlue
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = if (activeLineStartMs >= 0L) {
                                    "CANTANDO AHORA (inicio ${SyncValidator.formatMs(activeLineStartMs)})"
                                } else {
                                    "SIGUIENTE VERSO (tocá al empezar)"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (activeLineStartMs >= 0L) NexaSuccessGreen else NexaBrightCyan
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(currentLineText, style = MaterialTheme.typography.titleMedium, color = NexaPureWhite)
                            if (!currentEsLine.isNullOrBlank()) {
                                Text("ES: $currentEsLine", style = MaterialTheme.typography.bodySmall, color = NexaBrightCyan)
                            }
                            if (!nextLineText.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("Próximo: $nextLineText", style = MaterialTheme.typography.labelSmall, color = NexaIceGray, maxLines = 1)
                            }
                        }
                    }

                    NexaPrimaryButton(
                        text = when {
                            activeLineStartMs < 0L -> "MARCAR INICIO DE VERSO"
                            hasNextLine -> "SIGUIENTE VERSO (1 TOQUE)"
                            else -> "MARCAR FIN (ÚLTIMO VERSO)"
                        },
                        icon = Icons.Default.TouchApp,
                        onClick = {
                            if (!playerController.isPlaying()) playerController.play()
                            val nowMs = playerController.currentPositionMs()
                            if (activeLineStartMs < 0L) {
                                activeLineStartMs = nowMs
                            } else {
                                captureActiveTapLine(nowMs, startNextImmediately = hasNextLine)
                            }
                        },
                        testTagName = "tap_sync_mark_button",
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (activeLineStartMs >= 0L && hasNextLine) {
                        NexaSecondaryButton(
                            text = "Solo marcar fin (pausa musical)",
                            icon = Icons.Default.Pause,
                            onClick = {
                                captureActiveTapLine(playerController.currentPositionMs(), startNextImmediately = false)
                            },
                            testTagName = "tap_sync_end_pause_button",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                } else {
                    Text(
                        text = "¡Todas las frases marcadas! Guardá para aplicar los tiempos.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = NexaSuccessGreen
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    NexaStudioOutlinedButton(
                        text = "Deshacer última",
                        leadingIcon = Icons.AutoMirrored.Filled.Undo,
                        borderColor = NexaHairlineBorder,
                        iconTint = NexaBrightCyan,
                        enabled = activeLineStartMs >= 0L || capturedTapPhrases.isNotEmpty(),
                        onClick = {
                            if (activeLineStartMs >= 0L) {
                                val rewindTarget = (activeLineStartMs - 2_000L).coerceAtLeast(0L)
                                activeLineStartMs = -1L
                                playerController.seekTo(rewindTarget)
                            } else if (capturedTapPhrases.isNotEmpty()) {
                                val removed = capturedTapPhrases.removeAt(capturedTapPhrases.lastIndex)
                                tapLineIndex = (tapLineIndex - 1).coerceAtLeast(0)
                                playerController.seekTo((removed.startMs - 2_000L).coerceAtLeast(0L))
                            }
                        },
                        testTagName = "tap_sync_undo_button",
                        modifier = Modifier.weight(1f)
                    )
                    NexaStudioOutlinedButton(
                        text = "Empezar de cero",
                        leadingIcon = Icons.Default.DeleteOutline,
                        borderColor = NexaErrorRed.copy(alpha = 0.55f),
                        contentColor = NexaErrorRed,
                        iconTint = NexaErrorRed,
                        onClick = {
                            resetTapSyncFromZero(autoPlay = false)
                            if (project.phrases.isNotEmpty()) onClearSync()
                        },
                        testTagName = "tap_sync_restart_zero_button",
                        modifier = Modifier.weight(1f)
                    )
                }

                if (capturedTapPhrases.isNotEmpty()) {
                    NexaStudioCtaButton(
                        text = "Guardar ${capturedTapPhrases.size} frases manuales",
                        leadingIcon = Icons.Default.CheckCircle,
                        showTrailingArrow = false,
                        onClick = {
                            playerController.pause()
                            val firstNewStart = capturedTapPhrases.first().startMs
                            val preservedPrefix = if (tapStartBaseIndex > 0 && project.phrases.size >= tapStartBaseIndex) {
                                project.phrases.take(tapStartBaseIndex).filter { it.startMs < firstNewStart }
                            } else {
                                emptyList()
                            }
                            onSaveTapSyncedPhrases(preservedPrefix + capturedTapPhrases.toList())
                            showTapSyncSheet = false
                        },
                        testTagName = "tap_sync_save_button"
                    )
                }
            }
        }
    }

    // Advanced Sync Settings Bottom Sheet (VAD, Offsets, Phrase Actions, Diagnostics, Offline Downloads, Clear)
    if (showSettingsSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showSettingsSheet = false },
            sheetState = sheetState,
            containerColor = NexaSurfaceDark,
            contentColor = NexaPureWhite
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 580.dp)
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 20.dp)
            ) {
                Text("Ajustes de sincronización", style = MaterialTheme.typography.titleLarge, color = NexaPureWhite)

                NexaStudioOutlinedButton(
                    text = if (hasOfflineVad) "Sincronizar con VAD Offline" else "Sincronizar con VAD Local",
                    leadingIcon = Icons.Default.GraphicEq,
                    iconTint = NexaBrightCyan,
                    onClick = {
                        showSettingsSheet = false
                        playerController.pause()
                        onRunAutoSync(SyncEngineType.OFFLINE_ACOUSTIC_VAD)
                    },
                    testTagName = "sync_offline_vad_button",
                    modifier = Modifier.fillMaxWidth()
                )

                NexaStudioOutlinedButton(
                    text = "Modelos offline",
                    leadingIcon = Icons.Default.CloudDownload,
                    borderColor = NexaHairlineBorder,
                    iconTint = NexaBrightCyan,
                    onClick = {
                        showSettingsSheet = false
                        onOpenOfflineDownloads()
                    },
                    testTagName = "sync_open_offline_models_button",
                    modifier = Modifier.fillMaxWidth()
                )

                if (selectedPhrase != null && safeSelectedIdx >= 0) {
                    HorizontalDivider(color = NexaHairlineBorder)
                    Text(
                        text = "Verso seleccionado #${safeSelectedIdx + 1}",
                        style = MaterialTheme.typography.labelLarge,
                        color = NexaBrightCyan
                    )
                    Text(selectedPhrase.text, style = MaterialTheme.typography.bodySmall, color = NexaPureWhite, maxLines = 2)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(
                            "In -0.1s" to { onUpdatePhraseTiming(safeSelectedIdx, (selectedPhrase.startMs - 100L).coerceAtLeast(0L), selectedPhrase.endMs) },
                            "In +0.1s" to { onUpdatePhraseTiming(safeSelectedIdx, selectedPhrase.startMs + 100L, selectedPhrase.endMs) },
                            "Fin -0.1s" to { onUpdatePhraseTiming(safeSelectedIdx, selectedPhrase.startMs, (selectedPhrase.endMs - 100L).coerceAtLeast(selectedPhrase.startMs + 120L)) },
                            "Fin +0.1s" to { onUpdatePhraseTiming(safeSelectedIdx, selectedPhrase.startMs, selectedPhrase.endMs + 100L) }
                        ).forEach { (label, act) ->
                            OutlinedButton(
                                onClick = act,
                                contentPadding = PaddingValues(horizontal = 4.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(label, style = MaterialTheme.typography.labelSmall, color = NexaPureWhite, maxLines = 1)
                            }
                        }
                    }

                    val isRetapArmedForStart = singleRetapPhraseIdx == safeSelectedIdx && singleRetapStartMs == -2L
                    val isRetapMarkingEnd = singleRetapPhraseIdx == safeSelectedIdx && singleRetapStartMs >= 0L
                    NexaStudioOutlinedButton(
                        text = when {
                            isRetapArmedForStart -> "Tocá al iniciar el verso..."
                            isRetapMarkingEnd -> "Marcar fin (${SyncValidator.formatMs(singleRetapStartMs)})"
                            else -> "Re-marcar solo este verso"
                        },
                        leadingIcon = Icons.Default.TouchApp,
                        iconTint = NexaBrightCyan,
                        onClick = {
                            when {
                                isRetapArmedForStart -> singleRetapStartMs = playerController.currentPositionMs()
                                isRetapMarkingEnd -> {
                                    val finalEnd = playerController.currentPositionMs().coerceAtLeast(singleRetapStartMs + 200L)
                                    onUpdatePhraseTiming(safeSelectedIdx, singleRetapStartMs, finalEnd)
                                    singleRetapPhraseIdx = -1
                                    singleRetapStartMs = -1L
                                }
                                else -> {
                                    playerController.seekTo((selectedPhrase.startMs - 1_200L).coerceAtLeast(0L))
                                    if (!playerController.isPlaying()) playerController.play()
                                    singleRetapPhraseIdx = safeSelectedIdx
                                    singleRetapStartMs = -2L
                                }
                            }
                        },
                        testTagName = "sync_retap_phrase_$safeSelectedIdx",
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        NexaStudioOutlinedButton(
                            text = "Editar texto",
                            leadingIcon = Icons.Default.Edit,
                            borderColor = NexaHairlineBorder,
                            iconTint = NexaBrightCyan,
                            onClick = {
                                editPrimaryDraft = selectedPhrase.text
                                editSpanishDraft = selectedPhrase.translationText.orEmpty()
                                editingPhraseIndex = safeSelectedIdx
                                showSettingsSheet = false
                            },
                            testTagName = "sync_edit_phrase_button_$safeSelectedIdx",
                            modifier = Modifier.weight(1f)
                        )
                        val canSplitHere = selectedPhrase.text.trim().split(TAP_WHITESPACE_REGEX).count { it.isNotBlank() } >= 2
                        NexaStudioOutlinedButton(
                            text = "Dividir",
                            leadingIcon = Icons.Default.ContentCut,
                            borderColor = NexaHairlineBorder,
                            enabled = canSplitHere,
                            onClick = { onSplitPhrase(safeSelectedIdx) },
                            testTagName = "sync_split_phrase_button_$safeSelectedIdx",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        NexaStudioOutlinedButton(
                            text = "Unir sig.",
                            leadingIcon = Icons.Default.Merge,
                            borderColor = NexaHairlineBorder,
                            enabled = safeSelectedIdx < project.phrases.lastIndex,
                            onClick = { onMergePhraseWithNext(safeSelectedIdx) },
                            testTagName = "sync_merge_phrase_button_$safeSelectedIdx",
                            modifier = Modifier.weight(1f)
                        )
                        NexaStudioOutlinedButton(
                            text = "Eliminar",
                            leadingIcon = Icons.Default.DeleteOutline,
                            borderColor = NexaErrorRed.copy(alpha = 0.55f),
                            contentColor = NexaErrorRed,
                            iconTint = NexaErrorRed,
                            onClick = {
                                onDeletePhrase(safeSelectedIdx)
                                selectedPhraseIndex = (safeSelectedIdx - 1).coerceAtLeast(0)
                            },
                            testTagName = "sync_delete_phrase_button_$safeSelectedIdx",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (project.phrases.isNotEmpty()) {
                    HorizontalDivider(color = NexaHairlineBorder)
                    Text("Desplazar todas las frases", style = MaterialTheme.typography.labelLarge, color = NexaPureWhite)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(-500L to "-0.5s", -200L to "-0.2s", -50L to "-50ms", 50L to "+50ms", 200L to "+0.2s", 500L to "+0.5s").forEach { (delta, lbl) ->
                            FilterChip(
                                selected = false,
                                onClick = { onShiftAllPhrases(delta) },
                                label = { Text(lbl) }
                            )
                        }
                    }
                }

                if (project.syncDiagnostics.isNotEmpty()) {
                    HorizontalDivider(color = NexaHairlineBorder)
                    Text("Diagnóstico", style = MaterialTheme.typography.labelLarge, color = NexaPureWhite)
                    project.syncDiagnostics.forEach { diag ->
                        val color = when (diag.severity) {
                            DiagnosticSeverity.ERROR -> NexaErrorRed
                            DiagnosticSeverity.WARNING -> NexaWarningAmber
                            DiagnosticSeverity.INFO -> NexaBrightCyan
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = color.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, color.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(diag.title, style = MaterialTheme.typography.labelLarge, color = color)
                                Text(diag.detail, style = MaterialTheme.typography.bodySmall, color = NexaPureWhite)
                            }
                        }
                    }
                }

                if (project.phrases.isNotEmpty()) {
                    HorizontalDivider(color = NexaHairlineBorder)
                    NexaStudioOutlinedButton(
                        text = "Eliminar toda la sincronización",
                        leadingIcon = Icons.Default.DeleteOutline,
                        borderColor = NexaErrorRed.copy(alpha = 0.55f),
                        contentColor = NexaErrorRed,
                        iconTint = NexaErrorRed,
                        onClick = {
                            resetTapSyncFromZero(autoPlay = false)
                            onClearSync()
                            showSettingsSheet = false
                        },
                        testTagName = "sync_delete_all_button",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    if (showFullscreen && hasAnyMedia) {
        FullscreenVideoPreviewDialog(
            videoPlayer = playerController.videoPlayer,
            hasVideo = project.videoUri != null,
            aspectRatio = project.aspectRatio,
            currentTimeMs = currentPosMsState.longValue,
            durationMs = durationMs.coerceAtLeast(1L),
            isPlaying = isPlaying,
            phrases = project.phrases,
            style = project.subtitleStyle,
            showLyrics = true,
            backgroundImageUri = project.backgroundImageUri,
            fitMode = project.videoFitMode,
            sourceVideoUri = project.videoUri,
            onTogglePlayPause = { playerController.togglePlayPause() },
            onDismiss = { showFullscreen = false }
        )
    }
}

@Composable
private fun SyncTransportRow(
    positionMsProvider: () -> Long,
    durationMs: Long,
    isPlaying: Boolean,
    playbackSpeed: Float,
    showSpeedMenu: Boolean,
    waveformPeaks: List<Float>,
    phrases: List<LyricPhrase>,
    enabled: Boolean,
    onTogglePlay: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onOpenSpeedMenu: () -> Unit,
    onDismissSpeedMenu: () -> Unit,
    onSelectSpeed: (Float) -> Unit
) {
    val currentPosMs = positionMsProvider()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(42.dp)
                .clip(CircleShape)
                .background(if (enabled) NexaElectricBlue else NexaSurfaceBorder)
                .clickable(enabled = enabled, onClick = onTogglePlay)
                .testTag("sync_transport_play_button")
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = if (isPlaying) "Pausar" else "Reproducir",
                tint = NexaPureWhite,
                modifier = Modifier.size(24.dp)
            )
        }
        NexaWaveformBar(
            peaks = waveformPeaks,
            durationMs = durationMs,
            currentPosMs = currentPosMs,
            phrases = phrases,
            showPlayheadDot = true,
            showContainerBorder = false,
            barHeight = 46.dp,
            onSeekTo = if (enabled) onSeekTo else null,
            modifier = Modifier
                .weight(1f)
                .testTag("sync_waveform_bar")
        )
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = NexaSurfaceDark,
            border = BorderStroke(1.dp, NexaHairlineBorder)
        ) {
            Text(
                text = formatTimeCentis(currentPosMs),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = NexaPureWhite,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)
            )
        }
        Box {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = NexaSurfaceDark,
                border = BorderStroke(1.dp, NexaHairlineBorder),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onOpenSpeedMenu)
                    .testTag("sync_speed_dropdown_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    val speedText = if (playbackSpeed % 1f == 0f) "${playbackSpeed.toInt()}x" else "${playbackSpeed}x"
                    Text(
                        text = speedText,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = NexaPureWhite
                    )
                    Icon(
                        imageVector = Icons.Default.ExpandMore,
                        contentDescription = "Velocidad",
                        tint = NexaPureWhite,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            DropdownMenu(
                expanded = showSpeedMenu,
                onDismissRequest = onDismissSpeedMenu,
                containerColor = NexaSurfaceElevated
            ) {
                listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f).forEach { spd ->
                    val label = if (spd % 1f == 0f) "${spd.toInt()}x" else "${spd}x"
                    DropdownMenuItem(
                        text = { Text(label, color = if (kotlin.math.abs(playbackSpeed - spd) < 0.05f) NexaBrightCyan else NexaPureWhite) },
                        onClick = { onSelectSpeed(spd) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SyncToolStripButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 2.dp)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = NexaBrightCyan,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
            color = NexaPureWhite,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private val TAP_WHITESPACE_REGEX = Regex("\\s+")

private fun buildFastTapWords(
    text: String,
    startMs: Long,
    endMs: Long
): List<WordTiming> {
    val tokens = text.split(TAP_WHITESPACE_REGEX).filter { it.isNotBlank() }
    if (tokens.isEmpty()) return emptyList()
    val weights = FloatArray(tokens.size)
    var totalWeight = 0f
    for (i in tokens.indices) {
        var vowels = 0
        val w = tokens[i]
        for (c in w) {
            when (c.lowercaseChar()) {
                'a', 'e', 'i', 'o', 'u', 'á', 'é', 'í', 'ó', 'ú', 'ü' -> vowels++
            }
        }
        val weight = vowels.coerceAtLeast(1).toFloat()
        weights[i] = weight
        totalWeight += weight
    }
    val safeTotal = totalWeight.coerceAtLeast(1f)
    val span = (endMs - startMs).coerceAtLeast(tokens.size * 45L)
    var acc = 0f
    return List(tokens.size) { idx ->
        val wStart = startMs + ((acc / safeTotal) * span).toLong()
        acc += weights[idx]
        val wEnd = if (idx == tokens.lastIndex) {
            endMs.coerceAtLeast(wStart + 45L)
        } else {
            (startMs + ((acc / safeTotal) * span).toLong()).coerceAtLeast(wStart + 45L)
        }
        WordTiming(text = tokens[idx], startMs = wStart, endMs = wEnd, confidence = 1f)
    }
}

@Composable
private fun TapSyncTransportAndSlider(
    positionMsProvider: () -> Long,
    durationMs: Long,
    isPlaying: Boolean,
    playbackSpeed: Float,
    onChangeSpeed: (Float) -> Unit,
    waveformPeaks: List<Float>,
    phrases: List<LyricPhrase>,
    tapLineIndex: Int,
    totalLines: Int,
    onRestart: () -> Unit,
    onReplay5s: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit
) {
    val currentPosMs = positionMsProvider()
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(0f) }

    val displayPosMs = if (isScrubbing && durationMs > 0L) {
        (scrubFraction * durationMs).toLong()
    } else {
        currentPosMs
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onRestart, modifier = Modifier.testTag("tap_sync_seek_zero_button")) {
                Icon(Icons.Default.RestartAlt, contentDescription = "Volver al principio", tint = NexaIceGray)
            }
            IconButton(onClick = onReplay5s, modifier = Modifier.testTag("tap_sync_replay_5s_button")) {
                Icon(Icons.Default.Replay5, contentDescription = "Retroceder 5 segundos", tint = NexaIceGray)
            }
            IconButton(onClick = onTogglePlayPause, modifier = Modifier.testTag("tap_sync_play_button")) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = "Reproducir audio",
                    tint = NexaBrightCyan
                )
            }
            Text(SyncValidator.formatMs(displayPosMs), style = MaterialTheme.typography.titleMedium, color = NexaPureWhite)
        }
        Text(
            text = "Frase ${minOf(tapLineIndex + 1, totalLines.coerceAtLeast(1))}/$totalLines",
            style = MaterialTheme.typography.labelMedium,
            color = NexaBrightCyan
        )
    }

    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
        listOf(0.75f to "0.75x", 1.0f to "1.0x", 1.25f to "1.25x").forEach { (spd, lbl) ->
            FilterChip(
                selected = kotlin.math.abs(playbackSpeed - spd) < 0.05f,
                onClick = { onChangeSpeed(spd) },
                label = { Text(lbl, style = MaterialTheme.typography.labelSmall) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = NexaElectricBlue.copy(alpha = 0.35f),
                    selectedLabelColor = NexaBrightCyan
                ),
                modifier = Modifier.weight(1f).testTag("tap_sync_speed_$lbl")
            )
        }
    }

    if (durationMs > 0L) {
        NexaWaveformBar(
            peaks = waveformPeaks,
            durationMs = durationMs,
            currentPosMs = displayPosMs,
            phrases = phrases,
            onSeekTo = onSeekTo,
            modifier = Modifier.testTag("tap_sync_waveform_bar")
        )
        val sliderFraction = if (isScrubbing) scrubFraction else (currentPosMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        Slider(
            value = sliderFraction,
            onValueChange = { frac -> isScrubbing = true; scrubFraction = frac },
            onValueChangeFinished = { isScrubbing = false; onSeekTo((scrubFraction * durationMs).toLong()) },
            colors = SliderDefaults.colors(
                thumbColor = NexaBrightCyan,
                activeTrackColor = NexaElectricBlue,
                inactiveTrackColor = NexaSurfaceBorder
            ),
            modifier = Modifier.fillMaxWidth().testTag("tap_sync_scrubber")
        )
    }
}
