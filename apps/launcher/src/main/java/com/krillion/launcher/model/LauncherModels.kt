package com.krillion.launcher.model

import com.krillion.core.common.KrillionFilterItem
import java.util.UUID

enum class HomeLayoutMode {
    FREEFORM_MILLIMETRIC,
    GRID,
    SMART_ERGONOMIC,
    MINIMAL_LIST,
}

enum class HomeItemKind {
    APP,
    FOLDER,
    CLOCK,
    WIDGET,
}

/**
 * Posição milimétrica normalizada (0..1) de ícones, pastas, relógio ou widgets reais do Android.
 */
data class LauncherHomePlacement(
    val id: String = UUID.randomUUID().toString(),
    val kind: HomeItemKind,
    val page: Int = 0,
    val packageName: String = "",
    val folderId: String = "",
    val appWidgetId: Int = -1,
    val xFraction: Float = 0.08f,
    val yFraction: Float = 0.12f,
    val widthFraction: Float = 0.22f,
    val heightFraction: Float = 0.12f,
)

enum class IconShapeMode {
    CIRCLE,
    SQUIRCLE,
    ROUNDED_SQUARE,
    TEARDROP,
}

enum class DrawerSortMode {
    CUSTOM,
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
    val homeLayout: HomeLayoutMode = HomeLayoutMode.FREEFORM_MILLIMETRIC,
    val iconShape: IconShapeMode = IconShapeMode.SQUIRCLE,
    val drawerSort: DrawerSortMode = DrawerSortMode.ALPHA_ASC,
    val gridColumns: Int = 4,
    val homeGridColumns: Int = 4,
    val homeGridRows: Int = 6,
    val snapToGrid: Boolean = true,
    val iconSizeDp: Int = 52,
    val dockSlots: Int = 5,
    val dockRows: Int = 1,
    val pageCount: Int = 2,
    val showClockWidget: Boolean = false,
    val showDrawerSuggestions: Boolean = true,
    val showDock: Boolean = true,
    val showDockBackground: Boolean = true,
    val showHomeLabels: Boolean = true,
    val showDrawerLabels: Boolean = true,
    val lockDesktop: Boolean = false,
    val homePackages: List<String> = emptyList(),
    val dockPackages: List<String> = emptyList(),
    val drawerCustomOrder: List<String> = emptyList(),
    val freeformPlacements: List<LauncherHomePlacement> = emptyList(),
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
