# KrillionApps Revamp Plan (Post `v0.2.0`)

Baseline backup published at Git tag **`v0.2.0`** (all 20 active apps synchronized on `versionName = "0.2.0"`).

## 1. Research Summary (Best Open-Source Agent Skills)

| Category | Reference Repositories | Key Practices Adopted |
| :--- | :--- | :--- |
| **UI & Design (Android / M3)** | `android/skills`, `pbakaus/impeccable`, `NI3singh/android-compose-design-skill`, `wshobson/agents` (`mobile-android-design`) | Material 3 depth tokens, deep-black AMOLED restraint, edge-to-edge safety, spring motion physics, zero generic AI slop |
| **Accessibility (a11y / WCAG)** | `new-silvermoon/awesome-android-agent-skills` (`android-accessibility`), `addyosmani/agent-skills` (`accessibility`) | `48x48dp` minimum touch targets, explicit `contentColor` on translucent surfaces, TalkBack `contentDescription` and `Role.Switch` semantics, WCAG 2.2 AA contrast, font-scaling safety |
| **Performance & Efficiency** | `aldefy/compose-skill` (`compose-expert`), `anhvt52/jetpack-compose-skills` | `collectAsStateWithLifecycle()`, phase deferral (`offset { }`, `graphicsLayer { }`), stable `Lazy*` keys, `derivedStateOf`, IPC/sensor throttling, strict listener/handler cleanup |
| **DRY & Anti-Redundancy** | `addyosmani/agent-skills`, `dry-code-refactoring` community patterns | Rule of Three, shared component reuse inventory, orphan string/import cleanup, strict app-boundary ownership |

## 2. Tailored Workspace Skills Created

- [`.agents/skills/krillion-unslop/SKILL.md`](.agents/skills/krillion-unslop/SKILL.md): shortest-path navigation, zero horizontal filter scrolling, AMOLED discipline, and Settings-only export/import.
- [`.agents/skills/krillion-a11y/SKILL.md`](.agents/skills/krillion-a11y/SKILL.md): TalkBack labels, `48dp` touch targets, explicit `contentColor`, contrast, and font scaling.
- [`.agents/skills/krillion-compose-perf/SKILL.md`](.agents/skills/krillion-compose-perf/SKILL.md): lifecycle-aware state collection, phase deferral, stable lazy keys, IPC throttling, and memory cleanup.
- [`.agents/skills/krillion-anti-redundancy/SKILL.md`](.agents/skills/krillion-anti-redundancy/SKILL.md): `:core` reuse catalog, Rule of Three, dead-code removal, and module ownership boundaries.

## 3. Baseline Audit Metrics (`v0.2.0`)

Measured across the 20 active apps (`apps/*/src/main/java`):

| Metric | Baseline (`v0.2.0`) | Target |
| :--- | :---: | :---: |
| Plain `.collectAsState()` calls | `19` (across 12 apps) | `0` |
| `collectAsStateWithLifecycle()` calls | `14` | `33+` |
| `Lazy*` `items(...)` without `key` | `2` (`ClockApp`, `EmailApp`) | `0` |
| Duplicated `formatBytes` / `formatSize` | `5` apps (`appmanager`, `cleaner`, `files`, `manager`, `sysinfo`) | `1` shared helper (`KrillionFormatters`) |
| Duplicated private `ToggleRow` | `1` (`LauncherApp`) | `0` (shared `KrillionToggleRow`) |
| Interactive `IconButton` with `contentDescription = null` | `6` | `0` |
| Undersized `IconButton` (`< 48.dp`) | `23` sites | Upgraded touch targets (`44dp..48dp`) |
| Translucent `Surface(color = *.copy(alpha))` | Audited in `EmailApp`, `LauncherApp`, `NotesApp`, `WeatherApp` | Explicit `contentColor` everywhere |
| Remaining `.horizontalScroll(...)` sites | `6` (`Calculator`, `Notes` canvas/editor toolbars) | Documented for Wave 2 evaluation |

