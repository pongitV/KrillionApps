package com.krillion.video.model

import kotlin.math.roundToLong

enum class EditorColorPreset {
    NONE,
    VIVID,
    WARM,
    COOL,
    BW,
    VINTAGE,
    CINEMA,
    INVERT,
}

enum class EditorAspectRatio(val ratioFloat: Float?) {
    ORIGINAL(null),
    RATIO_16_9(16f / 9f),
    RATIO_9_16(9f / 16f),
    RATIO_1_1(1f),
    RATIO_4_5(4f / 5f),
}

enum class EditorExportResolution(val targetHeight: Int?) {
    ORIGINAL(null),
    P1080(1080),
    P720(720),
    P480(480),
}

enum class MediaOverlayType {
    IMAGE,
    VIDEO,
}

data class EditorClip(
    val id: String,
    val uriString: String,
    val title: String,
    val sourceDurationMs: Long,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = sourceDurationMs.coerceAtLeast(1000L),
    val speed: Float = 1.0f,
    val volume: Float = 1.0f,
    val muted: Boolean = false,
) {
    val trimmedSourceDurationMs: Long
        get() = (trimEndMs - trimStartMs).coerceAtLeast(250L)

    val effectiveDurationMs: Long
        get() {
            val safeSpeed = speed.coerceIn(0.25f, 4.0f)
            return (trimmedSourceDurationMs.toDouble() / safeSpeed.toDouble())
                .roundToLong()
                .coerceAtLeast(100L)
        }
}

data class EditorMediaOverlayLayer(
    val id: String,
    val type: MediaOverlayType,
    val uriString: String,
    val title: String,
    val startMs: Long,
    val endMs: Long,
    val sourceDurationMs: Long = 0L,
    val sourceTrimStartMs: Long = 0L,
    val posX: Float = 0.5f,
    val posY: Float = 0.5f,
    val scale: Float = 0.38f,
    val opacity: Float = 1.0f,
    val muted: Boolean = false,
    val volume: Float = 0.8f,
) {
    val durationMs: Long get() = (endMs - startMs).coerceAtLeast(250L)
}

data class EditorTextLayer(
    val id: String,
    val text: String,
    val startMs: Long,
    val endMs: Long,
    val posX: Float = 0.5f,
    val posY: Float = 0.8f,
    val fontSizeSp: Float = 24f,
    val colorArgb: Long = 0xFFFFFFFFL,
    val hasBackground: Boolean = true,
    val bold: Boolean = true,
)

data class EditorAudioTrack(
    val id: String,
    val uriString: String,
    val title: String,
    val offsetMs: Long = 0L,
    val durationMs: Long = 0L,
    val endMs: Long = 0L,
    val sourceStartMs: Long = 0L,
    val volume: Float = 0.8f,
    val muted: Boolean = false,
) {
    val startMs: Long get() = offsetMs.coerceAtLeast(0L)

    fun effectiveEndMs(projectDurationMs: Long): Long {
        val maxTarget = projectDurationMs.coerceAtLeast(startMs + VideoEditorTimelineEngine.MIN_CLIP_DURATION_MS)
        val fallbackEnd = if (durationMs > 0L) startMs + durationMs else maxTarget
        val raw = if (endMs > startMs) endMs else fallbackEnd
        return raw.coerceIn(startMs + VideoEditorTimelineEngine.MIN_CLIP_DURATION_MS, maxTarget)
    }

    fun effectiveLengthMs(projectDurationMs: Long): Long =
        (effectiveEndMs(projectDurationMs) - startMs).coerceAtLeast(VideoEditorTimelineEngine.MIN_CLIP_DURATION_MS)
}

data class EditorProject(
    val clips: List<EditorClip>,
    val mediaLayers: List<EditorMediaOverlayLayer> = emptyList(),
    val audioTracks: List<EditorAudioTrack> = emptyList(),
    val textLayers: List<EditorTextLayer> = emptyList(),
    val brightness: Float = 0f,
    val contrast: Float = 0f,
    val saturation: Float = 0f,
    val hue: Float = 0f,
    val colorPreset: EditorColorPreset = EditorColorPreset.NONE,
    val rotationDegrees: Int = 0,
    val flipHorizontal: Boolean = false,
    val flipVertical: Boolean = false,
    val aspectRatio: EditorAspectRatio = EditorAspectRatio.ORIGINAL,
    val fadeInMs: Long = 0L,
    val fadeOutMs: Long = 0L,
    val exportResolution: EditorExportResolution = EditorExportResolution.ORIGINAL,
    val masterVolume: Float = 1.0f,
    val muteAllAudio: Boolean = false,
)

/**
 * Motor puro de timeline multi-clipe e camadas A-B para o editor estilo KineMaster.
 */
