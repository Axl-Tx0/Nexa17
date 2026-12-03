package com.example.domain.model

enum class OfflineModelStatus {
    NOT_DOWNLOADED,
    DOWNLOADING,
    INSTALLED,
    ERROR
}

enum class OfflineModelKind {
    LOCAL_DSP_PROFILE,
    REMOTE_BINARY
}

data class OfflineModelPack(
    val id: String,
    val name: String,
    val subtitle: String,
    val description: String,
    val version: String,
    val expectedSizeBytes: Long,
    val downloadUrl: String?,
    val localFileName: String,
    val kind: OfflineModelKind,
    val capabilities: List<String>,
    val status: OfflineModelStatus = OfflineModelStatus.NOT_DOWNLOADED,
    val downloadedBytes: Long = 0L,
    val installedFilePath: String? = null,
    val errorMessage: String? = null
) {
    val progress: Float
        get() = if (expectedSizeBytes <= 0L) 0f
        else (downloadedBytes.toFloat() / expectedSizeBytes.toFloat()).coerceIn(0f, 1f)
}
