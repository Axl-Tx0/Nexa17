package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.InterFamily
import com.example.ui.theme.NexaErrorRed
import com.example.ui.theme.NexaGoogleBlue
import com.example.ui.theme.NexaGoogleGreen
import com.example.ui.theme.NexaGoogleRed
import com.example.ui.theme.NexaGoogleTextDark
import com.example.ui.theme.NexaGoogleYellow
import com.example.ui.theme.NexaLoginBlack
import com.example.ui.theme.NexaLoginDescGray
import com.example.ui.theme.NexaLoginFooterGray
import com.example.ui.theme.NexaPureWhite
import com.example.ui.theme.NexaSilverBlue
import com.example.ui.theme.SpaceGroteskFamily

@Composable
fun AuthScreen(
    isSigningIn: Boolean,
    errorMessage: String?,
    onGoogleSignIn: () -> Unit
) {
    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = Modifier
            .fillMaxSize()
            .background(NexaLoginBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("auth_screen")
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 480.dp)
        ) {
            val minScreenHeight = maxHeight
            val isCompactHeight = minScreenHeight < 680.dp
            val headlineSize = if (isCompactHeight) 36.sp else 43.sp
            val headlineLineHeight = if (isCompactHeight) 39.sp else 46.sp
            val descriptionSize = if (isCompactHeight) 14.5.sp else 16.sp

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = minScreenHeight)
                    .verticalScroll(rememberScrollState())
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                // Top Header: Nexa17 wordmark (left) + music waveform icon (right)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 10.dp)
                ) {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(
                                SpanStyle(
                                    color = NexaPureWhite,
                                    fontFamily = SpaceGroteskFamily,
                                    fontWeight = FontWeight.Bold
                                )
                            ) {
                                append("Nexa")
                            }
                            withStyle(
                                SpanStyle(
                                    color = NexaSilverBlue,
                                    fontFamily = SpaceGroteskFamily,
                                    fontWeight = FontWeight.Bold
                                )
                            ) {
                                append("17")
                            }
                        },
                        fontSize = 27.sp,
                        letterSpacing = (-0.5).sp
                    )

                    LoginWaveformIcon(
                        color = NexaSilverBlue,
                        modifier = Modifier.size(width = 48.dp, height = 30.dp)
                    )
                }

                // Liquid-metal chrome N17 hero artwork (cropped from user-supplied local asset)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(841f / 780f)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_login_n17_chrome),
                        contentDescription = "Logo N17 de metal líquido",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Smooth top transition into the black header
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .align(Alignment.TopCenter)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(NexaLoginBlack, Color.Transparent)
                                )
                            )
                    )

                    // Smooth bottom transition into the black lower section
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(86.dp)
                            .align(Alignment.BottomCenter)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, NexaLoginBlack)
                                )
                            )
                    )
                }

                Spacer(modifier = Modifier.height(if (isCompactHeight) 6.dp else 10.dp))

                // Main Slogan
                Text(
                    text = "Creá",
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = headlineSize,
                    lineHeight = headlineLineHeight,
                    letterSpacing = (-1.0).sp,
                    color = NexaPureWhite,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 24.dp)
                )
                Text(
                    text = "sin límites.",
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = headlineSize,
                    lineHeight = headlineLineHeight,
                    letterSpacing = (-1.0).sp,
                    color = NexaSilverBlue,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 24.dp)
                )

                Spacer(modifier = Modifier.height(if (isCompactHeight) 12.dp else 16.dp))

                // Subtitle / description
                Text(
                    text = "Sincronizá la letra de tus canciones\ny creá videos musicales.",
                    fontFamily = InterFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = descriptionSize,
                    lineHeight = descriptionSize * 1.38f,
                    color = NexaLoginDescGray,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 28.dp)
                )

                Spacer(modifier = Modifier.height(if (isCompactHeight) 22.dp else 30.dp))

                // Optional real error banner (shown only when sign-in actually fails)
                if (!errorMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = NexaErrorRed.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, NexaErrorRed.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ErrorOutline,
                                contentDescription = null,
                                tint = NexaErrorRed,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = errorMessage,
                                fontFamily = InterFamily,
                                fontWeight = FontWeight.Normal,
                                fontSize = 12.5.sp,
                                lineHeight = 17.sp,
                                color = NexaPureWhite
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }

                // Official-style Google Sign-In pill button (connected directly to Credential Manager)
                GoogleContinueButton(
                    isSigningIn = isSigningIn,
                    onClick = onGoogleSignIn,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 26.dp)
                )

                Spacer(modifier = Modifier.height(if (isCompactHeight) 22.dp else 28.dp))

                    // Informational account role rows (strictly non-interactive)
                    Column(
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 28.dp)
                    ) {
                        AccountRoleInfoRow(
                            icon = Icons.Outlined.PersonOutline,
                            title = "Cuenta estándar",
                            detail = "Con marca de agua"
                        )
                        AccountRoleInfoRow(
                            icon = Icons.Outlined.VerifiedUser,
                            title = "Administrador",
                            detail = "Sin marca de agua"
                        )
                    }
                }

                // Footer
                Text(
                    text = "Creado por Axl",
                    fontFamily = InterFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 13.5.sp,
                    color = NexaLoginFooterGray,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 24.dp, bottom = 18.dp)
                )
            }
        }
    }
}

