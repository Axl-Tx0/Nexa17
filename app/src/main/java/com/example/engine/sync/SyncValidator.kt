package com.example.engine.sync

import com.example.domain.model.DiagnosticSeverity
import com.example.domain.model.LyricPhrase
import com.example.domain.model.SyncDiagnostic
import com.example.domain.model.WordTiming
import java.util.UUID

data class ValidatedSyncOutput(
    val phrases: List<LyricPhrase>,
    val diagnostics: List<SyncDiagnostic>
)

object SyncValidator {

    fun validateAndClean(
        rawPhrases: List<LyricPhrase>,
        rawLyrics: String,
        audioDurationMs: Long,
        extraDiagnostics: List<SyncDiagnostic> = emptyList()
    ): ValidatedSyncOutput {
        val diagnostics = mutableListOf<SyncDiagnostic>()
        diagnostics.addAll(extraDiagnostics)

        if (rawPhrases.isEmpty()) {
            diagnostics.add(
                SyncDiagnostic(
                    severity = DiagnosticSeverity.ERROR,
                    title = "No se generaron frases sincronizadas",
                    detail = "Revisa que el audio contenga voz audible y que la letra no esté vacía."
                )
            )
            return ValidatedSyncOutput(emptyList(), diagnostics)
        }

        val maxEnd = if (audioDurationMs > 0L) audioDurationMs else Long.MAX_VALUE
        val cleanedPhrases = mutableListOf<LyricPhrase>()
        var previousPhraseEnd = 0L

        rawPhrases.sortedBy { it.startMs }.forEachIndexed { index, phrase ->
            var start = phrase.startMs.coerceAtLeast(0L)
            var end = phrase.endMs.coerceAtLeast(start + 120L)
            var phraseWarning: String? = phrase.warning

            if (audioDurationMs > 0L && start >= audioDurationMs) {
                diagnostics.add(
                    SyncDiagnostic(
                        severity = DiagnosticSeverity.WARNING,
                        title = "Frase fuera de duración",
                        detail = "La frase #${index + 1} supera la duración del audio (${formatMs(audioDurationMs)}).",
                        phraseIndex = index
                    )
                )
                start = (audioDurationMs - 400L).coerceAtLeast(0L)
                end = audioDurationMs
                phraseWarning = "Ajustada al final del audio"
            }

            if (end > maxEnd) {
                end = maxEnd
            }

            if (start < previousPhraseEnd) {
                diagnostics.add(
                    SyncDiagnostic(
                        severity = DiagnosticSeverity.WARNING,
                        title = "Solapamiento detectado",
                        detail = "La frase #${index + 1} se superponía con la anterior; revisa el ajuste fino.",
                        phraseIndex = index
                    )
                )
                phraseWarning = phraseWarning ?: "Solapamiento leve corregido"
            }

            if (phrase.confidence < 0.65f) {
                diagnostics.add(
                    SyncDiagnostic(
                        severity = DiagnosticSeverity.WARNING,
                        title = "Baja confianza en frase #${index + 1}",
                        detail = "Voz con posible música intensa o pausa ambigua (${(phrase.confidence * 100).toInt()}%). Recomendamos revisar manualmente.",
                        phraseIndex = index
                    )
                )
                phraseWarning = phraseWarning ?: "Revisar tiempo manualmente"
            }

            val cleanedWords = cleanWordsForPhrase(
                words = phrase.words,
                phraseStart = start,
                phraseEnd = end,
                phraseIndex = index,
                diagnostics = diagnostics
            )

            val rawTranslationWords = if (phrase.translationWords.isNotEmpty()) {
                phrase.translationWords
            } else if (!phrase.translationText.isNullOrBlank()) {
                alignTranslationWordsToPrimary(
                    translationText = phrase.translationText,
                    primaryWords = cleanedWords,
                    phraseStartMs = start,
                    phraseEndMs = end,
                    confidence = phrase.confidence
                )
            } else {
                emptyList()
            }

            val cleanedTranslationWords = cleanWordsForPhrase(
                words = rawTranslationWords,
                phraseStart = start,
                phraseEnd = end,
                phraseIndex = index,
                diagnostics = mutableListOf()
            )

            cleanedPhrases.add(
                phrase.copy(
                    id = phrase.id.ifBlank { UUID.randomUUID().toString() },
                    startMs = start,
                    endMs = end,
                    words = cleanedWords,
                    translationWords = cleanedTranslationWords,
                    warning = phraseWarning
                )
            )
            previousPhraseEnd = end
        }

        // Check word coverage compared to pasted lyrics
        val expectedWords = rawLyrics.split(Regex("\\s+")).count { it.isNotBlank() }
        val alignedWords = cleanedPhrases.sumOf { p ->
            if (p.words.isNotEmpty()) p.words.size else p.text.split(Regex("\\s+")).count { it.isNotBlank() }
        }
        if (expectedWords > 0) {
            val coverage = alignedWords.toFloat() / expectedWords.toFloat()
            if (coverage < 0.80f) {
                diagnostics.add(
                    SyncDiagnostic(
                        severity = DiagnosticSeverity.WARNING,
                        title = "Cobertura parcial de letra (${(coverage * 100).toInt()}%)",
                        detail = "Se alinearon $alignedWords de $expectedWords palabras. Verifica si faltan versos en el audio."
                    )
                )
            }
        }

        if (diagnostics.isEmpty()) {
            diagnostics.add(
                SyncDiagnostic(
                    severity = DiagnosticSeverity.INFO,
                    title = "Sincronización verificada sin conflictos",
                    detail = "${cleanedPhrases.size} frases y $alignedWords palabras validadas correctamente."
                )
            )
        }

        return ValidatedSyncOutput(cleanedPhrases, diagnostics)
    }

