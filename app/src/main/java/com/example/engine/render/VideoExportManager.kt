package com.example.engine.render

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import com.example.domain.model.VideoFitMode
import com.example.domain.model.VideoProject
import com.example.domain.model.dimensionsFor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

private const val TAG = "VideoExportManager"

sealed interface ExportUiState {
    data object Idle : ExportUiState
    data class Exporting(
        val progressPercent: Int,
        val statusText: String,
        val elapsedMs: Long
    ) : ExportUiState
    data class Completed(
        val outputFilePath: String,
        val fileSizeBytes: Long,
        val durationMs: Long,
        val width: Int,
        val height: Int,
        val savedToGalleryUri: String? = null
    ) : ExportUiState
    data class Error(val message: String) : ExportUiState
    data object Cancelled : ExportUiState
}

object VideoLoopPlanner {
    private const val MAX_LOOP_SEGMENTS = 120
    private const val MIN_TAIL_SEGMENT_MS = 120L

    /**
     * Plans sequential (startMs, endMs) clip windows of a video of [videoDurationMs] so that
     * the concatenated visual stream covers [targetDurationMs] seamlessly.
     */
    fun planLoopSegments(
        videoDurationMs: Long,
        targetDurationMs: Long
    ): List<Pair<Long, Long>> {
        if (videoDurationMs <= 0L || targetDurationMs <= 0L) return emptyList()
        if (targetDurationMs <= videoDurationMs + 150L) {
            return listOf(0L to minOf(targetDurationMs, videoDurationMs))
        }
        val segments = mutableListOf<Pair<Long, Long>>()
        var remaining = targetDurationMs
        while (remaining > 0L && segments.size < MAX_LOOP_SEGMENTS) {
            if (remaining >= videoDurationMs) {
                segments.add(0L to videoDurationMs)
                remaining -= videoDurationMs
            } else if (remaining >= MIN_TAIL_SEGMENT_MS || segments.isEmpty()) {
                segments.add(0L to remaining)
                remaining = 0L
            } else {
                break
            }
        }
        return segments
    }
}

