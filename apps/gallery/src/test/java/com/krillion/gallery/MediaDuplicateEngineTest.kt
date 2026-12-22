package com.krillion.gallery

import com.krillion.gallery.model.GalleryMediaItem
import com.krillion.gallery.model.MediaDuplicateEngine
import org.junit.Assert.assertEquals
import org.junit.Test

class MediaDuplicateEngineTest {
    @Test
    fun groupsPotentialDuplicatesByExactSizeAndResolution() {
        val items = listOf(
            GalleryMediaItem("u1", "a.jpg", "DCIM", "image/jpeg", 500_000L, 1920, 1080, 0L, 10L, false),
            GalleryMediaItem("u2", "a_copy.jpg", "Download", "image/jpeg", 500_000L, 1920, 1080, 0L, 12L, false),
            GalleryMediaItem("u3", "unique.jpg", "DCIM", "image/jpeg", 300_000L, 1920, 1080, 0L, 15L, false),
            GalleryMediaItem("u4", "zero.jpg", "DCIM", "image/jpeg", 0L, 100, 100, 0L, 20L, false),
        )
        val groups = MediaDuplicateEngine.findPotentialDuplicates(items)
        assertEquals(1, groups.size)
        assertEquals(listOf("u1", "u2"), groups[0].items.map { it.uriString })
    }
}