    private fun cleanWordsForPhrase(
        words: List<WordTiming>,
        phraseStart: Long,
        phraseEnd: Long,
        phraseIndex: Int,
        diagnostics: MutableList<SyncDiagnostic>
    ): List<WordTiming> {
        if (words.isEmpty()) return emptyList()
        val result = mutableListOf<WordTiming>()
        var cursor = phraseStart
        var shortWordWarnings = 0

        words.forEach { w ->
            val wStart = w.startMs.coerceIn(cursor, phraseEnd)
            val rawEnd = w.endMs.coerceAtLeast(wStart + 50L).coerceAtMost(phraseEnd)
            if (rawEnd - wStart < 65L) {
                shortWordWarnings++
            }
            result.add(
                w.copy(
                    id = w.id.ifBlank { UUID.randomUUID().toString() },
                    startMs = wStart,
                    endMs = rawEnd.coerceAtLeast(wStart + 40L)
                )
            )
            cursor = wStart
        }

        if (shortWordWarnings > 0) {
            diagnostics.add(
                SyncDiagnostic(
                    severity = DiagnosticSeverity.INFO,
                    title = "Palabras muy rápidas en frase #${phraseIndex + 1}",
                    detail = "$shortWordWarnings palabra(s) duran menos de 65 ms. Puedes afinarlas con los controles ±50ms.",
                    phraseIndex = phraseIndex
                )
            )
        }

        return result
    }

    fun shiftAllPhrases(
        phrases: List<LyricPhrase>,
        deltaMs: Long,
        audioDurationMs: Long = 0L
    ): List<LyricPhrase> {
        if (phrases.isEmpty() || deltaMs == 0L) return phrases
        val maxEnd = if (audioDurationMs > 0L) audioDurationMs else Long.MAX_VALUE
        return phrases.map { phrase ->
            val origSpan = (phrase.endMs - phrase.startMs).coerceAtLeast(120L)
            val shiftedStart = (phrase.startMs + deltaMs).coerceAtLeast(0L)
            val clampedStart = if (maxEnd < Long.MAX_VALUE) {
                shiftedStart.coerceAtMost((maxEnd - 120L).coerceAtLeast(0L))
            } else {
                shiftedStart
            }
            val shiftedEnd = (phrase.endMs + deltaMs).coerceAtLeast(clampedStart + 120L)
            val clampedEnd = shiftedEnd.coerceAtMost(maxEnd).coerceAtLeast(
                if (maxEnd < Long.MAX_VALUE) minOf(clampedStart + origSpan, maxEnd) else clampedStart + 120L
            )
            val appliedStartDelta = clampedStart - phrase.startMs

            fun shiftWords(list: List<WordTiming>): List<WordTiming> {
                if (list.isEmpty()) return emptyList()
                return list.map { w ->
                    val wStart = (w.startMs + appliedStartDelta).coerceIn(clampedStart, clampedEnd)
                    val wEnd = (w.endMs + appliedStartDelta)
                        .coerceAtLeast(wStart + 40L)
                        .coerceAtMost(clampedEnd)
                        .coerceAtLeast(wStart)
                    w.copy(startMs = wStart, endMs = wEnd)
                }
            }

            phrase.copy(
                startMs = clampedStart,
                endMs = clampedEnd,
                words = shiftWords(phrase.words),
                translationWords = shiftWords(phrase.translationWords)
            )
        }
    }

