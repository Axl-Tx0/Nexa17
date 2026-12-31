package com.example.ui.viewmodel

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.core.ApkReleaseUploader
import com.example.core.ApkUploadUiState
import com.example.core.AppUpdateChecker
import com.example.core.AppUpdateState
import com.example.core.GeminiResilience
import com.example.core.NetworkMonitor
import com.example.core.ProjectAutoNamer
import com.example.core.RecoverableAiPayloadException
import com.example.data.local.NexaDatabase
import com.example.data.local.SettingsDataStore
import com.example.data.repository.OfflineModelRepository
import com.example.data.repository.ProjectCloudRepository
import com.example.data.repository.ProjectRepository
import com.example.domain.model.AppSettings
import com.example.domain.model.AspectRatioFormat
import com.example.domain.model.CustomSubtitlePreset
import com.example.domain.model.ExportQuality
import com.example.domain.model.LyricPhrase
import com.example.domain.model.OfflineModelPack
import com.example.domain.model.SubtitlePreset
import com.example.domain.model.SubtitleStyle
import com.example.domain.model.SyncEngineType
import com.example.domain.model.SyncGranularity
import com.example.domain.model.VideoFitMode
import com.example.domain.model.VideoProject
import com.example.domain.model.WordTiming
import com.example.domain.model.dimensionsFor
import com.example.engine.render.ExportUiState
import com.example.engine.render.GallerySaver
import com.example.engine.render.VideoExportManager
import com.example.engine.sync.AudioTrackExtractor
import com.example.engine.sync.AudioWaveformExtractor
import com.example.engine.sync.OnlineLyricCandidate
import com.example.engine.sync.OnlineLyricsFinder
import com.example.engine.sync.SubtitleFileCodec
import com.example.engine.sync.SyncCoordinator
import com.example.engine.sync.SyncValidator
import com.example.engine.sync.TranscriptStitcher
import com.example.engine.sync.TranslationJsonCodec
import com.example.ui.components.NexaOnboardingSteps
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

private const val TAG = "NexaAppViewModel"
private val LRC_TAG_STRIP_REGEX = Regex("\\[\\d{1,2}:\\d{2}(?:[.:]\\d{1,3})?]")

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

sealed interface LyricsSearchUiState {
    data object Idle : LyricsSearchUiState
    data object Searching : LyricsSearchUiState
    data class Results(val query: String, val items: List<OnlineLyricCandidate>) : LyricsSearchUiState
    data class Error(val message: String) : LyricsSearchUiState
}

private val WHITESPACE_REGEX = Regex("\\s+")

