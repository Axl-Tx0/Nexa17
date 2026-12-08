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
import androidx.compose.ui.unit.dp
import com.example.domain.model.LyricPhrase
import com.example.ui.theme.NexaBrightCyan
import com.example.ui.theme.NexaElectricBlue
import com.example.ui.theme.NexaPureWhite
import com.example.ui.theme.NexaSurfaceBorder
import com.example.ui.theme.NexaSurfaceElevated

/**
 * Interactive PCM waveform visualization bar supporting tap/drag scrubbing,
 * trim region overlay (ImportMediaScreen), and synced phrase span markers (SyncScreen).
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
    onSeekTo: ((Long) -> Unit)? = null
) {
    val safeDur = durationMs.coerceAtLeast(1L)
    var widthPx by remember { mutableFloatStateOf(1f) }
    val latestOnSeek by rememberUpdatedState(onSeekTo)
    val bars = remember(peaks) {
        if (peaks.isNotEmpty()) peaks else List(72) { idx ->
            val v = kotlin.math.abs(kotlin.math.sin(idx * 0.42f)) * 0.45f + 0.18f
            v
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(NexaSurfaceElevated)
            .border(1.dp, NexaSurfaceBorder, RoundedCornerShape(12.dp))
            .onSizeChanged { if (it.width > 0) widthPx = it.width.toFloat() }
            .then(
                if (onSeekTo != null) {
                    Modifier
                        .pointerInput(safeDur) {
                            detectTapGestures { offset ->
                                val frac = (offset.x / widthPx).coerceIn(0f, 1f)
                                latestOnSeek?.invoke((frac * safeDur).toLong())
                            }
                        }
                        .pointerInput(safeDur) {
                            detectHorizontalDragGestures { change, _ ->
                                change.consume()
                                val frac = (change.position.x / widthPx).coerceIn(0f, 1f)
                                latestOnSeek?.invoke((frac * safeDur).toLong())
                            }
                        }
                } else {
                    Modifier
                }
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val trimSFrac = trimStartMs?.let { (it.toFloat() / safeDur.toFloat()).coerceIn(0f, 1f) }
            val trimEFrac = trimEndMs?.let { (it.toFloat() / safeDur.toFloat()).coerceIn(0f, 1f) }

            // Highlight phrase spans softly when shown in SyncScreen
            for (phrase in phrases) {
                val pStart = ((phrase.startMs.toFloat() / safeDur.toFloat()).coerceIn(0f, 1f)) * w
                val pEnd = ((phrase.endMs.toFloat() / safeDur.toFloat()).coerceIn(0f, 1f)) * w
                if (pEnd > pStart) {
                    drawRect(
                        color = NexaElectricBlue.copy(alpha = 0.14f),
                        topLeft = Offset(pStart, 0f),
                        size = Size((pEnd - pStart).coerceAtLeast(2f), h)
                    )
                }
            }

            // Shade active trim window
            if (trimSFrac != null && trimEFrac != null && trimEFrac > trimSFrac) {
                drawRect(
                    color = NexaBrightCyan.copy(alpha = 0.12f),
                    topLeft = Offset(trimSFrac * w, 0f),
                    size = Size((trimEFrac - trimSFrac) * w, h)
                )
            }

            val count = bars.size.coerceAtLeast(1)
            val slotW = w / count.toFloat()
            val barW = (slotW * 0.58f).coerceAtLeast(2f)
            val playFrac = (currentPosMs.toFloat() / safeDur.toFloat()).coerceIn(0f, 1f)

            for (i in 0 until count) {
                val frac = (i + 0.5f) / count.toFloat()
                val amp = bars[i].coerceIn(0.08f, 1f)
                val barH = (h * 0.78f * amp).coerceAtLeast(4f)
                val topY = (h - barH) / 2f
                val x = i * slotW + (slotW - barW) / 2f

                val inTrim = if (trimSFrac != null && trimEFrac != null) {
                    frac in trimSFrac..trimEFrac
                } else {
                    true
                }

                val barColor = when {
                    !inTrim -> Color(0xFF475569).copy(alpha = 0.45f)
                    frac <= playFrac -> NexaBrightCyan
                    else -> Color(0xFF64748B).copy(alpha = 0.75f)
                }

                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(x, topY),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                )
            }

            // Playhead vertical indicator line
            val playX = (playFrac * w).coerceIn(1f, w - 1f)
            drawLine(
                color = NexaPureWhite,
                start = Offset(playX, 3f),
                end = Offset(playX, h - 3f),
                strokeWidth = 3f
            )
        }
    }
}
