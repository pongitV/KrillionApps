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
}
