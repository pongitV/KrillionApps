package com.krillion.video.editor

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.RotateRight
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FileCopy
import androidx.compose.material.icons.outlined.Flip
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Title
import androidx.compose.material.icons.outlined.Transform
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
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
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.krillion.core.designsystem.R as DesignR
import com.krillion.core.designsystem.components.KrillionDropdownSelector
import com.krillion.core.designsystem.components.KrillionProgressButton
import com.krillion.core.designsystem.components.KrillionSwitch
import com.krillion.core.designsystem.locale.LocalAppResources
import com.krillion.core.designsystem.locale.appString
import com.krillion.core.video.R
import com.krillion.video.data.VideoExportEngine
import com.krillion.video.data.VideoLibraryLoader
import com.krillion.video.model.EditorAspectRatio
import com.krillion.video.model.EditorAudioTrack
import com.krillion.video.model.EditorClip
import com.krillion.video.model.EditorColorPreset
import com.krillion.video.model.EditorExportResolution
import com.krillion.video.model.EditorMediaOverlayLayer
import com.krillion.video.model.EditorProject
import com.krillion.video.model.EditorTextLayer
import com.krillion.video.model.EditorUndoStack
import com.krillion.video.model.MediaOverlayType
import com.krillion.video.model.VideoEditorTimelineEngine
import com.krillion.video.model.VideoLibraryItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class EditorTool(
    @param:StringRes val labelRes: Int,
    val icon: ImageVector,
) {
    CLIP(R.string.kv_editor_tool_clip, Icons.Outlined.Videocam),
    COLOR(R.string.kv_editor_tool_color, Icons.Outlined.Palette),
    TRANSFORM(R.string.kv_editor_tool_transform, Icons.Outlined.Transform),
    LAYERS(R.string.kv_editor_tool_layers, Icons.Outlined.Layers),
    AUDIO(R.string.kv_editor_tool_audio, Icons.Outlined.GraphicEq),
}

private val EDITOR_TEXT_COLORS = listOf(
    0xFFFFFFFFL,
    0xFFFFEB3BL,
    0xFFFF6D1AL,
    0xFF4FC3F7L,
    0xFF81C784L,
    0xFFE57373L,
    0xFF000000L,
)

/**
 * Editor de vídeo multi-faixa estilo KineMaster usando AndroidX Media3 (ExoPlayer + Transformer).
 * Suporta camadas de Vídeo, Imagem, Texto e Áudio com duração A-B e timeline empilhada sincronizada.
 */
