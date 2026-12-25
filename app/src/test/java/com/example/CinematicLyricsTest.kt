package com.example

import com.example.domain.model.CinematicLyricsConfig
import com.example.domain.model.SubtitleAnimation
import com.example.domain.model.SubtitleFont
import com.example.domain.model.SubtitlePosition
import com.example.domain.model.SubtitlePreset
import com.example.domain.model.SubtitleStyle
import com.example.domain.model.WordTiming
import com.example.engine.render.CinematicLyricsLayoutEngine
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CinematicLyricsTest {

    private fun words(vararg tokens: String): List<WordTiming> =
        tokens.mapIndexed { idx, w ->
            WordTiming(text = w, startMs = idx * 450L, endMs = (idx + 1) * 450L)
        }

    @Test
    fun spanishExampleSplitsIntoThreeTiersWithMiradaAsHero() {
        val phraseWords = words("En", "tu", "mirada", "encontré", "la", "paz")
        val layout = CinematicLyricsLayoutEngine.splitPhrase(phraseWords)

        assertEquals(listOf("En", "tu"), layout.topWords.map { it.text })
        assertEquals(listOf("mirada"), layout.heroWords.map { it.text })
        assertEquals(listOf("encontré", "la", "paz"), layout.bottomWords.map { it.text })
        assertEquals(setOf(2), layout.heroIndices)
    }

    @Test
    fun englishEmotionalWordIsSelectedAsHero() {
        val phraseWords = words("in", "your", "heart", "forever")
        val layout = CinematicLyricsLayoutEngine.splitPhrase(phraseWords)

        assertTrue(
            "Expected 'heart' or 'forever' to be hero, got ${layout.heroWords.map { it.text }}",
            layout.heroWords.any { it.text.equals("heart", ignoreCase = true) || it.text.equals("forever", ignoreCase = true) }
        )
        assertEquals(
            phraseWords.size,
            layout.topWords.size + layout.heroWords.size + layout.bottomWords.size
        )
    }

    @Test
    fun manualOverrideSelectsContiguousHeroWordsAndPreservesOrder() {
        val phraseWords = words("En", "tu", "mirada", "encontré", "la", "paz")
        val layout = CinematicLyricsLayoutEngine.splitPhrase(phraseWords, manualHeroIndices = listOf(3, 5))

        assertEquals(listOf("En", "tu", "mirada"), layout.topWords.map { it.text })
        assertEquals(listOf("encontré", "la", "paz"), layout.heroWords.map { it.text })
        assertTrue(layout.bottomWords.isEmpty())
        assertEquals(setOf(3, 4, 5), layout.heroIndices)
    }

    @Test
    fun singleAndTwoWordPhrasesHandleGracefully() {
        val single = CinematicLyricsLayoutEngine.splitPhrase(words("Amor"))
        assertTrue(single.topWords.isEmpty())
        assertEquals(listOf("Amor"), single.heroWords.map { it.text })
        assertTrue(single.bottomWords.isEmpty())

        val pair = CinematicLyricsLayoutEngine.splitPhrase(words("Mi", "vida"))
        assertEquals(listOf("Mi"), pair.topWords.map { it.text })
        assertEquals(listOf("vida"), pair.heroWords.map { it.text })
        assertTrue(pair.bottomWords.isEmpty())
    }

    @Test
    fun presetDefaultsMatchCinematicGoldenGlowSpecification() {
        val style = SubtitleStyle.forPreset(SubtitlePreset.CINEMATIC_LYRICS)

        assertTrue(style.isCinematicLyricsActive)
        assertTrue(style.hasContinuousVisualEffect)
        assertFalse(style.outlineEnabled)
        assertEquals(0f, style.outlineWidthDp, 0.001f)
        assertEquals(SubtitleAnimation.CINEMATIC_GLOW, style.animation)
        assertEquals(SubtitlePosition.CENTER, style.position)
        assertEquals(CinematicLyricsConfig.WARM_WHITE_ARGB, style.primaryColorArgb)
        assertEquals(CinematicLyricsConfig.GOLDEN_GLOW_ARGB, style.cinematicLyrics.glowColorArgb)
        assertEquals(SubtitleFont.CORMORANT_GARAMOND, style.cinematicLyrics.topFont)
        assertTrue(style.cinematicLyrics.topFontItalic)
        assertEquals(SubtitleFont.CINZEL, style.cinematicLyrics.heroFont)
        assertEquals(SubtitleFont.MR_DAFOE, style.cinematicLyrics.bottomFont)
        // Top tier should be roughly 1/3 the hero size
        assertEquals(0.34f, style.cinematicLyrics.topSizeRatio, 0.04f)
        assertTrue(style.cinematicLyrics.bottomOverlapRatio > 0f)
    }

    @Test
    fun configSerializesAndDeserializesRoundTrip() {
        val original = CinematicLyricsConfig(
            enabled = true,
            glowColorArgb = CinematicLyricsConfig.RED_GLOW_ARGB,
            glowIntensity = 1.45f,
            topFont = SubtitleFont.CINZEL,
            topFontItalic = false,
            heroFont = SubtitleFont.CINZEL,
            bottomFont = SubtitleFont.ALLURA,
            manualHighlightsByPhraseId = mapOf("p1" to listOf(1, 2))
        )
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val encoded = json.encodeToString(CinematicLyricsConfig.serializer(), original)
        val decoded = json.decodeFromString(CinematicLyricsConfig.serializer(), encoded)
        assertEquals(original, decoded)
    }
}
