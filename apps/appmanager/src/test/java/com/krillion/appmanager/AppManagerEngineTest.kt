package com.krillion.appmanager

import com.krillion.appmanager.model.AppManagerFilterEngine
import com.krillion.appmanager.model.ComponentEntry
import com.krillion.appmanager.model.ComponentKind
import com.krillion.appmanager.model.DebloatDatabase
import com.krillion.appmanager.model.DebloatScriptGenerator
import com.krillion.appmanager.model.DebloatTier
import com.krillion.appmanager.model.ManagedAppEntry
import com.krillion.appmanager.model.PackageCommandAction
import com.krillion.appmanager.model.TrackerScannerEngine
import com.krillion.appmanager.model.defaultAppManagerFilters
import com.krillion.core.common.KrillionFilterItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppManagerEngineTest {
    @Test
    fun classifiesDebloatTiersAndScansTrackerComponents() {
        assertEquals(DebloatTier.UNSAFE, DebloatDatabase.lookup("com.android.systemui")?.tier)
        assertEquals(DebloatTier.RECOMMENDED, DebloatDatabase.lookup("com.miui.analytics")?.tier)

        val comps = listOf(
            ComponentEntry("com.google.firebase.analytics.FirebaseAnalyticsReceiver", ComponentKind.RECEIVER, false, true),
            ComponentEntry("io.sentry.android.core.SentryInitProvider", ComponentKind.PROVIDER, false, true),
            ComponentEntry("com.example.MainActivity", ComponentKind.ACTIVITY, true, true),
        )
        val hits = TrackerScannerEngine.scanComponents(comps)
        assertEquals(2, hits.size)
        assertTrue(hits.any { it.trackerName.contains("Firebase") })
        assertTrue(hits.any { it.trackerName.contains("Sentry") })
    }

    @Test
    fun matchesEditableFiltersAndGeneratesBatchScripts() {
        val sample = ManagedAppEntry(
            packageName = "com.miui.analytics",
            label = "Analytics",
            versionName = "1.0",
            versionCode = 1L,
            isSystem = true,
            isEnabled = false,
            isUpdatedSystem = false,
            targetSdk = 34,
            minSdk = 26,
            apkSizeBytes = 60L * 1024L * 1024L,
            sourceDir = "",
            installerPackage = "",
            firstInstallTime = 0L,
            lastUpdateTime = 0L,
            requestedPermissions = listOf("android.permission.INTERNET"),
            grantedPermissions = emptyList(),
            components = listOf(ComponentEntry("com.appsflyer.MultipleInstallBroadcastReceiver", ComponentKind.RECEIVER, false, true)),
            debloatTier = DebloatTier.RECOMMENDED,
            debloatNote = "Telemetry",
            trackers = TrackerScannerEngine.scanComponents(listOf(ComponentEntry("com.appsflyer.MultipleInstallBroadcastReceiver", ComponentKind.RECEIVER, false, true))),
        )
        val filters = defaultAppManagerFilters()
        assertFalse(AppManagerFilterEngine.matches(sample, filters.first { it.id == "user" }))
        assertTrue(AppManagerFilterEngine.matches(sample, filters.first { it.id == "system" }))
        assertTrue(AppManagerFilterEngine.matches(sample, filters.first { it.id == "disabled" }))
        assertTrue(AppManagerFilterEngine.matches(sample, filters.first { it.id == "recommended" }))
        assertTrue(AppManagerFilterEngine.matches(sample, filters.first { it.id == "trackers" }))
        assertTrue(AppManagerFilterEngine.matches(sample, filters.first { it.id == "large" }))
        assertTrue(AppManagerFilterEngine.matches(sample, KrillionFilterItem("p", "Net", "perm:internet")))

        val script = DebloatScriptGenerator.buildBatchScript(listOf("b.pkg", "a.pkg"), PackageCommandAction.UNINSTALL_USER)
        assertTrue(script.contains("pm uninstall -k --user 0 a.pkg"))
        assertTrue(script.contains("pm uninstall -k --user 0 b.pkg"))
    }
}
