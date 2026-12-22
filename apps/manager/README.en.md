<div align="center">

<img src="../../assets/icons/manager.svg" alt="Krillion Manager" width="88" />

# Krillion Manager

<p><a href="README.md">Português (Brasil)</a> | <strong>English (US)</strong></p>

Companion manager for the Krillion suite to track installed versions, download GitHub Releases, and maintain local APK backups.

</div>

- **Package:** `com.krillion.manager`
- **Version:** `0.1.0`
- **Permissions:** `INTERNET` (on demand) and `REQUEST_INSTALL_PACKAGES`
- **Backup / Export:** Local APK backups (`filesDir/backups/`) and export/install via SAF

## Features
- **Catalog (19 apps) & Editable Filters:** dropdown filter rules (`status:installed`, `status:updates`, `cat:*`, or keywords), floating search dialog, and package details with installed APK SHA-256 hash.
- **Internal Installer:** direct GitHub Releases download with progress indicator, SHA-256 verification, and `FileProvider`.
- **APK Maintenance:** single or batch APK backup (no root), quick restore, local `.apk` install via SAF, and cache cleanup.

## Ideal Benchmark & Roadmap
- **Benchmark:** Obtainium + F-Droid + Neo Backup
- **Already matched:** GitHub Releases update checker, SHA-256 APK installer, and local APK backup catalog.
- **Next ideal milestones:** background update notifications, delta/split-APK (`APKS`/`XAPK`) install, scheduled automated backups, and custom repository feeds.

## Build & Test

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:manager:testDebugUnitTest :apps:manager:assembleDebug
adb install -r "apks\debug\krillion-manager-debug.apk"
```
