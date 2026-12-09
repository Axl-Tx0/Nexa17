package com.example.core

import android.content.Context
import com.example.R
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

sealed interface AppUpdateState {
    data object Idle : AppUpdateState
    data object Checking : AppUpdateState
    data class UpToDate(
        val currentVersion: String,
        val latestVersion: String,
        val currentVersionCode: Int = 1,
        val checkedAtMillis: Long = System.currentTimeMillis()
    ) : AppUpdateState

    data class UpdateAvailable(
        val currentVersion: String,
        val latestVersion: String,
        val latestVersionCode: Int,
        val releaseNotes: String,
        val releaseUrl: String,
        val isMandatory: Boolean = true
    ) : AppUpdateState

    data class Error(val message: String) : AppUpdateState
}

/**
 * Automatic & mandatory update detector for NEXA17.
 * Queries Firestore `app_config/updates` (zero configuration required from end users) and
 * optionally cross-checks GitHub Releases if configured by the admin. Strictly Play-Policy
 * compliant: zero dynamic code loading or APK sideloading.
 */
object AppUpdateChecker {

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    /**
     * Normalizes either "owner/repo" or "https://github.com/owner/repo(.git)" into "owner/repo".
     * Returns null if the input does not match a valid GitHub repository slug.
     */
    fun normalizeRepoSlug(raw: String): String? {
        val trimmed = raw.trim()
            .removePrefix("https://")
            .removePrefix("http://")
            .removePrefix("www.")
            .removePrefix("github.com/")
            .removeSuffix(".git")
            .trim('/')
        val parts = trimmed.split('/').filter { it.isNotBlank() }
        if (parts.size < 2) return null
        val owner = parts[0]
        val repo = parts[1]
        val validToken = Regex("^[A-Za-z0-9._-]+$")
        if (!validToken.matches(owner) || !validToken.matches(repo)) return null
        return "$owner/$repo"
    }

    /**
     * Semantic version comparator that strips leading 'v'/'V' and compares numeric segments.
     */
    fun isRemoteVersionNewer(currentVersion: String, remoteTag: String): Boolean {
        val currentParts = parseVersionNumbers(currentVersion)
        val remoteParts = parseVersionNumbers(remoteTag)
        if (remoteParts.isEmpty()) return false
        val maxLen = maxOf(currentParts.size, remoteParts.size)
        for (i in 0 until maxLen) {
            val cur = currentParts.getOrElse(i) { 0 }
            val rem = remoteParts.getOrElse(i) { 0 }
            if (rem != cur) return rem > cur
        }
        return false
    }

    private fun parseVersionNumbers(raw: String): List<Int> {
        val cleaned = raw.trim().removePrefix("v").removePrefix("V")
            .substringBefore('-')
            .substringBefore('+')
        return cleaned.split('.')
            .mapNotNull { segment -> segment.filter { it.isDigit() }.toIntOrNull() }
    }

    fun sanitizeHttpsUrl(raw: String): String {
        val trimmed = raw.trim()
        return if (trimmed.startsWith("https://", ignoreCase = true)) trimmed else ""
    }

    /**
     * Real-time observer on `app_config/updates` so newly published mandatory updates immediately
     * lock active clients without requiring an app restart.
     */
    fun observeRemoteUpdateConfig(
        appContext: Context,
        currentVersionName: String,
        currentVersionCode: Int
    ): Flow<AppUpdateState?> = callbackFlow {
        val dbId = appContext.getString(R.string.firestore_database_id)
        val db = FirebaseFirestore.getInstance(dbId)
        val registration = db.collection("app_config").document("updates")
            .addSnapshotListener(MetadataChanges.EXCLUDE) { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                if (snapshot == null || !snapshot.exists()) {
                    trySend(null)
                    return@addSnapshotListener
                }
                val docCode = snapshot.getLong("latestVersionCode")?.toInt() ?: currentVersionCode
                val docName = snapshot.getString("latestVersionName")?.trim().orEmpty().ifBlank { currentVersionName }
                val docNotes = snapshot.getString("releaseNotes")?.trim().orEmpty()
                val docUrl = sanitizeHttpsUrl(snapshot.getString("releaseUrl").orEmpty())
                val docSlug = normalizeRepoSlug(snapshot.getString("githubRepoSlug").orEmpty()).orEmpty()
                val docMandatory = snapshot.getBoolean("mandatory") ?: true
                val resolvedUrl = docUrl.ifBlank {
                    if (docSlug.isNotBlank()) "https://github.com/$docSlug/releases/latest" else ""
                }
                val isNewer = docCode > currentVersionCode || isRemoteVersionNewer(currentVersionName, docName)
                if (isNewer) {
                    trySend(
                        AppUpdateState.UpdateAvailable(
                            currentVersion = currentVersionName,
                            latestVersion = docName,
                            latestVersionCode = maxOf(docCode, currentVersionCode + 1),
                            releaseNotes = docNotes.ifBlank { "Nueva actualización obligatoria disponible para NEXA17." },
                            releaseUrl = resolvedUrl,
                            isMandatory = docMandatory
                        )
                    )
                } else {
                    trySend(
                        AppUpdateState.UpToDate(
                            currentVersion = currentVersionName,
                            latestVersion = docName,
                            currentVersionCode = currentVersionCode
                        )
                    )
                }
            }
        awaitClose { registration.remove() }
    }

