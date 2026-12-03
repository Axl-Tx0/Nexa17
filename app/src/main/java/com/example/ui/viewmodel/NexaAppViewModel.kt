package com.example.ui.viewmodel

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.NetworkMonitor
import com.example.data.local.NexaDatabase
import com.example.data.local.SettingsDataStore
import com.example.data.repository.OfflineModelRepository
import com.example.data.repository.ProjectRepository
import com.example.domain.model.AppSettings
import com.example.domain.model.AspectRatioFormat
import com.example.domain.model.ExportQuality
import com.example.domain.model.LyricPhrase
import com.example.domain.model.OfflineModelPack
import com.example.domain.model.SubtitlePreset
import com.example.domain.model.SubtitleStyle
import com.example.domain.model.SyncEngineType
import com.example.domain.model.SyncGranularity
import com.example.domain.model.VideoProject
import com.example.domain.model.WordTiming
import com.example.engine.render.ExportUiState
import com.example.engine.render.GallerySaver
import com.example.engine.render.VideoExportManager
import com.example.engine.sync.AudioTrackExtractor
import com.example.engine.sync.SubtitleFileCodec
import com.example.engine.sync.SyncCoordinator
import com.example.engine.sync.SyncValidator
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

private const val TAG = "NexaAppViewModel"

sealed interface SyncUiState {
    data object Idle : SyncUiState
    data class Running(val statusMessage: String) : SyncUiState
    data class Success(
        val engineUsed: SyncEngineType,
        val phraseCount: Int,
        val wordCount: Int
    ) : SyncUiState
    data class Error(val message: String) : SyncUiState
}

private val WHITESPACE_REGEX = Regex("\\s+")

class NexaAppViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val database = NexaDatabase.getInstance(appContext)
    private val projectRepository = ProjectRepository(database.projectDao())
    private val offlineModelRepository = OfflineModelRepository(appContext, database.offlineModelDao())
    private val settingsDataStore = SettingsDataStore(appContext)
    private val networkMonitor = NetworkMonitor(appContext)
    private val syncCoordinator = SyncCoordinator(appContext, networkMonitor, offlineModelRepository)
    private val videoExportManager = VideoExportManager(appContext)

    val projects: StateFlow<List<VideoProject>> = projectRepository.projects
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val offlineModels: StateFlow<List<OfflineModelPack>> = offlineModelRepository.models
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val settings: StateFlow<AppSettings> = settingsDataStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), AppSettings())

    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), networkMonitor.isCurrentlyOnline())

    val exportState: StateFlow<ExportUiState> = videoExportManager.exportState

    private val _activeProject = MutableStateFlow<VideoProject?>(null)
    val activeProject: StateFlow<VideoProject?> = _activeProject.asStateFlow()

    private val _syncState = MutableStateFlow<SyncUiState>(SyncUiState.Idle)
    val syncState: StateFlow<SyncUiState> = _syncState.asStateFlow()

    private val _isProbingMedia = MutableStateFlow(false)
    val isProbingMedia: StateFlow<Boolean> = _isProbingMedia.asStateFlow()

    private val _cacheSizeBytes = MutableStateFlow(0L)
    val cacheSizeBytes: StateFlow<Long> = _cacheSizeBytes.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val phraseUndoStack = ArrayDeque<List<LyricPhrase>>()
    private val phraseRedoStack = ArrayDeque<List<LyricPhrase>>()

    private val _canUndoSync = MutableStateFlow(false)
    val canUndoSync: StateFlow<Boolean> = _canUndoSync.asStateFlow()

    private val _canRedoSync = MutableStateFlow(false)
    val canRedoSync: StateFlow<Boolean> = _canRedoSync.asStateFlow()

    private var syncJob: Job? = null

    init {
        refreshCacheSize()
    }

    private fun clearSyncUndoHistory() {
        phraseUndoStack.clear()
        phraseRedoStack.clear()
        _canUndoSync.value = false
        _canRedoSync.value = false
    }

    private fun pushSyncUndoSnapshot(phrases: List<LyricPhrase>) {
        if (phraseUndoStack.size >= 25) {
            phraseUndoStack.removeFirst()
        }
        phraseUndoStack.addLast(phrases)
        phraseRedoStack.clear()
        _canUndoSync.value = phraseUndoStack.isNotEmpty()
        _canRedoSync.value = false
    }

    fun consumeSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(message: String) {
        _snackbarMessage.value = message
    }

    fun createProject(
        name: String,
        aspectRatio: AspectRatioFormat,
        preset: SubtitlePreset,
        quality: ExportQuality,
        onCreated: (VideoProject) -> Unit
    ) {
        viewModelScope.launch {
            val cleanName = name.trim().ifBlank { "Proyecto NEXA17" }
            val created = VideoProject(
                name = cleanName,
                aspectRatio = aspectRatio,
                exportQuality = quality,
                subtitleStyle = SubtitleStyle.forPreset(preset)
            )
            val saved = projectRepository.saveProject(created)
            _activeProject.value = saved
            clearSyncUndoHistory()
            _syncState.value = SyncUiState.Idle
            videoExportManager.resetState()
            onCreated(saved)
        }
    }

    fun openProject(projectId: String, onLoaded: (VideoProject) -> Unit = {}) {
        viewModelScope.launch {
            val loaded = projectRepository.getProject(projectId)
            if (loaded != null) {
                _activeProject.value = loaded
                clearSyncUndoHistory()
                _syncState.value = SyncUiState.Idle
                videoExportManager.resetState()
                onLoaded(loaded)
            } else {
                showMessage("No se encontró el proyecto seleccionado.")
            }
        }
    }

    fun duplicateProject(project: VideoProject) {
        viewModelScope.launch {
            projectRepository.duplicateProject(project)
            showMessage("Proyecto duplicado: ${project.name} (Copia)")
        }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            projectRepository.deleteProject(projectId)
            if (_activeProject.value?.id == projectId) {
                _activeProject.value = null
            }
            showMessage("Proyecto eliminado.")
        }
    }

    fun saveActiveProjectManually() {
        val current = _activeProject.value ?: return
        viewModelScope.launch {
            val saved = projectRepository.saveProject(current)
            _activeProject.value = saved
            showMessage("Proyecto guardado correctamente.")
        }
    }

    fun importVideoUri(uri: Uri) {
        viewModelScope.launch {
            _isProbingMedia.value = true
            try {
                val persistedUri = persistOrCopyMediaUri(uri, prefix = "video", fallbackExt = "mp4")
                val probe = AudioTrackExtractor.probeMedia(appContext, persistedUri)
                mutateActiveProject { project ->
                    project.copy(
                        videoUri = persistedUri.toString(),
                        videoDisplayName = probe.displayName,
                        videoDurationMs = probe.durationMs,
                        videoWidth = probe.width,
                        videoHeight = probe.height,
                        trimStartMs = 0L,
                        trimEndMs = 0L
                    )
                }
                showMessage("Video importado: ${probe.displayName}")
            } catch (e: Exception) {
                Log.e(TAG, "Error importing video", e)
                showMessage("Error al importar video: ${e.localizedMessage ?: "archivo no accesible"}")
            } finally {
                _isProbingMedia.value = false
            }
        }
    }

    fun importAudioUri(uri: Uri) {
        viewModelScope.launch {
            _isProbingMedia.value = true
            try {
                val persistedUri = persistOrCopyMediaUri(uri, prefix = "audio", fallbackExt = "m4a")
                val probe = AudioTrackExtractor.probeMedia(appContext, persistedUri)
                mutateActiveProject { project ->
                    project.copy(
                        useOriginalAudio = false,
                        audioUri = persistedUri.toString(),
                        audioDisplayName = probe.displayName,
                        audioDurationMs = probe.durationMs,
                        trimStartMs = 0L,
                        trimEndMs = 0L
                    )
                }
                showMessage("Audio importado: ${probe.displayName}")
            } catch (e: Exception) {
                Log.e(TAG, "Error importing audio", e)
                showMessage("Error al importar audio: ${e.localizedMessage ?: "archivo no accesible"}")
            } finally {
                _isProbingMedia.value = false
            }
        }
    }

    fun setUseOriginalAudio(useOriginal: Boolean) {
        mutateActiveProject { project ->
            val effectiveOriginal = if (project.videoUri == null) false else useOriginal
            project.copy(useOriginalAudio = effectiveOriginal)
        }
    }

    fun clearVideo() {
        mutateActiveProject { project ->
            project.copy(
                videoUri = null,
                videoDisplayName = null,
                videoDurationMs = 0L,
                videoWidth = 0,
                videoHeight = 0,
                useOriginalAudio = false
            )
        }
        showMessage("Video removido. Puedes continuar solo con audio.")
    }

    fun clearAudio() {
        mutateActiveProject { project ->
            project.copy(
                audioUri = null,
                audioDisplayName = null,
                audioDurationMs = 0L,
                useOriginalAudio = project.videoUri != null
            )
        }
        showMessage("Audio externo removido.")
    }

    fun importBackgroundImageUri(uri: Uri) {
        viewModelScope.launch {
            _isProbingMedia.value = true
            try {
                val persistedUri = persistOrCopyMediaUri(uri, prefix = "bg_img", fallbackExt = "jpg")
                val probe = AudioTrackExtractor.probeMedia(appContext, persistedUri)
                mutateActiveProject { project ->
                    project.copy(
                        backgroundImageUri = persistedUri.toString(),
                        backgroundImageDisplayName = probe.displayName
                    )
                }
                showMessage("Imagen de fondo agregada: ${probe.displayName}")
            } catch (e: Exception) {
                Log.e(TAG, "Error importing background image", e)
                showMessage("Error al importar imagen: ${e.localizedMessage ?: "archivo no accesible"}")
            } finally {
                _isProbingMedia.value = false
            }
        }
    }

    fun clearBackgroundImage() {
        mutateActiveProject { project ->
            project.copy(
                backgroundImageUri = null,
                backgroundImageDisplayName = null
            )
        }
        showMessage("Imagen de fondo removida.")
    }

    fun updateProjectName(name: String) {
        mutateActiveProject { it.copy(name = name) }
    }

    private val _isTranslating = MutableStateFlow(false)
    val isTranslating: StateFlow<Boolean> = _isTranslating.asStateFlow()

    private val translationModel by lazy {
        Firebase.ai.generativeModel("gemini-3.8-flash")
    }

    fun updateTrimRange(startMs: Long, endMs: Long) {
        mutateActiveProject { project ->
            val maxDur = project.rawDurationMs
            val safeStart = if (maxDur > 0L) startMs.coerceIn(0L, (maxDur - 500L).coerceAtLeast(0L)) else startMs.coerceAtLeast(0L)
            val safeEnd = if (maxDur > 0L) endMs.coerceIn((safeStart + 500L).coerceAtMost(maxDur), maxDur) else endMs
            project.copy(trimStartMs = safeStart, trimEndMs = safeEnd)
        }
    }

    fun resetTrimRange() {
        mutateActiveProject { it.copy(trimStartMs = 0L, trimEndMs = 0L) }
        showMessage("Recorte restablecido a duración completa.")
    }

    fun updateRawLyrics(lyrics: String) {
        mutateActiveProject { it.copy(rawLyrics = lyrics) }
    }

    fun updateSpanishLyrics(spanish: String) {
        mutateActiveProject { project ->
            val updatedPhrases = attachSpanishTranslations(project.phrases, spanish)
            project.copy(
                spanishLyrics = spanish,
                phrases = updatedPhrases
            )
        }
    }

    fun translateLyricsToSpanishWithAi() {
        val project = _activeProject.value ?: return
        val sourceLines = project.rawLyrics.lines().map { it.trim() }.filter { it.isNotBlank() }
        if (sourceLines.isEmpty()) {
            showMessage("Escribe o pega primero la letra original.")
            return
        }
        if (!networkMonitor.isCurrentlyOnline()) {
            showMessage("Se requiere Internet para traducir con IA. Puedes escribir o pegar la letra en español manualmente.")
            return
        }
        if (_isTranslating.value) return

        viewModelScope.launch {
            _isTranslating.value = true
            try {
                val prompt = buildString {
                    appendLine("Traduce al español natural y poético cada línea de esta canción.")
                    appendLine("IMPORTANTE: Devuelve EXACTAMENTE ${sourceLines.size} líneas, una por línea, en el mismo orden, sin numeración, sin comillas y sin explicaciones.")
                    appendLine()
                    sourceLines.forEach { appendLine(it) }
                }
                val translated = kotlinx.coroutines.withTimeout(30_000L) {
                    translationModel.generateContent(prompt).text
                }?.trim().orEmpty()
                if (translated.isBlank()) {
                    showMessage("No se recibió traducción. Inténtalo de nuevo.")
                } else {
                    updateSpanishLyrics(translated)
                    showMessage("Letra traducida al español correctamente.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Translation failed", e)
                showMessage("Error al traducir: ${e.localizedMessage ?: "verifica tu conexión."}")
            } finally {
                _isTranslating.value = false
            }
        }
    }

    fun updateSyncGranularity(granularity: SyncGranularity) {
        mutateActiveProject { it.copy(syncGranularity = granularity) }
    }

    fun updateSubtitleStyle(transform: (SubtitleStyle) -> SubtitleStyle) {
        mutateActiveProject { it.copy(subtitleStyle = transform(it.subtitleStyle)) }
    }

    fun applySubtitlePreset(preset: SubtitlePreset) {
        mutateActiveProject { project ->
            val currentShowEs = project.subtitleStyle.showSpanishSubtitle
            val currentEsColor = project.subtitleStyle.spanishColorArgb
            project.copy(
                subtitleStyle = SubtitleStyle.forPreset(preset).copy(
                    showSpanishSubtitle = currentShowEs,
                    spanishColorArgb = currentEsColor
                )
            )
        }
    }

    fun updateAspectRatio(format: AspectRatioFormat) {
        mutateActiveProject { it.copy(aspectRatio = format) }
    }

    fun updateExportQuality(quality: ExportQuality) {
        mutateActiveProject { it.copy(exportQuality = quality) }
    }

    fun runIntelligentSync(forceEngine: SyncEngineType? = null) {
        val project = _activeProject.value ?: return
        val audioUriString = project.effectiveAudioUri
        if (audioUriString.isNullOrBlank()) {
            _syncState.value = SyncUiState.Error("Primero importa un video MP4 o una canción MP3/WAV/M4A.")
            return
        }
        val primaryLyricsForSync = project.rawLyrics.ifBlank { project.spanishLyrics }
        val secondarySpanishForSync = if (project.rawLyrics.isBlank()) "" else project.spanishLyrics
        if (primaryLyricsForSync.isBlank()) {
            _syncState.value = SyncUiState.Error("Pega la letra completa de la canción antes de sincronizar.")
            return
        }

        syncJob?.cancel()
        syncJob = viewModelScope.launch {
            _syncState.value = SyncUiState.Running("Preparando motor de sincronización vocal...")
            try {
                // If user explicitly requests Offline VAD and the lightweight local DSP profile isn't installed yet, install it cleanly
                if (forceEngine == SyncEngineType.OFFLINE_ACOUSTIC_VAD && !offlineModelRepository.isAcousticOfflineReady()) {
                    _syncState.value = SyncUiState.Running("Instalando perfil acústico local NEXA VAD v1...")
                    offlineModelRepository.startDownload(OfflineModelRepository.MODEL_ID_VAD_ACOUSTIC)
                    var waited = 0
                    while (!offlineModelRepository.isAcousticOfflineReady() && waited < 40) {
                        kotlinx.coroutines.delay(150L)
                        waited++
                    }
                }

                val trimStart = if (project.isTrimmed) project.resolvedTrimStartMs else 0L
                val trimEnd = if (project.isTrimmed) project.resolvedTrimEndMs else 0L

                val result = syncCoordinator.synchronize(
                    audioUri = Uri.parse(audioUriString),
                    rawLyrics = primaryLyricsForSync,
                    spanishLyrics = secondarySpanishForSync,
                    granularity = project.syncGranularity,
                    settings = settings.value,
                    trimStartMs = trimStart,
                    trimEndMs = trimEnd,
                    forceEngine = forceEngine,
                    onStatus = { status ->
                        _syncState.value = SyncUiState.Running(status)
                    }
                )
                val phrasesWithSpanish = attachSpanishTranslations(
                    phrases = result.output.phrases,
                    spanishLyrics = secondarySpanishForSync,
                    preserveExistingAiTranslation = result.engineUsed == SyncEngineType.ONLINE_AI_CLOUD
                )
                _activeProject.value?.phrases?.takeIf { it.isNotEmpty() }?.let { prev ->
                    pushSyncUndoSnapshot(prev)
                }
                mutateActiveProject { current ->
                    current.copy(
                        phrases = phrasesWithSpanish,
                        syncDiagnostics = result.output.diagnostics,
                        syncEngineUsed = result.engineUsed
                    )
                }
                val totalWords = phrasesWithSpanish.sumOf { it.words.size }
                _syncState.value = SyncUiState.Success(
                    engineUsed = result.engineUsed,
                    phraseCount = phrasesWithSpanish.size,
                    wordCount = totalWords
                )
            } catch (e: CancellationException) {
                _syncState.value = SyncUiState.Idle
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Synchronization failed", e)
                _syncState.value = SyncUiState.Error(
                    e.localizedMessage ?: "Ocurrió un error al sincronizar la letra."
                )
            }
        }
    }

    private fun attachSpanishTranslations(
        phrases: List<LyricPhrase>,
        spanishLyrics: String,
        preserveExistingAiTranslation: Boolean = false
    ): List<LyricPhrase> {
        val spanishLines = spanishLyrics.lines().map { it.trim() }.filter { it.isNotBlank() }
        if (spanishLines.isEmpty() && !preserveExistingAiTranslation) {
            return phrases.map { it.copy(translationText = null, translationWords = emptyList()) }
        }
        if (phrases.isEmpty()) return phrases

        val mappedSpanish: List<String?> = when {
            spanishLines.isEmpty() -> List(phrases.size) { null }
            spanishLines.size == phrases.size -> spanishLines
            spanishLines.size > phrases.size -> {
                // Distribute excess Spanish lines proportionally so no Spanish line is dropped
                List(phrases.size) { pIdx ->
                    val from = (pIdx * spanishLines.size) / phrases.size
                    val to = (((pIdx + 1) * spanishLines.size) / phrases.size).coerceAtLeast(from + 1).coerceAtMost(spanishLines.size)
                    spanishLines.subList(from, to).joinToString(" ")
                }
            }
            else -> {
                // Fewer Spanish lines than English phrases: map proportionally across all phrases
                List(phrases.size) { pIdx ->
                    val sIdx = ((pIdx.toFloat() / phrases.size.toFloat()) * spanishLines.size).toInt()
                        .coerceIn(0, spanishLines.lastIndex)
                    spanishLines[sIdx]
                }
            }
        }

        return phrases.mapIndexed { idx, phrase ->
            val aiText = phrase.translationText?.trim()?.takeIf { preserveExistingAiTranslation && it.isNotBlank() }
            val resolvedText = aiText ?: mappedSpanish.getOrNull(idx)
            if (resolvedText.isNullOrBlank()) {
                phrase.copy(translationText = null, translationWords = emptyList())
            } else {
                val resolvedWords = if (aiText != null && phrase.translationWords.isNotEmpty()) {
                    phrase.translationWords
                } else {
                    buildSyllableWeightedWords(
                        text = resolvedText,
                        startMs = phrase.startMs,
                        endMs = phrase.endMs,
                        confidence = phrase.confidence
                    )
                }
                phrase.copy(
                    translationText = resolvedText,
                    translationWords = resolvedWords
                )
            }
        }
    }

    private fun buildSyllableWeightedWords(
        text: String,
        startMs: Long,
        endMs: Long,
        confidence: Float
    ): List<WordTiming> {
        val tokens = text.split(WHITESPACE_REGEX).filter { it.isNotBlank() }
        if (tokens.isEmpty()) return emptyList()
        val weights = tokens.map { word ->
            word.lowercase().count { it in "aeiouáéíóúü" }.coerceAtLeast(1).toFloat()
        }
        val totalWeight = weights.sum().coerceAtLeast(1f)
        val spanMs = (endMs - startMs).coerceAtLeast(tokens.size * 50L)
        var acc = 0f
        return tokens.mapIndexed { idx, token ->
            val ws = startMs + ((acc / totalWeight) * spanMs).toLong()
            acc += weights[idx]
            val we = if (idx == tokens.lastIndex) {
                endMs.coerceAtLeast(ws + 45L)
            } else {
                (startMs + ((acc / totalWeight) * spanMs).toLong()).coerceAtLeast(ws + 45L)
            }
            WordTiming(text = token, startMs = ws, endMs = we, confidence = confidence)
        }
    }

    fun cancelSync() {
        syncJob?.cancel()
        syncJob = null
        _syncState.value = SyncUiState.Idle
    }

    fun resetSyncBanner() {
        _syncState.value = SyncUiState.Idle
    }

    fun clearSynchronization() {
        syncJob?.cancel()
        syncJob = null
        _activeProject.value?.phrases?.takeIf { it.isNotEmpty() }?.let { prev ->
            pushSyncUndoSnapshot(prev)
        }
        mutateActiveProject { current ->
            current.copy(
                phrases = emptyList(),
                syncDiagnostics = emptyList(),
                syncEngineUsed = SyncEngineType.NONE
            )
        }
        _syncState.value = SyncUiState.Idle
        showMessage("Sincronización eliminada. Puedes deshacer si lo necesitas.")
    }

    fun shiftAllPhrasesTiming(deltaMs: Long) {
        val project = _activeProject.value ?: return
        if (project.phrases.isEmpty() || deltaMs == 0L) return
        pushSyncUndoSnapshot(project.phrases)
        val shifted = SyncValidator.shiftAllPhrases(
            phrases = project.phrases,
            deltaMs = deltaMs,
            audioDurationMs = project.effectiveDurationMs
        )
        val validated = SyncValidator.validateAndClean(
            rawPhrases = shifted,
            rawLyrics = project.rawLyrics.ifBlank { project.spanishLyrics },
            audioDurationMs = project.effectiveDurationMs
        )
        mutateActiveProject { current ->
            current.copy(
                phrases = validated.phrases,
                syncDiagnostics = validated.diagnostics,
                syncEngineUsed = if (current.syncEngineUsed == SyncEngineType.NONE) {
                    SyncEngineType.MANUAL
                } else {
                    current.syncEngineUsed
                }
            )
        }
        val sign = if (deltaMs > 0L) "+" else ""
        showMessage("Sincronización desplazada ${sign}${deltaMs} ms en ${validated.phrases.size} frases.")
    }

    fun undoSyncChange() {
        val project = _activeProject.value ?: return
        if (phraseUndoStack.isEmpty()) return
        val previous = phraseUndoStack.removeLast()
        if (phraseRedoStack.size >= 25) phraseRedoStack.removeFirst()
        phraseRedoStack.addLast(project.phrases)
        _canUndoSync.value = phraseUndoStack.isNotEmpty()
        _canRedoSync.value = phraseRedoStack.isNotEmpty()

        val validated = if (previous.isEmpty()) {
            null
        } else {
            SyncValidator.validateAndClean(
                rawPhrases = previous,
                rawLyrics = project.rawLyrics.ifBlank { project.spanishLyrics },
                audioDurationMs = project.effectiveDurationMs
            )
        }
        mutateActiveProject { current ->
            current.copy(
                phrases = validated?.phrases ?: emptyList(),
                syncDiagnostics = validated?.diagnostics ?: emptyList(),
                syncEngineUsed = if (previous.isEmpty()) SyncEngineType.NONE else current.syncEngineUsed
            )
        }
        showMessage("Cambio deshecho.")
    }

    fun redoSyncChange() {
        val project = _activeProject.value ?: return
        if (phraseRedoStack.isEmpty()) return
        val restored = phraseRedoStack.removeLast()
        if (phraseUndoStack.size >= 25) phraseUndoStack.removeFirst()
        phraseUndoStack.addLast(project.phrases)
        _canUndoSync.value = phraseUndoStack.isNotEmpty()
        _canRedoSync.value = phraseRedoStack.isNotEmpty()

        val validated = if (restored.isEmpty()) {
            null
        } else {
            SyncValidator.validateAndClean(
                rawPhrases = restored,
                rawLyrics = project.rawLyrics.ifBlank { project.spanishLyrics },
                audioDurationMs = project.effectiveDurationMs
            )
        }
        mutateActiveProject { current ->
            current.copy(
                phrases = validated?.phrases ?: emptyList(),
                syncDiagnostics = validated?.diagnostics ?: emptyList(),
                syncEngineUsed = if (restored.isEmpty()) SyncEngineType.NONE else {
                    if (current.syncEngineUsed == SyncEngineType.NONE) SyncEngineType.MANUAL else current.syncEngineUsed
                }
            )
        }
        showMessage("Cambio rehecho.")
    }

    fun updatePhraseTiming(phraseIndex: Int, newStartMs: Long, newEndMs: Long) {
        val project = _activeProject.value ?: return
        if (phraseIndex !in project.phrases.indices) return
        pushSyncUndoSnapshot(project.phrases)

        val clampedStart = newStartMs.coerceAtLeast(0L)
        val clampedEnd = newEndMs.coerceAtLeast(clampedStart + 120L)
        val target = project.phrases[phraseIndex]
        val oldStart = target.startMs
        val oldSpan = (target.endMs - target.startMs).coerceAtLeast(1L)
        val newSpan = (clampedEnd - clampedStart).coerceAtLeast(1L)

        val updatedWords = target.words.map { word ->
            val relStart = ((word.startMs - oldStart).toFloat() / oldSpan.toFloat()).coerceIn(0f, 1f)
            val relEnd = ((word.endMs - oldStart).toFloat() / oldSpan.toFloat()).coerceIn(relStart, 1f)
            val wStart = clampedStart + (relStart * newSpan).toLong()
            val wEnd = (clampedStart + (relEnd * newSpan).toLong()).coerceAtLeast(wStart + 40L)
            word.copy(startMs = wStart, endMs = wEnd)
        }

        val updatedTranslationWords = target.translationWords.map { word ->
            val relStart = ((word.startMs - oldStart).toFloat() / oldSpan.toFloat()).coerceIn(0f, 1f)
            val relEnd = ((word.endMs - oldStart).toFloat() / oldSpan.toFloat()).coerceIn(relStart, 1f)
            val wStart = clampedStart + (relStart * newSpan).toLong()
            val wEnd = (clampedStart + (relEnd * newSpan).toLong()).coerceAtLeast(wStart + 40L)
            word.copy(startMs = wStart, endMs = wEnd)
        }

        val updatedPhrases = project.phrases.toMutableList().apply {
            this[phraseIndex] = target.copy(
                startMs = clampedStart,
                endMs = clampedEnd,
                words = updatedWords,
                translationWords = updatedTranslationWords,
                confidence = 1f,
                warning = null
            )
        }

        val validated = SyncValidator.validateAndClean(
            rawPhrases = updatedPhrases,
            rawLyrics = project.rawLyrics,
            audioDurationMs = project.effectiveDurationMs
        )
        mutateActiveProject { current ->
            current.copy(
                phrases = validated.phrases,
                syncDiagnostics = validated.diagnostics,
                syncEngineUsed = if (current.syncEngineUsed == SyncEngineType.NONE) {
                    SyncEngineType.MANUAL
                } else {
                    current.syncEngineUsed
                }
            )
        }
    }

    fun updateWordTiming(phraseIndex: Int, wordIndex: Int, newStartMs: Long, newEndMs: Long) {
        val project = _activeProject.value ?: return
        if (phraseIndex !in project.phrases.indices) return
        val phrase = project.phrases[phraseIndex]
        if (wordIndex !in phrase.words.indices) return
        pushSyncUndoSnapshot(project.phrases)

        val safeStart = newStartMs.coerceAtLeast(0L)
        val safeEnd = newEndMs.coerceAtLeast(safeStart + 50L)

        val updatedWords = phrase.words.toMutableList().apply {
            this[wordIndex] = this[wordIndex].copy(
                startMs = safeStart,
                endMs = safeEnd,
                confidence = 1f
            )
        }
        val phraseStart = minOf(phrase.startMs, updatedWords.minOf { it.startMs })
        val phraseEnd = maxOf(phrase.endMs, updatedWords.maxOf { it.endMs })

        val updatedPhrases = project.phrases.toMutableList().apply {
            this[phraseIndex] = phrase.copy(
                startMs = phraseStart,
                endMs = phraseEnd,
                words = updatedWords
            )
        }

        val validated = SyncValidator.validateAndClean(
            rawPhrases = updatedPhrases,
            rawLyrics = project.rawLyrics.ifBlank { project.spanishLyrics },
            audioDurationMs = project.effectiveDurationMs
        )
        mutateActiveProject { current ->
            current.copy(
                phrases = validated.phrases,
                syncDiagnostics = validated.diagnostics,
                syncEngineUsed = if (current.syncEngineUsed == SyncEngineType.NONE) {
                    SyncEngineType.MANUAL
                } else {
                    current.syncEngineUsed
                }
            )
        }
    }

    fun updateTranslationWordTiming(phraseIndex: Int, wordIndex: Int, newStartMs: Long, newEndMs: Long) {
        val project = _activeProject.value ?: return
        if (phraseIndex !in project.phrases.indices) return
        val phrase = project.phrases[phraseIndex]
        if (wordIndex !in phrase.translationWords.indices) return
        pushSyncUndoSnapshot(project.phrases)

        val safeStart = newStartMs.coerceIn(phrase.startMs, (phrase.endMs - 50L).coerceAtLeast(phrase.startMs))
        val safeEnd = newEndMs.coerceIn((safeStart + 50L).coerceAtMost(phrase.endMs), phrase.endMs)

        val updatedEsWords = phrase.translationWords.toMutableList().apply {
            this[wordIndex] = this[wordIndex].copy(
                startMs = safeStart,
                endMs = safeEnd,
                confidence = 1f
            )
        }

        val updatedPhrases = project.phrases.toMutableList().apply {
            this[phraseIndex] = phrase.copy(translationWords = updatedEsWords)
        }

        val validated = SyncValidator.validateAndClean(
            rawPhrases = updatedPhrases,
            rawLyrics = project.rawLyrics.ifBlank { project.spanishLyrics },
            audioDurationMs = project.effectiveDurationMs
        )
        mutateActiveProject { current ->
            current.copy(
                phrases = validated.phrases,
                syncDiagnostics = validated.diagnostics
            )
        }
    }

    fun applyManualTapSyncedPhrases(capturedPhrases: List<LyricPhrase>) {
        val project = _activeProject.value ?: return
        if (project.phrases.isNotEmpty()) {
            pushSyncUndoSnapshot(project.phrases)
        }
        val hasPrimaryLyrics = project.rawLyrics.isNotBlank()
        val effectivePrimaryLyrics = project.rawLyrics.ifBlank { project.spanishLyrics }
        val validated = SyncValidator.validateAndClean(
            rawPhrases = capturedPhrases,
            rawLyrics = effectivePrimaryLyrics,
            audioDurationMs = project.effectiveDurationMs
        )
        val finalPhrases = if (hasPrimaryLyrics && project.spanishLyrics.isNotBlank()) {
            attachSpanishTranslations(
                phrases = validated.phrases,
                spanishLyrics = project.spanishLyrics,
                preserveExistingAiTranslation = true
            )
        } else {
            validated.phrases.map { it.copy(translationText = null, translationWords = emptyList()) }
        }
        mutateActiveProject { current ->
            current.copy(
                phrases = finalPhrases,
                syncDiagnostics = validated.diagnostics,
                syncEngineUsed = SyncEngineType.MANUAL
            )
        }
        _syncState.value = SyncUiState.Success(
            engineUsed = SyncEngineType.MANUAL,
            phraseCount = finalPhrases.size,
            wordCount = finalPhrases.sumOf { it.words.size }
        )
        showMessage("Sincronización manual guardada (${finalPhrases.size} frases).")
    }

    fun startExport() {
        val project = _activeProject.value ?: return
        videoExportManager.startExport(project) { exportedPath ->
            mutateActiveProject { it.copy(lastExportPath = exportedPath) }
        }
    }

    fun cancelExport() {
        videoExportManager.cancelExport()
    }

    fun resetExportState() {
        videoExportManager.resetState()
    }

    fun saveExportToGallery() {
        val state = exportState.value
        if (state !is ExportUiState.Completed) return
        val projectName = _activeProject.value?.name ?: "NEXA17_Video"
        viewModelScope.launch {
            val result = GallerySaver.saveMp4ToGallery(
                context = appContext,
                sourceFile = File(state.outputFilePath),
                displayName = "${projectName}_${state.height}p"
            )
            result.onSuccess { uriStr ->
                videoExportManager.markSavedToGallery(uriStr)
                showMessage("Video guardado en Galería (Movies/NEXA17).")
            }.onFailure { err ->
                showMessage("No se pudo guardar en Galería: ${err.localizedMessage ?: "error desconocido"}")
            }
        }
    }

    fun buildShareIntent(filePath: String): Intent? {
        val file = File(filePath)
        if (!file.exists()) {
            showMessage("El archivo exportado no se encuentra en el dispositivo.")
            return null
        }
        return runCatching { GallerySaver.createShareIntent(appContext, file) }.getOrNull()
    }

    fun exportSubtitlesToDownloads(format: String) {
        val project = _activeProject.value ?: return
        if (project.phrases.isEmpty()) {
            showMessage("Sincroniza primero las frases antes de exportar subtítulos.")
            return
        }
        val isSrt = format.equals("srt", ignoreCase = true)
        val ext = if (isSrt) "srt" else "lrc"
        val includeEs = project.subtitleStyle.showSpanishSubtitle
        val content = if (isSrt) {
            SubtitleFileCodec.exportToSrt(project.phrases, includeSpanish = includeEs)
        } else {
            SubtitleFileCodec.exportToLrc(project.phrases, includeSpanish = includeEs)
        }
        val safeName = project.name.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(28).ifBlank { "NEXA17" }
        val fileName = "${safeName}_subtitles.$ext"
        viewModelScope.launch {
            val result = GallerySaver.saveTextFileToDownloads(
                context = appContext,
                content = content,
                fileName = fileName,
                mimeType = if (isSrt) "application/x-subrip" else "text/plain"
            )
            result.onSuccess { savedLocation ->
                showMessage("Subtítulos .$ext guardados en $savedLocation")
            }.onFailure { err ->
                showMessage("No se pudo guardar .$ext: ${err.localizedMessage ?: "error desconocido"}")
            }
        }
    }

    fun buildSubtitleShareIntent(format: String): Intent? {
        val project = _activeProject.value ?: return null
        if (project.phrases.isEmpty()) {
            showMessage("Sincroniza primero las frases antes de compartir subtítulos.")
            return null
        }
        val isSrt = format.equals("srt", ignoreCase = true)
        val ext = if (isSrt) "srt" else "lrc"
        val includeEs = project.subtitleStyle.showSpanishSubtitle
        val content = if (isSrt) {
            SubtitleFileCodec.exportToSrt(project.phrases, includeSpanish = includeEs)
        } else {
            SubtitleFileCodec.exportToLrc(project.phrases, includeSpanish = includeEs)
        }
        val safeName = project.name.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(28).ifBlank { "NEXA17" }
        val tempExportsDir = File(appContext.cacheDir, "exports").apply { if (!exists()) mkdirs() }
        val tempFile = File(tempExportsDir, "${safeName}_subtitles.$ext")
        return runCatching {
            tempFile.writeText(content, Charsets.UTF_8)
            GallerySaver.createFileShareIntent(
                context = appContext,
                file = tempFile,
                mimeType = "text/plain",
                chooserTitle = "Compartir subtítulos .${ext.uppercase()} (NEXA17)"
            )
        }.onFailure { err ->
            Log.e(TAG, "Failed to build subtitle share intent", err)
            showMessage("No se pudo compartir .$ext: ${err.localizedMessage ?: "error"}")
        }.getOrNull()
    }

    fun toggleFavoriteStyle(styleId: String) {
        viewModelScope.launch {
            settingsDataStore.updateSettings { current ->
                val updated = if (styleId in current.favoriteStyleIds) {
                    current.favoriteStyleIds.filterNot { it == styleId }
                } else {
                    listOf(styleId) + current.favoriteStyleIds
                }
                current.copy(favoriteStyleIds = updated)
            }
        }
    }

    fun recordRecentStyle(styleId: String) {
        viewModelScope.launch {
            settingsDataStore.updateSettings { current ->
                val updated = (listOf(styleId) + current.recentStyleIds.filterNot { it == styleId }).take(20)
                current.copy(recentStyleIds = updated)
            }
        }
    }

    fun downloadOfflineModel(modelId: String) {
        offlineModelRepository.startDownload(modelId)
    }

    fun cancelOfflineModelDownload(modelId: String) {
        offlineModelRepository.cancelDownload(modelId)
    }

    fun deleteOfflineModel(modelId: String) {
        viewModelScope.launch {
            offlineModelRepository.deleteModel(modelId)
            showMessage("Recurso offline eliminado.")
        }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch {
            settingsDataStore.updateSettings(transform)
        }
    }

    fun refreshCacheSize() {
        viewModelScope.launch(Dispatchers.IO) {
            val exportsDir = File(appContext.filesDir, "exports")
            val size = calculateDirectorySize(appContext.cacheDir) + calculateDirectorySize(exportsDir)
            _cacheSizeBytes.value = size
        }
    }

    fun clearCache() {
        viewModelScope.launch(Dispatchers.IO) {
            appContext.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
            val exportsDir = File(appContext.filesDir, "exports")
            val activeExportPath = (exportState.value as? ExportUiState.Completed)?.outputFilePath
            val deletedExports = VideoExportManager.pruneOldExports(
                exportsDir = exportsDir,
                keepMaxFiles = 1,
                excludeFile = activeExportPath?.let { File(it) }
            )
            _cacheSizeBytes.value = calculateDirectorySize(appContext.cacheDir) + calculateDirectorySize(exportsDir)
            withContext(Dispatchers.Main) {
                val extra = if (deletedExports > 0) " y $deletedExports MP4 antiguo(s) eliminados" else ""
                showMessage("Caché temporal limpiada$extra.")
            }
        }
    }

    private fun mutateActiveProject(transform: (VideoProject) -> VideoProject) {
        val current = _activeProject.value ?: return
        val updated = transform(current).copy(updatedAt = System.currentTimeMillis())
        _activeProject.value = updated
        if (settings.value.autoSaveEnabled) {
            viewModelScope.launch {
                projectRepository.saveProject(updated)
            }
        }
    }

    /**
     * Takes persistable URI permission when granted by SAF OpenDocument, or falls back to
     * copying the media into app-private storage (important for Android Photo Picker URIs
     * whose temporary grants expire across app restarts).
     */
    private suspend fun persistOrCopyMediaUri(
        uri: Uri,
        prefix: String,
        fallbackExt: String
    ): Uri = withContext(Dispatchers.IO) {
        val persisted = runCatching {
            appContext.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
            true
        }.getOrDefault(false)

        if (persisted) return@withContext uri

        // Copy to app-private imported_media directory so saved projects remain valid offline forever
        val mediaDir = File(appContext.filesDir, "imported_media").apply { if (!exists()) mkdirs() }
        val ext = AudioTrackExtractor.probeMedia(appContext, uri).displayName
            .substringAfterLast('.', fallbackExt)
            .lowercase()
            .take(5)
            .ifBlank { fallbackExt }
        val targetFile = File(mediaDir, "${prefix}_${System.currentTimeMillis()}.$ext")
        appContext.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(targetFile).use { output ->
                input.copyTo(output)
            }
        } ?: throw IllegalStateException("No se pudo acceder al archivo seleccionado.")

        Uri.fromFile(targetFile)
    }

    private fun calculateDirectorySize(dir: File): Long {
        if (!dir.exists()) return 0L
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }
}

class NexaViewModelFactory(private val application: Application) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(NexaAppViewModel::class.java)) {
            return NexaAppViewModel(application) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
