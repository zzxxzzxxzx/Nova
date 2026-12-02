package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesomeMotion
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Compare
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.browser.BrowserUrlUtils
import com.example.data.db.BrowserProfileEntity
import com.example.data.db.FavoriteEntity
import com.example.data.settings.BrowserSettings
import com.example.data.settings.SearchEngine
import com.example.ui.components.NovaAlertDialog
import com.example.ui.components.NovaNavDestination
import com.example.ui.components.NovaNavigationBar
import com.example.ui.components.NovaSectionHeader
import com.example.ui.components.NovaSearchBarPill
import com.example.ui.components.NovaTextField
import com.example.ui.theme.NovaContentMaxWidth
import com.example.ui.theme.NovaElevation
import com.example.ui.theme.NovaOrbLogo
import com.example.ui.theme.NovaSpacing
import com.example.ui.theme.contrastOn
import com.example.ui.wallpaper.HomepageWallpaperCanvas

private val ACTION_PILL_HEIGHT = 50.dp
private const val AI_MODE_URL =
    "https://www.google.com/search?num=10&channel=iphone_bm&sxsrf=AKL5yDjTjcMZ_8LsHoIeIJH-XmmRrmsTcA%3A1796227436966&udm=50&cs=1&zs=1"

private sealed interface FavoriteGridSlot {
    data class Site(val index: Int, val entity: FavoriteEntity) : FavoriteGridSlot
    data object AddTile : FavoriteGridSlot
}

@Composable
private fun NovaHomeBackdrop(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.background(
            Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF071326).copy(alpha = 0.9f),
                    Color(0xFF091A34).copy(alpha = 0.84f),
                    Color(0xFF060F20).copy(alpha = 0.91f)
                )
            )
        )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val upperFlow = Path().apply {
                moveTo(0f, size.height * 0.03f)
                cubicTo(
                    size.width * 0.28f, size.height * 0.12f,
                    size.width * 0.12f, size.height * 0.28f,
                    size.width * 0.45f, size.height * 0.31f
                )
                cubicTo(
                    size.width * 0.72f, size.height * 0.34f,
                    size.width * 0.84f, size.height * 0.16f,
                    size.width, size.height * 0.23f
                )
                lineTo(size.width, 0f)
                close()
            }
            drawPath(
                path = upperFlow,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF164A85).copy(alpha = 0.32f),
                        Color(0xFF12345F).copy(alpha = 0.08f)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(size.width, size.height * 0.36f)
                )
            )

            val lowerFlow = Path().apply {
                moveTo(0f, size.height * 0.72f)
                cubicTo(
                    size.width * 0.24f, size.height * 0.64f,
                    size.width * 0.48f, size.height * 0.83f,
                    size.width * 0.68f, size.height * 0.76f
                )
                cubicTo(
                    size.width * 0.82f, size.height * 0.7f,
                    size.width * 0.9f, size.height * 0.66f,
                    size.width, size.height * 0.71f
                )
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            }
            drawPath(
                path = lowerFlow,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF0D2B51).copy(alpha = 0.04f),
                        Color(0xFF123A68).copy(alpha = 0.24f)
                    ),
                    start = Offset(0f, size.height * 0.7f),
                    end = Offset(size.width, size.height)
                )
            )
        }
    }
}

