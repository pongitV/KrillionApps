package com.krillion.sysinfo

import com.krillion.sysinfo.data.LocalBenchmarkEngine
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files

class LocalBenchmarkEngineTest {
    @Test
    fun countsPrimesAccuratelyAndRunsQuickStorageBenchmark() = runBlocking {
        assertEquals(25, LocalBenchmarkEngine.countPrimesUpTo(100))
        val tmpDir = Files.createTempDirectory("krillion_bench_test").toFile()
        try {
            val res = LocalBenchmarkEngine.runQuickBenchmark(tmpDir, fileSizeMb = 1)
            assertTrue(res.cpuScore > 0)
            assertTrue(res.storageWriteMbPerSec > 0.0)
            assertTrue(res.storageReadMbPerSec > 0.0)
        } finally {
            tmpDir.deleteRecursively()
        }
    }
}
