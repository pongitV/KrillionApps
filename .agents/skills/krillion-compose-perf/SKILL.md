---
name: krillion-compose-perf
description: Performance, lifecycle safety, recomposition control, and memory/battery discipline rules for Jetpack Compose across all Krillion apps.
---

# Krillion Compose Performance & Efficiency Skill

Use this skill whenever writing, optimizing, or auditing Jetpack Compose UI, background services, or device integrations in KrillionApps.

## Core Principles

1. **Lifecycle-Aware Flow Collection**:
   - Always collect `StateFlow` / `Flow` using `collectAsStateWithLifecycle()` (`androidx.lifecycle.compose.collectAsStateWithLifecycle`), never plain `collectAsState()`.
   - This pauses upstream collection automatically when an activity moves to background, protecting battery and CPU.

2. **Phase Deferral for Gestures & Animations**:
   - Read frequently changing state (drag positions, scroll offsets, wave scales, live spectrograms) inside layout or draw lambdas such as `Modifier.offset { IntOffset(...) }` and `Modifier.graphicsLayer { ... }`.
   - Avoid driving continuous per-pixel state reads directly in the Composition phase.

3. **Stable Keys & Recomposition Control**:
   - Always supply a stable, unique `key = { ... }` lambda to `LazyColumn`, `LazyVerticalGrid`, and `LazyRow` `items(...)` calls.
   - Never use list indices as keys when items can be inserted, removed, or reordered.
   - Use `remember(...)` with accurate keys for sorting/filtering transformations and `derivedStateOf` when converting rapid scroll/input state into coarse boolean or index states.
   - Keep UI state data classes immutable (`val` properties and immutable lists) so Compose can skip unchanged subtrees.

4. **IPC, Binder & Sensor Throttling**:
   - Throttle expensive Binder/system calls (such as `AppWidgetHostView.updateAppWidgetSize(...)`, PackageManager queries, and MediaStore rescans) during active drags or resizes, and flush the final exact value on gesture end.
   - Sample sensors, audio levels, and system telemetry only while the screen is active in foreground.

5. **Memory & Resource Cleanup**:
   - Unregister `BroadcastReceiver`, lifecycle observers, and sensor listeners inside `DisposableEffect { onDispose { ... } }`.
   - Cancel pending `Handler` callbacks in `onDetachedFromWindow()` for custom Android `View` wrappers.
   - Recycle synthetic `MotionEvent` instances immediately after dispatch and decode/cache icons and thumbnails at display resolution rather than full camera resolution.
