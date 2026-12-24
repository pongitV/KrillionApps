---
name: krillion-a11y
description: Accessibility (TalkBack, WCAG AA contrast, touch targets, and font scaling) rules for Jetpack Compose screens across all Krillion apps.
---

# Krillion Accessibility (a11y) Skill

Use this skill whenever creating, reviewing, or refactoring Jetpack Compose UI in KrillionApps.

## Core Principles

1. **Explicit Content Color on Translucent Surfaces**:
   - Material 3 `contentColorFor()` only matches exact opaque theme colors and falls back to `Color.Black` on `Color.Transparent` or `*.copy(alpha = ...)`.
   - Always pass explicit `contentColor = MaterialTheme.colorScheme.on...` on any `Surface`, `Scaffold`, or overlay using `Color.Transparent` or `.copy(alpha = ...)`.
   - Never rely on implicit text color inheritance inside translucent dark-theme containers.

2. **Contrast Discipline (WCAG 2.2 AA)**:
   - Maintain at least `4.5:1` contrast for normal text and `3:1` for large text, icons, and active control borders in both deep-black AMOLED (`#000000`..`#101010`) and Light (`#FFFFFF`) themes.
   - Do not use low-opacity gray text on dark surfaces for primary labels or action icons.

3. **Touch Targets (Minimum 48x48dp)**:
   - Every interactive `IconButton`, button, toggle row, or icon trigger must expose at least a `48.dp` touch target (minimum `44.dp` only inside tightly packed toolbar rows).
   - Keep visual icon sizes compact (`18.dp`..`24.dp`) while keeping the interactive container generous.
   - For settings toggles, prefer `KrillionToggleRow` (`Modifier.heightIn(min = 48.dp).toggleable(role = Role.Switch)`) with `Switch(checked = checked, onCheckedChange = null)` so TalkBack merges label and state into one focusable node.

4. **TalkBack Semantics & Labels**:
   - Every interactive `Icon` or `Image` inside a clickable control without visible text must provide a localized `contentDescription` from `res/values/strings.xml` and `res/values-pt-rBR/strings.xml`.
   - Use `contentDescription = null` only when the icon is purely decorative or sits inside a control that already provides a clear text label.
   - Use `Modifier.semantics` when grouping metadata badges or setting traversal order where visual order differs from reading order.

5. **Font Scaling & Narrow-Screen Safety**:
   - Guard single-line tabs and headers with `maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis` and use `PrimaryScrollableTabRow` when tab labels can wrap on `720px` screens or enlarged font scales.
   - Respect user font scale preferences without clipping labels inside fixed-height rows.
   - Keep animations meaningful and avoid forcing continuous distracting motion when unnecessary.
