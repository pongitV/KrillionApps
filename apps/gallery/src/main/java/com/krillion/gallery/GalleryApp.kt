package com.krillion.gallery
import androidx.compose.foundation.combinedClickable

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material.icons.outlined.MoreVert
import com.krillion.video.model.VideoDatabase
import com.krillion.core.designsystem.components.rememberReducedMotion
import android.Manifest
import android.content.ContentValues
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import com.krillion.gallery.editor.PhotoEditorScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.krillion.video.data.VideoLibraryLoader
import com.krillion.video.data.VideoRepository
import com.krillion.video.editor.VideoEditorScreen
import com.krillion.video.model.VideoLibraryItem
import com.krillion.video.player.FullscreenVideoPlayer
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.automirrored.outlined.RotateRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesomeMosaic
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Flip
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.rounded.AutoAwesomeMosaic
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.krillion.core.common.KrillionViewPrefsRepository
import com.krillion.core.common.KrillionFormatters
import com.krillion.core.designsystem.R as DesignR
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.core.designsystem.components.KrillionAppScaffold
import com.krillion.core.designsystem.components.LocalKrillionDockBottomPadding
import com.krillion.core.designsystem.components.withoutBottom
import com.krillion.core.designsystem.components.KrillionNavItem
import com.krillion.core.designsystem.components.KrillionSecureScreenEffect
import com.krillion.core.designsystem.components.KrillionLiquidToggleIcon
import com.krillion.core.designsystem.components.KrillionExpandableSearchFab
import com.krillion.core.designsystem.components.KrillionActiveSearchChip
import com.krillion.core.designsystem.components.KrillionDefaultAppConfig
import com.krillion.core.designsystem.components.KrillionDropdownSelector
import com.krillion.core.designsystem.components.KrillionEditableFilterBar
import com.krillion.core.designsystem.components.KrillionEmptyState
import com.krillion.core.designsystem.components.KrillionFloatingSearchFab
import com.krillion.core.designsystem.components.KrillionGridSortConfig
import com.krillion.core.designsystem.components.KrillionGridSortDialog
import com.krillion.core.designsystem.components.KrillionPermissionCard
import com.krillion.core.designsystem.components.KrillionSearchDialog
import com.krillion.core.designsystem.components.KrillionSectionHeader
import com.krillion.core.designsystem.components.KrillionSettingsScreen
import com.krillion.core.designsystem.components.KrillionSettingsCard
import com.krillion.core.designsystem.components.KrillionTabTransition
import com.krillion.core.designsystem.components.KrillionSortOption
import com.krillion.core.designsystem.components.KrillionTopAppBar
import com.krillion.core.designsystem.components.KrillionValueStepper
import com.krillion.core.designsystem.locale.LocalAppResources
import com.krillion.core.designsystem.locale.appString
import com.krillion.gallery.data.GalleryMediaLoader
import com.krillion.gallery.data.GallerySmartGroupingEngine
import com.krillion.gallery.data.SmartGroupKind
import com.krillion.gallery.data.SmartGroupingResult
import com.krillion.gallery.data.SmartPhotoGroup
import com.krillion.gallery.model.CropAspect
import com.krillion.gallery.model.EditParams
import com.krillion.gallery.model.ExifMetadataSnapshot
import com.krillion.gallery.model.GalleryDatabase
import com.krillion.gallery.model.GalleryFilterEngine
import com.krillion.gallery.model.GalleryMediaItem
import com.krillion.gallery.model.toVideoLibraryItem
import com.krillion.gallery.model.ImageEditorEngine
import com.krillion.gallery.model.MediaAnnotation
import com.krillion.gallery.model.PhotoFilterPreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

enum class GalleryTab(
    @param:StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    TIMELINE(R.string.tab_timeline, Icons.Rounded.PhotoLibrary, Icons.Outlined.PhotoLibrary),
    ALBUMS(R.string.tab_albums, Icons.Rounded.Collections, Icons.Outlined.Collections),
    GROUPS(R.string.tab_groups, Icons.Rounded.AutoAwesomeMosaic, Icons.Outlined.AutoAwesomeMosaic),
}

/**
 * Interface principal do Krillion Gallery com filtros editáveis, remoção de EXIF/GPS e agrupamento virtual local.
 */
