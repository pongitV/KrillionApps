package com.krillion.notes.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.krillion.core.designsystem.theme.LocalKrillionIsDark
import com.krillion.notes.model.NoteTint
import com.krillion.notes.model.PageTemplate

@Composable
fun NoteTint.resolvedColor(): Color {
    val isDark = LocalKrillionIsDark.current
    return Color(if (isDark) darkHex else lightHex)
}

/**
 * Draws paper background patterns (Blank, Ruled, Grid, Dotted, Cornell) harmonized
 * to the active dark/light mode and note paper tint.
 */
@Composable
fun PageBackgroundCanvas(
    template: PageTemplate,
    tint: NoteTint,
    modifier: Modifier = Modifier,
    spacing: Dp = 28.dp,
) {
    val isDark = LocalKrillionIsDark.current
    val bgColor = tint.resolvedColor()
    val guideColor = if (isDark) {
        Color.White.copy(alpha = 0.085f)
    } else {
        Color.Black.copy(alpha = 0.085f)
    }
    val accentRuleColor = Color(0xFFFF7A22).copy(alpha = if (isDark) 0.34f else 0.40f)

    Canvas(modifier = modifier) {
        drawRect(color = bgColor)
        if (template == PageTemplate.BLANK) return@Canvas

        val step = spacing.toPx().coerceAtLeast(8f)
        val w = size.width
        val h = size.height

        when (template) {
            PageTemplate.BLANK -> Unit
            PageTemplate.RULED -> {
                var y = step
                while (y < h) {
                    drawLine(
                        color = guideColor,
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.dp.toPx(),
                    )
                    y += step
                }
            }
            PageTemplate.GRID -> {
                var x = step
                while (x < w) {
                    drawLine(
                        color = guideColor,
                        start = Offset(x, 0f),
                        end = Offset(x, h),
                        strokeWidth = 0.9.dp.toPx(),
                    )
                    x += step
                }
                var y = step
                while (y < h) {
                    drawLine(
                        color = guideColor,
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 0.9.dp.toPx(),
                    )
                    y += step
                }
            }
            PageTemplate.DOTTED -> {
                val dotRadius = 1.3.dp.toPx()
                var x = step * 0.7f
                while (x < w) {
                    var y = step * 0.7f
                    while (y < h) {
                        drawCircle(
                            color = guideColor.copy(alpha = guideColor.alpha * 1.6f),
                            radius = dotRadius,
                            center = Offset(x, y),
                        )
                        y += step
                    }
                    x += step
                }
            }
            PageTemplate.CORNELL -> {
                val headerY = (h * 0.14f).coerceAtLeast(step * 1.4f)
                val summaryY = (h * 0.84f).coerceAtLeast(headerY + step * 2f)
                val cueX = w * 0.28f

                drawLine(
                    color = accentRuleColor,
                    start = Offset(0f, headerY),
                    end = Offset(w, headerY),
                    strokeWidth = 1.5.dp.toPx(),
                )
                drawLine(
                    color = accentRuleColor,
                    start = Offset(cueX, headerY),
                    end = Offset(cueX, summaryY),
                    strokeWidth = 1.5.dp.toPx(),
                )
                drawLine(
                    color = accentRuleColor,
                    start = Offset(0f, summaryY),
                    end = Offset(w, summaryY),
                    strokeWidth = 1.5.dp.toPx(),
                )

                var y = headerY + step
                while (y < summaryY) {
                    drawLine(
                        color = guideColor,
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.dp.toPx(),
                    )
                    y += step
                }
            }
        }
    }
}
