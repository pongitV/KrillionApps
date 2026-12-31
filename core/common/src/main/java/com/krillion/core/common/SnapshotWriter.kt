package com.krillion.core.common

import java.io.File
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.ScheduledThreadPoolExecutor
import java.util.concurrent.TimeUnit

/** Uma fila por processo. Alterações em sequência substituem apenas gravações ainda pendentes. */
class SnapshotWriter<T>(private val file: File, private val encode: (T) -> String) {
    private var pending: ScheduledFuture<*>? = null

    @Synchronized
    fun save(snapshot: T, delayMs: Long = 0) {
        pending?.cancel(false)
        pending = executor.schedule({
            try {
                AtomicFileStore.writeTextAtomic(file, encode(snapshot))
            } catch (failure: Exception) {
                android.util.Log.e("SnapshotWriter", "Failed to persist " + file.name, failure)
            }
        }, delayMs, TimeUnit.MILLISECONDS)
    }

    private companion object {
        val executor = ScheduledThreadPoolExecutor(1).apply { removeOnCancelPolicy = true }
    }
}
