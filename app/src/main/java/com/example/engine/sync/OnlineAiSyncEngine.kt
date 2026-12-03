package com.example.engine.sync

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.domain.model.DiagnosticSeverity
import com.example.domain.model.LyricPhrase
import com.example.domain.model.SyncDiagnostic
import com.example.domain.model.SyncGranularity
import com.example.domain.model.WordTiming
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "OnlineAiSyncEngine"

class OnlineAiSyncEngine(private val context: Context) {

    // Compact JSON schema prevents output token truncation on full-length songs.
    private val alignmentSchema = Schema.obj(
        properties = mapOf(
            "phrases" to Schema.array(
                description = "Ordered list of aligned lyric phrases matching sung vocals",
                items = Schema.obj(
                    properties = mapOf(
                        "t" to Schema.string(description = "Exact lyric phrase text"),
                        "s" to Schema.integer(description = "Phrase vocal start time in ms"),
                        "e" to Schema.integer(description = "Phrase vocal end time in ms"),
                        "c" to Schema.double(description = "Confidence 0.0 to 1.0"),
                        "w" to Schema.array(
                            description = "Word-by-word timings inside this phrase",
                            items = Schema.obj(
                                properties = mapOf(
                                    "t" to Schema.string(description = "Word text"),
                                    "s" to Schema.integer(description = "Word start ms"),
                                    "e" to Schema.integer(description = "Word end ms")
                                )
                            )
                        )
                    ),
                    optionalProperties = listOf("w")
                )
            ),
            "issues" to Schema.array(
                description = "Optional detected alignment issues in Spanish",
                items = Schema.obj(
                    properties = mapOf(
                        "severity" to Schema.enumeration(
                            values = listOf("INFO", "WARNING", "ERROR"),
                            description = "Severity level"
                        ),
                        "title" to Schema.string(description = "Short title in Spanish"),
                        "detail" to Schema.string(description = "Short actionable detail in Spanish")
                    )
                )
            )
        ),
        optionalProperties = listOf("issues")
    )

    // Strict bilingual schema: guarantees 'es' and 'ew' are ALWAYS returned and synced to the song
    private val bilingualAlignmentSchema = Schema.obj(
        properties = mapOf(
            "phrases" to Schema.array(
                description = "Ordered list of bilingual lyric phrases synced to the audio",
                items = Schema.obj(
                    properties = mapOf(
                        "t" to Schema.string(description = "Exact primary/English lyric phrase text"),
                        "s" to Schema.integer(description = "Phrase vocal start time in ms"),
                        "e" to Schema.integer(description = "Phrase vocal end time in ms"),
                        "c" to Schema.double(description = "Confidence 0.0 to 1.0"),
                        "w" to Schema.array(
                            description = "Word-by-word timings for the primary/English phrase",
                            items = Schema.obj(
                                properties = mapOf(
                                    "t" to Schema.string(description = "Word text"),
                                    "s" to Schema.integer(description = "Word start ms"),
                                    "e" to Schema.integer(description = "Word end ms")
                                )
                            )
                        ),
                        "es" to Schema.string(description = "Exact corresponding Spanish subtitle line synced to this phrase"),
                        "ew" to Schema.array(
                            description = "Word-by-word timings for the Spanish subtitle synced inside [s, e]",
                            items = Schema.obj(
                                properties = mapOf(
                                    "t" to Schema.string(description = "Spanish word text"),
                                    "s" to Schema.integer(description = "Spanish word start ms"),
                                    "e" to Schema.integer(description = "Spanish word end ms")
                                )
                            )
                        )
                    )
                )
            ),
            "issues" to Schema.array(
                description = "Optional detected alignment issues in Spanish",
                items = Schema.obj(
                    properties = mapOf(
                        "severity" to Schema.enumeration(
                            values = listOf("INFO", "WARNING", "ERROR"),
                            description = "Severity level"
                        ),
                        "title" to Schema.string(description = "Short title in Spanish"),
                        "detail" to Schema.string(description = "Short actionable detail in Spanish")
                    )
                )
            )
        ),
        optionalProperties = listOf("issues")
    )

