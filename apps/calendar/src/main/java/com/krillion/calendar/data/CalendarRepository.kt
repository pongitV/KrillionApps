package com.krillion.calendar.data

import android.content.Context
import com.krillion.calendar.alarm.CalendarReminderScheduler
import com.krillion.calendar.model.CalendarDatabase
import com.krillion.calendar.model.CalendarEvent
import com.krillion.calendar.model.CalendarJsonCodec
import com.krillion.calendar.model.IcsCodec
import com.krillion.calendar.model.defaultCalendarCategories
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
 * Repositório local offline para eventos de calendário, backup JSON e importação/exportação `.ics`.
 */
class CalendarRepository(context: Context) {
    private val appContext = context.applicationContext
    private val dbFile = File(appContext.filesDir, "krillion_calendar_db.json")
    private val mutex = Mutex()

    private val _database = MutableStateFlow(loadInitialDatabase())
    val database: StateFlow<CalendarDatabase> = _database.asStateFlow()

    private fun loadInitialDatabase(): CalendarDatabase {
        val raw = AtomicFileStore.readTextOrNull(dbFile) ?: return CalendarDatabase()
        return runCatching { CalendarJsonCodec.decode(raw) }.getOrDefault(CalendarDatabase())
    }

    private suspend fun mutate(transform: (CalendarDatabase) -> CalendarDatabase) {
        withContext(Dispatchers.IO) {
            val updated = mutex.withLock {
                val next = transform(_database.value)
                AtomicFileStore.writeTextAtomic(dbFile, CalendarJsonCodec.encode(next))
                _database.value = next
                next
            }
            CalendarReminderScheduler.rescheduleAll(appContext, updated.events)
            runCatching { com.krillion.calendar.widget.CalendarWidgetProvider.requestUpdate(appContext) }
        }
    }

    suspend fun upsertEvent(event: CalendarEvent) {
        if (event.title.isBlank()) return
        mutate { db ->
            val exists = db.events.any { it.id == event.id }
            val updatedEvents = if (exists) {
                db.events.map { if (it.id == event.id) event else it }
            } else {
                db.events + event
            }
            db.copy(events = updatedEvents)
        }
    }

    suspend fun deleteEvent(eventId: String) {
        mutate { db ->
            db.copy(events = db.events.filterNot { it.id == eventId })
        }
    }

    suspend fun createFilter(label: String, rule: String) {
        mutate { db ->
            db.copy(filters = KrillionFilterMutations.addFilter(db.filters, label, rule))
        }
    }

    suspend fun updateFilter(id: String, newLabel: String, newRule: String) {
        mutate { db ->
            db.copy(filters = KrillionFilterMutations.updateFilter(db.filters, id, newLabel, newRule))
        }
    }

    suspend fun deleteFilter(id: String) {
        mutate { db ->
            db.copy(filters = KrillionFilterMutations.deleteFilter(db.filters, id))
        }
    }

    suspend fun moveFilter(id: String, delta: Int) {
        mutate { db ->
            db.copy(filters = KrillionFilterMutations.moveFilter(db.filters, id, delta))
        }
    }

    suspend fun resetDefaultFilters() {
        mutate { db ->
            db.copy(filters = defaultCalendarCategories())
        }
    }

    suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
        mutex.withLock { CalendarJsonCodec.encode(_database.value) }
    }

    suspend fun importBackupJson(rawJson: String): Boolean = runCatching {
        val decoded = CalendarJsonCodec.decode(rawJson)
        mutate { current ->
            val merged = (current.events + decoded.events).distinctBy { it.id }
            val mergedFilters = (current.filters + decoded.filters).distinctBy { it.id }
            current.copy(events = merged, filters = mergedFilters)
        }
        true
    }.getOrDefault(false)

    suspend fun exportAllIcs(): String = withContext(Dispatchers.IO) {
        mutex.withLock { IcsCodec.exportToIcs(_database.value.events) }
    }

    suspend fun importIcs(rawIcs: String): Int {
        val imported = IcsCodec.importFromIcs(rawIcs)
        if (imported.isEmpty()) return 0
        mutate { current ->
            val merged = (current.events + imported).distinctBy { it.id }
            current.copy(events = merged)
        }
        return imported.size
    }
}