object VideoEditorTimelineEngine {
    const val MIN_CLIP_DURATION_MS = 250L

    fun totalDurationMs(clips: List<EditorClip>): Long =
        clips.sumOf { it.effectiveDurationMs }.coerceAtLeast(0L)

    /**
     * Converte uma posição global da timeline para `(indiceDoClipe, deslocamentoLocalEmMs)`.
     */
    fun globalToClipPosition(clips: List<EditorClip>, globalMs: Long): Pair<Int, Long> {
        if (clips.isEmpty()) return 0 to 0L
        var remaining = globalMs.coerceAtLeast(0L)
        for (i in clips.indices) {
            val dur = clips[i].effectiveDurationMs
            if (remaining < dur || i == clips.lastIndex) {
                return i to remaining.coerceIn(0L, dur)
            }
            remaining -= dur
        }
        return clips.lastIndex to clips.last().effectiveDurationMs
    }

    /**
     * Converte `(indiceDoClipe, deslocamentoLocalEmMs)` para a posição global da timeline.
     */
    fun clipToGlobalPosition(clips: List<EditorClip>, clipIndex: Int, localPlaybackMs: Long): Long {
        if (clips.isEmpty()) return 0L
        val safeIdx = clipIndex.coerceIn(0, clips.lastIndex)
        var offset = 0L
        for (i in 0 until safeIdx) {
            offset += clips[i].effectiveDurationMs
        }
        val localClamped = localPlaybackMs.coerceIn(0L, clips[safeIdx].effectiveDurationMs)
        return offset + localClamped
    }

    /**
     * Divide o clipe sob [globalMs] preservando velocidade, volume e mudo.
     */
    fun splitClipAt(clips: List<EditorClip>, globalMs: Long, newId: String): List<EditorClip> {
        if (clips.isEmpty()) return clips
        val (idx, localPlaybackMs) = globalToClipPosition(clips, globalMs)
        val clip = clips[idx]
        val safeSpeed = clip.speed.coerceIn(0.25f, 4.0f)
        val localSourceOffset = (localPlaybackMs.toDouble() * safeSpeed.toDouble()).roundToLong()
        val splitPoint = clip.trimStartMs + localSourceOffset
        if (splitPoint - clip.trimStartMs < MIN_CLIP_DURATION_MS ||
            clip.trimEndMs - splitPoint < MIN_CLIP_DURATION_MS
        ) {
            return clips
        }
        val first = clip.copy(trimEndMs = splitPoint)
        val second = clip.copy(id = newId, trimStartMs = splitPoint)
        return clips.toMutableList().apply {
            set(idx, first)
            add(idx + 1, second)
        }
    }

    /**
     * Remove um clipe mantendo sempre pelo menos 1 clipe na timeline.
     */
    fun deleteClip(clips: List<EditorClip>, clipId: String): List<EditorClip> {
        if (clips.size <= 1) return clips
        return clips.filterNot { it.id == clipId }.ifEmpty { clips }
    }

    fun duplicateClip(clips: List<EditorClip>, clipId: String, newId: String): List<EditorClip> {
        val idx = clips.indexOfFirst { it.id == clipId }
        if (idx < 0) return clips
        val copy = clips[idx].copy(id = newId)
        return clips.toMutableList().apply { add(idx + 1, copy) }
    }

    fun moveClip(clips: List<EditorClip>, clipId: String, delta: Int): List<EditorClip> {
        val idx = clips.indexOfFirst { it.id == clipId }
        if (idx < 0 || delta == 0) return clips
        val target = (idx + delta).coerceIn(0, clips.lastIndex)
        if (target == idx) return clips
        return clips.toMutableList().apply {
            val item = removeAt(idx)
            add(target, item)
        }
    }

    /**
     * Move um clipe diretamente de [fromIndex] para [toIndex], retornando uma nova lista ordenada.
     */
    fun reorderClip(clips: List<EditorClip>, fromIndex: Int, toIndex: Int): List<EditorClip> {
        if (clips.size <= 1 || fromIndex !in clips.indices) return clips
        val target = toIndex.coerceIn(0, clips.lastIndex)
        if (fromIndex == target) return clips
        return clips.toMutableList().apply {
            val item = removeAt(fromIndex)
            add(target, item)
        }
    }

    /**
     * Calcula o tempo global de início (ms) do clipe [clipId] na timeline atual.
     */
    fun clipStartGlobalMs(clips: List<EditorClip>, clipId: String): Long {
        var offset = 0L
        for (clip in clips) {
            if (clip.id == clipId) return offset
            offset += clip.effectiveDurationMs
        }
        return 0L
    }

