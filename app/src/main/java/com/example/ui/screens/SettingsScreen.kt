package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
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
import com.example.ui.components.NovaAlertDialog
import com.example.ui.components.NovaCard
import com.example.ui.components.NovaEmptyState
import com.example.ui.components.NovaSettingsSection
import com.example.ui.components.NovaTextField
import com.example.ui.components.NovaTopAppBar
import com.example.ui.theme.NovaMotion
import com.example.ui.theme.NovaSpacing
import com.example.ui.theme.NovaContentMaxWidth
import com.example.ui.theme.novaOutlinedTextFieldColors

@OptIn(ExperimentalMaterial3Api::class)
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

    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    val animationsEnabled = com.example.ui.theme.NovaMotion.rememberAnimationsEnabled()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            NovaTopAppBar(
                title = activeCategory?.title ?: "Settings",
                subtitle = if (activeCategory != null) "Settings" else null,
                navigationContentDescription = if (activeCategory != null) "Back to Settings" else "Back",
                navigationIconModifier = Modifier.testTag("settings_back_button"),
                scrollBehavior = scrollBehavior,
                onNavigateBack = {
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
                }
            )
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val isTwoPane = maxWidth >= 840.dp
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
            val searchFieldContent: @Composable () -> Unit = {
                OutlinedTextField(
                    value = activeSearchQuery,
                    onValueChange = setSearchQuery,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_search_input"),
                    placeholder = {
                        Text(
                            text = "Search settings",
                            style = MaterialTheme.typography.bodyLarge
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    trailingIcon = {
                        if (activeSearchQuery.isNotBlank()) {
                            IconButton(
                                onClick = { setSearchQuery("") },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("settings_search_clear")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Clear search"
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = CircleShape,
                    colors = novaOutlinedTextFieldColors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                    )
                )
            }
            val categoryListContent: @Composable (SettingsCategory?) -> Unit = { selectedInPane ->
                if (activeSearchQuery.isBlank()) {
                    sections.forEach { (sectionTitle, sectionCategories) ->
                        NovaSettingsSection(title = sectionTitle) {
                            sectionCategories.forEachIndexed { index, category ->
                                SettingsCategoryRow(
                                    category = category,
                                    selected = selectedInPane == category,
                                    liveBadge = categoryLiveSummary(
                                        category = category,
                                        settings = settings,
                                        sitePermissionsCount = sitePermissions.size
                                    ),
                                    onClick = { setCategory(category, null) }
                                )
                                if (index < sectionCategories.lastIndex) {
                                    Box(modifier = Modifier.padding(horizontal = NovaSpacing.md)) {
                                        SettingsRowDivider()
                                    }
                                }
                            }
                        }
                    }
                } else if (searchMatches.isEmpty()) {
                    NovaCard(
                        shape = MaterialTheme.shapes.large,
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_search_empty")
                    ) {
                        NovaEmptyState(
                            icon = Icons.Outlined.SearchOff,
                            title = "No matching settings",
                            description = "Try searching for theme, wallpaper, refresh rate, search engine, cookies, downloads, or zoom.",
                            actionLabel = "Clear Search",
                            onAction = { setSearchQuery("") }
                        )
                    }
                } else {
                    Text(
                        text = "${searchMatches.size} ${if (searchMatches.size == 1) "result" else "results"}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = NovaSpacing.xs)
                    )
                    NovaCard(
                        shape = MaterialTheme.shapes.large,
                        contentPadding = PaddingValues(vertical = NovaSpacing.xs, horizontal = NovaSpacing.xs)
                    ) {
                        searchMatches.forEachIndexed { index, entry ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 64.dp)
                                    .clip(MaterialTheme.shapes.medium)
                                    .clickable { setCategory(entry.category, entry.key) }
                                    .padding(horizontal = NovaSpacing.md, vertical = NovaSpacing.md)
                                    .testTag("settings_search_result_${entry.key}"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = NovaSpacing.md),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = entry.title,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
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
                                Box(modifier = Modifier.padding(horizontal = NovaSpacing.md)) {
                                    SettingsRowDivider()
                                }
                            }
                        }
                    }
                }
            }
            val detailContent: @Composable (SettingsCategory) -> Unit = { currentCat ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = currentCat.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = NovaSpacing.lg, vertical = NovaSpacing.md)
                    )
                }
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

            if (isTwoPane) {
                val paneCat = activeCategory ?: SettingsCategory.GENERAL
                val listScrollState = rememberScrollState()
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = NovaSpacing.lg),
                    horizontalArrangement = Arrangement.spacedBy(NovaSpacing.xl)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(0.42f)
                            .fillMaxHeight()
                            .verticalScroll(listScrollState)
                            .padding(vertical = NovaSpacing.sm)
                            .testTag("settings_scroll_container"),
                        verticalArrangement = Arrangement.spacedBy(NovaSpacing.lg)
                    ) {
                        searchFieldContent()
                        categoryListContent(paneCat)
                        Spacer(modifier = Modifier.height(NovaSpacing.xxl))
                    }
                    Column(
                        modifier = Modifier
                            .weight(0.58f)
                            .fillMaxHeight()
                            .verticalScroll(scrollState)
                            .padding(vertical = NovaSpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(NovaSpacing.lg)
                    ) {
                        detailContent(paneCat)
                        Spacer(modifier = Modifier.height(NovaSpacing.xxl))
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = NovaContentMaxWidth)
                        .align(Alignment.TopCenter)
                        .verticalScroll(scrollState)
                        .padding(horizontal = NovaSpacing.lg, vertical = NovaSpacing.sm)
                        .testTag("settings_scroll_container"),
                    verticalArrangement = Arrangement.spacedBy(NovaSpacing.lg)
                ) {
                    val animMs = if (animationsEnabled) 180 else 0
                    AnimatedContent(
                        targetState = activeCategory,
                        transitionSpec = {
                            fadeIn(tween(animMs)) togetherWith fadeOut(tween(animMs))
                        },
                        label = "settings_category_transition"
                    ) { currentCat ->
                        Column(verticalArrangement = Arrangement.spacedBy(NovaSpacing.lg)) {
                            if (currentCat == null) {
                                searchFieldContent()
                                categoryListContent(null)
                            } else {
                                detailContent(currentCat)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(NovaSpacing.xxl))
                }
            }
        }
    }

    if (showSearchEngineDialog) {
        NovaAlertDialog(
            title = "Default Search Engine",
            icon = Icons.Outlined.Search,
            onDismissRequest = { showSearchEngineDialog = false },
            confirmText = "Close",
            dismissText = null,
            onConfirm = { showSearchEngineDialog = false }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(NovaSpacing.xs)) {
                SearchEngine.entries.forEach { engine ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(MaterialTheme.shapes.small)
                            .clickable {
                                viewModel.updateSearchEngine(engine)
                                showSearchEngineDialog = false
                            }
                            .padding(horizontal = NovaSpacing.xs, vertical = NovaSpacing.xs),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = settings.searchEngine == engine,
                            onClick = {
                                viewModel.updateSearchEngine(engine)
                                showSearchEngineDialog = false
                            }
                        )
                        Spacer(modifier = Modifier.width(NovaSpacing.sm))
                        Text(engine.label, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
    }

    if (showHomepageDialog) {
        var urlInput by remember { mutableStateOf(settings.homepageUrl) }
        NovaAlertDialog(
            title = "Homepage URL",
            icon = Icons.Outlined.Home,
            onDismissRequest = { showHomepageDialog = false },
            confirmText = "Save",
            onConfirm = {
                viewModel.updateHomepageUrl(urlInput)
                showHomepageDialog = false
            }
        ) {
            NovaTextField(
                value = urlInput,
                onValueChange = { urlInput = it },
                label = "Use nova://home or https://...",
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (showClearDataDialog) {
        var clearHist by remember { mutableStateOf(true) }
        var clearCookies by remember { mutableStateOf(true) }
        var clearCache by remember { mutableStateOf(true) }
        var clearDownloads by remember { mutableStateOf(false) }

        NovaAlertDialog(
            title = "Clear Browsing Data",
            icon = Icons.Outlined.DeleteSweep,
            onDismissRequest = { showClearDataDialog = false },
            confirmText = "Clear Now",
            onConfirm = {
                viewModel.clearBrowsingData(clearHist, clearCookies, clearCache, clearDownloads)
                showClearDataDialog = false
            }
        ) {
            Column {
                ClearOptionRow("Browsing History", clearHist) { clearHist = it }
                ClearOptionRow("Cookies & Site Storage", clearCookies) { clearCookies = it }
                ClearOptionRow("Cached Images & Files", clearCache) { clearCache = it }
                ClearOptionRow("Download History", clearDownloads) { clearDownloads = it }
            }
        }
    }

    if (showPinSetupDialog) {
        var pin by remember { mutableStateOf("") }
        NovaAlertDialog(
            title = "Set App Lock PIN",
            icon = Icons.Outlined.Lock,
            onDismissRequest = { showPinSetupDialog = false },
            confirmText = "Enable Lock",
            confirmEnabled = pin.length >= 4,
            onConfirm = {
                viewModel.updateAppLock(true, AppLockManager.hashPin(pin))
                showPinSetupDialog = false
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(NovaSpacing.sm)) {
                Text(
                    text = "Enter a 4 to 6 digit fallback PIN for App Lock (Biometrics will also be supported if enrolled).",
                    style = MaterialTheme.typography.bodyMedium
                )
                NovaTextField(
                    value = pin,
                    onValueChange = { if (it.length <= 6 && it.all { c -> c.isDigit() }) pin = it },
                    label = "PIN (4-6 digits)",
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    if (showPrivacyPolicyDialog) {
        NovaAlertDialog(
            title = "Privacy Policy",
            icon = Icons.Outlined.Policy,
            onDismissRequest = { showPrivacyPolicyDialog = false },
            confirmText = "OK",
            dismissText = null,
            onConfirm = { showPrivacyPolicyDialog = false }
        ) {
            Text(
                text = stringResource(R.string.privacy_policy_text),
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }

    if (showLicensesDialog) {
        NovaAlertDialog(
            title = "Open-Source Licenses",
            icon = Icons.Outlined.Description,
            onDismissRequest = { showLicensesDialog = false },
            confirmText = "OK",
            dismissText = null,
            onConfirm = { showLicensesDialog = false }
        ) {
            Text(
                text = stringResource(R.string.open_source_licenses_text),
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
private fun ClearOptionRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(MaterialTheme.shapes.small)
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = NovaSpacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Spacer(modifier = Modifier.width(NovaSpacing.sm))
        Text(label, style = MaterialTheme.typography.bodyMedium)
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
        "${settings.tabOverviewLayout.label} tabs • ${settings.textZoomPercent}% zoom"
    SettingsCategory.ABOUT ->
        "Version ${BuildConfig.VERSION_NAME}"
}
