package com.example.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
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
import com.example.ui.theme.NexaDeepBlack
import com.example.ui.theme.NexaElectricBlue
import com.example.ui.theme.NexaIceGray
import com.example.ui.theme.NexaPureWhite
import com.example.ui.theme.NexaSurfaceDark
import com.example.ui.theme.NexaVoidBlack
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
fun Nexa17App(viewModel: NexaAppViewModel) {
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
            TopLevelDestination(OfflineDownloadsRoute, R.string.nav_downloads, Icons.Filled.CloudDownload, Icons.Outlined.CloudDownload, "nav_tab_offline"),
            TopLevelDestination(SettingsRoute, R.string.nav_settings, Icons.Filled.Settings, Icons.Outlined.Settings, "nav_tab_settings")
        )
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val showBottomBar = currentDestination != null && (
        currentDestination.hasRoute<HomeRoute>() ||
            currentDestination.hasRoute<ProjectsRoute>() ||
            currentDestination.hasRoute<OfflineDownloadsRoute>() ||
            currentDestination.hasRoute<SettingsRoute>()
        )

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
                NavigationBar(
                    containerColor = NexaDeepBlack,
                    contentColor = NexaPureWhite
                ) {
                    topLevelTabs.forEach { tab ->
                        val selected = when (tab.route) {
                            HomeRoute -> currentDestination?.hasRoute<HomeRoute>() == true
                            ProjectsRoute -> currentDestination?.hasRoute<ProjectsRoute>() == true
                            OfflineDownloadsRoute -> currentDestination?.hasRoute<OfflineDownloadsRoute>() == true
                            SettingsRoute -> currentDestination?.hasRoute<SettingsRoute>() == true
                            else -> false
                        }
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = stringResource(tab.labelRes)
                                )
                            },
                            label = { Text(stringResource(tab.labelRes)) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = NexaPureWhite,
                                selectedTextColor = NexaBrightCyan,
                                indicatorColor = NexaElectricBlue.copy(alpha = 0.28f),
                                unselectedIconColor = NexaIceGray,
                                unselectedTextColor = NexaIceGray
                            ),
                            modifier = Modifier.testTag(tab.tag)
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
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
                        onOpenAllProjects = {
                            navController.navigate(ProjectsRoute) { launchSingleTop = true }
                        },
                        onOpenOfflineDownloads = {
                            navController.navigate(OfflineDownloadsRoute) { launchSingleTop = true }
                        },
                        onOpenSettings = {
                            navController.navigate(SettingsRoute) { launchSingleTop = true }
                        }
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
                            onContinueToLyrics = { navController.navigate(LyricsEditorRoute) }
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
                            onBack = { navController.popBackStack() },
                            onStepNavigate = ::navigateToWorkflowStep,
                            onUpdateLyrics = viewModel::updateRawLyrics,
                            onUpdateSpanishLyrics = viewModel::updateSpanishLyrics,
                            onTranslateToSpanish = viewModel::translateLyricsToSpanishWithAi,
                            onApplyPreset = viewModel::applySubtitlePreset,
                            onUpdateStyle = viewModel::updateSubtitleStyle,
                            onUpdateAspectRatio = viewModel::updateAspectRatio,
                            favoriteStyleIds = settings.favoriteStyleIds,
                            recentStyleIds = settings.recentStyleIds,
                            onToggleFavoriteStyle = viewModel::toggleFavoriteStyle,
                            onRecordRecentStyle = viewModel::recordRecentStyle,
                            onProceedToSync = { navController.navigate(SyncRoute) }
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
                            onBack = { navController.popBackStack() },
                            onStepNavigate = ::navigateToWorkflowStep,
                            onChangeGranularity = viewModel::updateSyncGranularity,
                            onRunAutoSync = viewModel::runIntelligentSync,
                            onCancelSync = viewModel::cancelSync,
                            onUpdatePhraseTiming = viewModel::updatePhraseTiming,
                            onUpdateWordTiming = viewModel::updateWordTiming,
                            onUpdateTranslationWordTiming = viewModel::updateTranslationWordTiming,
                            onSaveTapSyncedPhrases = viewModel::applyManualTapSyncedPhrases,
                            onShiftAllPhrases = viewModel::shiftAllPhrasesTiming,
                            canUndoSync = canUndoSync,
                            canRedoSync = canRedoSync,
                            onUndoSync = viewModel::undoSyncChange,
                            onRedoSync = viewModel::redoSyncChange,
                            onClearSync = viewModel::clearSynchronization,
                            onOpenOfflineDownloads = { navController.navigate(OfflineDownloadsRoute) },
                            onProceedToPreview = { navController.navigate(PreviewRoute) }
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
                            onBack = { navController.popBackStack() },
                            onStepNavigate = ::navigateToWorkflowStep,
                            onApplyPreset = viewModel::applySubtitlePreset,
                            onUpdateStyle = viewModel::updateSubtitleStyle,
                            onUpdateAspectRatio = viewModel::updateAspectRatio,
                            favoriteStyleIds = settings.favoriteStyleIds,
                            recentStyleIds = settings.recentStyleIds,
                            onToggleFavoriteStyle = viewModel::toggleFavoriteStyle,
                            onRecordRecentStyle = viewModel::recordRecentStyle,
                            onProceedToExport = { navController.navigate(ExportRoute) }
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
                            onStartExport = viewModel::startExport,
                            onCancelExport = viewModel::cancelExport,
                            onSaveToGallery = viewModel::saveExportToGallery,
                            onBuildShareIntent = viewModel::buildShareIntent,
                            onExportSubtitles = viewModel::exportSubtitlesToDownloads,
                            onBuildSubtitleShareIntent = viewModel::buildSubtitleShareIntent
                        )
                    }
                }

                // 8. Proyectos guardados
                composable<ProjectsRoute> {
                    ProjectsScreen(
                        projects = projects,
                        autoSaveEnabled = settings.autoSaveEnabled,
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
                        onUpdateSettings = viewModel::updateSettings,
                        onRefreshCache = viewModel::refreshCacheSize,
                        onClearCache = viewModel::clearCache
                    )
                }
            }
        }
    }
}
