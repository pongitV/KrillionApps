package com.krillion.cleaner.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.InsertDriveFile
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.krillion.cleaner.model.CleanerRulesEngine
import com.krillion.cleaner.model.StorageTreeNode
import kotlin.math.roundToInt

private data class TreemapRect(
    val node: StorageTreeNode,
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
)

private fun categoryColor(cat: String): Color = when (cat) {
    "Videos" -> Color(0xFF2563EB)
    "Images" -> Color(0xFF059669)
    "Audio" -> Color(0xFF7C3AED)
    "APKs" -> Color(0xFFDC2626)
    "Documents" -> Color(0xFFD97706)
    "Archives" -> Color(0xFF0891B2)
    "Cache" -> Color(0xFFEA580C)
    "Android" -> Color(0xFF475569)
    "Folder" -> Color(0xFF334155)
    else -> Color(0xFF52525B)
}

/**
 * Computes proportional binary/slice-and-dice squarified treemap rectangles (WizTree style).
 */
private fun layoutTreemap(
    nodes: List<StorageTreeNode>,
    x: Float,
    y: Float,
    w: Float,
    h: Float,
): List<TreemapRect> {
    val valid = nodes.filter { it.sizeBytes > 0L }.sortedByDescending { it.sizeBytes }
    if (valid.isEmpty() || w <= 2f || h <= 2f) return emptyList()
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
    val ratio = (leftGroup.sumOf { it.sizeBytes }.toDouble() / total).toFloat().coerceIn(0.08f, 0.92f)

    return if (w >= h) {
        val leftW = w * ratio
        layoutTreemap(leftGroup, x, y, leftW, h) + layoutTreemap(rightGroup, x + leftW, y, w - leftW, h)
    } else {
        val topH = h * ratio
        layoutTreemap(leftGroup, x, y, w, topH) + layoutTreemap(rightGroup, x, y + topH, w, h - topH)
    }
}

/**
 * Interactive WizTree-style storage treemap with breadcrumb drill-down and proportional tiles.
 */
@Composable
fun WizTreeStorageMap(
    root: StorageTreeNode,
    onDeletePath: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var stack by remember(root.path, root.sizeBytes) { mutableStateOf(listOf(root)) }
    val current = stack.lastOrNull() ?: root
    val visibleChildren = remember(current) { current.children.filter { it.sizeBytes > 0L }.take(28) }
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
                    layoutTreemap(visibleChildren, 0f, 0f, widthPx, heightPx)
                }
                rects.forEach { rect ->
                    val wDp = with(density) { rect.w.toDp() }
                    val hDp = with(density) { rect.h.toDp() }
                    val fillColor = if (rect.node.isDirectory) {
                        val dominant = rect.node.children.firstOrNull()?.category ?: rect.node.category
                        categoryColor(dominant)
                    } else {
                        categoryColor(rect.node.category)
                    }
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(rect.x.roundToInt(), rect.y.roundToInt()) }
                            .size(wDp, hDp)
                            .padding(1.5.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(fillColor.copy(alpha = 0.88f))
                            .border(1.dp, Color.Black.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                            .clickable {
                                if (rect.node.isDirectory && rect.node.children.isNotEmpty()) {
                                    stack = stack + rect.node
                                } else {
                                    onDeletePath(rect.node.path)
                                }
                            }
                            .padding(5.dp),
                    ) {
                        if (wDp > 56.dp && hDp > 34.dp) {
                            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(
                                    text = rect.node.name,
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    lineHeight = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = if (hDp > 62.dp) 2 else 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = CleanerRulesEngine.formatBytes(rect.node.sizeBytes),
                                    color = Color.White.copy(alpha = 0.88f),
                                    fontSize = 9.sp,
                                    lineHeight = 10.sp,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Breakdown rows for current folder
        current.children.filter { it.sizeBytes > 0L }.take(18).forEach { child ->
            val pct = if (current.sizeBytes > 0L) (child.sizeBytes.toFloat() / current.sizeBytes * 100f) else 0f
            val dotColor = if (child.isDirectory) {
                categoryColor(child.children.firstOrNull()?.category ?: child.category)
            } else {
                categoryColor(child.category)
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clickable {
                        if (child.isDirectory && child.children.isNotEmpty()) {
                            stack = stack + child
                        }
                    },
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .background(dotColor.copy(alpha = 0.22f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (child.isDirectory) Icons.Outlined.Folder else Icons.Outlined.InsertDriveFile,
                            contentDescription = null,
                            tint = dotColor,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(child.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            text = "${CleanerRulesEngine.formatBytes(child.sizeBytes)} • ${"%.1f".format(pct)}%",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (!child.isDirectory) {
                        IconButton(onClick = { onDeletePath(child.path) }, modifier = Modifier.size(34.dp)) {
                            Icon(
                                Icons.Outlined.DeleteOutline,
                                contentDescription = child.name,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    } else {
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
