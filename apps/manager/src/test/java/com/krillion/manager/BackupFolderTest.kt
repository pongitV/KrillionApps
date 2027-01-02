package com.krillion.manager

import org.junit.Assert.*
import org.junit.Test

class BackupFolderTest {
    @Test fun folderNeedsHttpsAndNoEmbeddedSecrets() {
        assertTrue(webFolder("https://files.example.net:8443/backups/"))
        listOf("http://files.local", "https://user:secret@files.test", "https://test/a/../b", "https://test/?a", "file:///tmp").forEach {
            assertFalse(it, webFolder(it))
        }
    }
}
