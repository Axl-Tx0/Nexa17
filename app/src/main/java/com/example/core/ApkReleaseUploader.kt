package com.example.core

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import com.example.engine.sync.AudioTrackExtractor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okio.BufferedSink
import okio.source
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

data class LocalApkMetadata(
    val cachedFile: File,
    val originalFileName: String,
    val fileSizeBytes: Long,
    val packageName: String,
    val versionName: String,
    val versionCode: Int
)

data class GitHubReleaseSummary(
    val versionName: String,
    val releaseNotes: String,
    val apkDownloadUrl: String,
    val assetName: String
)

sealed interface ApkUploadUiState {
    data object Idle : ApkUploadUiState
    data class PreparingApk(val message: String) : ApkUploadUiState
    data class Ready(val apk: LocalApkMetadata) : ApkUploadUiState
    data class Uploading(val progressPercent: Int, val statusText: String) : ApkUploadUiState
    data class Completed(val versionName: String, val downloadUrl: String) : ApkUploadUiState
    data class Error(val message: String) : ApkUploadUiState
}

/**
 * Inspects local `.apk` files chosen via zero-permission Storage Access Framework (`OpenDocument`),
 * fetches GitHub Release summaries, and streams `.apk` assets directly to GitHub Releases REST API
 * from the Admin device.
 */
object ApkReleaseUploader {

    private val apiClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(120, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private const val PENDING_APK_FILENAME = "pending_admin_release.apk"

    suspend fun inspectLocalApk(
        context: Context,
        uri: Uri
    ): Result<LocalApkMetadata> = withContext(Dispatchers.IO) {
        runCatching {
            val originalName = AudioTrackExtractor.resolveDisplayName(context, uri)
                .trim()
                .ifBlank { "NEXA17.apk" }
            val tempDir = File(context.cacheDir, "admin_apk_upload").apply { if (!exists()) mkdirs() }
            val tempFile = File(tempDir, PENDING_APK_FILENAME)
            if (tempFile.exists()) tempFile.delete()

            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tempFile).use { output ->
                    input.copyTo(output)
                }
            } ?: throw IllegalStateException("No se pudo leer el archivo APK seleccionado.")

            val sizeBytes = tempFile.length()
            if (sizeBytes <= 1024L) {
                tempFile.delete()
                throw IllegalArgumentException("El archivo seleccionado está vacío o no es un APK válido.")
            }

            val pkgInfo = parseApkPackageInfo(context.packageManager, tempFile.absolutePath)
                ?: run {
                    tempFile.delete()
                    throw IllegalArgumentException("El archivo no es un APK válido de Android.")
                }

            val apkPkgName = pkgInfo.packageName.orEmpty().trim()
            if (apkPkgName.isNotBlank() && apkPkgName != context.packageName) {
                tempFile.delete()
                throw IllegalArgumentException(
                    "Este APK pertenece a otro paquete ($apkPkgName). Selecciona el APK de NEXA17."
                )
            }

            val parsedVersionName = pkgInfo.versionName?.trim().orEmpty()
                .removePrefix("v")
                .removePrefix("V")
                .ifBlank {
                    extractVersionFromFileName(originalName)
                        ?: throw IllegalArgumentException("El APK no contiene un número de versión legible.")
                }

            val parsedVersionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pkgInfo.longVersionCode.coerceIn(1L, Int.MAX_VALUE.toLong()).toInt()
            } else {
                @Suppress("DEPRECATION")
                pkgInfo.versionCode.coerceAtLeast(1)
            }

