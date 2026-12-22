package com.krillion.files

import com.krillion.files.model.StorageTreemapEngine
import com.krillion.files.model.TreemapItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StorageTreemapEngineTest {
    @Test
    fun layoutFillsNormalizedUnitSquareAndCompactsTail() {
        val items = (1..15).map { idx ->
            TreemapItem(id = "f$idx", label = "Folder $idx", sizeBytes = idx * 100L, isDirectory = true)
        }
        val rects = StorageTreemapEngine.layout(items, maxItems = 6, otherLabel = "Other")
        assertEquals(6, rects.size)
        assertTrue(rects.any { it.item.label == "Other" })

        val totalArea = rects.sumOf { (it.width * it.height).toDouble() }
        assertEquals(1.0, totalArea, 0.01)
        assertTrue(rects.all { it.left >= 0f && it.top >= 0f && it.left + it.width <= 1.001f && it.top + it.height <= 1.001f })
    }
}