    /**
     * Synchronizes Spanish (or secondary) translation words word-by-word directly onto the
     * primary vocal word timeline so pauses, cadence, and fast/slow syllables in the sung English
     * words are mirrored accurately in the Spanish subtitle.
     */
    fun alignTranslationWordsToPrimary(
        translationText: String,
        primaryWords: List<WordTiming>,
        phraseStartMs: Long,
        phraseEndMs: Long,
        confidence: Float = 0.85f
    ): List<WordTiming> {
        val tokens = translationText.split(Regex("\\s+")).filter { it.isNotBlank() }
        if (tokens.isEmpty()) return emptyList()

        val safePhraseStart = phraseStartMs.coerceAtLeast(0L)
        val safePhraseEnd = phraseEndMs.coerceAtLeast(safePhraseStart + 120L)

        val esWeights = tokens.map { word ->
            word.lowercase().count { it in "aeiouáéíóúü" }.coerceAtLeast(1).toFloat()
        }
        val esTotalWeight = esWeights.sum().coerceAtLeast(1f)

        val validPrimary = primaryWords
            .filter { it.text.isNotBlank() }
            .sortedBy { it.startMs }

        if (validPrimary.isEmpty()) {
            val spanMs = (safePhraseEnd - safePhraseStart).coerceAtLeast(tokens.size * 50L)
            var acc = 0f
            return tokens.mapIndexed { idx, token ->
                val ws = safePhraseStart + ((acc / esTotalWeight) * spanMs).toLong()
                acc += esWeights[idx]
                val we = if (idx == tokens.lastIndex) {
                    safePhraseEnd.coerceAtLeast(ws + 45L)
                } else {
                    (safePhraseStart + ((acc / esTotalWeight) * spanMs).toLong())
                        .coerceIn(ws + 45L, safePhraseEnd)
                }
                WordTiming(text = token, startMs = ws, endMs = we, confidence = confidence)
            }
        }

        // Map Spanish progress through active vocal intervals of the primary words
        // so pauses between primary words automatically pause Spanish progression too.
        val primaryDurations = validPrimary.map { w ->
            (w.endMs - w.startMs).coerceAtLeast(45L).toFloat()
        }
        val totalVocalMs = primaryDurations.sum().coerceAtLeast(1f)
        val cumulativeFrac = FloatArray(validPrimary.size + 1)
        var accDur = 0f
        for (i in validPrimary.indices) {
            cumulativeFrac[i] = accDur / totalVocalMs
            accDur += primaryDurations[i]
        }
        cumulativeFrac[validPrimary.size] = 1f

        fun mapProgressToTimeMs(progress: Float, isEnd: Boolean): Long {
            val p = progress.coerceIn(0f, 1f)
            if (p <= 0f) return validPrimary.first().startMs.coerceIn(safePhraseStart, safePhraseEnd)
            if (p >= 1f) return validPrimary.last().endMs.coerceIn(safePhraseStart, safePhraseEnd)
            for (i in validPrimary.indices) {
                val segStart = cumulativeFrac[i]
                val segEnd = cumulativeFrac[i + 1]
                val inside = if (isEnd) (p > segStart && p <= segEnd) else (p >= segStart && p < segEnd)
                if (inside) {
                    val segWidth = (segEnd - segStart).coerceAtLeast(0.0001f)
                    val localFrac = ((p - segStart) / segWidth).coerceIn(0f, 1f)
                    val w = validPrimary[i]
                    val wStart = w.startMs.coerceIn(safePhraseStart, safePhraseEnd)
                    val wEnd = w.endMs.coerceIn(wStart, safePhraseEnd)
                    return (wStart + ((wEnd - wStart) * localFrac).toLong()).coerceIn(safePhraseStart, safePhraseEnd)
                }
            }
            return validPrimary.last().endMs.coerceIn(safePhraseStart, safePhraseEnd)
        }

        val result = mutableListOf<WordTiming>()
        var accWeight = 0f
        var cursor = safePhraseStart
        tokens.forEachIndexed { idx, token ->
            val startFrac = accWeight / esTotalWeight
            accWeight += esWeights[idx]
            val endFrac = if (idx == tokens.lastIndex) 1f else (accWeight / esTotalWeight)

            val rawStart = mapProgressToTimeMs(startFrac, isEnd = false)
            val ws = rawStart.coerceIn(cursor, safePhraseEnd)
            val rawEnd = if (idx == tokens.lastIndex) {
                validPrimary.last().endMs.coerceIn(ws, safePhraseEnd)
            } else {
                mapProgressToTimeMs(endFrac, isEnd = true)
            }
            val we = rawEnd
                .coerceAtLeast((ws + 45L).coerceAtMost(safePhraseEnd))
                .coerceAtMost(safePhraseEnd)
            result.add(
                WordTiming(
                    text = token,
                    startMs = ws,
                    endMs = we.coerceAtLeast(ws + 40L).coerceAtMost(safePhraseEnd.coerceAtLeast(ws + 40L)),
                    confidence = confidence
                )
            )
            cursor = ws
        }
        return result
    }

    fun formatMs(ms: Long): String {
        val safe = ms.coerceAtLeast(0L)
        val totalSeconds = safe / 1000L
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L
        val millis = (safe % 1000L) / 10L
        return String.format("%02d:%02d.%02d", minutes, seconds, millis)
    }
}
