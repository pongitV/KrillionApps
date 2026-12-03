package com.krillion.tasks

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.krillion.core.common.KrillionShareHelper
import com.krillion.core.designsystem.R as DesignR
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.core.designsystem.components.KrillionBackupSection
import com.krillion.core.designsystem.components.KrillionConfirmDialog
import com.krillion.core.designsystem.components.KrillionEmptyState
import com.krillion.core.designsystem.components.KrillionSettingsScreen
import com.krillion.core.designsystem.components.KrillionTopAppBar
import com.krillion.core.designsystem.locale.LocalAppResources
import com.krillion.core.designsystem.locale.appString
import com.krillion.tasks.data.TasksUserPreferences
import com.krillion.tasks.model.TaskItem
import com.krillion.tasks.model.TaskList
import com.krillion.tasks.model.TaskPriority
import com.krillion.tasks.model.TaskQuickFilter
import com.krillion.tasks.model.TaskRecurrence
import com.krillion.tasks.model.TaskSortOrder
import com.krillion.tasks.model.TaskSubItem
import com.krillion.tasks.model.TasksDatabase
import com.krillion.tasks.model.TasksEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * Abas inferiores do Krillion Tasks.
 */
enum class TasksTab(
    @param:StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    TASKS(
        labelRes = R.string.tab_tasks,
        selectedIcon = Icons.Rounded.TaskAlt,
        unselectedIcon = Icons.Outlined.TaskAlt,
    ),
    LISTS(
        labelRes = R.string.tab_lists,
        selectedIcon = Icons.AutoMirrored.Rounded.List,
        unselectedIcon = Icons.AutoMirrored.Outlined.List,
    ),
    COMPLETED(
        labelRes = R.string.tab_completed,
        selectedIcon = Icons.Rounded.CheckCircle,
        unselectedIcon = Icons.Outlined.CheckCircle,
    ),
}

/**
 * Tela principal do Krillion Tasks com filtros rápidos, subtarefas, recorrência, listas e backup SAF.
 */
