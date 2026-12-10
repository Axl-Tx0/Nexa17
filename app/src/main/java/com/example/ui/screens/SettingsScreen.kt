package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.BrandingWatermark
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.core.AppUpdateChecker
import com.example.core.AppUpdateState
import kotlinx.coroutines.launch
import com.example.domain.model.AppSettings
import com.example.domain.model.AspectRatioFormat
import com.example.domain.model.ExportQuality
import com.example.domain.model.SyncPreference
import com.example.ui.components.NexaCard
import com.example.ui.components.NexaPrimaryButton
import com.example.ui.components.NexaSecondaryButton
import com.example.ui.components.NexaTopBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.formatFileSize
import com.example.ui.theme.NexaBrightCyan
import com.example.ui.theme.NexaElectricBlue
import com.example.ui.theme.NexaErrorRed
import com.example.ui.theme.NexaHairlineBorder
import com.example.ui.theme.NexaHairlineHighlight
import com.example.ui.theme.NexaIceGray
import com.example.ui.theme.NexaPureWhite
import com.example.ui.theme.NexaSkyAccent
import com.example.ui.theme.NexaSuccessGreen
import com.example.ui.theme.NexaSurfaceBorder
import com.example.ui.theme.NexaSurfaceElevated
import com.example.ui.theme.NexaVoidBlack
import com.example.ui.viewmodel.NexaAccountUiState

