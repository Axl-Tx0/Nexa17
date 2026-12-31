package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.ShoppingBasket
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.core.ApkUploadUiState
import com.example.core.AppUpdateChecker
import com.example.core.AppUpdateState
import com.example.domain.model.AppSettings
import com.example.domain.model.AspectRatioFormat
import com.example.domain.model.ExportQuality
import com.example.domain.model.SyncPreference
import com.example.ui.components.NexaPrimaryButton
import com.example.ui.components.SettingsAtmosphericBackground
import com.example.ui.components.SettingsCardHeaderRow
import com.example.ui.components.SettingsGlassCard
import com.example.ui.components.SettingsIconBadge
import com.example.ui.components.SettingsOutlinedActionPillButton
import com.example.ui.components.SettingsSegmentPillButton
import com.example.ui.components.SettingsSyncModeOptionRow
import com.example.ui.components.SettingsVersionFooterCard
import com.example.ui.components.formatFileSize
import com.example.ui.theme.NexaBlueButtonEnd
import com.example.ui.theme.NexaBlueButtonStart
import com.example.ui.theme.NexaBrightCyan
import com.example.ui.theme.NexaElectricBlue
import com.example.ui.theme.NexaErrorRed
import com.example.ui.theme.NexaHairlineBorder
import com.example.ui.theme.NexaIceGray
import com.example.ui.theme.NexaPureWhite
import com.example.ui.theme.NexaSkyAccent
import com.example.ui.theme.NexaSuccessGreen
import com.example.ui.theme.NexaSurfaceBorder
import com.example.ui.theme.NexaVoidBlack
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.viewmodel.NexaAccountUiState
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    settings: AppSettings,
    cacheSizeBytes: Long,
    accountState: NexaAccountUiState = NexaAccountUiState(isInitializing = false),
    appUpdateState: AppUpdateState = AppUpdateState.Idle,
    adminGithubToken: String = "",
    apkUploadState: ApkUploadUiState = ApkUploadUiState.Idle,
    onCheckForUpdates: () -> Unit = {},
    onPublishAppUpdate: (versionName: String, versionCode: Int, notes: String, releaseUrl: String, githubSlug: String, isMandatory: Boolean) -> Unit = { _, _, _, _, _, _ -> },
    onSaveAdminGithubToken: (String) -> Unit = {},
    onInspectLocalApk: (Uri) -> Unit = {},
    onClearSelectedApk: () -> Unit = {},
    onSyncLatestGithubRelease: (githubRepoSlug: String, onLoaded: (versionName: String, notes: String, releaseUrl: String) -> Unit) -> Unit = { _, _ -> },
    onUploadApkAndPublish: (versionName: String, versionCode: Int, releaseNotes: String, githubRepoSlug: String, githubToken: String, isMandatory: Boolean) -> Unit = { _, _, _, _, _, _ -> },
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onRefreshCache: () -> Unit,
    onClearCache: () -> Unit,
    onSignOut: () -> Unit = {}
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val installedVersionName = remember(context) { resolveInstalledVersionName(context) }
    val installedVersionCode = remember(context) { resolveInstalledVersionCode(context) }

    var isPreparingDownload by remember { mutableStateOf(false) }
    var downloadErrorMessage by remember(appUpdateState) { mutableStateOf<String?>(null) }
    var serverUrlDraft by remember(settings.customAlignmentServerUrl) {
        mutableStateOf(settings.customAlignmentServerUrl)
    }
    var showServerEndpointPanel by remember { mutableStateOf(false) }
    var showAdminPublishPanel by remember { mutableStateOf(false) }
    var adminVersionNameDraft by remember { mutableStateOf(AppUpdateChecker.suggestNextVersionName(BuildConfig.VERSION_NAME)) }
    var adminVersionCodeDraft by remember { mutableStateOf((BuildConfig.VERSION_CODE + 1).toString()) }
    var adminReleaseNotesDraft by remember { mutableStateOf("Mejoras de rendimiento y correcciones en NEXA17.") }
    var adminReleaseUrlDraft by remember { mutableStateOf("") }
    var adminRepoSlugDraft by remember(settings.githubRepoSlug) {
        mutableStateOf(settings.githubRepoSlug.ifBlank { "Axl-Tx0/Nexa17" })
    }
    var adminTokenDraft by remember(adminGithubToken) { mutableStateOf(adminGithubToken) }
    var showGithubToken by remember { mutableStateOf(false) }
    var adminMandatoryDraft by remember { mutableStateOf(true) }

    val apkPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onInspectLocalApk(uri)
        }
    }

    LaunchedEffect(apkUploadState) {
        when (apkUploadState) {
            is ApkUploadUiState.Ready -> {
                adminVersionNameDraft = apkUploadState.apk.versionName
                adminVersionCodeDraft = apkUploadState.apk.versionCode.toString()
            }
            is ApkUploadUiState.Completed -> {
                adminReleaseUrlDraft = apkUploadState.downloadUrl
            }
            else -> Unit
        }
    }

    LaunchedEffect(Unit) {
        onRefreshCache()
    }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = Modifier
            .fillMaxSize()
            .background(NexaVoidBlack)
    ) {
        SettingsAtmosphericBackground(modifier = Modifier.fillMaxSize())

        LazyColumn(
            contentPadding = PaddingValues(
                start = 14.dp,
                end = 14.dp,
                bottom = 18.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .statusBarsPadding()
                .testTag("settings_screen")
        ) {
            // Top Page Title & Subtitle matching the atmospheric edge-to-edge header
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 2.dp, top = 8.dp, bottom = 2.dp)
                ) {
                    Text(
                        text = "Configuración",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = SpaceGroteskFamily,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = NexaPureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Motor de sincronización, exportación y privacidad",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.sp
                        ),
                        color = Color(0xFFC5D0E0),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // 1. Account & License Card
            if (accountState.currentUser != null) {
                item {
                    val userEmail = accountState.currentUser.email ?: accountState.profile?.email.orEmpty()
                    val userName = accountState.currentUser.displayName?.takeIf { it.isNotBlank() }
                        ?: accountState.profile?.displayName?.takeIf { it.isNotBlank() }
                        ?: userEmail.substringBefore('@')
                    val isAdmin = accountState.isAdmin
                    val accentBorderColor = if (isAdmin) NexaSuccessGreen else NexaBrightCyan

                    SettingsGlassCard(
                        contentPadding = PaddingValues(horizontal = 13.dp, vertical = 11.dp)
                    ) {
                        SettingsCardHeaderRow(
                            icon = Icons.Outlined.Person,
                            title = "Cuenta y licencia",
                            subtitle = if (isAdmin) {
                                "Administrador verificado · Exportación MP4 sin marca de agua"
                            } else {
                                "Usuario estándar · Pequeña marca de agua \"Nexa17\" abajo a la izquierda"
                            }
                        )
                        Spacer(modifier = Modifier.height(9.dp))

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF080E19),
                            border = BorderStroke(1.dp, accentBorderColor.copy(alpha = 0.68f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.VerifiedUser,
                                    contentDescription = null,
                                    tint = accentBorderColor,
                                    modifier = Modifier.size(26.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = userName,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = NexaPureWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (userEmail.isNotBlank()) {
                                        Text(
                                            text = userEmail,
                                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                                            color = Color(0xFFC5D0E0),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(5.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(
                                                    if (isAdmin) Color(0xFF0B8A5B) else NexaElectricBlue.copy(alpha = 0.25f)
                                                )
                                                .border(
                                                    width = 1.dp,
                                                    color = accentBorderColor.copy(alpha = 0.85f),
                                                    shape = RoundedCornerShape(999.dp)
                                                )
                                                .then(
                                                    if (isAdmin) {
                                                        Modifier.clickable { showAdminPublishPanel = !showAdminPublishPanel }
                                                    } else {
                                                        Modifier
                                                    }
                                                )
                                                .padding(horizontal = 10.dp, vertical = 3.dp)
                                        ) {
                                            Text(
                                                text = if (isAdmin) "ROL ADMIN (AXL)" else "USUARIO ESTÁNDAR",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = Color.White
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(Color(0xFF141E2E))
                                                .border(
                                                    width = 1.dp,
                                                    color = NexaHairlineBorder,
                                                    shape = RoundedCornerShape(999.dp)
                                                )
                                                .padding(horizontal = 10.dp, vertical = 3.dp)
                                        ) {
                                            Text(
                                                text = if (isAdmin) "LIMPIO" else "MARCA: Nexa17",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                ),
                                                color = Color(0xFFDCE5F2)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(9.dp))

                        SettingsOutlinedActionPillButton(
                            text = "Cerrar sesión",
                            icon = Icons.AutoMirrored.Filled.Logout,
                            onClick = onSignOut,
                            heightDp = 40,
                            testTagName = "settings_sign_out_button",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // 2. Sync Engine Mode Card
            item {
                SettingsGlassCard(
                    contentPadding = PaddingValues(horizontal = 13.dp, vertical = 11.dp)
                ) {
                    SettingsCardHeaderRow(
                        icon = Icons.Outlined.CloudUpload,
                        title = "Modo de sincronización",
                        subtitle = "Controla cómo trabaja NEXA17 online y offline"
                    )
                    Spacer(modifier = Modifier.height(9.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        SyncPreference.entries.forEach { pref ->
                            SettingsSyncModeOptionRow(
                                preference = pref,
                                selected = settings.syncPreference == pref,
                                onClick = { onUpdateSettings { it.copy(syncPreference = pref) } },
                                modifier = Modifier.testTag("settings_sync_${pref.name}")
                            )
                        }
                    }
                }
            }

            // 3. Default Project Format & Export Quality Card
            item {
                SettingsGlassCard(
                    contentPadding = PaddingValues(horizontal = 13.dp, vertical = 11.dp)
                ) {
                    SettingsCardHeaderRow(
                        icon = Icons.Default.Tune,
                        title = "Valores predeterminados",
                        subtitle = "Aplicados al crear nuevos proyectos"
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    // Formato de proyecto row
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Formato de proyecto",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = NexaPureWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(0.92f)
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1.08f)
                        ) {
                            AspectRatioFormat.entries.forEach { fmt ->
                                SettingsSegmentPillButton(
                                    text = fmt.ratioLabel,
                                    selected = settings.defaultAspectRatio == fmt,
                                    onClick = { onUpdateSettings { it.copy(defaultAspectRatio = fmt) } },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Calidad de exportación (MP4) row
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Calidad de exportación (MP4)",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = NexaPureWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(0.92f)
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1.08f)
                        ) {
                            ExportQuality.entries.forEach { q ->
                                val itemWeight = if (q == ExportQuality.FULL_HD_1080P) 1.24f else 0.86f
                                SettingsSegmentPillButton(
                                    text = q.label,
                                    selected = settings.defaultQuality == q,
                                    onClick = { onUpdateSettings { it.copy(defaultQuality = q) } },
                                    modifier = Modifier.weight(itemWeight)
                                )
                            }
                        }
                    }
                }
            }

            // 4. Auto-save Standalone Card
            item {
                SettingsGlassCard(
                    contentPadding = PaddingValues(horizontal = 13.dp, vertical = 10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        SettingsIconBadge(icon = Icons.Outlined.Save)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Guardado automático",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = NexaPureWhite
                            )
                            Text(
                                text = "Guarda cada cambio al instante en este dispositivo",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                color = NexaIceGray,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Switch(
                            checked = settings.autoSaveEnabled,
                            onCheckedChange = { enabled -> onUpdateSettings { it.copy(autoSaveEnabled = enabled) } },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = NexaElectricBlue,
                                uncheckedThumbColor = NexaIceGray,
                                uncheckedTrackColor = Color(0xFF141E30),
                                uncheckedBorderColor = NexaHairlineBorder
                            ),
                            modifier = Modifier.testTag("settings_autosave_switch")
                        )
                    }
                }
            }

            // 5. Optional Custom Alignment Server Standalone Expandable Card
            item {
                val chevronRotation by animateFloatAsState(
                    targetValue = if (showServerEndpointPanel) 90f else 0f,
                    label = "server_chevron"
                )
                SettingsGlassCard(
                    contentPadding = PaddingValues(horizontal = 13.dp, vertical = 10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showServerEndpointPanel = !showServerEndpointPanel }
                    ) {
                        SettingsIconBadge(icon = Icons.Default.Link)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Servidor propio de alineación (opcional)",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = NexaPureWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (settings.customAlignmentServerUrl.isNotBlank()) {
                                    settings.customAlignmentServerUrl
                                } else {
                                    "Conecta tu API REST WhisperX/MFA (POST multipart: audio, lyrics)"
                                },
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                color = if (settings.customAlignmentServerUrl.isNotBlank()) NexaSkyAccent else NexaIceGray,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Configurar servidor",
                            tint = NexaPureWhite,
                            modifier = Modifier
                                .size(22.dp)
                                .rotate(chevronRotation)
                        )
                    }

                    AnimatedVisibility(visible = showServerEndpointPanel) {
                        Column {
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedTextField(
                                value = serverUrlDraft,
                                onValueChange = { serverUrlDraft = it },
                                placeholder = {
                                    Text(
                                        "https://tu-servidor.com/api/v1/align",
                                        color = NexaIceGray.copy(alpha = 0.55f)
                                    )
                                },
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
                            Spacer(modifier = Modifier.height(8.dp))
                            SettingsOutlinedActionPillButton(
                                text = "Guardar endpoint",
                                icon = Icons.Default.Save,
                                onClick = {
                                    onUpdateSettings { it.copy(customAlignmentServerUrl = serverUrlDraft.trim()) }
                                    showServerEndpointPanel = false
                                },
                                heightDp = 40,
                                testTagName = "settings_save_server_button",
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // 6. Temporary Storage / Cache Cleanup Standalone Compact Card
            item {
                SettingsGlassCard(
                    contentPadding = PaddingValues(horizontal = 13.dp, vertical = 10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        SettingsIconBadge(icon = Icons.Outlined.ShoppingBasket)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Almacenamiento temporal",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = NexaPureWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Caché actual: ${formatFileSize(cacheSizeBytes)}",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                color = NexaIceGray,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        SettingsOutlinedActionPillButton(
                            text = "Limpiar caché",
                            icon = Icons.Outlined.Delete,
                            onClick = onClearCache,
                            heightDp = 36,
                            testTagName = "settings_clear_cache_button"
                        )
                    }
                }
            }

            // 7. NEXA17 Updates Standalone Card (with dynamic status + admin publish drawer)
            item {
                SettingsGlassCard(
                    highlighted = appUpdateState is AppUpdateState.UpdateAvailable,
                    contentPadding = PaddingValues(horizontal = 13.dp, vertical = 10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .then(
                                    if (accountState.isAdmin) {
                                        Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { showAdminPublishPanel = !showAdminPublishPanel }
                                            .testTag("settings_admin_toggle_publish")
                                    } else {
                                        Modifier
                                    }
                                )
                        ) {
                            SettingsIconBadge(icon = Icons.Default.Download)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Actualizaciones de NEXA17",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = NexaPureWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Versión instalada: v$installedVersionName (Compilación $installedVersionCode) · Detección automática",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = 10.5.sp,
                                        lineHeight = 13.5.sp
                                    ),
                                    color = NexaIceGray,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        val isChecking = appUpdateState is AppUpdateState.Checking
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        if (isChecking) listOf(NexaSurfaceBorder, NexaSurfaceBorder)
                                        else listOf(NexaBlueButtonStart, NexaBlueButtonEnd)
                                    )
                                )
                                .clickable(enabled = !isChecking, onClick = onCheckForUpdates)
                                .testTag("settings_check_updates_button")
                                .padding(horizontal = 13.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = if (isChecking) "Buscando..." else "Buscar\nactualizaciones",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 11.sp,
                                    lineHeight = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = Color.White,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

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
                                    modifier = Modifier.size(16.dp)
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
                                    modifier = Modifier.padding(10.dp)
                                ) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = NexaSuccessGreen, modifier = Modifier.size(18.dp))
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
                            val effectiveSlug = appUpdateState.githubRepoSlug.ifBlank { settings.githubRepoSlug }
                            val hasDownloadLink = appUpdateState.releaseUrl.isNotBlank() ||
                                effectiveSlug.isNotBlank() ||
                                appUpdateState.releaseWarning.isNotBlank()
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
                                    if (appUpdateState.releaseWarning.isNotBlank()) {
                                        Text(
                                            text = appUpdateState.releaseWarning,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = NexaErrorRed
                                        )
                                    }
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
                                                        githubRepoSlug = effectiveSlug,
                                                        currentVersionName = BuildConfig.VERSION_NAME,
                                                        targetVersionName = appUpdateState.latestVersion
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
                                                        downloadErrorMessage = appUpdateState.releaseWarning.ifBlank {
                                                            if (AppUpdateChecker.isStaleGithubReleaseUrl(appUpdateState.releaseUrl, appUpdateState.latestVersion)) {
                                                                AppUpdateChecker.buildStaleReleaseWarning(appUpdateState.releaseUrl, appUpdateState.latestVersion)
                                                            } else {
                                                                "El APK v$cleanLatest aún no está disponible en GitHub."
                                                            }
                                                        }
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
                                    modifier = Modifier.padding(10.dp)
                                ) {
                                    Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = NexaErrorRed, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = appUpdateState.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = NexaPureWhite
                                    )
                                }
                            }
                        }
                    }

                    // Admin publish controls (revealed on tap of Actualizaciones card or ROL ADMIN badge)
                    AnimatedVisibility(visible = accountState.isAdmin && showAdminPublishPanel) {
                        val isBusyUploading = apkUploadState is ApkUploadUiState.Uploading ||
                            apkUploadState is ApkUploadUiState.PreparingApk
                        val stagedApk = (apkUploadState as? ApkUploadUiState.Ready)?.apk

                        Column {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Panel Admin · Subir y publicar actualización",
                                style = MaterialTheme.typography.labelLarge,
                                color = NexaSkyAccent,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(8.dp))

                            // Direct APK uploader block (zero-permission SAF picker -> GitHub Releases -> Firestore)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFF0A1220),
                                border = BorderStroke(
                                    1.dp,
                                    if (stagedApk != null) NexaSuccessGreen.copy(alpha = 0.55f) else NexaHairlineBorder
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(11.dp)
                                ) {
                                    Text(
                                        text = "Subir archivo .apk desde este teléfono",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = NexaPureWhite,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Selecciona el APK compilado: la app lee su versión automáticamente, lo sube a GitHub Releases y activa la descarga directa para todos.",
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                        color = NexaIceGray
                                    )
                                    SettingsOutlinedActionPillButton(
                                        text = if (stagedApk != null) "Cambiar archivo .apk" else "Seleccionar archivo .apk",
                                        icon = Icons.Default.CloudUpload,
                                        onClick = {
                                            if (!isBusyUploading) {
                                                apkPickerLauncher.launch(
                                                    arrayOf(
                                                        "application/vnd.android.package-archive",
                                                        "application/octet-stream",
                                                        "*/*"
                                                    )
                                                )
                                            }
                                        },
                                        heightDp = 38,
                                        testTagName = "settings_admin_pick_apk_button",
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    when (apkUploadState) {
                                        ApkUploadUiState.Idle -> Unit
                                        is ApkUploadUiState.PreparingApk -> {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                CircularProgressIndicator(
                                                    color = NexaBrightCyan,
                                                    strokeWidth = 2.dp,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = apkUploadState.message,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = NexaBrightCyan
                                                )
                                            }
                                        }
                                        is ApkUploadUiState.Ready -> {
                                            val meta = apkUploadState.apk
                                            val isOlderOrSameAsInstalled = !AppUpdateChecker.isRemoteVersionNewer(
                                                installedVersionName,
                                                meta.versionName
                                            ) && meta.versionCode.toLong() <= installedVersionCode
                                            val typedMismatch = AppUpdateChecker.isRemoteVersionNewer(
                                                meta.versionName,
                                                adminVersionNameDraft
                                            )
                                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(NexaSuccessGreen.copy(alpha = 0.14f))
                                                        .border(
                                                            1.dp,
                                                            NexaSuccessGreen.copy(alpha = 0.45f),
                                                            RoundedCornerShape(10.dp)
                                                        )
                                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.CheckCircle,
                                                        contentDescription = null,
                                                        tint = NexaSuccessGreen,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = meta.originalFileName,
                                                            style = MaterialTheme.typography.labelMedium,
                                                            color = NexaPureWhite,
                                                            fontWeight = FontWeight.SemiBold,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            text = "Detectado: v${meta.versionName} · Comp. ${meta.versionCode} · ${formatFileSize(meta.fileSizeBytes)}",
                                                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                                            color = NexaIceGray
                                                        )
                                                    }
                                                    IconButton(
                                                        onClick = onClearSelectedApk,
                                                        modifier = Modifier
                                                            .size(32.dp)
                                                            .testTag("settings_admin_clear_apk_button")
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Close,
                                                            contentDescription = "Quitar APK seleccionado",
                                                            tint = NexaIceGray,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }
                                                if (isOlderOrSameAsInstalled || typedMismatch) {
                                                    Text(
                                                        text = if (typedMismatch) {
                                                            "Atención: este APK es v${meta.versionName} interno. Cambiar el texto a v${adminVersionNameDraft.trim()} no actualiza el archivo."
                                                        } else {
                                                            "Atención: este APK es v${meta.versionName} (Comp. ${meta.versionCode}), no superior a la instalada (v$installedVersionName · Comp. $installedVersionCode). Verifica que sea el APK recién compilado."
                                                        },
                                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                                        color = NexaErrorRed
                                                    )
                                                }
                                            }
                                        }
                                        is ApkUploadUiState.Uploading -> {
                                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                                LinearProgressIndicator(
                                                    progress = { (apkUploadState.progressPercent / 100f).coerceIn(0f, 1f) },
                                                    color = NexaBrightCyan,
                                                    trackColor = Color(0xFF1A2538),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(6.dp)
                                                        .clip(RoundedCornerShape(999.dp))
                                                )
                                                Text(
                                                    text = "${apkUploadState.statusText} (${apkUploadState.progressPercent}%)",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = NexaBrightCyan
                                                )
                                            }
                                        }
                                        is ApkUploadUiState.Completed -> {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(NexaSuccessGreen.copy(alpha = 0.14f))
                                                    .border(
                                                        1.dp,
                                                        NexaSuccessGreen.copy(alpha = 0.45f),
                                                        RoundedCornerShape(10.dp)
                                                    )
                                                    .padding(10.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.CheckCircle,
                                                    contentDescription = null,
                                                    tint = NexaSuccessGreen,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = "APK v${apkUploadState.versionName} subido a GitHub y publicado en la nube.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = NexaPureWhite
                                                )
                                            }
                                        }
                                        is ApkUploadUiState.Error -> {
                                            Row(
                                                verticalAlignment = Alignment.Top,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(NexaErrorRed.copy(alpha = 0.14f))
                                                    .border(
                                                        1.dp,
                                                        NexaErrorRed.copy(alpha = 0.45f),
                                                        RoundedCornerShape(10.dp)
                                                    )
                                                    .padding(10.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.ErrorOutline,
                                                    contentDescription = null,
                                                    tint = NexaErrorRed,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = apkUploadState.message,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = NexaPureWhite
                                                )
                                            }
                                        }
                                    }

                                    OutlinedTextField(
                                        value = adminTokenDraft,
                                        onValueChange = {
                                            adminTokenDraft = it
                                            onSaveAdminGithubToken(it)
                                        },
                                        label = { Text("GitHub Token (Contents: Read & Write)", color = NexaIceGray) },
                                        placeholder = { Text("github_pat_... o ghp_...", color = NexaIceGray.copy(alpha = 0.55f)) },
                                        singleLine = true,
                                        visualTransformation = if (showGithubToken) VisualTransformation.None else PasswordVisualTransformation(),
                                        trailingIcon = {
                                            IconButton(onClick = { showGithubToken = !showGithubToken }) {
                                                Icon(
                                                    imageVector = if (showGithubToken) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                                    contentDescription = if (showGithubToken) "Ocultar token" else "Mostrar token",
                                                    tint = NexaIceGray
                                                )
                                            }
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = NexaBrightCyan,
                                            unfocusedBorderColor = NexaSurfaceBorder,
                                            focusedTextColor = NexaPureWhite,
                                            unfocusedTextColor = NexaPureWhite
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("settings_admin_github_token")
                                    )
                                    Text(
                                        text = "Se guarda únicamente en este teléfono para subir tus APKs a GitHub.",
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.5.sp),
                                        color = NexaIceGray.copy(alpha = 0.85f)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedTextField(
                                value = adminVersionNameDraft,
                                onValueChange = { adminVersionNameDraft = it },
                                label = { Text("Nueva versión (ej. 1.4)", color = NexaIceGray) },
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
                                label = { Text("Código de compilación (ej. 6)", color = NexaIceGray) },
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
                                value = if (stagedApk != null) "" else adminReleaseUrlDraft,
                                onValueChange = { adminReleaseUrlDraft = it },
                                enabled = stagedApk == null,
                                label = {
                                    Text(
                                        if (stagedApk != null) "Enlace de descarga (automático al subir APK)" else "Enlace HTTPS de descarga (opcional)",
                                        color = NexaIceGray
                                    )
                                },
                                placeholder = {
                                    Text(
                                        if (stagedApk != null) "Se generará automáticamente al subir el APK" else "https://...",
                                        color = NexaIceGray.copy(alpha = 0.55f)
                                    )
                                },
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
                            val staleAdminUrl = stagedApk == null &&
                                AppUpdateChecker.isStaleGithubReleaseUrl(adminReleaseUrlDraft, adminVersionNameDraft)
                            if (staleAdminUrl) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp)
                                ) {
                                    Text(
                                        text = AppUpdateChecker.buildStaleReleaseWarning(
                                            adminReleaseUrlDraft,
                                            adminVersionNameDraft
                                        ),
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                        color = NexaErrorRed,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(onClick = { adminReleaseUrlDraft = "" }) {
                                        Text(
                                            text = "Limpiar",
                                            color = NexaBrightCyan,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = adminRepoSlugDraft,
                                onValueChange = { adminRepoSlugDraft = it },
                                label = { Text("Repo GitHub automático (usuario/repo)", color = NexaIceGray) },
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
                            Spacer(modifier = Modifier.height(8.dp))
                            SettingsOutlinedActionPillButton(
                                text = "Cargar último release de GitHub",
                                icon = Icons.Default.Refresh,
                                onClick = {
                                    onSyncLatestGithubRelease(adminRepoSlugDraft) { ver, notes, url ->
                                        if (ver.isNotBlank()) adminVersionNameDraft = ver
                                        if (notes.isNotBlank()) adminReleaseNotesDraft = notes
                                        if (url.isNotBlank()) adminReleaseUrlDraft = url
                                    }
                                },
                                heightDp = 38,
                                testTagName = "settings_admin_sync_github_button",
                                modifier = Modifier.fillMaxWidth()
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
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = NexaElectricBlue
                                    ),
                                    modifier = Modifier.testTag("settings_admin_mandatory_switch")
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            NexaPrimaryButton(
                                text = when {
                                    isBusyUploading -> "Subiendo APK..."
                                    stagedApk != null -> "Subir APK y publicar en la nube"
                                    else -> "Publicar versión en la nube"
                                },
                                icon = if (stagedApk != null) Icons.Default.CloudUpload else Icons.Default.Save,
                                enabled = !isBusyUploading,
                                onClick = {
                                    val code = adminVersionCodeDraft.toIntOrNull() ?: (BuildConfig.VERSION_CODE + 1)
                                    val cleanToken = adminTokenDraft.trim()
                                    if (cleanToken.isNotBlank()) {
                                        onSaveAdminGithubToken(cleanToken)
                                    }
                                    if (stagedApk != null) {
                                        onUploadApkAndPublish(
                                            adminVersionNameDraft,
                                            code,
                                            adminReleaseNotesDraft,
                                            adminRepoSlugDraft,
                                            cleanToken,
                                            adminMandatoryDraft
                                        )
                                    } else {
                                        onPublishAppUpdate(
                                            adminVersionNameDraft,
                                            code,
                                            adminReleaseNotesDraft,
                                            adminReleaseUrlDraft,
                                            adminRepoSlugDraft,
                                            adminMandatoryDraft
                                        )
                                    }
                                },
                                testTagName = "settings_admin_publish_button",
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // 8. Footer Card with dynamic installed version & technological wave finish
            item {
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

private fun resolveInstalledVersionCode(context: Context): Long {
    val packageCode = runCatching {
        @Suppress("DEPRECATION")
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(
                context.packageName,
                PackageManager.PackageInfoFlags.of(0)
            )
        } else {
            context.packageManager.getPackageInfo(context.packageName, 0)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) info.longVersionCode else info.versionCode.toLong()
    }.getOrNull()

    return packageCode?.takeIf { it > 0L } ?: BuildConfig.VERSION_CODE.toLong()
}
