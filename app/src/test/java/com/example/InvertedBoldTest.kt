package com.example

import com.example.domain.model.InvertedBoldConfig
import com.example.domain.model.LyricPhrase
import com.example.domain.model.SubtitleAnimation
import com.example.domain.model.SubtitleFont
import com.example.domain.model.SubtitlePosition
import com.example.domain.model.SubtitlePreset
import com.example.domain.model.SubtitleStyle
import com.example.domain.model.WordTiming
import com.example.engine.render.InvertedBoldLayoutEngine
import com.example.engine.render.InvertedBoldPixelBlender
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InvertedBoldTest {

    private fun rgb(r: Int, g: Int, b: Int): Int =
        (0xFF shl 24) or ((r and 0xFF) shl 16) or ((g and 0xFF) shl 8) or (b and 0xFF)

    private fun samplePhrase(): LyricPhrase = LyricPhrase(
        text = "when I had you bad wrong",
        startMs = 0L,
        endMs = 3000L,
        words = listOf(
            WordTiming(text = "when", startMs = 0L, endMs = 500L),
            WordTiming(text = "I", startMs = 500L, endMs = 900L),
            WordTiming(text = "had", startMs = 900L, endMs = 1400L),
            WordTiming(text = "you", startMs = 1400L, endMs = 1900L),
            WordTiming(text = "bad", startMs = 1900L, endMs = 2400L),
            WordTiming(text = "wrong", startMs = 2400L, endMs = 3000L)
        )
    )

    @Test
    fun differenceBlendInvertsBlackWhiteBlueAndOrangeCorrectly() {
        // Pure white text (#FFFFFF) over black -> white
        val onBlack = InvertedBoldPixelBlender.blendDifferencePixel(rgb(0, 0, 0), 255)
        assertEquals(rgb(255, 255, 255), onBlack)

        // Pure white text (#FFFFFF) over white -> black
        val onWhite = InvertedBoldPixelBlender.blendDifferencePixel(rgb(255, 255, 255), 255)
        assertEquals(rgb(0, 0, 0), onWhite)

        // Over vivid blue (0, 100, 255) -> warm orange/yellow (255, 155, 0)
        val onBlue = InvertedBoldPixelBlender.blendDifferencePixel(rgb(0, 100, 255), 255)
        val blueOutR = (onBlue ushr 16) and 0xFF
        val blueOutG = (onBlue ushr 8) and 0xFF
        val blueOutB = onBlue and 0xFF
        assertTrue("Expected warm high-red channel over blue, got R=$blueOutR", blueOutR > 220)
        assertTrue("Expected orange/yellow green channel over blue, got G=$blueOutG", blueOutG in 120..200)
        assertTrue("Expected low blue channel over blue, got B=$blueOutB", blueOutB < 30)

        // Over warm orange (255, 110, 10) -> bluish (0, 145, 245)
        val onOrange = InvertedBoldPixelBlender.blendDifferencePixel(rgb(255, 110, 10), 255)
        val orangeOutR = (onOrange ushr 16) and 0xFF
        val orangeOutB = onOrange and 0xFF
        assertTrue("Expected low red channel over orange, got R=$orangeOutR", orangeOutR < 20)
        assertTrue("Expected high blue channel over orange, got B=$orangeOutB", orangeOutB > 220)
    }

    @Test
    fun zeroIntensityShowsPureWhiteAndZeroAlphaLeavesBackgroundUntouched() {
        val bg = rgb(30, 120, 220)
        assertEquals(rgb(255, 255, 255), InvertedBoldPixelBlender.blendDifferencePixel(bg, 255, intensity = 0f))
        assertEquals(bg, InvertedBoldPixelBlender.blendDifferencePixel(bg, 0, intensity = 1f))
    }

    @Test
    fun layoutEngineSwapsOneWordAtATimeAndSupportsOneToFiveWords() {
        val phrase = samplePhrase()

        // Default: 1 word at a time, always UPPERCASE
        assertEquals("WHEN", InvertedBoldLayoutEngine.resolveActiveChunk(phrase, 100L, 1))
        assertEquals("I", InvertedBoldLayoutEngine.resolveActiveChunk(phrase, 600L, 1))
        assertEquals("HAD", InvertedBoldLayoutEngine.resolveActiveChunk(phrase, 1000L, 1))
        assertEquals("WRONG", InvertedBoldLayoutEngine.resolveActiveChunk(phrase, 2500L, 1))

        // 2 words simultaneously
        assertEquals("WHEN I", InvertedBoldLayoutEngine.resolveActiveChunk(phrase, 100L, 2))
        assertEquals("HAD YOU", InvertedBoldLayoutEngine.resolveActiveChunk(phrase, 1500L, 2))

        // 3 words simultaneously
        assertEquals("WHEN I HAD", InvertedBoldLayoutEngine.resolveActiveChunk(phrase, 950L, 3))
        assertEquals("YOU BAD WRONG", InvertedBoldLayoutEngine.resolveActiveChunk(phrase, 2600L, 3))

        // 5 words simultaneously (clamped max)
        assertEquals("WHEN I HAD YOU BAD", InvertedBoldLayoutEngine.resolveActiveChunk(phrase, 1500L, 5))
        assertEquals("WRONG", InvertedBoldLayoutEngine.resolveActiveChunk(phrase, 2500L, 5))

        // Empty phrase returns null
        assertNull(InvertedBoldLayoutEngine.resolveActiveChunk(LyricPhrase(text = "   ", startMs = 0L, endMs = 100L), 50L, 1))
    }

    @Test
    fun presetDefaultsMatchInvertedBoldSpecification() {
        val style = SubtitleStyle.forPreset(SubtitlePreset.INVERTED_BOLD)

        assertTrue(style.isInvertedBoldActive)
        assertTrue(style.hasContinuousVisualEffect)
        assertEquals(SubtitleFont.ARCHIVO_BLACK, style.font)
        assertEquals(InvertedBoldConfig.PURE_WHITE_ARGB, style.primaryColorArgb)
        assertFalse(style.outlineEnabled)
        assertEquals(0f, style.outlineWidthDp, 0.001f)
        assertFalse(style.shadowEnabled)
        assertEquals(0f, style.shadowRadiusDp, 0.001f)
        assertEquals(SubtitleAnimation.INVERTED_DIFF, style.animation)
        assertEquals(SubtitlePosition.CENTER, style.position)
        assertEquals(0.50f, style.verticalOffsetPercent, 0.001f)
        assertTrue(style.uppercase)
        assertTrue(style.invertedBold.invertEnabled)
        assertEquals(1.0f, style.invertedBold.invertIntensity, 0.001f)
        assertTrue("Horizontal scale should be 130%-150%", style.invertedBold.horizontalScale in 1.30f..1.50f)
        assertTrue("Letter spacing should be slightly reduced", style.invertedBold.letterSpacingEm < 0f)
        assertEquals(1, style.invertedBold.wordsPerGroup)
    }

    @Test
    fun configRoundTripsThroughJson() {
        val cfg = InvertedBoldConfig(
            enabled = true,
            invertEnabled = true,
            invertIntensity = 0.85f,
            horizontalScale = 1.48f,
            letterSpacingEm = -0.05f,
            sizeScale = 1.2f,
            wordsPerGroup = 3
        )
        val codec = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val encoded = codec.encodeToString(InvertedBoldConfig.serializer(), cfg)
        val decoded = codec.decodeFromString(InvertedBoldConfig.serializer(), encoded)
        assertEquals(cfg, decoded)
    }
}
