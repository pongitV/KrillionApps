package com.krillion.manager

import com.krillion.core.common.KrillionFilterItem
import com.krillion.manager.data.AppUpdateStatus
import com.krillion.manager.data.GitHubRelease
import com.krillion.manager.data.GitHubReleaseAsset
import com.krillion.manager.data.InstalledAppInfo
import com.krillion.manager.data.InternalApkInstaller
import com.krillion.manager.data.ManagerFilterEngine
import com.krillion.manager.data.MatchedAppRelease
import com.krillion.manager.data.ReleaseUpdateMatcher
import com.krillion.manager.data.defaultManagerFilters
import com.krillion.manager.model.KrillionAppCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ReleaseUpdateMatcherTest {
    @Test
    fun comparesSemverVersionsCorrectly() {
        assertTrue(ReleaseUpdateMatcher.compareSemver("v0.2.0", "0.1.0") > 0)
        assertTrue(ReleaseUpdateMatcher.compareSemver("1.0.0", "1.0.0-rc1") > 0)
        assertEquals(0, ReleaseUpdateMatcher.compareSemver("v0.1.0", "0.1.0"))
        assertTrue(ReleaseUpdateMatcher.compareSemver("0.1.9", "0.2.0") < 0)
        // Hotfix letter suffixes x.x.x.A .. Z
        assertTrue(ReleaseUpdateMatcher.compareSemver("v0.1.1.A", "0.1.1") > 0)
        assertTrue(ReleaseUpdateMatcher.compareSemver("v0.1.1.B", "0.1.1.A") > 0)
        assertTrue(ReleaseUpdateMatcher.compareSemver("v0.1.1.Z", "0.1.1.Y") > 0)
        assertTrue(ReleaseUpdateMatcher.compareSemver("0.1.2", "v0.1.1.Z") > 0)
        assertEquals(0, ReleaseUpdateMatcher.compareSemver("v0.1.1.A", "0.1.1.a"))
        // Numbered letter hotfix suffixes x.x.x.A1, A2, ..., B1, A10
        assertTrue(ReleaseUpdateMatcher.compareSemver("v0.1.1.A1", "0.1.1.Z") > 0)
        assertTrue(ReleaseUpdateMatcher.compareSemver("v0.1.1.A2", "0.1.1.A1") > 0)
        assertTrue(ReleaseUpdateMatcher.compareSemver("v0.1.1.B1", "0.1.1.A1") > 0)
        assertTrue(ReleaseUpdateMatcher.compareSemver("v0.1.1.A10", "0.1.1.A9") > 0)
        assertTrue(ReleaseUpdateMatcher.compareSemver("0.1.2", "v0.1.1.A10") > 0)
        assertEquals(0, ReleaseUpdateMatcher.compareSemver("v0.1.1.A1", "0.1.1.a1"))
        // Individual app patch naming convention x.x.x-NOMEAPPY
        assertTrue(ReleaseUpdateMatcher.compareSemver("v0.2.1-WEATHER1", "0.2.1") > 0)
        assertTrue(ReleaseUpdateMatcher.compareSemver("v0.2.1-WEATHER2", "0.2.1-WEATHER1") > 0)
        assertTrue(ReleaseUpdateMatcher.compareSemver("v0.2.1-WEATHER10", "0.2.1-WEATHER9") > 0)
        assertEquals(0, ReleaseUpdateMatcher.compareSemver("v0.2.1-WEATHER1", "0.2.1-weather1"))
        assertTrue(ReleaseUpdateMatcher.compareSemver("0.2.2", "v0.2.1-WEATHER10") > 0)
        assertTrue(ReleaseUpdateMatcher.compareSemver("v0.2.1-MANAGER1", "0.2.1") > 0)
        assertTrue(ReleaseUpdateMatcher.compareSemver("0.2.1", "0.2.1-beta1") > 0)
        assertTrue(ReleaseUpdateMatcher.compareSemver("0.2.1", "0.2.1-alpha2") > 0)
        assertTrue(ReleaseUpdateMatcher.compareSemver("0.2.1-rc2", "0.2.1-rc1") > 0)
        // New individual app patch naming convention x.x.x-NOMEAPP-<n>
        assertTrue(ReleaseUpdateMatcher.compareSemver("v0.2.14-MUSIC-1", "0.2.14") > 0)
        assertTrue(ReleaseUpdateMatcher.compareSemver("v0.2.14-MUSIC-2", "0.2.14-MUSIC-1") > 0)
        assertTrue(ReleaseUpdateMatcher.compareSemver("v0.2.14-MUSIC-10", "0.2.14-MUSIC-9") > 0)
        assertTrue(ReleaseUpdateMatcher.compareSemver("0.2.15", "v0.2.14-MUSIC-99") > 0)
        assertTrue(ReleaseUpdateMatcher.compareSemver("v0.2.14-MANAGER-2", "0.2.14-MANAGER1") > 0)
        assertTrue(ReleaseUpdateMatcher.compareSemver("0.2.14", "0.2.14-beta-1") > 0)
    }

    @Test
    fun matchesApkAssetsWithoutManagerCollision() {
        val apps = KrillionAppCatalog.allApps
        assertEquals("notes", ReleaseUpdateMatcher.matchAssetToApp("notes-debug.apk", apps)?.id)
        assertEquals("appmanager", ReleaseUpdateMatcher.matchAssetToApp("krillion-appmanager-v0.1.0.apk", apps)?.id)
        assertEquals("manager", ReleaseUpdateMatcher.matchAssetToApp("manager-release.apk", apps)?.id)
        assertEquals("systemtools", ReleaseUpdateMatcher.matchAssetToApp("com.krillion.systemtools.apk", apps)?.id)
        assertEquals("music", ReleaseUpdateMatcher.matchAssetToApp("krillion-music-release.apk", apps)?.id)
        assertEquals("manager", ReleaseUpdateMatcher.matchAssetToApp("krillion-manager-release.apk", apps)?.id)
        assertEquals("appmanager", ReleaseUpdateMatcher.matchAssetToApp("krillion-appmanager-release.apk", apps)?.id)
    }

    @Test
    fun skipsTestBuildsEvenWhenFeedOmitsPrereleaseFlag() {
        val stable = GitHubRelease(
            tagName = "v0.3.5-GALLERY-2",
            title = "Krillion Gallery",
            publishedAt = "2026-12-01",
            htmlUrl = "",
            isPrerelease = false,
            apkAssets = listOf(GitHubReleaseAsset("gallery-release.apk", "https://example.com/gallery.apk", 42L)),
        )
        val rc = stable.copy(tagName = "v0.3.6-RC-1")
        val preview = stable.copy(tagName = "v0.3.7", isPrerelease = true)
        val apps = KrillionAppCatalog.allApps
        val tests = listOf(preview, rc)
        assertTrue(ReleaseUpdateMatcher.computeMatchedUpdates(apps, emptyMap(), tests).isEmpty())
        val matched = ReleaseUpdateMatcher.computeMatchedUpdates(apps, emptyMap(), tests + stable)
        assertEquals(stable.tagName, matched["gallery"]?.releaseTag)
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
    fun partialLetterPatchReleaseFlagsOnlyIncludedApps() {
        val apps = KrillionAppCatalog.allApps
        val installed = mapOf(
            "com.krillion.music" to InstalledAppInfo(installed = true, versionName = "0.1.1"),
            "com.krillion.manager" to InstalledAppInfo(installed = true, versionName = "0.1.1"),
            "com.krillion.notes" to InstalledAppInfo(installed = true, versionName = "0.1.1"),
        )
        val releases = listOf(
            GitHubRelease(
                tagName = "v0.1.1.A",
                title = "Hotfix v0.1.1.A",
                publishedAt = "2026-12-23",
                htmlUrl = "https://github.com/pongitV/KrillionApps/releases/tag/v0.1.1.A",
                isPrerelease = false,
                apkAssets = listOf(
                    GitHubReleaseAsset("krillion-music-debug.apk", "https://example.com/music.apk", 20_000_000L),
                    GitHubReleaseAsset("krillion-manager-debug.apk", "https://example.com/manager.apk", 19_000_000L),
                ),
            ),
            GitHubRelease(
                tagName = "v0.1.1",
                title = "KrillionApps v0.1.1",
                publishedAt = "2026-12-23",
                htmlUrl = "https://github.com/pongitV/KrillionApps/releases/tag/v0.1.1",
                isPrerelease = false,
                apkAssets = listOf(
                    GitHubReleaseAsset("krillion-music-debug.apk", "https://example.com/music-old.apk", 20_000_000L),
                    GitHubReleaseAsset("krillion-manager-debug.apk", "https://example.com/manager-old.apk", 19_000_000L),
                    GitHubReleaseAsset("krillion-notes-debug.apk", "https://example.com/notes.apk", 19_000_000L),
                ),
            ),
        )

        val matched = ReleaseUpdateMatcher.computeMatchedUpdates(apps, installed, releases)
        assertEquals(AppUpdateStatus.UPDATE_AVAILABLE, matched["music"]?.status)
        assertEquals("v0.1.1.A", matched["music"]?.releaseTag)
        assertEquals(AppUpdateStatus.UPDATE_AVAILABLE, matched["manager"]?.status)
        assertEquals("v0.1.1.A", matched["manager"]?.releaseTag)
        assertEquals(AppUpdateStatus.UP_TO_DATE, matched["notes"]?.status)
        assertEquals("v0.1.1", matched["notes"]?.releaseTag)
    }

    @Test
    fun formatsApkSizesReadably() {
        assertEquals("512 KB", ReleaseUpdateMatcher.formatSize(512L * 1024L))
        assertEquals("4.5 MB", ReleaseUpdateMatcher.formatSize((4.5 * 1024 * 1024).toLong()))
    }

    @Test
    fun managerFilterEngineMatchesStatusCategoryAndTextRules() {
        val apps = KrillionAppCatalog.allApps
        val systemtools = apps.first { it.id == "systemtools" }
        val notes = apps.first { it.id == "notes" }
        val installedInfo = InstalledAppInfo(installed = true, versionName = "0.1.0")
        val updateRelease = MatchedAppRelease(
            appId = systemtools.id,
            releaseTag = "v0.2.0",
            asset = GitHubReleaseAsset("systemtools.apk", "https://example.com/systemtools.apk", 1024L),
            status = AppUpdateStatus.UPDATE_AVAILABLE,
        )

        val defaults = defaultManagerFilters()
        assertTrue(defaults.none { it.rule.contains("cat:") })
        val installedFilter = defaults.first { it.id == "installed" }
        val notInstalledFilter = defaults.first { it.id == "not_installed" }
        val updatesFilter = defaults.first { it.id == "updates" }
        val customNotes = KrillionFilterItem(id = "c", label = "Notes", rule = "notes,tasks")

        assertTrue(ManagerFilterEngine.matches(systemtools, installedInfo, updateRelease, installedFilter))
        assertFalse(ManagerFilterEngine.matches(notes, null, null, installedFilter))
        assertTrue(ManagerFilterEngine.matches(notes, null, null, notInstalledFilter))
        assertFalse(ManagerFilterEngine.matches(systemtools, installedInfo, updateRelease, notInstalledFilter))
        assertTrue(ManagerFilterEngine.matches(systemtools, installedInfo, updateRelease, updatesFilter))
        assertFalse(ManagerFilterEngine.matches(notes, installedInfo, null, updatesFilter))
        assertTrue(ManagerFilterEngine.matches(notes, null, null, customNotes))
        assertFalse(ManagerFilterEngine.matches(systemtools, null, null, customNotes))
    }

    @Test
    fun catalogMatchesEveryDebugApkWithoutCollisions() {
        val apps = KrillionAppCatalog.allApps
        assertEquals(25, apps.size)
        assertTrue(apps.any { it.id == "habits" })
        assertTrue(apps.any { it.id == "automations" })
        assertFalse(apps.any { it.id in setOf("freezer", "sysinfo") })
        assertTrue(apps.any { it.id == "systemtools" })
        assertFalse(apps.any { it.id == "video" || it.packageName == "com.krillion.video" })
        assertTrue(apps.any { it.id == "cleaner" && it.packageName == "com.krillion.cleaner" })
        assertTrue(apps.any { it.id == "vpn" && it.packageName == "com.krillion.vpn" })
        assertTrue(apps.any { it.id == "recorder" && it.packageName == "com.krillion.recorder" })
        assertTrue(apps.any { it.id == "reader" && it.packageName == "com.krillion.reader" })
        assertTrue(apps.any { it.id == "keyboard" && it.packageName == "com.krillion.keyboard" })
        assertTrue(apps.any { it.id == "maps" && it.packageName == "com.krillion.maps" })
        assertFalse(apps.any { it.id == "contacts" })

        for (app in apps) {
            val matched = ReleaseUpdateMatcher.matchAssetToApp("krillion-${app.id}-debug.apk", apps)
            assertNotNull("Expected match for ${app.id}", matched)
            assertEquals(app.id, matched?.id)
        }
    }

    @Test
    fun validatesApkMagicHeaderAndSanitizesFileNames() {
        assertEquals("krillion_notes-v0.1.apk", InternalApkInstaller.sanitizeApkFileName("krillion/notes-v0.1"))
        assertEquals("krillion-tasks-debug.apk", InternalApkInstaller.sanitizeApkFileName("krillion-tasks-debug.apk"))

        val valid = File.createTempFile("valid_apk", ".apk")
        val invalidHtml = File.createTempFile("invalid_html", ".apk")
        val tooShort = File.createTempFile("short", ".apk")
        try {
            valid.writeBytes(byteArrayOf(0x50, 0x4B, 0x03, 0x04, 0x00, 0x00))
            invalidHtml.writeText("<html>error</html>")
            tooShort.writeBytes(byteArrayOf(0x50, 0x4B))

            assertTrue(InternalApkInstaller.isValidApkHeader(valid))
            assertFalse(InternalApkInstaller.isValidApkHeader(invalidHtml))
            assertFalse(InternalApkInstaller.isValidApkHeader(tooShort))
        } finally {
            valid.delete()
            invalidHtml.delete()
            tooShort.delete()
        }
    }

    @Test
    fun deletesOnlyMatchingCachedApksForInstalledPackage() {
        val dir = kotlin.io.path.createTempDirectory("krillion_apk_cache_test").toFile()
        try {
            val musicApk = File(dir, "krillion-music-debug.apk").apply { writeBytes(ByteArray(64)) }
            val musicPart = File(dir, "krillion-music-debug.apk.part").apply { writeBytes(ByteArray(32)) }
            val notesApk = File(dir, "krillion-notes-debug.apk").apply { writeBytes(ByteArray(64)) }
            val appManagerApk = File(dir, "krillion-appmanager-debug.apk").apply { writeBytes(ByteArray(64)) }
            val managerApk = File(dir, "krillion-manager-debug.apk").apply { writeBytes(ByteArray(64)) }

            val freedMusic = InternalApkInstaller.deleteCachedApksInDir(
                dir = dir,
                packageName = "com.krillion.music",
                apps = KrillionAppCatalog.allApps,
            )
            assertEquals(96L, freedMusic)
            assertFalse(musicApk.exists())
            assertFalse(musicPart.exists())
            assertTrue(notesApk.exists())
            assertTrue(appManagerApk.exists())
            assertTrue(managerApk.exists())

            val freedManager = InternalApkInstaller.deleteCachedApksInDir(
                dir = dir,
                packageName = "com.krillion.manager",
                apps = KrillionAppCatalog.allApps,
            )
            assertEquals(64L, freedManager)
            assertFalse(managerApk.exists())
            assertTrue(appManagerApk.exists())
            assertTrue(notesApk.exists())
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun matchesAllAppsWhenSuiteReleaseIsBehindTenPlusHotfixReleases() {
        val apps = KrillionAppCatalog.allApps
        val hotfixLetters = ('L' downTo 'A').toList()
        val hotfixes = hotfixLetters.mapIndexed { idx, letter ->
            val targetId = when (idx % 4) {
                0 -> "gallery"
                1 -> "video"
                2 -> "music"
                else -> "manager"
            }
            GitHubRelease(
                tagName = "v0.1.1.$letter",
                title = "KrillionApps v0.1.1.$letter",
                publishedAt = "2026-12-23",
                htmlUrl = "https://github.com/pongitV/KrillionApps/releases/tag/v0.1.1.$letter",
                isPrerelease = false,
                apkAssets = listOf(
                    GitHubReleaseAsset("krillion-$targetId-debug.apk", "https://example.com/$targetId-$letter.apk", 10_000_000L),
                ),
            )
        }
        val suiteRelease = GitHubRelease(
            tagName = "v0.1.1",
            title = "KrillionApps v0.1.1",
            publishedAt = "2026-12-23",
            htmlUrl = "https://github.com/pongitV/KrillionApps/releases/tag/v0.1.1",
            isPrerelease = false,
            apkAssets = apps.map { app ->
                GitHubReleaseAsset("krillion-${app.id}-debug.apk", "https://example.com/${app.id}-suite.apk", 10_000_000L)
            },
        )
        val matched = ReleaseUpdateMatcher.computeMatchedUpdates(
            apps = apps,
            installedMap = emptyMap(),
            releases = hotfixes + suiteRelease,
        )
        assertEquals(apps.size, matched.size)
        assertEquals("v0.1.1.L", matched["gallery"]?.releaseTag)
        assertFalse(matched.containsKey("video"))
        assertEquals("v0.1.1.J", matched["music"]?.releaseTag)
        assertEquals("v0.1.1", matched["notes"]?.releaseTag)
        assertEquals("v0.1.1", matched["cleaner"]?.releaseTag)
        assertEquals("v0.1.1", matched["launcher"]?.releaseTag)
        assertEquals("v0.1.1", matched["calendar"]?.releaseTag)
        assertEquals("v0.1.1", matched["vpn"]?.releaseTag)
    }

    @Test
    fun individualAppNamedReleaseFlagsOnlyTargetApps() {
        val apps = KrillionAppCatalog.allApps
        val installed = mapOf(
            "com.krillion.manager" to InstalledAppInfo(installed = true, versionName = "0.2.1"),
            "com.krillion.weather" to InstalledAppInfo(installed = true, versionName = "0.2.1"),
            "com.krillion.notes" to InstalledAppInfo(installed = true, versionName = "0.2.1"),
        )
        val releases = listOf(
            GitHubRelease(
                tagName = "v0.2.1-MANAGER1",
                title = "KrillionApps v0.2.1-MANAGER1",
                publishedAt = "2026-12-24",
                htmlUrl = "https://github.com/pongitV/KrillionApps/releases/tag/v0.2.1-MANAGER1",
                isPrerelease = false,
                apkAssets = listOf(
                    GitHubReleaseAsset("krillion-manager-debug.apk", "https://example.com/manager-1.apk", 19_000_000L),
                ),
            ),
            GitHubRelease(
                tagName = "v0.2.1-WEATHER1",
                title = "KrillionApps v0.2.1-WEATHER1",
                publishedAt = "2026-12-24",
                htmlUrl = "https://github.com/pongitV/KrillionApps/releases/tag/v0.2.1-WEATHER1",
                isPrerelease = false,
                apkAssets = listOf(
                    GitHubReleaseAsset("krillion-weather-debug.apk", "https://example.com/weather-1.apk", 19_000_000L),
                ),
            ),
            GitHubRelease(
                tagName = "v0.2.1",
                title = "KrillionApps v0.2.1",
                publishedAt = "2026-12-24",
                htmlUrl = "https://github.com/pongitV/KrillionApps/releases/tag/v0.2.1",
                isPrerelease = false,
                apkAssets = listOf(
                    GitHubReleaseAsset("krillion-manager-debug.apk", "https://example.com/manager-base.apk", 19_000_000L),
                    GitHubReleaseAsset("krillion-weather-debug.apk", "https://example.com/weather-base.apk", 19_000_000L),
                    GitHubReleaseAsset("krillion-notes-debug.apk", "https://example.com/notes-base.apk", 19_000_000L),
                ),
            ),
        )

        val matched = ReleaseUpdateMatcher.computeMatchedUpdates(apps, installed, releases)
        assertEquals(AppUpdateStatus.UPDATE_AVAILABLE, matched["manager"]?.status)
        assertEquals("v0.2.1-MANAGER1", matched["manager"]?.releaseTag)
        assertEquals(AppUpdateStatus.UPDATE_AVAILABLE, matched["weather"]?.status)
        assertEquals("v0.2.1-WEATHER1", matched["weather"]?.releaseTag)
        assertEquals(AppUpdateStatus.UP_TO_DATE, matched["notes"]?.status)
        assertEquals("v0.2.1", matched["notes"]?.releaseTag)
    }

    @Test
    fun picksHighestSemverRegardlessOfReleaseOrder() {
        val apps = KrillionAppCatalog.allApps
        val installed = mapOf(
            "com.krillion.keyboard" to InstalledAppInfo(installed = true, versionName = "0.3.2-KEYBOARD-2"),
        )
        val releases = listOf(
            GitHubRelease(
                tagName = "v0.3.2-KEYBOARD-1",
                title = "Old",
                publishedAt = "2026-12-30",
                htmlUrl = "https://example.com/1",
                isPrerelease = false,
                apkAssets = listOf(GitHubReleaseAsset("krillion-keyboard-release.apk", "https://example.com/1.apk", 10L)),
            ),
            GitHubRelease(
                tagName = "v0.3.2-KEYBOARD-6",
                title = "New",
                publishedAt = "2026-12-30",
                htmlUrl = "https://example.com/6",
                isPrerelease = false,
                apkAssets = listOf(GitHubReleaseAsset("krillion-keyboard-release.apk", "https://example.com/6.apk", 20L)),
            ),
        )
        val matched = ReleaseUpdateMatcher.computeMatchedUpdates(apps, installed, releases)
        assertEquals("v0.3.2-KEYBOARD-6", matched["keyboard"]?.releaseTag)
        assertEquals(AppUpdateStatus.UPDATE_AVAILABLE, matched["keyboard"]?.status)
    }

    @Test
    fun parsesReleasesJsonAtomAndExpandedAssets() {
        val json = """
            [
              {
                "tag_name": "v0.3.2-MANAGER-4",
                "name": "Krillion Manager v0.3.2-MANAGER-4",
                "published_at": "2026-12-30T16:50:00Z",
                "html_url": "https://github.com/pongitV/KrillionApps/releases/tag/v0.3.2-MANAGER-4",
                "prerelease": false,
                "body": "Fix rate limit",
                "assets": [
                  {
                    "name": "krillion-manager-release.apk",
                    "browser_download_url": "https://github.com/pongitV/KrillionApps/releases/download/v0.3.2-MANAGER-4/krillion-manager-release.apk",
                    "size": 2260000
                  }
                ]
              }
            ]
        """.trimIndent()
        val releases = com.krillion.manager.data.GitHubUpdateChecker.parseReleasesJson(json)
        assertEquals(1, releases.size)
        assertEquals("v0.3.2-MANAGER-4", releases[0].tagName)
        assertEquals("Fix rate limit", releases[0].body)
        assertEquals(2260000L, releases[0].apkAssets[0].sizeBytes)

        val atomXml = """
            <feed>
              <entry>
                <updated>2026-12-30T16:50:00Z</updated>
                <link rel="alternate" href="https://github.com/pongitV/KrillionApps/releases/tag/v0.3.2-CLEANER-1"/>
                <title>Krillion Cleaner v0.3.2-CLEANER-1</title>
              </entry>
            </feed>
        """.trimIndent()
        val atomEntries = com.krillion.manager.data.GitHubUpdateChecker.parseReleasesAtomEntries(atomXml)
        assertEquals(1, atomEntries.size)
        assertEquals("v0.3.2-CLEANER-1", atomEntries[0].first)
        assertEquals("2026-12-30", atomEntries[0].third)

        val html = """
            <a href="/pongitV/KrillionApps/releases/download/v0.3.2-CLEANER-1/krillion-cleaner-release.apk">APK</a>
            <a href="/pongitV/KrillionApps/releases/download/v0.3.2-CLEANER-1/krillion-cleaner-release.apk">dup</a>
        """.trimIndent()
        val assets = com.krillion.manager.data.GitHubUpdateChecker.parseExpandedAssetsHtml(html, "pongitV/KrillionApps")
        assertEquals(1, assets.size)
        assertEquals("krillion-cleaner-release.apk", assets[0].name)
        assertEquals(
            "https://github.com/pongitV/KrillionApps/releases/download/v0.3.2-CLEANER-1/krillion-cleaner-release.apk",
            assets[0].downloadUrl,
        )
    }
}
