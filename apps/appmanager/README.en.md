<div align="center">

<img src="../../assets/icons/appmanager.svg" alt="Krillion App Manager" width="88" />

# Krillion App Manager

<p><a href="README.md">Português (Brasil)</a> | <strong>English (US)</strong></p>

Deep package inspector, offline tracker scanner, and Canta-style debloat tool for Android.

</div>

- **Package:** `com.krillion.appmanager`
- **Version:** `0.1.0`
- **Permissions:** `QUERY_ALL_PACKAGES` (no network access)
- **Backup / Export:** APK and `.sh` script export via SAF, plus Markdown audit sharing to **Notes**

## Features
- **Full Inspector & Merged Toolbar:** lists user and system packages with **cached real app icons**, single-row dropdown for sort (`Name`, `Size`, `Updated`, `Trackers`) and editable filters (`type:user`, `debloat:recommended`, `trackers:true`, `size_mb:>50`), floating search FAB, `KrillionBadge` chips, permissions, exported components, and SHA-256.
- **Canta-style Debloat & SDK Scanner:** offline safety tiers (`Recommended`, `Advanced`, `Expert`, `Unsafe`) and automatic telemetry/ad SDK signature detection.
- **ADB / Shizuku / Root Scripts:** action dropdown (`pm uninstall`, `cmd package install-existing`, `disable`, `enable`) for batch scripts and direct `su` execution when available.

## Ideal Benchmark & Roadmap
- **Benchmark:** MuntashirAkon App Manager + Canta
- **Already matched:** real app icons, merged single-row sort/filter toolbar, offline tracker SDK scanner, Canta-style debloat tiers, package inspector, and ADB/Shizuku/Root script generator.
- **Next ideal milestones:** direct Shizuku Binder IPC execution (no manual copy-paste), APK/split-APK extractor and signer, per-app firewall/AppOps/component blocker, and signature/permission diff on updates.

## Build & Test

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:appmanager:testDebugUnitTest :apps:appmanager:assembleDebug
adb install -r "apks\debug\krillion-appmanager-debug.apk"
```
