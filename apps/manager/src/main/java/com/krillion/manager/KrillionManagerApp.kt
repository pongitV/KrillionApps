package com.krillion.manager
import androidx.compose.foundation.horizontalScroll
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import com.krillion.manager.ui.*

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
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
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
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.InstallMobile
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Palette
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
import com.krillion.core.designsystem.components.KrillionGlideNavigationBar
import com.krillion.core.designsystem.components.LocalKrillionDockBottomPadding
import com.krillion.core.designsystem.components.withoutBottom
import com.krillion.core.designsystem.components.KrillionNavItem
import com.krillion.core.designsystem.components.KrillionSwitch
import com.krillion.core.designsystem.components.KrillionProgressButton
import com.krillion.core.designsystem.components.KrillionExpandableSearchFab
import com.krillion.core.designsystem.components.KrillionActiveSearchChip
import com.krillion.core.designsystem.components.KrillionConfirmDialog
import com.krillion.core.designsystem.components.KrillionEmptyState
import com.krillion.core.designsystem.components.KrillionFloatingSearchFab
import com.krillion.core.designsystem.components.KrillionGridSortConfig
import com.krillion.core.designsystem.components.KrillionGridSortDialog
import com.krillion.core.designsystem.components.KrillionLoadingSpinner
import com.krillion.core.designsystem.components.KrillionPreferenceRow
import com.krillion.core.designsystem.components.KrillionSearchDialog
import com.krillion.core.designsystem.components.KrillionSectionHeader
import com.krillion.core.designsystem.components.KrillionSettingsGroupRows
import com.krillion.core.designsystem.components.KrillionSettingsScreen
import com.krillion.core.designsystem.components.KrillionShizukuSettingsCard
import com.krillion.core.designsystem.components.KrillionSortOption
import com.krillion.core.designsystem.components.KrillionTopAppBar
import com.krillion.core.designsystem.components.KrillionTabTransition
import com.krillion.core.designsystem.components.KrillionTokens
import com.krillion.core.designsystem.components.krillionPressScale
import com.krillion.core.designsystem.components.KrillionAdaptiveNavigationLayout
import com.krillion.core.designsystem.components.KrillionBadge
import com.krillion.core.designsystem.components.KrillionBundledCard
import com.krillion.core.designsystem.components.KrillionIconBadge
import com.krillion.core.designsystem.components.KrillionSettingsCard
import com.krillion.core.designsystem.components.KrillionSwitchRow
import com.krillion.core.designsystem.components.KrillionSkeletonBox
import com.krillion.core.designsystem.components.KrillionSkeletonHandoff
import com.krillion.core.designsystem.locale.LocalAppResources
import com.krillion.core.designsystem.locale.appString
import com.krillion.core.designsystem.theme.LocalKrillionIsDark
import com.krillion.core.designsystem.theme.LocalKrillionSemanticColors
import com.krillion.core.designsystem.theme.LocalKrillionSuiteAppearance
import com.krillion.manager.data.ApkBackupEntry
import com.krillion.manager.data.AppBackupManager
import com.krillion.manager.data.AppInstallStage
import com.krillion.manager.data.AppInstallUiState
import com.krillion.manager.data.AppUpdateStatus
import com.krillion.manager.data.CommitHistoryResult
import com.krillion.manager.model.BackupRetentionEngine
import com.krillion.core.common.KrillionSuiteAppearance
import com.krillion.core.common.backup.AppBackupSnapshot
import com.krillion.core.common.backup.KrillionSuiteBackupArchive
import com.krillion.core.common.shizuku.KrillionShizukuBridge
import com.krillion.manager.data.GitHubRelease
import com.krillion.manager.data.InstalledAppInfo
import com.krillion.manager.data.InstalledAppsInspector
import com.krillion.manager.data.InternalApkInstaller
import com.krillion.manager.data.KrillionSuiteThemeStore
import com.krillion.manager.data.ManagerFilterEngine
import com.krillion.manager.data.MatchedAppRelease
import com.krillion.manager.data.ReleaseUpdateMatcher
import com.krillion.manager.data.UniversalSuiteBackupClient
import com.krillion.manager.data.UpdateScheduler
import com.krillion.manager.data.UpdateCheckResult
import com.krillion.manager.data.UpdateError
import com.krillion.manager.model.BatchOperation
import com.krillion.manager.model.KrillionAppCatalog
import com.krillion.manager.model.KrillionAppSpec
import com.krillion.manager.model.ManagerBatchEngine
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
    APPEARANCE(
        labelRes = R.string.tab_appearance,
        selectedIcon = Icons.Rounded.Palette,
        unselectedIcon = Icons.Outlined.Palette,
    ),
    BACKUPS(
        labelRes = R.string.tab_backups,
        selectedIcon = Icons.Rounded.Backup,
        unselectedIcon = Icons.Outlined.Backup,
    ),
    HISTORY(
        labelRes = R.string.tab_history,
        selectedIcon = Icons.Rounded.History,
        unselectedIcon = Icons.Outlined.History,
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
    commitHistory: CommitHistoryResult = CommitHistoryResult.Idle,
    backups: List<ApkBackupEntry>,
    cacheSizeBytes: Long,
    autoDeleteApkAfterInstall: Boolean,
    canInstallPackages: Boolean,
    downloadingUrl: String?,
    downloadProgress: Float,
    installState: AppInstallUiState? = null,
    onClearInstallState: (String?) -> Unit = {},
    onRefreshAll: () -> Unit,
    onRefreshHistory: () -> Unit = onRefreshAll,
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
    var universalBusy by remember { mutableStateOf(false) }
    var showExportPassDialog by remember { mutableStateOf(false) }
    var pendingExportPassphrase by remember { mutableStateOf<String?>(null) }
    var pendingEncryptedRestoreBytes by remember { mutableStateOf<ByteArray?>(null) }
    var pendingRestoreSnapshots by remember { mutableStateOf<List<AppBackupSnapshot>?>(null) }
    var downloadJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var failures by remember { mutableStateOf<Map<MatchedAppRelease, String>>(emptyMap()) }
    var batchUpdating by remember { mutableStateOf(false) }
    var batchProgressLabel by remember { mutableStateOf<String?>(null) }
    var selectedAppIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showBatchActionDialog by remember { mutableStateOf(false) }
    var pendingBatchConfirm by remember { mutableStateOf<BatchOperation?>(null) }
    LaunchedEffect(selectedTab, showSettingsScreen) {
        if (selectedTab != ManagerTab.APPS || showSettingsScreen) {
            selectedAppIds = emptySet()
            showBatchActionDialog = false
            pendingBatchConfirm = null
        }
    }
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

    val exportUniversalBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream"),
    ) { uri ->
        val pass = pendingExportPassphrase
        pendingExportPassphrase = null
        if (uri == null) return@rememberLauncherForActivityResult
        coroutineScope.launch {
            universalBusy = true
            val result = runCatching {
                val snaps = UniversalSuiteBackupClient.exportAllInstalledApps(
                    context = context,
                    apps = KrillionAppCatalog.allApps,
                    installedMap = installedMap,
                )
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        KrillionSuiteBackupArchive.writeSuiteArchive(snaps, pass, out)
                    } ?: error("Output stream unavailable")
                }
                snaps.size
            }
            universalBusy = false
            result.onSuccess { count ->
                showMessage(appResources.getString(R.string.msg_universal_export_ok, count))
            }.onFailure { err ->
                showMessage(appResources.getString(R.string.msg_universal_backup_err, err.localizedMessage ?: ""))
            }
        }
    }

    val importUniversalBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        coroutineScope.launch {
            universalBusy = true
            val rawBytes = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                }.getOrNull()
            }
            universalBusy = false
            if (rawBytes == null || rawBytes.isEmpty()) {
                showMessage(appResources.getString(R.string.msg_universal_backup_err, "empty"))
                return@launch
            }
            if (KrillionSuiteBackupArchive.isEncryptedArchive(rawBytes)) {
                pendingEncryptedRestoreBytes = rawBytes
            } else {
                KrillionSuiteBackupArchive.readSuiteArchive(rawBytes, null)
                    .onSuccess { (_, snaps) -> pendingRestoreSnapshots = snaps }
                    .onFailure { err ->
                        showMessage(appResources.getString(R.string.msg_universal_backup_err, err.localizedMessage ?: ""))
                    }
            }
        }
    }

    fun executeBatchInstallOrUpdate(targets: List<MatchedAppRelease>) {
        if (batchUpdating || targets.isEmpty()) return
        val ordered = targets.sortedBy { if (it.appId == "manager") 1 else 0 }
        batchUpdating = true
        batchProgressLabel = null
        selectedAppIds = emptySet()
        failures = emptyMap()
        coroutineScope.launch {
            val failed = linkedMapOf<MatchedAppRelease, String>()
            var okCount = 0
            var selfUpdateScheduled = false
            try {
                ordered.forEachIndexed { idx, rel ->
                    val spec = KrillionAppCatalog.allApps.find { it.id == rel.appId }
                    val label = spec?.let { appResources.getString(it.nameRes) } ?: rel.appId
                    val progress = appResources.getString(
                        if (rel.status == AppUpdateStatus.NOT_INSTALLED_AVAILABLE)
                            R.string.batch_progress_install_fmt else R.string.btn_batch_progress_fmt,
                        idx + 1, ordered.size, label,
                    )
                    batchProgressLabel = progress
                    downloadJob = coroutineContext[kotlinx.coroutines.Job]
                    try {
                        val file = InternalApkInstaller.downloadApk(
                            context, rel.asset.downloadUrl, rel.asset.name,
                            onProgress = { fraction ->
                                if (fraction >= 0f) batchProgressLabel = "$progress · ${(fraction * 100).toInt()}%"
                            },
                        ).getOrThrow().file
                        downloadJob = null
                        val outcome = InternalApkInstaller.installApk(
                            context, apkFile = file, isSelfUpdate = rel.appId == "manager",
                        )
                        if (!outcome.ok) {
                            failed[rel] = when (outcome.errorDetail) {
                                "INSTALL_FAILED_UPDATE_INCOMPATIBLE" -> appResources.getString(R.string.msg_signature_mismatch)
                                else -> outcome.errorDetail ?: appResources.getString(R.string.msg_installer_failed)
                            }
                        } else {
                            okCount++
                            if (outcome.selfUpdateScheduled) selfUpdateScheduled = true
                            else if (outcome.silentShizuku && autoDeleteApkAfterInstall) {
                                InternalApkInstaller.deleteCachedFile(context, file)
                            }
                        }
                    } catch (cancel: kotlinx.coroutines.CancellationException) {
                        throw cancel
                    } catch (error: Exception) {
                        failed[rel] = if (downloadJob != null)
                            appResources.getString(R.string.msg_download_failed, error.localizedMessage.orEmpty())
                        else appResources.getString(R.string.msg_installer_failed)
                    }
                }
                if (failed.isEmpty()) {
                    showMessage(if (selfUpdateScheduled) appResources.getString(R.string.msg_self_update_scheduled)
                        else appResources.getString(R.string.msg_batch_install_done, okCount, ordered.size))
                }
            } finally {
                failures = failed.toMap()
                downloadJob = null
                batchUpdating = false
                batchProgressLabel = null
                onRefreshAll()
            }
        }
    }

    downloadJob?.let { job ->
        AlertDialog(
            onDismissRequest = {},
            title = { Text(batchProgressLabel.orEmpty()) },
            confirmButton = {
                TextButton(onClick = { job.cancel() }) { Text(appString(R.string.btn_cancel)) }
            },
        )
    }
    if (failures.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { failures = emptyMap() },
            title = { Text(appString(R.string.batch_failures, failures.size)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    failures.forEach { (release, reason) ->
                        val spec = KrillionAppCatalog.allApps.find { it.id == release.appId }
                        val label = spec?.let { appResources.getString(it.nameRes) } ?: release.appId
                        Text("$label · $reason", modifier = Modifier.padding(vertical = 6.dp))
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { executeBatchInstallOrUpdate(failures.keys.toList()) }) {
                    Text(appString(R.string.retry_failed))
                }
            },
            dismissButton = {
                TextButton(onClick = { failures = emptyMap() }) { Text(appString(R.string.btn_cancel)) }
            },
        )
    }

    fun executeBatchUninstall(targets: List<KrillionAppSpec>) {
        if (batchUpdating || targets.isEmpty()) return
        batchUpdating = true
        batchProgressLabel = null
        selectedAppIds = emptySet()
        coroutineScope.launch {
            val shizukuReady = withContext(Dispatchers.IO) {
                KrillionShizukuBridge.refresh(context)
                KrillionShizukuBridge.isReady()
            }
            if (shizukuReady) {
                var okCount = 0
                targets.forEachIndexed { idx, spec ->
                    val safePkg = ManagerBatchEngine.sanitizePackageName(spec.packageName) ?: return@forEachIndexed
                    val appLabel = appResources.getString(spec.nameRes)
                    batchProgressLabel = appResources.getString(
                        R.string.batch_progress_uninstall_fmt,
                        idx + 1,
                        targets.size,
                        appLabel,
                    )
                    val res = withContext(Dispatchers.IO) {
                        KrillionShizukuBridge.runShizukuCommand(context, "pm uninstall --user current $safePkg")
                    }
                    if (res.isSuccess && res.getOrNull().orEmpty().contains("Success", ignoreCase = true)) {
                        okCount++
                    }
                }
                batchUpdating = false
                batchProgressLabel = null
                onRefreshAll()
                showMessage(appResources.getString(R.string.msg_batch_uninstall_done, okCount, targets.size))
            } else {
                targets.forEach { spec ->
                    val safePkg = ManagerBatchEngine.sanitizePackageName(spec.packageName) ?: return@forEach
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_DELETE, Uri.parse("package:$safePkg"))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                    }
                }
                batchUpdating = false
                batchProgressLabel = null
                onRefreshAll()
                showMessage(appResources.getString(R.string.msg_batch_uninstall_native_hint))
            }
        }
    }

    fun triggerBatchUpdate() {
        val targets = matchedUpdates.values
            .filter { it.status == AppUpdateStatus.UPDATE_AVAILABLE }
        executeBatchInstallOrUpdate(targets)
    }

    fun triggerReleaseInstall(url: String, fileName: String) {
        onDownloadAndInstall(url, fileName) { launched, sha256, error ->
            when {
                error == "INSTALL_FAILED_UPDATE_INCOMPATIBLE" -> showMessage(appResources.getString(R.string.msg_signature_mismatch))
                error != null -> showMessage(appResources.getString(R.string.msg_download_failed, error))
                launched && sha256?.startsWith("SELF_UPDATE:") == true -> showMessage(
                    appResources.getString(R.string.msg_self_update_scheduled),
                )
                launched && sha256?.startsWith("SILENT_OK:") == true -> showMessage(
                    appResources.getString(R.string.msg_silent_install_ok, sha256.removePrefix("SILENT_OK:").take(12)),
                )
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

    BackHandler(enabled = showSettingsScreen) { onShowSettingsScreen(false) }
    com.krillion.core.designsystem.components.KrillionTabBackStackHandler(
        currentTab = selectedTab,
        onNavigateToTab = onSelectTab,
        enabled = !showSettingsScreen && selectedAppIds.isEmpty(),
    )
    BackHandler(enabled = selectedAppIds.isNotEmpty() && !showSettingsScreen && selectedTab == ManagerTab.APPS) {
        selectedAppIds = emptySet()
    }

    val navItems = ManagerTab.entries.map { tab ->
        val tabLabel = appString(tab.labelRes)
        KrillionNavItem(
            label = tabLabel,
            icon = tab.unselectedIcon,
            selectedIcon = tab.selectedIcon,
            contentDescription = tabLabel,
        )
    }

    KrillionAdaptiveNavigationLayout(
        items = navItems,
        selectedIndex = selectedTab.ordinal,
        onSelect = { idx -> onSelectTab(ManagerTab.entries[idx]) },
        showNavigation = !showSettingsScreen,
    ) { isExpandedWidth ->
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
            if (!isExpandedWidth && !showSettingsScreen) {
                KrillionGlideNavigationBar(
                    items = navItems,
                    selectedIndex = selectedTab.ordinal,
                    onSelect = { idx -> onSelectTab(ManagerTab.entries[idx]) },
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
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
                showBatteryOptimizationOption = true,
                modifier = Modifier.padding(innerPadding),
                extraSections = {
                    KrillionShizukuSettingsCard(
                        benefitDescription = appString(R.string.shizuku_manager_benefit),
                    )
                    var highRefresh120Hz by remember(appState.suiteAppearance) {
                        mutableStateOf(KrillionSuiteThemeStore.load(context).highRefreshRate120Hz)
                    }
                    KrillionSettingsGroupRows(title = appString(R.string.pref_high_refresh_120hz_title)) {
                        KrillionSwitchRow(
                            title = appString(R.string.pref_high_refresh_120hz_title),
                            subtitle = appString(
                                if (highRefresh120Hz) R.string.pref_high_refresh_120hz_on_sub
                                else R.string.pref_high_refresh_120hz_off_sub,
                            ),
                            checked = highRefresh120Hz,
                            onCheckedChange = { enabled ->
                                highRefresh120Hz = enabled
                                val current = KrillionSuiteThemeStore.load(context)
                                KrillionSuiteThemeStore.save(context, current.copy(highRefreshRate120Hz = enabled))
                            },
                        )
                    }
                    var bgUpdatesEnabled by remember { mutableStateOf(UpdateScheduler.isScheduled(context)) }
                    KrillionSettingsGroupRows(title = appString(R.string.section_updates)) {
                        KrillionPreferenceRow(
                            title = appString(R.string.pref_github_repo_title),
                            subtitle = githubRepo.ifBlank { appString(R.string.pref_github_repo_unset) },
                            icon = Icons.Outlined.SystemUpdate,
                            onClick = { onShowRepoDialog(true) },
                        )
                        androidx.compose.material3.HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                        )
                        KrillionSwitchRow(
                            title = appString(R.string.pref_bg_updates_title),
                            subtitle = appString(R.string.pref_bg_updates_sub),
                            icon = Icons.Outlined.Refresh,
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
                        androidx.compose.material3.HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                        )
                        KrillionSwitchRow(
                            title = appString(R.string.pref_auto_delete_apk_title),
                            subtitle = appString(R.string.pref_auto_delete_apk_sub),
                            icon = Icons.Outlined.DeleteSweep,
                            checked = autoDeleteApkAfterInstall,
                            onCheckedChange = onSetAutoDeleteApk,
                        )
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
                                shape = RoundedCornerShape(999.dp),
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
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                        ) {
                            Text(appString(R.string.btn_prune_backups))
                        }
                    }
                },
            )
        } else {
            androidx.compose.runtime.CompositionLocalProvider(
                LocalKrillionDockBottomPadding provides innerPadding.calculateBottomPadding(),
            ) {
            when (activeTab) {
                ManagerTab.APPS -> AppsCatalogScreen(
                    installedMap = installedMap,
                    matchedUpdates = matchedUpdates,
                    updateResult = updateResult,
                    downloadingUrl = downloadingUrl,
                    downloadProgress = downloadProgress,
                    installState = installState,
                    batchUpdating = batchUpdating,
                    batchProgressLabel = batchProgressLabel,
                    onBatchUpdateAll = ::triggerBatchUpdate,
                    onCheckUpdates = {
                        onRefreshAll()
                        showMessage(appResources.getString(R.string.msg_apps_refreshed))
                    },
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
                    selectedAppIds = selectedAppIds,
                    onToggleAppSelection = { appId ->
                        selectedAppIds = if (appId in selectedAppIds) {
                            selectedAppIds - appId
                        } else {
                            selectedAppIds + appId
                        }
                    },
                    onSelectAllFiltered = { ids ->
                        selectedAppIds = if (ids.isNotEmpty() && ids.all { it in selectedAppIds }) {
                            emptySet()
                        } else {
                            ids.toSet()
                        }
                    },
                    onClearSelection = { selectedAppIds = emptySet() },
                    onOpenBatchDialog = { showBatchActionDialog = true },
                    modifier = Modifier
                        .padding(innerPadding.withoutBottom()),
                )

                ManagerTab.APPEARANCE -> {
                    val savedAppearance = remember(appState.suiteAppearance) {
                        KrillionSuiteThemeStore.load(context)
                    }
                    SuiteAppearanceStudioScreen(
                        initialAppearance = savedAppearance,
                        onApply = { next, feedbackMessage ->
                            KrillionSuiteThemeStore.save(context, next)
                            showMessage(feedbackMessage)
                        },
                        onReset = {
                            KrillionSuiteThemeStore.save(context, KrillionSuiteAppearance.Default)
                            showMessage(appResources.getString(R.string.appearance_msg_reset))
                        },
                        modifier = Modifier.padding(innerPadding.withoutBottom()),
                    )
                }

                ManagerTab.BACKUPS -> BackupsScreen(
                    backups = backups,
                    cacheSizeBytes = cacheSizeBytes,
                    canInstallPackages = canInstallPackages,
                    isUniversalBusy = universalBusy,
                    onAllowInstall = { InternalApkInstaller.openInstallPermissionSettings(context) },
                    onExportUniversalBackup = { showExportPassDialog = true },
                    onRestoreUniversalBackup = {
                        importUniversalBackupLauncher.launch(arrayOf("*/*"))
                    },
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
                    modifier = Modifier.padding(innerPadding.withoutBottom()),
                )

                ManagerTab.HISTORY -> UpdateHistoryScreen(
                    githubRepo = githubRepo,
                    commitHistory = commitHistory,
                    updateResult = updateResult,
                    onRefresh = onRefreshHistory,
                    onConfigureRepo = { onShowRepoDialog(true) },
                    onOpenUrl = { url ->
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                            )
                        }.onFailure {
                            showMessage(appResources.getString(R.string.msg_cannot_open_browser))
                        }
                    },
                    modifier = Modifier.padding(innerPadding.withoutBottom()),
                )
            }
            }
        }
        }
    }
    }

    if (selectedApp != null) {
        val info = installedMap[selectedApp.packageName] ?: InstalledAppInfo(installed = false)
        val matched = matchedUpdates[selectedApp.id]
        val appInstallState = installState?.takeIf {
            it.appId == selectedApp.id || (matched != null && it.downloadUrl == matched.asset.downloadUrl)
        }
        val isAnyInstallBusy = downloadingUrl != null || installState?.isBusy == true
        AppDetailsSheet(
            app = selectedApp,
            info = info,
            matchedRelease = matched,
            isCheckingUpdates = updateResult is UpdateCheckResult.Loading,
            updateError = (updateResult as? UpdateCheckResult.Error)?.error,
            onRetryUpdates = onRefreshAll,
            isDownloading = matched != null && downloadingUrl == matched.asset.downloadUrl,
            downloadProgress = downloadProgress,
            installState = appInstallState,
            isAnyInstallBusy = isAnyInstallBusy,
            onDismiss = {
                onClearInstallState(selectedApp.id)
                onSelectAppId(null)
            },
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

    if (showExportPassDialog) {
        PassphraseDialog(
            title = appString(R.string.universal_export_pass_title),
            subtitle = appString(R.string.universal_export_pass_sub),
            confirmLabel = appString(R.string.btn_universal_export),
            allowEmpty = true,
            onDismiss = { showExportPassDialog = false },
            onConfirm = { pass ->
                showExportPassDialog = false
                pendingExportPassphrase = pass
                exportUniversalBackupLauncher.launch("krillion-suite-backup.krillion-backup")
            },
        )
    }

    pendingEncryptedRestoreBytes?.let { encBytes ->
        PassphraseDialog(
            title = appString(R.string.universal_restore_pass_title),
            subtitle = appString(R.string.universal_restore_pass_sub),
            confirmLabel = appString(R.string.btn_universal_restore),
            allowEmpty = false,
            onDismiss = { pendingEncryptedRestoreBytes = null },
            onConfirm = { pass ->
                pendingEncryptedRestoreBytes = null
                KrillionSuiteBackupArchive.readSuiteArchive(encBytes, pass)
                    .onSuccess { (_, snaps) -> pendingRestoreSnapshots = snaps }
                    .onFailure { err ->
                        showMessage(appResources.getString(R.string.msg_universal_backup_err, err.localizedMessage ?: ""))
                    }
            },
        )
    }

    pendingRestoreSnapshots?.let { snaps ->
        UniversalRestoreSelectDialog(
            snapshots = snaps,
            onDismiss = { pendingRestoreSnapshots = null },
            onConfirmRestore = { chosen ->
                pendingRestoreSnapshots = null
                coroutineScope.launch {
                    universalBusy = true
                    val (appsCount, filesCount) = UniversalSuiteBackupClient.restoreSnapshots(context, chosen)
                    universalBusy = false
                    showMessage(appResources.getString(R.string.msg_universal_restore_ok, appsCount, filesCount))
                }
            },
        )
    }

    if (showBatchActionDialog && selectedAppIds.isNotEmpty()) {
        val plan = remember(selectedAppIds, installedMap, matchedUpdates) {
            ManagerBatchEngine.buildBatchPlan(
                selectedIds = selectedAppIds,
                catalog = KrillionAppCatalog.allApps,
                installedMap = installedMap,
                matchedUpdates = matchedUpdates,
            )
        }
        val shizukuReady = remember(showBatchActionDialog) {
            KrillionShizukuBridge.refresh(context)
            KrillionShizukuBridge.isReady()
        }
        val bothCount = plan.installTargets.size + plan.updateTargets.size
        AlertDialog(
            onDismissRequest = { showBatchActionDialog = false },
            title = { Text(appString(R.string.batch_dialog_title, selectedAppIds.size)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = appString(
                            if (shizukuReady) R.string.batch_dialog_sub_shizuku else R.string.batch_dialog_sub_native,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = {
                            showBatchActionDialog = false
                            pendingBatchConfirm = BatchOperation.INSTALL
                        },
                        enabled = plan.installTargets.isNotEmpty(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(appString(R.string.batch_action_install_fmt, plan.installTargets.size))
                    }
                    Button(
                        onClick = {
                            showBatchActionDialog = false
                            pendingBatchConfirm = BatchOperation.UPDATE
                        },
                        enabled = plan.updateTargets.isNotEmpty(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Outlined.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(appString(R.string.batch_action_update_fmt, plan.updateTargets.size))
                    }
                    if (plan.installTargets.isNotEmpty() && plan.updateTargets.isNotEmpty()) {
                        OutlinedButton(
                            onClick = {
                                showBatchActionDialog = false
                                pendingBatchConfirm = BatchOperation.INSTALL_AND_UPDATE
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Outlined.InstallMobile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(appString(R.string.batch_action_install_update_fmt, bothCount))
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            showBatchActionDialog = false
                            pendingBatchConfirm = BatchOperation.UNINSTALL
                        },
                        enabled = plan.uninstallTargets.isNotEmpty(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(appString(R.string.batch_action_uninstall_fmt, plan.uninstallTargets.size))
                    }
                    if (plan.installTargets.isEmpty() && plan.updateTargets.isEmpty() && matchedUpdates.isEmpty()) {
                        Text(
                            text = appString(R.string.batch_hint_no_releases),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        TextButton(
                            onClick = {
                                onRefreshAll()
                                showMessage(appResources.getString(R.string.msg_apps_refreshed))
                            },
                        ) {
                            Text(appString(R.string.batch_action_check_updates))
                        }
                    }
                    if (plan.skippedSelfUninstall) {
                        Text(
                            text = appString(R.string.batch_hint_self_uninstall_skipped),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showBatchActionDialog = false }) {
                    Text(appString(com.krillion.core.designsystem.R.string.krillion_btn_cancel))
                }
            },
        )
    }

    pendingBatchConfirm?.let { op ->
        val plan = remember(selectedAppIds, installedMap, matchedUpdates) {
            ManagerBatchEngine.buildBatchPlan(
                selectedIds = selectedAppIds,
                catalog = KrillionAppCatalog.allApps,
                installedMap = installedMap,
                matchedUpdates = matchedUpdates,
            )
        }
        val names: List<String> = when (op) {
            BatchOperation.INSTALL -> plan.installTargets.map { rel ->
                KrillionAppCatalog.allApps.find { it.id == rel.appId }?.let { appResources.getString(it.nameRes) } ?: rel.appId
            }
            BatchOperation.UPDATE -> plan.updateTargets.map { rel ->
                KrillionAppCatalog.allApps.find { it.id == rel.appId }?.let { appResources.getString(it.nameRes) } ?: rel.appId
            }
            BatchOperation.INSTALL_AND_UPDATE -> (plan.installTargets + plan.updateTargets).map { rel ->
                KrillionAppCatalog.allApps.find { it.id == rel.appId }?.let { appResources.getString(it.nameRes) } ?: rel.appId
            }
            BatchOperation.UNINSTALL -> plan.uninstallTargets.map { spec ->
                appResources.getString(spec.nameRes)
            }
        }
        val previewNames = buildString {
            append(names.take(6).joinToString(", "))
            if (names.size > 6) append(" +${names.size - 6}")
        }
        val titleRes = when (op) {
            BatchOperation.INSTALL -> R.string.batch_confirm_install_title
            BatchOperation.UPDATE -> R.string.batch_confirm_update_title
            BatchOperation.INSTALL_AND_UPDATE -> R.string.batch_confirm_install_update_title
            BatchOperation.UNINSTALL -> R.string.batch_confirm_uninstall_title
        }
        KrillionConfirmDialog(
            title = appString(titleRes),
            message = appString(R.string.batch_confirm_msg_fmt, names.size, previewNames),
            onConfirm = {
                pendingBatchConfirm = null
                when (op) {
                    BatchOperation.INSTALL -> executeBatchInstallOrUpdate(plan.installTargets)
                    BatchOperation.UPDATE -> executeBatchInstallOrUpdate(plan.updateTargets)
                    BatchOperation.INSTALL_AND_UPDATE -> executeBatchInstallOrUpdate(plan.installTargets + plan.updateTargets)
                    BatchOperation.UNINSTALL -> executeBatchUninstall(plan.uninstallTargets)
                }
            },
            onDismiss = { pendingBatchConfirm = null },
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
    updateResult: UpdateCheckResult = UpdateCheckResult.Idle,
    downloadingUrl: String?,
    downloadProgress: Float,
    installState: AppInstallUiState? = null,
    batchUpdating: Boolean = false,
    batchProgressLabel: String? = null,
    onBatchUpdateAll: () -> Unit = {},
    onCheckUpdates: () -> Unit = {},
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
    selectedAppIds: Set<String> = emptySet(),
    onToggleAppSelection: (String) -> Unit = {},
    onSelectAllFiltered: (List<String>) -> Unit = {},
    onClearSelection: () -> Unit = {},
    onOpenBatchDialog: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val appResources = LocalAppResources.current
    val selectionMode = selectedAppIds.isNotEmpty()
    var searchQuery by remember { mutableStateOf("") }
    var showSearchDialog by remember { mutableStateOf(false) }
    val allApps = KrillionAppCatalog.allApps
    val installedCount = installedMap.values.count { it.installed }
    val pinned by pins()
    var group by rememberSaveable { mutableStateOf(0) }
    var state by rememberSaveable { mutableStateOf(0) }
    val groups = appString(R.string.catalog_group).split("/")
    val states = appString(R.string.catalog_status).split("/")
    val activeFilter = filters.firstOrNull { it.id == selectedFilterId }
    val filteredApps = remember(activeFilter, group, state, pinned, searchQuery, installedMap, matchedUpdates, appResources, gridSort.sortFieldId, gridSort.sortAscending) {
        val q = normalized(searchQuery)
        val matched = allApps.filter { app ->
            val info = installedMap[app.packageName]
            val matchedRelease = matchedUpdates[app.id]
            if (group != 0 && groupOf(app.id) != group) return@filter false
            val included = when (state) {
                1 -> info?.installed == true
                2 -> info?.installed != true
                3 -> matchedRelease?.status == AppUpdateStatus.UPDATE_AVAILABLE
                4 -> app.id in pinned
                else -> true
            }
            if (!included) return@filter false
            val matchesFilter = activeFilter == null ||
                ManagerFilterEngine.matches(app, info, matchedRelease, activeFilter)
            if (!matchesFilter) {
                false
            } else if (q.isEmpty()) {
                true
            } else {
                val name = appResources.getString(app.nameRes).lowercase()
                val desc = appResources.getString(app.descriptionRes).lowercase()
                val terms = normalized("$name $desc ${app.packageName} ${termsOf(app.id)} ${groups[groupOf(app.id)]}")
                q.split(" ").all { it in terms }
            }
        }
        val sorted = when (gridSort.sortFieldId) {
            "installed" -> matched.sortedByDescending { installedMap[it.packageName]?.installed == true }
            else -> matched.sortedBy { appResources.getString(it.nameRes).lowercase() }
        }
        (if (gridSort.sortAscending) sorted else sorted.reversed()).sortedByDescending { it.id in pinned }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = com.krillion.core.designsystem.components.krillionListPaddingWithDock(PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 84.dp)),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "summary_card") {
                val updatesCount = matchedUpdates.values.count { it.status == AppUpdateStatus.UPDATE_AVAILABLE }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ManagerSummaryCard(
                        installedCount = installedCount,
                        totalCount = allApps.size,
                    )
                    if (updatesCount > 0) {
                        Button(
                            onClick = onBatchUpdateAll,
                            enabled = !batchUpdating,
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Outlined.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = when {
                                    batchUpdating && !batchProgressLabel.isNullOrBlank() -> batchProgressLabel
                                    batchUpdating -> appString(R.string.btn_updating_all)
                                    else -> appString(R.string.btn_update_all_fmt, updatesCount)
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    } else {
                        OutlinedButton(
                            onClick = onCheckUpdates,
                            enabled = !batchUpdating,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Outlined.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = appString(
                                    if (batchUpdating) R.string.btn_updating_all else R.string.btn_update_all,
                                ),
                            )
                        }
                    }
                    if (!selectionMode) {
                        Text(
                            text = appString(R.string.batch_hint_long_press),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                    }
                    if (updateResult is UpdateCheckResult.Error && matchedUpdates.isEmpty()) {
                        val errText = when (val e = updateResult.error) {
                            UpdateError.InvalidFormat -> appString(R.string.err_repo_invalid)
                            is UpdateError.NotFound -> appString(R.string.err_repo_not_found, e.repoSlug)
                            is UpdateError.HttpError -> appString(R.string.err_github_http, e.code)
                            is UpdateError.NetworkError -> appString(R.string.err_github_network, e.detail ?: appString(R.string.err_unknown))
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = errText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(onClick = onCheckUpdates) {
                                    Text(appString(R.string.btn_try_again), maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }

            item(key = "catalog_filters") {
                Column {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        states.forEachIndexed { i, label ->
                            FilterChip(state == i, { state = i }, label = { Text(label) })
                        }
                    }
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        groups.forEachIndexed { i, label ->
                            FilterChip(group == i, { group = i }, label = { Text(label) })
                        }
                    }
                    if (group != 0 && filteredApps.isNotEmpty()) {
                        TextButton({ onSelectAllFiltered(filteredApps.map { it.id }) }) { Text(appString(R.string.catalog_choose)) }
                    }
                    if (filteredApps.isEmpty()) {
                        TextButton({ group = 0; state = 0; searchQuery = ""; onSelectFilter(null) }) { Text(appString(R.string.catalog_empty)) }
                    }
                }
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
                                val isSelected = app.id in selectedAppIds
                                @OptIn(ExperimentalFoundationApi::class)
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .combinedClickable(
                                            onClick = {
                                                if (selectionMode) onToggleAppSelection(app.id) else onAppClick(app)
                                            },
                                            onLongClick = { onToggleAppSelection(app.id) },
                                        ),
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLow
                                    },
                                    border = BorderStroke(
                                        if (isSelected) 1.5.dp else 1.dp,
                                        if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                    ),
                                ) {
                                    Box(modifier = Modifier.fillMaxWidth()) {
                                        if (selectionMode) {
                                            Icon(
                                                imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Outlined.CheckCircle,
                                                contentDescription = null,
                                                tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(6.dp)
                                                    .size(18.dp),
                                            )
                                        }
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(10.dp),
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
                val isSelected = app.id in selectedAppIds
                val cardInstallState = installState?.takeIf {
                    it.isBusy && (it.appId == app.id || (matched != null && it.downloadUrl == matched.asset.downloadUrl))
                }
                AppCatalogCard(
                    app = app,
                    info = info,
                    matchedRelease = matched,
                    isDownloading = (matched != null && downloadingUrl == matched.asset.downloadUrl) || cardInstallState != null,
                    downloadProgress = if (cardInstallState != null && cardInstallState.stage != AppInstallStage.DOWNLOADING) -1f else downloadProgress,
                    isSelected = isSelected,
                    selectionMode = selectionMode,
                    onClick = {
                        if (selectionMode) onToggleAppSelection(app.id) else onAppClick(app)
                    },
                    onLongClick = { onToggleAppSelection(app.id) },
                )
            }
        }
        }
        if (selectionMode) {
            val dockPad = LocalKrillionDockBottomPadding.current
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp)
                    .padding(bottom = dockPad + 12.dp)
                    .fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    IconButton(onClick = onClearSelection) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = appString(R.string.batch_cd_clear),
                        )
                    }
                    Text(
                        text = appString(R.string.batch_selected_count_fmt, selectedAppIds.size),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { onSelectAllFiltered(filteredApps.map { it.id }) }) {
                        Icon(
                            imageVector = Icons.Outlined.SelectAll,
                            contentDescription = appString(R.string.batch_cd_select_all),
                        )
                    }
                    Button(
                        onClick = onOpenBatchDialog,
                        enabled = !batchUpdating,
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    ) {
                        Text(appString(R.string.batch_btn_actions))
                    }
                }
            }
        } else {
            KrillionExpandableSearchFab(
                expanded = showSearchDialog,
                query = searchQuery,
                placeholder = appString(R.string.hint_search_apps),
                onExpandedChange = { showSearchDialog = it },
                onQueryChange = { searchQuery = it },
                modifier = Modifier.align(Alignment.BottomEnd).padding(
                    end = if (showSearchDialog) 0.dp else 16.dp,
                    bottom = if (showSearchDialog) 0.dp else 16.dp,
                ),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ManagerSummaryCard(
    installedCount: Int,
    totalCount: Int,
) {
    val sem = LocalKrillionSemanticColors.current
    val isDark = LocalKrillionIsDark.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 6.dp),
    ) {
        Image(
            painter = painterResource(
                id = if (isDark) R.drawable.ic_krillion_logo else R.drawable.ic_krillion_logo_light,
            ),
            contentDescription = appString(R.string.cd_krillion_logo),
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(14.dp)),
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = appString(R.string.summary_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = appString(R.string.summary_installed_count, installedCount, totalCount),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                KrillionBadge(
                    text = "$installedCount/$totalCount",
                    accentColor = if (installedCount == totalCount) sem.success else MaterialTheme.colorScheme.primary,
                    showDot = true,
                )
                KrillionBadge(
                    text = "v${BuildConfig.VERSION_NAME}",
                    highlighted = true,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun AppCatalogCard(
    app: KrillionAppSpec,
    info: InstalledAppInfo,
    matchedRelease: MatchedAppRelease?,
    isDownloading: Boolean,
    downloadProgress: Float,
    isSelected: Boolean = false,
    selectionMode: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
) {
    val sem = LocalKrillionSemanticColors.current
    val cardShape = RoundedCornerShape(LocalKrillionSuiteAppearance.current.cardCornerRadiusDp.dp)
    val hasUpdate = matchedRelease?.status == AppUpdateStatus.UPDATE_AVAILABLE
    val isAvailableToInstall = matchedRelease?.status == AppUpdateStatus.NOT_INSTALLED_AVAILABLE
    val stripeColor = when {
        isSelected -> MaterialTheme.colorScheme.primary
        hasUpdate -> sem.warning
        info.installed -> MaterialTheme.colorScheme.primary
        else -> null
    }

    KrillionBundledCard(
        onClick = null,
        selected = isSelected,
        accentStripeColor = stripeColor,
        containerColor = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        shape = cardShape,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
        modifier = Modifier
            .clip(cardShape)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            KrillionIconBadge(
                icon = app.icon,
                tint = if (info.installed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                size = 44.dp,
                iconSize = 22.dp,
            )

            Spacer(modifier = Modifier.width(14.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(
                    text = appString(app.nameRes),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = appString(app.descriptionRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    KrillionBadge(
                        text = if (info.installed) {
                            "v${info.versionName ?: "?"}"
                        } else {
                            appString(R.string.status_not_installed)
                        },
                        accentColor = if (info.installed) MaterialTheme.colorScheme.primary else null,
                        showDot = info.installed,
                    )
                    if (hasUpdate) {
                        KrillionBadge(
                            text = appString(R.string.status_update_available, matchedRelease.releaseTag),
                            accentColor = sem.warning,
                            showDot = true,
                        )
                    } else if (isAvailableToInstall) {
                        KrillionBadge(
                            text = appString(R.string.btn_install_apk),
                            accentColor = sem.info,
                            showDot = true,
                        )
                    }
                }
            }
            if (selectionMode) {
                Spacer(modifier = Modifier.width(10.dp))
                Icon(
                    imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Outlined.CheckCircle,
                    contentDescription = null,
                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        if (isDownloading) {
            DownloadProgressRow(
                progress = downloadProgress,
                modifier = Modifier.padding(top = 10.dp),
            )
        }
    }
}

@Composable
internal fun DownloadProgressRow(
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
    updateError: UpdateError? = null,
    onRetryUpdates: () -> Unit = {},
    isDownloading: Boolean,
    downloadProgress: Float,
    installState: AppInstallUiState? = null,
    isAnyInstallBusy: Boolean = isDownloading,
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
                InfoBadge(appString(R.string.catalog_group).split("/")[groupOf(app.id)])
                InfoBadge(appString(when (app.id) {
                    "weather", "email" -> R.string.catalog_net
                    "manager", "reader", "music", "vpn", "files", "maps", "messages", "appmanager" -> R.string.badge_optional_network
                    else -> R.string.badge_offline
                }))
                if (app.id in setOf("appmanager", "freezer", "systemtools", "automations", "vpn", "manager")) InfoBadge(appString(R.string.catalog_tools))
                if (app.id in setOf("appmanager", "freezer", "systemtools")) InfoBadge(appString(R.string.catalog_root))
            }
            if (info.installed && app.id in UniversalSuiteBackupClient.legacy) {
                val ctx = LocalContext.current
                val scope = rememberCoroutineScope()
                val old = UniversalSuiteBackupClient.legacy.getValue(app.id).first
                val oldInstalled = remember(old) { runCatching { ctx.packageManager.getPackageInfo("com.krillion.$old", 0) }.isSuccess }
                var status by remember { mutableStateOf(0) }
                if (oldInstalled) {
                    TextButton(onClick = {
                        scope.launch {
                            status = if (runCatching { UniversalSuiteBackupClient.migrate(ctx, app) }.getOrDefault(false))
                                R.string.migration_ok else R.string.migration_no
                        }
                    }) { Text(appString(R.string.migration)) }
                    if (status != 0) Text(appString(status))
                }
            }
            val favorites by pins()
            val prefs = LocalContext.current.getSharedPreferences("catalog", Context.MODE_PRIVATE)
            FilterChip(app.id in favorites, {
                val next = if (app.id in favorites) favorites - app.id else favorites + app.id
                prefs.edit().putStringSet("pins", next).apply()
            }, label = { Text(appString(R.string.catalog_pin)) })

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

            val effectiveInstallState = installState ?: if (isDownloading && matchedRelease != null) {
                AppInstallUiState(
                    appId = app.id,
                    downloadUrl = matchedRelease.asset.downloadUrl,
                    stage = AppInstallStage.DOWNLOADING,
                    progress = downloadProgress,
                )
            } else {
                null
            }
            if (effectiveInstallState != null) {
                Spacer(modifier = Modifier.height(14.dp))
                AppInstallStatusCard(state = effectiveInstallState)
            }

            Spacer(modifier = Modifier.height(18.dp))
            val thisAppBusy = effectiveInstallState?.isBusy == true
            val busyButtonText = when (effectiveInstallState?.stage) {
                AppInstallStage.DOWNLOADING -> appString(R.string.btn_downloading_apk)
                AppInstallStage.INSTALLING_SHIZUKU, AppInstallStage.INSTALLING_NATIVE -> appString(R.string.btn_installing_apk)
                else -> null
            }
            if (matchedRelease != null && (!info.installed || matchedRelease.status == AppUpdateStatus.UPDATE_AVAILABLE)) {
                val sizeLabel = ReleaseUpdateMatcher.formatSize(matchedRelease.asset.sizeBytes)
                Button(
                    onClick = { onInstallMatched(matchedRelease) },
                    enabled = !isAnyInstallBusy,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        busyButtonText ?: if (matchedRelease.status == AppUpdateStatus.UPDATE_AVAILABLE) {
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
                    enabled = !isAnyInstallBusy,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(busyButtonText ?: appString(R.string.btn_reinstall_apk, matchedRelease.releaseTag))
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
                if (!isCheckingUpdates && updateError != null) {
                    val errText = when (updateError) {
                        UpdateError.InvalidFormat -> appString(R.string.err_repo_invalid)
                        is UpdateError.NotFound -> appString(R.string.err_repo_not_found, updateError.repoSlug)
                        is UpdateError.HttpError -> appString(R.string.err_github_http, updateError.code)
                        is UpdateError.NetworkError -> appString(R.string.err_github_network, updateError.detail ?: appString(R.string.err_unknown))
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = errText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                        OutlinedButton(
                            onClick = onRetryUpdates,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(appString(R.string.btn_try_again))
                        }
                    }
                } else {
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
}

@Composable
private fun AppInstallStatusCard(state: AppInstallUiState) {
    val sem = LocalKrillionSemanticColors.current
    val accent = when (state.stage) {
        AppInstallStage.INSTALLED_SILENT -> sem.success
        AppInstallStage.FAILED -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.primary
    }
    val downloadedLabel = ReleaseUpdateMatcher.formatSize(state.downloadedBytes)
    val totalLabel = if (state.totalBytes > 0L) ReleaseUpdateMatcher.formatSize(state.totalBytes) else null

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            when (state.stage) {
                AppInstallStage.DOWNLOADING -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = appString(R.string.install_stage_downloading),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = accent,
                        )
                        val bytesText = if (totalLabel != null) "$downloadedLabel / $totalLabel" else downloadedLabel
                        if (state.downloadedBytes > 0L || totalLabel != null) {
                            Text(
                                text = bytesText,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    DownloadProgressRow(progress = state.progress)
                }

                AppInstallStage.INSTALLING_SHIZUKU -> {
                    Text(
                        text = appString(R.string.install_stage_downloaded_fmt, downloadedLabel),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = appString(R.string.install_stage_installing_shizuku),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = accent,
                    )
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }

                AppInstallStage.INSTALLING_NATIVE -> {
                    Text(
                        text = appString(R.string.install_stage_downloaded_fmt, downloadedLabel),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = appString(R.string.install_stage_installing_native),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = accent,
                    )
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }

                AppInstallStage.LAUNCHED_NATIVE -> {
                    Text(
                        text = appString(R.string.install_stage_downloaded_fmt, downloadedLabel),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = appString(R.string.install_stage_launched_native),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = accent,
                    )
                }

                AppInstallStage.INSTALLED_SILENT -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(20.dp),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = appString(R.string.install_stage_installed_silent),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = accent,
                            )
                            state.sha256?.let { digest ->
                                Text(
                                    text = appString(R.string.install_stage_sha_fmt, digest.take(12)),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                AppInstallStage.SELF_UPDATE_SCHEDULED -> {
                    Text(
                        text = appString(R.string.msg_self_update_scheduled),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = accent,
                    )
                }

                AppInstallStage.FAILED -> {
                    val msg = if (state.errorDetail == "INSTALL_FAILED_UPDATE_INCOMPATIBLE") {
                        appString(R.string.msg_signature_mismatch)
                    } else {
                        appString(R.string.msg_download_failed, state.errorDetail.orEmpty())
                    }
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = accent,
                    )
                }
            }
        }
    }
}

@Composable
internal fun InfoBadge(text: String) {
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
internal fun InstallPermissionBanner(onAllowClick: () -> Unit) {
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
