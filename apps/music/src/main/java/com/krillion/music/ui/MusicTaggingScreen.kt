package com.krillion.music.ui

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
import com.krillion.core.designsystem.components.krillionListPaddingWithDock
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

internal data class PendingTagChange(
    val override: TrackTagOverride,
    val releaseMbid: String? = null,
    val sourceLabel: String? = null,
    val artworkUrl: String? = null,
)

@Composable
internal fun TaggingScreen(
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
        val y = selectedTrack?.year ?: 0
        mutableStateOf(if (y > 0) y.toString() else "")
    }
    var trackNum by remember(selectedTrack?.uriString, selectedTrack?.trackNumber) {
        val n = selectedTrack?.trackNumber ?: 0
        mutableStateOf(if (n > 0) n.toString() else "")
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
                    contentPadding = krillionListPaddingWithDock(PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 84.dp)),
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
            KrillionExpandableSearchFab(
                expanded = showSearchDialog,
                query = trackFilter,
                placeholder = appString(R.string.tagging_search_hint),
                onExpandedChange = { showSearchDialog = it },
                onQueryChange = { trackFilter = it },
                modifier = Modifier.align(Alignment.BottomEnd).padding(
                    end = if (showSearchDialog) 0.dp else 16.dp,
                    bottom = if (showSearchDialog) 0.dp else 16.dp,
                ),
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
                                            sourceLabel = match.source,
                                            artworkUrl = match.artworkUrl ?: match.releaseMbid,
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
                currentCustomCoverPath = database.customCoverPaths[selectedTrack.uriString],
                proposed = change.override,
                newArtworkUrl = change.artworkUrl ?: change.releaseMbid,
                hasCoverOption = !change.releaseMbid.isNullOrBlank() || !change.artworkUrl.isNullOrBlank(),
                sourceLabel = change.sourceLabel,
                appResources = appResources,
                onDismiss = { pendingChange = null },
                onConfirm = { downloadCover ->
                    onApplyOverride(
                        selectedTrack,
                        change.override,
                        if (downloadCover) (change.artworkUrl ?: change.releaseMbid) else null,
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
internal fun ConfirmMetadataReplaceDialog(
    current: AudioTrackItem,
    currentCustomCoverPath: String?,
    proposed: TrackTagOverride,
    newArtworkUrl: String?,
    hasCoverOption: Boolean,
    sourceLabel: String?,
    appResources: android.content.res.Resources,
    onDismiss: () -> Unit,
    onConfirm: (Boolean) -> Unit,
) {
    var downloadCover by remember(hasCoverOption) { mutableStateOf(hasCoverOption) }
    var previewBitmap by remember(newArtworkUrl) { mutableStateOf<Bitmap?>(null) }
    var loadingPreview by remember(newArtworkUrl) { mutableStateOf(hasCoverOption && !newArtworkUrl.isNullOrBlank()) }

    LaunchedEffect(newArtworkUrl, hasCoverOption) {
        if (hasCoverOption && !newArtworkUrl.isNullOrBlank()) {
            loadingPreview = true
            previewBitmap = OnlineMetadataClient.fetchCoverPreviewBitmap(newArtworkUrl)
            loadingPreview = false
        } else {
            loadingPreview = false
            previewBitmap = null
        }
    }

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
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (hasCoverOption) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = appString(R.string.tag_preview_before),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            AlbumArtThumb(
                                track = current,
                                size = 96.dp,
                                cornerRadius = 10.dp,
                                customArtPath = currentCustomCoverPath,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = appString(R.string.tag_preview_after),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                modifier = Modifier.size(96.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    val preview = previewBitmap
                                    when {
                                        loadingPreview -> KrillionSkeletonBox(
                                            modifier = Modifier.fillMaxSize(),
                                            shape = RoundedCornerShape(10.dp),
                                        )
                                        preview != null -> Image(
                                            bitmap = preview.asImageBitmap(),
                                            contentDescription = appString(R.string.tag_preview_after),
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp)),
                                        )
                                        else -> Icon(
                                            Icons.Outlined.MusicNote,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(36.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Text(appString(R.string.confirm_replace_body), style = MaterialTheme.typography.bodySmall)
                diffRows.forEach { (field, oldVal, newVal) ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(field, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${appString(R.string.tag_preview_before)}: $oldVal",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "${appString(R.string.tag_preview_after)}: $newVal",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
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
internal fun PickPlaylistDialog(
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

