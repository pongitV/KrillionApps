package com.krillion.appmanager

import com.krillion.appmanager.model.BackgroundControlEngine
import com.krillion.appmanager.model.BackgroundRunMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BackgroundControlEngineTest {
    @Test
    fun parsesAllSectionsAndRespectsPriority() {
        val raw = """
            __BG_IGNORE__
            com.example.alpha
            com.example.both
            __BG_DENY__
            com.example.beta
            __BG_WHITELIST__
            system,com.android.systemui,1000
            system-excidle,com.android.phone,1001
            user,com.example.free,10234
            user-excidle,com.example.both,10235
            __BG_NETPOLICY__
            Restrict background blacklisted UIDs: 10234 10300
        """.trimIndent()

        val snap = BackgroundControlEngine.parseQueryAllStatesOutput(raw)
        assertEquals(setOf("com.example.alpha", "com.example.both", "com.example.beta"), snap.restrictedPackages)
        assertEquals(setOf("com.example.free", "com.example.both"), snap.unrestrictedPackages)
        assertEquals(setOf(10234, 10300), snap.restrictedDataUids)

        assertEquals(BackgroundRunMode.RESTRICTED, snap.stateFor("com.example.alpha", 10100).runMode)
        assertEquals(BackgroundRunMode.RESTRICTED, snap.stateFor("com.example.both", 10235).runMode)
        assertEquals(BackgroundRunMode.UNRESTRICTED, snap.stateFor("com.example.free", 10234).runMode)
        assertTrue(snap.stateFor("com.example.free", 10234).backgroundDataRestricted)
        assertEquals(BackgroundRunMode.OPTIMIZED, snap.stateFor("com.example.other", 10400).runMode)
        assertFalse(snap.stateFor("com.example.other", 10400).backgroundDataRestricted)
    }

    @Test
    fun buildsRunModeCommandsWithAuthoritativeFinalLine() {
        val restricted = BackgroundControlEngine.buildSetRunModeCommand("com.example.app", BackgroundRunMode.RESTRICTED)
        assertNotNull(restricted)
        assertTrue(restricted!!.contains("cmd deviceidle whitelist -com.example.app"))
        assertTrue(restricted.contains("dumpsys deviceidle whitelist -com.example.app"))
        assertTrue(restricted.contains("cmd deviceidle except-idle-whitelist -com.example.app"))
        assertTrue(restricted.lines().last() == "cmd appops set --user current com.example.app RUN_ANY_IN_BACKGROUND ignore")

        val optimized = BackgroundControlEngine.buildSetRunModeCommand("com.example.app", BackgroundRunMode.OPTIMIZED)
        assertNotNull(optimized)
        assertTrue(optimized!!.contains("cmd deviceidle whitelist -com.example.app"))
        assertTrue(optimized.contains("dumpsys deviceidle whitelist -com.example.app"))
        assertTrue(optimized.contains("cmd deviceidle except-idle-whitelist -com.example.app"))
        assertTrue(optimized.contains("am set-standby-bucket --user current com.example.app working_set"))
        assertTrue(optimized.lines().last() == "cmd appops set --user current com.example.app RUN_ANY_IN_BACKGROUND allow")

        val unrestricted = BackgroundControlEngine.buildSetRunModeCommand("com.example.app", BackgroundRunMode.UNRESTRICTED)
        assertNotNull(unrestricted)
        assertTrue(unrestricted!!.contains("cmd deviceidle whitelist +com.example.app"))
        assertTrue(unrestricted.lines().last() == "cmd appops set --user current com.example.app RUN_ANY_IN_BACKGROUND allow")

        assertNull(BackgroundControlEngine.buildSetRunModeCommand("com.bad;reboot", BackgroundRunMode.RESTRICTED))
    }

    @Test
    fun validatesBackgroundDataAndQuickActionCommands() {
        assertNull(BackgroundControlEngine.buildSetBackgroundDataCommand(1000, true))
        assertNull(BackgroundControlEngine.buildSetBackgroundDataCommand(-1, false))
        assertEquals(
            "cmd netpolicy add restrict-background-blacklist 10250",
            BackgroundControlEngine.buildSetBackgroundDataCommand(10250, true),
        )
        assertEquals(
            "cmd netpolicy remove restrict-background-blacklist 10250",
            BackgroundControlEngine.buildSetBackgroundDataCommand(10250, false),
        )
        assertEquals(
            "am force-stop --user current com.example.app",
            BackgroundControlEngine.buildForceStopCommand("com.example.app"),
        )
        assertEquals(
            "pm disable-user --user current com.example.app",
            BackgroundControlEngine.buildFreezeToggleCommand("com.example.app", true),
        )
        assertEquals(
            "pm enable --user current com.example.app",
            BackgroundControlEngine.buildFreezeToggleCommand("com.example.app", false),
        )
        assertEquals(
            "pm archive --user current com.example.app",
            BackgroundControlEngine.buildArchiveCommand("com.example.app"),
        )
    }

    @Test
    fun batchRestrictSkipsProtectedAndUnsafePackages() {
        assertNull(
            BackgroundControlEngine.buildBatchRestrictCommand(
                targets = listOf(
                    "com.krillion.appmanager" to 10200,
                    "moe.shizuku.privileged.api" to 10201,
                    "bad;pkg" to 10202,
                ),
                restrictData = true,
                forceStop = true,
            ),
        )
        val cmd = BackgroundControlEngine.buildBatchRestrictCommand(
            targets = listOf(
                "com.krillion.appmanager" to 10200,
                "com.example.one" to 10301,
                "com.example.sys" to 1000,
            ),
            restrictData = true,
            forceStop = true,
        )
        assertNotNull(cmd)
        assertFalse(cmd!!.contains("com.krillion.appmanager"))
        assertTrue(cmd.contains("cmd appops set --user current com.example.one RUN_ANY_IN_BACKGROUND ignore"))
        assertTrue(cmd.contains("cmd netpolicy add restrict-background-blacklist 10301"))
        assertFalse(cmd.contains("restrict-background-blacklist 1000"))
        assertTrue(cmd.contains("am force-stop --user current com.example.one"))
    }
}
