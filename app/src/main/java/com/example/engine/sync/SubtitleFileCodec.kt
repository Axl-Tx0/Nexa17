package com.example.engine.sync

import com.example.domain.model.LyricPhrase
import com.example.domain.model.WordTiming
import java.util.Locale

data class ParsedTimedLyrics(
    val formatLabel: String,
    val phrases: List<LyricPhrase>,
    val rawPrimaryLyrics: String,
    val rawSpanishLyrics: String
)

/**
 * Pure-Kotlin codec for importing and exporting timed subtitle files (.SRT and .LRC),
 * preserving bilingual lines and generating syllable-weighted word timings.
 */
object SubtitleFileCodec {

    private val SRT_TIMING_REGEX = Regex(
        """(\d{1,2}):(\d{2}):(\d{2})[,.](\d{1,3})\s*-->\s*(\d{1,2}):(\d{2}):(\d{2})[,.](\d{1,3})"""
    )
    private val LRC_TAG_REGEX = Regex("""\[(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?]""")
    private val WHITESPACE_REGEX = Regex("\\s+")

    fun detectAndParseTimedLyrics(
        content: String,
        audioDurationMs: Long = 0L
    ): ParsedTimedLyrics? {
        val normalized = content.replace("\r\n", "\n").replace("\r", "\n").trim()
        if (normalized.isEmpty()) return null

        if (SRT_TIMING_REGEX.containsMatchIn(normalized)) {
            val srtPhrases = parseSrt(normalized)
            if (srtPhrases.isNotEmpty()) {
                return ParsedTimedLyrics(
                    formatLabel = "SRT",
                    phrases = srtPhrases,
                    rawPrimaryLyrics = srtPhrases.joinToString("\n") { it.text },
                    rawSpanishLyrics = srtPhrases.mapNotNull { it.translationText }.joinToString("\n")
                )
            }
        }

        if (LRC_TAG_REGEX.containsMatchIn(normalized)) {
            val lrcPhrases = parseLrc(normalized, audioDurationMs)
            if (lrcPhrases.isNotEmpty()) {
                return ParsedTimedLyrics(
                    formatLabel = "LRC",
                    phrases = lrcPhrases,
                    rawPrimaryLyrics = lrcPhrases.joinToString("\n") { it.text },
                    rawSpanishLyrics = lrcPhrases.mapNotNull { it.translationText }.joinToString("\n")
                )
            }
        }

        return null
    }

    fun exportToSrt(
        phrases: List<LyricPhrase>,
        includeSpanish: Boolean = true
    ): String {
        if (phrases.isEmpty()) return ""
        val sb = StringBuilder()
        phrases.sortedBy { it.startMs }.forEachIndexed { idx, phrase ->
            val start = formatSrtTimestamp(phrase.startMs)
            val end = formatSrtTimestamp(phrase.endMs.coerceAtLeast(phrase.startMs + 120L))
            sb.append(idx + 1).append('\n')
            sb.append(start).append(" --> ").append(end).append('\n')
            sb.append(phrase.text.trim()).append('\n')
            val translation = phrase.translationText?.trim()
            if (includeSpanish && !translation.isNullOrBlank()) {
                sb.append(translation).append('\n')
            }
            sb.append('\n')
        }
        return sb.toString().trimEnd() + "\n"
    }

    fun exportToLrc(
        phrases: List<LyricPhrase>,
        includeSpanish: Boolean = true
    ): String {
        if (phrases.isEmpty()) return ""
        val sb = StringBuilder()
        phrases.sortedBy { it.startMs }.forEach { phrase ->
            val tag = formatLrcTimestamp(phrase.startMs)
            val translation = phrase.translationText?.trim()
            val lineText = if (includeSpanish && !translation.isNullOrBlank()) {
                "${phrase.text.trim()} / $translation"
            } else {
                phrase.text.trim()
            }
            sb.append(tag).append(lineText).append('\n')
        }
        return sb.toString().trimEnd() + "\n"
    }

    private fun parseSrt(normalized: String): List<LyricPhrase> {
        val blocks = normalized.split(Regex("\n\\s*\n+"))
        val phrases = mutableListOf<LyricPhrase>()
        for (block in blocks) {
            val lines = block.lines().map { it.trim() }.filter { it.isNotEmpty() }
            if (lines.isEmpty()) continue
            val timingLineIdx = lines.indexOfFirst { SRT_TIMING_REGEX.containsMatchIn(it) }
            if (timingLineIdx < 0) continue
            val match = SRT_TIMING_REGEX.find(lines[timingLineIdx]) ?: continue
            val startMs = parseHmsMs(
                match.groupValues[1],
                match.groupValues[2],
                match.groupValues[3],
                match.groupValues[4]
            )
            val endMs = parseHmsMs(
                match.groupValues[5],
                match.groupValues[6],
                match.groupValues[7],
                match.groupValues[8]
            ).coerceAtLeast(startMs + 120L)

            val textLines = lines.drop(timingLineIdx + 1)
                .map { it.replace(Regex("<[^>]+>"), "").trim() }
                .filter { it.isNotEmpty() }
            if (textLines.isEmpty()) continue

            val primary = textLines.first()
            val translation = if (textLines.size >= 2) {
                textLines.drop(1).joinToString(" ").takeIf { it.isNotBlank() }
            } else {
                null
            }

            phrases.add(
                LyricPhrase(
                    text = primary,
                    startMs = startMs,
                    endMs = endMs,
                    words = buildWeightedWords(primary, startMs, endMs),
                    confidence = 1f,
                    translationText = translation,
                    translationWords = translation?.let { buildWeightedWords(it, startMs, endMs) } ?: emptyList()
                )
            )
        }
        return phrases.sortedBy { it.startMs }
    }

