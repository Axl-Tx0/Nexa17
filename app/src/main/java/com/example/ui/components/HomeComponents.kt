package com.example.ui.components

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FileCopy
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.domain.model.VideoProject
import com.example.ui.theme.NexaBlueButtonEnd
import com.example.ui.theme.NexaBlueButtonStart
import com.example.ui.theme.NexaBrightCyan
import com.example.ui.theme.NexaCardNavyBottom
import com.example.ui.theme.NexaCardNavyTop
import com.example.ui.theme.NexaElectricBlue
import com.example.ui.theme.NexaErrorRed
import com.example.ui.theme.NexaHairlineBorder
import com.example.ui.theme.NexaHairlineHighlight
import com.example.ui.theme.NexaIceGray
import com.example.ui.theme.NexaNavyCanvas
import com.example.ui.theme.NexaPureWhite
import com.example.ui.theme.NexaSkyAccent
import com.example.ui.theme.NexaSuccessGreen
import com.example.ui.theme.NexaSurfaceDark
import com.example.ui.theme.NexaWarningAmber
import com.example.ui.theme.SpaceGroteskFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ServiceStatusDisplay(
    val statusText: String,
    val statusColor: Color,
    val endpointText: String,
    val endpointIcon: ImageVector,
    val isHealthy: Boolean
)

