package com.krillion.cleaner.data

import android.content.Context
import com.krillion.cleaner.model.CleanerRulesEngine
import com.krillion.cleaner.model.CleanerScanJsonCodec
import com.krillion.cleaner.model.CleanerScanResult
import com.krillion.cleaner.model.DuplicatesProgressState
import com.krillion.core.common.AtomicFileStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object CleanerScanCacheRepository {
    private const val SCAN_CACHE_FILE = "cleaner_scan_cache.json"
    private const val DUPLICATES_PROGRESS_FILE = "cleaner_duplicates_progress.json"

    suspend fun loadScanResult(
        context: Context,
        pruneMissing: Boolean = true,
    ): CleanerScanResult? = withContext(Dispatchers.IO) {
        val file = File(context.filesDir, SCAN_CACHE_FILE)
        val raw = AtomicFileStore.readTextOrNull(file) ?: return@withContext null
        val decoded = CleanerScanJsonCodec.decodeScanResult(raw) ?: return@withContext null
        if (!pruneMissing) return@withContext decoded
        val pruned = CleanerRulesEngine.pruneMissingPaths(decoded) { path ->
            runCatching { File(path).exists() }.getOrDefault(false)
        }
        if (pruned != decoded) {
            AtomicFileStore.writeTextAtomic(file, CleanerScanJsonCodec.encodeScanResult(pruned))
        }
        pruned
    }

    suspend fun saveScanResult(
        context: Context,
        result: CleanerScanResult,
    ) = withContext(Dispatchers.IO) {
        val file = File(context.filesDir, SCAN_CACHE_FILE)
        AtomicFileStore.writeTextAtomic(file, CleanerScanJsonCodec.encodeScanResult(result))
    }

    fun loadDuplicatesProgress(context: Context): DuplicatesProgressState {
        val file = File(context.filesDir, DUPLICATES_PROGRESS_FILE)
        val raw = AtomicFileStore.readTextOrNull(file) ?: return DuplicatesProgressState()
        return CleanerScanJsonCodec.decodeDuplicatesProgress(raw)
    }

    suspend fun saveDuplicatesProgress(
        context: Context,
        state: DuplicatesProgressState,
    ) = withContext(Dispatchers.IO) {
        val file = File(context.filesDir, DUPLICATES_PROGRESS_FILE)
        AtomicFileStore.writeTextAtomic(file, CleanerScanJsonCodec.encodeDuplicatesProgress(state))
    }
}
