---
name: krillion-unslop
description: Rules for Krillion Unslop and Shortest-Path Jetpack Compose UI design across all Krillion apps.
---

# Krillion Unslop & Shortest-Path UI Skill

Use this skill whenever designing, auditing, or refactoring Jetpack Compose screens in KrillionApps.

## Core Principles

1. **Zero Horizontal Filter/Option Scrolling**:
   - Never use `horizontalScroll(...)` or `LazyRow` for filters, categories, sort modes, folders, presets, tags, ISO/WB/Grid options, or mode pickers.
   - Dragging horizontally to reach an off-screen option adds friction and hides choices.
   - Replace them with `KrillionDropdownSelector` (1 tap opens a vertical menu with all options visible and a check icon on the active choice) or a compact icon trigger opening a vertical list/dialog.

2. **Shortest Path Always**:
   - Every common action or filter switch should take at most 2 taps (open selector -> pick item) with zero horizontal swiping.
   - Show a 1-tap `Close` clear button immediately next to the active filter dropdown whenever a non-default filter is active.
   - Keep management actions (`+ New filter`, `Manage filters`, `Configure`) inside the same dropdown or adjacent `Tune` icon button rather than sprawling chip walls.

3. **No Redundant Persistent Chrome**:
   - Use the shared floating search FAB (`KrillionFloatingSearchFab`) + `KrillionSearchDialog` instead of fixed top search bars.
   - When a search query is active, display a compact dismissible `KrillionActiveSearchChip`.
   - Do not duplicate search icons in the top bar when the floating search FAB is present.

4. **Clean Vertical Hierarchy & Narrow-Screen Safety**:
   - Every list of selectable entities (tags, metadata matches, files, contacts, presets) uses vertical rows with leading icon/art, title, subtitle underneath, and clear status badges.
   - On compact screens (e.g. 720px wide), stack descriptive copy and action buttons vertically inside permission/empty-state cards instead of squeezing a button into the same horizontal `Row`.

5. **AMOLED Discipline & Copy**:
   - Preserve high-contrast AMOLED surfaces with restrained accent color usage.
   - Keep UI copy concise, direct, and professional in both `res/values/strings.xml` and `res/values-pt-rBR/strings.xml`.
   - Never use em-dashes, en-dashes, prose `--`, or `"100% offline"` in strings or docs.
   - Zero new external Gradle dependencies; code identifiers in `en-US`, comments/KDoc in `pt-BR`.

6. **Settings-Only Export/Import**:
   - All app-level Backup, Export, and Import actions (JSON, CSV, Markdown reports, `.ics`, `.vcf`, `.m3u8`, Spotify CSV, AutoEQ) must live inside `KrillionSettingsScreen(extraSections = { ... })` using `KrillionBackupSection` or `KrillionPreferenceRow`.
   - Never place loose Export/Import buttons on main app tabs.
