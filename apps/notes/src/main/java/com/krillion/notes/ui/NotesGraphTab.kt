package com.krillion.notes.ui

import com.krillion.notes.ui.*
import android.graphics.Paint
import android.graphics.Typeface
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import com.krillion.core.common.KrillionViewPrefsRepository
import com.krillion.core.designsystem.components.KrillionGlideNavigationBar
import com.krillion.core.designsystem.components.KrillionNavItem
import com.krillion.core.designsystem.components.KrillionHoldToConfirmButton
import com.krillion.core.designsystem.components.KrillionLiquidToggleIcon
import com.krillion.core.designsystem.components.krillionMagneticPress
import com.krillion.core.designsystem.components.krillionScrollVelocityTilt
import com.krillion.core.designsystem.components.KrillionExpandableSearchFab
import com.krillion.core.designsystem.components.KrillionGridSortConfig
import com.krillion.core.designsystem.components.KrillionGridSortDialog
import com.krillion.core.designsystem.components.KrillionSortOption
import com.krillion.notes.data.NotesMarkdownVaultSync
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.NoteAdd
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material.icons.outlined.RestorePage
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.krillion.core.common.KrillionFilterItem
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.core.designsystem.components.KrillionActionInputBar
import com.krillion.core.designsystem.components.KrillionActiveSearchChip
import com.krillion.core.designsystem.components.KrillionEditableFilterBar
import com.krillion.core.designsystem.components.KrillionEmptyState
import com.krillion.core.designsystem.components.KrillionFloatingSearchFab
import com.krillion.core.designsystem.components.KrillionPreferenceRow
import com.krillion.core.designsystem.components.KrillionSearchDialog
import com.krillion.core.designsystem.components.KrillionSectionHeader
import com.krillion.core.designsystem.components.KrillionSettingsScreen
import com.krillion.core.designsystem.components.KrillionTokens
import com.krillion.core.designsystem.components.KrillionTopAppBar
import com.krillion.core.designsystem.components.KrillionAdaptiveNavigationLayout
import com.krillion.core.designsystem.components.rememberKrillionJsonBackupLaunchers
import com.krillion.core.designsystem.locale.LocalAppResources
import com.krillion.core.designsystem.locale.appString
import com.krillion.notes.data.NotesUserPreferences
import com.krillion.notes.model.ChecklistItem
import com.krillion.notes.model.DrawingTool
import com.krillion.notes.model.NoteFilterEngine
import com.krillion.notes.model.NoteGraphEngine
import com.krillion.notes.model.NoteFolder
import com.krillion.notes.model.NoteItem
import com.krillion.notes.model.NotePinHasher
import com.krillion.notes.model.NoteSortOrder
import com.krillion.notes.model.NoteTemplateItem
import com.krillion.notes.model.NotesDatabase
import com.krillion.notes.model.PageTemplate
import com.krillion.notes.ui.DrawingCanvas
import com.krillion.notes.ui.EditorMode
import com.krillion.notes.ui.NoteEditorScreen
import com.krillion.notes.ui.PageBackgroundCanvas
import com.krillion.notes.ui.labelRes
import com.krillion.notes.ui.resolvedColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date
import com.krillion.notes.*
import com.krillion.notes.R
import com.krillion.core.designsystem.R as DesignR

/**
 * Aba dedicada de Grafo estilo Obsidian:
 * - Nós em coordenadas de mundo em pixels com espaçamento anti-colisão dinâmico
 * - Pinch zoom in/out, pan no canvas, arraste de nós com ajuste em tempo real dos vizinhos
 * - Toque em um nó abre popup com título, trecho e botão para abrir a nota
 */
