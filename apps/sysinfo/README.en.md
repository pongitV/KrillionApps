<div align="center">

<img src="../../assets/icons/sysinfo.svg" alt="Krillion System Info" width="88" />

# Krillion System Info

<p><a href="README.md">Português (Brasil)</a> | <strong>English (US)</strong></p>

Local monitor for hardware, memory, battery, and sensors that runs **100% offline** with no network permissions.

</div>

- **Package:** `com.krillion.sysinfo`
- **Version:** `0.1.0`
- **Permissions:** Zero dangerous or network permissions
- **Backup / Export:** Technical report in Markdown (`.md`) via SAF or system share

## Features
- **Overview:** device model, Android version, security patch, kernel, uptime, RAM/storage bars, and live battery metrics.
- **Hardware:** CPU cores, ABIs, frequency ranges, display resolution, refresh rate, and HDR capabilities.
- **Sensors:** searchable sensor list with live hardware readout.
- **Interoperability:** exports or shares full diagnostics in Markdown directly to **Notes**.

## Test and build

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:sysinfo:testDebugUnitTest :apps:sysinfo:assembleDebug
adb install -r "apps\sysinfo\build\outputs\apk\debug\sysinfo-debug.apk"
```
