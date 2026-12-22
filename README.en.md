<div align="center">

<img src="assets/icons/manager.svg" alt="Krillion Manager" width="112" />

# KrillionApps

<p><a href="README.md">Português (Brasil)</a> | <strong>English (US)</strong></p>

Open-source Android app suite (**GNU GPLv3**) built for offline use, private local storage, and zero telemetry.

All apps share a common **Jetpack Compose** foundation: AMOLED (`#000000` / `#FF6D1A`) and Light (`#FFFFFF` / `#5A5E66`) themes, centered adaptive icons with Android 13+ Themed Icons support, **dropdown selectors** with zero horizontal filter scrolling, **floating search FAB** dialogs, unified action input bars (`KrillionActionInputBar`), centralized Export/Import inside Settings (`KrillionSettingsScreen`), standardized tokens (`KrillionTokens`), and full English (US) and Portuguese (Brazil) localization.

<p>
  <img src="https://img.shields.io/badge/Kotlin-2.3.0-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin" />
  <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
  <img src="https://img.shields.io/badge/Android-API%2026%2B-3DDC84?style=for-the-badge&logo=android&logoColor=black" alt="Android API 26+" />
  <img src="https://img.shields.io/badge/Gradle-9.3.1-02303A?style=for-the-badge&logo=gradle&logoColor=white" alt="Gradle" />
  <img src="https://img.shields.io/badge/License-GPLv3-FF7A22?style=for-the-badge&logo=gnu&logoColor=white" alt="GNU GPLv3" />
</p>

</div>

---

## Available Apps

