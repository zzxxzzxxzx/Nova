package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Audiotrack
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LowPriority
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PauseCircleOutline
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.browser.BrowserUrlUtils
import com.example.data.db.BookmarkEntity
import com.example.data.db.DownloadCategory
import com.example.data.db.DownloadEntity
import com.example.data.db.DownloadPriority
import com.example.data.db.DownloadStatus
import com.example.data.db.HistoryEntity
import com.example.downloads.DownloadLiveMetrics
import com.example.media.MediaItem
import com.example.media.MediaLibraryManager
import com.example.ui.components.NovaCard
import com.example.ui.components.NovaEmptyState
import com.example.ui.components.NovaLinearProgress
import com.example.ui.components.NovaSegmentedControl
import com.example.ui.components.NovaTonalIconButton
import com.example.ui.components.NovaTopAppBar
import com.example.ui.theme.NovaSpacing
import com.example.ui.theme.NovaContentMaxWidth
import com.example.ui.theme.novaOutlinedTextFieldColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookmarksScreen(
    bookmarks: List<BookmarkEntity>,
    onOpenUrl: (String) -> Unit,
    onAddBookmark: (String, String) -> Unit,
    onDeleteBookmark: (Long) -> Unit,
    onBack: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }

    val filtered = remember(bookmarks, query) {
        bookmarks.filter {
            query.isBlank() ||
                it.title.contains(query, ignoreCase = true) ||
                it.url.contains(query, ignoreCase = true)
        }
    }

    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            NovaTopAppBar(
                title = "Bookmarks",
                subtitle = if (bookmarks.isNotEmpty()) "${bookmarks.size} saved" else null,
                onNavigateBack = onBack,
                navigationIconModifier = Modifier.testTag("bookmarks_back_button"),
                scrollBehavior = scrollBehavior,
                actions = {
                    NovaTonalIconButton(
                        icon = Icons.Outlined.Add,
                        contentDescription = "Add bookmark",
                        onClick = { showAddDialog = true },
                        modifier = Modifier.testTag("bookmarks_add_button")
                    )
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = NovaContentMaxWidth)
                    .padding(horizontal = NovaSpacing.lg)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search bookmarks") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(
                                onClick = { query = "" },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = CircleShape,
                    colors = novaOutlinedTextFieldColors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(NovaSpacing.md))

                if (filtered.isEmpty()) {
                    NovaEmptyState(
                        icon = Icons.Outlined.Bookmarks,
                        title = if (bookmarks.isEmpty()) "No bookmarks yet" else "No matching bookmarks",
                        description = if (bookmarks.isEmpty()) {
                            "Save your favorite websites from the browser menu or tap + above."
                        } else {
                            "Try a different title or web address."
                        }
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(NovaSpacing.sm),
                        contentPadding = PaddingValues(bottom = NovaSpacing.xxl)
                    ) {
                        items(filtered, key = { it.id }) { bm ->
                            NovaCard(
                                shape = MaterialTheme.shapes.large,
                                onClick = { onOpenUrl(bm.url) },
                                contentPadding = PaddingValues(horizontal = NovaSpacing.lg, vertical = NovaSpacing.md)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Outlined.Bookmarks,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(NovaSpacing.md))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = bm.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = bm.url,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteBookmark(bm.id) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete bookmark")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var title by remember { mutableStateOf("") }
        var url by remember { mutableStateOf("https://") }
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
        com.example.ui.components.NovaAlertDialog(
            title = "New Bookmark",
            icon = Icons.Outlined.Bookmarks,
            onDismissRequest = { showAddDialog = false },
            confirmText = "Save",
            confirmEnabled = isValidUrl,
            onConfirm = {
                val resolvedTitle = title.trim().ifBlank { BrowserUrlUtils.extractDisplayHost(candidateUrl) }
                onAddBookmark(resolvedTitle, candidateUrl)
                showAddDialog = false
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(NovaSpacing.sm)) {
                com.example.ui.components.NovaTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = "Title",
                    modifier = Modifier.fillMaxWidth()
                )
                com.example.ui.components.NovaTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = "URL",
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    history: List<HistoryEntity>,
    onOpenUrl: (String) -> Unit,
    onDeleteItem: (Long) -> Unit,
    onClearAll: () -> Unit,
    onBack: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var showClearConfirm by remember { mutableStateOf(false) }
    val filtered = remember(history, query) {
        history.filter {
            query.isBlank() ||
                it.title.contains(query, ignoreCase = true) ||
                it.url.contains(query, ignoreCase = true)
        }
    }
    val formatter = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }

    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            NovaTopAppBar(
                title = "History",
                subtitle = if (history.isNotEmpty()) "${history.size} visits" else null,
                onNavigateBack = onBack,
                navigationIconModifier = Modifier.testTag("history_back_button"),
                scrollBehavior = scrollBehavior,
                actions = {
                    if (history.isNotEmpty()) {
                        NovaTonalIconButton(
                            icon = Icons.Outlined.DeleteSweep,
                            contentDescription = "Clear all history",
                            onClick = { showClearConfirm = true },
                            modifier = Modifier.testTag("history_clear_button")
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = NovaContentMaxWidth)
                    .padding(horizontal = NovaSpacing.lg)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search history") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(
                                onClick = { query = "" },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = CircleShape,
                    colors = novaOutlinedTextFieldColors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(NovaSpacing.md))

                if (filtered.isEmpty()) {
                    NovaEmptyState(
                        icon = Icons.Outlined.History,
                        title = if (history.isEmpty()) "No browsing history" else "No matching history",
                        description = if (history.isEmpty()) {
                            "Visited pages in normal tabs appear here. Incognito visits are never recorded."
                        } else {
                            "Try another keyword or clear your search filter."
                        }
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(NovaSpacing.sm),
                        contentPadding = PaddingValues(bottom = NovaSpacing.xxl)
                    ) {
                        items(filtered, key = { it.id }) { item ->
                            NovaCard(
                                shape = MaterialTheme.shapes.large,
                                onClick = { onOpenUrl(item.url) },
                                contentPadding = PaddingValues(horizontal = NovaSpacing.lg, vertical = NovaSpacing.md)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = item.url,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = formatter.format(Date(item.visitedAt)),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteItem(item.id) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Outlined.Close, contentDescription = "Remove entry")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showClearConfirm) {
        com.example.ui.components.NovaAlertDialog(
            title = "Clear Browsing History?",
            icon = Icons.Outlined.DeleteSweep,
            onDismissRequest = { showClearConfirm = false },
            confirmText = "Clear All",
            onConfirm = {
                showClearConfirm = false
                onClearAll()
            }
        ) {
            Text(
                text = "This removes all ${history.size} recorded visits from normal browsing history.",
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadsScreen(
    downloads: List<DownloadEntity>,
    storageBytes: Long,
    wifiOnlyMode: Boolean,
    downloadLocationSummary: String = "Android Public Downloads / NOVA",
    hasCustomFolder: Boolean = false,
    liveMetrics: Map<Long, DownloadLiveMetrics> = emptyMap(),
    maxConcurrentDownloads: Int = 2,
    onChangeConcurrency: (Int) -> Unit = {},
    onChangeDownloadFolder: () -> Unit = {},
    onRestoreDefaultDownloadFolder: () -> Unit = {},
    onPause: (Long) -> Unit,
    onResume: (Long) -> Unit,
    onRetry: (Long) -> Unit = {},
    onChangePriority: (Long, DownloadPriority) -> Unit = { _, _ -> },
    onCancel: (Long) -> Unit,
    onOpenFile: (DownloadEntity) -> Unit,
    onShareFile: (DownloadEntity) -> Unit = {},
    onDeleteRecord: (Long) -> Unit,
    onClearAll: () -> Unit,
    mediaLibraryManager: MediaLibraryManager? = null,
    onRenameMediaFile: (MediaItem, String) -> Unit = { _, _ -> },
    onDeleteMediaFile: (MediaItem) -> Unit = {},
    onBack: () -> Unit
) {
    var selectedScreenTab by remember { mutableIntStateOf(0) } // 0: Queue, 1: Media Library

    // Queue tab state
    var selectedQueueCategory by remember { mutableStateOf(DownloadCategory.ALL) }
    var queueSearchQuery by remember { mutableStateOf("") }
    var priorityDialogDownloadId by remember { mutableStateOf<Long?>(null) }
    var currentSelectedPriority by remember { mutableStateOf(DownloadPriority.NORMAL) }

    // Media Library tab state
    var mediaItems by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var selectedMediaCategory by remember { mutableStateOf(DownloadCategory.ALL) }
    var mediaSearchQuery by remember { mutableStateOf("") }
    var isGridView by remember { mutableStateOf(true) }
    var mediaSortOption by remember { mutableStateOf(MediaSortOption.DATE_DESC) }
    var showSortMenu by remember { mutableStateOf(false) }

    // Dialog states for Media
    var previewMediaItem by remember { mutableStateOf<MediaItem?>(null) }
    var detailsMediaItem by remember { mutableStateOf<MediaItem?>(null) }
    var renameMediaItem by remember { mutableStateOf<MediaItem?>(null) }

    LaunchedEffect(downloads, mediaLibraryManager) {
        if (mediaLibraryManager != null) {
            mediaItems = mediaLibraryManager.loadMediaItems(downloads)
        }
    }

    val filteredQueue = remember(downloads, selectedQueueCategory, queueSearchQuery) {
        downloads.filter { dl ->
            val catMatch = selectedQueueCategory == DownloadCategory.ALL || dl.category == selectedQueueCategory.name
            val textMatch = queueSearchQuery.isBlank() ||
                dl.fileName.contains(queueSearchQuery, ignoreCase = true) ||
                dl.url.contains(queueSearchQuery, ignoreCase = true)
            catMatch && textMatch
        }
    }

    val filteredMedia = remember(mediaItems, selectedMediaCategory, mediaSearchQuery, mediaSortOption) {
        val filtered = mediaItems.filter { item ->
            val catMatch = selectedMediaCategory == DownloadCategory.ALL || item.category == selectedMediaCategory
            val textMatch = mediaSearchQuery.isBlank() || item.fileName.contains(mediaSearchQuery, ignoreCase = true)
            catMatch && textMatch
        }
        when (mediaSortOption) {
            MediaSortOption.DATE_DESC -> filtered.sortedByDescending { it.createdAt }
            MediaSortOption.DATE_ASC -> filtered.sortedBy { it.createdAt }
            MediaSortOption.NAME_ASC -> filtered.sortedBy { it.fileName.lowercase(Locale.ROOT) }
            MediaSortOption.SIZE_DESC -> filtered.sortedByDescending { it.sizeBytes }
        }
    }

    val activeQueueCount = remember(downloads) {
        downloads.count { it.status == "RUNNING" || it.status == "PENDING" || it.status == "PAUSED" }
    }

    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            NovaTopAppBar(
                title = "Downloads & Media",
                subtitle = if (selectedScreenTab == 0) {
                    "${formatBytes(storageBytes)} • ${downloads.size} file${if (downloads.size == 1) "" else "s"}"
                } else {
                    "${mediaItems.size} media item${if (mediaItems.size == 1) "" else "s"}"
                },
                navigationIconModifier = Modifier.testTag("downloads_back_button"),
                scrollBehavior = scrollBehavior,
                onNavigateBack = onBack,
                actions = {
                    if (downloads.isNotEmpty() && selectedScreenTab == 0) {
                        IconButton(
                            onClick = onClearAll,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteSweep,
                                contentDescription = "Clear download history"
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = NovaContentMaxWidth)
                    .align(Alignment.TopCenter)
                    .padding(horizontal = NovaSpacing.lg)
            ) {
                PrimaryTabRow(
                    selectedTabIndex = selectedScreenTab,
                    containerColor = Color.Transparent,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Tab(
                        selected = selectedScreenTab == 0,
                        onClick = { selectedScreenTab = 0 },
                        text = { Text("Download Queue ($activeQueueCount)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.testTag("downloads_queue_tab")
                    )
                    Tab(
                        selected = selectedScreenTab == 1,
                        onClick = { selectedScreenTab = 1 },
                        text = { Text("Media Library (${mediaItems.size})", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.testTag("downloads_media_library_tab")
                    )
                }

                Spacer(modifier = Modifier.height(NovaSpacing.md))

                if (selectedScreenTab == 0) {
                    // ==================== TAB 0: DOWNLOAD QUEUE ====================
                    NovaCard(
                        shape = MaterialTheme.shapes.large,
                        contentPadding = PaddingValues(NovaSpacing.md)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(NovaSpacing.md)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Outlined.Storage,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(NovaSpacing.sm))
                                    Text(
                                        text = "Storage: ${formatBytes(storageBytes)} • ${downloads.size} item(s)",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                                if (wifiOnlyMode) {
                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        color = MaterialTheme.colorScheme.secondaryContainer
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = NovaSpacing.sm, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Wifi,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "Wi-Fi only",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                        }
                                    }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(NovaSpacing.xs)) {
                                Text(
                                    text = "Concurrent downloads limit",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                NovaSegmentedControl(
                                    options = listOf(1, 2, 3, 4),
                                    selectedOption = maxConcurrentDownloads,
                                    onOptionSelected = onChangeConcurrency,
                                    labelProvider = { "$it" }
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.FolderOpen,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(NovaSpacing.sm))
                                    Text(
                                        text = downloadLocationSummary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(NovaSpacing.xs)) {
                                    TextButton(
                                        onClick = onChangeDownloadFolder,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("downloads_change_folder_button")
                                    ) {
                                        Text("Change")
                                    }
                                    if (hasCustomFolder) {
                                        TextButton(
                                            onClick = onRestoreDefaultDownloadFolder,
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("downloads_default_folder_button")
                                        ) {
                                            Text("Default")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(NovaSpacing.md))

                    OutlinedTextField(
                        value = queueSearchQuery,
                        onValueChange = { queueSearchQuery = it },
                        placeholder = { Text("Search download queue") },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        trailingIcon = {
                            if (queueSearchQuery.isNotBlank()) {
                                IconButton(
                                    onClick = { queueSearchQuery = "" },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = CircleShape,
                        colors = novaOutlinedTextFieldColors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(vertical = NovaSpacing.sm),
                        horizontalArrangement = Arrangement.spacedBy(NovaSpacing.sm)
                    ) {
                        DownloadCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = selectedQueueCategory == cat,
                                onClick = { selectedQueueCategory = cat },
                                label = { Text(cat.label) }
                            )
                        }
                    }

                    if (filteredQueue.isEmpty()) {
                        NovaEmptyState(
                            icon = Icons.Outlined.Download,
                            title = "No matching downloads",
                            description = "Downloaded files are queued with priority dispatching and auto-retry on network interruptions."
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = NovaSpacing.xxl),
                            verticalArrangement = Arrangement.spacedBy(NovaSpacing.md)
                        ) {
                            items(filteredQueue, key = { it.id }) { item ->
                                DownloadQueueItemCard(
                                    item = item,
                                    metrics = liveMetrics[item.id],
                                    onPause = { onPause(item.id) },
                                    onResume = { onResume(item.id) },
                                    onRetry = { onRetry(item.id) },
                                    onCancel = { onCancel(item.id) },
                                    onOpenFile = { onOpenFile(item) },
                                    onShareFile = { onShareFile(item) },
                                    onDeleteRecord = { onDeleteRecord(item.id) },
                                    onPickPriority = { prio ->
                                        currentSelectedPriority = prio
                                        priorityDialogDownloadId = item.id
                                    }
                                )
                            }
                        }
                    }
                } else {
                    // ==================== TAB 1: MEDIA LIBRARY ====================
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(NovaSpacing.sm)
                    ) {
                        OutlinedTextField(
                            value = mediaSearchQuery,
                            onValueChange = { mediaSearchQuery = it },
                            placeholder = { Text("Search media files") },
                            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                            trailingIcon = {
                                if (mediaSearchQuery.isNotBlank()) {
                                    IconButton(
                                        onClick = { mediaSearchQuery = "" },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = CircleShape,
                            colors = novaOutlinedTextFieldColors(
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("media_search_text_field")
                        )

                        NovaTonalIconButton(
                            icon = if (isGridView) Icons.AutoMirrored.Outlined.ViewList else Icons.Outlined.GridView,
                            contentDescription = "Toggle Grid or List view",
                            onClick = { isGridView = !isGridView }
                        )

                        Box {
                            NovaTonalIconButton(
                                icon = Icons.AutoMirrored.Outlined.Sort,
                                contentDescription = "Sort media",
                                onClick = { showSortMenu = true }
                            )
                            DropdownMenu(
                                expanded = showSortMenu,
                                onDismissRequest = { showSortMenu = false }
                            ) {
                                MediaSortOption.entries.forEach { option ->
                                    val label = when (option) {
                                        MediaSortOption.DATE_DESC -> "Date (Newest first)"
                                        MediaSortOption.DATE_ASC -> "Date (Oldest first)"
                                        MediaSortOption.NAME_ASC -> "Name (A to Z)"
                                        MediaSortOption.SIZE_DESC -> "Size (Largest first)"
                                    }
                                    DropdownMenuItem(
                                        text = { Text(label) },
                                        leadingIcon = if (mediaSortOption == option) {
                                            { Icon(Icons.Outlined.Check, contentDescription = null) }
                                        } else null,
                                        onClick = {
                                            mediaSortOption = option
                                            showSortMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(vertical = NovaSpacing.sm),
                        horizontalArrangement = Arrangement.spacedBy(NovaSpacing.sm)
                    ) {
                        listOf(
                            DownloadCategory.ALL,
                            DownloadCategory.IMAGES,
                            DownloadCategory.MEDIA,
                            DownloadCategory.DOCUMENTS,
                            DownloadCategory.ARCHIVES,
                            DownloadCategory.APPLICATIONS,
                            DownloadCategory.OTHER
                        ).forEach { cat ->
                            FilterChip(
                                selected = selectedMediaCategory == cat,
                                onClick = { selectedMediaCategory = cat },
                                label = { Text(cat.label) }
                            )
                        }
                    }

                    if (filteredMedia.isEmpty()) {
                        NovaEmptyState(
                            icon = Icons.Outlined.Image,
                            title = "No media files found",
                            description = "Images, videos, and audio downloaded with NOVA appear here with instant preview."
                        )
                    } else if (isGridView) {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 152.dp),
                            contentPadding = PaddingValues(bottom = NovaSpacing.xxl),
                            horizontalArrangement = Arrangement.spacedBy(NovaSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(NovaSpacing.md),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(filteredMedia.size, key = { filteredMedia[it].id }) { idx ->
                                val item = filteredMedia[idx]
                                MediaGridCard(
                                    item = item,
                                    manager = mediaLibraryManager,
                                    onClick = { previewMediaItem = item },
                                    onShowDetails = { detailsMediaItem = item },
                                    onRename = { renameMediaItem = item },
                                    onShare = {
                                        val dl = downloads.firstOrNull { it.id == item.id }
                                        if (dl != null) onShareFile(dl)
                                    },
                                    onDelete = { onDeleteMediaFile(item) }
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = NovaSpacing.xxl),
                            verticalArrangement = Arrangement.spacedBy(NovaSpacing.md)
                        ) {
                            items(filteredMedia, key = { it.id }) { item ->
                                MediaListRow(
                                    item = item,
                                    manager = mediaLibraryManager,
                                    onClick = { previewMediaItem = item },
                                    onShowDetails = { detailsMediaItem = item },
                                    onRename = { renameMediaItem = item },
                                    onShare = {
                                        val dl = downloads.firstOrNull { it.id == item.id }
                                        if (dl != null) onShareFile(dl)
                                    },
                                    onDelete = { onDeleteMediaFile(item) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Dialogs
    if (priorityDialogDownloadId != null) {
        PrioritySelectionDialog(
            currentPriority = currentSelectedPriority,
            onDismiss = { priorityDialogDownloadId = null },
            onSelectPriority = { prio ->
                val id = priorityDialogDownloadId ?: return@PrioritySelectionDialog
                onChangePriority(id, prio)
                priorityDialogDownloadId = null
            }
        )
    }

    previewMediaItem?.let { item ->
        MediaPreviewDialog(
            item = item,
            onDismiss = { previewMediaItem = null },
            onOpenExternally = {
                val dl = downloads.firstOrNull { it.id == item.id }
                if (dl != null) onOpenFile(dl)
            },
            onShare = {
                val dl = downloads.firstOrNull { it.id == item.id }
                if (dl != null) onShareFile(dl)
            }
        )
    }

    detailsMediaItem?.let { item ->
        MediaDetailsDialog(
            item = item,
            onDismiss = { detailsMediaItem = null }
        )
    }

    renameMediaItem?.let { item ->
        MediaRenameDialog(
            currentName = item.fileName,
            onDismiss = { renameMediaItem = null },
            onConfirmRename = { newName ->
                onRenameMediaFile(item, newName)
                renameMediaItem = null
            }
        )
    }
}

@Composable
private fun DownloadQueueItemCard(
    item: DownloadEntity,
    metrics: DownloadLiveMetrics?,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRetry: () -> Unit,
    onCancel: () -> Unit,
    onOpenFile: () -> Unit,
    onShareFile: () -> Unit,
    onDeleteRecord: () -> Unit,
    onPickPriority: (DownloadPriority) -> Unit
) {
    val status = runCatching { DownloadStatus.valueOf(item.status) }.getOrDefault(DownloadStatus.PENDING)
    val prio = DownloadPriority.fromValue(item.priority)
    var menuExpanded by remember { mutableStateOf(false) }

    val statusBadgeContainer: Color
    val statusBadgeContent: Color
    val statusLabel: String
    val statusIcon: ImageVector
    when (status) {
        DownloadStatus.RUNNING -> {
            statusBadgeContainer = MaterialTheme.colorScheme.primaryContainer
            statusBadgeContent = MaterialTheme.colorScheme.onPrimaryContainer
            statusLabel = "Downloading"
            statusIcon = Icons.Outlined.Download
        }
        DownloadStatus.PENDING -> {
            statusBadgeContainer = MaterialTheme.colorScheme.surfaceContainerHigh
            statusBadgeContent = MaterialTheme.colorScheme.onSurfaceVariant
            statusLabel = "Queued"
            statusIcon = Icons.Outlined.Schedule
        }
        DownloadStatus.PAUSED -> {
            statusBadgeContainer = MaterialTheme.colorScheme.secondaryContainer
            statusBadgeContent = MaterialTheme.colorScheme.onSecondaryContainer
            statusLabel = "Paused"
            statusIcon = Icons.Outlined.PauseCircleOutline
        }
        DownloadStatus.COMPLETED -> {
            statusBadgeContainer = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
            statusBadgeContent = MaterialTheme.colorScheme.onPrimaryContainer
            statusLabel = "Completed"
            statusIcon = Icons.Outlined.CheckCircle
        }
        DownloadStatus.FAILED -> {
            statusBadgeContainer = MaterialTheme.colorScheme.errorContainer
            statusBadgeContent = MaterialTheme.colorScheme.onErrorContainer
            statusLabel = "Failed"
            statusIcon = Icons.Outlined.ErrorOutline
        }
        DownloadStatus.CANCELLED -> {
            statusBadgeContainer = MaterialTheme.colorScheme.surfaceContainerHigh
            statusBadgeContent = MaterialTheme.colorScheme.onSurfaceVariant
            statusLabel = "Cancelled"
            statusIcon = Icons.Outlined.Cancel
        }
    }

    NovaCard(
        shape = MaterialTheme.shapes.large,
        contentPadding = PaddingValues(NovaSpacing.lg),
        onClick = if (status == DownloadStatus.COMPLETED) onOpenFile else null
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(NovaSpacing.sm)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = statusBadgeContainer,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = statusIcon,
                            contentDescription = statusLabel,
                            tint = statusBadgeContent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(NovaSpacing.md))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = item.fileName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = formatQueueSubtitle(item, status, metrics),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (status == DownloadStatus.FAILED) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    when (status) {
                        DownloadStatus.RUNNING, DownloadStatus.PENDING -> {
                            IconButton(
                                onClick = onPause,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Outlined.Pause, contentDescription = "Pause download")
                            }
                        }
                        DownloadStatus.PAUSED -> {
                            IconButton(
                                onClick = onResume,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Outlined.PlayArrow, contentDescription = "Resume download", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                        DownloadStatus.FAILED -> {
                            IconButton(
                                onClick = onRetry,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Outlined.Refresh, contentDescription = "Retry download", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                        DownloadStatus.COMPLETED -> {
                            IconButton(
                                onClick = onOpenFile,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = "Open file", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                        DownloadStatus.CANCELLED -> {
                            IconButton(
                                onClick = onDeleteRecord,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove")
                            }
                        }
                    }

                    if (status != DownloadStatus.CANCELLED) {
                        Box {
                            IconButton(
                                onClick = { menuExpanded = true },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Outlined.MoreVert, contentDescription = "More actions")
                            }
                            DropdownMenu(
                                expanded = menuExpanded,
                                onDismissRequest = { menuExpanded = false }
                            ) {
                                if (status == DownloadStatus.COMPLETED) {
                                    DropdownMenuItem(
                                        text = { Text("Open file") },
                                        leadingIcon = { Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null) },
                                        onClick = { menuExpanded = false; onOpenFile() }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Share") },
                                        leadingIcon = { Icon(Icons.Outlined.Share, contentDescription = null) },
                                        onClick = { menuExpanded = false; onShareFile() }
                                    )
                                }
                                if (status == DownloadStatus.RUNNING || status == DownloadStatus.PENDING || status == DownloadStatus.PAUSED) {
                                    DropdownMenuItem(
                                        text = { Text("Change Priority (${prio.label})") },
                                        leadingIcon = { Icon(Icons.Outlined.LowPriority, contentDescription = null) },
                                        onClick = { menuExpanded = false; onPickPriority(prio) }
                                    )
                                }
                                if (status == DownloadStatus.RUNNING || status == DownloadStatus.PENDING) {
                                    DropdownMenuItem(
                                        text = { Text("Cancel Download") },
                                        leadingIcon = { Icon(Icons.Outlined.Close, contentDescription = null) },
                                        onClick = { menuExpanded = false; onCancel() }
                                    )
                                } else {
                                    DropdownMenuItem(
                                        text = { Text("Remove from list") },
                                        leadingIcon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null) },
                                        onClick = { menuExpanded = false; onDeleteRecord() }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (status == DownloadStatus.RUNNING) {
                val progress = if (item.totalBytes > 0L) {
                    (item.downloadedBytes.toFloat() / item.totalBytes.toFloat()).coerceIn(0f, 1f)
                } else null
                NovaLinearProgress(progress = progress, height = 4.dp)
            } else if (status == DownloadStatus.PAUSED && item.totalBytes > 0L) {
                val progress = (item.downloadedBytes.toFloat() / item.totalBytes.toFloat()).coerceIn(0f, 1f)
                NovaLinearProgress(progress = progress, height = 4.dp)
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(NovaSpacing.sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = statusBadgeContainer
                ) {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = statusBadgeContent,
                        modifier = Modifier.padding(horizontal = NovaSpacing.sm, vertical = 2.dp)
                    )
                }

                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = when (prio) {
                        DownloadPriority.HIGH -> MaterialTheme.colorScheme.tertiaryContainer
                        DownloadPriority.NORMAL -> MaterialTheme.colorScheme.secondaryContainer
                        DownloadPriority.LOW -> MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    modifier = Modifier
                        .clip(MaterialTheme.shapes.small)
                        .clickable { onPickPriority(prio) }
                ) {
                    Text(
                        text = "Prio: ${prio.label}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = when (prio) {
                            DownloadPriority.HIGH -> MaterialTheme.colorScheme.onTertiaryContainer
                            DownloadPriority.NORMAL -> MaterialTheme.colorScheme.onSecondaryContainer
                            DownloadPriority.LOW -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(horizontal = NovaSpacing.sm, vertical = 2.dp)
                    )
                }

                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Text(
                        text = runCatching { DownloadCategory.valueOf(item.category).label }.getOrDefault("Other"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = NovaSpacing.sm, vertical = 2.dp)
                    )
                }

                if (status == DownloadStatus.RUNNING || status == DownloadStatus.PAUSED) {
                    Text(
                        text = if (item.supportsResume) "Resumable" else "No Range",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item.safetyWarning?.let { warn ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(NovaSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.WarningAmber,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(NovaSpacing.sm))
                        Text(
                            text = warn,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }
        }
    }
}

enum class MediaSortOption {
    DATE_DESC,
    DATE_ASC,
    NAME_ASC,
    SIZE_DESC
}

@Composable
private fun MediaGridCard(
    item: MediaItem,
    manager: MediaLibraryManager?,
    onClick: () -> Unit,
    onShowDetails: () -> Unit,
    onRename: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    var thumbnail by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var menuExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(item.filePath) {
        if (manager != null) {
            thumbnail = manager.getThumbnail(item)
        }
    }

    NovaCard(
        shape = MaterialTheme.shapes.large,
        contentPadding = PaddingValues(0.dp),
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center
            ) {
                if (thumbnail != null) {
                    Image(
                        bitmap = thumbnail!!.asImageBitmap(),
                        contentDescription = item.fileName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = when {
                            item.category == DownloadCategory.IMAGES || item.mimeType.startsWith("image/") -> Icons.Outlined.Image
                            item.mimeType.startsWith("video/") -> Icons.Outlined.Movie
                            item.mimeType.startsWith("audio/") -> Icons.Outlined.Audiotrack
                            else -> Icons.Outlined.Download
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(36.dp)
                    )
                }

                if (item.formattedDuration.isNotBlank()) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(NovaSpacing.xs)
                    ) {
                        Text(
                            text = item.formattedDuration,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = NovaSpacing.md, top = NovaSpacing.xs, bottom = NovaSpacing.xs, end = NovaSpacing.xs),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.fileName,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = item.formattedSize,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MoreVert,
                            contentDescription = "More actions",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    MediaItemDropdownMenu(
                        expanded = menuExpanded,
                        onDismiss = { menuExpanded = false },
                        onShowDetails = onShowDetails,
                        onRename = onRename,
                        onShare = onShare,
                        onDelete = onDelete
                    )
                }
            }
        }
    }
}

@Composable
private fun MediaListRow(
    item: MediaItem,
    manager: MediaLibraryManager?,
    onClick: () -> Unit,
    onShowDetails: () -> Unit,
    onRename: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    var thumbnail by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var menuExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(item.filePath) {
        if (manager != null) {
            thumbnail = manager.getThumbnail(item)
        }
    }

    NovaCard(
        shape = MaterialTheme.shapes.large,
        contentPadding = PaddingValues(NovaSpacing.md),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center
            ) {
                if (thumbnail != null) {
                    Image(
                        bitmap = thumbnail!!.asImageBitmap(),
                        contentDescription = item.fileName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = when {
                            item.category == DownloadCategory.IMAGES || item.mimeType.startsWith("image/") -> Icons.Outlined.Image
                            item.mimeType.startsWith("video/") -> Icons.Outlined.Movie
                            item.mimeType.startsWith("audio/") -> Icons.Outlined.Audiotrack
                            else -> Icons.Outlined.Download
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(NovaSpacing.md))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.fileName,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(horizontalArrangement = Arrangement.spacedBy(NovaSpacing.sm)) {
                    Text(
                        text = item.formattedSize,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (item.formattedDuration.isNotBlank()) {
                        Text(
                            text = item.formattedDuration,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = item.formattedDate,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Outlined.MoreVert, contentDescription = "More actions")
                }
                MediaItemDropdownMenu(
                    expanded = menuExpanded,
                    onDismiss = { menuExpanded = false },
                    onShowDetails = onShowDetails,
                    onRename = onRename,
                    onShare = onShare,
                    onDelete = onDelete
                )
            }
        }
    }
}

@Composable
private fun MediaItemDropdownMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    onShowDetails: () -> Unit,
    onRename: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        DropdownMenuItem(
            text = { Text("Details") },
            leadingIcon = { Icon(Icons.Outlined.Info, contentDescription = null) },
            onClick = { onDismiss(); onShowDetails() }
        )
        DropdownMenuItem(
            text = { Text("Rename") },
            leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
            onClick = { onDismiss(); onRename() }
        )
        DropdownMenuItem(
            text = { Text("Share") },
            leadingIcon = { Icon(Icons.Outlined.Share, contentDescription = null) },
            onClick = { onDismiss(); onShare() }
        )
        DropdownMenuItem(
            text = { Text("Delete") },
            leadingIcon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null) },
            onClick = { onDismiss(); onDelete() }
        )
    }
}

private fun formatQueueSubtitle(
    item: DownloadEntity,
    status: DownloadStatus,
    metrics: DownloadLiveMetrics?
): String {
    val downloaded = formatBytes(item.downloadedBytes)
    val total = if (item.totalBytes > 0L) formatBytes(item.totalBytes) else "Unknown size"
    return when (status) {
        DownloadStatus.RUNNING -> {
            if (metrics != null && metrics.speedBytesPerSec > 0L) {
                "Downloading • ${metrics.formattedSpeed} • ${metrics.formattedEta} ($downloaded / $total)"
            } else {
                "Downloading • $downloaded / $total"
            }
        }
        DownloadStatus.PAUSED -> item.errorMessage ?: "Paused • $downloaded / $total"
        DownloadStatus.COMPLETED -> "Completed • $total"
        DownloadStatus.FAILED -> "Failed: ${item.errorMessage ?: "Network error"}"
        DownloadStatus.CANCELLED -> "Cancelled"
        DownloadStatus.PENDING -> item.errorMessage ?: "Queued..."
    }
}

fun formatBytes(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024) return String.format(Locale.US, "%.1f KB", kb)
    val mb = kb / 1024.0
    return String.format(Locale.US, "%.2f MB", mb)
}
