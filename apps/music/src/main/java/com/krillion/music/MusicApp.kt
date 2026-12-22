package com.krillion.music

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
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
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.krillion.core.designsystem.R as DesignR
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.core.designsystem.components.KrillionActionInputBar
import com.krillion.core.designsystem.components.KrillionActiveSearchChip
import com.krillion.core.designsystem.components.KrillionBackupSection
import com.krillion.core.designsystem.components.KrillionDropdownSelector
import com.krillion.core.designsystem.components.KrillionEditableFilterBar
import com.krillion.core.designsystem.components.KrillionEmptyState
import com.krillion.core.designsystem.components.KrillionFloatingSearchFab
import com.krillion.core.designsystem.components.KrillionPermissionCard
import com.krillion.core.designsystem.components.KrillionSearchDialog
import com.krillion.core.designsystem.components.KrillionSectionHeader
import com.krillion.core.designsystem.components.KrillionSettingsScreen
import com.krillion.core.designsystem.components.KrillionTokens
import com.krillion.core.designsystem.components.KrillionTopAppBar
import com.krillion.core.designsystem.components.KrillionValueStepper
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
import com.krillion.music.model.PlaylistCodec
import com.krillion.music.model.RepeatMode
import com.krillion.music.model.SmartPlaylistEngine
import com.krillion.music.model.SmartPlaylistKind
import com.krillion.music.model.TrackMetadataResolver
import com.krillion.music.model.TrackTagOverride
import com.krillion.music.nativeaudio.KrillionNativeAudio
import com.krillion.music.nativeaudio.UsbAudioDriver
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
    QUEUES(R.string.tab_queues, Icons.AutoMirrored.Rounded.QueueMusic, Icons.AutoMirrored.Outlined.QueueMusic),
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
) {
    val context = LocalContext.current
    val appResources = LocalAppResources.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var pendingExportPlaylistId by remember { mutableStateOf<String?>(null) }
    var selectedTagTrackUri by remember { mutableStateOf<String?>(null) }
    var playlistPickerTrack by remember { mutableStateOf<AudioTrackItem?>(null) }

    fun showMessage(msg: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted -> onPermissionResult(granted) }

    val openSafAudio = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val item = MusicLibraryLoader.inspectSafTrack(context, uri)
            onAddSafTrack(item)
        }
    }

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
                    IconButton(onClick = { openSafAudio.launch(arrayOf("audio/*")) }) {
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
                    MusicTab.entries.forEach { tab ->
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
                extraSections = {
                    KrillionBackupSection(
                        onExportClick = { exportBackup.launch("krillion-music-backup.json") },
                        onImportClick = { importBackup.launch(arrayOf("application/json", "*/*")) },
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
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
                            onClick = { openSafLrc.launch(arrayOf("text/*", "*/*")) },
                            enabled = currentTrack != null,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(appString(R.string.btn_import_lrc))
                        }
                        OutlinedButton(
                            onClick = { importSpotifyCsv.launch(arrayOf("text/csv", "text/comma-separated-values", "text/*", "*/*")) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(appString(R.string.btn_import_spotify))
                        }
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
                        KrillionSectionHeader(title = appString(R.string.section_subsonic))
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
                },
            )
        } else {
            val contentModifier = Modifier.fillMaxSize().padding(innerPadding)
            when (selectedTab) {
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
                    onAddQueue = { t ->
                        repository.addTrackToActiveQueue(t.uriString)
                        showMessage(appResources.getString(R.string.msg_added_queue, t.title))
                    },
                    onPlayNext = { t ->
                        repository.insertTrackNextInActiveQueue(currentTrackUri, t.uriString)
                        showMessage(appResources.getString(R.string.msg_play_next, t.title))
                    },
                    onPickPlaylist = { playlistPickerTrack = it },
                    onEditTags = { trk ->
                        selectedTagTrackUri = trk.uriString
                        onSelectTab(MusicTab.TAGGING)
                    },
                    onCreatePlaylist = { name -> repository.createPlaylist(name) },
                    onDeletePlaylist = repository::deletePlaylist,
                    onMovePlaylistTrack = repository::moveTrackInPlaylist,
                    onRemovePlaylistTrack = repository::removeTrackFromPlaylist,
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
                    onFetchLrcOnline = { targetTrack ->
                        scope.launch {
                            showMessage(appResources.getString(R.string.msg_lyrics_searching))
                            val res = OnlineMetadataClient.fetchLyricsFromLrcLib(
                                title = targetTrack.title,
                                artist = targetTrack.artist,
                                album = targetTrack.album,
                                durationMs = targetTrack.durationMs,
                            )
                            val found = res?.syncedLyrics ?: res?.plainLyrics
                            if (!found.isNullOrBlank()) {
                                repository.setLyrics(targetTrack.uriString, found)
                                showMessage(
                                    appResources.getString(
                                        if (res?.syncedLyrics != null) R.string.msg_lyrics_synced_saved else R.string.msg_lyrics_plain_saved,
                                    ),
                                )
                            } else {
                                showMessage(appResources.getString(R.string.msg_lyrics_not_found))
                            }
                        }
                    },
                    onSaveLrc = { uri, text -> repository.setLyrics(uri, text) },
                    modifier = contentModifier,
                )

                MusicTab.QUEUES -> QueuesScreen(
                    database = database,
                    tracks = tracks,
                    onCreateQueue = repository::createQueue,
                    onSelectQueue = repository::selectQueue,
                    onDeleteQueue = repository::deleteQueue,
                    onMoveTrackInQueue = repository::moveTrackInQueue,
                    onRemoveFromQueue = repository::removeTrackFromQueue,
                    onPlayTrack = { t ->
                        onPlayTrack(t)
                        onSelectTab(MusicTab.NOW_PLAYING)
                    },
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
                    onSetHiResEnabled = repository::setHiResEngineEnabled,
                    onSetBitPerfect = repository::setBitPerfectUsbDac,
                    onSetReplayGain = repository::setReplayGainEnabled,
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
                    onSetBass = repository::setBassBoost,
                    onClearAutoEq = repository::clearAutoEqProfile,
                    modifier = contentModifier,
                )
            }
        }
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
    onAddQueue: (AudioTrackItem) -> Unit,
    onPlayNext: (AudioTrackItem) -> Unit,
    onPickPlaylist: (AudioTrackItem) -> Unit,
    onEditTags: (AudioTrackItem) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onMovePlaylistTrack: (String, String, Int) -> Unit,
    onRemovePlaylistTrack: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val appResources = LocalAppResources.current
    var browseMode by remember { mutableStateOf(LibraryBrowseMode.TRACKS) }
    var selectedGroupKey by remember { mutableStateOf<String?>(null) }
    var selectedPlaylistId by remember { mutableStateOf<String?>(null) }
    var newPlaylistName by remember { mutableStateOf("") }

    val activeFilter = remember(database.filters, selectedFilterId) { database.filters.firstOrNull { it.id == selectedFilterId } }
    val filtered = remember(tracks, activeFilter, searchQuery, database.favoriteUris, database.savedPositionsMs) {
        val q = searchQuery.trim().lowercase()
        tracks.filter { track ->
            val okFilter = activeFilter == null || MusicFilterEngine.matches(
                track = track,
                tags = database.trackTags[track.uriString].orEmpty(),
                isFavorite = track.uriString in database.favoriteUris,
                savedPosMs = database.savedPositionsMs[track.uriString] ?: 0L,
                filter = activeFilter,
            )
            val okQuery = q.isEmpty() ||
                track.title.lowercase().contains(q) ||
                track.artist.lowercase().contains(q) ||
                track.album.lowercase().contains(q) ||
                track.folderName.lowercase().contains(q)
            okFilter && okQuery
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

            if (browseMode == LibraryBrowseMode.TRACKS) {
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
                    ruleHint = appString(R.string.music_filter_rule_hint),
                    leadingContent = {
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
                        )
                    },
                )

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = KrillionTokens.ListPaddingWithFab,
                    verticalArrangement = Arrangement.spacedBy(KrillionTokens.ItemSpacing),
                ) {
                items(items = filtered, key = { it.uriString }) { track ->
                    TrackRowCard(
                        track = track,
                        isFav = track.uriString in database.favoriteUris,
                        onPlay = { onPlayTrack(track) },
                        onToggleFav = { onToggleFav(track) },
                        onAddQueue = { onAddQueue(track) },
                        onPlayNext = { onPlayNext(track) },
                        onPickPlaylist = { onPickPlaylist(track) },
                        onEditTags = { onEditTags(track) },
                    )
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
                    contentPadding = KrillionTokens.ListPaddingWithFab,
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
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = KrillionTokens.ListPaddingWithFab,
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
                        KrillionSectionHeader(title = appString(R.string.section_smart_playlists))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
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
                                    IconButton(onClick = { onDeletePlaylist(pl.id) }) { Icon(Icons.Outlined.DeleteOutline, contentDescription = null) }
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
                    contentPadding = KrillionTokens.ListPaddingWithFab,
                    verticalArrangement = Arrangement.spacedBy(KrillionTokens.ItemSpacing),
                ) {
                    items(items = groupTracks, key = { it.uriString }) { trk ->
                        TrackRowCard(
                            track = trk,
                            isFav = trk.uriString in database.favoriteUris,
                            onPlay = { onPlayTrackList(groupTracks.map { it.uriString }, trk.uriString) },
                            onToggleFav = { onToggleFav(trk) },
                            onAddQueue = { onAddQueue(trk) },
                            onPlayNext = { onPlayNext(trk) },
                            onPickPlaylist = { onPickPlaylist(trk) },
                            onEditTags = { onEditTags(trk) },
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = KrillionTokens.ListPaddingWithFab,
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
            KrillionFloatingSearchFab(
                hasActiveQuery = searchQuery.isNotBlank(),
                onClick = { showSearchDialog = true },
                modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
            )
        }
    }

    if (showSearchDialog) {
        KrillionSearchDialog(
            query = searchQuery,
            onQueryChange = onSearchQueryChange,
            placeholder = appResources.getString(R.string.hint_search_tracks, tracks.size),
            onDismiss = { showSearchDialog = false },
        )
    }
}

@Composable
private fun TrackRowCard(
    track: AudioTrackItem,
    isFav: Boolean,
    onPlay: () -> Unit,
    onToggleFav: () -> Unit,
    onAddQueue: () -> Unit,
    onPlayNext: () -> Unit,
    onPickPlaylist: () -> Unit,
    onEditTags: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onPlay),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            AlbumArtThumb(track = track, size = 44.dp)
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(track.title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = "${track.artist} • ${track.album} • ${formatTime(track.durationMs)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onToggleFav) {
                Icon(
                    if (isFav) Icons.Outlined.Star else Icons.Outlined.StarBorder,
                    contentDescription = null,
                    tint = if (isFav) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(Icons.Outlined.MoreVert, contentDescription = null)
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    DropdownMenuItem(text = { Text(appString(R.string.btn_play_next)) }, onClick = { menuExpanded = false; onPlayNext() })
                    DropdownMenuItem(text = { Text(appString(R.string.tab_queues)) }, onClick = { menuExpanded = false; onAddQueue() })
                    DropdownMenuItem(text = { Text(appString(R.string.btn_add_to_playlist)) }, onClick = { menuExpanded = false; onPickPlaylist() })
                    DropdownMenuItem(text = { Text(appString(R.string.btn_edit_tags)) }, onClick = { menuExpanded = false; onEditTags() })
                }
            }
        }
    }
}

