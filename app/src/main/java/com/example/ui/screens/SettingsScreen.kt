package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.R
import com.example.data.settings.BrowserSettings
import com.example.data.settings.SearchEngine
import com.example.security.AppLockManager
import com.example.ui.NovaBrowserViewModel
import com.example.ui.SettingsCategory
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GlassIconButton
import com.example.ui.theme.LocalNovaGlass
import com.example.ui.theme.novaOutlinedTextFieldColors

@Composable
fun SettingsScreen(
    settings: BrowserSettings,
    webCacheBytes: Long,
    downloadStorageBytes: Long,
    viewModel: NovaBrowserViewModel,
    selectedCategory: SettingsCategory? = null,
    searchQuery: String = "",
    highlightedSettingKey: String? = null,
    onSelectCategory: ((SettingsCategory?, String?) -> Unit)? = null,
    onSearchQueryChange: ((String) -> Unit)? = null,
    onOpenDownloads: () -> Unit,
    onOpenSecurityDashboard: () -> Unit,
    onOpenReadingList: () -> Unit,
    onOpenNotes: () -> Unit,
    onCustomizeFavorites: () -> Unit,
    onOpenWallpaperStudio: () -> Unit = {},
    onOpenDiagnostics: () -> Unit = {},
    onBack: () -> Unit
) {
    val glass = LocalNovaGlass.current
    val scrollState = rememberScrollState()
    val sitePermissions by viewModel.sitePermissions.collectAsStateWithLifecycle()

    var localCategory by remember { mutableStateOf(selectedCategory) }
    var localSearchQuery by remember { mutableStateOf(searchQuery) }
    var localHighlightedKey by remember { mutableStateOf(highlightedSettingKey) }

    val activeCategory = if (onSelectCategory != null) selectedCategory else localCategory
    val activeSearchQuery = if (onSearchQueryChange != null) searchQuery else localSearchQuery
    val activeHighlightedKey = if (onSelectCategory != null) highlightedSettingKey else localHighlightedKey

    val setCategory: (SettingsCategory?, String?) -> Unit = { category, key ->
        if (onSelectCategory != null) {
            onSelectCategory(category, key)
        } else {
            localCategory = category
            localHighlightedKey = key
        }
    }
    val setSearchQuery: (String) -> Unit = { query ->
        if (onSearchQueryChange != null) {
            onSearchQueryChange(query)
        } else {
            localSearchQuery = query
        }
    }

    var showSearchEngineDialog by remember { mutableStateOf(false) }
    var showHomepageDialog by remember { mutableStateOf(false) }
    var showClearDataDialog by remember { mutableStateOf(false) }
    var showPinSetupDialog by remember { mutableStateOf(false) }
    var showPrivacyPolicyDialog by remember { mutableStateOf(false) }
    var showLicensesDialog by remember { mutableStateOf(false) }

    LaunchedEffect(activeCategory) {
        scrollState.scrollTo(0)
    }

    BackHandler(enabled = activeCategory != null && onSelectCategory == null) {
        setCategory(null, null)
    }

    val searchMatches = remember(activeSearchQuery) {
        val trimmed = activeSearchQuery.trim().lowercase()
        if (trimmed.isEmpty()) {
            emptyList()
        } else {
            val tokens = trimmed.split(Regex("\\s+")).filter { it.isNotBlank() }
            SETTINGS_SEARCH_INDEX.filter { entry ->
                val haystack = "${entry.title} ${entry.subtitle} ${entry.keywords} ${entry.category.title}".lowercase()
                tokens.all { token -> haystack.contains(token) }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter)
        ) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassIconButton(
                    icon = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = if (activeCategory != null) "Back to Settings" else "Back",
                    onClick = {
                        if (activeCategory != null) {
                            if (onSelectCategory != null) {
                                onBack()
                            } else {
                                setCategory(null, null)
                            }
                        } else {
                            if (activeSearchQuery.isNotBlank()) {
                                setSearchQuery("")
                            }
                            onBack()
                        }
                    },
                    modifier = Modifier.testTag("settings_back_button")
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    if (activeCategory != null) {
                        Text(
                            text = "Settings",
                            style = MaterialTheme.typography.labelMedium,
                            color = glass.accent
                        )
                    }
                    Text(
                        text = activeCategory?.title ?: "Settings",
                        style = if (activeCategory != null) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 16.dp)
                    .testTag("settings_scroll_container"),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                val animMs = if (settings.smoothAnimations) 180 else 0
                AnimatedContent(
                    targetState = activeCategory,
                    transitionSpec = {
                        fadeIn(tween(animMs)) togetherWith fadeOut(tween(animMs))
                    },
                    label = "settings_category_transition"
                ) { currentCat ->
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        if (currentCat == null) {
                            OutlinedTextField(
                                value = activeSearchQuery,
                                onValueChange = setSearchQuery,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_search_input"),
                                placeholder = { Text("Search settings") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Search,
                                        contentDescription = "Search settings",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                trailingIcon = {
                                    if (activeSearchQuery.isNotBlank()) {
                                        IconButton(
                                            onClick = { setSearchQuery("") },
                                            modifier = Modifier.testTag("settings_search_clear")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Close,
                                                contentDescription = "Clear search"
                                            )
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(18.dp),
                                colors = novaOutlinedTextFieldColors(
                                    focusedContainerColor = glass.glassSurface,
                                    unfocusedContainerColor = glass.glassSurface,
                                    focusedBorderColor = glass.accent,
                                    unfocusedBorderColor = glass.glassBorder
                                )
                            )

                            if (activeSearchQuery.isBlank()) {
                                val sections = remember {
                                    listOf(
                                        "Browser & Experience" to listOf(
                                            SettingsCategory.GENERAL,
                                            SettingsCategory.APPEARANCE,
                                            SettingsCategory.HOMEPAGE_SEARCH
                                        ),
                                        "Privacy & Protection" to listOf(
                                            SettingsCategory.PRIVACY_SECURITY,
                                            SettingsCategory.AD_BLOCKER,
                                            SettingsCategory.SITE_PERMISSIONS
                                        ),
                                        "System & Storage" to listOf(
                                            SettingsCategory.DOWNLOADS,
                                            SettingsCategory.PERFORMANCE,
                                            SettingsCategory.ADVANCED,
                                            SettingsCategory.ABOUT
                                        )
                                    )
                                }
                                sections.forEach { (sectionTitle, sectionCategories) ->
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            text = sectionTitle,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = glass.accent,
                                            modifier = Modifier.padding(horizontal = 4.dp)
                                        )
                                        GlassCard(shape = RoundedCornerShape(22.dp)) {
                                            Column(modifier = Modifier.fillMaxWidth()) {
                                                sectionCategories.forEachIndexed { index, category ->
                                                    SettingsCategoryRow(
                                                        category = category,
                                                        liveBadge = categoryLiveSummary(
                                                            category = category,
                                                            settings = settings,
                                                            sitePermissionsCount = sitePermissions.size
                                                        ),
                                                        onClick = { setCategory(category, null) }
                                                    )
                                                    if (index < sectionCategories.lastIndex) {
                                                        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                                            SettingsRowDivider()
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                    } else if (searchMatches.isEmpty()) {
                        GlassCard(
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_search_empty")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.SearchOff,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(32.dp)
                                )
                                Text(
                                    text = "No matching settings",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Try searching for theme, wallpaper, refresh rate, search engine, cookies, downloads, or zoom.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                TextButton(onClick = { setSearchQuery("") }) {
                                    Text("Clear Search")
                                }
                            }
                        }
                    } else {
                        Text(
                            text = "${searchMatches.size} ${if (searchMatches.size == 1) "result" else "results"}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        GlassCard(shape = RoundedCornerShape(22.dp)) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                searchMatches.forEachIndexed { index, entry ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 64.dp)
                                            .clickable { setCategory(entry.category, entry.key) }
                                            .padding(horizontal = 16.dp, vertical = 12.dp)
                                            .testTag("settings_search_result_${entry.key}"),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                            Text(
                                                text = entry.title,
                                                style = MaterialTheme.typography.bodyLarge,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = "${entry.category.title} • ${entry.subtitle}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.Outlined.ChevronRight,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    if (index < searchMatches.lastIndex) {
                                        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                            SettingsRowDivider()
                                        }
                                    }
                                }
                            }
                        }
                    }
                        } else {
                            Text(
                                text = currentCat.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                            SettingsCategorySubpage(
                                category = currentCat,
                                settings = settings,
                                webCacheBytes = webCacheBytes,
                                downloadStorageBytes = downloadStorageBytes,
                                viewModel = viewModel,
                                highlightedSettingKey = activeHighlightedKey,
                                onShowSearchEngineDialog = { showSearchEngineDialog = true },
                                onShowHomepageDialog = { showHomepageDialog = true },
                                onShowClearDataDialog = { showClearDataDialog = true },
                                onShowPinSetupDialog = { showPinSetupDialog = true },
                                onShowPrivacyPolicyDialog = { showPrivacyPolicyDialog = true },
                                onShowLicensesDialog = { showLicensesDialog = true },
                                onOpenDownloads = onOpenDownloads,
                                onOpenSecurityDashboard = onOpenSecurityDashboard,
                                onOpenReadingList = onOpenReadingList,
                                onOpenNotes = onOpenNotes,
                                onCustomizeFavorites = onCustomizeFavorites,
                                onOpenWallpaperStudio = onOpenWallpaperStudio,
                                onOpenDiagnostics = onOpenDiagnostics
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showSearchEngineDialog) {
        AlertDialog(
            onDismissRequest = { showSearchEngineDialog = false },
            title = { Text("Default Search Engine") },
            text = {
                Column {
                    SearchEngine.entries.forEach { engine ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.updateSearchEngine(engine)
                                    showSearchEngineDialog = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = settings.searchEngine == engine,
                                onClick = {
                                    viewModel.updateSearchEngine(engine)
                                    showSearchEngineDialog = false
                                }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(engine.label)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSearchEngineDialog = false }) { Text("Close") } }
        )
    }

    if (showHomepageDialog) {
        var urlInput by remember { mutableStateOf(settings.homepageUrl) }
        AlertDialog(
            onDismissRequest = { showHomepageDialog = false },
            title = { Text("Homepage URL") },
            text = {
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    label = { Text("Use nova://home or https://...") },
                    singleLine = true,
                    colors = novaOutlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.updateHomepageUrl(urlInput)
                    showHomepageDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showHomepageDialog = false }) { Text("Cancel") } }
        )
    }

    if (showClearDataDialog) {
        var clearHist by remember { mutableStateOf(true) }
        var clearCookies by remember { mutableStateOf(true) }
        var clearCache by remember { mutableStateOf(true) }
        var clearDownloads by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showClearDataDialog = false },
            title = { Text("Clear Browsing Data") },
            text = {
                Column {
                    ClearOptionRow("Browsing History", clearHist) { clearHist = it }
                    ClearOptionRow("Cookies & Site Storage", clearCookies) { clearCookies = it }
                    ClearOptionRow("Cached Images & Files", clearCache) { clearCache = it }
                    ClearOptionRow("Download History", clearDownloads) { clearDownloads = it }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.clearBrowsingData(clearHist, clearCookies, clearCache, clearDownloads)
                    showClearDataDialog = false
                }) { Text("Clear Now") }
            },
            dismissButton = { TextButton(onClick = { showClearDataDialog = false }) { Text("Cancel") } }
        )
    }

    if (showPinSetupDialog) {
        var pin by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPinSetupDialog = false },
            title = { Text("Set App Lock PIN") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Enter a 4 to 6 digit fallback PIN for App Lock (Biometrics will also be supported if enrolled).")
                    OutlinedTextField(
                        value = pin,
                        onValueChange = { if (it.length <= 6 && it.all { c -> c.isDigit() }) pin = it },
                        label = { Text("PIN (4-6 digits)") },
                        singleLine = true,
                        colors = novaOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = pin.length >= 4,
                    onClick = {
                        viewModel.updateAppLock(true, AppLockManager.hashPin(pin))
                        showPinSetupDialog = false
                    }
                ) { Text("Enable Lock") }
            },
            dismissButton = { TextButton(onClick = { showPinSetupDialog = false }) { Text("Cancel") } }
        )
    }

    if (showPrivacyPolicyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyPolicyDialog = false },
            title = { Text("Privacy Policy") },
            text = { Text(stringResource(R.string.privacy_policy_text)) },
            confirmButton = { TextButton(onClick = { showPrivacyPolicyDialog = false }) { Text("OK") } }
        )
    }

    if (showLicensesDialog) {
        AlertDialog(
            onDismissRequest = { showLicensesDialog = false },
            title = { Text("Open-Source Licenses") },
            text = { Text(stringResource(R.string.open_source_licenses_text)) },
            confirmButton = { TextButton(onClick = { showLicensesDialog = false }) { Text("OK") } }
        )
    }
}

