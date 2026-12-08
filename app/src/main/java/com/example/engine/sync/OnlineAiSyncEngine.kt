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
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "OnlineAiSyncEngine"
private const val PRIMARY_SYNC_TIMEOUT_MS = 30_000L
private const val FALLBACK_SYNC_TIMEOUT_MS = 40_000L
private const val LONG_SONG_DURATION_THRESHOLD_MS = 115_000L
private const val LONG_SONG_LINES_THRESHOLD = 28
private const val CHUNK_STEP_MS = 82_000L
private const val CHUNK_OVERLAP_MS = 4_000L
private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")

class OnlineAiSyncEngine(private val context: Context) {

    // Compact JSON schema prevents output token truncation on full-length songs.
    private val alignmentSchema = Schema.obj(
        properties = mapOf(
            "phrases" to Schema.array(
                description = "Ordered list of aligned lyric phrases matching sung vocals",
                items = Schema.obj(
                    properties = mapOf(
                        "idx" to Schema.integer(description = "1-based line number from LETRA PRINCIPAL"),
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
                    optionalProperties = listOf("idx", "w")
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
                        "idx" to Schema.integer(description = "1-based line number from LETRA PRINCIPAL"),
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
                    ),
                    optionalProperties = listOf("idx")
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

    // Lazy initialization per Firebase AI Logic contract with explicit thinkingConfig & failover
    private val model by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = alignmentSchema
                temperature = 0.1f
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            }
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = alignmentSchema
                temperature = 0.1f
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            }
        )
    }

