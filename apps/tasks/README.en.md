<div align="center">

<img src="../../assets/icons/tasks.svg" alt="Krillion Tasks" width="88" />

# Krillion Tasks

<p><a href="README.md">Português (Brasil)</a> | <strong>English (US)</strong></p>

Offline task and subtask manager with **semantic priority colors**, Eisenhower Matrix, natural-language dates, Pomodoro stats, recurrence, and home widget.

</div>

- **Package:** `com.krillion.tasks`
- **Version:** `0.1.1.A3`
- **Permissions:** None
- **Backup / Export:** JSON backup via SAF and Markdown export

## Features
- **Semantic Priority Colors:** consistent color coding (`Urgent` red, `High` orange, `Medium` amber, `Low` green) across List, Grid, and Eisenhower Matrix views (Kanban board removed).
- **Subtasks, NLP Dates & Recurrence:** quick entry with natural-language dates, DatePicker, custom lists, Daily/Weekly/Monthly/custom-interval recurrence, and editable dropdown filters.
- **Eisenhower Matrix & Pomodoro:** 2x2 priority grid (Urgent/Important) and integrated Pomodoro focus timer with stats saved per task.
- **Home Widget & Interoperability:** `TasksWidgetProvider` displays upcoming tasks on the home screen, accepts lists via `ACTION_SEND`, and exports Markdown to **Notes**.

## Ideal Benchmark & Roadmap
- **Benchmark:** Tasks.org + Todoist + TickTick
- **Already matched:** semantic priority colors (List/Grid/Eisenhower), subtasks, NLP dates, Pomodoro stats, recurrence, editable filters, customizable grid, and home widget.
- **Next ideal milestones:** CalDAV/Taskwarrior sync and advanced persistent reminders.

## Build & Test

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:tasks:testDebugUnitTest :apps:tasks:assembleDebug
adb install -r "apks\debug\krillion-tasks-debug.apk"
```
