package com.krillion.core.designsystem.components

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import com.krillion.core.designsystem.theme.LocalKrillionHighRefreshRate
import com.krillion.core.designsystem.theme.LocalKrillionReducedMotion
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

const val KRILLION_24FPS_FRAME_NANOS = 41_666_667L

/**
 * Returns the cached suite reduced-motion flag provided once by [KrillionActivity]/[KrillionTheme].
 * Zero per-component Settings.Global binder IPC calls.
 */
@Composable
fun rememberReducedMotion(): Boolean = LocalKrillionReducedMotion.current

/**
 * Returns whether the user enabled 120Hz ultra-fluid animations in Krillion Manager (false = 24fps mode).
 */
@Composable
fun rememberHighRefreshRate(): Boolean = LocalKrillionHighRefreshRate.current

/**
 * Lifecycle-aware, zero-recomposition frame clock (milliseconds elapsed) honoring:
 * - **120Hz mode** (enabled in Manager): updates every VSync frame.
 * - **24fps mode** (default): throttles emissions to 41.67 ms (exact 24fps), cutting draw work ~5x.
 * - **Reduced Motion / inactive**: suspends completely at zero CPU cost.
 *
 * Read `.value` strictly inside `Canvas`, `drawBehind`, `drawWithContent`, or `graphicsLayer`.
 */
@Composable
fun rememberKrillionFrameClock(active: Boolean = true): State<Long> {
    val highRefresh = LocalKrillionHighRefreshRate.current
    val reducedMotion = LocalKrillionReducedMotion.current
    val elapsedMs = remember { mutableLongStateOf(0L) }

    LaunchedEffect(active, highRefresh, reducedMotion) {
        if (!active || reducedMotion) return@LaunchedEffect
        val startNanos = withFrameNanos { it }
        var lastEmitNanos = startNanos
        while (true) {
            val nowNanos = withFrameNanos { it }
            if (highRefresh || (nowNanos - lastEmitNanos) >= KRILLION_24FPS_FRAME_NANOS) {
                lastEmitNanos = nowNanos
                elapsedMs.longValue = (nowNanos - startNanos) / 1_000_000L
            }
        }
    }
    return elapsedMs
}

/**
 * Wraps an [Easing] to step cleanly at 24fps when 120Hz mode is disabled in Krillion Manager.
 */
fun stepped24fpsEasing(durationMillis: Int, base: Easing = FastOutSlowInEasing): Easing {
    val steps = ((durationMillis * 24f) / 1000f).coerceAtLeast(1f)
    return Easing { t ->
        if (t >= 1f) 1f
        else if (t <= 0f) 0f
        else base.transform(floor(t * steps) / steps)
    }
}

/**
 * Suite-wide [TweenSpec] respecting Manager's 120Hz (smooth) vs 24fps (stepped) setting.
 */
@Composable
fun <T> krillionTween(
    durationMillis: Int,
    delayMillis: Int = 0,
    easing: Easing = FastOutSlowInEasing,
): TweenSpec<T> {
    val highRefresh = LocalKrillionHighRefreshRate.current
    val reducedMotion = LocalKrillionReducedMotion.current
    val effectiveDuration = if (reducedMotion) 0 else durationMillis
    val effectiveEasing = if (highRefresh || reducedMotion) easing else stepped24fpsEasing(effectiveDuration, easing)
    return tween(durationMillis = effectiveDuration, delayMillis = delayMillis, easing = effectiveEasing)
}

/**
 * Suite-wide [AnimationSpec] respecting Manager's 120Hz (native spring) vs 24fps (stepped tween) setting.
 */
@Composable
fun <T> krillionSpring(
    dampingRatio: Float = Spring.DampingRatioNoBouncy,
    stiffness: Float = Spring.StiffnessMediumLow,
    fallbackDurationMillis: Int = 220,
): AnimationSpec<T> {
    val highRefresh = LocalKrillionHighRefreshRate.current
    val reducedMotion = LocalKrillionReducedMotion.current
    return when {
        reducedMotion -> tween(durationMillis = 0)
        highRefresh -> spring(dampingRatio = dampingRatio, stiffness = stiffness)
        else -> tween(
            durationMillis = fallbackDurationMillis,
            easing = stepped24fpsEasing(fallbackDurationMillis, FastOutSlowInEasing),
        )
    }
}

/**
 * Pure math helpers powering all Krillion fluid micro-interactions.
 */
object KrillionMotionMath {
    fun toggleKnobStretchFactor(progress: Float): Float {
        val p = progress.coerceIn(0f, 1f)
        return 1f + 0.42f * sin(p * PI).toFloat()
    }

    fun toggleKnobHeightFactor(progress: Float): Float {
        val p = progress.coerceIn(0f, 1f)
        return 1f - 0.14f * sin(p * PI).toFloat()
    }

    fun magneticDisplacement(offsetPx: Float, maxPullPx: Float): Float {
        if (maxPullPx <= 0f) return 0f
        return maxPullPx * (offsetPx / (abs(offsetPx) + maxPullPx * 2.5f))
    }

    fun velocityTiltDegrees(velocityPxPerSec: Float, maxDegrees: Float = 3.5f): Float {
        val cap = abs(maxDegrees)
        val norm = velocityPxPerSec / 1800f
        return (norm * cap).coerceIn(-cap, cap)
    }

    fun liquidHeartScale(progress: Float): Float {
        val p = progress.coerceIn(0f, 1f)
        return when {
            p <= 0f || p >= 1f -> 1f
            p < 0.22f -> {
                val t = p / 0.22f
                1f - 0.22f * sin(t * PI * 0.5).toFloat()
            }
            p < 0.55f -> {
                val t = (p - 0.22f) / 0.33f
                val eased = t * t * (3f - 2f * t)
                0.78f + (1.28f - 0.78f) * eased
            }
            else -> {
                val t = (p - 0.55f) / 0.45f
                1f + 0.28f * (1f - t) * cos(t * PI * 1.5).toFloat()
            }
        }
    }

    fun liquidBurstRadiusFraction(progress: Float): Float {
        val p = progress.coerceIn(0f, 1f)
        return 1f - (1f - p) * (1f - p)
    }

    fun liquidBurstAlpha(progress: Float): Float {
        val p = progress.coerceIn(0f, 1f)
        return sin(p * PI).toFloat().coerceIn(0f, 1f)
    }

    fun swipeIconScale(progress: Float): Float {
        val p = progress.coerceIn(0f, 1f)
        return 0.72f + 0.43f * sin((p * 0.85f).coerceIn(0f, 1f) * PI * 0.5).toFloat()
    }
}