| Icon | App | Version | Description | Documentation |
| :---: | :--- | :---: | :--- | :--- |
| <img src="assets/icons/manager.svg" alt="Krillion Manager" width="44" /> | **Krillion Manager** | `v0.1.0` | App catalog, GitHub Releases updater (daily background checks via `JobScheduler`), SHA-256 APK installer, and local backup retention. | [Read README](apps/manager/README.en.md) |
| <img src="assets/icons/calculator.svg" alt="Calculator" width="44" /> | **Calculator** | `v0.1.0` | Scientific calculator, `Canvas` graphing, `2x2`/`3x3` matrices, symbolic/numeric solver, unit converter, programmer mode, and formulas. | [Read README](apps/calculator/README.en.md) |
| <img src="assets/icons/notes.svg" alt="Notes" width="44" /> | **Notes** | `v0.1.0` | Local editor with Markdown, wikilinks, interactive graph view, regex search, checklists, vector drawing, folders, PIN, and PDF/MD/JSON export. | [Read README](apps/notes/README.en.md) |
| <img src="assets/icons/tasks.svg" alt="Tasks" width="44" /> | **Tasks** | `v0.1.0` | Tasks and subtasks with Kanban board, Eisenhower matrix, natural-language dates, Pomodoro stats, recurrence, and home widget. | [Read README](apps/tasks/README.en.md) |
| <img src="assets/icons/clock.svg" alt="Clock" width="44" /> | **Clock** | `v0.1.0` | Analog/digital clock with live animated icon, world time zones, recurring alarms, multiple timers, lap stopwatch, and CSV export in Settings. | [Read README](apps/clock/README.en.md) |
| <img src="assets/icons/sysinfo.svg" alt="System Info" width="44" /> | **System Info** | `v0.1.0` | Diagnostics: OS/security, battery health, CPU/GPU, Wi-Fi analyzer, local benchmark, display/multi-touch test, live sensors, and Markdown report. | [Read README](apps/sysinfo/README.en.md) |
| <img src="assets/icons/calendar.svg" alt="Calendar" width="44" /> | **Calendar** | `v0.1.0` | Monthly, weekly, 3-day timeline, and agenda views with per-event time zones, global recurrence search, free slots, and `.ics` (RFC 5545). | [Read README](apps/calendar/README.en.md) |
| <img src="assets/icons/contacts.svg" alt="Contacts" width="44" /> | **Contacts** | `v0.1.0` | Local contacts manager with favorites, editable groups, custom fields, duplicate merge, Calendar/ICS birthdays, QR vCard, and `.vcf`. | [Read README](apps/contacts/README.en.md) |
| <img src="assets/icons/files.svg" alt="Files" width="44" /> | **Files** | `v0.1.0` | Local, SAF, and LocalSend v2 (LAN + HTTP/QR) explorer with storage treemap, Text/Hex viewer, `.kenc`, regex rename, duplicates, and `.zip`. | [Read README](apps/files/README.en.md) |
| <img src="assets/icons/weather.svg" alt="Weather" width="44" /> | **Weather** | `v0.1.0` | FOSS Open-Meteo client with MET Norway fallback, local severe alerts, home widget, AQI, pollen, UV/solar ephemeris, and moon phase. | [Read README](apps/weather/README.en.md) |
| <img src="assets/icons/appmanager.svg" alt="App Manager" width="44" /> | **App Manager** | `v0.1.0` | Package inspector with real icons, version/permission snapshot diff, tracker scanner, Canta debloat, and ADB/Root scripts. | [Read README](apps/appmanager/README.en.md) |
| <img src="assets/icons/freezer.svg" alt="App Freezer" width="44" /> | **App Freezer** | `v0.1.0` | Hail-style freezer with real icons, 1-tap pinned launch shortcuts, editable tag groups, whitelist, batching, and Disable/Suspend/Hide modes. | [Read README](apps/freezer/README.en.md) |
| <img src="assets/icons/gallery.svg" alt="Gallery" width="44" /> | **Gallery** | `v0.1.0` | Local gallery with non-destructive editor, GPS clusters, duplicate detector, rule filters, EXIF/GPS stripping, and PIN-locked private vault. | [Read README](apps/gallery/README.en.md) |
| <img src="assets/icons/music.svg" alt="Music" width="44" /> | **Music** | `v0.1.0` | Hi-Res Float32 engine, USB DAC bit-perfect (API 34+), smart playlists, waveform, 10-band EQ/AutoEQ, `.m3u8`/Spotify CSV, and Tags/LRCLIB. | [Read README](apps/music/README.en.md) |
| <img src="assets/icons/video.svg" alt="Video" width="44" /> | **Video** | `v0.1.0` | Offline video player with Picture-in-Picture (PiP), mpv-style gestures, `.srt`/`.vtt`/`.ass` subtitles with delay/scale, speed, and A-B loop. | [Read README](apps/video/README.en.md) |
| <img src="assets/icons/camera.svg" alt="Camera" width="44" /> | **Camera** | `v0.1.0` | Private Camera2 app without GPS, EXIF stripping, manual shutter/focus, live clipping histogram, up to 4K video profiles, and level. | [Read README](apps/camera/README.en.md) |
| <img src="assets/icons/phone.svg" alt="Phone" width="44" /> | **Phone** | `v0.1.0` | Offline T9 dialer, Dual SIM selection, speed dial, editable call-log filters, `.txt`/`.csv` spam list import, and regex call blocker. | [Read README](apps/phone/README.en.md) |
| <img src="assets/icons/messages.svg" alt="Messages" width="44" /> | **Messages** | `v0.1.0` | Offline SMS inbox with OTP extractor, 1-tap > 24h OTP archive, regex spam rules, scheduled sends, and quick templates. | [Read README](apps/messages/README.en.md) |
| <img src="assets/icons/email.svg" alt="Email" width="44" /> | **Email** | `v0.1.0` | Direct IMAP/SMTP mail client with unified multi-account inbox, MIME attachment badges, tracking-pixel shield, and URL tracker stripping. | [Read README](apps/email/README.en.md) |
| <img src="assets/icons/launcher.svg" alt="Launcher" width="44" /> | **Launcher** | `v0.1.0` | Offline home screen combining Nova Launcher and Smart Launcher 5: auto categories, thumb zone, grid/dock, folders, gestures, and quick-math search. | [Read README](apps/launcher/README.en.md) |

---

## Ideal Benchmark & Roadmap

Detailed wave tracking and remaining milestones live in [docs/ROADMAP.md](docs/ROADMAP.md).

