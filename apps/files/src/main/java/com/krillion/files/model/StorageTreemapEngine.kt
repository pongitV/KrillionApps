package com.krillion.files.model

import kotlin.math.abs

data class TreemapItem(
    val id: String,
    val label: String,
    val sizeBytes: Long,
    val isDirectory: Boolean,
)

data class TreemapRect(
    val item: TreemapItem,
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float,
    val sharePercent: Float,
)

/**
 * Motor puro para layout proporcional (slice-and-dice / split binário) do uso de armazenamento.
 */
object StorageTreemapEngine {
    fun layout(
        items: List<TreemapItem>,
        maxItems: Int = 12,
        otherLabel: String = "Other",
    ): List<TreemapRect> {
        val positive = items.filter { it.sizeBytes > 0L }.sortedByDescending { it.sizeBytes }
        if (positive.isEmpty()) return emptyList()

        val total = positive.sumOf { it.sizeBytes }.toDouble()
        val compacted = if (positive.size > maxItems && maxItems >= 2) {
            val top = positive.take(maxItems - 1)
            val tailSize = positive.drop(maxItems - 1).sumOf { it.sizeBytes }
            top + TreemapItem(
                id = "__other__",
                label = otherLabel,
                sizeBytes = tailSize,
                isDirectory = false,
            )
        } else {
            positive
        }

        val out = mutableListOf<TreemapRect>()
        split(compacted, 0f, 0f, 1f, 1f, total, out)
        return out
    }

    private fun split(
        items: List<TreemapItem>,
        left: Float,
        top: Float,
        width: Float,
        height: Float,
        totalBytes: Double,
        out: MutableList<TreemapRect>,
    ) {
        if (items.isEmpty() || width <= 0f || height <= 0f) return
        if (items.size == 1) {
            val item = items[0]
            out.add(
                TreemapRect(
                    item = item,
                    left = left,
                    top = top,
                    width = width,
                    height = height,
                    sharePercent = ((item.sizeBytes / totalBytes) * 100.0).toFloat(),
                ),
            )
            return
        }

        val sum = items.sumOf { it.sizeBytes }.toDouble()
        val half = sum / 2.0
        var acc = 0.0
        var splitIdx = 1
        var bestDiff = Double.MAX_VALUE
        for (i in 0 until items.size - 1) {
            acc += items[i].sizeBytes
            val diff = abs(half - acc)
            if (diff < bestDiff) {
                bestDiff = diff
                splitIdx = i + 1
            }
        }

        val first = items.subList(0, splitIdx)
        val second = items.subList(splitIdx, items.size)
        val firstRatio = (first.sumOf { it.sizeBytes }.toDouble() / sum).toFloat().coerceIn(0.05f, 0.95f)

        if (width >= height) {
            val w1 = width * firstRatio
            split(first, left, top, w1, height, totalBytes, out)
            split(second, left + w1, top, width - w1, height, totalBytes, out)
        } else {
            val h1 = height * firstRatio
            split(first, left, top, width, h1, totalBytes, out)
            split(second, left, top + h1, width, height - h1, totalBytes, out)
        }
    }
}
