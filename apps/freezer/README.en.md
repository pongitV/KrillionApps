<div align="center">

<img src="../../assets/icons/freezer.svg" alt="Krillion App Freezer" width="88" />

# Krillion App Freezer

<p><a href="README.md">Português (Brasil)</a> | <strong>English (US)</strong></p>

Hail-style offline app freezer with real app icons, editable tag groups, whitelist protection, and Disable, Suspend, and Hide modes.

</div>

- **Package:** `com.krillion.freezer`
- **Version:** `0.1.0`
- **Permissions:** `QUERY_ALL_PACKAGES` (no network access)
- **Backup / Export:** JSON backup of groups and rules via SAF, `.sh` scripts, and Markdown report to **Notes**

## Features
- **Restriction Modes:** choose between `Disable` (`pm disable-user`), `Suspend` (`cmd package suspend`), and `Hide` (`pm hide`), with direct Root (`su`) execution or ADB/Shizuku scripts.
- **Real Icons & Badges:** displays cached installed app icons (`KrillionAppIcon`), highlighted `Frozen` badges (`KrillionBadge`), floating search FAB, and clean bottom clearance.
- **Editable Groups & Batching:** create, edit, reorder, or delete rule/tag groups (`group:social`, `state:frozen`, `type:user`) in a dropdown bar with batch freeze/unfreeze.
- **Whitelist & Policy:** automatic protection for critical system packages, configurable screen-off rules, and full configuration backup.

## Ideal Benchmark & Roadmap
- **Benchmark:** Hail + Ice Box
- **Already matched:** real app icons, editable rule/tag groups, batch freeze/unfreeze, whitelist protection, Disable/Suspend/Hide modes, Root execution, and ADB/Shizuku scripts.
- **Next ideal milestones:** native Shizuku/Dhizuku/Device Owner execution without root, home screen shortcuts to unfreeze-and-launch, and automatic re-freeze timer after screen-off via Accessibility/UsageStats.

## Build & Test

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:freezer:testDebugUnitTest :apps:freezer:assembleDebug
adb install -r "apks\debug\krillion-freezer-debug.apk"
```
