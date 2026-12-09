package com.example.engine.sync

import android.content.Context
import android.net.Uri
import com.example.core.NetworkMonitor
import com.example.data.repository.OfflineModelRepository
import com.example.domain.model.AppSettings
import com.example.domain.model.SyncEngineType
import com.example.domain.model.SyncGranularity
import com.example.domain.model.SyncPreference

data class SyncExecutionResult(
    val output: ValidatedSyncOutput,
    val engineUsed: SyncEngineType
)

class SyncCoordinator(
    private val context: Context,
    private val networkMonitor: NetworkMonitor,
    private val offlineModelRepository: OfflineModelRepository
) {
    private val onlineAiSyncEngine = OnlineAiSyncEngine(context)
    private val customServerSyncEngine = CustomServerSyncEngine(context)
    private val offlineVocalAligner = OfflineVocalAligner(context)

    suspend fun synchronize(
        audioUri: Uri,
        rawLyrics: String,
        spanishLyrics: String = "",
        granularity: SyncGranularity,
        settings: AppSettings,
        trimStartMs: Long = 0L,
        trimEndMs: Long = 0L,
        forceEngine: SyncEngineType? = null,
        onStatus: (String) -> Unit
    ): SyncExecutionResult {
        val isOnline = networkMonitor.isCurrentlyOnline()
        val hasOfflineVad = offlineModelRepository.isAcousticOfflineReady()
        val hasPhoneticPack = offlineModelRepository.isPhoneticPackInstalled()
        val hasCustomServer = settings.customAlignmentServerUrl.isNotBlank()

        val chosenEngine = forceEngine ?: when (settings.syncPreference) {
            SyncPreference.ONLINE_ONLY -> {
                if (!isOnline) {
                    throw IllegalStateException(
                        "Sin conexión a Internet y el modo está fijado en 'Solo Online'. Cambia a Automático/Offline en Ajustes o usa Tap-to-Sync manual."
                    )
                }
                if (hasCustomServer) SyncEngineType.CUSTOM_SERVER else SyncEngineType.ONLINE_AI_CLOUD
            }
            SyncPreference.OFFLINE_ONLY -> {
                if (!hasOfflineVad) {
                    throw IllegalStateException(
                        "No hay ningún modelo offline instalado. Descarga 'NEXA Vocal VAD v1' en Descargas Offline o usa la sincronización manual (Tap-to-Sync)."
                    )
                }
                SyncEngineType.OFFLINE_ACOUSTIC_VAD
            }
            SyncPreference.AUTO -> {
                when {
                    isOnline && hasCustomServer -> SyncEngineType.CUSTOM_SERVER
                    isOnline -> SyncEngineType.ONLINE_AI_CLOUD
                    hasOfflineVad -> SyncEngineType.OFFLINE_ACOUSTIC_VAD
                    else -> throw IllegalStateException(
                        "Sin Internet y sin modelo offline instalado. Descarga 'NEXA Vocal VAD v1' en Descargas Offline o sincroniza manualmente con Tap-to-Sync."
                    )
                }
            }
        }

        return when (chosenEngine) {
            SyncEngineType.CUSTOM_SERVER -> {
                val validated = customServerSyncEngine.alignWithCustomServer(
                    serverUrl = settings.customAlignmentServerUrl,
                    audioUri = audioUri,
                    rawLyrics = rawLyrics,
                    granularity = granularity,
                    trimStartMs = trimStartMs,
                    trimEndMs = trimEndMs,
                    onStatus = onStatus
                )
                SyncExecutionResult(validated, SyncEngineType.CUSTOM_SERVER)
            }
            SyncEngineType.ONLINE_AI_CLOUD -> {
                if (!isOnline) {
                    throw IllegalStateException("Se requiere conexión a Internet para la sincronización IA Online.")
                }
                try {
                    val validated = onlineAiSyncEngine.alignLyricsWithAudio(
                        audioUri = audioUri,
                        rawLyrics = rawLyrics,
                        spanishLyrics = spanishLyrics,
                        granularity = granularity,
                        trimStartMs = trimStartMs,
                        trimEndMs = trimEndMs,
                        onStatus = onStatus
                    )
                    SyncExecutionResult(validated, SyncEngineType.ONLINE_AI_CLOUD)
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (onlineErr: Exception) {
                    val canFallbackToVad = forceEngine == null &&
                        settings.syncPreference == SyncPreference.AUTO &&
                        hasOfflineVad
                    if (!canFallbackToVad) throw onlineErr

                    onStatus("IA online saturada; completando sincronización con motor acústico local...")
                    val offlineValidated = offlineVocalAligner.alignOffline(
                        audioUri = audioUri,
                        rawLyrics = rawLyrics,
                        usePhoneticWeights = hasPhoneticPack,
                        trimStartMs = trimStartMs,
                        trimEndMs = trimEndMs,
                        onStatus = onStatus
                    )
                    val note = com.example.domain.model.SyncDiagnostic(
                        severity = com.example.domain.model.DiagnosticSeverity.WARNING,
                        title = "Respaldo acústico local aplicado",
                        detail = "El servidor de IA online tardó o estuvo ocupado; NEXA17 sincronizó el audio localmente para que no pierdas el progreso."
                    )
                    SyncExecutionResult(
                        output = offlineValidated.copy(
                            diagnostics = listOf(note) + offlineValidated.diagnostics
                        ),
                        engineUsed = SyncEngineType.OFFLINE_ACOUSTIC_VAD
                    )
                }
            }
            SyncEngineType.OFFLINE_ACOUSTIC_VAD -> {
                if (!hasOfflineVad) {
                    throw IllegalStateException(
                        "Instala primero 'NEXA Vocal VAD v1' en la sección Descargas Offline para ejecutar sincronización local."
                    )
                }
                val validated = offlineVocalAligner.alignOffline(
                    audioUri = audioUri,
                    rawLyrics = rawLyrics,
                    usePhoneticWeights = hasPhoneticPack,
                    trimStartMs = trimStartMs,
                    trimEndMs = trimEndMs,
                    onStatus = onStatus
                )
                SyncExecutionResult(validated, SyncEngineType.OFFLINE_ACOUSTIC_VAD)
            }
            else -> throw IllegalStateException("Motor de sincronización no válido.")
        }
    }
}
