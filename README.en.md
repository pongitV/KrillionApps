<div align="center">

<img src="assets/icons/manager.svg" alt="Krillion Manager" width="112" />

# KrillionApps

<p><a href="README.md">Português (Brasil)</a> | <strong>English (US)</strong></p>

Open-source Android app suite (**GNU GPLv3**) built for local use, private storage, and zero telemetry.

All apps share a common **Jetpack Compose** foundation: deep-black AMOLED surfaces (`#000000`..`#101010` / `#FF6D1A`) and Light (`#FFFFFF` / `#5A5E66`) themes, shrimp loading screen, centered adaptive icons with Android 13+ Themed Icons support, standardized top-bar icon sizing and placement, persisted customizable grid & sort dialog (`KrillionGridSortDialog`), direct numeric inputs (`KrillionDirectNumberInput`), filter deletion confirmation dialogs, default-app selectors in Settings, **floating search FAB** dialogs, unified action input bars (`KrillionActionInputBar`), centralized Export/Import inside Settings (`KrillionSettingsScreen`), standardized tokens (`KrillionTokens`), and full English (US) and Portuguese (Brazil) localization.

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
| <img src="assets/icons/manager.svg" alt="Krillion Manager" width="44" /> | **Krillion Manager** | `v0.3.0` | 24-app catalog, universal encrypted backup (`.krillion-backup`), Shizuku batch updates, global language & high contrast, SHA-256 installer, and APK cleanup. | [Read README](apps/manager/README.en.md) |
| <img src="assets/icons/freezer.svg" alt="App Freezer" width="44" /> | **App Freezer** | `v0.2.4` | Hail-style freezer with `Unfrozen`, `Frozen`, and `Policy` tabs, custom auto-freeze timer, real icons, whitelist, and Disable/Suspend/Hide modes. | [Read README](apps/freezer/README.en.md) |
| <img src="assets/icons/appmanager.svg" alt="App Manager" width="44" /> | **App Manager** | `v0.2.4` | Full-screen inspector with scrollable tabs, **AppOps** tab, GitHub Canta/UAD-NG debloat with real icons and color-coded badges, tracker scanner, and diff. | [Read README](apps/appmanager/README.en.md) |
| <img src="assets/icons/calculator.svg" alt="Calculator" width="44" /> | **Calculator** | `v0.2.4` | Scientific calculator, `Canvas` graphing, `2x2`/`3x3` matrices, symbolic/numeric solver, unit converter, programmer mode, date math, and formulas. | [Read README](apps/calculator/README.en.md) |
| <img src="assets/icons/calendar.svg" alt="Calendar" width="44" /> | **Calendar** | `v0.2.4` | World holidays (Brazil default with state filter), Google Calendar events & birthdays, month/week/3-day/agenda views, event time zones, and `.ics` (RFC 5545). | [Read README](apps/calendar/README.en.md) |
| <img src="assets/icons/camera.svg" alt="Camera" width="44" /> | **Camera** | `v0.2.4` | Private Camera2 app without GPS, explicit camera permission flow, Photo/Video mode separation with grid/mode/zoom controls, EXIF strip, up to 4K video, and level. | [Read README](apps/camera/README.en.md) |
| <img src="assets/icons/cleaner.svg" alt="Cleaner" width="44" /> | **Cleaner** | `v0.2.4` | Offline cleaner inspired by SD Maid SE / Pro: CorpseFinder, SystemCleaner, AppCleaner, SHA-256 Deduplicator, StorageAnalyzer, Quick Swiper, and direct limits. | [Read README](apps/cleaner/README.en.md) |
| <img src="assets/icons/clock.svg" alt="Clock" width="44" /> | **Clock** | `v0.2.4` | Sleep cycle on top with animated Sun/Moon icon and science-backed age guide, direct time zone meeting input without slider, alarms, custom timers, and CSV stopwatch. | [Read README](apps/clock/README.en.md) |
| <img src="assets/icons/email.svg" alt="Email" width="44" /> | **Email** | `v0.2.4` | Direct IMAP/SMTP client inspired by K-9 Mail / Thunderbird with bottom tabs, unified inbox, MIME badges, tracking-pixel shield, and URL tracker stripping. | [Read README](apps/email/README.en.md) |
| <img src="assets/icons/files.svg" alt="Files" width="44" /> | **Files** | `v0.2.4` | File explorer opening at storage root, native gallery/video chooser via `FileProvider`, LocalSend v2 (LAN + HTTP/QR), treemap, Text/Hex, `.kenc`, regex, and `.zip`. | [Read README](apps/files/README.en.md) |
| <img src="assets/icons/gallery.svg" alt="Gallery" width="44" /> | **Gallery** | `v0.2.4` | Unified photo & video timeline, 4-thumbnail album mosaic covers, locked zoom/pan, horizontal swipe, full **Photo Studio** editor, EXIF/GPS strip, and PIN vault. | [Read README](apps/gallery/README.en.md) |
| <img src="assets/icons/launcher.svg" alt="Launcher" width="44" /> | **Launcher** | `v0.2.4` | Default `HOME` launcher with real wallpaper, custom drag-and-drop grid, native Android widgets with on-screen resize, animated drawer, and Nova + Smart + **Lawnchair** features. | [Read README](apps/launcher/README.en.md) |
| <img src="assets/icons/messages.svg" alt="Messages" width="44" /> | **Messages** | `v0.2.4` | SMS inbox with bottom tabs, full-screen thread & compose with contacts picker, quick-replies menu, theme-bordered OTPs, regex anti-spam, and scheduling. | [Read README](apps/messages/README.en.md) |
| <img src="assets/icons/music.svg" alt="Music" width="44" /> | **Music** | `v0.2.4` | Hi-Res Float32 & clean FLAC defaults, USB DAC bit-perfect, ocean shrimp spectrogram, swipeable LRCLIB lyrics, Auto-Tag diff preview, sectioned DSP, and true shuffle. | [Read README](apps/music/README.en.md) |
| <img src="assets/icons/notes.svg" alt="Notes" width="44" /> | **Notes** | `v0.2.4` | Books & chapters over real Markdown folders, collision-free interactive **Graph** tab, delete confirm on every Trash item, shadowed FAB, vector draw, PIN, and PDF/MD/JSON. | [Read README](apps/notes/README.en.md) |
| <img src="assets/icons/phone.svg" alt="Phone" width="44" /> | **Phone** | `v0.2.4` | Silent-aware T9 dialer, Dual SIM, integrated **Contacts** tab (merged from Contacts) with pinned list, `+` native add, and Notes sync, plus spam-suggestion Blocker. | [Read README](apps/phone/README.en.md) |
| <img src="assets/icons/sysinfo.svg" alt="System Info" width="44" /> | **System Info** | `v0.2.4` | Continuous real-time sampling with animated sparklines: OS, security, battery health, CPU/GPU, Wi-Fi Analyzer, local benchmark, display/multi-touch, sensors, and MD report. | [Read README](apps/sysinfo/README.en.md) |
| <img src="assets/icons/tasks.svg" alt="Tasks" width="44" /> | **Tasks** | `v0.2.4` | Tasks and subtasks with semantic priority colors (List, Grid, and Eisenhower Matrix), natural-language dates, Pomodoro stats, recurrence, and home widget. | [Read README](apps/tasks/README.en.md) |
| <img src="assets/icons/video.svg" alt="Video" width="44" /> | **Video** | `v0.2.4` | Media3 ExoPlayer engine, Music-style library cards, PiP, expanded A-B loop, and KineMaster-style **Video Editor** (split clips, drag-and-drop reorder, and export). | [Read README](apps/video/README.en.md) |
| <img src="assets/icons/weather.svg" alt="Weather" width="44" /> | **Weather** | `v0.3.0` | Animated ocean shrimp weather banner, clean weather icons, detailed moon phase panel, city weather risk map, Open-Meteo + MET Norway, AQI, pollen, UV, and widget. | [Read README](apps/weather/README.en.md) |
| <img src="assets/icons/vpn.svg" alt="VPN" width="44" /> | **VPN** | `v0.3.0` | BYO WireGuard tunnel, local DNS shield, per-app firewall, quick settings tile and configurable widget. | [Read README](apps/vpn/README.en.md) |
| <img src="assets/icons/recorder.svg" alt="Recorder" width="44" /> | **Recorder** | `v0.3.0` | Local WAV PCM voice recorder (true pause/resume, live waveform and lossless trim) and M4A, chapters, 0.75x to 2.0x speed and 30-day trash. | [Read README](apps/recorder/README.en.md) |
| <img src="assets/icons/reader.svg" alt="Reader" width="44" /> | **Reader** | `v0.3.0` | Local PDF, EPUB, TXT, Markdown and CBZ reader with AMOLED/Dark/Sepia/Paper themes, search, bookmarks and `ACTION_VIEW` support. | [Read README](apps/reader/README.en.md) |
| <img src="assets/icons/keyboard.svg" alt="Keyboard" width="44" /> | **Keyboard** | `v0.3.0` | Customizable IME with PT-BR (`ç` and accents), EN-US, symbols, numpad, emojis, custom hex themes, one-handed mode, cursor swipe and local dictionary. | [Read README](apps/keyboard/README.en.md) |

