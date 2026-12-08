package com.example.engine.render

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BitmapOverlay
import kotlin.math.abs

/**
 * Static blurred-frame backdrop overlay with a transparent center cutout matching
 * Presentation.LAYOUT_SCALE_TO_FIT video bounds so landscape/square clips display
 * uncropped with a blurred backdrop in 9:16 exports.
 */
@OptIn(UnstableApi::class)
class StaticBackdropOverlay(
    private val backdropBitmap: Bitmap
) : BitmapOverlay() {

    override fun getBitmap(presentationTimeUs: Long): Bitmap = backdropBitmap

    override fun release() {
        super.release()
        if (!backdropBitmap.isRecycled) {
            backdropBitmap.recycle()
        }
    }
}

object VideoBackdropBlurHelper {

    fun extractBlurredBackdropBitmap(
        context: Context,
        videoUri: Uri,
        sampleTimeMs: Long,
        blurWidth: Int = 96
    ): Bitmap? {
        val mmr = MediaMetadataRetriever()
        return try {
            if (videoUri.scheme == "file" && !videoUri.path.isNullOrBlank()) {
                mmr.setDataSource(videoUri.path!!)
            } else {
                mmr.setDataSource(context, videoUri)
            }
            val targetUs = sampleTimeMs.coerceAtLeast(300L) * 1000L
            val frame = mmr.getFrameAtTime(targetUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: mmr.getFrameAtTime(0L)
                ?: return null

            val ratio = (frame.height.toFloat() / frame.width.coerceAtLeast(1).toFloat()).coerceIn(0.25f, 4f)
            val w = blurWidth.coerceIn(32, 160)
            val h = (w * ratio).toInt().coerceIn(32, 240)
            val small = Bitmap.createScaledBitmap(frame, w, h, true)
            if (small !== frame) frame.recycle()
            stackBlurInPlace(small, radius = 8)
            small
        } catch (_: Exception) {
            null
        } finally {
            runCatching { mmr.release() }
        }
    }

    /**
     * Creates a [targetWidth] x [targetHeight] bitmap containing a center-cropped blurred frame
     * + dark readability scrim, with the exact centered [fitVideoWidth] x [fitVideoHeight] cutout
     * cleared to transparent so sharp hardware-decoded video shows cleanly through it.
     */
    fun createCutoutBlurredOverlayBitmap(
        context: Context,
        videoUri: Uri,
        sampleTimeMs: Long,
        targetWidth: Int,
        targetHeight: Int,
        sourceVideoWidth: Int,
        sourceVideoHeight: Int
    ): Bitmap? {
        if (sourceVideoWidth <= 0 || sourceVideoHeight <= 0) return null
        val srcRatio = sourceVideoWidth.toFloat() / sourceVideoHeight.toFloat()
        val dstRatio = targetWidth.toFloat() / targetHeight.toFloat()
        // If aspect ratios match within 2%, no letterbox bars exist -> skip extra GPU overlay texture
        if (abs(srcRatio - dstRatio) < 0.02f) return null

        val blurredSmall = extractBlurredBackdropBitmap(context, videoUri, sampleTimeMs) ?: return null
        val out = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        // Draw blurred backdrop scaled to cover entire target frame
        val coverScale = maxOf(
            targetWidth.toFloat() / blurredSmall.width.toFloat(),
            targetHeight.toFloat() / blurredSmall.height.toFloat()
        )
        val drawnW = blurredSmall.width * coverScale
        val drawnH = blurredSmall.height * coverScale
        val left = (targetWidth - drawnW) / 2f
        val top = (targetHeight - drawnH) / 2f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(blurredSmall, null, RectF(left, top, left + drawnW, top + drawnH), paint)
        blurredSmall.recycle()

        // Dim blurred backdrop slightly so burned subtitles stay crisp
        canvas.drawColor(Color.argb(95, 2, 6, 16))

        // Punch transparent hole where LAYOUT_SCALE_TO_FIT places the sharp uncropped video
        val fitScale = minOf(
            targetWidth.toFloat() / sourceVideoWidth.toFloat(),
            targetHeight.toFloat() / sourceVideoHeight.toFloat()
        )
        val fitW = sourceVideoWidth * fitScale
        val fitH = sourceVideoHeight * fitScale
        val cutLeft = (targetWidth - fitW) / 2f
        val cutTop = (targetHeight - fitH) / 2f
        val clearPaint = Paint().apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
        }
        canvas.drawRect(cutLeft, cutTop, cutLeft + fitW, cutTop + fitH, clearPaint)
        return out
    }

