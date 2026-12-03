<div align="center">

<img src="../../assets/icons/tasks.svg" alt="Krillion Tasks" width="88" />

# Krillion Tasks

<p><a href="README.md">Português (Brasil)</a> | <strong>English (US)</strong></p>

Task and subtask manager that works **100% offline** with recurrence, lists, and a native home screen widget.

</div>

- **Package:** `com.krillion.tasks`
- **Version:** `0.1.0`
- **Permissions:** Zero permissions
- **Backup / Export:** JSON backup via SAF and Markdown export

## Features
- **Organization:** custom lists, priorities (Low to Urgent), subtasks, and quick filters (`All`, `Today`, `Pending` + tags).
- **Recurrence:** Daily, Weekly, and Monthly repeat with automatic next-task creation upon completion.
- **Native widget (`TasksWidgetProvider`):** shows upcoming pending tasks right on the home screen.
- **Interoperability:** accepts lists via `ACTION_SEND` and exports tasks as Markdown to **Notes**.

## Test and build

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:tasks:testDebugUnitTest :apps:tasks:assembleDebug
adb install -r "apps\tasks\build\outputs\apk\debug\tasks-debug.apk"
```