## 4. Phased Revamp Roadmap

### Wave 1 (Core Health, Perf, A11y & DRY) - Completed
- [x] Add `KrillionFormatters.formatBytes(bytes: Long)` and `formatKilobytesOrMegabytes(bytes: Long)` in `:core:common` with unit tests and delegate all 5 duplicated app formatters (`appmanager`, `cleaner`, `files`, `manager`, `sysinfo`).
- [x] Add `KrillionToggleRow` (merged TalkBack `Role.Switch` semantics, `heightIn(min = 48.dp)`) to `:core:designsystem` and upgrade `KrillionValueStepper` button targets from `26.dp` to `34.dp`.
- [x] Replace `LauncherApp`'s private `ToggleRow` with `KrillionToggleRow` (`privateToggleRow = 0`).
- [x] Migrate all `19` `.collectAsState()` call sites across 12 apps to `.collectAsStateWithLifecycle()` (`collectAsState = 0`, `collectAsStateWithLifecycle = 33`).
- [x] Add stable `key` lambdas to `ClockApp.kt` and `EmailApp.kt` (`keylessItems = 0`).
- [x] Add explicit `contentColor` to translucent `Surface` containers in `EmailApp`, `LauncherApp`, `NotesApp`, and `WeatherApp`.
- [x] Fix interactive `IconButton` `contentDescription = null` in `AppManagerApp`, `ToolsScreen` (Calculator), `CleanerApp`, `FilesApp`, `GalleryApp`, `PhotoEditorScreen`, `LauncherApp`, `PhoneApp`, and `WeatherApp`.
- [x] Upgrade undersized `IconButton` touch targets (`28.dp..36.dp` to `44.dp`) in `PhotoEditorScreen`, `LauncherApp`, `NotesApp`, `PhoneApp`, and `WeatherApp`.

### Wave 2 (Completed)
- [x] Replaced both `.horizontalScroll(...)` toolbars in `Notes/DrawingCanvas.kt` with `FlowRow` (zero horizontal scrolling, `32.dp` color swatch targets with accessibility descriptions) and added `contentDescription` to all 8 Markdown toolbar icons in `Notes/NoteEditorScreen.kt`. Remaining `.horizontalScroll(...)` sites (`4`): single-line expression displays (`CalculatorApp`, `SolverScreen`) and photo attachment strip + Markdown toolbar (`NoteEditorScreen`).
- [x] Added `KrillionFormatters.formatDurationMs(ms, includeHours)` in `:core:common` with unit tests and delegated `MusicApp.formatTime` and `VideoApp.formatDuration`, plus replaced the final inline KB size format in `GalleryApp.kt` with `KrillionFormatters.formatBytes(...)` (`inlineKbFmt = 0`).
- [x] Added `@Immutable` annotations on list-item UI models in `Music` (`AudioTrackItem`, `TrackTagOverride`), `Gallery` (`GalleryMediaItem`, `VaultMediaEntry`), `Files` (`FileEntry`, `ZipEntryInfo`, `FileBookmark`), and `Launcher` (`LauncherAppItem`, `LauncherHomePlacement`, `LauncherGestureConfig`).
- [x] Removed `139` verified orphan string keys across `18` active modules in both `values/strings.xml` and `values-pt-rBR/strings.xml`, fixing both `calculator` parity gaps (`TOTAL_ORPHANS = 0`, `TOTAL_PARITY_GAPS = 0`).

## 5. Verification Checklist

- Full unit test suite + debug APK build: `./gradlew testAllDebug assembleAllDebug --no-daemon`.
- Re-run audit script confirming zero plain `.collectAsState()`, zero keyless `Lazy*` items, delegated `formatBytes`/`ToggleRow`, and zero forbidden dashes in docs/skills.
- Headless `krillion_api36` emulator smoke test across representative apps (`launcher`, `phone`, `music`) confirming live PIDs and zero crashes.
