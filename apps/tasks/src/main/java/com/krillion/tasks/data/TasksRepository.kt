package com.krillion.tasks.data

import android.content.Context
import android.content.Intent
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.krillion.core.common.AtomicFileStore
import com.krillion.core.common.KrillionFilterMutations
import com.krillion.core.common.KrillionTasksCalendarContract
import com.krillion.tasks.alarm.TaskReminderScheduler
import com.krillion.tasks.model.TaskItem
import com.krillion.tasks.model.TaskList
import com.krillion.tasks.model.TaskSortOrder
import com.krillion.tasks.model.TasksDatabase
import com.krillion.tasks.model.TasksEngine
import com.krillion.tasks.model.TasksJsonCodec
import com.krillion.tasks.model.defaultTaskFilters
import com.krillion.tasks.widget.TasksWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

private val Context.tasksDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "krillion_tasks_prefs",
)

data class TasksUserPreferences(
    val sortOrder: TaskSortOrder = TaskSortOrder.PRIORITY_DESC,
)

/**
 * Repositório local sem rede/telemetria para tarefas, listas, recorrências e backup SAF.
 */
class TasksRepository(context: Context) {
    private val appContext = context.applicationContext
    private val dbFile = File(appContext.filesDir, "krillion_tasks_db.json")
    private val mutex = Mutex()

    private object Keys {
        val SORT_ORDER = stringPreferencesKey("sort_order")
    }

    private val _database = MutableStateFlow(loadInitialDatabase())
    val database: StateFlow<TasksDatabase> = _database.asStateFlow()

    val preferences: Flow<TasksUserPreferences> = appContext.tasksDataStore.data.map { prefs ->
        val sort = runCatching {
            TaskSortOrder.valueOf(prefs[Keys.SORT_ORDER] ?: TaskSortOrder.PRIORITY_DESC.name)
        }.getOrDefault(TaskSortOrder.PRIORITY_DESC)
        TasksUserPreferences(sortOrder = sort)
    }

    private fun loadInitialDatabase(): TasksDatabase {
        val raw = AtomicFileStore.readTextOrNull(dbFile) ?: return TasksDatabase()
        return runCatching { TasksJsonCodec.decode(raw) }.getOrDefault(TasksDatabase())
    }

    private suspend fun mutate(transform: (TasksDatabase) -> TasksDatabase) {
        withContext(Dispatchers.IO) {
            mutex.withLock {
                val updated = transform(_database.value)
                AtomicFileStore.writeTextAtomic(dbFile, TasksJsonCodec.encode(updated))
                _database.value = updated
            }
            TasksWidgetProvider.requestUpdate(appContext)
            TaskReminderScheduler.rescheduleAll(appContext, _database.value.tasks)
            runCatching {
                appContext.contentResolver.notifyChange(KrillionTasksCalendarContract.CONTENT_URI, null)
            }
            runCatching {
                appContext.sendBroadcast(
                    Intent(KrillionTasksCalendarContract.ACTION_TASKS_CHANGED)
                        .setPackage(KrillionTasksCalendarContract.CALENDAR_PACKAGE),
                )
            }
        }
    }

    suspend fun upsertTask(task: TaskItem) {
        if (task.title.isBlank() && task.notes.isBlank() && task.subtasks.isEmpty()) return
        val now = System.currentTimeMillis()
        mutate { db ->
            val exists = db.tasks.any { it.id == task.id }
            val normalized = task.copy(updatedAt = now)
            val newTasks = if (exists) {
                db.tasks.map { if (it.id == task.id) normalized else it }
            } else {
                listOf(normalized) + db.tasks
            }
            db.copy(tasks = newTasks)
        }
    }

    suspend fun toggleTaskCompleted(taskId: String) {
        val now = System.currentTimeMillis()
        mutate { db ->
            val target = db.tasks.find { it.id == taskId } ?: return@mutate db
            val nowCompleted = !target.completed
            val updatedTarget = target.copy(
                completed = nowCompleted,
                completedAt = if (nowCompleted) now else null,
                updatedAt = now,
            )
            val nextOccurrence = if (nowCompleted) {
                TasksEngine.spawnNextOccurrence(target, nowMillis = now)
            } else {
                null
            }
            val replaced = db.tasks.map { if (it.id == taskId) updatedTarget else it }
            val finalTasks = if (nextOccurrence != null) listOf(nextOccurrence) + replaced else replaced
            db.copy(tasks = finalTasks)
        }
    }

    suspend fun toggleSubtask(taskId: String, subtaskId: String) {
        val now = System.currentTimeMillis()
        mutate { db ->
            db.copy(
                tasks = db.tasks.map { task ->
                    if (task.id != taskId) return@map task
                    task.copy(
                        subtasks = task.subtasks.map { sub ->
                            if (sub.id == subtaskId) sub.copy(completed = !sub.completed) else sub
                        },
                        updatedAt = now,
                    )
                },
            )
        }
    }

    suspend fun deleteTask(taskId: String) {
        mutate { db ->
            db.copy(tasks = db.tasks.filterNot { it.id == taskId })
        }
    }

    suspend fun clearCompletedTasks() {
        mutate { db ->
            db.copy(tasks = db.tasks.filterNot { it.completed })
        }
    }

    suspend fun createList(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        mutate { db ->
            db.copy(lists = db.lists + TaskList(name = trimmed))
        }
    }

    suspend fun renameList(listId: String, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        mutate { db ->
            db.copy(lists = db.lists.map { if (it.id == listId) it.copy(name = trimmed) else it })
        }
    }

    suspend fun deleteList(listId: String) {
        mutate { db ->
            db.copy(
                lists = db.lists.filterNot { it.id == listId },
                tasks = db.tasks.map { if (it.listId == listId) it.copy(listId = null) else it },
            )
        }
    }

    suspend fun setSortOrder(order: TaskSortOrder) {
        appContext.tasksDataStore.edit { it[Keys.SORT_ORDER] = order.name }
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
            db.copy(filters = defaultTaskFilters())
        }
    }

    suspend fun addFocusMinutes(taskId: String, minutes: Int) {
        if (minutes <= 0) return
        val now = System.currentTimeMillis()
        mutate { db ->
            db.copy(
                tasks = db.tasks.map { task ->
                    if (task.id == taskId) {
                        task.copy(focusedMinutes = task.focusedMinutes + minutes, updatedAt = now)
                    } else {
                        task
                    }
                },
            )
        }
    }

    suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
        mutex.withLock { TasksJsonCodec.encode(_database.value) }
    }

    suspend fun importBackupJson(rawJson: String): Boolean = runCatching {
        val decoded = TasksJsonCodec.decode(rawJson)
        mutate { current ->
            val mergedLists = (current.lists + decoded.lists).distinctBy { it.id }
            val mergedTasks = (current.tasks + decoded.tasks).distinctBy { it.id }
            val mergedFilters = (current.filters + decoded.filters).distinctBy { it.id }
            current.copy(lists = mergedLists, tasks = mergedTasks, filters = mergedFilters)
        }
        true
    }.getOrDefault(false)
}
