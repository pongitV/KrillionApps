package com.krillion.tasks

import com.krillion.core.designsystem.components.rememberKrillionUndo
import androidx.compose.runtime.saveable.rememberSaveable
import com.krillion.core.designsystem.components.KrillionTimer
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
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
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.krillion.core.common.KrillionShareHelper
import com.krillion.core.common.KrillionViewPrefsRepository
import com.krillion.core.designsystem.R as DesignR
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.core.designsystem.components.KrillionGlideNavigationBar
import com.krillion.core.designsystem.components.LocalKrillionDockBottomPadding
import com.krillion.core.designsystem.components.krillionListPaddingWithDock
import com.krillion.core.designsystem.components.withoutBottom
import com.krillion.core.designsystem.components.KrillionNavItem
import androidx.compose.ui.graphics.TransformOrigin
import com.krillion.core.designsystem.components.KrillionExpandableSearchFab
import com.krillion.core.designsystem.theme.LocalKrillionSemanticColors
import com.krillion.core.designsystem.components.krillionMagneticPress
import com.krillion.core.designsystem.components.krillionScrollVelocityTilt
import com.krillion.core.designsystem.components.KrillionOriginMenu
import com.krillion.core.designsystem.components.KrillionActionInputBar
import com.krillion.core.designsystem.components.KrillionActiveSearchChip
import com.krillion.core.designsystem.components.KrillionBackupSection
import com.krillion.core.designsystem.components.KrillionConfirmDialog
import com.krillion.core.designsystem.components.KrillionDropdownSelector
import com.krillion.core.designsystem.components.KrillionEditableFilterBar
import com.krillion.core.designsystem.components.KrillionEmptyState
import com.krillion.core.designsystem.components.KrillionFloatingSearchFab
import com.krillion.core.designsystem.components.KrillionGridSortConfig
import com.krillion.core.designsystem.components.KrillionGridSortDialog
import com.krillion.core.designsystem.components.KrillionSearchDialog
import com.krillion.core.designsystem.components.KrillionSettingsScreen
import com.krillion.core.designsystem.components.KrillionBadge
import com.krillion.core.designsystem.components.KrillionBundledCard
import com.krillion.core.designsystem.components.KrillionIconBadge
import com.krillion.core.designsystem.components.KrillionPrimaryFab
import com.krillion.core.designsystem.components.KrillionSwipeCard
import com.krillion.core.designsystem.components.KrillionTabTransition
import com.krillion.core.designsystem.components.krillionPressScale
import com.krillion.core.designsystem.components.KrillionAdaptiveNavigationLayout
import com.krillion.core.designsystem.components.KrillionModalSheet
import com.krillion.core.designsystem.components.rememberKrillionJsonBackupLaunchers
import com.krillion.core.designsystem.components.KrillionSortOption
import com.krillion.core.designsystem.components.KrillionTokens
import com.krillion.core.designsystem.components.KrillionTopAppBar
import com.krillion.core.designsystem.locale.LocalAppResources
import com.krillion.core.designsystem.locale.appString
import com.krillion.tasks.data.TasksUserPreferences
import com.krillion.tasks.model.NaturalDateParser
import com.krillion.tasks.model.TaskItem
import com.krillion.tasks.model.TaskList
import com.krillion.tasks.model.TaskPriority
import com.krillion.tasks.model.TaskRecurrence
import com.krillion.tasks.model.TaskSortOrder
import com.krillion.tasks.model.TaskSubItem
import com.krillion.tasks.model.TasksDatabase
import com.krillion.tasks.model.TasksEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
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
    selectedFilterId: String?,
    onSelectFilterId: (String?) -> Unit,
    matrixView: Boolean,
    onToggleMatrixView: () -> Unit,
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
    onCreateFilter: (String, String) -> Unit,
    onUpdateFilter: (String, String, String) -> Unit,
    onDeleteFilter: (String) -> Unit,
    onMoveFilter: (String, Int) -> Unit,
    onResetDefaultFilters: () -> Unit,
    onLogFocusMinutes: (String, Int) -> Unit,
    onExportBackupJson: suspend () -> String,
    onImportBackupJson: suspend (String) -> Boolean,
    openTaskId: String? = null,
    onConsumeOpenTaskId: () -> Unit = {},
    openCreateTask: Boolean = false,
    onConsumeOpenCreateTask: () -> Unit = {},
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val offerUndo = rememberKrillionUndo(snackbarHostState)
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val appResources = LocalAppResources.current

    var editingTask by remember { mutableStateOf<TaskItem?>(null) }
    var showTaskDialog by remember { mutableStateOf(false) }
    var focusTargetId by rememberSaveable { mutableStateOf<String?>(null) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showTagsMenu by remember { mutableStateOf(false) }
    var showCreateListDialog by remember { mutableStateOf(false) }
    var renamingList by remember { mutableStateOf<TaskList?>(null) }
    var pendingDeleteTask by remember { mutableStateOf<TaskItem?>(null) }
    var pendingDeleteList by remember { mutableStateOf<TaskList?>(null) }
    var pendingClearCompleted by remember { mutableStateOf(false) }
    val viewPrefsRepo = remember { KrillionViewPrefsRepository(context, "tasks") }
    val initialPrefs = remember { viewPrefsRepo.load() }
    var gridSort by remember {
        mutableStateOf(
            KrillionGridSortConfig(
                isGrid = initialPrefs.isGrid,
                columns = initialPrefs.gridColumns.coerceIn(1, 6),
                sortFieldId = userPrefs.sortOrder.name,
                sortAscending = initialPrefs.sortAscending,
            ),
        )
    }
    var showGridSortDialog by remember { mutableStateOf(false) }

    LaunchedEffect(openTaskId, database.tasks) {
        val targetId = openTaskId?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
        val task = database.tasks.firstOrNull { it.id == targetId } ?: return@LaunchedEffect
        onShowSettingsScreen(false)
        onSelectTab(if (task.completed) TasksTab.COMPLETED else TasksTab.TASKS)
        editingTask = task
        showTaskDialog = true
        onConsumeOpenTaskId()
    }

    LaunchedEffect(openCreateTask) {
        if (!openCreateTask) return@LaunchedEffect
        onShowSettingsScreen(false)
        onSelectTab(TasksTab.TASKS)
        editingTask = TaskItem(title = "", listId = selectedListId)
        showTaskDialog = true
        onConsumeOpenCreateTask()
    }

    fun showMessage(message: String) {
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    val backupLaunchers = rememberKrillionJsonBackupLaunchers(
        onExportJson = onExportBackupJson,
        onImportJson = onImportBackupJson,
        onExportFinished = { ok ->
            showMessage(appResources.getString(if (ok) R.string.backup_exported else R.string.backup_failed))
        },
        onImportFinished = { imported ->
            showMessage(appResources.getString(if (imported) R.string.backup_imported else R.string.backup_failed))
        },
    )

    BackHandler(enabled = showSettingsScreen || searchActive) {
        if (showSettingsScreen) {
            onShowSettingsScreen(false)
        } else if (searchActive) {
            onSearchQueryChange("")
            onSearchActiveChange(false)
        }
    }
    com.krillion.core.designsystem.components.KrillionTabBackStackHandler(
        currentTab = selectedTab,
        onNavigateToTab = onSelectTab,
        enabled = !showSettingsScreen && !searchActive,
    )

    val allTags = remember(database.tasks) { TasksEngine.collectDistinctTags(database.tasks) }
    val todayEpochDay = remember { LocalDate.now().toEpochDay() }
    val activeFilter = remember(database.filters, selectedFilterId) {
        database.filters.firstOrNull { it.id == selectedFilterId }
    }
    val filteredTasks = remember(
        database.tasks,
        selectedTab,
        activeFilter,
        selectedListId,
        selectedTag,
        searchQuery,
        userPrefs.sortOrder,
        todayEpochDay,
    ) {
        TasksEngine.filterTasks(
            tasks = database.tasks,
            showCompleted = selectedTab == TasksTab.COMPLETED,
            customFilter = if (selectedTab == TasksTab.TASKS) activeFilter else null,
            selectedListId = if (selectedTab == TasksTab.TASKS) selectedListId else null,
            selectedTag = if (selectedTab == TasksTab.TASKS) selectedTag else null,
            query = searchQuery,
            todayEpochDay = todayEpochDay,
            sortOrder = userPrefs.sortOrder,
        )
    }

    val navItems = TasksTab.entries.map { tab ->
        val label = appString(tab.labelRes)
        KrillionNavItem(label = label, icon = tab.unselectedIcon, selectedIcon = tab.selectedIcon, contentDescription = label)
    }

    KrillionAdaptiveNavigationLayout(
        items = navItems,
        selectedIndex = selectedTab.ordinal,
        onSelect = { idx -> onSelectTab(TasksTab.entries[idx]) },
        showNavigation = !showSettingsScreen,
    ) { isExpandedWidth ->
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
                onOpenGridSort = if (selectedTab == TasksTab.TASKS || selectedTab == TasksTab.COMPLETED) {
                    { showGridSortDialog = true }
                } else {
                    null
                },
                actions = {
                    if (selectedTab == TasksTab.TASKS) {
                        IconButton(onClick = onToggleMatrixView) {
                            Icon(
                                imageVector = if (matrixView) Icons.AutoMirrored.Outlined.List else Icons.Outlined.GridView,
                                contentDescription = appString(if (matrixView) R.string.cd_view_list else R.string.cd_view_matrix),
                                tint = if (matrixView) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            )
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
            if (!isExpandedWidth && !showSettingsScreen && !searchActive) {
                KrillionGlideNavigationBar(
                    items = navItems,
                    selectedIndex = selectedTab.ordinal,
                    onSelect = { idx -> onSelectTab(TasksTab.entries[idx]) },
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                )
            }
        },
        floatingActionButton = {
            if (!showSettingsScreen && selectedTab != TasksTab.COMPLETED && !searchActive) {
                KrillionPrimaryFab(
                    icon = Icons.Outlined.Add,
                    contentDescription = appString(
                        if (selectedTab == TasksTab.LISTS) R.string.cd_add_list else R.string.cd_add_task,
                    ),
                    onClick = {
                        if (selectedTab == TasksTab.LISTS) {
                            showCreateListDialog = true
                        } else {
                            editingTask = TaskItem(title = "", listId = selectedListId)
                            showTaskDialog = true
                        }
                    },
                )
            }
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        KrillionTabTransition(
            targetState = if (showSettingsScreen) null else selectedTab,
            modifier = Modifier.fillMaxSize(),
        ) { activeTab ->
        if (activeTab == null) {
            KrillionSettingsScreen(
                themePreferences = appState.themePreferences,
                versionName = BuildConfig.VERSION_NAME,
                privacySummary = appString(R.string.pref_privacy_sub),
                onDynamicColorChange = appState.onDynamicColorChange,
                onLanguageChange = appState.onLanguageChange,
                modifier = Modifier.padding(innerPadding),
                showBatteryOptimizationOption = true,
                extraSections = {
                    com.krillion.core.integration.SearchPermission()
                    KrillionBackupSection(
                        onExportClick = { backupLaunchers.launchExport("krillion-tasks-backup.json") },
                        onImportClick = { backupLaunchers.launchImport() },
                    )
                },
            )
        } else {
            androidx.compose.runtime.CompositionLocalProvider(
                LocalKrillionDockBottomPadding provides innerPadding.calculateBottomPadding(),
            ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding.withoutBottom()),
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    if (activeTab != TasksTab.LISTS) {
                        KrillionActiveSearchChip(
                            query = searchQuery,
                            onOpenSearch = { onSearchActiveChange(true) },
                            onClear = { onSearchQueryChange("") },
                        )
                    }

                    when (activeTab) {
                    TasksTab.TASKS -> {
                        KrillionEditableFilterBar(
                            filters = database.filters,
                            selectedFilterId = selectedFilterId,
                            onSelectFilter = { id ->
                                onSelectFilterId(id)
                                if (id == null) {
                                    onSelectListId(null)
                                    onSelectTag(null)
                                }
                            },
                            onCreateFilter = onCreateFilter,
                            onUpdateFilter = onUpdateFilter,
                            onDeleteFilter = onDeleteFilter,
                            onMoveFilter = onMoveFilter,
                            onResetDefaults = onResetDefaultFilters,
                            showRuleField = true,
                            ruleHint = appString(R.string.filter_rule_hint),
                            allLabel = appString(R.string.filter_all),
                        )

                        if (allTags.isNotEmpty() || selectedTag != null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box {
                                    FilterChip(
                                        selected = selectedTag != null,
                                        onClick = { showTagsMenu = true },
                                        label = {
                                            Text(selectedTag?.let { "#$it" } ?: appString(R.string.filter_tags_dropdown))
                                        },
                                        trailingIcon = {
                                            Icon(
                                                imageVector = Icons.Outlined.ArrowDropDown,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        },
                                    )
                                    KrillionOriginMenu(
                                        expanded = showTagsMenu,
                                        onDismissRequest = { showTagsMenu = false },
                                        transformOrigin = TransformOrigin(0.15f, 0f),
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

                        if (matrixView) {
                            EisenhowerMatrixView(
                                tasks = filteredTasks,
                                onToggleTask = onToggleTask,
                                onEditTask = { task ->
                                    editingTask = task
                                    showTaskDialog = true
                                },
                                onFocusTask = { focusTargetId = it.id },
                            )
                        } else {
                            TaskListFeed(
                                tasks = if (gridSort.sortAscending) filteredTasks else filteredTasks.reversed(),
                                lists = database.lists,
                                gridSort = gridSort,
                                todayEpochDay = todayEpochDay,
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
                                onFocusTask = { focusTargetId = it.id },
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
                    }

                    TasksTab.LISTS -> {
                        if (database.lists.isEmpty()) {
                            KrillionEmptyState(
                                icon = Icons.AutoMirrored.Outlined.List,
                                title = appString(R.string.empty_lists_title),
                                subtitle = appString(R.string.empty_lists_sub),
                            )
                        } else {
                            val listAccents = listOf(
                                Color(0xFFFF7222),
                                Color(0xFF64B5F6),
                                Color(0xFF66BB6A),
                                Color(0xFFFFB74D),
                                Color(0xFFBA68C8),
                                Color(0xFF4DD0E1),
                            )
                            val rows = database.lists.chunked(2)
                            LazyColumn(
                                contentPadding = krillionListPaddingWithDock(KrillionTokens.ListPaddingWithDualFab),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.krillionScrollVelocityTilt(maxDegrees = 2.4f),
                            ) {
                                items(items = rows, key = { pair -> "list_row_${pair.first().id}" }) { pair ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        pair.forEachIndexed { colIdx, list ->
                                            val count = database.tasks.count { !it.completed && it.listId == list.id }
                                            val accent = listAccents[(rows.indexOf(pair) * 2 + colIdx) % listAccents.size]
                                            KrillionBundledCard(
                                                onClick = {
                                                    onSelectListId(list.id)
                                                    onSelectTab(TasksTab.TASKS)
                                                },
                                                accentStripeColor = accent,
                                                contentPadding = PaddingValues(14.dp),
                                                modifier = Modifier.weight(1f),
                                            ) {
                                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically,
                                                    ) {
                                                        KrillionIconBadge(
                                                            icon = Icons.AutoMirrored.Outlined.List,
                                                            tint = accent,
                                                            size = 38.dp,
                                                            iconSize = 19.dp,
                                                        )
                                                        KrillionBadge(
                                                            text = "$count",
                                                            accentColor = accent,
                                                            showDot = true,
                                                        )
                                                    }
                                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                        Text(
                                                            text = list.name,
                                                            style = MaterialTheme.typography.titleSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                        Text(
                                                            text = appResources.getString(R.string.list_count_tasks, count),
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                    }
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.End,
                                                    ) {
                                                        IconButton(
                                                            onClick = { renamingList = list },
                                                            modifier = Modifier.size(32.dp),
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Outlined.Edit,
                                                                contentDescription = appString(R.string.cd_edit),
                                                                modifier = Modifier.size(16.dp),
                                                            )
                                                        }
                                                        IconButton(
                                                            onClick = { pendingDeleteList = list },
                                                            modifier = Modifier.size(32.dp),
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Outlined.DeleteOutline,
                                                                contentDescription = appString(R.string.cd_delete),
                                                                tint = MaterialTheme.colorScheme.error,
                                                                modifier = Modifier.size(16.dp),
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        if (pair.size == 1) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    TasksTab.COMPLETED -> {
                        TaskListFeed(
                            tasks = if (gridSort.sortAscending) filteredTasks else filteredTasks.reversed(),
                            lists = database.lists,
                            gridSort = gridSort,
                            todayEpochDay = todayEpochDay,
                            emptyTitle = appString(R.string.empty_completed_title),
                            emptySubtitle = appString(R.string.empty_completed_sub),
                            onToggleTask = { onToggleTask(it.id) },
                            onToggleSubtask = onToggleSubtask,
                            onFocusTask = null,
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
                if (activeTab != TasksTab.LISTS) {
                    KrillionExpandableSearchFab(
                        expanded = searchActive,
                        query = searchQuery,
                        placeholder = appString(R.string.search_placeholder),
                        onExpandedChange = onSearchActiveChange,
                        onQueryChange = onSearchQueryChange,
                        modifier = Modifier.align(Alignment.BottomEnd).padding(
                            end = if (searchActive) 0.dp else 16.dp,
                            bottom = if (searchActive) 0.dp else 84.dp,
                        ),
                    )
                }
            }
            }
        }
        }
    }
    }

    if (showGridSortDialog) {
        KrillionGridSortDialog(
            config = gridSort,
            sortOptions = TaskSortOrder.entries.map { order ->
                val labelRes = when (order) {
                    TaskSortOrder.PRIORITY_DESC -> R.string.sort_priority
                    TaskSortOrder.DUE_DATE_ASC -> R.string.sort_due_date
                    TaskSortOrder.UPDATED_DESC -> R.string.sort_updated
                }
                KrillionSortOption(order.name, appString(labelRes))
            },
            onApply = { next ->
                gridSort = next
                val mapped = runCatching { TaskSortOrder.valueOf(next.sortFieldId) }.getOrDefault(userPrefs.sortOrder)
                onSortOrderChange(mapped)
                viewPrefsRepo.saveGridSort(next.isGrid, next.columns, mapped.name, next.sortAscending)
                showGridSortDialog = false
            },
            onDismiss = { showGridSortDialog = false },
        )
    }

    val currentEditingTask = editingTask
    if (showTaskDialog && currentEditingTask != null) {
        TaskEditorDialog(
            initialTask = currentEditingTask,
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
                offerUndo { onUpsertTask(task) }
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

    database.tasks.firstOrNull { it.id == focusTargetId }?.let { target ->
        PomodoroFocusDialog(
            task = target,
            onFinish = { loggedMins ->
                if (loggedMins > 0) {
                    onLogFocusMinutes(target.id, loggedMins)
                    showMessage(appResources.getString(R.string.msg_focus_logged, loggedMins))
                }
                focusTargetId = null
            },
            onDismiss = { focusTargetId = null },
        )
    }
}

@Composable
private fun EisenhowerMatrixView(
    tasks: List<TaskItem>,
    onToggleTask: (String) -> Unit,
    onEditTask: (TaskItem) -> Unit,
    onFocusTask: (TaskItem) -> Unit,
) {
    val quadrants = listOf(
        TaskPriority.URGENT,
        TaskPriority.HIGH,
        TaskPriority.MEDIUM,
        TaskPriority.LOW,
    )
    val pomodoroStats = remember(tasks) { NaturalDateParser.computePomodoroStats(tasks) }
    LazyColumn(
        contentPadding = krillionListPaddingWithDock(KrillionTokens.ListPaddingWithDualFab),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (pomodoroStats.totalMinutes > 0) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(KrillionTokens.CardRadius),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                ) {
                    Text(
                        text = appString(R.string.pomodoro_stats_fmt, pomodoroStats.totalMinutes, pomodoroStats.focusedTaskCount),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
        }
        items(items = quadrants.chunked(2)) { rowPair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                rowPair.forEach { prio ->
                    val palette = priorityPalette(prio)
                    val items = tasks.filter { it.priority == prio }
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, palette.border.copy(alpha = 0.7f)),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "${priorityLabel(prio)} (${items.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = palette.content,
                            )
                            if (items.isEmpty()) {
                                Text(
                                    text = appString(R.string.widget_empty),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            } else {
                                items.take(6).forEach { task ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onEditTask(task) },
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Checkbox(
                                            checked = task.completed,
                                            onCheckedChange = { onToggleTask(task.id) },
                                            colors = CheckboxDefaults.colors(
                                                uncheckedColor = palette.border,
                                                checkedColor = palette.border,
                                            ),
                                        )
                                        Text(
                                            text = task.title,
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        IconButton(
                                            onClick = { onFocusTask(task) },
                                            modifier = Modifier.size(28.dp),
                                        ) {
                                            Icon(Icons.Outlined.Timer, contentDescription = appString(R.string.cd_focus_timer), modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PomodoroFocusDialog(
    task: TaskItem,
    onFinish: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var isBreak by rememberSaveable(task.id) { mutableStateOf(false) }
    var running by rememberSaveable(task.id) { mutableStateOf(true) }
    var remainingSec by rememberSaveable(task.id) { mutableIntStateOf(25 * 60) }
    var elapsedFocusSec by rememberSaveable(task.id) { mutableIntStateOf(0) }

    KrillionTimer("${task.id}:$isBreak", running && remainingSec > 0) { seconds ->
        val used = minOf(seconds, remainingSec)
        remainingSec -= used
        if (!isBreak) elapsedFocusSec += used
        if (remainingSec == 0) running = false
    }

    val mins = remainingSec / 60
    val secs = remainingSec % 60
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(appString(R.string.dialog_focus_title)) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(task.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    text = "%02d:%02d".format(mins, secs),
                    style = MaterialTheme.typography.displayMedium,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !isBreak,
                        onClick = {
                            isBreak = false
                            running = false
                            remainingSec = 25 * 60
                        },
                        label = { Text(appString(R.string.focus_work)) },
                    )
                    FilterChip(
                        selected = isBreak,
                        onClick = {
                            isBreak = true
                            running = false
                            remainingSec = 5 * 60
                        },
                        label = { Text(appString(R.string.focus_break)) },
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = { running = !running }) {
                        Text(appString(if (running) R.string.btn_pause else R.string.btn_start))
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val logged = if (elapsedFocusSec >= 30) (elapsedFocusSec / 60).coerceAtLeast(1) else 0
                    onFinish(logged)
                },
            ) {
                Text(appString(R.string.btn_finish_log))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(appString(DesignR.string.krillion_btn_cancel))
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TaskListFeed(
    tasks: List<TaskItem>,
    lists: List<TaskList>,
    gridSort: KrillionGridSortConfig,
    todayEpochDay: Long,
    emptyTitle: String,
    emptySubtitle: String,
    onToggleTask: (TaskItem) -> Unit,
    onToggleSubtask: (String, String) -> Unit,
    onFocusTask: ((TaskItem) -> Unit)?,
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
    if (gridSort.isGrid) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(gridSort.columns.coerceIn(1, 6)),
            contentPadding = krillionListPaddingWithDock(PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 92.dp)),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            gridItems(items = tasks, key = { it.id }) { task ->
                val palette = priorityPalette(task.priority)
                val isOverdue = task.dueDateEpochDay != null && task.dueDateEpochDay < todayEpochDay && !task.completed
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onEditTask(task) },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(
                        width = if (!task.completed && (task.priority == TaskPriority.URGENT || isOverdue)) 1.5.dp else 1.dp,
                        color = if (task.completed) MaterialTheme.colorScheme.outlineVariant else palette.border.copy(alpha = 0.75f),
                    ),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = task.completed,
                                onCheckedChange = { onToggleTask(task) },
                                colors = CheckboxDefaults.colors(
                                    uncheckedColor = if (task.completed) MaterialTheme.colorScheme.outline else palette.border,
                                    checkedColor = palette.border,
                                ),
                                modifier = Modifier.size(24.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = task.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        PriorityBadge(priority = task.priority)
                        if (task.dueDateEpochDay != null) {
                            Text(
                                text = LocalDate.ofEpochDay(task.dueDateEpochDay).format(dateFormatter),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
        return
    }
    LazyColumn(
        contentPadding = krillionListPaddingWithDock(PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 92.dp)),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(items = tasks, key = { it.id }) { task ->
            val isOverdue = task.dueDateEpochDay != null && task.dueDateEpochDay < todayEpochDay && !task.completed
            val listName = lists.find { it.id == task.listId }?.name
            val palette = priorityPalette(task.priority)

            KrillionSwipeCard(
                onSwipeStartToEnd = { onToggleTask(task) },
                onSwipeEndToStart = { onRequestDelete(task) },
                startToEndIcon = Icons.Outlined.CheckCircle,
                endToStartIcon = Icons.Outlined.DeleteOutline,
            ) {
            KrillionBundledCard(
                onClick = { onEditTask(task) },
                accentStripeColor = when {
                    task.completed -> null
                    isOverdue -> MaterialTheme.colorScheme.error
                    else -> palette.content
                },
                contentPadding = PaddingValues(12.dp),
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = task.completed,
                            onCheckedChange = { onToggleTask(task) },
                            colors = CheckboxDefaults.colors(
                                uncheckedColor = if (task.completed) MaterialTheme.colorScheme.outline else palette.border,
                                checkedColor = palette.border,
                            ),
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
                        if (onFocusTask != null && !task.completed) {
                            IconButton(onClick = { onFocusTask(task) }) {
                                Icon(
                                    imageVector = Icons.Outlined.Timer,
                                    contentDescription = appString(R.string.cd_focus_timer),
                                    modifier = Modifier.size(20.dp),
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
                        PriorityBadge(priority = task.priority)
                        if (task.dueDateEpochDay != null) {
                            val dateStr = LocalDate.ofEpochDay(task.dueDateEpochDay).format(dateFormatter)
                            MetaBadge(
                                text = if (isOverdue) "$dateStr • ${appString(R.string.due_overdue)}" else dateStr,
                                color = if (isOverdue) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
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
                        if (task.focusedMinutes > 0) {
                            MetaBadge(
                                text = appString(R.string.focus_logged_badge, task.focusedMinutes),
                                color = MaterialTheme.colorScheme.primary,
                            )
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
}

private data class PriorityPalette(
    val container: Color,
    val content: Color,
    val border: Color,
)

@Composable
private fun priorityPalette(priority: TaskPriority): PriorityPalette {
    val sem = LocalKrillionSemanticColors.current
    fun tone(fg: Color) = PriorityPalette(
        container = fg.copy(alpha = 0.14f),
        content = fg,
        border = fg.copy(alpha = 0.55f),
    )
    return when (priority) {
        TaskPriority.URGENT -> tone(sem.danger)
        TaskPriority.HIGH -> tone(sem.priorityHigh)
        TaskPriority.MEDIUM -> tone(sem.priorityMedium)
        TaskPriority.LOW -> tone(sem.success)
    }
}

@Composable
private fun PriorityBadge(priority: TaskPriority, modifier: Modifier = Modifier) {
    val palette = priorityPalette(priority)
    KrillionBadge(
        text = priorityLabel(priority),
        accentColor = palette.content,
        showDot = true,
        modifier = modifier,
    )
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

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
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
    var customDaysText by remember { mutableStateOf(initialTask.customRecurrenceDays.toString()) }
    var dueDateEpochDay by remember { mutableStateOf(initialTask.dueDateEpochDay) }
    var showCustomDueDatePicker by remember { mutableStateOf(false) }
    var listId by remember { mutableStateOf(initialTask.listId) }
    val subtasks = remember { mutableStateListOf<TaskSubItem>().apply { addAll(initialTask.subtasks) } }
    var newSubtaskText by remember { mutableStateOf("") }

    val todayEpoch = remember { LocalDate.now().toEpochDay() }
    val isEditing = initialTask.title.isNotBlank() || initialTask.notes.isNotBlank()
    val doneSubtasks = subtasks.count { it.completed }

    KrillionModalSheet(
        title = appString(if (isEditing) R.string.dialog_edit_task else R.string.dialog_new_task),
        onDismiss = onDismiss,
        actions = {
            TextButton(onClick = onDismiss) {
                Text(appString(DesignR.string.krillion_btn_cancel))
            }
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
                            customRecurrenceDays = customDaysText.toIntOrNull()?.coerceIn(1, 365) ?: 3,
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
    ) {
        // 1. Compact grouped controls at the top (zero redundancy, zero wasted space)
        val pickDateSentinel = Long.MIN_VALUE
        val baseDueOptions = listOf<Pair<Long?, String>>(
            null to appString(R.string.due_none),
            todayEpoch to appString(R.string.due_today),
            (todayEpoch + 1L) to appString(R.string.due_tomorrow),
            (todayEpoch + 7L) to appString(R.string.due_next_week),
        )
        val selectedDay = dueDateEpochDay
        val customSelected = selectedDay != null && baseDueOptions.none { it.first == selectedDay }
        val dueOptions = buildList {
            addAll(baseDueOptions)
            if (customSelected) {
                add(selectedDay to LocalDate.ofEpochDay(selectedDay).format(DateTimeFormatter.ISO_LOCAL_DATE))
            }
            add(pickDateSentinel to appString(R.string.due_pick_date))
        }
        val selectedDue = dueOptions.firstOrNull { it.first == dueDateEpochDay } ?: dueOptions.first()

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    KrillionDropdownSelector(
                        items = TaskPriority.entries,
                        selectedItem = priority,
                        itemLabel = { item -> priorityLabel(item) },
                        onSelect = { priority = it },
                        modifier = Modifier.weight(1f),
                    )
                    KrillionDropdownSelector(
                        items = dueOptions,
                        selectedItem = selectedDue,
                        itemLabel = { it.second },
                        onSelect = { opt ->
                            if (opt.first == pickDateSentinel) {
                                showCustomDueDatePicker = true
                            } else {
                                dueDateEpochDay = opt.first
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    KrillionDropdownSelector(
                        items = TaskRecurrence.entries,
                        selectedItem = recurrence,
                        itemLabel = { item -> recurrenceLabel(item) },
                        onSelect = { recurrence = it },
                        modifier = Modifier.weight(1f),
                    )
                    if (lists.isNotEmpty()) {
                        val listOptions = listOf<Pair<String?, String>>(null to appString(R.string.list_none)) +
                            lists.map { it.id to it.name }
                        val selectedListOption = listOptions.firstOrNull { it.first == listId } ?: listOptions.first()
                        KrillionDropdownSelector(
                            items = listOptions,
                            selectedItem = selectedListOption,
                            itemLabel = { it.second },
                            onSelect = { listId = it.first },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                if (recurrence == TaskRecurrence.CUSTOM_DAYS) {
                    OutlinedTextField(
                        value = customDaysText,
                        onValueChange = { next -> customDaysText = next.filter { it.isDigit() }.take(3) },
                        label = { Text(appString(R.string.field_custom_days)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        if (showCustomDueDatePicker) {
            val baseEpoch = dueDateEpochDay ?: todayEpoch
            val pickerState = rememberDatePickerState(
                initialSelectedDateMillis = LocalDate.ofEpochDay(baseEpoch)
                    .atStartOfDay(ZoneOffset.UTC)
                    .toInstant()
                    .toEpochMilli(),
            )
            DatePickerDialog(
                onDismissRequest = { showCustomDueDatePicker = false },
                confirmButton = {
                    TextButton(
                        onClick = {
                            pickerState.selectedDateMillis?.let { millis ->
                                dueDateEpochDay = Instant.ofEpochMilli(millis)
                                    .atZone(ZoneOffset.UTC)
                                    .toLocalDate()
                                    .toEpochDay()
                            }
                            showCustomDueDatePicker = false
                        },
                    ) {
                        Text(appString(R.string.btn_save))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showCustomDueDatePicker = false }) {
                        Text(appString(DesignR.string.krillion_btn_cancel))
                    }
                },
            ) {
                DatePicker(state = pickerState)
            }
        }

        // 2. Title, enlarged description box, and tags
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
            minLines = 6,
            maxLines = 12,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 152.dp),
        )
        OutlinedTextField(
            value = tagsText,
            onValueChange = { tagsText = it },
            label = { Text(appString(R.string.field_tags)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        // 3. Subtasks anchored at the bottom
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = if (subtasks.isEmpty()) {
                        appString(R.string.field_subtasks)
                    } else {
                        "${appString(R.string.field_subtasks)} ($doneSubtasks/${subtasks.size})"
                    },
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
                            textDecoration = if (sub.completed) TextDecoration.LineThrough else null,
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
                KrillionActionInputBar(
                    value = newSubtaskText,
                    onValueChange = { newSubtaskText = it },
                    placeholder = appString(R.string.field_add_subtask),
                    actionContentDescription = appString(R.string.btn_add),
                    onSubmit = {
                        val trimmed = newSubtaskText.trim()
                        if (trimmed.isNotEmpty()) {
                            subtasks.add(TaskSubItem(text = trimmed))
                            newSubtaskText = ""
                        }
                    },
                )
            }
        }
    }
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
    TaskRecurrence.CUSTOM_DAYS -> appString(R.string.recurrence_custom_days)
}
