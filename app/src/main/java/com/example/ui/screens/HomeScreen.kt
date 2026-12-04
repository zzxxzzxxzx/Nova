package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesomeMotion
import androidx.compose.material.icons.outlined.BookmarkBorder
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
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.QrCodeScanner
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.browser.BrowserUrlUtils
import com.example.data.db.BookmarkEntity
import com.example.data.db.BrowserProfileEntity
import com.example.data.db.FavoriteEntity
import com.example.data.db.HistoryEntity
import com.example.data.settings.BrowserSettings
import com.example.data.settings.QuickLinkItem
import com.example.data.settings.SearchEngine
import com.example.ui.components.NovaAlertDialog
import com.example.ui.components.NovaFab
import com.example.ui.components.NovaNavDestination
import com.example.ui.components.NovaNavigationBar
import com.example.ui.components.NovaSearchBarPill
import com.example.ui.components.NovaSegmentedControl
import com.example.ui.components.NovaTextField
import com.example.ui.components.NovaTonalIconButton
import com.example.ui.theme.LocalNovaGlass
import com.example.ui.theme.NovaChromeTokens
import com.example.ui.theme.NovaContentMaxWidth
import com.example.ui.theme.NovaElevation
import com.example.ui.theme.NovaOrbLogo
import com.example.ui.theme.NovaSpacing
import com.example.ui.theme.OledPrivateBackground
import com.example.ui.theme.contrastOn
import com.example.ui.wallpaper.HomepageWallpaperCanvas
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val ACTION_PILL_HEIGHT = 50.dp
private val QUICK_TILE_HEIGHT = 76.dp

private sealed interface FavoriteGridSlot {
    data class Site(val index: Int, val entity: FavoriteEntity) : FavoriteGridSlot
    data object AddTile : FavoriteGridSlot
}

private enum class HomeRecentsTab(val label: String) {
    RECENT("Recent"),
    BOOKMARKS("Bookmarks")
}

