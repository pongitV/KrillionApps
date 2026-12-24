package com.krillion.launcher.model

import com.krillion.core.common.KrillionFilterJson
import com.krillion.core.common.KrillionJson

/**
 * Serializador JSON puro para backup e restauração completa do layout do Krillion Launcher.
 */
object LauncherJsonCodec {
    fun encode(db: LauncherDatabase): String = buildString {
        append("{\"homeLayout\":"); KrillionJson.appendQuoted(this, db.homeLayout.name)
        append(",\"iconShape\":"); KrillionJson.appendQuoted(this, db.iconShape.name)
        append(",\"drawerSort\":"); KrillionJson.appendQuoted(this, db.drawerSort.name)
        append(",\"gridColumns\":").append(db.gridColumns)
        append(",\"homeGridColumns\":").append(db.homeGridColumns)
        append(",\"homeGridRows\":").append(db.homeGridRows)
        append(",\"snapToGrid\":").append(db.snapToGrid)
        append(",\"iconSizeDp\":").append(db.iconSizeDp)
        append(",\"dockSlots\":").append(db.dockSlots)
        append(",\"dockRows\":").append(db.dockRows)
        append(",\"pageCount\":").append(db.pageCount)
        append(",\"showClockWidget\":").append(db.showClockWidget)
        append(",\"showDrawerSuggestions\":").append(db.showDrawerSuggestions)
        append(",\"showDock\":").append(db.showDock)
        append(",\"showDockBackground\":").append(db.showDockBackground)
        append(",\"showHomeLabels\":").append(db.showHomeLabels)
        append(",\"showDrawerLabels\":").append(db.showDrawerLabels)
        append(",\"lockDesktop\":").append(db.lockDesktop)
        append(",\"homePackages\":"); KrillionJson.appendStringList(this, db.homePackages)
        append(",\"dockPackages\":"); KrillionJson.appendStringList(this, db.dockPackages)
        append(",\"drawerCustomOrder\":"); KrillionJson.appendStringList(this, db.drawerCustomOrder)
        append(",\"freeformPlacements\":[")
        db.freeformPlacements.forEachIndexed { idx, p ->
            if (idx > 0) append(',')
            append("{\"id\":"); KrillionJson.appendQuoted(this, p.id)
            append(",\"kind\":"); KrillionJson.appendQuoted(this, p.kind.name)
            append(",\"page\":").append(p.page)
            append(",\"packageName\":"); KrillionJson.appendQuoted(this, p.packageName)
            append(",\"folderId\":"); KrillionJson.appendQuoted(this, p.folderId)
            append(",\"appWidgetId\":").append(p.appWidgetId)
            append(",\"xFraction\":").append(p.xFraction)
            append(",\"yFraction\":").append(p.yFraction)
            append(",\"widthFraction\":").append(p.widthFraction)
            append(",\"heightFraction\":").append(p.heightFraction)
            append('}')
        }
        append("],\"hiddenPackages\":"); KrillionJson.appendStringList(this, db.hiddenPackages)
        append(",\"folders\":[")
        db.folders.forEachIndexed { idx, f ->
            if (idx > 0) append(',')
            append("{\"id\":"); KrillionJson.appendQuoted(this, f.id)
            append(",\"name\":"); KrillionJson.appendQuoted(this, f.name)
            append(",\"packageNames\":"); KrillionJson.appendStringList(this, f.packageNames)
            append('}')
        }
        append("],\"customLabels\":{")
        db.customLabels.entries.forEachIndexed { idx, (k, v) ->
            if (idx > 0) append(',')
            KrillionJson.appendQuoted(this, k); append(':'); KrillionJson.appendQuoted(this, v)
        }
        append("},\"categoryOverrides\":{")
        db.categoryOverrides.entries.forEachIndexed { idx, (k, v) ->
            if (idx > 0) append(',')
            KrillionJson.appendQuoted(this, k); append(':'); KrillionJson.appendQuoted(this, v)
        }
        append("},\"usageCounts\":{")
        db.usageCounts.entries.forEachIndexed { idx, (k, v) ->
            if (idx > 0) append(',')
            KrillionJson.appendQuoted(this, k); append(':').append(v)
        }
        append("},\"categories\":"); KrillionFilterJson.appendFilterList(this, db.categories)
        append(",\"gestures\":{\"swipeUp\":"); KrillionJson.appendQuoted(this, db.gestures.swipeUp.name)
        append(",\"swipeDown\":"); KrillionJson.appendQuoted(this, db.gestures.swipeDown.name)
        append(",\"doubleTap\":"); KrillionJson.appendQuoted(this, db.gestures.doubleTap.name)
        append("}}")
    }

