package com.krillion.launcher

import com.krillion.launcher.data.LauncherUniversalSearchEngine
import com.krillion.launcher.data.UniversalFileCategory
import com.krillion.launcher.model.DrawerListEntry
import com.krillion.launcher.model.DrawerSortMode
import com.krillion.launcher.model.GestureAction
import com.krillion.launcher.model.HomeItemKind
import com.krillion.launcher.model.HomeLayoutMode
import com.krillion.launcher.model.IconShapeMode
import com.krillion.launcher.model.LauncherAppItem
import com.krillion.launcher.model.LauncherAppearanceConfig
import com.krillion.launcher.model.LauncherCategoryEngine
import com.krillion.launcher.model.LauncherColorUtils
import com.krillion.launcher.model.LauncherDatabase
import com.krillion.launcher.model.LauncherFolder
import com.krillion.launcher.model.LauncherGestureConfig
import com.krillion.launcher.model.LauncherHomePlacement
import com.krillion.launcher.model.LauncherJsonCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class LauncherEngineTest {
    @Test
    fun classifiesAppsAutomaticallyAndHonorsOverrides() {
        val music = LauncherAppItem("com.krillion.music", "Main", "Music")
        val phone = LauncherAppItem("com.krillion.phone", "Main", "Phone")
        val notes = LauncherAppItem("com.krillion.notes", "Main", "Notes")
        val sys = LauncherAppItem("com.krillion.files", "Main", "Files")
        val game = LauncherAppItem("com.example.supergame", "Main", "Arcade Game")

        assertEquals("media", LauncherCategoryEngine.classifyApp(music))
        assertEquals("communication", LauncherCategoryEngine.classifyApp(phone))
        assertEquals("productivity", LauncherCategoryEngine.classifyApp(notes))
        assertEquals("system", LauncherCategoryEngine.classifyApp(sys))
        assertEquals("games", LauncherCategoryEngine.classifyApp(game))
        assertEquals("utilities", LauncherCategoryEngine.classifyApp(music, mapOf(music.packageName to "utilities")))
    }

    @Test
    fun filtersSortsAndHidesAppsInDrawer() {
        val a = LauncherAppItem("pkg.a", "Main", "Alpha")
        val b = LauncherAppItem("pkg.b", "Main", "Beta")
        val c = LauncherAppItem("pkg.c", "Main", "Gamma")

        val list = LauncherCategoryEngine.filterAndSortDrawer(
            apps = listOf(a, b, c),
            categoryId = null,
            sortMode = DrawerSortMode.MOST_USED,
            hiddenPackages = setOf("pkg.c"),
            customLabels = mapOf("pkg.b" to "Zeta"),
            categoryOverrides = emptyMap(),
            usageCounts = mapOf("pkg.b" to 10, "pkg.a" to 2),
            query = "",
        )
        assertEquals(listOf("pkg.b", "pkg.a"), list.map { it.packageName })
    }

    @Test
    fun drawerSearchMatchesCustomLabelsAndPackagesButExcludesHiddenApps() {
        val results = LauncherCategoryEngine.filterAndSortDrawer(
            apps = listOf(
                LauncherAppItem("pkg.notes", "Main", "Notes"),
                LauncherAppItem("pkg.mail", "Main", "Inbox"),
                LauncherAppItem("pkg.hidden", "Main", "Mail"),
            ),
            categoryId = null,
            sortMode = DrawerSortMode.ALPHA_ASC,
            hiddenPackages = setOf("pkg.hidden"),
            customLabels = mapOf("pkg.notes" to "Mail drafts"),
            categoryOverrides = emptyMap(),
            usageCounts = emptyMap(),
            query = "MAIL",
        )
        assertEquals(listOf("pkg.mail", "pkg.notes"), results.map { it.packageName })
    }

    @Test
    fun evaluatesQuickMathSafely() {
        assertEquals("96", LauncherCategoryEngine.evaluateQuickMath("12 * 8"))
        assertEquals("14", LauncherCategoryEngine.evaluateQuickMath("2 + 3 * 4"))
        assertEquals("2.5", LauncherCategoryEngine.evaluateQuickMath("5 / 2"))
        assertNull(LauncherCategoryEngine.evaluateQuickMath("whatsapp"))
    }

    @Test
    fun jsonCodecRoundTripsFullLauncherDatabase() {
        val db = LauncherDatabase(
            homeLayout = HomeLayoutMode.GRID,
            iconShape = IconShapeMode.TEARDROP,
            drawerSort = DrawerSortMode.MOST_USED,
            gridColumns = 5,
            homeGridColumns = 6,
            homeGridRows = 8,
            snapToGrid = true,
            iconSizeDp = 48,
            dockSlots = 4,
            pageCount = 3,
            showClockWidget = false,
            showDock = true,
            showDockBackground = false,
            showHomeLabels = false,
            showDrawerLabels = true,
            lockDesktop = true,
            homePackages = listOf("com.krillion.music"),
            dockPackages = listOf("com.krillion.phone"),
            drawerCustomOrder = listOf("com.krillion.notes", "com.krillion.music"),
            freeformPlacements = listOf(
                LauncherHomePlacement(
                    id = "p1",
                    kind = HomeItemKind.APP,
                    page = 1,
                    packageName = "com.krillion.music",
                    xFraction = 0.33f,
                    yFraction = 0.44f,
                    widthFraction = 0.22f,
                    heightFraction = 0.12f,
                ),
            ),
            folders = listOf(LauncherFolder("f1", "Media", listOf("com.krillion.video"))),
            hiddenPackages = listOf("pkg.hidden"),
            customLabels = mapOf("com.krillion.music" to "Audio"),
            categoryOverrides = mapOf("com.krillion.music" to "media"),
            usageCounts = mapOf("com.krillion.music" to 7),
            gestures = LauncherGestureConfig(
                swipeUp = GestureAction.OPEN_DRAWER,
                swipeDown = GestureAction.OPEN_SEARCH,
                doubleTap = GestureAction.OPEN_SETTINGS,
            ),
        )
        val decoded = LauncherJsonCodec.decode(LauncherJsonCodec.encode(db))
        assertNotNull(decoded)
        assertEquals(HomeLayoutMode.GRID, decoded!!.homeLayout)
        assertEquals(IconShapeMode.TEARDROP, decoded.iconShape)
        assertEquals(5, decoded.gridColumns)
        assertEquals("Media", decoded.folders.first().name)
        assertEquals("Audio", decoded.customLabels["com.krillion.music"])
        assertEquals(7, decoded.usageCounts["com.krillion.music"])
        assertEquals(3, decoded.pageCount)
        assertEquals(false, decoded.showClockWidget)
        assertEquals(false, decoded.showDockBackground)
        assertEquals(1, decoded.freeformPlacements.size)
        assertEquals(0.33f, decoded.freeformPlacements.first().xFraction, 0.001f)
        assertEquals(6, decoded.homeGridColumns)
        assertEquals(8, decoded.homeGridRows)
        assertEquals(true, decoded.snapToGrid)
        assertEquals(listOf("com.krillion.notes", "com.krillion.music"), decoded.drawerCustomOrder)
    }

    @Test
    fun customDrawerOrderAndGridSnapWorkAccurately() {
        val a = LauncherAppItem("pkg.a", "Main", "Alpha")
        val b = LauncherAppItem("pkg.b", "Main", "Beta")
        val c = LauncherAppItem("pkg.c", "Main", "Charlie")
        val d = LauncherAppItem("pkg.d", "Main", "Delta")

        val customSorted = LauncherCategoryEngine.filterAndSortDrawer(
            apps = listOf(a, b, c, d),
            categoryId = null,
            sortMode = DrawerSortMode.CUSTOM,
            hiddenPackages = emptySet(),
            customLabels = emptyMap(),
            categoryOverrides = emptyMap(),
            usageCounts = emptyMap(),
            query = "",
            customOrder = listOf("pkg.c", "pkg.a"),
        )
        assertEquals(listOf("pkg.c", "pkg.a", "pkg.b", "pkg.d"), customSorted.map { it.packageName })

        val (sx, sy) = LauncherCategoryEngine.snapToHomeGrid(0.42f, 0.31f, columns = 5, rows = 7)
        assertEquals(0.40f, sx, 0.001f)
        assertEquals(2f / 7f, sy, 0.001f)
    }

    @Test
    fun jsonCodecRoundTripsLawnchairFieldsAndStripsLegacyClock() {
        val db = LauncherDatabase(
            dockRows = 2,
            showClockWidget = true,
            freeformPlacements = listOf(
                LauncherHomePlacement(
                    id = "builtin_clock",
                    kind = HomeItemKind.CLOCK,
                    page = 0,
                ),
                LauncherHomePlacement(
                    id = "app_music",
                    kind = HomeItemKind.APP,
                    page = 0,
                    packageName = "com.krillion.music",
                ),
            ),
        )
        val decoded = LauncherJsonCodec.decode(LauncherJsonCodec.encode(db))
        assertNotNull(decoded)
        assertEquals(2, decoded!!.dockRows)
        assertEquals(false, decoded.showClockWidget)
        assertEquals(1, decoded.freeformPlacements.size)
        assertEquals("app_music", decoded.freeformPlacements.first().id)
    }

    @Test
    fun niagaraAlphabetHelpersNormalizeAndComputeWave() {
        assertEquals('A', LauncherCategoryEngine.normalizeInitialBucket("Áudio"))
        assertEquals('C', LauncherCategoryEngine.normalizeInitialBucket("câmera"))
        assertEquals('#', LauncherCategoryEngine.normalizeInitialBucket("123App"))
        assertEquals('#', LauncherCategoryEngine.normalizeInitialBucket("  "))

        val apps = listOf(
            LauncherAppItem("p.1", "M", "1Password"),
            LauncherAppItem("p.a", "M", "Áudio"),
            LauncherAppItem("p.m", "M", "Music"),
            LauncherAppItem("p.z", "M", "Zoom"),
        )
        val index = LauncherCategoryEngine.buildDrawerAlphabetIndex(apps, mapOf("p.z" to "Zebra"))
        assertEquals(mapOf('#' to 0, 'A' to 1, 'M' to 2, 'Z' to 3), index)

        val alphabet = ('A'..'Z').toList() + '#'
        assertEquals(1, LauncherCategoryEngine.nearestAlphabetTargetIndex('A', index, alphabet))
        assertEquals(1, LauncherCategoryEngine.nearestAlphabetTargetIndex('B', index, alphabet))
        assertEquals(2, LauncherCategoryEngine.nearestAlphabetTargetIndex('L', index, alphabet))
        assertEquals(3, LauncherCategoryEngine.nearestAlphabetTargetIndex('W', index, alphabet))

        val peak = LauncherCategoryEngine.niagaraWaveIntensity(5, 5f)
        val nearLeft = LauncherCategoryEngine.niagaraWaveIntensity(4, 5f)
        val nearRight = LauncherCategoryEngine.niagaraWaveIntensity(6, 5f)
        val far = LauncherCategoryEngine.niagaraWaveIntensity(12, 5f)
        assertEquals(1f, peak, 0.0001f)
        assertEquals(nearLeft, nearRight, 0.0001f)
        assertEquals(true, nearLeft < peak && nearLeft > far)
        assertEquals(true, far < 0.05f)
    }

    @Test
    fun colorUtilsAndAppearanceConfigRoundTripAndLegacyFallback() {
        assertEquals("#FF6D1A", LauncherColorUtils.normalizeHex("ff6d1a"))
        assertEquals("#AABBCC", LauncherColorUtils.normalizeHex("#abc"))
        assertNull(LauncherColorUtils.normalizeHex("not-a-hex"))
        assertEquals(Triple(255, 109, 26), LauncherColorUtils.parseHexRgb("#FF6D1A"))
        assertEquals("#00FF80", LauncherColorUtils.toHexRgb(-4, 300, 128))
        assertEquals(true, LauncherColorUtils.isDarkRgb(10, 10, 10))
        assertEquals(false, LauncherColorUtils.isDarkRgb(245, 245, 245))

        val db = LauncherDatabase(
            appearance = LauncherAppearanceConfig(
                homeIconSizeDp = 64,
                drawerIconSizeDp = 46,
                dockIconSizeDp = 44,
                homeLabelSizeSp = 14,
                drawerLabelSizeSp = 13,
                dockCornerRadiusDp = 16,
                showDockLabels = true,
                iconPaddingDp = 8,
                accentColorHex = "#00C853",
                homeLabelColorHex = "#FFE082",
                drawerBgColorHex = "#0A0E14",
                drawerBgOpacityPct = 88,
                drawerLabelColorHex = "#E0F7FA",
                dockBgColorHex = "#101820",
                dockBgOpacityPct = 65,
                folderBgColorHex = "#1A237E",
                folderBgOpacityPct = 90,
                folderLabelColorHex = "#FFF8E1",
                alphabetColorHex = "#FF6D1A",
                pageIndicatorColorHex = "#64FFDA",
            ),
        )
        val decoded = LauncherJsonCodec.decode(LauncherJsonCodec.encode(db))
        assertNotNull(decoded)
        assertEquals(db.appearance, decoded!!.appearance)
        assertEquals(64, decoded.iconSizeDp)

        val legacy = LauncherJsonCodec.decode("{\"iconSizeDp\":60,\"dockSlots\":4}")
        assertNotNull(legacy)
        assertEquals(60, legacy!!.appearance.homeIconSizeDp)
        assertEquals(60, legacy.appearance.drawerIconSizeDp)
        assertEquals(56, legacy.appearance.dockIconSizeDp)
        assertEquals(100, legacy.appearance.drawerBgOpacityPct)
    }

    @Test
    fun reflowPlacementsAvoidsCollisionsSpillsOverflowAndProtectsWidgets() {
        val apps = (0 until 8).map { i ->
            val col = i % 4
            val row = i / 4
            LauncherHomePlacement(
                id = "app_$i",
                kind = HomeItemKind.APP,
                page = 0,
                packageName = "pkg.$i",
                xFraction = col / 4f,
                yFraction = row / 6f,
                widthFraction = 1f / 4f,
                heightFraction = 1f / 6f,
            )
        }
        val resized = LauncherCategoryEngine.reflowPlacementsForGrid(
            placements = apps,
            pageCount = 1,
            newCols = 3,
            newRows = 5,
        )
        assertEquals(1, resized.pageCount)
        assertEquals(8, resized.placements.size)
        val cells = resized.placements.map { Triple(it.page, (it.xFraction * 3f).toInt(), (it.yFraction * 5f).toInt()) }
        assertEquals(8, cells.toSet().size)
        resized.placements.forEach { p ->
            assertEquals(1f / 3f, p.widthFraction, 0.001f)
            assertEquals(1f / 5f, p.heightFraction, 0.001f)
        }

        // Overflow: 15 apps into 3x4 (12 slots) spills 3 apps onto page 1
        val manyApps = (0 until 15).map { i ->
            LauncherHomePlacement(
                id = "many_$i",
                kind = HomeItemKind.APP,
                page = 0,
                packageName = "many.$i",
                xFraction = (i % 5) / 5f,
                yFraction = (i / 5) / 6f,
            )
        }
        val spilled = LauncherCategoryEngine.reflowPlacementsForGrid(
            placements = manyApps,
            pageCount = 1,
            newCols = 3,
            newRows = 4,
        )
        assertEquals(2, spilled.pageCount)
        assertEquals(12, spilled.placements.count { it.page == 0 })
        assertEquals(3, spilled.placements.count { it.page == 1 })

        // Widget protection: apps avoid top widget cells and widget stays clamped
        val widget = LauncherHomePlacement(
            id = "w_1",
            kind = HomeItemKind.WIDGET,
            page = 0,
            appWidgetId = 42,
            xFraction = 0.0f,
            yFraction = 0.0f,
            widthFraction = 1.0f,
            heightFraction = 0.34f,
        )
        val topApp = LauncherHomePlacement(
            id = "top_app",
            kind = HomeItemKind.APP,
            page = 0,
            packageName = "pkg.top",
            xFraction = 0.25f,
            yFraction = 0.05f,
        )
        val withWidget = LauncherCategoryEngine.reflowPlacementsForGrid(
            placements = listOf(widget, topApp),
            pageCount = 1,
            newCols = 4,
            newRows = 6,
        )
        val outWidget = withWidget.placements.first { it.id == "w_1" }
        val outApp = withWidget.placements.first { it.id == "top_app" }
        assertEquals(0f, outWidget.xFraction, 0.001f)
        assertEquals(true, outApp.yFraction >= 2f / 6f - 0.001f)

        // Switching 4x6 -> 5x6 -> 4x5 preserves vertical row order (top row stays above bottom row)
        val rowA = (0 until 4).map { c ->
            LauncherHomePlacement(id = "top_$c", kind = HomeItemKind.APP, page = 0, packageName = "t.$c", xFraction = c / 4f, yFraction = 3f / 6f)
        }
        val rowB = (1 until 4).map { c ->
            LauncherHomePlacement(id = "bot_$c", kind = HomeItemKind.APP, page = 0, packageName = "b.$c", xFraction = c / 4f, yFraction = 4f / 6f)
        }
        val r56 = LauncherCategoryEngine.reflowPlacementsForGrid(rowA + rowB, 1, 5, 6)
        val r45 = LauncherCategoryEngine.reflowPlacementsForGrid(r56.placements, r56.pageCount, 4, 5)
        val maxTopY = r45.placements.filter { it.id.startsWith("top_") }.maxOf { it.yFraction }
        val minBotY = r45.placements.filter { it.id.startsWith("bot_") }.minOf { it.yFraction }
        assertEquals(true, maxTopY < minBotY)
    }

    @Test
    fun swapAndRemoveHomePagesPreserveItemsWithoutCollisions() {
        val placements = listOf(
            LauncherHomePlacement(id = "p0_a", kind = HomeItemKind.APP, page = 0, packageName = "a", xFraction = 0f, yFraction = 0f),
            LauncherHomePlacement(id = "p1_b", kind = HomeItemKind.APP, page = 1, packageName = "b", xFraction = 0f, yFraction = 0f),
            LauncherHomePlacement(id = "p2_c", kind = HomeItemKind.APP, page = 2, packageName = "c", xFraction = 0f, yFraction = 0f),
        )
        val swapped = LauncherCategoryEngine.swapHomePages(placements, pageA = 0, pageB = 1, pageCount = 3)
        assertEquals(1, swapped.first { it.id == "p0_a" }.page)
        assertEquals(0, swapped.first { it.id == "p1_b" }.page)
        assertEquals(2, swapped.first { it.id == "p2_c" }.page)

        // Remove empty middle page shifts page 2 -> 1
        val afterEmptyRemove = LauncherCategoryEngine.removeHomePage(
            placements = listOf(
                LauncherHomePlacement(id = "a", kind = HomeItemKind.APP, page = 0, packageName = "a"),
                LauncherHomePlacement(id = "c", kind = HomeItemKind.APP, page = 2, packageName = "c"),
            ),
            pageCount = 3,
            pageToRemove = 1,
            cols = 4,
            rows = 6,
        )
        assertEquals(2, afterEmptyRemove.pageCount)
        assertEquals(0, afterEmptyRemove.placements.first { it.id == "a" }.page)
        assertEquals(1, afterEmptyRemove.placements.first { it.id == "c" }.page)

        // Remove non-empty page migrates items onto fallbackPage with zero cell collisions
        val afterNonEmptyRemove = LauncherCategoryEngine.removeHomePage(
            placements = placements,
            pageCount = 3,
            pageToRemove = 1,
            cols = 4,
            rows = 6,
        )
        assertEquals(2, afterNonEmptyRemove.pageCount)
        assertEquals(1, afterNonEmptyRemove.placements.first { it.id == "p2_c" }.page)
        val page0Cells = afterNonEmptyRemove.placements
            .filter { it.page == 0 }
            .map { (it.xFraction * 4f).toInt() to (it.yFraction * 6f).toInt() }
        assertEquals(2, page0Cells.toSet().size)
    }

    @Test
    fun jsonCodecAndReflowPreserveFreePositionZLayerAndCustomIconSize() {
        val freeItem = LauncherHomePlacement(
            id = "free_1",
            kind = HomeItemKind.APP,
            page = 0,
            packageName = "pkg.free",
            xFraction = 0.37f,
            yFraction = 0.21f,
            freePosition = true,
            zLayer = 7,
            customIconSizeDp = 84,
        )
        val gridItem = LauncherHomePlacement(
            id = "grid_1",
            kind = HomeItemKind.APP,
            page = 0,
            packageName = "pkg.grid",
            xFraction = 0.50f,
            yFraction = 0.50f,
            freePosition = false,
            zLayer = -3,
            customIconSizeDp = null,
        )
        val db = LauncherDatabase(freeformPlacements = listOf(freeItem, gridItem))
        val decoded = LauncherJsonCodec.decode(LauncherJsonCodec.encode(db))
        assertNotNull(decoded)
        val decFree = decoded!!.freeformPlacements.first { it.id == "free_1" }
        val decGrid = decoded.freeformPlacements.first { it.id == "grid_1" }
        assertEquals(true, decFree.freePosition)
        assertEquals(7, decFree.zLayer)
        assertEquals(84, decFree.customIconSizeDp)
        assertEquals(false, decGrid.freePosition)
        assertEquals(-3, decGrid.zLayer)
        assertNull(decGrid.customIconSizeDp)

        val legacy = LauncherJsonCodec.decode("{\"freeformPlacements\":[{\"id\":\"old_1\",\"kind\":\"APP\",\"page\":0,\"packageName\":\"pkg.old\"}]}")
        assertNotNull(legacy)
        val oldItem = legacy!!.freeformPlacements.first()
        assertNull(oldItem.freePosition)
        assertEquals(0, oldItem.zLayer)
        assertNull(oldItem.customIconSizeDp)

        val reflowed = LauncherCategoryEngine.reflowPlacementsForGrid(
            placements = listOf(freeItem, gridItem),
            pageCount = 1,
            newCols = 3,
            newRows = 5,
        )
        val refFree = reflowed.placements.first { it.id == "free_1" }
        val refGrid = reflowed.placements.first { it.id == "grid_1" }
        assertEquals(0.37f, refFree.xFraction, 0.0001f)
        assertEquals(0.21f, refFree.yFraction, 0.0001f)
        assertEquals(7, refFree.zLayer)
        assertEquals(84, refFree.customIconSizeDp)
        assertEquals(1f / 3f, refGrid.widthFraction, 0.001f)
        assertEquals(-3, refGrid.zLayer)
    }

    @Test
    fun dockAddRemoveAndReplaceWhenFullWorkCorrectly() {
        val added = LauncherCategoryEngine.addOrReplaceDockPackage(listOf("a", "b"), "c", maxSlots = 4)
        assertEquals(listOf("a", "b", "c"), added)

        val removed = LauncherCategoryEngine.addOrReplaceDockPackage(added, "b", maxSlots = 4)
        assertEquals(listOf("a", "c"), removed)

        val replaced = LauncherCategoryEngine.addOrReplaceDockPackage(listOf("a", "b", "c", "d"), "e", maxSlots = 4)
        assertEquals(listOf("a", "b", "c", "e"), replaced)
    }

    @Test
    fun alphabetSortingAndSectionsGroupAccentedAndReversedEntriesCorrectly() {
        val apps = listOf(
            LauncherAppItem("p.1", "M", "1Password"),
            LauncherAppItem("p.b", "M", "Browser"),
            LauncherAppItem("p.a2", "M", "Áudio"),
            LauncherAppItem("p.a1", "M", "Alarm"),
            LauncherAppItem("p.z", "M", "Zoom"),
        )
        val sorted = LauncherCategoryEngine.filterAndSortDrawer(
            apps = apps,
            categoryId = null,
            sortMode = DrawerSortMode.ALPHA_ASC,
            hiddenPackages = emptySet(),
            customLabels = emptyMap(),
            categoryOverrides = emptyMap(),
            usageCounts = emptyMap(),
            query = "",
        )
        assertEquals(listOf("p.a1", "p.a2", "p.b", "p.z", "p.1"), sorted.map { it.packageName })

        val sections = LauncherCategoryEngine.buildDrawerAlphabetSections(sorted, emptyMap())
        val keys = sections.entries.map { it.key }
        assertEquals(keys.size, keys.toSet().size)
        assertEquals(
            listOf("hdr_A", "p.a1", "p.a2", "hdr_B", "p.b", "hdr_Z", "p.z", "hdr_#", "p.1"),
            keys,
        )
        assertEquals(
            mapOf('A' to 0, 'B' to 3, 'Z' to 5, '#' to 7),
            sections.headerIndexByLetter,
        )
        sections.headerIndexByLetter.forEach { (letter, idx) ->
            assertEquals(DrawerListEntry.Header(letter), sections.entries[idx])
        }

        val reversedSections = LauncherCategoryEngine.buildDrawerAlphabetSections(sorted.reversed(), emptyMap())
        val revKeys = reversedSections.entries.map { it.key }
        assertEquals(revKeys.size, revKeys.toSet().size)
        assertEquals(
            listOf("hdr_#", "p.1", "hdr_Z", "p.z", "hdr_B", "p.b", "hdr_A", "p.a2", "p.a1"),
            revKeys,
        )
        assertEquals(
            mapOf('#' to 0, 'Z' to 2, 'B' to 4, 'A' to 6),
            reversedSections.headerIndexByLetter,
        )
    }

    @Test
    fun universalSearchHelpersBuildGoogleUrlDetectLinksAndSearchSettings() {
        assertEquals(
            "https://www.google.com/search?q=receita+pao+de+queijo",
            LauncherUniversalSearchEngine.buildGoogleSearchUrl("  receita pao de queijo  "),
        )
        assertEquals("https://bundlednotes.com", LauncherUniversalSearchEngine.detectDirectUrl("bundlednotes.com"))
        assertEquals("http://example.org/docs", LauncherUniversalSearchEngine.detectDirectUrl("http://example.org/docs"))
        assertNull(LauncherUniversalSearchEngine.detectDirectUrl("hello world"))
        assertNull(LauncherUniversalSearchEngine.detectDirectUrl("wifi"))

        assertEquals("configuracoes", LauncherUniversalSearchEngine.normalizeSearchText("Configurações"))

        val wifiHits = LauncherUniversalSearchEngine.searchSystemSettings("wi-fi")
        assertEquals(true, wifiHits.any { it.id == "wifi" })
        val ptHits = LauncherUniversalSearchEngine.searchSystemSettings("notificações")
        assertEquals(true, ptHits.any { it.id == "notifications" })

        val folderHits = LauncherUniversalSearchEngine.searchFolders(
            "midia",
            listOf(
                LauncherFolder("f1", "Mídia", listOf("com.krillion.music")),
                LauncherFolder("f2", "Trabalho", listOf("com.krillion.notes")),
            ),
        )
        assertEquals(listOf("f1"), folderHits.map { it.id })

        assertEquals(UniversalFileCategory.DOCUMENT, LauncherUniversalSearchEngine.classifyFileCategory("contrato.pdf", ""))
        assertEquals(UniversalFileCategory.IMAGE, LauncherUniversalSearchEngine.classifyFileCategory("foto.webp", ""))
        assertEquals(UniversalFileCategory.VIDEO, LauncherUniversalSearchEngine.classifyFileCategory("clip.mp4", ""))
        assertEquals(UniversalFileCategory.AUDIO, LauncherUniversalSearchEngine.classifyFileCategory("song.flac", ""))
        assertEquals(UniversalFileCategory.OTHER, LauncherUniversalSearchEngine.classifyFileCategory("archive.zip", "application/zip"))

        assertEquals("512 B", LauncherUniversalSearchEngine.formatFileSize(512))
        assertEquals("2.0 KB", LauncherUniversalSearchEngine.formatFileSize(2048))
        assertEquals("1.5 MB", LauncherUniversalSearchEngine.formatFileSize((1.5 * 1024 * 1024).toLong()))
    }

    @Test
    fun searchConfigRoundTripsAndDefaultsToAllEnabledOnLegacyJson() {
        val defaultConfig = com.krillion.launcher.model.LauncherSearchConfig()
        assertEquals(8, defaultConfig.enabledCount)

        val customConfig = com.krillion.launcher.model.LauncherSearchConfig(
            searchWeb = false,
            searchApps = true,
            searchMath = false,
            searchContacts = true,
            searchFiles = false,
            searchMedia = false,
            searchCalendar = true,
            searchSettings = false,
        )
        assertEquals(3, customConfig.enabledCount)

        val encoded = LauncherJsonCodec.encode(LauncherDatabase(searchConfig = customConfig))
        val decoded = LauncherJsonCodec.decode(encoded)
        assertNotNull(decoded)
        assertEquals(customConfig, decoded!!.searchConfig)

        val legacyDecoded = LauncherJsonCodec.decode("""{"gridColumns":5}""")
        assertNotNull(legacyDecoded)
        assertEquals(defaultConfig, legacyDecoded!!.searchConfig)
        assertEquals(8, legacyDecoded.searchConfig.enabledCount)
    }
}
