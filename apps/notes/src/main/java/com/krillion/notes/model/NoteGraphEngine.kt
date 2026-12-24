package com.krillion.notes.model

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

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
 * Motor puro para construção do grafo interativo de wikilinks (`[[Nota]]`) com layout
 * determinístico livre de sobreposição e resolução dinâmica de colisões em pixels.
 */
object NoteGraphEngine {
    private const val GOLDEN_ANGLE = 2.39996323
    private const val MIN_NORM = 0.12f
    private const val MAX_NORM = 0.88f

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

        val count = active.size
        val xs = FloatArray(count)
        val ys = FloatArray(count)
        val radii = FloatArray(count)
        val maxDegree = (degrees.maxOrNull() ?: 0).coerceAtLeast(1)

        // Raio normalizado adaptativo: compacto em grafos grandes, generoso em grafos pequenos
        val baseRadius = (0.36f / sqrt(count.toFloat().coerceAtLeast(1f))).coerceIn(0.03f, 0.08f)
        for (i in 0 until count) {
            val centrality = degrees[i].toFloat() / maxDegree.toFloat()
            radii[i] = baseRadius * (0.85f + 0.45f * centrality)
            if (count == 1) {
                xs[i] = 0.5f
                ys[i] = 0.5f
            } else {
                val angle = i * GOLDEN_ANGLE
                val dist = sqrt((i + 0.5) / count.toDouble()).toFloat() * 0.34f
                xs[i] = (0.5f + cos(angle).toFloat() * dist).coerceIn(MIN_NORM, MAX_NORM)
                ys[i] = (0.5f + sin(angle).toFloat() * dist).coerceIn(MIN_NORM, MAX_NORM)
            }
        }

        val edgesList = edgeSet.map { (a, b) -> GraphEdge(fromIndex = a, toIndex = b) }
        val pad = (baseRadius * 0.45f).coerceIn(0.01f, 0.035f)

        if (count > 1) {
            // Simulação determinística com repulsão, molas nas conexões e gravidade central
            val fx = FloatArray(count)
            val fy = FloatArray(count)
            repeat(80) {
                fx.fill(0f)
                fy.fill(0f)

                for (i in 0 until count) {
                    for (j in i + 1 until count) {
                        var dx = xs[j] - xs[i]
                        var dy = ys[j] - ys[i]
                        var dist = sqrt(dx * dx + dy * dy)
                        if (dist < 1e-4f) {
                            val tieAngle = ((i * 31 + j * 17) % 360) * (PI / 180.0)
                            dx = cos(tieAngle).toFloat() * 0.001f
                            dy = sin(tieAngle).toFloat() * 0.001f
                            dist = 0.001f
                        }
                        val nx = dx / dist
                        val ny = dy / dist
                        val minSep = radii[i] + radii[j] + pad
                        if (dist < minSep) {
                            val push = (minSep - dist) * 0.52f
                            fx[i] -= nx * push
                            fy[i] -= ny * push
                            fx[j] += nx * push
                            fy[j] += ny * push
                        } else {
                            val repel = (minSep * minSep) * 0.06f / (dist * dist).coerceAtLeast(0.002f)
                            val clampedRepel = repel.coerceAtMost(0.015f)
                            fx[i] -= nx * clampedRepel
                            fy[i] -= ny * clampedRepel
                            fx[j] += nx * clampedRepel
                            fy[j] += ny * clampedRepel
                        }
                    }
                }

                for (edge in edgesList) {
                    val a = edge.fromIndex
                    val b = edge.toIndex
                    val dx = xs[b] - xs[a]
                    val dy = ys[b] - ys[a]
                    val dist = sqrt(dx * dx + dy * dy).coerceAtLeast(1e-4f)
                    val minSep = radii[a] + radii[b] + pad
                    val idealEdge = (minSep * 2.2f).coerceAtLeast(minSep + 0.02f)
                    if (dist > idealEdge) {
                        val pull = (dist - idealEdge) * 0.14f
                        val nx = dx / dist
                        val ny = dy / dist
                        fx[a] += nx * pull
                        fy[a] += ny * pull
                        fx[b] -= nx * pull
                        fy[b] -= ny * pull
                    }
                }

                for (i in 0 until count) {
                    fx[i] += (0.5f - xs[i]) * 0.03f
                    fy[i] += (0.5f - ys[i]) * 0.03f
                    xs[i] = (xs[i] + fx[i].coerceIn(-0.06f, 0.06f)).coerceIn(MIN_NORM, MAX_NORM)
                    ys[i] = (ys[i] + fy[i].coerceIn(-0.06f, 0.06f)).coerceIn(MIN_NORM, MAX_NORM)
                }
            }

            // Varredura final pura de separação para garantir folga máxima dentro de 0.12..0.88
            repeat(25) {
                for (i in 0 until count) {
                    for (j in i + 1 until count) {
                        var dx = xs[j] - xs[i]
                        var dy = ys[j] - ys[i]
                        var dist = sqrt(dx * dx + dy * dy)
                        if (dist < 1e-4f) {
                            val tieAngle = ((i * 29 + j * 13) % 360) * (PI / 180.0)
                            dx = cos(tieAngle).toFloat() * 0.001f
                            dy = sin(tieAngle).toFloat() * 0.001f
                            dist = 0.001f
                        }
                        val minSep = radii[i] + radii[j] + pad
                        if (dist < minSep) {
                            val overlap = (minSep - dist) * 0.5f
                            val nx = dx / dist
                            val ny = dy / dist
                            xs[i] = (xs[i] - nx * overlap).coerceIn(MIN_NORM, MAX_NORM)
                            ys[i] = (ys[i] - ny * overlap).coerceIn(MIN_NORM, MAX_NORM)
                            xs[j] = (xs[j] + nx * overlap).coerceIn(MIN_NORM, MAX_NORM)
                            ys[j] = (ys[j] + ny * overlap).coerceIn(MIN_NORM, MAX_NORM)
                        }
                    }
                }
            }
        }

