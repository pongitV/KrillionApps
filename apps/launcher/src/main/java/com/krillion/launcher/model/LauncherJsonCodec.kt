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
        append(",\"snapWidgetsToCenter\":").append(db.snapWidgetsToCenter)
        append(",\"iconSizeDp\":").append(db.iconSizeDp)
        append(",\"dockSlots\":").append(db.dockSlots)
        append(",\"dockRows\":").append(db.dockRows)
        append(",\"pageCount\":").append(db.pageCount)
        append(",\"showClockWidget\":").append(db.showClockWidget)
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
            p.freePosition?.let { fp -> append(",\"freePosition\":").append(fp) }
            append(",\"zLayer\":").append(p.zLayer)
            p.customIconSizeDp?.let { sz -> append(",\"customIconSizeDp\":").append(sz) }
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
        append("},\"customIcons\":{")
        db.customIcons.entries.forEachIndexed { idx, (k, v) ->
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
        append("},\"gesturesMigratedV2\":").append(db.gesturesMigratedV2)
        val a = db.appearance
        append(",\"appearance\":{\"homeIconSizeDp\":").append(a.homeIconSizeDp)
        append(",\"drawerIconSizeDp\":").append(a.drawerIconSizeDp)
        append(",\"dockIconSizeDp\":").append(a.dockIconSizeDp)
        append(",\"homeLabelSizeSp\":").append(a.homeLabelSizeSp)
        append(",\"drawerLabelSizeSp\":").append(a.drawerLabelSizeSp)
        append(",\"dockCornerRadiusDp\":").append(a.dockCornerRadiusDp)
        append(",\"showDockLabels\":").append(a.showDockLabels)
        append(",\"iconPaddingDp\":").append(a.iconPaddingDp)
        append(",\"accentColorHex\":"); KrillionJson.appendQuoted(this, a.accentColorHex)
        append(",\"homeLabelColorHex\":"); KrillionJson.appendQuoted(this, a.homeLabelColorHex)
        append(",\"drawerBgColorHex\":"); KrillionJson.appendQuoted(this, a.drawerBgColorHex)
        append(",\"drawerBgOpacityPct\":").append(a.drawerBgOpacityPct)
        append(",\"drawerLabelColorHex\":"); KrillionJson.appendQuoted(this, a.drawerLabelColorHex)
        append(",\"dockBgColorHex\":"); KrillionJson.appendQuoted(this, a.dockBgColorHex)
        append(",\"dockBgOpacityPct\":").append(a.dockBgOpacityPct)
        append(",\"folderBgColorHex\":"); KrillionJson.appendQuoted(this, a.folderBgColorHex)
        append(",\"folderBgOpacityPct\":").append(a.folderBgOpacityPct)
        append(",\"folderLabelColorHex\":"); KrillionJson.appendQuoted(this, a.folderLabelColorHex)
        append(",\"alphabetColorHex\":"); KrillionJson.appendQuoted(this, a.alphabetColorHex)
        append(",\"pageIndicatorColorHex\":"); KrillionJson.appendQuoted(this, a.pageIndicatorColorHex)
        val sc = db.searchConfig
        append("},\"searchConfig\":{\"searchWeb\":").append(sc.searchWeb)
        append(",\"searchApps\":").append(sc.searchApps)
        append(",\"searchMath\":").append(sc.searchMath)
        append(",\"searchContacts\":").append(sc.searchContacts)
        append(",\"searchFiles\":").append(sc.searchFiles)
        append(",\"searchMedia\":").append(sc.searchMedia)
        append(",\"searchCalendar\":").append(sc.searchCalendar)
        append(",\"searchSettings\":").append(sc.searchSettings)
        append("},\"widgetFeedPages\":{")
        db.widgetFeedPages.entries.forEachIndexed { idx, (pageIdx, cfg) ->
            if (idx > 0) append(',')
            KrillionJson.appendQuoted(this, pageIdx.toString())
            append(":{\"enabled\":").append(cfg.enabled)
            append(",\"bgMode\":"); KrillionJson.appendQuoted(this, cfg.bgMode.name)
            append(",\"customBgColorHex\":"); KrillionJson.appendQuoted(this, cfg.customBgColorHex)
            append(",\"canvasHeightMultiplier\":").append(cfg.canvasHeightMultiplier)
            append('}')
        }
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
                val kind = enumOrDefault(o["kind"], HomeItemKind.APP)
                val maxY = if (kind == HomeItemKind.WIDGET) 200.0f else 0.94f
                val maxH = if (kind == HomeItemKind.WIDGET) 1.5f else 0.9f
                LauncherHomePlacement(
                    id = id,
                    kind = kind,
                    page = ((o["page"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
                    packageName = (o["packageName"] as? String).orEmpty(),
                    folderId = (o["folderId"] as? String).orEmpty(),
                    appWidgetId = (o["appWidgetId"] as? Number)?.toInt() ?: -1,
                    xFraction = ((o["xFraction"] as? Number)?.toFloat() ?: 0.08f).coerceIn(0f, 0.94f),
                    yFraction = ((o["yFraction"] as? Number)?.toFloat() ?: 0.12f).coerceIn(0f, maxY),
                    widthFraction = ((o["widthFraction"] as? Number)?.toFloat() ?: 0.22f).coerceIn(0.10f, 1f),
                    heightFraction = ((o["heightFraction"] as? Number)?.toFloat() ?: 0.12f).coerceIn(0.06f, maxH),
                    freePosition = o["freePosition"] as? Boolean,
                    zLayer = ((o["zLayer"] as? Number)?.toInt() ?: 0).coerceIn(-20, 20),
                    customIconSizeDp = (o["customIconSizeDp"] as? Number)?.toInt()?.coerceIn(24, 128),
                )
            }.orEmpty().filterNot { it.kind == HomeItemKind.CLOCK }
            val legacyIconSize = ((root["iconSizeDp"] as? Number)?.toInt() ?: 52).coerceIn(28, 88)
            val aObj = root["appearance"] as? Map<*, *>
            val appearance = LauncherAppearanceConfig(
                homeIconSizeDp = ((aObj?.get("homeIconSizeDp") as? Number)?.toInt() ?: legacyIconSize).coerceIn(28, 88),
                drawerIconSizeDp = ((aObj?.get("drawerIconSizeDp") as? Number)?.toInt() ?: legacyIconSize).coerceIn(28, 88),
                dockIconSizeDp = ((aObj?.get("dockIconSizeDp") as? Number)?.toInt() ?: (legacyIconSize - 4).coerceAtLeast(28)).coerceIn(28, 80),
                homeLabelSizeSp = ((aObj?.get("homeLabelSizeSp") as? Number)?.toInt() ?: 12).coerceIn(8, 20),
                drawerLabelSizeSp = ((aObj?.get("drawerLabelSizeSp") as? Number)?.toInt() ?: 12).coerceIn(8, 20),
                dockCornerRadiusDp = ((aObj?.get("dockCornerRadiusDp") as? Number)?.toInt() ?: 24).coerceIn(0, 36),
                showDockLabels = (aObj?.get("showDockLabels") as? Boolean) ?: false,
                iconPaddingDp = ((aObj?.get("iconPaddingDp") as? Number)?.toInt() ?: 4).coerceIn(0, 16),
                accentColorHex = parseHexOrEmpty(aObj?.get("accentColorHex")),
                homeLabelColorHex = parseHexOrDefault(aObj?.get("homeLabelColorHex"), "#FFFFFF"),
                drawerBgColorHex = parseHexOrEmpty(aObj?.get("drawerBgColorHex")),
                drawerBgOpacityPct = ((aObj?.get("drawerBgOpacityPct") as? Number)?.toInt() ?: 100).coerceIn(0, 100),
                drawerLabelColorHex = parseHexOrEmpty(aObj?.get("drawerLabelColorHex")),
                dockBgColorHex = parseHexOrEmpty(aObj?.get("dockBgColorHex")),
                dockBgOpacityPct = ((aObj?.get("dockBgOpacityPct") as? Number)?.toInt() ?: 72).coerceIn(0, 100),
                folderBgColorHex = parseHexOrEmpty(aObj?.get("folderBgColorHex")),
                folderBgOpacityPct = ((aObj?.get("folderBgOpacityPct") as? Number)?.toInt() ?: 82).coerceIn(0, 100),
                folderLabelColorHex = parseHexOrDefault(aObj?.get("folderLabelColorHex"), "#FFFFFF"),
                alphabetColorHex = parseHexOrEmpty(aObj?.get("alphabetColorHex")),
                pageIndicatorColorHex = parseHexOrDefault(aObj?.get("pageIndicatorColorHex"), "#FFFFFF"),
            )
            LauncherDatabase(
                homeLayout = enumOrDefault(root["homeLayout"], HomeLayoutMode.FREEFORM_MILLIMETRIC),
                iconShape = enumOrDefault(root["iconShape"], IconShapeMode.SQUIRCLE),
                drawerSort = enumOrDefault(root["drawerSort"], DrawerSortMode.ALPHA_ASC),
                gridColumns = ((root["gridColumns"] as? Number)?.toInt() ?: 4).coerceIn(3, 7),
                homeGridColumns = ((root["homeGridColumns"] as? Number)?.toInt() ?: 4).coerceIn(2, 10),
                homeGridRows = ((root["homeGridRows"] as? Number)?.toInt() ?: 6).coerceIn(3, 12),
                snapToGrid = (root["snapToGrid"] as? Boolean) ?: true,
                snapWidgetsToCenter = (root["snapWidgetsToCenter"] as? Boolean) ?: true,
                iconSizeDp = appearance.homeIconSizeDp,
                dockSlots = ((root["dockSlots"] as? Number)?.toInt() ?: 5).coerceIn(0, 7),
                dockRows = ((root["dockRows"] as? Number)?.toInt() ?: 1).coerceIn(1, 2),
                pageCount = ((root["pageCount"] as? Number)?.toInt() ?: 2).coerceIn(1, 8),
                showClockWidget = false,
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
                customIcons = parseStringMap(root["customIcons"]),
                categoryOverrides = parseStringMap(root["categoryOverrides"]),
                usageCounts = parseIntMap(root["usageCounts"]),
                categories = categories,
                gestures = run {
                    val migratedV2 = (root["gesturesMigratedV2"] as? Boolean) ?: false
                    val rawSwipeDown = enumOrDefault(gObj?.get("swipeDown"), GestureAction.OPEN_SEARCH)
                    val resolvedSwipeDown = if (!migratedV2 && rawSwipeDown == GestureAction.EXPAND_NOTIFICATIONS) {
                        GestureAction.OPEN_SEARCH
                    } else {
                        rawSwipeDown
                    }
                    LauncherGestureConfig(
                        swipeUp = enumOrDefault(gObj?.get("swipeUp"), GestureAction.OPEN_DRAWER),
                        swipeDown = resolvedSwipeDown,
                        doubleTap = enumOrDefault(gObj?.get("doubleTap"), GestureAction.OPEN_SEARCH),
                    )
                },
                gesturesMigratedV2 = true,
                appearance = appearance,
                searchConfig = run {
                    val sObj = root["searchConfig"] as? Map<*, *>
                    LauncherSearchConfig(
                        searchWeb = (sObj?.get("searchWeb") as? Boolean) ?: true,
                        searchApps = (sObj?.get("searchApps") as? Boolean) ?: true,
                        searchMath = (sObj?.get("searchMath") as? Boolean) ?: true,
                        searchContacts = (sObj?.get("searchContacts") as? Boolean) ?: true,
                        searchFiles = (sObj?.get("searchFiles") as? Boolean) ?: true,
                        searchMedia = (sObj?.get("searchMedia") as? Boolean) ?: true,
                        searchCalendar = (sObj?.get("searchCalendar") as? Boolean) ?: true,
                        searchSettings = (sObj?.get("searchSettings") as? Boolean) ?: true,
                    )
                },
                widgetFeedPages = buildMap {
                    val wfObj = root["widgetFeedPages"] as? Map<*, *> ?: return@buildMap
                    wfObj.forEach { (k, v) ->
                        val pageIdx = (k as? String)?.toIntOrNull() ?: return@forEach
                        if (pageIdx < 0) return@forEach
                        val o = v as? Map<*, *> ?: return@forEach
                        put(
                            pageIdx,
                            LauncherWidgetFeedPageConfig(
                                enabled = (o["enabled"] as? Boolean) ?: false,
                                bgMode = enumOrDefault(o["bgMode"], WidgetFeedBgMode.SHRIMP_SEA),
                                customBgColorHex = parseHexOrDefault(o["customBgColorHex"], "#0B1018"),
                                canvasHeightMultiplier = ((o["canvasHeightMultiplier"] as? Number)?.toFloat() ?: 2.4f)
                                    .coerceIn(1.5f, 5.0f),
                            ),
                        )
                    }
                },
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

    private fun parseHexOrEmpty(raw: Any?): String {
        val str = raw as? String ?: return ""
        return LauncherColorUtils.normalizeHex(str).orEmpty()
    }

    private fun parseHexOrDefault(raw: Any?, fallback: String): String {
        val str = raw as? String ?: return fallback
        return LauncherColorUtils.normalizeHex(str) ?: fallback
    }
}
