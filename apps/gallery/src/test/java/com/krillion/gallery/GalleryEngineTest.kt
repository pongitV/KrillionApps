package com.krillion.gallery

import com.krillion.core.common.KrillionFilterItem
import com.krillion.gallery.model.GalleryDatabase
import com.krillion.gallery.model.GalleryFilterEngine
import com.krillion.gallery.model.GalleryJsonCodec
import com.krillion.gallery.model.GalleryMediaItem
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
}
