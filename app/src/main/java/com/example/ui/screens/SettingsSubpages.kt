package com.example.ui.screens

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Colorize
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.data.db.PermissionPolicy
import com.example.data.db.SitePermissionType
import com.example.data.settings.BrowserSettings
import com.example.data.settings.DisplayRefreshMode
import com.example.data.settings.QuickLinkItem
import com.example.data.settings.SurfaceTransparencyDefaults
import com.example.data.settings.TabOverviewLayout
import com.example.data.settings.ThemeMode
import com.example.data.settings.UiDensity
import com.example.performance.DisplayPerformanceManager
import com.example.ui.NovaBrowserViewModel
import com.example.ui.SettingsCategory
import com.example.ui.components.NovaCard
import com.example.ui.components.NovaSegmentedControl
import com.example.ui.components.NovaSwitch
import com.example.ui.components.NovaSwitchRow
import com.example.ui.components.NovaTextField
import com.example.update.UpdateState
import com.example.ui.theme.AccentPalette
import com.example.ui.theme.LocalNovaGlass
import com.example.ui.theme.NovaSpacing
import com.example.ui.theme.blendAccentContainer
import com.example.ui.theme.contrastOn
import com.example.ui.theme.resolveAdaptiveAccent
import com.example.ui.wallpaper.WallpaperCatalog
import com.example.ui.wallpaper.WallpaperCategory
import java.text.DateFormat
import java.util.Date
import kotlin.math.abs
import kotlin.math.roundToInt

data class SettingsSearchEntry(
    val key: String,
    val title: String,
    val subtitle: String,
    val keywords: String,
    val category: SettingsCategory
)

val SETTINGS_SEARCH_INDEX: List<SettingsSearchEntry> = listOf(
    // General
    SettingsSearchEntry("profiles", "Browser Profiles", "Manage independent browsing profiles, cookies & sessions", "profiles account work personal switch", SettingsCategory.GENERAL),
    SettingsSearchEntry("restore_session", "Restore Previous Session", "Reopen normal tabs after restarting NOVA", "startup tabs restore session", SettingsCategory.GENERAL),
    SettingsSearchEntry("open_new_tabs", "Open Links in New Tabs", "Automatically open clicked links in new tabs", "links tabs behavior", SettingsCategory.GENERAL),
    SettingsSearchEntry("desktop_mode", "Desktop Mode by Default", "Request desktop site layout on new tabs", "desktop user agent viewport", SettingsCategory.GENERAL),
    SettingsSearchEntry("site_desktop_rules", "Per-Site Desktop Rules", "Configure Always Desktop or Always Mobile per domain", "desktop mobile site domain rules", SettingsCategory.GENERAL),
    // Appearance & Personalization
    SettingsSearchEntry("theme", "Theme", "Light Minimal, Dark AMOLED, or System Default", "dark mode light amoled theme contrast", SettingsCategory.APPEARANCE),
    SettingsSearchEntry("dynamic_color", "Dynamic Color", "Adapt accent palette to device wallpaper", "material you android 12 wallpaper color", SettingsCategory.APPEARANCE),
    SettingsSearchEntry("dynamic_site_tint", "Dynamic Site-Tinted Chrome", "Tint address pill and system bars 8-12% from active website color", "site tint chrome dynamic theme color favicon", SettingsCategory.APPEARANCE),
    SettingsSearchEntry("accent", "Accent Color & Custom HEX", "21 curated presets or custom HSV/HEX color picker", "color blue cyan purple lavender violet indigo pink rose coral red orange amber yellow lime green emerald mint teal graphite hex custom", SettingsCategory.APPEARANCE),
    SettingsSearchEntry("density", "UI Density", "Comfortable or Compact interface spacing", "layout compact comfortable", SettingsCategory.APPEARANCE),
    SettingsSearchEntry("ui_transparency", "UI Surface Transparency", "Adjust floating capsule and sheet opacity (35%–100%)", "opacity transparency glass alpha slider surfaces", SettingsCategory.APPEARANCE),
    SettingsSearchEntry("force_dark", "Darken Web Content", "Algorithmic darkening for bright websites", "dark web pages invert", SettingsCategory.APPEARANCE),
    SettingsSearchEntry("wallpaper_studio", "Homepage Wallpaper & Studio", "57 wallpapers across 18 categories, custom photo import, framing & blur", "wallpaper photo studio custom blur dim transparency background nature ocean mountains futuristic space texture monochrome japanese urban", SettingsCategory.APPEARANCE),
    // Homepage & Search
    SettingsSearchEntry("search_engine", "Default Search Engine", "Google, DuckDuckGo, Bing, Brave, or Startpage", "search google bing duckduckgo", SettingsCategory.HOMEPAGE_SEARCH),
    SettingsSearchEntry("search_shortcuts", "Search Engine Shortcuts", "Keyword prefixes like yt:, wiki:, gh: and custom engines", "search shortcuts bang keyword youtube wikipedia github", SettingsCategory.HOMEPAGE_SEARCH),
    SettingsSearchEntry("search_suggestions", "Search Suggestions", "Show live search and history autocomplete", "autocomplete omnibox suggestions", SettingsCategory.HOMEPAGE_SEARCH),
    SettingsSearchEntry("homepage_url", "Homepage URL", "Use nova://home or a custom website URL", "start page home url", SettingsCategory.HOMEPAGE_SEARCH),
    SettingsSearchEntry("home_greeting", "Header Greeting", "Show time-of-day greeting on homepage", "homepage greeting", SettingsCategory.HOMEPAGE_SEARCH),
    SettingsSearchEntry("home_date", "Date & Protection Status", "Show date and active shield summary on homepage", "homepage date shield status", SettingsCategory.HOMEPAGE_SEARCH),
    SettingsSearchEntry("home_quick_links", "Homepage Quick Links", "Toggle and pick quick tiles on homepage", "bookmarks history adblock settings shortcuts", SettingsCategory.HOMEPAGE_SEARCH),
    SettingsSearchEntry("home_favorites", "Favorites Grid & Customize", "Show or edit homepage speed-dial shortcuts", "favorites customize shortcuts", SettingsCategory.HOMEPAGE_SEARCH),
    SettingsSearchEntry("home_feature_discovery", "Feature Discovery", "Show the homepage guide to profiles, privacy controls, and private browsing", "onboarding discover privacy incognito", SettingsCategory.HOMEPAGE_SEARCH),
    // Privacy & Security
    SettingsSearchEntry("safe_browsing", "Safe Browsing", "Check URLs for phishing and malware threats", "phishing malware security", SettingsCategory.PRIVACY_SECURITY),
    SettingsSearchEntry("https_warning", "HTTPS Protection Warning", "Warn before visiting unencrypted HTTP sites", "ssl tls https http", SettingsCategory.PRIVACY_SECURITY),
    SettingsSearchEntry("third_party_cookies", "Block Third-Party Cookies", "Prevent cross-site cookie tracking", "cookies privacy tracking", SettingsCategory.PRIVACY_SECURITY),
    SettingsSearchEntry("anti_fingerprinting", "Anti-Fingerprinting Protection", "Reduce User-Agent entropy and form persistence safely", "fingerprint anti-fingerprinting user agent privacy tracking", SettingsCategory.PRIVACY_SECURITY),
    SettingsSearchEntry("cookie_management", "Smart Cookie Management", "Inspect and clear site cookies or manage active profile cookies", "cookie manager site cookies clear inspect profile", SettingsCategory.PRIVACY_SECURITY),
    SettingsSearchEntry("incognito_screenshots", "Incognito Screenshot Lock", "Protect private tabs from screen capture", "private mode incognito secure", SettingsCategory.PRIVACY_SECURITY),
    SettingsSearchEntry("app_lock", "App Lock (Biometric & PIN)", "Require biometric or PIN on app launch", "biometric pin lock security", SettingsCategory.PRIVACY_SECURITY),
    SettingsSearchEntry("private_tab_lock", "Private Tab Lock", "Authenticate every time you enter or return to private tabs", "private incognito lock biometric fingerprint pin screen lock every time", SettingsCategory.PRIVACY_SECURITY),
    SettingsSearchEntry("private_lock_bg", "Lock Private Tabs on Exit & Background", "Automatically relock private tabs on background or tab switch", "background lock secure private tabs isolate", SettingsCategory.PRIVACY_SECURITY),
    SettingsSearchEntry("clear_on_exit", "Automatic Cleanup on Exit", "Clear history, cookies, and storage on close", "cleanup exit auto clear", SettingsCategory.PRIVACY_SECURITY),
    SettingsSearchEntry("clear_data", "Clear Browsing Data", "Clear history, cookies, site storage, and cache", "delete history cookies cache", SettingsCategory.PRIVACY_SECURITY),
    SettingsSearchEntry("security_dashboard", "Security Dashboard & Reports", "Per-domain tracker reports and custom filter rules", "domain privacy rules blocklist", SettingsCategory.PRIVACY_SECURITY),
    // Ad Blocker & Tracking
    SettingsSearchEntry("ad_blocker", "Ad Blocker", "Block intrusive advertising domains", "ads filter list adblock easylist", SettingsCategory.AD_BLOCKER),
    SettingsSearchEntry("tracker_protection", "Tracker Protection", "Block third-party analytics and tracking scripts", "trackers privacy telemetry easyprivacy", SettingsCategory.AD_BLOCKER),
    SettingsSearchEntry("custom_filter_list", "Custom Filter List", "Add a plain-text HTTPS filter list", "custom url subscription list", SettingsCategory.AD_BLOCKER),
    SettingsSearchEntry("filter_refresh_interval", "Filter List Update Interval", "Choose how often subscribed lists are refreshed", "refresh update schedule", SettingsCategory.AD_BLOCKER),
    // Downloads
    SettingsSearchEntry("wifi_downloads", "Wi-Fi Only Downloads", "Wait for unmetered Wi-Fi before downloading", "wifi network downloads", SettingsCategory.DOWNLOADS),
    SettingsSearchEntry("ask_download", "Ask Before Downloading", "Confirm before starting file downloads", "prompt download ask", SettingsCategory.DOWNLOADS),
    SettingsSearchEntry("download_location", "Download Folder & Location", "Public Downloads or custom SAF folder picker", "folder directory storage path saf downloads location", SettingsCategory.DOWNLOADS),
    SettingsSearchEntry("download_storage", "Download History & Storage", "Inspect download usage and categorized files", "storage downloads files", SettingsCategory.DOWNLOADS),
    SettingsSearchEntry("webview_cache", "WebView Cache Usage", "Inspect and clear cached images and files", "cache storage memory", SettingsCategory.DOWNLOADS),
    // Site Permissions
    SettingsSearchEntry("site_permissions", "Website Permissions", "Manage camera, microphone, location, and notification access per site", "camera microphone location notifications permissions", SettingsCategory.SITE_PERMISSIONS),
    // Performance
    SettingsSearchEntry("display_refresh", "Display Refresh Rate", "System Default, 60Hz, 90Hz, 120Hz, or Maximum Available", "display refresh rate hz 60hz 90hz 120hz fps frame metrics smooth jitter", SettingsCategory.PERFORMANCE),
    SettingsSearchEntry("auto_suspend", "Auto-Suspend Inactive Tabs", "Release background WebView memory automatically", "performance ram memory suspend tabs", SettingsCategory.PERFORMANCE),
    SettingsSearchEntry("suspend_now", "Suspend Inactive Tabs Now", "Free memory held by background WebView tabs", "memory cleanup performance", SettingsCategory.PERFORMANCE),
    SettingsSearchEntry("background_media", "Background Media Playback", "Keep audio playback and notification active", "audio video background pip media", SettingsCategory.PERFORMANCE),
    // Advanced Settings
    SettingsSearchEntry("tab_layout", "Tab Overview Layout", "Visual Grid or Compact List switcher", "tabs overview grid list", SettingsCategory.ADVANCED),
    SettingsSearchEntry("swipe_nav", "Edge Swipe Back / Forward", "Swipe from screen edges to navigate pages", "gestures swipe back forward", SettingsCategory.ADVANCED),
    SettingsSearchEntry("text_zoom", "Webpage Text Zoom", "Scale webpage font size from 75% to 180%", "accessibility font size zoom scale", SettingsCategory.ADVANCED),
    SettingsSearchEntry("animations", "Smooth Animations", "Enable motion transitions across screens", "reduce motion animations", SettingsCategory.ADVANCED),
    SettingsSearchEntry("reading_list", "Reading List", "View saved offline articles", "articles reading list", SettingsCategory.ADVANCED),
    SettingsSearchEntry("notes_clips", "Notes & Web Clips", "View integrated webpage notes and excerpts", "notes web clipper", SettingsCategory.ADVANCED),
    // About NOVA
    SettingsSearchEntry("version", "NOVA Browser Version", "Version ${BuildConfig.VERSION_NAME} release details", "about version", SettingsCategory.ABOUT),
    SettingsSearchEntry("app_updates", "App Updates", "Check for GitHub Releases updates and auto-check preference", "update updates apk release github check version", SettingsCategory.ABOUT),
    SettingsSearchEntry("diagnostics", "NOVA Diagnostics", "7-domain system health, memory, GPU, network & privacy audit", "diagnostics logs crash gpu webview health export", SettingsCategory.ABOUT),
    SettingsSearchEntry("privacy_policy", "Privacy Policy", "How NOVA handles local storage, zero-telemetry, and private tabs", "privacy policy terms privacy", SettingsCategory.ABOUT),
    SettingsSearchEntry("licenses", "Open-Source Licenses", "Jetpack Compose, AndroidX WebKit, Room, Material 3", "open source notices licenses", SettingsCategory.ABOUT)
)

