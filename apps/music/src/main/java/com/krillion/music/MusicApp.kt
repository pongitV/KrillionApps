package com.krillion.music

import com.krillion.music.ui.*
import android.Manifest
import android.graphics.Bitmap
import android.os.Build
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
import androidx.compose.foundation.layout.consumeWindowInsets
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Album
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Equalizer
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.RepeatOne
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.krillion.core.common.KrillionViewPrefsRepository
import com.krillion.core.common.KrillionFormatters
import com.krillion.core.designsystem.R as DesignR
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.core.designsystem.components.KrillionGlideNavigationBar
import com.krillion.core.designsystem.components.LocalKrillionDockBottomPadding
import com.krillion.core.designsystem.components.krillionListPaddingWithDock
import com.krillion.core.designsystem.components.withoutBottom
import com.krillion.core.designsystem.components.KrillionTabTransition
import com.krillion.core.designsystem.components.KrillionAdaptiveNavigationLayout
import com.krillion.core.designsystem.components.KrillionNavItem
import com.krillion.core.designsystem.components.KrillionSwitch
import androidx.compose.ui.graphics.TransformOrigin
import com.krillion.core.designsystem.components.KrillionSkeletonBox
import com.krillion.core.designsystem.components.KrillionOriginMenu
import com.krillion.core.designsystem.components.KrillionExpandableSearchFab
import com.krillion.core.designsystem.components.KrillionActionInputBar
import com.krillion.core.designsystem.components.KrillionActiveSearchChip
import com.krillion.core.designsystem.components.KrillionBackupSection
import com.krillion.core.designsystem.components.KrillionDefaultAppConfig
import com.krillion.core.designsystem.components.KrillionDirectNumberInput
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
import com.krillion.core.designsystem.components.KrillionSortOption
import com.krillion.core.designsystem.components.KrillionTokens
import com.krillion.core.designsystem.components.KrillionTopAppBar
import com.krillion.core.designsystem.components.KrillionValueStepper
import com.krillion.core.designsystem.components.krillionPressScale
import com.krillion.core.designsystem.locale.LocalAppResources
import com.krillion.core.designsystem.locale.appString
import com.krillion.music.data.AlbumArtLoader
import com.krillion.music.data.AudioPipelineInfo
import com.krillion.music.data.AudioTagWriter
import com.krillion.music.data.MusicLibraryLoader
import com.krillion.music.data.MusicRepository
import com.krillion.music.data.MusicBrainzMatch
import com.krillion.music.data.OnlineMetadataClient
import com.krillion.music.data.SubsonicClient
import com.krillion.music.dsp.AutoEqParser
import com.krillion.music.dsp.FirConvolver
import com.krillion.music.dsp.ReplayGainScanner
import com.krillion.music.model.AudioTrackItem
import com.krillion.music.model.EqPresetId
import com.krillion.music.model.LibraryBrowseMode
import com.krillion.music.model.LrcParser
import com.krillion.music.model.MusicDatabase
import com.krillion.music.model.MusicFilterEngine
import com.krillion.music.model.MusicFolderFilter
import com.krillion.music.model.PlaylistCodec
import com.krillion.music.model.RepeatMode
import com.krillion.music.model.ReplayGainMode
import com.krillion.music.model.SmartPlaylistEngine
import com.krillion.music.model.SmartPlaylistKind
import com.krillion.music.model.TrackMetadataResolver
import com.krillion.music.model.TrackTagOverride
import com.krillion.music.nativeaudio.KrillionNativeAudio
import com.krillion.music.nativeaudio.UsbAudioDriver
import com.krillion.music.ui.OceanShrimpSpectrogram
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

enum class MusicTab(
    @param:StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    LIBRARY(R.string.tab_library, Icons.Rounded.LibraryMusic, Icons.Outlined.LibraryMusic),
    NOW_PLAYING(R.string.tab_now_playing, Icons.Rounded.PlayCircle, Icons.Outlined.PlayArrow),
    TAGGING(R.string.tab_tagging, Icons.Rounded.Edit, Icons.Outlined.Edit),
    DSP(R.string.tab_dsp, Icons.Rounded.Equalizer, Icons.Outlined.Equalizer),
}

/**
 * Interface principal do Krillion Music com navegação por Álbuns/Artistas/Pastas/Playlists,
 * editor de tags, capas, importador .m3u8/CSV Spotify, A-B loop, letras .lrc e DSP Hi-Res Float32.
 */
