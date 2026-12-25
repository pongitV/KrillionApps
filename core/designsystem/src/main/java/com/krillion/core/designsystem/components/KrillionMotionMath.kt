package com.krillion.core.designsystem.components

import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Detects whether the system reduced-motion setting (`ANIMATOR_DURATION_SCALE == 0`) is enabled.
 */
@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        }.getOrDefault(false)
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
