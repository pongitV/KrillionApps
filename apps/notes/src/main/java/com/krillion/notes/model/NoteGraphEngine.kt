package com.krillion.notes.model

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class GraphNode(
    val noteId: String,
    val label: String,
    val xNorm: Float,
    val yNorm: Float,
    val degree: Int,
)

data class GraphEdge(
    val fromIndex: Int,
    val toIndex: Int,
)

data class NoteGraph(
    val nodes: List<GraphNode>,
    val edges: List<GraphEdge>,
)

/**
 * Motor puro para construção do grafo interativo de wikilinks (`[[Nota]]`) com layout determinístico.
 */
object NoteGraphEngine {
    fun buildGraph(notes: List<NoteItem>): NoteGraph {
        val active = notes.filter { !it.isTrashed }
        if (active.isEmpty()) return NoteGraph(emptyList(), emptyList())

        val titleToIndex = HashMap<String, Int>()
        active.forEachIndexed { idx, note ->
            val clean = note.title.trim().lowercase()
            if (clean.isNotEmpty() && !titleToIndex.containsKey(clean)) {
                titleToIndex[clean] = idx
            }
        }

        val edgeSet = LinkedHashSet<Pair<Int, Int>>()
        val degrees = IntArray(active.size)

        active.forEachIndexed { fromIdx, note ->
            NoteLinkEngine.extractWikiLinks(note.content).forEach { targetTitle ->
                val toIdx = titleToIndex[targetTitle.trim().lowercase()] ?: return@forEach
                if (toIdx != fromIdx) {
                    val a = minOf(fromIdx, toIdx)
                    val b = maxOf(fromIdx, toIdx)
                    if (edgeSet.add(a to b)) {
                        degrees[a]++
                        degrees[b]++
                    }
                }
            }
        }

        val maxDegree = (degrees.maxOrNull() ?: 0).coerceAtLeast(1)
        val count = active.size
        val nodes = active.mapIndexed { idx, note ->
            val angle = (2.0 * PI * idx) / count - PI / 2.0
            val centrality = degrees[idx].toFloat() / maxDegree.toFloat()
            // Nós com mais conexões ficam mais próximos do centro para facilitar leitura visual
            val radius = if (count == 1) 0f else (0.38f - 0.16f * centrality).coerceIn(0.14f, 0.38f)
            val x = (0.5f + (cos(angle) * radius).toFloat()).coerceIn(0.12f, 0.88f)
            val y = (0.5f + (sin(angle) * radius).toFloat()).coerceIn(0.12f, 0.88f)
            GraphNode(
                noteId = note.id,
                label = note.title.ifBlank { "Untitled" },
                xNorm = x,
                yNorm = y,
                degree = degrees[idx],
            )
        }

        val edges = edgeSet.map { (a, b) -> GraphEdge(fromIndex = a, toIndex = b) }
        return NoteGraph(nodes = nodes, edges = edges)
    }
}
