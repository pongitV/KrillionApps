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

    @Test
    fun buildAppOpsPermissionGroupsDeduplicatesAppsAndSeparatesSameShortName() {
        val base = ManagedAppEntry(
            packageName = "com.example.alpha",
            label = "Alpha",
            versionName = "1.0",
            versionCode = 1L,
            isSystem = false,
            isEnabled = true,
            isUpdatedSystem = false,
            targetSdk = 35,
            minSdk = 26,
            apkSizeBytes = 1024L,
            sourceDir = "",
            installerPackage = "",
            firstInstallTime = 0L,
            lastUpdateTime = 0L,
            requestedPermissions = listOf(
                "android.permission.RECEIVE",
                "android.permission.RECEIVE",
                "com.google.android.c2dm.permission.RECEIVE",
                "   ",
                "",
            ),
            grantedPermissions = emptyList(),
            components = emptyList(),
            debloatTier = DebloatTier.UNKNOWN,
            debloatNote = "",
            trackers = emptyList(),
        )
        val beta = base.copy(
            packageName = "com.example.beta",
            label = "Beta",
            requestedPermissions = listOf("android.permission.RECEIVE"),
        )
        val groups = AppManagerFilterEngine.buildAppOpsPermissionGroups(listOf(base, beta))
        assertEquals(2, groups.size)
        assertEquals(
            setOf("android.permission.RECEIVE", "com.google.android.c2dm.permission.RECEIVE"),
            groups.map { it.fullPermission }.toSet(),
        )
        val androidReceive = groups.first { it.fullPermission == "android.permission.RECEIVE" }
        assertEquals("RECEIVE", androidReceive.shortName)
        assertEquals(listOf("com.example.alpha", "com.example.beta"), androidReceive.apps.map { it.packageName })

        val c2dmReceive = groups.first { it.fullPermission == "com.google.android.c2dm.permission.RECEIVE" }
        assertEquals("RECEIVE", c2dmReceive.shortName)
        assertEquals(listOf("com.example.alpha"), c2dmReceive.apps.map { it.packageName })
    }

    @Test
    fun buildSingleCommandGeneratesExpectedShellForEachAction() {
        assertEquals("pm disable-user --user 0 com.foo", DebloatScriptGenerator.buildSingleCommand("com.foo", PackageCommandAction.DISABLE_USER))
        assertEquals("pm enable com.foo", DebloatScriptGenerator.buildSingleCommand("com.foo", PackageCommandAction.ENABLE))
        assertEquals("pm uninstall -k --user 0 com.foo", DebloatScriptGenerator.buildSingleCommand("com.foo", PackageCommandAction.UNINSTALL_USER))
    }

    @Test
    fun buildMarkdownAuditIncludesPackageMetadataAndOptionalSha256() {
        val entry = ManagedAppEntry(
            packageName = "com.example.audit",
            label = "AuditApp",
            versionName = "2.1.0",
            versionCode = 21L,
            isSystem = false,
            isEnabled = true,
            isUpdatedSystem = false,
            targetSdk = 35,
            minSdk = 26,
            apkSizeBytes = 2048L,
            sourceDir = "/data/app/base.apk",
            installerPackage = "com.krillion.manager",
            firstInstallTime = 0L,
            lastUpdateTime = 0L,
            requestedPermissions = listOf("android.permission.INTERNET"),
            grantedPermissions = listOf("android.permission.INTERNET"),
            components = emptyList(),
            debloatTier = DebloatTier.UNKNOWN,
            debloatNote = "",
            trackers = emptyList(),
        )
        val md = DebloatScriptGenerator.buildMarkdownAudit(entry, "deadbeef")
        assertTrue(md.contains("AuditApp"))
        assertTrue(md.contains("com.example.audit"))
        assertTrue(md.contains("deadbeef"))
    }

    @Test
    fun trackerScannerReturnsEmptyForCleanComponents() {
        val clean = listOf(
            ComponentEntry("com.krillion.notes.MainActivity", ComponentKind.ACTIVITY, true, true),
            ComponentEntry("com.krillion.notes.NotesProvider", ComponentKind.PROVIDER, false, true),
        )
        assertTrue(TrackerScannerEngine.scanComponents(clean).isEmpty())
    }
}
