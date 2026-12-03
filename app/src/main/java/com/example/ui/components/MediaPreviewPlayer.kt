package com.example.ui.components

import android.net.Uri
import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.domain.model.AspectRatioFormat
import com.example.domain.model.LyricPhrase
import com.example.domain.model.SubtitleStyle
import com.example.engine.render.LyricFrameRenderer
import com.example.ui.theme.NexaIceGray
import com.example.ui.theme.NexaSurfaceBorder
import com.example.ui.theme.NexaVoidBlack
import kotlinx.coroutines.delay

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis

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
    effectTimeMs: Long? = null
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
                effectTimeMs = resolvedEffectTimeMs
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

    fun release() {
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
    onPositionUpdate: (positionMs: Long, durationMs: Long, isPlaying: Boolean) -> Unit
): NexaDualPlayerController {
    val context = LocalContext.current
    val controller = remember(context) {
        val vp = ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_OFF
        }
        val ap = ExoPlayer.Builder(context).build().apply {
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
            controller.videoPlayer.volume = if (hasExternal) 0f else 1f
            controller.videoPlayer.prepare()
        } else {
            controller.videoPlayer.clearMediaItems()
        }

        if (hasExternal && !audioUri.isNullOrBlank()) {
            controller.externalAudioPlayer.setMediaItem(buildItem(audioUri))
            controller.externalAudioPlayer.volume = 1f
            controller.externalAudioPlayer.prepare()
        } else {
            controller.externalAudioPlayer.clearMediaItems()
        }
    }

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
                onPositionUpdate(pos, dur, playing)
            }
            delay(safeInterval)
        }
    }

    DisposableEffect(controller) {
        onDispose {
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
    demoFallbackText: String? = null
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .aspectRatio(aspectRatio.ratio)
            .clip(RoundedCornerShape(18.dp))
            .background(NexaVoidBlack)
            .border(1.dp, NexaSurfaceBorder, RoundedCornerShape(18.dp))
    ) {
        if (hasVideo) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        player = videoPlayer
                    }
                },
                update = { view ->
                    if (view.player !== videoPlayer) {
                        view.player = videoPlayer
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
            LyricOverlayCanvas(
                currentTimeMs = currentTimeMs,
                phrases = phrases,
                style = style,
                demoFallbackText = demoFallbackText,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
