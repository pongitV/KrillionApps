<div align="center">

<img src="../../assets/icons/cleaner.svg" alt="Krillion Cleaner" width="88" />

# Krillion Cleaner

<p><a href="README.md">Português (Brasil)</a> | <strong>English (US)</strong></p>

Offline storage cleaner inspired by SD Maid SE / Pro for removing leftovers, empty folders, duplicates, and analyzing local space usage.

</div>

- **Package:** `com.krillion.cleaner`
- **Version:** `0.2.0`
- **Permissions:** `MANAGE_EXTERNAL_STORAGE` and `QUERY_ALL_PACKAGES` (zero network access, zero telemetry)
- **Backup / Export:** Permanent deletion only after explicit user confirmation

## Features
- **CorpseFinder, SystemCleaner & AppCleaner:** detects leftover folders from uninstalled apps, empty directories, temp/log files (`.tmp`, `.log`, `.bak`), thumbnails, old APKs, and accessible caches.
- **SHA-256 Deduplicator:** finds identical photos, videos, audio files, and documents with quick actions to keep the newest or oldest copy.
- **StorageAnalyzer & Quick Swiper:** storage breakdown by category, largest files overview, and fast swipe-style review (Keep / Delete) for large files.
- **Direct Controls & Editable Filters:** direct numeric inputs for minimum size and age (`KrillionDirectNumberInput`), customizable grid, and editable dropdown filters (`type:corpse`, `type:temp`, `type:empty`, `type:apk`, `type:cache`).

## Ideal Benchmark & Roadmap
- **Benchmark:** SD Maid SE / Pro
- **Already matched:** CorpseFinder, SystemCleaner, AppCleaner (accessible caches), SHA-256 Deduplicator, StorageAnalyzer, Quick Swiper, custom numeric thresholds, and editable filters.
- **Next ideal milestones:** Accessibility/Shizuku automation for clearing private third-party app caches and scheduled local cleanup runs.

## Build & Test

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:cleaner:testDebugUnitTest :apps:cleaner:assembleDebug
adb install -r "apks\debug\krillion-cleaner-debug.apk"
```
