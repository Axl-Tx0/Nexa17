package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.exoplayer.ExoPlayer
import com.example.domain.model.AspectRatioFormat
import com.example.domain.model.LyricPhrase
import com.example.domain.model.SubtitleStyle
import com.example.domain.model.VideoFitMode
import com.example.ui.theme.NexaBlueButtonEnd
import com.example.ui.theme.NexaBlueButtonStart
import com.example.ui.theme.NexaBrightCyan
import com.example.ui.theme.NexaDeepBlack
import com.example.ui.theme.NexaElectricBlue
import com.example.ui.theme.NexaHairlineBorder
import com.example.ui.theme.NexaIceGray
import com.example.ui.theme.NexaPureWhite
import com.example.ui.theme.NexaSurfaceBorder
import com.example.ui.theme.NexaSurfaceDark
import com.example.ui.theme.NexaVoidBlack
import java.util.Locale

/**
 * Right-aligned brand wordmark for editor workflow top bars:
 * "Nexa" in crisp white + "17" in bright cyan.
 */
@Composable
fun NexaBrandWordmark(
    modifier: Modifier = Modifier
) {
    val label = buildAnnotatedString {
        withStyle(SpanStyle(color = NexaPureWhite, fontWeight = FontWeight.Bold)) {
            append("Nexa")
        }
        withStyle(SpanStyle(color = NexaBrightCyan, fontWeight = FontWeight.Bold)) {
            append("17")
        }
    }
    Text(
        text = label,
        style = MaterialTheme.typography.titleLarge.copy(
            fontSize = 19.sp,
            letterSpacing = (-0.3).sp
        ),
        maxLines = 1,
        modifier = modifier
    )
}

/**
 * Two-option electric-blue segmented toggle matching Images 1 and 4:
 * e.g. [Audio original | Audio externo] or [Llenar pantalla | Fondo borroso].
 */