@Composable
private fun FeatureDiscoveryAction(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier.padding(vertical = NovaSpacing.sm, horizontal = NovaSpacing.xs),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(NovaSpacing.xs)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1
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
    onDismissFeatureDiscovery: () -> Unit = {},
    onOpenClipboardManager: () -> Unit = {},
    onOpenPageComparison: () -> Unit = {},
    onOpenImageSearch: () -> Unit = {},
    onOpenAutomation: () -> Unit = {},
    recentHistory: List<HistoryEntity> = emptyList(),
    bookmarks: List<BookmarkEntity> = emptyList()
) {
    val glass = LocalNovaGlass.current
    val compactHeight = LocalConfiguration.current.screenHeightDp < 520
    var showMoreMenu by remember { mutableStateOf(false) }
    var showEngineMenu by remember { mutableStateOf(false) }
    var showAddFavoriteDialog by remember { mutableStateOf(false) }
    var editingFavorite by remember { mutableStateOf<FavoriteEntity?>(null) }
    var selectedRecentsTabIndex by remember { mutableIntStateOf(0) }

    val totalBlocked = settings.totalAdsBlocked + settings.totalTrackersBlocked
    val greeting = remember(isIncognito) {
        if (isIncognito) {
            "Private Session"
        } else {
            when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
                in 5..11 -> "Good morning"
                in 12..16 -> "Good afternoon"
                else -> "Good evening"
            }
        }
    }
    val dateLabel = remember {
        SimpleDateFormat("EEEE, MMM d", Locale.getDefault()).format(Date())
    }

    val deduplicatedRecent = remember(recentHistory) {
        recentHistory.distinctBy { it.url }.take(4)
    }
    val topBookmarks = remember(bookmarks) {
        bookmarks.take(4)
    }
    val showRecentsSection = !isIncognito && (deduplicatedRecent.isNotEmpty() || topBookmarks.isNotEmpty())
    val activeRecentsTab = if (selectedRecentsTabIndex == 1 || deduplicatedRecent.isEmpty()) {
        if (topBookmarks.isNotEmpty() && (selectedRecentsTabIndex == 1 || deduplicatedRecent.isEmpty())) {
            HomeRecentsTab.BOOKMARKS
        } else {
            HomeRecentsTab.RECENT
        }
    } else {
        HomeRecentsTab.RECENT
    }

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
                id = "bookmarks",
                label = "Bookmarks",
                selectedIcon = Icons.Filled.Bookmarks,
                unselectedIcon = Icons.Outlined.Bookmarks,
                testTag = "bottom_nav_bookmarks"
            ),
            NovaNavDestination(
                id = "reading",
                label = "Reading",
                selectedIcon = Icons.AutoMirrored.Filled.MenuBook,
                unselectedIcon = Icons.AutoMirrored.Outlined.MenuBook,
                testTag = "bottom_nav_reading_list"
            ),
            NovaNavDestination(
                id = "tabs",
                label = "Tabs",
                selectedIcon = Icons.Filled.Layers,
                unselectedIcon = Icons.Outlined.Layers,
                badgeCount = tabCount,
                testTag = "bottom_nav_all_tabs"
            )
        )
    }

    val orderedQuickLinks = remember(settings.enabledQuickLinks) {
        QuickLinkItem.entries.filter { it in settings.enabledQuickLinks }
    }

    val wallpaperTextShadow = remember(glass.isDark) {
        if (glass.isDark) {
            Shadow(
                color = Color(0x99000000),
                offset = Offset(0f, 1.5f),
                blurRadius = 4f
            )
        } else null
    }

    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val drawerPullThresholdPx = with(density) { NovaChromeTokens.SwipeDrawerThreshold.toPx() }
    val currentOnOpenTabOverview by rememberUpdatedState(onOpenTabOverview)

    Box(modifier = Modifier.fillMaxSize()) {
        if (isIncognito) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(OledPrivateBackground)
            )
        } else {
            HomepageWallpaperCanvas(
                settings = settings,
                isIncognito = false,
                modifier = Modifier.fillMaxSize()
            )
        }

        Scaffold(
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onBackground,
            contentWindowInsets = WindowInsets.statusBars,
            bottomBar = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // NOVA UI 3.0 Bottom-Anchored Search & New Tab Thumb Dock
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.88f)
                                    )
                                )
                            )
                            .padding(
                                start = NovaSpacing.lg,
                                end = NovaSpacing.lg,
                                top = NovaSpacing.xs,
                                bottom = NovaSpacing.sm
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        var dockPullY by remember { mutableFloatStateOf(0f) }
                        var dockHapticSent by remember { mutableStateOf(false) }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 720.dp)
                                .pointerInput(Unit) {
                                    detectVerticalDragGestures(
                                        onDragStart = {
                                            dockPullY = 0f
                                            dockHapticSent = false
                                        },
                                        onDragCancel = {
                                            dockPullY = 0f
                                            dockHapticSent = false
                                        },
                                        onDragEnd = {
                                            if (dockPullY <= -drawerPullThresholdPx) {
                                                currentOnOpenTabOverview()
                                            }
                                            dockPullY = 0f
                                            dockHapticSent = false
                                        },
                                        onVerticalDrag = { _, dragAmount ->
                                            dockPullY += dragAmount
                                            if (dockPullY <= -drawerPullThresholdPx && !dockHapticSent) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                dockHapticSent = true
                                            }
                                        }
                                    )
                                },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(NovaSpacing.sm)
                        ) {
                            NovaSearchBarPill(
                                placeholder = if (isIncognito) "Search privately or type URL" else "Search or type URL",
                                onClick = onOpenSearchFocus,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_search_bar"),
                                leadingContent = {
                                    Box {
                                        Surface(
                                            modifier = Modifier
                                                .defaultMinSize(minHeight = 40.dp)
                                                .clip(CircleShape)
                                                .clickable { showEngineMenu = true }
                                                .testTag("search_engine_selector"),
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primaryContainer
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(
                                                    text = settings.searchEngine.shortBadge,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                                )
                                                Icon(
                                                    imageVector = Icons.Outlined.KeyboardArrowDown,
                                                    contentDescription = "Select search engine: ${settings.searchEngine.label}",
                                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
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
                                }
                            )

                            NovaFab(
                                icon = Icons.Outlined.Add,
                                contentDescription = "New Tab",
                                onClick = onCreateNewTab,
                                modifier = Modifier.testTag("bottom_nav_new_tab")
                            )
                        }
                    }

                    NovaNavigationBar(
                        destinations = navDestinations,
                        selectedId = "home",
                        onSelect = { dest ->
                            when (dest.id) {
                                "bookmarks" -> onOpenBookmarks()
                                "reading" -> onOpenReadingList()
                                "tabs" -> onOpenTabOverview()
                                else -> Unit
                            }
                        },
                        modifier = Modifier.testTag("home_bottom_nav")
                    )
                }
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
                        start = NovaSpacing.xl,
                        end = NovaSpacing.xl,
                        top = NovaSpacing.md,
                        bottom = NovaSpacing.xl
                    ),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Material 3 Top Utility Header
                    item(key = "home_header") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(NovaSpacing.sm),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                NovaTonalIconButton(
                                    icon = if (isEditingFavorites) Icons.Outlined.Check else Icons.Outlined.Edit,
                                    contentDescription = "Edit homepage shortcuts",
                                    onClick = onToggleEditFavorites,
                                    containerColor = if (isEditingFavorites) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    },
                                    contentColor = if (isEditingFavorites) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    modifier = Modifier.testTag("home_edit_button")
                                )
                                Box {
                                    NovaTonalIconButton(
                                        icon = Icons.Outlined.MoreVert,
                                        contentDescription = "More options",
                                        onClick = { showMoreMenu = true },
                                        modifier = Modifier.testTag("home_more_button")
                                    )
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
                                            text = { Text("History") },
                                            leadingIcon = { Icon(Icons.Outlined.History, null) },
                                            onClick = {
                                                showMoreMenu = false
                                                onOpenHistory()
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
                                            text = "Support",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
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
                                horizontalArrangement = Arrangement.spacedBy(NovaSpacing.sm),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (!isIncognito && activeProfile != null) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        border = BorderStroke(
                                            1.dp,
                                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                                        ),
                                        onClick = onOpenProfiles,
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 44.dp)
                                            .testTag("home_profile_switcher")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = NovaSpacing.md, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            ProfileAvatarBadge(profile = activeProfile, size = 22.dp)
                                            Text(
                                                text = activeProfile.name,
                                                style = MaterialTheme.typography.labelLarge,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.widthIn(max = 72.dp)
                                            )
                                        }
                                    }
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    border = BorderStroke(
                                        1.dp,
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                                    ),
                                    onClick = onOpenSecurityDashboard,
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 44.dp)
                                        .testTag("home_shield_badge")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Shield,
                                            contentDescription = "Blocked trackers and ads",
                                            tint = if (settings.adBlockerEnabled) {
                                                glass.successColor
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = totalBlocked.toString(),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1
                                        )
                                    }
                                }

                                NovaTonalIconButton(
                                    icon = Icons.Outlined.Settings,
                                    contentDescription = "Settings",
                                    onClick = onOpenSettings,
                                    modifier = Modifier.testTag("home_settings_button")
                                )
                            }
                        }
                    }

                    // Brand Identity & Concise Greeting
                    item(key = "home_brand") {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Spacer(modifier = Modifier.height(if (compactHeight) NovaSpacing.sm else if (glass.compactMode) 16.dp else 22.dp))
                            if (compactHeight) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(NovaSpacing.sm),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    NovaOrbLogo(size = 40.dp)
                                    Column {
                                        Text(
                                            text = "NOVA",
                                            style = MaterialTheme.typography.titleLarge.copy(
                                                letterSpacing = 3.sp,
                                                shadow = wallpaperTextShadow
                                            ),
                                            color = MaterialTheme.colorScheme.onBackground
                                        )
                                        if (settings.showGreeting) {
                                            Text(
                                                text = greeting,
                                                style = MaterialTheme.typography.labelMedium.copy(shadow = wallpaperTextShadow),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            } else {
                                NovaOrbLogo(size = if (glass.compactMode) 56.dp else 64.dp)
                                Spacer(modifier = Modifier.height(NovaSpacing.md))
                                Text(
                                    text = "NOVA",
                                    style = MaterialTheme.typography.displayMedium.copy(
                                        letterSpacing = 5.sp,
                                        shadow = wallpaperTextShadow
                                    ),
                                    color = MaterialTheme.colorScheme.onBackground,
                                    textAlign = TextAlign.Center
                                )

                                if (settings.showGreeting) {
                                    Spacer(modifier = Modifier.height(NovaSpacing.xs))
                                    Text(
                                        text = greeting,
                                        style = MaterialTheme.typography.titleLarge.copy(shadow = wallpaperTextShadow),
                                        color = MaterialTheme.colorScheme.onBackground,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }

                            if (settings.showDateAndProtection) {
                                Spacer(modifier = Modifier.height(NovaSpacing.xs))
                                val protectionText = when {
                                    isIncognito -> "Isolated cookies & storage • No history saved"
                                    settings.adBlockerEnabled && settings.safeBrowsingEnabled -> "$dateLabel • Shield Active"
                                    else -> "$dateLabel • Standard Mode"
                                }
                                Text(
                                    text = protectionText,
                                    style = MaterialTheme.typography.bodyMedium.copy(shadow = wallpaperTextShadow),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }

                            Spacer(modifier = Modifier.height(if (compactHeight) NovaSpacing.sm else NovaSpacing.md))
                        }
                    }

                    // Primary Mode Pills & Quick Links
                    item(key = "home_quick_actions") {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Spacer(modifier = Modifier.height(NovaSpacing.md))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(NovaSpacing.md)
                            ) {
                                PrimaryHomeActionPill(
                                    label = "Wallpaper Studio",
                                    icon = Icons.Outlined.Palette,
                                    iconTint = MaterialTheme.colorScheme.primary,
                                    selected = false,
                                    onClick = onOpenWallpaperStudio,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("home_wallpaper_studio_button")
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

                            if (settings.showQuickLinks && orderedQuickLinks.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(NovaSpacing.md))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    orderedQuickLinks.forEach { item ->
                                        val (icon, action) = when (item) {
                                            QuickLinkItem.BOOKMARKS -> Icons.Outlined.Bookmarks to onOpenBookmarks
                                            QuickLinkItem.HISTORY -> Icons.Outlined.History to onOpenHistory
                                            QuickLinkItem.ADBLOCK -> Icons.Outlined.Shield to onOpenSecurityDashboard
                                            QuickLinkItem.SETTINGS -> Icons.Outlined.Settings to onOpenSettings
                                        }
                                        QuickLinkTile(
                                            label = item.label,
                                            icon = icon,
                                            onClick = action,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("quick_link_${item.name.lowercase()}")
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (!isIncognito && settings.showFeatureDiscovery) {
                        item(key = "home_feature_discovery") {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Spacer(modifier = Modifier.height(NovaSpacing.md))
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                    border = BorderStroke(
                                        1.dp,
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                                    ),
                                    tonalElevation = 2.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("home_feature_discovery_card")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(NovaSpacing.md),
                                        verticalArrangement = Arrangement.spacedBy(NovaSpacing.sm)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Explore your privacy tools",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            TextButton(
                                                onClick = onDismissFeatureDiscovery,
                                                modifier = Modifier.testTag("home_feature_discovery_dismiss")
                                            ) {
                                                Text("Hide")
                                            }
                                        }
                                        if (!compactHeight) {
                                            Text(
                                                text = "Keep spaces separate with profiles, review built-in protections, or browse privately.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(NovaSpacing.xs)
                                        ) {
                                            FeatureDiscoveryAction(
                                                label = "Profiles",
                                                icon = Icons.Filled.Layers,
                                                onClick = onOpenProfiles,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("home_discover_profiles")
                                            )
                                            FeatureDiscoveryAction(
                                                label = "Protection",
                                                icon = Icons.Outlined.Shield,
                                                onClick = onOpenPrivacySettings,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("home_discover_privacy")
                                            )
                                            FeatureDiscoveryAction(
                                                label = "Private",
                                                icon = Icons.Outlined.VisibilityOff,
                                                onClick = onOpenIncognitoTab,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("home_discover_private")
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Favorites Grid
                    if (settings.showFavorites) {
                        item(key = "home_favorites") {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Spacer(modifier = Modifier.height(NovaSpacing.xl))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Favorites",
                                        style = MaterialTheme.typography.titleMedium.copy(shadow = wallpaperTextShadow),
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    TextButton(
                                        onClick = onToggleEditFavorites,
                                        modifier = Modifier.testTag("home_favorites_customize")
                                    ) {
                                        Text(if (isEditingFavorites) "Done" else "Customize")
                                    }
                                }
                                Spacer(modifier = Modifier.height(NovaSpacing.xs))

                                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                    val columns = when {
                                        maxWidth >= 760.dp -> 6
                                        maxWidth >= 560.dp -> 5
                                        maxWidth >= 300.dp -> 4
                                        else -> 3
                                    }
                                    val tileHeight = when {
                                        compactHeight && isEditingFavorites -> 96.dp
                                        compactHeight -> 82.dp
                                        isEditingFavorites -> 108.dp
                                        else -> 94.dp
                                    }
                                    val rows = remember(favorites, columns) {
                                        val slots = buildList {
                                            favorites.forEachIndexed { idx, fav -> add(FavoriteGridSlot.Site(idx, fav)) }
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
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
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
                                                                    canMoveRight = index < favorites.lastIndex,
                                                                    onMoveLeft = {
                                                                        if (index > 0) {
                                                                            val mutable = favorites.toMutableList()
                                                                            val item = mutable.removeAt(index)
                                                                            mutable.add(index - 1, item)
                                                                            onReorderFavorites(mutable)
                                                                        }
                                                                    },
                                                                    onMoveRight = {
                                                                        if (index < favorites.lastIndex) {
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
                                                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                                                contentColor = MaterialTheme.colorScheme.onSurface,
                                                                border = BorderStroke(
                                                                    1.dp,
                                                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                                                                ),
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
                                                                        modifier = Modifier.size(40.dp),
                                                                        shape = CircleShape,
                                                                        color = MaterialTheme.colorScheme.primaryContainer
                                                                    ) {
                                                                        Box(contentAlignment = Alignment.Center) {
                                                                            Icon(
                                                                                imageVector = Icons.Outlined.Add,
                                                                                contentDescription = "Add favorite",
                                                                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                                                modifier = Modifier.size(20.dp)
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

                    // Recently Visited & Saved Bookmarks Organization (Normal Profiles)
                    if (showRecentsSection) {
                        item(key = "home_recents_and_bookmarks") {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Spacer(modifier = Modifier.height(NovaSpacing.xl))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (activeRecentsTab == HomeRecentsTab.RECENT) "Recently Visited" else "Saved Bookmarks",
                                        style = MaterialTheme.typography.titleMedium.copy(shadow = wallpaperTextShadow),
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    TextButton(
                                        onClick = {
                                            if (activeRecentsTab == HomeRecentsTab.RECENT) {
                                                onOpenHistory()
                                            } else {
                                                onOpenBookmarks()
                                            }
                                        },
                                        modifier = Modifier.testTag("home_recents_view_all")
                                    ) {
                                        Text("View all")
                                    }
                                }

                                if (deduplicatedRecent.isNotEmpty() && topBookmarks.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(NovaSpacing.xs))
                                    NovaSegmentedControl(
                                        options = HomeRecentsTab.entries,
                                        selectedOption = activeRecentsTab,
                                        onOptionSelected = { tab ->
                                            selectedRecentsTabIndex = tab.ordinal
                                        },
                                        labelProvider = { it.label },
                                        iconProvider = {
                                            when (it) {
                                                HomeRecentsTab.RECENT -> Icons.Outlined.History
                                                HomeRecentsTab.BOOKMARKS -> Icons.Outlined.BookmarkBorder
                                            }
                                        }
                                    )
                                }

                                Spacer(modifier = Modifier.height(NovaSpacing.sm))

                                Surface(
                                    shape = MaterialTheme.shapes.large,
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(
                                        1.dp,
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                                    ),
                                    tonalElevation = NovaElevation.level1,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("home_recents_card")
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        if (activeRecentsTab == HomeRecentsTab.RECENT) {
                                            deduplicatedRecent.forEachIndexed { idx, entry ->
                                                HomeSavedLinkRow(
                                                    title = entry.title.ifBlank { BrowserUrlUtils.extractDisplayHost(entry.url) },
                                                    url = entry.url,
                                                    icon = Icons.Outlined.History,
                                                    onClick = { onOpenFavoriteUrl(entry.url, false) }
                                                )
                                                if (idx < deduplicatedRecent.lastIndex) {
                                                    HorizontalDivider(
                                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                                        modifier = Modifier.padding(horizontal = NovaSpacing.lg)
                                                    )
                                                }
                                            }
                                        } else {
                                            topBookmarks.forEachIndexed { idx, entry ->
                                                HomeSavedLinkRow(
                                                    title = entry.title.ifBlank { BrowserUrlUtils.extractDisplayHost(entry.url) },
                                                    url = entry.url,
                                                    icon = Icons.Outlined.Bookmarks,
                                                    onClick = { onOpenFavoriteUrl(entry.url, false) }
                                                )
                                                if (idx < topBookmarks.lastIndex) {
                                                    HorizontalDivider(
                                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                                        modifier = Modifier.padding(horizontal = NovaSpacing.lg)
                                                    )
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

@Composable
private fun HomeSavedLinkRow(
    title: String,
    url: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    val host = remember(url) { BrowserUrlUtils.extractDisplayHost(url).ifBlank { url } }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 54.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = NovaSpacing.lg, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.size(34.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(NovaSpacing.md))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = host,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(NovaSpacing.sm))
        Icon(
            imageVector = Icons.Outlined.Public,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp)
        )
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

@Composable
private fun QuickLinkTile(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val compactHeight = LocalConfiguration.current.screenHeightDp < 520
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        tonalElevation = NovaElevation.level1,
        onClick = onClick,
        modifier = modifier.height(if (compactHeight) 64.dp else QUICK_TILE_HEIGHT)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                textAlign = TextAlign.Center,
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
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        tonalElevation = NovaElevation.level1,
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
                    modifier = Modifier.size(40.dp),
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