@Composable
fun MusicApp(
    appState: KrillionAppState,
    database: MusicDatabase,
    tracks: List<AudioTrackItem>,
    allDiscoveredTracks: List<AudioTrackItem> = tracks,
    hasAudioPermission: Boolean,
    onPermissionResult: (Boolean) -> Unit,
    onAddSafTrack: (AudioTrackItem) -> Unit,
    onMergeLanTracks: (List<AudioTrackItem>) -> Unit = {},
    selectedTab: MusicTab,
    onSelectTab: (MusicTab) -> Unit,
    selectedFilterId: String?,
    onSelectFilter: (String?) -> Unit,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    showSettingsScreen: Boolean,
    onShowSettingsScreen: (Boolean) -> Unit,
    currentTrackUri: String?,
    pipelineInfo: AudioPipelineInfo?,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    playbackSpeed: Float,
    abPointAMs: Long?,
    abPointBMs: Long?,
    sleepDeadlineMs: Long?,
    onPlayTrack: (AudioTrackItem) -> Unit,
    onPlayTrackList: (List<String>, String?) -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSetSpeed: (Float) -> Unit,
    onSetAbRange: (Long?, Long?) -> Unit,
    onSetSleepMinutes: (Int) -> Unit,
    onStepQueue: (Int) -> Unit,
    onRefresh: () -> Unit,
    repository: MusicRepository,
    viewPrefsRepo: KrillionViewPrefsRepository,
) {
    val context = LocalContext.current
    val appResources = LocalAppResources.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val initialViewPrefs = remember { viewPrefsRepo.load() }
    var gridSort by remember {
        mutableStateOf(
            KrillionGridSortConfig(
                isGrid = initialViewPrefs.isGrid,
                columns = initialViewPrefs.gridColumns,
                sortFieldId = initialViewPrefs.sortField.ifBlank { "title" },
                sortAscending = initialViewPrefs.sortAscending,
            ),
        )
    }
    var showGridSortDialog by remember { mutableStateOf(false) }

    var pendingExportPlaylistId by remember { mutableStateOf<String?>(null) }
    var selectedTagTrackUri by remember { mutableStateOf<String?>(null) }
    var playlistPickerTrack by remember { mutableStateOf<AudioTrackItem?>(null) }
    var fetchingLyricsUri by remember { mutableStateOf<String?>(null) }
    val attemptedAutoLyrics = remember { mutableStateMapOf<String, Boolean>() }

    fun showMessage(msg: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    fun fetchLyricsForTrack(targetTrack: AudioTrackItem, silent: Boolean) {
        if (fetchingLyricsUri == targetTrack.uriString) return
        fetchingLyricsUri = targetTrack.uriString
        scope.launch {
            if (!silent) showMessage(appResources.getString(R.string.msg_lyrics_searching))
            val res = OnlineMetadataClient.fetchLyricsFromLrcLib(
                title = targetTrack.title,
                artist = targetTrack.artist,
                album = targetTrack.album,
                durationMs = targetTrack.durationMs,
            )
            val found = res?.syncedLyrics ?: res?.plainLyrics
            if (!found.isNullOrBlank()) {
                repository.setLyrics(targetTrack.uriString, found)
                if (!silent) {
                    showMessage(
                        appResources.getString(
                            if (res?.syncedLyrics != null) R.string.msg_lyrics_synced_saved else R.string.msg_lyrics_plain_saved,
                        ),
                    )
                }
            } else if (!silent) {
                showMessage(appResources.getString(R.string.msg_lyrics_not_found))
            }
            if (fetchingLyricsUri == targetTrack.uriString) {
                fetchingLyricsUri = null
            }
        }
    }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted -> onPermissionResult(granted) }

    val openSafLrc = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        val activeUri = currentTrackUri ?: return@rememberLauncherForActivityResult
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val raw = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                }.getOrNull()
            }
            if (!raw.isNullOrBlank()) repository.setLyrics(activeUri, raw)
        }
    }

    val exportBackup = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val ok = runCatching {
            context.contentResolver.openOutputStream(uri)?.use {
                it.write(repository.exportJson().toByteArray(Charsets.UTF_8))
            } ?: error("Stream")
        }.isSuccess
        showMessage(appResources.getString(if (ok) R.string.msg_backup_saved else R.string.msg_backup_invalid))
    }

    val importBackup = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val raw = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                }.getOrNull()
            }
            val ok = raw != null && repository.importJson(raw)
            showMessage(appResources.getString(if (ok) R.string.msg_backup_restored else R.string.msg_backup_invalid))
        }
    }

    val exportM3u8 = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("audio/x-mpegurl"),
    ) { uri ->
        val plId = pendingExportPlaylistId
        pendingExportPlaylistId = null
        if (uri == null || plId == null) return@rememberLauncherForActivityResult
        val pl = database.playlists.firstOrNull { it.id == plId } ?: return@rememberLauncherForActivityResult
        val plTracks = pl.trackUris.mapNotNull { u -> tracks.firstOrNull { it.uriString == u } }
        val ok = runCatching {
            val content = PlaylistCodec.exportM3u8(pl.name, plTracks)
            context.contentResolver.openOutputStream(uri)?.use {
                it.write(content.toByteArray(Charsets.UTF_8))
            } ?: error("Stream")
        }.isSuccess
        showMessage(appResources.getString(if (ok) R.string.msg_playlist_exported else R.string.msg_backup_invalid))
    }

    val importM3u8 = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val raw = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                }.getOrNull()
            } ?: return@launch
            val matched = PlaylistCodec.parseM3u8(raw, tracks)
            val name = raw.lineSequence()
                .firstOrNull { it.startsWith("#PLAYLIST:", ignoreCase = true) }
                ?.substringAfter(':', "")
                ?.trim()
                ?.ifBlank { "Imported M3U8" }
                ?: "Imported M3U8"
            repository.createPlaylist(name, matched)
            showMessage(appResources.getString(R.string.msg_playlist_imported, matched.size))
        }
    }

    val importSpotifyCsv = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val raw = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                }.getOrNull()
            } ?: return@launch
            val res = PlaylistCodec.importSpotifyCsv(raw, tracks)
            if (res.matchedUris.isNotEmpty()) {
                repository.createPlaylist("Spotify Import", res.matchedUris)
            }
            showMessage(appResources.getString(R.string.msg_spotify_imported, res.matchedCount, res.totalRows))
        }
    }

    val importAutoEq = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val raw = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                }.getOrNull()
            } ?: return@launch
            val profile = AutoEqParser.parse(raw, profileName = "AutoEQ")
            if (profile != null) {
                repository.applyAutoEqProfile(profile)
                showMessage(appResources.getString(R.string.msg_autoeq_loaded, profile.bands.size))
            } else {
                showMessage(appResources.getString(R.string.msg_autoeq_invalid))
            }
        }
    }

    val importIrWav = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val bytes = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                }.getOrNull()
            }
            val taps = bytes?.let { FirConvolver.parseWavImpulse(it, maxTaps = 128) }
            if (taps != null) {
                val label = uri.lastPathSegment?.substringAfterLast('/') ?: "IR.wav"
                repository.setIrProfile(label, taps.toList())
                showMessage(appResources.getString(R.string.msg_ir_loaded, taps.size))
            } else {
                showMessage(appResources.getString(R.string.msg_ir_invalid))
            }
        }
    }

    val currentTrack = remember(tracks, currentTrackUri) {
        tracks.firstOrNull { it.uriString == currentTrackUri }
    }

    BackHandler(enabled = showSettingsScreen) { onShowSettingsScreen(false) }
    com.krillion.core.designsystem.components.KrillionTabBackStackHandler(
        currentTab = selectedTab,
        onNavigateToTab = onSelectTab,
        enabled = !showSettingsScreen,
    )

    val navItems = MusicTab.entries.map { tab ->
        val label = appString(tab.labelRes)
        KrillionNavItem(label = label, icon = tab.unselectedIcon, selectedIcon = tab.selectedIcon, contentDescription = label)
    }

    KrillionAdaptiveNavigationLayout(
        items = navItems,
        selectedIndex = selectedTab.ordinal,
        onSelect = { idx -> onSelectTab(MusicTab.entries[idx]) },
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
                onOpenGridSort = if (selectedTab == MusicTab.LIBRARY) {
                    { showGridSortDialog = true }
                } else {
                    null
                },
                actions = {
                    IconButton(onClick = onRefresh, modifier = Modifier.size(44.dp)) {
                        Icon(Icons.Outlined.Refresh, contentDescription = appString(R.string.cd_refresh), modifier = Modifier.size(22.dp))
                    }
                },
            )
        },
        bottomBar = {
            if (!isExpandedWidth && !showSettingsScreen) {
                KrillionGlideNavigationBar(
                    items = navItems,
                    selectedIndex = selectedTab.ordinal,
                    onSelect = { idx -> onSelectTab(MusicTab.entries[idx]) },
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
                    title = appString(R.string.default_app_music_title),
                    subtitle = appString(R.string.default_app_music_sub),
                ),
                extraSections = {
                    KrillionBackupSection(
                        onExportClick = { exportBackup.launch("krillion-music-backup.json") },
                        onImportClick = { importBackup.launch(arrayOf("application/json", "*/*")) },
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        // Grupo 0: Pastas da Biblioteca
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            val discoveredFolders = remember(allDiscoveredTracks) {
                                MusicFolderFilter.discoveredFoldersWithCounts(allDiscoveredTracks)
                            }
                            val allFolderPaths = remember(discoveredFolders) {
                                discoveredFolders.map { it.first }
                            }
                            val includedFolders = remember(allFolderPaths, database.includedFolderPaths, database.folderFilterCustomized) {
                                MusicFolderFilter.effectiveIncludedFolders(allFolderPaths, database)
                            }
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = appString(R.string.section_settings_folders),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = appString(R.string.pref_folders_sub),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (discoveredFolders.isEmpty()) {
                                    Text(
                                        text = appString(R.string.pref_folders_empty),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                } else {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        OutlinedButton(
                                            onClick = { repository.setFolderSelection(allFolderPaths, customized = true) },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        ) {
                                            Text(appString(R.string.btn_folders_select_all), style = MaterialTheme.typography.labelSmall)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                val onlyMusic = allFolderPaths.filter { MusicFolderFilter.isMusicFolderPath(it) }
                                                repository.setFolderSelection(onlyMusic, customized = true)
                                            },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        ) {
                                            Text(appString(R.string.btn_folders_music_only), style = MaterialTheme.typography.labelSmall)
                                        }
                                        OutlinedButton(
                                            onClick = repository::resetFolderFilterToDefault,
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        ) {
                                            Text(appString(R.string.btn_folders_reset_default), style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                    discoveredFolders.forEach { (folderPath, count) ->
                                        val isIncluded = folderPath in includedFolders
                                        val excludedByDefault = MusicFolderFilter.isExcludedByDefault(folderPath)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { repository.toggleIncludedFolder(folderPath, allFolderPaths) }
                                                .padding(vertical = 4.dp, horizontal = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Checkbox(
                                                checked = isIncluded,
                                                onCheckedChange = { repository.toggleIncludedFolder(folderPath, allFolderPaths) },
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = folderPath,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Medium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = if (excludedByDefault) {
                                                        "${appResources.getString(R.string.queue_tracks_count, count)} • ${appString(R.string.pref_folders_voice_hint)}"
                                                    } else {
                                                        appResources.getString(R.string.queue_tracks_count, count)
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Grupo 1: Reprodução e Letras
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = appString(R.string.section_settings_playback),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                SwitchSettingRow(
                                    title = appString(R.string.pref_auto_lyrics_title),
                                    subtitle = appString(R.string.pref_auto_lyrics_sub),
                                    checked = database.autoFetchLyricsOnline,
                                    onCheckedChange = repository::setAutoFetchLyricsOnline,
                                )
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                OutlinedButton(
                                    onClick = { openSafLrc.launch(arrayOf("text/*", "*/*")) },
                                    enabled = currentTrack != null,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(appString(R.string.btn_import_lrc))
                                }
                            }
                        }

                        // Grupo 2: Playlists e Perfis DSP
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = appString(R.string.section_settings_profiles),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                OutlinedButton(
                                    onClick = { importM3u8.launch(arrayOf("audio/x-mpegurl", "text/*", "*/*")) },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(appString(R.string.btn_import_m3u8))
                                }
                                if (database.playlists.isNotEmpty()) {
                                    var selectedExportPlaylistId by remember(database.playlists) {
                                        mutableStateOf(database.playlists.first().id)
                                    }
                                    val selectedExportPlaylist = database.playlists.firstOrNull { it.id == selectedExportPlaylistId }
                                        ?: database.playlists.first()
                                    KrillionDropdownSelector(
                                        items = database.playlists,
                                        selectedItem = selectedExportPlaylist,
                                        itemLabel = { it.name },
                                        onSelect = { selectedExportPlaylistId = it.id },
                                        fillWidth = true,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    OutlinedButton(
                                        onClick = {
                                            pendingExportPlaylistId = selectedExportPlaylist.id
                                            exportM3u8.launch("${selectedExportPlaylist.name.replace(Regex("[^a-zA-Z0-9_-]"), "_")}.m3u8")
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(appString(R.string.btn_export_m3u8))
                                    }
                                }
                                OutlinedButton(
                                    onClick = { importSpotifyCsv.launch(arrayOf("text/csv", "text/comma-separated-values", "text/*", "*/*")) },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(appString(R.string.btn_import_spotify))
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                OutlinedButton(
                                    onClick = { importAutoEq.launch(arrayOf("text/plain", "text/*", "*/*")) },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(appString(R.string.btn_import_autoeq))
                                }
                                if (database.parametricBands.isNotEmpty()) {
                                    TextButton(
                                        onClick = repository::clearAutoEqProfile,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(appString(R.string.btn_clear_autoeq))
                                    }
                                }
                                OutlinedButton(
                                    onClick = { importIrWav.launch(arrayOf("audio/wav", "audio/*", "*/*")) },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(appString(R.string.btn_import_ir))
                                }
                                if (database.irTaps.isNotEmpty()) {
                                    TextButton(
                                        onClick = repository::clearIrProfile,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(appString(R.string.btn_clear_ir))
                                    }
                                }
                            }
                        }

                        // Grupo 3: Subsonic / Navidrome (LAN)
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = appString(R.string.section_subsonic),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                var sUrl by remember(database.subsonicUrl) { mutableStateOf(database.subsonicUrl) }
                                var sUser by remember(database.subsonicUser) { mutableStateOf(database.subsonicUser) }
                                var sPass by remember(database.subsonicPass) { mutableStateOf(database.subsonicPass) }
                                var syncingLan by remember { mutableStateOf(false) }
                                OutlinedTextField(
                                    value = sUrl,
                                    onValueChange = { sUrl = it },
                                    label = { Text(appString(R.string.hint_subsonic_url)) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = sUser,
                                        onValueChange = { sUser = it },
                                        label = { Text(appString(R.string.hint_subsonic_user)) },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                    )
                                    OutlinedTextField(
                                        value = sPass,
                                        onValueChange = { sPass = it },
                                        label = { Text(appString(R.string.hint_subsonic_pass)) },
                                        visualTransformation = PasswordVisualTransformation(),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                OutlinedButton(
                                    enabled = !syncingLan && sUrl.isNotBlank() && sUser.isNotBlank(),
                                    onClick = {
                                        repository.setSubsonicConfig(sUrl, sUser, sPass)
                                        syncingLan = true
                                        scope.launch {
                                            val res = SubsonicClient.fetchLanLibrary(sUrl, sUser, sPass)
                                            syncingLan = false
                                            res.onSuccess { list ->
                                                onMergeLanTracks(list)
                                                showMessage(appResources.getString(R.string.msg_subsonic_synced, list.size))
                                            }.onFailure {
                                                showMessage(appResources.getString(R.string.msg_subsonic_failed))
                                            }
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(appString(R.string.btn_sync_subsonic))
                                }
                            }
                        }
                    }
                },
            )
        } else {
            androidx.compose.runtime.CompositionLocalProvider(
                LocalKrillionDockBottomPadding provides innerPadding.calculateBottomPadding(),
            ) {
            val contentModifier = Modifier.fillMaxSize().padding(innerPadding.withoutBottom())
            when (activeTab) {
                MusicTab.LIBRARY -> LibraryScreen(
                    database = database,
                    tracks = tracks,
                    hasPermission = hasAudioPermission,
                    onRequestPermission = {
                        val perm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            Manifest.permission.READ_MEDIA_AUDIO
                        } else {
                            Manifest.permission.READ_EXTERNAL_STORAGE
                        }
                        permLauncher.launch(perm)
                    },
                    selectedFilterId = selectedFilterId,
                    onSelectFilter = onSelectFilter,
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
                    onPlayTrack = { t ->
                        onPlayTrack(t)
                        onSelectTab(MusicTab.NOW_PLAYING)
                    },
                    onPlayTrackList = onPlayTrackList,
                    onToggleFav = { repository.toggleFavorite(it.uriString) },
                    onPickPlaylist = { playlistPickerTrack = it },
                    onEditTags = { trk ->
                        selectedTagTrackUri = trk.uriString
                        onSelectTab(MusicTab.TAGGING)
                    },
                    onCreatePlaylist = { name -> repository.createPlaylist(name) },
                    onDeletePlaylist = repository::deletePlaylist,
                    onMovePlaylistTrack = repository::moveTrackInPlaylist,
                    onRemovePlaylistTrack = repository::removeTrackFromPlaylist,
                    gridSort = gridSort,
                    modifier = contentModifier,
                )

                MusicTab.NOW_PLAYING -> NowPlayingScreen(
                    track = currentTrack,
                    pipelineInfo = pipelineInfo,
                    database = database,
                    isPlaying = isPlaying,
                    positionMs = positionMs,
                    durationMs = durationMs,
                    playbackSpeed = playbackSpeed,
                    abPointAMs = abPointAMs,
                    abPointBMs = abPointBMs,
                    sleepDeadlineMs = sleepDeadlineMs,
                    onTogglePlayPause = onTogglePlayPause,
                    onToggleShuffle = repository::toggleShuffle,
                    onCycleRepeat = repository::cycleRepeatMode,
                    onSeekTo = onSeekTo,
                    onSetSpeed = onSetSpeed,
                    onSetAbRange = onSetAbRange,
                    onSetSleepMinutes = onSetSleepMinutes,
                    onStepQueue = onStepQueue,
                    onSaveBookmark = { uri ->
                        repository.savePosition(uri, positionMs)
                        showMessage(appResources.getString(R.string.msg_bookmark_saved))
                    },
                    isFetchingLyrics = currentTrack != null && fetchingLyricsUri == currentTrack.uriString,
                    onAutoFetchLyrics = { targetTrack ->
                        if (attemptedAutoLyrics[targetTrack.uriString] != true) {
                            attemptedAutoLyrics[targetTrack.uriString] = true
                            fetchLyricsForTrack(targetTrack, silent = true)
                        }
                    },
                    onFetchLrcOnline = { targetTrack ->
                        attemptedAutoLyrics[targetTrack.uriString] = true
                        fetchLyricsForTrack(targetTrack, silent = false)
                    },
                    onSaveLrc = { uri, text -> repository.setLyrics(uri, text) },
                    modifier = contentModifier,
                )

                MusicTab.TAGGING -> {
                    val activeTagUri = selectedTagTrackUri?.takeIf { u -> tracks.any { it.uriString == u } }
                    TaggingScreen(
                        tracks = tracks,
                        selectedTrackUri = activeTagUri,
                        database = database,
                        onSelectTrack = { selectedTagTrackUri = it },
                        onApplyOverride = { target, ov, releaseMbidToFetch ->
                            repository.setTagOverride(target.uriString, ov)
                            scope.launch {
                                val wroteFile = AudioTagWriter.writeTagsToUri(context, target.uriString, target.mimeType, ov)
                                if (!releaseMbidToFetch.isNullOrBlank()) {
                                    val coverPath = OnlineMetadataClient.downloadCoverArt(context, target.uriString, releaseMbidToFetch)
                                    if (coverPath != null) {
                                        AlbumArtLoader.evict(target.uriString)
                                        repository.setCustomCoverPath(target.uriString, coverPath)
                                        showMessage(appResources.getString(R.string.msg_autotag_found_with_cover))
                                    } else {
                                        showMessage(appResources.getString(if (wroteFile) R.string.msg_tags_written_file else R.string.msg_tags_saved))
                                    }
                                } else {
                                    showMessage(appResources.getString(if (wroteFile) R.string.msg_tags_written_file else R.string.msg_tags_saved))
                                }
                            }
                        },
                        onResetTrackTags = { target ->
                            repository.clearTagOverride(target.uriString)
                            repository.setCustomCoverPath(target.uriString, null)
                            AlbumArtLoader.evict(target.uriString)
                            showMessage(appResources.getString(R.string.msg_tags_saved))
                        },
                        onSearchMusicBrainz = { title, artist, onDone ->
                            scope.launch {
                                showMessage(appResources.getString(R.string.msg_autotag_searching))
                                val matches = OnlineMetadataClient.searchMusicBrainz(title, artist)
                                if (matches.isEmpty()) {
                                    showMessage(appResources.getString(R.string.msg_autotag_not_found))
                                }
                                onDone(matches)
                            }
                        },
                        modifier = contentModifier,
                    )
                }

                MusicTab.DSP -> DspScreen(
                    database = database,
                    pipelineInfo = pipelineInfo,
                    currentTrack = currentTrack,
                    isPlaying = isPlaying,
                    playbackSpeed = playbackSpeed,
                    onSetHiResEnabled = repository::setHiResEngineEnabled,
                    onSetBitPerfect = repository::setBitPerfectUsbDac,
                    onSetReplayGain = repository::setReplayGainEnabled,
                    onSetReplayGainMode = repository::setReplayGainMode,
                    onSetUniversalReplayGainDb = repository::setUniversalReplayGainDb,
                    onSetLimiter = repository::setLimiterEnabled,
                    onSetCrossfeed = repository::setCrossfeedEnabled,
                    onSetDither = repository::setDitherEnabled,
                    onSetIrEnabled = repository::setIrEnabled,
                    onSetDopEnabled = repository::setDopOutputEnabled,
                    onScanReplayGain = { target ->
                        scope.launch {
                            val res = ReplayGainScanner.scanTrackUri(context, target.uriString)
                            if (res != null) {
                                repository.setScannedReplayGain(target.uriString, res.gainDb)
                                showMessage(appResources.getString(R.string.msg_rg_scanned, res.gainDb, res.peak))
                            } else {
                                showMessage(appResources.getString(R.string.msg_rg_failed))
                            }
                        }
                    },
                    onSetPreampDb = repository::setPreampDb,
                    onSetBalance = repository::setBalance,
                    onSetEnabled = repository::setEqEnabled,
                    onSelectPreset = repository::setEqPreset,
                    onSetBand10Db = repository::setEq10Band,
                    onClearAutoEq = repository::clearAutoEqProfile,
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
            sortOptions = listOf(
                KrillionSortOption("title", appString(R.string.sort_title)),
                KrillionSortOption("artist", appString(R.string.sort_artist)),
                KrillionSortOption("album", appString(R.string.sort_album)),
                KrillionSortOption("duration", appString(R.string.sort_duration)),
                KrillionSortOption("size", appString(R.string.sort_size)),
            ),
            onApply = { next ->
                gridSort = next
                viewPrefsRepo.saveGridSort(next.isGrid, next.columns, next.sortFieldId, next.sortAscending)
            },
            onDismiss = { showGridSortDialog = false },
        )
    }

    val pickTarget = playlistPickerTrack
    if (pickTarget != null) {
        PickPlaylistDialog(
            playlists = database.playlists,
            onDismiss = { playlistPickerTrack = null },
            onPick = { pl ->
                repository.addTrackToPlaylist(pl.id, pickTarget.uriString)
                playlistPickerTrack = null
                showMessage(appResources.getString(R.string.msg_added_playlist, pl.name))
            },
            onCreateAndAdd = { name ->
                val id = repository.createPlaylist(name, listOf(pickTarget.uriString))
                if (id.isNotBlank()) {
                    playlistPickerTrack = null
                    showMessage(appResources.getString(R.string.msg_added_playlist, name))
                }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LibraryScreen(
    database: MusicDatabase,
    tracks: List<AudioTrackItem>,
    hasPermission: Boolean,
    onRequestPermission: () -> Unit,
    selectedFilterId: String?,
    onSelectFilter: (String?) -> Unit,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onCreateFilter: (String, String) -> Unit,
    onUpdateFilter: (String, String, String) -> Unit,
    onDeleteFilter: (String) -> Unit,
    onMoveFilter: (String, Int) -> Unit,
    onResetFilters: () -> Unit,
    onPlayTrack: (AudioTrackItem) -> Unit,
    onPlayTrackList: (List<String>, String?) -> Unit,
    onToggleFav: (AudioTrackItem) -> Unit,
    onPickPlaylist: (AudioTrackItem) -> Unit,
    onEditTags: (AudioTrackItem) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onMovePlaylistTrack: (String, String, Int) -> Unit,
    onRemovePlaylistTrack: (String, String) -> Unit,
    gridSort: KrillionGridSortConfig,
    modifier: Modifier = Modifier,
) {
    val appResources = LocalAppResources.current
    var browseMode by remember { mutableStateOf(LibraryBrowseMode.TRACKS) }
    var selectedGroupKey by remember { mutableStateOf<String?>(null) }
    var selectedPlaylistId by remember { mutableStateOf<String?>(null) }
    var newPlaylistName by remember { mutableStateOf("") }

    val activeFilter: com.krillion.core.common.KrillionFilterItem? = null
    val allSortedTracks = remember(tracks, activeFilter, database.favoriteUris, database.savedPositionsMs, gridSort) {
        val matched = tracks.filter { track ->
            activeFilter == null || MusicFilterEngine.matches(
                track = track,
                tags = database.trackTags[track.uriString].orEmpty(),
                isFavorite = track.uriString in database.favoriteUris,
                savedPosMs = database.savedPositionsMs[track.uriString] ?: 0L,
                filter = activeFilter,
            )
        }
        val sorted = when (gridSort.sortFieldId) {
            "artist" -> matched.sortedBy { it.artist.lowercase() }
            "album" -> matched.sortedBy { it.album.lowercase() }
            "duration" -> matched.sortedBy { it.durationMs }
            "size" -> matched.sortedBy { it.sizeBytes }
            else -> matched.sortedBy { it.title.lowercase() }
        }
        if (gridSort.sortAscending) sorted else sorted.reversed()
    }
    val filtered = remember(allSortedTracks, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) {
            allSortedTracks
        } else {
            allSortedTracks.filter { track ->
                track.title.lowercase().contains(q) ||
                    track.artist.lowercase().contains(q) ||
                    track.album.lowercase().contains(q) ||
                    track.folderName.lowercase().contains(q)
            }
        }
    }

    var showSearchDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = showSearchDialog) { showSearchDialog = false }
    BackHandler(enabled = !showSearchDialog && selectedGroupKey != null) { selectedGroupKey = null }
    BackHandler(enabled = !showSearchDialog && selectedPlaylistId != null) { selectedPlaylistId = null }
    BackHandler(enabled = !showSearchDialog && selectedGroupKey == null && selectedPlaylistId == null && browseMode != LibraryBrowseMode.TRACKS) {
        browseMode = LibraryBrowseMode.TRACKS
    }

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

            if (browseMode == LibraryBrowseMode.TRACKS) {
                KrillionActiveSearchChip(
                    query = searchQuery,
                    onOpenSearch = { showSearchDialog = true },
                    onClear = { onSearchQueryChange("") },
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    KrillionDropdownSelector(
                        items = LibraryBrowseMode.entries,
                        selectedItem = browseMode,
                        itemLabel = { mode ->
                            val labelRes = when (mode) {
                                LibraryBrowseMode.TRACKS -> R.string.browse_tracks
                                LibraryBrowseMode.ALBUMS -> R.string.browse_albums
                                LibraryBrowseMode.ARTISTS -> R.string.browse_artists
                                LibraryBrowseMode.FOLDERS -> R.string.browse_folders
                                LibraryBrowseMode.PLAYLISTS -> R.string.browse_playlists
                            }
                            appString(labelRes)
                        },
                        onSelect = { mode ->
                            browseMode = mode
                            selectedGroupKey = null
                            selectedPlaylistId = null
                        },
                        leadingIcon = Icons.Outlined.LibraryMusic,
                        fillWidth = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                if (gridSort.isGrid) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(gridSort.columns.coerceIn(1, 6)),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = krillionListPaddingWithDock(KrillionTokens.ListPaddingWithFab),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(items = filtered, key = { it.uriString }) { track ->
                            TrackGridCard(
                                track = track,
                                customArtPath = database.customCoverPaths[track.uriString],
                                onPlay = {
                                    onPlayTrackList(allSortedTracks.map { it.uriString }, track.uriString)
                                    if (searchQuery.isNotBlank()) onSearchQueryChange("")
                                    showSearchDialog = false
                                },
                                onPickPlaylist = { onPickPlaylist(track) },
                                onEditTags = { onEditTags(track) },
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = krillionListPaddingWithDock(KrillionTokens.ListPaddingWithFab),
                        verticalArrangement = Arrangement.spacedBy(KrillionTokens.ItemSpacing),
                    ) {
                        items(items = filtered, key = { it.uriString }) { track ->
                            TrackRowCard(
                                track = track,
                                customArtPath = database.customCoverPaths[track.uriString],
                                onPlay = {
                                    onPlayTrackList(allSortedTracks.map { it.uriString }, track.uriString)
                                    if (searchQuery.isNotBlank()) onSearchQueryChange("")
                                    showSearchDialog = false
                                },
                                onPickPlaylist = { onPickPlaylist(track) },
                                onEditTags = { onEditTags(track) },
                            )
                        }
                    }
                }
        } else if (browseMode == LibraryBrowseMode.PLAYLISTS) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                KrillionDropdownSelector(
                    items = LibraryBrowseMode.entries,
                    selectedItem = browseMode,
                    itemLabel = { mode ->
                        val labelRes = when (mode) {
                            LibraryBrowseMode.TRACKS -> R.string.browse_tracks
                            LibraryBrowseMode.ALBUMS -> R.string.browse_albums
                            LibraryBrowseMode.ARTISTS -> R.string.browse_artists
                            LibraryBrowseMode.FOLDERS -> R.string.browse_folders
                            LibraryBrowseMode.PLAYLISTS -> R.string.browse_playlists
                        }
                        appString(labelRes)
                    },
                    onSelect = { mode ->
                        browseMode = mode
                        selectedGroupKey = null
                        selectedPlaylistId = null
                    },
                    leadingIcon = Icons.Outlined.LibraryMusic,
                    fillWidth = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            val openPlaylist = database.playlists.firstOrNull { it.id == selectedPlaylistId }
            if (openPlaylist != null) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = { selectedPlaylistId = null }) { Text(appString(R.string.btn_back)) }
                    Text(openPlaylist.name, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Button(
                        enabled = openPlaylist.trackUris.isNotEmpty(),
                        onClick = { onPlayTrackList(openPlaylist.trackUris, openPlaylist.trackUris.firstOrNull()) },
                    ) {
                        Text(appString(R.string.btn_play_all))
                    }
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = krillionListPaddingWithDock(KrillionTokens.ListPaddingWithFab),
                    verticalArrangement = Arrangement.spacedBy(KrillionTokens.ItemSpacing),
                ) {
                    items(items = openPlaylist.trackUris, key = { "${openPlaylist.id}_$it" }) { uri ->
                        val trk = tracks.firstOrNull { it.uriString == uri }
                        if (trk != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth().clickable { onPlayTrackList(openPlaylist.trackUris, trk.uriString) },
                            ) {
                                Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    AlbumArtThumb(track = trk, size = 40.dp)
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(trk.title, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(trk.artist, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                    }
                                    IconButton(onClick = { onMovePlaylistTrack(openPlaylist.id, uri, -1) }) {
                                        Icon(Icons.Outlined.ArrowUpward, contentDescription = appString(R.string.cd_move_up), modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { onMovePlaylistTrack(openPlaylist.id, uri, 1) }) {
                                        Icon(Icons.Outlined.ArrowDownward, contentDescription = appString(R.string.cd_move_down), modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { onRemovePlaylistTrack(openPlaylist.id, uri) }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = appString(DesignR.string.krillion_cd_delete), modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = krillionListPaddingWithDock(KrillionTokens.ListPaddingWithFab),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        KrillionActionInputBar(
                            value = newPlaylistName,
                            onValueChange = { newPlaylistName = it },
                            placeholder = appString(R.string.hint_playlist_name),
                            actionContentDescription = appString(R.string.btn_new_playlist),
                            onSubmit = {
                                onCreatePlaylist(newPlaylistName.trim())
                                newPlaylistName = ""
                            },
                        )
                    }
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = appString(R.string.section_smart_playlists),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                SmartPlaylistKind.entries.forEach { kind ->
                                    val smartTracks = SmartPlaylistEngine.resolveSmartPlaylist(kind, tracks, database)
                                    val labelRes = when (kind) {
                                        SmartPlaylistKind.FAVORITES -> R.string.smart_pl_favorites
                                        SmartPlaylistKind.LOSSLESS_HIRES -> R.string.smart_pl_lossless
                                        SmartPlaylistKind.LONG_TRACKS -> R.string.smart_pl_long
                                        SmartPlaylistKind.EDITED_TAGS -> R.string.smart_pl_edited
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(KrillionTokens.ControlRadius),
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable(enabled = smartTracks.isNotEmpty()) {
                                                val uris = smartTracks.map { it.uriString }
                                                onPlayTrackList(uris, uris.firstOrNull())
                                            },
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(appString(labelRes), fontWeight = FontWeight.Medium)
                                            Text(
                                                appResources.getString(R.string.queue_tracks_count, smartTracks.size),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (database.playlists.isEmpty()) {
                        item {
                            Text(
                                text = appString(R.string.empty_playlists),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        items(items = database.playlists, key = { it.id }) { pl ->
                            Card(
                                modifier = Modifier.fillMaxWidth().clickable { selectedPlaylistId = pl.id },
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            ) {
                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(pl.name, fontWeight = FontWeight.SemiBold)
                                        Text(appResources.getString(R.string.queue_tracks_count, pl.trackUris.size), style = MaterialTheme.typography.bodySmall)
                                    }
                                    IconButton(onClick = { onDeletePlaylist(pl.id) }) { Icon(Icons.Outlined.DeleteOutline, contentDescription = appString(DesignR.string.krillion_cd_delete)) }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                KrillionDropdownSelector(
                    items = LibraryBrowseMode.entries,
                    selectedItem = browseMode,
                    itemLabel = { mode ->
                        val labelRes = when (mode) {
                            LibraryBrowseMode.TRACKS -> R.string.browse_tracks
                            LibraryBrowseMode.ALBUMS -> R.string.browse_albums
                            LibraryBrowseMode.ARTISTS -> R.string.browse_artists
                            LibraryBrowseMode.FOLDERS -> R.string.browse_folders
                            LibraryBrowseMode.PLAYLISTS -> R.string.browse_playlists
                        }
                        appString(labelRes)
                    },
                    onSelect = { mode ->
                        browseMode = mode
                        selectedGroupKey = null
                        selectedPlaylistId = null
                    },
                    leadingIcon = Icons.Outlined.LibraryMusic,
                    fillWidth = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            val grouped = remember(tracks, browseMode) {
                when (browseMode) {
                    LibraryBrowseMode.ALBUMS -> TrackMetadataResolver.groupByAlbum(tracks)
                    LibraryBrowseMode.ARTISTS -> TrackMetadataResolver.groupByArtist(tracks)
                    LibraryBrowseMode.FOLDERS -> TrackMetadataResolver.groupByFolder(tracks)
                    else -> emptyMap()
                }
            }
            val activeKey = selectedGroupKey
            val groupTracks = activeKey?.let { grouped[it] }
            if (activeKey != null && groupTracks != null) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = { selectedGroupKey = null }) { Text(appString(R.string.btn_back)) }
                    Text(activeKey, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Button(onClick = { onPlayTrackList(groupTracks.map { it.uriString }, groupTracks.firstOrNull()?.uriString) }) {
                        Text(appString(R.string.btn_play_all))
                    }
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = krillionListPaddingWithDock(KrillionTokens.ListPaddingWithFab),
                    verticalArrangement = Arrangement.spacedBy(KrillionTokens.ItemSpacing),
                ) {
                    items(items = groupTracks, key = { it.uriString }) { trk ->
                        TrackRowCard(
                            track = trk,
                            customArtPath = database.customCoverPaths[trk.uriString],
                            onPlay = { onPlayTrackList(groupTracks.map { it.uriString }, trk.uriString) },
                            onPickPlaylist = { onPickPlaylist(trk) },
                            onEditTags = { onEditTags(trk) },
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = krillionListPaddingWithDock(KrillionTokens.ListPaddingWithFab),
                    verticalArrangement = Arrangement.spacedBy(KrillionTokens.ItemSpacing),
                ) {
                    items(items = grouped.entries.toList(), key = { it.key }) { (name, itemsInGroup) ->
                        val icon = when (browseMode) {
                            LibraryBrowseMode.ALBUMS -> Icons.Outlined.Album
                            LibraryBrowseMode.ARTISTS -> Icons.Outlined.Person
                            else -> Icons.Outlined.Folder
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth().clickable { selectedGroupKey = name },
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                val firstTrack = itemsInGroup.firstOrNull()
                                if (browseMode == LibraryBrowseMode.ALBUMS && firstTrack != null) {
                                    AlbumArtThumb(track = firstTrack, size = 44.dp)
                                } else {
                                    Icon(icon, contentDescription = null, modifier = Modifier.size(32.dp), tint = MaterialTheme.colorScheme.primary)
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(appResources.getString(R.string.queue_tracks_count, itemsInGroup.size), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { onPlayTrackList(itemsInGroup.map { it.uriString }, itemsInGroup.firstOrNull()?.uriString) }) {
                                    Icon(Icons.Outlined.PlayArrow, contentDescription = appString(R.string.btn_play_all))
                                }
                            }
                        }
                    }
                }
            }
        }
        }
        if (browseMode == LibraryBrowseMode.TRACKS) {
            KrillionExpandableSearchFab(
                expanded = showSearchDialog,
                query = searchQuery,
                placeholder = appString(R.string.hint_search_all_music),
                onExpandedChange = { showSearchDialog = it },
                onQueryChange = onSearchQueryChange,
                modifier = Modifier.align(Alignment.BottomEnd).padding(
                    end = if (showSearchDialog) 0.dp else 16.dp,
                    bottom = if (showSearchDialog) 0.dp else 16.dp,
                ),
            )
        }
    }
}

internal fun formatFileSizeCompact(bytes: Long): String {
    val safe = bytes.coerceAtLeast(0L)
    if (safe < 1024L * 1024L) return String.format(Locale.US, "%.0f KB", safe / 1024.0)
    return String.format(Locale.US, "%.1f MB", safe / (1024.0 * 1024.0))
}

internal fun formatTrackQualityBadge(track: AudioTrackItem): String {
    val ext = track.mimeType.substringAfter('/').uppercase(Locale.US)
        .replace("MPEG", "MP3")
        .replace("X-FLAC", "FLAC")
        .replace("X-WAV", "WAV")
        .ifBlank { "AUDIO" }
    val size = formatFileSizeCompact(track.sizeBytes)
    val bitrateEstKbps = if (track.durationMs > 0L) ((track.sizeBytes * 8L) / track.durationMs).toInt() else 0
    val quality = when {
        ext in setOf("FLAC", "WAV", "DSF", "DFF") -> if (bitrateEstKbps > 1500) "Hi-Res • ${bitrateEstKbps}k" else "Lossless"
        bitrateEstKbps > 0 -> "${bitrateEstKbps} kbps"
        else -> "Standard"
    }
    return "$ext • $size • $quality"
}

@Composable
private fun TrackRowCard(
    track: AudioTrackItem,
    customArtPath: String?,
    onPlay: () -> Unit,
    onPickPlaylist: () -> Unit,
    onEditTags: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(KrillionTokens.CardRadius)
    Surface(
        modifier = Modifier.fillMaxWidth().krillionPressScale().clip(shape).clickable(onClick = onPlay),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        // Arte maior encostada diretamente nas bordas do card sem padding lateral/vertical
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AlbumArtThumb(
                track = track,
                size = 86.dp,
                cornerRadius = 0.dp,
                customArtPath = customArtPath,
            )
            Spacer(Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f).padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(track.title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = track.artist,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = track.album,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = formatTrackQualityBadge(track),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = formatTime(track.durationMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            Box(modifier = Modifier.padding(end = 2.dp)) {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(Icons.Outlined.MoreVert, contentDescription = appString(DesignR.string.krillion_cd_more))
                }
                KrillionOriginMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    transformOrigin = TransformOrigin(0.92f, 0f),
                ) {
                    DropdownMenuItem(text = { Text(appString(R.string.btn_add_to_playlist)) }, onClick = { menuExpanded = false; onPickPlaylist() })
                    DropdownMenuItem(text = { Text(appString(R.string.btn_edit_tags)) }, onClick = { menuExpanded = false; onEditTags() })
                }
            }
        }
    }
}

@Composable
private fun TrackGridCard(
    track: AudioTrackItem,
    customArtPath: String?,
    onPlay: () -> Unit,
    onPickPlaylist: () -> Unit,
    onEditTags: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(KrillionTokens.CardRadius)
    Surface(
        modifier = Modifier.fillMaxWidth().krillionPressScale().clip(shape).clickable(onClick = onPlay),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            AlbumArtThumb(
                track = track,
                size = 160.dp,
                cornerRadius = 0.dp,
                customArtPath = customArtPath,
                fillWidth = true,
            )
            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(track.title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(track.artist, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(track.album, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(formatTrackQualityBadge(track), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Text(formatTime(track.durationMs), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
internal fun AlbumArtThumb(
    track: AudioTrackItem,
    size: Dp,
    cornerRadius: Dp = 10.dp,
    customArtPath: String? = null,
    fillWidth: Boolean = false,
) {
    val context = LocalContext.current
    var bitmap by remember(track.uriString, customArtPath) { mutableStateOf<Bitmap?>(AlbumArtLoader.getCached(track.uriString)) }
    LaunchedEffect(track.uriString, customArtPath) {
        if (bitmap == null) {
            bitmap = AlbumArtLoader.loadArt(
                context = context,
                track = track,
                customArtPath = customArtPath,
                targetPx = if (size > 120.dp) 1024 else 320,
            )
        }
    }
    val bmp = bitmap
    val boxMod = if (fillWidth) {
        Modifier.fillMaxWidth().height(size).clip(RoundedCornerShape(cornerRadius))
    } else {
        Modifier.size(size).clip(RoundedCornerShape(cornerRadius))
    }
    if (bmp != null) {
        Image(
            bitmap = bmp.asImageBitmap(),
            contentDescription = track.album,
            contentScale = ContentScale.Crop,
            modifier = boxMod,
        )
    } else {
        Box(
            modifier = boxMod.background(MaterialTheme.colorScheme.surfaceContainerHighest),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Outlined.MusicNote,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(size * 0.42f),
            )
        }
    }
}


internal fun formatTime(ms: Long): String = KrillionFormatters.formatDurationMs(ms, includeHours = false)
