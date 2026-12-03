package com.krillion.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class AtomicFileStoreTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun writesReadsAndOverwritesAtomically() {
        val target = File(tempFolder.root, "nested/db.json")
        assertNull(AtomicFileStore.readTextOrNull(target))

        AtomicFileStore.writeTextAtomic(target, "{\"version\":1}")
        assertEquals("{\"version\":1}", AtomicFileStore.readTextOrNull(target))

        AtomicFileStore.writeTextAtomic(target, "{\"version\":2}")
        assertEquals("{\"version\":2}", AtomicFileStore.readTextOrNull(target))
        assertTrue(!File(target.parentFile, "${target.name}.tmp").exists())
    }
}
