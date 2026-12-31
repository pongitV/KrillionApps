package com.krillion.calculator.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import com.krillion.core.designsystem.components.krillionCanvasSemantics
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material.icons.outlined.ZoomOut
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.krillion.calculator.R
import com.krillion.calculator.data.HistoryEntry
import com.krillion.calculator.engine.MathParser
import com.krillion.calculator.engine.containsVariable
import com.krillion.calculator.engine.evaluate
import com.krillion.calculator.engine.formatNumber
import com.krillion.core.designsystem.components.KrillionEmptyState
import com.krillion.core.designsystem.locale.appString
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

@Composable
fun GraphsScreen(
    history: List<HistoryEntry>,
    expression: String,
    onImportFromHistory: () -> Unit,
    onGoToCalculate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val parsedExpr = remember(expression) {
        if (expression.isBlank()) {
            null
        } else {
            runCatching { MathParser.parse(expression) }.getOrNull()
        }
    }

    var centerX by rememberSaveable { mutableFloatStateOf(0f) }
    var centerY by rememberSaveable { mutableFloatStateOf(0f) }
    var halfSpanX by rememberSaveable { mutableFloatStateOf(10f) }
    var inspectFraction by rememberSaveable { mutableFloatStateOf(0.5f) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Current equation from main Calculate tab + Import from history button
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (expression.isBlank()) {
                            appString(R.string.graphs_prompt_title)
                        } else {
                            appString(R.string.graphs_selected_eq, expression)
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (parsedExpr != null && !parsedExpr.containsVariable("x")) {
                        Text(
                            text = appString(R.string.graphs_constant_hint, formatNumber(parsedExpr.evaluate())),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                OutlinedButton(onClick = onImportFromHistory) {
                    Icon(
                        imageVector = Icons.Outlined.History,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(appString(R.string.graphs_import_history))
                }
            }
        }

        if (expression.isBlank()) {
            if (history.isEmpty()) {
                KrillionEmptyState(
                    icon = Icons.AutoMirrored.Outlined.ShowChart,
                    title = appString(R.string.graphs_prompt_title),
                    subtitle = appString(R.string.graphs_no_history_subtitle),
                    actionLabel = appString(R.string.graphs_go_calculate),
                    onAction = onGoToCalculate,
                    modifier = Modifier.weight(1f),
                )
            } else {
                KrillionEmptyState(
                    icon = Icons.Outlined.History,
                    title = appString(R.string.graphs_prompt_title),
                    subtitle = appString(R.string.graphs_prompt_subtitle),
                    actionLabel = appString(R.string.graphs_import_history),
                    onAction = onImportFromHistory,
                    modifier = Modifier.weight(1f),
                )
            }
            return
        }

        if (parsedExpr == null) {
            KrillionEmptyState(
                icon = Icons.AutoMirrored.Outlined.ShowChart,
                title = appString(R.string.calc_invalid_expr),
                subtitle = expression,
                actionLabel = appString(R.string.graphs_go_calculate),
                onAction = onGoToCalculate,
                modifier = Modifier.weight(1f),
            )
            return
        }

        val inspectX = (centerX - halfSpanX) + inspectFraction * (2f * halfSpanX)
        val inspectY = remember(parsedExpr, inspectX) { parsedExpr.evaluate(x = inspectX.toDouble()) }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            FunctionPlotCanvas(
                evaluate = { x -> parsedExpr.evaluate(x = x) },
                centerX = centerX,
                centerY = centerY,
                halfSpanX = halfSpanX,
                inspectX = inspectX,
                inspectY = inspectY.toFloat(),
                onPan = { dxUnits, dyUnits ->
                    centerX -= dxUnits
                    centerY += dyUnits
                },
            )
        }

        // Inspect slider + zoom controls
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(14.dp),
                )
                .padding(horizontal = 14.dp, vertical = 8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = appString(
                        R.string.graphs_inspect_label,
                        formatNumber(inspectX.toDouble()),
                        formatNumber(inspectY),
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilledTonalIconButton(
                        onClick = { halfSpanX = (halfSpanX * 0.65f).coerceAtLeast(0.5f) },
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ZoomIn,
                            contentDescription = appString(R.string.graphs_zoom_in),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    FilledTonalIconButton(
                        onClick = { halfSpanX = (halfSpanX / 0.65f).coerceAtMost(500f) },
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ZoomOut,
                            contentDescription = appString(R.string.graphs_zoom_out),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    FilledTonalIconButton(
                        onClick = {
                            centerX = 0f
                            centerY = 0f
                            halfSpanX = 10f
                            inspectFraction = 0.5f
                        },
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CenterFocusStrong,
                            contentDescription = appString(R.string.graphs_reset_view),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            Slider(
                value = inspectFraction,
                onValueChange = { inspectFraction = it },
                valueRange = 0f..1f,
            )
        }
    }
}

@Composable
private fun FunctionPlotCanvas(
    evaluate: (Double) -> Double,
    centerX: Float,
    centerY: Float,
    halfSpanX: Float,
    inspectX: Float,
    inspectY: Float,
    onPan: (dxUnits: Float, dyUnits: Float) -> Unit,
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    val axisColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val curveColor = Color(0xFFFF7A22)
    val inspectDotColor = MaterialTheme.colorScheme.primary
    val textMeasurer: TextMeasurer = rememberTextMeasurer()

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(16.dp))
            .krillionCanvasSemantics(com.krillion.core.designsystem.locale.appString(com.krillion.calculator.R.string.cd_graph_plot))
            .pointerInput(halfSpanX) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    val width = size.width.toFloat().coerceAtLeast(1f)
                    val unitsPerPx = (2f * halfSpanX) / width
                    onPan(dragAmount.x * unitsPerPx, dragAmount.y * unitsPerPx)
                }
            },
    ) {
        val width = size.width
        val height = size.height
        if (width <= 0f || height <= 0f) return@Canvas

        val minX = centerX - halfSpanX
        val maxX = centerX + halfSpanX
        val aspect = height / width
        val halfSpanY = halfSpanX * aspect
        val minY = centerY - halfSpanY
        val maxY = centerY + halfSpanY

        fun toScreenX(x: Float): Float = ((x - minX) / (maxX - minX)) * width
        fun toScreenY(y: Float): Float = height - ((y - minY) / (maxY - minY)) * height

        val rawStep = (2f * halfSpanX) / 6f
        val mag = 10.0.pow(floor(log10(rawStep.toDouble()))).toFloat()
        val norm = rawStep / mag
        val gridStep = when {
            norm < 1.5f -> 1f * mag
            norm < 3.5f -> 2f * mag
            norm < 7.5f -> 5f * mag
            else -> 10f * mag
        }

        val labelStyle = TextStyle(
            color = labelColor,
            fontSize = 10.sp,
        )

        val axisXScreen = toScreenY(0f).coerceIn(14f, height - 18f)
        val axisYScreen = toScreenX(0f).coerceIn(14f, width - 28f)

        val startGx = ceil(minX / gridStep) * gridStep
        var gx = startGx
        while (gx <= maxX) {
            val sx = toScreenX(gx)
            drawLine(
                color = gridColor,
                start = Offset(sx, 0f),
                end = Offset(sx, height),
                strokeWidth = 1.dp.toPx(),
            )
            if (abs(gx) > gridStep * 0.1f) {
                val label = formatNumber(gx.toDouble())
                val result = textMeasurer.measure(label, labelStyle)
                drawText(
                    textLayoutResult = result,
                    topLeft = Offset(
                        (sx - result.size.width / 2f).coerceIn(2f, width - result.size.width - 2f),
                        (axisXScreen + 4f).coerceAtMost(height - result.size.height - 2f),
                    ),
                )
            }
            gx += gridStep
        }

        val startGy = ceil(minY / gridStep) * gridStep
        var gy = startGy
        while (gy <= maxY) {
            val sy = toScreenY(gy)
            drawLine(
                color = gridColor,
                start = Offset(0f, sy),
                end = Offset(width, sy),
                strokeWidth = 1.dp.toPx(),
            )
            if (abs(gy) > gridStep * 0.1f) {
                val label = formatNumber(gy.toDouble())
                val result = textMeasurer.measure(label, labelStyle)
                drawText(
                    textLayoutResult = result,
                    topLeft = Offset(
                        (axisYScreen + 5f).coerceAtMost(width - result.size.width - 2f),
                        (sy - result.size.height / 2f).coerceIn(2f, height - result.size.height - 2f),
                    ),
                )
            }
            gy += gridStep
        }

        if (0f in minY..maxY) {
            val sy0 = toScreenY(0f)
            drawLine(
                color = axisColor,
                start = Offset(0f, sy0),
                end = Offset(width, sy0),
                strokeWidth = 1.5.dp.toPx(),
            )
        }
        if (0f in minX..maxX) {
            val sx0 = toScreenX(0f)
            drawLine(
                color = axisColor,
                start = Offset(sx0, 0f),
                end = Offset(sx0, height),
                strokeWidth = 1.5.dp.toPx(),
            )
        }

        val path = Path()
        var started = false
        var prevScreenY = 0f
        val samples = (width / 2f).toInt().coerceIn(220, 600)
        val maxJumpPx = height * 1.4f

        for (i in 0..samples) {
            val t = i.toFloat() / samples
            val xVal = minX + t * (maxX - minX)
            val yVal = evaluate(xVal.toDouble())
            if (yVal.isFinite() && abs(yVal) < 1e7) {
                val sx = t * width
                val sy = toScreenY(yVal.toFloat())
                if (!started || abs(sy - prevScreenY) > maxJumpPx) {
                    path.moveTo(sx, sy)
                    started = true
                } else {
                    path.lineTo(sx, sy)
                }
                prevScreenY = sy
            } else {
                started = false
            }
        }

        drawPath(
            path = path,
            color = curveColor,
            style = Stroke(
                width = 2.8.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )

        if (inspectY.isFinite() && abs(inspectY) < 1e7f) {
            val ix = toScreenX(inspectX)
            val iy = toScreenY(inspectY)
            drawLine(
                color = inspectDotColor.copy(alpha = 0.35f),
                start = Offset(ix, 0f),
                end = Offset(ix, height),
                strokeWidth = 1.dp.toPx(),
            )
            if (iy in -20f..(height + 20f)) {
                drawCircle(
                    color = Color.White,
                    radius = 6.dp.toPx(),
                    center = Offset(ix, iy),
                )
                drawCircle(
                    color = inspectDotColor,
                    radius = 4.2.dp.toPx(),
                    center = Offset(ix, iy),
                )
            }
        }
    }
}
