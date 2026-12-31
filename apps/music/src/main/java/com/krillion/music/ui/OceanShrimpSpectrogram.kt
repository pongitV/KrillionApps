package com.krillion.music.ui

import androidx.compose.foundation.Canvas
import com.krillion.core.designsystem.components.krillionCanvasSemantics
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.krillion.core.designsystem.theme.LocalKrillionIsDark

/**
 * Espectrograma oceânico estático (ondas sem animação) representando o perfil da faixa,
 * enquanto um cardume de camarões atravessa da esquerda para a direita seguindo estritamente
 * o progresso atual da música (`progressFraction`).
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
    val deepWater = if (isDark) Color(0xFF0A2E6E) else Color(0xFF64B5F6)
    val crestWater = if (isDark) Color(0xFF1A65C2) else Color(0xFFB3E5FC)
    val playedWater = if (isDark) Color(0xFF2186EB) else Color(0xFF29B6F6)
    val foamColor = if (isDark) Color(0xFF7CC4FA).copy(alpha = 0.78f) else Color.White.copy(alpha = 0.90f)
    val shrimpColor = if (isDark) Color(0xFFFF7A33) else Color(0xFF5A5E66)
    val shrimpTailColor = if (isDark) Color(0xFFD94F1E) else Color(0xFF3E4147)
    val progress = progressFraction.coerceIn(0f, 1f)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(92.dp)
            .krillionCanvasSemantics(com.krillion.core.designsystem.locale.appString(com.krillion.music.R.string.cd_playback_spectrogram), "${(progress * 100).toInt()}%")
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val frac = (offset.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                    onSeekFraction(frac)
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val frac = (change.position.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                    onSeekFraction(frac)
                }
            },
    ) {
        val w = size.width
        val h = size.height
        val count = bars.size.coerceAtLeast(1)

        // Onda traseira estática representando a profundidade do espectrograma
        val backPath = Path().apply {
            moveTo(0f, h)
            val steps = 64
            for (i in 0..steps) {
                val t = i.toFloat() / steps.toFloat()
                val barIdx = (t * (count - 1)).toInt().coerceIn(0, count - 1)
                val amp = bars.getOrElse(barIdx) { 0.3f }.coerceIn(0.05f, 1f)
                val y = h - (h * (0.34f + amp * 0.50f))
                lineTo(t * w, y.coerceIn(6f, h - 8f))
            }
            lineTo(w, h)
            close()
        }
        drawPath(
            path = backPath,
            brush = Brush.verticalGradient(colors = listOf(crestWater.copy(alpha = 0.55f), deepWater.copy(alpha = 0.88f))),
        )

        // Onda frontal estática representando o espectrograma
        val frontPath = Path().apply {
            moveTo(0f, h)
            val steps = 72
            for (i in 0..steps) {
                val t = i.toFloat() / steps.toFloat()
                val barIdx = (t * (count - 1)).toInt().coerceIn(0, count - 1)
                val amp = bars.getOrElse(barIdx) { 0.35f }.coerceIn(0.05f, 1f)
                val y = h - (h * (0.24f + amp * 0.52f))
                lineTo(t * w, y.coerceIn(10f, h - 4f))
            }
            lineTo(w, h)
            close()
        }
        val split = progress.coerceIn(0.005f, 0.995f)
        drawPath(
            path = frontPath,
            brush = Brush.horizontalGradient(
                colorStops = arrayOf(
                    0f to playedWater.copy(alpha = 0.94f),
                    split to playedWater.copy(alpha = 0.94f),
                    (split + 0.004f).coerceAtMost(1f) to deepWater.copy(alpha = 0.88f),
                    1f to deepWater.copy(alpha = 0.88f),
                ),
            ),
        )

        // Linha estática de espuma na crista da onda
        val crestStroke = Path().apply {
            val steps = 72
            for (i in 0..steps) {
                val t = i.toFloat() / steps.toFloat()
                val barIdx = (t * (count - 1)).toInt().coerceIn(0, count - 1)
                val amp = bars.getOrElse(barIdx) { 0.35f }.coerceIn(0.05f, 1f)
                val y = (h - (h * (0.24f + amp * 0.52f))).coerceIn(10f, h - 4f)
                if (i == 0) moveTo(t * w, y) else lineTo(t * w, y)
            }
        }
        drawPath(crestStroke, color = foamColor, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))

        // Cardume em linha/grupo seguindo estritamente o progresso da música (0..1)
        val headX = progress * w
        val pod = listOf(
            Triple(0.dp.toPx(), 0.72f, 1.05f),
            Triple((-18).dp.toPx(), 0.64f, 0.88f),
            Triple((-34).dp.toPx(), 0.80f, 0.82f),
            Triple((-52).dp.toPx(), 0.70f, 0.78f),
            Triple((-68).dp.toPx(), 0.79f, 0.72f),
            Triple((-86).dp.toPx(), 0.68f, 0.66f),
        )
        clipRect(0f, 0f, w, h) {
            pod.forEachIndexed { idx, (offsetPx, depthFrac, scale) ->
                val cx = headX + offsetPx
                if (cx < -16.dp.toPx() || cx > w + 16.dp.toPx()) return@forEachIndexed
                val barIdx = ((cx / w.coerceAtLeast(1f)).coerceIn(0f, 1f) * (count - 1)).toInt().coerceIn(0, count - 1)
                val amp = bars.getOrElse(barIdx) { 0.35f }.coerceIn(0.05f, 1f)
                val crestY = (h - (h * (0.24f + amp * 0.52f))).coerceIn(10f, h - 18.dp.toPx())
                val cy = (h * depthFrac).coerceIn(crestY + 10.dp.toPx(), h - 10.dp.toPx())
                val alpha = if (idx == 0) 1f else (0.94f - idx * 0.08f).coerceAtLeast(0.55f)
                drawShrimp(
                    center = Offset(cx, cy),
                    scale = scale * (if (isPlaying) 1.04f else 0.96f),
                    color = shrimpColor.copy(alpha = alpha),
                    tailColor = shrimpTailColor.copy(alpha = alpha),
                )
            }
        }
    }
}

private fun DrawScope.drawShrimp(
    center: Offset,
    scale: Float,
    color: Color,
    tailColor: Color,
) {
    val s = 7.dp.toPx() * scale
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
    val tail = Path().apply {
        moveTo(center.x - s * 0.82f, center.y + s * 0.15f)
        lineTo(center.x - s * 1.25f, center.y - s * 0.05f)
        lineTo(center.x - s * 1.18f, center.y + s * 0.45f)
        close()
    }
    drawPath(tail, color = tailColor.copy(alpha = 0.92f))
    drawLine(
        color = tailColor.copy(alpha = 0.88f),
        start = Offset(center.x + s * 0.82f, center.y - s * 0.15f),
        end = Offset(center.x + s * 1.45f, center.y - s * 0.55f),
        strokeWidth = 1.dp.toPx(),
        cap = StrokeCap.Round,
    )
    drawLine(
        color = tailColor.copy(alpha = 0.78f),
        start = Offset(center.x + s * 0.82f, center.y - s * 0.05f),
        end = Offset(center.x + s * 1.38f, center.y - s * 0.15f),
        strokeWidth = 1.dp.toPx(),
        cap = StrokeCap.Round,
    )
    drawCircle(
        color = Color(0xFF111111),
        radius = (1.1.dp.toPx() * scale).coerceAtLeast(1f),
        center = Offset(center.x + s * 0.62f, center.y - s * 0.18f),
    )
}
