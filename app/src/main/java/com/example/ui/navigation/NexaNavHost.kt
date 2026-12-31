package com.example.ui.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.core.AppUpdateState
import com.example.ui.components.MandatoryUpdateBlockingOverlay
import com.example.ui.components.NewUserOnboardingOverlay
import com.example.ui.components.NexaGuideTarget
import com.example.ui.components.NexaOnboardingSteps
import com.example.ui.screens.ExportScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ImportMediaScreen
import com.example.ui.screens.LyricsEditorScreen
import com.example.ui.screens.NewProjectScreen
import com.example.ui.screens.OfflineDownloadsScreen
import com.example.ui.screens.PreviewScreen
import com.example.ui.screens.ProjectsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SyncScreen
import com.example.ui.theme.NexaBrightCyan
import com.example.ui.theme.NexaHairlineBorder
import com.example.ui.theme.NexaIceGray
import com.example.ui.theme.NexaPureWhite
import com.example.ui.theme.NexaSkyAccent
import com.example.ui.theme.NexaSurfaceDark
import com.example.ui.theme.NexaSurfaceElevated
import com.example.ui.theme.NexaVoidBlack
import com.example.ui.viewmodel.NexaAccountUiState
import com.example.ui.viewmodel.NexaAppViewModel
import kotlinx.serialization.Serializable

// Type-safe routes for all 10 NEXA17 screens
@Serializable data object HomeRoute
@Serializable data object NewProjectRoute
@Serializable data object ImportMediaRoute
@Serializable data object LyricsEditorRoute
@Serializable data object SyncRoute
@Serializable data object PreviewRoute
@Serializable data object ExportRoute
@Serializable data object ProjectsRoute
@Serializable data object OfflineDownloadsRoute
@Serializable data object SettingsRoute

private data class TopLevelDestination(
    val route: Any,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
)

