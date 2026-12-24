package com.krillion.launcher.data

import android.content.Context
import com.krillion.core.common.AtomicFileStore
import com.krillion.core.common.KrillionFilterMutations
import com.krillion.launcher.model.DrawerSortMode
import com.krillion.launcher.model.GestureAction
import com.krillion.launcher.model.HomeItemKind
import com.krillion.launcher.model.HomeLayoutMode
import com.krillion.launcher.model.IconShapeMode
import com.krillion.launcher.model.LauncherCategoryEngine
import com.krillion.launcher.model.LauncherDatabase
import com.krillion.launcher.model.LauncherFolder
import com.krillion.launcher.model.LauncherHomePlacement
import com.krillion.launcher.model.LauncherJsonCodec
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
    fun setHomeGridColumns(cols: Int) = update { it.copy(homeGridColumns = cols.coerceIn(2, 10)) }
    fun setHomeGridRows(rows: Int) = update { it.copy(homeGridRows = rows.coerceIn(3, 12)) }
    fun setSnapToGrid(snap: Boolean) = update { it.copy(snapToGrid = snap) }
    fun setIconSizeDp(dp: Int) = update { it.copy(iconSizeDp = dp.coerceIn(36, 72)) }
    fun setDockSlots(slots: Int) = update { it.copy(dockSlots = slots.coerceIn(0, 7)) }
    fun setPageCount(count: Int) = update { it.copy(pageCount = count.coerceIn(1, 8)) }
    fun setShowClockWidget(show: Boolean) = update { db ->
        val nextPlacements = if (show && db.freeformPlacements.none { it.kind == HomeItemKind.CLOCK }) {
            db.freeformPlacements + LauncherHomePlacement(
                id = "builtin_clock",
                kind = HomeItemKind.CLOCK,
                page = 0,
                xFraction = 0.06f,
                yFraction = 0.05f,
                widthFraction = 0.62f,
                heightFraction = 0.14f,
            )
        } else {
            db.freeformPlacements
        }
        db.copy(showClockWidget = show, freeformPlacements = nextPlacements)
    }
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
        val isGridSnap = snap && (source.kind == HomeItemKind.APP || source.kind == HomeItemKind.FOLDER)
        val (targetX, targetY) = if (isGridSnap) {
            LauncherCategoryEngine.snapToHomeGrid(xFraction, yFraction, db.homeGridColumns, db.homeGridRows)
        } else {
            xFraction.coerceIn(0f, 0.92f) to yFraction.coerceIn(0f, 0.92f)
        }
        val occupant = if (isGridSnap) {
            db.freeformPlacements.firstOrNull { p ->
                p.id != source.id &&
                    p.page == source.page &&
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
        val hideClock = removed?.kind == HomeItemKind.CLOCK
        val nextHomePkgs = if (removed?.kind == HomeItemKind.APP && removed.packageName.isNotBlank()) {
            db.homePackages - removed.packageName
        } else {
            db.homePackages
        }
        db.copy(
            showClockWidget = if (hideClock) false else db.showClockWidget,
            homePackages = nextHomePkgs,
            freeformPlacements = db.freeformPlacements.filterNot { it.id == id },
        )
    }

    fun addWidgetPlacement(page: Int, appWidgetId: Int) = update { db ->
        if (db.lockDesktop) return@update db
        val placement = LauncherHomePlacement(
            id = "widget_$appWidgetId",
            kind = HomeItemKind.WIDGET,
            page = page.coerceIn(0, (db.pageCount - 1).coerceAtLeast(0)),
            appWidgetId = appWidgetId,
            xFraction = 0.06f,
            yFraction = 0.24f,
            widthFraction = 0.88f,
            heightFraction = 0.24f,
        )
        db.copy(freeformPlacements = db.freeformPlacements + placement)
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
            var picked = 0 to 1
            outer@ for (r in 0 until rows) {
                for (c in 0 until cols) {
                    if (safePage == 0 && db.showClockWidget && r == 0) continue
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

    fun toggleDockPackage(packageName: String) = update { db ->
        if (db.lockDesktop) return@update db
        val next = if (packageName in db.dockPackages) {
            db.dockPackages - packageName
        } else {
            (db.dockPackages + packageName).take(db.dockSlots.coerceAtLeast(1))
        }
        db.copy(dockPackages = next)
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
                    if (db.showClockWidget) {
                        add(
                            LauncherHomePlacement(
                                id = "builtin_clock",
                                kind = HomeItemKind.CLOCK,
                                page = 0,
                                xFraction = 0.06f,
                                yFraction = 0.05f,
                                widthFraction = 0.62f,
                                heightFraction = 0.14f,
                            ),
                        )
                    }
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
                    if (db.showClockWidget) {
                        add(
                            LauncherHomePlacement(
                                id = "builtin_clock",
                                kind = HomeItemKind.CLOCK,
                                page = 0,
                                xFraction = 0.06f,
                                yFraction = 0.05f,
                                widthFraction = 0.62f,
                                heightFraction = 0.14f,
                            ),
                        )
                    }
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
        return LauncherJsonCodec.decode(raw) ?: LauncherDatabase()
    }
}
