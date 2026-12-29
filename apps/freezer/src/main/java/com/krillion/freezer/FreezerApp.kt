package com.krillion.freezer

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AcUnit
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.FolderCopy
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.krillion.core.common.KrillionShareHelper
import com.krillion.core.common.KrillionViewPrefsRepository
import com.krillion.core.designsystem.R as DesignR
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.core.designsystem.components.KrillionGlideNavigationBar
import com.krillion.core.designsystem.components.LocalKrillionDockBottomPadding
import com.krillion.core.designsystem.components.withoutBottom
import com.krillion.core.designsystem.components.KrillionNavItem
import com.krillion.core.designsystem.components.KrillionSwitch
import com.krillion.core.designsystem.components.KrillionExpandableSearchFab
import com.krillion.core.designsystem.components.KrillionActiveSearchChip
import com.krillion.core.designsystem.components.KrillionAppIcon
import com.krillion.core.designsystem.components.KrillionBadge
import com.krillion.core.designsystem.components.KrillionBackupSection
import com.krillion.core.designsystem.components.KrillionDirectNumberInput
import com.krillion.core.designsystem.components.KrillionEditableFilterBar
import com.krillion.core.designsystem.components.KrillionFloatingSearchFab
import com.krillion.core.designsystem.components.KrillionGridSortConfig
import com.krillion.core.designsystem.components.KrillionGridSortDialog
import com.krillion.core.designsystem.components.KrillionLoadingSpinner
import com.krillion.core.designsystem.components.KrillionSearchDialog
import com.krillion.core.designsystem.components.KrillionSectionHeader
import com.krillion.core.designsystem.components.KrillionSettingsGroup
import com.krillion.core.designsystem.components.KrillionSettingsScreen
import com.krillion.core.designsystem.components.KrillionShizukuSettingsCard
import com.krillion.core.designsystem.components.KrillionSortOption
import com.krillion.core.designsystem.components.KrillionTokens
import com.krillion.core.designsystem.components.KrillionTopAppBar
import com.krillion.core.designsystem.components.KrillionBundledCard
import com.krillion.core.designsystem.components.KrillionTabTransition
import com.krillion.core.designsystem.components.rememberKrillionJsonBackupLaunchers
import com.krillion.core.designsystem.theme.LocalKrillionSemanticColors
import com.krillion.core.designsystem.locale.LocalAppResources
import com.krillion.core.designsystem.locale.appString
import com.krillion.freezer.data.FreezerController
import com.krillion.freezer.data.FreezerShortcutHelper
import com.krillion.freezer.model.AutoFreezePolicy
import com.krillion.freezer.model.FreezeMode
import com.krillion.freezer.model.FreezerAppEntry
import com.krillion.freezer.model.FreezerDatabase
import com.krillion.freezer.model.FreezerEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class FreezerTab(
    @param:StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    UNFROZEN(R.string.tab_apps, Icons.Rounded.Apps, Icons.Outlined.Apps),
    FROZEN(R.string.tab_groups, Icons.Outlined.AcUnit, Icons.Outlined.AcUnit),
    POLICY(R.string.tab_automation, Icons.Rounded.Tune, Icons.Outlined.Tune),
}

/**
 * Interface principal do Krillion App Freezer inspirada no Hail com grupos editáveis e scripts Root/ADB/Shizuku.
 */