@Composable
private fun AlbumArtThumb(track: AudioTrackItem, size: Dp, cornerRadius: Dp = 10.dp, customArtPath: String? = null) {
    val context = LocalContext.current
    var bitmap by remember(track.uriString, customArtPath) { mutableStateOf<Bitmap?>(AlbumArtLoader.getCached(track.uriString)) }
    LaunchedEffect(track.uriString, customArtPath) {
        if (bitmap == null) {
            bitmap = AlbumArtLoader.loadArt(
                context = context,
                track = track,
                customArtPath = customArtPath,
                targetPx = if (size > 80.dp) 480 else 160,
            )
        }
    }
    val bmp = bitmap
    if (bmp != null) {
        Image(
            bitmap = bmp.asImageBitmap(),
            contentDescription = track.album,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(size).clip(RoundedCornerShape(cornerRadius)),
        )
    } else {
        Box(
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(cornerRadius))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Outlined.MusicNote,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(size * 0.45f),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NowPlayingScreen(
    track: AudioTrackItem?,
    pipelineInfo: AudioPipelineInfo?,
    database: MusicDatabase,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    playbackSpeed: Float,
    abPointAMs: Long?,
    abPointBMs: Long?,
    sleepDeadlineMs: Long?,
    onTogglePlayPause: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSetSpeed: (Float) -> Unit,
    onSetAbRange: (Long?, Long?) -> Unit,
    onSetSleepMinutes: (Int) -> Unit,
    onStepQueue: (Int) -> Unit,
    onSaveBookmark: (String) -> Unit,
    onFetchLrcOnline: (AudioTrackItem) -> Unit,
    onSaveLrc: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (track == null) {
        KrillionEmptyState(
            icon = Icons.Outlined.LibraryMusic,
            title = appString(R.string.no_track_title),
            subtitle = appString(R.string.no_track_sub),
            modifier = modifier,
        )
        return
    }

    val rawLrc = database.lyricsByUri[track.uriString].orEmpty()
    val parsedLrc = remember(rawLrc) { LrcParser.parse(rawLrc) }
    val activeLineIdx = remember(parsedLrc, positionMs) { LrcParser.findActiveLineIndex(parsedLrc, positionMs) }
    var showEditLrc by remember { mutableStateOf(false) }

    val total = durationMs.coerceAtLeast(track.durationMs).coerceAtLeast(1L)
    val frac = (positionMs.toFloat() / total.toFloat()).coerceIn(0f, 1f)

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        AlbumArtThumb(
                            track = track,
                            size = 160.dp,
                            cornerRadius = 18.dp,
                            customArtPath = database.customCoverPaths[track.uriString],
                        )
                    }
                    Text(track.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("${track.artist} • ${track.album}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (pipelineInfo != null) {
                        SignalPathBadge(info = pipelineInfo)
                    }
                    val waveformBars = remember(track.uriString) {
                        SmartPlaylistEngine.buildWaveformBars(track.uriString, barCount = 36)
                    }
                    val primaryCol = MaterialTheme.colorScheme.primary
                    val inactiveCol = MaterialTheme.colorScheme.surfaceContainerHighest
                    androidx.compose.foundation.Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(24.dp)
                            .padding(vertical = 2.dp),
                    ) {
                        val count = waveformBars.size
                        val slot = size.width / count.toFloat()
                        val barW = (slot * 0.58f).coerceAtLeast(2f)
                        waveformBars.forEachIndexed { idx, amp ->
                            val barH = size.height * amp
                            val x = idx * slot + (slot - barW) / 2f
                            val y = (size.height - barH) / 2f
                            val active = (idx.toFloat() / count.toFloat()) <= frac
                            drawRoundRect(
                                color = if (active) primaryCol else inactiveCol,
                                topLeft = androidx.compose.ui.geometry.Offset(x, y),
                                size = androidx.compose.ui.geometry.Size(barW, barH),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(barW / 2f, barW / 2f),
                            )
                        }
                    }
                    Slider(
                        value = frac,
                        onValueChange = { next -> onSeekTo((next * total).toLong()) },
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(formatTime(positionMs), style = MaterialTheme.typography.labelSmall)
                        Text(formatTime(total), style = MaterialTheme.typography.labelSmall)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = onToggleShuffle) {
                            Icon(
                                Icons.Outlined.Shuffle,
                                contentDescription = appString(R.string.cd_shuffle),
                                tint = if (database.shuffleEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { onStepQueue(-1) }) { Icon(Icons.Outlined.SkipPrevious, contentDescription = appString(R.string.cd_prev)) }
                        Button(onClick = onTogglePlayPause) {
                            Icon(if (isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow, contentDescription = appString(if (isPlaying) R.string.cd_pause else R.string.cd_play))
                        }
                        IconButton(onClick = { onStepQueue(1) }) { Icon(Icons.Outlined.SkipNext, contentDescription = appString(R.string.cd_next)) }
                        IconButton(onClick = onCycleRepeat) {
                            val icon = if (database.repeatMode == RepeatMode.ONE) Icons.Outlined.RepeatOne else Icons.Outlined.Repeat
                            Icon(
                                icon,
                                contentDescription = appString(R.string.cd_repeat),
                                tint = if (database.repeatMode != RepeatMode.OFF) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { onSaveBookmark(track.uriString) }) {
                            Icon(Icons.Outlined.BookmarkAdd, contentDescription = appString(R.string.btn_bookmark))
                        }
                    }
                }
            }
        }

        item {
            val speedOptions = remember { listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f) }
            val selectedSpeed = remember(playbackSpeed) {
                speedOptions.minByOrNull { kotlin.math.abs(it - playbackSpeed) } ?: 1.0f
            }
            val sleepOptions = remember { listOf(0, 15, 30, 60) }
            val minsLeft = sleepDeadlineMs?.let { ((it - System.currentTimeMillis()) / 60_000L).coerceAtLeast(1L).toInt() }
            val selectedSleep = if (minsLeft == null) 0 else listOf(15, 30, 60).minByOrNull { kotlin.math.abs(it - minsLeft) } ?: 15

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                KrillionDropdownSelector(
                    items = speedOptions,
                    selectedItem = selectedSpeed,
                    itemLabel = { sp -> "${sp}x" },
                    onSelect = onSetSpeed,
                    modifier = Modifier.weight(1f),
                )
                KrillionDropdownSelector(
                    items = sleepOptions,
                    selectedItem = selectedSleep,
                    itemLabel = { m ->
                        when {
                            m == 0 -> appString(R.string.sleep_off)
                            minsLeft != null && m == selectedSleep -> "${minsLeft}m"
                            else -> "${m}m"
                        }
                    },
                    onSelect = onSetSleepMinutes,
                    prefixLabel = appString(R.string.label_sleep),
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { onSetAbRange(positionMs, abPointBMs) }) {
                    Text(if (abPointAMs != null) "A ${formatTime(abPointAMs)}" else appString(R.string.btn_set_a))
                }
                OutlinedButton(onClick = { onSetAbRange(abPointAMs ?: 0L, positionMs) }) {
                    Text(if (abPointBMs != null) "B ${formatTime(abPointBMs)}" else appString(R.string.btn_set_b))
                }
                if (abPointAMs != null || abPointBMs != null) {
                    TextButton(onClick = { onSetAbRange(null, null) }) { Text(appString(R.string.btn_clear_ab)) }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                KrillionSectionHeader(title = appString(R.string.section_lyrics))
                Row {
                    TextButton(onClick = { onFetchLrcOnline(track) }) { Text(appString(R.string.btn_fetch_lrc)) }
                    TextButton(onClick = { showEditLrc = true }) { Text(appString(R.string.btn_edit_lrc)) }
                }
            }
        }

        if (parsedLrc.isEmpty()) {
            item { Text(appString(R.string.lyrics_empty), color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            items(items = parsedLrc.withIndex().toList(), key = { "${it.index}_${it.value.timeMs}" }) { (idx, line) ->
                val active = idx == activeLineIdx
                Surface(
                    modifier = Modifier.fillMaxWidth().clickable { onSeekTo(line.timeMs) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = line.text,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier.weight(1f),
                        )
                        Text(formatTime(line.timeMs), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }

    if (showEditLrc) {
        var lrcText by remember(track.uriString, rawLrc) { mutableStateOf(rawLrc) }
        AlertDialog(
            onDismissRequest = { showEditLrc = false },
            title = { Text(appString(R.string.section_lyrics)) },
            text = {
                OutlinedTextField(
                    value = lrcText,
                    onValueChange = { lrcText = it },
                    minLines = 5,
                    maxLines = 10,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(onClick = { onSaveLrc(track.uriString, lrcText); showEditLrc = false }) {
                    Text(appString(DesignR.string.krillion_btn_save))
                }
            },
            dismissButton = { TextButton(onClick = { showEditLrc = false }) { Text(appString(DesignR.string.krillion_btn_cancel)) } },
        )
    }
}

@Composable
private fun QueuesScreen(
    database: MusicDatabase,
    tracks: List<AudioTrackItem>,
    onCreateQueue: (String) -> Unit,
    onSelectQueue: (String) -> Unit,
    onDeleteQueue: (String) -> Unit,
    onMoveTrackInQueue: (String, String, Int) -> Unit,
    onRemoveFromQueue: (String, String) -> Unit,
    onPlayTrack: (AudioTrackItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val appResources = LocalAppResources.current
    var newName by remember { mutableStateOf("") }
    val activeQueue = database.queues.firstOrNull { it.id == database.activeQueueId }

    LazyColumn(modifier = modifier, contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            KrillionActionInputBar(
                value = newName,
                onValueChange = { newName = it },
                placeholder = appString(R.string.hint_queue_name),
                actionContentDescription = appString(R.string.btn_new_queue),
                onSubmit = {
                    onCreateQueue(newName.trim())
                    newName = ""
                },
            )
        }
        items(items = database.queues, key = { it.id }) { q ->
            val selected = q.id == database.activeQueueId
            Card(
                modifier = Modifier.fillMaxWidth().clickable { onSelectQueue(q.id) },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(q.name, fontWeight = FontWeight.SemiBold)
                        Text(appResources.getString(R.string.queue_tracks_count, q.trackUris.size), style = MaterialTheme.typography.bodySmall)
                    }
                    if (database.queues.size > 1) {
                        IconButton(onClick = { onDeleteQueue(q.id) }) { Icon(Icons.Outlined.DeleteOutline, contentDescription = null) }
                    }
                }
            }
        }
        if (activeQueue != null) {
            items(items = activeQueue.trackUris, key = { "${activeQueue.id}_$it" }) { uri ->
                val trk = tracks.firstOrNull { it.uriString == uri }
                if (trk != null) {
                    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth().clickable { onPlayTrack(trk) }) {
                        Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("${trk.title} - ${trk.artist}", modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            IconButton(onClick = { onMoveTrackInQueue(activeQueue.id, uri, -1) }) {
                                Icon(Icons.Outlined.ArrowUpward, contentDescription = appString(R.string.cd_move_up), modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { onMoveTrackInQueue(activeQueue.id, uri, 1) }) {
                                Icon(Icons.Outlined.ArrowDownward, contentDescription = appString(R.string.cd_move_down), modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { onRemoveFromQueue(activeQueue.id, uri) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class PendingTagChange(
    val override: TrackTagOverride,
    val releaseMbid: String? = null,
    val sourceLabel: String? = null,
)

@Composable
private fun TaggingScreen(
    tracks: List<AudioTrackItem>,
    selectedTrackUri: String?,
    database: MusicDatabase,
    onSelectTrack: (String?) -> Unit,
    onApplyOverride: (AudioTrackItem, TrackTagOverride, String?) -> Unit,
    onResetTrackTags: (AudioTrackItem) -> Unit,
    onSearchMusicBrainz: (String, String, (List<MusicBrainzMatch>) -> Unit) -> Unit,
    modifier: Modifier = Modifier,
) {
    val appResources = LocalAppResources.current
    var trackFilter by remember { mutableStateOf("") }
    var showSearchDialog by remember { mutableStateOf(false) }
    var searching by remember { mutableStateOf(false) }
    var candidates by remember(selectedTrackUri) { mutableStateOf<List<MusicBrainzMatch>>(emptyList()) }
    var pendingChange by remember(selectedTrackUri) { mutableStateOf<PendingTagChange?>(null) }
    var showResetConfirm by remember(selectedTrackUri) { mutableStateOf(false) }

    val selectedTrack = remember(tracks, selectedTrackUri) {
        tracks.firstOrNull { it.uriString == selectedTrackUri }
    }

    var title by remember(selectedTrack?.uriString, selectedTrack?.title) { mutableStateOf(selectedTrack?.title.orEmpty()) }
    var artist by remember(selectedTrack?.uriString, selectedTrack?.artist) { mutableStateOf(selectedTrack?.artist.orEmpty()) }
    var album by remember(selectedTrack?.uriString, selectedTrack?.album) { mutableStateOf(selectedTrack?.album.orEmpty()) }
    var genre by remember(selectedTrack?.uriString, selectedTrack?.genre) { mutableStateOf(selectedTrack?.genre.orEmpty()) }
    var year by remember(selectedTrack?.uriString, selectedTrack?.year) {
        mutableStateOf(if ((selectedTrack?.year ?: 0) > 0) selectedTrack!!.year.toString() else "")
    }
    var trackNum by remember(selectedTrack?.uriString, selectedTrack?.trackNumber) {
        mutableStateOf(if ((selectedTrack?.trackNumber ?: 0) > 0) selectedTrack!!.trackNumber.toString() else "")
    }

    val filteredTracks = remember(tracks, trackFilter) {
        val q = trackFilter.trim().lowercase()
        if (q.isEmpty()) tracks
        else tracks.filter {
            it.title.lowercase().contains(q) ||
                it.artist.lowercase().contains(q) ||
                it.album.lowercase().contains(q)
        }
    }

    if (tracks.isEmpty()) {
        KrillionEmptyState(
            icon = Icons.Outlined.Edit,
            title = appString(R.string.tagging_no_track),
            subtitle = appString(R.string.no_track_sub),
            modifier = modifier,
        )
        return
    }

    if (selectedTrack == null) {
        Box(modifier = modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                KrillionActiveSearchChip(
                    query = trackFilter,
                    onOpenSearch = { showSearchDialog = true },
                    onClear = { trackFilter = "" },
                )
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 84.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(items = filteredTracks, key = { it.uriString }) { trk ->
                        val hasOverride = trk.uriString in database.tagOverrides ||
                            trk.uriString in database.customCoverPaths
                        Surface(
                            modifier = Modifier.fillMaxWidth().clickable { onSelectTrack(trk.uriString) },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                AlbumArtThumb(
                                    track = trk,
                                    size = 44.dp,
                                    customArtPath = database.customCoverPaths[trk.uriString],
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = trk.title,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${trk.artist} • ${trk.album}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (hasOverride) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.padding(end = 6.dp),
                                    ) {
                                        Text(
                                            text = appString(R.string.tag_edited_badge),
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                                Icon(
                                    Icons.Outlined.Edit,
                                    contentDescription = appString(R.string.btn_edit_tags),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
            KrillionFloatingSearchFab(
                hasActiveQuery = trackFilter.isNotBlank(),
                onClick = { showSearchDialog = true },
                modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
            )
        }

        if (showSearchDialog) {
            KrillionSearchDialog(
                query = trackFilter,
                onQueryChange = { trackFilter = it },
                placeholder = appString(R.string.tagging_search_hint),
                onDismiss = { showSearchDialog = false },
            )
        }
        return
    }

    BackHandler { onSelectTrack(null) }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TextButton(onClick = { onSelectTrack(null) }) {
                    Text(appString(R.string.btn_back))
                }
                Text(
                    text = selectedTrack.title,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        run {
            val hasOverride = selectedTrack.uriString in database.tagOverrides ||
                selectedTrack.uriString in database.customCoverPaths
            val manualOverride = TrackTagOverride(
                title = title.trim().ifBlank { null },
                artist = artist.trim().ifBlank { null },
                album = album.trim().ifBlank { null },
                genre = genre.trim().ifBlank { null },
                year = year.toIntOrNull(),
                trackNumber = trackNum.toIntOrNull(),
            )
            val hasManualChanges =
                (manualOverride.title != null && manualOverride.title != selectedTrack.title) ||
                    (manualOverride.artist != null && manualOverride.artist != selectedTrack.artist) ||
                    (manualOverride.album != null && manualOverride.album != selectedTrack.album) ||
                    (manualOverride.genre != null && manualOverride.genre != selectedTrack.genre) ||
                    (manualOverride.year != null && manualOverride.year != selectedTrack.year) ||
                    (manualOverride.trackNumber != null && manualOverride.trackNumber != selectedTrack.trackNumber)

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            AlbumArtThumb(
                                track = selectedTrack,
                                size = 56.dp,
                                customArtPath = database.customCoverPaths[selectedTrack.uriString],
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(selectedTrack.title, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${selectedTrack.folderName} • ${selectedTrack.mimeType.substringAfter('/').uppercase(Locale.US)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (hasOverride) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.padding(top = 4.dp),
                                    ) {
                                        Text(
                                            appString(R.string.tag_edited_badge),
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                if (!searching) {
                                    searching = true
                                    onSearchMusicBrainz(title, artist) { found ->
                                        candidates = found
                                        searching = false
                                    }
                                }
                            },
                            enabled = !searching && title.isNotBlank(),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(appString(R.string.btn_autotag))
                        }

                        if (candidates.isNotEmpty()) {
                            KrillionSectionHeader(title = appString(R.string.tagging_candidates_title))
                            candidates.forEach { match ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        pendingChange = PendingTagChange(
                                            override = TrackTagOverride(
                                                title = match.title.takeIf { it.isNotBlank() },
                                                artist = match.artist.takeIf { it.isNotBlank() },
                                                album = match.album.takeIf { it.isNotBlank() },
                                                genre = match.genre?.takeIf { it.isNotBlank() },
                                                year = match.year,
                                                trackNumber = null,
                                            ),
                                            releaseMbid = match.releaseMbid,
                                            sourceLabel = "MusicBrainz",
                                        )
                                    },
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(match.title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        val metaLine = listOfNotNull(
                                            match.artist.takeIf { it.isNotBlank() },
                                            match.album.takeIf { it.isNotBlank() },
                                            match.year?.toString(),
                                            match.genre?.takeIf { it.isNotBlank() },
                                        ).joinToString(" • ")
                                        Text(metaLine, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                                    }
                                }
                            }
                        }

                        HorizontalDivider()

                        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(appString(R.string.tag_title_label)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = artist, onValueChange = { artist = it }, label = { Text(appString(R.string.tag_artist_label)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = album, onValueChange = { album = it }, label = { Text(appString(R.string.tag_album_label)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = genre, onValueChange = { genre = it }, label = { Text(appString(R.string.tag_genre_label)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = year, onValueChange = { year = it.filter(Char::isDigit) }, label = { Text(appString(R.string.tag_year_label)) }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = trackNum, onValueChange = { trackNum = it.filter(Char::isDigit) }, label = { Text(appString(R.string.tag_number_label)) }, singleLine = true, modifier = Modifier.weight(1f))
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { showResetConfirm = true },
                                enabled = hasOverride,
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(appString(R.string.btn_reset_tags))
                            }
                            Button(
                                onClick = { pendingChange = PendingTagChange(override = manualOverride) },
                                enabled = hasManualChanges,
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(appString(R.string.tagging_apply_btn))
                            }
                        }
                    }
                }
            }
        }
    }

    if (selectedTrack != null) {
        val change = pendingChange
        if (change != null) {
            ConfirmMetadataReplaceDialog(
                current = selectedTrack,
                proposed = change.override,
                hasCoverOption = !change.releaseMbid.isNullOrBlank(),
                sourceLabel = change.sourceLabel,
                appResources = appResources,
                onDismiss = { pendingChange = null },
                onConfirm = { downloadCover ->
                    onApplyOverride(
                        selectedTrack,
                        change.override,
                        if (downloadCover) change.releaseMbid else null,
                    )
                    pendingChange = null
                    candidates = emptyList()
                },
            )
        }

        if (showResetConfirm) {
            AlertDialog(
                onDismissRequest = { showResetConfirm = false },
                title = { Text(appString(R.string.confirm_reset_title)) },
                text = { Text(appString(R.string.confirm_reset_body)) },
                confirmButton = {
                    Button(onClick = { onResetTrackTags(selectedTrack); showResetConfirm = false }) {
                        Text(appString(R.string.btn_reset_tags))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showResetConfirm = false }) { Text(appString(R.string.btn_cancel)) }
                },
            )
        }
    }
}

@Composable
private fun ConfirmMetadataReplaceDialog(
    current: AudioTrackItem,
    proposed: TrackTagOverride,
    hasCoverOption: Boolean,
    sourceLabel: String?,
    appResources: android.content.res.Resources,
    onDismiss: () -> Unit,
    onConfirm: (Boolean) -> Unit,
) {
    var downloadCover by remember(hasCoverOption) { mutableStateOf(hasCoverOption) }
    val diffRows = remember(current, proposed) {
        buildList {
            proposed.title?.takeIf { it != current.title }?.let {
                add(Triple(appResources.getString(R.string.tag_title_label), current.title, it))
            }
            proposed.artist?.takeIf { it != current.artist }?.let {
                add(Triple(appResources.getString(R.string.tag_artist_label), current.artist, it))
            }
            proposed.album?.takeIf { it != current.album }?.let {
                add(Triple(appResources.getString(R.string.tag_album_label), current.album, it))
            }
            proposed.genre?.takeIf { it != current.genre }?.let {
                add(Triple(appResources.getString(R.string.tag_genre_label), current.genre.ifBlank { "-" }, it))
            }
            proposed.year?.takeIf { it > 0 && it != current.year }?.let {
                add(Triple(appResources.getString(R.string.tag_year_label), if (current.year > 0) current.year.toString() else "-", it.toString()))
            }
            proposed.trackNumber?.takeIf { it > 0 && it != current.trackNumber }?.let {
                add(Triple(appResources.getString(R.string.tag_number_label), if (current.trackNumber > 0) current.trackNumber.toString() else "-", it.toString()))
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (!sourceLabel.isNullOrBlank()) {
                    "${appString(R.string.confirm_replace_title)} ($sourceLabel)"
                } else {
                    appString(R.string.confirm_replace_title)
                },
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(appString(R.string.confirm_replace_body), style = MaterialTheme.typography.bodySmall)
                diffRows.forEach { (field, oldVal, newVal) ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text(field, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            Text(
                                text = "$oldVal  ->  $newVal",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
                if (hasCoverOption) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().clickable { downloadCover = !downloadCover },
                    ) {
                        Checkbox(checked = downloadCover, onCheckedChange = { downloadCover = it })
                        Text(appString(R.string.confirm_download_cover), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(downloadCover) },
                enabled = diffRows.isNotEmpty() || (hasCoverOption && downloadCover),
            ) {
                Text(appString(R.string.confirm_replace_btn))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(appString(R.string.btn_cancel)) }
        },
    )
}

@Composable
private fun PickPlaylistDialog(
    playlists: List<com.krillion.music.model.MusicPlaylist>,
    onDismiss: () -> Unit,
    onPick: (com.krillion.music.model.MusicPlaylist) -> Unit,
    onCreateAndAdd: (String) -> Unit,
) {
    var newName by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(appString(R.string.dialog_pick_playlist)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                playlists.forEach { pl ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth().clickable { onPick(pl) },
                    ) {
                        Text(pl.name, modifier = Modifier.padding(12.dp), fontWeight = FontWeight.Medium)
                    }
                }
                KrillionActionInputBar(
                    value = newName,
                    onValueChange = { newName = it },
                    placeholder = appString(R.string.hint_playlist_name),
                    actionContentDescription = appString(R.string.btn_new_playlist),
                    onSubmit = { onCreateAndAdd(newName.trim()) },
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(appString(R.string.btn_cancel)) }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DspScreen(
    database: MusicDatabase,
    pipelineInfo: AudioPipelineInfo?,
    currentTrack: AudioTrackItem?,
    onSetHiResEnabled: (Boolean) -> Unit,
    onSetBitPerfect: (Boolean) -> Unit,
    onSetReplayGain: (Boolean) -> Unit,
    onSetLimiter: (Boolean) -> Unit,
    onSetCrossfeed: (Boolean) -> Unit,
    onSetDither: (Boolean) -> Unit,
    onSetIrEnabled: (Boolean) -> Unit,
    onSetDopEnabled: (Boolean) -> Unit,
    onScanReplayGain: (AudioTrackItem) -> Unit,
    onSetPreampDb: (Float) -> Unit,
    onSetBalance: (Float) -> Unit,
    onSetEnabled: (Boolean) -> Unit,
    onSelectPreset: (EqPresetId) -> Unit,
    onSetBand10Db: (Int, Float) -> Unit,
    onSetBass: (Int) -> Unit,
    onClearAutoEq: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val appResources = LocalAppResources.current
    val bandLabels = remember {
        listOf("31 Hz", "62 Hz", "125 Hz", "250 Hz", "500 Hz", "1 kHz", "2 kHz", "4 kHz", "8 kHz", "16 kHz")
    }
    LazyColumn(modifier = modifier, contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(appString(R.string.signal_path_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    if (pipelineInfo != null) {
                        SignalPathBadge(info = pipelineInfo)
                    } else {
                        Text(appString(R.string.signal_path_idle), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        item {
            KrillionSectionHeader(title = appString(R.string.section_hires_engine))
            SwitchSettingRow(
                title = appString(R.string.hires_enable_label),
                subtitle = appString(R.string.hires_enable_sub),
                checked = database.hiResEngineEnabled,
                onCheckedChange = onSetHiResEnabled,
            )
            SwitchSettingRow(
                title = appString(R.string.bit_perfect_label),
                subtitle = appString(R.string.bit_perfect_sub),
                checked = database.bitPerfectUsbDac,
                onCheckedChange = onSetBitPerfect,
            )
            SwitchSettingRow(
                title = appString(R.string.replaygain_label),
                subtitle = appString(R.string.replaygain_sub),
                checked = database.replayGainEnabled,
                onCheckedChange = onSetReplayGain,
            )
            SwitchSettingRow(
                title = appString(R.string.limiter_label),
                subtitle = appString(R.string.limiter_sub),
                checked = database.limiterEnabled,
                onCheckedChange = onSetLimiter,
            )
            SwitchSettingRow(
                title = appString(R.string.crossfeed_label),
                subtitle = appString(R.string.crossfeed_sub),
                checked = database.crossfeedEnabled,
                onCheckedChange = onSetCrossfeed,
            )
            SwitchSettingRow(
                title = appString(R.string.dither_label),
                subtitle = appString(R.string.dither_sub),
                checked = database.ditherEnabled,
                onCheckedChange = onSetDither,
            )
            SwitchSettingRow(
                title = appString(R.string.ir_label),
                subtitle = if (database.irTaps.isNotEmpty()) {
                    appResources.getString(R.string.ir_active_fmt, database.irName.ifBlank { "IR.wav" }, database.irTaps.size)
                } else {
                    appString(R.string.ir_sub_empty)
                },
                checked = database.irEnabled && database.irTaps.isNotEmpty(),
                onCheckedChange = onSetIrEnabled,
            )
            if (currentTrack != null) {
                OutlinedButton(
                    onClick = { onScanReplayGain(currentTrack) },
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                ) {
                    Text(appString(R.string.btn_scan_rg))
                }
            }
            val context = LocalContext.current
            var usbDacRefresh by remember { mutableStateOf(0) }
            val usbDacs = remember(usbDacRefresh) { UsbAudioDriver.findUsbAudioDacs(context) }
            Spacer(modifier = Modifier.height(6.dp))
            SwitchSettingRow(
                title = appString(R.string.dop_label),
                subtitle = appString(R.string.dop_sub),
                checked = database.dopOutputEnabled,
                onCheckedChange = onSetDopEnabled,
            )
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = appResources.getString(
                                R.string.native_audio_status_fmt,
                                if (KrillionNativeAudio.isLoaded) "NDK OK" else "Fallback",
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = if (usbDacs.isEmpty()) {
                                appString(R.string.usb_dac_none)
                            } else {
                                usbDacs.joinToString(", ") { it.productName }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = { usbDacRefresh++ }) {
                        Icon(Icons.Outlined.Refresh, contentDescription = null)
                    }
                }
            }
        }
        item {
            val balText = when {
                database.balance < -0.02f -> String.format(Locale.US, "L %.0f%%", -database.balance * 100f)
                database.balance > 0.02f -> String.format(Locale.US, "R %.0f%%", database.balance * 100f)
                else -> appString(R.string.balance_center)
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                KrillionValueStepper(
                    label = appString(R.string.preamp_label),
                    valueText = String.format(Locale.US, "%+.1f dB", database.preampDb),
                    isHighlighted = kotlin.math.abs(database.preampDb) > 0.05f,
                    onDecrement = { onSetPreampDb((database.preampDb - 0.5f).coerceIn(-12f, 12f)) },
                    onIncrement = { onSetPreampDb((database.preampDb + 0.5f).coerceIn(-12f, 12f)) },
                    onReset = { onSetPreampDb(0f) },
                    modifier = Modifier.fillMaxWidth(),
                )
                KrillionValueStepper(
                    label = appString(R.string.balance_label),
                    valueText = balText,
                    isHighlighted = kotlin.math.abs(database.balance) > 0.02f,
                    onDecrement = { onSetBalance((database.balance - 0.05f).coerceIn(-1f, 1f)) },
                    onIncrement = { onSetBalance((database.balance + 0.05f).coerceIn(-1f, 1f)) },
                    onReset = { onSetBalance(0f) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(appString(R.string.eq_enable_label), fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Switch(checked = database.eqEnabled, onCheckedChange = onSetEnabled)
            }
            if (database.parametricBands.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Text(
                            text = appResources.getString(
                                R.string.autoeq_active_fmt,
                                database.autoEqName.ifBlank { "AutoEQ" },
                                database.parametricBands.size,
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                    TextButton(onClick = onClearAutoEq) {
                        Text(appString(R.string.btn_clear_autoeq))
                    }
                }
            }
        }
        item {
            KrillionDropdownSelector(
                items = EqPresetId.entries,
                selectedItem = database.eqPreset,
                itemLabel = { preset ->
                    val labelRes = when (preset) {
                        EqPresetId.FLAT -> R.string.preset_flat
                        EqPresetId.BASS_BOOST -> R.string.preset_bass
                        EqPresetId.VOCAL -> R.string.preset_vocal
                        EqPresetId.ROCK -> R.string.preset_rock
                        EqPresetId.ACOUSTIC -> R.string.preset_acoustic
                        EqPresetId.HARMAN -> R.string.preset_harman
                        EqPresetId.CUSTOM -> R.string.preset_custom
                    }
                    appString(labelRes)
                },
                onSelect = onSelectPreset,
                leadingIcon = Icons.Outlined.Equalizer,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (row in 0 until 5) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        for (col in 0..1) {
                            val idx = row * 2 + col
                            val valueDb = database.customEq10BandsDb.getOrElse(idx) { 0f }
                            KrillionValueStepper(
                                label = bandLabels[idx],
                                valueText = String.format(Locale.US, "%+.1f", valueDb),
                                isHighlighted = kotlin.math.abs(valueDb) > 0.05f,
                                onDecrement = { onSetBand10Db(idx, (valueDb - 0.5f).coerceIn(-12f, 12f)) },
                                onIncrement = { onSetBand10Db(idx, (valueDb + 0.5f).coerceIn(-12f, 12f)) },
                                onReset = { onSetBand10Db(idx, 0f) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
        item {
            KrillionValueStepper(
                label = appString(R.string.eq_bass_label, database.bassBoostStrength / 10).substringBefore(" ("),
                valueText = "${database.bassBoostStrength / 10}%",
                isHighlighted = database.bassBoostStrength > 0,
                onDecrement = { onSetBass((database.bassBoostStrength - 50).coerceIn(0, 1000)) },
                onIncrement = { onSetBass((database.bassBoostStrength + 50).coerceIn(0, 1000)) },
                onReset = { onSetBass(0) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun SignalPathBadge(info: AudioPipelineInfo) {
    val codec = info.mimeType.substringAfter('/').uppercase(Locale.US)
    val khz = String.format(Locale.US, "%.1f kHz", info.sampleRateHz / 1000f)
    val rgPart = info.replayGainDb?.let { String.format(Locale.US, " • RG %+.1f dB", it) }.orEmpty()
    val text = "${info.engineLabel} • $codec • $khz • ${info.bitDepth}-bit$rgPart"
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (info.bitPerfectActive) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.primaryContainer,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = if (info.bitPerfectActive) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun SwitchSettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

private fun formatTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return String.format(Locale.US, "%d:%02d", min, sec)
}
