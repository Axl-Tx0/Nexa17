package com.example.ui.components

import android.annotation.SuppressLint
import android.media.audiofx.LoudnessEnhancer
import android.net.Uri
import android.view.LayoutInflater
import android.view.TextureView
import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.asImageBitmap
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.domain.model.AspectRatioFormat
import com.example.domain.model.LyricPhrase
import com.example.domain.model.SubtitleStyle
import com.example.domain.model.VideoFitMode
import com.example.engine.render.LyricFrameRenderer
import com.example.engine.render.VideoBackdropBlurHelper
import com.example.ui.theme.NexaIceGray
import com.example.ui.theme.NexaSurfaceBorder
import com.example.ui.theme.NexaVoidBlack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.log10
import kotlin.math.roundToInt

/**
 * Real-time WYSIWYG lyric canvas overlay using the exact same LyricFrameRenderer
 * that Media3 Transformer uses to burn subtitles into the exported MP4.
 */
@Composable
fun LyricOverlayCanvas(
    currentTimeMs: Long,
    phrases: List<LyricPhrase>,
    style: SubtitleStyle,
    modifier: Modifier = Modifier,
    demoFallbackText: String? = null,
    demoFallbackSpanish: String? = null,
    effectTimeMs: Long? = null,
    showWatermark: Boolean = false
) {
    val context = LocalContext.current
    val renderer = remember(context) { LyricFrameRenderer(context) }

    DisposableEffect(renderer) {
        onDispose {
            renderer.release()
        }
    }

    // Continuous ~30fps effect clock so animated effects (Flame, Glitch, Lightning, Chrome, Neon, Wave) stay alive when paused
    var liveEffectClockMs by remember { mutableLongStateOf(currentTimeMs) }
    LaunchedEffect(style.hasContinuousVisualEffect, effectTimeMs == null) {
        if (style.hasContinuousVisualEffect && effectTimeMs == null) {
            val startFrame = withFrameMillis { it }
            var lastEmitFrame = startFrame
            val baseOffset = currentTimeMs
            while (true) {
                val frameMs = withFrameMillis { it }
                if (frameMs - lastEmitFrame >= 30L) {
                    lastEmitFrame = frameMs
                    liveEffectClockMs = baseOffset + (frameMs - startFrame)
                }
            }
        }
    }

    val resolvedEffectTimeMs = when {
        effectTimeMs != null -> effectTimeMs
        style.hasContinuousVisualEffect -> liveEffectClockMs
        else -> currentTimeMs
    }

    Canvas(modifier = modifier) {
        drawIntoCanvas { canvas ->
            renderer.drawFrame(
                canvas = canvas.nativeCanvas,
                width = size.width,
                height = size.height,
                timeMs = currentTimeMs,
                phrases = phrases,
                style = style,
                demoFallbackText = demoFallbackText,
                demoFallbackSpanish = demoFallbackSpanish,
                effectTimeMs = resolvedEffectTimeMs,
                showWatermark = showWatermark
            )
        }
    }
}

/**
 * Dual-aware Media3 ExoPlayer controller that plays the imported video AND seamlessly
 * synchronizes an external MP3/WAV/M4A song track when useOriginalAudio == false.
 */
