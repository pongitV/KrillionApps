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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Ícones meteorológicos vetoriais animados em zonas dedicadas sem sobreposição entre
 * sol/lua, nuvens, chuva, neve, neblina e relâmpago.
 */
@Composable
fun AnimatedWeatherIcon(
    weatherCode: Int,
    isDay: Boolean,
    size: Dp = 56.dp,
    modifier: Modifier = Modifier,
) {
    val twoPi = (2.0 * PI).toFloat()
    val infinite = rememberInfiniteTransition(label = "weather_icon_anim")
    val spinState = infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(16_000, easing = LinearEasing), RepeatMode.Restart),
        label = "sun_spin",
    )
    val driftPhaseState = infinite.animateFloat(
        initialValue = 0f,
        targetValue = twoPi,
        animationSpec = infiniteRepeatable(tween(6800, easing = LinearEasing), RepeatMode.Restart),
        label = "cloud_drift_phase",
    )
    val fallState = infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1050, easing = LinearEasing), RepeatMode.Restart),
        label = "precip_fall",
    )
    val twinklePhaseState = infinite.animateFloat(
        initialValue = 0f,
        targetValue = twoPi,
        animationSpec = infiniteRepeatable(tween(3000, easing = LinearEasing), RepeatMode.Restart),
        label = "star_twinkle_phase",
    )
    val boltPulseState = infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1900, easing = LinearEasing), RepeatMode.Restart),
        label = "bolt_pulse",
    )

    Canvas(modifier = modifier.size(size).clipToBounds()) {
        val spin = spinState.value
        val drift = WeatherAnimationMath.harmonicOscillation(driftPhaseState.value)
        val fall = fallState.value
        val twinkle = WeatherAnimationMath.harmonicTwinkle(twinklePhaseState.value, 0.25f, 1f)
        val twinkleAlt = WeatherAnimationMath.harmonicTwinkle(twinklePhaseState.value + PI.toFloat(), 0.25f, 1f)
        val boltPulse = boltPulseState.value

        val w = this.size.width
        val h = this.size.height
        val d = minOf(w, h)

        val isClear = weatherCode == 0
        val isPartly = weatherCode in 1..2
        val isOvercast = weatherCode == 3
        val isFog = weatherCode in setOf(45, 48)
        val isRain = weatherCode in 51..67 || weatherCode in 80..82
        val isSnow = weatherCode in 71..77 || weatherCode in 85..86
        val isStorm = weatherCode in 95..99

        val maxDrift = 1.6.dp.toPx()

        when {
            isClear && isDay -> {
                drawSunGlyph(
                    center = Offset(w * 0.50f, h * 0.50f),
                    coreRadius = d * 0.20f,
                    rayInner = d * 0.27f,
                    rayOuter = d * 0.39f,
                    spinDeg = spin,
                    strokeWidth = (d * 0.055f).coerceAtLeast(1.8.dp.toPx()),
                )
            }

            isClear && !isDay -> {
                val mc = Offset(w * 0.48f, h * 0.52f)
                val mr = d * 0.28f
                drawCrescentGlyph(mc, mr)
                drawFourPointStar(Offset(w * 0.76f, h * 0.26f), d * 0.065f, Color(0xFFFFF59D).copy(alpha = twinkle))
                drawFourPointStar(Offset(w * 0.24f, h * 0.24f), d * 0.045f, Color.White.copy(alpha = twinkleAlt))
                drawCircle(Color(0xFFFFF59D).copy(alpha = twinkle * 0.9f), radius = d * 0.025f, center = Offset(w * 0.79f, h * 0.52f))
            }

            isPartly && isDay -> {
                drawSunGlyph(
                    center = Offset(w * 0.66f, h * 0.32f),
                    coreRadius = d * 0.14f,
                    rayInner = d * 0.19f,
                    rayOuter = d * 0.26f,
                    spinDeg = spin,
                    strokeWidth = (d * 0.042f).coerceAtLeast(1.5.dp.toPx()),
                )
                drawSmoothCloud(
                    centerX = w * 0.44f + drift * maxDrift,
                    baseY = h * 0.68f,
                    width = w * 0.68f,
                    height = h * 0.34f,
                    topColor = Color(0xFFF5F8FA),
                    bottomColor = Color(0xFFCBD5E1),
                )
            }

            isPartly && !isDay -> {
                drawCrescentGlyph(Offset(w * 0.68f, h * 0.29f), d * 0.19f)
                drawFourPointStar(Offset(w * 0.26f, h * 0.24f), d * 0.042f, Color(0xFFFFF59D).copy(alpha = twinkle))
                drawCircle(Color.White.copy(alpha = twinkleAlt), radius = d * 0.022f, center = Offset(w * 0.46f, h * 0.20f))
                drawSmoothCloud(
                    centerX = w * 0.44f + drift * maxDrift,
                    baseY = h * 0.68f,
                    width = w * 0.68f,
                    height = h * 0.34f,
                    topColor = Color(0xFFCBD5E1),
                    bottomColor = Color(0xFF78909C),
                )
            }

            isOvercast -> {
                drawSmoothCloud(
                    centerX = w * 0.58f - drift * maxDrift * 0.7f,
                    baseY = h * 0.46f,
                    width = w * 0.58f,
                    height = h * 0.30f,
                    topColor = Color(0xFFB0BEC5),
                    bottomColor = Color(0xFF78909C),
                )
                drawSmoothCloud(
                    centerX = w * 0.44f + drift * maxDrift,
                    baseY = h * 0.68f,
                    width = w * 0.68f,
                    height = h * 0.34f,
                    topColor = Color(0xFFE2E8F0),
                    bottomColor = Color(0xFF94A3B8),
                )
            }

            isFog -> {
                drawSmoothCloud(
                    centerX = w * 0.50f + drift * maxDrift * 0.6f,
                    baseY = h * 0.42f,
                    width = w * 0.68f,
                    height = h * 0.30f,
                    topColor = Color(0xFFE2E8F0),
                    bottomColor = Color(0xFF94A3B8),
                )
                val mistColor = Color(0xFFB0BEC5)
                val mistH = (d * 0.068f).coerceAtLeast(2.6.dp.toPx())
                val rows = listOf(
                    Triple(0.58f, 0.62f, drift * 2.dp.toPx()),
                    Triple(0.71f, 0.72f, -drift * 2.dp.toPx()),
                    Triple(0.84f, 0.52f, drift * 1.4.dp.toPx()),
                )
                rows.forEach { (yFrac, wFrac, dx) ->
                    val bw = w * wFrac
                    drawRoundRect(
                        color = mistColor.copy(alpha = 0.80f),
                        topLeft = Offset((w - bw) / 2f + dx, h * yFrac - mistH / 2f),
                        size = Size(bw, mistH),
                        cornerRadius = CornerRadius(mistH / 2f, mistH / 2f),
                    )
                }
            }

            isRain -> {
                drawSmoothCloud(
                    centerX = w * 0.50f + drift * maxDrift * 0.65f,
                    baseY = h * 0.42f,
                    width = w * 0.72f,
                    height = h * 0.32f,
                    topColor = Color(0xFFCBD5E1),
                    bottomColor = Color(0xFF64748B),
                )
                val dropColor = Color(0xFF42A5F5)
                val dropStroke = (d * 0.044f).coerceAtLeast(1.6.dp.toPx())
                val dropLen = h * 0.13f
                listOf(0.27f, 0.42f, 0.58f, 0.73f).forEachIndexed { idx, xFrac ->
                    val phase = (fall + idx * 0.25f) % 1f
                    val alpha = sin(phase * PI).toFloat().coerceIn(0f, 1f)
                    val x = w * xFrac
                    val y = h * 0.54f + phase * (h * 0.28f)
                    drawLine(
                        color = dropColor.copy(alpha = alpha),
                        start = Offset(x, y),
                        end = Offset(x - d * 0.045f, y + dropLen),
                        strokeWidth = dropStroke,
                        cap = StrokeCap.Round,
                    )
                }
            }

            isSnow -> {
                drawSmoothCloud(
                    centerX = w * 0.50f + drift * maxDrift * 0.65f,
                    baseY = h * 0.42f,
                    width = w * 0.72f,
                    height = h * 0.32f,
                    topColor = Color(0xFFE2E8F0),
                    bottomColor = Color(0xFF94A3B8),
                )
                val flakeR = (d * 0.040f).coerceAtLeast(1.8.dp.toPx())
                listOf(0.27f, 0.42f, 0.58f, 0.73f).forEachIndexed { idx, xFrac ->
                    val phase = (fall + idx * 0.27f) % 1f
                    val alpha = sin(phase * PI).toFloat().coerceIn(0f, 1f)
                    val sway = sin(phase * 2.0 * PI + idx).toFloat() * (w * 0.04f)
                    val x = w * xFrac + sway
                    val y = h * 0.55f + phase * (h * 0.34f)
                    drawCircle(
                        color = Color(0xFFE0F7FA).copy(alpha = alpha),
                        radius = flakeR,
                        center = Offset(x, y),
                    )
                }
            }

            isStorm -> {
                drawSmoothCloud(
                    centerX = w * 0.50f + drift * maxDrift * 0.55f,
                    baseY = h * 0.40f,
                    width = w * 0.74f,
                    height = h * 0.32f,
                    topColor = Color(0xFF78909C),
                    bottomColor = Color(0xFF37474F),
                )
                // Chuva apenas nas laterais para deixar o corredor central exclusivo ao raio
                val dropColor = Color(0xFF64B5F6)
                val dropStroke = (d * 0.042f).coerceAtLeast(1.5.dp.toPx())
                listOf(0.26f, 0.74f).forEachIndexed { idx, xFrac ->
                    val phase = (fall + idx * 0.45f) % 1f
                    val alpha = sin(phase * PI).toFloat().coerceIn(0f, 1f)
                    val x = w * xFrac
                    val y = h * 0.53f + phase * (h * 0.27f)
                    drawLine(
                        color = dropColor.copy(alpha = alpha),
                        start = Offset(x, y),
                        end = Offset(x - d * 0.045f, y + h * 0.13f),
                        strokeWidth = dropStroke,
                        cap = StrokeCap.Round,
                    )
                }
                val flashAlpha = 0.28f + 0.72f * WeatherAnimationMath.smoothDoubleFlash(boltPulse)
                val bolt = Path().apply {
                    moveTo(w * 0.53f, h * 0.49f)
                    lineTo(w * 0.42f, h * 0.70f)
                    lineTo(w * 0.51f, h * 0.70f)
                    lineTo(w * 0.46f, h * 0.91f)
                    lineTo(w * 0.60f, h * 0.64f)
                    lineTo(w * 0.51f, h * 0.64f)
                    close()
                }
                drawPath(bolt, color = Color(0xFFFFEE58).copy(alpha = flashAlpha))
            }

            else -> {
                drawSmoothCloud(
                    centerX = w * 0.50f + drift * maxDrift,
                    baseY = h * 0.56f,
                    width = w * 0.70f,
                    height = h * 0.34f,
                    topColor = Color(0xFFE2E8F0),
                    bottomColor = Color(0xFF94A3B8),
                )
            }
        }
    }
}

