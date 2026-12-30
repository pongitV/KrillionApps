package com.krillion.tasks.data

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import com.krillion.core.common.AtomicFileStore
import com.krillion.core.common.KrillionTasksCalendarContract
import com.krillion.core.common.SyncedTaskForCalendar
import com.krillion.tasks.model.TaskItem
import com.krillion.tasks.model.TaskRecurrence
import com.krillion.tasks.model.TasksDatabase
import com.krillion.tasks.model.TasksJsonCodec
import java.io.File
import java.time.Instant
import java.time.ZoneId

/**
 * Filtro puro JVM para expor apenas tarefas ativas (nao concluidas) com data ou repeticao.
 */
object KrillionTasksCalendarFilter {
    fun extractScheduledActiveTasks(
        tasks: List<TaskItem>,
        zone: ZoneId = ZoneId.systemDefault(),
    ): List<SyncedTaskForCalendar> {
        return tasks.asSequence()
            .filter { !it.completed }
            .filter { it.dueDateEpochDay != null || it.recurrence != TaskRecurrence.NONE }
            .map { task ->
                val anchorDay = task.dueDateEpochDay
                    ?: Instant.ofEpochMilli(task.createdAt).atZone(zone).toLocalDate().toEpochDay()
                SyncedTaskForCalendar(
                    id = task.id,
                    title = task.title.ifBlank { "Task" },
                    notes = task.notes,
                    dueEpochDay = anchorDay,
                    recurrence = task.recurrence.name,
                    customRecurrenceDays = task.customRecurrenceDays.coerceAtLeast(1),
                    priority = task.priority.name,
                    updatedAt = task.updatedAt,
                )
            }
            .toList()
    }
}

/**
 * ContentProvider somente-leitura expondo tarefas agendadas ou recorrentes para apps Krillion
 * com a mesma assinatura digital (ex.: Krillion Calendar).
 */
class KrillionTasksCalendarProvider : ContentProvider() {
    override fun onCreate(): Boolean = true

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor? {
        val ctx = context ?: return null
        ensureAuthorizedCaller(ctx)

        val dbFile = File(ctx.filesDir, "krillion_tasks_db.json")
        val raw = AtomicFileStore.readTextOrNull(dbFile)
        val db = if (!raw.isNullOrBlank()) {
            runCatching { TasksJsonCodec.decode(raw) }.getOrDefault(TasksDatabase())
        } else {
            TasksDatabase()
        }
        val rows = KrillionTasksCalendarFilter.extractScheduledActiveTasks(db.tasks)
        val cursor = MatrixCursor(
            arrayOf(
                KrillionTasksCalendarContract.COL_ID,
                KrillionTasksCalendarContract.COL_TITLE,
                KrillionTasksCalendarContract.COL_NOTES,
                KrillionTasksCalendarContract.COL_DUE_EPOCH_DAY,
                KrillionTasksCalendarContract.COL_RECURRENCE,
                KrillionTasksCalendarContract.COL_CUSTOM_DAYS,
                KrillionTasksCalendarContract.COL_PRIORITY,
                KrillionTasksCalendarContract.COL_UPDATED_AT,
            ),
        )
        rows.forEach { t ->
            cursor.addRow(
                arrayOf<Any>(
                    t.id,
                    t.title,
                    t.notes,
                    t.dueEpochDay,
                    t.recurrence,
                    t.customRecurrenceDays,
                    t.priority,
                    t.updatedAt,
                ),
            )
        }
        return cursor
    }

    private fun ensureAuthorizedCaller(ctx: Context) {
        val caller = callingPackage ?: throw SecurityException("Unknown caller package")
        if (caller == ctx.packageName) return
        val sigMatch = ctx.packageManager.checkSignatures(caller, ctx.packageName)
        if (sigMatch != PackageManager.SIGNATURE_MATCH) {
            throw SecurityException("Signature mismatch for caller: $caller")
        }
    }

    override fun getType(uri: Uri): String = "vnd.android.cursor.dir/vnd.krillion.scheduled_task"

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?,
    ): Int = 0
}
