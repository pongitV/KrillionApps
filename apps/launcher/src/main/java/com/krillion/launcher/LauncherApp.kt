package com.krillion.launcher

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.krillion.core.designsystem.R as DesignR
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.core.designsystem.components.KrillionActionInputBar
import com.krillion.core.designsystem.components.KrillionAppIcon
import com.krillion.core.designsystem.components.KrillionBackupSection
import com.krillion.core.designsystem.components.KrillionDropdownSelector
import com.krillion.core.designsystem.components.KrillionEditableFilterBar
import com.krillion.core.designsystem.components.KrillionEmptyState
import com.krillion.core.designsystem.components.KrillionFloatingSearchFab
import com.krillion.core.designsystem.components.KrillionSectionHeader
import com.krillion.core.designsystem.components.KrillionSettingsScreen
import com.krillion.core.designsystem.components.KrillionTokens
import com.krillion.core.designsystem.components.KrillionTopAppBar
import com.krillion.core.designsystem.components.KrillionValueStepper
import com.krillion.core.designsystem.locale.LocalAppResources
import com.krillion.core.designsystem.locale.appString
import com.krillion.launcher.data.InstalledLauncherAppsLoader
import com.krillion.launcher.data.LauncherRepository
import com.krillion.launcher.model.DrawerSortMode
import com.krillion.launcher.model.GestureAction
import com.krillion.launcher.model.HomeLayoutMode
import com.krillion.launcher.model.IconShapeMode
import com.krillion.launcher.model.LauncherAppItem
import com.krillion.launcher.model.LauncherCategoryEngine
import com.krillion.launcher.model.LauncherDatabase
import com.krillion.launcher.model.LauncherFolder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Interface principal do Krillion Launcher combinando os recursos do Nova Launcher e Smart Launcher 5.
 */
