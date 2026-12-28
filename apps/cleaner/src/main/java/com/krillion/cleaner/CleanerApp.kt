package com.krillion.cleaner

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FileCopy
import androidx.compose.material.icons.outlined.FolderDelete
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Swipe
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileCopy
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.krillion.cleaner.data.CleanerScanner
import com.krillion.cleaner.model.CleanerRulesEngine
import com.krillion.cleaner.model.CleanerScanResult
import com.krillion.cleaner.model.CleanerTab
import com.krillion.cleaner.model.JunkKind
import com.krillion.cleaner.model.LargeFileItem
import com.krillion.cleaner.model.defaultCleanerFilters
import com.krillion.core.designsystem.components.KrillionSkeletonBox
import com.krillion.core.designsystem.components.KrillionSkeletonHandoff
import com.krillion.core.common.KrillionFilterItem
import com.krillion.core.common.KrillionFilterMutations
import com.krillion.core.common.KrillionViewPrefsRepository
import com.krillion.core.common.shizuku.KrillionShizukuBridge
import com.krillion.core.designsystem.R as DesignR
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.core.designsystem.components.KrillionGlideNavigationBar
import com.krillion.core.designsystem.components.LocalKrillionDockBottomPadding
import com.krillion.core.designsystem.components.withoutBottom
import com.krillion.core.designsystem.components.KrillionNavItem
import com.krillion.core.designsystem.components.KrillionHoldToConfirmButton
import com.krillion.core.designsystem.components.KrillionExpandableSearchFab
import com.krillion.core.designsystem.components.KrillionActiveSearchChip
import com.krillion.core.designsystem.components.KrillionBadge
import com.krillion.core.designsystem.components.KrillionConfirmDialog
import com.krillion.core.designsystem.components.KrillionDirectNumberInput
import com.krillion.core.designsystem.components.KrillionEditableFilterBar
import com.krillion.core.designsystem.components.KrillionEmptyState
import com.krillion.core.designsystem.components.KrillionFloatingSearchFab
import com.krillion.core.designsystem.components.KrillionGridSortConfig
import com.krillion.core.designsystem.components.KrillionGridSortDialog
import com.krillion.core.designsystem.components.KrillionLoadingSpinner
import com.krillion.core.designsystem.components.KrillionPermissionCard
import com.krillion.core.designsystem.components.KrillionSearchDialog
import com.krillion.core.designsystem.components.KrillionSectionHeader
import com.krillion.core.designsystem.components.KrillionSettingsGroup
import com.krillion.core.designsystem.components.KrillionSettingsScreen
import com.krillion.core.designsystem.components.KrillionShizukuSettingsCard
import com.krillion.core.designsystem.components.KrillionSortOption
import com.krillion.core.designsystem.components.KrillionTokens
import com.krillion.core.designsystem.components.KrillionTopAppBar
import com.krillion.core.designsystem.components.KrillionBundledCard
import com.krillion.core.designsystem.components.KrillionIconBadge
import com.krillion.core.designsystem.components.KrillionTabTransition
import com.krillion.core.designsystem.locale.LocalAppResources
import com.krillion.core.designsystem.locale.appString
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch

@Composable
fun CleanerApp(
    appState: KrillionAppState,
    viewPrefsRepo: KrillionViewPrefsRepository,
) {
    val context = LocalContext.current
    val appResources = LocalAppResources.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val initialPrefs = remember { viewPrefsRepo.load() }
    var selectedTab by remember {
        mutableStateOf(
            runCatching { CleanerTab.valueOf(initialPrefs.selectedTabName.orEmpty()) }
                .getOrDefault(CleanerTab.OVERVIEW),
        )
    }
    var selectedFilterId by remember { mutableStateOf(initialPrefs.selectedFilterId) }
    var gridSort by remember {
        mutableStateOf(
            KrillionGridSortConfig(
                isGrid = initialPrefs.isGrid,
                columns = initialPrefs.gridColumns,
                sortFieldId = initialPrefs.sortField.ifBlank { "size" },
                sortAscending = initialPrefs.sortAscending,
            ),
        )
    }
    var showGridSortDialog by remember { mutableStateOf(false) }
    var showSettingsScreen by remember { mutableStateOf(false) }
    var showSearchDialog by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var filters by remember { mutableStateOf<List<KrillionFilterItem>>(defaultCleanerFilters()) }
    var minLargeMbText by remember { mutableStateOf(viewPrefsRepo.getString("min_large_mb", "5")) }
    var minAgeDaysText by remember { mutableStateOf(viewPrefsRepo.getString("min_age_days", "0")) }

    var hasStorageAccess by remember { mutableStateOf(CleanerScanner.hasAllFilesAccess()) }
    var isScanning by remember { mutableStateOf(false) }
    var scanResult by remember { mutableStateOf(CleanerScanResult()) }
    var selectedPaths by remember { mutableStateOf<Set<String>>(emptySet()) }
    var pendingConfirmDelete by remember { mutableStateOf<Set<String>?>(null) }
    var showSwiper by remember { mutableStateOf(false) }
    val shizukuState by KrillionShizukuBridge.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { KrillionShizukuBridge.init(context) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasStorageAccess = CleanerScanner.hasAllFilesAccess()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun requestAllFiles() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                        data = Uri.parse("package:${context.packageName}")
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    },
                )
            }.onFailure {
                runCatching {
                    context.startActivity(
                        Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        },
                    )
                }
            }
        }
    }

    fun runScan() {
        if (isScanning) return
        isScanning = true
        val minMb = minLargeMbText.toIntOrNull()?.coerceAtLeast(1) ?: 5
        val minDays = minAgeDaysText.toIntOrNull()?.coerceAtLeast(0) ?: 0
        viewPrefsRepo.putString("min_large_mb", minMb.toString())
        viewPrefsRepo.putString("min_age_days", minDays.toString())
        scope.launch {
            scanResult = CleanerScanner.runFullScan(context, minLargeFileMb = minMb, minAgeDays = minDays)
            selectedPaths = emptySet()
            isScanning = false
        }
    }

    fun executeDelete(paths: Set<String>) {
        scope.launch {
            val (count, freed) = CleanerScanner.deletePaths(paths)
            snackbarHostState.showSnackbar(
                appResources.getString(R.string.msg_cleaned_fmt, CleanerRulesEngine.formatBytes(freed), count),
            )
            pendingConfirmDelete = null
            selectedPaths = selectedPaths - paths
            runScan()
        }
    }

    BackHandler(enabled = showSettingsScreen) { showSettingsScreen = false }

    val tabTitle = when (selectedTab) {
        CleanerTab.OVERVIEW -> appString(R.string.tab_overview)
        CleanerTab.JUNK -> appString(R.string.tab_junk)
        CleanerTab.DUPLICATES -> appString(R.string.tab_duplicates)
        CleanerTab.STORAGE -> appString(R.string.tab_storage)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            KrillionTopAppBar(
                title = tabTitle,
                showSettingsScreen = showSettingsScreen,
                themeTransitionState = appState.themeTransitionState,
                onOpenSettings = { showSettingsScreen = true },
                onBackFromSettings = { showSettingsScreen = false },
                onOpenGridSort = if (selectedTab == CleanerTab.STORAGE || selectedTab == CleanerTab.JUNK) {
                    { showGridSortDialog = true }
                } else {
                    null
                },
                actions = {
                    IconButton(
                        onClick = { runScan() },
                        modifier = Modifier.size(44.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = appString(R.string.cd_scan),
                            modifier = Modifier.size(22.dp),
                        )
                    }
                },
            )
        },
        bottomBar = {
            if (!showSettingsScreen) {
                val navTabs = listOf(
                    CleanerTab.OVERVIEW to KrillionNavItem(appString(R.string.tab_overview), Icons.Outlined.CleaningServices, Icons.Rounded.CleaningServices),
                    CleanerTab.JUNK to KrillionNavItem(appString(R.string.tab_junk), Icons.Outlined.DeleteOutline, Icons.Rounded.DeleteOutline),
                    CleanerTab.DUPLICATES to KrillionNavItem(appString(R.string.tab_duplicates), Icons.Outlined.FileCopy, Icons.Rounded.FileCopy),
                    CleanerTab.STORAGE to KrillionNavItem(appString(R.string.tab_storage), Icons.Outlined.PieChart, Icons.Rounded.PieChart),
                )
                KrillionGlideNavigationBar(
                    items = navTabs.map { it.second },
                    selectedIndex = navTabs.indexOfFirst { it.first == selectedTab }.coerceAtLeast(0),
                    onSelect = { idx ->
                        selectedTab = navTabs[idx].first
                        viewPrefsRepo.saveTab(selectedTab.name)
                    },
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
                        benefitDescription = appString(R.string.shizuku_cleaner_benefit),
                    )
                    KrillionSettingsGroup(title = appString(R.string.tab_storage)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            KrillionDirectNumberInput(
                                value = minLargeMbText,
                                onValueChange = {
                                    minLargeMbText = it.filter(Char::isDigit).take(4)
                                    viewPrefsRepo.putString("min_large_mb", minLargeMbText)
                                },
                                label = appString(R.string.label_min_size_mb),
                                suffix = "MB",
                                modifier = Modifier.weight(1f),
                            )
                            KrillionDirectNumberInput(
                                value = minAgeDaysText,
                                onValueChange = {
                                    minAgeDaysText = it.filter(Char::isDigit).take(4)
                                    viewPrefsRepo.putString("min_age_days", minAgeDaysText)
                                },
                                label = appString(R.string.label_min_age_days),
                                suffix = "d",
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                },
            )
        } else {
            androidx.compose.runtime.CompositionLocalProvider(
                com.krillion.core.designsystem.components.LocalKrillionDockBottomPadding provides innerPadding.calculateBottomPadding(),
            ) {
            val contentMod = Modifier
                .fillMaxSize()
                .padding(innerPadding.withoutBottom())
            Box(modifier = contentMod) {
            Column(modifier = Modifier.fillMaxSize()) {
                if (!hasStorageAccess) {
                    KrillionPermissionCard(
                        title = appString(R.string.perm_storage_title),
                        subtitle = appString(R.string.perm_storage_sub),
                        buttonLabel = appString(R.string.btn_grant_storage),
                        onRequestPermission = ::requestAllFiles,
                    )
                }

                KrillionSkeletonHandoff(
                    isLoading = isScanning,
                    modifier = Modifier.fillMaxSize(),
                    skeleton = {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                KrillionLoadingSpinner(size = 36.dp)
                                Text(appString(R.string.label_scanning), style = MaterialTheme.typography.bodyMedium)
                            }
                            KrillionSkeletonBox(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(120.dp),
                                shape = RoundedCornerShape(16.dp),
                            )
                            repeat(3) {
                                KrillionSkeletonBox(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(76.dp),
                                    shape = RoundedCornerShape(14.dp),
                                )
                            }
                        }
                    },
                ) {
                    when (selectedTab) {
                        CleanerTab.OVERVIEW -> {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = com.krillion.core.designsystem.components.krillionListPaddingWithDock(PaddingValues(16.dp)),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                item {
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                                    ) {
                                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text(appString(R.string.label_total_reclaimable), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                            Text(
                                                CleanerRulesEngine.formatBytes(scanResult.totalJunkBytes + scanResult.totalDuplicateBytes),
                                                style = MaterialTheme.typography.headlineMedium,
                                                fontWeight = FontWeight.Bold,
                                            )
                                            if (scanResult.totalBytes > 0L) {
                                                val frac = (scanResult.usedBytes.toFloat() / scanResult.totalBytes.toFloat()).coerceIn(0f, 1f)
                                                LinearProgressIndicator(progress = { frac }, modifier = Modifier.fillMaxWidth())
                                                Text(
                                                    "${CleanerRulesEngine.formatBytes(scanResult.usedBytes)} / ${CleanerRulesEngine.formatBytes(scanResult.totalBytes)}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            Button(onClick = ::runScan, modifier = Modifier.fillMaxWidth()) {
                                                Text(appString(R.string.btn_scan_now))
                                            }
                                            if (shizukuState.isReady) {
                                                OutlinedButton(
                                                    onClick = {
                                                        scope.launch {
                                                            val res = KrillionShizukuBridge.runShizukuCommand(
                                                                context,
                                                                "pm trim-caches 999999999999",
                                                            )
                                                            snackbarHostState.showSnackbar(
                                                                if (res.isSuccess) {
                                                                    appResources.getString(R.string.msg_shizuku_trim_ok)
                                                                } else {
                                                                    appResources.getString(R.string.msg_shizuku_trim_fail, res.exceptionOrNull()?.message.orEmpty())
                                                                },
                                                            )
                                                            runScan()
                                                        }
                                                    },
                                                    modifier = Modifier.fillMaxWidth(),
                                                ) {
                                                    Text(appString(R.string.btn_shizuku_trim_caches))
                                                }
                                            }
                                        }
                                    }
                                }
                                item {
                                    CleanerModuleCard(
                                        title = appString(R.string.card_corpse_title),
                                        subtitle = appString(R.string.card_corpse_sub),
                                        sizeText = CleanerRulesEngine.formatBytes(scanResult.corpses.sumOf { it.sizeBytes }),
                                        countText = appResources.getString(R.string.label_items_found, scanResult.corpses.size),
                                        onClick = { selectedTab = CleanerTab.JUNK; selectedFilterId = "corpse" },
                                    )
                                }
                                item {
                                    CleanerModuleCard(
                                        title = appString(R.string.card_system_title),
                                        subtitle = appString(R.string.card_system_sub),
                                        sizeText = CleanerRulesEngine.formatBytes(scanResult.systemJunk.sumOf { it.sizeBytes }),
                                        countText = appResources.getString(R.string.label_items_found, scanResult.systemJunk.size),
                                        onClick = { selectedTab = CleanerTab.JUNK; selectedFilterId = null },
                                    )
                                }
                                item {
                                    CleanerModuleCard(
                                        title = appString(R.string.card_cache_title),
                                        subtitle = appString(R.string.card_cache_sub),
                                        sizeText = CleanerRulesEngine.formatBytes(scanResult.appCaches.sumOf { it.sizeBytes }),
                                        countText = appResources.getString(R.string.label_items_found, scanResult.appCaches.size),
                                        onClick = { selectedTab = CleanerTab.JUNK; selectedFilterId = "cache" },
                                    )
                                }
                                item {
                                    CleanerModuleCard(
                                        title = appString(R.string.card_dup_title),
                                        subtitle = appString(R.string.card_dup_sub),
                                        sizeText = CleanerRulesEngine.formatBytes(scanResult.totalDuplicateBytes),
                                        countText = appResources.getString(R.string.label_groups_found, scanResult.duplicateGroups.size),
                                        onClick = { selectedTab = CleanerTab.DUPLICATES },
                                    )
                                }
                                item {
                                    OutlinedButton(
                                        onClick = {
                                            runCatching {
                                                context.startActivity(
                                                    Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS).apply {
                                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                    },
                                                )
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(appString(R.string.btn_open_storage_settings))
                                    }
                                }
                            }
                        }

                        CleanerTab.JUNK -> {
                            Column(modifier = Modifier.fillMaxSize()) {
                            val activeFilter = filters.firstOrNull { it.id == selectedFilterId }
                            val q = searchQuery.trim().lowercase()
                            val filtered = scanResult.allJunk.filter { item ->
                                (activeFilter == null || CleanerRulesEngine.matchesFilter(item, activeFilter)) &&
                                    (q.isEmpty() || item.name.lowercase().contains(q) || item.path.lowercase().contains(q))
                            }.let { list ->
                                val sorted = when (gridSort.sortFieldId) {
                                    "name" -> list.sortedBy { it.name.lowercase() }
                                    "date" -> list.sortedBy { it.lastModifiedMs }
                                    else -> list.sortedBy { it.sizeBytes }
                                }
                                if (gridSort.sortAscending) sorted else sorted.reversed()
                            }

                            KrillionEditableFilterBar(
                                filters = filters,
                                selectedFilterId = selectedFilterId,
                                onSelectFilter = { id -> selectedFilterId = id; viewPrefsRepo.saveFilterId(id) },
                                onCreateFilter = { l, r -> filters = KrillionFilterMutations.addFilter(filters, l, r) },
                                onUpdateFilter = { id, l, r -> filters = KrillionFilterMutations.updateFilter(filters, id, l, r) },
                                onDeleteFilter = { id -> filters = KrillionFilterMutations.deleteFilter(filters, id) },
                                onMoveFilter = { id, d -> filters = KrillionFilterMutations.moveFilter(filters, id, d) },
                                onResetDefaults = { filters = defaultCleanerFilters(); selectedFilterId = null },
                                showRuleField = true,
                                ruleHint = appString(R.string.cleaner_filter_hint),
                            )

                            KrillionActiveSearchChip(query = searchQuery, onOpenSearch = { showSearchDialog = true }, onClear = { searchQuery = "" })

                            val selectedJunkBytes = filtered.filter { it.path in selectedPaths }.sumOf { it.sizeBytes }
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        selectedPaths = if (filtered.all { it.path in selectedPaths }) {
                                            selectedPaths - filtered.map { it.path }.toSet()
                                        } else {
                                            selectedPaths + filtered.map { it.path }
                                        }
                                    },
                                ) {
                                    Text(appString(if (filtered.isNotEmpty() && filtered.all { it.path in selectedPaths }) R.string.btn_clear_selection else R.string.btn_select_all))
                                }
                                Button(
                                    enabled = selectedPaths.isNotEmpty(),
                                    onClick = { pendingConfirmDelete = selectedPaths },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(
                                        appResources.getString(R.string.btn_clean_selected, CleanerRulesEngine.formatBytes(selectedJunkBytes)),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }

                            if (filtered.isEmpty()) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    KrillionEmptyState(
                                        icon = Icons.Outlined.FolderDelete,
                                        title = appString(R.string.empty_clean_title),
                                        subtitle = appString(R.string.empty_clean_sub),
                                    )
                                }
                            } else if (gridSort.isGrid) {
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(gridSort.columns.coerceIn(1, 6)),
                                    contentPadding = com.krillion.core.designsystem.components.krillionListPaddingWithDock(KrillionTokens.ListPaddingWithFab),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    items(filtered, key = { it.path }) { item ->
                                        val checked = item.path in selectedPaths
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                                            border = BorderStroke(1.dp, if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                                            modifier = Modifier.fillMaxWidth().clickable {
                                                selectedPaths = if (checked) selectedPaths - item.path else selectedPaths + item.path
                                            },
                                        ) {
                                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Checkbox(checked = checked, onCheckedChange = null)
                                                    Spacer(Modifier.width(4.dp))
                                                    KrillionBadge(text = item.kind.name.take(6), highlighted = checked)
                                                }
                                                Text(item.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(CleanerRulesEngine.formatBytes(item.sizeBytes), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                            }
                                        }
                                    }
                                }
                            } else {
                                LazyColumn(
                                    contentPadding = com.krillion.core.designsystem.components.krillionListPaddingWithDock(KrillionTokens.ListPaddingWithFab),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    items(filtered, key = { it.path }) { item ->
                                        val checked = item.path in selectedPaths
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                                            border = BorderStroke(1.dp, if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                                            modifier = Modifier.fillMaxWidth().clickable {
                                                selectedPaths = if (checked) selectedPaths - item.path else selectedPaths + item.path
                                            },
                                        ) {
                                            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Checkbox(checked = checked, onCheckedChange = null)
                                                Spacer(Modifier.width(8.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(item.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    Text(item.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                }
                                                Text(CleanerRulesEngine.formatBytes(item.sizeBytes), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                            }
                                        }
                                    }
                                }
                            }
                            }
                        }

                        CleanerTab.DUPLICATES -> {
                            Column(modifier = Modifier.fillMaxSize()) {
                            val q = searchQuery.trim().lowercase()
                            val groups = scanResult.duplicateGroups.filter { grp ->
                                q.isEmpty() || grp.files.any { it.name.lowercase().contains(q) }
                            }
                            KrillionActiveSearchChip(query = searchQuery, onOpenSearch = { showSearchDialog = true }, onClear = { searchQuery = "" })
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = { selectedPaths = CleanerRulesEngine.selectDuplicatesKeepingNewest(groups) },
                                    modifier = Modifier.weight(1f),
                                ) { Text(appString(R.string.btn_keep_newest), maxLines = 1) }
                                OutlinedButton(
                                    onClick = { selectedPaths = CleanerRulesEngine.selectDuplicatesKeepingOldest(groups) },
                                    modifier = Modifier.weight(1f),
                                ) { Text(appString(R.string.btn_keep_oldest), maxLines = 1) }
                            }
                            val dupSelectedBytes = groups.flatMap { it.files }.filter { it.path in selectedPaths }.sumOf { it.sizeBytes }
                            Button(
                                enabled = selectedPaths.isNotEmpty(),
                                onClick = { pendingConfirmDelete = selectedPaths },
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                            ) {
                                Text(appResources.getString(R.string.btn_clean_selected, CleanerRulesEngine.formatBytes(dupSelectedBytes)))
                            }
                            if (groups.isEmpty()) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    KrillionEmptyState(
                                        icon = Icons.Outlined.FileCopy,
                                        title = appString(R.string.empty_dup_title),
                                        subtitle = appString(R.string.empty_dup_sub),
                                    )
                                }
                            } else {
                                LazyColumn(
                                    contentPadding = com.krillion.core.designsystem.components.krillionListPaddingWithDock(KrillionTokens.ListPaddingWithFab),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    items(groups, key = { it.hashHex }) { grp ->
                                        Card(
                                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        ) {
                                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                    Text("${grp.files.size} copies • ${CleanerRulesEngine.formatBytes(grp.sizeBytes)}", fontWeight = FontWeight.SemiBold)
                                                    KrillionBadge(text = grp.files.first().mimeCategory, highlighted = true)
                                                }
                                                grp.files.forEach { file ->
                                                    val checked = file.path in selectedPaths
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth().clickable {
                                                            selectedPaths = if (checked) selectedPaths - file.path else selectedPaths + file.path
                                                        }.padding(vertical = 4.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                    ) {
                                                        Checkbox(checked = checked, onCheckedChange = null)
                                                        Spacer(Modifier.width(6.dp))
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(file.name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium)
                                                            Text(file.parentFolder, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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

                        CleanerTab.STORAGE -> {
                            val q = searchQuery.trim().lowercase()
                            val large = scanResult.largestFiles.filter {
                                q.isEmpty() || it.name.lowercase().contains(q) || it.category.lowercase().contains(q)
                            }.let { list ->
                                val sorted = when (gridSort.sortFieldId) {
                                    "name" -> list.sortedBy { it.name.lowercase() }
                                    "date" -> list.sortedBy { it.lastModifiedMs }
                                    else -> list.sortedBy { it.sizeBytes }
                                }
                                if (gridSort.sortAscending) sorted else sorted.reversed()
                            }
                            Column(modifier = Modifier.fillMaxSize()) {
                            KrillionActiveSearchChip(query = searchQuery, onOpenSearch = { showSearchDialog = true }, onClear = { searchQuery = "" })
                            LazyColumn(
                                modifier = Modifier.fillMaxWidth().weight(1f),
                                contentPadding = com.krillion.core.designsystem.components.krillionListPaddingWithDock(PaddingValues(top = 8.dp, bottom = 92.dp)),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                if (large.isNotEmpty()) {
                                    item(key = "swiper_btn") {
                                        OutlinedButton(
                                            onClick = { showSwiper = true },
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                                        ) {
                                            Icon(Icons.Outlined.Swipe, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(appString(R.string.btn_swiper))
                                        }
                                    }
                                }

                                val treeRoot = scanResult.storageTreeRoot
                                if (treeRoot != null && treeRoot.sizeBytes > 0L) {
                                    item(key = "wiztree_map") {
                                        com.krillion.cleaner.ui.WizTreeStorageMap(
                                            root = treeRoot,
                                            onDeletePath = { path -> pendingConfirmDelete = setOf(path) },
                                        )
                                    }
                                } else {
                                    item(key = "storage_empty") {
                                        Box(
                                            modifier = Modifier.fillMaxWidth().padding(top = 48.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            KrillionEmptyState(
                                                icon = Icons.Outlined.FolderDelete,
                                                title = appString(R.string.storage_empty_title),
                                                subtitle = appString(R.string.storage_empty_sub),
                                            )
                                        }
                                    }
                                }

                                if (scanResult.categories.isNotEmpty()) {
                                    item(key = "cat_hdr") {
                                        KrillionSectionHeader(
                                            title = appString(R.string.storage_categories_title),
                                            modifier = Modifier.padding(horizontal = 16.dp),
                                        )
                                    }
                                    items(scanResult.categories, key = { "cat_${it.label}" }) { cat ->
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Text("${cat.label} (${cat.fileCount})", fontWeight = FontWeight.Medium)
                                                Text(CleanerRulesEngine.formatBytes(cat.totalBytes), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                                            }
                                        }
                                    }
                                }

                                if (large.isNotEmpty()) {
                                    item(key = "large_hdr") {
                                        KrillionSectionHeader(
                                            title = appString(R.string.storage_largest_title),
                                            modifier = Modifier.padding(horizontal = 16.dp),
                                        )
                                    }
                                    items(large, key = { it.path }) { item ->
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                                        ) {
                                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(item.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    Text("${item.category} • ${item.folder}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                                Text(CleanerRulesEngine.formatBytes(item.sizeBytes), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                                IconButton(onClick = { pendingConfirmDelete = setOf(item.path) }) {
                                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = appString(R.string.swiper_delete), tint = MaterialTheme.colorScheme.error)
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
                if (selectedTab != CleanerTab.OVERVIEW) {
                    KrillionExpandableSearchFab(
                        expanded = showSearchDialog,
                        query = searchQuery,
                        placeholder = appString(DesignR.string.krillion_search_title),
                        onExpandedChange = { showSearchDialog = it },
                        onQueryChange = { searchQuery = it },
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(
                                end = if (showSearchDialog) 0.dp else 16.dp,
                                bottom = if (showSearchDialog) 0.dp else 16.dp,
                            ),
                    )
                }
            }
            }
        }
    }

    if (showGridSortDialog) {
        KrillionGridSortDialog(
            config = gridSort,
            sortOptions = listOf(
                KrillionSortOption("size", appString(R.string.sort_size)),
                KrillionSortOption("name", appString(R.string.sort_name)),
                KrillionSortOption("date", appString(R.string.sort_date)),
            ),
            onApply = { next ->
                gridSort = next
                viewPrefsRepo.saveGridSort(next.isGrid, next.columns, next.sortFieldId, next.sortAscending)
            },
            onDismiss = { showGridSortDialog = false },
        )
    }

    pendingConfirmDelete?.let { targets ->
        val total = (scanResult.allJunk.filter { it.path in targets }.sumOf { it.sizeBytes }) +
            (scanResult.duplicateGroups.flatMap { it.files }.filter { it.path in targets }.sumOf { it.sizeBytes }) +
            (scanResult.largestFiles.filter { it.path in targets }.sumOf { it.sizeBytes })
        AlertDialog(
            onDismissRequest = { pendingConfirmDelete = null },
            title = { Text(appString(R.string.confirm_clean_title)) },
            text = {
                Text(
                    appResources.getString(
                        R.string.confirm_clean_msg,
                        targets.size,
                        CleanerRulesEngine.formatBytes(total),
                    ),
                )
            },
            confirmButton = {
                KrillionHoldToConfirmButton(
                    label = appString(R.string.swiper_delete),
                    onConfirmed = { executeDelete(targets) },
                    icon = Icons.Outlined.DeleteOutline,
                )
            },
            dismissButton = {
                TextButton(onClick = { pendingConfirmDelete = null }) {
                    Text(appString(DesignR.string.krillion_btn_cancel))
                }
            },
        )
    }

    if (showSwiper) {
        QuickSwiperDialog(
            items = scanResult.largestFiles,
            onDeleteItem = { item -> executeDelete(setOf(item.path)) },
            onDismiss = { showSwiper = false },
        )
    }
}

@Composable
private fun CleanerModuleCard(
    title: String,
    subtitle: String,
    sizeText: String,
    countText: String,
    onClick: () -> Unit,
) {
    KrillionBundledCard(
        onClick = onClick,
        accentStripeColor = MaterialTheme.colorScheme.primary,
        contentPadding = PaddingValues(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            KrillionIconBadge(
                icon = Icons.Outlined.DeleteOutline,
                tint = MaterialTheme.colorScheme.primary,
                size = 42.dp,
                iconSize = 21.dp,
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(countText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(sizeText, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun QuickSwiperDialog(
    items: List<LargeFileItem>,
    onDeleteItem: (LargeFileItem) -> Unit,
    onDismiss: () -> Unit,
) {
    var index by remember { mutableStateOf(0) }
    val current = items.getOrNull(index)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(appString(R.string.btn_swiper)) },
        text = {
            if (current == null) {
                Text(appString(R.string.swiper_done))
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(current.name, fontWeight = FontWeight.Bold)
                    Text("${current.category} • ${current.folder}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(CleanerRulesEngine.formatBytes(current.sizeBytes), style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                    Text("${index + 1} / ${items.size}", style = MaterialTheme.typography.labelSmall)
                }
            }
        },
        confirmButton = {
            if (current != null) {
                Button(onClick = { onDeleteItem(current); index++ }) {
                    Text(appString(R.string.swiper_delete))
                }
            } else {
                Button(onClick = onDismiss) { Text(appString(DesignR.string.krillion_btn_close)) }
            }
        },
        dismissButton = {
            if (current != null) {
                TextButton(onClick = { index++ }) {
                    Text(appString(R.string.swiper_keep))
                }
            }
        },
    )
}
