package com.krillion.launcher.data

import android.content.Context
import com.krillion.core.common.AtomicFileStore
import com.krillion.core.common.KrillionFilterMutations
import com.krillion.launcher.model.DrawerSortMode
import com.krillion.launcher.model.GestureAction
import com.krillion.launcher.model.HomeItemKind
import com.krillion.launcher.model.HomeLayoutMode
import com.krillion.launcher.model.IconShapeMode
import com.krillion.launcher.model.LauncherAppearanceConfig
import com.krillion.launcher.model.LauncherCategoryEngine
import com.krillion.launcher.model.LauncherColorUtils
import com.krillion.launcher.model.LauncherDatabase
import com.krillion.launcher.model.LauncherFolder
import com.krillion.launcher.model.LauncherHomePlacement
import com.krillion.launcher.model.LauncherJsonCodec
import com.krillion.launcher.model.LauncherSearchConfig
import com.krillion.launcher.model.LauncherWidgetFeedPageConfig
import com.krillion.launcher.model.WidgetFeedBgMode
import com.krillion.launcher.model.defaultLauncherCategories
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Repositório local atômico com todas as personalizações Nova + Smart Launcher 5.
 */
class LauncherRepository(context: Context) {
    private val file = context.filesDir.resolve("krillion_launcher_db.json")
    private val _database = MutableStateFlow(loadInitial())
    val database: StateFlow<LauncherDatabase> = _database.asStateFlow()

    fun setHomeLayout(mode: HomeLayoutMode) = update { it.copy(homeLayout = mode) }
    fun setIconShape(shape: IconShapeMode) = update { it.copy(iconShape = shape) }
    fun setDrawerSort(sort: DrawerSortMode) = update { it.copy(drawerSort = sort) }
    fun setGridColumns(cols: Int) = update { it.copy(gridColumns = cols.coerceIn(3, 7)) }
    fun setHomeGridColumns(cols: Int) {
        resizeHomeGridWithAutoReflow(newCols = cols, newRows = _database.value.homeGridRows, ignoreLock = true)
    }
    fun setHomeGridRows(rows: Int) {
        resizeHomeGridWithAutoReflow(newCols = _database.value.homeGridColumns, newRows = rows, ignoreLock = true)
    }
    fun setSnapToGrid(snap: Boolean) = update { it.copy(snapToGrid = snap) }
    fun setSnapWidgetsToCenter(snap: Boolean) = update { it.copy(snapWidgetsToCenter = snap) }

    fun centerPlacementHorizontally(id: String) = update { db ->
        if (db.lockDesktop) return@update db
        db.copy(
            freeformPlacements = db.freeformPlacements.map { p ->
                if (p.id == id) {
                    val safeW = p.widthFraction.coerceIn(0.14f, 1f)
                    p.copy(xFraction = ((1f - safeW) / 2f).coerceAtLeast(0f))
                } else {
                    p
                }
            },
        )
    }

    fun addHomePage(): Int? {
        val db = _database.value
        if (db.lockDesktop || db.pageCount >= 8) return null
        val nextCount = (db.pageCount + 1).coerceIn(1, 8)
        update { it.copy(pageCount = nextCount) }
        return nextCount - 1
    }

    fun swapHomePages(pageA: Int, pageB: Int): Boolean {
        val db = _database.value
        if (db.lockDesktop || pageA == pageB || pageA !in 0 until db.pageCount || pageB !in 0 until db.pageCount) {
            return false
        }
        val swapped = LauncherCategoryEngine.swapHomePages(db.freeformPlacements, pageA, pageB, db.pageCount)
        val swappedFeeds = LauncherCategoryEngine.swapWidgetFeedPages(db.widgetFeedPages, pageA, pageB, db.pageCount)
        update { it.copy(freeformPlacements = swapped, widgetFeedPages = swappedFeeds) }
        return true
    }

