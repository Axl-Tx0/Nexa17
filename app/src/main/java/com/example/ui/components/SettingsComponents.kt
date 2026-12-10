package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.SyncPreference
import com.example.ui.theme.NexaBlueButtonEnd
import com.example.ui.theme.NexaBlueButtonStart
import com.example.ui.theme.NexaBrightCyan
import com.example.ui.theme.NexaCardNavyBottom
import com.example.ui.theme.NexaCardNavyTop
import com.example.ui.theme.NexaElectricBlue
import com.example.ui.theme.NexaHairlineBorder
import com.example.ui.theme.NexaHairlineHighlight
import com.example.ui.theme.NexaIceGray
import com.example.ui.theme.NexaNavyCanvas
import com.example.ui.theme.NexaPureWhite
import com.example.ui.theme.NexaSkyAccent
import com.example.ui.theme.NexaVoidBlack

@Composable
fun SettingsAtmosphericBackground(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        drawRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to NexaNavyCanvas,
                    0.40f to NexaVoidBlack,
                    1.0f to NexaVoidBlack
                )
            )
        )

        // Soft top-right ambient radial glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    NexaElectricBlue.copy(alpha = 0.22f),
                    NexaSkyAccent.copy(alpha = 0.06f),
                    Color.Transparent
                ),
                center = Offset(w * 0.92f, h * 0.06f),
                radius = w * 0.56f
            ),
            radius = w * 0.56f,
            center = Offset(w * 0.92f, h * 0.06f)
        )

        // Sweeping top-right curved blue wave matching the Settings header accent
        val topRightWaveOuter = Path().apply {
            moveTo(w * 0.62f, 0f)
            cubicTo(w * 0.72f, h * 0.055f, w * 0.80f, h * 0.075f, w * 0.88f, h * 0.095f)
            cubicTo(w * 0.94f, h * 0.11f, w * 0.98f, h * 0.13f, w, h * 0.155f)
            lineTo(w, 0f)
            close()
        }
        drawPath(
            path = topRightWaveOuter,
            brush = Brush.linearGradient(
                colors = listOf(
                    NexaElectricBlue.copy(alpha = 0.42f),
                    NexaSkyAccent.copy(alpha = 0.18f),
                    Color.Transparent
                ),
                start = Offset(w, 0f),
                end = Offset(w * 0.65f, h * 0.14f)
            )
        )

        val topRightWaveRibbon = Path().apply {
            moveTo(w * 0.70f, 0f)
            cubicTo(w * 0.76f, h * 0.048f, w * 0.82f, h * 0.072f, w, h * 0.092f)
        }
        drawPath(
            path = topRightWaveRibbon,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    NexaElectricBlue.copy(alpha = 0.48f),
                    NexaSkyAccent.copy(alpha = 0.65f)
                ),
                start = Offset(w * 0.70f, 0f),
                end = Offset(w, h * 0.09f)
            ),
            style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

@Composable
fun SettingsGlassCard(
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    Surface(
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(
            width = if (highlighted) 1.3.dp else 1.dp,
            brush = Brush.verticalGradient(
                listOf(
                    if (highlighted) NexaSkyAccent.copy(alpha = 0.72f) else NexaHairlineHighlight.copy(alpha = 0.48f),
                    if (highlighted) NexaElectricBlue.copy(alpha = 0.55f) else NexaHairlineBorder.copy(alpha = 0.85f)
                )
            )
        ),
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(NexaCardNavyTop, NexaCardNavyBottom)
                )
            )
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun SettingsIconBadge(
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    val badgeShape = RoundedCornerShape(11.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(40.dp)
            .clip(badgeShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(NexaBlueButtonStart, NexaBlueButtonEnd),
                    start = Offset(0f, 0f),
                    end = Offset(100f, 100f)
                )
            )
            .border(
                width = 1.dp,
                color = NexaSkyAccent.copy(alpha = 0.42f),
                shape = badgeShape
            )
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(21.dp)
        )
    }
}

@Composable
fun SettingsCardHeaderRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        SettingsIconBadge(icon = icon)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = NexaPureWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 11.sp,
                    lineHeight = 14.sp
                ),
                color = NexaIceGray,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SettingsSyncModeOptionRow(
    preference: SyncPreference,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(12.dp)
    val leadingIcon = when {
        selected -> Icons.Filled.CheckCircle
        preference == SyncPreference.ONLINE_ONLY -> Icons.Outlined.CloudUpload
        preference == SyncPreference.OFFLINE_ONLY -> Icons.Outlined.CloudOff
        else -> Icons.Outlined.CloudDone
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                if (selected) {
                    Brush.horizontalGradient(
                        colors = listOf(Color(0xFF0E4785), Color(0xFF0A3264))
                    )
                } else {
                    Brush.horizontalGradient(
                        colors = listOf(Color(0xFF080E19), Color(0xFF070C16))
                    )
                }
            )
            .border(
                width = if (selected) 1.3.dp else 1.dp,
                color = if (selected) NexaSkyAccent else NexaHairlineBorder.copy(alpha = 0.72f),
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = NexaSkyAccent,
                modifier = Modifier.size(if (selected) 21.dp else 19.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = preference.label,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = NexaPureWhite
                )
                Text(
                    text = preference.description,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 11.sp,
                        lineHeight = 14.sp
                    ),
                    color = if (selected) Color(0xFFD9E6F7) else NexaIceGray
                )
            }
        }
    }
}

@Composable
fun SettingsSegmentPillButton(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(8.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(32.dp)
            .clip(shape)
            .background(
                if (selected) {
                    Brush.horizontalGradient(listOf(NexaBlueButtonStart, NexaBlueButtonEnd))
                } else {
                    Brush.horizontalGradient(listOf(Color(0xFF090F1B), Color(0xFF090F1B)))
                }
            )
            .border(
                width = 1.dp,
                color = if (selected) NexaSkyAccent.copy(alpha = 0.7f) else NexaHairlineBorder.copy(alpha = 0.85f),
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 11.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) Color.White else NexaPureWhite.copy(alpha = 0.85f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun SettingsOutlinedActionPillButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    heightDp: Int = 38,
    testTagName: String? = null
) {
    val shape = RoundedCornerShape(10.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .height(heightDp.dp)
            .clip(shape)
            .background(Color(0xFF09101C))
            .border(
                width = 1.dp,
                color = NexaElectricBlue.copy(alpha = 0.72f),
                shape = shape
            )
            .clickable(onClick = onClick)
            .then(if (testTagName != null) Modifier.testTag(testTagName) else Modifier)
            .padding(horizontal = 12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = NexaSkyAccent,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            ),
            color = NexaPureWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun SettingsVersionFooterCard(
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
                    .padding(horizontal = 18.dp, vertical = 20.dp)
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
