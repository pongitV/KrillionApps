package com.krillion.appmanager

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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Terminal
import com.krillion.appmanager.data.CantaDebloatRepository
import com.krillion.appmanager.data.CantaPackageEntry
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.krillion.appmanager.data.PackageInspector
import com.krillion.appmanager.model.AppManagerFilterEngine
import com.krillion.appmanager.model.DebloatScriptGenerator
import com.krillion.appmanager.model.DebloatTier
import com.krillion.appmanager.model.ManagedAppEntry
import com.krillion.appmanager.model.PackageCommandAction
import com.krillion.appmanager.model.PackageDiffEngine
import com.krillion.appmanager.model.PackageSnapshot
import com.krillion.appmanager.model.PackageSortMode
import com.krillion.core.common.AtomicFileStore
import com.krillion.core.common.KrillionFilterItem
import com.krillion.core.common.KrillionShareHelper
import com.krillion.core.common.KrillionViewPrefsRepository
import com.krillion.core.designsystem.R as DesignR
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.core.designsystem.components.KrillionGlideNavigationBar
import com.krillion.core.designsystem.components.LocalKrillionDockBottomPadding
import com.krillion.core.designsystem.components.krillionListPaddingWithDock
import com.krillion.core.designsystem.components.withoutBottom
import com.krillion.core.designsystem.components.KrillionNavItem
import com.krillion.core.designsystem.components.KrillionSwitch
import com.krillion.core.designsystem.theme.LocalKrillionSemanticColors
import com.krillion.core.designsystem.components.KrillionExpandableSearchFab
import com.krillion.core.designsystem.components.KrillionActiveSearchChip
import com.krillion.core.designsystem.components.KrillionAppIcon
import com.krillion.core.designsystem.components.KrillionBadge
import com.krillion.core.designsystem.components.KrillionDropdownSelector
import com.krillion.core.designsystem.components.KrillionEditableFilterBar
import com.krillion.core.designsystem.components.KrillionEmptyState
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
import com.krillion.core.designsystem.components.krillionPressScale
import com.krillion.core.designsystem.locale.LocalAppResources
import com.krillion.core.designsystem.locale.appString
import kotlinx.coroutines.launch

enum class AppManagerTab(
    @param:StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    PACKAGES(R.string.tab_packages, Icons.Rounded.Apps, Icons.Outlined.Apps),
    DEBLOAT(R.string.tab_debloat, Icons.Rounded.CleaningServices, Icons.Outlined.CleaningServices),
    SCRIPTS(R.string.tab_scripts, Icons.Rounded.Security, Icons.Outlined.Security),
}