    // Lazy initialization per Firebase AI Logic contract
    private val model by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = alignmentSchema
                temperature = 0.1f
                maxOutputTokens = 16384
            }
        )
    }

    private val bilingualModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = bilingualAlignmentSchema
                temperature = 0.1f
                maxOutputTokens = 16384
            }
        )
    }

    suspend fun alignLyricsWithAudio(
        audioUri: Uri,
        rawLyrics: String,
        spanishLyrics: String = "",
        granularity: SyncGranularity,
        trimStartMs: Long = 0L,
        trimEndMs: Long = 0L,
        onStatus: (String) -> Unit
    ): ValidatedSyncOutput {
        onStatus("Preparando pista de audio (normalizando a WAV/MP3)...")
        val payload = AudioTrackExtractor.extractAudioForCloud(
            context = context,
            sourceUri = audioUri,
            trimStartMs = trimStartMs,
            trimEndMs = trimEndMs
        )

        val primaryLinesList = rawLyrics
            .lines()
            .map { it.trim() }
            .filter { it.isNotBlank() }

        val spanishLinesList = spanishLyrics
            .lines()
            .map { it.trim() }
            .filter { it.isNotBlank() }

        val isBilingual = spanishLinesList.isNotEmpty()
        onStatus(
            if (isBilingual) {
                "Sincronizando inglés y subtítulos en español con IA (${payload.bytes.size / 1024} KB)..."
            } else {
                "Analizando voz cantada con IA (${payload.bytes.size / 1024} KB)..."
            }
        )

        val maxMs = if (payload.durationMs > 0L) payload.durationMs else 600_000L
        val prompt = buildString {
            appendLine("Alinea la voz cantada del audio adjunto (duración total: $maxMs ms) con cada línea exacta de la letra.")
            appendLine("Reglas:")
            appendLine("1. Detecta intros instrumentales, silencios y pausas reales; NO repartas líneas uniformemente.")
            appendLine("2. Usa milisegundos enteros ordenados dentro de [0, $maxMs] con respecto al inicio (0 ms) del audio adjunto.")
            appendLine("3. Conserva el texto exacto de cada frase y palabra proporcionada (sin incluir los números de línea).")
            if (granularity == SyncGranularity.WORD_BY_WORD) {
                appendLine("4. Incluye el arreglo 'w' con inicio 's' y fin 'e' en ms para cada palabra de cada frase.")
            } else {
                appendLine("4. Prioriza máxima precisión en 's' y 'e' de cada frase e incluye 'w' para sus palabras.")
            }
            if (isBilingual) {
                appendLine("5. OBLIGATORIO BILINGÜE: Para CADA frase debes completar 'es' con su línea exacta de SUBTÍTULOS EN ESPAÑOL (emparejada por significado con la frase cantada) y 'ew' con el inicio 's' y fin 'e' en ms de CADA palabra en español dentro del intervalo [s, e] de esa frase para que los subtítulos en español avancen en perfecta sincronía con la voz y con la letra en inglés.")
                appendLine("6. Si hay baja claridad vocal, desfase o diferente cantidad de líneas entre idiomas, reduce 'c' (<0.65) e indícalo en 'issues' en español.")
            } else {
                appendLine("5. Si hay baja claridad vocal o versos ausentes, reduce 'c' (<0.65) e indícalo en 'issues' en español.")
            }
            appendLine()
            appendLine("LETRA PRINCIPAL (${primaryLinesList.size} líneas):")
            primaryLinesList.forEachIndexed { idx, line -> appendLine("${idx + 1}. $line") }
            if (isBilingual) {
                appendLine()
                appendLine("SUBTÍTULOS EN ESPAÑOL (${spanishLinesList.size} líneas):")
                spanishLinesList.forEachIndexed { idx, line -> appendLine("${idx + 1}. $line") }
            }
        }

        val activeModel = if (isBilingual) bilingualModel else model
        val responseText = try {
            withTimeout(60_000L) {
                val response = activeModel.generateContent(
                    content {
                        inlineData(payload.bytes, payload.mimeType)
                        text(prompt)
                    }
                )
                response.text
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Online AI alignment timed out", e)
            throw IllegalStateException(
                "La sincronización online superó los 60 s. Recorta el fragmento o usa el motor acústico Offline VAD."
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Online AI alignment failed", e)
            throw IllegalStateException(
                "Error del servicio de IA online: ${e.localizedMessage ?: "verifica tu conexión a Internet."}"
            )
        }

        if (responseText.isNullOrBlank()) {
            throw IllegalStateException("El motor de IA devolvió una respuesta vacía. Reintenta o usa VAD Offline.")
        }

        onStatus("Validando tiempos y detectando posibles errores...")
        return parseStructuredJson(responseText, rawLyrics, payload.durationMs)
    }

    private fun parseStructuredJson(
        jsonString: String,
        rawLyrics: String,
        audioDurationMs: Long
    ): ValidatedSyncOutput {
        val root = JSONObject(jsonString)
        val phrasesArray = root.optJSONArray("phrases")
        val phrases = mutableListOf<LyricPhrase>()

        if (phrasesArray != null) {
            for (i in 0 until phrasesArray.length()) {
                val pObj = phrasesArray.getJSONObject(i)
                val text = pObj.optString("t").ifBlank { pObj.optString("text") }.trim()
                if (text.isBlank()) continue
                val startMs = if (pObj.has("s")) pObj.optLong("s", 0L) else pObj.optLong("startMs", 0L)
                val endMs = if (pObj.has("e")) pObj.optLong("e", startMs + 500L) else pObj.optLong("endMs", startMs + 500L)
                val confidence = (if (pObj.has("c")) pObj.optDouble("c", 0.85) else pObj.optDouble("confidence", 0.85))
                    .toFloat().coerceIn(0f, 1f)

                val wordsArray = pObj.optJSONArray("w") ?: pObj.optJSONArray("words")
                val words = mutableListOf<WordTiming>()
                if (wordsArray != null) {
                    for (j in 0 until wordsArray.length()) {
                        val wObj = wordsArray.getJSONObject(j)
                        val wText = wObj.optString("t").ifBlank { wObj.optString("text") }.trim()
                        if (wText.isBlank()) continue
                        val ws = if (wObj.has("s")) wObj.optLong("s", startMs) else wObj.optLong("startMs", startMs)
                        val we = if (wObj.has("e")) wObj.optLong("e", endMs) else wObj.optLong("endMs", endMs)
                        words.add(
                            WordTiming(
                                text = wText,
                                startMs = ws,
                                endMs = we,
                                confidence = confidence
                            )
                        )
                    }
                }

                // If phrase-by-phrase mode omitted words, populate phrase-bounded word tokens weighted by syllables
                val finalWords = if (words.isNotEmpty()) {
                    words
                } else {
                    buildWeightedFallbackWords(text, startMs, endMs, confidence)
                }

                // Parse optional bilingual Spanish translation and its synchronized word timings
                val esText = pObj.optString("es").trim().ifBlank { null }
                val ewArray = pObj.optJSONArray("ew")
                val esWords = mutableListOf<WordTiming>()
                if (ewArray != null) {
                    for (j in 0 until ewArray.length()) {
                        val wObj = ewArray.getJSONObject(j)
                        val wText = wObj.optString("t").ifBlank { wObj.optString("text") }.trim()
                        if (wText.isBlank()) continue
                        val ws = if (wObj.has("s")) wObj.optLong("s", startMs) else wObj.optLong("startMs", startMs)
                        val we = if (wObj.has("e")) wObj.optLong("e", endMs) else wObj.optLong("endMs", endMs)
                        esWords.add(
                            WordTiming(
                                text = wText,
                                startMs = ws,
                                endMs = we,
                                confidence = confidence
                            )
                        )
                    }
                }
                val finalEsWords = when {
                    esWords.isNotEmpty() -> esWords
                    !esText.isNullOrBlank() -> buildWeightedFallbackWords(esText, startMs, endMs, confidence)
                    else -> emptyList()
                }

                phrases.add(
                    LyricPhrase(
                        text = text,
                        startMs = startMs,
                        endMs = endMs,
                        words = finalWords,
                        confidence = confidence,
                        translationText = esText,
                        translationWords = finalEsWords
                    )
                )
            }
        }

        val issuesArray = root.optJSONArray("issues")
        val extraDiagnostics = mutableListOf<SyncDiagnostic>()
        if (issuesArray != null) {
            for (i in 0 until issuesArray.length()) {
                val issueObj = issuesArray.getJSONObject(i)
                val severityStr = issueObj.optString("severity", "INFO")
                val severity = runCatching { DiagnosticSeverity.valueOf(severityStr) }
                    .getOrDefault(DiagnosticSeverity.INFO)
                val title = issueObj.optString("title").trim()
                val detail = issueObj.optString("detail").trim()
                if (title.isNotBlank()) {
                    extraDiagnostics.add(SyncDiagnostic(severity, title, detail))
                }
            }
        }

        return SyncValidator.validateAndClean(
            rawPhrases = phrases,
            rawLyrics = rawLyrics,
            audioDurationMs = audioDurationMs,
            extraDiagnostics = extraDiagnostics
        )
    }

    private fun buildWeightedFallbackWords(
        phraseText: String,
        startMs: Long,
        endMs: Long,
        confidence: Float
    ): List<WordTiming> {
        val tokens = phraseText.split(Regex("\\s+")).filter { it.isNotBlank() }
        if (tokens.isEmpty()) return emptyList()
        val weights = tokens.map { word ->
            word.lowercase().count { it in "aeiouáéíóúü" }.coerceAtLeast(1).toFloat()
        }
        val total = weights.sum().coerceAtLeast(1f)
        val span = (endMs - startMs).coerceAtLeast(tokens.size * 50L)
        var acc = 0f
        return tokens.mapIndexed { idx, token ->
            val ws = startMs + ((acc / total) * span).toLong()
            acc += weights[idx]
            val we = if (idx == tokens.lastIndex) endMs else (startMs + ((acc / total) * span).toLong()).coerceAtLeast(ws + 45L)
            WordTiming(text = token, startMs = ws, endMs = we, confidence = confidence)
        }
    }
}