    fun decode(raw: String): LauncherDatabase? {
        if (raw.isBlank()) return null
        return runCatching {
            val root = KrillionJson.parseObject(raw) ?: return null
            val gObj = root["gestures"] as? Map<*, *>
            val folders = (root["folders"] as? List<*>)?.mapNotNull { entry ->
                val o = entry as? Map<*, *> ?: return@mapNotNull null
                val id = (o["id"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                LauncherFolder(
                    id = id,
                    name = (o["name"] as? String).orEmpty().ifBlank { "Folder" },
                    packageNames = (o["packageNames"] as? List<*>)?.mapNotNull { it as? String }.orEmpty(),
                )
            }.orEmpty()
            val categories = if (root.containsKey("categories")) {
                KrillionFilterJson.parseFilterList(root["categories"]).ifEmpty { defaultLauncherCategories() }
            } else {
                defaultLauncherCategories()
            }
            val placements = (root["freeformPlacements"] as? List<*>)?.mapNotNull { entry ->
                val o = entry as? Map<*, *> ?: return@mapNotNull null
                val id = (o["id"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                LauncherHomePlacement(
                    id = id,
                    kind = enumOrDefault(o["kind"], HomeItemKind.APP),
                    page = ((o["page"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
                    packageName = (o["packageName"] as? String).orEmpty(),
                    folderId = (o["folderId"] as? String).orEmpty(),
                    appWidgetId = (o["appWidgetId"] as? Number)?.toInt() ?: -1,
                    xFraction = ((o["xFraction"] as? Number)?.toFloat() ?: 0.08f).coerceIn(0f, 0.94f),
                    yFraction = ((o["yFraction"] as? Number)?.toFloat() ?: 0.12f).coerceIn(0f, 0.94f),
                    widthFraction = ((o["widthFraction"] as? Number)?.toFloat() ?: 0.22f).coerceIn(0.10f, 1f),
                    heightFraction = ((o["heightFraction"] as? Number)?.toFloat() ?: 0.12f).coerceIn(0.06f, 0.9f),
                )
            }.orEmpty().filterNot { it.kind == HomeItemKind.CLOCK }
            LauncherDatabase(
                homeLayout = enumOrDefault(root["homeLayout"], HomeLayoutMode.FREEFORM_MILLIMETRIC),
                iconShape = enumOrDefault(root["iconShape"], IconShapeMode.SQUIRCLE),
                drawerSort = enumOrDefault(root["drawerSort"], DrawerSortMode.ALPHA_ASC),
                gridColumns = ((root["gridColumns"] as? Number)?.toInt() ?: 4).coerceIn(3, 7),
                homeGridColumns = ((root["homeGridColumns"] as? Number)?.toInt() ?: 4).coerceIn(2, 10),
                homeGridRows = ((root["homeGridRows"] as? Number)?.toInt() ?: 6).coerceIn(3, 12),
                snapToGrid = (root["snapToGrid"] as? Boolean) ?: true,
                iconSizeDp = ((root["iconSizeDp"] as? Number)?.toInt() ?: 52).coerceIn(36, 72),
                dockSlots = ((root["dockSlots"] as? Number)?.toInt() ?: 5).coerceIn(0, 7),
                dockRows = ((root["dockRows"] as? Number)?.toInt() ?: 1).coerceIn(1, 2),
                pageCount = ((root["pageCount"] as? Number)?.toInt() ?: 2).coerceIn(1, 8),
                showClockWidget = false,
                showDrawerSuggestions = (root["showDrawerSuggestions"] as? Boolean) ?: true,
                showDock = (root["showDock"] as? Boolean) ?: true,
                showDockBackground = (root["showDockBackground"] as? Boolean) ?: true,
                showHomeLabels = (root["showHomeLabels"] as? Boolean) ?: true,
                showDrawerLabels = (root["showDrawerLabels"] as? Boolean) ?: true,
                lockDesktop = (root["lockDesktop"] as? Boolean) ?: false,
                homePackages = (root["homePackages"] as? List<*>)?.mapNotNull { it as? String }.orEmpty(),
                dockPackages = (root["dockPackages"] as? List<*>)?.mapNotNull { it as? String }.orEmpty(),
                drawerCustomOrder = (root["drawerCustomOrder"] as? List<*>)?.mapNotNull { it as? String }.orEmpty(),
                freeformPlacements = placements,
                folders = folders,
                hiddenPackages = (root["hiddenPackages"] as? List<*>)?.mapNotNull { it as? String }.orEmpty(),
                customLabels = parseStringMap(root["customLabels"]),
                categoryOverrides = parseStringMap(root["categoryOverrides"]),
                usageCounts = parseIntMap(root["usageCounts"]),
                categories = categories,
                gestures = LauncherGestureConfig(
                    swipeUp = enumOrDefault(gObj?.get("swipeUp"), GestureAction.OPEN_DRAWER),
                    swipeDown = enumOrDefault(gObj?.get("swipeDown"), GestureAction.EXPAND_NOTIFICATIONS),
                    doubleTap = enumOrDefault(gObj?.get("doubleTap"), GestureAction.OPEN_SEARCH),
                ),
            )
        }.getOrNull()
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(value: Any?, fallback: T): T =
        runCatching { enumValueOf<T>((value as? String).orEmpty()) }.getOrDefault(fallback)

    private fun parseStringMap(raw: Any?): Map<String, String> = buildMap {
        (raw as? Map<*, *>)?.forEach { (k, v) ->
            val ks = k as? String ?: return@forEach
            val vs = v as? String ?: return@forEach
            if (vs.isNotBlank()) put(ks, vs)
        }
    }

    private fun parseIntMap(raw: Any?): Map<String, Int> = buildMap {
        (raw as? Map<*, *>)?.forEach { (k, v) ->
            val ks = k as? String ?: return@forEach
            val vi = (v as? Number)?.toInt() ?: return@forEach
            put(ks, vi)
        }
    }
}
