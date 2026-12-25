package com.example.engine.render

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface
import com.example.domain.model.CinematicLyricsConfig
import com.example.domain.model.LyricPhrase
import com.example.domain.model.SubtitleFont
import com.example.domain.model.SubtitleStyle
import com.example.domain.model.WordTiming
import kotlin.math.pow

/**
 * Dedicated 100% WYSIWYG renderer for "Cinematic Lyrics" (used identically by
 * live Compose preview Canvas and Media3 Transformer BitmapOverlay MP4 export).
 *
 * Implements:
 * - 3-tier poetic typography (Top small italic serif / Hero huge Cinzel / Bottom overlapping script)
 * - Optical multi-layer Golden Glow (customizable color & intensity) with crisp warm-white core
 * - Fixed-slot word-by-word Fade In + Blur In + subtle 95%->100% scale (no bounce)
 * - Smooth left-to-right handwriting clip reveal for the cursive bottom tier
 * - Smooth Fade Out and responsive fitting for 9:16, 16:9, and 1:1 frames
 */
class CinematicLyricsRenderer {

    private data class WordSlot(
        val word: WordTiming,
        val displayText: String,
        val x: Float,
        val width: Float
    )

    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
        style = Paint.Style.FILL
        textAlign = Paint.Align.LEFT
    }

    private val corePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
        style = Paint.Style.FILL
        textAlign = Paint.Align.LEFT
    }

    private val auraPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val penGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    fun drawCinematicPhrase(
        canvas: Canvas,
        width: Float,
        height: Float,
        timeMs: Long,
        activePhrase: LyricPhrase,
        rawWords: List<WordTiming>,
        style: SubtitleStyle,
        resolveTypeface: (SubtitleFont) -> Typeface
    ) {
        if (width <= 0f || height <= 0f || rawWords.isEmpty()) return

        val cfg = style.cinematicLyrics
        val animSpeed = cfg.animationSpeed.coerceIn(0.4f, 2.5f)
        val glowIntensity = cfg.glowIntensity.coerceIn(0f, 2.2f)
        val globalOpacity = cfg.opacity.coerceIn(0.15f, 1f)
        val blurStrength = cfg.blurAmount.coerceIn(0f, 2.0f)

        val coreColorRgb = style.primaryColorArgb.toInt()
        val glowColorRgb = cfg.glowColorArgb.toInt()

        // Smooth phrase Fade Out (gentle cinema tail)
        val fadeOutMs = (320f / animSpeed).coerceAtLeast(120f)
        val phraseRemaining = (activePhrase.endMs - timeMs).coerceAtLeast(0L)
        val exitFade = (phraseRemaining / fadeOutMs).coerceIn(0f, 1f)
        val smoothExit = exitFade * exitFade * (3f - 2f * exitFade)
        val phraseAlpha = (smoothExit * globalOpacity).coerceIn(0f, 1f)
        if (phraseAlpha <= 0.008f) return

        // Resolve phrase key for manual word highlight override (supports demo fallback)
        val manualIndices = cfg.manualHighlightsByPhraseId[activePhrase.id]
            ?: if (activePhrase.startMs == 0L && activePhrase.endMs == 3600L) {
                cfg.manualHighlightsByPhraseId[CinematicLyricsConfig.DEMO_PHRASE_KEY]
            } else {
                null
            }
        val layout = CinematicLyricsLayoutEngine.splitPhrase(rawWords, manualIndices)

        val referenceScale = (minOf(width, height) / 720f).coerceAtLeast(0.35f)
        val aspectBoost = when {
            width > height * 1.25f -> 1.12f   // 16:9 landscape breathes wider
            height > width * 1.25f -> 0.96f   // 9:16 portrait keeps safe side margins
            else -> 1.04f                     // 1:1 square balanced
        }

        val maxContentWidth = width * if (width > height * 1.25f) 0.80f else 0.88f

        var heroSizePx = style.fontSizeSp * 1.56f * referenceScale * cfg.heroSizeScale.coerceIn(0.6f, 1.7f) * aspectBoost
        var topSizePx = heroSizePx * cfg.topSizeRatio.coerceIn(0.20f, 0.65f)
        var bottomSizePx = heroSizePx * cfg.bottomSizeRatio.coerceIn(0.35f, 1.05f)

        val topTypeface = resolveTypeface(cfg.topFont)
        val heroTypeface = resolveTypeface(cfg.heroFont)
        val bottomTypeface = resolveTypeface(cfg.bottomFont)
        val topSkewX = if (cfg.topFontItalic && cfg.topFont != SubtitleFont.CORMORANT_GARAMOND) {
            -0.18f
        } else if (cfg.topFontItalic) {
            -0.20f
        } else {
            0f
        }

        val topText = layout.topWords.joinToString(" ") { it.text.uppercase() }
        val heroText = layout.heroWords.joinToString(" ") { it.text.uppercase() }
        val bottomText = layout.bottomWords.joinToString(" ") { formatScriptWord(it.text) }

        // Width-aware proportional downscale so long hero words NEVER clip on 9:16/1:1/16:9
        var fitScale = 1f
        if (heroText.isNotBlank()) {
            configurePaint(corePaint, heroTypeface, heroSizePx, cfg.heroLetterSpacingEm, 0f)
            val w = corePaint.measureText(heroText)
            if (w > maxContentWidth && w > 1f) fitScale = minOf(fitScale, maxContentWidth / w)
        }
        if (topText.isNotBlank()) {
            configurePaint(corePaint, topTypeface, topSizePx, cfg.topLetterSpacingEm, topSkewX)
            val w = corePaint.measureText(topText)
            if (w > maxContentWidth && w > 1f) fitScale = minOf(fitScale, maxContentWidth / w)
        }
        if (bottomText.isNotBlank()) {
            configurePaint(corePaint, bottomTypeface, bottomSizePx, cfg.bottomLetterSpacingEm, 0f)
            val w = corePaint.measureText(bottomText)
            if (w > maxContentWidth && w > 1f) fitScale = minOf(fitScale, maxContentWidth / w)
        }

        fitScale = fitScale.coerceIn(0.45f, 1.0f)
        heroSizePx *= fitScale
        topSizePx *= fitScale
        bottomSizePx *= fitScale

        // Measure font metrics for exact 3-tier vertical stacking & subtle script overlap
        configurePaint(corePaint, topTypeface, topSizePx, cfg.topLetterSpacingEm, topSkewX)
        val topMetrics = corePaint.fontMetrics
        val topCapPx = (-topMetrics.ascent * 0.78f).coerceAtLeast(topSizePx * 0.65f)
        val topTotalWidth = if (topText.isNotBlank()) corePaint.measureText(topText) else 0f
        val topStartX = (width - topTotalWidth) / 2f
        val topSlots = if (layout.topWords.isNotEmpty()) {
            buildFixedSlots(corePaint, layout.topWords, true, topStartX)
        } else {
            emptyList()
        }

        configurePaint(corePaint, heroTypeface, heroSizePx, cfg.heroLetterSpacingEm, 0f)
        val heroMetrics = corePaint.fontMetrics
        val heroCapPx = (-heroMetrics.ascent * 0.76f).coerceAtLeast(heroSizePx * 0.68f)
        val heroTotalWidth = if (heroText.isNotBlank()) corePaint.measureText(heroText) else 0f
        val heroStartX = (width - heroTotalWidth) / 2f
        val heroSlots = if (layout.heroWords.isNotEmpty()) {
            buildFixedSlots(corePaint, layout.heroWords, true, heroStartX)
        } else {
            emptyList()
        }

        configurePaint(corePaint, bottomTypeface, bottomSizePx, cfg.bottomLetterSpacingEm, 0f)
        val bottomMetrics = corePaint.fontMetrics
        val bottomAscPx = (-bottomMetrics.ascent).coerceAtLeast(bottomSizePx * 0.65f)
        val bottomDescPx = bottomMetrics.descent.coerceAtLeast(bottomSizePx * 0.22f)
        val bottomTotalWidth = if (bottomText.isNotBlank()) corePaint.measureText(bottomText) else 0f
        val bottomStartX = (width - bottomTotalWidth) / 2f
        val bottomSlots = if (layout.bottomWords.isNotEmpty()) {
            buildFixedSlots(corePaint, layout.bottomWords, false, bottomStartX, forceScriptCase = true)
        } else {
            emptyList()
        }

        val topGapPx = if (topSlots.isNotEmpty()) heroCapPx * cfg.topGapRatio.coerceIn(-0.20f, 0.75f) else 0f
        val bottomOverlapPx = if (bottomSlots.isNotEmpty()) heroCapPx * cfg.bottomOverlapRatio.coerceIn(-0.45f, 0.55f) else 0f

        // Compute total vertical composition height anchored around style.verticalOffsetPercent
        val topVisualH = if (topSlots.isNotEmpty()) topCapPx else 0f
        val heroVisualH = heroCapPx
        val bottomVisualH = if (bottomSlots.isNotEmpty()) {
            (bottomAscPx + bottomDescPx - bottomOverlapPx).coerceAtLeast(bottomDescPx)
        } else {
            0f
        }
        val totalBlockHeight = topVisualH + topGapPx + heroVisualH + bottomVisualH
        val anchorCenterY = height * style.verticalOffsetPercent.coerceIn(0.16f, 0.84f)
        val blockTopY = (anchorCenterY - totalBlockHeight / 2f)
            .coerceIn(height * 0.08f, (height - totalBlockHeight - height * 0.08f).coerceAtLeast(height * 0.08f))

        val topBaselineY = blockTopY + topVisualH
        val heroBaselineY = blockTopY + topVisualH + topGapPx + heroVisualH
        // Slightly overlap the handwritten line's top strokes into the bottom of the Hero word
        val bottomBaselineY = heroBaselineY + bottomAscPx * 0.78f - bottomOverlapPx

        // Subtle atmospheric radial Golden Glow halo behind the composition (no boxes, no borders!)
        if (glowIntensity > 0.05f && heroTotalWidth > 4f) {
            val heroProgressAny = computeGroupVisibility(layout.heroWords, timeMs, animSpeed)
            val ambientAlpha = (0.19f * glowIntensity.coerceAtMost(1.6f) * heroProgressAny * phraseAlpha).coerceIn(0f, 0.36f)
            if (ambientAlpha > 0.01f) {
                val auraCenterX = width / 2f
                val auraCenterY = heroBaselineY - heroCapPx * 0.42f
                val auraRadiusX = maxOf(heroTotalWidth * 0.72f, heroSizePx * 1.9f)
                val auraRadiusY = maxOf(totalBlockHeight * 0.92f, heroSizePx * 1.1f)
                canvas.save()
                canvas.translate(auraCenterX, auraCenterY)
                canvas.scale(1f, (auraRadiusY / auraRadiusX).coerceIn(0.4f, 1.4f))
                auraPaint.shader = RadialGradient(
                    0f, 0f, auraRadiusX,
                    intArrayOf(
                        applyAlpha(glowColorRgb, ambientAlpha),
                        applyAlpha(glowColorRgb, ambientAlpha * 0.40f),
                        Color.TRANSPARENT
                    ),
                    floatArrayOf(0f, 0.48f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawCircle(0f, 0f, auraRadiusX, auraPaint)
                auraPaint.shader = null
                canvas.restore()
            }
        }

        // 1. TOP TIER — Small elegant uppercase serif (fixed word slots, Fade+Blur In, 95%->100%)
        if (topSlots.isNotEmpty()) {
            drawFixedWordTier(
                canvas = canvas,
                slots = topSlots,
                baselineY = topBaselineY,
                capHeightPx = topCapPx,
                typeface = topTypeface,
                textSizePx = topSizePx,
                letterSpacingEm = cfg.topLetterSpacingEm,
                skewX = topSkewX,
                coreColorRgb = coreColorRgb,
                glowColorRgb = glowColorRgb,
                glowIntensity = glowIntensity * 0.78f,
                blurStrength = blurStrength,
                referenceScale = referenceScale,
                timeMs = timeMs,
                animSpeed = animSpeed,
                phraseAlpha = phraseAlpha
            )
        }

        // 2. HERO TIER — Protagonist large Cinzel uppercase with lush multi-layer Golden Glow
        if (heroSlots.isNotEmpty()) {
            drawFixedWordTier(
                canvas = canvas,
                slots = heroSlots,
                baselineY = heroBaselineY,
                capHeightPx = heroCapPx,
                typeface = heroTypeface,
                textSizePx = heroSizePx,
                letterSpacingEm = cfg.heroLetterSpacingEm,
                skewX = 0f,
                coreColorRgb = coreColorRgb,
                glowColorRgb = glowColorRgb,
                glowIntensity = glowIntensity * 1.18f,
                blurStrength = blurStrength,
                referenceScale = referenceScale,
                timeMs = timeMs,
                animSpeed = animSpeed,
                phraseAlpha = phraseAlpha
            )
        }

        // 3. BOTTOM TIER — Fine handwritten cursive with smooth left-to-right writing reveal
        if (bottomSlots.isNotEmpty()) {
            drawHandwritingBottomTier(
                canvas = canvas,
                slots = bottomSlots,
                fullLineText = bottomText,
                lineStartX = bottomStartX,
                lineTotalWidth = bottomTotalWidth,
                baselineY = bottomBaselineY,
                metrics = bottomMetrics,
                typeface = bottomTypeface,
                textSizePx = bottomSizePx,
                letterSpacingEm = cfg.bottomLetterSpacingEm,
                coreColorRgb = coreColorRgb,
                glowColorRgb = glowColorRgb,
                glowIntensity = glowIntensity * 0.92f,
                referenceScale = referenceScale,
                timeMs = timeMs,
                animSpeed = animSpeed,
                phraseAlpha = phraseAlpha
            )
        }

        // Clean up paint shadow state
        glowPaint.clearShadowLayer()
        corePaint.clearShadowLayer()
        corePaint.textSkewX = 0f
        glowPaint.textSkewX = 0f
    }

    private fun drawFixedWordTier(
        canvas: Canvas,
        slots: List<WordSlot>,
        baselineY: Float,
        capHeightPx: Float,
        typeface: Typeface,
        textSizePx: Float,
        letterSpacingEm: Float,
        skewX: Float,
        coreColorRgb: Int,
        glowColorRgb: Int,
        glowIntensity: Float,
        blurStrength: Float,
        referenceScale: Float,
        timeMs: Long,
        animSpeed: Float,
        phraseAlpha: Float
    ) {
        configurePaint(glowPaint, typeface, textSizePx, letterSpacingEm, skewX)
        configurePaint(corePaint, typeface, textSizePx, letterSpacingEm, skewX)

        val enterDurationMs = (420f / animSpeed).coerceIn(180f, 800f)

        slots.forEach { slot ->
            val rawProgress = ((timeMs - slot.word.startMs + 60f) / enterDurationMs).coerceIn(0f, 1f)
            if (rawProgress <= 0.005f) return@forEach

            // Smooth cubic ease-out (zero overshoot / zero bounce!)
            val ease = 1f - (1f - rawProgress).pow(3f)
            val wordAlpha = (ease * phraseAlpha).coerceIn(0f, 1f)
            val scale = 0.95f + 0.05f * ease

            // Blur-In radius smoothly shrinks from soft dream haze down to razor-sharp 0f
            val blurInFactor = (1f - ease) * blurStrength
            val blurInRadius = (blurInFactor * 16f * referenceScale).coerceAtMost(42f)

            val pivotX = slot.x + slot.width / 2f
            val pivotY = baselineY - capHeightPx * 0.44f

            canvas.save()
            if (scale < 0.999f) {
                canvas.scale(scale, scale, pivotX, pivotY)
            }

            // Multi-layered optical Golden Glow (compatible across API 24-36 hardware & software canvases)
            if (glowIntensity > 0.04f) {
                val baseScale = (textSizePx / 64f).coerceIn(0.45f, 2.2f)
                val g = glowIntensity.coerceIn(0f, 2.4f)

                val wideRadius = (40f * baseScale * g + blurInRadius * 0.9f).coerceIn(2f, 92f)
                val midRadius = (19f * baseScale * g + blurInRadius * 0.6f).coerceIn(1.5f, 60f)
                val tightRadius = (8.5f * baseScale * g + blurInRadius * 0.35f).coerceIn(1f, 34f)
                val kissRadius = (3.2f * baseScale * g).coerceIn(0.8f, 16f)

                // Pass 1: Wide warm aura
                glowPaint.color = applyAlpha(glowColorRgb, wordAlpha * 0.30f * g.coerceAtMost(1.4f))
                glowPaint.setShadowLayer(wideRadius, 0f, 0f, applyAlpha(glowColorRgb, wordAlpha * 0.50f))
                canvas.drawText(slot.displayText, slot.x, baselineY, glowPaint)

                // Pass 2: Medium luminous bloom
                glowPaint.color = applyAlpha(glowColorRgb, wordAlpha * 0.48f * g.coerceAtMost(1.3f))
                glowPaint.setShadowLayer(midRadius, 0f, 0f, applyAlpha(glowColorRgb, wordAlpha * 0.72f))
                canvas.drawText(slot.displayText, slot.x, baselineY, glowPaint)

                // Pass 3: Tight bright golden rim
                val warmRimColor = blendRgb(glowColorRgb, coreColorRgb, 0.36f)
                glowPaint.color = applyAlpha(warmRimColor, wordAlpha * 0.66f * g.coerceAtMost(1.25f))
                glowPaint.setShadowLayer(tightRadius, 0f, 0f, applyAlpha(glowColorRgb, wordAlpha * 0.85f))
                canvas.drawText(slot.displayText, slot.x, baselineY, glowPaint)

                // Pass 4: Micro crisp optical glow kissing edges
                glowPaint.color = applyAlpha(coreColorRgb, wordAlpha * 0.35f)
                glowPaint.setShadowLayer(kissRadius, 0f, 0f, applyAlpha(warmRimColor, wordAlpha * 0.75f))
                canvas.drawText(slot.displayText, slot.x, baselineY, glowPaint)
                glowPaint.clearShadowLayer()
            }

            // Blur-In soft ghost layer during entrance (fades out cleanly once sharp)
            if (blurInRadius > 1.2f) {
                glowPaint.color = applyAlpha(coreColorRgb, wordAlpha * (1f - ease) * 0.55f)
                glowPaint.setShadowLayer(blurInRadius, 0f, 0f, applyAlpha(coreColorRgb, wordAlpha * (1f - ease) * 0.75f))
                canvas.drawText(slot.displayText, slot.x, baselineY, glowPaint)
                glowPaint.clearShadowLayer()
            }

            // Final Razor-Sharp Warm White Core (#FFF9E8)
            corePaint.clearShadowLayer()
            val crispCoreAlpha = if (blurInRadius > 1f) {
                (wordAlpha * (0.35f + 0.65f * ease)).coerceIn(0f, 1f)
            } else {
                wordAlpha
            }
            corePaint.color = applyAlpha(coreColorRgb, crispCoreAlpha)
            canvas.drawText(slot.displayText, slot.x, baselineY, corePaint)

            canvas.restore()
        }
    }

    private fun drawHandwritingBottomTier(
        canvas: Canvas,
        slots: List<WordSlot>,
        fullLineText: String,
        lineStartX: Float,
        lineTotalWidth: Float,
        baselineY: Float,
        metrics: Paint.FontMetrics,
        typeface: Typeface,
        textSizePx: Float,
        letterSpacingEm: Float,
        coreColorRgb: Int,
        glowColorRgb: Int,
        glowIntensity: Float,
        referenceScale: Float,
        timeMs: Long,
        animSpeed: Float,
        phraseAlpha: Float
    ) {
        if (slots.isEmpty()) return

        val firstStart = slots.first().word.startMs - 40L
        if (timeMs < firstStart) return

        // Calculate continuous left-to-right writing cursor synced smoothly to each bottom word
        val revealRightX = computeHandwritingRevealX(
            slots = slots,
            lineStartX = lineStartX,
            lineTotalWidth = lineTotalWidth,
            timeMs = timeMs,
            animSpeed = animSpeed,
            paddingPx = 18f * referenceScale
        )
        val clipLeft = lineStartX - 24f * referenceScale
        if (revealRightX <= clipLeft + 2f) return

        configurePaint(glowPaint, typeface, textSizePx, letterSpacingEm, 0f)
        configurePaint(corePaint, typeface, textSizePx, letterSpacingEm, 0f)

        val isActivelyWriting = revealRightX < lineStartX + lineTotalWidth + 8f * referenceScale
        val padGlowY = textSizePx * 1.15f

        canvas.save()
        canvas.clipRect(
            clipLeft,
            baselineY + metrics.ascent - padGlowY,
            revealRightX,
            baselineY + metrics.descent + padGlowY
        )

        if (glowIntensity > 0.04f) {
            val baseScale = (textSizePx / 50f).coerceIn(0.42f, 2.0f)
            val g = glowIntensity.coerceIn(0f, 2.2f)
            val wideRadius = (28f * baseScale * g).coerceIn(2f, 70f)
            val tightRadius = (10f * baseScale * g).coerceIn(1f, 32f)

            glowPaint.color = applyAlpha(glowColorRgb, phraseAlpha * 0.44f * g.coerceAtMost(1.3f))
            glowPaint.setShadowLayer(wideRadius, 0f, 0f, applyAlpha(glowColorRgb, phraseAlpha * 0.68f))
            canvas.drawText(fullLineText, lineStartX, baselineY, glowPaint)

            val warmRim = blendRgb(glowColorRgb, coreColorRgb, 0.35f)
            glowPaint.color = applyAlpha(warmRim, phraseAlpha * 0.62f * g.coerceAtMost(1.2f))
            glowPaint.setShadowLayer(tightRadius, 0f, 0f, applyAlpha(glowColorRgb, phraseAlpha * 0.85f))
            canvas.drawText(fullLineText, lineStartX, baselineY, glowPaint)
            glowPaint.clearShadowLayer()
        }

        // Sharp warm-white script core
        corePaint.clearShadowLayer()
        corePaint.color = applyAlpha(coreColorRgb, phraseAlpha * 0.96f)
        canvas.drawText(fullLineText, lineStartX, baselineY, corePaint)

        canvas.restore()

        // Delicate luminous pen-tip spark at the active writing frontier
        if (isActivelyWriting && glowIntensity > 0.08f) {
            val sparkCenterY = baselineY - (-metrics.ascent * 0.34f)
            val sparkRadius = (textSizePx * 0.38f).coerceIn(8f, 34f)
            penGlowPaint.shader = RadialGradient(
                revealRightX, sparkCenterY, sparkRadius,
                intArrayOf(
                    applyAlpha(coreColorRgb, phraseAlpha * 0.55f),
                    applyAlpha(glowColorRgb, phraseAlpha * 0.32f),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(revealRightX, sparkCenterY, sparkRadius, penGlowPaint)
            penGlowPaint.shader = null
        }
    }

    private fun computeHandwritingRevealX(
        slots: List<WordSlot>,
        lineStartX: Float,
        lineTotalWidth: Float,
        timeMs: Long,
        animSpeed: Float,
        paddingPx: Float
    ): Float {
        if (slots.isEmpty()) return lineStartX
        val last = slots.last()
        val fullEndX = lineStartX + lineTotalWidth + paddingPx
        if (timeMs >= last.word.endMs) {
            return fullEndX
        }
        for (idx in slots.indices) {
            val slot = slots[idx]
            val start = slot.word.startMs - 40L
            val duration = ((slot.word.endMs - start).coerceAtLeast(180L) / animSpeed).coerceAtLeast(120f)
            val end = start + duration
            if (timeMs < start) {
                return if (idx == 0) lineStartX - paddingPx * 0.4f else slots[idx - 1].x + slots[idx - 1].width
            }
            if (timeMs <= end) {
                val frac = ((timeMs - start) / duration).coerceIn(0f, 1f)
                val smooth = 1f - (1f - frac).pow(2f)
                val targetEnd = if (idx == slots.lastIndex) fullEndX else (slot.x + slot.width)
                val segStart = if (idx == 0) lineStartX - paddingPx * 0.25f else slots[idx - 1].x + slots[idx - 1].width
                return segStart + (targetEnd - segStart) * smooth
            }
        }
        return fullEndX
    }

    private fun buildFixedSlots(
        paint: Paint,
        words: List<WordTiming>,
        uppercase: Boolean,
        lineStartX: Float,
        forceScriptCase: Boolean = false
    ): List<WordSlot> {
        val spaceW = paint.measureText(" ")
        var cursorX = lineStartX
        return words.mapIndexed { idx, word ->
            val text = when {
                uppercase -> word.text.uppercase()
                forceScriptCase -> formatScriptWord(word.text)
                else -> word.text
            }
            val w = paint.measureText(text)
            val slot = WordSlot(word = word, displayText = text, x = cursorX, width = w)
            cursorX += w + if (idx < words.lastIndex) spaceW else 0f
            slot
        }
    }

    private fun computeGroupVisibility(words: List<WordTiming>, timeMs: Long, animSpeed: Float): Float {
        if (words.isEmpty()) return 0f
        val firstStart = words.first().startMs
        val enterDur = (420f / animSpeed).coerceAtLeast(160f)
        return ((timeMs - firstStart + 60f) / enterDur).coerceIn(0f, 1f)
    }

    private fun formatScriptWord(raw: String): String {
        val trimmed = raw.trim()
        // Keep flowing lowercase script like the TikTok cinematic aesthetic (preserves lone 'I' if English)
        return if (trimmed == "I") "I" else trimmed.lowercase()
    }

    private fun configurePaint(
        paint: Paint,
        typeface: Typeface,
        textSizePx: Float,
        letterSpacingEm: Float,
        skewX: Float
    ) {
        paint.shader = null
        paint.style = Paint.Style.FILL
        paint.strokeWidth = 0f
        paint.clearShadowLayer()
        paint.typeface = typeface
        paint.textSize = textSizePx
        paint.textScaleX = 1f
        paint.letterSpacing = letterSpacingEm
        paint.textSkewX = skewX
    }

    private fun applyAlpha(colorInt: Int, factor: Float): Int {
        val a = (Color.alpha(colorInt) * factor.coerceIn(0f, 1f)).toInt().coerceIn(0, 255)
        return Color.argb(a, Color.red(colorInt), Color.green(colorInt), Color.blue(colorInt))
    }

    private fun blendRgb(c1: Int, c2: Int, ratio: Float): Int {
        val f = ratio.coerceIn(0f, 1f)
        val r = (Color.red(c1) + (Color.red(c2) - Color.red(c1)) * f).toInt().coerceIn(0, 255)
        val g = (Color.green(c1) + (Color.green(c2) - Color.green(c1)) * f).toInt().coerceIn(0, 255)
        val b = (Color.blue(c1) + (Color.blue(c2) - Color.blue(c1)) * f).toInt().coerceIn(0, 255)
        return Color.rgb(r, g, b)
    }
}
