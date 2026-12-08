package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Merge
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay5
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
import com.example.ui.components.ConnectivityBadge
import com.example.ui.components.NexaCard
import com.example.ui.components.NexaPrimaryButton
import com.example.ui.components.NexaSecondaryButton
import com.example.ui.components.NexaTopBar
import com.example.ui.components.NexaWaveformBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.WorkflowStepStrip
import com.example.ui.components.rememberNexaDualPlayer
import com.example.ui.theme.NexaBrightCyan
import com.example.ui.theme.NexaElectricBlue
import com.example.ui.theme.NexaErrorRed
import com.example.ui.theme.NexaIceGray
import com.example.ui.theme.NexaPureWhite
import com.example.ui.theme.NexaSuccessGreen
import com.example.ui.theme.NexaSurfaceBorder
import com.example.ui.theme.NexaSurfaceDark
import com.example.ui.theme.NexaSurfaceElevated
import com.example.ui.theme.NexaVoidBlack
import com.example.ui.theme.NexaWarningAmber
import com.example.ui.viewmodel.SyncUiState

@OptIn(ExperimentalLayoutApi::class)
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
    onProceedToPreview: () -> Unit
) {
    val hasOfflineVad = offlineModels.any {
        it.id == OfflineModelRepository.MODEL_ID_VAD_ACOUSTIC && it.status == OfflineModelStatus.INSTALLED
    }

    // Isolate rapidly changing playback position so Tap-to-Sync buttons & phrase cards NEVER recompose every frame
    val currentPosMsState = remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(project.effectiveDurationMs) }
    var isPlaying by remember { mutableStateOf(false) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }
    var singleRetapPhraseIdx by remember { mutableIntStateOf(-1) }
    var singleRetapStartMs by remember { mutableLongStateOf(-1L) }

    // SyncScreen renders audio only (no video surface). Skip muted HD video decoding when external audio is active.
    val hasExternalAudioTrack = !project.useOriginalAudio && !project.audioUri.isNullOrBlank()
    val playerController = rememberNexaDualPlayer(
        videoUri = if (hasExternalAudioTrack) null else project.videoUri,
        audioUri = project.audioUri,
        useOriginalAudio = project.useOriginalAudio,
        clipStartMs = if (project.isTrimmed) project.resolvedTrimStartMs else 0L,
        clipEndMs = if (project.isTrimmed) project.resolvedTrimEndMs else 0L,
        pollIntervalMs = 100L,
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

    // Real-time Manual Tap-to-Sync Studio Mode (for offline without model OR precision manual timing)
    var showTapSyncMode by remember { mutableStateOf(false) }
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
    var expandedPhraseIndex by remember { mutableIntStateOf(-1) }
    var editingPhraseIndex by remember { mutableIntStateOf(-1) }
    var editPrimaryDraft by remember { mutableStateOf("") }
    var editSpanishDraft by remember { mutableStateOf("") }

    // Only recompute active phrase highlight when NOT in live Tap-Sync mode, and only emit when index changes
    val activePlayingPhraseIndex by remember(project.phrases, showTapSyncMode) {
        derivedStateOf {
            if (showTapSyncMode || !isPlaying || project.phrases.isEmpty()) {
                -1
            } else {
                val pos = currentPosMsState.longValue
                project.phrases.indexOfFirst { pos in it.startMs..it.endMs }
            }
        }
    }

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

    if (editingPhraseIndex in project.phrases.indices) {
        val targetIdx = editingPhraseIndex
        AlertDialog(
            onDismissRequest = { editingPhraseIndex = -1 },
            containerColor = NexaSurfaceDark,
            title = { Text("Editar frase #${targetIdx + 1}", color = NexaPureWhite) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editPrimaryDraft,
                        onValueChange = { editPrimaryDraft = it },
                        label = { Text("Letra principal", color = NexaIceGray) },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NexaBrightCyan,
                            unfocusedBorderColor = NexaSurfaceBorder,
                            focusedTextColor = NexaPureWhite,
                            unfocusedTextColor = NexaPureWhite
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sync_edit_phrase_primary_input")
                    )
                    OutlinedTextField(
                        value = editSpanishDraft,
                        onValueChange = { editSpanishDraft = it },
                        label = { Text("Traducción español (opcional)", color = NexaIceGray) },
                        minLines = 1,
                        maxLines = 3,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NexaBrightCyan,
                            unfocusedBorderColor = NexaSurfaceBorder,
                            focusedTextColor = NexaPureWhite,
                            unfocusedTextColor = NexaPureWhite
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sync_edit_phrase_spanish_input")
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = editPrimaryDraft.trim().isNotBlank(),
                    onClick = {
                        onEditPhraseText(targetIdx, editPrimaryDraft, editSpanishDraft)
                        editingPhraseIndex = -1
                    },
                    modifier = Modifier.testTag("sync_edit_phrase_confirm_button")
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

    Scaffold(
        containerColor = NexaVoidBlack,
        topBar = {
            NexaTopBar(
                title = "Sincronización inteligente",
                subtitle = project.syncEngineUsed.label,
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
                    ConnectivityBadge(
                        isOnline = isOnline,
                        modifier = Modifier.padding(end = 12.dp)
                    )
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
                .testTag("sync_screen")
        ) {
            item {
                WorkflowStepStrip(currentStep = 3, onStepClick = {
                    playerController.pause()
                    onStepNavigate(it)
                })
            }

            if (project.hasLyricsSyncMismatch) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = NexaWarningAmber.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, NexaWarningAmber.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sync_desync_warning_banner")
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.WarningAmber, contentDescription = null, tint = NexaWarningAmber)
                                Text(
                                    text = "La letra editada no coincide con la sincronización",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = NexaPureWhite,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = if (project.canUpdateSyncedTextsKeepingTiming) {
                                    "Mismo número de versos (${project.phrases.size}): puedes actualizar las frases sin perder sus tiempos."
                                } else {
                                    "Toca SINCRONIZAR o Tap-Sync Manual para actualizar la alineación con las ${project.primaryLyricLines.size} líneas nuevas."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = NexaPureWhite.copy(alpha = 0.9f)
                            )
                            if (project.canUpdateSyncedTextsKeepingTiming) {
                                NexaSecondaryButton(
                                    text = "Actualizar texto conservando tiempos",
                                    icon = Icons.Default.AutoAwesome,
                                    onClick = onApplyEditedLyricsKeepingTiming,
                                    testTagName = "sync_keep_timing_update_button",
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }

            if (project.hasLyricsSyncMismatch) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = NexaWarningAmber.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, NexaWarningAmber.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sync_desync_warning_banner")
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.WarningAmber, contentDescription = null, tint = NexaWarningAmber)
                                Text(
                                    text = "La letra editada no coincide con la sincronización",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = NexaPureWhite,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = if (project.canUpdateSyncedTextsKeepingTiming) {
                                    "Mismo número de versos (${project.phrases.size}): puedes actualizar las frases sin perder sus tiempos."
                                } else {
                                    "Toca SINCRONIZAR o Tap-Sync Manual para actualizar la alineación con las ${project.primaryLyricLines.size} líneas nuevas."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = NexaPureWhite.copy(alpha = 0.9f)
                            )
                            if (project.canUpdateSyncedTextsKeepingTiming) {
                                NexaSecondaryButton(
                                    text = "Actualizar texto conservando tiempos",
                                    icon = Icons.Default.AutoAwesome,
                                    onClick = onApplyEditedLyricsKeepingTiming,
                                    testTagName = "sync_keep_timing_update_button",
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }

            // Granularity + Engine Trigger Card
            item {
                NexaCard(highlighted = true) {
                    SectionHeader(
                        title = "Motor de alineación vocal",
                        subtitle = if (isOnline) {
                            "Modo ONLINE activo: IA de alineación vocal palabra por palabra"
                        } else if (hasOfflineVad) {
                            "Modo OFFLINE activo: NEXA Vocal VAD v1 instalado"
                        } else {
                            "Sin Internet: usa Motor Local VAD (auto-instalable) o Tap-to-Sync manual"
                        }
                    )
                    if (project.isTrimmed) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = NexaElectricBlue.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, NexaBrightCyan.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Recorte activo: ${SyncValidator.formatMs(project.resolvedTrimStartMs)} → ${SyncValidator.formatMs(project.resolvedTrimEndMs)} (se sincronizará solo este fragmento)",
                                style = MaterialTheme.typography.labelMedium,
                                color = NexaBrightCyan,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                    if (project.rawLyrics.isNotBlank() && project.spanishLyrics.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = NexaSuccessGreen.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, NexaSuccessGreen.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Sincronización bilingüe activa: la letra principal y la letra en español se sincronizarán palabra por palabra con la música.",
                                style = MaterialTheme.typography.labelMedium,
                                color = NexaPureWhite,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        SyncGranularity.entries.forEach { granularity ->
                            FilterChip(
                                selected = project.syncGranularity == granularity,
                                onClick = { onChangeGranularity(granularity) },
                                label = { Text(granularity.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NexaElectricBlue,
                                    selectedLabelColor = NexaPureWhite
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("sync_granularity_${granularity.name}")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    if (syncState is SyncUiState.Running) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = NexaSurfaceElevated,
                            border = BorderStroke(1.dp, NexaBrightCyan.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(18.dp)
                            ) {
                                CircularProgressIndicator(color = NexaBrightCyan)
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = syncState.statusMessage,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = NexaPureWhite
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                TextButton(
                                    onClick = onCancelSync,
                                    modifier = Modifier.testTag("cancel_sync_button")
                                ) {
                                    Text("Cancelar análisis", color = NexaWarningAmber)
                                }
                            }
                        }
                    } else {
                        NexaPrimaryButton(
                            text = if (project.isSynced) "REINTENTAR SINCRONIZACIÓN" else "SINCRONIZAR",
                            icon = if (project.isSynced) Icons.Default.Refresh else Icons.Default.AutoAwesome,
                            onClick = {
                                playerController.pause()
                                onRunAutoSync(null)
                            },
                            testTagName = "sync_start_button",
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            NexaSecondaryButton(
                                text = if (hasOfflineVad) "Usar VAD Offline" else "Sincronizar VAD Local",
                                icon = Icons.Default.GraphicEq,
                                onClick = {
                                    playerController.pause()
                                    onRunAutoSync(SyncEngineType.OFFLINE_ACOUSTIC_VAD)
                                },
                                testTagName = "sync_offline_vad_button",
                                modifier = Modifier.weight(1f)
                            )

                            NexaSecondaryButton(
                                text = if (showTapSyncMode) "Cerrar Tap-Sync" else "Tap-Sync Manual",
                                icon = Icons.Default.TouchApp,
                                onClick = {
                                    showTapSyncMode = !showTapSyncMode
                                    if (showTapSyncMode) {
                                        resetTapSyncFromZero(autoPlay = false)
                                    } else {
                                        playerController.pause()
                                    }
                                },
                                testTagName = "sync_toggle_manual_tap_button",
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (project.phrases.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = {
                                    resetTapSyncFromZero(autoPlay = false)
                                    expandedPhraseIndex = -1
                                    onClearSync()
                                },
                                border = BorderStroke(1.dp, NexaErrorRed.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("sync_delete_all_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = null,
                                    tint = NexaErrorRed,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Eliminar sincronización y empezar desde cero",
                                    color = NexaErrorRed,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }

                    // Status / Error Banner
                    when (syncState) {
                        is SyncUiState.Error -> {
                            Spacer(modifier = Modifier.height(12.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = NexaErrorRed.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, NexaErrorRed.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(12.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = NexaErrorRed)
                                        Text(
                                            text = syncState.message,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = NexaPureWhite
                                        )
                                    }
                                    NexaSecondaryButton(
                                        text = "Usar Motor Local VAD ahora (sin Internet)",
                                        icon = Icons.Default.GraphicEq,
                                        onClick = {
                                            playerController.pause()
                                            onRunAutoSync(SyncEngineType.OFFLINE_ACOUSTIC_VAD)
                                        },
                                        testTagName = "sync_error_fallback_vad_button",
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                        is SyncUiState.Success -> {
                            Spacer(modifier = Modifier.height(12.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = NexaSuccessGreen.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, NexaSuccessGreen.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(12.dp)
                                ) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = NexaSuccessGreen)
                                    Text(
                                        text = "Sincronizado con ${syncState.engineUsed.label}: ${syncState.phraseCount} frases y ${syncState.wordCount} palabras.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = NexaPureWhite
                                    )
                                }
                            }
                        }
                        else -> Unit
                    }
                }
            }

            // Real-Time Manual Tap-to-Sync Panel (100% functional without Internet or AI!)
            if (showTapSyncMode) {
                item {
                    NexaCard(highlighted = true) {
                        SectionHeader(
                            title = "Sincronización manual en vivo (Tap-to-Sync)",
                            subtitle = "Reproduce desde 00:00 y marca inicio y fin; puedes deshacer o reiniciar cuando quieras"
                        )
                        Spacer(modifier = Modifier.height(10.dp))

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
                            Spacer(modifier = Modifier.height(6.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = NexaSurfaceElevated,
                                border = BorderStroke(1.dp, NexaSurfaceBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "Empezar desde verso #${tapLineIndex + 1}",
                                        style = MaterialTheme.typography.labelMedium,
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
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                            modifier = Modifier.testTag("tap_sync_prev_start_verse")
                                        ) {
                                            Text("-", color = NexaPureWhite)
                                        }
                                        OutlinedButton(
                                            enabled = tapLineIndex < rawLines.lastIndex,
                                            onClick = {
                                                val next = (tapLineIndex + 1).coerceAtMost(rawLines.lastIndex)
                                                tapLineIndex = next
                                                tapStartBaseIndex = next
                                                val seekMs = project.phrases.getOrNull(next)?.startMs ?: 0L
                                                if (seekMs > 0L) playerController.seekTo(seekMs)
                                            },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                            modifier = Modifier.testTag("tap_sync_next_start_verse")
                                        ) {
                                            Text("+", color = NexaPureWhite)
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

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
                                            "CANTANDO AHORA (inicio ${SyncValidator.formatMs(activeLineStartMs)}):"
                                        } else {
                                            "SIGUIENTE VERSO (toca al empezar):"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (activeLineStartMs >= 0L) NexaSuccessGreen else NexaBrightCyan
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = currentLineText,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = NexaPureWhite
                                    )
                                    if (!currentEsLine.isNullOrBlank()) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "ES: $currentEsLine",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = NexaBrightCyan.copy(alpha = 0.9f)
                                        )
                                    }
                                    if (!nextLineText.isNullOrBlank()) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = "Próximo: $nextLineText",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = NexaIceGray.copy(alpha = 0.78f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))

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
                                        captureActiveTapLine(
                                            endAtMs = nowMs,
                                            startNextImmediately = hasNextLine
                                        )
                                    }
                                },
                                testTagName = "tap_sync_mark_button",
                                modifier = Modifier.fillMaxWidth()
                            )

                            if (activeLineStartMs >= 0L && hasNextLine) {
                                Spacer(modifier = Modifier.height(8.dp))
                                NexaSecondaryButton(
                                    text = "Solo marcar fin (pausa musical)",
                                    icon = Icons.Default.Pause,
                                    onClick = {
                                        val nowMs = playerController.currentPositionMs()
                                        captureActiveTapLine(
                                            endAtMs = nowMs,
                                            startNextImmediately = false
                                        )
                                    },
                                    testTagName = "tap_sync_end_pause_button",
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        } else {
                            Text(
                                text = "¡Todas las frases han sido marcadas! Guarda para aplicar estos tiempos o reinicia si quieres repetir.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = NexaSuccessGreen
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedButton(
                                enabled = activeLineStartMs >= 0L || capturedTapPhrases.isNotEmpty(),
                                onClick = {
                                    if (activeLineStartMs >= 0L) {
                                        val rewindTarget = (activeLineStartMs - 2_000L).coerceAtLeast(0L)
                                        activeLineStartMs = -1L
                                        playerController.seekTo(rewindTarget)
                                    } else if (capturedTapPhrases.isNotEmpty()) {
                                        val removed = capturedTapPhrases.removeAt(capturedTapPhrases.lastIndex)
                                        tapLineIndex = (tapLineIndex - 1).coerceAtLeast(0)
                                        val rewindTarget = (removed.startMs - 2_000L).coerceAtLeast(0L)
                                        playerController.seekTo(rewindTarget)
                                    }
                                },
                                border = BorderStroke(1.dp, NexaSurfaceBorder),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("tap_sync_undo_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null, tint = NexaBrightCyan, modifier = Modifier.size(16.dp))
                                Text(" Deshacer última", style = MaterialTheme.typography.labelMedium, color = NexaPureWhite)
                            }
                            OutlinedButton(
                                onClick = {
                                    resetTapSyncFromZero(autoPlay = false)
                                    if (project.phrases.isNotEmpty()) {
                                        onClearSync()
                                    }
                                },
                                border = BorderStroke(1.dp, NexaErrorRed.copy(alpha = 0.6f)),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("tap_sync_restart_zero_button")
                            ) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = NexaErrorRed, modifier = Modifier.size(16.dp))
                                Text(" Empezar de cero", style = MaterialTheme.typography.labelMedium, color = NexaErrorRed)
                            }
                        }

                        if (capturedTapPhrases.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            NexaSecondaryButton(
                                text = "Guardar ${capturedTapPhrases.size} frases manuales",
                                icon = Icons.Default.CheckCircle,
                                onClick = {
                                    playerController.pause()
                                    val firstNewStart = capturedTapPhrases.first().startMs
                                    val preservedPrefix = if (tapStartBaseIndex > 0 && project.phrases.size >= tapStartBaseIndex) {
                                        project.phrases.take(tapStartBaseIndex).filter { it.startMs < firstNewStart }
                                    } else {
                                        emptyList()
                                    }
                                    onSaveTapSyncedPhrases(preservedPrefix + capturedTapPhrases.toList())
                                    showTapSyncMode = false
                                },
                                testTagName = "tap_sync_save_button",
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // Diagnostics Card (Detección de posibles errores)
            if (project.syncDiagnostics.isNotEmpty()) {
                item {
                    NexaCard {
                        SectionHeader(
                            title = "Diagnóstico de sincronización",
                            subtitle = "Detección automática de posibles errores o baja confianza"
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                    Row(
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.padding(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (diag.severity == DiagnosticSeverity.INFO) Icons.Default.CheckCircle
                                            else Icons.Default.WarningAmber,
                                            contentDescription = null,
                                            tint = color,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Column {
                                            Text(
                                                text = diag.title,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = color
                                            )
                                            Text(
                                                text = diag.detail,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = NexaPureWhite
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Global Offset Shift (+/- ms) + Undo/Redo Card
            if (project.phrases.isNotEmpty() || canUndoSync || canRedoSync) {
                item {
                    NexaCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Ajuste global y deshacer",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = NexaPureWhite,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Mueve todas las frases y palabras a la vez si el audio va adelantado o atrasado",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NexaIceGray
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedButton(
                                enabled = canUndoSync,
                                onClick = onUndoSync,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("sync_undo_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Undo,
                                    contentDescription = "Deshacer último cambio",
                                    tint = if (canUndoSync) NexaBrightCyan else NexaIceGray.copy(alpha = 0.45f),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Deshacer",
                                    color = if (canUndoSync) NexaPureWhite else NexaIceGray.copy(alpha = 0.45f),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                            OutlinedButton(
                                enabled = canRedoSync,
                                onClick = onRedoSync,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("sync_redo_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Redo,
                                    contentDescription = "Rehacer cambio",
                                    tint = if (canRedoSync) NexaBrightCyan else NexaIceGray.copy(alpha = 0.45f),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Rehacer",
                                    color = if (canRedoSync) NexaPureWhite else NexaIceGray.copy(alpha = 0.45f),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }

                        if (project.phrases.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                val offsets = listOf(
                                    -500L to "-500 ms",
                                    -200L to "-200 ms",
                                    -50L to "-50 ms",
                                    50L to "+50 ms",
                                    200L to "+200 ms",
                                    500L to "+500 ms"
                                )
                                offsets.forEach { (deltaMs, label) ->
                                    AssistChip(
                                        onClick = { onShiftAllPhrases(deltaMs) },
                                        label = {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (deltaMs < 0L) NexaWarningAmber else NexaBrightCyan
                                            )
                                        },
                                        colors = AssistChipDefaults.assistChipColors(
                                            containerColor = NexaSurfaceElevated
                                        ),
                                        border = BorderStroke(
                                            1.dp,
                                            if (deltaMs < 0L) NexaWarningAmber.copy(alpha = 0.35f) else NexaElectricBlue.copy(alpha = 0.5f)
                                        ),
                                        modifier = Modifier.testTag("sync_global_offset_${deltaMs}")
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Compact Waveform & Playback Speed Strip when reviewing aligned phrases
            if (!showTapSyncMode && durationMs > 0L) {
                item {
                    NexaCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Monitor y velocidad (${String.format("%.2fx", playbackSpeed)})",
                                style = MaterialTheme.typography.titleSmall,
                                color = NexaPureWhite,
                                fontWeight = FontWeight.Bold
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(0.75f to "0.75x", 1.0f to "1x", 1.25f to "1.25x").forEach { (spd, lbl) ->
                                    FilterChip(
                                        selected = kotlin.math.abs(playbackSpeed - spd) < 0.05f,
                                        onClick = { playbackSpeed = spd },
                                        label = { Text(lbl, style = MaterialTheme.typography.labelSmall) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = NexaElectricBlue.copy(alpha = 0.35f),
                                            selectedLabelColor = NexaBrightCyan
                                        ),
                                        modifier = Modifier.testTag("sync_speed_${lbl}")
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        NexaWaveformBar(
                            peaks = waveformPeaks,
                            durationMs = durationMs,
                            currentPosMs = currentPosMsState.longValue,
                            phrases = project.phrases,
                            onSeekTo = { targetMs -> playerController.seekTo(targetMs) },
                            modifier = Modifier.testTag("sync_waveform_bar")
                        )
                    }
                }
            }

            // Aligned Phrases & Manual Fine-Tuning List
            if (project.phrases.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Ajuste manual de tiempos (${project.phrases.size} frases)",
                        subtitle = "Toca una frase para escucharla, re-marcarla en 1 toque o ajustar ±100 ms"
                    )
                }

                itemsIndexed(project.phrases, key = { _, p -> p.id }) { index, phrase ->
                    val isExpanded = expandedPhraseIndex == index
                    val isPlayingHere = activePlayingPhraseIndex == index
                    NexaCard(
                        highlighted = isPlayingHere || phrase.warning != null,
                        onClick = {
                            val nextExpanded = if (isExpanded) -1 else index
                            if (singleRetapPhraseIdx != -1 && singleRetapPhraseIdx != nextExpanded) {
                                singleRetapPhraseIdx = -1
                                singleRetapStartMs = -1L
                            }
                            expandedPhraseIndex = nextExpanded
                        },
                        modifier = Modifier.testTag("sync_phrase_card_$index")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "#${index + 1} · ${SyncValidator.formatMs(phrase.startMs)} → ${SyncValidator.formatMs(phrase.endMs)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (phrase.warning != null) NexaWarningAmber else NexaBrightCyan
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = phrase.text,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = NexaPureWhite
                                )
                                if (!phrase.translationText.isNullOrBlank()) {
                                    Text(
                                        text = "ES: ${phrase.translationText}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = NexaBrightCyan.copy(alpha = 0.9f)
                                    )
                                }
                                if (phrase.warning != null) {
                                    Text(
                                        text = phrase.warning,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = NexaWarningAmber
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    playerController.seekTo(phrase.startMs)
                                    playerController.play()
                                },
                                modifier = Modifier.testTag("play_phrase_$index")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = "Escuchar frase",
                                    tint = NexaBrightCyan
                                )
                            }
                        }

                        if (isExpanded) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        onUpdatePhraseTiming(index, (phrase.startMs - 100L).coerceAtLeast(0L), phrase.endMs)
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("In -0.1s", style = MaterialTheme.typography.labelSmall)
                                }
                                OutlinedButton(
                                    onClick = {
                                        onUpdatePhraseTiming(index, phrase.startMs + 100L, phrase.endMs)
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("In +0.1s", style = MaterialTheme.typography.labelSmall)
                                }
                                OutlinedButton(
                                    onClick = {
                                        onUpdatePhraseTiming(index, phrase.startMs, (phrase.endMs - 100L).coerceAtLeast(phrase.startMs + 120L))
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Fin -0.1s", style = MaterialTheme.typography.labelSmall)
                                }
                                OutlinedButton(
                                    onClick = {
                                        onUpdatePhraseTiming(index, phrase.startMs, phrase.endMs + 100L)
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Fin +0.1s", style = MaterialTheme.typography.labelSmall)
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        editPrimaryDraft = phrase.text
                                        editSpanishDraft = phrase.translationText.orEmpty()
                                        editingPhraseIndex = index
                                    },
                                    border = BorderStroke(1.dp, NexaElectricBlue.copy(alpha = 0.55f)),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("sync_edit_phrase_button_$index")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = null,
                                        tint = NexaBrightCyan,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Editar texto", style = MaterialTheme.typography.labelMedium, color = NexaPureWhite)
                                }
                                OutlinedButton(
                                    onClick = {
                                        expandedPhraseIndex = -1
                                        onDeletePhrase(index)
                                    },
                                    border = BorderStroke(1.dp, NexaErrorRed.copy(alpha = 0.55f)),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("sync_delete_phrase_button_$index")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = null,
                                        tint = NexaErrorRed,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Eliminar", style = MaterialTheme.typography.labelMedium, color = NexaErrorRed)
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            val isRetapArmedForStart = singleRetapPhraseIdx == index && singleRetapStartMs == -2L
                            val isRetapMarkingEnd = singleRetapPhraseIdx == index && singleRetapStartMs >= 0L
                            NexaSecondaryButton(
                                text = when {
                                    isRetapArmedForStart -> "TOCA CUANDO INICIE ESTE VERSO..."
                                    isRetapMarkingEnd -> "MARCAR FIN DE ESTE VERSO (In: ${SyncValidator.formatMs(singleRetapStartMs)})"
                                    else -> "Re-marcar solo este verso"
                                },
                                icon = Icons.Default.TouchApp,
                                onClick = {
                                    when {
                                        isRetapArmedForStart -> {
                                            // User hears the 1.2s pre-roll and taps right at the real vocal entry
                                            singleRetapStartMs = playerController.currentPositionMs()
                                        }
                                        isRetapMarkingEnd -> {
                                            val endNow = playerController.currentPositionMs()
                                            val finalEnd = endNow.coerceAtLeast(singleRetapStartMs + 200L)
                                            onUpdatePhraseTiming(index, singleRetapStartMs, finalEnd)
                                            singleRetapPhraseIdx = -1
                                            singleRetapStartMs = -1L
                                        }
                                        else -> {
                                            // Seek slightly before the phrase and play pre-roll; wait for explicit vocal-start tap
                                            val preRollStart = (phrase.startMs - 1_200L).coerceAtLeast(0L)
                                            playerController.seekTo(preRollStart)
                                            if (!playerController.isPlaying()) {
                                                playerController.play()
                                            }
                                            singleRetapPhraseIdx = index
                                            singleRetapStartMs = -2L
                                        }
                                    }
                                },
                                testTagName = "sync_retap_phrase_$index",
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (isRetapArmedForStart || isRetapMarkingEnd) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = if (isRetapArmedForStart) {
                                        "Reproduciendo 1.2s antes del verso: toca el botón justo cuando empiece a cantar."
                                    } else {
                                        "Inicio marcado en ${SyncValidator.formatMs(singleRetapStartMs)}. Vuelve a tocar cuando termine."
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NexaBrightCyan
                                )
                            }


                            Spacer(modifier = Modifier.height(8.dp))
                            val canSplitHere = phrase.text.trim().split(TAP_WHITESPACE_REGEX).count { it.isNotBlank() } >= 2
                            val canMergeNext = index < project.phrases.lastIndex
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedButton(
                                    enabled = canSplitHere,
                                    onClick = { onSplitPhrase(index) },
                                    border = BorderStroke(1.dp, NexaSurfaceBorder),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("sync_split_phrase_button_$index")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ContentCut,
                                        contentDescription = null,
                                        tint = if (canSplitHere) NexaBrightCyan else NexaIceGray.copy(alpha = 0.45f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Dividir frase",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (canSplitHere) NexaPureWhite else NexaIceGray.copy(alpha = 0.45f)
                                    )
                                }
                                OutlinedButton(
                                    enabled = canMergeNext,
                                    onClick = { onMergePhraseWithNext(index) },
                                    border = BorderStroke(1.dp, NexaSurfaceBorder),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("sync_merge_phrase_button_$index")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Merge,
                                        contentDescription = null,
                                        tint = if (canMergeNext) NexaBrightCyan else NexaIceGray.copy(alpha = 0.45f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Unir sig.",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (canMergeNext) NexaPureWhite else NexaIceGray.copy(alpha = 0.45f)
                                    )
                                }
                            }

                            if (phrase.words.isNotEmpty()) {
                                var selectedWordIdx by remember(phrase.id) { mutableIntStateOf(0) }
                                val safeWordIdx = selectedWordIdx.coerceIn(0, phrase.words.lastIndex)
                                val selectedWord = phrase.words[safeWordIdx]

                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Palabras (selecciona una para ajustar ±50 ms):",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NexaIceGray
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    phrase.words.forEachIndexed { wIdx, word ->
                                        val isSelectedWord = wIdx == safeWordIdx
                                        FilterChip(
                                            selected = isSelectedWord,
                                            onClick = { selectedWordIdx = wIdx },
                                            label = {
                                                Text(
                                                    text = "${word.text} (${SyncValidator.formatMs(word.startMs)})",
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                containerColor = NexaSurfaceElevated,
                                                labelColor = NexaPureWhite,
                                                selectedContainerColor = NexaElectricBlue.copy(alpha = 0.35f),
                                                selectedLabelColor = NexaBrightCyan
                                            )
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    listOf(-100L to "-100ms", -50L to "-50ms", 50L to "+50ms", 100L to "+100ms").forEach { (delta, label) ->
                                        OutlinedButton(
                                            onClick = {
                                                val ns = (selectedWord.startMs + delta).coerceAtLeast(0L)
                                                val ne = (selectedWord.endMs + delta).coerceAtLeast(ns + 50L)
                                                onUpdateWordTiming(index, safeWordIdx, ns, ne)
                                            },
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("sync_word_nudge_${index}_$delta")
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (delta < 0L) NexaWarningAmber else NexaBrightCyan
                                            )
                                        }
                                    }
                                }
                            }

                            if (phrase.translationWords.isNotEmpty()) {
                                var selectedEsIdx by remember(phrase.id) { mutableIntStateOf(0) }
                                val safeEsIdx = selectedEsIdx.coerceIn(0, phrase.translationWords.lastIndex)
                                val selectedEsWord = phrase.translationWords[safeEsIdx]

                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Palabras en español sincronizadas (ajusta ±50 ms):",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NexaBrightCyan
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    phrase.translationWords.forEachIndexed { wIdx, word ->
                                        val isSelectedEs = wIdx == safeEsIdx
                                        FilterChip(
                                            selected = isSelectedEs,
                                            onClick = { selectedEsIdx = wIdx },
                                            label = {
                                                Text(
                                                    text = "${word.text} (${SyncValidator.formatMs(word.startMs)})",
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                containerColor = NexaElectricBlue.copy(alpha = 0.16f),
                                                labelColor = NexaBrightCyan,
                                                selectedContainerColor = NexaElectricBlue.copy(alpha = 0.45f),
                                                selectedLabelColor = NexaPureWhite
                                            )
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    listOf(-100L to "-100ms", -50L to "-50ms", 50L to "+50ms", 100L to "+100ms").forEach { (delta, label) ->
                                        OutlinedButton(
                                            onClick = {
                                                val ns = (selectedEsWord.startMs + delta).coerceAtLeast(phrase.startMs)
                                                val ne = (selectedEsWord.endMs + delta).coerceAtLeast(ns + 50L)
                                                onUpdateTranslationWordTiming(index, safeEsIdx, ns, ne)
                                            },
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("sync_es_word_nudge_${index}_$delta")
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (delta < 0L) NexaWarningAmber else NexaBrightCyan
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                NexaPrimaryButton(
                    text = "REVISAR EN VISTA PREVIA",
                    icon = Icons.AutoMirrored.Filled.ArrowForward,
                    enabled = project.phrases.isNotEmpty(),
                    onClick = {
                        playerController.pause()
                        onProceedToPreview()
                    },
                    testTagName = "sync_go_to_preview_button",
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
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

/**
 * Isolated playback bar + scrubber for Tap-to-Sync.
 * Reading positionMsProvider() ONLY inside this leaf composable prevents the rest of SyncScreen
 * (and especially the primary Tap button) from recomposing while the song plays.
 */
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
            IconButton(
                onClick = onRestart,
                modifier = Modifier.testTag("tap_sync_seek_zero_button")
            ) {
                Icon(
                    imageVector = Icons.Default.RestartAlt,
                    contentDescription = "Volver música al principio",
                    tint = NexaIceGray
                )
            }
            IconButton(
                onClick = onReplay5s,
                modifier = Modifier.testTag("tap_sync_replay_5s_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Replay5,
                    contentDescription = "Retroceder 5 segundos",
                    tint = NexaIceGray
                )
            }
            IconButton(
                onClick = onTogglePlayPause,
                modifier = Modifier.testTag("tap_sync_play_button")
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = "Reproducir audio",
                    tint = NexaBrightCyan
                )
            }
            Text(
                text = SyncValidator.formatMs(displayPosMs),
                style = MaterialTheme.typography.titleMedium,
                color = NexaPureWhite
            )
        }
        Text(
            text = "Frase ${minOf(tapLineIndex + 1, totalLines.coerceAtLeast(1))}/$totalLines",
            style = MaterialTheme.typography.labelMedium,
            color = NexaBrightCyan
        )
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        listOf(0.75f to "0.75x", 1.0f to "1.0x", 1.25f to "1.25x").forEach { (spd, lbl) ->
            FilterChip(
                selected = kotlin.math.abs(playbackSpeed - spd) < 0.05f,
                onClick = { onChangeSpeed(spd) },
                label = { Text(lbl, style = MaterialTheme.typography.labelSmall) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = NexaElectricBlue.copy(alpha = 0.35f),
                    selectedLabelColor = NexaBrightCyan
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("tap_sync_speed_$lbl")
            )
        }
    }

    if (durationMs > 0L) {
        Spacer(modifier = Modifier.height(6.dp))
        NexaWaveformBar(
            peaks = waveformPeaks,
            durationMs = durationMs,
            currentPosMs = displayPosMs,
            phrases = phrases,
            onSeekTo = onSeekTo,
            modifier = Modifier.testTag("tap_sync_waveform_bar")
        )
        val sliderFraction = if (isScrubbing) {
            scrubFraction
        } else {
            (currentPosMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        }
        Slider(
            value = sliderFraction,
            onValueChange = { frac ->
                isScrubbing = true
                scrubFraction = frac
            },
            onValueChangeFinished = {
                isScrubbing = false
                onSeekTo((scrubFraction * durationMs).toLong())
            },
            colors = SliderDefaults.colors(
                thumbColor = NexaBrightCyan,
                activeTrackColor = NexaElectricBlue,
                inactiveTrackColor = NexaSurfaceBorder
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("tap_sync_scrubber")
        )
    }
}
