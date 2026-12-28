package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesomeMotion
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Compare
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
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
import com.example.data.settings.SearchEngine
import com.example.ui.components.NovaAlertDialog
import com.example.ui.components.NovaSearchBarPill
import com.example.ui.components.NovaTextField
import com.example.ui.theme.AmoledOnSurface
import com.example.ui.theme.LocalNovaGlass
import com.example.ui.theme.NovaElevation
import com.example.ui.theme.NovaMotion
import com.example.ui.theme.NovaOrbLogo
import com.example.ui.theme.NovaSpacing
import com.example.ui.theme.PrivateOledBackground
import com.example.ui.theme.PrivateOledSurface
import com.example.ui.theme.PrivateOledSurfaceHigh
import com.example.ui.theme.PrivateSecurityAccent
import com.example.ui.theme.contrastOn
import com.example.ui.theme.reportBottomChrome
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.ui.wallpaper.HomepageWallpaperCanvas

private val FAVORITE_SQUIRCLE_SHAPE = RoundedCornerShape(20.dp)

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

    val totalBlocked = settings.totalAdsBlocked + settings.totalTrackersBlocked
    val latestHistory = remember(recentHistory) { recentHistory.firstOrNull() }
    val latestBookmark = remember(bookmarks) { bookmarks.firstOrNull() }
    val compactHeight = LocalConfiguration.current.screenHeightDp < 480
    val continueItem = remember(isIncognito, latestHistory, latestBookmark, compactHeight) {
        when {
            isIncognito || compactHeight -> null
            latestHistory != null -> Triple(
                latestHistory.title.ifBlank { BrowserUrlUtils.extractDisplayHost(latestHistory.url) },
                latestHistory.url,
                true
            )
            latestBookmark != null -> Triple(
                latestBookmark.title.ifBlank { BrowserUrlUtils.extractDisplayHost(latestBookmark.url) },
                latestBookmark.url,
                false
            )
            else -> null
        }
    }

    val scrimShadowColor = MaterialTheme.colorScheme.scrim.copy(alpha = 0.6f)
    val lightShadowColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.45f)
    val wallpaperTextShadow = remember(glass.isDark, scrimShadowColor, lightShadowColor) {
        if (glass.isDark) {
            Shadow(
                color = scrimShadowColor,
                offset = Offset(0f, 1.5f),
                blurRadius = 4f
            )
        } else {
            Shadow(
                color = lightShadowColor,
                offset = Offset(0f, 1.5f),
                blurRadius = 4f
            )
        }
    }

    val privacyChipLabel = when {
        isIncognito -> "Private"
        settings.adBlockerEnabled && settings.safeBrowsingEnabled -> "Shield • $totalBlocked"
        else -> "Standard • $totalBlocked"
    }

    Box(modifier = Modifier.fillMaxSize()) {
        HomepageWallpaperCanvas(
            settings = settings,
            isIncognito = isIncognito,
            modifier = Modifier.fillMaxSize()
        )

        // Full-bleed scrollable canvas extending edge-to-edge behind the floating bottom dock
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .align(Alignment.TopCenter)
                .widthIn(max = 840.dp)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)),
            contentPadding = PaddingValues(
                start = NovaSpacing.lg,
                end = NovaSpacing.lg,
                top = NovaSpacing.md,
                bottom = if (continueItem != null) 188.dp else 108.dp
            ),
            verticalArrangement = Arrangement.spacedBy(if (glass.compactMode) NovaSpacing.lg else NovaSpacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
                    // 1. Arc Search / Spatial M3 Asymmetric Bento Dashboard Header
                    item(key = "home_header") {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(NovaSpacing.md)
                        ) {
                            // Clean utility header: Profile/Date chip + Wallpaper / Edit / Settings circles
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isIncognito) "PRIVATE SPACE" else "NOVA SPATIAL",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        letterSpacing = 1.8.sp,
                                        shadow = wallpaperTextShadow
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = if (isIncognito) PrivateSecurityAccent else MaterialTheme.colorScheme.primary,
                                    maxLines = 1
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    val tonalColors = IconButtonDefaults.filledTonalIconButtonColors(
                                        containerColor = if (isIncognito) PrivateOledSurfaceHigh else MaterialTheme.colorScheme.surfaceContainerHigh,
                                        contentColor = if (isIncognito) AmoledOnSurface else MaterialTheme.colorScheme.onSurface
                                    )
                                    FilledTonalIconButton(
                                        onClick = onOpenWallpaperStudio,
                                        colors = tonalColors,
                                        modifier = Modifier
                                            .size(40.dp)
                                            .minimumInteractiveComponentSize()
                                            .testTag("home_wallpaper_studio_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Palette,
                                            contentDescription = "Wallpaper Studio",
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    FilledTonalIconButton(
                                        onClick = onToggleEditFavorites,
                                        colors = if (isEditingFavorites) {
                                            IconButtonDefaults.filledTonalIconButtonColors(
                                                containerColor = MaterialTheme.colorScheme.primary,
                                                contentColor = MaterialTheme.colorScheme.onPrimary
                                            )
                                        } else tonalColors,
                                        modifier = Modifier
                                            .size(40.dp)
                                            .minimumInteractiveComponentSize()
                                            .testTag("home_edit_button")
                                    ) {
                                        Icon(
                                            imageVector = if (isEditingFavorites) Icons.Outlined.Check else Icons.Outlined.Edit,
                                            contentDescription = "Edit homepage shortcuts",
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    FilledTonalIconButton(
                                        onClick = onOpenSettings,
                                        colors = tonalColors,
                                        modifier = Modifier
                                            .size(40.dp)
                                            .minimumInteractiveComponentSize()
                                            .testTag("home_settings_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Settings,
                                            contentDescription = "Settings",
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                            }

                            // Asymmetric 2-Column Bento Hero Grid
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(NovaSpacing.md)
                            ) {
                                // Left Tall Primary Hero Card (NOVA Identity + Live Shield)
                                Surface(
                                    shape = RoundedCornerShape(30.dp),
                                    color = if (isIncognito) {
                                        PrivateOledSurfaceHigh
                                    } else {
                                        MaterialTheme.colorScheme.primaryContainer
                                    },
                                    contentColor = if (isIncognito) {
                                        AmoledOnSurface
                                    } else {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    },
                                    onClick = onOpenSecurityDashboard,
                                    modifier = Modifier
                                        .weight(1.15f)
                                        .height(172.dp)
                                        .testTag("home_shield_badge")
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(NovaSpacing.lg),
                                        verticalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            NovaOrbLogo(size = 44.dp)
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = if (isIncognito) 0.16f else 0.85f)
                                            ) {
                                                Icon(
                                                    imageVector = if (isIncognito) Icons.Outlined.VisibilityOff else Icons.Outlined.Shield,
                                                    contentDescription = "Privacy posture",
                                                    tint = when {
                                                        isIncognito -> PrivateSecurityAccent
                                                        settings.adBlockerEnabled -> glass.successColor
                                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                                    },
                                                    modifier = Modifier
                                                        .padding(8.dp)
                                                        .size(18.dp)
                                                )
                                            }
                                        }
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = if (isIncognito) "Private" else "NOVA",
                                                style = MaterialTheme.typography.headlineLarge,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1
                                            )
                                            Text(
                                                text = privacyChipLabel,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }

                                // Right Stacked Bento Cards: Private Mode (Coral) + Open Tabs Deck
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(172.dp),
                                    verticalArrangement = Arrangement.spacedBy(NovaSpacing.md)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(24.dp),
                                        color = if (isIncognito) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.tertiaryContainer
                                        },
                                        contentColor = if (isIncognito) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onTertiaryContainer
                                        },
                                        onClick = onOpenIncognitoTab,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f)
                                            .testTag("home_incognito_button")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(horizontal = NovaSpacing.md),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(NovaSpacing.sm)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.VisibilityOff,
                                                contentDescription = "New Private Tab",
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Private",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1
                                                )
                                                Text(
                                                    text = "New tab",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(24.dp),
                                        color = if (isIncognito) {
                                            PrivateOledSurface
                                        } else {
                                            MaterialTheme.colorScheme.secondaryContainer
                                        },
                                        contentColor = if (isIncognito) {
                                            AmoledOnSurface
                                        } else {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        },
                                        onClick = onOpenTabOverview,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f)
                                            .testTag("home_bento_tabs_card")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(horizontal = NovaSpacing.md),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column {
                                                Text(
                                                    text = "Tabs",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1
                                                )
                                                Text(
                                                    text = "Carousel",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    maxLines = 1
                                                )
                                            }
                                            Text(
                                                text = if (tabCount > 99) "99+" else tabCount.toString(),
                                                style = MaterialTheme.typography.headlineMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }

                            // Quick Spaces Horizontal Chip Strip
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(NovaSpacing.sm)
                            ) {
                                if (!isIncognito && activeProfile != null && !activeProfile.isDefault) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        onClick = onOpenProfiles,
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 40.dp)
                                            .minimumInteractiveComponentSize()
                                            .testTag("home_profile_switcher")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            ProfileAvatarBadge(profile = activeProfile, size = 18.dp)
                                            Text(
                                                text = activeProfile.name,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                                listOf(
                                    Triple("Bookmarks", Icons.Outlined.Bookmarks, onOpenBookmarks),
                                    Triple("History", Icons.Outlined.History, onOpenHistory),
                                    Triple("Downloads", Icons.Outlined.Download, onOpenDownloads),
                                    Triple("Reading", Icons.AutoMirrored.Outlined.MenuBook, onOpenReadingList),
                                    Triple("Scan QR", Icons.Outlined.QrCodeScanner, onOpenQrScanner)
                                ).forEach { (chipLabel, chipIcon, chipAction) ->
                                    Surface(
                                        shape = CircleShape,
                                        color = if (isIncognito) PrivateOledSurface else MaterialTheme.colorScheme.surfaceContainerHigh,
                                        contentColor = if (isIncognito) AmoledOnSurface else MaterialTheme.colorScheme.onSurface,
                                        onClick = chipAction,
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 40.dp)
                                            .minimumInteractiveComponentSize()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(chipIcon, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Text(
                                                text = chipLabel,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 2. Expressive M3 Tonal Card wrapping the 4-Column Pinned Favorites Grid
                    if (settings.showFavorites) {
                        item(key = "home_favorites_grid") {
                            Surface(
                                shape = RoundedCornerShape(28.dp),
                                color = if (isIncognito) {
                                    PrivateOledSurface.copy(alpha = glass.uiOpacity)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = glass.uiOpacity)
                                },
                                tonalElevation = NovaElevation.level1,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("home_pinned_favorites_strip")
                            ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = NovaSpacing.lg, vertical = NovaSpacing.md),
                                verticalArrangement = Arrangement.spacedBy(NovaSpacing.md)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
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

                                val gridEntries = remember(favorites) {
                                    favorites.map<FavoriteEntity, FavoriteEntity?> { it } + null
                                }
                                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                    val gridColumns = when {
                                        maxWidth >= 840.dp -> 8
                                        maxWidth >= 600.dp -> 6
                                        else -> 4
                                    }
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(NovaSpacing.lg)
                                    ) {
                                        gridEntries.chunked(gridColumns).forEachIndexed { rowIdx, rowItems ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(NovaSpacing.lg),
                                                verticalAlignment = Alignment.Top
                                            ) {
                                                rowItems.forEachIndexed { colIdx, fav ->
                                                    val flatIndex = rowIdx * gridColumns + colIdx
                                                    if (fav != null) {
                                                        val currentFavorites by rememberUpdatedState(favorites)
                                                        var showFavMenu by remember(fav.id) { mutableStateOf(false) }
                                                        var dragOffsetX by remember(fav.id) { mutableFloatStateOf(0f) }

                                                        Box(modifier = Modifier.weight(1f)) {
                                                            FavoriteGridTile(
                                                                favorite = fav,
                                                                isIncognito = isIncognito,
                                                                isEditing = isEditingFavorites,
                                                                textShadow = wallpaperTextShadow,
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
                                                            if (flatIndex > 0) {
                                                                DropdownMenuItem(
                                                                    text = { Text("Move earlier") },
                                                                    onClick = {
                                                                        showFavMenu = false
                                                                        val mutable = favorites.toMutableList()
                                                                        val moved = mutable.removeAt(flatIndex)
                                                                        mutable.add(flatIndex - 1, moved)
                                                                        onReorderFavorites(mutable)
                                                                    }
                                                                )
                                                            }
                                                            if (flatIndex < favorites.lastIndex) {
                                                                DropdownMenuItem(
                                                                    text = { Text("Move later") },
                                                                    onClick = {
                                                                        showFavMenu = false
                                                                        val mutable = favorites.toMutableList()
                                                                        val moved = mutable.removeAt(flatIndex)
                                                                        mutable.add(flatIndex + 1, moved)
                                                                        onReorderFavorites(mutable)
                                                                    }
                                                                )
                                                            }
                                                            DropdownMenuItem(
                                                                text = { Text("Remove") },
                                                                onClick = {
                                                                    showFavMenu = false
                                                                    onDeleteFavorite(fav.id)
                                                                }
                                                            )
                                                        }
                                                    }
                                                } else {
                                                    AddFavoriteGridTile(
                                                        isIncognito = isIncognito,
                                                        textShadow = wallpaperTextShadow,
                                                        onClick = { showAddFavoriteDialog = true },
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }
                                            }
                                            repeat(gridColumns - rowItems.size) {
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

        // Transparent Floating Bottom Overlay: Continue Browsing Card + Unified Floating Search Dock
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .reportBottomChrome()
                .fillMaxWidth()
                .background(Color.Transparent)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 3. Single Contextual "Continue Browsing" Card directly above the bottom dock
            if (continueItem != null) {
                val (title, url, isFromHistory) = continueItem
                val host = remember(url) { BrowserUrlUtils.extractDisplayHost(url).ifBlank { url } }
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = glass.uiOpacity),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    tonalElevation = NovaElevation.level2,
                    shadowElevation = 2.dp,
                    onClick = { onOpenFavoriteUrl(url, false) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                        .padding(horizontal = 8.dp)
                        .testTag("home_continue_browsing_card")
                ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = NovaSpacing.md, end = NovaSpacing.sm, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(NovaSpacing.md)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isFromHistory) Icons.Outlined.History else Icons.Outlined.Bookmarks,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Continue browsing",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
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
                            TextButton(
                                onClick = {
                                    if (isFromHistory) onOpenHistory() else onOpenBookmarks()
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("home_recents_view_all")
                            ) {
                                Text("All")
                                Icon(
                                    imageVector = Icons.Outlined.ChevronRight,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

            // Generous breathing room above the single-tier floating thumb dock
            if (continueItem != null) {
                Spacer(modifier = Modifier.height(NovaSpacing.md))
            }

            // Single-Tier Unified Floating Bottom Thumb Dock: Bookmarks | Search/URL Pill | Tabs | Menu
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .background(Color.Transparent)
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
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onOpenBookmarks)
                            .testTag("home_bookmarks_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Bookmarks,
                            contentDescription = "Bookmarks",
                            tint = if (isIncognito) AmoledOnSurface else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    val homeSearchAlpha = settings.surfaceTransparency.coerceIn(0.35f, 1.00f)
                    val homeSearchBaseColor = if (isIncognito) {
                        PrivateOledSurfaceHigh
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHighest
                    }
                    NovaSearchBarPill(
                        placeholder = if (isIncognito) "Search privately" else "Search or URL",
                        isPrivate = isIncognito,
                        containerColor = homeSearchBaseColor.copy(alpha = homeSearchAlpha),
                        borderColor = Color.Transparent,
                        onClick = onOpenSearchFocus,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_search_bar"),
                        leadingContent = {
                            Box {
                                Surface(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(CircleShape)
                                        .clickable { showEngineMenu = true }
                                        .testTag("search_engine_selector")
                                        .height(36.dp),
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 9.dp, end = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(1.dp)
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
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable(onClick = onOpenVoiceSearch)
                                    .testTag("home_voice_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Mic,
                                    contentDescription = "Voice search",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    )

                    // Detached Split Floating Dock: Search Pill + Tab Circle + Coral Menu Hub
                    Surface(
                        shape = CircleShape,
                        color = if (isIncognito) PrivateOledSurfaceHigh else MaterialTheme.colorScheme.primaryContainer,
                        contentColor = if (isIncognito) PrivateSecurityAccent else MaterialTheme.colorScheme.onPrimaryContainer,
                        tonalElevation = NovaElevation.level2,
                        shadowElevation = 2.dp,
                        onClick = onOpenTabOverview,
                        modifier = Modifier
                            .size(52.dp)
                            .minimumInteractiveComponentSize()
                            .semantics { contentDescription = "Tabs, $tabCount open" }
                            .testTag("home_tabs_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = if (tabCount > 99) "99+" else tabCount.toString(),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Box {
                        Surface(
                            shape = CircleShape,
                            color = if (isIncognito) PrivateOledSurfaceHigh else MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = if (isIncognito) AmoledOnSurface else MaterialTheme.colorScheme.onTertiaryContainer,
                            tonalElevation = NovaElevation.level2,
                            shadowElevation = 2.dp,
                            onClick = { showMoreMenu = true },
                            modifier = Modifier
                                .size(52.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("home_more_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.MoreVert,
                                    contentDescription = "More options",
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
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
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("Scan QR code") },
                                leadingIcon = { Icon(Icons.Outlined.QrCodeScanner, null) },
                                onClick = {
                                    showMoreMenu = false
                                    onOpenQrScanner()
                                },
                                modifier = Modifier.testTag("home_qr_button")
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
                            HorizontalDivider()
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FavoriteGridTile(
    favorite: FavoriteEntity,
    isIncognito: Boolean,
    isEditing: Boolean,
    textShadow: Shadow?,
    onDelete: () -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val badgeColor = Color(favorite.colorHex)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val animationsEnabled = NovaMotion.rememberAnimationsEnabled()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && animationsEnabled) 0.97f else 1f,
        animationSpec = tween(
            durationMillis = if (animationsEnabled) 140 else 0,
            easing = NovaMotion.EaseOutStrong
        ),
        label = "favorite_tile_press_scale"
    )
    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(FAVORITE_SQUIRCLE_SHAPE)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Surface(
                shape = FAVORITE_SQUIRCLE_SHAPE,
                color = if (isIncognito) PrivateOledSurface else MaterialTheme.colorScheme.surfaceContainer,
                contentColor = if (isIncognito) AmoledOnSurface else MaterialTheme.colorScheme.onSurface,
                tonalElevation = NovaElevation.level1,
                modifier = Modifier
                    .size(56.dp)
                    .minimumInteractiveComponentSize()
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Surface(
                        modifier = Modifier.size(34.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = badgeColor
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = favorite.title.take(1).uppercase().ifBlank { "W" },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = contrastOn(badgeColor)
                            )
                        }
                    }
                }
            }

            if (isEditing) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 12.dp, y = (-12).dp)
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onDelete)
                        .semantics { contentDescription = "Remove ${favorite.title}" },
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(22.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onError,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }
            }
        }

        Text(
            text = favorite.title,
            style = MaterialTheme.typography.labelMedium.copy(shadow = textShadow),
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )

    }
}

@Composable
private fun AddFavoriteGridTile(
    isIncognito: Boolean,
    textShadow: Shadow?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(FAVORITE_SQUIRCLE_SHAPE)
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
            .testTag("add_favorite_button"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            shape = FAVORITE_SQUIRCLE_SHAPE,
            color = if (isIncognito) PrivateOledSurfaceHigh else MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = if (isIncognito) AmoledOnSurface else MaterialTheme.colorScheme.onSurface,
            tonalElevation = NovaElevation.level1,
            modifier = Modifier
                .size(56.dp)
                .minimumInteractiveComponentSize()
        ) {
            Box(contentAlignment = Alignment.Center) {
                Surface(
                    modifier = Modifier.size(34.dp),
                    shape = RoundedCornerShape(10.dp),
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
            }
        }
        Text(
            text = "Add",
            style = MaterialTheme.typography.labelMedium.copy(shadow = textShadow),
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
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
