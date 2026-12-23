package com.krillion.video

import android.Manifest
import android.content.Context
import android.graphics.SurfaceTexture
import android.graphics.Bitmap
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Size
import android.view.Surface
import android.view.TextureView
import androidx.compose.foundation.Image
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import com.krillion.core.common.KrillionViewPrefsRepository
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
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.krillion.core.designsystem.R as DesignR
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.core.designsystem.components.KrillionActiveSearchChip
import com.krillion.core.designsystem.components.KrillionEditableFilterBar
import com.krillion.core.designsystem.components.KrillionEmptyState
import com.krillion.core.designsystem.components.KrillionFloatingSearchFab
import com.krillion.core.designsystem.components.KrillionPermissionCard
import com.krillion.core.designsystem.components.KrillionSearchDialog
import com.krillion.core.designsystem.components.KrillionSettingsScreen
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
                NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                    VideoTab.entries.forEach { tab ->
                        val selected = tab == selectedTab
                        val label = appString(tab.labelRes)
                        NavigationBarItem(
                            selected = selected,
                            onClick = { onSelectTab(tab) },
                            icon = { Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, contentDescription = label) },
                            label = { Text(label) },
                        )
                    }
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
                modifier = Modifier.padding(innerPadding),
                defaultAppConfig = KrillionDefaultAppConfig(
                    title = "Default Video Player",
                    subtitle = "Open video files with Krillion Video",
                ),
            )
        } else {
            val contentModifier = Modifier.fillMaxSize().padding(innerPadding)
            when (selectedTab) {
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

    playingUri?.let { uriStr ->
        val item = videos.firstOrNull { it.uriString == uriStr }
            ?: VideoLibraryItem(uriStr, Uri.parse(uriStr).lastPathSegment ?: "Video", "SAF", 0L, 0L, 0, 0, "video/*", 0L)
        FullscreenVideoPlayerDialog(
            item = item,
            initialResumeMs = database.resumePositionsMs[uriStr] ?: 0L,
            initialSpeed = database.defaultSpeed,
            initialSubScale = database.subtitleFontScale,
            onSaveResume = { posMs -> repository.saveResumePosition(uriStr, posMs) },
            onUpdateScale = repository::setSubtitleScale,
            onUpdateDefaultSpeed = repository::setDefaultSpeed,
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
                contentPadding = KrillionTokens.ListPaddingWithFab,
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
                contentPadding = KrillionTokens.ListPaddingWithFab,
                verticalArrangement = Arrangement.spacedBy(KrillionTokens.ItemSpacing),
            ) {
                items(items = filtered, key = { it.uriString }) { item ->
                    val resumeMs = database.resumePositionsMs[item.uriString] ?: 0L
                    VideoLibraryRowCard(item = item, resumeMs = resumeMs, onClick = { onPlayVideo(item) })
                }
            }
        }
        }
        KrillionFloatingSearchFab(
            hasActiveQuery = searchQuery.isNotBlank(),
            onClick = { showSearchDialog = true },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
        )
    }

    if (showSearchDialog) {
        KrillionSearchDialog(
            query = searchQuery,
            onQueryChange = onSearchQueryChange,
            placeholder = appResources.getString(R.string.hint_search_videos, videos.size),
            onDismiss = { showSearchDialog = false },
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
    LazyColumn(modifier = modifier, contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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

@Composable
private fun FullscreenVideoPlayerDialog(
    item: VideoLibraryItem,
    initialResumeMs: Long,
    initialSpeed: Float,
    initialSubScale: Float,
    onSaveResume: (Long) -> Unit,
    onUpdateScale: (Float) -> Unit,
    onUpdateDefaultSpeed: (Float) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val appResources = LocalAppResources.current
    val scope = rememberCoroutineScope()
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }

    var mediaPlayerRef by remember { mutableStateOf<MediaPlayer?>(null) }
    var activeSurface by remember { mutableStateOf<Surface?>(null) }
    var isPrepared by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var isLocked by remember { mutableStateOf(false) }
    var showControls by remember { mutableStateOf(true) }
    var speed by remember { mutableFloatStateOf(initialSpeed) }
    var aspectMode by remember { mutableStateOf(VideoAspectMode.FIT) }
    var videoWidth by remember { mutableIntStateOf(item.width) }
    var videoHeight by remember { mutableIntStateOf(item.height) }
    var brightnessDim by remember { mutableFloatStateOf(0f) }
    var hudText by remember { mutableStateOf<String?>(null) }

    var posMs by remember { mutableLongStateOf(initialResumeMs) }
    var durMs by remember { mutableLongStateOf(item.durationMs.coerceAtLeast(1L)) }
    var abPointA by remember { mutableStateOf<Long?>(null) }
    var abPointB by remember { mutableStateOf<Long?>(null) }

    var subtitles by remember { mutableStateOf<List<SubtitleCue>>(emptyList()) }
    var subDelayMs by remember { mutableLongStateOf(0L) }
    var subScale by remember { mutableFloatStateOf(initialSubScale) }
    var subMenuOpen by remember { mutableStateOf(false) }

    fun safeSeekTo(targetMs: Long) {
        val mp = mediaPlayerRef ?: return
        if (!isPrepared) return
        val clamped = targetMs.coerceIn(0L, durMs)
        runCatching { mp.seekTo(clamped.toInt()) }
        posMs = clamped
    }

    fun releasePlayer() {
        runCatching { mediaPlayerRef?.stop() }
        runCatching { mediaPlayerRef?.release() }
        mediaPlayerRef = null
        runCatching { activeSurface?.release() }
        activeSurface = null
        isPrepared = false
        isPlaying = false
    }

    val loadSubLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val raw = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                }.getOrNull()
            }
            if (!raw.isNullOrBlank()) {
                subtitles = SubtitleParser.parse(raw)
            }
        }
    }

    LaunchedEffect(isPrepared, abPointA, abPointB) {
        while (isPrepared) {
            delay(300L)
            val mp = mediaPlayerRef ?: continue
            val current = runCatching { mp.currentPosition.toLong() }.getOrDefault(posMs)
            posMs = current
            val total = runCatching { mp.duration.toLong() }.getOrDefault(0L)
            if (total > 0L) durMs = total
            val a = abPointA
            val b = abPointB
            if (a != null && b != null && b > a && current >= b) {
                safeSeekTo(a)
            }
        }
    }

    DisposableEffect(item.uriString) {
        onDispose {
            onSaveResume(posMs)
            releasePlayer()
        }
    }

    BackHandler {
        onSaveResume(posMs)
        releasePlayer()
        onDismiss()
    }

    val activeCue = remember(subtitles, posMs, subDelayMs) {
        SubtitleParser.findActiveCue(subtitles, posMs, subDelayMs)
    }

    val computedRatio = if (videoWidth > 0 && videoHeight > 0) {
        (videoWidth.toFloat() / videoHeight.toFloat()).coerceIn(0.4f, 3.0f)
    } else {
        16f / 9f
    }

    // Sobreposição em janela cheia (evita crash de Surface/Dialog do VideoView em diversos aparelhos)
    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        val aspectModifier = when (aspectMode) {
            VideoAspectMode.FIT -> Modifier.fillMaxWidth().aspectRatio(computedRatio).align(Alignment.Center)
            VideoAspectMode.FILL -> Modifier.fillMaxSize()
            VideoAspectMode.RATIO_16_9 -> Modifier.fillMaxWidth().aspectRatio(16f / 9f).align(Alignment.Center)
            VideoAspectMode.RATIO_4_3 -> Modifier.fillMaxWidth().aspectRatio(4f / 3f).align(Alignment.Center)
        }

        AndroidView(
            modifier = aspectModifier,
            factory = { ctx ->
                TextureView(ctx).apply {
                    surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                        override fun onSurfaceTextureAvailable(st: SurfaceTexture, width: Int, height: Int) {
                            releasePlayer()
                            errorMessage = null
                            val surf = Surface(st)
                            activeSurface = surf
                            val mp = MediaPlayer()
                            mediaPlayerRef = mp
                            runCatching {
                                mp.setSurface(surf)
                                mp.setDataSource(ctx, Uri.parse(item.uriString))
                                mp.setOnVideoSizeChangedListener { _, w, h ->
                                    if (w > 0 && h > 0) {
                                        videoWidth = w
                                        videoHeight = h
                                    }
                                }
                                mp.setOnErrorListener { _, what, extra ->
                                    isPrepared = false
                                    isPlaying = false
                                    errorMessage = "Playback error ($what/$extra)"
                                    true
                                }
                                mp.setOnPreparedListener { prepared ->
                                    isPrepared = true
                                    val total = runCatching { prepared.duration.toLong() }.getOrDefault(0L)
                                    if (total > 0L) durMs = total
                                    if (initialResumeMs > 1000L && initialResumeMs < total) {
                                        runCatching { prepared.seekTo(initialResumeMs.toInt()) }
                                    }
                                    runCatching { prepared.start() }
                                    isPlaying = runCatching { prepared.isPlaying }.getOrDefault(true)
                                    if (speed != 1.0f) {
                                        runCatching { prepared.playbackParams = PlaybackParams().setSpeed(speed) }
                                    }
                                }
                                mp.setOnCompletionListener { isPlaying = false }
                                mp.prepareAsync()
                            }.onFailure { err ->
                                isPrepared = false
                                isPlaying = false
                                errorMessage = err.localizedMessage ?: "Unable to open video"
                                releasePlayer()
                            }
                        }

                        override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, width: Int, height: Int) = Unit

                        override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                            releasePlayer()
                            return true
                        }

                        override fun onSurfaceTextureUpdated(st: SurfaceTexture) = Unit
                    }
                }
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
                    OutlinedButton(onClick = { releasePlayer(); onDismiss() }) {
                        Text(appString(DesignR.string.krillion_btn_close), color = Color.White)
                    }
                }
            }
        }

        // Sobreposição de brilho por software (gesto esquerdo) e camada de gestos
        var dragSeekAccumulatorMs by remember { mutableLongStateOf(0L) }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = brightnessDim))
                .pointerInput(isLocked) {
                    detectTapGestures(
                        onTap = { showControls = !showControls },
                        onDoubleTap = { offset ->
                            if (isLocked) return@detectTapGestures
                            val deltaMs = if (offset.x < size.width / 2f) -10_000L else 10_000L
                            safeSeekTo(posMs + deltaMs)
                            hudText = appResources.getString(R.string.gesture_seek_hud, (deltaMs / 1000L).toInt())
                        },
                    )
                }
                .pointerInput(isLocked, durMs) {
                    detectDragGestures(
                        onDragStart = { dragSeekAccumulatorMs = 0L },
                        onDragEnd = {
                            if (!isLocked && abs(dragSeekAccumulatorMs) >= 1000L) {
                                safeSeekTo(posMs + dragSeekAccumulatorMs)
                            }
                            dragSeekAccumulatorMs = 0L
                            hudText = null
                        },
                        onDragCancel = { hudText = null },
                    ) { change, dragAmount ->
                        if (isLocked) return@detectDragGestures
                        change.consume()
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        val h = size.height.toFloat().coerceAtLeast(1f)
                        if (abs(dragAmount.x) > abs(dragAmount.y)) {
                            dragSeekAccumulatorMs += ((dragAmount.x / w) * 60_000f).toLong()
                            hudText = appResources.getString(R.string.gesture_seek_hud, (dragSeekAccumulatorMs / 1000L).toInt())
                        } else if (change.position.x < w * 0.5f) {
                            brightnessDim = (brightnessDim + (dragAmount.y / h)).coerceIn(0f, 0.8f)
                            val pct = ((1f - (brightnessDim / 0.8f)) * 100f).toInt()
                            hudText = appResources.getString(R.string.gesture_dim_hud, pct)
                        } else if (abs(dragAmount.y) > 14f) {
                            val dir = if (dragAmount.y < 0f) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER
                            audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, dir, 0)
                            val cur = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                            val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                            hudText = appResources.getString(R.string.gesture_vol_hud, (cur * 100) / max)
                        }
                    }
                },
        )

        // HUD central dos gestos
        hudText?.let { hud ->
            Surface(
                modifier = Modifier.align(Alignment.Center),
                shape = RoundedCornerShape(14.dp),
                color = Color.Black.copy(alpha = 0.72f),
            ) {
                Text(hud, color = Color.White, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp))
            }
        }

        // Sobreposição de legendas sincronizadas
        activeCue?.let { cue ->
            Surface(
                modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = 24.dp, vertical = if (showControls) 168.dp else 32.dp),
                shape = RoundedCornerShape(8.dp),
                color = Color.Black.copy(alpha = 0.68f),
            ) {
                Text(
                    text = cue.text,
                    color = Color.White,
                    fontSize = (16f * subScale).sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }

        if (showControls) {
            Row(
                modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().background(Color.Black.copy(alpha = 0.55f)).padding(12.dp),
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
                    IconButton(onClick = { loadSubLauncher.launch(arrayOf("text/*", "application/x-subrip", "*/*")) }) {
                        Icon(Icons.Outlined.Subtitles, contentDescription = appString(R.string.btn_load_sub), tint = Color.White)
                    }
                    TextButton(onClick = { onSaveResume(posMs); releasePlayer(); onDismiss() }) {
                        Text(appString(DesignR.string.krillion_btn_close), color = Color.White)
                    }
                }
            }

            if (!isLocked) {
                Column(
                    modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Color.Black.copy(alpha = 0.68f)).padding(12.dp),
                ) {
                    Slider(
                        value = (posMs.toFloat() / durMs.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f),
                        onValueChange = { frac -> safeSeekTo((frac * durMs).toLong()) },
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("${formatDuration(posMs)} / ${formatDuration(durMs)}", color = Color.White, style = MaterialTheme.typography.labelSmall)
                        IconButton(
                            onClick = {
                                val mp = mediaPlayerRef ?: return@IconButton
                                if (!isPrepared) return@IconButton
                                runCatching {
                                    if (mp.isPlaying) {
                                        mp.pause()
                                        isPlaying = false
                                    } else {
                                        mp.start()
                                        isPlaying = true
                                    }
                                }
                            },
                        ) {
                            Icon(if (isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow, contentDescription = null, tint = Color.White)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            FilterChip(
                                selected = false,
                                onClick = {
                                    val nextSp = when {
                                        speed < 1.0f -> 1.0f
                                        speed < 1.25f -> 1.25f
                                        speed < 1.5f -> 1.5f
                                        speed < 2.0f -> 2.0f
                                        else -> 0.5f
                                    }
                                    speed = nextSp
                                    onUpdateDefaultSpeed(nextSp)
                                    if (isPrepared) {
                                        runCatching { mediaPlayerRef?.playbackParams = PlaybackParams().setSpeed(nextSp) }
                                    }
                                },
                                label = { Text("${speed}x") },
                            )
                            FilterChip(
                                selected = abPointA != null && abPointB != null,
                                onClick = {
                                    when {
                                        abPointA == null -> abPointA = posMs
                                        abPointB == null -> abPointB = posMs.coerceAtLeast((abPointA ?: 0L) + 1000L)
                                        else -> { abPointA = null; abPointB = null }
                                    }
                                },
                                label = { Text(if (abPointA == null) "A" else if (abPointB == null) "B" else "A-B") },
                            )
                            FilterChip(
                                selected = false,
                                onClick = {
                                    val vals = VideoAspectMode.entries
                                    aspectMode = vals[(vals.indexOf(aspectMode) + 1) % vals.size]
                                },
                                label = { Text(aspectMode.name.take(4)) },
                            )
                            FilterChip(
                                selected = subMenuOpen,
                                onClick = { subMenuOpen = !subMenuOpen },
                                label = { Text("Sub") },
                            )
                            FilterChip(
                                selected = false,
                                onClick = {
                                    val act = context as? android.app.Activity ?: return@FilterChip
                                    val (w, h) = PipAspectHelper.clampPipAspectRatio(videoWidth, videoHeight)
                                    val params = android.app.PictureInPictureParams.Builder()
                                        .setAspectRatio(android.util.Rational(w, h))
                                        .build()
                                    runCatching { act.enterPictureInPictureMode(params) }
                                },
                                label = { Text("PiP") },
                            )
                        }
                    }
                    if (subMenuOpen) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(appResources.getString(R.string.sub_delay_label, subDelayMs.toInt()), color = Color.White, style = MaterialTheme.typography.labelSmall)
                            TextButton(onClick = { subDelayMs = (subDelayMs - 100L) }) { Text("-100", color = Color.White) }
                            TextButton(onClick = { subDelayMs = 0L }) { Text("0", color = Color.White) }
                            TextButton(onClick = { subDelayMs = (subDelayMs + 100L) }) { Text("+100", color = Color.White) }
                            TextButton(onClick = { subScale = (subScale + 0.15f).let { if (it > 1.6f) 0.85f else it }; onUpdateScale(subScale) }) {
                                Text(String.format(Locale.US, "%.1fx", subScale), color = Color.White)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val h = totalSec / 3600L
    val m = (totalSec % 3600L) / 60L
    val s = totalSec % 60L
    return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s) else String.format(Locale.US, "%d:%02d", m, s)
}