---

## Ideal Benchmark & Roadmap

Detailed wave tracking and remaining milestones live in [docs/ROADMAP.md](docs/ROADMAP.md).

| App | Ideal benchmark | Already matched | Next milestones (native / external) |
| :--- | :--- | :--- | :--- |
| **Krillion Manager** | Obtainium + F-Droid + Neo Backup | 20-app catalog, up to 300 GitHub Releases, `A1`/`A2` hotfixes, SHA-256 installer, auto APK cleanup, `JobScheduler` | APKS/XAPK install, scheduled backups, custom feeds |
| **App Freezer** | Hail + Ice Box | `Unfrozen`/`Frozen`/`Policy` tabs, custom auto-freeze timer, real icons, whitelist, Disable/Suspend/Hide | Native Shizuku/Dhizuku/Device Owner, Accessibility auto-freeze |
| **App Manager** | MuntashirAkon App Manager + Canta | AppOps tab, GitHub Canta/UAD-NG debloat with icons & color badges, full-screen inspector, SDK scanner, diff | Direct Shizuku Binder IPC, split-APK extractor/signer, firewall |
| **Calculator** | GeoGebra + WolframAlpha + NumWorks | Scientific, graphs, `2x2`/`3x3` matrices, symbolic/ODE/Taylor solver, units, programmer, persisted prefs | Polar/implicit plots, LaTeX, advanced finance/statistics |
| **Calendar** | Etar + Fossify + Proton Calendar | World holidays (BR/states), Google Calendar events/birthdays, month/week/3-day/agenda, timezones, search, `.ics` | Two-way CalDAV/DAVx5 sync |
| **Camera** | Open Camera + GrapheneOS Camera | Camera2 with explicit permission, Photo/Video mode separation, direct grid/zoom, up to 4K, EXIF strip, level | DNG RAW, focus peaking, QR scanner, multi-frame HDR/night |
| **Cleaner** | SD Maid SE / Pro | CorpseFinder, SystemCleaner, AppCleaner, SHA-256 Deduplicator, StorageAnalyzer, Quick Swiper, direct limits | Accessibility/Shizuku private cache automation |
| **Clock** | Fossify Clock + Sleep as Android | Sleep cycle on top (Sun/Moon + age science guide), direct timezone input, alarms, custom timers, CSV | Fade-in and math/QR dismissal, sensor sleep tracking |
| **Email** | FairEmail + Thunderbird (K-9) | Bottom tabs, direct multi-provider IMAP/SMTP, unified inbox, MIME badges, pixel shield, URL strip | IMAP IDLE push, OAuth2, OpenPGP/Autocrypt, HTML composer |
| **Files** | MiXplorer + Material Files + LocalSend | Storage root start, gallery/video chooser (`FileProvider`), LocalSend v2 LAN + HTTP/QR, treemap, Text/Hex, `.kenc`, regex, `.zip` | SMB/SFTP/FTP/WebDAV, 7z/tar/rar, root browser |
| **Gallery** | Aves Libre + Fossify + Ente | Unified photo/video timeline, 4x4 covers, locked zoom, horizontal swipe, Photo Studio editor, EXIF/GPS strip, PIN vault | Offline interactive map, RAW/AVIF/JXL decoding |
| **Launcher** | Nova + Smart Launcher 5 + Lawnchair | Real wallpaper, `HOME` role, custom drag-and-drop grid, native widgets w/ on-screen resize, expandable search, 2x2 folders, multi-row dock | External icon packs, scheduled backup |
| **Messages** | QUIK (QKSMS) + Fossify Messages | Bottom tabs, full-screen thread/compose w/ contacts, quick replies menu, theme-bordered OTPs, regex anti-spam | MMS/groups, full default SMS handler, encrypted bridge |
| **Music** | Neutron / UAPP + Poweramp + Picard | Hi-Res Float32/FLAC, USB DAC bit-perfect, shrimp spectrogram, swipe LRCLIB lyrics, Auto-Tag preview, sectioned DSP, true shuffle | APE/WavPack/TTA (FFmpeg), universal in-place tag writing |
| **Notes** | Obsidian + Saber + Standard Notes | Real Markdown Books/chapters, collision-free Graph tab, Trash confirmation, shadowed FAB, draw, PIN, PDF/MD/JSON | Voice notes, encrypted local sync (WebDAV/Syncthing) |
| **Phone** | Fossify Phone + Samsung Phone + YACB | Silent-aware T9, Dual SIM, integrated Contacts (pinned + `+` + Notes sync), dedicated spam-suggestion screen, regex | Custom `InCallService` UI, local recording, VoIP/SIP |
| **System Info** | DevCheck + AIDA64 + Castro | Continuous real-time sampling, animated sparklines, OS/SELinux, battery, CPU/GPU, Wi-Fi Analyzer, benchmark, display/sensors | Floating thermal/clock overlay, cellular analyzer, wakelocks |
| **Tasks** | Tasks.org + Todoist + TickTick | Priority colors (List/Grid/Eisenhower), NLP dates, Pomodoro stats, subtasks, recurrence, widget | CalDAV/Taskwarrior sync |
| **Video** | mpv-android + VLC + KineMaster | Media3 ExoPlayer, Music-style library, PiP, expanded A-B loop, Video Editor (split, drag-and-drop reorder, export) | libmpv/FFmpeg backend (legacy DTS/AV1), multi-track, SMB/LAN |
| **Weather** | Breezy Weather | Ocean shrimp banner, clean icons, detailed moon, city hazard map, Open-Meteo + MET Norway, AQI/pollen/UV | Global animated precipitation/wind radar |

