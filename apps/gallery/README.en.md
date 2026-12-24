<div align="center">

<img src="../../assets/icons/gallery.svg" alt="Krillion Gallery" width="88" />

# Krillion Gallery

<p><a href="README.md">Português (Brasil)</a> | <strong>English (US)</strong></p>

Offline photo and video gallery with unified timeline, 4-thumbnail album covers, **Photo Studio** editor, EXIF/GPS stripping, and PIN vault.

</div>

- **Package:** `com.krillion.gallery`
- **Version:** `0.1.1.J`
- **Permissions:** `READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO`, and `READ_MEDIA_VISUAL_USER_SELECTED` (zero network access)
- **Backup / Export:** Clean JPEG sharing and saving stripped of EXIF/GPS metadata

## Features
- **Unified Timeline & 4-Cover Albums:** displays both photos and videos sorted newest-first, play badge strictly on video covers, 4-image mosaic album covers, and customizable grid.
- **Locked Zoom & Horizontal Swipe Viewer:** pinch zoom/pan clamped inside the image bounds (no escaping into black background) and smooth horizontal swipe across photos and videos.
- **Full Photo Studio Editor:** image-over-image overlays, clean crop screen without checkerboard background, background eraser, rotation, and interactive non-destructive adjustments.
- **EXIF/GPS Privacy & Vault:** high-contrast dark-theme action icons, EXIF/GPS strip before sharing, and PIN-locked local vault (duplicate cleanup moved exclusively to **Krillion Cleaner**).

## Ideal Benchmark & Roadmap
- **Benchmark:** Aves Libre + Fossify Gallery + Ente
- **Already matched:** unified photo/video timeline, 4-cover albums, locked zoom, horizontal swipe, full Photo Studio editor, editable filters, EXIF/GPS stripping, and PIN vault.
- **Next ideal milestones:** offline interactive geotag map and accelerated RAW/AVIF/JXL decoding.

## Build & Test

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:gallery:testDebugUnitTest :apps:gallery:assembleDebug
adb install -r "apks\debug\krillion-gallery-debug.apk"
```
