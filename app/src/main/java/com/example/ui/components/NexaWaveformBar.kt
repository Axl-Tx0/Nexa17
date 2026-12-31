package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.model.LyricPhrase
import com.example.ui.theme.NexaBrightCyan
import com.example.ui.theme.NexaElectricBlue
import com.example.ui.theme.NexaPureWhite
import com.example.ui.theme.NexaSurfaceBorder
import kotlin.math.abs

/**
 * Interactive PCM waveform visualization bar supporting:
 * - Tap & drag seeking
 * - Draggable cyan trim start/end handles (||) matching Image 1
 * - Active cyan playhead with optional bottom dot matching Image 3
 * - Synced phrase span highlights
 */
@Composable
fun NexaWaveformBar(
    peaks: List<Float>,
    durationMs: Long,
    currentPosMs: Long,
    modifier: Modifier = Modifier,
    trimStartMs: Long? = null,
    trimEndMs: Long? = null,
    phrases: List<LyricPhrase> = emptyList(),
    showTrimHandles: Boolean = false,
    showPlayheadDot: Boolean = false,
    showContainerBorder: Boolean = true,
    highlightFullTrimCyan: Boolean = false,
    barHeight: Dp = 56.dp,
    onSeekTo: ((Long) -> Unit)? = null,
    onTrimRangeChange: ((Long, Long) -> Unit)? = null,
    onTrimRangeChangeFinished: ((Long, Long) -> Unit)? = null
) {
    val safeDur = durationMs.coerceAtLeast(1L)
    var widthPx by remember { mutableFloatStateOf(1f) }
    var activeDragMode by remember { mutableIntStateOf(0) } // 0=none, 1=start, 2=end, 3=seek
    val latestOnSeek by rememberUpdatedState(onSeekTo)
    val latestOnTrimChange by rememberUpdatedState(onTrimRangeChange)
    val latestOnTrimFinished by rememberUpdatedState(onTrimRangeChangeFinished)
    val latestTrimStart by rememberUpdatedState(trimStartMs ?: 0L)
    val latestTrimEnd by rememberUpdatedState(trimEndMs ?: safeDur)

    val bars = remember(peaks) {
        if (peaks.isNotEmpty()) peaks else List(76) { idx ->
            val v = abs(kotlin.math.sin(idx * 0.42f)) * 0.48f + 0.16f
            v
        }
    }

    val containerModifier = modifier
        .fillMaxWidth()
        .height(barHeight)
        .clip(RoundedCornerShape(10.dp))
        .then(
            if (showContainerBorder) {
                Modifier
                    .background(Color(0xFF0A101B))
                    .border(1.dp, NexaSurfaceBorder.copy(alpha = 0.85f), RoundedCornerShape(10.dp))
            } else {
                Modifier
            }
        )
        .onSizeChanged { if (it.width > 0) widthPx = it.width.toFloat() }
        .then(
            if (onSeekTo != null || (showTrimHandles && onTrimRangeChange != null)) {
                Modifier
                    .pointerInput(safeDur, showTrimHandles) {
                        detectTapGestures { offset ->
                            val frac = (offset.x / widthPx).coerceIn(0f, 1f)
                            latestOnSeek?.invoke((frac * safeDur).toLong())
                        }
                    }
                    .pointerInput(safeDur, showTrimHandles) {
                        val minGapMs = 500L
                        detectHorizontalDragGestures(
                            onDragStart = { startOffset ->
                                if (showTrimHandles && latestOnTrimChange != null) {
                                    val sx = (latestTrimStart.toFloat() / safeDur.toFloat()).coerceIn(0f, 1f) * widthPx
                                    val ex = (latestTrimEnd.toFloat() / safeDur.toFloat()).coerceIn(0f, 1f) * widthPx
                                    val hitRadius = 42f
                                    val distStart = abs(startOffset.x - sx)
                                    val distEnd = abs(startOffset.x - ex)
                                    activeDragMode = when {
                                        distStart <= hitRadius && distStart <= distEnd -> 1
                                        distEnd <= hitRadius -> 2
                                        else -> 3
                                    }
                                } else {
                                    activeDragMode = 3
                                }
                            },
                            onDragEnd = {
                                if (activeDragMode == 1 || activeDragMode == 2) {
                                    latestOnTrimFinished?.invoke(latestTrimStart, latestTrimEnd)
                                }
                                activeDragMode = 0
                            },
                            onDragCancel = {
                                if (activeDragMode == 1 || activeDragMode == 2) {
                                    latestOnTrimFinished?.invoke(latestTrimStart, latestTrimEnd)
                                }
                                activeDragMode = 0
                            },
                            onHorizontalDrag = { change, _ ->
                                change.consume()
                                val frac = (change.position.x / widthPx).coerceIn(0f, 1f)
                                val posMs = (frac * safeDur).toLong()
                                when (activeDragMode) {
                                    1 -> {
                                        val clamped = posMs.coerceIn(0L, (latestTrimEnd - minGapMs).coerceAtLeast(0L))
                                        latestOnTrimChange?.invoke(clamped, latestTrimEnd)
                                        latestOnSeek?.invoke(clamped)
                                    }
                                    2 -> {
                                        val clamped = posMs.coerceIn((latestTrimStart + minGapMs).coerceAtMost(safeDur), safeDur)
                                        latestOnTrimChange?.invoke(latestTrimStart, clamped)
                                        latestOnSeek?.invoke(clamped)
                                    }
                                    else -> latestOnSeek?.invoke(posMs)
                                }
                            }
                        )
                    }
            } else {
                Modifier
            }
        )

    Box(modifier = containerModifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val padH = if (showTrimHandles) 18f else 4f
            val usableW = (w - padH * 2f).coerceAtLeast(1f)
            val trimSFrac = trimStartMs?.let { (it.toFloat() / safeDur.toFloat()).coerceIn(0f, 1f) }
            val trimEFrac = trimEndMs?.let { (it.toFloat() / safeDur.toFloat()).coerceIn(0f, 1f) }

            // Soft phrase span highlights when provided
            for (phrase in phrases) {
                val pStart = padH + ((phrase.startMs.toFloat() / safeDur.toFloat()).coerceIn(0f, 1f)) * usableW
                val pEnd = padH + ((phrase.endMs.toFloat() / safeDur.toFloat()).coerceIn(0f, 1f)) * usableW
                if (pEnd > pStart) {
                    drawRect(
                        color = NexaElectricBlue.copy(alpha = 0.14f),
                        topLeft = Offset(pStart, 0f),
                        size = Size((pEnd - pStart).coerceAtLeast(2f), h)
                    )
                }
            }

            // Active trim region window tint
            if (trimSFrac != null && trimEFrac != null && trimEFrac > trimSFrac && showTrimHandles) {
                val sx = padH + trimSFrac * usableW
                val ex = padH + trimEFrac * usableW
                drawRect(
                    color = NexaElectricBlue.copy(alpha = 0.10f),
                    topLeft = Offset(sx, 0f),
                    size = Size((ex - sx).coerceAtLeast(1f), h)
                )
            }

            val count = bars.size.coerceAtLeast(1)
            val slotW = usableW / count.toFloat()
            val barW = (slotW * 0.56f).coerceAtLeast(2.2f)
            val playFrac = (currentPosMs.toFloat() / safeDur.toFloat()).coerceIn(0f, 1f)

            for (i in 0 until count) {
                val frac = (i + 0.5f) / count.toFloat()
                val amp = bars[i].coerceIn(0.08f, 1f)
                val barH = (h * 0.72f * amp).coerceAtLeast(5f)
                val topY = (h - barH) / 2f
                val x = padH + i * slotW + (slotW - barW) / 2f

                val inTrim = if (trimSFrac != null && trimEFrac != null) {
                    frac in trimSFrac..trimEFrac
                } else {
                    true
                }

                val barColor = when {
                    !inTrim -> Color(0xFF475569).copy(alpha = 0.45f)
                    highlightFullTrimCyan -> NexaBrightCyan
                    frac <= playFrac -> NexaBrightCyan
                    else -> Color(0xFF64748B).copy(alpha = 0.65f)
                }

                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(x, topY),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                )
            }

            // Playhead vertical white line (+ optional bottom dot matching Image 3)
            val playX = (padH + playFrac * usableW).coerceIn(padH, w - padH)
            drawLine(
                color = NexaPureWhite,
                start = Offset(playX, if (showPlayheadDot) 4f else 6f),
                end = Offset(playX, if (showPlayheadDot) h - 10f else h - 6f),
                strokeWidth = 3.2f
            )
            if (showPlayheadDot) {
                drawCircle(
                    color = NexaPureWhite,
                    radius = 6f,
                    center = Offset(playX, h - 7f)
                )
            }

            // Thick draggable cyan trim handles (||) matching Image 1
            if (showTrimHandles && trimSFrac != null && trimEFrac != null) {
                val handleW = 24f
                val sx = (padH + trimSFrac * usableW).coerceIn(handleW / 2f, w - handleW / 2f)
                val ex = (padH + trimEFrac * usableW).coerceIn(handleW / 2f, w - handleW / 2f)
                listOf(sx, ex).forEach { hx ->
                    drawRoundRect(
                        color = NexaBrightCyan,
                        topLeft = Offset(hx - handleW / 2f, 2f),
                        size = Size(handleW, h - 4f),
                        cornerRadius = CornerRadius(8f, 8f)
                    )
                    // White inner grip bars "||"
                    val midY = h / 2f
                    drawLine(
                        color = NexaPureWhite,
                        start = Offset(hx - 3.5f, midY - 12f),
                        end = Offset(hx - 3.5f, midY + 12f),
                        strokeWidth = 2.6f
                    )
                    drawLine(
                        color = NexaPureWhite,
                        start = Offset(hx + 3.5f, midY - 12f),
                        end = Offset(hx + 3.5f, midY + 12f),
                        strokeWidth = 2.6f
                    )
                }
            }
        }
    }
}
