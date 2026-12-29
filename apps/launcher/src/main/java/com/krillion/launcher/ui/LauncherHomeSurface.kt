package com.krillion.launcher.ui

import com.krillion.launcher.ui.*
import android.app.role.RoleManager
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.SizeF
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.AspectRatio
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.krillion.core.common.KrillionViewPrefsRepository
import com.krillion.core.designsystem.R as DesignR
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.core.designsystem.components.KrillionHoldToConfirmButton
import com.krillion.core.designsystem.components.krillionScrollVelocityTilt
import com.krillion.core.designsystem.components.KrillionActionInputBar
import com.krillion.core.designsystem.components.KrillionAppIcon
import com.krillion.core.designsystem.components.KrillionBackupSection
import com.krillion.core.designsystem.components.KrillionDefaultAppConfig
import com.krillion.core.designsystem.components.KrillionDirectNumberInput
import com.krillion.core.designsystem.components.KrillionDropdownSelector
import com.krillion.core.designsystem.components.KrillionEditableFilterBar
import com.krillion.core.designsystem.components.KrillionEmptyState
import com.krillion.core.designsystem.components.KrillionActiveSearchChip
import com.krillion.core.designsystem.components.KrillionExpandableSearchFab
import com.krillion.core.designsystem.components.KrillionGridSortConfig
import com.krillion.core.designsystem.components.KrillionGridSortDialog
import com.krillion.core.designsystem.components.KrillionSectionHeader
import com.krillion.core.designsystem.components.KrillionSettingsScreen
import com.krillion.core.designsystem.components.KrillionSortOption
import com.krillion.core.designsystem.components.KrillionToggleRow
import com.krillion.core.designsystem.components.KrillionTokens
import com.krillion.core.designsystem.components.KrillionTopAppBar
import com.krillion.core.designsystem.locale.LocalAppResources
import com.krillion.core.designsystem.locale.appString
import com.krillion.launcher.data.InstalledLauncherAppsLoader
import com.krillion.launcher.data.KrillionNotificationBadgeService
import com.krillion.launcher.data.LauncherCustomAppIcon
import com.krillion.launcher.data.LauncherRepository
import com.krillion.launcher.model.DrawerSortMode
import com.krillion.launcher.model.GestureAction
import com.krillion.launcher.model.HomeItemKind
import com.krillion.launcher.model.HomeLayoutMode
import com.krillion.launcher.model.IconShapeMode
import com.krillion.launcher.model.LauncherAppItem
import com.krillion.launcher.model.LauncherCategoryEngine
import com.krillion.launcher.model.LauncherDatabase
import com.krillion.launcher.model.LauncherFolder
import com.krillion.launcher.model.LauncherHomePlacement
import com.krillion.launcher.ui.LauncherColorPickerRow
import com.krillion.launcher.ui.NiagaraAlphabetScroller
import com.krillion.launcher.ui.resolveAutoContentColor
import com.krillion.launcher.ui.resolveHexColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt
import com.krillion.launcher.*
import com.krillion.launcher.R