@Composable
fun Nexa17App(
    viewModel: NexaAppViewModel,
    accountState: NexaAccountUiState = NexaAccountUiState(isInitializing = false),
    onSignOut: () -> Unit = {}
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val activeProject by viewModel.activeProject.collectAsStateWithLifecycle()
    val offlineModels by viewModel.offlineModels.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val syncState by viewModel.syncState.collectAsStateWithLifecycle()
    val exportState by viewModel.exportState.collectAsStateWithLifecycle()
    val isProbingMedia by viewModel.isProbingMedia.collectAsStateWithLifecycle()
    val isTranslating by viewModel.isTranslating.collectAsStateWithLifecycle()
    val cacheSizeBytes by viewModel.cacheSizeBytes.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val canUndoSync by viewModel.canUndoSync.collectAsStateWithLifecycle()
    val canRedoSync by viewModel.canRedoSync.collectAsStateWithLifecycle()
    val isSavingToGallery by viewModel.isSavingToGallery.collectAsStateWithLifecycle()
    val appUpdateState by viewModel.appUpdateState.collectAsStateWithLifecycle()
    val waveformPeaks by viewModel.waveformPeaks.collectAsStateWithLifecycle()
    val cloudBackedProjectIds by viewModel.cloudBackedProjectIds.collectAsStateWithLifecycle()
    val isTranscribingAudio by viewModel.isTranscribingAudio.collectAsStateWithLifecycle()
    val transcriptionStatus by viewModel.transcriptionStatus.collectAsStateWithLifecycle()
    val translationStatus by viewModel.translationStatus.collectAsStateWithLifecycle()
    val lyricsSearchState by viewModel.lyricsSearchState.collectAsStateWithLifecycle()
    val adminGithubToken by viewModel.adminGithubToken.collectAsStateWithLifecycle()
    val customPresets by viewModel.customPresets.collectAsStateWithLifecycle()
    val hasUnsavedChanges by viewModel.hasUnsavedChanges.collectAsStateWithLifecycle()
    val apkUploadState by viewModel.apkUploadState.collectAsStateWithLifecycle()
    val completedGuideKeys by viewModel.completedGuideAccountKeys.collectAsStateWithLifecycle()
    var showUnsavedHomeDialog by remember { mutableStateOf(false) }

    val guideTargetBounds = remember { mutableStateMapOf<NexaGuideTarget, Rect>() }
    val registerGuideTargetBounds: (NexaGuideTarget, Rect) -> Unit = remember {
        { target, rect ->
            val old = guideTargetBounds[target]
            if (old == null ||
                kotlin.math.abs(old.left - rect.left) > 1f ||
                kotlin.math.abs(old.top - rect.top) > 1f ||
                kotlin.math.abs(old.right - rect.right) > 1f ||
                kotlin.math.abs(old.bottom - rect.bottom) > 1f
            ) {
                guideTargetBounds[target] = rect
            }
        }
    }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    val topLevelTabs = remember {
        listOf(
            TopLevelDestination(HomeRoute, R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home, "nav_tab_home"),
            TopLevelDestination(ProjectsRoute, R.string.nav_projects, Icons.Filled.Folder, Icons.Outlined.Folder, "nav_tab_projects"),
            TopLevelDestination(SettingsRoute, R.string.nav_settings, Icons.Filled.Settings, Icons.Outlined.Settings, "nav_tab_settings")
        )
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val isHomeRoute = currentDestination != null && currentDestination.hasRoute<HomeRoute>()
    val showBottomBar = currentDestination != null && (
        isHomeRoute ||
            currentDestination.hasRoute<ProjectsRoute>() ||
            currentDestination.hasRoute<SettingsRoute>()
        )

    fun navigateToTopLevel(route: Any) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun navigateToWorkflowStep(step: Int) {
        val target: Any = when (step) {
            1 -> ImportMediaRoute
            2 -> LyricsEditorRoute
            3 -> SyncRoute
            4 -> PreviewRoute
            5 -> ExportRoute
            else -> ImportMediaRoute
        }
        navController.navigate(target) {
            launchSingleTop = true
        }
    }

    fun handleGoHome() {
        if (!settings.autoSaveEnabled && hasUnsavedChanges) {
            showUnsavedHomeDialog = true
        } else {
            navController.popBackStack(HomeRoute, inclusive = false)
        }
    }

    if (showUnsavedHomeDialog) {
        AlertDialog(
            onDismissRequest = { showUnsavedHomeDialog = false },
            containerColor = NexaSurfaceElevated,
            title = { Text("Cambios sin guardar", color = NexaPureWhite) },
            text = {
                Text(
                    "Tienes el guardado automático desactivado y cambios pendientes en este proyecto. ¿Qué deseas hacer antes de volver a Inicio?",
                    color = NexaIceGray
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showUnsavedHomeDialog = false
                        viewModel.saveActiveProjectManually {
                            navController.popBackStack(HomeRoute, inclusive = false)
                        }
                    },
                    modifier = Modifier.testTag("unsaved_dialog_save_and_exit")
                ) {
                    Text("Guardar y salir", color = NexaBrightCyan, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            showUnsavedHomeDialog = false
                            viewModel.discardUnsavedChanges {
                                navController.popBackStack(HomeRoute, inclusive = false)
                            }
                        },
                        modifier = Modifier.testTag("unsaved_dialog_discard")
                    ) {
                        Text("Salir sin guardar", color = NexaIceGray)
                    }
                    TextButton(onClick = { showUnsavedHomeDialog = false }) {
                        Text("Cancelar", color = NexaIceGray)
                    }
                }
            }
        )
    }

    fun openLatestProjectAt(targetRoute: Any, emptyHint: String) {
        val current = activeProject
        when {
            current != null -> {
                navController.navigate(targetRoute) { launchSingleTop = true }
            }
            projects.isNotEmpty() -> {
                viewModel.openProject(projects.first().id) {
                    navController.navigate(targetRoute) { launchSingleTop = true }
                }
            }
            else -> {
                viewModel.showMessage(emptyHint)
                navController.navigate(NewProjectRoute) { launchSingleTop = true }
            }
        }
    }

    val activeUid = accountState.currentUser?.uid.orEmpty()
    val activeEmail = accountState.currentUser?.email ?: accountState.profile?.email
    val mandatoryUpdate = (appUpdateState as? AppUpdateState.UpdateAvailable)
        ?.takeIf { it.isMandatory }
    val shouldShowNewUserGuide = NexaOnboardingSteps.shouldShowGuide(
        isAdmin = accountState.isAdmin,
        isInitializing = accountState.isInitializing,
        uid = activeUid,
        email = activeEmail,
        completedKeys = completedGuideKeys
    ) && isHomeRoute && mandatoryUpdate == null
    val onboardingSteps = remember { NexaOnboardingSteps.defaultSteps }
    var onboardingStepIndex by remember(activeUid) { mutableIntStateOf(0) }
    val activeGuideTarget = if (shouldShowNewUserGuide) {
        onboardingSteps.getOrNull(onboardingStepIndex.coerceIn(0, onboardingSteps.lastIndex))?.target
    } else {
        null
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = NexaVoidBlack,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = NexaSurfaceDark,
                    contentColor = NexaPureWhite,
                    actionColor = NexaBrightCyan
                )
            }
        },
        bottomBar = {
            if (showBottomBar) {
                NexaBottomNavigationBar(
                    tabs = topLevelTabs,
                    isSelected = { route ->
                        when (route) {
                            HomeRoute -> currentDestination.hasRoute<HomeRoute>()
                            ProjectsRoute -> currentDestination.hasRoute<ProjectsRoute>()
                            SettingsRoute -> currentDestination.hasRoute<SettingsRoute>()
                            else -> false
                        }
                    },
                    onSelectTab = ::navigateToTopLevel,
                    onRegisterGuideTargetBounds = registerGuideTargetBounds
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = if (isHomeRoute) 0.dp else innerPadding.calculateBottomPadding())
        ) {
            NavHost(
                navController = navController,
                startDestination = HomeRoute
            ) {
                // 1. Inicio
                composable<HomeRoute> {
                    HomeScreen(
                        projects = projects,
                        offlineModels = offlineModels,
                        settings = settings,
                        isOnline = isOnline,
                        onCreateNewProject = { navController.navigate(NewProjectRoute) },
                        onOpenProject = { project ->
                            viewModel.openProject(project.id) { loaded ->
                                val nextRoute: Any = when {
                                    loaded.effectiveAudioUri == null -> ImportMediaRoute
                                    loaded.rawLyrics.isBlank() -> LyricsEditorRoute
                                    !loaded.isSynced -> SyncRoute
                                    else -> PreviewRoute
                                }
                                navController.navigate(nextRoute)
                            }
                        },
                        onOpenProjectStyles = { project ->
                            viewModel.openProject(project.id) {
                                navController.navigate(LyricsEditorRoute) { launchSingleTop = true }
                            }
                        },
                        onDuplicateProject = viewModel::duplicateProject,
                        onDeleteProject = viewModel::deleteProject,
                        onOpenAllProjects = { navigateToTopLevel(ProjectsRoute) },
                        onQuickSync = {
                            openLatestProjectAt(
                                targetRoute = SyncRoute,
                                emptyHint = "Crea un proyecto para sincronizar tu letra con la voz."
                            )
                        },
                        onQuickStyles = {
                            openLatestProjectAt(
                                targetRoute = LyricsEditorRoute,
                                emptyHint = "Crea un proyecto para explorar los 1,050 estilos y efectos."
                            )
                        },
                        onQuickExport = {
                            openLatestProjectAt(
                                targetRoute = ExportRoute,
                                emptyHint = "Crea un proyecto antes de exportar tu video en MP4."
                            )
                        },
                        onOpenOfflineDownloads = { navigateToTopLevel(OfflineDownloadsRoute) },
                        onOpenSettings = { navigateToTopLevel(SettingsRoute) },
                        activeGuideTarget = activeGuideTarget,
                        onRegisterGuideTargetBounds = registerGuideTargetBounds
                    )
                }

                // 2. Nuevo proyecto
                composable<NewProjectRoute> {
                    NewProjectScreen(
                        defaults = settings,
                        onBack = { navController.popBackStack() },
                        onCreateProject = { name, aspect, preset, quality ->
                            viewModel.createProject(name, aspect, preset, quality) {
                                navController.navigate(ImportMediaRoute) {
                                    popUpTo(NewProjectRoute) { inclusive = true }
                                }
                            }
                        }
                    )
                }

                // 3. Importación de video y audio
                composable<ImportMediaRoute> {
                    val current = activeProject
                    if (current == null) {
                        LaunchedEffect(Unit) { navController.popBackStack(HomeRoute, false) }
                    } else {
                        ImportMediaScreen(
                            project = current,
                            isProbing = isProbingMedia,
                            waveformPeaks = waveformPeaks,
                            onBack = { navController.popBackStack() },
                            onStepNavigate = ::navigateToWorkflowStep,
                            onVideoPicked = viewModel::importVideoUri,
                            onAudioPicked = viewModel::importAudioUri,
                            onBackgroundImagePicked = viewModel::importBackgroundImageUri,
                            onClearVideo = viewModel::clearVideo,
                            onClearAudio = viewModel::clearAudio,
                            onClearBackgroundImage = viewModel::clearBackgroundImage,
                            onToggleUseOriginalAudio = viewModel::setUseOriginalAudio,
                            onUpdateTrimRange = viewModel::updateTrimRange,
                            onResetTrimRange = viewModel::resetTrimRange,
                            autoSaveEnabled = settings.autoSaveEnabled,
                            onManualSave = viewModel::saveActiveProjectManually,
                            onContinueToLyrics = { navController.navigate(LyricsEditorRoute) },
                            onGoHome = ::handleGoHome
                        )
                    }
                }

                // 4. Editor de letras y estilos
                composable<LyricsEditorRoute> {
                    val current = activeProject
                    if (current == null) {
                        LaunchedEffect(Unit) { navController.popBackStack(HomeRoute, false) }
                    } else {
                        LyricsEditorScreen(
                            project = current,
                            isOnline = isOnline,
                            isTranslating = isTranslating,
                            isTranscribingAudio = isTranscribingAudio,
                            translationStatusMessage = translationStatus,
                            transcriptionStatusMessage = transcriptionStatus,
                            lyricsSearchState = lyricsSearchState,
                            waveformPeaks = waveformPeaks,
                            showWatermark = accountState.showNexaWatermark,
                            onBack = { navController.popBackStack() },
                            onStepNavigate = ::navigateToWorkflowStep,
                            onUpdateLyrics = viewModel::updateRawLyrics,
                            onUpdateSpanishLyrics = viewModel::updateSpanishLyrics,
                            onTranslateToSpanish = viewModel::translateLyricsToSpanishWithAi,
                            onTranscribeAudio = viewModel::transcribeAudioLyricsWithAi,
                            onSearchOnlineLyrics = viewModel::searchOnlineLyrics,
                            onSelectOnlineLyrics = viewModel::applyOnlineLyricCandidate,
                            onClearLyricsSearch = viewModel::clearLyricsSearchState,
                            onApplyEditedLyricsKeepingTiming = viewModel::applyEditedLyricsKeepingTiming,
                            onApplyPreset = viewModel::applySubtitlePreset,
                            onUpdateStyle = viewModel::updateSubtitleStyle,
                            onUpdateAspectRatio = viewModel::updateAspectRatio,
                            onUpdateVideoFitMode = viewModel::updateVideoFitMode,
                            favoriteStyleIds = settings.favoriteStyleIds,
                            recentStyleIds = settings.recentStyleIds,
                            onToggleFavoriteStyle = viewModel::toggleFavoriteStyle,
                            onRecordRecentStyle = viewModel::recordRecentStyle,
                            autoSaveEnabled = settings.autoSaveEnabled,
                            onManualSave = viewModel::saveActiveProjectManually,
                            onImportLyricsFile = viewModel::importLyricsFileContent,
                            customPresets = customPresets,
                            onSaveCustomPreset = viewModel::saveCurrentStyleAsCustomPreset,
                            onApplyCustomPreset = viewModel::applyCustomPreset,
                            onDeleteCustomPreset = viewModel::deleteCustomPreset,
                            onProceedToSync = { navController.navigate(SyncRoute) },
                            onGoHome = ::handleGoHome
                        )
                    }
                }

                // 5. Sincronización inteligente y manual
                composable<SyncRoute> {
                    val current = activeProject
                    if (current == null) {
                        LaunchedEffect(Unit) { navController.popBackStack(HomeRoute, false) }
                    } else {
                        SyncScreen(
                            project = current,
                            isOnline = isOnline,
                            offlineModels = offlineModels,
                            syncState = syncState,
                            waveformPeaks = waveformPeaks,
                            onBack = { navController.popBackStack() },
                            onStepNavigate = ::navigateToWorkflowStep,
                            onChangeGranularity = viewModel::updateSyncGranularity,
                            onRunAutoSync = viewModel::runIntelligentSync,
                            onCancelSync = viewModel::cancelSync,
                            onUpdatePhraseTiming = viewModel::updatePhraseTiming,
                            onUpdateWordTiming = viewModel::updateWordTiming,
                            onUpdateTranslationWordTiming = viewModel::updateTranslationWordTiming,
                            onSaveTapSyncedPhrases = viewModel::applyManualTapSyncedPhrases,
                            onApplyEditedLyricsKeepingTiming = viewModel::applyEditedLyricsKeepingTiming,
                            onShiftAllPhrases = viewModel::shiftAllPhrasesTiming,
                            canUndoSync = canUndoSync,
                            canRedoSync = canRedoSync,
                            onUndoSync = viewModel::undoSyncChange,
                            onRedoSync = viewModel::redoSyncChange,
                            onClearSync = viewModel::clearSynchronization,
                            onEditPhraseText = viewModel::updatePhraseText,
                            onDeletePhrase = viewModel::deletePhrase,
                            onSplitPhrase = viewModel::splitPhrase,
                            onMergePhraseWithNext = viewModel::mergePhraseWithNext,
                            autoSaveEnabled = settings.autoSaveEnabled,
                            onManualSave = viewModel::saveActiveProjectManually,
                            onOpenOfflineDownloads = { navController.navigate(OfflineDownloadsRoute) },
                            onProceedToPreview = { navController.navigate(PreviewRoute) },
                            onGoHome = ::handleGoHome
                        )
                    }
                }

                // 6. Vista previa
                composable<PreviewRoute> {
                    val current = activeProject
                    if (current == null) {
                        LaunchedEffect(Unit) { navController.popBackStack(HomeRoute, false) }
                    } else {
                        PreviewScreen(
                            project = current,
                            showWatermark = accountState.showNexaWatermark,
                            waveformPeaks = waveformPeaks,
                            onBack = { navController.popBackStack() },
                            onStepNavigate = ::navigateToWorkflowStep,
                            onApplyPreset = viewModel::applySubtitlePreset,
                            onUpdateStyle = viewModel::updateSubtitleStyle,
                            onUpdateAspectRatio = viewModel::updateAspectRatio,
                            onUpdateVideoFitMode = viewModel::updateVideoFitMode,
                            favoriteStyleIds = settings.favoriteStyleIds,
                            recentStyleIds = settings.recentStyleIds,
                            onToggleFavoriteStyle = viewModel::toggleFavoriteStyle,
                            onRecordRecentStyle = viewModel::recordRecentStyle,
                            autoSaveEnabled = settings.autoSaveEnabled,
                            onManualSave = viewModel::saveActiveProjectManually,
                            onProceedToExport = { navController.navigate(ExportRoute) },
                            onGoHome = ::handleGoHome
                        )
                    }
                }

                // 7. Exportación MP4
                composable<ExportRoute> {
                    val current = activeProject
                    if (current == null) {
                        LaunchedEffect(Unit) { navController.popBackStack(HomeRoute, false) }
                    } else {
                        ExportScreen(
                            project = current,
                            exportState = exportState,
                            onBack = { navController.popBackStack() },
                            onStepNavigate = ::navigateToWorkflowStep,
                            onSelectQuality = viewModel::updateExportQuality,
                            onSelectAspectRatio = viewModel::updateAspectRatio,
                            onSelectVideoFitMode = viewModel::updateVideoFitMode,
                            onUpdateAudioMix = viewModel::updateAudioMix,
                            onStartExport = { viewModel.startExport(showWatermark = accountState.showNexaWatermark) },
                            onCancelExport = viewModel::cancelExport,
                            onSaveToGallery = viewModel::saveExportToGallery,
                            isSavingToGallery = isSavingToGallery,
                            onBuildShareIntent = viewModel::buildShareIntent,
                            onExportSubtitles = viewModel::exportSubtitlesToDownloads,
                            onBuildSubtitleShareIntent = viewModel::buildSubtitleShareIntent,
                            onCreateNewProject = {
                                navController.navigate(NewProjectRoute) {
                                    popUpTo<HomeRoute> { inclusive = false }
                                    launchSingleTop = true
                                }
                            },
                            onGoHome = ::handleGoHome
                        )
                    }
                }

                // 8. Proyectos guardados
                composable<ProjectsRoute> {
                    ProjectsScreen(
                        projects = projects,
                        autoSaveEnabled = settings.autoSaveEnabled,
                        cloudBackedProjectIds = cloudBackedProjectIds,
                        onCreateProject = { navController.navigate(NewProjectRoute) },
                        onOpenProject = { project ->
                            viewModel.openProject(project.id) { loaded ->
                                val nextRoute: Any = when {
                                    loaded.effectiveAudioUri == null -> ImportMediaRoute
                                    loaded.rawLyrics.isBlank() -> LyricsEditorRoute
                                    !loaded.isSynced -> SyncRoute
                                    else -> PreviewRoute
                                }
                                navController.navigate(nextRoute)
                            }
                        },
                        onRenameProject = viewModel::renameProject,
                        onDuplicateProject = viewModel::duplicateProject,
                        onDeleteProject = viewModel::deleteProject
                    )
                }

                // 9. Descargas offline
                composable<OfflineDownloadsRoute> {
                    OfflineDownloadsScreen(
                        models = offlineModels,
                        isOnline = isOnline,
                        onBack = if (!showBottomBar) {
                            { navController.popBackStack() }
                        } else null,
                        onDownloadModel = viewModel::downloadOfflineModel,
                        onCancelDownload = viewModel::cancelOfflineModelDownload,
                        onDeleteModel = viewModel::deleteOfflineModel
                    )
                }

                // 10. Configuración
                composable<SettingsRoute> {
                    SettingsScreen(
                        settings = settings,
                        cacheSizeBytes = cacheSizeBytes,
                        accountState = accountState,
                        appUpdateState = appUpdateState,
                        adminGithubToken = adminGithubToken,
                        apkUploadState = apkUploadState,
                        onCheckForUpdates = { viewModel.checkForAppUpdates(silentOnError = false) },
                        onPublishAppUpdate = viewModel::publishAppUpdateConfig,
                        onSaveAdminGithubToken = viewModel::saveAdminGithubToken,
                        onInspectLocalApk = viewModel::inspectSelectedApkForUpload,
                        onClearSelectedApk = viewModel::clearSelectedApkForUpload,
                        onSyncLatestGithubRelease = viewModel::syncLatestGithubReleaseForAdmin,
                        onUploadApkAndPublish = viewModel::uploadApkAndPublishUpdate,
                        onUpdateSettings = viewModel::updateSettings,
                        onRefreshCache = viewModel::refreshCacheSize,
                        onClearCache = viewModel::clearCache,
                        onSignOut = onSignOut
                    )
                }
            }
        }
        }

        if (shouldShowNewUserGuide) {
            NewUserOnboardingOverlay(
                currentStepIndex = onboardingStepIndex,
                steps = onboardingSteps,
                targetBoundsMap = guideTargetBounds,
                onAcceptStep = {
                    if (onboardingStepIndex < onboardingSteps.lastIndex) {
                        onboardingStepIndex += 1
                    } else {
                        viewModel.completeNewUserGuide(uid = activeUid, email = activeEmail)
                    }
                },
                onSkipGuide = {
                    viewModel.completeNewUserGuide(uid = activeUid, email = activeEmail)
                }
            )
        }

        if (mandatoryUpdate != null) {
            MandatoryUpdateBlockingOverlay(
                update = mandatoryUpdate,
                isAdmin = accountState.isAdmin,
                githubRepoSlug = settings.githubRepoSlug,
                statusMessage = snackbarMessage,
                onRecheckUpdates = { viewModel.checkForAppUpdates(silentOnError = false) },
                onAdminPublishUpdate = viewModel::publishAppUpdateConfig
            )
        }
    }
}