    fun removeHomePage(pageIndex: Int): Boolean {
        val db = _database.value
        if (db.lockDesktop || db.pageCount <= 1 || pageIndex !in 0 until db.pageCount) return false
        val result = LauncherCategoryEngine.removeHomePage(
            placements = db.freeformPlacements,
            pageCount = db.pageCount,
            pageToRemove = pageIndex,
            cols = db.homeGridColumns,
            rows = db.homeGridRows,
        )
        val remappedFeeds = LauncherCategoryEngine.removeWidgetFeedPage(db.widgetFeedPages, pageIndex, db.pageCount)
        update { it.copy(pageCount = result.pageCount, freeformPlacements = result.placements, widgetFeedPages = remappedFeeds) }
        return true
    }

    fun setWidgetFeedPageConfig(page: Int, config: LauncherWidgetFeedPageConfig) = update { db ->
        if (page !in 0 until db.pageCount) return@update db
        val sanitized = config.copy(
            customBgColorHex = LauncherColorUtils.normalizeHex(config.customBgColorHex) ?: "#0B1018",
            canvasHeightMultiplier = config.canvasHeightMultiplier.coerceIn(1.5f, 5.0f),
        )
        db.copy(widgetFeedPages = db.widgetFeedPages + (page to sanitized))
    }

    fun toggleWidgetFeedPage(page: Int) = update { db ->
        if (db.lockDesktop || page !in 0 until db.pageCount) return@update db
        val current = db.widgetFeedPages[page]
        val next = if (current?.enabled == true) {
            current.copy(enabled = false)
        } else {
            (current ?: LauncherWidgetFeedPageConfig(bgMode = WidgetFeedBgMode.SHRIMP_SEA)).copy(enabled = true)
        }
        db.copy(widgetFeedPages = db.widgetFeedPages + (page to next))
    }

    fun resizeHomeGridWithAutoReflow(newCols: Int, newRows: Int, ignoreLock: Boolean = false): Boolean {
        val db = _database.value
        if (!ignoreLock && db.lockDesktop) return false
        val cols = newCols.coerceIn(2, 10)
        val rows = newRows.coerceIn(3, 12)
        val reflowed = LauncherCategoryEngine.reflowPlacementsForGrid(
            placements = db.freeformPlacements,
            pageCount = db.pageCount,
            newCols = cols,
            newRows = rows,
            maxPages = 8,
            widgetFeedPages = db.widgetFeedPages,
        )
        update {
            it.copy(
                homeGridColumns = cols,
                homeGridRows = rows,
                pageCount = reflowed.pageCount,
                freeformPlacements = reflowed.placements,
            )
        }
        return true
    }
    fun setIconSizeDp(dp: Int) = update { db ->
        val clamped = dp.coerceIn(28, 88)
        db.copy(iconSizeDp = clamped, appearance = db.appearance.copy(homeIconSizeDp = clamped))
    }

