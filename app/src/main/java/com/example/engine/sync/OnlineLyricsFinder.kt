package com.example.engine.sync

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.util.concurrent.TimeUnit
import kotlin.math.abs

data class OnlineLyricCandidate(
    val id: Long,
    val trackName: String,
    val artistName: String,
    val albumName: String,
    val durationSeconds: Int,
    val plainLyrics: String,
    val syncedLyrics: String?
) {
    val hasSyncedLrc: Boolean get() = !syncedLyrics.isNullOrBlank()
    val displayLyricsForPreview: String
        get() = plainLyrics.ifBlank {
            syncedLyrics.orEmpty()
                .replace(Regex("""\[\d{1,2}:\d{2}(?:[.:]\d{1,3})?]"""), "")
                .lines()
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .joinToString("\n")
        }
}

/**
 * Zero-key public online lyrics & synced .LRC finder powered by LRCLIB REST API,
 * with automatic filename/tag cleanup and multi-query relaxation so searches match on the first attempt.
 */
object OnlineLyricsFinder {

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val FILE_EXT_REGEX = Regex("\\.(mp3|mp4|m4a|wav|aac|flac|ogg|mkv|mov|webm)$", RegexOption.IGNORE_CASE)
    private val BRACKETS_REGEX = Regex("\\s*[\\(\\[\\{][^\\)\\]\\}]*(?:official|video|audio|lyric|letra|hd|4k|hq|live|vivo|remaster|explicit|clean|version|feat|ft\\.)[^\\)\\]\\}]*[\\)\\]\\}]", RegexOption.IGNORE_CASE)
    private val ANY_BRACKETS_REGEX = Regex("\\s*[\\(\\[\\{][^\\)\\]\\}]*[\\)\\]\\}]")
    private val FEAT_SUFFIX_REGEX = Regex("\\s+(?:feat\\.?|ft\\.?)\\s+.*$", RegexOption.IGNORE_CASE)
    private val MULTI_SPACE_REGEX = Regex("\\s+")

    fun suggestCleanSearchQuery(rawTitleOrFilename: String): String {
        val noExt = rawTitleOrFilename.trim()
            .replace(FILE_EXT_REGEX, "")
            .replace('_', ' ')
        val noPromo = noExt.replace(BRACKETS_REGEX, " ")
            .replace(MULTI_SPACE_REGEX, " ")
            .trim()
            .trim('-', '|', ' ')
        return if (noPromo.equals("Sin título", ignoreCase = true) ||
            noPromo.equals("Nuevo proyecto", ignoreCase = true) ||
            noPromo.startsWith("audio_", ignoreCase = true) ||
            noPromo.startsWith("video_", ignoreCase = true)
        ) {
            ""
        } else {
            noPromo
        }
    }

    internal fun buildFallbackQueries(rawQuery: String): List<String> {
        val cleaned = suggestCleanSearchQuery(rawQuery)
        if (cleaned.isBlank()) return emptyList()

        val candidates = linkedSetOf(cleaned)
        val noBrackets = cleaned.replace(ANY_BRACKETS_REGEX, " ")
            .replace(MULTI_SPACE_REGEX, " ")
            .trim()
        if (noBrackets.isNotBlank()) candidates.add(noBrackets)

        val noFeat = noBrackets.replace(FEAT_SUFFIX_REGEX, "").trim()
        if (noFeat.isNotBlank()) candidates.add(noFeat)

        if (noFeat.contains(" - ")) {
            val parts = noFeat.split(" - ", limit = 2).map { it.trim() }.filter { it.isNotBlank() }
            if (parts.size == 2) {
                candidates.add("${parts[0]} ${parts[1]}")
                candidates.add(parts[1])
            }
        }
        return candidates.toList()
    }

