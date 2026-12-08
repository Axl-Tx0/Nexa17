package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Search
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.VideoProject
import com.example.ui.components.NexaCard
import com.example.ui.components.NexaPrimaryButton
import com.example.ui.components.NexaTopBar
import com.example.ui.components.formatClock
import com.example.ui.theme.NexaBrightCyan
import com.example.ui.theme.NexaElectricBlue
import com.example.ui.theme.NexaErrorRed
import com.example.ui.theme.NexaIceGray
import com.example.ui.theme.NexaPureWhite
import com.example.ui.theme.NexaSurfaceBorder
import com.example.ui.theme.NexaSurfaceDark
import com.example.ui.theme.NexaVoidBlack
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ProjectsScreen(
    projects: List<VideoProject>,
    autoSaveEnabled: Boolean,
    cloudBackedProjectIds: Set<String> = emptySet(),
    onCreateProject: () -> Unit,
    onOpenProject: (VideoProject) -> Unit,
    onRenameProject: (projectId: String, newName: String) -> Unit = { _, _ -> },
    onDuplicateProject: (VideoProject) -> Unit,
    onDeleteProject: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var projectToDelete by remember { mutableStateOf<VideoProject?>(null) }
    var projectToRename by remember { mutableStateOf<VideoProject?>(null) }
    var renameDraft by remember { mutableStateOf("") }
    val dateFormat = remember { SimpleDateFormat("dd MMM · HH:mm", Locale.getDefault()) }

    val filtered = remember(projects, searchQuery) {
        if (searchQuery.isBlank()) projects
        else projects.filter { it.name.contains(searchQuery, ignoreCase = true) }
    }

    if (projectToDelete != null) {
        val target = projectToDelete!!
        AlertDialog(
            onDismissRequest = { projectToDelete = null },
            containerColor = NexaSurfaceDark,
            title = { Text("Eliminar proyecto", color = NexaPureWhite) },
            text = {
                Text(
                    "¿Seguro que deseas eliminar \"${target.name}\"? Esta acción no se puede deshacer.",
                    color = NexaIceGray
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteProject(target.id)
                        projectToDelete = null
                    },
                    modifier = Modifier.testTag("confirm_delete_project_button")
                ) {
                    Text("Eliminar", color = NexaErrorRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { projectToDelete = null }) {
                    Text("Cancelar", color = NexaIceGray)
                }
            }
        )
    }

    if (projectToRename != null) {
        val target = projectToRename!!
        AlertDialog(
            onDismissRequest = { projectToRename = null },
            containerColor = NexaSurfaceDark,
            title = { Text("Renombrar proyecto", color = NexaPureWhite) },
            text = {
                OutlinedTextField(
                    value = renameDraft,
                    onValueChange = { renameDraft = it },
                    singleLine = true,
                    placeholder = { Text("Nombre del proyecto", color = NexaIceGray.copy(alpha = 0.6f)) },
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NexaBrightCyan,
                        unfocusedBorderColor = NexaSurfaceBorder,
                        focusedTextColor = NexaPureWhite,
                        unfocusedTextColor = NexaPureWhite
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rename_project_input")
                )
            },
            confirmButton = {
                TextButton(
                    enabled = renameDraft.trim().isNotBlank(),
                    onClick = {
                        onRenameProject(target.id, renameDraft.trim())
                        projectToRename = null
                    },
                    modifier = Modifier.testTag("confirm_rename_project_button")
                ) {
                    Text("Guardar", color = NexaBrightCyan, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { projectToRename = null }) {
                    Text("Cancelar", color = NexaIceGray)
                }
            }
        )
    }

    Scaffold(
        containerColor = NexaVoidBlack,
        topBar = {
            NexaTopBar(
                title = "Proyectos guardados",
                subtitle = if (autoSaveEnabled) "Guardado automático activo · ${projects.size} proyectos"
                else "Guardado manual · ${projects.size} proyectos"
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onCreateProject,
                containerColor = NexaElectricBlue,
                contentColor = NexaPureWhite,
                modifier = Modifier.testTag("projects_fab_new")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Nuevo proyecto")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = innerPadding.calculateTopPadding() + 8.dp,
                bottom = innerPadding.calculateBottomPadding() + 84.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .background(NexaVoidBlack)
                .testTag("projects_screen")
        ) {
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Buscar proyecto...", color = NexaIceGray.copy(alpha = 0.6f)) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = NexaBrightCyan) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NexaBrightCyan,
                        unfocusedBorderColor = NexaSurfaceBorder,
                        focusedTextColor = NexaPureWhite,
                        unfocusedTextColor = NexaPureWhite
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("projects_search_input")
                )
            }

            if (filtered.isEmpty()) {
                item {
                    NexaCard {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp)
                        ) {
                            Icon(Icons.Default.FolderOpen, contentDescription = null, tint = NexaBrightCyan)
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = if (projects.isEmpty()) "No hay proyectos guardados todavía" else "Sin resultados para \"$searchQuery\"",
                                style = MaterialTheme.typography.titleMedium,
                                color = NexaPureWhite
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            NexaPrimaryButton(
                                text = "CREAR PRIMER PROYECTO",
                                icon = Icons.Default.Add,
                                onClick = onCreateProject,
                                testTagName = "projects_empty_create_button",
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            } else {
                items(filtered, key = { it.id }) { project ->
                    NexaCard(
                        onClick = { onOpenProject(project) },
                        modifier = Modifier.testTag("project_item_${project.id}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = project.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = NexaPureWhite,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (project.id in cloudBackedProjectIds) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            imageVector = Icons.Default.CloudDone,
                                            contentDescription = "Respaldado en nube",
                                            tint = NexaBrightCyan,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${project.aspectRatio.ratioLabel} · ${project.exportQuality.label} · ${project.subtitleStyle.preset.label}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = NexaBrightCyan
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${project.syncEngineUsed.label} · ${project.phrases.size} frases · ${formatClock(project.effectiveDurationMs)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NexaIceGray,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (project.effectiveAudioUri == null && project.phrases.isNotEmpty()) {
                                    Text(
                                        text = "Restaurado desde nube · Re-adjunta audio/video",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NexaBrightCyan
                                    )
                                }
                                Text(
                                    text = "Actualizado: ${dateFormat.format(Date(project.updatedAt))}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NexaIceGray.copy(alpha = 0.75f)
                                )
                            }

                            Row {
                                IconButton(
                                    onClick = {
                                        renameDraft = project.name
                                        projectToRename = project
                                    },
                                    modifier = Modifier.testTag("rename_project_${project.id}")
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = "Renombrar proyecto", tint = NexaPureWhite)
                                }
                                IconButton(
                                    onClick = { onDuplicateProject(project) },
                                    modifier = Modifier.testTag("duplicate_project_${project.id}")
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = "Duplicar proyecto", tint = NexaBrightCyan)
                                }
                                IconButton(
                                    onClick = { projectToDelete = project },
                                    modifier = Modifier.testTag("delete_project_${project.id}")
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Eliminar proyecto", tint = NexaErrorRed)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
