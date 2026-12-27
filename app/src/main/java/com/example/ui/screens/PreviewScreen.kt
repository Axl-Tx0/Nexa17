package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CropFree
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Forward5
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay5
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.AspectRatioFormat
import com.example.domain.model.SubtitlePreset
import com.example.domain.model.SubtitleStyle
import com.example.domain.model.VideoFitMode
import com.example.domain.model.VideoProject
import com.example.engine.sync.SyncValidator
import com.example.ui.components.NexaCard
import com.example.ui.components.NexaPrimaryButton
import com.example.ui.components.NexaTopBar
import com.example.ui.components.NexaVideoStage
import com.example.ui.components.SectionHeader
import com.example.ui.components.WorkflowStepStrip
import com.example.ui.components.formatClock
import com.example.ui.components.rememberNexaDualPlayer
import com.example.ui.theme.NexaBrightCyan
import com.example.ui.theme.NexaElectricBlue
import com.example.ui.theme.NexaIceGray
import com.example.ui.theme.NexaPureWhite
import com.example.ui.theme.NexaSurfaceBorder
import com.example.ui.theme.NexaSurfaceElevated
import com.example.ui.theme.NexaVoidBlack

@Composable
fun PreviewScreen(
    project: VideoProject,
    showWatermark: Boolean = false,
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
    var showInlineStyleEditor by remember { mutableStateOf(false) }
    var showSafeZones by remember { mutableStateOf(false) }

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

    Scaffold(
        containerColor = NexaVoidBlack,
        topBar = {
            NexaTopBar(
                title = "Vista previa",
                subtitle = buildString {
                    append("${project.aspectRatio.ratioLabel} · ${project.subtitleStyle.preset.label}")
                    if (project.isTrimmed) {
                        append(" · Recortado")
                    }
                },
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
                        onClick = { showSafeZones = !showSafeZones },
                        modifier = Modifier.testTag("preview_toggle_safe_zones")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CropFree,
                            contentDescription = "Mostrar zonas seguras sociales",
                            tint = if (showSafeZones) NexaBrightCyan else NexaPureWhite
                        )
                    }
                    IconButton(
                        onClick = { showInlineStyleEditor = !showInlineStyleEditor },
                        modifier = Modifier.testTag("preview_toggle_style_editor")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = "Ajustar estilo en vivo",
                            tint = if (showInlineStyleEditor) NexaBrightCyan else NexaPureWhite
                        )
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
                .testTag("preview_screen")
        ) {
            item {
                WorkflowStepStrip(currentStep = 4, onStepClick = {
                    playerController.pause()
                    onStepNavigate(it)
                })
            }

            // WYSIWYG Live Video + Synchronized Lyrics Stage
            item {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val stageWidthLimit = when (project.aspectRatio) {
                        AspectRatioFormat.VERTICAL_9_16 -> 270.dp
                        AspectRatioFormat.SQUARE_1_1 -> 330.dp
                        AspectRatioFormat.HORIZONTAL_16_9 -> 540.dp
                    }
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
                            .widthIn(max = stageWidthLimit)
                            .fillMaxWidth()
                            .testTag("preview_video_stage")
                    )
                    if (project.videoUri != null) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            VideoFitMode.entries.forEach { mode ->
                                val active = project.videoFitMode == mode
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (active) NexaElectricBlue.copy(alpha = 0.28f) else NexaSurfaceElevated,
                                    border = BorderStroke(
                                        1.dp,
                                        if (active) NexaBrightCyan else NexaSurfaceBorder
                                    ),
                                    onClick = { onUpdateVideoFitMode(mode) },
                                    modifier = Modifier.testTag("preview_fit_${mode.name}")
                                ) {
                                    Text(
                                        text = mode.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (active) NexaBrightCyan else NexaIceGray,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        text = if (showSafeZones) {
                            "Guía TikTok/Reels activa · Arrastra el video arriba/abajo para mover la letra"
                        } else {
                            "Desliza verticalmente sobre el video para ajustar altura de subtítulos"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (showSafeZones) NexaBrightCyan else NexaIceGray.copy(alpha = 0.72f)
                    )
                }
            }

            // Playback Transport Controls + Scrubber
            item {
                NexaCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = SyncValidator.formatMs(currentPosMs),
                            style = MaterialTheme.typography.labelMedium,
                            color = NexaBrightCyan
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IconButton(
                                onClick = { playerController.seekTo((currentPosMs - 5_000L).coerceAtLeast(0L)) },
                                modifier = Modifier.testTag("preview_replay_5s")
                            ) {
                                Icon(Icons.Default.Replay5, contentDescription = "Retroceder 5 segundos", tint = NexaPureWhite)
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = NexaElectricBlue
                            ) {
                                IconButton(
                                    onClick = { playerController.togglePlayPause() },
                                    modifier = Modifier.testTag("preview_play_pause_button")
                                ) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = if (isPlaying) "Pausar" else "Reproducir",
                                        tint = NexaPureWhite
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    val target = (currentPosMs + 5_000L).coerceAtMost(durationMs.coerceAtLeast(currentPosMs))
                                    playerController.seekTo(target)
                                },
                                modifier = Modifier.testTag("preview_forward_5s")
                            ) {
                                Icon(Icons.Default.Forward5, contentDescription = "Adelantar 5 segundos", tint = NexaPureWhite)
                            }
                        }
                        Text(
                            text = formatClock(durationMs),
                            style = MaterialTheme.typography.labelMedium,
                            color = NexaIceGray
                        )
                    }

                    Slider(
                        value = if (durationMs > 0L) (currentPosMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f,
                        onValueChange = { frac ->
                            if (durationMs > 0L) {
                                playerController.seekTo((frac * durationMs).toLong())
                            }
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = NexaBrightCyan,
                            activeTrackColor = NexaElectricBlue,
                            inactiveTrackColor = NexaSurfaceBorder
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Interactive Phrase Jump Strip
                    if (project.phrases.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        SectionHeader(
                            title = "Línea de tiempo de frases",
                            subtitle = "Toca cualquier frase para saltar directo a ese segundo"
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            itemsIndexed(project.phrases, key = { _, p -> p.id }) { idx, phrase ->
                                val active = currentPosMs in phrase.startMs..phrase.endMs
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (active) NexaElectricBlue.copy(alpha = 0.28f) else NexaSurfaceElevated,
                                    border = BorderStroke(
                                        1.dp,
                                        if (active) NexaBrightCyan else NexaSurfaceBorder
                                    ),
                                    onClick = {
                                        playerController.seekTo(phrase.startMs)
                                        playerController.play()
                                    }
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .widthIn(min = 120.dp, max = 180.dp)
                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = "#${idx + 1} · ${SyncValidator.formatMs(phrase.startMs)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (active) NexaBrightCyan else NexaIceGray
                                        )
                                        Text(
                                            text = phrase.text,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = NexaPureWhite,
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (!phrase.translationText.isNullOrBlank() && project.subtitleStyle.showSpanishSubtitle) {
                                            Text(
                                                text = phrase.translationText,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = NexaBrightCyan.copy(alpha = 0.85f),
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

            if (showInlineStyleEditor) {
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
                        previewSampleLine = project.phrases.firstOrNull()?.text
                            ?: "En tu mirada encontré la paz"
                    )
                }
            }

            item {
                NexaPrimaryButton(
                    text = "CONTINUAR A EXPORTACIÓN MP4",
                    icon = Icons.Default.Download,
                    onClick = {
                        playerController.pause()
                        onProceedToExport()
                    },
                    testTagName = "preview_go_to_export_button",
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