| App | Ideal benchmark | Already matched | Next milestones (native / external) |
| :--- | :--- | :--- | :--- |
| **Manager** | Obtainium + F-Droid + Neo Backup | GitHub Releases, SHA-256 installer, backup retention, daily `JobScheduler` check | APKS/XAPK install, scheduled backups, custom feeds |
| **Calculator** | GeoGebra + WolframAlpha + NumWorks | Scientific, graphs, `2x2`/`3x3` matrices, symbolic/ODE/Taylor solver, units, programmer | Polar/implicit plots, LaTeX, advanced finance/statistics |
| **Notes** | Obsidian + Saber + Standard Notes | Markdown, wikilinks/backlinks, graph view, regex search, canvas, checklists, PIN, PDF/MD/JSON | Voice notes, encrypted local sync (WebDAV/Syncthing) |
| **Tasks** | Tasks.org + Todoist + TickTick | Kanban, Eisenhower matrix, NLP dates, Pomodoro stats, subtasks, recurrence, widget | CalDAV/Taskwarrior sync |
| **Clock** | Fossify Clock + Sleep as Android | Animated icon, world zones/slider, alarms/groups, timers, stopwatch, CSV export | Fade-in and math/QR dismissal, sleep tracking |
| **System Info** | DevCheck + AIDA64 + Castro | OS/SELinux, battery health, CPU/GPU, Wi-Fi Analyzer, CPU/I/O benchmark, display/touch, sensors | Floating thermal/clock overlay, cellular analyzer, wakelocks |
| **Calendar** | Etar + Fossify + Proton Calendar | Month, ISO week, 3-day grid, event timezones, global search, agenda, free slots, `.ics` | CalDAV/DAVx5 sync |
| **Contacts** | Fossify Contacts + Simple Contacts | Favorites, groups, custom fields, duplicate merge, Calendar/ICS birthdays, QR vCard, `.vcf` | CardDAV sync, photo crop + Phone Caller ID, private vault |
| **Files** | MiXplorer + Material Files + LocalSend | Local/SAF, LocalSend v2 LAN + HTTP/QR, storage treemap, Text/Hex viewer, `.kenc`, regex, `.zip` | SMB/SFTP/FTP/WebDAV, 7z/tar/rar, root browser |
| **Weather** | Breezy Weather | Open-Meteo + MET Norway fallback, severe alerts, home widget, AQI, pollen, UV/ephemeris, moon | Interactive rain/wind radar map |
| **App Manager** | MuntashirAkon App Manager + Canta | Real icons, snapshot/diff, SDK scanner, Canta debloat, inspector, ADB/Root scripts | Direct Shizuku Binder IPC, split-APK extractor/signer, AppOps/firewall |
| **App Freezer** | Hail + Ice Box | Real icons, pinned shortcuts, tag groups, batching, whitelist, Disable/Suspend/Hide | Native Shizuku/Dhizuku/Device Owner, Accessibility auto-freeze |
| **Gallery** | Aves Libre + Fossify + Ente | Non-destructive editor, GPS clusters, duplicates, zoom, albums, EXIF/GPS strip, PIN vault | Offline interactive map, RAW/AVIF/JXL decoding |
| **Music** | Neutron / UAPP + Poweramp + Picard | Hi-Res Float32, USB DAC bit-perfect, UAC/DSD/DoP (NDK), TPDF, FIR, ReplayGain scanner, MP3/FLAC writer, Subsonic LAN | APE/WavPack/TTA (FFmpeg) |
| **Video** | mpv-android + VLC + Nova Player | PiP, mpv-style gestures, `.srt`/`.vtt`/`.ass` delay/scale, speed, A-B loop | libmpv/FFmpeg backend (MKV/HEVC/AV1/DTS), multi-track, SMB/LAN |
| **Camera** | Open Camera + GrapheneOS Camera | Camera2, manual shutter/focus, clipping histogram, up to 4K video profiles, EXIF strip, level | DNG RAW, focus peaking, QR scanner, multi-frame HDR/night |
| **Phone** | Fossify Phone + YACB | T9 dialer, Dual SIM, speed dial, filters, `.txt`/`.csv` spam list, regex call blocker | Custom `InCallService` UI, local recording, VoIP/SIP |
| **Messages** | QUIK (QKSMS) + Fossify Messages | SMS inbox, OTP + > 24h cleanup, regex spam rules, scheduling, templates | MMS/groups, full default SMS handler, encrypted bridge |
| **Email** | FairEmail + Thunderbird (K-9) | Direct IMAP/SMTP, unified inbox, MIME badges, pixel shield, URL strip | IMAP IDLE push, OAuth2, OpenPGP/Autocrypt, HTML composer |
| **Launcher** | Nova Launcher + Smart Launcher 5 | Auto categories, thumb zone, grid/dock/shapes, folders, gestures, hide/rename, quick-math search | External icon packs, Home widgets, scheduled backup |

---

## Architecture & Design System

