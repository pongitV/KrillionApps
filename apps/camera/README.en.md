<div align="center">

<img src="../../assets/icons/camera.svg" alt="Krillion Camera" width="88" />

# Krillion Camera

<p><a href="README.md">Português (Brasil)</a> | <strong>English (US)</strong></p>

Private offline Camera2 app without location permissions, automatic EXIF/GPS stripping, and a redesigned Photo/Video interface.

</div>

- **Package:** `com.krillion.camera`
- **Version:** `0.1.1.L`
- **Permissions:** `CAMERA` (requested explicitly on open) and optional `RECORD_AUDIO` only for video recording with microphone (zero network, zero GPS)
- **Backup / Export:** Saved locally under `Pictures/KrillionCamera` and `Movies/KrillionCamera`

## Features
- **Permission Flow & Privacy:** explicit camera permission request at launch, automatic EXIF/GPS stripping on JPEG capture, and silent video recording option.
- **Redesigned Photo / Video Layout:** clear separation between Photo and Video modes, grid toggle, quick zoom and capture mode controls (top-right line histogram removed).
- **Editable Presets & Level:** customizable quick profiles in dropdown (`Clean Auto`, `Pro Manual`, `Selfie 3s`, `Silent Video`), accelerometer horizon level, manual shutter/focus, and up to 4K video profiles.

## Ideal Benchmark & Roadmap
- **Benchmark:** Open Camera + GrapheneOS Camera
- **Already matched:** explicit Camera2 permission flow, Photo/Video mode separation, direct grid/mode/zoom controls, automatic EXIF/GPS stripping, horizon level, up to 4K video, and manual controls.
- **Next ideal milestones:** DNG RAW capture, focus peaking, built-in QR scanner, and multi-frame HDR/night capture.

## Build & Test

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:camera:testDebugUnitTest :apps:camera:assembleDebug
adb install -r "apks\debug\krillion-camera-debug.apk"
```
