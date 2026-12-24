<div align="center">

<img src="../../assets/icons/music.svg" alt="Krillion Music" width="88" />

# Krillion Music

<p><a href="README.md">Português (Brasil)</a> | <strong>English (US)</strong></p>

Local music player with **Hi-Res Float32** engine, **USB DAC Bit-Perfect (Android 14+)**, animated ocean-wave shrimp spectrogram, swipeable LRCLIB lyrics, and sectioned DSP.

</div>

- **Package:** `com.krillion.music`
- **Version:** `0.1.1.C`
- **Permissions:** `READ_MEDIA_AUDIO`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`, `POST_NOTIFICATIONS`, and `INTERNET` (on demand only for LRCLIB lyrics and MusicBrainz / Cover Art Archive tags/covers; zero telemetry)
- **Backup / Export:** JSON backup of playback positions, lyrics, and DSP settings via SAF

## Features
- **Audiophile Defaults (Hi-Res Float32 / FLAC):** clean FLAC and Hi-Res playback enabled with best-quality defaults, `PCM_FLOAT` pipeline, USB DAC bit-perfect (API 34+), UAC/DSD/DoP (NDK), gapless, `MediaSession`, and **true shuffle**.
- **Minimal Player, Lyrics & Spectrogram:** centered high-res artwork on pure black with rounded-square play/pause controls, **blue ocean-wave spectrogram with swimming shrimp**, **Spotify-style swipe-on-cover lyrics** (auto-fetched via LRCLIB), and full-width rows for **A-B Loop** (above speed), speed, and custom sleep timer.
- **Direct Library & Full Search:** previous/next controls step straight through the library (Queue tab removed), search matches songs, artists, and albums, and edge-to-edge album art displays artist above album with format, size, quality, and duration.
- **Sectioned DSP & Auto-Tag Preview:** Equalizers on top (10-band + AutoEQ), dedicated **universal/track/album ReplayGain** row (legacy bass boost removed), side-by-side preamp/balance, and Tags tab with **before/after preview** including artwork comparison.

## Ideal Benchmark & Roadmap
- **Benchmark:** Neutron / USB Audio Player PRO + Poweramp + MusicBrainz Picard
- **Already matched:** clean Hi-Res Float32/FLAC defaults, USB DAC bit-perfect, UAC/DSD/DoP (NDK), shrimp spectrogram, swipeable LRCLIB lyrics, Auto-Tag before/after preview, sectioned DSP with full ReplayGain, true shuffle, and unified search.
- **Next ideal milestones:** APE/WavPack/TTA decoding (FFmpeg) and universal in-place tag writing.

## Build & Test

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:music:testDebugUnitTest :apps:music:assembleDebug
adb install -r "apks\debug\krillion-music-debug.apk"
```