    private val bilingualModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = bilingualAlignmentSchema
                temperature = 0.1f
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            }
        )
    }

    private val bilingualFallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = bilingualAlignmentSchema
                temperature = 0.1f
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            }
        )
    }

    private fun isTransientFailure(t: Throwable): Boolean = when (t) {
        is TimeoutCancellationException,
        is RequestTimeoutException,
        is QuotaExceededException -> true
        is ServerException -> {
            val msg = t.message.orEmpty()
            !NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg) &&
                (TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || msg.isBlank())
        }
        else -> false
    }

    private suspend fun collectStreamedJson(targetModel: GenerativeModel, requestContent: Content): String {
        val sb = StringBuilder()
        targetModel.generateContentStream(requestContent).collect { chunk ->
            chunk.text?.let { sb.append(it) }
        }
        return sb.toString()
    }

    private suspend fun generateJsonWithFailover(
        primaryModel: GenerativeModel,
        secondaryModel: GenerativeModel,
        requestContent: Content,
        onStatus: (String) -> Unit
    ): String {
        val responseText = try {
            withTimeout(PRIMARY_SYNC_TIMEOUT_MS) {
                collectStreamedJson(primaryModel, requestContent)
            }
        } catch (primaryErr: Exception) {
            if (primaryErr is CancellationException && primaryErr !is TimeoutCancellationException) {
                throw primaryErr
            }
            if (!isTransientFailure(primaryErr)) {
                Log.e(TAG, "Online AI alignment failed (non-transient)", primaryErr)
                throw IllegalStateException(
                    "Error del servicio de IA online: ${primaryErr.localizedMessage ?: "verifica tu conexión a Internet."}"
                )
            }
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary AI model failed transiently; failing over to flash-lite", primaryErr)
            onStatus("Modelo principal ocupado; cambiando a motor IA rápido...")
            try {
                withTimeout(FALLBACK_SYNC_TIMEOUT_MS) {
                    collectStreamedJson(secondaryModel, requestContent)
                }
            } catch (fallbackTimeout: TimeoutCancellationException) {
                Log.e(TAG, "Fallback AI alignment timed out", fallbackTimeout)
                throw IllegalStateException(
                    "La sincronización online superó el tiempo límite. Recorta el fragmento o usa el motor acústico Offline VAD."
                )
            } catch (ce: CancellationException) {
                throw ce
            } catch (fallbackErr: Exception) {
                Log.e(TAG, "Fallback AI alignment failed", fallbackErr)
                throw IllegalStateException(
                    "Error del servicio de IA online: ${fallbackErr.localizedMessage ?: "verifica tu conexión a Internet."}"
                )
            }
        }

        if (responseText.isBlank()) {
            throw IllegalStateException("El motor de IA devolvió una respuesta vacía. Reintenta o usa VAD Offline.")
        }
        return responseText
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
        val primaryLinesList = rawLyrics
            .lines()
            .map { it.trim() }
            .filter { it.isNotBlank() }

        val spanishLinesList = spanishLyrics
            .lines()
            .map { it.trim() }
            .filter { it.isNotBlank() }

        val isBilingual = spanishLinesList.isNotEmpty()
        val probe = AudioTrackExtractor.probeMedia(context, audioUri)
        val effectiveStartMs = trimStartMs.coerceAtLeast(0L)
        val effectiveEndMs = if (trimEndMs > effectiveStartMs) {
            if (probe.durationMs > 0L) trimEndMs.coerceAtMost(probe.durationMs) else trimEndMs
        } else {
            probe.durationMs
        }
        val effectiveDurationMs = (effectiveEndMs - effectiveStartMs).coerceAtLeast(0L)

        // Chunked alignment path prevents 8192-token truncation & timeouts on long 4–6+ minute tracks
        if (effectiveDurationMs > LONG_SONG_DURATION_THRESHOLD_MS ||
            (effectiveDurationMs > 0L && primaryLinesList.size > LONG_SONG_LINES_THRESHOLD)
        ) {
            return alignLongSongInChunks(
                audioUri = audioUri,
                rawLyrics = rawLyrics,
                primaryLinesList = primaryLinesList,
                spanishLinesList = spanishLinesList,
                isBilingual = isBilingual,
                granularity = granularity,
                effectiveStartMs = effectiveStartMs,
                effectiveEndMs = effectiveEndMs,
                onStatus = onStatus
            )
        }

        onStatus("Preparando pista de audio (normalizando a WAV/MP3)...")
        val payload = AudioTrackExtractor.extractAudioForCloud(
            context = context,
            sourceUri = audioUri,
            trimStartMs = trimStartMs,
            trimEndMs = trimEndMs
        )

        onStatus(
            if (isBilingual) {
                "Sincronizando inglés y subtítulos en español con IA (${payload.bytes.size / 1024} KB)..."
            } else {
                "Analizando voz cantada con IA (${payload.bytes.size / 1024} KB)..."
            }
        )

        val maxMs = if (payload.durationMs > 0L) payload.durationMs else 600_000L
        val prompt = buildSinglePassPrompt(
            maxMs = maxMs,
            granularity = granularity,
            isBilingual = isBilingual,
            primaryLinesList = primaryLinesList,
            spanishLinesList = spanishLinesList
        )

        val primaryModel = if (isBilingual) bilingualModel else model
        val secondaryModel = if (isBilingual) bilingualFallbackModel else fallbackModel
        val requestContent = content {
            inlineData(payload.bytes, payload.mimeType)
            text(prompt)
        }

        val responseText = generateJsonWithFailover(
            primaryModel = primaryModel,
            secondaryModel = secondaryModel,
            requestContent = requestContent,
            onStatus = onStatus
        )

        onStatus("Validando tiempos y detectando posibles errores...")
        val parsed = parseStructuredPayload(responseText)
        return SyncValidator.validateAndClean(
            rawPhrases = parsed.phrases.map { it.phrase },
            rawLyrics = rawLyrics,
            audioDurationMs = payload.durationMs,
            extraDiagnostics = parsed.diagnostics
        )
    }

    private suspend fun alignLongSongInChunks(
        audioUri: Uri,
        rawLyrics: String,
        primaryLinesList: List<String>,
        spanishLinesList: List<String>,
        isBilingual: Boolean,
        granularity: SyncGranularity,
        effectiveStartMs: Long,
        effectiveEndMs: Long,
        onStatus: (String) -> Unit
    ): ValidatedSyncOutput {
        val totalSpanMs = (effectiveEndMs - effectiveStartMs).coerceAtLeast(1L)
        val windows = buildChunkWindows(effectiveStartMs, effectiveEndMs)
        val primaryModel = if (isBilingual) bilingualModel else model
        val secondaryModel = if (isBilingual) bilingualFallbackModel else fallbackModel

        data class AcceptedEntry(
            val lineIdx: Int?,
            val chunkCenterDist: Long,
            val phrase: LyricPhrase
        )

        val accepted = mutableListOf<AcceptedEntry>()
        val extraDiagnostics = mutableListOf<SyncDiagnostic>()
        var lastMatchedLineOneBased = 0

        windows.forEachIndexed { chunkIdx, (winStart, winEnd) ->
            currentCoroutineContext().ensureActive()
            val relStart = winStart - effectiveStartMs
            val relEnd = winEnd - effectiveStartMs
            onStatus(
                "Sincronizando bloque ${chunkIdx + 1}/${windows.size} (${SyncValidator.formatMs(relStart)}–${SyncValidator.formatMs(relEnd)})..."
            )
            val chunkPayload = AudioTrackExtractor.extractAudioChunkWav(
                context = context,
                sourceUri = audioUri,
                chunkStartMs = winStart,
                chunkEndMs = winEnd,
                targetSampleRate = 16_000
            ) ?: return@forEachIndexed

            val chunkDurationMs = chunkPayload.durationMs.coerceAtLeast(winEnd - winStart)
            val prompt = buildChunkPrompt(
                chunkIdx = chunkIdx,
                totalChunks = windows.size,
                chunkDurationMs = chunkDurationMs,
                chunkGlobalStartMs = relStart,
                chunkGlobalEndMs = relEnd,
                alreadyAlignedUpTo = lastMatchedLineOneBased,
                granularity = granularity,
                isBilingual = isBilingual,
                primaryLinesList = primaryLinesList,
                spanishLinesList = spanishLinesList
            )

            val requestContent = content {
                inlineData(chunkPayload.bytes, chunkPayload.mimeType)
                text(prompt)
            }

            val jsonText = generateJsonWithFailover(
                primaryModel = primaryModel,
                secondaryModel = secondaryModel,
                requestContent = requestContent,
                onStatus = onStatus
            )
            val parsed = parseStructuredPayload(jsonText)
            extraDiagnostics.addAll(parsed.diagnostics)

            val chunkCenterLocal = chunkDurationMs / 2L
            parsed.phrases.forEach { indexed ->
                val localPhrase = indexed.phrase
                val localMid = (localPhrase.startMs + localPhrase.endMs) / 2L
                val centerDist = kotlin.math.abs(localMid - chunkCenterLocal)
                val shifted = shiftPhraseByOffset(localPhrase, relStart, totalSpanMs)

                val existingIdx = accepted.indexOfFirst { existing ->
                    val sameLineIdx = indexed.lineIdx != null && existing.lineIdx == indexed.lineIdx &&
                        kotlin.math.abs(existing.phrase.startMs - shifted.startMs) < 12_000L
                    val sameTextNear = existing.phrase.text.equals(shifted.text, ignoreCase = true) &&
                        kotlin.math.abs(existing.phrase.startMs - shifted.startMs) < 5_500L
                    sameLineIdx || sameTextNear
                }

                if (existingIdx >= 0) {
                    if (centerDist < accepted[existingIdx].chunkCenterDist) {
                        accepted[existingIdx] = AcceptedEntry(indexed.lineIdx, centerDist, shifted)
                    }
                } else {
                    accepted.add(AcceptedEntry(indexed.lineIdx, centerDist, shifted))
                }

                val inferredIdx = indexed.lineIdx ?: (primaryLinesList.indexOfFirst {
                    it.equals(shifted.text, ignoreCase = true)
                }.takeIf { it >= 0 }?.plus(1))
                if (inferredIdx != null && inferredIdx > lastMatchedLineOneBased) {
                    lastMatchedLineOneBased = inferredIdx
                }
            }
        }

        if (accepted.isEmpty()) {
            throw IllegalStateException("El motor de IA no detectó líneas cantadas en los bloques del audio. Reintenta o usa VAD Offline.")
        }

        extraDiagnostics.add(
            0,
            SyncDiagnostic(
                severity = DiagnosticSeverity.INFO,
                title = "Sincronización por bloques completada (${windows.size} segmentos)",
                detail = "Canción larga procesada en ${windows.size} tramos de audio de alta claridad (16 kHz) sin recorte de letra."
            )
        )

        onStatus("Unificando y validando los ${accepted.size} versos sincronizados...")
        val mergedPhrases = accepted.map { it.phrase }.sortedBy { it.startMs }
        return SyncValidator.validateAndClean(
            rawPhrases = mergedPhrases,
            rawLyrics = rawLyrics,
            audioDurationMs = totalSpanMs,
            extraDiagnostics = extraDiagnostics
        )
    }

    private fun buildChunkWindows(startMs: Long, endMs: Long): List<Pair<Long, Long>> {
        val windows = mutableListOf<Pair<Long, Long>>()
        var cursor = startMs
        while (cursor < endMs) {
            val remaining = endMs - cursor
            if (remaining <= CHUNK_STEP_MS + 14_000L) {
                windows.add(cursor to endMs)
                break
            }
            val winEnd = (cursor + CHUNK_STEP_MS + CHUNK_OVERLAP_MS).coerceAtMost(endMs)
            windows.add(cursor to winEnd)
            cursor += CHUNK_STEP_MS
        }
        return windows
    }

    private fun shiftPhraseByOffset(
        phrase: LyricPhrase,
        offsetMs: Long,
        maxTotalDurationMs: Long
    ): LyricPhrase {
        val newStart = (phrase.startMs + offsetMs).coerceIn(0L, (maxTotalDurationMs - 120L).coerceAtLeast(0L))
        val newEnd = (phrase.endMs + offsetMs).coerceIn(newStart + 120L, maxTotalDurationMs.coerceAtLeast(newStart + 120L))

        fun shiftWords(list: List<WordTiming>): List<WordTiming> = list.map { w ->
            val ws = (w.startMs + offsetMs).coerceIn(newStart, newEnd)
            val we = (w.endMs + offsetMs).coerceIn(ws + 40L, newEnd.coerceAtLeast(ws + 40L))
            w.copy(startMs = ws, endMs = we)
        }

        return phrase.copy(
            startMs = newStart,
            endMs = newEnd,
            words = shiftWords(phrase.words),
            translationWords = shiftWords(phrase.translationWords)
        )
    }

    private fun buildSinglePassPrompt(
        maxMs: Long,
        granularity: SyncGranularity,
        isBilingual: Boolean,
        primaryLinesList: List<String>,
        spanishLinesList: List<String>
    ): String = buildString {
        appendLine("Alinea la voz cantada del audio adjunto (duración total: $maxMs ms) con cada línea exacta de la letra.")
        appendLine("Reglas:")
        appendLine("1. Detecta intros instrumentales, silencios y pausas reales; NO repartas líneas uniformemente.")
        appendLine("2. Usa milisegundos enteros ordenados dentro de [0, $maxMs] con respecto al inicio (0 ms) del audio adjunto.")
        appendLine("3. Conserva el texto exacto de cada frase y palabra proporcionada (sin incluir los números de línea) e incluye 'idx' con su número de línea 1..${primaryLinesList.size}.")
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

    private fun buildChunkPrompt(
        chunkIdx: Int,
        totalChunks: Int,
        chunkDurationMs: Long,
        chunkGlobalStartMs: Long,
        chunkGlobalEndMs: Long,
        alreadyAlignedUpTo: Int,
        granularity: SyncGranularity,
        isBilingual: Boolean,
        primaryLinesList: List<String>,
        spanishLinesList: List<String>
    ): String = buildString {
        appendLine("Este audio es el bloque ${chunkIdx + 1} de $totalChunks (fragmento desde ${SyncValidator.formatMs(chunkGlobalStartMs)} hasta ${SyncValidator.formatMs(chunkGlobalEndMs)}, duración local de este archivo: $chunkDurationMs ms).")
        appendLine("Reglas ESTRICTAS:")
        appendLine("1. Devuelve ÚNICAMENTE las líneas que realmente se cantan dentro de este fragmento de audio.")
        appendLine("2. Si este fragmento es puramente instrumental, devuelve phrases=[].")
        appendLine("3. Todos los milisegundos ('s' y 'e') deben estar dentro de [0, $chunkDurationMs] medidos desde el inicio (0 ms) de ESTE fragmento de audio.")
        appendLine("4. Para cada frase devuelta, indica obligatoriamente 'idx' (su número de línea 1..${primaryLinesList.size}) y el texto exacto 't' sin el número.")
        if (alreadyAlignedUpTo > 0) {
            appendLine("5. Los bloques anteriores ya alinearon hasta la línea #$alreadyAlignedUpTo; continúa normalmente con las líneas cantadas aquí (o repeticiones de coro si suenan en este bloque).")
        } else {
            appendLine("5. Detecta intros instrumentales y pausas reales; no fuerces líneas si no suenan en este bloque.")
        }
        if (granularity == SyncGranularity.WORD_BY_WORD) {
            appendLine("6. Incluye 'w' con inicio 's' y fin 'e' en ms para cada palabra.")
        } else {
            appendLine("6. Prioriza precisión en 's' y 'e' de cada frase e incluye 'w' por palabra.")
        }
        if (isBilingual) {
            appendLine("7. BILINGÜE OBLIGATORIO: Completa 'es' con la línea de SUBTÍTULOS EN ESPAÑOL correspondiente y 'ew' con sus palabras dentro de [s, e].")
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

    private data class IndexedParsedPhrase(
        val lineIdx: Int?,
        val phrase: LyricPhrase
    )

    private data class ParsedPayload(
        val phrases: List<IndexedParsedPhrase>,
        val diagnostics: List<SyncDiagnostic>
    )

    private fun parseStructuredPayload(jsonString: String): ParsedPayload {
        val root = JSONObject(jsonString)
        val phrasesArray = root.optJSONArray("phrases")
        val phrases = mutableListOf<IndexedParsedPhrase>()

        if (phrasesArray != null) {
            for (i in 0 until phrasesArray.length()) {
                val pObj = phrasesArray.getJSONObject(i)
                val lineIdx = if (pObj.has("idx")) pObj.optInt("idx", -1).takeIf { it > 0 } else null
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
                    !esText.isNullOrBlank() -> SyncValidator.alignTranslationWordsToPrimary(
                        translationText = esText,
                        primaryWords = finalWords,
                        phraseStartMs = startMs,
                        phraseEndMs = endMs,
                        confidence = confidence
                    )
                    else -> emptyList()
                }

                phrases.add(
                    IndexedParsedPhrase(
                        lineIdx = lineIdx,
                        phrase = LyricPhrase(
                            text = text,
                            startMs = startMs,
                            endMs = endMs,
                            words = finalWords,
                            confidence = confidence,
                            translationText = esText,
                            translationWords = finalEsWords
                        )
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

        return ParsedPayload(phrases = phrases, diagnostics = extraDiagnostics)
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
