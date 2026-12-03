<div align="center">

<img src="../../assets/icons/clock.svg" alt="Krillion Clock" width="88" />

# Krillion Clock

<p><a href="README.md">Português (Brasil)</a> | <strong>English (US)</strong></p>

Analog and digital clock, world time zones, alarms, multiple timers, and lap stopwatch running **100% offline**.

</div>

- **Package:** `com.krillion.clock`
- **Version:** `0.1.0`
- **Permissions:** Zero permissions
- **Backup / Export:** JSON backup of alarms/time zones via SAF and Markdown lap splits

## Features
- **World Clock:** custom analog dial, digital readout, and offline saved time zones.
- **Alarms:** countdown to next trigger and configurable weekly repeat days.
- **Timers & Stopwatch:** multiple simultaneous timers (`+1m`, quick presets) and stopwatch with fastest/slowest lap highlights.
- **Interoperability:** sends lap splits in Markdown directly to **Notes**.

## Test and build

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:clock:testDebugUnitTest :apps:clock:assembleDebug
adb install -r "apps\clock\build\outputs\apk\debug\clock-debug.apk"
```
