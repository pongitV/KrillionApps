package com.krillion.music

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.krillion.core.common.KrillionViewPrefsRepository
import com.krillion.core.designsystem.app.KrillionActivity
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.music.data.MusicLibraryLoader
import com.krillion.music.data.MusicRepository
import com.krillion.music.dsp.DspConfig
import com.krillion.music.model.AbRepeatEngine
import com.krillion.music.model.AudioTrackItem
import com.krillion.music.model.MusicFolderFilter
import com.krillion.music.model.PlaybackOrderEngine
import com.krillion.music.model.RepeatMode
import com.krillion.music.model.ReplayGainMode
import com.krillion.music.model.TrackMetadataResolver
import com.krillion.music.model.TrueShuffleDeck
import com.krillion.music.service.MusicPlaybackController
import kotlinx.coroutines.delay

/**
 * Activity principal do Krillion Music conectada ao MusicPlaybackController (ForegroundService + MediaSession).
 */
class MainActivity : KrillionActivity() {
    private var incomingAudioUri by mutableStateOf<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        extractAudioUri(intent)?.let { incomingAudioUri = it }
        super.onCreate(savedInstanceState)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        extractAudioUri(intent)?.let { incomingAudioUri = it }
    }

    private fun extractAudioUri(intent: Intent?): Uri? {
        if (intent?.action != Intent.ACTION_VIEW) return null
        return intent.data
    }

    private fun queryDisplayName(uri: Uri): String {
        val fromResolver = runCatching {
            contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull()
        return fromResolver?.takeIf { it.isNotBlank() }
            ?: uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
            ?: "Audio"
    }

    @Composable
    override fun KrillionContent(
        appState: KrillionAppState,
        hostContent: @Composable (@Composable () -> Unit) -> Unit,
    ) {
        val viewModel: MusicViewModel = viewModel()
        val repository = viewModel.repository
        val viewPrefsRepo = viewModel.viewPrefsRepo
        val initialViewPrefs = remember { viewPrefsRepo.load() }
        val shuffleDeck = viewModel.shuffleDeck
        val db by viewModel.database.collectAsStateWithLifecycle()
        val pipelineInfo by MusicPlaybackController.pipelineInfo.collectAsStateWithLifecycle()
        val currentTrack by MusicPlaybackController.currentTrack.collectAsStateWithLifecycle()
        val isPlaying by MusicPlaybackController.isPlaying.collectAsStateWithLifecycle()
        val positionMs by MusicPlaybackController.positionMs.collectAsStateWithLifecycle()
        val durationMs by MusicPlaybackController.durationMs.collectAsStateWithLifecycle()

        var selectedTab by rememberSaveable {
            mutableStateOf(
                runCatching { MusicTab.valueOf(initialViewPrefs.selectedTabName.orEmpty()) }
                    .getOrDefault(MusicTab.LIBRARY),
            )
        }
        var selectedFilterId by rememberSaveable { mutableStateOf(initialViewPrefs.selectedFilterId) }
        var searchQuery by rememberSaveable { mutableStateOf("") }
        var showSettingsScreen by rememberSaveable { mutableStateOf(false) }

        val rawTracks by viewModel.rawTracks.collectAsStateWithLifecycle()
        var hasPermission by remember { mutableStateOf(checkAudioPerm()) }
        var refreshNonce by remember { mutableIntStateOf(0) }

        var playbackSpeed by rememberSaveable { mutableFloatStateOf(1f) }
        var abPointAMs by rememberSaveable { mutableStateOf<Long?>(null) }
        var abPointBMs by rememberSaveable { mutableStateOf<Long?>(null) }
        var sleepDeadlineMs by rememberSaveable { mutableStateOf<Long?>(null) }
        var activePlaybackUris by remember { mutableStateOf<List<String>>(emptyList()) }

        val allDiscoveredTracks = remember(rawTracks, db.tagOverrides) {
            rawTracks.map { TrackMetadataResolver.applyOverride(it, db.tagOverrides[it.uriString]) }
        }
        val tracks = remember(allDiscoveredTracks, db.includedFolderPaths, db.folderFilterCustomized) {
            MusicFolderFilter.filterTracksByFolders(allDiscoveredTracks, db)
        }

        // Sempre navega pela lista ativa ou por toda a biblioteca (sem travar em uma queue antiga)
        fun resolveNavigationUris(): List<String> {
            val validIds = tracks.mapTo(HashSet()) { it.uriString }
            val active = activePlaybackUris.filter { it in validIds }
            return if (active.size > 1) active else tracks.map { it.uriString }
        }

        LaunchedEffect(Unit) {
            MusicPlaybackController.attachContext(applicationContext)
        }

        LaunchedEffect(hasPermission, refreshNonce) {
            viewModel.refreshLibrary(hasPermission)
        }

        LaunchedEffect(currentTrack?.uriString, db.tagOverrides) {
            val active = currentTrack ?: return@LaunchedEffect
            tracks.firstOrNull { it.uriString == active.uriString }?.let { resolved ->
                if (resolved != active) MusicPlaybackController.updateCurrentTrackMetadata(resolved)
            }
        }

        fun computeEffectiveReplayGain(track: AudioTrackItem?): Float {
            if (track == null) return 0f
            return when (db.replayGainMode) {
                ReplayGainMode.UNIVERSAL -> db.universalReplayGainDb
                ReplayGainMode.TRACK -> db.scannedReplayGainDb[track.uriString] ?: 0f
                ReplayGainMode.ALBUM -> {
                    val albumKey = track.album.trim().lowercase()
                    val albumTracks = tracks.filter { it.album.trim().lowercase() == albumKey }
                    val albumGains = albumTracks.mapNotNull { db.scannedReplayGainDb[it.uriString] }
                    if (albumGains.isNotEmpty()) albumGains.average().toFloat() else (db.scannedReplayGainDb[track.uriString] ?: 0f)
                }
            }
        }

        LaunchedEffect(
            db.eqEnabled,
            db.customEqBandsMb,
            db.customEq10BandsDb,
            db.parametricBands,
            db.preampDb,
            db.replayGainEnabled,
            db.replayGainMode,
            db.universalReplayGainDb,
            db.balance,
            db.crossfeedEnabled,
            db.limiterEnabled,
            db.ditherEnabled,
            db.irEnabled,
            db.irTaps,
            db.scannedReplayGainDb,
            currentTrack?.uriString,
            db.bitPerfectUsbDac,
            pipelineInfo?.bitPerfectActive,
        ) {
            MusicPlaybackController.player.updateEffects(db.eqEnabled, db.customEqBandsMb, 0)
            val effectiveRg = computeEffectiveReplayGain(currentTrack)
            MusicPlaybackController.player.updateDspConfig(
                DspConfig(
                    enabled = true,
                    eqEnabled = db.eqEnabled,
                    bands10Db = db.customEq10BandsDb,
                    parametricBands = db.parametricBands,
                    preampDb = db.preampDb,
                    replayGainDb = effectiveRg,
                    replayGainEnabled = db.replayGainEnabled,
                    balance = db.balance,
                    crossfeedEnabled = db.crossfeedEnabled,
                    limiterEnabled = db.limiterEnabled,
                    ditherEnabled = db.ditherEnabled,
                    irEnabled = db.irEnabled,
                    irTaps = db.irTaps,
                    bypassForBitPerfect = pipelineInfo?.bitPerfectActive == true,
                ),
            )
        }

        fun playTrack(item: AudioTrackItem) {
            val savedStart = db.savedPositionsMs[item.uriString] ?: 0L
            abPointAMs = null
            abPointBMs = null
            MusicPlaybackController.play(
                context = applicationContext,
                track = item,
                startPositionMs = savedStart,
                speed = playbackSpeed,
                hiResEnabled = db.hiResEngineEnabled,
                bitPerfectUsbDac = db.bitPerfectUsbDac,
                dspConfig = DspConfig(
                    enabled = true,
                    eqEnabled = db.eqEnabled,
                    bands10Db = db.customEq10BandsDb,
                    parametricBands = db.parametricBands,
                    preampDb = db.preampDb,
                    replayGainDb = computeEffectiveReplayGain(item),
                    replayGainEnabled = db.replayGainEnabled,
                    balance = db.balance,
                    crossfeedEnabled = db.crossfeedEnabled,
                    limiterEnabled = db.limiterEnabled,
                    ditherEnabled = db.ditherEnabled,
                    irEnabled = db.irEnabled,
                    irTaps = db.irTaps,
                ),
                eqEnabled = db.eqEnabled,
                bandsMb = db.customEqBandsMb,
                bassStrength = 0,
                nextUriProvider = {
                    val curDb = repository.database.value
                    val uris = resolveNavigationUris()
                    val curUri = MusicPlaybackController.currentTrack.value?.uriString ?: item.uriString
                    if (curDb.repeatMode == RepeatMode.ONE) {
                        curUri
                    } else if (curDb.shuffleEnabled) {
                        shuffleDeck.nextUri(uris, curUri, repeatAll = curDb.repeatMode == RepeatMode.ALL)
                    } else {
                        val idx = uris.indexOf(curUri)
                        PlaybackOrderEngine.resolveNextIndex(
                            currentIndex = idx,
                            size = uris.size,
                            repeatMode = curDb.repeatMode,
                            shuffleEnabled = false,
                        )?.let { uris.getOrNull(it) }
                    }
                },
                onGaplessAdvance = { nextUri ->
                    abPointAMs = null
                    abPointBMs = null
                    tracks.firstOrNull { it.uriString == nextUri }
                },
                onCompletion = {
                    val curDb = repository.database.value
                    val uris = resolveNavigationUris()
                    val nextUri = if (curDb.repeatMode == RepeatMode.ONE) {
                        item.uriString
                    } else if (curDb.shuffleEnabled) {
                        shuffleDeck.nextUri(uris, item.uriString, repeatAll = curDb.repeatMode == RepeatMode.ALL)
                    } else {
                        val idx = uris.indexOf(item.uriString)
                        PlaybackOrderEngine.resolveNextIndex(
                            currentIndex = idx,
                            size = uris.size,
                            repeatMode = curDb.repeatMode,
                            shuffleEnabled = false,
                        )?.let { uris.getOrNull(it) }
                    }
                    val nextItem = nextUri?.let { u -> tracks.firstOrNull { it.uriString == u } }
                    if (nextItem != null) {
                        playTrack(nextItem)
                    } else {
                        MusicPlaybackController.stopPlayback()
                    }
                },
            )
        }

        fun stepQueue(delta: Int) {
            val curDb = repository.database.value
            val uris = resolveNavigationUris()
            if (uris.isEmpty()) return
            val curUri = MusicPlaybackController.currentTrack.value?.uriString
            val targetUri = if (curDb.shuffleEnabled) {
                if (delta >= 0) shuffleDeck.nextUri(uris, curUri, repeatAll = true)
                else shuffleDeck.previousUri(uris, curUri)
            } else {
                val idx = uris.indexOf(curUri)
                val targetIdx = if (idx < 0) 0 else (idx + delta).mod(uris.size)
                uris.getOrNull(targetIdx)
            }
            if (targetUri != null) {
                tracks.firstOrNull { it.uriString == targetUri }?.let(::playTrack)
            }
        }

        LaunchedEffect(tracks, activePlaybackUris, db.repeatMode, db.shuffleEnabled) {
            MusicPlaybackController.onStepNext = { stepQueue(1) }
            MusicPlaybackController.onStepPrevious = { stepQueue(-1) }
        }

        LaunchedEffect(incomingAudioUri) {
            val uri = incomingAudioUri ?: return@LaunchedEffect
            incomingAudioUri = null
            val displayName = queryDisplayName(uri)
            val title = displayName.substringBeforeLast('.').ifBlank { displayName }
            val item = AudioTrackItem(
                uriString = uri.toString(),
                title = title,
                artist = "Local File",
                album = "Opened",
                folderName = "Opened",
                durationMs = 0L,
                sizeBytes = 0L,
                mimeType = contentResolver.getType(uri).orEmpty().ifBlank { "audio/*" },
            )
            viewModel.addSafTrack(item)
            activePlaybackUris = emptyList()
            playTrack(TrackMetadataResolver.applyOverride(item, db.tagOverrides[item.uriString]))
            selectedTab = MusicTab.NOW_PLAYING
        }

        LaunchedEffect(isPlaying, abPointAMs, abPointBMs, sleepDeadlineMs) {
            while (isPlaying) {
                delay(if (abPointBMs != null) 50L else 150L)
                MusicPlaybackController.syncPlaybackMetrics()
                val pos = MusicPlaybackController.positionMs.value
                if (AbRepeatEngine.shouldLoopBack(pos, abPointAMs, abPointBMs)) {
                    MusicPlaybackController.seekTo(abPointAMs ?: 0L)
                }
                val deadline = sleepDeadlineMs
                if (deadline != null && System.currentTimeMillis() >= deadline) {
                    MusicPlaybackController.pauseIfPlaying()
                    sleepDeadlineMs = null
                }
            }
        }

        hostContent {
            MusicApp(
                appState = appState,
                database = db,
                tracks = tracks,
                allDiscoveredTracks = allDiscoveredTracks,
                hasAudioPermission = hasPermission,
                onPermissionResult = { granted ->
                    hasPermission = granted
                    if (granted) refreshNonce++
                },
                onAddSafTrack = { item ->
                    viewModel.addSafTrack(item)
                    activePlaybackUris = emptyList()
                    playTrack(TrackMetadataResolver.applyOverride(item, db.tagOverrides[item.uriString]))
                    selectedTab = MusicTab.NOW_PLAYING
                },
                onMergeLanTracks = viewModel::mergeLanTracks,
                selectedTab = selectedTab,
                onSelectTab = {
                    selectedTab = it
                    viewPrefsRepo.saveTab(it.name)
                },
                selectedFilterId = selectedFilterId,
                onSelectFilter = {
                    selectedFilterId = it
                    viewPrefsRepo.saveFilterId(it)
                },
                viewPrefsRepo = viewPrefsRepo,
                searchQuery = searchQuery,
                onSearchQueryChange = { searchQuery = it },
                showSettingsScreen = showSettingsScreen,
                onShowSettingsScreen = { showSettingsScreen = it },
                currentTrackUri = currentTrack?.uriString,
                pipelineInfo = pipelineInfo,
                isPlaying = isPlaying,
                positionMs = positionMs,
                durationMs = durationMs,
                playbackSpeed = playbackSpeed,
                abPointAMs = abPointAMs,
                abPointBMs = abPointBMs,
                sleepDeadlineMs = sleepDeadlineMs,
                onPlayTrack = {
                    activePlaybackUris = tracks.map { t -> t.uriString }
                    playTrack(it)
                },
                onPlayTrackList = { uris, startUri ->
                    if (uris.isNotEmpty()) {
                        activePlaybackUris = uris
                        val first = tracks.firstOrNull { it.uriString == (startUri ?: uris.first()) }
                        if (first != null) {
                            playTrack(first)
                            selectedTab = MusicTab.NOW_PLAYING
                        }
                    }
                },
                onTogglePlayPause = { MusicPlaybackController.togglePlayPause() },
                onSeekTo = { ms -> MusicPlaybackController.seekTo(ms) },
                onSetSpeed = { sp ->
                    playbackSpeed = sp
                    MusicPlaybackController.player.applySpeed(sp)
                },
                onSetAbRange = { a, b ->
                    abPointAMs = a
                    abPointBMs = b
                },
                onSetSleepMinutes = { mins ->
                    sleepDeadlineMs = if (mins <= 0) null else System.currentTimeMillis() + (mins * 60_000L)
                },
                onStepQueue = ::stepQueue,
                onRefresh = {
                    hasPermission = checkAudioPerm()
                    refreshNonce++
                },
                repository = repository,
            )
        }
    }

    private fun checkAudioPerm(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_AUDIO) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
        }
    }
}
