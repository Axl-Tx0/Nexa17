package com.example.engine.render

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.example.domain.model.LyricPhrase
import com.example.domain.model.SubtitleAnimation
import com.example.domain.model.SubtitleFont
import com.example.domain.model.SubtitlePreset
import com.example.domain.model.SubtitleStyle
import com.example.domain.model.WordTiming
import com.example.engine.sync.SyncValidator
import kotlin.math.PI
import kotlin.math.sin

/**
 * Shared high-precision lyric renderer used identically in live Compose preview
 * and in Media3 Transformer BitmapOverlay MP4 export (100% WYSIWYG).
 */
class LyricFrameRenderer(private val context: Context) {

    private val typefaceCache = mutableMapOf<SubtitleFont, Typeface>()
    private val flameEngine = FlameTextEngine()
    private val specialEffectsRenderer = LyricSpecialEffectsRenderer()
    private val cinematicLyricsRenderer = CinematicLyricsRenderer()
    private val invertedBoldRenderer = InvertedBoldRenderer()

    companion object {
        private val WHITESPACE_REGEX = Regex("\\s+")
    }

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

    private val outerGlowStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
        textAlign = Paint.Align.LEFT
    }

    private val dropShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
        style = Paint.Style.FILL_AND_STROKE
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
        textAlign = Paint.Align.LEFT
    }

    private val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val watermarkFillPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
        style = Paint.Style.FILL
        textAlign = Paint.Align.LEFT
    }

    private val watermarkStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
        textAlign = Paint.Align.LEFT
    }

    private val pillRect = RectF()

    private fun resolveTypeface(font: SubtitleFont): Typeface {
        return typefaceCache.getOrPut(font) {
            runCatching { ResourcesCompat.getFont(context, font.fontRes) }.getOrNull()
                ?: Typeface.DEFAULT_BOLD
        }
    }

    fun release() {
        flameEngine.release()
    }

    fun drawFrame(
        canvas: Canvas,
        width: Float,
        height: Float,
        timeMs: Long,
        phrases: List<LyricPhrase>,
        style: SubtitleStyle,
        demoFallbackText: String? = null,
        demoFallbackSpanish: String? = null,
        effectTimeMs: Long = timeMs,
        showWatermark: Boolean = false
    ) {
        if (width <= 0f || height <= 0f) return

        val activePhrase = findActivePhrase(phrases, timeMs)
            ?: if (demoFallbackText != null) {
                val primaryTokens = demoFallbackText.split(WHITESPACE_REGEX).filter { it.isNotBlank() }
                val primarySpan = 3400L
                val primaryDemoWords = primaryTokens.mapIndexed { idx, w ->
                    val ws = (primarySpan * idx) / primaryTokens.size.coerceAtLeast(1)
                    val we = (primarySpan * (idx + 1)) / primaryTokens.size.coerceAtLeast(1)
                    WordTiming(text = w, startMs = ws, endMs = we)
                }
                val cleanEs = demoFallbackSpanish?.trim()?.takeIf { it.isNotBlank() }
                val esDemoWords = if (cleanEs != null) {
                    SyncValidator.alignTranslationWordsToPrimary(
                        translationText = cleanEs,
                        primaryWords = primaryDemoWords,
                        phraseStartMs = 0L,
                        phraseEndMs = 3600L
                    )
                } else {
                    emptyList()
                }
                LyricPhrase(
                    text = demoFallbackText,
                    startMs = 0L,
                    endMs = 3600L,
                    words = primaryDemoWords,
                    translationText = cleanEs,
                    translationWords = esDemoWords
                )
            } else {
                null
            }

        if (activePhrase != null) {
            drawActivePhrase(
                canvas = canvas,
                width = width,
                height = height,
                timeMs = timeMs,
                activePhrase = activePhrase,
                style = style,
                effectTimeMs = effectTimeMs
            )
        }

        if (showWatermark) {
            drawNexaWatermark(canvas = canvas, width = width, height = height)
        }
    }

    fun drawWatermarkOnly(canvas: Canvas, width: Float, height: Float) {
        if (width <= 0f || height <= 0f) return
        drawNexaWatermark(canvas = canvas, width = width, height = height)
    }

    private fun drawNexaWatermark(canvas: Canvas, width: Float, height: Float) {
        val referenceScale = (minOf(width, height) / 720f).coerceAtLeast(0.35f)
        val wmTypeface = resolveTypeface(SubtitleFont.PLUS_JAKARTA_SANS)
        val wmTextSize = (18f * referenceScale).coerceAtLeast(9.5f)
        val label = "Nexa17"

        watermarkStrokePaint.typeface = wmTypeface
        watermarkStrokePaint.textSize = wmTextSize
        watermarkStrokePaint.letterSpacing = 0.04f
        watermarkStrokePaint.strokeWidth = (2.2f * referenceScale).coerceAtLeast(1.2f)
        watermarkStrokePaint.color = 0x8A030712.toInt()

        watermarkFillPaint.typeface = wmTypeface
        watermarkFillPaint.textSize = wmTextSize
        watermarkFillPaint.letterSpacing = 0.04f
        watermarkFillPaint.color = 0xB8F8FAFC.toInt()

        val metrics = watermarkFillPaint.fontMetrics
        val padX = maxOf(20f * referenceScale, width * 0.036f)
        val padBottom = maxOf(18f * referenceScale, height * 0.030f)
        val baselineY = height - padBottom - metrics.descent

        canvas.drawText(label, padX, baselineY, watermarkStrokePaint)
        canvas.drawText(label, padX, baselineY, watermarkFillPaint)
    }

    private fun drawActivePhrase(
        canvas: Canvas,
        width: Float,
        height: Float,
        timeMs: Long,
        activePhrase: LyricPhrase,
        style: SubtitleStyle,
        effectTimeMs: Long
    ) {
        val isFlamePro = style.isFlameProActive
        if (style.isCinematicLyricsActive) {
            val cinematicWords = if (activePhrase.words.isNotEmpty()) {
                activePhrase.words
            } else {
                activePhrase.text.split(WHITESPACE_REGEX).filter { it.isNotBlank() }.map { token ->
                    WordTiming(
                        text = token,
                        startMs = activePhrase.startMs,
                        endMs = activePhrase.endMs
                    )
                }
            }
            cinematicLyricsRenderer.drawCinematicPhrase(
                canvas = canvas,
                width = width,
                height = height,
                timeMs = timeMs,
                activePhrase = activePhrase,
                rawWords = cinematicWords,
                style = style,
                resolveTypeface = ::resolveTypeface
            )
            return
        }
        if (style.isInvertedBoldActive) {
            invertedBoldRenderer.drawTextMask(
                canvas = canvas,
                width = width,
                height = height,
                timeMs = timeMs,
                activePhrase = activePhrase,
                style = style,
                resolveTypeface = ::resolveTypeface,
                usePureWhiteMask = false
            )
            return
        }
        val referenceScale = (minOf(width, height) / 720f).coerceAtLeast(0.35f)
        val typeface = resolveTypeface(style.font)
        val textSizePx = style.fontSizeSp * 1.45f * referenceScale
        val textScaleX = if (isFlamePro) {
            when (style.font) {
                SubtitleFont.BEBAS_NEUE -> 0.93f
                SubtitleFont.ANTON -> 0.84f
                else -> 0.88f
            }
        } else {
            1f
        }
        val letterSpacing = when {
            isFlamePro -> style.letterSpacingEm.coerceAtLeast(0.032f)
            style.letterSpacingEm != 0.02f -> style.letterSpacingEm
            style.preset == SubtitlePreset.CINEMATIC -> 0.14f
            style.preset == SubtitlePreset.MINIMAL -> 0.03f
            else -> 0.02f
        }

        fillPaint.shader = null
        fillPaint.style = Paint.Style.FILL
        fillPaint.strokeWidth = 0f
        fillPaint.clearShadowLayer()
        fillPaint.typeface = typeface
        fillPaint.textSize = textSizePx
        fillPaint.textScaleX = textScaleX
        fillPaint.textSkewX = style.skewX
        fillPaint.letterSpacing = letterSpacing

        strokePaint.clearShadowLayer()
        strokePaint.typeface = typeface
        strokePaint.textSize = textSizePx
        strokePaint.textScaleX = textScaleX
        strokePaint.textSkewX = style.skewX
        strokePaint.letterSpacing = letterSpacing
        strokePaint.strokeWidth = style.outlineWidthDp * 2.2f * referenceScale

        val phraseElapsed = (timeMs - activePhrase.startMs).coerceAtLeast(0L)
        val phraseRemaining = (activePhrase.endMs - timeMs).coerceAtLeast(0L)
        val enterProgress = (phraseElapsed / 180f).coerceIn(0f, 1f)
        val exitProgress = (phraseRemaining / 140f).coerceIn(0f, 1f)
        val baseAlphaFactor = when {
            isFlamePro -> minOf((phraseElapsed / 80f).coerceIn(0f, 1f), (phraseRemaining / 145f).coerceIn(0f, 1f))
            style.animation == SubtitleAnimation.FADE ||
                style.animation == SubtitleAnimation.SLIDE_UP ||
                style.animation == SubtitleAnimation.GLOW ||
                style.animation == SubtitleAnimation.WAVE_FLOAT ||
                style.animation == SubtitleAnimation.NEON_PULSE ||
                style.animation == SubtitleAnimation.CHROME_SHINE ||
                style.animation == SubtitleAnimation.GOLD_LUXURY ||
                style.animation == SubtitleAnimation.RAINBOW_FLOW ||
                style.animation == SubtitleAnimation.ICE_FROST ||
                style.animation == SubtitleAnimation.MIRROR_REFLECT ||
                style.animation == SubtitleAnimation.LIQUID_MELT ||
                style.animation == SubtitleAnimation.SPOTLIGHT_SWEEP ||
                style.animation == SubtitleAnimation.ECHO_TRAIL ||
                style.animation == SubtitleAnimation.FIRE_EMBERS ||
                style.animation == SubtitleAnimation.STARDUST_GALAXY ||
                style.animation == SubtitleAnimation.CHROME_WAVE ||
                style.animation == SubtitleAnimation.DIAMOND_GLINT ||
                style.animation == SubtitleAnimation.SMOKE_MIST ||
                style.animation == SubtitleAnimation.GOLD_SPARKLE -> minOf(enterProgress, exitProgress)
            style.animation == SubtitleAnimation.POP ||
                style.animation == SubtitleAnimation.GLITCH_RGB ||
                style.animation == SubtitleAnimation.ELECTRIC_LIGHTNING ||
                style.animation == SubtitleAnimation.HOLOGRAM_SCAN ||
                style.animation == SubtitleAnimation.VHS_RETRO ||
                style.animation == SubtitleAnimation.SHAKE_BASS ||
                style.animation == SubtitleAnimation.MATRIX_RAIN ||
                style.animation == SubtitleAnimation.COMIC_HALFTONE ||
                style.animation == SubtitleAnimation.LASER_BEAM ||
                style.animation == SubtitleAnimation.CRT_SCANLINE ||
                style.animation == SubtitleAnimation.BLOOD_DRIP ||
                style.animation == SubtitleAnimation.GRAFFITI_SPRAY ||
                style.animation == SubtitleAnimation.NEON_FLICKER ||
                style.animation == SubtitleAnimation.CYBER_GRID -> minOf((phraseElapsed / 100f).coerceIn(0f, 1f), exitProgress)
            style.animation == SubtitleAnimation.TYPEWRITER -> minOf((phraseElapsed / 60f).coerceIn(0f, 1f), exitProgress)
            style.animation == SubtitleAnimation.FLAME_PRO -> minOf((phraseElapsed / 80f).coerceIn(0f, 1f), exitProgress)
            else -> 1f
        }

        val slideOffsetY = if (!isFlamePro && style.animation == SubtitleAnimation.SLIDE_UP) {
            (1f - enterProgress) * 28f * referenceScale
        } else {
            0f
        }

        val rawWords = if (activePhrase.words.isNotEmpty()) {
            activePhrase.words
        } else {
            activePhrase.text.split(WHITESPACE_REGEX).filter { it.isNotBlank() }.map { token ->
                WordTiming(
                    text = token,
                    startMs = activePhrase.startMs,
                    endMs = activePhrase.endMs
                )
            }
        }
        if (rawWords.isEmpty()) return

        val forceUpper = style.uppercase || style.preset == SubtitlePreset.FLAME_TEXT_PRO
        val displayWords = rawWords.map { word ->
            if (forceUpper) word.copy(text = word.text.uppercase()) else word
        }

        val maxLineWidth = width * 0.86f
        val spaceWidth = fillPaint.measureText(" ")
        val lines = wrapWords(displayWords, maxLineWidth, spaceWidth)
        if (lines.isEmpty()) return

        val fontMetrics = fillPaint.fontMetrics
        val capHeightPx = (-fontMetrics.ascent * 0.78f).coerceAtLeast(textSizePx * 0.68f)
        val lineHeightMultiplier = if (isFlamePro && lines.size > 1) 1.48f else 1.24f
        val lineHeight = (fontMetrics.descent - fontMetrics.ascent) * lineHeightMultiplier
        val primaryBlockHeight = lineHeight * lines.size
        val widestPrimaryLine = lines.maxOf { measureLineWidth(it, spaceWidth) }

        // Pre-measure optional Spanish translation block using the EXACT same font, tracking, skew, and effect geometry
        val spanishText = activePhrase.translationText?.trim()
        val hasSpanish = style.showSpanishSubtitle && !spanishText.isNullOrBlank()
        val subTextSize = (textSizePx * 0.72f).coerceAtLeast(18f * referenceScale)
        val subReferenceScale = referenceScale * 0.76f
        var subLines: List<List<WordTiming>> = emptyList()
        var subSpace = 0f
        var subMetrics: Paint.FontMetrics? = null
        var subCapHeightPx = subTextSize * 0.72f
        var subLineHeight = 0f
        var subBlockHeight = 0f
        var widestSubLine = 0f

        if (hasSpanish) {
            fillPaint.textSize = subTextSize
            fillPaint.textScaleX = textScaleX
            fillPaint.textSkewX = style.skewX
            fillPaint.letterSpacing = letterSpacing
            val rawSubWords = if (activePhrase.translationWords.isNotEmpty()) {
                activePhrase.translationWords
            } else {
                SyncValidator.alignTranslationWordsToPrimary(
                    translationText = spanishText!!,
                    primaryWords = rawWords,
                    phraseStartMs = activePhrase.startMs,
                    phraseEndMs = activePhrase.endMs,
                    confidence = activePhrase.confidence
                )
            }
            val displaySubWords = rawSubWords.map { w ->
                if (forceUpper) w.copy(text = w.text.uppercase()) else w
            }
            if (displaySubWords.isNotEmpty()) {
                subSpace = fillPaint.measureText(" ")
                subLines = wrapWords(displaySubWords, maxLineWidth, subSpace)
                subMetrics = fillPaint.fontMetrics
                subCapHeightPx = (-subMetrics.ascent * 0.78f).coerceAtLeast(subTextSize * 0.68f)
                val subLineHeightMultiplier = if (isFlamePro && subLines.size > 1) 1.48f else 1.24f
                subLineHeight = (subMetrics.descent - subMetrics.ascent) * subLineHeightMultiplier
                subBlockHeight = subLineHeight * subLines.size
                widestSubLine = subLines.maxOfOrNull { measureLineWidth(it, subSpace) } ?: 0f
            }
            // Restore primary paint metrics before drawing primary lines
            fillPaint.textSize = textSizePx
            fillPaint.textScaleX = textScaleX
            fillPaint.textSkewX = style.skewX
            fillPaint.letterSpacing = letterSpacing
        }

        val subGap = when {
            subLines.isEmpty() -> 0f
            isFlamePro -> maxOf(
                18f * referenceScale,
                subCapHeightPx * (0.64f + 0.34f * style.flameIntensity.coerceIn(0.25f, 1.85f))
            )
            style.animation == SubtitleAnimation.MIRROR_REFLECT ||
                style.animation == SubtitleAnimation.BLOOD_DRIP -> 22f * referenceScale
            else -> 14f * referenceScale
        }

        val combinedBlockHeight = primaryBlockHeight + (if (subLines.isNotEmpty()) subGap + subBlockHeight else 0f)
        val anchorY = height * style.verticalOffsetPercent.coerceIn(0.14f, 0.88f)
        // Reserve generous top headroom for rising flames so tips never clip at the top edge
        val minTopY = if (isFlamePro) {
            maxOf(height * 0.06f, capHeightPx * (0.78f + 0.34f * style.flameIntensity.coerceIn(0.25f, 1.85f)))
        } else {
            height * 0.06f
        }
        val maxTopY = (height - combinedBlockHeight - height * 0.05f).coerceAtLeast(minTopY)
        val blockTopY = (anchorY - combinedBlockHeight / 2f + slideOffsetY)
            .coerceIn(minTopY, maxTopY)

        // Draw optional custom style backdrop (Glass Pill, Neon Frame, Tape Strip, Cyber Bracket, Brush Swipe, Gradient Badge, Underline Glow)
        specialEffectsRenderer.drawBackdrop(
            canvas = canvas,
            width = width,
            blockTopY = blockTopY,
            blockHeight = combinedBlockHeight,
            widestLine = maxOf(widestPrimaryLine, widestSubLine),
            referenceScale = referenceScale,
            style = style,
            effectTimeMs = effectTimeMs,
            alphaFactor = baseAlphaFactor
        )

        if (isFlamePro) {
            drawFlameTextProPrimaryLines(
                canvas = canvas,
                width = width,
                lines = lines,
                spaceWidth = spaceWidth,
                blockTopY = blockTopY,
                lineHeight = lineHeight,
                fontMetrics = fontMetrics,
                capHeightPx = capHeightPx,
                typeface = typeface,
                textSizePx = textSizePx,
                textScaleX = textScaleX,
                letterSpacing = letterSpacing,
                referenceScale = referenceScale,
                style = style,
                timeMs = timeMs,
                effectTimeMs = effectTimeMs,
                phraseElapsed = phraseElapsed,
                phraseRemaining = phraseRemaining,
                baseAlphaFactor = baseAlphaFactor
            )
        } else if (specialEffectsRenderer.handlesAnimation(style.animation)) {
            specialEffectsRenderer.drawSpecialEffectLines(
                canvas = canvas,
                width = width,
                lines = lines,
                spaceWidth = spaceWidth,
                blockTopY = blockTopY,
                lineHeight = lineHeight,
                fontMetrics = fontMetrics,
                capHeightPx = capHeightPx,
                typeface = typeface,
                textSizePx = textSizePx,
                letterSpacing = letterSpacing,
                referenceScale = referenceScale,
                style = style,
                timeMs = timeMs,
                effectTimeMs = effectTimeMs,
                phraseElapsed = phraseElapsed,
                baseAlphaFactor = baseAlphaFactor
            )
        } else {
            // Subtle cinematic/minimal backdrop gradient pill enclosing BOTH English and Spanish blocks cleanly
            if (style.preset == SubtitlePreset.MINIMAL || style.preset == SubtitlePreset.CINEMATIC) {
                val widestLine = maxOf(widestPrimaryLine, widestSubLine)
                val padH = 26f * referenceScale
                val padV = 14f * referenceScale
                pillRect.set(
                    (width - widestLine) / 2f - padH,
                    blockTopY - padV,
                    (width + widestLine) / 2f + padH,
                    blockTopY + combinedBlockHeight + padV * 0.7f
                )
                pillPaint.color = if (style.preset == SubtitlePreset.MINIMAL) {
                    applyAlpha(0x8A050912.toInt(), baseAlphaFactor)
                } else {
                    applyAlpha(0x66000000.toInt(), baseAlphaFactor)
                }
                val cornerRadius = if (style.preset == SubtitlePreset.MINIMAL) 18f * referenceScale else 8f * referenceScale
                canvas.drawRoundRect(pillRect, cornerRadius, cornerRadius, pillPaint)
            }

            drawStandardPrimaryLines(
                canvas = canvas,
                width = width,
                lines = lines,
                spaceWidth = spaceWidth,
                blockTopY = blockTopY,
                lineHeight = lineHeight,
                fontMetrics = fontMetrics,
                referenceScale = referenceScale,
                style = style,
                timeMs = timeMs,
                baseAlphaFactor = baseAlphaFactor
            )
        }

        // Draw synchronized Spanish translation underneath primary lyrics using the EXACT SAME font, colors, and animated effect
        if (subLines.isNotEmpty() && subMetrics != null) {
            val subStartY = blockTopY + primaryBlockHeight + subGap
            if (isFlamePro) {
                drawFlameTextProPrimaryLines(
                    canvas = canvas,
                    width = width,
                    lines = subLines,
                    spaceWidth = subSpace,
                    blockTopY = subStartY,
                    lineHeight = subLineHeight,
                    fontMetrics = subMetrics,
                    capHeightPx = subCapHeightPx,
                    typeface = typeface,
                    textSizePx = subTextSize,
                    textScaleX = textScaleX,
                    letterSpacing = letterSpacing,
                    referenceScale = subReferenceScale,
                    style = style,
                    timeMs = timeMs,
                    effectTimeMs = effectTimeMs,
                    phraseElapsed = phraseElapsed,
                    phraseRemaining = phraseRemaining,
                    baseAlphaFactor = baseAlphaFactor
                )
            } else if (specialEffectsRenderer.handlesAnimation(style.animation)) {
                specialEffectsRenderer.drawSpecialEffectLines(
                    canvas = canvas,
                    width = width,
                    lines = subLines,
                    spaceWidth = subSpace,
                    blockTopY = subStartY,
                    lineHeight = subLineHeight,
                    fontMetrics = subMetrics,
                    capHeightPx = subCapHeightPx,
                    typeface = typeface,
                    textSizePx = subTextSize,
                    letterSpacing = letterSpacing,
                    referenceScale = subReferenceScale,
                    style = style,
                    timeMs = timeMs,
                    effectTimeMs = effectTimeMs,
                    phraseElapsed = phraseElapsed,
                    baseAlphaFactor = baseAlphaFactor
                )
            } else {
                fillPaint.shader = null
                fillPaint.style = Paint.Style.FILL
                fillPaint.strokeWidth = 0f
                fillPaint.clearShadowLayer()
                fillPaint.typeface = typeface
                fillPaint.textSize = subTextSize
                fillPaint.textScaleX = textScaleX
                fillPaint.textSkewX = style.skewX
                fillPaint.letterSpacing = letterSpacing

                strokePaint.clearShadowLayer()
                strokePaint.typeface = typeface
                strokePaint.textSize = subTextSize
                strokePaint.textScaleX = textScaleX
                strokePaint.textSkewX = style.skewX
                strokePaint.letterSpacing = letterSpacing
                strokePaint.strokeWidth = style.outlineWidthDp * 2.2f * subReferenceScale

                drawStandardPrimaryLines(
                    canvas = canvas,
                    width = width,
                    lines = subLines,
                    spaceWidth = subSpace,
                    blockTopY = subStartY,
                    lineHeight = subLineHeight,
                    fontMetrics = subMetrics,
                    referenceScale = subReferenceScale,
                    style = style,
                    timeMs = timeMs,
                    baseAlphaFactor = baseAlphaFactor
                )
            }
        }

        // Always restore default paint state cleanly
        fillPaint.shader = null
        fillPaint.style = Paint.Style.FILL
        fillPaint.strokeWidth = 0f
        fillPaint.textScaleX = 1f
        fillPaint.textSkewX = 0f
        fillPaint.clearShadowLayer()
        strokePaint.textScaleX = 1f
        strokePaint.textSkewX = 0f
        strokePaint.clearShadowLayer()
    }

    /**
     * Renders FLAME TEXT PRO primary lines faithfully matching the reference video:
     * 1) Warped glyph-flame layer with razor-sharp glowing luminous contours & dark smoky interior
     * 2) Offset dark depth shadow
     * 3) Tight luminous electric-blue outer second contour with soft glow
     * 4) Crisp defined dark inner outline preserving letter shape & open counters
     * 5) Tall condensed medium-bold celeste-to-blue vertical gradient letter fill
     * 6) Authentic enter/exit transition where the warped flame silhouette leads in & dissolves upward
     */
    private fun drawFlameTextProPrimaryLines(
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
        textScaleX: Float,
        letterSpacing: Float,
        referenceScale: Float,
        style: SubtitleStyle,
        timeMs: Long,
        effectTimeMs: Long,
        phraseElapsed: Long,
        phraseRemaining: Long,
        baseAlphaFactor: Float
    ) {
        // Authentic reference enter/exit split:
        // On enter, flames materialize first while solid letters punch in slightly after;
        // On exit, solid letters fade slightly earlier so the warped dark-core flame text briefly lingers & rises!
        val flameEnter = (phraseElapsed / 75f).coerceIn(0f, 1f)
        val flameExit = (phraseRemaining / 155f).coerceIn(0f, 1f)
        val flameAlpha = minOf(flameEnter, flameExit)

        val textEnter = ((phraseElapsed - 25f) / 105f).coerceIn(0f, 1f)
        val textExit = ((phraseRemaining - 45f) / 115f).coerceIn(0f, 1f)
        val textAlpha = minOf(textEnter, textExit)

        val extraExitRisePx = if (phraseRemaining < 155L) {
            (1f - flameExit) * capHeightPx * 0.22f
        } else {
            0f
        }

        val punchProgress = (phraseElapsed / 115f).coerceIn(0f, 1f)
        val easeOut = 1f - (1f - punchProgress) * (1f - punchProgress)
        val phraseScale = 0.95f + 0.05f * easeOut

        // Subtle fill thickening for Bebas Neue to achieve exact medium-high weight while keeping open counters
        val reinforceStrokePx = if (style.font == SubtitleFont.BEBAS_NEUE) {
            (textSizePx * 0.022f).coerceAtLeast(0.8f)
        } else {
            0f
        }

        val darkStrokeWidth = (style.outlineWidthDp * 1.95f * referenceScale).coerceAtLeast(2.4f * referenceScale) + reinforceStrokePx
        val luminousOuterWidth = darkStrokeWidth * 1.72f
        val shadowOffsetX = 2.4f * referenceScale
        val shadowOffsetY = 4.2f * referenceScale

        // Configure dedicated Flame Text Pro stroke & shadow paints
        dropShadowPaint.typeface = typeface
        dropShadowPaint.textSize = textSizePx
        dropShadowPaint.textScaleX = textScaleX
        dropShadowPaint.letterSpacing = letterSpacing
        dropShadowPaint.strokeWidth = darkStrokeWidth * 1.12f

        outerGlowStrokePaint.typeface = typeface
        outerGlowStrokePaint.textSize = textSizePx
        outerGlowStrokePaint.textScaleX = textScaleX
        outerGlowStrokePaint.letterSpacing = letterSpacing
        outerGlowStrokePaint.strokeWidth = luminousOuterWidth

        strokePaint.typeface = typeface
        strokePaint.textSize = textSizePx
        strokePaint.textScaleX = textScaleX
        strokePaint.letterSpacing = letterSpacing
        strokePaint.strokeWidth = darkStrokeWidth

        fillPaint.typeface = typeface
        fillPaint.textSize = textSizePx
        fillPaint.textScaleX = textScaleX
        fillPaint.letterSpacing = letterSpacing

        // Crisp ice-celeste to electric-blue vertical gradient matching the reference video's foreground letters
        val primaryRgb = style.primaryColorArgb.toInt()
        val highlightRgb = style.highlightColorArgb.toInt()
        val gradTop = applyAlpha(blendRgb(primaryRgb, 0xFFF0FBFF.toInt(), 0.56f), textAlpha)
        val gradUpperMid = applyAlpha(blendRgb(primaryRgb, 0xFF9BE4FF.toInt(), 0.35f), textAlpha)
        val gradLowerMid = applyAlpha(blendRgb(primaryRgb, highlightRgb, 0.56f), textAlpha)
        val gradBottom = applyAlpha(blendRgb(highlightRgb, 0xFF1454E0.toInt(), 0.24f), textAlpha)

        val darkOutlineColor = applyAlpha(
            if (style.outlineEnabled) style.outlineColorArgb.toInt() else 0xFF050C1B.toInt(),
            textAlpha
        )
        // Tight luminous blue second contour around the letters (independent of flame color selector!)
        val luminousContourColor = applyAlpha(0xFF4AC4FF.toInt(), textAlpha * 0.90f)
        val luminousHaloColor = applyAlpha(0xCC1E80FF.toInt(), textAlpha * 0.82f)
        val depthShadowColor = applyAlpha(style.shadowColorArgb.toInt(), textAlpha * 0.88f)

        lines.forEachIndexed { lineIdx, lineWords ->
            val lineText = lineWords.joinToString(" ") { it.text }
            val lineWidth = fillPaint.measureText(lineText)
            val lineStartX = (width - lineWidth) / 2f
            val baselineY = blockTopY + lineIdx * lineHeight - fontMetrics.ascent

            canvas.save()
            if (phraseScale != 1f) {
                val pivotX = width / 2f
                val pivotY = baselineY - capHeightPx * 0.45f
                canvas.scale(phraseScale, phraseScale, pivotX, pivotY)
            }

            // 1. WARPED GLYPH-FLAME LAYER rising directly off this line's letters
            if (flameAlpha > 0.01f) {
                flameEngine.drawLineFlames(
                    canvas = canvas,
                    lineText = lineText,
                    fontId = style.font.fontRes,
                    typeface = typeface,
                    textSizePx = textSizePx,
                    textScaleX = textScaleX,
                    letterSpacing = letterSpacing,
                    reinforceStrokePx = reinforceStrokePx,
                    lineStartX = lineStartX,
                    lineWidth = lineWidth,
                    baselineY = baselineY,
                    capHeightPx = capHeightPx,
                    effectTimeMs = effectTimeMs,
                    flameColorPreset = style.flameColorPreset,
                    flameCustomHexArgb = style.flameCustomHexArgb,
                    flameIntensity = style.flameIntensity,
                    flameSpeed = style.flameSpeed,
                    alphaFactor = flameAlpha,
                    extraVerticalRisePx = extraExitRisePx
                )
            }

            if (textAlpha > 0.01f) {
                // 2. OFFSET DEPTH DROP SHADOW behind every letter
                if (style.shadowEnabled) {
                    dropShadowPaint.color = depthShadowColor
                    dropShadowPaint.setShadowLayer(
                        (style.shadowRadiusDp * 0.95f * referenceScale).coerceAtLeast(2.5f),
                        shadowOffsetX * 0.6f,
                        shadowOffsetY * 0.6f,
                        applyAlpha(0xCC01040D.toInt(), textAlpha)
                    )
                    canvas.drawText(lineText, lineStartX + shadowOffsetX, baselineY + shadowOffsetY, dropShadowPaint)
                    dropShadowPaint.clearShadowLayer()
                }

                // 3. SECOND OUTER LUMINOUS BLUE CONTOUR with crisp cyan-blue radiance
                outerGlowStrokePaint.color = luminousContourColor
                outerGlowStrokePaint.setShadowLayer(
                    (5.5f * referenceScale).coerceAtLeast(2f),
                    0f,
                    0f,
                    luminousHaloColor
                )
                canvas.drawText(lineText, lineStartX, baselineY, outerGlowStrokePaint)
                outerGlowStrokePaint.clearShadowLayer()

                // 4. DEFINED DARK INNER OUTLINE (preserves sharp legibility and letter shape)
                if (style.outlineEnabled && style.outlineWidthDp > 0.2f) {
                    strokePaint.color = darkOutlineColor
                    canvas.drawText(lineText, lineStartX, baselineY, strokePaint)
                }

                // 5. ICE-CELESTE TO ELECTRIC-BLUE VERTICAL GRADIENT FILL
                val gradTopY = baselineY - capHeightPx * 1.02f
                val gradBotY = baselineY + fontMetrics.descent * 0.20f
                val baseGradient = LinearGradient(
                    0f,
                    gradTopY,
                    0f,
                    gradBotY,
                    intArrayOf(gradTop, gradUpperMid, gradLowerMid, gradBottom),
                    floatArrayOf(0f, 0.34f, 0.68f, 1f),
                    Shader.TileMode.CLAMP
                )

                fillPaint.clearShadowLayer()
                fillPaint.shader = baseGradient
                fillPaint.color = Color.WHITE
                if (reinforceStrokePx > 0f) {
                    fillPaint.style = Paint.Style.FILL_AND_STROKE
                    fillPaint.strokeWidth = reinforceStrokePx
                    fillPaint.strokeJoin = Paint.Join.ROUND
                } else {
                    fillPaint.style = Paint.Style.FILL
                    fillPaint.strokeWidth = 0f
                }
                canvas.drawText(lineText, lineStartX, baselineY, fillPaint)

                // Subtle luminance shimmer on currently spoken word without altering crisp silhouette
                var wordCursorX = lineStartX
                lineWords.forEach { word ->
                    val wordW = fillPaint.measureText(word.text)
                    val isCurrent = timeMs in word.startMs..word.endMs
                    if (isCurrent) {
                        val activeSheen = LinearGradient(
                            0f,
                            gradTopY,
                            0f,
                            gradBotY,
                            intArrayOf(
                                applyAlpha(0x3DFFFFFF, textAlpha),
                                applyAlpha(0x1E80E8FF, textAlpha),
                                applyAlpha(0x001E7BFF, textAlpha)
                            ),
                            floatArrayOf(0f, 0.45f, 1f),
                            Shader.TileMode.CLAMP
                        )
                        fillPaint.shader = activeSheen
                        canvas.drawText(word.text, wordCursorX, baselineY, fillPaint)
                    }
                    wordCursorX += wordW + spaceWidth
                }

                fillPaint.shader = null
                fillPaint.style = Paint.Style.FILL
                fillPaint.strokeWidth = 0f
            }

            canvas.restore()
        }
    }

    private fun drawStandardPrimaryLines(
        canvas: Canvas,
        width: Float,
        lines: List<List<WordTiming>>,
        spaceWidth: Float,
        blockTopY: Float,
        lineHeight: Float,
        fontMetrics: Paint.FontMetrics,
        referenceScale: Float,
        style: SubtitleStyle,
        timeMs: Long,
        baseAlphaFactor: Float
    ) {
        lines.forEachIndexed { lineIdx, lineWords ->
            val lineWidth = measureLineWidth(lineWords, spaceWidth)
            var cursorX = (width - lineWidth) / 2f
            val baselineY = blockTopY + lineIdx * lineHeight - fontMetrics.ascent

            lineWords.forEach { word ->
                val wordWidth = fillPaint.measureText(word.text)
                val isCurrent = timeMs in word.startMs..word.endMs
                val isPassed = timeMs > word.endMs
                val wordProgress = if (word.endMs > word.startMs) {
                    ((timeMs - word.startMs).toFloat() / (word.endMs - word.startMs).toFloat())
                        .coerceIn(0f, 1f)
                } else {
                    if (isCurrent || isPassed) 1f else 0f
                }

                val wordScale = when {
                    isCurrent && (style.animation == SubtitleAnimation.POP || style.preset == SubtitlePreset.TIKTOK) -> {
                        1f + 0.14f * sin(wordProgress * PI).toFloat()
                    }
                    isCurrent && style.preset == SubtitlePreset.KARAOKE -> 1.04f
                    else -> 1f
                }

                canvas.save()
                if (wordScale != 1f) {
                    val pivotX = cursorX + wordWidth / 2f
                    val pivotY = baselineY + (fontMetrics.ascent + fontMetrics.descent) / 2f
                    canvas.scale(wordScale, wordScale, pivotX, pivotY)
                }

                // TikTok active word highlight pill
                if (isCurrent && style.preset == SubtitlePreset.TIKTOK) {
                    val padX = 12f * referenceScale
                    val padY = 6f * referenceScale
                    pillRect.set(
                        cursorX - padX,
                        baselineY + fontMetrics.ascent - padY,
                        cursorX + wordWidth + padX,
                        baselineY + fontMetrics.descent + padY
                    )
                    pillPaint.color = applyAlpha(0xDD007BFF.toInt(), baseAlphaFactor)
                    canvas.drawRoundRect(pillRect, 14f * referenceScale, 14f * referenceScale, pillPaint)
                }

                val primaryInt = applyAlpha(style.primaryColorArgb.toInt(), baseAlphaFactor)
                val highlightInt = applyAlpha(style.highlightColorArgb.toInt(), baseAlphaFactor)
                val outlineInt = applyAlpha(style.outlineColorArgb.toInt(), baseAlphaFactor)

                val drawColor = when {
                    style.preset == SubtitlePreset.KARAOKE -> if (isCurrent || isPassed) highlightInt else primaryInt
                    isCurrent -> highlightInt
                    else -> primaryInt
                }

                // Shadow / Neon Glow
                if (style.shadowEnabled || (isCurrent && style.animation == SubtitleAnimation.GLOW)) {
                    val glowBoost = if (isCurrent && style.animation == SubtitleAnimation.GLOW) 1.6f else 1f
                    val shadowColor = if (isCurrent && style.animation == SubtitleAnimation.GLOW) {
                        applyAlpha(style.highlightColorArgb.toInt(), baseAlphaFactor * 0.9f)
                    } else {
                        applyAlpha(style.shadowColorArgb.toInt(), baseAlphaFactor)
                    }
                    fillPaint.setShadowLayer(
                        (style.shadowRadiusDp * 1.4f * referenceScale * glowBoost).coerceAtLeast(1f),
                        0f,
                        2f * referenceScale,
                        shadowColor
                    )
                } else {
                    fillPaint.clearShadowLayer()
                }

                // Optional 3D isometric depth extrusion on standard animations
                if (style.extrude3dDepthDp > 0.3f) {
                    val steps = style.extrude3dDepthDp.toInt().coerceIn(2, 7)
                    val stepPx = (style.extrude3dDepthDp / steps) * 1.1f * referenceScale
                    fillPaint.shader = null
                    fillPaint.clearShadowLayer()
                    for (s in steps downTo 1) {
                        val shade = blendRgb(style.highlightColorArgb.toInt(), 0xFF03050B.toInt(), 0.5f + 0.45f * (s.toFloat() / steps))
                        fillPaint.color = applyAlpha(shade, baseAlphaFactor * 0.94f)
                        canvas.drawText(word.text, cursorX + s * stepPx * 0.8f, baselineY + s * stepPx * 1.1f, fillPaint)
                    }
                }

                // Draw outline first
                if (style.outlineEnabled && style.outlineWidthDp > 0.2f && style.textFillStyle != com.example.domain.model.TextFillStyle.HOLLOW_STROKE) {
                    strokePaint.color = outlineInt
                    canvas.drawText(word.text, cursorX, baselineY, strokePaint)
                }

                // Karaoke smooth left-to-right progressive fill for currently active word
                if (style.preset == SubtitlePreset.KARAOKE && isCurrent && wordProgress in 0.02f..0.98f && style.textFillStyle == com.example.domain.model.TextFillStyle.SOLID) {
                    fillPaint.color = primaryInt
                    canvas.drawText(word.text, cursorX, baselineY, fillPaint)

                    canvas.save()
                    canvas.clipRect(
                        cursorX - 4f,
                        baselineY + fontMetrics.ascent - 16f,
                        cursorX + wordWidth * wordProgress,
                        baselineY + fontMetrics.descent + 16f
                    )
                    fillPaint.color = highlightInt
                    canvas.drawText(word.text, cursorX, baselineY, fillPaint)
                    canvas.restore()
                } else if (style.textFillStyle == com.example.domain.model.TextFillStyle.HOLLOW_STROKE) {
                    strokePaint.color = if (isCurrent) highlightInt else primaryInt
                    canvas.drawText(word.text, cursorX, baselineY, strokePaint)
                } else if (style.textFillStyle == com.example.domain.model.TextFillStyle.VERTICAL_GRADIENT ||
                    style.textFillStyle == com.example.domain.model.TextFillStyle.TRIPLE_GRADIENT ||
                    style.textFillStyle == com.example.domain.model.TextFillStyle.DIAGONAL_GRADIENT ||
                    style.textFillStyle == com.example.domain.model.TextFillStyle.HORIZONTAL_GRADIENT ||
                    style.textFillStyle == com.example.domain.model.TextFillStyle.METALLIC_BEVEL
                ) {
                    val accentInt = applyAlpha(style.accentColorArgb.toInt(), baseAlphaFactor)
                    val topY = baselineY + fontMetrics.ascent
                    fillPaint.shader = when (style.textFillStyle) {
                        com.example.domain.model.TextFillStyle.HORIZONTAL_GRADIENT -> LinearGradient(
                            cursorX, baselineY, cursorX + wordWidth.coerceAtLeast(1f), baselineY,
                            intArrayOf(primaryInt, highlightInt, accentInt), floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP
                        )
                        com.example.domain.model.TextFillStyle.DIAGONAL_GRADIENT -> LinearGradient(
                            cursorX, topY, cursorX + wordWidth.coerceAtLeast(1f), baselineY,
                            intArrayOf(primaryInt, highlightInt, accentInt), floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP
                        )
                        com.example.domain.model.TextFillStyle.METALLIC_BEVEL -> LinearGradient(
                            0f, topY, 0f, baselineY,
                            intArrayOf(applyAlpha(0xFFFFFFFF.toInt(), baseAlphaFactor), primaryInt, applyAlpha(0xFF1E293B.toInt(), baseAlphaFactor), highlightInt, applyAlpha(0xFFFFFFFF.toInt(), baseAlphaFactor)),
                            floatArrayOf(0f, 0.3f, 0.52f, 0.78f, 1f), Shader.TileMode.CLAMP
                        )
                        else -> LinearGradient(
                            0f, topY, 0f, baselineY,
                            intArrayOf(primaryInt, highlightInt, accentInt), floatArrayOf(0f, 0.52f, 1f), Shader.TileMode.CLAMP
                        )
                    }
                    fillPaint.color = Color.WHITE
                    canvas.drawText(word.text, cursorX, baselineY, fillPaint)
                    fillPaint.shader = null
                } else {
                    fillPaint.color = drawColor
                    canvas.drawText(word.text, cursorX, baselineY, fillPaint)
                }

                canvas.restore()
                cursorX += wordWidth + spaceWidth
            }
        }
    }

    private fun findActivePhrase(phrases: List<LyricPhrase>, timeMs: Long): LyricPhrase? {
        return phrases.firstOrNull { timeMs in it.startMs..it.endMs }
    }

    private fun wrapWords(
        words: List<WordTiming>,
        maxLineWidth: Float,
        spaceWidth: Float
    ): List<List<WordTiming>> {
        val lines = mutableListOf<MutableList<WordTiming>>()
        var currentLine = mutableListOf<WordTiming>()
        var currentWidth = 0f

        for (word in words) {
            val w = fillPaint.measureText(word.text)
            val needed = if (currentLine.isEmpty()) w else currentWidth + spaceWidth + w
            if (currentLine.isNotEmpty() && needed > maxLineWidth) {
                lines.add(currentLine)
                currentLine = mutableListOf(word)
                currentWidth = w
            } else {
                currentLine.add(word)
                currentWidth = needed
            }
        }
        if (currentLine.isNotEmpty()) {
            lines.add(currentLine)
        }
        return lines
    }

    private fun measureLineWidth(words: List<WordTiming>, spaceWidth: Float): Float {
        if (words.isEmpty()) return 0f
        var total = 0f
        words.forEachIndexed { idx, word ->
            total += fillPaint.measureText(word.text)
            if (idx < words.lastIndex) total += spaceWidth
        }
        return total
    }

    private fun applyAlpha(colorInt: Int, factor: Float): Int {
        val origA = Color.alpha(colorInt)
        val newA = (origA * factor.coerceIn(0f, 1f)).toInt().coerceIn(0, 255)
        return Color.argb(newA, Color.red(colorInt), Color.green(colorInt), Color.blue(colorInt))
    }

    private fun blendRgb(c1: Int, c2: Int, ratio: Float): Int {
        val f = ratio.coerceIn(0f, 1f)
        val r = (Color.red(c1) + (Color.red(c2) - Color.red(c1)) * f).toInt().coerceIn(0, 255)
        val g = (Color.green(c1) + (Color.green(c2) - Color.green(c1)) * f).toInt().coerceIn(0, 255)
        val b = (Color.blue(c1) + (Color.blue(c2) - Color.blue(c1)) * f).toInt().coerceIn(0, 255)
        return Color.argb(255, r, g, b)
    }
}
