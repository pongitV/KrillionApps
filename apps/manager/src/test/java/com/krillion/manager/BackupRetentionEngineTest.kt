package com.krillion.manager

import com.krillion.manager.data.ApkBackupEntry
import com.krillion.manager.model.BackupRetentionEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.File

class BackupRetentionEngineTest {
    @Test
    fun selectsOnlySurplusBackupsPerAppAndValidatesSlug() {
        val entries = listOf(
            ApkBackupEntry(File("m1.apk"), "music", "Music", "0.1", 10L, 100L),
            ApkBackupEntry(File("m2.apk"), "music", "Music", "0.2", 10L, 200L),
            ApkBackupEntry(File("m3.apk"), "music", "Music", "0.3", 10L, 300L),
            ApkBackupEntry(File("n1.apk"), "notes", "Notes", "0.1", 10L, 150L),
        )
        val pruned = BackupRetentionEngine.selectBackupsToPrune(entries, keepPerApp = 2)
        assertEquals(listOf("m1.apk"), pruned.map { it.file.name })

        assertEquals("owner/repo", BackupRetentionEngine.normalizeCustomRepoSlug("https://github.com/owner/repo/"))
        assertEquals("krillion/apps", BackupRetentionEngine.normalizeCustomRepoSlug("krillion/apps"))
        assertNull(BackupRetentionEngine.normalizeCustomRepoSlug("not a valid slug"))
    }
}
