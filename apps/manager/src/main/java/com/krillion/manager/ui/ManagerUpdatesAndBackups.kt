package com.krillion.manager.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.InstallMobile
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.krillion.core.designsystem.components.KrillionEmptyState
import com.krillion.core.designsystem.locale.appString
import com.krillion.manager.InstallPermissionBanner
import com.krillion.manager.R
import com.krillion.manager.data.ApkBackupEntry
import com.krillion.manager.data.ReleaseUpdateMatcher
import java.text.DateFormat
import java.util.Date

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