@Composable
fun TasksApp(
    appState: KrillionAppState,
    database: TasksDatabase,
    userPrefs: TasksUserPreferences,
    selectedTab: TasksTab,
    onSelectTab: (TasksTab) -> Unit,
    showSettingsScreen: Boolean,
    onShowSettingsScreen: (Boolean) -> Unit,
    quickFilter: TaskQuickFilter,
    onSelectQuickFilter: (TaskQuickFilter) -> Unit,
    selectedListId: String?,
    onSelectListId: (String?) -> Unit,
    selectedTag: String?,
    onSelectTag: (String?) -> Unit,
    searchActive: Boolean,
    onSearchActiveChange: (Boolean) -> Unit,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onUpsertTask: (TaskItem) -> Unit,
    onToggleTask: (String) -> Unit,
    onToggleSubtask: (String, String) -> Unit,
    onDeleteTask: (String) -> Unit,
    onClearCompleted: () -> Unit,
    onCreateList: (String) -> Unit,
    onRenameList: (String, String) -> Unit,
    onDeleteList: (String) -> Unit,
    onSortOrderChange: (TaskSortOrder) -> Unit,
    onExportBackupJson: suspend () -> String,
    onImportBackupJson: suspend (String) -> Boolean,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val appResources = LocalAppResources.current

    var editingTask by remember { mutableStateOf<TaskItem?>(null) }
    var showTaskDialog by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showTagsMenu by remember { mutableStateOf(false) }
    var showCreateListDialog by remember { mutableStateOf(false) }
    var renamingList by remember { mutableStateOf<TaskList?>(null) }
    var pendingDeleteTask by remember { mutableStateOf<TaskItem?>(null) }
    var pendingDeleteList by remember { mutableStateOf<TaskList?>(null) }
    var pendingClearCompleted by remember { mutableStateOf(false) }

    fun showMessage(message: String) {
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        coroutineScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val json = onExportBackupJson()
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("Output stream unavailable")
                }.isSuccess
            }
            showMessage(
                appResources.getString(if (ok) R.string.backup_exported else R.string.backup_failed),
            )
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        coroutineScope.launch {
            val raw = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        input.readBytes().toString(Charsets.UTF_8)
                    }
                }.getOrNull()
            }
            val imported = if (raw != null) onImportBackupJson(raw) else false
            showMessage(
                appResources.getString(if (imported) R.string.backup_imported else R.string.backup_failed),
            )
        }
    }

    BackHandler(enabled = showSettingsScreen || searchActive) {
        if (showSettingsScreen) {
            onShowSettingsScreen(false)
        } else if (searchActive) {
            onSearchQueryChange("")
            onSearchActiveChange(false)
        }
    }

    val allTags = remember(database.tasks) { TasksEngine.collectDistinctTags(database.tasks) }
    val todayEpochDay = remember { LocalDate.now().toEpochDay() }
    val filteredTasks = remember(
        database.tasks,
        selectedTab,
        quickFilter,
        selectedListId,
        selectedTag,
        searchQuery,
        userPrefs.sortOrder,
        todayEpochDay,
    ) {
        TasksEngine.filterTasks(
            tasks = database.tasks,
            showCompleted = selectedTab == TasksTab.COMPLETED,
            quickFilter = if (selectedTab == TasksTab.TASKS) quickFilter else TaskQuickFilter.ALL,
            selectedListId = if (selectedTab == TasksTab.TASKS) selectedListId else null,
            selectedTag = if (selectedTab == TasksTab.TASKS) selectedTag else null,
            query = searchQuery,
            todayEpochDay = todayEpochDay,
            sortOrder = userPrefs.sortOrder,
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            KrillionTopAppBar(
                title = when {
                    showSettingsScreen -> appString(DesignR.string.krillion_settings_title)
                    selectedTab == TasksTab.TASKS && selectedListId != null ->
                        database.lists.find { it.id == selectedListId }?.name
                            ?: appString(R.string.app_name)
                    else -> appString(selectedTab.labelRes)
                },
                showSettingsScreen = showSettingsScreen,
                themeTransitionState = appState.themeTransitionState,
                onOpenSettings = { onShowSettingsScreen(true) },
                onBackFromSettings = { onShowSettingsScreen(false) },
                actions = {
                    if (selectedTab != TasksTab.LISTS) {
                        IconButton(onClick = { onSearchActiveChange(!searchActive) }) {
                            Icon(
                                imageVector = if (searchActive) Icons.Outlined.Close else Icons.Outlined.Search,
                                contentDescription = appString(R.string.cd_search),
                            )
                        }
                    }
                    if (selectedTab == TasksTab.TASKS) {
                        Box {
                            IconButton(onClick = { showSortMenu = true }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.Sort,
                                    contentDescription = appString(R.string.sort_label),
                                )
                            }
                            DropdownMenu(
                                expanded = showSortMenu,
                                onDismissRequest = { showSortMenu = false },
                            ) {
                                TaskSortOrder.entries.forEach { order ->
                                    val labelRes = when (order) {
                                        TaskSortOrder.PRIORITY_DESC -> R.string.sort_priority
                                        TaskSortOrder.DUE_DATE_ASC -> R.string.sort_due_date
                                        TaskSortOrder.UPDATED_DESC -> R.string.sort_updated
                                    }
                                    DropdownMenuItem(
                                        text = { Text(appString(labelRes)) },
                                        onClick = {
                                            onSortOrderChange(order)
                                            showSortMenu = false
                                        },
                                    )
                                }
                            }
                        }
                    } else if (selectedTab == TasksTab.COMPLETED && filteredTasks.isNotEmpty()) {
                        IconButton(onClick = { pendingClearCompleted = true }) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteSweep,
                                contentDescription = appString(R.string.cd_clear_completed),
                            )
                        }
                    }
                },
            )
        },
        bottomBar = {
            if (!showSettingsScreen) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    TasksTab.entries.forEach { tab ->
                        val selected = tab == selectedTab
                        val label = appString(tab.labelRes)
                        NavigationBarItem(
                            selected = selected,
                            onClick = { onSelectTab(tab) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = label,
                                )
                            },
                            label = { Text(label) },
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            if (!showSettingsScreen && selectedTab != TasksTab.COMPLETED) {
                FloatingActionButton(
                    onClick = {
                        if (selectedTab == TasksTab.LISTS) {
                            showCreateListDialog = true
                        } else {
                            editingTask = TaskItem(title = "", listId = selectedListId)
                            showTaskDialog = true
                        }
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = appString(
                            if (selectedTab == TasksTab.LISTS) R.string.cd_add_list else R.string.cd_add_task,
                        ),
                    )
                }
            }
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        if (showSettingsScreen) {
            KrillionSettingsScreen(
                themePreferences = appState.themePreferences,
                versionName = BuildConfig.VERSION_NAME,
                privacySummary = appString(R.string.pref_privacy_sub),
                onDynamicColorChange = appState.onDynamicColorChange,
                onLanguageChange = appState.onLanguageChange,
                modifier = Modifier.padding(innerPadding),
                extraSections = {
                    KrillionBackupSection(
                        onExportClick = { exportBackupLauncher.launch("krillion-tasks-backup.json") },
                        onImportClick = { importBackupLauncher.launch(arrayOf("application/json", "text/plain")) },
                    )
                },
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (searchActive && selectedTab != TasksTab.LISTS) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = { Text(appString(R.string.search_placeholder)) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                    )
                }

                when (selectedTab) {
                    TasksTab.TASKS -> {
                        // Barra enxuta de filtros rápidos + dropdown para listas e tags
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TaskQuickFilter.entries.forEach { filter ->
                                val labelRes = when (filter) {
                                    TaskQuickFilter.ALL -> R.string.filter_all
                                    TaskQuickFilter.TODAY -> R.string.filter_today
                                    TaskQuickFilter.PENDING -> R.string.filter_pending
                                }
                                FilterChip(
                                    selected = quickFilter == filter && selectedListId == null && selectedTag == null,
                                    onClick = {
                                        onSelectQuickFilter(filter)
                                        if (filter == TaskQuickFilter.ALL) {
                                            onSelectListId(null)
                                            onSelectTag(null)
                                        }
                                    },
                                    label = { Text(appString(labelRes)) },
                                )
                            }

                            if (allTags.isNotEmpty() || selectedTag != null) {
                                Box {
                                    FilterChip(
                                        selected = selectedTag != null,
                                        onClick = { showTagsMenu = true },
                                        label = {
                                            Text(selectedTag ?: appString(R.string.filter_tags_dropdown))
                                        },
                                        trailingIcon = {
                                            Icon(
                                                imageVector = Icons.Outlined.ArrowDropDown,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        },
                                    )
                                    DropdownMenu(
                                        expanded = showTagsMenu,
                                        onDismissRequest = { showTagsMenu = false },
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text(appString(R.string.filter_all_tags)) },
                                            onClick = {
                                                onSelectTag(null)
                                                showTagsMenu = false
                                            },
                                        )
                                        allTags.forEach { tag ->
                                            DropdownMenuItem(
                                                text = { Text("#$tag") },
                                                onClick = {
                                                    onSelectTag(tag)
                                                    showTagsMenu = false
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        TaskListFeed(
                            tasks = filteredTasks,
                            lists = database.lists,
                            emptyTitle = appString(R.string.empty_tasks_title),
                            emptySubtitle = appString(R.string.empty_tasks_sub),
                            onToggleTask = { task ->
                                val willRecur = !task.completed && task.recurrence != TaskRecurrence.NONE
                                onToggleTask(task.id)
                                if (willRecur) {
                                    showMessage(appResources.getString(R.string.recurring_spawned_msg))
                                }
                            },
                            onToggleSubtask = onToggleSubtask,
                            onEditTask = { task ->
                                editingTask = task
                                showTaskDialog = true
                            },
                            onShareTask = { task ->
                                val listName = database.lists.find { it.id == task.listId }?.name
                                val markdown = TasksEngine.toMarkdown(task, listName = listName)
                                KrillionShareHelper.sharePlainText(
                                    context = context,
                                    title = task.title,
                                    body = markdown,
                                    chooserTitle = appResources.getString(DesignR.string.krillion_cd_share),
                                )
                            },
                            onRequestDelete = { pendingDeleteTask = it },
                        )
                    }

                    TasksTab.LISTS -> {
                        if (database.lists.isEmpty()) {
                            KrillionEmptyState(
                                icon = Icons.AutoMirrored.Outlined.List,
                                title = appString(R.string.empty_lists_title),
                                subtitle = appString(R.string.empty_lists_sub),
                            )
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                items(items = database.lists, key = { it.id }) { list ->
                                    val count = database.tasks.count { !it.completed && it.listId == list.id }
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                onSelectListId(list.id)
                                                onSelectTab(TasksTab.TASKS)
                                            },
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = list.name,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                )
                                                Text(
                                                    text = appResources.getString(R.string.list_count_tasks, count),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            IconButton(onClick = { renamingList = list }) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Edit,
                                                    contentDescription = appString(R.string.cd_edit),
                                                )
                                            }
                                            IconButton(onClick = { pendingDeleteList = list }) {
                                                Icon(
                                                    imageVector = Icons.Outlined.DeleteOutline,
                                                    contentDescription = appString(R.string.cd_delete),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    TasksTab.COMPLETED -> {
                        TaskListFeed(
                            tasks = filteredTasks,
                            lists = database.lists,
                            emptyTitle = appString(R.string.empty_completed_title),
                            emptySubtitle = appString(R.string.empty_completed_sub),
                            onToggleTask = { onToggleTask(it.id) },
                            onToggleSubtask = onToggleSubtask,
                            onEditTask = { task ->
                                editingTask = task
                                showTaskDialog = true
                            },
                            onShareTask = { task ->
                                val listName = database.lists.find { it.id == task.listId }?.name
                                KrillionShareHelper.sharePlainText(
                                    context = context,
                                    title = task.title,
                                    body = TasksEngine.toMarkdown(task, listName = listName),
                                    chooserTitle = appResources.getString(DesignR.string.krillion_cd_share),
                                )
                            },
                            onRequestDelete = { pendingDeleteTask = it },
                        )
                    }
                }
            }
        }
    }

    if (showTaskDialog && editingTask != null) {
        TaskEditorDialog(
            initialTask = editingTask!!,
            lists = database.lists,
            onDismiss = {
                showTaskDialog = false
                editingTask = null
            },
            onSave = { saved ->
                onUpsertTask(saved)
                showTaskDialog = false
                editingTask = null
            },
        )
    }

    if (showCreateListDialog || renamingList != null) {
        val target = renamingList
        var text by remember(target) { mutableStateOf(target?.name.orEmpty()) }
        AlertDialog(
            onDismissRequest = {
                showCreateListDialog = false
                renamingList = null
            },
            title = {
                Text(
                    appString(if (target == null) R.string.dialog_new_list else R.string.dialog_rename_list),
                )
            },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text(appString(R.string.field_list_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (target == null) {
                            onCreateList(text)
                        } else {
                            onRenameList(target.id, text)
                        }
                        showCreateListDialog = false
                        renamingList = null
                    },
                    enabled = text.isNotBlank(),
                ) {
                    Text(appString(if (target == null) R.string.btn_create else R.string.btn_save))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showCreateListDialog = false
                        renamingList = null
                    },
                ) {
                    Text(appString(DesignR.string.krillion_btn_cancel))
                }
            },
        )
    }

    pendingDeleteTask?.let { task ->
        KrillionConfirmDialog(
            title = appString(R.string.confirm_delete_task_title),
            message = appString(R.string.confirm_delete_task_msg),
            onConfirm = {
                onDeleteTask(task.id)
                pendingDeleteTask = null
            },
            onDismiss = { pendingDeleteTask = null },
        )
    }

    pendingDeleteList?.let { list ->
        KrillionConfirmDialog(
            title = appString(R.string.confirm_delete_list_title),
            message = appString(R.string.confirm_delete_list_msg),
            onConfirm = {
                if (selectedListId == list.id) onSelectListId(null)
                onDeleteList(list.id)
                pendingDeleteList = null
            },
            onDismiss = { pendingDeleteList = null },
        )
    }

    if (pendingClearCompleted) {
        KrillionConfirmDialog(
            title = appString(R.string.confirm_clear_completed_title),
            message = appString(R.string.confirm_clear_completed_msg),
            onConfirm = {
                onClearCompleted()
                pendingClearCompleted = false
            },
            onDismiss = { pendingClearCompleted = false },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TaskListFeed(
    tasks: List<TaskItem>,
    lists: List<TaskList>,
    emptyTitle: String,
    emptySubtitle: String,
    onToggleTask: (TaskItem) -> Unit,
    onToggleSubtask: (String, String) -> Unit,
    onEditTask: (TaskItem) -> Unit,
    onShareTask: (TaskItem) -> Unit,
    onRequestDelete: (TaskItem) -> Unit,
) {
    if (tasks.isEmpty()) {
        KrillionEmptyState(
            icon = Icons.Outlined.TaskAlt,
            title = emptyTitle,
            subtitle = emptySubtitle,
        )
        return
    }

    val dateFormatter = remember { DateTimeFormatter.ISO_LOCAL_DATE }
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(items = tasks, key = { it.id }) { task ->
            val listName = lists.find { it.id == task.listId }?.name
            val priorityTint = when (task.priority) {
                TaskPriority.URGENT -> MaterialTheme.colorScheme.error
                TaskPriority.HIGH -> MaterialTheme.colorScheme.primary
                TaskPriority.MEDIUM -> MaterialTheme.colorScheme.secondary
                TaskPriority.LOW -> MaterialTheme.colorScheme.onSurfaceVariant
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onEditTask(task) },
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (task.priority == TaskPriority.URGENT && !task.completed) {
                        MaterialTheme.colorScheme.error.copy(alpha = 0.6f)
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    },
                ),
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = task.completed,
                            onCheckedChange = { onToggleTask(task) },
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = task.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                textDecoration = if (task.completed) TextDecoration.LineThrough else null,
                                color = if (task.completed) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (task.notes.isNotBlank()) {
                                Text(
                                    text = task.notes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        IconButton(onClick = { onShareTask(task) }) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = appString(DesignR.string.krillion_cd_share),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        IconButton(onClick = { onRequestDelete(task) }) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = appString(R.string.cd_delete),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    if (task.subtasks.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        task.subtasks.take(4).forEach { sub ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 28.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(
                                    checked = sub.completed,
                                    onCheckedChange = { onToggleSubtask(task.id, sub.id) },
                                )
                                Text(
                                    text = sub.text,
                                    style = MaterialTheme.typography.bodySmall,
                                    textDecoration = if (sub.completed) TextDecoration.LineThrough else null,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    FlowRow(
                        modifier = Modifier.padding(start = 12.dp, top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        MetaBadge(
                            text = priorityLabel(task.priority),
                            color = priorityTint,
                        )
                        if (task.dueDateEpochDay != null) {
                            MetaBadge(
                                text = LocalDate.ofEpochDay(task.dueDateEpochDay).format(dateFormatter),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (task.recurrence != TaskRecurrence.NONE) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.Repeat,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp),
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                MetaBadge(
                                    text = recurrenceLabel(task.recurrence),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                        if (!listName.isNullOrBlank()) {
                            MetaBadge(text = listName, color = MaterialTheme.colorScheme.secondary)
                        }
                        task.tags.forEach { tag ->
                            MetaBadge(text = "#$tag", color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetaBadge(text: String, color: Color) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = color,
        fontWeight = FontWeight.Medium,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TaskEditorDialog(
    initialTask: TaskItem,
    lists: List<TaskList>,
    onDismiss: () -> Unit,
    onSave: (TaskItem) -> Unit,
) {
    var title by remember { mutableStateOf(initialTask.title) }
    var notes by remember { mutableStateOf(initialTask.notes) }
    var tagsText by remember { mutableStateOf(initialTask.tags.joinToString(", ")) }
    var priority by remember { mutableStateOf(initialTask.priority) }
    var recurrence by remember { mutableStateOf(initialTask.recurrence) }
    var dueDateEpochDay by remember { mutableStateOf(initialTask.dueDateEpochDay) }
    var listId by remember { mutableStateOf(initialTask.listId) }
    val subtasks = remember { mutableStateListOf<TaskSubItem>().apply { addAll(initialTask.subtasks) } }
    var newSubtaskText by remember { mutableStateOf("") }

    val todayEpoch = remember { LocalDate.now().toEpochDay() }
    val isEditing = initialTask.title.isNotBlank() || initialTask.notes.isNotBlank()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(appString(if (isEditing) R.string.dialog_edit_task else R.string.dialog_new_task))
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(appString(R.string.field_title)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(appString(R.string.field_notes)) },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = tagsText,
                    onValueChange = { tagsText = it },
                    label = { Text(appString(R.string.field_tags)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Text(
                    text = appString(R.string.field_priority),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TaskPriority.entries.forEach { item ->
                        FilterChip(
                            selected = priority == item,
                            onClick = { priority = item },
                            label = { Text(priorityLabel(item)) },
                        )
                    }
                }

                Text(
                    text = appString(R.string.field_due_date),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val dueOptions = listOf(
                        null to appString(R.string.due_none),
                        todayEpoch to appString(R.string.due_today),
                        (todayEpoch + 1L) to appString(R.string.due_tomorrow),
                        (todayEpoch + 7L) to appString(R.string.due_next_week),
                    )
                    dueOptions.forEach { (epoch, label) ->
                        FilterChip(
                            selected = dueDateEpochDay == epoch,
                            onClick = { dueDateEpochDay = epoch },
                            label = { Text(label) },
                        )
                    }
                }

                Text(
                    text = appString(R.string.field_recurrence),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TaskRecurrence.entries.forEach { item ->
                        FilterChip(
                            selected = recurrence == item,
                            onClick = { recurrence = item },
                            label = { Text(recurrenceLabel(item)) },
                        )
                    }
                }

                if (lists.isNotEmpty()) {
                    Text(
                        text = appString(R.string.field_list),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = listId == null,
                            onClick = { listId = null },
                            label = { Text(appString(R.string.list_none)) },
                        )
                        lists.forEach { list ->
                            FilterChip(
                                selected = listId == list.id,
                                onClick = { listId = list.id },
                                label = { Text(list.name) },
                            )
                        }
                    }
                }

                HorizontalDivider()
                Text(
                    text = appString(R.string.field_subtasks),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                subtasks.forEachIndexed { index, sub ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = sub.completed,
                            onCheckedChange = { checked ->
                                subtasks[index] = sub.copy(completed = checked)
                            },
                        )
                        Text(
                            text = sub.text,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        IconButton(onClick = { subtasks.removeAt(index) }) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = appString(R.string.cd_delete),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = newSubtaskText,
                        onValueChange = { newSubtaskText = it },
                        placeholder = { Text(appString(R.string.field_add_subtask)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = {
                            val trimmed = newSubtaskText.trim()
                            if (trimmed.isNotEmpty()) {
                                subtasks.add(TaskSubItem(text = trimmed))
                                newSubtaskText = ""
                            }
                        },
                        enabled = newSubtaskText.isNotBlank(),
                    ) {
                        Text(appString(R.string.btn_add))
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsedTags = tagsText.split(",")
                        .map { it.trim().removePrefix("#") }
                        .filter { it.isNotEmpty() }
                        .distinct()
                    onSave(
                        initialTask.copy(
                            title = title.trim(),
                            notes = notes.trim(),
                            tags = parsedTags,
                            priority = priority,
                            recurrence = recurrence,
                            dueDateEpochDay = dueDateEpochDay,
                            listId = listId,
                            subtasks = subtasks.toList(),
                        ),
                    )
                },
                enabled = title.isNotBlank(),
            ) {
                Text(appString(R.string.btn_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(appString(DesignR.string.krillion_btn_cancel))
            }
        },
    )
}

@Composable
private fun priorityLabel(priority: TaskPriority): String = when (priority) {
    TaskPriority.LOW -> appString(R.string.priority_low)
    TaskPriority.MEDIUM -> appString(R.string.priority_medium)
    TaskPriority.HIGH -> appString(R.string.priority_high)
    TaskPriority.URGENT -> appString(R.string.priority_urgent)
}

@Composable
private fun recurrenceLabel(recurrence: TaskRecurrence): String = when (recurrence) {
    TaskRecurrence.NONE -> appString(R.string.recurrence_none)
    TaskRecurrence.DAILY -> appString(R.string.recurrence_daily)
    TaskRecurrence.WEEKLY -> appString(R.string.recurrence_weekly)
    TaskRecurrence.MONTHLY -> appString(R.string.recurrence_monthly)
}