@Composable
fun GalleryApp(
    appState: KrillionAppState,
    database: GalleryDatabase,
    mediaItems: List<GalleryMediaItem>,
    externalViewItem: GalleryMediaItem? = null,
    onClearExternalViewItem: () -> Unit = {},
    hasMediaPermission: Boolean,
    onPermissionResult: (Boolean) -> Unit,
    onAddSafMediaItem: (GalleryMediaItem) -> Unit,
    isPickMode: Boolean = false,
    onPickResult: ((String) -> Unit)? = null,
    selectedTab: GalleryTab,
    onSelectTab: (GalleryTab) -> Unit,
    selectedFilterId: String?,
    onSelectFilter: (String?) -> Unit,
    selectedAlbum: String?,
    onSelectAlbum: (String?) -> Unit,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    viewingUri: String?,
    onViewUri: (String?) -> Unit,
    showSettingsScreen: Boolean,
    onShowSettingsScreen: (Boolean) -> Unit,
    onRefresh: () -> Unit,
    onCreateFilter: (String, String) -> Unit,
    onUpdateFilter: (String, String, String) -> Unit,
    onDeleteFilter: (String) -> Unit,
    onMoveFilter: (String, Int) -> Unit,
    onResetFilters: () -> Unit,
    onSetRating: (String, Int) -> Unit,
    onSetTags: (String, List<String>) -> Unit,
    onToggleFavorite: (String) -> Unit,
) {
    val context = LocalContext.current
    val appResources = LocalAppResources.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val viewPrefsRepo = remember { KrillionViewPrefsRepository(context, "gallery") }
    val initialViewPrefs = remember { viewPrefsRepo.load() }
    val hasCustomSort = initialViewPrefs.sortField.isNotBlank() && initialViewPrefs.sortField != "DEFAULT"
    var gridSort by remember {
        mutableStateOf(
            KrillionGridSortConfig(
                isGrid = true,
                columns = initialViewPrefs.gridColumns.coerceAtLeast(2),
                sortFieldId = if (hasCustomSort) initialViewPrefs.sortField else "date",
                sortAscending = if (hasCustomSort) initialViewPrefs.sortAscending else false,
            ),
        )
    }
    var showGridSortDialog by remember { mutableStateOf(false) }
    var lastClosedUri by remember { mutableStateOf<String?>(null) }
    var editingPhotoItem by remember { mutableStateOf<GalleryMediaItem?>(null) }
    var editingVideoItem by remember { mutableStateOf<VideoLibraryItem?>(null) }
    val videoRepository = remember { VideoRepository(context.applicationContext) }
    val videoDb by videoRepository.database.collectAsStateWithLifecycle()

    fun showMessage(msg: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { map ->
        onPermissionResult(map.values.any { it })
    }

    val safPickLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val metadata = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                runCatching {
                    val name = context.contentResolver.query(
                        uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null,
                    )?.use { if (it.moveToFirst()) it.getString(0) else null }
                    (name ?: uri.lastPathSegment.orEmpty()) to context.contentResolver.getType(uri).orEmpty()
                }.getOrNull()
            }
            if (metadata == null) {
                showMessage(appResources.getString(R.string.msg_action_failed))
                return@launch
            }
            val (name, mime) = metadata
            onAddSafMediaItem(
                GalleryMediaItem(
                    uriString = uri.toString(),
                    displayName = name,
                    bucketName = "SAF",
                    mimeType = mime,
                    sizeBytes = 0L,
                    width = 0,
                    height = 0,
                    durationMs = 0L,
                    dateModifiedSec = System.currentTimeMillis() / 1000L,
                    isVideo = mime.startsWith("video/"),
                ),
            )
        }
    }

    BackHandler(enabled = showSettingsScreen) { onShowSettingsScreen(false) }
    com.krillion.core.designsystem.components.KrillionTabBackStackHandler(
        currentTab = selectedTab,
        onNavigateToTab = onSelectTab,
        enabled = !showSettingsScreen,
    )

    val navItems = GalleryTab.entries.map { tab ->
        val label = appString(tab.labelRes)
        KrillionNavItem(label = label, icon = tab.unselectedIcon, selectedIcon = tab.selectedIcon, contentDescription = label)
    }
    KrillionAppScaffold(
        showNavigation = !showSettingsScreen,
        items = navItems,
        selectedIndex = selectedTab.ordinal,
        onSelect = { idx -> onSelectTab(GalleryTab.entries[idx]) },
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            KrillionTopAppBar(
                title = appString(selectedTab.labelRes),
                showSettingsScreen = showSettingsScreen,
                themeTransitionState = appState.themeTransitionState,
                onOpenSettings = { onShowSettingsScreen(true) },
                onBackFromSettings = { onShowSettingsScreen(false) },
                onOpenGridSort = if (selectedTab == GalleryTab.TIMELINE) {
                    { showGridSortDialog = true }
                } else {
                    null
                },
                actions = {
                    if (selectedTab != GalleryTab.ALBUMS) {
                        IconButton(onClick = { safPickLauncher.launch(arrayOf("image/*", "video/*")) }, modifier = Modifier.size(44.dp)) {
                            Icon(Icons.Outlined.FolderOpen, contentDescription = appString(R.string.btn_open_saf), modifier = Modifier.size(22.dp))
                        }
                    }
                    IconButton(onClick = onRefresh, modifier = Modifier.size(44.dp)) {
                        Icon(Icons.Outlined.Refresh, contentDescription = appString(R.string.cd_refresh), modifier = Modifier.size(22.dp))
                    }
                },
            )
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
                modifier = Modifier.padding(innerPadding),
                defaultAppConfig = KrillionDefaultAppConfig(
                    title = "Default Gallery",
                    subtitle = "Open photos with Krillion Gallery",
                ),
            )
        } else {
            androidx.compose.runtime.CompositionLocalProvider(
                LocalKrillionDockBottomPadding provides innerPadding.calculateBottomPadding(),
            ) {
            val contentModifier = Modifier.fillMaxSize().padding(innerPadding.withoutBottom())
            when (activeTab) {
                GalleryTab.TIMELINE -> TimelineScreen(
                    database = database,
                    mediaItems = mediaItems,
                    hasPermission = hasMediaPermission,
                    onRequestPermission = {
                        val perms = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            arrayOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO)
                        } else {
                            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
                        }
                        permLauncher.launch(perms)
                    },
                    selectedFilterId = selectedFilterId,
                    onSelectFilter = onSelectFilter,
                    selectedAlbum = selectedAlbum,
                    onClearAlbum = { onSelectAlbum(null) },
                    searchQuery = searchQuery,
                    onSearchQueryChange = onSearchQueryChange,
                    onCreateFilter = onCreateFilter,
                    onUpdateFilter = onUpdateFilter,
                    onDeleteFilter = onDeleteFilter,
                    onMoveFilter = onMoveFilter,
                    onResetFilters = onResetFilters,
                    onViewItem = { item ->
                        if (isPickMode && onPickResult != null) {
                            onPickResult(item.uriString)
                        } else {
                            onViewUri(item.uriString)
                        }
                    },
                    gridSort = gridSort,
                    scrollTargetUri = lastClosedUri,
                    onConsumeScrollTarget = { lastClosedUri = null },
                    modifier = contentModifier,
                )

                GalleryTab.ALBUMS -> AlbumsScreen(
                    mediaItems = mediaItems,
                    onSelectAlbum = onSelectAlbum,
                    modifier = contentModifier,
                )

                GalleryTab.GROUPS -> SmartGroupsScreen(
                    mediaItems = mediaItems,
                    onViewItem = { item ->
                        if (isPickMode && onPickResult != null) {
                            onPickResult(item.uriString)
                        } else {
                            onViewUri(item.uriString)
                        }
                    },
                    modifier = contentModifier,
                )
            }
            }
        }
        }
    }

    editingPhotoItem?.let { editTarget ->
        PhotoEditorScreen(
            item = editTarget,
            onDismiss = { editingPhotoItem = null },
            onSaved = {
                editingPhotoItem = null
                onRefresh()
            },
        )
    } ?: editingVideoItem?.let { editTarget ->
        VideoEditorScreen(
            initialItem = editTarget,
            onDismiss = { editingVideoItem = null },
            onExportedVideo = { uri ->
                editingVideoItem = null
                scope.launch {
                    val exported = VideoLibraryLoader.inspectSafVideo(context, uri)
                    onAddSafMediaItem(
                        GalleryMediaItem(
                            uriString = exported.uriString,
                            displayName = exported.title,
                            bucketName = "KrillionVideo",
                            mimeType = exported.mimeType.ifBlank { "video/mp4" },
                            sizeBytes = exported.sizeBytes,
                            width = exported.width,
                            height = exported.height,
                            durationMs = exported.durationMs,
                            dateModifiedSec = exported.dateAddedSec,
                            isVideo = true,
                        ),
                    )
                    onRefresh()
                }
            },
        )
    } ?: viewingUri?.let { uriStr ->
        val viewerItems = rememberGalleryItems(database, mediaItems, selectedFilterId, selectedAlbum, searchQuery, gridSort)
        val fallbackName = Uri.parse(uriStr).lastPathSegment?.substringAfterLast('/') ?: "Media"
        val fallbackIsVideo = fallbackName.substringAfterLast('.', "").lowercase() in setOf("mp4", "mkv", "webm", "mov", "avi", "3gp", "m4v")
        val fallbackItem = GalleryMediaItem(
            uriString = uriStr,
            displayName = fallbackName,
            bucketName = "External",
            mimeType = if (fallbackIsVideo) "video/*" else "image/*",
            sizeBytes = 0L,
            width = 0,
            height = 0,
            durationMs = 0L,
            dateModifiedSec = 0L,
            isVideo = fallbackIsVideo,
        )
        val (activeList, initialIdx) = GalleryFilterEngine.resolveViewerSession(
            targetUri = uriStr,
            externalItem = externalViewItem,
            filteredItems = viewerItems,
            allMediaItems = mediaItems,
            fallbackItem = fallbackItem,
        )
        val deleteMediaLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.StartIntentSenderForResult(),
        ) { result ->
            if (result.resultCode == android.app.Activity.RESULT_OK) {
                onClearExternalViewItem()
                onViewUri(null)
                onRefresh()
                showMessage(appResources.getString(R.string.msg_media_deleted))
            }
        }
        fun deleteMediaItem(targetItem: GalleryMediaItem) {
            val targetUri = Uri.parse(targetItem.uriString)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && targetUri.scheme == "content") {
                val pi = runCatching {
                    android.provider.MediaStore.createDeleteRequest(
                        context.contentResolver,
                        listOf(targetUri),
                    )
                }.getOrNull()
                if (pi != null) {
                    val req = androidx.activity.result.IntentSenderRequest.Builder(pi.intentSender).build()
                    deleteMediaLauncher.launch(req)
                    return
                }
            }
            val removed = runCatching { context.contentResolver.delete(targetUri, null, null) > 0 }.getOrDefault(false)
            if (removed) {
                onClearExternalViewItem()
                onViewUri(null)
                onRefresh()
                showMessage(appResources.getString(R.string.msg_media_deleted))
            } else {
                showMessage(appResources.getString(R.string.msg_action_failed))
            }
        }
        androidx.compose.runtime.key(uriStr) {
            GalleryMediaViewer(
                items = activeList,
                initialIndex = initialIdx,
                annotations = database.annotations,
                onDismissToUri = { settledUri ->
                    lastClosedUri = settledUri
                    onClearExternalViewItem()
                    onViewUri(null)
                },
                onToggleFavorite = { targetUri -> onToggleFavorite(targetUri) },
                onUpdateAnnotation = { targetUri, rating, tags ->
                    onSetRating(targetUri, rating)
                    onSetTags(targetUri, tags)
                },
                onEditPhoto = { targetItem ->
                    onViewUri(null)
                    editingPhotoItem = targetItem
                },
                videoRepository = videoRepository,
                videoDb = videoDb,
                onEditVideo = { targetItem ->
                    onClearExternalViewItem()
                    onViewUri(null)
                    editingVideoItem = targetItem.toVideoLibraryItem()
                },
                onShareClean = { targetItem ->
                    scope.launch {
                        val file = GalleryMediaLoader.prepareCleanShareFile(context, Uri.parse(targetItem.uriString), targetItem.displayName)
                        if (file == null) {
                            showMessage(appResources.getString(R.string.msg_action_failed))
                        } else {
                            val contentUri = FileProvider.getUriForFile(context, "${BuildConfig.APPLICATION_ID}.fileprovider", file)
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = "image/jpeg"
                                putExtra(Intent.EXTRA_STREAM, contentUri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(share, appResources.getString(DesignR.string.krillion_cd_share)))
                        }
                    }
                },
                onDeleteMedia = ::deleteMediaItem,
            )
        }
    }

    if (showGridSortDialog) {
        KrillionGridSortDialog(
            config = gridSort,
            sortOptions = listOf(
                KrillionSortOption("date", "Date"),
                KrillionSortOption("name", "Name"),
                KrillionSortOption("size", "Size"),
            ),
            onApply = { next ->
                gridSort = next
                viewPrefsRepo.saveGridSort(next.isGrid, next.columns, next.sortFieldId, next.sortAscending)
            },
            onDismiss = { showGridSortDialog = false },
        )
    }
}