class NexaDualPlayerController(
    val videoPlayer: ExoPlayer,
    val externalAudioPlayer: ExoPlayer
) {
    var hasExternalAudio: Boolean = false
    private var baseMasterVolume: Float = 1.0f
    private var currentFadeMultiplier: Float = 1.0f
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var enhancerSessionId: Int = 0

    private fun wrapVideoPosition(masterPosMs: Long): Long {
        val safe = masterPosMs.coerceAtLeast(0L)
        val vDur = videoPlayer.duration
        return if (hasExternalAudio && vDur > 250L) {
            safe % vDur
        } else {
            safe
        }
    }

    fun play() {
        val hasVideoTrack = videoPlayer.mediaItemCount > 0
        if (hasExternalAudio) {
            if (externalAudioPlayer.playbackState == Player.STATE_ENDED) {
                externalAudioPlayer.seekTo(0L)
                if (hasVideoTrack) {
                    videoPlayer.seekTo(0L)
                }
            } else if (hasVideoTrack) {
                val targetVideoPos = wrapVideoPosition(externalAudioPlayer.currentPosition)
                val drift = kotlin.math.abs(videoPlayer.currentPosition - targetVideoPos)
                if (drift > 180L) {
                    videoPlayer.seekTo(targetVideoPos)
                }
            }
            if (hasVideoTrack) {
                videoPlayer.play()
            }
            externalAudioPlayer.play()
        } else if (hasVideoTrack) {
            if (videoPlayer.playbackState == Player.STATE_ENDED) {
                videoPlayer.seekTo(0L)
            }
            videoPlayer.play()
        }
        refreshAudioMix()
    }

    fun pause() {
        videoPlayer.pause()
        externalAudioPlayer.pause()
    }

    fun restartFromBeginning(autoPlay: Boolean = false) {
        pause()
        seekTo(0L)
        if (autoPlay) {
            play()
        }
    }

    fun togglePlayPause() {
        if (isPlaying()) {
            pause()
        } else {
            play()
        }
    }

    fun seekTo(positionMs: Long) {
        val safe = positionMs.coerceAtLeast(0L)
        if (hasExternalAudio) {
            externalAudioPlayer.seekTo(safe)
            if (videoPlayer.mediaItemCount > 0) {
                videoPlayer.seekTo(wrapVideoPosition(safe))
            }
        } else if (videoPlayer.mediaItemCount > 0) {
            videoPlayer.seekTo(safe)
        }
    }

    fun currentPositionMs(): Long {
        return if (hasExternalAudio) {
            externalAudioPlayer.currentPosition.coerceAtLeast(0L)
        } else {
            videoPlayer.currentPosition.coerceAtLeast(0L)
        }
    }

    fun durationMs(): Long {
        return if (hasExternalAudio && externalAudioPlayer.duration > 0L) {
            externalAudioPlayer.duration
        } else {
            videoPlayer.duration.coerceAtLeast(0L)
        }
    }

    fun isPlaying(): Boolean {
        return if (hasExternalAudio) {
            externalAudioPlayer.isPlaying
        } else {
            videoPlayer.isPlaying
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        val safeSpeed = speed.coerceIn(0.5f, 2.0f)
        videoPlayer.setPlaybackSpeed(safeSpeed)
        externalAudioPlayer.setPlaybackSpeed(safeSpeed)
    }

    fun setAudioVolume(volume: Float) {
        baseMasterVolume = volume.coerceIn(0f, 1.5f)
        refreshAudioMix()
    }

    internal fun setFadeEnvelopeMultiplier(multiplier: Float) {
        val safe = multiplier.coerceIn(0f, 1f)
        if (kotlin.math.abs(currentFadeMultiplier - safe) > 0.015f || (safe == 1f && currentFadeMultiplier != 1f)) {
            currentFadeMultiplier = safe
            refreshAudioMix()
        }
    }

    @OptIn(UnstableApi::class)
    internal fun refreshAudioMix() {
        val effectiveGain = (baseMasterVolume * currentFadeMultiplier).coerceIn(0f, 1.5f)
        val playerGain = effectiveGain.coerceAtMost(1f)
        if (hasExternalAudio) {
            videoPlayer.volume = 0f
            externalAudioPlayer.volume = playerGain
        } else {
            videoPlayer.volume = playerGain
        }

        val activeSessionId = if (hasExternalAudio) {
            externalAudioPlayer.audioSessionId
        } else {
            videoPlayer.audioSessionId
        }
        val boostFactor = if (effectiveGain > 1.01f) effectiveGain else 1f
        applyLoudnessBoost(activeSessionId, boostFactor)
    }

    private fun applyLoudnessBoost(sessionId: Int, boostFactor: Float) {
        if (sessionId <= 0) return
        if (boostFactor <= 1.01f) {
            runCatching { loudnessEnhancer?.enabled = false }
            return
        }
        try {
            if (loudnessEnhancer == null || enhancerSessionId != sessionId) {
                runCatching { loudnessEnhancer?.release() }
                loudnessEnhancer = LoudnessEnhancer(sessionId)
                enhancerSessionId = sessionId
            }
            val gainMb = (2000.0 * log10(boostFactor.toDouble())).roundToInt().coerceIn(0, 900)
            loudnessEnhancer?.setTargetGain(gainMb)
            loudnessEnhancer?.enabled = true
        } catch (_: Throwable) {
            runCatching { loudnessEnhancer?.release() }
            loudnessEnhancer = null
            enhancerSessionId = 0
        }
    }

    fun release() {
        runCatching { loudnessEnhancer?.release() }
        loudnessEnhancer = null
        enhancerSessionId = 0
        videoPlayer.release()
        externalAudioPlayer.release()
    }
}

@OptIn(UnstableApi::class)
@Composable
fun rememberNexaDualPlayer(
    videoUri: String?,
    audioUri: String?,
    useOriginalAudio: Boolean,
    clipStartMs: Long = 0L,
    clipEndMs: Long = 0L,
    pollIntervalMs: Long = 33L,
    playbackSpeed: Float = 1.0f,
    audioVolume: Float = 1.0f,
    audioFadeInMs: Long = 0L,
    audioFadeOutMs: Long = 0L,
    onPositionUpdate: (positionMs: Long, durationMs: Long, isPlaying: Boolean) -> Unit
): NexaDualPlayerController {
    val context = LocalContext.current
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestOnPositionUpdate by rememberUpdatedState(onPositionUpdate)
    var isPlaybackActive by remember { mutableStateOf(false) }

    val controller = remember(context) {
        val vp = ExoPlayer.Builder(context)
            .setHandleAudioBecomingNoisy(true)
            .build()
            .apply {
                repeatMode = Player.REPEAT_MODE_OFF
            }
        val ap = ExoPlayer.Builder(context)
            .setHandleAudioBecomingNoisy(true)
            .build()
            .apply {
                repeatMode = Player.REPEAT_MODE_OFF
            }
        NexaDualPlayerController(vp, ap)
    }

    LaunchedEffect(videoUri, audioUri, useOriginalAudio, clipStartMs, clipEndMs) {
        controller.pause()
        val hasExternal = !useOriginalAudio && !audioUri.isNullOrBlank()
        controller.hasExternalAudio = hasExternal
        val applyClip = clipEndMs > clipStartMs && (clipStartMs > 0L || clipEndMs > 0L)

        fun buildItem(uriString: String): MediaItem {
            val builder = MediaItem.Builder().setUri(Uri.parse(uriString))
            if (applyClip) {
                builder.setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(clipStartMs.coerceAtLeast(0L))
                        .setEndPositionMs(clipEndMs)
                        .build()
                )
            }
            return builder.build()
        }

        if (!videoUri.isNullOrBlank()) {
            // When external audio is active, loop the video cleanly so shorter video clips cover the whole song
            val videoItem = if (hasExternal) {
                MediaItem.Builder().setUri(Uri.parse(videoUri)).build()
            } else {
                buildItem(videoUri)
            }
            controller.videoPlayer.setMediaItem(videoItem)
            controller.videoPlayer.repeatMode = if (hasExternal) Player.REPEAT_MODE_ALL else Player.REPEAT_MODE_OFF
            controller.videoPlayer.volume = if (hasExternal) 0f else audioVolume.coerceIn(0f, 1f)
            controller.videoPlayer.prepare()
        } else {
            controller.videoPlayer.clearMediaItems()
        }

        if (hasExternal && !audioUri.isNullOrBlank()) {
            controller.externalAudioPlayer.setMediaItem(buildItem(audioUri))
            controller.externalAudioPlayer.volume = audioVolume.coerceIn(0f, 1f)
            controller.externalAudioPlayer.prepare()
        } else {
            controller.externalAudioPlayer.clearMediaItems()
        }
    }

    LaunchedEffect(controller, playbackSpeed) {
        controller.setPlaybackSpeed(playbackSpeed)
    }

    LaunchedEffect(controller, audioVolume, useOriginalAudio, audioUri) {
        controller.setAudioVolume(audioVolume)
    }

    val latestFadeInMs by rememberUpdatedState(audioFadeInMs)
    val latestFadeOutMs by rememberUpdatedState(audioFadeOutMs)

    LaunchedEffect(controller, pollIntervalMs) {
        var lastPos = Long.MIN_VALUE
        var lastDur = Long.MIN_VALUE
        var lastPlaying: Boolean? = null
        val safeInterval = pollIntervalMs.coerceAtLeast(16L)
        while (true) {
            // Stop looped video when master external audio finishes playing
            if (
                controller.hasExternalAudio &&
                controller.externalAudioPlayer.playbackState == Player.STATE_ENDED &&
                controller.videoPlayer.isPlaying
            ) {
                controller.videoPlayer.pause()
            }

            val pos = controller.currentPositionMs()
            val dur = controller.durationMs()
            val playing = controller.isPlaying()

            // Mirror live fade-in / fade-out envelope so preview matches final MP4 mix
            var fadeMultiplier = 1f
            val fIn = latestFadeInMs
            val fOut = latestFadeOutMs
            if (fIn > 0L && pos in 0L until fIn) {
                fadeMultiplier *= (pos.toFloat() / fIn.toFloat()).coerceIn(0f, 1f)
            }
            if (fOut > 0L && dur > 0L) {
                val remainingMs = dur - pos
                if (remainingMs < fOut) {
                    fadeMultiplier *= (remainingMs.toFloat() / fOut.toFloat()).coerceIn(0f, 1f)
                }
            }
            controller.setFadeEnvelopeMultiplier(if (playing || fIn > 0L || fOut > 0L) fadeMultiplier else 1f)

            // Keep video aligned to external audio master clock (modulo video duration when looped)
            if (
                playing &&
                controller.hasExternalAudio &&
                controller.videoPlayer.mediaItemCount > 0 &&
                controller.videoPlayer.playbackState == Player.STATE_READY
            ) {
                val videoDur = controller.videoPlayer.duration
                if (videoDur > 250L) {
                    val expectedVideoPos = pos % videoDur
                    val rawDrift = kotlin.math.abs(controller.videoPlayer.currentPosition - expectedVideoPos)
                    val wrappedDrift = minOf(rawDrift, kotlin.math.abs(videoDur - rawDrift))
                    if (wrappedDrift > 280L) {
                        controller.videoPlayer.seekTo(expectedVideoPos)
                    }
                }
            }
            if (pos != lastPos || dur != lastDur || playing != lastPlaying) {
                lastPos = pos
                lastDur = dur
                lastPlaying = playing
                isPlaybackActive = playing
                latestOnPositionUpdate(pos, dur, playing)
            }
            delay(safeInterval)
        }
    }

    // Keep screen awake while video/audio preview is actively playing; allow sleep once paused or finished
    DisposableEffect(view, isPlaybackActive) {
        view.keepScreenOn = isPlaybackActive
        onDispose {
            view.keepScreenOn = false
        }
    }

    // Pause both video and external audio immediately when user exits or backgrounds the app
    DisposableEffect(lifecycleOwner, controller) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                controller.pause()
                isPlaybackActive = false
                view.keepScreenOn = false
                latestOnPositionUpdate(controller.currentPositionMs(), controller.durationMs(), false)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    DisposableEffect(controller) {
        onDispose {
            view.keepScreenOn = false
            controller.release()
        }
    }

    return controller
}

