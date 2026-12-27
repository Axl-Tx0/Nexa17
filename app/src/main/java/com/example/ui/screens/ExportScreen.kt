package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.StatFs
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.domain.model.AspectRatioFormat
import com.example.domain.model.ExportQuality
import com.example.domain.model.VideoFitMode
import com.example.domain.model.VideoProject
import com.example.domain.model.dimensionsFor
import com.example.domain.model.estimateExportSizeBytes
import com.example.engine.render.ExportUiState
import com.example.ui.components.NexaCard
import com.example.ui.components.NexaMetricChip
import com.example.ui.components.NexaPrimaryButton
import com.example.ui.components.NexaSecondaryButton
import com.example.ui.components.NexaTopBar
import com.example.ui.components.NexaVideoStage
import com.example.ui.components.SectionHeader
import com.example.ui.components.WorkflowStepStrip
import com.example.ui.components.formatClock
import com.example.ui.components.formatFileSize
import com.example.ui.components.rememberNexaDualPlayer
import com.example.ui.theme.NexaBrightCyan
import com.example.ui.theme.NexaElectricBlue
import com.example.ui.theme.NexaErrorRed
import com.example.ui.theme.NexaIceGray
import com.example.ui.theme.NexaPureWhite
import com.example.ui.theme.NexaSuccessGreen
import com.example.ui.theme.NexaSurfaceBorder
import com.example.ui.theme.NexaSurfaceElevated
import com.example.ui.theme.NexaVoidBlack
import com.example.ui.theme.NexaWarningAmber
import java.io.File