class NexaAppViewModel(
    application: Application,
    private val ownerUid: String = ""
) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val database = NexaDatabase.getInstance(appContext)
    private val projectRepository = ProjectRepository(database.projectDao(), ownerUid)
    private val projectCloudRepository = ProjectCloudRepository(appContext)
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

    private val _isSavingToGallery = MutableStateFlow(false)
    val isSavingToGallery: StateFlow<Boolean> = _isSavingToGallery.asStateFlow()

    private val _appUpdateState = MutableStateFlow<AppUpdateState>(AppUpdateState.Idle)
    val appUpdateState: StateFlow<AppUpdateState> = _appUpdateState.asStateFlow()

    private val _waveformPeaks = MutableStateFlow<List<Float>>(emptyList())
    val waveformPeaks: StateFlow<List<Float>> = _waveformPeaks.asStateFlow()

    private val _cloudBackedProjectIds = MutableStateFlow<Set<String>>(emptySet())
    val cloudBackedProjectIds: StateFlow<Set<String>> = _cloudBackedProjectIds.asStateFlow()

    private val _isTranscribingAudio = MutableStateFlow(false)
    val isTranscribingAudio: StateFlow<Boolean> = _isTranscribingAudio.asStateFlow()

    private val _transcriptionStatus = MutableStateFlow<String?>(null)
    val transcriptionStatus: StateFlow<String?> = _transcriptionStatus.asStateFlow()

    private val _translationStatus = MutableStateFlow<String?>(null)
    val translationStatus: StateFlow<String?> = _translationStatus.asStateFlow()

    private val _lyricsSearchState = MutableStateFlow<LyricsSearchUiState>(LyricsSearchUiState.Idle)
    val lyricsSearchState: StateFlow<LyricsSearchUiState> = _lyricsSearchState.asStateFlow()

    val adminGithubToken: StateFlow<String> = settingsDataStore.adminGithubTokenFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "")

    val customPresets: StateFlow<List<CustomSubtitlePreset>> = settingsDataStore.customPresetsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _hasUnsavedChanges = MutableStateFlow(false)
    val hasUnsavedChanges: StateFlow<Boolean> = _hasUnsavedChanges.asStateFlow()

    val completedGuideAccountKeys: StateFlow<Set<String>?> = settingsDataStore.completedGuideAccountKeysFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _apkUploadState = MutableStateFlow<ApkUploadUiState>(ApkUploadUiState.Idle)
    val apkUploadState: StateFlow<ApkUploadUiState> = _apkUploadState.asStateFlow()

    private val waveformCache = LinkedHashMap<String, List<Float>>()
    private val locallyDeletedProjectIds = mutableSetOf<String>()
    private val syncedProjectTimestamps = mutableMapOf<String, Long>()
    private var cloudSyncJobs = mutableMapOf<String, Job>()
    private var waveformJob: Job? = null
    private var syncJob: Job? = null

    init {
        refreshCacheSize()
        initializeUserWorkspace()
        viewModelScope.launch {
            runCatching { settingsDataStore.migratePlaintextAdminTokenIfNeeded() }
        }
    }

    private fun initializeUserWorkspace() {
        viewModelScope.launch {
            try {
                projectRepository.claimLegacyUnownedIfFirstOwner()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Legacy project claim warning", e)
            }
            if (ownerUid.isBlank()) return@launch

            // Observe cloud project backups and restore / merge into device Room DB cleanly
            launch {
                try {
                    projectCloudRepository.observeCloudBackups(ownerUid).collect { cloudList ->
                        _cloudBackedProjectIds.value = cloudList.map { it.id }.toSet()
                        val localList = projectRepository.projects.first()
                        val localById = localList.associateBy { it.id }

                        for (cloudProj in cloudList) {
                            syncedProjectTimestamps[cloudProj.id] = cloudProj.updatedAt
                            if (cloudProj.id in locallyDeletedProjectIds) continue
                            val local = localById[cloudProj.id]
                            if (local == null) {
                                projectRepository.upsertExactFromCloud(cloudProj)
                            } else if (cloudProj.updatedAt > local.updatedAt + 2_000L) {
                                val merged = local.copy(
                                    name = cloudProj.name,
                                    aspectRatio = cloudProj.aspectRatio,
                                    exportQuality = cloudProj.exportQuality,
                                    videoFitMode = cloudProj.videoFitMode,
                                    rawLyrics = cloudProj.rawLyrics,
                                    spanishLyrics = cloudProj.spanishLyrics,
                                    syncGranularity = cloudProj.syncGranularity,
                                    syncEngineUsed = cloudProj.syncEngineUsed,
                                    trimStartMs = cloudProj.trimStartMs,
                                    trimEndMs = cloudProj.trimEndMs,
                                    audioVolumePercent = cloudProj.audioVolumePercent,
                                    audioFadeInMs = cloudProj.audioFadeInMs,
                                    audioFadeOutMs = cloudProj.audioFadeOutMs,
                                    subtitleStyle = cloudProj.subtitleStyle,
                                    phrases = cloudProj.phrases,
                                    updatedAt = cloudProj.updatedAt
                                )
                                projectRepository.upsertExactFromCloud(merged)
                            }
                        }

                        // Back up any local-only or newer offline-edited projects to Firestore
                        val cloudIds = cloudList.map { it.id }.toSet()
                        if (networkMonitor.isCurrentlyOnline()) {
                            for (localProj in localList) {
                                val cloudTs = syncedProjectTimestamps[localProj.id] ?: 0L
                                val needsUpload = localProj.id !in cloudIds || localProj.updatedAt > cloudTs + 1_500L
                                if (needsUpload && localProj.id !in locallyDeletedProjectIds) {
                                    projectCloudRepository.upsertProjectBackup(ownerUid, localProj).onSuccess {
                                        syncedProjectTimestamps[localProj.id] = localProj.updatedAt
                                    }
                                }
                            }
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "Cloud project listener ended with warning", e)
                }
            }

            // Restore cached mandatory update immediately so offline restarts stay locked until updated
            launch {
                try {
                    val cached = settingsDataStore.cachedMandatoryUpdateFlow(
                        currentVersionName = BuildConfig.VERSION_NAME,
                        currentVersionCode = BuildConfig.VERSION_CODE
                    ).first()
                    if (cached != null) {
                        _appUpdateState.value = cached
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "Cached update read warning", e)
                }
            }

            // Real-time cloud listener on app_config/updates for immediate mandatory update enforcement
            launch {
                try {
                    AppUpdateChecker.observeRemoteUpdateConfig(
                        appContext = appContext,
                        currentVersionName = BuildConfig.VERSION_NAME,
                        currentVersionCode = BuildConfig.VERSION_CODE
                    ).collect { remoteState ->
                        when (remoteState) {
                            is AppUpdateState.UpdateAvailable -> {
                                val effectiveSlug = remoteState.githubRepoSlug.ifBlank { settings.value.githubRepoSlug }
                                val resolvedUrl = AppUpdateChecker.resolveDirectDownloadUrl(
                                    rawReleaseUrl = remoteState.releaseUrl,
                                    githubRepoSlug = effectiveSlug,
                                    currentVersionName = BuildConfig.VERSION_NAME,
                                    targetVersionName = remoteState.latestVersion
                                )
                                val warning = if (resolvedUrl.isBlank() &&
                                    AppUpdateChecker.isStaleGithubReleaseUrl(remoteState.releaseUrl, remoteState.latestVersion)
                                ) {
                                    AppUpdateChecker.buildStaleReleaseWarning(remoteState.releaseUrl, remoteState.latestVersion)
                                } else {
                                    ""
                                }
                                val enriched = remoteState.copy(
                                    releaseUrl = resolvedUrl,
                                    githubRepoSlug = effectiveSlug,
                                    releaseWarning = warning
                                )
                                _appUpdateState.value = enriched
                                settingsDataStore.saveMandatoryUpdateCache(enriched)
                            }
                            is AppUpdateState.UpToDate -> {
                                val current = _appUpdateState.value
                                val keepNewerGithubUpdate = current is AppUpdateState.UpdateAvailable &&
                                    AppUpdateChecker.isRemoteVersionNewer(remoteState.latestVersion, current.latestVersion)
                                if (!keepNewerGithubUpdate) {
                                    settingsDataStore.clearMandatoryUpdateCache()
                                    if (current is AppUpdateState.UpdateAvailable) {
                                        _appUpdateState.value = remoteState
                                    }
                                }
                            }
                            else -> Unit
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "Remote update config listener warning", e)
                }
            }

            // Automatic startup update check (silent if offline)
            checkForAppUpdates(silentOnError = true)

            // Whenever connectivity comes back, flush any projects created/edited while offline and check updates
            launch {
                try {
                    networkMonitor.isOnline.collect { online ->
                        if (online) {
                            syncPendingOfflineProjects()
                            checkForAppUpdates(silentOnError = true)
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "Offline project flush warning", e)
                }
            }
        }
    }

    private suspend fun syncPendingOfflineProjects() {
        if (ownerUid.isBlank() || !networkMonitor.isCurrentlyOnline()) return
        val localList = runCatching { projectRepository.projects.first() }.getOrDefault(emptyList())
        for (localProj in localList) {
            if (localProj.id in locallyDeletedProjectIds) continue
            val syncedTs = syncedProjectTimestamps[localProj.id] ?: 0L
            val notBackedYet = localProj.id !in _cloudBackedProjectIds.value
            if (notBackedYet || localProj.updatedAt > syncedTs + 1_500L) {
                projectCloudRepository.upsertProjectBackup(ownerUid, localProj).onSuccess {
                    syncedProjectTimestamps[localProj.id] = localProj.updatedAt
                    _cloudBackedProjectIds.value = _cloudBackedProjectIds.value + localProj.id
                }
            }
        }
    }

    private fun scheduleCloudBackup(project: VideoProject) {
        if (ownerUid.isBlank()) return
        cloudSyncJobs[project.id]?.cancel()
        cloudSyncJobs[project.id] = viewModelScope.launch {
            kotlinx.coroutines.delay(1_200L)
            if (networkMonitor.isCurrentlyOnline() && project.id !in locallyDeletedProjectIds) {
                projectCloudRepository.upsertProjectBackup(ownerUid, project).onSuccess {
                    syncedProjectTimestamps[project.id] = project.updatedAt
                    _cloudBackedProjectIds.value = _cloudBackedProjectIds.value + project.id
                }
            }
        }
    }

    private fun refreshWaveformForProject(project: VideoProject?) {
        val uriStr = project?.effectiveAudioUri
        if (uriStr.isNullOrBlank()) {
            waveformJob?.cancel()
            _waveformPeaks.value = emptyList()
            return
        }
        waveformCache[uriStr]?.let { cached ->
            _waveformPeaks.value = cached
            return
        }
        waveformJob?.cancel()
        _waveformPeaks.value = emptyList()
        waveformJob = viewModelScope.launch {
            val peaks = AudioWaveformExtractor.extractWaveformPeaks(appContext, Uri.parse(uriStr), bucketCount = 96)
            if (peaks.isNotEmpty()) {
                if (waveformCache.size >= 8) {
                    val firstKey = waveformCache.keys.firstOrNull()
                    if (firstKey != null) waveformCache.remove(firstKey)
                }
                waveformCache[uriStr] = peaks
            }
            if (_activeProject.value?.effectiveAudioUri == uriStr) {
                _waveformPeaks.value = peaks
            }
        }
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
            val cleanName = name.trim().ifBlank {
                ProjectAutoNamer.nextSequentialDefaultName(projects.value.map { it.name })
            }
            val created = VideoProject(
                name = cleanName,
                ownerUid = ownerUid,
                aspectRatio = aspectRatio,
                exportQuality = quality,
                subtitleStyle = SubtitleStyle.forPreset(preset)
            )
            val saved = projectRepository.saveProject(created)
            _activeProject.value = saved
            _hasUnsavedChanges.value = false
            refreshWaveformForProject(saved)
            scheduleCloudBackup(saved)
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
                _hasUnsavedChanges.value = false
                refreshWaveformForProject(loaded)
                clearSyncUndoHistory()
                _syncState.value = SyncUiState.Idle
                val (w, h) = loaded.aspectRatio.dimensionsFor(loaded.exportQuality)
                videoExportManager.restoreCompletedExport(
                    filePath = loaded.lastExportPath,
                    fallbackDurationMs = loaded.effectiveDurationMs,
                    width = w,
                    height = h
                )
                onLoaded(loaded)
            } else {
                showMessage("No se encontró el proyecto seleccionado.")
            }
        }
    }

    fun duplicateProject(project: VideoProject) {
        viewModelScope.launch {
            val copy = projectRepository.duplicateProject(project)
            scheduleCloudBackup(copy)
            showMessage("Proyecto duplicado: ${project.name} (Copia)")
        }
    }

    fun renameProject(projectId: String, newName: String) {
        val cleanName = newName.trim()
        if (cleanName.isBlank()) {
            showMessage("El nombre del proyecto no puede estar vacío.")
            return
        }
        viewModelScope.launch {
            val target = projectRepository.getProject(projectId)
                ?: _activeProject.value?.takeIf { it.id == projectId }
                ?: return@launch
            val updated = target.copy(name = cleanName, updatedAt = System.currentTimeMillis())
            val saved = projectRepository.saveProject(updated)
            scheduleCloudBackup(saved)
            if (_activeProject.value?.id == projectId) {
                _activeProject.value = saved
            }
            showMessage("Proyecto renombrado a \"$cleanName\".")
        }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            locallyDeletedProjectIds.add(projectId)
            cloudSyncJobs[projectId]?.cancel()
            projectRepository.deleteProject(projectId)
            if (ownerUid.isNotBlank()) {
                projectCloudRepository.deleteProjectBackup(ownerUid, projectId)
            }
            _cloudBackedProjectIds.value = _cloudBackedProjectIds.value - projectId
            if (_activeProject.value?.id == projectId) {
                _activeProject.value = null
                refreshWaveformForProject(null)
            }
            cleanupOrphanedImportedMedia()
            showMessage("Proyecto eliminado.")
        }
    }

    fun saveActiveProjectManually(onSaved: () -> Unit = {}) {
        val current = _activeProject.value ?: return
        viewModelScope.launch {
            val saved = projectRepository.saveProject(current)
            _activeProject.value = saved
            _hasUnsavedChanges.value = false
            if (ownerUid.isNotBlank() && networkMonitor.isCurrentlyOnline()) {
                projectCloudRepository.upsertProjectBackup(ownerUid, saved).onSuccess {
                    _cloudBackedProjectIds.value = _cloudBackedProjectIds.value + saved.id
                }
            }
            showMessage("Proyecto guardado correctamente.")
            onSaved()
        }
    }

    fun discardUnsavedChanges(onDone: () -> Unit = {}) {
        val projectId = _activeProject.value?.id
        _hasUnsavedChanges.value = false
        if (projectId == null) {
            onDone()
            return
        }
        viewModelScope.launch {
            val restored = projectRepository.getProject(projectId)
            if (restored != null) {
                _activeProject.value = restored
            }
            onDone()
        }
    }

    fun saveCurrentStyleAsCustomPreset(name: String) {
        val current = _activeProject.value ?: return
        val cleanName = name.trim()
        if (cleanName.isBlank()) {
            showMessage("Escribe un nombre para tu preset.")
            return
        }
        viewModelScope.launch {
            val preset = CustomSubtitlePreset(
                id = "custom_${java.util.UUID.randomUUID().toString().take(8)}",
                name = cleanName.take(30),
                style = current.subtitleStyle
            )
            settingsDataStore.saveCustomPreset(preset)
            showMessage("Preset \"${preset.name}\" guardado.")
        }
    }

    fun applyCustomPreset(preset: CustomSubtitlePreset) {
        mutateActiveProject { project ->
            project.copy(subtitleStyle = preset.style)
        }
        showMessage("Preset \"${preset.name}\" aplicado.")
    }

    fun deleteCustomPreset(presetId: String) {
        viewModelScope.launch {
            settingsDataStore.deleteCustomPreset(presetId)
            showMessage("Preset eliminado.")
        }
    }

    fun importVideoUri(uri: Uri) {
        viewModelScope.launch {
            _isProbingMedia.value = true
            try {
                val originalProbe = AudioTrackExtractor.probeMedia(appContext, uri)
                val persistedUri = persistOrCopyMediaUri(uri, prefix = "video", fallbackExt = "mp4")
                val persistedProbe = AudioTrackExtractor.probeMedia(appContext, persistedUri)
                val effectiveDisplayName = originalProbe.displayName
                    .takeIf { it.isNotBlank() && it != "archivo_multimedia" }
                    ?: persistedProbe.displayName
                val effectiveDurationMs = if (persistedProbe.durationMs > 0L) persistedProbe.durationMs else originalProbe.durationMs
                val effectiveWidth = if (persistedProbe.width > 0) persistedProbe.width else originalProbe.width
                val effectiveHeight = if (persistedProbe.height > 0) persistedProbe.height else originalProbe.height
                val autoMediaName = ProjectAutoNamer.deriveNameFromMedia(
                    embeddedArtist = originalProbe.metadataArtist ?: persistedProbe.metadataArtist,
                    embeddedTitle = originalProbe.metadataTitle ?: persistedProbe.metadataTitle,
                    displayName = effectiveDisplayName
                )

                mutateActiveProject { project ->
                    // Preserve external audio trim when the user swaps only the background video clip
                    val preserveTrim = !project.useOriginalAudio && !project.audioUri.isNullOrBlank()
                    val resolvedName = if (autoMediaName != null &&
                        ProjectAutoNamer.isAutoGeneratedOrPlaceholderName(project.name)
                    ) {
                        resolveUniqueAutoName(autoMediaName, project.id)
                    } else {
                        project.name
                    }
                    project.copy(
                        name = resolvedName,
                        videoUri = persistedUri.toString(),
                        videoDisplayName = effectiveDisplayName,
                        videoDurationMs = effectiveDurationMs,
                        videoWidth = effectiveWidth,
                        videoHeight = effectiveHeight,
                        trimStartMs = if (preserveTrim) project.trimStartMs else 0L,
                        trimEndMs = if (preserveTrim) project.trimEndMs else 0L
                    )
                }
                refreshWaveformForProject(_activeProject.value)
                cleanupOrphanedImportedMedia()
                showMessage("Video importado: $effectiveDisplayName")
            } catch (e: Exception) {
                Log.e(TAG, "Error importing video", e)
                showMessage("Error al importar video: ${e.localizedMessage ?: "archivo no accesible"}")
            } finally {
                _isProbingMedia.value = false
            }
        }
    }

    private fun clampTrimToDuration(
        trimStartMs: Long,
        trimEndMs: Long,
        durationMs: Long
    ): Pair<Long, Long> {
        if (durationMs <= 0L) return 0L to 0L
        val safeStart = trimStartMs.coerceIn(0L, (durationMs - 500L).coerceAtLeast(0L))
        val safeEnd = if (trimEndMs <= safeStart) 0L else trimEndMs.coerceAtMost(durationMs)
        return safeStart to safeEnd
    }

    fun importAudioUri(uri: Uri) {
        viewModelScope.launch {
            _isProbingMedia.value = true
            try {
                val originalProbe = AudioTrackExtractor.probeMedia(appContext, uri)
                val persistedUri = persistOrCopyMediaUri(uri, prefix = "audio", fallbackExt = "m4a")
                val persistedProbe = AudioTrackExtractor.probeMedia(appContext, persistedUri)
                val effectiveDisplayName = originalProbe.displayName
                    .takeIf { it.isNotBlank() && it != "archivo_multimedia" }
                    ?: persistedProbe.displayName
                val effectiveDurationMs = if (persistedProbe.durationMs > 0L) persistedProbe.durationMs else originalProbe.durationMs
                val autoMediaName = ProjectAutoNamer.deriveNameFromMedia(
                    embeddedArtist = originalProbe.metadataArtist ?: persistedProbe.metadataArtist,
                    embeddedTitle = originalProbe.metadataTitle ?: persistedProbe.metadataTitle,
                    displayName = effectiveDisplayName
                )

                mutateActiveProject { project ->
                    val resolvedName = if (autoMediaName != null &&
                        ProjectAutoNamer.isAutoGeneratedOrPlaceholderName(project.name)
                    ) {
                        resolveUniqueAutoName(autoMediaName, project.id)
                    } else {
                        project.name
                    }
                    project.copy(
                        name = resolvedName,
                        useOriginalAudio = false,
                        audioUri = persistedUri.toString(),
                        audioDisplayName = effectiveDisplayName,
                        audioDurationMs = effectiveDurationMs,
                        trimStartMs = 0L,
                        trimEndMs = 0L
                    )
                }
                refreshWaveformForProject(_activeProject.value)
                cleanupOrphanedImportedMedia()
                showMessage("Audio importado: $effectiveDisplayName")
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
            val masterDur = if (effectiveOriginal) project.videoDurationMs else project.audioDurationMs
            val (safeStart, safeEnd) = clampTrimToDuration(project.trimStartMs, project.trimEndMs, masterDur)
            project.copy(
                useOriginalAudio = effectiveOriginal,
                trimStartMs = safeStart,
                trimEndMs = safeEnd
            )
        }
        refreshWaveformForProject(_activeProject.value)
    }

    fun clearVideo() {
        mutateActiveProject { project ->
            val preserveExternalTrim = !project.useOriginalAudio && project.audioUri != null
            val (safeStart, safeEnd) = if (preserveExternalTrim) {
                project.trimStartMs to project.trimEndMs
            } else {
                clampTrimToDuration(0L, 0L, project.audioDurationMs)
            }
            project.copy(
                videoUri = null,
                videoDisplayName = null,
                videoDurationMs = 0L,
                videoWidth = 0,
                videoHeight = 0,
                useOriginalAudio = false,
                trimStartMs = safeStart,
                trimEndMs = safeEnd
            )
        }
        refreshWaveformForProject(_activeProject.value)
        viewModelScope.launch { cleanupOrphanedImportedMedia() }
        showMessage("Video removido. Puedes continuar solo con audio.")
    }

    fun clearAudio() {
        mutateActiveProject { project ->
            val (safeStart, safeEnd) = clampTrimToDuration(0L, 0L, project.videoDurationMs)
            project.copy(
                audioUri = null,
                audioDisplayName = null,
                audioDurationMs = 0L,
                useOriginalAudio = project.videoUri != null,
                trimStartMs = safeStart,
                trimEndMs = safeEnd
            )
        }
        refreshWaveformForProject(_activeProject.value)
        viewModelScope.launch { cleanupOrphanedImportedMedia() }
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
                cleanupOrphanedImportedMedia()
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
        viewModelScope.launch { cleanupOrphanedImportedMedia() }
        showMessage("Imagen de fondo removida.")
    }

    fun updateProjectName(name: String) {
        mutateActiveProject { current ->
            val trimmed = name.trim()
            val resolved = if (trimmed.isNotBlank()) {
                trimmed
            } else {
                maybeAssignAutoName(current.copy(name = ""))
                    .takeIf { it.isNotBlank() }
                    ?: ProjectAutoNamer.nextSequentialDefaultName(
                        projects.value.filter { it.id != current.id }.map { it.name }
                    )
            }
            current.copy(name = resolved)
        }
    }

    private fun resolveUniqueAutoName(desiredName: String, currentProjectId: String): String {
        val otherNames = projects.value
            .asSequence()
            .filter { it.id != currentProjectId }
            .map { it.name }
            .toList()
        return ProjectAutoNamer.makeUniqueName(desiredName, otherNames)
    }

    private fun maybeAssignAutoName(
        project: VideoProject,
        trackName: String? = null,
        artistName: String? = null,
        lyricsOverride: String? = null
    ): String {
        if (!ProjectAutoNamer.isAutoGeneratedOrPlaceholderName(project.name)) {
            return project.name
        }
        val fromSongOrLyrics = ProjectAutoNamer.deriveNameFromSongOrLyrics(
            trackName = trackName,
            artistName = artistName,
            rawLyrics = lyricsOverride ?: project.rawLyrics
        )
        if (fromSongOrLyrics != null) {
            return resolveUniqueAutoName(fromSongOrLyrics, project.id)
        }
        val fromAudio = ProjectAutoNamer.deriveNameFromMedia(
            embeddedArtist = null,
            embeddedTitle = null,
            displayName = project.audioDisplayName
        )
        if (fromAudio != null) {
            return resolveUniqueAutoName(fromAudio, project.id)
        }
        val fromVideo = ProjectAutoNamer.deriveNameFromMedia(
            embeddedArtist = null,
            embeddedTitle = null,
            displayName = project.videoDisplayName
        )
        if (fromVideo != null) {
            return resolveUniqueAutoName(fromVideo, project.id)
        }
        return project.name.ifBlank {
            ProjectAutoNamer.nextSequentialDefaultName(
                projects.value.filter { it.id != project.id }.map { it.name }
            )
        }
    }

    private val _isTranslating = MutableStateFlow(false)
    val isTranslating: StateFlow<Boolean> = _isTranslating.asStateFlow()

    private val translationSchema = Schema.obj(
        properties = mapOf(
            "lines" to Schema.array(
                description = "Exact 1-to-1 ordered Spanish translations matching each input line",
                items = Schema.obj(
                    properties = mapOf(
                        "i" to Schema.integer(description = "1-based line number from input"),
                        "es" to Schema.string(description = "Natural Spanish translation of the line")
                    )
                )
            )
        )
    )

    private val translationModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
                temperature = 0.15f
                maxOutputTokens = 8192
            }
        )
    }

    private val translationFallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
                temperature = 0.15f
                maxOutputTokens = 8192
            }
        )
    }

    private val translationJsonModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = translationSchema
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
                temperature = 0.15f
                maxOutputTokens = 8192
            }
        )
    }

    private val translationJsonFallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = translationSchema
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
                temperature = 0.15f
                maxOutputTokens = 8192
            }
        )
    }

    fun updateTrimRange(startMs: Long, endMs: Long) {
        val prev = _activeProject.value ?: return
        val oldTrimStart = if (prev.isTrimmed) prev.resolvedTrimStartMs else 0L
        var shiftedCount = 0

        mutateActiveProject { project ->
            val maxDur = project.rawDurationMs
            val safeStart = if (maxDur > 0L) startMs.coerceIn(0L, (maxDur - 500L).coerceAtLeast(0L)) else startMs.coerceAtLeast(0L)
            val safeEnd = if (maxDur > 0L) endMs.coerceIn((safeStart + 500L).coerceAtMost(maxDur), maxDur) else endMs

            val tempUpdated = project.copy(trimStartMs = safeStart, trimEndMs = safeEnd)
            val newTrimStart = if (tempUpdated.isTrimmed) tempUpdated.resolvedTrimStartMs else 0L
            val delta = oldTrimStart - newTrimStart

            if (tempUpdated.phrases.isNotEmpty() && (delta != 0L || tempUpdated.isTrimmed != project.isTrimmed)) {
                pushSyncUndoSnapshot(tempUpdated.phrases)
                val shifted = SyncValidator.shiftAllPhrases(
                    phrases = tempUpdated.phrases,
                    deltaMs = delta,
                    audioDurationMs = tempUpdated.effectiveDurationMs
                )
                val validated = SyncValidator.validateAndClean(
                    rawPhrases = shifted,
                    rawLyrics = tempUpdated.rawLyrics.ifBlank { tempUpdated.spanishLyrics },
                    audioDurationMs = tempUpdated.effectiveDurationMs
                )
                shiftedCount = validated.phrases.size
                tempUpdated.copy(
                    phrases = validated.phrases,
                    syncDiagnostics = validated.diagnostics
                )
            } else {
                tempUpdated
            }
        }
        if (shiftedCount > 0) {
            showMessage("Recorte actualizado: tiempos de $shiftedCount frases ajustados automáticamente.")
        }
    }

    fun resetTrimRange() {
        val prev = _activeProject.value ?: return
        val oldTrimStart = if (prev.isTrimmed) prev.resolvedTrimStartMs else 0L
        var shiftedCount = 0
        mutateActiveProject { project ->
            val tempUpdated = project.copy(trimStartMs = 0L, trimEndMs = 0L)
            if (tempUpdated.phrases.isNotEmpty() && oldTrimStart != 0L) {
                pushSyncUndoSnapshot(tempUpdated.phrases)
                val shifted = SyncValidator.shiftAllPhrases(
                    phrases = tempUpdated.phrases,
                    deltaMs = oldTrimStart,
                    audioDurationMs = tempUpdated.effectiveDurationMs
                )
                val validated = SyncValidator.validateAndClean(
                    rawPhrases = shifted,
                    rawLyrics = tempUpdated.rawLyrics.ifBlank { tempUpdated.spanishLyrics },
                    audioDurationMs = tempUpdated.effectiveDurationMs
                )
                shiftedCount = validated.phrases.size
                tempUpdated.copy(
                    phrases = validated.phrases,
                    syncDiagnostics = validated.diagnostics
                )
            } else {
                tempUpdated
            }
        }
        if (shiftedCount > 0) {
            showMessage("Recorte restablecido y tiempos de $shiftedCount frases ajustados.")
        } else {
            showMessage("Recorte restablecido a duración completa.")
        }
    }

    fun updateRawLyrics(lyrics: String) {
        mutateActiveProject { it.copy(rawLyrics = lyrics) }
    }

    fun applyEditedLyricsKeepingTiming() {
        val project = _activeProject.value ?: return
        val newLines = project.primaryLyricLines
        if (project.phrases.isEmpty() || newLines.size != project.phrases.size) {
            showMessage("El número de líneas cambió; usa Sincronizar para alinear la nueva letra.")
            return
        }
        pushSyncUndoSnapshot(project.phrases)
        val updatedPhrases = project.phrases.mapIndexed { idx, phrase ->
            val newText = newLines[idx]
            val rebuiltWords = buildSyllableWeightedWords(
                text = newText,
                startMs = phrase.startMs,
                endMs = phrase.endMs,
                confidence = phrase.confidence
            )
            val esText = project.spanishLyrics.lines()
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .getOrNull(idx)
                ?: phrase.translationText
            val rebuiltEsWords = if (!esText.isNullOrBlank()) {
                SyncValidator.alignTranslationWordsToPrimary(
                    translationText = esText,
                    primaryWords = rebuiltWords,
                    phraseStartMs = phrase.startMs,
                    phraseEndMs = phrase.endMs,
                    confidence = phrase.confidence
                )
            } else {
                emptyList()
            }
            phrase.copy(
                text = newText,
                words = rebuiltWords,
                translationText = esText,
                translationWords = rebuiltEsWords,
                warning = null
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
                syncDiagnostics = validated.diagnostics
            )
        }
        showMessage("Texto actualizado en ${validated.phrases.size} frases conservando tus tiempos.")
    }

    fun searchOnlineLyrics(query: String) {
        if (!networkMonitor.isCurrentlyOnline()) {
            _lyricsSearchState.value = LyricsSearchUiState.Error(
                "Se requiere conexión a Internet para buscar letras online."
            )
            return
        }
        val cleanQuery = query.trim()
        if (cleanQuery.isBlank()) {
            _lyricsSearchState.value = LyricsSearchUiState.Error(
                "Escribe el nombre de la canción o artista."
            )
            return
        }
        viewModelScope.launch {
            _lyricsSearchState.value = LyricsSearchUiState.Searching
            val durationMs = _activeProject.value?.effectiveDurationMs ?: 0L
            OnlineLyricsFinder.searchLyrics(cleanQuery, preferredDurationMs = durationMs)
                .onSuccess { results ->
                    _lyricsSearchState.value = LyricsSearchUiState.Results(cleanQuery, results)
                }
                .onFailure { err ->
                    _lyricsSearchState.value = LyricsSearchUiState.Error(
                        err.localizedMessage ?: "No se pudo consultar el catálogo de letras."
                    )
                }
        }
    }

    fun applyOnlineLyricCandidate(candidate: OnlineLyricCandidate, importSyncedTiming: Boolean) {
        val synced = candidate.syncedLyrics
        if (importSyncedTiming && !synced.isNullOrBlank()) {
            importLyricsFileContent(synced)
        } else {
            val cleanPlain = candidate.displayLyricsForPreview
            updateRawLyrics(cleanPlain)
            showMessage("Letra cargada: ${candidate.trackName} — ${candidate.artistName}.")
        }
        mutateActiveProject { current ->
            val autoName = maybeAssignAutoName(
                project = current,
                trackName = candidate.trackName,
                artistName = candidate.artistName
            )
            if (autoName != current.name) current.copy(name = autoName) else current
        }
        _lyricsSearchState.value = LyricsSearchUiState.Idle
    }

    fun clearLyricsSearchState() {
        _lyricsSearchState.value = LyricsSearchUiState.Idle
    }

    fun transcribeAudioLyricsWithAi() {
        val project = _activeProject.value ?: return
        val audioUriStr = project.effectiveAudioUri
        if (audioUriStr.isNullOrBlank()) {
            showMessage("Primero importa un video MP4 o un audio (MP3, WAV, M4A).")
            return
        }
        if (!networkMonitor.isCurrentlyOnline()) {
            showMessage("Se requiere conexión a Internet para transcribir el audio con IA.")
            return
        }
        if (_isTranscribingAudio.value) return

        viewModelScope.launch {
            _isTranscribingAudio.value = true
            _transcriptionStatus.value = "Analizando audio para extraer la letra..."
            try {
                val uri = Uri.parse(audioUriStr)
                val probe = AudioTrackExtractor.probeMedia(appContext, uri)
                val trimStart = if (project.isTrimmed) project.resolvedTrimStartMs else 0L
                val trimEnd = if (project.isTrimmed && project.resolvedTrimEndMs > trimStart) {
                    project.resolvedTrimEndMs
                } else {
                    probe.durationMs
                }
                val spanMs = (trimEnd - trimStart).coerceAtLeast(0L)

                val transcript = if (spanMs > 95_000L) {
                    val windows = buildTranscriptionWindows(trimStart, trimEnd)
                    val chunkTranscripts = mutableListOf<String>()
                    windows.forEachIndexed { idx, (winStart, winEnd) ->
                        _transcriptionStatus.value = "Extrayendo letra (tramo ${idx + 1}/${windows.size})..."
                        val chunkPayload = AudioTrackExtractor.extractAudioChunkWav(
                            context = appContext,
                            sourceUri = uri,
                            chunkStartMs = winStart,
                            chunkEndMs = winEnd,
                            targetSampleRate = 16_000
                        ) ?: return@forEachIndexed
                        val chunkPrompt = buildTranscriptionPrompt(isChunk = true)
                        val chunkContent = content {
                            inlineData(chunkPayload.bytes, chunkPayload.mimeType)
                            text(chunkPrompt)
                        }
                        val chunkText = GeminiResilience.executeWithFailover(
                            primaryModel = translationModel,
                            secondaryModel = translationFallbackModel,
                            primaryTimeoutMs = 35_000L,
                            fallbackTimeoutMs = 45_000L,
                            streamCall = { model -> GeminiResilience.collectStream(model, chunkContent) },
                            parseAndValidate = { raw -> cleanTranscriptBlock(raw) },
                            onFailoverNotice = { notice -> _transcriptionStatus.value = notice }
                        )
                        if (chunkText.isNotBlank()) {
                            chunkTranscripts.add(chunkText)
                        }
                    }
                    TranscriptStitcher.stitchChunkTranscripts(chunkTranscripts)
                } else {
                    _transcriptionStatus.value = "Extrayendo voz cantada y letra con IA..."
                    val payload = AudioTrackExtractor.extractAudioForCloud(
                        context = appContext,
                        sourceUri = uri,
                        trimStartMs = trimStart,
                        trimEndMs = if (project.isTrimmed) trimEnd else 0L,
                        preferWavForClockPrecision = false
                    )
                    val transcribeContent = content {
                        inlineData(payload.bytes, payload.mimeType)
                        text(buildTranscriptionPrompt(isChunk = false))
                    }
                    GeminiResilience.executeWithFailover(
                        primaryModel = translationModel,
                        secondaryModel = translationFallbackModel,
                        primaryTimeoutMs = 35_000L,
                        fallbackTimeoutMs = 45_000L,
                        streamCall = { model -> GeminiResilience.collectStream(model, transcribeContent) },
                        parseAndValidate = { raw -> cleanTranscriptBlock(raw) },
                        onFailoverNotice = { notice -> _transcriptionStatus.value = notice }
                    )
                }

                if (transcript.isBlank()) {
                    showMessage("No se detectó voz cantada o hablada clara en el audio.")
                } else {
                    mutateActiveProject { current ->
                        val updatedWithLyrics = current.copy(rawLyrics = transcript)
                        val autoName = maybeAssignAutoName(updatedWithLyrics, lyricsOverride = transcript)
                        if (autoName != current.name) {
                            updatedWithLyrics.copy(name = autoName)
                        } else {
                            updatedWithLyrics
                        }
                    }
                    val lineCount = transcript.lines().count { it.isNotBlank() }
                    showMessage("Letra extraída del audio ($lineCount líneas).")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Audio transcription failed", e)
                showMessage("Error al transcribir audio: ${e.localizedMessage ?: "verifica tu conexión."}")
            } finally {
                _isTranscribingAudio.value = false
                _transcriptionStatus.value = null
            }
        }
    }

    private fun buildTranscriptionPrompt(isChunk: Boolean): String =
        if (isChunk) {
            "Transcribe únicamente la letra cantada o hablada que suena en este fragmento de audio, en su idioma original.\n" +
                "Reglas estrictas:\n" +
                "- Escribe UNA frase o verso por línea.\n" +
                "- Si solo hay música instrumental en este fragmento, devuelve una respuesta vacía.\n" +
                "- NO agregues marcas de tiempo [00:00], numeración, títulos, notas ni explicaciones."
        } else {
            "Transcribe únicamente la letra cantada o hablada de este audio, en su idioma original.\n" +
                "Reglas estrictas:\n" +
                "- Escribe UNA frase o verso por línea.\n" +
                "- NO agregues marcas de tiempo [00:00], numeración, títulos, notas ni explicaciones.\n" +
                "- Respeta saltos de línea naturales según el ritmo de la canción."
        }

    private fun cleanTranscriptBlock(raw: String): String =
        TranslationJsonCodec.stripMarkdownFences(raw)
            .replace(LRC_TAG_STRIP_REGEX, "")
            .lines()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .joinToString("\n")

    private fun buildTranscriptionWindows(startMs: Long, endMs: Long): List<Pair<Long, Long>> {
        val step = 75_000L
        val overlap = 3_000L
        val windows = mutableListOf<Pair<Long, Long>>()
        var cursor = startMs
        while (cursor < endMs) {
            val remaining = endMs - cursor
            if (remaining <= step + 15_000L) {
                windows.add(cursor to endMs)
                break
            }
            windows.add(cursor to (cursor + step + overlap).coerceAtMost(endMs))
            cursor += step
        }
        return windows
    }

    fun importLyricsFileContent(content: String) {
        val project = _activeProject.value ?: return
        val parsed = SubtitleFileCodec.detectAndParseTimedLyrics(
            content = content,
            audioDurationMs = project.effectiveDurationMs
        )
        if (parsed != null) {
            if (project.phrases.isNotEmpty()) {
                pushSyncUndoSnapshot(project.phrases)
            }
            val validated = SyncValidator.validateAndClean(
                rawPhrases = parsed.phrases,
                rawLyrics = parsed.rawPrimaryLyrics,
                audioDurationMs = project.effectiveDurationMs
            )
            val finalSpanish = parsed.rawSpanishLyrics.ifBlank { project.spanishLyrics }
            val finalPhrases = if (parsed.rawSpanishLyrics.isBlank() && finalSpanish.isNotBlank()) {
                attachSpanishTranslations(
                    phrases = validated.phrases,
                    spanishLyrics = finalSpanish,
                    preserveExistingAiTranslation = true
                )
            } else {
                validated.phrases
            }
            mutateActiveProject { current ->
                val updated = current.copy(
                    rawLyrics = parsed.rawPrimaryLyrics,
                    spanishLyrics = finalSpanish,
                    phrases = finalPhrases,
                    syncDiagnostics = validated.diagnostics,
                    syncEngineUsed = SyncEngineType.MANUAL
                )
                val autoName = maybeAssignAutoName(updated, lyricsOverride = content)
                if (autoName != current.name) updated.copy(name = autoName) else updated
            }
            _syncState.value = SyncUiState.Success(
                engineUsed = SyncEngineType.MANUAL,
                phraseCount = finalPhrases.size,
                wordCount = finalPhrases.sumOf { it.words.size }
            )
            showMessage("Archivo .${parsed.formatLabel} importado con ${finalPhrases.size} frases sincronizadas.")
        } else {
            val trimmed = content.trim()
            mutateActiveProject { current ->
                val updated = current.copy(rawLyrics = trimmed)
                val autoName = maybeAssignAutoName(updated, lyricsOverride = trimmed)
                if (autoName != current.name) updated.copy(name = autoName) else updated
            }
            showMessage("Letra importada desde archivo.")
        }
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
            _translationStatus.value = "Traduciendo letra al español..."
            try {
                val batches = sourceLines.chunked(40)
                val allTranslatedLines = mutableListOf<String>()
                batches.forEachIndexed { batchIdx, batch ->
                    if (batches.size > 1) {
                        _translationStatus.value = "Traduciendo bloque ${batchIdx + 1}/${batches.size}..."
                    }
                    val prompt = buildString {
                        appendLine("Traduce al español natural, fluido y cantable las siguientes ${batch.size} líneas de canción.")
                        appendLine("Reglas ESTRICTAS:")
                        appendLine("- Devuelve un objeto JSON con 'lines', exactamente ${batch.size} elementos ordenados del 1 al ${batch.size}.")
                        appendLine("- Cada elemento contiene 'i' (número 1..${batch.size}) y 'es' (su traducción exacta al español).")
                        appendLine("- NO fusiones dos líneas, NO separes una línea en dos y NO agregues explicaciones.")
                        appendLine()
                        batch.forEachIndexed { idx, line ->
                            appendLine("${idx + 1}. $line")
                        }
                    }

                    val batchTranslated = GeminiResilience.executeWithFailover(
                        primaryModel = translationJsonModel,
                        secondaryModel = translationJsonFallbackModel,
                        primaryTimeoutMs = 28_000L,
                        fallbackTimeoutMs = 38_000L,
                        streamCall = { model -> GeminiResilience.collectStreamPrompt(model, prompt) },
                        parseAndValidate = { raw ->
                            val parsed = TranslationJsonCodec.parseTranslatedLines(raw, batch)
                            if (parsed.size != batch.size || parsed.all { it.isBlank() }) {
                                throw RecoverableAiPayloadException("La traducción no conservó todas las líneas; reintentando.")
                            }
                            parsed
                        },
                        onFailoverNotice = { notice -> _translationStatus.value = notice }
                    )
                    allTranslatedLines.addAll(batchTranslated)
                }

                val translated = allTranslatedLines.joinToString("\n").trim()
                if (translated.isBlank()) {
                    showMessage("No se recibió traducción. Inténtalo de nuevo.")
                } else {
                    updateSpanishLyrics(translated)
                    showMessage("Letra traducida al español correctamente (${allTranslatedLines.size} líneas).")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Translation failed", e)
                showMessage("Error al traducir: ${e.localizedMessage ?: "verifica tu conexión."}")
            } finally {
                _isTranslating.value = false
                _translationStatus.value = null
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

    fun updateVideoFitMode(fitMode: VideoFitMode) {
        mutateActiveProject { it.copy(videoFitMode = fitMode) }
    }

    fun updateAudioMix(
        volumePercent: Float? = null,
        fadeInMs: Long? = null,
        fadeOutMs: Long? = null
    ) {
        mutateActiveProject { project ->
            project.copy(
                audioVolumePercent = volumePercent?.coerceIn(0f, 1.5f) ?: project.audioVolumePercent,
                audioFadeInMs = fadeInMs?.coerceIn(0L, 10_000L) ?: project.audioFadeInMs,
                audioFadeOutMs = fadeOutMs?.coerceIn(0L, 10_000L) ?: project.audioFadeOutMs
            )
        }
    }

    fun runIntelligentSync(forceEngine: SyncEngineType? = null) {
        val project = _activeProject.value ?: return
        val autoName = maybeAssignAutoName(project)
        val effectiveProject = if (autoName != project.name) {
            mutateActiveProject { current -> current.copy(name = autoName) }
            project.copy(name = autoName)
        } else {
            project
        }
        val audioUriString = effectiveProject.effectiveAudioUri
        if (audioUriString.isNullOrBlank()) {
            _syncState.value = SyncUiState.Error("Primero importa un video MP4 o una canción MP3/WAV/M4A.")
            return
        }
        val primaryLyricsForSync = effectiveProject.rawLyrics.ifBlank { effectiveProject.spanishLyrics }
        val secondarySpanishForSync = if (effectiveProject.rawLyrics.isBlank()) "" else effectiveProject.spanishLyrics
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
                    SyncValidator.alignTranslationWordsToPrimary(
                        translationText = resolvedText,
                        primaryWords = phrase.words,
                        phraseStartMs = phrase.startMs,
                        phraseEndMs = phrase.endMs,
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

        val updatedTranslationWords = if (!phrase.translationText.isNullOrBlank()) {
            SyncValidator.alignTranslationWordsToPrimary(
                translationText = phrase.translationText,
                primaryWords = updatedWords,
                phraseStartMs = phraseStart,
                phraseEndMs = phraseEnd,
                confidence = phrase.confidence
            )
        } else {
            phrase.translationWords
        }

        val updatedPhrases = project.phrases.toMutableList().apply {
            this[phraseIndex] = phrase.copy(
                startMs = phraseStart,
                endMs = phraseEnd,
                words = updatedWords,
                translationWords = updatedTranslationWords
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

    fun updatePhraseText(phraseIndex: Int, newPrimaryText: String, newTranslationText: String) {
        val project = _activeProject.value ?: return
        if (phraseIndex !in project.phrases.indices) return
        val cleanPrimary = newPrimaryText.trim()
        if (cleanPrimary.isBlank()) {
            showMessage("El texto de la frase no puede quedar vacío.")
            return
        }
        val cleanTranslation = newTranslationText.trim().takeIf { it.isNotBlank() }
        pushSyncUndoSnapshot(project.phrases)

        val target = project.phrases[phraseIndex]
        val rebuiltWords = buildSyllableWeightedWords(
            text = cleanPrimary,
            startMs = target.startMs,
            endMs = target.endMs,
            confidence = 1f
        )
        val rebuiltEsWords = cleanTranslation?.let { es ->
            SyncValidator.alignTranslationWordsToPrimary(
                translationText = es,
                primaryWords = rebuiltWords,
                phraseStartMs = target.startMs,
                phraseEndMs = target.endMs,
                confidence = 1f
            )
        } ?: emptyList()

        val updatedPhrases = project.phrases.toMutableList().apply {
            this[phraseIndex] = target.copy(
                text = cleanPrimary,
                words = rebuiltWords,
                translationText = cleanTranslation,
                translationWords = rebuiltEsWords,
                confidence = 1f,
                warning = null
            )
        }
        val updatedRawLyrics = updatedPhrases.joinToString("\n") { it.text }
        val hasAnyTranslation = updatedPhrases.any { !it.translationText.isNullOrBlank() }
        val updatedSpanish = if (hasAnyTranslation) {
            updatedPhrases.joinToString("\n") { it.translationText.orEmpty() }
        } else {
            ""
        }
        val validated = SyncValidator.validateAndClean(
            rawPhrases = updatedPhrases,
            rawLyrics = updatedRawLyrics,
            audioDurationMs = project.effectiveDurationMs
        )
        mutateActiveProject { current ->
            current.copy(
                rawLyrics = updatedRawLyrics,
                spanishLyrics = updatedSpanish,
                phrases = validated.phrases,
                syncDiagnostics = validated.diagnostics
            )
        }
        showMessage("Frase #${phraseIndex + 1} actualizada.")
    }

    fun deletePhrase(phraseIndex: Int) {
        val project = _activeProject.value ?: return
        if (phraseIndex !in project.phrases.indices) return
        pushSyncUndoSnapshot(project.phrases)

        val remaining = project.phrases.toMutableList().apply {
            removeAt(phraseIndex)
        }
        val updatedRawLyrics = remaining.joinToString("\n") { it.text }
        val hasAnyTranslation = remaining.any { !it.translationText.isNullOrBlank() }
        val updatedSpanish = if (hasAnyTranslation) {
            remaining.joinToString("\n") { it.translationText.orEmpty() }
        } else {
            ""
        }

        if (remaining.isEmpty()) {
            mutateActiveProject { current ->
                current.copy(
                    rawLyrics = "",
                    spanishLyrics = "",
                    phrases = emptyList(),
                    syncDiagnostics = emptyList(),
                    syncEngineUsed = SyncEngineType.NONE
                )
            }
        } else {
            val validated = SyncValidator.validateAndClean(
                rawPhrases = remaining,
                rawLyrics = updatedRawLyrics,
                audioDurationMs = project.effectiveDurationMs
            )
            mutateActiveProject { current ->
                current.copy(
                    rawLyrics = updatedRawLyrics,
                    spanishLyrics = updatedSpanish,
                    phrases = validated.phrases,
                    syncDiagnostics = validated.diagnostics
                )
            }
        }
        showMessage("Frase eliminada. Puedes deshacer si lo necesitas.")
    }

    fun splitPhrase(phraseIndex: Int) {
        val project = _activeProject.value ?: return
        if (phraseIndex !in project.phrases.indices) return
        val target = project.phrases[phraseIndex]
        val tokens = target.text.split(WHITESPACE_REGEX).filter { it.isNotBlank() }
        if (tokens.size < 2) {
            showMessage("La frase necesita al menos 2 palabras para dividirse.")
            return
        }
        pushSyncUndoSnapshot(project.phrases)

        val splitIdx = (tokens.size / 2).coerceIn(1, tokens.lastIndex)
        val firstText = tokens.subList(0, splitIdx).joinToString(" ")
        val secondText = tokens.subList(splitIdx, tokens.size).joinToString(" ")

        val safeStart = target.startMs
        val safeEnd = target.endMs.coerceAtLeast(safeStart + 260L)
        val rawMid = if (target.words.size == tokens.size) {
            val leftEnd = target.words[splitIdx - 1].endMs
            val rightStart = target.words[splitIdx].startMs
            (leftEnd + rightStart) / 2L
        } else {
            safeStart + (((safeEnd - safeStart) * splitIdx) / tokens.size)
        }
        val midMs = rawMid.coerceIn(safeStart + 120L, (safeEnd - 120L).coerceAtLeast(safeStart + 120L))

        val firstWords = if (target.words.size == tokens.size) {
            target.words.subList(0, splitIdx).map {
                val ws = it.startMs.coerceIn(safeStart, midMs)
                val we = it.endMs.coerceIn(ws + 40L, midMs.coerceAtLeast(ws + 40L))
                it.copy(startMs = ws, endMs = we)
            }
        } else {
            buildSyllableWeightedWords(firstText, safeStart, midMs, target.confidence)
        }

        val secondWords = if (target.words.size == tokens.size) {
            target.words.subList(splitIdx, tokens.size).map {
                val ws = it.startMs.coerceIn(midMs, safeEnd)
                val we = it.endMs.coerceIn(ws + 40L, safeEnd.coerceAtLeast(ws + 40L))
                it.copy(startMs = ws, endMs = we)
            }
        } else {
            buildSyllableWeightedWords(secondText, midMs, safeEnd, target.confidence)
        }

        val esTokens = target.translationText.orEmpty()
            .split(WHITESPACE_REGEX)
            .filter { it.isNotBlank() }
        val firstEsText: String?
        val secondEsText: String?
        if (esTokens.size >= 2) {
            val esSplit = ((esTokens.size * splitIdx) / tokens.size).coerceIn(1, esTokens.lastIndex)
            firstEsText = esTokens.subList(0, esSplit).joinToString(" ")
            secondEsText = esTokens.subList(esSplit, esTokens.size).joinToString(" ")
        } else {
            firstEsText = target.translationText?.takeIf { it.isNotBlank() }
            secondEsText = null
        }

        val firstEsWords = firstEsText?.let { es ->
            SyncValidator.alignTranslationWordsToPrimary(es, firstWords, safeStart, midMs, target.confidence)
        } ?: emptyList()
        val secondEsWords = secondEsText?.let { es ->
            SyncValidator.alignTranslationWordsToPrimary(es, secondWords, midMs, safeEnd, target.confidence)
        } ?: emptyList()

        val firstPhrase = target.copy(
            text = firstText,
            startMs = safeStart,
            endMs = midMs,
            words = firstWords,
            translationText = firstEsText,
            translationWords = firstEsWords,
            warning = null
        )
        val secondPhrase = LyricPhrase(
            text = secondText,
            startMs = midMs,
            endMs = safeEnd,
            words = secondWords,
            confidence = target.confidence,
            translationText = secondEsText,
            translationWords = secondEsWords
        )

        val updatedPhrases = project.phrases.toMutableList().apply {
            removeAt(phraseIndex)
            add(phraseIndex, secondPhrase)
            add(phraseIndex, firstPhrase)
        }
        val updatedRawLyrics = updatedPhrases.joinToString("\n") { it.text }
        val hasAnyTranslation = updatedPhrases.any { !it.translationText.isNullOrBlank() }
        val updatedSpanish = if (hasAnyTranslation) {
            updatedPhrases.joinToString("\n") { it.translationText.orEmpty() }
        } else {
            ""
        }
        val validated = SyncValidator.validateAndClean(
            rawPhrases = updatedPhrases,
            rawLyrics = updatedRawLyrics,
            audioDurationMs = project.effectiveDurationMs
        )
        mutateActiveProject { current ->
            current.copy(
                rawLyrics = updatedRawLyrics,
                spanishLyrics = updatedSpanish,
                phrases = validated.phrases,
                syncDiagnostics = validated.diagnostics
            )
        }
        showMessage("Frase #${phraseIndex + 1} dividida en dos líneas.")
    }

    fun mergePhraseWithNext(phraseIndex: Int) {
        val project = _activeProject.value ?: return
        if (phraseIndex !in 0 until project.phrases.lastIndex) return
        pushSyncUndoSnapshot(project.phrases)

        val first = project.phrases[phraseIndex]
        val second = project.phrases[phraseIndex + 1]
        val mergedText = "${first.text.trim()} ${second.text.trim()}".trim()
        val mergedTranslation = listOfNotNull(
            first.translationText?.trim()?.takeIf { it.isNotBlank() },
            second.translationText?.trim()?.takeIf { it.isNotBlank() }
        ).joinToString(" ").takeIf { it.isNotBlank() }

        val mergedStart = first.startMs
        val mergedEnd = second.endMs.coerceAtLeast(mergedStart + 120L)
        val mergedWords = first.words + second.words
        val mergedEsWords = mergedTranslation?.let { es ->
            SyncValidator.alignTranslationWordsToPrimary(
                translationText = es,
                primaryWords = mergedWords,
                phraseStartMs = mergedStart,
                phraseEndMs = mergedEnd,
                confidence = minOf(first.confidence, second.confidence)
            )
        } ?: emptyList()

        val mergedPhrase = first.copy(
            text = mergedText,
            startMs = mergedStart,
            endMs = mergedEnd,
            words = mergedWords,
            translationText = mergedTranslation,
            translationWords = mergedEsWords,
            confidence = minOf(first.confidence, second.confidence),
            warning = null
        )

        val updatedPhrases = project.phrases.toMutableList().apply {
            removeAt(phraseIndex + 1)
            this[phraseIndex] = mergedPhrase
        }
        val updatedRawLyrics = updatedPhrases.joinToString("\n") { it.text }
        val hasAnyTranslation = updatedPhrases.any { !it.translationText.isNullOrBlank() }
        val updatedSpanish = if (hasAnyTranslation) {
            updatedPhrases.joinToString("\n") { it.translationText.orEmpty() }
        } else {
            ""
        }
        val validated = SyncValidator.validateAndClean(
            rawPhrases = updatedPhrases,
            rawLyrics = updatedRawLyrics,
            audioDurationMs = project.effectiveDurationMs
        )
        mutateActiveProject { current ->
            current.copy(
                rawLyrics = updatedRawLyrics,
                spanishLyrics = updatedSpanish,
                phrases = validated.phrases,
                syncDiagnostics = validated.diagnostics
            )
        }
        showMessage("Frases #${phraseIndex + 1} y #${phraseIndex + 2} unidas.")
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
                preserveExistingAiTranslation = false
            )
        } else {
            validated.phrases.map { it.copy(translationText = null, translationWords = emptyList()) }
        }
        mutateActiveProject { current ->
            val updated = current.copy(
                phrases = finalPhrases,
                syncDiagnostics = validated.diagnostics,
                syncEngineUsed = SyncEngineType.MANUAL
            )
            val autoName = maybeAssignAutoName(updated)
            if (autoName != current.name) updated.copy(name = autoName) else updated
        }
        _syncState.value = SyncUiState.Success(
            engineUsed = SyncEngineType.MANUAL,
            phraseCount = finalPhrases.size,
            wordCount = finalPhrases.sumOf { it.words.size }
        )
        showMessage("Sincronización manual guardada (${finalPhrases.size} frases).")
    }

    fun startExport(showWatermark: Boolean = false) {
        val rawProject = _activeProject.value ?: return
        val resolvedName = maybeAssignAutoName(rawProject)
        val project = if (resolvedName != rawProject.name) {
            mutateActiveProject { current -> current.copy(name = resolvedName) }
            rawProject.copy(name = resolvedName)
        } else {
            rawProject
        }
        val protectedPaths = buildSet {
            projects.value.mapNotNullTo(this) { it.lastExportPath?.takeIf { p -> p.isNotBlank() } }
            project.lastExportPath?.takeIf { it.isNotBlank() }?.let { add(it) }
        }
        videoExportManager.startExport(
            project = project,
            showWatermark = showWatermark,
            protectedExportPaths = protectedPaths
        ) { exportedPath ->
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
        if (_isSavingToGallery.value || state.savedToGalleryUri != null) return
        val projectName = _activeProject.value?.name ?: "NEXA17_Video"
        viewModelScope.launch {
            _isSavingToGallery.value = true
            try {
                val result = GallerySaver.saveMp4ToGallery(
                    context = appContext,
                    sourceFile = File(state.outputFilePath),
                    displayName = "${projectName}_${state.height}p"
                )
                result.onSuccess { uriStr ->
                    videoExportManager.markSavedToGallery(uriStr)
                    val msg = if (uriStr.startsWith("file://")) {
                        "Video guardado en la carpeta Movies/NEXA17 de la app."
                    } else {
                        "Video guardado en Galería (Movies/NEXA17)."
                    }
                    showMessage(msg)
                }.onFailure { err ->
                    showMessage("No se pudo guardar en Galería: ${err.localizedMessage ?: "error desconocido"}")
                }
            } finally {
                _isSavingToGallery.value = false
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

    fun checkForAppUpdates(silentOnError: Boolean = false) {
        if (_appUpdateState.value is AppUpdateState.Checking) return
        val existingMandatory = (_appUpdateState.value as? AppUpdateState.UpdateAvailable)
            ?.takeIf { it.isMandatory }
        viewModelScope.launch {
            if (!networkMonitor.isCurrentlyOnline()) {
                if (existingMandatory != null) {
                    _appUpdateState.value = existingMandatory
                    if (!silentOnError) {
                        showMessage("Sin conexión a Internet. Conéctate y actualiza NEXA17 para continuar.")
                    }
                } else if (!silentOnError) {
                    _appUpdateState.value = AppUpdateState.Error(
                        "Sin conexión a Internet. Conéctate para buscar actualizaciones."
                    )
                }
                return@launch
            }
            if (!silentOnError || existingMandatory == null) {
                _appUpdateState.value = AppUpdateState.Checking
            }
            val result = AppUpdateChecker.checkForUpdatesAutomatic(
                appContext = appContext,
                currentVersionName = BuildConfig.VERSION_NAME,
                currentVersionCode = BuildConfig.VERSION_CODE,
                fallbackRepoInput = settings.value.githubRepoSlug
            )
            when (result) {
                is AppUpdateState.UpdateAvailable -> {
                    settingsDataStore.saveMandatoryUpdateCache(result)
                    _appUpdateState.value = result
                }
                is AppUpdateState.UpToDate -> {
                    settingsDataStore.clearMandatoryUpdateCache()
                    _appUpdateState.value = if (silentOnError && existingMandatory == null) {
                        AppUpdateState.Idle
                    } else {
                        result
                    }
                }
                is AppUpdateState.Error -> {
                    if (existingMandatory != null) {
                        _appUpdateState.value = existingMandatory
                        if (!silentOnError) {
                            showMessage(result.message)
                        }
                    } else if (!silentOnError) {
                        _appUpdateState.value = result
                    } else {
                        _appUpdateState.value = AppUpdateState.Idle
                    }
                }
                else -> _appUpdateState.value = result
            }
        }
    }

    fun publishAppUpdateConfig(
        versionName: String,
        versionCode: Int,
        releaseNotes: String,
        releaseUrl: String,
        githubRepoSlug: String,
        isMandatory: Boolean = true
    ) {
        viewModelScope.launch {
            if (!networkMonitor.isCurrentlyOnline()) {
                showMessage("Necesitas conexión a Internet para publicar una actualización.")
                return@launch
            }
            val cleanSlug = AppUpdateChecker.normalizeRepoSlug(githubRepoSlug).orEmpty()
            if (cleanSlug.isNotBlank()) {
                settingsDataStore.updateSettings { it.copy(githubRepoSlug = cleanSlug) }
            }
            val result = AppUpdateChecker.publishAppUpdateConfig(
                appContext = appContext,
                latestVersionName = versionName,
                latestVersionCode = versionCode,
                releaseNotes = releaseNotes,
                releaseUrl = releaseUrl,
                githubRepoSlug = cleanSlug,
                isMandatory = isMandatory
            )
            result.onSuccess {
                showMessage(
                    if (isMandatory) {
                        "Actualización obligatoria v${versionName.trim()} publicada en la nube."
                    } else {
                        "Actualización v${versionName.trim()} publicada en la nube."
                    }
                )
                checkForAppUpdates(silentOnError = false)
            }.onFailure { err ->
                showMessage("No se pudo publicar: ${err.localizedMessage ?: "verifica permisos de administrador."}")
            }
        }
    }

    fun saveAdminGithubToken(token: String) {
        viewModelScope.launch {
            settingsDataStore.saveAdminGithubToken(token)
        }
    }

    fun completeNewUserGuide(uid: String, email: String?) {
        val keys = NexaOnboardingSteps.buildGuideAccountKeys(uid = uid, email = email)
        if (keys.isEmpty()) return
        viewModelScope.launch {
            settingsDataStore.markGuideCompletedForAccount(keys)
        }
    }

    fun inspectSelectedApkForUpload(uri: Uri) {
        viewModelScope.launch {
            _apkUploadState.value = ApkUploadUiState.PreparingApk("Leyendo metadatos del APK...")
            ApkReleaseUploader.inspectLocalApk(appContext, uri)
                .onSuccess { meta ->
                    _apkUploadState.value = ApkUploadUiState.Ready(meta)
                    showMessage("APK listo: ${meta.originalFileName} (v${meta.versionName} · Comp. ${meta.versionCode}).")
                }
                .onFailure { err ->
                    _apkUploadState.value = ApkUploadUiState.Error(
                        err.localizedMessage ?: "No se pudo leer el archivo APK seleccionado."
                    )
                }
        }
    }

    fun clearSelectedApkForUpload() {
        ApkReleaseUploader.clearCachedPendingApk(appContext)
        _apkUploadState.value = ApkUploadUiState.Idle
    }

    fun syncLatestGithubReleaseForAdmin(
        githubRepoSlug: String,
        onLoaded: (versionName: String, notes: String, releaseUrl: String) -> Unit
    ) {
        viewModelScope.launch {
            if (!networkMonitor.isCurrentlyOnline()) {
                showMessage("Necesitas conexión a Internet para consultar GitHub.")
                return@launch
            }
            val cleanSlug = AppUpdateChecker.normalizeRepoSlug(githubRepoSlug).orEmpty()
            if (cleanSlug.isBlank()) {
                showMessage("Ingresa un repositorio GitHub válido (ej. Axl-Tx0/Nexa17).")
                return@launch
            }
            settingsDataStore.updateSettings { it.copy(githubRepoSlug = cleanSlug) }
            ApkReleaseUploader.fetchLatestGitHubReleaseInfo(cleanSlug, BuildConfig.VERSION_NAME)
                .onSuccess { summary ->
                    onLoaded(summary.versionName, summary.releaseNotes, summary.apkDownloadUrl)
                    showMessage("Datos cargados desde GitHub (${summary.assetName.ifBlank { "v${summary.versionName}" }}).")
                }
                .onFailure { err ->
                    showMessage("No se pudo leer GitHub: ${err.localizedMessage ?: "error de red"}")
                }
        }
    }

    fun uploadApkAndPublishUpdate(
        versionName: String,
        versionCode: Int,
        releaseNotes: String,
        githubRepoSlug: String,
        githubToken: String,
        isMandatory: Boolean = true
    ) {
        val readyState = _apkUploadState.value as? ApkUploadUiState.Ready ?: run {
            showMessage("Selecciona primero el archivo .apk desde tu teléfono.")
            return
        }
        viewModelScope.launch {
            if (!networkMonitor.isCurrentlyOnline()) {
                _apkUploadState.value = ApkUploadUiState.Error("Sin conexión a Internet para subir el APK.")
                return@launch
            }
            val cleanToken = githubToken.trim()
            if (cleanToken.isNotBlank()) {
                settingsDataStore.saveAdminGithubToken(cleanToken)
            }
            val cleanSlug = AppUpdateChecker.normalizeRepoSlug(githubRepoSlug).orEmpty()
            if (cleanSlug.isNotBlank()) {
                settingsDataStore.updateSettings { it.copy(githubRepoSlug = cleanSlug) }
            }

            val apkInternalVersion = readyState.apk.versionName.trim().removePrefix("v").removePrefix("V")
            val typedVersion = versionName.trim().removePrefix("v").removePrefix("V")
            if (apkInternalVersion.isNotBlank() && typedVersion.isNotBlank() &&
                AppUpdateChecker.isRemoteVersionNewer(apkInternalVersion, typedVersion)
            ) {
                _apkUploadState.value = ApkUploadUiState.Error(
                    "El APK seleccionado es v$apkInternalVersion (Comp. ${readyState.apk.versionCode}), anterior a v$typedVersion. Exporta e importa el APK v$typedVersion antes de subirlo."
                )
                return@launch
            }

            _apkUploadState.value = ApkUploadUiState.Uploading(3, "Preparando subida a GitHub...")
            val uploadResult = ApkReleaseUploader.uploadApkToGitHubRelease(
                repoSlugInput = cleanSlug,
                githubToken = cleanToken,
                versionName = versionName,
                versionCode = versionCode,
                releaseNotes = releaseNotes,
                apkFile = readyState.apk.cachedFile,
                onProgress = { pct, status ->
                    _apkUploadState.value = ApkUploadUiState.Uploading(pct, status)
                }
            )

            uploadResult.onSuccess { directDownloadUrl ->
                val publishResult = AppUpdateChecker.publishAppUpdateConfig(
                    appContext = appContext,
                    latestVersionName = versionName,
                    latestVersionCode = versionCode,
                    releaseNotes = releaseNotes,
                    releaseUrl = directDownloadUrl,
                    githubRepoSlug = cleanSlug,
                    isMandatory = isMandatory
                )
                ApkReleaseUploader.clearCachedPendingApk(appContext)
                publishResult.onSuccess {
                    _apkUploadState.value = ApkUploadUiState.Completed(
                        versionName = versionName.trim().removePrefix("v").removePrefix("V"),
                        downloadUrl = directDownloadUrl
                    )
                    showMessage("APK subido y actualización v${versionName.trim()} publicada en la nube.")
                    checkForAppUpdates(silentOnError = false)
                }.onFailure { err ->
                    _apkUploadState.value = ApkUploadUiState.Error(
                        "El APK subió a GitHub, pero falló al publicar en Firestore: ${err.localizedMessage ?: "error"}"
                    )
                }
            }.onFailure { err ->
                _apkUploadState.value = ApkUploadUiState.Error(
                    err.localizedMessage ?: "Error al subir el APK a GitHub."
                )
            }
        }
    }

    fun refreshCacheSize() {
        viewModelScope.launch(Dispatchers.IO) {
            val exportsDir = File(appContext.filesDir, "exports")
            val orphanMediaBytes = computeOrphanedImportedMediaBytes()
            val size = calculateDirectorySize(appContext.cacheDir) +
                calculateDirectorySize(exportsDir) +
                orphanMediaBytes
            _cacheSizeBytes.value = size
        }
    }

    fun clearCache() {
        viewModelScope.launch(Dispatchers.IO) {
            appContext.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
            val exportsDir = File(appContext.filesDir, "exports")
            val activeExportPath = (exportState.value as? ExportUiState.Completed)?.outputFilePath
            val protectedExportPaths = buildSet {
                activeExportPath?.let { add(it) }
                val allSaved = runCatching { projectRepository.projects.first() }.getOrDefault(emptyList())
                allSaved.mapNotNullTo(this) { it.lastExportPath?.takeIf { p -> p.isNotBlank() } }
                _activeProject.value?.lastExportPath?.takeIf { it.isNotBlank() }?.let { add(it) }
            }
            val deletedExports = VideoExportManager.pruneOldExports(
                exportsDir = exportsDir,
                keepMaxFiles = 1,
                excludeFile = activeExportPath?.let { File(it) },
                excludeFiles = protectedExportPaths
            )
            // Remove legacy unused Whisper Tiny binary if present from earlier builds
            val legacyWhisper = File(File(appContext.filesDir, "offline_models"), "ggml-tiny.bin")
            if (legacyWhisper.exists()) {
                legacyWhisper.delete()
            }
            val deletedOrphans = cleanupOrphanedImportedMediaInternal()
            _cacheSizeBytes.value = calculateDirectorySize(appContext.cacheDir) +
                calculateDirectorySize(exportsDir) +
                computeOrphanedImportedMediaBytes()
            withContext(Dispatchers.Main) {
                val extras = buildList {
                    if (deletedExports > 0) add("$deletedExports MP4 antiguo(s)")
                    if (deletedOrphans > 0) add("$deletedOrphans archivo(s) multimedia huérfanos")
                }
                val suffix = if (extras.isEmpty()) "" else " (${extras.joinToString(", ")} eliminados)"
                showMessage("Caché temporal limpiada$suffix.")
            }
        }
    }

    private suspend fun cleanupOrphanedImportedMedia() {
        withContext(Dispatchers.IO) {
            cleanupOrphanedImportedMediaInternal()
            val exportsDir = File(appContext.filesDir, "exports")
            _cacheSizeBytes.value = calculateDirectorySize(appContext.cacheDir) +
                calculateDirectorySize(exportsDir) +
                computeOrphanedImportedMediaBytes()
        }
    }

    private suspend fun collectReferencedImportedMediaPaths(): Set<String> {
        val allSaved = runCatching { projectRepository.projects.first() }.getOrDefault(emptyList())
        val active = _activeProject.value
        val candidates = if (active != null) allSaved + active else allSaved
        val referenced = HashSet<String>()
        for (p in candidates) {
            listOfNotNull(p.videoUri, p.audioUri, p.backgroundImageUri).forEach { uriStr ->
                runCatching {
                    val parsed = Uri.parse(uriStr)
                    if (parsed.scheme == "file" && !parsed.path.isNullOrBlank()) {
                        referenced.add(File(parsed.path!!).canonicalPath)
                    }
                }
            }
        }
        return referenced
    }

    private suspend fun cleanupOrphanedImportedMediaInternal(): Int {
        val mediaDir = File(appContext.filesDir, "imported_media")
        if (!mediaDir.exists()) return 0
        val referenced = collectReferencedImportedMediaPaths()
        var deleted = 0
        mediaDir.listFiles()?.forEach { file ->
            if (file.isFile) {
                val canonical = runCatching { file.canonicalPath }.getOrNull() ?: return@forEach
                if (canonical !in referenced) {
                    if (file.delete()) deleted++
                }
            }
        }
        return deleted
    }

    private suspend fun computeOrphanedImportedMediaBytes(): Long {
        val mediaDir = File(appContext.filesDir, "imported_media")
        if (!mediaDir.exists()) return 0L
        val referenced = collectReferencedImportedMediaPaths()
        return mediaDir.listFiles()?.sumOf { file ->
            if (!file.isFile) return@sumOf 0L
            val canonical = runCatching { file.canonicalPath }.getOrNull() ?: return@sumOf 0L
            if (canonical !in referenced) file.length() else 0L
        } ?: 0L
    }

    private fun mutateActiveProject(transform: (VideoProject) -> VideoProject) {
        val current = _activeProject.value ?: return
        val updated = transform(current).copy(
            ownerUid = current.ownerUid.ifBlank { ownerUid },
            updatedAt = System.currentTimeMillis()
        )
        _activeProject.value = updated
        if (settings.value.autoSaveEnabled) {
            _hasUnsavedChanges.value = false
            viewModelScope.launch {
                val saved = projectRepository.saveProject(updated)
                scheduleCloudBackup(saved)
            }
        } else {
            _hasUnsavedChanges.value = true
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

class NexaViewModelFactory(
    private val application: Application,
    private val ownerUid: String = ""
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(NexaAppViewModel::class.java)) {
            return NexaAppViewModel(application, ownerUid) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
