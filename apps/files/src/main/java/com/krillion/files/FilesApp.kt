package com.krillion.files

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

enum class FilesTab(
    @param:StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    BROWSE(R.string.tab_browse, Icons.Rounded.Folder, Icons.Outlined.Folder),
    LAN_SHARE(R.string.tab_lan, Icons.Rounded.WifiTethering, Icons.Outlined.WifiTethering),
    STORAGE(R.string.tab_storage, Icons.Rounded.Storage, Icons.Outlined.Storage),
    BOOKMARKS(R.string.tab_bookmarks, Icons.Rounded.Bookmark, Icons.Outlined.BookmarkBorder),
}

/**
 * Interface principal do Krillion Files com navegação local/SAF, filtros editáveis, LocalSend,
 * criptografia AES-256-GCM, inspetor ZIP e SHA-256.
 */
@Composable
fun FilesApp(
    appState: KrillionAppState,
    repository: FilesRepository,
    database: FilesDatabase,
    lanState: LanServerState,
    selectedTab: FilesTab,
    onSelectTab: (FilesTab) -> Unit,
    showSettingsScreen: Boolean,
    onShowSettingsScreen: (Boolean) -> Unit,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    selectedFilterId: String?,
    onSelectFilterId: (String?) -> Unit,
    sortOrder: FileSortOrder,
    onSortOrderChange: (FileSortOrder) -> Unit,
    currentLocation: BrowseLocation,
    entries: List<FileEntry>,
    selectedEntryIds: List<String>,
    onToggleSelectEntry: (String) -> Unit,
    onClearSelection: () -> Unit,
    storageOverview: StorageOverview?,
    folderUsage: List<Pair<String, Long>>,
    onOpenDirectory: (FileEntry) -> Unit,
    onNavigateUp: () -> Unit,
    onOpenLocalRoot: (File) -> Unit,
    onOpenSafTree: (String, String) -> Unit,
    onRefresh: () -> Unit,
    onLinkSafTree: (Uri, String) -> Unit,
    onCreateFilter: (String, String) -> Unit,
    onUpdateFilter: (String, String, String) -> Unit,
    onDeleteFilter: (String) -> Unit,
    onMoveFilter: (String, Int) -> Unit,
    onResetDefaultFilters: () -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val appResources = LocalAppResources.current

    var showSortMenu by remember { mutableStateOf(false) }
    val viewPrefsRepo = remember { KrillionViewPrefsRepository(context, "files") }
    val initialPrefs = remember { viewPrefsRepo.load() }
    var gridSort by remember {
        mutableStateOf(
            KrillionGridSortConfig(
                isGrid = initialPrefs.isGrid,
                columns = initialPrefs.gridColumns.coerceIn(1, 6),
                sortFieldId = initialPrefs.sortField.ifBlank { sortOrder.name },
                sortAscending = initialPrefs.sortAscending,
            ),
        )
    }
    var showGridSortDialog by remember { mutableStateOf(false) }
    var hasAllFilesAccess by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.R || Environment.isExternalStorageManager(),
        )
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val granted = Build.VERSION.SDK_INT < Build.VERSION_CODES.R || Environment.isExternalStorageManager()
                if (granted != hasAllFilesAccess) {
                    hasAllFilesAccess = granted
                    onRefresh()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var renamingEntry by remember { mutableStateOf<FileEntry?>(null) }
    var pendingDeleteEntry by remember { mutableStateOf<FileEntry?>(null) }
    var textViewerData by remember { mutableStateOf<Pair<String, String>?>(null) }
    var propertiesData by remember { mutableStateOf<Pair<FileEntry, String>?>(null) }
    var zipDialogTitle by remember { mutableStateOf<String?>(null) }
    var zipDialogEntries by remember { mutableStateOf<List<ZipEntryInfo>>(emptyList()) }
    var zipSourceEntry by remember { mutableStateOf<FileEntry?>(null) }
    var zipSourceUri by remember { mutableStateOf<Pair<Uri, String>?>(null) }
    var showCompressDialog by remember { mutableStateOf(false) }
    var showBatchRenameDialog by remember { mutableStateOf(false) }
    var cryptoTargetEntry by remember { mutableStateOf<Pair<FileEntry, Boolean>?>(null) } // entry to isDecrypt
    var duplicateGroups by remember { mutableStateOf<List<List<String>>?>(null) }
    var showAddPeerIpDialog by remember { mutableStateOf(false) }

    fun showMessage(msg: String) {
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    val linkFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        if (uri != null) {
            val docId = DocumentsContract.getTreeDocumentId(uri)
            val label = docId.substringAfterLast(':').substringAfterLast('/').ifBlank { "SAF Folder" }
            onLinkSafTree(uri, label)
            showMessage(appResources.getString(R.string.msg_folder_linked))
        }
    }

    val importFileToWorkspaceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val destDir = (currentLocation as? BrowseLocation.Local)?.dir ?: repository.workspaceDir
        val displayName = resolveDisplayName(context, uri) ?: "imported_${System.currentTimeMillis()}"
        coroutineScope.launch {
            val ok = repository.importUriIntoDirectory(uri, destDir, displayName)
            if (ok) onRefresh()
            showMessage(appResources.getString(if (ok) R.string.msg_file_imported else R.string.msg_action_failed))
        }
    }

    val inspectExternalZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val name = resolveDisplayName(context, uri) ?: "archive.zip"
        coroutineScope.launch {
            val list = repository.inspectZipUri(uri)
            zipDialogTitle = name
            zipDialogEntries = list
            zipSourceEntry = null
            zipSourceUri = uri to name
        }
    }

    val computeExternalShaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val name = resolveDisplayName(context, uri) ?: "file"
        coroutineScope.launch {
            val hash = repository.computeUriSha256(uri)
            if (hash != null) {
                propertiesData = FileEntry(
                    id = uri.toString(),
                    name = name,
                    isDirectory = false,
                    sizeBytes = 0L,
                    lastModifiedMillis = System.currentTimeMillis(),
                    mimeType = "application/octet-stream",
                    kind = FilesEngine.classifyKind(name, false),
                    documentUriString = uri.toString(),
                ) to hash
            } else {
                showMessage(appResources.getString(R.string.msg_action_failed))
            }
        }
    }

    val stageExternalForLanLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val displayName = resolveDisplayName(context, uri) ?: "shared_${System.currentTimeMillis()}"
        val stageDir = File(repository.workspaceDir, ".lan_stage").apply { mkdirs() }
        coroutineScope.launch {
            val ok = repository.importUriIntoDirectory(uri, stageDir, displayName)
            if (ok) {
                repository.localSendEngine.stageFiles(listOf(File(stageDir, displayName)))
                showMessage(appResources.getString(R.string.lan_msg_staged, 1))
            } else {
                showMessage(appResources.getString(R.string.msg_action_failed))
            }
        }
    }

    val activeFilter = remember(database.filters, selectedFilterId) {
        database.filters.firstOrNull { it.id == selectedFilterId }
    }

    val filteredEntries = remember(entries, searchQuery, sortOrder, activeFilter) {
        FilesEngine.sortAndFilter(entries, searchQuery, sortOrder, activeFilter)
    }

    val canNavigateUp = when (currentLocation) {
        is BrowseLocation.Local -> currentLocation.dir.absolutePath != repository.workspaceDir.absolutePath
        is BrowseLocation.Saf -> true
    }

    BackHandler(enabled = showSettingsScreen || selectedEntryIds.isNotEmpty() || (selectedTab == FilesTab.BROWSE && canNavigateUp)) {
        when {
            showSettingsScreen -> onShowSettingsScreen(false)
            selectedEntryIds.isNotEmpty() -> onClearSelection()
            selectedTab == FilesTab.BROWSE && canNavigateUp -> onNavigateUp()
        }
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
                onOpenGridSort = if (selectedTab == FilesTab.BROWSE) {
                    { showGridSortDialog = true }
                } else {
                    null
                },
                actions = {
                    if (selectedTab == FilesTab.BROWSE && !showSettingsScreen) {
                        if (selectedEntryIds.isNotEmpty()) {
                            IconButton(onClick = { showBatchRenameDialog = true }) {
                                Icon(Icons.Outlined.DriveFileRenameOutline, contentDescription = appString(R.string.cd_batch_rename))
                            }
                            IconButton(
                                onClick = {
                                    val files = entries.filter { it.id in selectedEntryIds }
                                        .mapNotNull { it.localPath?.let(::File) }
                                        .filter { it.isFile }
                                    if (files.isNotEmpty()) {
                                        repository.localSendEngine.stageFiles(files)
                                        onClearSelection()
                                        showMessage(appResources.getString(R.string.lan_msg_staged, files.size))
                                        onSelectTab(FilesTab.LAN_SHARE)
                                    }
                                },
                            ) {
                                Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = appString(R.string.cd_send_lan))
                            }
                            IconButton(onClick = { showCompressDialog = true }) {
                                Icon(Icons.Outlined.Archive, contentDescription = appString(R.string.cd_compress_zip))
                            }
                        }
                    }
                },
            )
        },
        bottomBar = {
            if (!showSettingsScreen) {
                val navItems = FilesTab.entries.map { tab ->
                    val label = appString(tab.labelRes)
                    KrillionNavItem(label = label, icon = tab.unselectedIcon, selectedIcon = tab.selectedIcon, contentDescription = label)
                }
                KrillionGlideNavigationBar(
                    items = navItems,
                    selectedIndex = selectedTab.ordinal,
                    onSelect = { idx -> onSelectTab(FilesTab.entries[idx]) },
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                )
            }
        },
        floatingActionButton = {
            if (!showSettingsScreen && selectedTab == FilesTab.BROWSE) {
                FloatingActionButton(
                    onClick = { showCreateFolderDialog = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.krillionMagneticPress(maxPullDp = 5.dp),
                ) {
                    Icon(Icons.Outlined.CreateNewFolder, contentDescription = appString(R.string.cd_new_folder))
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
                defaultAppConfig = KrillionDefaultAppConfig(
                    title = "Default files app",
                    subtitle = "Manage all-files access or system defaults",
                    fallbackSettingsAction = Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS,
                ),
                modifier = Modifier.padding(innerPadding),
                extraSections = {
                    OutlinedButton(
                        onClick = { importFileToWorkspaceLauncher.launch(arrayOf("*/*")) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                    ) {
                        Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(appString(R.string.cd_import_file))
                    }
                },
            )
        } else {
            val contentModifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)

            when (selectedTab) {
                FilesTab.BROWSE -> BrowseTab(
                    location = currentLocation,
                    canNavigateUp = canNavigateUp,
                    workspaceRoot = repository.workspaceDir,
                    entries = if (gridSort.sortAscending) filteredEntries else filteredEntries.reversed(),
                    gridSort = gridSort,
                    hasAllFilesAccess = hasAllFilesAccess,
                    onRequestAllFilesAccess = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                            runCatching {
                                context.startActivity(
                                    Intent(
                                        Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                                        Uri.parse("package:${context.packageName}"),
                                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                )
                            }.onFailure {
                                runCatching {
                                    context.startActivity(
                                        Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                    )
                                }
                            }
                        }
                    },
                    filters = database.filters,
                    selectedFilterId = selectedFilterId,
                    onSelectFilter = onSelectFilterId,
                    onCreateFilter = onCreateFilter,
                    onUpdateFilter = onUpdateFilter,
                    onDeleteFilter = onDeleteFilter,
                    onMoveFilter = onMoveFilter,
                    onResetDefaultFilters = onResetDefaultFilters,
                    selectedIds = selectedEntryIds,
                    searchQuery = searchQuery,
                    onSearchQueryChange = onSearchQueryChange,
                    onNavigateUp = onNavigateUp,
                    onPinCurrent = {
                        coroutineScope.launch {
                            when (currentLocation) {
                                is BrowseLocation.Local -> repository.addLocalBookmark(currentLocation.dir)
                                is BrowseLocation.Saf -> repository.addSafBookmark(
                                    Uri.parse(currentLocation.treeUriString),
                                    currentLocation.trail.lastOrNull()?.second ?: "SAF",
                                )
                            }
                            showMessage(appResources.getString(R.string.msg_bookmark_added))
                        }
                    },
                    onEntryClick = { entry ->
                        if (selectedEntryIds.isNotEmpty() && entry.localPath != null) {
                            onToggleSelectEntry(entry.id)
                            return@BrowseTab
                        }
                        when {
                            entry.isDirectory -> onOpenDirectory(entry)
                            FilesEngine.isZipArchive(entry.name) -> {
                                coroutineScope.launch {
                                    zipDialogEntries = repository.inspectZip(entry)
                                    zipDialogTitle = entry.name
                                    zipSourceEntry = entry
                                    zipSourceUri = null
                                }
                            }
                            FilesEngine.isTextPreviewable(entry.name) -> {
                                coroutineScope.launch {
                                    val text = repository.readTextPreview(entry)
                                    if (text != null) {
                                        textViewerData = entry.name to text
                                    } else {
                                        showMessage(appResources.getString(R.string.msg_action_failed))
                                    }
                                }
                            }
                            else -> openWithSystem(context, repository, entry) { showMessage(it) }
                        }
                    },
                    onEntryLongClick = { entry ->
                        if (entry.localPath != null) onToggleSelectEntry(entry.id)
                    },
                    onInspectSha256 = { entry ->
                        coroutineScope.launch {
                            val hash = repository.computeSha256(entry) ?: "-"
                            propertiesData = entry to hash
                        }
                    },
                    onEncryptOrDecrypt = { entry ->
                        cryptoTargetEntry = entry to FilesEngine.isEncryptedKrillionFile(entry.name)
                    },
                    onStageLan = { entry ->
                        val local = entry.localPath?.let(::File)
                        if (local != null && local.isFile) {
                            repository.localSendEngine.stageFiles(listOf(local))
                            showMessage(appResources.getString(R.string.lan_msg_staged, 1))
                            onSelectTab(FilesTab.LAN_SHARE)
                        }
                    },
                    onOpenExternal = { entry -> openWithSystem(context, repository, entry, alwaysShowChooser = true) { showMessage(it) } },
                    onShareEntry = { entry -> shareEntry(context, repository, entry) { showMessage(it) } },
                    onRenameEntry = { renamingEntry = it },
                    onDeleteEntry = { pendingDeleteEntry = it },
                    modifier = contentModifier,
                )

                FilesTab.LAN_SHARE -> LanShareTab(
                    lanState = lanState,
                    onToggleServer = { enabled ->
                        if (enabled) repository.localSendEngine.start()
                        else repository.localSendEngine.stop()
                    },
                    onAliasChange = repository.localSendEngine::setAlias,
                    onPinChange = repository.localSendEngine::setPin,
                    onToggleQuickSave = repository.localSendEngine::setQuickSave,
                    onRefreshDiscovery = repository.localSendEngine::refreshDiscovery,
                    onAddPeerIp = { showAddPeerIpDialog = true },
                    onPickStageFile = { stageExternalForLanLauncher.launch(arrayOf("*/*")) },
                    onRemoveStaged = repository.localSendEngine::removeStagedFile,
                    onClearStaged = repository.localSendEngine::clearStagedFiles,
                    onOpenReceived = { onOpenLocalRoot(repository.receivedDir) },
                    onSendToPeer = { peer ->
                        val staged = lanState.stagedFiles
                        if (staged.isEmpty()) {
                            showMessage(appResources.getString(R.string.lan_stage_empty))
                            return@LanShareTab
                        }
                        coroutineScope.launch {
                            val result = repository.localSendEngine.sendFilesToPeer(peer, staged)
                            result.onSuccess { count ->
                                showMessage(appResources.getString(R.string.lan_msg_sent, count, peer.alias))
                            }.onFailure { err ->
                                showMessage(err.message ?: appResources.getString(R.string.msg_action_failed))
                            }
                        }
                    },
                    modifier = contentModifier,
                )

                FilesTab.STORAGE -> StorageTab(
                    storage = storageOverview,
                    folderUsage = folderUsage,
                    bookmarks = database.bookmarks,
                    onOpenWorkspace = { onOpenLocalRoot(repository.workspaceDir) },
                    onLinkFolder = { linkFolderLauncher.launch(null) },
                    onInspectZip = { inspectExternalZipLauncher.launch(arrayOf("application/zip", "application/x-zip-compressed", "*/*")) },
                    onComputeSha256 = { computeExternalShaLauncher.launch(arrayOf("*/*")) },
                    onScanDuplicates = {
                        coroutineScope.launch {
                            duplicateGroups = repository.findDuplicatesInDirectory(repository.workspaceDir)
                        }
                    },
                    onOpenBookmark = { bm ->
                        if (bm.isSafTree) {
                            onOpenSafTree(bm.target, bm.label)
                        } else {
                            onOpenLocalRoot(File(bm.target))
                        }
                    },
                    modifier = contentModifier,
                )

                FilesTab.BOOKMARKS -> BookmarksTab(
                    bookmarks = database.bookmarks,
                    onOpenBookmark = { bm ->
                        if (bm.isSafTree) {
                            onOpenSafTree(bm.target, bm.label)
                        } else {
                            onOpenLocalRoot(File(bm.target))
                        }
                    },
                    onRemoveBookmark = { id ->
                        coroutineScope.launch { repository.removeBookmark(id) }
                    },
                    modifier = contentModifier,
                )
            }
        }
    }

    if (showGridSortDialog) {
        KrillionGridSortDialog(
            config = gridSort,
            sortOptions = FileSortOrder.entries.map { order ->
                val labelRes = when (order) {
                    FileSortOrder.NAME_ASC -> R.string.sort_name
                    FileSortOrder.SIZE_DESC -> R.string.sort_size
                    FileSortOrder.MODIFIED_DESC -> R.string.sort_date
                }
                KrillionSortOption(order.name, appString(labelRes))
            },
            onApply = { next ->
                gridSort = next
                val mapped = runCatching { FileSortOrder.valueOf(next.sortFieldId) }.getOrDefault(sortOrder)
                onSortOrderChange(mapped)
                viewPrefsRepo.saveGridSort(next.isGrid, next.columns, mapped.name, next.sortAscending)
                showGridSortDialog = false
            },
            onDismiss = { showGridSortDialog = false },
        )
    }

    if (showCreateFolderDialog) {
        TextPromptDialog(
            title = appString(R.string.dialog_new_folder),
            label = appString(R.string.field_folder_name),
            initialValue = "",
            onDismiss = { showCreateFolderDialog = false },
            onConfirm = { name ->
                showCreateFolderDialog = false
                coroutineScope.launch {
                    val ok = when (currentLocation) {
                        is BrowseLocation.Local -> repository.createLocalFolder(currentLocation.dir, name)
                        is BrowseLocation.Saf -> repository.createSafFolder(
                            Uri.parse(currentLocation.treeUriString),
                            currentLocation.docId,
                            name,
                        )
                    }
                    if (ok) onRefresh()
                    showMessage(appResources.getString(if (ok) R.string.msg_folder_created else R.string.msg_action_failed))
                }
            },
        )
    }

    renamingEntry?.let { entry ->
        TextPromptDialog(
            title = appString(R.string.dialog_rename),
            label = appString(R.string.field_new_name),
            initialValue = entry.name,
            onDismiss = { renamingEntry = null },
            onConfirm = { newName ->
                renamingEntry = null
                coroutineScope.launch {
                    val ok = repository.renameEntry(entry, newName)
                    if (ok) onRefresh()
                    showMessage(appResources.getString(if (ok) R.string.msg_renamed else R.string.msg_action_failed))
                }
            },
        )
    }

    pendingDeleteEntry?.let { entry ->
        KrillionConfirmDialog(
            title = appString(R.string.confirm_delete_title),
            message = appString(R.string.confirm_delete_msg, entry.name),
            onConfirm = {
                pendingDeleteEntry = null
                coroutineScope.launch {
                    val ok = repository.deleteEntry(entry)
                    if (ok) onRefresh()
                    showMessage(appResources.getString(if (ok) R.string.msg_deleted else R.string.msg_action_failed))
                }
            },
            onDismiss = { pendingDeleteEntry = null },
        )
    }

    textViewerData?.let { (fileName, content) ->
        AlertDialog(
            onDismissRequest = { textViewerData = null },
            title = { Text(fileName, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            text = {
                Text(
                    text = content,
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier
                        .height(340.dp)
                        .verticalScroll(rememberScrollState()),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        KrillionShareHelper.sharePlainText(
                            context = context,
                            title = fileName,
                            body = content,
                            chooserTitle = appResources.getString(DesignR.string.krillion_cd_share),
                        )
                    },
                ) {
                    Text(appString(DesignR.string.krillion_cd_share))
                }
            },
            dismissButton = {
                TextButton(onClick = { textViewerData = null }) {
                    Text(appString(DesignR.string.krillion_btn_close))
                }
            },
        )
    }

    propertiesData?.let { (entry, sha256) ->
        AlertDialog(
            onDismissRequest = { propertiesData = null },
            title = { Text(entry.name, maxLines = 2, overflow = TextOverflow.Ellipsis) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${appString(R.string.prop_type)}: ${entry.mimeType}")
                    if (!entry.isDirectory && entry.sizeBytes > 0L) {
                        Text("${appString(R.string.prop_size)}: ${FilesEngine.formatSize(entry.sizeBytes)} (${entry.sizeBytes} B)")
                    }
                    Text("${appString(R.string.prop_modified)}: ${DateFormat.getDateTimeInstance().format(Date(entry.lastModifiedMillis))}")
                    Text("SHA-256:", fontWeight = FontWeight.SemiBold)
                    Text(sha256, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("SHA-256", sha256))
                        showMessage(appResources.getString(R.string.msg_sha_copied))
                    },
                ) {
                    Text(appString(R.string.btn_copy_sha))
                }
            },
            dismissButton = {
                TextButton(onClick = { propertiesData = null }) {
                    Text(appString(DesignR.string.krillion_btn_close))
                }
            },
        )
    }

    if (zipDialogTitle != null) {
        AlertDialog(
            onDismissRequest = { zipDialogTitle = null },
            title = { Text(zipDialogTitle.orEmpty(), maxLines = 1, overflow = TextOverflow.Ellipsis) },
            text = {
                if (zipDialogEntries.isEmpty()) {
                    Text(appString(R.string.zip_empty))
                } else {
                    LazyColumn(
                        modifier = Modifier.height(300.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(items = zipDialogEntries) { item ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = item.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = if (item.isDirectory) "DIR" else FilesEngine.formatSize(item.uncompressedSizeBytes),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val localEntry = zipSourceEntry
                        val uriPair = zipSourceUri
                        zipDialogTitle = null
                        coroutineScope.launch {
                            val res = when {
                                localEntry != null -> repository.extractZipToWorkspace(localEntry)
                                uriPair != null -> repository.extractZipUriToWorkspace(uriPair.first, uriPair.second)
                                else -> null
                            }
                            if (res != null) {
                                onRefresh()
                                showMessage(appResources.getString(R.string.msg_zip_extracted, res.first))
                            } else {
                                showMessage(appResources.getString(R.string.msg_action_failed))
                            }
                        }
                    },
                    enabled = zipDialogEntries.isNotEmpty(),
                ) {
                    Text(appString(R.string.btn_extract_zip))
                }
            },
            dismissButton = {
                TextButton(onClick = { zipDialogTitle = null }) {
                    Text(appString(DesignR.string.krillion_btn_close))
                }
            },
        )
    }

    if (showCompressDialog) {
        TextPromptDialog(
            title = appString(R.string.dialog_compress_zip),
            label = appString(R.string.field_archive_name),
            initialValue = "archive.zip",
            onDismiss = { showCompressDialog = false },
            onConfirm = { name ->
                showCompressDialog = false
                val selectedItems = entries.filter { it.id in selectedEntryIds }
                val destDir = (currentLocation as? BrowseLocation.Local)?.dir ?: repository.workspaceDir
                coroutineScope.launch {
                    val count = repository.compressLocalEntries(selectedItems, destDir, name)
                    onClearSelection()
                    onRefresh()
                    showMessage(appResources.getString(R.string.msg_zip_created, count))
                }
            },
        )
    }

    if (showBatchRenameDialog) {
        val selectedItems = entries.filter { it.id in selectedEntryIds }
        BatchRegexRenameDialog(
            entries = selectedItems,
            onDismiss = { showBatchRenameDialog = false },
            onConfirm = { pattern, replacement ->
                showBatchRenameDialog = false
                coroutineScope.launch {
                    val count = repository.batchRegexRename(selectedItems, pattern, replacement)
                    onClearSelection()
                    onRefresh()
                    showMessage(appResources.getString(R.string.msg_batch_renamed, count))
                }
            },
        )
    }

    cryptoTargetEntry?.let { (entry, isDecrypt) ->
        TextPromptDialog(
            title = appString(if (isDecrypt) R.string.dialog_decrypt_title else R.string.dialog_encrypt_title),
            label = appString(R.string.field_password),
            initialValue = "",
            onDismiss = { cryptoTargetEntry = null },
            onConfirm = { password ->
                cryptoTargetEntry = null
                coroutineScope.launch {
                    val res = if (isDecrypt) {
                        repository.decryptLocalFile(entry, password)
                    } else {
                        repository.encryptLocalFile(entry, password)
                    }
                    if (res != null) {
                        onRefresh()
                        showMessage(appResources.getString(if (isDecrypt) R.string.msg_decrypted else R.string.msg_encrypted))
                    } else {
                        showMessage(appResources.getString(R.string.msg_action_failed))
                    }
                }
            },
        )
    }

    duplicateGroups?.let { groups ->
        DuplicateFinderDialog(
            groups = groups,
            workspaceRoot = repository.workspaceDir,
            onDeleteCopy = { path ->
                coroutineScope.launch {
                    if (repository.deleteFilePath(path)) {
                        duplicateGroups = repository.findDuplicatesInDirectory(repository.workspaceDir)
                        onRefresh()
                    }
                }
            },
            onDismiss = { duplicateGroups = null },
        )
    }

    if (showAddPeerIpDialog) {
        TextPromptDialog(
            title = appString(R.string.lan_dialog_add_ip),
            label = appString(R.string.lan_field_ip),
            initialValue = "192.168.1.",
            onDismiss = { showAddPeerIpDialog = false },
            onConfirm = { ip ->
                showAddPeerIpDialog = false
                repository.localSendEngine.addManualPeer(ip)
            },
        )
    }

    lanState.pendingIncoming?.let { incoming ->
        AlertDialog(
            onDismissRequest = { repository.localSendEngine.respondToPendingIncoming(false) },
            title = { Text(appString(R.string.lan_incoming_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(appString(R.string.lan_incoming_from, incoming.senderAlias, incoming.senderIp))
                    incoming.files.take(6).forEach { f ->
                        Text(
                            text = "${f.fileName} (${FilesEngine.formatSize(f.size)})",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = { repository.localSendEngine.respondToPendingIncoming(true) }) {
                    Text(appString(R.string.lan_btn_accept))
                }
            },
            dismissButton = {
                TextButton(onClick = { repository.localSendEngine.respondToPendingIncoming(false) }) {
                    Text(appString(R.string.lan_btn_decline))
                }
            },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BrowseTab(
    location: BrowseLocation,
    canNavigateUp: Boolean,
    workspaceRoot: File,
    entries: List<FileEntry>,
    gridSort: KrillionGridSortConfig,
    hasAllFilesAccess: Boolean,
    onRequestAllFilesAccess: () -> Unit,
    filters: List<KrillionFilterItem>,
    selectedFilterId: String?,
    onSelectFilter: (String?) -> Unit,
    onCreateFilter: (String, String) -> Unit,
    onUpdateFilter: (String, String, String) -> Unit,
    onDeleteFilter: (String) -> Unit,
    onMoveFilter: (String, Int) -> Unit,
    onResetDefaultFilters: () -> Unit,
    selectedIds: List<String>,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onNavigateUp: () -> Unit,
    onPinCurrent: () -> Unit,
    onEntryClick: (FileEntry) -> Unit,
    onEntryLongClick: (FileEntry) -> Unit,
    onInspectSha256: (FileEntry) -> Unit,
    onEncryptOrDecrypt: (FileEntry) -> Unit,
    onStageLan: (FileEntry) -> Unit,
    onOpenExternal: (FileEntry) -> Unit,
    onShareEntry: (FileEntry) -> Unit,
    onRenameEntry: (FileEntry) -> Unit,
    onDeleteEntry: (FileEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pathTitle = when (location) {
        is BrowseLocation.Local -> {
            val rel = location.dir.absolutePath.removePrefix(workspaceRoot.absolutePath).trimStart(File.separatorChar)
            if (rel.isEmpty()) appString(R.string.workspace_root_label) else rel
        }
        is BrowseLocation.Saf -> location.trail.joinToString(" / ") { it.second }
    }

    var showSearchDialog by remember { mutableStateOf(false) }
    var inspectingEntry by remember { mutableStateOf<FileEntry?>(null) }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
            if (canNavigateUp) {
                IconButton(onClick = onNavigateUp) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = appString(R.string.cd_up))
                }
            }
            Text(
                text = pathTitle,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp),
            )
            IconButton(onClick = onPinCurrent) {
                Icon(Icons.Outlined.BookmarkBorder, contentDescription = appString(R.string.cd_bookmark))
            }
        }

        KrillionActiveSearchChip(
            query = searchQuery,
            onOpenSearch = { showSearchDialog = true },
            onClear = { onSearchQueryChange("") },
        )

        KrillionEditableFilterBar(
            filters = filters,
            selectedFilterId = selectedFilterId,
            onSelectFilter = onSelectFilter,
            onCreateFilter = onCreateFilter,
            onUpdateFilter = onUpdateFilter,
            onDeleteFilter = onDeleteFilter,
            onMoveFilter = onMoveFilter,
            onResetDefaults = onResetDefaultFilters,
            showRuleField = true,
            ruleHint = appString(R.string.filter_rule_hint),
        )

        if (!hasAllFilesAccess) {
            KrillionPermissionCard(
                title = "All Files Access required",
                subtitle = "Grant storage permission to browse device root folders directly.",
                buttonLabel = "Grant Access",
                onRequestPermission = onRequestAllFilesAccess,
            )
        }

        if (entries.isEmpty()) {
            KrillionEmptyState(
                icon = Icons.Outlined.FolderOpen,
                title = appString(R.string.empty_folder_title),
                subtitle = appString(R.string.empty_folder_sub),
            )
        } else if (gridSort.isGrid) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(gridSort.columns.coerceIn(1, 6)),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 92.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                gridItems(items = entries, key = { it.id }) { entry ->
                    val isSelected = entry.id in selectedIds
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .combinedClickable(
                                onClick = { onEntryClick(entry) },
                                onLongClick = { onEntryLongClick(entry) },
                            ),
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = iconForKind(entry.kind),
                                contentDescription = null,
                                tint = if (entry.isDirectory) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(32.dp),
                            )
                            Text(
                                text = entry.name,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(items = entries, key = { it.id }) { entry ->
                    var menuExpanded by remember { mutableStateOf(false) }
                    val isSelected = entry.id in selectedIds
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .combinedClickable(
                                onClick = { onEntryClick(entry) },
                                onLongClick = { onEntryLongClick(entry) },
                            ),
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (selectedIds.isNotEmpty() && entry.localPath != null) {
                                Checkbox(
                                    checked = isSelected,
                                    onCheckedChange = { onEntryLongClick(entry) },
                                )
                            } else {
                                Icon(
                                    imageVector = iconForKind(entry.kind),
                                    contentDescription = null,
                                    tint = if (entry.isDirectory) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val meta = if (entry.isDirectory) {
                                    appString(R.string.kind_folder)
                                } else {
                                    "${FilesEngine.formatSize(entry.sizeBytes)} • ${DateFormat.getDateInstance(DateFormat.SHORT).format(Date(entry.lastModifiedMillis))}"
                                }
                                Text(
                                    text = meta,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Box {
                                IconButton(onClick = { menuExpanded = true }) {
                                    Icon(Icons.Outlined.MoreVert, contentDescription = appString(DesignR.string.krillion_filter_manage))
                                }
                                KrillionOriginMenu(
                                    expanded = menuExpanded,
                                    onDismissRequest = { menuExpanded = false },
                                    transformOrigin = TransformOrigin(0.92f, 0f),
                                ) {
                                    if (!entry.isDirectory) {
                                        DropdownMenuItem(
                                            text = { Text(appString(R.string.menu_sha256)) },
                                            leadingIcon = { Icon(Icons.Outlined.Fingerprint, null) },
                                            onClick = {
                                                menuExpanded = false
                                                onInspectSha256(entry)
                                            },
                                        )
                                        if (entry.localPath != null) {
                                            DropdownMenuItem(
                                                text = { Text(appString(R.string.btn_inspect_file)) },
                                                leadingIcon = { Icon(Icons.Outlined.Description, null) },
                                                onClick = {
                                                    menuExpanded = false
                                                    inspectingEntry = entry
                                                },
                                            )
                                            val isEnc = FilesEngine.isEncryptedKrillionFile(entry.name)
                                            DropdownMenuItem(
                                                text = { Text(appString(if (isEnc) R.string.menu_decrypt else R.string.menu_encrypt)) },
                                                leadingIcon = { Icon(if (isEnc) Icons.Outlined.LockOpen else Icons.Outlined.Lock, null) },
                                                onClick = {
                                                    menuExpanded = false
                                                    onEncryptOrDecrypt(entry)
                                                },
                                            )
                                            DropdownMenuItem(
                                                text = { Text(appString(R.string.cd_send_lan)) },
                                                leadingIcon = { Icon(Icons.AutoMirrored.Outlined.Send, null) },
                                                onClick = {
                                                    menuExpanded = false
                                                    onStageLan(entry)
                                                },
                                            )
                                        }
                                        DropdownMenuItem(
                                            text = { Text(appString(R.string.menu_open_with)) },
                                            leadingIcon = { Icon(Icons.AutoMirrored.Outlined.OpenInNew, null) },
                                            onClick = {
                                                menuExpanded = false
                                                onOpenExternal(entry)
                                            },
                                        )
                                        DropdownMenuItem(
                                            text = { Text(appString(DesignR.string.krillion_cd_share)) },
                                            leadingIcon = { Icon(Icons.Outlined.Share, null) },
                                            onClick = {
                                                menuExpanded = false
                                                onShareEntry(entry)
                                            },
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = { Text(appString(R.string.dialog_rename)) },
                                        leadingIcon = { Icon(Icons.Outlined.Edit, null) },
                                        onClick = {
                                            menuExpanded = false
                                            onRenameEntry(entry)
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(appString(R.string.menu_delete)) },
                                        leadingIcon = { Icon(Icons.Outlined.DeleteOutline, null) },
                                        onClick = {
                                            menuExpanded = false
                                            onDeleteEntry(entry)
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        }
        KrillionExpandableSearchFab(
            expanded = showSearchDialog,
            query = searchQuery,
            placeholder = appString(R.string.hint_search_files),
            onExpandedChange = { showSearchDialog = it },
            onQueryChange = onSearchQueryChange,
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 84.dp),
        )
    }

    val fileToInspect = inspectingEntry
    if (fileToInspect != null && fileToInspect.localPath != null) {
        var hexMode by remember(fileToInspect.localPath) { mutableStateOf(false) }
        val fileBytes by produceState<ByteArray>(initialValue = ByteArray(0), fileToInspect.localPath) {
            value = withContext(Dispatchers.IO) {
                runCatching {
                    val f = File(fileToInspect.localPath)
                    f.inputStream().use { input ->
                        val buf = ByteArray(65_536)
                        val read = input.read(buf)
                        if (read > 0) buf.copyOf(read) else ByteArray(0)
                    }
                }.getOrDefault(ByteArray(0))
            }
        }
        val effectiveHex = hexMode || !FileInspectorEngine.isLikelyText(fileBytes)
        val preview = remember(fileBytes, effectiveHex) {
            if (effectiveHex) {
                FileInspectorEngine.formatHexDump(fileBytes)
            } else {
                FileInspectorEngine.formatNumberedText(String(fileBytes, Charsets.UTF_8))
            }
        }
        AlertDialog(
            onDismissRequest = { inspectingEntry = null },
            title = { Text(fileToInspect.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { hexMode = false }) { Text(appString(R.string.inspect_mode_text)) }
                        OutlinedButton(onClick = { hexMode = true }) { Text(appString(R.string.inspect_mode_hex)) }
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp),
                    ) {
                        Text(
                            text = preview,
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier
                                .padding(10.dp)
                                .verticalScroll(rememberScrollState()),
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { inspectingEntry = null }) {
                    Text(appString(DesignR.string.krillion_btn_close))
                }
            },
        )
    }
}

@Composable
private fun StorageTab(
    storage: StorageOverview?,
    folderUsage: List<Pair<String, Long>>,
    bookmarks: List<FileBookmark>,
    onOpenWorkspace: () -> Unit,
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
        contentPadding = PaddingValues(16.dp),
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
                    title = appString(R.string.tool_workspace_title),
                    subtitle = appString(R.string.tool_workspace_sub),
                    icon = Icons.Outlined.Folder,
                    onClick = onOpenWorkspace,
                )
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
private fun BookmarksTab(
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
        contentPadding = PaddingValues(16.dp),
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
private fun LanShareTab(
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
        contentPadding = PaddingValues(16.dp),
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

@Composable
private fun BatchRegexRenameDialog(
    entries: List<FileEntry>,
    onDismiss: () -> Unit,
    onConfirm: (pattern: String, replacement: String) -> Unit,
) {
    var pattern by remember { mutableStateOf("") }
    var replacement by remember { mutableStateOf("") }
    val preview = remember(entries, pattern, replacement) {
        FilesEngine.previewBatchRegexRename(entries, pattern, replacement)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(appString(R.string.dialog_batch_rename)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = pattern,
                    onValueChange = { pattern = it },
                    singleLine = true,
                    label = { Text(appString(R.string.field_regex_pattern)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = replacement,
                    onValueChange = { replacement = it },
                    singleLine = true,
                    label = { Text(appString(R.string.field_regex_replacement)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = appString(R.string.batch_rename_preview, preview.size),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                preview.take(4).forEach { (item, target) ->
                    Text(
                        text = "${item.name} -> $target",
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(pattern, replacement) },
                enabled = preview.isNotEmpty(),
            ) {
                Text(appString(R.string.btn_ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(appString(DesignR.string.krillion_btn_cancel))
            }
        },
    )
}

@Composable
private fun DuplicateFinderDialog(
    groups: List<List<String>>,
    workspaceRoot: File,
    onDeleteCopy: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(appString(R.string.btn_scan_duplicates)) },
        text = {
            if (groups.isEmpty()) {
                Text(appString(R.string.duplicates_none))
            } else {
                LazyColumn(
                    modifier = Modifier.height(320.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(items = groups) { group ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = appString(R.string.duplicates_group_title, group.size),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                group.forEach { fullPath ->
                                    val rel = fullPath.removePrefix(workspaceRoot.absolutePath).trimStart(File.separatorChar)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = rel,
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        TextButton(onClick = { onDeleteCopy(fullPath) }) {
                                            Text(appString(R.string.btn_delete_copy), color = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(appString(DesignR.string.krillion_btn_close))
            }
        },
    )
}

@Composable
private fun TextPromptDialog(
    title: String,
    label: String,
    initialValue: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var text by remember { mutableStateOf(initialValue) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text(label) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            Button(onClick = { onConfirm(text.trim()) }, enabled = text.isNotBlank()) {
                Text(appString(R.string.btn_ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(appString(DesignR.string.krillion_btn_cancel))
            }
        },
    )
}

private fun iconForKind(kind: FileKind): ImageVector = when (kind) {
    FileKind.DIRECTORY -> Icons.Outlined.Folder
    FileKind.TEXT -> Icons.Outlined.Description
    FileKind.IMAGE -> Icons.Outlined.Image
    FileKind.AUDIO -> Icons.Outlined.AudioFile
    FileKind.VIDEO -> Icons.Outlined.VideoFile
    FileKind.ARCHIVE -> Icons.Outlined.Archive
    FileKind.PDF -> Icons.Outlined.PictureAsPdf
    FileKind.APK -> Icons.Outlined.Android
    FileKind.OTHER -> Icons.AutoMirrored.Outlined.InsertDriveFile
}

private fun openWithSystem(
    context: Context,
    repository: FilesRepository,
    entry: FileEntry,
    alwaysShowChooser: Boolean = false,
    onError: (String) -> Unit,
) {
    val uri = repository.resolveContentUri(entry)
    if (uri == null) {
        onError(context.getString(R.string.msg_no_viewer))
        return
    }
    val effectiveMime = if (entry.mimeType.isNotBlank() && entry.mimeType != "application/octet-stream") {
        entry.mimeType
    } else {
        FilesEngine.resolveMimeType(entry.name, false)
    }
    val shouldShowChooser = alwaysShowChooser || entry.kind == FileKind.IMAGE || entry.kind == FileKind.VIDEO
    val needsNewTask = context !is android.app.Activity

    fun buildViewIntent(mime: String): Intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, mime)
        clipData = ClipData.newRawUri(entry.name, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        if (needsNewTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun launch(intent: Intent, useChooser: Boolean) {
        val target = if (useChooser) {
            Intent.createChooser(intent, context.getString(R.string.menu_open_with)).apply {
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (needsNewTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } else {
            intent
        }
        context.startActivity(target)
    }

    runCatching {
        launch(buildViewIntent(effectiveMime), shouldShowChooser)
    }.recoverCatching {
        val wildcardMime = when (entry.kind) {
            FileKind.IMAGE -> "image/*"
            FileKind.VIDEO -> "video/*"
            FileKind.AUDIO -> "audio/*"
            else -> "*/*"
        }
        launch(buildViewIntent(wildcardMime), true)
    }.onFailure {
        onError(context.getString(R.string.msg_no_viewer))
    }
}

private fun shareEntry(
    context: Context,
    repository: FilesRepository,
    entry: FileEntry,
    onError: (String) -> Unit,
) {
    val uri = repository.resolveContentUri(entry)
    if (uri == null) {
        onError(context.getString(R.string.msg_action_failed))
        return
    }
    val needsNewTask = context !is android.app.Activity
    runCatching {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = entry.mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri(entry.name, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, entry.name).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (needsNewTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }.onFailure {
        onError(context.getString(R.string.msg_action_failed))
    }
}

private fun resolveDisplayName(context: Context, uri: Uri): String? = runCatching {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
        if (c.moveToFirst()) c.getString(0) else null
    }
}.getOrNull()