    fun updateAppearance(transform: (LauncherAppearanceConfig) -> LauncherAppearanceConfig) = update { db ->
        val raw = transform(db.appearance)
        val clamped = raw.copy(
            homeIconSizeDp = raw.homeIconSizeDp.coerceIn(28, 88),
            drawerIconSizeDp = raw.drawerIconSizeDp.coerceIn(28, 88),
            dockIconSizeDp = raw.dockIconSizeDp.coerceIn(28, 80),
            homeLabelSizeSp = raw.homeLabelSizeSp.coerceIn(8, 20),
            drawerLabelSizeSp = raw.drawerLabelSizeSp.coerceIn(8, 20),
            dockCornerRadiusDp = raw.dockCornerRadiusDp.coerceIn(0, 36),
            iconPaddingDp = raw.iconPaddingDp.coerceIn(0, 16),
            drawerBgOpacityPct = raw.drawerBgOpacityPct.coerceIn(0, 100),
            dockBgOpacityPct = raw.dockBgOpacityPct.coerceIn(0, 100),
            folderBgOpacityPct = raw.folderBgOpacityPct.coerceIn(0, 100),
            accentColorHex = raw.accentColorHex.takeIf { it.isNotBlank() }?.let { LauncherColorUtils.normalizeHex(it).orEmpty() }.orEmpty(),
            homeLabelColorHex = LauncherColorUtils.normalizeHex(raw.homeLabelColorHex) ?: "#FFFFFF",
            drawerBgColorHex = raw.drawerBgColorHex.takeIf { it.isNotBlank() }?.let { LauncherColorUtils.normalizeHex(it).orEmpty() }.orEmpty(),
            drawerLabelColorHex = raw.drawerLabelColorHex.takeIf { it.isNotBlank() }?.let { LauncherColorUtils.normalizeHex(it).orEmpty() }.orEmpty(),
            dockBgColorHex = raw.dockBgColorHex.takeIf { it.isNotBlank() }?.let { LauncherColorUtils.normalizeHex(it).orEmpty() }.orEmpty(),
            folderBgColorHex = raw.folderBgColorHex.takeIf { it.isNotBlank() }?.let { LauncherColorUtils.normalizeHex(it).orEmpty() }.orEmpty(),
            folderLabelColorHex = LauncherColorUtils.normalizeHex(raw.folderLabelColorHex) ?: "#FFFFFF",
            alphabetColorHex = raw.alphabetColorHex.takeIf { it.isNotBlank() }?.let { LauncherColorUtils.normalizeHex(it).orEmpty() }.orEmpty(),
            pageIndicatorColorHex = LauncherColorUtils.normalizeHex(raw.pageIndicatorColorHex) ?: "#FFFFFF",
        )
        db.copy(iconSizeDp = clamped.homeIconSizeDp, appearance = clamped)
    }

    fun resetAppearance() = update { db ->
        val defaults = LauncherAppearanceConfig()
        db.copy(iconSizeDp = defaults.homeIconSizeDp, appearance = defaults)
    }

    fun updateSearchConfig(transform: (LauncherSearchConfig) -> LauncherSearchConfig) = update { db ->
        db.copy(searchConfig = transform(db.searchConfig))
    }
    fun setDockSlots(slots: Int) = update { it.copy(dockSlots = slots.coerceIn(0, 7)) }
    fun setDockRows(rows: Int) = update { it.copy(dockRows = rows.coerceIn(1, 2)) }
    fun setPageCount(count: Int) = update { it.copy(pageCount = count.coerceIn(1, 8)) }
    fun setShowDock(show: Boolean) = update { it.copy(showDock = show) }
    fun setShowDockBackground(show: Boolean) = update { it.copy(showDockBackground = show) }
    fun setShowHomeLabels(show: Boolean) = update { it.copy(showHomeLabels = show) }
    fun setShowDrawerLabels(show: Boolean) = update { it.copy(showDrawerLabels = show) }
    fun setLockDesktop(lock: Boolean) = update { it.copy(lockDesktop = lock) }

    fun upsertPlacement(placement: LauncherHomePlacement) = update { db ->
        if (db.lockDesktop) return@update db
        val exists = db.freeformPlacements.any { it.id == placement.id }
        val next = if (exists) {
            db.freeformPlacements.map { if (it.id == placement.id) placement else it }
        } else {
            db.freeformPlacements + placement
        }
        db.copy(freeformPlacements = next)
    }

    fun movePlacement(id: String, xFraction: Float, yFraction: Float) =
        movePlacementWithGrid(id, xFraction, yFraction, snap = false)