private fun DrawScope.drawSunGlyph(
    center: Offset,
    coreRadius: Float,
    rayInner: Float,
    rayOuter: Float,
    spinDeg: Float,
    strokeWidth: Float,
) {
    val sunColor = Color(0xFFFFB300)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(sunColor.copy(alpha = 0.38f), Color.Transparent),
            center = center,
            radius = rayOuter * 1.15f,
        ),
        radius = rayOuter * 1.15f,
        center = center,
    )
    rotate(degrees = spinDeg, pivot = center) {
        for (i in 0 until 8) {
            val angle = i * 45.0 * PI / 180.0
            val cosA = cos(angle).toFloat()
            val sinA = sin(angle).toFloat()
            drawLine(
                color = sunColor,
                start = Offset(center.x + rayInner * cosA, center.y + rayInner * sinA),
                end = Offset(center.x + rayOuter * cosA, center.y + rayOuter * sinA),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round,
            )
        }
    }
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFE082), sunColor, Color(0xFFFB8C00)),
            center = Offset(center.x - coreRadius * 0.25f, center.y - coreRadius * 0.25f),
            radius = coreRadius * 1.35f,
        ),
        radius = coreRadius,
        center = center,
    )
}

private fun DrawScope.drawCrescentGlyph(center: Offset, radius: Float) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF90CAF9).copy(alpha = 0.30f), Color.Transparent),
            center = center,
            radius = radius * 1.55f,
        ),
        radius = radius * 1.55f,
        center = center,
    )
    val disc = Path().apply {
        addOval(Rect(center.x - radius, center.y - radius, center.x + radius, center.y + radius))
    }
    val bite = Path().apply {
        addOval(
            Rect(
                center.x - radius * 0.18f,
                center.y - radius * 1.20f,
                center.x + radius * 1.38f,
                center.y + radius * 0.48f,
            ),
        )
    }
    val crescent = Path().apply { op(disc, bite, PathOperation.Difference) }
    drawPath(crescent, color = Color(0xFFE8EEF7))
    drawCircle(
        color = Color(0xFF90A4AE).copy(alpha = 0.45f),
        radius = radius * 0.15f,
        center = Offset(center.x - radius * 0.34f, center.y + radius * 0.30f),
    )
    drawCircle(
        color = Color(0xFF90A4AE).copy(alpha = 0.35f),
        radius = radius * 0.09f,
        center = Offset(center.x - radius * 0.10f, center.y + radius * 0.56f),
    )
}

