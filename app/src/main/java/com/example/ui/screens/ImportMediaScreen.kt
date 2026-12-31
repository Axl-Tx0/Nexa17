package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.domain.model.VideoProject
import com.example.ui.components.FullscreenVideoPreviewDialog
import com.example.ui.components.NexaSegmentedToggle
import com.example.ui.components.NexaStudioCtaButton
import com.example.ui.components.NexaStudioOutlinedButton
import com.example.ui.components.NexaTopBar
import com.example.ui.components.NexaVideoStage
import com.example.ui.components.NexaWaveformBar
import com.example.ui.components.WorkflowStepStrip
import com.example.ui.components.formatClock
import com.example.ui.components.formatTimeCentis
import com.example.ui.components.rememberNexaDualPlayer
import com.example.ui.theme.NexaBrightCyan
import com.example.ui.theme.NexaDeepBlack
import com.example.ui.theme.NexaElectricBlue
import com.example.ui.theme.NexaHairlineBorder
import com.example.ui.theme.NexaIceGray
import com.example.ui.theme.NexaPureWhite
import com.example.ui.theme.NexaSuccessGreen
import com.example.ui.theme.NexaSurfaceBorder
import com.example.ui.theme.NexaSurfaceDark
import com.example.ui.theme.NexaSurfaceElevated
import com.example.ui.theme.NexaVoidBlack

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportMediaScreen(
    project: VideoProject,
    isProbing: Boolean,
    waveformPeaks: List<Float> = emptyList(),
    onBack: () -> Unit,
    onStepNavigate: (Int) -> Unit,
    onVideoPicked: (Uri) -> Unit,
    onAudioPicked: (Uri) -> Unit,
    onBackgroundImagePicked: (Uri) -> Unit,
    onClearVideo: () -> Unit,
    onClearAudio: () -> Unit,
    onClearBackgroundImage: () -> Unit,
    onToggleUseOriginalAudio: (Boolean) -> Unit,
    onUpdateTrimRange: (Long, Long) -> Unit,
    onResetTrimRange: () -> Unit,
    autoSaveEnabled: Boolean = true,
    onManualSave: () -> Unit = {},
    onContinueToLyrics: () -> Unit,
    onGoHome: () -> Unit = {}
) {
    // Zero-permission Android Photo Picker for gallery MP4 videos (Play Policy compliant)
    val galleryVideoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onVideoPicked(uri)
    }

    // Storage Access Framework (zero-permission) for local MP4 files
    val safVideoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onVideoPicked(uri)
    }

    // Storage Access Framework (zero-permission) for MP3, WAV, M4A audio files
    val audioFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onAudioPicked(uri)
    }

    // Zero-permission Android Photo Picker for cover / background image when using audio
    val galleryImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onBackgroundImagePicked(uri)
    }

    // Storage Access Framework (zero-permission) for local image files
    val safImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onBackgroundImagePicked(uri)
    }

    var currentPosMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember(project.videoUri, project.audioUri, project.useOriginalAudio) {
        mutableLongStateOf(project.rawDurationMs)
    }
    var isPlaying by remember { mutableStateOf(false) }
    var isTestingTrim by remember { mutableStateOf(false) }
    var showImportSheet by remember { mutableStateOf(false) }
    var showFullscreen by remember { mutableStateOf(false) }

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

    val safeDurationMs = durationMs.coerceAtLeast(project.rawDurationMs)
    val resolvedStartMs = project.trimStartMs.coerceIn(0L, (safeDurationMs - 500L).coerceAtLeast(0L))
    val resolvedEndMs = if (project.trimEndMs > resolvedStartMs && (safeDurationMs <= 0L || project.trimEndMs <= safeDurationMs)) {
        project.trimEndMs
    } else {
        safeDurationMs
    }

    var draftStartMs by remember(resolvedStartMs, resolvedEndMs, safeDurationMs) {
        mutableLongStateOf(resolvedStartMs)
    }
    var draftEndMs by remember(resolvedStartMs, resolvedEndMs, safeDurationMs) {
        mutableLongStateOf(resolvedEndMs.coerceAtLeast(resolvedStartMs))
    }

    LaunchedEffect(currentPosMs, isPlaying, isTestingTrim, draftEndMs) {
        if (isTestingTrim && isPlaying && draftEndMs > 0L && currentPosMs >= draftEndMs) {
            playerController.pause()
            isTestingTrim = false
        }
    }

    val hasAnyValidMedia = project.effectiveAudioUri != null
    val activeSpanMs = (draftEndMs - draftStartMs).coerceAtLeast(0L)

    val activeFileName = when {
        project.videoUri != null -> project.videoDisplayName ?: "Video MP4"
        project.audioUri != null -> project.audioDisplayName ?: "Archivo de audio"
        else -> "Sin archivo seleccionado"
    }
    val activeFileMeta = when {
        project.videoUri != null -> buildString {
            append("MP4")
            if (project.videoWidth > 0 && project.videoHeight > 0) {
                append("  ·  ${project.videoWidth} × ${project.videoHeight}")
            }
            if (safeDurationMs > 0L) {
                append("  ·  ${formatClock(safeDurationMs)}")
            }
        }
        project.audioUri != null -> buildString {
            append("Audio externo")
            if (safeDurationMs > 0L) {
                append("  ·  ${formatClock(safeDurationMs)}")
            }
            if (!project.backgroundImageUri.isNullOrBlank()) {
                append("  ·  Con portada")
            }
        }
        else -> "Importá un video MP4 o audio (MP3 / WAV / M4A)"
    }

    Scaffold(
        containerColor = NexaVoidBlack,
        topBar = {
            Column(modifier = Modifier.fillMaxWidth().background(NexaVoidBlack)) {
                NexaTopBar(
                    title = "Importar y recortar",
                    showBrandWordmark = true,
                    onBack = {
                        playerController.pause()
                        onBack()
                    },
                    actions = {
                        if (!autoSaveEnabled) {
                            IconButton(
                                onClick = onManualSave,
                                modifier = Modifier.testTag("import_manual_save_button")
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
                            modifier = Modifier.testTag("import_go_home_button")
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
                    currentStep = 1,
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
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .testTag("import_media_screen"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!hasAnyValidMedia && (project.rawLyrics.isNotBlank() || project.phrases.isNotEmpty())) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = NexaBrightCyan.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, NexaBrightCyan.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("import_cloud_relink_banner")
                ) {
                    Text(
                        text = "Proyecto restaurado: volvé a elegir el video MP4 o audio en este dispositivo para previsualizar y exportar.",
                        style = MaterialTheme.typography.bodySmall,
                        color = NexaPureWhite,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // Video preview stage matching Image 1
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(NexaDeepBlack)
                    .then(
                        if (!hasAnyValidMedia) {
                            Modifier.clickable { showImportSheet = true }
                        } else {
                            Modifier
                        }
                    )
            ) {
                if (hasAnyValidMedia) {
                    NexaVideoStage(
                        videoPlayer = playerController.videoPlayer,
                        hasVideo = project.videoUri != null,
                        aspectRatio = project.aspectRatio,
                        currentTimeMs = currentPosMs,
                        phrases = emptyList(),
                        style = project.subtitleStyle,
                        showLyrics = false,
                        backgroundImageUri = project.backgroundImageUri,
                        fitMode = project.videoFitMode,
                        sourceVideoUri = project.videoUri,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Subtle bottom scrim with Play/Pause, duration, and Fullscreen
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                            .align(Alignment.BottomCenter)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, Color(0xCC05070B))
                                )
                            )
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        IconButton(
                            onClick = {
                                isTestingTrim = false
                                playerController.togglePlayPause()
                            },
                            modifier = Modifier.testTag("import_preview_play_button")
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isPlaying) "Pausar" else "Reproducir",
                                tint = NexaPureWhite,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Text(
                            text = "${formatClock(currentPosMs)} / ${formatClock(safeDurationMs)}",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = NexaPureWhite,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        IconButton(
                            onClick = { showFullscreen = true },
                            modifier = Modifier.testTag("import_fullscreen_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Fullscreen,
                                contentDescription = "Pantalla completa",
                                tint = NexaPureWhite,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.VideoLibrary,
                            contentDescription = null,
                            tint = NexaBrightCyan,
                            modifier = Modifier.size(38.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Tocá para importar video o audio",
                            style = MaterialTheme.typography.titleMedium,
                            color = NexaPureWhite,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "MP4, MP3, WAV o M4A",
                            style = MaterialTheme.typography.bodySmall,
                            color = NexaIceGray
                        )
                    }
                }
            }

            if (isProbing) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(
                        color = NexaBrightCyan,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Analizando archivo multimedia...",
                        style = MaterialTheme.typography.bodySmall,
                        color = NexaIceGray
                    )
                }
            }

            // Compact file row (no enclosing card) matching Image 1
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = NexaSurfaceDark,
                    border = BorderStroke(1.dp, NexaHairlineBorder),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (project.videoUri != null) Icons.Default.VideoLibrary else Icons.Default.AudioFile,
                            contentDescription = null,
                            tint = NexaPureWhite,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = activeFileName,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = NexaPureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = activeFileMeta,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                        color = NexaIceGray,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                TextButton(
                    onClick = { showImportSheet = true },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("import_change_media_button")
                ) {
                    Text(
                        text = if (hasAnyValidMedia) "Cambiar" else "Importar",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = NexaBrightCyan
                    )
                }
            }

            // Fuente de audio toggle
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Fuente de audio",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = NexaPureWhite
                )
                NexaSegmentedToggle(
                    leftLabel = "Audio original",
                    rightLabel = "Audio externo",
                    leftSelected = project.useOriginalAudio && project.videoUri != null,
                    leftIcon = Icons.AutoMirrored.Filled.VolumeUp,
                    rightIcon = Icons.Default.MusicNote,
                    leftTestTag = "use_original_audio_chip",
                    rightTestTag = "use_external_audio_chip",
                    onSelectLeft = {
                        if (project.videoUri != null) {
                            onToggleUseOriginalAudio(true)
                        } else {
                            showImportSheet = true
                        }
                    },
                    onSelectRight = {
                        onToggleUseOriginalAudio(false)
                        if (project.audioUri == null) {
                            audioFilePicker.launch(
                                arrayOf(
                                    "audio/mpeg",
                                    "audio/wav",
                                    "audio/x-wav",
                                    "audio/mp4",
                                    "audio/m4a",
                                    "audio/*"
                                )
                            )
                        }
                    }
                )
            }

            // Trim section matching Image 1
            if (hasAnyValidMedia && safeDurationMs > 1000L) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCut,
                            contentDescription = null,
                            tint = NexaBrightCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Recortar",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = NexaPureWhite,
                            modifier = Modifier.weight(1f)
                        )
                        if (project.isTrimmed) {
                            TextButton(
                                onClick = {
                                    isTestingTrim = false
                                    onResetTrimRange()
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("trim_reset_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.RestartAlt,
                                    contentDescription = null,
                                    tint = NexaBrightCyan,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Restablecer",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = NexaBrightCyan
                                )
                            }
                        }
                    }

                    // Waveform with draggable cyan trim handles (||)
                    NexaWaveformBar(
                        peaks = waveformPeaks,
                        durationMs = safeDurationMs,
                        currentPosMs = currentPosMs,
                        trimStartMs = draftStartMs,
                        trimEndMs = draftEndMs,
                        showTrimHandles = true,
                        highlightFullTrimCyan = true,
                        barHeight = 68.dp,
                        onSeekTo = { seekMs ->
                            isTestingTrim = false
                            playerController.seekTo(seekMs)
                        },
                        onTrimRangeChange = { newStart, newEnd ->
                            isTestingTrim = false
                            draftStartMs = newStart
                            draftEndMs = newEnd
                        },
                        onTrimRangeChangeFinished = { finalStart, finalEnd ->
                            onUpdateTrimRange(finalStart, finalEnd)
                        },
                        modifier = Modifier.testTag("import_waveform_bar")
                    )

                    // 3-column timing readout with vertical hairline dividers
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        TrimTimeColumn(
                            label = "Inicio",
                            value = formatTimeCentis(draftStartMs),
                            modifier = Modifier.weight(1f)
                        )
                        VerticalDivider(
                            modifier = Modifier.height(34.dp),
                            color = NexaHairlineBorder
                        )
                        TrimTimeColumn(
                            label = "Fin",
                            value = formatTimeCentis(draftEndMs),
                            modifier = Modifier.weight(1f)
                        )
                        VerticalDivider(
                            modifier = Modifier.height(34.dp),
                            color = NexaHairlineBorder
                        )
                        TrimTimeColumn(
                            label = "Duración",
                            value = formatTimeCentis(activeSpanMs),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Inicio aquí | Fin aquí buttons
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        NexaStudioOutlinedButton(
                            text = "Inicio aquí",
                            leadingIcon = Icons.Default.ContentCut,
                            borderColor = NexaHairlineBorder,
                            iconTint = NexaBrightCyan,
                            onClick = {
                                isTestingTrim = false
                                val newStart = currentPosMs.coerceIn(0L, (draftEndMs - 500L).coerceAtLeast(0L))
                                draftStartMs = newStart
                                onUpdateTrimRange(newStart, draftEndMs)
                            },
                            testTagName = "trim_set_start_here_button",
                            modifier = Modifier.weight(1f)
                        )
                        NexaStudioOutlinedButton(
                            text = "Fin aquí",
                            leadingIcon = Icons.Default.ContentCut,
                            borderColor = NexaHairlineBorder,
                            iconTint = NexaBrightCyan,
                            onClick = {
                                isTestingTrim = false
                                val newEnd = currentPosMs.coerceIn(
                                    (draftStartMs + 500L).coerceAtMost(safeDurationMs),
                                    safeDurationMs
                                )
                                draftEndMs = newEnd
                                onUpdateTrimRange(draftStartMs, newEnd)
                            },
                            testTagName = "trim_set_end_here_button",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Full-width "Probar corte" button
                    NexaStudioOutlinedButton(
                        text = if (isTestingTrim && isPlaying) "Detener corte" else "Probar corte",
                        leadingIcon = if (isTestingTrim && isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        borderColor = NexaElectricBlue,
                        iconTint = NexaPureWhite,
                        onClick = {
                            if (isTestingTrim && isPlaying) {
                                playerController.pause()
                                isTestingTrim = false
                            } else {
                                playerController.seekTo(draftStartMs)
                                isTestingTrim = true
                                playerController.play()
                            }
                        },
                        testTagName = "trim_preview_button",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (project.phrases.isNotEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = NexaBrightCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${project.phrases.size} frases sincronizadas",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                        color = NexaPureWhite
                    )
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            // Primary bottom CTA matching Image 1
            NexaStudioCtaButton(
                text = "Continuar a letra",
                enabled = hasAnyValidMedia,
                onClick = {
                    playerController.pause()
                    onContinueToLyrics()
                },
                testTagName = "import_continue_lyrics_button"
            )

            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    // Bottom sheet with ALL import & clear options (video, audio, cover image)
    if (showImportSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showImportSheet = false },
            sheetState = sheetState,
            containerColor = NexaSurfaceDark,
            contentColor = NexaPureWhite
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 8.dp)
                    .padding(bottom = 16.dp)
            ) {
                Text(
                    text = "Archivos del proyecto",
                    style = MaterialTheme.typography.titleLarge,
                    color = NexaPureWhite
                )

                // Video MP4 section
                Text(
                    text = "Video MP4",
                    style = MaterialTheme.typography.labelLarge,
                    color = NexaBrightCyan
                )
                if (project.videoUri != null) {
                    LoadedMediaRow(
                        title = project.videoDisplayName ?: "Video MP4",
                        subtitle = if (project.videoWidth > 0 && project.videoHeight > 0) {
                            "${project.videoWidth} × ${project.videoHeight} · ${formatClock(project.videoDurationMs)}"
                        } else {
                            formatClock(project.videoDurationMs)
                        },
                        accent = NexaSuccessGreen,
                        clearContentDescription = "Quitar video",
                        clearTestTag = "clear_video_button",
                        onClear = {
                            playerController.pause()
                            onClearVideo()
                        }
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    NexaStudioOutlinedButton(
                        text = if (project.videoUri == null) "Galería MP4" else "Cambiar MP4",
                        leadingIcon = Icons.Default.VideoLibrary,
                        iconTint = NexaBrightCyan,
                        onClick = {
                            showImportSheet = false
                            galleryVideoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                            )
                        },
                        testTagName = "import_video_gallery_button",
                        modifier = Modifier.weight(1f)
                    )
                    NexaStudioOutlinedButton(
                        text = "Archivo MP4",
                        leadingIcon = Icons.Default.FolderOpen,
                        borderColor = NexaHairlineBorder,
                        onClick = {
                            showImportSheet = false
                            safVideoPicker.launch(arrayOf("video/mp4", "video/*"))
                        },
                        testTagName = "import_video_saf_button",
                        modifier = Modifier.weight(1f)
                    )
                }

                HorizontalDivider(color = NexaHairlineBorder)

                // External audio section
                Text(
                    text = "Audio externo (MP3, WAV, M4A)",
                    style = MaterialTheme.typography.labelLarge,
                    color = NexaBrightCyan
                )
                if (project.audioUri != null) {
                    LoadedMediaRow(
                        title = project.audioDisplayName ?: "Audio externo",
                        subtitle = formatClock(project.audioDurationMs),
                        accent = NexaBrightCyan,
                        clearContentDescription = "Quitar audio",
                        clearTestTag = "clear_audio_button",
                        onClear = {
                            playerController.pause()
                            onClearAudio()
                        }
                    )
                }
                NexaStudioOutlinedButton(
                    text = if (project.audioUri == null) "Elegir audio (MP3 / WAV / M4A)" else "Cambiar audio",
                    leadingIcon = Icons.Default.AudioFile,
                    iconTint = NexaBrightCyan,
                    onClick = {
                        showImportSheet = false
                        audioFilePicker.launch(
                            arrayOf(
                                "audio/mpeg",
                                "audio/wav",
                                "audio/x-wav",
                                "audio/mp4",
                                "audio/m4a",
                                "audio/*"
                            )
                        )
                    },
                    testTagName = "import_audio_file_button",
                    modifier = Modifier.fillMaxWidth()
                )

                // Optional background/cover image when using audio without video
                if (project.videoUri == null) {
                    HorizontalDivider(color = NexaHairlineBorder)
                    Text(
                        text = "Imagen de fondo / portada (opcional)",
                        style = MaterialTheme.typography.labelLarge,
                        color = NexaBrightCyan
                    )
                    if (!project.backgroundImageUri.isNullOrBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(NexaSurfaceElevated)
                                .padding(start = 8.dp, top = 6.dp, bottom = 6.dp, end = 4.dp)
                        ) {
                            AsyncImage(
                                model = Uri.parse(project.backgroundImageUri),
                                contentDescription = "Portada seleccionada",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = project.backgroundImageDisplayName ?: "Imagen de fondo",
                                style = MaterialTheme.typography.bodyMedium,
                                color = NexaPureWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = onClearBackgroundImage,
                                modifier = Modifier.testTag("clear_background_image_button")
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Quitar imagen", tint = NexaIceGray)
                            }
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        NexaStudioOutlinedButton(
                            text = if (project.backgroundImageUri == null) "Galería" else "Cambiar foto",
                            leadingIcon = Icons.Default.Image,
                            borderColor = NexaHairlineBorder,
                            onClick = {
                                showImportSheet = false
                                galleryImagePicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            testTagName = "import_bg_image_gallery_button",
                            modifier = Modifier.weight(1f)
                        )
                        NexaStudioOutlinedButton(
                            text = "Archivo",
                            leadingIcon = Icons.Default.FolderOpen,
                            borderColor = NexaHairlineBorder,
                            onClick = {
                                showImportSheet = false
                                safImagePicker.launch(arrayOf("image/*"))
                            },
                            testTagName = "import_bg_image_saf_button",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }

    if (showFullscreen && hasAnyValidMedia) {
        FullscreenVideoPreviewDialog(
            videoPlayer = playerController.videoPlayer,
            hasVideo = project.videoUri != null,
            aspectRatio = project.aspectRatio,
            currentTimeMs = currentPosMs,
            durationMs = safeDurationMs,
            isPlaying = isPlaying,
            phrases = emptyList(),
            style = project.subtitleStyle,
            showLyrics = false,
            backgroundImageUri = project.backgroundImageUri,
            fitMode = project.videoFitMode,
            sourceVideoUri = project.videoUri,
            onTogglePlayPause = {
                isTestingTrim = false
                playerController.togglePlayPause()
            },
            onDismiss = { showFullscreen = false }
        )
    }
}

@Composable
private fun TrimTimeColumn(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.padding(horizontal = 4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
            color = NexaIceGray,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            ),
            color = NexaPureWhite,
            maxLines = 1
        )
    }
}

@Composable
private fun LoadedMediaRow(
    title: String,
    subtitle: String,
    accent: Color,
    clearContentDescription: String,
    clearTestTag: String,
    onClear: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = NexaSurfaceElevated,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 4.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = NexaPureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    maxLines = 1
                )
            }
            IconButton(
                onClick = onClear,
                modifier = Modifier.testTag(clearTestTag)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = clearContentDescription,
                    tint = NexaIceGray
                )
            }
        }
    }
}
