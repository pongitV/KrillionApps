package com.krillion.gallery

import com.krillion.gallery.model.CropAspect
import com.krillion.gallery.model.ImageEditorEngine
import com.krillion.gallery.model.NormalizedCropRect
import com.krillion.gallery.model.PhotoStudioEngine
import com.krillion.gallery.model.PhotoStudioState
import com.krillion.gallery.model.PhotoStudioUndoStack
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ImageEditorEngineTest {
    @Test
    fun computesCenteredCropRectangles() {
        assertArrayEquals(intArrayOf(0, 0, 1000, 500), ImageEditorEngine.computeCropRect(1000, 500, CropAspect.FREE))
        assertArrayEquals(intArrayOf(250, 0, 500, 500), ImageEditorEngine.computeCropRect(1000, 500, CropAspect.SQUARE_1_1))
    }

    @Test
    fun clustersGpsPointsByRoundedCoords() {
        val points = listOf(
            Triple("a", -23.5505, -46.6333),
            Triple("b", -23.5510, -46.6340),
            Triple("c", 51.5074, -0.1278),
        )
        val clusters = ImageEditorEngine.clusterByGps(points, precisionDecimals = 1)
        assertEquals(2, clusters.size)
        assertEquals(2, clusters[0].count)
        assertEquals(1, clusters[1].count)
    }

    @Test
    fun convertsNormalizedCropRectAndAppliesAspect() {
        val rect = NormalizedCropRect(0.25f, 0.2f, 0.75f, 0.8f)
        assertFalse(rect.isFullFrame)
        assertArrayEquals(intArrayOf(250, 100, 500, 300), rect.toPixelRect(1000, 500))

        val square = PhotoStudioEngine.applyCropAspectToRect(CropAspect.SQUARE_1_1, 1000, 500)
        assertEquals(0.25f, square.left, 0.01f)
        assertEquals(0.75f, square.right, 0.01f)
        assertEquals(0f, square.top, 0.01f)
        assertEquals(1f, square.bottom, 0.01f)
    }

    @Test
    fun magicEraseRemovesContiguousBackgroundAndBrushRestores() {
        val w = 10
        val h = 10
        val white = 0xFFFFFFFF.toInt()
        val red = 0xFFFF0000.toInt()
        val pixels = IntArray(w * h) { white }
        // Solid red 4x4 subject in the center
        for (y in 3..6) {
            for (x in 3..6) {
                pixels[y * w + x] = red
            }
        }
        val mask = ByteArray(w * h) { (-1).toByte() }
        PhotoStudioEngine.applyMagicEraseToMask(pixels, mask, w, h, startX = 0, startY = 0, tolerance = 15)

        // Corner background erased
        assertEquals(0.toByte(), mask[0])
        assertEquals(0.toByte(), mask[9])
        assertEquals(0.toByte(), mask[99])
        // Center red subject preserved
        assertEquals((-1).toByte(), mask[4 * w + 4])

        // Brush restore corner pixel
        PhotoStudioEngine.applyBrushToMask(mask, w, h, listOf(0f to 0f), radiusPx = 1, isRestore = true)
        assertEquals((-1).toByte(), mask[0])

        // Invert flips corner (restored -> erased) and keeps subject erased
        PhotoStudioEngine.invertAlphaMask(mask)
        assertEquals(0.toByte(), mask[0])
        assertEquals((-1).toByte(), mask[99])
    }

    @Test
    fun studioUndoStackSupportsUndoRedoAndBranching() {
        val s0 = PhotoStudioState()
        val stack = PhotoStudioUndoStack(s0)
        assertFalse(stack.canUndo)
        assertFalse(stack.canRedo)

        stack.push(s0.copy(straightenDeg = 5f))
        stack.push(s0.copy(straightenDeg = 12f))
        assertTrue(stack.canUndo)
        assertEquals(5f, stack.undo().straightenDeg, 0.01f)
        assertTrue(stack.canRedo)
        assertEquals(12f, stack.redo().straightenDeg, 0.01f)

        stack.undo()
        stack.push(s0.copy(exposure = 0.3f))
        assertFalse(stack.canRedo)
        assertEquals(0.3f, stack.current.exposure, 0.01f)
    }
}
