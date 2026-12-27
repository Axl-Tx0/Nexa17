package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.domain.model.VideoProject
import com.example.engine.sync.SyncValidator
import com.example.ui.components.NexaCard
import com.example.ui.components.NexaMetricChip
import com.example.ui.components.NexaPrimaryButton
import com.example.ui.components.NexaSecondaryButton
import com.example.ui.components.NexaTopBar
import com.example.ui.components.NexaVideoStage
import com.example.ui.components.NexaWaveformBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.WorkflowStepStrip
import com.example.ui.components.formatClock
import com.example.ui.components.rememberNexaDualPlayer
import com.example.ui.theme.NexaBrightCyan
import com.example.ui.theme.NexaElectricBlue
import com.example.ui.theme.NexaIceGray
import com.example.ui.theme.NexaPureWhite
import com.example.ui.theme.NexaSuccessGreen
import com.example.ui.theme.NexaSurfaceBorder
import com.example.ui.theme.NexaSurfaceElevated
import com.example.ui.theme.NexaVoidBlack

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

    LaunchedEffect(currentPosMs, isPlaying, isTestingTrim, resolvedEndMs) {
        if (isTestingTrim && isPlaying && resolvedEndMs > 0L && currentPosMs >= resolvedEndMs) {
            playerController.pause()
            isTestingTrim = false
        }
    }

    val hasAnyValidMedia = project.effectiveAudioUri != null

    Scaffold(
        containerColor = NexaVoidBlack,
        topBar = {
            NexaTopBar(
                title = "Importar audio o MP4",
                subtitle = project.name,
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
                .testTag("import_media_screen")
        ) {
            item {
                WorkflowStepStrip(currentStep = 1, onStepClick = {
                    playerController.pause()
                    onStepNavigate(it)
                })
            }

            // Clear guidance banner: either Audio OR MP4 (or both)
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = NexaElectricBlue.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, NexaElectricBlue.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Selecciona un archivo MP4 o un archivo de audio (MP3, WAV, M4A). Puedes importar solo uno de los dos o combinar ambos.",
                        style = MaterialTheme.typography.bodySmall,
                        color = NexaPureWhite,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            if (!hasAnyValidMedia && (project.rawLyrics.isNotBlank() || project.phrases.isNotEmpty())) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = NexaBrightCyan.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, NexaBrightCyan.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("import_cloud_relink_banner")
                    ) {
                        Text(
                            text = "Proyecto restaurado: tus letras, estilo y tiempos están guardados. Vuelve a seleccionar tu video MP4 o archivo de audio en este dispositivo para previsualizar y exportar.",
                            style = MaterialTheme.typography.bodySmall,
                            color = NexaPureWhite,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }

            // Option A: Video MP4
            item {
                NexaCard(highlighted = project.videoUri != null) {
                    SectionHeader(
                        title = "Opción A · Archivo de video (MP4)",
                        subtitle = if (project.audioUri != null) "Opcional: ya tienes un audio cargado"
                        else "Usa tu video con su audio original o combínalo con una canción"
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    if (project.videoUri != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = NexaSurfaceElevated,
                            border = BorderStroke(1.dp, NexaSuccessGreen.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = project.videoDisplayName ?: "Video MP4 cargado",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = NexaPureWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = buildString {
                                            if (project.videoWidth > 0 && project.videoHeight > 0) {
                                                append("${project.videoWidth}×${project.videoHeight} px · ")
                                            }
                                            append("Duración: ${formatClock(project.videoDurationMs)}")
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = NexaSuccessGreen
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        playerController.pause()
                                        onClearVideo()
                                    },
                                    modifier = Modifier.testTag("clear_video_button")
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Quitar video", tint = NexaIceGray)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        NexaPrimaryButton(
                            text = if (project.videoUri == null) "Galería MP4" else "Cambiar",
                            icon = Icons.Default.VideoLibrary,
                            onClick = {
                                galleryVideoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                )
                            },
                            testTagName = "import_video_gallery_button",
                            modifier = Modifier.weight(1f)
                        )
                        NexaSecondaryButton(
                            text = "Archivo MP4",
                            icon = Icons.Default.FolderOpen,
                            onClick = {
                                safVideoPicker.launch(arrayOf("video/mp4", "video/*"))
                            },
                            testTagName = "import_video_saf_button",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Option B: Audio MP3 / WAV / M4A
            item {
                NexaCard(highlighted = project.audioUri != null) {
                    SectionHeader(
                        title = "Opción B · Archivo de audio (MP3, WAV, M4A)",
                        subtitle = if (project.videoUri == null) {
                            "Funciona sin video: exportará tu canción en MP4 con fondo NEXA17"
                        } else {
                            "Reemplaza el audio del video o deja el sonido original"
                        }
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    if (project.videoUri != null) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            FilterChip(
                                selected = project.useOriginalAudio,
                                onClick = { onToggleUseOriginalAudio(true) },
                                label = { Text("Audio del MP4") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NexaElectricBlue.copy(alpha = 0.25f),
                                    selectedLabelColor = NexaPureWhite
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("use_original_audio_chip")
                            )
                            FilterChip(
                                selected = !project.useOriginalAudio,
                                onClick = { onToggleUseOriginalAudio(false) },
                                label = { Text("Audio externo") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NexaElectricBlue.copy(alpha = 0.25f),
                                    selectedLabelColor = NexaPureWhite
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("use_external_audio_chip")
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    if (project.audioUri != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = NexaSurfaceElevated,
                            border = BorderStroke(1.dp, NexaBrightCyan.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = project.audioDisplayName ?: "Audio seleccionado",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = NexaPureWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Duración: ${formatClock(project.audioDurationMs)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = NexaBrightCyan
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        playerController.pause()
                                        onClearAudio()
                                    },
                                    modifier = Modifier.testTag("clear_audio_button")
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Quitar audio", tint = NexaIceGray)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    if (project.videoUri == null || !project.useOriginalAudio) {
                        NexaPrimaryButton(
                            text = if (project.audioUri == null) "SELECCIONAR AUDIO (MP3 / WAV / M4A)" else "CAMBIAR AUDIO",
                            icon = Icons.Default.AudioFile,
                            onClick = {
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
                    }
                }
            }

            // Optional Background / Cover Image when using Audio without Video
            if (project.videoUri == null) {
                item {
                    NexaCard(highlighted = !project.backgroundImageUri.isNullOrBlank()) {
                        SectionHeader(
                            title = "Imagen de fondo / portada (Opcional)",
                            subtitle = "Agrega una foto o portada para mostrar detrás de tus letras al usar audio"
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        if (!project.backgroundImageUri.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = NexaSurfaceElevated,
                                border = BorderStroke(1.dp, NexaBrightCyan.copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 10.dp, top = 8.dp, bottom = 8.dp, end = 4.dp)
                                ) {
                                    AsyncImage(
                                        model = Uri.parse(project.backgroundImageUri),
                                        contentDescription = "Miniatura de imagen de fondo",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = project.backgroundImageDisplayName ?: "Imagen de fondo",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = NexaPureWhite,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Se exportará como fondo del MP4",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = NexaBrightCyan
                                        )
                                    }
                                    IconButton(
                                        onClick = onClearBackgroundImage,
                                        modifier = Modifier.testTag("clear_background_image_button")
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = "Quitar imagen", tint = NexaIceGray)
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            NexaSecondaryButton(
                                text = if (project.backgroundImageUri == null) "Galería" else "Cambiar foto",
                                icon = Icons.Default.Image,
                                onClick = {
                                    galleryImagePicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                testTagName = "import_bg_image_gallery_button",
                                modifier = Modifier.weight(1f)
                            )
                            NexaSecondaryButton(
                                text = "Archivo imagen",
                                icon = Icons.Default.FolderOpen,
                                onClick = {
                                    safImagePicker.launch(arrayOf("image/*"))
                                },
                                testTagName = "import_bg_image_saf_button",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            if (isProbing) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(horizontal = 8.dp)
                    ) {
                        CircularProgressIndicator(color = NexaBrightCyan, strokeWidth = 2.dp)
                        Text(
                            text = "Analizando metadatos del archivo...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = NexaIceGray
                        )
                    }
                }
            }

            // Live Material Preview Player (works for MP4-only, Audio-only, Audio + Image, OR MP4 + Audio!)
            if (hasAnyValidMedia) {
                item {
                    NexaCard {
                        SectionHeader(
                            title = "Vista previa del material",
                            subtitle = when {
                                project.videoUri == null && !project.backgroundImageUri.isNullOrBlank() ->
                                    "Audio + imagen de fondo · Listo para letras y exportación MP4"
                                project.videoUri == null ->
                                    "Modo solo audio · Se generará video MP4 con fondo oscuro NEXA17"
                                project.useOriginalAudio -> "Reproduciendo video MP4 con audio original"
                                else -> "Video MP4 + pista de audio externa sincronizados"
                            }
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxWidth()
                        ) {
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
                                modifier = Modifier
                                    .widthIn(max = 260.dp)
                                    .fillMaxWidth()
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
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
                                    tint = NexaBrightCyan
                                )
                            }
                            Text(
                                text = formatClock(currentPosMs),
                                style = MaterialTheme.typography.labelMedium,
                                color = NexaPureWhite
                            )
                            Slider(
                                value = if (safeDurationMs > 0L) (currentPosMs.toFloat() / safeDurationMs.toFloat()).coerceIn(0f, 1f) else 0f,
                                onValueChange = { frac ->
                                    isTestingTrim = false
                                    if (safeDurationMs > 0L) {
                                        playerController.seekTo((frac * safeDurationMs).toLong())
                                    }
                                },
                                colors = SliderDefaults.colors(
                                    thumbColor = NexaBrightCyan,
                                    activeTrackColor = NexaElectricBlue,
                                    inactiveTrackColor = NexaSurfaceBorder
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = formatClock(safeDurationMs),
                                style = MaterialTheme.typography.labelMedium,
                                color = NexaIceGray
                            )
                        }

                        // Video / Audio Trim Section (Start & End Range)
                        if (safeDurationMs > 1000L) {
                            Spacer(modifier = Modifier.height(14.dp))
                            HorizontalDivider(color = NexaSurfaceBorder.copy(alpha = 0.7f))
                            Spacer(modifier = Modifier.height(14.dp))

                            var trimSliderRange by remember(resolvedStartMs, resolvedEndMs, safeDurationMs) {
                                mutableStateOf(
                                    resolvedStartMs.toFloat()..resolvedEndMs.coerceAtLeast(resolvedStartMs + 500L).coerceAtMost(safeDurationMs).toFloat()
                                )
                            }
                            val activeStartMs = trimSliderRange.start.toLong()
                            val activeEndMs = trimSliderRange.endInclusive.toLong()
                            val activeSpanMs = (activeEndMs - activeStartMs).coerceAtLeast(0L)

                            SectionHeader(
                                title = "Recortar inicio y fin",
                                subtitle = if (project.isTrimmed) {
                                    "Recorte activo · Se aplicará en sincronización, vista previa y MP4 final"
                                } else {
                                    "Elige exactamente dónde empieza y dónde termina tu video/audio"
                                },
                                trailing = if (project.isTrimmed) {
                                    {
                                        IconButton(
                                            onClick = {
                                                isTestingTrim = false
                                                onResetTrimRange()
                                            },
                                            modifier = Modifier.testTag("trim_reset_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.RestartAlt,
                                                contentDescription = "Restablecer recorte",
                                                tint = NexaBrightCyan
                                            )
                                        }
                                    }
                                } else null
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                NexaMetricChip(
                                    label = "INICIO",
                                    value = SyncValidator.formatMs(activeStartMs),
                                    modifier = Modifier.weight(1f)
                                )
                                NexaMetricChip(
                                    label = "FIN",
                                    value = SyncValidator.formatMs(activeEndMs),
                                    modifier = Modifier.weight(1f)
                                )
                                NexaMetricChip(
                                    label = "DURACIÓN",
                                    value = formatClock(activeSpanMs),
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            NexaWaveformBar(
                                peaks = waveformPeaks,
                                durationMs = safeDurationMs,
                                currentPosMs = currentPosMs,
                                trimStartMs = activeStartMs,
                                trimEndMs = activeEndMs,
                                onSeekTo = { seekMs ->
                                    isTestingTrim = false
                                    playerController.seekTo(seekMs)
                                },
                                modifier = Modifier.testTag("import_waveform_bar")
                            )

                            if (project.phrases.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Tus ${project.phrases.size} frases sincronizadas se reajustan automáticamente al mover el recorte.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NexaBrightCyan
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            RangeSlider(
                                value = trimSliderRange,
                                onValueChange = { newRange ->
                                    isTestingTrim = false
                                    val minGap = 500f
                                    val clampedStart = newRange.start.coerceIn(0f, (safeDurationMs.toFloat() - minGap).coerceAtLeast(0f))
                                    val clampedEnd = newRange.endInclusive.coerceIn(clampedStart + minGap, safeDurationMs.toFloat())
                                    val movedStart = kotlin.math.abs(clampedStart - trimSliderRange.start) > kotlin.math.abs(clampedEnd - trimSliderRange.endInclusive)
                                    trimSliderRange = clampedStart..clampedEnd
                                    playerController.seekTo(if (movedStart) clampedStart.toLong() else clampedEnd.toLong())
                                },
                                valueRange = 0f..safeDurationMs.toFloat(),
                                onValueChangeFinished = {
                                    onUpdateTrimRange(trimSliderRange.start.toLong(), trimSliderRange.endInclusive.toLong())
                                },
                                colors = SliderDefaults.colors(
                                    thumbColor = NexaBrightCyan,
                                    activeTrackColor = NexaBrightCyan,
                                    inactiveTrackColor = NexaSurfaceBorder
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("trim_range_slider")
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        isTestingTrim = false
                                        val newStart = currentPosMs.coerceIn(0L, (activeEndMs - 500L).coerceAtLeast(0L))
                                        onUpdateTrimRange(newStart, activeEndMs)
                                    },
                                    border = BorderStroke(1.dp, NexaSurfaceBorder),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("trim_set_start_here_button")
                                ) {
                                    Icon(Icons.Default.ContentCut, contentDescription = null, tint = NexaBrightCyan, modifier = Modifier.size(16.dp))
                                    Text(" Inicio aquí", style = MaterialTheme.typography.labelMedium, color = NexaPureWhite)
                                }
                                OutlinedButton(
                                    onClick = {
                                        isTestingTrim = false
                                        val newEnd = currentPosMs.coerceIn((activeStartMs + 500L).coerceAtMost(safeDurationMs), safeDurationMs)
                                        onUpdateTrimRange(activeStartMs, newEnd)
                                    },
                                    border = BorderStroke(1.dp, NexaSurfaceBorder),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("trim_set_end_here_button")
                                ) {
                                    Icon(Icons.Default.ContentCut, contentDescription = null, tint = NexaBrightCyan, modifier = Modifier.size(16.dp))
                                    Text(" Fin aquí", style = MaterialTheme.typography.labelMedium, color = NexaPureWhite)
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            NexaSecondaryButton(
                                text = if (isTestingTrim && isPlaying) "Detener prueba de recorte" else "Probar fragmento recortado",
                                icon = if (isTestingTrim && isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                onClick = {
                                    if (isTestingTrim && isPlaying) {
                                        playerController.pause()
                                        isTestingTrim = false
                                    } else {
                                        playerController.seekTo(activeStartMs)
                                        isTestingTrim = true
                                        playerController.play()
                                    }
                                },
                                testTagName = "trim_preview_button",
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            item {
                NexaPrimaryButton(
                    text = "CONTINUAR AL EDITOR DE LETRAS",
                    icon = Icons.AutoMirrored.Filled.ArrowForward,
                    enabled = hasAnyValidMedia,
                    onClick = {
                        playerController.pause()
                        onContinueToLyrics()
                    },
                    testTagName = "import_continue_lyrics_button",
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