@Composable
fun NexaSegmentedToggle(
    leftLabel: String,
    rightLabel: String,
    leftSelected: Boolean,
    onSelectLeft: () -> Unit,
    onSelectRight: () -> Unit,
    modifier: Modifier = Modifier,
    leftIcon: ImageVector? = null,
    rightIcon: ImageVector? = null,
    leftTestTag: String = "segmented_left",
    rightTestTag: String = "segmented_right"
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = NexaSurfaceDark,
        border = BorderStroke(1.dp, NexaHairlineBorder),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(3.dp)
        ) {
            SegmentedPillOption(
                label = leftLabel,
                icon = leftIcon,
                selected = leftSelected,
                onClick = onSelectLeft,
                testTag = leftTestTag,
                modifier = Modifier.weight(1f)
            )
            SegmentedPillOption(
                label = rightLabel,
                icon = rightIcon,
                selected = !leftSelected,
                onClick = onSelectRight,
                testTag = rightTestTag,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun SegmentedPillOption(
    label: String,
    icon: ImageVector?,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val bgBrush = if (selected) {
        Brush.horizontalGradient(listOf(NexaBlueButtonStart, NexaBlueButtonEnd))
    } else {
        Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .heightIn(min = 42.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(bgBrush, RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) NexaPureWhite else NexaIceGray,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                color = if (selected) NexaPureWhite else NexaIceGray,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Clean full-width electric-blue CTA button used at the bottom of all 5 studio screens.
 */
@Composable
fun NexaStudioCtaButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    showTrailingArrow: Boolean = true,
    enabled: Boolean = true,
    testTagName: String = "studio_cta_button"
) {
    val brush = if (enabled) {
        Brush.horizontalGradient(listOf(NexaBlueButtonStart, NexaElectricBlue, NexaBlueButtonEnd))
    } else {
        Brush.horizontalGradient(listOf(NexaSurfaceBorder, NexaSurfaceBorder))
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.Transparent,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(brush, RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTagName)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (enabled) NexaPureWhite else NexaIceGray.copy(alpha = 0.5f),
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = if (enabled) NexaPureWhite else NexaIceGray.copy(alpha = 0.5f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (showTrailingArrow) {
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = if (enabled) NexaPureWhite else NexaIceGray.copy(alpha = 0.5f),
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

/**
 * Clean dark button with electric-blue outline (Probar corte, Volver a exportar, SRT / LRC).
 */
@Composable
fun NexaStudioOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    borderColor: Color = NexaElectricBlue,
    containerColor: Color = Color(0xFF0A1220),
    contentColor: Color = NexaPureWhite,
    iconTint: Color = NexaPureWhite,
    enabled: Boolean = true,
    testTagName: String = "studio_outlined_button"
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(
            width = 1.dp,
            color = if (enabled) borderColor else NexaSurfaceBorder
        ),
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTagName)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (enabled) iconTint else NexaIceGray.copy(alpha = 0.45f),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = if (enabled) contentColor else NexaIceGray.copy(alpha = 0.45f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Expandable settings row matching Image 5 ("Ajustes de exportación").
 */
@Composable
fun NexaSettingsAccordionRow(
    icon: ImageVector,
    label: String,
    valueText: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "accordion_row",
    content: @Composable ColumnScope.() -> Unit
) {
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(200),
        label = "accordion_chevron"
    )
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable(onClick = onToggle)
                .padding(vertical = 8.dp)
                .testTag(testTag)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = NexaPureWhite,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = NexaPureWhite,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = NexaPureWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = Icons.Default.ExpandMore,
                contentDescription = if (expanded) "Contraer $label" else "Expandir $label",
                tint = NexaIceGray,
                modifier = Modifier
                    .size(20.dp)
                    .rotate(rotation)
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(tween(220)) + fadeIn(tween(180)),
            exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                content = content
            )
        }
        HorizontalDivider(color = NexaHairlineBorder, thickness = 1.dp)
    }
}

/**
 * Real interactive fullscreen video preview dialog used across Medios, Letra,
 * Sincronización, and Vista previa.
 */
@Composable
fun FullscreenVideoPreviewDialog(
    videoPlayer: ExoPlayer,
    hasVideo: Boolean,
    aspectRatio: AspectRatioFormat,
    currentTimeMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    phrases: List<LyricPhrase>,
    style: SubtitleStyle,
    showLyrics: Boolean,
    backgroundImageUri: String?,
    fitMode: VideoFitMode,
    sourceVideoUri: String?,
    showWatermark: Boolean = false,
    onTogglePlayPause: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(NexaVoidBlack)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 64.dp)
            ) {
                NexaVideoStage(
                    videoPlayer = videoPlayer,
                    hasVideo = hasVideo,
                    aspectRatio = aspectRatio,
                    currentTimeMs = currentTimeMs,
                    phrases = phrases,
                    style = style,
                    showLyrics = showLyrics,
                    backgroundImageUri = backgroundImageUri,
                    fitMode = fitMode,
                    sourceVideoUri = sourceVideoUri,
                    showWatermark = showWatermark,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .background(Color(0xAA0D1421), CircleShape)
                    .testTag("fullscreen_preview_close")
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Cerrar pantalla completa",
                    tint = NexaPureWhite
                )
            }

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color(0xCC0D1421),
                border = BorderStroke(1.dp, NexaSurfaceBorder),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 18.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    IconButton(
                        onClick = onTogglePlayPause,
                        modifier = Modifier.testTag("fullscreen_preview_play_pause")
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isPlaying) "Pausar" else "Reproducir",
                            tint = NexaBrightCyan
                        )
                    }
                    Text(
                        text = "${formatClock(currentTimeMs)} / ${formatClock(durationMs)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = NexaPureWhite,
                        modifier = Modifier.padding(end = 10.dp)
                    )
                }
            }
        }
    }
}

/** Formats milliseconds as MM:SS.cc (e.g. 00:27.96) matching the reference images. */
fun formatTimeCentis(ms: Long): String {
    val safe = ms.coerceAtLeast(0L)
    val totalSec = safe / 1000L
    val min = totalSec / 60L
    val sec = totalSec % 60L
    val cs = (safe % 1000L) / 10L
    return String.format(Locale.US, "%02d:%02d.%02d", min, sec, cs)
}

/** Formats file size using Spanish decimal comma for MB/GB (e.g. "86,7 MB"). */
fun formatFileSizeEs(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    if (bytes < 1024L) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb).replace('.', ',')
    val mb = kb / 1024.0
    if (mb < 1024.0) return String.format(Locale.US, "%.1f MB", mb).replace('.', ',')
    return String.format(Locale.US, "%.2f GB", mb / 1024.0).replace('.', ',')
}
