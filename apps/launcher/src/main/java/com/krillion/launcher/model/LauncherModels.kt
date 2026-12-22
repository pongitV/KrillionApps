package com.krillion.launcher.model

import com.krillion.core.common.KrillionFilterItem
import java.util.UUID

enum class HomeLayoutMode {
    GRID,
    SMART_ERGONOMIC,
    MINIMAL_LIST,
}

enum class IconShapeMode {
    CIRCLE,
    SQUIRCLE,
    ROUNDED_SQUARE,
    TEARDROP,
}

enum class DrawerSortMode {
    ALPHA_ASC,
    MOST_USED,
    RECENTLY_INSTALLED,
}

enum class GestureAction {
    NONE,
    OPEN_DRAWER,
    OPEN_SEARCH,
    OPEN_SETTINGS,
    EXPAND_NOTIFICATIONS,
}

data class LauncherAppItem(
    val packageName: String,
    val activityName: String,
    val label: String,
    val installedAtMillis: Long = 0L,
    val isSystem: Boolean = false,
)

data class LauncherFolder(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val packageNames: List<String> = emptyList(),
)

data class LauncherGestureConfig(
    val swipeUp: GestureAction = GestureAction.OPEN_DRAWER,
    val swipeDown: GestureAction = GestureAction.EXPAND_NOTIFICATIONS,
    val doubleTap: GestureAction = GestureAction.OPEN_SEARCH,
)

data class LauncherDatabase(
    val homeLayout: HomeLayoutMode = HomeLayoutMode.SMART_ERGONOMIC,
    val iconShape: IconShapeMode = IconShapeMode.SQUIRCLE,
    val drawerSort: DrawerSortMode = DrawerSortMode.ALPHA_ASC,
    val gridColumns: Int = 4,
    val iconSizeDp: Int = 52,
    val dockSlots: Int = 5,
    val showHomeLabels: Boolean = true,
    val showDrawerLabels: Boolean = true,
    val lockDesktop: Boolean = false,
    val homePackages: List<String> = emptyList(),
    val dockPackages: List<String> = emptyList(),
    val folders: List<LauncherFolder> = emptyList(),
    val hiddenPackages: List<String> = emptyList(),
    val customLabels: Map<String, String> = emptyMap(),
    val categoryOverrides: Map<String, String> = emptyMap(),
    val usageCounts: Map<String, Int> = emptyMap(),
    val categories: List<KrillionFilterItem> = defaultLauncherCategories(),
    val gestures: LauncherGestureConfig = LauncherGestureConfig(),
)

/**
 * Categorias inteligentes padrão inspiradas no Smart Launcher 5.
 */
fun defaultLauncherCategories(): List<KrillionFilterItem> = listOf(
    KrillionFilterItem(id = "communication", label = "Communication", rule = "cat:communication"),
    KrillionFilterItem(id = "media", label = "Media", rule = "cat:media"),
    KrillionFilterItem(id = "productivity", label = "Productivity", rule = "cat:productivity"),
    KrillionFilterItem(id = "system", label = "System", rule = "cat:system"),
    KrillionFilterItem(id = "utilities", label = "Utilities", rule = "cat:utilities"),
    KrillionFilterItem(id = "games", label = "Games", rule = "cat:games"),
)
