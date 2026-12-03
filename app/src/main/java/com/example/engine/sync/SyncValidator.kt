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

            val cleanedTranslationWords = cleanWordsForPhrase(
                words = phrase.translationWords,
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

    fun formatMs(ms: Long): String {
        val safe = ms.coerceAtLeast(0L)
        val totalSeconds = safe / 1000L
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L
        val millis = (safe % 1000L) / 10L
        return String.format("%02d:%02d.%02d", minutes, seconds, millis)
    }
}
