<div align="center">

<img src="../../assets/icons/notes.svg" alt="Krillion Notes" width="88" />

# Krillion Notes

<p><a href="README.md">Português (Brasil)</a> | <strong>English (US)</strong></p>

Full-featured **100% offline** notepad without telemetry, featuring Markdown, checklists, vector drawing, folders, and PIN lock.

</div>

- **Package:** `com.krillion.notes`
- **Version:** `0.1.0`
- **Permissions:** Zero permissions (native Photo Picker and SAF)
- **Backup / Export:** JSON backup via SAF, `.md` export, and **PDF (A4)**

## Features
- **Complete editor:** Markdown with undo/redo, interactive checklists, freehand vector drawing, and page templates.
- **Organization:** list-style folders with confirmed edit/delete, quick filters (`All`, `Pinned` + dropdown), tags, and Trash.
- **Privacy:** salted SHA-256 PIN lock and zero telemetry.
- **Interoperability:** receives text and lists via `ACTION_SEND` from Calculator, Clock, Tasks, System Info, and Calendar.

## Test and build

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:notes:testDebugUnitTest :apps:notes:assembleDebug
adb install -r "apps\notes\build\outputs\apk\debug\notes-debug.apk"
```
