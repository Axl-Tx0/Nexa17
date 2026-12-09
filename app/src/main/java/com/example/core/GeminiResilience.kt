package com.example.core

import android.util.Log
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONException
import java.io.IOException

private const val TAG = "GeminiResilience"

class RecoverableAiPayloadException(
    message: String,
    cause: Throwable? = null
) : IllegalStateException(message, cause)

object GeminiResilience {

    private val TRANSIENT_STATUS_REGEX = Regex("\\b(?:429|500|502|503|504)\\b")
    private val PERMANENT_AUTH_OR_BAD_REQUEST_REGEX = Regex("\\b(?:400|401|403|404)\\b")
    private val TRANSIENT_KEYWORDS = listOf(
        "high demand",
        "resource exhausted",
        "resource_exhausted",
        "exhausted",
        "overloaded",
        "unavailable",
        "rate limit",
        "too many requests",
        "deadline exceeded",
        "deadline_exceeded",
        "temporarily",
        "try again",
        "timed out",
        "timeout",
        "connection reset",
        "broken pipe",
        "eof",
        "stream was reset",
        "response stopped",
        "max_tokens"
    )

    fun isTransientAiFailure(throwable: Throwable): Boolean {
        var cur: Throwable? = throwable
        var depth = 0
        while (cur != null && depth < 6) {
            if (cur is CancellationException && cur !is TimeoutCancellationException) {
                return false
            }
            when {
                cur is TimeoutCancellationException ||
                    cur is RequestTimeoutException ||
                    cur is QuotaExceededException ||
                    cur is RecoverableAiPayloadException ||
                    cur is JSONException ||
                    cur is IOException -> return true
                cur.javaClass.simpleName.contains("ResponseStopped", ignoreCase = true) -> return true
                cur is ServerException -> {
                    val msg = cur.message.orEmpty()
                    if (PERMANENT_AUTH_OR_BAD_REQUEST_REGEX.containsMatchIn(msg) &&
                        !TRANSIENT_KEYWORDS.any { msg.contains(it, ignoreCase = true) }
                    ) {
                        return false
                    }
                    if (msg.isBlank() ||
                        TRANSIENT_STATUS_REGEX.containsMatchIn(msg) ||
                        TRANSIENT_KEYWORDS.any { msg.contains(it, ignoreCase = true) }
                    ) {
                        return true
                    }
                }
                else -> {
                    val msg = cur.message.orEmpty()
                    if (!PERMANENT_AUTH_OR_BAD_REQUEST_REGEX.containsMatchIn(msg) &&
                        (TRANSIENT_STATUS_REGEX.containsMatchIn(msg) ||
                            TRANSIENT_KEYWORDS.any { msg.contains(it, ignoreCase = true) })
                    ) {
                        return true
                    }
                }
            }
            cur = cur.cause
            depth++
        }
        return false
    }

    suspend fun collectStream(model: GenerativeModel, requestContent: Content): String {
        val sb = StringBuilder()
        model.generateContentStream(requestContent).collect { chunk ->
            chunk.text?.let { sb.append(it) }
        }
        return sb.toString()
    }

    suspend fun collectStreamPrompt(model: GenerativeModel, prompt: String): String {
        val sb = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
            chunk.text?.let { sb.append(it) }
        }
        return sb.toString()
    }

    /**
     * Executes streaming Gemini generation with automatic failover:
     * 1) Primary model (`gemini-4-hydrogen`) within [primaryTimeoutMs]
     * 2) On transient/timeout/empty/malformed payload -> fast secondary model (`gemini-3.5-flash-lite`)
     * 3) One extra quick retry on secondary model if a momentary network/rate-limit spike occurs
     */
    suspend fun <T> executeWithFailover(
        primaryModel: GenerativeModel,
        secondaryModel: GenerativeModel,
        primaryTimeoutMs: Long,
        fallbackTimeoutMs: Long,
        streamCall: suspend (GenerativeModel) -> String,
        parseAndValidate: (String) -> T,
        onFailoverNotice: (String) -> Unit = {}
    ): T {
        suspend fun runAttempt(model: GenerativeModel, timeoutMs: Long): T {
            val raw = withTimeout(timeoutMs) {
                streamCall(model)
            }
            if (raw.isBlank()) {
                throw RecoverableAiPayloadException("El servicio devolvió una respuesta vacía.")
            }
            return try {
                parseAndValidate(raw)
            } catch (e: RecoverableAiPayloadException) {
                throw e
            } catch (e: JSONException) {
                throw RecoverableAiPayloadException("Respuesta JSON incompleta del modelo.", e)
            }
        }

        val firstError: Throwable = try {
            return runAttempt(primaryModel, primaryTimeoutMs)
        } catch (e: Exception) {
            if (e is CancellationException && e !is TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                throw e
            }
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model transient/payload failure; switching to fallback model", e)
            e
        }

        currentCoroutineContext().ensureActive()
        onFailoverNotice("Motor principal ocupado o lento; cambiando a motor IA rápido...")
        delay(300L)

        return try {
            runAttempt(secondaryModel, fallbackTimeoutMs)
        } catch (secondErr: Exception) {
            if (secondErr is CancellationException && secondErr !is TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                throw secondErr
            }
            if (!isTransientAiFailure(secondErr)) {
                throw secondErr
            }
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Fallback attempt 1 hit transient error; retrying once after brief backoff", secondErr)
            delay(750L)
            try {
                runAttempt(secondaryModel, fallbackTimeoutMs)
            } catch (thirdErr: Exception) {
                if (thirdErr is CancellationException && thirdErr !is TimeoutCancellationException) {
                    currentCoroutineContext().ensureActive()
                    throw thirdErr
                }
                throw IllegalStateException(
                    buildFriendlyErrorMessage(thirdErr, firstError),
                    thirdErr
                )
            }
        }
    }

    private fun buildFriendlyErrorMessage(lastError: Throwable, firstError: Throwable): String {
        val msg = lastError.message.orEmpty().ifBlank { firstError.message.orEmpty() }
        return when {
            lastError is TimeoutCancellationException || msg.contains("timeout", ignoreCase = true) ->
                "El servidor tardó demasiado en responder. Verifica tu conexión e inténtalo de nuevo."
            msg.contains("403") || msg.contains("AppCheck", ignoreCase = true) ->
                "No se pudo validar la sesión segura con Firebase. Reinicia la app e inténtalo de nuevo."
            else ->
                "Error temporal de conexión con IA: ${lastError.localizedMessage ?: "reintenta en unos segundos."}"
        }
    }
}
