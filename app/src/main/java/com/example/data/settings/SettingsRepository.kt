package com.example.data.settings

import android.content.Context
import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.AccentPalette
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.novaSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "nova_browser_settings",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() }
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val ACTIVE_PROFILE_ID = stringPreferencesKey("active_profile_id")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val DYNAMIC_SITE_TINT_ENABLED = booleanPreferencesKey("dynamic_site_tint_enabled")
        val ACCENT_PALETTE = stringPreferencesKey("accent_palette")
        val CUSTOM_ACCENT_HEX = longPreferencesKey("custom_accent_hex")
        val UI_DENSITY = stringPreferencesKey("ui_density")
        val SMOOTH_ANIMATIONS = booleanPreferencesKey("smooth_animations")
        val DISPLAY_REFRESH_MODE = stringPreferencesKey("display_refresh_mode")
        val ADDRESS_BAR_POSITION = stringPreferencesKey("address_bar_position")
        val UI_3_BOTTOM_BAR_MIGRATED = booleanPreferencesKey("ui_3_bottom_bar_migrated")
        val TOOLBAR_LAYOUT_STYLE = stringPreferencesKey("toolbar_layout_style")
        val WALLPAPER_OPTION = stringPreferencesKey("wallpaper_option")
        val WALLPAPER_PRESET_ID = stringPreferencesKey("wallpaper_preset_id")
        val WALLPAPER_CUSTOM_PATH = stringPreferencesKey("wallpaper_custom_path")
        val WALLPAPER_SCALE = floatPreferencesKey("wallpaper_scale")
        val WALLPAPER_SCALE_MODE = stringPreferencesKey("wallpaper_scale_mode")
        val WALLPAPER_ALIGNMENT = stringPreferencesKey("wallpaper_alignment")
        val WALLPAPER_OFFSET_X = floatPreferencesKey("wallpaper_offset_x")
        val WALLPAPER_OFFSET_Y = floatPreferencesKey("wallpaper_offset_y")
        val WALLPAPER_BRIGHTNESS = floatPreferencesKey("wallpaper_brightness")
        val WALLPAPER_DIM_ALPHA = floatPreferencesKey("wallpaper_dim_alpha")
        val WALLPAPER_BLUR_DP = floatPreferencesKey("wallpaper_blur_dp")
        val WALLPAPER_OVERLAY_OPACITY = floatPreferencesKey("wallpaper_overlay_opacity")
        val UI_OPACITY_LIGHT = floatPreferencesKey("ui_opacity_light")
        val UI_OPACITY_DARK = floatPreferencesKey("ui_opacity_dark")
        val TAB_OVERVIEW_LAYOUT = stringPreferencesKey("tab_overview_layout")
        val TOOLBAR_ACTIONS = stringSetPreferencesKey("toolbar_actions")
        val TOOLBAR_ACTIONS_ORDERED = stringPreferencesKey("toolbar_actions_ordered")
        val SWIPE_NAVIGATION = booleanPreferencesKey("swipe_navigation")
        val TEXT_ZOOM_PERCENT = intPreferencesKey("text_zoom_percent")
        val FORCE_DARK_WEB = booleanPreferencesKey("force_dark_web")

        val SHOW_GREETING = booleanPreferencesKey("show_greeting")
        val SHOW_DATE_PROTECTION = booleanPreferencesKey("show_date_protection")
        val SHOW_QUICK_LINKS = booleanPreferencesKey("show_quick_links")
        val SHOW_FAVORITES = booleanPreferencesKey("show_favorites")
        val SHOW_FEATURE_DISCOVERY = booleanPreferencesKey("show_feature_discovery")
        val HAS_SEEN_OMNIBOX_GESTURE_HINT = booleanPreferencesKey("has_seen_omnibox_gesture_hint")
        val ENABLED_QUICK_LINKS = stringSetPreferencesKey("enabled_quick_links")

        val SEARCH_ENGINE = stringPreferencesKey("search_engine")
        val SEARCH_SHORTCUTS_JSON = stringPreferencesKey("search_shortcuts_json")
        val SEARCH_SUGGESTIONS = booleanPreferencesKey("search_suggestions")
        val HOMEPAGE_URL = stringPreferencesKey("homepage_url")
        val OPEN_LINKS_NEW_TABS = booleanPreferencesKey("open_links_new_tabs")
        val RESTORE_SESSION = booleanPreferencesKey("restore_session")
        val DESKTOP_MODE_DEFAULT = booleanPreferencesKey("desktop_mode_default")
        val BACKGROUND_MEDIA = booleanPreferencesKey("background_media")
        val AUTO_SUSPEND_TABS = booleanPreferencesKey("auto_suspend_tabs")

        val SAFE_BROWSING = booleanPreferencesKey("safe_browsing")
        val AD_BLOCKER = booleanPreferencesKey("ad_blocker")
        val TRACKER_PROTECTION = booleanPreferencesKey("tracker_protection")
        val CUSTOM_AD_BLOCK_LIST_URL = stringPreferencesKey("custom_ad_block_list_url")
        val ADBLOCK_FILTER_REFRESH_INTERVAL_DAYS = intPreferencesKey("adblock_filter_refresh_interval_days")
        val ADBLOCK_FILTER_LAST_ATTEMPT = longPreferencesKey("adblock_filter_last_attempt")
        val ADBLOCK_FILTER_LAST_SUCCESS = longPreferencesKey("adblock_filter_last_success")
        val HTTPS_ONLY_WARNING = booleanPreferencesKey("https_only_warning")
        val BLOCK_THIRD_PARTY_COOKIES = booleanPreferencesKey("block_third_party_cookies")
        val ANTI_FINGERPRINTING_ENABLED = booleanPreferencesKey("anti_fingerprinting_enabled")
        val INCOGNITO_BLOCK_SCREENSHOTS = booleanPreferencesKey("incognito_block_screenshots")
        val PRIVATE_TAB_LOCK_ENABLED = booleanPreferencesKey("private_tab_lock_enabled")
        val PRIVATE_LOCK_ON_BACKGROUND = booleanPreferencesKey("private_lock_on_background")
        val CLEAR_DATA_ON_EXIT = booleanPreferencesKey("clear_data_on_exit")
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val APP_LOCK_PIN_HASH = stringPreferencesKey("app_lock_pin_hash")

        val ASK_BEFORE_DOWNLOADING = booleanPreferencesKey("ask_before_downloading")
        val WIFI_ONLY_DOWNLOADS = booleanPreferencesKey("wifi_only_downloads")
        val DOWNLOAD_TREE_URI = stringPreferencesKey("download_tree_uri")
        val DOWNLOAD_FOLDER_LABEL = stringPreferencesKey("download_folder_label")

        val TOTAL_ADS_BLOCKED = longPreferencesKey("total_ads_blocked")
        val TOTAL_TRACKERS_BLOCKED = longPreferencesKey("total_trackers_blocked")
        val TOTAL_DANGEROUS_URLS = longPreferencesKey("total_dangerous_urls")
        val TOTAL_BLOCKED_SUBRESOURCES = longPreferencesKey("total_blocked_subresources")
        val LAST_SECURITY_CHECK = longPreferencesKey("last_security_check")
        val SAVED_SESSION_JSON = stringPreferencesKey("saved_session_json")
    }

    val settingsFlow: Flow<BrowserSettings> = context.novaSettingsDataStore.data
        .catch { exception ->
            if (exception is IOException || exception is CorruptionException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
        val legacyWallpaper = prefs[Keys.WALLPAPER_OPTION]?.let {
            runCatching { WallpaperOption.valueOf(it) }.getOrNull()
        } ?: WallpaperOption.AURORA

        val defaultPresetFromLegacy = when (legacyWallpaper) {
            WallpaperOption.AURORA -> "AURORA_LAVENDER"
            WallpaperOption.OCEAN -> "OCEAN_MIST"
            WallpaperOption.AMOLED -> "OBSIDIAN_NIGHT"
            WallpaperOption.PURE_GRADIENT -> "PURE_SKY_GRADIENT"
        }

        val resolvedToolbarOrder = resolveToolbarOrder(prefs)
        val resolvedToolbarSet = resolvedToolbarOrder.toSet()

        val resolvedRefreshMode = when (val raw = prefs[Keys.DISPLAY_REFRESH_MODE]) {
            "POWER_SAVING" -> DisplayRefreshMode.STANDARD_60
            "HIGH_REFRESH" -> DisplayRefreshMode.MAXIMUM
            null -> DisplayRefreshMode.SYSTEM_DEFAULT
            else -> runCatching { DisplayRefreshMode.valueOf(raw) }.getOrNull()
                ?: DisplayRefreshMode.SYSTEM_DEFAULT
        }

        val resolvedShortcuts = SearchShortcutRegistry.decodeShortcuts(prefs[Keys.SEARCH_SHORTCUTS_JSON])

        BrowserSettings(
            activeProfileId = prefs[Keys.ACTIVE_PROFILE_ID]?.takeIf { it.isNotBlank() } ?: "default",
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.LIGHT,
            dynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: false,
            dynamicSiteTintEnabled = prefs[Keys.DYNAMIC_SITE_TINT_ENABLED] ?: true,
            accentPalette = prefs[Keys.ACCENT_PALETTE]?.let {
                runCatching { AccentPalette.valueOf(it) }.getOrNull()
            } ?: AccentPalette.OCEAN_BLUE,
            customAccentHex = prefs[Keys.CUSTOM_ACCENT_HEX] ?: 0L,
            uiDensity = prefs[Keys.UI_DENSITY]?.let { runCatching { UiDensity.valueOf(it) }.getOrNull() }
                ?: UiDensity.COMFORTABLE,
            smoothAnimations = prefs[Keys.SMOOTH_ANIMATIONS] ?: true,
            displayRefreshMode = resolvedRefreshMode,
            addressBarPosition = prefs[Keys.ADDRESS_BAR_POSITION]?.let {
                runCatching { AddressBarPosition.valueOf(it) }.getOrNull()
            } ?: AddressBarPosition.BOTTOM,
            toolbarLayoutStyle = prefs[Keys.TOOLBAR_LAYOUT_STYLE]?.let {
                runCatching { ToolbarLayoutStyle.valueOf(it) }.getOrNull()
            } ?: ToolbarLayoutStyle.STANDARD,
            wallpaperOption = legacyWallpaper,
            wallpaperPresetId = prefs[Keys.WALLPAPER_PRESET_ID] ?: defaultPresetFromLegacy,
            wallpaperCustomPath = prefs[Keys.WALLPAPER_CUSTOM_PATH] ?: "",
            wallpaperScale = (prefs[Keys.WALLPAPER_SCALE] ?: 1.0f).coerceIn(1.0f, 2.5f),
            wallpaperScaleMode = prefs[Keys.WALLPAPER_SCALE_MODE]?.let {
                runCatching { WallpaperScaleMode.valueOf(it) }.getOrNull()
            } ?: WallpaperScaleMode.COVER,
            wallpaperAlignment = prefs[Keys.WALLPAPER_ALIGNMENT]?.let {
                runCatching { WallpaperAlignment.valueOf(it) }.getOrNull()
            } ?: WallpaperAlignment.CENTER,
            wallpaperOffsetX = (prefs[Keys.WALLPAPER_OFFSET_X] ?: 0.0f).coerceIn(-1.0f, 1.0f),
            wallpaperOffsetY = (prefs[Keys.WALLPAPER_OFFSET_Y] ?: 0.0f).coerceIn(-1.0f, 1.0f),
            wallpaperBrightness = (prefs[Keys.WALLPAPER_BRIGHTNESS] ?: 1.0f).coerceIn(0.45f, 1.4f),
            wallpaperDimAlpha = (prefs[Keys.WALLPAPER_DIM_ALPHA] ?: 0.14f).coerceIn(0.0f, 0.75f),
            wallpaperBlurDp = (prefs[Keys.WALLPAPER_BLUR_DP] ?: 0.0f).coerceIn(0.0f, 24.0f),
            wallpaperOverlayOpacity = (prefs[Keys.WALLPAPER_OVERLAY_OPACITY] ?: 0.18f).coerceIn(0.0f, 0.65f),
            uiOpacityLight = (prefs[Keys.UI_OPACITY_LIGHT] ?: TransparencyPreset.DEFAULT.lightAlpha).coerceIn(0.45f, 0.98f),
            uiOpacityDark = (prefs[Keys.UI_OPACITY_DARK] ?: TransparencyPreset.DEFAULT.darkAlpha).coerceIn(0.42f, 0.98f),
            tabOverviewLayout = prefs[Keys.TAB_OVERVIEW_LAYOUT]?.let {
                runCatching { TabOverviewLayout.valueOf(it) }.getOrNull()
            } ?: TabOverviewLayout.GRID,
            toolbarActionOrder = resolvedToolbarOrder,
            toolbarActions = resolvedToolbarSet,
            swipeNavigationEnabled = prefs[Keys.SWIPE_NAVIGATION] ?: true,
            textZoomPercent = (prefs[Keys.TEXT_ZOOM_PERCENT] ?: 100).coerceIn(75, 180),
            forceDarkWebContent = prefs[Keys.FORCE_DARK_WEB] ?: false,
            showGreeting = prefs[Keys.SHOW_GREETING] ?: true,
            showDateAndProtection = prefs[Keys.SHOW_DATE_PROTECTION] ?: true,
            showQuickLinks = prefs[Keys.SHOW_QUICK_LINKS] ?: true,
            showFavorites = prefs[Keys.SHOW_FAVORITES] ?: true,
            showFeatureDiscovery = prefs[Keys.SHOW_FEATURE_DISCOVERY] ?: true,
            hasSeenOmniboxGestureHint = prefs[Keys.HAS_SEEN_OMNIBOX_GESTURE_HINT] ?: false,
            enabledQuickLinks = prefs[Keys.ENABLED_QUICK_LINKS]?.mapNotNull {
                runCatching { QuickLinkItem.valueOf(it) }.getOrNull()
            }?.toSet() ?: QuickLinkItem.entries.toSet(),
            searchEngine = prefs[Keys.SEARCH_ENGINE]?.let {
                runCatching { SearchEngine.valueOf(it) }.getOrNull()
            } ?: SearchEngine.GOOGLE,
            searchShortcuts = resolvedShortcuts,
            searchSuggestions = prefs[Keys.SEARCH_SUGGESTIONS] ?: true,
            homepageUrl = prefs[Keys.HOMEPAGE_URL] ?: "nova://home",
            openLinksInNewTabs = prefs[Keys.OPEN_LINKS_NEW_TABS] ?: false,
            restorePreviousSession = prefs[Keys.RESTORE_SESSION] ?: true,
            desktopModeDefault = prefs[Keys.DESKTOP_MODE_DEFAULT] ?: false,
            backgroundMediaPlayback = prefs[Keys.BACKGROUND_MEDIA] ?: true,
            autoSuspendInactiveTabs = prefs[Keys.AUTO_SUSPEND_TABS] ?: true,
            safeBrowsingEnabled = prefs[Keys.SAFE_BROWSING] ?: true,
            adBlockerEnabled = prefs[Keys.AD_BLOCKER] ?: true,
            trackerProtectionEnabled = prefs[Keys.TRACKER_PROTECTION] ?: true,
            customAdBlockListUrl = prefs[Keys.CUSTOM_AD_BLOCK_LIST_URL] ?: "",
            adBlockFilterRefreshIntervalDays = (prefs[Keys.ADBLOCK_FILTER_REFRESH_INTERVAL_DAYS] ?: 7)
                .coerceIn(1, 30),
            adBlockFilterLastAttemptAt = prefs[Keys.ADBLOCK_FILTER_LAST_ATTEMPT] ?: 0L,
            adBlockFilterLastSuccessAt = prefs[Keys.ADBLOCK_FILTER_LAST_SUCCESS] ?: 0L,
            httpsOnlyWarning = prefs[Keys.HTTPS_ONLY_WARNING] ?: true,
            blockThirdPartyCookies = prefs[Keys.BLOCK_THIRD_PARTY_COOKIES] ?: true,
            antiFingerprintingEnabled = prefs[Keys.ANTI_FINGERPRINTING_ENABLED] ?: true,
            incognitoBlockScreenshots = prefs[Keys.INCOGNITO_BLOCK_SCREENSHOTS] ?: true,
            privateTabLockEnabled = prefs[Keys.PRIVATE_TAB_LOCK_ENABLED] ?: false,
            privateLockOnBackground = prefs[Keys.PRIVATE_LOCK_ON_BACKGROUND] ?: true,
            clearDataOnExit = prefs[Keys.CLEAR_DATA_ON_EXIT] ?: false,
            appLockEnabled = prefs[Keys.APP_LOCK_ENABLED] ?: false,
            appLockPinHash = prefs[Keys.APP_LOCK_PIN_HASH] ?: "",
            askBeforeDownloading = prefs[Keys.ASK_BEFORE_DOWNLOADING] ?: false,
            wifiOnlyDownloads = prefs[Keys.WIFI_ONLY_DOWNLOADS] ?: false,
            downloadTreeUri = prefs[Keys.DOWNLOAD_TREE_URI] ?: "",
            downloadFolderLabel = prefs[Keys.DOWNLOAD_FOLDER_LABEL] ?: "Downloads (Public)",
            totalAdsBlocked = prefs[Keys.TOTAL_ADS_BLOCKED] ?: 0L,
            totalTrackersBlocked = prefs[Keys.TOTAL_TRACKERS_BLOCKED] ?: 0L,
            totalDangerousUrlsBlocked = prefs[Keys.TOTAL_DANGEROUS_URLS] ?: 0L,
            totalBlockedSubresources = prefs[Keys.TOTAL_BLOCKED_SUBRESOURCES] ?: 0L,
            lastSecurityCheckTimestamp = prefs[Keys.LAST_SECURITY_CHECK] ?: 0L,
            savedSessionJson = prefs[Keys.SAVED_SESSION_JSON] ?: ""
        )
    }

    private fun resolveToolbarOrder(prefs: Preferences): List<ToolbarAction> {
        val orderedRaw = prefs[Keys.TOOLBAR_ACTIONS_ORDERED]
        if (!orderedRaw.isNullOrBlank()) {
            val parsed = orderedRaw.split(',')
                .mapNotNull { token -> runCatching { ToolbarAction.valueOf(token.trim()) }.getOrNull() }
                .distinct()
                .take(ToolbarConfigDefaults.MAX_QUICK_ACTIONS)
            if (parsed.isNotEmpty()) return parsed
        }
        val legacySet = prefs[Keys.TOOLBAR_ACTIONS]
            ?.mapNotNull { runCatching { ToolbarAction.valueOf(it) }.getOrNull() }
            ?.distinct()
            ?.take(ToolbarConfigDefaults.MAX_QUICK_ACTIONS)
            ?.takeIf { it.isNotEmpty() }
        return legacySet ?: ToolbarConfigDefaults.DEFAULT_ORDER
    }

    private fun writeToolbarOrder(prefs: MutablePreferences, order: List<ToolbarAction>) {
        val sanitized = order.distinct().take(ToolbarConfigDefaults.MAX_QUICK_ACTIONS)
            .ifEmpty { ToolbarConfigDefaults.DEFAULT_ORDER }
        prefs[Keys.TOOLBAR_ACTIONS_ORDERED] = sanitized.joinToString(",") { it.name }
        prefs[Keys.TOOLBAR_ACTIONS] = sanitized.map { it.name }.toSet()
    }

    suspend fun updateActiveProfileId(profileId: String) = edit {
        it[Keys.ACTIVE_PROFILE_ID] = profileId.trim().ifBlank { "default" }
    }

    suspend fun updateThemeMode(mode: ThemeMode) = edit { it[Keys.THEME_MODE] = mode.name }
    suspend fun updateDynamicColor(enabled: Boolean) = edit { it[Keys.DYNAMIC_COLOR] = enabled }
    suspend fun updateDynamicSiteTint(enabled: Boolean) = edit { it[Keys.DYNAMIC_SITE_TINT_ENABLED] = enabled }
    suspend fun updateAccentPalette(palette: AccentPalette) = edit {
        it[Keys.ACCENT_PALETTE] = palette.name
        it[Keys.CUSTOM_ACCENT_HEX] = 0L
    }
    suspend fun updateCustomAccentHex(hex: Long) = edit { it[Keys.CUSTOM_ACCENT_HEX] = hex }
    suspend fun resetAccentDefault() = edit {
        it[Keys.ACCENT_PALETTE] = AccentPalette.OCEAN_BLUE.name
        it[Keys.CUSTOM_ACCENT_HEX] = 0L
    }
    suspend fun updateUiDensity(density: UiDensity) = edit { it[Keys.UI_DENSITY] = density.name }
    suspend fun updateSmoothAnimations(enabled: Boolean) = edit { it[Keys.SMOOTH_ANIMATIONS] = enabled }
    suspend fun updateDisplayRefreshMode(mode: DisplayRefreshMode) = edit { it[Keys.DISPLAY_REFRESH_MODE] = mode.name }
    suspend fun updateAddressBarPosition(pos: AddressBarPosition) = edit {
        it[Keys.UI_3_BOTTOM_BAR_MIGRATED] = true
        it[Keys.ADDRESS_BAR_POSITION] = pos.name
    }
    suspend fun ensureUi3DefaultsApplied() = edit { prefs ->
        if (prefs[Keys.UI_3_BOTTOM_BAR_MIGRATED] != true) {
            prefs[Keys.UI_3_BOTTOM_BAR_MIGRATED] = true
            prefs[Keys.ADDRESS_BAR_POSITION] = AddressBarPosition.BOTTOM.name
        }
    }
    suspend fun updateToolbarLayoutStyle(style: ToolbarLayoutStyle) = edit { it[Keys.TOOLBAR_LAYOUT_STYLE] = style.name }

    suspend fun updateWallpaper(option: WallpaperOption) = edit {
        it[Keys.WALLPAPER_OPTION] = option.name
        it[Keys.WALLPAPER_PRESET_ID] = when (option) {
            WallpaperOption.AURORA -> "AURORA_LAVENDER"
            WallpaperOption.OCEAN -> "OCEAN_MIST"
            WallpaperOption.AMOLED -> "OBSIDIAN_NIGHT"
            WallpaperOption.PURE_GRADIENT -> "PURE_SKY_GRADIENT"
        }
    }

    suspend fun updateWallpaperPreset(presetId: String) = edit {
        it[Keys.WALLPAPER_PRESET_ID] = presetId
    }

    suspend fun updateWallpaperCustom(path: String) = edit {
        it[Keys.WALLPAPER_CUSTOM_PATH] = path
        it[Keys.WALLPAPER_PRESET_ID] = "CUSTOM_PHOTO"
        it[Keys.WALLPAPER_SCALE] = 1.0f
        it[Keys.WALLPAPER_OFFSET_X] = 0.0f
        it[Keys.WALLPAPER_OFFSET_Y] = 0.0f
    }

    suspend fun updateWallpaperAdjustments(
        scale: Float? = null,
        offsetX: Float? = null,
        offsetY: Float? = null,
        brightness: Float? = null,
        dimAlpha: Float? = null,
        blurDp: Float? = null,
        overlayOpacity: Float? = null,
        scaleMode: WallpaperScaleMode? = null,
        alignment: WallpaperAlignment? = null
    ) = edit { prefs ->
        scale?.let { prefs[Keys.WALLPAPER_SCALE] = it.coerceIn(1.0f, 2.5f) }
        offsetX?.let { prefs[Keys.WALLPAPER_OFFSET_X] = it.coerceIn(-1.0f, 1.0f) }
        offsetY?.let { prefs[Keys.WALLPAPER_OFFSET_Y] = it.coerceIn(-1.0f, 1.0f) }
        brightness?.let { prefs[Keys.WALLPAPER_BRIGHTNESS] = it.coerceIn(0.45f, 1.4f) }
        dimAlpha?.let { prefs[Keys.WALLPAPER_DIM_ALPHA] = it.coerceIn(0.0f, 0.75f) }
        blurDp?.let { prefs[Keys.WALLPAPER_BLUR_DP] = it.coerceIn(0.0f, 24.0f) }
        overlayOpacity?.let { prefs[Keys.WALLPAPER_OVERLAY_OPACITY] = it.coerceIn(0.0f, 0.65f) }
        scaleMode?.let { prefs[Keys.WALLPAPER_SCALE_MODE] = it.name }
        alignment?.let { prefs[Keys.WALLPAPER_ALIGNMENT] = it.name }
    }

    suspend fun applyWallpaperDraft(draft: BrowserSettings) = edit { prefs ->
        prefs[Keys.WALLPAPER_PRESET_ID] = draft.wallpaperPresetId
        prefs[Keys.WALLPAPER_CUSTOM_PATH] = draft.wallpaperCustomPath
        prefs[Keys.WALLPAPER_SCALE] = draft.wallpaperScale.coerceIn(1.0f, 2.5f)
        prefs[Keys.WALLPAPER_SCALE_MODE] = draft.wallpaperScaleMode.name
        prefs[Keys.WALLPAPER_ALIGNMENT] = draft.wallpaperAlignment.name
        prefs[Keys.WALLPAPER_OFFSET_X] = draft.wallpaperOffsetX.coerceIn(-1.0f, 1.0f)
        prefs[Keys.WALLPAPER_OFFSET_Y] = draft.wallpaperOffsetY.coerceIn(-1.0f, 1.0f)
        prefs[Keys.WALLPAPER_BRIGHTNESS] = draft.wallpaperBrightness.coerceIn(0.45f, 1.4f)
        prefs[Keys.WALLPAPER_DIM_ALPHA] = draft.wallpaperDimAlpha.coerceIn(0.0f, 0.75f)
        prefs[Keys.WALLPAPER_BLUR_DP] = draft.wallpaperBlurDp.coerceIn(0.0f, 24.0f)
        prefs[Keys.WALLPAPER_OVERLAY_OPACITY] = draft.wallpaperOverlayOpacity.coerceIn(0.0f, 0.65f)
    }

    suspend fun resetWallpaperDefaults() = edit { prefs ->
        prefs[Keys.WALLPAPER_OPTION] = WallpaperOption.AURORA.name
        prefs[Keys.WALLPAPER_PRESET_ID] = "AURORA_LAVENDER"
        prefs[Keys.WALLPAPER_SCALE] = 1.0f
        prefs[Keys.WALLPAPER_SCALE_MODE] = WallpaperScaleMode.COVER.name
        prefs[Keys.WALLPAPER_ALIGNMENT] = WallpaperAlignment.CENTER.name
        prefs[Keys.WALLPAPER_OFFSET_X] = 0.0f
        prefs[Keys.WALLPAPER_OFFSET_Y] = 0.0f
        prefs[Keys.WALLPAPER_BRIGHTNESS] = 1.0f
        prefs[Keys.WALLPAPER_DIM_ALPHA] = 0.14f
        prefs[Keys.WALLPAPER_BLUR_DP] = 0.0f
        prefs[Keys.WALLPAPER_OVERLAY_OPACITY] = 0.18f
    }

    suspend fun updateUiTransparency(lightAlpha: Float? = null, darkAlpha: Float? = null) = edit { prefs ->
        lightAlpha?.let { prefs[Keys.UI_OPACITY_LIGHT] = it.coerceIn(0.45f, 0.98f) }
        darkAlpha?.let { prefs[Keys.UI_OPACITY_DARK] = it.coerceIn(0.42f, 0.98f) }
    }

    suspend fun applyTransparencyPreset(preset: TransparencyPreset) = edit { prefs ->
        prefs[Keys.UI_OPACITY_LIGHT] = preset.lightAlpha
        prefs[Keys.UI_OPACITY_DARK] = preset.darkAlpha
    }

    suspend fun updateTabOverviewLayout(layout: TabOverviewLayout) = edit { it[Keys.TAB_OVERVIEW_LAYOUT] = layout.name }

    suspend fun toggleToolbarAction(action: ToolbarAction) {
        edit { prefs ->
            val current = resolveToolbarOrder(prefs).toMutableList()
            if (action in current) {
                if (current.size > ToolbarConfigDefaults.MIN_QUICK_ACTIONS) {
                    current.remove(action)
                }
            } else {
                if (current.size < ToolbarConfigDefaults.MAX_QUICK_ACTIONS) {
                    current.add(action)
                }
            }
            writeToolbarOrder(prefs, current)
        }
    }

    suspend fun moveToolbarAction(action: ToolbarAction, direction: Int) {
        edit { prefs ->
            val current = resolveToolbarOrder(prefs).toMutableList()
            val idx = current.indexOf(action)
            if (idx < 0) return@edit
            val targetIdx = (idx + direction).coerceIn(0, current.lastIndex)
            if (targetIdx != idx) {
                val item = current.removeAt(idx)
                current.add(targetIdx, item)
                writeToolbarOrder(prefs, current)
            }
        }
    }

    suspend fun resetToolbarDefaults() {
        edit { prefs ->
            writeToolbarOrder(prefs, ToolbarConfigDefaults.DEFAULT_ORDER)
            prefs[Keys.TOOLBAR_LAYOUT_STYLE] = ToolbarLayoutStyle.STANDARD.name
        }
    }

    suspend fun updateSwipeNavigation(enabled: Boolean) = edit { it[Keys.SWIPE_NAVIGATION] = enabled }
    suspend fun updateTextZoom(percent: Int) = edit { it[Keys.TEXT_ZOOM_PERCENT] = percent.coerceIn(75, 180) }
    suspend fun updateForceDarkWebContent(enabled: Boolean) = edit { it[Keys.FORCE_DARK_WEB] = enabled }

    suspend fun updateShowGreeting(show: Boolean) = edit { it[Keys.SHOW_GREETING] = show }
    suspend fun updateShowDateProtection(show: Boolean) = edit { it[Keys.SHOW_DATE_PROTECTION] = show }
    suspend fun updateShowQuickLinks(show: Boolean) = edit { it[Keys.SHOW_QUICK_LINKS] = show }
    suspend fun updateShowFavorites(show: Boolean) = edit { it[Keys.SHOW_FAVORITES] = show }
    suspend fun updateShowFeatureDiscovery(show: Boolean) = edit { it[Keys.SHOW_FEATURE_DISCOVERY] = show }
    suspend fun markOmniboxGestureHintSeen() = edit { it[Keys.HAS_SEEN_OMNIBOX_GESTURE_HINT] = true }
    suspend fun toggleQuickLink(item: QuickLinkItem) {
        edit { prefs ->
            val current = prefs[Keys.ENABLED_QUICK_LINKS]?.toMutableSet()
                ?: QuickLinkItem.entries.map { it.name }.toMutableSet()
            if (current.contains(item.name)) {
                if (current.size > 1) current.remove(item.name)
            } else {
                current.add(item.name)
            }
            prefs[Keys.ENABLED_QUICK_LINKS] = current
        }
    }

    suspend fun updateSearchEngine(engine: SearchEngine) = edit { it[Keys.SEARCH_ENGINE] = engine.name }
    suspend fun updateSearchShortcuts(shortcuts: List<SearchShortcut>) = edit {
        it[Keys.SEARCH_SHORTCUTS_JSON] = SearchShortcutRegistry.encodeShortcuts(shortcuts)
    }
    suspend fun resetSearchShortcuts() = edit {
        it[Keys.SEARCH_SHORTCUTS_JSON] = SearchShortcutRegistry.encodeShortcuts(SearchShortcutRegistry.DEFAULT_SHORTCUTS)
    }
    suspend fun updateSearchSuggestions(enabled: Boolean) = edit { it[Keys.SEARCH_SUGGESTIONS] = enabled }
    suspend fun updateHomepageUrl(url: String) = edit { it[Keys.HOMEPAGE_URL] = url.trim().ifBlank { "nova://home" } }
    suspend fun updateOpenLinksInNewTabs(enabled: Boolean) = edit { it[Keys.OPEN_LINKS_NEW_TABS] = enabled }
    suspend fun updateRestoreSession(enabled: Boolean) = edit { it[Keys.RESTORE_SESSION] = enabled }
    suspend fun updateDesktopModeDefault(enabled: Boolean) = edit { it[Keys.DESKTOP_MODE_DEFAULT] = enabled }
    suspend fun updateBackgroundMedia(enabled: Boolean) = edit { it[Keys.BACKGROUND_MEDIA] = enabled }
    suspend fun updateAutoSuspendTabs(enabled: Boolean) = edit { it[Keys.AUTO_SUSPEND_TABS] = enabled }

    suspend fun updateSafeBrowsing(enabled: Boolean) = edit { it[Keys.SAFE_BROWSING] = enabled }
    suspend fun updateAdBlocker(enabled: Boolean) = edit { it[Keys.AD_BLOCKER] = enabled }
    suspend fun updateTrackerProtection(enabled: Boolean) = edit { it[Keys.TRACKER_PROTECTION] = enabled }
    suspend fun updateCustomAdBlockListUrl(url: String) = edit {
        it[Keys.CUSTOM_AD_BLOCK_LIST_URL] = url.trim()
    }
    suspend fun updateAdBlockFilterRefreshIntervalDays(days: Int) = edit {
        it[Keys.ADBLOCK_FILTER_REFRESH_INTERVAL_DAYS] = days.coerceIn(1, 30)
    }
    suspend fun recordAdBlockFilterRefresh(attemptAt: Long, successAt: Long? = null) = edit {
        it[Keys.ADBLOCK_FILTER_LAST_ATTEMPT] = attemptAt
        if (successAt != null) it[Keys.ADBLOCK_FILTER_LAST_SUCCESS] = successAt
    }
    suspend fun updateHttpsOnlyWarning(enabled: Boolean) = edit { it[Keys.HTTPS_ONLY_WARNING] = enabled }
    suspend fun updateBlockThirdPartyCookies(enabled: Boolean) = edit { it[Keys.BLOCK_THIRD_PARTY_COOKIES] = enabled }
    suspend fun updateAntiFingerprinting(enabled: Boolean) = edit { it[Keys.ANTI_FINGERPRINTING_ENABLED] = enabled }
    suspend fun updateIncognitoBlockScreenshots(enabled: Boolean) = edit { it[Keys.INCOGNITO_BLOCK_SCREENSHOTS] = enabled }
    suspend fun updatePrivateTabLockEnabled(enabled: Boolean) = edit { it[Keys.PRIVATE_TAB_LOCK_ENABLED] = enabled }
    suspend fun updatePrivateLockOnBackground(enabled: Boolean) = edit { it[Keys.PRIVATE_LOCK_ON_BACKGROUND] = enabled }
    suspend fun updateClearDataOnExit(enabled: Boolean) = edit { it[Keys.CLEAR_DATA_ON_EXIT] = enabled }
    suspend fun updateAppLock(enabled: Boolean, pinHash: String? = null) {
        edit {
            it[Keys.APP_LOCK_ENABLED] = enabled
            if (pinHash != null) it[Keys.APP_LOCK_PIN_HASH] = pinHash
        }
    }

    suspend fun updateAskBeforeDownloading(ask: Boolean) = edit { it[Keys.ASK_BEFORE_DOWNLOADING] = ask }
    suspend fun updateWifiOnlyDownloads(wifiOnly: Boolean) = edit { it[Keys.WIFI_ONLY_DOWNLOADS] = wifiOnly }
    suspend fun updateDownloadLocation(treeUri: String, folderLabel: String) = edit {
        it[Keys.DOWNLOAD_TREE_URI] = treeUri
        it[Keys.DOWNLOAD_FOLDER_LABEL] = folderLabel.ifBlank { "Downloads (Public)" }
    }

    suspend fun recordSecurityStatsBatch(
        adsDelta: Long = 0L,
        trackersDelta: Long = 0L,
        subresourcesDelta: Long = 0L,
        lastSecurityCheckTimestamp: Long? = null
    ) {
        if (adsDelta <= 0L && trackersDelta <= 0L && subresourcesDelta <= 0L && lastSecurityCheckTimestamp == null) {
            return
        }
        edit { prefs ->
            if (adsDelta > 0L) {
                prefs[Keys.TOTAL_ADS_BLOCKED] = (prefs[Keys.TOTAL_ADS_BLOCKED] ?: 0L) + adsDelta
            }
            if (trackersDelta > 0L) {
                prefs[Keys.TOTAL_TRACKERS_BLOCKED] = (prefs[Keys.TOTAL_TRACKERS_BLOCKED] ?: 0L) + trackersDelta
            }
            if (subresourcesDelta > 0L) {
                prefs[Keys.TOTAL_BLOCKED_SUBRESOURCES] = (prefs[Keys.TOTAL_BLOCKED_SUBRESOURCES] ?: 0L) + subresourcesDelta
            }
            if (lastSecurityCheckTimestamp != null) {
                prefs[Keys.LAST_SECURITY_CHECK] = lastSecurityCheckTimestamp
            }
        }
    }

    suspend fun incrementAdsBlocked(delta: Long = 1L) {
        edit { it[Keys.TOTAL_ADS_BLOCKED] = (it[Keys.TOTAL_ADS_BLOCKED] ?: 0L) + delta }
    }

    suspend fun incrementTrackersBlocked(delta: Long = 1L) {
        edit { it[Keys.TOTAL_TRACKERS_BLOCKED] = (it[Keys.TOTAL_TRACKERS_BLOCKED] ?: 0L) + delta }
    }

    suspend fun incrementDangerousUrlsBlocked() {
        edit { it[Keys.TOTAL_DANGEROUS_URLS] = (it[Keys.TOTAL_DANGEROUS_URLS] ?: 0L) + 1L }
    }

    suspend fun incrementBlockedSubresources(delta: Long = 1L) {
        edit { it[Keys.TOTAL_BLOCKED_SUBRESOURCES] = (it[Keys.TOTAL_BLOCKED_SUBRESOURCES] ?: 0L) + delta }
    }

    suspend fun updateLastSecurityCheck(timestamp: Long) {
        edit { it[Keys.LAST_SECURITY_CHECK] = timestamp }
    }

    suspend fun saveSessionJson(json: String) {
        edit { it[Keys.SAVED_SESSION_JSON] = json }
    }

    private suspend fun edit(block: (MutablePreferences) -> Unit) {
        context.novaSettingsDataStore.edit(block)
    }
}
