package com.example.ui.components

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.example.ui.theme.NexaCardNavyBottom
import com.example.ui.theme.NexaCardNavyTop
import com.example.ui.theme.NexaDarkBlueAccent
import com.example.ui.theme.NexaElectricBlue
import com.example.ui.theme.NexaErrorRed
import com.example.ui.theme.NexaHairlineBorder
import com.example.ui.theme.NexaHairlineHighlight
import com.example.ui.theme.NexaHomeCardBottom
import com.example.ui.theme.NexaHomeCardTop
import com.example.ui.theme.NexaIceGray
import com.example.ui.theme.NexaNavyCanvas
import com.example.ui.theme.NexaPureWhite
import com.example.ui.theme.NexaSalmonAccent
import com.example.ui.theme.NexaSalmonSoft
import com.example.ui.theme.NexaSkyAccent
import com.example.ui.theme.NexaSuccessGreen
import com.example.ui.theme.NexaSurfaceDark
import com.example.ui.theme.NexaVoidBlack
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

/**
 * Renders the atmospheric black & deep navy backdrop with subtle curved salmon and electric-blue
 * light ribbons matching the NEXA17 home visual reference.
 */
@Composable
fun HomeAtmosphericBackground(
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        drawRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to NexaVoidBlack,
                    0.38f to Color(0xFF050A14),
                    0.76f to NexaNavyCanvas,
                    1.0f to NexaVoidBlack
                )
            )
        )

        // Subtle dark navy atmospheric curve sweeping from top-right across top header
        val topNavySweep = Path().apply {
            moveTo(0f, h * 0.24f)
            cubicTo(w * 0.35f, h * 0.10f, w * 0.78f, h * 0.22f, w * 1.05f, h * 0.04f)
            lineTo(w * 1.05f, -h * 0.05f)
            lineTo(-w * 0.05f, -h * 0.05f)
            close()
        }
        drawPath(
            path = topNavySweep,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFF0A1D3B).copy(alpha = 0.42f),
                    Color(0xFF061022).copy(alpha = 0.22f),
                    Color.Transparent
                ),
                start = Offset(w * 0.9f, 0f),
                end = Offset(0f, h * 0.24f)
            )
        )

        // Top-left salmon light ribbon behind the N17 logo
        val topSalmonRibbon = Path().apply {
            moveTo(-w * 0.08f, h * 0.145f)
            cubicTo(w * 0.12f, h * 0.085f, w * 0.26f, h * 0.03f, w * 0.44f, -h * 0.01f)
            lineTo(w * 0.34f, -h * 0.01f)
            cubicTo(w * 0.18f, h * 0.028f, w * 0.06f, h * 0.075f, -w * 0.08f, h * 0.115f)
            close()
        }
        drawPath(
            path = topSalmonRibbon,
            brush = Brush.linearGradient(
                colors = listOf(
                    NexaSalmonAccent.copy(alpha = 0.56f),
                    NexaSalmonSoft.copy(alpha = 0.26f),
                    Color.Transparent
                ),
                start = Offset(0f, h * 0.12f),
                end = Offset(w * 0.42f, 0f)
            )
        )

        // Soft top blue radial highlight around header center
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    NexaElectricBlue.copy(alpha = 0.10f),
                    Color.Transparent
                ),
                center = Offset(w * 0.55f, h * 0.14f),
                radius = w * 0.65f
            ),
            radius = w * 0.65f,
            center = Offset(w * 0.55f, h * 0.14f)
        )

        // Bottom-right dark navy curve
        val bottomNavyWave = Path().apply {
            moveTo(-w * 0.05f, h * 0.92f)
            cubicTo(w * 0.36f, h * 0.87f, w * 0.72f, h * 0.81f, w * 1.06f, h * 0.70f)
            lineTo(w * 1.06f, h * 1.04f)
            lineTo(-w * 0.05f, h * 1.04f)
            close()
        }
        drawPath(
            path = bottomNavyWave,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    Color(0xFF0A2143).copy(alpha = 0.48f),
                    Color(0xFF061124).copy(alpha = 0.34f)
                ),
                start = Offset(w * 0.2f, h * 0.95f),
                end = Offset(w, h * 0.72f)
            )
        )

        // Bottom-right salmon curved ribbons matching the reference artwork
        val bottomSalmonRibbonUpper = Path().apply {
            moveTo(w * 0.34f, h * 0.89f)
            cubicTo(w * 0.64f, h * 0.84f, w * 0.84f, h * 0.78f, w * 1.05f, h * 0.69f)
            lineTo(w * 1.05f, h * 0.72f)
            cubicTo(w * 0.84f, h * 0.805f, w * 0.62f, h * 0.855f, w * 0.34f, h * 0.895f)
            close()
        }
        drawPath(
            path = bottomSalmonRibbonUpper,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    NexaSalmonSoft.copy(alpha = 0.42f),
                    NexaSalmonAccent.copy(alpha = 0.60f)
                ),
                start = Offset(w * 0.35f, h * 0.89f),
                end = Offset(w, h * 0.70f)
            )
        )

        val bottomSalmonRibbonLower = Path().apply {
            moveTo(w * 0.56f, h * 0.865f)
            cubicTo(w * 0.76f, h * 0.845f, w * 0.92f, h * 0.82f, w * 1.05f, h * 0.79f)
            lineTo(w * 1.05f, h * 0.82f)
            cubicTo(w * 0.90f, h * 0.845f, w * 0.72f, h * 0.86f, w * 0.56f, h * 0.87f)
            close()
        }
        drawPath(
            path = bottomSalmonRibbonLower,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    NexaSalmonAccent.copy(alpha = 0.36f),
                    NexaSalmonSoft.copy(alpha = 0.48f)
                ),
                start = Offset(w * 0.55f, h * 0.87f),
                end = Offset(w, h * 0.80f)
            )
        )

        // Subtle warm salmon edge sheen near very bottom-right
        val bottomEdgeRibbon = Path().apply {
            moveTo(w * 0.30f, h * 0.985f)
            cubicTo(w * 0.64f, h * 0.96f, w * 0.88f, h * 0.945f, w * 1.05f, h * 0.92f)
            lineTo(w * 1.05f, h * 0.965f)
            cubicTo(w * 0.85f, h * 0.975f, w * 0.62f, h * 0.985f, w * 0.30f, h * 0.992f)
            close()
        }
        drawPath(
            path = bottomEdgeRibbon,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    NexaSalmonAccent.copy(alpha = 0.42f)
                ),
                start = Offset(w * 0.32f, h * 0.98f),
                end = Offset(w, h * 0.93f)
            )
        )
    }
}