    suspend fun searchLyrics(
        rawQuery: String,
        preferredDurationMs: Long = 0L
    ): Result<List<OnlineLyricCandidate>> = withContext(Dispatchers.IO) {
        val queries = buildFallbackQueries(rawQuery)
        if (queries.isEmpty()) {
            return@withContext Result.failure(
                IllegalArgumentException("Escribe el nombre de la canción o del artista para buscar.")
            )
        }

        val preferredSec = if (preferredDurationMs > 0L) (preferredDurationMs / 1000L).toInt() else 0
        var lastError: Throwable? = null

        // 1. Try Artist + Track dedicated endpoint if formatted as "Artist - Title"
        val primary = queries.first()
        if (primary.contains(" - ")) {
            val parts = primary.split(" - ", limit = 2).map { it.trim() }
            if (parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
                val url = "https://lrclib.net/api/search".toHttpUrl().newBuilder()
                    .addQueryParameter("artist_name", parts[0])
                    .addQueryParameter("track_name", parts[1])
                    .build()
                    .toString()
                runCatching { executeSearchRequest(url, preferredSec) }
                    .onSuccess { list -> if (list.isNotEmpty()) return@withContext Result.success(list) }
                    .onFailure { lastError = it }
            }
        }

        // 2. Try general search `q=` progressively relaxing noise/brackets/featuring tags
        for (q in queries) {
            val url = "https://lrclib.net/api/search".toHttpUrl().newBuilder()
                .addQueryParameter("q", q)
                .build()
                .toString()
            val attempt = runCatching { executeSearchRequest(url, preferredSec) }
            attempt.onSuccess { list ->
                if (list.isNotEmpty()) {
                    return@withContext Result.success(list)
                }
            }.onFailure { err ->
                lastError = err
            }
        }

        if (lastError != null) {
            Result.failure(
                IllegalStateException(
                    "No se pudo conectar con el buscador de letras: ${lastError?.localizedMessage ?: "verifica tu Internet."}",
                    lastError
                )
            )
        } else {
            Result.success(emptyList())
        }
    }

    private fun executeSearchRequest(url: String, preferredDurationSec: Int): List<OnlineLyricCandidate> {
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .header("User-Agent", "NEXA17-LyricMaker/1.0 (Android)")
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("HTTP ${response.code}")
            }
            val body = response.body?.string().orEmpty()
            return parseLrclibJsonArray(body, preferredDurationSec)
        }
    }

    internal fun parseLrclibJsonArray(
        rawJson: String,
        preferredDurationSec: Int = 0
    ): List<OnlineLyricCandidate> {
        if (rawJson.isBlank()) return emptyList()
        val arr = JSONArray(rawJson)
        val results = mutableListOf<OnlineLyricCandidate>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val isInstrumental = obj.optBoolean("instrumental", false)
            val synced = obj.optString("syncedLyrics").trim().takeIf { it.isNotBlank() && it != "null" }
            val plain = obj.optString("plainLyrics").trim().takeIf { it.isNotBlank() && it != "null" }.orEmpty()
            if (isInstrumental && synced == null && plain.isBlank()) continue
            if (synced == null && plain.isBlank()) continue

            results.add(
                OnlineLyricCandidate(
                    id = obj.optLong("id", i.toLong()),
                    trackName = obj.optString("trackName").trim().ifBlank { "Sin título" },
                    artistName = obj.optString("artistName").trim().ifBlank { "Artista desconocido" },
                    albumName = obj.optString("albumName").trim(),
                    durationSeconds = obj.optDouble("duration", 0.0).toInt(),
                    plainLyrics = plain,
                    syncedLyrics = synced
                )
            )
        }

        return results.sortedWith(
            compareByDescending<OnlineLyricCandidate> { it.hasSyncedLrc }
                .thenBy { candidate ->
                    if (preferredDurationSec > 0 && candidate.durationSeconds > 0) {
                        abs(candidate.durationSeconds - preferredDurationSec)
                    } else {
                        0
                    }
                }
        )
    }
}
