package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.AppSettings
import com.example.domain.model.OfflineModelPack
import com.example.domain.model.VideoProject
import com.example.ui.components.ClapperboardPlayIcon
import com.example.ui.components.ExportTrayIcon
import com.example.ui.components.HomeAtmosphericBackground
import com.example.ui.components.HomeHeroHeader
import com.example.ui.components.NexaGuideTarget
import com.example.ui.components.PrimaryCreateProjectButton
import com.example.ui.components.RecentProjectRowCard
import com.example.ui.components.SecondaryHomeActionCard
import com.example.ui.theme.NexaElectricBlue
import com.example.ui.theme.NexaErrorRed
import com.example.ui.theme.NexaHairlineBorder
import com.example.ui.theme.NexaHomeCardBottom
import com.example.ui.theme.NexaHomeCardTop
import com.example.ui.theme.NexaIceGray
import com.example.ui.theme.NexaPureWhite
import com.example.ui.theme.NexaSalmonAccent
import com.example.ui.theme.NexaSkyAccent
import com.example.ui.theme.NexaSurfaceDark
import com.example.ui.theme.NexaVoidBlack

@Suppress("UNUSED_PARAMETER")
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
    onOpenSettings: () -> Unit,
    activeGuideTarget: NexaGuideTarget? = null,
    onRegisterGuideTargetBounds: (NexaGuideTarget, Rect) -> Unit = { _, _ -> }
) {
    var projectPendingDelete by remember { mutableStateOf<VideoProject?>(null) }
    val listState = rememberLazyListState()

    LaunchedEffect(activeGuideTarget) {
        when (activeGuideTarget) {
            NexaGuideTarget.CREATE_PROJECT,
            NexaGuideTarget.MY_PROJECTS,
            NexaGuideTarget.EXPORT_VIDEO -> listState.animateScrollToItem(0)
            NexaGuideTarget.RECENT_PROJECTS -> listState.animateScrollToItem(8)
            else -> Unit
        }
    }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = Modifier
            .fillMaxSize()
            .background(NexaVoidBlack)
    ) {
        HomeAtmosphericBackground(modifier = Modifier.fillMaxSize())

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(bottom = 116.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .testTag("home_screen")
        ) {
            // 1. Header: Original N17 logo + vertical salmon line + NEXA17 + Settings + EDITOR DE VIDEO
            item(key = "home_hero_header") {
                HomeHeroHeader(onOpenSettings = onOpenSettings)
            }

            item { Spacer(modifier = Modifier.height(18.dp)) }

            // 2. Centered App Description
            item(key = "home_description_section") {
                Text(
                    text = stringResource(R.string.home_description),
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 15.5.sp,
                        lineHeight = 22.sp,
                        fontWeight = FontWeight.Normal
                    ),
                    color = NexaPureWhite.copy(alpha = 0.90f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 26.dp)
                        .testTag("home_description_text")
                )
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }

            // 3. Primary Blue CTA: Crear Nuevo Proyecto
            item(key = "home_primary_cta") {
                PrimaryCreateProjectButton(
                    onClick = onCreateNewProject,
                    modifier = Modifier
                        .padding(horizontal = 18.dp)
                        .onGloballyPositioned { coords ->
                            onRegisterGuideTargetBounds(NexaGuideTarget.CREATE_PROJECT, coords.boundsInRoot())
                        }
                )
            }

            item { Spacer(modifier = Modifier.height(14.dp)) }

            // 4. Two Secondary Action Cards: Mis Proyectos & Exportar
            item(key = "home_secondary_actions") {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp)
                ) {
                    SecondaryHomeActionCard(
                        title = stringResource(R.string.home_quick_projects_title),
                        subtitle = stringResource(R.string.home_quick_projects_sub),
                        onClick = onOpenAllProjects,
                        testTagName = "home_quick_projects",
                        modifier = Modifier
                            .weight(1f)
                            .onGloballyPositioned { coords ->
                                onRegisterGuideTargetBounds(NexaGuideTarget.MY_PROJECTS, coords.boundsInRoot())
                            }
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Folder,
                            contentDescription = stringResource(R.string.home_quick_projects_title),
                            tint = NexaPureWhite,
                            modifier = Modifier.size(34.dp)
                        )
                    }

                    SecondaryHomeActionCard(
                        title = stringResource(R.string.home_quick_export_title),
                        subtitle = stringResource(R.string.home_quick_export_sub),
                        onClick = onQuickExport,
                        testTagName = "home_quick_export",
                        modifier = Modifier
                            .weight(1f)
                            .onGloballyPositioned { coords ->
                                onRegisterGuideTargetBounds(NexaGuideTarget.EXPORT_VIDEO, coords.boundsInRoot())
                            }
                    ) {
                        ExportTrayIcon(
                            color = NexaPureWhite,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }

            // 5. Recent Projects Header
            item(key = "home_recent_header") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp)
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
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = NexaPureWhite
                        )
                    }

                    if (projects.isNotEmpty()) {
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
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }

            // 6. Recent Projects List or Reference Empty State Card
            if (projects.isEmpty()) {
                item(key = "home_recent_empty") {
                    EmptyRecentProjectCard(
                        onClick = onCreateNewProject,
                        modifier = Modifier
                            .padding(horizontal = 18.dp)
                            .onGloballyPositioned { coords ->
                                onRegisterGuideTargetBounds(NexaGuideTarget.RECENT_PROJECTS, coords.boundsInRoot())
                            }
                    )
                }
            } else {
                items(
                    items = projects.take(3),
                    key = { it.id }
                ) { project ->
                    val isFirst = project.id == projects.firstOrNull()?.id
                    RecentProjectRowCard(
                        project = project,
                        onOpen = { onOpenProject(project) },
                        onOpenStyles = { onOpenProjectStyles(project) },
                        onDuplicate = { onDuplicateProject(project) },
                        onDeleteRequest = { projectPendingDelete = project },
                        modifier = Modifier
                            .padding(horizontal = 18.dp, vertical = 5.dp)
                            .then(
                                if (isFirst) {
                                    Modifier.onGloballyPositioned { coords ->
                                        onRegisterGuideTargetBounds(NexaGuideTarget.RECENT_PROJECTS, coords.boundsInRoot())
                                    }
                                } else {
                                    Modifier
                                }
                            )
                    )
                }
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
    val shape = RoundedCornerShape(20.dp)
    Surface(
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, NexaHairlineBorder),
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.verticalGradient(listOf(NexaHomeCardTop, NexaHomeCardBottom)))
            .clickable(onClick = onClick)
            .testTag("home_empty_projects_card")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 26.dp)
        ) {
            ClapperboardPlayIcon(
                color = NexaIceGray.copy(alpha = 0.70f),
                modifier = Modifier.size(40.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.home_empty_projects_title),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 16.5.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = NexaPureWhite,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.home_empty_projects_subtitle),
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                color = NexaIceGray,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(14.dp))
            Canvas(
                modifier = Modifier
                    .width(56.dp)
                    .height(6.dp)
            ) {
                val arcPath = Path().apply {
                    moveTo(0f, size.height * 0.78f)
                    quadraticTo(size.width * 0.5f, 0f, size.width, size.height * 0.78f)
                }
                drawPath(
                    path = arcPath,
                    color = NexaSalmonAccent,
                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }
    }
}