    fun movePlacementWithGrid(id: String, xFraction: Float, yFraction: Float, snap: Boolean) = update { db ->
        if (db.lockDesktop) return@update db
        val source = db.freeformPlacements.firstOrNull { it.id == id } ?: return@update db
        val isAppOrFolder = source.kind == HomeItemKind.APP || source.kind == HomeItemKind.FOLDER
        val isWidget = source.kind == HomeItemKind.WIDGET
        val (targetX, targetY) = when {
            snap && isAppOrFolder -> LauncherCategoryEngine.snapToHomeGrid(xFraction, yFraction, db.homeGridColumns, db.homeGridRows)
            snap && isWidget -> {
                val (sx, sy) = LauncherCategoryEngine.snapToHomeGrid(xFraction, yFraction, db.homeGridColumns, db.homeGridRows)
                sx.coerceIn(0f, (1f - source.widthFraction).coerceAtLeast(0f)) to
                    sy.coerceIn(0f, (1f - source.heightFraction).coerceAtLeast(0f))
            }
            isWidget -> {
                xFraction.coerceIn(0f, (1f - source.widthFraction).coerceAtLeast(0f)) to
                    yFraction.coerceIn(0f, (1f - source.heightFraction).coerceAtLeast(0f))
            }
            else -> xFraction.coerceIn(0f, 0.94f) to yFraction.coerceIn(0f, 0.94f)
        }
        val occupant = if (snap && isAppOrFolder) {
            db.freeformPlacements.firstOrNull { p ->
                p.id != source.id &&
                    p.page == source.page &&
                    p.freePosition != true &&
                    (p.kind == HomeItemKind.APP || p.kind == HomeItemKind.FOLDER) &&
                    kotlin.math.abs(p.xFraction - targetX) < 0.01f &&
                    kotlin.math.abs(p.yFraction - targetY) < 0.01f
            }
        } else {
            null
        }
        db.copy(
            freeformPlacements = db.freeformPlacements.map { p ->
                when (p.id) {
                    source.id -> p.copy(xFraction = targetX, yFraction = targetY)
                    occupant?.id -> p.copy(xFraction = source.xFraction, yFraction = source.yFraction)
                    else -> p
                }
            },
        )
    }

    fun setPlacementFreePosition(id: String, freePosition: Boolean) = update { db ->
        if (db.lockDesktop) return@update db
        db.copy(
            freeformPlacements = db.freeformPlacements.map { p ->
                if (p.id != id) {
                    p
                } else if (freePosition) {
                    p.copy(freePosition = true)
                } else {
                    val (sx, sy) = LauncherCategoryEngine.snapToHomeGrid(
                        p.xFraction,
                        p.yFraction,
                        db.homeGridColumns,
                        db.homeGridRows,
                    )
                    val clampedX = if (p.kind == HomeItemKind.WIDGET) {
                        sx.coerceIn(0f, (1f - p.widthFraction).coerceAtLeast(0f))
                    } else {
                        sx
                    }
                    val clampedY = if (p.kind == HomeItemKind.WIDGET) {
                        sy.coerceIn(0f, (1f - p.heightFraction).coerceAtLeast(0f))
                    } else {
                        sy
                    }
                    p.copy(freePosition = false, xFraction = clampedX, yFraction = clampedY)
                }
            },
        )
    }

    fun setPlacementZLayer(id: String, zLayer: Int) = update { db ->
        if (db.lockDesktop) return@update db
        val clamped = zLayer.coerceIn(-20, 20)
        db.copy(
            freeformPlacements = db.freeformPlacements.map { p ->
                if (p.id == id) p.copy(zLayer = clamped) else p
            },
        )
    }

    fun setPlacementCustomIconSize(id: String, sizeDp: Int?) = update { db ->
        if (db.lockDesktop) return@update db
        val clamped = sizeDp?.coerceIn(24, 128)
        db.copy(
            freeformPlacements = db.freeformPlacements.map { p ->
                if (p.id == id) p.copy(customIconSizeDp = clamped) else p
            },
        )
    }

    fun resetPlacementDefaultSize(id: String) = update { db ->
        if (db.lockDesktop) return@update db
        val cols = db.homeGridColumns.coerceIn(2, 10)
        val rows = db.homeGridRows.coerceIn(3, 12)
        db.copy(
            freeformPlacements = db.freeformPlacements.map { p ->
                if (p.id != id) {
                    p
                } else if (p.kind == HomeItemKind.WIDGET) {
                    val defW = 0.88f
                    val defH = 0.24f
                    p.copy(
                        widthFraction = defW,
                        heightFraction = defH,
                        xFraction = p.xFraction.coerceIn(0f, (1f - defW).coerceAtLeast(0f)),
                        yFraction = p.yFraction.coerceIn(0f, (1f - defH).coerceAtLeast(0f)),
                    )
                } else {
                    p.copy(
                        customIconSizeDp = null,
                        widthFraction = 1f / cols.toFloat(),
                        heightFraction = 1f / rows.toFloat(),
                    )
                }
            },
        )
    }

