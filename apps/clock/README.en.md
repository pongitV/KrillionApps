<div align="center">

<img src="../../assets/icons/clock.svg" alt="Krillion Clock" width="88" />

# Krillion Clock

<p><a href="README.md">Português (Brasil)</a> | <strong>English (US)</strong></p>

Offline analog and digital clock with live animated icon, science-backed sleep cycle panel, world time zones, alarms, custom timers, and stopwatch.

</div>

- **Package:** `com.krillion.clock`
- **Version:** `0.1.1.R`
- **Permissions:** `SCHEDULE_EXACT_ALARM`, `POST_NOTIFICATIONS`, `VIBRATE`, and `RECEIVE_BOOT_COMPLETED` (zero network access)
- **Backup / Export:** JSON backup of alarms/time zones via SAF and lap export in CSV/Markdown

## Features
- **Sleep Cycle at Top of Alarms Tab:** animated **Sun or Moon** icon based on the chosen wake time, direct custom wake time input, cycle breakdown button (90 min cycles), science-backed recommended hours by age, and sleep tips.
- **Simplified World Clock:** timezone meeting comparison with a single direct time input field (slider removed).
- **Custom Timers & Stopwatch:** create custom timers directly alongside quick presets (Interval/Pomodoro/HIIT modes and redundant custom button removed) plus lap stopwatch with CSV export.
- **Interoperability:** shares stopwatch laps in Markdown straight to **Notes**.

## Ideal Benchmark & Roadmap
- **Benchmark:** Fossify Clock + Sleep as Android
- **Already matched:** live animated icon, sleep cycle with Sun/Moon animation and age science guide, direct timezone input, recurring alarms, custom timers, and CSV stopwatch.
- **Next ideal milestones:** gradual fade-in volume with math/QR dismissal challenges and sensor-based sleep tracking.

## Build & Test

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:clock:testDebugUnitTest :apps:clock:assembleDebug
adb install -r "apks\debug\krillion-clock-debug.apk"
```