@Composable
private fun ClearOptionRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Spacer(modifier = Modifier.width(8.dp))
        Text(label)
    }
}

private fun categoryLiveSummary(
    category: SettingsCategory,
    settings: BrowserSettings,
    sitePermissionsCount: Int
): String = when (category) {
    SettingsCategory.GENERAL ->
        "Session restore ${if (settings.restorePreviousSession) "On" else "Off"} • ${if (settings.desktopModeDefault) "Desktop default" else "Mobile default"}"
    SettingsCategory.APPEARANCE -> {
        val accentName = if (settings.customAccentHex != 0L) {
            String.format("#%06X", settings.customAccentHex and 0xFFFFFF)
        } else settings.accentPalette.label
        "${settings.themeMode.label} • $accentName • ${settings.uiDensity.label}"
    }
    SettingsCategory.HOMEPAGE_SEARCH ->
        "${settings.searchEngine.label} • ${if (settings.searchSuggestions) "Suggestions On" else "Suggestions Off"}"
    SettingsCategory.PRIVACY_SECURITY ->
        "Safe Browsing ${if (settings.safeBrowsingEnabled) "On" else "Off"} • Anti-Fingerprint ${if (settings.antiFingerprintingEnabled) "On" else "Off"} • 3P Cookies ${if (settings.blockThirdPartyCookies) "Blocked" else "Allowed"}"
    SettingsCategory.COOKIE_MANAGEMENT ->
        if (settings.blockThirdPartyCookies) "Third-party cookies blocked" else "Third-party cookies allowed"
    SettingsCategory.AD_BLOCKER ->
        "Ads ${if (settings.adBlockerEnabled) "On" else "Off"} • Trackers ${if (settings.trackerProtectionEnabled) "On" else "Off"}"
    SettingsCategory.DOWNLOADS ->
        if (settings.wifiOnlyDownloads) "Wi-Fi only • Ask: ${if (settings.askBeforeDownloading) "On" else "Off"}"
        else settings.downloadFolderLabel.ifBlank { "Downloads (Public)" }
    SettingsCategory.SITE_PERMISSIONS ->
        if (sitePermissionsCount == 0) "No site rules stored" else "$sitePermissionsCount saved site ${if (sitePermissionsCount == 1) "rule" else "rules"}"
    SettingsCategory.PERFORMANCE ->
        "${settings.displayRefreshMode.label} • ${if (settings.autoSuspendInactiveTabs) "Auto-suspend On" else "Auto-suspend Off"}"
    SettingsCategory.ADVANCED ->
        "${settings.addressBarPosition.label} bar • ${settings.textZoomPercent}% zoom"
    SettingsCategory.ABOUT ->
        "Version ${BuildConfig.VERSION_NAME}"
}
