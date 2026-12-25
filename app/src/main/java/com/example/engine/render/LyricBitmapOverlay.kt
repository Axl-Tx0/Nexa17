package com.example.engine.render

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.PorterDuff
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BitmapOverlay
import com.example.domain.model.LyricPhrase
import com.example.domain.model.SubtitleStyle

/**
 * Dynamic Media3 BitmapOverlay that burns synchronized lyrics (including animated
 * FLAME TEXT PRO combustion frames) into every frame during MP4 H.264 export.
 *
 * Uses ping-pong double buffering (2 reused ARGB_8888 bitmaps) so Media3's OpenGL
 * texture cache always detects a distinct Bitmap reference and uploads every single
 * animated frame without per-frame heap allocation.
 */
@OptIn(UnstableApi::class)
class LyricBitmapOverlay(
    context: Context,
    private val phrases: List<LyricPhrase>,
    private val style: SubtitleStyle,
    private val frameWidth: Int,
    private val frameHeight: Int,
    private val showWatermark: Boolean = false,
    private val watermarkOnly: Boolean = false
) : BitmapOverlay() {

    private val renderer = LyricFrameRenderer(context)
    private var bitmapA: Bitmap? = null
    private var canvasA: Canvas? = null
    private var bitmapB: Bitmap? = null
    private var canvasB: Canvas? = null
    private var useBufferB: Boolean = false

    override fun getBitmap(presentationTimeUs: Long): Bitmap {
        val w = frameWidth.coerceAtLeast(2)
        val h = frameHeight.coerceAtLeast(2)

        val (bitmap, canvas) = if (useBufferB) {
            val bmp = bitmapB ?: Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also {
                bitmapB = it
                canvasB = Canvas(it)
            }
            val c = canvasB ?: Canvas(bmp).also { canvasB = it }
            bmp to c
        } else {
            val bmp = bitmapA ?: Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also {
                bitmapA = it
                canvasA = Canvas(it)
            }
            val c = canvasA ?: Canvas(bmp).also { canvasA = it }
            bmp to c
        }
        useBufferB = !useBufferB

        canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)

        val timeMs = (presentationTimeUs / 1000L).coerceAtLeast(0L)
        if (watermarkOnly) {
            if (showWatermark) {
                renderer.drawWatermarkOnly(
                    canvas = canvas,
                    width = bitmap.width.toFloat(),
                    height = bitmap.height.toFloat()
                )
            }
        } else {
            renderer.drawFrame(
                canvas = canvas,
                width = bitmap.width.toFloat(),
                height = bitmap.height.toFloat(),
                timeMs = timeMs,
                phrases = phrases,
                style = style,
                effectTimeMs = timeMs,
                showWatermark = showWatermark
            )
        }
        return bitmap
    }

    override fun release() {
        super.release()
        renderer.release()
        canvasA = null
        canvasB = null
        bitmapA?.takeIf { !it.isRecycled }?.recycle()
        bitmapB?.takeIf { !it.isRecycled }?.recycle()
        bitmapA = null
        bitmapB = null
    }
}
