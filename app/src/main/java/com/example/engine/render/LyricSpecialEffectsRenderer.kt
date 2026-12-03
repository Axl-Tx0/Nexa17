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
import kotlin.math.sin

/**
 * Modular special-effects renderer for NEXA17's advanced subtitle effects:
 * - GLITCH_RGB: chromatic split, horizontal glitch slices & scanlines
 * - ELECTRIC_LIGHTNING: procedural branching plasma lightning arcs & sparks
 * - CHROME_SHINE: 3D metallic extrusion, horizon chrome reflection & animated specular gleam
 * - NEON_PULSE: dual-tube pulsing neon sign with hot white inner filament
 * - WAVE_FLOAT: smooth per-character sinusoidal wave motion & floating aura motes
 * - TYPEWRITER: vocal-synced letter-by-letter reveal with live blinking arcade cursor
 *
 * Works 100% identically in Compose Live Preview and Media3 Transformer MP4 export.
 */
class LyricSpecialEffectsRenderer {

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

    private val fxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
    }

    private val rectPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val boltPath = Path()
    private val branchPath = Path()
    private val tempRect = RectF()

    private val extendedEffects = LyricSpecialEffectsExtended()
    private val proEffects = LyricSpecialEffectsPro()

    fun handlesAnimation(animation: SubtitleAnimation): Boolean = when (animation) {
        SubtitleAnimation.GLITCH_RGB,
        SubtitleAnimation.ELECTRIC_LIGHTNING,
        SubtitleAnimation.CHROME_SHINE,
        SubtitleAnimation.NEON_PULSE,
        SubtitleAnimation.WAVE_FLOAT,
        SubtitleAnimation.TYPEWRITER -> true
        else -> extendedEffects.handles(animation) || proEffects.handles(animation)
    }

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
        proEffects.drawBackdrop(
            canvas, width, blockTopY, blockHeight, widestLine,
            referenceScale, style, effectTimeMs, alphaFactor
        )
    }

    fun drawSpecialEffectLines(
        canvas: Canvas,
        width: Float,
        lines: List<List<WordTiming>>,
        spaceWidth: Float,
        blockTopY: Float,
        lineHeight: Float,
        fontMetrics: Paint.FontMetrics,
        capHeightPx: Float,
        typeface: Typeface,
        textSizePx: Float,
        letterSpacing: Float,
        referenceScale: Float,
        style: SubtitleStyle,
        timeMs: Long,
        effectTimeMs: Long,
        phraseElapsed: Long,
        baseAlphaFactor: Float
    ) {
        if (baseAlphaFactor <= 0.01f) return

        configureBasePaints(typeface, textSizePx, letterSpacing, style, referenceScale)

        when (style.animation) {
            SubtitleAnimation.GLITCH_RGB -> drawGlitchRgb(
                canvas, width, lines, blockTopY, lineHeight, fontMetrics, capHeightPx,
                referenceScale, style, timeMs, effectTimeMs, phraseElapsed, baseAlphaFactor
            )
            SubtitleAnimation.ELECTRIC_LIGHTNING -> drawElectricLightning(
                canvas, width, lines, blockTopY, lineHeight, fontMetrics, capHeightPx,
                referenceScale, style, effectTimeMs, phraseElapsed, baseAlphaFactor
            )
            SubtitleAnimation.CHROME_SHINE -> drawChromeShine(
                canvas, width, lines, blockTopY, lineHeight, fontMetrics, capHeightPx,
                referenceScale, style, effectTimeMs, phraseElapsed, baseAlphaFactor
            )
            SubtitleAnimation.NEON_PULSE -> drawNeonPulse(
                canvas, width, lines, blockTopY, lineHeight, fontMetrics, capHeightPx,
                referenceScale, style, effectTimeMs, baseAlphaFactor
            )
            SubtitleAnimation.WAVE_FLOAT -> drawWaveFloat(
                canvas, width, lines, blockTopY, lineHeight, fontMetrics, capHeightPx,
                referenceScale, style, effectTimeMs, baseAlphaFactor
            )
            SubtitleAnimation.TYPEWRITER -> drawTypewriter(
                canvas, width, lines, spaceWidth, blockTopY, lineHeight, fontMetrics, capHeightPx,
                referenceScale, style, timeMs, effectTimeMs, baseAlphaFactor
            )
            else -> if (extendedEffects.handles(style.animation)) {
                extendedEffects.draw(
                    canvas, width, lines, blockTopY, lineHeight, fontMetrics, capHeightPx,
                    typeface, textSizePx, letterSpacing, referenceScale, style,
                    (effectTimeMs * style.effectSpeed.coerceIn(0.4f, 2.2f)).toLong(),
                    phraseElapsed, baseAlphaFactor
                )
            } else if (proEffects.handles(style.animation)) {
                proEffects.draw(
                    canvas, width, lines, blockTopY, lineHeight, fontMetrics, capHeightPx,
                    typeface, textSizePx, letterSpacing, referenceScale, style,
                    effectTimeMs, baseAlphaFactor
                )
            }
        }

        fillPaint.textSkewX = 0f
        strokePaint.textSkewX = 0f
        fillPaint.shader = null
        fillPaint.clearShadowLayer()
        strokePaint.clearShadowLayer()
    }

    private fun configureBasePaints(
        typeface: Typeface,
        textSizePx: Float,
        letterSpacing: Float,
        style: SubtitleStyle,
        referenceScale: Float
    ) {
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
    }

    // =========================================================================
    // 1. GLITCH RGB: Chromatic Split + Horizontal Slice Jitter + Scanlines
    // =========================================================================
    private fun drawGlitchRgb(
        canvas: Canvas,
        width: Float,
        lines: List<List<WordTiming>>,
        blockTopY: Float,
        lineHeight: Float,
        fontMetrics: Paint.FontMetrics,
        capHeightPx: Float,
        referenceScale: Float,
        style: SubtitleStyle,
        timeMs: Long,
        effectTimeMs: Long,
        phraseElapsed: Long,
        alphaFactor: Float
    ) {
        val tick = effectTimeMs / 48L
        val phaseInCycle = effectTimeMs % 820L
        val isBurst = phraseElapsed < 150L || phaseInCycle < 145L || (phaseInCycle in 430L..490L)
        val jitterSign = if (pseudoRand(tick, 1) > 0.5f) 1f else -1f
        val splitPx = (if (isBurst) 5.5f + pseudoRand(tick, 2) * 7.5f else 2.2f) * referenceScale
        val jitterY = if (isBurst) (pseudoRand(tick, 3) - 0.5f) * 3.5f * referenceScale else 0f

        val cyanColor = applyAlpha(0xDD00F5FF.toInt(), alphaFactor)
        val magentaColor = applyAlpha(0xDDFF0055.toInt(), alphaFactor)
        val mainColor = applyAlpha(style.primaryColorArgb.toInt(), alphaFactor)
        val outlineColor = applyAlpha(style.outlineColorArgb.toInt(), alphaFactor)

        lines.forEachIndexed { lineIdx, lineWords ->
            val lineText = lineWords.joinToString(" ") { it.text }
            val lineW = fillPaint.measureText(lineText)
            val startX = (width - lineW) / 2f
            val baselineY = blockTopY + lineIdx * lineHeight - fontMetrics.ascent

            // Chromatic aberration RGB split layers
            fillPaint.clearShadowLayer()
            fillPaint.color = cyanColor
            canvas.drawText(lineText, startX - splitPx * jitterSign, baselineY - jitterY * 0.5f, fillPaint)

            fillPaint.color = magentaColor
            canvas.drawText(lineText, startX + splitPx * jitterSign, baselineY + jitterY * 0.5f, fillPaint)

            // Main outline & primary body
            if (style.outlineEnabled && style.outlineWidthDp > 0.2f) {
                strokePaint.color = outlineColor
                canvas.drawText(lineText, startX, baselineY, strokePaint)
            }
            fillPaint.color = mainColor
            canvas.drawText(lineText, startX, baselineY, fillPaint)

            // Displaced horizontal glitch slice strips during bursts
            if (isBurst) {
                val topY = baselineY - capHeightPx * 1.05f
                val sliceCount = 3
                for (s in 0 until sliceCount) {
                    val sFrac = pseudoRand(tick + lineIdx * 13L, 10 + s)
                    val sliceY = topY + sFrac * capHeightPx * 0.92f
                    val sliceH = (capHeightPx * (0.12f + pseudoRand(tick, 20 + s) * 0.14f)).coerceAtLeast(3f)
                    val shiftX = (pseudoRand(tick + lineIdx * 7L, 30 + s) - 0.5f) * 26f * referenceScale

                    canvas.save()
                    canvas.clipRect(0f, sliceY, width, sliceY + sliceH)
                    fillPaint.color = if (s % 2 == 0) cyanColor else mainColor
                    canvas.drawText(lineText, startX + shiftX, baselineY, fillPaint)
                    canvas.restore()
                }

                // Crisp neon scanline accents
                val barY = topY + pseudoRand(tick, 41) * capHeightPx
                val barW = lineW * (0.35f + pseudoRand(tick, 42) * 0.55f)
                val barX = startX + (lineW - barW) * pseudoRand(tick, 43)
                rectPaint.color = if (tick % 2L == 0L) cyanColor else magentaColor
                canvas.drawRect(barX, barY, barX + barW, barY + (2.2f * referenceScale).coerceAtLeast(1.5f), rectPaint)
            }
        }
    }

    // =========================================================================
    // 2. ELECTRIC LIGHTNING: Procedural Jagged Plasma Arcs + Voltage Glow
    // =========================================================================
    private fun drawElectricLightning(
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
        val boltStep = effectTimeMs / 62L
        val voltagePulse = 0.85f + 0.15f * sin(effectTimeMs / 45f)
        val punch = (phraseElapsed / 100f).coerceIn(0f, 1f)
        val scale = 0.94f + 0.06f * (1f - (1f - punch) * (1f - punch))

        val primaryRgb = style.primaryColorArgb.toInt()
        val highlightRgb = style.highlightColorArgb.toInt()
        val outlineColor = applyAlpha(style.outlineColorArgb.toInt(), alphaFactor)

        lines.forEachIndexed { lineIdx, lineWords ->
            val lineText = lineWords.joinToString(" ") { it.text }
            val lineW = fillPaint.measureText(lineText)
            val startX = (width - lineW) / 2f
            val baselineY = blockTopY + lineIdx * lineHeight - fontMetrics.ascent
            val topY = baselineY - capHeightPx

            canvas.save()
            if (scale != 1f) {
                canvas.scale(scale, scale, width / 2f, baselineY - capHeightPx * 0.5f)
            }

            // High-voltage outer electric halo
            strokePaint.color = applyAlpha(highlightRgb, alphaFactor * 0.85f * voltagePulse)
            strokePaint.strokeWidth = (style.outlineWidthDp * 3.0f * referenceScale).coerceAtLeast(5f * referenceScale)
            strokePaint.setShadowLayer(
                (14f * referenceScale * voltagePulse).coerceAtLeast(4f),
                0f,
                0f,
                applyAlpha(highlightRgb, alphaFactor)
            )
            canvas.drawText(lineText, startX, baselineY, strokePaint)
            strokePaint.clearShadowLayer()

            // Crisp dark inner outline
            if (style.outlineEnabled && style.outlineWidthDp > 0.2f) {
                strokePaint.strokeWidth = (style.outlineWidthDp * 1.9f * referenceScale).coerceAtLeast(2.4f * referenceScale)
                strokePaint.color = outlineColor
                canvas.drawText(lineText, startX, baselineY, strokePaint)
            }

            // Charged ice-electric vertical gradient fill
            fillPaint.shader = LinearGradient(
                0f,
                topY,
                0f,
                baselineY + fontMetrics.descent * 0.2f,
                intArrayOf(
                    applyAlpha(0xFFFFFFFF.toInt(), alphaFactor),
                    applyAlpha(primaryRgb, alphaFactor),
                    applyAlpha(highlightRgb, alphaFactor)
                ),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP
            )
            fillPaint.color = Color.WHITE
            canvas.drawText(lineText, startX, baselineY, fillPaint)
            fillPaint.shader = null

            // Procedural jagged lightning arcs crackling across & above the line
            val boltCount = 3
            for (b in 0 until boltCount) {
                val seed = boltStep * 31L + lineIdx * 17L + b * 97L
                val segStartFrac = pseudoRand(seed, 1) * 0.45f
                val segSpanFrac = 0.28f + pseudoRand(seed, 2) * 0.45f
                val x0 = startX + lineW * segStartFrac
                val x1 = startX + lineW * (segStartFrac + segSpanFrac).coerceAtMost(1.04f)
                val y0 = topY + pseudoRand(seed, 3) * capHeightPx * 0.95f
                val y1 = topY + pseudoRand(seed, 4) * capHeightPx * 0.95f

                boltPath.reset()
                branchPath.reset()
                boltPath.moveTo(x0, y0)
                val segments = 7
                var prevX = x0
                var prevY = y0
                for (s in 1..segments) {
                    val t = s.toFloat() / segments.toFloat()
                    val jagY = if (s == segments) 0f else (pseudoRand(seed, 10 + s) - 0.5f) * capHeightPx * 0.72f
                    val jagX = if (s == segments) 0f else (pseudoRand(seed, 20 + s) - 0.5f) * 14f * referenceScale
                    val nx = x0 + (x1 - x0) * t + jagX
                    val ny = y0 + (y1 - y0) * t + jagY
                    boltPath.lineTo(nx, ny)

                    // Occasional electric fork branch
                    if (s == 3 || s == 5) {
                        val bdx = (pseudoRand(seed, 30 + s) - 0.5f) * 34f * referenceScale
                        val bdy = (pseudoRand(seed, 40 + s) - 0.5f) * capHeightPx * 0.65f
                        branchPath.moveTo(nx, ny)
                        branchPath.lineTo(nx + bdx * 0.55f, ny + bdy * 0.55f + (pseudoRand(seed, 50 + s) - 0.5f) * 8f)
                        branchPath.lineTo(nx + bdx, ny + bdy)
                    }
                    prevX = nx
                    prevY = ny
                }

                // Wide outer blue glow stroke
                fxPaint.strokeWidth = (6.5f * referenceScale).coerceAtLeast(3f)
                fxPaint.color = applyAlpha(highlightRgb, alphaFactor * 0.42f)
                canvas.drawPath(boltPath, fxPaint)

                // Mid cyan plasma stroke
                fxPaint.strokeWidth = (3.0f * referenceScale).coerceAtLeast(1.8f)
                fxPaint.color = applyAlpha(0xFF7CE8FF.toInt(), alphaFactor * 0.88f)
                canvas.drawPath(boltPath, fxPaint)
                canvas.drawPath(branchPath, fxPaint)

                // Razor-thin white-hot core
                fxPaint.strokeWidth = (1.35f * referenceScale).coerceAtLeast(1f)
                fxPaint.color = applyAlpha(0xFFFFFFFF.toInt(), alphaFactor)
                canvas.drawPath(boltPath, fxPaint)

                // Spark node at endpoint
                rectPaint.color = applyAlpha(0xFFFFFFFF.toInt(), alphaFactor * 0.92f)
                canvas.drawCircle(prevX, prevY, (2.4f * referenceScale).coerceAtLeast(1.4f), rectPaint)
            }

            canvas.restore()
        }
    }

    // =========================================================================
    // 3. CHROME 3D: Metallic Extrusion + Horizon Chrome Gradient + Specular Glint
    // =========================================================================
    private fun drawChromeShine(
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
        val punch = (phraseElapsed / 140f).coerceIn(0f, 1f)
        val scale = 0.96f + 0.04f * (1f - (1f - punch) * (1f - punch))
        val sweepCycle = ((effectTimeMs % 2400L).toFloat() / 2400f)

        val outlineColor = applyAlpha(style.outlineColorArgb.toInt(), alphaFactor)
        val highlightRgb = style.highlightColorArgb.toInt()

        lines.forEachIndexed { lineIdx, lineWords ->
            val lineText = lineWords.joinToString(" ") { it.text }
            val lineW = fillPaint.measureText(lineText)
            val startX = (width - lineW) / 2f
            val baselineY = blockTopY + lineIdx * lineHeight - fontMetrics.ascent
            val topY = baselineY - capHeightPx

            canvas.save()
            if (scale != 1f) {
                canvas.scale(scale, scale, width / 2f, baselineY - capHeightPx * 0.45f)
            }

            // 3D Extruded metallic bevel stack (5 stepped depth slices)
            val extrudeSteps = 5
            for (step in extrudeSteps downTo 1) {
                val frac = step.toFloat() / extrudeSteps.toFloat()
                val dx = step * 1.15f * referenceScale
                val dy = step * 1.55f * referenceScale
                val bevelTone = lerpColor(0xFF475569.toInt(), 0xFF060B14.toInt(), frac)
                fillPaint.shader = null
                fillPaint.color = applyAlpha(bevelTone, alphaFactor * 0.95f)
                canvas.drawText(lineText, startX + dx, baselineY + dy, fillPaint)
            }

            // Defined dark metallic border
            if (style.outlineEnabled && style.outlineWidthDp > 0.2f) {
                strokePaint.color = outlineColor
                canvas.drawText(lineText, startX, baselineY, strokePaint)
            }

            // Authentic Y2K Horizon Chrome vertical reflection gradient
            fillPaint.shader = LinearGradient(
                0f,
                topY,
                0f,
                baselineY + fontMetrics.descent * 0.18f,
                intArrayOf(
                    applyAlpha(0xFFFFFFFF.toInt(), alphaFactor),
                    applyAlpha(0xFFD6EEFF.toInt(), alphaFactor),
                    applyAlpha(lerpColor(0xFF475569.toInt(), highlightRgb, 0.35f), alphaFactor),
                    applyAlpha(0xFF1E293B.toInt(), alphaFactor),
                    applyAlpha(0xFFE2E8F0.toInt(), alphaFactor),
                    applyAlpha(0xFFFFFFFF.toInt(), alphaFactor)
                ),
                floatArrayOf(0f, 0.30f, 0.49f, 0.54f, 0.78f, 1f),
                Shader.TileMode.CLAMP
            )
            fillPaint.color = Color.WHITE
            canvas.drawText(lineText, startX, baselineY, fillPaint)

            // Animated diagonal specular chrome light sweep across the text
            val sweepPos = startX - lineW * 0.35f + (lineW * 1.70f) * sweepCycle
            val bandW = (capHeightPx * 0.95f).coerceAtLeast(28f)
            fillPaint.shader = LinearGradient(
                sweepPos - bandW,
                topY,
                sweepPos + bandW,
                baselineY,
                intArrayOf(
                    0x00FFFFFF,
                    applyAlpha(0xD9FFFFFF.toInt(), alphaFactor),
                    0x00FFFFFF
                ),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawText(lineText, startX, baselineY, fillPaint)
            fillPaint.shader = null

            // Subtle 4-point metallic star glint riding the specular highlight along top crown
            if (sweepCycle in 0.12f..0.88f) {
                val glintX = (startX + lineW * ((sweepCycle - 0.12f) / 0.76f)).coerceIn(startX, startX + lineW)
                val glintY = topY + capHeightPx * 0.16f
                val glintPulse = sin(((sweepCycle - 0.12f) / 0.76f) * PI.toFloat()).coerceIn(0f, 1f)
                drawStarGlint(canvas, glintX, glintY, capHeightPx * 0.24f * glintPulse, alphaFactor * glintPulse)
            }

            canvas.restore()
        }
    }

    // =========================================================================
    // 4. NEON PULSE: Dual-Tube Glowing Synthwave Neon Sign
    // =========================================================================
    private fun drawNeonPulse(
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
        // Smooth breathing glow + occasional authentic neon tube hum micro-flicker
        val humTick = effectTimeMs / 55L
        val microDip = if (pseudoRand(humTick, 7) > 0.94f) 0.76f else 1f
        val pulse = (0.86f + 0.14f * sin(t * 4.4f)) * microDip

        val neonTubeRgb = style.highlightColorArgb.toInt()
        val hotCoreRgb = lerpColor(style.primaryColorArgb.toInt(), 0xFFFFFFFF.toInt(), 0.72f)

        lines.forEachIndexed { lineIdx, lineWords ->
            val lineText = lineWords.joinToString(" ") { it.text }
            val lineW = fillPaint.measureText(lineText)
            val startX = (width - lineW) / 2f
            val baselineY = blockTopY + lineIdx * lineHeight - fontMetrics.ascent

            // 1. Dark glass mount drop shadow
            if (style.shadowEnabled) {
                fillPaint.clearShadowLayer()
                fillPaint.color = applyAlpha(0xA603040A.toInt(), alphaFactor)
                canvas.drawText(lineText, startX + 2.5f * referenceScale, baselineY + 4.5f * referenceScale, fillPaint)
            }

            // 2. Wide outer neon bloom aura
            strokePaint.strokeWidth = (style.outlineWidthDp * 3.4f * referenceScale).coerceAtLeast(6f * referenceScale)
            strokePaint.color = applyAlpha(neonTubeRgb, alphaFactor * 0.42f * pulse)
            strokePaint.setShadowLayer(
                (style.shadowRadiusDp * 1.45f * referenceScale * pulse).coerceAtLeast(6f),
                0f,
                0f,
                applyAlpha(neonTubeRgb, alphaFactor * 0.92f * pulse)
            )
            canvas.drawText(lineText, startX, baselineY, strokePaint)

            // 3. Vivid mid neon glass tube
            strokePaint.clearShadowLayer()
            strokePaint.strokeWidth = (style.outlineWidthDp * 1.65f * referenceScale).coerceAtLeast(2.8f * referenceScale)
            strokePaint.color = applyAlpha(neonTubeRgb, alphaFactor * 0.95f * pulse)
            canvas.drawText(lineText, startX, baselineY, strokePaint)

            // 4. White-hot luminous inner filament core
            fillPaint.setShadowLayer(
                (5f * referenceScale * pulse).coerceAtLeast(2f),
                0f,
                0f,
                applyAlpha(neonTubeRgb, alphaFactor)
            )
            fillPaint.color = applyAlpha(hotCoreRgb, alphaFactor * pulse)
            canvas.drawText(lineText, startX, baselineY, fillPaint)
            fillPaint.clearShadowLayer()
        }
    }

    // =========================================================================
    // 5. WAVE FLOAT: Smooth Per-Character Floating Wave + Soft Aura Motes
    // =========================================================================
    private fun drawWaveFloat(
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
        val waveAmp = (capHeightPx * 0.14f).coerceAtLeast(3.5f)
        val primaryRgb = style.primaryColorArgb.toInt()
        val highlightRgb = style.highlightColorArgb.toInt()
        val outlineColor = applyAlpha(style.outlineColorArgb.toInt(), alphaFactor)

        var globalCharIdx = 0
        lines.forEachIndexed { lineIdx, lineWords ->
            val lineText = lineWords.joinToString(" ") { it.text }
            val lineW = fillPaint.measureText(lineText)
            var cursorX = (width - lineW) / 2f
            val baseBaselineY = blockTopY + lineIdx * lineHeight - fontMetrics.ascent

            // Delicate floating dreamy light motes around the line
            for (m in 0 until 6) {
                val mPhase = (t * (0.35f + m * 0.08f) + m * 0.27f + lineIdx * 0.4f) % 1f
                val mx = cursorX + lineW * ((m + 0.5f) / 6f) + sin(t * 2.1f + m * 1.7f) * 14f * referenceScale
                val my = baseBaselineY - capHeightPx * 0.35f - mPhase * capHeightPx * 0.85f
                val mAlpha = sin(mPhase * PI.toFloat()).coerceIn(0f, 1f) * alphaFactor
                rectPaint.color = applyAlpha(highlightRgb, mAlpha * 0.45f)
                canvas.drawCircle(mx, my, (3.2f * referenceScale).coerceAtLeast(1.8f), rectPaint)
                rectPaint.color = applyAlpha(0xFFFFFFFF.toInt(), mAlpha * 0.78f)
                canvas.drawCircle(mx, my, (1.4f * referenceScale).coerceAtLeast(1f), rectPaint)
            }

            lineText.forEach { ch ->
                val charStr = ch.toString()
                val charW = fillPaint.measureText(charStr)
                if (!ch.isWhitespace()) {
                    val dy = sin(t * 4.2f + globalCharIdx * 0.55f) * waveAmp
                    val tiltDeg = cos(t * 4.2f + globalCharIdx * 0.55f) * 3.2f
                    val charBaselineY = baseBaselineY + dy

                    canvas.save()
                    canvas.rotate(tiltDeg, cursorX + charW / 2f, charBaselineY - capHeightPx * 0.4f)

                    if (style.outlineEnabled && style.outlineWidthDp > 0.2f) {
                        strokePaint.color = outlineColor
                        canvas.drawText(charStr, cursorX, charBaselineY, strokePaint)
                    }

                    if (style.shadowEnabled) {
                        fillPaint.setShadowLayer(
                            (style.shadowRadiusDp * 1.2f * referenceScale).coerceAtLeast(3f),
                            0f,
                            2f * referenceScale,
                            applyAlpha(highlightRgb, alphaFactor * 0.85f)
                        )
                    } else {
                        fillPaint.clearShadowLayer()
                    }

                    fillPaint.shader = LinearGradient(
                        0f,
                        charBaselineY - capHeightPx,
                        0f,
                        charBaselineY + fontMetrics.descent * 0.2f,
                        intArrayOf(
                            applyAlpha(primaryRgb, alphaFactor),
                            applyAlpha(lerpColor(primaryRgb, highlightRgb, 0.72f), alphaFactor)
                        ),
                        null,
                        Shader.TileMode.CLAMP
                    )
                    fillPaint.color = Color.WHITE
                    canvas.drawText(charStr, cursorX, charBaselineY, fillPaint)
                    fillPaint.shader = null
                    canvas.restore()
                }
                cursorX += charW
                globalCharIdx++
            }
        }
    }

    // =========================================================================
    // 6. TYPEWRITER: Vocal-Synced Character-by-Character Reveal + Live Cursor
    // =========================================================================
    private fun drawTypewriter(
        canvas: Canvas,
        width: Float,
        lines: List<List<WordTiming>>,
        spaceWidth: Float,
        blockTopY: Float,
        lineHeight: Float,
        fontMetrics: Paint.FontMetrics,
        capHeightPx: Float,
        referenceScale: Float,
        style: SubtitleStyle,
        timeMs: Long,
        effectTimeMs: Long,
        alphaFactor: Float
    ) {
        val cursorVisible = ((effectTimeMs / 240L) % 2L) == 0L
        val primaryColor = applyAlpha(style.primaryColorArgb.toInt(), alphaFactor)
        val highlightColor = applyAlpha(style.highlightColorArgb.toInt(), alphaFactor)
        val outlineColor = applyAlpha(style.outlineColorArgb.toInt(), alphaFactor)
        val shadowBlockColor = applyAlpha(0xE6040710.toInt(), alphaFactor)
        val shadowShift = (3.4f * referenceScale).coerceAtLeast(2f)

        // Track which line holds the active typing caret
        var activeCursorLineIdx = 0
        lines.forEachIndexed { idx, lineWords ->
            if (lineWords.any { timeMs >= it.startMs }) {
                activeCursorLineIdx = idx
            }
        }

        lines.forEachIndexed { lineIdx, lineWords ->
            val fullLineText = lineWords.joinToString(" ") { it.text }
            val fullLineW = fillPaint.measureText(fullLineText)
            val startX = (width - fullLineW) / 2f
            val baselineY = blockTopY + lineIdx * lineHeight - fontMetrics.ascent

            val revealedBuilder = StringBuilder()
            lineWords.forEachIndexed { wIdx, word ->
                val visibleChars = when {
                    timeMs >= word.endMs -> word.text.length
                    timeMs < word.startMs -> 0
                    else -> {
                        val span = (word.endMs - word.startMs).coerceAtLeast(1L)
                        val frac = ((timeMs - word.startMs).toFloat() / span.toFloat()).coerceIn(0f, 1f)
                        (frac * word.text.length + 0.55f).toInt().coerceIn(1, word.text.length)
                    }
                }
                if (visibleChars > 0) {
                    if (revealedBuilder.isNotEmpty()) revealedBuilder.append(' ')
                    revealedBuilder.append(word.text.substring(0, visibleChars))
                } else if (wIdx == 0 && lineIdx == 0 && revealedBuilder.isEmpty()) {
                    // Always keep at least a caret ready at phrase start
                }
            }

            val visibleText = revealedBuilder.toString()
            if (visibleText.isNotEmpty()) {
                // Retro crisp block shadow
                if (style.shadowEnabled) {
                    fillPaint.clearShadowLayer()
                    fillPaint.color = shadowBlockColor
                    canvas.drawText(visibleText, startX + shadowShift, baselineY + shadowShift, fillPaint)
                }

                // Crisp outline
                if (style.outlineEnabled && style.outlineWidthDp > 0.2f) {
                    strokePaint.color = outlineColor
                    canvas.drawText(visibleText, startX, baselineY, strokePaint)
                }

                // Primary arcade/typewriter fill
                fillPaint.color = primaryColor
                canvas.drawText(visibleText, startX, baselineY, fillPaint)
            }

            // Live blinking glowing cursor block right after the active typed character
            if (lineIdx == activeCursorLineIdx && cursorVisible) {
                val revealedW = if (visibleText.isEmpty()) 0f else fillPaint.measureText(visibleText)
                val caretX = startX + revealedW + (spaceWidth * 0.28f).coerceAtLeast(4f * referenceScale)
                val caretW = (capHeightPx * 0.44f).coerceAtLeast(5f * referenceScale)
                val caretTop = baselineY - capHeightPx * 0.92f
                val caretBot = baselineY + fontMetrics.descent * 0.15f
                tempRect.set(caretX, caretTop, caretX + caretW, caretBot)
                rectPaint.color = highlightColor
                canvas.drawRoundRect(tempRect, 2.5f * referenceScale, 2.5f * referenceScale, rectPaint)
            }
        }
    }

    private fun drawStarGlint(canvas: Canvas, cx: Float, cy: Float, radius: Float, alpha: Float) {
        if (radius <= 1f || alpha <= 0.05f) return
        fxPaint.color = applyAlpha(0xFFFFFFFF.toInt(), alpha)
        fxPaint.strokeWidth = (radius * 0.16f).coerceAtLeast(1.2f)
        canvas.drawLine(cx - radius, cy, cx + radius, cy, fxPaint)
        canvas.drawLine(cx, cy - radius, cx, cy + radius, fxPaint)
        val diag = radius * 0.48f
        fxPaint.strokeWidth = (radius * 0.10f).coerceAtLeast(1f)
        canvas.drawLine(cx - diag, cy - diag, cx + diag, cy + diag, fxPaint)
        canvas.drawLine(cx - diag, cy + diag, cx + diag, cy - diag, fxPaint)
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
