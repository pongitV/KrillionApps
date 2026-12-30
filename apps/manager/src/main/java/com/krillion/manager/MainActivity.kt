package com.krillion.manager

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.krillion.core.common.shizuku.KrillionShizukuBridge
import com.krillion.core.designsystem.app.KrillionActivity
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.manager.data.InternalApkInstaller
import com.krillion.manager.data.ReleaseUpdateMatcher
import com.krillion.manager.data.UpdateCheckResult
import com.krillion.manager.model.KrillionAppCatalog

/**
 * Activity principal do Krillion Manager delegando estado e operações ao [ManagerViewModel].
 */
class MainActivity : KrillionActivity() {
    @Composable
    override fun KrillionContent(
        appState: KrillionAppState,
        hostContent: @Composable (@Composable () -> Unit) -> Unit,
    ) {
        val vm: ManagerViewModel = viewModel()
        val catalogFilters by vm.filtersRepository.filters.collectAsStateWithLifecycle()
        val githubRepo by vm.githubRepo.collectAsStateWithLifecycle()
        val autoDeleteApkAfterInstall by vm.autoDeleteApkAfterInstall.collectAsStateWithLifecycle()
        val installedMap by vm.installedMap.collectAsStateWithLifecycle()
        val updateResult by vm.updateResult.collectAsStateWithLifecycle()
        val commitHistory by vm.commitHistory.collectAsStateWithLifecycle()
        val backups by vm.backups.collectAsStateWithLifecycle()
        val cacheSizeBytes by vm.cacheSizeBytes.collectAsStateWithLifecycle()
        val canInstallPackages by vm.canInstallPackages.collectAsStateWithLifecycle()
        val downloadingUrl by vm.downloadingUrl.collectAsStateWithLifecycle()
        val downloadProgress by vm.downloadProgress.collectAsStateWithLifecycle()
        val installState by vm.installState.collectAsStateWithLifecycle()

        val latestAutoDelete by rememberUpdatedState(autoDeleteApkAfterInstall)
        val latestDownloadingUrl by rememberUpdatedState(downloadingUrl)

        var selectedTab by rememberSaveable { mutableStateOf(ManagerTab.APPS) }
        var selectedFilterId by rememberSaveable { mutableStateOf<String?>(null) }
        var selectedAppId by rememberSaveable { mutableStateOf<String?>(null) }
        var showSettingsScreen by rememberSaveable { mutableStateOf(false) }
        var showRepoDialog by rememberSaveable { mutableStateOf(false) }

        fun refreshState() {
            vm.refreshAllState { launched, sha256, error ->
                val msg = when {
                    error != null -> getString(R.string.msg_download_failed, error)
                    launched && sha256 != null -> getString(R.string.msg_sha256_verified, sha256.take(12))
                    !launched -> getString(R.string.msg_installer_failed)
                    else -> null
                }
                if (msg != null) {
                    Toast.makeText(applicationContext, msg, Toast.LENGTH_LONG).show()
                }
            }
        }

        LaunchedEffect(Unit) {
            KrillionShizukuBridge.init(applicationContext)
        }

        LaunchedEffect(githubRepo) {
            vm.triggerUpdateCheck(githubRepo)
            vm.triggerCommitHistoryFetch(githubRepo)
        }

        LaunchedEffect(autoDeleteApkAfterInstall) {
            vm.cleanupSelfCacheIfEnabled()
        }

        DisposableEffect(Unit) {
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(context: Context?, intent: Intent?) {
                    val action = intent?.action
                    if (latestAutoDelete && latestDownloadingUrl == null &&
                        (action == Intent.ACTION_PACKAGE_ADDED || action == Intent.ACTION_PACKAGE_REPLACED)
                    ) {
                        vm.cleanupInstalledPackageCache(intent.data?.schemeSpecificPart.orEmpty())
                    }
                    refreshState()
                }
            }
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_PACKAGE_ADDED)
                addAction(Intent.ACTION_PACKAGE_REPLACED)
                addAction(Intent.ACTION_PACKAGE_REMOVED)
                addDataScheme("package")
            }
            ContextCompat.registerReceiver(
                applicationContext,
                receiver,
                filter,
                ContextCompat.RECEIVER_EXPORTED,
            )
            onDispose { runCatching { applicationContext.unregisterReceiver(receiver) } }
        }

        LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
            KrillionShizukuBridge.refresh(applicationContext)
            refreshState()
        }

        val matchedUpdates = remember(installedMap, updateResult) {
            val releases = (updateResult as? UpdateCheckResult.Success)?.releases ?: emptyList()
            ReleaseUpdateMatcher.computeMatchedUpdates(
                apps = KrillionAppCatalog.allApps,
                installedMap = installedMap,
                releases = releases,
            )
        }

        hostContent {
            KrillionManagerApp(
                appState = appState,
                githubRepo = githubRepo,
                selectedTab = selectedTab,
                onSelectTab = { selectedTab = it },
                catalogFilters = catalogFilters,
                selectedFilterId = selectedFilterId,
                onSelectFilter = { selectedFilterId = it },
                onCreateFilter = vm.filtersRepository::addFilter,
                onUpdateFilter = vm.filtersRepository::updateFilter,
                onDeleteFilter = { id ->
                    if (selectedFilterId == id) selectedFilterId = null
                    vm.filtersRepository.deleteFilter(id)
                },
                onMoveFilter = vm.filtersRepository::moveFilter,
                onResetFilters = {
                    selectedFilterId = null
                    vm.filtersRepository.resetDefaults()
                },
                selectedAppId = selectedAppId,
                onSelectAppId = { selectedAppId = it },
                showSettingsScreen = showSettingsScreen,
                onShowSettingsScreen = { showSettingsScreen = it },
                showRepoDialog = showRepoDialog,
                onShowRepoDialog = { showRepoDialog = it },
                installedMap = installedMap,
                matchedUpdates = matchedUpdates,
                updateResult = updateResult,
                commitHistory = commitHistory,
                backups = backups,
                cacheSizeBytes = cacheSizeBytes,
                autoDeleteApkAfterInstall = autoDeleteApkAfterInstall,
                canInstallPackages = canInstallPackages,
                downloadingUrl = downloadingUrl,
                downloadProgress = downloadProgress,
                installState = installState,
                onClearInstallState = vm::clearInstallStateIfNotBusy,
                onRefreshAll = {
                    refreshState()
                    if (githubRepo.isNotBlank()) {
                        vm.triggerUpdateCheck(githubRepo)
                        vm.triggerCommitHistoryFetch(githubRepo)
                    }
                },
                onRefreshHistory = {
                    if (githubRepo.isNotBlank()) {
                        vm.triggerUpdateCheck(githubRepo)
                        vm.triggerCommitHistoryFetch(githubRepo)
                    }
                },
                onSaveGithubRepo = vm::saveGithubRepo,
                onDownloadAndInstall = { url, fileName, onFeedback ->
                    val shizukuReady = KrillionShizukuBridge.isReady()
                    if (!shizukuReady && !InternalApkInstaller.canRequestPackageInstalls(applicationContext)) {
                        vm.pendingDownload = url to fileName
                        Toast.makeText(
                            applicationContext,
                            getString(R.string.msg_grant_install_permission),
                            Toast.LENGTH_LONG,
                        ).show()
                        InternalApkInstaller.openInstallPermissionSettings(applicationContext)
                        return@KrillionManagerApp
                    }
                    vm.startDownload(url, fileName, onFeedback)
                },
                onBackupApp = vm::backupApp,
                onBackupAllInstalled = vm::backupAllInstalled,
                onInstallLocalApkFile = { file, onLaunched ->
                    if (KrillionShizukuBridge.isReady()) {
                        vm.installLocalApk(file) { outcome ->
                            if (!outcome.ok && outcome.errorDetail == "INSTALL_FAILED_UPDATE_INCOMPATIBLE") {
                                Toast.makeText(
                                    applicationContext,
                                    getString(R.string.msg_signature_mismatch),
                                    Toast.LENGTH_LONG,
                                ).show()
                            }
                            onLaunched(outcome.ok)
                        }
                    } else if (!InternalApkInstaller.canRequestPackageInstalls(applicationContext)) {
                        InternalApkInstaller.openInstallPermissionSettings(applicationContext)
                        onLaunched(false)
                    } else {
                        vm.pendingLocalCachedApk = if (InternalApkInstaller.isInsideDownloadCache(applicationContext, file)) {
                            file
                        } else {
                            null
                        }
                        val ok = InternalApkInstaller.launchInstaller(applicationContext, file)
                        if (!ok) vm.pendingLocalCachedApk = null
                        onLaunched(ok)
                    }
                },
                onSetAutoDeleteApk = vm::setAutoDeleteApkAfterInstall,
                onDeleteBackup = vm::deleteBackup,
                onClearCache = vm::clearCache,
            )
        }
    }
}
