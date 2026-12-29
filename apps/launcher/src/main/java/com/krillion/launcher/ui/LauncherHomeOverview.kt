package com.krillion.launcher.ui

import android.appwidget.AppWidgetManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DragHandle
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Waves
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.krillion.core.designsystem.R as DesignR
import com.krillion.core.designsystem.components.KrillionAppIcon
import com.krillion.core.designsystem.locale.appString
import com.krillion.launcher.R
import com.krillion.launcher.model.HomeItemKind
import com.krillion.launcher.model.HomeLayoutMode
import com.krillion.launcher.model.LauncherAppItem
import com.krillion.launcher.model.LauncherDatabase
import com.krillion.launcher.model.LauncherFolder
import com.krillion.launcher.model.LauncherHomePlacement
import com.krillion.launcher.model.WidgetFeedBgMode
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Visão geral em tela cheia das telas iniciais sobre o wallpaper real:
 * permite visualizar os apps em cada tela, trocar telas de lugar, adicionar/remover telas,
 * editar a grade com ajuste automático ao vivo e abrir configurações de layout.
 */
@Composable
internal fun LauncherHomeOverview(
    database: LauncherDatabase,
    appMap: Map<String, LauncherAppItem>,
    hiddenSet: Set<String>,
    iconShape: Shape,
    appWidgetManager: AppWidgetManager,
    initialPage: Int,
    onSelectPage: (Int) -> Unit,
    onSwapPages: (Int, Int) -> Boolean,
    onAddPage: () -> Int?,
    onRemovePage: (Int) -> Boolean,
    onResizeGrid: (Int, Int) -> Unit,
    onToggleLock: () -> Unit,
    onOpenLayoutSettings: () -> Unit,
    onOpenWidgets: (Int) -> Unit,
    onOpenDockEditor: () -> Unit,
    onToggleWidgetFeed: (Int) -> Unit = {},
    onOpenWidgetFeedSettings: (Int) -> Unit = {},
    onDismiss: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    modifier: Modifier = Modifier,
) {
    val pageCount = database.pageCount.coerceIn(1, 8)
    val canAddMore = pageCount < 8
    val totalCards = if (canAddMore) pageCount + 1 else pageCount
    val safeInitialPage = initialPage.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
    val pagerState = rememberPagerState(initialPage = safeInitialPage, pageCount = { totalCards })
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    var showGridEditor by remember { mutableStateOf(false) }

    val effectiveAccent = resolveHexColor(database.appearance.accentColorHex, MaterialTheme.colorScheme.primary)
    val homeLabelColor = resolveHexColor(database.appearance.homeLabelColorHex, Color.White)
    val pageIndicatorColor = resolveHexColor(database.appearance.pageIndicatorColorHex, Color.White)
    val folderBaseBg = resolveHexColor(database.appearance.folderBgColorHex, MaterialTheme.colorScheme.surfaceContainerHigh)
    val folderBgColor = folderBaseBg.copy(alpha = database.appearance.folderBgOpacityPct.coerceIn(0, 100) / 100f)

    LaunchedEffect(pageCount, totalCards) {
        val maxIdx = (totalCards - 1).coerceAtLeast(0)
        if (pagerState.currentPage > maxIdx) {
            pagerState.scrollToPage(maxIdx)
        }
    }

    BackHandler(enabled = showGridEditor) {
        showGridEditor = false
    }

    val focusedPageForAction = pagerState.currentPage.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
    val isOnAddCard = canAddMore && pagerState.currentPage == pageCount

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.56f),
                        Color.Black.copy(alpha = 0.30f),
                        Color.Black.copy(alpha = 0.42f),
                    ),
                ),
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding)
                .padding(top = 12.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Cabeçalho superior
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = appString(R.string.overview_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                    )
                    Text(
                        text = if (isOnAddCard) {
                            appString(R.string.overview_add_screen)
                        } else {
                            appString(R.string.overview_page_indicator, pagerState.currentPage + 1, pageCount)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.80f),
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.38f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                ) {
                    IconButton(onClick = onToggleLock, modifier = Modifier.size(40.dp)) {
                        Icon(
                            imageVector = if (database.lockDesktop) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                            contentDescription = appString(if (database.lockDesktop) R.string.btn_unlock_layout else R.string.btn_lock_layout),
                            tint = if (database.lockDesktop) effectiveAccent else Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = effectiveAccent,
                    modifier = Modifier.clickable(onClick = onDismiss),
                ) {
                    Text(
                        text = appString(R.string.btn_done_reorder),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = resolveAutoContentColor(effectiveAccent),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                    )
                }
            }

            // Carrossel horizontal de miniaturas das telas sobre o wallpaper
            HorizontalPager(
                state = pagerState,
                contentPadding = PaddingValues(horizontal = 42.dp),
                pageSpacing = 14.dp,
                beyondViewportPageCount = 2,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
            ) { cardIndex ->
                val rawOffset = (pagerState.currentPage - cardIndex) + pagerState.currentPageOffsetFraction
                val absOffset = abs(rawOffset).coerceIn(0f, 1f)
                val cardScale = lerp(1f, 0.93f, absOffset)
                val cardAlpha = lerp(1f, 0.72f, absOffset)

                if (cardIndex < pageCount) {
                    val isFocused = cardIndex == pagerState.currentPage
                    val dragSwapThresholdPx = with(density) { 64.dp.toPx() }
                    var headerDragAccum by remember(cardIndex) { mutableFloatStateOf(0f) }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = cardScale
                                scaleY = cardScale
                                alpha = cardAlpha
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        // Barra de controle acima da miniatura: mover esquerda/direita e remover
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color.Black.copy(alpha = 0.48f),
                            border = BorderStroke(
                                1.dp,
                                if (isFocused) effectiveAccent.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.22f),
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .pointerInput(cardIndex, pageCount, database.lockDesktop) {
                                    detectHorizontalDragGestures(
                                        onDragStart = { headerDragAccum = 0f },
                                        onHorizontalDrag = { _, dragAmount ->
                                            if (!database.lockDesktop) {
                                                headerDragAccum += dragAmount
                                            }
                                        },
                                        onDragEnd = {
                                            if (!database.lockDesktop) {
                                                when {
                                                    headerDragAccum < -dragSwapThresholdPx && cardIndex > 0 -> {
                                                        if (onSwapPages(cardIndex, cardIndex - 1)) {
                                                            scope.launch { pagerState.animateScrollToPage(cardIndex - 1) }
                                                        }
                                                    }
                                                    headerDragAccum > dragSwapThresholdPx && cardIndex < pageCount - 1 -> {
                                                        if (onSwapPages(cardIndex, cardIndex + 1)) {
                                                            scope.launch { pagerState.animateScrollToPage(cardIndex + 1) }
                                                        }
                                                    }
                                                }
                                            }
                                            headerDragAccum = 0f
                                        },
                                        onDragCancel = { headerDragAccum = 0f },
                                    )
                                },
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(if (isFocused) effectiveAccent else Color.White.copy(alpha = 0.18f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "${cardIndex + 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isFocused) resolveAutoContentColor(effectiveAccent) else Color.White,
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Outlined.DragHandle,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.65f),
                                    modifier = Modifier
                                        .padding(start = 4.dp)
                                        .size(16.dp),
                                )
                                val cardFeedCfg = database.widgetFeedPages[cardIndex]
                                val isCardFeed = cardFeedCfg?.enabled == true
                                IconButton(
                                    onClick = { onToggleWidgetFeed(cardIndex) },
                                    modifier = Modifier.size(34.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Widgets,
                                        contentDescription = appString(R.string.overview_toggle_widget_feed),
                                        tint = if (isCardFeed) effectiveAccent else Color.White.copy(alpha = 0.7f),
                                        modifier = Modifier.size(17.dp),
                                    )
                                }
                                if (isCardFeed) {
                                    IconButton(
                                        onClick = { onOpenWidgetFeedSettings(cardIndex) },
                                        modifier = Modifier.size(34.dp),
                                    ) {
                                        Icon(
                                            imageVector = if (cardFeedCfg.bgMode == WidgetFeedBgMode.SHRIMP_SEA) {
                                                Icons.Outlined.Waves
                                            } else {
                                                Icons.Outlined.Palette
                                            },
                                            contentDescription = appString(R.string.widget_feed_btn_bg),
                                            tint = effectiveAccent,
                                            modifier = Modifier.size(17.dp),
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.weight(1f))
                                IconButton(
                                    onClick = {
                                        if (onSwapPages(cardIndex, cardIndex - 1)) {
                                            scope.launch { pagerState.animateScrollToPage(cardIndex - 1) }
                                        }
                                    },
                                    enabled = cardIndex > 0,
                                    modifier = Modifier.size(34.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                        contentDescription = appString(R.string.overview_move_left),
                                        tint = if (cardIndex > 0) Color.White else Color.White.copy(alpha = 0.3f),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (onSwapPages(cardIndex, cardIndex + 1)) {
                                            scope.launch { pagerState.animateScrollToPage(cardIndex + 1) }
                                        }
                                    },
                                    enabled = cardIndex < pageCount - 1,
                                    modifier = Modifier.size(34.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                        contentDescription = appString(R.string.overview_move_right),
                                        tint = if (cardIndex < pageCount - 1) Color.White else Color.White.copy(alpha = 0.3f),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                if (pageCount > 1) {
                                    IconButton(
                                        onClick = {
                                            if (onRemovePage(cardIndex)) {
                                                val target = (cardIndex - 1).coerceAtLeast(0)
                                                scope.launch { pagerState.animateScrollToPage(target) }
                                            }
                                        },
                                        modifier = Modifier.size(34.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = appString(R.string.overview_delete_screen),
                                            tint = Color(0xFFFF8A80),
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Miniatura real da tela sobre o wallpaper transparente
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = Color.Black.copy(alpha = 0.16f),
                            border = BorderStroke(
                                width = if (isFocused) 2.dp else 1.dp,
                                color = if (isFocused) effectiveAccent else Color.White.copy(alpha = 0.28f),
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .clickable { onSelectPage(cardIndex) },
                        ) {
                            OverviewPageMiniPreview(
                                pageIndex = cardIndex,
                                database = database,
                                appMap = appMap,
                                hiddenSet = hiddenSet,
                                iconShape = iconShape,
                                appWidgetManager = appWidgetManager,
                                showGridGuides = showGridEditor,
                                accentColor = effectiveAccent,
                                labelColor = homeLabelColor,
                                folderBgColor = folderBgColor,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(8.dp),
                            )
                        }
                    }
                } else {
                    // Card "+ Adicionar tela"
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = cardScale
                                scaleY = cardScale
                                alpha = cardAlpha
                            },
                    ) {
                        Spacer(modifier = Modifier.height(46.dp))
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = Color.Black.copy(alpha = 0.26f),
                            border = BorderStroke(1.5.dp, effectiveAccent.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .clickable {
                                    val newPage = onAddPage()
                                    if (newPage != null) {
                                        scope.launch { pagerState.animateScrollToPage(newPage) }
                                    }
                                },
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(60.dp)
                                        .clip(CircleShape)
                                        .background(effectiveAccent.copy(alpha = 0.22f))
                                        .border(1.5.dp, effectiveAccent, CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Add,
                                        contentDescription = appString(R.string.overview_add_screen),
                                        tint = Color.White,
                                        modifier = Modifier.size(32.dp),
                                    )
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = appString(R.string.overview_add_screen),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.White,
                                )
                            }
                        }
                    }
                }
            }

            // Indicador de páginas
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(pageCount) { idx ->
                    val active = idx == pagerState.currentPage
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .size(if (active) 8.dp else 6.dp)
                            .clip(CircleShape)
                            .background(if (active) effectiveAccent else pageIndicatorColor.copy(alpha = 0.45f))
                            .clickable { scope.launch { pagerState.animateScrollToPage(idx) } },
                    )
                }
                if (canAddMore) {
                    val active = pagerState.currentPage == pageCount
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = appString(R.string.overview_add_screen),
                        tint = if (active) effectiveAccent else pageIndicatorColor.copy(alpha = 0.65f),
                        modifier = Modifier
                            .padding(start = 4.dp)
                            .size(if (active) 13.dp else 11.dp)
                            .clickable { scope.launch { pagerState.animateScrollToPage(pageCount) } },
                    )
                }
            }

            // Painel inline "Editar grade" com ajuste automático ao vivo nas miniaturas acima
            AnimatedVisibility(
                visible = showGridEditor,
                enter = fadeIn(tween(180)) + expandVertically(tween(200)),
                exit = fadeOut(tween(140)) + shrinkVertically(tween(180)),
            ) {
                OverviewGridEditorPanel(
                    cols = database.homeGridColumns.coerceIn(3, 7),
                    rows = database.homeGridRows.coerceIn(4, 9),
                    accentColor = effectiveAccent,
                    onResizeGrid = onResizeGrid,
                    onClose = { showGridEditor = false },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                )
            }

            // Barra inferior de ações
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color(0xFF0E0F12).copy(alpha = 0.84f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OverviewDockAction(
                        icon = Icons.Outlined.Settings,
                        label = appString(R.string.overview_btn_layout_settings),
                        active = false,
                        accentColor = effectiveAccent,
                        onClick = onOpenLayoutSettings,
                        modifier = Modifier.weight(1f),
                    )
                    OverviewDockAction(
                        icon = Icons.Outlined.GridView,
                        label = appString(R.string.overview_btn_edit_grid),
                        active = showGridEditor,
                        accentColor = effectiveAccent,
                        onClick = { showGridEditor = !showGridEditor },
                        modifier = Modifier.weight(1f),
                    )
                    OverviewDockAction(
                        icon = Icons.Outlined.Widgets,
                        label = appString(R.string.overview_btn_widgets),
                        active = false,
                        accentColor = effectiveAccent,
                        onClick = { onOpenWidgets(focusedPageForAction) },
                        modifier = Modifier.weight(1f),
                    )
                    OverviewDockAction(
                        icon = Icons.Outlined.Tune,
                        label = appString(R.string.overview_btn_dock),
                        active = false,
                        accentColor = effectiveAccent,
                        onClick = onOpenDockEditor,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun OverviewPageMiniPreview(
    pageIndex: Int,
    database: LauncherDatabase,
    appMap: Map<String, LauncherAppItem>,
    hiddenSet: Set<String>,
    iconShape: Shape,
    appWidgetManager: AppWidgetManager,
    showGridGuides: Boolean,
    accentColor: Color,
    labelColor: Color,
    folderBgColor: Color,
    modifier: Modifier = Modifier,
) {
    val ctx = LocalContext.current
    val cols = database.homeGridColumns.coerceIn(2, 10)
    val rows = database.homeGridRows.coerceIn(3, 12)
    val isFreeformOrGrid = database.homeLayout == HomeLayoutMode.FREEFORM_MILLIMETRIC || database.homeLayout == HomeLayoutMode.GRID

    val pagePlacements = remember(database.freeformPlacements, pageIndex, hiddenSet) {
        database.freeformPlacements
            .filter { p ->
                p.page == pageIndex &&
                    p.kind != HomeItemKind.CLOCK &&
                    (p.kind != HomeItemKind.APP || p.packageName !in hiddenSet)
            }
            .sortedWith(compareBy<LauncherHomePlacement> { it.zLayer }.thenBy { it.id })
    }
    val structuredApps = remember(database.homePackages, appMap, hiddenSet) {
        database.homePackages.mapNotNull { appMap[it] }.filterNot { it.packageName in hiddenSet }
    }

    val pageFeedCfg = database.widgetFeedPages[pageIndex]
    val isWidgetFeed = pageFeedCfg?.enabled == true
    val feedBackdropModifier = when {
        !isWidgetFeed -> Modifier
        pageFeedCfg.bgMode == WidgetFeedBgMode.SHRIMP_SEA -> Modifier.background(
            Brush.verticalGradient(
                colors = listOf(Color(0xFF0A1933), Color(0xFF0B2C54), Color(0xFF030E22)),
            ),
        )
        pageFeedCfg.bgMode == WidgetFeedBgMode.CUSTOM_COLOR -> Modifier.background(
            resolveHexColor(pageFeedCfg.customBgColorHex, Color(0xFF0B1018)),
        )
        else -> Modifier
    }

    BoxWithConstraints(modifier = modifier.clip(RoundedCornerShape(14.dp)).then(feedBackdropModifier)) {
        val wDp = maxWidth
        val hDp = maxHeight
        val density = LocalDensity.current
        val wPx = with(density) { wDp.toPx().coerceAtLeast(1f) }
        val hPx = with(density) { hDp.toPx().coerceAtLeast(1f) }

        if (isWidgetFeed) {
            val feedWidgets = pagePlacements.filter { it.kind == HomeItemKind.WIDGET }
            val mult = pageFeedCfg.canvasHeightMultiplier.coerceIn(1.5f, 5.0f)
            if (feedWidgets.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = appString(R.string.overview_widget_feed_badge),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                }
            } else {
                feedWidgets.forEach { placement ->
                    key(placement.id) {
                        val widgetLabel = remember(placement.appWidgetId) {
                            runCatching {
                                appWidgetManager.getAppWidgetInfo(placement.appWidgetId)?.loadLabel(ctx.packageManager)
                            }.getOrNull().orEmpty().ifBlank { "Widget" }
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color.Black.copy(alpha = 0.48f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                            modifier = Modifier
                                .offset {
                                    IntOffset(
                                        (placement.xFraction * wPx).roundToInt(),
                                        ((placement.yFraction / mult) * hPx).roundToInt(),
                                    )
                                }
                                .width(wDp * placement.widthFraction.coerceIn(0.14f, 1f))
                                .height(hDp * (placement.heightFraction / mult).coerceIn(0.06f, 0.9f)),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(4.dp)) {
                                Text(
                                    text = widgetLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 8.sp,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color.Black.copy(alpha = 0.55f),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 6.dp),
            ) {
                Text(
                    text = appString(R.string.overview_widget_feed_badge),
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 9.sp,
                    color = accentColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
            return@BoxWithConstraints
        }

        if (showGridGuides) {
            Column(modifier = Modifier.fillMaxSize()) {
                for (r in 0 until rows) {
                    Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
                        for (c in 0 until cols) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .padding(1.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .border(
                                        width = 0.6.dp,
                                        color = accentColor.copy(alpha = 0.35f),
                                        shape = RoundedCornerShape(4.dp),
                                    ),
                            )
                        }
                    }
                }
            }
        }

        if (isFreeformOrGrid) {
            if (pagePlacements.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = appString(R.string.overview_empty_screen),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.65f),
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                val cellW = wDp / cols
                val cellH = hDp / rows
                val iconScale = if (database.showHomeLabels) 0.50f else 0.60f
                val miniIconDp = (minOf(cellW.value, cellH.value) * iconScale).coerceIn(16f, 36f).dp

                pagePlacements.forEach { placement ->
                    key(placement.id) {
                    when (placement.kind) {
                        HomeItemKind.WIDGET -> {
                            val widgetLabel = remember(placement.appWidgetId) {
                                runCatching {
                                    appWidgetManager.getAppWidgetInfo(placement.appWidgetId)?.loadLabel(ctx.packageManager)
                                }.getOrNull().orEmpty().ifBlank { "Widget" }
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color.Black.copy(alpha = 0.42f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                                modifier = Modifier
                                    .offset {
                                        IntOffset(
                                            (placement.xFraction * wPx).roundToInt(),
                                            (placement.yFraction * hPx).roundToInt(),
                                        )
                                    }
                                    .width(wDp * placement.widthFraction.coerceIn(0.14f, 1f))
                                    .height(hDp * placement.heightFraction.coerceIn(0.08f, 0.95f)),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Widgets,
                                        contentDescription = null,
                                        tint = accentColor,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = widgetLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                        HomeItemKind.APP -> {
                            val app = appMap[placement.packageName]
                            if (app != null) {
                                val ratio = (placement.customIconSizeDp ?: database.appearance.homeIconSizeDp).toFloat() /
                                    database.appearance.homeIconSizeDp.coerceAtLeast(1).toFloat()
                                val scaledIcon = (miniIconDp.value * ratio).coerceIn(12f, 54f).dp
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier
                                        .offset {
                                            IntOffset(
                                                (placement.xFraction * wPx).roundToInt(),
                                                (placement.yFraction * hPx).roundToInt(),
                                            )
                                        }
                                        .width(maxOf(cellW, scaledIcon + 4.dp))
                                        .height(maxOf(cellH, scaledIcon + 10.dp))
                                        .padding(1.dp),
                                ) {
                                    KrillionAppIcon(
                                        packageName = app.packageName,
                                        contentDescription = app.label,
                                        modifier = Modifier
                                            .size(scaledIcon)
                                            .clip(iconShape),
                                    )
                                    if (database.showHomeLabels) {
                                        Text(
                                            text = database.customLabels[app.packageName] ?: app.label,
                                            fontSize = 8.sp,
                                            lineHeight = 9.sp,
                                            color = labelColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(top = 1.dp),
                                        )
                                    }
                                }
                            }
                        }
                        HomeItemKind.FOLDER -> {
                            val folder = database.folders.firstOrNull { it.id == placement.folderId }
                            if (folder != null) {
                                MiniFolderPreview(
                                    folder = folder,
                                    iconShape = iconShape,
                                    folderBgColor = folderBgColor,
                                    labelColor = labelColor,
                                    showLabel = database.showHomeLabels,
                                    iconSizeDp = miniIconDp.value,
                                    modifier = Modifier
                                        .offset {
                                            IntOffset(
                                                (placement.xFraction * wPx).roundToInt(),
                                                (placement.yFraction * hPx).roundToInt(),
                                            )
                                        }
                                        .width(cellW)
                                        .height(cellH)
                                        .padding(1.dp),
                                )
                            }
                        }
                        HomeItemKind.CLOCK -> Unit
                    }
                    }
                }
            }
        } else {
            // Prévia simplificada para modos estruturados (SMART_ERGONOMIC / MINIMAL_LIST)
            if (pageIndex != 0 || structuredApps.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = appString(R.string.overview_empty_screen),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.65f),
                    )
                }
            } else if (database.homeLayout == HomeLayoutMode.MINIMAL_LIST) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    structuredApps.take(8).forEach { app ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color.Black.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = database.customLabels[app.packageName] ?: app.label,
                                fontSize = 9.sp,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            } else {
                val miniCols = database.homeGridColumns.coerceIn(3, 7)
                Column(modifier = Modifier.fillMaxSize()) {
                    Spacer(modifier = Modifier.weight(1f))
                    structuredApps.chunked(miniCols).take(4).forEach { rowApps ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            rowApps.forEach { app ->
                                KrillionAppIcon(
                                    packageName = app.packageName,
                                    contentDescription = app.label,
                                    modifier = Modifier.size(26.dp).clip(iconShape),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniFolderPreview(
    folder: LauncherFolder,
    iconShape: Shape,
    folderBgColor: Color,
    labelColor: Color,
    showLabel: Boolean,
    iconSizeDp: Float,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier,
    ) {
        Surface(
            shape = iconShape,
            color = folderBgColor,
            border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.28f)),
            modifier = Modifier.size(iconSizeDp.dp),
        ) {
            val previewPkgs = folder.packageNames.take(4)
            if (previewPkgs.isEmpty()) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.Folder,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size((iconSizeDp * 0.55f).dp),
                    )
                }
            } else {
                Column(
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                    modifier = Modifier.fillMaxSize().padding(3.dp),
                ) {
                    for (r in 0..1) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(1.dp),
                            modifier = Modifier.fillMaxWidth().weight(1f),
                        ) {
                            for (c in 0..1) {
                                val pkg = previewPkgs.getOrNull(r * 2 + c)
                                if (pkg != null) {
                                    KrillionAppIcon(
                                        packageName = pkg,
                                        contentDescription = null,
                                        modifier = Modifier.weight(1f).fillMaxSize().clip(RoundedCornerShape(2.dp)),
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
            Text(
                text = folder.name,
                fontSize = 8.sp,
                lineHeight = 9.sp,
                color = labelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 1.dp),
            )
        }
    }
}

@Composable
private fun OverviewGridEditorPanel(
    cols: Int,
    rows: Int,
    accentColor: Color,
    onResizeGrid: (Int, Int) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val presets = remember { listOf(4 to 5, 4 to 6, 5 to 6, 5 to 7) }
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFF0E0F12).copy(alpha = 0.90f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = appString(R.string.overview_grid_title, cols, rows),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                    )
                    Text(
                        text = appString(R.string.overview_grid_auto_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.72f),
                    )
                }
                TextButton(onClick = onClose) {
                    Text(
                        text = appString(R.string.btn_done_reorder),
                        color = accentColor,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                presets.forEach { (presetCols, presetRows) ->
                    val selected = cols == presetCols && rows == presetRows
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) accentColor else Color.White.copy(alpha = 0.08f),
                        border = BorderStroke(
                            1.dp,
                            if (selected) accentColor else Color.White.copy(alpha = 0.16f),
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onResizeGrid(presetCols, presetRows) },
                    ) {
                        Text(
                            text = "${presetCols}x${presetRows}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) resolveAutoContentColor(accentColor) else Color.White,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 7.dp),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                GridStepper(
                    label = appString(R.string.overview_cols_short),
                    value = cols,
                    min = 3,
                    max = 7,
                    accentColor = accentColor,
                    onChange = { nextCols -> onResizeGrid(nextCols, rows) },
                    modifier = Modifier.weight(1f),
                )
                GridStepper(
                    label = appString(R.string.overview_rows_short),
                    value = rows,
                    min = 4,
                    max = 9,
                    accentColor = accentColor,
                    onChange = { nextRows -> onResizeGrid(cols, nextRows) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun GridStepper(
    label: String,
    value: Int,
    min: Int,
    max: Int,
    accentColor: Color,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.07f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(
                onClick = { onChange((value - 1).coerceIn(min, max)) },
                enabled = value > min,
                modifier = Modifier.size(34.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Remove,
                    contentDescription = appString(DesignR.string.krillion_cd_decrease),
                    tint = if (value > min) Color.White else Color.White.copy(alpha = 0.30f),
                    modifier = Modifier.size(18.dp),
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = value.toString(),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = accentColor,
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = Color.White.copy(alpha = 0.72f),
                )
            }
            IconButton(
                onClick = { onChange((value + 1).coerceIn(min, max)) },
                enabled = value < max,
                modifier = Modifier.size(34.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = appString(DesignR.string.krillion_cd_increase),
                    tint = if (value < max) Color.White else Color.White.copy(alpha = 0.30f),
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun OverviewDockAction(
    icon: ImageVector,
    label: String,
    active: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tint = if (active) accentColor else Color.White
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (active) accentColor.copy(alpha = 0.16f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 2.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(22.dp),
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}