@Composable
internal fun HomeSurface(
    database: LauncherDatabase,
    appMap: Map<String, LauncherAppItem>,
    hiddenSet: Set<String>,
    iconShape: Shape,
    appWidgetHost: AppWidgetHost,
    appWidgetManager: AppWidgetManager,
    resizingWidgetId: String?,
    onExitResizeWidget: () -> Unit,
    showDefaultPrompt: Boolean,
    onRequestDefaultHome: () -> Unit,
    onDismissDefaultPrompt: () -> Unit,
    onLaunchApp: (LauncherAppItem) -> Unit,
    onLongPressApp: (LauncherAppItem) -> Unit,
    onOpenFolder: (LauncherFolder) -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenDockEditor: () -> Unit,
    onOpenHomeMenu: (Int) -> Unit,
    onMovePlacement: (String, Float, Float, Boolean) -> Unit,
    onUpdatePlacementBounds: (String, Float, Float, Float, Float) -> Unit,
    onMovePlacementToPage: (String, Int) -> Unit,
    onLongPressPlacement: (LauncherHomePlacement) -> Unit,
    onTogglePlacementFreePosition: (String, Boolean) -> Unit,
    onSetPlacementZLayer: (String, Int) -> Unit,
    onAddWidgetForPage: (Int) -> Unit = {},
    onOpenWidgetFeedSettings: (Int) -> Unit = {},
    onTriggerGesture: (GestureAction) -> Unit,
    selectedHomePage: Int,
    onPageChanged: (Int) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val topInset = contentPadding.calculateTopPadding()
    val bottomSystemInset = contentPadding.calculateBottomPadding()
    val startInset = contentPadding.calculateStartPadding(layoutDirection)
    val endInset = contentPadding.calculateEndPadding(layoutDirection)
    var bottomOverlayHeightPx by remember { mutableIntStateOf(0) }
    val bottomReserveDp = with(density) { bottomOverlayHeightPx.toDp() }.coerceAtLeast(bottomSystemInset)
    val pageCount = database.pageCount.coerceIn(1, 8)
    val pagerState = rememberPagerState(initialPage = selectedHomePage.coerceIn(0, pageCount - 1), pageCount = { pageCount })
    val isCurrentPageWidgetFeed = database.widgetFeedPages[pagerState.currentPage]?.enabled == true
    val pagerScope = rememberCoroutineScope()
    var activeDragId by remember { mutableStateOf<String?>(null) }
    val appearance = database.appearance
    val effectiveAccent = resolveHexColor(appearance.accentColorHex, MaterialTheme.colorScheme.primary)
    val homeLabelColor = resolveHexColor(appearance.homeLabelColorHex, Color.White)
    val dockBaseBg = resolveHexColor(appearance.dockBgColorHex, MaterialTheme.colorScheme.surfaceContainer)
    val dockBgColor = dockBaseBg.copy(alpha = appearance.dockBgOpacityPct.coerceIn(0, 100) / 100f)
    val dockContentColor = resolveAutoContentColor(dockBaseBg)
    val pageIndicatorColor = resolveHexColor(appearance.pageIndicatorColorHex, Color.White)
    LaunchedEffect(selectedHomePage, pageCount) {
        val target = selectedHomePage.coerceIn(0, pageCount - 1)
        if (pagerState.currentPage != target) {
            pagerState.scrollToPage(target)
        }
    }
    LaunchedEffect(pagerState.currentPage) {
        onPageChanged(pagerState.currentPage)
    }

    var dragAccum by remember { mutableFloatStateOf(0f) }

    val homeApps = remember(database.homePackages, appMap, hiddenSet) {
        database.homePackages.mapNotNull { appMap[it] }.filterNot { it.packageName in hiddenSet }
    }
    val dockCols = database.dockSlots.coerceAtLeast(1)
    val maxDockApps = dockCols * database.dockRows.coerceIn(1, 2)
    val dockApps = remember(database.dockPackages, maxDockApps, appMap, hiddenSet) {
        database.dockPackages.mapNotNull { appMap[it] }.filterNot { it.packageName in hiddenSet }.take(maxDockApps)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(database.gestures, pagerState.currentPage, resizingWidgetId) {
                detectTapGestures(
                    onTap = { if (resizingWidgetId != null) onExitResizeWidget() },
                    onDoubleTap = { onTriggerGesture(database.gestures.doubleTap) },
                    onLongPress = { onOpenHomeMenu(pagerState.currentPage) },
                )
            }
            .pointerInput(database.gestures, resizingWidgetId, isCurrentPageWidgetFeed) {
                if (isCurrentPageWidgetFeed) return@pointerInput
                detectVerticalDragGestures(
                    onDragStart = { dragAccum = 0f },
                    onVerticalDrag = { _, dragAmount ->
                        if (resizingWidgetId == null) dragAccum += dragAmount
                    },
                    onDragEnd = {
                        if (resizingWidgetId == null) {
                            when {
                                dragAccum < -90f -> onTriggerGesture(database.gestures.swipeUp)
                                dragAccum > 90f -> onTriggerGesture(database.gestures.swipeDown)
                            }
                        }
                        dragAccum = 0f
                    },
                )
            },
    ) {
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = activeDragId == null && resizingWidgetId == null,
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            val feedConfig = database.widgetFeedPages[page]
            if (feedConfig?.enabled == true) {
                LauncherWidgetFeedPage(
                    page = page,
                    config = feedConfig,
                    database = database,
                    appWidgetHost = appWidgetHost,
                    appWidgetManager = appWidgetManager,
                    activeDragId = activeDragId,
                    resizingWidgetId = resizingWidgetId,
                    onActiveDragChange = { activeDragId = it },
                    onExitResizeWidget = onExitResizeWidget,
                    onUpdatePlacementBounds = onUpdatePlacementBounds,
                    onLongPressPlacement = onLongPressPlacement,
                    onSetPlacementZLayer = onSetPlacementZLayer,
                    onAddWidget = { onAddWidgetForPage(page) },
                    onOpenFeedSettings = { onOpenWidgetFeedSettings(page) },
                    onOpenHomeMenu = { onOpenHomeMenu(page) },
                    contentPadding = PaddingValues(
                        start = startInset,
                        top = topInset,
                        end = endInset,
                        bottom = bottomReserveDp,
                    ),
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            start = startInset,
                            top = topInset,
                            end = endInset,
                            bottom = bottomReserveDp,
                        ),
                ) {
                    if (database.homeLayout == HomeLayoutMode.FREEFORM_MILLIMETRIC || database.homeLayout == HomeLayoutMode.GRID) {
                        FreeformHomePage(
                            page = page,
                            pageCount = pageCount,
                            database = database,
                            appMap = appMap,
                            hiddenSet = hiddenSet,
                            iconShape = iconShape,
                            appWidgetHost = appWidgetHost,
                            appWidgetManager = appWidgetManager,
                            activeDragId = activeDragId,
                            resizingWidgetId = resizingWidgetId,
                            onActiveDragChange = { activeDragId = it },
                            onExitResizeWidget = onExitResizeWidget,
                            onLaunchApp = onLaunchApp,
                            onOpenFolder = onOpenFolder,
                            onMovePlacement = onMovePlacement,
                            onUpdatePlacementBounds = onUpdatePlacementBounds,
                            onFlipPageWhileDragging = { placementId, targetPage ->
                                if (targetPage in 0 until pageCount) {
                                    onMovePlacementToPage(placementId, targetPage)
                                    pagerScope.launch { pagerState.animateScrollToPage(targetPage) }
                                }
                            },
                            onLongPressPlacement = onLongPressPlacement,
                            onTogglePlacementFreePosition = onTogglePlacementFreePosition,
                            onSetPlacementZLayer = onSetPlacementZLayer,
                            onOpenHomeMenu = { onOpenHomeMenu(page) },
                        )
                    } else {
                        StructuredHomePage(
                            page = page,
                            database = database,
                            homeApps = homeApps,
                            iconShape = iconShape,
                            onLaunchApp = onLaunchApp,
                            onLongPressApp = onLongPressApp,
                            onOpenFolder = onOpenFolder,
                        )
                    }
                }
            }
        }

        // Indicador de páginas + Dock flutuando sobre o fundo edge-to-edge e acima da barra de navegação
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .onSizeChanged { bottomOverlayHeightPx = it.height }
                .padding(start = startInset, end = endInset, bottom = bottomSystemInset),
        ) {
            if (pageCount > 1) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(pageCount) { idx ->
                        val active = idx == pagerState.currentPage
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 3.dp)
                                .size(if (active) 7.dp else 5.dp)
                                .clip(CircleShape)
                                .background(
                                    if (active) pageIndicatorColor else pageIndicatorColor.copy(alpha = 0.42f),
                                ),
                        )
                    }
                }
            }

            // Dock personalizável sobre o wallpaper (sem ícone de gaveta; toque longo abre editor do Dock)
            if (database.showDock && database.dockSlots > 0) {
                val dockContainer = if (database.showDockBackground) dockBgColor else Color.Transparent
                val dockShape = RoundedCornerShape(appearance.dockCornerRadiusDp.coerceIn(0, 36).dp)
                Surface(
                    shape = dockShape,
                    color = dockContainer,
                    contentColor = dockContentColor,
                    border = if (database.showDockBackground) BorderStroke(1.dp, dockContentColor.copy(alpha = 0.16f)) else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .pointerInput(Unit) {
                            detectTapGestures(onLongPress = { onOpenDockEditor() })
                        },
                ) {
                    val rowsOfDock = remember(dockApps, dockCols) {
                        if (dockApps.isEmpty()) listOf(emptyList()) else dockApps.chunked(dockCols)
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (dockApps.isEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    shape = iconShape,
                                    color = dockBaseBg.copy(alpha = 0.85f),
                                    contentColor = dockContentColor,
                                    modifier = Modifier
                                        .size(appearance.dockIconSizeDp.dp)
                                        .clip(iconShape)
                                        .clickable { onOpenDockEditor() },
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Outlined.Add,
                                            contentDescription = appString(R.string.btn_customize_dock),
                                            tint = effectiveAccent,
                                        )
                                    }
                                }
                            }
                        } else {
                            rowsOfDock.forEach { rowApps ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    rowApps.forEach { app ->
                                        LauncherIconTile(
                                            packageName = app.packageName,
                                            customIconSpec = database.customIcons[app.packageName],
                                            label = database.customLabels[app.packageName] ?: app.label,
                                            iconSizeDp = appearance.dockIconSizeDp,
                                            shape = iconShape,
                                            showLabel = appearance.showDockLabels,
                                            textColor = homeLabelColor,
                                            labelSizeSp = appearance.homeLabelSizeSp,
                                            iconPaddingDp = appearance.iconPaddingDp,
                                            onClick = { onLaunchApp(app) },
                                            onLongClick = { onLongPressApp(app) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Banner flutuante sobreposto: nunca comprime nem diminui ícones/widgets da tela inicial
        DefaultLauncherShrimpBanner(
            visible = showDefaultPrompt,
            accentColor = effectiveAccent,
            onRequestDefaultHome = onRequestDefaultHome,
            onDismiss = onDismissDefaultPrompt,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = topInset)
                .zIndex(50f),
        )
    }
}

@Composable
internal fun FreeformHomePage(
    page: Int,
    pageCount: Int,
    database: LauncherDatabase,
    appMap: Map<String, LauncherAppItem>,
    hiddenSet: Set<String>,
    iconShape: Shape,
    appWidgetHost: AppWidgetHost,
    appWidgetManager: AppWidgetManager,
    activeDragId: String?,
    resizingWidgetId: String?,
    onActiveDragChange: (String?) -> Unit,
    onExitResizeWidget: () -> Unit,
    onLaunchApp: (LauncherAppItem) -> Unit,
    onOpenFolder: (LauncherFolder) -> Unit,
    onMovePlacement: (String, Float, Float, Boolean) -> Unit,
    onUpdatePlacementBounds: (String, Float, Float, Float, Float) -> Unit,
    onFlipPageWhileDragging: (String, Int) -> Unit,
    onLongPressPlacement: (LauncherHomePlacement) -> Unit,
    onTogglePlacementFreePosition: (String, Boolean) -> Unit,
    onSetPlacementZLayer: (String, Int) -> Unit,
    onOpenHomeMenu: () -> Unit,
) {
    val density = LocalDensity.current
    val effectiveSnapToGrid = database.homeLayout == HomeLayoutMode.GRID || database.snapToGrid
    val cols = database.homeGridColumns.coerceIn(2, 10)
    val rows = database.homeGridRows.coerceIn(3, 12)
    val items = remember(database.freeformPlacements, page, hiddenSet) {
        database.freeformPlacements
            .filter { p ->
                p.page == page &&
                    p.kind != HomeItemKind.CLOCK &&
                    (p.kind != HomeItemKind.APP || p.packageName !in hiddenSet)
            }
            .sortedWith(compareBy<LauncherHomePlacement> { it.zLayer }.thenBy { it.id })
    }
    var hoverCell by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var edgeFlipDirection by remember { mutableStateOf<Int?>(null) }
    var liveWidgetBounds by remember { mutableStateOf<Map<String, WidgetBounds>>(emptyMap()) }
    var activeResizingGesture by remember { mutableStateOf(false) }
    val activeDraggedPlacement = remember(activeDragId, items) {
        activeDragId?.let { id -> items.firstOrNull { it.id == id } }
    }
    val draggedFollowsGrid = activeDraggedPlacement?.let { p ->
        when (p.freePosition) {
            true -> false
            false -> true
            null -> effectiveSnapToGrid
        }
    } ?: false
    LaunchedEffect(activeDragId, edgeFlipDirection, page) {
        val dir = edgeFlipDirection ?: return@LaunchedEffect
        val dragId = activeDragId ?: return@LaunchedEffect
        delay(550L)
        val targetPage = page + dir
        if (targetPage in 0 until pageCount) {
            onFlipPageWhileDragging(dragId, targetPage)
        }
        edgeFlipDirection = null
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(page, resizingWidgetId) {
                detectTapGestures(
                    onTap = { if (resizingWidgetId != null) onExitResizeWidget() },
                    onLongPress = { onOpenHomeMenu() },
                )
            },
    ) {
        val parentMaxWidth = maxWidth
        val parentMaxHeight = maxHeight
        val parentWidthPx = with(density) { maxWidth.toPx().coerceAtLeast(1f) }
        val parentHeightPx = with(density) { maxHeight.toPx().coerceAtLeast(1f) }
        val cellWidthDp = maxWidth / cols
        val cellHeightDp = maxHeight / rows

        // Grade guia sutil enquanto um ícone/widget que segue a grade está sendo arrastado
        if (activeDragId != null && draggedFollowsGrid) {
            Column(modifier = Modifier.fillMaxSize()) {
                for (r in 0 until rows) {
                    Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
                        for (c in 0 until cols) {
                            val isTarget = hoverCell == (c to r)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .padding(2.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (isTarget) MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
                                        else Color.White.copy(alpha = 0.05f),
                                    )
                                    .border(
                                        width = if (isTarget) 1.5.dp else 1.dp,
                                        color = if (isTarget) MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                                        else Color.White.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(10.dp),
                                    ),
                            )
                        }
                    }
                }
            }
        }

        items.forEach { placement ->
            key(placement.id) {
            val itemFollowsGrid = when (placement.freePosition) {
                true -> false
                false -> true
                null -> effectiveSnapToGrid
            }
            if (placement.kind == HomeItemKind.WIDGET) {
                val isResizing = resizingWidgetId == placement.id
                val baseBounds = WidgetBounds(
                    x = placement.xFraction,
                    y = placement.yFraction,
                    w = placement.widthFraction.coerceIn(0.14f, 1f),
                    h = placement.heightFraction.coerceIn(0.08f, 0.95f),
                )
                val live = liveWidgetBounds[placement.id] ?: baseBounds
                val isDraggingThis = activeDragId == placement.id
                val widgetScale by animateFloatAsState(
                    targetValue = if (isDraggingThis) 1.04f else 1f,
                    animationSpec = tween(120),
                    label = "widget_drag_scale",
                )
                val dragAccent = resolveHexColor(database.appearance.accentColorHex, MaterialTheme.colorScheme.primary)

                val widgetW = maxWidth * live.w
                val widgetH = maxHeight * live.h
                val xPx = (live.x * parentWidthPx).roundToInt()
                val yPx = (live.y * parentHeightPx).roundToInt()

                Box(
                    modifier = Modifier
                        .zIndex(if (isDraggingThis) 1000f else placement.zLayer.toFloat())
                        .offset { IntOffset(xPx, yPx) }
                        .width(widgetW)
                        .height(widgetH)
                        .scale(widgetScale)
                        .then(
                            if (isDraggingThis) {
                                Modifier.border(2.dp, dragAccent, RoundedCornerShape(14.dp))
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
                        isActivelyResizing = isResizing && activeResizingGesture,
                        onDragLift = {
                            if (database.lockDesktop) {
                                onLongPressPlacement(placement)
                                return@AndroidAppWidgetTileVisual false
                            }
                            if (resizingWidgetId != null) onExitResizeWidget()
                            liveWidgetBounds = liveWidgetBounds + (placement.id to baseBounds)
                            onActiveDragChange(placement.id)
                            if (itemFollowsGrid) {
                                val (sx, sy) = LauncherCategoryEngine.snapToHomeGrid(baseBounds.x, baseBounds.y, cols, rows)
                                hoverCell = (sx * cols).roundToInt() to (sy * rows).roundToInt()
                            }
                            true
                        },
                        onDragMove = { dxPx, dyPx ->
                            val cur = liveWidgetBounds[placement.id] ?: baseBounds
                            val nextX = (cur.x + dxPx / parentWidthPx).coerceIn(0f, (1f - cur.w).coerceAtLeast(0f))
                            val nextY = (cur.y + dyPx / parentHeightPx).coerceIn(0f, (1f - cur.h).coerceAtLeast(0f))
                            liveWidgetBounds = liveWidgetBounds + (placement.id to cur.copy(x = nextX, y = nextY))
                            if (itemFollowsGrid) {
                                val (sx, sy) = LauncherCategoryEngine.snapToHomeGrid(nextX, nextY, cols, rows)
                                hoverCell = (sx * cols).roundToInt() to (sy * rows).roundToInt()
                            }
                            edgeFlipDirection = when {
                                nextX < 0.02f && page > 0 -> -1
                                nextX + cur.w > 0.98f && page < pageCount - 1 -> 1
                                else -> null
                            }
                        },
                        onDragDrop = {
                            edgeFlipDirection = null
                            hoverCell = null
                            val rawFinal = liveWidgetBounds[placement.id] ?: baseBounds
                            liveWidgetBounds = liveWidgetBounds - placement.id
                            onActiveDragChange(null)
                            val finalBounds = if (itemFollowsGrid) {
                                val (sx, sy) = LauncherCategoryEngine.snapToHomeGrid(rawFinal.x, rawFinal.y, cols, rows)
                                rawFinal.copy(
                                    x = sx.coerceIn(0f, (1f - rawFinal.w).coerceAtLeast(0f)),
                                    y = sy.coerceIn(0f, (1f - rawFinal.h).coerceAtLeast(0f)),
                                )
                            } else {
                                rawFinal
                            }
                            onUpdatePlacementBounds(placement.id, finalBounds.x, finalBounds.y, finalBounds.w, finalBounds.h)
                        },
                        onDragCancel = {
                            edgeFlipDirection = null
                            hoverCell = null
                            liveWidgetBounds = liveWidgetBounds - placement.id
                            onActiveDragChange(null)
                        },
                        onLongPressMenu = { onLongPressPlacement(placement) },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            } else {
                var dragX by remember(placement.id, placement.xFraction, placement.yFraction) { mutableFloatStateOf(placement.xFraction) }
                var dragY by remember(placement.id, placement.xFraction, placement.yFraction) { mutableFloatStateOf(placement.yFraction) }
                var totalDragPx by remember(placement.id) { mutableFloatStateOf(0f) }
                val isDragging = activeDragId == placement.id
                val scale by animateFloatAsState(
                    targetValue = if (isDragging) 1.12f else 1f,
                    animationSpec = tween(140),
                    label = "drag_scale",
                )
                val effectiveIconSizeDp = (placement.customIconSizeDp ?: database.appearance.homeIconSizeDp).coerceIn(24, 128)
                val tileW = maxOf(cellWidthDp, (effectiveIconSizeDp + 12).dp).coerceAtMost(parentMaxWidth)
                val tileH = maxOf(cellHeightDp, (effectiveIconSizeDp + if (database.showHomeLabels) 26 else 12).dp).coerceAtMost(parentMaxHeight)
                val xPx = (dragX * parentWidthPx).roundToInt()
                val yPx = (dragY * parentHeightPx).roundToInt()
                val dragSlopPx = with(density) { 12.dp.toPx() }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .zIndex(if (isDragging) 1000f else placement.zLayer.toFloat())
                        .offset { IntOffset(xPx, yPx) }
                        .width(tileW)
                        .height(tileH)
                        .scale(scale)
                        .pointerInput(placement.id, placement.kind, placement.packageName, placement.folderId) {
                            detectTapGestures(
                                onTap = {
                                    when (placement.kind) {
                                        HomeItemKind.APP -> appMap[placement.packageName]?.let(onLaunchApp)
                                        HomeItemKind.FOLDER -> database.folders.firstOrNull { it.id == placement.folderId }?.let(onOpenFolder)
                                        else -> Unit
                                    }
                                },
                            )
                        }
                        .pointerInput(placement.id, database.lockDesktop, cols, rows, itemFollowsGrid, page, pageCount) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = {
                                    totalDragPx = 0f
                                    if (database.lockDesktop) {
                                        onLongPressPlacement(placement)
                                    } else {
                                        onActiveDragChange(placement.id)
                                        if (itemFollowsGrid) {
                                            val (sx, sy) = LauncherCategoryEngine.snapToHomeGrid(dragX, dragY, cols, rows)
                                            hoverCell = (sx * cols).roundToInt() to (sy * rows).roundToInt()
                                        }
                                    }
                                },
                                onDrag = { change, dragAmount ->
                                    if (database.lockDesktop) return@detectDragGesturesAfterLongPress
                                    change.consume()
                                    totalDragPx += dragAmount.getDistance()
                                    dragX = (dragX + dragAmount.x / parentWidthPx).coerceIn(0f, 0.94f)
                                    dragY = (dragY + dragAmount.y / parentHeightPx).coerceIn(0f, 0.94f)
                                    if (itemFollowsGrid) {
                                        val (sx, sy) = LauncherCategoryEngine.snapToHomeGrid(dragX, dragY, cols, rows)
                                        hoverCell = (sx * cols).roundToInt() to (sy * rows).roundToInt()
                                    }
                                    edgeFlipDirection = when {
                                        dragX < 0.03f && page > 0 -> -1
                                        dragX > 0.87f && page < pageCount - 1 -> 1
                                        else -> null
                                    }
                                },
                                onDragEnd = {
                                    edgeFlipDirection = null
                                    hoverCell = null
                                    onActiveDragChange(null)
                                    if (!database.lockDesktop) {
                                        if (totalDragPx < dragSlopPx) {
                                            dragX = placement.xFraction
                                            dragY = placement.yFraction
                                            onLongPressPlacement(placement)
                                        } else {
                                            onMovePlacement(placement.id, dragX, dragY, itemFollowsGrid)
                                        }
                                    }
                                },
                                onDragCancel = {
                                    edgeFlipDirection = null
                                    hoverCell = null
                                    dragX = placement.xFraction
                                    dragY = placement.yFraction
                                    onActiveDragChange(null)
                                },
                            )
                        },
                ) {
                    when (placement.kind) {
                        HomeItemKind.APP -> {
                            val app = appMap[placement.packageName]
                            if (app != null) {
                                LauncherIconTileVisual(
                                    packageName = app.packageName,
                                    customIconSpec = database.customIcons[app.packageName],
                                    label = database.customLabels[app.packageName] ?: app.label,
                                    iconSizeDp = effectiveIconSizeDp,
                                    shape = iconShape,
                                    showLabel = database.showHomeLabels,
                                    textColor = resolveHexColor(database.appearance.homeLabelColorHex, Color.White),
                                    labelSizeSp = database.appearance.homeLabelSizeSp,
                                    iconPaddingDp = database.appearance.iconPaddingDp,
                                )
                            }
                        }
                        HomeItemKind.FOLDER -> {
                            val folder = database.folders.firstOrNull { it.id == placement.folderId }
                            if (folder != null) {
                                val fBase = resolveHexColor(database.appearance.folderBgColorHex, MaterialTheme.colorScheme.surfaceContainerHigh)
                                FolderTileVisual(
                                    folder = folder,
                                    iconSizeDp = effectiveIconSizeDp,
                                    iconShape = iconShape,
                                    showLabel = database.showHomeLabels,
                                    bgColor = fBase.copy(alpha = database.appearance.folderBgOpacityPct.coerceIn(0, 100) / 100f),
                                    labelColor = resolveHexColor(database.appearance.folderLabelColorHex, Color.White),
                                    labelSizeSp = database.appearance.homeLabelSizeSp,
                                    iconPaddingDp = database.appearance.iconPaddingDp,
                                )
                            }
                        }
                        else -> Unit
                    }
                }
            }
            }
        }

        // Indicador compacto de modo (Livre/Grade) e camada Z durante o arrasto
        if (activeDraggedPlacement != null) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFF0E1014).copy(alpha = 0.88f),
                border = BorderStroke(1.dp, resolveHexColor(database.appearance.accentColorHex, MaterialTheme.colorScheme.primary).copy(alpha = 0.65f)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .zIndex(1200f)
                    .padding(top = 12.dp),
            ) {
                Text(
                    text = if (draggedFollowsGrid) {
                        appString(R.string.badge_dragging_grid, activeDraggedPlacement.zLayer)
                    } else {
                        appString(R.string.badge_dragging_free, activeDraggedPlacement.zLayer)
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }
        }

        val resizingPlacement = resizingWidgetId?.let { id ->
            items.firstOrNull { it.id == id && it.kind == HomeItemKind.WIDGET }
        }
        if (resizingPlacement != null) {
            val baseBounds = WidgetBounds(
                x = resizingPlacement.xFraction,
                y = resizingPlacement.yFraction,
                w = resizingPlacement.widthFraction.coerceIn(0.14f, 1f),
                h = resizingPlacement.heightFraction.coerceIn(0.08f, 0.95f),
            )
            val live = liveWidgetBounds[resizingPlacement.id] ?: baseBounds
            val hitMarginPx = with(density) { 28.dp.toPx() }
            val minW = 0.14f
            val minH = 0.08f
            val maxH = 0.95f

            // Sobreposição estacionária para redimensionar/mover widget de forma 100% fluida sem oscilação
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(resizingPlacement.id, parentWidthPx, parentHeightPx) {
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
                            val topPx = startBounds.y * parentHeightPx
                            val bottomPx = (startBounds.y + startBounds.h) * parentHeightPx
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
                                // Toque fora sai do modo de redimensionamento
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
                                val dyFrac = (change.position.y - down.position.y) / parentHeightPx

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
                                        val nextH = (startBounds.h + dyFrac).coerceIn(minH, (1f - startBounds.y).coerceAtMost(maxH).coerceAtLeast(minH))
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
                                        val nextH = (startBounds.h + dyFrac).coerceIn(minH, (1f - startBounds.y).coerceAtMost(maxH).coerceAtLeast(minH))
                                        WidgetBounds(nextX, startBounds.y, (rightEdge - nextX).coerceIn(minW, 1f), nextH)
                                    }
                                    WidgetResizeMode.BOTTOM_RIGHT -> {
                                        val nextW = (startBounds.w + dxFrac).coerceIn(minW, (1f - startBounds.x).coerceAtLeast(minW))
                                        val nextH = (startBounds.h + dyFrac).coerceIn(minH, (1f - startBounds.y).coerceAtMost(maxH).coerceAtLeast(minH))
                                        startBounds.copy(w = nextW, h = nextH)
                                    }
                                    WidgetResizeMode.MOVE -> {
                                        val nextX = (startBounds.x + dxFrac).coerceIn(0f, (1f - startBounds.w).coerceAtLeast(0f))
                                        val nextY = (startBounds.y + dyFrac).coerceIn(0f, (1f - startBounds.h).coerceAtLeast(0f))
                                        startBounds.copy(x = nextX, y = nextY)
                                    }
                                    WidgetResizeMode.NONE -> startBounds
                                }
                                liveWidgetBounds = liveWidgetBounds + (resizingPlacement.id to currentBounds)
                            }
                            activeResizingGesture = false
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
                val resizeAccent = resolveHexColor(database.appearance.accentColorHex, MaterialTheme.colorScheme.primary)
                val knobSize = 14.dp
                val knobModifier = Modifier
                    .size(knobSize)
                    .clip(CircleShape)
                    .background(resizeAccent)
                    .border(2.dp, Color.White, CircleShape)
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (live.x * parentWidthPx).roundToInt(),
                                (live.y * parentHeightPx).roundToInt(),
                            )
                        }
                        .width(parentMaxWidth * live.w)
                        .height(parentMaxHeight * live.h)
                        .border(2.dp, resizeAccent, RoundedCornerShape(14.dp)),
                ) {
                    Box(knobModifier.align(Alignment.CenterStart).offset(x = -knobSize / 2))
                    Box(knobModifier.align(Alignment.CenterEnd).offset(x = knobSize / 2))
                    Box(knobModifier.align(Alignment.TopCenter).offset(y = -knobSize / 2))
                    Box(knobModifier.align(Alignment.BottomCenter).offset(y = knobSize / 2))
                    Box(knobModifier.align(Alignment.TopStart).offset(x = -knobSize / 2, y = -knobSize / 2))
                    Box(knobModifier.align(Alignment.TopEnd).offset(x = knobSize / 2, y = -knobSize / 2))
                    Box(knobModifier.align(Alignment.BottomStart).offset(x = -knobSize / 2, y = knobSize / 2))
                    Box(knobModifier.align(Alignment.BottomEnd).offset(x = knobSize / 2, y = knobSize / 2))
                }
            }

            val resizeFollowsGrid = when (resizingPlacement.freePosition) {
                true -> false
                false -> true
                null -> effectiveSnapToGrid
            }
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.94f),
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .zIndex(1200f)
                    .padding(top = 12.dp, start = 12.dp, end = 12.dp),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = appString(R.string.hint_resize_widget),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        TextButton(onClick = onExitResizeWidget) {
                            Text(appString(R.string.btn_done_reorder))
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                            modifier = Modifier.clickable {
                                onTogglePlacementFreePosition(resizingPlacement.id, resizeFollowsGrid)
                            },
                        ) {
                            Text(
                                text = appString(if (resizeFollowsGrid) R.string.mode_follow_grid else R.string.mode_free_place),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            ) {
                                Text(
                                    text = "Z: ${resizingPlacement.zLayer}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 4.dp),
                                )
                                TextButton(
                                    onClick = { onSetPlacementZLayer(resizingPlacement.id, resizingPlacement.zLayer - 1) },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                ) { Text("-") }
                                TextButton(
                                    onClick = { onSetPlacementZLayer(resizingPlacement.id, resizingPlacement.zLayer + 1) },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                ) { Text("+") }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun StructuredHomePage(
    page: Int,
    database: LauncherDatabase,
    homeApps: List<LauncherAppItem>,
    iconShape: Shape,
    onLaunchApp: (LauncherAppItem) -> Unit,
    onLongPressApp: (LauncherAppItem) -> Unit,
    onOpenFolder: (LauncherFolder) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
        if (database.homeLayout == HomeLayoutMode.SMART_ERGONOMIC) {
            Spacer(modifier = Modifier.weight(1f))
        }
        if (page != 0 || (homeApps.isEmpty() && database.folders.isEmpty())) {
            Spacer(modifier = Modifier.weight(1f))
        } else if (database.homeLayout == HomeLayoutMode.MINIMAL_LIST) {
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(items = homeApps, key = { it.packageName }) { app ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.Black.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth().clickable { onLaunchApp(app) },
                    ) {
                        Text(
                            text = database.customLabels[app.packageName] ?: app.label,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        )
                    }
                }
            }
        } else {
            val homeLblColor = resolveHexColor(database.appearance.homeLabelColorHex, Color.White)
            val fBase = resolveHexColor(database.appearance.folderBgColorHex, MaterialTheme.colorScheme.surfaceContainerHigh)
            val fBg = fBase.copy(alpha = database.appearance.folderBgOpacityPct.coerceIn(0, 100) / 100f)
            val fLblColor = resolveHexColor(database.appearance.folderLabelColorHex, Color.White)
            LazyVerticalGrid(
                columns = GridCells.Fixed(database.homeGridColumns.coerceIn(2, 7)),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = if (database.homeLayout == HomeLayoutMode.SMART_ERGONOMIC) Modifier.fillMaxWidth() else Modifier.weight(1f).fillMaxWidth(),
            ) {
                items(items = database.folders, key = { "folder_${it.id}" }) { folder ->
                    FolderTile(
                        folder = folder,
                        iconSizeDp = database.appearance.homeIconSizeDp,
                        iconShape = iconShape,
                        showLabel = database.showHomeLabels,
                        bgColor = fBg,
                        labelColor = fLblColor,
                        labelSizeSp = database.appearance.homeLabelSizeSp,
                        iconPaddingDp = database.appearance.iconPaddingDp,
                        onClick = { onOpenFolder(folder) },
                        onLongClick = {},
                    )
                }
                items(items = homeApps, key = { "home_${it.packageName}" }) { app ->
                    LauncherIconTile(
                        packageName = app.packageName,
                        customIconSpec = database.customIcons[app.packageName],
                        label = database.customLabels[app.packageName] ?: app.label,
                        iconSizeDp = database.appearance.homeIconSizeDp,
                        shape = iconShape,
                        showLabel = database.showHomeLabels,
                        onClick = { onLaunchApp(app) },
                        onLongClick = { onLongPressApp(app) },
                        textColor = homeLblColor,
                        labelSizeSp = database.appearance.homeLabelSizeSp,
                        iconPaddingDp = database.appearance.iconPaddingDp,
                    )
                }
            }
        }
    }
}

