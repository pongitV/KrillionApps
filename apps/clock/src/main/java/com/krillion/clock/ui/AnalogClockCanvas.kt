package com.krillion.clock.ui

import androidx.compose.foundation.Canvas
import com.krillion.core.designsystem.components.krillionCanvasSemantics
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.time.ZonedDateTime
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Mostrador analógico customizado com ponteiros em tempo real seguindo as cores do tema ativo.
 */
@Composable
fun AnalogClockCanvas(
    time: ZonedDateTime,
    modifier: Modifier = Modifier,
    size: Dp = 188.dp,
) {
    val ringColor = MaterialTheme.colorScheme.outlineVariant
    val tickColor = MaterialTheme.colorScheme.onSurfaceVariant
    val hourMinuteColor = MaterialTheme.colorScheme.onSurface
    val secondColor = MaterialTheme.colorScheme.primary

    Canvas(modifier = modifier.size(size).krillionCanvasSemantics(com.krillion.core.designsystem.locale.appString(com.krillion.clock.R.string.cd_analog_clock))) {
        val radius = this.size.minDimension / 2f
        val center = Offset(this.size.width / 2f, this.size.height / 2f)

        drawCircle(
            color = ringColor,
            radius = radius - 3.dp.toPx(),
            style = Stroke(width = 2.dp.toPx()),
        )

        // Marcações das 12 horas
        for (index in 0 until 12) {
            val angle = ((index * 30f) - 90f) * (PI / 180f)
            val isMajor = index % 3 == 0
            val innerR = radius - if (isMajor) 14.dp.toPx() else 9.dp.toPx()
            val outerR = radius - 5.dp.toPx()
            drawLine(
                color = if (isMajor) secondColor else tickColor,
                start = Offset(
                    x = center.x + (innerR * cos(angle)).toFloat(),
                    y = center.y + (innerR * sin(angle)).toFloat(),
                ),
                end = Offset(
                    x = center.x + (outerR * cos(angle)).toFloat(),
                    y = center.y + (outerR * sin(angle)).toFloat(),
                ),
                strokeWidth = if (isMajor) 2.6.dp.toPx() else 1.4.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }

        val second = time.second.toFloat()
        val minute = time.minute + second / 60f
        val hour = (time.hour % 12) + minute / 60f

        val hourAngle = (hour * 30f - 90f) * (PI / 180f)
        val minuteAngle = (minute * 6f - 90f) * (PI / 180f)
        val secondAngle = (second * 6f - 90f) * (PI / 180f)

        // Ponteiro das horas
        drawLine(
            color = hourMinuteColor,
            start = center,
            end = Offset(
                x = center.x + (radius * 0.48f * cos(hourAngle)).toFloat(),
                y = center.y + (radius * 0.48f * sin(hourAngle)).toFloat(),
            ),
            strokeWidth = 5.dp.toPx(),
            cap = StrokeCap.Round,
        )

        // Ponteiro dos minutos
        drawLine(
            color = hourMinuteColor,
            start = center,
            end = Offset(
                x = center.x + (radius * 0.70f * cos(minuteAngle)).toFloat(),
                y = center.y + (radius * 0.70f * sin(minuteAngle)).toFloat(),
            ),
            strokeWidth = 3.2.dp.toPx(),
            cap = StrokeCap.Round,
        )

        // Ponteiro dos segundos na cor primária do tema
        drawLine(
            color = secondColor,
            start = center,
            end = Offset(
                x = center.x + (radius * 0.78f * cos(secondAngle)).toFloat(),
                y = center.y + (radius * 0.78f * sin(secondAngle)).toFloat(),
            ),
            strokeWidth = 1.8.dp.toPx(),
            cap = StrokeCap.Round,
        )

        drawCircle(
            color = secondColor,
            radius = 4.5.dp.toPx(),
            center = center,
        )
    }
}
