<div align="center">

<img src="../../assets/icons/music.svg" alt="Krillion Music" width="88" />

# Krillion Music

<p><a href="README.md">Português (Brasil)</a> | <strong>English (US)</strong></p>

Local audio player with a **Hi-Res Float32** engine, **USB DAC Bit-Perfect (Android 14+)** passthrough, compact 10-band parametric DSP, ReplayGain, multiple queues, A-B repeat, and synced `.lrc` lyrics.

</div>

- **Package:** `com.krillion.music`
- **Version:** `0.1.0`
- **Permissions:** `READ_MEDIA_AUDIO` (optional with direct SAF open) and `INTERNET` (used only on explicit user tap for LRCLIB lyrics and MusicBrainz / Cover Art Archive metadata; zero telemetry)
- **Backup / Export:** JSON backup for queues, playback positions, lyrics, and DSP settings via SAF

## Features
- **Hi-Res Float32 & Bit-Perfect Engine:** `MediaExtractor` + `MediaCodec` + `AudioTrack` pipeline in native-rate `PCM_FLOAT`, raw `MIXER_BEHAVIOR_BIT_PERFECT` passthrough on Android 14+ USB DACs, and seamless `MediaPlayer` fallback when changing speed (`0.75x` to `2.0x`).
- **Compact Audiophile DSP & AutoEQ:** biquad parametric EQ (`31 Hz` to `16 kHz`) in a slider-free **2x5 numeric stepper grid** (`KrillionValueStepper`), with **Peaking / Low-Shelf / High-Shelf**, **AutoEQ (`.txt`)** import, **Harman** preset, dropdown preset picker, pre-amp (`-12` to `+12 dB`), **ReplayGain** (Vorbis and ID3v2 `TXXX`), crossfeed, L/R balance, and soft-knee anti-clipping limiter.
- **Gapless & Background Playback:** seamless `AudioTrack` reuse across matching formats, `ForegroundService`, `MediaSession` (lock screen and Bluetooth/AVRCP), `AudioFocus`, noisy disconnect pause, **Shuffle**, **Repeat (Off/All/One)**, and **Play Next**.
- **Merged Library, Playlists & Tagging:** single-row toolbar combining browse mode (`Tracks`/`Albums`/`Artists`/`Folders`/`Playlists`) and editable dropdown filters, floating search FAB, cached cover art, dedicated **Tags** tab with **Auto-Tag (MusicBrainz + Cover Art Archive)** and **diff confirmation before replacing metadata**, `.m3u8`, and local **Spotify CSV** matching.
- **Lyrics `.lrc`, Dropdowns & A-B Loop:** local or opt-in **LRCLIB** synced lyrics (free, no API key), tap-to-seek, speed and sleep timer dropdowns, and A-B loop.

## Ideal Benchmark & Roadmap
- **Benchmark:** Neutron / USB Audio Player PRO + Poweramp + MusicBrainz Picard
- **Already matched:** Hi-Res Float32 pipeline, USB DAC bit-perfect passthrough (Android 14+), gapless playback, background `MediaSession` service, compact 10-band numeric parametric EQ, AutoEQ `.txt` import, Harman preset, ReplayGain, crossfeed, balance, soft-knee limiter, `.m3u8` + Spotify CSV local matcher, synced `.lrc` (LRCLIB opt-in), and dedicated Tags tab (MusicBrainz/CAA opt-in with diff confirmation).
- **Next ideal milestones:** direct USB Audio Class (UAC) driver for Android < 14 and DSD/DoP support, in-place file tag writing (FLAC/MP3/Opus), smart dynamic playlists, waveform seekbar, and Subsonic/Navidrome LAN streaming.

## Build & Test

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:music:testDebugUnitTest :apps:music:assembleDebug
adb install -r "apks\debug\krillion-music-debug.apk"
```
