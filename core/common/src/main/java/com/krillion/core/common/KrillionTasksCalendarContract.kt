package com.krillion.core.common

import android.net.Uri

/**
 * Contrato compartilhado entre Krillion Tasks e Krillion Calendar para exibir
 * tarefas agendadas ou recorrentes no calendario sem rede ou telemetria.
 */
object KrillionTasksCalendarContract {
    const val TASKS_PACKAGE = "com.krillion.tasks"
    const val CALENDAR_PACKAGE = "com.krillion.calendar"
    const val AUTHORITY = "com.krillion.tasks.calendar_bridge"
    val CONTENT_URI: Uri = Uri.parse("content://$AUTHORITY/scheduled_tasks")

    const val COL_ID = "id"
    const val COL_TITLE = "title"
    const val COL_NOTES = "notes"
    const val COL_DUE_EPOCH_DAY = "due_epoch_day"
    const val COL_RECURRENCE = "recurrence"
    const val COL_CUSTOM_DAYS = "custom_days"
    const val COL_PRIORITY = "priority"
    const val COL_UPDATED_AT = "updated_at"

    const val ACTION_TASKS_CHANGED = "com.krillion.calendar.ACTION_TASKS_CHANGED"
}

data class SyncedTaskForCalendar(
    val id: String,
    val title: String,
    val notes: String,
    val dueEpochDay: Long,
    val recurrence: String,
    val customRecurrenceDays: Int,
    val priority: String,
    val updatedAt: Long,
)
