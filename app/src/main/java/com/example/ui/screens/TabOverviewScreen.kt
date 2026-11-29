package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.offset
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Undo
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Workspaces
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import com.example.ui.RecentlyClosedTab
import kotlin.math.abs
import kotlin.math.roundToInt
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.browser.BrowserUrlUtils
import com.example.browser.TabSession
import com.example.data.db.BrowserProfileEntity
import com.example.data.db.WorkspaceEntity
import com.example.data.settings.TabOverviewLayout
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GlassIconButton
import com.example.ui.theme.LocalNovaGlass
import com.example.ui.theme.NovaOrbLogo
import com.example.ui.theme.novaOutlinedTextFieldColors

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
    onOpenProfiles: () -> Unit = {}
) {
    val glass = LocalNovaGlass.current
    val activeTab = tabs.firstOrNull { it.id == activeTabId }
    // Persist segment choice across tab closures so closing a Normal or Private tab never flips views unexpectedly.
    var showingIncognito by remember {
        mutableStateOf(initialShowingIncognito ?: (activeTab?.isIncognito ?: false))
    }
    LaunchedEffect(showingIncognito) {
        onPrivateSegmentChanged(showingIncognito)
    }
    var searchQuery by remember { mutableStateOf("") }
    var showMenu by remember { mutableStateOf(false) }
    var showWorkspacesDialog by remember { mutableStateOf(false) }

    val normalCount = normalTabs.size
    val incognitoCount = privateTabs.size
    val sessionTabs = if (showingIncognito) privateTabs else normalTabs
    val sessionActiveTabId = if (showingIncognito) activePrivateTabId.orEmpty() else activeNormalTabId
    val sessionTopicGroupingActive = if (showingIncognito) isPrivateTopicGroupingActive else isNormalTopicGroupingActive
    val sessionRecentlyClosedTab = if (showingIncognito) privateRecentlyClosedTab else normalRecentlyClosedTab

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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            GlassIconButton(
                icon = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = "Back to browser",
                onClick = onBack,
                modifier = Modifier.testTag("tabs_back_button")
            )

            GlassCard(shape = RoundedCornerShape(50), elevated = true) {
                Row(modifier = Modifier.padding(4.dp)) {
                    TabSegmentPill(
                        label = "Tabs ($normalCount)",
                        selected = !showingIncognito,
                        onClick = {
                            showingIncognito = false
                            onPrivateSegmentChanged(false)
                        },
                        modifier = Modifier.testTag("segment_normal_tabs")
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    TabSegmentPill(
                        label = "Private ($incognitoCount)",
                        selected = showingIncognito,
                        onClick = {
                            showingIncognito = true
                            onPrivateSegmentChanged(true)
                        },
                        modifier = Modifier.testTag("segment_incognito_tabs")
                    )
                }
            }

            Box {
                GlassIconButton(
                    icon = Icons.Outlined.MoreVert,
                    contentDescription = "Tab options",
                    onClick = { showMenu = true },
                    modifier = Modifier.testTag("tabs_more_button")
                )
                DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                    DropdownMenuItem(
                        text = { Text(if (layout == TabOverviewLayout.GRID) "Compact List View" else "Visual Grid View") },
                        leadingIcon = { Icon(if (layout == TabOverviewLayout.GRID) Icons.AutoMirrored.Outlined.ViewList else Icons.Outlined.GridView, null) },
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

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search tabs by title, URL, or page text") },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    Icon(Icons.Outlined.Close, contentDescription = "Clear search", modifier = Modifier.clickable { searchQuery = "" })
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(24.dp),
            colors = novaOutlinedTextFieldColors(
                focusedContainerColor = glass.glassSurfaceElevated,
                unfocusedContainerColor = glass.glassSurface,
                focusedBorderColor = glass.accent,
                unfocusedBorderColor = glass.glassBorder
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("search_tabs_input")
        )

        // Intelligent Tab Management Quick Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!showingIncognito && activeProfile != null) {
                FilterChip(
                    selected = false,
                    onClick = onOpenProfiles,
                    leadingIcon = { ProfileAvatarBadge(profile = activeProfile, size = 18.dp) },
                    label = { Text(activeProfile.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.testTag("tabs_profile_chip")
                )
            }
            FilterChip(
                selected = sessionTopicGroupingActive,
                onClick = {
                    onToggleTopicGroupingForSession?.invoke(showingIncognito) ?: onToggleTopicGrouping()
                },
                leadingIcon = { Icon(Icons.Outlined.AutoAwesomeMosaic, null, modifier = Modifier.size(16.dp)) },
                label = { Text("Topic Groups") }
            )
            FilterChip(
                selected = false,
                onClick = { showWorkspacesDialog = true },
                leadingIcon = { Icon(Icons.Outlined.Workspaces, null, modifier = Modifier.size(16.dp)) },
                label = { Text("Workspaces (${workspaces.size})") }
            )
            FilterChip(
                selected = false,
                onClick = {
                    onSuspendInactiveForSession?.invoke(showingIncognito) ?: onSuspendInactive()
                },
                leadingIcon = { Icon(Icons.Outlined.Bedtime, null, modifier = Modifier.size(16.dp)) },
                label = { Text("Free Memory") }
            )
        }

        Box(modifier = Modifier.weight(1f)) {
            if (showingIncognito && privateTabLockEnabled && !isPrivateSessionUnlocked) {
                PrivateTabsLockGate(
                    onUnlock = onUnlockPrivateSession,
                    hasConfiguredPin = hasConfiguredPin,
                    onVerifyPin = onVerifyPrivatePin
                )
            } else if (filteredTabs.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = if (showingIncognito) Icons.Outlined.VisibilityOff else Icons.Outlined.Public,
                            contentDescription = null,
                            tint = glass.accent,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(if (showingIncognito) "No Private Tabs Open" else "No Matching Tabs", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (showingIncognito) "Private tabs isolate cookies & wipe session data on close" else "Tap + New Tab below to start browsing",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else if (sessionTopicGroupingActive) {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 84.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    groupedTabs.forEach { (topic, topicTabs) ->
                        item(key = "header_$topic") {
                            Text(
                                text = "$topic (${topicTabs.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = glass.accent,
                                modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                            )
                        }
                        items(topicTabs, key = { it.id }) { tab ->
                            CompactTabRow(
                                tab = tab,
                                isActive = tab.id == sessionActiveTabId,
                                nowMillis = nowMillis,
                                onSelect = { onSelectTab(tab.id) },
                                onClose = { onCloseTab(tab.id) }
                            )
                        }
                    }
                }
            } else if (layout == TabOverviewLayout.COMPACT_LIST) {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 84.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredTabs, key = { it.id }) { tab ->
                        CompactTabRow(
                            tab = tab,
                            isActive = tab.id == sessionActiveTabId,
                            nowMillis = nowMillis,
                            onSelect = { onSelectTab(tab.id) },
                            onClose = { onCloseTab(tab.id) }
                        )
                    }
                }
            } else {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val columns = when {
                        maxWidth > 720.dp -> 4
                        maxWidth > 500.dp -> 3
                        else -> 2
                    }
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(columns),
                        contentPadding = PaddingValues(bottom = 84.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filteredTabs, key = { it.id }) { tab ->
                            TabPreviewCard(
                                tab = tab,
                                isActive = tab.id == sessionActiveTabId,
                                nowMillis = nowMillis,
                                onSelect = { onSelectTab(tab.id) },
                                onClose = { onCloseTab(tab.id) }
                            )
                        }
                    }
                }
            }

            if (sessionRecentlyClosedTab != null) {
                GlassCard(
                    shape = RoundedCornerShape(20.dp),
                    elevated = true,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 68.dp)
                        .fillMaxWidth(0.95f)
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
                                Icons.Outlined.Undo,
                                contentDescription = null,
                                tint = glass.accent,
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
                            modifier = Modifier.testTag("undo_close_tab_button")
                        ) {
                            Text("Undo", fontWeight = FontWeight.Bold, color = glass.accent)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassCard(
                    shape = RoundedCornerShape(24.dp),
                    elevated = true,
                    onClick = { onCloseAllTabs(showingIncognito) },
                    modifier = Modifier.testTag("close_all_tabs_button")
                ) {
                    Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Close All", style = MaterialTheme.typography.labelLarge)
                    }
                }

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(24.dp))
                        .clickable { onNewTab(showingIncognito) }
                        .testTag("tabs_new_tab_button"),
                    shape = RoundedCornerShape(24.dp),
                    color = glass.accent
                ) {
                    Row(modifier = Modifier.padding(vertical = 13.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (showingIncognito) Icons.Outlined.VisibilityOff else Icons.Outlined.Add,
                            contentDescription = null,
                            tint = glass.onAccent,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (showingIncognito) "New Private Tab" else "New Tab",
                            style = MaterialTheme.typography.labelLarge,
                            color = glass.onAccent
                        )
                    }
                }
            }
        }
    }

    if (showWorkspacesDialog) {
        var workspaceName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showWorkspacesDialog = false },
            title = { Text("Browsing Workspaces") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = workspaceName,
                            onValueChange = { workspaceName = it },
                            label = { Text("Workspace name") },
                            singleLine = true,
                            colors = novaOutlinedTextFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            enabled = workspaceName.isNotBlank(),
                            onClick = {
                                onSaveWorkspace(workspaceName)
                                workspaceName = ""
                            }
                        ) { Text("Save") }
                    }
                    if (workspaces.isEmpty()) {
                        Text("Save your current open tabs into named workspaces to restore anytime.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        workspaces.forEach { ws ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        showWorkspacesDialog = false
                                        onRestoreWorkspace(ws)
                                    }
                                    .padding(vertical = 6.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Outlined.FolderOpen, null, tint = glass.accent, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(ws.name, fontWeight = FontWeight.SemiBold)
                                        Text("${ws.tabCount} tabs", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                IconButton(onClick = { onDeleteWorkspace(ws.id) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete workspace")
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showWorkspacesDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun CompactTabRow(
    tab: TabSession,
    isActive: Boolean,
    nowMillis: Long,
    onSelect: () -> Unit,
    onClose: () -> Unit
) {
    val glass = LocalNovaGlass.current
    val dismissThresholdPx = with(LocalDensity.current) { 96.dp.toPx() }
    val isIdle = tab.isSuspended || (nowMillis - tab.lastActiveAt > 10 * 60_000L && !isActive && !tab.isHomePage)
    var swipeOffset by remember { mutableFloatStateOf(0f) }
    val swipeAlpha = (1f - (abs(swipeOffset) / (dismissThresholdPx * 2.4f))).coerceIn(0.25f, 1f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .offset { IntOffset(swipeOffset.roundToInt(), 0) }
            .alpha(swipeAlpha)
            .pointerInput(tab.id, dismissThresholdPx) {
                detectHorizontalDragGestures(
                    onDragStart = { swipeOffset = 0f },
                    onDragCancel = { swipeOffset = 0f },
                    onDragEnd = {
                        if (abs(swipeOffset) > dismissThresholdPx) {
                            onClose()
                        }
                        swipeOffset = 0f
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        swipeOffset += dragAmount
                    }
                )
            }
    ) {
        GlassCard(
            shape = RoundedCornerShape(18.dp),
            elevated = isActive,
            onClick = onSelect,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("tab_card_${tab.id}")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (tab.favicon != null) {
                    Image(bitmap = tab.favicon.asImageBitmap(), contentDescription = null, modifier = Modifier.size(20.dp).clip(CircleShape))
                } else {
                    Icon(
                        imageVector = if (tab.isIncognito) Icons.Outlined.VisibilityOff else Icons.Outlined.Public,
                        contentDescription = null,
                        tint = glass.accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = tab.title.ifBlank { "New Tab" },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isIdle) {
                            Surface(shape = RoundedCornerShape(6.dp), color = glass.warningContainer) {
                                Text(
                                    text = if (tab.isSuspended) "Suspended" else "Inactive",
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
                IconButton(onClick = onClose, modifier = Modifier.size(32.dp).testTag("close_tab_${tab.id}")) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close tab", modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun TabSegmentPill(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val glass = LocalNovaGlass.current
    Surface(
        modifier = modifier.clip(RoundedCornerShape(50)).clickable(onClick = onClick),
        shape = RoundedCornerShape(50),
        color = if (selected) glass.accent else Color.Transparent
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) glass.onAccent else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun TabPreviewCard(
    tab: TabSession,
    isActive: Boolean,
    nowMillis: Long,
    onSelect: () -> Unit,
    onClose: () -> Unit
) {
    val glass = LocalNovaGlass.current
    val dismissThresholdPx = with(LocalDensity.current) { 92.dp.toPx() }
    val border = if (isActive) BorderStroke(2.dp, glass.accent) else BorderStroke(1.dp, glass.glassBorder)
    val isIdle = tab.isSuspended || (nowMillis - tab.lastActiveAt > 10 * 60_000L && !isActive && !tab.isHomePage)
    var swipeOffset by remember { mutableFloatStateOf(0f) }
    val swipeAlpha = (1f - (abs(swipeOffset) / (dismissThresholdPx * 2.4f))).coerceIn(0.25f, 1f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .offset { IntOffset(swipeOffset.roundToInt(), 0) }
            .alpha(swipeAlpha)
            .pointerInput(tab.id, dismissThresholdPx) {
                detectHorizontalDragGestures(
                    onDragStart = { swipeOffset = 0f },
                    onDragCancel = { swipeOffset = 0f },
                    onDragEnd = {
                        if (abs(swipeOffset) > dismissThresholdPx) {
                            onClose()
                        }
                        swipeOffset = 0f
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        swipeOffset += dragAmount
                    }
                )
            }
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(215.dp)
                .clip(RoundedCornerShape(20.dp))
                .clickable(onClick = onSelect)
                .testTag("tab_card_${tab.id}"),
            shape = RoundedCornerShape(20.dp),
            color = glass.glassSurfaceElevated,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = border
        ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 6.dp, top = 8.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (tab.favicon != null) {
                    Image(bitmap = tab.favicon.asImageBitmap(), contentDescription = null, modifier = Modifier.size(18.dp).clip(CircleShape))
                } else {
                    Icon(
                        imageVector = if (tab.isIncognito) Icons.Outlined.VisibilityOff else Icons.Outlined.Public,
                        contentDescription = null,
                        tint = glass.accent,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = tab.title.ifBlank { "New Tab" },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onClose)
                        .testTag("close_tab_${tab.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close tab", modifier = Modifier.size(16.dp))
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 8.dp, end = 8.dp, bottom = 8.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (tab.isIncognito) Brush.verticalGradient(listOf(Color(0xFF1A1633), Color(0xFF0E0B1D)))
                        else Brush.verticalGradient(listOf(glass.accentSoft.copy(alpha = 0.55f), glass.glassSurface))
                    ),
                contentAlignment = Alignment.Center
            ) {
                val thumb = tab.thumbnail
                val displayHost = remember(tab.url, tab.isHomePage, tab.isIncognito) {
                    when {
                        tab.isHomePage && tab.isIncognito -> "Private Home"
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
                            shape = RoundedCornerShape(8.dp),
                            color = Color.Black.copy(alpha = 0.62f),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(6.dp)
                        ) {
                            Text(
                                text = displayHost,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(10.dp)) {
                        NovaOrbLogo(size = 40.dp)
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
                        color = glass.accent,
                        trackColor = Color.Transparent,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .height(3.dp)
                    )
                }
                if (tab.isRendererCrashed) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = glass.errorColor.copy(alpha = 0.88f),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = "Crashed • Tap to recover",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                } else if (isIdle) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color.Black.copy(alpha = 0.65f),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(6.dp)
                    ) {
                        Text(
                            text = if (tab.isSuspended) "Sleeping" else "Inactive",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                } else if (tab.isIncognito && !tab.isHomePage) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color.Black.copy(alpha = 0.65f),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(6.dp)
                    ) {
                        Text(
                            text = "Private",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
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
    val glass = LocalNovaGlass.current
    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        GlassCard(
            shape = RoundedCornerShape(24.dp),
            elevated = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("private_tab_lock_gate")
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = glass.accentSoft,
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = glass.accent,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
                Text(
                    text = "Private Tabs Locked",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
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
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable(onClick = onUnlock)
                        .testTag("unlock_private_tabs_button"),
                    shape = RoundedCornerShape(20.dp),
                    color = glass.accent
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 13.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Unlock with Biometrics / Device Lock",
                            style = MaterialTheme.typography.labelLarge,
                            color = glass.onAccent,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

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
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("private_tab_pin_unlock_button")
                    ) {
                        Text("Unlock with NOVA PIN")
                    }
                }
            }
        }
    }
}