@Composable
fun ExportScreen(
    project: VideoProject,
    exportState: ExportUiState,
    onBack: () -> Unit,
    onStepNavigate: (Int) -> Unit,
    onSelectQuality: (ExportQuality) -> Unit,
    onSelectAspectRatio: (AspectRatioFormat) -> Unit,
    onSelectVideoFitMode: (VideoFitMode) -> Unit = {},
    onUpdateAudioMix: (Float?, Long?, Long?) -> Unit = { _, _, _ -> },
    onStartExport: () -> Unit,
    onCancelExport: () -> Unit,
    onSaveToGallery: () -> Unit,
    isSavingToGallery: Boolean = false,
    onBuildShareIntent: (String) -> Intent?,
    onExportSubtitles: (String) -> Unit = {},
    onBuildSubtitleShareIntent: (String) -> Intent? = { null },
    onCreateNewProject: () -> Unit = {},
    onGoHome: () -> Unit = {}
) {
    val context = LocalContext.current
    val view = LocalView.current
    val (targetW, targetH) = project.aspectRatio.dimensionsFor(project.exportQuality)

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        onStartExport()
    }

    fun launchExportWithNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }
        onStartExport()
    }

    val isExportingNow = exportState is ExportUiState.Exporting
    DisposableEffect(view, isExportingNow) {
        view.keepScreenOn = isExportingNow
        onDispose {
            view.keepScreenOn = false
        }
    }

    val completedPath = (exportState as? ExportUiState.Completed)?.outputFilePath
    var exportedPlaying by remember { mutableStateOf(false) }
    var exportedPosMs by remember { mutableLongStateOf(0L) }

    val exportedPreviewPlayer = rememberNexaDualPlayer(
        videoUri = completedPath?.let { android.net.Uri.fromFile(File(it)).toString() },
        audioUri = null,
        useOriginalAudio = true,
        onPositionUpdate = { pos, _, playing ->
            exportedPosMs = pos
            exportedPlaying = playing
        }
    )

    Scaffold(
        containerColor = NexaVoidBlack,
        topBar = {
            NexaTopBar(
                title = "Exportación MP4",
                subtitle = "H.264 · AAC · ${targetW}×${targetH}",
                onBack = {
                    exportedPreviewPlayer.pause()
                    onBack()
                },
                actions = {
                    IconButton(
                        onClick = {
                            exportedPreviewPlayer.pause()
                            onGoHome()
                        },
                        modifier = Modifier.testTag("export_go_home_button")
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
                .testTag("export_screen")
        ) {
            item {
                WorkflowStepStrip(currentStep = 5, onStepClick = {
                    exportedPreviewPlayer.pause()
                    onStepNavigate(it)
                })
            }

            // Export Parameters Card
            item {
                NexaCard {
                    SectionHeader(
                        title = "Parámetros de renderizado MP4",
                        subtitle = "Subtítulos integrados permanentemente (H.264 + AAC)"
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Text("Calidad de video", style = MaterialTheme.typography.labelLarge, color = NexaPureWhite)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        ExportQuality.entries.forEach { q ->
                            val selected = project.exportQuality == q
                            val (w, h) = project.aspectRatio.dimensionsFor(q)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) NexaElectricBlue.copy(alpha = 0.24f) else NexaSurfaceElevated,
                                border = BorderStroke(
                                    if (selected) 1.5.dp else 1.dp,
                                    if (selected) NexaBrightCyan else NexaSurfaceBorder
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable(enabled = exportState !is ExportUiState.Exporting) {
                                        onSelectQuality(q)
                                    }
                                    .testTag("export_quality_${q.name}")
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(14.dp)
                                ) {
                                    Text(q.label, style = MaterialTheme.typography.titleMedium, color = NexaPureWhite, fontWeight = FontWeight.Bold)
                                    Text("${w}×${h} px", style = MaterialTheme.typography.labelSmall, color = NexaBrightCyan)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text("Formato de salida", style = MaterialTheme.typography.labelLarge, color = NexaPureWhite)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        AspectRatioFormat.entries.forEach { fmt ->
                            val selected = project.aspectRatio == fmt
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) NexaElectricBlue.copy(alpha = 0.24f) else NexaSurfaceElevated,
                                border = BorderStroke(
                                    if (selected) 1.5.dp else 1.dp,
                                    if (selected) NexaBrightCyan else NexaSurfaceBorder
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(enabled = exportState !is ExportUiState.Exporting) {
                                        onSelectAspectRatio(fmt)
                                    }
                                    .testTag("export_aspect_${fmt.name}")
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(vertical = 10.dp)
                                ) {
                                    Text(fmt.ratioLabel, style = MaterialTheme.typography.titleMedium, color = NexaPureWhite, fontWeight = FontWeight.Bold)
                                    Text(fmt.label, style = MaterialTheme.typography.labelSmall, color = NexaIceGray)
                                }
                            }
                        }
                    }

                    if (project.videoUri != null) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Text("Encuadre de video", style = MaterialTheme.typography.labelLarge, color = NexaPureWhite)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            VideoFitMode.entries.forEach { mode ->
                                val selected = project.videoFitMode == mode
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) NexaElectricBlue.copy(alpha = 0.24f) else NexaSurfaceElevated,
                                    border = BorderStroke(
                                        if (selected) 1.5.dp else 1.dp,
                                        if (selected) NexaBrightCyan else NexaSurfaceBorder
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable(enabled = exportState !is ExportUiState.Exporting) {
                                            onSelectVideoFitMode(mode)
                                        }
                                        .testTag("export_fit_${mode.name}")
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                                    ) {
                                        Text(
                                            text = mode.label,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = NexaPureWhite,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (mode == VideoFitMode.FIT_BLUR_BACKDROP) "Sin recorte + Blur" else "Pantalla completa",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = NexaIceGray,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Volumen de música", style = MaterialTheme.typography.labelLarge, color = NexaPureWhite)
                        Text(
                            text = "${(project.audioVolumePercent * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = NexaBrightCyan,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Slider(
                        value = project.audioVolumePercent.coerceIn(0f, 1.5f),
                        onValueChange = { vol -> onUpdateAudioMix(vol, null, null) },
                        valueRange = 0f..1.5f,
                        enabled = exportState !is ExportUiState.Exporting,
                        colors = SliderDefaults.colors(
                            thumbColor = NexaBrightCyan,
                            activeTrackColor = NexaElectricBlue,
                            inactiveTrackColor = NexaSurfaceElevated
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("export_audio_volume_slider")
                    )

                    Text("Fundido de entrada / salida (Fade)", style = MaterialTheme.typography.labelMedium, color = NexaIceGray)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(0L to "In 0s", 1_500L to "In 1.5s", 3_000L to "In 3s").forEach { (ms, label) ->
                            FilterChip(
                                selected = project.audioFadeInMs == ms,
                                onClick = { if (exportState !is ExportUiState.Exporting) onUpdateAudioMix(null, ms, null) },
                                label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NexaElectricBlue.copy(alpha = 0.28f),
                                    selectedLabelColor = NexaBrightCyan
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("export_fade_in_$ms")
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(0L to "Out 0s", 1_500L to "Out 1.5s", 3_000L to "Out 3s").forEach { (ms, label) ->
                            FilterChip(
                                selected = project.audioFadeOutMs == ms,
                                onClick = { if (exportState !is ExportUiState.Exporting) onUpdateAudioMix(null, null, ms) },
                                label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NexaElectricBlue.copy(alpha = 0.28f),
                                    selectedLabelColor = NexaBrightCyan
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("export_fade_out_$ms")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    val estBytes = estimateExportSizeBytes(project.effectiveDurationMs, project.exportQuality)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        NexaMetricChip(
                            label = "PESO EST.",
                            value = if (estBytes > 0L) "~${formatFileSize(estBytes)}" else "--",
                            modifier = Modifier.weight(1f)
                        )
                        NexaMetricChip(label = "SUBTÍTULOS", value = "${project.phrases.size} frases", modifier = Modifier.weight(1f))
                        NexaMetricChip(
                            label = "FUENTE",
                            value = when {
                                project.videoUri == null && !project.backgroundImageUri.isNullOrBlank() -> "Audio + Foto"
                                project.videoUri == null -> "Solo audio"
                                project.useOriginalAudio -> "MP4 original"
                                else -> "MP4 + Audio"
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    val willAutoLoopVideo = !project.useOriginalAudio &&
                        !project.videoUri.isNullOrBlank() &&
                        !project.audioUri.isNullOrBlank() &&
                        project.videoDurationMs > 0L &&
                        project.effectiveDurationMs > project.videoDurationMs + 250L

                    val freeStorageBytes = remember(project.exportQuality, project.effectiveDurationMs, exportState) {
                        runCatching {
                            val dir = context.getExternalFilesDir(null) ?: context.filesDir
                            StatFs(dir.absolutePath).availableBytes
                        }.getOrDefault(-1L)
                    }
                    val safetyRequiredBytes = if (estBytes > 0L) (estBytes * 2L).coerceAtLeast(150L * 1024L * 1024L) else 0L
                    val isStorageLow = freeStorageBytes in 0L until safetyRequiredBytes

                    if (isStorageLow) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = NexaWarningAmber.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, NexaWarningAmber.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("export_low_storage_warning")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ErrorOutline,
                                    contentDescription = null,
                                    tint = NexaWarningAmber
                                )
                                Text(
                                    text = "Poco espacio libre (${formatFileSize(freeStorageBytes)} disp.). Libera espacio antes de exportar o elige 720p HD.",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = NexaWarningAmber
                                )
                            }
                        }
                    }

                    if (project.isTrimmed || willAutoLoopVideo || (project.spanishLyrics.isNotBlank() && project.subtitleStyle.showSpanishSubtitle)) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = NexaElectricBlue.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, NexaBrightCyan.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                if (willAutoLoopVideo) {
                                    Text(
                                        text = "Bucle automático activo: tu video (${formatClock(project.videoDurationMs)}) se repetirá para cubrir toda la canción (${formatClock(project.effectiveDurationMs)}).",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = NexaBrightCyan
                                    )
                                }
                                if (project.isTrimmed) {
                                    Text(
                                        text = "Recorte aplicado: ${formatClock(project.resolvedTrimStartMs)} → ${formatClock(project.resolvedTrimEndMs)} (${formatClock(project.effectiveDurationMs)})",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = NexaBrightCyan
                                    )
                                }
                                if (project.spanishLyrics.isNotBlank() && project.subtitleStyle.showSpanishSubtitle) {
                                    Text(
                                        text = "Subtítulos bilingües activos: letra principal + traducción en español",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = NexaPureWhite
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Export Progress / Action / Result Card
            item {
                when (exportState) {
                    is ExportUiState.Exporting -> {
                        NexaCard(highlighted = true) {
                            SectionHeader(
                                title = "Exportando video MP4...",
                                subtitle = exportState.statusText
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            LinearProgressIndicator(
                                progress = { (exportState.progressPercent / 100f).coerceIn(0f, 1f) },
                                color = NexaBrightCyan,
                                trackColor = NexaSurfaceElevated,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(999.dp))
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "${exportState.progressPercent}% completado",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = NexaBrightCyan,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Tiempo: ${formatClock(exportState.elapsedMs)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = NexaIceGray
                                )
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            NexaSecondaryButton(
                                text = "CANCELAR EXPORTACIÓN",
                                icon = Icons.Default.Cancel,
                                onClick = onCancelExport,
                                testTagName = "export_cancel_button",
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    is ExportUiState.Completed -> {
                        NexaCard(highlighted = true) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = NexaSuccessGreen)
                                Column {
                                    Text(
                                        text = "Video MP4 generado con éxito",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = NexaSuccessGreen,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${exportState.width}×${exportState.height} · ${formatFileSize(exportState.fileSizeBytes)} · ${formatClock(exportState.durationMs)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = NexaPureWhite
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Real preview of the rendered MP4 file with burned-in subtitles!
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                NexaVideoStage(
                                    videoPlayer = exportedPreviewPlayer.videoPlayer,
                                    hasVideo = true,
                                    aspectRatio = project.aspectRatio,
                                    currentTimeMs = exportedPosMs,
                                    phrases = emptyList(), // Subtitles are already burned into the MP4!
                                    style = project.subtitleStyle,
                                    showLyrics = false,
                                    modifier = Modifier
                                        .widthIn(max = 260.dp)
                                        .fillMaxWidth()
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                IconButton(
                                    onClick = { exportedPreviewPlayer.togglePlayPause() },
                                    modifier = Modifier.testTag("exported_preview_play_button")
                                ) {
                                    Icon(
                                        imageVector = if (exportedPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = "Reproducir MP4 exportado",
                                        tint = NexaBrightCyan
                                    )
                                }
                                Text(
                                    text = "Previsualizar MP4 final (${formatClock(exportedPosMs)})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NexaIceGray
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                NexaPrimaryButton(
                                    text = when {
                                        isSavingToGallery -> "Guardando..."
                                        exportState.savedToGalleryUri != null -> "En Galería ✓"
                                        else -> "Guardar Galería"
                                    },
                                    icon = if (exportState.savedToGalleryUri != null) Icons.Default.CheckCircle else Icons.Default.SaveAlt,
                                    enabled = !isSavingToGallery && exportState.savedToGalleryUri == null,
                                    onClick = onSaveToGallery,
                                    testTagName = "export_save_gallery_button",
                                    modifier = Modifier.weight(1f)
                                )
                                NexaSecondaryButton(
                                    text = "Compartir",
                                    icon = Icons.Default.Share,
                                    onClick = {
                                        onBuildShareIntent(exportState.outputFilePath)?.let { intent ->
                                            runCatching { context.startActivity(intent) }
                                        }
                                    },
                                    testTagName = "export_share_button",
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            NexaSecondaryButton(
                                text = "Exportar nuevamente",
                                icon = Icons.Default.MovieCreation,
                                onClick = {
                                    exportedPreviewPlayer.pause()
                                    launchExportWithNotificationPermission()
                                },
                                testTagName = "export_again_button",
                                modifier = Modifier.fillMaxWidth()
                            )

                            Spacer(modifier = Modifier.height(10.dp))
                            NexaPrimaryButton(
                                text = "CREAR NUEVO PROYECTO",
                                icon = Icons.Default.AddCircleOutline,
                                onClick = {
                                    exportedPreviewPlayer.pause()
                                    onCreateNewProject()
                                },
                                testTagName = "export_create_new_project_button",
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    is ExportUiState.Error -> {
                        NexaCard {
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = NexaErrorRed)
                                Text(
                                    text = exportState.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = NexaPureWhite
                                )
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            NexaPrimaryButton(
                                text = "REINTENTAR EXPORTACIÓN MP4",
                                icon = Icons.Default.MovieCreation,
                                onClick = { launchExportWithNotificationPermission() },
                                testTagName = "export_retry_button",
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    is ExportUiState.Cancelled -> {
                        NexaCard {
                            Text(
                                text = "Exportación cancelada. Puedes volver a iniciarla cuando quieras.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = NexaWarningAmber
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            NexaPrimaryButton(
                                text = "EXPORTAR VIDEO MP4",
                                icon = Icons.Default.MovieCreation,
                                onClick = { launchExportWithNotificationPermission() },
                                testTagName = "export_start_button",
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    ExportUiState.Idle -> {
                        NexaPrimaryButton(
                            text = "EXPORTAR VIDEO MP4 (${project.exportQuality.label})",
                            icon = Icons.Default.MovieCreation,
                            enabled = project.effectiveAudioUri != null,
                            onClick = { launchExportWithNotificationPermission() },
                            testTagName = "export_start_button",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Subtitle File Export (.SRT / .LRC) Card
            item {
                NexaCard {
                    SectionHeader(
                        title = "Exportar subtítulos (.SRT / .LRC)",
                        subtitle = if (project.phrases.isNotEmpty()) {
                            "${project.phrases.size} frases sincronizadas listas para YouTube, CapCut o reproductores de música"
                        } else {
                            "Sincroniza tus frases en el paso 3 para exportar archivos .SRT o .LRC"
                        }
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        NexaSecondaryButton(
                            text = "Guardar .SRT",
                            icon = Icons.Default.Subtitles,
                            enabled = project.phrases.isNotEmpty(),
                            onClick = { onExportSubtitles("srt") },
                            testTagName = "export_save_srt_button",
                            modifier = Modifier.weight(1f)
                        )
                        NexaSecondaryButton(
                            text = "Guardar .LRC",
                            icon = Icons.Default.SaveAlt,
                            enabled = project.phrases.isNotEmpty(),
                            onClick = { onExportSubtitles("lrc") },
                            testTagName = "export_save_lrc_button",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        NexaSecondaryButton(
                            text = "Compartir .SRT",
                            icon = Icons.Default.Share,
                            enabled = project.phrases.isNotEmpty(),
                            onClick = {
                                onBuildSubtitleShareIntent("srt")?.let { intent ->
                                    context.startActivity(intent)
                                }
                            },
                            testTagName = "export_share_srt_button",
                            modifier = Modifier.weight(1f)
                        )
                        NexaSecondaryButton(
                            text = "Compartir .LRC",
                            icon = Icons.Default.Share,
                            enabled = project.phrases.isNotEmpty(),
                            onClick = {
                                onBuildSubtitleShareIntent("lrc")?.let { intent ->
                                    context.startActivity(intent)
                                }
                            },
                            testTagName = "export_share_lrc_button",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}