    suspend fun checkForUpdatesAutomatic(
        appContext: Context,
        currentVersionName: String,
        currentVersionCode: Int,
        fallbackRepoInput: String = ""
    ): AppUpdateState = withContext(Dispatchers.IO) {
        var remoteVersionCode = currentVersionCode
        var remoteVersionName = currentVersionName
        var remoteNotes = ""
        var remoteUrl = ""
        var remoteMandatory = true
        var resolvedGithubSlug = normalizeRepoSlug(fallbackRepoInput).orEmpty()
        var firestoreSucceeded = false
        var firestoreError: Throwable? = null

        // 1. Primary source: Firestore app_config/updates (works with 1 tap for every signed-in user)
        runCatching {
            val dbId = appContext.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(dbId)
            val snap = db.collection("app_config").document("updates").get().await()
            firestoreSucceeded = true
            if (snap.exists()) {
                val docCode = snap.getLong("latestVersionCode")?.toInt()
                val docName = snap.getString("latestVersionName")?.trim().orEmpty()
                val docNotes = snap.getString("releaseNotes")?.trim().orEmpty()
                val docUrl = snap.getString("releaseUrl")?.trim().orEmpty()
                val docSlug = snap.getString("githubRepoSlug")?.trim().orEmpty()
                val docMandatory = snap.getBoolean("mandatory")

                if (docCode != null && docCode > remoteVersionCode) {
                    remoteVersionCode = docCode
                }
                if (docName.isNotBlank()) {
                    remoteVersionName = docName
                }
                if (docNotes.isNotBlank()) {
                    remoteNotes = docNotes
                }
                val safeDocUrl = sanitizeHttpsUrl(docUrl)
                if (safeDocUrl.isNotBlank()) {
                    remoteUrl = safeDocUrl
                }
                if (docMandatory != null) {
                    remoteMandatory = docMandatory
                }
                normalizeRepoSlug(docSlug)?.let { resolvedGithubSlug = it }
            }
        }.onFailure { err ->
            firestoreError = err
        }

        // 2. Optional secondary check: GitHub Releases if admin configured a repository slug
        if (resolvedGithubSlug.isNotBlank()) {
            val ghState = checkGitHubReleaseInternal(
                slug = resolvedGithubSlug,
                currentVersionName = currentVersionName,
                currentVersionCode = currentVersionCode,
                defaultMandatory = remoteMandatory
            )
            if (ghState is AppUpdateState.UpdateAvailable) {
                val firestoreNewerThanCurrent =
                    remoteVersionCode > currentVersionCode || isRemoteVersionNewer(currentVersionName, remoteVersionName)
                if (!firestoreNewerThanCurrent || isRemoteVersionNewer(remoteVersionName, ghState.latestVersion)) {
                    return@withContext ghState.copy(
                        releaseUrl = ghState.releaseUrl.ifBlank { remoteUrl },
                        isMandatory = remoteMandatory
                    )
                }
            }
        }

        val isNewer = remoteVersionCode > currentVersionCode ||
            isRemoteVersionNewer(currentVersionName, remoteVersionName)

        if (isNewer) {
            val resolvedUrl = remoteUrl.ifBlank {
                if (resolvedGithubSlug.isNotBlank()) "https://github.com/$resolvedGithubSlug/releases/latest" else ""
            }
            return@withContext AppUpdateState.UpdateAvailable(
                currentVersion = currentVersionName,
                latestVersion = remoteVersionName,
                latestVersionCode = remoteVersionCode,
                releaseNotes = remoteNotes.ifBlank {
                    if (remoteMandatory) {
                        "Nueva actualización obligatoria disponible para NEXA17."
                    } else {
                        "Nueva actualización disponible para NEXA17."
                    }
                },
                releaseUrl = resolvedUrl,
                isMandatory = remoteMandatory
            )
        }

        if (!firestoreSucceeded && resolvedGithubSlug.isBlank()) {
            return@withContext AppUpdateState.Error(
                "No se pudo comprobar actualizaciones: ${firestoreError?.localizedMessage ?: "verifica tu conexión o inicia sesión."}"
            )
        }

        AppUpdateState.UpToDate(
            currentVersion = currentVersionName,
            latestVersion = remoteVersionName.ifBlank { currentVersionName },
            currentVersionCode = currentVersionCode
        )
    }

