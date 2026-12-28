package com.krillion.clock.data

import android.content.Context
import com.krillion.clock.alarm.AlarmScheduler
import com.krillion.clock.model.AlarmItem
import com.krillion.clock.model.ClockDatabase
import com.krillion.clock.model.ClockJsonCodec
import com.krillion.clock.model.IntervalPreset
import com.krillion.clock.model.WorldClockEntry
import com.krillion.clock.model.defaultAlarmGroups
import com.krillion.core.common.AtomicFileStore
import com.krillion.core.common.KrillionFilterMutations
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Repositório offline para alarmes, preferências de horário e relógios mundiais persistidos em JSON atômico.
 */
class ClockRepository(context: Context) {
    private val appContext = context.applicationContext
    private val dbFile = File(appContext.filesDir, "krillion_clock_db.json")
    private val mutex = Mutex()

    private val _database = MutableStateFlow(loadInitialDatabase())
    val database: StateFlow<ClockDatabase> = _database.asStateFlow()

    private fun loadInitialDatabase(): ClockDatabase {
        val raw = AtomicFileStore.readTextOrNull(dbFile) ?: return ClockDatabase()
        return runCatching { ClockJsonCodec.decode(raw) }.getOrDefault(ClockDatabase())
    }

    private suspend fun mutate(
        rescheduleAlarms: Boolean = false,
        transform: (ClockDatabase) -> ClockDatabase,
    ) {
        withContext(Dispatchers.IO) {
            mutex.withLock {
                val updated = transform(_database.value)
                AtomicFileStore.writeTextAtomic(dbFile, ClockJsonCodec.encode(updated))
                _database.value = updated
                if (rescheduleAlarms) {
                    AlarmScheduler.rescheduleAll(appContext, updated.alarms)
                }
                runCatching { com.krillion.clock.widget.ClockWidgetProvider.requestUpdate(appContext) }
            }
        }
    }

    suspend fun upsertAlarm(alarm: AlarmItem) {
        mutate(rescheduleAlarms = true) { db ->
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
        mutate(rescheduleAlarms = true) { db ->
            db.copy(
                alarms = db.alarms.map { if (it.id == alarmId) it.copy(enabled = !it.enabled) else it },
            )
        }
    }

    suspend fun disableAlarm(alarmId: String) {
        mutate(rescheduleAlarms = true) { db ->
            db.copy(
                alarms = db.alarms.map { if (it.id == alarmId) it.copy(enabled = false) else it },
            )
        }
    }

    suspend fun deleteAlarm(alarmId: String) {
        AlarmScheduler.cancelAlarm(appContext, alarmId)
        mutate(rescheduleAlarms = true) { db ->
            db.copy(alarms = db.alarms.filterNot { it.id == alarmId })
        }
    }

    suspend fun setUse24HourFormat(use24h: Boolean) {
        mutate { db -> db.copy(use24HourFormat = use24h) }
    }

    suspend fun setAlarmScreenSolidBg(solid: Boolean) {
        mutate { db -> db.copy(alarmScreenSolidBg = solid) }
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

    suspend fun createAlarmGroup(label: String, rule: String) {
        mutate { db ->
            db.copy(alarmGroups = KrillionFilterMutations.addFilter(db.alarmGroups, label, rule))
        }
    }

    suspend fun updateAlarmGroup(id: String, newLabel: String, newRule: String) {
        mutate { db ->
            db.copy(alarmGroups = KrillionFilterMutations.updateFilter(db.alarmGroups, id, newLabel, newRule))
        }
    }

    suspend fun deleteAlarmGroup(id: String) {
        mutate { db ->
            db.copy(
                alarmGroups = KrillionFilterMutations.deleteFilter(db.alarmGroups, id),
                alarms = db.alarms.map { if (it.groupId == id) it.copy(groupId = null) else it },
            )
        }
    }

    suspend fun moveAlarmGroup(id: String, delta: Int) {
        mutate { db ->
            db.copy(alarmGroups = KrillionFilterMutations.moveFilter(db.alarmGroups, id, delta))
        }
    }

    suspend fun resetDefaultAlarmGroups() {
        mutate { db ->
            db.copy(alarmGroups = defaultAlarmGroups())
        }
    }

    suspend fun toggleGroupAlarms(groupId: String, enabled: Boolean) {
        mutate(rescheduleAlarms = true) { db ->
            db.copy(
                alarms = db.alarms.map { if (it.groupId == groupId) it.copy(enabled = enabled) else it },
            )
        }
    }

    suspend fun upsertIntervalPreset(preset: IntervalPreset) {
        if (preset.name.isBlank()) return
        mutate { db ->
            val exists = db.intervalPresets.any { it.id == preset.id }
            val updated = if (exists) {
                db.intervalPresets.map { if (it.id == preset.id) preset else it }
            } else {
                db.intervalPresets + preset
            }
            db.copy(intervalPresets = updated)
        }
    }

    suspend fun deleteIntervalPreset(id: String) {
        mutate { db ->
            db.copy(intervalPresets = db.intervalPresets.filterNot { it.id == id })
        }
    }

    suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
        mutex.withLock { ClockJsonCodec.encode(_database.value) }
    }

    suspend fun importBackupJson(rawJson: String): Boolean = runCatching {
        val decoded = ClockJsonCodec.decode(rawJson)
        mutate(rescheduleAlarms = true) { current ->
            val alarms = (current.alarms + decoded.alarms).distinctBy { it.id }
            val clocks = (current.worldClocks + decoded.worldClocks).distinctBy { it.zoneId }
            val mergedGroups = (current.alarmGroups + decoded.alarmGroups).distinctBy { it.id }
            val mergedPresets = (current.intervalPresets + decoded.intervalPresets).distinctBy { it.id }
            current.copy(
                alarms = alarms,
                worldClocks = clocks,
                use24HourFormat = decoded.use24HourFormat,
                alarmScreenSolidBg = decoded.alarmScreenSolidBg,
                alarmGroups = mergedGroups,
                intervalPresets = mergedPresets,
            )
        }
        true
    }.getOrDefault(false)
}
