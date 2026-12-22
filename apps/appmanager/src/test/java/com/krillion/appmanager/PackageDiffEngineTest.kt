package com.krillion.appmanager

import com.krillion.appmanager.model.PackageDiffEngine
import com.krillion.appmanager.model.PackageSnapshot
import org.junit.Assert.assertEquals
import org.junit.Test

class PackageDiffEngineTest {
    @Test
    fun detectsVersionAndPermissionChangesAndRoundTripsJson() {
        val prev = listOf(
            PackageSnapshot("com.example.a", 10L, listOf("INTERNET")),
            PackageSnapshot("com.example.b", 5L, listOf("CAMERA")),
        )
        val curr = listOf(
            PackageSnapshot("com.example.a", 12L, listOf("INTERNET", "ACCESS_FINE_LOCATION")),
            PackageSnapshot("com.example.b", 5L, listOf("CAMERA")),
        )

        val encoded = PackageDiffEngine.encodeSnapshots(prev)
        val decoded = PackageDiffEngine.decodeSnapshots(encoded)
        assertEquals(2, decoded.size)

        val diffs = PackageDiffEngine.diffSnapshots(decoded, curr)
        assertEquals(1, diffs.size)
        assertEquals("com.example.a", diffs[0].packageName)
        assertEquals(10L, diffs[0].oldVersion)
        assertEquals(12L, diffs[0].newVersion)
        assertEquals(listOf("ACCESS_FINE_LOCATION"), diffs[0].addedPermissions)
        assertEquals(emptyList<String>(), diffs[0].removedPermissions)
    }
}
