package com.example.engine.sync

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/**
 * Pure-Kotlin helpers to parse and recover structured JSON payloads returned by Gemini
 * for Spanish lyric translation and audio phrase synchronization, plus multi-chunk transcript stitching.
 */
object TranslationJsonCodec {

    private val NUMBER_PREFIX_REGEX = Regex("^\\d{1,3}[.)]\\s+")

    fun stripMarkdownFences(raw: String): String {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("```")) return trimmed
        val firstNewline = trimmed.indexOf('\n')
        val withoutOpen = if (firstNewline >= 0) trimmed.substring(firstNewline + 1) else trimmed.removePrefix("```")
        val lastFence = withoutOpen.lastIndexOf("```")
        return if (lastFence >= 0) withoutOpen.substring(0, lastFence).trim() else withoutOpen.trim()
    }

    /**
     * Parses structured `{"lines":[{"i":1,"es":"..."}]}` responses (with partial truncation salvage
     * or plain-line fallback) into an exact [sourceLines].size ordered list.
     */
    fun parseTranslatedLines(rawPayload: String, sourceLines: List<String>): List<String> {
        if (sourceLines.isEmpty()) return emptyList()
        val cleaned = stripMarkdownFences(rawPayload)
        if (cleaned.isBlank()) return emptyList()

        val indexedMap = linkedMapOf<Int, String>()
        val sequential = mutableListOf<String>()

        fun cleanTranslatedLine(rawLine: String, sourceLine: String): String {
            var out = rawLine.trim()
            if (!NUMBER_PREFIX_REGEX.containsMatchIn(sourceLine)) {
                out = out.replaceFirst(NUMBER_PREFIX_REGEX, "")
            }
            if (out.length >= 2 && out.startsWith("\"") && out.endsWith("\"") &&
                !(sourceLine.startsWith("\"") && sourceLine.endsWith("\""))
            ) {
                out = out.substring(1, out.length - 1).trim()
            }
            return out
        }

        val parsedObject = runCatching { JSONObject(cleaned) }.getOrNull()
        val linesArray = parsedObject?.optJSONArray("lines")
        if (linesArray != null) {
            for (k in 0 until linesArray.length()) {
                val item = linesArray.opt(k)
                when (item) {
                    is JSONObject -> {
                        val idx = item.optInt("i", -1)
                        val text = item.optString("es").ifBlank { item.optString("t") }.trim()
                        if (idx in 1..sourceLines.size && text.isNotBlank()) {
                            indexedMap[idx] = cleanTranslatedLine(text, sourceLines[idx - 1])
                        }
                        if (text.isNotBlank()) {
                            val srcRef = sourceLines.getOrNull(k) ?: ""
                            sequential.add(cleanTranslatedLine(text, srcRef))
                        }
                    }
                    is String -> {
                        if (item.isNotBlank()) {
                            val srcRef = sourceLines.getOrNull(k) ?: ""
                            sequential.add(cleanTranslatedLine(item, srcRef))
                        }
                    }
                }
            }
        } else if (cleaned.contains("\"lines\"")) {
            // Salvage complete {"i": ..., "es": "..."} objects from a partially truncated JSON response
            val extractedObjects = extractCompleteJsonObjectsAfterKey(cleaned, "\"lines\"")
            for ((k, obj) in extractedObjects.withIndex()) {
                val idx = obj.optInt("i", -1)
                val text = obj.optString("es").ifBlank { obj.optString("t") }.trim()
                if (idx in 1..sourceLines.size && text.isNotBlank()) {
                    indexedMap[idx] = cleanTranslatedLine(text, sourceLines[idx - 1])
                }
                if (text.isNotBlank()) {
                    val srcRef = sourceLines.getOrNull(k) ?: ""
                    sequential.add(cleanTranslatedLine(text, srcRef))
                }
            }
        }

        if (indexedMap.isNotEmpty()) {
            // Require at least 60% coverage or fall back to another attempt
            if (indexedMap.size * 10 < sourceLines.size * 6 && sequential.size < sourceLines.size) {
                return emptyList()
            }
            return List(sourceLines.size) { zeroIdx ->
                val oneBased = zeroIdx + 1
                indexedMap[oneBased]
                    ?: sequential.getOrNull(zeroIdx)
                    ?: ""
            }.let { list ->
                if (list.all { it.isBlank() }) emptyList() else list
            }
        }

        if (sequential.isNotEmpty()) {
            return List(sourceLines.size) { zeroIdx ->
                sequential.getOrNull(zeroIdx) ?: ""
            }
        }

        // Plain-text fallback only when raw response didn't look like broken JSON
        if (!cleaned.trimStart().startsWith("{") && !cleaned.trimStart().startsWith("[")) {
            val plainLines = cleaned.lines()
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .filterNot {
                    it.startsWith("Aquí tienes", ignoreCase = true) ||
                        it.startsWith("Traducción", ignoreCase = true)
                }
            if (plainLines.size >= sourceLines.size) {
                return List(sourceLines.size) { idx ->
                    cleanTranslatedLine(plainLines[idx], sourceLines[idx])
                }
            }
        }

        return emptyList()
    }
}

