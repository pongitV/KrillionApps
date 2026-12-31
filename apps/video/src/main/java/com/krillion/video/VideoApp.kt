package com.krillion.video

import android.Manifest
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.util.Size
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.krillion.core.common.KrillionFormatters
import com.krillion.core.common.KrillionViewPrefsRepository
import com.krillion.core.designsystem.R as DesignR
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.core.designsystem.components.KrillionActiveSearchChip
import com.krillion.core.designsystem.components.KrillionDefaultAppConfig
import com.krillion.core.designsystem.components.KrillionEditableFilterBar
import com.krillion.core.designsystem.components.KrillionEmptyState
import com.krillion.core.designsystem.components.KrillionExpandableSearchFab
import com.krillion.core.designsystem.components.KrillionGlideNavigationBar
import com.krillion.core.designsystem.components.KrillionGridSortConfig
import com.krillion.core.designsystem.components.KrillionGridSortDialog
import com.krillion.core.designsystem.components.KrillionNavItem
import com.krillion.core.designsystem.components.KrillionPermissionCard
import com.krillion.core.designsystem.components.KrillionSettingsScreen
import com.krillion.core.designsystem.components.KrillionSortOption
import com.krillion.core.designsystem.components.KrillionTabTransition
import com.krillion.core.designsystem.components.KrillionTokens
import com.krillion.core.designsystem.components.KrillionTopAppBar
import com.krillion.core.designsystem.components.LocalKrillionDockBottomPadding
import com.krillion.core.designsystem.components.withoutBottom
import com.krillion.core.designsystem.locale.LocalAppResources
import com.krillion.core.designsystem.locale.appString
import com.krillion.video.data.VideoLibraryLoader
import com.krillion.video.data.VideoRepository
import com.krillion.video.editor.VideoEditorScreen
import com.krillion.video.model.VideoDatabase
import com.krillion.video.model.VideoFilterEngine
import com.krillion.video.model.VideoLibraryItem
import com.krillion.video.player.FullscreenVideoPlayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

enum class VideoTab(
    @param:StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    VIDEOS(R.string.tab_videos, Icons.Rounded.PlayCircle, Icons.Outlined.PlayCircle),
    FOLDERS(R.string.tab_folders, Icons.Rounded.Folder, Icons.Outlined.Folder),
}

/**
 * Interface principal do Krillion Video com gestos de tela, legendas `.srt`/`.ass`, velocidade e A-B loop.
 */