@OptIn(UnstableApi::class)
@Composable
fun NexaVideoStage(
    videoPlayer: ExoPlayer,
    hasVideo: Boolean,
    aspectRatio: AspectRatioFormat,
    currentTimeMs: Long,
    phrases: List<LyricPhrase>,
    style: SubtitleStyle,
    modifier: Modifier = Modifier,
    showLyrics: Boolean = true,
    backgroundImageUri: String? = null,
    fitMode: VideoFitMode = VideoFitMode.CROP_FILL,
    sourceVideoUri: String? = null,
    demoFallbackText: String? = null,
    showWatermark: Boolean = false,
    showSafeZones: Boolean = false,
    onDragVerticalOffset: ((Float) -> Unit)? = null
) {
    val context = LocalContext.current
    var stageHeightPx by remember { mutableIntStateOf(1) }
    var playerViewRef by remember { mutableStateOf<PlayerView?>(null) }
    var videoTextureView by remember { mutableStateOf<TextureView?>(null) }
    val latestOffsetPercent by rememberUpdatedState(style.verticalOffsetPercent)
    val latestOnDrag by rememberUpdatedState(onDragVerticalOffset)
    val blurBackdropBitmap by produceState<Bitmap?>(
        initialValue = null,
        key1 = hasVideo,
        key2 = fitMode,
        key3 = sourceVideoUri
    ) {
        value = if (hasVideo && fitMode == VideoFitMode.FIT_BLUR_BACKDROP && !sourceVideoUri.isNullOrBlank()) {
            withContext(Dispatchers.IO) {
                VideoBackdropBlurHelper.extractBlurredBackdropBitmap(
                    context = context,
                    videoUri = Uri.parse(sourceVideoUri),
                    sampleTimeMs = 1_500L
                )
            }
        } else {
            null
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .aspectRatio(aspectRatio.ratio)
            .clip(RoundedCornerShape(18.dp))
            .background(NexaVoidBlack)
            .border(1.dp, NexaSurfaceBorder, RoundedCornerShape(18.dp))
            .onSizeChanged { size ->
                if (size.height > 0) stageHeightPx = size.height
            }
            .then(
                if (onDragVerticalOffset != null) {
                    Modifier.pointerInput(Unit) {
                        detectVerticalDragGestures { change, dragAmount ->
                            change.consume()
                            val deltaPercent = dragAmount / stageHeightPx.coerceAtLeast(1).toFloat()
                            val updated = (latestOffsetPercent + deltaPercent).coerceIn(0.15f, 0.88f)
                            latestOnDrag?.invoke(updated)
                        }
                    }
                } else {
                    Modifier
                }
            )
    ) {
        if (hasVideo) {
            if (fitMode == VideoFitMode.FIT_BLUR_BACKDROP && blurBackdropBitmap != null) {
                Image(
                    bitmap = blurBackdropBitmap!!.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.35f))
                )
            }
            val targetResizeMode = if (fitMode == VideoFitMode.FIT_BLUR_BACKDROP) {
                AspectRatioFrameLayout.RESIZE_MODE_FIT
            } else {
                AspectRatioFrameLayout.RESIZE_MODE_ZOOM
            }
            AndroidView(
                factory = { ctx ->
                    @SuppressLint("InflateParams")
                    val inflated = LayoutInflater.from(ctx).inflate(
                        R.layout.nexa_texture_player_view,
                        null,
                        false
                    ) as PlayerView
                    inflated.apply {
                        useController = false
                        setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
                        resizeMode = targetResizeMode
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        player = videoPlayer
                    }.also { pv ->
                        playerViewRef = pv
                        videoTextureView = pv.videoSurfaceView as? TextureView
                    }
                },
                update = { view ->
                    if (view.player !== videoPlayer) {
                        view.player = videoPlayer
                    }
                    if (view.resizeMode != targetResizeMode) {
                        view.resizeMode = targetResizeMode
                    }
                    playerViewRef = view
                    val tv = view.videoSurfaceView as? TextureView
                    if (tv !== videoTextureView) {
                        videoTextureView = tv
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        } else if (!backgroundImageUri.isNullOrBlank()) {
            AsyncImage(
                model = Uri.parse(backgroundImageUri),
                contentDescription = "Imagen de fondo del video musical",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Subtle readability scrim so subtitles always stay crisp over bright images
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.28f))
            )
        } else {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        androidx.compose.ui.graphics.Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF0A244D),
                                Color(0xFF050B16),
                                Color(0xFF020408)
                            )
                        )
                    )
            ) {
                if (!showLyrics) {
                    Text(
                        text = "Modo solo audio · Fondo NEXA17",
                        style = MaterialTheme.typography.labelMedium,
                        color = NexaIceGray
                    )
                }
            }
        }

        if (showLyrics) {
            if (style.isInvertedBoldActive) {
                InvertedBoldVideoPreviewOverlay(
                    playerViewRef = playerViewRef,
                    videoTextureView = videoTextureView,
                    hasVideo = hasVideo,
                    backgroundImageUri = backgroundImageUri,
                    currentTimeMs = currentTimeMs,
                    phrases = phrases,
                    style = style,
                    demoFallbackText = demoFallbackText,
                    showWatermark = showWatermark,
                    isPlayingProvider = { videoPlayer.isPlaying },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                LyricOverlayCanvas(
                    currentTimeMs = currentTimeMs,
                    phrases = phrases,
                    style = style,
                    demoFallbackText = demoFallbackText,
                    showWatermark = showWatermark,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        if (showSafeZones) {
            SafeZoneOverlayGuides(
                aspectRatio = aspectRatio,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun SafeZoneOverlayGuides(
    aspectRatio: AspectRatioFormat,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val dash = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
            val lineColor = Color(0xCC38BDF8)
            val warnTint = Color(0x22EF4444)

            val topMargin = size.height * if (aspectRatio == AspectRatioFormat.VERTICAL_9_16) 0.11f else 0.07f
            val bottomMargin = size.height * if (aspectRatio == AspectRatioFormat.VERTICAL_9_16) 0.78f else 0.88f
            val rightUiColX = size.width * if (aspectRatio == AspectRatioFormat.VERTICAL_9_16) 0.84f else 0.94f
            val leftMarginX = size.width * 0.05f

            // Subtle red-tinted social HUD danger zones (top bar + bottom caption area + right buttons)
            drawRect(color = warnTint, topLeft = Offset.Zero, size = androidx.compose.ui.geometry.Size(size.width, topMargin))
            drawRect(color = warnTint, topLeft = Offset(0f, bottomMargin), size = androidx.compose.ui.geometry.Size(size.width, size.height - bottomMargin))
            if (aspectRatio == AspectRatioFormat.VERTICAL_9_16) {
                drawRect(
                    color = warnTint,
                    topLeft = Offset(rightUiColX, topMargin),
                    size = androidx.compose.ui.geometry.Size(size.width - rightUiColX, bottomMargin - topMargin)
                )
            }

            // Crisp dashed safe frame borders
            drawLine(lineColor, Offset(leftMarginX, topMargin), Offset(rightUiColX, topMargin), strokeWidth = 2f, pathEffect = dash)
            drawLine(lineColor, Offset(leftMarginX, bottomMargin), Offset(rightUiColX, bottomMargin), strokeWidth = 2f, pathEffect = dash)
            drawLine(lineColor, Offset(leftMarginX, topMargin), Offset(leftMarginX, bottomMargin), strokeWidth = 2f, pathEffect = dash)
            drawLine(lineColor, Offset(rightUiColX, topMargin), Offset(rightUiColX, bottomMargin), strokeWidth = 2f, pathEffect = dash)
        }

        Surface(
            color = Color(0xAA040812),
            shape = RoundedCornerShape(6.dp),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
        ) {
            Text(
                text = "ZONA SEGURA ${aspectRatio.ratioLabel}",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                color = Color(0xFF38BDF8),
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
    }
}
