package com.krillion.clock.ui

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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Ícone animado de Sol (06:00..17:59) ou Lua crescente com estrelas (18:00..05:59)
 * que reage dinamicamente ao horário de acordar escolhido pelo usuário.
 */
@Composable
fun SunMoonAnimatedIcon(
    hour: Int,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier,
) {
    val isDaytime = hour in 6..17
    val infinite = rememberInfiniteTransition(label = "sun_moon")
    val angle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "sun_spin",
    )
    val twinkle by infinite.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "star_twinkle",
    )

    Canvas(modifier = modifier.size(size)) {
        val c = Offset(this.size.width / 2f, this.size.height / 2f)
        val r = this.size.minDimension / 2f
        if (isDaytime) {
            val sunColor = Color(0xFFFFB300)
            drawCircle(color = sunColor.copy(alpha = 0.22f), radius = r * 0.92f, center = c)
            rotate(degrees = angle, pivot = c) {
                for (i in 0 until 8) {
                    val rad = (i * 45.0) * PI / 180.0
                    val start = Offset(
                        c.x + (r * 0.54f) * cos(rad).toFloat(),
                        c.y + (r * 0.54f) * sin(rad).toFloat(),
                    )
                    val end = Offset(
                        c.x + (r * 0.86f) * cos(rad).toFloat(),
                        c.y + (r * 0.86f) * sin(rad).toFloat(),
                    )
                    drawLine(sunColor, start, end, strokeWidth = 2.6.dp.toPx(), cap = StrokeCap.Round)
                }
            }
            drawCircle(color = sunColor, radius = r * 0.42f, center = c)
        } else {
            val moonColor = Color(0xFFDCE7FF)
            val haloColor = Color(0xFF5C6BC0)
            drawCircle(color = haloColor.copy(alpha = 0.22f), radius = r * 0.92f, center = c)
            val moonPath = Path().apply {
                addOval(
                    androidx.compose.ui.geometry.Rect(
                        c.x - r * 0.48f,
                        c.y - r * 0.48f,
                        c.x + r * 0.48f,
                        c.y + r * 0.48f,
                    ),
                )
            }
            val cutout = Path().apply {
                addOval(
                    androidx.compose.ui.geometry.Rect(
                        c.x - r * 0.16f,
                        c.y - r * 0.58f,
                        c.x + r * 0.72f,
                        c.y + r * 0.30f,
                    ),
                )
            }
            val crescent = Path().apply {
                op(moonPath, cutout, androidx.compose.ui.graphics.PathOperation.Difference)
            }
            drawPath(crescent, color = moonColor)
            drawCircle(color = Color(0xFFFFF59D).copy(alpha = twinkle), radius = 2.2.dp.toPx(), center = Offset(c.x + r * 0.48f, c.y - r * 0.36f))
            drawCircle(color = Color(0xFFFFF59D).copy(alpha = 1.2f - twinkle * 0.7f), radius = 1.6.dp.toPx(), center = Offset(c.x + r * 0.62f, c.y + r * 0.05f))
            drawCircle(color = Color.White.copy(alpha = twinkle * 0.8f), radius = 1.3.dp.toPx(), center = Offset(c.x + r * 0.22f, c.y - r * 0.56f))
        }
    }
}
