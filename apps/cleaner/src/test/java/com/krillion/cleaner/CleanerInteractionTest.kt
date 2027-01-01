package com.krillion.cleaner

import androidx.compose.ui.geometry.Offset
import com.krillion.cleaner.data.CleanerScanner
import com.krillion.cleaner.model.CleanerRulesEngine
import com.krillion.cleaner.model.CleanerScanResult
import com.krillion.cleaner.model.DuplicateFileEntry
import com.krillion.cleaner.model.DuplicateGroup
import com.krillion.cleaner.ui.MapViewport
import com.krillion.cleaner.ui.TileDetail
import com.krillion.cleaner.ui.TreemapRect
import com.krillion.cleaner.ui.tileDetail
import com.krillion.cleaner.ui.layoutTreemap
import com.krillion.cleaner.model.StorageTreeNode
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class CleanerInteractionTest {
    @get:Rule val folder = TemporaryFolder()

    @Test fun explicitSelectionDeletesEveryCopyIncludingNewest() = runBlocking {
        val files = List(3) { folder.newFile("copy-$it").apply { writeText("same") } }
        val entries = files.mapIndexed { i, file ->
            DuplicateFileEntry(file.path, file.name, file.parent, 4, i.toLong(), "text")
        }
        val group = DuplicateGroup("hash", 4, entries)
        val scan = CleanerScanResult(duplicateGroups = listOf(group), usedBytes = 12)
        val paths = files.map { it.path }.toSet()
        assertEquals(paths - files.last().path, CleanerRulesEngine.selectDuplicatesKeepingNewest(listOf(group)))
        val result = CleanerScanner.deletePaths(paths, filesOnly = true)
        assertEquals(paths, result.deleted)
        assertTrue(files.none { it.exists() })
        val next = CleanerRulesEngine.pruneScanResult(scan, result.deleted, result.freedBytes)
        assertTrue(next.duplicateGroups.isEmpty())
        assertEquals(0L, next.usedBytes)
    }

    @Test fun staleDuplicateCannotRemoveDirectoryOrUnselectedFiles() = runBlocking {
        val directory = folder.newFolder("changed")
        val untouched = folder.newFile("keep")
        val missing = folder.root.resolve("gone")
        val target = folder.newFile("target")
        val result = CleanerScanner.deletePaths(setOf(directory.path, missing.path, target.path), filesOnly = true)
        assertEquals(setOf(target.path), result.deleted)
        assertEquals(setOf(missing.path), result.missing)
        assertTrue(untouched.exists() && directory.exists())
    }

    @Test fun pinchPreservesAnchorAndPanStopsAtEdges() {
        val size = Offset(300f, 200f)
        val point = Offset(72f, 110f)
        val enlarged = MapViewport().transform(size, point, Offset.Zero, 2f)
        assertEquals(point, point * enlarged.zoom + enlarged.position)
        val moved = enlarged.transform(size, point, Offset(-900f, 700f), 1f)
        assertEquals(Offset(-300f, 0f), moved.position)
        assertEquals(8f, moved.transform(size, point, Offset.Zero, 100f).zoom, 0f)
        assertEquals(MapViewport(), moved.transform(size, point, Offset.Zero, 0.2f))
    }

    @Test fun smallTileGainsDetailAtEachZoomLevel() {
        val node = StorageTreeNode("/tiny", "tiny", 128, false, "text")
        val tile = TreemapRect(node, 10f, 10f, 20f, 16f)
        val levels = listOf(1f, 2f, 4f, 8f).map { scale ->
            val area = requireNotNull(tile.visibleBounds(MapViewport(scale), 320, 240))
            assertEquals((scale * 20).toInt(), area.width)
            tileDetail(area.width.toFloat(), area.height.toFloat(), 1f)
        }
        assertEquals(TileDetail.entries.toList(), levels)
    }

    @Test fun panningClipsTilesAndPreservesSubpixelNodes() {
        val nodes = List(2) { StorageTreeNode("/$it", "$it", 1, false, "text") }
        val tiles = layoutTreemap(nodes, 0f, 0f, 4f, 2f)
        assertEquals(2, tiles.size)
        val view = MapViewport(8f, Offset(-18f, -4f))
        assertNull(tiles.first().visibleBounds(view, 12, 10))
        val area = requireNotNull(tiles.last().visibleBounds(view, 12, 10))
        assertEquals(12, area.width)
        assertEquals(10, area.height)
    }
}