@Composable
fun HomeHeroHeader(
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = 18.dp, bottom = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(end = 52.dp)
            ) {
                NexaOfficialLogo(
                    size = 64.dp,
                    cornerRadius = 16.dp
                )
                Spacer(modifier = Modifier.width(14.dp))
                Box(
                    modifier = Modifier
                        .width(1.3.dp)
                        .height(46.dp)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    NexaSalmonAccent.copy(alpha = 0.85f),
                                    Color.Transparent
                                )
                            )
                        )
                )
                Spacer(modifier = Modifier.width(16.dp))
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
                    fontSize = 33.sp,
                    lineHeight = 36.sp,
                    letterSpacing = 1.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .size(48.dp)
                    .testTag("home_header_settings_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = stringResource(R.string.cd_open_settings),
                    tint = NexaPureWhite.copy(alpha = 0.94f),
                    modifier = Modifier.size(26.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = stringResource(R.string.home_editor_subtitle),
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 4.2.sp
            ),
            color = NexaPureWhite.copy(alpha = 0.88f),
            textAlign = TextAlign.Center,
            maxLines = 1
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(48.dp)
                    .height(2.5.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(NexaSalmonAccent)
            )
            Box(
                modifier = Modifier
                    .width(34.dp)
                    .height(2.5.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(NexaDarkBlueAccent)
            )
        }
    }
}

/**
 * Minimalist clapperboard with centered play triangle matching the reference artwork.
 */
