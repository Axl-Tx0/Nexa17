package com.example

import com.example.core.GeminiResilience
import com.example.core.RecoverableAiPayloadException
import com.example.engine.sync.OnlineLyricsFinder
import com.example.engine.sync.SyncJsonRepair
import com.example.engine.sync.TranscriptStitcher
import com.example.engine.sync.TranslationJsonCodec
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AiResilienceAndLyricsFinderTest {

    @Test
    fun translationJsonCodec_parsesStructuredAndSalvagesTruncatedJson() {
        val source = listOf("Hey there Delilah", "What's it like in New York City?")
        val validJson = """
            ```json
            {"lines":[{"i":1,"es":"Hola Delilah"},{"i":2,"es":"¿Cómo es la ciudad de Nueva York?"}]}
            ```
        """.trimIndent()

        val parsed = TranslationJsonCodec.parseTranslatedLines(validJson, source)
        assertEquals(listOf("Hola Delilah", "¿Cómo es la ciudad de Nueva York?"), parsed)

        val truncatedJson = """{"lines":[{"i":1,"es":"Hola Delilah"},{"i":2,"es":"¿Cómo es Nueva York?"},{"i":3,"es":"incomple"""
        val salvaged = TranslationJsonCodec.parseTranslatedLines(truncatedJson, source)
        assertEquals(listOf("Hola Delilah", "¿Cómo es Nueva York?"), salvaged)
    }

    @Test
    fun syncJsonRepair_salvagesCompletedPhrasesFromTruncatedStream() {
        val truncated = """
            {
              "phrases": [
                {"idx":1,"t":"First verse","s":1200,"e":3400,"c":0.92,"w":[{"t":"First","s":1200,"e":2000},{"t":"verse","s":2100,"e":3400}]},
                {"idx":2,"t":"Second verse","s":3600,"e":5900,"c":0.9,"es":"Segundo verso"},
                {"idx":3,"t":"Cut off","s":6000
        """.trimIndent()

        val recovered = SyncJsonRepair.parseOrSalvageSyncJson(truncated)
        val phrases = recovered.getJSONArray("phrases")
        assertEquals(2, phrases.length())
        assertEquals("First verse", phrases.getJSONObject(0).getString("t"))
        assertEquals("Segundo verso", phrases.getJSONObject(1).getString("es"))
    }

    @Test
    fun transcriptStitcher_deduplicatesOverlappingChunkBoundaries() {
        val chunk1 = "Line A\nLine B\nChorus one\nChorus two"
        val chunk2 = "Chorus one\nChorus two\nBridge start\nFinal line"

        val stitched = TranscriptStitcher.stitchChunkTranscripts(listOf(chunk1, chunk2))
        assertEquals(
            "Line A\nLine B\nChorus one\nChorus two\nBridge start\nFinal line",
            stitched
        )
    }

    @Test
    fun onlineLyricsFinder_cleansFilenamesAndPrioritizesSyncedResults() {
        val clean = OnlineLyricsFinder.suggestCleanSearchQuery("Coldplay - Viva La Vida (Official Video) [HD].mp3")
        assertEquals("Coldplay - Viva La Vida", clean)

        val queries = OnlineLyricsFinder.buildFallbackQueries("Coldplay - Viva La Vida feat. Choir (Live).mp4")
        assertTrue(queries.contains("Coldplay - Viva La Vida"))
        assertTrue(queries.contains("Viva La Vida"))

        val json = """
            [
              {"id":1,"trackName":"Viva La Vida","artistName":"Cover Band","duration":245,"plainLyrics":"Plain only","syncedLyrics":null},
              {"id":2,"trackName":"Viva La Vida","artistName":"Coldplay","duration":242,"plainLyrics":"I used to rule the world","syncedLyrics":"[00:13.50]I used to rule the world"}
            ]
        """.trimIndent()
        val parsed = OnlineLyricsFinder.parseLrclibJsonArray(json, preferredDurationSec = 240)
        assertEquals(2, parsed.size)
        assertEquals(2L, parsed[0].id)
        assertTrue(parsed[0].hasSyncedLrc)
    }

    @Test
    fun geminiResilience_classifiesTransientVsPermanentAndCancellationErrors() {
        assertTrue(GeminiResilience.isTransientAiFailure(RuntimeException("503 Service Unavailable: high demand")))
        assertTrue(GeminiResilience.isTransientAiFailure(IOException("Connection reset by peer")))
        assertTrue(GeminiResilience.isTransientAiFailure(RecoverableAiPayloadException("Empty JSON")))

        var timeoutErr: Throwable? = null
        try {
            kotlinx.coroutines.runBlocking {
                withTimeout(1L) {
                    kotlinx.coroutines.delay(100L)
                }
            }
        } catch (t: TimeoutCancellationException) {
            timeoutErr = t
        }
        assertTrue(GeminiResilience.isTransientAiFailure(timeoutErr!!))

        assertFalse(GeminiResilience.isTransientAiFailure(CancellationException("User cancelled")))
        assertFalse(GeminiResilience.isTransientAiFailure(RuntimeException("HTTP 403 Forbidden")))
    }
}
