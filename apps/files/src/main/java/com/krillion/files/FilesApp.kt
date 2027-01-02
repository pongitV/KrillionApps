package com.krillion.files

import com.krillion.files.ui.*
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.DriveFileMove
import androidx.compose.material.icons.automirrored.outlined.InsertDriveFile
import androidx.compose.material.icons.automirrored.outlined.NoteAdd
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.DataObject
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.VideoFile
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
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
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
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
import com.krillion.core.designsystem.components.LocalKrillionDockBottomPadding
import com.krillion.core.designsystem.components.krillionListPaddingWithDock
import com.krillion.core.designsystem.components.withoutBottom
import com.krillion.core.designsystem.components.KrillionBundledCard
import com.krillion.core.designsystem.components.KrillionIconBadge
import com.krillion.core.designsystem.components.KrillionPrimaryFab
import com.krillion.core.designsystem.components.KrillionTabTransition
import com.krillion.core.designsystem.components.KrillionTokens
import com.krillion.core.designsystem.components.krillionPressScale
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
import com.krillion.core.designsystem.components.KrillionSettingsGroupRows
import com.krillion.core.designsystem.components.KrillionSettingsScreen
import com.krillion.core.designsystem.components.KrillionSortOption
import com.krillion.core.designsystem.components.KrillionSwitchRow
import com.krillion.core.designsystem.components.KrillionTopAppBar
import com.krillion.core.designsystem.locale.LocalAppResources
import com.krillion.core.designsystem.locale.appString
import com.krillion.files.data.FileEntryThumbnailLoader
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
    onSetSelectedEntries: (List<String>) -> Unit,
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
    isPickerMode: Boolean = false,
    onPickEntryUri: (Uri) -> Unit = {},
    pendingSendUri: Uri? = null,
    onConsumePendingSendUri: () -> Unit = {},
    pendingViewUri: Uri? = null,
    onConsumePendingViewUri: () -> Unit = {},
    defaultReceiveDir: File? = null,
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
                sortFieldId = runCatching { FileSortOrder.valueOf(initialPrefs.sortField) }
                    .getOrDefault(sortOrder)
                    .name,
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
    var canInstallPackages by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.O || context.packageManager.canRequestPackageInstalls(),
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
                val installAllowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
                    context.packageManager.canRequestPackageInstalls()
                if (installAllowed != canInstallPackages) {
                    canInstallPackages = installAllowed
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var showCreateTextFileDialog by remember { mutableStateOf(false) }
    var searchExpanded by remember { mutableStateOf(false) }
    var renamingEntry by remember { mutableStateOf<FileEntry?>(null) }
    var pendingDeleteEntry by remember { mutableStateOf<FileEntry?>(null) }
    var pendingBatchDeleteEntries by remember { mutableStateOf<List<FileEntry>?>(null) }
    var multiInfoEntries by remember { mutableStateOf<List<FileEntry>?>(null) }
    var openAsEntry by remember { mutableStateOf<FileEntry?>(null) }
    var clipboardEntries by remember { mutableStateOf<Pair<List<FileEntry>, Boolean>?>(null) } // items to isMove
    var editingTextEntry by remember { mutableStateOf<Pair<FileEntry, String>?>(null) }
    var viewingDocument by remember { mutableStateOf<Triple<String, File?, Uri?>?>(null) }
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

    val inspectExternalZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val name = resolveDisplayName(context, uri) ?: "archive.zip"
        coroutineScope.launch {
            val list = repository.inspectZipUri(uri, name)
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
        val stageDir = File(context.cacheDir, "lan_stage").apply { mkdirs() }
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

    val filteredEntries = remember(entries, searchQuery, sortOrder, database.showHiddenFiles, gridSort.sortAscending) {
        FilesEngine.sortAndFilter(
            entries = entries,
            query = searchQuery,
            sortOrder = sortOrder,
            customFilter = null,
            showHidden = database.showHiddenFiles,
            ascending = gridSort.sortAscending,
        )
    }

    val canNavigateUp = when (currentLocation) {
        is BrowseLocation.Local -> currentLocation.dir.absolutePath != repository.storageRootDir.absolutePath
        is BrowseLocation.Saf -> true
    }

    LaunchedEffect(pendingSendUri) {
        val uri = pendingSendUri ?: return@LaunchedEffect
        onConsumePendingSendUri()
        val displayName = resolveDisplayName(context, uri) ?: "shared_${System.currentTimeMillis()}"
        val targetDir = (currentLocation as? BrowseLocation.Local)?.dir
            ?: defaultReceiveDir
            ?: File(context.filesDir, "received").apply { mkdirs() }
        val ok = repository.importUriIntoDirectory(uri, targetDir, displayName)
        if (ok) {
            onRefresh()
            showMessage(appResources.getString(R.string.msg_copied_multi, 1))
        } else {
            showMessage(appResources.getString(R.string.msg_action_failed))
        }
    }

    LaunchedEffect(pendingViewUri) {
        val uri = pendingViewUri ?: return@LaunchedEffect
        onConsumePendingViewUri()
        val displayName = resolveDisplayName(context, uri) ?: "document.pdf"
        viewingDocument = Triple(displayName, null, uri)
    }

    BackHandler(
        enabled = showSettingsScreen ||
            selectedEntryIds.isNotEmpty() ||
            (selectedTab == FilesTab.BROWSE && canNavigateUp),
    ) {
        when {
            showSettingsScreen -> onShowSettingsScreen(false)
            selectedEntryIds.isNotEmpty() -> onClearSelection()
            selectedTab == FilesTab.BROWSE && canNavigateUp -> onNavigateUp()
        }
    }
    com.krillion.core.designsystem.components.KrillionTabBackStackHandler(
        currentTab = selectedTab,
        onNavigateToTab = onSelectTab,
        enabled = !showSettingsScreen && selectedEntryIds.isEmpty() && !(selectedTab == FilesTab.BROWSE && canNavigateUp),
    )

    val navItems = FilesTab.entries.map { tab ->
        val label = appString(tab.labelRes)
        KrillionNavItem(label = label, icon = tab.unselectedIcon, selectedIcon = tab.selectedIcon, contentDescription = label)
    }

    KrillionAdaptiveNavigationLayout(
        items = navItems,
        selectedIndex = selectedTab.ordinal,
        onSelect = { idx -> onSelectTab(FilesTab.entries[idx]) },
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
                onOpenGridSort = if (selectedTab == FilesTab.BROWSE) {
                    { showGridSortDialog = true }
                } else {
                    null
                },
            )
        },
        bottomBar = {
            if (!isExpandedWidth && !showSettingsScreen && !(selectedTab == FilesTab.BROWSE && searchExpanded)) {
                KrillionGlideNavigationBar(
                    items = navItems,
                    selectedIndex = selectedTab.ordinal,
                    onSelect = { idx -> onSelectTab(FilesTab.entries[idx]) },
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
                defaultAppConfig = KrillionDefaultAppConfig(
                    title = "Default files app",
                    subtitle = "Manage all-files access or system defaults",
                    fallbackSettingsAction = Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS,
                ),
                modifier = Modifier.padding(innerPadding),
                extraSections = {
                    KrillionSettingsGroupRows(title = appString(R.string.section_files_prefs)) {
                        KrillionSwitchRow(
                            title = appString(R.string.pref_show_hidden_title),
                            subtitle = appString(R.string.pref_show_hidden_sub),
                            icon = if (database.showHiddenFiles) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                            checked = database.showHiddenFiles,
                            onCheckedChange = { show ->
                                coroutineScope.launch { repository.setShowHiddenFiles(show) }
                            },
                        )
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            KrillionPreferenceRow(
                                title = appString(R.string.pref_install_unknown_title),
                                subtitle = appString(
                                    if (canInstallPackages) R.string.pref_install_unknown_allowed
                                    else R.string.pref_install_unknown_denied,
                                ),
                                icon = Icons.Outlined.Android,
                                onClick = {
                                    val launchCtx = context.findActivity() ?: context
                                    val extraFlags = if (launchCtx is Activity) 0 else Intent.FLAG_ACTIVITY_NEW_TASK
                                    runCatching {
                                        launchCtx.startActivity(
                                            Intent(
                                                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                                Uri.parse("package:${context.packageName}"),
                                            ).addFlags(extraFlags),
                                        )
                                    }.onFailure {
                                        runCatching {
                                            launchCtx.startActivity(
                                                Intent(Settings.ACTION_SECURITY_SETTINGS).addFlags(extraFlags),
                                            )
                                        }
                                    }
                                },
                            )
                        }
                    }
                    com.krillion.core.designsystem.components.KrillionShizukuSettingsCard(
                        benefitDescription = appString(R.string.shizuku_files_benefit),
                    )
                },
            )
        } else {
            androidx.compose.runtime.CompositionLocalProvider(
                LocalKrillionDockBottomPadding provides innerPadding.calculateBottomPadding(),
            ) {
            val contentModifier = Modifier
                .fillMaxSize()
                .padding(innerPadding.withoutBottom())

            when (activeTab) {
                FilesTab.BROWSE -> BrowseTab(
                    location = currentLocation,
                    canNavigateUp = canNavigateUp,
                    workspaceRoot = repository.storageRootDir,
                    entries = filteredEntries,
                    gridSort = gridSort,
                    sortOrder = sortOrder,
                    showSortMenu = showSortMenu,
                    onShowSortMenuChange = { showSortMenu = it },
                    onSelectSortOrder = { nextOrder ->
                        onSortOrderChange(nextOrder)
                        gridSort = gridSort.copy(sortFieldId = nextOrder.name)
                        viewPrefsRepo.saveGridSort(gridSort.isGrid, gridSort.columns, nextOrder.name, gridSort.sortAscending)
                    },
                    onToggleSortDirection = {
                        val nextAsc = !gridSort.sortAscending
                        gridSort = gridSort.copy(sortAscending = nextAsc)
                        viewPrefsRepo.saveGridSort(gridSort.isGrid, gridSort.columns, sortOrder.name, nextAsc)
                    },
                    onCreateFolder = { showCreateFolderDialog = true },
                    onCreateTextFile = { showCreateTextFileDialog = true },
                    onEditAsText = { entry ->
                        coroutineScope.launch {
                            val text = repository.readTextFull(entry)
                            if (text != null) {
                                editingTextEntry = entry to text
                            } else {
                                showMessage(appResources.getString(R.string.msg_action_failed))
                            }
                        }
                    },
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
                    clipboardInfo = clipboardEntries?.let { (items, isMove) -> items.size to isMove },
                    onPasteClipboard = {
                        val cb = clipboardEntries ?: return@BrowseTab
                        val destDir = (currentLocation as? BrowseLocation.Local)?.dir ?: return@BrowseTab
                        clipboardEntries = null
                        coroutineScope.launch {
                            val count = repository.copyOrMoveLocalEntries(cb.first, destDir, cb.second)
                            onRefresh()
                            showMessage(
                                appResources.getString(
                                    if (cb.second) R.string.msg_moved_multi else R.string.msg_copied_multi,
                                    count,
                                ),
                            )
                        }
                    },
                    onCancelClipboard = { clipboardEntries = null },
                    onClearSelection = onClearSelection,
                    onToggleSelectAll = {
                        if (selectedEntryIds.size >= filteredEntries.size && filteredEntries.isNotEmpty()) {
                            onClearSelection()
                        } else {
                            onSetSelectedEntries(filteredEntries.map { it.id })
                        }
                    },
                    onBatchCopy = {
                        val picked = entries.filter { it.id in selectedEntryIds && it.localPath != null }
                        if (picked.isNotEmpty()) {
                            clipboardEntries = picked to false
                            onClearSelection()
                            showMessage(appResources.getString(R.string.banner_clipboard_copy, picked.size))
                        }
                    },
                    onBatchMove = {
                        val picked = entries.filter { it.id in selectedEntryIds && it.localPath != null }
                        if (picked.isNotEmpty()) {
                            clipboardEntries = picked to true
                            onClearSelection()
                            showMessage(appResources.getString(R.string.banner_clipboard_move, picked.size))
                        }
                    },
                    onBatchRenameAction = {
                        val picked = entries.filter { it.id in selectedEntryIds }
                        if (picked.size == 1) {
                            renamingEntry = picked.first()
                        } else if (picked.isNotEmpty()) {
                            showBatchRenameDialog = true
                        }
                    },
                    onBatchZipAction = { showCompressDialog = true },
                    onBatchExtractAction = {
                        val picked = entries.firstOrNull { it.id in selectedEntryIds } ?: return@BrowseTab
                        if (FilesEngine.isZipArchive(picked.name)) {
                            onClearSelection()
                            coroutineScope.launch {
                                zipDialogEntries = repository.inspectZip(picked)
                                zipDialogTitle = picked.name
                                zipSourceEntry = picked
                                zipSourceUri = null
                            }
                        }
                    },
                    onBatchCryptoAction = {
                        val picked = entries.firstOrNull { it.id in selectedEntryIds && !it.isDirectory && it.localPath != null } ?: return@BrowseTab
                        onClearSelection()
                        cryptoTargetEntry = picked to FilesEngine.isEncryptedKrillionFile(picked.name)
                    },
                    onBatchLanAction = {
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
                    onBatchShareAction = {
                        val picked = entries.filter { it.id in selectedEntryIds && !it.isDirectory }
                        if (picked.isNotEmpty()) {
                            shareEntries(context, repository, picked) { showMessage(it) }
                        }
                    },
                    onBatchOpenAction = {
                        val target = entries.firstOrNull { it.id in selectedEntryIds && !it.isDirectory } ?: return@BrowseTab
                        onClearSelection()
                        if (target.name.endsWith(".apk", ignoreCase = true)) {
                            openWithSystem(context, repository, target, alwaysShowChooser = true) { showMessage(it) }
                        } else {
                            openAsEntry = target
                        }
                    },
                    onBatchInfoAction = {
                        val picked = entries.filter { it.id in selectedEntryIds }
                        if (picked.size == 1 && !picked.first().isDirectory) {
                            val target = picked.first()
                            onClearSelection()
                            coroutineScope.launch {
                                val hash = repository.computeSha256(target) ?: "-"
                                propertiesData = target to hash
                            }
                        } else if (picked.isNotEmpty()) {
                            multiInfoEntries = picked
                        }
                    },
                    onBatchDeleteAction = {
                        val picked = entries.filter { it.id in selectedEntryIds }
                        if (picked.isNotEmpty()) {
                            pendingBatchDeleteEntries = picked
                        }
                    },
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
                        if (selectedEntryIds.isNotEmpty()) {
                            onToggleSelectEntry(entry.id)
                            return@BrowseTab
                        }
                        when {
                            entry.isDirectory -> onOpenDirectory(entry)
                            isPickerMode -> {
                                val picked = repository.resolveContentUri(entry)
                                if (picked != null) {
                                    onPickEntryUri(picked)
                                } else {
                                    showMessage(appResources.getString(R.string.msg_action_failed))
                                }
                            }
                            FilesEngine.isEncryptedKrillionFile(entry.name) -> {
                                cryptoTargetEntry = entry to true
                            }
                            FilesEngine.isOfficeOrPdfViewable(entry.name) -> {
                                val local = entry.localPath?.let(::File)?.takeIf { it.isFile }
                                val uri = if (local == null) repository.resolveContentUri(entry) else null
                                viewingDocument = Triple(entry.name, local, uri)
                            }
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
                                    val text = repository.readTextFull(entry)
                                    if (text != null) {
                                        editingTextEntry = entry to text
                                    } else {
                                        showMessage(appResources.getString(R.string.msg_action_failed))
                                    }
                                }
                            }
                            else -> openWithSystem(
                                context = context,
                                repository = repository,
                                entry = entry,
                                alwaysShowChooser = false,
                                onNeedOpenAs = { openAsEntry = entry },
                            ) { showMessage(it) }
                        }
                    },
                    onEntryLongClick = { entry ->
                        onToggleSelectEntry(entry.id)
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
                    onOpenAs = { entry -> openAsEntry = entry },
                    onShareEntry = { entry -> shareEntry(context, repository, entry) { showMessage(it) } },
                    onRenameEntry = { renamingEntry = it },
                    onDeleteEntry = { pendingDeleteEntry = it },
                    searchExpanded = searchExpanded,
                    onSearchExpandedChange = { searchExpanded = it },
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
                    onLinkFolder = { linkFolderLauncher.launch(null) },
                    onInspectZip = { inspectExternalZipLauncher.launch(arrayOf("application/zip", "application/x-zip-compressed", "*/*")) },
                    onComputeSha256 = { computeExternalShaLauncher.launch(arrayOf("*/*")) },
                    onScanDuplicates = {
                        coroutineScope.launch {
                            duplicateGroups = repository.findDuplicatesInDirectory(repository.storageRootDir)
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
                    FileSortOrder.TYPE_ASC -> R.string.sort_type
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

    pendingBatchDeleteEntries?.let { targets ->
        KrillionConfirmDialog(
            title = appString(R.string.confirm_delete_multi_title, targets.size),
            message = appString(R.string.confirm_delete_multi_msg, targets.size),
            onConfirm = {
                pendingBatchDeleteEntries = null
                coroutineScope.launch {
                    val deleted = repository.deleteEntries(targets)
                    onClearSelection()
                    onRefresh()
                    showMessage(appResources.getString(R.string.msg_deleted_multi, deleted))
                }
            },
            onDismiss = { pendingBatchDeleteEntries = null },
        )
    }

    if (showCreateTextFileDialog) {
        TextPromptDialog(
            title = appString(R.string.dialog_new_text_file),
            label = appString(R.string.field_file_name),
            initialValue = "note.txt",
            onDismiss = { showCreateTextFileDialog = false },
            onConfirm = { fileName ->
                showCreateTextFileDialog = false
                coroutineScope.launch {
                    val created = when (currentLocation) {
                        is BrowseLocation.Local -> repository.createLocalTextFile(currentLocation.dir, fileName)
                        is BrowseLocation.Saf -> repository.createSafTextFile(
                            Uri.parse(currentLocation.treeUriString),
                            currentLocation.docId,
                            fileName,
                        )
                    }
                    if (created != null) {
                        onRefresh()
                        editingTextEntry = created to ""
                        showMessage(appResources.getString(R.string.msg_file_created))
                    } else {
                        showMessage(appResources.getString(R.string.msg_action_failed))
                    }
                }
            },
        )
    }

    editingTextEntry?.let { (entry, initialContent) ->
        NativeTextEditorDialog(
            entry = entry,
            initialContent = initialContent,
            onSave = { updated ->
                val ok = repository.writeTextContent(entry, updated)
                if (ok) onRefresh()
                showMessage(appResources.getString(if (ok) R.string.msg_file_saved else R.string.msg_action_failed))
                ok
            },
            onShare = { body ->
                KrillionShareHelper.sharePlainText(
                    context = context,
                    title = entry.name,
                    body = body,
                    chooserTitle = appResources.getString(DesignR.string.krillion_cd_share),
                )
            },
            onDismiss = { editingTextEntry = null },
        )
    }

    viewingDocument?.let { (docName, localFile, uri) ->
        NativeDocumentViewerDialog(
            displayName = docName,
            localFile = localFile,
            contentUri = uri,
            onOpenExternal = {
                val targetUri = uri ?: localFile?.let {
                    runCatching {
                        androidx.core.content.FileProvider.getUriForFile(
                            context,
                            "${context.packageName}.fileprovider",
                            it,
                        )
                    }.getOrNull()
                }
                if (targetUri != null) {
                    val mime = FilesEngine.resolveMimeType(docName, false)
                    val intent = Intent(Intent.ACTION_VIEW)
                        .setDataAndType(targetUri, mime)
                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    runCatching {
                        context.startActivity(Intent.createChooser(intent, appResources.getString(R.string.menu_open_with)))
                    }.onFailure {
                        showMessage(appResources.getString(R.string.msg_no_viewer))
                    }
                }
            },
            onShare = {
                val targetUri = uri ?: localFile?.let {
                    runCatching {
                        androidx.core.content.FileProvider.getUriForFile(
                            context,
                            "${context.packageName}.fileprovider",
                            it,
                        )
                    }.getOrNull()
                }
                if (targetUri != null) {
                    val intent = Intent(Intent.ACTION_SEND)
                        .setType(FilesEngine.resolveMimeType(docName, false))
                        .putExtra(Intent.EXTRA_STREAM, targetUri)
                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    runCatching {
                        context.startActivity(Intent.createChooser(intent, appResources.getString(DesignR.string.krillion_cd_share)))
                    }
                }
            },
            onShowMessage = { showMessage(it) },
            onDismiss = { viewingDocument = null },
        )
    }

    openAsEntry?.let { target ->
        OpenAsDialog(
            entryName = target.name,
            onDismiss = { openAsEntry = null },
            onOpenInternalText = {
                coroutineScope.launch {
                    val text = repository.readTextFull(target)
                    if (text != null) {
                        editingTextEntry = target to text
                    } else {
                        showMessage(appResources.getString(R.string.msg_action_failed))
                    }
                }
            },
            onOpenWithMime = { mime ->
                openWithSystem(
                    context = context,
                    repository = repository,
                    entry = target,
                    alwaysShowChooser = true,
                    mimeOverride = mime,
                ) { showMessage(it) }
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
                                localEntry != null -> repository.extractZipToDirectory(localEntry)
                                uriPair != null -> repository.extractZipUriToDirectory(uriPair.first, uriPair.second)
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
                val destDir = (currentLocation as? BrowseLocation.Local)?.dir ?: repository.storageRootDir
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
        BatchRenameDialog(
            entries = selectedItems,
            onDismiss = { showBatchRenameDialog = false },
            onConfirmPairs = { pairs ->
                showBatchRenameDialog = false
                coroutineScope.launch {
                    val count = repository.batchRenamePairs(pairs)
                    onClearSelection()
                    onRefresh()
                    showMessage(appResources.getString(R.string.msg_batch_renamed, count))
                }
            },
        )
    }

    multiInfoEntries?.let { targets ->
        val fileCount = targets.count { !it.isDirectory }
        val dirCount = targets.count { it.isDirectory }
        val totalBytes = targets.filter { !it.isDirectory }.sumOf { it.sizeBytes }
        AlertDialog(
            onDismissRequest = { multiInfoEntries = null },
            title = { Text(appString(R.string.dialog_multi_info_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = appString(R.string.multi_info_summary, targets.size, fileCount, dirCount),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = appString(R.string.multi_info_total_size, FilesEngine.formatSize(totalBytes)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { multiInfoEntries = null }) {
                    Text(appString(DesignR.string.krillion_btn_close))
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
            workspaceRoot = repository.storageRootDir,
            onDeleteCopy = { path ->
                coroutineScope.launch {
                    if (repository.deleteFilePath(path)) {
                        duplicateGroups = repository.findDuplicatesInDirectory(repository.storageRootDir)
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
    sortOrder: FileSortOrder,
    showSortMenu: Boolean,
    onShowSortMenuChange: (Boolean) -> Unit,
    onSelectSortOrder: (FileSortOrder) -> Unit,
    onToggleSortDirection: () -> Unit,
    onCreateFolder: () -> Unit,
    onCreateTextFile: () -> Unit,
    onEditAsText: (FileEntry) -> Unit,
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
    clipboardInfo: Pair<Int, Boolean>?,
    onPasteClipboard: () -> Unit,
    onCancelClipboard: () -> Unit,
    onClearSelection: () -> Unit,
    onToggleSelectAll: () -> Unit,
    onBatchCopy: () -> Unit,
    onBatchMove: () -> Unit,
    onBatchRenameAction: () -> Unit,
    onBatchZipAction: () -> Unit,
    onBatchExtractAction: () -> Unit,
    onBatchCryptoAction: () -> Unit,
    onBatchLanAction: () -> Unit,
    onBatchShareAction: () -> Unit,
    onBatchOpenAction: () -> Unit,
    onBatchInfoAction: () -> Unit,
    onBatchDeleteAction: () -> Unit,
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
    onOpenAs: (FileEntry) -> Unit,
    onShareEntry: (FileEntry) -> Unit,
    onRenameEntry: (FileEntry) -> Unit,
    onDeleteEntry: (FileEntry) -> Unit,
    searchExpanded: Boolean,
    onSearchExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pathTitle = when (location) {
        is BrowseLocation.Local -> {
            val rel = location.dir.absolutePath.removePrefix(workspaceRoot.absolutePath).trimStart(File.separatorChar)
            if (rel.isEmpty()) appString(R.string.workspace_root_label) else rel
        }
        is BrowseLocation.Saf -> location.trail.joinToString(" / ") { it.second }
    }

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
            Box {
                IconButton(onClick = { onShowSortMenuChange(true) }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Sort,
                        contentDescription = appString(R.string.cd_sort),
                    )
                }
                KrillionOriginMenu(
                    expanded = showSortMenu,
                    onDismissRequest = { onShowSortMenuChange(false) },
                    transformOrigin = TransformOrigin(0.9f, 0f),
                ) {
                    FileSortOrder.entries.forEach { order ->
                        val labelRes = when (order) {
                            FileSortOrder.NAME_ASC -> R.string.sort_name
                            FileSortOrder.SIZE_DESC -> R.string.sort_size
                            FileSortOrder.MODIFIED_DESC -> R.string.sort_date
                            FileSortOrder.TYPE_ASC -> R.string.sort_type
                        }
                        val selected = sortOrder == order
                        DropdownMenuItem(
                            text = { Text(appString(labelRes), fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal) },
                            trailingIcon = if (selected) {
                                { Icon(Icons.Outlined.Check, null, tint = MaterialTheme.colorScheme.primary) }
                            } else {
                                null
                            },
                            onClick = {
                                onSelectSortOrder(order)
                                onShowSortMenuChange(false)
                            },
                        )
                    }
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = {
                            Text(
                                appString(
                                    if (gridSort.sortAscending) DesignR.string.krillion_sort_asc else DesignR.string.krillion_sort_desc,
                                ),
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = if (gridSort.sortAscending) Icons.Outlined.ArrowUpward else Icons.Outlined.ArrowDownward,
                                contentDescription = null,
                            )
                        },
                        onClick = {
                            onToggleSortDirection()
                            onShowSortMenuChange(false)
                        },
                    )
                }
            }
            IconButton(onClick = onCreateFolder) {
                Icon(Icons.Outlined.CreateNewFolder, contentDescription = appString(R.string.cd_new_folder))
            }
            IconButton(onClick = onCreateTextFile) {
                Icon(Icons.AutoMirrored.Outlined.NoteAdd, contentDescription = appString(R.string.cd_new_text_file))
            }
            IconButton(onClick = onPinCurrent) {
                Icon(Icons.Outlined.BookmarkBorder, contentDescription = appString(R.string.cd_bookmark))
            }
        }

        KrillionActiveSearchChip(
            query = searchQuery,
            onOpenSearch = { onSearchExpandedChange(true) },
            onClear = { onSearchQueryChange("") },
        )

        if (clipboardInfo != null && location is BrowseLocation.Local) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Outlined.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(
                        text = appString(
                            if (clipboardInfo.second) R.string.banner_clipboard_move else R.string.banner_clipboard_copy,
                            clipboardInfo.first,
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    TextButton(onClick = onCancelClipboard) {
                        Text(appString(DesignR.string.krillion_btn_cancel))
                    }
                    Button(onClick = onPasteClipboard) {
                        Text(appString(R.string.btn_paste_here))
                    }
                }
            }
        }

        if (!hasAllFilesAccess) {
            KrillionPermissionCard(
                title = "All Files Access required",
                subtitle = "Grant storage permission to browse device root folders directly.",
                buttonLabel = "Grant Access",
                onRequestPermission = onRequestAllFilesAccess,
            )
        }

        // Keep full width so selecting files NEVER pushes/compresses items; side bar floats cleanly with shadow
        if (entries.isEmpty()) {
            KrillionEmptyState(
                icon = Icons.Outlined.FolderOpen,
                title = appString(R.string.empty_folder_title),
                subtitle = appString(R.string.empty_folder_sub),
            )
        } else if (gridSort.isGrid) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(gridSort.columns.coerceIn(1, 6)),
                contentPadding = krillionListPaddingWithDock(PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 92.dp)),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                gridItems(items = entries, key = { it.id }) { entry ->
                    val isSelected = entry.id in selectedIds
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .krillionPressScale()
                            .combinedClickable(
                                onClick = { onEntryClick(entry) },
                                onLongClick = { onEntryLongClick(entry) },
                            ),
                        shape = RoundedCornerShape(KrillionTokens.CardRadius),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            val (_, entryTint) = fileIconAndTint(entry, MaterialTheme.colorScheme.primary)
                            Box(contentAlignment = Alignment.TopEnd) {
                                FileEntryIcon(
                                    entry = entry,
                                    size = 52.dp,
                                    iconSize = 26.dp,
                                    cornerRadius = 12.dp,
                                )
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Outlined.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier
                                            .size(20.dp)
                                            .background(MaterialTheme.colorScheme.surface, CircleShape),
                                    )
                                }
                            }
                            Text(
                                text = entry.name,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val extBadge = fileExtensionBadge(entry)
                            if (extBadge != null) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = entryTint.copy(alpha = 0.14f),
                                ) {
                                    Text(
                                        text = extBadge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = entryTint,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = krillionListPaddingWithDock(PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 92.dp)),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(items = entries, key = { it.id }) { entry ->
                    var menuExpanded by remember { mutableStateOf(false) }
                    val isSelected = entry.id in selectedIds
                    val (entryIcon, kindTint) = fileIconAndTint(entry, MaterialTheme.colorScheme.primary)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .krillionPressScale()
                            .combinedClickable(
                                onClick = { onEntryClick(entry) },
                                onLongClick = { onEntryLongClick(entry) },
                            ),
                        shape = RoundedCornerShape(KrillionTokens.CardRadius),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        },
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outlineVariant,
                        ),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(contentAlignment = Alignment.BottomEnd) {
                                FileEntryIcon(
                                    entry = entry,
                                    size = 44.dp,
                                    iconSize = 22.dp,
                                    cornerRadius = 10.dp,
                                )
                                if (selectedIds.isNotEmpty()) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.surface),
                                        modifier = Modifier.size(18.dp),
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Outlined.Check,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.padding(2.dp).fillMaxSize(),
                                            )
                                        }
                                    }
                                }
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
                                    val extTag = fileExtensionBadge(entry)?.let { "$it • " }.orEmpty()
                                    "$extTag${FilesEngine.formatSize(entry.sizeBytes)} • ${DateFormat.getDateInstance(DateFormat.SHORT).format(Date(entry.lastModifiedMillis))}"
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
                                            text = { Text(appString(R.string.menu_edit_text)) },
                                            leadingIcon = { Icon(Icons.Outlined.Edit, null) },
                                            onClick = {
                                                menuExpanded = false
                                                onEditAsText(entry)
                                            },
                                        )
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
                                            text = { Text(appString(R.string.menu_open_as)) },
                                            leadingIcon = { Icon(Icons.Outlined.Description, null) },
                                            onClick = {
                                                menuExpanded = false
                                                onOpenAs(entry)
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

        // Compute live selection directly during composition (NO remember on SnapshotStateList!)
        val selectedSet = selectedIds.toSet()
        val selectedEntriesList = entries.filter { it.id in selectedSet }
        val hasLocalSelected = selectedEntriesList.any { it.localPath != null }
        val hasFileSelected = selectedEntriesList.any { !it.isDirectory }
        val singleZipSelected = selectedEntriesList.size == 1 && FilesEngine.isZipArchive(selectedEntriesList.first().name)
        val singleLocalFile = selectedEntriesList.size == 1 && !selectedEntriesList.first().isDirectory && selectedEntriesList.first().localPath != null
        val singleFileSelected = selectedEntriesList.size == 1 && !selectedEntriesList.first().isDirectory

        // Soft floating gradient shadow backdrop behind the side rail so files remain untouched underneath
        AnimatedVisibility(
            visible = selectedIds.isNotEmpty(),
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .width(116.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.50f)),
                        ),
                    ),
            )
        }

        AnimatedVisibility(
            visible = selectedIds.isNotEmpty(),
            enter = fadeIn() + slideInHorizontally { it },
            exit = fadeOut() + slideOutHorizontally { it },
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 10.dp, top = 8.dp, bottom = 84.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shadowElevation = 14.dp,
                modifier = Modifier.width(72.dp),
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    // Selection count + Close
                    Surface(
                        onClick = onClearSelection,
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(vertical = 6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = appString(DesignR.string.krillion_btn_close),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "${selectedIds.size}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp, horizontal = 8.dp))
                    SelectionRailButton(
                        icon = Icons.Outlined.SelectAll,
                        label = appString(R.string.action_all),
                        onClick = onToggleSelectAll,
                    )
                    SelectionRailButton(
                        icon = Icons.Outlined.DriveFileRenameOutline,
                        label = appString(R.string.action_rename_short),
                        onClick = onBatchRenameAction,
                    )
                    if (hasLocalSelected) {
                        SelectionRailButton(
                            icon = Icons.Outlined.ContentCopy,
                            label = appString(R.string.action_copy),
                            onClick = onBatchCopy,
                        )
                        SelectionRailButton(
                            icon = Icons.AutoMirrored.Outlined.DriveFileMove,
                            label = appString(R.string.action_move),
                            onClick = onBatchMove,
                        )
                        SelectionRailButton(
                            icon = Icons.Outlined.Archive,
                            label = appString(R.string.action_zip_short),
                            onClick = onBatchZipAction,
                        )
                    }
                    if (singleZipSelected) {
                        SelectionRailButton(
                            icon = Icons.Outlined.Unarchive,
                            label = appString(R.string.action_extract_short),
                            onClick = onBatchExtractAction,
                        )
                    }
                    if (singleLocalFile) {
                        val isEnc = FilesEngine.isEncryptedKrillionFile(selectedEntriesList.first().name)
                        SelectionRailButton(
                            icon = if (isEnc) Icons.Outlined.LockOpen else Icons.Outlined.Lock,
                            label = appString(if (isEnc) R.string.action_decrypt_short else R.string.action_encrypt_short),
                            onClick = onBatchCryptoAction,
                        )
                    }
                    if (hasLocalSelected && hasFileSelected) {
                        SelectionRailButton(
                            icon = Icons.Outlined.WifiTethering,
                            label = appString(R.string.action_lan_short),
                            onClick = onBatchLanAction,
                        )
                    }
                    if (singleFileSelected) {
                        SelectionRailButton(
                            icon = Icons.AutoMirrored.Outlined.OpenInNew,
                            label = appString(R.string.action_open_short),
                            onClick = onBatchOpenAction,
                        )
                    }
                    if (hasFileSelected) {
                        SelectionRailButton(
                            icon = Icons.Outlined.Share,
                            label = appString(R.string.action_share_short),
                            onClick = onBatchShareAction,
                        )
                    }
                    SelectionRailButton(
                        icon = Icons.Outlined.Info,
                        label = appString(R.string.action_info_short),
                        onClick = onBatchInfoAction,
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp, horizontal = 8.dp))
                    SelectionRailButton(
                        icon = Icons.Outlined.DeleteOutline,
                        label = appString(R.string.action_delete_short),
                        tint = MaterialTheme.colorScheme.error,
                        onClick = onBatchDeleteAction,
                    )
                }
            }
        }

        if (selectedIds.isEmpty()) {
            KrillionExpandableSearchFab(
                expanded = searchExpanded,
                query = searchQuery,
                placeholder = appString(R.string.hint_search_files),
                onExpandedChange = onSearchExpandedChange,
                onQueryChange = onSearchQueryChange,
                modifier = Modifier.align(Alignment.BottomEnd).padding(
                    end = if (searchExpanded) 0.dp else 16.dp,
                    bottom = if (searchExpanded) 0.dp else 16.dp,
                ),
            )
        }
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
private fun FileEntryIcon(
    entry: FileEntry,
    size: androidx.compose.ui.unit.Dp,
    iconSize: androidx.compose.ui.unit.Dp,
    cornerRadius: androidx.compose.ui.unit.Dp,
) {
    val context = LocalContext.current
    val (fallbackIcon, tint) = fileIconAndTint(entry, MaterialTheme.colorScheme.primary)
    val supportsPreview = !entry.isDirectory && (
        entry.kind == FileKind.APK ||
            entry.kind == FileKind.IMAGE ||
            entry.kind == FileKind.VIDEO ||
            entry.kind == FileKind.PDF ||
            entry.kind == FileKind.AUDIO
        )
    val thumb by produceState<android.graphics.Bitmap?>(
        initialValue = if (supportsPreview) FileEntryThumbnailLoader.getCached(entry, 128) else null,
        key1 = entry.id,
        key2 = entry.lastModifiedMillis,
    ) {
        if (supportsPreview && value == null) {
            value = FileEntryThumbnailLoader.loadThumbnail(context, entry, 128)
        }
    }

    val bmp = thumb
    if (bmp != null) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(cornerRadius))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = entry.name,
                contentScale = if (entry.kind == FileKind.APK) ContentScale.Fit else ContentScale.Crop,
                modifier = Modifier.fillMaxSize().padding(if (entry.kind == FileKind.APK) 2.dp else 0.dp),
            )
            if (entry.kind == FileKind.VIDEO) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.55f),
                    modifier = Modifier.size(18.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.padding(2.dp).fillMaxSize(),
                    )
                }
            }
        }
    } else {
        KrillionIconBadge(
            icon = fallbackIcon,
            tint = tint,
            size = size,
            iconSize = iconSize,
        )
    }
}