@Composable
fun HomeScreen(
    settings: BrowserSettings,
    favorites: List<FavoriteEntity>,
    tabCount: Int,
    isIncognito: Boolean,
    isEditingFavorites: Boolean,
    onToggleEditFavorites: () -> Unit,
    onOpenSearchFocus: () -> Unit,
    onSelectSearchEngine: (SearchEngine) -> Unit,
    onOpenQrScanner: () -> Unit,
    onOpenVoiceSearch: () -> Unit,
    onOpenWallpaperStudio: () -> Unit,
    onOpenIncognitoTab: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSecurityDashboard: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenReadingList: () -> Unit,
    onOpenNotes: () -> Unit,
    onOpenFavoriteUrl: (String, Boolean) -> Unit,
    onAddFavorite: (String, String, Long) -> Unit,
    onUpdateFavorite: (FavoriteEntity) -> Unit,
    onReorderFavorites: (List<FavoriteEntity>) -> Unit,
    onDeleteFavorite: (Long) -> Unit,
    onCreateNewTab: () -> Unit,
    onOpenTabOverview: () -> Unit,
    onOpenDiagnostics: () -> Unit = {},
    activeProfile: BrowserProfileEntity? = null,
    onOpenProfiles: () -> Unit = {},
    onOpenPrivacySettings: () -> Unit = {},
    onOpenClipboardManager: () -> Unit = {},
    onOpenPageComparison: () -> Unit = {},
    onOpenImageSearch: () -> Unit = {},
    onOpenAutomation: () -> Unit = {}
) {
    val originalColorScheme = MaterialTheme.colorScheme
    val homeColorScheme = originalColorScheme.copy(
        primary = Color(0xFF72B7FF),
        onPrimary = Color(0xFF062248),
        primaryContainer = Color(0xFF17365D),
        onPrimaryContainer = Color(0xFFD8E9FF),
        secondary = Color(0xFF9FC7F7),
        onSecondary = Color(0xFF102742),
        secondaryContainer = Color(0xFF203B5D),
        onSecondaryContainer = Color(0xFFDCEBFF),
        background = Color(0xFF071326),
        onBackground = Color(0xFFEAF2FF),
        surface = Color(0xFF0A172B),
        onSurface = Color(0xFFEAF2FF),
        surfaceVariant = Color(0xFF17263C),
        onSurfaceVariant = Color(0xFFB7C6DA),
        surfaceContainerLowest = Color(0xFF081326),
        surfaceContainerLow = Color(0xFF0E1D34),
        surfaceContainer = Color(0xFF12223A),
        surfaceContainerHigh = Color(0xFF172A45),
        surfaceContainerHighest = Color(0xFF1D314E),
        outline = Color(0xFF667C99),
        outlineVariant = Color(0xFF344A68)
    )
    MaterialTheme(
        colorScheme = homeColorScheme,
        typography = MaterialTheme.typography,
        shapes = MaterialTheme.shapes
    ) {
    val compactHeight = LocalConfiguration.current.screenHeightDp < 520
    var showMoreMenu by remember { mutableStateOf(false) }
    var showEngineMenu by remember { mutableStateOf(false) }
    var showAddFavoriteDialog by remember { mutableStateOf(false) }
    var editingFavorite by remember { mutableStateOf<FavoriteEntity?>(null) }
    var showAllFavorites by remember { mutableStateOf(false) }

    val navDestinations = remember(tabCount) {
        listOf(
            NovaNavDestination(
                id = "home",
                label = "Home",
                selectedIcon = Icons.Filled.Home,
                unselectedIcon = Icons.Outlined.Home,
                testTag = "bottom_nav_home"
            ),
            NovaNavDestination(
                id = "tabs",
                label = "Tabs",
                selectedIcon = Icons.Filled.Layers,
                unselectedIcon = Icons.Outlined.Layers,
                badgeCount = tabCount,
                testTag = "bottom_nav_all_tabs"
            ),
            NovaNavDestination(
                id = "downloads",
                label = "Downloads",
                selectedIcon = Icons.Outlined.Download,
                unselectedIcon = Icons.Outlined.Download,
                testTag = "bottom_nav_downloads"
            ),
            NovaNavDestination(
                id = "menu",
                label = "Menu",
                selectedIcon = Icons.Outlined.MoreVert,
                unselectedIcon = Icons.Outlined.MoreVert,
                testTag = "bottom_nav_menu"
            )
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        HomepageWallpaperCanvas(
            settings = settings,
            isIncognito = isIncognito,
            modifier = Modifier.fillMaxSize()
        )
        NovaHomeBackdrop(modifier = Modifier.fillMaxSize())

        Scaffold(
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onBackground,
            contentWindowInsets = WindowInsets.statusBars,
            bottomBar = {
                NovaNavigationBar(
                    destinations = navDestinations,
                    selectedId = "home",
                    onSelect = { dest ->
                        when (dest.id) {
                            "tabs" -> onOpenTabOverview()
                            "downloads" -> onOpenDownloads()
                            "menu" -> showMoreMenu = true
                            else -> Unit
                        }
                    },
                    modifier = Modifier.testTag("home_bottom_nav")
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = NovaContentMaxWidth)
                        .align(Alignment.TopCenter),
                    contentPadding = PaddingValues(
                        start = NovaSpacing.lg,
                        end = NovaSpacing.lg,
                        top = NovaSpacing.sm,
                        bottom = NovaSpacing.lg
                    ),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Balanced brand and entry points.
                    item(key = "home_header") {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                modifier = Modifier.align(Alignment.CenterStart),
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = onToggleEditFavorites,
                                    modifier = Modifier.testTag("home_favorites_customize")
                                ) {
                                    Icon(
                                        imageVector = if (isEditingFavorites) Icons.Outlined.Check else Icons.Outlined.Edit,
                                        contentDescription = if (isEditingFavorites) "Finish customizing Quick Access" else "Customize Quick Access",
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Box {
                                    IconButton(
                                        onClick = { showMoreMenu = true },
                                        modifier = Modifier.testTag("home_more_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.MoreVert,
                                            contentDescription = "More options",
                                            tint = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = showMoreMenu,
                                        onDismissRequest = { showMoreMenu = false },
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                                    ) {
                                        Text(
                                            text = "Library",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Downloads") },
                                            leadingIcon = { Icon(Icons.Outlined.Download, null) },
                                            onClick = {
                                                showMoreMenu = false
                                                onOpenDownloads()
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Bookmarks") },
                                            leadingIcon = { Icon(Icons.Outlined.Bookmarks, null) },
                                            onClick = {
                                                showMoreMenu = false
                                                onOpenBookmarks()
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("History") },
                                            leadingIcon = { Icon(Icons.Outlined.History, null) },
                                            onClick = {
                                                showMoreMenu = false
                                                onOpenHistory()
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Reading List") },
                                            leadingIcon = { Icon(Icons.AutoMirrored.Outlined.MenuBook, null) },
                                            onClick = {
                                                showMoreMenu = false
                                                onOpenReadingList()
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Notes & Highlights") },
                                            leadingIcon = { Icon(Icons.Outlined.Edit, null) },
                                            onClick = {
                                                showMoreMenu = false
                                                onOpenNotes()
                                            }
                                        )
                                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                        Text(
                                            text = "Browse",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                        )
                                        DropdownMenuItem(
                                            text = { Text("New Tab") },
                                            leadingIcon = { Icon(Icons.Outlined.Add, null) },
                                            onClick = {
                                                showMoreMenu = false
                                                onCreateNewTab()
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Incognito") },
                                            leadingIcon = { Icon(Icons.Outlined.VisibilityOff, null) },
                                            onClick = {
                                                showMoreMenu = false
                                                onOpenIncognitoTab()
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Wallpaper Studio") },
                                            leadingIcon = { Icon(Icons.Outlined.Palette, null) },
                                            onClick = {
                                                showMoreMenu = false
                                                onOpenWallpaperStudio()
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Profiles") },
                                            leadingIcon = { Icon(Icons.Filled.Layers, null) },
                                            onClick = {
                                                showMoreMenu = false
                                                onOpenProfiles()
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Security Dashboard") },
                                            leadingIcon = { Icon(Icons.Outlined.Shield, null) },
                                            onClick = {
                                                showMoreMenu = false
                                                onOpenSecurityDashboard()
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Privacy & Security") },
                                            leadingIcon = { Icon(Icons.Outlined.Shield, null) },
                                            onClick = {
                                                showMoreMenu = false
                                                onOpenPrivacySettings()
                                            }
                                        )
                                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                        Text(
                                            text = "Page tools",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Compare Pages") },
                                            leadingIcon = { Icon(Icons.Outlined.Compare, null) },
                                            onClick = {
                                                showMoreMenu = false
                                                onOpenPageComparison()
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Clipboard Manager") },
                                            leadingIcon = { Icon(Icons.Outlined.ContentPaste, null) },
                                            onClick = {
                                                showMoreMenu = false
                                                onOpenClipboardManager()
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Image & Reverse Search") },
                                            leadingIcon = { Icon(Icons.Outlined.Image, null) },
                                            onClick = {
                                                showMoreMenu = false
                                                onOpenImageSearch()
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Web Automation") },
                                            leadingIcon = { Icon(Icons.Outlined.AutoAwesomeMotion, null) },
                                            onClick = {
                                                showMoreMenu = false
                                                onOpenAutomation()
                                            },
                                            modifier = Modifier.testTag("home_menu_web_automation")
                                        )
                                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                        Text(
                                            text = "More",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Settings") },
                                            leadingIcon = { Icon(Icons.Outlined.Settings, null) },
                                            onClick = {
                                                showMoreMenu = false
                                                onOpenSettings()
                                            },
                                            modifier = Modifier.testTag("home_settings_button")
                                        )
                                        DropdownMenuItem(
                                            text = { Text("NOVA Diagnostics") },
                                            leadingIcon = { Icon(Icons.Outlined.BugReport, null) },
                                            onClick = {
                                                showMoreMenu = false
                                                onOpenDiagnostics()
                                            }
                                        )
                                    }
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                NovaOrbLogo(size = 26.dp)
                                Text(
                                    text = "NOVA",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 2.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            if (!isIncognito) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    border = BorderStroke(
                                        1.dp,
                                        MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    onClick = onOpenProfiles,
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .size(48.dp)
                                        .testTag("home_profile_switcher")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (activeProfile != null) {
                                            ProfileAvatarBadge(profile = activeProfile, size = 40.dp)
                                        } else {
                                            Icon(
                                                imageVector = Icons.Outlined.Person,
                                                contentDescription = "Switch profile",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Material 3 Search Bar Pill with Compact Search Engine Selector
                    item(key = "home_search") {
                        Spacer(modifier = Modifier.height(if (compactHeight) NovaSpacing.sm else NovaSpacing.lg))
                        NovaSearchBarPill(
                            placeholder = if (isIncognito) "Search privately or type URL" else "Search or type URL",
                            onClick = onOpenSearchFocus,
                            modifier = Modifier
                                .widthIn(max = 680.dp)
                                .fillMaxWidth()
                                .testTag("home_search_bar"),
                            leadingContent = {
                                Box {
                                    IconButton(
                                        onClick = { showEngineMenu = true },
                                        modifier = Modifier
                                            .size(40.dp)
                                            .testTag("search_engine_selector")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Search,
                                            contentDescription = "Search engine: ${settings.searchEngine.label}",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = showEngineMenu,
                                        onDismissRequest = { showEngineMenu = false },
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                                    ) {
                                        SearchEngine.entries.forEach { engine ->
                                            DropdownMenuItem(
                                                text = {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Surface(
                                                            shape = CircleShape,
                                                            color = MaterialTheme.colorScheme.primaryContainer,
                                                            modifier = Modifier.size(24.dp)
                                                        ) {
                                                            Box(contentAlignment = Alignment.Center) {
                                                                Text(
                                                                    text = engine.shortBadge,
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                                                )
                                                            }
                                                        }
                                                        Text(engine.label)
                                                    }
                                                },
                                                trailingIcon = if (engine == settings.searchEngine) {
                                                    {
                                                        Icon(
                                                            Icons.Outlined.Check,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(18.dp),
                                                            tint = MaterialTheme.colorScheme.primary
                                                        )
                                                    }
                                                } else null,
                                                onClick = {
                                                    showEngineMenu = false
                                                    onSelectSearchEngine(engine)
                                                }
                                            )
                                        }
                                    }
                                }
                            },
                            trailingContent = {
                                IconButton(
                                    onClick = onOpenVoiceSearch,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("home_voice_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Mic,
                                        contentDescription = "Voice search",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = onOpenQrScanner,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("home_qr_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.QrCodeScanner,
                                        contentDescription = "Scan QR code",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        )
                    }

                    // Primary browsing actions
                    item(key = "home_quick_actions") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = NovaSpacing.sm),
                            horizontalArrangement = Arrangement.spacedBy(NovaSpacing.sm)
                        ) {
                            PrimaryHomeActionPill(
                                label = "AI Mode",
                                icon = Icons.Outlined.AutoAwesome,
                                iconTint = MaterialTheme.colorScheme.primary,
                                selected = false,
                                onClick = { onOpenFavoriteUrl(AI_MODE_URL, false) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_ai_mode_button")
                            )
                            PrimaryHomeActionPill(
                                label = "Incognito",
                                icon = Icons.Outlined.VisibilityOff,
                                iconTint = if (isIncognito) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                selected = isIncognito,
                                onClick = onOpenIncognitoTab,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_incognito_button")
                            )
                        }
                    }

                    // Quick Access
                    if (settings.showFavorites) {
                        item(key = "home_favorites") {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Spacer(modifier = Modifier.height(if (compactHeight) NovaSpacing.lg else NovaSpacing.xxl))
                                NovaSectionHeader(
                                    title = "Quick Access",
                                    actionLabel = if (showAllFavorites) "Show Less" else "See All",
                                    onAction = { showAllFavorites = !showAllFavorites },
                                    actionModifier = Modifier.testTag("home_quick_access_see_all")
                                )
                                Spacer(modifier = Modifier.height(NovaSpacing.md))
                                if (favorites.isEmpty()) {
                                    Text(
                                        text = "Add your favorite sites for one-tap access.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(bottom = NovaSpacing.sm)
                                    )
                                }

                                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                    val columns = when {
                                        maxWidth >= 760.dp -> 6
                                        maxWidth >= 300.dp -> 5
                                        maxWidth >= 270.dp -> 4
                                        else -> 3
                                    }
                                    val tileHeight = when {
                                        compactHeight && isEditingFavorites -> 96.dp
                                        compactHeight -> 80.dp
                                        isEditingFavorites -> 104.dp
                                        else -> 88.dp
                                    }
                                    val visibleFavorites = if (showAllFavorites) favorites else favorites.take(4)
                                    val rows = remember(visibleFavorites, columns) {
                                        val slots = buildList {
                                            visibleFavorites.forEachIndexed { idx, fav -> add(FavoriteGridSlot.Site(idx, fav)) }
                                            add(FavoriteGridSlot.AddTile)
                                        }
                                        slots.chunked(columns)
                                    }

                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        rows.forEach { rowSlots ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(NovaSpacing.xs)
                                            ) {
                                                rowSlots.forEach { slot ->
                                                    when (slot) {
                                                        is FavoriteGridSlot.Site -> {
                                                            val index = slot.index
                                                            val fav = slot.entity
                                                            val currentFavorites by rememberUpdatedState(favorites)
                                                            var showFavMenu by remember(fav.id) { mutableStateOf(false) }
                                                            var dragOffsetX by remember(fav.id) { mutableFloatStateOf(0f) }

                                                            Box(modifier = Modifier.weight(1f)) {
                                                                FavoriteShortcutItem(
                                                                    favorite = fav,
                                                                    isEditing = isEditingFavorites,
                                                                    canMoveLeft = index > 0,
                                                                    canMoveRight = index < visibleFavorites.lastIndex,
                                                                    onMoveLeft = {
                                                                        if (index > 0) {
                                                                            val mutable = favorites.toMutableList()
                                                                            val item = mutable.removeAt(index)
                                                                            mutable.add(index - 1, item)
                                                                            onReorderFavorites(mutable)
                                                                        }
                                                                    },
                                                                    onMoveRight = {
                                                                        if (index < visibleFavorites.lastIndex) {
                                                                            val mutable = favorites.toMutableList()
                                                                            val item = mutable.removeAt(index)
                                                                            mutable.add(index + 1, item)
                                                                            onReorderFavorites(mutable)
                                                                        }
                                                                    },
                                                                    onDelete = { onDeleteFavorite(fav.id) },
                                                                    onClick = {
                                                                        if (isEditingFavorites) {
                                                                            editingFavorite = fav
                                                                        } else {
                                                                            onOpenFavoriteUrl(fav.url, false)
                                                                        }
                                                                    },
                                                                    onLongClick = { showFavMenu = true },
                                                                    modifier = Modifier
                                                                        .fillMaxWidth()
                                                                        .height(tileHeight)
                                                                        .pointerInput(fav.id, isEditingFavorites) {
                                                                            if (isEditingFavorites) {
                                                                                detectDragGesturesAfterLongPress(
                                                                                    onDragStart = { dragOffsetX = 0f },
                                                                                    onDragCancel = { dragOffsetX = 0f },
                                                                                    onDragEnd = { dragOffsetX = 0f },
                                                                                    onDrag = { change, dragAmount ->
                                                                                        change.consume()
                                                                                        dragOffsetX += dragAmount.x
                                                                                        val liveIndex = currentFavorites.indexOfFirst { it.id == fav.id }
                                                                                        if (liveIndex < 0) return@detectDragGesturesAfterLongPress
                                                                                        if (dragOffsetX > 90f && liveIndex < currentFavorites.lastIndex) {
                                                                                            val mutable = currentFavorites.toMutableList()
                                                                                            val moved = mutable.removeAt(liveIndex)
                                                                                            mutable.add(liveIndex + 1, moved)
                                                                                            onReorderFavorites(mutable)
                                                                                            dragOffsetX = 0f
                                                                                        } else if (dragOffsetX < -90f && liveIndex > 0) {
                                                                                            val mutable = currentFavorites.toMutableList()
                                                                                            val moved = mutable.removeAt(liveIndex)
                                                                                            mutable.add(liveIndex - 1, moved)
                                                                                            onReorderFavorites(mutable)
                                                                                            dragOffsetX = 0f
                                                                                        }
                                                                                    }
                                                                                )
                                                                            }
                                                                        }
                                                                )

                                                                DropdownMenu(
                                                                    expanded = showFavMenu,
                                                                    onDismissRequest = { showFavMenu = false },
                                                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                                                                ) {
                                                                    DropdownMenuItem(
                                                                        text = { Text("Open in new tab") },
                                                                        onClick = {
                                                                            showFavMenu = false
                                                                            onOpenFavoriteUrl(fav.url, false)
                                                                        }
                                                                    )
                                                                    DropdownMenuItem(
                                                                        text = { Text("Open in Incognito") },
                                                                        onClick = {
                                                                            showFavMenu = false
                                                                            onOpenFavoriteUrl(fav.url, true)
                                                                        }
                                                                    )
                                                                    DropdownMenuItem(
                                                                        text = { Text("Edit name & URL") },
                                                                        onClick = {
                                                                            showFavMenu = false
                                                                            editingFavorite = fav
                                                                        }
                                                                    )
                                                                    DropdownMenuItem(
                                                                        text = { Text("Remove") },
                                                                        onClick = {
                                                                            showFavMenu = false
                                                                            onDeleteFavorite(fav.id)
                                                                        }
                                                                    )
                                                                }
                                                            }
                                                        }

                                                        FavoriteGridSlot.AddTile -> {
                                                            Surface(
                                                                shape = MaterialTheme.shapes.medium,
                                                                color = Color.Transparent,
                                                                contentColor = MaterialTheme.colorScheme.onSurface,
                                                                onClick = { showAddFavoriteDialog = true },
                                                                modifier = Modifier
                                                                    .weight(1f)
                                                                    .height(tileHeight)
                                                                    .testTag("add_favorite_button")
                                                            ) {
                                                                Column(
                                                                    modifier = Modifier
                                                                        .fillMaxSize()
                                                                        .padding(horizontal = 6.dp, vertical = 10.dp),
                                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                                    verticalArrangement = Arrangement.Center
                                                                ) {
                                                                    Surface(
                                                                        modifier = Modifier.size(46.dp),
                                                                        shape = CircleShape,
                                                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                                        border = BorderStroke(
                                                                            1.dp,
                                                                            MaterialTheme.colorScheme.outlineVariant
                                                                        )
                                                                    ) {
                                                                        Box(contentAlignment = Alignment.Center) {
                                                                            Icon(
                                                                                imageVector = Icons.Outlined.Add,
                                                                                contentDescription = "Add favorite",
                                                                                tint = MaterialTheme.colorScheme.primary,
                                                                                modifier = Modifier.size(22.dp)
                                                                            )
                                                                        }
                                                                    }
                                                                    Spacer(modifier = Modifier.height(6.dp))
                                                                    Text(
                                                                        text = "Add",
                                                                        style = MaterialTheme.typography.labelMedium,
                                                                        textAlign = TextAlign.Center,
                                                                        maxLines = 1,
                                                                        overflow = TextOverflow.Ellipsis
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                                repeat(columns - rowSlots.size) {
                                                    Spacer(modifier = Modifier.weight(1f))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                }
            }
        }
    }

    if (showAddFavoriteDialog) {
        FavoriteEditorDialog(
            initialTitle = "",
            initialUrl = "https://",
            confirmLabel = "Add Favorite",
            onDismiss = { showAddFavoriteDialog = false },
            onSave = { title, url, color ->
                onAddFavorite(title, url, color)
                showAddFavoriteDialog = false
            }
        )
    }

    editingFavorite?.let { fav ->
        FavoriteEditorDialog(
            initialTitle = fav.title,
            initialUrl = fav.url,
            initialColor = fav.colorHex,
            confirmLabel = "Save Changes",
            onDismiss = { editingFavorite = null },
            onSave = { title, url, color ->
                onUpdateFavorite(fav.copy(title = title, url = url, colorHex = color))
                editingFavorite = null
            }
        )
    }
    }
}

@Composable
private fun PrimaryHomeActionPill(
    label: String,
    icon: ImageVector,
    iconTint: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val compactHeight = LocalConfiguration.current.screenHeightDp < 520
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (selected) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        contentColor = if (selected) {
            MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        border = BorderStroke(
            1.dp,
            if (selected) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
            }
        ),
        tonalElevation = if (selected) NovaElevation.level2 else NovaElevation.level1,
        onClick = onClick,
        modifier = modifier.height(if (compactHeight) 44.dp else ACTION_PILL_HEIGHT)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FavoriteShortcutItem(
    favorite: FavoriteEntity,
    isEditing: Boolean,
    canMoveLeft: Boolean,
    canMoveRight: Boolean,
    onMoveLeft: () -> Unit,
    onMoveRight: () -> Unit,
    onDelete: () -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = NovaElevation.level0,
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Surface(
                    modifier = Modifier.size(46.dp),
                    shape = CircleShape,
                    color = Color(favorite.colorHex)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        val badgeColor = Color(favorite.colorHex)
                        Text(
                            text = favorite.title.take(1).uppercase().ifBlank { "W" },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = contrastOn(badgeColor)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = favorite.title,
                    style = MaterialTheme.typography.labelMedium,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (isEditing) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (canMoveLeft) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = "Move left",
                                modifier = Modifier
                                    .size(16.dp)
                                    .clickable(onClick = onMoveLeft)
                            )
                        }
                        if (canMoveRight) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                contentDescription = "Move right",
                                modifier = Modifier
                                    .size(16.dp)
                                    .clickable(onClick = onMoveRight)
                            )
                        }
                    }
                }
            }

            if (isEditing) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(20.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onDelete),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.error
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Remove favorite",
                            tint = MaterialTheme.colorScheme.onError,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FavoriteEditorDialog(
    initialTitle: String,
    initialUrl: String,
    initialColor: Long = 0xFF0284C7L,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onSave: (String, String, Long) -> Unit
) {
    var title by remember { mutableStateOf(initialTitle) }
    var url by remember { mutableStateOf(initialUrl) }
    val presetColors = listOf(0xFF0284C7L, 0xFF4F46E5L, 0xFF0D9488L, 0xFFEA580CL, 0xFFE11D48L)
    var selectedColor by remember { mutableLongStateOf(initialColor) }

    val candidateUrl = remember(url) {
        val trimmed = url.trim()
        if (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) {
            trimmed
        } else {
            "https://$trimmed"
        }
    }
    val isValidUrl = BrowserUrlUtils.isAllowedWebUrl(candidateUrl) &&
        BrowserUrlUtils.extractDisplayHost(candidateUrl).isNotBlank()

    NovaAlertDialog(
        title = confirmLabel,
        onDismissRequest = onDismiss,
        confirmText = "Save",
        confirmEnabled = isValidUrl,
        onConfirm = {
            val resolvedTitle = title.trim().ifBlank { BrowserUrlUtils.extractDisplayHost(candidateUrl) }
            onSave(resolvedTitle, candidateUrl, selectedColor)
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            NovaTextField(
                value = title,
                onValueChange = { title = it },
                label = "Website Name",
                modifier = Modifier.fillMaxWidth()
            )
            NovaTextField(
                value = url,
                onValueChange = { url = it },
                label = "URL",
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                presetColors.forEach { hex ->
                    Surface(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .clickable { selectedColor = hex },
                        shape = CircleShape,
                        color = Color(hex),
                        border = if (selectedColor == hex) {
                            BorderStroke(2.5.dp, MaterialTheme.colorScheme.onSurface)
                        } else null
                    ) {}
                }
            }
        }
    }
}
