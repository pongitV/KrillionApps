<div align="center">

<img src="../../assets/icons/launcher.svg" alt="Krillion Launcher" width="88" />

# Krillion Launcher

<p><a href="README.md">Português (Brasil)</a> | <strong>English (US)</strong></p>

Customizable offline Android home screen combining **Nova Launcher**, **Smart Launcher 5**, and **Lawnchair**-inspired features with real wallpaper and zero telemetry.

</div>

- **Package:** `com.krillion.launcher`
- **Version:** `0.1.1.A5`
- **Permissions:** `QUERY_ALL_PACKAGES`, `REQUEST_DELETE_PACKAGES`, and `EXPAND_STATUS_BAR` (zero network access)
- **Backup / Export:** Full `.json` layout export and import centralized in `KrillionSettingsScreen`

## Features
- **Real `HOME` Screen & Custom Grid:** requests default launcher role, renders the live system wallpaper transparently, supports freeform millimetric or custom grid (`2..10` cols x `3..12` rows), optional snapping, drag-and-drop with cross-page flip, and desktop lock.
- **Native Android Widgets:** real `AppWidgetHost` support (built-in clock widget removed). Long-pressing a widget offers **native reconfiguration**, **on-screen edge resize** with 4 draggable handles, or **removal**.
- **Animated Drawer & Custom Order:** smooth slide-up animation, fixed high-contrast labels in dark AMOLED theme, **most-used app suggestions** (Lawnchair-style), editable automatic categories (Smart Launcher 5), manual reorder mode, and universal quick-math search.
- **2x2 Folders & Multi-Row Dock (Lawnchair + Nova):** 2x2 mini-icon folder previews, customizable **1 or 2-row Dock** with optional translucent backdrop, icon shapes (`Circle`, `Squircle`, `Rounded Square`, `Teardrop`), rename/hide apps, and gestures.

## Ideal Benchmark & Roadmap
- **Benchmark:** Nova Launcher + Smart Launcher 5 + Lawnchair
- **Already matched:** real wallpaper and `HOME` role, custom drag-and-drop grid with page flip, native widgets with reconfigure and on-screen resize, animated drawer with suggestions and custom order, 2x2 folders, multi-row dock, and quick-math search.
- **Next ideal milestones:** external icon packs support and scheduled automatic backups.

## Build & Test

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:launcher:testDebugUnitTest :apps:launcher:assembleDebug
adb install -r "apks\debug\krillion-launcher-debug.apk"
```