@Composable
fun HomeHeroHeader(
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
    ) {
        // Full-bleed atmospheric studio background melting cleanly into the deep navy canvas
        Image(
            painter = painterResource(id = R.drawable.img_home_header_bg_1796329815418),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .matchParentSize()
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to NexaNavyCanvas.copy(alpha = 0.25f),
                            0.55f to NexaNavyCanvas.copy(alpha = 0.50f),
                            0.85f to NexaNavyCanvas.copy(alpha = 0.90f),
                            1.0f to NexaNavyCanvas
                        )
                    )
                )
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 18.dp, end = 10.dp, top = 16.dp, bottom = 22.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.weight(1f)
            ) {
                NexaOfficialLogo(
                    size = 64.dp,
                    cornerRadius = 16.dp
                )
                Column(verticalArrangement = Arrangement.Center) {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(
                                SpanStyle(
                                    color = NexaPureWhite,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontStyle = FontStyle.Italic
                                )
                            ) {
                                append("NEXA")
                            }
                            withStyle(
                                SpanStyle(
                                    color = NexaSkyAccent,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontStyle = FontStyle.Italic
                                )
                            ) {
                                append("17")
                            }
                        },
                        fontFamily = SpaceGroteskFamily,
                        fontSize = 31.sp,
                        lineHeight = 34.sp,
                        letterSpacing = 0.8.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "CREATE  •  SYNC  •  EXPORT",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 1.6.sp
                        ),
                        color = NexaPureWhite.copy(alpha = 0.86f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("home_header_settings_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = stringResource(R.string.cd_open_settings),
                    tint = NexaPureWhite.copy(alpha = 0.92f),
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

@Composable
fun ServiceStatusCard(
    status: ServiceStatusDisplay,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dotColor by animateColorAsState(
        targetValue = status.statusColor,
        animationSpec = tween(250),
        label = "service_status_dot"
    )
    val cardShape = RoundedCornerShape(18.dp)

    Surface(
        shape = cardShape,
        color = Color.Transparent,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.verticalGradient(
                listOf(NexaHairlineHighlight.copy(alpha = 0.65f), NexaHairlineBorder)
            )
        ),
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(
                Brush.verticalGradient(listOf(NexaCardNavyTop, NexaCardNavyBottom))
            )
            .clickable(onClick = onClick)
            .testTag("home_service_status_card")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp)
        ) {
            // Left circular engine badge
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            if (status.isHealthy) {
                                listOf(NexaBlueButtonStart, NexaBlueButtonEnd)
                            } else {
                                listOf(NexaWarningAmber.copy(alpha = 0.85f), NexaWarningAmber.copy(alpha = 0.45f))
                            }
                        )
                    )
            ) {
                Icon(
                    imageVector = if (status.isHealthy) Icons.Rounded.PlayArrow else Icons.Outlined.CloudOff,
                    contentDescription = null,
                    tint = NexaPureWhite,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Left status column
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.home_service_status_label),
                    style = MaterialTheme.typography.bodySmall,
                    color = NexaIceGray,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                    Text(
                        text = status.statusText,
                        style = MaterialTheme.typography.titleMedium,
                        color = dotColor,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Subtle vertical hairline divider
            Box(
                modifier = Modifier
                    .padding(horizontal = 10.dp)
                    .width(1.dp)
                    .height(34.dp)
                    .background(NexaHairlineBorder)
            )

            // Right connection endpoint column
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.home_connected_to_label),
                    style = MaterialTheme.typography.bodySmall,
                    color = NexaIceGray,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = status.endpointIcon,
                        contentDescription = null,
                        tint = NexaSkyAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = status.endpointText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = NexaSkyAccent,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun PrimaryCreateProjectButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(18.dp)
    Surface(
        shape = shape,
        color = Color.Transparent,
        shadowElevation = 6.dp,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.verticalGradient(
                listOf(
                    NexaBrightCyan.copy(alpha = 0.72f),
                    NexaElectricBlue.copy(alpha = 0.45f)
                )
            )
        ),
        modifier = modifier
            .fillMaxWidth()
            .height(60.dp)
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        NexaBlueButtonStart,
                        NexaElectricBlue,
                        NexaBlueButtonEnd
                    )
                )
            )
            .clickable(onClick = onClick)
            .testTag("home_new_project_button")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.MovieCreation,
                contentDescription = null,
                tint = NexaPureWhite,
                modifier = Modifier.size(26.dp)
            )
            Text(
                text = stringResource(R.string.home_cta_create_project),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = NexaPureWhite,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 10.dp)
            )
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = NexaPureWhite.copy(alpha = 0.9f),
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
fun QuickActionTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTagName: String,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(18.dp)
    Surface(
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.verticalGradient(
                listOf(NexaHairlineHighlight.copy(alpha = 0.55f), NexaHairlineBorder)
            )
        ),
        modifier = modifier
            .height(108.dp)
            .clip(shape)
            .background(
                Brush.verticalGradient(listOf(NexaCardNavyTop, NexaCardNavyBottom))
            )
            .clickable(onClick = onClick)
            .testTag(testTagName)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 16.dp, end = 12.dp, top = 14.dp, bottom = 14.dp)
        ) {
            Column(
                verticalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = NexaSkyAccent,
                    modifier = Modifier.size(28.dp)
                )
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = NexaPureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = NexaIceGray,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = NexaIceGray.copy(alpha = 0.72f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun PromoShowcaseBanner(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(18.dp)
    Surface(
        shape = shape,
        color = NexaCardNavyBottom,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.horizontalGradient(
                listOf(NexaHairlineHighlight.copy(alpha = 0.7f), NexaHairlineBorder)
            )
        ),
        modifier = modifier
            .fillMaxWidth()
            .height(106.dp)
            .clip(shape)
            .clickable(onClick = onClick)
            .testTag("home_promo_banner")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = R.drawable.img_home_promo_banner_1796329816879),
                contentDescription = stringResource(R.string.cd_promo_banner),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Controlled directional scrim ensuring high text contrast on the right half
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colorStops = arrayOf(
                                0.0f to Color.Transparent,
                                0.34f to NexaNavyCanvas.copy(alpha = 0.38f),
                                0.58f to NexaNavyCanvas.copy(alpha = 0.86f),
                                1.0f to NexaNavyCanvas.copy(alpha = 0.94f)
                            )
                        )
                    )
            )

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxWidth(0.64f)
                    .padding(end = 18.dp, top = 10.dp, bottom = 10.dp)
            ) {
                Text(
                    text = stringResource(R.string.home_promo_line_1),
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontStyle = FontStyle.Italic,
                    fontSize = 16.5.sp,
                    lineHeight = 19.sp,
                    color = NexaPureWhite,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(R.string.home_promo_line_2),
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontStyle = FontStyle.Italic,
                    fontSize = 18.sp,
                    lineHeight = 21.sp,
                    color = NexaSkyAccent,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.home_promo_subtitle),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                    color = NexaPureWhite.copy(alpha = 0.84f),
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun RecentProjectRowCard(
    project: VideoProject,
    onOpen: () -> Unit,
    onOpenStyles: () -> Unit,
    onDuplicate: () -> Unit,
    onDeleteRequest: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(16.dp)

    val exportSizeLabel by produceState<String?>(initialValue = null, project.lastExportPath) {
        val path = project.lastExportPath
        value = if (!path.isNullOrBlank()) {
            withContext(Dispatchers.IO) {
                runCatching {
                    val file = File(path)
                    if (file.exists() && file.length() > 0L) formatFileSize(file.length()) else null
                }.getOrNull()
            }
        } else {
            null
        }
    }
    val metadataLine = remember(project.aspectRatio, project.exportQuality, exportSizeLabel, project.effectiveDurationMs) {
        buildString {
            append(project.aspectRatio.ratioLabel)
            append(" • ")
            append(project.exportQuality.label)
            if (exportSizeLabel != null) {
                append(" • ")
                append(exportSizeLabel)
            } else if (project.effectiveDurationMs > 0L) {
                append(" • ")
                append(formatClock(project.effectiveDurationMs))
            }
        }
    }
    val relativeTimeLabel = remember(project.updatedAt) {
        formatRelativeTimestamp(project.updatedAt)
    }

    Surface(
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.verticalGradient(
                listOf(NexaHairlineHighlight.copy(alpha = 0.45f), NexaHairlineBorder)
            )
        ),
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.verticalGradient(listOf(NexaCardNavyTop, NexaCardNavyBottom))
            )
            .clickable(onClick = onOpen)
            .testTag("home_recent_project_${project.id}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp)
        ) {
            ProjectThumbnailBox(
                videoUri = project.videoUri,
                backgroundImageUri = project.backgroundImageUri
            )

            Box(
                modifier = Modifier
                    .padding(horizontal = 12.dp)
                    .width(1.dp)
                    .height(42.dp)
                    .background(NexaHairlineBorder)
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = project.name,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = NexaPureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = metadataLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = NexaIceGray,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Schedule,
                        contentDescription = null,
                        tint = NexaIceGray.copy(alpha = 0.78f),
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = relativeTimeLabel,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                        color = NexaIceGray.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("home_recent_menu_${project.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = stringResource(R.string.cd_project_options),
                        tint = NexaIceGray
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    containerColor = NexaSurfaceDark
                ) {
                    DropdownMenuItem(
                        text = { Text("Abrir proyecto", color = NexaPureWhite) },
                        leadingIcon = {
                            Icon(Icons.Outlined.FolderOpen, contentDescription = null, tint = NexaSkyAccent)
                        },
                        onClick = {
                            menuExpanded = false
                            onOpen()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Estilos y letras", color = NexaPureWhite) },
                        leadingIcon = {
                            Icon(Icons.Outlined.Style, contentDescription = null, tint = NexaSkyAccent)
                        },
                        onClick = {
                            menuExpanded = false
                            onOpenStyles()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Duplicar", color = NexaPureWhite) },
                        leadingIcon = {
                            Icon(Icons.Outlined.FileCopy, contentDescription = null, tint = NexaIceGray)
                        },
                        onClick = {
                            menuExpanded = false
                            onDuplicate()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Eliminar", color = NexaErrorRed) },
                        leadingIcon = {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = NexaErrorRed)
                        },
                        onClick = {
                            menuExpanded = false
                            onDeleteRequest()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ProjectThumbnailBox(
    videoUri: String?,
    backgroundImageUri: String?
) {
    val context = LocalContext.current
    var videoFrame by remember(videoUri) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(videoUri) {
        videoFrame = if (!videoUri.isNullOrBlank()) {
            withContext(Dispatchers.IO) {
                extractCompactVideoFrame(context, videoUri)
            }
        } else {
            null
        }
    }

    val thumbShape = RoundedCornerShape(12.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(56.dp)
            .clip(thumbShape)
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF13233E), Color(0xFF091224))
                )
            )
            .border(1.dp, NexaHairlineHighlight.copy(alpha = 0.5f), thumbShape)
    ) {
        when {
            videoFrame != null -> {
                Image(
                    bitmap = videoFrame!!.asImageBitmap(),
                    contentDescription = stringResource(R.string.cd_project_thumbnail),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            !backgroundImageUri.isNullOrBlank() -> {
                AsyncImage(
                    model = backgroundImageUri,
                    contentDescription = stringResource(R.string.cd_project_thumbnail),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                Icon(
                    imageVector = Icons.Rounded.MovieCreation,
                    contentDescription = stringResource(R.string.cd_project_thumbnail),
                    tint = NexaSkyAccent.copy(alpha = 0.55f),
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // Clean play indicator overlay when media exists
        if (videoFrame != null || !backgroundImageUri.isNullOrBlank()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(NexaNavyCanvas.copy(alpha = 0.55f))
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = NexaSkyAccent,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

private fun extractCompactVideoFrame(context: android.content.Context, uriString: String): Bitmap? {
    val retriever = MediaMetadataRetriever()
    return try {
        val uri = Uri.parse(uriString)
        if (uri.scheme == "file" || uri.scheme == null) {
            retriever.setDataSource(uri.path ?: uriString)
        } else {
            retriever.setDataSource(context, uri)
        }
        val raw = retriever.getFrameAtTime(500_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            ?: retriever.frameAtTime
        raw?.let { bmp ->
            val maxDim = 160
            val scale = minOf(maxDim.toFloat() / bmp.width.coerceAtLeast(1), maxDim.toFloat() / bmp.height.coerceAtLeast(1), 1f)
            if (scale < 1f) {
                val scaled = Bitmap.createScaledBitmap(
                    bmp,
                    (bmp.width * scale).toInt().coerceAtLeast(1),
                    (bmp.height * scale).toInt().coerceAtLeast(1),
                    true
                )
                bmp.recycle()
                scaled
            } else {
                bmp
            }
        }
    } catch (_: Exception) {
        null
    } finally {
        runCatching { retriever.release() }
    }
}

fun resolveServiceStatusDisplay(
    isOnline: Boolean,
    syncPreference: com.example.domain.model.SyncPreference,
    customServerUrl: String,
    installedOfflineCount: Int
): ServiceStatusDisplay {
    return when {
        syncPreference == com.example.domain.model.SyncPreference.OFFLINE_ONLY -> {
            if (installedOfflineCount > 0) {
                ServiceStatusDisplay(
                    statusText = "Modo offline",
                    statusColor = NexaSuccessGreen,
                    endpointText = "Motor Local VAD",
                    endpointIcon = Icons.Outlined.Memory,
                    isHealthy = true
                )
            } else {
                ServiceStatusDisplay(
                    statusText = "Solo manual",
                    statusColor = NexaWarningAmber,
                    endpointText = "Sin packs locales",
                    endpointIcon = Icons.Outlined.Memory,
                    isHealthy = false
                )
            }
        }
        isOnline -> {
            val endpoint = if (customServerUrl.isNotBlank()) "Servidor Propio" else "Servidor Global"
            ServiceStatusDisplay(
                statusText = "En línea",
                statusColor = NexaSuccessGreen,
                endpointText = endpoint,
                endpointIcon = Icons.Outlined.Language,
                isHealthy = true
            )
        }
        else -> {
            if (syncPreference == com.example.domain.model.SyncPreference.ONLINE_ONLY) {
                ServiceStatusDisplay(
                    statusText = "Sin conexión",
                    statusColor = NexaErrorRed,
                    endpointText = "Requiere red",
                    endpointIcon = Icons.Outlined.CloudOff,
                    isHealthy = false
                )
            } else if (installedOfflineCount > 0) {
                ServiceStatusDisplay(
                    statusText = "Modo offline",
                    statusColor = NexaWarningAmber,
                    endpointText = "Motor Local VAD",
                    endpointIcon = Icons.Outlined.Memory,
                    isHealthy = true
                )
            } else {
                ServiceStatusDisplay(
                    statusText = "Sin conexión",
                    statusColor = NexaWarningAmber,
                    endpointText = "Sin packs offline",
                    endpointIcon = Icons.Outlined.CloudOff,
                    isHealthy = false
                )
            }
        }
    }
}

fun formatRelativeTimestamp(timestampMs: Long, nowMs: Long = System.currentTimeMillis()): String {
    if (timestampMs <= 0L) return "Reciente"
    val diffMs = (nowMs - timestampMs).coerceAtLeast(0L)
    val minutes = diffMs / 60_000L
    val hours = diffMs / 3_600_000L
    val days = diffMs / 86_400_000L
    return when {
        minutes < 2L -> "Hace unos momentos"
        minutes < 60L -> "Hace $minutes min"
        hours < 24L -> if (hours == 1L) "Hace 1 hora" else "Hace $hours horas"
        days == 1L -> "Ayer"
        days < 14L -> "Hace $days días"
        else -> SimpleDateFormat("dd MMM yyyy", Locale("es", "ES")).format(Date(timestampMs))
    }
}
