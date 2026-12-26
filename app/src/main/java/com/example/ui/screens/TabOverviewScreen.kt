package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesomeMosaic
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Undo
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Workspaces
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.browser.BrowserUrlUtils
import com.example.browser.TabSession
import com.example.data.db.BrowserProfileEntity
import com.example.data.db.FavoriteEntity
import com.example.data.db.WorkspaceEntity
import com.example.data.settings.TabOverviewLayout
import com.example.ui.RecentlyClosedTab
import com.example.ui.components.NovaAlertDialog
import com.example.ui.components.NovaEmptyState
import com.example.ui.components.NovaModalBottomSheet
import com.example.ui.components.NovaPrimaryButton
import com.example.ui.components.NovaTextField
import com.example.ui.components.NovaTonalButton
import com.example.ui.components.NovaTonalIconButton
import com.example.ui.theme.AmoledOnSurface
import com.example.ui.theme.LocalNovaGlass
import com.example.ui.theme.NovaDimensions
import com.example.ui.theme.NovaElevation
import com.example.ui.theme.NovaMotion
import com.example.ui.theme.NovaOrbLogo
import com.example.ui.theme.NovaPrivateOledTheme
import com.example.ui.theme.NovaSpacing
import com.example.ui.theme.PrivateOledBackground
import com.example.ui.theme.PrivateOledBorder
import com.example.ui.theme.PrivateOledSurface
import com.example.ui.theme.PrivateOledSurfaceHigh
import com.example.ui.theme.PrivateSecurityAccent
import com.example.ui.theme.contrastOn
import com.example.ui.theme.novaOutlinedTextFieldColors
import com.example.ui.theme.privateOledColorScheme
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun TabOverviewSheet(
    tabs: List<TabSession>,
    activeTabId: String,
    layout: TabOverviewLayout,
    isTopicGroupingActive: Boolean,
    workspaces: List<WorkspaceEntity>,
    favorites: List<FavoriteEntity> = emptyList(),
    onOpenFavoriteUrl: (String, Boolean) -> Unit = { _, _ -> },
    isPrivateSessionUnlocked: Boolean = true,
    privateTabLockEnabled: Boolean = false,
    hasConfiguredPin: Boolean = false,
    recentlyClosedTab: RecentlyClosedTab? = null,
    normalTabs: List<TabSession> = tabs.filter { !it.isIncognito },
    privateTabs: List<TabSession> = tabs.filter { it.isIncognito },
    activeNormalTabId: String = normalTabs.firstOrNull { it.id == activeTabId }?.id
        ?: normalTabs.firstOrNull()?.id.orEmpty(),
    activePrivateTabId: String? = privateTabs.firstOrNull { it.id == activeTabId }?.id
        ?: privateTabs.lastOrNull()?.id,
    initialShowingIncognito: Boolean? = null,
    normalRecentlyClosedTab: RecentlyClosedTab? = recentlyClosedTab?.takeIf { !it.tab.isIncognito },
    privateRecentlyClosedTab: RecentlyClosedTab? = recentlyClosedTab?.takeIf { it.tab.isIncognito },
    isNormalTopicGroupingActive: Boolean = isTopicGroupingActive,
    isPrivateTopicGroupingActive: Boolean = isTopicGroupingActive,
    onUnlockPrivateSession: () -> Unit = {},
    onVerifyPrivatePin: (String) -> Boolean = { false },
    onPrivateSegmentChanged: (Boolean) -> Unit = {},
    onUndoCloseTab: () -> Unit = {},
    onUndoCloseTabForSession: ((Boolean) -> Unit)? = null,
    onToggleLayout: () -> Unit,
    onToggleTopicGrouping: () -> Unit,
    onToggleTopicGroupingForSession: ((Boolean) -> Unit)? = null,
    onSuspendInactive: () -> Unit,
    onSuspendInactiveForSession: ((Boolean) -> Unit)? = null,
    onSaveWorkspace: (String) -> Unit,
    onRestoreWorkspace: (WorkspaceEntity) -> Unit,
    onDeleteWorkspace: (Long) -> Unit,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onCloseAllTabs: (Boolean) -> Unit,
    onCloseOtherTabs: (String) -> Unit = {},
    onNewTab: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    activeProfile: BrowserProfileEntity? = null,
    onOpenProfiles: () -> Unit = {}
) {
    val activeTab = tabs.firstOrNull { it.id == activeTabId }
    var showingIncognito by remember {
        mutableStateOf(initialShowingIncognito ?: (activeTab?.isIncognito ?: false))
    }
    LaunchedEffect(showingIncognito) {
        onPrivateSegmentChanged(showingIncognito)
    }

    val outerScheme = MaterialTheme.colorScheme
    val sheetScheme = remember(showingIncognito, outerScheme) {
        if (showingIncognito) privateOledColorScheme() else outerScheme
    }

    MaterialTheme(
        colorScheme = sheetScheme,
        typography = MaterialTheme.typography,
        shapes = MaterialTheme.shapes
    ) {
        NovaModalBottomSheet(
            onDismissRequest = onDismiss,
            containerColor = if (showingIncognito) PrivateOledBackground else outerScheme.surfaceContainerLow,
            contentColor = if (showingIncognito) AmoledOnSurface else outerScheme.onSurface,
            modifier = Modifier.testTag("tab_overview_sheet")
        ) {
            SpatialTabOverviewContent(
                tabs = tabs,
                activeTabId = activeTabId,
                layout = layout,
                isTopicGroupingActive = isTopicGroupingActive,
                workspaces = workspaces,
                favorites = favorites,
                onOpenFavoriteUrl = onOpenFavoriteUrl,
                isPrivateSessionUnlocked = isPrivateSessionUnlocked,
                privateTabLockEnabled = privateTabLockEnabled,
                hasConfiguredPin = hasConfiguredPin,
                recentlyClosedTab = recentlyClosedTab,
                normalTabs = normalTabs,
                privateTabs = privateTabs,
                activeNormalTabId = activeNormalTabId,
                activePrivateTabId = activePrivateTabId,
                showingIncognito = showingIncognito,
                onShowingIncognitoChange = { next ->
                    showingIncognito = next
                    onPrivateSegmentChanged(next)
                },
                normalRecentlyClosedTab = normalRecentlyClosedTab,
                privateRecentlyClosedTab = privateRecentlyClosedTab,
                isNormalTopicGroupingActive = isNormalTopicGroupingActive,
                isPrivateTopicGroupingActive = isPrivateTopicGroupingActive,
                onUnlockPrivateSession = onUnlockPrivateSession,
                onVerifyPrivatePin = onVerifyPrivatePin,
                onUndoCloseTab = onUndoCloseTab,
                onUndoCloseTabForSession = onUndoCloseTabForSession,
                onToggleLayout = onToggleLayout,
                onToggleTopicGrouping = onToggleTopicGrouping,
                onToggleTopicGroupingForSession = onToggleTopicGroupingForSession,
                onSuspendInactive = onSuspendInactive,
                onSuspendInactiveForSession = onSuspendInactiveForSession,
                onSaveWorkspace = onSaveWorkspace,
                onRestoreWorkspace = onRestoreWorkspace,
                onDeleteWorkspace = onDeleteWorkspace,
                onSelectTab = onSelectTab,
                onCloseTab = onCloseTab,
                onCloseAllTabs = onCloseAllTabs,
                onCloseOtherTabs = onCloseOtherTabs,
                onNewTab = onNewTab,
                onBack = onDismiss,
                backButtonContentDescription = "Close tab overview",
                activeProfile = activeProfile,
                onOpenProfiles = onOpenProfiles,
                horizontalPadding = 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.86f)
            )
        }
    }
}

