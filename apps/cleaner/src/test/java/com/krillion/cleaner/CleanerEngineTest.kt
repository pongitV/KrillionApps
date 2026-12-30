package com.krillion.cleaner

import com.krillion.cleaner.model.CleanerRulesEngine
import com.krillion.cleaner.model.DuplicateFileEntry
import com.krillion.cleaner.model.DuplicateGroup
import com.krillion.cleaner.model.JunkCandidate
import com.krillion.cleaner.model.JunkKind
import com.krillion.core.common.KrillionFilterItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CleanerEngineTest {
    @Test
    fun formatBytes_formatsUnitsProperly() {
        assertEquals("512 B", CleanerRulesEngine.formatBytes(512))
        assertEquals("2.0 KB", CleanerRulesEngine.formatBytes(2048))
        assertEquals("1.5 MB", CleanerRulesEngine.formatBytes((1.5 * 1024 * 1024).toLong()))
    }

    @Test
    fun looksLikePackageName_validatesCorrectly() {
        assertTrue(CleanerRulesEngine.isLooksLikePackageName("com.example.app"))
        assertTrue(CleanerRulesEngine.isLooksLikePackageName("org.foss.reader"))
        assertFalse(CleanerRulesEngine.isLooksLikePackageName("DCIM"))
        assertFalse(CleanerRulesEngine.isLooksLikePackageName(".hidden"))
    }

    @Test
    fun selectDuplicatesKeepingNewest_keepsOnlyMostRecent() {
        val group = DuplicateGroup(
            hashHex = "abc",
            sizeBytes = 1000L,
            files = listOf(
                DuplicateFileEntry("/a", "a.jpg", "DCIM", 1000L, 100L, "Images"),
                DuplicateFileEntry("/b", "b.jpg", "Download", 1000L, 300L, "Images"),
                DuplicateFileEntry("/c", "c.jpg", "Pictures", 1000L, 200L, "Images"),
            ),
        )
        val toDelete = CleanerRulesEngine.selectDuplicatesKeepingNewest(listOf(group))
        assertEquals(setOf("/a", "/c"), toDelete)
    }

    @Test
    fun matchesFilter_matchesTypeRules() {
        val corpse = JunkCandidate("/x", "com.old.app", "leftover", 100L, 0L, JunkKind.CORPSE, true)
        assertTrue(CleanerRulesEngine.matchesFilter(corpse, KrillionFilterItem("1", "Corpses", "type:corpse")))
        assertFalse(CleanerRulesEngine.matchesFilter(corpse, KrillionFilterItem("2", "Cache", "type:cache")))
    }

    @Test
    fun selectDuplicatesKeepingOldest_keepsOnlyEarliest() {
        val group = DuplicateGroup(
            hashHex = "xyz",
            sizeBytes = 500L,
            files = listOf(
                DuplicateFileEntry("/a", "a.jpg", "DCIM", 500L, 100L, "Images"),
                DuplicateFileEntry("/b", "b.jpg", "Download", 500L, 300L, "Images"),
                DuplicateFileEntry("/c", "c.jpg", "Pictures", 500L, 200L, "Images"),
            ),
        )
        assertEquals(setOf("/b", "/c"), CleanerRulesEngine.selectDuplicatesKeepingOldest(listOf(group)))
    }

    @Test
    fun classifyCategory_mapsCommonExtensions() {
        assertEquals("Images", CleanerRulesEngine.classifyCategory("photo.webp"))
        assertEquals("Videos", CleanerRulesEngine.classifyCategory("clip.MP4"))
        assertEquals("Audio", CleanerRulesEngine.classifyCategory("track.flac"))
        assertEquals("Documents", CleanerRulesEngine.classifyCategory("report.pdf"))
        assertEquals("APKs", CleanerRulesEngine.classifyCategory("app.apk"))
    }

    @Test
    fun scanResultAggregatesJunkAndDuplicateBytes() {
        val result = com.krillion.cleaner.model.CleanerScanResult(
            corpses = listOf(JunkCandidate("/1", "c1", "n", 100L, 0L, JunkKind.CORPSE, true)),
            systemJunk = listOf(JunkCandidate("/2", "t1", "n", 250L, 0L, JunkKind.TEMP_FILE, true)),
            appCaches = listOf(JunkCandidate("/3", "a1", "n", 50L, 0L, JunkKind.APP_CACHE, true)),
            duplicateGroups = listOf(
                DuplicateGroup(
                    hashHex = "h",
                    sizeBytes = 400L,
                    files = listOf(
                        DuplicateFileEntry("/d1", "1", "D", 400L, 1L, "Other"),
                        DuplicateFileEntry("/d2", "2", "D", 400L, 2L, "Other"),
                    ),
                ),
            ),
        )
        assertEquals(400L, result.totalJunkBytes)
        assertEquals(400L, result.totalDuplicateBytes)
        assertEquals(3, result.allJunk.size)
    }

    @Test
    fun mediaSwipeProgressEngineGroupsByMonthAndTracksRemaining() {
        val dec = java.time.YearMonth.of(2026, 12)
        val nov = java.time.YearMonth.of(2026, 11)
        val items = listOf(
            com.krillion.cleaner.model.SwipeMediaItem(1, "u1", "/p1", "1.jpg", 100L, 1000L, false, 0L, 100, 100, dec),
            com.krillion.cleaner.model.SwipeMediaItem(2, "u2", "/p2", "2.mp4", 300L, 2000L, true, 5000L, 100, 100, dec),
            com.krillion.cleaner.model.SwipeMediaItem(3, "u3", "/p3", "3.jpg", 200L, 500L, false, 0L, 100, 100, nov),
        )
        val reviewed = setOf("u1")
        val trashed = setOf("u2")
        val groups = com.krillion.cleaner.model.MediaSwipeProgressEngine.groupByMonth(items, reviewed, trashed)
        assertEquals(listOf(dec, nov), groups.map { it.yearMonth })
        assertTrue(groups[0].isCompleted)
        assertEquals(0, groups[0].remainingCount)
        assertFalse(groups[1].isCompleted)
        assertEquals(1, groups[1].remainingCount)

        val stats = com.krillion.cleaner.model.MediaSwipeProgressEngine.computeOverview(items, reviewed, trashed)
        assertEquals(3, stats.totalItems)
        assertEquals(1, stats.reviewedItems)
        assertEquals(1, stats.queuedTrashItems)
        assertEquals(1, stats.remainingItems)
        assertEquals(300L, stats.queuedTrashBytes)
    }

    @Test
    fun nextSessionItemsSupportsRemainingAndAllModes() {
        val dec = java.time.YearMonth.of(2026, 12)
        val i1 = com.krillion.cleaner.model.SwipeMediaItem(1, "u1", "/p1", "1.jpg", 100L, 1000L, false, 0L, 100, 100, dec)
        val i2 = com.krillion.cleaner.model.SwipeMediaItem(2, "u2", "/p2", "2.jpg", 100L, 2000L, false, 0L, 100, 100, dec)
        val i3 = com.krillion.cleaner.model.SwipeMediaItem(3, "u3", "/p3", "3.jpg", 100L, 3000L, false, 0L, 100, 100, dec)
        val items = listOf(i1, i2, i3)
        val reviewed = setOf("u3")
        val trashed = setOf("u2")

        val onlyRem = com.krillion.cleaner.model.MediaSwipeProgressEngine.nextSessionItems(
            items, reviewed, trashed, onlyRemaining = true,
        )
        assertEquals(listOf("u1"), onlyRem.map { it.uriString })

        val allNonTrashed = com.krillion.cleaner.model.MediaSwipeProgressEngine.nextSessionItems(
            items, reviewed, trashed, onlyRemaining = false,
        )
        assertEquals(listOf("u3", "u1"), allNonTrashed.map { it.uriString })

        // Restoring u2 after undo makes it appear again in both modes
        val afterUndo = com.krillion.cleaner.model.MediaSwipeProgressEngine.nextSessionItems(
            items, reviewed, pendingTrashUris = emptySet(), onlyRemaining = true,
        )
        assertEquals(listOf("u2", "u1"), afterUndo.map { it.uriString })
    }

    @Test
    fun resolvesMimeTypesForCommonMediaAndDocumentFiles() {
        assertEquals("image/jpeg", com.krillion.cleaner.data.CleanerFileOpener.resolveMimeType("photo.JPG"))
        assertEquals("video/mp4", com.krillion.cleaner.data.CleanerFileOpener.resolveMimeType("clip.mp4"))
        assertEquals("video/x-matroska", com.krillion.cleaner.data.CleanerFileOpener.resolveMimeType("movie.mkv"))
        assertEquals("audio/flac", com.krillion.cleaner.data.CleanerFileOpener.resolveMimeType("track.flac"))
        assertEquals("application/pdf", com.krillion.cleaner.data.CleanerFileOpener.resolveMimeType("doc.pdf"))
        assertEquals("application/vnd.android.package-archive", com.krillion.cleaner.data.CleanerFileOpener.resolveMimeType("app.apk"))
        assertEquals("application/zip", com.krillion.cleaner.data.CleanerFileOpener.resolveMimeType("archive.zip"))
        assertEquals("text/plain", com.krillion.cleaner.data.CleanerFileOpener.resolveMimeType("notes.txt"))
        assertEquals("*/*", com.krillion.cleaner.data.CleanerFileOpener.resolveMimeType("binary.unknownext123"))
    }
}