@Composable
private fun SelectionRailButton(
    icon: ImageVector,
    label: String,
    tint: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = androidx.compose.ui.graphics.Color.Transparent,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.padding(vertical = 7.dp, horizontal = 2.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

internal fun shareEntries(
    context: Context,
    repository: FilesRepository,
    entries: List<FileEntry>,
    onError: (String) -> Unit,
) {
    if (entries.size == 1) {
        shareEntry(context, repository, entries.first(), onError)
        return
    }
    val uris = ArrayList<Uri>()
    entries.forEach { entry ->
        repository.resolveContentUri(entry)?.let { uris.add(it) }
    }
    if (uris.isEmpty()) {
        onError(context.getString(R.string.msg_action_failed))
        return
    }
    val activity = context.findActivity()
    val launchContext = activity ?: context
    val needsNewTask = activity == null
    runCatching {
        val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "*/*"
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, null).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (needsNewTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        launchContext.startActivity(chooser)
    }.onFailure {
        onError(context.getString(R.string.msg_action_failed))
    }
}

internal fun fileExtensionBadge(entry: FileEntry): String? {
    if (entry.isDirectory) return null
    val ext = entry.name.substringAfterLast('.', "")
    if (ext.isBlank() || ext.length > 5 || ext == entry.name) return null
    return ext.uppercase()
}

internal fun fileIconAndTint(
    entry: FileEntry,
    primaryColor: androidx.compose.ui.graphics.Color,
): Pair<ImageVector, androidx.compose.ui.graphics.Color> {
    if (entry.isDirectory) return Icons.Outlined.Folder to primaryColor
    val ext = entry.name.substringAfterLast('.', "").lowercase()
    return when {
        ext == "kenc" -> Icons.Outlined.Lock to androidx.compose.ui.graphics.Color(0xFFEF5350)
        ext == "apk" -> Icons.Outlined.Android to androidx.compose.ui.graphics.Color(0xFF66BB6A)
        ext == "pdf" -> Icons.Outlined.PictureAsPdf to androidx.compose.ui.graphics.Color(0xFFE53935)
        ext in setOf("kt", "kts", "java", "py", "js", "ts", "c", "cpp", "h", "rs", "go", "sh", "html", "css") ->
            Icons.Outlined.Code to androidx.compose.ui.graphics.Color(0xFF42A5F5)
        ext in setOf("json", "xml", "yaml", "yml", "toml", "ini", "properties") ->
            Icons.Outlined.DataObject to androidx.compose.ui.graphics.Color(0xFFFFA726)
        ext in setOf("csv", "xls", "xlsx", "ods") ->
            Icons.Outlined.TableChart to androidx.compose.ui.graphics.Color(0xFF26A69A)
        ext in setOf("zip", "rar", "7z", "tar", "gz", "jar") ->
            Icons.Outlined.Archive to androidx.compose.ui.graphics.Color(0xFF26C6DA)
        ext in setOf("doc", "docx", "rtf", "odt", "md", "markdown", "txt", "log") ->
            Icons.Outlined.Description to androidx.compose.ui.graphics.Color(0xFFFFB74D)
        entry.kind == FileKind.IMAGE -> Icons.Outlined.Image to androidx.compose.ui.graphics.Color(0xFF64B5F6)
        entry.kind == FileKind.VIDEO -> Icons.Outlined.VideoFile to androidx.compose.ui.graphics.Color(0xFFAB47BC)
        entry.kind == FileKind.AUDIO -> Icons.Outlined.AudioFile to androidx.compose.ui.graphics.Color(0xFF66BB6A)
        else -> Icons.AutoMirrored.Outlined.InsertDriveFile to androidx.compose.ui.graphics.Color(0xFF90A4AE)
    }
}

internal fun iconForKind(kind: FileKind): ImageVector = when (kind) {
    FileKind.DIRECTORY -> Icons.Outlined.Folder
    FileKind.TEXT -> Icons.Outlined.Description
    FileKind.IMAGE -> Icons.Outlined.Image
    FileKind.AUDIO -> Icons.Outlined.AudioFile
    FileKind.VIDEO -> Icons.Outlined.VideoFile
    FileKind.ARCHIVE -> Icons.Outlined.Archive
    FileKind.PDF -> Icons.Outlined.PictureAsPdf
    FileKind.SPREADSHEET -> Icons.Outlined.TableChart
    FileKind.DOCUMENT -> Icons.Outlined.Description
    FileKind.PRESENTATION -> Icons.Outlined.Description
    FileKind.APK -> Icons.Outlined.Android
    FileKind.OTHER -> Icons.AutoMirrored.Outlined.InsertDriveFile
}

internal tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

internal fun openWithSystem(
    context: Context,
    repository: FilesRepository,
    entry: FileEntry,
    alwaysShowChooser: Boolean = false,
    mimeOverride: String? = null,
    onNeedOpenAs: (() -> Unit)? = null,
    onError: (String) -> Unit,
) {
    val uri = repository.resolveContentUri(entry)
    if (uri == null) {
        onError(context.getString(R.string.msg_no_viewer))
        return
    }
    val activity = context.findActivity()
    val launchContext = activity ?: context
    val needsNewTask = activity == null
    val pm = context.packageManager
    val isApk = mimeOverride == "application/vnd.android.package-archive" ||
        (mimeOverride == null && entry.name.endsWith(".apk", ignoreCase = true))

    fun buildViewIntent(mime: String): Intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, mime)
        clipData = ClipData.newRawUri(entry.name, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        if (needsNewTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun launchChooser(
        intent: Intent,
        title: String,
        extraIntents: List<Intent> = emptyList(),
    ) {
        val chooser = Intent.createChooser(intent, title).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (needsNewTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (extraIntents.isNotEmpty()) {
                putExtra(Intent.EXTRA_INITIAL_INTENTS, extraIntents.toTypedArray())
            }
        }
        launchContext.startActivity(chooser)
    }

    if (isApk) {
        val apkMime = "application/vnd.android.package-archive"
        val viewIntent = buildViewIntent(apkMime)
        val viewMatches = pm.queryIntentActivities(viewIntent, PackageManager.MATCH_DEFAULT_ONLY)
        val viewKeys = viewMatches.map { "${it.activityInfo.packageName}/${it.activityInfo.name}" }.toSet()

        @Suppress("DEPRECATION")
        val installIntent = Intent(Intent.ACTION_INSTALL_PACKAGE).apply {
            setDataAndType(uri, apkMime)
            clipData = ClipData.newRawUri(entry.name, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            putExtra(Intent.EXTRA_NOT_UNKNOWN_SOURCE, true)
            putExtra(Intent.EXTRA_RETURN_RESULT, false)
            if (needsNewTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val installMatches = pm.queryIntentActivities(installIntent, PackageManager.MATCH_DEFAULT_ONLY)
        val extraIntents = installMatches.mapNotNull { info ->
            val key = "${info.activityInfo.packageName}/${info.activityInfo.name}"
            if (key in viewKeys) {
                null
            } else {
                Intent(installIntent).setClassName(info.activityInfo.packageName, info.activityInfo.name)
            }
        }

        runCatching {
            launchChooser(viewIntent, context.getString(R.string.chooser_install_apk), extraIntents)
        }.onFailure {
            onError(context.getString(R.string.msg_no_viewer))
        }
        return
    }

    if (mimeOverride != null) {
        runCatching {
            launchChooser(buildViewIntent(mimeOverride), context.getString(R.string.menu_open_with))
        }.onFailure {
            onError(context.getString(R.string.msg_no_viewer))
        }
        return
    }

    val effectiveMime = FilesEngine.resolveMimeType(entry.name, false, entry.mimeType)
    if (effectiveMime == "application/octet-stream" || effectiveMime == "*/*") {
        if (onNeedOpenAs != null) {
            onNeedOpenAs()
        } else {
            runCatching {
                launchChooser(buildViewIntent("*/*"), context.getString(R.string.menu_open_with))
            }.onFailure {
                onError(context.getString(R.string.msg_no_viewer))
            }
        }
        return
    }

    val viewIntent = buildViewIntent(effectiveMime)
    val matches = pm.queryIntentActivities(viewIntent, PackageManager.MATCH_DEFAULT_ONLY)
    if (matches.isNotEmpty()) {
        val showChooser = alwaysShowChooser ||
            entry.kind == FileKind.IMAGE ||
            entry.kind == FileKind.VIDEO ||
            matches.size > 1
        runCatching {
            if (showChooser) {
                launchChooser(viewIntent, context.getString(R.string.menu_open_with))
            } else {
                launchContext.startActivity(viewIntent)
            }
        }.recoverCatching {
            launchChooser(viewIntent, context.getString(R.string.menu_open_with))
        }.onFailure {
            onError(context.getString(R.string.msg_no_viewer))
        }
        return
    }

    val wildcardMime = when (entry.kind) {
        FileKind.IMAGE -> "image/*"
        FileKind.VIDEO -> "video/*"
        FileKind.AUDIO -> "audio/*"
        FileKind.TEXT -> "text/plain"
        else -> null
    }
    if (wildcardMime != null) {
        val wildcardIntent = buildViewIntent(wildcardMime)
        if (pm.queryIntentActivities(wildcardIntent, PackageManager.MATCH_DEFAULT_ONLY).isNotEmpty()) {
            runCatching {
                launchChooser(wildcardIntent, context.getString(R.string.menu_open_with))
            }.onFailure {
                onError(context.getString(R.string.msg_no_viewer))
            }
            return
        }
    }

    if (onNeedOpenAs != null) {
        onNeedOpenAs()
    } else {
        runCatching {
            launchChooser(buildViewIntent("*/*"), context.getString(R.string.menu_open_with))
        }.onFailure {
            onError(context.getString(R.string.msg_no_viewer))
        }
    }
}

internal fun shareEntry(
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
    val activity = context.findActivity()
    val launchContext = activity ?: context
    val needsNewTask = activity == null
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
        launchContext.startActivity(chooser)
    }.onFailure {
        onError(context.getString(R.string.msg_action_failed))
    }
}

internal fun resolveDisplayName(context: Context, uri: Uri): String? = runCatching {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
        if (c.moveToFirst()) c.getString(0) else null
    }
}.getOrNull()