@Composable
private fun rememberGalleryItems(
    database: GalleryDatabase,
    mediaItems: List<GalleryMediaItem>,
    selectedFilterId: String?,
    selectedAlbum: String?,
    searchQuery: String,
    gridSort: KrillionGridSortConfig,
): List<GalleryMediaItem> {
    val activeFilter = remember(database.filters, selectedFilterId) { database.filters.firstOrNull { it.id == selectedFilterId } }
    val index = LocalContext.current.getSharedPreferences("image_index", 0)
    val revision = imageIndexVersion
    return remember(mediaItems, activeFilter, selectedAlbum, searchQuery, database.annotations, gridSort, revision) {
        val q = searchQuery.trim().lowercase()
        val list = mediaItems.filter { item ->
            val ann = database.annotations[item.uriString]
            val okAlbum = selectedAlbum == null || item.bucketName == selectedAlbum
            val okFilter = activeFilter == null || GalleryFilterEngine.matches(item, ann, activeFilter)
            val okQuery = q.isEmpty() || item.displayName.lowercase().contains(q) || item.bucketName.lowercase().contains(q) ||
                ann?.tags?.any { it.contains(q, ignoreCase = true) } == true ||
                index.getString(item.indexKey(), null)?.contains(q, ignoreCase = true) == true
            okAlbum && okFilter && okQuery
        }
        val sorted = when (gridSort.sortFieldId) {
            "name" -> list.sortedBy { it.displayName.lowercase() }
            "size" -> list.sortedBy { it.sizeBytes }
            else -> list.sortedBy { it.dateModifiedSec }
        }
        if (gridSort.sortAscending) sorted else sorted.reversed()
    }
}

