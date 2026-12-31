package com.krillion.core.designsystem.components

import androidx.compose.material3.Scaffold
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.krillion.core.common.KrillionDockAlignment
import com.krillion.core.common.KrillionDockLabelMode
import com.krillion.core.common.KrillionDockStyle
import com.krillion.core.common.KrillionSuiteAppearance
import com.krillion.core.common.KrillionThemePalette
import com.krillion.core.designsystem.theme.LocalKrillionIsDark
import com.krillion.core.designsystem.theme.LocalKrillionSuiteAppearance
import com.krillion.core.designsystem.theme.parseSuiteColorHex

/**
 * Exposes the height reserved by the floating bottom dock so scrollable feeds and FABs stay clear
 * while content renders cleanly behind the transparent dock area.
 */
val LocalKrillionDockBottomPadding = compositionLocalOf { 0.dp }

/**
 * Returns a copy of this [PaddingValues] with bottom padding zeroed so lists can flow behind the
 * floating bottom navigation dock capsule.
 */
@Composable
fun PaddingValues.withoutBottom(): PaddingValues {
    val ld = LocalLayoutDirection.current
    return PaddingValues(
        start = calculateStartPadding(ld),
        top = calculateTopPadding(),
        end = calculateEndPadding(ld),
        bottom = 0.dp,
    )
}

/**
 * Adds [LocalKrillionDockBottomPadding] to a base [PaddingValues] bottom edge so scrollable lists
 * stay clear of the floating dock capsule and any stacked FABs while scrolling smoothly behind them.
 */
@Composable
fun krillionListPaddingWithDock(
    base: PaddingValues = KrillionTokens.ListPadding,
): PaddingValues {
    val ld = LocalLayoutDirection.current
    val dockBottom = LocalKrillionDockBottomPadding.current
    return PaddingValues(
        start = base.calculateStartPadding(ld),
        top = contentSpace(base.calculateTopPadding()),
        end = base.calculateEndPadding(ld),
        bottom = contentSpace(base.calculateBottomPadding()) + dockBottom,
    )
}

/**
 * Item model for [KrillionGlideNavigationBar] and [KrillionAdaptiveNavigationLayout].
 */
data class KrillionNavItem(
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector = icon,
    val badgeCount: Int = 0,
    val contentDescription: String? = null,
)

/**
 * #4 Tap Pill Glide (Floating Obsidian Capsule Dock): customizable navigation dock
 * reacting live to [LocalKrillionSuiteAppearance] (colors, style, tab alignment, labels,
 * bottom offset, reverse/per-app tab ordering) while keeping elastic pill glide intact.
 */
