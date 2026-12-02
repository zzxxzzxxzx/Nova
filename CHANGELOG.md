# Changelog

All notable changes to **NOVA Browser** are documented in this file.

## v2.15.2 (Build 31) — NOVA Homepage Redesign
- **Focused Homepage**: Rebuilt the home surface around the centered NOVA identity, a compact profile switcher, search with voice and QR actions, AI Mode, Incognito, and a customizable Quick Access grid for Google, YouTube, Facebook, and X.
- **Navigation and Content**: Replaced the home bottom navigation with Home, dynamic Tabs, Downloads, and Menu while keeping bookmarks, history, reading list, profiles, settings, and other destinations available. Removed only Continue Browsing and Reading List homepage previews.
- **Visual Refresh**: Applied a deep navy backdrop with subtle flowing blue gradients and a responsive, uncluttered layout; preserved wallpaper customization, profile data, and existing favorite management.

## v2.15.1 (Build 30) — Homepage Design Foundation
- **Premium Homepage Refresh**: Replaced the oversized centered identity and crowded utility row with compact NOVA branding, profile and protection entry points, and a prominent reusable search/address field while retaining search engine selection, voice input, QR scanning, and suggestions.
- **Personalized Shortcuts**: Refined the responsive favorites grid and customization entry point, with clearer empty-state guidance and preserved reorder, edit, color, and remove actions.
- **Continue Browsing & Saved Content**: Separated recent visits from bookmarks, grouped bookmark previews by folder, and added a profile-aware Reading List preview with clear empty states and direct navigation.
- **Material 3 Foundation**: Tightened shared shape and elevation tokens, refined search, card, menu, dialog, and bottom-navigation surfaces, and retained system light/dark, custom accent, density, wallpaper, accessibility, and reduced-motion behavior.

## v2.14.1 (Build 28) — APK Compatibility Fix
- **32-bit ARM Device Support**: Included the `armeabi-v7a` ABI in APK builds, alongside `arm64-v8a` and `x86_64`, so supported 32-bit ARM devices can install the app.

## v2.14.0 (Build 27) — Responsive UI Refinement
- **Landscape Home Layout**: Reflowed the NOVA identity into a compact horizontal header, tightened quick actions and Favorites in short windows, prioritized the search field, and adapted the favorite grid for wider screens.
- **Browser Chrome**: Compact-height windows use a single toolbar row with a focused quick action; other actions remain accessible through the organized menu, while taller windows retain the selected split-bar layout.
- **Adaptive Tab Overview**: Tab cards use adaptive columns and shorter landscape previews; Private tabs are labeled consistently, including sleeping tabs and the private home page.
- **Consistent Secondary Screens**: Standardized the centered content width across bookmarks, history, downloads, reading list, notes, security, diagnostics, workflows, wallpaper studio, and settings for phones, landscape, and tablets.
- **Rotation and Release Metadata**: Kept the existing no-recreation orientation handling so WebView sessions and scroll state survive rotation; updated app metadata and version to 2.14.0 (Build 27).

## v2.13.1 (Build 26) — Navigation & Menu Cleanup
- **Clearer Homepage Actions**: Grouped the Home overflow menu into Library, Page tools, and Support sections, and removed its duplicate Bookmarks shortcut because Bookmarks already has a dedicated bottom-navigation destination.
- **Organized Browser Menu**: Added clear Page tools, Share & copy, Tabs & library, and Security & settings groups while preserving all browser actions and destinations.

