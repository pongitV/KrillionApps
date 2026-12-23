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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.krillion.core.designsystem.app.KrillionActivity
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.manager.data.ApkBackupEntry
import com.krillion.manager.data.AppBackupManager
import com.krillion.manager.data.DEFAULT_GITHUB_REPO
import com.krillion.manager.data.GitHubUpdateChecker
import com.krillion.manager.data.InstalledAppsInspector
import com.krillion.manager.data.InternalApkInstaller
import com.krillion.manager.data.ManagerFiltersRepository
import com.krillion.manager.data.ManagerPreferencesRepository
import com.krillion.manager.data.ReleaseUpdateMatcher
import com.krillion.manager.data.UpdateCheckResult
import com.krillion.manager.model.KrillionAppCatalog
import kotlinx.coroutines.launch
import java.io.File

/**
 * Activity principal do Krillion Manager gerenciando catálogo, instalador interno e backups locais.
 */
class MainActivity : KrillionActivity() {
    @Composable
    override fun KrillionContent(
        appState: KrillionAppState,
        hostContent: @Composable (@Composable () -> Unit) -> Unit,
    ) {
        val managerRepository = remember { ManagerPreferencesRepository(applicationContext) }
        val filtersRepository = remember { ManagerFiltersRepository(applicationContext) }
        val catalogFilters by filtersRepository.filters.collectAsStateWithLifecycle()
        val githubRepo by managerRepository.githubRepo
            .collectAsStateWithLifecycle(initialValue = DEFAULT_GITHUB_REPO)
        val autoDeleteApkAfterInstall by managerRepository.autoDeleteApkAfterInstall
            .collectAsStateWithLifecycle(initialValue = true)
        val latestAutoDelete by rememberUpdatedState(autoDeleteApkAfterInstall)
        val coroutineScope = rememberCoroutineScope()

        // Estados elevados acima do hostContent para sincronizar as camadas da transição líquida
        var selectedTab by rememberSaveable { mutableStateOf(ManagerTab.APPS) }
        var selectedFilterId by rememberSaveable { mutableStateOf<String?>(null) }
        var selectedAppId by rememberSaveable { mutableStateOf<String?>(null) }
        var showSettingsScreen by rememberSaveable { mutableStateOf(false) }
        var showRepoDialog by rememberSaveable { mutableStateOf(false) }

        var installedMap by remember {
            mutableStateOf(
                InstalledAppsInspector.inspectAll(applicationContext, KrillionAppCatalog.allApps),
            )
        }
        var updateResult by remember {
            mutableStateOf<UpdateCheckResult>(
                if (githubRepo.isBlank()) UpdateCheckResult.RepoNotConfigured else UpdateCheckResult.Idle,
            )
        }
        var backups by remember { mutableStateOf<List<ApkBackupEntry>>(emptyList()) }
        var cacheSizeBytes by remember {
            mutableLongStateOf(InternalApkInstaller.getDownloadCacheSizeBytes(applicationContext))
        }
        var canInstallPackages by remember {
            mutableStateOf(InternalApkInstaller.canRequestPackageInstalls(applicationContext))
        }
        var downloadingUrl by remember { mutableStateOf<String?>(null) }
        var downloadProgress by remember { mutableFloatStateOf(0f) }
        var pendingDownload by remember { mutableStateOf<Pair<String, String>?>(null) }
        var pendingLocalCachedApk by remember { mutableStateOf<File?>(null) }
        val latestDownloadingUrl by rememberUpdatedState(downloadingUrl)

        fun startDownload(
            url: String,
            fileName: String,
            onFeedback: (launched: Boolean, sha256: String?, error: String?) -> Unit,
        ) {
            if (downloadingUrl != null) return
            downloadingUrl = url
            downloadProgress = 0f
            coroutineScope.launch {
                val result = InternalApkInstaller.downloadApk(
                    context = applicationContext,
                    downloadUrl = url,
                    fileName = fileName,
                    onProgress = { progress -> downloadProgress = progress },
                )
                downloadingUrl = null
                cacheSizeBytes = InternalApkInstaller.getDownloadCacheSizeBytes(applicationContext)
                result.onSuccess { downloaded ->
                    val launched = InternalApkInstaller.launchInstaller(applicationContext, downloaded.file)
                    onFeedback(launched, downloaded.sha256, null)
                }.onFailure { err ->
                    onFeedback(false, null, err.localizedMessage ?: "error")
                }
            }
        }

        fun refreshState() {
            installedMap = InstalledAppsInspector.inspectAll(
                applicationContext,
                KrillionAppCatalog.allApps,
            )
            val nowCanInstall = InternalApkInstaller.canRequestPackageInstalls(applicationContext)
            canInstallPackages = nowCanInstall
            cacheSizeBytes = InternalApkInstaller.getDownloadCacheSizeBytes(applicationContext)
            coroutineScope.launch {
                backups = AppBackupManager.listBackups(applicationContext)
            }
            val queued = pendingDownload
            if (nowCanInstall && queued != null && downloadingUrl == null) {
                pendingDownload = null
                startDownload(queued.first, queued.second) { launched, sha256, error ->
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
        }

        fun triggerUpdateCheck(repoOverride: String = githubRepo) {
            if (repoOverride.isBlank()) {
                updateResult = UpdateCheckResult.RepoNotConfigured
                return
            }
            updateResult = UpdateCheckResult.Loading
            coroutineScope.launch {
                updateResult = GitHubUpdateChecker.checkReleases(repoOverride)
            }
        }

        LaunchedEffect(Unit) {
            backups = AppBackupManager.listBackups(applicationContext)
        }

        LaunchedEffect(githubRepo) {
            if (githubRepo.isNotBlank()) {
                triggerUpdateCheck(githubRepo)
            } else {
                updateResult = UpdateCheckResult.RepoNotConfigured
            }
        }

        LaunchedEffect(autoDeleteApkAfterInstall) {
            if (autoDeleteApkAfterInstall && downloadingUrl == null) {
                val freed = InternalApkInstaller.deleteCachedApksForPackage(
                    applicationContext,
                    applicationContext.packageName,
                    KrillionAppCatalog.allApps,
                )
                if (freed > 0L) {
                    cacheSizeBytes = InternalApkInstaller.getDownloadCacheSizeBytes(applicationContext)
                }
            }
        }

        // Atualiza imediatamente a detecção de apps quando qualquer pacote é instalado/atualizado/removido
        DisposableEffect(Unit) {
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(context: Context?, intent: Intent?) {
                    val action = intent?.action
                    if (latestAutoDelete && latestDownloadingUrl == null &&
                        (action == Intent.ACTION_PACKAGE_ADDED || action == Intent.ACTION_PACKAGE_REPLACED)
                    ) {
                        val installedPkg = intent.data?.schemeSpecificPart.orEmpty()
                        if (installedPkg.isNotBlank()) {
                            InternalApkInstaller.deleteCachedApksForPackage(
                                applicationContext,
                                installedPkg,
                                KrillionAppCatalog.allApps,
                            )
                        }
                        pendingLocalCachedApk?.let { cachedFile ->
                            InternalApkInstaller.deleteCachedFile(applicationContext, cachedFile)
                            pendingLocalCachedApk = null
                        }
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
                onCreateFilter = filtersRepository::addFilter,
                onUpdateFilter = filtersRepository::updateFilter,
                onDeleteFilter = { id ->
                    if (selectedFilterId == id) selectedFilterId = null
                    filtersRepository.deleteFilter(id)
                },
                onMoveFilter = filtersRepository::moveFilter,
                onResetFilters = {
                    selectedFilterId = null
                    filtersRepository.resetDefaults()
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
                backups = backups,
                cacheSizeBytes = cacheSizeBytes,
                autoDeleteApkAfterInstall = autoDeleteApkAfterInstall,
                canInstallPackages = canInstallPackages,
                downloadingUrl = downloadingUrl,
                downloadProgress = downloadProgress,
                onRefreshAll = {
                    refreshState()
                    if (githubRepo.isNotBlank()) {
                        triggerUpdateCheck(githubRepo)
                    }
                },
                onCheckUpdates = {
                    selectedTab = ManagerTab.UPDATES
                    triggerUpdateCheck()
                },
                onSaveGithubRepo = { newRepo ->
                    coroutineScope.launch {
                        managerRepository.setGithubRepo(newRepo)
                        updateResult = if (newRepo.isBlank()) {
                            UpdateCheckResult.RepoNotConfigured
                        } else {
                            UpdateCheckResult.Idle
                        }
                    }
                },
                onDownloadAndInstall = { url, fileName, onFeedback ->
                    if (!InternalApkInstaller.canRequestPackageInstalls(applicationContext)) {
                        pendingDownload = url to fileName
                        Toast.makeText(
                            applicationContext,
                            getString(R.string.msg_grant_install_permission),
                            Toast.LENGTH_LONG,
                        ).show()
                        InternalApkInstaller.openInstallPermissionSettings(applicationContext)
                        return@KrillionManagerApp
                    }
                    startDownload(url, fileName, onFeedback)
                },
                onBackupApp = { spec, onDone ->
                    val info = installedMap[spec.packageName]
                    if (info == null || !info.installed) {
                        onDone(false, null)
                        return@KrillionManagerApp
                    }
                    coroutineScope.launch {
                        val res = AppBackupManager.backupInstalledApk(applicationContext, spec, info)
                        backups = AppBackupManager.listBackups(applicationContext)
                        onDone(res.isSuccess, res.getOrNull()?.file?.name)
                    }
                },
                onBackupAllInstalled = { onDone ->
                    coroutineScope.launch {
                        val count = AppBackupManager.backupAllInstalled(
                            context = applicationContext,
                            apps = KrillionAppCatalog.allApps,
                            installedMap = installedMap,
                        )
                        backups = AppBackupManager.listBackups(applicationContext)
                        onDone(count)
                    }
                },
                onInstallLocalApkFile = { file, onLaunched ->
                    if (!InternalApkInstaller.canRequestPackageInstalls(applicationContext)) {
                        InternalApkInstaller.openInstallPermissionSettings(applicationContext)
                        onLaunched(false)
                    } else {
                        pendingLocalCachedApk = if (InternalApkInstaller.isInsideDownloadCache(applicationContext, file)) {
                            file
                        } else {
                            null
                        }
                        val ok = InternalApkInstaller.launchInstaller(applicationContext, file)
                        if (!ok) pendingLocalCachedApk = null
                        onLaunched(ok)
                    }
                },
                onSetAutoDeleteApk = { enabled ->
                    coroutineScope.launch {
                        managerRepository.setAutoDeleteApkAfterInstall(enabled)
                    }
                },
                onDeleteBackup = { entry ->
                    AppBackupManager.deleteBackup(entry.file)
                    coroutineScope.launch {
                        backups = AppBackupManager.listBackups(applicationContext)
                    }
                },
                onClearCache = { onDone ->
                    val cleared = InternalApkInstaller.clearDownloadCache(applicationContext)
                    cacheSizeBytes = InternalApkInstaller.getDownloadCacheSizeBytes(applicationContext)
                    onDone(cleared)
                },
            )
        }
    }
}
