<div align="center">

<img src="../../assets/icons/notes.svg" alt="Krillion Notes" width="88" />

# Krillion Notes

<p><a href="README.md">Português (Brasil)</a> | <strong>English (US)</strong></p>

Offline note editor with Markdown, checklists, vector drawing, folders, and PIN lock.

</div>

- **Package:** `com.krillion.notes`
- **Version:** `0.1.0`
- **Permissions:** None (uses system Photo Picker and SAF)
- **Backup / Export:** JSON backup via SAF, `.md`, and **PDF (A4)** export

## Features
- **Full Editor & Templates:** Markdown with preview, undo/redo, checklists, photo attachments, vector drawing canvas, word/reading-time stats, automatic table of contents (TOC), and custom templates.
- **Organization, Wiki Links & Editable Filters:** editable folders, dropdown tag filters, floating search FAB, `[[Wiki Links]]` with backlinks, and Trash.
- **Privacy:** salted SHA-256 PIN lock and zero telemetry.
- **Interoperability:** receives text and lists via `ACTION_SEND` from Calculator, Clock, Tasks, SysInfo, and Calendar.

## Ideal Benchmark & Roadmap
- **Benchmark:** Obsidian + Saber + Standard Notes
- **Already matched:** Markdown + preview + TOC, wikilinks and backlinks, vector drawing canvas, checklists, photo attachments, templates, PIN lock, trash, and PDF/MD/JSON export.
- **Next ideal milestones:** wikilink graph view, full-text regex search with highlight, voice notes, and encrypted local vault sync (WebDAV/Syncthing).

## Build & Test

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:notes:testDebugUnitTest :apps:notes:assembleDebug
adb install -r "apks\debug\krillion-notes-debug.apk"
```