@Composable
fun ClapperboardPlayIcon(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = (minOf(w, h) * 0.082f).coerceAtLeast(1.8f)

        val bodyTop = h * 0.35f
        val bodyBottom = h * 0.88f
        val bodyLeft = w * 0.10f
        val bodyRight = w * 0.90f

        // Lower rounded film frame
        drawRoundRect(
            color = color,
            topLeft = Offset(bodyLeft, bodyTop),
            size = Size(bodyRight - bodyLeft, bodyBottom - bodyTop),
            cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
            style = Stroke(width = stroke, join = StrokeJoin.Round)
        )

        // Slightly angled top clapper slate bar
        val clapperPath = Path().apply {
            moveTo(w * 0.09f, h * 0.25f)
            lineTo(w * 0.86f, h * 0.11f)
            lineTo(w * 0.89f, h * 0.27f)
            lineTo(w * 0.12f, h * 0.36f)
            close()
        }
        drawPath(
            path = clapperPath,
            color = color,
            style = Stroke(width = stroke, join = StrokeJoin.Round)
        )

        // Diagonal clapper stripes
        drawLine(
            color = color,
            start = Offset(w * 0.32f, h * 0.21f),
            end = Offset(w * 0.24f, h * 0.34f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = Offset(w * 0.56f, h * 0.165f),
            end = Offset(w * 0.48f, h * 0.31f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = Offset(w * 0.76f, h * 0.13f),
            end = Offset(w * 0.69f, h * 0.28f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )

        // Play triangle inside body
        val playPath = Path().apply {
            moveTo(w * 0.43f, h * 0.50f)
            lineTo(w * 0.63f, h * 0.615f)
            lineTo(w * 0.43f, h * 0.73f)
            close()
        }
        drawPath(path = playPath, color = color)
    }
}

/**
 * Minimalist rounded export tray with centered upward arrow matching the reference artwork.
 */
@Composable
fun ExportTrayIcon(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = (minOf(w, h) * 0.088f).coerceAtLeast(2f)

        // Rounded U-shaped tray
        val trayPath = Path().apply {
            moveTo(w * 0.16f, h * 0.54f)
            lineTo(w * 0.16f, h * 0.74f)
            quadraticTo(w * 0.16f, h * 0.85f, w * 0.27f, h * 0.85f)
            lineTo(w * 0.73f, h * 0.85f)
            quadraticTo(w * 0.84f, h * 0.85f, w * 0.84f, h * 0.74f)
            lineTo(w * 0.84f, h * 0.54f)
        }
        drawPath(
            path = trayPath,
            color = color,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Upward arrow shaft
        drawLine(
            color = color,
            start = Offset(w * 0.50f, h * 0.62f),
            end = Offset(w * 0.50f, h * 0.17f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )

        // Upward arrowhead
        val arrowHead = Path().apply {
            moveTo(w * 0.34f, h * 0.33f)
            lineTo(w * 0.50f, h * 0.16f)
            lineTo(w * 0.66f, h * 0.33f)
        }
        drawPath(
            path = arrowHead,
            color = color,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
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
        shadowElevation = 10.dp,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.horizontalGradient(
                listOf(
                    Color(0xFF4BE0FF).copy(alpha = 0.85f),
                    NexaElectricBlue.copy(alpha = 0.65f),
                    Color(0xFF2CB7FF).copy(alpha = 0.75f)
                )
            )
        ),
        modifier = modifier
            .fillMaxWidth()
            .height(68.dp)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0xFF27D5FF),
                        0.28f to Color(0xFF0A85FF),
                        0.68f to Color(0xFF004BE0),
                        1.0f to Color(0xFF0076FF)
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
            ClapperboardPlayIcon(
                color = NexaPureWhite,
                modifier = Modifier.size(34.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(30.dp)
                    .background(NexaPureWhite.copy(alpha = 0.25f))
            )
            Text(
                text = stringResource(R.string.home_cta_create_project),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 17.5.sp,
                    fontWeight = FontWeight.Bold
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
                tint = NexaPureWhite.copy(alpha = 0.94f),
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
fun SecondaryHomeActionCard(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTagName: String,
    modifier: Modifier = Modifier,
    iconContent: @Composable () -> Unit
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
            .height(122.dp)
            .clip(shape)
            .background(
                Brush.verticalGradient(listOf(NexaHomeCardTop, NexaHomeCardBottom))
            )
            .clickable(onClick = onClick)
            .testTag(testTagName)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 14.dp)
        ) {
            iconContent()
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = NexaPureWhite,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                color = NexaIceGray,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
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
    SecondaryHomeActionCard(
        title = title,
        subtitle = subtitle,
        onClick = onClick,
        testTagName = testTagName,
        modifier = modifier
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = NexaPureWhite,
            modifier = Modifier.size(32.dp)
        )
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
