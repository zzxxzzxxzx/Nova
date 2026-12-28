# NOVA Browser

**NOVA Browser** is a privacy-first, gesture-driven Android web browser built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Room**, and isolated **WebView** pools.

> **Current Version:** `v4.0.0-beta.3` (Build `39`) — **NOVA 4.0 Spatial M3 / Arc Search Redesign (Pre-Release)**

---

## Key Features (NOVA UI 3.0)

### One-Handed, Gesture-First Browser Chrome
- **Bottom Gesture Address Bar (`NovaGestureOmnibox`)**: Anchored ergonomically in the lower thumb zone (`56.dp` expanded), smoothly collapsing into a slim `28.dp` floating status pill (SSL lock icon, domain name, and linear progress indicator) on downward WebView scroll and expanding on upward scroll or page top/bottom.
- **Horizontal Tab-Switching Drag**: Swipe left or right on the address pill (with `HapticFeedbackType.TextHandleMove` feedback) to preview and switch adjacent tabs strictly within the active isolated session (Normal or Private).
- **Vertical Drawer Gesture & Dynamic Site Tint**: Swipe up on the omnibox to open `TabOverviewSheet`, with optional 8–12% tonal chrome tinting extracted from the active page's theme color or favicon.

### Bento Control Center (`NovaControlCenterSheet`)
- **Quick Toggle Tiles**: Tactile squircle toggles (`20.dp` radius, `48.dp+` touch targets) for **AdBlock** (with live blocked count badge), **Desktop Site**, **Reader Mode**, and **Quick Translate**.
- **Bento Tool Grid**: Quick access to **Web Automation** (with active workflow status), **Page Intelligence / Notes**, **Find in Page**, **QR Share**, **Downloads**, and **Bookmarks/History**.
- **Interactive Security Shield Pill**: Displays live `IdnSecurityEngine` posture (`TRUSTED` / `UNUSUAL` / `SUSPICIOUS`), tracker counts, and cookie status, opening the Site Security & Cookie Inspector on tap.

### Unified Home Canvas & Spatial Tab Overview
- **Thumb-Zone Home (`HomeScreen`)**: Ergonomic lower-zone search/URL pill alongside the search engine selector, Pinned Favorites strip, and a compact **Continue Browsing** card without redundant bottom navigation bars.
- **Spatial Tab Switcher (`TabOverviewSheet` / `TabOverviewScreen`)**: Pinned/Favorite chips, a 2-column staggered card grid (`24.dp` rounded corners) with live/cached WebView thumbnails, active-tab accent borders, sleeping-tab indicators, and swipe-to-dismiss.
- **OLED Private Mode**: Dedicated `#090B0E` OLED-dark Private theme with subtle security accent borders, strict Normal vs. Private isolation (`TabSessionCoordinator` & `WebViewPoolManager`), and session-wipe controls.

### Core Privacy, Security & Automation Engines
- **Ad & Tracker Blocking (`AdBlockerEngine`)**: EasyList/EasyPrivacy and optional custom HTTPS filter list support, off-UI-thread rule compilation, and local caching.
- **Security & Privacy Suite**: `IdnSecurityEngine` (Unicode/Punycode homograph detection), `AntiFingerprintingEngine`, `CookiePrivacyManager`, `SitePermissionManager`, `SafeBrowsingChecker` (remote URLhaus lookup skipped and cache isolated in Private mode), `AppLockManager` (PBKDF2 PIN hashing, async verification, auto-rehash, exponential lockout), and `NavigationHistoryManager`.
- **In-App Updater (`GitHubUpdateManager`)**: Downloads versioned GitHub Release APKs (`NOVA-Browser-v*.apk`) with optional SHA-256 checksum validation and signing-certificate continuity verification before launching the system installer.
- **Web Automation (`WebAutomationEngine`)**: Coroutine-based sequential workflow runner with approved-domain validation and Private Mode boundaries.

---

## Tech Stack & Requirements

- **Language & UI:** Kotlin, Jetpack Compose, Material 3 (`WindowInsets.safeDrawing`, `48.dp` minimum touch targets, OS reduced-motion support)
- **Persistence:** Room (`exportSchema = true`, schema JSONs stored under `app/schemas/`), DataStore Preferences
- **SDK:** `minSdk 24` · `targetSdk 36` · `compileSdk 36`
- **Build Tools:** JDK 21, Gradle Wrapper (`9.3.1`), R8 shrinking/optimization for release builds, Android Studio

---

## Build & Run Locally

1. Clone the repository and open it in **Android Studio** (or use the CLI with JDK 17 and Android SDK configured).
2. Create a `.env` file in the project root if needed (see `.env.example`):
   ```bash
   cp .env.example .env || touch .env
   ```
3. Build the Debug APK:
   ```bash
   # Linux / macOS
   ./gradlew assembleDebug

   # Windows PowerShell
   .\gradlew.bat assembleDebug
   ```
   The generated APK is written to `app/build/outputs/apk/debug/app-debug.apk`.
4. Run unit tests:
   ```bash
   ./gradlew testDebugUnitTest
   ```

> **Note on Debug Signing:** `app/build.gradle.kts` automatically uses `debug.keystore` when present and falls back to standard AGP debug signing when absent, so local and CI debug builds work without extra keystore setup.

---

## Automated CI & Releases

The GitHub Actions workflow at [`.github/workflows/build-apk.yml`](.github/workflows/build-apk.yml) runs on `push` to `main` or version tags (`v*`), `pull_request` to `main`, and manual `workflow_dispatch`:
- Uses `ubuntu-latest` with JDK 21 (`temurin`) and Gradle caching.
- On pull requests: runs `testDebugUnitTest lintDebug assembleDebug`.
- On pushes to `main`, `v*` tags, or `workflow_dispatch`: decodes signing secrets, runs `testDebugUnitTest lintDebug assembleRelease` (with R8 shrinking & resource shrinking enabled), verifies the APK signing certificate, and generates a `.sha256` checksum.
- Uploads **`NOVA-Browser-v<version>-apk`** (APK + `.sha256` checksum) as a workflow artifact (14-day retention).
- Publishes a versioned GitHub Release (`v<version>`) with the APK and `.sha256` checksum when the tag does not already exist (or on `workflow_dispatch`). Pre-release versions (containing `-`, e.g. `4.0.0-beta.1`) are automatically marked as GitHub **Pre-releases** without replacing `Latest`.

---

## Changelog

See [CHANGELOG.md](CHANGELOG.md) for full release notes and version history.