@Composable
fun VideoApp(
    appState: KrillionAppState,
    database: VideoDatabase,
    videos: List<VideoLibraryItem>,
    hasVideoPermission: Boolean,
    onPermissionResult: (Boolean) -> Unit,
    onAddSafVideo: (VideoLibraryItem) -> Unit,
    selectedTab: VideoTab,
    onSelectTab: (VideoTab) -> Unit,
    selectedFilterId: String?,
    onSelectFilter: (String?) -> Unit,
    selectedFolder: String?,
    onSelectFolder: (String?) -> Unit,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    playingUri: String?,
    onPlayUri: (String?) -> Unit,
    showSettingsScreen: Boolean,
    onShowSettingsScreen: (Boolean) -> Unit,
    onRefresh: () -> Unit,
    repository: VideoRepository,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val viewPrefsRepo = remember { KrillionViewPrefsRepository(context, "video") }
    val initialPrefs = remember { viewPrefsRepo.load() }
    var gridSort by remember {
        mutableStateOf(
            KrillionGridSortConfig(
                isGrid = initialPrefs.isGrid,
                columns = initialPrefs.gridColumns,
                sortFieldId = initialPrefs.sortField.ifBlank { "date" },
                sortAscending = initialPrefs.sortAscending,
            ),
        )
    }
    var showGridSortDialog by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<VideoLibraryItem?>(null) }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted -> onPermissionResult(granted) }

    val openSafVideo = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            onAddSafVideo(VideoLibraryLoader.inspectSafVideo(context, uri))
        }
    }

    BackHandler(enabled = showSettingsScreen) { onShowSettingsScreen(false) }
    com.krillion.core.designsystem.components.KrillionTabBackStackHandler(
        currentTab = selectedTab,
        onNavigateToTab = onSelectTab,
        enabled = !showSettingsScreen,
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            KrillionTopAppBar(
                title = appString(selectedTab.labelRes),
                showSettingsScreen = showSettingsScreen,
                themeTransitionState = appState.themeTransitionState,
                onOpenSettings = { onShowSettingsScreen(true) },
                onBackFromSettings = { onShowSettingsScreen(false) },
                onOpenGridSort = if (selectedTab == VideoTab.VIDEOS) {
                    { showGridSortDialog = true }
                } else {
                    null
                },
                actions = {
                    IconButton(onClick = { openSafVideo.launch(arrayOf("video/*")) }, modifier = Modifier.size(44.dp)) {
                        Icon(Icons.Outlined.FolderOpen, contentDescription = appString(R.string.btn_open_saf), modifier = Modifier.size(22.dp))
                    }
                    IconButton(onClick = onRefresh, modifier = Modifier.size(44.dp)) {
                        Icon(Icons.Outlined.Refresh, contentDescription = appString(R.string.cd_refresh), modifier = Modifier.size(22.dp))
                    }
                },
            )
        },
        bottomBar = {
            if (!showSettingsScreen) {
                val navItems = VideoTab.entries.map { tab ->
                    val label = appString(tab.labelRes)
                    KrillionNavItem(label = label, icon = tab.unselectedIcon, selectedIcon = tab.selectedIcon, contentDescription = label)
                }
                KrillionGlideNavigationBar(
                    items = navItems,
                    selectedIndex = selectedTab.ordinal,
                    onSelect = { idx -> onSelectTab(VideoTab.entries[idx]) },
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
                modifier = Modifier.padding(innerPadding),
                defaultAppConfig = KrillionDefaultAppConfig(
                    title = "Default Video Player",
                    subtitle = "Open video files with Krillion Video",
                ),
            )
        } else {
            androidx.compose.runtime.CompositionLocalProvider(
                LocalKrillionDockBottomPadding provides innerPadding.calculateBottomPadding(),
            ) {
            val contentModifier = Modifier.fillMaxSize().padding(innerPadding.withoutBottom())
            when (activeTab) {
                VideoTab.VIDEOS -> VideosListScreen(
                    database = database,
                    videos = videos,
                    hasPermission = hasVideoPermission,
                    onRequestPermission = {
                        val perm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            Manifest.permission.READ_MEDIA_VIDEO
                        } else {
                            Manifest.permission.READ_EXTERNAL_STORAGE
                        }
                        permLauncher.launch(perm)
                    },
                    selectedFilterId = selectedFilterId,
                    onSelectFilter = onSelectFilter,
                    selectedFolder = selectedFolder,
                    onClearFolder = { onSelectFolder(null) },
                    searchQuery = searchQuery,
                    onSearchQueryChange = onSearchQueryChange,
                    onCreateFilter = repository::addFilter,
                    onUpdateFilter = repository::updateFilter,
                    onDeleteFilter = { id ->
                        if (selectedFilterId == id) onSelectFilter(null)
                        repository.deleteFilter(id)
                    },
                    onMoveFilter = repository::moveFilter,
                    onResetFilters = {
                        onSelectFilter(null)
                        repository.resetFilters()
                    },
                    onPlayVideo = { onPlayUri(it.uriString) },
                    gridSort = gridSort,
                    modifier = contentModifier,
                )

                VideoTab.FOLDERS -> FoldersScreen(
                    videos = videos,
                    onSelectFolder = onSelectFolder,
                    modifier = contentModifier,
                )
            }
            }
        }
        }
    }

    if (showGridSortDialog) {
        KrillionGridSortDialog(
            config = gridSort,
            sortOptions = listOf(
                KrillionSortOption("date", "Date"),
                KrillionSortOption("title", "Title"),
                KrillionSortOption("duration", "Duration"),
                KrillionSortOption("size", "Size"),
            ),
            onApply = { next ->
                gridSort = next
                viewPrefsRepo.saveGridSort(next.isGrid, next.columns, next.sortFieldId, next.sortAscending)
            },
            onDismiss = { showGridSortDialog = false },
        )
    }

    editingItem?.let { editTarget ->
        VideoEditorScreen(
            initialItem = editTarget,
            onDismiss = { editingItem = null },
            onExportedVideo = { uri ->
                editingItem = null
                scope.launch {
                    val item = VideoLibraryLoader.inspectSafVideo(context, uri)
                    onAddSafVideo(item)
                }
            },
        )
    } ?: playingUri?.let { uriStr ->
        val item = videos.firstOrNull { it.uriString == uriStr }
            ?: VideoLibraryItem(uriStr, Uri.parse(uriStr).lastPathSegment ?: "Video", "SAF", 0L, 0L, 0, 0, "video/*", 0L)
        FullscreenVideoPlayer(
            item = item,
            initialResumeMs = database.resumePositionsMs[uriStr] ?: 0L,
            initialSpeed = database.defaultSpeed,
            onSaveResume = { posMs -> repository.saveResumePosition(uriStr, posMs) },
            onUpdateDefaultSpeed = repository::setDefaultSpeed,
            onOpenEditor = { target ->
                onPlayUri(null)
                editingItem = target
            },
            onDismiss = { onPlayUri(null) },
        )
    }
}

