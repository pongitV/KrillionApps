package com.krillion.manager

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.krillion.core.common.shizuku.KrillionShizukuBridge
import com.krillion.manager.data.ApkBackupEntry
import com.krillion.manager.data.AppBackupManager
import com.krillion.manager.data.AppInstallStage
import com.krillion.manager.data.AppInstallUiState
import com.krillion.manager.data.CommitHistoryResult
import com.krillion.manager.data.DEFAULT_GITHUB_REPO
import com.krillion.manager.data.GitHubHistoryClient
import com.krillion.manager.data.GitHubUpdateChecker
import com.krillion.manager.data.InstalledAppInfo
import com.krillion.manager.data.InstalledAppsInspector
import com.krillion.manager.data.InternalApkInstaller
import com.krillion.manager.data.ManagerFiltersRepository
import com.krillion.manager.data.ManagerPreferencesRepository
import com.krillion.manager.data.UpdateCheckResult
import com.krillion.manager.model.KrillionAppCatalog
import com.krillion.manager.model.KrillionAppSpec
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

/**
 * ViewModel for Krillion Manager owning installed app inspection, GitHub update checks,
 * APK downloads, and local backup state across configuration changes.
 */
class ManagerViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    val preferencesRepository = ManagerPreferencesRepository(appContext)
    val filtersRepository = ManagerFiltersRepository(appContext)

    val githubRepo: StateFlow<String> = preferencesRepository.githubRepo
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DEFAULT_GITHUB_REPO)

    val autoDeleteApkAfterInstall: StateFlow<Boolean> = preferencesRepository.autoDeleteApkAfterInstall
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    private val _installedMap = MutableStateFlow(
        InstalledAppsInspector.inspectAll(appContext, KrillionAppCatalog.allApps),
    )
    val installedMap: StateFlow<Map<String, InstalledAppInfo>> = _installedMap.asStateFlow()

    private val _updateResult = MutableStateFlow<UpdateCheckResult>(
        GitHubUpdateChecker.loadCachedReleases(appContext).let { cached ->
            if (cached.isNotEmpty()) UpdateCheckResult.Success(cached) else UpdateCheckResult.Idle
        },
    )
    val updateResult: StateFlow<UpdateCheckResult> = _updateResult.asStateFlow()

    private val _commitHistory = MutableStateFlow<CommitHistoryResult>(
        GitHubHistoryClient.loadCachedCommits(appContext).let { cached ->
            if (cached.isNotEmpty()) CommitHistoryResult.Success(cached, fromCache = true) else CommitHistoryResult.Idle
        },
    )
    val commitHistory: StateFlow<CommitHistoryResult> = _commitHistory.asStateFlow()

    private val _backups = MutableStateFlow<List<ApkBackupEntry>>(emptyList())
    val backups: StateFlow<List<ApkBackupEntry>> = _backups.asStateFlow()

    private val _cacheSizeBytes = MutableStateFlow(
        InternalApkInstaller.getDownloadCacheSizeBytes(appContext),
    )
    val cacheSizeBytes: StateFlow<Long> = _cacheSizeBytes.asStateFlow()

    private val _canInstallPackages = MutableStateFlow(
        InternalApkInstaller.canRequestPackageInstalls(appContext),
    )
    val canInstallPackages: StateFlow<Boolean> = _canInstallPackages.asStateFlow()

    private val _downloadingUrl = MutableStateFlow<String?>(null)
    val downloadingUrl: StateFlow<String?> = _downloadingUrl.asStateFlow()

    private val _downloadProgress = MutableStateFlow(0f)
    val downloadProgress: StateFlow<Float> = _downloadProgress.asStateFlow()

    private val _installState = MutableStateFlow<AppInstallUiState?>(null)
    val installState: StateFlow<AppInstallUiState?> = _installState.asStateFlow()

    var pendingDownload: Pair<String, String>? = null
    var pendingLocalCachedApk: File? = null

    fun clearInstallStateIfNotBusy(appId: String? = null) {
        val current = _installState.value ?: return
        if (!current.isBusy && (appId == null || current.appId == appId)) {
            _installState.value = null
        }
    }

    init {
        refreshBackups()
    }

    fun refreshAllState(onQueuedInstallFeedback: (launched: Boolean, sha256: String?, error: String?) -> Unit) {
        _installedMap.value = InstalledAppsInspector.inspectAll(appContext, KrillionAppCatalog.allApps)
        val nowCanInstall = InternalApkInstaller.canRequestPackageInstalls(appContext)
        _canInstallPackages.value = nowCanInstall
        _cacheSizeBytes.value = InternalApkInstaller.getDownloadCacheSizeBytes(appContext)
        refreshBackups()
        val queued = pendingDownload
        if (nowCanInstall && queued != null && _downloadingUrl.value == null) {
            pendingDownload = null
            startDownload(queued.first, queued.second, onQueuedInstallFeedback)
        }
    }

    fun refreshBackups() {
        viewModelScope.launch {
            _backups.value = AppBackupManager.listBackups(appContext)
        }
    }

    fun triggerUpdateCheck(repoOverride: String = githubRepo.value) {
        if (repoOverride.isBlank()) {
            _updateResult.value = UpdateCheckResult.RepoNotConfigured
            return
        }
        if (_updateResult.value !is UpdateCheckResult.Success) {
            _updateResult.value = UpdateCheckResult.Loading
        }
        viewModelScope.launch {
            _updateResult.value = GitHubUpdateChecker.checkReleases(repoOverride, appContext)
        }
    }

    fun triggerCommitHistoryFetch(repoOverride: String = githubRepo.value) {
        if (repoOverride.isBlank()) {
            _commitHistory.value = CommitHistoryResult.RepoNotConfigured
            return
        }
        if (_commitHistory.value !is CommitHistoryResult.Success) {
            _commitHistory.value = CommitHistoryResult.Loading
        }
        viewModelScope.launch {
            _commitHistory.value = GitHubHistoryClient.fetchCommits(appContext, repoOverride)
        }
    }

    fun saveGithubRepo(newRepo: String) {
        viewModelScope.launch {
            preferencesRepository.setGithubRepo(newRepo)
            _updateResult.value = if (newRepo.isBlank()) {
                UpdateCheckResult.RepoNotConfigured
            } else {
                UpdateCheckResult.Idle
            }
            _commitHistory.value = if (newRepo.isBlank()) {
                CommitHistoryResult.RepoNotConfigured
            } else {
                CommitHistoryResult.Idle
            }
        }
    }

    fun setAutoDeleteApkAfterInstall(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setAutoDeleteApkAfterInstall(enabled)
        }
    }

    fun cleanupSelfCacheIfEnabled() {
        if (autoDeleteApkAfterInstall.value && _downloadingUrl.value == null) {
            val freed = InternalApkInstaller.deleteCachedApksForPackage(
                appContext,
                appContext.packageName,
                KrillionAppCatalog.allApps,
            )
            if (freed > 0L) {
                _cacheSizeBytes.value = InternalApkInstaller.getDownloadCacheSizeBytes(appContext)
            }
        }
    }

    fun cleanupInstalledPackageCache(installedPkg: String) {
        if (installedPkg.isNotBlank()) {
            InternalApkInstaller.deleteCachedApksForPackage(appContext, installedPkg, KrillionAppCatalog.allApps)
        }
        pendingLocalCachedApk?.let { cachedFile ->
            InternalApkInstaller.deleteCachedFile(appContext, cachedFile)
            pendingLocalCachedApk = null
        }
    }

    fun startDownload(
        url: String,
        fileName: String,
        onFeedback: (launched: Boolean, sha256: String?, error: String?) -> Unit,
    ) {
        if (_downloadingUrl.value != null || _installState.value?.isBusy == true) return
        val targetApp = com.krillion.manager.data.ReleaseUpdateMatcher.matchAssetToApp(
            fileName,
            KrillionAppCatalog.allApps,
        )
        val targetAppId = targetApp?.id ?: fileName
        val isSelfUpdate = targetApp?.packageName == appContext.packageName
        _downloadingUrl.value = url
        _downloadProgress.value = 0f
        _installState.value = AppInstallUiState(
            appId = targetAppId,
            downloadUrl = url,
            stage = AppInstallStage.DOWNLOADING,
            progress = 0f,
        )
        viewModelScope.launch {
            try {
                val result = InternalApkInstaller.downloadApk(
                    context = appContext,
                    downloadUrl = url,
                    fileName = fileName,
                    onProgress = { progress ->
                        _downloadProgress.value = progress
                        _installState.value = _installState.value?.copy(
                            stage = AppInstallStage.DOWNLOADING,
                            progress = progress,
                        )
                    },
                    onBytesProgress = { downloadedBytes, totalBytes ->
                        _installState.value = _installState.value?.copy(
                            stage = AppInstallStage.DOWNLOADING,
                            downloadedBytes = downloadedBytes,
                            totalBytes = totalBytes,
                        )
                    },
                )
                _cacheSizeBytes.value = InternalApkInstaller.getDownloadCacheSizeBytes(appContext)
                result.onSuccess { downloaded ->
                    KrillionShizukuBridge.refresh(appContext)
                    val shizukuReady = KrillionShizukuBridge.isReady()
                    _installState.value = AppInstallUiState(
                        appId = targetAppId,
                        downloadUrl = url,
                        stage = if (shizukuReady) {
                            AppInstallStage.INSTALLING_SHIZUKU
                        } else {
                            AppInstallStage.INSTALLING_NATIVE
                        },
                        progress = 1f,
                        downloadedBytes = downloaded.sizeBytes,
                        totalBytes = downloaded.sizeBytes,
                        sha256 = downloaded.sha256,
                    )
                    val outcome = InternalApkInstaller.installApk(
                        context = appContext,
                        apkFile = downloaded.file,
                        isSelfUpdate = isSelfUpdate,
                    )
                    if (outcome.ok && outcome.silentShizuku) {
                        if (autoDeleteApkAfterInstall.value && !isSelfUpdate) {
                            InternalApkInstaller.deleteCachedFile(appContext, downloaded.file)
                        }
                        _installedMap.value = InstalledAppsInspector.inspectAll(appContext, KrillionAppCatalog.allApps)
                        _cacheSizeBytes.value = InternalApkInstaller.getDownloadCacheSizeBytes(appContext)
                    }
                    if (outcome.ok) {
                        val finalStage = when {
                            outcome.selfUpdateScheduled -> AppInstallStage.SELF_UPDATE_SCHEDULED
                            outcome.silentShizuku -> AppInstallStage.INSTALLED_SILENT
                            else -> AppInstallStage.LAUNCHED_NATIVE
                        }
                        _installState.value = _installState.value?.copy(stage = finalStage)
                        val statusTag = when {
                            outcome.selfUpdateScheduled -> "SELF_UPDATE:${downloaded.sha256}"
                            outcome.silentShizuku -> "SILENT_OK:${downloaded.sha256}"
                            else -> downloaded.sha256
                        }
                        onFeedback(true, statusTag, null)
                    } else {
                        _installState.value = _installState.value?.copy(
                            stage = AppInstallStage.FAILED,
                            errorDetail = outcome.errorDetail,
                        )
                        onFeedback(false, downloaded.sha256, outcome.errorDetail)
                    }
                }.onFailure { err ->
                    val detail = err.localizedMessage ?: "error"
                    _installState.value = _installState.value?.copy(
                        stage = AppInstallStage.FAILED,
                        errorDetail = detail,
                    )
                    onFeedback(false, null, detail)
                }
            } finally {
                _downloadingUrl.value = null
            }
        }
    }

    fun installLocalApk(
        file: File,
        onDone: (com.krillion.manager.data.ApkInstallOutcome) -> Unit,
    ) {
        val targetApp = com.krillion.manager.data.ReleaseUpdateMatcher.matchAssetToApp(
            file.name,
            KrillionAppCatalog.allApps,
        )
        val isSelfUpdate = targetApp?.packageName == appContext.packageName
        viewModelScope.launch {
            val outcome = InternalApkInstaller.installApk(
                context = appContext,
                apkFile = file,
                isSelfUpdate = isSelfUpdate,
            )
            if (outcome.ok && outcome.silentShizuku) {
                if (autoDeleteApkAfterInstall.value && !isSelfUpdate && InternalApkInstaller.isInsideDownloadCache(appContext, file)) {
                    InternalApkInstaller.deleteCachedFile(appContext, file)
                }
                _installedMap.value = InstalledAppsInspector.inspectAll(appContext, KrillionAppCatalog.allApps)
                _cacheSizeBytes.value = InternalApkInstaller.getDownloadCacheSizeBytes(appContext)
            }
            onDone(outcome)
        }
    }

    fun backupApp(spec: KrillionAppSpec, onDone: (success: Boolean, fileName: String?) -> Unit) {
        val info = _installedMap.value[spec.packageName]
        if (info == null || !info.installed) {
            onDone(false, null)
            return
        }
        viewModelScope.launch {
            val res = AppBackupManager.backupInstalledApk(appContext, spec, info)
            _backups.value = AppBackupManager.listBackups(appContext)
            onDone(res.isSuccess, res.getOrNull()?.file?.name)
        }
    }

    fun backupAllInstalled(onDone: (count: Int) -> Unit) {
        viewModelScope.launch {
            val count = AppBackupManager.backupAllInstalled(
                context = appContext,
                apps = KrillionAppCatalog.allApps,
                installedMap = _installedMap.value,
            )
            _backups.value = AppBackupManager.listBackups(appContext)
            onDone(count)
        }
    }

    fun deleteBackup(entry: ApkBackupEntry) {
        AppBackupManager.deleteBackup(entry.file)
        refreshBackups()
    }

    fun clearCache(onDone: (Long) -> Unit) {
        val cleared = InternalApkInstaller.clearDownloadCache(appContext)
        _cacheSizeBytes.value = InternalApkInstaller.getDownloadCacheSizeBytes(appContext)
        onDone(cleared)
    }
}
