package com.example

import com.example.domain.model.AspectRatioFormat
import com.example.domain.model.DiagnosticSeverity
import com.example.domain.model.ExportQuality
import com.example.domain.model.LyricPhrase
import com.example.domain.model.WordTiming
import com.example.domain.model.dimensionsFor
import com.example.engine.render.VideoExportManager
import com.example.engine.render.VideoLoopPlanner
import com.example.engine.sync.SyncValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class SyncValidatorAndFormatTest {

    @Test
    fun aspectRatiosProduceExact720pAnd1080pDimensions() {
        assertEquals(720 to 1280, AspectRatioFormat.VERTICAL_9_16.dimensionsFor(ExportQuality.HD_720P))
        assertEquals(1080 to 1920, AspectRatioFormat.VERTICAL_9_16.dimensionsFor(ExportQuality.FULL_HD_1080P))
        assertEquals(1280 to 720, AspectRatioFormat.HORIZONTAL_16_9.dimensionsFor(ExportQuality.HD_720P))
        assertEquals(1920 to 1080, AspectRatioFormat.HORIZONTAL_16_9.dimensionsFor(ExportQuality.FULL_HD_1080P))
        assertEquals(720 to 720, AspectRatioFormat.SQUARE_1_1.dimensionsFor(ExportQuality.HD_720P))
        assertEquals(1080 to 1080, AspectRatioFormat.SQUARE_1_1.dimensionsFor(ExportQuality.FULL_HD_1080P))
    }

    @Test
    fun syncValidatorFlagsOverlapsAndLowConfidence() {
        val phrases = listOf(
            LyricPhrase(
                text = "Hola mundo",
                startMs = 1000L,
                endMs = 2500L,
                confidence = 0.95f,
                words = listOf(
                    WordTiming(text = "Hola", startMs = 1000L, endMs = 1600L),
                    WordTiming(text = "mundo", startMs = 1650L, endMs = 2500L)
                )
            ),
            LyricPhrase(
                text = "Segunda frase",
                startMs = 2200L, // overlaps previous endMs
                endMs = 4000L,
                confidence = 0.50f, // low confidence
                words = listOf(
                    WordTiming(text = "Segunda", startMs = 2200L, endMs = 3100L),
                    WordTiming(text = "frase", startMs = 3120L, endMs = 4000L)
                )
            )
        )

        val result = SyncValidator.validateAndClean(
            rawPhrases = phrases,
            rawLyrics = "Hola mundo\nSegunda frase",
            audioDurationMs = 10_000L
        )

        assertEquals(2, result.phrases.size)
        assertTrue(result.diagnostics.any { it.severity == DiagnosticSeverity.WARNING && it.title.contains("Solapamiento") })
        assertTrue(result.diagnostics.any { it.severity == DiagnosticSeverity.WARNING && it.title.contains("Baja confianza") })
    }

    @Test
    fun videoProjectTrimRangeResolvesAndComputesEffectiveDuration() {
        val untrimmed = com.example.domain.model.VideoProject(
            name = "Test",
            videoDurationMs = 120_000L,
            trimStartMs = 0L,
            trimEndMs = 0L
        )
        assertEquals(false, untrimmed.isTrimmed)
        assertEquals(0L, untrimmed.resolvedTrimStartMs)
        assertEquals(120_000L, untrimmed.resolvedTrimEndMs)
        assertEquals(120_000L, untrimmed.effectiveDurationMs)

        val trimmed = untrimmed.copy(trimStartMs = 15_000L, trimEndMs = 45_000L)
        assertEquals(true, trimmed.isTrimmed)
        assertEquals(15_000L, trimmed.resolvedTrimStartMs)
        assertEquals(45_000L, trimmed.resolvedTrimEndMs)
        assertEquals(30_000L, trimmed.effectiveDurationMs)
    }

    @Test
    fun syncValidatorCleansAndClampsTranslationWords() {
        val phrases = listOf(
            LyricPhrase(
                text = "Hello world",
                startMs = 2000L,
                endMs = 4000L,
                words = listOf(
                    WordTiming(text = "Hello", startMs = 2000L, endMs = 2900L),
                    WordTiming(text = "world", startMs = 3000L, endMs = 4000L)
                ),
                translationText = "Hola mundo",
                translationWords = listOf(
                    WordTiming(text = "Hola", startMs = 1500L, endMs = 2800L), // starts before phrase -> clamped to 2000
                    WordTiming(text = "mundo", startMs = 2900L, endMs = 4800L) // ends after phrase -> clamped to 4000
                )
            )
        )

        val result = SyncValidator.validateAndClean(
            rawPhrases = phrases,
            rawLyrics = "Hello world",
            audioDurationMs = 10_000L
        )

        val cleaned = result.phrases.first()
        assertEquals("Hola mundo", cleaned.translationText)
        assertEquals(2, cleaned.translationWords.size)
        assertEquals(2000L, cleaned.translationWords[0].startMs)
        assertEquals(4000L, cleaned.translationWords[1].endMs)
    }

    @Test
    fun shiftAllPhrases_shiftsWordsAndClampsAtZero() {
        val phrases = listOf(
            LyricPhrase(
                text = "First line",
                startMs = 200L,
                endMs = 1_200L,
                words = listOf(
                    WordTiming(text = "First", startMs = 200L, endMs = 600L),
                    WordTiming(text = "line", startMs = 650L, endMs = 1_200L)
                ),
                translationText = "Primera línea",
                translationWords = listOf(
                    WordTiming(text = "Primera", startMs = 200L, endMs = 700L),
                    WordTiming(text = "línea", startMs = 720L, endMs = 1_200L)
                )
            ),
            LyricPhrase(
                text = "Second line",
                startMs = 2_000L,
                endMs = 3_500L
            )
        )

        val shiftedForward = SyncValidator.shiftAllPhrases(phrases, deltaMs = 500L, audioDurationMs = 10_000L)
        assertEquals(700L, shiftedForward[0].startMs)
        assertEquals(1_700L, shiftedForward[0].endMs)
        assertEquals(700L, shiftedForward[0].words[0].startMs)
        assertEquals(1_700L, shiftedForward[0].translationWords[1].endMs)
        assertEquals(2_500L, shiftedForward[1].startMs)

        val shiftedBack = SyncValidator.shiftAllPhrases(phrases, deltaMs = -500L, audioDurationMs = 10_000L)
        assertEquals(0L, shiftedBack[0].startMs)
        assertTrue(shiftedBack[0].endMs >= 120L)
        assertEquals(1_500L, shiftedBack[1].startMs)
        assertEquals(3_000L, shiftedBack[1].endMs)
    }

    @Test
    fun videoLoopPlanner_plansMultipleLoopsAndPartialTail() {
        val looped = VideoLoopPlanner.planLoopSegments(videoDurationMs = 10_000L, targetDurationMs = 25_000L)
        assertEquals(listOf(0L to 10_000L, 0L to 10_000L, 0L to 5_000L), looped)

        val shorterAudio = VideoLoopPlanner.planLoopSegments(videoDurationMs = 20_000L, targetDurationMs = 8_000L)
        assertEquals(listOf(0L to 8_000L), shorterAudio)

        val exactFit = VideoLoopPlanner.planLoopSegments(videoDurationMs = 15_000L, targetDurationMs = 15_000L)
        assertEquals(listOf(0L to 15_000L), exactFit)
    }

    @Test
    fun pruneOldExports_keepsNewestFilesAndDeletesOlderMp4s() {
        val tempDir = Files.createTempDirectory("nexa_exports_test").toFile()
        try {
            val files = (1..7).map { i ->
                File(tempDir, "export_$i.mp4").apply {
                    writeText("dummy-$i")
                    setLastModified(1_000_000L + i * 1_000L)
                }
            }
            val deleted = VideoExportManager.pruneOldExports(tempDir, keepMaxFiles = 5)
            assertEquals(2, deleted)
            assertFalse(files[0].exists())
            assertFalse(files[1].exists())
            assertTrue(files[2].exists())
            assertTrue(files[6].exists())
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
