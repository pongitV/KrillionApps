<div align="center">

<img src="../../assets/icons/tasks.svg" alt="Krillion Tasks" width="88" />

# Krillion Tasks

<p><a href="README.md">Português (Brasil)</a> | <strong>English (US)</strong></p>

Offline task and subtask manager with recurrence, custom lists, dropdown editors, and a home screen widget.

</div>

- **Package:** `com.krillion.tasks`
- **Version:** `0.1.0`
- **Permissions:** None
- **Backup / Export:** JSON backup via SAF and Markdown export

## Features
- **Editable Filters & Dropdown Editor:** custom lists, priorities (Low to Urgent), due date with DatePicker, recurrence, and list selection via compact dropdowns, subtasks, and editable rule filters.
- **Eisenhower Matrix & Pomodoro:** 2x2 priority grid and integrated Pomodoro focus timer tracking focused minutes per task.
- **Recurrence:** Daily, Weekly, Monthly, or custom day intervals with automatic next-task creation upon completion.
- **Native Widget (`TasksWidgetProvider`):** displays upcoming pending tasks directly on the home screen.
- **Interoperability:** accepts lists via `ACTION_SEND` and exports tasks in Markdown to **Notes**.

## Ideal Benchmark & Roadmap
- **Benchmark:** Tasks.org + Todoist + TickTick
- **Already matched:** subtasks, custom lists, Eisenhower matrix, priorities, recurrence (including custom days), focus mode, editable dropdown filters, and home screen widget.
- **Next ideal milestones:** CalDAV/Taskwarrior sync, Kanban board view, natural-language due-date parsing, and persistent notification reminders with Pomodoro stats.

## Build & Test

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:tasks:testDebugUnitTest :apps:tasks:assembleDebug
adb install -r "apks\debug\krillion-tasks-debug.apk"
```
