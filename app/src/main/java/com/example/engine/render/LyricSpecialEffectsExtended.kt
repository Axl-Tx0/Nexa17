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
import com.example.domain.model.WordTiming
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/**
 * Extended procedural Canvas effects engine powering 12 additional animated subtitle engines:
 * - HOLOGRAM_SCAN, RAINBOW_FLOW, GOLD_LUXURY, VHS_RETRO, ECHO_TRAIL, SHAKE_BASS,
 *   ICE_FROST, MATRIX_RAIN, COMIC_HALFTONE, MIRROR_REFLECT, LIQUID_MELT, SPOTLIGHT_SWEEP.
 *
 * Uses pure standard Android Canvas primitives for 100% WYSIWYG parity across
 * Compose live preview and Media3 Transformer MP4 export.
 */
internal class LyricSpecialEffectsExtended {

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

    private val fxStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
    }

    private val fxFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val miniTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        typeface = Typeface.MONOSPACE
        textAlign = Paint.Align.CENTER
    }

    private val shapePath = Path()
    private val tempRect = RectF()
    private val hsvScratch = FloatArray(3)

    fun handles(animation: SubtitleAnimation): Boolean = when (animation) {
        SubtitleAnimation.HOLOGRAM_SCAN,
        SubtitleAnimation.RAINBOW_FLOW,
        SubtitleAnimation.GOLD_LUXURY,
        SubtitleAnimation.VHS_RETRO,
        SubtitleAnimation.ECHO_TRAIL,
        SubtitleAnimation.SHAKE_BASS,
        SubtitleAnimation.ICE_FROST,
        SubtitleAnimation.MATRIX_RAIN,
        SubtitleAnimation.COMIC_HALFTONE,
        SubtitleAnimation.MIRROR_REFLECT,
        SubtitleAnimation.LIQUID_MELT,
        SubtitleAnimation.SPOTLIGHT_SWEEP -> true
        else -> false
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
        phraseElapsed: Long,
        alphaFactor: Float
    ) {
        if (alphaFactor <= 0.01f) return

        fillPaint.shader = null
        fillPaint.clearShadowLayer()
        fillPaint.typeface = typeface
        fillPaint.textSize = textSizePx
        fillPaint.letterSpacing = letterSpacing

        strokePaint.clearShadowLayer()
        strokePaint.typeface = typeface
        strokePaint.textSize = textSizePx
        strokePaint.letterSpacing = letterSpacing
        strokePaint.strokeWidth = (style.outlineWidthDp * 2.0f * referenceScale).coerceAtLeast(1.8f * referenceScale)

        when (style.animation) {
            SubtitleAnimation.HOLOGRAM_SCAN -> drawHologramScan(
                canvas, width, lines, blockTopY, lineHeight, fontMetrics, capHeightPx, referenceScale, style, effectTimeMs, alphaFactor
            )
            SubtitleAnimation.RAINBOW_FLOW -> drawRainbowFlow(
                canvas, width, lines, blockTopY, lineHeight, fontMetrics, capHeightPx, referenceScale, style, effectTimeMs, alphaFactor
            )
            SubtitleAnimation.GOLD_LUXURY -> drawGoldLuxury(
                canvas, width, lines, blockTopY, lineHeight, fontMetrics, capHeightPx, referenceScale, style, effectTimeMs, phraseElapsed, alphaFactor
            )
            SubtitleAnimation.VHS_RETRO -> drawVhsRetro(
                canvas, width, lines, blockTopY, lineHeight, fontMetrics, capHeightPx, referenceScale, style, effectTimeMs, alphaFactor
            )
            SubtitleAnimation.ECHO_TRAIL -> drawEchoTrail(
                canvas, width, lines, blockTopY, lineHeight, fontMetrics, capHeightPx, referenceScale, style, effectTimeMs, alphaFactor
            )
            SubtitleAnimation.SHAKE_BASS -> drawShakeBass(
                canvas, width, lines, blockTopY, lineHeight, fontMetrics, capHeightPx, referenceScale, style, effectTimeMs, phraseElapsed, alphaFactor
            )
            SubtitleAnimation.ICE_FROST -> drawIceFrost(
                canvas, width, lines, blockTopY, lineHeight, fontMetrics, capHeightPx, referenceScale, style, effectTimeMs, alphaFactor
            )
            SubtitleAnimation.MATRIX_RAIN -> drawMatrixRain(
                canvas, width, lines, blockTopY, lineHeight, fontMetrics, capHeightPx, referenceScale, style, effectTimeMs, alphaFactor
            )
            SubtitleAnimation.COMIC_HALFTONE -> drawComicHalftone(
                canvas, width, lines, blockTopY, lineHeight, fontMetrics, capHeightPx, referenceScale, style, effectTimeMs, phraseElapsed, alphaFactor
            )
            SubtitleAnimation.MIRROR_REFLECT -> drawMirrorReflect(
                canvas, width, lines, blockTopY, lineHeight, fontMetrics, capHeightPx, referenceScale, style, effectTimeMs, alphaFactor
            )
            SubtitleAnimation.LIQUID_MELT -> drawLiquidMelt(
                canvas, width, lines, blockTopY, lineHeight, fontMetrics, capHeightPx, referenceScale, style, effectTimeMs, alphaFactor
            )
            SubtitleAnimation.SPOTLIGHT_SWEEP -> drawSpotlightSweep(
                canvas, width, lines, blockTopY, lineHeight, fontMetrics, capHeightPx, referenceScale, style, effectTimeMs, alphaFactor
            )
            else -> Unit
        }

        fillPaint.shader = null
        fillPaint.clearShadowLayer()
        strokePaint.clearShadowLayer()
    }

    // 1. HOLOGRAM_SCAN: Translucent sci-fi hologram with laser sweep & scanlines
    private fun drawHologramScan(
        canvas: Canvas,
        width: Float,
        lines: List<List<WordTiming>>,
        blockTopY: Float,
        lineHeight: Float,
        fontMetrics: Paint.FontMetrics,
        capHeightPx: Float,
        referenceScale: Float,
        style: SubtitleStyle,
        effectTimeMs: Long,
        alphaFactor: Float
    ) {
        val t = effectTimeMs / 1000f
        val tick = effectTimeMs / 75L
        val flicker = if (pseudoRand(tick, 3) > 0.92f) 0.72f else 0.95f
        val scanCycle = ((effectTimeMs % 1800L) / 1800f)
        val holoRgb = style.highlightColorArgb.toInt()
        val coreRgb = lerpColor(style.primaryColorArgb.toInt(), holoRgb, 0.45f)

        lines.forEachIndexed { lineIdx, lineWords ->
            val lineText = lineWords.joinToString(" ") { it.text }
            val lineW = fillPaint.measureText(lineText)
            val startX = (width - lineW) / 2f
            val baselineY = blockTopY + lineIdx * lineHeight - fontMetrics.ascent
            val topY = baselineY - capHeightPx * 1.06f
            val botY = baselineY + fontMetrics.descent * 0.25f

            // Subtle holographic projection ghost offset
            val driftX = sin(t * 6.5f + lineIdx) * 2.2f * referenceScale
            fillPaint.color = applyAlpha(holoRgb, alphaFactor * 0.28f * flicker)
            canvas.drawText(lineText, startX + driftX + 3f * referenceScale, baselineY - 2f * referenceScale, fillPaint)

            // Luminous holographic wireframe border
            strokePaint.strokeWidth = (2.2f * referenceScale).coerceAtLeast(1.4f)
            strokePaint.color = applyAlpha(holoRgb, alphaFactor * 0.92f * flicker)
            strokePaint.setShadowLayer((9f * referenceScale).coerceAtLeast(3f), 0f, 0f, applyAlpha(holoRgb, alphaFactor))
            canvas.drawText(lineText, startX, baselineY, strokePaint)
            strokePaint.clearShadowLayer()

            // Translucent holographic gradient fill
            fillPaint.shader = LinearGradient(
                0f, topY, 0f, botY,
                intArrayOf(
                    applyAlpha(0xFFFFFFFF.toInt(), alphaFactor * 0.85f * flicker),
                    applyAlpha(coreRgb, alphaFactor * 0.65f * flicker),
                    applyAlpha(holoRgb, alphaFactor * 0.48f * flicker)
                ),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
            fillPaint.color = Color.WHITE
            canvas.drawText(lineText, startX, baselineY, fillPaint)
            fillPaint.shader = null

            // Fine horizontal holographic scanlines over text bounds
            val step = (4.2f * referenceScale).coerceAtLeast(2.8f)
            fxFillPaint.color = applyAlpha(0xFF020814.toInt(), alphaFactor * 0.32f)
            var sy = topY
            while (sy < botY) {
                canvas.drawRect(startX - 4f, sy, startX + lineW + 4f, sy + step * 0.36f, fxFillPaint)
                sy += step
            }

            // Moving bright laser scan bar sweeping vertically
            val beamY = topY + (botY - topY) * scanCycle
            fxFillPaint.color = applyAlpha(0xFFFFFFFF.toInt(), alphaFactor * 0.85f)
            canvas.drawRect(startX - 8f * referenceScale, beamY, startX + lineW + 8f * referenceScale, beamY + (2.4f * referenceScale).coerceAtLeast(1.5f), fxFillPaint)

            // Sci-fi corner brackets
            val brLen = (capHeightPx * 0.24f).coerceAtLeast(6f)
            fxStrokePaint.strokeWidth = (1.6f * referenceScale).coerceAtLeast(1.1f)
            fxStrokePaint.color = applyAlpha(holoRgb, alphaFactor * 0.78f)
            val lx = startX - 9f * referenceScale
            val rx = startX + lineW + 9f * referenceScale
            canvas.drawLine(lx, topY, lx + brLen, topY, fxStrokePaint)
            canvas.drawLine(lx, topY, lx, topY + brLen, fxStrokePaint)
            canvas.drawLine(rx, botY, rx - brLen, botY, fxStrokePaint)
            canvas.drawLine(rx, botY, rx, botY - brLen, fxStrokePaint)
        }
    }

    // 2. RAINBOW_FLOW: Smoothly animated flowing RGB prism spectrum
    private fun drawRainbowFlow(
        canvas: Canvas,
        width: Float,
        lines: List<List<WordTiming>>,
        blockTopY: Float,
        lineHeight: Float,
        fontMetrics: Paint.FontMetrics,
        capHeightPx: Float,
        referenceScale: Float,
        style: SubtitleStyle,
        effectTimeMs: Long,
        alphaFactor: Float
    ) {
        val baseHue = ((effectTimeMs / 12f) % 360f)
        val outlineColor = applyAlpha(style.outlineColorArgb.toInt(), alphaFactor)

        lines.forEachIndexed { lineIdx, lineWords ->
            val lineText = lineWords.joinToString(" ") { it.text }
            val lineW = fillPaint.measureText(lineText).coerceAtLeast(1f)
            val startX = (width - lineW) / 2f
            val baselineY = blockTopY + lineIdx * lineHeight - fontMetrics.ascent

            val stops = IntArray(6) { idx ->
                val hue = (baseHue + idx * 60f + lineIdx * 35f) % 360f
                applyAlpha(hsvToRgb(hue, 0.92f, 1.0f), alphaFactor)
            }

            if (style.shadowEnabled) {
                fillPaint.color = applyAlpha(0xCC04060F.toInt(), alphaFactor)
                canvas.drawText(lineText, startX + 2.5f * referenceScale, baselineY + 4f * referenceScale, fillPaint)
            }

            // Soft prism outer glow
            strokePaint.strokeWidth = (style.outlineWidthDp * 2.5f * referenceScale).coerceAtLeast(4f * referenceScale)
            strokePaint.color = applyAlpha(hsvToRgb((baseHue + 180f) % 360f, 0.9f, 1f), alphaFactor * 0.45f)
            canvas.drawText(lineText, startX, baselineY, strokePaint)

            // Crisp dark border
            if (style.outlineEnabled && style.outlineWidthDp > 0.2f) {
                strokePaint.strokeWidth = (style.outlineWidthDp * 1.85f * referenceScale).coerceAtLeast(2.2f * referenceScale)
                strokePaint.color = outlineColor
                canvas.drawText(lineText, startX, baselineY, strokePaint)
            }

            fillPaint.shader = LinearGradient(
                startX, baselineY - capHeightPx, startX + lineW, baselineY,
                stops, null, Shader.TileMode.CLAMP
            )
            fillPaint.color = Color.WHITE
            canvas.drawText(lineText, startX, baselineY, fillPaint)
            fillPaint.shader = null
        }
    }

    // 3. GOLD_LUXURY: Extruded 3D 24K brushed gold with animated star gleam
    private fun drawGoldLuxury(
        canvas: Canvas,
        width: Float,
        lines: List<List<WordTiming>>,
        blockTopY: Float,
        lineHeight: Float,
        fontMetrics: Paint.FontMetrics,
        capHeightPx: Float,
        referenceScale: Float,
        style: SubtitleStyle,
        effectTimeMs: Long,
        phraseElapsed: Long,
        alphaFactor: Float
    ) {
        val sweepCycle = ((effectTimeMs % 2200L) / 2200f)
        val punch = (phraseElapsed / 140f).coerceIn(0f, 1f)
        val scale = 0.96f + 0.04f * (1f - (1f - punch) * (1f - punch))
        val accentRgb = style.highlightColorArgb.toInt()

        lines.forEachIndexed { lineIdx, lineWords ->
            val lineText = lineWords.joinToString(" ") { it.text }
            val lineW = fillPaint.measureText(lineText)
            val startX = (width - lineW) / 2f
            val baselineY = blockTopY + lineIdx * lineHeight - fontMetrics.ascent
            val topY = baselineY - capHeightPx

            canvas.save()
            if (scale != 1f) canvas.scale(scale, scale, width / 2f, baselineY - capHeightPx * 0.45f)

            // Warm 3D extruded bronze/gold depth stack
            for (step in 5 downTo 1) {
                val frac = step / 5f
                val bevelTone = lerpColor(0xFF92400E.toInt(), 0xFF1C0D03.toInt(), frac)
                fillPaint.color = applyAlpha(bevelTone, alphaFactor * 0.96f)
                canvas.drawText(lineText, startX + step * 1.1f * referenceScale, baselineY + step * 1.5f * referenceScale, fillPaint)
            }

            if (style.outlineEnabled && style.outlineWidthDp > 0.2f) {
                strokePaint.color = applyAlpha(0xFF2B1402.toInt(), alphaFactor)
                canvas.drawText(lineText, startX, baselineY, strokePaint)
            }

            // 24K liquid metallic gold horizon gradient
            fillPaint.shader = LinearGradient(
                0f, topY, 0f, baselineY + fontMetrics.descent * 0.15f,
                intArrayOf(
                    applyAlpha(0xFFFFFBEB.toInt(), alphaFactor),
                    applyAlpha(lerpColor(0xFFFDE047.toInt(), accentRgb, 0.25f), alphaFactor),
                    applyAlpha(0xFFB45309.toInt(), alphaFactor),
                    applyAlpha(0xFFFEF08A.toInt(), alphaFactor),
                    applyAlpha(0xFFD97706.toInt(), alphaFactor)
                ),
                floatArrayOf(0f, 0.30f, 0.52f, 0.78f, 1f),
                Shader.TileMode.CLAMP
            )
            fillPaint.color = Color.WHITE
            canvas.drawText(lineText, startX, baselineY, fillPaint)

            // Moving bright gold specular sheen
            val sweepPos = startX - lineW * 0.3f + lineW * 1.6f * sweepCycle
            val bandW = (capHeightPx * 0.85f).coerceAtLeast(24f)
            fillPaint.shader = LinearGradient(
                sweepPos - bandW, topY, sweepPos + bandW, baselineY,
                intArrayOf(0x00FFFFFF, applyAlpha(0xE0FFFDF0.toInt(), alphaFactor), 0x00FFFFFF),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawText(lineText, startX, baselineY, fillPaint)
            fillPaint.shader = null

            if (sweepCycle in 0.14f..0.86f) {
                val gx = (startX + lineW * ((sweepCycle - 0.14f) / 0.72f)).coerceIn(startX, startX + lineW)
                val gy = topY + capHeightPx * 0.18f
                val gp = sin(((sweepCycle - 0.14f) / 0.72f) * PI.toFloat()).coerceIn(0f, 1f)
                drawStarSparkle(canvas, gx, gy, capHeightPx * 0.26f * gp, 0xFFFFF6C4.toInt(), alphaFactor * gp)
            }
            canvas.restore()
        }
    }

    // 4. VHS_RETRO: Analog 90s VHS tape chroma bleed, tracking wobble & noise
    private fun drawVhsRetro(
        canvas: Canvas,
        width: Float,
        lines: List<List<WordTiming>>,
        blockTopY: Float,
        lineHeight: Float,
        fontMetrics: Paint.FontMetrics,
        capHeightPx: Float,
        referenceScale: Float,
        style: SubtitleStyle,
        effectTimeMs: Long,
        alphaFactor: Float
    ) {
        val t = effectTimeMs / 1000f
        val tick = effectTimeMs / 65L
        val wobbleX = sin(t * 9.2f) * 1.8f * referenceScale
        val chromaShift = (3.4f + sin(t * 5.1f) * 1.1f) * referenceScale
        val redBleed = applyAlpha(0xB8FF3355.toInt(), alphaFactor)
        val blueBleed = applyAlpha(0xB800D9FF.toInt(), alphaFactor)
        val bodyColor = applyAlpha(style.primaryColorArgb.toInt(), alphaFactor)

        lines.forEachIndexed { lineIdx, lineWords ->
            val lineText = lineWords.joinToString(" ") { it.text }
            val lineW = fillPaint.measureText(lineText)
            val startX = (width - lineW) / 2f + wobbleX
            val baselineY = blockTopY + lineIdx * lineHeight - fontMetrics.ascent
            val topY = baselineY - capHeightPx * 1.04f
            val botY = baselineY + fontMetrics.descent * 0.2f

            // Analog RGB phosphor misconvergence
            fillPaint.color = redBleed
            canvas.drawText(lineText, startX - chromaShift, baselineY, fillPaint)
            fillPaint.color = blueBleed
            canvas.drawText(lineText, startX + chromaShift, baselineY + 0.8f * referenceScale, fillPaint)

            if (style.outlineEnabled && style.outlineWidthDp > 0.2f) {
                strokePaint.color = applyAlpha(style.outlineColorArgb.toInt(), alphaFactor * 0.9f)
                canvas.drawText(lineText, startX, baselineY, strokePaint)
            }
            fillPaint.color = bodyColor
            canvas.drawText(lineText, startX, baselineY, fillPaint)

            // Soft CRT horizontal scanlines
            val step = (3.6f * referenceScale).coerceAtLeast(2.4f)
            fxFillPaint.color = applyAlpha(0xFF000000.toInt(), alphaFactor * 0.22f)
            var y = topY
            while (y < botY) {
                canvas.drawRect(startX - 8f, y, startX + lineW + 8f, y + step * 0.35f, fxFillPaint)
                y += step
            }

            // Periodic analog tape tracking static streak
            if (pseudoRand(tick + lineIdx * 11L, 5) > 0.62f) {
                val noiseY = topY + pseudoRand(tick, 9 + lineIdx) * capHeightPx
                val noiseW = lineW * (0.4f + pseudoRand(tick, 14) * 0.5f)
                val noiseX = startX + (lineW - noiseW) * pseudoRand(tick, 19)
                fxFillPaint.color = applyAlpha(0xDDF8FAFC.toInt(), alphaFactor * 0.65f)
                canvas.drawRect(noiseX, noiseY, noiseX + noiseW, noiseY + (1.8f * referenceScale).coerceAtLeast(1.2f), fxFillPaint)
            }
        }
    }

    // 5. ECHO_TRAIL: Kinetic triple ghost echoes expanding rhythmically behind text
    private fun drawEchoTrail(
        canvas: Canvas,
        width: Float,
        lines: List<List<WordTiming>>,
        blockTopY: Float,
        lineHeight: Float,
        fontMetrics: Paint.FontMetrics,
        capHeightPx: Float,
        referenceScale: Float,
        style: SubtitleStyle,
        effectTimeMs: Long,
        alphaFactor: Float
    ) {
        val t = effectTimeMs / 1000f
        val pulse = 0.55f + 0.45f * sin(t * 4.6f)
        val spread = (5.5f + 8.5f * pulse) * referenceScale
        val primaryRgb = style.primaryColorArgb.toInt()
        val highlightRgb = style.highlightColorArgb.toInt()
        val secondaryRgb = lerpColor(highlightRgb, 0xFFA855F7.toInt(), 0.45f)

        lines.forEachIndexed { lineIdx, lineWords ->
            val lineText = lineWords.joinToString(" ") { it.text }
            val lineW = fillPaint.measureText(lineText)
            val startX = (width - lineW) / 2f
            val baselineY = blockTopY + lineIdx * lineHeight - fontMetrics.ascent

            // 3 layered kinetic echo outlines behind foreground
            for (layer in 3 downTo 1) {
                val dy = layer * spread * 0.85f
                val dx = (if (layer % 2 == 0) 1f else -1f) * layer * spread * 0.25f
                val layerAlpha = alphaFactor * (0.52f - layer * 0.12f).coerceAtLeast(0.14f)
                val layerColor = if (layer == 3) secondaryRgb else highlightRgb
                strokePaint.strokeWidth = (2.2f * referenceScale).coerceAtLeast(1.4f)
                strokePaint.color = applyAlpha(layerColor, layerAlpha)
                canvas.drawText(lineText, startX + dx, baselineY - dy * 0.65f, strokePaint)
                canvas.drawText(lineText, startX - dx, baselineY + dy * 0.65f, strokePaint)
            }

            if (style.outlineEnabled && style.outlineWidthDp > 0.2f) {
                strokePaint.strokeWidth = (style.outlineWidthDp * 2.0f * referenceScale).coerceAtLeast(2.4f * referenceScale)
                strokePaint.color = applyAlpha(style.outlineColorArgb.toInt(), alphaFactor)
                canvas.drawText(lineText, startX, baselineY, strokePaint)
            }

            fillPaint.shader = LinearGradient(
                0f, baselineY - capHeightPx, 0f, baselineY,
                intArrayOf(applyAlpha(primaryRgb, alphaFactor), applyAlpha(lerpColor(primaryRgb, highlightRgb, 0.4f), alphaFactor)),
                null, Shader.TileMode.CLAMP
            )
            fillPaint.color = Color.WHITE
            canvas.drawText(lineText, startX, baselineY, fillPaint)
            fillPaint.shader = null
        }
    }

    // 6. SHAKE_BASS: Rhythmic trap/phonk bass-drop impact micro-shake & shockwave
    private fun drawShakeBass(
        canvas: Canvas,
        width: Float,
        lines: List<List<WordTiming>>,
        blockTopY: Float,
        lineHeight: Float,
        fontMetrics: Paint.FontMetrics,
        capHeightPx: Float,
        referenceScale: Float,
        style: SubtitleStyle,
        effectTimeMs: Long,
        phraseElapsed: Long,
        alphaFactor: Float
    ) {
        val beatCycle = (effectTimeMs % 480L) / 480f
        val beatEnergy = (1f - beatCycle).pow(2.4f)
        val phraseEnergy = (1f - (phraseElapsed / 240f).coerceIn(0f, 1f))
        val impact = maxOf(beatEnergy, phraseEnergy)

        val tick = effectTimeMs / 32L
        val shakeX = (pseudoRand(tick, 1) - 0.5f) * 14f * impact * referenceScale
        val shakeY = (pseudoRand(tick, 2) - 0.5f) * 10f * impact * referenceScale
        val scale = 1f + 0.085f * impact

        val primaryRgb = style.primaryColorArgb.toInt()
        val highlightRgb = style.highlightColorArgb.toInt()

        lines.forEachIndexed { lineIdx, lineWords ->
            val lineText = lineWords.joinToString(" ") { it.text }
            val lineW = fillPaint.measureText(lineText)
            val startX = (width - lineW) / 2f + shakeX
            val baselineY = blockTopY + lineIdx * lineHeight - fontMetrics.ascent + shakeY

            // Expanding bass shockwave ghost on hit
            if (impact > 0.22f) {
                val waveScale = 1f + (1f - beatEnergy) * 0.22f
                canvas.save()
                canvas.scale(waveScale, waveScale, width / 2f, baselineY - capHeightPx * 0.45f)
                strokePaint.strokeWidth = (2.8f * referenceScale).coerceAtLeast(1.8f)
                strokePaint.color = applyAlpha(highlightRgb, alphaFactor * impact * 0.55f)
                canvas.drawText(lineText, startX, baselineY, strokePaint)
                canvas.restore()
            }

            canvas.save()
            canvas.scale(scale, scale, width / 2f, baselineY - capHeightPx * 0.45f)

            if (style.shadowEnabled) {
                fillPaint.color = applyAlpha(highlightRgb, alphaFactor * 0.55f)
                canvas.drawText(lineText, startX + 3.5f * referenceScale, baselineY + 4.5f * referenceScale, fillPaint)
            }

            if (style.outlineEnabled && style.outlineWidthDp > 0.2f) {
                strokePaint.strokeWidth = (style.outlineWidthDp * 2.2f * referenceScale).coerceAtLeast(3f * referenceScale)
                strokePaint.color = applyAlpha(style.outlineColorArgb.toInt(), alphaFactor)
                canvas.drawText(lineText, startX, baselineY, strokePaint)
            }

            fillPaint.shader = LinearGradient(
                0f, baselineY - capHeightPx, 0f, baselineY,
                intArrayOf(applyAlpha(0xFFFFFFFF.toInt(), alphaFactor), applyAlpha(primaryRgb, alphaFactor), applyAlpha(highlightRgb, alphaFactor)),
                floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP
            )
            fillPaint.color = Color.WHITE
            canvas.drawText(lineText, startX, baselineY, fillPaint)
            fillPaint.shader = null
            canvas.restore()
        }
    }

    // 7. ICE_FROST: Frozen crystal typography with hanging icicles & frost glints
    private fun drawIceFrost(
        canvas: Canvas,
        width: Float,
        lines: List<List<WordTiming>>,
        blockTopY: Float,
        lineHeight: Float,
        fontMetrics: Paint.FontMetrics,
        capHeightPx: Float,
        referenceScale: Float,
        style: SubtitleStyle,
        effectTimeMs: Long,
        alphaFactor: Float
    ) {
        val t = effectTimeMs / 1000f
        val iceTint = lerpColor(0xFF38BDF8.toInt(), style.highlightColorArgb.toInt(), 0.45f)

        lines.forEachIndexed { lineIdx, lineWords ->
            val lineText = lineWords.joinToString(" ") { it.text }
            val lineW = fillPaint.measureText(lineText)
            val startX = (width - lineW) / 2f
            val baselineY = blockTopY + lineIdx * lineHeight - fontMetrics.ascent
            val topY = baselineY - capHeightPx

            // Frosted hanging icicles along baseline
            val icicleCount = (lineText.length / 2).coerceIn(4, 14)
            for (i in 0 until icicleCount) {
                val frac = (i + 0.35f + pseudoRand(i.toLong(), 3) * 0.3f) / icicleCount.toFloat()
                val ix = startX + lineW * frac
                val iLen = capHeightPx * (0.20f + pseudoRand(i.toLong() + lineIdx * 7L, 8) * 0.28f)
                val iHalfW = (2.6f + pseudoRand(i.toLong(), 12) * 2.4f) * referenceScale

                shapePath.reset()
                shapePath.moveTo(ix - iHalfW, baselineY - 1f)
                shapePath.lineTo(ix + iHalfW, baselineY - 1f)
                shapePath.lineTo(ix, baselineY + iLen)
                shapePath.close()

                fxFillPaint.shader = LinearGradient(
                    ix, baselineY, ix, baselineY + iLen,
                    intArrayOf(applyAlpha(0xFFE0F7FF.toInt(), alphaFactor * 0.85f), applyAlpha(iceTint, alphaFactor * 0.65f)),
                    null, Shader.TileMode.CLAMP
                )
                canvas.drawPath(shapePath, fxFillPaint)
                fxFillPaint.shader = null
            }

            // Crisp frozen aura rim
            strokePaint.strokeWidth = (style.outlineWidthDp * 2.5f * referenceScale).coerceAtLeast(4.5f * referenceScale)
            strokePaint.color = applyAlpha(0xFFE0F7FF.toInt(), alphaFactor * 0.72f)
            strokePaint.setShadowLayer((10f * referenceScale).coerceAtLeast(3f), 0f, 0f, applyAlpha(iceTint, alphaFactor * 0.9f))
            canvas.drawText(lineText, startX, baselineY, strokePaint)
            strokePaint.clearShadowLayer()

            if (style.outlineEnabled && style.outlineWidthDp > 0.2f) {
                strokePaint.strokeWidth = (style.outlineWidthDp * 1.6f * referenceScale).coerceAtLeast(2f * referenceScale)
                strokePaint.color = applyAlpha(0xFF0A2444.toInt(), alphaFactor)
                canvas.drawText(lineText, startX, baselineY, strokePaint)
            }

            // Glacial crystal gradient body
            fillPaint.shader = LinearGradient(
                0f, topY, 0f, baselineY,
                intArrayOf(
                    applyAlpha(0xFFFFFFFF.toInt(), alphaFactor),
                    applyAlpha(0xFFCFF4FF.toInt(), alphaFactor),
                    applyAlpha(iceTint, alphaFactor),
                    applyAlpha(0xFFE8FAFF.toInt(), alphaFactor)
                ),
                floatArrayOf(0f, 0.35f, 0.74f, 1f),
                Shader.TileMode.CLAMP
            )
            fillPaint.color = Color.WHITE
            canvas.drawText(lineText, startX, baselineY, fillPaint)
            fillPaint.shader = null

            // Twinkling ice crystal sparkles
            for (s in 0 until 4) {
                val sp = (sin(t * (3.2f + s * 0.9f) + s * 2.1f) * 0.5f + 0.5f).pow(3f)
                val sx = startX + lineW * ((s + 0.25f) / 4f)
                val sy = topY + capHeightPx * (0.18f + (s % 2) * 0.52f)
                drawStarSparkle(canvas, sx, sy, capHeightPx * 0.18f * sp, 0xFFFFFFFF.toInt(), alphaFactor * sp)
            }
        }
    }

    // 8. MATRIX_RAIN: Digital falling phosphor code rain behind glowing terminal text
    private fun drawMatrixRain(
        canvas: Canvas,
        width: Float,
        lines: List<List<WordTiming>>,
        blockTopY: Float,
        lineHeight: Float,
        fontMetrics: Paint.FontMetrics,
        capHeightPx: Float,
        referenceScale: Float,
        style: SubtitleStyle,
        effectTimeMs: Long,
        alphaFactor: Float
    ) {
        val t = effectTimeMs / 1000f
        val matrixRgb = style.highlightColorArgb.toInt()
        val glyphs = "01アイウエオカキクケコ79XZ"
        miniTextPaint.textSize = (capHeightPx * 0.26f).coerceAtLeast(10f * referenceScale)

        lines.forEachIndexed { lineIdx, lineWords ->
            val lineText = lineWords.joinToString(" ") { it.text }
            val lineW = fillPaint.measureText(lineText)
            val startX = (width - lineW) / 2f
            val baselineY = blockTopY + lineIdx * lineHeight - fontMetrics.ascent
            val topY = baselineY - capHeightPx * 1.15f
            val rainSpan = capHeightPx * 1.65f

            // Cascading digital code rain columns behind the lyric line
            val cols = (lineW / (18f * referenceScale)).toInt().coerceIn(6, 22)
            for (c in 0 until cols) {
                val cx = startX + (lineW * c) / (cols - 1).coerceAtLeast(1)
                val speed = 0.65f + pseudoRand(c.toLong(), 4) * 0.95f
                val headPhase = (t * speed + pseudoRand(c.toLong(), 9)) % 1f
                val headY = topY + headPhase * rainSpan

                for (tail in 0 until 4) {
                    val gy = headY - tail * miniTextPaint.textSize * 1.05f
                    if (gy >= topY - 12f && gy <= topY + rainSpan) {
                        val glyphIdx = ((effectTimeMs / 110L + c * 5L + tail * 3L) % glyphs.length).toInt().coerceAtLeast(0)
                        val tailAlpha = (1f - tail * 0.24f) * alphaFactor * 0.72f
                        miniTextPaint.color = if (tail == 0) {
                            applyAlpha(0xFFE8FFF1.toInt(), tailAlpha)
                        } else {
                            applyAlpha(matrixRgb, tailAlpha)
                        }
                        canvas.drawText(glyphs[glyphIdx].toString(), cx, gy, miniTextPaint)
                    }
                }
            }

            // Terminal CRT dark outline + vivid phosphor glow
            strokePaint.strokeWidth = (style.outlineWidthDp * 2.1f * referenceScale).coerceAtLeast(3f * referenceScale)
            strokePaint.color = applyAlpha(0xFF020C06.toInt(), alphaFactor)
            strokePaint.setShadowLayer((10f * referenceScale).coerceAtLeast(3f), 0f, 0f, applyAlpha(matrixRgb, alphaFactor * 0.9f))
            canvas.drawText(lineText, startX, baselineY, strokePaint)
            strokePaint.clearShadowLayer()

            fillPaint.shader = LinearGradient(
                0f, baselineY - capHeightPx, 0f, baselineY,
                intArrayOf(
                    applyAlpha(0xFFECFFF4.toInt(), alphaFactor),
                    applyAlpha(style.primaryColorArgb.toInt(), alphaFactor),
                    applyAlpha(matrixRgb, alphaFactor)
                ),
                floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP
            )
            fillPaint.color = Color.WHITE
            canvas.drawText(lineText, startX, baselineY, fillPaint)
            fillPaint.shader = null
        }
    }

    // 9. COMIC_HALFTONE: Bold pop-art comic block extrusion + vivid burst shadow
    private fun drawComicHalftone(
        canvas: Canvas,
        width: Float,
        lines: List<List<WordTiming>>,
        blockTopY: Float,
        lineHeight: Float,
        fontMetrics: Paint.FontMetrics,
        capHeightPx: Float,
        referenceScale: Float,
        style: SubtitleStyle,
        effectTimeMs: Long,
        phraseElapsed: Long,
        alphaFactor: Float
    ) {
        val punch = (phraseElapsed / 120f).coerceIn(0f, 1f)
        val bounce = 1f + sin(punch * PI.toFloat()) * 0.08f
        val primaryRgb = style.primaryColorArgb.toInt()
        val highlightRgb = style.highlightColorArgb.toInt()
        val tilt = -2.2f + sin(effectTimeMs / 420f) * 1.1f

        lines.forEachIndexed { lineIdx, lineWords ->
            val lineText = lineWords.joinToString(" ") { it.text }
            val lineW = fillPaint.measureText(lineText)
            val startX = (width - lineW) / 2f
            val baselineY = blockTopY + lineIdx * lineHeight - fontMetrics.ascent
            val topY = baselineY - capHeightPx

            canvas.save()
            canvas.rotate(tilt, width / 2f, baselineY - capHeightPx * 0.45f)
            canvas.scale(bounce, bounce, width / 2f, baselineY - capHeightPx * 0.45f)

            // Hard offset black comic block extrusion
            val depth = (6.5f * referenceScale).coerceAtLeast(3.5f)
            for (d in 4 downTo 1) {
                val frac = d / 4f
                fillPaint.color = applyAlpha(0xFF05070E.toInt(), alphaFactor)
                canvas.drawText(lineText, startX + depth * frac, baselineY + depth * frac, fillPaint)
            }

            // Secondary bright pop accent shadow
            fillPaint.color = applyAlpha(highlightRgb, alphaFactor * 0.92f)
            canvas.drawText(lineText, startX - 2.4f * referenceScale, baselineY - 2.4f * referenceScale, fillPaint)

            // Thick ink comic outline
            strokePaint.strokeWidth = (style.outlineWidthDp * 2.4f * referenceScale).coerceAtLeast(4.5f * referenceScale)
            strokePaint.color = applyAlpha(0xFF000000.toInt(), alphaFactor)
            canvas.drawText(lineText, startX, baselineY, strokePaint)

            // Vibrant 2-tone comic gradient fill
            fillPaint.shader = LinearGradient(
                0f, topY, 0f, baselineY,
                intArrayOf(applyAlpha(primaryRgb, alphaFactor), applyAlpha(highlightRgb, alphaFactor)),
                null, Shader.TileMode.CLAMP
            )
            fillPaint.color = Color.WHITE
            canvas.drawText(lineText, startX, baselineY, fillPaint)
            fillPaint.shader = null

            // Stylized comic halftone sparkle dots on outer flanks
            val dotR = (2.8f * referenceScale).coerceAtLeast(1.8f)
            fxFillPaint.color = applyAlpha(highlightRgb, alphaFactor * 0.85f)
            canvas.drawCircle(startX - 10f * referenceScale, topY + capHeightPx * 0.25f, dotR, fxFillPaint)
            canvas.drawCircle(startX - 16f * referenceScale, topY + capHeightPx * 0.45f, dotR * 0.65f, fxFillPaint)
            canvas.drawCircle(startX + lineW + 10f * referenceScale, topY + capHeightPx * 0.25f, dotR, fxFillPaint)
            canvas.drawCircle(startX + lineW + 16f * referenceScale, topY + capHeightPx * 0.45f, dotR * 0.65f, fxFillPaint)

            canvas.restore()
        }
    }

    // 10. MIRROR_REFLECT: Crisp glossy text with animated flipped floor reflection
    private fun drawMirrorReflect(
        canvas: Canvas,
        width: Float,
        lines: List<List<WordTiming>>,
        blockTopY: Float,
        lineHeight: Float,
        fontMetrics: Paint.FontMetrics,
        capHeightPx: Float,
        referenceScale: Float,
        style: SubtitleStyle,
        effectTimeMs: Long,
        alphaFactor: Float
    ) {
        val t = effectTimeMs / 1000f
        val primaryRgb = style.primaryColorArgb.toInt()
        val highlightRgb = style.highlightColorArgb.toInt()
        val lastIdx = lines.lastIndex

        lines.forEachIndexed { lineIdx, lineWords ->
            val lineText = lineWords.joinToString(" ") { it.text }
            val lineW = fillPaint.measureText(lineText)
            val startX = (width - lineW) / 2f
            val baselineY = blockTopY + lineIdx * lineHeight - fontMetrics.ascent
            val topY = baselineY - capHeightPx

            // Draw flipped water/glass reflection underneath bottom line (or each line subtly)
            if (lineIdx == lastIdx) {
                val mirrorGap = 3.5f * referenceScale
                val mirrorAxisY = baselineY + mirrorGap
                val rippleX = sin(t * 3.8f) * 2.2f * referenceScale

                canvas.save()
                canvas.translate(rippleX, mirrorAxisY * 2f)
                canvas.scale(1f, -0.58f, width / 2f, mirrorAxisY)
                fillPaint.shader = LinearGradient(
                    0f, baselineY - capHeightPx, 0f, baselineY,
                    intArrayOf(
                        0x00FFFFFF,
                        applyAlpha(highlightRgb, alphaFactor * 0.14f),
                        applyAlpha(primaryRgb, alphaFactor * 0.46f)
                    ),
                    floatArrayOf(0f, 0.42f, 1f), Shader.TileMode.CLAMP
                )
                fillPaint.color = Color.WHITE
                canvas.drawText(lineText, startX, baselineY, fillPaint)
                fillPaint.shader = null
                canvas.restore()

                // Subtle gleaming horizon line on the glass floor
                fxFillPaint.shader = LinearGradient(
                    startX - 18f, mirrorAxisY, startX + lineW + 18f, mirrorAxisY,
                    intArrayOf(0x00FFFFFF, applyAlpha(highlightRgb, alphaFactor * 0.55f), 0x00FFFFFF),
                    floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP
                )
                canvas.drawRect(startX - 18f, mirrorAxisY, startX + lineW + 18f, mirrorAxisY + (1.6f * referenceScale).coerceAtLeast(1f), fxFillPaint)
                fxFillPaint.shader = null
            }

            if (style.outlineEnabled && style.outlineWidthDp > 0.2f) {
                strokePaint.color = applyAlpha(style.outlineColorArgb.toInt(), alphaFactor)
                canvas.drawText(lineText, startX, baselineY, strokePaint)
            }

            if (style.shadowEnabled) {
                fillPaint.setShadowLayer((style.shadowRadiusDp * referenceScale).coerceAtLeast(3f), 0f, 0f, applyAlpha(highlightRgb, alphaFactor * 0.75f))
            }
            fillPaint.shader = LinearGradient(
                0f, topY, 0f, baselineY,
                intArrayOf(applyAlpha(0xFFFFFFFF.toInt(), alphaFactor), applyAlpha(primaryRgb, alphaFactor), applyAlpha(highlightRgb, alphaFactor)),
                floatArrayOf(0f, 0.52f, 1f), Shader.TileMode.CLAMP
            )
            fillPaint.color = Color.WHITE
            canvas.drawText(lineText, startX, baselineY, fillPaint)
            fillPaint.shader = null
            fillPaint.clearShadowLayer()
        }
    }

    // 11. LIQUID_MELT: Glossy viscous neon drips stretching smoothly down from letters
    private fun drawLiquidMelt(
        canvas: Canvas,
        width: Float,
        lines: List<List<WordTiming>>,
        blockTopY: Float,
        lineHeight: Float,
        fontMetrics: Paint.FontMetrics,
        capHeightPx: Float,
        referenceScale: Float,
        style: SubtitleStyle,
        effectTimeMs: Long,
        alphaFactor: Float
    ) {
        val t = effectTimeMs / 1000f
        val primaryRgb = style.primaryColorArgb.toInt()
        val highlightRgb = style.highlightColorArgb.toInt()

        lines.forEachIndexed { lineIdx, lineWords ->
            val lineText = lineWords.joinToString(" ") { it.text }
            val lineW = fillPaint.measureText(lineText)
            val startX = (width - lineW) / 2f
            val baselineY = blockTopY + lineIdx * lineHeight - fontMetrics.ascent
            val topY = baselineY - capHeightPx

            // Animated viscous glossy liquid drips oozing underneath letter stems
            val dripCount = (lineText.length / 2).coerceIn(5, 13)
            for (d in 0 until dripCount) {
                val frac = (d + 0.5f) / dripCount.toFloat()
                val dx = startX + lineW * frac + (pseudoRand(d.toLong(), 2) - 0.5f) * 8f * referenceScale
                val phase = (t * (0.6f + pseudoRand(d.toLong(), 5) * 0.55f) + pseudoRand(d.toLong() + lineIdx * 9L, 7)) % 1f
                val stretch = sin(phase * PI.toFloat()).coerceIn(0f, 1f)
                val dripLen = capHeightPx * (0.14f + stretch * 0.36f)
                val bulbR = (2.6f + pseudoRand(d.toLong(), 11) * 2.2f) * referenceScale

                // Stem + rounded teardrop bulb
                fxFillPaint.color = applyAlpha(highlightRgb, alphaFactor * 0.92f)
                tempRect.set(dx - bulbR * 0.52f, baselineY - 2f, dx + bulbR * 0.52f, baselineY + dripLen)
                canvas.drawRoundRect(tempRect, bulbR, bulbR, fxFillPaint)
                canvas.drawCircle(dx, baselineY + dripLen, bulbR, fxFillPaint)

                // Glossy wet specular dot on teardrop
                fxFillPaint.color = applyAlpha(0xFFFFFFFF.toInt(), alphaFactor * 0.72f)
                canvas.drawCircle(dx - bulbR * 0.28f, baselineY + dripLen - bulbR * 0.22f, bulbR * 0.32f, fxFillPaint)
            }

            // Thick glossy rim + dark ink border
            strokePaint.strokeWidth = (style.outlineWidthDp * 2.3f * referenceScale).coerceAtLeast(3.8f * referenceScale)
            strokePaint.color = applyAlpha(style.outlineColorArgb.toInt(), alphaFactor)
            canvas.drawText(lineText, startX, baselineY, strokePaint)

            // Liquid iridescent fill
            val waveShift = sin(t * 2.6f) * capHeightPx * 0.16f
            fillPaint.shader = LinearGradient(
                0f, topY + waveShift, 0f, baselineY + waveShift,
                intArrayOf(
                    applyAlpha(0xFFFFFFFF.toInt(), alphaFactor),
                    applyAlpha(primaryRgb, alphaFactor),
                    applyAlpha(highlightRgb, alphaFactor)
                ),
                floatArrayOf(0f, 0.36f, 1f), Shader.TileMode.CLAMP
            )
            fillPaint.color = Color.WHITE
            canvas.drawText(lineText, startX, baselineY, fillPaint)
            fillPaint.shader = null
        }
    }

    // 12. SPOTLIGHT_SWEEP: Dramatic cinema beam sweep across moody stage typography
    private fun drawSpotlightSweep(
        canvas: Canvas,
        width: Float,
        lines: List<List<WordTiming>>,
        blockTopY: Float,
        lineHeight: Float,
        fontMetrics: Paint.FontMetrics,
        capHeightPx: Float,
        referenceScale: Float,
        style: SubtitleStyle,
        effectTimeMs: Long,
        alphaFactor: Float
    ) {
        val cycle = (effectTimeMs % 2800L) / 2800f
        val beamFrac = 0.5f - 0.5f * cos(cycle * 2f * PI.toFloat()) // smooth ping-pong sweep
        val primaryRgb = style.primaryColorArgb.toInt()
        val highlightRgb = style.highlightColorArgb.toInt()
        val dimBaseRgb = lerpColor(primaryRgb, 0xFF1E293B.toInt(), 0.58f)

        lines.forEachIndexed { lineIdx, lineWords ->
            val lineText = lineWords.joinToString(" ") { it.text }
            val lineW = fillPaint.measureText(lineText).coerceAtLeast(1f)
            val startX = (width - lineW) / 2f
            val baselineY = blockTopY + lineIdx * lineHeight - fontMetrics.ascent
            val topY = baselineY - capHeightPx
            val spotX = startX + lineW * beamFrac
            val beamRadius = (lineW * 0.36f).coerceAtLeast(capHeightPx * 1.4f)

            // Deep cinema drop shadow
            if (style.shadowEnabled) {
                fillPaint.color = applyAlpha(0xD9000000.toInt(), alphaFactor)
                canvas.drawText(lineText, startX + 2.2f * referenceScale, baselineY + 4.2f * referenceScale, fillPaint)
            }

            if (style.outlineEnabled && style.outlineWidthDp > 0.2f) {
                strokePaint.color = applyAlpha(style.outlineColorArgb.toInt(), alphaFactor * 0.9f)
                canvas.drawText(lineText, startX, baselineY, strokePaint)
            }

            // Atmospheric lit spotlight sweep across the letters
            fillPaint.shader = LinearGradient(
                spotX - beamRadius, topY, spotX + beamRadius, baselineY,
                intArrayOf(
                    applyAlpha(dimBaseRgb, alphaFactor),
                    applyAlpha(highlightRgb, alphaFactor),
                    applyAlpha(0xFFFFFFFF.toInt(), alphaFactor),
                    applyAlpha(highlightRgb, alphaFactor),
                    applyAlpha(dimBaseRgb, alphaFactor)
                ),
                floatArrayOf(0f, 0.32f, 0.5f, 0.68f, 1f),
                Shader.TileMode.CLAMP
            )
            fillPaint.color = Color.WHITE
            canvas.drawText(lineText, startX, baselineY, fillPaint)
            fillPaint.shader = null

            // Subtle overhead theatre beam flare
            fxFillPaint.shader = LinearGradient(
                spotX - beamRadius * 0.45f, topY - 8f * referenceScale,
                spotX + beamRadius * 0.45f, topY - 8f * referenceScale,
                intArrayOf(0x00FFFFFF, applyAlpha(highlightRgb, alphaFactor * 0.42f), 0x00FFFFFF),
                floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP
            )
            canvas.drawRect(
                spotX - beamRadius * 0.45f,
                topY - 10f * referenceScale,
                spotX + beamRadius * 0.45f,
                topY - 7f * referenceScale,
                fxFillPaint
            )
            fxFillPaint.shader = null
        }
    }

    private fun drawStarSparkle(canvas: Canvas, cx: Float, cy: Float, radius: Float, rgb: Int, alpha: Float) {
        if (radius <= 1f || alpha <= 0.05f) return
        fxStrokePaint.color = applyAlpha(rgb, alpha)
        fxStrokePaint.strokeWidth = (radius * 0.16f).coerceAtLeast(1.1f)
        canvas.drawLine(cx - radius, cy, cx + radius, cy, fxStrokePaint)
        canvas.drawLine(cx, cy - radius, cx, cy + radius, fxStrokePaint)
        val diag = radius * 0.46f
        fxStrokePaint.strokeWidth = (radius * 0.10f).coerceAtLeast(0.9f)
        canvas.drawLine(cx - diag, cy - diag, cx + diag, cy + diag, fxStrokePaint)
        canvas.drawLine(cx - diag, cy + diag, cx + diag, cy - diag, fxStrokePaint)
    }

    private fun hsvToRgb(hue: Float, sat: Float, value: Float): Int {
        hsvScratch[0] = ((hue % 360f) + 360f) % 360f
        hsvScratch[1] = sat.coerceIn(0f, 1f)
        hsvScratch[2] = value.coerceIn(0f, 1f)
        return Color.HSVToColor(hsvScratch)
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
