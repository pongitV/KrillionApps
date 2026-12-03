package com.krillion.clock.data

import android.content.Context
import com.krillion.clock.model.AlarmItem
import com.krillion.clock.model.ClockDatabase
import com.krillion.clock.model.ClockJsonCodec
import com.krillion.clock.model.WorldClockEntry
import com.krillion.core.common.AtomicFileStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Repositório offline para alarmes e relógios mundiais persistidos em JSON atômico.
 */
class ClockRepository(context: Context) {
    private val dbFile = File(context.applicationContext.filesDir, "krillion_clock_db.json")
    private val mutex = Mutex()

    private val _database = MutableStateFlow(loadInitialDatabase())
    val database: StateFlow<ClockDatabase> = _database.asStateFlow()

    private fun loadInitialDatabase(): ClockDatabase {
        val raw = AtomicFileStore.readTextOrNull(dbFile) ?: return ClockDatabase()
        return runCatching { ClockJsonCodec.decode(raw) }.getOrDefault(ClockDatabase())
    }

    private suspend fun mutate(transform: (ClockDatabase) -> ClockDatabase) {
        withContext(Dispatchers.IO) {
            mutex.withLock {
                val updated = transform(_database.value)
                AtomicFileStore.writeTextAtomic(dbFile, ClockJsonCodec.encode(updated))
                _database.value = updated
            }
        }
    }

    suspend fun upsertAlarm(alarm: AlarmItem) {
        mutate { db ->
            val exists = db.alarms.any { it.id == alarm.id }
            val updatedList = if (exists) {
                db.alarms.map { if (it.id == alarm.id) alarm else it }
            } else {
                db.alarms + alarm
            }.sortedWith(compareBy({ it.hour }, { it.minute }))
            db.copy(alarms = updatedList)
        }
    }

    suspend fun toggleAlarm(alarmId: String) {
        mutate { db ->
            db.copy(
                alarms = db.alarms.map { if (it.id == alarmId) it.copy(enabled = !it.enabled) else it },
            )
        }
    }

    suspend fun deleteAlarm(alarmId: String) {
        mutate { db ->
            db.copy(alarms = db.alarms.filterNot { it.id == alarmId })
        }
    }

    suspend fun addWorldClock(zoneId: String, cityLabel: String) {
        mutate { db ->
            if (db.worldClocks.any { it.zoneId == zoneId }) return@mutate db
            db.copy(
                worldClocks = db.worldClocks + WorldClockEntry(zoneId = zoneId, cityLabel = cityLabel),
            )
        }
    }

    suspend fun removeWorldClock(id: String) {
        mutate { db ->
            db.copy(worldClocks = db.worldClocks.filterNot { it.id == id })
        }
    }

    suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
        mutex.withLock { ClockJsonCodec.encode(_database.value) }
    }

    suspend fun importBackupJson(rawJson: String): Boolean = runCatching {
        val decoded = ClockJsonCodec.decode(rawJson)
        mutate { current ->
            val alarms = (current.alarms + decoded.alarms).distinctBy { it.id }
            val clocks = (current.worldClocks + decoded.worldClocks).distinctBy { it.zoneId }
            current.copy(alarms = alarms, worldClocks = clocks)
        }
        true
    }.getOrDefault(false)
}