/**
 * Interface principal do Krillion App Manager com inspetor profundo de pacotes, scanner de rastreadores e debloat estilo Canta.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppManagerApp(
    appState: KrillionAppState,
    packages: List<ManagedAppEntry>?,
    rootAvailable: Boolean,
    shizukuState: com.krillion.core.common.shizuku.ShizukuState = com.krillion.core.common.shizuku.ShizukuState(),
    filters: List<KrillionFilterItem>,
    selectedFilterId: String?,
    onSelectFilter: (String?) -> Unit,
    onCreateFilter: (String, String) -> Unit,
    onUpdateFilter: (String, String, String) -> Unit,
    onDeleteFilter: (String) -> Unit,
    onMoveFilter: (String, Int) -> Unit,
    onResetFilters: () -> Unit,
    selectedTab: AppManagerTab,
    onSelectTab: (AppManagerTab) -> Unit,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    sortMode: PackageSortMode,
    onSortModeChange: (PackageSortMode) -> Unit,
    selectedPackages: Set<String>,
    onTogglePackageSelection: (String) -> Unit,
    onClearSelection: () -> Unit,
    inspectedPackageName: String?,
    onInspectPackage: (String?) -> Unit,
    sessionHistory: List<String>,
    showSettingsScreen: Boolean,
    onShowSettingsScreen: (Boolean) -> Unit,
    onRefresh: () -> Unit,
    onRunRootScript: (List<String>, String, (Boolean, String?) -> Unit) -> Unit,
    onTogglePermission: (String, String, Boolean, (Boolean, String?) -> Unit) -> Unit = { _, _, _, cb -> cb(false, null) },
    onLoadAppOps: (String, (List<com.krillion.appmanager.model.AppOpEntry>, String?) -> Unit) -> Unit = { _, cb -> cb(emptyList(), null) },
    onSetAppOp: (String, String, String, (Boolean, String?) -> Unit) -> Unit = { _, _, _, cb -> cb(false, null) },
    onToggleComponent: (String, String, Boolean, (Boolean, String?) -> Unit) -> Unit = { _, _, _, cb -> cb(false, null) },
) {
    val context = LocalContext.current
    val appResources = LocalAppResources.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var pendingExportApkPath by remember { mutableStateOf<String?>(null) }
    var pendingScriptText by remember { mutableStateOf<String?>(null) }
    var scriptAction by remember { mutableStateOf(PackageCommandAction.UNINSTALL_USER) }
    val viewPrefsRepo = remember { KrillionViewPrefsRepository(context, "appmanager") }
    val initialPrefs = remember { viewPrefsRepo.load() }
    var gridSort by remember {
        mutableStateOf(
            KrillionGridSortConfig(
                isGrid = initialPrefs.isGrid,
                columns = initialPrefs.gridColumns.coerceIn(1, 6),
                sortFieldId = initialPrefs.sortField.ifBlank { sortMode.name },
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

    fun copyToClipboard(label: String, text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText(label, text))
        showMessage(appResources.getString(R.string.msg_copied))
    }

    val exportApkLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/vnd.android.package-archive"),
    ) { uri ->
        val path = pendingExportApkPath
        pendingExportApkPath = null
        if (uri == null || path == null) return@rememberLauncherForActivityResult
        scope.launch {
            val ok = PackageInspector.exportApkToUri(context, path, uri)
            showMessage(appResources.getString(if (ok) R.string.msg_exported_ok else R.string.msg_exported_fail))
        }
    }

    val exportScriptLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/x-shellscript"),
    ) { uri ->
        val script = pendingScriptText
        pendingScriptText = null
        if (uri == null || script == null) return@rememberLauncherForActivityResult
        val ok = runCatching {
            context.contentResolver.openOutputStream(uri)?.use {
                it.write(script.toByteArray(Charsets.UTF_8))
            } ?: error("Stream unavailable")
        }.isSuccess
        showMessage(appResources.getString(if (ok) R.string.msg_exported_ok else R.string.msg_exported_fail))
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
                onOpenGridSort = if (selectedTab == AppManagerTab.PACKAGES) {
                    { showGridSortDialog = true }
                } else {
                    null
                },
                actions = {
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Outlined.Refresh, contentDescription = appString(R.string.cd_refresh))
                    }
                },
            )
        },
        bottomBar = {
            if (!showSettingsScreen) {
                val navItems = AppManagerTab.entries.map { tab ->
                    val label = appString(tab.labelRes)
                    KrillionNavItem(label = label, icon = tab.unselectedIcon, selectedIcon = tab.selectedIcon, contentDescription = label)
                }
                KrillionGlideNavigationBar(
                    items = navItems,
                    selectedIndex = selectedTab.ordinal,
                    onSelect = { idx -> onSelectTab(AppManagerTab.entries[idx]) },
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
                extraSections = if (packages != null) {
                    {
                        KrillionShizukuSettingsCard(
                            benefitDescription = appString(R.string.shizuku_appmgr_benefit),
                        )
                        val snapshotFile = remember { context.filesDir.resolve("pkg_snapshot.json") }
                        val currentSnaps = remember(packages) {
                            packages.map { PackageSnapshot(it.packageName, it.versionCode, it.requestedPermissions) }
                        }
                        val diffCount = remember(currentSnaps) {
                            val raw = AtomicFileStore.readTextOrNull(snapshotFile).orEmpty()
                            val prev = PackageDiffEngine.decodeSnapshots(raw)
                            if (prev.isEmpty()) 0 else PackageDiffEngine.diffSnapshots(prev, currentSnaps).size
                        }
                        KrillionSettingsGroup(title = appString(R.string.tab_packages)) {
                            Text(
                                text = appResources.getString(R.string.diff_changes_fmt, diffCount),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            OutlinedButton(
                                onClick = {
                                    AtomicFileStore.writeTextAtomic(
                                        snapshotFile,
                                        PackageDiffEngine.encodeSnapshots(currentSnaps),
                                    )
                                    showMessage(appResources.getString(R.string.msg_snapshot_saved, currentSnaps.size))
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(appString(R.string.btn_save_snapshot))
                            }
                            OutlinedButton(
                                onClick = {
                                    pendingScriptText = DebloatScriptGenerator.buildBatchScript(selectedPackages.toList(), scriptAction)
                                    exportScriptLauncher.launch("krillion-debloat.sh")
                                },
                                enabled = selectedPackages.isNotEmpty(),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(appString(R.string.btn_export_sh))
                            }
                        }
                    }
                } else {
                    null
                },
            )
        } else if (packages == null) {
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                KrillionLoadingSpinner(size = 84.dp)
            }
        } else {
            androidx.compose.runtime.CompositionLocalProvider(
                LocalKrillionDockBottomPadding provides innerPadding.calculateBottomPadding(),
            ) {
            val contentModifier = Modifier.fillMaxSize().padding(innerPadding.withoutBottom())
            when (selectedTab) {
                AppManagerTab.PACKAGES -> PackagesScreen(
                    packages = packages,
                    gridSort = gridSort,
                    filters = filters,
                    selectedFilterId = selectedFilterId,
                    onSelectFilter = onSelectFilter,
                    onCreateFilter = onCreateFilter,
                    onUpdateFilter = onUpdateFilter,
                    onDeleteFilter = onDeleteFilter,
                    onMoveFilter = onMoveFilter,
                    onResetFilters = onResetFilters,
                    searchQuery = searchQuery,
                    onSearchQueryChange = onSearchQueryChange,
                    sortMode = sortMode,
                    onSortModeChange = onSortModeChange,
                    selectedPackages = selectedPackages,
                    onToggleSelect = onTogglePackageSelection,
                    onClearSelection = onClearSelection,
                    onInspect = { onInspectPackage(it.packageName) },
                    onCopyAdb = {
                        copyToClipboard("ADB Script", DebloatScriptGenerator.buildBatchScript(selectedPackages.toList(), PackageCommandAction.UNINSTALL_USER))
                    },
                    onOpenScripts = { onSelectTab(AppManagerTab.SCRIPTS) },
                    modifier = contentModifier,
                )

                AppManagerTab.DEBLOAT -> DebloatScreen(
                    packages = packages,
                    selectedPackages = selectedPackages,
                    privilegedAvailable = rootAvailable,
                    onRunDebloat = { pkgs ->
                        val script = DebloatScriptGenerator.buildBatchScript(pkgs, PackageCommandAction.UNINSTALL_USER)
                        onRunRootScript(pkgs, script) { ok, err ->
                            showMessage(if (ok) appResources.getString(R.string.msg_root_ok) else appResources.getString(R.string.msg_root_fail, err.orEmpty()))
                        }
                    },
                    onToggleSelect = onTogglePackageSelection,
                    onInspect = { onInspectPackage(it.packageName) },
                    onOpenScripts = { onSelectTab(AppManagerTab.SCRIPTS) },
                    modifier = contentModifier,
                )

                AppManagerTab.SCRIPTS -> AppOpsExplorerScreen(
                    packages = packages,
                    rootAvailable = rootAvailable,
                    shizukuState = shizukuState,
                    onInspectPackage = { onInspectPackage(it.packageName) },
                    onTogglePermission = { pkg, perm, allow ->
                        onTogglePermission(pkg, perm, allow) { ok, err ->
                            showMessage(
                                if (ok) appResources.getString(R.string.msg_perm_updated)
                                else appResources.getString(R.string.msg_perm_update_fail, err.orEmpty()),
                            )
                        }
                    },
                    modifier = contentModifier,
                )
            }
            }
        }
    }

    if (showGridSortDialog) {
        KrillionGridSortDialog(
            config = gridSort,
            sortOptions = PackageSortMode.entries.map { mode ->
                val labelRes = when (mode) {
                    PackageSortMode.NAME -> R.string.sort_name
                    PackageSortMode.SIZE -> R.string.sort_size
                    PackageSortMode.UPDATED -> R.string.sort_updated
                    PackageSortMode.TRACKERS -> R.string.sort_trackers
                }
                KrillionSortOption(mode.name, appString(labelRes))
            },
            onApply = { next ->
                gridSort = next
                val mapped = runCatching { PackageSortMode.valueOf(next.sortFieldId) }.getOrDefault(sortMode)
                onSortModeChange(mapped)
                viewPrefsRepo.saveGridSort(next.isGrid, next.columns, mapped.name, next.sortAscending)
                showGridSortDialog = false
            },
            onDismiss = { showGridSortDialog = false },
        )
    }

    val inspectedEntry = remember(packages, inspectedPackageName) {
        packages?.firstOrNull { it.packageName == inspectedPackageName }
    }
    if (inspectedEntry != null) {
        PackageInspectorSheet(
            entry = inspectedEntry,
            rootAvailable = rootAvailable,
            shizukuState = shizukuState,
            inQueue = inspectedEntry.packageName in selectedPackages,
            onDismiss = { onInspectPackage(null) },
            onToggleQueue = { onTogglePackageSelection(inspectedEntry.packageName) },
            onOpenApp = { PackageInspector.openApp(context, inspectedEntry.packageName) },
            onOpenAndroidInfo = { PackageInspector.openSystemSettings(context, inspectedEntry.packageName) },
            onTogglePermission = { perm, allow ->
                onTogglePermission(inspectedEntry.packageName, perm, allow) { ok, err ->
                    showMessage(
                        if (ok) appResources.getString(R.string.msg_perm_updated)
                        else appResources.getString(R.string.msg_perm_update_fail, err.orEmpty()),
                    )
                }
            },
            onLoadAppOps = { cb -> onLoadAppOps(inspectedEntry.packageName, cb) },
            onSetAppOp = { opName, mode, cb ->
                onSetAppOp(inspectedEntry.packageName, opName, mode) { ok, err ->
                    showMessage(
                        if (ok) appResources.getString(R.string.msg_appop_updated, opName, mode)
                        else appResources.getString(R.string.msg_perm_update_fail, err.orEmpty()),
                    )
                    cb(ok)
                }
            },
            onToggleComponent = { compName, enable ->
                onToggleComponent(inspectedEntry.packageName, compName, enable) { ok, err ->
                    showMessage(
                        if (ok) appResources.getString(R.string.msg_component_updated)
                        else appResources.getString(R.string.msg_perm_update_fail, err.orEmpty()),
                    )
                }
            },
            onExportApk = {
                if (inspectedEntry.sourceDir.isNotBlank()) {
                    pendingExportApkPath = inspectedEntry.sourceDir
                    exportApkLauncher.launch("${inspectedEntry.packageName}-v${inspectedEntry.versionName}.apk")
                }
            },
            onCopyText = { label, text -> copyToClipboard(label, text) },
            onShareAudit = { digest ->
                KrillionShareHelper.sharePlainText(
                    context = context,
                    title = inspectedEntry.label,
                    body = DebloatScriptGenerator.buildMarkdownAudit(inspectedEntry, digest),
                    chooserTitle = appResources.getString(DesignR.string.krillion_cd_share),
                )
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PackagesScreen(
    packages: List<ManagedAppEntry>,
    gridSort: KrillionGridSortConfig,
    filters: List<KrillionFilterItem>,
    selectedFilterId: String?,
    onSelectFilter: (String?) -> Unit,
    onCreateFilter: (String, String) -> Unit,
    onUpdateFilter: (String, String, String) -> Unit,
    onDeleteFilter: (String) -> Unit,
    onMoveFilter: (String, Int) -> Unit,
    onResetFilters: () -> Unit,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    sortMode: PackageSortMode,
    onSortModeChange: (PackageSortMode) -> Unit,
    selectedPackages: Set<String>,
    onToggleSelect: (String) -> Unit,
    onClearSelection: () -> Unit,
    onInspect: (ManagedAppEntry) -> Unit,
    onCopyAdb: () -> Unit,
    onOpenScripts: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val appResources = LocalAppResources.current
    val activeFilter = remember(filters, selectedFilterId) { filters.firstOrNull { it.id == selectedFilterId } }
    val filtered = remember(packages, activeFilter, searchQuery, sortMode, gridSort.sortAscending) {
        val q = searchQuery.trim().lowercase()
        val list = packages.filter { entry ->
            val okFilter = activeFilter == null || AppManagerFilterEngine.matches(entry, activeFilter)
            val okQuery = q.isEmpty() ||
                entry.label.lowercase().contains(q) ||
                entry.packageName.lowercase().contains(q)
            okFilter && okQuery
        }
        val sorted = when (sortMode) {
            PackageSortMode.NAME -> list.sortedBy { it.label.lowercase() }
            PackageSortMode.SIZE -> list.sortedByDescending { it.apkSizeBytes }
            PackageSortMode.UPDATED -> list.sortedByDescending { it.lastUpdateTime }
            PackageSortMode.TRACKERS -> list.sortedByDescending { it.trackers.size }
        }
        if (gridSort.sortAscending) sorted else sorted.reversed()
    }

    var showSearchDialog by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            KrillionActiveSearchChip(
                query = searchQuery,
                onOpenSearch = { showSearchDialog = true },
                onClear = { onSearchQueryChange("") },
            )

            KrillionEditableFilterBar(
                filters = filters,
                selectedFilterId = selectedFilterId,
                onSelectFilter = onSelectFilter,
                onCreateFilter = onCreateFilter,
                onUpdateFilter = onUpdateFilter,
                onDeleteFilter = onDeleteFilter,
                onMoveFilter = onMoveFilter,
                onResetDefaults = onResetFilters,
                showRuleField = true,
                ruleHint = appString(R.string.appmanager_filter_rule_hint),
                leadingContent = {
                    KrillionDropdownSelector(
                        items = PackageSortMode.entries,
                        selectedItem = sortMode,
                        itemLabel = { mode ->
                            val labelRes = when (mode) {
                                PackageSortMode.NAME -> R.string.sort_name
                                PackageSortMode.SIZE -> R.string.sort_size
                                PackageSortMode.UPDATED -> R.string.sort_updated
                                PackageSortMode.TRACKERS -> R.string.sort_trackers
                            }
                            appString(labelRes)
                        },
                        onSelect = onSortModeChange,
                    )
                },
            )

        if (selectedPackages.isNotEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        appResources.getString(R.string.selected_count, selectedPackages.size),
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = onCopyAdb) { Text(appString(R.string.btn_copy_adb)) }
                    TextButton(onClick = onOpenScripts) { Text(appString(R.string.tab_scripts)) }
                    TextButton(onClick = onClearSelection) { Text(appString(R.string.btn_clear_selection)) }
                }
            }
        }

        if (gridSort.isGrid) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(gridSort.columns.coerceIn(1, 6)),
                modifier = Modifier.fillMaxSize(),
                contentPadding = krillionListPaddingWithDock(KrillionTokens.ListPaddingWithFab),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                gridItems(items = filtered, key = { it.packageName }) { entry ->
                    Surface(
                        modifier = Modifier.fillMaxWidth().clickable { onInspect(entry) },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, if (entry.packageName in selectedPackages) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            KrillionAppIcon(packageName = entry.packageName, contentDescription = entry.label, size = 40.dp)
                            Text(entry.label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(DebloatScriptGenerator.formatSize(entry.apkSizeBytes), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = krillionListPaddingWithDock(KrillionTokens.ListPaddingWithFab),
                verticalArrangement = Arrangement.spacedBy(KrillionTokens.ItemSpacing),
            ) {
                items(items = filtered, key = { it.packageName }) { entry ->
                    PackageCard(
                        entry = entry,
                        selected = entry.packageName in selectedPackages,
                        onToggleSelect = { onToggleSelect(entry.packageName) },
                        onClick = { onInspect(entry) },
                    )
                }
            }
        }
        }
        KrillionExpandableSearchFab(
            expanded = showSearchDialog,
            query = searchQuery,
            placeholder = appResources.getString(R.string.hint_search_packages, packages.size),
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
private fun PackageCard(
    entry: ManagedAppEntry,
    selected: Boolean,
    onToggleSelect: () -> Unit,
    onClick: () -> Unit,
) {
    val appResources = LocalAppResources.current
    val sem = LocalKrillionSemanticColors.current
    val stripeColor = when {
        selected -> MaterialTheme.colorScheme.primary
        !entry.isEnabled -> sem.warning
        entry.debloatTier != DebloatTier.UNKNOWN -> sem.info
        else -> null
    }
    KrillionBundledCard(
        onClick = onClick,
        selected = selected,
        accentStripeColor = stripeColor,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(checked = selected, onCheckedChange = { onToggleSelect() })
            KrillionAppIcon(
                packageName = entry.packageName,
                contentDescription = entry.label,
                size = 40.dp,
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(entry.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(entry.packageName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    KrillionBadge(appString(if (entry.isSystem) R.string.badge_system else R.string.badge_user))
                    KrillionBadge(DebloatScriptGenerator.formatSize(entry.apkSizeBytes))
                    if (!entry.isEnabled) KrillionBadge(appString(R.string.badge_disabled), accentColor = sem.warning, showDot = true)
                    if (entry.trackers.isNotEmpty()) {
                        KrillionBadge(appResources.getString(R.string.badge_trackers_count, entry.trackers.size), accentColor = sem.danger, showDot = true)
                    }
                    if (entry.debloatTier != DebloatTier.UNKNOWN) {
                        DebloatRemovalBadge(
                            removal = entry.debloatTier.name,
                            displayLabel = tierLabel(entry.debloatTier),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DebloatScreen(
    packages: List<ManagedAppEntry>,
    selectedPackages: Set<String>,
    privilegedAvailable: Boolean,
    onRunDebloat: (List<String>) -> Unit,
    onToggleSelect: (String) -> Unit,
    onInspect: (ManagedAppEntry) -> Unit,
    onOpenScripts: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var cantaMap by remember { mutableStateOf<Map<String, CantaPackageEntry>>(emptyMap()) }
    var fetchingCanta by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }

    LaunchedEffect(Unit) {
        cantaMap = CantaDebloatRepository.loadCached(context)
    }

    val enriched = remember(packages, cantaMap) {
        packages.mapNotNull { entry ->
            val canta = cantaMap[entry.packageName]
            when {
                canta != null -> Triple(entry, canta.removal, "[${canta.listCategory}] ${canta.description}")
                entry.debloatTier != DebloatTier.UNKNOWN -> Triple(entry, entry.debloatTier.name, entry.debloatNote)
                else -> null
            }
        }.filter { (_, _, note) ->
            selectedCategory == "All" || note.contains("[$selectedCategory]", ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(appString(R.string.canta_db_title), fontWeight = FontWeight.SemiBold)
                    Text(
                        text = if (cantaMap.isNotEmpty()) {
                            appString(R.string.canta_db_loaded_fmt, cantaMap.size)
                        } else {
                            appString(R.string.canta_db_fallback)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (statusText.isNotBlank()) {
                        Text(statusText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            enabled = !fetchingCanta,
                            onClick = {
                                fetchingCanta = true
                                scope.launch {
                                    val res = CantaDebloatRepository.fetchFromGitHub(context)
                                    fetchingCanta = false
                                    res.onSuccess {
                                        cantaMap = it
                                        statusText = "Synced ${it.size} entries from Canta GitHub"
                                    }.onFailure { err ->
                                        statusText = "Offline/Error: ${err.localizedMessage}"
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(if (fetchingCanta) "Syncing..." else "Sync Canta GitHub", maxLines = 1)
                        }
                    }
                    if (privilegedAvailable && selectedPackages.isNotEmpty()) {
                        OutlinedButton(
                            onClick = { onRunDebloat(selectedPackages.toList()) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(appString(R.string.btn_run_debloat_privileged, selectedPackages.size))
                        }
                    }
                    KrillionDropdownSelector(
                        items = listOf("All", "Google", "OEM", "Carrier", "Misc", "Aosp"),
                        selectedItem = selectedCategory,
                        itemLabel = { it },
                        onSelect = { selectedCategory = it },
                        prefixLabel = "Category",
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        items(items = enriched, key = { it.first.packageName }) { (entry, removal, note) ->
            Card(
                modifier = Modifier.fillMaxWidth().clickable { onInspect(entry) },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = entry.packageName in selectedPackages,
                        enabled = !removal.equals("Unsafe", true),
                        onCheckedChange = { onToggleSelect(entry.packageName) },
                    )
                    KrillionAppIcon(
                        packageName = entry.packageName,
                        contentDescription = entry.label,
                        size = 38.dp,
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(entry.label, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            DebloatRemovalBadge(removal = removal)
                        }
                        Text(entry.packageName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (note.isNotBlank()) {
                            Text(note, style = MaterialTheme.typography.bodySmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShizukuInlineBanner(
    rootAvailable: Boolean,
    shizukuState: com.krillion.core.common.shizuku.ShizukuState,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    if (rootAvailable) {
        Text(
            text = appString(R.string.shizuku_banner_active),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = modifier.padding(bottom = 4.dp),
        )
        return
    }
    val needAuth = shizukuState.status == com.krillion.core.common.shizuku.ShizukuStatus.PERMISSION_REQUIRED
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = appString(if (needAuth) R.string.shizuku_banner_authorize else R.string.shizuku_banner_open),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f),
            )
            Button(
                onClick = {
                    if (needAuth) {
                        com.krillion.core.common.shizuku.KrillionShizukuBridge.requestPermission()
                    } else {
                        com.krillion.core.common.shizuku.KrillionShizukuBridge.openShizukuApp(context)
                    }
                },
                shape = RoundedCornerShape(999.dp),
            ) {
                Text(
                    text = appString(if (needAuth) R.string.btn_authorize_shizuku else R.string.btn_open_shizuku),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun AppOpsExplorerScreen(
    packages: List<ManagedAppEntry>,
    rootAvailable: Boolean,
    shizukuState: com.krillion.core.common.shizuku.ShizukuState,
    onInspectPackage: (ManagedAppEntry) -> Unit,
    onTogglePermission: (String, String, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var selectedPermission by remember { mutableStateOf<String?>(null) }
    val permGroups = remember(packages) {
        AppManagerFilterEngine.buildAppOpsPermissionGroups(packages)
    }

    val activePerm = selectedPermission
    val activeGroup = remember(permGroups, activePerm) {
        if (activePerm == null) null else permGroups.firstOrNull { it.fullPermission == activePerm }
    }
    if (activeGroup != null) {
        BackHandler { selectedPermission = null }
        val users = activeGroup.apps
        val fullPerm = activeGroup.fullPermission
        Column(modifier = modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { selectedPermission = null }) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = appString(DesignR.string.krillion_cd_back))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(activeGroup.shortName, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (fullPerm != activeGroup.shortName) {
                        Text(
                            text = fullPerm,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                KrillionBadge("${users.size} apps", highlighted = true)
            }
            LazyColumn(contentPadding = krillionListPaddingWithDock(PaddingValues(16.dp)), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    ShizukuInlineBanner(rootAvailable = rootAvailable, shizukuState = shizukuState)
                }
                items(users, key = { it.packageName }) { app ->
                    val granted = fullPerm in app.grantedPermissions
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth().clickable { onInspectPackage(app) },
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            KrillionAppIcon(packageName = app.packageName, contentDescription = app.label, size = 34.dp)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(app.label, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(app.packageName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            }
                            KrillionSwitch(
                                checked = granted,
                                onCheckedChange = { allow ->
                                    if (rootAvailable && fullPerm.isNotBlank()) {
                                        onTogglePermission(app.packageName, fullPerm, allow)
                                    } else {
                                        PackageInspector.openSystemSettings(context, app.packageName)
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    } else {
        LazyColumn(modifier = modifier, contentPadding = krillionListPaddingWithDock(PaddingValues(16.dp)), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                ShizukuInlineBanner(rootAvailable = rootAvailable, shizukuState = shizukuState)
            }
            items(permGroups, key = { it.fullPermission }) { group ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth().clickable { selectedPermission = group.fullPermission },
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(group.shortName, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (group.fullPermission != group.shortName) {
                                Text(
                                    text = group.fullPermission,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = appString(R.string.label_apps_request_perm, group.apps.size),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        KrillionBadge("${group.apps.size}", highlighted = true)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun PackageInspectorSheet(
    entry: ManagedAppEntry,
    rootAvailable: Boolean,
    shizukuState: com.krillion.core.common.shizuku.ShizukuState,
    inQueue: Boolean,
    onDismiss: () -> Unit,
    onToggleQueue: () -> Unit,
    onOpenApp: () -> Unit,
    onOpenAndroidInfo: () -> Unit,
    onTogglePermission: (String, Boolean) -> Unit,
    onLoadAppOps: ((List<com.krillion.appmanager.model.AppOpEntry>, String?) -> Unit) -> Unit,
    onSetAppOp: (String, String, (Boolean) -> Unit) -> Unit,
    onToggleComponent: (String, Boolean) -> Unit,
    onExportApk: () -> Unit,
    onCopyText: (String, String) -> Unit,
    onShareAudit: (String?) -> Unit,
) {
    var innerTab by remember { mutableIntStateOf(0) }
    var sha256 by remember(entry.sourceDir) { mutableStateOf<String?>(null) }
    var permQuery by remember(entry.packageName) { mutableStateOf("") }
    var appOpQuery by remember(entry.packageName) { mutableStateOf("") }
    var appOpsList by remember(entry.packageName) { mutableStateOf<List<com.krillion.appmanager.model.AppOpEntry>>(emptyList()) }
    var appOpsLoading by remember(entry.packageName) { mutableStateOf(false) }
    var appOpsError by remember(entry.packageName) { mutableStateOf<String?>(null) }

    LaunchedEffect(entry.sourceDir) {
        sha256 = if (entry.sourceDir.isNotBlank()) PackageInspector.computeApkSha256(entry.sourceDir) else null
    }
    LaunchedEffect(innerTab, rootAvailable, entry.packageName) {
        if (innerTab == 2 && rootAvailable) {
            appOpsLoading = true
            appOpsError = null
            onLoadAppOps { list, err ->
                appOpsList = list
                appOpsError = err
                appOpsLoading = false
            }
        }
    }

    BackHandler(onBack = onDismiss)
    // Detalhes completos do app em tela inteira (não mais bottom sheet apertado)
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = appString(DesignR.string.krillion_cd_back))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(entry.label, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(entry.packageName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { onShareAudit(sha256) }) {
                        Icon(Icons.Outlined.Share, contentDescription = appString(DesignR.string.krillion_cd_share))
                    }
                }

                PrimaryScrollableTabRow(selectedTabIndex = innerTab, edgePadding = 0.dp) {
                    Tab(selected = innerTab == 0, onClick = { innerTab = 0 }, text = { Text(appString(R.string.inspector_overview), maxLines = 1, softWrap = false) })
                    Tab(selected = innerTab == 1, onClick = { innerTab = 1 }, text = { Text(appString(R.string.inspector_permissions, entry.requestedPermissions.size), maxLines = 1, softWrap = false) })
                    Tab(selected = innerTab == 2, onClick = { innerTab = 2 }, text = { Text(appString(R.string.inspector_appops), maxLines = 1, softWrap = false) })
                    Tab(selected = innerTab == 3, onClick = { innerTab = 3 }, text = { Text(appString(R.string.inspector_components, entry.components.size), maxLines = 1, softWrap = false) })
                    Tab(selected = innerTab == 4, onClick = { innerTab = 4 }, text = { Text(appString(R.string.inspector_trackers, entry.trackers.size), maxLines = 1, softWrap = false) })
                }

                Spacer(modifier = Modifier.height(10.dp))
                Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                when (innerTab) {
                    0 -> Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("${appString(R.string.label_version)}: ${entry.versionName} (${entry.versionCode})")
                        Text("${appString(R.string.label_sdk)}: API ${entry.targetSdk} / ${entry.minSdk}")
                        Text("${appString(R.string.label_apk_size)}: ${DebloatScriptGenerator.formatSize(entry.apkSizeBytes)}")
                        if (entry.installerPackage.isNotBlank()) {
                            Text("${appString(R.string.label_installer)}: ${entry.installerPackage}")
                        }
                        sha256?.let { digest ->
                            Surface(
                                modifier = Modifier.fillMaxWidth().clickable { onCopyText("SHA-256", digest) },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(appString(R.string.label_sha256), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    Text(digest, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace, maxLines = 2)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = onOpenApp, modifier = Modifier.weight(1f)) { Text(appString(R.string.btn_open_app), maxLines = 1) }
                            OutlinedButton(onClick = onExportApk, modifier = Modifier.weight(1f)) { Text(appString(R.string.btn_export_apk), maxLines = 1) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = onToggleQueue, modifier = Modifier.weight(1f)) {
                                Text(if (inQueue) appString(R.string.btn_clear_selection) else appString(R.string.btn_queue_toggle))
                            }
                            OutlinedButton(onClick = onOpenAndroidInfo, modifier = Modifier.weight(1f)) {
                                Text(appString(R.string.btn_android_info), maxLines = 1)
                            }
                        }
                    }

                    1 -> {
                        val filteredPerms = remember(entry.requestedPermissions, permQuery) {
                            val q = permQuery.trim().lowercase()
                            if (q.isEmpty()) entry.requestedPermissions
                            else entry.requestedPermissions.filter { it.lowercase().contains(q) }
                        }
                        val grantedCount = entry.grantedPermissions.size
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            item {
                                ShizukuInlineBanner(rootAvailable = rootAvailable, shizukuState = shizukuState)
                            }
                            item {
                                OutlinedTextField(
                                    value = permQuery,
                                    onValueChange = { permQuery = it },
                                    label = { Text(appString(R.string.hint_filter_permissions)) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            item {
                                Text(
                                    text = appString(R.string.label_perm_granted_fmt, grantedCount, entry.requestedPermissions.size),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            items(items = filteredPerms, key = { it }) { perm ->
                                val granted = perm in entry.grantedPermissions
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = perm.substringAfterLast('.'),
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Medium,
                                                color = if (granted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                            )
                                            Text(
                                                text = perm,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        KrillionSwitch(
                                            checked = granted,
                                            onCheckedChange = { allow ->
                                                if (rootAvailable) {
                                                    onTogglePermission(perm, allow)
                                                } else {
                                                    onOpenAndroidInfo()
                                                }
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        val filteredOps = remember(appOpsList, appOpQuery) {
                            val q = appOpQuery.trim().lowercase()
                            if (q.isEmpty()) appOpsList else appOpsList.filter { it.opName.lowercase().contains(q) }
                        }
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                ShizukuInlineBanner(rootAvailable = rootAvailable, shizukuState = shizukuState)
                            }
                            if (rootAvailable) {
                                item {
                                    OutlinedTextField(
                                        value = appOpQuery,
                                        onValueChange = { appOpQuery = it },
                                        label = { Text(appString(R.string.hint_filter_appops)) },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                                if (appOpsLoading) {
                                    item {
                                        Text(
                                            text = appString(R.string.label_appops_loading),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                } else if (!appOpsError.isNullOrBlank()) {
                                    item {
                                        Text(
                                            text = appString(R.string.msg_perm_update_fail, appOpsError.orEmpty()),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.error,
                                        )
                                    }
                                } else if (filteredOps.isEmpty()) {
                                    item {
                                        Text(
                                            text = appString(R.string.label_appops_empty),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                } else {
                                    items(filteredOps, key = { it.opName }) { op ->
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(10.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Text(
                                                    text = op.opName,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.SemiBold,
                                                )
                                                if (op.detail.isNotBlank()) {
                                                    Text(
                                                        text = op.detail,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    listOf(
                                                        "allow" to R.string.label_appop_allow,
                                                        "ignore" to R.string.label_appop_ignore,
                                                        "deny" to R.string.label_appop_deny,
                                                        "default" to R.string.label_appop_default,
                                                    ).forEach { (mode, labelRes) ->
                                                        FilterChip(
                                                            selected = op.mode == mode,
                                                            onClick = {
                                                                onSetAppOp(op.opName, mode) { ok ->
                                                                    if (ok) {
                                                                        appOpsList = appOpsList.map {
                                                                            if (it.opName == op.opName) it.copy(mode = mode) else it
                                                                        }
                                                                    }
                                                                }
                                                            },
                                                            label = { Text(appString(labelRes)) },
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    3 -> LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (!rootAvailable) {
                            item {
                                ShizukuInlineBanner(rootAvailable = false, shizukuState = shizukuState)
                            }
                        }
                        items(items = entry.components.take(250)) { comp ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "[${comp.kind.name.take(3)}] ${comp.name}${if (comp.exported) " (EXP)" else ""}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = FontFamily.Monospace,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (rootAvailable) {
                                        KrillionSwitch(
                                            checked = comp.enabled,
                                            onCheckedChange = { enable -> onToggleComponent(comp.name, enable) },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (entry.debloatTier != DebloatTier.UNKNOWN) {
                            item {
                                Text("${tierLabel(entry.debloatTier)}: ${entry.debloatNote}", fontWeight = FontWeight.SemiBold)
                            }
                        }
                        if (entry.trackers.isEmpty()) {
                            item {
                                KrillionEmptyState(
                                    icon = Icons.Outlined.Apps,
                                    title = appString(R.string.no_trackers_title),
                                    subtitle = appString(R.string.no_trackers_sub),
                                )
                            }
                        } else {
                            items(items = entry.trackers) { hit ->
                                Text("${hit.trackerName} (${hit.matchedClass})", style = MaterialTheme.typography.bodySmall)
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
private fun DebloatRemovalBadge(
    removal: String,
    displayLabel: String? = null,
    modifier: Modifier = Modifier,
) {
    val sem = LocalKrillionSemanticColors.current
    val key = removal.trim().lowercase()
    fun tone(fg: Color) = Triple(fg.copy(alpha = 0.14f), fg, fg.copy(alpha = 0.55f))
    val (containerColor, contentColor, borderColor) = when (key) {
        "recommended" -> tone(sem.success)
        "advanced" -> tone(sem.priorityMedium)
        "expert" -> tone(sem.warning)
        "unsafe" -> tone(sem.danger)
        else -> Triple(
            MaterialTheme.colorScheme.surfaceContainerHigh,
            MaterialTheme.colorScheme.onSurfaceVariant,
            MaterialTheme.colorScheme.outlineVariant,
        )
    }
    val text = displayLabel ?: removal.trim().lowercase().replaceFirstChar { it.uppercase() }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(KrillionTokens.BadgeRadius),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = contentColor,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
        )
    }
}

@Composable
private fun tierLabel(tier: DebloatTier): String = when (tier) {
    DebloatTier.RECOMMENDED -> appString(R.string.tier_recommended)
    DebloatTier.ADVANCED -> appString(R.string.tier_advanced)
    DebloatTier.EXPERT -> appString(R.string.tier_expert)
    DebloatTier.UNSAFE -> appString(R.string.tier_unsafe)
    DebloatTier.UNKNOWN -> appString(R.string.tier_unknown)
}
