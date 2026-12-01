package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.MenuBook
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
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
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
import com.example.data.settings.QuickLinkItem
import com.example.data.settings.SearchEngine
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GlassIconButton
import com.example.ui.theme.LocalNovaGlass
import com.example.ui.theme.NovaOrbLogo
import com.example.ui.theme.contrastOn
import com.example.ui.theme.novaOutlinedTextFieldColors
import com.example.ui.wallpaper.HomepageWallpaperCanvas
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val TOP_CONTROL_SIZE = 46.dp
private val ACTION_PILL_HEIGHT = 52.dp
private val QUICK_TILE_HEIGHT = 76.dp

private sealed interface FavoriteGridSlot {
    data class Site(val index: Int, val entity: FavoriteEntity) : FavoriteGridSlot
    data object AddTile : FavoriteGridSlot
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
    onOpenAutomation: () -> Unit = {}
) {
    val glass = LocalNovaGlass.current
    val scrollState = rememberScrollState()
    var showMoreMenu by remember { mutableStateOf(false) }
    var showEngineMenu by remember { mutableStateOf(false) }
    var showAddFavoriteDialog by remember { mutableStateOf(false) }
    var editingFavorite by remember { mutableStateOf<FavoriteEntity?>(null) }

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

    Box(modifier = Modifier.fillMaxSize()) {
        HomepageWallpaperCanvas(
            settings = settings,
            isIncognito = isIncognito,
            modifier = Modifier.fillMaxSize()
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp)
                .widthIn(max = 620.dp)
                .align(Alignment.TopCenter),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            // Symmetrical Top Bar: uniform 46.dp height controls on left & right
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassIconButton(
                        icon = if (isEditingFavorites) Icons.Outlined.Check else Icons.Outlined.Edit,
                        contentDescription = "Edit homepage shortcuts",
                        onClick = onToggleEditFavorites,
                        size = TOP_CONTROL_SIZE,
                        tint = if (isEditingFavorites) glass.accent else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.testTag("home_edit_button")
                    )
                    Box {
                        GlassIconButton(
                            icon = Icons.Outlined.MoreVert,
                            contentDescription = "More options",
                            onClick = { showMoreMenu = true },
                            size = TOP_CONTROL_SIZE,
                            modifier = Modifier.testTag("home_more_button")
                        )
                        DropdownMenu(
                            expanded = showMoreMenu,
                            onDismissRequest = { showMoreMenu = false }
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!isIncognito && activeProfile != null) {
                        GlassCard(
                            shape = CircleShape,
                            elevated = true,
                            onClick = onOpenProfiles,
                            modifier = Modifier
                                .height(TOP_CONTROL_SIZE)
                                .testTag("home_profile_switcher")
                        ) {
                            Row(
                                modifier = Modifier
                                    .height(TOP_CONTROL_SIZE)
                                    .padding(horizontal = 10.dp),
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
                    GlassCard(
                        shape = CircleShape,
                        elevated = true,
                        onClick = onOpenSecurityDashboard,
                        modifier = Modifier
                            .height(TOP_CONTROL_SIZE)
                            .testTag("home_shield_badge")
                    ) {
                        Row(
                            modifier = Modifier
                                .height(TOP_CONTROL_SIZE)
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Shield,
                                contentDescription = "Blocked trackers and ads",
                                tint = if (settings.adBlockerEnabled) glass.successColor else MaterialTheme.colorScheme.onSurfaceVariant,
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

                    GlassIconButton(
                        icon = Icons.Outlined.Settings,
                        contentDescription = "Settings",
                        onClick = onOpenSettings,
                        size = TOP_CONTROL_SIZE,
                        modifier = Modifier.testTag("home_settings_button")
                    )
                }
            }

            Spacer(modifier = Modifier.height(if (glass.compactMode) 18.dp else 24.dp))

            val wallpaperTextShadow = remember(glass.isDark) {
                if (glass.isDark) {
                    Shadow(
                        color = Color(0xCC000000),
                        offset = Offset(0f, 1.5f),
                        blurRadius = 6f
                    )
                } else null
            }

            // Center Brand Section: NOVA Logo + Wordmark + Greeting
            NovaOrbLogo(size = if (glass.compactMode) 56.dp else 64.dp)
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "NOVA",
                style = MaterialTheme.typography.displayLarge.copy(
                    letterSpacing = 5.sp,
                    fontSize = 30.sp,
                    shadow = wallpaperTextShadow
                ),
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )

            if (settings.showGreeting) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = greeting,
                    style = MaterialTheme.typography.titleLarge.copy(shadow = wallpaperTextShadow),
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.92f),
                    textAlign = TextAlign.Center
                )
            }

            if (settings.showDateAndProtection) {
                Spacer(modifier = Modifier.height(4.dp))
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

            Spacer(modifier = Modifier.height(20.dp))

            // Search Bar Glass Pill
            GlassCard(
                shape = RoundedCornerShape(28.dp),
                elevated = true,
                onClick = onOpenSearchFocus,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_search_bar")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box {
                        Surface(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .clickable { showEngineMenu = true }
                                .testTag("search_engine_selector"),
                            shape = CircleShape,
                            color = glass.accentSoft
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = settings.searchEngine.shortBadge,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = glass.accent
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = showEngineMenu,
                            onDismissRequest = { showEngineMenu = false }
                        ) {
                            SearchEngine.entries.forEach { engine ->
                                DropdownMenuItem(
                                    text = {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(engine.label)
                                            if (engine == settings.searchEngine) {
                                                Icon(
                                                    Icons.Outlined.Check,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp),
                                                    tint = glass.accent
                                                )
                                            }
                                        }
                                    },
                                    onClick = {
                                        showEngineMenu = false
                                        onSelectSearchEngine(engine)
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = if (isIncognito) "Search privately or type URL" else "Search or type URL",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GlassIconButton(
                            icon = Icons.Outlined.QrCodeScanner,
                            contentDescription = "Scan QR code",
                            onClick = onOpenQrScanner,
                            size = 40.dp,
                            modifier = Modifier.testTag("home_qr_button")
                        )
                        GlassIconButton(
                            icon = Icons.Outlined.Mic,
                            contentDescription = "Voice search",
                            onClick = onOpenVoiceSearch,
                            size = 40.dp,
                            modifier = Modifier.testTag("home_voice_button")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Primary Action Buttons: equal-width, equal-height Wallpaper Studio & Incognito pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PrimaryHomeActionPill(
                    label = "Wallpaper Studio",
                    icon = Icons.Outlined.Palette,
                    iconTint = glass.accent,
                    onClick = onOpenWallpaperStudio,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_wallpaper_studio_button")
                )
                PrimaryHomeActionPill(
                    label = "Incognito",
                    icon = Icons.Outlined.VisibilityOff,
                    iconTint = if (isIncognito) glass.accent else MaterialTheme.colorScheme.onSurface,
                    onClick = onOpenIncognitoTab,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_incognito_button")
                )
            }

            // Quick Links Row: deterministic order & uniform tile height
            val orderedQuickLinks = remember(settings.enabledQuickLinks) {
                QuickLinkItem.entries.filter { it in settings.enabledQuickLinks }
            }
            if (settings.showQuickLinks && orderedQuickLinks.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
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

            // Favorites Section + Equal-Width Responsive Grid
            if (settings.showFavorites) {
                Spacer(modifier = Modifier.height(20.dp))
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
                Spacer(modifier = Modifier.height(6.dp))

                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val columns = when {
                        maxWidth >= 560.dp -> 5
                        maxWidth >= 300.dp -> 4
                        else -> 3
                    }
                    val tileHeight = if (isEditingFavorites) 108.dp else 92.dp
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
                                                    onDismissRequest = { showFavMenu = false }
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
                                            GlassCard(
                                                shape = RoundedCornerShape(18.dp),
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
                                                        color = glass.accentSoft
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Icon(
                                                                imageVector = Icons.Outlined.Add,
                                                                contentDescription = "Add favorite",
                                                                tint = glass.accent,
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

            Spacer(
                modifier = Modifier
                    .navigationBarsPadding()
                    .height(96.dp)
            )
        }

        NovaHomeBottomBar(
            tabCount = tabCount,
            isIncognito = isIncognito,
            smoothAnimations = settings.smoothAnimations,
            onOpenReadingList = onOpenReadingList,
            onCreateNewTab = onCreateNewTab,
            onOpenTabOverview = onOpenTabOverview,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .widthIn(max = 440.dp)
                .fillMaxWidth()
        )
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
private fun PrimaryHomeActionPill(
    label: String,
    icon: ImageVector,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        shape = RoundedCornerShape(20.dp),
        elevated = true,
        onClick = onClick,
        modifier = modifier.height(ACTION_PILL_HEIGHT)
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
                color = MaterialTheme.colorScheme.onSurface,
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
    val glass = LocalNovaGlass.current
    GlassCard(
        shape = RoundedCornerShape(18.dp),
        onClick = onClick,
        modifier = modifier.height(QUICK_TILE_HEIGHT)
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
                tint = glass.accent,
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
    GlassCard(
        shape = RoundedCornerShape(18.dp),
        modifier = modifier.combinedClickable(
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

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(confirmLabel) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Website Name") },
                    singleLine = true,
                    colors = novaOutlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("URL") },
                    singleLine = true,
                    colors = novaOutlinedTextFieldColors(),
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
        },
        confirmButton = {
            TextButton(
                enabled = isValidUrl,
                onClick = {
                    val resolvedTitle = title.trim().ifBlank { BrowserUrlUtils.extractDisplayHost(candidateUrl) }
                    onSave(resolvedTitle, candidateUrl, selectedColor)
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun NovaHomeBottomBar(
    tabCount: Int,
    isIncognito: Boolean,
    smoothAnimations: Boolean,
    onOpenReadingList: () -> Unit,
    onCreateNewTab: () -> Unit,
    onOpenTabOverview: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalNovaGlass.current
    val animSpec = if (smoothAnimations) tween<Color>(durationMillis = 180) else snap()

    val targetContainerColor = when {
        isIncognito -> Color(0xFF151226)
        glass.isDark -> Color(0xFF0E1728)
        else -> Color(0xFFFAFDFF)
    }
    val targetBorderColor = when {
        isIncognito -> Color(0xFF352D5C)
        glass.isDark -> Color(0xFF22324E)
        else -> Color(0xFFD7E5F4)
    }
    val targetInkColor = when {
        isIncognito || glass.isDark -> Color(0xFFF1F5F9)
        else -> Color(0xFF0F172A)
    }
    val targetLabelColor = when {
        isIncognito -> Color(0xFFD2C9F2)
        glass.isDark -> Color(0xFFCBD5E1)
        else -> Color(0xFF334155)
    }
    val targetBadgeBg = when {
        isIncognito -> Color(0xFF231C42)
        glass.isDark -> Color(0xFF17253D)
        else -> Color(0xFFEAF4FE)
    }
    val targetBadgeBorder = when {
        isIncognito -> glass.accent
        glass.isDark -> Color(0xFF60A5FA)
        else -> Color(0xFF0F172A)
    }

    val containerColor by animateColorAsState(targetContainerColor, animSpec, label = "home_bar_bg")
    val borderColor by animateColorAsState(targetBorderColor, animSpec, label = "home_bar_border")
    val inkColor by animateColorAsState(targetInkColor, animSpec, label = "home_bar_ink")
    val labelColor by animateColorAsState(targetLabelColor, animSpec, label = "home_bar_label")
    val badgeBg by animateColorAsState(targetBadgeBg, animSpec, label = "home_bar_badge_bg")
    val badgeBorder by animateColorAsState(targetBadgeBorder, animSpec, label = "home_bar_badge_border")

    Surface(
        modifier = modifier.testTag("home_bottom_nav"),
        shape = RoundedCornerShape(24.dp),
        color = containerColor,
        contentColor = inkColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 0.dp,
        shadowElevation = if (isIncognito || glass.isDark) 4.dp else 8.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 80.dp, minHeight = 52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onOpenReadingList)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("bottom_nav_reading_list"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                        contentDescription = "Reading List",
                        tint = inkColor,
                        modifier = Modifier.size(21.dp)
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "Reading List",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = labelColor,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }
            }

            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onCreateNewTab)
                        .testTag("bottom_nav_new_tab"),
                    shape = RoundedCornerShape(16.dp),
                    color = glass.accent,
                    border = BorderStroke(
                        1.dp,
                        if (isIncognito || glass.isDark) Color(0x33FFFFFF) else Color(0x260F172A)
                    )
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = "New Tab",
                            tint = glass.onAccent,
                            modifier = Modifier.size(23.dp)
                        )
                    }
                }
            }

            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 80.dp, minHeight = 52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onOpenTabOverview)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("bottom_nav_all_tabs"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Surface(
                        modifier = Modifier.size(21.dp),
                        shape = RoundedCornerShape(7.dp),
                        color = badgeBg,
                        border = BorderStroke(1.6.dp, badgeBorder)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = tabCount.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = inkColor,
                                maxLines = 1
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "All Tabs",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = labelColor,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
