package com.example.engine.sync

import android.content.Context
import android.net.Uri
import com.example.domain.model.DiagnosticSeverity
import com.example.domain.model.LyricPhrase
import com.example.domain.model.SyncDiagnostic
import com.example.domain.model.SyncGranularity
import com.example.domain.model.WordTiming
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Optional client for a user-hosted forced alignment REST API (e.g. WhisperX / MFA backend).
 * No private API keys are embedded in the APK; the endpoint URL is configured by the user in Settings.
 */
class CustomServerSyncEngine(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .build()

    suspend fun alignWithCustomServer(
        serverUrl: String,
        audioUri: Uri,
        rawLyrics: String,
        granularity: SyncGranularity,
        trimStartMs: Long = 0L,
        trimEndMs: Long = 0L,
        onStatus: (String) -> Unit
    ): ValidatedSyncOutput = withContext(Dispatchers.IO) {
        val cleanUrl = serverUrl.trim()
        if (!cleanUrl.startsWith("https://") && !cleanUrl.startsWith("http://")) {
            throw IllegalArgumentException("La URL del servidor personalizado debe comenzar con https:// o http://")
        }

        onStatus("Preparando pista de audio para servidor externo...")
        val payload = AudioTrackExtractor.extractAudioForCloud(
            context = context,
            sourceUri = audioUri,
            trimStartMs = trimStartMs,
            trimEndMs = trimEndMs
        )

        onStatus("Enviando audio al servidor de alineación vocal...")
        val multipart = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart(
                "audio",
                "audio_track.m4a",
                payload.bytes.toRequestBody(payload.mimeType.toMediaType())
            )
            .addFormDataPart("lyrics", rawLyrics)
            .addFormDataPart("granularity", granularity.name)
            .addFormDataPart("durationMs", payload.durationMs.toString())
            .build()

        val request = Request.Builder()
            .url(cleanUrl)
            .post(multipart)
            .build()

        val responseJson = client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("El servidor externo respondió HTTP ${response.code}.")
            }
            response.body?.string()
                ?: throw IllegalStateException("Respuesta vacía del servidor externo.")
        }

        onStatus("Procesando alineación recibida...")
        val root = JSONObject(responseJson)
        val phrasesArray = root.optJSONArray("phrases")
        val phrases = mutableListOf<LyricPhrase>()
        if (phrasesArray != null) {
            for (i in 0 until phrasesArray.length()) {
                val obj = phrasesArray.getJSONObject(i)
                val text = obj.optString("text").trim()
                if (text.isBlank()) continue
                val startMs = obj.optLong("startMs", 0L)
                val endMs = obj.optLong("endMs", startMs + 500L)
                val confidence = obj.optDouble("confidence", 0.9).toFloat()
                val wordsArray = obj.optJSONArray("words")
                val words = mutableListOf<WordTiming>()
                if (wordsArray != null) {
                    for (j in 0 until wordsArray.length()) {
                        val wObj = wordsArray.getJSONObject(j)
                        val wText = wObj.optString("text").trim()
                        if (wText.isBlank()) continue
                        words.add(
                            WordTiming(
                                text = wText,
                                startMs = wObj.optLong("startMs", startMs),
                                endMs = wObj.optLong("endMs", endMs),
                                confidence = wObj.optDouble("confidence", confidence.toDouble()).toFloat()
                            )
                        )
                    }
                }
                phrases.add(LyricPhrase(text = text, startMs = startMs, endMs = endMs, words = words, confidence = confidence))
            }
        }

        SyncValidator.validateAndClean(
            rawPhrases = phrases,
            rawLyrics = rawLyrics,
            audioDurationMs = payload.durationMs,
            extraDiagnostics = listOf(
                SyncDiagnostic(
                    severity = DiagnosticSeverity.INFO,
                    title = "Sincronizado con servidor personalizado",
                    detail = "Alineación recibida desde $cleanUrl"
                )
            )
        )
    }
}
