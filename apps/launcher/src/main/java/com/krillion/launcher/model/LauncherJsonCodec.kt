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
        append(",\"iconSizeDp\":").append(db.iconSizeDp)
        append(",\"dockSlots\":").append(db.dockSlots)
        append(",\"showHomeLabels\":").append(db.showHomeLabels)
        append(",\"showDrawerLabels\":").append(db.showDrawerLabels)
        append(",\"lockDesktop\":").append(db.lockDesktop)
        append(",\"homePackages\":"); KrillionJson.appendStringList(this, db.homePackages)
        append(",\"dockPackages\":"); KrillionJson.appendStringList(this, db.dockPackages)
        append(",\"hiddenPackages\":"); KrillionJson.appendStringList(this, db.hiddenPackages)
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
            LauncherDatabase(
                homeLayout = enumOrDefault(root["homeLayout"], HomeLayoutMode.SMART_ERGONOMIC),
                iconShape = enumOrDefault(root["iconShape"], IconShapeMode.SQUIRCLE),
                drawerSort = enumOrDefault(root["drawerSort"], DrawerSortMode.ALPHA_ASC),
                gridColumns = ((root["gridColumns"] as? Number)?.toInt() ?: 4).coerceIn(3, 7),
                iconSizeDp = ((root["iconSizeDp"] as? Number)?.toInt() ?: 52).coerceIn(36, 72),
                dockSlots = ((root["dockSlots"] as? Number)?.toInt() ?: 5).coerceIn(0, 6),
                showHomeLabels = (root["showHomeLabels"] as? Boolean) ?: true,
                showDrawerLabels = (root["showDrawerLabels"] as? Boolean) ?: true,
                lockDesktop = (root["lockDesktop"] as? Boolean) ?: false,
                homePackages = (root["homePackages"] as? List<*>)?.mapNotNull { it as? String }.orEmpty(),
                dockPackages = (root["dockPackages"] as? List<*>)?.mapNotNull { it as? String }.orEmpty(),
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