fun categoryIcon(category: SettingsCategory): ImageVector = when (category) {
    SettingsCategory.GENERAL -> Icons.Outlined.Settings
    SettingsCategory.APPEARANCE -> Icons.Outlined.Palette
    SettingsCategory.HOMEPAGE_SEARCH -> Icons.Outlined.Search
    SettingsCategory.PRIVACY_SECURITY -> Icons.Outlined.Shield
    SettingsCategory.COOKIE_MANAGEMENT -> Icons.Outlined.Security
    SettingsCategory.AD_BLOCKER -> Icons.Outlined.Security
    SettingsCategory.DOWNLOADS -> Icons.Outlined.Download
    SettingsCategory.SITE_PERMISSIONS -> Icons.Outlined.VerifiedUser
    SettingsCategory.PERFORMANCE -> Icons.Outlined.Insights
    SettingsCategory.ADVANCED -> Icons.Outlined.Tune
    SettingsCategory.ABOUT -> Icons.Outlined.Info
}

@Composable
fun SettingsCategoryRow(
    category: SettingsCategory,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    liveBadge: String? = null,
    selected: Boolean = false
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 64.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(if (selected) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = NovaSpacing.md, vertical = NovaSpacing.md)
            .testTag("settings_category_${category.name.lowercase()}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier.size(40.dp),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.primaryContainer
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = categoryIcon(category),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(NovaSpacing.md))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = category.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = liveBadge?.takeIf { it.isNotBlank() } ?: category.description,
                style = MaterialTheme.typography.bodySmall,
                color = if (!liveBadge.isNullOrBlank()) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(NovaSpacing.sm))
        Icon(
            imageVector = Icons.Outlined.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
fun SettingsGroupSurface(
    label: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(NovaSpacing.sm)) {
        if (!label.isNullOrBlank()) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = NovaSpacing.xs)
            )
        }
        NovaCard(
            shape = MaterialTheme.shapes.large,
            contentPadding = PaddingValues(horizontal = NovaSpacing.lg, vertical = NovaSpacing.md)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(NovaSpacing.md),
                content = content
            )
        }
    }
}

