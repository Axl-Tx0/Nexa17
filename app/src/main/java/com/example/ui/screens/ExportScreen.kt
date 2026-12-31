package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.StatFs
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Hd
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Timer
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
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.domain.model.AspectRatioFormat
import com.example.domain.model.ExportQuality
import com.example.domain.model.VideoFitMode
import com.example.domain.model.VideoProject
import com.example.domain.model.dimensionsFor
import com.example.domain.model.estimateExportSizeBytes
import com.example.engine.render.ExportUiState
import com.example.ui.components.NexaSettingsAccordionRow
import com.example.ui.components.NexaStudioCtaButton
import com.example.ui.components.NexaStudioOutlinedButton
import com.example.ui.components.NexaTopBar
import com.example.ui.components.NexaVideoStage
import com.example.ui.components.WorkflowStepStrip
import com.example.ui.components.formatClock
import com.example.ui.components.formatFileSizeEs
import com.example.ui.components.rememberNexaDualPlayer
import com.example.ui.theme.NexaBlueButtonEnd
import com.example.ui.theme.NexaBlueButtonStart
import com.example.ui.theme.NexaBrightCyan
import com.example.ui.theme.NexaElectricBlue
import com.example.ui.theme.NexaErrorRed
import com.example.ui.theme.NexaHairlineBorder
import com.example.ui.theme.NexaIceGray
import com.example.ui.theme.NexaPureWhite
import com.example.ui.theme.NexaSuccessGreen
import com.example.ui.theme.NexaSurfaceDark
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

    var expandQuality by remember { mutableStateOf(false) }
    var expandFormat by remember { mutableStateOf(false) }
    var expandFit by remember { mutableStateOf(false) }
    var expandAudio by remember { mutableStateOf(false) }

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
        onDispose { view.keepScreenOn = false }
    }

    val completedPath = (exportState as? ExportUiState.Completed)?.outputFilePath
    var exportedPlaying by remember { mutableStateOf(false) }
    var exportedPosMs by remember { mutableLongStateOf(0L) }

    val exportedPreviewPlayer = rememberNexaDualPlayer(
        videoUri = completedPath?.let { Uri.fromFile(File(it)).toString() },
        audioUri = null,
        useOriginalAudio = true,
        onPositionUpdate = { pos, _, playing ->
            exportedPosMs = pos
            exportedPlaying = playing
        }
    )

    val estBytes = estimateExportSizeBytes(project.effectiveDurationMs, project.exportQuality)
    val freeStorageBytes = remember(project.exportQuality, project.effectiveDurationMs, exportState) {
        runCatching {
            val dir = context.getExternalFilesDir(null) ?: context.filesDir
            StatFs(dir.absolutePath).availableBytes
        }.getOrDefault(-1L)
    }
    val safetyRequiredBytes = if (estBytes > 0L) (estBytes * 2L).coerceAtLeast(150L * 1024L * 1024L) else 0L
    val isStorageLow = freeStorageBytes in 0L until safetyRequiredBytes

    val audioFadeSummary = when {
        project.audioFadeInMs == 0L && project.audioFadeOutMs == 0L -> "Sin fundido"
        project.audioFadeInMs > 0L && project.audioFadeOutMs > 0L -> "In ${project.audioFadeInMs / 1000f}s · Out ${project.audioFadeOutMs / 1000f}s"
        project.audioFadeInMs > 0L -> "Fade in ${project.audioFadeInMs / 1000f}s"
        else -> "Fade out ${project.audioFadeOutMs / 1000f}s"
    }

    val willAutoLoopVideo = !project.useOriginalAudio &&
        !project.videoUri.isNullOrBlank() &&
        !project.audioUri.isNullOrBlank() &&
        project.videoDurationMs > 0L &&
        project.effectiveDurationMs > project.videoDurationMs + 250L

    Scaffold(
        containerColor = NexaVoidBlack,
        topBar = {
            Column(modifier = Modifier.fillMaxWidth().background(NexaVoidBlack)) {
                NexaTopBar(
                    title = "Exportar MP4",
                    showBrandWordmark = true,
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
                WorkflowStepStrip(
                    currentStep = 5,
                    onStepClick = {
                        exportedPreviewPlayer.pause()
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
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .testTag("export_screen"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero status block matching Image 5
            when (exportState) {
                is ExportUiState.Completed -> {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .width(138.dp)
                                .aspectRatio(9f / 16f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(NexaSurfaceDark)
                                .clickable { exportedPreviewPlayer.togglePlayPause() }
                                .testTag("exported_preview_play_button")
                        ) {
                            NexaVideoStage(
                                videoPlayer = exportedPreviewPlayer.videoPlayer,
                                hasVideo = true,
                                aspectRatio = project.aspectRatio,
                                currentTimeMs = exportedPosMs,
                                phrases = emptyList(),
                                style = project.subtitleStyle,
                                showLyrics = false,
                                modifier = Modifier.fillMaxSize()
                            )
                            if (!exportedPlaying) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(CircleShape)
                                        .background(Color(0x8805070B))
                                        .border(2.dp, NexaPureWhite, CircleShape)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = "Reproducir MP4 exportado",
                                        tint = NexaPureWhite,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            } else {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(8.dp)
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xAA05070B))
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Pause,
                                        contentDescription = "Pausar vista previa",
                                        tint = NexaPureWhite,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .border(2.5.dp, Color(0xFF4ADE80), CircleShape)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = Color(0xFF4ADE80),
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Text(
                                    text = "Video listo",
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontSize = 23.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = NexaPureWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            ExportMetricRow(Icons.Default.DesktopWindows, "${exportState.width} × ${exportState.height}")
                            ExportMetricRow(Icons.Default.Timer, formatClock(exportState.durationMs))
                            ExportMetricRow(Icons.Default.Storage, formatFileSizeEs(exportState.fileSizeBytes))
                            ExportMetricRow(Icons.Default.Slideshow, "H.264 · AAC")
                        }
                    }

                    // Guardar en galería + Share button row matching Image 5
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        NexaStudioCtaButton(
                            text = when {
                                isSavingToGallery -> "Guardando..."
                                exportState.savedToGalleryUri != null -> "En galería"
                                else -> "Guardar en galería"
                            },
                            leadingIcon = if (exportState.savedToGalleryUri != null) Icons.Default.CheckCircle else Icons.Default.Download,
                            showTrailingArrow = false,
                            enabled = !isSavingToGallery && exportState.savedToGalleryUri == null,
                            onClick = onSaveToGallery,
                            testTagName = "export_save_gallery_button",
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = NexaElectricBlue.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, NexaElectricBlue),
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    onBuildShareIntent(exportState.outputFilePath)?.let { intent ->
                                        runCatching { context.startActivity(intent) }
                                    }
                                }
                                .testTag("export_share_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = "Compartir MP4",
                                    tint = NexaPureWhite,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }

                is ExportUiState.Exporting -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = NexaSurfaceDark,
                        border = BorderStroke(1.dp, NexaBrightCyan.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Text(
                                text = "Exportando video MP4...",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = NexaPureWhite
                            )
                            Text(
                                text = exportState.statusText,
                                style = MaterialTheme.typography.bodySmall,
                                color = NexaIceGray
                            )
                            LinearProgressIndicator(
                                progress = { (exportState.progressPercent / 100f).coerceIn(0f, 1f) },
                                color = NexaBrightCyan,
                                trackColor = NexaSurfaceElevated,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(999.dp))
                            )
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "${exportState.progressPercent}% completado",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = NexaBrightCyan,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = formatClock(exportState.elapsedMs),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NexaIceGray
                                )
                            }
                            NexaStudioOutlinedButton(
                                text = "Cancelar exportación",
                                leadingIcon = Icons.Default.Cancel,
                                borderColor = NexaErrorRed.copy(alpha = 0.6f),
                                contentColor = NexaErrorRed,
                                iconTint = NexaErrorRed,
                                onClick = onCancelExport,
                                testTagName = "export_cancel_button",
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                is ExportUiState.Idle,
                is ExportUiState.Cancelled,
                is ExportUiState.Error -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = NexaSurfaceDark,
                        border = BorderStroke(1.dp, NexaHairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Text(
                                text = "Resumen de salida",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = NexaPureWhite
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                                    ExportMetricRow(Icons.Default.DesktopWindows, "$targetW × $targetH")
                                    ExportMetricRow(Icons.Default.Timer, formatClock(project.effectiveDurationMs))
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                                    ExportMetricRow(
                                        Icons.Default.Storage,
                                        if (estBytes > 0L) "~${formatFileSizeEs(estBytes)}" else "--"
                                    )
                                    ExportMetricRow(Icons.Default.Slideshow, "H.264 · AAC")
                                }
                            }
                            if (willAutoLoopVideo) {
                                Text(
                                    text = "Bucle automático activo para cubrir ${formatClock(project.effectiveDurationMs)}.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NexaBrightCyan
                                )
                            }
                            if (project.isTrimmed) {
                                Text(
                                    text = "Recorte: ${formatClock(project.resolvedTrimStartMs)} → ${formatClock(project.resolvedTrimEndMs)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NexaBrightCyan
                                )
                            }
                            if (project.spanishLyrics.isNotBlank() && project.subtitleStyle.showSpanishSubtitle) {
                                Text(
                                    text = "Subtítulos bilingües activos (principal + español)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NexaIceGray
                                )
                            }
                            if (exportState is ExportUiState.Error) {
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = NexaErrorRed, modifier = Modifier.size(18.dp))
                                    Text(exportState.message, style = MaterialTheme.typography.bodySmall, color = NexaErrorRed)
                                }
                            } else if (exportState is ExportUiState.Cancelled) {
                                Text(
                                    text = "Exportación cancelada. Podés volver a iniciarla.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NexaWarningAmber
                                )
                            }
                        }
                    }

                    NexaStudioCtaButton(
                        text = if (exportState is ExportUiState.Error) "Reintentar exportación MP4" else "Exportar MP4",
                        leadingIcon = Icons.Default.MovieCreation,
                        showTrailingArrow = false,
                        enabled = project.effectiveAudioUri != null,
                        onClick = { launchExportWithNotificationPermission() },
                        testTagName = if (exportState is ExportUiState.Error) "export_retry_button" else "export_start_button"
                    )
                }
            }

            if (isStorageLow) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = NexaWarningAmber.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, NexaWarningAmber.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("export_low_storage_warning")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = NexaWarningAmber, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Poco espacio libre (${formatFileSizeEs(freeStorageBytes)}). Liberá espacio o elegí 720p HD.",
                            style = MaterialTheme.typography.bodySmall,
                            color = NexaWarningAmber
                        )
                    }
                }
            }

            // Ajustes de exportación accordion matching Image 5
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Ajustes de exportación",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = NexaPureWhite,
                    modifier = Modifier.padding(bottom = 6.dp)
                )

                NexaSettingsAccordionRow(
                    icon = Icons.Default.Hd,
                    label = "Calidad",
                    valueText = project.exportQuality.label,
                    expanded = expandQuality,
                    onToggle = { expandQuality = !expandQuality },
                    testTag = "export_accordion_quality"
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        ExportQuality.entries.forEach { q ->
                            val (w, h) = project.aspectRatio.dimensionsFor(q)
                            FilterChip(
                                selected = project.exportQuality == q,
                                onClick = { if (!isExportingNow) onSelectQuality(q) },
                                label = { Text("${q.label} ($w×$h)", maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NexaElectricBlue.copy(alpha = 0.35f),
                                    selectedLabelColor = NexaBrightCyan
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("export_quality_${q.name}")
                            )
                        }
                    }
                }

                NexaSettingsAccordionRow(
                    icon = Icons.Default.Smartphone,
                    label = "Formato",
                    valueText = "${project.aspectRatio.ratioLabel} · ${project.aspectRatio.label}",
                    expanded = expandFormat,
                    onToggle = { expandFormat = !expandFormat },
                    testTag = "export_accordion_format"
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        AspectRatioFormat.entries.forEach { fmt ->
                            FilterChip(
                                selected = project.aspectRatio == fmt,
                                onClick = { if (!isExportingNow) onSelectAspectRatio(fmt) },
                                label = { Text("${fmt.ratioLabel} ${fmt.label}", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NexaElectricBlue.copy(alpha = 0.35f),
                                    selectedLabelColor = NexaBrightCyan
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("export_aspect_${fmt.name}")
                            )
                        }
                    }
                }

                NexaSettingsAccordionRow(
                    icon = Icons.Default.Crop,
                    label = "Encuadre",
                    valueText = if (project.videoFitMode == VideoFitMode.CROP_FILL) "Llenar pantalla" else "Fondo borroso",
                    expanded = expandFit,
                    onToggle = { expandFit = !expandFit },
                    testTag = "export_accordion_fit"
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        VideoFitMode.entries.forEach { mode ->
                            FilterChip(
                                selected = project.videoFitMode == mode,
                                onClick = { if (!isExportingNow) onSelectVideoFitMode(mode) },
                                label = { Text(mode.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NexaElectricBlue.copy(alpha = 0.35f),
                                    selectedLabelColor = NexaBrightCyan
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("export_fit_${mode.name}")
                            )
                        }
                    }
                }

                NexaSettingsAccordionRow(
                    icon = Icons.AutoMirrored.Filled.VolumeUp,
                    label = "Audio",
                    valueText = "${(project.audioVolumePercent * 100).toInt()} % · $audioFadeSummary",
                    expanded = expandAudio,
                    onToggle = { expandAudio = !expandAudio },
                    testTag = "export_accordion_audio"
                ) {
                    Slider(
                        value = project.audioVolumePercent.coerceIn(0f, 1.5f),
                        onValueChange = { vol -> onUpdateAudioMix(vol, null, null) },
                        valueRange = 0f..1.5f,
                        enabled = !isExportingNow,
                        colors = SliderDefaults.colors(
                            thumbColor = NexaBrightCyan,
                            activeTrackColor = NexaElectricBlue,
                            inactiveTrackColor = NexaSurfaceElevated
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("export_audio_volume_slider")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(0L to "In 0s", 1_500L to "In 1.5s", 3_000L to "In 3s").forEach { (ms, label) ->
                            FilterChip(
                                selected = project.audioFadeInMs == ms,
                                onClick = { if (!isExportingNow) onUpdateAudioMix(null, ms, null) },
                                label = { Text(label, style = MaterialTheme.typography.labelSmall) },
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
                                onClick = { if (!isExportingNow) onUpdateAudioMix(null, null, ms) },
                                label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("export_fade_out_$ms")
                            )
                        }
                    }
                }
            }

            if (exportState is ExportUiState.Completed) {
                NexaStudioOutlinedButton(
                    text = "Volver a exportar",
                    leadingIcon = Icons.Default.Refresh,
                    borderColor = NexaElectricBlue,
                    onClick = {
                        exportedPreviewPlayer.pause()
                        launchExportWithNotificationPermission()
                    },
                    testTagName = "export_again_button",
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Exportar subtítulos section matching Image 5
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Exportar subtítulos",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = NexaPureWhite
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SubtitleExportButtonGroup(
                        label = "SRT",
                        enabled = project.phrases.isNotEmpty(),
                        saveTestTag = "export_save_srt_button",
                        shareTestTag = "export_share_srt_button",
                        onSave = { onExportSubtitles("srt") },
                        onShare = {
                            onBuildSubtitleShareIntent("srt")?.let { intent ->
                                runCatching { context.startActivity(intent) }
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                    SubtitleExportButtonGroup(
                        label = "LRC",
                        enabled = project.phrases.isNotEmpty(),
                        saveTestTag = "export_save_lrc_button",
                        shareTestTag = "export_share_lrc_button",
                        onSave = { onExportSubtitles("lrc") },
                        onShare = {
                            onBuildSubtitleShareIntent("lrc")?.let { intent ->
                                runCatching { context.startActivity(intent) }
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Bottom centered "+ Nuevo proyecto" action matching Image 5
            TextButton(
                onClick = {
                    exportedPreviewPlayer.pause()
                    onCreateNewProject()
                },
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .heightIn(min = 48.dp)
                    .testTag("export_create_new_project_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    tint = NexaBrightCyan,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Nuevo proyecto",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = NexaBrightCyan
                )
            }
        }
    }
}

@Composable
private fun ExportMetricRow(
    icon: ImageVector,
    text: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = NexaPureWhite,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Medium
            ),
            color = NexaPureWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SubtitleExportButtonGroup(
    label: String,
    enabled: Boolean,
    saveTestTag: String,
    shareTestTag: String,
    onSave: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgBrush = if (enabled) {
        Brush.horizontalGradient(listOf(NexaBlueButtonStart.copy(alpha = 0.25f), NexaBlueButtonEnd.copy(alpha = 0.35f)))
    } else {
        Brush.horizontalGradient(listOf(NexaSurfaceDark, NexaSurfaceDark))
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bgBrush, RoundedCornerShape(14.dp))
            .border(
                width = 1.dp,
                color = if (enabled) NexaElectricBlue else NexaHairlineBorder,
                shape = RoundedCornerShape(14.dp)
            )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .clickable(enabled = enabled, onClick = onSave)
                .padding(horizontal = 10.dp)
                .testTag(saveTestTag)
        ) {
            Icon(
                imageVector = Icons.Default.Download,
                contentDescription = "Guardar $label",
                tint = if (enabled) NexaPureWhite else NexaIceGray.copy(alpha = 0.45f),
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = if (enabled) NexaPureWhite else NexaIceGray.copy(alpha = 0.45f)
            )
        }
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(26.dp)
                .background(if (enabled) NexaElectricBlue.copy(alpha = 0.5f) else NexaHairlineBorder)
        )
        IconButton(
            onClick = onShare,
            enabled = enabled,
            modifier = Modifier.testTag(shareTestTag)
        ) {
            Icon(
                imageVector = Icons.Default.Share,
                contentDescription = "Compartir $label",
                tint = if (enabled) NexaBrightCyan else NexaIceGray.copy(alpha = 0.35f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
