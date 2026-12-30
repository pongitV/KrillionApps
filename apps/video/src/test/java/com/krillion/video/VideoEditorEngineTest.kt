package com.krillion.video

import com.krillion.video.model.EditorAudioTrack
import com.krillion.video.model.EditorClip
import com.krillion.video.model.EditorMediaOverlayLayer
import com.krillion.video.model.EditorProject
import com.krillion.video.model.EditorTextLayer
import com.krillion.video.model.EditorUndoStack
import com.krillion.video.model.MediaOverlayType
import com.krillion.video.model.VideoEditorTimelineEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoEditorEngineTest {
    @Test
    fun calculatesTotalDurationAcrossSpeedsAndRoundTripsPlayhead() {
        val clips = listOf(
            EditorClip(id = "c1", uriString = "content://1", title = "A", sourceDurationMs = 10_000L, trimStartMs = 0L, trimEndMs = 10_000L, speed = 2.0f),
            EditorClip(id = "c2", uriString = "content://2", title = "B", sourceDurationMs = 6_000L, trimStartMs = 0L, trimEndMs = 6_000L, speed = 0.5f),
        )
        assertEquals(17_000L, VideoEditorTimelineEngine.totalDurationMs(clips))

        val (idx1, local1) = VideoEditorTimelineEngine.globalToClipPosition(clips, 3_000L)
        assertEquals(0, idx1)
        assertEquals(3_000L, local1)
        assertEquals(3_000L, VideoEditorTimelineEngine.clipToGlobalPosition(clips, idx1, local1))

        val (idx2, local2) = VideoEditorTimelineEngine.globalToClipPosition(clips, 8_000L)
        assertEquals(1, idx2)
        assertEquals(3_000L, local2)
        assertEquals(8_000L, VideoEditorTimelineEngine.clipToGlobalPosition(clips, idx2, local2))
    }

    @Test
    fun splitsDuplicatesMovesAndGuardsLastClipDelete() {
        val base = listOf(
            EditorClip(id = "c1", uriString = "content://1", title = "Main", sourceDurationMs = 10_000L, speed = 1.0f, volume = 0.7f),
        )
        assertEquals(1, VideoEditorTimelineEngine.splitClipAt(base, 100L, "c2").size)
        assertEquals(1, VideoEditorTimelineEngine.splitClipAt(base, 9_900L, "c2").size)

        val split = VideoEditorTimelineEngine.splitClipAt(base, 4_000L, "c2")
        assertEquals(2, split.size)
        assertEquals(4_000L, split[0].trimEndMs)
        assertEquals(4_000L, split[1].trimStartMs)
        assertEquals(0.7f, split[1].volume, 0.001f)

        val moved = VideoEditorTimelineEngine.moveClip(split, "c2", -1)
        assertEquals("c2", moved[0].id)

        val duplicated = VideoEditorTimelineEngine.duplicateClip(moved, "c2", "c3")
        assertEquals(3, duplicated.size)

        val deletedOne = VideoEditorTimelineEngine.deleteClip(split, "c2")
        assertEquals(1, deletedOne.size)
        assertEquals(1, VideoEditorTimelineEngine.deleteClip(deletedOne, "c1").size)
    }

    @Test
    fun filtersActiveTextLayersAndTracksUndoRedoHistory() {
        val layers = listOf(
            EditorTextLayer(id = "t1", text = "Intro", startMs = 0L, endMs = 3_000L),
            EditorTextLayer(id = "t2", text = "Outro", startMs = 5_000L, endMs = 8_000L),
        )
        assertEquals(listOf("t1"), VideoEditorTimelineEngine.activeTextLayers(layers, 1_500L).map { it.id })
        assertTrue(VideoEditorTimelineEngine.activeTextLayers(layers, 4_000L).isEmpty())
        assertEquals(listOf("t2"), VideoEditorTimelineEngine.activeTextLayers(layers, 6_000L).map { it.id })

        val p0 = EditorProject(clips = listOf(EditorClip("c1", "content://1", "A", 5_000L)))
        val stack = EditorUndoStack(p0)
        assertFalse(stack.canUndo)
        assertFalse(stack.canRedo)

        val p1 = p0.copy(rotationDegrees = 90)
        val p2 = p1.copy(flipHorizontal = true)
        stack.push(p1)
        stack.push(p2)
        assertTrue(stack.canUndo)
        assertEquals(90, stack.undo().rotationDegrees)
        assertTrue(stack.canRedo)
        val p3 = stack.current.copy(brightness = 0.2f)
        stack.push(p3)
        assertFalse(stack.canRedo)
        assertEquals(0.2f, stack.current.brightness, 0.001f)
    }

    @Test
    fun reordersClipsAndCalculatesClipStartGlobalMsAcrossSpeeds() {
        val base = listOf(
            EditorClip(id = "c1", uriString = "content://1", title = "Part 1", sourceDurationMs = 10_000L, trimStartMs = 0L, trimEndMs = 4_000L, speed = 2.0f),
            EditorClip(id = "c2", uriString = "content://1", title = "Part 2", sourceDurationMs = 10_000L, trimStartMs = 4_000L, trimEndMs = 10_000L, speed = 1.0f),
            EditorClip(id = "c3", uriString = "content://2", title = "Extra", sourceDurationMs = 5_000L, trimStartMs = 0L, trimEndMs = 5_000L, speed = 0.5f),
        )
        assertEquals(0L, VideoEditorTimelineEngine.clipStartGlobalMs(base, "c1"))
        assertEquals(2_000L, VideoEditorTimelineEngine.clipStartGlobalMs(base, "c2"))
        assertEquals(8_000L, VideoEditorTimelineEngine.clipStartGlobalMs(base, "c3"))

        val reordered = VideoEditorTimelineEngine.reorderClip(base, 0, 2)
        assertEquals(listOf("c2", "c3", "c1"), reordered.map { it.id })
        assertEquals(0L, VideoEditorTimelineEngine.clipStartGlobalMs(reordered, "c2"))
        assertEquals(6_000L, VideoEditorTimelineEngine.clipStartGlobalMs(reordered, "c3"))
        assertEquals(16_000L, VideoEditorTimelineEngine.clipStartGlobalMs(reordered, "c1"))

        val movedBack = VideoEditorTimelineEngine.reorderClip(reordered, 2, -5)
        assertEquals(listOf("c1", "c2", "c3"), movedBack.map { it.id })

        val single = listOf(base.first())
        assertEquals(single, VideoEditorTimelineEngine.reorderClip(single, 0, 3))
    }

    @Test
    fun clampsAndShiftsLayerRangesWithoutShrinking() {
        val (s1, e1) = VideoEditorTimelineEngine.clampLayerRange(-500L, 12_000L, 10_000L)
        assertEquals(0L, s1)
        assertEquals(10_000L, e1)

        val (s2, e2) = VideoEditorTimelineEngine.clampLayerRange(5_000L, 5_050L, 10_000L)
        assertEquals(5_000L, s2)
        assertEquals(5_250L, e2)

        val (sh1, eh1) = VideoEditorTimelineEngine.shiftLayerRange(2_000L, 5_000L, 10_000L, 10_000L)
        assertEquals(7_000L, sh1)
        assertEquals(10_000L, eh1)

        val (sh2, eh2) = VideoEditorTimelineEngine.shiftLayerRange(2_000L, 5_000L, -5_000L, 10_000L)
        assertEquals(0L, sh2)
        assertEquals(3_000L, eh2)
    }

    @Test
    fun filtersAndUpdatesMediaAndAudioAndTextLayerRanges() {
        val media = listOf(
            EditorMediaOverlayLayer(
                id = "v1", type = MediaOverlayType.VIDEO, uriString = "content://v1",
                title = "Overlay Video", startMs = 2_000L, endMs = 6_000L, sourceDurationMs = 8_000L,
            ),
            EditorMediaOverlayLayer(
                id = "i1", type = MediaOverlayType.IMAGE, uriString = "content://i1",
                title = "Sticker", startMs = 4_000L, endMs = 9_000L,
            ),
        )
        assertEquals(listOf("v1"), VideoEditorTimelineEngine.activeMediaLayers(media, 2_500L).map { it.id })
        assertEquals(listOf("v1", "i1"), VideoEditorTimelineEngine.activeMediaLayers(media, 5_000L).map { it.id })
        assertEquals(listOf("i1"), VideoEditorTimelineEngine.activeMediaLayers(media, 7_000L).map { it.id })

        val updatedMedia = VideoEditorTimelineEngine.updateMediaLayerRange(media, "v1", 1_000L, 15_000L, 10_000L)
        assertEquals(1_000L, updatedMedia.first().startMs)
        assertEquals(10_000L, updatedMedia.first().endMs)

        val tracks = listOf(
            EditorAudioTrack(id = "a1", uriString = "content://a1", title = "BGM", offsetMs = 1_000L, durationMs = 20_000L, endMs = 7_000L),
        )
        assertEquals(7_000L, tracks.first().effectiveEndMs(10_000L))
        assertEquals(6_000L, tracks.first().effectiveLengthMs(10_000L))
        assertEquals(1, VideoEditorTimelineEngine.activeAudioTracks(tracks, 3_000L, 10_000L).size)
        assertTrue(VideoEditorTimelineEngine.activeAudioTracks(tracks, 8_000L, 10_000L).isEmpty())

        val updatedTracks = VideoEditorTimelineEngine.updateAudioTrackRange(tracks, "a1", 3_000L, 8_500L, 10_000L)
        assertEquals(3_000L, updatedTracks.first().startMs)
        assertEquals(8_500L, updatedTracks.first().effectiveEndMs(10_000L))

        val texts = listOf(EditorTextLayer(id = "t1", text = "Hi", startMs = 0L, endMs = 3_000L))
        val updatedTexts = VideoEditorTimelineEngine.updateTextLayerRange(texts, "t1", 9_900L, 12_000L, 10_000L)
        assertEquals(9_750L, updatedTexts.first().startMs)
        assertEquals(10_000L, updatedTexts.first().endMs)
    }
}