## v2.13.0 (Build 25) — Material 3 UI Transformation (Stage 4)
- **Global UI Consistency & Material 3 Standardization**: Rebuilt and unified all remaining application screens (`BookmarksScreen`, `HistoryScreen`, `ReadingListScreen`, `WebNotesScreen`, `DiagnosticsScreen`, `QrScannerScreen`, `AppLockScreen`, `WallpaperStudioScreen`, `WorkflowManagerScreen`, and `PageComparisonOverlay`) using Material 3 `Scaffold(contentWindowInsets = WindowInsets.safeDrawing)`, `NovaTopAppBar`, `NovaCard`, semantic surface containers, and standard typography while preserving all feature capabilities and test tags.
- **Dialogs & Bottom Sheets Modernization**: Standardized all modal dialogs (`NovaAlertDialog`, `NoteEditorDialog`, `WorkflowEditorDialog`, `AutomationStepEditorDialog`, `pendingDeleteWorkflow`, `showSecurityInfoDialog`, `ImageSearchDialog`, `TranslateDialog`, `SmartLinkPreviewDialog`, `QrShareDialog`, Phase 1/2 tools sheets) to `surfaceContainerHigh` and bottom sheets (`PageIntelligenceSheet`, `ClipboardManagerSheet`) to `surfaceContainerLow` with explicit `BottomSheetDefaults.DragHandle()`.
- **Motion & Responsive Transitions**: Added OS reduced-motion check (`Settings.Global.ANIMATOR_DURATION_SCALE`) and `settings.smoothAnimations` gating; replaced screen navigation transitions with responsive M3 `AnimatedContent` (<= 200ms subtle fade + horizontal slide); removed expensive infinite alpha pulsing in mini-player; added `Modifier.animateItem()` to tab grid/list rows.
- **Accessibility & Touch Target Compliance**: Enforced Android 48.dp minimum interactive component size (`minimumInteractiveComponentSize()`) across all action buttons, icon buttons, color swatches, dropdown menu anchors, and list row actions application-wide.

## v2.12.0 (Build 24) — Material 3 UI Transformation (Stage 3)
- **Settings Redesign**: Rebuilt `SettingsScreen` and `SettingsSubpages` using Material 3 `Scaffold`, `NovaTopAppBar`, `NovaSettingsSection`, `NovaCard`, `NovaSegmentedControl`, `NovaEmptyState`, and `NovaAlertDialog`, with pill search, clear section hierarchy, 48.dp touch targets, and consistent nested category subpages while preserving all settings, search entries, and behaviors.
- **Security Dashboard Redesign**: Modernized `SecurityDashboardScreen` with a structured Material 3 security overview card, neutral status posture chips, 2×2 metric tiles, organized protection controls (`NovaSwitchRow`), Smart Cookie Management, Anti-Fingerprinting, IDN protection, Website Permissions, and Custom Blocklist cards without excessive color clutter.
- **Downloads & Media Library Redesign**: Upgraded `DownloadsScreen`, `MediaGridCard`, `MediaListRow`, and `MediaScreens` (`MediaPreviewDialog`, `MediaDetailsDialog`, `MediaRenameDialog`, `PrioritySelectionDialog`) with Material 3 `Scaffold`, `NovaTopAppBar`, `PrimaryTabRow`, `NovaSegmentedControl` concurrency selector, clear Downloading/Queued/Paused/Completed/Failed state indicators, `NovaLinearProgress`, M3 overflow menus/dialogs, and polished Media Library grid/list thumbnails and player controls.

## v2.11.0 (Build 23) — Material 3 UI Transformation (Stage 2)
- **Homepage Redesign**: Upgraded `HomeScreen` to a `LazyColumn`-backed Material 3 layout for smoother scrolling, added an intuitive search engine selector pill with dropdown indicator inside `NovaSearchBarPill`, and added an organized **Recently Visited & Saved Bookmarks** quick-access section (Normal mode only) with `NovaSegmentedControl` switching and 1-tap opening.
- **Tab Overview Redesign**: Rebuilt `TabOverviewScreen` with Material 3 `Scaffold`, `SingleChoiceSegmentedButtonRow` for Normal/Private tabs, `NovaEmptyState`, `NovaAlertDialog`, `NovaPrimaryButton`/`NovaTonalButton`, and consistent `TabPreviewCard` and `CompactTabRow` designs featuring cached/live previews, clear active-tab borders and badges, and smooth swipe-to-close.
- **Browser Toolbar Controls**: Modernized `BrowserScreen` navigation and toolbar controls with `minimumInteractiveComponentSize()` 48.dp touch targets, 1-tap inline Back navigation, consistent filled/outlined Material 3 icons (`Icons.Filled.Bookmark` / `Icons.Outlined.BookmarkBorder`), and a refreshed tab switcher badge.