@Composable
private fun VideosListScreen(
    database: VideoDatabase,
    videos: List<VideoLibraryItem>,
    hasPermission: Boolean,
    onRequestPermission: () -> Unit,
    selectedFilterId: String?,
    onSelectFilter: (String?) -> Unit,
    selectedFolder: String?,
    onClearFolder: () -> Unit,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onCreateFilter: (String, String) -> Unit,
    onUpdateFilter: (String, String, String) -> Unit,
    onDeleteFilter: (String) -> Unit,
    onMoveFilter: (String, Int) -> Unit,
    onResetFilters: () -> Unit,
    onPlayVideo: (VideoLibraryItem) -> Unit,
    gridSort: KrillionGridSortConfig,
    modifier: Modifier = Modifier,
) {
    val appResources = LocalAppResources.current
    val activeFilter = remember(database.filters, selectedFilterId) { database.filters.firstOrNull { it.id == selectedFilterId } }
    val filtered = remember(videos, activeFilter, selectedFolder, searchQuery, database.favoriteUris, database.resumePositionsMs, gridSort) {
        val q = searchQuery.trim().lowercase()
        val list = videos.filter { item ->
            val okFolder = selectedFolder == null || item.folderName == selectedFolder
            val okFilter = activeFilter == null || VideoFilterEngine.matches(
                item = item,
                isFavorite = item.uriString in database.favoriteUris,
                resumeMs = database.resumePositionsMs[item.uriString] ?: 0L,
                filter = activeFilter,
            )
            val okQuery = q.isEmpty() || item.title.lowercase().contains(q) || item.folderName.lowercase().contains(q)
            okFolder && okFilter && okQuery
        }
        val sorted = when (gridSort.sortFieldId) {
            "title" -> list.sortedBy { it.title.lowercase() }
            "duration" -> list.sortedBy { it.durationMs }
            "size" -> list.sortedBy { it.sizeBytes }
            else -> list.sortedBy { it.dateAddedSec }
        }
        if (gridSort.sortAscending) sorted else sorted.reversed()
    }

    var showSearchDialog by remember { mutableStateOf(false) }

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
            ruleHint = appString(R.string.video_filter_rule_hint),
        )

        if (selectedFolder != null) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(selectedFolder, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                TextButton(onClick = onClearFolder) { Text(appString(DesignR.string.krillion_btn_close)) }
            }
        }

        if (filtered.isEmpty()) {
            KrillionEmptyState(
                icon = Icons.Outlined.PlayCircle,
                title = appString(R.string.empty_videos_title),
                subtitle = appString(R.string.empty_videos_sub),
            )
        } else if (gridSort.isGrid) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(gridSort.columns.coerceIn(1, 6)),
                modifier = Modifier.fillMaxSize(),
                contentPadding = com.krillion.core.designsystem.components.krillionListPaddingWithDock(KrillionTokens.ListPaddingWithFab),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(items = filtered, key = { it.uriString }) { item ->
                    val resumeMs = database.resumePositionsMs[item.uriString] ?: 0L
                    VideoLibraryGridCard(item = item, resumeMs = resumeMs, onClick = { onPlayVideo(item) })
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = com.krillion.core.designsystem.components.krillionListPaddingWithDock(KrillionTokens.ListPaddingWithFab),
                verticalArrangement = Arrangement.spacedBy(KrillionTokens.ItemSpacing),
            ) {
                items(items = filtered, key = { it.uriString }) { item ->
                    val resumeMs = database.resumePositionsMs[item.uriString] ?: 0L
                    VideoLibraryRowCard(item = item, resumeMs = resumeMs, onClick = { onPlayVideo(item) })
                }
            }
        }
        }
        KrillionExpandableSearchFab(
            expanded = showSearchDialog,
            query = searchQuery,
            placeholder = appResources.getString(R.string.hint_search_videos, videos.size),
            onExpandedChange = { showSearchDialog = it },
            onQueryChange = onSearchQueryChange,
            modifier = Modifier.align(Alignment.BottomEnd).padding(
                end = if (showSearchDialog) 0.dp else 16.dp,
                bottom = if (showSearchDialog) 0.dp else 16.dp,
            ),
        )
    }
}