@OptIn(UnstableApi::class)
@Composable
fun VideoEditorScreen(
    initialItem: VideoLibraryItem,
    onDismiss: () -> Unit,
    onExportedVideo: (Uri) -> Unit,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val appResources = LocalAppResources.current

    val initialProject = remember(initialItem.uriString) {
        val dur = initialItem.durationMs.coerceAtLeast(1000L)
        EditorProject(
            clips = listOf(
                EditorClip(
                    id = "clip_0",
                    uriString = initialItem.uriString,
                    title = initialItem.title,
                    sourceDurationMs = dur,
                    trimStartMs = 0L,
                    trimEndMs = dur,
                ),
            ),
        )
    }

    val undoStack = remember(initialItem.uriString) { EditorUndoStack(initialProject) }
    var project by remember(initialItem.uriString) { mutableStateOf(initialProject) }
    var undoVersion by remember { mutableIntStateOf(0) }
    var selectedClipId by remember(initialItem.uriString) { mutableStateOf(initialProject.clips.first().id) }
    var selectedItem by remember(initialItem.uriString) {
        mutableStateOf<SelectedTimelineItem?>(SelectedTimelineItem(SelectedTimelineItemType.CLIP, initialProject.clips.first().id))
    }
    var activeTool by remember { mutableStateOf(EditorTool.CLIP) }

    var playheadMs by remember { mutableLongStateOf(0L) }
    var isPlaying by remember { mutableStateOf(false) }
    var editingTextLayer by remember { mutableStateOf<EditorTextLayer?>(null) }
    var showNewTextDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var isExporting by remember { mutableStateOf(false) }
    var exportProgress by remember { mutableFloatStateOf(0f) }
    var exportError by remember { mutableStateOf<String?>(null) }
    var exportedUri by remember { mutableStateOf<Uri?>(null) }
    var cancelExportAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val totalDurationMs = remember(project.clips) {
        VideoEditorTimelineEngine.totalDurationMs(project.clips).coerceAtLeast(100L)
    }
    val selectedClip = remember(project.clips, selectedClipId) {
        project.clips.firstOrNull { it.id == selectedClipId } ?: project.clips.first()
    }
    val latestProject by rememberUpdatedState(project)

    // Cache leve de bitmaps para camadas de imagem e frame atual de camadas de vídeo
    val imageOverlayBitmaps = remember { mutableStateMapOf<String, Bitmap>() }
    val videoOverlayFrames = remember { mutableStateMapOf<String, Bitmap>() }

    LaunchedEffect(project.mediaLayers) {
        val activeImageLayers = project.mediaLayers.filter { it.type == MediaOverlayType.IMAGE }
        val activeIds = activeImageLayers.mapTo(hashSetOf()) { it.id }
        imageOverlayBitmaps.keys.filter { it !in activeIds }.forEach { imageOverlayBitmaps.remove(it) }
        activeImageLayers.forEach { layer ->
            if (!imageOverlayBitmaps.containsKey(layer.id)) {
                val bmp = withContext(Dispatchers.IO) {
                    decodePreviewBitmap(context, Uri.parse(layer.uriString), 512)
                }
                if (bmp != null) imageOverlayBitmaps[layer.id] = bmp
            }
        }
    }

    LaunchedEffect(project.mediaLayers, playheadMs / 120L) {
        val videoLayers = project.mediaLayers.filter {
            it.type == MediaOverlayType.VIDEO && playheadMs in it.startMs..it.endMs
        }
        videoLayers.forEach { layer ->
            val localMs = (layer.sourceTrimStartMs + (playheadMs - layer.startMs)).coerceAtLeast(0L)
            val bmp = withContext(Dispatchers.IO) {
                runCatching {
                    val mmr = MediaMetadataRetriever()
                    try {
                        mmr.setDataSource(context, Uri.parse(layer.uriString))
                        mmr.getFrameAtTime(localMs * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    } finally {
                        runCatching { mmr.release() }
                    }
                }.getOrNull()
            }
            if (bmp != null) videoOverlayFrames[layer.id] = bmp
        }
    }

    fun commit(next: EditorProject) {
        undoStack.push(next)
        project = undoStack.current
        undoVersion++
        if (project.clips.none { it.id == selectedClipId }) {
            selectedClipId = project.clips.first().id
        }
    }

    fun updatePreviewOnly(next: EditorProject) {
        project = next
    }

    val exoPlayer = remember(initialItem.uriString) {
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

    // Reprodutores auxiliares sincronizados para prévia das faixas de áudio e camadas de vídeo com som
    val audioPreviewPlayers = remember(initialItem.uriString) { mutableMapOf<String, ExoPlayer>() }

    DisposableEffect(Unit) {
        onDispose {
            audioPreviewPlayers.values.forEach { runCatching { it.release() } }
            audioPreviewPlayers.clear()
        }
    }

    LaunchedEffect(project.audioTracks, project.mediaLayers, isPlaying, playheadMs / 150L, project.muteAllAudio) {
        val desiredKeys = hashSetOf<String>()
        if (!project.muteAllAudio) {
            project.audioTracks.forEach { track ->
                val key = "aud:${track.id}"
                desiredKeys += key
                val tEnd = track.effectiveEndMs(totalDurationMs)
                val player = audioPreviewPlayers.getOrPut(key) {
                    ExoPlayer.Builder(context.applicationContext).build().apply {
                        setMediaItem(MediaItem.fromUri(Uri.parse(track.uriString)))
                        prepare()
                    }
                }
                player.volume = if (track.muted) 0f else track.volume.coerceIn(0f, 1f)
                val active = isPlaying && !track.muted && playheadMs in track.startMs..tEnd
                if (active) {
                    val targetPos = (track.sourceStartMs + (playheadMs - track.startMs)).coerceAtLeast(0L)
                    if (abs(player.currentPosition - targetPos) > 350L) {
                        runCatching { player.seekTo(targetPos) }
                    }
                    if (!player.isPlaying) runCatching { player.play() }
                } else if (player.isPlaying) {
                    runCatching { player.pause() }
                }
            }
            project.mediaLayers.filter { it.type == MediaOverlayType.VIDEO }.forEach { layer ->
                val key = "vid:${layer.id}"
                desiredKeys += key
                val player = audioPreviewPlayers.getOrPut(key) {
                    ExoPlayer.Builder(context.applicationContext).build().apply {
                        setMediaItem(MediaItem.fromUri(Uri.parse(layer.uriString)))
                        prepare()
                    }
                }
                player.volume = if (layer.muted) 0f else layer.volume.coerceIn(0f, 1f)
                val active = isPlaying && !layer.muted && playheadMs in layer.startMs..layer.endMs
                if (active) {
                    val targetPos = (layer.sourceTrimStartMs + (playheadMs - layer.startMs)).coerceAtLeast(0L)
                    if (abs(player.currentPosition - targetPos) > 350L) {
                        runCatching { player.seekTo(targetPos) }
                    }
                    if (!player.isPlaying) runCatching { player.play() }
                } else if (player.isPlaying) {
                    runCatching { player.pause() }
                }
            }
        }
        val toRemove = audioPreviewPlayers.keys.filter { it !in desiredKeys }
        toRemove.forEach { key ->
            audioPreviewPlayers.remove(key)?.let { runCatching { it.release() } }
        }
    }

    // Reconstroi a playlist do ExoPlayer apenas quando clipes, cortes ou velocidades mudam
    val timelineKey = remember(project.clips) {
        project.clips.joinToString("|") { "${it.id}:${it.uriString}:${it.trimStartMs}:${it.trimEndMs}:${it.speed}" }
    }

    LaunchedEffect(timelineKey) {
        val prevPos = playheadMs.coerceIn(0L, totalDurationMs)
        val (targetIdx, targetLocalMs) = VideoEditorTimelineEngine.globalToClipPosition(project.clips, prevPos)
        val items = project.clips.map { clip ->
            MediaItem.Builder()
                .setUri(Uri.parse(clip.uriString))
                .setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(clip.trimStartMs.coerceAtLeast(0L))
                        .setEndPositionMs(clip.trimEndMs.coerceAtLeast(clip.trimStartMs + 250L))
                        .build(),
                )
                .build()
        }
        runCatching {
            val clipSpeed = project.clips.getOrNull(targetIdx)?.speed ?: 1.0f
            val targetSourceOffset = (targetLocalMs.toDouble() * clipSpeed.coerceIn(0.25f, 4.0f)).toLong()
            exoPlayer.setMediaItems(items, targetIdx, targetSourceOffset)
            exoPlayer.playbackParameters = PlaybackParameters(clipSpeed.coerceIn(0.25f, 4.0f))
            exoPlayer.prepare()
        }
    }

    LaunchedEffect(project.masterVolume, project.muteAllAudio, project.clips, playheadMs) {
        val (idx, _) = VideoEditorTimelineEngine.globalToClipPosition(project.clips, playheadMs)
        val clip = project.clips.getOrNull(idx)
        val targetVol = if (project.muteAllAudio || clip?.muted == true) {
            0f
        } else {
            ((clip?.volume ?: 1f) * project.masterVolume).coerceIn(0f, 1f)
        }
        runCatching { exoPlayer.volume = targetVol }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                val idx = runCatching { exoPlayer.currentMediaItemIndex }.getOrDefault(0)
                val spd = project.clips.getOrNull(idx)?.speed ?: 1.0f
                runCatching { exoPlayer.playbackParameters = PlaybackParameters(spd.coerceIn(0.25f, 4.0f)) }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) {
                    isPlaying = false
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            runCatching { exoPlayer.release() }
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        runCatching { exoPlayer.pause() }
        audioPreviewPlayers.values.forEach { runCatching { it.pause() } }
    }

    LaunchedEffect(exoPlayer, project.clips, isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        while (true) {
            val idx = runCatching { exoPlayer.currentMediaItemIndex }.getOrDefault(0)
            val local = runCatching { exoPlayer.currentPosition.coerceAtLeast(0L) }.getOrDefault(0L)
            val spd = project.clips.getOrNull(idx)?.speed ?: 1.0f
            val scaledLocal = (local.toDouble() / spd.coerceIn(0.25f, 4.0f)).toLong()
            playheadMs = VideoEditorTimelineEngine.clipToGlobalPosition(project.clips, idx, scaledLocal)
            delay(100L)
        }
    }

    fun seekGlobal(targetMs: Long) {
        val clamped = targetMs.coerceIn(0L, totalDurationMs)
        playheadMs = clamped
        val (idx, localPlaybackMs) = VideoEditorTimelineEngine.globalToClipPosition(project.clips, clamped)
        val spd = project.clips.getOrNull(idx)?.speed ?: 1.0f
        val localSourceOffset = (localPlaybackMs.toDouble() * spd.coerceIn(0.25f, 4.0f)).toLong()
        runCatching {
            exoPlayer.seekTo(idx, localSourceOffset)
            exoPlayer.playbackParameters = PlaybackParameters(spd.coerceIn(0.25f, 4.0f))
        }
    }

    fun splitAtPlayhead() {
        val newId = "clip_${UUID.randomUUID().toString().take(8)}"
        val nextClips = VideoEditorTimelineEngine.splitClipAt(
            clips = project.clips,
            globalMs = playheadMs,
            newId = newId,
        )
        if (nextClips.size > project.clips.size) {
            commit(project.copy(clips = nextClips))
            selectedClipId = newId
            selectedItem = SelectedTimelineItem(SelectedTimelineItemType.CLIP, newId)
        }
    }

    fun moveSelectedClip(delta: Int) {
        val nextClips = VideoEditorTimelineEngine.moveClip(project.clips, selectedClip.id, delta)
        if (nextClips != project.clips) {
            commit(project.copy(clips = nextClips))
            seekGlobal(VideoEditorTimelineEngine.clipStartGlobalMs(nextClips, selectedClip.id))
        }
    }

    val addClipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val inspected = VideoLibraryLoader.inspectSafVideo(context, uri)
            val dur = inspected.durationMs.coerceAtLeast(1000L)
            val newClip = EditorClip(
                id = "clip_${UUID.randomUUID().toString().take(8)}",
                uriString = inspected.uriString,
                title = inspected.title,
                sourceDurationMs = dur,
                trimStartMs = 0L,
                trimEndMs = dur,
            )
            commit(project.copy(clips = project.clips + newClip))
            selectedClipId = newClip.id
            selectedItem = SelectedTimelineItem(SelectedTimelineItemType.CLIP, newClip.id)
        }
    }

    val addVideoLayerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val inspected = VideoLibraryLoader.inspectSafVideo(context, uri)
            val srcDur = inspected.durationMs.coerceAtLeast(1000L)
            val defaultLen = minOf(srcDur, 5000L)
            val (s, e) = VideoEditorTimelineEngine.clampLayerRange(playheadMs, playheadMs + defaultLen, totalDurationMs)
            val layer = EditorMediaOverlayLayer(
                id = "vlay_${UUID.randomUUID().toString().take(8)}",
                type = MediaOverlayType.VIDEO,
                uriString = inspected.uriString,
                title = inspected.title,
                startMs = s,
                endMs = e,
                sourceDurationMs = srcDur,
            )
            commit(project.copy(mediaLayers = project.mediaLayers + layer))
            selectedItem = SelectedTimelineItem(SelectedTimelineItemType.VIDEO_LAYER, layer.id)
            activeTool = EditorTool.LAYERS
        }
    }

    val addImageLayerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val name = VideoLibraryLoader.inspectSafDisplayName(context, uri, "Image")
            val (s, e) = VideoEditorTimelineEngine.clampLayerRange(playheadMs, playheadMs + 3000L, totalDurationMs)
            val layer = EditorMediaOverlayLayer(
                id = "ilay_${UUID.randomUUID().toString().take(8)}",
                type = MediaOverlayType.IMAGE,
                uriString = uri.toString(),
                title = name,
                startMs = s,
                endMs = e,
            )
            commit(project.copy(mediaLayers = project.mediaLayers + layer))
            selectedItem = SelectedTimelineItem(SelectedTimelineItemType.IMAGE_LAYER, layer.id)
            activeTool = EditorTool.LAYERS
        }
    }

    val addAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val inspected = VideoLibraryLoader.inspectSafVideo(context, uri)
            val srcDur = inspected.durationMs.coerceAtLeast(1000L)
            val (s, e) = VideoEditorTimelineEngine.clampLayerRange(playheadMs, playheadMs + srcDur, totalDurationMs)
            val track = EditorAudioTrack(
                id = "aud_${UUID.randomUUID().toString().take(8)}",
                uriString = inspected.uriString,
                title = inspected.title,
                offsetMs = s,
                durationMs = srcDur,
                endMs = e,
                volume = 0.8f,
            )
            commit(project.copy(audioTracks = project.audioTracks + track))
            selectedItem = SelectedTimelineItem(SelectedTimelineItemType.AUDIO_TRACK, track.id)
            activeTool = EditorTool.AUDIO
        }
    }

    BackHandler {
        if (isExporting) {
            cancelExportAction?.invoke()
            isExporting = false
        } else {
            runCatching { exoPlayer.pause() }
            onDismiss()
        }
    }

    val colorTintOverlay = remember(project.colorPreset, project.brightness) {
        when (project.colorPreset) {
            EditorColorPreset.WARM -> Color(0x28FF8A00)
            EditorColorPreset.COOL -> Color(0x280091FF)
            EditorColorPreset.VINTAGE -> Color(0x2EA67C52)
            EditorColorPreset.CINEMA -> Color(0x220D47A1)
            EditorColorPreset.BW -> Color(0x45808080)
            EditorColorPreset.VIVID -> Color(0x18FFFFFF)
            EditorColorPreset.INVERT -> Color(0x30FFFFFF)
            EditorColorPreset.NONE -> {
                if (project.brightness > 0.02f) {
                    Color.White.copy(alpha = (project.brightness * 0.45f).coerceIn(0f, 0.35f))
                } else if (project.brightness < -0.02f) {
                    Color.Black.copy(alpha = (abs(project.brightness) * 0.65f).coerceIn(0f, 0.45f))
                } else {
                    Color.Transparent
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Barra superior do editor
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { runCatching { exoPlayer.pause() }; onDismiss() }) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = appString(DesignR.string.krillion_cd_back))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = appString(R.string.kv_editor_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = formatEditorTime(totalDurationMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                val canUndo = undoVersion >= 0 && undoStack.canUndo
                val canRedo = undoVersion >= 0 && undoStack.canRedo
                IconButton(
                    enabled = canUndo,
                    onClick = {
                        project = undoStack.undo()
                        undoVersion++
                    },
                ) {
                    Icon(Icons.AutoMirrored.Outlined.Undo, contentDescription = appString(R.string.kv_editor_cd_undo))
                }
                IconButton(
                    enabled = canRedo,
                    onClick = {
                        project = undoStack.redo()
                        undoVersion++
                    },
                ) {
                    Icon(Icons.AutoMirrored.Outlined.Redo, contentDescription = appString(R.string.kv_editor_cd_redo))
                }
                Button(
                    onClick = {
                        runCatching { exoPlayer.pause() }
                        exportError = null
                        exportedUri = null
                        exportProgress = 0f
                        showExportDialog = true
                    },
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    Text(appString(R.string.kv_editor_export), maxLines = 1)
                }
            }
        }

        // Prévia de vídeo com camadas de vídeo, imagem e texto arrastáveis
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.34f)
                .background(Color.Black),
        ) {
            val boxW = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
            val boxH = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
            AndroidView(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        rotationZ = project.rotationDegrees.toFloat()
                        scaleX = if (project.flipHorizontal) -1f else 1f
                        scaleY = if (project.flipVertical) -1f else 1f
                    },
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
                onRelease = { view -> view.player = null },
            )

            if (colorTintOverlay != Color.Transparent) {
                Box(modifier = Modifier.fillMaxSize().background(colorTintOverlay))
            }

            // Camadas ativas de Imagem e Vídeo (PiP)
            val activeMedia = remember(project.mediaLayers, playheadMs) {
                VideoEditorTimelineEngine.activeMediaLayers(project.mediaLayers, playheadMs)
            }
            activeMedia.forEach { layer ->
                val bmp = when (layer.type) {
                    MediaOverlayType.IMAGE -> imageOverlayBitmaps[layer.id]
                    MediaOverlayType.VIDEO -> videoOverlayFrames[layer.id]
                }
                val isSelectedOverlay = selectedItem?.id == layer.id &&
                    (selectedItem?.type == SelectedTimelineItemType.VIDEO_LAYER || selectedItem?.type == SelectedTimelineItemType.IMAGE_LAYER)
                val targetW = (boxW * layer.scale.coerceIn(0.12f, 0.95f)).coerceAtLeast(48f)
                val aspect = if (bmp != null && bmp.width > 0) bmp.height.toFloat() / bmp.width.toFloat() else 0.75f
                val targetH = (targetW * aspect).coerceIn(36f, boxH * 0.9f)
                val xPx = (layer.posX.coerceIn(0.08f, 0.92f) * boxW - targetW / 2f).roundToInt()
                val yPx = (layer.posY.coerceIn(0.08f, 0.92f) * boxH - targetH / 2f).roundToInt()
                val accent = if (layer.type == MediaOverlayType.VIDEO) Color(0xFF00ACC1) else Color(0xFF43A047)

                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                xPx.coerceIn(0, (boxW - targetW).toInt().coerceAtLeast(0)),
                                yPx.coerceIn(0, (boxH - targetH).toInt().coerceAtLeast(0)),
                            )
                        }
                        .width(with(density) { targetW.toDp() })
                        .height(with(density) { targetH.toDp() })
                        .alpha(layer.opacity.coerceIn(0.1f, 1f))
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.5f))
                        .then(
                            if (isSelectedOverlay) Modifier.border(2.dp, accent, RoundedCornerShape(6.dp)) else Modifier,
                        )
                        .pointerInput(layer.id) {
                            detectDragGestures(
                                onDragStart = {
                                    selectedItem = SelectedTimelineItem(
                                        if (layer.type == MediaOverlayType.VIDEO) SelectedTimelineItemType.VIDEO_LAYER else SelectedTimelineItemType.IMAGE_LAYER,
                                        layer.id,
                                    )
                                    activeTool = EditorTool.LAYERS
                                },
                                onDragEnd = { commit(latestProject) },
                            ) { change, dragAmount ->
                                change.consume()
                                val current = latestProject.mediaLayers.firstOrNull { it.id == layer.id } ?: return@detectDragGestures
                                val nx = (current.posX + (dragAmount.x / boxW)).coerceIn(0.08f, 0.92f)
                                val ny = (current.posY + (dragAmount.y / boxH)).coerceIn(0.08f, 0.92f)
                                updatePreviewOnly(
                                    latestProject.copy(
                                        mediaLayers = latestProject.mediaLayers.map {
                                            if (it.id == layer.id) it.copy(posX = nx, posY = ny) else it
                                        },
                                    ),
                                )
                            }
                        }
                        .clickable {
                            selectedItem = SelectedTimelineItem(
                                if (layer.type == MediaOverlayType.VIDEO) SelectedTimelineItemType.VIDEO_LAYER else SelectedTimelineItemType.IMAGE_LAYER,
                                layer.id,
                            )
                            activeTool = EditorTool.LAYERS
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = layer.title,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Icon(
                            imageVector = if (layer.type == MediaOverlayType.VIDEO) Icons.Outlined.Videocam else Icons.Outlined.Image,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    if (layer.type == MediaOverlayType.VIDEO) {
                        Surface(
                            modifier = Modifier.align(Alignment.TopStart).padding(4.dp),
                            shape = RoundedCornerShape(4.dp),
                            color = accent.copy(alpha = 0.85f),
                        ) {
                            Text(
                                text = "PiP",
                                fontSize = 8.sp,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                            )
                        }
                    }
                }
            }

            // Camadas ativas de texto
            val activeTextLayers = remember(project.textLayers, playheadMs) {
                VideoEditorTimelineEngine.activeTextLayers(project.textLayers, playheadMs)
            }
            activeTextLayers.forEach { layer ->
                val xPx = (layer.posX.coerceIn(0.08f, 0.92f) * boxW).roundToInt()
                val yPx = (layer.posY.coerceIn(0.08f, 0.92f) * boxH).roundToInt()
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (xPx - 100).coerceIn(0, (boxW - 60).toInt().coerceAtLeast(0)),
                                (yPx - 28).coerceIn(0, (boxH - 40).toInt().coerceAtLeast(0)),
                            )
                        }
                        .pointerInput(layer.id) {
                            detectDragGestures(
                                onDragEnd = { commit(latestProject) },
                            ) { change, dragAmount ->
                                change.consume()
                                val current = latestProject.textLayers.firstOrNull { it.id == layer.id } ?: return@detectDragGestures
                                val nx = (current.posX + (dragAmount.x / boxW)).coerceIn(0.08f, 0.92f)
                                val ny = (current.posY + (dragAmount.y / boxH)).coerceIn(0.08f, 0.92f)
                                updatePreviewOnly(
                                    latestProject.copy(
                                        textLayers = latestProject.textLayers.map {
                                            if (it.id == layer.id) it.copy(posX = nx, posY = ny) else it
                                        },
                                    ),
                                )
                            }
                        }
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (layer.hasBackground) Color.Black.copy(alpha = 0.65f) else Color.Transparent)
                        .clickable {
                            selectedItem = SelectedTimelineItem(SelectedTimelineItemType.TEXT_LAYER, layer.id)
                            editingTextLayer = layer
                        }
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = layer.text,
                        color = Color(layer.colorArgb.toInt()),
                        fontSize = (layer.fontSizeSp * 0.72f).sp,
                        fontWeight = if (layer.bold) FontWeight.Bold else FontWeight.Normal,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }

        // Barra compacta de transporte e botão rápido de Dividir
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${formatEditorTime(playheadMs)} / ${formatEditorTime(totalDurationMs)}",
                    style = MaterialTheme.typography.labelMedium,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { seekGlobal(playheadMs - 1000L) }) { Text("-1s") }
                    IconButton(
                        onClick = {
                            runCatching {
                                if (exoPlayer.isPlaying) {
                                    exoPlayer.pause()
                                } else {
                                    if (exoPlayer.playbackState == Player.STATE_ENDED) seekGlobal(0L)
                                    exoPlayer.play()
                                }
                            }
                        },
                    ) {
                        Icon(if (isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow, contentDescription = null)
                    }
                    TextButton(onClick = { seekGlobal(playheadMs + 1000L) }) { Text("+1s") }
                }
                OutlinedButton(
                    onClick = { splitAtPlayhead() },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Icon(Icons.Outlined.ContentCut, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(appString(R.string.kv_editor_split), maxLines = 1)
                }
            }
        }

        // Timeline visual multi-faixa + inspetor vertical da ferramenta ativa
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.66f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            EditorMultiTrackTimeline(
                project = project,
                totalDurationMs = totalDurationMs,
                playheadMs = playheadMs,
                selectedClipId = selectedClip.id,
                selectedItem = selectedItem,
                onSeek = ::seekGlobal,
                onSelectClip = { id ->
                    selectedClipId = id
                    activeTool = EditorTool.CLIP
                },
                onReorderClipPreview = { nextClips ->
                    updatePreviewOnly(latestProject.copy(clips = nextClips))
                },
                onReorderClipCommit = { clipId ->
                    commit(latestProject)
                    seekGlobal(VideoEditorTimelineEngine.clipStartGlobalMs(latestProject.clips, clipId))
                },
                onMoveSelectedClip = ::moveSelectedClip,
                onSelectLayerItem = { item ->
                    selectedItem = item
                    activeTool = when (item.type) {
                        SelectedTimelineItemType.CLIP -> EditorTool.CLIP
                        SelectedTimelineItemType.AUDIO_TRACK -> EditorTool.AUDIO
                        SelectedTimelineItemType.VIDEO_LAYER,
                        SelectedTimelineItemType.IMAGE_LAYER,
                        SelectedTimelineItemType.TEXT_LAYER,
                        -> EditorTool.LAYERS
                    }
                },
                onPreviewMediaRange = { id, s, e ->
                    updatePreviewOnly(
                        latestProject.copy(
                            mediaLayers = VideoEditorTimelineEngine.updateMediaLayerRange(
                                latestProject.mediaLayers, id, s, e, totalDurationMs,
                            ),
                        ),
                    )
                },
                onCommitMediaRange = { id, s, e ->
                    commit(
                        latestProject.copy(
                            mediaLayers = VideoEditorTimelineEngine.updateMediaLayerRange(
                                latestProject.mediaLayers, id, s, e, totalDurationMs,
                            ),
                        ),
                    )
                },
                onPreviewTextRange = { id, s, e ->
                    updatePreviewOnly(
                        latestProject.copy(
                            textLayers = VideoEditorTimelineEngine.updateTextLayerRange(
                                latestProject.textLayers, id, s, e, totalDurationMs,
                            ),
                        ),
                    )
                },
                onCommitTextRange = { id, s, e ->
                    commit(
                        latestProject.copy(
                            textLayers = VideoEditorTimelineEngine.updateTextLayerRange(
                                latestProject.textLayers, id, s, e, totalDurationMs,
                            ),
                        ),
                    )
                },
                onPreviewAudioRange = { id, s, e ->
                    updatePreviewOnly(
                        latestProject.copy(
                            audioTracks = VideoEditorTimelineEngine.updateAudioTrackRange(
                                latestProject.audioTracks, id, s, e, totalDurationMs,
                            ),
                        ),
                    )
                },
                onCommitAudioRange = { id, s, e ->
                    commit(
                        latestProject.copy(
                            audioTracks = VideoEditorTimelineEngine.updateAudioTrackRange(
                                latestProject.audioTracks, id, s, e, totalDurationMs,
                            ),
                        ),
                    )
                },
                onQuickAddVideoLayer = { addVideoLayerLauncher.launch(arrayOf("video/*")) },
                onQuickAddImageLayer = { addImageLayerLauncher.launch(arrayOf("image/*")) },
                onQuickAddTextLayer = { showNewTextDialog = true },
                onQuickAddAudioTrack = { addAudioLauncher.launch(arrayOf("audio/*")) },
            )

            // Inspetor da ferramenta ativa
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    when (activeTool) {
                        EditorTool.CLIP -> ClipInspectorPanel(
                            clip = selectedClip,
                            canDelete = project.clips.size > 1,
                            onUpdateTrim = { startMs, endMs ->
                                commit(project.copy(clips = VideoEditorTimelineEngine.updateClipTrim(project.clips, selectedClip.id, startMs, endMs)))
                            },
                            onUpdateSpeed = { newSpd ->
                                commit(
                                    project.copy(
                                        clips = project.clips.map {
                                            if (it.id == selectedClip.id) it.copy(speed = newSpd.coerceIn(0.25f, 4.0f)) else it
                                        },
                                    ),
                                )
                            },
                            onSplit = { splitAtPlayhead() },
                            onDuplicate = {
                                val newId = "clip_${UUID.randomUUID().toString().take(8)}"
                                commit(
                                    project.copy(
                                        clips = VideoEditorTimelineEngine.duplicateClip(
                                            project.clips,
                                            selectedClip.id,
                                            newId,
                                        ),
                                    ),
                                )
                                selectedClipId = newId
                            },
                            onMove = { delta -> moveSelectedClip(delta) },
                            onDelete = {
                                commit(project.copy(clips = VideoEditorTimelineEngine.deleteClip(project.clips, selectedClip.id)))
                            },
                            onAddClip = { addClipLauncher.launch(arrayOf("video/*")) },
                        )

                        EditorTool.COLOR -> ColorInspectorPanel(
                            project = project,
                            onChange = { commit(it) },
                        )

                        EditorTool.TRANSFORM -> TransformInspectorPanel(
                            project = project,
                            onChange = { commit(it) },
                        )

                        EditorTool.LAYERS -> LayersInspectorPanel(
                            project = project,
                            totalDurationMs = totalDurationMs,
                            playheadMs = playheadMs,
                            selectedItem = selectedItem,
                            onSelectItem = { selectedItem = it },
                            onAddVideoLayer = { addVideoLayerLauncher.launch(arrayOf("video/*")) },
                            onAddImageLayer = { addImageLayerLauncher.launch(arrayOf("image/*")) },
                            onAddText = { showNewTextDialog = true },
                            onEditText = { editingTextLayer = it },
                            onDeleteText = { id ->
                                commit(project.copy(textLayers = project.textLayers.filterNot { it.id == id }))
                            },
                            onUpdateMediaLayer = { updated ->
                                commit(
                                    project.copy(
                                        mediaLayers = project.mediaLayers.map {
                                            if (it.id == updated.id) updated else it
                                        },
                                    ),
                                )
                            },
                            onDeleteMediaLayer = { id ->
                                commit(project.copy(mediaLayers = project.mediaLayers.filterNot { it.id == id }))
                                if (selectedItem?.id == id) selectedItem = null
                            },
                        )

                        EditorTool.AUDIO -> AudioInspectorPanel(
                            project = project,
                            totalDurationMs = totalDurationMs,
                            playheadMs = playheadMs,
                            onChange = { commit(it) },
                            onAddAudio = { addAudioLauncher.launch(arrayOf("audio/*")) },
                            onDeleteTrack = { id ->
                                commit(project.copy(audioTracks = project.audioTracks.filterNot { it.id == id }))
                            },
                        )
                    }
                }
            }
        }

        // Barra inferior com 5 ferramentas equilibradas
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
            ) {
                EditorTool.entries.forEach { tool ->
                    val selected = tool == activeTool
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else Color.Transparent)
                            .clickable { activeTool = tool }
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Icon(
                            imageVector = tool.icon,
                            contentDescription = appString(tool.labelRes),
                            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = appString(tool.labelRes),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }

    if (showNewTextDialog || editingTextLayer != null) {
        val existing = editingTextLayer
        TextLayerDialog(
            initial = existing ?: EditorTextLayer(
                id = "txt_${UUID.randomUUID().toString().take(8)}",
                text = "",
                startMs = playheadMs,
                endMs = (playheadMs + 3000L).coerceAtMost(totalDurationMs.coerceAtLeast(playheadMs + 500L)),
            ),
            maxDurationMs = totalDurationMs,
            playheadMs = playheadMs,
            onDismiss = {
                showNewTextDialog = false
                editingTextLayer = null
            },
            onSave = { updated ->
                val nextLayers = if (existing == null) {
                    project.textLayers + updated
                } else {
                    project.textLayers.map { if (it.id == updated.id) updated else it }
                }
                commit(project.copy(textLayers = nextLayers))
                selectedItem = SelectedTimelineItem(SelectedTimelineItemType.TEXT_LAYER, updated.id)
                showNewTextDialog = false
                editingTextLayer = null
            },
        )
    }

    if (showExportDialog) {
        ExportVideoDialog(
            project = project,
            isExporting = isExporting,
            progress = exportProgress,
            errorMessage = exportError,
            exportedUri = exportedUri,
            onChangeResolution = { res -> commit(project.copy(exportResolution = res)) },
            onToggleMute = { mute -> commit(project.copy(muteAllAudio = mute)) },
            onStartExport = {
                isExporting = true
                exportError = null
                exportedUri = null
                exportProgress = 0f
                scope.launch {
                    val result = VideoExportEngine.exportProject(
                        context = context,
                        project = project,
                        onProgress = { p -> exportProgress = p },
                        onCancelHandle = { handle -> cancelExportAction = handle },
                    )
                    isExporting = false
                    cancelExportAction = null
                    result.onSuccess { uri ->
                        exportedUri = uri
                    }.onFailure { err ->
                        exportError = err.localizedMessage ?: appResources.getString(R.string.kv_editor_export_failed, "error")
                    }
                }
            },
            onCancelExport = {
                cancelExportAction?.invoke()
                isExporting = false
            },
            onOpenExported = { uri ->
                showExportDialog = false
                onExportedVideo(uri)
            },
            onDismiss = {
                if (!isExporting) showExportDialog = false
            },
        )
    }
}