@Composable
private fun GoogleContinueButton(
    isSigningIn: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = { if (!isSigningIn) onClick() },
        enabled = !isSigningIn,
        shape = RoundedCornerShape(999.dp),
        color = NexaPureWhite,
        shadowElevation = 2.dp,
        modifier = modifier
            .height(58.dp)
            .semantics { role = Role.Button }
            .testTag("auth_google_sign_in_button")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 22.dp)
        ) {
            if (isSigningIn) {
                CircularProgressIndicator(
                    color = NexaGoogleBlue,
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Verificando cuenta de Google...",
                    fontFamily = InterFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.5.sp,
                    color = NexaGoogleTextDark,
                    maxLines = 1
                )
            } else {
                GoogleGLogo(modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(14.dp))
                Text(
                    text = "Continuar con Google",
                    fontFamily = InterFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 17.sp,
                    letterSpacing = (-0.2).sp,
                    color = NexaGoogleTextDark,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun AccountRoleInfoRow(
    icon: ImageVector,
    title: String,
    detail: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = NexaSilverBlue,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = title,
                fontFamily = InterFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                color = NexaPureWhite
            )
        }
        Text(
            text = detail,
            fontFamily = InterFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 14.sp,
            color = NexaLoginDescGray
        )
    }
}

@Composable
private fun LoginWaveformIcon(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val barHeights = floatArrayOf(0.26f, 0.56f, 0.40f, 0.90f, 0.62f, 0.84f, 0.42f, 0.56f, 0.24f)
        val count = barHeights.size
        val barWidth = size.width * 0.068f
        val gap = (size.width - (count * barWidth)) / (count - 1)
        val corner = CornerRadius(barWidth / 2f, barWidth / 2f)

        barHeights.forEachIndexed { index, ratio ->
            val h = size.height * ratio
            val x = index * (barWidth + gap)
            val y = (size.height - h) / 2f
            drawRoundRect(
                color = color,
                topLeft = Offset(x, y),
                size = Size(barWidth, h),
                cornerRadius = corner
            )
        }
    }
}

@Composable
private fun GoogleGLogo(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val outerRadius = size.minDimension / 2f
        val strokeWidth = size.minDimension * 0.21f
        val radius = outerRadius - strokeWidth / 2f
        val center = Offset(size.width / 2f, size.height / 2f)
        val topLeft = Offset(center.x - radius, center.y - radius)
        val arcSize = Size(radius * 2f, radius * 2f)
        val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Butt)

        val circleClip = Path().apply {
            addOval(
                androidx.compose.ui.geometry.Rect(
                    left = center.x - outerRadius,
                    top = center.y - outerRadius,
                    right = center.x + outerRadius,
                    bottom = center.y + outerRadius
                )
            )
        }

        clipPath(circleClip) {
            // Red top arc
            drawArc(
                color = NexaGoogleRed,
                startAngle = -144f,
                sweepAngle = 104f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = stroke
            )
            // Yellow left arc
            drawArc(
                color = NexaGoogleYellow,
                startAngle = 143f,
                sweepAngle = 74f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = stroke
            )
            // Green bottom arc
            drawArc(
                color = NexaGoogleGreen,
                startAngle = 44f,
                sweepAngle = 100f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = stroke
            )
            // Blue lower-right arc
            drawArc(
                color = NexaGoogleBlue,
                startAngle = -11f,
                sweepAngle = 56f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = stroke
            )
            // Blue horizontal crossbar clipped smoothly to outer circle
            val barHeight = strokeWidth * 0.94f
            drawRect(
                color = NexaGoogleBlue,
                topLeft = Offset(center.x - strokeWidth * 0.04f, center.y - barHeight / 2f),
                size = Size(outerRadius + strokeWidth * 0.04f, barHeight)
            )
        }
    }
}
