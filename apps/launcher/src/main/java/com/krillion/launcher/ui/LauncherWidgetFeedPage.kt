package com.krillion.launcher.ui

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Waves
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.krillion.core.designsystem.R as DesignR
import com.krillion.core.designsystem.components.KrillionToggleRow
import com.krillion.core.designsystem.locale.appString
import com.krillion.core.designsystem.theme.LocalKrillionIsDark
import com.krillion.launcher.R
import com.krillion.launcher.model.HomeItemKind
import com.krillion.launcher.model.LauncherCategoryEngine
import com.krillion.launcher.model.LauncherColorUtils
import com.krillion.launcher.model.LauncherDatabase
import com.krillion.launcher.model.LauncherHomePlacement
import com.krillion.launcher.model.LauncherWidgetFeedPageConfig
import com.krillion.launcher.model.WidgetFeedBgMode
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Página inicial em modo Feed de Widgets: rolagem vertical livre com widgets posicionáveis e
 * redimensionáveis livremente sobre fundo transparente, cor sólida ou mar animado de camarõezinhos.
 */
@Composable
internal fun LauncherWidgetFeedPage(
    page: Int,
    config: LauncherWidgetFeedPageConfig,
    database: LauncherDatabase,
    appWidgetHost: AppWidgetHost,
    appWidgetManager: AppWidgetManager,
    activeDragId: String?,
    resizingWidgetId: String?,
    onActiveDragChange: (String?) -> Unit,
    onExitResizeWidget: () -> Unit,
    onUpdatePlacementBounds: (String, Float, Float, Float, Float) -> Unit,
    onLongPressPlacement: (LauncherHomePlacement) -> Unit,
    onSetPlacementZLayer: (String, Int) -> Unit,
    onToggleSnapWidgetsToCenter: (Boolean) -> Unit = {},
    onCenterPlacementHorizontally: (String) -> Unit = {},
    onAddWidget: () -> Unit,
    onOpenFeedSettings: () -> Unit,
    onOpenHomeMenu: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val topPad = contentPadding.calculateTopPadding()
    val bottomPad = contentPadding.calculateBottomPadding()
    val startPad = contentPadding.calculateStartPadding(layoutDirection)
    val endPad = contentPadding.calculateEndPadding(layoutDirection)
    val scrollState = rememberScrollState()
    val baseMultiplier = config.canvasHeightMultiplier.coerceIn(1.5f, 5.0f)
    val widgets = remember(database.freeformPlacements, page) {
        database.freeformPlacements
            .filter { it.page == page && it.kind == HomeItemKind.WIDGET }
            .sortedWith(compareBy<LauncherHomePlacement> { it.zLayer }.thenBy { it.id })
    }
    val lowestWidgetBottom = remember(widgets) {
        widgets.maxOfOrNull { it.yFraction + it.heightFraction } ?: 0f
    }
    var extraDepthScreens by remember(page) { mutableFloatStateOf(0f) }
    val canvasMultiplier = if (config.bgMode == WidgetFeedBgMode.SHRIMP_SEA) {
        maxOf(baseMultiplier, lowestWidgetBottom + 1.2f) + extraDepthScreens
    } else {
        maxOf(baseMultiplier, lowestWidgetBottom + 0.5f)
    }
    var liveWidgetBounds by remember { mutableStateOf<Map<String, WidgetBounds>>(emptyMap()) }
    var rawWidgetDragX by remember { mutableStateOf<Float?>(null) }
    var isSnappedCenter by remember { mutableStateOf(false) }
    var activeResizingGesture by remember { mutableStateOf(false) }
    val resizingPlacement = resizingWidgetId?.let { id ->
        widgets.firstOrNull { it.id == id }
    }
    val accentColor = resolveHexColor(database.appearance.accentColorHex, MaterialTheme.colorScheme.primary)
    val isDark = LocalKrillionIsDark.current
    val hostSurfaceIsLight = when (config.bgMode) {
        WidgetFeedBgMode.SHRIMP_SEA -> !isDark
        WidgetFeedBgMode.CUSTOM_COLOR -> {
            val rgb = LauncherColorUtils.parseHexRgb(config.customBgColorHex)
            rgb != null && !LauncherColorUtils.isDarkRgb(rgb.first, rgb.second, rgb.third)
        }
        WidgetFeedBgMode.TRANSPARENT -> !isDark
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds(),
    ) {
        val safeViewportWidth = (maxWidth - startPad - endPad).coerceAtLeast(1.dp)
        val safeViewportHeight = (maxHeight - topPad - bottomPad).coerceAtLeast(1.dp)
        val canvasHeight = safeViewportHeight * canvasMultiplier
        val parentWidthPx = with(density) { safeViewportWidth.toPx().coerceAtLeast(1f) }
        val viewportHeightPx = with(density) { safeViewportHeight.toPx().coerceAtLeast(1f) }

        LaunchedEffect(scrollState.value, scrollState.maxValue, config.bgMode, viewportHeightPx) {
            if (config.bgMode == WidgetFeedBgMode.SHRIMP_SEA && scrollState.maxValue > 0) {
                val expandThreshold = (viewportHeightPx * 0.85f).roundToInt()
                if (scrollState.value >= scrollState.maxValue - expandThreshold) {
                    extraDepthScreens += 2.5f
                }
            }
        }

        // 1. Fundo fixo edge-to-edge atrás da barra de status e navegação
        when (config.bgMode) {
            WidgetFeedBgMode.TRANSPARENT -> Unit
            WidgetFeedBgMode.CUSTOM_COLOR -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(resolveHexColor(config.customBgColorHex, Color(0xFF0B1018))),
                )
            }
            WidgetFeedBgMode.SHRIMP_SEA -> {
                LauncherShrimpSeaCanvas(
                    scrollOffsetPx = scrollState.value.toFloat(),
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        // 2. Área rolável com posicionamento totalmente livre de widgets dentro da área segura
        Box(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(
                    state = scrollState,
                    enabled = activeDragId == null && resizingWidgetId == null,
                ),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = startPad, top = topPad, end = endPad, bottom = bottomPad)
                    .height(canvasHeight)
                    .pointerInput(page, resizingWidgetId) {
                        detectTapGestures(
                            onTap = { if (resizingWidgetId != null) onExitResizeWidget() },
                            onLongPress = { onOpenHomeMenu() },
                        )
                    },
            ) {
                widgets.forEach { placement ->
                    key(placement.id) {
                        val isResizing = resizingWidgetId == placement.id
                        val baseBounds = WidgetBounds(
                            x = placement.xFraction,
                            y = placement.yFraction,
                            w = placement.widthFraction.coerceIn(0.14f, 1f),
                            h = placement.heightFraction.coerceIn(0.08f, 1.5f),
                        )
                        val live = liveWidgetBounds[placement.id] ?: baseBounds
                        val isDraggingThis = activeDragId == placement.id
                        val widgetScale by animateFloatAsState(
                            targetValue = if (isDraggingThis) 1.03f else 1f,
                            animationSpec = tween(120),
                            label = "feed_widget_drag_scale",
                        )

                        val widgetW = safeViewportWidth * live.w
                        val widgetH = safeViewportHeight * live.h
                        val xPx = (live.x * parentWidthPx).roundToInt()
                        val yPx = (live.y * viewportHeightPx).roundToInt()

                        Box(
                            modifier = Modifier
                                .zIndex(if (isDraggingThis) 1000f else placement.zLayer.toFloat())
                                .offset { IntOffset(xPx, yPx) }
                                .width(widgetW)
                                .height(widgetH)
                                .scale(widgetScale)
                                .then(
                                    if (isDraggingThis) {
                                        Modifier.border(2.dp, accentColor, RoundedCornerShape(14.dp))
                                    } else {
                                        Modifier
                                    },
                                ),
                        ) {
                            AndroidAppWidgetTileVisual(
                                appWidgetId = placement.appWidgetId,
                                appWidgetHost = appWidgetHost,
                                appWidgetManager = appWidgetManager,
                                widthDp = widgetW.value.roundToInt().coerceAtLeast(48),
                                heightDp = widgetH.value.roundToInt().coerceAtLeast(48),
                                hostSurfaceIsLight = hostSurfaceIsLight,
                                isActivelyResizing = isResizing && activeResizingGesture,
                                onDragLift = {
                                    if (database.lockDesktop) {
                                        onLongPressPlacement(placement)
                                        return@AndroidAppWidgetTileVisual false
                                    }
                                    if (resizingWidgetId != null) onExitResizeWidget()
                                    liveWidgetBounds = liveWidgetBounds + (placement.id to baseBounds)
                                    rawWidgetDragX = baseBounds.x
                                    isSnappedCenter = false
                                    onActiveDragChange(placement.id)
                                    true
                                },
                                onDragMove = { dxPx, dyPx ->
                                    val cur = liveWidgetBounds[placement.id] ?: baseBounds
                                    val nextRawX = ((rawWidgetDragX ?: cur.x) + dxPx / parentWidthPx).coerceIn(0f, (1f - cur.w).coerceAtLeast(0f))
                                    rawWidgetDragX = nextRawX
                                    val (displayX, snapped) = if (database.snapWidgetsToCenter) {
                                        LauncherCategoryEngine.snapWidgetToCenter(nextRawX, cur.w)
                                    } else {
                                        nextRawX to false
                                    }
                                    isSnappedCenter = snapped
                                    val nextY = (cur.y + dyPx / viewportHeightPx).coerceIn(0f, (canvasMultiplier - cur.h).coerceAtLeast(0f))
                                    liveWidgetBounds = liveWidgetBounds + (placement.id to cur.copy(x = displayX, y = nextY))
                                },
                                onDragDrop = {
                                    rawWidgetDragX = null
                                    isSnappedCenter = false
                                    val rawFinal = liveWidgetBounds[placement.id] ?: baseBounds
                                    liveWidgetBounds = liveWidgetBounds - placement.id
                                    onActiveDragChange(null)
                                    val finalX = if (database.snapWidgetsToCenter) {
                                        LauncherCategoryEngine.snapWidgetToCenter(rawFinal.x, rawFinal.w).first
                                    } else {
                                        rawFinal.x
                                    }
                                    onUpdatePlacementBounds(placement.id, finalX, rawFinal.y, rawFinal.w, rawFinal.h)
                                },
                                onDragCancel = {
                                    rawWidgetDragX = null
                                    isSnappedCenter = false
                                    liveWidgetBounds = liveWidgetBounds - placement.id
                                    onActiveDragChange(null)
                                },
                                onLongPressMenu = { onLongPressPlacement(placement) },
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                }

                // Sobreposição de redimensionamento livre com 8 alças
                if (resizingPlacement != null) {
                    val baseBounds = WidgetBounds(
                        x = resizingPlacement.xFraction,
                        y = resizingPlacement.yFraction,
                        w = resizingPlacement.widthFraction.coerceIn(0.14f, 1f),
                        h = resizingPlacement.heightFraction.coerceIn(0.08f, 1.5f),
                    )
                    val live = liveWidgetBounds[resizingPlacement.id] ?: baseBounds
                    val hitMarginPx = with(density) { 28.dp.toPx() }
                    val minW = 0.14f
                    val minH = 0.08f
                    val maxH = 1.5f

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .zIndex(1100f)
                            .pointerInput(resizingPlacement.id, parentWidthPx, viewportHeightPx, canvasMultiplier) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    val startBounds = liveWidgetBounds[resizingPlacement.id] ?: WidgetBounds(
                                        x = resizingPlacement.xFraction,
                                        y = resizingPlacement.yFraction,
                                        w = resizingPlacement.widthFraction.coerceIn(minW, 1f),
                                        h = resizingPlacement.heightFraction.coerceIn(minH, maxH),
                                    )
                                    val leftPx = startBounds.x * parentWidthPx
                                    val rightPx = (startBounds.x + startBounds.w) * parentWidthPx
                                    val topPx = startBounds.y * viewportHeightPx
                                    val bottomPx = (startBounds.y + startBounds.h) * viewportHeightPx
                                    val px = down.position.x
                                    val py = down.position.y

                                    val withinX = px >= leftPx - hitMarginPx && px <= rightPx + hitMarginPx
                                    val withinY = py >= topPx - hitMarginPx && py <= bottomPx + hitMarginPx
                                    val nearLeft = withinY && abs(px - leftPx) <= hitMarginPx
                                    val nearRight = withinY && abs(px - rightPx) <= hitMarginPx
                                    val nearTop = withinX && abs(py - topPx) <= hitMarginPx
                                    val nearBottom = withinX && abs(py - bottomPx) <= hitMarginPx
                                    val inside = px in leftPx..rightPx && py in topPx..bottomPx

                                    val mode = when {
                                        nearLeft && nearTop -> WidgetResizeMode.TOP_LEFT
                                        nearRight && nearTop -> WidgetResizeMode.TOP_RIGHT
                                        nearLeft && nearBottom -> WidgetResizeMode.BOTTOM_LEFT
                                        nearRight && nearBottom -> WidgetResizeMode.BOTTOM_RIGHT
                                        nearLeft -> WidgetResizeMode.LEFT
                                        nearRight -> WidgetResizeMode.RIGHT
                                        nearTop -> WidgetResizeMode.TOP
                                        nearBottom -> WidgetResizeMode.BOTTOM
                                        inside -> WidgetResizeMode.MOVE
                                        else -> WidgetResizeMode.NONE
                                    }

                                    if (mode == WidgetResizeMode.NONE) {
                                        var moved = false
                                        while (true) {
                                            val ev = awaitPointerEvent()
                                            val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                            if (!ch.pressed) {
                                                if (!moved) onExitResizeWidget()
                                                break
                                            }
                                            if ((ch.position - down.position).getDistance() > 16f) moved = true
                                        }
                                        return@awaitEachGesture
                                    }

                                    down.consume()
                                    activeResizingGesture = true
                                    liveWidgetBounds = liveWidgetBounds + (resizingPlacement.id to startBounds)
                                    var currentBounds = startBounds

                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                        if (!change.pressed) {
                                            change.consume()
                                            break
                                        }
                                        change.consume()
                                        val dxFrac = (change.position.x - down.position.x) / parentWidthPx
                                        val dyFrac = (change.position.y - down.position.y) / viewportHeightPx

                                        currentBounds = when (mode) {
                                            WidgetResizeMode.RIGHT -> {
                                                val nextW = (startBounds.w + dxFrac).coerceIn(minW, (1f - startBounds.x).coerceAtLeast(minW))
                                                startBounds.copy(w = nextW)
                                            }
                                            WidgetResizeMode.LEFT -> {
                                                val rightEdge = startBounds.x + startBounds.w
                                                val nextX = (startBounds.x + dxFrac).coerceIn(0f, (rightEdge - minW).coerceAtLeast(0f))
                                                startBounds.copy(x = nextX, w = (rightEdge - nextX).coerceIn(minW, 1f))
                                            }
                                            WidgetResizeMode.BOTTOM -> {
                                                val nextH = (startBounds.h + dyFrac).coerceIn(
                                                    minH,
                                                    (canvasMultiplier - startBounds.y).coerceAtMost(maxH).coerceAtLeast(minH),
                                                )
                                                startBounds.copy(h = nextH)
                                            }
                                            WidgetResizeMode.TOP -> {
                                                val bottomEdge = startBounds.y + startBounds.h
                                                val nextY = (startBounds.y + dyFrac).coerceIn(0f, (bottomEdge - minH).coerceAtLeast(0f))
                                                startBounds.copy(y = nextY, h = (bottomEdge - nextY).coerceIn(minH, maxH))
                                            }
                                            WidgetResizeMode.TOP_LEFT -> {
                                                val rightEdge = startBounds.x + startBounds.w
                                                val bottomEdge = startBounds.y + startBounds.h
                                                val nextX = (startBounds.x + dxFrac).coerceIn(0f, (rightEdge - minW).coerceAtLeast(0f))
                                                val nextY = (startBounds.y + dyFrac).coerceIn(0f, (bottomEdge - minH).coerceAtLeast(0f))
                                                WidgetBounds(nextX, nextY, (rightEdge - nextX).coerceIn(minW, 1f), (bottomEdge - nextY).coerceIn(minH, maxH))
                                            }
                                            WidgetResizeMode.TOP_RIGHT -> {
                                                val bottomEdge = startBounds.y + startBounds.h
                                                val nextW = (startBounds.w + dxFrac).coerceIn(minW, (1f - startBounds.x).coerceAtLeast(minW))
                                                val nextY = (startBounds.y + dyFrac).coerceIn(0f, (bottomEdge - minH).coerceAtLeast(0f))
                                                WidgetBounds(startBounds.x, nextY, nextW, (bottomEdge - nextY).coerceIn(minH, maxH))
                                            }
                                            WidgetResizeMode.BOTTOM_LEFT -> {
                                                val rightEdge = startBounds.x + startBounds.w
                                                val nextX = (startBounds.x + dxFrac).coerceIn(0f, (rightEdge - minW).coerceAtLeast(0f))
                                                val nextH = (startBounds.h + dyFrac).coerceIn(
                                                    minH,
                                                    (canvasMultiplier - startBounds.y).coerceAtMost(maxH).coerceAtLeast(minH),
                                                )
                                                WidgetBounds(nextX, startBounds.y, (rightEdge - nextX).coerceIn(minW, 1f), nextH)
                                            }
                                            WidgetResizeMode.BOTTOM_RIGHT -> {
                                                val nextW = (startBounds.w + dxFrac).coerceIn(minW, (1f - startBounds.x).coerceAtLeast(minW))
                                                val nextH = (startBounds.h + dyFrac).coerceIn(
                                                    minH,
                                                    (canvasMultiplier - startBounds.y).coerceAtMost(maxH).coerceAtLeast(minH),
                                                )
                                                startBounds.copy(w = nextW, h = nextH)
                                            }
                                            WidgetResizeMode.MOVE -> {
                                                val rawNextX = (startBounds.x + dxFrac).coerceIn(0f, (1f - startBounds.w).coerceAtLeast(0f))
                                                val (finalX, snapped) = if (database.snapWidgetsToCenter) {
                                                    LauncherCategoryEngine.snapWidgetToCenter(rawNextX, startBounds.w)
                                                } else {
                                                    rawNextX to false
                                                }
                                                isSnappedCenter = snapped
                                                val nextY = (startBounds.y + dyFrac).coerceIn(0f, (canvasMultiplier - startBounds.h).coerceAtLeast(0f))
                                                startBounds.copy(x = finalX, y = nextY)
                                            }
                                            WidgetResizeMode.NONE -> startBounds
                                        }
                                        liveWidgetBounds = liveWidgetBounds + (resizingPlacement.id to currentBounds)
                                    }
                                    activeResizingGesture = false
                                    isSnappedCenter = false
                                    liveWidgetBounds = liveWidgetBounds - resizingPlacement.id
                                    onUpdatePlacementBounds(
                                        resizingPlacement.id,
                                        currentBounds.x,
                                        currentBounds.y,
                                        currentBounds.w,
                                        currentBounds.h,
                                    )
                                }
                            },
                    ) {
                        WidgetResizeFrameVisual(
                            xPx = (live.x * parentWidthPx).roundToInt(),
                            yPx = (live.y * viewportHeightPx).roundToInt(),
                            widthDp = safeViewportWidth * live.w,
                            heightDp = safeViewportHeight * live.h,
                            widthPct = (live.w * 100).roundToInt(),
                            heightPct = (live.h * 100).roundToInt(),
                            accentColor = accentColor,
                            isActivelyResizing = activeResizingGesture,
                        )
                    }
                }
            }
        }

        // 3. Estado vazio convidativo
        if (widgets.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color(0xFF0E1014).copy(alpha = 0.62f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(contentPadding)
                    .padding(horizontal = 28.dp),
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Widgets,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(34.dp),
                    )
                    Text(
                        text = appString(R.string.widget_feed_empty_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = appString(R.string.widget_feed_empty_sub),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.80f),
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onAddWidget,
                            shape = RoundedCornerShape(999.dp),
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(appString(R.string.widget_feed_btn_add))
                        }
                        OutlinedButton(
                            onClick = onOpenFeedSettings,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                        ) {
                            Icon(
                                if (config.bgMode == WidgetFeedBgMode.SHRIMP_SEA) Icons.Outlined.Waves else Icons.Outlined.Palette,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(appString(R.string.widget_feed_btn_bg), color = Color.White)
                        }
                    }
                }
            }
        }

        VerticalCenterSnapGuideLine(
            visible = isSnappedCenter,
            accentColor = accentColor,
            modifier = Modifier
                .fillMaxSize()
                .padding(start = startPad, end = endPad)
                .zIndex(1150f),
        )

        // 4. Barra fixa de redimensionamento ou pílula flutuante de ações
        if (resizingPlacement != null) {
            WidgetResizeToolbarPopup(
                zLayer = resizingPlacement.zLayer,
                snapToCenter = database.snapWidgetsToCenter,
                showGridToggle = false,
                followsGrid = false,
                accentColor = accentColor,
                onToggleSnapToCenter = { onToggleSnapWidgetsToCenter(!database.snapWidgetsToCenter) },
                onToggleFollowGrid = {},
                onStepZLayer = { delta -> onSetPlacementZLayer(resizingPlacement.id, resizingPlacement.zLayer + delta) },
                onCenterNow = { onCenterPlacementHorizontally(resizingPlacement.id) },
                onDone = {
                    isSnappedCenter = false
                    onExitResizeWidget()
                },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .zIndex(1200f)
                    .padding(top = topPad + 12.dp),
            )
        } else {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color(0xFF0E1014).copy(alpha = 0.62f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .zIndex(900f)
                    .padding(top = topPad + 10.dp, end = endPad + 12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                ) {
                    IconButton(
                        onClick = onAddWidget,
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = appString(R.string.widget_feed_btn_add),
                            tint = Color.White,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(
                        onClick = onOpenFeedSettings,
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            imageVector = if (config.bgMode == WidgetFeedBgMode.SHRIMP_SEA) Icons.Outlined.Waves else Icons.Outlined.Palette,
                            contentDescription = appString(R.string.widget_feed_btn_bg),
                            tint = accentColor,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Diálogo para configurar uma página como Feed de Widgets, escolher o fundo
 * (transparente, cor sólida customizada ou mar animado de camarõezinhos) e altura rolável.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WidgetFeedSettingsDialog(
    pageIndex: Int,
    config: LauncherWidgetFeedPageConfig,
    onSave: (LauncherWidgetFeedPageConfig) -> Unit,
    onDismiss: () -> Unit,
) {
    var enabled by remember(pageIndex, config) { mutableStateOf(config.enabled) }
    var bgMode by remember(pageIndex, config) { mutableStateOf(config.bgMode) }
    var customHex by remember(pageIndex, config) { mutableStateOf(config.customBgColorHex) }
    var heightMult by remember(pageIndex, config) { mutableStateOf(config.canvasHeightMultiplier.coerceIn(1.5f, 5.0f)) }
    val heightOptions = remember { listOf(1.5f, 2.0f, 2.5f, 3.5f, 4.5f) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(appString(R.string.widget_feed_settings_title, pageIndex + 1)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                KrillionToggleRow(
                    label = appString(R.string.widget_feed_toggle_enable),
                    subtitle = appString(R.string.widget_feed_toggle_sub),
                    checked = enabled,
                    onCheckedChange = { enabled = it },
                )

                Text(
                    text = appString(R.string.widget_feed_bg_section),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FilterChip(
                        selected = bgMode == WidgetFeedBgMode.TRANSPARENT,
                        onClick = { bgMode = WidgetFeedBgMode.TRANSPARENT },
                        label = { Text(appString(R.string.widget_feed_bg_transparent)) },
                    )
                    FilterChip(
                        selected = bgMode == WidgetFeedBgMode.CUSTOM_COLOR,
                        onClick = { bgMode = WidgetFeedBgMode.CUSTOM_COLOR },
                        label = { Text(appString(R.string.widget_feed_bg_color)) },
                    )
                    FilterChip(
                        selected = bgMode == WidgetFeedBgMode.SHRIMP_SEA,
                        onClick = { bgMode = WidgetFeedBgMode.SHRIMP_SEA },
                        label = { Text(appString(R.string.widget_feed_bg_shrimp)) },
                    )
                }

                when (bgMode) {
                    WidgetFeedBgMode.CUSTOM_COLOR -> {
                        LauncherColorPickerRow(
                            label = appString(R.string.widget_feed_bg_color_picker),
                            hexValue = customHex,
                            previewColor = resolveHexColor(customHex, Color(0xFF0B1018)),
                            onSelectHex = { hex ->
                                customHex = hex.ifBlank { "#0B1018" }
                            },
                        )
                    }
                    WidgetFeedBgMode.SHRIMP_SEA -> {
                        Text(
                            text = appString(R.string.widget_feed_bg_shrimp_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    WidgetFeedBgMode.TRANSPARENT -> Unit
                }

                Text(
                    text = appString(R.string.widget_feed_height_section),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    heightOptions.forEach { mult ->
                        FilterChip(
                            selected = abs(heightMult - mult) < 0.05f,
                            onClick = { heightMult = mult },
                            label = { Text("${mult}x") },
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        LauncherWidgetFeedPageConfig(
                            enabled = enabled,
                            bgMode = bgMode,
                            customBgColorHex = customHex,
                            canvasHeightMultiplier = heightMult,
                        ),
                    )
                },
            ) {
                Text(appString(DesignR.string.krillion_btn_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(appString(DesignR.string.krillion_btn_cancel))
            }
        },
    )
}
