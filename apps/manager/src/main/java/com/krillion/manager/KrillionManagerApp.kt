package com.krillion.manager

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.InstallMobile
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.krillion.core.common.KrillionFilterItem
import com.krillion.core.common.KrillionViewPrefsRepository
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.core.designsystem.components.KrillionActiveSearchChip
import com.krillion.core.designsystem.components.KrillionConfirmDialog
import com.krillion.core.designsystem.components.KrillionEditableFilterBar
import com.krillion.core.designsystem.components.KrillionEmptyState
import com.krillion.core.designsystem.components.KrillionFloatingSearchFab
import com.krillion.core.designsystem.components.KrillionGridSortConfig
import com.krillion.core.designsystem.components.KrillionGridSortDialog
import com.krillion.core.designsystem.components.KrillionLoadingSpinner
import com.krillion.core.designsystem.components.KrillionPreferenceRow
import com.krillion.core.designsystem.components.KrillionSearchDialog
import com.krillion.core.designsystem.components.KrillionSectionHeader
import com.krillion.core.designsystem.components.KrillionSettingsScreen
import com.krillion.core.designsystem.components.KrillionSortOption
import com.krillion.core.designsystem.components.KrillionTopAppBar
import com.krillion.core.designsystem.locale.LocalAppResources
import com.krillion.core.designsystem.locale.appString
import com.krillion.core.designsystem.theme.LocalKrillionIsDark
import com.krillion.manager.data.ApkBackupEntry
import com.krillion.manager.data.AppBackupManager
import com.krillion.manager.data.AppUpdateStatus
import com.krillion.manager.model.BackupRetentionEngine
import com.krillion.manager.data.GitHubRelease
import com.krillion.manager.data.InstalledAppInfo
import com.krillion.manager.data.InstalledAppsInspector
import com.krillion.manager.data.InternalApkInstaller
import com.krillion.manager.data.ManagerFilterEngine
import com.krillion.manager.data.MatchedAppRelease
import com.krillion.manager.data.ReleaseUpdateMatcher
import com.krillion.manager.data.UpdateScheduler
import com.krillion.manager.data.UpdateCheckResult
import com.krillion.manager.data.UpdateError
import com.krillion.manager.model.KrillionAppCatalog
import com.krillion.manager.model.KrillionAppSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.DateFormat
import java.util.Date

enum class ManagerTab(
    @param:StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    APPS(
        labelRes = R.string.tab_apps,
        selectedIcon = Icons.Rounded.Apps,
        unselectedIcon = Icons.Outlined.Apps,
    ),
    UPDATES(
        labelRes = R.string.tab_updates,
        selectedIcon = Icons.Rounded.SystemUpdate,
        unselectedIcon = Icons.Outlined.SystemUpdate,
    ),
    BACKUPS(
        labelRes = R.string.tab_backups,
        selectedIcon = Icons.Rounded.Backup,
        unselectedIcon = Icons.Outlined.Backup,
    ),
}

/**
 * Interface principal do Krillion Manager reunindo catálogo, instalador de releases e manutenção de APKs.
 */
