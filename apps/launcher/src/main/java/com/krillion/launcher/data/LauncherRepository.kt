package com.krillion.launcher.data

import android.content.Context
import com.krillion.core.common.AtomicFileStore
import com.krillion.core.common.KrillionFilterMutations
import com.krillion.launcher.model.DrawerSortMode
import com.krillion.launcher.model.GestureAction
import com.krillion.launcher.model.HomeItemKind
import com.krillion.launcher.model.HomeLayoutMode
import com.krillion.launcher.model.IconShapeMode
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

    fun movePlacement(id: String, xFraction: Float, yFraction: Float) = update { db ->
        if (db.lockDesktop) return@update db
        db.copy(
            freeformPlacements = db.freeformPlacements.map { p ->
                if (p.id == id) {
                    p.copy(
                        xFraction = xFraction.coerceIn(0f, 0.92f),
                        yFraction = yFraction.coerceIn(0f, 0.92f),
                    )
                } else {
                    p
                }
            },
        )
    }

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

    fun toggleHomePackage(packageName: String) = update { db ->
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
            val count = db.freeformPlacements.count { it.kind == HomeItemKind.APP && it.page == 0 }
            val col = count % db.gridColumns.coerceAtLeast(3)
            val row = count / db.gridColumns.coerceAtLeast(3)
            db.freeformPlacements + LauncherHomePlacement(
                id = "app_$packageName",
                kind = HomeItemKind.APP,
                page = 0,
                packageName = packageName,
                xFraction = (0.04f + col * (0.90f / db.gridColumns.coerceAtLeast(3))).coerceIn(0f, 0.85f),
                yFraction = (0.28f + row * 0.14f).coerceIn(0.05f, 0.85f),
                widthFraction = 0.20f,
                heightFraction = 0.12f,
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
