package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.domain.model.AppSettings
import com.example.domain.model.AspectRatioFormat
import com.example.domain.model.ExportQuality
import com.example.domain.model.SyncPreference
import com.example.ui.components.NexaCard
import com.example.ui.components.NexaOfficialLogo
import com.example.ui.components.NexaSecondaryButton
import com.example.ui.components.NexaTopBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.formatFileSize
import com.example.ui.theme.NexaBrightCyan
import com.example.ui.theme.NexaElectricBlue
import com.example.ui.theme.NexaIceGray
import com.example.ui.theme.NexaPureWhite
import com.example.ui.theme.NexaSurfaceBorder
import com.example.ui.theme.NexaSurfaceElevated
import com.example.ui.theme.NexaVoidBlack

@Composable
fun SettingsScreen(
    settings: AppSettings,
    cacheSizeBytes: Long,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onRefreshCache: () -> Unit,
    onClearCache: () -> Unit
) {
    var serverUrlDraft by remember(settings.customAlignmentServerUrl) {
        mutableStateOf(settings.customAlignmentServerUrl)
    }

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

            // About NEXA17 with Unmodified Official Logo
            item {
                NexaCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        NexaOfficialLogo(size = 56.dp, cornerRadius = 14.dp)
                        Column {
                            Text("NEXA17", style = MaterialTheme.typography.titleLarge, color = NexaPureWhite, fontWeight = FontWeight.Bold)
                            Text("CREATE · SYNC · EXPORT", style = MaterialTheme.typography.labelMedium, color = NexaBrightCyan)
                            Text(
                                text = "Versión ${BuildConfig.VERSION_NAME} · Media3 H.264/AAC · Sin claves privadas en el APK",
                                style = MaterialTheme.typography.bodySmall,
                                color = NexaIceGray
                            )
                        }
                    }
                }
            }
        }
    }
}