@Composable
private fun HighlightableSettingItem(
    isHighlighted: Boolean,
    content: @Composable () -> Unit
) {
    if (!isHighlighted) {
        content()
    } else {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                .border(1.2.dp, MaterialTheme.colorScheme.primary, MaterialTheme.shapes.medium)
                .padding(horizontal = NovaSpacing.md, vertical = NovaSpacing.xs)
        ) {
            content()
        }
    }
}

@Composable
fun SettingsRowDivider() {
    HorizontalDivider(
        thickness = 1.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    )
}

@Composable
fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .minimumInteractiveComponentSize()
            .clip(MaterialTheme.shapes.small)
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(vertical = NovaSpacing.xs),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = NovaSpacing.md),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        NovaSwitch(checked = checked, enabled = enabled, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun SettingsNavRow(
    title: String,
    subtitle: String,
    showChevron: Boolean = true,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick)
            .padding(vertical = NovaSpacing.xs),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = NovaSpacing.md),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (showChevron) {
            Icon(
                imageVector = Icons.Outlined.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsCategorySubpage(
    category: SettingsCategory,
    settings: BrowserSettings,
    webCacheBytes: Long,
    downloadStorageBytes: Long,
    viewModel: NovaBrowserViewModel,
    highlightedSettingKey: String? = null,
    onShowSearchEngineDialog: () -> Unit,
    onShowHomepageDialog: () -> Unit,
    onShowClearDataDialog: () -> Unit,
    onShowPinSetupDialog: () -> Unit,
    onShowPrivacyPolicyDialog: () -> Unit,
    onShowLicensesDialog: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenSecurityDashboard: () -> Unit,
    onOpenReadingList: () -> Unit,
    onOpenNotes: () -> Unit,
    onCustomizeFavorites: () -> Unit,
    onOpenWallpaperStudio: () -> Unit = {},
    onOpenDiagnostics: () -> Unit
) {
    val context = LocalContext.current
    val glass = LocalNovaGlass.current
    var showCustomColorDialog by remember { mutableStateOf(false) }
    val adBlockFilterUpdate by viewModel.adBlockFilterUpdateState.collectAsStateWithLifecycle()
    var showCustomAdBlockListDialog by remember { mutableStateOf(false) }
    var customAdBlockListDraft by remember { mutableStateOf(settings.customAdBlockListUrl) }

    val downloadTreeLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            runCatching {
                context.contentResolver.takePersistableUriPermission(treeUri, flags)
            }.onSuccess {
                val docId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull().orEmpty()
                val label = docId.substringAfter(':', docId).substringAfterLast('/')
                    .ifBlank { treeUri.lastPathSegment ?: "Custom Folder" }
                viewModel.updateDownloadLocation(treeUri.toString(), label)
                viewModel.showMessage("Downloads folder set to $label")
            }.onFailure {
                viewModel.showMessage("Could not persist permission for selected folder")
            }
        }
    }

    when (category) {
        SettingsCategory.GENERAL -> {
            val activeProfile by viewModel.activeProfile.collectAsStateWithLifecycle()
            val profilesList by viewModel.profiles.collectAsStateWithLifecycle()
            val siteDesktopRules by viewModel.siteDesktopPreferences.collectAsStateWithLifecycle()

            SettingsGroupSurface("Browser Profiles") {
                HighlightableSettingItem(highlightedSettingKey == "profiles") {
                    SettingsNavRow(
                        title = "Active Profile: ${activeProfile?.name ?: "Personal"}",
                        subtitle = "${profilesList.size} ${if (profilesList.size == 1) "profile" else "profiles"} • Independent tabs, history, bookmarks & cookies",
                        onClick = { viewModel.openProfilesDialog() }
                    )
                }
            }

            SettingsGroupSurface("Startup & Session") {
                HighlightableSettingItem(highlightedSettingKey == "restore_session") {
                    SettingsSwitchRow(
                        title = "Restore Previous Session",
                        subtitle = "Automatically reload saved normal webpages on startup",
                        checked = settings.restorePreviousSession,
                        onCheckedChange = viewModel::updateRestoreSession
                    )
                }
            }

            SettingsGroupSurface("Tab & Page Behavior") {
                HighlightableSettingItem(highlightedSettingKey == "open_new_tabs") {
                    SettingsSwitchRow(
                        title = "Open Links in New Tabs",
                        subtitle = "Automatically open clicked links in new tabs",
                        checked = settings.openLinksInNewTabs,
                        onCheckedChange = viewModel::updateOpenLinksInNewTabs
                    )
                }
                SettingsRowDivider()
                HighlightableSettingItem(highlightedSettingKey == "desktop_mode") {
                    SettingsSwitchRow(
                        title = "Desktop Mode by Default",
                        subtitle = "Request desktop site layout when opening new tabs",
                        checked = settings.desktopModeDefault,
                        onCheckedChange = viewModel::updateDesktopModeDefault
                    )
                }
                SettingsRowDivider()
                HighlightableSettingItem(highlightedSettingKey == "site_desktop_rules") {
                    SettingsNavRow(
                        title = "Per-Site Desktop Rules",
                        subtitle = if (siteDesktopRules.isEmpty()) "No site overrides stored" else "${siteDesktopRules.size} saved domain layout rules",
                        onClick = { viewModel.openSiteDesktopRulesDialog() }
                    )
                }
            }
        }

        SettingsCategory.APPEARANCE -> {
            SettingsGroupSurface("Theme & Colors") {
                HighlightableSettingItem(highlightedSettingKey == "theme") {
                    Column(verticalArrangement = Arrangement.spacedBy(NovaSpacing.sm)) {
                        Text(
                            text = "Theme",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                        NovaSegmentedControl(
                            options = ThemeMode.entries,
                            selectedOption = settings.themeMode,
                            onOptionSelected = viewModel::updateThemeMode,
                            labelProvider = { it.label }
                        )
                    }
                }
                SettingsRowDivider()
                HighlightableSettingItem(highlightedSettingKey == "dynamic_color") {
                    val supportsDynamicColor = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S
                    SettingsSwitchRow(
                        title = "Material You Dynamic Color",
                        subtitle = if (supportsDynamicColor) {
                            "Adapt palette & surface tones to your device wallpaper (Android 12+)"
                        } else {
                            "Requires Android 12+ • Using NOVA Oceanic Blue brand palette"
                        },
                        checked = settings.useDynamicMaterialYouColor,
                        enabled = supportsDynamicColor,
                        onCheckedChange = viewModel::updateDynamicColor
                    )
                }
                SettingsRowDivider()
                HighlightableSettingItem(highlightedSettingKey == "dynamic_site_tint") {
                    SettingsSwitchRow(
                        title = "Dynamic Site-Tinted Chrome",
                        subtitle = "Subtly tint the bottom address pill and system bars (8–12%) from active site colors",
                        checked = settings.dynamicSiteTintEnabled,
                        onCheckedChange = viewModel::updateDynamicSiteTint
                    )
                }
                SettingsRowDivider()
                HighlightableSettingItem(highlightedSettingKey == "accent") {
                    Column(verticalArrangement = Arrangement.spacedBy(NovaSpacing.md)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Accent Color",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium
                                )
                                val activeLabel = if (settings.customAccentHex != 0L) {
                                    String.format("#%06X (Custom)", settings.customAccentHex and 0xFFFFFF)
                                } else {
                                    settings.accentPalette.label
                                }
                                Text(
                                    text = "Active: $activeLabel",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (settings.customAccentHex != 0L || settings.accentPalette != AccentPalette.OCEAN_BLUE) {
                                TextButton(
                                    onClick = { viewModel.resetAccentDefault() },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("accent_reset_default_button")
                                ) {
                                    Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(NovaSpacing.xs))
                                    Text("Default")
                                }
                            }
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AccentPalette.entries.forEach { palette ->
                                val selected = settings.customAccentHex == 0L && settings.accentPalette == palette
                                val swatchColor = if (glass.isDark) palette.primaryDark else palette.primaryLight
                                AccentSwatchCircle(
                                    color = swatchColor,
                                    selected = selected,
                                    contentDescription = palette.label,
                                    onClick = { viewModel.updateAccentPalette(palette) },
                                    modifier = Modifier.testTag("accent_swatch_${palette.name.lowercase()}")
                                )
                            }
                            if (settings.customAccentHex != 0L) {
                                val customColor = resolveAdaptiveAccent(Color(settings.customAccentHex or 0xFF000000L), glass.isDark)
                                AccentSwatchCircle(
                                    color = customColor,
                                    selected = true,
                                    contentDescription = "Active custom accent",
                                    onClick = { showCustomColorDialog = true },
                                    modifier = Modifier.testTag("accent_swatch_custom_active")
                                )
                            }
                            Surface(
                                modifier = Modifier
                                    .size(40.dp)
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable { showCustomColorDialog = true }
                                    .testTag("accent_custom_picker_button"),
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (settings.customAccentHex != 0L) Icons.Outlined.Colorize else Icons.Outlined.Add,
                                        contentDescription = "Custom Color Picker",
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                SettingsRowDivider()
                HighlightableSettingItem(highlightedSettingKey == "force_dark") {
                    SettingsSwitchRow(
                        title = "Darken Web Content",
                        subtitle = "Apply algorithmic darkening to bright websites in dark mode",
                        checked = settings.forceDarkWebContent,
                        onCheckedChange = viewModel::updateForceDarkWebContent
                    )
                }
            }

            SettingsGroupSurface("Surfaces & Wallpaper") {
                HighlightableSettingItem(highlightedSettingKey == "density") {
                    Column(verticalArrangement = Arrangement.spacedBy(NovaSpacing.sm)) {
                        Text("UI Density", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                        NovaSegmentedControl(
                            options = UiDensity.entries,
                            selectedOption = settings.uiDensity,
                            onOptionSelected = viewModel::updateUiDensity,
                            labelProvider = { it.label }
                        )
                    }
                }
                SettingsRowDivider()
                HighlightableSettingItem(highlightedSettingKey == "ui_transparency") {
                    val haptic = LocalHapticFeedback.current
                    var sliderAlpha by remember(settings.surfaceTransparency) {
                        mutableFloatStateOf(settings.surfaceTransparency)
                    }
                    var lastHapticPercent by remember {
                        mutableStateOf((settings.surfaceTransparency * 100f).roundToInt())
                    }
                    val displayPercent = (sliderAlpha * 100f).roundToInt()
                    val isNonDefault = abs(sliderAlpha - SurfaceTransparencyDefaults.DEFAULT_ALPHA) > 0.005f
                    val isDarkSurface = LocalNovaGlass.current.isDark
                    val previewBaseColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    val previewBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(
                        alpha = if (isDarkSurface) 0.72f else 0.65f
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(NovaSpacing.sm)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "UI Surface Transparency",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f)
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(NovaSpacing.xs)
                            ) {
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.testTag("surface_transparency_badge")
                                ) {
                                    Text(
                                        text = "$displayPercent%",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = NovaSpacing.sm, vertical = NovaSpacing.xs)
                                    )
                                }
                                if (isNonDefault) {
                                    IconButton(
                                        onClick = {
                                            sliderAlpha = SurfaceTransparencyDefaults.DEFAULT_ALPHA
                                            lastHapticPercent = (SurfaceTransparencyDefaults.DEFAULT_ALPHA * 100f).roundToInt()
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            viewModel.updateSurfaceTransparency(SurfaceTransparencyDefaults.DEFAULT_ALPHA)
                                        },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .minimumInteractiveComponentSize()
                                            .testTag("surface_transparency_reset_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.RestartAlt,
                                            contentDescription = "Reset UI surface transparency to 84%",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Compact live translucent capsule preview swatch
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .clip(MaterialTheme.shapes.medium)
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            MaterialTheme.colorScheme.primary,
                                            MaterialTheme.colorScheme.tertiary,
                                            MaterialTheme.colorScheme.secondary
                                        )
                                    )
                                )
                                .padding(horizontal = NovaSpacing.md)
                                .testTag("surface_transparency_preview"),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = previewBaseColor.copy(alpha = sliderAlpha),
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                border = BorderStroke(1.dp, previewBorderColor),
                                tonalElevation = 0.dp,
                                shadowElevation = 0.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(38.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = NovaSpacing.md),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(NovaSpacing.sm)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Lock,
                                        contentDescription = null,
                                        tint = LocalNovaGlass.current.successColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "nova.browser",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "$displayPercent%",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        Slider(
                            value = sliderAlpha,
                            onValueChange = { raw ->
                                val stepped = ((raw / 0.05f).roundToInt() * 0.05f)
                                    .coerceIn(
                                        SurfaceTransparencyDefaults.MIN_ALPHA,
                                        SurfaceTransparencyDefaults.MAX_ALPHA
                                    )
                                sliderAlpha = stepped
                                val pct = (stepped * 100f).roundToInt()
                                if (pct != lastHapticPercent) {
                                    lastHapticPercent = pct
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                viewModel.updateSurfaceTransparency(stepped)
                            },
                            valueRange = SurfaceTransparencyDefaults.MIN_ALPHA..SurfaceTransparencyDefaults.MAX_ALPHA,
                            steps = 12,
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.testTag("surface_transparency_slider")
                        )
                    }
                }
                SettingsRowDivider()
                HighlightableSettingItem(highlightedSettingKey == "wallpaper_studio") {
                    val activeWallpaperName = if (settings.wallpaperPresetId == "CUSTOM_PHOTO") {
                        "Imported Custom Photo"
                    } else {
                        WallpaperCatalog.findById(settings.wallpaperPresetId).title
                    }
                    SettingsNavRow(
                        title = "Homepage Wallpaper & Studio",
                        subtitle = "Active: $activeWallpaperName • ${WallpaperCatalog.presets.size} built-in wallpapers in ${WallpaperCategory.entries.size - 1} categories, custom photo import & blur",
                        onClick = onOpenWallpaperStudio
                    )
                }
            }
        }

        SettingsCategory.HOMEPAGE_SEARCH -> {
            SettingsGroupSurface("Search Engine & Start Page") {
                HighlightableSettingItem(highlightedSettingKey == "search_engine") {
                    SettingsNavRow("Default Search Engine", settings.searchEngine.label, onClick = onShowSearchEngineDialog)
                }
                SettingsRowDivider()
                HighlightableSettingItem(highlightedSettingKey == "search_shortcuts") {
                    val enabledShortcuts = settings.searchShortcuts.filter { it.isEnabled }
                    val previewCodes = enabledShortcuts.take(4).joinToString(", ") { "${it.keyword}:" }
                    SettingsNavRow(
                        title = "Search Engine Shortcuts",
                        subtitle = "${enabledShortcuts.size} active ($previewCodes)",
                        onClick = { viewModel.openSearchShortcutsDialog() }
                    )
                }
                SettingsRowDivider()
                HighlightableSettingItem(highlightedSettingKey == "search_suggestions") {
                    SettingsSwitchRow("Search Suggestions", "Show live search & history autocomplete", settings.searchSuggestions, viewModel::updateSearchSuggestions)
                }
                SettingsRowDivider()
                HighlightableSettingItem(highlightedSettingKey == "homepage_url") {
                    SettingsNavRow("Homepage URL", settings.homepageUrl, onClick = onShowHomepageDialog)
                }
            }

            SettingsGroupSurface("Homepage Layout & Speed Dial") {
                HighlightableSettingItem(highlightedSettingKey == "home_greeting") {
                    SettingsSwitchRow("Header Greeting", "Show time-of-day greeting", settings.showGreeting, viewModel::updateShowGreeting)
                }
                SettingsRowDivider()
                HighlightableSettingItem(highlightedSettingKey == "home_date") {
                    SettingsSwitchRow("Date & Protection Status", "Show date and active shield summary", settings.showDateAndProtection, viewModel::updateShowDateProtection)
                }
                SettingsRowDivider()
                HighlightableSettingItem(highlightedSettingKey == "home_quick_links") {
                    Column(verticalArrangement = Arrangement.spacedBy(NovaSpacing.sm)) {
                        SettingsSwitchRow("Quick Links", "Show quick action tiles on Home", settings.showQuickLinks, viewModel::updateShowQuickLinks)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(NovaSpacing.sm)) {
                            QuickLinkItem.entries.forEach { q ->
                                FilterChip(
                                    selected = settings.enabledQuickLinks.contains(q),
                                    onClick = { viewModel.toggleQuickLink(q) },
                                    label = { Text(q.label) }
                                )
                            }
                        }
                    }
                }
                SettingsRowDivider()
                HighlightableSettingItem(highlightedSettingKey == "home_favorites") {
                    Column(verticalArrangement = Arrangement.spacedBy(NovaSpacing.sm)) {
                        SettingsSwitchRow("Favorites Grid", "Show customizable website shortcuts", settings.showFavorites, viewModel::updateShowFavorites)
                        SettingsRowDivider()
                        SettingsNavRow("Customize Favorites", "Edit names, reorder, or add speed-dial sites", onClick = onCustomizeFavorites)
                    }
                }
                SettingsRowDivider()
                HighlightableSettingItem(highlightedSettingKey == "home_feature_discovery") {
                    SettingsSwitchRow(
                        "Feature Discovery",
                        "Show the homepage guide to profiles, privacy controls, and private browsing",
                        settings.showFeatureDiscovery,
                        viewModel::updateShowFeatureDiscovery
                    )
                }
            }
        }

        SettingsCategory.PRIVACY_SECURITY -> {
            SettingsGroupSurface("Web Security & Cookies") {
                HighlightableSettingItem(highlightedSettingKey == "safe_browsing") {
                    SettingsSwitchRow("Safe Browsing", "Check URLs for phishing & malware threats", settings.safeBrowsingEnabled, viewModel::updateSafeBrowsing)
                }
                SettingsRowDivider()
                HighlightableSettingItem(highlightedSettingKey == "https_warning") {
                    SettingsSwitchRow("HTTPS Protection Warning", "Warn before visiting unencrypted HTTP websites", settings.httpsOnlyWarning, viewModel::updateHttpsOnlyWarning)
                }
                SettingsRowDivider()
                HighlightableSettingItem(highlightedSettingKey == "third_party_cookies") {
                    SettingsSwitchRow("Block Third-Party Cookies", "Prevent cross-site cookie tracking", settings.blockThirdPartyCookies, viewModel::updateBlockThirdPartyCookies)
                }
                SettingsRowDivider()
                HighlightableSettingItem(highlightedSettingKey == "anti_fingerprinting") {
                    SettingsSwitchRow(
                        "Anti-Fingerprinting Protection",
                        "Reduce WebView User-Agent entropy and form persistence",
                        settings.antiFingerprintingEnabled,
                        viewModel::updateAntiFingerprinting
                    )
                }
                SettingsRowDivider()
                HighlightableSettingItem(highlightedSettingKey == "cookie_management") {
                    SettingsNavRow(
                        "Smart Cookie Management",
                        "Inspect and clear site cookies or manage profile cookies",
                        onClick = onOpenSecurityDashboard
                    )
                }
                SettingsRowDivider()
                HighlightableSettingItem(highlightedSettingKey == "security_dashboard") {
                    SettingsNavRow("Security Dashboard & Reports", "Per-domain tracker reports and custom filter lists", onClick = onOpenSecurityDashboard)
                }
            }

            SettingsGroupSurface("Private Mode & Access Lock") {
                HighlightableSettingItem(highlightedSettingKey == "incognito_screenshots") {
                    SettingsSwitchRow("Incognito Screenshot Lock", "Protect private tabs & private tab switcher from screen capture", settings.incognitoBlockScreenshots, viewModel::updateIncognitoScreenshots)
                }
                SettingsRowDivider()
                HighlightableSettingItem(highlightedSettingKey == "app_lock") {
                    SettingsSwitchRow(
                        title = "App Lock (Biometric & PIN)",
                        subtitle = if (settings.appLockEnabled) "Enabled • PIN & Biometrics active" else "Require biometric or PIN on launch (also unlocks Private Tabs)",
                        checked = settings.appLockEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled) onShowPinSetupDialog()
                            else viewModel.updateAppLock(false, "")
                        }
                    )
                }
                SettingsRowDivider()
                HighlightableSettingItem(highlightedSettingKey == "private_tab_lock" || highlightedSettingKey == "private_lock_bg") {
                    SettingsSwitchRow(
                        title = "Private Tab Lock (Authenticate Every Time)",
                        subtitle = if (settings.privateTabLockEnabled) {
                            "Enabled • Relocks immediately whenever leaving private browsing"
                        } else {
                            "Require biometrics, screen lock, or NOVA PIN every time you access private tabs"
                        },
                        checked = settings.privateTabLockEnabled,
                        onCheckedChange = { viewModel.requestTogglePrivateTabLock(it) }
                    )
                }
            }

            SettingsGroupSurface("Data Cleanup") {
                HighlightableSettingItem(highlightedSettingKey == "clear_on_exit") {
                    SettingsSwitchRow("Automatic Cleanup on Exit", "Clear history, cookies & site storage when closing NOVA", settings.clearDataOnExit, viewModel::updateClearDataOnExit)
                }
                SettingsRowDivider()
                HighlightableSettingItem(highlightedSettingKey == "clear_data") {
                    SettingsNavRow("Clear Browsing Data", "History, cookies, website storage, and cache", onClick = onShowClearDataDialog)
                }
            }
        }

        SettingsCategory.COOKIE_MANAGEMENT -> {
            SettingsGroupSurface("Cookie Policy & Isolation") {
                HighlightableSettingItem(highlightedSettingKey == "third_party_cookies") {
                    SettingsSwitchRow(
                        "Block Third-Party Cookies",
                        "Prevent cross-site cookie tracking across websites",
                        settings.blockThirdPartyCookies,
                        viewModel::updateBlockThirdPartyCookies
                    )
                }
                SettingsRowDivider()
                SettingsNavRow(
                    "Site Cookie Inspector & Profile Cleanup",
                    "Inspect active site cookies or clear cookies for the current profile",
                    onClick = onOpenSecurityDashboard
                )
                SettingsRowDivider()
                SettingsNavRow(
                    "Clear Browsing Data",
                    "Clear cookies, site storage, history, and cache",
                    onClick = onShowClearDataDialog
                )
            }
        }

        SettingsCategory.AD_BLOCKER -> {
            SettingsGroupSurface("Filtering Engines") {
                HighlightableSettingItem(highlightedSettingKey == "ad_blocker") {
                    SettingsSwitchRow(
                        title = "Ad Blocker (EasyList)",
                        subtitle = "Block intrusive banners, pop-up scripts, and advertising networks",
                        checked = settings.adBlockerEnabled,
                        onCheckedChange = viewModel::updateAdBlocker
                    )
                }
                SettingsRowDivider()
                HighlightableSettingItem(highlightedSettingKey == "tracker_protection") {
                    SettingsSwitchRow(
                        title = "Tracker Protection (EasyPrivacy)",
                        subtitle = "Block cross-site analytics scripts and strip tracking URL parameters",
                        checked = settings.trackerProtectionEnabled,
                        onCheckedChange = viewModel::updateTrackerProtection
                    )
                }
            }

            SettingsGroupSurface("Subscribed Filter Lists") {
                SettingsNavRow(
                    title = "EasyList & EasyPrivacy",
                    subtitle = "Built-in HTTPS lists • ${adBlockFilterUpdate.supportedRuleCount} subscribed rules loaded",
                    showChevron = false,
                    onClick = {}
                )
                SettingsRowDivider()
                Column(verticalArrangement = Arrangement.spacedBy(NovaSpacing.sm)) {
                    Text(
                        text = "Refresh interval",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(NovaSpacing.sm)) {
                        listOf(1, 7, 30).forEach { days ->
                            FilterChip(
                                selected = settings.adBlockFilterRefreshIntervalDays == days,
                                onClick = { viewModel.updateAdBlockFilterRefreshIntervalDays(days) },
                                label = { Text("$days days") }
                            )
                        }
                    }
                }
                SettingsRowDivider()
                SettingsNavRow(
                    title = "Custom HTTPS filter list",
                    subtitle = settings.customAdBlockListUrl.ifBlank { "Not configured • plain-text EasyList-style rules" },
                    onClick = {
                        customAdBlockListDraft = settings.customAdBlockListUrl
                        showCustomAdBlockListDialog = true
                    }
                )
                SettingsRowDivider()
                OutlinedButton(
                    onClick = viewModel::refreshAdBlockFilterLists,
                    enabled = !adBlockFilterUpdate.isRefreshing,
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null)
                    Spacer(Modifier.width(NovaSpacing.sm))
                    Text(if (adBlockFilterUpdate.isRefreshing) "Updating lists…" else "Update lists now")
                }
                Text(
                    text = buildString {
                        append(adBlockFilterUpdate.statusMessage)
                        if (adBlockFilterUpdate.lastSuccessfulUpdateAt > 0L) {
                            append("\nLast successful update: ")
                            append(DateFormat.getDateTimeInstance().format(Date(adBlockFilterUpdate.lastSuccessfulUpdateAt)))
                        }
                        append("\n${adBlockFilterUpdate.unsupportedLineCount} unsupported or over-limit lines skipped.")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Supported subset: domain and URL patterns, exceptions, third-party rules, and common resource types. Cosmetic rules, scriptlets, and other unsupported syntax are skipped; this is not full EasyList compatibility.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            SettingsGroupSurface("Rules & Activity") {
                SettingsNavRow(
                    title = "Total Blocked by NOVA",
                    subtitle = "${settings.totalAdsBlocked} ads • ${settings.totalTrackersBlocked} trackers • ${settings.totalDangerousUrlsBlocked} threats",
                    showChevron = false,
                    onClick = onOpenSecurityDashboard
                )
                SettingsRowDivider()
                SettingsNavRow(
                    title = "Manage Filter Rules & Site Exceptions",
                    subtitle = "Open Security Dashboard to allow specific domains or add custom blocks",
                    onClick = onOpenSecurityDashboard
                )
            }
        }

        SettingsCategory.DOWNLOADS -> {
            SettingsGroupSurface("Download Location & Preferences") {
                HighlightableSettingItem(highlightedSettingKey == "wifi_downloads") {
                    SettingsSwitchRow("Wi-Fi Only Downloads", "Wait for unmetered Wi-Fi before downloading files", settings.wifiOnlyDownloads, viewModel::updateWifiOnlyDownloads)
                }
                SettingsRowDivider()
                HighlightableSettingItem(highlightedSettingKey == "ask_download") {
                    SettingsSwitchRow("Ask Before Downloading", "Prompt for confirmation before starting downloads", settings.askBeforeDownloading, viewModel::updateAskBeforeDownloading)
                }
                SettingsRowDivider()
                HighlightableSettingItem(highlightedSettingKey == "download_location") {
                    val hasPermission = viewModel.downloadManager.hasCustomFolderAccess()
                    Column(verticalArrangement = Arrangement.spacedBy(NovaSpacing.sm)) {
                        Text("Download Destination", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                        Text(
                            text = viewModel.downloadManager.currentLocationSummary(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (settings.downloadTreeUri.isNotBlank() && !hasPermission) {
                            Text(
                                text = "Custom folder access was revoked. Choose the folder again or restore Public Downloads.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(NovaSpacing.sm)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    runCatching { downloadTreeLauncher.launch(null) }
                                        .onFailure { viewModel.showMessage("Folder picker unavailable on this device") }
                                },
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("settings_choose_download_folder")
                            ) {
                                Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Choose Folder", maxLines = 1)
                            }
                            if (settings.downloadTreeUri.isNotBlank()) {
                                TextButton(
                                    onClick = {
                                        viewModel.restoreDefaultDownloadLocation()
                                        viewModel.showMessage("Restored Public Downloads folder")
                                    },
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("settings_restore_default_download_folder")
                                ) {
                                    Text("Use Default")
                                }
                            }
                        }
                    }
                }
            }

            SettingsGroupSurface("Storage & Cache") {
                HighlightableSettingItem(highlightedSettingKey == "download_storage") {
                    SettingsNavRow("Download History & Storage", "${formatBytes(downloadStorageBytes)} used • View categorized files", onClick = onOpenDownloads)
                }
                SettingsRowDivider()
                HighlightableSettingItem(highlightedSettingKey == "webview_cache") {
                    SettingsNavRow("WebView Cache Usage", "${formatBytes(webCacheBytes)} • Tap to clear browsing cache", onClick = onShowClearDataDialog)
                }
            }
        }

        SettingsCategory.SITE_PERMISSIONS -> {
            val permissionsList by viewModel.sitePermissions.collectAsStateWithLifecycle()
            SettingsGroupSurface("Stored Site Permissions") {
                HighlightableSettingItem(highlightedSettingKey == "site_permissions") {
                    Column(verticalArrangement = Arrangement.spacedBy(NovaSpacing.md)) {
                        Text(
                            text = "Websites ask before accessing Camera, Microphone, Location, or Notifications. Decisions you choose to remember appear below.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (permissionsList.isEmpty()) {
                            Text(
                                text = "No saved per-site permission rules yet.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            permissionsList.forEachIndexed { index, perm ->
                                val typeLabel = runCatching {
                                    SitePermissionType.valueOf(perm.permissionType).label
                                }.getOrDefault(perm.permissionType)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 52.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = perm.domain,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "$typeLabel • ${perm.policy}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = when (perm.policy) {
                                                "ALLOW" -> MaterialTheme.colorScheme.primary
                                                "BLOCK" -> MaterialTheme.colorScheme.error
                                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (perm.policy != "ALLOW") {
                                            TextButton(
                                                onClick = {
                                                    runCatching { SitePermissionType.valueOf(perm.permissionType) }.getOrNull()?.let { pType ->
                                                        viewModel.updateSitePermissionPolicy(perm.domain, pType, PermissionPolicy.ALLOW)
                                                    }
                                                },
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) { Text("Allow", color = MaterialTheme.colorScheme.primary) }
                                        }
                                        if (perm.policy != "BLOCK") {
                                            TextButton(
                                                onClick = {
                                                    runCatching { SitePermissionType.valueOf(perm.permissionType) }.getOrNull()?.let { pType ->
                                                        viewModel.updateSitePermissionPolicy(perm.domain, pType, PermissionPolicy.BLOCK)
                                                    }
                                                },
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) { Text("Block", color = MaterialTheme.colorScheme.error) }
                                        }
                                        IconButton(
                                            onClick = { viewModel.revokeSitePermission(perm.id) },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Revoke permission")
                                        }
                                    }
                                }
                                if (index < permissionsList.lastIndex) {
                                    SettingsRowDivider()
                                }
                            }
                        }
                    }
                }
            }

            SettingsGroupSurface("Full Privacy Controls") {
                SettingsNavRow(
                    title = "Open Security Dashboard",
                    subtitle = "Filter permissions by category and review per-domain tracker activity",
                    onClick = onOpenSecurityDashboard
                )
            }
        }

        SettingsCategory.PERFORMANCE -> {
            val displayTelemetry by DisplayPerformanceManager.telemetry.collectAsStateWithLifecycle()
            LaunchedEffect(Unit) {
                DisplayPerformanceManager.inspectDisplay(context)
            }

            SettingsGroupSurface("Display & Refresh Rate") {
                HighlightableSettingItem(highlightedSettingKey == "display_refresh") {
                    Column(verticalArrangement = Arrangement.spacedBy(NovaSpacing.sm)) {
                        Text("Refresh Rate Mode", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(NovaSpacing.sm), verticalArrangement = Arrangement.spacedBy(NovaSpacing.xs)) {
                            displayTelemetry.availableRefreshModes.forEach { mode ->
                                FilterChip(
                                    selected = settings.displayRefreshMode == mode,
                                    onClick = { viewModel.updateDisplayRefreshMode(mode) },
                                    label = { Text(mode.label) },
                                    modifier = Modifier.testTag("refresh_mode_${mode.name.lowercase()}")
                                )
                            }
                        }
                        Text(
                            text = settings.displayRefreshMode.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        SettingsRowDivider()
                        val statusText = when {
                            settings.displayRefreshMode == DisplayRefreshMode.SYSTEM_DEFAULT ->
                                "Active: ${displayTelemetry.activeModeLabel} (System Managed) • Panel max: ${displayTelemetry.maxSupportedRefreshRateHz.roundToInt()} Hz (${displayTelemetry.supportedRefreshRatesHz.joinToString { "${it}Hz" }})"
                            displayTelemetry.isApplied ->
                                "Active: ${displayTelemetry.activeModeLabel} (Applied: ${settings.displayRefreshMode.label}) • Panel max: ${displayTelemetry.maxSupportedRefreshRateHz.roundToInt()} Hz"
                            else ->
                                "Active: ${displayTelemetry.activeModeLabel} (Requested: ${displayTelemetry.appliedTargetHz} Hz) • Panel max: ${displayTelemetry.maxSupportedRefreshRateHz.roundToInt()} Hz"
                        }
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (displayTelemetry.isApplied || settings.displayRefreshMode == DisplayRefreshMode.SYSTEM_DEFAULT) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.tertiary
                            }
                        )
                        displayTelemetry.limitationReason?.let { notice ->
                            Text(
                                text = "Notice: $notice",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                        if (displayTelemetry.measuredFrameCount > 0) {
                            Text(
                                text = "Frame Timing: Avg ${displayTelemetry.avgFrameTimeMs}ms • Jitter ${displayTelemetry.avgJitterMs}ms • Slow frames: ${displayTelemetry.slowFrameCount}/${displayTelemetry.measuredFrameCount}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            SettingsGroupSurface("Memory & Media Playback") {
                HighlightableSettingItem(highlightedSettingKey == "auto_suspend") {
                    SettingsSwitchRow("Auto-Suspend Inactive Tabs", "Release background WebView memory when many tabs are open", settings.autoSuspendInactiveTabs, viewModel::updateAutoSuspendTabs)
                }
                SettingsRowDivider()
                HighlightableSettingItem(highlightedSettingKey == "background_media") {
                    SettingsSwitchRow("Background Media Playback", "Keep audio & media notification active in background", settings.backgroundMediaPlayback, viewModel::updateBackgroundMedia)
                }
                SettingsRowDivider()
                HighlightableSettingItem(highlightedSettingKey == "suspend_now") {
                    SettingsNavRow(
                        title = "Suspend Inactive Tabs Now",
                        subtitle = "Immediately free memory held by inactive background tabs",
                        showChevron = false,
                        onClick = { viewModel.suspendInactiveTabsManual() }
                    )
                }
            }
        }

        SettingsCategory.ADVANCED -> {
            SettingsGroupSurface("Tabs & Gestures") {
                HighlightableSettingItem(highlightedSettingKey == "tab_layout") {
                    Column(verticalArrangement = Arrangement.spacedBy(NovaSpacing.sm)) {
                        Text("Tab Overview Layout", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                        NovaSegmentedControl(
                            options = TabOverviewLayout.entries,
                            selectedOption = settings.tabOverviewLayout,
                            onOptionSelected = viewModel::updateTabOverviewLayout,
                            labelProvider = { it.label }
                        )
                    }
                }
                SettingsRowDivider()
                HighlightableSettingItem(highlightedSettingKey == "swipe_nav") {
                    SettingsSwitchRow("Edge Swipe Back / Forward", "Swipe from left or right screen edges to navigate", settings.swipeNavigationEnabled, viewModel::updateSwipeNavigation)
                }
            }

            SettingsGroupSurface("Accessibility & Motion") {
                HighlightableSettingItem(highlightedSettingKey == "text_zoom") {
                    Column(verticalArrangement = Arrangement.spacedBy(NovaSpacing.xs)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Webpage Text Zoom", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "${settings.textZoomPercent}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = NovaSpacing.sm, vertical = NovaSpacing.xs)
                                )
                            }
                        }
                        Slider(
                            value = settings.textZoomPercent.toFloat(),
                            onValueChange = { viewModel.updateTextZoom((it / 5f).roundToInt() * 5) },
                            valueRange = 75f..180f,
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }
                SettingsRowDivider()
                HighlightableSettingItem(highlightedSettingKey == "animations") {
                    SettingsSwitchRow("Smooth Animations", "Enable motion transitions across screens", settings.smoothAnimations, viewModel::updateSmoothAnimations)
                }
            }

            SettingsGroupSurface("Saved Content & Tools") {
                HighlightableSettingItem(highlightedSettingKey == "reading_list") {
                    SettingsNavRow("Reading List", "Saved articles and offline reading queue", onClick = onOpenReadingList)
                }
                SettingsRowDivider()
                HighlightableSettingItem(highlightedSettingKey == "notes_clips") {
                    SettingsNavRow("Notes & Web Clips", "Integrated notes and webpage excerpts", onClick = onOpenNotes)
                }
            }
        }

        SettingsCategory.ABOUT -> {
            val updateState by viewModel.updateState.collectAsStateWithLifecycle()

            SettingsGroupSurface("App Updates") {
                HighlightableSettingItem(highlightedSettingKey == "app_updates") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = NovaSpacing.md, vertical = NovaSpacing.sm)
                            .testTag("settings_app_updates_card"),
                        verticalArrangement = Arrangement.spacedBy(NovaSpacing.sm)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(NovaSpacing.md)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.SystemUpdate,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .padding(9.dp)
                                        .size(22.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "NOVA Browser v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                val lastCheckedLabel = if (settings.lastUpdateCheckTimestamp > 0L) {
                                    "Last checked: ${DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(settings.lastUpdateCheckTimestamp))}"
                                } else {
                                    "Last checked: Never"
                                }
                                Text(
                                    text = lastCheckedLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Inline update status feedback
                        when (val state = updateState) {
                            is UpdateState.Checking -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CircularProgressIndicator(
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Checking GitHub Releases…",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            is UpdateState.UpToDate -> {
                                Text(
                                    text = "Up to date • You have the latest version.",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.testTag("settings_update_status_uptodate")
                                )
                            }
                            is UpdateState.Available -> {
                                val buildPart = if (state.release.buildNumber > 0) " (Build ${state.release.buildNumber})" else ""
                                Text(
                                    text = "Update available: v${state.release.versionName}$buildPart",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.testTag("settings_update_status_available")
                                )
                            }
                            is UpdateState.Downloading -> {
                                val pct = (state.progress.coerceIn(0f, 1f) * 100f).roundToInt()
                                Text(
                                    text = "Downloading update… $pct%",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            is UpdateState.ReadyToInstall -> {
                                Text(
                                    text = "Update v${state.release.versionName} is ready to install.",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            is UpdateState.Error -> {
                                Text(
                                    text = state.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.testTag("settings_update_status_error")
                                )
                            }
                            is UpdateState.Idle -> Unit
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(NovaSpacing.sm),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val isChecking = updateState is UpdateState.Checking
                            val isActionSheetAvailable = updateState is UpdateState.Available ||
                                updateState is UpdateState.Downloading ||
                                updateState is UpdateState.ReadyToInstall

                            FilledTonalButton(
                                onClick = {
                                    if (isActionSheetAvailable) {
                                        viewModel.openUpdateSheet()
                                    } else {
                                        viewModel.checkForUpdates(manual = true)
                                    }
                                },
                                enabled = !isChecking,
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .minimumInteractiveComponentSize()
                                    .testTag("settings_check_updates_button")
                            ) {
                                Text(
                                    text = when (updateState) {
                                        is UpdateState.Checking -> "Checking…"
                                        is UpdateState.Available -> "View Update"
                                        is UpdateState.Downloading -> "View Progress"
                                        is UpdateState.ReadyToInstall -> "Install Update"
                                        is UpdateState.Error -> "Retry Check"
                                        else -> "Check for Updates"
                                    },
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
                SettingsRowDivider()
                NovaSwitchRow(
                    title = "Auto-check for updates",
                    subtitle = "Quietly check GitHub Releases in the background every 12 hours",
                    checked = settings.autoCheckUpdates,
                    onCheckedChange = viewModel::updateAutoCheckUpdates,
                    modifier = Modifier.testTag("settings_auto_check_updates_switch")
                )
            }

            SettingsGroupSurface("Application") {
                HighlightableSettingItem(highlightedSettingKey == "version") {
                    SettingsNavRow("NOVA Browser", "Version ${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE}) • Performance, Privacy & Diagnostics", showChevron = false) {}
                }
                SettingsRowDivider()
                HighlightableSettingItem(highlightedSettingKey == "diagnostics") {
                    SettingsNavRow("NOVA Diagnostics", "7-Domain System Health, Memory & Graphics Telemetry", onClick = onOpenDiagnostics)
                }
            }

            SettingsGroupSurface("Legal & Notices") {
                HighlightableSettingItem(highlightedSettingKey == "privacy_policy") {
                    SettingsNavRow("Privacy Policy", "How NOVA handles local storage, zero-telemetry, and isolated private browsing", onClick = onShowPrivacyPolicyDialog)
                }
                SettingsRowDivider()
                HighlightableSettingItem(highlightedSettingKey == "licenses") {
                    SettingsNavRow("Open-Source Licenses", "Jetpack Compose, AndroidX WebKit, Room, Material 3", onClick = onShowLicensesDialog)
                }
            }
        }
    }

    if (showCustomColorDialog) {
        val initialHex = if (settings.customAccentHex != 0L) {
            settings.customAccentHex or 0xFF000000L
        } else {
            val base = if (glass.isDark) settings.accentPalette.primaryDark else settings.accentPalette.primaryLight
            (base.toArgb().toLong() and 0xFFFFFFFFL)
        }
        CustomAccentColorDialog(
            initialColorLong = initialHex,
            isDark = glass.isDark,
            onDismiss = { showCustomColorDialog = false },
            onApply = { argbLong ->
                viewModel.updateCustomAccentHex(argbLong)
                showCustomColorDialog = false
            },
            onRestoreDefault = {
                viewModel.resetAccentDefault()
                showCustomColorDialog = false
            }
        )
    }

    if (showCustomAdBlockListDialog) {
        val parsedUri = Uri.parse(customAdBlockListDraft.trim())
        val validCustomListUrl = customAdBlockListDraft.length <= 2_048 && (customAdBlockListDraft.isBlank() ||
            (parsedUri.scheme.equals("https", ignoreCase = true) && !parsedUri.host.isNullOrBlank())
        )
        AlertDialog(
            onDismissRequest = { showCustomAdBlockListDialog = false },
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            title = { Text("Custom filter list") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(NovaSpacing.sm)) {
                    NovaTextField(
                        value = customAdBlockListDraft,
                        onValueChange = { customAdBlockListDraft = it },
                        label = "HTTPS list URL",
                        placeholder = "https://example.org/filters.txt",
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = if (validCustomListUrl) {
                            "Only plain-text responses are accepted. Downloads are size-limited, validated, and cached locally."
                        } else {
                            "Enter a valid HTTPS URL, or clear the field to remove the custom list."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (validCustomListUrl) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = validCustomListUrl,
                    onClick = {
                        viewModel.updateCustomAdBlockListUrl(customAdBlockListDraft)
                        showCustomAdBlockListDialog = false
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showCustomAdBlockListDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun AccentSwatchCircle(
    color: Color,
    selected: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .size(40.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = color,
        border = if (selected) {
            BorderStroke(2.5.dp, MaterialTheme.colorScheme.onSurface)
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        }
    ) {
        if (selected) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = contentDescription,
                    tint = contrastOn(color),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun CustomAccentColorDialog(
    initialColorLong: Long,
    isDark: Boolean,
    onDismiss: () -> Unit,
    onApply: (Long) -> Unit,
    onRestoreDefault: () -> Unit
) {
    val initialHsv = remember(initialColorLong) {
        FloatArray(3).also { AndroidColor.colorToHSV(initialColorLong.toInt(), it) }
    }
    var hue by remember { mutableFloatStateOf(initialHsv[0]) }
    var sat by remember { mutableFloatStateOf(initialHsv[1].coerceAtLeast(0.2f)) }
    var brightness by remember { mutableFloatStateOf(initialHsv[2].coerceAtLeast(0.35f)) }

    fun hsvToRgbHex(h: Float, s: Float, v: Float): String {
        val intColor = AndroidColor.HSVToColor(floatArrayOf(h, s, v))
        return String.format("#%06X", intColor and 0xFFFFFF)
    }

    var hexText by remember { mutableStateOf(hsvToRgbHex(hue, sat, brightness)) }
    var hexError by remember { mutableStateOf<String?>(null) }

    val rawIntColor = AndroidColor.HSVToColor(floatArrayOf(hue, sat, brightness))
    val previewRaw = Color(rawIntColor)
    val previewAdaptive = resolveAdaptiveAccent(previewRaw, isDark)
    val previewContainer = blendAccentContainer(previewAdaptive, isDark)

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        title = { Text("Custom Accent Color", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(NovaSpacing.sm)) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = previewContainer,
                    border = BorderStroke(1.dp, previewAdaptive.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(NovaSpacing.md),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val previewForeground = contrastOn(previewContainer)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Preview Accent",
                                style = MaterialTheme.typography.labelLarge,
                                color = previewForeground,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = String.format("#%06X", rawIntColor and 0xFFFFFF),
                                style = MaterialTheme.typography.labelSmall,
                                color = previewForeground.copy(alpha = 0.82f)
                            )
                        }
                        Button(
                            onClick = {},
                            colors = ButtonDefaults.buttonColors(
                                containerColor = previewAdaptive,
                                contentColor = contrastOn(previewAdaptive)
                            )
                        ) {
                            Text("Sample")
                        }
                    }
                }

                NovaTextField(
                    value = hexText,
                    onValueChange = { input ->
                        val cleaned = if (input.startsWith("#")) input else "#$input"
                        hexText = cleaned.take(7).uppercase()
                        val parsed = runCatching {
                            if (hexText.matches(Regex("^#[0-9A-F]{6}$"))) {
                                AndroidColor.parseColor(hexText)
                            } else null
                        }.getOrNull()
                        if (parsed != null) {
                            val hsv = FloatArray(3)
                            AndroidColor.colorToHSV(parsed, hsv)
                            hue = hsv[0]
                            sat = hsv[1]
                            brightness = hsv[2]
                            hexError = null
                        } else {
                            hexError = "Enter 6 hex digits (e.g. #0EA5E9)"
                        }
                    },
                    label = "HEX Color (#RRGGBB)",
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_accent_hex_input")
                )
                if (hexError != null) {
                    Text(
                        text = hexError.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Text("Hue (${hue.roundToInt()}°)", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = hue,
                    onValueChange = {
                        hue = it
                        hexText = hsvToRgbHex(hue, sat, brightness)
                        hexError = null
                    },
                    valueRange = 0f..360f
                )
                Text("Saturation (${(sat * 100).roundToInt()}%)", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = sat,
                    onValueChange = {
                        sat = it
                        hexText = hsvToRgbHex(hue, sat, brightness)
                        hexError = null
                    },
                    valueRange = 0.05f..1f
                )
                Text("Brightness (${(brightness * 100).roundToInt()}%)", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = brightness,
                    onValueChange = {
                        brightness = it
                        hexText = hsvToRgbHex(hue, sat, brightness)
                        hexError = null
                    },
                    valueRange = 0.20f..1f
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = hexError == null,
                onClick = {
                    val rgbLong = (rawIntColor.toLong() and 0xFFFFFFL) or 0xFF000000L
                    onApply(rgbLong)
                },
                modifier = Modifier.testTag("custom_accent_apply_button")
            ) {
                Text("Apply")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(NovaSpacing.xs)) {
                TextButton(onClick = onRestoreDefault) { Text("Default") }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        }
    )
}
