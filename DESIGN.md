# NOVA Browser — Design System (NOVA 4.0 Spatial M3 / Arc Search)

This document defines NOVA Browser's **Spatial M3** visual language and layout architecture.

## Brand Identity
- **Default Palette**: **Iris Indigo** (`ROYAL_INDIGO`, `#4338CA` light / `#818CF8` dark) + **Warm Coral Tertiary** (`#E11D48` / `#FFE4E6` light, `#FDA4AF` / `#4C0519` dark).
- **Tonal Surface Ramp**:
  - Light: Lavender-tinted (`#F5F3FF` -> `#FFFFFF` -> `#EEECF8` -> `#E5E2F3` -> `#DAD6EC` -> `#CEC8E4`).
  - Dark: Midnight-indigo (`#070710` -> `#111120` -> `#17172A` -> `#1F1F36` -> `#282845`), preserving `Amoled*` and `PrivateOled*` (`#090B0E`) contrast invariants (`ThemeContrastTest`).

## Architecture
- **Home (`HomeScreen.kt`)**: Asymmetric 2-column Bento Hero Grid (NOVA + live Shield card, stacked Coral Private + Tabs cards), horizontal Quick Spaces chip strip, tonal Favorites card, Continue Browsing card, and detached Split Floating Dock.
- **Browser Chrome (`NovaGestureOmnibox`)**: Detached Split Floating Dock (`56.dp` floating URL pill + circular Tabs badge + Coral Menu Hub button) collapsing smoothly to a `28.dp` status pill on scroll.
- **Tab Overview (`TabOverviewScreen.kt`)**: Snapping horizontal peeking carousel (`LazyRow` + `rememberSnapFlingBehavior`) of tall portrait preview cards, with `COMPACT_LIST` fallback and elevated pill action dock.
- **Control Center (`NovaControlCenterSheet.kt`)**: Top-anchored 5-circle `50.dp` quick-navigation hub, filled `primary` active toggle squircles (`24.dp`), tonal Bento tool tiles, and full-tonal `NovaSecurityShieldPill`.
- **Shared Components (`NovaMaterialComponents.kt`)**: Full-pill buttons, borderless tonal cards, official M3 `Switch` with `Icons.Outlined.Check` thumb icon (`NovaSwitch`), `secondaryContainer` progress tracks, and 120Hz-friendly `NovaModalBottomSheet`.
