package com.krillion.music.ui

import com.krillion.core.designsystem.components.KrillionPlaybackSlider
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
import com.krillion.music.*
import com.krillion.music.R

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun NowPlayingScreen(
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
    isFetchingLyrics: Boolean,
    onAutoFetchLyrics: (AudioTrackItem) -> Unit,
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
    val plainLines = remember(rawLrc, parsedLrc) {
        if (parsedLrc.isNotEmpty() || rawLrc.isBlank()) emptyList()
        else rawLrc.lines().map { it.trim() }.filter { it.isNotEmpty() }
    }
    val activeLineIdx = remember(parsedLrc, positionMs) { LrcParser.findActiveLineIndex(parsedLrc, positionMs) }
    val artLyricsPager = rememberPagerState(initialPage = 0, pageCount = { 2 })
    val lyricsListState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var showEditLrc by remember { mutableStateOf(false) }
    var speedText by remember(playbackSpeed) { mutableStateOf(String.format(Locale.US, "%.2f", playbackSpeed)) }
    var sleepText by remember { mutableStateOf("") }

    // Busca letra online automaticamente uma vez por faixa quando não há letra em cache
    LaunchedEffect(track.uriString, database.autoFetchLyricsOnline) {
        if (database.autoFetchLyricsOnline && rawLrc.isBlank()) {
            onAutoFetchLyrics(track)
        }
    }

    // Auto-scroll suave acompanhando o verso sincronizado atual
    LaunchedEffect(activeLineIdx, parsedLrc.size) {
        if (parsedLrc.isNotEmpty() && activeLineIdx >= 0) {
            lyricsListState.animateScrollToItem((activeLineIdx - 1).coerceAtLeast(0))
        }
    }

    val total = durationMs.coerceAtLeast(track.durationMs).coerceAtLeast(1L)
    val frac = (positionMs.toFloat() / total.toFloat()).coerceIn(0f, 1f)
    val minsLeft = sleepDeadlineMs?.let { ((it - System.currentTimeMillis()) / 60_000L).coerceAtLeast(1L).toInt() }

    // Tela de player diretamente sobre o fundo preto AMOLED puro, tudo centralizado horizontalmente
    LazyColumn(
        modifier = modifier.background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Estilo Spotify: deslize para o lado na capa do álbum para abrir as letras ao vivo
                HorizontalPager(
                    state = artLyricsPager,
                    modifier = Modifier.fillMaxWidth().height(294.dp),
                ) { page ->
                    if (page == 0) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            AlbumArtThumb(
                                track = track,
                                size = 286.dp,
                                cornerRadius = 18.dp,
                                customArtPath = database.customCoverPaths[track.uriString],
                            )
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                            modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp),
                        ) {
                            Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = appString(R.string.section_lyrics),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = { onFetchLrcOnline(track) },
                                            enabled = !isFetchingLyrics,
                                            modifier = Modifier.size(34.dp),
                                        ) {
                                            Icon(
                                                Icons.Outlined.Refresh,
                                                contentDescription = appString(R.string.btn_fetch_lrc),
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                        IconButton(
                                            onClick = { showEditLrc = true },
                                            modifier = Modifier.size(34.dp),
                                        ) {
                                            Icon(
                                                Icons.Outlined.Edit,
                                                contentDescription = appString(R.string.btn_edit_lrc),
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                    when {
                                        isFetchingLyrics && rawLrc.isBlank() -> {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(vertical = 12.dp),
                                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                            ) {
                                                listOf(0.72f, 0.88f, 0.62f, 0.80f, 0.56f, 0.76f).forEach { frac ->
                                                    KrillionSkeletonBox(
                                                        modifier = Modifier
                                                            .fillMaxWidth(frac)
                                                            .height(16.dp),
                                                    )
                                                }
                                                Text(
                                                    text = appString(R.string.msg_lyrics_searching),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                        parsedLrc.isNotEmpty() -> {
                                            LazyColumn(
                                                state = lyricsListState,
                                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                                contentPadding = PaddingValues(vertical = 8.dp),
                                                modifier = Modifier.fillMaxSize(),
                                            ) {
                                                items(
                                                    items = parsedLrc.withIndex().toList(),
                                                    key = { "${it.index}_${it.value.timeMs}" },
                                                ) { (idx, line) ->
                                                    val active = idx == activeLineIdx
                                                    Text(
                                                        text = line.text,
                                                        style = if (active) {
                                                            MaterialTheme.typography.titleMedium
                                                        } else {
                                                            MaterialTheme.typography.bodyMedium
                                                        },
                                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                                        color = if (active) {
                                                            MaterialTheme.colorScheme.primary
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurfaceVariant
                                                        },
                                                        textAlign = TextAlign.Center,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .clickable { onSeekTo(line.timeMs) }
                                                            .padding(horizontal = 6.dp, vertical = 4.dp),
                                                    )
                                                }
                                            }
                                        }
                                        plainLines.isNotEmpty() -> {
                                            LazyColumn(
                                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                                contentPadding = PaddingValues(vertical = 6.dp),
                                                modifier = Modifier.fillMaxSize(),
                                            ) {
                                                items(items = plainLines) { line ->
                                                    Text(
                                                        text = line,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        textAlign = TextAlign.Center,
                                                        modifier = Modifier.fillMaxWidth(),
                                                    )
                                                }
                                            }
                                        }
                                        else -> {
                                            Column(
                                                modifier = Modifier.align(Alignment.Center),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                Text(
                                                    text = appString(R.string.lyrics_empty),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    textAlign = TextAlign.Center,
                                                )
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    Button(onClick = { onFetchLrcOnline(track) }) {
                                                        Text(appString(R.string.btn_fetch_lrc))
                                                    }
                                                    TextButton(onClick = { showEditLrc = true }) {
                                                        Text(appString(R.string.btn_edit_lrc))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                // Indicador clicável de capa / letras para descobrir o swipe imediatamente
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(2) { idx ->
                        val active = artLyricsPager.currentPage == idx
                        Box(
                            modifier = Modifier
                                .height(6.dp)
                                .width(if (active) 22.dp else 6.dp)
                                .clip(CircleShape)
                                .background(
                                    if (active) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                )
                                .clickable { scope.launch { artLyricsPager.animateScrollToPage(idx) } },
                        )
                    }
                    Text(
                        text = appString(R.string.lyrics_swipe_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.clickable {
                            val nextPage = if (artLyricsPager.currentPage == 0) 1 else 0
                            scope.launch { artLyricsPager.animateScrollToPage(nextPage) }
                        },
                    )
                }
                Text(
                    track.title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "${track.artist} • ${track.album}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (pipelineInfo != null) {
                    SignalPathBadge(info = pipelineInfo)
                }

                val waveformBars = remember(track.uriString) {
                    SmartPlaylistEngine.buildWaveformBars(track.uriString, barCount = 48)
                }
                OceanShrimpSpectrogram(
                    bars = waveformBars,
                    progressFraction = frac,
                    isPlaying = isPlaying,
                    onSeekFraction = { next -> onSeekTo((next * total).toLong()) },
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                )

                androidx.compose.runtime.key(track.uriString) {
                    KrillionPlaybackSlider(positionMs, total, onSeekTo, Modifier.fillMaxWidth(), if (isPlaying) 150 else 0)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(formatTime(positionMs), style = MaterialTheme.typography.labelSmall)
                    Text(formatTime(total), style = MaterialTheme.typography.labelSmall)
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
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
                    IconButton(onClick = { onStepQueue(-1) }) { Icon(Icons.Outlined.SkipPrevious, contentDescription = appString(R.string.cd_prev), modifier = Modifier.size(30.dp)) }
                    // Botão Play/Pause quadrado com bordas arredondadas
                    Surface(
                        onClick = onTogglePlayPause,
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(64.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                if (isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                                contentDescription = appString(if (isPlaying) R.string.cd_pause else R.string.cd_play),
                                modifier = Modifier.size(34.dp),
                            )
                        }
                    }
                    IconButton(onClick = { onStepQueue(1) }) { Icon(Icons.Outlined.SkipNext, contentDescription = appString(R.string.cd_next), modifier = Modifier.size(30.dp)) }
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

        // Grupo secundário com ferramentas de reprodução (A-B Loop, Velocidade, Sleep)
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp),
                ) {
                    // Linha 1: A-B Loop
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("A-B Loop", fontWeight = FontWeight.Medium, modifier = Modifier.width(86.dp))
                        OutlinedButton(onClick = { onSetAbRange(positionMs, abPointBMs) }, modifier = Modifier.weight(1f)) {
                            Text(if (abPointAMs != null) "A ${formatTime(abPointAMs)}" else appString(R.string.btn_set_a), maxLines = 1)
                        }
                        OutlinedButton(onClick = { onSetAbRange(abPointAMs ?: 0L, positionMs) }, modifier = Modifier.weight(1f)) {
                            Text(if (abPointBMs != null) "B ${formatTime(abPointBMs)}" else appString(R.string.btn_set_b), maxLines = 1)
                        }
                        if (abPointAMs != null || abPointBMs != null) {
                            TextButton(onClick = { onSetAbRange(null, null) }) { Text(appString(R.string.btn_clear_ab)) }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    // Linha 2: Velocidade direta
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(appString(R.string.label_speed_input), fontWeight = FontWeight.Medium, modifier = Modifier.width(86.dp))
                        KrillionDirectNumberInput(
                            value = speedText,
                            onValueChange = { speedText = it },
                            label = "0.25 - 4.0",
                            suffix = "x",
                            allowDecimal = true,
                            onApply = {
                                val parsed = speedText.replace(',', '.').toFloatOrNull()?.coerceIn(0.25f, 4.0f) ?: 1.0f
                                speedText = String.format(Locale.US, "%.2f", parsed)
                                onSetSpeed(parsed)
                            },
                            modifier = Modifier.weight(1f),
                        )
                        Button(
                            onClick = {
                                val parsed = speedText.replace(',', '.').toFloatOrNull()?.coerceIn(0.25f, 4.0f) ?: 1.0f
                                speedText = String.format(Locale.US, "%.2f", parsed)
                                onSetSpeed(parsed)
                            },
                        ) { Text(appString(R.string.btn_apply)) }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    // Linha 3: Sleep Timer com valor customizado direto
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (minsLeft != null) "Sleep (${minsLeft}m)" else appString(R.string.label_sleep),
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.width(86.dp),
                        )
                        KrillionDirectNumberInput(
                            value = sleepText,
                            onValueChange = { sleepText = it.filter(Char::isDigit).take(4) },
                            label = appString(R.string.label_sleep_minutes),
                            suffix = "m",
                            onApply = {
                                val m = sleepText.toIntOrNull() ?: 0
                                onSetSleepMinutes(m)
                            },
                            modifier = Modifier.weight(1f),
                        )
                        if (minsLeft != null) {
                            OutlinedButton(onClick = { onSetSleepMinutes(0); sleepText = "" }) {
                                Text(appString(R.string.btn_stop_timer))
                            }
                        } else {
                            Button(
                                enabled = (sleepText.toIntOrNull() ?: 0) > 0,
                                onClick = { onSetSleepMinutes(sleepText.toIntOrNull() ?: 0) },
                            ) { Text(appString(R.string.btn_apply)) }
                        }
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
