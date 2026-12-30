package com.krillion.tasks

import android.content.Intent
import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.krillion.core.designsystem.app.KrillionActivity
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.tasks.alarm.TaskReminderScheduler
import com.krillion.tasks.data.TasksRepository
import com.krillion.tasks.data.TasksUserPreferences
import com.krillion.tasks.model.TaskQuickFilter
import com.krillion.tasks.model.TasksEngine
import kotlinx.coroutines.launch

/**
 * Activity principal do Krillion Tasks herdando splash, troca de tema e recepção via ACTION_SEND.
 */
class MainActivity : KrillionActivity() {
    companion object {
        const val EXTRA_OPEN_TASK_ID = "com.krillion.tasks.EXTRA_OPEN_TASK_ID"
        const val EXTRA_CREATE_TASK = "com.krillion.tasks.EXTRA_CREATE_TASK"
    }

    private var pendingOpenTaskId by mutableStateOf<String?>(null)
    private var pendingCreateTask by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        pendingOpenTaskId = intent?.getStringExtra(EXTRA_OPEN_TASK_ID)?.takeIf { it.isNotBlank() }
        pendingCreateTask = intent?.getBooleanExtra(EXTRA_CREATE_TASK, false) == true
        super.onCreate(savedInstanceState)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.getStringExtra(EXTRA_OPEN_TASK_ID)?.takeIf { it.isNotBlank() }?.let {
            pendingOpenTaskId = it
        }
        if (intent.getBooleanExtra(EXTRA_CREATE_TASK, false)) {
            pendingCreateTask = true
        }
    }

    @Composable
    override fun KrillionContent(
        appState: KrillionAppState,
        hostContent: @Composable (@Composable () -> Unit) -> Unit,
    ) {
        val repository = remember { TasksRepository(applicationContext) }
        val database by repository.database.collectAsStateWithLifecycle()
        val prefs by repository.preferences.collectAsStateWithLifecycle(
            initialValue = TasksUserPreferences(),
        )
        val coroutineScope = rememberCoroutineScope()

        // Estados elevados acima do hostContent para manter sincronizadas as duas camadas da transição líquida
        var selectedTab by rememberSaveable { mutableStateOf(TasksTab.TASKS) }
        var showSettingsScreen by rememberSaveable { mutableStateOf(false) }
        var selectedFilterId by rememberSaveable { mutableStateOf<String?>(null) }
        var matrixView by rememberSaveable { mutableStateOf(false) }
        var selectedListId by rememberSaveable { mutableStateOf<String?>(null) }
        var selectedTag by rememberSaveable { mutableStateOf<String?>(null) }
        var searchActive by rememberSaveable { mutableStateOf(false) }
        var searchQuery by rememberSaveable { mutableStateOf("") }

        LaunchedEffect(Unit) {
            TaskReminderScheduler.rescheduleAll(applicationContext, database.tasks)
        }

        // Converte texto compartilhado por outros apps (ex.: Notes) em nova tarefa local
        val sharedPayload = appState.incomingSharedPayload
        LaunchedEffect(sharedPayload) {
            if (sharedPayload != null) {
                val created = TasksEngine.parseSharedTextToTask(
                    title = sharedPayload.title,
                    body = sharedPayload.body,
                )
                repository.upsertTask(created)
                selectedTab = TasksTab.TASKS
                appState.onConsumeSharedPayload()
            }
        }

        hostContent {
            TasksApp(
                appState = appState,
                database = database,
                userPrefs = prefs,
                selectedTab = selectedTab,
                onSelectTab = { selectedTab = it },
                showSettingsScreen = showSettingsScreen,
                onShowSettingsScreen = { showSettingsScreen = it },
                selectedFilterId = selectedFilterId,
                onSelectFilterId = { selectedFilterId = it },
                matrixView = matrixView,
                onToggleMatrixView = { matrixView = !matrixView },
                selectedListId = selectedListId,
                onSelectListId = { selectedListId = it },
                selectedTag = selectedTag,
                onSelectTag = { selectedTag = it },
                searchActive = searchActive,
                onSearchActiveChange = { searchActive = it },
                searchQuery = searchQuery,
                onSearchQueryChange = { searchQuery = it },
                onUpsertTask = { task -> coroutineScope.launch { repository.upsertTask(task) } },
                onToggleTask = { id -> coroutineScope.launch { repository.toggleTaskCompleted(id) } },
                onToggleSubtask = { tid, sid ->
                    coroutineScope.launch { repository.toggleSubtask(tid, sid) }
                },
                onDeleteTask = { id -> coroutineScope.launch { repository.deleteTask(id) } },
                onClearCompleted = { coroutineScope.launch { repository.clearCompletedTasks() } },
                onCreateList = { name -> coroutineScope.launch { repository.createList(name) } },
                onRenameList = { id, name -> coroutineScope.launch { repository.renameList(id, name) } },
                onDeleteList = { id -> coroutineScope.launch { repository.deleteList(id) } },
                onSortOrderChange = { order -> coroutineScope.launch { repository.setSortOrder(order) } },
                onCreateFilter = { label, rule -> coroutineScope.launch { repository.createFilter(label, rule) } },
                onUpdateFilter = { id, label, rule -> coroutineScope.launch { repository.updateFilter(id, label, rule) } },
                onDeleteFilter = { id -> coroutineScope.launch { repository.deleteFilter(id) } },
                onMoveFilter = { id, delta -> coroutineScope.launch { repository.moveFilter(id, delta) } },
                onResetDefaultFilters = { coroutineScope.launch { repository.resetDefaultFilters() } },
                onLogFocusMinutes = { taskId, mins -> coroutineScope.launch { repository.addFocusMinutes(taskId, mins) } },
                onExportBackupJson = { repository.exportBackupJson() },
                onImportBackupJson = { raw -> repository.importBackupJson(raw) },
                openTaskId = pendingOpenTaskId,
                onConsumeOpenTaskId = { pendingOpenTaskId = null },
                openCreateTask = pendingCreateTask,
                onConsumeOpenCreateTask = { pendingCreateTask = false },
            )
        }
    }
}
