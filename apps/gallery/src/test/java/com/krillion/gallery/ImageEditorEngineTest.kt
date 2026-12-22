package com.krillion.gallery

import com.krillion.gallery.model.CropAspect
import com.krillion.gallery.model.ImageEditorEngine
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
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
}
