package com.example.data.settings

import com.example.ui.theme.AccentPalette
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types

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

enum class ToolbarLayoutStyle(
    val label: String,
    val description: String,
    val maxQuickActions: Int
) {
    STANDARD("Standard", "Address pill with up to 3 quick actions", 3),
    COMPACT("Compact Focus", "Wider URL pill with up to 2 quick actions", 2),
    SPLIT_BAR("Split Action Bar", "Clean URL bar with dedicated quick-action bar below", 3)
}

enum class ToolbarAction(val label: String) {
    RELOAD("Reload / Stop"),
    READER_MODE("Reader Mode"),
    VOICE_CONTROL("Voice Control"),
    BOOKMARK("Bookmark"),
    SHARE("Share"),
    TAB_HISTORY("Tab Timeline"),
    DESKTOP_MODE("Desktop Site"),
    FIND_IN_PAGE("Find in Page"),
    TRANSLATE("Translate"),
    NEW_TAB("New Tab"),
    DOWNLOADS("Downloads")
}

@JsonClass(generateAdapter = true)
data class SearchShortcut(
    val id: String,
    val keyword: String,
    val label: String,
    val urlTemplate: String,
    val isBuiltIn: Boolean = false,
    val isEnabled: Boolean = true
)

data class SearchShortcutValidationResult(
    val isValid: Boolean,
    val errorMessage: String? = null,
    val normalizedKeyword: String = ""
)

object SearchShortcutRegistry {
    val DEFAULT_SHORTCUTS: List<SearchShortcut> = listOf(
        SearchShortcut(
            id = "builtin_yt",
            keyword = "yt",
            label = "YouTube",
            urlTemplate = "https://www.youtube.com/results?search_query=%s",
            isBuiltIn = true,
            isEnabled = true
        ),
        SearchShortcut(
            id = "builtin_wiki",
            keyword = "wiki",
            label = "Wikipedia",
            urlTemplate = "https://en.wikipedia.org/wiki/Special:Search?search=%s",
            isBuiltIn = true,
            isEnabled = true
        ),
        SearchShortcut(
            id = "builtin_gh",
            keyword = "gh",
            label = "GitHub",
            urlTemplate = "https://github.com/search?q=%s",
            isBuiltIn = true,
            isEnabled = true
        ),
        SearchShortcut(
            id = "builtin_ddg",
            keyword = "ddg",
            label = "DuckDuckGo",
            urlTemplate = "https://duckduckgo.com/?q=%s",
            isBuiltIn = true,
            isEnabled = true
        ),
        SearchShortcut(
            id = "builtin_g",
            keyword = "g",
            label = "Google",
            urlTemplate = "https://www.google.com/search?q=%s",
            isBuiltIn = true,
            isEnabled = true
        ),
        SearchShortcut(
            id = "builtin_r",
            keyword = "r",
            label = "Reddit",
            urlTemplate = "https://www.reddit.com/search/?q=%s",
            isBuiltIn = true,
            isEnabled = true
        )
    )

    private val RESERVED_KEYWORDS = setOf(
        "http", "https", "about", "data", "file", "content", "javascript", "nova", "mailto", "tel"
    )
    private val KEYWORD_REGEX = Regex("^[a-z0-9][a-z0-9_-]{0,15}$")

    private val moshi: Moshi by lazy { Moshi.Builder().build() }
    private val listAdapter by lazy {
        val type = Types.newParameterizedType(List::class.java, SearchShortcut::class.java)
        moshi.adapter<List<SearchShortcut>>(type)
    }

    fun normalizeKeyword(raw: String): String =
        raw.trim().trimEnd(':').lowercase()

