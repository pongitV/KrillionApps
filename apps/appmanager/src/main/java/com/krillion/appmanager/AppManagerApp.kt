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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Terminal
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
import androidx.compose.material3.PrimaryTabRow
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
import com.krillion.core.designsystem.R as DesignR
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.core.designsystem.components.KrillionActiveSearchChip
import com.krillion.core.designsystem.components.KrillionAppIcon
import com.krillion.core.designsystem.components.KrillionBadge
import com.krillion.core.designsystem.components.KrillionDropdownSelector
import com.krillion.core.designsystem.components.KrillionEditableFilterBar
import com.krillion.core.designsystem.components.KrillionEmptyState
import com.krillion.core.designsystem.components.KrillionFloatingSearchFab
import com.krillion.core.designsystem.components.KrillionLoadingSpinner
import com.krillion.core.designsystem.components.KrillionSearchDialog
import com.krillion.core.designsystem.components.KrillionSectionHeader
import com.krillion.core.designsystem.components.KrillionSettingsScreen
import com.krillion.core.designsystem.components.KrillionTokens
import com.krillion.core.designsystem.components.KrillionTopAppBar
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
    SCRIPTS(R.string.tab_scripts, Icons.Rounded.Terminal, Icons.Outlined.Terminal),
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
) {
    val context = LocalContext.current
    val appResources = LocalAppResources.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var pendingExportApkPath by remember { mutableStateOf<String?>(null) }
    var pendingScriptText by remember { mutableStateOf<String?>(null) }
    var scriptAction by remember { mutableStateOf(PackageCommandAction.UNINSTALL_USER) }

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

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            KrillionTopAppBar(
                title = appString(selectedTab.labelRes),
                showSettingsScreen = showSettingsScreen,
                themeTransitionState = appState.themeTransitionState,
                onOpenSettings = { onShowSettingsScreen(true) },
                onBackFromSettings = { onShowSettingsScreen(false) },
                actions = {
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Outlined.Refresh, contentDescription = appString(R.string.cd_refresh))
                    }
                },
            )
        },
        bottomBar = {
            if (!showSettingsScreen) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                    AppManagerTab.entries.forEach { tab ->
                        val selected = tab == selectedTab
                        val label = appString(tab.labelRes)
                        NavigationBarItem(
                            selected = selected,
                            onClick = { onSelectTab(tab) },
                            icon = { Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, contentDescription = label) },
                            label = { Text(label) },
                        )
                    }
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
                extraSections = if (packages != null) {
                    {
                        val snapshotFile = remember { context.filesDir.resolve("pkg_snapshot.json") }
                        val currentSnaps = remember(packages) {
                            packages.map { PackageSnapshot(it.packageName, it.versionCode, it.requestedPermissions) }
                        }
                        val diffCount = remember(currentSnaps) {
                            val raw = AtomicFileStore.readTextOrNull(snapshotFile).orEmpty()
                            val prev = PackageDiffEngine.decodeSnapshots(raw)
                            if (prev.isEmpty()) 0 else PackageDiffEngine.diffSnapshots(prev, currentSnaps).size
                        }
                        KrillionSectionHeader(title = appString(R.string.tab_packages))
                        Text(
                            text = appResources.getString(R.string.diff_changes_fmt, diffCount),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                        )
                        OutlinedButton(
                            onClick = {
                                AtomicFileStore.writeTextAtomic(
                                    snapshotFile,
                                    PackageDiffEngine.encodeSnapshots(currentSnaps),
                                )
                                showMessage(appResources.getString(R.string.msg_snapshot_saved, currentSnaps.size))
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                        ) {
                            Text(appString(R.string.btn_save_snapshot))
                        }
                        OutlinedButton(
                            onClick = {
                                pendingScriptText = DebloatScriptGenerator.buildBatchScript(selectedPackages.toList(), scriptAction)
                                exportScriptLauncher.launch("krillion-debloat.sh")
                            },
                            enabled = selectedPackages.isNotEmpty(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                        ) {
                            Text(appString(R.string.btn_export_sh))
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
            val contentModifier = Modifier.fillMaxSize().padding(innerPadding)
            when (selectedTab) {
                AppManagerTab.PACKAGES -> PackagesScreen(
                    packages = packages,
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
                    onToggleSelect = onTogglePackageSelection,
                    onInspect = { onInspectPackage(it.packageName) },
                    onOpenScripts = { onSelectTab(AppManagerTab.SCRIPTS) },
                    modifier = contentModifier,
                )

                AppManagerTab.SCRIPTS -> ScriptsScreen(
                    rootAvailable = rootAvailable,
                    selectedPackages = selectedPackages.toList(),
                    sessionHistory = sessionHistory,
                    action = scriptAction,
                    onSelectAction = { scriptAction = it },
                    onCopyScript = { script -> copyToClipboard("Krillion Debloat Script", script) },
                    onRunRoot = { pkgs, script ->
                        onRunRootScript(pkgs, script) { ok, err ->
                            showMessage(if (ok) appResources.getString(R.string.msg_root_ok) else appResources.getString(R.string.msg_root_fail, err.orEmpty()))
                        }
                    },
                    onCopyRestoreSingle = { pkg ->
                        copyToClipboard("Restore", DebloatScriptGenerator.buildSingleCommand(pkg, PackageCommandAction.RESTORE_SYSTEM))
                    },
                    modifier = contentModifier,
                )
            }
        }
    }

    val inspectedEntry = remember(packages, inspectedPackageName) {
        packages?.firstOrNull { it.packageName == inspectedPackageName }
    }
    if (inspectedEntry != null) {
        PackageInspectorSheet(
            entry = inspectedEntry,
            inQueue = inspectedEntry.packageName in selectedPackages,
            onDismiss = { onInspectPackage(null) },
            onToggleQueue = { onTogglePackageSelection(inspectedEntry.packageName) },
            onOpenApp = { PackageInspector.openApp(context, inspectedEntry.packageName) },
            onOpenAndroidInfo = { PackageInspector.openSystemSettings(context, inspectedEntry.packageName) },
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
    val filtered = remember(packages, activeFilter, searchQuery, sortMode) {
        val q = searchQuery.trim().lowercase()
        val list = packages.filter { entry ->
            val okFilter = activeFilter == null || AppManagerFilterEngine.matches(entry, activeFilter)
            val okQuery = q.isEmpty() ||
                entry.label.lowercase().contains(q) ||
                entry.packageName.lowercase().contains(q)
            okFilter && okQuery
        }
        when (sortMode) {
            PackageSortMode.NAME -> list.sortedBy { it.label.lowercase() }
            PackageSortMode.SIZE -> list.sortedByDescending { it.apkSizeBytes }
            PackageSortMode.UPDATED -> list.sortedByDescending { it.lastUpdateTime }
            PackageSortMode.TRACKERS -> list.sortedByDescending { it.trackers.size }
        }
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

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = KrillionTokens.ListPaddingWithFab,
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
        KrillionFloatingSearchFab(
            hasActiveQuery = searchQuery.isNotBlank(),
            onClick = { showSearchDialog = true },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
        )
    }

    if (showSearchDialog) {
        KrillionSearchDialog(
            query = searchQuery,
            onQueryChange = onSearchQueryChange,
            placeholder = appResources.getString(R.string.hint_search_packages, packages.size),
            onDismiss = { showSearchDialog = false },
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
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(checked = selected, onCheckedChange = { onToggleSelect() })
            KrillionAppIcon(
                packageName = entry.packageName,
                contentDescription = entry.label,
                size = 38.dp,
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(entry.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(entry.packageName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(modifier = Modifier.height(4.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    KrillionBadge(appString(if (entry.isSystem) R.string.badge_system else R.string.badge_user))
                    KrillionBadge(DebloatScriptGenerator.formatSize(entry.apkSizeBytes))
                    if (!entry.isEnabled) KrillionBadge(appString(R.string.badge_disabled), highlighted = true)
                    if (entry.trackers.isNotEmpty()) {
                        KrillionBadge(appResources.getString(R.string.badge_trackers_count, entry.trackers.size), highlighted = true)
                    }
                    if (entry.debloatTier != DebloatTier.UNKNOWN) {
                        KrillionBadge(tierLabel(entry.debloatTier))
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
    onToggleSelect: (String) -> Unit,
    onInspect: (ManagedAppEntry) -> Unit,
    onOpenScripts: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val candidates = remember(packages) {
        packages.filter { it.debloatTier != DebloatTier.UNKNOWN }
            .sortedBy { it.debloatTier.ordinal }
    }
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (selectedPackages.isNotEmpty()) {
            item {
                Button(onClick = onOpenScripts, modifier = Modifier.fillMaxWidth()) {
                    Text("${appString(R.string.tab_scripts)} (${selectedPackages.size})")
                }
            }
        }
        items(items = candidates, key = { it.packageName }) { entry ->
            Card(
                modifier = Modifier.fillMaxWidth().clickable { onInspect(entry) },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = entry.packageName in selectedPackages,
                        enabled = entry.debloatTier != DebloatTier.UNSAFE,
                        onCheckedChange = { onToggleSelect(entry.packageName) },
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(entry.label, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            KrillionBadge(tierLabel(entry.debloatTier))
                        }
                        Text(entry.packageName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (entry.debloatNote.isNotBlank()) {
                            Text(entry.debloatNote, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScriptsScreen(
    rootAvailable: Boolean,
    selectedPackages: List<String>,
    sessionHistory: List<String>,
    action: PackageCommandAction,
    onSelectAction: (PackageCommandAction) -> Unit,
    onCopyScript: (String) -> Unit,
    onRunRoot: (List<String>, String) -> Unit,
    onCopyRestoreSingle: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val script = remember(selectedPackages, action) {
        if (selectedPackages.isEmpty()) "" else DebloatScriptGenerator.buildBatchScript(selectedPackages, action)
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = appString(
                        R.string.scripts_root_status,
                        appString(if (rootAvailable) R.string.root_ready else R.string.root_missing),
                    ),
                    modifier = Modifier.padding(14.dp),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }

        item {
            KrillionDropdownSelector(
                items = PackageCommandAction.entries,
                selectedItem = action,
                itemLabel = { act ->
                    val labelRes = when (act) {
                        PackageCommandAction.UNINSTALL_USER -> R.string.scripts_action_uninstall
                        PackageCommandAction.RESTORE_SYSTEM -> R.string.scripts_action_restore
                        PackageCommandAction.DISABLE_USER -> R.string.scripts_action_disable
                        PackageCommandAction.ENABLE -> R.string.scripts_action_enable
                    }
                    appString(labelRes)
                },
                onSelect = onSelectAction,
                leadingIcon = Icons.Outlined.Terminal,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (selectedPackages.isEmpty()) {
            item {
                Text(appString(R.string.scripts_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = script,
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp),
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onCopyScript(script) }, modifier = Modifier.weight(1f)) {
                        Text(appString(R.string.btn_copy_adb))
                    }
                    if (rootAvailable) {
                        Button(onClick = { onRunRoot(selectedPackages, script) }, modifier = Modifier.weight(1f)) {
                            Text(appString(R.string.btn_run_root))
                        }
                    }
                }
            }
        }

        if (sessionHistory.isNotEmpty()) {
            item { KrillionSectionHeader(title = appString(R.string.session_restorable_title)) }
            items(items = sessionHistory, key = { it }) { pkg ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(pkg, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                        TextButton(onClick = { onCopyRestoreSingle(pkg) }) { Text(appString(R.string.btn_copy_adb)) }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PackageInspectorSheet(
    entry: ManagedAppEntry,
    inQueue: Boolean,
    onDismiss: () -> Unit,
    onToggleQueue: () -> Unit,
    onOpenApp: () -> Unit,
    onOpenAndroidInfo: () -> Unit,
    onExportApk: () -> Unit,
    onCopyText: (String, String) -> Unit,
    onShareAudit: (String?) -> Unit,
) {
    var innerTab by remember { mutableIntStateOf(0) }
    var sha256 by remember(entry.sourceDir) { mutableStateOf<String?>(null) }
    LaunchedEffect(entry.sourceDir) {
        sha256 = if (entry.sourceDir.isNotBlank()) PackageInspector.computeApkSha256(entry.sourceDir) else null
    }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(entry.label, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(entry.packageName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = { onShareAudit(sha256) }) {
                    Icon(Icons.Outlined.Share, contentDescription = appString(DesignR.string.krillion_cd_share))
                }
            }

            PrimaryTabRow(selectedTabIndex = innerTab) {
                Tab(selected = innerTab == 0, onClick = { innerTab = 0 }, text = { Text(appString(R.string.inspector_overview)) })
                Tab(selected = innerTab == 1, onClick = { innerTab = 1 }, text = { Text(appString(R.string.inspector_permissions, entry.requestedPermissions.size), maxLines = 1) })
                Tab(selected = innerTab == 2, onClick = { innerTab = 2 }, text = { Text(appString(R.string.inspector_components, entry.components.size), maxLines = 1) })
                Tab(selected = innerTab == 3, onClick = { innerTab = 3 }, text = { Text(appString(R.string.inspector_trackers, entry.trackers.size), maxLines = 1) })
            }

            Spacer(modifier = Modifier.height(10.dp))
            Box(modifier = Modifier.height(290.dp)) {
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

                    1 -> LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(items = entry.requestedPermissions) { perm ->
                            val granted = perm in entry.grantedPermissions
                            Text(
                                text = "${if (granted) "[OK]" else "[--]"} ${perm.substringAfterLast('.')}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (granted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    2 -> LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(items = entry.components.take(250)) { comp ->
                            Text(
                                text = "[${comp.kind.name.take(3)}] ${comp.name}${if (comp.exported) " (EXP)" else ""}",
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                            )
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

@Composable
private fun tierLabel(tier: DebloatTier): String = when (tier) {
    DebloatTier.RECOMMENDED -> appString(R.string.tier_recommended)
    DebloatTier.ADVANCED -> appString(R.string.tier_advanced)
    DebloatTier.EXPERT -> appString(R.string.tier_expert)
    DebloatTier.UNSAFE -> appString(R.string.tier_unsafe)
    DebloatTier.UNKNOWN -> appString(R.string.tier_unknown)
}
