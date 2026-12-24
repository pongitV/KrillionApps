package com.krillion.notes.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.BorderColor
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.krillion.core.designsystem.locale.appString
import com.krillion.core.designsystem.theme.LocalKrillionIsDark
import com.krillion.notes.R
import com.krillion.notes.model.DrawingStroke
import com.krillion.notes.model.DrawingTool
import com.krillion.notes.model.StrokePoint
import kotlin.math.hypot

val DRAWING_PALETTE: List<Long> = listOf(
    0xFFFF7A22L, // Krillion Orange
    0xFFFFFFFFL, // Pure White
    0xFF16110FL, // Deep Charcoal
    0xFFE53935L, // Crimson
    0xFF1E88E5L, // Cobalt Blue
    0xFF43A047L, // Emerald
    0xFFFDD835L, // Sun Yellow
    0xFF8E24AAL, // Violet
)

/**
 * Interactive vector sketching canvas supporting Pen, Highlighter, Marker, and stroke Eraser.
 * Coordinates are stored normalized (`0f..1f`) so sketches render identically across screens and PDF.
 */
@Composable
fun DrawingCanvas(
    strokes: List<DrawingStroke>,
    selectedTool: DrawingTool,
    selectedColorArgb: Long,
    strokeWidthRatio: Float,
    interactive: Boolean,
    onStrokesChanged: (List<DrawingStroke>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val activePoints = remember { mutableStateListOf<StrokePoint>() }
    val isDark = LocalKrillionIsDark.current

    val pointerModifier = if (!interactive) {
        Modifier
    } else {
        Modifier
            .pointerInput(selectedTool, selectedColorArgb, strokeWidthRatio, strokes) {
                detectTapGestures { offset ->
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    val h = size.height.toFloat().coerceAtLeast(1f)
                    val pt = StrokePoint((offset.x / w).coerceIn(0f, 1f), (offset.y / h).coerceIn(0f, 1f))
                    if (selectedTool == DrawingTool.ERASER) {
                        val remaining = strokes.filterNot { isNearStroke(pt, it) }
                        if (remaining.size != strokes.size) {
                            onStrokesChanged(remaining)
                        }
                    } else {
                        val dotStroke = DrawingStroke(
                            tool = selectedTool,
                            colorArgb = selectedColorArgb,
                            widthRatio = strokeWidthRatio,
                            points = listOf(pt),
                        )
                        onStrokesChanged(strokes + dotStroke)
                    }
                }
            }
            .pointerInput(selectedTool, selectedColorArgb, strokeWidthRatio, strokes) {
                var currentList = strokes
                detectDragGestures(
                    onDragStart = { offset ->
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        val h = size.height.toFloat().coerceAtLeast(1f)
                        val pt = StrokePoint((offset.x / w).coerceIn(0f, 1f), (offset.y / h).coerceIn(0f, 1f))
                        if (selectedTool == DrawingTool.ERASER) {
                            currentList = strokes.filterNot { isNearStroke(pt, it) }
                            if (currentList.size != strokes.size) {
                                onStrokesChanged(currentList)
                            }
                        } else {
                            activePoints.clear()
                            activePoints.add(pt)
                        }
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        val h = size.height.toFloat().coerceAtLeast(1f)
                        val pt = StrokePoint(
                            (change.position.x / w).coerceIn(0f, 1f),
                            (change.position.y / h).coerceIn(0f, 1f),
                        )
                        if (selectedTool == DrawingTool.ERASER) {
                            val erased = currentList.filterNot { isNearStroke(pt, it) }
                            if (erased.size != currentList.size) {
                                currentList = erased
                                onStrokesChanged(erased)
                            }
                        } else {
                            val last = activePoints.lastOrNull()
                            if (last == null || hypot(pt.x - last.x, pt.y - last.y) > 0.0025f) {
                                activePoints.add(pt)
                            }
                        }
                    },
                    onDragEnd = {
                        if (selectedTool != DrawingTool.ERASER && activePoints.isNotEmpty()) {
                            val finished = DrawingStroke(
                                tool = selectedTool,
                                colorArgb = selectedColorArgb,
                                widthRatio = strokeWidthRatio,
                                points = activePoints.toList(),
                            )
                            activePoints.clear()
                            onStrokesChanged(strokes + finished)
                        } else {
                            activePoints.clear()
                        }
                    },
                    onDragCancel = {
                        activePoints.clear()
                    },
                )
            }
    }

    Canvas(modifier = modifier.then(pointerModifier)) {
        strokes.forEach { stroke ->
            drawNormalizedStroke(stroke, isDark)
        }
        if (activePoints.isNotEmpty() && selectedTool != DrawingTool.ERASER) {
            drawNormalizedStroke(
                DrawingStroke(
                    tool = selectedTool,
                    colorArgb = selectedColorArgb,
                    widthRatio = strokeWidthRatio,
                    points = activePoints,
                ),
                isDark = isDark,
            )
        }
    }
}

private fun DrawScope.drawNormalizedStroke(stroke: DrawingStroke, isDark: Boolean) {
    if (stroke.points.isEmpty() || stroke.tool == DrawingTool.ERASER) return
    val baseColor = Color(stroke.colorArgb)
    val effectiveColor = when (stroke.tool) {
        DrawingTool.HIGHLIGHTER -> baseColor.copy(alpha = 0.36f)
        DrawingTool.PEN, DrawingTool.MARKER, DrawingTool.ERASER -> {
            // Keep high-contrast strokes if pure black or white matches theme background
            if (!isDark && stroke.colorArgb == 0xFFFFFFFFL) Color(0xFF16110FL)
            else if (isDark && stroke.colorArgb == 0xFF16110FL) Color.White
            else baseColor
        }
    }
    val basePx = (stroke.widthRatio * size.width).coerceAtLeast(2.2f)
    val strokePx = when (stroke.tool) {
        DrawingTool.PEN -> basePx
        DrawingTool.MARKER -> basePx * 1.65f
        DrawingTool.HIGHLIGHTER -> basePx * 2.8f
        DrawingTool.ERASER -> basePx
    }

    if (stroke.points.size == 1) {
        val p = stroke.points.first()
        drawCircle(
            color = effectiveColor,
            radius = strokePx * 0.55f,
            center = Offset(p.x * size.width, p.y * size.height),
        )
        return
    }

    val path = Path().apply {
        val first = stroke.points.first()
        var prevX = first.x * size.width
        var prevY = first.y * size.height
        moveTo(prevX, prevY)
        for (i in 1 until stroke.points.size) {
            val currX = stroke.points[i].x * size.width
            val currY = stroke.points[i].y * size.height
            val midX = (prevX + currX) * 0.5f
            val midY = (prevY + currY) * 0.5f
            quadraticTo(prevX, prevY, midX, midY)
            prevX = currX
            prevY = currY
        }
        lineTo(prevX, prevY)
    }

    drawPath(
        path = path,
        color = effectiveColor,
        style = Stroke(
            width = strokePx,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        ),
    )
}

private fun isNearStroke(point: StrokePoint, stroke: DrawingStroke): Boolean {
    val threshold = (stroke.widthRatio * 2.4f).coerceAtLeast(0.032f)
    return stroke.points.any { p ->
        hypot(point.x - p.x, point.y - p.y) <= threshold
    }
}

@Composable
fun DrawingToolbar(
    selectedTool: DrawingTool,
    onSelectTool: (DrawingTool) -> Unit,
    selectedColorArgb: Long,
    onSelectColor: (Long) -> Unit,
    strokeWidthRatio: Float,
    onWidthChange: (Float) -> Unit,
    canUndo: Boolean,
    canRedo: Boolean,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 2.dp,
        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // Tool chips + Undo/Redo/Clear (sem rolagem horizontal)
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                val tools = listOf(
                    Triple(DrawingTool.PEN, R.string.tool_pen, Icons.Outlined.Edit),
                    Triple(DrawingTool.HIGHLIGHTER, R.string.tool_highlighter, Icons.Outlined.BorderColor),
                    Triple(DrawingTool.MARKER, R.string.tool_marker, Icons.Outlined.Brush),
                    Triple(DrawingTool.ERASER, R.string.tool_eraser, Icons.Outlined.AutoFixHigh),
                )
                tools.forEach { (tool, labelRes, icon) ->
                    FilterChip(
                        selected = selectedTool == tool,
                        onClick = { onSelectTool(tool) },
                        leadingIcon = {
                            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text(appString(labelRes)) },
                    )
                }

                Spacer(modifier = Modifier.width(4.dp))

                IconButton(onClick = onUndo, enabled = canUndo) {
                    Icon(Icons.AutoMirrored.Outlined.Undo, contentDescription = appString(R.string.cd_undo))
                }
                IconButton(onClick = onRedo, enabled = canRedo) {
                    Icon(Icons.AutoMirrored.Outlined.Redo, contentDescription = appString(R.string.cd_redo))
                }
                TextButton(onClick = onClear) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteSweep,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(appString(R.string.btn_clear_canvas))
                }
            }

            // Palette + Size slider
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    DRAWING_PALETTE.forEachIndexed { idx, hex ->
                        val selected = selectedColorArgb == hex && selectedTool != DrawingTool.ERASER
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .semantics { contentDescription = "Color ${idx + 1}" }
                                .clickable {
                                    onSelectColor(hex)
                                    if (selectedTool == DrawingTool.ERASER) onSelectTool(DrawingTool.PEN)
                                },
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                        shape = CircleShape,
                                    ),
                            )
                        }
                    }
                }

                Text(
                    text = appString(R.string.draw_thickness),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Slider(
                    value = strokeWidthRatio,
                    onValueChange = onWidthChange,
                    valueRange = 0.004f..0.024f,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
