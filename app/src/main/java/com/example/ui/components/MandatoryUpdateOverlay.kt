package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.core.AppUpdateChecker
import com.example.core.AppUpdateState
import kotlinx.coroutines.launch
import com.example.ui.theme.NexaBrightCyan
import com.example.ui.theme.NexaElectricBlue
import com.example.ui.theme.NexaErrorRed
import com.example.ui.theme.NexaIceGray
import com.example.ui.theme.NexaNavyCanvas
import com.example.ui.theme.NexaPureWhite
import com.example.ui.theme.NexaSurfaceBorder
import com.example.ui.theme.NexaSurfaceDark
import com.example.ui.theme.NexaSurfaceElevated
import com.example.ui.theme.NexaVoidBlack

/**
 * Full-screen non-dismissible lock screen displayed whenever a mandatory app update is active.
 * Intercepts hardware Back presses and blocks all touches beneath it so outdated builds cannot
 * be used until updated.
 */
@Composable
fun MandatoryUpdateBlockingOverlay(
    update: AppUpdateState.UpdateAvailable,
    isAdmin: Boolean,
    githubRepoSlug: String,
    statusMessage: String?,
    onRecheckUpdates: () -> Unit,
    onAdminPublishUpdate: (
        versionName: String,
        versionCode: Int,
        notes: String,
        releaseUrl: String,
        githubSlug: String,
        isMandatory: Boolean
    ) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var isPreparingDownload by remember { mutableStateOf(false) }
    var localNotice by remember(update.latestVersion, update.releaseUrl) { mutableStateOf<String?>(null) }
    var showAdminDialog by remember { mutableStateOf(false) }

    // Block hardware/gesture back button completely while mandatory update is enforced
    BackHandler(enabled = !showAdminDialog) {
        localNotice = "Debes actualizar NEXA17 a la versión v${cleanVersionTag(update.latestVersion)} para continuar."
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        NexaVoidBlack,
                        NexaNavyCanvas,
                        NexaVoidBlack
                    )
                )
            )
            .pointerInput(Unit) {
                // Consume all background pointer events so nothing below is clickable
                awaitPointerEventScope {
                    while (true) {
                        awaitPointerEvent()
                    }
                }
            }
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp, vertical = 16.dp)
            .testTag("mandatory_update_overlay")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            NexaOfficialLogo(size = 76.dp, cornerRadius = 20.dp)
            Spacer(modifier = Modifier.height(14.dp))

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = NexaErrorRed.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, NexaErrorRed.copy(alpha = 0.55f))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = NexaErrorRed,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "ACTUALIZACIÓN OBLIGATORIA",
                        style = MaterialTheme.typography.labelMedium,
                        color = NexaErrorRed,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Actualiza NEXA17 para continuar",
                style = MaterialTheme.typography.headlineSmall,
                color = NexaPureWhite,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Tu versión actual ya no es compatible. Instala la nueva versión para seguir usando el editor y la exportación de videos.",
                style = MaterialTheme.typography.bodyMedium,
                color = NexaIceGray,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Version comparison card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = NexaSurfaceDark,
                border = BorderStroke(1.dp, NexaBrightCyan.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            Text(
                                text = "INSTALADA",
                                style = MaterialTheme.typography.labelSmall,
                                color = NexaIceGray
                            )
                            Text(
                                text = "v${cleanVersionTag(update.currentVersion)}",
                                style = MaterialTheme.typography.titleMedium,
                                color = NexaPureWhite,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Comp. ${BuildConfig.VERSION_CODE}",
                                style = MaterialTheme.typography.labelSmall,
                                color = NexaIceGray.copy(alpha = 0.78f)
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = NexaBrightCyan,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "REQUERIDA",
                                style = MaterialTheme.typography.labelSmall,
                                color = NexaBrightCyan
                            )
                            Text(
                                text = "v${cleanVersionTag(update.latestVersion)}",
                                style = MaterialTheme.typography.titleMedium,
                                color = NexaBrightCyan,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Comp. ${update.latestVersionCode}",
                                style = MaterialTheme.typography.labelSmall,
                                color = NexaBrightCyan.copy(alpha = 0.80f)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = NexaSurfaceElevated,
                        border = BorderStroke(1.dp, NexaSurfaceBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Text(
                                text = "Novedades de esta versión",
                                style = MaterialTheme.typography.labelMedium,
                                color = NexaBrightCyan,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = update.releaseNotes,
                                style = MaterialTheme.typography.bodySmall,
                                color = NexaPureWhite
                            )
                        }
                    }
                }
            }

            val feedbackText = localNotice ?: update.releaseWarning.takeIf { it.isNotBlank() } ?: statusMessage
            if (!feedbackText.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (update.releaseWarning.isNotBlank() && localNotice == null) {
                        NexaErrorRed.copy(alpha = 0.16f)
                    } else {
                        NexaElectricBlue.copy(alpha = 0.18f)
                    },
                    border = BorderStroke(
                        1.dp,
                        if (update.releaseWarning.isNotBlank() && localNotice == null) {
                            NexaErrorRed.copy(alpha = 0.55f)
                        } else {
                            NexaBrightCyan.copy(alpha = 0.45f)
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = feedbackText,
                        style = MaterialTheme.typography.bodySmall,
                        color = NexaPureWhite,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            val effectiveSlug = update.githubRepoSlug.ifBlank { githubRepoSlug }
            NexaPrimaryButton(
                text = if (isPreparingDownload) "PREPARANDO DESCARGA..." else "DESCARGAR ACTUALIZACIÓN",
                icon = if (update.releaseUrl.isNotBlank()) Icons.AutoMirrored.Filled.OpenInNew else Icons.Default.SystemUpdate,
                enabled = !isPreparingDownload,
                onClick = {
                    coroutineScope.launch {
                        isPreparingDownload = true
                        localNotice = null
                        val directUrl = AppUpdateChecker.resolveDirectDownloadUrl(
                            rawReleaseUrl = update.releaseUrl,
                            githubRepoSlug = effectiveSlug,
                            currentVersionName = BuildConfig.VERSION_NAME,
                            targetVersionName = update.latestVersion
                        )
                        isPreparingDownload = false
                        if (directUrl.isNotBlank()) {
                            val opened = runCatching {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(directUrl)).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                context.startActivity(intent)
                            }.isSuccess
                            if (!opened) {
                                localNotice = "No se pudo abrir el navegador para iniciar la descarga."
                            }
                        } else {
                            localNotice = update.releaseWarning.ifBlank {
                                if (AppUpdateChecker.isStaleGithubReleaseUrl(update.releaseUrl, update.latestVersion)) {
                                    AppUpdateChecker.buildStaleReleaseWarning(update.releaseUrl, update.latestVersion)
                                } else {
                                    "Aún no hay un enlace válido para v${cleanVersionTag(update.latestVersion)}. Pide al administrador subir el APK v${cleanVersionTag(update.latestVersion)} a GitHub."
                                }
                            }
                        }
                    }
                },
                testTagName = "mandatory_update_download_button",
                modifier = Modifier.fillMaxWidth()
            )
            if (update.releaseUrl.isNotBlank() || effectiveSlug.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Al pulsar descargar, la descarga de la nueva versión empezará automáticamente en tu navegador.",
                    style = MaterialTheme.typography.labelSmall,
                    color = NexaIceGray,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            NexaSecondaryButton(
                text = "Ya actualicé · Comprobar",
                icon = Icons.Default.Refresh,
                onClick = {
                    localNotice = null
                    onRecheckUpdates()
                },
                testTagName = "mandatory_update_recheck_button",
                modifier = Modifier.fillMaxWidth()
            )

            if (isAdmin) {
                Spacer(modifier = Modifier.height(12.dp))
                TextButton(
                    onClick = { showAdminDialog = true },
                    modifier = Modifier.testTag("mandatory_update_admin_override_toggle")
                ) {
                    Icon(
                        imageVector = Icons.Default.AdminPanelSettings,
                        contentDescription = null,
                        tint = NexaIceGray,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = "Admin · Editar publicación",
                        style = MaterialTheme.typography.labelMedium,
                        color = NexaIceGray
                    )
                }
            }
        }
    }

    if (showAdminDialog && isAdmin) {
        var versionNameDraft by remember(update.latestVersion) { mutableStateOf(cleanVersionTag(update.latestVersion)) }
        var versionCodeDraft by remember(update.latestVersionCode) { mutableStateOf(update.latestVersionCode.toString()) }
        var notesDraft by remember(update.releaseNotes) { mutableStateOf(update.releaseNotes) }
        var urlDraft by remember(update.releaseUrl) { mutableStateOf(update.releaseUrl) }
        var slugDraft by remember(githubRepoSlug) { mutableStateOf(githubRepoSlug) }
        var mandatoryDraft by remember(update.isMandatory) { mutableStateOf(update.isMandatory) }

        AlertDialog(
            onDismissRequest = { showAdminDialog = false },
            containerColor = NexaSurfaceDark,
            titleContentColor = NexaPureWhite,
            textContentColor = NexaIceGray,
            title = {
                Text("Admin · Ajustar actualización", fontWeight = FontWeight.Bold)
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    OutlinedTextField(
                        value = versionNameDraft,
                        onValueChange = { versionNameDraft = it },
                        label = { Text("Versión (ej. 1.1)", color = NexaIceGray) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NexaBrightCyan,
                            unfocusedBorderColor = NexaSurfaceBorder,
                            focusedTextColor = NexaPureWhite,
                            unfocusedTextColor = NexaPureWhite
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = versionCodeDraft,
                        onValueChange = { ch -> versionCodeDraft = ch.filter { it.isDigit() } },
                        label = { Text("Código de compilación", color = NexaIceGray) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NexaBrightCyan,
                            unfocusedBorderColor = NexaSurfaceBorder,
                            focusedTextColor = NexaPureWhite,
                            unfocusedTextColor = NexaPureWhite
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = notesDraft,
                        onValueChange = { notesDraft = it },
                        label = { Text("Novedades", color = NexaIceGray) },
                        maxLines = 3,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NexaBrightCyan,
                            unfocusedBorderColor = NexaSurfaceBorder,
                            focusedTextColor = NexaPureWhite,
                            unfocusedTextColor = NexaPureWhite
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = urlDraft,
                        onValueChange = { urlDraft = it },
                        label = { Text("Enlace HTTPS", color = NexaIceGray) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NexaBrightCyan,
                            unfocusedBorderColor = NexaSurfaceBorder,
                            focusedTextColor = NexaPureWhite,
                            unfocusedTextColor = NexaPureWhite
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = slugDraft,
                        onValueChange = { slugDraft = it },
                        label = { Text("Repo GitHub (usuario/repo)", color = NexaIceGray) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NexaBrightCyan,
                            unfocusedBorderColor = NexaSurfaceBorder,
                            focusedTextColor = NexaPureWhite,
                            unfocusedTextColor = NexaPureWhite
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Obligatoria", style = MaterialTheme.typography.titleSmall, color = NexaPureWhite)
                            Text("Bloquea el uso sin actualizar", style = MaterialTheme.typography.bodySmall, color = NexaIceGray)
                        }
                        Switch(
                            checked = mandatoryDraft,
                            onCheckedChange = { mandatoryDraft = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = NexaPureWhite,
                                checkedTrackColor = NexaElectricBlue
                            )
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val code = versionCodeDraft.toIntOrNull() ?: update.latestVersionCode
                        onAdminPublishUpdate(
                            versionNameDraft,
                            code,
                            notesDraft,
                            urlDraft,
                            slugDraft,
                            mandatoryDraft
                        )
                        showAdminDialog = false
                    }
                ) {
                    Text("Guardar", color = NexaBrightCyan, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAdminDialog = false }) {
                    Text("Cancelar", color = NexaIceGray)
                }
            }
        )
    }
}

private fun cleanVersionTag(raw: String): String =
    raw.trim().removePrefix("v").removePrefix("V")
