package com.krillion.launcher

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
}
