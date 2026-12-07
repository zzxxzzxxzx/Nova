package com.example.ui

import android.view.View
import com.example.browser.FullPageCaptureProgress
import com.example.browser.FullPageCaptureResult
import com.example.browser.OmniboxSuggestion
import com.example.browser.PageIntelligenceResult
import com.example.browser.PendingHighlightSelection
import com.example.browser.QuickTranslationState
import com.example.browser.SmartLinkPreviewState
import com.example.browser.TabSession

enum class NovaScreen {
    BROWSER,
    TAB_OVERVIEW,
    SETTINGS,
    BOOKMARKS,
    HISTORY,
    DOWNLOADS,
    SECURITY_DASHBOARD,
    QR_SCANNER,
    READING_LIST,
    NOTES_CLIPS,
    DIAGNOSTICS,
    WALLPAPER_STUDIO,
    AUTOMATION
}

enum class SettingsCategory(
    val title: String,
    val description: String
) {
    GENERAL(
        title = "General",
        description = "Startup session restore, link handling, and desktop site default"
    ),
    APPEARANCE(
        title = "Appearance & Personalization",
        description = "Theme, accent color, density, transparency, and Wallpaper Studio"
    ),
    HOMEPAGE_SEARCH(
        title = "Homepage & Search",
        description = "Search engine, suggestions, homepage URL, greeting, and favorites"
    ),
    PRIVACY_SECURITY(
        title = "Privacy & Security",
        description = "Safe Browsing, HTTPS, cookies, App Lock, Private Tab Lock, and cleanup"
    ),
    COOKIE_MANAGEMENT(
        title = "Cookie Management",
        description = "Global policies, third-party cookies, and per-site cookie controls"
    ),
    AD_BLOCKER(
        title = "Ad Blocker & Tracking",
        description = "EasyList ad blocking, EasyPrivacy trackers, and domain exceptions"
    ),
    DOWNLOADS(
        title = "Downloads",
        description = "Wi-Fi rules, download prompts, folder destination, and storage"
    ),
    SITE_PERMISSIONS(
        title = "Site Permissions",
        description = "Camera, microphone, location, and notification permissions per site"
    ),
    PERFORMANCE(
        title = "Performance",
        description = "Display refresh rate, tab suspension, and background media"
    ),
    ADVANCED(
        title = "Advanced Settings",
        description = "Address bar, edge gestures, text zoom, saved items, and diagnostics"
    ),
    ABOUT(
        title = "About NOVA",
        description = "Version details, diagnostics, privacy policy, and licenses"
    )
}

data class PendingDownloadRequest(
    val url: String,
    val userAgent: String?,
    val contentDisposition: String?,
    val mimeType: String?,
    val contentLength: Long
)

data class RecentlyClosedTab(
    val tab: TabSession,
    val index: Int,
    val closedAtMillis: Long = System.currentTimeMillis()
)

data class BrowserUiState(
    val currentScreen: NovaScreen = NovaScreen.BROWSER,
    val navigationDepth: Int = 1,
    val selectedSettingsCategory: SettingsCategory? = null,
    val settingsSearchQuery: String = "",
    val highlightedSettingKey: String? = null,
    val isAppLocked: Boolean = false,
    val isPrivateSessionUnlocked: Boolean = false,
    val isAuthenticatingPrivateTabs: Boolean = false,
    val isViewingPrivateTabOverview: Boolean = false,
    val isControlCenterVisible: Boolean = false,
    val isTabOverviewSheetVisible: Boolean = false,
    val isUpdateSheetVisible: Boolean = false,
    val isOmniboxCollapsed: Boolean = false,
    val isEditingFavorites: Boolean = false,
    val isOmniboxFocused: Boolean = false,
    val omniboxQuery: String = "",
    val suggestions: List<OmniboxSuggestion> = emptyList(),
    val isFindInPageVisible: Boolean = false,
    val isTranslateSheetVisible: Boolean = false,
    val isTabTimelineSheetVisible: Boolean = false,
    val isProfilesDialogVisible: Boolean = false,
    val isSearchShortcutsDialogVisible: Boolean = false,
    val isSiteDesktopRulesDialogVisible: Boolean = false,
    val isScheduledRefreshDialogVisible: Boolean = false,
    val pendingHighlightSelection: PendingHighlightSelection? = null,
    val isPageComparisonVisible: Boolean = false,
    val comparisonLeftUrl: String = "",
    val comparisonRightUrl: String = "",
    val screenshotCaptureProgress: FullPageCaptureProgress? = null,
    val screenshotPreview: FullPageCaptureResult? = null,
    val isClipboardSheetVisible: Boolean = false,
    val isImageSearchDialogVisible: Boolean = false,
    val imageSearchInitialUrl: String? = null,
    val linkPreviewState: SmartLinkPreviewState? = null,
    val quickTranslationState: QuickTranslationState? = null,
    val qrShareUrl: String? = null,
    val qrShareTitle: String? = null,
    val isIntelligenceSheetVisible: Boolean = false,
    val isLoadingIntelligence: Boolean = false,
    val pageIntelligence: PageIntelligenceResult = PageIntelligenceResult(),
    val isTtsSpeaking: Boolean = false,
    val isInPipMode: Boolean = false,
    val fullscreenCustomView: View? = null,
    val isTopicGroupingActive: Boolean = false,
    val isNormalTopicGroupingActive: Boolean = false,
    val isPrivateTopicGroupingActive: Boolean = false,
    val webCacheBytes: Long = 0L,
    val downloadStorageBytes: Long = 0L,
    val recentlyClosedTab: RecentlyClosedTab? = null,
    val normalRecentlyClosedTab: RecentlyClosedTab? = null,
    val privateRecentlyClosedTab: RecentlyClosedTab? = null,
    val pendingDownload: PendingDownloadRequest? = null,
    val pendingPermissionPrompt: com.example.security.PermissionPromptRequest? = null,
    val snackbarMessage: String? = null
)