internal data class WidgetBounds(
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
)

internal enum class WidgetResizeMode {
    NONE,
    LEFT,
    RIGHT,
    TOP,
    BOTTOM,
    TOP_LEFT,
    TOP_RIGHT,
    BOTTOM_LEFT,
    BOTTOM_RIGHT,
    MOVE,
}

/**
 * Contêiner nativo para widgets Android que usa coordenadas globais (`rawX`/`rawY`) para
 * arrastar widgets de forma fluida sem oscilação, preservando cliques e abrindo menu no toque longo.
 */
internal class InteractiveWidgetContainer(
    context: Context,
    var onDragLift: () -> Boolean,
    var onDragMove: (Float, Float) -> Unit,
    var onDragDrop: () -> Unit,
    var onDragCancel: () -> Unit,
    var onLongPressMenu: () -> Unit,
) : FrameLayout(context) {
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private val dragSlop = touchSlop * 1.4f
    private val longPressTimeout = minOf(ViewConfiguration.getLongPressTimeout().toLong(), 360L)
    private val handler = Handler(Looper.getMainLooper())
    private var downRawX = 0f
    private var downRawY = 0f
    private var lastRawX = 0f
    private var lastRawY = 0f
    private var downTime = 0L
    private var isLifted = false
    private var hasDragged = false
    private var childClaimedDown = false
    private var yieldedToParent = false
    var widgetHostView: AppWidgetHostView? = null

    private val longPressRunnable = Runnable {
        val lifted = onDragLift()
        if (!lifted) return@Runnable
        isLifted = true
        hasDragged = false
        performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        parent?.requestDisallowInterceptTouchEvent(true)
        if (childClaimedDown) {
            val cancelEvent = MotionEvent.obtain(
                downTime,
                System.currentTimeMillis(),
                MotionEvent.ACTION_CANCEL,
                0f,
                0f,
                0,
            )
            super.dispatchTouchEvent(cancelEvent)
            cancelEvent.recycle()
        }
    }

    private fun finishGesture(cancelled: Boolean) {
        handler.removeCallbacks(longPressRunnable)
        val wasLifted = isLifted
        val didDrag = hasDragged
        isLifted = false
        hasDragged = false
        childClaimedDown = false
        yieldedToParent = false
        if (wasLifted) {
            parent?.requestDisallowInterceptTouchEvent(false)
            when {
                cancelled -> onDragCancel()
                didDrag -> onDragDrop()
                else -> {
                    onDragCancel()
                    onLongPressMenu()
                }
            }
        }
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downRawX = ev.rawX
                downRawY = ev.rawY
                lastRawX = ev.rawX
                lastRawY = ev.rawY
                downTime = ev.downTime
                isLifted = false
                hasDragged = false
                yieldedToParent = false
                handler.removeCallbacks(longPressRunnable)
                handler.postDelayed(longPressRunnable, longPressTimeout)
                childClaimedDown = super.dispatchTouchEvent(ev)
                // Sempre retorna true no DOWN para garantir entrega de MOVE/UP e capturar toque longo mesmo em widgets estáticos
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (isLifted) {
                    val dx = ev.rawX - lastRawX
                    val dy = ev.rawY - lastRawY
                    lastRawX = ev.rawX
                    lastRawY = ev.rawY
                    if (!hasDragged && hypot((ev.rawX - downRawX).toDouble(), (ev.rawY - downRawY).toDouble()) > dragSlop) {
                        hasDragged = true
                    }
                    if (hasDragged) {
                        onDragMove(dx, dy)
                    }
                    return true
                }
                if (yieldedToParent) return false
                if (hypot((ev.rawX - downRawX).toDouble(), (ev.rawY - downRawY).toDouble()) > touchSlop * 1.5f) {
                    handler.removeCallbacks(longPressRunnable)
                    return if (childClaimedDown) {
                        super.dispatchTouchEvent(ev)
                    } else {
                        yieldedToParent = true
                        false
                    }
                }
                return if (childClaimedDown) super.dispatchTouchEvent(ev) else true
            }
            MotionEvent.ACTION_UP -> {
                handler.removeCallbacks(longPressRunnable)
                if (isLifted) {
                    finishGesture(cancelled = false)
                    performClick()
                    return true
                }
                val handled = if (childClaimedDown) super.dispatchTouchEvent(ev) else false
                childClaimedDown = false
                yieldedToParent = false
                return handled
            }
            MotionEvent.ACTION_CANCEL -> {
                handler.removeCallbacks(longPressRunnable)
                if (isLifted) {
                    finishGesture(cancelled = true)
                    return true
                }
                val handled = if (childClaimedDown) super.dispatchTouchEvent(ev) else false
                childClaimedDown = false
                yieldedToParent = false
                return handled
            }
        }
        return super.dispatchTouchEvent(ev)
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    override fun onDetachedFromWindow() {
        handler.removeCallbacks(longPressRunnable)
        super.onDetachedFromWindow()
    }
}

