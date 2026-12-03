package com.krillion.manager

import com.krillion.manager.data.AppUpdateStatus
import com.krillion.manager.data.GitHubRelease
import com.krillion.manager.data.GitHubReleaseAsset
import com.krillion.manager.data.InstalledAppInfo
import com.krillion.manager.data.ReleaseUpdateMatcher
import com.krillion.manager.model.KrillionAppCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReleaseUpdateMatcherTest {
    @Test
    fun comparesSemverVersionsCorrectly() {
        assertTrue(ReleaseUpdateMatcher.compareSemver("v0.2.0", "0.1.0") > 0)
        assertTrue(ReleaseUpdateMatcher.compareSemver("1.0.0", "1.0.0-rc1") > 0)
        assertEquals(0, ReleaseUpdateMatcher.compareSemver("v0.1.0", "0.1.0"))
        assertTrue(ReleaseUpdateMatcher.compareSemver("0.1.9", "0.2.0") < 0)
    }

    @Test
    fun matchesApkAssetsWithoutManagerCollision() {
        val apps = KrillionAppCatalog.allApps
        assertEquals("notes", ReleaseUpdateMatcher.matchAssetToApp("notes-debug.apk", apps)?.id)
        assertEquals("appmanager", ReleaseUpdateMatcher.matchAssetToApp("krillion-appmanager-v0.1.0.apk", apps)?.id)
        assertEquals("manager", ReleaseUpdateMatcher.matchAssetToApp("manager-release.apk", apps)?.id)
        assertEquals("sysinfo", ReleaseUpdateMatcher.matchAssetToApp("com.krillion.sysinfo.apk", apps)?.id)
    }

    @Test
    fun computesUpdateStatusesFromInstalledAppsAndReleases() {
        val apps = KrillionAppCatalog.allApps
        val installed = mapOf(
            "com.krillion.notes" to InstalledAppInfo(installed = true, versionName = "0.1.0"),
            "com.krillion.clock" to InstalledAppInfo(installed = true, versionName = "0.2.0"),
        )
        val releases = listOf(
            GitHubRelease(
                tagName = "v0.2.0",
                title = "Suite Update",
                publishedAt = "2026-12-03",
                htmlUrl = "https://github.com/pongitV/KrillionApps/releases/tag/v0.2.0",
                isPrerelease = false,
                apkAssets = listOf(
                    GitHubReleaseAsset("notes-debug.apk", "https://example.com/notes.apk", 4_200_000L),
                    GitHubReleaseAsset("clock-debug.apk", "https://example.com/clock.apk", 3_800_000L),
                    GitHubReleaseAsset("calendar-debug.apk", "https://example.com/cal.apk", 4_100_000L),
                ),
            ),
        )

        val matched = ReleaseUpdateMatcher.computeMatchedUpdates(apps, installed, releases)
        assertEquals(AppUpdateStatus.UPDATE_AVAILABLE, matched["notes"]?.status)
        assertEquals(AppUpdateStatus.UP_TO_DATE, matched["clock"]?.status)
        assertEquals(AppUpdateStatus.NOT_INSTALLED_AVAILABLE, matched["calendar"]?.status)
        assertNotNull(matched["notes"]?.asset)
    }

    @Test
    fun formatsApkSizesReadably() {
        assertEquals("512 KB", ReleaseUpdateMatcher.formatSize(512L * 1024L))
        assertEquals("4.5 MB", ReleaseUpdateMatcher.formatSize((4.5 * 1024 * 1024).toLong()))
    }
}
