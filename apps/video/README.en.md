<div align="center">

<img src="../../assets/icons/video.svg" alt="Krillion Video" width="88" />

# Krillion Video

<p><a href="README.md">Português (Brasil)</a> | <strong>English (US)</strong></p>

Offline video player with mpv/Next Player style gestures, `.srt`/`.vtt`/`.ass` subtitles, subtitle delay sync, and A-B repeat.

</div>

- **Package:** `com.krillion.video`
- **Version:** `0.1.0`
- **Permissions:** `READ_MEDIA_VIDEO` (optional with direct SAF open; no network access)
- **Backup / Export:** Resume positions, favorites, and local preferences in JSON

## Features
- **Library & Editable Filters:** local folder listing, editable dropdown filters (`res:>=1080`, `dur_min:<2`, `dur_min:>15`, `state:in_progress`, `tag:fav`), and floating search FAB.
- **Gesture Player:** vertical drag left for brightness, right for volume, horizontal for seek, and double tap (`-10s` / `+10s`), plus touch lock and aspect ratio controls without horizontal scrolling.
- **Subtitles & Fine Controls:** `.srt`, `.vtt`, and `.ass`/`.ssa` loading via SAF, millisecond delay sync, font scaling, playback speed (`0.5x` to `2.0x`), and A-B loop.

## Ideal Benchmark & Roadmap
- **Benchmark:** mpv-android + VLC + Nova Video Player
- **Already matched:** mpv-style brightness/volume/seek gestures, `.srt`/`.vtt`/`.ass` subtitles with delay and scale controls, playback speed, A-B loop, aspect modes, touch lock, and editable filters.
- **Next ideal milestones:** FFmpeg/libmpv native backend for MKV/HEVC/AV1/EAC3/DTS software+hardware decoding, Picture-in-Picture (PiP), multi-audio/embedded subtitle track switching, and SMB/LAN streaming.

## Build & Test

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:video:testDebugUnitTest :apps:video:assembleDebug
adb install -r "apks\debug\krillion-video-debug.apk"
```
