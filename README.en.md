<div align="center">

<img src="assets/icons/manager.svg" alt="Krillion Manager" width="112" />

# KrillionApps

<p><a href="README.md">Português (Brasil)</a> | <strong>English (US)</strong></p>

Open-source Android app suite (**GNU GPLv3**) built for offline use, private local storage, and zero telemetry.

All apps share a common **Jetpack Compose** foundation: AMOLED (`#000000` / `#FF6D1A`) and Light (`#FFFFFF` / `#5A5E66`) themes, adaptive icons with Android 13+ Themed Icons support, shared settings, and full English (US) and Portuguese (Brazil) localization.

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
| <img src="assets/icons/manager.svg" alt="Krillion Manager" width="44" /> | **Krillion Manager** | `v0.1.0` | App catalog, GitHub Releases update checker, SHA-256 APK installer, and local APK backup manager. | [Read README](apps/manager/README.en.md) |
| <img src="assets/icons/calculator.svg" alt="Calculator" width="44" /> | **Calculator** | `v0.1.0` | Scientific calculator, interactive `Canvas` graphing, history, and offline symbolic/numeric solver. | [Read README](apps/calculator/README.en.md) |
| <img src="assets/icons/notes.svg" alt="Notes" width="44" /> | **Notes** | `v0.1.0` | Offline editor with Markdown, checklists, vector drawing, folders, filters, PIN lock, and PDF export. | [Read README](apps/notes/README.en.md) |
| <img src="assets/icons/tasks.svg" alt="Tasks" width="44" /> | **Tasks** | `v0.1.0` | Task and subtask manager with custom lists, priorities, recurrence, and a home screen widget. | [Read README](apps/tasks/README.en.md) |
| <img src="assets/icons/clock.svg" alt="Clock" width="44" /> | **Clock** | `v0.1.0` | Analog/digital clock, world time zones, recurring alarms, multiple timers, and lap stopwatch. | [Read README](apps/clock/README.en.md) |
| <img src="assets/icons/sysinfo.svg" alt="System Info" width="44" /> | **System Info** | `v0.1.0` | Device diagnostics: OS/security, battery health, CPU/GPU, display, cameras, codecs, and live sensors. | [Read README](apps/sysinfo/README.en.md) |
| <img src="assets/icons/calendar.svg" alt="Calendar" width="44" /> | **Calendar** | `v0.1.0` | Monthly calendar, upcoming agenda, recurring events, and `.ics` (RFC 5545) import/export. | [Read README](apps/calendar/README.en.md) |

---

## Architecture & Interoperability

- **Local storage:** app data stays in private internal storage using atomic file writes (`AtomicFileStore`) and a pure-Kotlin JSON codec (`KrillionJson`), with no cloud sync.
- **App-to-app sharing (`ACTION_SEND`):** **Calculator**, **Clock**, **System Info**, **Calendar**, and **Tasks** send calculations, lap splits, diagnostics, and schedules straight to **Notes** or **Tasks**.
- **Open formats & SAF:** JSON backups (**Notes**, **Tasks**, **Clock**, **Calendar**), PDF/Markdown export (**Notes**, **System Info**), and iCalendar `.ics` (**Calendar**).
- **New modules:** follow the blueprint in [docs/APP_TEMPLATE.md](docs/APP_TEMPLATE.md).

---

<details>
<summary><strong>Roadmap - next planned apps (12)</strong></summary>

| Category | Apps |
| :--- | :--- |
| **Media** | Music *(custom codecs)*, Video, Gallery, Camera |
| **Communication** | Messages, Phone, Contacts, Email |
| **System** | Files, App Freezer, App Manager *(Canta-style)* |
| **Utilities** | Weather *(Open-Meteo)* |

</details>

---

## Repository Structure

```text
KrillionApps/
├── core/
│   ├── common/         # Local preferences, AtomicFileStore, KrillionJson, KrillionShareHelper, and LauncherIconSwitcher
│   └── designsystem/   # AMOLED/Light themes, theme transition, KrillionActivity, KrillionChrome, KrillionDialogs, and Spinner
├── apps/
│   ├── manager/        # Krillion Manager (:apps:manager)
│   ├── calculator/     # Calculator (:apps:calculator)
│   ├── notes/          # Notes (:apps:notes)
│   ├── tasks/          # Tasks (:apps:tasks)
│   ├── clock/          # Clock (:apps:clock)
│   ├── sysinfo/        # System Info (:apps:sysinfo)
│   └── calendar/       # Calendar (:apps:calendar)
├── docs/
│   └── APP_TEMPLATE.md # Base template for new project modules
├── assets/
│   ├── Krillion.png    # Original mascot
│   └── icons/          # SVG app icons
├── gradle/
│   └── libs.versions.toml
└── LICENSE             # GNU GPLv3
```

---

## Build & Test

On Windows (PowerShell), point `JAVA_HOME` to Android Studio's JBR (JDK 17/21):

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"

# Run all unit tests
.\gradlew.bat :core:common:testDebugUnitTest :apps:manager:testDebugUnitTest :apps:calculator:testDebugUnitTest :apps:notes:testDebugUnitTest :apps:tasks:testDebugUnitTest :apps:clock:testDebugUnitTest :apps:sysinfo:testDebugUnitTest :apps:calendar:testDebugUnitTest

# Build all Debug APKs
.\gradlew.bat :apps:manager:assembleDebug :apps:calculator:assembleDebug :apps:notes:assembleDebug :apps:tasks:assembleDebug :apps:clock:assembleDebug :apps:sysinfo:assembleDebug :apps:calendar:assembleDebug
```
