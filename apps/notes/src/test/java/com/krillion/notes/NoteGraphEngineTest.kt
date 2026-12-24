package com.krillion.notes

import com.krillion.notes.model.NoteGraphEngine
import com.krillion.notes.model.NoteItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sqrt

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

    @Test
    fun denseGraphStaysInBoundsAndKeepsPositiveNodeSeparation() {
        val notes = (1..25).map { idx ->
            val next = if (idx < 25) idx + 1 else 1
            NoteItem(
                id = "n$idx",
                title = "Note $idx",
                content = "Link to [[Note $next]] and [[Note 1]]",
            )
        }
        val graph = NoteGraphEngine.buildGraph(notes)
        assertEquals(25, graph.nodes.size)
        assertTrue(graph.nodes.all { it.xNorm in 0.12f..0.88f && it.yNorm in 0.12f..0.88f })

        var minDist = Float.MAX_VALUE
        for (i in graph.nodes.indices) {
            for (j in i + 1 until graph.nodes.size) {
                val dx = graph.nodes[j].xNorm - graph.nodes[i].xNorm
                val dy = graph.nodes[j].yNorm - graph.nodes[i].yNorm
                val dist = sqrt(dx * dx + dy * dy)
                if (dist < minDist) minDist = dist
            }
        }
        assertTrue("Nodes should remain separated, minDist=$minDist", minDist > 0.05f)
    }

    @Test
    fun resolvesOverlappingPixelCollisionsWhileKeepingPinnedNodeFixed() {
        val positions = mapOf(
            "a" to (100f to 100f),
            "b" to (102f to 100f),
            "c" to (100f to 102f),
        )
        val radii = mapOf(
            "a" to 20f,
            "b" to 20f,
            "c" to 24f,
        )
        val minGap = 28f
        val resolved = NoteGraphEngine.resolvePixelCollisions(
            positions = positions,
            radii = radii,
            pinnedId = "a",
            edges = listOf("a" to "b", "a" to "c"),
            minGapPx = minGap,
            iterations = 24,
        )

        val posA = resolved.getValue("a")
        assertEquals(100f, posA.first, 0.01f)
        assertEquals(100f, posA.second, 0.01f)

        val ids = resolved.keys.toList()
        for (i in ids.indices) {
            for (j in i + 1 until ids.size) {
                val p1 = resolved.getValue(ids[i])
                val p2 = resolved.getValue(ids[j])
                val dx = p2.first - p1.first
                val dy = p2.second - p1.second
                val dist = sqrt(dx * dx + dy * dy)
                val required = radii.getValue(ids[i]) + radii.getValue(ids[j]) + minGap - 0.5f
                assertTrue("Pair ${ids[i]}-${ids[j]} dist=$dist < $required", dist >= required)
            }
        }
    }
}