    /**
     * Pure Kotlin fast box/stack blur safe across all Android API levels (API 24+).
     */
    fun stackBlurInPlace(bitmap: Bitmap, radius: Int) {
        if (radius < 1) return
        val w = bitmap.width
        val h = bitmap.height
        val pix = IntArray(w * h)
        bitmap.getPixels(pix, 0, w, 0, 0, w, h)

        val wm = w - 1
        val hm = h - 1
        val wh = w * h
        val div = radius + radius + 1

        val r = IntArray(wh)
        val g = IntArray(wh)
        val b = IntArray(wh)
        val vmin = IntArray(maxOf(w, h))

        var divsum = (div + 1) shr 1
        divsum *= divsum
        val dv = IntArray(256 * divsum)
        for (i in dv.indices) dv[i] = i / divsum

        var yw = 0
        var yi = 0
        val stack = Array(div) { IntArray(3) }
        val r1 = radius + 1

        for (y in 0 until h) {
            var rinsum = 0
            var ginsum = 0
            var binsum = 0
            var routsum = 0
            var goutsum = 0
            var boutsum = 0
            var rsum = 0
            var gsum = 0
            var bsum = 0

            for (i in -radius..radius) {
                val p = pix[yi + minOf(wm, maxOf(i, 0))]
                val sir = stack[i + radius]
                sir[0] = (p and 0xff0000) shr 16
                sir[1] = (p and 0x00ff00) shr 8
                sir[2] = p and 0x0000ff
                val rbs = r1 - abs(i)
                rsum += sir[0] * rbs
                gsum += sir[1] * rbs
                bsum += sir[2] * rbs
                if (i > 0) {
                    rinsum += sir[0]
                    ginsum += sir[1]
                    binsum += sir[2]
                } else {
                    routsum += sir[0]
                    goutsum += sir[1]
                    boutsum += sir[2]
                }
            }
            var stackpointer = radius
            for (x in 0 until w) {
                r[yi] = dv[rsum]
                g[yi] = dv[gsum]
                b[yi] = dv[bsum]
                rsum -= routsum
                gsum -= goutsum
                bsum -= boutsum
                val stackstart = (stackpointer - radius + div) % div
                val sir = stack[stackstart]
                routsum -= sir[0]
                goutsum -= sir[1]
                boutsum -= sir[2]
                if (y == 0) vmin[x] = minOf(x + radius + 1, wm)
                val p = pix[yw + vmin[x]]
                sir[0] = (p and 0xff0000) shr 16
                sir[1] = (p and 0x00ff00) shr 8
                sir[2] = p and 0x0000ff
                rinsum += sir[0]
                ginsum += sir[1]
                binsum += sir[2]
                rsum += rinsum
                gsum += ginsum
                bsum += binsum
                stackpointer = (stackpointer + 1) % div
                val sirNext = stack[stackpointer]
                routsum += sirNext[0]
                goutsum += sirNext[1]
                boutsum += sirNext[2]
                rinsum -= sirNext[0]
                ginsum -= sirNext[1]
                binsum -= sirNext[2]
                yi++
            }
            yw += w
        }

        for (x in 0 until w) {
            var rinsum = 0
            var ginsum = 0
            var binsum = 0
            var routsum = 0
            var goutsum = 0
            var boutsum = 0
            var rsum = 0
            var gsum = 0
            var bsum = 0
            var yp = -radius * w
            for (i in -radius..radius) {
                yi = maxOf(0, yp) + x
                val sir = stack[i + radius]
                sir[0] = r[yi]
                sir[1] = g[yi]
                sir[2] = b[yi]
                val rbs = r1 - abs(i)
                rsum += r[yi] * rbs
                gsum += g[yi] * rbs
                bsum += b[yi] * rbs
                if (i > 0) {
                    rinsum += sir[0]
                    ginsum += sir[1]
                    binsum += sir[2]
                } else {
                    routsum += sir[0]
                    goutsum += sir[1]
                    boutsum += sir[2]
                }
                if (i < hm) yp += w
            }
            yi = x
            var stackpointer = radius
            for (y in 0 until h) {
                pix[yi] = (0xff shl 24) or (dv[rsum] shl 16) or (dv[gsum] shl 8) or dv[bsum]
                rsum -= routsum
                gsum -= goutsum
                bsum -= boutsum
                val stackstart = (stackpointer - radius + div) % div
                val sir = stack[stackstart]
                routsum -= sir[0]
                goutsum -= sir[1]
                boutsum -= sir[2]
                if (x == 0) vmin[y] = minOf(y + r1, hm) * w
                val p = x + vmin[y]
                sir[0] = r[p]
                sir[1] = g[p]
                sir[2] = b[p]
                rinsum += sir[0]
                ginsum += sir[1]
                binsum += sir[2]
                rsum += rinsum
                gsum += ginsum
                bsum += binsum
                stackpointer = (stackpointer + 1) % div
                val sirNext = stack[stackpointer]
                routsum += sirNext[0]
                goutsum += sirNext[1]
                boutsum += sirNext[2]
                rinsum -= sirNext[0]
                ginsum -= sirNext[1]
                binsum -= sirNext[2]
                yi += w
            }
        }
        bitmap.setPixels(pix, 0, w, 0, 0, w, h)
    }
}
