<div align="center">

<img src="../../assets/icons/notes.svg" alt="Krillion Notes" width="88" />

# Krillion Notes

<p><a href="README.md">Português (Brasil)</a> | <strong>English (US)</strong></p>

Offline Obsidian-style notes editor with Books and chapters over real Markdown folders, interactive **Graph** tab, vector drawing, and PIN lock.

</div>

- **Package:** `com.krillion.notes`
- **Version:** `0.1.1.M`
- **Permissions:** None (uses system Photo Picker and SAF)
- **Backup / Export:** JSON backup via SAF, `.md` export, and **PDF (A4)**

## Features
- **Real Markdown Books & Chapters:** **Books** tab (with book icon) organizing books and chapters backed physically by real folders, subfolders, and `.md` files.
- **Interactive Graph Tab:** knowledge graph with pinch zoom, **collision-free draggable nodes** that keep their edges connected, and a preview popup with a button to open the note.
- **Full Editor, Shadowed FAB & Trash:** Markdown preview, TOC, checklists, vector sketches, photo attachments, customizable grid, shadowed expandable `+` menu, delete confirmation on **every** Trash item, and PIN lock.
- **Interoperability:** receives text and contact notes from Calculator, Clock, Tasks, SysInfo, Calendar, and **Phone** (`contacts`).

## Ideal Benchmark & Roadmap
- **Benchmark:** Obsidian + Saber + Standard Notes
- **Already matched:** real Markdown Books/chapters, collision-free interactive Graph tab, regex search, vector canvas, checklists, templates, full Trash confirmation, PIN lock, and PDF/MD/JSON export.
- **Next ideal milestones:** voice notes and encrypted local sync (WebDAV/Syncthing).

## Build & Test

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:notes:testDebugUnitTest :apps:notes:assembleDebug
adb install -r "apks\debug\krillion-notes-debug.apk"
```