@Composable
private fun NexaBottomNavigationBar(
    tabs: List<TopLevelDestination>,
    isSelected: (Any) -> Boolean,
    onSelectTab: (Any) -> Unit,
    onRegisterGuideTargetBounds: (NexaGuideTarget, Rect) -> Unit = { _, _ -> }
) {
    val dockShape = RoundedCornerShape(22.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 12.dp)
    ) {
        Surface(
            shape = dockShape,
            color = Color.Transparent,
            shadowElevation = 12.dp,
            border = BorderStroke(1.dp, NexaHairlineBorder.copy(alpha = 0.85f)),
            modifier = Modifier
                .fillMaxWidth()
                .clip(dockShape)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF0E1626).copy(alpha = 0.94f),
                            Color(0xFF080E1A).copy(alpha = 0.96f)
                        )
                    )
                )
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .padding(horizontal = 10.dp)
            ) {
                tabs.forEach { tab ->
                    val selected = isSelected(tab.route)
                    val label = stringResource(tab.labelRes)
                    val contentColor by animateColorAsState(
                        targetValue = if (selected) NexaSkyAccent else NexaPureWhite.copy(alpha = 0.82f),
                        animationSpec = tween(180),
                        label = "nav_tab_color"
                    )
                    val indicatorWidth by animateDpAsState(
                        targetValue = if (selected) 46.dp else 0.dp,
                        animationSpec = tween(220),
                        label = "nav_tab_indicator"
                    )

                    val guideTarget = when (tab.route) {
                        ProjectsRoute -> NexaGuideTarget.NAV_PROJECTS
                        SettingsRoute -> NexaGuideTarget.NAV_SETTINGS
                        else -> null
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(64.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectTab(tab.route) }
                            .then(
                                if (guideTarget != null) {
                                    Modifier.onGloballyPositioned { coords ->
                                        onRegisterGuideTargetBounds(guideTarget, coords.boundsInRoot())
                                    }
                                } else {
                                    Modifier
                                }
                            )
                            .testTag(tab.tag)
                    ) {
                        Spacer(modifier = Modifier.weight(1f))
                        Icon(
                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = label,
                            tint = contentColor,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                letterSpacing = 0.2.sp
                            ),
                            color = contentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        Box(
                            modifier = Modifier
                                .width(indicatorWidth)
                                .height(3.dp)
                                .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                                .background(NexaSkyAccent)
                        )
                    }
                }
            }
        }
    }
}
