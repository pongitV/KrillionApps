package com.krillion.video.editor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DragIndicator
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Title
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.krillion.core.designsystem.locale.appString
import com.krillion.core.video.R
import com.krillion.video.model.EditorClip
import com.krillion.video.model.EditorProject
import com.krillion.video.model.MediaOverlayType
import com.krillion.video.model.VideoEditorTimelineEngine
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

enum class SelectedTimelineItemType {
    CLIP,
    VIDEO_LAYER,
    IMAGE_LAYER,
    TEXT_LAYER,
    AUDIO_TRACK,
}

data class SelectedTimelineItem(
    val type: SelectedTimelineItemType,
    val id: String,
)

private val COLOR_VIDEO_LAYER = Color(0xFF00ACC1)
private val COLOR_IMAGE_LAYER = Color(0xFF43A047)
private val COLOR_TEXT_LAYER = Color(0xFFFB8C00)
private val COLOR_AUDIO_LAYER = Color(0xFF8E24AA)

/**
 * Timeline visual multi-faixa com régua de tempo, agulha global cruzando todas as faixas,
 * trilha de vídeo original em estilo película e camadas A-B com visuais distintos e alças de arrasto.
 */
@Composable
fun EditorMultiTrackTimeline(
    project: EditorProject,
    totalDurationMs: Long,
    playheadMs: Long,
    selectedClipId: String,
    selectedItem: SelectedTimelineItem?,
    onSeek: (Long) -> Unit,
    onSelectClip: (String) -> Unit,
    onReorderClipPreview: (List<EditorClip>) -> Unit,
    onReorderClipCommit: (String) -> Unit,
    onMoveSelectedClip: (Int) -> Unit,
    onSelectLayerItem: (SelectedTimelineItem) -> Unit,
    onPreviewMediaRange: (layerId: String, startMs: Long, endMs: Long) -> Unit,
    onCommitMediaRange: (layerId: String, startMs: Long, endMs: Long) -> Unit,
    onPreviewTextRange: (layerId: String, startMs: Long, endMs: Long) -> Unit,
    onCommitTextRange: (layerId: String, startMs: Long, endMs: Long) -> Unit,
    onPreviewAudioRange: (trackId: String, startMs: Long, endMs: Long) -> Unit,
    onCommitAudioRange: (trackId: String, startMs: Long, endMs: Long) -> Unit,
    onQuickAddVideoLayer: () -> Unit,
    onQuickAddImageLayer: () -> Unit,
    onQuickAddTextLayer: () -> Unit,
    onQuickAddAudioTrack: () -> Unit,
) {
    val density = LocalDensity.current
    val safeTotalMs = totalDurationMs.coerceAtLeast(1000L)
    val latestProject by rememberUpdatedState(project)
    val selectedIdx = project.clips.indexOfFirst { it.id == selectedClipId }.coerceAtLeast(0)
    val playheadColor = MaterialTheme.colorScheme.error
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
    val videoLayerColor = COLOR_VIDEO_LAYER
    val imageLayerColor = COLOR_IMAGE_LAYER
    val textLayerColor = COLOR_TEXT_LAYER
    val audioLayerColor = COLOR_AUDIO_LAYER

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Cabeçalho da faixa principal com controles de reordenação
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Videocam,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "${appString(R.string.kv_editor_track_video)} (${selectedIdx + 1}/${project.clips.size})",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (project.clips.size > 1) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            enabled = selectedIdx > 0,
                            onClick = { onMoveSelectedClip(-1) },
                            modifier = Modifier.size(28.dp),
                        ) {
                            Icon(Icons.Outlined.ChevronLeft, contentDescription = appString(R.string.kv_editor_move_left), modifier = Modifier.size(18.dp))
                        }
                        IconButton(
                            enabled = selectedIdx < project.clips.lastIndex,
                            onClick = { onMoveSelectedClip(1) },
                            modifier = Modifier.size(28.dp),
                        ) {
                            Icon(Icons.Outlined.ChevronRight, contentDescription = appString(R.string.kv_editor_move_right), modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            // Área sincronizada: régua + vídeo original + todas as camadas + agulha global
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .drawBehind {
                        val cols = 4
                        for (i in 1 until cols) {
                            val x = size.width * (i.toFloat() / cols.toFloat())
                            drawLine(
                                color = gridColor,
                                start = Offset(x, 0f),
                                end = Offset(x, size.height),
                                strokeWidth = 1.dp.toPx(),
                            )
                        }
                    },
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    // Régua de tempo interativa
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(22.dp)
                            .pointerInput(safeTotalMs) {
                                detectTapGestures { offset ->
                                    val w = size.width.toFloat().coerceAtLeast(1f)
                                    onSeek(((offset.x / w).coerceIn(0f, 1f) * safeTotalMs).toLong())
                                }
                            }
                            .pointerInput(safeTotalMs) {
                                detectHorizontalDragGestures { change, _ ->
                                    change.consume()
                                    val w = size.width.toFloat().coerceAtLeast(1f)
                                    onSeek(((change.position.x / w).coerceIn(0f, 1f) * safeTotalMs).toLong())
                                }
                            },
                    ) {
                        val tickColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val minorCount = 16
                            for (i in 0..minorCount) {
                                val x = size.width * (i.toFloat() / minorCount.toFloat())
                                val isMajor = i % 4 == 0
                                drawLine(
                                    color = tickColor,
                                    start = Offset(x, if (isMajor) size.height * 0.42f else size.height * 0.72f),
                                    end = Offset(x, size.height),
                                    strokeWidth = if (isMajor) 1.5.dp.toPx() else 1.dp.toPx(),
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            listOf(0f, 0.25f, 0.5f, 0.75f, 1f).forEach { frac ->
                                Text(
                                    text = formatTimelineClock((safeTotalMs * frac).toLong()),
                                    fontSize = 9.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    // Linha 1: Faixa principal de vídeo (película com furos)
                    var draggingClipId by remember { mutableStateOf<String?>(null) }
                    var dragOffsetPx by remember { mutableFloatStateOf(0f) }

                    BoxWithConstraints(
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                    ) {
                        val trackWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
                        val gapPx = with(density) { 3.dp.toPx() }
                        val totalGapPx = gapPx * (project.clips.size - 1).coerceAtLeast(0)
                        val usableWidthPx = (trackWidthPx - totalGapPx).coerceAtLeast(1f)
                        val rawWeights = project.clips.map {
                            (it.effectiveDurationMs.toFloat() / safeTotalMs.toFloat()).coerceAtLeast(0.12f)
                        }
                        val weightSum = rawWeights.sum().coerceAtLeast(0.01f)
                        val widthsPx = rawWeights.map { (it / weightSum) * usableWidthPx }

                        var cursorXPx = 0f
                        project.clips.forEachIndexed { index, clip ->
                            val clipStartX = cursorXPx
                            val clipWidthPx = widthsPx[index]
                            cursorXPx += clipWidthPx + gapPx
                            val isSelected = selectedItem?.type == SelectedTimelineItemType.CLIP && selectedItem.id == clip.id ||
                                (selectedItem == null && clip.id == selectedClipId)
                            val isDragging = draggingClipId == clip.id
                            val sprocketColor = Color.White.copy(alpha = 0.22f)

                            key(clip.id) {
                                Surface(
                                    modifier = Modifier
                                        .offset { IntOffset(clipStartX.roundToInt(), 0) }
                                        .width(with(density) { clipWidthPx.toDp() })
                                        .fillMaxHeight()
                                        .zIndex(if (isDragging) 10f else if (isSelected) 2f else 0f)
                                        .graphicsLayer {
                                            if (isDragging) {
                                                translationX = dragOffsetPx
                                                scaleX = 1.03f
                                                scaleY = 1.03f
                                            }
                                        }
                                        .pointerInput(clip.id, trackWidthPx) {
                                            detectHorizontalDragGestures(
                                                onDragStart = {
                                                    onSelectClip(clip.id)
                                                    onSelectLayerItem(SelectedTimelineItem(SelectedTimelineItemType.CLIP, clip.id))
                                                    draggingClipId = clip.id
                                                    dragOffsetPx = 0f
                                                },
                                                onHorizontalDrag = { change, dragAmount ->
                                                    val clipsNow = latestProject.clips
                                                    if (clipsNow.size <= 1) return@detectHorizontalDragGestures
                                                    change.consume()
                                                    dragOffsetPx += dragAmount
                                                    val curIdx = clipsNow.indexOfFirst { it.id == clip.id }
                                                    if (curIdx < 0) return@detectHorizontalDragGestures

                                                    val nowTotalDur = VideoEditorTimelineEngine.totalDurationMs(clipsNow).coerceAtLeast(100L).toFloat()
                                                    val nowGapTotal = gapPx * (clipsNow.size - 1).coerceAtLeast(0)
                                                    val nowUsable = (trackWidthPx - nowGapTotal).coerceAtLeast(1f)
                                                    val nowWeights = clipsNow.map { (it.effectiveDurationMs.toFloat() / nowTotalDur).coerceAtLeast(0.12f) }
                                                    val nowSum = nowWeights.sum().coerceAtLeast(0.01f)
                                                    val nowWidths = nowWeights.map { (it / nowSum) * nowUsable }

                                                    if (dragOffsetPx > 0f && curIdx < clipsNow.lastIndex) {
                                                        val neighborW = nowWidths[curIdx + 1]
                                                        if (dragOffsetPx > neighborW * 0.5f) {
                                                            onReorderClipPreview(VideoEditorTimelineEngine.reorderClip(clipsNow, curIdx, curIdx + 1))
                                                            dragOffsetPx -= (neighborW + gapPx)
                                                        }
                                                    } else if (dragOffsetPx < 0f && curIdx > 0) {
                                                        val neighborW = nowWidths[curIdx - 1]
                                                        if (-dragOffsetPx > neighborW * 0.5f) {
                                                            onReorderClipPreview(VideoEditorTimelineEngine.reorderClip(clipsNow, curIdx, curIdx - 1))
                                                            dragOffsetPx += (neighborW + gapPx)
                                                        }
                                                    }
                                                },
                                                onDragEnd = {
                                                    draggingClipId = null
                                                    dragOffsetPx = 0f
                                                    onReorderClipCommit(clip.id)
                                                },
                                                onDragCancel = {
                                                    draggingClipId = null
                                                    dragOffsetPx = 0f
                                                },
                                            )
                                        }
                                        .clickable {
                                            onSelectClip(clip.id)
                                            onSelectLayerItem(SelectedTimelineItem(SelectedTimelineItemType.CLIP, clip.id))
                                            onSeek(VideoEditorTimelineEngine.clipStartGlobalMs(project.clips, clip.id))
                                        },
                                    shape = RoundedCornerShape(7.dp),
                                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest,
                                    border = BorderStroke(
                                        width = if (isDragging || isSelected) 2.dp else 1.dp,
                                        color = if (isDragging || isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                    ),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .drawBehind {
                                                val step = 12.dp.toPx()
                                                val holeW = 6.dp.toPx()
                                                val holeH = 3.dp.toPx()
                                                var x = 4.dp.toPx()
                                                while (x + holeW < size.width - 2.dp.toPx()) {
                                                    drawRoundRect(
                                                        color = sprocketColor,
                                                        topLeft = Offset(x, 2.dp.toPx()),
                                                        size = Size(holeW, holeH),
                                                        cornerRadius = CornerRadius(1.dp.toPx()),
                                                    )
                                                    drawRoundRect(
                                                        color = sprocketColor,
                                                        topLeft = Offset(x, size.height - 5.dp.toPx()),
                                                        size = Size(holeW, holeH),
                                                        cornerRadius = CornerRadius(1.dp.toPx()),
                                                    )
                                                    x += step
                                                }
                                            }
                                            .padding(horizontal = 6.dp, vertical = 6.dp),
                                        contentAlignment = Alignment.CenterStart,
                                    ) {
                                        Column {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                if (project.clips.size > 1) {
                                                    Icon(Icons.Outlined.DragIndicator, contentDescription = null, modifier = Modifier.size(12.dp))
                                                }
                                                Text(
                                                    text = "#${index + 1} ${clip.title}",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                            Text(
                                                text = "${formatTimelineClock(clip.trimStartMs)}-${formatTimelineClock(clip.trimEndMs)} (${clip.speed}x)",
                                                fontSize = 9.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Camadas de Vídeo (PiP)
                    project.mediaLayers.filter { it.type == MediaOverlayType.VIDEO }.forEach { layer ->
                        val isSel = selectedItem?.type == SelectedTimelineItemType.VIDEO_LAYER && selectedItem.id == layer.id
                        TimelineLayerLane(
                            totalDurationMs = safeTotalMs,
                            startMs = layer.startMs,
                            endMs = layer.endMs,
                            label = layer.title,
                            icon = Icons.Outlined.Videocam,
                            accentColor = videoLayerColor,
                            patternKind = LayerPatternKind.FILMSTRIP,
                            volumeLevel = if (layer.muted) 0f else layer.volume,
                            selected = isSel,
                            onSelect = {
                                onSelectLayerItem(SelectedTimelineItem(SelectedTimelineItemType.VIDEO_LAYER, layer.id))
                                onSeek(layer.startMs)
                            },
                            onPreviewRange = { s, e -> onPreviewMediaRange(layer.id, s, e) },
                            onCommitRange = { s, e -> onCommitMediaRange(layer.id, s, e) },
                        )
                    }

                    // Camadas de Imagem
                    project.mediaLayers.filter { it.type == MediaOverlayType.IMAGE }.forEach { layer ->
                        val isSel = selectedItem?.type == SelectedTimelineItemType.IMAGE_LAYER && selectedItem.id == layer.id
                        TimelineLayerLane(
                            totalDurationMs = safeTotalMs,
                            startMs = layer.startMs,
                            endMs = layer.endMs,
                            label = layer.title,
                            icon = Icons.Outlined.Image,
                            accentColor = imageLayerColor,
                            patternKind = LayerPatternKind.PHOTO_HATCH,
                            volumeLevel = 1f,
                            selected = isSel,
                            onSelect = {
                                onSelectLayerItem(SelectedTimelineItem(SelectedTimelineItemType.IMAGE_LAYER, layer.id))
                                onSeek(layer.startMs)
                            },
                            onPreviewRange = { s, e -> onPreviewMediaRange(layer.id, s, e) },
                            onCommitRange = { s, e -> onCommitMediaRange(layer.id, s, e) },
                        )
                    }

                    // Camadas de Texto
                    project.textLayers.forEach { layer ->
                        val isSel = selectedItem?.type == SelectedTimelineItemType.TEXT_LAYER && selectedItem.id == layer.id
                        TimelineLayerLane(
                            totalDurationMs = safeTotalMs,
                            startMs = layer.startMs,
                            endMs = layer.endMs,
                            label = layer.text.ifBlank { "Text" },
                            icon = Icons.Outlined.Title,
                            accentColor = textLayerColor,
                            patternKind = LayerPatternKind.TEXT_RULED,
                            volumeLevel = 1f,
                            selected = isSel,
                            onSelect = {
                                onSelectLayerItem(SelectedTimelineItem(SelectedTimelineItemType.TEXT_LAYER, layer.id))
                                onSeek(layer.startMs)
                            },
                            onPreviewRange = { s, e -> onPreviewTextRange(layer.id, s, e) },
                            onCommitRange = { s, e -> onCommitTextRange(layer.id, s, e) },
                        )
                    }

                    // Camadas de Áudio
                    project.audioTracks.forEach { track ->
                        val isSel = selectedItem?.type == SelectedTimelineItemType.AUDIO_TRACK && selectedItem.id == track.id
                        val tStart = track.startMs.coerceIn(0L, safeTotalMs)
                        val tEnd = track.effectiveEndMs(safeTotalMs)
                        TimelineLayerLane(
                            totalDurationMs = safeTotalMs,
                            startMs = tStart,
                            endMs = tEnd,
                            label = track.title,
                            icon = Icons.Outlined.GraphicEq,
                            accentColor = audioLayerColor,
                            patternKind = LayerPatternKind.AUDIO_WAVEFORM,
                            volumeLevel = if (track.muted) 0f else track.volume,
                            selected = isSel,
                            onSelect = {
                                onSelectLayerItem(SelectedTimelineItem(SelectedTimelineItemType.AUDIO_TRACK, track.id))
                                onSeek(tStart)
                            },
                            onPreviewRange = { s, e -> onPreviewAudioRange(track.id, s, e) },
                            onCommitRange = { s, e -> onCommitAudioRange(track.id, s, e) },
                        )
                    }

                    if (project.mediaLayers.isEmpty() && project.textLayers.isEmpty() && project.audioTracks.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.6f))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = appString(R.string.kv_editor_timeline_empty_layers),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                // Agulha vertical global cruzando régua + vídeo original + todas as camadas
                BoxWithConstraints(modifier = Modifier.matchParentSize()) {
                    val widthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
                    val frac = (playheadMs.toFloat() / safeTotalMs.toFloat()).coerceIn(0f, 1f)
                    val xOffset = (frac * widthPx).roundToInt()
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(xOffset - with(density) { 1.dp.roundToPx() }, 0) }
                            .width(2.dp)
                            .fillMaxHeight()
                            .background(playheadColor),
                    )
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(xOffset - with(density) { 5.dp.roundToPx() }, 0) }
                            .size(10.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(playheadColor),
                    )
                }
            }

            // Atalhos rápidos para adicionar qualquer camada direto pela timeline
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                QuickAddLayerPill(
                    label = appString(R.string.kv_editor_quick_add_video),
                    icon = Icons.Outlined.Videocam,
                    accent = videoLayerColor,
                    onClick = onQuickAddVideoLayer,
                )
                QuickAddLayerPill(
                    label = appString(R.string.kv_editor_quick_add_image),
                    icon = Icons.Outlined.Image,
                    accent = imageLayerColor,
                    onClick = onQuickAddImageLayer,
                )
                QuickAddLayerPill(
                    label = appString(R.string.kv_editor_quick_add_text),
                    icon = Icons.Outlined.Title,
                    accent = textLayerColor,
                    onClick = onQuickAddTextLayer,
                )
                QuickAddLayerPill(
                    label = appString(R.string.kv_editor_quick_add_audio),
                    icon = Icons.Outlined.GraphicEq,
                    accent = audioLayerColor,
                    onClick = onQuickAddAudioTrack,
                )
            }
        }
    }
}

private enum class LayerPatternKind {
    FILMSTRIP,
    PHOTO_HATCH,
    TEXT_RULED,
    AUDIO_WAVEFORM,
}

@Composable
private fun TimelineLayerLane(
    totalDurationMs: Long,
    startMs: Long,
    endMs: Long,
    label: String,
    icon: ImageVector,
    accentColor: Color,
    patternKind: LayerPatternKind,
    volumeLevel: Float,
    selected: Boolean,
    onSelect: () -> Unit,
    onPreviewRange: (Long, Long) -> Unit,
    onCommitRange: (Long, Long) -> Unit,
) {
    val density = LocalDensity.current
    val safeTotal = totalDurationMs.coerceAtLeast(1000L)
    val latestStart by rememberUpdatedState(startMs)
    val latestEnd by rememberUpdatedState(endMs)
    val latestOnPreview by rememberUpdatedState(onPreviewRange)
    val latestOnCommit by rememberUpdatedState(onCommitRange)

    var dragAnchorStart by remember { mutableLongStateOf(startMs) }
    var dragAnchorEnd by remember { mutableLongStateOf(endMs) }
    var dragAccumPx by remember { mutableFloatStateOf(0f) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.45f)),
    ) {
        val laneWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val clampedStart = startMs.coerceIn(0L, (safeTotal - VideoEditorTimelineEngine.MIN_CLIP_DURATION_MS).coerceAtLeast(0L))
        val clampedEnd = endMs.coerceIn(clampedStart + VideoEditorTimelineEngine.MIN_CLIP_DURATION_MS, safeTotal)
        val leftPx = (clampedStart.toFloat() / safeTotal.toFloat()) * laneWidthPx
        val minBarPx = with(density) { 40.dp.toPx() }
        val rawWidthPx = ((clampedEnd - clampedStart).toFloat() / safeTotal.toFloat()) * laneWidthPx
        val barWidthPx = rawWidthPx.coerceAtLeast(minBarPx).coerceAtMost(laneWidthPx - leftPx)

        val bgFill = accentColor.copy(alpha = if (selected) 0.36f else 0.24f)
        val borderStrokeColor = if (selected) accentColor else accentColor.copy(alpha = 0.72f)
        val patternColor = accentColor.copy(alpha = if (volumeLevel <= 0.01f && patternKind == LayerPatternKind.AUDIO_WAVEFORM) 0.2f else 0.55f)

        Box(
            modifier = Modifier
                .offset { IntOffset(leftPx.roundToInt(), 0) }
                .width(with(density) { barWidthPx.toDp() })
                .fillMaxHeight()
                .clip(RoundedCornerShape(6.dp))
                .background(bgFill)
                .drawBehind {
                    when (patternKind) {
                        LayerPatternKind.FILMSTRIP -> {
                            val step = 10.dp.toPx()
                            var x = 4.dp.toPx()
                            while (x < size.width - 4.dp.toPx()) {
                                drawRect(patternColor, Offset(x, 1.5.dp.toPx()), Size(4.dp.toPx(), 2.dp.toPx()))
                                drawRect(patternColor, Offset(x, size.height - 3.5.dp.toPx()), Size(4.dp.toPx(), 2.dp.toPx()))
                                x += step
                            }
                        }
                        LayerPatternKind.PHOTO_HATCH -> {
                            val step = 12.dp.toPx()
                            var x = -size.height
                            while (x < size.width + size.height) {
                                drawLine(
                                    color = patternColor.copy(alpha = 0.28f),
                                    start = Offset(x, size.height),
                                    end = Offset(x + size.height, 0f),
                                    strokeWidth = 1.5.dp.toPx(),
                                )
                                x += step
                            }
                        }
                        LayerPatternKind.TEXT_RULED -> {
                            drawRect(
                                color = patternColor.copy(alpha = 0.5f),
                                topLeft = Offset(0f, size.height - 3.dp.toPx()),
                                size = Size(size.width, 3.dp.toPx()),
                            )
                        }
                        LayerPatternKind.AUDIO_WAVEFORM -> {
                            val ampScale = volumeLevel.coerceIn(0.1f, 1.4f).let { if (volumeLevel <= 0.01f) 0.12f else (it / 1.4f) }
                            val barW = 2.dp.toPx()
                            val gap = 2.5.dp.toPx()
                            val midY = size.height / 2f
                            val seed = abs(label.hashCode() % 17)
                            var idx = 0
                            var x = 6.dp.toPx()
                            while (x < size.width - 6.dp.toPx()) {
                                val wave = abs(sin((idx + seed) * 0.75)).toFloat()
                                val h = (4.dp.toPx() + wave * (size.height - 10.dp.toPx()) * ampScale).coerceAtMost(size.height - 6.dp.toPx())
                                drawRoundRect(
                                    color = patternColor,
                                    topLeft = Offset(x, midY - h / 2f),
                                    size = Size(barW, h),
                                    cornerRadius = CornerRadius(1.dp.toPx()),
                                )
                                x += barW + gap
                                idx++
                            }
                        }
                    }
                }
                .clickable { onSelect() },
        ) {
            // Borda colorida da barra
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = Color.Transparent,
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(if (selected) 2.dp else 1.dp, borderStrokeColor),
            ) {}

            // Conteúdo central arrastável para deslocar todo o bloco [A, B]
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp)
                    .pointerInput(safeTotal, laneWidthPx) {
                        detectHorizontalDragGestures(
                            onDragStart = {
                                onSelect()
                                dragAnchorStart = latestStart
                                dragAnchorEnd = latestEnd
                                dragAccumPx = 0f
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                dragAccumPx += dragAmount
                                val deltaMs = ((dragAccumPx / laneWidthPx) * safeTotal).toLong()
                                val (s, e) = VideoEditorTimelineEngine.shiftLayerRange(dragAnchorStart, dragAnchorEnd, deltaMs, safeTotal)
                                latestOnPreview(s, e)
                            },
                            onDragEnd = {
                                latestOnCommit(latestStart, latestEnd)
                            },
                        )
                    },
                contentAlignment = Alignment.CenterStart,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = "$label  ${formatTimelineClock(clampedStart)}-${formatTimelineClock(clampedEnd)}",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Alça esquerda (A) para ajustar início
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(12.dp)
                    .fillMaxHeight()
                    .background(accentColor.copy(alpha = if (selected) 0.92f else 0.7f))
                    .pointerInput(safeTotal, laneWidthPx) {
                        detectHorizontalDragGestures(
                            onDragStart = {
                                onSelect()
                                dragAnchorStart = latestStart
                                dragAnchorEnd = latestEnd
                                dragAccumPx = 0f
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                dragAccumPx += dragAmount
                                val deltaMs = ((dragAccumPx / laneWidthPx) * safeTotal).toLong()
                                val (s, e) = VideoEditorTimelineEngine.clampLayerRange(dragAnchorStart + deltaMs, dragAnchorEnd, safeTotal)
                                latestOnPreview(s, e)
                            },
                            onDragEnd = {
                                latestOnCommit(latestStart, latestEnd)
                            },
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(14.dp)
                        .clip(RoundedCornerShape(1.dp))
                        .background(Color.White),
                )
            }

            // Alça direita (B) para ajustar fim
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(12.dp)
                    .fillMaxHeight()
                    .background(accentColor.copy(alpha = if (selected) 0.92f else 0.7f))
                    .pointerInput(safeTotal, laneWidthPx) {
                        detectHorizontalDragGestures(
                            onDragStart = {
                                onSelect()
                                dragAnchorStart = latestStart
                                dragAnchorEnd = latestEnd
                                dragAccumPx = 0f
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                dragAccumPx += dragAmount
                                val deltaMs = ((dragAccumPx / laneWidthPx) * safeTotal).toLong()
                                val (s, e) = VideoEditorTimelineEngine.clampLayerRange(dragAnchorStart, dragAnchorEnd + deltaMs, safeTotal)
                                latestOnPreview(s, e)
                            },
                            onDragEnd = {
                                latestOnCommit(latestStart, latestEnd)
                            },
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(14.dp)
                        .clip(RoundedCornerShape(1.dp))
                        .background(Color.White),
                )
            }
        }
    }
}

@Composable
private fun QuickAddLayerPill(
    label: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier.clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(Icons.Outlined.Add, contentDescription = null, tint = accent, modifier = Modifier.size(13.dp))
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(13.dp))
            Text(
                text = label,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}

private fun formatTimelineClock(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val m = totalSec / 60L
    val s = totalSec % 60L
    return String.format(Locale.US, "%d:%02d", m, s)
}
