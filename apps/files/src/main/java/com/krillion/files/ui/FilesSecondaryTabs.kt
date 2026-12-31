package com.krillion.files.ui

import com.krillion.files.ui.*
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import com.krillion.core.designsystem.components.krillionCanvasSemantics
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.DriveFileMove
import androidx.compose.material.icons.automirrored.outlined.InsertDriveFile
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.VideoFile
import androidx.compose.material.icons.outlined.WifiTethering
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.krillion.core.common.KrillionFilterItem
import com.krillion.core.common.KrillionShareHelper
import com.krillion.core.common.KrillionViewPrefsRepository
import com.krillion.core.designsystem.R as DesignR
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.core.designsystem.components.KrillionGlideNavigationBar
import com.krillion.core.designsystem.components.krillionListPaddingWithDock
import com.krillion.core.designsystem.components.KrillionAdaptiveNavigationLayout
import com.krillion.core.designsystem.components.KrillionNavItem
import androidx.compose.ui.graphics.TransformOrigin
import com.krillion.core.designsystem.components.krillionMagneticPress
import com.krillion.core.designsystem.components.KrillionOriginMenu
import com.krillion.core.designsystem.components.KrillionExpandableSearchFab
import com.krillion.core.designsystem.components.KrillionActiveSearchChip
import com.krillion.core.designsystem.components.KrillionConfirmDialog
import com.krillion.core.designsystem.components.KrillionDefaultAppConfig
import com.krillion.core.designsystem.components.KrillionEditableFilterBar
import com.krillion.core.designsystem.components.KrillionEmptyState
import com.krillion.core.designsystem.components.KrillionFloatingSearchFab
import com.krillion.core.designsystem.components.KrillionGridSortConfig
import com.krillion.core.designsystem.components.KrillionGridSortDialog
import com.krillion.core.designsystem.components.KrillionPermissionCard
import com.krillion.core.designsystem.components.KrillionPreferenceRow
import com.krillion.core.designsystem.components.KrillionQrCode
import com.krillion.core.designsystem.components.KrillionSearchDialog
import com.krillion.core.designsystem.components.KrillionSectionHeader
import com.krillion.core.designsystem.components.KrillionSettingsScreen
import com.krillion.core.designsystem.components.KrillionSortOption
import com.krillion.core.designsystem.components.KrillionSwitchRow
import com.krillion.core.designsystem.components.KrillionTopAppBar
import com.krillion.core.designsystem.locale.LocalAppResources
import com.krillion.core.designsystem.locale.appString
import com.krillion.files.data.FilesRepository
import com.krillion.files.data.StorageOverview
import com.krillion.files.lan.LanPeer
import com.krillion.files.lan.LanServerState
import com.krillion.files.model.FileBookmark
import com.krillion.files.model.FileEntry
import com.krillion.files.model.FileInspectorEngine
import com.krillion.files.model.StorageTreemapEngine
import com.krillion.files.model.TreemapItem
import com.krillion.files.model.FileKind
import com.krillion.files.model.FileSortOrder
import com.krillion.files.model.FilesDatabase
import com.krillion.files.model.FilesEngine
import com.krillion.files.model.ZipEntryInfo
import kotlinx.coroutines.launch
import java.io.File
import java.text.DateFormat
import java.util.Date
import com.krillion.files.*
import com.krillion.files.R

