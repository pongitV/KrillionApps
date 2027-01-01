package com.krillion.cleaner.ui

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.geometry.Offset
import androidx.compose.runtime.key
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.IconButton
import androidx.compose.material3.TextButton
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.krillion.cleaner.R
import com.krillion.core.designsystem.locale.appString
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.krillion.cleaner.data.CleanerFileThumbnail
import com.krillion.cleaner.data.cleanerCategoryColor
import com.krillion.cleaner.model.CleanerRulesEngine
import com.krillion.cleaner.model.StorageTreeNode
import kotlin.math.roundToInt

internal data class MapViewport(val zoom: Double = 1.0, val x: Double = 0.0, val y: Double = 0.0) {
    fun transform(bounds: Offset, focal: Offset, pan: Offset, factor: Float): MapViewport {
        if (!factor.isFinite() || factor <= 0f) return this
        val next = (zoom * factor).coerceAtLeast(1.0)
        if (next == 1.0) return MapViewport()
        if (!(next * maxOf(1f, bounds.x, bounds.y)).isFinite()) return this
        fun shift(origin: Double, anchor: Float, delta: Float, extent: Float): Double {
            val moved = anchor + (origin - anchor) * (next / zoom) + delta
            return moved.coerceIn(extent * (1.0 - next), 0.0)
        }
        return MapViewport(next, shift(x, focal.x, pan.x, bounds.x), shift(y, focal.y, pan.y, bounds.y))
    }

    fun label(): String = if (zoom < 1_000_000.0) "${(zoom * 100).roundToInt()}%"
        else "%.2e%%".format(zoom * 100)
}

internal data class TreemapRect(
    val node: StorageTreeNode,
    val x: Double,
    val y: Double,
    val w: Double,
    val h: Double,
) {
    // Project shared edges before rounding so adjacent tiles stay aligned at fractional zoom.
    fun visibleBounds(view: MapViewport, width: Int, height: Int): IntRect? {
        fun px(value: Double) = (value * view.zoom + view.x).roundToInt().coerceIn(0, width)
        fun py(value: Double) = (value * view.zoom + view.y).roundToInt().coerceIn(0, height)
        val left = px(x)
        val top = py(y)
        val right = px(x + w)
        val bottom = py(y + h)
        if (right <= left || bottom <= top) return null
        return IntRect(left, top, right, bottom)
    }
}

internal enum class TileDetail { COLOR, NAME, SIZE, SHARE }

internal fun tileDetail(widthDp: Float, heightDp: Float, fontScale: Float): TileDetail = when {
    widthDp >= 94f * fontScale && heightDp >= 78f * fontScale -> TileDetail.SHARE
    widthDp >= 50f * fontScale && heightDp >= 42f * fontScale -> TileDetail.SIZE
    widthDp >= 34f * fontScale && heightDp >= 24f * fontScale -> TileDetail.NAME
    else -> TileDetail.COLOR
}

private fun categoryColor(cat: String): Color = cleanerCategoryColor(cat)

/**
 * Computes proportional binary/slice-and-dice squarified treemap rectangles (WizTree style).
 */
internal fun layoutTreemap(
    nodes: List<StorageTreeNode>,
    x: Double,
    y: Double,
    w: Double,
    h: Double,
): List<TreemapRect> {
    val valid = nodes.filter { it.sizeBytes > 0L }.sortedByDescending { it.sizeBytes }
    if (valid.isEmpty() || w <= 0f || h <= 0f) return emptyList()
    if (valid.size == 1) return listOf(TreemapRect(valid.first(), x, y, w, h))

    val total = valid.sumOf { it.sizeBytes }.toDouble()
    var acc = 0.0
    var splitIdx = 1
    for (i in valid.indices) {
        acc += valid[i].sizeBytes.toDouble()
        splitIdx = i + 1
        if (acc >= total * 0.5 || i == valid.lastIndex - 1) break
    }
    val leftGroup = valid.subList(0, splitIdx)
    val rightGroup = valid.subList(splitIdx, valid.size)
    val ratio = (leftGroup.sumOf { it.sizeBytes }.toDouble() / total).coerceIn(0.08, 0.92)

    return if (w >= h) {
        val leftW = w * ratio
        layoutTreemap(leftGroup, x, y, leftW, h) + layoutTreemap(rightGroup, x + leftW, y, w - leftW, h)
    } else {
        val topH = h * ratio
        layoutTreemap(leftGroup, x, y, w, topH) + layoutTreemap(rightGroup, x, y + topH, w, h - topH)
    }
}