> **Note about Krillion Contacts:** starting in `v0.1.1`, contacts features were merged directly into **Krillion Phone**, and the legacy `apps/contacts/` folder was removed in the post-`v0.2.4` cleanup.

---

## Architecture & Design System

- **Local storage:** app data and theme/grid/setting preferences stay in private internal storage using atomic file writes (`AtomicFileStore`) and a pure-Kotlin JSON codec (`KrillionJson`), with no cloud sync.
- **Shared UI (`core:designsystem`):** `KrillionTokens`, `KrillionGridSortDialog`, `KrillionDirectNumberInput`, `KrillionDropdownSelector`, `KrillionEditableFilterBar` (with delete confirmation), `KrillionFloatingSearchFab` + `KrillionSearchDialog`, `KrillionActionInputBar`, `KrillionAppIcon`, `KrillionPermissionCard`, `KrillionBadge`, and `KrillionValueStepper`.
- **Centralized Export/Import:** backup, import, export, and default-app selectors live inside `KrillionSettingsScreen`.
- **Universal Backup & Global Accessibility (`v0.3.0`):** `KrillionSuiteBackupProvider` (signature-verified local IPC) with `.krillion-backup` archives (ZIP + optional `KRB1` AES-256-GCM), Manager-synced global language and high-contrast borders, `KrillionBackToHomeHandler` across all 24 apps, and TalkBack `krillionCanvasSemantics` on `Canvas` visualizations.
- **App-to-app interop (`ACTION_SEND` / `ACTION_VIEW` / `ACTION_INSERT` / `ACTION_GET_CONTENT` / `RECORD_SOUND`):** **Calculator**, **Clock**, **System Info**, **Calendar**, **Phone**, **Tasks**, **Files**, **Reader**, and **Recorder** integrate directly with Android and each other.
- **Open formats & SAF:** JSON, PDF/Markdown (**Notes**, **System Info**), CSV (**Clock**, **Phone**), `.vcf` (**Phone**), `.zip` (**Files**), `.ics` (**Calendar**), `.m3u8`/CSV (**Music**), and `.lrc` (**Music**).
- **Technical docs:** [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) (monorepo map & `:core` catalog), [docs/APP_TEMPLATE.md](docs/APP_TEMPLATE.md) (new module guide), [docs/ROADMAP.md](docs/ROADMAP.md), and archived plans in [docs/plans/](docs/plans/).

