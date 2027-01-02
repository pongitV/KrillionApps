package com.krillion.core.common

import android.content.Context
import java.io.File
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject

data class Entry(val type: String, val ref: String, val fields: List<String>,
    val date: LocalDate = LocalDate.now(), val time: Long = System.currentTimeMillis(),
    val id: String = UUID.randomUUID().toString()) {
    operator fun get(n: Int) = fields.getOrNull(n).orEmpty()
    fun json() = JSONObject().put("id", id).put("date", date.toString()).put("time", time)
        .put("type", type).put("ref", ref).put("fields", JSONArray(fields))
}

private fun decode(text: String): List<Entry> {
    val array = JSONArray(text)
    return List(array.length()) { i ->
        val o = array.getJSONObject(i)
        val fields = o.getJSONArray("fields")
        Entry(o.getString("type"), o.getString("ref"), List(fields.length()) { fields.getString(it) },
            LocalDate.parse(o.getString("date")), o.getLong("time"), o.getString("id"))
    }
}

// Cada processo mantém uma única fila de gravação. Os meses anteriores ficam intactos.
object LocalJournal {
    private val lock = Mutex()
    private val data = MutableStateFlow<List<Entry>?>(null)
    val entries = data.asStateFlow()
    val failure = MutableStateFlow(false)
    private fun dir(c: Context) = File(c.filesDir, "journal")
    suspend fun load(c: Context) = withContext(Dispatchers.IO) {
        lock.withLock {
            runCatching {
                val files = dir(c).listFiles().orEmpty().filter { it.extension == "json" }
                data.value = files.sortedByDescending { it.name }.flatMap { decode(it.readText()) }
                    .sortedByDescending { it.time }
                failure.value = false
            }.onFailure { failure.value = true }
        }
    }
    suspend fun put(c: Context, event: Entry, remove: Boolean = false): Boolean = withContext(Dispatchers.IO) {
        lock.withLock {
            val old = data.value ?: return@withLock false
            runCatching {
                val month = YearMonth.from(event.date)
                val updated = (if (remove) emptyList() else listOf(event)) + old.filterNot { it.id == event.id }
                val rows = JSONArray()
                updated.forEach { if (YearMonth.from(it.date) == month) rows.put(it.json()) }
                AtomicFileStore.writeTextAtomic(File(dir(c), "$month.json"), rows.toString())
                data.value = updated
                failure.value = false
            }.onFailure { failure.value = true }.isSuccess
        }
    }
}