@Composable
private fun ClipInspectorPanel(
    clip: EditorClip,
    canDelete: Boolean,
    onUpdateTrim: (Long, Long) -> Unit,
    onUpdateSpeed: (Float) -> Unit,
    onSplit: () -> Unit,
    onDuplicate: () -> Unit,
    onMove: (Int) -> Unit,
    onDelete: () -> Unit,
    onAddClip: () -> Unit,
) {
    var startText by remember(clip.id, clip.trimStartMs) { mutableStateOf(String.format(Locale.US, "%.1f", clip.trimStartMs / 1000f)) }
    var endText by remember(clip.id, clip.trimEndMs) { mutableStateOf(String.format(Locale.US, "%.1f", clip.trimEndMs / 1000f)) }
    var speedText by remember(clip.id, clip.speed) { mutableStateOf(String.format(Locale.US, "%.2f", clip.speed)) }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = startText,
            onValueChange = { startText = it },
            label = { Text(appString(R.string.kv_editor_trim_start)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
            value = endText,
            onValueChange = { endText = it },
            label = { Text(appString(R.string.kv_editor_trim_end)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.weight(1f),
        )
        OutlinedButton(
            onClick = {
                val s = ((startText.replace(',', '.').toFloatOrNull() ?: (clip.trimStartMs / 1000f)) * 1000f).toLong()
                val e = ((endText.replace(',', '.').toFloatOrNull() ?: (clip.trimEndMs / 1000f)) * 1000f).toLong()
                onUpdateTrim(s, e)
            },
            modifier = Modifier.align(Alignment.CenterVertically),
        ) {
            Text(appString(R.string.kv_btn_apply))
        }
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = speedText,
            onValueChange = { speedText = it },
            label = { Text(appString(R.string.kv_editor_speed_label)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.weight(1f),
        )
        OutlinedButton(
            onClick = {
                val sp = speedText.replace(',', '.').toFloatOrNull() ?: clip.speed
                onUpdateSpeed(sp)
            },
        ) {
            Text(appString(R.string.kv_btn_apply))
        }
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = onSplit, modifier = Modifier.weight(1f), contentPadding = PaddingValues(8.dp)) {
            Icon(Icons.Outlined.ContentCut, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(appString(R.string.kv_editor_split), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        OutlinedButton(onClick = onDuplicate, modifier = Modifier.weight(1f), contentPadding = PaddingValues(8.dp)) {
            Icon(Icons.Outlined.FileCopy, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(appString(R.string.kv_editor_duplicate), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = { onMove(-1) }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(8.dp)) {
            Text(appString(R.string.kv_editor_move_left), maxLines = 1)
        }
        OutlinedButton(onClick = { onMove(1) }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(8.dp)) {
            Text(appString(R.string.kv_editor_move_right), maxLines = 1)
        }
        OutlinedButton(
            onClick = onDelete,
            enabled = canDelete,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(8.dp),
        ) {
            Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(appString(R.string.kv_editor_delete), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }

    Button(onClick = onAddClip, modifier = Modifier.fillMaxWidth()) {
        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(appString(R.string.kv_editor_add_clip))
    }
}

@Composable
private fun ColorInspectorPanel(
    project: EditorProject,
    onChange: (EditorProject) -> Unit,
) {
    KrillionDropdownSelector(
        items = EditorColorPreset.entries,
        selectedItem = project.colorPreset,
        itemLabel = { preset -> appString(presetLabelRes(preset)) },
        onSelect = { preset -> onChange(project.copy(colorPreset = preset)) },
        leadingIcon = Icons.Outlined.Palette,
        prefixLabel = appString(R.string.kv_editor_preset_label),
        modifier = Modifier.fillMaxWidth(),
    )

    EditorSliderRow(
        label = "${appString(R.string.kv_editor_brightness)}: ${(project.brightness * 100).roundToInt()}%",
        value = project.brightness,
        valueRange = -0.5f..0.5f,
        onValueChange = { onChange(project.copy(brightness = it)) },
    )
    EditorSliderRow(
        label = "${appString(R.string.kv_editor_contrast)}: ${(project.contrast * 100).roundToInt()}%",
        value = project.contrast,
        valueRange = -0.5f..0.5f,
        onValueChange = { onChange(project.copy(contrast = it)) },
    )
    EditorSliderRow(
        label = "${appString(R.string.kv_editor_saturation)}: ${project.saturation.roundToInt()}",
        value = project.saturation,
        valueRange = -100f..100f,
        onValueChange = { onChange(project.copy(saturation = it)) },
    )
    EditorSliderRow(
        label = "${appString(R.string.kv_editor_hue)}: ${project.hue.roundToInt()}°",
        value = project.hue,
        valueRange = -180f..180f,
        onValueChange = { onChange(project.copy(hue = it)) },
    )
    OutlinedButton(
        onClick = {
            onChange(
                project.copy(
                    colorPreset = EditorColorPreset.NONE,
                    brightness = 0f,
                    contrast = 0f,
                    saturation = 0f,
                    hue = 0f,
                ),
            )
        },
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(appString(R.string.kv_editor_reset_color))
    }
}

@Composable
private fun TransformInspectorPanel(
    project: EditorProject,
    onChange: (EditorProject) -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
            onClick = { onChange(project.copy(rotationDegrees = (project.rotationDegrees + 90) % 360)) },
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(8.dp),
        ) {
            Icon(Icons.AutoMirrored.Outlined.RotateRight, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(appString(R.string.kv_editor_rotate_90), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        OutlinedButton(
            onClick = { onChange(project.copy(flipHorizontal = !project.flipHorizontal)) },
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(8.dp),
        ) {
            Icon(Icons.Outlined.Flip, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(appString(R.string.kv_editor_flip_h), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        OutlinedButton(
            onClick = { onChange(project.copy(flipVertical = !project.flipVertical)) },
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(8.dp),
        ) {
            Text(appString(R.string.kv_editor_flip_v), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }

    KrillionDropdownSelector(
        items = EditorAspectRatio.entries,
        selectedItem = project.aspectRatio,
        itemLabel = { aspect -> aspectLabel(aspect) },
        onSelect = { aspect -> onChange(project.copy(aspectRatio = aspect)) },
        leadingIcon = Icons.Outlined.Transform,
        prefixLabel = appString(R.string.kv_editor_aspect_label),
        modifier = Modifier.fillMaxWidth(),
    )

    var fadeInText by remember(project.fadeInMs) { mutableStateOf(String.format(Locale.US, "%.1f", project.fadeInMs / 1000f)) }
    var fadeOutText by remember(project.fadeOutMs) { mutableStateOf(String.format(Locale.US, "%.1f", project.fadeOutMs / 1000f)) }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = fadeInText,
            onValueChange = { fadeInText = it },
            label = { Text(appString(R.string.kv_editor_fade_in)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
            value = fadeOutText,
            onValueChange = { fadeOutText = it },
            label = { Text(appString(R.string.kv_editor_fade_out)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.weight(1f),
        )
        OutlinedButton(
            onClick = {
                val fi = ((fadeInText.replace(',', '.').toFloatOrNull() ?: 0f) * 1000f).toLong().coerceIn(0L, 10_000L)
                val fo = ((fadeOutText.replace(',', '.').toFloatOrNull() ?: 0f) * 1000f).toLong().coerceIn(0L, 10_000L)
                onChange(project.copy(fadeInMs = fi, fadeOutMs = fo))
            },
        ) {
            Text(appString(R.string.kv_btn_apply))
        }
    }
}

@Composable
private fun LayersInspectorPanel(
    project: EditorProject,
    totalDurationMs: Long,
    playheadMs: Long,
    selectedItem: SelectedTimelineItem?,
    onSelectItem: (SelectedTimelineItem) -> Unit,
    onAddVideoLayer: () -> Unit,
    onAddImageLayer: () -> Unit,
    onAddText: () -> Unit,
    onEditText: (EditorTextLayer) -> Unit,
    onDeleteText: (String) -> Unit,
    onUpdateMediaLayer: (EditorMediaOverlayLayer) -> Unit,
    onDeleteMediaLayer: (String) -> Unit,
) {
    Text(
        text = appString(R.string.kv_editor_layers_hint),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Button(onClick = onAddVideoLayer, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp)) {
            Icon(Icons.Outlined.Videocam, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(appString(R.string.kv_editor_quick_add_video), maxLines = 1, fontSize = 11.sp)
        }
        Button(onClick = onAddImageLayer, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp)) {
            Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(appString(R.string.kv_editor_quick_add_image), maxLines = 1, fontSize = 11.sp)
        }
        Button(onClick = onAddText, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp)) {
            Icon(Icons.Outlined.Title, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(appString(R.string.kv_editor_quick_add_text), maxLines = 1, fontSize = 11.sp)
        }
    }

    if (project.mediaLayers.isEmpty() && project.textLayers.isEmpty()) {
        Text(
            text = appString(R.string.kv_editor_no_text_layers),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    project.mediaLayers.forEach { layer ->
        val isVideo = layer.type == MediaOverlayType.VIDEO
        val accent = if (isVideo) Color(0xFF00ACC1) else Color(0xFF43A047)
        val isSel = selectedItem?.id == layer.id

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    onSelectItem(
                        SelectedTimelineItem(
                            if (isVideo) SelectedTimelineItemType.VIDEO_LAYER else SelectedTimelineItemType.IMAGE_LAYER,
                            layer.id,
                        ),
                    )
                },
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = if (isSel) BorderStroke(1.5.dp, accent) else null,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(accent))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(layer.title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            text = "${appString(if (isVideo) R.string.kv_editor_layer_video else R.string.kv_editor_layer_image)}  •  ${formatEditorTime(layer.startMs)} - ${formatEditorTime(layer.endMs)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (isVideo) {
                        IconButton(onClick = { onUpdateMediaLayer(layer.copy(muted = !layer.muted)) }) {
                            Icon(
                                if (layer.muted) Icons.AutoMirrored.Outlined.VolumeOff else Icons.AutoMirrored.Outlined.VolumeUp,
                                contentDescription = appString(R.string.kv_editor_mute_all),
                            )
                        }
                    }
                    IconButton(onClick = { onDeleteMediaLayer(layer.id) }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = appString(DesignR.string.krillion_cd_delete))
                    }
                }

                // Controles A-B
                LayerRangeControls(
                    startMs = layer.startMs,
                    endMs = layer.endMs,
                    totalDurationMs = totalDurationMs,
                    playheadMs = playheadMs,
                    onApplyRange = { s, e ->
                        val (cs, ce) = VideoEditorTimelineEngine.clampLayerRange(s, e, totalDurationMs)
                        onUpdateMediaLayer(layer.copy(startMs = cs, endMs = ce))
                    },
                )

                if (isSel) {
                    HorizontalDivider()
                    EditorSliderRow(
                        label = "${appString(R.string.kv_editor_layer_scale)}: ${(layer.scale * 100).roundToInt()}%",
                        value = layer.scale,
                        valueRange = 0.15f..0.95f,
                        onValueChange = { onUpdateMediaLayer(layer.copy(scale = it)) },
                    )
                    EditorSliderRow(
                        label = "${appString(R.string.kv_editor_layer_opacity)}: ${(layer.opacity * 100).roundToInt()}%",
                        value = layer.opacity,
                        valueRange = 0.15f..1.0f,
                        onValueChange = { onUpdateMediaLayer(layer.copy(opacity = it)) },
                    )
                    if (isVideo) {
                        EditorSliderRow(
                            label = "${appString(R.string.kv_editor_layer_volume)}: ${(layer.volume * 100).roundToInt()}%",
                            value = layer.volume,
                            valueRange = 0f..1.5f,
                            onValueChange = { onUpdateMediaLayer(layer.copy(volume = it)) },
                        )
                    }
                }
            }
        }
    }

    project.textLayers.forEach { layer ->
        val accent = Color(0xFFFB8C00)
        val isSel = selectedItem?.id == layer.id && selectedItem.type == SelectedTimelineItemType.TEXT_LAYER
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onSelectItem(SelectedTimelineItem(SelectedTimelineItemType.TEXT_LAYER, layer.id)) },
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = if (isSel) BorderStroke(1.5.dp, accent) else null,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 10.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(accent))
                Column(modifier = Modifier.weight(1f)) {
                    Text(layer.text, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        text = "${formatEditorTime(layer.startMs)} - ${formatEditorTime(layer.endMs)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = { onEditText(layer) }) {
                    Icon(Icons.Outlined.Edit, contentDescription = appString(DesignR.string.krillion_cd_edit))
                }
                IconButton(onClick = { onDeleteText(layer.id) }) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = appString(DesignR.string.krillion_cd_delete))
                }
            }
        }
    }
}

@Composable
private fun AudioInspectorPanel(
    project: EditorProject,
    totalDurationMs: Long,
    playheadMs: Long,
    onChange: (EditorProject) -> Unit,
    onAddAudio: () -> Unit,
    onDeleteTrack: (String) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(appString(R.string.kv_editor_mute_all), style = MaterialTheme.typography.bodyMedium)
        KrillionSwitch(
            checked = project.muteAllAudio,
            onCheckedChange = { onChange(project.copy(muteAllAudio = it)) },
        )
    }
    EditorSliderRow(
        label = "${appString(R.string.kv_editor_master_volume)}: ${(project.masterVolume * 100).roundToInt()}%",
        value = project.masterVolume,
        valueRange = 0f..2f,
        onValueChange = { onChange(project.copy(masterVolume = it)) },
    )
    Button(onClick = onAddAudio, modifier = Modifier.fillMaxWidth()) {
        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(appString(R.string.kv_editor_add_audio))
    }
    if (project.audioTracks.isEmpty()) {
        Text(
            text = appString(R.string.kv_editor_no_audio_tracks),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    } else {
        project.audioTracks.forEach { track ->
            val tEnd = track.effectiveEndMs(totalDurationMs)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, Color(0xFF8E24AA).copy(alpha = 0.45f)),
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(Color(0xFF8E24AA)))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track.title,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${formatEditorTime(track.startMs)} - ${formatEditorTime(tEnd)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(
                            onClick = {
                                onChange(
                                    project.copy(
                                        audioTracks = project.audioTracks.map {
                                            if (it.id == track.id) it.copy(muted = !it.muted) else it
                                        },
                                    ),
                                )
                            },
                        ) {
                            Icon(
                                if (track.muted) Icons.AutoMirrored.Outlined.VolumeOff else Icons.AutoMirrored.Outlined.VolumeUp,
                                contentDescription = appString(R.string.kv_editor_mute_all),
                            )
                        }
                        IconButton(onClick = { onDeleteTrack(track.id) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = appString(DesignR.string.krillion_cd_delete))
                        }
                    }

                    LayerRangeControls(
                        startMs = track.startMs,
                        endMs = tEnd,
                        totalDurationMs = totalDurationMs,
                        playheadMs = playheadMs,
                        onApplyRange = { s, e ->
                            onChange(
                                project.copy(
                                    audioTracks = VideoEditorTimelineEngine.updateAudioTrackRange(
                                        project.audioTracks, track.id, s, e, totalDurationMs,
                                    ),
                                ),
                            )
                        },
                    )

                    EditorSliderRow(
                        label = "${appString(R.string.kv_editor_layer_volume)}: ${(track.volume * 100).roundToInt()}%",
                        value = track.volume,
                        valueRange = 0f..2f,
                        onValueChange = { v ->
                            onChange(
                                project.copy(
                                    audioTracks = project.audioTracks.map {
                                        if (it.id == track.id) it.copy(volume = v) else it
                                    },
                                ),
                            )
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun LayerRangeControls(
    startMs: Long,
    endMs: Long,
    totalDurationMs: Long,
    playheadMs: Long,
    onApplyRange: (Long, Long) -> Unit,
) {
    var startText by remember(startMs) { mutableStateOf(String.format(Locale.US, "%.1f", startMs / 1000f)) }
    var endText by remember(endMs) { mutableStateOf(String.format(Locale.US, "%.1f", endMs / 1000f)) }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = startText,
                onValueChange = { startText = it },
                label = { Text(appString(R.string.kv_editor_range_a_label)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = endText,
                onValueChange = { endText = it },
                label = { Text(appString(R.string.kv_editor_range_b_label)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f),
            )
            OutlinedButton(
                onClick = {
                    val s = ((startText.replace(',', '.').toFloatOrNull() ?: (startMs / 1000f)) * 1000f).toLong()
                    val e = ((endText.replace(',', '.').toFloatOrNull() ?: (endMs / 1000f)) * 1000f).toLong()
                    onApplyRange(s, e)
                },
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            ) {
                Text(appString(R.string.kv_btn_apply))
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TextButton(
                onClick = {
                    val (cs, ce) = VideoEditorTimelineEngine.clampLayerRange(playheadMs, endMs, totalDurationMs)
                    onApplyRange(cs, ce)
                },
                modifier = Modifier.weight(1f),
            ) {
                Text(appString(R.string.kv_editor_set_a_playhead), maxLines = 1, fontSize = 11.sp)
            }
            TextButton(
                onClick = {
                    val (cs, ce) = VideoEditorTimelineEngine.clampLayerRange(startMs, playheadMs, totalDurationMs)
                    onApplyRange(cs, ce)
                },
                modifier = Modifier.weight(1f),
            ) {
                Text(appString(R.string.kv_editor_set_b_playhead), maxLines = 1, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun EditorSliderRow(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.labelMedium)
        Slider(value = value, onValueChange = onValueChange, valueRange = valueRange)
    }
}

@Composable
private fun TextLayerDialog(
    initial: EditorTextLayer,
    maxDurationMs: Long,
    playheadMs: Long,
    onDismiss: () -> Unit,
    onSave: (EditorTextLayer) -> Unit,
) {
    var text by remember(initial.id) { mutableStateOf(initial.text) }
    var startSec by remember(initial.id) { mutableStateOf(String.format(Locale.US, "%.1f", initial.startMs / 1000f)) }
    var endSec by remember(initial.id) { mutableStateOf(String.format(Locale.US, "%.1f", initial.endMs / 1000f)) }
    var sizeSp by remember(initial.id) { mutableStateOf(initial.fontSizeSp.roundToInt().toString()) }
    var colorArgb by remember(initial.id) { mutableLongStateOf(initial.colorArgb) }
    var hasBg by remember(initial.id) { mutableStateOf(initial.hasBackground) }
    var bold by remember(initial.id) { mutableStateOf(initial.bold) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(appString(if (initial.text.isEmpty()) R.string.kv_editor_add_text else R.string.kv_editor_edit_text)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text(appString(R.string.kv_editor_text_content)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startSec,
                        onValueChange = { startSec = it },
                        label = { Text(appString(R.string.kv_editor_range_a_label)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = endSec,
                        onValueChange = { endSec = it },
                        label = { Text(appString(R.string.kv_editor_range_b_label)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(
                        onClick = { startSec = String.format(Locale.US, "%.1f", playheadMs / 1000f) },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(appString(R.string.kv_editor_set_a_playhead), maxLines = 1, fontSize = 11.sp)
                    }
                    TextButton(
                        onClick = { endSec = String.format(Locale.US, "%.1f", playheadMs / 1000f) },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(appString(R.string.kv_editor_set_b_playhead), maxLines = 1, fontSize = 11.sp)
                    }
                }
                OutlinedTextField(
                    value = sizeSp,
                    onValueChange = { sizeSp = it },
                    label = { Text(appString(R.string.kv_editor_text_size)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    EDITOR_TEXT_COLORS.forEach { argb ->
                        val selected = colorArgb == argb
                        Surface(
                            modifier = Modifier
                                .size(28.dp)
                                .clickable { colorArgb = argb },
                            shape = CircleShape,
                            color = Color(argb.toInt()),
                            border = BorderStroke(if (selected) 2.5.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else Color.Gray),
                        ) {}
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = hasBg, onCheckedChange = { hasBg = it })
                    Text(appString(R.string.kv_editor_text_bg), style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.width(12.dp))
                    Checkbox(checked = bold, onCheckedChange = { bold = it })
                    Text(appString(R.string.kv_editor_text_bold), style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = text.isNotBlank(),
                onClick = {
                    val sRaw = ((startSec.replace(',', '.').toFloatOrNull() ?: 0f) * 1000f).toLong()
                    val eRaw = ((endSec.replace(',', '.').toFloatOrNull() ?: (sRaw / 1000f + 3f)) * 1000f).toLong()
                    val (sMs, eMs) = VideoEditorTimelineEngine.clampLayerRange(sRaw, eRaw, maxDurationMs)
                    val fontSp = (sizeSp.toFloatOrNull() ?: 24f).coerceIn(12f, 64f)
                    onSave(
                        initial.copy(
                            text = text.trim(),
                            startMs = sMs,
                            endMs = eMs,
                            fontSizeSp = fontSp,
                            colorArgb = colorArgb,
                            hasBackground = hasBg,
                            bold = bold,
                        ),
                    )
                },
            ) {
                Text(appString(DesignR.string.krillion_btn_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(appString(DesignR.string.krillion_btn_cancel))
            }
        },
    )
}

@Composable
private fun ExportVideoDialog(
    project: EditorProject,
    isExporting: Boolean,
    progress: Float,
    errorMessage: String?,
    exportedUri: Uri?,
    onChangeResolution: (EditorExportResolution) -> Unit,
    onToggleMute: (Boolean) -> Unit,
    onStartExport: () -> Unit,
    onCancelExport: () -> Unit,
    onOpenExported: (Uri) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(appString(R.string.kv_editor_export_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when {
                    isExporting -> {
                        Text(appString(R.string.kv_editor_export_progress, (progress * 100).roundToInt()))
                        LinearProgressIndicator(progress = { progress.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                    }
                    exportedUri != null -> {
                        Text(appString(R.string.kv_editor_export_done), color = MaterialTheme.colorScheme.primary)
                    }
                    else -> {
                        KrillionDropdownSelector(
                            items = EditorExportResolution.entries,
                            selectedItem = project.exportResolution,
                            itemLabel = { res ->
                                when (res) {
                                    EditorExportResolution.ORIGINAL -> appString(R.string.kv_editor_res_original)
                                    EditorExportResolution.P1080 -> "1080p"
                                    EditorExportResolution.P720 -> "720p"
                                    EditorExportResolution.P480 -> "480p"
                                }
                            },
                            onSelect = onChangeResolution,
                            prefixLabel = appString(R.string.kv_editor_export_resolution),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(appString(R.string.kv_editor_mute_all))
                            KrillionSwitch(checked = project.muteAllAudio, onCheckedChange = onToggleMute)
                        }
                        errorMessage?.let { err ->
                            Text(appString(R.string.kv_editor_export_failed, err), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (exportedUri != null) {
                Button(onClick = { onOpenExported(exportedUri) }) { Text(appString(R.string.kv_editor_export_open)) }
            } else {
                KrillionProgressButton(
                    text = appString(R.string.kv_editor_export_start),
                    loading = isExporting,
                    progress = progress,
                    onClick = onStartExport,
                )
            }
        },
        dismissButton = {
            if (isExporting) {
                TextButton(onClick = onCancelExport) { Text(appString(DesignR.string.krillion_btn_cancel)) }
            } else {
                TextButton(onClick = onDismiss) { Text(appString(DesignR.string.krillion_btn_close)) }
            }
        },
    )
}

private fun decodePreviewBitmap(context: android.content.Context, uri: Uri, maxDim: Int): Bitmap? = runCatching {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
        sample *= 2
    }
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
}.getOrNull()

@StringRes
private fun presetLabelRes(preset: EditorColorPreset): Int = when (preset) {
    EditorColorPreset.NONE -> R.string.kv_editor_preset_none
    EditorColorPreset.VIVID -> R.string.kv_editor_preset_vivid
    EditorColorPreset.WARM -> R.string.kv_editor_preset_warm
    EditorColorPreset.COOL -> R.string.kv_editor_preset_cool
    EditorColorPreset.BW -> R.string.kv_editor_preset_bw
    EditorColorPreset.VINTAGE -> R.string.kv_editor_preset_vintage
    EditorColorPreset.CINEMA -> R.string.kv_editor_preset_cinema
    EditorColorPreset.INVERT -> R.string.kv_editor_preset_invert
}

@Composable
private fun aspectLabel(aspect: EditorAspectRatio): String = when (aspect) {
    EditorAspectRatio.ORIGINAL -> appString(R.string.kv_editor_aspect_original)
    EditorAspectRatio.RATIO_16_9 -> "16:9"
    EditorAspectRatio.RATIO_9_16 -> "9:16"
    EditorAspectRatio.RATIO_1_1 -> "1:1"
    EditorAspectRatio.RATIO_4_5 -> "4:5"
}

private fun formatEditorTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val m = totalSec / 60L
    val s = totalSec % 60L
    return String.format(Locale.US, "%d:%02d", m, s)
}
