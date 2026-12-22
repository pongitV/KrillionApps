package com.krillion.video

import android.Manifest
import android.content.Context
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.net.Uri
import android.os.Build
import android.widget.VideoView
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
                actions = {
                    IconButton(onClick = { openSafVideo.launch(arrayOf("video/*")) }) {
                        Icon(Icons.Outlined.FolderOpen, contentDescription = appString(R.string.btn_open_saf))
                    }
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Outlined.Refresh, contentDescription = appString(R.string.cd_refresh))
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
                    onToggleFav = { repository.toggleFavorite(it.uriString) },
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
    onToggleFav: (VideoLibraryItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val appResources = LocalAppResources.current
    val activeFilter = remember(database.filters, selectedFilterId) { database.filters.firstOrNull { it.id == selectedFilterId } }
    val filtered = remember(videos, activeFilter, selectedFolder, searchQuery, database.favoriteUris, database.resumePositionsMs) {
        val q = searchQuery.trim().lowercase()
        videos.filter { item ->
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
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = KrillionTokens.ListPaddingWithFab,
                verticalArrangement = Arrangement.spacedBy(KrillionTokens.ItemSpacing),
            ) {
                items(items = filtered, key = { it.uriString }) { item ->
                    val isFav = item.uriString in database.favoriteUris
                    val resumeMs = database.resumePositionsMs[item.uriString] ?: 0L
                    Surface(
                        modifier = Modifier.fillMaxWidth().clickable { onPlayVideo(item) },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.PlayCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    val resTag = if (item.height > 0) "${item.width}x${item.height} • " else ""
                                    Text(
                                        text = "$resTag${formatDuration(item.durationMs)} • ${item.folderName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(onClick = { onToggleFav(item) }) {
                                    Icon(if (isFav) Icons.Outlined.Star else Icons.Outlined.StarBorder, contentDescription = null, tint = if (isFav) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            if (resumeMs > 1000L && item.durationMs > 0L) {
                                Spacer(modifier = Modifier.height(6.dp))
                                LinearProgressIndicator(
                                    progress = { (resumeMs.toFloat() / item.durationMs.toFloat()).coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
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

    var videoViewRef by remember { mutableStateOf<VideoView?>(null) }
    var mediaPlayerRef by remember { mutableStateOf<MediaPlayer?>(null) }
    var isPlaying by remember { mutableStateOf(true) }
    var isLocked by remember { mutableStateOf(false) }
    var showControls by remember { mutableStateOf(true) }
    var speed by remember { mutableFloatStateOf(initialSpeed) }
    var aspectMode by remember { mutableStateOf(VideoAspectMode.FIT) }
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

    LaunchedEffect(isPlaying, abPointA, abPointB) {
        while (true) {
            delay(300L)
            val vv = videoViewRef ?: continue
            val current = runCatching { vv.currentPosition.toLong() }.getOrDefault(posMs)
            posMs = current
            val total = runCatching { vv.duration.toLong() }.getOrDefault(0L)
            if (total > 0L) durMs = total
            val a = abPointA
            val b = abPointB
            if (a != null && b != null && b > a && current >= b) {
                vv.seekTo(a.toInt())
                posMs = a
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            onSaveResume(posMs)
        }
    }

    val activeCue = remember(subtitles, posMs, subDelayMs) {
        SubtitleParser.findActiveCue(subtitles, posMs, subDelayMs)
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            val aspectModifier = when (aspectMode) {
                VideoAspectMode.FIT -> Modifier.fillMaxSize()
                VideoAspectMode.FILL -> Modifier.fillMaxSize()
                VideoAspectMode.RATIO_16_9 -> Modifier.fillMaxWidth().aspectRatio(16f / 9f).align(Alignment.Center)
                VideoAspectMode.RATIO_4_3 -> Modifier.fillMaxWidth().aspectRatio(4f / 3f).align(Alignment.Center)
            }

            AndroidView(
                modifier = aspectModifier,
                factory = { ctx ->
                    VideoView(ctx).apply {
                        videoViewRef = this
                        setVideoURI(Uri.parse(item.uriString))
                        setOnPreparedListener { mp ->
                            mediaPlayerRef = mp
                            if (initialResumeMs > 1000L && initialResumeMs < mp.duration) {
                                mp.seekTo(initialResumeMs.toInt())
                            }
                            runCatching { mp.playbackParams = PlaybackParams().setSpeed(speed) }
                            start()
                            isPlaying = true
                        }
                        setOnCompletionListener { isPlaying = false }
                    }
                },
            )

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
                                val target = (posMs + deltaMs).coerceIn(0L, durMs)
                                videoViewRef?.seekTo(target.toInt())
                                posMs = target
                                hudText = appResources.getString(R.string.gesture_seek_hud, (deltaMs / 1000L).toInt())
                            },
                        )
                    }
                    .pointerInput(isLocked, durMs) {
                        detectDragGestures(
                            onDragStart = { dragSeekAccumulatorMs = 0L },
                            onDragEnd = {
                                if (!isLocked && abs(dragSeekAccumulatorMs) >= 1000L) {
                                    val target = (posMs + dragSeekAccumulatorMs).coerceIn(0L, durMs)
                                    videoViewRef?.seekTo(target.toInt())
                                    posMs = target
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
                        TextButton(onClick = { onSaveResume(posMs); onDismiss() }) {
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
                            onValueChange = { frac ->
                                val target = (frac * durMs).toLong()
                                videoViewRef?.seekTo(target.toInt())
                                posMs = target
                            },
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("${formatDuration(posMs)} / ${formatDuration(durMs)}", color = Color.White, style = MaterialTheme.typography.labelSmall)
                            IconButton(
                                onClick = {
                                    val vv = videoViewRef ?: return@IconButton
                                    if (vv.isPlaying) {
                                        vv.pause()
                                        isPlaying = false
                                    } else {
                                        vv.start()
                                        isPlaying = true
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
                                        runCatching { mediaPlayerRef?.playbackParams = PlaybackParams().setSpeed(nextSp) }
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
                                        val (w, h) = PipAspectHelper.clampPipAspectRatio(item.width, item.height)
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
}

private fun formatDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val h = totalSec / 3600L
    val m = (totalSec % 3600L) / 60L
    val s = totalSec % 60L
    return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s) else String.format(Locale.US, "%d:%02d", m, s)
}