@Composable
fun LauncherApp(
    appState: KrillionAppState,
    database: LauncherDatabase,
    apps: List<LauncherAppItem>,
    repository: LauncherRepository,
    showDrawer: Boolean,
    onShowDrawer: (Boolean) -> Unit,
    showSettingsScreen: Boolean,
    onShowSettingsScreen: (Boolean) -> Unit,
    onRefresh: () -> Unit,
) {
    val context = LocalContext.current
    val appResources = LocalAppResources.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var selectedCategoryId by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var showSearchDialog by remember { mutableStateOf(false) }
    var actionTargetApp by remember { mutableStateOf<LauncherAppItem?>(null) }
    var openFolder by remember { mutableStateOf<LauncherFolder?>(null) }

    fun showMessage(msg: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    fun launchWithTracking(app: LauncherAppItem) {
        repository.recordLaunch(app.packageName)
        InstalledLauncherAppsLoader.launchApp(context, app.packageName)
    }

    fun triggerGesture(action: GestureAction) {
        when (action) {
            GestureAction.NONE -> Unit
            GestureAction.OPEN_DRAWER -> onShowDrawer(true)
            GestureAction.OPEN_SEARCH -> showSearchDialog = true
            GestureAction.OPEN_SETTINGS -> onShowSettingsScreen(true)
            GestureAction.EXPAND_NOTIFICATIONS -> InstalledLauncherAppsLoader.expandNotifications(context)
        }
    }

    val exportBackup = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use {
                        it.write(repository.exportJson().toByteArray(Charsets.UTF_8))
                    } ?: error("Stream")
                }.isSuccess
            }
            showMessage(appResources.getString(if (ok) R.string.msg_backup_saved else R.string.msg_backup_invalid))
        }
    }

    val importBackup = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val raw = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                }.getOrNull()
            }
            val ok = raw != null && repository.importJson(raw)
            showMessage(appResources.getString(if (ok) R.string.msg_backup_restored else R.string.msg_backup_invalid))
        }
    }

    val appMap = remember(apps) { apps.associateBy { it.packageName } }
    val hiddenSet = remember(database.hiddenPackages) { database.hiddenPackages.toSet() }
    val iconShape = remember(database.iconShape) { resolveIconShape(database.iconShape) }

    BackHandler(enabled = showSettingsScreen || showDrawer) {
        if (showSettingsScreen) onShowSettingsScreen(false)
        else onShowDrawer(false)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            if (showSettingsScreen || showDrawer) {
                KrillionTopAppBar(
                    title = if (showSettingsScreen) {
                        appString(DesignR.string.krillion_settings_title)
                    } else {
                        appString(R.string.tab_drawer)
                    },
                    showSettingsScreen = showSettingsScreen,
                    themeTransitionState = appState.themeTransitionState,
                    onOpenSettings = { onShowSettingsScreen(true) },
                    onBackFromSettings = { onShowSettingsScreen(false) },
                )
            }
        },
        bottomBar = {
            if (!showSettingsScreen) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                    NavigationBarItem(
                        selected = !showDrawer,
                        onClick = { onShowDrawer(false) },
                        icon = { Icon(if (!showDrawer) Icons.Rounded.Home else Icons.Outlined.Home, contentDescription = appString(R.string.tab_home)) },
                        label = { Text(appString(R.string.tab_home)) },
                    )
                    NavigationBarItem(
                        selected = showDrawer,
                        onClick = { onShowDrawer(true) },
                        icon = { Icon(if (showDrawer) Icons.Rounded.Apps else Icons.Outlined.Apps, contentDescription = appString(R.string.tab_drawer)) },
                        label = { Text(appString(R.string.tab_drawer)) },
                    )
                }
            }
        },
        floatingActionButton = {
            if (!showSettingsScreen) {
                KrillionFloatingSearchFab(
                    hasActiveQuery = searchQuery.isNotBlank(),
                    onClick = { showSearchDialog = true },
                )
            }
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        if (showSettingsScreen) {
            LauncherSettingsContent(
                appState = appState,
                database = database,
                appMap = appMap,
                repository = repository,
                onExportJson = { exportBackup.launch("krillion-launcher-layout.json") },
                onImportJson = { importBackup.launch(arrayOf("application/json", "*/*")) },
                modifier = Modifier.padding(innerPadding),
            )
        } else if (showDrawer) {
            val drawerApps = remember(
                apps,
                selectedCategoryId,
                database.drawerSort,
                hiddenSet,
                database.customLabels,
                database.categoryOverrides,
                database.usageCounts,
                searchQuery,
            ) {
                LauncherCategoryEngine.filterAndSortDrawer(
                    apps = apps,
                    categoryId = selectedCategoryId,
                    sortMode = database.drawerSort,
                    hiddenPackages = hiddenSet,
                    customLabels = database.customLabels,
                    categoryOverrides = database.categoryOverrides,
                    usageCounts = database.usageCounts,
                    query = searchQuery,
                )
            }
            Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                KrillionEditableFilterBar(
                    filters = database.categories,
                    selectedFilterId = selectedCategoryId,
                    onSelectFilter = { selectedCategoryId = it },
                    onCreateFilter = repository::addCategory,
                    onUpdateFilter = repository::updateCategory,
                    onDeleteFilter = { id ->
                        if (selectedCategoryId == id) selectedCategoryId = null
                        repository.deleteCategory(id)
                    },
                    onMoveFilter = repository::moveCategory,
                    onResetDefaults = {
                        selectedCategoryId = null
                        repository.resetCategories()
                    },
                    leadingContent = {
                        KrillionDropdownSelector(
                            items = DrawerSortMode.entries,
                            selectedItem = database.drawerSort,
                            itemLabel = { mode ->
                                when (mode) {
                                    DrawerSortMode.ALPHA_ASC -> appString(R.string.sort_alpha)
                                    DrawerSortMode.MOST_USED -> appString(R.string.sort_most_used)
                                    DrawerSortMode.RECENTLY_INSTALLED -> appString(R.string.sort_recent)
                                }
                            },
                            onSelect = repository::setDrawerSort,
                        )
                    },
                )
                if (drawerApps.isEmpty()) {
                    KrillionEmptyState(
                        icon = Icons.Outlined.Apps,
                        title = appString(R.string.empty_apps),
                        subtitle = "",
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(database.gridColumns),
                        contentPadding = KrillionTokens.ListPaddingWithFab,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(items = drawerApps, key = { it.packageName }) { app ->
                            val label = database.customLabels[app.packageName] ?: app.label
                            LauncherIconTile(
                                packageName = app.packageName,
                                label = label,
                                iconSizeDp = database.iconSizeDp,
                                shape = iconShape,
                                showLabel = database.showDrawerLabels,
                                onClick = { launchWithTracking(app) },
                                onLongClick = { actionTargetApp = app },
                            )
                        }
                    }
                }
            }
        } else {
            HomeSurface(
                database = database,
                appMap = appMap,
                hiddenSet = hiddenSet,
                iconShape = iconShape,
                onLaunchApp = ::launchWithTracking,
                onLongPressApp = { actionTargetApp = it },
                onOpenFolder = { openFolder = it },
                onOpenSettings = { onShowSettingsScreen(true) },
                onTriggerGesture = ::triggerGesture,
                modifier = Modifier.fillMaxSize().padding(innerPadding),
            )
        }
    }

    if (showSearchDialog) {
        UniversalSearchDialog(
            query = searchQuery,
            onQueryChange = { searchQuery = it },
            apps = apps,
            database = database,
            hiddenSet = hiddenSet,
            iconShape = iconShape,
            onLaunchApp = { app ->
                showSearchDialog = false
                searchQuery = ""
                launchWithTracking(app)
            },
            onDismiss = { showSearchDialog = false },
        )
    }

    actionTargetApp?.let { target ->
        AppActionsDialog(
            app = target,
            database = database,
            repository = repository,
            onDismiss = { actionTargetApp = null },
            onAppInfo = {
                InstalledLauncherAppsLoader.openAppInfo(context, target.packageName)
                actionTargetApp = null
            },
            onUninstall = {
                InstalledLauncherAppsLoader.requestUninstall(context, target.packageName)
                actionTargetApp = null
                onRefresh()
            },
        )
    }

    openFolder?.let { folder ->
        val currentFolder = database.folders.firstOrNull { it.id == folder.id }
        if (currentFolder == null) {
            openFolder = null
        } else {
            AlertDialog(
                onDismissRequest = { openFolder = null },
                title = { Text(currentFolder.name) },
                text = {
                    val itemsInFolder = currentFolder.packageNames.mapNotNull { appMap[it] }
                    if (itemsInFolder.isEmpty()) {
                        Text(appString(R.string.empty_apps))
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(items = itemsInFolder, key = { it.packageName }) { app ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        openFolder = null
                                        launchWithTracking(app)
                                    },
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    KrillionAppIcon(
                                        packageName = app.packageName,
                                        contentDescription = app.label,
                                        modifier = Modifier.size(36.dp).clip(iconShape),
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(database.customLabels[app.packageName] ?: app.label, modifier = Modifier.weight(1f))
                                    TextButton(onClick = { repository.removePackageFromFolder(currentFolder.id, app.packageName) }) {
                                        Text(appString(R.string.action_unpin_home))
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { openFolder = null }) {
                        Text(appString(DesignR.string.krillion_btn_close))
                    }
                },
                dismissButton = {
                    TextButton(onClick = {
                        repository.deleteFolder(currentFolder.id)
                        openFolder = null
                    }) {
                        Text(appString(R.string.btn_delete_folder))
                    }
                },
            )
        }
    }
}

@Composable
private fun HomeSurface(
    database: LauncherDatabase,
    appMap: Map<String, LauncherAppItem>,
    hiddenSet: Set<String>,
    iconShape: Shape,
    onLaunchApp: (LauncherAppItem) -> Unit,
    onLongPressApp: (LauncherAppItem) -> Unit,
    onOpenFolder: (LauncherFolder) -> Unit,
    onOpenSettings: () -> Unit,
    onTriggerGesture: (GestureAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(15_000L)
            now = System.currentTimeMillis()
        }
    }
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val dateFmt = remember { SimpleDateFormat("EEE, d MMM", Locale.getDefault()) }
    var dragAccum by remember { mutableFloatStateOf(0f) }

    val homeApps = remember(database.homePackages, appMap, hiddenSet) {
        database.homePackages.mapNotNull { appMap[it] }.filterNot { it.packageName in hiddenSet }
    }
    val dockApps = remember(database.dockPackages, database.dockSlots, appMap, hiddenSet) {
        database.dockPackages.mapNotNull { appMap[it] }.filterNot { it.packageName in hiddenSet }.take(database.dockSlots)
    }

    Column(
        modifier = modifier
            .pointerInput(database.gestures) {
                detectTapGestures(onDoubleTap = { onTriggerGesture(database.gestures.doubleTap) })
            }
            .pointerInput(database.gestures) {
                detectVerticalDragGestures(
                    onDragStart = { dragAccum = 0f },
                    onVerticalDrag = { _, dragAmount -> dragAccum += dragAmount },
                    onDragEnd = {
                        when {
                            dragAccum < -90f -> onTriggerGesture(database.gestures.swipeUp)
                            dragAccum > 90f -> onTriggerGesture(database.gestures.swipeDown)
                        }
                        dragAccum = 0f
                    },
                )
            }
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        // Relógio e acesso rápido às configurações
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column {
                Text(
                    text = timeFmt.format(Date(now)),
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.Light,
                )
                Text(
                    text = dateFmt.format(Date(now)).replaceFirstChar { it.uppercase() },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onOpenSettings) {
                Icon(Icons.Outlined.Settings, contentDescription = appString(DesignR.string.krillion_settings_title))
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (database.homeLayout == HomeLayoutMode.SMART_ERGONOMIC) {
            Spacer(modifier = Modifier.weight(1f))
        }

        if (homeApps.isEmpty() && database.folders.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                KrillionEmptyState(
                    icon = Icons.Outlined.Home,
                    title = appString(R.string.empty_home_title),
                    subtitle = appString(R.string.empty_home_sub),
                )
            }
        } else if (database.homeLayout == HomeLayoutMode.MINIMAL_LIST) {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(items = homeApps, key = { it.packageName }) { app ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth().clickable { onLaunchApp(app) },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = database.customLabels[app.packageName] ?: app.label,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(database.gridColumns),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = if (database.homeLayout == HomeLayoutMode.SMART_ERGONOMIC) {
                    Modifier.fillMaxWidth()
                } else {
                    Modifier.weight(1f).fillMaxWidth()
                },
            ) {
                items(items = database.folders, key = { "folder_${it.id}" }) { folder ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable { onOpenFolder(folder) }.padding(vertical = 4.dp),
                    ) {
                        Surface(
                            shape = iconShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.size(database.iconSizeDp.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Outlined.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                        if (database.showHomeLabels) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = folder.name,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                items(items = homeApps, key = { "home_${it.packageName}" }) { app ->
                    LauncherIconTile(
                        packageName = app.packageName,
                        label = database.customLabels[app.packageName] ?: app.label,
                        iconSizeDp = database.iconSizeDp,
                        shape = iconShape,
                        showLabel = database.showHomeLabels,
                        onClick = { onLaunchApp(app) },
                        onLongClick = { onLongPressApp(app) },
                    )
                }
            }
        }

        if (database.dockSlots > 0 && dockApps.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    dockApps.forEach { app ->
                        LauncherIconTile(
                            packageName = app.packageName,
                            label = database.customLabels[app.packageName] ?: app.label,
                            iconSizeDp = (database.iconSizeDp - 4).coerceAtLeast(36),
                            shape = iconShape,
                            showLabel = false,
                            onClick = { onLaunchApp(app) },
                            onLongClick = { onLongPressApp(app) },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LauncherIconTile(
    packageName: String,
    label: String,
    iconSizeDp: Int,
    shape: Shape,
    showLabel: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(vertical = 4.dp, horizontal = 2.dp),
    ) {
        KrillionAppIcon(
            packageName = packageName,
            contentDescription = label,
            modifier = Modifier.size(iconSizeDp.dp).clip(shape),
        )
        if (showLabel) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun UniversalSearchDialog(
    query: String,
    onQueryChange: (String) -> Unit,
    apps: List<LauncherAppItem>,
    database: LauncherDatabase,
    hiddenSet: Set<String>,
    iconShape: Shape,
    onLaunchApp: (LauncherAppItem) -> Unit,
    onDismiss: () -> Unit,
) {
    val mathResult = remember(query) { LauncherCategoryEngine.evaluateQuickMath(query) }
    val results = remember(query, apps, database.customLabels, hiddenSet) {
        LauncherCategoryEngine.filterAndSortDrawer(
            apps = apps,
            categoryId = null,
            sortMode = DrawerSortMode.MOST_USED,
            hiddenPackages = hiddenSet,
            customLabels = database.customLabels,
            categoryOverrides = database.categoryOverrides,
            usageCounts = database.usageCounts,
            query = query,
        ).take(8)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(appString(R.string.gesture_search)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                KrillionActionInputBar(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = appString(R.string.search_apps_hint),
                    actionContentDescription = appString(R.string.gesture_search),
                    onSubmit = { results.firstOrNull()?.let(onLaunchApp) },
                )
                if (mathResult != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = appString(R.string.quick_math_result, mathResult),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(items = results, key = { it.packageName }) { app ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onLaunchApp(app) }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            KrillionAppIcon(
                                packageName = app.packageName,
                                contentDescription = app.label,
                                modifier = Modifier.size(34.dp).clip(iconShape),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(database.customLabels[app.packageName] ?: app.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(appString(DesignR.string.krillion_btn_close))
            }
        },
    )
}

@Composable
private fun AppActionsDialog(
    app: LauncherAppItem,
    database: LauncherDatabase,
    repository: LauncherRepository,
    onDismiss: () -> Unit,
    onAppInfo: () -> Unit,
    onUninstall: () -> Unit,
) {
    var customLabel by remember(app.packageName) { mutableStateOf(database.customLabels[app.packageName].orEmpty()) }
    var newFolderName by remember { mutableStateOf("") }
    val inHome = app.packageName in database.homePackages
    val inDock = app.packageName in database.dockPackages
    val currentCat = LauncherCategoryEngine.classifyApp(app, database.categoryOverrides)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(database.customLabels[app.packageName] ?: app.label) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                KrillionActionInputBar(
                    value = customLabel,
                    onValueChange = { customLabel = it },
                    placeholder = appString(R.string.field_custom_label),
                    actionContentDescription = appString(DesignR.string.krillion_btn_save),
                    onSubmit = { repository.setCustomLabel(app.packageName, customLabel) },
                )
                KrillionDropdownSelector(
                    items = database.categories,
                    selectedItem = database.categories.firstOrNull { it.id == currentCat } ?: database.categories.first(),
                    itemLabel = { it.label },
                    onSelect = { cat -> repository.setCategoryOverride(app.packageName, cat.id) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { repository.toggleHomePackage(app.packageName); onDismiss() }, modifier = Modifier.weight(1f)) {
                        Text(appString(if (inHome) R.string.action_unpin_home else R.string.action_pin_home), maxLines = 1)
                    }
                    OutlinedButton(onClick = { repository.toggleDockPackage(app.packageName); onDismiss() }, modifier = Modifier.weight(1f)) {
                        Text(appString(if (inDock) R.string.action_unpin_dock else R.string.action_pin_dock), maxLines = 1)
                    }
                }
                KrillionActionInputBar(
                    value = newFolderName,
                    onValueChange = { newFolderName = it },
                    placeholder = appString(R.string.field_folder_name),
                    actionContentDescription = appString(R.string.section_folders),
                    onSubmit = {
                        repository.addFolder(newFolderName, app.packageName)
                        newFolderName = ""
                        onDismiss()
                    },
                )
                database.folders.take(3).forEach { folder ->
                    TextButton(onClick = { repository.addPackageToFolder(folder.id, app.packageName); onDismiss() }) {
                        Text(appString(R.string.action_add_to_folder, folder.name))
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = { repository.toggleHidden(app.packageName); onDismiss() }) {
                        Text(appString(R.string.action_hide_app))
                    }
                    TextButton(onClick = onAppInfo) { Text(appString(R.string.action_app_info)) }
                    if (!app.isSystem) {
                        TextButton(onClick = onUninstall) { Text(appString(R.string.action_uninstall)) }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(appString(DesignR.string.krillion_btn_close)) }
        },
    )
}

@Composable
private fun LauncherSettingsContent(
    appState: KrillionAppState,
    database: LauncherDatabase,
    appMap: Map<String, LauncherAppItem>,
    repository: LauncherRepository,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    KrillionSettingsScreen(
        themePreferences = appState.themePreferences,
        versionName = BuildConfig.VERSION_NAME,
        privacySummary = appString(R.string.pref_privacy_sub),
        onDynamicColorChange = appState.onDynamicColorChange,
        onLanguageChange = appState.onLanguageChange,
        modifier = modifier,
        extraSections = {
            Button(
                onClick = { InstalledLauncherAppsLoader.openDefaultHomeSettings(context) },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            ) {
                Text(appString(R.string.btn_set_default_launcher))
            }
            KrillionSectionHeader(title = appString(R.string.section_home_layout))
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                KrillionDropdownSelector(
                    items = HomeLayoutMode.entries,
                    selectedItem = database.homeLayout,
                    itemLabel = { mode ->
                        when (mode) {
                            HomeLayoutMode.GRID -> appString(R.string.layout_grid)
                            HomeLayoutMode.SMART_ERGONOMIC -> appString(R.string.layout_smart)
                            HomeLayoutMode.MINIMAL_LIST -> appString(R.string.layout_minimal)
                        }
                    },
                    onSelect = repository::setHomeLayout,
                    modifier = Modifier.fillMaxWidth(),
                )
                KrillionDropdownSelector(
                    items = IconShapeMode.entries,
                    selectedItem = database.iconShape,
                    itemLabel = { shape ->
                        when (shape) {
                            IconShapeMode.CIRCLE -> appString(R.string.shape_circle)
                            IconShapeMode.SQUIRCLE -> appString(R.string.shape_squircle)
                            IconShapeMode.ROUNDED_SQUARE -> appString(R.string.shape_rounded)
                            IconShapeMode.TEARDROP -> appString(R.string.shape_teardrop)
                        }
                    },
                    onSelect = repository::setIconShape,
                    modifier = Modifier.fillMaxWidth(),
                )
                KrillionValueStepper(
                    label = appString(R.string.label_grid_columns),
                    valueText = "${database.gridColumns}",
                    isHighlighted = database.gridColumns != 4,
                    onDecrement = { repository.setGridColumns(database.gridColumns - 1) },
                    onIncrement = { repository.setGridColumns(database.gridColumns + 1) },
                    onReset = { repository.setGridColumns(4) },
                    modifier = Modifier.fillMaxWidth(),
                )
                KrillionValueStepper(
                    label = appString(R.string.label_icon_size),
                    valueText = "${database.iconSizeDp} dp",
                    isHighlighted = database.iconSizeDp != 52,
                    onDecrement = { repository.setIconSizeDp(database.iconSizeDp - 4) },
                    onIncrement = { repository.setIconSizeDp(database.iconSizeDp + 4) },
                    onReset = { repository.setIconSizeDp(52) },
                    modifier = Modifier.fillMaxWidth(),
                )
                KrillionValueStepper(
                    label = appString(R.string.label_dock_slots),
                    valueText = "${database.dockSlots}",
                    isHighlighted = database.dockSlots != 5,
                    onDecrement = { repository.setDockSlots(database.dockSlots - 1) },
                    onIncrement = { repository.setDockSlots(database.dockSlots + 1) },
                    onReset = { repository.setDockSlots(5) },
                    modifier = Modifier.fillMaxWidth(),
                )
                ToggleRow(appString(R.string.toggle_home_labels), database.showHomeLabels, repository::setShowHomeLabels)
                ToggleRow(appString(R.string.toggle_drawer_labels), database.showDrawerLabels, repository::setShowDrawerLabels)
                ToggleRow(appString(R.string.toggle_lock_desktop), database.lockDesktop, repository::setLockDesktop)
            }
            KrillionSectionHeader(title = appString(R.string.section_gestures))
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                GesturePickerRow(appString(R.string.label_swipe_up), database.gestures.swipeUp, repository::setSwipeUp)
                GesturePickerRow(appString(R.string.label_swipe_down), database.gestures.swipeDown, repository::setSwipeDown)
                GesturePickerRow(appString(R.string.label_double_tap), database.gestures.doubleTap, repository::setDoubleTap)
            }
            if (database.hiddenPackages.isNotEmpty()) {
                KrillionSectionHeader(title = appString(R.string.section_hidden_apps, database.hiddenPackages.size))
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                    database.hiddenPackages.forEach { pkg ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(appMap[pkg]?.label ?: pkg, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            IconButton(onClick = { repository.toggleHidden(pkg) }) {
                                Icon(Icons.Outlined.Visibility, contentDescription = appString(R.string.action_unhide_app))
                            }
                        }
                    }
                }
            }
            KrillionBackupSection(
                onExportClick = onExportJson,
                onImportClick = onImportJson,
            )
        },
    )
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun GesturePickerRow(label: String, selected: GestureAction, onSelect: (GestureAction) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        KrillionDropdownSelector(
            items = GestureAction.entries,
            selectedItem = selected,
            itemLabel = { act ->
                when (act) {
                    GestureAction.NONE -> appString(R.string.gesture_none)
                    GestureAction.OPEN_DRAWER -> appString(R.string.gesture_drawer)
                    GestureAction.OPEN_SEARCH -> appString(R.string.gesture_search)
                    GestureAction.OPEN_SETTINGS -> appString(R.string.gesture_settings)
                    GestureAction.EXPAND_NOTIFICATIONS -> appString(R.string.gesture_notifications)
                }
            },
            onSelect = onSelect,
        )
    }
}

private fun resolveIconShape(mode: IconShapeMode): Shape = when (mode) {
    IconShapeMode.CIRCLE -> CircleShape
    IconShapeMode.SQUIRCLE -> RoundedCornerShape(32)
    IconShapeMode.ROUNDED_SQUARE -> RoundedCornerShape(20)
    IconShapeMode.TEARDROP -> RoundedCornerShape(
        topStartPercent = 50,
        topEndPercent = 50,
        bottomStartPercent = 50,
        bottomEndPercent = 12,
    )
}
