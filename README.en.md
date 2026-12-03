<div align="center">

<img src="assets/icons/manager.svg" alt="Krillion Manager" width="112" />

# KrillionApps

<p><a href="README.md">Português (Brasil)</a> | <strong>English (US)</strong></p>

An Android app suite that is **100% FOSS**, private, modular, and free of telemetry under the **GNU GPLv3** license.

All apps share the same design system (**pure AMOLED black** with shrimp orange `#FF6D1A` and **pure light white** with slate `#5A5E66`, liquid Moon/Sun transition, dynamic adaptive icons + `<monochrome>` layer for Android 13+ Themed Icons, shared shrimp loading spinner, dedicated Settings screen, and built-in **English (US)** and **Portuguese (Brazil)** support).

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
| <img src="assets/icons/manager.svg" alt="Krillion Manager" width="44" /> | **Krillion Manager** | `v0.1.0` | Central pack hub: catalog, internal SHA-256 installer, GitHub Releases updates, and APK backups. | [Read README](apps/manager/README.en.md) |
| <img src="assets/icons/calculator.svg" alt="Calculator" width="44" /> | **Calculator** | `v0.1.0` | Scientific calculator, interactive plots, history, and 100% offline symbolic/numeric solver. | [Read README](apps/calculator/README.en.md) |
| <img src="assets/icons/notes.svg" alt="Notes" width="44" /> | **Notes** | `v0.1.0` | Complete offline notes with Markdown, checklists, freehand drawing, page templates, folders, filters, PIN lock, and PDF export. | [Read README](apps/notes/README.en.md) |
| <img src="assets/icons/tasks.svg" alt="Tasks" width="44" /> | **Tasks** | `v0.1.0` | Local task manager with lists, priorities, subtasks, recurrence, filters, and native home screen widget. | [Read README](apps/tasks/README.en.md) |
| <img src="assets/icons/clock.svg" alt="Clock" width="44" /> | **Clock** | `v0.1.0` | Analog/digital clock, world clocks, recurring alarms, multiple timers, and lap stopwatch. | [Read README](apps/clock/README.en.md) |
| <img src="assets/icons/sysinfo.svg" alt="System Info" width="44" /> | **System Info** | `v0.1.0` | Local monitor for RAM, storage, battery, CPU, display, live sensors, and Markdown report export. | [Read README](apps/sysinfo/README.en.md) |
| <img src="assets/icons/calendar.svg" alt="Calendar" width="44" /> | **Calendar** | `v0.1.0` | Monthly calendar, upcoming agenda, recurring events, and `.ics` (RFC 5545) import/export via SAF. | [Read README](apps/calendar/README.en.md) |

---

## Local Interoperability & Templates

- **Zero network / Zero cloud**: all data stays in each app's private internal storage using atomic writes (`AtomicFileStore`) + pure-Kotlin JSON codec (`KrillionJson`).
- **Inter-app sharing (`ACTION_SEND` `text/plain`)**:
  - **Calculator** sends expressions/results; **Clock** sends stopwatch laps; **System Info** sends Markdown diagnostics; **Calendar** and **Tasks** share events and checklists.
  - **Notes** and **Tasks** receive shared text/checklists directly through Android's standard share sheet, opening the editor or creating a structured task.
- **Open standards & SAF**: local JSON backup in **Notes**, **Tasks**, **Clock**, and **Calendar**, PDF in **Notes**, Markdown in **Notes**/**System Info**, and `.ics` in **Calendar**.
- **Template for new modules**: see [docs/APP_TEMPLATE.md](docs/APP_TEMPLATE.md).

---

<details>
<summary><strong>Roadmap - next planned apps in the pack (12)</strong></summary>

| Category | Apps |
| :--- | :--- |
| **Media** | Music *(custom codecs)*, Video, Gallery, Camera |
| **Communication** | Messages, Phone, Contacts, Email |
| **System** | Files, App Freezer, App Manager *(Canta-style)* |
| **Utilities** | Weather *(Open-Meteo)* |

</details>

---

## Monorepo Structure

```text
KrillionApps/
├── core/
│   ├── common/         # Local preferences, AtomicFileStore, KrillionJson, KrillionShareHelper, and LauncherIconSwitcher
│   └── designsystem/   # AMOLED/Light theme, liquid transition, KrillionActivity, KrillionChrome, KrillionDialogs, and Spinner
├── apps/
│   ├── manager/        # Krillion Manager (:apps:manager)
│   ├── calculator/     # Calculator (:apps:calculator)
│   ├── notes/          # Notes (:apps:notes)
│   ├── tasks/          # Tasks (:apps:tasks)
│   ├── clock/          # Clock (:apps:clock)
│   ├── sysinfo/        # System Info (:apps:sysinfo)
│   └── calendar/       # Calendar (:apps:calendar)
├── docs/
│   └── APP_TEMPLATE.md # Standard DRY blueprint for creating new Krillion apps
├── assets/
│   ├── Krillion.png    # Original mascot
│   └── icons/          # SVG app icons for documentation
├── gradle/
│   └── libs.versions.toml
└── LICENSE             # GNU GPLv3
```

---

## Build and Test

On Windows (PowerShell), point `JAVA_HOME` to Android Studio's JBR (JDK 17/21):

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"

# Run all unit tests in the monorepo
.\gradlew.bat :core:common:testDebugUnitTest :apps:manager:testDebugUnitTest :apps:calculator:testDebugUnitTest :apps:notes:testDebugUnitTest :apps:tasks:testDebugUnitTest :apps:clock:testDebugUnitTest :apps:sysinfo:testDebugUnitTest :apps:calendar:testDebugUnitTest

# Build all Debug APKs
.\gradlew.bat :apps:manager:assembleDebug :apps:calculator:assembleDebug :apps:notes:assembleDebug :apps:tasks:assembleDebug :apps:clock:assembleDebug :apps:sysinfo:assembleDebug :apps:calendar:assembleDebug
```
