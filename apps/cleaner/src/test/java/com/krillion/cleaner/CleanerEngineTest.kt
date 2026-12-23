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
}
