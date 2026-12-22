<div align="center">

<img src="../../assets/icons/files.svg" alt="Krillion Files" width="88" />

# Krillion Files

<p><a href="README.md">Português (Brasil)</a> | <strong>English (US)</strong></p>

Local and SAF file explorer with LocalSend v2 LAN transfer, encryption, batch regex rename, and duplicate detection.

</div>

- **Package:** `com.krillion.files`
- **Version:** `0.1.0`
- **Permissions:** `INTERNET`, `ACCESS_WIFI_STATE`, `CHANGE_WIFI_MULTICAST_STATE` used on demand only in the LAN transfer tab; storage access via SAF
- **Backup / Export:** Secure sharing via `FileProvider`, LocalSend LAN + browser HTTP/QR server, and `.zip` archives

## Features
- **Explorer & Editable Filters:** local folders and linked SAF trees with dropdown filters (create, edit, reorder, and delete), floating search FAB, favorites, and sorting.
- **LocalSend v2 & LAN:** multicast LAN discovery, LocalSend v2 compatible send/receive, embedded HTTP browser sharing server, and quick QR code access.
- **Batch Tools & Encryption:** regex batch rename with live preview plus local AES-256-GCM encryption/decryption (`.kenc`).
- **Storage & Duplicates:** local folder usage chart, SHA-256 duplicate finder, and `.zip` inspector/extractor with Zip-Slip protection.

## Ideal Benchmark & Roadmap
- **Benchmark:** MiXplorer + Material Files + LocalSend
- **Already matched:** local and SAF explorer, LocalSend v2 LAN discovery/transfer + web HTTP/QR server, AES-256-GCM `.kenc` encryption, regex batch rename, SHA-256 duplicate finder, `.zip` inspector/extractor, and editable filters.
- **Next ideal milestones:** SMB/SFTP/FTP/WebDAV network mounts, `7z`/`tar`/`rar` archive support, root filesystem browser, and built-in hex/text/code viewer with disk treemap.

## Build & Test

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:files:testDebugUnitTest :apps:files:assembleDebug
adb install -r "apks\debug\krillion-files-debug.apk"
```