@Composable
private fun TimelineScreen(
    database: GalleryDatabase,
    mediaItems: List<GalleryMediaItem>,
    hasPermission: Boolean,
    onRequestPermission: () -> Unit,
    selectedFilterId: String?,
    onSelectFilter: (String?) -> Unit,
    selectedAlbum: String?,
    onClearAlbum: () -> Unit,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onCreateFilter: (String, String) -> Unit,
    onUpdateFilter: (String, String, String) -> Unit,
    onDeleteFilter: (String) -> Unit,
    onMoveFilter: (String, Int) -> Unit,
    onResetFilters: () -> Unit,
    onViewItem: (GalleryMediaItem) -> Unit,
    gridSort: KrillionGridSortConfig,
    scrollTargetUri: String?,
    onConsumeScrollTarget: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val appResources = LocalAppResources.current
    val filtered = rememberGalleryItems(database, mediaItems, selectedFilterId, selectedAlbum, searchQuery, gridSort)
    val gridState = rememberLazyGridState()
    LaunchedEffect(scrollTargetUri, filtered) {
        val target = scrollTargetUri ?: return@LaunchedEffect
        val idx = filtered.indexOfFirst { it.uriString == target }
        if (idx >= 0) {
            gridState.scrollToItem(idx)
        }
        onConsumeScrollTarget()
    }

    var showSearchDialog by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf(setOf<String>()) }
    fun toggle(uri: String) { selected = if (uri in selected) selected - uri else selected + uri }
    BackHandler(selected.isNotEmpty()) { selected = emptySet() }
    LaunchedEffect(searchQuery, selectedAlbum, selectedFilterId) { selected = emptySet() }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (!hasPermission) {
                KrillionPermissionCard(
                    title = appString(R.string.perm_title),
                    subtitle = appString(R.string.perm_sub),
                    buttonLabel = appString(R.string.btn_grant_perm),
                    onRequestPermission = onRequestPermission,
                )
            }

        KrillionActiveSearchChip(
            query = searchQuery,
            onOpenSearch = { showSearchDialog = true },
            onClear = { onSearchQueryChange("") },
        )

        KrillionEditableFilterBar(
            filters = database.filters,
            selectedFilterId = selectedFilterId,
            onSelectFilter = onSelectFilter,
            onCreateFilter = onCreateFilter,
            onUpdateFilter = onUpdateFilter,
            onDeleteFilter = onDeleteFilter,
            onMoveFilter = onMoveFilter,
            onResetDefaults = onResetFilters,
            showRuleField = true,
            ruleHint = appString(R.string.gallery_filter_rule_hint),
        )

        if (selectedAlbum != null) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(selectedAlbum, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                TextButton(onClick = onClearAlbum) { Text(appString(DesignR.string.krillion_btn_close)) }
            }
        }
        if (filtered.isEmpty()) {
            KrillionEmptyState(
                icon = Icons.Outlined.PhotoLibrary,
                title = appString(R.string.empty_media_title),
                subtitle = appString(R.string.empty_media_sub),
            )
        } else {
            if (selected.isNotEmpty()) {
                PhotoActions(filtered.filter { it.uriString in selected }, filtered, onViewItem) { selected = emptySet() }
            }
            // Limpeza de duplicatas movida exclusivamente para o Krillion Cleaner
            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Fixed(gridSort.columns.coerceIn(1, 6)),
                contentPadding = com.krillion.core.designsystem.components.krillionListPaddingWithDock(PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 92.dp)),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(items = filtered, key = { it.uriString }) { item ->
                    MediaThumbnailTile(
                        item = item,
                        annotation = database.annotations[item.uriString],
                        selected = item.uriString in selected,
                        onHold = { if (!item.isVideo) toggle(item.uriString) },
                        onClick = {
                            if (selected.isEmpty()) onViewItem(item)
                            else if (!item.isVideo) toggle(item.uriString)
                        },
                    )
                }
            }
        }
        }
        KrillionExpandableSearchFab(
            expanded = showSearchDialog,
            query = searchQuery,
            placeholder = appResources.getString(R.string.hint_search_media, mediaItems.size),
            onExpandedChange = { showSearchDialog = it },
            onQueryChange = onSearchQueryChange,
            modifier = Modifier.align(Alignment.BottomEnd).padding(
                end = if (showSearchDialog) 0.dp else 16.dp,
                bottom = if (showSearchDialog) 0.dp else 16.dp,
            ),
        )
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun MediaThumbnailTile(
    selected: Boolean,
    onHold: () -> Unit,
    item: GalleryMediaItem,
    annotation: MediaAnnotation?,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    var thumb by remember(item.uriString) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(item.uriString) {
        thumb = GalleryMediaLoader.loadThumbnail(context, item, 320)
    }

    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .combinedClickable(onClick = onClick, onLongClick = if (item.isVideo) null else onHold,
                onLongClickLabel = appString(R.string.batch_pick)),
    ) {
        thumb?.let { bmp ->
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = item.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        if (selected) {
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.primary.copy(alpha = .5f)), contentAlignment = Alignment.Center) {
                Text("✓", color = Color.White, style = MaterialTheme.typography.headlineMedium)
            }
        }
        if (item.isVideo) {
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.56f),
                modifier = Modifier.align(Alignment.Center).size(34.dp),
            ) {
                Icon(
                    Icons.Outlined.PlayCircle,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.padding(4.dp).fillMaxSize(),
                )
            }
        }
        if (annotation != null && (annotation.rating > 0 || annotation.tags.contains("fav"))) {
            Icon(
                Icons.Outlined.Star,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(16.dp),
            )
        }
    }
}

@Composable
private fun AlbumMosaicCell(
    item: GalleryMediaItem?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center,
    ) {
        if (item != null) {
            var thumb by remember(item.uriString) { mutableStateOf<Bitmap?>(null) }
            LaunchedEffect(item.uriString) {
                thumb = GalleryMediaLoader.loadThumbnail(context, item, 240)
            }
            thumb?.let { bmp ->
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = item.displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            if (item.isVideo) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.58f),
                    modifier = Modifier.size(22.dp),
                ) {
                    Icon(
                        Icons.Outlined.PlayCircle,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.padding(2.dp).fillMaxSize(),
                    )
                }
            }
        }
    }
}

@Composable
private fun AlbumCoverMosaic(
    items: List<GalleryMediaItem>,
    modifier: Modifier = Modifier,
) {
    val preview = items.take(4)
    when (preview.size) {
        0 -> Box(
            modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Outlined.Collections, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        1 -> AlbumMosaicCell(item = preview[0], modifier = modifier)
        2 -> Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            AlbumMosaicCell(item = preview[0], modifier = Modifier.weight(1f).fillMaxSize())
            AlbumMosaicCell(item = preview[1], modifier = Modifier.weight(1f).fillMaxSize())
        }
        else -> Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                AlbumMosaicCell(item = preview.getOrNull(0), modifier = Modifier.weight(1f).fillMaxSize())
                AlbumMosaicCell(item = preview.getOrNull(1), modifier = Modifier.weight(1f).fillMaxSize())
            }
            Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                AlbumMosaicCell(item = preview.getOrNull(2), modifier = Modifier.weight(1f).fillMaxSize())
                AlbumMosaicCell(item = preview.getOrNull(3), modifier = Modifier.weight(1f).fillMaxSize())
            }
        }
    }
}