@Composable
fun KrillionGlideNavigationBar(
    items: List<KrillionNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    indicatorColor: Color = MaterialTheme.colorScheme.primary.copy(alpha = 0.17f),
    selectedContentColor: Color = MaterialTheme.colorScheme.primary,
    unselectedContentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    packageNameOverride: String? = null,
    applyNavigationBarsPadding: Boolean = true,
) {
    if (items.isEmpty()) return
    val suiteAppearance = LocalKrillionSuiteAppearance.current
    val isDark = LocalKrillionIsDark.current
    val context = LocalContext.current
    val pkgName = packageNameOverride ?: context.packageName
    val displayOrder = remember(items.size, pkgName, suiteAppearance.appTabOrders, suiteAppearance.dockReverseOrder) {
        KrillionSuiteAppearance.resolveTabDisplayOrder(
            itemCount = items.size,
            customOrder = suiteAppearance.appTabOrders[pkgName],
            reverse = suiteAppearance.dockReverseOrder,
        )
    }
    val displayItems = remember(items, displayOrder) { displayOrder.map { items[it] } }
    val safeOriginalIndex = selectedIndex.coerceIn(0, items.lastIndex)
    val visualSelectedIndex = displayOrder.indexOf(safeOriginalIndex).coerceAtLeast(0)

    val reducedMotion = rememberReducedMotion()
    var lastIndex by remember { mutableIntStateOf(visualSelectedIndex) }
    val movingRight = visualSelectedIndex >= lastIndex
    LaunchedEffect(visualSelectedIndex) { lastIndex = visualSelectedIndex }

    val fastSpec = if (reducedMotion) snap<Float>() else krillionSpring(dampingRatio = 0.80f, stiffness = 620f, fallbackDurationMillis = 160)
    val slowSpec = if (reducedMotion) snap<Float>() else krillionSpring(dampingRatio = 0.82f, stiffness = 320f, fallbackDurationMillis = 250)

    val leftEdgeState = animateFloatAsState(
        targetValue = visualSelectedIndex.toFloat(),
        animationSpec = if (movingRight) slowSpec else fastSpec,
        label = "nav_pill_left",
    )
    val rightEdgeState = animateFloatAsState(
        targetValue = (visualSelectedIndex + 1).toFloat(),
        animationSpec = if (movingRight) fastSpec else slowSpec,
        label = "nav_pill_right",
    )

    val palette = suiteAppearance.paletteFor(isDark)
    val dockFallback = if (isDark) KrillionThemePalette.DefaultDark.dockSurfaceHex else KrillionThemePalette.DefaultLight.dockSurfaceHex
    val resolvedCapsuleColor = if (
        containerColor == MaterialTheme.colorScheme.surfaceContainerLow ||
        containerColor == MaterialTheme.colorScheme.surfaceContainer
    ) {
        parseSuiteColorHex(palette.dockSurfaceHex, dockFallback)
    } else {
        containerColor
    }
    val pillStrokeColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.34f)
    val dockStyle = suiteAppearance.dockStyle
    val dockAlignment = suiteAppearance.dockAlignment
    val labelMode = suiteAppearance.dockLabelMode
    val bottomOffset = suiteAppearance.dockBottomOffsetDp.dp
    val isDocked = dockStyle == KrillionDockStyle.DOCKED
    val isCompact = dockStyle == KrillionDockStyle.COMPACT
    val boxAlignment = when (dockAlignment) {
        KrillionDockAlignment.LEFT -> Alignment.CenterStart
        KrillionDockAlignment.RIGHT -> Alignment.CenterEnd
        KrillionDockAlignment.CENTER, KrillionDockAlignment.SPREAD -> Alignment.Center
    }
    val useCompactSlots = isCompact || dockAlignment != KrillionDockAlignment.SPREAD
    val minHeight = when {
        labelMode == KrillionDockLabelMode.ICONS_ONLY -> 54.dp
        isCompact -> 54.dp
        else -> 62.dp
    }
    val outerHorizontalPadding = if (isDocked) 0.dp else 12.dp
    val outerBottomPadding = if (isDocked) 0.dp else bottomOffset

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(if (isDocked) Modifier.background(resolvedCapsuleColor) else Modifier)
            .then(if (applyNavigationBarsPadding) Modifier.navigationBarsPadding() else Modifier)
            .padding(
                start = outerHorizontalPadding,
                end = outerHorizontalPadding,
                top = if (isDocked) 0.dp else 4.dp,
                bottom = outerBottomPadding,
            ),
        contentAlignment = boxAlignment,
    ) {
        Surface(
            modifier = if (useCompactSlots) {
                Modifier.wrapContentWidth()
            } else {
                Modifier.fillMaxWidth()
            },
            shape = if (isDocked) RoundedCornerShape(0.dp) else RoundedCornerShape(if (isCompact) 22.dp else 26.dp),
            color = resolvedCapsuleColor,
            contentColor = unselectedContentColor,
            border = if (isDocked) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = if (isDocked) 0.dp else 6.dp,
        ) {
            Column {
                if (isDocked) {
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                }
                Row(
                    modifier = (if (useCompactSlots) Modifier.wrapContentWidth() else Modifier.fillMaxWidth())
                        .heightIn(min = minHeight)
                        .padding(horizontal = if (isCompact) 4.dp else 6.dp, vertical = 5.dp)
                        .selectableGroup()
                        .drawBehind {
                            val slotW = size.width / displayItems.size.toFloat()
                            val rawLeft = leftEdgeState.value * slotW
                            val rawRight = rightEdgeState.value * slotW
                            val insetX = 2.dp.toPx()
                            val pillLeft = rawLeft + insetX
                            val pillW = (rawRight - rawLeft - insetX * 2f).coerceAtLeast(36.dp.toPx())
                            val pillH = size.height
                            val cr = CornerRadius(if (isCompact) 18.dp.toPx() else 20.dp.toPx(), if (isCompact) 18.dp.toPx() else 20.dp.toPx())
                            drawRoundRect(
                                color = indicatorColor,
                                topLeft = Offset(pillLeft, 0f),
                                size = Size(pillW, pillH),
                                cornerRadius = cr,
                            )
                            drawRoundRect(
                                color = pillStrokeColor,
                                topLeft = Offset(pillLeft, 0f),
                                size = Size(pillW, pillH),
                                cornerRadius = cr,
                                style = Stroke(width = 1.dp.toPx()),
                            )
                        },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    displayItems.forEachIndexed { vIdx, item ->
                        val isSelected = vIdx == visualSelectedIndex
                        val tint = if (isSelected) selectedContentColor else unselectedContentColor
                        val labelColor = if (isSelected) MaterialTheme.colorScheme.primary else unselectedContentColor
                        val showLabel = when (labelMode) {
                            KrillionDockLabelMode.ALWAYS -> true
                            KrillionDockLabelMode.SELECTED_ONLY -> isSelected
                            KrillionDockLabelMode.ICONS_ONLY -> false
                        }
                        val slotModifier = if (useCompactSlots) {
                            Modifier.width(if (labelMode == KrillionDockLabelMode.ICONS_ONLY || isCompact) 58.dp else 74.dp)
                        } else {
                            Modifier.weight(1f)
                        }
                        Column(
                            modifier = slotModifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .selectable(
                                    selected = isSelected,
                                    role = Role.Tab,
                                    onClick = { onSelect(displayOrder[vIdx]) },
                                )
                                .semantics {
                                    contentDescription = item.contentDescription ?: if (item.badgeCount > 0) {
                                        "${item.label} (${item.badgeCount})"
                                    } else {
                                        item.label
                                    }
                                }
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                        ) {
                            Box(
                                modifier = Modifier.height(26.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                val iconVec = if (isSelected) item.selectedIcon else item.icon
                                if (item.badgeCount > 0) {
                                    BadgedBox(
                                        badge = {
                                            Badge {
                                                Text(
                                                    text = if (item.badgeCount > 99) "99+" else item.badgeCount.toString(),
                                                    maxLines = 1,
                                                )
                                            }
                                        },
                                    ) {
                                        Icon(
                                            imageVector = iconVec,
                                            contentDescription = null,
                                            tint = tint,
                                            modifier = Modifier.size(21.dp),
                                        )
                                    }
                                } else {
                                    Icon(
                                        imageVector = iconVec,
                                        contentDescription = null,
                                        tint = tint,
                                        modifier = Modifier.size(21.dp),
                                    )
                                }
                            }
                            if (showLabel) {
                                val navLabelStyle = if (displayItems.size >= 4) {
                                    MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        letterSpacing = 0.sp,
                                    )
                                } else {
                                    MaterialTheme.typography.labelSmall
                                }
                                Text(
                                    text = item.label,
                                    style = navLabelStyle,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = labelColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Adaptive navigation container: renders a left [NavigationRail] alongside centered content on
 * expanded screens (`>= 600.dp`, tablets/foldables/landscape), and passes `isExpandedWidth = false`
 * on compact phones so callers keep showing [KrillionGlideNavigationBar] as the bottom bar.
 */
@Composable
fun KrillionAdaptiveNavigationLayout(
    items: List<KrillionNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    showNavigation: Boolean = true,
    maxContentWidth: Dp = 840.dp,
    content: @Composable (isExpandedWidth: Boolean) -> Unit,
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 600.dp
        if (isExpanded && showNavigation && items.isNotEmpty()) {
            val safeIndex = selectedIndex.coerceIn(0, items.lastIndex)
            Row(modifier = Modifier.fillMaxSize()) {
                NavigationRail(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ) {
                    Spacer(modifier = Modifier.height(12.dp))
                    val appearance = LocalKrillionSuiteAppearance.current
                    val pkg = LocalContext.current.packageName
                    val order = remember(items.size, pkg, appearance.appTabOrders, appearance.dockReverseOrder) {
                        KrillionSuiteAppearance.resolveTabDisplayOrder(
                            itemCount = items.size,
                            customOrder = appearance.appTabOrders[pkg],
                            reverse = appearance.dockReverseOrder,
                        )
                    }
                    order.forEach { idx ->
                        val item = items[idx]
                        val isSelected = idx == safeIndex
                        val iconVec = if (isSelected) item.selectedIcon else item.icon
                        NavigationRailItem(
                            selected = isSelected,
                            onClick = { onSelect(idx) },
                            icon = {
                                if (item.badgeCount > 0) {
                                    BadgedBox(
                                        badge = {
                                            Badge {
                                                Text(
                                                    text = if (item.badgeCount > 99) "99+" else item.badgeCount.toString(),
                                                    maxLines = 1,
                                                )
                                            }
                                        },
                                    ) {
                                        Icon(
                                            imageVector = iconVec,
                                            contentDescription = item.contentDescription ?: item.label,
                                        )
                                    }
                                } else {
                                    Icon(
                                        imageVector = iconVec,
                                        contentDescription = item.contentDescription ?: item.label,
                                    )
                                }
                            },
                            label = {
                                Text(
                                    text = item.label,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = maxContentWidth),
                    ) {
                        content(true)
                    }
                }
            }
        } else {
            content(false)
        }
    }
}

/**
 * #4 Tap Pill Glide (Segmented Tab Row): compact segmented selector with elastic leading/trailing pill.
 */
@Composable
fun KrillionGlideTabRow(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    indicatorColor: Color = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
    selectedContentColor: Color = MaterialTheme.colorScheme.primary,
    unselectedContentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    if (tabs.isEmpty()) return
    val reducedMotion = rememberReducedMotion()
    val safeIndex = selectedIndex.coerceIn(0, tabs.lastIndex)
    var lastIndex by remember { mutableIntStateOf(safeIndex) }
    val movingRight = safeIndex >= lastIndex
    LaunchedEffect(safeIndex) { lastIndex = safeIndex }

    val fastSpec = if (reducedMotion) snap<Float>() else krillionSpring(dampingRatio = 0.80f, stiffness = 620f, fallbackDurationMillis = 160)
    val slowSpec = if (reducedMotion) snap<Float>() else krillionSpring(dampingRatio = 0.82f, stiffness = 320f, fallbackDurationMillis = 250)

    val leftEdgeState = animateFloatAsState(
        targetValue = safeIndex.toFloat(),
        animationSpec = if (movingRight) slowSpec else fastSpec,
        label = "tab_pill_left",
    )
    val rightEdgeState = animateFloatAsState(
        targetValue = (safeIndex + 1).toFloat(),
        animationSpec = if (movingRight) fastSpec else slowSpec,
        label = "tab_pill_right",
    )
    val borderTint = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 46.dp),
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        contentColor = unselectedContentColor,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp)
                .selectableGroup()
                .drawBehind {
                    val slotW = size.width / tabs.size.toFloat()
                    val leftPx = leftEdgeState.value * slotW
                    val rightPx = rightEdgeState.value * slotW
                    val cr = CornerRadius(12.dp.toPx(), 12.dp.toPx())
                    val sz = Size((rightPx - leftPx).coerceAtLeast(16f), size.height)
                    drawRoundRect(
                        color = indicatorColor,
                        topLeft = Offset(leftPx, 0f),
                        size = sz,
                        cornerRadius = cr,
                    )
                    drawRoundRect(
                        color = borderTint,
                        topLeft = Offset(leftPx, 0f),
                        size = sz,
                        cornerRadius = cr,
                        style = Stroke(width = 1.dp.toPx()),
                    )
                },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEachIndexed { idx, title ->
                val isSelected = idx == safeIndex
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) selectedContentColor else unselectedContentColor,
                    animationSpec = tween(150),
                    label = "tab_label_color",
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .selectable(
                            selected = isSelected,
                            role = Role.Tab,
                            onClick = { onSelect(idx) },
                        )
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** Ajusta o espaço interno, preservando escala de fonte e alvos de toque. */
@Composable
internal fun contentSpace(value: Dp): Dp = value * LocalKrillionSuiteAppearance.current.spacing.factor

/** Mesmo conjunto de destinos, ações e insets em telas estreitas ou largas. */
@Composable
fun KrillionAppScaffold(
    items: List<KrillionNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    showNavigation: Boolean,
    topBar: @Composable () -> Unit,
    snackbarHost: @Composable () -> Unit,
    floatingActionButton: @Composable () -> Unit = {},
    containerColor: Color = MaterialTheme.colorScheme.background,
    content: @Composable (PaddingValues) -> Unit,
) {
    KrillionAdaptiveNavigationLayout(
        items = items,
        selectedIndex = selectedIndex,
        onSelect = onSelect,
        showNavigation = showNavigation,
    ) { expanded ->
        Scaffold(
            containerColor = containerColor,
            topBar = topBar,
            bottomBar = {
                if (!expanded && showNavigation) {
                    KrillionGlideNavigationBar(
                        items = items,
                        selectedIndex = selectedIndex,
                        onSelect = onSelect,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    )
                }
            },
            snackbarHost = snackbarHost,
            floatingActionButton = floatingActionButton,
            content = content,
        )
    }
}