@Composable
internal fun AndroidAppWidgetTileVisual(
    appWidgetId: Int,
    appWidgetHost: AppWidgetHost,
    appWidgetManager: AppWidgetManager,
    widthDp: Int,
    heightDp: Int,
    isActivelyResizing: Boolean,
    onDragLift: () -> Boolean,
    onDragMove: (Float, Float) -> Unit,
    onDragDrop: () -> Unit,
    onDragCancel: () -> Unit,
    onLongPressMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val info = remember(appWidgetId) { runCatching { appWidgetManager.getAppWidgetInfo(appWidgetId) }.getOrNull() }
    Box(modifier = modifier) {
        if (info != null) {
            AndroidView(
                factory = { ctx ->
                    InteractiveWidgetContainer(
                        context = ctx,
                        onDragLift = onDragLift,
                        onDragMove = onDragMove,
                        onDragDrop = onDragDrop,
                        onDragCancel = onDragCancel,
                        onLongPressMenu = onLongPressMenu,
                    ).apply {
                        val hostView = runCatching {
                            appWidgetHost.createView(context, appWidgetId, info).apply {
                                setAppWidget(appWidgetId, info)
                            }
                        }.getOrNull()
                        if (hostView != null) {
                            widgetHostView = hostView
                            addView(
                                hostView,
                                FrameLayout.LayoutParams(
                                    FrameLayout.LayoutParams.MATCH_PARENT,
                                    FrameLayout.LayoutParams.MATCH_PARENT,
                                ),
                            )
                        } else {
                            addView(
                                android.widget.TextView(ctx).apply {
                                    text = "Widget"
                                    setTextColor(android.graphics.Color.WHITE)
                                },
                            )
                        }
                    }
                },
                update = { container ->
                    container.onDragLift = onDragLift
                    container.onDragMove = onDragMove
                    container.onDragDrop = onDragDrop
                    container.onDragCancel = onDragCancel
                    container.onLongPressMenu = onLongPressMenu
                    val hostView = container.widgetHostView ?: return@AndroidView
                    val lastSize = hostView.tag as? Pair<*, *>
                    val lastW = (lastSize?.first as? Int) ?: -1
                    val lastH = (lastSize?.second as? Int) ?: -1
                    val deltaW = abs(widthDp - lastW)
                    val deltaH = abs(heightDp - lastH)
                    val shouldUpdate = when {
                        lastW < 0 || lastH < 0 -> true
                        isActivelyResizing -> deltaW >= 24 || deltaH >= 24
                        else -> deltaW >= 1 || deltaH >= 1
                    }
                    if (shouldUpdate) {
                        hostView.tag = widthDp to heightDp
                        runCatching {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                hostView.updateAppWidgetSize(
                                    Bundle.EMPTY,
                                    listOf(SizeF(widthDp.toFloat(), heightDp.toFloat())),
                                )
                            } else {
                                @Suppress("DEPRECATION")
                                hostView.updateAppWidgetSize(Bundle.EMPTY, widthDp, heightDp, widthDp, heightDp)
                            }
                        }
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.Black.copy(alpha = 0.55f),
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(appWidgetId) {
                        var totalDist = 0f
                        detectDragGesturesAfterLongPress(
                            onDragStart = {
                                totalDist = 0f
                                onDragLift()
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                totalDist += dragAmount.getDistance()
                                onDragMove(dragAmount.x, dragAmount.y)
                            },
                            onDragEnd = {
                                if (totalDist < 12f) {
                                    onDragCancel()
                                    onLongPressMenu()
                                } else {
                                    onDragDrop()
                                }
                            },
                            onDragCancel = { onDragCancel() },
                        )
                    },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(appString(R.string.widget_unavailable), color = Color.White, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
internal fun FolderTileVisual(
    folder: LauncherFolder,
    iconSizeDp: Int,
    iconShape: Shape,
    showLabel: Boolean,
    bgColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.82f),
    labelColor: Color = Color.White,
    labelSizeSp: Int = 12,
    iconPaddingDp: Int = 4,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(vertical = iconPaddingDp.coerceIn(0, 16).dp),
    ) {
        Surface(
            shape = iconShape,
            color = bgColor,
            contentColor = resolveAutoContentColor(bgColor),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
            modifier = Modifier.size(iconSizeDp.dp),
        ) {
            val previewPkgs = folder.packageNames.take(4)
            if (previewPkgs.isEmpty()) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
            } else {
                Column(
                    verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxSize().padding(6.dp),
                ) {
                    for (r in 0..1) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally),
                            modifier = Modifier.fillMaxWidth().weight(1f),
                        ) {
                            for (c in 0..1) {
                                val pkg = previewPkgs.getOrNull(r * 2 + c)
                                if (pkg != null) {
                                    KrillionAppIcon(
                                        packageName = pkg,
                                        contentDescription = null,
                                        modifier = Modifier.weight(1f).fillMaxSize().clip(RoundedCornerShape(4.dp)),
                                    )
                                } else {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
        if (showLabel) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = folder.name,
                style = MaterialTheme.typography.labelSmall,
                fontSize = labelSizeSp.coerceIn(8, 20).sp,
                color = labelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun FolderTile(
    folder: LauncherFolder,
    iconSizeDp: Int,
    iconShape: Shape,
    showLabel: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    bgColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.82f),
    labelColor: Color = Color.White,
    labelSizeSp: Int = 12,
    iconPaddingDp: Int = 4,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        FolderTileVisual(folder, iconSizeDp, iconShape, showLabel, bgColor, labelColor, labelSizeSp, iconPaddingDp)
    }
}

@Composable
internal fun LauncherIconTileVisual(
    packageName: String,
    label: String,
    iconSizeDp: Int,
    shape: Shape,
    showLabel: Boolean,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
    labelSizeSp: Int = 12,
    iconPaddingDp: Int = 4,
    customIconSpec: String? = null,
) {
    val badgeCounts by KrillionNotificationBadgeService.badgeCounts.collectAsStateWithLifecycle()
    val badgeCount = badgeCounts[packageName] ?: 0
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(vertical = iconPaddingDp.coerceIn(0, 16).dp, horizontal = 2.dp),
    ) {
        Box {
            LauncherCustomAppIcon(
                packageName = packageName,
                customIconSpec = customIconSpec,
                contentDescription = label,
                modifier = Modifier.size(iconSizeDp.dp).clip(shape),
            )
            if (badgeCount > 0) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.background),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 3.dp, y = (-3).dp),
                ) {
                    Text(
                        text = if (badgeCount > 99) "99" else badgeCount.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            lineHeight = 10.sp,
                            textAlign = TextAlign.Center,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                    )
                }
            }
        }
        if (showLabel) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontSize = labelSizeSp.coerceIn(8, 20).sp,
                color = textColor,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun LauncherIconTile(
    packageName: String,
    label: String,
    iconSizeDp: Int,
    shape: Shape,
    showLabel: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
    labelSizeSp: Int = 12,
    iconPaddingDp: Int = 4,
    customIconSpec: String? = null,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        LauncherIconTileVisual(packageName, label, iconSizeDp, shape, showLabel, textColor, labelSizeSp, iconPaddingDp, customIconSpec)
    }
}

internal fun resolveIconShape(mode: IconShapeMode): Shape = when (mode) {
    IconShapeMode.CIRCLE -> CircleShape
    IconShapeMode.SQUIRCLE -> RoundedCornerShape(32)
    IconShapeMode.ROUNDED_SQUARE -> RoundedCornerShape(20)
    IconShapeMode.TEARDROP -> RoundedCornerShape(
        topStartPercent = 50,
        topEndPercent = 50,
        bottomStartPercent = 50,
        bottomEndPercent = 12,
    )
}