    private fun parseLrc(normalized: String, audioDurationMs: Long): List<LyricPhrase> {
        data class RawLrcEntry(val startMs: Long, val primary: String, val translation: String?)
        val entries = mutableListOf<RawLrcEntry>()

        for (rawLine in normalized.lines()) {
            val line = rawLine.trim()
            if (line.isEmpty()) continue
            val matches = LRC_TAG_REGEX.findAll(line).toList()
            if (matches.isEmpty()) continue
            val textPart = LRC_TAG_REGEX.replace(line, "").trim()
            if (textPart.isEmpty()) continue

            val splitIdx = textPart.indexOf(" / ")
            val (primary, translation) = if (splitIdx > 0) {
                val p = textPart.substring(0, splitIdx).trim()
                val t = textPart.substring(splitIdx + 3).trim().takeIf { it.isNotBlank() }
                p to t
            } else {
                textPart to null
            }
            if (primary.isEmpty()) continue

            for (m in matches) {
                val mins = m.groupValues[1].toLongOrNull() ?: 0L
                val secs = m.groupValues[2].toLongOrNull() ?: 0L
                val fracRaw = m.groupValues[3]
                val millis = parseFractionToMs(fracRaw)
                val startMs = mins * 60_000L + secs * 1_000L + millis
                entries.add(RawLrcEntry(startMs, primary, translation))
            }
        }

        if (entries.isEmpty()) return emptyList()
        val sorted = entries.sortedBy { it.startMs }

        return sorted.mapIndexed { idx, entry ->
            val nextStart = sorted.getOrNull(idx + 1)?.startMs
            val defaultEnd = when {
                nextStart != null && nextStart > entry.startMs + 150L -> (nextStart - 60L).coerceAtLeast(entry.startMs + 150L)
                audioDurationMs > entry.startMs + 200L -> minOf(entry.startMs + 4_000L, audioDurationMs)
                else -> entry.startMs + 3_000L
            }
            val endMs = defaultEnd.coerceAtLeast(entry.startMs + 150L)
            LyricPhrase(
                text = entry.primary,
                startMs = entry.startMs,
                endMs = endMs,
                words = buildWeightedWords(entry.primary, entry.startMs, endMs),
                confidence = 1f,
                translationText = entry.translation,
                translationWords = entry.translation?.let { buildWeightedWords(it, entry.startMs, endMs) } ?: emptyList()
            )
        }
    }

    private fun parseHmsMs(h: String, m: String, s: String, ms: String): Long {
        val hours = h.toLongOrNull() ?: 0L
        val mins = m.toLongOrNull() ?: 0L
        val secs = s.toLongOrNull() ?: 0L
        val millis = parseFractionToMs(ms)
        return hours * 3_600_000L + mins * 60_000L + secs * 1_000L + millis
    }

    private fun parseFractionToMs(raw: String): Long {
        if (raw.isEmpty()) return 0L
        return when (raw.length) {
            1 -> (raw.toLongOrNull() ?: 0L) * 100L
            2 -> (raw.toLongOrNull() ?: 0L) * 10L
            else -> (raw.take(3).toLongOrNull() ?: 0L)
        }
    }

    private fun formatSrtTimestamp(ms: Long): String {
        val safe = ms.coerceAtLeast(0L)
        val hours = safe / 3_600_000L
        val mins = (safe % 3_600_000L) / 60_000L
        val secs = (safe % 60_000L) / 1_000L
        val millis = safe % 1_000L
        return String.format(Locale.US, "%02d:%02d:%02d,%03d", hours, mins, secs, millis)
    }

    private fun formatLrcTimestamp(ms: Long): String {
        val safe = ms.coerceAtLeast(0L)
        val mins = safe / 60_000L
        val secs = (safe % 60_000L) / 1_000L
        val centis = (safe % 1_000L) / 10L
        return String.format(Locale.US, "[%02d:%02d.%02d]", mins, secs, centis)
    }

    private fun buildWeightedWords(
        text: String,
        startMs: Long,
        endMs: Long
    ): List<WordTiming> {
        val tokens = text.split(WHITESPACE_REGEX).filter { it.isNotBlank() }
        if (tokens.isEmpty()) return emptyList()
        val weights = tokens.map { word ->
            word.lowercase().count { it in "aeiouáéíóúü" }.coerceAtLeast(1).toFloat()
        }
        val totalWeight = weights.sum().coerceAtLeast(1f)
        val spanMs = (endMs - startMs).coerceAtLeast(tokens.size * 50L)
        var acc = 0f
        return tokens.mapIndexed { idx, token ->
            val ws = startMs + ((acc / totalWeight) * spanMs).toLong()
            acc += weights[idx]
            val we = if (idx == tokens.lastIndex) {
                endMs.coerceAtLeast(ws + 45L)
            } else {
                (startMs + ((acc / totalWeight) * spanMs).toLong()).coerceAtLeast(ws + 45L)
            }
            WordTiming(text = token, startMs = ws, endMs = we, confidence = 1f)
        }
    }
}