@Composable
private fun VideoThumbBox(item: VideoLibraryItem, modifier: Modifier) {
    val context = LocalContext.current
    var thumb by remember(item.uriString) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(item.uriString) {
        thumb = withContext(Dispatchers.IO) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                runCatching { context.contentResolver.loadThumbnail(Uri.parse(item.uriString), Size(320, 240), null) }.getOrNull()
            } else null
        }
    }
    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center,
    ) {
        thumb?.let { bmp ->
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } ?: Icon(Icons.Outlined.PlayCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(30.dp))
    }
}

private fun formatVideoMeta(item: VideoLibraryItem): String {
    val ext = item.title.substringAfterLast('.', "").uppercase(Locale.US)
        .ifBlank { item.mimeType.substringAfter('/').uppercase(Locale.US).ifBlank { "VIDEO" } }
    val sizeMb = String.format(Locale.US, "%.1f MB", item.sizeBytes / (1024.0 * 1024.0))
    val res = if (item.height > 0) "${item.height}p" else "Local"
    return "$ext • $sizeMb • $res"
}

@Composable
private fun VideoLibraryRowCard(item: VideoLibraryItem, resumeMs: Long, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Surface(
        modifier = Modifier.fillMaxWidth().clip(shape).clickable(onClick = onClick),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Mesmo layout atualizado do Music Player: miniatura grande encostada nas bordas
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                VideoThumbBox(item = item, modifier = Modifier.width(108.dp).height(82.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Column(
                    modifier = Modifier.weight(1f).padding(end = 12.dp, top = 8.dp, bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(item.folderName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(item.title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(formatVideoMeta(item), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(formatDuration(item.durationMs), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            if (resumeMs > 1000L && item.durationMs > 0L) {
                LinearProgressIndicator(
                    progress = { (resumeMs.toFloat() / item.durationMs.toFloat()).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun VideoLibraryGridCard(item: VideoLibraryItem, resumeMs: Long, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Surface(
        modifier = Modifier.fillMaxWidth().clip(shape).clickable(onClick = onClick),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            VideoThumbBox(item = item, modifier = Modifier.fillMaxWidth().height(110.dp))
            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(item.folderName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(item.title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(formatVideoMeta(item), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Text(formatDuration(item.durationMs), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
            }
            if (resumeMs > 1000L && item.durationMs > 0L) {
                LinearProgressIndicator(
                    progress = { (resumeMs.toFloat() / item.durationMs.toFloat()).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun FoldersScreen(
    videos: List<VideoLibraryItem>,
    onSelectFolder: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val appResources = LocalAppResources.current
    val grouped = remember(videos) { videos.groupBy { it.folderName }.entries.sortedByDescending { it.value.size } }
    LazyColumn(modifier = modifier, contentPadding = com.krillion.core.designsystem.components.krillionListPaddingWithDock(PaddingValues(16.dp)), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items(items = grouped, key = { it.key }) { (folder, list) ->
            Card(
                modifier = Modifier.fillMaxWidth().clickable { onSelectFolder(folder) },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(folder, fontWeight = FontWeight.SemiBold)
                        Text(appResources.getString(R.string.folder_videos_count, list.size), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}


private fun formatDuration(ms: Long): String = KrillionFormatters.formatDurationMs(ms, includeHours = true)