## v2.10.0 (Build 22) — Material 3 UI Transformation (Stage 1)
- **Material 3 Foundation**: Established centralized Material 3 `ColorScheme`s (Oceanic Blue primary accent, neutral backgrounds, layered `surfaceContainerLowest`–`surfaceContainerHighest` tonal containers, deep navy typography, and Incognito dark scheme), complete M3 `Typography` scale, `NovaShapes`, `NovaSpacing`, and `NovaElevation` tokens across `Color.kt`, `Type.kt`, `Theme.kt`, and `GlassComponents.kt`.
- **Shared Material 3 Component System**: Added `NovaMaterialComponents.kt` providing reusable M3 components (`NovaTopAppBar`, `NovaNavigationBar`, `NovaSearchBarPill`, `NovaTextField`, `NovaCard`, `NovaOutlinedCard`, `NovaSectionCard`, `NovaPrimaryButton`, `NovaTonalButton`, `NovaOutlinedButton`, `NovaTonalIconButton`, `NovaFab`, `NovaSegmentedControl`, `NovaSwitchRow`, `NovaSettingsItemRow`, `NovaModalBottomSheet`, `NovaAlertDialog`, `NovaLinearProgress`, `NovaEmptyState`, and `NovaErrorState`).
- **Home, Navigation & Browser Chrome Redesign**: Redesigned `HomeScreen` with a Material 3 `Scaffold`, bottom `NovaNavigationBar`, `NovaFab` for quick tab creation, `NovaSearchBarPill`, and clean tonal shortcut tiles; updated `BrowserScreen` address bar pill, split bar, `LinearProgressIndicator`, Find-in-Page bar, interstitial card, and `OmniboxOverlay` to Material 3 minimal styling.

## v2.9.0 (Build 21) — Phase 6, Stage 1: Web Automation Foundation
- **Web Automation Engine**: Added a coroutine-based, UI-independent `WebAutomationEngine` supporting sequential workflow execution, start, pause, resume, safe cancellation, configurable step timeouts, post-step delays, and failure policies (`STOP` / `CONTINUE`) without spawning extra WebViews.
- **Reusable Web Actions**: Implemented 11 initial WebView actions (`Open URL`, `Navigate Back`, `Navigate Forward`, `Reload Page`, `Wait for Page Load`, `Wait Duration`, `Click Element`, `Enter Text`, `Scroll`, `Read Visible Text`, and `Check Element Exists`) using safe JSON-escaped DOM interactions.
- **Persistent Workflows & Manager UI**: Upgraded `NovaDatabase` to v11 (`MIGRATION_10_11`) with profile-scoped `automation_workflows` storage, added `WorkflowManagerScreen` following NOVA Minimal Light/Dark design for creating, editing, enabling/disabling, duplicating, deleting, and manually running workflows, and added a live execution bar and menu entry in Browser and Home screens.
- **Safety & Session Boundaries**: Enforced explicit user initiation, approved-domain validation (halting automatically on unapproved domain navigation), sensitive data/form blocking (passwords, payment fields, auth tokens), user confirmation prompts before risky clicks/actions, and Private Mode session boundaries.

## v2.8.0 (Build 20) — Phase 3: Privacy & Security Enhancement
- **Smart Cookie Management**: Added profile-aware `CookiePrivacyManager` and `WebViewPoolManager.resolveCookieStore` respecting Normal, custom browser profiles, and Private browsing isolation. Users can inspect non-HttpOnly cookie names for the active website, clear cookies for the selected website without wiping unrelated domains, or clear session-only / all cookies (with optional site storage cleanup) for the current profile while seeing clear disclosures of Android WebView `CookieManager` `HttpOnly`/path-scoped limitations.
- **Anti-Fingerprinting Protection**: Added `AntiFingerprintingEngine` providing a conservative WebView-compatible layer that reduces User-Agent entropy (stripping device model, OS build ID, and `; wv` marker while preserving Chrome major version), disables form-data persistence in `WebSettings`, integrates with third-party cookie blocking and tracking parameter stripping, supports global toggle in Settings/Dashboard plus per-site compatibility exceptions (`NovaDatabase` v10), and avoids unsafe JS API spoofing.
- **Security Dashboard & Settings Integration**: Extended the existing `SecurityDashboardScreen`, Site Security inspector dialog, Website Compatibility dialog, and `Privacy & Security` settings subpage with unified protection posture status, graceful TLS certificate fallbacks, dedicated Smart Cookie Management and Anti-Fingerprinting cards, and non-duplicated shield toggles.

