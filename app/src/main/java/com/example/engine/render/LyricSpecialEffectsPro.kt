package com.example.engine.render

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.example.domain.model.SubtitleAnimation
import com.example.domain.model.SubtitleStyle
import com.example.domain.model.TextBackdropStyle
import com.example.domain.model.TextFillStyle
import com.example.domain.model.WordTiming
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/**
 * Shared studio modifier engine (Backdrops, 3D Extrusion, Multi-Stop Gradients, Hollow Strokes)
 * plus 12 additional procedural Canvas effects:
 * FIRE_EMBERS, LASER_BEAM, STARDUST_GALAXY, CHROME_WAVE, CRT_SCANLINE, BLOOD_DRIP,
 * GRAFFITI_SPRAY, NEON_FLICKER, DIAMOND_GLINT, CYBER_GRID, SMOKE_MIST, GOLD_SPARKLE.
 */
internal class LyricSpecialEffectsPro {

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
        style = Paint.Style.FILL
        textAlign = Paint.Align.LEFT
    }

    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
        textAlign = Paint.Align.LEFT
    }

    private val fxFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val fxStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
    }

    private val tempRect = RectF()
    private val tempPath = Path()

    fun handles(animation: SubtitleAnimation): Boolean = when (animation) {
        SubtitleAnimation.FIRE_EMBERS,
        SubtitleAnimation.LASER_BEAM,
        SubtitleAnimation.STARDUST_GALAXY,
        SubtitleAnimation.CHROME_WAVE,
        SubtitleAnimation.CRT_SCANLINE,
        SubtitleAnimation.BLOOD_DRIP,
        SubtitleAnimation.GRAFFITI_SPRAY,
        SubtitleAnimation.NEON_FLICKER,
        SubtitleAnimation.DIAMOND_GLINT,
        SubtitleAnimation.CYBER_GRID,
        SubtitleAnimation.SMOKE_MIST,
        SubtitleAnimation.GOLD_SPARKLE -> true
        else -> false
    }

    /**
     * Draws per-style decorative backdrops behind the subtitle block (works across all 36 engines).
     */
    fun drawBackdrop(
        canvas: Canvas,
        width: Float,
        blockTopY: Float,
        blockHeight: Float,
        widestLine: Float,
        referenceScale: Float,
        style: SubtitleStyle,
        effectTimeMs: Long,
        alphaFactor: Float
    ) {
        if (style.backdropStyle == TextBackdropStyle.NONE || alphaFactor <= 0.01f) return
        val padH = 26f * referenceScale
        val padV = 12f * referenceScale
        val left = ((width - widestLine) / 2f - padH).coerceAtLeast(10f * referenceScale)
        val right = ((width + widestLine) / 2f + padH).coerceAtMost(width - 10f * referenceScale)
        val top = blockTopY - padV
        val bot = blockTopY + blockHeight + padV * 0.65f
        val hl = style.highlightColorArgb.toInt()
        val acc = style.accentColorArgb.toInt()
        val pulse = 0.85f + 0.15f * sin(effectTimeMs / 320f)

        tempRect.set(left, top, right, bot)
        fxFillPaint.shader = null
        fxStrokePaint.shader = null

        when (style.backdropStyle) {
            TextBackdropStyle.GLASS_PILL -> {
                fxFillPaint.color = applyAlpha(0xA6060C1A.toInt(), alphaFactor)
                canvas.drawRoundRect(tempRect, 18f * referenceScale, 18f * referenceScale, fxFillPaint)
                fxStrokePaint.strokeWidth = (1.6f * referenceScale).coerceAtLeast(1f)
                fxStrokePaint.color = applyAlpha(hl, alphaFactor * 0.55f)
                canvas.drawRoundRect(tempRect, 18f * referenceScale, 18f * referenceScale, fxStrokePaint)
            }
            TextBackdropStyle.NEON_FRAME -> {
                fxFillPaint.color = applyAlpha(0x88040712.toInt(), alphaFactor)
                canvas.drawRoundRect(tempRect, 12f * referenceScale, 12f * referenceScale, fxFillPaint)
                fxStrokePaint.strokeWidth = (2.6f * referenceScale).coerceAtLeast(1.6f)
                fxStrokePaint.color = applyAlpha(hl, alphaFactor * 0.92f * pulse)
                fxStrokePaint.setShadowLayer((10f * referenceScale).coerceAtLeast(3f), 0f, 0f, applyAlpha(hl, alphaFactor))
                canvas.drawRoundRect(tempRect, 12f * referenceScale, 12f * referenceScale, fxStrokePaint)
                fxStrokePaint.clearShadowLayer()
            }
            TextBackdropStyle.TAPE_STRIP -> {
                canvas.save()
                canvas.rotate(-1.5f, width / 2f, (top + bot) / 2f)
                fxFillPaint.color = applyAlpha(lerpColor(hl, 0xFF0A0D18.toInt(), 0.72f), alphaFactor * 0.92f)
                canvas.drawRect(left - 6f * referenceScale, top + 2f, right + 6f * referenceScale, bot - 2f, fxFillPaint)
                fxFillPaint.color = applyAlpha(hl, alphaFactor * 0.9f)
                canvas.drawRect(left - 6f * referenceScale, bot - 4f * referenceScale, right + 6f * referenceScale, bot, fxFillPaint)
                canvas.restore()
            }
            TextBackdropStyle.CYBER_BRACKET -> {
                val len = ((bot - top) * 0.34f).coerceAtLeast(12f * referenceScale)
                fxStrokePaint.strokeWidth = (2.4f * referenceScale).coerceAtLeast(1.5f)
                fxStrokePaint.color = applyAlpha(hl, alphaFactor * 0.92f)
                canvas.drawLine(left, top, left + len, top, fxStrokePaint)
                canvas.drawLine(left, top, left, top + len, fxStrokePaint)
                canvas.drawLine(right, top, right - len, top, fxStrokePaint)
                canvas.drawLine(right, top, right, top + len, fxStrokePaint)
                canvas.drawLine(left, bot, left + len, bot, fxStrokePaint)
                canvas.drawLine(left, bot, left, bot - len, fxStrokePaint)
                canvas.drawLine(right, bot, right - len, bot, fxStrokePaint)
                canvas.drawLine(right, bot, right, bot - len, fxStrokePaint)
            }
            TextBackdropStyle.BRUSH_SWIPE -> {
                fxFillPaint.shader = LinearGradient(
                    left, top, right, bot,
                    intArrayOf(0x00000000, applyAlpha(hl, alphaFactor * 0.38f), applyAlpha(acc, alphaFactor * 0.32f), 0x00000000),
                    floatArrayOf(0f, 0.2f, 0.8f, 1f), Shader.TileMode.CLAMP
                )
                canvas.drawRoundRect(tempRect, 28f * referenceScale, 28f * referenceScale, fxFillPaint)
                fxFillPaint.shader = null
            }
            TextBackdropStyle.GRADIENT_BADGE -> {
                fxFillPaint.shader = LinearGradient(
                    left, top, right, bot,
                    intArrayOf(applyAlpha(lerpColor(hl, 0xFF040712.toInt(), 0.58f), alphaFactor * 0.94f), applyAlpha(lerpColor(acc, 0xFF040712.toInt(), 0.65f), alphaFactor * 0.94f)),
                    null, Shader.TileMode.CLAMP
                )
                canvas.drawRoundRect(tempRect, 14f * referenceScale, 14f * referenceScale, fxFillPaint)
                fxFillPaint.shader = null
                fxStrokePaint.strokeWidth = (1.8f * referenceScale).coerceAtLeast(1.1f)
                fxStrokePaint.color = applyAlpha(0xFFFFFFFF.toInt(), alphaFactor * 0.38f)
                canvas.drawRoundRect(tempRect, 14f * referenceScale, 14f * referenceScale, fxStrokePaint)
            }
            TextBackdropStyle.UNDERLINE_GLOW -> {
                val barY = bot - 3f * referenceScale
                fxFillPaint.shader = LinearGradient(
                    left, barY, right, barY,
                    intArrayOf(0x00FFFFFF, applyAlpha(hl, alphaFactor * 0.95f * pulse), applyAlpha(acc, alphaFactor * 0.95f * pulse), 0x00FFFFFF),
                    floatArrayOf(0f, 0.28f, 0.72f, 1f), Shader.TileMode.CLAMP
                )
                canvas.drawRoundRect(left, barY, right, barY + (3.8f * referenceScale).coerceAtLeast(2.2f), 3f, 3f, fxFillPaint)
                fxFillPaint.shader = null
            }
            TextBackdropStyle.NONE -> Unit
        }
    }

    /**
     * Draws text with the style's custom 3D extrusion, outline, and TextFillStyle (gradients, metallic bevel, hollow, dual neon).
     */
    fun drawStyledBodyText(
        canvas: Canvas,
        text: String,
        x: Float,
        baselineY: Float,
        lineW: Float,
        capHeightPx: Float,
        referenceScale: Float,
        style: SubtitleStyle,
        alphaFactor: Float
    ) {
        val primaryRgb = style.primaryColorArgb.toInt()
        val hlRgb = style.highlightColorArgb.toInt()
        val accRgb = style.accentColorArgb.toInt()
        val topY = baselineY - capHeightPx

        // Optional 3D isometric extrusion stack
        if (style.extrude3dDepthDp > 0.3f) {
            val steps = (style.extrude3dDepthDp.toInt()).coerceIn(2, 8)
            val stepPx = (style.extrude3dDepthDp / steps) * 1.15f * referenceScale
            fillPaint.shader = null
            fillPaint.clearShadowLayer()
            for (s in steps downTo 1) {
                val frac = s.toFloat() / steps.toFloat()
                val shade = lerpColor(lerpColor(hlRgb, 0xFF0A0F1E.toInt(), 0.55f), 0xFF03050B.toInt(), frac)
                fillPaint.color = applyAlpha(shade, alphaFactor * 0.95f)
                canvas.drawText(text, x + s * stepPx * 0.8f, baselineY + s * stepPx * 1.1f, fillPaint)
            }
        }

        // Crisp dark outline when enabled
        if (style.outlineEnabled && style.outlineWidthDp > 0.2f && style.textFillStyle != TextFillStyle.HOLLOW_STROKE) {
            strokePaint.strokeWidth = (style.outlineWidthDp * 2.0f * referenceScale).coerceAtLeast(2f * referenceScale)
            strokePaint.color = applyAlpha(style.outlineColorArgb.toInt(), alphaFactor)
            canvas.drawText(text, x, baselineY, strokePaint)
        }

        when (style.textFillStyle) {
            TextFillStyle.HOLLOW_STROKE -> {
                strokePaint.strokeWidth = (style.outlineWidthDp * 1.9f * referenceScale).coerceAtLeast(2.6f * referenceScale)
                strokePaint.color = applyAlpha(hlRgb, alphaFactor)
                strokePaint.setShadowLayer((9f * referenceScale).coerceAtLeast(3f), 0f, 0f, applyAlpha(hlRgb, alphaFactor * 0.85f))
                canvas.drawText(text, x, baselineY, strokePaint)
                strokePaint.clearShadowLayer()
                strokePaint.strokeWidth = (1.15f * referenceScale).coerceAtLeast(0.9f)
                strokePaint.color = applyAlpha(0xFFFFFFFF.toInt(), alphaFactor * 0.92f)
                canvas.drawText(text, x, baselineY, strokePaint)
            }
            TextFillStyle.DUAL_NEON_TUBE -> {
                strokePaint.strokeWidth = (style.outlineWidthDp * 2.8f * referenceScale).coerceAtLeast(4.5f * referenceScale)
                strokePaint.color = applyAlpha(accRgb, alphaFactor * 0.6f)
                strokePaint.setShadowLayer((12f * referenceScale).coerceAtLeast(4f), 0f, 0f, applyAlpha(hlRgb, alphaFactor))
                canvas.drawText(text, x, baselineY, strokePaint)
                strokePaint.clearShadowLayer()
                fillPaint.color = applyAlpha(0xFFFFFFFF.toInt(), alphaFactor)
                canvas.drawText(text, x, baselineY, fillPaint)
            }
            TextFillStyle.VERTICAL_GRADIENT -> {
                fillPaint.shader = LinearGradient(
                    0f, topY, 0f, baselineY,
                    intArrayOf(applyAlpha(primaryRgb, alphaFactor), applyAlpha(hlRgb, alphaFactor)),
                    null, Shader.TileMode.CLAMP
                )
                fillPaint.color = Color.WHITE
                canvas.drawText(text, x, baselineY, fillPaint)
                fillPaint.shader = null
            }
            TextFillStyle.HORIZONTAL_GRADIENT -> {
                fillPaint.shader = LinearGradient(
                    x, baselineY, x + lineW.coerceAtLeast(1f), baselineY,
                    intArrayOf(applyAlpha(primaryRgb, alphaFactor), applyAlpha(hlRgb, alphaFactor), applyAlpha(accRgb, alphaFactor)),
                    floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP
                )
                fillPaint.color = Color.WHITE
                canvas.drawText(text, x, baselineY, fillPaint)
                fillPaint.shader = null
            }
            TextFillStyle.DIAGONAL_GRADIENT -> {
                fillPaint.shader = LinearGradient(
                    x, topY, x + lineW.coerceAtLeast(1f), baselineY,
                    intArrayOf(applyAlpha(primaryRgb, alphaFactor), applyAlpha(hlRgb, alphaFactor), applyAlpha(accRgb, alphaFactor)),
                    floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP
                )
                fillPaint.color = Color.WHITE
                canvas.drawText(text, x, baselineY, fillPaint)
                fillPaint.shader = null
            }
            TextFillStyle.TRIPLE_GRADIENT -> {
                fillPaint.shader = LinearGradient(
                    0f, topY, 0f, baselineY,
                    intArrayOf(applyAlpha(primaryRgb, alphaFactor), applyAlpha(hlRgb, alphaFactor), applyAlpha(accRgb, alphaFactor)),
                    floatArrayOf(0f, 0.48f, 1f), Shader.TileMode.CLAMP
                )
                fillPaint.color = Color.WHITE
                canvas.drawText(text, x, baselineY, fillPaint)
                fillPaint.shader = null
            }
            TextFillStyle.METALLIC_BEVEL -> {
                fillPaint.shader = LinearGradient(
                    0f, topY, 0f, baselineY,
                    intArrayOf(
                        applyAlpha(0xFFFFFFFF.toInt(), alphaFactor),
                        applyAlpha(primaryRgb, alphaFactor),
                        applyAlpha(lerpColor(hlRgb, 0xFF0F172A.toInt(), 0.55f), alphaFactor),
                        applyAlpha(hlRgb, alphaFactor),
                        applyAlpha(0xFFFFFFFF.toInt(), alphaFactor)
                    ),
                    floatArrayOf(0f, 0.3f, 0.52f, 0.78f, 1f), Shader.TileMode.CLAMP
                )
                fillPaint.color = Color.WHITE
                canvas.drawText(text, x, baselineY, fillPaint)
                fillPaint.shader = null
            }
            TextFillStyle.SOLID -> {
                fillPaint.shader = null
                fillPaint.color = applyAlpha(primaryRgb, alphaFactor)
                canvas.drawText(text, x, baselineY, fillPaint)
            }
        }
    }

    fun draw(
        canvas: Canvas,
        width: Float,
        lines: List<List<WordTiming>>,
        blockTopY: Float,
        lineHeight: Float,
        fontMetrics: Paint.FontMetrics,
        capHeightPx: Float,
        typeface: Typeface,
        textSizePx: Float,
        letterSpacing: Float,
        referenceScale: Float,
        style: SubtitleStyle,
        effectTimeMs: Long,
        alphaFactor: Float
    ) {
        if (alphaFactor <= 0.01f) return
        val scaledTimeMs = (effectTimeMs * style.effectSpeed.coerceIn(0.4f, 2.2f)).toLong()

        fillPaint.shader = null
        fillPaint.clearShadowLayer()
        fillPaint.typeface = typeface
        fillPaint.textSize = textSizePx
        fillPaint.letterSpacing = letterSpacing
        fillPaint.textSkewX = style.skewX

        strokePaint.clearShadowLayer()
        strokePaint.typeface = typeface
        strokePaint.textSize = textSizePx
        strokePaint.letterSpacing = letterSpacing
        strokePaint.textSkewX = style.skewX
        strokePaint.strokeWidth = (style.outlineWidthDp * 2.0f * referenceScale).coerceAtLeast(1.8f * referenceScale)

        when (style.animation) {
            SubtitleAnimation.FIRE_EMBERS -> drawFireEmbers(canvas, width, lines, blockTopY, lineHeight, fontMetrics, capHeightPx, referenceScale, style, scaledTimeMs, alphaFactor)
            SubtitleAnimation.LASER_BEAM -> drawLaserBeam(canvas, width, lines, blockTopY, lineHeight, fontMetrics, capHeightPx, referenceScale, style, scaledTimeMs, alphaFactor)
            SubtitleAnimation.STARDUST_GALAXY -> drawStardustGalaxy(canvas, width, lines, blockTopY, lineHeight, fontMetrics, capHeightPx, referenceScale, style, scaledTimeMs, alphaFactor)
            SubtitleAnimation.CHROME_WAVE -> drawChromeWave(canvas, width, lines, blockTopY, lineHeight, fontMetrics, capHeightPx, referenceScale, style, scaledTimeMs, alphaFactor)
            SubtitleAnimation.CRT_SCANLINE -> drawCrtScanline(canvas, width, lines, blockTopY, lineHeight, fontMetrics, capHeightPx, referenceScale, style, scaledTimeMs, alphaFactor)
            SubtitleAnimation.BLOOD_DRIP -> drawBloodDrip(canvas, width, lines, blockTopY, lineHeight, fontMetrics, capHeightPx, referenceScale, style, scaledTimeMs, alphaFactor)
            SubtitleAnimation.GRAFFITI_SPRAY -> drawGraffitiSpray(canvas, width, lines, blockTopY, lineHeight, fontMetrics, capHeightPx, referenceScale, style, scaledTimeMs, alphaFactor)
            SubtitleAnimation.NEON_FLICKER -> drawNeonFlicker(canvas, width, lines, blockTopY, lineHeight, fontMetrics, capHeightPx, referenceScale, style, scaledTimeMs, alphaFactor)
            SubtitleAnimation.DIAMOND_GLINT -> drawDiamondGlint(canvas, width, lines, blockTopY, lineHeight, fontMetrics, capHeightPx, referenceScale, style, scaledTimeMs, alphaFactor)
            SubtitleAnimation.CYBER_GRID -> drawCyberGrid(canvas, width, lines, blockTopY, lineHeight, fontMetrics, capHeightPx, referenceScale, style, scaledTimeMs, alphaFactor)
            SubtitleAnimation.SMOKE_MIST -> drawSmokeMist(canvas, width, lines, blockTopY, lineHeight, fontMetrics, capHeightPx, referenceScale, style, scaledTimeMs, alphaFactor)
            SubtitleAnimation.GOLD_SPARKLE -> drawGoldSparkle(canvas, width, lines, blockTopY, lineHeight, fontMetrics, capHeightPx, referenceScale, style, scaledTimeMs, alphaFactor)
            else -> Unit
        }

        fillPaint.textSkewX = 0f
        strokePaint.textSkewX = 0f
        fillPaint.shader = null
        fillPaint.clearShadowLayer()
        strokePaint.clearShadowLayer()
    }

    // 1. FIRE_EMBERS: Rising glowing sparks & heat shimmer around styled text
    private fun drawFireEmbers(
        canvas: Canvas, width: Float, lines: List<List<WordTiming>>, blockTopY: Float, lineHeight: Float,
        fm: Paint.FontMetrics, capH: Float, scale: Float, style: SubtitleStyle, tMs: Long, alpha: Float
    ) {
        val t = tMs / 1000f
        val hl = style.highlightColorArgb.toInt()
        val acc = style.accentColorArgb.toInt()
        lines.forEachIndexed { idx, words ->
            val text = words.joinToString(" ") { it.text }
            val lineW = fillPaint.measureText(text)
            val startX = (width - lineW) / 2f
            val baseY = blockTopY + idx * lineHeight - fm.ascent

            // Rising glowing ember sparks behind & above
            for (e in 0 until 14) {
                val p = (t * (0.45f + pseudoRand(e.toLong(), 2) * 0.7f) + pseudoRand(e.toLong() + idx * 9L, 5)) % 1f
                val ex = startX + lineW * pseudoRand(e.toLong(), 7) + sin(t * 4f + e) * 10f * scale
                val ey = baseY - p * capH * 1.45f
                val ea = sin(p * PI.toFloat()).coerceIn(0f, 1f) * alpha
                val r = (1.6f + pseudoRand(e.toLong(), 11) * 2.6f) * scale * (1f - p * 0.45f)
                fxFillPaint.color = applyAlpha(if (e % 2 == 0) hl else acc, ea * 0.7f)
                canvas.drawCircle(ex, ey, r * 1.8f, fxFillPaint)
                fxFillPaint.color = applyAlpha(0xFFFFF8DC.toInt(), ea)
                canvas.drawCircle(ex, ey, r, fxFillPaint)
            }
            drawStyledBodyText(canvas, text, startX, baseY, lineW, capH, scale, style, alpha)
        }
    }

    // 2. LASER_BEAM: Diagonal plasma laser beam cutting across typography with sparks
    private fun drawLaserBeam(
        canvas: Canvas, width: Float, lines: List<List<WordTiming>>, blockTopY: Float, lineHeight: Float,
        fm: Paint.FontMetrics, capH: Float, scale: Float, style: SubtitleStyle, tMs: Long, alpha: Float
    ) {
        val cycle = (tMs % 1700L) / 1700f
        val hl = style.highlightColorArgb.toInt()
        lines.forEachIndexed { idx, words ->
            val text = words.joinToString(" ") { it.text }
            val lineW = fillPaint.measureText(text)
            val startX = (width - lineW) / 2f
            val baseY = blockTopY + idx * lineHeight - fm.ascent
            val topY = baseY - capH

            drawStyledBodyText(canvas, text, startX, baseY, lineW, capH, scale, style, alpha)

            val lx = startX - 18f * scale + (lineW + 36f * scale) * cycle
            fxStrokePaint.strokeWidth = (7f * scale).coerceAtLeast(3f)
            fxStrokePaint.color = applyAlpha(hl, alpha * 0.45f)
            canvas.drawLine(lx - capH * 0.35f, baseY + 6f * scale, lx + capH * 0.35f, topY - 6f * scale, fxStrokePaint)
            fxStrokePaint.strokeWidth = (2.1f * scale).coerceAtLeast(1.4f)
            fxStrokePaint.color = applyAlpha(0xFFFFFFFF.toInt(), alpha * 0.96f)
            canvas.drawLine(lx - capH * 0.35f, baseY + 6f * scale, lx + capH * 0.35f, topY - 6f * scale, fxStrokePaint)
            drawStarFlare(canvas, lx, baseY - capH * 0.48f, capH * 0.24f, 0xFFFFFFFF.toInt(), alpha)
        }
    }

    // 3. STARDUST_GALAXY: Cosmic nebula inside letters + twinkling starfield dust
    private fun drawStardustGalaxy(
        canvas: Canvas, width: Float, lines: List<List<WordTiming>>, blockTopY: Float, lineHeight: Float,
        fm: Paint.FontMetrics, capH: Float, scale: Float, style: SubtitleStyle, tMs: Long, alpha: Float
    ) {
        val t = tMs / 1000f
        val hl = style.highlightColorArgb.toInt()
        val acc = style.accentColorArgb.toInt()
        lines.forEachIndexed { idx, words ->
            val text = words.joinToString(" ") { it.text }
            val lineW = fillPaint.measureText(text).coerceAtLeast(1f)
            val startX = (width - lineW) / 2f
            val baseY = blockTopY + idx * lineHeight - fm.ascent
            val topY = baseY - capH

            // Nebula aura stars around text
            for (s in 0 until 10) {
                val sx = startX + lineW * pseudoRand(s.toLong() + idx * 13L, 3)
                val sy = topY + capH * (pseudoRand(s.toLong(), 8) * 1.3f - 0.15f)
                val tw = (sin(t * (2.5f + s * 0.6f) + s * 1.9f) * 0.5f + 0.5f).pow(2.5f)
                drawStarFlare(canvas, sx, sy, capH * 0.16f * tw, if (s % 2 == 0) 0xFFFFFFFF.toInt() else hl, alpha * tw)
            }

            if (style.outlineEnabled && style.outlineWidthDp > 0.2f) {
                strokePaint.color = applyAlpha(style.outlineColorArgb.toInt(), alpha)
                canvas.drawText(text, startX, baseY, strokePaint)
            }
            val drift = sin(t * 1.4f) * lineW * 0.2f
            fillPaint.shader = LinearGradient(
                startX + drift, topY, startX + lineW + drift, baseY,
                intArrayOf(applyAlpha(0xFF1E1B4B.toInt(), alpha), applyAlpha(hl, alpha), applyAlpha(style.primaryColorArgb.toInt(), alpha), applyAlpha(acc, alpha)),
                floatArrayOf(0f, 0.35f, 0.65f, 1f), Shader.TileMode.MIRROR
            )
            fillPaint.color = Color.WHITE
            canvas.drawText(text, startX, baseY, fillPaint)
            fillPaint.shader = null
        }
    }

    // 4. CHROME_WAVE: Liquid mercury oscillating horizon wave reflection
    private fun drawChromeWave(
        canvas: Canvas, width: Float, lines: List<List<WordTiming>>, blockTopY: Float, lineHeight: Float,
        fm: Paint.FontMetrics, capH: Float, scale: Float, style: SubtitleStyle, tMs: Long, alpha: Float
    ) {
        val t = tMs / 1000f
        val hl = style.highlightColorArgb.toInt()
        val shift = sin(t * 3.1f) * capH * 0.28f
        lines.forEachIndexed { idx, words ->
            val text = words.joinToString(" ") { it.text }
            val lineW = fillPaint.measureText(text)
            val startX = (width - lineW) / 2f
            val baseY = blockTopY + idx * lineHeight - fm.ascent
            val topY = baseY - capH

            for (d in 4 downTo 1) {
                fillPaint.color = applyAlpha(lerpColor(hl, 0xFF050814.toInt(), 0.72f), alpha * 0.9f)
                canvas.drawText(text, startX + d * 1.1f * scale, baseY + d * 1.4f * scale, fillPaint)
            }
            if (style.outlineEnabled) {
                strokePaint.color = applyAlpha(style.outlineColorArgb.toInt(), alpha)
                canvas.drawText(text, startX, baseY, strokePaint)
            }
            fillPaint.shader = LinearGradient(
                0f, topY + shift, 0f, baseY + shift,
                intArrayOf(applyAlpha(0xFFFFFFFF.toInt(), alpha), applyAlpha(hl, alpha), applyAlpha(0xFF0F172A.toInt(), alpha), applyAlpha(style.primaryColorArgb.toInt(), alpha), applyAlpha(0xFFFFFFFF.toInt(), alpha)),
                floatArrayOf(0f, 0.28f, 0.5f, 0.76f, 1f), Shader.TileMode.MIRROR
            )
            fillPaint.color = Color.WHITE
            canvas.drawText(text, startX, baseY, fillPaint)
            fillPaint.shader = null
        }
    }

    // 5. CRT_SCANLINE: Phosphor CRT bloom + rolling vertical refresh scan bar
    private fun drawCrtScanline(
        canvas: Canvas, width: Float, lines: List<List<WordTiming>>, blockTopY: Float, lineHeight: Float,
        fm: Paint.FontMetrics, capH: Float, scale: Float, style: SubtitleStyle, tMs: Long, alpha: Float
    ) {
        val barFrac = (tMs % 2100L) / 2100f
        val hl = style.highlightColorArgb.toInt()
        lines.forEachIndexed { idx, words ->
            val text = words.joinToString(" ") { it.text }
            val lineW = fillPaint.measureText(text)
            val startX = (width - lineW) / 2f
            val baseY = blockTopY + idx * lineHeight - fm.ascent
            val topY = baseY - capH

            // Subpixel RGB phosphor edge bloom
            fillPaint.color = applyAlpha(0x88FF2A6D.toInt(), alpha)
            canvas.drawText(text, startX - 2.2f * scale, baseY, fillPaint)
            fillPaint.color = applyAlpha(0x8805D9E8.toInt(), alpha)
            canvas.drawText(text, startX + 2.2f * scale, baseY, fillPaint)

            drawStyledBodyText(canvas, text, startX, baseY, lineW, capH, scale, style, alpha)

            // Crisp scanlines + rolling refresh band
            val step = (3.4f * scale).coerceAtLeast(2.2f)
            fxFillPaint.color = applyAlpha(0xFF000000.toInt(), alpha * 0.28f)
            var y = topY
            while (y < baseY + 4f) {
                canvas.drawRect(startX - 4f, y, startX + lineW + 4f, y + step * 0.4f, fxFillPaint)
                y += step
            }
            val rollY = topY + capH * barFrac
            fxFillPaint.color = applyAlpha(hl, alpha * 0.34f)
            canvas.drawRect(startX - 6f, rollY, startX + lineW + 6f, rollY + capH * 0.16f, fxFillPaint)
        }
    }

    // 6. BLOOD_DRIP: Heavy dramatic gothic droplets & crimson rim
    private fun drawBloodDrip(
        canvas: Canvas, width: Float, lines: List<List<WordTiming>>, blockTopY: Float, lineHeight: Float,
        fm: Paint.FontMetrics, capH: Float, scale: Float, style: SubtitleStyle, tMs: Long, alpha: Float
    ) {
        val t = tMs / 1000f
        val dripRgb = style.highlightColorArgb.toInt()
        lines.forEachIndexed { idx, words ->
            val text = words.joinToString(" ") { it.text }
            val lineW = fillPaint.measureText(text)
            val startX = (width - lineW) / 2f
            val baseY = blockTopY + idx * lineHeight - fm.ascent

            val count = (text.length / 2).coerceIn(4, 12)
            for (d in 0 until count) {
                val dx = startX + lineW * ((d + 0.45f) / count)
                val p = (t * (0.35f + pseudoRand(d.toLong(), 3) * 0.35f) + pseudoRand(d.toLong() + idx * 5L, 7)) % 1f
                val len = capH * (0.16f + p * 0.48f)
                val r = (2.8f + pseudoRand(d.toLong(), 9) * 2.2f) * scale
                fxFillPaint.color = applyAlpha(dripRgb, alpha * 0.92f)
                tempRect.set(dx - r * 0.42f, baseY - 2f, dx + r * 0.42f, baseY + len)
                canvas.drawRoundRect(tempRect, r, r, fxFillPaint)
                canvas.drawCircle(dx, baseY + len, r, fxFillPaint)
            }
            drawStyledBodyText(canvas, text, startX, baseY, lineW, capH, scale, style, alpha)
        }
    }

    // 7. GRAFFITI_SPRAY: Aerosol paint mist splatters behind bold urban lettering
    private fun drawGraffitiSpray(
        canvas: Canvas, width: Float, lines: List<List<WordTiming>>, blockTopY: Float, lineHeight: Float,
        fm: Paint.FontMetrics, capH: Float, scale: Float, style: SubtitleStyle, tMs: Long, alpha: Float
    ) {
        val pulse = 0.9f + 0.1f * sin(tMs / 260f)
        val hl = style.highlightColorArgb.toInt()
        val acc = style.accentColorArgb.toInt()
        lines.forEachIndexed { idx, words ->
            val text = words.joinToString(" ") { it.text }
            val lineW = fillPaint.measureText(text)
            val startX = (width - lineW) / 2f
            val baseY = blockTopY + idx * lineHeight - fm.ascent
            val topY = baseY - capH

            // Deterministic aerosol spray stipple dots around text silhouette
            for (p in 0 until 26) {
                val px = startX - 12f * scale + (lineW + 24f * scale) * pseudoRand(p.toLong() + idx * 17L, 2)
                val py = topY - 8f * scale + (capH + 18f * scale) * pseudoRand(p.toLong() + idx * 19L, 4)
                val pr = (1.6f + pseudoRand(p.toLong(), 8) * 3.8f) * scale * pulse
                fxFillPaint.color = applyAlpha(if (p % 3 == 0) acc else hl, alpha * 0.55f)
                canvas.drawCircle(px, py, pr, fxFillPaint)
            }
            drawStyledBodyText(canvas, text, startX, baseY, lineW, capH, scale, style, alpha)
        }
    }

    // 8. NEON_FLICKER: Authentic buzzing electric neon sign with dramatic stutter flash
    private fun drawNeonFlicker(
        canvas: Canvas, width: Float, lines: List<List<WordTiming>>, blockTopY: Float, lineHeight: Float,
        fm: Paint.FontMetrics, capH: Float, scale: Float, style: SubtitleStyle, tMs: Long, alpha: Float
    ) {
        val tick = tMs / 45L
        val r = pseudoRand(tick, 13)
        val intensity = when {
            r > 0.90f -> 0.28f
            r > 0.82f -> 0.62f
            else -> 1.0f
        }
        val hl = style.highlightColorArgb.toInt()
        val acc = style.accentColorArgb.toInt()
        lines.forEachIndexed { idx, words ->
            val text = words.joinToString(" ") { it.text }
            val lineW = fillPaint.measureText(text)
            val startX = (width - lineW) / 2f
            val baseY = blockTopY + idx * lineHeight - fm.ascent

            strokePaint.strokeWidth = (style.outlineWidthDp * 3.1f * scale).coerceAtLeast(5.2f * scale)
            strokePaint.color = applyAlpha(hl, alpha * 0.45f * intensity)
            strokePaint.setShadowLayer((14f * scale * intensity).coerceAtLeast(2f), 0f, 0f, applyAlpha(acc, alpha * intensity))
            canvas.drawText(text, startX, baseY, strokePaint)
            strokePaint.clearShadowLayer()

            drawStyledBodyText(canvas, text, startX, baseY, lineW, capH, scale, style, alpha * (0.55f + 0.45f * intensity))
        }
    }

    // 9. DIAMOND_GLINT: Faceted crystal shimmer + multiple rotating diamond star flares
    private fun drawDiamondGlint(
        canvas: Canvas, width: Float, lines: List<List<WordTiming>>, blockTopY: Float, lineHeight: Float,
        fm: Paint.FontMetrics, capH: Float, scale: Float, style: SubtitleStyle, tMs: Long, alpha: Float
    ) {
        val t = tMs / 1000f
        val hl = style.highlightColorArgb.toInt()
        lines.forEachIndexed { idx, words ->
            val text = words.joinToString(" ") { it.text }
            val lineW = fillPaint.measureText(text)
            val startX = (width - lineW) / 2f
            val baseY = blockTopY + idx * lineHeight - fm.ascent
            val topY = baseY - capH

            drawStyledBodyText(canvas, text, startX, baseY, lineW, capH, scale, style, alpha)

            for (g in 0 until 5) {
                val p = (sin(t * (3.6f + g * 0.7f) + g * 1.8f) * 0.5f + 0.5f).pow(3f)
                val gx = startX + lineW * ((g + 0.2f) / 5f)
                val gy = topY + capH * (0.15f + (g % 2) * 0.55f)
                drawStarFlare(canvas, gx, gy, capH * 0.25f * p, if (g % 2 == 0) 0xFFFFFFFF.toInt() else hl, alpha * p)
            }
        }
    }

    // 10. CYBER_GRID: Perspective neon synthwave grid lines behind crisp text
    private fun drawCyberGrid(
        canvas: Canvas, width: Float, lines: List<List<WordTiming>>, blockTopY: Float, lineHeight: Float,
        fm: Paint.FontMetrics, capH: Float, scale: Float, style: SubtitleStyle, tMs: Long, alpha: Float
    ) {
        val scroll = ((tMs % 900L) / 900f)
        val hl = style.highlightColorArgb.toInt()
        val acc = style.accentColorArgb.toInt()
        lines.forEachIndexed { idx, words ->
            val text = words.joinToString(" ") { it.text }
            val lineW = fillPaint.measureText(text)
            val startX = (width - lineW) / 2f
            val baseY = blockTopY + idx * lineHeight - fm.ascent
            val topY = baseY - capH

            fxStrokePaint.strokeWidth = (1.3f * scale).coerceAtLeast(1f)
            fxStrokePaint.color = applyAlpha(acc, alpha * 0.42f)
            val gLeft = startX - 18f * scale
            val gRight = startX + lineW + 18f * scale
            for (h in 0..4) {
                val gy = topY + ((h + scroll) / 5f) * (capH + 14f * scale)
                canvas.drawLine(gLeft, gy, gRight, gy, fxStrokePaint)
            }
            for (v in 0..6) {
                val vx = gLeft + (gRight - gLeft) * (v / 6f)
                canvas.drawLine(vx, topY - 4f * scale, vx + (vx - width / 2f) * 0.16f, baseY + 10f * scale, fxStrokePaint)
            }
            drawStyledBodyText(canvas, text, startX, baseY, lineW, capH, scale, style, alpha)
        }
    }

    // 11. SMOKE_MIST: Drifting ethereal atmospheric smoke puffs curling around text
    private fun drawSmokeMist(
        canvas: Canvas, width: Float, lines: List<List<WordTiming>>, blockTopY: Float, lineHeight: Float,
        fm: Paint.FontMetrics, capH: Float, scale: Float, style: SubtitleStyle, tMs: Long, alpha: Float
    ) {
        val t = tMs / 1000f
        val hl = style.highlightColorArgb.toInt()
        lines.forEachIndexed { idx, words ->
            val text = words.joinToString(" ") { it.text }
            val lineW = fillPaint.measureText(text)
            val startX = (width - lineW) / 2f
            val baseY = blockTopY + idx * lineHeight - fm.ascent

            for (m in 0 until 8) {
                val p = (t * (0.28f + m * 0.05f) + m * 0.19f) % 1f
                val mx = startX + lineW * ((m + 0.5f) / 8f) + cos(t * 1.4f + m) * 16f * scale
                val my = baseY - capH * 0.25f - p * capH * 0.9f
                val mr = capH * (0.28f + p * 0.34f)
                val ma = sin(p * PI.toFloat()).coerceIn(0f, 1f) * alpha * 0.22f
                fxFillPaint.color = applyAlpha(hl, ma)
                canvas.drawCircle(mx, my, mr, fxFillPaint)
            }
            drawStyledBodyText(canvas, text, startX, baseY, lineW, capH, scale, style, alpha)
        }
    }

    // 12. GOLD_SPARKLE: Luxury champagne metallic shimmer with golden burst dust
    private fun drawGoldSparkle(
        canvas: Canvas, width: Float, lines: List<List<WordTiming>>, blockTopY: Float, lineHeight: Float,
        fm: Paint.FontMetrics, capH: Float, scale: Float, style: SubtitleStyle, tMs: Long, alpha: Float
    ) {
        val t = tMs / 1000f
        lines.forEachIndexed { idx, words ->
            val text = words.joinToString(" ") { it.text }
            val lineW = fillPaint.measureText(text)
            val startX = (width - lineW) / 2f
            val baseY = blockTopY + idx * lineHeight - fm.ascent
            val topY = baseY - capH

            drawStyledBodyText(canvas, text, startX, baseY, lineW, capH, scale, style, alpha)

            for (s in 0 until 7) {
                val p = (t * (0.7f + pseudoRand(s.toLong(), 4) * 0.6f) + pseudoRand(s.toLong() + idx * 11L, 6)) % 1f
                val sx = startX + lineW * pseudoRand(s.toLong(), 9)
                val sy = topY + capH * pseudoRand(s.toLong(), 12) - p * 12f * scale
                val sp = sin(p * PI.toFloat()).coerceIn(0f, 1f)
                drawStarFlare(canvas, sx, sy, capH * 0.22f * sp, 0xFFFFF3B0.toInt(), alpha * sp)
            }
        }
    }

    private fun drawStarFlare(canvas: Canvas, cx: Float, cy: Float, radius: Float, rgb: Int, alpha: Float) {
        if (radius <= 1f || alpha <= 0.05f) return
        fxStrokePaint.color = applyAlpha(rgb, alpha)
        fxStrokePaint.strokeWidth = (radius * 0.16f).coerceAtLeast(1.1f)
        canvas.drawLine(cx - radius, cy, cx + radius, cy, fxStrokePaint)
        canvas.drawLine(cx, cy - radius, cx, cy + radius, fxStrokePaint)
        val diag = radius * 0.45f
        fxStrokePaint.strokeWidth = (radius * 0.10f).coerceAtLeast(0.8f)
        canvas.drawLine(cx - diag, cy - diag, cx + diag, cy + diag, fxStrokePaint)
        canvas.drawLine(cx - diag, cy + diag, cx + diag, cy - diag, fxStrokePaint)
    }

    private fun pseudoRand(seed: Long, salt: Int): Float {
        var h = (seed.toInt() * 374761393) xor (salt * 668265263) xor 0x27D4EB2D
        h = (h xor (h ushr 15)) * 0x2C1B3C6D
        h = h xor (h ushr 12)
        return (h and 0x7FFFFFFF).toFloat() / 2147483647f
    }

    private fun applyAlpha(colorInt: Int, factor: Float): Int {
        val origA = Color.alpha(colorInt)
        val newA = (origA * factor.coerceIn(0f, 1f)).toInt().coerceIn(0, 255)
        return Color.argb(newA, Color.red(colorInt), Color.green(colorInt), Color.blue(colorInt))
    }

    private fun lerpColor(c1: Int, c2: Int, ratio: Float): Int {
        val f = ratio.coerceIn(0f, 1f)
        val r = (Color.red(c1) + (Color.red(c2) - Color.red(c1)) * f).toInt().coerceIn(0, 255)
        val g = (Color.green(c1) + (Color.green(c2) - Color.green(c1)) * f).toInt().coerceIn(0, 255)
        val b = (Color.blue(c1) + (Color.blue(c2) - Color.blue(c1)) * f).toInt().coerceIn(0, 255)
        return Color.argb(255, r, g, b)
    }
}
