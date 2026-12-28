package com.krillion.gallery.editor

import android.app.Activity
import android.app.RecoverableSecurityException
import android.content.ContentValues
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.widget.Toast
import com.krillion.core.designsystem.components.KrillionSkeletonBox
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.RotateRight
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.Compare
import androidx.compose.material.icons.outlined.Crop
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Flip
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.krillion.core.designsystem.R as DesignR
import com.krillion.core.designsystem.components.KrillionDropdownSelector
import com.krillion.core.designsystem.locale.LocalAppResources
import com.krillion.core.designsystem.locale.appString
import com.krillion.gallery.R
import com.krillion.gallery.data.GalleryMediaLoader
import com.krillion.gallery.model.BackgroundFillMode
import com.krillion.gallery.model.CropAspect
import com.krillion.gallery.model.DrawStroke
import com.krillion.gallery.model.EditParams
import com.krillion.gallery.model.EraseOp
import com.krillion.gallery.model.GalleryMediaItem
import com.krillion.gallery.model.NormalizedCropRect
import com.krillion.gallery.model.OverlayBlendMode
import com.krillion.gallery.model.OverlayShape
import com.krillion.gallery.model.PhotoFilterPreset
import com.krillion.gallery.model.PhotoImageLayer
import com.krillion.gallery.model.PhotoStudioEngine
import com.krillion.gallery.model.PhotoStudioState
import com.krillion.gallery.model.PhotoStudioUndoStack
import com.krillion.gallery.model.PhotoTextLayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class StudioTool(
    @param:StringRes val labelRes: Int,
    val icon: ImageVector,
) {
    CROP(R.string.studio_tool_crop, Icons.Outlined.Crop),
    ADJUST(R.string.studio_tool_adjust, Icons.Outlined.Tune),
    BG_ERASER(R.string.studio_tool_eraser, Icons.Outlined.AutoFixHigh),
    OVERLAY(R.string.studio_tool_overlay, Icons.Outlined.Layers),
    TEXT(R.string.studio_tool_text, Icons.Outlined.TextFields),
    DRAW(R.string.studio_tool_draw, Icons.Outlined.Brush),
}

private enum class EraserMode { MAGIC, ERASE, RESTORE }

private val STUDIO_SWATCHES = listOf(
    0xFFFFFFFFL,
    0xFF000000L,
    0xFFFF5252L,
    0xFFFF9800L,
    0xFFFFEB3BL,
    0xFF66BB6AL,
    0xFF29B6F6L,
    0xFFAB47BCL,
)

/**
 * Estúdio completo de edição de fotos: recorte interativo, cor, removedor de fundo (varinha mágica + pincel),
 * camadas de imagem sobre imagem, texto arrastável, desenho/mosaico e exportação PNG/JPG.
 */
