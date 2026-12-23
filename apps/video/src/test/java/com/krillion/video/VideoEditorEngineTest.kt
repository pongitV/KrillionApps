package com.krillion.video

import com.krillion.video.model.EditorClip
import com.krillion.video.model.EditorProject
import com.krillion.video.model.EditorTextLayer
import com.krillion.video.model.EditorUndoStack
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
        // c1 = 5s, c2 = 12s -> total = 17s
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
        // Cannot split within 250ms of edge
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
        // Last clip cannot be removed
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
        // Branching clears redo history
        assertFalse(stack.canRedo)
        assertEquals(0.2f, stack.current.brightness, 0.001f)
    }

    @Test
    fun reordersClipsAndCalculatesClipStartGlobalMsAcrossSpeeds() {
        val base = listOf(
            EditorClip(id = "c1", uriString = "content://1", title = "Part 1", sourceDurationMs = 10_000L, trimStartMs = 0L, trimEndMs = 4_000L, speed = 2.0f), // 2s
            EditorClip(id = "c2", uriString = "content://1", title = "Part 2", sourceDurationMs = 10_000L, trimStartMs = 4_000L, trimEndMs = 10_000L, speed = 1.0f), // 6s
            EditorClip(id = "c3", uriString = "content://2", title = "Extra", sourceDurationMs = 5_000L, trimStartMs = 0L, trimEndMs = 5_000L, speed = 0.5f), // 10s
        )
        assertEquals(0L, VideoEditorTimelineEngine.clipStartGlobalMs(base, "c1"))
        assertEquals(2_000L, VideoEditorTimelineEngine.clipStartGlobalMs(base, "c2"))
        assertEquals(8_000L, VideoEditorTimelineEngine.clipStartGlobalMs(base, "c3"))

        // Move first to last
        val reordered = VideoEditorTimelineEngine.reorderClip(base, 0, 2)
        assertEquals(listOf("c2", "c3", "c1"), reordered.map { it.id })
        assertEquals(0L, VideoEditorTimelineEngine.clipStartGlobalMs(reordered, "c2"))
        assertEquals(6_000L, VideoEditorTimelineEngine.clipStartGlobalMs(reordered, "c3"))
        assertEquals(16_000L, VideoEditorTimelineEngine.clipStartGlobalMs(reordered, "c1"))

        // Move last to first & clamp out-of-bounds
        val movedBack = VideoEditorTimelineEngine.reorderClip(reordered, 2, -5)
        assertEquals(listOf("c1", "c2", "c3"), movedBack.map { it.id })

        // Single clip no-op
        val single = listOf(base.first())
        assertEquals(single, VideoEditorTimelineEngine.reorderClip(single, 0, 3))
    }
}
