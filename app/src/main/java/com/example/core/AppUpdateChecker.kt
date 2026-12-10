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
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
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
 * Queries Firestore `app_config/updates` and optionally cross-checks GitHub Releases, resolving
 * direct asset download links (e.g. GitHub `browser_download_url`, Drive direct download) so
 * tapping Download starts downloading immediately in the system browser. Strictly Play-Policy
 * compliant: no REQUEST_INSTALL_PACKAGES, dynamic code loading, or in-app APK execution.
 */
object AppUpdateChecker {

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val githubReleasePageRegex = Regex(
        """^https://(?:www\.)?github\.com/([A-Za-z0-9._-]+)/([A-Za-z0-9._-]+)/releases(?:/tag/([^/?#]+)|/latest)?/?.*$""",
        RegexOption.IGNORE_CASE
    )
    private val githubBlobRegex = Regex(
        """^https://(?:www\.)?github\.com/([A-Za-z0-9._-]+)/([A-Za-z0-9._-]+)/blob/([^?#]+)(?:\?.*)?$""",
        RegexOption.IGNORE_CASE
    )
    private val driveFileRegex = Regex(
        """^https://drive\.google\.com/file/d/([A-Za-z0-9_-]+).*$""",
        RegexOption.IGNORE_CASE
    )
    private val driveOpenIdRegex = Regex(
        """^https://drive\.google\.com/(?:open|uc)\?(?:.*&)?id=([A-Za-z0-9_-]+).*$""",
        RegexOption.IGNORE_CASE
    )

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

    /**
     * Canonical update-necessity rule:
     * - If remoteVersionName contains a valid semantic version (e.g. "1.2", "v1.3"), only prompt
     *   an update when remoteVersionName is strictly newer than currentVersionName. This prevents
     *   an infinite "v1.2 -> v1.2" loop if latestVersionCode in Firestore was published higher
     *   than the APK's BuildConfig.VERSION_CODE for the same release.
     * - Falls back to numeric versionCode comparison only when remoteVersionName is blank/unparseable.
     */
    fun isUpdateRequired(
        currentVersionName: String,
        currentVersionCode: Int,
        remoteVersionName: String,
        remoteVersionCode: Int
    ): Boolean {
        val cleanRemote = remoteVersionName.trim()
        if (parseVersionNumbers(cleanRemote).isNotEmpty()) {
            return isRemoteVersionNewer(currentVersionName, cleanRemote)
        }
        return remoteVersionCode > currentVersionCode
    }

