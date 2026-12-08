package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.AppSettings
import com.example.domain.model.OfflineModelPack
import com.example.domain.model.OfflineModelStatus
import com.example.domain.model.VideoProject
import com.example.ui.components.HomeHeroHeader
import com.example.ui.components.PrimaryCreateProjectButton
import com.example.ui.components.PromoShowcaseBanner
import com.example.ui.components.QuickActionTile
import com.example.ui.components.RecentProjectRowCard
import com.example.ui.components.ServiceStatusCard
import com.example.ui.components.resolveServiceStatusDisplay
import com.example.ui.theme.NexaCardNavyBottom
import com.example.ui.theme.NexaCardNavyTop
import com.example.ui.theme.NexaElectricBlue
import com.example.ui.theme.NexaErrorRed
import com.example.ui.theme.NexaHairlineBorder
import com.example.ui.theme.NexaIceGray
import com.example.ui.theme.NexaNavyCanvas
import com.example.ui.theme.NexaPureWhite
import com.example.ui.theme.NexaSkyAccent
import com.example.ui.theme.NexaSurfaceDark

@Composable
fun HomeScreen(
    projects: List<VideoProject>,
    offlineModels: List<OfflineModelPack>,
    settings: AppSettings,
    isOnline: Boolean,
    onCreateNewProject: () -> Unit,
    onOpenProject: (VideoProject) -> Unit,
    onOpenProjectStyles: (VideoProject) -> Unit,
    onDuplicateProject: (VideoProject) -> Unit,
    onDeleteProject: (String) -> Unit,
    onOpenAllProjects: () -> Unit,
    onQuickSync: () -> Unit,
    onQuickStyles: () -> Unit,
    onQuickExport: () -> Unit,
    onOpenOfflineDownloads: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val installedOfflineCount = remember(offlineModels) {
        offlineModels.count { it.status == OfflineModelStatus.INSTALLED }
    }
    val serviceStatus = remember(
        isOnline,
        settings.syncPreference,
        settings.customAlignmentServerUrl,
        installedOfflineCount
    ) {
        resolveServiceStatusDisplay(
            isOnline = isOnline,
            syncPreference = settings.syncPreference,
            customServerUrl = settings.customAlignmentServerUrl,
            installedOfflineCount = installedOfflineCount
        )
    }

    var projectPendingDelete by remember { mutableStateOf<VideoProject?>(null) }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = Modifier
            .fillMaxSize()
            .background(NexaNavyCanvas)
    ) {
        LazyColumn(
            contentPadding = PaddingValues(bottom = 24.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .testTag("home_screen")
        ) {
            // 1. Header with official N17 logo, NEXA17 wordmark, CREATE • SYNC • EXPORT, and Settings access
            item(key = "home_hero_header") {
                HomeHeroHeader(onOpenSettings = onOpenSettings)
            }

            // 2. Real Service Status Card (AI Cloud / Local VAD / Offline status)
            item(key = "home_service_status") {
                ServiceStatusCard(
                    status = serviceStatus,
                    onClick = {
                        if (!isOnline && installedOfflineCount == 0) {
                            onOpenOfflineDownloads()
                        } else {
                            onOpenSettings()
                        }
                    },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            item { Spacer(modifier = Modifier.height(14.dp)) }

            // 3. Primary Hero CTA: CREAR NUEVO PROYECTO
            item(key = "home_primary_cta") {
                PrimaryCreateProjectButton(
                    onClick = onCreateNewProject,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            item { Spacer(modifier = Modifier.height(14.dp)) }

            // 4. 2x2 Quick Access Grid (Mis Proyectos, Sincronizar, Estilos, Exportar)
            item(key = "home_quick_grid_row_1") {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    QuickActionTile(
                        icon = Icons.Rounded.VideoLibrary,
                        title = stringResource(R.string.home_quick_projects_title),
                        subtitle = stringResource(R.string.home_quick_projects_sub),
                        onClick = onOpenAllProjects,
                        testTagName = "home_quick_projects",
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        icon = Icons.Rounded.Sync,
                        title = stringResource(R.string.home_quick_sync_title),
                        subtitle = stringResource(R.string.home_quick_sync_sub),
                        onClick = onQuickSync,
                        testTagName = "home_quick_sync",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }

            item(key = "home_quick_grid_row_2") {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    QuickActionTile(
                        icon = Icons.Rounded.Star,
                        title = stringResource(R.string.home_quick_styles_title),
                        subtitle = stringResource(R.string.home_quick_styles_sub),
                        onClick = onQuickStyles,
                        testTagName = "home_quick_styles",
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        icon = Icons.Rounded.CloudUpload,
                        title = stringResource(R.string.home_quick_export_title),
                        subtitle = stringResource(R.string.home_quick_export_sub),
                        onClick = onQuickExport,
                        testTagName = "home_quick_export",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(14.dp)) }

            // 5. Promotional Banner for Professional Music Videos
            item(key = "home_promo_banner_section") {
                PromoShowcaseBanner(
                    onClick = onCreateNewProject,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            item { Spacer(modifier = Modifier.height(18.dp)) }

            // 6. Recent Projects Header
            item(key = "home_recent_header") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.5.dp)
                                .height(18.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(
                                    Brush.verticalGradient(listOf(NexaSkyAccent, NexaElectricBlue))
                                )
                        )
                        Text(
                            text = stringResource(R.string.home_recent_projects_title),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 16.5.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = NexaPureWhite
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onOpenAllProjects)
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("home_see_all_projects")
                    ) {
                        Text(
                            text = stringResource(R.string.home_see_all),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = NexaSkyAccent
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = NexaSkyAccent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(10.dp)) }

            // Recent Projects List or Clean Empty State
            if (projects.isEmpty()) {
                item(key = "home_recent_empty") {
                    EmptyRecentProjectCard(
                        onClick = onCreateNewProject,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            } else {
                items(
                    items = projects.take(3),
                    key = { it.id }
                ) { project ->
                    RecentProjectRowCard(
                        project = project,
                        onOpen = { onOpenProject(project) },
                        onOpenStyles = { onOpenProjectStyles(project) },
                        onDuplicate = { onDuplicateProject(project) },
                        onDeleteRequest = { projectPendingDelete = project },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp)
                    )
                }
            }

            item(key = "home_creator_credit") {
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = stringResource(R.string.app_created_by),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.6.sp
                    ),
                    color = NexaIceGray.copy(alpha = 0.65f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .testTag("home_creator_credit")
                )
            }
        }
    }

    val pendingDelete = projectPendingDelete
    if (pendingDelete != null) {
        AlertDialog(
            onDismissRequest = { projectPendingDelete = null },
            containerColor = NexaSurfaceDark,
            titleContentColor = NexaPureWhite,
            textContentColor = NexaIceGray,
            title = { Text("Eliminar proyecto") },
            text = {
                Text("¿Deseas eliminar \"${pendingDelete.name}\"? Esta acción no se puede deshacer.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteProject(pendingDelete.id)
                        projectPendingDelete = null
                    }
                ) {
                    Text("Eliminar", color = NexaErrorRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { projectPendingDelete = null }) {
                    Text("Cancelar", color = NexaIceGray)
                }
            }
        )
    }
}

@Composable
private fun EmptyRecentProjectCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(16.dp)
    Surface(
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, NexaHairlineBorder),
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.verticalGradient(listOf(NexaCardNavyTop, NexaCardNavyBottom)))
            .clickable(onClick = onClick)
            .testTag("home_empty_projects_card")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(NexaElectricBlue.copy(alpha = 0.14f))
            ) {
                Icon(
                    imageVector = Icons.Outlined.FolderOpen,
                    contentDescription = null,
                    tint = NexaSkyAccent,
                    modifier = Modifier.size(24.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.home_empty_projects_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = NexaPureWhite
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.home_empty_projects_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = NexaIceGray
                )
            }
        }
    }
}
