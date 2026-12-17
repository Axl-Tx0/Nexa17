package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.NexaBrightCyan
import com.example.ui.theme.NexaElectricBlue
import com.example.ui.theme.NexaIceGray
import com.example.ui.theme.NexaPureWhite
import com.example.ui.theme.NexaSkyAccent
import com.example.ui.theme.SpaceGroteskFamily
import kotlin.math.roundToInt

enum class NexaGuideTarget {
    CREATE_PROJECT,
    MY_PROJECTS,
    EXPORT_VIDEO,
    RECENT_PROJECTS,
    NAV_PROJECTS,
    NAV_SETTINGS
}

data class NexaGuideStep(
    val target: NexaGuideTarget,
    val title: String,
    val description: String,
    val icon: ImageVector
)

object NexaOnboardingSteps {
    val defaultSteps: List<NexaGuideStep> = listOf(
        NexaGuideStep(
            target = NexaGuideTarget.CREATE_PROJECT,
            title = "Botón Crear Nuevo Proyecto",
            description = "Sirve para crear un nuevo proyecto desde cero. Aquí eliges el formato de tu video, subes tu audio o clip y agregas la letra.",
            icon = Icons.Outlined.CreateNewFolder
        ),
        NexaGuideStep(
            target = NexaGuideTarget.MY_PROJECTS,
            title = "Botón Mis Proyectos",
            description = "Sirve para abrir todos tus proyectos guardados, cambiarles el nombre, duplicarlos o continuar editando cualquiera.",
            icon = Icons.Outlined.Folder
        ),
        NexaGuideStep(
            target = NexaGuideTarget.EXPORT_VIDEO,
            title = "Botón Exportar",
            description = "Sirve para generar y descargar tu video terminado en formato MP4 en calidad HD o Full HD listo para compartir.",
            icon = Icons.Outlined.Movie
        ),
        NexaGuideStep(
            target = NexaGuideTarget.RECENT_PROJECTS,
            title = "Apartado Proyectos recientes",
            description = "Muestra tus últimos videos editados para que puedas abrirlos rápido, cambiar estilos de subtítulos o ajustar la sincronización.",
            icon = Icons.Outlined.History
        ),
        NexaGuideStep(
            target = NexaGuideTarget.NAV_PROJECTS,
            title = "Pestaña Proyectos",
            description = "Desde la barra inferior entras en cualquier momento a tu biblioteca completa de proyectos respaldados en tu cuenta.",
            icon = Icons.Outlined.VideoLibrary
        ),
        NexaGuideStep(
            target = NexaGuideTarget.NAV_SETTINGS,
            title = "Botón Ajustes",
            description = "Sirve para ver tu cuenta, elegir si trabajas online u offline, ajustar la calidad predeterminada y buscar actualizaciones.",
            icon = Icons.Outlined.Settings
        )
    )

    fun buildGuideAccountKeys(uid: String, email: String?): Set<String> = buildSet {
        val cleanUid = uid.trim()
        if (cleanUid.isNotBlank()) {
            add("uid:$cleanUid")
        }
        val cleanEmail = email?.trim()?.lowercase().orEmpty()
        if (cleanEmail.isNotBlank()) {
            add("email:$cleanEmail")
        }
    }

    fun shouldShowGuide(
        isAdmin: Boolean,
        isInitializing: Boolean,
        uid: String,
        email: String?,
        completedKeys: Set<String>?
    ): Boolean {
        if (isInitializing || isAdmin) return false
        val loadedKeys = completedKeys ?: return false
        val accountKeys = buildGuideAccountKeys(uid, email)
        if (accountKeys.isEmpty()) return false
        return accountKeys.none { it in loadedKeys }
    }
}

internal fun computeGuideCardTopPx(
    targetBounds: Rect?,
    containerHeightPx: Float,
    cardHeightPx: Float,
    marginPx: Float,
    topSafePaddingPx: Float,
    bottomSafePaddingPx: Float
): Int {
    val maxTop = (containerHeightPx - bottomSafePaddingPx - cardHeightPx).coerceAtLeast(topSafePaddingPx)
    if (targetBounds == null || targetBounds.isEmpty) {
        val centered = ((containerHeightPx - cardHeightPx) * 0.5f)
        return centered.coerceIn(topSafePaddingPx, maxTop).roundToInt()
    }

    val spaceBelow = maxTop - (targetBounds.bottom + marginPx)
    val spaceAbove = (targetBounds.top - marginPx) - topSafePaddingPx
    val desiredTop = if (spaceBelow >= cardHeightPx || spaceBelow >= spaceAbove) {
        targetBounds.bottom + marginPx
    } else {
        targetBounds.top - marginPx - cardHeightPx
    }
    return desiredTop.coerceIn(topSafePaddingPx, maxTop).roundToInt()
}

