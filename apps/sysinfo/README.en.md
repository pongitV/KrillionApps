<div align="center">

<img src="../../assets/icons/sysinfo.svg" alt="Krillion System Info" width="88" />

# Krillion System Info

<p><a href="README.md">Português (Brasil)</a> | <strong>English (US)</strong></p>

Offline inspector for OS, battery health, GPU, cameras, codecs, memory, and live sensors.

</div>

- **Package:** `com.krillion.sysinfo`
- **Version:** `0.1.0`
- **Permissions:** No network or sensitive permissions
- **Backup / Export:** Full technical report in Markdown (`.md`) via SAF or sharing

## Features
- **Summary, Local Network & Charts:** device, SoC, ABI, Build ID, bootloader, baseband, WebView, deep sleep, encryption, SELinux, ADB/root, RAM/swap/heap, partitions, local interfaces, and live sparkline charts.
- **Battery:** reported health and estimated capacity (%), thermal sparkline history, charge cycles, nominal/full/remaining mAh, current, wattage (W), temperature, voltage, and kernel thermal zones.
- **Hardware & Display Diagnostics:** per-core CPU frequencies, clock sparkline, GPU (OpenGL ES/Vulkan), cameras, HW/SW codecs, and full-screen pixel/color/multi-touch test.
- **Sensors & Editable Filters:** dropdown custom filters (`Motion`, `Wake-up`, `vendor:`, or keywords), floating search FAB, and live hardware readings.
- **Interoperability:** exports or shares the full diagnostic report in Markdown directly to **Notes**.

## Ideal Benchmark & Roadmap
- **Benchmark:** DevCheck + AIDA64 + Castro
- **Already matched:** OS/security/SELinux, battery health/cycles, CPU/GPU/ABI, display/HDR, cameras, media codecs, live sensor charts with editable filters, and Markdown export.
- **Next ideal milestones:** real-time CPU/GPU frequency and thermal overlay, storage/RAM benchmark, Wi-Fi/cellular signal analyzer, and wakelock/battery drain monitor.

## Build & Test

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:sysinfo:testDebugUnitTest :apps:sysinfo:assembleDebug
adb install -r "apks\debug\krillion-sysinfo-debug.apk"
```
