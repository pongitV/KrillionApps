package com.krillion.tasks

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
import com.krillion.tasks.data.TasksRepository
import com.krillion.tasks.data.TasksUserPreferences
import com.krillion.tasks.model.TaskQuickFilter
import com.krillion.tasks.model.TasksEngine
import kotlinx.coroutines.launch

/**
 * Activity principal do Krillion Tasks herdando splash, troca de tema e recepção via ACTION_SEND.
 */
class MainActivity : KrillionActivity() {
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
        var quickFilter by rememberSaveable { mutableStateOf(TaskQuickFilter.ALL) }
        var selectedListId by rememberSaveable { mutableStateOf<String?>(null) }
        var selectedTag by rememberSaveable { mutableStateOf<String?>(null) }
        var searchActive by rememberSaveable { mutableStateOf(false) }
        var searchQuery by rememberSaveable { mutableStateOf("") }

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
                quickFilter = quickFilter,
                onSelectQuickFilter = { quickFilter = it },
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
                onExportBackupJson = { repository.exportBackupJson() },
                onImportBackupJson = { raw -> repository.importBackupJson(raw) },
            )
        }
    }
}
