package com.krillion.video.player

import org.junit.Assert.assertEquals
import org.junit.Test

class MediaSwipeTest {
    @Test fun galleryKeepsPreviewUntilVideoRenders() {
        assertEquals(0f, videoSurfaceAlpha(embedded = true, firstFrame = false, failed = false), 0f)
        assertEquals(1f, videoSurfaceAlpha(embedded = true, firstFrame = true, failed = false), 0f)
        assertEquals(0f, videoSurfaceAlpha(embedded = true, firstFrame = true, failed = true), 0f)
    }

    @Test fun standalonePlayerHasNoGalleryPreview() {
        assertEquals(1f, videoSurfaceAlpha(embedded = false, firstFrame = false, failed = false), 0f)
    }
}
