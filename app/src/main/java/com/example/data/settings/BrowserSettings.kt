package com.example.data.settings

import com.example.ui.theme.AccentPalette

enum class ThemeMode(val label: String) {
    LIGHT("Light Glass"),
    DARK_AMOLED("Dark AMOLED"),
    SYSTEM("System Default")
}

enum class UiDensity(val label: String) {
    COMFORTABLE("Comfortable"),
    COMPACT("Compact")
}

enum class AddressBarPosition(val label: String) {
    TOP("Top"),
    BOTTOM("Bottom (One-Handed)")
}

enum class WallpaperOption(val label: String) {
    AURORA("Aurora Lavender"),
    OCEAN("Ocean Mist"),
    AMOLED("Obsidian Night"),
    PURE_GRADIENT("Pure Sky Gradient")
}

enum class WallpaperScaleMode(val label: String) {
    COVER("Fill Screen"),
    FIT("Fit Image")
}

enum class WallpaperAlignment(val label: String) {
    TOP("Top"),
    CENTER("Center"),
    BOTTOM("Bottom")
}

enum class TransparencyPreset(
    val label: String,
    val lightAlpha: Float,
    val darkAlpha: Float
) {
    DEFAULT("Default", 0.84f, 0.82f),
    BALANCED("Balanced", 0.68f, 0.66f),
    TRANSPARENT("Transparent", 0.50f, 0.48f)
}

enum class DisplayRefreshMode(
    val label: String,
    val description: String,
    val targetHz: Int
) {
    SYSTEM_DEFAULT("System Default", "Follow Android system refresh rate", 0),
    STANDARD_60("Standard (60Hz)", "Steady 60 Hz refresh rate for battery savings", 60),
    HIGH_90("High (90Hz)", "Smooth 90 Hz refresh rate when supported by panel", 90),
    ULTRA_120("Ultra (120Hz)", "Ultra-smooth 120 Hz scrolling when supported by panel", 120),
    MAXIMUM("Maximum Available", "Use the highest refresh rate supported by your display", Int.MAX_VALUE)
}

enum class TabOverviewLayout(val label: String) {
    GRID("Visual Grid"),
    COMPACT_LIST("Compact List")
}

enum class ToolbarAction(val label: String) {
    RELOAD("Reload / Stop"),
    READER_MODE("Reader Mode"),
    VOICE_CONTROL("Voice Control"),
    BOOKMARK("Bookmark"),
    SHARE("Share")
}

enum class SearchEngine(
    val label: String,
    val searchUrlTemplate: String,
    val homeUrl: String,
    val shortBadge: String
) {
    GOOGLE(
        label = "Google",
        searchUrlTemplate = "https://www.google.com/search?q=%s",
        homeUrl = "https://www.google.com",
        shortBadge = "G"
    ),
    DUCKDUCKGO(
        label = "DuckDuckGo",
        searchUrlTemplate = "https://duckduckgo.com/?q=%s",
        homeUrl = "https://duckduckgo.com",
        shortBadge = "D"
    ),
    BING(
        label = "Bing",
        searchUrlTemplate = "https://www.bing.com/search?q=%s",
        homeUrl = "https://www.bing.com",
        shortBadge = "B"
    ),
    BRAVE(
        label = "Brave Search",
        searchUrlTemplate = "https://search.brave.com/search?q=%s",
        homeUrl = "https://search.brave.com",
        shortBadge = "Br"
    ),
    STARTPAGE(
        label = "Startpage",
        searchUrlTemplate = "https://www.startpage.com/sp/search?query=%s",
        homeUrl = "https://www.startpage.com",
        shortBadge = "S"
    )
}

enum class QuickLinkItem(val label: String) {
    BOOKMARKS("Bookmarks"),
    HISTORY("History"),
    ADBLOCK("AdBlock"),
    SETTINGS("Settings")
}