## v2.7.1 (Build 19)
- **Faster Preview Builds & Incremental Dexing**: Disabled R8 full-app shrinking on `debug` builds (`isMinifyEnabled = false` while preserving `proguard-rules.pro` for release shrinking) and commented out unused Retrofit/Moshi-converter/logging-interceptor dependencies to accelerate debug preview rebuilds.
- **Non-Blocking Cold Launch**: Deferred optional `POST_NOTIFICATIONS` prompt and `FrameMetrics` thread startup until after the first frame renders in `MainActivity`, and moved previous-crash `SharedPreferences` inspection off the main thread in `NovaDiagnostics`.
- **Deferred Chromium & Network Initialization**: Avoided eager Chromium WebView / SafeBrowsing initialization on cold start when landing on the Home Screen, gated startup incognito cleanup on a lightweight dirty-session flag, lazy-initialized `OkHttpClient` instances in `NovaDownloadManager` and `SearchSuggestionsClient`, and scoped secondary `StateFlow` collections in `NovaBrowserApp` to their active screens/dialogs.

## v2.7.0 (Build 18)
- **Startup & Memory Tuning**: Enhanced session restoration pipeline and adaptive memory thresholds to maintain smooth rendering performance across multi-tab browsing sessions.

## v2.6.0 (Build 13–17)
- **UI Responsiveness & Layout Polish**: Refined glassmorphic surface transitions, window insets handling, edge-to-edge padding compliance, and touch target sizing across secondary screens.

## v2.5.0 (Build 12) — Phase 5: Web Intelligence
- **Website Compatibility Mode**: Per-site rendering configurations, mobile/desktop mode switching, User-Agent overrides, automatic page reload, and persistent site-specific rules.
- **Smart Link Preview**: Lightweight long-press hyperlink preview panel displaying destination URL, page title, and actions to open, open in new tab, copy link, and share.
- **Quick Translation Popup**: Text selection translation popup with source language auto-detection, target language selection, copy support, and password/payment field protection.
- **QR Link Sharing**: On-demand QR Code generation for current webpage URLs with save, share, and copy capabilities.

## v2.4.0 (Build 11) — Phase 4: Media & Downloads
- **Smart Download Queue**: Configurable concurrency and priority download manager supporting pause, resume, cancel, retry, speed/ETA calculation, HTTP Range-based resume, and Wi-Fi-only mode.
- **Media Library**: Unified local media manager categorizing Images, Videos, Audio, and Other files with grid/list layouts, search, sorting, thumbnail generation, and playback.
- **Background Audio Mode**: Background and lock-screen audio playback extension with media notifications, Bluetooth/lock-screen controls, audio focus handling, and browser Mini Player.
- **Image & Reverse Search**: Image search integration and reverse image search supporting storage selection, sharing, compression, and provider options.

## v2.3.5 (Build 10)
- **Intelligent IDN & Punycode Security Engine**: Replaced blanket `xn--` threat blocking with `IdnSecurityEngine`, implementing safe IDNA decoding, Unicode NFC/NFKC normalization, script boundary analysis, and lookalike homoglyph skeleton matching against high-value brands (`google`, `apple`, `paypal`, `microsoft`, etc.). Legitimate single-script and permitted multi-script internationalized domains (such as Thai `เย็ดหีจ้า5.com` / `xn--5-7wf9a3c4b3bt8f0cya.com`, German `münchen.de`, Cyrillic `президент.рф`, Japanese `日本語.jp`) load seamlessly without spurious false-positive warnings.
- **Main-Frame vs Subresource Security Isolation**: Isolated subresource evaluation (`shouldInterceptRequest`) from main navigation. Malicious or deceptive external subresources (images, scripts, CSS, fonts) are blocked silently at the network layer and recorded without disrupting parent page rendering or displaying full-page warning interstitials.
- **Four-Tier Risk Classification & Transparent Warning UI**: Introduced `TRUSTED`, `UNUSUAL`, `SUSPICIOUS`, and `DANGEROUS` risk classification. Main-frame homograph alerts (`SUSPICIOUS`) display a transparent interstitial with decoded Unicode and Punycode domain breakdown alongside user review and one-time proceed options, while confirmed threats (`DANGEROUS`) and SSL errors enforce strict unbypassable blocking.
- **Privacy Dashboard & Security History**: Added active IDN engine status badges, dual-name transparency in Site Security dialogs, separated counters for blocked threats (navigations) vs blocked subresources, and an interactive Recent Security Interceptions log in the Security Dashboard.

