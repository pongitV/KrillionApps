package com.krillion.notes

import com.krillion.notes.model.NoteGraphEngine
import com.krillion.notes.model.NoteItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteGraphEngineTest {
    @Test
    fun buildsGraphIgnoringTrashedNotesAndDeduplicatingEdges() {
        val a = NoteItem(id = "1", title = "Hub", content = "See [[Leaf]] and [[leaf]] and [[Missing]]")
        val b = NoteItem(id = "2", title = "Leaf", content = "Back to [[Hub]]")
        val c = NoteItem(id = "3", title = "Trashed", content = "[[Hub]]", isTrashed = true)

        val graph = NoteGraphEngine.buildGraph(listOf(a, b, c))
        assertEquals(2, graph.nodes.size)
        assertEquals(1, graph.edges.size)
        assertEquals(1, graph.nodes[0].degree)
        assertEquals(1, graph.nodes[1].degree)
        assertTrue(graph.nodes.all { it.xNorm in 0.12f..0.88f && it.yNorm in 0.12f..0.88f })
    }
}
