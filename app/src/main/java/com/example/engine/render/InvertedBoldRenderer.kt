package com.example.engine.render

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import com.example.domain.model.InvertedBoldConfig
import com.example.domain.model.LyricPhrase
import com.example.domain.model.SubtitleFont
import com.example.domain.model.SubtitleStyle
import com.example.domain.model.WordTiming
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Pure JVM layout resolver for "INVERTED BOLD" subtitles:
 * - Shows 1..5 words at a time (default 1 word) synced cleanly to audio timestamps.
 * - Replaces the previous chunk instantaneously with zero fade/bounce/drift.
 * - Always renders UPPERCASE.
 */
object InvertedBoldLayoutEngine {

    private val WHITESPACE_REGEX = Regex("\\s+")

    fun resolveActiveChunk(
        phrase: LyricPhrase,
        timeMs: Long,
        wordsPerGroup: Int
    ): String? {
        val groupSize = wordsPerGroup.coerceIn(
            InvertedBoldConfig.MIN_WORDS,
            InvertedBoldConfig.MAX_WORDS
        )
        val rawWords = if (phrase.words.isNotEmpty()) {
            phrase.words
        } else {
            buildSyntheticWords(phrase)
        }
        if (rawWords.isEmpty()) return null

        val activeWordIdx = findActiveWordIndex(rawWords, timeMs)
        val groupStart = (activeWordIdx / groupSize) * groupSize
        val groupEnd = minOf(groupStart + groupSize, rawWords.size)
        val chunk = rawWords.subList(groupStart, groupEnd)
            .joinToString(" ") { it.text.trim() }
            .trim()
        return chunk.takeIf { it.isNotEmpty() }?.uppercase()
    }

    private fun buildSyntheticWords(phrase: LyricPhrase): List<WordTiming> {
        val tokens = phrase.text.split(WHITESPACE_REGEX).filter { it.isNotBlank() }
        if (tokens.isEmpty()) return emptyList()
        val span = (phrase.endMs - phrase.startMs).coerceAtLeast(tokens.size * 120L)
        return tokens.mapIndexed { idx, token ->
            val ws = phrase.startMs + (span * idx) / tokens.size
            val we = phrase.startMs + (span * (idx + 1)) / tokens.size
            WordTiming(text = token, startMs = ws, endMs = we)
        }
    }

    private fun findActiveWordIndex(words: List<WordTiming>, timeMs: Long): Int {
        if (timeMs <= words.first().startMs) return 0
        for (i in words.indices) {
            val w = words[i]
            if (timeMs >= w.startMs && timeMs < w.endMs) {
                return i
            }
            if (i < words.lastIndex && timeMs >= w.endMs && timeMs < words[i + 1].startMs) {
                // Keep the previous word locked steadily during short micro-gaps
                return i
            }
        }
        return words.lastIndex
    }
}

/**
 * Exact mathematical per-pixel Difference blend mode used in live preview and animated thumbnails.
 * Mirrors the OpenGL ES 2.0 fragment shader in DifferenceBlendGlEffect bit-for-bit:
 *   diff    = abs(bg.rgb - text.rgb)
 *   blended = mix(text.rgb, diff, intensity)
 *   out.rgb = mix(bg.rgb, blended, maskAlpha)
 */
object InvertedBoldPixelBlender {

    fun blendDifferencePixel(
        bgArgb: Int,
        maskAlpha: Int,
        textRgb: Int = 0xFFFFFF,
        intensity: Float = 1.0f
    ): Int {
        val a = maskAlpha.coerceIn(0, 255)
        if (a == 0) return bgArgb

        val k = intensity.coerceIn(0f, 1f)
        val alphaF = a / 255f

        val bgR = (bgArgb ushr 16) and 0xFF
        val bgG = (bgArgb ushr 8) and 0xFF
        val bgB = bgArgb and 0xFF

        val tR = (textRgb ushr 16) and 0xFF
        val tG = (textRgb ushr 8) and 0xFF
        val tB = textRgb and 0xFF

        val diffR = abs(bgR - tR)
        val diffG = abs(bgG - tG)
        val diffB = abs(bgB - tB)

        val blendedR = tR + (diffR - tR) * k
        val blendedG = tG + (diffG - tG) * k
        val blendedB = tB + (diffB - tB) * k

        val outR = (bgR + (blendedR - bgR) * alphaF).roundToInt().coerceIn(0, 255)
        val outG = (bgG + (blendedG - bgG) * alphaF).roundToInt().coerceIn(0, 255)
        val outB = (bgB + (blendedB - bgB) * alphaF).roundToInt().coerceIn(0, 255)

        return (0xFF shl 24) or (outR shl 16) or (outG shl 8) or outB
    }

