package com.krillion.gallery

import com.krillion.core.common.KrillionFilterItem
import com.krillion.gallery.model.GalleryDatabase
import com.krillion.gallery.model.GalleryFilterEngine
import com.krillion.gallery.model.GalleryJsonCodec
import com.krillion.gallery.model.GalleryMediaItem
import com.krillion.gallery.model.toVideoLibraryItem
import com.krillion.gallery.model.GalleryVaultCrypto
import com.krillion.gallery.model.MediaAnnotation
import com.krillion.gallery.model.defaultGalleryFilters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GalleryEngineTest {
    @Test
    fun playerReceivesOriginalUriAndMetadataEvenForGenericProviders() {
        val clip = GalleryMediaItem(
            "content://provider/42", "Clip.mp4", "Camera", "application/octet-stream",
            2048L, 1920, 1080, 12345L, 100L, isVideo = true,
        )
        val video = clip.toVideoLibraryItem()
        assertEquals(clip.uriString, video.uriString)
        assertEquals(clip.displayName, video.title)
        assertEquals(clip.durationMs, video.durationMs)
        assertEquals(clip.width, video.width)
        assertEquals(clip.height, video.height)
        assertEquals("video/*", video.mimeType)
        assertEquals("video/mp4", clip.copy(mimeType = "video/mp4").toVideoLibraryItem().mimeType)
    }

    @Test
    fun matchesGalleryEditableFilterRules() {
        val portraitPhoto = GalleryMediaItem(
            uriString = "content://media/1",
            displayName = "IMG_001.jpg",
            bucketName = "Camera",
            mimeType = "image/jpeg",
            sizeBytes = 6L * 1024L * 1024L,
            width = 1080,
            height = 1920,
            durationMs = 0L,
            dateModifiedSec = 100L,
            isVideo = false,
        )
        val clip = GalleryMediaItem(
            uriString = "content://media/2",
            displayName = "VID_002.mp4",
            bucketName = "Screenshots",
            mimeType = "video/mp4",
            sizeBytes = 1024L,
            width = 1920,
            height = 1080,
            durationMs = 5000L,
            dateModifiedSec = 200L,
            isVideo = true,
        )
        val ann = MediaAnnotation(tags = listOf("fav", "trip"), rating = 5)
        val filters = defaultGalleryFilters()
        assertTrue(GalleryFilterEngine.matches(portraitPhoto, ann, filters.first { it.id == "photos" }))
        assertTrue(GalleryFilterEngine.matches(portraitPhoto, ann, filters.first { it.id == "favorites" }))
        assertTrue(GalleryFilterEngine.matches(portraitPhoto, ann, filters.first { it.id == "top_rated" }))
        assertTrue(GalleryFilterEngine.matches(portraitPhoto, ann, filters.first { it.id == "large" }))
        assertTrue(GalleryFilterEngine.matches(portraitPhoto, ann, filters.first { it.id == "portrait" }))
        assertFalse(GalleryFilterEngine.matches(portraitPhoto, ann, filters.first { it.id == "videos" }))
        assertTrue(GalleryFilterEngine.matches(clip, null, filters.first { it.id == "landscape" }))
        assertTrue(GalleryFilterEngine.matches(clip, null, KrillionFilterItem("cam", "Screenshots", "folder:screenshot")))
    }

    @Test
    fun hashesVaultPinWithSaltAndRoundTripsDatabaseJson() {
        val salt = GalleryVaultCrypto.generateSaltHex()
        val hash = GalleryVaultCrypto.hashPin("2468", salt)
        assertTrue(GalleryVaultCrypto.verifyPin("2468", salt, hash))
        assertFalse(GalleryVaultCrypto.verifyPin("0000", salt, hash))

        val db = GalleryDatabase(
            annotations = mapOf("content://1" to MediaAnnotation(tags = listOf("fav"), rating = 4)),
            vaultPinHash = hash,
            vaultPinSalt = salt,
        )
        val decoded = GalleryJsonCodec.decode(GalleryJsonCodec.encode(db))
        assertNotNull(decoded)
        assertEquals(4, decoded?.annotations?.get("content://1")?.rating)
        assertTrue(GalleryVaultCrypto.verifyPin("2468", decoded?.vaultPinSalt.orEmpty(), decoded?.vaultPinHash.orEmpty()))
    }

    @Test
    fun resolveViewerSessionAlwaysTargetsExternalOrRequestedUri() {
        val m1 = GalleryMediaItem("content://media/1", "1.jpg", "Camera", "image/jpeg", 10L, 100, 100, 0L, 10L, false)
        val m2 = GalleryMediaItem("content://media/2", "2.jpg", "Screenshots", "image/jpeg", 20L, 100, 100, 0L, 20L, false)
        val m3 = GalleryMediaItem("content://media/3", "3.jpg", "Camera", "image/jpeg", 30L, 100, 100, 0L, 30L, false)
        val ext = GalleryMediaItem("content://com.krillion.cleaner.fileprovider/ext.jpg", "ext.jpg", "External", "image/jpeg", 40L, 0, 0, 0L, 40L, false)
        val fallback = GalleryMediaItem("content://missing/x.jpg", "x.jpg", "External", "image/*", 0L, 0, 0, 0L, 0L, false)

        val (extList, extIdx) = GalleryFilterEngine.resolveViewerSession(
            targetUri = ext.uriString,
            externalItem = ext,
            filteredItems = listOf(m1, m3),
            allMediaItems = listOf(m1, m2, m3),
            fallbackItem = fallback,
        )
        assertEquals(listOf(ext), extList)
        assertEquals(0, extIdx)

        // When target exists in allMediaItems but not in filteredItems (active album/filter), open target directly
        val (hiddenList, hiddenIdx) = GalleryFilterEngine.resolveViewerSession(
            targetUri = m2.uriString,
            externalItem = null,
            filteredItems = listOf(m1, m3),
            allMediaItems = listOf(m1, m2, m3),
            fallbackItem = fallback,
        )
        assertEquals(listOf(m2), hiddenList)
        assertEquals(0, hiddenIdx)

        // When target is in filteredItems, keep pager list at exact index
        val (normalList, normalIdx) = GalleryFilterEngine.resolveViewerSession(
            targetUri = m3.uriString,
            externalItem = null,
            filteredItems = listOf(m1, m3),
            allMediaItems = listOf(m1, m2, m3),
            fallbackItem = fallback,
        )
        assertEquals(listOf(m1, m3), normalList)
        assertEquals(1, normalIdx)
    }
}
