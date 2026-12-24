<div align="center">

<img src="../../assets/icons/video.svg" alt="Krillion Video" width="88" />

# Krillion Video

<p><a href="README.md">Português (Brasil)</a> | <strong>English (US)</strong></p>

Offline video player powered by **Media3 ExoPlayer** with Picture-in-Picture, expanded A-B loop, and a built-in KineMaster-style **Video Editor**.

</div>

- **Package:** `com.krillion.video`
- **Version:** `0.1.1.G`
- **Permissions:** `READ_MEDIA_VIDEO` (optional with SAF picker; zero network)
- **Backup / Export:** Resume positions, favorites, and local preferences in JSON; edited videos exported via Media3 Transformer

## Features
- **Media3 ExoPlayer & PiP:** stable playback engine, Picture-in-Picture (PiP), variable speed, and decluttered controls (**volume/brightness swipe gestures removed**, along with redundant view/subtitle player buttons).
- **Expanded Horizontal A-B Loop:** larger, detailed horizontal control for precise segment looping.
- **KineMaster-Style Video Editor:** clip splitting, **drag-and-drop and quick clip reordering**, adjustments, and local export via Media3 Transformer.
- **Music-Aligned Library:** shares the updated card layout from Krillion Music, with customizable grid, editable filters, and floating search FAB.

## Ideal Benchmark & Roadmap
- **Benchmark:** mpv-android + VLC + KineMaster
- **Already matched:** stable Media3 ExoPlayer engine, updated library cards, PiP, expanded horizontal A-B loop, and Video Editor with split, drag-and-drop reorder, and export.
- **Next ideal milestones:** libmpv/FFmpeg backend for legacy codecs (DTS/AV1), embedded multi-track switching, and SMB/LAN streaming.

## Build & Test

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:video:testDebugUnitTest :apps:video:assembleDebug
adb install -r "apks\debug\krillion-video-debug.apk"
```
