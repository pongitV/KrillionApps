package com.krillion.launcher.model

import androidx.compose.runtime.Immutable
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
@Immutable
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
    val freePosition: Boolean? = null,
    val zLayer: Int = 0,
    val customIconSizeDp: Int? = null,
)

@Immutable
data class GridReflowResult(
    val placements: List<LauncherHomePlacement>,
    val pageCount: Int,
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

@Immutable
data class LauncherAppItem(
    val packageName: String,
    val activityName: String,
    val label: String,
    val installedAtMillis: Long = 0L,
    val isSystem: Boolean = false,
)

sealed interface DrawerListEntry {
    val key: String

    data class Header(val letter: Char) : DrawerListEntry {
        override val key: String = "hdr_$letter"
    }

    data class App(val item: LauncherAppItem) : DrawerListEntry {
        override val key: String = item.packageName
    }
}

data class DrawerAlphabetSections(
    val entries: List<DrawerListEntry>,
    val headerIndexByLetter: Map<Char, Int>,
)

data class LauncherFolder(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val packageNames: List<String> = emptyList(),
)

@Immutable
data class LauncherGestureConfig(
    val swipeUp: GestureAction = GestureAction.OPEN_DRAWER,
    val swipeDown: GestureAction = GestureAction.OPEN_SEARCH,
    val doubleTap: GestureAction = GestureAction.OPEN_SEARCH,
)

/**
 * Configurações completas de aparência inspiradas no Nova Launcher:
 * cores em hexadecimal (`""` = padrão do tema), opacidades, tamanhos de ícones e rótulos independentes.
 */
@Immutable
data class LauncherAppearanceConfig(
    val homeIconSizeDp: Int = 52,
    val drawerIconSizeDp: Int = 52,
    val dockIconSizeDp: Int = 48,
    val homeLabelSizeSp: Int = 12,
    val drawerLabelSizeSp: Int = 12,
    val dockCornerRadiusDp: Int = 24,
    val showDockLabels: Boolean = false,
    val iconPaddingDp: Int = 4,
    val accentColorHex: String = "",
    val homeLabelColorHex: String = "#FFFFFF",
    val drawerBgColorHex: String = "",
    val drawerBgOpacityPct: Int = 100,
    val drawerLabelColorHex: String = "",
    val dockBgColorHex: String = "",
    val dockBgOpacityPct: Int = 72,
    val folderBgColorHex: String = "",
    val folderBgOpacityPct: Int = 82,
    val folderLabelColorHex: String = "#FFFFFF",
    val alphabetColorHex: String = "",
    val pageIndicatorColorHex: String = "#FFFFFF",
)

/**
 * Utilitários puros de cor hexadecimal (testáveis em JVM sem dependências Android).
 */
object LauncherColorUtils {
    private val hexRegex = Regex("^[0-9A-Fa-f]{6}$")
    private val shortHexRegex = Regex("^[0-9A-Fa-f]{3}$")

    fun normalizeHex(raw: String): String? {
        val clean = raw.trim().removePrefix("#")
        return when {
            hexRegex.matches(clean) -> "#${clean.uppercase()}"
            shortHexRegex.matches(clean) -> buildString {
                append('#')
                clean.forEach { ch ->
                    append(ch.uppercaseChar())
                    append(ch.uppercaseChar())
                }
            }
            else -> null
        }
    }

    fun parseHexRgb(hex: String): Triple<Int, Int, Int>? {
        val normalized = normalizeHex(hex) ?: return null
        val r = normalized.substring(1, 3).toInt(16)
        val g = normalized.substring(3, 5).toInt(16)
        val b = normalized.substring(5, 7).toInt(16)
        return Triple(r, g, b)
    }

    fun toHexRgb(r: Int, g: Int, b: Int): String {
        val rr = r.coerceIn(0, 255)
        val gg = g.coerceIn(0, 255)
        val bb = b.coerceIn(0, 255)
        return String.format(java.util.Locale.US, "#%02X%02X%02X", rr, gg, bb)
    }

    fun isDarkRgb(r: Int, g: Int, b: Int): Boolean {
        val luma = 0.2126 * r + 0.7152 * g + 0.0722 * b
        return luma < 140.0
    }
}

enum class WidgetFeedBgMode {
    TRANSPARENT,
    CUSTOM_COLOR,
    SHRIMP_SEA,
}

@Immutable
data class LauncherWidgetFeedPageConfig(
    val enabled: Boolean = false,
    val bgMode: WidgetFeedBgMode = WidgetFeedBgMode.SHRIMP_SEA,
    val customBgColorHex: String = "#0B1018",
    val canvasHeightMultiplier: Float = 2.4f,
)

@Immutable
data class LauncherSearchConfig(
    val searchWeb: Boolean = true,
    val searchApps: Boolean = true,
    val searchMath: Boolean = true,
    val searchContacts: Boolean = true,
    val searchFiles: Boolean = true,
    val searchMedia: Boolean = true,
    val searchCalendar: Boolean = true,
    val searchSettings: Boolean = true,
) {
    val enabledCount: Int
        get() = listOf(
            searchWeb,
            searchApps,
            searchMath,
            searchContacts,
            searchFiles,
            searchMedia,
            searchCalendar,
            searchSettings,
        ).count { it }
}

data class LauncherDatabase(
    val homeLayout: HomeLayoutMode = HomeLayoutMode.FREEFORM_MILLIMETRIC,
    val iconShape: IconShapeMode = IconShapeMode.SQUIRCLE,
    val drawerSort: DrawerSortMode = DrawerSortMode.ALPHA_ASC,
    val gridColumns: Int = 4,
    val homeGridColumns: Int = 4,
    val homeGridRows: Int = 6,
    val snapToGrid: Boolean = true,
    val snapWidgetsToCenter: Boolean = true,
    val iconSizeDp: Int = 52,
    val dockSlots: Int = 5,
    val dockRows: Int = 1,
    val pageCount: Int = 2,
    val showClockWidget: Boolean = false,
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
    val customIcons: Map<String, String> = emptyMap(),
    val categoryOverrides: Map<String, String> = emptyMap(),
    val usageCounts: Map<String, Int> = emptyMap(),
    val categories: List<KrillionFilterItem> = defaultLauncherCategories(),
    val gestures: LauncherGestureConfig = LauncherGestureConfig(),
    val gesturesMigratedV2: Boolean = true,
    val appearance: LauncherAppearanceConfig = LauncherAppearanceConfig(),
    val searchConfig: LauncherSearchConfig = LauncherSearchConfig(),
    val widgetFeedPages: Map<Int, LauncherWidgetFeedPageConfig> = emptyMap(),
)

const val LAUNCHER_HIDDEN_FILTER_ID = "__hidden__"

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
