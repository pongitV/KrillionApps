package com.krillion.calendar.data

import android.content.Context
import com.krillion.calendar.model.CalendarEvent
import com.krillion.calendar.model.EventRecurrence
import com.krillion.core.common.KrillionTasksCalendarContract
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Leitor local que consulta tarefas ativas (com data especifica ou repeticao) do Krillion Tasks.
 */
object KrillionTasksCalendarReader {
    suspend fun readScheduledTasks(context: Context): List<CalendarEvent> = withContext(Dispatchers.IO) {
        readScheduledTasksSync(context)
    }

    fun readScheduledTasksSync(context: Context): List<CalendarEvent> = runCatching {
        val out = mutableListOf<CalendarEvent>()
        context.contentResolver.query(
            KrillionTasksCalendarContract.CONTENT_URI,
            null,
            null,
            null,
            null,
        )?.use { c ->
            val idCol = c.getColumnIndex(KrillionTasksCalendarContract.COL_ID)
            val titleCol = c.getColumnIndex(KrillionTasksCalendarContract.COL_TITLE)
            val notesCol = c.getColumnIndex(KrillionTasksCalendarContract.COL_NOTES)
            val dueCol = c.getColumnIndex(KrillionTasksCalendarContract.COL_DUE_EPOCH_DAY)
            val recCol = c.getColumnIndex(KrillionTasksCalendarContract.COL_RECURRENCE)
            val customCol = c.getColumnIndex(KrillionTasksCalendarContract.COL_CUSTOM_DAYS)
            val updCol = c.getColumnIndex(KrillionTasksCalendarContract.COL_UPDATED_AT)
            while (c.moveToNext()) {
                val id = if (idCol >= 0) c.getString(idCol).orEmpty() else continue
                if (id.isBlank()) continue
                val title = (if (titleCol >= 0) c.getString(titleCol) else null).orEmpty().ifBlank { "Task" }
                val notes = (if (notesCol >= 0) c.getString(notesCol) else null).orEmpty()
                val dueDay = if (dueCol >= 0) c.getLong(dueCol) else continue
                val recRaw = (if (recCol >= 0) c.getString(recCol) else null).orEmpty()
                val customDays = (if (customCol >= 0) c.getInt(customCol) else 1).coerceAtLeast(1)
                val updatedAt = if (updCol >= 0) c.getLong(updCol) else System.currentTimeMillis()
                val rec = when (recRaw) {
                    "DAILY" -> EventRecurrence.DAILY
                    "WEEKLY" -> EventRecurrence.WEEKLY
                    "MONTHLY" -> EventRecurrence.MONTHLY
                    "CUSTOM_DAYS" -> EventRecurrence.CUSTOM_DAYS
                    else -> EventRecurrence.NONE
                }
                out += CalendarEvent(
                    id = "task_$id",
                    title = title,
                    description = notes,
                    dateEpochDay = dueDay,
                    allDay = true,
                    recurrence = rec,
                    customRecurrenceDays = customDays,
                    categoryId = "tasks",
                    colorIndex = 2,
                    createdAt = updatedAt,
                )
            }
        }
        out
    }.getOrDefault(emptyList())
}