/**
 * Interactive WizTree-style storage treemap with breadcrumb drill-down, proportional tiles,
 * real thumbnails, and Files-style hold-to-select support.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WizTreeStorageMap(
    root: StorageTreeNode,
    selectedPaths: Set<String>,
    onToggleSelect: (String) -> Unit,
    onInspectNode: (StorageTreeNode) -> Unit,
    modifier: Modifier = Modifier,
) {
    var stack by remember(root) { mutableStateOf(listOf(root)) }
    val current = stack.lastOrNull() ?: root
    val visibleChildren = remember(current) { current.children.filter { it.sizeBytes > 0L } }
    val density = LocalDensity.current

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Breadcrumb bar
        LazyRow(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        ) {
            itemsIndexed(stack) { idx, node ->
                val isLast = idx == stack.lastIndex
                Surface(
                    onClick = { if (!isLast) stack = stack.take(idx + 1) },
                    shape = RoundedCornerShape(999.dp),
                    color = if (isLast) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                ) {
                    Text(
                        text = node.name,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isLast) FontWeight.Bold else FontWeight.Medium,
                        color = if (isLast) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
                if (!isLast) {
                    Icon(
                        Icons.Outlined.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }

        var viewport by remember(current.path) { mutableStateOf(MapViewport()) }
        var bounds by remember { mutableStateOf(Offset.Zero) }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            fun step(factor: Float) {
                viewport = viewport.transform(bounds, bounds / 2f, Offset.Zero, factor)
            }
            IconButton(enabled = viewport.zoom > 1.0, onClick = { step(1f / 1.5f) }) {
                Icon(Icons.Outlined.Remove, appString(R.string.map_zoom_out))
            }
            val resetLabel = appString(R.string.map_reset)
            TextButton(
                onClick = { viewport = MapViewport() },
                modifier = Modifier.semantics { contentDescription = resetLabel },
            ) { Text(viewport.label(), maxLines = 1) }
            IconButton(onClick = { step(1.5f) }) {
                Icon(Icons.Outlined.Add, appString(R.string.map_zoom_in))
            }
        }

        // Proportional treemap visualization
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .padding(horizontal = 16.dp),
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize().padding(3.dp)) {
                val widthPx = with(density) { maxWidth.toPx() }
                val heightPx = with(density) { maxHeight.toPx() }
                val rects = remember(visibleChildren, widthPx, heightPx) {
                    layoutTreemap(visibleChildren, 0.0, 0.0, widthPx.toDouble(), heightPx.toDouble())
                }
                Box(
                    Modifier.fillMaxSize().clipToBounds()
                        .pointerInput(current.path, widthPx, heightPx) {
                            bounds = Offset(widthPx, heightPx)
                            viewport = viewport.transform(bounds, Offset.Zero, Offset.Zero, 1f)
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                var drag = Offset.Zero
                                var transforming = false
                                do {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    if (event.changes.any { it.isConsumed }) break
                                    val pan = event.calculatePan()
                                    drag += pan
                                    if (event.changes.count { it.pressed } > 1 ||
                                        (viewport.zoom > 1.0 && drag.getDistance() > viewConfiguration.touchSlop)
                                    ) transforming = true
                                    if (transforming) {
                                        val focal = event.calculateCentroid(useCurrent = false)
                                        if (focal != Offset.Unspecified) {
                                            viewport = viewport.transform(bounds, focal, pan, event.calculateZoom())
                                        }
                                        event.changes.forEach { it.consume() }
                                    }
                                } while (event.changes.any { it.pressed })
                            }
                        },
                ) {
                    rects.forEach { rect ->
                        val area = rect.visibleBounds(viewport, widthPx.roundToInt(), heightPx.roundToInt())
                            ?: return@forEach
                        key(rect.node.path) {
                            val wDp = with(density) { area.width.toDp() }
                            val hDp = with(density) { area.height.toDp() }
                            val detail = tileDetail(wDp.value, hDp.value, density.fontScale)
                            val tiny = minOf(wDp, hDp) < 10.dp
                            val fillColor = if (rect.node.isDirectory) {
                                val dominant = rect.node.children.firstOrNull()?.category ?: rect.node.category
                                categoryColor(dominant)
                            } else {
                                categoryColor(rect.node.category)
                            }
                            val tileSelected = rect.node.path in selectedPaths
                            Box(
                                modifier = Modifier
                                    .absoluteOffset { IntOffset(area.left, area.top) }
                                    .size(wDp, hDp)
                                    .padding(if (tiny) 0.dp else 1.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(fillColor.copy(alpha = if (tileSelected) 1f else 0.88f))
                                    .border(
                                        width = if (tileSelected) 2.dp else 1.dp,
                                        color = if (tileSelected) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.35f),
                                        shape = RoundedCornerShape(6.dp),
                                    )
                                    .combinedClickable(
                                        onClick = {
                                            when {
                                                selectedPaths.isNotEmpty() -> onToggleSelect(rect.node.path)
                                                rect.node.isDirectory && rect.node.children.isNotEmpty() -> stack = stack + rect.node
                                                else -> onInspectNode(rect.node)
                                            }
                                        },
                                        onLongClick = { onToggleSelect(rect.node.path) },
                                    )
                                    .padding(if (detail == TileDetail.NAME) 2.dp else 4.dp),
                            ) {
                                if (detail != TileDetail.COLOR) {
                                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                        Text(
                                            text = rect.node.name,
                                            color = Color.White,
                                            fontSize = if (detail == TileDetail.SHARE) 13.sp else 10.sp,
                                            lineHeight = if (detail == TileDetail.SHARE) 16.sp else 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = if (detail == TileDetail.SHARE) 2 else 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (detail >= TileDetail.SIZE) {
                                            Text(
                                                text = CleanerRulesEngine.formatBytes(rect.node.sizeBytes),
                                                color = Color.White,
                                                fontSize = if (detail == TileDetail.SHARE) 12.sp else 10.sp,
                                                lineHeight = 14.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        if (detail == TileDetail.SHARE) {
                                            val share = 100.0 * rect.node.sizeBytes / current.sizeBytes.coerceAtLeast(1)
                                            Text(
                                                text = "%.1f%%".format(share),
                                                color = Color.White.copy(alpha = 0.9f),
                                                fontSize = 11.sp,
                                                lineHeight = 14.sp,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Breakdown rows for current folder
        current.children.filter { it.sizeBytes > 0L }.take(18).forEach { child ->
            val pct = if (current.sizeBytes > 0L) (child.sizeBytes.toFloat() / current.sizeBytes * 100f) else 0f
            val isSelected = child.path in selectedPaths
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isSelected) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                },
                border = BorderStroke(
                    width = if (isSelected) 1.5.dp else 1.dp,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .combinedClickable(
                        onClick = {
                            when {
                                selectedPaths.isNotEmpty() -> onToggleSelect(child.path)
                                child.isDirectory && child.children.isNotEmpty() -> stack = stack + child
                                else -> onInspectNode(child)
                            }
                        },
                        onLongClick = { onToggleSelect(child.path) },
                    ),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CleanerFileThumbnail(
                        path = child.path,
                        fileName = child.name,
                        category = child.category,
                        lastModifiedMs = 0L,
                        isDirectory = child.isDirectory,
                        size = 42.dp,
                        selected = isSelected,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(child.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            text = "${CleanerRulesEngine.formatBytes(child.sizeBytes)} • ${"%.1f".format(pct)}%",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (child.isDirectory) {
                        Icon(
                            Icons.Outlined.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
