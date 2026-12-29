package com.krillion.video

import android.Manifest
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Size
import androidx.annotation.OptIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import com.krillion.core.common.KrillionViewPrefsRepository
import com.krillion.core.designsystem.components.KrillionGlideNavigationBar
import com.krillion.core.designsystem.components.LocalKrillionDockBottomPadding
import com.krillion.core.designsystem.components.withoutBottom
import com.krillion.core.designsystem.components.KrillionNavItem
import com.krillion.core.designsystem.components.KrillionExpandableSearchFab
import com.krillion.core.designsystem.components.KrillionDefaultAppConfig
import com.krillion.core.designsystem.components.KrillionGridSortConfig
import com.krillion.core.designsystem.components.KrillionGridSortDialog
import com.krillion.core.designsystem.components.KrillionSortOption
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material3.AlertDialog
import androidx.compose.material.icons.outlined.Edit
import com.krillion.video.editor.VideoEditorScreen
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.krillion.core.common.KrillionFormatters
import com.krillion.core.designsystem.R as DesignR
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.core.designsystem.components.KrillionActiveSearchChip
import com.krillion.core.designsystem.components.KrillionEditableFilterBar
import com.krillion.core.designsystem.components.KrillionEmptyState
import com.krillion.core.designsystem.components.KrillionFloatingSearchFab
import com.krillion.core.designsystem.components.KrillionPermissionCard
import com.krillion.core.designsystem.components.KrillionSearchDialog
import com.krillion.core.designsystem.components.KrillionSettingsScreen
import com.krillion.core.designsystem.components.KrillionTabTransition
import com.krillion.core.designsystem.components.KrillionTokens
import com.krillion.core.designsystem.components.KrillionTopAppBar
import com.krillion.core.designsystem.locale.LocalAppResources
import com.krillion.core.designsystem.locale.appString
import com.krillion.video.data.VideoLibraryLoader
import com.krillion.video.data.VideoRepository
import com.krillion.video.model.SubtitleCue
import com.krillion.video.model.PipAspectHelper
import com.krillion.video.model.SubtitleParser
import com.krillion.video.model.VideoAspectMode
import com.krillion.video.model.VideoDatabase
import com.krillion.video.model.VideoFilterEngine
import com.krillion.video.model.VideoLibraryItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.abs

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
        FullscreenVideoPlayerDialog(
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

private tailrec fun Context.findActivity(): android.app.Activity? = when (this) {
    is android.app.Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@OptIn(UnstableApi::class)
@Composable
private fun FullscreenVideoPlayerDialog(
    item: VideoLibraryItem,
    initialResumeMs: Long,
    initialSpeed: Float,
    onSaveResume: (Long) -> Unit,
    onUpdateDefaultSpeed: (Float) -> Unit,
    onOpenEditor: (VideoLibraryItem) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val appResources = LocalAppResources.current

    var errorMessage by remember(item.uriString) { mutableStateOf<String?>(null) }
    var isPlaying by remember(item.uriString) { mutableStateOf(false) }
    var isLocked by remember { mutableStateOf(false) }
    var showControls by remember { mutableStateOf(true) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var speed by remember { mutableFloatStateOf(initialSpeed.coerceIn(0.25f, 4.0f)) }
    var videoWidth by remember(item.uriString) { mutableIntStateOf(item.width) }
    var videoHeight by remember(item.uriString) { mutableIntStateOf(item.height) }
    var hudText by remember { mutableStateOf<String?>(null) }

    var posMs by remember(item.uriString) { mutableLongStateOf(initialResumeMs.coerceAtLeast(0L)) }
    var durMs by remember(item.uriString) { mutableLongStateOf(item.durationMs.coerceAtLeast(1L)) }
    var abPointA by remember(item.uriString) { mutableStateOf<Long?>(null) }
    var abPointB by remember(item.uriString) { mutableStateOf<Long?>(null) }

    val exoPlayer = remember(item.uriString) {
        ExoPlayer.Builder(context.applicationContext)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                    .build(),
                true,
            )
            .setHandleAudioBecomingNoisy(true)
            .build()
    }

    fun safeSeekTo(targetMs: Long) {
        val total = runCatching { exoPlayer.duration }.getOrDefault(C.TIME_UNSET)
        val upper = if (total > 0L && total != C.TIME_UNSET) total else durMs
        val clamped = targetMs.coerceIn(0L, upper.coerceAtLeast(1L))
        runCatching { exoPlayer.seekTo(clamped) }
        posMs = clamped
    }

    DisposableEffect(exoPlayer, item.uriString) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    val total = runCatching { exoPlayer.duration }.getOrDefault(C.TIME_UNSET)
                    if (total > 0L && total != C.TIME_UNSET) {
                        durMs = total
                    }
                } else if (playbackState == Player.STATE_ENDED) {
                    isPlaying = false
                }
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    videoWidth = videoSize.width
                    videoHeight = videoSize.height
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                isPlaying = false
                errorMessage = error.errorCodeName + (error.cause?.localizedMessage?.let { ": $it" } ?: "")
            }
        }
        exoPlayer.addListener(listener)
        runCatching {
            exoPlayer.setMediaItem(MediaItem.fromUri(Uri.parse(item.uriString)))
            if (initialResumeMs > 1000L) {
                exoPlayer.seekTo(initialResumeMs)
            }
            val safeSpeed = initialSpeed.coerceIn(0.25f, 4.0f)
            if (safeSpeed != 1.0f) {
                exoPlayer.playbackParameters = PlaybackParameters(safeSpeed)
            }
            exoPlayer.playWhenReady = true
            exoPlayer.prepare()
        }.onFailure { err ->
            errorMessage = err.localizedMessage ?: "Unable to open video"
        }

        onDispose {
            val savedPos = runCatching { exoPlayer.currentPosition.coerceAtLeast(0L) }.getOrDefault(posMs)
            onSaveResume(savedPos)
            exoPlayer.removeListener(listener)
            runCatching { exoPlayer.release() }
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        val savedPos = runCatching { exoPlayer.currentPosition.coerceAtLeast(0L) }.getOrDefault(posMs)
        onSaveResume(savedPos)
        if (context.findActivity()?.isInPictureInPictureMode != true) {
            runCatching { exoPlayer.pause() }
        }
    }

    LaunchedEffect(exoPlayer, abPointA, abPointB) {
        while (true) {
            delay(250L)
            val current = runCatching { exoPlayer.currentPosition.coerceAtLeast(0L) }.getOrDefault(posMs)
            posMs = current
            val total = runCatching { exoPlayer.duration }.getOrDefault(C.TIME_UNSET)
            if (total > 0L && total != C.TIME_UNSET) {
                durMs = total
            }
            val a = abPointA
            val b = abPointB
            if (a != null && b != null && b > a && current >= b) {
                safeSeekTo(a)
            }
        }
    }

    BackHandler {
        val savedPos = runCatching { exoPlayer.currentPosition.coerceAtLeast(0L) }.getOrDefault(posMs)
        onSaveResume(savedPos)
        runCatching { exoPlayer.pause() }
        onDismiss()
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    keepScreenOn = true
                    setShutterBackgroundColor(android.graphics.Color.BLACK)
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    player = exoPlayer
                }
            },
            update = { view ->
                view.player = exoPlayer
                view.resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
            },
            onRelease = { view ->
                view.player = null
            },
        )

        errorMessage?.let { err ->
            Surface(
                modifier = Modifier.align(Alignment.Center).padding(24.dp),
                shape = RoundedCornerShape(14.dp),
                color = Color.Black.copy(alpha = 0.85f),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(err, color = Color.White, textAlign = TextAlign.Center)
                    OutlinedButton(onClick = { onDismiss() }) {
                        Text(appString(DesignR.string.krillion_btn_close), color = Color.White)
                    }
                }
            }
        }

        // Camada de gestos: toque (controles), toque duplo (-10s/+10s) e arrasto horizontal (seek)
        var dragSeekAccumulatorMs by remember { mutableLongStateOf(0L) }
        LaunchedEffect(hudText, dragSeekAccumulatorMs) {
            if (hudText != null && dragSeekAccumulatorMs == 0L) {
                delay(900L)
                hudText = null
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(isLocked) {
                    detectTapGestures(
                        onTap = { showControls = !showControls },
                        onDoubleTap = { offset ->
                            if (isLocked) return@detectTapGestures
                            val deltaMs = if (offset.x < size.width / 2f) -10_000L else 10_000L
                            val current = runCatching { exoPlayer.currentPosition.coerceAtLeast(0L) }.getOrDefault(posMs)
                            safeSeekTo(current + deltaMs)
                            hudText = appResources.getString(R.string.gesture_seek_hud, (deltaMs / 1000L).toInt())
                        },
                    )
                }
                .pointerInput(isLocked, durMs) {
                    detectHorizontalDragGestures(
                        onDragStart = { dragSeekAccumulatorMs = 0L },
                        onDragEnd = {
                            if (!isLocked && abs(dragSeekAccumulatorMs) >= 1000L) {
                                val current = runCatching { exoPlayer.currentPosition.coerceAtLeast(0L) }.getOrDefault(posMs)
                                safeSeekTo(current + dragSeekAccumulatorMs)
                            }
                            dragSeekAccumulatorMs = 0L
                            hudText = null
                        },
                        onDragCancel = {
                            dragSeekAccumulatorMs = 0L
                            hudText = null
                        },
                    ) { change, dragAmount ->
                        if (isLocked) return@detectHorizontalDragGestures
                        change.consume()
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        dragSeekAccumulatorMs += ((dragAmount / w) * 60_000f).toLong()
                        hudText = appResources.getString(R.string.gesture_seek_hud, (dragSeekAccumulatorMs / 1000L).toInt())
                    }
                },
        )

        hudText?.let { hud ->
            Surface(
                modifier = Modifier.align(Alignment.Center),
                shape = RoundedCornerShape(14.dp),
                color = Color.Black.copy(alpha = 0.72f),
            ) {
                Text(hud, color = Color.White, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp))
            }
        }

        if (showControls) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.55f))
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(item.title, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                IconButton(onClick = { isLocked = !isLocked }) {
                    Icon(
                        imageVector = if (isLocked) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                        contentDescription = appString(if (isLocked) R.string.btn_unlock_screen else R.string.btn_lock_screen),
                        tint = Color.White,
                    )
                }
                if (!isLocked) {
                    TextButton(
                        onClick = {
                            val savedPos = runCatching { exoPlayer.currentPosition.coerceAtLeast(0L) }.getOrDefault(posMs)
                            onSaveResume(savedPos)
                            runCatching { exoPlayer.pause() }
                            onDismiss()
                        },
                    ) {
                        Text(appString(DesignR.string.krillion_btn_close), color = Color.White)
                    }
                }
            }

            if (!isLocked) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.76f))
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Slider(
                        value = (posMs.toFloat() / durMs.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f),
                        onValueChange = { frac -> safeSeekTo((frac * durMs).toLong()) },
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("${formatDuration(posMs)} / ${formatDuration(durMs)}", color = Color.White, style = MaterialTheme.typography.labelSmall)
                        IconButton(
                            onClick = {
                                runCatching {
                                    if (exoPlayer.isPlaying) {
                                        exoPlayer.pause()
                                    } else {
                                        if (exoPlayer.playbackState == Player.STATE_ENDED) {
                                            exoPlayer.seekTo(0L)
                                        }
                                        exoPlayer.play()
                                    }
                                }
                            },
                        ) {
                            Icon(if (isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow, contentDescription = null, tint = Color.White)
                        }
                    }

                    // Painel horizontal ampliado e detalhado do Loop A-B
                    val pointA = abPointA
                    val pointB = abPointB
                    val abStatus = when {
                        pointA != null && pointB != null -> appString(
                            R.string.ab_loop_active_fmt,
                            formatDuration(pointA),
                            formatDuration(pointB),
                            formatDuration((pointB - pointA).coerceAtLeast(0L)),
                        )
                        pointA != null -> appString(R.string.ab_loop_waiting_b, formatDuration(pointA))
                        else -> appString(R.string.ab_loop_off)
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White.copy(alpha = 0.08f),
                        border = BorderStroke(
                            1.dp,
                            if (abPointA != null && abPointB != null) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.18f),
                        ),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = appString(R.string.ab_loop_title),
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = abStatus,
                                    color = if (abPointA != null && abPointB != null) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.78f),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            // Barra visual representando o trecho [A..B] dentro da duração total
                            val safeDur = durMs.coerceAtLeast(1L).toFloat()
                            val startFrac = ((abPointA ?: 0L).toFloat() / safeDur).coerceIn(0f, 1f)
                            val endFrac = ((abPointB ?: abPointA ?: 0L).toFloat() / safeDur).coerceIn(startFrac, 1f)
                            BoxWithConstraints(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(Color.White.copy(alpha = 0.18f)),
                            ) {
                                if (abPointA != null) {
                                    val barW = maxWidth * (endFrac - startFrac).coerceAtLeast(0.02f)
                                    Box(
                                        modifier = Modifier
                                            .padding(start = maxWidth * startFrac)
                                            .width(barW)
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(MaterialTheme.colorScheme.primary),
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val nextA = posMs
                                        abPointA = nextA
                                        val curB = abPointB
                                        if (curB != null && curB <= nextA) abPointB = null
                                    },
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                ) {
                                    Text(
                                        text = abPointA?.let { "A: ${formatDuration(it)}" } ?: appString(R.string.ab_loop_set_a),
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        if (abPointA == null) {
                                            abPointA = 0L
                                        }
                                        val aVal = abPointA ?: 0L
                                        abPointB = posMs.coerceAtLeast(aVal + 500L).coerceAtMost(durMs)
                                    },
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                ) {
                                    Text(
                                        text = abPointB?.let { "B: ${formatDuration(it)}" } ?: appString(R.string.ab_loop_set_b),
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                OutlinedButton(
                                    onClick = { abPointA = null; abPointB = null },
                                    enabled = abPointA != null || abPointB != null,
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                ) {
                                    Text(
                                        text = appString(R.string.ab_loop_clear),
                                        color = if (abPointA != null || abPointB != null) Color.White else Color.White.copy(alpha = 0.4f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }

                    // Linha equilibrada de ações principais: Velocidade, Editar e PiP
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { showSpeedDialog = true },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                        ) {
                            Text(
                                text = "${String.format(Locale.US, "%.2g", speed)}x",
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Button(
                            onClick = {
                                val savedPos = runCatching { exoPlayer.currentPosition.coerceAtLeast(0L) }.getOrDefault(posMs)
                                onSaveResume(savedPos)
                                runCatching { exoPlayer.pause() }
                                onOpenEditor(item.copy(durationMs = durMs, width = videoWidth, height = videoHeight))
                            },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                        ) {
                            Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = appString(R.string.btn_edit_video),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                val act = context.findActivity() ?: return@OutlinedButton
                                val (w, h) = PipAspectHelper.clampPipAspectRatio(videoWidth, videoHeight)
                                val params = android.app.PictureInPictureParams.Builder()
                                    .setAspectRatio(android.util.Rational(w, h))
                                    .build()
                                runCatching { act.enterPictureInPictureMode(params) }
                            },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                        ) {
                            Text(
                                text = appString(R.string.btn_pip),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSpeedDialog) {
        var speedInput by remember { mutableStateOf(String.format(Locale.US, "%.2f", speed)) }
        AlertDialog(
            onDismissRequest = { showSpeedDialog = false },
            title = { Text(appString(R.string.dialog_speed_title)) },
            text = {
                OutlinedTextField(
                    value = speedInput,
                    onValueChange = { speedInput = it },
                    label = { Text(appString(R.string.dialog_speed_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = (speedInput.replace(',', '.').toFloatOrNull() ?: speed).coerceIn(0.25f, 4.0f)
                        speed = parsed
                        onUpdateDefaultSpeed(parsed)
                        runCatching { exoPlayer.playbackParameters = PlaybackParameters(parsed) }
                        showSpeedDialog = false
                    },
                ) {
                    Text(appString(R.string.btn_apply))
                }
            },
            dismissButton = {
                TextButton(onClick = { showSpeedDialog = false }) {
                    Text(appString(DesignR.string.krillion_btn_cancel))
                }
            },
        )
    }
}

private fun formatDuration(ms: Long): String = KrillionFormatters.formatDurationMs(ms, includeHours = true)
