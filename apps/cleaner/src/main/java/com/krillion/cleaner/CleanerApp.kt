package com.krillion.cleaner

import kotlinx.coroutines.withContext
import androidx.compose.runtime.saveable.rememberSaveable
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FileCopy
import androidx.compose.material.icons.outlined.FolderDelete
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material.icons.outlined.Swipe
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.FileCopy
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.krillion.cleaner.data.CleanerFileOpener
import com.krillion.cleaner.data.CleanerFileThumbnail
import com.krillion.cleaner.data.CleanerScanCacheRepository
import com.krillion.cleaner.data.CleanerScanner
import com.krillion.cleaner.model.CleanerRulesEngine
import com.krillion.cleaner.model.CleanerScanResult
import com.krillion.cleaner.model.CleanerTab
import com.krillion.cleaner.model.DuplicatesFilterMode
import com.krillion.cleaner.model.DuplicatesProgressState
import com.krillion.cleaner.model.JunkCandidate
import com.krillion.cleaner.model.JunkKind
import com.krillion.cleaner.model.StorageTreeNode
import com.krillion.cleaner.model.defaultCleanerFilters
import com.krillion.cleaner.ui.CleanerFilePreviewDialog
import com.krillion.cleaner.ui.CleanerFilePreviewItem
import com.krillion.cleaner.ui.CleanerFloatingSelectionRail
import com.krillion.cleaner.ui.CleanerRailAction
import com.krillion.cleaner.ui.MediaSwipeScreen
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import com.krillion.core.designsystem.components.KrillionSkeletonBox
import com.krillion.core.designsystem.components.KrillionSkeletonHandoff
import com.krillion.core.common.KrillionFilterItem
import com.krillion.core.common.KrillionFilterMutations
import com.krillion.core.common.KrillionFormatters
import com.krillion.core.common.KrillionViewPrefsRepository
import com.krillion.core.common.shizuku.KrillionShizukuBridge
import com.krillion.core.designsystem.R as DesignR
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.core.designsystem.components.KrillionAppScaffold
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CleanerApp(
    appState: KrillionAppState,
    viewPrefsRepo: KrillionViewPrefsRepository,
    requestedFolder: String? = null,
) {
    val context = LocalContext.current
    val appResources = LocalAppResources.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val initialPrefs = remember { viewPrefsRepo.load() }
    var selectedTab by remember {
        mutableStateOf(
            if (requestedFolder != null) CleanerTab.STORAGE else when (val saved = initialPrefs.selectedTabName.orEmpty()) {
                "JUNK" -> CleanerTab.MEDIA_SWIPE
                else -> runCatching { CleanerTab.valueOf(saved) }.getOrDefault(CleanerTab.OVERVIEW)
            },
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
    var dupProgress by remember { mutableStateOf(CleanerScanCacheRepository.loadDuplicatesProgress(context)) }
    var transientSelectedPaths by remember { mutableStateOf<Set<String>>(emptySet()) }
    var deleting by remember { mutableStateOf(false) }
    var pendingConfirmDelete by remember { mutableStateOf<Set<String>?>(null) }
    var junkSheetTitle by remember { mutableStateOf<String?>(null) }
    var junkSheetItems by remember { mutableStateOf<List<JunkCandidate>>(emptyList()) }
    var previewItem by remember { mutableStateOf<CleanerFilePreviewItem?>(null) }
    var mediaRefreshNonce by remember { mutableStateOf(0) }
    val dateFmt = remember { DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm", Locale.getDefault()) }
    val shizukuState by KrillionShizukuBridge.state.collectAsStateWithLifecycle()

    fun updateDupProgress(transform: (DuplicatesProgressState) -> DuplicatesProgressState) {
        val next = transform(dupProgress)
        if (next != dupProgress) {
            dupProgress = next
            scope.launch(Dispatchers.IO) {
                CleanerScanCacheRepository.saveDuplicatesProgress(context, next)
            }
        }
    }

    fun reconcileDupProgress(result: CleanerScanResult) {
        val validHashes = result.duplicateGroups.mapTo(HashSet()) { it.hashHex }
        val validPaths = result.duplicateGroups.flatMap { it.files }.mapTo(HashSet()) { it.path }
        updateDupProgress { prev ->
            prev.copy(
                reviewedGroupHashes = prev.reviewedGroupHashes.intersect(validHashes),
                selectedPaths = prev.selectedPaths.intersect(validPaths),
            )
        }
    }

    val activeSelectedPaths = if (selectedTab == CleanerTab.DUPLICATES && junkSheetTitle == null) {
        dupProgress.selectedPaths
    } else {
        transientSelectedPaths
    }

    fun updateActiveSelection(next: Set<String>) {
        if (selectedTab == CleanerTab.DUPLICATES && junkSheetTitle == null) {
            updateDupProgress { it.copy(selectedPaths = next) }
        } else {
            transientSelectedPaths = next
        }
    }

    val dupVisibleGroups = remember(scanResult.duplicateGroups, searchQuery, dupProgress.filterMode, dupProgress.reviewedGroupHashes) {
        val q = searchQuery.trim().lowercase()
        scanResult.duplicateGroups.filter { grp ->
            val matchesQuery = q.isEmpty() || grp.files.any {
                it.name.lowercase().contains(q) || it.parentFolder.lowercase().contains(q)
            }
            if (!matchesQuery) return@filter false
            val isReviewed = grp.hashHex in dupProgress.reviewedGroupHashes
            when (dupProgress.filterMode) {
                DuplicatesFilterMode.PENDING -> !isReviewed
                DuplicatesFilterMode.REVIEWED -> isReviewed
                DuplicatesFilterMode.ALL -> true
            }
        }
    }

    LaunchedEffect(Unit) {
        KrillionShizukuBridge.init(context)
        val cached = CleanerScanCacheRepository.loadScanResult(context, pruneMissing = true)
        if (cached != null) {
            scanResult = cached
            if (cached.duplicateGroups.isNotEmpty() || cached.scannedAtMs > 0L) {
                reconcileDupProgress(cached)
            }
        }
    }

    fun copyPathText(text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText("path", text))
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(appResources.getString(R.string.msg_path_copied))
        }
    }

    fun openFileOrPreview(item: CleanerFilePreviewItem) {
        if (!item.isDirectory && CleanerFileOpener.openFileWithViewer(context, item.path, item.name)) {
            return
        }
        previewItem = item
        if (!item.isDirectory) {
            scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(appResources.getString(R.string.msg_no_viewer))
            }
        }
    }

    fun findStorageTreeSize(node: StorageTreeNode?, path: String): Long {
        if (node == null) return 0L
        if (node.path == path) return node.sizeBytes
        for (child in node.children) {
            val found = findStorageTreeSize(child, path)
            if (found > 0L) return found
        }
        return 0L
    }

    fun findPreviewItemByPath(path: String): CleanerFilePreviewItem? {
        scanResult.duplicateGroups.forEach { grp ->
            grp.files.firstOrNull { it.path == path }?.let { file ->
                return CleanerFilePreviewItem(
                    path = file.path,
                    name = file.name,
                    folder = file.parentFolder,
                    sizeBytes = file.sizeBytes,
                    lastModifiedMs = file.lastModifiedMs,
                    category = file.mimeCategory,
                    hashHex = grp.hashHex,
                )
            }
        }
        scanResult.largestFiles.firstOrNull { it.path == path }?.let { item ->
            return CleanerFilePreviewItem(
                path = item.path,
                name = item.name,
                folder = item.folder,
                sizeBytes = item.sizeBytes,
                lastModifiedMs = item.lastModifiedMs,
                category = item.category,
            )
        }
        fun walk(node: StorageTreeNode?): StorageTreeNode? {
            if (node == null) return null
            if (node.path == path) return node
            for (c in node.children) {
                walk(c)?.let { return it }
            }
            return null
        }
        walk(scanResult.storageTreeRoot)?.let { node ->
            return CleanerFilePreviewItem(
                path = node.path,
                name = node.name,
                folder = node.path.substringBeforeLast('/', ""),
                sizeBytes = node.sizeBytes,
                lastModifiedMs = 0L,
                category = node.category,
                isDirectory = node.isDirectory,
            )
        }
        return null
    }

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
        if (isScanning || deleting) return
        isScanning = true
        val minMb = minLargeMbText.toIntOrNull()?.coerceAtLeast(1) ?: 5
        val minDays = minAgeDaysText.toIntOrNull()?.coerceAtLeast(0) ?: 0
        viewPrefsRepo.putString("min_large_mb", minMb.toString())
        viewPrefsRepo.putString("min_age_days", minDays.toString())
        scope.launch {
            val fresh = CleanerScanner.runFullScan(context, minLargeFileMb = minMb, minAgeDays = minDays)
            scanResult = fresh
            CleanerScanCacheRepository.saveScanResult(context, fresh)
            reconcileDupProgress(fresh)
            transientSelectedPaths = emptySet()
            isScanning = false
        }
    }

    fun executeDelete(paths: Set<String>, filesOnly: Boolean = false) {
        if (deleting || isScanning || paths.isEmpty()) return
        val targets = paths.toSet()
        deleting = true
        pendingConfirmDelete = null
        scope.launch {
            try {
                val result = CleanerScanner.deletePaths(targets, filesOnly)
                val removed = result.deleted + result.missing
                val failed = targets.size - removed.size
                val before = scanResult
                val pruned = withContext(Dispatchers.Default) {
                    CleanerRulesEngine.pruneScanResult(before, removed, freedBytes = result.freedBytes)
                }
                scanResult = pruned
                transientSelectedPaths = transientSelectedPaths - removed
                reconcileDupProgress(pruned)
                if (removed.isNotEmpty()) mediaRefreshNonce++
                val message = appResources.getString(
                    R.string.msg_cleaned_fmt, CleanerRulesEngine.formatBytes(result.freedBytes), result.deleted.size,
                ) + if (failed > 0) "\n" + appResources.getString(R.string.delete_failed_count, failed) else ""
                scope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(message)
                }
                CleanerScanCacheRepository.saveScanResult(context, pruned)
            } finally {
                deleting = false
            }
        }
    }

    BackHandler(enabled = showSettingsScreen) { showSettingsScreen = false }
    BackHandler(enabled = !showSettingsScreen && activeSelectedPaths.isNotEmpty() && junkSheetTitle == null) {
        updateActiveSelection(emptySet())
    }
    com.krillion.core.designsystem.components.KrillionTabBackStackHandler(
        currentTab = selectedTab,
        onNavigateToTab = {
            transientSelectedPaths = emptySet()
            selectedTab = it
        },
        enabled = !showSettingsScreen,
    )

    val tabTitle = when (selectedTab) {
        CleanerTab.OVERVIEW -> appString(R.string.tab_overview)
        CleanerTab.MEDIA_SWIPE -> appString(R.string.tab_media_swipe)
        CleanerTab.DUPLICATES -> appString(R.string.tab_duplicates)
        CleanerTab.STORAGE -> appString(R.string.tab_storage)
    }

    val navTabs = listOf(
        CleanerTab.OVERVIEW to KrillionNavItem(appString(R.string.tab_overview), Icons.Outlined.CleaningServices, Icons.Rounded.CleaningServices),
        CleanerTab.MEDIA_SWIPE to KrillionNavItem(appString(R.string.tab_media_swipe), Icons.Outlined.Swipe, Icons.Rounded.Swipe),
        CleanerTab.DUPLICATES to KrillionNavItem(appString(R.string.tab_duplicates), Icons.Outlined.FileCopy, Icons.Rounded.FileCopy),
        CleanerTab.STORAGE to KrillionNavItem(appString(R.string.tab_storage), Icons.Outlined.PieChart, Icons.Rounded.PieChart),
    )
    KrillionAppScaffold(
        showNavigation = !showSettingsScreen,
        items = navTabs.map { it.second },
        selectedIndex = navTabs.indexOfFirst { it.first == selectedTab }.coerceAtLeast(0),
        onSelect = { idx ->
            transientSelectedPaths = emptySet()
            selectedTab = navTabs[idx].first
            viewPrefsRepo.saveTab(selectedTab.name)
        },
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            KrillionTopAppBar(
                title = tabTitle,
                showSettingsScreen = showSettingsScreen,
                themeTransitionState = appState.themeTransitionState,
                onOpenSettings = { showSettingsScreen = true },
                onBackFromSettings = { showSettingsScreen = false },
                onOpenGridSort = if (selectedTab == CleanerTab.STORAGE) {
                    { showGridSortDialog = true }
                } else {
                    null
                },
                actions = {
                    IconButton(
                        onClick = {
                            if (selectedTab == CleanerTab.MEDIA_SWIPE) {
                                mediaRefreshNonce++
                            } else {
                                runScan()
                            }
                        },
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
                if (!hasStorageAccess && selectedTab != CleanerTab.MEDIA_SWIPE) {
                    KrillionPermissionCard(
                        title = appString(R.string.perm_storage_title),
                        subtitle = appString(R.string.perm_storage_sub),
                        buttonLabel = appString(R.string.btn_grant_storage),
                        onRequestPermission = ::requestAllFiles,
                    )
                }

                KrillionSkeletonHandoff(
                    isLoading = isScanning || deleting,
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
                                            if (scanResult.scannedAtMs > 0L) {
                                                Text(
                                                    text = appResources.getString(
                                                        R.string.label_last_scan_fmt,
                                                        KrillionFormatters.formatShortDateTime(scanResult.scannedAtMs),
                                                    ),
                                                    style = MaterialTheme.typography.labelSmall,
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
                                        onClick = {
                                            junkSheetTitle = appResources.getString(R.string.card_corpse_title)
                                            junkSheetItems = scanResult.corpses
                                            transientSelectedPaths = emptySet()
                                        },
                                    )
                                }
                                item {
                                    CleanerModuleCard(
                                        title = appString(R.string.card_system_title),
                                        subtitle = appString(R.string.card_system_sub),
                                        sizeText = CleanerRulesEngine.formatBytes(scanResult.systemJunk.sumOf { it.sizeBytes }),
                                        countText = appResources.getString(R.string.label_items_found, scanResult.systemJunk.size),
                                        onClick = {
                                            junkSheetTitle = appResources.getString(R.string.card_system_title)
                                            junkSheetItems = scanResult.systemJunk
                                            transientSelectedPaths = emptySet()
                                        },
                                    )
                                }
                                item {
                                    CleanerModuleCard(
                                        title = appString(R.string.card_cache_title),
                                        subtitle = appString(R.string.card_cache_sub),
                                        sizeText = CleanerRulesEngine.formatBytes(scanResult.appCaches.sumOf { it.sizeBytes }),
                                        countText = appResources.getString(R.string.label_items_found, scanResult.appCaches.size),
                                        onClick = {
                                            junkSheetTitle = appResources.getString(R.string.card_cache_title)
                                            junkSheetItems = scanResult.appCaches
                                            transientSelectedPaths = emptySet()
                                        },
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

                        CleanerTab.MEDIA_SWIPE -> {
                            MediaSwipeScreen(
                                refreshNonce = mediaRefreshNonce,
                                onShowMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                                modifier = Modifier.fillMaxSize(),
                            )
                        }

                        CleanerTab.DUPLICATES -> {
                            Column(modifier = Modifier.fillMaxSize()) {
                            val groups = dupVisibleGroups
                            val totalGroupsCount = scanResult.duplicateGroups.size
                            val reviewedGroupsCount = scanResult.duplicateGroups.count { it.hashHex in dupProgress.reviewedGroupHashes }
                            val totalCopies = remember(groups) { groups.sumOf { it.files.size } }
                            val totalReclaimable = remember(groups) { groups.sumOf { it.reclaimableBytes } }
                            val dupListState = rememberLazyListState(
                                initialFirstVisibleItemIndex = dupProgress.firstVisibleIndex,
                            )
                            LaunchedEffect(dupListState) {
                                snapshotFlow { dupListState.firstVisibleItemIndex }
                                    .distinctUntilChanged()
                                    .collect { idx ->
                                        updateDupProgress { it.copy(firstVisibleIndex = idx) }
                                    }
                            }
                            KrillionActiveSearchChip(query = searchQuery, onOpenSearch = { showSearchDialog = true }, onClear = { searchQuery = "" })
                            if (totalGroupsCount > 0) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = appResources.getString(R.string.dup_progress_fmt, reviewedGroupsCount, totalGroupsCount),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                        if (reviewedGroupsCount > 0) {
                                            IconButton(
                                                onClick = {
                                                    updateDupProgress { it.copy(reviewedGroupHashes = emptySet()) }
                                                },
                                                modifier = Modifier.size(32.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Refresh,
                                                    contentDescription = appString(R.string.dup_reset_progress),
                                                    modifier = Modifier.size(18.dp),
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }
                                    LinearProgressIndicator(
                                        progress = { (reviewedGroupsCount.toFloat() / totalGroupsCount.toFloat()).coerceIn(0f, 1f) },
                                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        FilterChip(
                                            selected = dupProgress.filterMode == DuplicatesFilterMode.PENDING,
                                            onClick = { updateDupProgress { it.copy(filterMode = DuplicatesFilterMode.PENDING) } },
                                            label = { Text(appString(R.string.dup_filter_pending)) },
                                        )
                                        FilterChip(
                                            selected = dupProgress.filterMode == DuplicatesFilterMode.ALL,
                                            onClick = { updateDupProgress { it.copy(filterMode = DuplicatesFilterMode.ALL) } },
                                            label = { Text(appString(R.string.dup_filter_all)) },
                                        )
                                        FilterChip(
                                            selected = dupProgress.filterMode == DuplicatesFilterMode.REVIEWED,
                                            onClick = { updateDupProgress { it.copy(filterMode = DuplicatesFilterMode.REVIEWED) } },
                                            label = { Text(appString(R.string.dup_filter_reviewed)) },
                                        )
                                    }
                                }
                            }
                            if (groups.isEmpty()) {
                                val allReviewed = totalGroupsCount > 0 &&
                                    dupProgress.filterMode == DuplicatesFilterMode.PENDING &&
                                    reviewedGroupsCount >= totalGroupsCount &&
                                    searchQuery.isBlank()
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    KrillionEmptyState(
                                        icon = if (allReviewed) Icons.Outlined.CheckCircle else Icons.Outlined.FileCopy,
                                        title = appString(if (allReviewed) R.string.dup_all_reviewed_title else R.string.empty_dup_title),
                                        subtitle = appString(if (allReviewed) R.string.dup_all_reviewed_sub else R.string.empty_dup_sub),
                                    )
                                }
                            } else {
                                LazyColumn(
                                    state = dupListState,
                                    contentPadding = com.krillion.core.designsystem.components.krillionListPaddingWithDock(KrillionTokens.ListPaddingWithFab),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    item(key = "dup_summary") {
                                        KrillionBundledCard(contentPadding = PaddingValues(14.dp)) {
                                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = appResources.getString(R.string.dup_summary_fmt, groups.size, totalCopies),
                                                            style = MaterialTheme.typography.titleSmall,
                                                            fontWeight = FontWeight.Bold,
                                                        )
                                                        Text(
                                                            text = appString(R.string.dup_hint_hold_select),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        )
                                                    }
                                                    Text(
                                                        text = CleanerRulesEngine.formatBytes(totalReclaimable),
                                                        style = MaterialTheme.typography.titleMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.primary,
                                                    )
                                                }
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                ) {
                                                    OutlinedButton(
                                                        onClick = { updateActiveSelection(CleanerRulesEngine.selectDuplicatesKeepingNewest(groups)) },
                                                        modifier = Modifier.weight(1f),
                                                    ) { Text(appString(R.string.btn_keep_newest), maxLines = 1) }
                                                    OutlinedButton(
                                                        onClick = { updateActiveSelection(CleanerRulesEngine.selectDuplicatesKeepingOldest(groups)) },
                                                        modifier = Modifier.weight(1f),
                                                    ) { Text(appString(R.string.btn_keep_oldest), maxLines = 1) }
                                                }
                                            }
                                        }
                                    }

                                    items(groups, key = { it.hashHex }) { grp ->
                                        val isGroupReviewed = grp.hashHex in dupProgress.reviewedGroupHashes
                                        val sortedFiles = remember(grp.files) { grp.files.sortedByDescending { it.lastModifiedMs } }
                                        val newestMs = sortedFiles.firstOrNull()?.lastModifiedMs ?: 0L
                                        val oldestMs = sortedFiles.lastOrNull()?.lastModifiedMs ?: 0L
                                        val hasDistinctDates = newestMs > oldestMs
                                        val cover = sortedFiles.first()

                                        Surface(
                                            shape = RoundedCornerShape(18.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                                            border = BorderStroke(
                                                1.dp,
                                                if (isGroupReviewed) {
                                                    androidx.compose.ui.graphics.Color(0xFF10B981).copy(alpha = 0.55f)
                                                } else {
                                                    MaterialTheme.colorScheme.outlineVariant
                                                },
                                            ),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                // Group header with prominent thumbnail
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                ) {
                                                    CleanerFileThumbnail(
                                                        path = cover.path,
                                                        fileName = cover.name,
                                                        category = cover.mimeCategory,
                                                        lastModifiedMs = cover.lastModifiedMs,
                                                        size = 56.dp,
                                                        modifier = Modifier.clickable {
                                                            openFileOrPreview(
                                                                CleanerFilePreviewItem(
                                                                    path = cover.path,
                                                                    name = cover.name,
                                                                    folder = cover.parentFolder,
                                                                    sizeBytes = cover.sizeBytes,
                                                                    lastModifiedMs = cover.lastModifiedMs,
                                                                    category = cover.mimeCategory,
                                                                    hashHex = grp.hashHex,
                                                                ),
                                                            )
                                                        },
                                                    )
                                                    Column(
                                                        modifier = Modifier.weight(1f),
                                                        verticalArrangement = Arrangement.spacedBy(3.dp),
                                                    ) {
                                                        Text(
                                                            text = cover.name,
                                                            style = MaterialTheme.typography.titleSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                        Text(
                                                            text = "${appResources.getString(R.string.dup_copies_fmt, grp.files.size)} • ${CleanerRulesEngine.formatBytes(grp.sizeBytes)}",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        )
                                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                            KrillionBadge(text = cover.mimeCategory, highlighted = true)
                                                            KrillionBadge(
                                                                text = appResources.getString(R.string.dup_save_fmt, CleanerRulesEngine.formatBytes(grp.reclaimableBytes)),
                                                                accentColor = androidx.compose.ui.graphics.Color(0xFF10B981),
                                                                showDot = true,
                                                            )
                                                        }
                                                    }
                                                    IconButton(
                                                        onClick = {
                                                            val grpPaths = grp.files.mapTo(HashSet()) { it.path }
                                                            updateDupProgress { prev ->
                                                                if (isGroupReviewed) {
                                                                    prev.copy(reviewedGroupHashes = prev.reviewedGroupHashes - grp.hashHex)
                                                                } else {
                                                                    prev.copy(
                                                                        reviewedGroupHashes = prev.reviewedGroupHashes + grp.hashHex,
                                                                        selectedPaths = prev.selectedPaths - grpPaths,
                                                                    )
                                                                }
                                                            }
                                                        },
                                                    ) {
                                                        Icon(
                                                            imageVector = if (isGroupReviewed) Icons.Outlined.CheckCircle else Icons.Outlined.CheckCircleOutline,
                                                            contentDescription = appString(if (isGroupReviewed) R.string.dup_unmark_reviewed else R.string.dup_mark_reviewed),
                                                            tint = if (isGroupReviewed) {
                                                                androidx.compose.ui.graphics.Color(0xFF10B981)
                                                            } else {
                                                                MaterialTheme.colorScheme.onSurfaceVariant
                                                            },
                                                        )
                                                    }
                                                }

                                                // Copy rows with thumbnails and hold-to-select
                                                var limit by rememberSaveable(grp.hashHex) { mutableStateOf(12) }
                                                if (sortedFiles.size > limit) {
                                                    androidx.compose.material3.TextButton(onClick = { limit += 12 }) {
                                                        Text(appString(R.string.show_more_copies, sortedFiles.size - limit))
                                                    }
                                                }
                                                sortedFiles.take(limit).forEachIndexed { idx, file ->
                                                    val checked = file.path in dupProgress.selectedPaths
                                                    val isNewest = hasDistinctDates && idx == 0
                                                    val dateStr = remember(file.lastModifiedMs) {
                                                        if (file.lastModifiedMs > 0L) {
                                                            Instant.ofEpochMilli(file.lastModifiedMs)
                                                                .atZone(ZoneId.systemDefault())
                                                                .format(dateFmt)
                                                        } else {
                                                            ""
                                                        }
                                                    }
                                                    Surface(
                                                        shape = RoundedCornerShape(12.dp),
                                                        color = if (checked) {
                                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
                                                        } else {
                                                            MaterialTheme.colorScheme.surfaceContainer
                                                        },
                                                        border = BorderStroke(
                                                            width = if (checked) 1.5.dp else 1.dp,
                                                            color = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                                                        ),
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .combinedClickable(
                                                                onClick = {
                                                                    if (dupProgress.selectedPaths.isNotEmpty()) {
                                                                        val next = if (checked) dupProgress.selectedPaths - file.path else dupProgress.selectedPaths + file.path
                                                                        updateActiveSelection(next)
                                                                    } else {
                                                                        openFileOrPreview(
                                                                            CleanerFilePreviewItem(
                                                                                path = file.path,
                                                                                name = file.name,
                                                                                folder = file.parentFolder,
                                                                                sizeBytes = file.sizeBytes,
                                                                                lastModifiedMs = file.lastModifiedMs,
                                                                                category = file.mimeCategory,
                                                                                hashHex = grp.hashHex,
                                                                            ),
                                                                        )
                                                                    }
                                                                },
                                                                onLongClick = {
                                                                    val next = if (checked) dupProgress.selectedPaths - file.path else dupProgress.selectedPaths + file.path
                                                                    updateActiveSelection(next)
                                                                },
                                                            ),
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                        ) {
                                                            CleanerFileThumbnail(
                                                                path = file.path,
                                                                fileName = file.name,
                                                                category = file.mimeCategory,
                                                                lastModifiedMs = file.lastModifiedMs,
                                                                size = 44.dp,
                                                                selected = checked,
                                                            )
                                                            Column(modifier = Modifier.weight(1f)) {
                                                                Row(
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                                ) {
                                                                    Text(
                                                                        text = file.name,
                                                                        maxLines = 1,
                                                                        overflow = TextOverflow.Ellipsis,
                                                                        style = MaterialTheme.typography.bodyMedium,
                                                                        fontWeight = FontWeight.Medium,
                                                                        modifier = Modifier.weight(1f, fill = false),
                                                                    )
                                                                    if (isNewest) {
                                                                        KrillionBadge(
                                                                            text = appString(R.string.dup_badge_newest),
                                                                            accentColor = androidx.compose.ui.graphics.Color(0xFF10B981),
                                                                        )
                                                                    }
                                                                }
                                                                Text(
                                                                    text = file.parentFolder,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis,
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                )
                                                                if (dateStr.isNotEmpty()) {
                                                                    Text(
                                                                        text = dateStr,
                                                                        maxLines = 1,
                                                                        style = MaterialTheme.typography.labelSmall,
                                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                                val treeRoot = scanResult.storageTreeRoot?.let { root ->
                                    root.children.firstOrNull { it.name == requestedFolder && it.isDirectory && it.children.isNotEmpty() } ?: root
                                }
                                if (treeRoot != null && treeRoot.sizeBytes > 0L) {
                                    item(key = "wiztree_map") {
                                        com.krillion.cleaner.ui.WizTreeStorageMap(
                                            root = treeRoot,
                                            selectedPaths = transientSelectedPaths,
                                            onToggleSelect = { path ->
                                                transientSelectedPaths = if (path in transientSelectedPaths) transientSelectedPaths - path else transientSelectedPaths + path
                                            },
                                            onInspectNode = { node ->
                                                openFileOrPreview(
                                                    CleanerFilePreviewItem(
                                                        path = node.path,
                                                        name = node.name,
                                                        folder = node.path.substringBeforeLast('/', ""),
                                                        sizeBytes = node.sizeBytes,
                                                        lastModifiedMs = 0L,
                                                        category = node.category,
                                                        isDirectory = node.isDirectory,
                                                    ),
                                                )
                                            },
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
                                        val isSelected = item.path in transientSelectedPaths
                                        val dateStr = remember(item.lastModifiedMs) {
                                            if (item.lastModifiedMs > 0L) {
                                                Instant.ofEpochMilli(item.lastModifiedMs)
                                                    .atZone(ZoneId.systemDefault())
                                                    .format(dateFmt)
                                            } else {
                                                ""
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                                            } else {
                                                MaterialTheme.colorScheme.surfaceContainerLow
                                            },
                                            border = BorderStroke(
                                                width = if (isSelected) 1.5.dp else 1.dp,
                                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp)
                                                .combinedClickable(
                                                    onClick = {
                                                        if (transientSelectedPaths.isNotEmpty()) {
                                                            transientSelectedPaths = if (isSelected) transientSelectedPaths - item.path else transientSelectedPaths + item.path
                                                        } else {
                                                            openFileOrPreview(
                                                                CleanerFilePreviewItem(
                                                                    path = item.path,
                                                                    name = item.name,
                                                                    folder = item.folder,
                                                                    sizeBytes = item.sizeBytes,
                                                                    lastModifiedMs = item.lastModifiedMs,
                                                                    category = item.category,
                                                                ),
                                                            )
                                                        }
                                                    },
                                                    onLongClick = {
                                                        transientSelectedPaths = if (isSelected) transientSelectedPaths - item.path else transientSelectedPaths + item.path
                                                    },
                                                ),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            ) {
                                                CleanerFileThumbnail(
                                                    path = item.path,
                                                    fileName = item.name,
                                                    category = item.category,
                                                    lastModifiedMs = item.lastModifiedMs,
                                                    size = 46.dp,
                                                    selected = isSelected,
                                                )
                                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Text(item.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    ) {
                                                        KrillionBadge(text = item.category, highlighted = true)
                                                        if (dateStr.isNotEmpty()) {
                                                            Text(dateStr, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                        }
                                                    }
                                                    Text(
                                                        item.folder,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                                Text(
                                                    CleanerRulesEngine.formatBytes(item.sizeBytes),
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary,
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
            }
                val isSelectionTab = selectedTab == CleanerTab.DUPLICATES || selectedTab == CleanerTab.STORAGE
                if (isSelectionTab) {
                    val railActions = buildList {
                        add(
                            CleanerRailAction(
                                icon = Icons.Outlined.SelectAll,
                                label = appString(R.string.rail_all),
                                onClick = {
                                    val allPaths = if (selectedTab == CleanerTab.DUPLICATES) {
                                        dupVisibleGroups.flatMap { it.files }.mapTo(HashSet()) { it.path }
                                    } else {
                                        scanResult.largestFiles.mapTo(HashSet()) { it.path }
                                    }
                                    val next = if (allPaths.isNotEmpty() && allPaths.all { it in activeSelectedPaths }) {
                                        emptySet()
                                    } else {
                                        allPaths
                                    }
                                    updateActiveSelection(next)
                                },
                            ),
                        )
                        if (selectedTab == CleanerTab.DUPLICATES) {
                            add(
                                CleanerRailAction(
                                    icon = Icons.Outlined.Schedule,
                                    label = appString(R.string.rail_newest),
                                    onClick = {
                                        updateActiveSelection(CleanerRulesEngine.selectDuplicatesKeepingNewest(dupVisibleGroups))
                                    },
                                ),
                            )
                            add(
                                CleanerRailAction(
                                    icon = Icons.Outlined.History,
                                    label = appString(R.string.rail_oldest),
                                    onClick = {
                                        updateActiveSelection(CleanerRulesEngine.selectDuplicatesKeepingOldest(dupVisibleGroups))
                                    },
                                ),
                            )
                        }
                        if (activeSelectedPaths.size == 1) {
                            val singlePath = activeSelectedPaths.first()
                            val singleItem = findPreviewItemByPath(singlePath)
                            if (singleItem != null && !singleItem.isDirectory) {
                                add(
                                    CleanerRailAction(
                                        icon = Icons.AutoMirrored.Outlined.OpenInNew,
                                        label = appString(R.string.rail_open),
                                        onClick = { openFileOrPreview(singleItem) },
                                    ),
                                )
                            }
                            add(
                                CleanerRailAction(
                                    icon = Icons.Outlined.Info,
                                    label = appString(R.string.rail_info),
                                    onClick = { previewItem = singleItem },
                                ),
                            )
                        }
                        add(
                            CleanerRailAction(
                                icon = Icons.Outlined.ContentCopy,
                                label = appString(R.string.rail_copy),
                                onClick = { copyPathText(activeSelectedPaths.joinToString("\n")) },
                            ),
                        )
                    }
                    CleanerFloatingSelectionRail(
                        selectedPaths = activeSelectedPaths,
                        canDelete = !deleting && !isScanning,
                        actions = railActions,
                        onClearSelection = { updateActiveSelection(emptySet()) },
                        onDeleteSelected = { executeDelete(activeSelectedPaths, filesOnly = selectedTab == CleanerTab.DUPLICATES) },
                    )
                }
                if (isSelectionTab && activeSelectedPaths.isEmpty()) {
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
        val knownSizes = buildMap<String, Long> {
            scanResult.allJunk.forEach { put(it.path, it.sizeBytes) }
            scanResult.duplicateGroups.flatMap { it.files }.forEach { put(it.path, it.sizeBytes) }
            scanResult.largestFiles.forEach { put(it.path, it.sizeBytes) }
        }
        val total = targets.sumOf { path ->
            knownSizes[path] ?: findStorageTreeSize(scanResult.storageTreeRoot, path)
        }
        KrillionConfirmDialog(
            title = appString(R.string.confirm_clean_title),
            message = appResources.getString(
                R.string.confirm_clean_msg,
                targets.size,
                CleanerRulesEngine.formatBytes(total),
            ),
            confirmLabel = appString(R.string.swiper_delete),
            onConfirm = { executeDelete(targets) },
            onDismiss = { pendingConfirmDelete = null },
        )
    }

    val activeJunkTitle = junkSheetTitle
    if (activeJunkTitle != null) {
        val selectedBytes = junkSheetItems.filter { it.path in transientSelectedPaths }.sumOf { it.sizeBytes }
        AlertDialog(
            onDismissRequest = { junkSheetTitle = null },
            title = { Text(activeJunkTitle) },
            text = {
                if (junkSheetItems.isEmpty()) {
                    Text(appString(R.string.empty_clean_title))
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                val all = junkSheetItems.mapTo(HashSet()) { it.path }
                                transientSelectedPaths = if (all.all { it in transientSelectedPaths }) transientSelectedPaths - all else transientSelectedPaths + all
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(appString(if (junkSheetItems.all { it.path in transientSelectedPaths }) R.string.btn_clear_selection else R.string.btn_select_all))
                        }
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth().height(260.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            items(junkSheetItems, key = { it.path }) { item ->
                                val checked = item.path in transientSelectedPaths
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            transientSelectedPaths = if (checked) transientSelectedPaths - item.path else transientSelectedPaths + item.path
                                        }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Checkbox(checked = checked, onCheckedChange = null)
                                    Spacer(Modifier.width(6.dp))
                                    CleanerFileThumbnail(
                                        path = item.path,
                                        fileName = item.name,
                                        category = CleanerRulesEngine.classifyCategory(item.name),
                                        lastModifiedMs = item.lastModifiedMs,
                                        isDirectory = item.isDirectory,
                                        size = 38.dp,
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(item.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    Text(CleanerRulesEngine.formatBytes(item.sizeBytes), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                    if (!item.isDirectory) {
                                        IconButton(
                                            onClick = {
                                                openFileOrPreview(
                                                    CleanerFilePreviewItem(
                                                        path = item.path,
                                                        name = item.name,
                                                        folder = item.detail,
                                                        sizeBytes = item.sizeBytes,
                                                        lastModifiedMs = item.lastModifiedMs,
                                                        category = CleanerRulesEngine.classifyCategory(item.name),
                                                        isDirectory = false,
                                                    ),
                                                )
                                            },
                                            modifier = Modifier.size(34.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                                contentDescription = appString(R.string.btn_open_file),
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (junkSheetItems.isNotEmpty()) {
                    Button(
                        enabled = transientSelectedPaths.isNotEmpty(),
                        onClick = {
                            val targets = transientSelectedPaths.intersect(junkSheetItems.mapTo(HashSet()) { it.path })
                            junkSheetTitle = null
                            if (targets.isNotEmpty()) pendingConfirmDelete = targets
                        },
                    ) {
                        Text(appResources.getString(R.string.btn_clean_selected, CleanerRulesEngine.formatBytes(selectedBytes)))
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { junkSheetTitle = null }) {
                    Text(appString(DesignR.string.krillion_btn_close))
                }
            },
        )
    }

    val activePreview = previewItem
    if (activePreview != null) {
        val isSel = activePreview.path in activeSelectedPaths
        CleanerFilePreviewDialog(
            item = activePreview,
            isSelected = isSel,
            onDismiss = { previewItem = null },
            onOpenFile = { openFileOrPreview(activePreview) },
            onToggleSelect = {
                updateActiveSelection(if (isSel) activeSelectedPaths - activePreview.path else activeSelectedPaths + activePreview.path)
            },
            onCopyPath = { copyPathText(activePreview.path) },
            onDelete = {
                previewItem = null
                pendingConfirmDelete = setOf(activePreview.path)
            },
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
