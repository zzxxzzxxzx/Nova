package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.MenuBook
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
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
import com.example.ui.components.NovaSearchBarPill
import com.example.ui.components.NovaSegmentedControl
import com.example.ui.components.NovaTextField
import com.example.ui.components.NovaTonalIconButton
import com.example.ui.theme.LocalNovaGlass
import com.example.ui.theme.NovaElevation
import com.example.ui.theme.NovaOrbLogo
import com.example.ui.theme.NovaSpacing
import com.example.ui.theme.contrastOn
import com.example.ui.wallpaper.HomepageWallpaperCanvas
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val THUMB_PILL_HEIGHT = 48.dp

private enum class HomeRecentsTab(val label: String) {
    RECENT("Recent"),
    BOOKMARKS("Bookmarks")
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
    onOpenClipboardManager: () -> Unit = {},
    onOpenPageComparison: () -> Unit = {},
    onOpenImageSearch: () -> Unit = {},
    onOpenAutomation: () -> Unit = {},
    recentHistory: List<HistoryEntity> = emptyList(),
    bookmarks: List<BookmarkEntity> = emptyList()
) {
    val glass = LocalNovaGlass.current
    val haptic = LocalHapticFeedback.current
    val swipeUpThresholdPx = with(LocalDensity.current) { 36.dp.toPx() }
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
        recentHistory.distinctBy { it.url }.take(2)
    }
    val topBookmarks = remember(bookmarks) {
        bookmarks.take(2)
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

    Box(modifier = Modifier.fillMaxSize()) {
        HomepageWallpaperCanvas(
            settings = settings,
            isIncognito = isIncognito,
            modifier = Modifier.fillMaxSize()
        )

        Scaffold(
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onBackground,
            contentWindowInsets = WindowInsets.safeDrawing
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .imePadding(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Upper/Mid Scrollable Canvas (never clips on compact w320dp-h640dp or landscape)
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .widthIn(max = 640.dp),
                    contentPadding = PaddingValues(
                        start = NovaSpacing.lg,
                        end = NovaSpacing.lg,
                        top = NovaSpacing.sm,
                        bottom = NovaSpacing.md
                    ),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Top Utility Header
                    item(key = "home_header") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(NovaSpacing.xs),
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
                                        DropdownMenuItem(
                                            text = { Text("New Tab") },
                                            leadingIcon = { Icon(Icons.Outlined.Add, null) },
                                            onClick = {
                                                showMoreMenu = false
                                                onCreateNewTab()
                                            }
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
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(NovaSpacing.xs, Alignment.End),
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
                                            .weight(1f, fill = false)
                                            .defaultMinSize(minHeight = 48.dp)
                                            .minimumInteractiveComponentSize()
                                            .testTag("home_profile_switcher")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = NovaSpacing.sm, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            ProfileAvatarBadge(profile = activeProfile, size = 18.dp)
                                            Text(
                                                text = activeProfile.name,
                                                style = MaterialTheme.typography.labelLarge,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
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
                                        .defaultMinSize(minHeight = 48.dp)
                                        .minimumInteractiveComponentSize()
                                        .testTag("home_shield_badge")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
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
                            Spacer(modifier = Modifier.height(if (glass.compactMode) 10.dp else 18.dp))
                            NovaOrbLogo(size = if (glass.compactMode) 48.dp else 56.dp)
                            Spacer(modifier = Modifier.height(NovaSpacing.sm))
                            Text(
                                text = "NOVA",
                                style = MaterialTheme.typography.displaySmall.copy(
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
                                    style = MaterialTheme.typography.titleMedium.copy(shadow = wallpaperTextShadow),
                                    color = MaterialTheme.colorScheme.onBackground,
                                    textAlign = TextAlign.Center
                                )
                            }

                            if (settings.showDateAndProtection) {
                                Spacer(modifier = Modifier.height(2.dp))
                                val protectionText = when {
                                    isIncognito -> "Isolated cookies & storage • No history saved"
                                    settings.adBlockerEnabled && settings.safeBrowsingEnabled -> "$dateLabel • Shield Active"
                                    else -> "$dateLabel • Standard Mode"
                                }
                                Text(
                                    text = protectionText,
                                    style = MaterialTheme.typography.bodySmall.copy(shadow = wallpaperTextShadow),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }

                            Spacer(modifier = Modifier.height(NovaSpacing.lg))
                        }
                    }

                    // Horizontal Pinned Favorites Strip
                    if (settings.showFavorites) {
                        item(key = "home_favorites_strip") {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Pinned Favorites",
                                        style = MaterialTheme.typography.titleMedium.copy(shadow = wallpaperTextShadow),
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    TextButton(
                                        onClick = onToggleEditFavorites,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("home_favorites_customize")
                                    ) {
                                        Text(if (isEditingFavorites) "Done" else "Customize")
                                    }
                                }
                                Spacer(modifier = Modifier.height(NovaSpacing.xs))

                                LazyRow(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("home_pinned_favorites_strip"),
                                    horizontalArrangement = Arrangement.spacedBy(NovaSpacing.sm),
                                    contentPadding = PaddingValues(vertical = NovaSpacing.xs)
                                ) {
                                    itemsIndexed(favorites, key = { _, fav -> fav.id }) { index, fav ->
                                        val currentFavorites by rememberUpdatedState(favorites)
                                        var showFavMenu by remember(fav.id) { mutableStateOf(false) }
                                        var dragOffsetX by remember(fav.id) { mutableFloatStateOf(0f) }

                                        Box {
                                            FavoriteShortcutChip(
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
                                                    .width(if (isEditingFavorites) 116.dp else 88.dp)
                                                    .defaultMinSize(minHeight = if (isEditingFavorites) 128.dp else 88.dp)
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
                                                                    if (dragOffsetX > 72f && liveIndex < currentFavorites.lastIndex) {
                                                                        val mutable = currentFavorites.toMutableList()
                                                                        val moved = mutable.removeAt(liveIndex)
                                                                        mutable.add(liveIndex + 1, moved)
                                                                        onReorderFavorites(mutable)
                                                                        dragOffsetX = 0f
                                                                    } else if (dragOffsetX < -72f && liveIndex > 0) {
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

                                    item(key = "add_favorite_tile") {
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
                                                .width(84.dp)
                                                .defaultMinSize(minHeight = if (isEditingFavorites) 128.dp else 88.dp)
                                                .minimumInteractiveComponentSize()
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
                                                    modifier = Modifier.size(36.dp),
                                                    shape = CircleShape,
                                                    color = MaterialTheme.colorScheme.primaryContainer
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Icon(
                                                            imageVector = Icons.Outlined.Add,
                                                            contentDescription = "Add favorite",
                                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                            modifier = Modifier.size(18.dp)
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
                        }
                    }

                    // Compact "Continue Browsing" Card (Normal mode when recent history/bookmarks exist)
                    if (showRecentsSection) {
                        item(key = "home_continue_browsing") {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Spacer(modifier = Modifier.height(NovaSpacing.md))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Continue Browsing",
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
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("home_recents_view_all")
                                    ) {
                                        Text("View all")
                                    }
                                }

                                if (deduplicatedRecent.isNotEmpty() && topBookmarks.isNotEmpty()) {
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
                                    Spacer(modifier = Modifier.height(NovaSpacing.sm))
                                }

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
                                        .testTag("home_continue_browsing_card")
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

                    // Optional User-Configured Quick Links Strip
                    if (settings.showQuickLinks && orderedQuickLinks.isNotEmpty()) {
                        item(key = "home_quick_links") {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Spacer(modifier = Modifier.height(NovaSpacing.md))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(NovaSpacing.sm)
                                ) {
                                    orderedQuickLinks.forEach { item ->
                                        val (icon, action) = when (item) {
                                            QuickLinkItem.BOOKMARKS -> Icons.Outlined.Bookmarks to onOpenBookmarks
                                            QuickLinkItem.HISTORY -> Icons.Outlined.History to onOpenHistory
                                            QuickLinkItem.ADBLOCK -> Icons.Outlined.Shield to onOpenSecurityDashboard
                                            QuickLinkItem.SETTINGS -> Icons.Outlined.Settings to onOpenSettings
                                        }
                                        QuickLinkCompactPill(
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
                }

                // Lower Thumb Zone: Quick-Action Row + Search Input & Engine Pill (anchored above IME)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                        .padding(
                            start = NovaSpacing.lg,
                            end = NovaSpacing.lg,
                            top = NovaSpacing.xs,
                            bottom = NovaSpacing.md
                        )
                        .pointerInput(swipeUpThresholdPx) {
                            var accumulatedUp = 0f
                            var triggered = false
                            detectVerticalDragGestures(
                                onDragStart = {
                                    accumulatedUp = 0f
                                    triggered = false
                                },
                                onDragCancel = {
                                    accumulatedUp = 0f
                                    triggered = false
                                },
                                onDragEnd = {
                                    accumulatedUp = 0f
                                    triggered = false
                                },
                                onVerticalDrag = { _, dragAmount ->
                                    if (!triggered) {
                                        accumulatedUp += dragAmount
                                        if (accumulatedUp <= -swipeUpThresholdPx) {
                                            triggered = true
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onOpenTabOverview()
                                        }
                                    }
                                }
                            )
                        },
                    verticalArrangement = Arrangement.spacedBy(NovaSpacing.sm)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(NovaSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ThumbZoneActionPill(
                            label = "Tabs ($tabCount)",
                            icon = Icons.Outlined.Layers,
                            iconTint = MaterialTheme.colorScheme.primary,
                            selected = false,
                            onClick = onOpenTabOverview,
                            modifier = Modifier.testTag("home_tabs_button")
                        )
                        ThumbZoneActionPill(
                            label = "Incognito",
                            icon = Icons.Outlined.VisibilityOff,
                            iconTint = if (isIncognito) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            selected = isIncognito,
                            onClick = onOpenIncognitoTab,
                            modifier = Modifier.testTag("home_incognito_button")
                        )
                        ThumbZoneActionPill(
                            label = "Wallpaper Studio",
                            icon = Icons.Outlined.Palette,
                            iconTint = MaterialTheme.colorScheme.primary,
                            selected = false,
                            onClick = onOpenWallpaperStudio,
                            modifier = Modifier.testTag("home_wallpaper_studio_button")
                        )
                        ThumbZoneActionPill(
                            label = "Bookmarks",
                            icon = Icons.Outlined.Bookmarks,
                            iconTint = MaterialTheme.colorScheme.primary,
                            selected = false,
                            onClick = onOpenBookmarks,
                            modifier = Modifier.testTag("home_bookmarks_button")
                        )
                    }

                    NovaSearchBarPill(
                        placeholder = if (isIncognito) "Search privately or type URL" else "Search or type URL",
                        onClick = onOpenSearchFocus,
                        modifier = Modifier.testTag("home_search_bar"),
                        leadingContent = {
                            Box {
                                Surface(
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .minimumInteractiveComponentSize()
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
            .defaultMinSize(minHeight = 52.dp)
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .padding(horizontal = NovaSpacing.lg, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.size(32.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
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
private fun ThumbZoneActionPill(
    label: String,
    icon: ImageVector,
    iconTint: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = CircleShape,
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
                MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
            }
        ),
        tonalElevation = if (selected) NovaElevation.level2 else NovaElevation.level1,
        onClick = onClick,
        modifier = modifier
            .defaultMinSize(minHeight = THUMB_PILL_HEIGHT)
            .minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = NovaSpacing.md, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(18.dp)
            )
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
private fun QuickLinkCompactPill(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        tonalElevation = NovaElevation.level1,
        onClick = onClick,
        modifier = modifier
            .defaultMinSize(minHeight = 52.dp)
            .minimumInteractiveComponentSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FavoriteShortcutChip(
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
            .minimumInteractiveComponentSize()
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
                    modifier = Modifier.size(36.dp),
                    shape = CircleShape,
                    color = Color(favorite.colorHex)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        val badgeColor = Color(favorite.colorHex)
                        Text(
                            text = favorite.title.take(1).uppercase().ifBlank { "W" },
                            style = MaterialTheme.typography.titleSmall,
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
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (canMoveLeft) {
                            IconButton(
                                onClick = onMoveLeft,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                    contentDescription = "Move left",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        if (canMoveRight) {
                            IconButton(
                                onClick = onMoveRight,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                    contentDescription = "Move right",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (isEditing) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(48.dp)
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable(onClick = onDelete),
                    contentAlignment = Alignment.TopEnd
                ) {
                    Surface(
                        modifier = Modifier
                            .padding(6.dp)
                            .size(22.dp),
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                presetColors.forEach { hex ->
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable { selectedColor = hex },
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            modifier = Modifier.size(30.dp),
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
}
