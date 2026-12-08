package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.BrandingWatermark
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.NexaCard
import com.example.ui.components.NexaOfficialLogo
import com.example.ui.components.NexaPrimaryButton
import com.example.ui.theme.NexaBrightCyan
import com.example.ui.theme.NexaDeepBlack
import com.example.ui.theme.NexaElectricBlue
import com.example.ui.theme.NexaErrorRed
import com.example.ui.theme.NexaIceGray
import com.example.ui.theme.NexaNavyCanvas
import com.example.ui.theme.NexaPureWhite
import com.example.ui.theme.NexaSkyAccent
import com.example.ui.theme.NexaSuccessGreen
import com.example.ui.theme.NexaSurfaceBorder
import com.example.ui.theme.NexaSurfaceElevated

@Composable
fun AuthScreen(
    isSigningIn: Boolean,
    errorMessage: String?,
    onGoogleSignIn: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(NexaDeepBlack, NexaNavyCanvas)
                )
            )
            .safeDrawingPadding()
            .padding(horizontal = 20.dp, vertical = 24.dp)
            .testTag("auth_screen")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            NexaOfficialLogo(size = 86.dp, cornerRadius = 22.dp)

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.6.sp
                    ),
                    color = NexaPureWhite
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.app_slogan),
                    style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.8.sp),
                    color = NexaSkyAccent
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.app_created_by),
                    style = MaterialTheme.typography.bodySmall,
                    color = NexaIceGray.copy(alpha = 0.85f)
                )
            }

            NexaCard(highlighted = true) {
                Text(
                    text = "Inicia sesión para comenzar",
                    style = MaterialTheme.typography.titleLarge,
                    color = NexaPureWhite,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Conecta tu cuenta de Google para gestionar tus videos musicales con letras sincronizadas.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = NexaIceGray
                )
                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = NexaSurfaceElevated,
                    border = BorderStroke(1.dp, NexaSurfaceBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AdminPanelSettings,
                                contentDescription = null,
                                tint = NexaSuccessGreen,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = "Modo Administrador (Axl)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = NexaPureWhite,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Acceso completo y exportación MP4 limpia sin marca de agua.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NexaIceGray
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.BrandingWatermark,
                                contentDescription = null,
                                tint = NexaBrightCyan,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = "Nuevos usuarios con correo Google",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = NexaPureWhite,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Todas las funciones incluidas con una pequeña marca de agua \"Nexa17\" abajo en la esquina izquierda.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NexaIceGray
                                )
                            }
                        }
                    }
                }

                if (!errorMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(12.dp))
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
                                text = errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = NexaPureWhite
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                if (isSigningIn) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        CircularProgressIndicator(
                            color = NexaBrightCyan,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.size(12.dp))
                        Text(
                            text = "Verificando cuenta de Google...",
                            style = MaterialTheme.typography.titleSmall,
                            color = NexaBrightCyan
                        )
                    }
                } else {
                    NexaPrimaryButton(
                        text = "CONTINUAR CON GOOGLE",
                        icon = Icons.Default.Login,
                        onClick = onGoogleSignIn,
                        testTagName = "auth_google_sign_in_button",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.VerifiedUser,
                    contentDescription = null,
                    tint = NexaElectricBlue,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "Autenticación segura mediante Google Credential Manager",
                    style = MaterialTheme.typography.labelSmall,
                    color = NexaIceGray.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
