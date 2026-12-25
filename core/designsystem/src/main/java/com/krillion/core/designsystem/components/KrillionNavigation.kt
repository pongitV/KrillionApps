package com.krillion.core.designsystem.components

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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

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
 * #4 Tap Pill Glide (Floating Obsidian Capsule Dock): Bundled-style floating navigation capsule
 * with an elastic active-tab pill (`stiffness = 620f` leading, `320f` trailing) and luminous border.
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
) {
    if (items.isEmpty()) return
    val reducedMotion = rememberReducedMotion()
    val safeIndex = selectedIndex.coerceIn(0, items.lastIndex)
    var lastIndex by remember { mutableIntStateOf(safeIndex) }
    val movingRight = safeIndex >= lastIndex
    LaunchedEffect(safeIndex) { lastIndex = safeIndex }

    val fastSpec = if (reducedMotion) snap<Float>() else spring(dampingRatio = 0.80f, stiffness = 620f)
    val slowSpec = if (reducedMotion) snap<Float>() else spring(dampingRatio = 0.82f, stiffness = 320f)

    val leftEdgeState = animateFloatAsState(
        targetValue = safeIndex.toFloat(),
        animationSpec = if (movingRight) slowSpec else fastSpec,
        label = "nav_pill_left",
    )
    val rightEdgeState = animateFloatAsState(
        targetValue = (safeIndex + 1).toFloat(),
        animationSpec = if (movingRight) fastSpec else slowSpec,
        label = "nav_pill_right",
    )

    // Always keep the capsule elevated against pure black even if callers pass surfaceContainerLow.
    val resolvedCapsuleColor = if (containerColor == MaterialTheme.colorScheme.surfaceContainerLow) {
        MaterialTheme.colorScheme.surfaceContainer
    } else {
        containerColor
    }
    val pillStrokeColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.34f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            color = resolvedCapsuleColor,
            contentColor = unselectedContentColor,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 6.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 62.dp)
                    .padding(horizontal = 6.dp, vertical = 5.dp)
                    .selectableGroup()
                    .drawBehind {
                        val slotW = size.width / items.size.toFloat()
                        val rawLeft = leftEdgeState.value * slotW
                        val rawRight = rightEdgeState.value * slotW
                        val insetX = 3.dp.toPx()
                        val pillLeft = rawLeft + insetX
                        val pillW = (rawRight - rawLeft - insetX * 2f).coerceAtLeast(36.dp.toPx())
                        val pillH = size.height
                        val cr = CornerRadius(20.dp.toPx(), 20.dp.toPx())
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
                items.forEachIndexed { idx, item ->
                    val isSelected = idx == safeIndex
                    val tint = if (isSelected) selectedContentColor else unselectedContentColor
                    val labelColor = if (isSelected) MaterialTheme.colorScheme.primary else unselectedContentColor
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .selectable(
                                selected = isSelected,
                                role = Role.Tab,
                                onClick = { onSelect(idx) },
                            )
                            .semantics {
                                if (item.contentDescription != null) {
                                    contentDescription = item.contentDescription
                                }
                            }
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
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
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelSmall,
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
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ) {
                    Spacer(modifier = Modifier.height(12.dp))
                    items.forEachIndexed { idx, item ->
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

    val fastSpec = if (reducedMotion) snap<Float>() else spring(dampingRatio = 0.80f, stiffness = 620f)
    val slowSpec = if (reducedMotion) snap<Float>() else spring(dampingRatio = 0.82f, stiffness = 320f)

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
