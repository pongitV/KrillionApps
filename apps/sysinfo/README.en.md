<div align="center">

<img src="../../assets/icons/sysinfo.svg" alt="Krillion System Info" width="88" />

# Krillion System Info

<p><a href="README.md">Português (Brasil)</a> | <strong>English (US)</strong></p>

Offline system inspector with **continuous real-time sampling**, animated sparklines, battery health, CPU/GPU, Wi-Fi Analyzer, benchmark, and live sensors.

</div>

- **Package:** `com.krillion.sysinfo`
- **Version:** `0.1.1`
- **Permissions:** No network or sensitive permissions
- **Backup / Export:** Full technical report in Markdown (`.md`) via SAF or share

## Features
- **Continuous Real-Time Sampling:** while the app is open, live metrics and **animated sparklines** update automatically (even for small fluctuations) without manual refreshes.
- **Summary, Local Network & Benchmark:** device, SoC, ABI, Build ID, bootloader, baseband, WebView, deep sleep, encryption, SELinux, ADB/root, RAM/swap/heap, partitions, Wi-Fi analyzer, and local CPU/I/O benchmark.
- **Battery & Thermals:** reported health and estimated capacity (%), live thermal sparkline, charge cycles, mAh, current, wattage (W), voltage, and kernel thermal zones.
- **Hardware, Display & Sensors:** per-core CPU, GPU (OpenGL ES/Vulkan), cameras, HW/SW codecs, display/multi-touch test, customizable grid, editable dropdown filters, and Markdown share to **Notes**.

## Ideal Benchmark & Roadmap
- **Benchmark:** DevCheck + AIDA64 + Castro
- **Already matched:** continuous live sampling with animated sparklines, OS/SELinux, battery health/cycles, CPU/GPU, Wi-Fi Analyzer, CPU/I/O benchmark, display/multi-touch, live sensors, and Markdown export.
- **Next ideal milestones:** floating thermal/CPU/GPU clock overlay, cellular analyzer, and wakelock monitor.

## Build & Test

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:sysinfo:testDebugUnitTest :apps:sysinfo:assembleDebug
adb install -r "apks\debug\krillion-sysinfo-debug.apk"
```