    suspend fun publishAppUpdateConfig(
        appContext: Context,
        latestVersionName: String,
        latestVersionCode: Int,
        releaseNotes: String,
        releaseUrl: String,
        githubRepoSlug: String,
        isMandatory: Boolean = true
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val cleanName = latestVersionName.trim().take(40)
        if (cleanName.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Ingresa un número de versión válido (ej. 1.1)."))
        }
        val safeCode = latestVersionCode.coerceIn(1, 1_000_000)
        val cleanNotes = releaseNotes.trim().take(1_000).ifBlank { "Mejoras generales y correcciones en NEXA17." }
        val safeUrl = sanitizeHttpsUrl(releaseUrl).take(512)
        val cleanSlug = normalizeRepoSlug(githubRepoSlug).orEmpty().take(120)

        runCatching {
            val dbId = appContext.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(dbId)
            val payload = hashMapOf<String, Any>(
                "latestVersionCode" to safeCode,
                "latestVersionName" to cleanName,
                "releaseNotes" to cleanNotes,
                "releaseUrl" to safeUrl,
                "githubRepoSlug" to cleanSlug,
                "mandatory" to isMandatory,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("app_config").document("updates").set(payload).await()
            Unit
        }
    }

    private fun checkGitHubReleaseInternal(
        slug: String,
        currentVersionName: String,
        currentVersionCode: Int,
        defaultMandatory: Boolean
    ): AppUpdateState {
        val apiUrl = "https://api.github.com/repos/$slug/releases/latest"
        val request = Request.Builder()
            .url(apiUrl)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "NEXA17-Android/$currentVersionName")
            .build()

        return runCatching {
            httpClient.newCall(request).execute().use { response ->
                if (response.code !in 200..299) {
                    return@runCatching AppUpdateState.Error("GitHub HTTP ${response.code}")
                }
                val bodyStr = response.body?.string().orEmpty()
                val json = JSONObject(bodyStr)
                val tagName = json.optString("tag_name").ifBlank { json.optString("name") }.trim()
                val htmlUrl = sanitizeHttpsUrl(json.optString("html_url"))
                    .ifBlank { "https://github.com/$slug/releases" }
                val notes = json.optString("body").trim()
                    .take(400)
                    .ifBlank { "Nueva versión disponible en GitHub." }

                if (tagName.isNotBlank() && isRemoteVersionNewer(currentVersionName, tagName)) {
                    AppUpdateState.UpdateAvailable(
                        currentVersion = currentVersionName,
                        latestVersion = tagName,
                        latestVersionCode = currentVersionCode + 1,
                        releaseNotes = notes,
                        releaseUrl = htmlUrl,
                        isMandatory = defaultMandatory
                    )
                } else {
                    AppUpdateState.UpToDate(
                        currentVersion = currentVersionName,
                        latestVersion = tagName.ifBlank { currentVersionName },
                        currentVersionCode = currentVersionCode
                    )
                }
            }
        }.getOrElse { err ->
            AppUpdateState.Error(err.localizedMessage ?: "Error al consultar GitHub.")
        }
    }
}
