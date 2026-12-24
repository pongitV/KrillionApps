<div align="center">

<img src="../../assets/icons/files.svg" alt="Krillion Files" width="88" />

# Krillion Files

<p><a href="README.md">Português (Brasil)</a> | <strong>English (US)</strong></p>

File explorer opening directly at device storage root, with native media chooser, LocalSend v2 (LAN + HTTP/QR), `.kenc` encryption, and batch tools.

</div>

- **Package:** `com.krillion.files`
- **Version:** `0.1.1.V`
- **Permissions:** `INTERNET`, `ACCESS_WIFI_STATE`, and `CHANGE_WIFI_MULTICAST_STATE` used on demand only for local LAN sharing; storage via SAF and `FileProvider`
- **Backup / Export:** Secure `FileProvider` intents, LocalSend LAN + browser/QR HTTP sharing, and `.zip` archives

## Features
- **Direct Root Browsing:** opens directly at device storage root (redundant top folder icon removed), with editable dropdown filters, customizable grid, bookmarks, and floating search FAB.
- **Native Image & Video Chooser:** uses `FileProvider` with `Intent.createChooser` and `clipData` to prompt gallery/player apps when tapping images or videos.
- **LocalSend v2 & LAN Transfer:** multicast LAN discovery, LocalSend v2 send/receive, browser HTTP server, and QR code sharing.
- **Power Tools:** storage treemap, Text/Hex viewer, regex batch rename, local AES-256-GCM encryption (`.kenc`), SHA-256 duplicate finder, and Zip-Slip-safe `.zip` inspector/extractor.

## Ideal Benchmark & Roadmap
- **Benchmark:** MiXplorer + Material Files + LocalSend
- **Already matched:** storage root start, native photo/video chooser (`FileProvider`), LocalSend v2 LAN + HTTP/QR, treemap, Text/Hex viewer, `.kenc`, regex batch rename, SHA-256, and `.zip`.
- **Next ideal milestones:** SMB/SFTP/FTP/WebDAV network mounts, `7z`/`tar`/`rar` archives, and root system browser.

## Build & Test

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:files:testDebugUnitTest :apps:files:assembleDebug
adb install -r "apks\debug\krillion-files-debug.apk"
```
