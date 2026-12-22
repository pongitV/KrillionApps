<div align="center">

<img src="../../assets/icons/gallery.svg" alt="Krillion Gallery" width="88" />

# Krillion Gallery

<p><a href="README.md">Português (Brasil)</a> | <strong>English (US)</strong></p>

Offline photo and video gallery with editable filters, EXIF/GPS inspection and stripping, and a PIN-protected private vault.

</div>

- **Package:** `com.krillion.gallery`
- **Version:** `0.1.0`
- **Permissions:** `READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO` (optional via SAF; no network access)
- **Backup / Export:** Clean JPEG sharing and saving without EXIF/GPS metadata

## Features
- **Timeline, Albums & Editable Filters:** fast grid with zoom/rotation, folder albums, floating search FAB, and editable dropdown rule filters (`type:image`, `tag:fav`, `rating:>=4`, `folder:`, `orient:`).
- **EXIF & GPS Privacy:** complete EXIF reader (camera, aperture, ISO, GPS) and clean JPEG re-encoding before sharing or saving copies.
- **Local Private Vault:** salted SHA-256 PIN lock storing media inside app-private storage.

## Ideal Benchmark & Roadmap
- **Benchmark:** Aves Libre + Fossify Gallery + Ente
- **Already matched:** offline viewer with zoom, albums, tags/annotations, editable rule filters, EXIF/GPS inspection and stripping, and PIN-locked private vault.
- **Next ideal milestones:** non-destructive photo editor (crop/rotate/adjust), map view of geotagged media, perceptual duplicate/blur photo cleaner, and hardware-accelerated RAW/AVIF/JXL decoding.

## Build & Test

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:gallery:testDebugUnitTest :apps:gallery:assembleDebug
adb install -r "apks\debug\krillion-gallery-debug.apk"
```
