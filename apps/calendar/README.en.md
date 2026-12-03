<div align="center">

<img src="../../assets/icons/calendar.svg" alt="Krillion Calendar" width="88" />

# Krillion Calendar

<p><a href="README.md">Português (Brasil)</a> | <strong>English (US)</strong></p>

Monthly calendar and upcoming agenda running **100% offline** with standard iCalendar (`.ics`) import and export.

</div>

- **Package:** `com.krillion.calendar`
- **Version:** `0.1.0`
- **Permissions:** Zero permissions
- **Backup / Export:** JSON backup and `.ics` files (RFC 5545) via SAF

## Features
- **Month & Agenda:** 42-cell monthly grid with event markers and searchable agenda for the next 45 days.
- **Recurrence:** one-time, daily, weekly, monthly, and yearly events.
- **Interoperability:** `.ics` import/export via SAF and sharing events as Markdown to **Notes** or **Tasks**.

## Test and build

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:calendar:testDebugUnitTest :apps:calendar:assembleDebug
adb install -r "apps\calendar\build\outputs\apk\debug\calendar-debug.apk"
```
