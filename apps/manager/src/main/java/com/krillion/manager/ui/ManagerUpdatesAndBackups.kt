package com.krillion.manager.ui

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
import com.krillion.core.designsystem.components.KrillionGlideNavigationBar
import com.krillion.core.designsystem.components.KrillionNavItem
import com.krillion.core.designsystem.components.KrillionSwitch
import com.krillion.core.designsystem.components.KrillionProgressButton
import com.krillion.core.designsystem.components.KrillionExpandableSearchFab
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
import com.krillion.core.designsystem.components.KrillionAdaptiveNavigationLayout
import com.krillion.core.designsystem.components.KrillionSkeletonBox
import com.krillion.core.designsystem.components.KrillionSkeletonHandoff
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
import com.krillion.manager.*
import com.krillion.manager.R
import com.krillion.core.designsystem.R as DesignR

@Composable
internal fun UpdatesScreen(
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
                    KrillionProgressButton(
                        text = appString(R.string.btn_check_now),
                        loading = updateResult is UpdateCheckResult.Loading,
                        onClick = onCheckUpdates,
                        modifier = Modifier.weight(1f),
                    )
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

        KrillionSkeletonHandoff(
            isLoading = updateResult is UpdateCheckResult.Loading,
            skeleton = {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = appString(R.string.updates_loading),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    repeat(3) {
                        KrillionSkeletonBox(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(104.dp),
                            shape = RoundedCornerShape(16.dp),
                        )
                    }
                }
            },
        ) {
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

            UpdateCheckResult.Loading -> { }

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
}

@Composable
internal fun ReleaseCard(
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
internal fun BackupsScreen(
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
internal fun GitHubRepoDialog(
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
