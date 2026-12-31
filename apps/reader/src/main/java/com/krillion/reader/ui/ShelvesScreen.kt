package com.krillion.reader.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.LibraryAdd
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.krillion.core.designsystem.components.KrillionBadge
import com.krillion.core.designsystem.components.KrillionBundledCard
import com.krillion.core.designsystem.components.KrillionEmptyState
import com.krillion.core.designsystem.components.KrillionIconBadge
import com.krillion.core.designsystem.components.krillionListPaddingWithDock
import com.krillion.core.designsystem.locale.appString
import com.krillion.core.designsystem.theme.LocalKrillionIsDark
import com.krillion.reader.R
import com.krillion.reader.model.LibraryDisplayMode
import com.krillion.reader.model.LibrarySortOrder
import com.krillion.reader.model.ReaderShelf
import com.krillion.reader.model.ReaderWork
import eu.kanade.tachiyomi.source.online.HttpSource
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign

/**
 * Aba "Prateleiras": exibe estantes fisicas de madeira com capas levemente inclinadas e
 * sobrepostas como volumes apoiados lado a lado. Ao deslizar o dedo sobre uma prateleira,
 * ela entra em foco (escurece o restante da tela), amplia a capa sob o dedo de forma fluida,
 * aceita fling com inercia respeitando os limites da estante, e deslizar para cima abre a obra.
 *
 * Implementada sem subcomposicoes aninhadas (`BoxWithConstraints` / `AnimatedVisibility`)
 * dentro de itens do `LazyColumn` para garantir estabilidade total no Compose runtime.
 */
