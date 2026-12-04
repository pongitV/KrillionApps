<div align="center">

<img src="../../assets/icons/manager.svg" alt="Krillion Manager" width="88" />

# Krillion Manager

<p><a href="README.md">Português (Brasil)</a> | <strong>English (US)</strong></p>

Krillion suite manager to track installed versions, download GitHub releases, and maintain local APK backups.

</div>

- **Package:** `com.krillion.manager`
- **Version:** `0.1.0`
- **Permissions:** `INTERNET` (on demand) and `REQUEST_INSTALL_PACKAGES`
- **Backup / Export:** Local copies of installed APKs (`filesDir/backups/`) and export/install via SAF

## Features
- **Catalog (19 apps):** category filters, install status, and update indicators.
- **Internal installer:** direct download from GitHub Releases with progress bar, SHA-256 verification, and `FileProvider`.
- **APK maintenance:** single or batch backup (rootless), quick restore, local `.apk` install via SAF, and cache cleanup.

## Test and build

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:manager:testDebugUnitTest :apps:manager:assembleDebug
adb install -r "apps\manager\build\outputs\apk\debug\manager-debug.apk"
```