private fun DrawScope.drawSmoothCloud(
    centerX: Float,
    baseY: Float,
    width: Float,
    height: Float,
    topColor: Color,
    bottomColor: Color,
) {
    val pillHeight = height * 0.58f
    val pillTop = baseY - pillHeight * 0.5f
    val left = centerX - width / 2f
    val cloudPath = Path().apply {
        addRoundRect(
            androidx.compose.ui.geometry.RoundRect(
                left = left,
                top = pillTop,
                right = left + width,
                bottom = pillTop + pillHeight,
                cornerRadius = CornerRadius(pillHeight / 2f, pillHeight / 2f),
            ),
        )
        addOval(
            Rect(
                center = Offset(centerX - width * 0.12f, pillTop + pillHeight * 0.10f),
                radius = height * 0.48f,
            ),
        )
        addOval(
            Rect(
                center = Offset(centerX + width * 0.18f, pillTop + pillHeight * 0.22f),
                radius = height * 0.36f,
            ),
        )
    }
    drawPath(
        path = cloudPath,
        brush = Brush.verticalGradient(
            colors = listOf(topColor, bottomColor),
            startY = baseY - height,
            endY = pillTop + pillHeight,
        ),
    )
}

private fun DrawScope.drawFourPointStar(center: Offset, radius: Float, color: Color) {
    val inner = radius * 0.28f
    val p = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + inner, center.y - inner)
        lineTo(center.x + radius, center.y)
        lineTo(center.x + inner, center.y + inner)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - inner, center.y + inner)
        lineTo(center.x - radius, center.y)
        lineTo(center.x - inner, center.y - inner)
        close()
    }
    drawPath(p, color = color)
}
