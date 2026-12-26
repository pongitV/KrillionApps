package com.krillion.core.designsystem.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.krillion.core.common.KrillionSuiteAppearance
import com.krillion.core.common.KrillionThemePalette
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

/**
 * Holds state for the spam-proof 2-second rising-water theme transition.
 * Calls to [toggle] while [isTransitioning] is true are strictly ignored until completion.
 */
@Stable
class ThemeWaterTransitionState internal constructor(
    initialIsDark: Boolean,
) {
    var displayedIsDark by mutableStateOf(initialIsDark)
        internal set

    var targetIsDark by mutableStateOf(initialIsDark)
        internal set

    var isTransitioning by mutableStateOf(false)
        internal set

    var progress by mutableFloatStateOf(0f)
        internal set

    var wavePhase by mutableFloatStateOf(0f)
        internal set

    internal var pendingCommittedDark: Boolean? = null

    fun toggle() {
        if (isTransitioning) return
        Snapshot.withMutableSnapshot {
            targetIsDark = !displayedIsDark
            progress = 0f
            wavePhase = 0f
            isTransitioning = true
        }
    }

    internal fun syncExternalTheme(isDark: Boolean) {
        if (isTransitioning) return
        val pending = pendingCommittedDark
        if (pending != null) {
            if (isDark == pending) {
                pendingCommittedDark = null
            }
            return
        }
        if (displayedIsDark != isDark) {
            displayedIsDark = isDark
            targetIsDark = isDark
        }
    }
}

@Composable
fun rememberThemeWaterTransitionState(
    isDarkTheme: Boolean,
    onThemeCommitted: (Boolean) -> Unit,
): ThemeWaterTransitionState {
    val state = remember { ThemeWaterTransitionState(initialIsDark = isDarkTheme) }
    val latestOnThemeCommitted by rememberUpdatedState(onThemeCommitted)

    LaunchedEffect(isDarkTheme) {
        state.syncExternalTheme(isDarkTheme)
    }

    LaunchedEffect(state.isTransitioning) {
        if (!state.isTransitioning) return@LaunchedEffect
        val animatable = Animatable(0f)
        try {
            animatable.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = 2000,
                    easing = FastOutSlowInEasing,
                ),
            ) {
                state.progress = value
                state.wavePhase = value * 3.5f * 2f * PI.toFloat()
            }
            val committedDark = state.targetIsDark
            Snapshot.withMutableSnapshot {
                state.pendingCommittedDark = committedDark
                state.displayedIsDark = committedDark
                state.progress = 1f
            }
            latestOnThemeCommitted(committedDark)
            // Let Material 3 NavigationBarItem / icon color animations finish (~100ms)
            // behind the 100%-opaque top layer before unmounting the overlay.
            delay(120)
            withFrameNanos {}
        } finally {
            Snapshot.withMutableSnapshot {
                state.isTransitioning = false
            }
        }
    }

    return state
}

private fun buildWaveCrestPath(
    width: Float,
    height: Float,
    progress: Float,
    wavePhase: Float,
    maxAmplitudePx: Float,
    closeToBottom: Boolean,
): Path {
    val path = Path()
    if (width <= 0f || height <= 0f) return path

    val amplitude = maxAmplitudePx * sin(progress.coerceIn(0f, 1f) * PI).toFloat()
    val baseY = (height + maxAmplitudePx) - progress * (height + 2f * maxAmplitudePx)
    val waveLength = (width * 0.85f).coerceAtLeast(1f)
    val stepPx = 14f

    fun waveY(x: Float): Float {
        val primary = sin(2.0 * PI * x / waveLength + wavePhase).toFloat()
        val secondary = sin(4.0 * PI * x / waveLength - wavePhase * 1.35f).toFloat()
        return baseY + amplitude * primary + amplitude * 0.35f * secondary
    }

    path.moveTo(0f, waveY(0f))
    var x = stepPx
    while (x < width) {
        path.lineTo(x, waveY(x))
        x += stepPx
    }
    path.lineTo(width, waveY(width))

    if (closeToBottom) {
        path.lineTo(width, height)
        path.lineTo(0f, height)
        path.close()
    }
    return path
}

