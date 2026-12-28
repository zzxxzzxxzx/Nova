# NOVA Browser — Design System (`B · Expressive M3`)

This document defines NOVA Browser's full-system **Material 3 Expressive** visual language.

## Principles
1. **Tonal layering over borders**: Use the 5 calibrated Material 3 `surfaceContainer*` steps (`Lowest` -> `Low` -> `Container` -> `High` -> `Highest`) to express hierarchy. Avoid redundant `1.dp` gray borders on cards and tiles; reserve borders for active selection states (e.g., active tab card) and explicit outlined inputs/buttons.
2. **Expressive shapes**:
   - `extraSmall = 8.dp` · `small = 12.dp` · `medium = 16.dp` · `large = 24.dp` · `extraLarge = 28.dp`
   - Full-pill (`CircleShape`) for `NovaSearchBarPill`, `NovaGestureOmnibox`, `NovaPrimaryButton`, `NovaTonalButton`, `NovaOutlinedButton`, and bottom-sheet action rows.
   - `24.dp` squircles for Control Center toggle/tool tiles and Tab Overview cards.
3. **Full Material 3 components**:
   - `NovaSwitch` / `NovaSwitchRow`: official M3 `Switch` with `Icons.Outlined.Check` thumb icon when checked.
   - `NovaQuickToggleTile`: filled `primary` / `onPrimary` when active, `surfaceContainerHigh` when inactive.
   - `NovaBentoToolTile`: tonal `surfaceContainer` (`primaryContainer` when active) with `primary` icon tint.
   - `NovaSecurityShieldPill`: full-tonal semantic container fill (`successContainer` / `warningContainer` / `errorContainer`) with `surfaceContainerLowest` status badge chip.
   - `NovaModalBottomSheet`: `surfaceContainerLow`, `28.dp` top corners, official `BottomSheetDefaults.DragHandle()`.
   - `NovaLinearProgress`: rounded `LinearProgressIndicator` paired with `secondaryContainer` track.
   - `NovaTopAppBar`: `surfaceContainerLow` resting -> `surfaceContainer` scrolled.
4. **Accessibility & motion**:
   - Minimum `48.dp` touch target across interactive controls (`minimumInteractiveComponentSize()`).
   - WCAG AA contrast preserved across Light, Dark AMOLED, Private OLED (`#090B0E`), Dynamic Color, and all 21 `AccentPalette` presets (`ThemeContrastTest`).
   - Subtle `0.97f` press scale and OS reduced-motion support (`NovaMotion.rememberAnimationsEnabled()`).
   - Zero heavy blur layers inside modal sheets for crisp 120Hz rendering.
