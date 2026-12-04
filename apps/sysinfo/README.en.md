<div align="center">

<img src="../../assets/icons/sysinfo.svg" alt="Krillion System Info" width="88" />

# Krillion System Info

<p><a href="README.md">Português (Brasil)</a> | <strong>English (US)</strong></p>

Complete system inspector covering battery health, GPU, cameras, codecs, memory, security diagnostics, and live sensors, running **100% offline** with zero extra permissions.

</div>

- **Package:** `com.krillion.sysinfo`
- **Version:** `0.1.0`
- **Permissions:** Zero dangerous or network permissions
- **Backup / Export:** Full technical report in Markdown (`.md`) via SAF or system share

## Features
- **Overview:** device, SoC, architecture, Build ID, bootloader, baseband, WebView, deep sleep, encryption, ADB/root check, RAM/swap/buffers/VM heap, and `/data` + `/system` partitions.
- **Battery:** reported health and estimated capacity health (%), charge cycles, design/full/remaining mAh, live/average current, wattage, temperature, voltage, charge ETA, battery saver, and kernel thermal zones.
- **Hardware:** per-core CPU frequencies and governors, GPU (OpenGL ES, EGL renderer, Vulkan), display (physical inches, DPI bucket, refresh modes, HDR formats, wide color gamut, brightness), cameras, HW/SW media codecs, and device capabilities.
- **Sensors:** searchable list with wake-up flag and real-time hardware readout dialog.
- **Interoperability:** exports or shares full diagnostics in Markdown directly to **Notes**.

## Test and build

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:sysinfo:testDebugUnitTest :apps:sysinfo:assembleDebug
adb install -r "apps\sysinfo\build\outputs\apk\debug\sysinfo-debug.apk"
```