---

## Repository Structure

```text
KrillionApps/
├── .agents/
│   └── skills/
│       └── krillion-unslop/ # Compact, zero-horizontal-scroll UI design rules
├── core/
│   ├── common/              # Local preferences, AtomicFileStore, KrillionJson, KrillionShareHelper, and LauncherIconSwitcher
│   └── designsystem/        # Deep-black AMOLED/Light themes, KrillionTokens, grid/sort dialog, shrimp loader, and badges
├── apps/
│   ├── manager/             # Krillion Manager (:apps:manager)
│   ├── freezer/             # App Freezer (:apps:freezer)
│   ├── appmanager/          # App Manager (:apps:appmanager)
│   ├── calculator/          # Calculator (:apps:calculator)
│   ├── calendar/            # Calendar (:apps:calendar)
│   ├── camera/              # Camera (:apps:camera)
│   ├── cleaner/             # Cleaner (:apps:cleaner)
│   ├── clock/               # Clock (:apps:clock)
│   ├── email/               # Email (:apps:email)
│   ├── files/               # Files (:apps:files)
│   ├── gallery/             # Gallery (:apps:gallery)
│   ├── launcher/            # Launcher (:apps:launcher)
│   ├── messages/            # Messages (:apps:messages)
│   ├── music/               # Music (:apps:music)
│   ├── notes/               # Notes (:apps:notes)
│   ├── phone/               # Phone + integrated Contacts (:apps:phone)
│   ├── sysinfo/             # System Info (:apps:sysinfo)
│   ├── tasks/               # Tasks (:apps:tasks)
│   ├── video/               # Video + Editor (:apps:video)
│   └── weather/             # Weather (:apps:weather)
├── tools/
│   ├── krillion-emulator/   # Android emulation bench (PowerShell CLI + WPF GUI) for local PC testing
│   └── publish-release.ps1  # Direct local APK uploader to GitHub Releases
├── apks/
│   ├── debug/               # Debug APKs (krillion-<app>-debug.apk, git-ignored)
│   └── release/             # R8-minified Release APKs (krillion-<app>-release.apk, ~92% smaller)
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

# Publish a locally built APK directly to GitHub Releases
pwsh -File tools\publish-release.ps1 -Tag "v0.1.1.A5" -Title "Krillion Launcher v0.1.1.A5" -Files "apks\debug\krillion-launcher-debug.apk"
```

Every APK built with `assembleDebug` or `assembleAllDebug` is collected at the repository root under `apks/debug/` as `krillion-<app>-debug.apk`. Run `.\gradlew.bat cleanApks` to clear that folder.

> **Note about Krillion Manager:** `apks/debug/` is local and ignored by Git. On a phone, **Krillion Manager** fetches updates from **GitHub Releases** (`pongitV/KrillionApps`, up to 300 releases) and supports numbered letter hotfixes (`v0.1.1.A`..`Z`, then `v0.1.1.A1`, `v0.1.1.A2`, ...). Build APKs locally and publish them using `tools/publish-release.ps1`.