@Composable
fun TabOverviewScreen(
    tabs: List<TabSession>,
    activeTabId: String,
    layout: TabOverviewLayout,
    isTopicGroupingActive: Boolean,
    workspaces: List<WorkspaceEntity>,
    isPrivateSessionUnlocked: Boolean = true,
    privateTabLockEnabled: Boolean = false,
    hasConfiguredPin: Boolean = false,
    recentlyClosedTab: RecentlyClosedTab? = null,
    normalTabs: List<TabSession> = tabs.filter { !it.isIncognito },
    privateTabs: List<TabSession> = tabs.filter { it.isIncognito },
    activeNormalTabId: String = normalTabs.firstOrNull { it.id == activeTabId }?.id
        ?: normalTabs.firstOrNull()?.id.orEmpty(),
    activePrivateTabId: String? = privateTabs.firstOrNull { it.id == activeTabId }?.id
        ?: privateTabs.lastOrNull()?.id,
    initialShowingIncognito: Boolean? = null,
    normalRecentlyClosedTab: RecentlyClosedTab? = recentlyClosedTab?.takeIf { !it.tab.isIncognito },
    privateRecentlyClosedTab: RecentlyClosedTab? = recentlyClosedTab?.takeIf { it.tab.isIncognito },
    isNormalTopicGroupingActive: Boolean = isTopicGroupingActive,
    isPrivateTopicGroupingActive: Boolean = isTopicGroupingActive,
    onUnlockPrivateSession: () -> Unit = {},
    onVerifyPrivatePin: (String) -> Boolean = { false },
    onPrivateSegmentChanged: (Boolean) -> Unit = {},
    onUndoCloseTab: () -> Unit = {},
    onUndoCloseTabForSession: ((Boolean) -> Unit)? = null,
    onToggleLayout: () -> Unit,
    onToggleTopicGrouping: () -> Unit,
    onToggleTopicGroupingForSession: ((Boolean) -> Unit)? = null,
    onSuspendInactive: () -> Unit,
    onSuspendInactiveForSession: ((Boolean) -> Unit)? = null,
    onSaveWorkspace: (String) -> Unit,
    onRestoreWorkspace: (WorkspaceEntity) -> Unit,
    onDeleteWorkspace: (Long) -> Unit,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onCloseAllTabs: (Boolean) -> Unit,
    onCloseOtherTabs: (String) -> Unit = {},
    onNewTab: (Boolean) -> Unit,
    onBack: () -> Unit,
    activeProfile: BrowserProfileEntity? = null,
    onOpenProfiles: () -> Unit = {},
    favorites: List<FavoriteEntity> = emptyList(),
    onOpenFavoriteUrl: (String, Boolean) -> Unit = { _, _ -> }
) {
    val activeTab = tabs.firstOrNull { it.id == activeTabId }
    var showingIncognito by remember {
        mutableStateOf(initialShowingIncognito ?: (activeTab?.isIncognito ?: false))
    }
    LaunchedEffect(showingIncognito) {
        onPrivateSegmentChanged(showingIncognito)
    }

    Scaffold(
        containerColor = if (showingIncognito) PrivateOledBackground else MaterialTheme.colorScheme.background,
        contentColor = if (showingIncognito) AmoledOnSurface else MaterialTheme.colorScheme.onBackground,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        SpatialTabOverviewContent(
            tabs = tabs,
            activeTabId = activeTabId,
            layout = layout,
            isTopicGroupingActive = isTopicGroupingActive,
            workspaces = workspaces,
            favorites = favorites,
            onOpenFavoriteUrl = onOpenFavoriteUrl,
            isPrivateSessionUnlocked = isPrivateSessionUnlocked,
            privateTabLockEnabled = privateTabLockEnabled,
            hasConfiguredPin = hasConfiguredPin,
            recentlyClosedTab = recentlyClosedTab,
            normalTabs = normalTabs,
            privateTabs = privateTabs,
            activeNormalTabId = activeNormalTabId,
            activePrivateTabId = activePrivateTabId,
            showingIncognito = showingIncognito,
            onShowingIncognitoChange = { next ->
                showingIncognito = next
                onPrivateSegmentChanged(next)
            },
            normalRecentlyClosedTab = normalRecentlyClosedTab,
            privateRecentlyClosedTab = privateRecentlyClosedTab,
            isNormalTopicGroupingActive = isNormalTopicGroupingActive,
            isPrivateTopicGroupingActive = isPrivateTopicGroupingActive,
            onUnlockPrivateSession = onUnlockPrivateSession,
            onVerifyPrivatePin = onVerifyPrivatePin,
            onUndoCloseTab = onUndoCloseTab,
            onUndoCloseTabForSession = onUndoCloseTabForSession,
            onToggleLayout = onToggleLayout,
            onToggleTopicGrouping = onToggleTopicGrouping,
            onToggleTopicGroupingForSession = onToggleTopicGroupingForSession,
            onSuspendInactive = onSuspendInactive,
            onSuspendInactiveForSession = onSuspendInactiveForSession,
            onSaveWorkspace = onSaveWorkspace,
            onRestoreWorkspace = onRestoreWorkspace,
            onDeleteWorkspace = onDeleteWorkspace,
            onSelectTab = onSelectTab,
            onCloseTab = onCloseTab,
            onCloseAllTabs = onCloseAllTabs,
            onCloseOtherTabs = onCloseOtherTabs,
            onNewTab = onNewTab,
            onBack = onBack,
            backButtonContentDescription = "Back to browser",
            activeProfile = activeProfile,
            onOpenProfiles = onOpenProfiles,
            horizontalPadding = NovaSpacing.lg,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        )
    }
}