    fun shiftDrawerApp(packageName: String, delta: Int, visibleOrder: List<String>) = update { db ->
        val merged = (visibleOrder + db.drawerCustomOrder.filterNot { it in visibleOrder }).distinct().toMutableList()
        val idx = merged.indexOf(packageName)
        if (idx < 0) return@update db
        val targetIdx = (idx + delta).coerceIn(0, merged.lastIndex)
        if (idx == targetIdx) return@update db.copy(drawerSort = DrawerSortMode.CUSTOM, drawerCustomOrder = merged)
        val moved = merged.removeAt(idx)
        merged.add(targetIdx, moved)
        db.copy(drawerSort = DrawerSortMode.CUSTOM, drawerCustomOrder = merged)
    }

    fun moveDrawerAppToTarget(sourcePkg: String, targetPkg: String, visibleOrder: List<String>) = update { db ->
        if (sourcePkg == targetPkg) return@update db
        val merged = (visibleOrder + db.drawerCustomOrder.filterNot { it in visibleOrder }).distinct().toMutableList()
        val srcIdx = merged.indexOf(sourcePkg)
        val dstIdx = merged.indexOf(targetPkg)
        if (srcIdx < 0 || dstIdx < 0) return@update db
        val moved = merged.removeAt(srcIdx)
        merged.add(dstIdx, moved)
        db.copy(drawerSort = DrawerSortMode.CUSTOM, drawerCustomOrder = merged)
    }

    fun resetDrawerCustomOrder() = update { db -> db.copy(drawerCustomOrder = emptyList()) }

    fun resizePlacement(id: String, widthFraction: Float, heightFraction: Float) = update { db ->
        if (db.lockDesktop) return@update db
        db.copy(
            freeformPlacements = db.freeformPlacements.map { p ->
                if (p.id == id) {
                    p.copy(
                        widthFraction = widthFraction.coerceIn(0.10f, 1.0f),
                        heightFraction = heightFraction.coerceIn(0.06f, 0.85f),
                    )
                } else {
                    p
                }
            },
        )
    }

    fun updatePlacementBounds(
        id: String,
        xFraction: Float,
        yFraction: Float,
        widthFraction: Float,
        heightFraction: Float,
    ) = update { db ->
        if (db.lockDesktop) return@update db
        db.copy(
            freeformPlacements = db.freeformPlacements.map { p ->
                if (p.id == id) {
                    val feedCfg = if (p.kind == HomeItemKind.WIDGET) {
                        db.widgetFeedPages[p.page]?.takeIf { it.enabled }
                    } else {
                        null
                    }
                    val w = widthFraction.coerceIn(0.14f, 1.0f)
                    val h = if (feedCfg != null) {
                        heightFraction.coerceIn(0.08f, 1.5f)
                    } else {
                        heightFraction.coerceIn(0.08f, 0.95f)
                    }
                    val maxY = if (feedCfg != null) {
                        maxOf(feedCfg.canvasHeightMultiplier.coerceIn(1.5f, 5.0f) - h, yFraction).coerceIn(0f, 200.0f)
                    } else {
                        (1f - h).coerceAtLeast(0f)
                    }
                    p.copy(
                        xFraction = xFraction.coerceIn(0f, (1f - w).coerceAtLeast(0f)),
                        yFraction = yFraction.coerceIn(0f, maxY),
                        widthFraction = w,
                        heightFraction = h,
                    )
                } else {
                    p
                }
            },
        )
    }

    fun movePlacementToPage(id: String, page: Int) = update { db ->
        if (db.lockDesktop) return@update db
        val target = page.coerceIn(0, (db.pageCount - 1).coerceAtLeast(0))
        db.copy(
            freeformPlacements = db.freeformPlacements.map { p ->
                if (p.id == id) p.copy(page = target) else p
            },
        )
    }