- **Local storage:** app data stays in private internal storage using atomic file writes (`AtomicFileStore`) and a pure-Kotlin JSON codec (`KrillionJson`), with no cloud sync.
- **Shared UI (`core:designsystem`):** `KrillionTokens`, `KrillionDropdownSelector`, `KrillionEditableFilterBar` (vertical dropdown with zero horizontal scrolling), `KrillionFloatingSearchFab` + `KrillionSearchDialog`, `KrillionActionInputBar` (unified input bar with animated `Check` / `X` cap), `KrillionAppIcon`, `KrillionPermissionCard`, `KrillionBadge`, and `KrillionValueStepper`.
- **Centralized Export/Import:** backup, import, and export actions live inside `KrillionSettingsScreen`.
- **App-to-app sharing (`ACTION_SEND`):** **Calculator**, **Clock**, **System Info**, **Calendar**, and **Tasks** send calculations, lap splits, diagnostics, and schedules straight to **Notes** or **Tasks**.
- **Open formats & SAF:** JSON, PDF/Markdown (**Notes**, **System Info**), CSV (**Clock**, **Phone**), `.vcf` (**Contacts**), `.zip` (**Files**), `.ics` (**Calendar**, **Contacts**), `.m3u8`/CSV (**Music**), and `.lrc` (**Music**).
- **New modules:** follow the blueprint in [docs/APP_TEMPLATE.md](docs/APP_TEMPLATE.md).

---

## Repository Structure

```text
KrillionApps/
├── .agents/
│   └── skills/
│       └── krillion-unslop/ # Compact, zero-horizontal-scroll UI design rules
├── core/
│   ├── common/              # Local preferences, AtomicFileStore, KrillionJson, KrillionShareHelper, and LauncherIconSwitcher
│   └── designsystem/        # AMOLED/Light themes, KrillionTokens, KrillionActionInputBar, dropdowns, floating search, and badges
├── apps/
│   ├── manager/             # Krillion Manager (:apps:manager)
│   ├── calculator/          # Calculator (:apps:calculator)
│   ├── notes/               # Notes (:apps:notes)
│   ├── tasks/               # Tasks (:apps:tasks)
│   ├── clock/               # Clock (:apps:clock)
│   ├── sysinfo/             # System Info (:apps:sysinfo)
│   ├── calendar/            # Calendar (:apps:calendar)
│   ├── contacts/            # Contacts (:apps:contacts)
│   ├── files/               # Files (:apps:files)
│   ├── weather/             # Weather (:apps:weather)
│   ├── appmanager/          # App Manager (:apps:appmanager)
│   ├── freezer/             # App Freezer (:apps:freezer)
│   ├── gallery/             # Gallery (:apps:gallery)
│   ├── music/               # Music (:apps:music)
│   ├── video/               # Video (:apps:video)
│   ├── camera/              # Camera (:apps:camera)
│   ├── phone/               # Phone (:apps:phone)
│   ├── messages/            # Messages (:apps:messages)
│   ├── email/               # Email (:apps:email)
│   └── launcher/            # Launcher (:apps:launcher)
├── tools/
│   └── krillion-emulator/   # Android emulation bench (PowerShell CLI + WPF GUI) for local PC testing
├── apks/
│   └── debug/               # All Debug APKs (krillion-<app>-debug.apk, git-ignored)
├── docs/
│   ├── APP_TEMPLATE.md      # Base template for new project modules
│   └── ROADMAP.md           # Completed waves and upcoming milestones
├── assets/
│   ├── Krillion.png         # Original mascot
│   └── icons/               # SVG app icons
├── gradle/
│   └── libs.versions.toml
└── LICENSE                  # GNU GPLv3
```

---

## Build, Test & Distribution

On Windows (PowerShell), point `JAVA_HOME` to Android Studio's `jbr` folder (JDK 17/21):

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"

# Run all unit tests (core + apps)
.\gradlew.bat testAllDebug

# Build all Debug APKs into apks/debug/
.\gradlew.bat assembleAllDebug
```

Every APK built with `assembleDebug` or `assembleAllDebug` is collected at the repository root under `apks/debug/` as `krillion-<app>-debug.apk`. Run `.\gradlew.bat cleanApks` to clear that folder.

> **Note about Krillion Manager:** `apks/debug/` is local and ignored by Git. On a phone, **Krillion Manager** fetches updates from **GitHub Releases** (`pongitV/KrillionApps`). To make the latest builds appear inside Manager, publish the APKs in a new GitHub Release (or copy them directly from `apks/debug/` to the device).