@Composable
fun SpatialTabOverviewContent(
    tabs: List<TabSession>,
    activeTabId: String,
    layout: TabOverviewLayout,
    isTopicGroupingActive: Boolean,
    workspaces: List<WorkspaceEntity>,
    favorites: List<FavoriteEntity> = emptyList(),
    onOpenFavoriteUrl: (String, Boolean) -> Unit = { _, _ -> },
    isPrivateSessionUnlocked: Boolean = true,
    privateTabLockEnabled: Boolean = false,
    hasConfiguredPin: Boolean = false,
    recentlyClosedTab: RecentlyClosedTab? = null,
    normalTabs: List<TabSession> = tabs.filter { !it.isIncognito },
    privateTabs: List<TabSession> = tabs.filter { it.isIncognito },
    activeNormalTabId: String = normalTabs.firstOrNull { it.id == activeTabId }?.id
        ?: normalTabs.firstOrNull()?.id.orEmpty(),
    activePrivateTabId: String? = privateTabs.firstOrNull { it.id == activeTabId }?.id
        ?: privateTabs.lastOrNull()?.id,
    showingIncognito: Boolean,
    onShowingIncognitoChange: (Boolean) -> Unit,
    normalRecentlyClosedTab: RecentlyClosedTab? = recentlyClosedTab?.takeIf { !it.tab.isIncognito },
    privateRecentlyClosedTab: RecentlyClosedTab? = recentlyClosedTab?.takeIf { it.tab.isIncognito },
    isNormalTopicGroupingActive: Boolean = isTopicGroupingActive,
    isPrivateTopicGroupingActive: Boolean = isTopicGroupingActive,
    onUnlockPrivateSession: () -> Unit = {},
    onVerifyPrivatePin: (String) -> Boolean = { false },
    onUndoCloseTab: () -> Unit = {},
    onUndoCloseTabForSession: ((Boolean) -> Unit)? = null,
    onToggleLayout: () -> Unit,
    onToggleTopicGrouping: () -> Unit,
    onToggleTopicGroupingForSession: ((Boolean) -> Unit)? = null,
    onSuspendInactive: () -> Unit,
    onSuspendInactiveForSession: ((Boolean) -> Unit)? = null,
    onSaveWorkspace: (String) -> Unit,
    onRestoreWorkspace: (WorkspaceEntity) -> Unit,
    onDeleteWorkspace: (Long) -> Unit,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onCloseAllTabs: (Boolean) -> Unit,
    onCloseOtherTabs: (String) -> Unit = {},
    onNewTab: (Boolean) -> Unit,
    onBack: () -> Unit,
    backButtonContentDescription: String = "Back to browser",
    activeProfile: BrowserProfileEntity? = null,
    onOpenProfiles: () -> Unit = {},
    horizontalPadding: Dp = NovaSpacing.lg,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var showMenu by remember { mutableStateOf(false) }
    var showWorkspacesDialog by remember { mutableStateOf(false) }
    var showCloseAllConfirm by remember { mutableStateOf(false) }

    val innerBody: @Composable () -> Unit = {
        val animationsEnabled = NovaMotion.rememberAnimationsEnabled()
        val normalCount = normalTabs.size
        val incognitoCount = privateTabs.size
        val sessionTabs = if (showingIncognito) privateTabs else normalTabs
        val sessionActiveTabId = if (showingIncognito) activePrivateTabId.orEmpty() else activeNormalTabId
        val sessionTopicGroupingActive = if (showingIncognito) isPrivateTopicGroupingActive else isNormalTopicGroupingActive
        val sessionRecentlyClosedTab = if (showingIncognito) privateRecentlyClosedTab else normalRecentlyClosedTab
        val isPrivateLocked = showingIncognito && privateTabLockEnabled && !isPrivateSessionUnlocked

        val filteredTabs = remember(sessionTabs, showingIncognito, searchQuery) {
            sessionTabs.filter { it.isIncognito == showingIncognito }
                .filter {
                    searchQuery.isBlank() ||
                        it.title.contains(searchQuery, ignoreCase = true) ||
                        it.url.contains(searchQuery, ignoreCase = true) ||
                        it.extractedSnippet.contains(searchQuery, ignoreCase = true)
                }
        }

        val groupedTabs = remember(filteredTabs, sessionTopicGroupingActive) {
            if (!sessionTopicGroupingActive) emptyMap()
            else filteredTabs.groupBy { it.topicGroup ?: "General Browsing" }
        }
        val nowMillis = remember(filteredTabs, showingIncognito) { System.currentTimeMillis() }

        Surface(
            color = if (showingIncognito) PrivateOledBackground else Color.Transparent,
            contentColor = if (showingIncognito) AmoledOnSurface else MaterialTheme.colorScheme.onBackground,
            modifier = modifier
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = horizontalPadding)
            ) {
                Spacer(modifier = Modifier.height(NovaSpacing.xs))

                // Header with Segmented Normal / Private Switch
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(NovaSpacing.sm)
                ) {
                    NovaTonalIconButton(
                        icon = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = backButtonContentDescription,
                        onClick = onBack,
                        containerColor = if (showingIncognito) PrivateOledSurfaceHigh else MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = if (showingIncognito) AmoledOnSurface else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.testTag("tabs_back_button")
                    )

                    SingleChoiceSegmentedButtonRow(modifier = Modifier.weight(1f)) {
                        SegmentedButton(
                            selected = !showingIncognito,
                            onClick = { onShowingIncognitoChange(false) },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("segment_normal_tabs"),
                            label = {
                                Text(
                                    text = "Tabs ($normalCount)",
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                        SegmentedButton(
                            selected = showingIncognito,
                            onClick = { onShowingIncognitoChange(true) },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("segment_incognito_tabs"),
                            label = {
                                Text(
                                    text = "Private ($incognitoCount)",
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }

                    if (!isPrivateLocked) {
                        Box {
                            NovaTonalIconButton(
                                icon = Icons.Outlined.MoreVert,
                                contentDescription = "Tab options",
                                onClick = { showMenu = true },
                                containerColor = if (showingIncognito) PrivateOledSurfaceHigh else MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = if (showingIncognito) AmoledOnSurface else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.testTag("tabs_more_button")
                            )
                            DropdownMenu(
                                expanded = showMenu,
                                onDismissRequest = { showMenu = false },
                                containerColor = if (showingIncognito) PrivateOledSurfaceHigh else MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                DropdownMenuItem(
                                    text = { Text(if (layout == TabOverviewLayout.GRID) "Compact List View" else "Visual Grid View") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (layout == TabOverviewLayout.GRID) {
                                                Icons.AutoMirrored.Outlined.ViewList
                                            } else {
                                                Icons.Outlined.GridView
                                            },
                                            contentDescription = null
                                        )
                                    },
                                    onClick = { showMenu = false; onToggleLayout() }
                                )
                                DropdownMenuItem(
                                    text = { Text("Save Current Tabs as Workspace") },
                                    leadingIcon = { Icon(Icons.Outlined.Workspaces, null) },
                                    onClick = { showMenu = false; showWorkspacesDialog = true }
                                )
                                DropdownMenuItem(
                                    text = { Text("Close All Other Tabs") },
                                    leadingIcon = { Icon(Icons.Outlined.DeleteSweep, null) },
                                    enabled = sessionTabs.size > 1 && sessionActiveTabId.isNotBlank(),
                                    onClick = {
                                        showMenu = false
                                        if (sessionActiveTabId.isNotBlank()) {
                                            onCloseOtherTabs(sessionActiveTabId)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(NovaSpacing.sm))

                if (!isPrivateLocked) {
                    // Tab Search Input
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search open tabs") },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = CircleShape,
                        colors = novaOutlinedTextFieldColors(
                            focusedContainerColor = if (showingIncognito) PrivateOledSurfaceHigh else MaterialTheme.colorScheme.surfaceContainerHigh,
                            unfocusedContainerColor = if (showingIncognito) PrivateOledSurface else MaterialTheme.colorScheme.surfaceContainer,
                            focusedBorderColor = if (showingIncognito) PrivateSecurityAccent else MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = if (showingIncognito) PrivateOledBorder else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("search_tabs_input")
                    )

                    // Top Horizontal Pinned / Favorite Chips Row
                    if (favorites.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(NovaSpacing.sm))
                        LazyRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("tab_overview_pinned_chips"),
                            horizontalArrangement = Arrangement.spacedBy(NovaSpacing.sm)
                        ) {
                            items(favorites, key = { it.id }) { fav ->
                                val badgeColor = Color(fav.colorHex)
                                Surface(
                                    shape = CircleShape,
                                    color = if (showingIncognito) PrivateOledSurface else MaterialTheme.colorScheme.surfaceContainerLow,
                                    contentColor = if (showingIncognito) AmoledOnSurface else MaterialTheme.colorScheme.onSurface,
                                    border = BorderStroke(
                                        1.dp,
                                        if (showingIncognito) {
                                            PrivateSecurityAccent.copy(alpha = 0.35f)
                                        } else {
                                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                                        }
                                    ),
                                    onClick = { onOpenFavoriteUrl(fav.url, showingIncognito) },
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .minimumInteractiveComponentSize()
                                        .testTag("tab_overview_pinned_chip_${fav.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = badgeColor,
                                            modifier = Modifier.size(22.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = fav.title.take(1).uppercase().ifBlank { "W" },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = contrastOn(badgeColor)
                                                )
                                            }
                                        }
                                        Text(
                                            text = fav.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.widthIn(max = 120.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Tab Management Filter Chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(vertical = NovaSpacing.sm),
                        horizontalArrangement = Arrangement.spacedBy(NovaSpacing.sm)
                    ) {
                        if (!showingIncognito && activeProfile != null) {
                            FilterChip(
                                selected = false,
                                onClick = onOpenProfiles,
                                leadingIcon = { ProfileAvatarBadge(profile = activeProfile, size = 18.dp) },
                                label = { Text(activeProfile.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("tabs_profile_chip")
                            )
                        }
                        FilterChip(
                            selected = sessionTopicGroupingActive,
                            onClick = {
                                onToggleTopicGroupingForSession?.invoke(showingIncognito) ?: onToggleTopicGrouping()
                            },
                            leadingIcon = { Icon(Icons.Outlined.AutoAwesomeMosaic, null, modifier = Modifier.size(16.dp)) },
                            label = { Text("Topic Groups") },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                        FilterChip(
                            selected = false,
                            onClick = { showWorkspacesDialog = true },
                            leadingIcon = { Icon(Icons.Outlined.Workspaces, null, modifier = Modifier.size(16.dp)) },
                            label = { Text("Workspaces (${workspaces.size})") },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                        FilterChip(
                            selected = false,
                            onClick = {
                                onSuspendInactiveForSession?.invoke(showingIncognito) ?: onSuspendInactive()
                            },
                            leadingIcon = { Icon(Icons.Outlined.Bedtime, null, modifier = Modifier.size(16.dp)) },
                            label = { Text("Free Memory") },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }

                // Main Grid / List / Lock Gate + Bottom Bar
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    if (isPrivateLocked) {
                        PrivateTabsLockGate(
                            onUnlock = onUnlockPrivateSession,
                            hasConfiguredPin = hasConfiguredPin,
                            onVerifyPin = onVerifyPrivatePin
                        )
                    } else if (filteredTabs.isEmpty()) {
                        NovaEmptyState(
                            title = if (showingIncognito) "No Private Tabs Open" else "No Matching Tabs",
                            description = if (showingIncognito) {
                                "Private tabs isolate cookies and clear session data when closed."
                            } else {
                                "Tap New Tab below to open a webpage."
                            },
                            icon = if (showingIncognito) Icons.Outlined.VisibilityOff else Icons.Outlined.Public,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    } else if (sessionTopicGroupingActive) {
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = 96.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            groupedTabs.forEach { (topic, topicTabs) ->
                                item(key = "header_$topic") {
                                    Text(
                                        text = "$topic (${topicTabs.size})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (showingIncognito) PrivateSecurityAccent else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                                    )
                                }
                                items(topicTabs, key = { it.id }) { tab ->
                                    CompactTabRow(
                                        tab = tab,
                                        isActive = tab.id == sessionActiveTabId,
                                        isPrivateSession = showingIncognito,
                                        nowMillis = nowMillis,
                                        onSelect = { onSelectTab(tab.id) },
                                        onClose = { onCloseTab(tab.id) },
                                        modifier = Modifier.animateItem(
                                            fadeInSpec = NovaMotion.fastSpec(animationsEnabled),
                                            placementSpec = NovaMotion.gentleSpring(animationsEnabled),
                                            fadeOutSpec = NovaMotion.fastSpec(animationsEnabled)
                                        )
                                    )
                                }
                            }
                        }
                    } else if (layout == TabOverviewLayout.COMPACT_LIST) {
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = 96.dp),
                            verticalArrangement = Arrangement.spacedBy(NovaSpacing.sm)
                        ) {
                            items(filteredTabs, key = { it.id }) { tab ->
                                CompactTabRow(
                                    tab = tab,
                                    isActive = tab.id == sessionActiveTabId,
                                    isPrivateSession = showingIncognito,
                                    nowMillis = nowMillis,
                                    onSelect = { onSelectTab(tab.id) },
                                    onClose = { onCloseTab(tab.id) },
                                    modifier = Modifier.animateItem(
                                        fadeInSpec = NovaMotion.fastSpec(animationsEnabled),
                                        placementSpec = NovaMotion.gentleSpring(animationsEnabled),
                                        fadeOutSpec = NovaMotion.fastSpec(animationsEnabled)
                                    )
                                )
                            }
                        }
                    } else {
                        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                            val columns = when {
                                maxWidth > 840.dp -> 4
                                maxWidth > 600.dp -> 3
                                else -> 2
                            }
                            LazyVerticalStaggeredGrid(
                                columns = StaggeredGridCells.Fixed(columns),
                                contentPadding = PaddingValues(bottom = 96.dp),
                                horizontalArrangement = Arrangement.spacedBy(NovaSpacing.md),
                                verticalItemSpacing = NovaSpacing.md,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("tab_overview_staggered_grid")
                            ) {
                                items(filteredTabs, key = { it.id }) { tab ->
                                    StaggeredTabPreviewCard(
                                        tab = tab,
                                        isActive = tab.id == sessionActiveTabId,
                                        isPrivateSession = showingIncognito,
                                        nowMillis = nowMillis,
                                        onSelect = { onSelectTab(tab.id) },
                                        onClose = { onCloseTab(tab.id) },
                                        modifier = Modifier.animateItem(
                                            fadeInSpec = NovaMotion.fastSpec(animationsEnabled),
                                            placementSpec = NovaMotion.gentleSpring(animationsEnabled),
                                            fadeOutSpec = NovaMotion.fastSpec(animationsEnabled)
                                        )
                                    )
                                }
                            }
                        }
                    }

                    // Undo Recently Closed Tab Bar
                    if (!isPrivateLocked && sessionRecentlyClosedTab != null) {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.inverseSurface,
                            contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                            tonalElevation = NovaElevation.level3,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 72.dp)
                                .fillMaxWidth()
                                .widthIn(max = 520.dp)
                                .testTag("undo_close_tab_bar")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Undo,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.inversePrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Closed \"${sessionRecentlyClosedTab.tab.title.ifBlank { "Tab" }}\"",
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                TextButton(
                                    onClick = {
                                        onUndoCloseTabForSession?.invoke(showingIncognito) ?: onUndoCloseTab()
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("undo_close_tab_button")
                                ) {
                                    Text(
                                        text = "Undo",
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.inversePrimary
                                    )
                                }
                            }
                        }
                    }

                    // Bottom Action Controls with Explicit Private Session Wipe
                    if (!isPrivateLocked) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(bottom = NovaSpacing.md),
                            horizontalArrangement = Arrangement.spacedBy(NovaSpacing.md),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            NovaTonalButton(
                                text = if (showingIncognito) "Wipe Private Session" else "Close All",
                                icon = Icons.Outlined.DeleteSweep,
                                onClick = {
                                    if (sessionTabs.size > 1) showCloseAllConfirm = true else onCloseAllTabs(showingIncognito)
                                },
                                containerColor = if (showingIncognito) {
                                    PrivateOledSurfaceHigh
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                contentColor = if (showingIncognito) {
                                    PrivateSecurityAccent
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                modifier = Modifier.testTag("close_all_tabs_button")
                            )

                            NovaPrimaryButton(
                                text = if (showingIncognito) "New Private Tab" else "New Tab",
                                icon = if (showingIncognito) Icons.Outlined.VisibilityOff else Icons.Outlined.Add,
                                onClick = { onNewTab(showingIncognito) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("tabs_new_tab_button")
                            )
                        }
                    }
                }
            }
        }

        if (showCloseAllConfirm) {
            NovaAlertDialog(
                title = if (showingIncognito) "Wipe private session?" else "Close all tabs?",
                onDismissRequest = { showCloseAllConfirm = false },
                confirmText = if (showingIncognito) "Wipe" else "Close All",
                onConfirm = {
                    showCloseAllConfirm = false
                    onCloseAllTabs(showingIncognito)
                },
                confirmModifier = Modifier.testTag("confirm_close_all_button")
            ) {
                Text(
                    text = if (showingIncognito) {
                        "${sessionTabs.size} private tabs and their session data will be erased. This can't be undone."
                    } else {
                        "${sessionTabs.size} tabs will be closed."
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        if (showWorkspacesDialog) {
            var workspaceName by remember { mutableStateOf("") }
            NovaAlertDialog(
                title = "Browsing Workspaces",
                onDismissRequest = { showWorkspacesDialog = false },
                confirmText = "Close",
                onConfirm = { showWorkspacesDialog = false },
                dismissText = null
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NovaTextField(
                            value = workspaceName,
                            onValueChange = { workspaceName = it },
                            label = "Workspace name",
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            enabled = workspaceName.isNotBlank(),
                            onClick = {
                                onSaveWorkspace(workspaceName)
                                workspaceName = ""
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) { Text("Save") }
                    }
                    if (workspaces.isEmpty()) {
                        Text(
                            text = "Save your current open tabs into named workspaces to restore anytime.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        workspaces.forEach { ws ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(MaterialTheme.shapes.small)
                                    .clickable {
                                        showWorkspacesDialog = false
                                        onRestoreWorkspace(ws)
                                    }
                                    .padding(vertical = 6.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(
                                        imageVector = Icons.Outlined.FolderOpen,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(ws.name, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            "${ws.tabCount} tabs",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { onDeleteWorkspace(ws.id) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete workspace")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showingIncognito) {
        NovaPrivateOledTheme {
            innerBody()
        }
    } else {
        innerBody()
    }
}

@Composable
private fun CompactTabRow(
    tab: TabSession,
    isActive: Boolean,
    isPrivateSession: Boolean,
    nowMillis: Long,
    onSelect: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalNovaGlass.current
    val haptic = LocalHapticFeedback.current
    val dismissThresholdPx = with(LocalDensity.current) { 96.dp.toPx() }
    val isIdle = tab.isSuspended || (nowMillis - tab.lastActiveAt > 10 * 60_000L && !isActive && !tab.isHomePage)
    var swipeOffset by remember { mutableFloatStateOf(0f) }
    var crossedThreshold by remember { mutableStateOf(false) }
    var isSwiping by remember { mutableStateOf(false) }
    var swipeStartMs by remember { mutableLongStateOf(0L) }
    val animationsOn = NovaMotion.rememberAnimationsEnabled()
    val renderedOffset by animateFloatAsState(
        targetValue = swipeOffset,
        animationSpec = if (isSwiping || !animationsOn) snap() else spring(dampingRatio = 0.8f, stiffness = 500f),
        label = "tab_swipe_offset"
    )
    val swipeAlpha = (1f - (abs(renderedOffset) / (dismissThresholdPx * 2.4f))).coerceIn(0.25f, 1f)

    val isPrivate = isPrivateSession || tab.isIncognito
    val cardColor = when {
        isPrivate && isActive -> PrivateOledSurfaceHigh
        isPrivate -> PrivateOledSurface
        isActive -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }
    val border = when {
        isPrivate && isActive -> BorderStroke(2.dp, PrivateSecurityAccent)
        isPrivate -> BorderStroke(1.dp, PrivateSecurityAccent.copy(alpha = 0.35f))
        isActive -> BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .offset { IntOffset(renderedOffset.roundToInt(), 0) }
            .alpha(swipeAlpha)
            .pointerInput(tab.id, dismissThresholdPx) {
                detectHorizontalDragGestures(
                    onDragStart = {
                        isSwiping = true
                        swipeStartMs = System.currentTimeMillis()
                        swipeOffset = 0f
                        crossedThreshold = false
                    },
                    onDragCancel = {
                        isSwiping = false
                        swipeOffset = 0f
                        crossedThreshold = false
                    },
                    onDragEnd = {
                        isSwiping = false
                        val elapsed = (System.currentTimeMillis() - swipeStartMs).coerceAtLeast(1L)
                        val velocity = abs(swipeOffset) / elapsed
                        val flicked = velocity > 0.8f && abs(swipeOffset) > dismissThresholdPx * 0.3f
                        if (abs(swipeOffset) > dismissThresholdPx || flicked) {
                            onClose()
                        } else {
                            swipeOffset = 0f
                        }
                        crossedThreshold = false
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        swipeOffset += dragAmount
                        val nowCrossed = abs(swipeOffset) >= dismissThresholdPx
                        if (nowCrossed && !crossedThreshold) {
                            crossedThreshold = true
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        } else if (!nowCrossed) {
                            crossedThreshold = false
                        }
                    }
                )
            }
    ) {
        Surface(
            shape = RoundedCornerShape(NovaDimensions.TabOverviewCardCornerRadius),
            color = cardColor,
            contentColor = if (isPrivate) AmoledOnSurface else MaterialTheme.colorScheme.onSurface,
            border = border,
            tonalElevation = if (isActive) NovaElevation.level2 else NovaElevation.level0,
            onClick = onSelect,
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("tab_card_${tab.id}")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (isPrivate) PrivateOledSurfaceHigh else MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (tab.favicon != null) {
                            Image(
                                bitmap = tab.favicon.asImageBitmap(),
                                contentDescription = null,
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                            )
                        } else {
                            Icon(
                                imageVector = if (isPrivate) Icons.Outlined.VisibilityOff else Icons.Outlined.Public,
                                contentDescription = null,
                                tint = if (isPrivate) PrivateSecurityAccent else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(NovaSpacing.md))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = tab.title.ifBlank { "New Tab" },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isActive) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "Active",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        } else if (isIdle) {
                            Surface(shape = RoundedCornerShape(6.dp), color = glass.warningContainer) {
                                Text(
                                    text = if (tab.isSuspended) "Sleeping" else "Inactive",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = glass.warningColor,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = if (tab.isHomePage) "NOVA Home" else BrowserUrlUtils.extractDisplayHost(tab.url),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("close_tab_${tab.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close tab",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StaggeredTabPreviewCard(
    tab: TabSession,
    isActive: Boolean,
    isPrivateSession: Boolean,
    nowMillis: Long,
    onSelect: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalNovaGlass.current
    val haptic = LocalHapticFeedback.current
    val dismissThresholdPx = with(LocalDensity.current) { 92.dp.toPx() }
    val isIdle = tab.isSuspended || (nowMillis - tab.lastActiveAt > 10 * 60_000L && !isActive && !tab.isHomePage)
    val isPrivate = isPrivateSession || tab.isIncognito

    val cardShape = RoundedCornerShape(NovaDimensions.TabOverviewCardCornerRadius)
    val border = when {
        isPrivate && isActive -> BorderStroke(2.dp, PrivateSecurityAccent)
        isPrivate -> BorderStroke(1.dp, PrivateSecurityAccent.copy(alpha = 0.35f))
        isActive -> BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
    }
    val cardContainerColor = when {
        isPrivate && isActive -> PrivateOledSurfaceHigh
        isPrivate -> PrivateOledSurface
        isActive -> MaterialTheme.colorScheme.surfaceContainerHigh
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }

    // Staggered masonry aspect height: taller preview for live/cached web pages, compact for Home/sleeping tabs
    val previewHeight = when {
        !tab.isHomePage && tab.thumbnail != null && !isIdle -> 172.dp
        !tab.isHomePage && !isIdle -> 144.dp
        else -> 114.dp
    }

    var swipeOffset by remember { mutableFloatStateOf(0f) }
    var crossedThreshold by remember { mutableStateOf(false) }
    var isSwiping by remember { mutableStateOf(false) }
    var swipeStartMs by remember { mutableLongStateOf(0L) }
    val animationsOn = NovaMotion.rememberAnimationsEnabled()
    val renderedOffset by animateFloatAsState(
        targetValue = swipeOffset,
        animationSpec = if (isSwiping || !animationsOn) snap() else spring(dampingRatio = 0.8f, stiffness = 500f),
        label = "tab_swipe_offset"
    )
    val swipeAlpha = (1f - (abs(renderedOffset) / (dismissThresholdPx * 2.4f))).coerceIn(0.25f, 1f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .offset { IntOffset(renderedOffset.roundToInt(), 0) }
            .alpha(swipeAlpha)
            .pointerInput(tab.id, dismissThresholdPx) {
                detectHorizontalDragGestures(
                    onDragStart = {
                        isSwiping = true
                        swipeStartMs = System.currentTimeMillis()
                        swipeOffset = 0f
                        crossedThreshold = false
                    },
                    onDragCancel = {
                        isSwiping = false
                        swipeOffset = 0f
                        crossedThreshold = false
                    },
                    onDragEnd = {
                        isSwiping = false
                        val elapsed = (System.currentTimeMillis() - swipeStartMs).coerceAtLeast(1L)
                        val velocity = abs(swipeOffset) / elapsed
                        val flicked = velocity > 0.8f && abs(swipeOffset) > dismissThresholdPx * 0.3f
                        if (abs(swipeOffset) > dismissThresholdPx || flicked) {
                            onClose()
                        } else {
                            swipeOffset = 0f
                        }
                        crossedThreshold = false
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        swipeOffset += dragAmount
                        val nowCrossed = abs(swipeOffset) >= dismissThresholdPx
                        if (nowCrossed && !crossedThreshold) {
                            crossedThreshold = true
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        } else if (!nowCrossed) {
                            crossedThreshold = false
                        }
                    }
                )
            }
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .clip(cardShape)
                .clickable(onClick = onSelect)
                .testTag("tab_card_${tab.id}"),
            shape = cardShape,
            color = cardContainerColor,
            contentColor = if (isPrivate) AmoledOnSurface else MaterialTheme.colorScheme.onSurface,
            border = border,
            tonalElevation = if (isActive) NovaElevation.level2 else NovaElevation.level0
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Card Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 2.dp, top = 6.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (tab.favicon != null) {
                        Image(
                            bitmap = tab.favicon.asImageBitmap(),
                            contentDescription = null,
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                        )
                    } else {
                        Icon(
                            imageVector = if (isPrivate) Icons.Outlined.VisibilityOff else Icons.Outlined.Public,
                            contentDescription = null,
                            tint = if (isPrivate) PrivateSecurityAccent else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = tab.title.ifBlank { "New Tab" },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("close_tab_${tab.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Close tab",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Live or Cached Webpage Preview Area
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(previewHeight)
                        .padding(start = 8.dp, end = 8.dp, bottom = 8.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            if (isPrivate) {
                                PrivateOledBackground
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    val thumb = tab.thumbnail
                    val displayHost = remember(tab.url, tab.isHomePage, isPrivate) {
                        when {
                            tab.isHomePage && isPrivate -> "Private Home"
                            tab.isHomePage -> "NOVA Home"
                            else -> BrowserUrlUtils.extractDisplayHost(tab.url).ifBlank { tab.url }
                        }
                    }
                    if (!tab.isHomePage && thumb != null) {
                        Image(
                            bitmap = thumb.asImageBitmap(),
                            contentDescription = "Tab preview for ${tab.title}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (displayHost.isNotBlank()) {
                            Surface(
                                shape = MaterialTheme.shapes.extraSmall,
                                color = if (isPrivate) {
                                    PrivateOledSurfaceHigh.copy(alpha = 0.92f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.92f)
                                },
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(6.dp)
                            ) {
                                Text(
                                    text = displayHost,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isPrivate) AmoledOnSurface else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(10.dp)
                        ) {
                            NovaOrbLogo(size = 38.dp)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = displayHost,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (tab.isLoading) {
                        LinearProgressIndicator(
                            progress = { (tab.progress / 100f).coerceIn(0.08f, 1f) },
                            color = if (isPrivate) PrivateSecurityAccent else MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .height(3.dp)
                        )
                    }

                    if (isActive && !tab.isRendererCrashed) {
                        Surface(
                            shape = MaterialTheme.shapes.extraSmall,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(6.dp)
                        ) {
                            Text(
                                text = "Active",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    if (tab.isRendererCrashed) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(8.dp)
                        ) {
                            Text(
                                text = "Crashed • Tap to recover",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    } else if (isIdle) {
                        Surface(
                            shape = MaterialTheme.shapes.extraSmall,
                            color = glass.warningContainer,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(6.dp)
                        ) {
                            Text(
                                text = if (tab.isSuspended) "Sleeping" else "Inactive",
                                style = MaterialTheme.typography.labelSmall,
                                color = glass.warningColor,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    } else if (isPrivate && !tab.isHomePage) {
                        Surface(
                            shape = MaterialTheme.shapes.extraSmall,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(6.dp)
                        ) {
                            Text(
                                text = "Private",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PrivateTabsLockGate(
    onUnlock: () -> Unit,
    hasConfiguredPin: Boolean = false,
    onVerifyPin: (String) -> Boolean = { false },
    modifier: Modifier = Modifier
) {
    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf(false) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = maxHeight)
                .verticalScroll(rememberScrollState())
                .padding(NovaSpacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = PrivateOledSurface,
                contentColor = AmoledOnSurface,
                border = BorderStroke(1.dp, PrivateOledBorder),
                tonalElevation = NovaElevation.level1,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 480.dp)
                    .testTag("private_tab_lock_gate")
            ) {
                Column(
                    modifier = Modifier.padding(NovaSpacing.xl),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(56.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                    Text(
                        text = "Private Tabs Locked",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (hasConfiguredPin) {
                            "Authenticate with biometrics, device screen lock, or your NOVA PIN every time you access private tabs."
                        } else {
                            "Biometric authentication or device screen lock is required every time you access private tabs."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    NovaPrimaryButton(
                        text = "Unlock with Biometrics / Device Lock",
                        onClick = onUnlock,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("unlock_private_tabs_button")
                    )

                    if (hasConfiguredPin) {
                        OutlinedTextField(
                            value = pinInput,
                            onValueChange = { next ->
                                if (next.length <= 6 && next.all { it.isDigit() }) {
                                    pinInput = next
                                    pinError = false
                                }
                            },
                            label = { Text("Or enter NOVA PIN") },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            isError = pinError,
                            supportingText = if (pinError) {
                                { Text("Incorrect NOVA PIN") }
                            } else null,
                            singleLine = true,
                            colors = novaOutlinedTextFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("private_tab_pin_input")
                        )
                        OutlinedButton(
                            enabled = pinInput.length >= 4,
                            onClick = {
                                if (!onVerifyPin(pinInput)) {
                                    pinError = true
                                } else {
                                    pinInput = ""
                                    pinError = false
                                }
                            },
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("private_tab_pin_unlock_button")
                        ) {
                            Text("Unlock with NOVA PIN")
                        }
                    }
                }
            }
        }
    }
}
