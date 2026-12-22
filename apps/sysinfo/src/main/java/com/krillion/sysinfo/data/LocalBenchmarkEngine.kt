package com.krillion.sysinfo.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

data class LocalBenchmarkResult(
    val cpuPrimesMs: Long,
    val cpuScore: Int,
    val storageWriteMbPerSec: Double,
    val storageReadMbPerSec: Double,
)

// Benchmark local rápido de CPU (crivo de primos) e I/O sequencial em cacheDir
object LocalBenchmarkEngine {
    fun countPrimesUpTo(limit: Int): Int {
        if (limit < 2) return 0
        val composite = BooleanArray(limit + 1)
        var count = 0
        var p = 2
        while (p * p <= limit) {
            if (!composite[p]) {
                var m = p * p
                while (m <= limit) {
                    composite[m] = true
                    m += p
                }
            }
            p++
        }
        for (i in 2..limit) {
            if (!composite[i]) count++
        }
        return count
    }

    suspend fun runQuickBenchmark(cacheDir: File, fileSizeMb: Int = 8): LocalBenchmarkResult = withContext(Dispatchers.IO) {
        val cpuStart = System.nanoTime()
        repeat(4) { countPrimesUpTo(120_000) }
        val cpuElapsedMs = ((System.nanoTime() - cpuStart) / 1_000_000L).coerceAtLeast(1L)
        val cpuScore = (100_000.0 / cpuElapsedMs.toDouble()).toInt().coerceAtLeast(1)

        val tempFile = File(cacheDir, "krillion_bench_${System.currentTimeMillis()}.tmp")
        val chunk = ByteArray(64 * 1024) { (it and 0x7F).toByte() }
        val totalChunks = (fileSizeMb.coerceIn(1, 32) * 1024) / 64
        val totalBytes = totalChunks * chunk.size.toDouble()
        val totalMb = totalBytes / (1024.0 * 1024.0)

        var writeMbPerSec = 0.0
        var readMbPerSec = 0.0
        try {
            val wStart = System.nanoTime()
            FileOutputStream(tempFile).use { out ->
                repeat(totalChunks) { out.write(chunk) }
                out.flush()
            }
            val wSec = ((System.nanoTime() - wStart) / 1_000_000_000.0).coerceAtLeast(0.001)
            writeMbPerSec = totalMb / wSec

            val readBuf = ByteArray(chunk.size)
            val rStart = System.nanoTime()
            FileInputStream(tempFile).use { input ->
                while (input.read(readBuf) > 0) {
                    // Consome fluxo sequencial inteiro
                }
            }
            val rSec = ((System.nanoTime() - rStart) / 1_000_000_000.0).coerceAtLeast(0.001)
            readMbPerSec = totalMb / rSec
        } finally {
            tempFile.delete()
        }

        LocalBenchmarkResult(
            cpuPrimesMs = cpuElapsedMs,
            cpuScore = cpuScore,
            storageWriteMbPerSec = writeMbPerSec,
            storageReadMbPerSec = readMbPerSec,
        )
    }
}
