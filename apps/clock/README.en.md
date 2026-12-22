<div align="center">

<img src="../../assets/icons/clock.svg" alt="Krillion Clock" width="88" />

# Krillion Clock

<p><a href="README.md">Português (Brasil)</a> | <strong>English (US)</strong></p>

Offline analog and digital clock with live animated icon, world time zones, alarms, multiple timers, and lap stopwatch.

</div>

- **Package:** `com.krillion.clock`
- **Version:** `0.1.0`
- **Permissions:** None
- **Backup / Export:** JSON backup of alarms/time zones via SAF and lap splits in Markdown

## Features
- **World Clock & Sleep:** analog dial, digital clock, live animated launcher icon, meeting comparison slider across zones, and 90-minute sleep cycle calculator.
- **Editable Groups & Alarm Challenges:** customizable alarm groups with batch toggling, weekly repeats, and optional arithmetic dismissal challenge.
- **Timers, Intervals & Stopwatch:** multiple concurrent timers, editable HIIT/Pomodoro presets with live runner, and lap stopwatch with highlighted splits.
- **Interoperability:** shares lap splits in Markdown directly to **Notes**.

## Ideal Benchmark & Roadmap
- **Benchmark:** Fossify Clock + Sleep as Android
- **Already matched:** real-time animated icon, analog/digital clock, world time zones with meeting slider, recurring alarm groups, multiple timers/intervals, and lap stopwatch.
- **Next ideal milestones:** gentle fade-in volume with math/QR alarm dismissal challenges, bedtime/sleep cycle tracking, and CSV export for stopwatch laps.

## Build & Test

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:clock:testDebugUnitTest :apps:clock:assembleDebug
adb install -r "apks\debug\krillion-clock-debug.apk"
```
