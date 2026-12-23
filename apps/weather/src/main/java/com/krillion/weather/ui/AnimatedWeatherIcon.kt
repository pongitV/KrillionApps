package com.krillion.weather.ui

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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Ícones meteorológicos vetoriais animados em Canvas (Sol girando raios, Lua detalhada com
 * crateras e estrelas piscando, nuvens flutuantes, chuva, neve e trovoada).
 */
@Composable
fun AnimatedWeatherIcon(
    weatherCode: Int,
    isDay: Boolean,
    size: Dp = 68.dp,
    modifier: Modifier = Modifier,
) {
    val infinite = rememberInfiniteTransition(label = "weather_anim")
    val spin by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(14_000, easing = LinearEasing), RepeatMode.Restart),
        label = "spin",
    )
    val drift by infinite.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3400, easing = LinearEasing), RepeatMode.Reverse),
        label = "drift",
    )
    val fall by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(950, easing = LinearEasing), RepeatMode.Restart),
        label = "fall",
    )
    val twinkle by infinite.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Reverse),
        label = "twinkle",
    )

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f
        val r = minOf(w, h) * 0.44f

        val isClear = weatherCode == 0
        val isPartly = weatherCode in 1..2
        val isOvercast = weatherCode in setOf(3, 45, 48)
        val isRain = weatherCode in 51..67 || weatherCode in 80..82
        val isSnow = weatherCode in 71..77 || weatherCode in 85..86
        val isStorm = weatherCode in 95..99

        if ((isClear || isPartly) && isDay) {
            val sunColor = Color(0xFFFFB300)
            val sunCenter = if (isPartly) Offset(cx + r * 0.22f, cy - r * 0.22f) else Offset(cx, cy)
            val sr = if (isPartly) r * 0.56f else r * 0.78f
            drawCircle(sunColor.copy(alpha = 0.18f), radius = sr * 1.25f, center = sunCenter)
            rotate(spin, pivot = sunCenter) {
                for (i in 0 until 8) {
                    val a = i * 45.0 * PI / 180.0
                    drawLine(
                        sunColor,
                        Offset(sunCenter.x + sr * 0.62f * cos(a).toFloat(), sunCenter.y + sr * 0.62f * sin(a).toFloat()),
                        Offset(sunCenter.x + sr * 0.96f * cos(a).toFloat(), sunCenter.y + sr * 0.96f * sin(a).toFloat()),
                        strokeWidth = 2.8.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }
            drawCircle(sunColor, radius = sr * 0.48f, center = sunCenter)
        } else if ((isClear || isPartly) && !isDay) {
            val moonColor = Color(0xFFE3ECFF)
            val mc = if (isPartly) Offset(cx + r * 0.2f, cy - r * 0.2f) else Offset(cx, cy)
            val mr = if (isPartly) r * 0.52f else r * 0.68f
            drawCircle(Color(0xFF5C6BC0).copy(alpha = 0.22f), radius = mr * 1.35f, center = mc)
            val disc = Path().apply { addOval(Rect(mc.x - mr, mc.y - mr, mc.x + mr, mc.y + mr)) }
            val bite = Path().apply { addOval(Rect(mc.x - mr * 0.25f, mc.y - mr * 1.2f, mc.x + mr * 1.35f, mc.y + mr * 0.45f)) }
            val crescent = Path().apply { op(disc, bite, PathOperation.Difference) }
            drawPath(crescent, color = moonColor)
            // Crateras sutis na Lua
            drawCircle(Color(0xFFB0BEC5).copy(alpha = 0.45f), radius = mr * 0.14f, center = Offset(mc.x - mr * 0.35f, mc.y + mr * 0.28f))
            drawCircle(Color(0xFFB0BEC5).copy(alpha = 0.35f), radius = mr * 0.09f, center = Offset(mc.x - mr * 0.12f, mc.y + mr * 0.52f))
            // Estrelas piscantes
            drawCircle(Color(0xFFFFF59D).copy(alpha = twinkle), radius = 2.4.dp.toPx(), center = Offset(mc.x + mr * 0.9f, mc.y - mr * 0.72f))
            drawCircle(Color.White.copy(alpha = 1.2f - twinkle * 0.7f), radius = 1.8.dp.toPx(), center = Offset(mc.x + mr * 1.15f, mc.y - mr * 0.15f))
            drawCircle(Color(0xFFFFF59D).copy(alpha = twinkle * 0.85f), radius = 1.5.dp.toPx(), center = Offset(mc.x - mr * 0.85f, mc.y - mr * 0.65f))
        }

        if (isPartly || isOvercast || isRain || isSnow || isStorm) {
            val cloudColor = if (isStorm || isRain) Color(0xFF90A4AE) else Color(0xFFCFD8DC)
            val dx = drift * 3.dp.toPx()
            val baseY = if (isRain || isSnow || isStorm) cy - r * 0.02f else cy + r * 0.14f
            drawCircle(cloudColor, radius = r * 0.42f, center = Offset(cx - r * 0.28f + dx, baseY))
            drawCircle(cloudColor, radius = r * 0.50f, center = Offset(cx + dx, baseY - r * 0.18f))
            drawCircle(cloudColor, radius = r * 0.38f, center = Offset(cx + r * 0.38f + dx, baseY + r * 0.04f))
            drawRect(
                color = cloudColor,
                topLeft = Offset(cx - r * 0.42f + dx, baseY),
                size = androidx.compose.ui.geometry.Size(r * 0.88f, r * 0.36f),
            )
        }

        if (isRain || isStorm) {
            val dropColor = Color(0xFF42A5F5)
            listOf(-0.32f, 0f, 0.32f).forEachIndexed { idx, xOff ->
                val phase = (fall + idx * 0.33f) % 1f
                val x = cx + r * xOff
                val y = cy + r * 0.44f + phase * r * 0.45f
                drawLine(dropColor, Offset(x, y), Offset(x - 3f, y + 8.dp.toPx()), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
            }
        }
        if (isSnow) {
            listOf(-0.3f, 0.02f, 0.34f).forEachIndexed { idx, xOff ->
                val phase = (fall + idx * 0.28f) % 1f
                val x = cx + r * xOff + sin(phase * 6.28f) * 3f
                val y = cy + r * 0.44f + phase * r * 0.45f
                drawCircle(Color(0xFFE1F5FE), radius = 2.6.dp.toPx(), center = Offset(x, y))
            }
        }
        if (isStorm && twinkle > 0.72f) {
            val bolt = Path().apply {
                moveTo(cx + 2f, cy + r * 0.28f)
                lineTo(cx - 8f, cy + r * 0.62f)
                lineTo(cx + 2f, cy + r * 0.62f)
                lineTo(cx - 6f, cy + r * 0.96f)
            }
            drawPath(bolt, color = Color(0xFFFFEE58), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.6.dp.toPx()))
        }
    }
}