@Composable
fun ShelvesOverviewScreen(
    shelves: List<ReaderShelf>,
    works: List<ReaderWork>,
    sourceProvider: (Long) -> HttpSource?,
    onOpenShelf: (ReaderShelf) -> Unit,
    onOpenWork: (ReaderWork) -> Unit,
    onCreateShelf: (String) -> Unit,
    onRenameShelf: (String, String) -> Unit,
    onDeleteShelf: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val uniqueShelves = remember(shelves) { shelves.distinctBy { it.id }.sortedBy { it.order } }
    val uniqueWorks = remember(works) { works.distinctBy { it.id } }

    var showCreateDialog by remember { mutableStateOf(false) }
    var renamingShelf by remember { mutableStateOf<ReaderShelf?>(null) }
    var focusedShelfId by remember { mutableStateOf<String?>(null) }

    val fallbackOuterWidthPx = remember(configuration.screenWidthDp, density) {
        with(density) { configuration.screenWidthDp.dp.toPx() }.coerceAtLeast(320f)
    }
    var outerWidthPx by remember(fallbackOuterWidthPx) { mutableFloatStateOf(fallbackOuterWidthPx) }
    val horizontalPadPx = with(density) { 28.dp.toPx() }
    val shelfWidthPx = (outerWidthPx - horizontalPadPx).coerceAtLeast(240f)

    LaunchedEffect(uniqueShelves) {
        if (focusedShelfId != null && uniqueShelves.none { it.id == focusedShelfId }) {
            focusedShelfId = null
        }
    }

    BackHandler(enabled = focusedShelfId != null) {
        focusedShelfId = null
    }

    val dimAlpha by animateFloatAsState(
        targetValue = if (focusedShelfId != null) 0.74f else 0f,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "shelf_spotlight_dim",
    )

    if (uniqueShelves.isEmpty()) {
        Box(modifier = modifier.fillMaxSize()) {
            KrillionEmptyState(
                icon = Icons.Outlined.CollectionsBookmark,
                title = appString(R.string.empty_shelves_title),
                subtitle = appString(R.string.empty_shelves_sub),
                actionLabel = appString(R.string.btn_new_shelf),
                onAction = { showCreateDialog = true },
            )
        }
    } else {
        val anyFocused = focusedShelfId != null
        Box(
            modifier = modifier
                .fillMaxSize()
                .onSizeChanged { if (it.width > 0) outerWidthPx = it.width.toFloat() },
        ) {
            if (dimAlpha > 0.01f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = dimAlpha))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { focusedShelfId = null },
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = krillionListPaddingWithDock(PaddingValues(horizontal = 14.dp, vertical = 12.dp)),
                verticalArrangement = Arrangement.spacedBy(22.dp),
            ) {
                items(uniqueShelves, key = { it.id }) { shelf ->
                    val shelfWorks = remember(uniqueWorks, shelf.id) {
                        uniqueWorks
                            .filter { shelf.id in it.shelfIds }
                            .sortedByDescending { it.lastOpenedMillis }
                    }
                    val isFocused = focusedShelfId == shelf.id

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .zIndex(if (isFocused) 10f else 1f)
                            .graphicsLayer {
                                val targetScale = if (anyFocused && !isFocused) 0.965f else 1f
                                scaleX = targetScale
                                scaleY = targetScale
                                alpha = if (anyFocused && !isFocused) 0.34f else 1f
                                clip = false
                            },
                    ) {
                        PhysicalBookshelfItem(
                            shelf = shelf,
                            works = shelfWorks,
                            shelfWidthPx = shelfWidthPx,
                            isFocused = isFocused,
                            anyFocused = anyFocused,
                            sourceProvider = sourceProvider,
                            onFocus = {
                                if (shelfWorks.isNotEmpty()) {
                                    focusedShelfId = shelf.id
                                }
                            },
                            onDismissFocus = { focusedShelfId = null },
                            onOpenShelf = {
                                if (anyFocused && !isFocused) {
                                    focusedShelfId = null
                                } else {
                                    focusedShelfId = null
                                    onOpenShelf(shelf)
                                }
                            },
                            onOpenWork = { work ->
                                focusedShelfId = null
                                onOpenWork(work)
                            },
                            onRename = {
                                if (anyFocused && !isFocused) {
                                    focusedShelfId = null
                                } else {
                                    renamingShelf = shelf
                                }
                            },
                            onDelete = {
                                if (anyFocused && !isFocused) {
                                    focusedShelfId = null
                                } else {
                                    if (focusedShelfId == shelf.id) focusedShelfId = null
                                    onDeleteShelf(shelf.id)
                                }
                            },
                        )
                    }
                }

                item(key = "add_shelf_btn") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer { alpha = if (anyFocused) 0.25f else 1f },
                    ) {
                        KrillionBundledCard(
                            onClick = {
                                if (anyFocused) focusedShelfId = null else showCreateDialog = true
                            },
                            contentPadding = PaddingValues(14.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = appString(R.string.btn_new_shelf),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        ShelfNameDialog(
            title = appString(R.string.btn_new_shelf),
            initialName = "",
            onConfirm = { name ->
                onCreateShelf(name)
                showCreateDialog = false
            },
            onDismiss = { showCreateDialog = false },
        )
    }

    renamingShelf?.let { shelf ->
        ShelfNameDialog(
            title = appString(R.string.btn_rename_shelf),
            initialName = shelf.name,
            onConfirm = { next ->
                onRenameShelf(shelf.id, next)
                renamingShelf = null
            },
            onDismiss = { renamingShelf = null },
        )
    }
}

@Composable
private fun PhysicalBookshelfItem(
    shelf: ReaderShelf,
    works: List<ReaderWork>,
    shelfWidthPx: Float,
    isFocused: Boolean,
    anyFocused: Boolean,
    sourceProvider: (Long) -> HttpSource?,
    onFocus: () -> Unit,
    onDismissFocus: () -> Unit,
    onOpenShelf: () -> Unit,
    onOpenWork: (ReaderWork) -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
) {
    val isDark = LocalKrillionIsDark.current
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var menuOpen by remember { mutableStateOf(false) }
    val unreadTotal = remember(works) { works.sumOf { it.unreadCount } }

    val scrubIndex = remember(shelf.id) { Animatable(0f) }
    val swipeUpOffsetPx = remember(shelf.id) { Animatable(0f) }
    val focusAnim by animateFloatAsState(
        targetValue = if (isFocused) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
        label = "shelf_focus_anim",
    )

    val latestIsFocused by rememberUpdatedState(isFocused)
    val latestAnyFocused by rememberUpdatedState(anyFocused)
    val latestWorks by rememberUpdatedState(works)
    val latestShelfWidthPx by rememberUpdatedState(shelfWidthPx)
    val latestOnFocus by rememberUpdatedState(onFocus)
    val latestOnDismissFocus by rememberUpdatedState(onDismissFocus)
    val latestOnOpenWork by rememberUpdatedState(onOpenWork)

    LaunchedEffect(works.size) {
        if (works.isEmpty()) {
            scrubIndex.snapTo(0f)
        } else if (scrubIndex.value > works.lastIndex.toFloat()) {
            scrubIndex.snapTo(works.lastIndex.toFloat())
        }
    }

    LaunchedEffect(isFocused) {
        if (!isFocused) {
            swipeUpOffsetPx.animateTo(0f, spring(dampingRatio = 0.8f, stiffness = 400f))
        }
    }

    val woodBackTop = if (isDark) Color(0xFF211812) else Color(0xFFEBDCC9)
    val woodBackBottom = if (isDark) Color(0xFF140E0A) else Color(0xFFD5BE9E)
    val railColor = if (isDark) Color(0xFF3A291D) else Color(0xFFB5926B)
    val plankTop = if (isDark) Color(0xFF5D422E) else Color(0xFFC8A177)
    val plankBottom = if (isDark) Color(0xFF322116) else Color(0xFF8C6643)
    val plankHighlight = if (isDark) Color(0xFF7D5C43) else Color(0xFFDFBE99)
    val grainColor = if (isDark) Color(0x28000000) else Color(0x225E3F24)

    val baseCoverWidth = 74.dp
    val baseCoverHeight = 112.dp
    val coverWidthPx = with(density) { baseCoverWidth.toPx() }
    val restingStepPx = with(density) { 46.dp.toPx() }
    val focusedStepPx = with(density) { 68.dp.toPx() }
    val openThresholdPx = with(density) { 72.dp.toPx() }
    val dismissThresholdPx = with(density) { 64.dp.toPx() }

    val safeContainerWidthPx = shelfWidthPx.coerceAtLeast(240f)
    val maxRestingSlots = remember(safeContainerWidthPx, restingStepPx) {
        ((safeContainerWidthPx - with(density) { 40.dp.toPx() }) / restingStepPx).toInt().coerceIn(1, 10)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { clip = false },
    ) {
        // Placa superior da prateleira
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            KrillionIconBadge(
                icon = Icons.Outlined.CollectionsBookmark,
                size = 32.dp,
                iconSize = 16.dp,
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onOpenShelf),
            ) {
                Text(
                    text = shelf.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isFocused) Color.White else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = appString(R.string.label_shelf_meta, works.size),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isFocused) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (unreadTotal > 0) {
                KrillionBadge(text = "$unreadTotal", highlighted = true)
            }
            IconButton(
                onClick = onOpenShelf,
                modifier = Modifier.size(34.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.GridView,
                    contentDescription = appString(R.string.label_display_settings),
                    tint = if (isFocused) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp),
                )
            }
            Box {
                IconButton(
                    onClick = {
                        if (anyFocused && !isFocused) onDismissFocus() else menuOpen = true
                    },
                    modifier = Modifier.size(34.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MoreVert,
                        contentDescription = null,
                        tint = if (isFocused) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp),
                    )
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text(appString(R.string.btn_rename_shelf)) },
                        leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                        onClick = {
                            menuOpen = false
                            onRename()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(appString(R.string.btn_remove)) },
                        leadingIcon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null) },
                        onClick = {
                            menuOpen = false
                            onDelete()
                        },
                    )
                }
            }
        }

        // Nicho de madeira + volumes apoiados na prancha
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { clip = false },
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .padding(horizontal = 2.dp)
                    .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                    .background(Brush.verticalGradient(listOf(woodBackTop, woodBackBottom)))
                    .border(
                        width = if (isFocused) 1.5.dp else 1.dp,
                        color = if (isFocused) MaterialTheme.colorScheme.primary.copy(alpha = 0.65f) else railColor.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp),
                    ),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(18.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = if (isDark) 0.55f else 0.22f), Color.Transparent),
                            ),
                        ),
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .width(6.dp)
                        .fillMaxHeight()
                        .background(Brush.horizontalGradient(listOf(railColor, railColor.copy(alpha = 0.45f)))),
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .width(6.dp)
                        .fillMaxHeight()
                        .background(Brush.horizontalGradient(listOf(railColor.copy(alpha = 0.45f), railColor))),
                )
            }

            if (works.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp)
                        .clickable(onClick = onOpenShelf),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = appString(R.string.label_shelf_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isDark) Color(0xCCDFCCB7) else Color(0xCC5B4026),
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp)
                        .graphicsLayer { clip = false }
                        .pointerInput(shelf.id) {
                            awaitEachGesture {
                                val down = awaitFirstDown()
                                val touchSlop = viewConfiguration.touchSlop
                                val worksAtStart = latestWorks
                                if (worksAtStart.isEmpty()) return@awaitEachGesture

                                val dismissOther = latestAnyFocused && !latestIsFocused
                                val startedFocused = latestIsFocused
                                val downX = down.position.x
                                var mode = 0
                                var pointerUp = false
                                val velocityTracker = VelocityTracker()
                                velocityTracker.addPosition(down.uptimeMillis, down.position)

                                while (!pointerUp) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.singleOrNull { it.id == down.id } ?: break
                                    val travel = change.position - down.position
                                    if (change.isConsumed) break
                                    if (!change.pressed) {
                                        pointerUp = true
                                        if (mode == 0) {
                                            if (travel.getDistance() > touchSlop) return@awaitEachGesture
                                            if (dismissOther) {
                                                latestOnDismissFocus()
                                                return@awaitEachGesture
                                            }
                                        }
                                        break
                                    }
                                    val currentWorks = latestWorks
                                    if (currentWorks.isEmpty()) break
                                    val delta = change.positionChange()
                                    if (mode == 0) {
                                        if (travel.getDistance() <= touchSlop) continue
                                        if (dismissOther) return@awaitEachGesture
                                        val held = change.uptimeMillis - down.uptimeMillis >= viewConfiguration.longPressTimeoutMillis
                                        when (shelfDrag(travel.x, travel.y, startedFocused, held)) {
                                            ShelfDrag.SCROLL -> return@awaitEachGesture
                                            ShelfDrag.LIFT -> mode = 2
                                            ShelfDrag.BROWSE -> {
                                                mode = 1
                                                if (!startedFocused) {
                                                    latestOnFocus()
                                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                            }
                                        }
                                    }

                                    if (mode == 1) {
                                        change.consume()
                                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                                        val cur = scrubIndex.value
                                        val stepDelta = delta.x / focusedStepPx
                                        val maxIdx = currentWorks.lastIndex.toFloat()
                                        val effectiveDelta = if ((cur < 0f && stepDelta > 0f) || (cur > maxIdx && stepDelta < 0f)) {
                                            stepDelta * 0.35f
                                        } else {
                                            stepDelta
                                        }
                                        val bounded = (cur - effectiveDelta).coerceIn(-0.28f, maxIdx + 0.28f)
                                        scope.launch { scrubIndex.snapTo(bounded) }
                                    } else if (mode == 2) {
                                        change.consume()
                                        val nextOffset = (swipeUpOffsetPx.value + delta.y)
                                            .coerceIn(-openThresholdPx * 1.9f, dismissThresholdPx * 1.4f)
                                        scope.launch { swipeUpOffsetPx.snapTo(nextOffset) }
                                    }
                                }

                                val currentWorks = latestWorks
                                if (currentWorks.isEmpty()) return@awaitEachGesture

                                if (!pointerUp) {
                                    scope.launch { swipeUpOffsetPx.snapTo(0f) }
                                    return@awaitEachGesture
                                }
                                when (mode) {
                                    1 -> {
                                        val vxPxPerSec = velocityTracker.calculateVelocity().x
                                        val itemsPerSec = -vxPxPerSec / focusedStepPx
                                        val flingDelta = if (abs(itemsPerSec) > 1.2f) itemsPerSec * 0.45f else 0f
                                        val maxIdx = currentWorks.lastIndex.toFloat()
                                        val target = (scrubIndex.value + flingDelta)
                                            .roundToInt()
                                            .coerceIn(0, currentWorks.lastIndex)
                                            .toFloat()
                                        val initVel = if ((target == 0f && itemsPerSec < 0f) || (target == maxIdx && itemsPerSec > 0f)) {
                                            itemsPerSec.coerceIn(-10f, 10f)
                                        } else {
                                            itemsPerSec.coerceIn(-36f, 36f)
                                        }
                                        scope.launch {
                                            scrubIndex.animateTo(
                                                targetValue = target,
                                                animationSpec = spring(
                                                    dampingRatio = 0.84f,
                                                    stiffness = if (abs(target - scrubIndex.value) > 2f) 140f else 260f,
                                                ),
                                                initialVelocity = initVel,
                                            )
                                        }
                                    }

                                    2 -> {
                                        val offset = swipeUpOffsetPx.value
                                        if (offset <= -openThresholdPx) {
                                            val activeIdx = scrubIndex.value.roundToInt().coerceIn(0, currentWorks.lastIndex)
                                            val work = currentWorks[activeIdx]
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            scope.launch { swipeUpOffsetPx.snapTo(0f) }
                                            latestOnOpenWork(work)
                                        } else if (offset >= dismissThresholdPx) {
                                            scope.launch { swipeUpOffsetPx.snapTo(0f) }
                                            latestOnDismissFocus()
                                        } else {
                                            scope.launch {
                                                swipeUpOffsetPx.animateTo(
                                                    0f,
                                                    spring(dampingRatio = 0.75f, stiffness = 420f),
                                                )
                                            }
                                        }
                                    }

                                    0 -> {
                                        val widthPx = latestShelfWidthPx.coerceAtLeast(1f)
                                        if (!startedFocused) {
                                            val maxResting = ((widthPx - with(density) { 40.dp.toPx() }) / restingStepPx)
                                                .toInt()
                                                .coerceIn(1, 10)
                                            val visibleCount = minOf(currentWorks.size, maxResting)
                                            val totalRowW = coverWidthPx + (visibleCount - 1).coerceAtLeast(0) * restingStepPx
                                            val startX = (widthPx - totalRowW) / 2f
                                            val tapped = ((downX - startX) / restingStepPx)
                                                .toInt()
                                                .coerceIn(0, (visibleCount - 1).coerceAtLeast(0))
                                            latestOnFocus()
                                            scope.launch {
                                                scrubIndex.animateTo(
                                                    tapped.toFloat(),
                                                    spring(dampingRatio = 0.76f, stiffness = 340f),
                                                )
                                            }
                                        } else {
                                            val activeIdx = scrubIndex.value.roundToInt().coerceIn(0, currentWorks.lastIndex)
                                            val centerX = widthPx / 2f
                                            val hitHalfW = with(density) { 64.dp.toPx() }
                                            if (abs(downX - centerX) <= hitHalfW) {
                                                latestOnOpenWork(currentWorks[activeIdx])
                                            } else {
                                                val deltaIdx = if (downX > centerX) 1 else -1
                                                val target = (scrubIndex.value.roundToInt() + deltaIdx)
                                                    .coerceIn(0, currentWorks.lastIndex)
                                                    .toFloat()
                                                scope.launch {
                                                    scrubIndex.animateTo(
                                                        target,
                                                        spring(dampingRatio = 0.76f, stiffness = 300f),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        },
                ) {
                    val centerScrub = scrubIndex.value
                    val activeIndex = centerScrub.roundToInt().coerceIn(0, works.lastIndex)
                    val indicesToRender = remember(works.size, activeIndex, isFocused, maxRestingSlots) {
                        if (!isFocused) {
                            (0 until minOf(works.size, maxRestingSlots)).toList()
                        } else if (works.size <= 12) {
                            works.indices.toList()
                        } else {
                            ((activeIndex - 4).coerceAtLeast(0)..(activeIndex + 4).coerceAtMost(works.lastIndex)).toList()
                        }
                    }

                    indicesToRender.forEach { idx ->
                        val work = works[idx]
                        key(work.id) {
                            val unreadCount = remember(work.id, work.chapters) { work.unreadCount }
                            val signedDist = idx - centerScrub
                            val absDist = abs(signedDist)
                            val focusFactor = (1f - absDist).coerceIn(0f, 1f)

                            val maxResting = minOf(works.size, maxRestingSlots)
                            val restingRowW = coverWidthPx + (maxResting - 1).coerceAtLeast(0) * restingStepPx
                            val restingStartX = (safeContainerWidthPx - restingRowW) / 2f
                            val restingX = restingStartX + idx * restingStepPx

                            val focusedCenterX = (safeContainerWidthPx - coverWidthPx) / 2f
                            val spreadExtra = if (absDist > 0.01f) {
                                signedDist.sign * with(density) { 18.dp.toPx() } * (1f - focusFactor)
                            } else 0f
                            val focusedX = focusedCenterX + signedDist * focusedStepPx + spreadExtra

                            val tx = lerpFloat(restingX, focusedX, focusAnim)
                            val liftPx = with(density) { -24.dp.toPx() } * focusFactor
                            val ty = lerpFloat(0f, liftPx + swipeUpOffsetPx.value * focusFactor, focusAnim)

                            val focScale = lerpFloat(0.84f, 1.48f, focusFactor)
                            val scale = lerpFloat(1f, focScale, focusAnim)

                            val focRotZ = (signedDist.sign * 5.5f * (1f - focusFactor)).coerceIn(-10f, 10f)
                            val rotZ = lerpFloat(-4.2f, focRotZ, focusAnim)

                            val focRotY = (signedDist * -10f * (1f - focusFactor)).coerceIn(-20f, 20f)
                            val rotY = lerpFloat(9f, focRotY, focusAnim)

                            val zOrder = if (isFocused) 20f - absDist else (idx + 1).toFloat() * 0.1f
                            val isHighlighted = isFocused && focusFactor > 0.6f
                            val coverShape = RoundedCornerShape(
                                topStart = 5.dp,
                                topEnd = 6.dp,
                                bottomStart = 2.dp,
                                bottomEnd = 3.dp,
                            )

                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .zIndex(zOrder)
                                    .width(baseCoverWidth)
                                    .height(baseCoverHeight)
                                    .graphicsLayer {
                                        translationX = tx
                                        translationY = ty
                                        scaleX = scale
                                        scaleY = scale
                                        rotationZ = rotZ
                                        rotationY = rotY
                                        cameraDistance = 12f * density.density
                                        transformOrigin = TransformOrigin(0.5f, 1f)
                                        shadowElevation = if (isHighlighted) 18.dp.toPx() else 6.dp.toPx()
                                        shape = coverShape
                                        clip = true
                                    }
                                    .border(
                                        BorderStroke(
                                            width = if (isHighlighted) 1.6.dp else 0.6.dp,
                                            color = if (isHighlighted) {
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.9f)
                                            } else {
                                                Color.Black.copy(alpha = 0.35f)
                                            },
                                        ),
                                        coverShape,
                                    ),
                            ) {
                                WorkCoverImage(
                                    work = work,
                                    source = sourceProvider(work.sourceId),
                                    reqWidth = 240,
                                    modifier = Modifier.fillMaxSize(),
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.CenterStart)
                                        .width(4.dp)
                                        .fillMaxHeight()
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(
                                                    Color.White.copy(alpha = 0.24f),
                                                    Color.Black.copy(alpha = 0.12f),
                                                    Color.Transparent,
                                                ),
                                            ),
                                        ),
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .width(2.dp)
                                        .fillMaxHeight()
                                        .background(Color(0x66F5EFE6)),
                                )
                                if (unreadCount > 0) {
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(4.dp),
                                    ) {
                                        Text(
                                            text = "$unreadCount",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 0.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (!isFocused && works.size > indicesToRender.size) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.Black.copy(alpha = 0.72f),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 8.dp, end = 12.dp)
                                .zIndex(15f),
                        ) {
                            Text(
                                text = "+${works.size - indicesToRender.size}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
            }
        }

        // Prancha de madeira 3D com veios e sombra projetada
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                .background(plankHighlight),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(13.dp)
                .clip(RoundedCornerShape(bottomStart = 4.dp, bottomEnd = 4.dp))
                .background(Brush.verticalGradient(listOf(plankTop, plankBottom))),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val h = size.height
                val w = size.width
                drawLine(grainColor, Offset(w * 0.04f, h * 0.30f), Offset(w * 0.42f, h * 0.30f), strokeWidth = 1.4f)
                drawLine(grainColor, Offset(w * 0.56f, h * 0.35f), Offset(w * 0.94f, h * 0.35f), strokeWidth = 1.1f)
                drawLine(grainColor, Offset(w * 0.14f, h * 0.70f), Offset(w * 0.72f, h * 0.70f), strokeWidth = 1.3f)
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp)
                .height(9.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = if (isDark) 0.55f else 0.25f), Color.Transparent),
                    ),
                ),
        )

        // Indicador da obra em foco abaixo da prancha (sem AnimatedVisibility dentro de LazyColumn)
        if (works.isNotEmpty() && focusAnim > 0.04f) {
            val activeIdx = scrubIndex.value.roundToInt().coerceIn(0, works.lastIndex)
            val activeWork = works[activeIdx]
            val liftProgress = (-swipeUpOffsetPx.value / openThresholdPx).coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .graphicsLayer { alpha = focusAnim },
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xEE14161A),
                    border = BorderStroke(
                        1.dp,
                        if (liftProgress >= 0.9f) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.22f),
                    ),
                    modifier = Modifier
                        .shadow(12.dp, RoundedCornerShape(14.dp))
                        .widthIn(max = 280.dp)
                        .clickable { onOpenWork(activeWork) },
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f, fill = false)) {
                            Text(
                                text = activeWork.title,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${activeIdx + 1}/${works.size}  •  ${appString(R.string.hint_swipe_up_open)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (liftProgress >= 0.9f) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Icon(
                            imageVector = Icons.Outlined.KeyboardArrowUp,
                            contentDescription = null,
                            tint = if (liftProgress >= 0.9f) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

private fun lerpFloat(start: Float, end: Float, fraction: Float): Float =
    start + (end - start) * fraction

/**
 * Visao interna de uma prateleira nomeada: mostra a colecao inteira conforme o modo de grade ou lista escolhido.
 */
@Composable
fun ShelfDetailScreen(
    shelf: ReaderShelf,
    allWorks: List<ReaderWork>,
    displayMode: LibraryDisplayMode,
    columns: Int,
    sortOrder: LibrarySortOrder,
    sourceProvider: (Long) -> HttpSource?,
    onOpenWork: (ReaderWork) -> Unit,
    onToggleWorkInShelf: (String) -> Unit,
    onDisplayModeChange: (LibraryDisplayMode) -> Unit,
    onColumnsChange: (Int) -> Unit,
    onSortOrderChange: (LibrarySortOrder) -> Unit,
    onImportLocalToShelf: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    var showDisplayDialog by remember { mutableStateOf(false) }
    var showAssignDialog by remember { mutableStateOf(false) }
    val shelfWorks = remember(allWorks, shelf.id, sortOrder) {
        sortWorks(allWorks.distinctBy { it.id }.filter { shelf.id in it.shelfIds }, sortOrder)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = appString(R.string.btn_close))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = shelf.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = appString(R.string.label_shelf_meta, shelfWorks.size),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = { showAssignDialog = true }) {
                Icon(Icons.Outlined.LibraryAdd, contentDescription = appString(R.string.btn_assign_works))
            }
            IconButton(onClick = { showDisplayDialog = true }) {
                Icon(Icons.Outlined.GridView, contentDescription = appString(R.string.label_display_settings))
            }
        }

        if (shelfWorks.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                KrillionEmptyState(
                    icon = Icons.Outlined.CollectionsBookmark,
                    title = appString(R.string.label_shelf_empty),
                    subtitle = appString(R.string.empty_shelf_detail_sub),
                    actionLabel = appString(R.string.btn_import_local),
                    onAction = onImportLocalToShelf,
                )
            }
        } else {
            WorkCollectionView(
                works = shelfWorks,
                displayMode = displayMode,
                columns = columns,
                sourceProvider = sourceProvider,
                onOpenWork = onOpenWork,
                modifier = Modifier.weight(1f),
            )
        }
    }

    if (showDisplayDialog) {
        DisplayModeSortDialog(
            displayMode = displayMode,
            columns = columns,
            sortOrder = sortOrder,
            onDisplayModeChange = onDisplayModeChange,
            onColumnsChange = onColumnsChange,
            onSortOrderChange = onSortOrderChange,
            onDismiss = { showDisplayDialog = false },
        )
    }

    if (showAssignDialog) {
        AlertDialog(
            onDismissRequest = { showAssignDialog = false },
            title = { Text(appString(R.string.btn_assign_works)) },
            text = {
                LazyColumn(modifier = Modifier.fillMaxWidth().height(340.dp)) {
                    items(allWorks.distinctBy { it.id }.sortedBy { it.title.lowercase() }, key = { it.id }) { work ->
                        val checked = shelf.id in work.shelfIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleWorkInShelf(work.id) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(checked = checked, onCheckedChange = { onToggleWorkInShelf(work.id) })
                            Text(
                                text = work.title,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAssignDialog = false }) { Text(appString(R.string.btn_close)) }
            },
        )
    }
}

@Composable
private fun ShelfNameDialog(
    title: String,
    initialName: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    com.krillion.core.designsystem.components.KrillionTextInputDialog(
        title = title,
        label = appString(R.string.label_shelf_name),
        initialValue = initialName,
        confirmLabel = appString(R.string.btn_save),
        cancelLabel = appString(R.string.btn_close),
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    )
}

internal enum class ShelfDrag { SCROLL, BROWSE, LIFT }

internal fun shelfDrag(dx: Float, dy: Float, focused: Boolean, held: Boolean): ShelfDrag = when {
    abs(dx) > abs(dy) * 1.5f -> ShelfDrag.BROWSE
    focused && held && abs(dy) > abs(dx) * 1.5f -> ShelfDrag.LIFT
    else -> ShelfDrag.SCROLL
}
