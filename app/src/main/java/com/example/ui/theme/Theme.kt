package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val NexaDarkColorScheme = darkColorScheme(
    primary = NexaElectricBlue,
    onPrimary = NexaPureWhite,
    primaryContainer = NexaElectricBlueDark,
    onPrimaryContainer = NexaPureWhite,
    secondary = NexaBrightCyan,
    onSecondary = NexaVoidBlack,
    secondaryContainer = ColorTokens.CyanContainer,
    onSecondaryContainer = NexaBrightCyan,
    tertiary = NexaNeonCyan,
    onTertiary = NexaVoidBlack,
    background = NexaVoidBlack,
    onBackground = NexaPureWhite,
    surface = NexaDeepBlack,
    onSurface = NexaPureWhite,
    surfaceVariant = NexaSurfaceDark,
    onSurfaceVariant = NexaIceGray,
    surfaceContainerLowest = NexaVoidBlack,
    surfaceContainerLow = NexaDeepBlack,
    surfaceContainer = NexaSurfaceDark,
    surfaceContainerHigh = NexaSurfaceElevated,
    surfaceContainerHighest = ColorTokens.SurfaceHighest,
    outline = NexaSurfaceBorder,
    outlineVariant = ColorTokens.SubtleBorder,
    error = NexaErrorRed,
    onError = NexaPureWhite
)

private object ColorTokens {
    val CyanContainer = androidx.compose.ui.graphics.Color(0xFF0A2A43)
    val SurfaceHighest = androidx.compose.ui.graphics.Color(0xFF1D2940)
    val SubtleBorder = androidx.compose.ui.graphics.Color(0xFF1A2438)
}

val NexaShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun Nexa17Theme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = NexaDarkColorScheme,
        typography = NexaTypography,
        shapes = NexaShapes,
        content = content
    )
}