object SyncJsonRepair {

    /**
     * Parses Gemini's alignment JSON, stripping any markdown fences and salvaging all complete
     * phrase objects inside `"phrases":[...]` if the response truncated near max tokens.
     */
    fun parseOrSalvageSyncJson(raw: String): JSONObject {
        val cleaned = TranslationJsonCodec.stripMarkdownFences(raw)
        if (cleaned.isBlank()) {
            throw JSONException("Empty AI JSON response")
        }
        runCatching { return JSONObject(cleaned) }

        val extracted = extractCompleteJsonObjectsAfterKey(cleaned, "\"phrases\"")
        if (extracted.isNotEmpty()) {
            val arr = JSONArray()
            extracted.forEach { arr.put(it) }
            return JSONObject().apply {
                put("phrases", arr)
                put("issues", JSONArray())
            }
        }
        throw JSONException("Unable to parse or salvage phrases array from AI output")
    }
}

object TranscriptStitcher {

    private val NON_ALNUM = Regex("[^\\p{L}\\p{Nd}]+")

    fun normalizeLineKey(line: String): String =
        line.lowercase().replace(NON_ALNUM, " ").trim()

    /**
     * Merges sequential audio chunk transcripts into one clean lyric sheet without duplicating
     * lines that overlap across chunk boundaries.
     */
    fun stitchChunkTranscripts(chunks: List<String>): String {
        val merged = mutableListOf<String>()
        for (chunk in chunks) {
            val lines = chunk.lines().map { it.trim() }.filter { it.isNotBlank() }
            if (lines.isEmpty()) continue
            if (merged.isEmpty()) {
                merged.addAll(lines)
                continue
            }

            // Detect longest suffix/prefix overlap (1..5 lines) across boundary
            val maxOverlap = minOf(5, merged.size, lines.size)
            var overlapCount = 0
            for (k in maxOverlap downTo 1) {
                val tailKeys = merged.takeLast(k).map(::normalizeLineKey)
                val headKeys = lines.take(k).map(::normalizeLineKey)
                if (tailKeys == headKeys && tailKeys.all { it.isNotEmpty() }) {
                    overlapCount = k
                    break
                }
            }
            merged.addAll(lines.drop(overlapCount))
        }
        return merged.joinToString("\n")
    }
}

internal fun extractCompleteJsonObjectsAfterKey(jsonText: String, keyLiteral: String): List<JSONObject> {
    val keyPos = jsonText.indexOf(keyLiteral)
    val searchStart = if (keyPos >= 0) keyPos else 0
    val arrayStart = jsonText.indexOf('[', searchStart)
    if (arrayStart < 0) return emptyList()

    val results = mutableListOf<JSONObject>()
    var i = arrayStart + 1
    var depth = 0
    var inString = false
    var escaped = false
    var objStart = -1

    while (i < jsonText.length) {
        val ch = jsonText[i]
        if (inString) {
            if (escaped) {
                escaped = false
            } else if (ch == '\\') {
                escaped = true
            } else if (ch == '"') {
                inString = false
            }
        } else {
            when (ch) {
                '"' -> inString = true
                '{' -> {
                    if (depth == 0) objStart = i
                    depth++
                }
                '}' -> {
                    if (depth > 0) {
                        depth--
                        if (depth == 0 && objStart >= 0) {
                            val candidate = jsonText.substring(objStart, i + 1)
                            runCatching { JSONObject(candidate) }.getOrNull()?.let { results.add(it) }
                            objStart = -1
                        }
                    }
                }
                ']' -> if (depth == 0) break
            }
        }
        i++
    }
    return results
}