## v2.3.4 (Build 9)
- **SitePermissionManager Security Hardening**: Enforced explicit WebView resource allowlisting (`VIDEO_CAPTURE` -> Camera, `AUDIO_CAPTURE` -> Microphone), rejected unknown/unsupported resources (MIDI, Protected Media ID, etc.) by default, evaluated mixed Camera + Microphone and mixed supported/unsupported requests independently per resource, wired genuine `ActivityResultContracts.RequestPermission` OS checks instead of auto-returning true, enforced strict origin/loopback parsing (blocking `http://localhost.*` spoofs), isolated Normal vs Private session permissions with cleanup on session/tab exit, and wired `onPermissionRequestCanceled` to dismiss stale prompts safely.
- **QR Scanner Lifecycle Safety**: Cleared unmounted `PreviewView` references before retry/re-entry, guaranteed `CameraX` unbind and `BarcodeScanner` close on async init failures and in-flight frame drain, and gated frame processing strictly on active `ON_RESUME` lifecycle state.
- **Navigation & Back Reliability**: Added Back navigation dismissal for Home Favorites edit mode, cleared transient Settings search state when exiting Settings, and removed duplicate `BackHandler` overlap in `WallpaperStudioScreen`.
- **Database Migration & Network Hardening**: Added idempotent `PRAGMA table_info` column guards and diagnostics logging to `NovaDatabase` migrations without destructive downgrade fallbacks, declared `ACCESS_COARSE_LOCATION` for geolocation prompts, and replaced broad `usesCleartextTraffic="true"` with an explicit `network_security_config.xml` restricting internal API/search/diagnostics endpoints to HTTPS and disabling cleartext redirects.

## v2.3.3 (Build 8)
- **QR Code Scanner Crash Fix**: Fixed `NullPointerException` in `BarcodeScanning.getClient()` under R8 shrinking by adding explicit `ComponentRegistrar` constructor keep rules and ML Kit vision/barcode keep rules in `proguard-rules.pro`. Rewrote `QrScannerScreen` for safe on-demand ML Kit initialization, proper `CameraX` `ImageAnalysis`/`ImageProxy` lifecycle cleanup, runtime camera permission recovery (including Open App Settings on permanent denial), and friendly non-crashing error fallback UI.
- **Global Navigation Backstack**: Introduced `NavigationHistoryManager` so system back gestures and toolbar back arrows consistently unwind exact navigation history across Browser, Tab Overview, Settings, nested Settings subpages, Security Dashboard, Downloads, Bookmarks, History, QR Scanner, Reading List, Notes & Clips, Diagnostics, and Wallpaper Studio, dismissing overlays first and exiting cleanly at root.
- **Settings UI/UX Redesign**: Organized Settings into 10 clear categories (`General`, `Appearance & Personalization`, `Homepage & Search`, `Privacy & Security`, `Ad Blocker & Tracking`, `Downloads`, `Site Permissions`, `Performance`, `Advanced Settings`, `About NOVA`) with grouped section cards, live category summaries, animated category transitions, and search-result highlighting.
- **Tab, Permission & Reader Enhancements**: Added "Close All Other Tabs" action within isolated Normal/Private sessions, filter chips for all 4 permission types (`Camera`, `Microphone`, `Location`, `Notifications`) in Security Dashboard and Site Permissions Settings, plus Reader Mode typography/theme options (`Serif`/`Sans`, `Theme`/`Sepia`/`Night`) and direct Copy/Share link actions.