    fun removePlacement(id: String) = update { db ->
        if (db.lockDesktop) return@update db
        val removed = db.freeformPlacements.firstOrNull { it.id == id }
        val nextHomePkgs = if (removed?.kind == HomeItemKind.APP && removed.packageName.isNotBlank()) {
            db.homePackages - removed.packageName
        } else {
            db.homePackages
        }
        db.copy(
            showClockWidget = false,
            homePackages = nextHomePkgs,
            freeformPlacements = db.freeformPlacements.filterNot { it.id == id },
        )
    }

    fun addWidgetPlacement(page: Int, appWidgetId: Int) = update { db ->
        if (db.lockDesktop) return@update db
        val widgetPlacementId = "widget_$appWidgetId"
        if (db.freeformPlacements.any { it.id == widgetPlacementId }) return@update db
        val safePage = page.coerceIn(0, (db.pageCount - 1).coerceAtLeast(0))
        val feedCfg = db.widgetFeedPages[safePage]?.takeIf { it.enabled }
        if (feedCfg != null) {
            val maxBottom = db.freeformPlacements
                .filter { it.page == safePage && it.kind == HomeItemKind.WIDGET }
                .maxOfOrNull { it.yFraction + it.heightFraction }
            val nextY = if (maxBottom == null) 0.08f else maxBottom + 0.03f
            val defaultH = 0.24f
            val requiredMult = (nextY + defaultH + 0.06f).coerceIn(feedCfg.canvasHeightMultiplier, 5.0f)
            val updatedFeeds = if (requiredMult > feedCfg.canvasHeightMultiplier) {
                db.widgetFeedPages + (safePage to feedCfg.copy(canvasHeightMultiplier = requiredMult))
            } else {
                db.widgetFeedPages
            }
            val placement = LauncherHomePlacement(
                id = widgetPlacementId,
                kind = HomeItemKind.WIDGET,
                page = safePage,
                appWidgetId = appWidgetId,
                xFraction = 0.05f,
                yFraction = nextY.coerceIn(0f, (requiredMult - defaultH).coerceAtLeast(0f)),
                widthFraction = 0.90f,
                heightFraction = defaultH,
                freePosition = true,
            )
            db.copy(freeformPlacements = db.freeformPlacements + placement, widgetFeedPages = updatedFeeds)
        } else {
            val placement = LauncherHomePlacement(
                id = widgetPlacementId,
                kind = HomeItemKind.WIDGET,
                page = safePage,
                appWidgetId = appWidgetId,
                xFraction = 0.06f,
                yFraction = 0.24f,
                widthFraction = 0.88f,
                heightFraction = 0.24f,
            )
            db.copy(freeformPlacements = db.freeformPlacements + placement)
        }
    }

    fun reorderDockPackage(packageName: String, delta: Int) = update { db ->
        if (db.lockDesktop) return@update db
        val idx = db.dockPackages.indexOf(packageName)
        if (idx < 0) return@update db
        val nextIdx = (idx + delta).coerceIn(0, db.dockPackages.lastIndex)
        if (idx == nextIdx) return@update db
        val list = db.dockPackages.toMutableList()
        val item = list.removeAt(idx)
        list.add(nextIdx, item)
        db.copy(dockPackages = list)
    }

    fun setSwipeUp(action: GestureAction) = update { it.copy(gestures = it.gestures.copy(swipeUp = action)) }
    fun setSwipeDown(action: GestureAction) = update { it.copy(gestures = it.gestures.copy(swipeDown = action)) }
    fun setDoubleTap(action: GestureAction) = update { it.copy(gestures = it.gestures.copy(doubleTap = action)) }

    fun recordLaunch(packageName: String) = update { db ->
        val nextCount = (db.usageCounts[packageName] ?: 0) + 1
        db.copy(usageCounts = db.usageCounts + (packageName to nextCount))
    }