@OptIn(UnstableApi::class)
class VideoExportManager(private val context: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val _exportState = MutableStateFlow<ExportUiState>(ExportUiState.Idle)
    val exportState: StateFlow<ExportUiState> = _exportState.asStateFlow()

    private var activeTransformer: Transformer? = null
    private var activeOutputFile: File? = null
    private var activeBackdropFile: File? = null
    private var progressRunnable: Runnable? = null
    private var exportStartTimeMs: Long = 0L

    private var lastNotifiedPercent: Int = -1

    fun startExport(
        project: VideoProject,
        showWatermark: Boolean = false,
        protectedExportPaths: Set<String> = emptySet(),
        onCompletedFile: (String) -> Unit
    ) {
        val videoUriString = project.videoUri
        val audioUriString = project.audioUri
        val hasVideo = !videoUriString.isNullOrBlank()
        val hasAudioOnly = !hasVideo && !audioUriString.isNullOrBlank()

        if (!hasVideo && !hasAudioOnly) {
            _exportState.value = ExportUiState.Error("Importa un video MP4 o un archivo de audio (MP3, WAV, M4A) antes de exportar.")
            return
        }

        mainHandler.post {
            cancelInternal(resetToIdle = false)

            val (targetWidth, targetHeight) = project.aspectRatio.dimensionsFor(project.exportQuality)
            val exportsDir = File(context.filesDir, "exports").apply { if (!exists()) mkdirs() }
            val safeName = project.name.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(24).ifBlank { "nexa17" }
            val outputFile = File(exportsDir, "${safeName}_${project.exportQuality.shortDimension}p_${System.currentTimeMillis()}.mp4")
            activeOutputFile = outputFile
            exportStartTimeMs = System.currentTimeMillis()
            lastNotifiedPercent = -1

            val initialStatus = "Inicializando codificador H.264 / AAC (${targetWidth}×${targetHeight})..."
            _exportState.value = ExportUiState.Exporting(
                progressPercent = 0,
                statusText = initialStatus,
                elapsedMs = 0L
            )
            ExportForegroundService.startOrUpdate(context, 0, initialStatus)

            try {
                val encoderFactory = DefaultEncoderFactory.Builder(context)
                    .setRequestedVideoEncoderSettings(
                        VideoEncoderSettings.Builder()
                            .setBitrate(project.exportQuality.videoBitrateBps)
                            .build()
                    )
                    .build()

                val listener = object : Transformer.Listener {
                    override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                        stopProgressPolling()
                        activeTransformer = null
                        activeBackdropFile?.delete()
                        activeBackdropFile = null
                        val sizeBytes = outputFile.length()
                        pruneOldExports(
                            exportsDir = exportsDir,
                            keepMaxFiles = 5,
                            excludeFiles = protectedExportPaths + outputFile.absolutePath
                        )
                        ExportForegroundService.notifyCompleted(context, outputFile.name)
                        _exportState.value = ExportUiState.Completed(
                            outputFilePath = outputFile.absolutePath,
                            fileSizeBytes = sizeBytes,
                            durationMs = exportResult.durationMs.takeIf { it > 0L }
                                ?: project.effectiveDurationMs,
                            width = targetWidth,
                            height = targetHeight
                        )
                        onCompletedFile(outputFile.absolutePath)
                    }

                    override fun onError(
                        composition: Composition,
                        exportResult: ExportResult,
                        exportException: ExportException
                    ) {
                        stopProgressPolling()
                        activeTransformer = null
                        outputFile.delete()
                        activeBackdropFile?.delete()
                        activeBackdropFile = null
                        ExportForegroundService.stop(context)
                        Log.e(TAG, "MP4 export failed", exportException)
                        _exportState.value = ExportUiState.Error(
                            "Error al exportar MP4 (${exportException.errorCodeName}): ${exportException.localizedMessage ?: "verifica el formato del archivo de origen."}"
                        )
                    }
                }

                val transformer = Transformer.Builder(context)
                    .setVideoMimeType(MimeTypes.VIDEO_H264)
                    .setAudioMimeType(MimeTypes.AUDIO_AAC)
                    .setEncoderFactory(encoderFactory)
                    .addListener(listener)
                    .build()

                val trimStart = project.resolvedTrimStartMs
                val trimEnd = project.resolvedTrimEndMs
                val shouldClip = project.isTrimmed && trimEnd > trimStart

                val cutoutBlurBitmap = if (hasVideo && project.videoFitMode == VideoFitMode.FIT_BLUR_BACKDROP) {
                    val sampleTime = if (shouldClip) trimStart + 500L else (project.videoDurationMs / 6L).coerceAtLeast(300L)
                    VideoBackdropBlurHelper.createCutoutBlurredOverlayBitmap(
                        context = context,
                        videoUri = Uri.parse(videoUriString!!),
                        sampleTimeMs = sampleTime,
                        targetWidth = targetWidth,
                        targetHeight = targetHeight,
                        sourceVideoWidth = project.videoWidth,
                        sourceVideoHeight = project.videoHeight
                    )
                } else {
                    null
                }

                val presentationMode = if (cutoutBlurBitmap != null) {
                    Presentation.LAYOUT_SCALE_TO_FIT
                } else {
                    Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP
                }

                val presentation = Presentation.createForWidthAndHeight(
                    targetWidth,
                    targetHeight,
                    presentationMode
                )

                val videoEffects = buildList {
                    add(presentation)
                    val useInvertedDiff = project.subtitleStyle.isInvertedBoldActive && project.phrases.isNotEmpty()
                    if (useInvertedDiff) {
                        if (cutoutBlurBitmap != null) {
                            add(OverlayEffect(listOf(StaticBackdropOverlay(cutoutBlurBitmap))))
                        }
                        add(
                            DifferenceBlendGlEffect(
                                context = context,
                                phrases = project.phrases,
                                style = project.subtitleStyle,
                                targetWidth = targetWidth,
                                targetHeight = targetHeight
                            )
                        )
                        if (showWatermark) {
                            add(
                                OverlayEffect(
                                    listOf(
                                        LyricBitmapOverlay(
                                            context = context,
                                            phrases = emptyList(),
                                            style = project.subtitleStyle,
                                            frameWidth = targetWidth,
                                            frameHeight = targetHeight,
                                            showWatermark = true,
                                            watermarkOnly = true
                                        )
                                    )
                                )
                            )
                        }
                    } else {
                        val overlays = buildList {
                            if (cutoutBlurBitmap != null) {
                                add(StaticBackdropOverlay(cutoutBlurBitmap))
                            }
                            if (project.phrases.isNotEmpty() || showWatermark) {
                                add(
                                    LyricBitmapOverlay(
                                        context = context,
                                        phrases = project.phrases,
                                        style = project.subtitleStyle,
                                        frameWidth = targetWidth,
                                        frameHeight = targetHeight,
                                        showWatermark = showWatermark
                                    )
                                )
                            }
                        }
                        if (overlays.isNotEmpty()) {
                            add(OverlayEffect(overlays))
                        }
                    }
                }

                val hasCustomAudioMix = kotlin.math.abs(project.audioVolumePercent - 1.0f) > 0.01f ||
                    project.audioFadeInMs > 0L ||
                    project.audioFadeOutMs > 0L

                fun buildAudioProcessorsFor(durationMs: Long): List<androidx.media3.common.audio.AudioProcessor> {
                    if (!hasCustomAudioMix) return emptyList()
                    return listOf(
                        AudioFadeAndGainProcessor(
                            gain = project.audioVolumePercent,
                            fadeInMs = project.audioFadeInMs,
                            fadeOutMs = project.audioFadeOutMs,
                            totalDurationMs = durationMs
                        )
                    )
                }

                val videoOnlyEffects = Effects(emptyList(), videoEffects)
                activeTransformer = transformer

                fun buildClippedMediaItem(uri: Uri): MediaItem {
                    val builder = MediaItem.Builder().setUri(uri)
                    if (shouldClip) {
                        builder.setClippingConfiguration(
                            MediaItem.ClippingConfiguration.Builder()
                                .setStartPositionMs(trimStart)
                                .setEndPositionMs(trimEnd)
                                .build()
                        )
                    }
                    return builder.build()
                }

                if (hasAudioOnly) {
                    // Audio-only project -> use user's background image if selected, else NEXA17 dark backdrop
                    val backdropDurationMs = project.effectiveDurationMs
                        .takeIf { it > 0L }
                        ?: (project.phrases.maxOfOrNull { it.endMs } ?: 30_000L)
                    val backdropFile = project.backgroundImageUri
                        ?.takeIf { it.isNotBlank() }
                        ?.let { imgUri ->
                            createUserImageBackdropPng(Uri.parse(imgUri), targetWidth, targetHeight)
                        }
                        ?: createStudioBackdropPng(targetWidth, targetHeight)
                    activeBackdropFile = backdropFile

                    val imageMediaItem = MediaItem.Builder()
                        .setUri(Uri.fromFile(backdropFile))
                        .setImageDurationMs(backdropDurationMs)
                        .build()
                    val editedBackdrop = EditedMediaItem.Builder(imageMediaItem)
                        .setFrameRate(30)
                        .setEffects(videoOnlyEffects)
                        .build()
                    val videoSequence = EditedMediaItemSequence.Builder(listOf(editedBackdrop)).build()

                    val audioMediaItem = buildClippedMediaItem(Uri.parse(audioUriString!!))
                    val audioOnlyEffects = Effects(buildAudioProcessorsFor(backdropDurationMs), emptyList())
                    val editedAudio = EditedMediaItem.Builder(audioMediaItem)
                        .setRemoveVideo(true)
                        .setEffects(audioOnlyEffects)
                        .build()
                    val audioSequence = EditedMediaItemSequence.Builder(listOf(editedAudio)).build()

                    val composition = Composition.Builder(listOf(videoSequence, audioSequence)).build()
                    transformer.start(composition, outputFile.absolutePath)
                } else if (!project.useOriginalAudio && !audioUriString.isNullOrBlank()) {
                    // Video + external MP3/WAV/M4A song (auto-loops shorter videos to cover full song duration)
                    val videoUri = Uri.parse(videoUriString!!)
                    val targetAudioDurationMs = when {
                        shouldClip -> (trimEnd - trimStart).coerceAtLeast(500L)
                        project.audioDurationMs > 0L -> project.audioDurationMs
                        else -> project.effectiveDurationMs
                    }
                    val videoDurationMs = project.videoDurationMs
                    val loopSegments = if (videoDurationMs > 0L && targetAudioDurationMs > 0L) {
                        VideoLoopPlanner.planLoopSegments(
                            videoDurationMs = videoDurationMs,
                            targetDurationMs = targetAudioDurationMs
                        )
                    } else {
                        emptyList()
                    }

                    val editedVideoItems = if (loopSegments.isNotEmpty()) {
                        loopSegments.map { (segStart, segEnd) ->
                            val itemBuilder = MediaItem.Builder().setUri(videoUri)
                            if (segStart > 0L || segEnd < videoDurationMs) {
                                itemBuilder.setClippingConfiguration(
                                    MediaItem.ClippingConfiguration.Builder()
                                        .setStartPositionMs(segStart)
                                        .setEndPositionMs(segEnd)
                                        .build()
                                )
                            }
                            EditedMediaItem.Builder(itemBuilder.build())
                                .setRemoveAudio(true)
                                .setEffects(videoOnlyEffects)
                                .build()
                        }
                    } else {
                        val videoMediaItem = buildClippedMediaItem(videoUri)
                        listOf(
                            EditedMediaItem.Builder(videoMediaItem)
                                .setRemoveAudio(true)
                                .setEffects(videoOnlyEffects)
                                .build()
                        )
                    }

                    val videoSequence = EditedMediaItemSequence.Builder(editedVideoItems).build()

                    val audioMediaItem = buildClippedMediaItem(Uri.parse(audioUriString))
                    val audioOnlyEffects = Effects(buildAudioProcessorsFor(targetAudioDurationMs), emptyList())
                    val editedAudio = EditedMediaItem.Builder(audioMediaItem)
                        .setRemoveVideo(true)
                        .setEffects(audioOnlyEffects)
                        .build()
                    val audioSequence = EditedMediaItemSequence.Builder(listOf(editedAudio)).build()

                    val composition = Composition.Builder(listOf(videoSequence, audioSequence)).build()
                    transformer.start(composition, outputFile.absolutePath)
                } else {
                    val videoMediaItem = buildClippedMediaItem(Uri.parse(videoUriString!!))
                    val combinedEffects = Effects(
                        buildAudioProcessorsFor(project.effectiveDurationMs),
                        videoEffects
                    )
                    val editedItem = EditedMediaItem.Builder(videoMediaItem)
                        .setEffects(combinedEffects)
                        .build()
                    transformer.start(editedItem, outputFile.absolutePath)
                }

                startProgressPolling(transformer, targetWidth, targetHeight)
            } catch (e: Exception) {
                stopProgressPolling()
                activeTransformer = null
                outputFile.delete()
                activeBackdropFile?.delete()
                activeBackdropFile = null
                ExportForegroundService.stop(context)
                Log.e(TAG, "Failed to start export", e)
                _exportState.value = ExportUiState.Error(
                    e.localizedMessage ?: "No se pudo iniciar la exportación de video."
                )
            }
        }
    }

    private fun createUserImageBackdropPng(imageUri: Uri, targetWidth: Int, targetHeight: Int): File {
        val sourceBitmap = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
            val source = android.graphics.ImageDecoder.createSource(context.contentResolver, imageUri)
            android.graphics.ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE
                val srcW = info.size.width.coerceAtLeast(1)
                val srcH = info.size.height.coerceAtLeast(1)
                val maxDim = maxOf(targetWidth, targetHeight)
                if (maxOf(srcW, srcH) > maxDim * 2) {
                    val scale = (maxDim.toFloat() / maxOf(srcW, srcH).toFloat()).coerceAtLeast(0.1f)
                    decoder.setTargetSize(
                        (srcW * scale).toInt().coerceAtLeast(2),
                        (srcH * scale).toInt().coerceAtLeast(2)
                    )
                }
            }
        } else {
            context.contentResolver.openInputStream(imageUri)?.use { input ->
                android.graphics.BitmapFactory.decodeStream(input)
            }
        } ?: return createStudioBackdropPng(targetWidth, targetHeight)

        val outBitmap = android.graphics.Bitmap.createBitmap(
            targetWidth,
            targetHeight,
            android.graphics.Bitmap.Config.ARGB_8888
        )
        val canvas = android.graphics.Canvas(outBitmap)
        canvas.drawColor(android.graphics.Color.BLACK)

        // Center-crop scale to fill target export dimensions cleanly
        val scale = maxOf(
            targetWidth.toFloat() / sourceBitmap.width.toFloat(),
            targetHeight.toFloat() / sourceBitmap.height.toFloat()
        )
        val drawnW = sourceBitmap.width * scale
        val drawnH = sourceBitmap.height * scale
        val left = (targetWidth - drawnW) / 2f
        val top = (targetHeight - drawnH) / 2f
        val dstRect = android.graphics.RectF(left, top, left + drawnW, top + drawnH)
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG or android.graphics.Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(sourceBitmap, null, dstRect, paint)

        // Matching readability scrim so exported MP4 matches live PreviewScreen 1-to-1
        canvas.drawColor(android.graphics.Color.argb(72, 0, 0, 0))

        val file = File(context.cacheDir, "nexa_user_backdrop_${targetWidth}x${targetHeight}_${System.currentTimeMillis()}.png")
        file.outputStream().use { out ->
            outBitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 95, out)
        }
        sourceBitmap.recycle()
        outBitmap.recycle()
        return file
    }

    private fun createStudioBackdropPng(width: Int, height: Int): File {
        val file = File(context.cacheDir, "nexa_backdrop_${width}x${height}_${System.currentTimeMillis()}.png")
        val bitmap = android.graphics.Bitmap.createBitmap(width, height, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bitmap)
        val bgPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        val radius = maxOf(width, height) * 0.72f
        bgPaint.shader = android.graphics.RadialGradient(
            width * 0.5f,
            height * 0.42f,
            radius,
            intArrayOf(0xFF0A244D.toInt(), 0xFF050B16.toInt(), 0xFF020408.toInt()),
            floatArrayOf(0f, 0.55f, 1f),
            android.graphics.Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)
        file.outputStream().use { out ->
            bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 95, out)
        }
        bitmap.recycle()
        return file
    }

    fun cancelExport() {
        mainHandler.post {
            cancelInternal(resetToIdle = false)
            _exportState.value = ExportUiState.Cancelled
        }
    }

    fun markSavedToGallery(galleryUri: String) {
        val current = _exportState.value
        if (current is ExportUiState.Completed) {
            _exportState.value = current.copy(savedToGalleryUri = galleryUri)
        }
    }

    fun restoreCompletedExport(
        filePath: String?,
        fallbackDurationMs: Long,
        width: Int,
        height: Int
    ) {
        mainHandler.post {
            if (activeTransformer != null) return@post
            val file = filePath?.takeIf { it.isNotBlank() }?.let { File(it) }
            if (file != null && file.exists() && file.length() > 0L) {
                val realDur = runCatching {
                    val mmr = android.media.MediaMetadataRetriever()
                    try {
                        mmr.setDataSource(file.absolutePath)
                        mmr.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)
                            ?.toLongOrNull()
                    } finally {
                        runCatching { mmr.release() }
                    }
                }.getOrNull() ?: fallbackDurationMs
                _exportState.value = ExportUiState.Completed(
                    outputFilePath = file.absolutePath,
                    fileSizeBytes = file.length(),
                    durationMs = realDur.coerceAtLeast(0L),
                    width = width,
                    height = height
                )
            } else {
                _exportState.value = ExportUiState.Idle
            }
        }
    }

    fun resetState() {
        mainHandler.post {
            if (activeTransformer == null) {
                _exportState.value = ExportUiState.Idle
            }
        }
    }

    private fun cancelInternal(resetToIdle: Boolean) {
        stopProgressPolling()
        runCatching { activeTransformer?.cancel() }
        activeTransformer = null
        activeOutputFile?.let { file ->
            if (_exportState.value is ExportUiState.Exporting) {
                file.delete()
            }
        }
        ExportForegroundService.stop(context)
        if (resetToIdle) {
            _exportState.value = ExportUiState.Idle
        }
    }

    private fun startProgressPolling(transformer: Transformer, width: Int, height: Int) {
        val holder = ProgressHolder()
        val runnable = object : Runnable {
            override fun run() {
                val active = activeTransformer ?: return
                val state = active.getProgress(holder)
                val elapsed = System.currentTimeMillis() - exportStartTimeMs
                when (state) {
                    Transformer.PROGRESS_STATE_AVAILABLE -> {
                        val pct = holder.progress.coerceIn(0, 99)
                        val statusMsg = "Renderizando H.264/AAC ${width}×${height} · $pct%"
                        _exportState.value = ExportUiState.Exporting(
                            progressPercent = pct,
                            statusText = statusMsg,
                            elapsedMs = elapsed
                        )
                        if (lastNotifiedPercent < 0 || pct - lastNotifiedPercent >= 5) {
                            lastNotifiedPercent = pct
                            ExportForegroundService.startOrUpdate(context, pct, statusMsg)
                        }
                        mainHandler.postDelayed(this, 150L)
                    }
                    Transformer.PROGRESS_STATE_WAITING_FOR_AVAILABILITY -> {
                        _exportState.value = ExportUiState.Exporting(
                            progressPercent = 0,
                            statusText = "Preparando pistas de video, audio y subtítulos...",
                            elapsedMs = elapsed
                        )
                        mainHandler.postDelayed(this, 150L)
                    }
                    else -> {
                        // Completed or stopped
                    }
                }
            }
        }
        progressRunnable = runnable
        mainHandler.postDelayed(runnable, 150L)
    }

    private fun stopProgressPolling() {
        progressRunnable?.let { mainHandler.removeCallbacks(it) }
        progressRunnable = null
    }

    companion object {
        /**
         * Keeps the most recent [keepMaxFiles] exported MP4 files in [exportsDir] and removes
         * older ones so internal app storage does not fill up across repeated renders.
         */
        fun pruneOldExports(
            exportsDir: File,
            keepMaxFiles: Int = 5,
            excludeFile: File? = null,
            excludeFiles: Set<String> = emptySet()
        ): Int {
            if (!exportsDir.exists() || !exportsDir.isDirectory) return 0
            val mp4Files = exportsDir.listFiles()
                ?.filter { it.isFile && it.extension.equals("mp4", ignoreCase = true) }
                ?.sortedByDescending { it.lastModified() }
                ?: return 0
            if (mp4Files.size <= keepMaxFiles) return 0
            val protectedSet = HashSet<String>(excludeFiles).apply {
                if (excludeFile != null) add(excludeFile.absolutePath)
            }
            var deleted = 0
            mp4Files.drop(keepMaxFiles).forEach { file ->
                if (file.absolutePath !in protectedSet) {
                    if (file.delete()) deleted++
                }
            }
            return deleted
        }
    }
}
