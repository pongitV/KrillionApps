<div align="center">

<img src="../../assets/icons/camera.svg" alt="Krillion Camera" width="88" />

# Krillion Camera

<p><a href="README.md">Português (Brasil)</a> | <strong>English (US)</strong></p>

Private offline Camera2 app without location permission, featuring automatic EXIF/GPS stripping and compact controls.

</div>

- **Package:** `com.krillion.camera`
- **Version:** `0.1.0`
- **Permissions:** `CAMERA` and optional `RECORD_AUDIO` only when recording video with microphone (no network, no GPS)
- **Backup / Export:** Saves directly to `Pictures/KrillionCamera` and `Movies/KrillionCamera`

## Features
- **Privacy by Default:** automatic EXIF metadata stripping on JPEG capture and optional mic-free video recording.
- **Editable Presets:** create, edit, reorder, or delete quick profiles (`Clean Auto`, `Pro Manual`, `Selfie 3s`, `Silent Video`) via dropdown.
- **Advanced Viewfinder & Compact Controls:** live luminance histogram, accelerometer horizon level, EV compensation via **numeric stepper (`-6..+6`)**, and 2 compact dropdown rows for `ISO`, `Grid`, `WB`, `Timer`, `Burst`, and `Zoom`.

## Ideal Benchmark & Roadmap
- **Benchmark:** Open Camera + GrapheneOS Camera
- **Already matched:** Camera2 live preview, automatic EXIF/GPS stripping, editable presets, live histogram, horizon level, EV numeric stepper, compact ISO/Grid/WB/Timer/Burst/Zoom dropdowns, and photo/video capture.
- **Next ideal milestones:** DNG RAW capture, manual shutter speed and manual focus with focus peaking, QR/barcode scanner mode, and HDR/night multi-frame capture with video bitrate/FPS profiles.

## Build & Test

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:camera:testDebugUnitTest :apps:camera:assembleDebug
adb install -r "apks\debug\krillion-camera-debug.apk"
```