    fun toggleHomePackage(packageName: String, targetPage: Int = 0) = update { db ->
        if (db.lockDesktop) return@update db
        val removing = packageName in db.homePackages
        val next = if (removing) {
            db.homePackages - packageName
        } else {
            db.homePackages + packageName
        }
        val nextPlacements = if (removing) {
            db.freeformPlacements.filterNot { it.kind == HomeItemKind.APP && it.packageName == packageName }
        } else if (db.freeformPlacements.none { it.kind == HomeItemKind.APP && it.packageName == packageName }) {
            val cols = db.homeGridColumns.coerceIn(2, 10)
            val rows = db.homeGridRows.coerceIn(3, 12)
            val safePage = targetPage.coerceIn(0, (db.pageCount - 1).coerceAtLeast(0))
            val usedCells = db.freeformPlacements
                .filter { it.page == safePage && (it.kind == HomeItemKind.APP || it.kind == HomeItemKind.FOLDER) }
                .map { p ->
                    val c = (p.xFraction * cols).toInt().coerceIn(0, cols - 1)
                    val r = (p.yFraction * rows).toInt().coerceIn(0, rows - 1)
                    c to r
                }.toSet()
            var picked = 0 to 0
            outer@ for (r in 0 until rows) {
                for (c in 0 until cols) {
                    if ((c to r) !in usedCells) {
                        picked = c to r
                        break@outer
                    }
                }
            }
            db.freeformPlacements + LauncherHomePlacement(
                id = "app_$packageName",
                kind = HomeItemKind.APP,
                page = safePage,
                packageName = packageName,
                xFraction = picked.first.toFloat() / cols.toFloat(),
                yFraction = picked.second.toFloat() / rows.toFloat(),
                widthFraction = 1f / cols.toFloat(),
                heightFraction = 1f / rows.toFloat(),
            )
        } else {
            db.freeformPlacements
        }
        db.copy(homePackages = next, freeformPlacements = nextPlacements)
    }

    fun toggleDockPackage(packageName: String) = addOrReplaceDockPackage(packageName)

    fun addOrReplaceDockPackage(packageName: String) = update { db ->
        if (db.lockDesktop) return@update db
        val maxDockApps = (db.dockSlots.coerceAtLeast(1) * db.dockRows.coerceIn(1, 2))
        db.copy(dockPackages = LauncherCategoryEngine.addOrReplaceDockPackage(db.dockPackages, packageName, maxDockApps))
    }

    fun toggleHidden(packageName: String) = update { db ->
        val next = if (packageName in db.hiddenPackages) {
            db.hiddenPackages - packageName
        } else {
            db.hiddenPackages + packageName
        }
        db.copy(hiddenPackages = next)
    }

    fun setCustomLabel(packageName: String, label: String) = update { db ->
        val clean = label.trim()
        val next = if (clean.isEmpty()) db.customLabels - packageName else db.customLabels + (packageName to clean)
        db.copy(customLabels = next)
    }

    fun setCustomIcon(packageName: String, iconSpec: String?) = update { db ->
        val clean = iconSpec?.trim().orEmpty()
        val next = if (clean.isEmpty()) db.customIcons - packageName else db.customIcons + (packageName to clean)
        db.copy(customIcons = next)
    }

    fun setCategoryOverride(packageName: String, categoryId: String) = update { db ->
        db.copy(categoryOverrides = db.categoryOverrides + (packageName to categoryId))
    }

    fun addFolder(name: String, initialPkg: String? = null) = update { db ->
        val clean = name.trim().ifBlank { "Folder" }
        val folder = LauncherFolder(name = clean, packageNames = listOfNotNull(initialPkg))
        db.copy(folders = db.folders + folder)
    }

    fun addPackageToFolder(folderId: String, packageName: String) = update { db ->
        db.copy(
            folders = db.folders.map { f ->
                if (f.id == folderId && packageName !in f.packageNames) {
                    f.copy(packageNames = f.packageNames + packageName)
                } else {
                    f
                }
            },
        )
    }