private class RisingWaterShape(
    private val progress: Float,
    private val wavePhase: Float,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        if (progress <= 0f) {
            return Outline.Generic(Path())
        }
        if (progress >= 1f) {
            val fullPath = Path().apply {
                addRect(androidx.compose.ui.geometry.Rect(0f, 0f, size.width, size.height))
            }
            return Outline.Generic(fullPath)
        }
        val maxAmp = with(density) { 20.dp.toPx() }.coerceAtMost(size.height * 0.04f)
        val path = buildWaveCrestPath(
            width = size.width,
            height = size.height,
            progress = progress,
            wavePhase = wavePhase,
            maxAmplitudePx = maxAmp,
            closeToBottom = true,
        )
        return Outline.Generic(path)
    }
}

/**
 * Wraps screen content and renders a rising liquid wave overlay from bottom to top
 * over 2 seconds whenever [ThemeWaterTransitionState.toggle] is triggered.
 */
@Composable
fun KrillionWaterThemeHost(
    state: ThemeWaterTransitionState,
    dynamicColor: Boolean = false,
    suiteAppearance: KrillionSuiteAppearance = KrillionSuiteAppearance.Default,
    content: @Composable () -> Unit,
) {
    val switchBarsToTarget = state.isTransitioning && state.progress >= 0.88f

    Box(modifier = Modifier.fillMaxSize()) {
        KrillionTheme(
            isDarkTheme = state.displayedIsDark,
            dynamicColor = dynamicColor,
            applySystemBars = !switchBarsToTarget,
            suiteAppearance = suiteAppearance,
        ) {
            content()
        }

        if (state.isTransitioning) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RisingWaterShape(state.progress, state.wavePhase)),
            ) {
                KrillionTheme(
                    isDarkTheme = state.targetIsDark,
                    dynamicColor = dynamicColor,
                    applySystemBars = switchBarsToTarget,
                    suiteAppearance = suiteAppearance,
                ) {
                    content()
                }
            }

            // Subtle liquid crest highlight along the rising wave edge
            if (state.progress > 0f && state.progress < 1f) {
                val targetPalette = suiteAppearance.paletteFor(state.targetIsDark)
                val defaultAccent = if (state.targetIsDark) {
                    KrillionThemePalette.DefaultDark.accentHex
                } else {
                    KrillionThemePalette.DefaultLight.accentHex
                }
                val crestColor = parseSuiteColorHex(targetPalette.accentHex, defaultAccent)
                    .copy(alpha = if (state.targetIsDark) 0.65f else 0.45f)

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val maxAmp = 20.dp.toPx().coerceAtMost(size.height * 0.04f)
                    val crestPath = buildWaveCrestPath(
                        width = size.width,
                        height = size.height,
                        progress = state.progress,
                        wavePhase = state.wavePhase,
                        maxAmplitudePx = maxAmp,
                        closeToBottom = false,
                    )
                    drawPath(
                        path = crestPath,
                        color = crestColor,
                        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
            }
        }
    }
}

/**
 * Moon / Sun theme toggle button locked against spam while the 2-second transition runs.
 */
@Composable
fun ThemeToggleIconButton(
    state: ThemeWaterTransitionState,
    modifier: Modifier = Modifier,
    switchToLightDescription: String = "Switch to light theme",
    switchToDarkDescription: String = "Switch to AMOLED dark theme",
) {
    val isCurrentlyDark = LocalKrillionIsDark.current
    IconButton(
        onClick = { state.toggle() },
        modifier = modifier,
    ) {
        Icon(
            imageVector = if (isCurrentlyDark) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
            contentDescription = if (isCurrentlyDark) {
                switchToLightDescription
            } else {
                switchToDarkDescription
            },
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(22.dp),
        )
    }
}
