---
name: krillion-anti-redundancy
description: DRY enforcement, shared core component reuse, dead-code removal, and strict app-boundary rules across all Krillion apps.
---

# Krillion Anti-Redundancy & DRY Skill

Use this skill before creating any new helper, UI component, string, or feature in KrillionApps.

## Mandatory Core Reuse Inventory

Check `:core:designsystem` and `:core:common` before writing any new component or utility:

- **`:core:designsystem` (`com.krillion.core.designsystem.*`)**:
  - `KrillionActivity` (shared theme, locale, edge-to-edge setup)
  - `KrillionTopAppBar` (standardized icon size and placement)
  - `KrillionSettingsScreen` + `KrillionBackupSection` + `KrillionDefaultAppConfig`
  - `KrillionGridSortDialog` + `KrillionGridSortConfig` + `KrillionSortOption`
  - `KrillionDirectNumberInput` (direct numeric input instead of fixed presets)
  - `KrillionDropdownSelector` + `KrillionEditableFilterBar` (with delete confirmation)
  - `KrillionFloatingSearchFab` + `KrillionSearchDialog` + `KrillionActiveSearchChip`
  - `KrillionActionInputBar`, `KrillionAppIcon`, `KrillionPermissionCard`, `KrillionBadge`, `KrillionValueStepper`, `KrillionToggleRow`, `KrillionEmptyState`, `KrillionSectionHeader`, `KrillionTokens`
- **`:core:common` (`com.krillion.core.common.*`)**:
  - `AtomicFileStore`, `KrillionJson`, `KrillionFilterJson`, `KrillionFilterMutations`
  - `KrillionFormatters` (shared `formatBytes` and numeric display helpers)
  - `KrillionViewPrefsRepository`, `ThemePreferencesRepository`, `KrillionShareHelper`, `KrillionQrEncoder`, `LauncherIconSwitcher`

## Core Rules

1. **Rule of Three (Avoid Premature Abstraction)**:
   - Extract a helper into `:core:common` or `:core:designsystem` when the same behavior is genuinely duplicated across 3+ apps or represents a core suite convention (like `formatBytes` or `KrillionToggleRow`).
   - Do not merge coincidental code that evolves for different domain rules.

2. **Dead-Code & Orphan Cleanup**:
   - Remove unused imports, unreachable branches, private helpers with zero call sites, and obsolete strings from both `res/values/strings.xml` and `res/values-pt-rBR/strings.xml` whenever removing a UI control or feature.
   - Prefer refactoring and deleting obsolete code over keeping unused wrappers or legacy flags.

3. **App-Boundary Separation (Zero Feature Duplication)**:
   - Storage cleanup, orphan detection, and duplicate-file removal belong strictly in **Krillion Cleaner** (do not duplicate cleaner popups inside Gallery or Files).
   - Contact management belongs strictly in **Krillion Phone** (legacy `apps/contacts/` is historical reference only).
   - App-level backup, export, import, and default-app selectors live strictly inside `KrillionSettingsScreen`.

4. **Scope Guardrails**:
   - Keep refactors focused on the targeted module or shared contract.
   - Preserve exact behavior and run unit tests before and after extracting shared helpers.
