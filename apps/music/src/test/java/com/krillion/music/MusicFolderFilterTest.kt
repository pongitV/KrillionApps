package com.krillion.music

import com.krillion.music.model.AudioTrackItem
import com.krillion.music.model.MusicDatabase
import com.krillion.music.model.MusicFolderFilter
import com.krillion.music.model.MusicJsonCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MusicFolderFilterTest {
    private fun track(uri: String, relPath: String, folder: String = relPath.substringAfterLast('/')) = AudioTrackItem(
        uriString = uri,
        title = uri,
        artist = "Artist",
        album = "Album",
        folderName = folder,
        durationMs = 180_000L,
        sizeBytes = 5_000_000L,
        mimeType = "audio/flac",
        relativePath = relPath,
    )

    @Test
    fun excludesWhatsAppAndVoiceFoldersByDefault() {
        assertTrue(MusicFolderFilter.isExcludedByDefault("Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Audio"))
        assertTrue(MusicFolderFilter.isExcludedByDefault("Music/Voice Notes"))
        assertTrue(MusicFolderFilter.isExcludedByDefault("Recordings/Call recordings"))
        assertTrue(MusicFolderFilter.isExcludedByDefault("Notifications"))
        assertFalse(MusicFolderFilter.isExcludedByDefault("Music/Rock"))
        assertFalse(MusicFolderFilter.isExcludedByDefault("Download/FLAC"))
    }

    @Test
    fun filtersTracksUsingDefaultAndCustomizedFolders() {
        val all = listOf(
            track("1", "Music/FLAC"),
            track("2", "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Audio"),
            track("3", "Download/Albums"),
            track("4", "", folder = "SAF"),
        )
        val defaultDb = MusicDatabase()
        val defaultFiltered = MusicFolderFilter.filterTracksByFolders(all, defaultDb)
        assertEquals(listOf("1", "3", "4"), defaultFiltered.map { it.uriString })

        val customDb = MusicDatabase(
            includedFolderPaths = listOf("Music/FLAC"),
            folderFilterCustomized = true,
        )
        val customFiltered = MusicFolderFilter.filterTracksByFolders(all, customDb)
        assertEquals(listOf("1", "4"), customFiltered.map { it.uriString })
    }

    @Test
    fun jsonCodecRoundTripsFolderSettings() {
        val db = MusicDatabase(
            includedFolderPaths = listOf("Music/Jazz", "Music/Rock"),
            folderFilterCustomized = true,
        )
        val encoded = MusicJsonCodec.encode(db)
        val decoded = MusicJsonCodec.decode(encoded)
        assertEquals(true, decoded?.folderFilterCustomized)
        assertEquals(listOf("Music/Jazz", "Music/Rock"), decoded?.includedFolderPaths)
    }
}