@Composable
fun NewUserOnboardingOverlay(
    currentStepIndex: Int,
    steps: List<NexaGuideStep>,
    targetBoundsMap: Map<NexaGuideTarget, Rect>,
    onAcceptStep: () -> Unit,
    onSkipGuide: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (steps.isEmpty()) return
    val safeIndex = currentStepIndex.coerceIn(0, steps.lastIndex)
    val step = steps[safeIndex]
    val targetRect = targetBoundsMap[step.target]?.takeIf { !it.isEmpty }
    val isLastStep = safeIndex == steps.lastIndex

    val density = LocalDensity.current
    val spotlightPadPx = with(density) { 8.dp.toPx() }
    val spotlightRadiusPx = with(density) { 18.dp.toPx() }
    val cardMarginPx = with(density) { 16.dp.toPx() }
    val topSafePx = with(density) { 56.dp.toPx() }
    val bottomSafePx = with(density) { 84.dp.toPx() }

    val pulseTransition = rememberInfiniteTransition(label = "guide_spotlight_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "guide_pulse_alpha"
    )

    var cardHeightPx by remember { mutableIntStateOf(0) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures { /* Consume background touches during the guided tour */ }
            }
            .testTag("new_user_onboarding_overlay")
    ) {
        val containerHeightPx = with(density) { maxHeight.toPx() }

        // Dark translucent backdrop with transparent spotlight cutout over the active button
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        ) {
            drawRect(color = Color(0xD4030710))

            if (targetRect != null) {
                val left = (targetRect.left - spotlightPadPx).coerceAtLeast(4f)
                val top = (targetRect.top - spotlightPadPx).coerceAtLeast(4f)
                val right = (targetRect.right + spotlightPadPx).coerceAtMost(size.width - 4f)
                val bottom = (targetRect.bottom + spotlightPadPx).coerceAtMost(size.height - 4f)
                val rectSize = Size(
                    width = (right - left).coerceAtLeast(16f),
                    height = (bottom - top).coerceAtLeast(16f)
                )

                drawRoundRect(
                    color = Color.Transparent,
                    topLeft = Offset(left, top),
                    size = rectSize,
                    cornerRadius = CornerRadius(spotlightRadiusPx, spotlightRadiusPx),
                    blendMode = BlendMode.Clear
                )

                drawRoundRect(
                    color = NexaBrightCyan.copy(alpha = pulseAlpha),
                    topLeft = Offset(left, top),
                    size = rectSize,
                    cornerRadius = CornerRadius(spotlightRadiusPx, spotlightRadiusPx),
                    style = Stroke(width = 2.4.dp.toPx())
                )
            }
        }

        val cardTopPx = computeGuideCardTopPx(
            targetBounds = targetRect,
            containerHeightPx = containerHeightPx,
            cardHeightPx = cardHeightPx.toFloat().coerceAtLeast(with(density) { 210.dp.toPx() }),
            marginPx = cardMarginPx,
            topSafePaddingPx = topSafePx,
            bottomSafePaddingPx = bottomSafePx
        )

        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color(0xFF0A1424),
                shadowElevation = 18.dp,
                border = BorderStroke(
                    1.2.dp,
                    Brush.linearGradient(
                        listOf(
                            NexaBrightCyan.copy(alpha = 0.85f),
                            NexaElectricBlue.copy(alpha = 0.55f),
                            NexaSkyAccent.copy(alpha = 0.75f)
                        )
                    )
                ),
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .offset { IntOffset(0, (cardTopPx - topSafePx.roundToInt()).coerceAtLeast(0)) }
                    .onSizeChanged { size ->
                        if (size.height > 0) {
                            cardHeightPx = size.height
                        }
                    }
            ) {
                AnimatedContent(
                    targetState = safeIndex to step,
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                    label = "onboarding_card_step"
                ) { (idx, activeStep) ->
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SettingsIconBadge(
                                    icon = activeStep.icon
                                )
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = NexaElectricBlue.copy(alpha = 0.22f),
                                    border = BorderStroke(1.dp, NexaBrightCyan.copy(alpha = 0.45f))
                                ) {
                                    Text(
                                        text = "Guía NEXA17 · ${idx + 1}/${steps.size}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = NexaSkyAccent,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            TextButton(
                                onClick = onSkipGuide,
                                modifier = Modifier.testTag("onboarding_guide_skip_button")
                            ) {
                                Text(
                                    text = "Omitir",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = NexaIceGray
                                )
                            }
                        }

                        Text(
                            text = activeStep.title,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = SpaceGroteskFamily,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = NexaPureWhite
                        )

                        Text(
                            text = activeStep.description,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 13.5.sp,
                                lineHeight = 19.sp
                            ),
                            color = Color(0xFFD5E1F2)
                        )

                        Spacer(modifier = Modifier.height(2.dp))

                        NexaPrimaryButton(
                            text = "Aceptar",
                            icon = if (isLastStep) Icons.Default.Check else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            onClick = onAcceptStep,
                            testTagName = "onboarding_guide_accept_button",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}
