package com.krillion.core.designsystem.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.krillion.core.common.KrillionSuiteAppearance
import com.krillion.core.common.KrillionThemePalette
import com.krillion.core.designsystem.components.stepped24fpsEasing
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

/**
 * Holds state for the spam-proof rising-water theme transition using a frozen pixel snapshot
 * of the live screen so the user's exact scroll position never flashes back to the top.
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

    internal var captureRequestId by mutableIntStateOf(0)
    internal var isCapturing by mutableStateOf(false)
    internal var frozenSnapshot by mutableStateOf<ImageBitmap?>(null)
    internal var pendingCommittedDark: Boolean? = null
    internal var onCommitCallback: ((Boolean) -> Unit)? = null

    fun toggle() {
        if (isTransitioning || isCapturing) return
        Snapshot.withMutableSnapshot {
            targetIsDark = !displayedIsDark
            isCapturing = true
            captureRequestId++
        }
    }

    internal fun syncExternalTheme(isDark: Boolean) {
        if (isTransitioning || isCapturing) return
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

    state.onCommitCallback = latestOnThemeCommitted

    LaunchedEffect(isDarkTheme) {
        state.syncExternalTheme(isDarkTheme)
    }

    return state
}

private fun buildWaveCrestPath(
    width: Float,
    height: Float,
    progress: Float,
    wavePhase: Float,
    maxAmplitudePx: Float,
    closeToTop: Boolean,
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

    if (closeToTop) {
        path.lineTo(width, 0f)
        path.lineTo(0f, 0f)
        path.close()
    }
    return path
}

/**
 * Shape that keeps the OLD theme snapshot visible ABOVE the rising wave crest,
 * smoothly receding upward to reveal the real live new-theme screen underneath.
 */
private class RecedingWaterShape(
    private val progress: Float,
    private val wavePhase: Float,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        if (progress <= 0f) {
            return Outline.Generic(
                Path().apply { addRect(Rect(0f, 0f, size.width, size.height)) },
            )
        }
        if (progress >= 1f) {
            return Outline.Generic(Path())
        }
        val maxAmp = with(density) { 20.dp.toPx() }.coerceAtMost(size.height * 0.04f)
        val path = buildWaveCrestPath(
            width = size.width,
            height = size.height,
            progress = progress,
            wavePhase = wavePhase,
            maxAmplitudePx = maxAmp,
            closeToTop = true,
        )
        return Outline.Generic(path)
    }
}

/**
 * Renders screen content ONCE inside a graphics layer, captures an exact pixel snapshot
 * on toggle, switches the live theme immediately underneath, and animates a rising liquid
 * wave that peels away the old snapshot upward from bottom to top.
 */
@Composable
fun KrillionWaterThemeHost(
    state: ThemeWaterTransitionState,
    dynamicColor: Boolean = false,
    suiteAppearance: KrillionSuiteAppearance = KrillionSuiteAppearance.Default,
    reducedMotion: Boolean = false,
    content: @Composable () -> Unit,
) {
    val graphicsLayer = rememberGraphicsLayer()

    LaunchedEffect(state.captureRequestId) {
        if (state.captureRequestId == 0) return@LaunchedEffect
        val targetDark = state.targetIsDark
        val snapshot = try {
            // Dois frames garantem que a passagem de draw com state.isCapturing == true gravou na layer
            withFrameNanos {}
            withFrameNanos {}
            runCatching { graphicsLayer.toImageBitmap() }.getOrNull()
        } catch (_: Throwable) {
            null
        }
        if (snapshot == null) {
            Snapshot.withMutableSnapshot {
                state.pendingCommittedDark = targetDark
                state.displayedIsDark = targetDark
                state.isCapturing = false
                state.isTransitioning = false
                state.frozenSnapshot = null
            }
            state.onCommitCallback?.invoke(targetDark)
            return@LaunchedEffect
        }

        Snapshot.withMutableSnapshot {
            state.frozenSnapshot = snapshot
            state.progress = 0f
            state.wavePhase = 0f
            state.isTransitioning = true
            state.isCapturing = false
            state.pendingCommittedDark = targetDark
            state.displayedIsDark = targetDark
        }
        state.onCommitCallback?.invoke(targetDark)

        val animatable = Animatable(0f)
        try {
            // Allow one frame for the live new theme underneath to compose before peeling the snapshot
            withFrameNanos {}
            val durationMs = if (reducedMotion) 0 else 1400
            val easing = if (suiteAppearance.highRefreshRate120Hz || reducedMotion) {
                FastOutSlowInEasing
            } else {
                stepped24fpsEasing(durationMs, FastOutSlowInEasing)
            }
            animatable.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = durationMs,
                    easing = easing,
                ),
            ) {
                state.progress = value
                state.wavePhase = value * 3.0f * 2f * PI.toFloat()
            }
            delay(40)
            withFrameNanos {}
        } finally {
            Snapshot.withMutableSnapshot {
                state.frozenSnapshot = null
                state.isTransitioning = false
                state.isCapturing = false
                state.progress = 0f
            }
        }
    }

    val switchBarsToTarget by remember(state) {
        derivedStateOf { !state.isTransitioning || state.progress >= 0.72f }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Live content rendered ONCE - preserves exact scroll/navigation/focus state!
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithContent {
                    if (state.isCapturing) {
                        graphicsLayer.record {
                            this@drawWithContent.drawContent()
                        }
                        drawLayer(graphicsLayer)
                    } else {
                        drawContent()
                    }
                },
        ) {
            KrillionTheme(
                isDarkTheme = state.displayedIsDark,
                dynamicColor = dynamicColor,
                applySystemBars = switchBarsToTarget,
                suiteAppearance = suiteAppearance,
                reducedMotion = reducedMotion,
            ) {
                content()
            }
        }

        val frozen = state.frozenSnapshot
        if (state.isTransitioning && frozen != null) {
            Image(
                bitmap = frozen,
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RecedingWaterShape(state.progress, state.wavePhase)),
            )

            // Liquid crest highlight along the rising wave edge
            if (state.progress > 0f && state.progress < 1f) {
                val targetPalette = suiteAppearance.paletteFor(state.targetIsDark)
                val defaultAccent = if (state.targetIsDark) {
                    KrillionThemePalette.DefaultDark.accentHex
                } else {
                    KrillionThemePalette.DefaultLight.accentHex
                }
                val crestColor = parseSuiteColorHex(targetPalette.accentHex, defaultAccent)
                    .copy(alpha = if (state.targetIsDark) 0.72f else 0.52f)

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val maxAmp = 20.dp.toPx().coerceAtMost(size.height * 0.04f)
                    val crestPath = buildWaveCrestPath(
                        width = size.width,
                        height = size.height,
                        progress = state.progress,
                        wavePhase = state.wavePhase,
                        maxAmplitudePx = maxAmp,
                        closeToTop = false,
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
 * Moon / Sun theme toggle button locked against spam while the rising-water transition runs.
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
