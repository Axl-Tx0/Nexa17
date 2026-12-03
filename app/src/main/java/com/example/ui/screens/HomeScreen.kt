package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.OfflineModelPack
import com.example.domain.model.OfflineModelStatus
import com.example.domain.model.VideoProject
import com.example.ui.components.ConnectivityBadge
import com.example.ui.components.NexaCard
import com.example.ui.components.NexaMetricChip
import com.example.ui.components.NexaOfficialLogo
import com.example.ui.components.NexaPrimaryButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.formatClock
import com.example.ui.theme.NexaBrightCyan
import com.example.ui.theme.NexaElectricBlue
import com.example.ui.theme.NexaIceGray
import com.example.ui.theme.NexaPureWhite
import com.example.ui.theme.NexaSuccessGreen
import com.example.ui.theme.NexaSurfaceBorder
import com.example.ui.theme.NexaSurfaceDark
import com.example.ui.theme.NexaVoidBlack
import com.example.ui.theme.NexaWarningAmber

@Composable
fun HomeScreen(
    projects: List<VideoProject>,
    offlineModels: List<OfflineModelPack>,
    isOnline: Boolean,
    onCreateNewProject: () -> Unit,
    onOpenProject: (VideoProject) -> Unit,
    onOpenAllProjects: () -> Unit,
    onOpenOfflineDownloads: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val installedOfflineCount = offlineModels.count { it.status == OfflineModelStatus.INSTALLED }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(NexaVoidBlack)
            .statusBarsPadding()
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            NexaElectricBlue.copy(alpha = 0.22f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.85f, size.height * 0.06f),
                        radius = size.width * 0.85f
                    ),
                    radius = size.width * 0.85f,
                    center = Offset(size.width * 0.85f, size.height * 0.06f)
                )
            }
            .testTag("home_screen")
    ) {
        // Brand Hero Header with Unmodified Official NEXA17 Logo
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = NexaSurfaceDark.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, NexaElectricBlue.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            NexaOfficialLogo(size = 64.dp, cornerRadius = 16.dp)
                            Column {
                                Text(
                                    text = "NEXA17",
                                    style = MaterialTheme.typography.displayMedium,
                                    color = NexaPureWhite,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "CREATE · SYNC · EXPORT",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = NexaBrightCyan
                                )
                            }
                        }
                        ConnectivityBadge(isOnline = isOnline)
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "Videos musicales profesionales con letras sincronizadas por voz cantada, estilos de estudio y exportación MP4 real en 720p y 1080p.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = NexaIceGray
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    NexaPrimaryButton(
                        text = "CREAR NUEVO PROYECTO",
                        icon = Icons.Default.Add,
                        onClick = onCreateNewProject,
                        testTagName = "home_new_project_button",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Real Engine Status Overview
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                NexaMetricChip(
                    label = "PROYECTOS",
                    value = "${projects.size} guardados",
                    accent = NexaPureWhite,
                    modifier = Modifier.weight(1f)
                )
                NexaMetricChip(
                    label = "MOTOR SYNC",
                    value = if (isOnline) "IA Online" else if (installedOfflineCount > 0) "Local VAD" else "Manual",
                    accent = if (isOnline) NexaBrightCyan else if (installedOfflineCount > 0) NexaSuccessGreen else NexaWarningAmber,
                    modifier = Modifier.weight(1f)
                )
                NexaMetricChip(
                    label = "OFFLINE",
                    value = "$installedOfflineCount/${offlineModels.size} packs",
                    accent = if (installedOfflineCount > 0) NexaSuccessGreen else NexaIceGray,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Studio Pipeline Quick Guide
        item {
            SectionHeader(
                title = "Flujo de producción",
                subtitle = "Del material bruto al video MP4 final en 4 fases"
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                PipelineTile(
                    icon = Icons.Default.Movie,
                    step = "01",
                    title = "Importar",
                    desc = "MP4 + audio",
                    modifier = Modifier.weight(1f)
                )
                PipelineTile(
                    icon = Icons.Default.GraphicEq,
                    step = "02",
                    title = "Sincronizar",
                    desc = "Voz real",
                    modifier = Modifier.weight(1f)
                )
                PipelineTile(
                    icon = Icons.Default.Subtitles,
                    step = "03",
                    title = "Estilizar",
                    desc = "4 estilos",
                    modifier = Modifier.weight(1f)
                )
                PipelineTile(
                    icon = Icons.Default.AutoAwesome,
                    step = "04",
                    title = "Exportar",
                    desc = "H.264 MP4",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Quick Tools
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                QuickToolCard(
                    icon = Icons.Default.CloudDownload,
                    title = "Descargas Offline",
                    subtitle = "$installedOfflineCount instalados",
                    onClick = onOpenOfflineDownloads,
                    tag = "home_offline_card",
                    modifier = Modifier.weight(1f)
                )
                QuickToolCard(
                    icon = Icons.Default.Settings,
                    title = "Configuración",
                    subtitle = "Calidad y motor",
                    onClick = onOpenSettings,
                    tag = "home_settings_card",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Recent Projects
        item {
            SectionHeader(
                title = "Proyectos recientes",
                subtitle = "Guardado automático en almacenamiento local",
                trailing = {
                    if (projects.isNotEmpty()) {
                        TextButton(
                            onClick = onOpenAllProjects,
                            modifier = Modifier.testTag("home_see_all_projects")
                        ) {
                            Text("Ver todos", color = NexaBrightCyan)
                        }
                    }
                }
            )
        }

        if (projects.isEmpty()) {
            item {
                NexaCard(
                    onClick = onCreateNewProject,
                    modifier = Modifier.testTag("home_empty_projects_card")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .background(NexaElectricBlue.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
                        ) {
                            Icon(
                                imageVector = Icons.Default.FolderOpen,
                                contentDescription = null,
                                tint = NexaBrightCyan
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Aún no tienes proyectos",
                                style = MaterialTheme.typography.titleMedium,
                                color = NexaPureWhite
                            )
                            Text(
                                text = "Toca para crear tu primer video musical con letras sincronizadas.",
                                style = MaterialTheme.typography.bodySmall,
                                color = NexaIceGray
                            )
                        }
                    }
                }
            }
        } else {
            items(projects.take(4), key = { it.id }) { project ->
                NexaCard(
                    onClick = { onOpenProject(project) },
                    modifier = Modifier.testTag("home_recent_project_${project.id}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = project.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = NexaPureWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${project.aspectRatio.ratioLabel} · ${project.exportQuality.label} · ${project.subtitleStyle.preset.label}",
                                style = MaterialTheme.typography.bodySmall,
                                color = NexaBrightCyan
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            val mediaSummary = buildString {
                                append(project.videoDisplayName ?: "Sin video")
                                if (project.effectiveDurationMs > 0L) {
                                    append(" · ")
                                    append(formatClock(project.effectiveDurationMs))
                                }
                                if (project.isSynced) {
                                    append(" · ${project.phrases.size} frases")
                                }
                            }
                            Text(
                                text = mediaSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = NexaIceGray,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (project.isSynced) NexaSuccessGreen.copy(alpha = 0.16f)
                            else NexaElectricBlue.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = if (project.isSynced) "SYNC" else "EDITAR",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (project.isSynced) NexaSuccessGreen else NexaBrightCyan,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PipelineTile(
    icon: ImageVector,
    step: String,
    title: String,
    desc: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = NexaSurfaceDark,
        border = BorderStroke(1.dp, NexaSurfaceBorder),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp)
        ) {
            Text(
                text = step,
                style = MaterialTheme.typography.labelSmall,
                color = NexaBrightCyan
            )
            Spacer(modifier = Modifier.height(6.dp))
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = NexaElectricBlue,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = NexaPureWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = desc,
                style = MaterialTheme.typography.labelSmall,
                color = NexaIceGray,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun QuickToolCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier
) {
    NexaCard(
        onClick = onClick,
        contentPadding = PaddingValues(14.dp),
        modifier = modifier.testTag(tag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = NexaBrightCyan,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = NexaPureWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = NexaIceGray,
            maxLines = 1
        )
    }
}