@Composable
fun PhotoEditorScreen(
    item: GalleryMediaItem,
    onDismiss: () -> Unit,
    onSaved: () -> Unit,
) {
    val context = LocalContext.current
    val appResources = LocalAppResources.current
    val scope = rememberCoroutineScope()

    var sourceFull by remember(item.uriString) { mutableStateOf<Bitmap?>(null) }
    var workingSource by remember(item.uriString) { mutableStateOf<Bitmap?>(null) }
    var isLoading by remember(item.uriString) { mutableStateOf(true) }

    val undoStack = remember(item.uriString) { PhotoStudioUndoStack(PhotoStudioState()) }
    var state by remember(item.uriString) { mutableStateOf(PhotoStudioState()) }
    var undoVersion by remember { mutableIntStateOf(0) }
    var activeTool by remember { mutableStateOf(StudioTool.CROP) }
    var compareOriginal by remember { mutableStateOf(false) }

    var overlayBitmaps by remember(item.uriString) { mutableStateOf<Map<String, Bitmap>>(emptyMap()) }
    var bgImageBitmap by remember(item.uriString) { mutableStateOf<Bitmap?>(null) }
    var selectedOverlayId by remember { mutableStateOf<String?>(null) }
    var selectedTextId by remember { mutableStateOf<String?>(null) }

    // Controles do removedor de fundo
    var eraserMode by remember { mutableStateOf(EraserMode.MAGIC) }
    var eraserTolerance by remember { mutableFloatStateOf(28f) }
    var eraserBrushNorm by remember { mutableFloatStateOf(0.05f) }

    // Controles de desenho/mosaico
    var drawIsMosaic by remember { mutableStateOf(false) }
    var drawColorArgb by remember { mutableLongStateOf(0xFFFF5252L) }
    var drawWidthNorm by remember { mutableFloatStateOf(0.018f) }
    var drawOpacity by remember { mutableFloatStateOf(1f) }

    // Diálogos
    var showTextDialog by remember { mutableStateOf(false) }
    var editingTextLayer by remember { mutableStateOf<PhotoTextLayer?>(null) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var pendingReplaceWriteAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    val writePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { res ->
        val action = pendingReplaceWriteAction
        pendingReplaceWriteAction = null
        if (res.resultCode == Activity.RESULT_OK) {
            action?.invoke()
        } else {
            Toast.makeText(context, appResources.getString(R.string.msg_action_failed), Toast.LENGTH_SHORT).show()
        }
    }

    val latestState by rememberUpdatedState(state)

    fun commit(next: PhotoStudioState) {
        undoStack.push(next)
        state = undoStack.current
        undoVersion++
    }

    fun updateLive(next: PhotoStudioState) {
        state = next
    }

    LaunchedEffect(item.uriString) {
        isLoading = true
        val uri = Uri.parse(item.uriString)
        val full = GalleryMediaLoader.loadFullBitmap(context, uri, maxDim = 2048)
        val work = full?.let { bmp ->
            val maxSide = maxOf(bmp.width, bmp.height)
            if (maxSide > 1080) {
                val scale = 1080f / maxSide.toFloat()
                Bitmap.createScaledBitmap(
                    bmp,
                    (bmp.width * scale).roundToInt().coerceAtLeast(1),
                    (bmp.height * scale).roundToInt().coerceAtLeast(1),
                    true,
                )
            } else {
                bmp
            }
        }
        sourceFull = full
        workingSource = work
        previewBitmap = work
        isLoading = false
    }

    // Re-renderiza a prévia fora da thread de UI sempre que o estado mudar
    LaunchedEffect(workingSource, state, overlayBitmaps, bgImageBitmap, compareOriginal, activeTool) {
        val base = workingSource ?: return@LaunchedEffect
        if (compareOriginal) {
            previewBitmap = base
            return@LaunchedEffect
        }
        val stateForRender = if (activeTool == StudioTool.CROP) {
            // Na aba de recorte exibimos a foto inteira com a moldura interativa por cima
            state.copy(cropRect = NormalizedCropRect())
        } else {
            state
        }
        val rendered = withContext(Dispatchers.Default) {
            runCatching {
                PhotoStudioEngine.renderStudioBitmap(
                    source = base,
                    state = stateForRender,
                    overlayBitmaps = overlayBitmaps,
                    backgroundBitmap = bgImageBitmap,
                )
            }.getOrDefault(base)
        }
        previewBitmap = rendered
    }

    val pickOverlayLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val bmp = GalleryMediaLoader.loadFullBitmap(context, uri, maxDim = 1024)
            if (bmp == null) {
                Toast.makeText(context, appResources.getString(R.string.msg_action_failed), Toast.LENGTH_SHORT).show()
                return@launch
            }
            var label = "Layer ${state.imageLayers.size + 1}"
            runCatching {
                context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0 && !c.isNull(idx) && c.moveToFirst()) {
                        label = c.getString(idx).orEmpty().ifBlank { label }
                    }
                }
            }
            val newId = "img_${UUID.randomUUID().toString().take(8)}"
            overlayBitmaps = overlayBitmaps + (newId to bmp)
            val newLayer = PhotoImageLayer(id = newId, uriString = uri.toString(), label = label)
            commit(state.copy(imageLayers = state.imageLayers + newLayer))
            selectedOverlayId = newId
        }
    }

    val pickBgImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val bmp = GalleryMediaLoader.loadFullBitmap(context, uri, maxDim = 1440)
            if (bmp != null) {
                bgImageBitmap = bmp
                commit(state.copy(bgFillMode = BackgroundFillMode.IMAGE, bgImageUri = uri.toString()))
            } else {
                Toast.makeText(context, appResources.getString(R.string.msg_action_failed), Toast.LENGTH_SHORT).show()
            }
        }
    }

    BackHandler(enabled = !isSaving) {
        onDismiss()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0A0C)),
    ) {
        // Barra superior do estúdio
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(enabled = !isSaving, onClick = onDismiss) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = appString(DesignR.string.krillion_cd_back))
                }
                val canUndo = undoVersion >= 0 && undoStack.canUndo
                val canRedo = undoVersion >= 0 && undoStack.canRedo
                IconButton(
                    enabled = canUndo,
                    onClick = {
                        state = undoStack.undo()
                        undoVersion++
                    },
                ) {
                    Icon(Icons.AutoMirrored.Outlined.Undo, contentDescription = appString(R.string.studio_cd_undo))
                }
                IconButton(
                    enabled = canRedo,
                    onClick = {
                        state = undoStack.redo()
                        undoVersion++
                    },
                ) {
                    Icon(Icons.AutoMirrored.Outlined.Redo, contentDescription = appString(R.string.studio_cd_redo))
                }
                IconButton(onClick = { compareOriginal = !compareOriginal }) {
                    Icon(
                        Icons.Outlined.Compare,
                        contentDescription = appString(R.string.studio_cd_compare),
                        tint = if (compareOriginal) MaterialTheme.colorScheme.primary else LocalContentColor.current,
                    )
                }
                IconButton(
                    onClick = {
                        commit(PhotoStudioState())
                        selectedOverlayId = null
                        selectedTextId = null
                    },
                ) {
                    Icon(Icons.Outlined.Restore, contentDescription = appString(R.string.studio_cd_reset))
                }
                Spacer(Modifier.weight(1f))
                Button(
                    enabled = !isLoading && !isSaving && sourceFull != null,
                    onClick = { showSaveDialog = true },
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier.padding(end = 6.dp),
                ) {
                    Text(appString(R.string.studio_save), maxLines = 1)
                }
            }
        }

        // Área de prévia com fundo xadrez para evidenciar transparências
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.52f)
                .background(Color(0xFF121215)),
            contentAlignment = Alignment.Center,
        ) {
            val bmp = previewBitmap
            if (isLoading || bmp == null) {
                KrillionSkeletonBox(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    shape = RoundedCornerShape(14.dp),
                )
            } else {
                val imgAspect = bmp.width.toFloat() / bmp.height.coerceAtLeast(1).toFloat()
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val maxW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
                    val maxH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
                    val (fitW, fitH) = if (maxW / maxH > imgAspect) {
                        (maxH * imgAspect) to maxH
                    } else {
                        maxW to (maxW / imgAspect)
                    }
                    val density = androidx.compose.ui.platform.LocalDensity.current
                    val wDp = with(density) { fitW.toDp() }
                    val hDp = with(density) { fitH.toDp() }

                    var activeStrokePoints by remember { mutableStateOf<List<Pair<Float, Float>>>(emptyList()) }
                    var activeDragCorner by remember { mutableIntStateOf(-1) }

                    Box(
                        modifier = Modifier
                            .size(wDp, hDp)
                            .pointerInput(activeTool, eraserMode, eraserTolerance, eraserBrushNorm, compareOriginal) {
                                if (!compareOriginal && activeTool == StudioTool.BG_ERASER && eraserMode == EraserMode.MAGIC) {
                                    detectTapGestures { offset ->
                                        val nx = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                        val ny = (offset.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                        commit(
                                            latestState.copy(
                                                eraseOps = latestState.eraseOps + EraseOp.MagicTap(
                                                    normX = nx,
                                                    normY = ny,
                                                    tolerance = eraserTolerance.roundToInt(),
                                                ),
                                            ),
                                        )
                                    }
                                }
                            }
                            .pointerInput(
                                activeTool,
                                eraserMode,
                                eraserBrushNorm,
                                drawIsMosaic,
                                drawColorArgb,
                                drawWidthNorm,
                                drawOpacity,
                                selectedOverlayId,
                                selectedTextId,
                                compareOriginal,
                            ) {
                                if (compareOriginal) return@pointerInput
                                detectDragGestures(
                                    onDragStart = { start ->
                                        val w = size.width.toFloat().coerceAtLeast(1f)
                                        val h = size.height.toFloat().coerceAtLeast(1f)
                                        val nx = (start.x / w).coerceIn(0f, 1f)
                                        val ny = (start.y / h).coerceIn(0f, 1f)
                                        when (activeTool) {
                                            StudioTool.CROP -> {
                                                val r = latestState.cropRect
                                                val corners = listOf(
                                                    r.left to r.top,
                                                    r.right to r.top,
                                                    r.left to r.bottom,
                                                    r.right to r.bottom,
                                                )
                                                activeDragCorner = corners.withIndex()
                                                    .minByOrNull { abs(it.value.first - nx) + abs(it.value.second - ny) }
                                                    ?.takeIf { abs(it.value.first - nx) + abs(it.value.second - ny) < 0.28f }
                                                    ?.index ?: -1
                                            }
                                            StudioTool.BG_ERASER -> {
                                                if (eraserMode != EraserMode.MAGIC) {
                                                    activeStrokePoints = listOf(nx to ny)
                                                }
                                            }
                                            StudioTool.DRAW -> {
                                                activeStrokePoints = listOf(nx to ny)
                                            }
                                            else -> Unit
                                        }
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        val w = size.width.toFloat().coerceAtLeast(1f)
                                        val h = size.height.toFloat().coerceAtLeast(1f)
                                        val nx = (change.position.x / w).coerceIn(0f, 1f)
                                        val ny = (change.position.y / h).coerceIn(0f, 1f)
                                        val dx = dragAmount.x / w
                                        val dy = dragAmount.y / h

                                        when (activeTool) {
                                            StudioTool.CROP -> {
                                                val r = latestState.cropRect
                                                val next = when (activeDragCorner) {
                                                    0 -> r.copy(left = nx, top = ny)
                                                    1 -> r.copy(right = nx, top = ny)
                                                    2 -> r.copy(left = nx, bottom = ny)
                                                    3 -> r.copy(right = nx, bottom = ny)
                                                    else -> r
                                                }.clamped(0.12f)
                                                updateLive(latestState.copy(cropRect = next))
                                            }
                                            StudioTool.BG_ERASER -> {
                                                if (eraserMode != EraserMode.MAGIC) {
                                                    activeStrokePoints = activeStrokePoints + (nx to ny)
                                                }
                                            }
                                            StudioTool.DRAW -> {
                                                activeStrokePoints = activeStrokePoints + (nx to ny)
                                            }
                                            StudioTool.OVERLAY -> {
                                                val targetId = selectedOverlayId ?: latestState.imageLayers.lastOrNull()?.id ?: return@detectDragGestures
                                                updateLive(
                                                    latestState.copy(
                                                        imageLayers = latestState.imageLayers.map {
                                                            if (it.id == targetId) {
                                                                it.copy(
                                                                    posX = (it.posX + dx).coerceIn(0.02f, 0.98f),
                                                                    posY = (it.posY + dy).coerceIn(0.02f, 0.98f),
                                                                )
                                                            } else it
                                                        },
                                                    ),
                                                )
                                            }
                                            StudioTool.TEXT -> {
                                                val targetId = selectedTextId ?: latestState.textLayers.lastOrNull()?.id ?: return@detectDragGestures
                                                updateLive(
                                                    latestState.copy(
                                                        textLayers = latestState.textLayers.map {
                                                            if (it.id == targetId) {
                                                                it.copy(
                                                                    posX = (it.posX + dx).coerceIn(0.04f, 0.96f),
                                                                    posY = (it.posY + dy).coerceIn(0.04f, 0.96f),
                                                                )
                                                            } else it
                                                        },
                                                    ),
                                                )
                                            }
                                            else -> Unit
                                        }
                                    },
                                    onDragEnd = {
                                        when (activeTool) {
                                            StudioTool.CROP -> {
                                                activeDragCorner = -1
                                                commit(latestState)
                                            }
                                            StudioTool.BG_ERASER -> {
                                                if (eraserMode != EraserMode.MAGIC && activeStrokePoints.isNotEmpty()) {
                                                    commit(
                                                        latestState.copy(
                                                            eraseOps = latestState.eraseOps + EraseOp.BrushStroke(
                                                                points = activeStrokePoints,
                                                                radiusNorm = eraserBrushNorm,
                                                                isRestore = eraserMode == EraserMode.RESTORE,
                                                            ),
                                                        ),
                                                    )
                                                }
                                                activeStrokePoints = emptyList()
                                            }
                                            StudioTool.DRAW -> {
                                                if (activeStrokePoints.isNotEmpty()) {
                                                    commit(
                                                        latestState.copy(
                                                            drawStrokes = latestState.drawStrokes + DrawStroke(
                                                                points = activeStrokePoints,
                                                                colorArgb = drawColorArgb,
                                                                widthNorm = drawWidthNorm,
                                                                opacity = drawOpacity,
                                                                isMosaic = drawIsMosaic,
                                                            ),
                                                        ),
                                                    )
                                                }
                                                activeStrokePoints = emptyList()
                                            }
                                            StudioTool.OVERLAY, StudioTool.TEXT -> commit(latestState)
                                            else -> Unit
                                        }
                                    },
                                    onDragCancel = {
                                        activeDragCorner = -1
                                        activeStrokePoints = emptyList()
                                    },
                                )
                            },
                    ) {
                        // Fundo xadrez exibido apenas ao usar o removedor de fundo ou com transparência ativa
                        val showTransparencyGrid = !compareOriginal && (
                            activeTool == StudioTool.BG_ERASER ||
                                (state.eraseOps.isNotEmpty() && state.bgFillMode == BackgroundFillMode.TRANSPARENT)
                            )
                        if (showTransparencyGrid) {
                            Canvas(modifier = Modifier.fillMaxSize().clipToBounds()) {
                                val cell = 14.dp.toPx()
                                val cols = (size.width / cell).toInt() + 1
                                val rows = (size.height / cell).toInt() + 1
                                for (r in 0..rows) {
                                    for (c in 0..cols) {
                                        drawRect(
                                            color = if ((r + c) % 2 == 0) Color(0xFF3A3A40) else Color(0xFF26262B),
                                            topLeft = Offset(c * cell, r * cell),
                                            size = Size(cell, cell),
                                        )
                                    }
                                }
                            }
                        }

                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = item.displayName,
                            contentScale = ContentScale.FillBounds,
                            modifier = Modifier.fillMaxSize(),
                        )

                        // Moldura de recorte com regra dos terços e cantos arrastáveis
                        if (!compareOriginal && activeTool == StudioTool.CROP) {
                            val r = state.cropRect
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val left = r.left * size.width
                                val top = r.top * size.height
                                val right = r.right * size.width
                                val bottom = r.bottom * size.height
                                val shade = Color.Black.copy(alpha = 0.55f)
                                drawRect(shade, Offset.Zero, Size(size.width, top))
                                drawRect(shade, Offset(0f, bottom), Size(size.width, size.height - bottom))
                                drawRect(shade, Offset(0f, top), Size(left, bottom - top))
                                drawRect(shade, Offset(right, top), Size(size.width - right, bottom - top))

                                drawRect(Color.White, Offset(left, top), Size(right - left, bottom - top), style = Stroke(width = 2.dp.toPx()))
                                val thirdW = (right - left) / 3f
                                val thirdH = (bottom - top) / 3f
                                val gridColor = Color.White.copy(alpha = 0.45f)
                                drawLine(gridColor, Offset(left + thirdW, top), Offset(left + thirdW, bottom), strokeWidth = 1.dp.toPx())
                                drawLine(gridColor, Offset(left + thirdW * 2, top), Offset(left + thirdW * 2, bottom), strokeWidth = 1.dp.toPx())
                                drawLine(gridColor, Offset(left, top + thirdH), Offset(right, top + thirdH), strokeWidth = 1.dp.toPx())
                                drawLine(gridColor, Offset(left, top + thirdH * 2), Offset(right, top + thirdH * 2), strokeWidth = 1.dp.toPx())

                                val handleR = 8.dp.toPx()
                                listOf(
                                    Offset(left, top),
                                    Offset(right, top),
                                    Offset(left, bottom),
                                    Offset(right, bottom),
                                ).forEach { center ->
                                    drawCircle(Color(0xFFFF6D1A), radius = handleR, center = center)
                                    drawCircle(Color.White, radius = handleR, center = center, style = Stroke(width = 2.dp.toPx()))
                                }
                            }
                        }

                        // Prévia instantânea do traço atual (borracha ou desenho)
                        if (activeStrokePoints.size >= 2) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val previewColor = when {
                                    activeTool == StudioTool.BG_ERASER && eraserMode == EraserMode.RESTORE -> Color(0x9966BB6A)
                                    activeTool == StudioTool.BG_ERASER -> Color(0x99FF5252)
                                    drawIsMosaic -> Color(0x88FFFFFF)
                                    else -> Color(drawColorArgb.toInt()).copy(alpha = drawOpacity)
                                }
                                val strokePx = (if (activeTool == StudioTool.BG_ERASER) eraserBrushNorm * 2f else drawWidthNorm) * maxOf(size.width, size.height)
                                for (i in 0 until activeStrokePoints.lastIndex) {
                                    val a = activeStrokePoints[i]
                                    val b = activeStrokePoints[i + 1]
                                    drawLine(
                                        color = previewColor,
                                        start = Offset(a.first * size.width, a.second * size.height),
                                        end = Offset(b.first * size.width, b.second * size.height),
                                        strokeWidth = strokePx,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Painel inspetor vertical da ferramenta selecionada
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.36f),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                when (activeTool) {
                    StudioTool.CROP -> CropPanel(
                        state = state,
                        sourceWidth = workingSource?.width ?: 1000,
                        sourceHeight = workingSource?.height ?: 1000,
                        onCommit = ::commit,
                    )

                    StudioTool.ADJUST -> AdjustPanel(
                        state = state,
                        onCommit = ::commit,
                    )

                    StudioTool.BG_ERASER -> EraserPanel(
                        state = state,
                        mode = eraserMode,
                        onModeChange = { eraserMode = it },
                        tolerance = eraserTolerance,
                        onToleranceChange = { eraserTolerance = it },
                        brushNorm = eraserBrushNorm,
                        onBrushNormChange = { eraserBrushNorm = it },
                        onPickBgImage = { pickBgImageLauncher.launch(arrayOf("image/*")) },
                        onCommit = ::commit,
                    )

                    StudioTool.OVERLAY -> OverlayPanel(
                        state = state,
                        selectedId = selectedOverlayId,
                        onSelectId = { selectedOverlayId = it },
                        onAddImage = { pickOverlayLauncher.launch(arrayOf("image/*")) },
                        onCommit = ::commit,
                        onDeleteOverlay = { id ->
                            overlayBitmaps = overlayBitmaps - id
                            if (selectedOverlayId == id) selectedOverlayId = null
                            commit(state.copy(imageLayers = state.imageLayers.filterNot { it.id == id }))
                        },
                    )

                    StudioTool.TEXT -> TextPanel(
                        state = state,
                        selectedId = selectedTextId,
                        onSelectId = { selectedTextId = it },
                        onAddText = { editingTextLayer = null; showTextDialog = true },
                        onEditText = { layer -> editingTextLayer = layer; showTextDialog = true },
                        onCommit = ::commit,
                    )

                    StudioTool.DRAW -> DrawPanel(
                        state = state,
                        isMosaic = drawIsMosaic,
                        onMosaicChange = { drawIsMosaic = it },
                        colorArgb = drawColorArgb,
                        onColorChange = { drawColorArgb = it },
                        widthNorm = drawWidthNorm,
                        onWidthChange = { drawWidthNorm = it },
                        opacity = drawOpacity,
                        onOpacityChange = { drawOpacity = it },
                        onCommit = ::commit,
                    )
                }
            }
        }

        // Barra inferior com 6 ferramentas equilibradas (zero scroll horizontal)
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 2.dp, vertical = 4.dp),
            ) {
                StudioTool.entries.forEach { tool ->
                    val selected = tool == activeTool
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .background(
                                if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else Color.Transparent,
                                RoundedCornerShape(10.dp),
                            )
                            .clickable { activeTool = tool }
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Icon(
                            imageVector = tool.icon,
                            contentDescription = appString(tool.labelRes),
                            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp),
                        )
                        Text(
                            text = appString(tool.labelRes),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }

    if (showTextDialog) {
        StudioTextDialog(
            initial = editingTextLayer ?: PhotoTextLayer(
                id = "txt_${UUID.randomUUID().toString().take(8)}",
                text = "",
            ),
            onDismiss = { showTextDialog = false; editingTextLayer = null },
            onSave = { layer ->
                val nextLayers = if (editingTextLayer == null) {
                    state.textLayers + layer
                } else {
                    state.textLayers.map { if (it.id == layer.id) layer else it }
                }
                commit(state.copy(textLayers = nextLayers))
                selectedTextId = layer.id
                showTextDialog = false
                editingTextLayer = null
            },
        )
    }

    if (showSaveDialog) {
        val defaultPng = state.eraseOps.isNotEmpty() && state.bgFillMode == BackgroundFillMode.TRANSPARENT
        var usePng by remember(defaultPng) { mutableStateOf(defaultPng) }
        var replaceOriginal by remember { mutableStateOf(false) }

        fun performSave(targetReplace: Boolean) {
            val full = sourceFull ?: return
            isSaving = true
            scope.launch {
                val format = if (usePng) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
                val quality = if (usePng) 100 else 95
                val ext = if (usePng) "png" else "jpg"
                val mime = if (usePng) "image/png" else "image/jpeg"

                val rendered = withContext(Dispatchers.Default) {
                    runCatching {
                        PhotoStudioEngine.renderStudioBitmap(
                            source = full,
                            state = state,
                            overlayBitmaps = overlayBitmaps,
                            backgroundBitmap = bgImageBitmap,
                        )
                    }.getOrNull()
                }
                if (rendered == null) {
                    isSaving = false
                    showSaveDialog = false
                    Toast.makeText(context, appResources.getString(R.string.msg_action_failed), Toast.LENGTH_SHORT).show()
                    return@launch
                }

                if (targetReplace) {
                    val targetUri = Uri.parse(item.uriString)
                    var recoverableSender: android.content.IntentSender? = null
                    val writeResult = withContext(Dispatchers.IO) {
                        try {
                            val written = context.contentResolver.openOutputStream(targetUri, "wt")?.use { out ->
                                rendered.compress(format, quality, out)
                            } ?: false
                            if (written) "OK" else "FAIL"
                        } catch (sec: SecurityException) {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                "NEED_WRITE_PERM"
                            } else if (Build.VERSION.SDK_INT == Build.VERSION_CODES.Q && sec is RecoverableSecurityException) {
                                recoverableSender = sec.userAction.actionIntent.intentSender
                                "NEED_RECOVERABLE"
                            } else {
                                "FAIL"
                            }
                        } catch (_: Throwable) {
                            "FAIL"
                        }
                    }

                    if (writeResult == "OK") {
                        rendered.recycle()
                        isSaving = false
                        showSaveDialog = false
                        Toast.makeText(context, appResources.getString(R.string.msg_edited_replaced), Toast.LENGTH_SHORT).show()
                        onSaved()
                        return@launch
                    } else if (writeResult == "NEED_WRITE_PERM" || writeResult == "NEED_RECOVERABLE") {
                        rendered.recycle()
                        isSaving = false
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                            runCatching {
                                val pi = MediaStore.createWriteRequest(context.contentResolver, listOf(targetUri))
                                pendingReplaceWriteAction = { performSave(true) }
                                writePermissionLauncher.launch(IntentSenderRequest.Builder(pi.intentSender).build())
                                return@launch
                            }
                        } else if (recoverableSender != null) {
                            runCatching {
                                pendingReplaceWriteAction = { performSave(true) }
                                writePermissionLauncher.launch(IntentSenderRequest.Builder(recoverableSender!!).build())
                                return@launch
                            }
                        }
                        Toast.makeText(context, appResources.getString(R.string.msg_action_failed), Toast.LENGTH_SHORT).show()
                        showSaveDialog = false
                        return@launch
                    } else {
                        rendered.recycle()
                        isSaving = false
                        showSaveDialog = false
                        Toast.makeText(context, appResources.getString(R.string.msg_action_failed), Toast.LENGTH_SHORT).show()
                        return@launch
                    }
                } else {
                    val ok = withContext(Dispatchers.IO) {
                        runCatching {
                            val values = ContentValues().apply {
                                put(MediaStore.Images.Media.DISPLAY_NAME, "${item.displayName.substringBeforeLast('.')}_edited_${System.currentTimeMillis()}.$ext")
                                put(MediaStore.Images.Media.MIME_TYPE, mime)
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/KrillionGallery")
                                }
                            }
                            val dest = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                                ?: return@runCatching false
                            context.contentResolver.openOutputStream(dest)?.use { out ->
                                rendered.compress(format, quality, out)
                            } ?: return@runCatching false
                            true
                        }.getOrDefault(false)
                    }
                    rendered.recycle()
                    isSaving = false
                    showSaveDialog = false
                    Toast.makeText(
                        context,
                        appResources.getString(if (ok) R.string.msg_edited_saved else R.string.msg_action_failed),
                        Toast.LENGTH_SHORT,
                    ).show()
                    if (ok) onSaved()
                }
            }
        }

        AlertDialog(
            onDismissRequest = { if (!isSaving) showSaveDialog = false },
            title = { Text(appString(R.string.studio_save_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { replaceOriginal = false }.padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = !replaceOriginal, onClick = { replaceOriginal = false })
                        Text(appString(R.string.studio_save_mode_copy))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { replaceOriginal = true }.padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = replaceOriginal, onClick = { replaceOriginal = true })
                        Text(appString(R.string.studio_save_mode_replace))
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { usePng = true }.padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = usePng, onClick = { usePng = true })
                        Text(appString(R.string.studio_format_png))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { usePng = false }.padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = !usePng, onClick = { usePng = false })
                        Text(appString(R.string.studio_format_jpg))
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !isSaving,
                    onClick = { performSave(replaceOriginal) },
                ) { Text(appString(R.string.studio_save)) }
            },
            dismissButton = {
                TextButton(enabled = !isSaving, onClick = { showSaveDialog = false }) {
                    Text(appString(DesignR.string.krillion_btn_cancel))
                }
            },
        )
    }
}

