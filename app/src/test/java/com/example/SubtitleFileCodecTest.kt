package com.example

import com.example.domain.model.LyricPhrase
import com.example.engine.sync.SubtitleFileCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SubtitleFileCodecTest {

    @Test
    fun parseLrc_preservesTimestampsAndMultiTagLines() {
        val lrc = """
            [00:05.20]Hey there Delilah
            [00:08.50][00:20.00]I done got arrested
            [00:12.00]Can you bail me out
        """.trimIndent()

        val parsed = SubtitleFileCodec.detectAndParseTimedLyrics(lrc, audioDurationMs = 30_000L)
        assertNotNull(parsed)
        assertEquals("LRC", parsed!!.formatLabel)
        assertEquals(4, parsed.phrases.size)
        assertEquals(5_200L, parsed.phrases[0].startMs)
        assertEquals("Hey there Delilah", parsed.phrases[0].text)
        assertEquals(8_500L, parsed.phrases[1].startMs)
        assertEquals(12_000L, parsed.phrases[2].startMs)
        assertEquals(20_000L, parsed.phrases[3].startMs)
        assertTrue(parsed.phrases.all { it.words.isNotEmpty() && it.endMs > it.startMs })
    }

    @Test
    fun parseSrt_preservesBilingualLinesAndRoundTrips() {
        val srt = """
            1
            00:00:02,100 --> 00:00:05,400
            Hey there Delilah
            Hola Delilah

            2
            00:00:05,800 --> 00:00:09,000
            Can you bail me out
            ¿Puedes pagar mi fianza?
        """.trimIndent()

        val parsed = SubtitleFileCodec.detectAndParseTimedLyrics(srt)
        assertNotNull(parsed)
        assertEquals("SRT", parsed!!.formatLabel)
        assertEquals(2, parsed.phrases.size)
        assertEquals(2_100L, parsed.phrases[0].startMs)
        assertEquals(5_400L, parsed.phrases[0].endMs)
        assertEquals("Hola Delilah", parsed.phrases[0].translationText)
        assertEquals(2, parsed.phrases[0].translationWords.size)

        val exportedSrt = SubtitleFileCodec.exportToSrt(parsed.phrases, includeSpanish = true)
        assertTrue(exportedSrt.contains("00:00:02,100 --> 00:00:05,400"))
        assertTrue(exportedSrt.contains("Hola Delilah"))

        val exportedLrc = SubtitleFileCodec.exportToLrc(parsed.phrases, includeSpanish = true)
        assertTrue(exportedLrc.contains("[00:02.10]Hey there Delilah / Hola Delilah"))
    }

    @Test
    fun plainText_returnsNullFromTimedDetector() {
        val plain = "Line one without timestamps\nLine two plain text"
        assertNull(SubtitleFileCodec.detectAndParseTimedLyrics(plain))
    }

    @Test
    fun exportToSrt_omitsSpanishWhenDisabled() {
        val phrase = LyricPhrase(
            text = "Only primary",
            startMs = 1_000L,
            endMs = 3_000L,
            translationText = "Solo español"
        )
        val srt = SubtitleFileCodec.exportToSrt(listOf(phrase), includeSpanish = false)
        assertTrue(srt.contains("Only primary"))
        assertTrue(!srt.contains("Solo español"))
    }
}
