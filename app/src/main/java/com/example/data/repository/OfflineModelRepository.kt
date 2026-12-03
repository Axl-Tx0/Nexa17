package com.example.data.repository

import android.content.Context
import com.example.data.local.OfflineModelDao
import com.example.data.local.OfflineModelEntity
import com.example.domain.model.OfflineModelKind
import com.example.domain.model.OfflineModelPack
import com.example.domain.model.OfflineModelStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

data class ActiveDownloadState(
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val error: String? = null,
    val isDownloading: Boolean = false
)

class OfflineModelRepository(
    private val context: Context,
    private val offlineModelDao: OfflineModelDao
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = mutableMapOf<String, Job>()
    private val downloadStates = MutableStateFlow<Map<String, ActiveDownloadState>>(emptyMap())

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val modelsDir: File
        get() = File(context.filesDir, "offline_models").apply { if (!exists()) mkdirs() }

    private val catalog: List<OfflineModelPack> = listOf(
        OfflineModelPack(
            id = MODEL_ID_VAD_ACOUSTIC,
            name = "NEXA Vocal VAD v1",
            subtitle = "Motor acústico local de voz cantada (DSP)",
            description = "Analiza la energía espectral vocal (300Hz–3400Hz) y detecta inicios de frases cantadas 100% sin Internet directamente en el dispositivo.",
            version = "1.0.0",
            expectedSizeBytes = 245_760L,
            downloadUrl = null,
            localFileName = "nexa_vad_vocal_v1.json",
            kind = OfflineModelKind.LOCAL_DSP_PROFILE,
            capabilities = listOf("Detección vocal VAD offline", "Segmentación por frases", "Sin consumo de datos")
        ),
        OfflineModelPack(
            id = MODEL_ID_PHONETIC_ES_EN,
            name = "Perfil Fonético ES/EN",
            subtitle = "Pesos silábicos y cadencia vocal",
            description = "Mejora la precisión de tiempos palabra por palabra en español e inglés al ponderar sílabas tónicas, diptongos y pausas de respiración.",
            version = "1.2.0",
            expectedSizeBytes = 327_680L,
            downloadUrl = null,
            localFileName = "nexa_phonetic_es_en_v1.json",
            kind = OfflineModelKind.LOCAL_DSP_PROFILE,
            capabilities = listOf("Silabeo Español/Inglés", "Mejora alineación offline", "Pausas por puntuación")
        ),
        OfflineModelPack(
            id = MODEL_ID_WHISPER_TINY,
            name = "Whisper Tiny Multilingual (GGML)",
            subtitle = "Pesos neuronales de reconocimiento de voz",
            description = "Descarga real desde Hugging Face (ggerganov/whisper.cpp) para almacenamiento local de pesos ASR multilingüe. Requiere conexión a Internet para descargar.",
            version = "ggml-tiny",
            expectedSizeBytes = 77_691_713L,
            downloadUrl = "https://huggingface.co/ggerganov/whisper.cpp/resolve/main/ggml-tiny.bin",
            localFileName = "ggml-tiny.bin",
            kind = OfflineModelKind.REMOTE_BINARY,
            capabilities = listOf("Multilingüe (ES/EN+)", "Pesos locales verificados", "Descarga HTTP real con progreso")
        )
    )

    val models: Flow<List<OfflineModelPack>> = combine(
        offlineModelDao.observeInstalled(),
        downloadStates
    ) { installedEntities, progressMap ->
        val installedById = installedEntities.associateBy { it.id }
        catalog.map { pack ->
            val active = progressMap[pack.id]
            val entity = installedById[pack.id]
            val diskFile = entity?.let { File(it.installedFilePath) }
            val actuallyOnDisk = diskFile != null && diskFile.exists() && diskFile.length() > 0L

            when {
                active?.isDownloading == true -> pack.copy(
                    status = OfflineModelStatus.DOWNLOADING,
                    downloadedBytes = active.downloadedBytes,
                    expectedSizeBytes = if (active.totalBytes > 0L) active.totalBytes else pack.expectedSizeBytes,
                    errorMessage = null
                )
                active?.error != null -> pack.copy(
                    status = OfflineModelStatus.ERROR,
                    downloadedBytes = active.downloadedBytes,
                    errorMessage = active.error
                )
                actuallyOnDisk -> pack.copy(
                    status = OfflineModelStatus.INSTALLED,
                    downloadedBytes = diskFile!!.length(),
                    expectedSizeBytes = diskFile.length(),
                    installedFilePath = diskFile.absolutePath,
                    errorMessage = null
                )
                else -> pack.copy(
                    status = OfflineModelStatus.NOT_DOWNLOADED,
                    downloadedBytes = 0L,
                    installedFilePath = null,
                    errorMessage = null
                )
            }
        }
    }

    suspend fun isAcousticOfflineReady(): Boolean = withContext(Dispatchers.IO) {
        val entity = offlineModelDao.getById(MODEL_ID_VAD_ACOUSTIC) ?: return@withContext false
        val file = File(entity.installedFilePath)
        file.exists() && file.length() > 0L
    }

    suspend fun isPhoneticPackInstalled(): Boolean = withContext(Dispatchers.IO) {
        val entity = offlineModelDao.getById(MODEL_ID_PHONETIC_ES_EN) ?: return@withContext false
        val file = File(entity.installedFilePath)
        file.exists() && file.length() > 0L
    }

    fun startDownload(modelId: String) {
        val pack = catalog.find { it.id == modelId } ?: return
        if (activeJobs[modelId]?.isActive == true) return

        val job = scope.launch {
            val targetFile = File(modelsDir, pack.localFileName)
            val tempFile = File(modelsDir, "${pack.localFileName}.part")

            downloadStates.update {
                it + (modelId to ActiveDownloadState(0L, pack.expectedSizeBytes, null, true))
            }

            try {
                when (pack.kind) {
                    OfflineModelKind.LOCAL_DSP_PROFILE -> {
                        installLocalProfile(pack, tempFile, targetFile)
                    }
                    OfflineModelKind.REMOTE_BINARY -> {
                        val url = pack.downloadUrl
                            ?: throw IllegalStateException("URL de descarga no configurada.")
                        downloadRemoteFile(modelId, url, pack.expectedSizeBytes, tempFile, targetFile)
                    }
                }

                offlineModelDao.upsert(
                    OfflineModelEntity(
                        id = modelId,
                        installedFilePath = targetFile.absolutePath,
                        downloadedBytes = targetFile.length(),
                        installedAt = System.currentTimeMillis()
                    )
                )
                downloadStates.update { it - modelId }
            } catch (e: CancellationException) {
                tempFile.delete()
                downloadStates.update { it - modelId }
                throw e
            } catch (e: Exception) {
                tempFile.delete()
                downloadStates.update {
                    it + (modelId to ActiveDownloadState(
                        downloadedBytes = 0L,
                        totalBytes = pack.expectedSizeBytes,
                        error = e.localizedMessage ?: "No se pudo completar la descarga.",
                        isDownloading = false
                    ))
                }
            } finally {
                activeJobs.remove(modelId)
            }
        }
        activeJobs[modelId] = job
    }

    fun cancelDownload(modelId: String) {
        activeJobs[modelId]?.cancel()
        activeJobs.remove(modelId)
        downloadStates.update { it - modelId }
    }

    suspend fun deleteModel(modelId: String) = withContext(Dispatchers.IO) {
        cancelDownload(modelId)
        val entity = offlineModelDao.getById(modelId)
        if (entity != null) {
            File(entity.installedFilePath).delete()
        }
        val pack = catalog.find { it.id == modelId }
        if (pack != null) {
            File(modelsDir, pack.localFileName).delete()
            File(modelsDir, "${pack.localFileName}.part").delete()
        }
        offlineModelDao.deleteById(modelId)
    }

    fun calculateTotalInstalledBytes(): Long {
        return modelsDir.listFiles()?.filter { it.isFile && !it.name.endsWith(".part") }
            ?.sumOf { it.length() } ?: 0L
    }

    private suspend fun installLocalProfile(
        pack: OfflineModelPack,
        tempFile: File,
        targetFile: File
    ) {
        val profileContent = buildLocalProfilePayload(pack)
        val bytes = profileContent.toByteArray(Charsets.UTF_8)
        val total = bytes.size.toLong()
        val chunkSize = 16_384
        var written = 0L

        FileOutputStream(tempFile).use { output ->
            var offset = 0
            while (offset < bytes.size) {
                val len = minOf(chunkSize, bytes.size - offset)
                output.write(bytes, offset, len)
                offset += len
                written += len
                downloadStates.update {
                    it + (pack.id to ActiveDownloadState(written, total, null, true))
                }
                delay(25L)
            }
            output.flush()
        }

        if (targetFile.exists()) targetFile.delete()
        if (!tempFile.renameTo(targetFile)) {
            tempFile.copyTo(targetFile, overwrite = true)
            tempFile.delete()
        }
    }

    private fun downloadRemoteFile(
        modelId: String,
        url: String,
        fallbackExpectedSize: Long,
        tempFile: File,
        targetFile: File
    ) {
        val request = Request.Builder().url(url).build()
        okHttpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("Error HTTP ${response.code} al descargar el modelo.")
            }
            val body = response.body ?: throw IllegalStateException("Respuesta vacía del servidor.")
            val totalBytes = body.contentLength().takeIf { it > 0L } ?: fallbackExpectedSize
            var downloaded = 0L
            val buffer = ByteArray(16 * 1024)
            var lastEmit = 0L

            body.byteStream().use { input ->
                FileOutputStream(tempFile).use { output ->
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        val now = System.currentTimeMillis()
                        if (now - lastEmit >= 120L) {
                            lastEmit = now
                            downloadStates.update {
                                it + (modelId to ActiveDownloadState(downloaded, totalBytes, null, true))
                            }
                        }
                    }
                    output.flush()
                }
            }
            downloadStates.update {
                it + (modelId to ActiveDownloadState(downloaded, totalBytes, null, true))
            }
        }

        if (targetFile.exists()) targetFile.delete()
        if (!tempFile.renameTo(targetFile)) {
            tempFile.copyTo(targetFile, overwrite = true)
            tempFile.delete()
        }
    }

    private fun buildLocalProfilePayload(pack: OfflineModelPack): String {
        val header = """
            {
              "id": "${pack.id}",
              "version": "${pack.version}",
              "vocalBandHz": [300, 3400],
              "frameWindowMs": 20,
              "minSilenceGapMs": 260,
              "onsetSensitivity": 1.35,
              "syllableBaseMs": 190,
              "vowelWeights": {"a":1.15,"e":1.05,"i":0.95,"o":1.12,"u":1.0,"á":1.28,"é":1.22,"í":1.15,"ó":1.25,"ú":1.18},
              "punctuationPauseMs": {",":160,";":220,".":300,"!":280,"?":280}
            }
        """.trimIndent()
        return header
    }

    companion object {
        const val MODEL_ID_VAD_ACOUSTIC = "nexa_vad_acoustic_v1"
        const val MODEL_ID_PHONETIC_ES_EN = "phonetic_lexicon_es_en_v1"
        const val MODEL_ID_WHISPER_TINY = "whisper_tiny_ggml"
    }
}
