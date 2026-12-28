package com.krillion.clock.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.krillion.core.designsystem.theme.LocalKrillionIsDark
import kotlin.math.PI
import kotlin.math.sin

/**
 * Animated Krillion shrimp sleeping snugly inside a cozy bed with floating Zzz letters.
 */
@Composable
fun SleepingShrimpBedIcon(
    modifier: Modifier = Modifier,
    size: Dp = 52.dp,
) {
    val isDark = LocalKrillionIsDark.current
    val shrimpBody = if (isDark) Color(0xFFFF7043) else Color(0xFF5A5E66)
    val shrimpShade = if (isDark) Color(0xFFD84315) else Color(0xFF3E4147)
    val bedFrame = if (isDark) Color(0xFF5C4033) else Color(0xFF8D6E63)
    val blanket = if (isDark) Color(0xFF1E3A5F) else Color(0xFF90CAF9)
    val blanketFold = if (isDark) Color(0xFF3B82F6) else Color(0xFFE3F2FD)
    val pillow = if (isDark) Color(0xFFE2E8F0) else Color(0xFFF5F5F5)
    val zColor = if (isDark) Color(0xFFCBD5E1) else Color(0xFF4B5563)

    val inf = rememberInfiniteTransition(label = "sleeping_shrimp_bed")
    val breath by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "breath",
    )
    val zPhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
        label = "zzz",
    )

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val s = minOf(w, h) / 100f

        // Bed headboard & legs
        drawRoundRect(
            color = bedFrame,
            topLeft = Offset(8f * s, 44f * s),
            size = Size(10f * s, 42f * s),
            cornerRadius = CornerRadius(4f * s, 4f * s),
        )
        drawRoundRect(
            color = bedFrame,
            topLeft = Offset(82f * s, 60f * s),
            size = Size(9f * s, 26f * s),
            cornerRadius = CornerRadius(4f * s, 4f * s),
        )
        // Mattress base
        drawRoundRect(
            color = bedFrame.copy(alpha = 0.88f),
            topLeft = Offset(10f * s, 70f * s),
            size = Size(80f * s, 10f * s),
            cornerRadius = CornerRadius(3f * s, 3f * s),
        )
        // Soft pillow
        drawRoundRect(
            color = pillow,
            topLeft = Offset(16f * s, 50f * s),
            size = Size(24f * s, 14f * s),
            cornerRadius = CornerRadius(6f * s, 6f * s),
        )

        // Shrimp head resting on pillow (gentle breathing bob)
        val bobY = -breath * 2.2f * s
        val headCenter = Offset(30f * s, 51f * s + bobY)

        // Curved antennae drooping lazily while sleeping
        val ant = Path().apply {
            moveTo(headCenter.x - 4f * s, headCenter.y - 6f * s)
            quadraticTo(headCenter.x - 14f * s, headCenter.y - 16f * s, headCenter.x - 18f * s, headCenter.y - 4f * s)
        }
        drawPath(ant, color = shrimpShade, style = Stroke(width = 2.4f * s, cap = StrokeCap.Round))

        drawOval(
            color = shrimpBody,
            topLeft = Offset(headCenter.x - 10f * s, headCenter.y - 8f * s),
            size = Size(24f * s, 18f * s),
        )
        // Closed peaceful eye arc
        drawArc(
            color = Color(0xFF1A120E),
            startAngle = 15f,
            sweepAngle = 150f,
            useCenter = false,
            topLeft = Offset(headCenter.x - 2f * s, headCenter.y - 2f * s),
            size = Size(8f * s, 5f * s),
            style = Stroke(width = 2.2f * s, cap = StrokeCap.Round),
        )

        // Cozy blanket rising & falling with shrimp breath
        val blanketTop = 53f * s + bobY * 0.85f
        drawRoundRect(
            color = blanket,
            topLeft = Offset(38f * s, blanketTop),
            size = Size(48f * s, 72f * s - blanketTop),
            cornerRadius = CornerRadius(10f * s, 10f * s),
        )
        drawRoundRect(
            color = blanketFold,
            topLeft = Offset(36f * s, blanketTop),
            size = Size(12f * s, 72f * s - blanketTop),
            cornerRadius = CornerRadius(6f * s, 6f * s),
        )

        // Animated floating "z" letters
        for (i in 0..2) {
            val p = (zPhase + i * 0.33f) % 1f
            val alpha = sin(p * PI).toFloat().coerceIn(0f, 1f)
            val zx = 48f * s + p * 28f * s + i * 4f * s
            val zy = 38f * s - p * 30f * s
            val zSz = (8f + p * 6f) * s
            val zPath = Path().apply {
                moveTo(zx, zy)
                lineTo(zx + zSz, zy)
                lineTo(zx, zy + zSz)
                lineTo(zx + zSz, zy + zSz)
            }
            drawPath(
                zPath,
                color = zColor.copy(alpha = alpha),
                style = Stroke(width = 2.2f * s, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
    }
}
