<div align="center">

<img src="../../assets/icons/appmanager.svg" alt="Krillion App Manager" width="88" />

# Krillion App Manager

<p><a href="README.md">Português (Brasil)</a> | <strong>English (US)</strong></p>

Full-screen package inspector with AppOps tab, offline tracker scanner, and GitHub Canta/UAD-NG debloat lists.

</div>

- **Package:** `com.krillion.appmanager`
- **Version:** `0.1.1.Y`
- **Permissions:** `QUERY_ALL_PACKAGES` and `INTERNET` (on demand to refresh the GitHub Canta/UAD-NG debloat list)
- **Backup / Export:** APK export and Markdown audit report to **Notes**

## Features
- **Full-Screen Inspector:** tapping an app opens full details with scrollable tabs (`Overview` and permissions), exported components, SHA-256 checksum, and AppOps-style permission toggles.
- **AppOps Tab:** replaces the legacy scripts tab, grouping packages by full permission name so you can inspect and toggle which apps use each permission.
- **Canta / UAD-NG Debloat:** fetches the categorized GitHub list with **real app icons** and **color-coded recommendation badges** (`Recommended`, `Advanced`, `Expert`, `Unsafe`).
- **Snapshot/Diff & Trackers:** version and permission diffing, offline telemetry/ad SDK scanner, customizable grid, and editable dropdown filters.

## Ideal Benchmark & Roadmap
- **Benchmark:** MuntashirAkon App Manager + Canta
- **Already matched:** AppOps tab grouped by full permission, GitHub Canta/UAD-NG debloat with icons and color badges, full-screen scrollable inspector, offline tracker scanner, and snapshot/diff.
- **Next ideal milestones:** direct Shizuku Binder IPC execution, split-APK extractor/signer, and per-app firewall.

## Build & Test

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:appmanager:testDebugUnitTest :apps:appmanager:assembleDebug
adb install -r "apks\debug\krillion-appmanager-debug.apk"
```