@Composable
internal fun StorageTab(
    storage: StorageOverview?,
    folderUsage: List<Pair<String, Long>>,
    bookmarks: List<FileBookmark>,
    onLinkFolder: () -> Unit,
    onInspectZip: () -> Unit,
    onComputeSha256: () -> Unit,
    onScanDuplicates: () -> Unit,
    onOpenBookmark: (FileBookmark) -> Unit,
    modifier: Modifier = Modifier,
) {
    val safFolders = remember(bookmarks) { bookmarks.filter { it.isSafTree } }
    LazyColumn(
        modifier = modifier,
        contentPadding = krillionListPaddingWithDock(PaddingValues(16.dp)),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (storage != null) {
            item {
                val frac = if (storage.totalBytes > 0L) {
                    (storage.usedBytes.toDouble() / storage.totalBytes.toDouble()).toFloat().coerceIn(0f, 1f)
                } else {
                    0f
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        KrillionSectionHeader(title = appString(R.string.storage_internal))
                        Text(
                            text = "${FilesEngine.formatSize(storage.usedBytes)} / ${FilesEngine.formatSize(storage.totalBytes)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        LinearProgressIndicator(progress = { frac }, modifier = Modifier.fillMaxWidth())
                        Text(
                            text = appString(R.string.storage_free, FilesEngine.formatSize(storage.availableBytes)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        item {
            KrillionSectionHeader(title = appString(R.string.section_quick_tools))
            Spacer(modifier = Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                KrillionPreferenceRow(
                    title = appString(R.string.tool_link_saf_title),
                    subtitle = appString(R.string.tool_link_saf_sub),
                    icon = Icons.Outlined.FolderOpen,
                    onClick = onLinkFolder,
                )
                KrillionPreferenceRow(
                    title = appString(R.string.tool_inspect_zip_title),
                    subtitle = appString(R.string.tool_inspect_zip_sub),
                    icon = Icons.Outlined.Archive,
                    onClick = onInspectZip,
                )
                KrillionPreferenceRow(
                    title = appString(R.string.tool_sha256_title),
                    subtitle = appString(R.string.tool_sha256_sub),
                    icon = Icons.Outlined.Fingerprint,
                    onClick = onComputeSha256,
                )
                KrillionPreferenceRow(
                    title = appString(R.string.btn_scan_duplicates),
                    subtitle = null,
                    icon = Icons.Outlined.ContentCopy,
                    onClick = onScanDuplicates,
                )
            }
        }

        if (folderUsage.isNotEmpty()) {
            item { KrillionSectionHeader(title = appString(R.string.storage_treemap_title)) }
            item {
                val otherLabel = appString(R.string.storage_treemap_other)
                val rects = remember(folderUsage, otherLabel) {
                    StorageTreemapEngine.layout(
                        items = folderUsage.map { (name, bytes) ->
                            TreemapItem(id = name, label = name, sizeBytes = bytes, isDirectory = true)
                        },
                        maxItems = 10,
                        otherLabel = otherLabel,
                    )
                }
                var selectedId by remember { mutableStateOf<String?>(null) }
                val palette = listOf(
                    MaterialTheme.colorScheme.primary,
                    MaterialTheme.colorScheme.secondary,
                    MaterialTheme.colorScheme.tertiary,
                    MaterialTheme.colorScheme.primaryContainer,
                    MaterialTheme.colorScheme.secondaryContainer,
                    MaterialTheme.colorScheme.tertiaryContainer,
                )
                val outlineColor = MaterialTheme.colorScheme.background
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .krillionCanvasSemantics(com.krillion.core.designsystem.locale.appString(com.krillion.files.R.string.cd_storage_treemap))
                            .pointerInput(rects) {
                                detectTapGestures { tap ->
                                    val nx = tap.x / size.width.coerceAtLeast(1)
                                    val ny = tap.y / size.height.coerceAtLeast(1)
                                    selectedId = rects.firstOrNull { r ->
                                        nx in r.left..(r.left + r.width) && ny in r.top..(r.top + r.height)
                                    }?.item?.id
                                }
                            },
                    ) {
                        rects.forEachIndexed { idx, rect ->
                            val c = palette[idx % palette.size]
                            val x = rect.left * size.width
                            val y = rect.top * size.height
                            val w = rect.width * size.width
                            val h = rect.height * size.height
                            drawRect(
                                color = if (selectedId == rect.item.id) c.copy(alpha = 0.7f) else c,
                                topLeft = Offset(x, y),
                                size = Size(w, h),
                            )
                            drawRect(
                                color = outlineColor,
                                topLeft = Offset(x, y),
                                size = Size(w, h),
                                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3f),
                            )
                        }
                    }
                    rects.firstOrNull { it.item.id == selectedId }?.let { sel ->
                        Text(
                            text = "${sel.item.label}: ${FilesEngine.formatSize(sel.item.sizeBytes)} (%.1f%%)".format(sel.sharePercent),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
            item { KrillionSectionHeader(title = appString(R.string.section_analyzer)) }
            val maxBytes = folderUsage.maxOfOrNull { it.second }?.coerceAtLeast(1L) ?: 1L
            items(items = folderUsage.take(10), key = { it.first }) { (name, bytes) ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(name, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Text(FilesEngine.formatSize(bytes), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    LinearProgressIndicator(
                        progress = { (bytes.toFloat() / maxBytes.toFloat()).coerceIn(0.02f, 1f) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        if (safFolders.isNotEmpty()) {
            item { KrillionSectionHeader(title = appString(R.string.section_linked_folders)) }
            items(items = safFolders, key = { it.id }) { bm ->
                KrillionPreferenceRow(
                    title = bm.label,
                    subtitle = bm.target,
                    icon = Icons.AutoMirrored.Outlined.DriveFileMove,
                    onClick = { onOpenBookmark(bm) },
                )
            }
        }
    }
}

@Composable
internal fun BookmarksTab(
    bookmarks: List<FileBookmark>,
    onOpenBookmark: (FileBookmark) -> Unit,
    onRemoveBookmark: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (bookmarks.isEmpty()) {
        KrillionEmptyState(
            icon = Icons.Outlined.BookmarkBorder,
            title = appString(R.string.empty_bookmarks_title),
            subtitle = appString(R.string.empty_bookmarks_sub),
            modifier = modifier,
        )
        return
    }
    LazyColumn(
        modifier = modifier,
        contentPadding = krillionListPaddingWithDock(PaddingValues(16.dp)),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(items = bookmarks, key = { it.id }) { bm ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenBookmark(bm) },
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier.padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = if (bm.isSafTree) Icons.Outlined.FolderOpen else Icons.Outlined.Folder,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(bm.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = if (bm.isSafTree) "SAF" else bm.target,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(onClick = { onRemoveBookmark(bm.id) }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = appString(R.string.menu_delete))
                    }
                }
            }
        }
    }
}

@Composable
internal fun LanShareTab(
    lanState: LanServerState,
    onToggleServer: (Boolean) -> Unit,
    onAliasChange: (String) -> Unit,
    onPinChange: (String) -> Unit,
    onToggleQuickSave: (Boolean) -> Unit,
    onRefreshDiscovery: () -> Unit,
    onAddPeerIp: () -> Unit,
    onPickStageFile: () -> Unit,
    onRemoveStaged: (File) -> Unit,
    onClearStaged: () -> Unit,
    onOpenReceived: () -> Unit,
    onSendToPeer: (LanPeer) -> Unit,
    modifier: Modifier = Modifier,
) {
    val webUrl = "http://${lanState.localIp}:${lanState.port}"
    LazyColumn(
        modifier = modifier,
        contentPadding = krillionListPaddingWithDock(PaddingValues(16.dp)),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    KrillionSwitchRow(
                        title = appString(R.string.lan_server_title),
                        subtitle = appString(R.string.lan_server_sub),
                        icon = Icons.Outlined.WifiTethering,
                        checked = lanState.running,
                        onCheckedChange = onToggleServer,
                    )
                    OutlinedTextField(
                        value = lanState.alias,
                        onValueChange = onAliasChange,
                        singleLine = true,
                        label = { Text(appString(R.string.lan_alias_label)) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = lanState.pin,
                        onValueChange = onPinChange,
                        singleLine = true,
                        label = { Text(appString(R.string.lan_pin_label)) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    KrillionSwitchRow(
                        title = appString(R.string.lan_quick_save),
                        checked = lanState.quickSave,
                        onCheckedChange = onToggleQuickSave,
                    )
                }
            }
        }

        if (lanState.running && lanState.localIp != "0.0.0.0") {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(appString(R.string.lan_web_url), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(webUrl, style = MaterialTheme.typography.bodyMedium, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.primary)
                        KrillionQrCode(data = webUrl, size = 180.dp)
                        Text(
                            text = appString(R.string.lan_qr_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedButton(onClick = onOpenReceived) {
                            Icon(Icons.Outlined.FolderOpen, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(appString(R.string.lan_open_received))
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = appString(R.string.lan_staged_title, lanState.stagedFiles.size),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onPickStageFile) {
                        Text(appString(R.string.lan_btn_pick_stage))
                    }
                    if (lanState.stagedFiles.isNotEmpty()) {
                        TextButton(onClick = onClearStaged) {
                            Text(appString(R.string.lan_btn_clear_stage))
                        }
                    }
                }
            }
            if (lanState.stagedFiles.isEmpty()) {
                Text(
                    text = appString(R.string.lan_stage_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        items(items = lanState.stagedFiles, key = { it.absolutePath }) { file ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(file.name, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(FilesEngine.formatSize(file.length()), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { onRemoveStaged(file) }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = appString(R.string.menu_delete))
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = appString(R.string.lan_peers_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = onRefreshDiscovery) {
                        Icon(Icons.Outlined.Refresh, contentDescription = appString(R.string.lan_btn_refresh))
                    }
                    TextButton(onClick = onAddPeerIp) {
                        Text(appString(R.string.lan_btn_add_ip))
                    }
                }
            }
            if (lanState.peers.isEmpty()) {
                Text(
                    text = appString(R.string.lan_peers_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        items(items = lanState.peers, key = { "${it.ip}:${it.port}:${it.fingerprint}" }) { peer ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(peer.alias, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = "${peer.deviceModel} • ${peer.ip}:${peer.port}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Button(
                        onClick = { onSendToPeer(peer) },
                        enabled = lanState.stagedFiles.isNotEmpty(),
                    ) {
                        Text(appString(R.string.lan_btn_send))
                    }
                }
            }
        }
    }
}
