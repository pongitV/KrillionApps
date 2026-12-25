<div align="center">

<img src="../../assets/icons/freezer.svg" alt="Krillion App Freezer" width="88" />

# Krillion App Freezer

<p><a href="README.md">Português (Brasil)</a> | <strong>English (US)</strong></p>

Offline Hail-style app freezer with `Unfrozen`, `Frozen`, and `Policy` tabs, real icons, protection whitelist, and Disable, Suspend, and Hide modes.

</div>

- **Package:** `com.krillion.freezer`
- **Version:** `0.2.3`
- **Permissions:** `QUERY_ALL_PACKAGES` (zero network access)
- **Backup / Export:** JSON backup of rules and whitelist via SAF, `.sh` scripts, and Markdown report to **Notes**

## Features
- **Streamlined Tabs:** clean organization across `Unfrozen`, `Frozen`, and `Policy` without extra group creation.
- **Restriction Modes:** choose `Disable` (`pm disable-user`), `Suspend` (`cmd package suspend`), or `Hide` (`pm hide`), with direct Root (`su`) execution or ready-to-run ADB/Shizuku scripts.
- **Real Icons & Editable Grid:** cached installed icons (`KrillionAppIcon`), `Frozen` badge (`KrillionBadge`), floating search FAB, and customizable grid/sorting.
- **Whitelist & Policy:** automatic protection for core system packages and custom auto-freeze delay via direct numeric input (`KrillionDirectNumberInput`).

## Ideal Benchmark & Roadmap
- **Benchmark:** Hail + Ice Box
- **Already matched:** `Unfrozen`/`Frozen`/`Policy` tabs, custom auto-freeze delay, real app icons, protection whitelist, `Disable`/`Suspend`/`Hide` modes, Root execution, and ADB/Shizuku scripts.
- **Next ideal milestones:** native rootless Shizuku/Dhizuku/Device Owner execution and automatic screen-off re-freeze via Accessibility/UsageStats.

## Build & Test

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:freezer:testDebugUnitTest :apps:freezer:assembleDebug
adb install -r "apks\debug\krillion-freezer-debug.apk"
```
