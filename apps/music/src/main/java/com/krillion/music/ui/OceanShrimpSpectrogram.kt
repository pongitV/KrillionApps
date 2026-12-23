package com.krillion.music.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.krillion.core.designsystem.theme.LocalKrillionIsDark
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Espectrograma em forma de onda oceânica azul (escura no tema AMOLED, clara no tema claro)
 * com camarões estilizados nadando horizontalmente conforme a água acompanha as barras de frequência.
 */
@Composable
fun OceanShrimpSpectrogram(
    bars: List<Float>,
    progressFraction: Float,
    isPlaying: Boolean,
    onSeekFraction: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalKrillionIsDark.current
    val infinite = rememberInfiniteTransition(label = "ocean_shrimp")
    val wavePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isPlaying) 2400 else 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "wave_phase",
    )
    val swimProgress by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isPlaying) 6200 else 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shrimp_swim",
    )

    val deepWater = if (isDark) Color(0xFF0A2E6E) else Color(0xFF64B5F6)
    val crestWater = if (isDark) Color(0xFF1A65C2) else Color(0xFFB3E5FC)
    val playedWater = if (isDark) Color(0xFF2186EB) else Color(0xFF29B6F6)
    val foamColor = if (isDark) Color(0xFF7CC4FA).copy(alpha = 0.72f) else Color.White.copy(alpha = 0.85f)
    val shrimpColor = if (isDark) Color(0xFFFF8A47) else Color(0xFFE65100)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(92.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val frac = (offset.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                    onSeekFraction(frac)
                }
            },
    ) {
        val w = size.width
        val h = size.height
        val count = bars.size.coerceAtLeast(1)

        // Onda traseira suave
        val backPath = Path().apply {
            moveTo(0f, h)
            val steps = 48
            for (i in 0..steps) {
                val t = i.toFloat() / steps.toFloat()
                val barIdx = (t * (count - 1)).toInt().coerceIn(0, count - 1)
                val amp = bars.getOrElse(barIdx) { 0.3f }
                val dynamicAmp = if (isPlaying) amp * (0.75f + 0.25f * sin(wavePhase + t * 10f)) else amp * 0.45f
                val swell = sin(wavePhase * 0.8f + t * 6.28f) * 6f
                val y = h - (h * (0.28f + dynamicAmp * 0.56f)) + swell
                lineTo(t * w, y.coerceIn(6f, h - 8f))
            }
            lineTo(w, h)
            close()
        }
        drawPath(
            path = backPath,
            brush = Brush.verticalGradient(colors = listOf(crestWater.copy(alpha = 0.55f), deepWater.copy(alpha = 0.88f))),
        )

        // Onda frontal representando o espectrograma
        val frontPath = Path().apply {
            moveTo(0f, h)
            val steps = 64
            for (i in 0..steps) {
                val t = i.toFloat() / steps.toFloat()
                val barIdx = (t * (count - 1)).toInt().coerceIn(0, count - 1)
                val amp = bars.getOrElse(barIdx) { 0.35f }
                val pulse = if (isPlaying) 0.72f + 0.28f * cos(wavePhase * 1.3f + t * 14f) else 0.5f
                val y = h - (h * (0.22f + amp * pulse * 0.58f)) + sin(wavePhase + t * 8f) * 4f
                lineTo(t * w, y.coerceIn(10f, h - 4f))
            }
            lineTo(w, h)
            close()
        }
        drawPath(
            path = frontPath,
            brush = Brush.horizontalGradient(
                colorStops = arrayOf(
                    0f to playedWater.copy(alpha = 0.92f),
                    progressFraction.coerceIn(0.01f, 0.99f) to playedWater.copy(alpha = 0.92f),
                    progressFraction.coerceIn(0.01f, 0.99f) + 0.005f to deepWater.copy(alpha = 0.88f),
                    1f to deepWater.copy(alpha = 0.88f),
                ),
            ),
        )

        // Linha de espuma na crista da onda
        val crestStroke = Path().apply {
            val steps = 64
            for (i in 0..steps) {
                val t = i.toFloat() / steps.toFloat()
                val barIdx = (t * (count - 1)).toInt().coerceIn(0, count - 1)
                val amp = bars.getOrElse(barIdx) { 0.35f }
                val pulse = if (isPlaying) 0.72f + 0.28f * cos(wavePhase * 1.3f + t * 14f) else 0.5f
                val y = (h - (h * (0.22f + amp * pulse * 0.58f)) + sin(wavePhase + t * 8f) * 4f).coerceIn(10f, h - 4f)
                if (i == 0) moveTo(t * w, y) else lineTo(t * w, y)
            }
        }
        drawPath(crestStroke, color = foamColor, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))

        // Camarões nadando horizontalmente dentro da água
        val shrimps = listOf(
            Triple(0f, 0.68f, 1.0f),
            Triple(0.36f, 0.79f, 0.82f),
            Triple(0.71f, 0.62f, 0.70f),
        )
        shrimps.forEach { (offsetFrac, depthFrac, scale) ->
            val xNorm = (swimProgress + offsetFrac) % 1f
            val cx = xNorm * (w + 40f) - 20f
            val cy = h * depthFrac + sin(wavePhase * 1.4f + offsetFrac * 12f) * 4f
            drawShrimp(center = Offset(cx, cy), scale = scale * 1.1f, color = shrimpColor)
        }
    }
}

private fun DrawScope.drawShrimp(center: Offset, scale: Float, color: Color) {
    val s = 7.dp.toPx() * scale
    // Corpo curvado do camarão
    val body = Path().apply {
        moveTo(center.x + s * 0.9f, center.y - s * 0.1f)
        cubicTo(
            center.x + s * 0.4f, center.y - s * 0.75f,
            center.x - s * 0.5f, center.y - s * 0.55f,
            center.x - s * 0.85f, center.y + s * 0.15f,
        )
        cubicTo(
            center.x - s * 0.45f, center.y + s * 0.2f,
            center.x + s * 0.35f, center.y + s * 0.1f,
            center.x + s * 0.9f, center.y - s * 0.1f,
        )
        close()
    }
    drawPath(body, color = color)
    // Cauda em leque
    val tail = Path().apply {
        moveTo(center.x - s * 0.82f, center.y + s * 0.15f)
        lineTo(center.x - s * 1.25f, center.y - s * 0.05f)
        lineTo(center.x - s * 1.18f, center.y + s * 0.45f)
        close()
    }
    drawPath(tail, color = color.copy(alpha = 0.9f))
    // Antenas finas para frente
    drawLine(
        color = color.copy(alpha = 0.85f),
        start = Offset(center.x + s * 0.82f, center.y - s * 0.15f),
        end = Offset(center.x + s * 1.45f, center.y - s * 0.55f),
        strokeWidth = 1.dp.toPx(),
        cap = StrokeCap.Round,
    )
    drawLine(
        color = color.copy(alpha = 0.75f),
        start = Offset(center.x + s * 0.82f, center.y - s * 0.05f),
        end = Offset(center.x + s * 1.38f, center.y - s * 0.15f),
        strokeWidth = 1.dp.toPx(),
        cap = StrokeCap.Round,
    )
    // Olho escuro
    drawCircle(
        color = Color(0xFF111111),
        radius = (1.1.dp.toPx() * scale).coerceAtLeast(1f),
        center = Offset(center.x + s * 0.62f, center.y - s * 0.18f),
    )
}