@Composable
private fun AlbumsScreen(
    mediaItems: List<GalleryMediaItem>,
    onSelectAlbum: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val appResources = LocalAppResources.current
    val grouped = remember(mediaItems) {
        mediaItems.groupBy { it.bucketName }.entries.sortedByDescending { it.value.size }
    }
    var gpsClusters by remember { mutableStateOf<List<com.krillion.gallery.model.GpsCluster>>(emptyList()) }
    LaunchedEffect(mediaItems) {
        gpsClusters = withContext(Dispatchers.IO) {
            val pts = mediaItems.filter { !it.isVideo }.take(80).mapNotNull { item ->
                val ex = runCatching { GalleryMediaLoader.readExif(context, Uri.parse(item.uriString)) }.getOrNull()
                if (ex != null && ex.hasGps && ex.gpsCoords.contains(",")) {
                    val parts = ex.gpsCoords.split(",")
                    val lat = parts.getOrNull(0)?.trim()?.toDoubleOrNull()
                    val lon = parts.getOrNull(1)?.trim()?.toDoubleOrNull()
                    if (lat != null && lon != null) Triple(item.uriString, lat, lon) else null
                } else null
            }
            ImageEditorEngine.clusterByGps(pts, precisionDecimals = 1)
        }
    }
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        items(items = grouped, key = { it.key }) { (bucket, list) ->
            Surface(
                modifier = Modifier.fillMaxWidth().clickable { onSelectAlbum(bucket) },
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    AlbumCoverMosaic(
                        items = list,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp)),
                    )
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                        Text(
                            text = bucket,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = appResources.getString(R.string.album_count, list.size),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
        if (gpsClusters.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                KrillionSectionHeader(title = appString(R.string.section_gps_map))
            }
            items(
                items = gpsClusters,
                key = { "gps_${it.label}" },
                span = { GridItemSpan(maxLineSpan) },
            ) { cluster ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(cluster.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text(
                            text = appResources.getString(R.string.album_count, cluster.count),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SmartGroupsScreen(
    mediaItems: List<GalleryMediaItem>,
    onViewItem: (GalleryMediaItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val appResources = LocalAppResources.current
    var scanNonce by remember { mutableStateOf(0) }
    var isScanning by remember { mutableStateOf(false) }
    var scanDone by remember { mutableStateOf(0) }
    var scanTotal by remember { mutableStateOf(0) }
    var result by remember { mutableStateOf(SmartGroupingResult()) }
    var openedGroup by remember { mutableStateOf<SmartPhotoGroup?>(null) }
    var renamingGroup by remember { mutableStateOf<SmartPhotoGroup?>(null) }

    LaunchedEffect(mediaItems, scanNonce) {
        if (mediaItems.isEmpty()) {
            result = SmartGroupingResult()
            isScanning = false
            scanDone = 0
            scanTotal = 0
            return@LaunchedEffect
        }
        isScanning = true
        scanDone = 0
        scanTotal = 0
        result = GallerySmartGroupingEngine.buildGroups(
            context = context,
            allItems = mediaItems,
            locationFallbackLabel = appResources.getString(R.string.groups_location_fallback),
            personFallbackFormatter = { idx -> appResources.getString(R.string.groups_person_fallback, idx) },
            eventFallbackLabel = appResources.getString(R.string.groups_event_fallback),
            tripPrefixLabel = appResources.getString(R.string.groups_trip_label),
            itemCountFormatter = { count -> appResources.getString(R.string.album_count, count) },
            morningLabel = appResources.getString(R.string.groups_part_morning),
            afternoonLabel = appResources.getString(R.string.groups_part_afternoon),
            eveningLabel = appResources.getString(R.string.groups_part_evening),
            nightLabel = appResources.getString(R.string.groups_part_night),
            onProgress = { done, total ->
                scanDone = done
                scanTotal = total
            },
        )
        isScanning = false
    }

    val targetRename = renamingGroup
    if (targetRename != null) {
        var nameInput by remember(targetRename.id) { mutableStateOf(targetRename.title) }
        AlertDialog(
            onDismissRequest = { renamingGroup = null },
            title = { Text(appString(R.string.groups_rename_person)) },
            text = {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text(appString(R.string.groups_person_name_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val cleaned = nameInput.trim()
                        GallerySmartGroupingEngine.renamePerson(context, targetRename.id, cleaned)
                        if (cleaned.isNotEmpty()) {
                            result = result.copy(
                                people = result.people.map { grp ->
                                    if (grp.id == targetRename.id) grp.copy(title = cleaned) else grp
                                },
                            )
                            if (openedGroup?.id == targetRename.id) {
                                openedGroup = openedGroup?.copy(title = cleaned)
                            }
                        } else {
                            scanNonce++
                        }
                        renamingGroup = null
                    },
                ) {
                    Text(appString(DesignR.string.krillion_btn_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { renamingGroup = null }) {
                    Text(appString(DesignR.string.krillion_btn_cancel))
                }
            },
        )
    }

    val activeGroup = openedGroup
    if (activeGroup != null) {
        BackHandler { openedGroup = null }
        Column(modifier = modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                IconButton(onClick = { openedGroup = null }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = appString(R.string.groups_back),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = activeGroup.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = activeGroup.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (activeGroup.kind == SmartGroupKind.PEOPLE) {
                    IconButton(onClick = { renamingGroup = activeGroup }) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = appString(R.string.groups_rename_person),
                        )
                    }
                }
            }
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 4.dp,
                    end = 4.dp,
                    top = 4.dp,
                    bottom = LocalKrillionDockBottomPadding.current + 16.dp,
                ),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                items(items = activeGroup.items, key = { it.uriString }) { item ->
                    AlbumMosaicCell(
                        item = item,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clickable { onViewItem(item) },
                    )
                }
            }
        }
        return
    }

    Column(modifier = modifier.fillMaxSize()) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Row(
                modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = appString(R.string.groups_readonly_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    enabled = !isScanning,
                    onClick = { scanNonce++ },
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = appString(R.string.cd_refresh),
                    )
                }
            }
        }

        if (isScanning && result.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(horizontal = 32.dp),
                ) {
                    CircularProgressIndicator()
                    Text(
                        text = if (scanTotal > 0) {
                            appResources.getString(R.string.groups_scanning_progress, scanDone, scanTotal)
                        } else {
                            appString(R.string.groups_scanning)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else if (result.isEmpty()) {
            KrillionEmptyState(
                icon = Icons.Outlined.AutoAwesomeMosaic,
                title = appString(R.string.groups_empty_title),
                subtitle = appString(R.string.groups_empty_sub),
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 14.dp,
                    end = 14.dp,
                    top = 6.dp,
                    bottom = LocalKrillionDockBottomPadding.current + 20.dp,
                ),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                val sections = listOf(
                    Triple(R.string.groups_section_locations, Icons.Outlined.LocationOn, result.locations),
                    Triple(R.string.groups_section_people, Icons.Outlined.People, result.people),
                    Triple(R.string.groups_section_events, Icons.Outlined.Schedule, result.events),
                ).filter { it.third.isNotEmpty() }

                sections.forEach { (titleRes, icon, groups) ->
                    item(span = { GridItemSpan(maxLineSpan) }, key = "hdr_$titleRes") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(top = 6.dp),
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = appString(titleRes),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    items(items = groups, key = { it.id }) { group ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { openedGroup = group },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = if (group.kind == SmartGroupKind.PEOPLE) Alignment.CenterHorizontally else Alignment.Start,
                            ) {
                                if (group.kind == SmartGroupKind.PEOPLE && !group.avatarPath.isNullOrBlank()) {
                                    val avatarBmp by produceState<android.graphics.Bitmap?>(initialValue = null, key1 = group.avatarPath) {
                                        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                            runCatching { android.graphics.BitmapFactory.decodeFile(group.avatarPath) }.getOrNull()
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 12.dp, bottom = 4.dp)
                                            .size(96.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        val bmp = avatarBmp
                                        if (bmp != null) {
                                            Image(
                                                bitmap = bmp.asImageBitmap(),
                                                contentDescription = group.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        } else {
                                            Icon(Icons.Outlined.People, contentDescription = null)
                                        }
                                    }
                                } else {
                                    AlbumCoverMosaic(
                                        items = group.items,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp)),
                                    )
                                }
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalAlignment = if (group.kind == SmartGroupKind.PEOPLE) Alignment.CenterHorizontally else Alignment.Start,
                                ) {
                                    Text(
                                        text = group.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = group.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GalleryMediaViewer(
    items: List<GalleryMediaItem>,
    initialIndex: Int,
    annotations: Map<String, MediaAnnotation>,
    onDismissToUri: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onUpdateAnnotation: (String, Int, List<String>) -> Unit,
    onEditPhoto: (GalleryMediaItem) -> Unit,
    videoRepository: VideoRepository,
    videoDb: VideoDatabase,
    onEditVideo: (GalleryMediaItem) -> Unit,
    onShareClean: (GalleryMediaItem) -> Unit,
    onDeleteMedia: (GalleryMediaItem) -> Unit,
) {
    val context = LocalContext.current
    val pagerState = rememberPagerState(initialPage = initialIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0)), pageCount = { items.size })
    val item = items.getOrNull(pagerState.settledPage) ?: return
    var playerLocked by remember(item.uriString) { mutableStateOf(false) }
    val reducedMotion = rememberReducedMotion()
    val entrance = remember { Animatable(if (reducedMotion) 1f else 0f) }
    LaunchedEffect(Unit) { entrance.animateTo(1f, tween(180)) }
    BackHandler { onDismissToUri(item.uriString) }
    val annotation = annotations[item.uriString] ?: MediaAnnotation()

    var exif by remember(item.uriString) { mutableStateOf<ExifMetadataSnapshot?>(null) }
    var scanning by androidx.compose.runtime.saveable.rememberSaveable(item.uriString) { mutableStateOf(false) }
    if (scanning) com.krillion.core.scanner.ScanDialog(Uri.parse(item.uriString)) { scanning = false }
    var showExif by remember { mutableStateOf(false) }
    var showTagEditor by remember { mutableStateOf(false) }
    var activeScale by remember(pagerState.currentPage) { mutableFloatStateOf(1f) }
    var rotation by remember(item.uriString) { mutableFloatStateOf(0f) }
    var dismissDragY by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(item.uriString, showExif) {
        if (showExif && exif == null) exif = GalleryMediaLoader.readExif(context, Uri.parse(item.uriString))
    }

    Box(Modifier.fillMaxSize().graphicsLayer { alpha = entrance.value }) {
        Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            HorizontalPager(
                state = pagerState,
                key = { items[it].uriString },
                beyondViewportPageCount = 1,
                userScrollEnabled = !playerLocked && activeScale <= 1.02f,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { translationY = dismissDragY }
                    .pointerInput(activeScale, item.uriString, playerLocked) {
                        if (!playerLocked && activeScale <= 1.02f) {
                            detectVerticalDragGestures(
                                onDragEnd = {
                                    if (kotlin.math.abs(dismissDragY) > 180f) {
                                        onDismissToUri(item.uriString)
                                    }
                                    dismissDragY = 0f
                                },
                                onDragCancel = { dismissDragY = 0f },
                            ) { change, dragAmount ->
                                change.consume()
                                dismissDragY += dragAmount
                            }
                        }
                    },
            ) { page ->
                val pageItem = items[page]
                var pageBmp by remember(pageItem.uriString) {
                    mutableStateOf(GalleryMediaLoader.cachedPreview(pageItem))
                }
                var scale by remember(pageItem.uriString) { mutableFloatStateOf(1f) }
                var offsetX by remember(pageItem.uriString) { mutableFloatStateOf(0f) }
                var offsetY by remember(pageItem.uriString) { mutableFloatStateOf(0f) }
                var containerSize by remember { mutableStateOf(IntSize.Zero) }

                LaunchedEffect(pageItem.uriString) {
                    val uri = Uri.parse(pageItem.uriString)
                    val bitmap = if (pageItem.isVideo) {
                        GalleryMediaLoader.loadThumbnail(context, pageItem, 1080)
                    } else GalleryMediaLoader.loadFullBitmap(context, uri)
                    if (bitmap != null) pageBmp = bitmap
                }

                LaunchedEffect(scale, pagerState.currentPage) {
                    if (page == pagerState.currentPage) activeScale = scale
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .onSizeChanged { containerSize = it },
                    contentAlignment = Alignment.Center,
                ) {
                    pageBmp?.let { bmp ->
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = pageItem.displayName,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(pageItem.uriString) {
                                    detectTapGestures(
                                        onDoubleTap = {
                                            if (scale > 1.2f) {
                                                scale = 1f
                                                offsetX = 0f
                                                offsetY = 0f
                                            } else {
                                                scale = 2.5f
                                            }
                                        },
                                    )
                                }
                                .pointerInput(pageItem.uriString, containerSize) {
                                    awaitEachGesture {
                                        awaitFirstDown(requireUnconsumed = false)
                                        do {
                                            val event = awaitPointerEvent()
                                            val pressedCount = event.changes.count { it.pressed }
                                            val zoomChange = event.calculateZoom()
                                            val panChange = event.calculatePan()
                                            val isPinching = pressedCount >= 2 || kotlin.math.abs(zoomChange - 1f) > 0.01f
                                            if (isPinching || scale > 1.02f) {
                                                val nextScale = (scale * zoomChange).coerceIn(1f, 5f)
                                                scale = nextScale
                                                if (nextScale <= 1.01f) {
                                                    offsetX = 0f
                                                    offsetY = 0f
                                                } else {
                                                    // Prende o pan dentro das bordas da foto ampliada para evitar fundo preto vazio
                                                    val maxX = ((containerSize.width * (nextScale - 1f)) / 2f).coerceAtLeast(0f)
                                                    val maxY = ((containerSize.height * (nextScale - 1f)) / 2f).coerceAtLeast(0f)
                                                    offsetX = (offsetX + panChange.x).coerceIn(-maxX, maxX)
                                                    offsetY = (offsetY + panChange.y).coerceIn(-maxY, maxY)
                                                }
                                                event.changes.forEach { change ->
                                                    if (change.pressed) change.consume()
                                                }
                                            }
                                            // Quando scale == 1f com 1 dedo, não consome o gesto para o HorizontalPager deslizar livremente
                                        } while (event.changes.any { it.pressed })
                                    }
                                }
                                .graphicsLayer {
                                    scaleX = scale
                                    scaleY = scale
                                    translationX = offsetX
                                    translationY = offsetY
                                    rotationZ = if (page == pagerState.currentPage) rotation else 0f
                                },
                        )
                    }
                    // A página anterior continua reproduzindo até o fim do gesto, inclusive se for cancelado.
                    if (pageItem.isVideo && page == pagerState.settledPage) {
                        val video = pageItem.toVideoLibraryItem()
                        val uri = pageItem.uriString
                        FullscreenVideoPlayer(
                            item = video,
                            initialResumeMs = videoDb.resumePositionsMs[uri] ?: 0L,
                            initialSpeed = videoDb.defaultSpeed,
                            onSaveResume = { videoRepository.saveResumePosition(uri, it) },
                            onUpdateDefaultSpeed = videoRepository::setDefaultSpeed,
                            onOpenEditor = { onEditVideo(pageItem) },
                            onDismiss = { onDismissToUri(uri) },
                            onPagerLockChange = { playerLocked = it },
                            topBarExtraActions = {
                                KrillionLiquidToggleIcon(
                                    checked = "fav" in annotation.tags,
                                    onCheckedChange = { onToggleFavorite(uri) },
                                    checkedIcon = Icons.Outlined.Star,
                                    uncheckedIcon = Icons.Outlined.StarBorder,
                                    contentDescription = pageItem.displayName,
                                    checkedTint = Color(0xFFFFA726),
                                    uncheckedTint = Color.White,
                                )
                                Box {
                                    var expanded by remember { mutableStateOf(false) }
                                    IconButton(onClick = { expanded = true }) {
                                        Icon(Icons.Outlined.MoreVert, appString(DesignR.string.krillion_cd_more), tint = Color.White)
                                    }
                                    DropdownMenu(expanded, onDismissRequest = { expanded = false }) {
                                        DropdownMenuItem(
                                            text = { Text(appString(R.string.btn_edit_tags)) },
                                            onClick = { expanded = false; showTagEditor = true },
                                        )
                                        DropdownMenuItem(
                                            text = { Text(appString(R.string.btn_exif)) },
                                            onClick = { expanded = false; showExif = true },
                                        )
                                        DropdownMenuItem(
                                            text = { Text(appString(R.string.btn_delete_media)) },
                                            onClick = { expanded = false; onDeleteMedia(pageItem) },
                                        )
                                    }
                                }
                            },
                        )
                    }
                }
            }

            if (!item.isVideo) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.Black.copy(alpha = 0.72f),
                        modifier = Modifier.weight(1f, fill = false).padding(end = 8.dp),
                    ) {
                        Text(
                            text = "${pagerState.currentPage + 1}/${items.size} • ${item.displayName}",
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Surface(shape = RoundedCornerShape(20.dp), color = Color.Black.copy(alpha = 0.72f)) {
                        TextButton(onClick = { onDismissToUri(item.uriString) }) { Text(appString(DesignR.string.krillion_btn_close), color = Color.White) }
                    }
                }

                // Barra escura translúcida com ícones explicitamente brancos (visíveis em tema escuro e claro)
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(12.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xD9161618),
                ) {
                    FlowRow(
                        modifier = Modifier.padding(8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        val isFav = annotation.tags.contains("fav")
                        KrillionLiquidToggleIcon(
                            checked = isFav,
                            onCheckedChange = { onToggleFavorite(item.uriString) },
                            checkedIcon = Icons.Outlined.Star,
                            uncheckedIcon = Icons.Outlined.StarBorder,
                            contentDescription = item.displayName,
                            checkedTint = Color(0xFFFFA726),
                            uncheckedTint = Color.White,
                        )
                        IconButton(onClick = { rotation = (rotation + 90f) % 360f }) {
                            Icon(Icons.AutoMirrored.Outlined.RotateRight, contentDescription = appString(R.string.btn_rotate), tint = Color.White)
                        }
                        IconButton(onClick = { showTagEditor = true }) {
                            Icon(Icons.AutoMirrored.Outlined.Label, contentDescription = appString(R.string.btn_edit_tags), tint = Color.White)
                        }
                        com.krillion.core.scanner.ScanButton { scanning = true }
                        IconButton(onClick = { showExif = true }) {
                            Icon(Icons.Outlined.Info, contentDescription = appString(R.string.btn_exif), tint = Color.White)
                        }
                        IconButton(onClick = { onEditPhoto(item) }) {
                            Icon(Icons.Outlined.Edit, contentDescription = appString(R.string.btn_edit_photo), tint = Color.White)
                        }
                        TextButton(onClick = { onShareClean(item) }) {
                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(appString(R.string.btn_share_clean), color = Color.White)
                        }
                        IconButton(onClick = { onDeleteMedia(item) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = appString(R.string.btn_delete_media), tint = Color.White)
                        }
                    }
                }
            }
        }
    }

    val exifSnapshot = exif
    if (showExif && exifSnapshot != null) {
        val e = exifSnapshot
        AlertDialog(
            onDismissRequest = { showExif = false },
            title = { Text(appString(R.string.dialog_exif_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${appString(R.string.exif_camera)}: ${listOf(e.cameraMake, e.cameraModel).filter { it.isNotBlank() }.joinToString(" ").ifBlank { "-" }}")
                    Text("${appString(R.string.exif_date)}: ${e.dateTime.ifBlank { "-" }}")
                    Text("${appString(R.string.exif_exposure)}: ${e.exposureTime.ifBlank { "-" }} / f/${e.fNumber.ifBlank { "-" }}")
                    Text("${appString(R.string.exif_iso_focal)}: ISO ${e.iso.ifBlank { "-" }} / ${e.focalLength.ifBlank { "-" }}")
                    Text("${appString(R.string.exif_dims)}: ${e.width} x ${e.height}")
                    Text("${appString(R.string.exif_gps)}: ${if (e.hasGps) e.gpsCoords else appString(R.string.exif_gps_none)}")
                    if (e.hasGps) TextButton({
                        val coords = e.gpsCoords.replace(" ", "")
                        val geo = Intent(Intent.ACTION_VIEW, Uri.parse("geo:$coords?q=$coords"))
                        runCatching { context.startActivity(Intent(geo).setPackage("com.krillion.maps")) }
                            .onFailure { runCatching { context.startActivity(geo) } }
                    }) { Text(appString(R.string.open_map)) }
                }
            },
            confirmButton = { TextButton(onClick = { showExif = false }) { Text(appString(DesignR.string.krillion_btn_close)) } },
        )
    }

    if (showTagEditor) {
        var tagsText by remember(annotation) { mutableStateOf(annotation.tags.joinToString(", ")) }
        var rating by remember(annotation) { mutableStateOf(annotation.rating) }
        AlertDialog(
            onDismissRequest = { showTagEditor = false },
            title = { Text(appString(R.string.dialog_tags_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        (1..5).forEach { star ->
                            IconButton(onClick = { rating = if (rating == star) 0 else star }) {
                                Icon(
                                    if (star <= rating) Icons.Outlined.Star else Icons.Outlined.StarBorder,
                                    contentDescription = "$star / 5",
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = tagsText,
                        onValueChange = { tagsText = it },
                        label = { Text(appString(R.string.hint_tags_csv)) },
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val tags = tagsText.split(',').map { it.trim() }.filter { it.isNotEmpty() }
                        onUpdateAnnotation(item.uriString, rating, tags)
                        showTagEditor = false
                    },
                ) { Text(appString(DesignR.string.krillion_btn_save)) }
            },
            dismissButton = { TextButton(onClick = { showTagEditor = false }) { Text(appString(DesignR.string.krillion_btn_cancel)) } },
        )
    }
}

private var imageIndexVersion by mutableStateOf(0)
private fun GalleryMediaItem.indexKey() = "$uriString#$dateModifiedSec#$sizeBytes"

@Composable
private fun PhotoActions(photos: List<GalleryMediaItem>, candidates: List<GalleryMediaItem>, view: (GalleryMediaItem) -> Unit, close: () -> Unit) {
    val c = LocalContext.current
    val resources = LocalAppResources.current
    val scope = rememberCoroutineScope()
    val index = remember { c.getSharedPreferences("image_index", 0) }
    var done by remember { mutableStateOf<Int?>(null) }
    var similar by remember { mutableStateOf(false) }
    if (similar && photos.size == 1) {
        SimilarPhotos(photos.first(), candidates, { similar = false }) {
            similar = false
            close()
            view(it)
        }
    }
    fun message(text: String) = android.widget.Toast.makeText(c, text, android.widget.Toast.LENGTH_SHORT).show()
    if (done != null) {
        Text("$done / ${photos.size}", Modifier.padding(12.dp))
        return
    }
    FlowRow(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
        TextButton(close) { Text("×  " + appString(R.string.batch_selected, photos.size)) }
        if (photos.size == 1) TextButton({ similar = true }) { Text(appString(R.string.find_similar)) }
        TextButton({
            scope.launch {
                done = 0
                val streams = arrayListOf<Uri>()
                for ((i,photo) in photos.withIndex()) {
                    val file = GalleryMediaLoader.prepareCleanShareFile(c, Uri.parse(photo.uriString), photo.displayName)
                    if (file != null) streams.add(FileProvider.getUriForFile(c, "${BuildConfig.APPLICATION_ID}.fileprovider", file))
                    done = i+1
                }
                if (streams.isEmpty() || streams.size != photos.size) message(resources.getString(R.string.msg_action_failed))
                else runCatching {
                    val share = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                        type = "image/jpeg"
                        putParcelableArrayListExtra(Intent.EXTRA_STREAM, streams)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    c.startActivity(Intent.createChooser(share,null))
                }.onFailure { message(resources.getString(R.string.msg_action_failed)) }
                close()
            }
        }) { Text(appString(R.string.btn_share_clean)) }
        TextButton({
            scope.launch {
                done = 0
                var success = 0
                for ((i, photo) in photos.withIndex()) {
                    val text = com.krillion.core.scanner.recognizePhoto(c, Uri.parse(photo.uriString))
                    if (!text.isNullOrBlank()) {
                        index.edit().putString(photo.indexKey(), text.take(24000)).apply()
                        success++
                    }
                    done = i+1
                }
                imageIndexVersion++
                message(resources.getString(R.string.batch_scan_msg, success, photos.size))
                close()
            }
        }) { Text(appString(R.string.batch_index)) }
        if (photos.any { index.contains(it.indexKey()) }) TextButton({
            val editor = index.edit()
            photos.forEach { editor.remove(it.indexKey()) }
            editor.apply()
            imageIndexVersion++
            close()
        }) { Text(appString(R.string.batch_forget)) }
    }
}

@Composable
private fun SimilarPhotos(reference: GalleryMediaItem, candidates: List<GalleryMediaItem>, close: () -> Unit, show: (GalleryMediaItem) -> Unit) {
    val context = LocalContext.current
    val photos = remember(reference, candidates) { candidates.filter { !it.isVideo && it.uriString != reference.uriString } }
    var matches by remember(reference) { mutableStateOf(emptyList<GalleryMediaItem>()) }
    var scanned by remember(reference) { mutableStateOf(0) }
    var failed by remember(reference) { mutableStateOf(false) }
    LaunchedEffect(reference, photos) {
        suspend fun sample(item: GalleryMediaItem): IntArray? = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            val source = GalleryMediaLoader.loadFullBitmap(context, Uri.parse(item.uriString), 80) ?: return@withContext null
            try {
                val small = Bitmap.createScaledBitmap(source, 8, 8, true)
                val pixels = IntArray(64)
                small.getPixels(pixels, 0, 8, 0, 0, 8, 8)
                if (small !== source) small.recycle()
                pixels
            } finally { source.recycle() }
        }
        val source = sample(reference)
        if (source == null) { failed = true; return@LaunchedEffect }
        val ranked = mutableListOf<Pair<Int, GalleryMediaItem>>()
        for ((index, item) in photos.withIndex()) {
            sample(item)?.let {
                val score = photoDistance(source, it)
                if (score < 64 * 3 * 56) {
                    ranked.add(score to item)
                    ranked.sortBy { pair -> pair.first }
                    if (ranked.size > 48) ranked.removeAt(48)
                }
            }
            if (index % 12 == 0 || index == photos.lastIndex) {
                matches = ranked.map { it.second }
                scanned = index + 1
            }
        }
    }
    AlertDialog(onDismissRequest = close, title = { Text(appString(R.string.find_similar)) },
        text = {
            Column {
                when {
                    failed -> Text(appString(R.string.msg_action_failed))
                    scanned < photos.size -> {
                        Text("$scanned / ${photos.size}")
                        androidx.compose.material3.LinearProgressIndicator({ scanned.toFloat()/photos.size.coerceAtLeast(1) }, Modifier.fillMaxWidth())
                    }
                    matches.isEmpty() -> Text(appString(R.string.no_similar))
                }
                LazyVerticalGrid(columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(3),
                    modifier = Modifier.fillMaxWidth().height(300.dp)) {
                    items(matches, key = { it.uriString }) { item ->
                        MediaThumbnailTile(false, {}, item, null) { show(item) }
                    }
                }
            }
        }, confirmButton = { TextButton(close) { Text(appString(android.R.string.cancel)) } })
}

internal fun photoDistance(a: IntArray, b: IntArray): Int {
    var difference = 0
    for (i in a.indices) {
        for (shift in 0..16 step 8) {
            difference += kotlin.math.abs(((a[i] ushr shift) and 255) - ((b[i] ushr shift) and 255))
        }
    }
    return difference
}