        val nodes = active.mapIndexed { idx, note ->
            GraphNode(
                noteId = note.id,
                label = note.title.ifBlank { "Untitled" },
                xNorm = xs[idx],
                yNorm = ys[idx],
                degree = degrees[idx],
            )
        }

        return NoteGraph(nodes = nodes, edges = edgesList)
    }

    /**
     * Resolve colisões em coordenadas de pixel no canvas do grafo, mantendo [pinnedId] fixo
     * e ajustando suavemente vizinhos conectados ao nó arrastado.
     */
    fun resolvePixelCollisions(
        positions: Map<String, Pair<Float, Float>>,
        radii: Map<String, Float>,
        pinnedId: String? = null,
        edges: List<Pair<String, String>> = emptyList(),
        minGapPx: Float = 18f,
        iterations: Int = 12,
    ): Map<String, Pair<Float, Float>> {
        val ids = positions.keys.toList()
        val count = ids.size
        if (count <= 1) return positions

        val xs = FloatArray(count) { positions[ids[it]]?.first ?: 0f }
        val ys = FloatArray(count) { positions[ids[it]]?.second ?: 0f }
        val rs = FloatArray(count) { radii[ids[it]] ?: 18f }
        val idToIdx = HashMap<String, Int>(count)
        ids.forEachIndexed { idx, id -> idToIdx[id] = idx }
        val pinnedIdx = if (pinnedId != null) idToIdx[pinnedId] ?: -1 else -1

        // Ajuste orgânico de vizinhos conectados ao nó arrastado antes do passe final de colisão
        if (pinnedIdx >= 0 && edges.isNotEmpty()) {
            val px = xs[pinnedIdx]
            val py = ys[pinnedIdx]
            val pr = rs[pinnedIdx]
            for ((aId, bId) in edges) {
                val neighborIdx = when {
                    aId == pinnedId -> idToIdx[bId] ?: -1
                    bId == pinnedId -> idToIdx[aId] ?: -1
                    else -> -1
                }
                if (neighborIdx < 0 || neighborIdx == pinnedIdx) continue
                val dx = xs[neighborIdx] - px
                val dy = ys[neighborIdx] - py
                val dist = sqrt(dx * dx + dy * dy).coerceAtLeast(1e-3f)
                val ideal = pr + rs[neighborIdx] + minGapPx * 3.5f
                if (dist > ideal) {
                    val pull = (dist - ideal) * 0.06f
                    xs[neighborIdx] -= (dx / dist) * pull
                    ys[neighborIdx] -= (dy / dist) * pull
                }
            }
        }

        repeat(iterations.coerceAtLeast(1)) {
            var movedAny = false
            for (i in 0 until count) {
                for (j in i + 1 until count) {
                    var dx = xs[j] - xs[i]
                    var dy = ys[j] - ys[i]
                    var dist = sqrt(dx * dx + dy * dy)
                    if (dist < 1e-3f) {
                        val tieAngle = ((i * 37 + j * 19) % 360) * (PI / 180.0)
                        dx = cos(tieAngle).toFloat()
                        dy = sin(tieAngle).toFloat()
                        dist = 1f
                    }
                    val minSep = rs[i] + rs[j] + minGapPx
                    if (dist < minSep) {
                        movedAny = true
                        val overlap = minSep - dist
                        val nx = dx / dist
                        val ny = dy / dist
                        when {
                            i == pinnedIdx -> {
                                xs[j] += nx * overlap
                                ys[j] += ny * overlap
                            }
                            j == pinnedIdx -> {
                                xs[i] -= nx * overlap
                                ys[i] -= ny * overlap
                            }
                            else -> {
                                val half = overlap * 0.5f
                                xs[i] -= nx * half
                                ys[i] -= ny * half
                                xs[j] += nx * half
                                ys[j] += ny * half
                            }
                        }
                    }
                }
            }
            if (!movedAny) return@repeat
        }

        val result = LinkedHashMap<String, Pair<Float, Float>>(count)
        for (i in 0 until count) {
            result[ids[i]] = xs[i] to ys[i]
        }
        return result
    }
}
