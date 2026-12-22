package com.krillion.manager

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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

        fun refreshState() {
            installedMap = InstalledAppsInspector.inspectAll(
                applicationContext,
                KrillionAppCatalog.allApps,
            )
            canInstallPackages = InternalApkInstaller.canRequestPackageInstalls(applicationContext)
            cacheSizeBytes = InternalApkInstaller.getDownloadCacheSizeBytes(applicationContext)
            coroutineScope.launch {
                backups = AppBackupManager.listBackups(applicationContext)
            }
        }

        LaunchedEffect(Unit) {
            backups = AppBackupManager.listBackups(applicationContext)
        }

        LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
            refreshState()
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
                canInstallPackages = canInstallPackages,
                downloadingUrl = downloadingUrl,
                downloadProgress = downloadProgress,
                onRefreshAll = ::refreshState,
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
                        InternalApkInstaller.openInstallPermissionSettings(applicationContext)
                        return@KrillionManagerApp
                    }
                    if (downloadingUrl != null) return@KrillionManagerApp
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
                            onFeedback(false, null, err.localizedMessage)
                        }
                    }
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
                        val ok = InternalApkInstaller.launchInstaller(applicationContext, file)
                        onLaunched(ok)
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
