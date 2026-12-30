package com.krillion.freezer

import com.krillion.core.common.KrillionFilterItem
import com.krillion.freezer.model.AutoFreezePolicy
import com.krillion.freezer.model.FreezeMode
import com.krillion.freezer.model.FreezerAppEntry
import com.krillion.freezer.model.FreezerDatabase
import com.krillion.freezer.model.FreezerEngine
import com.krillion.freezer.model.FreezerJsonCodec
import com.krillion.freezer.model.defaultFreezeGroups
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FreezerEngineTest {
    @Test
    fun generatesCommandsAcrossModesAndRespectsWhitelistInBatch() {
        assertEquals("pm disable-user --user 0 com.example.app", FreezerEngine.buildFreezeCommand("com.example.app", FreezeMode.DISABLE))
        assertEquals("cmd package suspend com.example.app", FreezerEngine.buildFreezeCommand("com.example.app", FreezeMode.SUSPEND))
        assertEquals("pm unhide com.example.app", FreezerEngine.buildUnfreezeCommand("com.example.app", FreezeMode.HIDE))

        val script = FreezerEngine.buildBatchScript(
            packages = listOf("com.android.systemui", "com.social.app", "com.krillion.freezer"),
            mode = FreezeMode.DISABLE,
            freeze = true,
            whitelist = setOf("com.android.systemui", "com.krillion.freezer"),
        )
        assertTrue(script.contains("com.social.app"))
        assertFalse(script.contains("com.android.systemui"))
        assertFalse(script.contains("com.krillion.freezer"))
    }

    @Test
    fun matchesEditableGroupFiltersAndRoundTripsJson() {
        val frozenApp = FreezerAppEntry("com.shop.app", "Shop", isSystem = false, isEnabled = false, isSuspended = false)
        val activeApp = FreezerAppEntry("com.sys.svc", "Sys", isSystem = true, isEnabled = true, isSuspended = false)
        val groups = defaultFreezeGroups()
        val frozenFilter = groups.first { it.id == "frozen" }
        val shoppingFilter = groups.first { it.id == "shopping" }
        val systemFilter = KrillionFilterItem("sys", "System", "type:system")

        assertTrue(FreezerEngine.matchesFilter(frozenApp, listOf("shopping"), frozenFilter))
        assertTrue(FreezerEngine.matchesFilter(frozenApp, listOf("shopping"), shoppingFilter))
        assertFalse(FreezerEngine.matchesFilter(activeApp, emptyList(), frozenFilter))
        assertTrue(FreezerEngine.matchesFilter(activeApp, emptyList(), systemFilter))

        val db = FreezerDatabase(
            freezeMode = FreezeMode.SUSPEND,
            appGroups = mapOf("com.shop.app" to listOf("shopping")),
            policy = AutoFreezePolicy(enabledOnScreenOff = true, delayMinutes = 1),
        )
        val decoded = FreezerJsonCodec.decode(FreezerJsonCodec.encode(db))
        assertNotNull(decoded)
        assertEquals(FreezeMode.SUSPEND, decoded?.freezeMode)
        assertEquals(listOf("shopping"), decoded?.appGroups?.get("com.shop.app"))
        assertTrue(decoded?.policy?.enabledOnScreenOff == true)
        assertEquals(
            "com.krillion.freezer.EXTRA_LAUNCH_PACKAGE",
            com.krillion.freezer.data.FreezerShortcutHelper.EXTRA_LAUNCH_PACKAGE,
        )
    }

    @Test
    fun buildsUnfreezeBatchScriptRespectingFreezeMode() {
        val script = FreezerEngine.buildBatchScript(
            packages = listOf("com.one.app", "com.two.app"),
            mode = FreezeMode.SUSPEND,
            freeze = false,
            whitelist = emptySet(),
        )
        assertTrue(script.contains("cmd package unsuspend com.one.app"))
        assertTrue(script.contains("cmd package unsuspend com.two.app"))
    }

    @Test
    fun emptyFilterRuleMatchesEveryApp() {
        val app = FreezerAppEntry("com.any.app", "Any", isSystem = false, isEnabled = true, isSuspended = false)
        assertTrue(FreezerEngine.matchesFilter(app, emptyList(), KrillionFilterItem("all", "All", "  ")))
    }

    @Test
    fun jsonCodecReturnsNullForMalformedPayload() {
        assertEquals(null, FreezerJsonCodec.decode("[]"))
        assertEquals(null, FreezerJsonCodec.decode(""))
        assertEquals(null, FreezerJsonCodec.decode("   "))
    }

    @Test
    fun rejectsShellInjectionPackageNames() {
        val badPkg = "com.evil;reboot"
        var threw = false
        try {
            FreezerEngine.buildFreezeCommand(badPkg, FreezeMode.DISABLE)
        } catch (_: IllegalArgumentException) {
            threw = true
        }
        assertTrue(threw)

        val script = FreezerEngine.buildBatchScript(
            packages = listOf(badPkg, "com.legit.app", "bad pkg"),
            mode = FreezeMode.DISABLE,
            freeze = true,
            whitelist = emptySet(),
        )
        assertTrue(script.contains("com.legit.app"))
        assertFalse(script.contains("reboot"))
        assertFalse(script.contains("bad pkg"))
    }
}