@Composable
fun FreezerApp(
    appState: KrillionAppState,
    database: FreezerDatabase,
    apps: List<FreezerAppEntry>?,
    rootAvailable: Boolean,
    selectedTab: FreezerTab,
    onSelectTab: (FreezerTab) -> Unit,
    selectedFilterId: String?,
    onSelectFilter: (String?) -> Unit,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    selectedAppPkg: String?,
    onSelectAppPkg: (String?) -> Unit,
    showSettingsScreen: Boolean,
    onShowSettingsScreen: (Boolean) -> Unit,
    onRefresh: () -> Unit,
    onCreateGroup: (String, String) -> Unit,
    onUpdateGroup: (String, String, String) -> Unit,
    onDeleteGroup: (String) -> Unit,
    onMoveGroup: (String, Int) -> Unit,
    onResetGroups: () -> Unit,
    onToggleAppInGroup: (String, String) -> Unit,
    onToggleWhitelist: (String) -> Unit,
    onSetFreezeMode: (FreezeMode) -> Unit,
    onUpdatePolicy: ((AutoFreezePolicy) -> AutoFreezePolicy) -> Unit,
    onExportJson: () -> String,
    onImportJson: (String) -> Boolean,
    onExecuteRootScript: (String, (Boolean, String?) -> Unit) -> Unit,
    onExecuteRootSingle: (String, Boolean, (Boolean, String?) -> Unit) -> Unit,
) {
    val context = LocalContext.current
    val appResources = LocalAppResources.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var previewScript by remember { mutableStateOf<String?>(null) }
    var pendingExportScript by remember { mutableStateOf<String?>(null) }
    val viewPrefsRepo = remember { KrillionViewPrefsRepository(context, "freezer") }
    val initialPrefs = remember { viewPrefsRepo.load() }
    var gridSort by remember {
        mutableStateOf(
            KrillionGridSortConfig(
                isGrid = initialPrefs.isGrid,
                columns = initialPrefs.gridColumns.coerceIn(1, 6),
                sortFieldId = initialPrefs.sortField.ifBlank { "name" },
                sortAscending = initialPrefs.sortAscending,
            ),
        )
    }
    var showGridSortDialog by remember { mutableStateOf(false) }

    fun showMessage(msg: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    fun copyText(label: String, value: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText(label, value))
        showMessage(appResources.getString(R.string.msg_copied))
    }

    fun dispatchBatchAction(packageNames: List<String>, freeze: Boolean) {
        val script = FreezerEngine.buildBatchScript(
            packages = packageNames,
            mode = database.freezeMode,
            freeze = freeze,
            whitelist = database.whitelist.toSet(),
        )
        if (rootAvailable) {
            onExecuteRootScript(script) { ok, err ->
                showMessage(if (ok) appResources.getString(R.string.msg_root_ok) else appResources.getString(R.string.msg_root_fail, err.orEmpty()))
            }
        } else {
            previewScript = script
        }
    }

    fun dispatchSingleAction(app: FreezerAppEntry, freeze: Boolean) {
        if (freeze && app.packageName in database.whitelist) {
            showMessage(appResources.getString(R.string.msg_protected_skip))
            return
        }
        val cmd = if (freeze) {
            FreezerEngine.buildFreezeCommand(app.packageName, database.freezeMode)
        } else {
            FreezerEngine.buildUnfreezeCommand(app.packageName, database.freezeMode)
        }
        if (rootAvailable) {
            onExecuteRootSingle(app.packageName, freeze) { ok, err ->
                showMessage(if (ok) appResources.getString(R.string.msg_root_ok) else appResources.getString(R.string.msg_root_fail, err.orEmpty()))
            }
        } else {
            previewScript = cmd
        }
    }

    val backupLaunchers = rememberKrillionJsonBackupLaunchers(
        onExportJson = onExportJson,
        onImportJson = onImportJson,
        onExportFinished = { ok ->
            showMessage(appResources.getString(if (ok) R.string.msg_backup_saved else R.string.msg_backup_invalid))
        },
        onImportFinished = { ok ->
            showMessage(appResources.getString(if (ok) R.string.msg_backup_restored else R.string.msg_backup_invalid))
        },
    )

    val exportScriptLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/x-shellscript"),
    ) { uri ->
        val script = pendingExportScript
        pendingExportScript = null
        if (uri == null || script == null) return@rememberLauncherForActivityResult
        val ok = runCatching {
            context.contentResolver.openOutputStream(uri)?.use {
                it.write(script.toByteArray(Charsets.UTF_8))
            } ?: error("Stream unavailable")
        }.isSuccess
        showMessage(appResources.getString(if (ok) R.string.msg_backup_saved else R.string.msg_backup_invalid))
    }

    BackHandler(enabled = showSettingsScreen) { onShowSettingsScreen(false) }
    com.krillion.core.designsystem.components.KrillionTabBackStackHandler(
        currentTab = selectedTab,
        onNavigateToTab = onSelectTab,
        enabled = !showSettingsScreen,
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            KrillionTopAppBar(
                title = appString(selectedTab.labelRes),
                showSettingsScreen = showSettingsScreen,
                themeTransitionState = appState.themeTransitionState,
                onOpenSettings = { onShowSettingsScreen(true) },
                onBackFromSettings = { onShowSettingsScreen(false) },
                onOpenGridSort = if (selectedTab == FreezerTab.UNFROZEN || selectedTab == FreezerTab.FROZEN) {
                    { showGridSortDialog = true }
                } else {
                    null
                },
                actions = {
                    if (apps != null) {
                        IconButton(
                            onClick = {
                                val md = buildMarkdownReport(database, apps)
                                KrillionShareHelper.sharePlainText(
                                    context = context,
                                    title = "Krillion App Freezer",
                                    body = md,
                                    chooserTitle = appResources.getString(DesignR.string.krillion_cd_share),
                                )
                            },
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = appString(DesignR.string.krillion_cd_share))
                        }
                    }
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Outlined.Refresh, contentDescription = appString(R.string.cd_refresh))
                    }
                },
            )
        },
        bottomBar = {
            if (!showSettingsScreen) {
                val navItems = FreezerTab.entries.map { tab ->
                    val label = appString(tab.labelRes)
                    KrillionNavItem(label = label, icon = tab.unselectedIcon, selectedIcon = tab.selectedIcon, contentDescription = label)
                }
                KrillionGlideNavigationBar(
                    items = navItems,
                    selectedIndex = selectedTab.ordinal,
                    onSelect = { idx -> onSelectTab(FreezerTab.entries[idx]) },
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                )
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
                    KrillionShizukuSettingsCard(
                        benefitDescription = appString(R.string.shizuku_freezer_benefit),
                    )
                    KrillionBackupSection(
                        onExportClick = { backupLaunchers.launchExport("krillion-freezer-backup.json") },
onImportClick = { backupLaunchers.launchImport() },
                    )
                    val targetPkgs = remember(apps, database.appGroups) {
                        val grouped = database.appGroups.values.flatten()
                        val frozen = apps.orEmpty().filter { it.isFrozen }.map { it.packageName }
                        (frozen + grouped).distinct()
                    }
                    KrillionSettingsGroup(title = appString(R.string.btn_export_script)) {
                        OutlinedButton(
                            onClick = {
                                pendingExportScript = FreezerEngine.buildBatchScript(
                                    packages = targetPkgs,
                                    mode = database.freezeMode,
                                    freeze = true,
                                    whitelist = database.whitelist.toSet(),
                                )
                                exportScriptLauncher.launch("krillion-freezer.sh")
                            },
                            enabled = targetPkgs.isNotEmpty(),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(appString(R.string.btn_export_script))
                        }
                    }
                },
            )
        } else if (apps == null) {
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                KrillionLoadingSpinner(size = 84.dp)
            }
        } else {
            androidx.compose.runtime.CompositionLocalProvider(
                LocalKrillionDockBottomPadding provides innerPadding.calculateBottomPadding(),
            ) {
            val contentModifier = Modifier.fillMaxSize().padding(innerPadding.withoutBottom())
            when (selectedTab) {
                FreezerTab.UNFROZEN -> FreezerAppsScreen(
                    database = database,
                    apps = apps.filterNot { it.isFrozen },
                    privilegedAvailable = rootAvailable,
                    gridSort = gridSort,
                    selectedFilterId = selectedFilterId,
                    onSelectFilter = onSelectFilter,
                    searchQuery = searchQuery,
                    onSearchQueryChange = onSearchQueryChange,
                    onCreateGroup = onCreateGroup,
                    onUpdateGroup = onUpdateGroup,
                    onDeleteGroup = onDeleteGroup,
                    onMoveGroup = onMoveGroup,
                    onResetGroups = onResetGroups,
                    onToggleFreezeSingle = { app -> dispatchSingleAction(app, freeze = true) },
                    onBatchFiltered = { list, freeze -> dispatchBatchAction(list.map { it.packageName }, freeze) },
                    onOpenAppConfig = { onSelectAppPkg(it.packageName) },
                    modifier = contentModifier,
                )

                FreezerTab.FROZEN -> FreezerAppsScreen(
                    database = database,
                    apps = apps.filter { it.isFrozen },
                    privilegedAvailable = rootAvailable,
                    gridSort = gridSort,
                    selectedFilterId = selectedFilterId,
                    onSelectFilter = onSelectFilter,
                    searchQuery = searchQuery,
                    onSearchQueryChange = onSearchQueryChange,
                    onCreateGroup = onCreateGroup,
                    onUpdateGroup = onUpdateGroup,
                    onDeleteGroup = onDeleteGroup,
                    onMoveGroup = onMoveGroup,
                    onResetGroups = onResetGroups,
                    onToggleFreezeSingle = { app -> dispatchSingleAction(app, freeze = false) },
                    onBatchFiltered = { list, freeze -> dispatchBatchAction(list.map { it.packageName }, freeze) },
                    onOpenAppConfig = { onSelectAppPkg(it.packageName) },
                    modifier = contentModifier,
                )

                FreezerTab.POLICY -> FreezerAutomationScreen(
                    database = database,
                    onSetFreezeMode = onSetFreezeMode,
                    onUpdatePolicy = onUpdatePolicy,
                    onToggleWhitelist = onToggleWhitelist,
                    modifier = contentModifier,
                )
            }
            }
        }
    }

    if (showGridSortDialog) {
        KrillionGridSortDialog(
            config = gridSort,
            sortOptions = listOf(
                KrillionSortOption("name", "Name"),
                KrillionSortOption("package", "Package"),
            ),
            onApply = { next ->
                gridSort = next
                viewPrefsRepo.saveGridSort(next.isGrid, next.columns, next.sortFieldId, next.sortAscending)
                showGridSortDialog = false
            },
            onDismiss = { showGridSortDialog = false },
        )
    }

    val selectedEntry = remember(apps, selectedAppPkg) {
        apps?.firstOrNull { it.packageName == selectedAppPkg }
    }
    if (selectedEntry != null) {
        AppGroupsConfigDialog(
            entry = selectedEntry,
            database = database,
            onDismiss = { onSelectAppPkg(null) },
            onToggleGroup = { gid -> onToggleAppInGroup(selectedEntry.packageName, gid) },
            onToggleWhitelist = { onToggleWhitelist(selectedEntry.packageName) },
            onCopyCommand = {
                val cmd = if (selectedEntry.isFrozen) {
                    FreezerEngine.buildUnfreezeCommand(selectedEntry.packageName, database.freezeMode)
                } else {
                    FreezerEngine.buildFreezeCommand(selectedEntry.packageName, database.freezeMode)
                }
                copyText("Freezer Command", cmd)
            },
            onUnfreezeAndLaunch = {
                if (selectedEntry.isFrozen && rootAvailable) {
                    onExecuteRootSingle(selectedEntry.packageName, false) { ok, _ ->
                        if (ok) FreezerController.launchApp(context, selectedEntry.packageName)
                    }
                } else {
                    FreezerController.launchApp(context, selectedEntry.packageName)
                }
                onSelectAppPkg(null)
            },
        )
    }

    previewScript?.let { script ->
        AlertDialog(
            onDismissRequest = { previewScript = null },
            title = { Text(appString(R.string.dialog_script_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(appString(R.string.dialog_script_sub), style = MaterialTheme.typography.bodySmall)
                    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
                        Text(script, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { copyText("Krillion Freezer", script); previewScript = null }) {
                    Text(appString(R.string.btn_copy_cmd))
                }
            },
            dismissButton = {
                TextButton(onClick = { previewScript = null }) {
                    Text(appString(DesignR.string.krillion_btn_close))
                }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FreezerAppsScreen(
    database: FreezerDatabase,
    apps: List<FreezerAppEntry>,
    privilegedAvailable: Boolean,
    gridSort: KrillionGridSortConfig,
    selectedFilterId: String?,
    onSelectFilter: (String?) -> Unit,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onCreateGroup: (String, String) -> Unit,
    onUpdateGroup: (String, String, String) -> Unit,
    onDeleteGroup: (String) -> Unit,
    onMoveGroup: (String, Int) -> Unit,
    onResetGroups: () -> Unit,
    onToggleFreezeSingle: (FreezerAppEntry) -> Unit,
    onBatchFiltered: (List<FreezerAppEntry>, Boolean) -> Unit,
    onOpenAppConfig: (FreezerAppEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    val appResources = LocalAppResources.current
    val activeFilter = remember(database.groups, selectedFilterId) {
        database.groups.firstOrNull { it.id == selectedFilterId }
    }
    val filtered = remember(apps, activeFilter, searchQuery, database.appGroups, gridSort.sortFieldId, gridSort.sortAscending) {
        val q = searchQuery.trim().lowercase()
        val matched = apps.filter { app ->
            val groupIds = database.appGroups[app.packageName].orEmpty()
            val matchesFilter = activeFilter == null || FreezerEngine.matchesFilter(app, groupIds, activeFilter)
            val matchesQuery = q.isEmpty() ||
                app.label.lowercase().contains(q) ||
                app.packageName.lowercase().contains(q)
            matchesFilter && matchesQuery
        }
        val sorted = when (gridSort.sortFieldId) {
            "package" -> matched.sortedBy { it.packageName.lowercase() }
            else -> matched.sortedBy { it.label.lowercase() }
        }
        if (gridSort.sortAscending) sorted else sorted.reversed()
    }

    var showSearchDialog by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (!privilegedAvailable) {
                KrillionShizukuSettingsCard(
                    benefitDescription = appString(R.string.shizuku_freezer_benefit),
                    modifier = Modifier.padding(bottom = 6.dp),
                )
            }
            KrillionActiveSearchChip(
                query = searchQuery,
                onOpenSearch = { showSearchDialog = true },
                onClear = { onSearchQueryChange("") },
            )

            KrillionEditableFilterBar(
            filters = database.groups,
            selectedFilterId = selectedFilterId,
            onSelectFilter = onSelectFilter,
            onCreateFilter = onCreateGroup,
            onUpdateFilter = onUpdateGroup,
            onDeleteFilter = onDeleteGroup,
            onMoveFilter = onMoveGroup,
            onResetDefaults = onResetGroups,
            showRuleField = true,
            ruleHint = appString(R.string.freezer_filter_rule_hint),
        )

        if (activeFilter != null && filtered.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(onClick = { onBatchFiltered(filtered, true) }, modifier = Modifier.weight(1f)) {
                    Text(appString(R.string.btn_freeze_group), maxLines = 1)
                }
                OutlinedButton(onClick = { onBatchFiltered(filtered, false) }, modifier = Modifier.weight(1f)) {
                    Text(appString(R.string.btn_unfreeze_group), maxLines = 1)
                }
            }
        }

        if (gridSort.isGrid) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(gridSort.columns.coerceIn(1, 6)),
                modifier = Modifier.fillMaxSize(),
                contentPadding = com.krillion.core.designsystem.components.krillionListPaddingWithDock(KrillionTokens.ListPaddingWithFab),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                gridItems(items = filtered, key = { it.packageName }) { app ->
                    val isWhitelisted = app.packageName in database.whitelist
                    Surface(
                        modifier = Modifier.fillMaxWidth().clickable { onOpenAppConfig(app) },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, if (app.isFrozen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            KrillionAppIcon(packageName = app.packageName, contentDescription = app.label, size = 40.dp)
                            Text(app.label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            val freezeTint = if (app.isFrozen) {
                                LocalKrillionSemanticColors.current.info
                            } else {
                                MaterialTheme.colorScheme.primary
                            }
                            val freezeEnabled = !isWhitelisted || app.isFrozen
                            Surface(
                                onClick = { onToggleFreezeSingle(app) },
                                enabled = freezeEnabled,
                                shape = RoundedCornerShape(12.dp),
                                color = freezeTint.copy(alpha = if (freezeEnabled) 0.14f else 0.06f),
                                border = BorderStroke(
                                    1.dp,
                                    freezeTint.copy(alpha = if (freezeEnabled) 0.35f else 0.14f),
                                ),
                                modifier = Modifier.size(38.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.AcUnit,
                                        contentDescription = appString(
                                            if (app.isFrozen) R.string.btn_unfreeze else R.string.btn_freeze,
                                        ),
                                        tint = freezeTint.copy(alpha = if (freezeEnabled) 1f else 0.38f),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = com.krillion.core.designsystem.components.krillionListPaddingWithDock(KrillionTokens.ListPaddingWithFab),
                verticalArrangement = Arrangement.spacedBy(KrillionTokens.ItemSpacing),
            ) {
                items(items = filtered, key = { it.packageName }) { app ->
                    val sem = LocalKrillionSemanticColors.current
                    val isWhitelisted = app.packageName in database.whitelist
                    val groupIds = database.appGroups[app.packageName].orEmpty()
                    KrillionBundledCard(
                        onClick = { onOpenAppConfig(app) },
                        selected = app.isFrozen,
                        accentStripeColor = if (app.isFrozen) sem.info else null,
                        contentPadding = PaddingValues(12.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            KrillionAppIcon(
                                packageName = app.packageName,
                                contentDescription = app.label,
                                size = 40.dp,
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(app.label, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                                    if (isWhitelisted) {
                                        Icon(Icons.Outlined.Shield, contentDescription = appString(R.string.badge_whitelisted), tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                    }
                                }
                                Text(app.packageName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Spacer(modifier = Modifier.height(6.dp))
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    KrillionBadge(
                                        text = appString(if (app.isFrozen) R.string.status_frozen else R.string.status_active),
                                        accentColor = if (app.isFrozen) sem.info else sem.success,
                                        showDot = true,
                                    )
                                    KrillionBadge(appString(if (app.isSystem) R.string.badge_system else R.string.badge_user))
                                    groupIds.forEach { gid -> KrillionBadge(gid) }
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            val freezeTint = if (app.isFrozen) sem.info else MaterialTheme.colorScheme.primary
                            val freezeEnabled = !isWhitelisted || app.isFrozen
                            Surface(
                                onClick = { onToggleFreezeSingle(app) },
                                enabled = freezeEnabled,
                                shape = RoundedCornerShape(14.dp),
                                color = freezeTint.copy(alpha = if (freezeEnabled) 0.14f else 0.06f),
                                border = BorderStroke(
                                    1.dp,
                                    freezeTint.copy(alpha = if (freezeEnabled) 0.35f else 0.14f),
                                ),
                                modifier = Modifier.size(42.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.AcUnit,
                                        contentDescription = appString(
                                            if (app.isFrozen) R.string.btn_unfreeze else R.string.btn_freeze,
                                        ),
                                        tint = freezeTint.copy(alpha = if (freezeEnabled) 1f else 0.38f),
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        }
        KrillionExpandableSearchFab(
            expanded = showSearchDialog,
            query = searchQuery,
            placeholder = appResources.getString(R.string.hint_search_apps, apps.size),
            onExpandedChange = { showSearchDialog = it },
            onQueryChange = onSearchQueryChange,
            modifier = Modifier.align(Alignment.BottomEnd).padding(
                end = if (showSearchDialog) 0.dp else 16.dp,
                bottom = if (showSearchDialog) 0.dp else 16.dp,
            ),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FreezerAutomationScreen(
    database: FreezerDatabase,
    onSetFreezeMode: (FreezeMode) -> Unit,
    onUpdatePolicy: ((AutoFreezePolicy) -> AutoFreezePolicy) -> Unit,
    onToggleWhitelist: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val appResources = LocalAppResources.current
    LazyColumn(
        modifier = modifier,
        contentPadding = com.krillion.core.designsystem.components.krillionListPaddingWithDock(PaddingValues(16.dp)),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            KrillionSectionHeader(title = appString(R.string.section_freeze_mode))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FreezeMode.entries.forEach { mode ->
                    val labelRes = when (mode) {
                        FreezeMode.DISABLE -> R.string.mode_disable
                        FreezeMode.SUSPEND -> R.string.mode_suspend
                        FreezeMode.HIDE -> R.string.mode_hide
                    }
                    FilterChip(
                        selected = database.freezeMode == mode,
                        onClick = { onSetFreezeMode(mode) },
                        label = { Text(appString(labelRes)) },
                    )
                }
            }
        }

        item {
            KrillionSectionHeader(title = appString(R.string.section_auto_policy))
            PolicySwitchRow(appString(R.string.policy_screen_off), database.policy.enabledOnScreenOff) { checked ->
                onUpdatePolicy { it.copy(enabledOnScreenOff = checked) }
            }
            PolicySwitchRow(appString(R.string.policy_skip_charging), database.policy.skipWhileCharging) { checked ->
                onUpdatePolicy { it.copy(skipWhileCharging = checked) }
            }
            PolicySwitchRow(appString(R.string.policy_skip_foreground), database.policy.skipForegroundApp) { checked ->
                onUpdatePolicy { it.copy(skipForegroundApp = checked) }
            }
            Spacer(modifier = Modifier.height(6.dp))
            var delayText by remember(database.policy.delayMinutes) {
                mutableStateOf(database.policy.delayMinutes.toString())
            }
            KrillionDirectNumberInput(
                value = delayText,
                onValueChange = { raw ->
                    val cleaned = raw.filter(Char::isDigit).take(4)
                    delayText = cleaned
                    val parsed = cleaned.toIntOrNull()?.coerceIn(0, 1440) ?: 0
                    onUpdatePolicy { it.copy(delayMinutes = parsed) }
                },
                label = appString(R.string.policy_delay),
                suffix = "min",
                modifier = Modifier.fillMaxWidth(),
            )
        }

        item {
            KrillionSectionHeader(title = appResources.getString(R.string.section_whitelist, database.whitelist.size))
        }
        items(items = database.whitelist, key = { it }) { pkg ->
            Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(pkg, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                    TextButton(onClick = { onToggleWhitelist(pkg) }) { Text(appString(R.string.btn_remove)) }
                }
            }
        }
    }
}

@Composable
private fun AppGroupsConfigDialog(
    entry: FreezerAppEntry,
    database: FreezerDatabase,
    onDismiss: () -> Unit,
    onToggleGroup: (String) -> Unit,
    onToggleWhitelist: () -> Unit,
    onCopyCommand: () -> Unit,
    onUnfreezeAndLaunch: () -> Unit,
) {
    val assigned = database.appGroups[entry.packageName].orEmpty()
    val whitelisted = entry.packageName in database.whitelist
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(entry.label) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(entry.packageName, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                val dialogContext = LocalContext.current
                val dialogRes = LocalAppResources.current
                OutlinedButton(
                    onClick = {
                        val ok = FreezerShortcutHelper.requestPinShortcut(dialogContext, entry.packageName, entry.label)
                        android.widget.Toast.makeText(
                            dialogContext,
                            dialogRes.getString(if (ok) R.string.msg_shortcut_pinned else R.string.msg_shortcut_unsupported),
                            android.widget.Toast.LENGTH_SHORT,
                        ).show()
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(appString(R.string.btn_pin_shortcut))
                }
                PolicySwitchRow(appString(R.string.btn_toggle_whitelist), whitelisted) { onToggleWhitelist() }
                Text(appString(R.string.dialog_app_groups), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                database.groups.filter { it.rule.startsWith("group:", ignoreCase = true) }.forEach { grp ->
                    val tagId = grp.rule.removePrefix("group:").trim().ifBlank { grp.id }
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { onToggleGroup(tagId) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(checked = tagId in assigned, onCheckedChange = { onToggleGroup(tagId) })
                        Text(grp.label)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onUnfreezeAndLaunch) { Text(appString(R.string.btn_unfreeze_launch)) }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onCopyCommand) { Text(appString(R.string.btn_copy_cmd)) }
                TextButton(onClick = onDismiss) { Text(appString(DesignR.string.krillion_btn_close)) }
            }
        },
    )
}

@Composable
private fun PolicySwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f).padding(end = 12.dp))
        KrillionSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

private fun buildMarkdownReport(db: FreezerDatabase, apps: List<FreezerAppEntry>): String = buildString {
    val frozen = apps.filter { it.isFrozen }
    appendLine("# Krillion App Freezer")
    appendLine("- Mode: ${db.freezeMode.name}")
    appendLine("- Frozen apps: ${frozen.size} / ${apps.size}")
    frozen.take(50).forEach { app ->
        appendLine("- `${app.packageName}` (${app.label})")
    }
}