## v2.3.2 (Build 7)
- **Critical Startup Crash Recovery**: Fixed a Room schema validation `IllegalStateException` in `NovaDatabase` where `MIGRATION_2_3` created `index_site_permissions_domain` without a matching `@Entity(indices = ...)` declaration on `SitePermissionEntity`. Added `Index("domain")` to `SitePermissionEntity` and upgraded `NovaDatabase` to v4 with `MIGRATION_3_4` to preserve all existing user data across fresh installs and upgrades from v1/v2/v3.
- **Startup Hardening**: Added DataStore `ReplaceFileCorruptionHandler` + `IOException` recovery in `SettingsRepository`, resilient initial settings loading in `NovaBrowserViewModel`, and null-safe display mode / notification launcher guards in `DisplayPerformanceManager` and `MainActivity`.

## v2.3.1 (Build 6)
- **APK Export & Changelog Consolidation**: Updated root `NOVA-Browser-latest.apk` export target, bumped build version to `2.3.1` (Build 6), and consolidated release notes into root `CHANGELOG.md`.

## v2.3.0 (Build 5)
- **Advanced Privacy & AdBlock**: Upgraded `AdBlockerEngine` with eTLD+1 first/third-party classification, essential domain allowlist, expanded filter signatures, and `PrivacyUrlCleaner` tracking query parameter stripping.
- **Advanced Media Experience**: Added `NovaFullscreenHost` with gesture brightness/volume controls and orientation lock, plus `NovaMediaLifecycleManager` background playback synchronization.
- **Website Permissions & Adaptive Memory**: Added `SitePermissionManager` with Room persistence (`NovaDatabase` v3), Security Dashboard permission controls, and `AdaptiveMemoryManager` dynamic tab suspension.

## v2.2.2 (Build 4)
- **APK Compression & Size Optimization**: Reduced final APK package size to under 30MB using targeted 64-bit ABI filtering (`arm64-v8a` and `x86_64`) and safe R8 dead-code shrinking (`-dontobfuscate -dontoptimize`) to strip thousands of unused vector icons from `material-icons-extended` while preserving all runtime reflection, Room entities, and WebView JavaScript bridges intact.

## v2.2.1 (Build 3)
- **Strict Normal & Private Tab Session Isolation**: Separated Normal and Private browsing into completely independent session states (`TabSessionCoordinator` & `WebViewPoolManager`) with isolated tab lists, active tab pointers, undo-close stacks, topic grouping, WebView pools, and session persistence.
- **Tab Closing & Overview Bug Fix**: Eliminated unexpected switching into Private tabs when closing Normal tabs, decoupled `TabOverviewScreen` segment state from active tab closures, and enforced clean Private session tear-down and auto-relock when closing final Private tabs.

## v2.2.0 (Build 2)
- **Download Engine & File Type Resolution**: Prevented APK and Android package downloads from being saved with spurious `.bin` extensions; added priority resolution across `Content-Disposition` (including RFC 5987 `filename*=`), URL paths/queries, HTTP MIME types, and magic-byte / ZIP container inspection across Applications (`.apk`, `.xapk`, `.apks`, `.aab`), Documents, Archives, Images, Audio, Video, and Web files.
- **Smart Web Media Playback Controls**: Suppressed unwanted floating media pills and background services on static pages or inert muted ambient `<video>` loops; enforced lifecycle resets on navigation/home/suspend/close and added manual dismissal (`X`) on the floating media pill.
- **Custom Wallpaper Image Import Fix**: Replaced unreliable multi-pass content URI reading with single-pass cached stream copying, software-backed `ImageDecoder` decoding (API 28+), and `BitmapFactory` + `ExifInterface` fallback for Photo Picker and SAF URIs.
- **Expanded Wallpaper Studio**: Expanded the built-in catalog to **18 curated categories** and **57 wallpaper designs** across light and dark adaptive palettes.
- **Toolbar & UI Cleanup**: Enlarged browser toolbar touch targets and tab badge sizing with responsive width adaptation, and removed redundant menu entries across Home, Browser overflow, Tab Overview, and Settings.
- **Version Management**: Unified versioning across `BuildConfig`, About settings, Settings search index, and NOVA Diagnostics.