@Composable
fun KrillionManagerApp(
    appState: KrillionAppState,
    githubRepo: String,
    selectedTab: ManagerTab,
    onSelectTab: (ManagerTab) -> Unit,
    catalogFilters: List<KrillionFilterItem>,
    selectedFilterId: String?,
    onSelectFilter: (String?) -> Unit,
    onCreateFilter: (String, String) -> Unit,
    onUpdateFilter: (String, String, String) -> Unit,
    onDeleteFilter: (String) -> Unit,
    onMoveFilter: (String, Int) -> Unit,
    onResetFilters: () -> Unit,
    selectedAppId: String?,
    onSelectAppId: (String?) -> Unit,
    showSettingsScreen: Boolean,
    onShowSettingsScreen: (Boolean) -> Unit,
    showRepoDialog: Boolean,
    onShowRepoDialog: (Boolean) -> Unit,
    installedMap: Map<String, InstalledAppInfo>,
    matchedUpdates: Map<String, MatchedAppRelease>,
    updateResult: UpdateCheckResult,
    backups: List<ApkBackupEntry>,
    cacheSizeBytes: Long,
    autoDeleteApkAfterInstall: Boolean,
    canInstallPackages: Boolean,
    downloadingUrl: String?,
    downloadProgress: Float,
    onRefreshAll: () -> Unit,
    onCheckUpdates: () -> Unit,
    onSaveGithubRepo: (String) -> Unit,
    onDownloadAndInstall: (url: String, fileName: String, onFeedback: (launched: Boolean, sha256: String?, error: String?) -> Unit) -> Unit,
    onBackupApp: (KrillionAppSpec, (success: Boolean, fileName: String?) -> Unit) -> Unit,
    onBackupAllInstalled: ((count: Int) -> Unit) -> Unit,
    onInstallLocalApkFile: (File, (Boolean) -> Unit) -> Unit,
    onSetAutoDeleteApk: (Boolean) -> Unit,
    onDeleteBackup: (ApkBackupEntry) -> Unit,
    onClearCache: ((Long) -> Unit) -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val appResources = LocalAppResources.current

    var pendingDeleteBackup by remember { mutableStateOf<ApkBackupEntry?>(null) }
    var pendingExportBackup by remember { mutableStateOf<ApkBackupEntry?>(null) }
    val viewPrefsRepo = remember { KrillionViewPrefsRepository(context, "manager") }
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
    val availableUpdateCount = remember(matchedUpdates) {
        matchedUpdates.values.count { it.status == AppUpdateStatus.UPDATE_AVAILABLE }
    }

    fun showMessage(message: String) {
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    val pickLocalApkLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        coroutineScope.launch {
            val copied = AppBackupManager.copyApkFromUriToCache(context, uri)
            copied.onSuccess { file ->
                onInstallLocalApkFile(file) { launched ->
                    showMessage(
                        appResources.getString(
                            if (launched) R.string.msg_installer_launched else R.string.msg_installer_failed,
                        ),
                    )
                }
            }.onFailure { err ->
                showMessage(appResources.getString(R.string.msg_download_failed, err.localizedMessage ?: ""))
            }
        }
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/vnd.android.package-archive"),
    ) { uri ->
        val entry = pendingExportBackup ?: return@rememberLauncherForActivityResult
        pendingExportBackup = null
        if (uri == null) return@rememberLauncherForActivityResult
        coroutineScope.launch {
            val ok = AppBackupManager.exportFileToUri(context, entry.file, uri)
            showMessage(
                appResources.getString(
                    if (ok) R.string.msg_backup_created else R.string.msg_backup_failed,
                    entry.file.name,
                ),
            )
        }
    }

    fun triggerReleaseInstall(url: String, fileName: String) {
        onDownloadAndInstall(url, fileName) { launched, sha256, error ->
            when {
                error != null -> showMessage(appResources.getString(R.string.msg_download_failed, error))
                launched && sha256 != null -> showMessage(
                    appResources.getString(R.string.msg_sha256_verified, sha256.take(12)),
                )
                !launched -> showMessage(appResources.getString(R.string.msg_installer_failed))
            }
        }
    }

    val selectedApp = remember(selectedAppId) {
        KrillionAppCatalog.allApps.find { it.id == selectedAppId }
    }

    BackHandler(enabled = showSettingsScreen) {
        onShowSettingsScreen(false)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            KrillionTopAppBar(
                title = appString(selectedTab.labelRes),
                showSettingsScreen = showSettingsScreen,
                themeTransitionState = appState.themeTransitionState,
                onOpenSettings = { onShowSettingsScreen(true) },
                onBackFromSettings = { onShowSettingsScreen(false) },
                onOpenGridSort = if (selectedTab == ManagerTab.APPS) {
                    { showGridSortDialog = true }
                } else {
                    null
                },
                actions = {
                    IconButton(
                        onClick = {
                            onRefreshAll()
                            showMessage(appResources.getString(R.string.msg_apps_refreshed))
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = appString(R.string.cd_refresh_apps),
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                },
            )
        },
        bottomBar = {
            if (!showSettingsScreen) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    ManagerTab.entries.forEach { tab ->
                        val selected = tab == selectedTab
                        val tabLabel = appString(tab.labelRes)
                        NavigationBarItem(
                            selected = selected,
                            onClick = { onSelectTab(tab) },
                            icon = {
                                if (tab == ManagerTab.UPDATES && availableUpdateCount > 0) {
                                    BadgedBox(
                                        badge = {
                                            Badge {
                                                Text(availableUpdateCount.toString())
                                            }
                                        },
                                    ) {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tabLabel,
                                        )
                                    }
                                } else {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tabLabel,
                                    )
                                }
                            },
                            label = { Text(tabLabel) },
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
                extraSections = {
                    KrillionSectionHeader(title = appString(R.string.section_updates))
                    KrillionPreferenceRow(
                        title = appString(R.string.pref_github_repo_title),
                        subtitle = githubRepo.ifBlank { appString(R.string.pref_github_repo_unset) },
                        icon = Icons.Outlined.SystemUpdate,
                        onClick = { onShowRepoDialog(true) },
                    )
                    var bgUpdatesEnabled by remember { mutableStateOf(UpdateScheduler.isScheduled(context)) }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(appString(R.string.pref_bg_updates_title), style = MaterialTheme.typography.bodyLarge)
                            Text(
                                appString(R.string.pref_bg_updates_sub),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = bgUpdatesEnabled,
                            onCheckedChange = { enable ->
                                if (enable) {
                                    bgUpdatesEnabled = UpdateScheduler.schedulePeriodicCheck(context, intervalHours = 24)
                                } else {
                                    UpdateScheduler.cancelPeriodicCheck(context)
                                    bgUpdatesEnabled = false
                                }
                            },
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(appString(R.string.pref_auto_delete_apk_title), style = MaterialTheme.typography.bodyLarge)
                            Text(
                                appString(R.string.pref_auto_delete_apk_sub),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = autoDeleteApkAfterInstall,
                            onCheckedChange = onSetAutoDeleteApk,
                        )
                    }
                    if (cacheSizeBytes > 0L) {
                        OutlinedButton(
                            onClick = {
                                onClearCache { cleared ->
                                    showMessage(
                                        appResources.getString(
                                            R.string.msg_cache_cleared,
                                            ReleaseUpdateMatcher.formatSize(cleared),
                                        ),
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            Icon(Icons.Outlined.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = appString(
                                    R.string.btn_clear_downloaded_apks_fmt,
                                    ReleaseUpdateMatcher.formatSize(cacheSizeBytes),
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            coroutineScope.launch {
                                val backups = AppBackupManager.listBackups(context)
                                val toPrune = BackupRetentionEngine.selectBackupsToPrune(backups, keepPerApp = 2)
                                var removed = 0
                                toPrune.forEach { if (AppBackupManager.deleteBackup(it.file)) removed++ }
                                showMessage(appResources.getString(R.string.msg_backups_pruned_fmt, removed))
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                    ) {
                        Text(appString(R.string.btn_prune_backups))
                    }
                },
            )
        } else {
            when (selectedTab) {
                ManagerTab.APPS -> AppsCatalogScreen(
                    installedMap = installedMap,
                    matchedUpdates = matchedUpdates,
                    downloadingUrl = downloadingUrl,
                    downloadProgress = downloadProgress,
                    gridSort = gridSort,
                    filters = catalogFilters,
                    selectedFilterId = selectedFilterId,
                    onSelectFilter = onSelectFilter,
                    onCreateFilter = onCreateFilter,
                    onUpdateFilter = onUpdateFilter,
                    onDeleteFilter = onDeleteFilter,
                    onMoveFilter = onMoveFilter,
                    onResetFilters = onResetFilters,
                    onAppClick = { onSelectAppId(it.id) },
                    modifier = Modifier.padding(innerPadding),
                )

                ManagerTab.UPDATES -> UpdatesScreen(
                    githubRepo = githubRepo,
                    updateResult = updateResult,
                    installedMap = installedMap,
                    matchedUpdates = matchedUpdates,
                    cacheSizeBytes = cacheSizeBytes,
                    canInstallPackages = canInstallPackages,
                    downloadingUrl = downloadingUrl,
                    downloadProgress = downloadProgress,
                    onAllowInstall = { InternalApkInstaller.openInstallPermissionSettings(context) },
                    onCheckUpdates = onCheckUpdates,
                    onConfigureRepo = { onShowRepoDialog(true) },
                    onClearCache = {
                        onClearCache { cleared ->
                            showMessage(
                                appResources.getString(
                                    R.string.msg_cache_cleared,
                                    ReleaseUpdateMatcher.formatSize(cleared),
                                ),
                            )
                        }
                    },
                    onDownloadAsset = { asset -> triggerReleaseInstall(asset.downloadUrl, asset.name) },
                    onOpenUrl = { url ->
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                },
                            )
                        }.onFailure {
                            showMessage(appResources.getString(R.string.msg_cannot_open_browser))
                        }
                    },
                    modifier = Modifier.padding(innerPadding),
                )

                ManagerTab.BACKUPS -> BackupsScreen(
                    backups = backups,
                    cacheSizeBytes = cacheSizeBytes,
                    canInstallPackages = canInstallPackages,
                    onAllowInstall = { InternalApkInstaller.openInstallPermissionSettings(context) },
                    onBackupAllInstalled = {
                        onBackupAllInstalled { count ->
                            showMessage(appResources.getString(R.string.msg_backup_batch, count))
                        }
                    },
                    onPickLocalApk = {
                        pickLocalApkLauncher.launch(
                            arrayOf("application/vnd.android.package-archive", "application/octet-stream", "*/*"),
                        )
                    },
                    onClearCache = {
                        onClearCache { cleared ->
                            showMessage(
                                appResources.getString(
                                    R.string.msg_cache_cleared,
                                    ReleaseUpdateMatcher.formatSize(cleared),
                                ),
                            )
                        }
                    },
                    onInstallBackup = { entry ->
                        onInstallLocalApkFile(entry.file) { launched ->
                            showMessage(
                                appResources.getString(
                                    if (launched) R.string.msg_installer_launched else R.string.msg_installer_failed,
                                ),
                            )
                        }
                    },
                    onExportBackup = { entry ->
                        pendingExportBackup = entry
                        exportBackupLauncher.launch(entry.file.name)
                    },
                    onRequestDeleteBackup = { pendingDeleteBackup = it },
                    modifier = Modifier.padding(innerPadding),
                )
            }
        }
    }

    if (selectedApp != null) {
        val info = installedMap[selectedApp.packageName] ?: InstalledAppInfo(installed = false)
        val matched = matchedUpdates[selectedApp.id]
        AppDetailsSheet(
            app = selectedApp,
            info = info,
            matchedRelease = matched,
            isCheckingUpdates = updateResult is UpdateCheckResult.Loading,
            isDownloading = matched != null && downloadingUrl == matched.asset.downloadUrl,
            downloadProgress = downloadProgress,
            onDismiss = { onSelectAppId(null) },
            onOpenApp = {
                if (!InstalledAppsInspector.openApp(context, selectedApp.packageName)) {
                    showMessage(appResources.getString(R.string.msg_cannot_open_app))
                }
            },
            onOpenSystemSettings = {
                InstalledAppsInspector.openAppSystemSettings(context, selectedApp.packageName)
            },
            onInstallMatched = { rel ->
                triggerReleaseInstall(rel.asset.downloadUrl, rel.asset.name)
            },
            onBackupApk = {
                onBackupApp(selectedApp) { ok, fileName ->
                    showMessage(
                        if (ok && fileName != null) {
                            appResources.getString(R.string.msg_backup_created, fileName)
                        } else {
                            appResources.getString(R.string.msg_backup_failed)
                        },
                    )
                }
            },
            onCopySha256 = { digest ->
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                cm?.setPrimaryClip(ClipData.newPlainText("APK SHA-256", digest))
                showMessage(appResources.getString(R.string.msg_sha256_copied))
            },
        )
    }

    pendingDeleteBackup?.let { entry ->
        KrillionConfirmDialog(
            title = appString(R.string.confirm_delete_backup_title),
            message = appString(R.string.confirm_delete_backup_msg, entry.file.name),
            onConfirm = {
                onDeleteBackup(entry)
                pendingDeleteBackup = null
            },
            onDismiss = { pendingDeleteBackup = null },
        )
    }

    if (showGridSortDialog) {
        KrillionGridSortDialog(
            config = gridSort,
            sortOptions = listOf(
                KrillionSortOption("name", "Name"),
                KrillionSortOption("category", "Category"),
                KrillionSortOption("installed", "Installed"),
            ),
            onApply = { next ->
                gridSort = next
                viewPrefsRepo.saveGridSort(next.isGrid, next.columns, next.sortFieldId, next.sortAscending)
                showGridSortDialog = false
            },
            onDismiss = { showGridSortDialog = false },
        )
    }

    if (showRepoDialog) {
        GitHubRepoDialog(
            currentRepo = githubRepo,
            onDismiss = { onShowRepoDialog(false) },
            onSave = { newRepo ->
                onSaveGithubRepo(newRepo)
                onShowRepoDialog(false)
                showMessage(
                    if (newRepo.isBlank()) {
                        appResources.getString(R.string.msg_repo_removed)
                    } else {
                        appResources.getString(R.string.msg_repo_saved, newRepo)
                    },
                )
            },
        )
    }
}

@Composable
private fun AppsCatalogScreen(
    installedMap: Map<String, InstalledAppInfo>,
    matchedUpdates: Map<String, MatchedAppRelease>,
    downloadingUrl: String?,
    downloadProgress: Float,
    gridSort: KrillionGridSortConfig,
    filters: List<KrillionFilterItem>,
    selectedFilterId: String?,
    onSelectFilter: (String?) -> Unit,
    onCreateFilter: (String, String) -> Unit,
    onUpdateFilter: (String, String, String) -> Unit,
    onDeleteFilter: (String) -> Unit,
    onMoveFilter: (String, Int) -> Unit,
    onResetFilters: () -> Unit,
    onAppClick: (KrillionAppSpec) -> Unit,
    modifier: Modifier = Modifier,
) {
    val appResources = LocalAppResources.current
    var searchQuery by remember { mutableStateOf("") }
    var showSearchDialog by remember { mutableStateOf(false) }
    val allApps = KrillionAppCatalog.allApps
    val installedCount = installedMap.values.count { it.installed }
    val activeFilter = remember(filters, selectedFilterId) {
        filters.firstOrNull { it.id == selectedFilterId }
    }
    val filteredApps = remember(activeFilter, searchQuery, installedMap, matchedUpdates, appResources, gridSort.sortFieldId, gridSort.sortAscending) {
        val q = searchQuery.trim().lowercase()
        val matched = allApps.filter { app ->
            val info = installedMap[app.packageName]
            val matchedRelease = matchedUpdates[app.id]
            val matchesFilter = activeFilter == null ||
                ManagerFilterEngine.matches(app, info, matchedRelease, activeFilter)
            if (!matchesFilter) {
                false
            } else if (q.isEmpty()) {
                true
            } else {
                val name = appResources.getString(app.nameRes).lowercase()
                val desc = appResources.getString(app.descriptionRes).lowercase()
                name.contains(q) || desc.contains(q) || app.packageName.lowercase().contains(q)
            }
        }
        val sorted = when (gridSort.sortFieldId) {
            "category" -> matched.sortedBy { it.category.name }
            "installed" -> matched.sortedByDescending { installedMap[it.packageName]?.installed == true }
            else -> matched.sortedBy { appResources.getString(it.nameRes).lowercase() }
        }
        if (gridSort.sortAscending) sorted else sorted.reversed()
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 84.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "summary_card") {
                ManagerSummaryCard(
                    installedCount = installedCount,
                    totalCount = allApps.size,
                )
            }

            if (searchQuery.isNotBlank()) {
                item(key = "active_search") {
                    KrillionActiveSearchChip(
                        query = searchQuery,
                        onOpenSearch = { showSearchDialog = true },
                        onClear = { searchQuery = "" },
                    )
                }
            }

        item(key = "category_filters") {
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
                ruleHint = appString(R.string.manager_filter_rule_hint),
            )
        }

        if (gridSort.isGrid) {
            item(key = "catalog_grid") {
                val cols = gridSort.columns.coerceIn(2, 6)
                val rows = remember(filteredApps, cols) { filteredApps.chunked(cols) }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    rows.forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            rowItems.forEach { app ->
                                val info = installedMap[app.packageName] ?: InstalledAppInfo(installed = false)
                                Surface(
                                    modifier = Modifier.weight(1f).clickable { onAppClick(app) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(app.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Text(
                                            text = appString(app.nameRes),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (info.installed) {
                                            Text(
                                                text = "v${info.versionName ?: ""}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                    }
                                }
                            }
                            repeat(cols - rowItems.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
        } else {
            items(items = filteredApps, key = { it.id }) { app ->
                val info = installedMap[app.packageName] ?: InstalledAppInfo(installed = false)
                val matched = matchedUpdates[app.id]
                AppCatalogCard(
                    app = app,
                    info = info,
                    matchedRelease = matched,
                    isDownloading = matched != null && downloadingUrl == matched.asset.downloadUrl,
                    downloadProgress = downloadProgress,
                    onClick = { onAppClick(app) },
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
            onQueryChange = { searchQuery = it },
            placeholder = appString(R.string.hint_search_apps),
            onDismiss = { showSearchDialog = false },
        )
    }
}

@Composable
private fun ManagerSummaryCard(
    installedCount: Int,
    totalCount: Int,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    val isDark = LocalKrillionIsDark.current
                    Image(
                        painter = painterResource(
                            id = if (isDark) R.drawable.ic_krillion_logo else R.drawable.ic_krillion_logo_light,
                        ),
                        contentDescription = appString(R.string.cd_krillion_logo),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(16.dp)),
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = appString(R.string.summary_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = appString(R.string.summary_installed_count, installedCount, totalCount),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "v${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun AppCatalogCard(
    app: KrillionAppSpec,
    info: InstalledAppInfo,
    matchedRelease: MatchedAppRelease?,
    isDownloading: Boolean,
    downloadProgress: Float,
    onClick: () -> Unit,
) {
    val hasUpdate = matchedRelease?.status == AppUpdateStatus.UPDATE_AVAILABLE
    val isAvailableToInstall = matchedRelease?.status == AppUpdateStatus.NOT_INSTALLED_AVAILABLE

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (info.installed) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    modifier = Modifier.size(44.dp),
                ) {
                    Icon(
                        imageVector = app.icon,
                        contentDescription = null,
                        tint = if (info.installed) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(10.dp),
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = appString(app.nameRes),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f, fill = false),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (info.installed) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHighest
                            },
                        ) {
                            Text(
                                text = if (info.installed) {
                                    "v${info.versionName ?: "?"}"
                                } else {
                                    appString(R.string.status_not_installed)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (info.installed) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                        if (hasUpdate) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primary,
                            ) {
                                Text(
                                    text = appString(R.string.status_update_available, matchedRelease.releaseTag),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        } else if (isAvailableToInstall) {
                            Icon(
                                imageVector = Icons.Outlined.Download,
                                contentDescription = appString(R.string.btn_install_apk),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = appString(app.descriptionRes),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (isDownloading) {
                DownloadProgressRow(
                    progress = downloadProgress,
                    modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 10.dp),
                )
            }
        }
    }
}

@Composable
private fun DownloadProgressRow(
    progress: Float,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (progress < 0f) {
            LinearProgressIndicator(modifier = Modifier.weight(1f))
        } else {
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "${(progress.coerceIn(0f, 1f) * 100f).toInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AppDetailsSheet(
    app: KrillionAppSpec,
    info: InstalledAppInfo,
    matchedRelease: MatchedAppRelease?,
    isCheckingUpdates: Boolean,
    isDownloading: Boolean,
    downloadProgress: Float,
    onDismiss: () -> Unit,
    onOpenApp: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onInstallMatched: (MatchedAppRelease) -> Unit,
    onBackupApk: () -> Unit,
    onCopySha256: (String) -> Unit,
) {
    var apkSha256 by remember(info.sourceDir) { mutableStateOf<String?>(null) }
    LaunchedEffect(info.sourceDir) {
        val path = info.sourceDir
        apkSha256 = if (info.installed && !path.isNullOrBlank()) {
            withContext(Dispatchers.IO) { InstalledAppsInspector.computeSha256(path) }
        } else {
            null
        }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(52.dp),
                ) {
                    Icon(
                        imageVector = app.icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(12.dp),
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = appString(app.nameRes),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = app.packageName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = appString(app.descriptionRes),
                style = MaterialTheme.typography.bodyMedium,
            )

            Spacer(modifier = Modifier.height(14.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                InfoBadge(appString(R.string.badge_category, appString(app.category.labelRes)))
                InfoBadge(
                    if (info.installed) {
                        appString(
                            R.string.badge_installed_version,
                            info.versionName ?: "?",
                            info.versionCode ?: 0L,
                        )
                    } else {
                        appString(R.string.badge_status_not_installed)
                    },
                )
                InfoBadge(
                    appString(
                        if (app.requiresNetwork) {
                            R.string.badge_optional_network
                        } else {
                            R.string.badge_offline
                        },
                    ),
                )
            }

            apkSha256?.let { digest ->
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onCopySha256(digest) },
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Text(
                            text = appString(R.string.label_apk_sha256),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = digest,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            if (isDownloading) {
                Spacer(modifier = Modifier.height(14.dp))
                DownloadProgressRow(progress = downloadProgress)
            }

            Spacer(modifier = Modifier.height(18.dp))
            if (matchedRelease != null && (!info.installed || matchedRelease.status == AppUpdateStatus.UPDATE_AVAILABLE)) {
                val sizeLabel = ReleaseUpdateMatcher.formatSize(matchedRelease.asset.sizeBytes)
                Button(
                    onClick = { onInstallMatched(matchedRelease) },
                    enabled = !isDownloading,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        if (matchedRelease.status == AppUpdateStatus.UPDATE_AVAILABLE) {
                            "${appString(R.string.btn_update_apk, matchedRelease.releaseTag)} ($sizeLabel)"
                        } else {
                            "${appString(R.string.btn_install_apk)} (${matchedRelease.releaseTag} • $sizeLabel)"
                        },
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
            } else if (matchedRelease != null && info.installed && matchedRelease.status == AppUpdateStatus.UP_TO_DATE) {
                OutlinedButton(
                    onClick = { onInstallMatched(matchedRelease) },
                    enabled = !isDownloading,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(appString(R.string.btn_reinstall_apk, matchedRelease.releaseTag))
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            if (info.installed) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (info.isLaunchable) {
                        Button(
                            onClick = onOpenApp,
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        ) {
                            Text(
                                text = appString(R.string.btn_open_app),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = onBackupApk,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            Icon(Icons.Outlined.Archive, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = appString(R.string.btn_backup_apk),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        OutlinedButton(
                            onClick = onOpenSystemSettings,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            Text(
                                text = appString(R.string.btn_android_details),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            } else if (matchedRelease == null) {
                Text(
                    text = appString(
                        if (isCheckingUpdates) R.string.updates_loading else R.string.msg_not_built_yet,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun InfoBadge(text: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        )
    }
}

@Composable
private fun InstallPermissionBanner(onAllowClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Security,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = appString(R.string.permission_install_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = appString(R.string.permission_install_sub),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Button(
                onClick = onAllowClick,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = appString(R.string.btn_allow_install),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun UpdatesScreen(
    githubRepo: String,
    updateResult: UpdateCheckResult,
    installedMap: Map<String, InstalledAppInfo>,
    matchedUpdates: Map<String, MatchedAppRelease>,
    cacheSizeBytes: Long,
    canInstallPackages: Boolean,
    downloadingUrl: String?,
    downloadProgress: Float,
    onAllowInstall: () -> Unit,
    onCheckUpdates: () -> Unit,
    onConfigureRepo: () -> Unit,
    onClearCache: () -> Unit,
    onDownloadAsset: (com.krillion.manager.data.GitHubReleaseAsset) -> Unit,
    onOpenUrl: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (!canInstallPackages) {
            InstallPermissionBanner(onAllowClick = onAllowInstall)
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = appString(R.string.updates_repo_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (githubRepo.isBlank()) {
                        appString(R.string.updates_repo_not_set)
                    } else {
                        githubRepo
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = onCheckUpdates,
                        enabled = updateResult !is UpdateCheckResult.Loading,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = appString(R.string.btn_check_now),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    OutlinedButton(
                        onClick = onConfigureRepo,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = appString(R.string.btn_configure),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        if (cacheSizeBytes > 0L) {
            OutlinedButton(
                onClick = onClearCache,
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Icon(Icons.Outlined.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = appString(
                        R.string.btn_clear_downloaded_apks_fmt,
                        ReleaseUpdateMatcher.formatSize(cacheSizeBytes),
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        when (updateResult) {
            UpdateCheckResult.Idle -> {
                KrillionEmptyState(
                    icon = Icons.Outlined.SystemUpdate,
                    title = appString(R.string.updates_ready_title),
                    subtitle = appString(R.string.updates_ready_subtitle, githubRepo),
                    actionLabel = appString(R.string.btn_check_now),
                    onAction = onCheckUpdates,
                )
            }

            UpdateCheckResult.RepoNotConfigured -> {
                KrillionEmptyState(
                    icon = Icons.Outlined.CloudOff,
                    title = appString(R.string.updates_no_repo_title),
                    subtitle = appString(R.string.updates_no_repo_subtitle),
                    actionLabel = appString(R.string.btn_set_repository),
                    onAction = onConfigureRepo,
                )
            }

            UpdateCheckResult.Loading -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    KrillionLoadingSpinner(size = 48.dp)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = appString(R.string.updates_loading),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            is UpdateCheckResult.Error -> {
                val message = when (val err = updateResult.error) {
                    UpdateError.InvalidFormat -> appString(R.string.err_repo_invalid)
                    is UpdateError.NotFound -> appString(R.string.err_repo_not_found, err.repoSlug)
                    is UpdateError.HttpError -> appString(R.string.err_github_http, err.code)
                    is UpdateError.NetworkError -> appString(
                        R.string.err_github_network,
                        err.detail ?: appString(R.string.err_unknown),
                    )
                }
                KrillionEmptyState(
                    icon = Icons.Outlined.CloudOff,
                    title = appString(R.string.updates_error_title),
                    subtitle = message,
                    actionLabel = appString(R.string.btn_try_again),
                    onAction = onCheckUpdates,
                )
            }

            is UpdateCheckResult.Success -> {
                if (updateResult.releases.isEmpty()) {
                    KrillionEmptyState(
                        icon = Icons.Outlined.SystemUpdate,
                        title = appString(R.string.updates_empty_title),
                        subtitle = appString(R.string.updates_empty_subtitle, githubRepo),
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(items = updateResult.releases, key = { it.tagName }) { release ->
                            ReleaseCard(
                                release = release,
                                installedMap = installedMap,
                                matchedUpdates = matchedUpdates,
                                downloadingUrl = downloadingUrl,
                                downloadProgress = downloadProgress,
                                onDownloadAsset = onDownloadAsset,
                                onOpenUrl = onOpenUrl,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReleaseCard(
    release: GitHubRelease,
    installedMap: Map<String, InstalledAppInfo>,
    matchedUpdates: Map<String, MatchedAppRelease>,
    downloadingUrl: String?,
    downloadProgress: Float,
    onDownloadAsset: (com.krillion.manager.data.GitHubReleaseAsset) -> Unit,
    onOpenUrl: (String) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = release.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = release.tagName,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            if (release.publishedAt.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = appString(R.string.updates_published_on, release.publishedAt),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (release.apkAssets.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                release.apkAssets.forEach { asset ->
                    val isThisDownloading = downloadingUrl == asset.downloadUrl
                    val matchedSpec = remember(asset.name) {
                        ReleaseUpdateMatcher.matchAssetToApp(asset.name, KrillionAppCatalog.allApps)
                    }
                    val installedInfo = matchedSpec?.let { installedMap[it.packageName] }
                    val updateStatus = matchedSpec?.let { matchedUpdates[it.id]?.status }
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TextButton(
                                onClick = { onDownloadAsset(asset) },
                                enabled = downloadingUrl == null,
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Download,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "${asset.name} (${ReleaseUpdateMatcher.formatSize(asset.sizeBytes)})",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (matchedSpec != null) {
                                val chipText = when {
                                    updateStatus == AppUpdateStatus.UPDATE_AVAILABLE ->
                                        appString(R.string.status_update_short)
                                    installedInfo?.installed == true ->
                                        appString(R.string.status_installed_short, installedInfo.versionName ?: "?")
                                    else -> appString(R.string.status_not_installed)
                                }
                                val chipBg = when {
                                    updateStatus == AppUpdateStatus.UPDATE_AVAILABLE ->
                                        MaterialTheme.colorScheme.primary
                                    installedInfo?.installed == true ->
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                    else -> MaterialTheme.colorScheme.surfaceContainerHighest
                                }
                                val chipFg = when {
                                    updateStatus == AppUpdateStatus.UPDATE_AVAILABLE ->
                                        MaterialTheme.colorScheme.onPrimary
                                    installedInfo?.installed == true ->
                                        MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = chipBg,
                                ) {
                                    Text(
                                        text = chipText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = chipFg,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            IconButton(onClick = { onOpenUrl(asset.downloadUrl) }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                    contentDescription = appString(R.string.cd_open_browser),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        if (isThisDownloading) {
                            DownloadProgressRow(
                                progress = downloadProgress,
                                modifier = Modifier.padding(bottom = 6.dp),
                            )
                        }
                    }
                }
            } else if (release.htmlUrl.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                TextButton(
                    onClick = { onOpenUrl(release.htmlUrl) },
                    contentPadding = PaddingValues(horizontal = 0.dp, vertical = 2.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(appString(R.string.btn_view_release_github))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BackupsScreen(
    backups: List<ApkBackupEntry>,
    cacheSizeBytes: Long,
    canInstallPackages: Boolean,
    onAllowInstall: () -> Unit,
    onBackupAllInstalled: () -> Unit,
    onPickLocalApk: () -> Unit,
    onClearCache: () -> Unit,
    onInstallBackup: (ApkBackupEntry) -> Unit,
    onExportBackup: (ApkBackupEntry) -> Unit,
    onRequestDeleteBackup: (ApkBackupEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    val totalBackupBytes = remember(backups) { backups.sumOf { it.sizeBytes } }
    val dateFormat = remember { DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (!canInstallPackages) {
            item(key = "perm_banner") {
                InstallPermissionBanner(onAllowClick = onAllowInstall)
            }
        }

        item(key = "maintenance_card") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = appString(R.string.backups_maintenance_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = appString(
                            R.string.backups_summary_line,
                            backups.size,
                            ReleaseUpdateMatcher.formatSize(totalBackupBytes),
                            ReleaseUpdateMatcher.formatSize(cacheSizeBytes),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = onBackupAllInstalled,
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        ) {
                            Icon(Icons.Outlined.Archive, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = appString(R.string.btn_backup_all),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedButton(
                                onClick = onPickLocalApk,
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            ) {
                                Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = appString(R.string.btn_install_local_apk),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (cacheSizeBytes > 0L) {
                                OutlinedButton(
                                    onClick = onClearCache,
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                ) {
                                    Icon(Icons.Outlined.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = appString(R.string.btn_clear_cache),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (backups.isEmpty()) {
            item(key = "empty_backups") {
                Box(modifier = Modifier.height(260.dp)) {
                    KrillionEmptyState(
                        icon = Icons.Outlined.Backup,
                        title = appString(R.string.backups_empty_title),
                        subtitle = appString(R.string.backups_empty_sub),
                    )
                }
            }
        } else {
            items(items = backups, key = { it.file.absolutePath }) { entry ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${entry.displayName} v${entry.versionName}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "${ReleaseUpdateMatcher.formatSize(entry.sizeBytes)} • ${dateFormat.format(Date(entry.createdAtMillis))}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { onInstallBackup(entry) }) {
                            Icon(
                                imageVector = Icons.Outlined.InstallMobile,
                                contentDescription = appString(R.string.btn_restore_install),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                        IconButton(onClick = { onExportBackup(entry) }) {
                            Icon(
                                imageVector = Icons.Outlined.Upload,
                                contentDescription = appString(R.string.btn_export),
                            )
                        }
                        IconButton(onClick = { onRequestDeleteBackup(entry) }) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = appString(R.string.cd_delete_backup),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GitHubRepoDialog(
    currentRepo: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var text by remember(currentRepo) { mutableStateOf(currentRepo) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(appString(R.string.dialog_repo_title)) },
        text = {
            Column {
                Text(
                    text = appString(R.string.dialog_repo_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    label = { Text(appString(R.string.dialog_repo_label)) },
                    placeholder = { Text(appString(R.string.dialog_repo_hint)) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(text.trim()) }) {
                Text(appString(R.string.btn_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(appString(R.string.btn_cancel))
            }
        },
    )
}