    fun removePackageFromFolder(folderId: String, packageName: String) = update { db ->
        db.copy(
            folders = db.folders.map { f ->
                if (f.id == folderId) f.copy(packageNames = f.packageNames - packageName) else f
            },
        )
    }

    fun deleteFolder(folderId: String) = update { db ->
        db.copy(folders = db.folders.filterNot { it.id == folderId })
    }

    fun addCategory(label: String, rule: String) = update { db ->
        db.copy(categories = KrillionFilterMutations.addFilter(db.categories, label, rule))
    }

    fun updateCategory(id: String, label: String, rule: String) = update { db ->
        db.copy(categories = KrillionFilterMutations.updateFilter(db.categories, id, label, rule))
    }

    fun deleteCategory(id: String) = update { db ->
        db.copy(categories = KrillionFilterMutations.deleteFilter(db.categories, id))
    }

    fun moveCategory(id: String, delta: Int) = update { db ->
        db.copy(categories = KrillionFilterMutations.moveFilter(db.categories, id, delta))
    }

    fun resetCategories() = update { db -> db.copy(categories = defaultLauncherCategories()) }

    fun seedInitialHomeIfEmpty(availablePackages: List<String>) {
        if (_database.value.homePackages.isEmpty() && _database.value.dockPackages.isEmpty() && availablePackages.isNotEmpty()) {
            update { db ->
                val dock = availablePackages.take(db.dockSlots.coerceAtMost(5))
                val home = availablePackages.drop(dock.size).take(8)
                val placements = buildList {
                    home.forEachIndexed { idx, pkg ->
                        val cols = db.gridColumns.coerceAtLeast(4)
                        val col = idx % cols
                        val row = idx / cols
                        add(
                            LauncherHomePlacement(
                                id = "app_$pkg",
                                kind = HomeItemKind.APP,
                                page = 0,
                                packageName = pkg,
                                xFraction = (0.04f + col * (0.92f / cols)).coerceIn(0f, 0.85f),
                                yFraction = (0.58f + row * 0.14f).coerceIn(0.05f, 0.85f),
                                widthFraction = 0.20f,
                                heightFraction = 0.12f,
                            ),
                        )
                    }
                }
                db.copy(dockPackages = dock, homePackages = home, freeformPlacements = placements)
            }
        } else if (_database.value.freeformPlacements.isEmpty()) {
            update { db ->
                val seeded = buildList {
                    db.homePackages.forEachIndexed { idx, pkg ->
                        val cols = db.gridColumns.coerceAtLeast(4)
                        val col = idx % cols
                        val row = idx / cols
                        add(
                            LauncherHomePlacement(
                                id = "app_$pkg",
                                kind = HomeItemKind.APP,
                                page = 0,
                                packageName = pkg,
                                xFraction = (0.04f + col * (0.92f / cols)).coerceIn(0f, 0.85f),
                                yFraction = (0.58f + row * 0.14f).coerceIn(0.05f, 0.85f),
                                widthFraction = 0.20f,
                                heightFraction = 0.12f,
                            ),
                        )
                    }
                }
                db.copy(freeformPlacements = seeded)
            }
        }
    }

    fun exportJson(): String = LauncherJsonCodec.encode(_database.value)

    fun importJson(raw: String): Boolean {
        val parsed = LauncherJsonCodec.decode(raw) ?: return false
        _database.value = parsed
        AtomicFileStore.writeTextAtomic(file, LauncherJsonCodec.encode(parsed))
        return true
    }

    private fun update(transform: (LauncherDatabase) -> LauncherDatabase) {
        val next = transform(_database.value)
        _database.value = next
        AtomicFileStore.writeTextAtomic(file, LauncherJsonCodec.encode(next))
    }

    private fun loadInitial(): LauncherDatabase {
        val raw = AtomicFileStore.readTextOrNull(file).orEmpty()
        val decoded = LauncherJsonCodec.decode(raw) ?: LauncherDatabase()
        return decoded.copy(
            showClockWidget = false,
            freeformPlacements = decoded.freeformPlacements.filterNot { it.kind == HomeItemKind.CLOCK },
        )
    }
}