@Composable
fun SettingsScreen(
    settings: AppSettings,
    cacheSizeBytes: Long,
    accountState: NexaAccountUiState = NexaAccountUiState(isInitializing = false),
    appUpdateState: AppUpdateState = AppUpdateState.Idle,
    onCheckForUpdates: () -> Unit = {},
    onPublishAppUpdate: (versionName: String, versionCode: Int, notes: String, releaseUrl: String, githubSlug: String, isMandatory: Boolean) -> Unit = { _, _, _, _, _, _ -> },
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onRefreshCache: () -> Unit,
    onClearCache: () -> Unit,
    onSignOut: () -> Unit = {}
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var isPreparingDownload by remember { mutableStateOf(false) }
    var downloadErrorMessage by remember(appUpdateState) { mutableStateOf<String?>(null) }
    var serverUrlDraft by remember(settings.customAlignmentServerUrl) {
        mutableStateOf(settings.customAlignmentServerUrl)
    }
    var showAdminPublishPanel by remember { mutableStateOf(false) }
    var adminVersionNameDraft by remember { mutableStateOf(AppUpdateChecker.suggestNextVersionName(BuildConfig.VERSION_NAME)) }
    var adminVersionCodeDraft by remember { mutableStateOf((BuildConfig.VERSION_CODE + 1).toString()) }
    var adminReleaseNotesDraft by remember { mutableStateOf("Mejoras de rendimiento y correcciones en NEXA17.") }
    var adminReleaseUrlDraft by remember { mutableStateOf("") }
    var adminRepoSlugDraft by remember(settings.githubRepoSlug) {
        mutableStateOf(settings.githubRepoSlug)
    }
    var adminMandatoryDraft by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        onRefreshCache()
    }

    Scaffold(
        containerColor = NexaVoidBlack,
        topBar = {
            NexaTopBar(
                title = "Configuración",
                subtitle = "Motor de sincronización, exportación y privacidad"
            )
        }
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = innerPadding.calculateTopPadding() + 8.dp,
                bottom = innerPadding.calculateBottomPadding() + 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .background(NexaVoidBlack)
                .testTag("settings_screen")
        ) {
            // Google Account & Admin / Watermark Status
            if (accountState.currentUser != null) {
                item {
                    val userEmail = accountState.currentUser.email ?: accountState.profile?.email.orEmpty()
                    val userName = accountState.currentUser.displayName?.takeIf { it.isNotBlank() }
                        ?: accountState.profile?.displayName?.takeIf { it.isNotBlank() }
                        ?: userEmail.substringBefore('@')
                    val isAdmin = accountState.isAdmin

                    NexaCard(highlighted = isAdmin) {
                        SectionHeader(
                            title = "Cuenta y licencia",
                            subtitle = if (isAdmin) {
                                "Administrador verificado · Exportación MP4 sin marca de agua"
                            } else {
                                "Usuario estándar · Pequeña marca de agua \"Nexa17\" abajo a la izquierda"
                            }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = NexaSurfaceElevated,
                            border = BorderStroke(
                                1.dp,
                                if (isAdmin) NexaSuccessGreen.copy(alpha = 0.55f) else NexaBrightCyan.copy(alpha = 0.45f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Icon(
                                    imageVector = if (isAdmin) Icons.Default.AdminPanelSettings else Icons.AutoMirrored.Filled.BrandingWatermark,
                                    contentDescription = null,
                                    tint = if (isAdmin) NexaSuccessGreen else NexaBrightCyan,
                                    modifier = Modifier.size(28.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = userName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = NexaPureWhite,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (userEmail.isNotBlank()) {
                                        Text(
                                            text = userEmail,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = NexaIceGray
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = if (isAdmin) "ROL ADMIN (AXL) · LIMPIO" else "MARCA DE AGUA: Nexa17",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isAdmin) NexaSuccessGreen else NexaBrightCyan,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        NexaSecondaryButton(
                            text = "Cerrar sesión",
                            icon = Icons.AutoMirrored.Filled.Logout,
                            onClick = onSignOut,
                            testTagName = "settings_sign_out_button",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Sync Engine Mode
            item {
                NexaCard {
                    SectionHeader(
                        title = "Modo de sincronización",
                        subtitle = "Controla cómo trabaja NEXA17 online y offline"
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SyncPreference.entries.forEach { pref ->
                            val selected = settings.syncPreference == pref
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) NexaElectricBlue.copy(alpha = 0.22f) else NexaSurfaceElevated,
                                border = BorderStroke(
                                    if (selected) 1.5.dp else 1.dp,
                                    if (selected) NexaBrightCyan else NexaSurfaceBorder
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        onUpdateSettings { it.copy(syncPreference = pref) }
                                    }
                                    .testTag("settings_sync_${pref.name}")
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = pref.label,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (selected) NexaBrightCyan else NexaPureWhite,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = pref.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = NexaIceGray
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Default Export Quality & Aspect Ratio
            item {
                NexaCard {
                    SectionHeader(
                        title = "Valores predeterminados",
                        subtitle = "Aplicados al crear nuevos proyectos"
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Calidad MP4", style = MaterialTheme.typography.labelLarge, color = NexaPureWhite)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        ExportQuality.entries.forEach { q ->
                            FilterChip(
                                selected = settings.defaultQuality == q,
                                onClick = { onUpdateSettings { it.copy(defaultQuality = q) } },
                                label = { Text(q.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NexaElectricBlue,
                                    selectedLabelColor = NexaPureWhite
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Formato", style = MaterialTheme.typography.labelLarge, color = NexaPureWhite)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        AspectRatioFormat.entries.forEach { fmt ->
                            FilterChip(
                                selected = settings.defaultAspectRatio == fmt,
                                onClick = { onUpdateSettings { it.copy(defaultAspectRatio = fmt) } },
                                label = { Text(fmt.ratioLabel) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NexaElectricBlue,
                                    selectedLabelColor = NexaPureWhite
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Guardado automático", style = MaterialTheme.typography.titleMedium, color = NexaPureWhite)
                            Text("Guarda cada cambio al instante en Room local", style = MaterialTheme.typography.bodySmall, color = NexaIceGray)
                        }
                        Switch(
                            checked = settings.autoSaveEnabled,
                            onCheckedChange = { enabled -> onUpdateSettings { it.copy(autoSaveEnabled = enabled) } },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = NexaPureWhite,
                                checkedTrackColor = NexaElectricBlue
                            ),
                            modifier = Modifier.testTag("settings_autosave_switch")
                        )
                    }
                }
            }

            // Optional Self-Hosted Forced Alignment API Endpoint (No private keys in APK)
            item {
                NexaCard {
                    SectionHeader(
                        title = "Servidor propio de alineación (opcional)",
                        subtitle = "Conecta tu API REST WhisperX/MFA (POST multipart: audio, lyrics)"
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = serverUrlDraft,
                        onValueChange = { serverUrlDraft = it },
                        placeholder = { Text("https://tu-servidor.com/api/v1/align", color = NexaIceGray.copy(alpha = 0.55f)) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NexaBrightCyan,
                            unfocusedBorderColor = NexaSurfaceBorder,
                            focusedTextColor = NexaPureWhite,
                            unfocusedTextColor = NexaPureWhite
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_custom_server_input")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    NexaSecondaryButton(
                        text = "Guardar endpoint",
                        icon = Icons.Default.Save,
                        onClick = {
                            onUpdateSettings { it.copy(customAlignmentServerUrl = serverUrlDraft.trim()) }
                        },
                        testTagName = "settings_save_server_button",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Real Cache Management
            item {
                NexaCard {
                    SectionHeader(
                        title = "Almacenamiento temporal",
                        subtitle = "Caché actual: ${formatFileSize(cacheSizeBytes)}"
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    NexaSecondaryButton(
                        text = "Limpiar caché temporal",
                        icon = Icons.Default.CleaningServices,
                        onClick = onClearCache,
                        testTagName = "settings_clear_cache_button",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Automatic 1-Tap In-App Update Detection
            item {
                NexaCard(highlighted = appUpdateState is AppUpdateState.UpdateAvailable) {
                    SectionHeader(
                        title = "Actualizaciones de NEXA17",
                        subtitle = "Versión instalada: v${BuildConfig.VERSION_NAME} (Compilación ${BuildConfig.VERSION_CODE}) · Detección automática"
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    NexaPrimaryButton(
                        text = if (appUpdateState is AppUpdateState.Checking) "BUSCANDO ACTUALIZACIÓN..." else "BUSCAR ACTUALIZACIONES",
                        icon = Icons.Default.SystemUpdate,
                        enabled = appUpdateState !is AppUpdateState.Checking,
                        onClick = onCheckForUpdates,
                        testTagName = "settings_check_updates_button",
                        modifier = Modifier.fillMaxWidth()
                    )

                    when (appUpdateState) {
                        AppUpdateState.Idle -> Unit
                        AppUpdateState.Checking -> {
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = NexaBrightCyan,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Comprobando versión más reciente...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NexaBrightCyan
                                )
                            }
                        }
                        is AppUpdateState.UpToDate -> {
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = NexaSuccessGreen.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, NexaSuccessGreen.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(12.dp)
                                ) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = NexaSuccessGreen)
                                    Text(
                                        text = "NEXA17 está al día (v${appUpdateState.currentVersion.removePrefix("v").removePrefix("V")} · última versión v${appUpdateState.latestVersion.removePrefix("v").removePrefix("V")}).",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = NexaPureWhite
                                    )
                                }
                            }
                        }
                        is AppUpdateState.UpdateAvailable -> {
                            val cleanLatest = appUpdateState.latestVersion.removePrefix("v").removePrefix("V")
                            val hasDownloadLink = appUpdateState.releaseUrl.isNotBlank() || settings.githubRepoSlug.isNotBlank()
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = NexaElectricBlue.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, NexaBrightCyan.copy(alpha = 0.6f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(12.dp)
                                ) {
                                    Text(
                                        text = if (appUpdateState.isMandatory) {
                                            "Actualización obligatoria: v$cleanLatest"
                                        } else {
                                            "Nueva actualización detectada: v$cleanLatest"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (appUpdateState.isMandatory) NexaErrorRed else NexaBrightCyan,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = appUpdateState.releaseNotes,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = NexaPureWhite
                                    )
                                    if (hasDownloadLink) {
                                        NexaPrimaryButton(
                                            text = if (isPreparingDownload) "INICIANDO DESCARGA..." else "DESCARGA DIRECTA · v$cleanLatest",
                                            icon = Icons.Default.Download,
                                            enabled = !isPreparingDownload,
                                            onClick = {
                                                coroutineScope.launch {
                                                    isPreparingDownload = true
                                                    downloadErrorMessage = null
                                                    val directUrl = AppUpdateChecker.resolveDirectDownloadUrl(
                                                        rawReleaseUrl = appUpdateState.releaseUrl,
                                                        githubRepoSlug = settings.githubRepoSlug,
                                                        currentVersionName = BuildConfig.VERSION_NAME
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
                                                            downloadErrorMessage = "No se pudo abrir el navegador para iniciar la descarga."
                                                        }
                                                    } else {
                                                        downloadErrorMessage = "No se encontró un enlace de descarga válido."
                                                    }
                                                }
                                            },
                                            testTagName = "settings_direct_download_button",
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        if (!downloadErrorMessage.isNullOrBlank()) {
                                            Text(
                                                text = downloadErrorMessage.orEmpty(),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = NexaErrorRed
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        is AppUpdateState.Error -> {
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = NexaErrorRed.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, NexaErrorRed.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(12.dp)
                                ) {
                                    Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = NexaErrorRed)
                                    Text(
                                        text = appUpdateState.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = NexaPureWhite
                                    )
                                }
                            }
                        }
                    }

                    if (accountState.isAdmin) {
                        Spacer(modifier = Modifier.height(12.dp))
                        NexaSecondaryButton(
                            text = if (showAdminPublishPanel) "Ocultar panel Admin de versiones" else "Admin · Publicar nueva versión",
                            icon = Icons.Default.AdminPanelSettings,
                            onClick = { showAdminPublishPanel = !showAdminPublishPanel },
                            testTagName = "settings_admin_toggle_publish",
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (showAdminPublishPanel) {
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedTextField(
                                value = adminVersionNameDraft,
                                onValueChange = { adminVersionNameDraft = it },
                                label = { Text("Nueva versión (ej. 1.1)", color = NexaIceGray) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NexaBrightCyan,
                                    unfocusedBorderColor = NexaSurfaceBorder,
                                    focusedTextColor = NexaPureWhite,
                                    unfocusedTextColor = NexaPureWhite
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_admin_version_name")
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = adminVersionCodeDraft,
                                onValueChange = { ch -> adminVersionCodeDraft = ch.filter { it.isDigit() } },
                                label = { Text("Código de compilación (ej. 2)", color = NexaIceGray) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NexaBrightCyan,
                                    unfocusedBorderColor = NexaSurfaceBorder,
                                    focusedTextColor = NexaPureWhite,
                                    unfocusedTextColor = NexaPureWhite
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_admin_version_code")
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = adminReleaseNotesDraft,
                                onValueChange = { adminReleaseNotesDraft = it },
                                label = { Text("Novedades de la actualización", color = NexaIceGray) },
                                maxLines = 3,
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NexaBrightCyan,
                                    unfocusedBorderColor = NexaSurfaceBorder,
                                    focusedTextColor = NexaPureWhite,
                                    unfocusedTextColor = NexaPureWhite
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_admin_release_notes")
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = adminReleaseUrlDraft,
                                onValueChange = { adminReleaseUrlDraft = it },
                                label = { Text("Enlace HTTPS de descarga / Play Store (opcional)", color = NexaIceGray) },
                                placeholder = { Text("https://...", color = NexaIceGray.copy(alpha = 0.55f)) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NexaBrightCyan,
                                    unfocusedBorderColor = NexaSurfaceBorder,
                                    focusedTextColor = NexaPureWhite,
                                    unfocusedTextColor = NexaPureWhite
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_admin_release_url")
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = adminRepoSlugDraft,
                                onValueChange = { adminRepoSlugDraft = it },
                                label = { Text("Repo GitHub automático (opcional, usuario/repo)", color = NexaIceGray) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NexaBrightCyan,
                                    unfocusedBorderColor = NexaSurfaceBorder,
                                    focusedTextColor = NexaPureWhite,
                                    unfocusedTextColor = NexaPureWhite
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_admin_github_repo")
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Actualización obligatoria",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = NexaPureWhite,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Bloquea toda la app hasta que el usuario actualice",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = NexaIceGray
                                    )
                                }
                                Switch(
                                    checked = adminMandatoryDraft,
                                    onCheckedChange = { adminMandatoryDraft = it },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = NexaPureWhite,
                                        checkedTrackColor = NexaElectricBlue
                                    ),
                                    modifier = Modifier.testTag("settings_admin_mandatory_switch")
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            NexaPrimaryButton(
                                text = "Publicar versión en la nube",
                                icon = Icons.Default.Save,
                                onClick = {
                                    val code = adminVersionCodeDraft.toIntOrNull() ?: (BuildConfig.VERSION_CODE + 1)
                                    onPublishAppUpdate(
                                        adminVersionNameDraft,
                                        code,
                                        adminReleaseNotesDraft,
                                        adminReleaseUrlDraft,
                                        adminRepoSlugDraft,
                                        adminMandatoryDraft
                                    )
                                },
                                testTagName = "settings_admin_publish_button",
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // Footer card with dynamically resolved installed package version
            item {
                val installedVersionName = remember(context) {
                    resolveInstalledVersionName(context)
                }
                SettingsVersionFooterCard(
                    installedVersionName = installedVersionName
                )
            }
        }
    }
}

private fun resolveInstalledVersionName(context: Context): String {
    val packageVersion = runCatching {
        @Suppress("DEPRECATION")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(
                context.packageName,
                PackageManager.PackageInfoFlags.of(0)
            ).versionName
        } else {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }
    }.getOrNull().orEmpty().trim()

    return packageVersion
        .ifBlank { BuildConfig.VERSION_NAME.trim() }
        .removePrefix("v")
        .removePrefix("V")
}

@Composable
private fun SettingsVersionFooterCard(
    installedVersionName: String,
    modifier: Modifier = Modifier
) {
    val cardShape = RoundedCornerShape(20.dp)
    Surface(
        shape = cardShape,
        color = Color.Transparent,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.verticalGradient(
                listOf(
                    NexaHairlineHighlight.copy(alpha = 0.50f),
                    NexaHairlineBorder.copy(alpha = 0.78f)
                )
            )
        ),
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .testTag("settings_footer_card")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            Canvas(
                modifier = Modifier.matchParentSize()
            ) {
                val w = size.width
                val h = size.height

                // Deep dark navy base gradient
                drawRect(
                    brush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color(0xFF0A111F),
                            0.55f to Color(0xFF060C18),
                            1.0f to Color(0xFF040812)
                        )
                    )
                )

                // Soft central atmospheric blue glow behind version text
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            NexaElectricBlue.copy(alpha = 0.14f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.50f, h * 0.42f),
                        radius = w * 0.48f
                    ),
                    radius = w * 0.48f,
                    center = Offset(w * 0.50f, h * 0.42f)
                )

                // Bottom-left layered technological blue waves
                val leftWaveOuter = Path().apply {
                    moveTo(0f, h * 0.34f)
                    cubicTo(w * 0.11f, h * 0.56f, w * 0.24f, h * 0.80f, w * 0.42f, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(
                    path = leftWaveOuter,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            NexaElectricBlue.copy(alpha = 0.28f),
                            NexaSkyAccent.copy(alpha = 0.14f),
                            Color.Transparent
                        ),
                        start = Offset(0f, h * 0.45f),
                        end = Offset(w * 0.42f, h)
                    )
                )

                val leftWaveInner = Path().apply {
                    moveTo(0f, h * 0.52f)
                    cubicTo(w * 0.10f, h * 0.72f, w * 0.20f, h * 0.86f, w * 0.33f, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(
                    path = leftWaveInner,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            NexaSkyAccent.copy(alpha = 0.24f),
                            NexaElectricBlue.copy(alpha = 0.10f),
                            Color.Transparent
                        ),
                        start = Offset(0f, h * 0.60f),
                        end = Offset(w * 0.33f, h)
                    )
                )

                val leftRibbon = Path().apply {
                    moveTo(0f, h * 0.48f)
                    cubicTo(w * 0.12f, h * 0.66f, w * 0.21f, h * 0.84f, w * 0.36f, h)
                }
                drawPath(
                    path = leftRibbon,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            NexaBrightCyan.copy(alpha = 0.42f),
                            NexaElectricBlue.copy(alpha = 0.18f),
                            Color.Transparent
                        ),
                        start = Offset(0f, h * 0.48f),
                        end = Offset(w * 0.36f, h)
                    ),
                    style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
                )

                // Bottom-right layered technological blue waves
                val rightWaveOuter = Path().apply {
                    moveTo(w, h * 0.34f)
                    cubicTo(w * 0.89f, h * 0.56f, w * 0.76f, h * 0.80f, w * 0.58f, h)
                    lineTo(w, h)
                    close()
                }
                drawPath(
                    path = rightWaveOuter,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            NexaElectricBlue.copy(alpha = 0.28f),
                            NexaSkyAccent.copy(alpha = 0.14f),
                            Color.Transparent
                        ),
                        start = Offset(w, h * 0.45f),
                        end = Offset(w * 0.58f, h)
                    )
                )

                val rightWaveInner = Path().apply {
                    moveTo(w, h * 0.52f)
                    cubicTo(w * 0.90f, h * 0.72f, w * 0.80f, h * 0.86f, w * 0.67f, h)
                    lineTo(w, h)
                    close()
                }
                drawPath(
                    path = rightWaveInner,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            NexaSkyAccent.copy(alpha = 0.24f),
                            NexaElectricBlue.copy(alpha = 0.10f),
                            Color.Transparent
                        ),
                        start = Offset(w, h * 0.60f),
                        end = Offset(w * 0.67f, h)
                    )
                )

                val rightRibbon = Path().apply {
                    moveTo(w, h * 0.48f)
                    cubicTo(w * 0.88f, h * 0.66f, w * 0.79f, h * 0.84f, w * 0.64f, h)
                }
                drawPath(
                    path = rightRibbon,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            NexaBrightCyan.copy(alpha = 0.42f),
                            NexaElectricBlue.copy(alpha = 0.18f),
                            Color.Transparent
                        ),
                        start = Offset(w, h * 0.48f),
                        end = Offset(w * 0.64f, h)
                    ),
                    style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 22.dp)
            ) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = NexaPureWhite, fontWeight = FontWeight.Bold)) {
                            append("Versión ")
                        }
                        withStyle(SpanStyle(color = NexaSkyAccent, fontWeight = FontWeight.Bold)) {
                            append(installedVersionName)
                        }
                    },
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 22.sp,
                        letterSpacing = 0.3.sp
                    ),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("settings_footer_version")
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .width(26.dp)
                            .height(1.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color.Transparent, NexaIceGray.copy(alpha = 0.72f))
                                )
                            )
                    )
                    Text(
                        text = "DERECHOS RESERVADOS POR NEXA17®",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.85.sp
                        ),
                        color = NexaPureWhite.copy(alpha = 0.88f),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .testTag("settings_footer_copyright")
                    )
                    Box(
                        modifier = Modifier
                            .width(26.dp)
                            .height(1.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(NexaIceGray.copy(alpha = 0.72f), Color.Transparent)
                                )
                            )
                    )
                }
            }
        }
    }
}