    fun updateClipTrim(clips: List<EditorClip>, clipId: String, startMs: Long, endMs: Long): List<EditorClip> {
        return clips.map { clip ->
            if (clip.id != clipId) {
                clip
            } else {
                val maxDur = clip.sourceDurationMs.coerceAtLeast(MIN_CLIP_DURATION_MS)
                val safeStart = startMs.coerceIn(0L, (maxDur - MIN_CLIP_DURATION_MS).coerceAtLeast(0L))
                val safeEnd = endMs.coerceIn(safeStart + MIN_CLIP_DURATION_MS, maxDur)
                clip.copy(trimStartMs = safeStart, trimEndMs = safeEnd)
            }
        }
    }

    fun clampLayerRange(
        startMs: Long,
        endMs: Long,
        maxDurationMs: Long,
        minLengthMs: Long = MIN_CLIP_DURATION_MS,
    ): Pair<Long, Long> {
        val safeMax = maxDurationMs.coerceAtLeast(minLengthMs)
        val safeStart = startMs.coerceIn(0L, (safeMax - minLengthMs).coerceAtLeast(0L))
        val safeEnd = endMs.coerceIn(safeStart + minLengthMs, safeMax)
        return safeStart to safeEnd
    }

    fun shiftLayerRange(
        startMs: Long,
        endMs: Long,
        deltaMs: Long,
        maxDurationMs: Long,
    ): Pair<Long, Long> {
        val safeMax = maxDurationMs.coerceAtLeast(MIN_CLIP_DURATION_MS)
        val length = (endMs - startMs).coerceIn(MIN_CLIP_DURATION_MS, safeMax)
        val shiftedStart = (startMs + deltaMs).coerceIn(0L, (safeMax - length).coerceAtLeast(0L))
        return shiftedStart to (shiftedStart + length)
    }

    fun activeTextLayers(layers: List<EditorTextLayer>, globalMs: Long): List<EditorTextLayer> =
        layers.filter { globalMs in it.startMs..it.endMs }

    fun activeMediaLayers(layers: List<EditorMediaOverlayLayer>, globalMs: Long): List<EditorMediaOverlayLayer> =
        layers.filter { globalMs in it.startMs..it.endMs }

    fun activeAudioTracks(
        tracks: List<EditorAudioTrack>,
        globalMs: Long,
        projectDurationMs: Long,
    ): List<EditorAudioTrack> =
        tracks.filter { track ->
            globalMs in track.startMs..track.effectiveEndMs(projectDurationMs)
        }

    fun updateMediaLayerRange(
        layers: List<EditorMediaOverlayLayer>,
        layerId: String,
        startMs: Long,
        endMs: Long,
        maxDurationMs: Long,
    ): List<EditorMediaOverlayLayer> {
        val (safeStart, safeEnd) = clampLayerRange(startMs, endMs, maxDurationMs)
        return layers.map { layer ->
            if (layer.id == layerId) {
                layer.copy(startMs = safeStart, endMs = safeEnd)
            } else {
                layer
            }
        }
    }

    fun updateAudioTrackRange(
        tracks: List<EditorAudioTrack>,
        trackId: String,
        startMs: Long,
        endMs: Long,
        maxDurationMs: Long,
    ): List<EditorAudioTrack> {
        val (safeStart, safeEnd) = clampLayerRange(startMs, endMs, maxDurationMs)
        return tracks.map { track ->
            if (track.id == trackId) {
                track.copy(offsetMs = safeStart, endMs = safeEnd)
            } else {
                track
            }
        }
    }

    fun updateTextLayerRange(
        layers: List<EditorTextLayer>,
        layerId: String,
        startMs: Long,
        endMs: Long,
        maxDurationMs: Long,
    ): List<EditorTextLayer> {
        val (safeStart, safeEnd) = clampLayerRange(startMs, endMs, maxDurationMs)
        return layers.map { layer ->
            if (layer.id == layerId) {
                layer.copy(startMs = safeStart, endMs = safeEnd)
            } else {
                layer
            }
        }
    }
}

/**
 * Pilha simples de Desfazer/Refazer para o estado do projeto de edição.
 */
class EditorUndoStack(
    initial: EditorProject,
    private val maxDepth: Int = 40,
) {
    private val history = ArrayDeque<EditorProject>().apply { addLast(initial) }
    private var cursor = 0

    val current: EditorProject
        get() = history[cursor]

    val canUndo: Boolean
        get() = cursor > 0

    val canRedo: Boolean
        get() = cursor < history.lastIndex

    fun push(next: EditorProject) {
        if (next == current) return
        while (history.lastIndex > cursor) {
            history.removeLast()
        }
        history.addLast(next)
        if (history.size > maxDepth) {
            history.removeFirst()
        } else {
            cursor++
        }
        cursor = history.lastIndex
    }

    fun undo(): EditorProject {
        if (canUndo) cursor--
        return current
    }

    fun redo(): EditorProject {
        if (canRedo) cursor++
        return current
    }
}