@Composable
internal fun ObsidianGraphTab(
    notes: List<NoteItem>,
    onOpenNote: (NoteItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val graph = remember(notes) { NoteGraphEngine.buildGraph(notes) }
    val radiiMap = remember(graph) {
        graph.nodes.associate { node ->
            node.noteId to (16f + node.degree * 4.5f).coerceAtMost(32f)
        }
    }
    val edgePairs = remember(graph) {
        graph.edges.map { e -> graph.nodes[e.fromIndex].noteId to graph.nodes[e.toIndex].noteId }
    }

    val nodePositions = remember(graph) { mutableStateMapOf<String, Offset>() }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var draggingNodeId by remember { mutableStateOf<String?>(null) }
    var previewNote by remember { mutableStateOf<NoteItem?>(null) }

    fun initializeWorldPositions(size: IntSize) {
        if (size.width <= 0 || size.height <= 0 || graph.nodes.isEmpty()) return
        val count = graph.nodes.size
        val minWorld = kotlin.math.sqrt(count.toFloat()) * 160f
        val worldW = maxOf(size.width.toFloat(), minWorld)
        val worldH = maxOf(size.height.toFloat(), minWorld)
        val offsetX = (size.width.toFloat() - worldW) / 2f
        val offsetY = (size.height.toFloat() - worldH) / 2f
        val rawMap = LinkedHashMap<String, Pair<Float, Float>>(count)
        graph.nodes.forEach { n ->
            rawMap[n.noteId] = (offsetX + n.xNorm * worldW) to (offsetY + n.yNorm * worldH)
        }
        val resolved = NoteGraphEngine.resolvePixelCollisions(
            positions = rawMap,
            radii = radiiMap,
            pinnedId = null,
            edges = edgePairs,
            minGapPx = 28f,
            iterations = 32,
        )
        nodePositions.clear()
        resolved.forEach { (id, pt) -> nodePositions[id] = Offset(pt.first, pt.second) }
    }

    LaunchedEffect(graph, canvasSize) {
        if (canvasSize.width > 0 && canvasSize.height > 0 && graph.nodes.isNotEmpty()) {
            initializeWorldPositions(canvasSize)
        }
    }

    val edgeColor = MaterialTheme.colorScheme.outlineVariant
    val nodeColor = MaterialTheme.colorScheme.primary
    val hubColor = MaterialTheme.colorScheme.tertiary
    val ringColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.65f)
    val labelColor = MaterialTheme.colorScheme.onSurface
    val labelPaint = remember(labelColor) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = labelColor.toArgb()
            textAlign = Paint.Align.CENTER
            textSize = 28f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (graph.nodes.isEmpty()) {
            KrillionEmptyState(
                icon = Icons.Outlined.AccountTree,
                title = appString(R.string.graph_title),
                subtitle = appString(R.string.graph_empty),
                modifier = Modifier.align(Alignment.Center),
            )
        } else {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { canvasSize = it }
                    .pointerInput(graph, edgePairs, radiiMap) {
                        awaitEachGesture {
                            val firstDown = awaitFirstDown(requireUnconsumed = false)
                            val startPos = firstDown.position
                            val w = size.width.toFloat().coerceAtLeast(1f)
                            val h = size.height.toFloat().coerceAtLeast(1f)

                            // Detecta se o primeiro toque atingiu algum nó
                            val hitNode = graph.nodes.minByOrNull { n ->
                                val wp = nodePositions[n.noteId] ?: Offset(w / 2f, h / 2f)
                                val sx = (wp.x - w / 2f) * zoom + w / 2f + panOffset.x
                                val sy = (wp.y - h / 2f) * zoom + h / 2f + panOffset.y
                                (startPos.x - sx) * (startPos.x - sx) + (startPos.y - sy) * (startPos.y - sy)
                            }
                            val pickedNodeId = if (hitNode != null) {
                                val wp = nodePositions[hitNode.noteId] ?: Offset(w / 2f, h / 2f)
                                val sx = (wp.x - w / 2f) * zoom + w / 2f + panOffset.x
                                val sy = (wp.y - h / 2f) * zoom + h / 2f + panOffset.y
                                val rPx = (radiiMap[hitNode.noteId] ?: 18f) * zoom.coerceIn(0.6f, 1.5f)
                                val hitRadius = (rPx + 24f).coerceAtLeast(48f)
                                val dSq = (startPos.x - sx) * (startPos.x - sx) + (startPos.y - sy) * (startPos.y - sy)
                                if (dSq <= hitRadius * hitRadius) hitNode.noteId else null
                            } else {
                                null
                            }

                            var maxPointers = 1
                            var totalDrag = 0f
                            var lastSinglePos = startPos
                            if (pickedNodeId != null) draggingNodeId = pickedNodeId

                            try {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val pressed = event.changes.filter { it.pressed }
                                    if (pressed.size > maxPointers) maxPointers = pressed.size

                                    if (pressed.size >= 2) {
                                        draggingNodeId = null
                                        val deltaZoom = event.calculateZoom()
                                        val deltaPan = event.calculatePan()
                                        zoom = (zoom * deltaZoom).coerceIn(0.35f, 3.0f)
                                        panOffset += deltaPan
                                        totalDrag += deltaPan.getDistance()
                                        event.changes.forEach { it.consume() }
                                    } else if (pressed.size == 1) {
                                        val ch = pressed.first()
                                        val delta = ch.position - lastSinglePos
                                        lastSinglePos = ch.position
                                        totalDrag += delta.getDistance()

                                        if (delta.getDistance() > 0f) {
                                            if (maxPointers == 1 && pickedNodeId != null) {
                                                val cur = nodePositions[pickedNodeId] ?: Offset(w / 2f, h / 2f)
                                                val moved = Offset(
                                                    x = cur.x + delta.x / zoom,
                                                    y = cur.y + delta.y / zoom,
                                                )
                                                val raw = LinkedHashMap<String, Pair<Float, Float>>(nodePositions.size)
                                                nodePositions.forEach { (id, pt) ->
                                                    raw[id] = if (id == pickedNodeId) (moved.x to moved.y) else (pt.x to pt.y)
                                                }
                                                val adjusted = NoteGraphEngine.resolvePixelCollisions(
                                                    positions = raw,
                                                    radii = radiiMap,
                                                    pinnedId = pickedNodeId,
                                                    edges = edgePairs,
                                                    minGapPx = 28f,
                                                    iterations = 8,
                                                )
                                                adjusted.forEach { (id, pt) -> nodePositions[id] = Offset(pt.first, pt.second) }
                                                ch.consume()
                                            } else if (maxPointers == 1) {
                                                panOffset += delta
                                                ch.consume()
                                            }
                                        }
                                    }

                                    if (pressed.isEmpty()) {
                                        if (maxPointers == 1 && totalDrag < 18f && pickedNodeId != null) {
                                            previewNote = notes.firstOrNull { it.id == pickedNodeId }
                                        }
                                        break
                                    }
                                }
                            } finally {
                                draggingNodeId = null
                            }
                        }
                    },
            ) {
                val w = size.width
                val h = size.height
                fun toScreen(n: com.krillion.notes.model.GraphNode): Offset {
                    val wp = nodePositions[n.noteId] ?: Offset(n.xNorm * w, n.yNorm * h)
                    return Offset(
                        x = (wp.x - w / 2f) * zoom + w / 2f + panOffset.x,
                        y = (wp.y - h / 2f) * zoom + h / 2f + panOffset.y,
                    )
                }

                graph.edges.forEach { edge ->
                    val a = toScreen(graph.nodes[edge.fromIndex])
                    val b = toScreen(graph.nodes[edge.toIndex])
                    drawLine(color = edgeColor, start = a, end = b, strokeWidth = 2.5f)
                }

                labelPaint.textSize = (24f * zoom.coerceIn(0.65f, 1.35f)).coerceIn(16f, 32f)
                graph.nodes.forEach { node ->
                    val center = toScreen(node)
                    val baseR = radiiMap[node.noteId] ?: 18f
                    val r = baseR * zoom.coerceIn(0.6f, 1.5f)
                    val isDragged = draggingNodeId == node.noteId
                    val fill = if (node.degree > 0) hubColor else nodeColor

                    if (isDragged) {
                        drawCircle(
                            color = fill.copy(alpha = 0.28f),
                            radius = r + 10f,
                            center = center,
                        )
                    }
                    drawCircle(
                        color = fill,
                        radius = r,
                        center = center,
                    )
                    drawCircle(
                        color = ringColor,
                        radius = r,
                        center = center,
                        style = Stroke(width = if (isDragged) 3.5f else 1.5f),
                    )
                    val shortTitle = if (node.label.length > 16) node.label.take(15) + "…" else node.label
                    drawContext.canvas.nativeCanvas.drawText(
                        shortTitle,
                        center.x,
                        center.y + r + labelPaint.textSize + 4f,
                        labelPaint,
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.9f),
                modifier = Modifier.align(Alignment.TopStart).padding(12.dp),
            ) {
                Text(
                    text = "${graph.nodes.size} notes • ${graph.edges.size} links • ${String.format(java.util.Locale.US, "%.1fx", zoom)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = labelColor,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }

            TextButton(
                onClick = {
                    zoom = 1f
                    panOffset = Offset.Zero
                    initializeWorldPositions(canvasSize)
                },
                modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
            ) {
                Text(appString(R.string.btn_reset_graph))
            }
        }
    }

    previewNote?.let { note ->
        AlertDialog(
            onDismissRequest = { previewNote = null },
            title = { Text(note.title.ifBlank { appString(R.string.note_untitled) }, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = note.content.trim().take(180).ifBlank { "(Empty note)" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                Button(onClick = { previewNote = null; onOpenNote(note) }) {
                    Text(appString(R.string.btn_open_note))
                }
            },
            dismissButton = {
                TextButton(onClick = { previewNote = null }) {
                    Text(appString(R.string.cd_close))
                }
            },
        )
    }
}
