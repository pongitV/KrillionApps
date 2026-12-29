package com.krillion.manager

import com.krillion.manager.data.AppInstallStage
import com.krillion.manager.data.AppInstallUiState
import com.krillion.manager.data.AppUpdateStatus
import com.krillion.manager.data.GitHubReleaseAsset
import com.krillion.manager.data.InstalledAppInfo
import com.krillion.manager.data.MatchedAppRelease
import com.krillion.manager.model.KrillionAppCatalog
import com.krillion.manager.model.ManagerBatchEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ManagerBatchEngineTest {
    private fun fakeRelease(appId: String, status: AppUpdateStatus): MatchedAppRelease =
        MatchedAppRelease(
            appId = appId,
            releaseTag = "v0.3.2",
            asset = GitHubReleaseAsset(
                name = "krillion-$appId-release.apk",
                downloadUrl = "https://example.invalid/$appId.apk",
                sizeBytes = 1024L,
            ),
            status = status,
        )

    @Test
    fun buildBatchPlanSplitsTargetsOrdersManagerLastAndSkipsSelfUninstall() {
        val catalog = KrillionAppCatalog.allApps
        val installed = mapOf(
            "com.krillion.manager" to InstalledAppInfo(installed = true, versionName = "0.3.1"),
            "com.krillion.notes" to InstalledAppInfo(installed = true, versionName = "0.3.0"),
            "com.krillion.launcher" to InstalledAppInfo(installed = false),
        )
        val matched = mapOf(
            "manager" to fakeRelease("manager", AppUpdateStatus.UPDATE_AVAILABLE),
            "notes" to fakeRelease("notes", AppUpdateStatus.UPDATE_AVAILABLE),
            "launcher" to fakeRelease("launcher", AppUpdateStatus.NOT_INSTALLED_AVAILABLE),
        )

        val plan = ManagerBatchEngine.buildBatchPlan(
            selectedIds = setOf("manager", "notes", "launcher"),
            catalog = catalog,
            installedMap = installed,
            matchedUpdates = matched,
        )

        assertEquals(listOf("launcher"), plan.installTargets.map { it.appId })
        assertEquals(listOf("notes", "manager"), plan.updateTargets.map { it.appId })
        assertEquals(listOf("notes"), plan.uninstallTargets.map { it.id })
        assertTrue(plan.skippedSelfUninstall)
    }

    @Test
    fun buildBatchPlanDoesNotFlagSelfUninstallWhenManagerNotSelected() {
        val plan = ManagerBatchEngine.buildBatchPlan(
            selectedIds = setOf("notes"),
            catalog = KrillionAppCatalog.allApps,
            installedMap = mapOf(
                "com.krillion.manager" to InstalledAppInfo(installed = true, versionName = "0.3.1"),
                "com.krillion.notes" to InstalledAppInfo(installed = true, versionName = "0.3.1"),
            ),
            matchedUpdates = emptyMap(),
        )

        assertTrue(plan.installTargets.isEmpty())
        assertTrue(plan.updateTargets.isEmpty())
        assertEquals(listOf("notes"), plan.uninstallTargets.map { it.id })
        assertFalse(plan.skippedSelfUninstall)
    }

    @Test
    fun sanitizePackageNameAllowsOnlySafeCharacters() {
        assertEquals("com.krillion.notes", ManagerBatchEngine.sanitizePackageName(" com.krillion.notes "))
        assertNotNull(ManagerBatchEngine.sanitizePackageName("com.example.app_2"))
        assertNull(ManagerBatchEngine.sanitizePackageName("com.evil; rm -rf /"))
        assertNull(ManagerBatchEngine.sanitizePackageName(""))
    }

    @Test
    fun installUiStateIsBusyOnlyDuringActiveStages() {
        val busyStages = setOf(
            AppInstallStage.DOWNLOADING,
            AppInstallStage.INSTALLING_SHIZUKU,
            AppInstallStage.INSTALLING_NATIVE,
        )
        AppInstallStage.entries.forEach { stage ->
            val state = AppInstallUiState(
                appId = "launcher",
                downloadUrl = "https://example.invalid/launcher.apk",
                stage = stage,
            )
            assertEquals(stage in busyStages, state.isBusy)
        }
    }
}
