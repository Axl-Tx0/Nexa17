package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.CropFree
import androidx.compose.material.icons.filled.Forward5
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay5
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.AspectRatioFormat
import com.example.domain.model.SubtitlePreset
import com.example.domain.model.SubtitleStyle
import com.example.domain.model.VideoFitMode
import com.example.domain.model.VideoProject
import com.example.ui.components.FullscreenVideoPreviewDialog
import com.example.ui.components.NexaSegmentedToggle
import com.example.ui.components.NexaStudioCtaButton
import com.example.ui.components.NexaTopBar
import com.example.ui.components.NexaVideoStage
import com.example.ui.components.NexaWaveformBar
import com.example.ui.components.WorkflowStepStrip
import com.example.ui.components.formatClock
import com.example.ui.components.rememberNexaDualPlayer
import com.example.ui.theme.NexaBrightCyan
import com.example.ui.theme.NexaElectricBlue
import com.example.ui.theme.NexaHairlineBorder
import com.example.ui.theme.NexaIceGray
import com.example.ui.theme.NexaPureWhite
import com.example.ui.theme.NexaSurfaceDark
import com.example.ui.theme.NexaVoidBlack

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PreviewScreen(
    project: VideoProject,
    showWatermark: Boolean = false,
    waveformPeaks: List<Float> = emptyList(),
    onBack: () -> Unit,
    onStepNavigate: (Int) -> Unit,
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
    onProceedToExport: () -> Unit,
    onGoHome: () -> Unit = {}
) {
    var currentPosMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(project.effectiveDurationMs) }
    var isPlaying by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showSafeZones by remember { mutableStateOf(false) }
    var showFullscreen by remember { mutableStateOf(false) }

    val playerController = rememberNexaDualPlayer(
        videoUri = project.videoUri,
        audioUri = project.audioUri,
        useOriginalAudio = project.useOriginalAudio,
        clipStartMs = if (project.isTrimmed) project.resolvedTrimStartMs else 0L,
        clipEndMs = if (project.isTrimmed) project.resolvedTrimEndMs else 0L,
        audioVolume = project.audioVolumePercent,
        audioFadeInMs = project.audioFadeInMs,
        audioFadeOutMs = project.audioFadeOutMs,
        onPositionUpdate = { pos, dur, playing ->
            currentPosMs = pos
            if (dur > 0L) durationMs = dur
            isPlaying = playing
        }
    )

    val safeDurationMs = durationMs.coerceAtLeast(1L)

    Scaffold(
        containerColor = NexaVoidBlack,
        topBar = {
            Column(modifier = Modifier.fillMaxWidth().background(NexaVoidBlack)) {
                NexaTopBar(
                    title = "Vista previa",
                    showBrandWordmark = true,
                    onBack = {
                        playerController.pause()
                        onBack()
                    },
                    actions = {
                        if (!autoSaveEnabled) {
                            IconButton(
                                onClick = onManualSave,
                                modifier = Modifier.testTag("preview_manual_save_button")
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
                            modifier = Modifier.testTag("preview_go_home_button")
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
                    currentStep = 4,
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
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .testTag("preview_screen"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Centered vertical/adaptive video preview stage matching Image 4
            BoxWithConstraints(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                val targetRatio = when (project.aspectRatio) {
                    AspectRatioFormat.VERTICAL_9_16 -> 9f / 16f
                    AspectRatioFormat.SQUARE_1_1 -> 1f
                    AspectRatioFormat.HORIZONTAL_16_9 -> 16f / 9f
                }
                val maxW = maxWidth
                val maxH = maxHeight
                val fitByHeightW = maxH * targetRatio
                val stageW = if (fitByHeightW <= maxW) fitByHeightW else maxW
                val stageH = stageW / targetRatio

                Box(
                    modifier = Modifier
                        .size(width = stageW, height = stageH)
                        .clip(RoundedCornerShape(18.dp))
                        .testTag("preview_video_stage")
                ) {
                    NexaVideoStage(
                        videoPlayer = playerController.videoPlayer,
                        hasVideo = project.videoUri != null,
                        aspectRatio = project.aspectRatio,
                        currentTimeMs = currentPosMs,
                        phrases = project.phrases,
                        style = project.subtitleStyle,
                        showLyrics = true,
                        backgroundImageUri = project.backgroundImageUri,
                        fitMode = project.videoFitMode,
                        sourceVideoUri = project.videoUri,
                        showWatermark = showWatermark,
                        showSafeZones = showSafeZones,
                        onDragVerticalOffset = { yPct ->
                            onUpdateStyle { it.copy(verticalOffsetPercent = yPct) }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight()
                    )

                    // Aspect ratio pill top-left matching Image 4
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xB805070B),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                            .clickable { showSettingsSheet = true }
                    ) {
                        Text(
                            text = project.aspectRatio.ratioLabel,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = NexaPureWhite,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    // Fullscreen button bottom-right matching Image 4
                    IconButton(
                        onClick = { showFullscreen = true },
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(4.dp)
                            .testTag("preview_fullscreen_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Fullscreen,
                            contentDescription = "Pantalla completa",
                            tint = NexaPureWhite,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            // Fill / Blur segmented toggle matching Image 4
            NexaSegmentedToggle(
                leftLabel = "Llenar pantalla",
                rightLabel = "Fondo borroso",
                leftSelected = project.videoFitMode == VideoFitMode.CROP_FILL,
                leftIcon = Icons.Default.Crop,
                rightIcon = Icons.Default.WaterDrop,
                leftTestTag = "preview_fit_${VideoFitMode.CROP_FILL.name}",
                rightTestTag = "preview_fit_${VideoFitMode.FIT_BLUR_BACKDROP.name}",
                onSelectLeft = { onUpdateVideoFitMode(VideoFitMode.CROP_FILL) },
                onSelectRight = { onUpdateVideoFitMode(VideoFitMode.FIT_BLUR_BACKDROP) }
            )

            // Drag hint + right cyan settings button matching Image 4
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Default.SwapVert,
                    contentDescription = null,
                    tint = NexaBrightCyan,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (showSafeZones) {
                        "Zonas seguras activas · Deslizá para mover"
                    } else {
                        "Deslizá para mover los subtítulos"
                    },
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = NexaPureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = { showSettingsSheet = true },
                    modifier = Modifier.testTag("preview_toggle_style_editor")
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = "Ajustar estilo y formato",
                        tint = NexaBrightCyan,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            // Dark rounded transport + waveform card matching Image 4
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = NexaSurfaceDark,
                border = BorderStroke(1.dp, NexaHairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = formatClock(currentPosMs),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = NexaPureWhite
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    playerController.seekTo((currentPosMs - 5_000L).coerceAtLeast(0L))
                                },
                                modifier = Modifier.testTag("preview_replay_5s")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Replay5,
                                    contentDescription = "Retroceder 5 segundos",
                                    tint = NexaPureWhite,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(NexaElectricBlue)
                                    .clickable { playerController.togglePlayPause() }
                                    .testTag("preview_play_pause_button")
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = if (isPlaying) "Pausar" else "Reproducir",
                                    tint = NexaPureWhite,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    val target = (currentPosMs + 5_000L).coerceAtMost(safeDurationMs)
                                    playerController.seekTo(target)
                                },
                                modifier = Modifier.testTag("preview_forward_5s")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Forward5,
                                    contentDescription = "Adelantar 5 segundos",
                                    tint = NexaPureWhite,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                        Text(
                            text = formatClock(safeDurationMs),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = NexaPureWhite
                        )
                    }

                    NexaWaveformBar(
                        peaks = waveformPeaks,
                        durationMs = safeDurationMs,
                        currentPosMs = currentPosMs,
                        phrases = project.phrases,
                        showPlayheadDot = true,
                        showContainerBorder = false,
                        barHeight = 40.dp,
                        onSeekTo = { playerController.seekTo(it) },
                        modifier = Modifier.testTag("preview_waveform_bar")
                    )
                }
            }

            // Bottom primary CTA matching Image 4
            NexaStudioCtaButton(
                text = "Ir a exportar MP4",
                onClick = {
                    playerController.pause()
                    onProceedToExport()
                },
                testTagName = "preview_go_to_export_button"
            )
        }
    }

    // Bottom sheet containing Safe Zones, Aspect Ratio, and full SubtitleStyleEditorCard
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
                Text(
                    text = "Ajustes de vista previa",
                    style = MaterialTheme.typography.titleLarge,
                    color = NexaPureWhite
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CropFree,
                            contentDescription = null,
                            tint = NexaBrightCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Zonas seguras (TikTok / Reels)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = NexaPureWhite
                        )
                    }
                    Switch(
                        checked = showSafeZones,
                        onCheckedChange = { showSafeZones = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = NexaPureWhite,
                            checkedTrackColor = NexaElectricBlue
                        ),
                        modifier = Modifier.testTag("preview_toggle_safe_zones")
                    )
                }

                Text("Formato de pantalla", style = MaterialTheme.typography.labelLarge, color = NexaPureWhite)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AspectRatioFormat.entries.forEach { fmt ->
                        FilterChip(
                            selected = project.aspectRatio == fmt,
                            onClick = { onUpdateAspectRatio(fmt) },
                            label = { Text(fmt.ratioLabel) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                HorizontalDivider(color = NexaHairlineBorder)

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
                    previewSampleLine = project.phrases.firstOrNull()?.text ?: "Todo vuelve a brillar"
                )
            }
        }
    }

    if (showFullscreen) {
        FullscreenVideoPreviewDialog(
            videoPlayer = playerController.videoPlayer,
            hasVideo = project.videoUri != null,
            aspectRatio = project.aspectRatio,
            currentTimeMs = currentPosMs,
            durationMs = safeDurationMs,
            isPlaying = isPlaying,
            phrases = project.phrases,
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
