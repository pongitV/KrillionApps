<div align="center">

<img src="../../assets/icons/manager.svg" alt="Krillion Manager" width="88" />

# Krillion Manager

<p><a href="README.md">Português (Brasil)</a> | <strong>English (US)</strong></p>

Companion manager for the Krillion suite to track installed versions, download GitHub Releases, and maintain local APK backups.

</div>

- **Package:** `com.krillion.manager`
- **Version:** `0.2.1-MANAGER1`
- **Permissions:** `INTERNET` (on demand), `REQUEST_INSTALL_PACKAGES`, and `POST_NOTIFICATIONS`
- **Backup / Export:** Local APK backups (`filesDir/backups/`) and export/install via SAF

## Features
- **Catalog (20 apps) & Editable Filters:** streamlined list without legacy categories, dropdown filter rules (`status:installed`, `status:not_installed`, `status:updates`, or app ids), floating search dialog, and package details with installed APK SHA-256 hash.
- **Internal Installer:** queries up to 300 GitHub Releases, parses individual app releases `x.x.x-APPNAMEY` (plus legacy `v0.1.1.A`..`Z`, then `A1`, `A2`, ...), downloads with progress bar, verifies SHA-256, and installs via `FileProvider`.
- **Daily Checks & Maintenance:** background updates via `JobScheduler`, auto-delete or manual cleanup of downloaded APKs, single/batch APK backup (no root), backup retention, and quick SAF restore.

## Ideal Benchmark & Roadmap
- **Benchmark:** Obtainium + F-Droid + Neo Backup
- **Already matched:** 20-app catalog without categories, up to 300 GitHub Releases, `x.x.x-APPNAMEY` individual releases and `A1`/`A2` hotfix support, daily `JobScheduler` checks, SHA-256 installer, auto APK cleanup, and backup retention.
- **Next ideal milestones:** split-APK (`APKS`/`XAPK`) install, scheduled automated backups, and custom repository feeds.

## Build & Test

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:manager:testDebugUnitTest :apps:manager:assembleDebug
adb install -r "apks\debug\krillion-manager-debug.apk"
```
