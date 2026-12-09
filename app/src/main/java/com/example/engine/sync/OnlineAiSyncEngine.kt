package com.example.engine.sync

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.core.GeminiResilience
import com.example.core.RecoverableAiPayloadException
import com.example.domain.model.DiagnosticSeverity
import com.example.domain.model.LyricPhrase
import com.example.domain.model.SyncDiagnostic
import com.example.domain.model.SyncGranularity
import com.example.domain.model.WordTiming
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlin.math.abs

private const val TAG = "OnlineAiSyncEngine"
private const val PRIMARY_SYNC_TIMEOUT_MS = 38_000L
private const val FALLBACK_SYNC_TIMEOUT_MS = 48_000L
private const val LONG_SONG_DURATION_THRESHOLD_MS = 65_000L
private const val LONG_SONG_LINES_THRESHOLD = 18
private const val CHUNK_STEP_MS = 50_000L
private const val CHUNK_OVERLAP_MS = 4_000L
private const val MIN_SUBDIVIDE_HALF_MS = 22_000L

class OnlineAiSyncEngine(private val context: Context) {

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

    // Bilingual schema returns exact paired Spanish text 'es'; word timings for 'es' are computed
    // deterministically by SyncValidator.alignTranslationWordsToPrimary to halve token overhead.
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
                        "es" to Schema.string(description = "Exact corresponding Spanish subtitle line synced to this phrase")
                    ),
                    optionalProperties = listOf("idx", "w", "es")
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

    private suspend fun executeSyncRequest(
        primaryModel: GenerativeModel,
        secondaryModel: GenerativeModel,
        requestContent: Content,
        primaryLinesList: List<String>,
        spanishLinesList: List<String>,
        requireNonEmptyPhrases: Boolean,
        onStatus: (String) -> Unit
    ): ParsedPayload {
        return GeminiResilience.executeWithFailover(
            primaryModel = primaryModel,
            secondaryModel = secondaryModel,
            primaryTimeoutMs = PRIMARY_SYNC_TIMEOUT_MS,
            fallbackTimeoutMs = FALLBACK_SYNC_TIMEOUT_MS,
            streamCall = { target -> GeminiResilience.collectStream(target, requestContent) },
            parseAndValidate = { raw ->
                val parsed = parseStructuredPayload(
                    jsonString = raw,
                    primaryLinesList = primaryLinesList,
                    spanishLinesList = spanishLinesList
                )
                if (requireNonEmptyPhrases && parsed.phrases.isEmpty()) {
                    throw RecoverableAiPayloadException("El modelo devolvió frases vacías; reintentando.")
                }
                parsed
            },
            onFailoverNotice = { notice -> onStatus(notice) }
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

        // Chunked alignment path keeps each request crisp (<1.7 MB audio, <=16 lines), avoiding timeouts/truncation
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

        onStatus("Preparando audio de alta precisión (WAV 16 kHz)...")
        val payload = AudioTrackExtractor.extractAudioForCloud(
            context = context,
            sourceUri = audioUri,
            trimStartMs = trimStartMs,
            trimEndMs = trimEndMs,
            preferWavForClockPrecision = true
        )

        onStatus(
            if (isBilingual) {
                "Sincronizando voz y subtítulos en español con IA (${payload.bytes.size / 1024} KB)..."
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

        val parsed = executeSyncRequest(
            primaryModel = primaryModel,
            secondaryModel = secondaryModel,
            requestContent = requestContent,
            primaryLinesList = primaryLinesList,
            spanishLinesList = spanishLinesList,
            requireNonEmptyPhrases = primaryLinesList.isNotEmpty(),
            onStatus = onStatus
        )

        onStatus("Validando tiempos y generando palabras sincronizadas...")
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

        suspend fun processWindow(
            winStart: Long,
            winEnd: Long,
            label: String,
            allowSubdivide: Boolean
        ) {
            currentCoroutineContext().ensureActive()
            val relStart = winStart - effectiveStartMs
            val relEnd = winEnd - effectiveStartMs
            onStatus(
                "Sincronizando bloque $label (${SyncValidator.formatMs(relStart)}–${SyncValidator.formatMs(relEnd)})..."
            )
            val chunkPayload = AudioTrackExtractor.extractAudioChunkWav(
                context = context,
                sourceUri = audioUri,
                chunkStartMs = winStart,
                chunkEndMs = winEnd,
                targetSampleRate = 16_000
            )
            if (chunkPayload == null) {
                if (winEnd - winStart < 2_500L && accepted.isNotEmpty()) return
                throw IllegalStateException("No se pudo extraer el audio del segmento ${SyncValidator.formatMs(relStart)}–${SyncValidator.formatMs(relEnd)}.")
            }

            val chunkDurationMs = chunkPayload.durationMs.coerceAtLeast(winEnd - winStart)
            val prompt = buildChunkPrompt(
                label = label,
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

            val parsed = try {
                executeSyncRequest(
                    primaryModel = primaryModel,
                    secondaryModel = secondaryModel,
                    requestContent = requestContent,
                    primaryLinesList = primaryLinesList,
                    spanishLinesList = spanishLinesList,
                    requireNonEmptyPhrases = false,
                    onStatus = onStatus
                )
            } catch (chunkErr: Exception) {
                val span = winEnd - winStart
                if (allowSubdivide && span >= MIN_SUBDIVIDE_HALF_MS * 2L && GeminiResilience.isTransientAiFailure(chunkErr)) {
                    Log.w(TAG, "Chunk $label failed after failover; subdividing into two halves", chunkErr)
                    val mid = winStart + span / 2L
                    val firstEnd = (mid + 2_000L).coerceAtMost(winEnd)
                    val secondStart = (mid - 2_000L).coerceAtLeast(winStart)
                    processWindow(winStart, firstEnd, "${label}a", allowSubdivide = false)
                    processWindow(secondStart, winEnd, "${label}b", allowSubdivide = false)
                    return
                }
                throw chunkErr
            }

            extraDiagnostics.addAll(parsed.diagnostics)
            val chunkCenterLocal = chunkDurationMs / 2L
            parsed.phrases.forEach { indexed ->
                val localPhrase = indexed.phrase
                val localMid = (localPhrase.startMs + localPhrase.endMs) / 2L
                val centerDist = abs(localMid - chunkCenterLocal)
                val shifted = shiftPhraseByOffset(localPhrase, relStart, totalSpanMs)

                val existingIdx = accepted.indexOfFirst { existing ->
                    val sameLineIdx = indexed.lineIdx != null && existing.lineIdx == indexed.lineIdx &&
                        abs(existing.phrase.startMs - shifted.startMs) < 12_000L
                    val sameTextNear = existing.phrase.text.equals(shifted.text, ignoreCase = true) &&
                        abs(existing.phrase.startMs - shifted.startMs) < 5_500L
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

        windows.forEachIndexed { chunkIdx, (winStart, winEnd) ->
            processWindow(
                winStart = winStart,
                winEnd = winEnd,
                label = "${chunkIdx + 1}/${windows.size}",
                allowSubdivide = true
            )
        }

        if (accepted.isEmpty()) {
            throw IllegalStateException("El motor de IA no detectó líneas cantadas claras en el audio. Prueba recorte o VAD Offline.")
        }

        extraDiagnostics.add(
            0,
            SyncDiagnostic(
                severity = DiagnosticSeverity.INFO,
                title = "Sincronización por bloques completada (${windows.size} segmentos)",
                detail = "Audio procesado en ${windows.size} tramos de alta claridad (16 kHz) con validación automática."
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
            if (remaining <= CHUNK_STEP_MS + 12_000L) {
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
        appendLine("3. Conserva el texto exacto de cada frase y palabra (sin números de línea) e incluye 'idx' con su número 1..${primaryLinesList.size}.")
        if (granularity == SyncGranularity.WORD_BY_WORD) {
            appendLine("4. Incluye el arreglo 'w' con inicio 's' y fin 'e' en ms para cada palabra.")
        } else {
            appendLine("4. Prioriza máxima precisión en 's' y 'e' de cada frase; si puedes, incluye 'w' para sus palabras.")
        }
        if (isBilingual) {
            appendLine("5. BILINGÜE: Completa 'es' con su línea exacta correspondiente de SUBTÍTULOS EN ESPAÑOL.")
            appendLine("6. Si hay baja claridad vocal o diferente número de líneas, reduce 'c' (<0.65) e indícalo en 'issues'.")
        } else {
            appendLine("5. Si hay baja claridad vocal o versos ausentes, reduce 'c' (<0.65) e indícalo en 'issues'.")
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
        label: String,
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
        appendLine("Audio bloque $label (total $totalChunks bloques, tramo ${SyncValidator.formatMs(chunkGlobalStartMs)}–${SyncValidator.formatMs(chunkGlobalEndMs)}, duración local: $chunkDurationMs ms).")
        appendLine("Reglas ESTRICTAS:")
        appendLine("1. Devuelve ÚNICAMENTE las líneas que suenan dentro de este fragmento de audio.")
        appendLine("2. Si este fragmento es puramente instrumental, devuelve phrases=[].")
        appendLine("3. Todos los milisegundos ('s' y 'e') deben estar dentro de [0, $chunkDurationMs] desde el inicio (0 ms) de ESTE audio.")
        appendLine("4. Para cada frase devuelta, incluye 'idx' (1..${primaryLinesList.size}) y el texto exacto 't' sin número.")
        if (alreadyAlignedUpTo > 0) {
            appendLine("5. Bloques anteriores llegaron hasta la línea #$alreadyAlignedUpTo; continúa con las líneas cantadas aquí (o repeticiones de coro que suenen aquí).")
        } else {
            appendLine("5. Respeta intros instrumentales y silencios; no fuerces líneas si no suenan en este bloque.")
        }
        if (granularity == SyncGranularity.WORD_BY_WORD) {
            appendLine("6. Incluye 'w' con inicio 's' y fin 'e' en ms para cada palabra.")
        } else {
            appendLine("6. Prioriza máxima precisión en 's' y 'e' de cada frase.")
        }
        if (isBilingual) {
            appendLine("7. BILINGÜE: Completa 'es' con la línea de SUBTÍTULOS EN ESPAÑOL correspondiente.")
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

    private fun parseStructuredPayload(
        jsonString: String,
        primaryLinesList: List<String>,
        spanishLinesList: List<String>
    ): ParsedPayload {
        val root = SyncJsonRepair.parseOrSalvageSyncJson(jsonString)
        val phrasesArray = root.optJSONArray("phrases")
        val phrases = mutableListOf<IndexedParsedPhrase>()

        if (phrasesArray != null) {
            for (i in 0 until phrasesArray.length()) {
                val pObj = phrasesArray.optJSONObject(i) ?: continue
                val lineIdx = if (pObj.has("idx")) pObj.optInt("idx", -1).takeIf { it > 0 } else null
                val rawText = pObj.optString("t").ifBlank { pObj.optString("text") }.trim()
                val canonicalPrimary = if (lineIdx != null && lineIdx in 1..primaryLinesList.size) {
                    primaryLinesList[lineIdx - 1]
                } else {
                    rawText
                }
                val text = if (rawText.isBlank()) canonicalPrimary else rawText
                if (text.isBlank()) continue

                val startMs = if (pObj.has("s")) pObj.optLong("s", 0L) else pObj.optLong("startMs", 0L)
                val endMs = if (pObj.has("e")) pObj.optLong("e", startMs + 500L) else pObj.optLong("endMs", startMs + 500L)
                val confidence = (if (pObj.has("c")) pObj.optDouble("c", 0.85) else pObj.optDouble("confidence", 0.85))
                    .toFloat().coerceIn(0f, 1f)

                val wordsArray = pObj.optJSONArray("w") ?: pObj.optJSONArray("words")
                val words = mutableListOf<WordTiming>()
                if (wordsArray != null) {
                    for (j in 0 until wordsArray.length()) {
                        val wObj = wordsArray.optJSONObject(j) ?: continue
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

                val finalWords = if (words.isNotEmpty()) {
                    words
                } else {
                    buildWeightedFallbackWords(text, startMs, endMs, confidence)
                }

                val esRaw = pObj.optString("es").trim().ifBlank { null }
                val esFallback = if (esRaw == null && spanishLinesList.size == primaryLinesList.size &&
                    lineIdx != null && lineIdx in 1..spanishLinesList.size
                ) {
                    spanishLinesList[lineIdx - 1]
                } else {
                    esRaw
                }

                val finalEsWords = if (!esFallback.isNullOrBlank()) {
                    SyncValidator.alignTranslationWordsToPrimary(
                        translationText = esFallback,
                        primaryWords = finalWords,
                        phraseStartMs = startMs,
                        phraseEndMs = endMs,
                        confidence = confidence
                    )
                } else {
                    emptyList()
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
                            translationText = esFallback,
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
                val issueObj = issuesArray.optJSONObject(i) ?: continue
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