    /**
     * Suggests the next bumped semantic version string (e.g. "1.3" -> "1.4") for Admin publishing.
     */
    fun suggestNextVersionName(currentVersionName: String): String {
        val parts = parseVersionNumbers(currentVersionName)
        if (parts.isEmpty()) return "1.1"
        val bumped = parts.toMutableList()
        bumped[bumped.lastIndex] = bumped.last() + 1
        return bumped.joinToString(".")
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
     * Converts share/preview links (Google Drive, Dropbox, GitHub blob, direct GitHub download)
     * into immediate auto-download URLs where possible.
     */
    fun normalizeDirectDownloadUrl(rawUrl: String): String {
        val safe = sanitizeHttpsUrl(rawUrl)
        if (safe.isBlank()) return ""

        driveFileRegex.find(safe)?.let { match ->
            val fileId = match.groupValues[1]
            return "https://drive.google.com/uc?export=download&id=$fileId"
        }
        driveOpenIdRegex.find(safe)?.let { match ->
            val fileId = match.groupValues[1]
            return "https://drive.google.com/uc?export=download&id=$fileId"
        }

        if (safe.contains("dropbox.com/", ignoreCase = true)) {
            return when {
                safe.contains("dl=0") -> safe.replace("dl=0", "dl=1")
                !safe.contains("dl=1") && safe.contains("?") -> "$safe&dl=1"
                !safe.contains("dl=1") -> "$safe?dl=1"
                else -> safe
            }
        }

        githubBlobRegex.find(safe)?.let { match ->
            val owner = match.groupValues[1]
            val repo = match.groupValues[2]
            val path = match.groupValues[3]
            return "https://raw.githubusercontent.com/$owner/$repo/$path"
        }

        return safe
    }

    /**
     * Picks the best direct-download asset URL (preferring .apk) from a GitHub Release JSON payload.
     */
    fun extractDirectAssetUrlFromReleaseJson(releaseJsonString: String): String {
        val root = runCatching {
            Json.parseToJsonElement(releaseJsonString).jsonObject
        }.getOrNull() ?: return ""
        return extractDirectAssetUrl(root)
    }

    private val githubLatestGenericAssetRegex = Regex(
        """^https://(?:www\.)?github\.com/([A-Za-z0-9._-]+)/([A-Za-z0-9._-]+)/releases/latest/download/([^/?#]+)$""",
        RegexOption.IGNORE_CASE
    )
    private val versionedApkAssetRegex = Regex(
        """-v?\d+(?:\.\d+)+.*\.apk$""",
        RegexOption.IGNORE_CASE
    )

    private fun extractDirectAssetUrl(releaseJson: JsonObject): String {
        val assets = releaseJson["assets"] as? JsonArray ?: return ""
        var firstApkAssetUrl = ""
        var firstFallbackAssetUrl = ""
        for (element in assets) {
            val asset = element as? JsonObject ?: continue
            val name = asset["name"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val downloadUrl = sanitizeHttpsUrl(
                asset["browser_download_url"]?.jsonPrimitive?.contentOrNull.orEmpty()
            )
            if (downloadUrl.isBlank()) continue
            val isApk = name.endsWith(".apk", ignoreCase = true) ||
                downloadUrl.endsWith(".apk", ignoreCase = true)
            if (isApk) {
                if (versionedApkAssetRegex.containsMatchIn(name) ||
                    versionedApkAssetRegex.containsMatchIn(downloadUrl)
                ) {
                    return downloadUrl
                }
                if (firstApkAssetUrl.isBlank()) {
                    firstApkAssetUrl = downloadUrl
                }
            }
            if (firstFallbackAssetUrl.isBlank()) {
                firstFallbackAssetUrl = downloadUrl
            }
        }
        return firstApkAssetUrl.ifBlank { firstFallbackAssetUrl }
    }

    /**
     * Resolves a release URL (or GitHub repo slug) into a direct file download URL when possible,
     * querying the GitHub Releases API if the URL points to a GitHub release web page or a
     * generic `/releases/latest/download/...` alias (so downloads get unique versioned filenames).
     */
    suspend fun resolveDirectDownloadUrl(
        rawReleaseUrl: String,
        githubRepoSlug: String = "",
        currentVersionName: String = "1.0"
    ): String = withContext(Dispatchers.IO) {
        val normalized = normalizeDirectDownloadUrl(rawReleaseUrl)

        githubLatestGenericAssetRegex.find(normalized)?.let { match ->
            val owner = match.groupValues[1]
            val repo = match.groupValues[2]
            val resolvedAsset = fetchGithubReleaseAssetUrl("$owner/$repo", tag = "", currentVersionName = currentVersionName)
            if (resolvedAsset.isNotBlank()) return@withContext resolvedAsset
            return@withContext normalized
        }

        if (normalized.endsWith(".apk", ignoreCase = true) ||
            normalized.contains("/releases/download/", ignoreCase = true) ||
            normalized.contains("drive.google.com/uc?", ignoreCase = true) ||
            normalized.contains("dl=1", ignoreCase = true)
        ) {
            return@withContext normalized
        }

        val pageMatch = githubReleasePageRegex.find(normalized)
        if (pageMatch != null) {
            val owner = pageMatch.groupValues[1]
            val repo = pageMatch.groupValues[2]
            val tag = pageMatch.groupValues.getOrNull(3)?.trim().orEmpty()
            val resolvedAsset = fetchGithubReleaseAssetUrl("$owner/$repo", tag, currentVersionName)
            if (resolvedAsset.isNotBlank()) return@withContext resolvedAsset
        }

        val cleanSlug = normalizeRepoSlug(githubRepoSlug).orEmpty()
        if (cleanSlug.isNotBlank()) {
            val resolvedAsset = fetchGithubReleaseAssetUrl(cleanSlug, tag = "", currentVersionName = currentVersionName)
            if (resolvedAsset.isNotBlank()) return@withContext resolvedAsset
        }

        if (normalized.isNotBlank()) return@withContext normalized
        if (cleanSlug.isNotBlank()) "https://github.com/$cleanSlug/releases/latest" else ""
    }

    private fun fetchGithubReleaseAssetUrl(
        slug: String,
        tag: String,
        currentVersionName: String
    ): String {
        val apiUrl = if (tag.isNotBlank()) {
            "https://api.github.com/repos/$slug/releases/tags/$tag"
        } else {
            "https://api.github.com/repos/$slug/releases/latest"
        }
        val request = Request.Builder()
            .url(apiUrl)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "NEXA17-Android/$currentVersionName")
            .build()

        return runCatching {
            httpClient.newCall(request).execute().use { response ->
                if (response.code !in 200..299) return@runCatching ""
                val bodyStr = response.body?.string().orEmpty()
                if (bodyStr.isBlank()) return@runCatching ""
                extractDirectAssetUrlFromReleaseJson(bodyStr)
            }
        }.getOrDefault("")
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
                val rawDocName = snapshot.getString("latestVersionName")?.trim().orEmpty()
                val docName = rawDocName.ifBlank { currentVersionName }
                val docNotes = snapshot.getString("releaseNotes")?.trim().orEmpty()
                val docUrl = normalizeDirectDownloadUrl(snapshot.getString("releaseUrl").orEmpty())
                val docSlug = normalizeRepoSlug(snapshot.getString("githubRepoSlug").orEmpty()).orEmpty()
                val docMandatory = snapshot.getBoolean("mandatory") ?: true
                val resolvedUrl = docUrl.ifBlank {
                    if (docSlug.isNotBlank()) "https://github.com/$docSlug/releases/latest" else ""
                }
                val isNewer = isUpdateRequired(
                    currentVersionName = currentVersionName,
                    currentVersionCode = currentVersionCode,
                    remoteVersionName = rawDocName,
                    remoteVersionCode = docCode
                )
                if (isNewer) {
                    trySend(
                        AppUpdateState.UpdateAvailable(
                            currentVersion = currentVersionName,
                            latestVersion = docName,
                            latestVersionCode = if (docCode > 0) docCode else currentVersionCode + 1,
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
        var rawDocCode = currentVersionCode
        var rawDocName = ""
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

                if (docCode != null && docCode > 0) {
                    rawDocCode = docCode
                }
                if (docName.isNotBlank()) {
                    rawDocName = docName
                }
                if (docNotes.isNotBlank()) {
                    remoteNotes = docNotes
                }
                val safeDocUrl = normalizeDirectDownloadUrl(docUrl)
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

        val effectiveRemoteName = rawDocName.ifBlank { currentVersionName }

        // 2. Optional secondary check: GitHub Releases if admin configured a repository slug
        if (resolvedGithubSlug.isNotBlank()) {
            val ghState = checkGitHubReleaseInternal(
                slug = resolvedGithubSlug,
                currentVersionName = currentVersionName,
                currentVersionCode = currentVersionCode,
                defaultMandatory = remoteMandatory
            )
            if (ghState is AppUpdateState.UpdateAvailable) {
                val firestoreNewerThanCurrent = isUpdateRequired(
                    currentVersionName = currentVersionName,
                    currentVersionCode = currentVersionCode,
                    remoteVersionName = rawDocName,
                    remoteVersionCode = rawDocCode
                )
                if (!firestoreNewerThanCurrent || isRemoteVersionNewer(effectiveRemoteName, ghState.latestVersion)) {
                    val resolvedUrl = resolveDirectDownloadUrl(
                        rawReleaseUrl = ghState.releaseUrl.ifBlank { remoteUrl },
                        githubRepoSlug = resolvedGithubSlug,
                        currentVersionName = currentVersionName
                    )
                    return@withContext ghState.copy(
                        releaseUrl = resolvedUrl,
                        isMandatory = remoteMandatory
                    )
                }
            }
        }

        val isNewer = isUpdateRequired(
            currentVersionName = currentVersionName,
            currentVersionCode = currentVersionCode,
            remoteVersionName = rawDocName,
            remoteVersionCode = rawDocCode
        )

        if (isNewer) {
            val resolvedUrl = resolveDirectDownloadUrl(
                rawReleaseUrl = remoteUrl,
                githubRepoSlug = resolvedGithubSlug,
                currentVersionName = currentVersionName
            )
            return@withContext AppUpdateState.UpdateAvailable(
                currentVersion = currentVersionName,
                latestVersion = effectiveRemoteName,
                latestVersionCode = rawDocCode,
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
            latestVersion = effectiveRemoteName,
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
        val cleanSlug = normalizeRepoSlug(githubRepoSlug).orEmpty().take(120)
        val resolvedDirectUrl = resolveDirectDownloadUrl(
            rawReleaseUrl = releaseUrl,
            githubRepoSlug = cleanSlug,
            currentVersionName = cleanName
        ).take(512)

        runCatching {
            val dbId = appContext.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(dbId)
            val payload = hashMapOf<String, Any>(
                "latestVersionCode" to safeCode,
                "latestVersionName" to cleanName,
                "releaseNotes" to cleanNotes,
                "releaseUrl" to resolvedDirectUrl,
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
                val json = Json.parseToJsonElement(bodyStr).jsonObject
                val tagName = json["tag_name"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    .ifBlank { json["name"]?.jsonPrimitive?.contentOrNull.orEmpty() }
                    .trim()
                val directAssetUrl = extractDirectAssetUrl(json)
                val htmlUrl = sanitizeHttpsUrl(json["html_url"]?.jsonPrimitive?.contentOrNull.orEmpty())
                    .ifBlank { "https://github.com/$slug/releases/latest" }
                val preferredUrl = directAssetUrl.ifBlank { htmlUrl }
                val notes = json["body"]?.jsonPrimitive?.contentOrNull.orEmpty().trim()
                    .take(400)
                    .ifBlank { "Nueva versión disponible en GitHub." }

                if (tagName.isNotBlank() && isRemoteVersionNewer(currentVersionName, tagName)) {
                    AppUpdateState.UpdateAvailable(
                        currentVersion = currentVersionName,
                        latestVersion = tagName,
                        latestVersionCode = currentVersionCode + 1,
                        releaseNotes = notes,
                        releaseUrl = preferredUrl,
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
