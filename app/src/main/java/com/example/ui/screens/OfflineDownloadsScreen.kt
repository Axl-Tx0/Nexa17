package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.OfflineModelKind
import com.example.domain.model.OfflineModelPack
import com.example.domain.model.OfflineModelStatus
import com.example.ui.components.ConnectivityBadge
import com.example.ui.components.NexaCard
import com.example.ui.components.NexaMetricChip
import com.example.ui.components.NexaPrimaryButton
import com.example.ui.components.NexaSecondaryButton
import com.example.ui.components.NexaTopBar
import com.example.ui.components.formatFileSize
import com.example.ui.theme.NexaBrightCyan
import com.example.ui.theme.NexaElectricBlue
import com.example.ui.theme.NexaErrorRed
import com.example.ui.theme.NexaIceGray
import com.example.ui.theme.NexaPureWhite
import com.example.ui.theme.NexaSuccessGreen
import com.example.ui.theme.NexaSurfaceBorder
import com.example.ui.theme.NexaSurfaceElevated
import com.example.ui.theme.NexaVoidBlack

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OfflineDownloadsScreen(
    models: List<OfflineModelPack>,
    isOnline: Boolean,
    onBack: (() -> Unit)? = null,
    onDownloadModel: (String) -> Unit,
    onCancelDownload: (String) -> Unit,
    onDeleteModel: (String) -> Unit
) {
    val installedCount = models.count { it.status == OfflineModelStatus.INSTALLED }
    val installedBytes = models.filter { it.status == OfflineModelStatus.INSTALLED }.sumOf { it.downloadedBytes }

    Scaffold(
        containerColor = NexaVoidBlack,
        topBar = {
            NexaTopBar(
                title = "Descargas offline",
                subtitle = "Modelos locales y recursos sin Internet",
                onBack = onBack,
                actions = {
                    ConnectivityBadge(isOnline = isOnline, modifier = Modifier.padding(end = 12.dp))
                }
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
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .background(NexaVoidBlack)
                .testTag("offline_downloads_screen")
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    NexaMetricChip(
                        label = "INSTALADOS",
                        value = "$installedCount de ${models.size}",
                        accent = NexaSuccessGreen,
                        modifier = Modifier.weight(1f)
                    )
                    NexaMetricChip(
                        label = "ESPACIO USADO",
                        value = formatFileSize(installedBytes),
                        accent = NexaBrightCyan,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                NexaCard {
                    Text(
                        text = "Funcionamiento 100% honesto en modo Offline",
                        style = MaterialTheme.typography.titleMedium,
                        color = NexaPureWhite,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Con 'NEXA Vocal VAD v1' instalado puedes alinear letras con el audio localmente sin Internet. Si no hay modelos instalados, NEXA17 habilita siempre el modo Tap-to-Sync manual y nunca reparte palabras falsamente.",
                        style = MaterialTheme.typography.bodySmall,
                        color = NexaIceGray
                    )
                }
            }

            items(models, key = { it.id }) { pack ->
                NexaCard(
                    highlighted = pack.status == OfflineModelStatus.INSTALLED,
                    modifier = Modifier.testTag("offline_model_card_${pack.id}")
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = pack.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = NexaPureWhite,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${pack.subtitle} · v${pack.version}",
                                style = MaterialTheme.typography.labelMedium,
                                color = NexaBrightCyan
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = NexaSurfaceElevated,
                            border = BorderStroke(1.dp, NexaSurfaceBorder)
                        ) {
                            Text(
                                text = formatFileSize(pack.expectedSizeBytes),
                                style = MaterialTheme.typography.labelMedium,
                                color = NexaPureWhite,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = pack.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = NexaIceGray
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        pack.capabilities.forEach { cap ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = NexaElectricBlue.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = cap,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NexaBrightCyan,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    when (pack.status) {
                        OfflineModelStatus.DOWNLOADING -> {
                            LinearProgressIndicator(
                                progress = { pack.progress },
                                color = NexaBrightCyan,
                                trackColor = NexaSurfaceElevated,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(999.dp))
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "${formatFileSize(pack.downloadedBytes)} / ${formatFileSize(pack.expectedSizeBytes)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NexaIceGray
                                )
                                Text(
                                    text = "${(pack.progress * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = NexaBrightCyan
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            NexaSecondaryButton(
                                text = "Cancelar descarga",
                                icon = Icons.Default.Cancel,
                                onClick = { onCancelDownload(pack.id) },
                                testTagName = "cancel_model_${pack.id}",
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        OfflineModelStatus.INSTALLED -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = NexaSuccessGreen)
                                    Text(
                                        text = "Instalado y listo offline",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = NexaSuccessGreen
                                    )
                                }
                                NexaSecondaryButton(
                                    text = "Eliminar",
                                    icon = Icons.Default.DeleteOutline,
                                    onClick = { onDeleteModel(pack.id) },
                                    testTagName = "delete_model_${pack.id}"
                                )
                            }
                        }

                        OfflineModelStatus.ERROR -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = NexaErrorRed)
                                Text(
                                    text = pack.errorMessage ?: "Error en descarga",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NexaErrorRed
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            NexaPrimaryButton(
                                text = "REINTENTAR",
                                icon = Icons.Default.CloudDownload,
                                onClick = { onDownloadModel(pack.id) },
                                testTagName = "retry_model_${pack.id}",
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        OfflineModelStatus.NOT_DOWNLOADED -> {
                            val needsNetwork = pack.kind == OfflineModelKind.REMOTE_BINARY
                            NexaPrimaryButton(
                                text = if (needsNetwork) "DESCARGAR (${formatFileSize(pack.expectedSizeBytes)})" else "INSTALAR PAQUETE LOCAL",
                                icon = Icons.Default.CloudDownload,
                                enabled = !needsNetwork || isOnline,
                                onClick = { onDownloadModel(pack.id) },
                                testTagName = "download_model_${pack.id}",
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (needsNetwork && !isOnline) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Conéctate a Internet para descargar este modelo neuronal.",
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
}