            LocalApkMetadata(
                cachedFile = tempFile,
                originalFileName = originalName,
                fileSizeBytes = sizeBytes,
                packageName = apkPkgName.ifBlank { context.packageName },
                versionName = parsedVersionName,
                versionCode = parsedVersionCode
            )
        }
    }

    fun clearCachedPendingApk(context: Context) {
        val tempFile = File(File(context.cacheDir, "admin_apk_upload"), PENDING_APK_FILENAME)
        if (tempFile.exists()) {
            tempFile.delete()
        }
    }

    suspend fun fetchLatestGitHubReleaseInfo(
        repoSlugInput: String,
        currentVersionName: String
    ): Result<GitHubReleaseSummary> = withContext(Dispatchers.IO) {
        val slug = AppUpdateChecker.normalizeRepoSlug(repoSlugInput)
            ?: return@withContext Result.failure(
                IllegalArgumentException("Ingresa un repositorio GitHub válido (ej. Axl-Tx0/Nexa17).")
            )

        runCatching {
            val request = Request.Builder()
                .url("https://api.github.com/repos/$slug/releases/latest")
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "NEXA17-Android/$currentVersionName")
                .build()

            apiClient.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (response.code == 404) {
                    throw IllegalStateException("Aún no hay ningún Release publicado en $slug.")
                }
                if (response.code !in 200..299) {
                    throw IllegalStateException("GitHub devolvió HTTP ${response.code}.")
                }
                parseReleaseSummaryJson(body, slug)
            }
        }
    }

    internal fun parseReleaseSummaryJson(bodyJson: String, repoSlug: String): GitHubReleaseSummary {
        val json = Json.parseToJsonElement(bodyJson).jsonObject
        val rawTag = json["tag_name"]?.jsonPrimitive?.contentOrNull.orEmpty()
            .ifBlank { json["name"]?.jsonPrimitive?.contentOrNull.orEmpty() }
            .trim()
        val cleanVersion = rawTag.removePrefix("v").removePrefix("V")
        val notes = json["body"]?.jsonPrimitive?.contentOrNull.orEmpty().trim()
        val apkUrl = AppUpdateChecker.extractDirectAssetUrlFromReleaseJson(bodyJson)
            .ifBlank { "https://github.com/$repoSlug/releases/latest" }
        val assetName = apkUrl.substringAfterLast('/').substringBefore('?')
        return GitHubReleaseSummary(
            versionName = cleanVersion,
            releaseNotes = notes,
            apkDownloadUrl = apkUrl,
            assetName = assetName
        )
    }

    suspend fun uploadApkToGitHubRelease(
        repoSlugInput: String,
        githubToken: String,
        versionName: String,
        versionCode: Int,
        releaseNotes: String,
        apkFile: File,
        onProgress: (percent: Int, statusText: String) -> Unit
    ): Result<String> = withContext(Dispatchers.IO) {
        val slug = AppUpdateChecker.normalizeRepoSlug(repoSlugInput)
            ?: return@withContext Result.failure(
                IllegalArgumentException("Repositorio GitHub inválido (usa usuario/repo, ej. Axl-Tx0/Nexa17).")
            )
        val cleanToken = githubToken.trim()
        if (cleanToken.isBlank()) {
            return@withContext Result.failure(
                IllegalArgumentException("Pega tu Token personal de GitHub (con permiso Contents: Read & Write) para subir el APK desde la app.")
            )
        }
        val cleanVersion = versionName.trim().removePrefix("v").removePrefix("V")
        if (cleanVersion.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Ingresa un número de versión válido (ej. 1.4)."))
        }
        if (!apkFile.exists() || apkFile.length() <= 1024L) {
            return@withContext Result.failure(IllegalArgumentException("El archivo APK temporal ya no está disponible; selecciónalo de nuevo."))
        }

        runCatching {
            val tag = "v$cleanVersion"
            val assetFileName = "NEXA17-$tag.apk"
            val title = "NEXA17 $tag (Compilación $versionCode)"
            val cleanNotes = releaseNotes.trim().ifBlank { "Nueva actualización de NEXA17." }

            onProgress(5, "Conectando con GitHub ($slug)...")
            val (releaseId, uploadUrlBase, existingAssets) = findOrCreateRelease(
                slug = slug,
                token = cleanToken,
                tag = tag,
                title = title,
                notes = cleanNotes,
                userAgentVersion = cleanVersion
            )

            // Replace matching APK asset on the same tag so re-uploads behave like --clobber
            for (asset in existingAssets) {
                val obj = asset as? JsonObject ?: continue
                val existingName = obj["name"]?.jsonPrimitive?.contentOrNull.orEmpty()
                val existingId = obj["id"]?.jsonPrimitive?.longOrNull ?: continue
                if (existingName.equals(assetFileName, ignoreCase = true) ||
                    existingName.equals("NEXA17.apk", ignoreCase = true)
                ) {
                    deleteExistingAsset(slug, cleanToken, existingId, cleanVersion)
                }
            }

            onProgress(12, "Subiendo $assetFileName (0%)...")
            val cleanUploadBase = uploadUrlBase.substringBefore('{')
                .ifBlank { "https://uploads.github.com/repos/$slug/releases/$releaseId/assets" }
            val uploadEndpoint = "$cleanUploadBase?name=$assetFileName"

            val streamingBody = object : RequestBody() {
                override fun contentType() = "application/vnd.android.package-archive".toMediaType()
                override fun contentLength(): Long = apkFile.length()

                override fun writeTo(sink: BufferedSink) {
                    val totalBytes = apkFile.length().coerceAtLeast(1L)
                    var uploaded = 0L
                    var lastReported = -1
                    apkFile.source().use { source ->
                        val buffer = okio.Buffer()
                        while (true) {
                            val read = source.read(buffer, 32L * 1024L)
                            if (read == -1L) break
                            sink.write(buffer, read)
                            uploaded += read
                            val uploadPct = ((uploaded * 100L) / totalBytes).toInt().coerceIn(0, 100)
                            val overallPct = 12 + ((uploadPct * 78) / 100)
                            if (uploadPct != lastReported) {
                                lastReported = uploadPct
                                onProgress(overallPct, "Subiendo $assetFileName ($uploadPct%)...")
                            }
                        }
                    }
                }
            }

            val uploadRequest = Request.Builder()
                .url(uploadEndpoint)
                .header("Authorization", "Bearer $cleanToken")
                .header("Accept", "application/vnd.github+json")
                .header("X-GitHub-Api-Version", "2022-11-28")
                .header("User-Agent", "NEXA17-Android/$cleanVersion")
                .post(streamingBody)
                .build()

            val downloadUrl = apiClient.newCall(uploadRequest).execute().use { response ->
                val respBody = response.body?.string().orEmpty()
                if (response.code !in 200..299) {
                    val detail = extractGitHubErrorMessage(respBody)
                    throw IllegalStateException("Error al subir APK (HTTP ${response.code}): $detail")
                }
                val respJson = Json.parseToJsonElement(respBody).jsonObject
                AppUpdateChecker.sanitizeHttpsUrl(
                    respJson["browser_download_url"]?.jsonPrimitive?.contentOrNull.orEmpty()
                ).ifBlank {
                    "https://github.com/$slug/releases/download/$tag/$assetFileName"
                }
            }

            onProgress(92, "Publicando aviso en la nube...")
            downloadUrl
        }
    }

    private data class ReleaseTarget(
        val id: Long,
        val uploadUrl: String,
        val assets: JsonArray
    )

    private fun findOrCreateRelease(
        slug: String,
        token: String,
        tag: String,
        title: String,
        notes: String,
        userAgentVersion: String
    ): ReleaseTarget {
        val getReq = Request.Builder()
            .url("https://api.github.com/repos/$slug/releases/tags/$tag")
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/vnd.github+json")
            .header("X-GitHub-Api-Version", "2022-11-28")
            .header("User-Agent", "NEXA17-Android/$userAgentVersion")
            .get()
            .build()

        apiClient.newCall(getReq).execute().use { response ->
            val bodyStr = response.body?.string().orEmpty()
            if (response.code in 200..299) {
                val existingJson = Json.parseToJsonElement(bodyStr).jsonObject
                val existingId = existingJson["id"]?.jsonPrimitive?.longOrNull
                    ?: throw IllegalStateException("No se pudo leer el ID del release $tag.")
                patchReleaseMetadata(slug, token, existingId, title, notes, userAgentVersion)
                return ReleaseTarget(
                    id = existingId,
                    uploadUrl = existingJson["upload_url"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    assets = (existingJson["assets"] as? JsonArray) ?: JsonArray(emptyList())
                )
            }
            if (response.code == 401 || response.code == 403) {
                val msg = extractGitHubErrorMessage(bodyStr)
                throw IllegalStateException("Token de GitHub sin permiso o inválido (HTTP ${response.code}): $msg")
            }
            if (response.code != 404) {
                val msg = extractGitHubErrorMessage(bodyStr)
                throw IllegalStateException("Error consultando release $tag (HTTP ${response.code}): $msg")
            }
        }

        val createPayload = buildJsonObject {
            put("tag_name", tag)
            put("name", title)
            put("body", notes)
            put("draft", false)
            put("prerelease", false)
            put("make_latest", "true")
        }.toString()

        val createReq = Request.Builder()
            .url("https://api.github.com/repos/$slug/releases")
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/vnd.github+json")
            .header("X-GitHub-Api-Version", "2022-11-28")
            .header("User-Agent", "NEXA17-Android/$userAgentVersion")
            .post(createPayload.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        return apiClient.newCall(createReq).execute().use { response ->
            val bodyStr = response.body?.string().orEmpty()
            if (response.code !in 200..299) {
                val msg = extractGitHubErrorMessage(bodyStr)
                throw IllegalStateException("No se pudo crear el release $tag (HTTP ${response.code}): $msg")
            }
            val json = Json.parseToJsonElement(bodyStr).jsonObject
            val id = json["id"]?.jsonPrimitive?.longOrNull
                ?: throw IllegalStateException("GitHub no devolvió ID de release.")
            ReleaseTarget(
                id = id,
                uploadUrl = json["upload_url"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                assets = (json["assets"] as? JsonArray) ?: JsonArray(emptyList())
            )
        }
    }

    private fun patchReleaseMetadata(
        slug: String,
        token: String,
        releaseId: Long,
        title: String,
        notes: String,
        userAgentVersion: String
    ) {
        val patchPayload = buildJsonObject {
            put("name", title)
            put("body", notes)
            put("make_latest", "true")
        }.toString()

        val patchReq = Request.Builder()
            .url("https://api.github.com/repos/$slug/releases/$releaseId")
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/vnd.github+json")
            .header("X-GitHub-Api-Version", "2022-11-28")
            .header("User-Agent", "NEXA17-Android/$userAgentVersion")
            .patch(patchPayload.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        runCatching { apiClient.newCall(patchReq).execute().close() }
    }

    private fun deleteExistingAsset(
        slug: String,
        token: String,
        assetId: Long,
        userAgentVersion: String
    ) {
        val deleteReq = Request.Builder()
            .url("https://api.github.com/repos/$slug/releases/assets/$assetId")
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/vnd.github+json")
            .header("X-GitHub-Api-Version", "2022-11-28")
            .header("User-Agent", "NEXA17-Android/$userAgentVersion")
            .delete()
            .build()
        runCatching { apiClient.newCall(deleteReq).execute().close() }
    }

    internal fun extractVersionFromFileName(fileName: String): String? {
        val match = Regex("""v?(\d+(?:\.\d+)+)""", RegexOption.IGNORE_CASE).find(fileName)
        return match?.groupValues?.getOrNull(1)?.takeIf { it.isNotBlank() }
    }

    private fun extractGitHubErrorMessage(body: String): String {
        val parsed = runCatching {
            Json.parseToJsonElement(body).jsonObject["message"]?.jsonPrimitive?.contentOrNull
        }.getOrNull()
        return parsed?.takeIf { it.isNotBlank() } ?: body.take(160).ifBlank { "Error desconocido" }
    }

    @Suppress("DEPRECATION")
    private fun parseApkPackageInfo(pm: PackageManager, archivePath: String): PackageInfo? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageArchiveInfo(archivePath, PackageManager.PackageInfoFlags.of(0))
        } else {
            pm.getPackageArchiveInfo(archivePath, 0)
        }
    }
}