    /**
     * Composites a white alpha mask over real background pixels inside [outPixels] using Difference blend.
     * Pixels where the mask is transparent keep alpha 0 so the underlying live TextureView/Image shows unmodified.
     */
    fun compositeMaskOverBackground(
        bgPixels: IntArray,
        maskPixels: IntArray,
        outPixels: IntArray,
        textRgb: Int = 0xFFFFFF,
        intensity: Float = 1.0f
    ) {
        val count = minOf(bgPixels.size, maskPixels.size, outPixels.size)
        val k = intensity.coerceIn(0f, 1f)
        val tR = (textRgb ushr 16) and 0xFF
        val tG = (textRgb ushr 8) and 0xFF
        val tB = textRgb and 0xFF

        for (i in 0 until count) {
            val m = maskPixels[i]
            val maskA = (m ushr 24) and 0xFF
            if (maskA == 0) {
                outPixels[i] = 0
                continue
            }
            val bg = bgPixels[i]
            val bgR = (bg ushr 16) and 0xFF
            val bgG = (bg ushr 8) and 0xFF
            val bgB = bg and 0xFF

            val diffR = abs(bgR - tR)
            val diffG = abs(bgG - tG)
            val diffB = abs(bgB - tB)

            val outR = (tR + (diffR - tR) * k).roundToInt().coerceIn(0, 255)
            val outG = (tG + (diffG - tG) * k).roundToInt().coerceIn(0, 255)
            val outB = (tB + (diffB - tB) * k).roundToInt().coerceIn(0, 255)

            // Store un-blended inverted color with crisp anti-aliased mask alpha so the Canvas composites cleanly
            outPixels[i] = (maskA shl 24) or (outR shl 16) or (outG shl 8) or outB
        }
    }
}

/**
 * Shared crisp ultra-wide uppercase renderer for "INVERTED BOLD" (used identically by
 * live preview, animated style thumbnail, and OpenGL DifferenceBlendGlEffect MP4 export).
 *
 * Strictly zero borders, zero shadows, zero glow — dead-fixed vertical & horizontal center.
 */
class InvertedBoldRenderer {

    private val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
        style = Paint.Style.FILL
        textAlign = Paint.Align.CENTER
        color = Color.WHITE
    }

    /**
     * Draws the crisp white text mask for [activePhrase] at [timeMs] onto [canvas].
     * Returns true if a word/chunk was drawn.
     */
    fun drawTextMask(
        canvas: Canvas,
        width: Float,
        height: Float,
        timeMs: Long,
        activePhrase: LyricPhrase,
        style: SubtitleStyle,
        resolveTypeface: (SubtitleFont) -> Typeface,
        usePureWhiteMask: Boolean = true
    ): Boolean {
        if (width <= 0f || height <= 0f) return false
        val cfg = style.invertedBold
        val chunk = InvertedBoldLayoutEngine.resolveActiveChunk(
            phrase = activePhrase,
            timeMs = timeMs,
            wordsPerGroup = cfg.wordsPerGroup
        ) ?: return false

        val font = if (style.font == SubtitleFont.SPACE_GROTESK && style.preset == com.example.domain.model.SubtitlePreset.INVERTED_BOLD) {
            SubtitleFont.ARCHIVO_BLACK
        } else {
            style.font
        }
        val typeface = resolveTypeface(font)
        drawChunkText(
            canvas = canvas,
            width = width,
            height = height,
            text = chunk,
            typeface = typeface,
            baseFontSizeSp = style.fontSizeSp,
            sizeScale = cfg.sizeScale,
            horizontalScale = cfg.horizontalScale,
            letterSpacingEm = cfg.letterSpacingEm,
            verticalOffsetPercent = style.verticalOffsetPercent,
            colorInt = if (usePureWhiteMask) Color.WHITE else style.primaryColorArgb.toInt()
        )
        return true
    }

    fun drawChunkText(
        canvas: Canvas,
        width: Float,
        height: Float,
        text: String,
        typeface: Typeface,
        baseFontSizeSp: Float,
        sizeScale: Float,
        horizontalScale: Float,
        letterSpacingEm: Float,
        verticalOffsetPercent: Float,
        colorInt: Int = Color.WHITE
    ) {
        if (text.isBlank() || width <= 0f || height <= 0f) return

        val referenceScale = (minOf(width, height) / 720f).coerceAtLeast(0.28f)
        val clampedHScale = horizontalScale.coerceIn(1.0f, 1.80f)
        val clampedSpacing = letterSpacingEm.coerceIn(-0.10f, 0.20f)
        val clampedSizeScale = sizeScale.coerceIn(0.55f, 1.65f)

        // Consistent bold size between words across 9:16, 16:9, and 1:1
        val aspectBoost = when {
            width > height * 1.25f -> 1.15f
            height > width * 1.25f -> 1.00f
            else -> 1.08f
        }
        var textSizePx = baseFontSizeSp * 1.48f * referenceScale * clampedSizeScale * aspectBoost

        maskPaint.shader = null
        maskPaint.clearShadowLayer()
        maskPaint.style = Paint.Style.FILL
        maskPaint.strokeWidth = 0f
        maskPaint.typeface = typeface
        maskPaint.textAlign = Paint.Align.CENTER
        maskPaint.textScaleX = clampedHScale
        maskPaint.letterSpacing = clampedSpacing
        maskPaint.textSize = textSizePx
        maskPaint.color = colorInt

        // Only shrink proportionally when a very long word/group would overflow frame margins
        val maxContentWidth = width * if (width > height * 1.25f) 0.84f else 0.90f
        val measuredWidth = maskPaint.measureText(text)
        if (measuredWidth > maxContentWidth && measuredWidth > 1f) {
            val fitScale = (maxContentWidth / measuredWidth).coerceIn(0.32f, 1.0f)
            textSizePx *= fitScale
            maskPaint.textSize = textSizePx
        }

        val metrics = maskPaint.fontMetrics
        // True optical vertical center around cap height (zero vertical jitter between words!)
        val capCenterOffset = (-metrics.ascent * 0.72f) / 2f
        val centerY = height * verticalOffsetPercent.coerceIn(0.14f, 0.86f)
        val baselineY = centerY + capCenterOffset

        canvas.drawText(text, width / 2f, baselineY, maskPaint)
    }
}
