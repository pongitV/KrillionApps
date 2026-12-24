<div align="center">

<img src="../../assets/icons/calendar.svg" alt="Krillion Calendar" width="88" />

# Krillion Calendar

<p><a href="README.md">Português (Brasil)</a> | <strong>English (US)</strong></p>

Monthly, weekly, 3-day grid, and agenda calendar with world holidays, optional Google Calendar reading, and `.ics` support.

</div>

- **Package:** `com.krillion.calendar`
- **Version:** `0.2.1`
- **Permissions:** Optional `READ_CALENDAR` on demand (reads Google Calendar / device events and birthdays)
- **Backup / Export:** JSON backup and `.ics` (RFC 5545) files via SAF

## Features
- **Month, Week, 3-Day & Agenda:** 42-cell month grid, ISO week view, 3-day timeline, and clean agenda countdown (free-slots indicator removed and empty-day label properly laid out).
- **World Holidays:** built-in worldwide holidays defaulting to **Brazil** with optional state filtering.
- **Google Calendar & Events:** optional read access for synced device events and birthdays, independent time zone per event, recurrence, and global search across occurrences.
- **Interoperability:** `.ics` import/export via SAF and Markdown export to **Notes** or **Tasks**.

## Ideal Benchmark & Roadmap
- **Benchmark:** Etar + Fossify Calendar + Proton Calendar
- **Already matched:** world holidays (BR and states), Google Calendar events/birthdays read access, month/ISO week/3-day/agenda views, per-event time zones, global search, recurrence, and `.ics` (RFC 5545).
- **Next ideal milestones:** two-way CalDAV/DAVx5 sync and direct editing of external calendars.

## Build & Test

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:calendar:testDebugUnitTest :apps:calendar:assembleDebug
adb install -r "apks\debug\krillion-calendar-debug.apk"
```
