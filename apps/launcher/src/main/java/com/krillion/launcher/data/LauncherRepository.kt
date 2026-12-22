package com.krillion.launcher.data

import android.content.Context
import com.krillion.core.common.AtomicFileStore
import com.krillion.core.common.KrillionFilterMutations
import com.krillion.launcher.model.DrawerSortMode
import com.krillion.launcher.model.GestureAction
import com.krillion.launcher.model.HomeLayoutMode
import com.krillion.launcher.model.IconShapeMode
import com.krillion.launcher.model.LauncherDatabase
import com.krillion.launcher.model.LauncherFolder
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
    fun setDockSlots(slots: Int) = update { it.copy(dockSlots = slots.coerceIn(0, 6)) }
    fun setShowHomeLabels(show: Boolean) = update { it.copy(showHomeLabels = show) }
    fun setShowDrawerLabels(show: Boolean) = update { it.copy(showDrawerLabels = show) }
    fun setLockDesktop(lock: Boolean) = update { it.copy(lockDesktop = lock) }

    fun setSwipeUp(action: GestureAction) = update { it.copy(gestures = it.gestures.copy(swipeUp = action)) }
    fun setSwipeDown(action: GestureAction) = update { it.copy(gestures = it.gestures.copy(swipeDown = action)) }
    fun setDoubleTap(action: GestureAction) = update { it.copy(gestures = it.gestures.copy(doubleTap = action)) }

    fun recordLaunch(packageName: String) = update { db ->
        val nextCount = (db.usageCounts[packageName] ?: 0) + 1
        db.copy(usageCounts = db.usageCounts + (packageName to nextCount))
    }

    fun toggleHomePackage(packageName: String) = update { db ->
        if (db.lockDesktop) return@update db
        val next = if (packageName in db.homePackages) {
            db.homePackages - packageName
        } else {
            db.homePackages + packageName
        }
        db.copy(homePackages = next)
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
                db.copy(dockPackages = dock, homePackages = home)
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
