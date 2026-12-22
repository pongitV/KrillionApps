<div align="center">

<img src="../../assets/icons/calendar.svg" alt="Krillion Calendar" width="88" />

# Krillion Calendar

<p><a href="README.md">Português (Brasil)</a> | <strong>English (US)</strong></p>

Offline monthly, weekly, and upcoming agenda calendar with standard iCalendar (`.ics`) import/export.

</div>

- **Package:** `com.krillion.calendar`
- **Version:** `0.1.0`
- **Permissions:** None
- **Backup / Export:** JSON backup and `.ics` (RFC 5545) files via SAF

## Features
- **Month, Week & Agenda:** 42-cell monthly grid, dedicated weekly view with optional ISO week numbers, and agenda with day countdowns.
- **Editable Categories, Dropdowns & Free Slots:** compact editor using dropdown selectors for recurrence, category, and reminder, plus automatic free-slot detection.
- **Recurrence:** single, daily, weekly, monthly, and yearly events.
- **Interoperability:** `.ics` import/export via SAF and Markdown sharing to **Notes** or **Tasks**.

## Ideal Benchmark & Roadmap
- **Benchmark:** Etar + Fossify Calendar + Proton Calendar
- **Already matched:** month, ISO week, and agenda views, recurring events, custom categories, reminders, dropdown editors, and `.ics` (RFC 5545) import/export.
- **Next ideal milestones:** week and 3-day timeline grid views, CalDAV/DAVx5 local account sync, timezone-aware events, and search across recurrence instances.

## Build & Test

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:calendar:testDebugUnitTest :apps:calendar:assembleDebug
adb install -r "apks\debug\krillion-calendar-debug.apk"
```
