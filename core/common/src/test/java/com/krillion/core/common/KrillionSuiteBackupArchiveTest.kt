package com.krillion.core.common

import com.krillion.core.common.backup.AppBackupSnapshot
import com.krillion.core.common.backup.BackupFileBlob
import com.krillion.core.common.backup.KrillionSuiteBackupArchive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream

class KrillionSuiteBackupArchiveTest {
    private fun sampleSnapshots(): List<AppBackupSnapshot> {
        val raw = "{\"hello\":\"krillion\"}".toByteArray(Charsets.UTF_8)
        return listOf(
            AppBackupSnapshot(
                appId = "notes",
                packageName = "com.krillion.notes",
                versionName = "0.2.14",
                exportedAtMillis = 123456L,
                files = listOf(
                    BackupFileBlob(
                        relativePath = "krillion_notes_db.json",
                        contentBase64 = KrillionSuiteBackupArchive.encodeBase64(raw),
                        sha256Hex = KrillionSuiteBackupArchive.sha256Hex(raw),
                        sizeBytes = raw.size.toLong(),
                    ),
                ),
            ),
            AppBackupSnapshot(
                appId = "tasks",
                packageName = "com.krillion.tasks",
                versionName = "0.2.14-TASKS-1",
                exportedAtMillis = 123457L,
                files = emptyList(),
            ),
        )
    }

    @Test
    fun plainZipRoundTripWorks() {
        val out = ByteArrayOutputStream()
        KrillionSuiteBackupArchive.writeSuiteArchive(sampleSnapshots(), passphrase = null, output = out, nowMillis = 1000L)
        val bytes = out.toByteArray()
        assertFalse(KrillionSuiteBackupArchive.isEncryptedArchive(bytes))

        val (manifest, snaps) = KrillionSuiteBackupArchive.readSuiteArchive(bytes, passphrase = null).getOrThrow()
        assertFalse(manifest.encrypted)
        assertEquals(2, manifest.apps.size)
        assertEquals(2, snaps.size)
        val notes = snaps.first { it.appId == "notes" }
        assertEquals("krillion_notes_db.json", notes.files.single().relativePath)
    }

    @Test
    fun encryptedArchiveRoundTripAndWrongPasswordFails() {
        val out = ByteArrayOutputStream()
        KrillionSuiteBackupArchive.writeSuiteArchive(sampleSnapshots(), passphrase = "MyStrongPassword!42", output = out, nowMillis = 2000L)
        val bytes = out.toByteArray()
        assertTrue(KrillionSuiteBackupArchive.isEncryptedArchive(bytes))

        val (manifest, snaps) = KrillionSuiteBackupArchive.readSuiteArchive(bytes, passphrase = "MyStrongPassword!42").getOrThrow()
        assertTrue(manifest.encrypted)
        assertEquals(2, snaps.size)

        val wrong = KrillionSuiteBackupArchive.readSuiteArchive(bytes, passphrase = "wrong")
        assertTrue(wrong.isFailure)
    }

    @Test
    fun rejectsUnsafePaths() {
        assertTrue(KrillionSuiteBackupArchive.isSafeRelativePath("krillion_notes_db.json"))
        assertTrue(KrillionSuiteBackupArchive.isSafeRelativePath("sub/file.txt"))
        assertFalse(KrillionSuiteBackupArchive.isSafeRelativePath("../evil.json"))
        assertFalse(KrillionSuiteBackupArchive.isSafeRelativePath("/etc/passwd"))
        assertFalse(KrillionSuiteBackupArchive.isSafeRelativePath("a\\b.json"))
        assertFalse(KrillionSuiteBackupArchive.isSafeRelativePath(""))
    }
}
