package com.krillion.appmanager

import com.krillion.appmanager.model.AppOpsShizukuEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppOpsShizukuEngineTest {
    @Test
    fun mapsSpecialPermissionWithAppOpsFallback() {
        val cmd = AppOpsShizukuEngine.buildPermissionToggleCommand(
            packageName = "com.example.app",
            permission = "android.permission.SYSTEM_ALERT_WINDOW",
            allow = true,
        )
        assertNotNull(cmd)
        assertTrue(cmd!!.contains("pm grant --user current com.example.app android.permission.SYSTEM_ALERT_WINDOW"))
        assertTrue(cmd.contains("cmd appops set --user current com.example.app SYSTEM_ALERT_WINDOW allow"))
    }

    @Test
    fun rejectsUnsafeShellCharacters() {
        assertNull(AppOpsShizukuEngine.buildPermissionToggleCommand("com.bad;rm -rf /", "android.permission.CAMERA", true))
        assertNull(AppOpsShizukuEngine.buildAppOpSetCommand("com.example.app", "CAMERA", "invalid_mode"))
        assertNull(AppOpsShizukuEngine.buildComponentToggleCommand("com.example.app", "Main;echo", false))
    }

    @Test
    fun parsesAppOpsGetOutput() {
        val raw = """
            Uid mode: COARSE_LOCATION: ignore
            CAMERA: allow; time=+2m10s ago; duration=+1s
            RECORD_AUDIO: ignore; rejectTime=+5m ago
            SYSTEM_ALERT_WINDOW: default
        """.trimIndent()
        val parsed = AppOpsShizukuEngine.parseAppOpsGetOutput(raw)
        assertEquals(3, parsed.size)
        assertEquals("CAMERA", parsed[0].opName)
        assertEquals("allow", parsed[0].mode)
        assertEquals("RECORD_AUDIO", parsed[1].opName)
        assertEquals("ignore", parsed[1].mode)
        assertEquals("SYSTEM_ALERT_WINDOW", parsed[2].opName)
        assertEquals("default", parsed[2].mode)
    }

    @Test
    fun buildsAndParsesQueryOpBlockedPackages() {
        val cmd = AppOpsShizukuEngine.buildQueryOpBlockedPackagesCommand("camera")
        assertNotNull(cmd)
        assertTrue(cmd!!.contains("cmd appops query-op --user current CAMERA ignore"))
        assertTrue(cmd.contains("cmd appops query-op --user current CAMERA deny"))
        assertNull(AppOpsShizukuEngine.buildQueryOpBlockedPackagesCommand("BAD;OP"))

        val parsed = AppOpsShizukuEngine.parseQueryOpPackagesOutput(
            """
            com.example.one
            com.example.two com.example.three
            invalid_token
            """.trimIndent(),
        )
        assertEquals(setOf("com.example.one", "com.example.two", "com.example.three"), parsed)
    }
}