@Composable
private fun CropPanel(
    state: PhotoStudioState,
    sourceWidth: Int,
    sourceHeight: Int,
    onCommit: (PhotoStudioState) -> Unit,
) {
    KrillionDropdownSelector(
        items = CropAspect.entries,
        selectedItem = state.editParams.cropAspect,
        itemLabel = { it.label },
        onSelect = { aspect ->
            val rect = PhotoStudioEngine.applyCropAspectToRect(aspect, sourceWidth, sourceHeight)
            onCommit(
                state.copy(
                    editParams = state.editParams.copy(cropAspect = aspect),
                    cropRect = rect,
                ),
            )
        },
        prefixLabel = appString(R.string.studio_crop_aspect),
        modifier = Modifier.fillMaxWidth(),
    )
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
            onClick = {
                onCommit(state.copy(editParams = state.editParams.copy(rotationDegrees = (state.editParams.rotationDegrees + 90) % 360)))
            },
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(8.dp),
        ) {
            Icon(Icons.AutoMirrored.Outlined.RotateRight, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(appString(R.string.btn_rotate), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        OutlinedButton(
            onClick = {
                onCommit(state.copy(editParams = state.editParams.copy(flipHorizontal = !state.editParams.flipHorizontal)))
            },
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(8.dp),
        ) {
            Icon(Icons.Outlined.Flip, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(appString(R.string.studio_flip_h), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        OutlinedButton(
            onClick = {
                onCommit(state.copy(editParams = state.editParams.copy(flipVertical = !state.editParams.flipVertical)))
            },
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(8.dp),
        ) {
            Text(appString(R.string.studio_flip_v), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
    StudioSlider(
        label = "${appString(R.string.studio_straighten)}: ${String.format(Locale.US, "%.1f", state.straightenDeg)}°",
        value = state.straightenDeg,
        range = -45f..45f,
        onValueChange = { onCommit(state.copy(straightenDeg = it)) },
    )
    OutlinedButton(
        onClick = {
            onCommit(
                state.copy(
                    cropRect = NormalizedCropRect(),
                    straightenDeg = 0f,
                    editParams = state.editParams.copy(cropAspect = CropAspect.FREE, rotationDegrees = 0, flipHorizontal = false, flipVertical = false),
                ),
            )
        },
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(appString(R.string.studio_reset_crop))
    }
}

@Composable
private fun AdjustPanel(
    state: PhotoStudioState,
    onCommit: (PhotoStudioState) -> Unit,
) {
    val p = state.editParams
    KrillionDropdownSelector(
        items = PhotoFilterPreset.entries,
        selectedItem = p.filterPreset,
        itemLabel = { it.label },
        onSelect = { preset -> onCommit(state.copy(editParams = p.copy(filterPreset = preset))) },
        prefixLabel = appString(R.string.studio_filter_label),
        modifier = Modifier.fillMaxWidth(),
    )
    StudioSlider("${appString(R.string.editor_brightness)}: ${p.brightness.roundToInt()}", p.brightness, -80f..80f) {
        onCommit(state.copy(editParams = p.copy(brightness = it)))
    }
    StudioSlider("${appString(R.string.studio_exposure)}: ${(state.exposure * 100).roundToInt()}%", state.exposure, -1f..1f) {
        onCommit(state.copy(exposure = it))
    }
    StudioSlider("${appString(R.string.editor_contrast)}: ${String.format(Locale.US, "%.2f", p.contrast)}", p.contrast, 0.4f..2.0f) {
        onCommit(state.copy(editParams = p.copy(contrast = it)))
    }
    StudioSlider("${appString(R.string.editor_saturation)}: ${String.format(Locale.US, "%.2f", p.saturation)}", p.saturation, 0f..2.0f) {
        onCommit(state.copy(editParams = p.copy(saturation = it)))
    }
    StudioSlider("${appString(R.string.studio_warmth)}: ${p.warmth.roundToInt()}", p.warmth, -48f..48f) {
        onCommit(state.copy(editParams = p.copy(warmth = it)))
    }
    StudioSlider("${appString(R.string.studio_tint)}: ${p.tint.roundToInt()}", p.tint, -48f..48f) {
        onCommit(state.copy(editParams = p.copy(tint = it)))
    }
    StudioSlider("${appString(R.string.studio_vignette)}: ${(p.vignette * 100).roundToInt()}%", p.vignette, 0f..1f) {
        onCommit(state.copy(editParams = p.copy(vignette = it)))
    }
    OutlinedButton(
        onClick = {
            onCommit(
                state.copy(
                    exposure = 0f,
                    editParams = p.copy(
                        filterPreset = PhotoFilterPreset.NONE,
                        brightness = 0f,
                        contrast = 1f,
                        saturation = 1f,
                        warmth = 0f,
                        tint = 0f,
                        vignette = 0f,
                    ),
                ),
            )
        },
        modifier = Modifier.fillMaxWidth(),
    ) { Text(appString(R.string.studio_reset_adjust)) }
}

@Composable
private fun EraserPanel(
    state: PhotoStudioState,
    mode: EraserMode,
    onModeChange: (EraserMode) -> Unit,
    tolerance: Float,
    onToleranceChange: (Float) -> Unit,
    brushNorm: Float,
    onBrushNormChange: (Float) -> Unit,
    onPickBgImage: () -> Unit,
    onCommit: (PhotoStudioState) -> Unit,
) {
    Text(
        text = appString(if (mode == EraserMode.MAGIC) R.string.studio_eraser_hint_magic else R.string.studio_eraser_hint_brush),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(
            EraserMode.MAGIC to R.string.studio_eraser_magic,
            EraserMode.ERASE to R.string.studio_eraser_erase,
            EraserMode.RESTORE to R.string.studio_eraser_restore,
        ).forEach { (m, labelRes) ->
            if (mode == m) {
                Button(onClick = { onModeChange(m) }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(6.dp)) {
                    Text(appString(labelRes), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            } else {
                OutlinedButton(onClick = { onModeChange(m) }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(6.dp)) {
                    Text(appString(labelRes), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
    if (mode == EraserMode.MAGIC) {
        StudioSlider("${appString(R.string.studio_eraser_tolerance)}: ${tolerance.roundToInt()}", tolerance, 5f..110f, onToleranceChange)
    } else {
        StudioSlider("${appString(R.string.studio_eraser_brush)}: ${(brushNorm * 100).roundToInt()}%", brushNorm, 0.01f..0.15f, onBrushNormChange)
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
            onClick = { onCommit(state.copy(eraseOps = state.eraseOps + EraseOp.AutoCorners(tolerance.roundToInt()))) },
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(6.dp),
        ) { Text(appString(R.string.studio_eraser_auto), maxLines = 1, overflow = TextOverflow.Ellipsis) }
        OutlinedButton(
            enabled = state.eraseOps.isNotEmpty(),
            onClick = { onCommit(state.copy(eraseOps = state.eraseOps + EraseOp.InvertMask)) },
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(6.dp),
        ) { Text(appString(R.string.studio_eraser_invert), maxLines = 1, overflow = TextOverflow.Ellipsis) }
        OutlinedButton(
            enabled = state.eraseOps.isNotEmpty(),
            onClick = { onCommit(state.copy(eraseOps = emptyList())) },
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(6.dp),
        ) { Text(appString(R.string.studio_eraser_clear), maxLines = 1, overflow = TextOverflow.Ellipsis) }
    }
    KrillionDropdownSelector(
        items = BackgroundFillMode.entries,
        selectedItem = state.bgFillMode,
        itemLabel = {
            when (it) {
                BackgroundFillMode.TRANSPARENT -> appString(R.string.studio_bg_transparent)
                BackgroundFillMode.SOLID_COLOR -> appString(R.string.studio_bg_color)
                BackgroundFillMode.IMAGE -> appString(R.string.studio_bg_image)
            }
        },
        onSelect = { onCommit(state.copy(bgFillMode = it)) },
        prefixLabel = appString(R.string.studio_bg_fill),
        modifier = Modifier.fillMaxWidth(),
    )
    if (state.bgFillMode == BackgroundFillMode.SOLID_COLOR) {
        SwatchRow(selectedArgb = state.bgSolidColorArgb) { c ->
            onCommit(state.copy(bgSolidColorArgb = c))
        }
    } else if (state.bgFillMode == BackgroundFillMode.IMAGE) {
        Button(onClick = onPickBgImage, modifier = Modifier.fillMaxWidth()) {
            Text(appString(R.string.studio_pick_bg_image))
        }
    }
}

@Composable
private fun OverlayPanel(
    state: PhotoStudioState,
    selectedId: String?,
    onSelectId: (String) -> Unit,
    onAddImage: () -> Unit,
    onCommit: (PhotoStudioState) -> Unit,
    onDeleteOverlay: (String) -> Unit,
) {
    Button(onClick = onAddImage, modifier = Modifier.fillMaxWidth()) {
        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(appString(R.string.studio_add_overlay))
    }
    if (state.imageLayers.isEmpty()) {
        Text(appString(R.string.studio_no_overlays), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    Text(appString(R.string.studio_overlay_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    state.imageLayers.forEachIndexed { idx, layer ->
        val selected = layer.id == (selectedId ?: state.imageLayers.last().id)
        Surface(
            modifier = Modifier.fillMaxWidth().clickable { onSelectId(layer.id) },
            shape = RoundedCornerShape(10.dp),
            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
        ) {
            Row(modifier = Modifier.fillMaxWidth().padding(start = 10.dp, top = 4.dp, bottom = 4.dp, end = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(layer.label, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                IconButton(enabled = idx > 0, onClick = {
                    val m = state.imageLayers.toMutableList()
                    val item = m.removeAt(idx); m.add(idx - 1, item)
                    onCommit(state.copy(imageLayers = m))
                }, modifier = Modifier.size(44.dp)) { Icon(Icons.Outlined.ArrowUpward, contentDescription = appString(DesignR.string.krillion_cd_move_up), modifier = Modifier.size(18.dp)) }
                IconButton(enabled = idx < state.imageLayers.lastIndex, onClick = {
                    val m = state.imageLayers.toMutableList()
                    val item = m.removeAt(idx); m.add(idx + 1, item)
                    onCommit(state.copy(imageLayers = m))
                }, modifier = Modifier.size(44.dp)) { Icon(Icons.Outlined.ArrowDownward, contentDescription = appString(DesignR.string.krillion_cd_move_down), modifier = Modifier.size(18.dp)) }
                IconButton(onClick = { onDeleteOverlay(layer.id) }, modifier = Modifier.size(44.dp)) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = appString(DesignR.string.krillion_filter_delete), modifier = Modifier.size(18.dp))
                }
            }
        }
    }
    val active = state.imageLayers.firstOrNull { it.id == selectedId } ?: state.imageLayers.last()
    fun updateActive(transform: (PhotoImageLayer) -> PhotoImageLayer) {
        onCommit(state.copy(imageLayers = state.imageLayers.map { if (it.id == active.id) transform(it) else it }))
    }
    StudioSlider("${appString(R.string.studio_scale)}: ${(active.scale * 100).roundToInt()}%", active.scale, 0.15f..2.0f) { v ->
        updateActive { it.copy(scale = v) }
    }
    StudioSlider("${appString(R.string.studio_rotation)}: ${active.rotationDeg.roundToInt()}°", active.rotationDeg, -180f..180f) { v ->
        updateActive { it.copy(rotationDeg = v) }
    }
    StudioSlider("${appString(R.string.studio_opacity)}: ${(active.opacity * 100).roundToInt()}%", active.opacity, 0.1f..1f) { v ->
        updateActive { it.copy(opacity = v) }
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        KrillionDropdownSelector(
            items = OverlayShape.entries,
            selectedItem = active.shape,
            itemLabel = { it.name.lowercase().replaceFirstChar(Char::uppercase) },
            onSelect = { sh -> updateActive { it.copy(shape = sh) } },
            prefixLabel = appString(R.string.studio_shape),
            modifier = Modifier.weight(1f),
        )
        KrillionDropdownSelector(
            items = OverlayBlendMode.entries,
            selectedItem = active.blendMode,
            itemLabel = { it.name.lowercase().replaceFirstChar(Char::uppercase) },
            onSelect = { bm -> updateActive { it.copy(blendMode = bm) } },
            prefixLabel = appString(R.string.studio_blend),
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun TextPanel(
    state: PhotoStudioState,
    selectedId: String?,
    onSelectId: (String) -> Unit,
    onAddText: () -> Unit,
    onEditText: (PhotoTextLayer) -> Unit,
    onCommit: (PhotoStudioState) -> Unit,
) {
    Button(onClick = onAddText, modifier = Modifier.fillMaxWidth()) {
        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(appString(R.string.studio_add_text))
    }
    if (state.textLayers.isEmpty()) {
        Text(appString(R.string.studio_no_texts), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    Text(appString(R.string.studio_text_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    state.textLayers.forEach { layer ->
        val selected = layer.id == (selectedId ?: state.textLayers.last().id)
        Surface(
            modifier = Modifier.fillMaxWidth().clickable { onSelectId(layer.id) },
            shape = RoundedCornerShape(10.dp),
            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Row(modifier = Modifier.fillMaxWidth().padding(start = 12.dp, top = 4.dp, bottom = 4.dp, end = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(layer.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                IconButton(onClick = { onEditText(layer) }, modifier = Modifier.size(44.dp)) { Icon(Icons.Outlined.Edit, contentDescription = appString(DesignR.string.krillion_filter_edit), modifier = Modifier.size(18.dp)) }
                IconButton(onClick = { onCommit(state.copy(textLayers = state.textLayers.filterNot { it.id == layer.id })) }, modifier = Modifier.size(44.dp)) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = appString(DesignR.string.krillion_filter_delete), modifier = Modifier.size(18.dp))
                }
            }
        }
    }
    val active = state.textLayers.firstOrNull { it.id == selectedId } ?: state.textLayers.last()
    StudioSlider("${appString(R.string.studio_rotation)}: ${active.rotationDeg.roundToInt()}°", active.rotationDeg, -180f..180f) { v ->
        onCommit(state.copy(textLayers = state.textLayers.map { if (it.id == active.id) it.copy(rotationDeg = v) else it }))
    }
    StudioSlider("${appString(R.string.studio_opacity)}: ${(active.opacity * 100).roundToInt()}%", active.opacity, 0.1f..1f) { v ->
        onCommit(state.copy(textLayers = state.textLayers.map { if (it.id == active.id) it.copy(opacity = v) else it }))
    }
}

@Composable
private fun DrawPanel(
    state: PhotoStudioState,
    isMosaic: Boolean,
    onMosaicChange: (Boolean) -> Unit,
    colorArgb: Long,
    onColorChange: (Long) -> Unit,
    widthNorm: Float,
    onWidthChange: (Float) -> Unit,
    opacity: Float,
    onOpacityChange: (Float) -> Unit,
    onCommit: (PhotoStudioState) -> Unit,
) {
    Text(appString(R.string.studio_draw_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (!isMosaic) {
            Button(onClick = { onMosaicChange(false) }, modifier = Modifier.weight(1f)) { Text(appString(R.string.studio_draw_brush)) }
            OutlinedButton(onClick = { onMosaicChange(true) }, modifier = Modifier.weight(1f)) { Text(appString(R.string.studio_draw_mosaic)) }
        } else {
            OutlinedButton(onClick = { onMosaicChange(false) }, modifier = Modifier.weight(1f)) { Text(appString(R.string.studio_draw_brush)) }
            Button(onClick = { onMosaicChange(true) }, modifier = Modifier.weight(1f)) { Text(appString(R.string.studio_draw_mosaic)) }
        }
    }
    if (!isMosaic) {
        SwatchRow(selectedArgb = colorArgb, onSelect = onColorChange)
    }
    StudioSlider("${appString(R.string.studio_draw_width)}: ${(widthNorm * 100).roundToInt()}%", widthNorm, 0.005f..0.08f, onWidthChange)
    StudioSlider("${appString(R.string.studio_opacity)}: ${(opacity * 100).roundToInt()}%", opacity, 0.15f..1f, onOpacityChange)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
            enabled = state.drawStrokes.isNotEmpty(),
            onClick = { onCommit(state.copy(drawStrokes = state.drawStrokes.dropLast(1))) },
            modifier = Modifier.weight(1f),
        ) { Text(appString(R.string.studio_draw_undo)) }
        OutlinedButton(
            enabled = state.drawStrokes.isNotEmpty(),
            onClick = { onCommit(state.copy(drawStrokes = emptyList())) },
            modifier = Modifier.weight(1f),
        ) { Text(appString(R.string.studio_draw_clear)) }
    }
}

@Composable
private fun SwatchRow(selectedArgb: Long, onSelect: (Long) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        STUDIO_SWATCHES.forEach { c ->
            val selected = selectedArgb == c
            Surface(
                modifier = Modifier.size(28.dp).clickable { onSelect(c) },
                shape = CircleShape,
                color = Color(c.toInt()),
                border = BorderStroke(if (selected) 2.5.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else Color.Gray),
            ) {}
        }
    }
}

@Composable
private fun StudioSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.labelMedium)
        Slider(value = value, onValueChange = onValueChange, valueRange = range)
    }
}

@Composable
private fun StudioTextDialog(
    initial: PhotoTextLayer,
    onDismiss: () -> Unit,
    onSave: (PhotoTextLayer) -> Unit,
) {
    var text by remember(initial.id) { mutableStateOf(initial.text) }
    var sizeSp by remember(initial.id) { mutableStateOf(initial.fontSizeSp.roundToInt().toString()) }
    var colorArgb by remember(initial.id) { mutableLongStateOf(initial.colorArgb) }
    var bold by remember(initial.id) { mutableStateOf(initial.bold) }
    var hasBg by remember(initial.id) { mutableStateOf(initial.hasBackground) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(appString(if (initial.text.isEmpty()) R.string.studio_add_text else R.string.studio_edit_text)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text(appString(R.string.studio_text_label)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = sizeSp,
                    onValueChange = { sizeSp = it },
                    label = { Text(appString(R.string.studio_text_size)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                SwatchRow(selectedArgb = colorArgb, onSelect = { colorArgb = it })
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = hasBg, onCheckedChange = { hasBg = it })
                    Text(appString(R.string.studio_text_bg), style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.width(12.dp))
                    Checkbox(checked = bold, onCheckedChange = { bold = it })
                    Text(appString(R.string.studio_text_bold), style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = text.isNotBlank(),
                onClick = {
                    onSave(
                        initial.copy(
                            text = text.trim(),
                            fontSizeSp = (sizeSp.toFloatOrNull() ?: 28f).coerceIn(12f, 72f),
                            colorArgb = colorArgb,
                            bold = bold,
                            hasBackground = hasBg,
                        ),
                    )
                },
            ) { Text(appString(DesignR.string.krillion_btn_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(appString(DesignR.string.krillion_btn_cancel)) }
        },
    )
}