    fun validateShortcut(
        rawKeyword: String,
        rawLabel: String,
        rawUrlTemplate: String,
        existingShortcuts: List<SearchShortcut>,
        editingId: String? = null
    ): SearchShortcutValidationResult {
        val keyword = normalizeKeyword(rawKeyword)
        if (keyword.isEmpty()) {
            return SearchShortcutValidationResult(false, "Enter a keyword (e.g. yt or docs).")
        }
        if (!KEYWORD_REGEX.matches(keyword)) {
            return SearchShortcutValidationResult(
                false,
                "Keyword must be 1–16 letters, digits, '-' or '_'."
            )
        }
        if (keyword in RESERVED_KEYWORDS) {
            return SearchShortcutValidationResult(
                false,
                "'$keyword' is reserved for URL schemes."
            )
        }
        val duplicate = existingShortcuts.any {
            it.id != editingId && it.keyword.equals(keyword, ignoreCase = true)
        }
        if (duplicate) {
            return SearchShortcutValidationResult(
                false,
                "Shortcut '$keyword:' is already in use."
            )
        }
        if (rawLabel.trim().isEmpty()) {
            return SearchShortcutValidationResult(false, "Enter an engine name.")
        }
        val template = rawUrlTemplate.trim()
        val lowerTemplate = template.lowercase()
        if (!lowerTemplate.startsWith("https://") && !lowerTemplate.startsWith("http://")) {
            return SearchShortcutValidationResult(
                false,
                "Template URL must start with https:// or http://."
            )
        }
        if (!template.contains("%s")) {
            return SearchShortcutValidationResult(
                false,
                "Template URL must include %s where the search query goes."
            )
        }
        return SearchShortcutValidationResult(
            isValid = true,
            normalizedKeyword = keyword
        )
    }

    fun encodeShortcuts(shortcuts: List<SearchShortcut>): String =
        runCatching { listAdapter.toJson(shortcuts) }.getOrDefault("")

    fun decodeShortcuts(rawJson: String?): List<SearchShortcut> {
        val trimmed = rawJson?.trim().orEmpty()
        if (trimmed.isBlank()) return DEFAULT_SHORTCUTS
        val parsed = runCatching { listAdapter.fromJson(trimmed) }.getOrNull()
        if (parsed.isNullOrEmpty()) return DEFAULT_SHORTCUTS
        return parsed
            .filter { it.keyword.isNotBlank() && it.urlTemplate.contains("%s") }
            .distinctBy { normalizeKeyword(it.keyword) }
            .ifEmpty { DEFAULT_SHORTCUTS }
    }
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

object ToolbarConfigDefaults {
    val DEFAULT_ORDER: List<ToolbarAction> = listOf(
        ToolbarAction.RELOAD,
        ToolbarAction.BOOKMARK
    )
    const val MAX_QUICK_ACTIONS = 3
    const val MIN_QUICK_ACTIONS = 1
}

data class BrowserSettings(
    // Profile
    val activeProfileId: String = "default",
    // Appearance & Personalization
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val dynamicColor: Boolean = false,
    val dynamicSiteTintEnabled: Boolean = true,
    val accentPalette: AccentPalette = AccentPalette.OCEAN_BLUE,
    val customAccentHex: Long = 0L, // 0L = use accentPalette
    val uiDensity: UiDensity = UiDensity.COMFORTABLE,
    val smoothAnimations: Boolean = true,
    val displayRefreshMode: DisplayRefreshMode = DisplayRefreshMode.SYSTEM_DEFAULT,
    val addressBarPosition: AddressBarPosition = AddressBarPosition.BOTTOM,
    val toolbarLayoutStyle: ToolbarLayoutStyle = ToolbarLayoutStyle.STANDARD,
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
    val toolbarActionOrder: List<ToolbarAction> = ToolbarConfigDefaults.DEFAULT_ORDER,
    val toolbarActions: Set<ToolbarAction> = ToolbarConfigDefaults.DEFAULT_ORDER.toSet(),
    val swipeNavigationEnabled: Boolean = true,
    val textZoomPercent: Int = 100,
    val forceDarkWebContent: Boolean = false,
    // Homepage
    val showGreeting: Boolean = true,
    val showDateAndProtection: Boolean = true,
    val showQuickLinks: Boolean = true,
    val showFavorites: Boolean = true,
    val showFeatureDiscovery: Boolean = true,
    val hasSeenOmniboxGestureHint: Boolean = false,
    val enabledQuickLinks: Set<QuickLinkItem> = QuickLinkItem.entries.toSet(),
    // Browser & Performance
    val searchEngine: SearchEngine = SearchEngine.GOOGLE,
    val searchShortcuts: List<SearchShortcut> = SearchShortcutRegistry.DEFAULT_SHORTCUTS,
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
    val customAdBlockListUrl: String = "",
    val adBlockFilterRefreshIntervalDays: Int = 7,
    val adBlockFilterLastAttemptAt: Long = 0L,
    val adBlockFilterLastSuccessAt: Long = 0L,
    val httpsOnlyWarning: Boolean = true,
    val blockThirdPartyCookies: Boolean = true,
    val antiFingerprintingEnabled: Boolean = true,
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