data class BrowserSettings(
    // Appearance & Personalization
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val dynamicColor: Boolean = false,
    val accentPalette: AccentPalette = AccentPalette.OCEAN_BLUE,
    val customAccentHex: Long = 0L, // 0L = use accentPalette
    val uiDensity: UiDensity = UiDensity.COMFORTABLE,
    val smoothAnimations: Boolean = true,
    val displayRefreshMode: DisplayRefreshMode = DisplayRefreshMode.SYSTEM_DEFAULT,
    val addressBarPosition: AddressBarPosition = AddressBarPosition.TOP,
    val wallpaperOption: WallpaperOption = WallpaperOption.AURORA,
    val wallpaperPresetId: String = "AURORA_LAVENDER",
    val wallpaperCustomPath: String = "",
    val wallpaperScale: Float = 1.0f,
    val wallpaperScaleMode: WallpaperScaleMode = WallpaperScaleMode.COVER,
    val wallpaperAlignment: WallpaperAlignment = WallpaperAlignment.CENTER,
    val wallpaperOffsetX: Float = 0.0f,
    val wallpaperOffsetY: Float = 0.0f,
    val wallpaperBrightness: Float = 1.0f,
    val wallpaperDimAlpha: Float = 0.14f,
    val wallpaperBlurDp: Float = 0.0f,
    val wallpaperOverlayOpacity: Float = 0.18f,
    val uiOpacityLight: Float = TransparencyPreset.DEFAULT.lightAlpha,
    val uiOpacityDark: Float = TransparencyPreset.DEFAULT.darkAlpha,
    val tabOverviewLayout: TabOverviewLayout = TabOverviewLayout.GRID,
    val toolbarActions: Set<ToolbarAction> = setOf(
        ToolbarAction.RELOAD,
        ToolbarAction.BOOKMARK
    ),
    val swipeNavigationEnabled: Boolean = true,
    val textZoomPercent: Int = 100,
    val forceDarkWebContent: Boolean = false,
    // Homepage
    val showGreeting: Boolean = true,
    val showDateAndProtection: Boolean = true,
    val showQuickLinks: Boolean = true,
    val showFavorites: Boolean = true,
    val enabledQuickLinks: Set<QuickLinkItem> = QuickLinkItem.entries.toSet(),
    // Browser & Performance
    val searchEngine: SearchEngine = SearchEngine.GOOGLE,
    val searchSuggestions: Boolean = true,
    val homepageUrl: String = "nova://home",
    val openLinksInNewTabs: Boolean = false,
    val restorePreviousSession: Boolean = true,
    val desktopModeDefault: Boolean = false,
    val backgroundMediaPlayback: Boolean = true,
    val autoSuspendInactiveTabs: Boolean = true,
    // Privacy & Security
    val safeBrowsingEnabled: Boolean = true,
    val adBlockerEnabled: Boolean = true,
    val trackerProtectionEnabled: Boolean = true,
    val httpsOnlyWarning: Boolean = true,
    val blockThirdPartyCookies: Boolean = true,
    val incognitoBlockScreenshots: Boolean = true,
    val privateTabLockEnabled: Boolean = false,
    val privateLockOnBackground: Boolean = true,
    val clearDataOnExit: Boolean = false,
    val appLockEnabled: Boolean = false,
    val appLockPinHash: String = "",
    // Downloads
    val askBeforeDownloading: Boolean = false,
    val wifiOnlyDownloads: Boolean = false,
    val downloadTreeUri: String = "",
    val downloadFolderLabel: String = "Downloads (Public)",
    // Lifetime real counters
    val totalAdsBlocked: Long = 0L,
    val totalTrackersBlocked: Long = 0L,
    val totalDangerousUrlsBlocked: Long = 0L,
    val totalBlockedSubresources: Long = 0L,
    val lastSecurityCheckTimestamp: Long = 0L,
    // Session restore JSON
    val savedSessionJson: String = ""
)
