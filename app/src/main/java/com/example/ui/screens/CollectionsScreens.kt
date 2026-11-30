package com.example.ui.screens

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.ViewList
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Sort
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Audiotrack
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.browser.BrowserUrlUtils
import com.example.data.db.BookmarkEntity
import com.example.data.db.DownloadCategory
import com.example.data.db.DownloadEntity
import com.example.data.db.DownloadStatus
import com.example.data.db.HistoryEntity
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GlassIconButton
import com.example.ui.theme.LocalNovaGlass
import com.example.ui.theme.novaOutlinedTextFieldColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GlassIconButton(
                        icon = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Back",
                        onClick = onBack,
                        modifier = Modifier.testTag("bookmarks_back_button")
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("Bookmarks", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                }
                GlassIconButton(
                    icon = Icons.Outlined.Add,
                    contentDescription = "Add bookmark",
                    onClick = { showAddDialog = true },
                    modifier = Modifier.testTag("bookmarks_add_button")
                )
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search bookmarks") },
                leadingIcon = { Icon(Icons.Outlined.Search, null) },
                singleLine = true,
                shape = RoundedCornerShape(22.dp),
                colors = novaOutlinedTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))

            if (filtered.isEmpty()) {
                EmptyCollectionState(
                    icon = Icons.Outlined.Bookmarks,
                    title = "No bookmarks yet",
                    subtitle = "Save your favorite websites from the browser menu or tap + above."
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(filtered, key = { it.id }) { bm ->
                        GlassCard(shape = RoundedCornerShape(18.dp), onClick = { onOpenUrl(bm.url) }) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(bm.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(bm.url, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                IconButton(onClick = { onDeleteBookmark(bm.id) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete bookmark")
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
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("New Bookmark") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, colors = novaOutlinedTextFieldColors())
                    OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("URL") }, singleLine = true, colors = novaOutlinedTextFieldColors())
                }
            },
            confirmButton = {
                TextButton(
                    enabled = isValidUrl,
                    onClick = {
                        val resolvedTitle = title.trim().ifBlank { BrowserUrlUtils.extractDisplayHost(candidateUrl) }
                        onAddBookmark(resolvedTitle, candidateUrl)
                        showAddDialog = false
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun HistoryScreen(
    history: List<HistoryEntity>,
    onOpenUrl: (String) -> Unit,
    onDeleteItem: (Long) -> Unit,
    onClearAll: () -> Unit,
    onBack: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(history, query) {
        history.filter {
            query.isBlank() ||
                it.title.contains(query, ignoreCase = true) ||
                it.url.contains(query, ignoreCase = true)
        }
    }
    val formatter = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GlassIconButton(
                        icon = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Back",
                        onClick = onBack,
                        modifier = Modifier.testTag("history_back_button")
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("History", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                }
                if (history.isNotEmpty()) {
                    GlassIconButton(
                        icon = Icons.Outlined.DeleteSweep,
                        contentDescription = "Clear all history",
                        onClick = onClearAll,
                        modifier = Modifier.testTag("history_clear_button")
                    )
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search history") },
                leadingIcon = { Icon(Icons.Outlined.Search, null) },
                singleLine = true,
                shape = RoundedCornerShape(22.dp),
                colors = novaOutlinedTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))

            if (filtered.isEmpty()) {
                EmptyCollectionState(
                    icon = Icons.Outlined.History,
                    title = "No browsing history",
                    subtitle = "Visited pages in normal tabs appear here. Incognito visits are never recorded."
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(filtered, key = { it.id }) { item ->
                        GlassCard(shape = RoundedCornerShape(18.dp), onClick = { onOpenUrl(item.url) }) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(item.url, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(formatter.format(Date(item.visitedAt)), style = MaterialTheme.typography.labelSmall, color = LocalNovaGlass.current.accent)
                                }
                                IconButton(onClick = { onDeleteItem(item.id) }) {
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadsScreen(
    downloads: List<DownloadEntity>,
    storageBytes: Long,
    wifiOnlyMode: Boolean,
    downloadLocationSummary: String = "Android Public Downloads / NOVA",
    hasCustomFolder: Boolean = false,
    liveMetrics: Map<Long, com.example.downloads.DownloadLiveMetrics> = emptyMap(),
    maxConcurrentDownloads: Int = 2,
    onChangeConcurrency: (Int) -> Unit = {},
    onChangeDownloadFolder: () -> Unit = {},
    onRestoreDefaultDownloadFolder: () -> Unit = {},
    onPause: (Long) -> Unit,
    onResume: (Long) -> Unit,
    onRetry: (Long) -> Unit = {},
    onChangePriority: (Long, com.example.data.db.DownloadPriority) -> Unit = { _, _ -> },
    onCancel: (Long) -> Unit,
    onOpenFile: (DownloadEntity) -> Unit,
    onShareFile: (DownloadEntity) -> Unit = {},
    onDeleteRecord: (Long) -> Unit,
    onClearAll: () -> Unit,
    mediaLibraryManager: com.example.media.MediaLibraryManager? = null,
    onRenameMediaFile: (com.example.media.MediaItem, String) -> Unit = { _, _ -> },
    onDeleteMediaFile: (com.example.media.MediaItem) -> Unit = {},
    onBack: () -> Unit
) {
    val glass = LocalNovaGlass.current
    val coroutineScope = rememberCoroutineScope()
    var selectedScreenTab by remember { mutableIntStateOf(0) } // 0: Queue, 1: Media Library

    // Queue tab state
    var selectedQueueCategory by remember { mutableStateOf(DownloadCategory.ALL) }
    var queueSearchQuery by remember { mutableStateOf("") }
    var priorityDialogDownloadId by remember { mutableStateOf<Long?>(null) }
    var currentSelectedPriority by remember { mutableStateOf(com.example.data.db.DownloadPriority.NORMAL) }

    // Media Library tab state
    var mediaItems by remember { mutableStateOf<List<com.example.media.MediaItem>>(emptyList()) }
    var selectedMediaCategory by remember { mutableStateOf(DownloadCategory.ALL) }
    var mediaSearchQuery by remember { mutableStateOf("") }
    var isGridView by remember { mutableStateOf(true) }
    var mediaSortOption by remember { mutableStateOf(MediaSortOption.DATE_DESC) }
    var showSortMenu by remember { mutableStateOf(false) }

    // Dialog states for Media
    var previewMediaItem by remember { mutableStateOf<com.example.media.MediaItem?>(null) }
    var detailsMediaItem by remember { mutableStateOf<com.example.media.MediaItem?>(null) }
    var renameMediaItem by remember { mutableStateOf<com.example.media.MediaItem?>(null) }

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

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 720.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GlassIconButton(
                        icon = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Back",
                        onClick = onBack,
                        modifier = Modifier.testTag("downloads_back_button")
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("Downloads & Media", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                }
                if (downloads.isNotEmpty() && selectedScreenTab == 0) {
                    GlassIconButton(
                        icon = Icons.Outlined.DeleteSweep,
                        contentDescription = "Clear download history",
                        onClick = onClearAll
                    )
                }
            }

            // Dual Tab Selector: Download Queue vs Media Library
            androidx.compose.material3.PrimaryTabRow(
                selectedTabIndex = selectedScreenTab,
                modifier = Modifier.fillMaxWidth()
            ) {
                androidx.compose.material3.Tab(
                    selected = selectedScreenTab == 0,
                    onClick = { selectedScreenTab = 0 },
                    text = { Text("Download Queue (${downloads.count { it.status == "RUNNING" || it.status == "PENDING" || it.status == "PAUSED" }})") },
                    modifier = Modifier.testTag("downloads_queue_tab")
                )
                androidx.compose.material3.Tab(
                    selected = selectedScreenTab == 1,
                    onClick = { selectedScreenTab = 1 },
                    text = { Text("Media Library (${mediaItems.size})") },
                    modifier = Modifier.testTag("downloads_media_library_tab")
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (selectedScreenTab == 0) {
                // ==================== TAB 0: DOWNLOAD QUEUE ====================
                // Storage, Destination & Wi-Fi Card
                GlassCard(shape = RoundedCornerShape(18.dp)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Storage, null, tint = glass.accent, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Storage: ${formatBytes(storageBytes)} • ${downloads.size} item(s)", style = MaterialTheme.typography.labelLarge)
                            }
                            if (wifiOnlyMode) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.Wifi, null, tint = glass.successColor, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Wi-Fi only", style = MaterialTheme.typography.labelSmall, color = glass.successColor)
                                }
                            }
                        }

                        // Concurrency Limit Selector
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Concurrent downloads limit:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(1, 2, 3, 4).forEach { count ->
                                    val isSelected = count == maxConcurrentDownloads
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isSelected) glass.accent else glass.glassSurfaceElevated,
                                        modifier = Modifier
                                            .clickable { onChangeConcurrency(count) }
                                            .padding(2.dp)
                                    ) {
                                        Text(
                                            text = "$count",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Folder destination
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.FolderOpen, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = downloadLocationSummary,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                TextButton(
                                    onClick = onChangeDownloadFolder,
                                    modifier = Modifier.testTag("downloads_change_folder_button")
                                ) {
                                    Text("Change")
                                }
                                if (hasCustomFolder) {
                                    TextButton(
                                        onClick = onRestoreDefaultDownloadFolder,
                                        modifier = Modifier.testTag("downloads_default_folder_button")
                                    ) {
                                        Text("Default")
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = queueSearchQuery,
                    onValueChange = { queueSearchQuery = it },
                    placeholder = { Text("Search download queue") },
                    leadingIcon = { Icon(Icons.Outlined.Search, null) },
                    singleLine = true,
                    shape = RoundedCornerShape(22.dp),
                    colors = novaOutlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                    EmptyCollectionState(
                        icon = Icons.Outlined.Download,
                        title = "No matching downloads",
                        subtitle = "Downloaded files are queued with priority dispatching and auto-retry on network glitches."
                    )
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(filteredQueue, key = { it.id }) { item ->
                            val status = runCatching { DownloadStatus.valueOf(item.status) }.getOrDefault(DownloadStatus.PENDING)
                            val metrics = liveMetrics[item.id]
                            val prio = com.example.data.db.DownloadPriority.fromValue(item.priority)

                            GlassCard(
                                shape = RoundedCornerShape(18.dp),
                                onClick = { if (status == DownloadStatus.COMPLETED) onOpenFile(item) }
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(item.fileName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(
                                                text = formatQueueSubtitle(item, status, metrics),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (status == DownloadStatus.FAILED) glass.errorColor else if (status == DownloadStatus.COMPLETED) glass.successColor else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }

                                        when (status) {
                                            DownloadStatus.RUNNING, DownloadStatus.PENDING -> {
                                                IconButton(onClick = { onPause(item.id) }) { Icon(Icons.Outlined.Pause, contentDescription = "Pause download") }
                                                IconButton(onClick = { onCancel(item.id) }) { Icon(Icons.Outlined.Close, contentDescription = "Cancel download") }
                                            }
                                            DownloadStatus.PAUSED -> {
                                                IconButton(onClick = { onResume(item.id) }) { Icon(Icons.Outlined.PlayArrow, contentDescription = "Resume download") }
                                                IconButton(onClick = { onDeleteRecord(item.id) }) { Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove") }
                                            }
                                            DownloadStatus.FAILED -> {
                                                IconButton(onClick = { onRetry(item.id) }) { Icon(androidx.compose.material.icons.Icons.Outlined.Refresh, contentDescription = "Retry download", tint = glass.accent) }
                                                IconButton(onClick = { onDeleteRecord(item.id) }) { Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove") }
                                            }
                                            DownloadStatus.COMPLETED -> {
                                                IconButton(onClick = { onOpenFile(item) }) { Icon(Icons.Outlined.OpenInNew, contentDescription = "Open file", tint = glass.accent) }
                                                IconButton(onClick = { onShareFile(item) }) { Icon(Icons.Outlined.Share, contentDescription = "Share file") }
                                                IconButton(onClick = { onDeleteRecord(item.id) }) { Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove") }
                                            }
                                            DownloadStatus.CANCELLED -> {
                                                IconButton(onClick = { onDeleteRecord(item.id) }) { Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove") }
                                            }
                                        }
                                    }

                                    // Priority Chip + Category + SHA256 Badges
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        // Priority Badge
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = when (prio) {
                                                com.example.data.db.DownloadPriority.HIGH -> glass.warningContainer
                                                com.example.data.db.DownloadPriority.NORMAL -> glass.accentSoft
                                                com.example.data.db.DownloadPriority.LOW -> glass.glassSurfaceElevated
                                            },
                                            modifier = Modifier.clickable {
                                                currentSelectedPriority = prio
                                                priorityDialogDownloadId = item.id
                                            }
                                        ) {
                                            Text(
                                                text = "Prio: ${prio.label}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = when (prio) {
                                                    com.example.data.db.DownloadPriority.HIGH -> glass.warningColor
                                                    com.example.data.db.DownloadPriority.NORMAL -> glass.accent
                                                    com.example.data.db.DownloadPriority.LOW -> MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }

                                        Surface(shape = RoundedCornerShape(6.dp), color = glass.accentSoft) {
                                            Text(
                                                text = runCatching { DownloadCategory.valueOf(item.category).label }.getOrDefault("Other"),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = glass.accent,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }

                                        if (status == DownloadStatus.RUNNING || status == DownloadStatus.PAUSED) {
                                            Text(
                                                text = if (item.supportsResume) "Resumable (Range)" else "No Range resume",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    item.safetyWarning?.let { warn ->
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Surface(shape = RoundedCornerShape(10.dp), color = glass.warningContainer) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(Icons.Outlined.WarningAmber, null, tint = glass.warningColor, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(warn, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                                            }
                                        }
                                    }

                                    if (status == DownloadStatus.RUNNING) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        if (item.totalBytes > 0L) {
                                            val pct = (item.downloadedBytes.toFloat() / item.totalBytes.toFloat()).coerceIn(0f, 1f)
                                            LinearProgressIndicator(
                                                progress = { pct },
                                                color = glass.accent,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        } else {
                                            LinearProgressIndicator(color = glass.accent, modifier = Modifier.fillMaxWidth())
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // ==================== TAB 1: MEDIA LIBRARY ====================
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    OutlinedTextField(
                        value = mediaSearchQuery,
                        onValueChange = { mediaSearchQuery = it },
                        placeholder = { Text("Search media files") },
                        leadingIcon = { Icon(Icons.Outlined.Search, null) },
                        singleLine = true,
                        shape = RoundedCornerShape(22.dp),
                        colors = novaOutlinedTextFieldColors(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("media_search_text_field")
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    // Grid / List Toggle
                    IconButton(onClick = { isGridView = !isGridView }) {
                        Icon(
                            if (isGridView) androidx.compose.material.icons.Icons.Outlined.ViewList else androidx.compose.material.icons.Icons.Outlined.GridView,
                            contentDescription = "Toggle Grid or List view",
                            tint = glass.accent
                        )
                    }

                    // Sort menu
                    Box {
                        IconButton(onClick = { showSortMenu = true }) {
                            Icon(androidx.compose.material.icons.Icons.Outlined.Sort, contentDescription = "Sort media")
                        }
                        androidx.compose.material3.DropdownMenu(
                            expanded = showSortMenu,
                            onDismissRequest = { showSortMenu = false }
                        ) {
                            androidx.compose.material3.DropdownMenuItem(
                                text = { Text("Date (Newest first)") },
                                onClick = { mediaSortOption = MediaSortOption.DATE_DESC; showSortMenu = false }
                            )
                            androidx.compose.material3.DropdownMenuItem(
                                text = { Text("Date (Oldest first)") },
                                onClick = { mediaSortOption = MediaSortOption.DATE_ASC; showSortMenu = false }
                            )
                            androidx.compose.material3.DropdownMenuItem(
                                text = { Text("Name (A to Z)") },
                                onClick = { mediaSortOption = MediaSortOption.NAME_ASC; showSortMenu = false }
                            )
                            androidx.compose.material3.DropdownMenuItem(
                                text = { Text("Size (Largest first)") },
                                onClick = { mediaSortOption = MediaSortOption.SIZE_DESC; showSortMenu = false }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                    EmptyCollectionState(
                        icon = Icons.Outlined.Image,
                        title = "No media files found",
                        subtitle = "Images, videos, and audio downloaded with NOVA appear here with instant preview."
                    )
                } else if (isGridView) {
                    androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
                        columns = androidx.compose.foundation.lazy.grid.GridCells.Adaptive(minSize = 140.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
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
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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

enum class MediaSortOption {
    DATE_DESC,
    DATE_ASC,
    NAME_ASC,
    SIZE_DESC
}

@Composable
private fun MediaGridCard(
    item: com.example.media.MediaItem,
    manager: com.example.media.MediaLibraryManager?,
    onClick: () -> Unit,
    onShowDetails: () -> Unit,
    onRename: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val glass = LocalNovaGlass.current
    var thumbnail by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var menuExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(item.filePath) {
        if (manager != null) {
            thumbnail = manager.getThumbnail(item)
        }
    }

    GlassCard(
        shape = RoundedCornerShape(14.dp),
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .background(glass.glassSurface),
                contentAlignment = Alignment.Center
            ) {
                if (thumbnail != null) {
                    androidx.compose.foundation.Image(
                        bitmap = thumbnail!!.asImageBitmap(),
                        contentDescription = item.fileName,
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        when {
                            item.category == DownloadCategory.IMAGES || item.mimeType.startsWith("image/") -> Icons.Outlined.Image
                            item.mimeType.startsWith("video/") -> androidx.compose.material.icons.Icons.Outlined.Movie
                            item.mimeType.startsWith("audio/") -> androidx.compose.material.icons.Icons.Outlined.Audiotrack
                            else -> Icons.Outlined.Download
                        },
                        contentDescription = null,
                        tint = glass.accent,
                        modifier = Modifier.size(36.dp)
                    )
                }

                // Duration badge if video or audio
                if (item.formattedDuration.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = MaterialTheme.colorScheme.background.copy(alpha = 0.8f),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(4.dp)
                    ) {
                        Text(
                            item.formattedDuration,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(item.fileName, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
                    Text(item.formattedSize, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                Box {
                    IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(28.dp)) {
                        Icon(androidx.compose.material.icons.Icons.Outlined.MoreVert, contentDescription = "More", modifier = Modifier.size(16.dp))
                    }
                    androidx.compose.material3.DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                        androidx.compose.material3.DropdownMenuItem(text = { Text("Details") }, onClick = { menuExpanded = false; onShowDetails() })
                        androidx.compose.material3.DropdownMenuItem(text = { Text("Rename") }, onClick = { menuExpanded = false; onRename() })
                        androidx.compose.material3.DropdownMenuItem(text = { Text("Share") }, onClick = { menuExpanded = false; onShare() })
                        androidx.compose.material3.DropdownMenuItem(text = { Text("Delete") }, onClick = { menuExpanded = false; onDelete() })
                    }
                }
            }
        }
    }
}

@Composable
private fun MediaListRow(
    item: com.example.media.MediaItem,
    manager: com.example.media.MediaLibraryManager?,
    onClick: () -> Unit,
    onShowDetails: () -> Unit,
    onRename: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val glass = LocalNovaGlass.current
    var thumbnail by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var menuExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(item.filePath) {
        if (manager != null) {
            thumbnail = manager.getThumbnail(item)
        }
    }

    GlassCard(
        shape = RoundedCornerShape(14.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(glass.glassSurface),
                contentAlignment = Alignment.Center
            ) {
                if (thumbnail != null) {
                    androidx.compose.foundation.Image(
                        bitmap = thumbnail!!.asImageBitmap(),
                        contentDescription = item.fileName,
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        when {
                            item.category == DownloadCategory.IMAGES || item.mimeType.startsWith("image/") -> Icons.Outlined.Image
                            item.mimeType.startsWith("video/") -> androidx.compose.material.icons.Icons.Outlined.Movie
                            item.mimeType.startsWith("audio/") -> androidx.compose.material.icons.Icons.Outlined.Audiotrack
                            else -> Icons.Outlined.Download
                        },
                        contentDescription = null,
                        tint = glass.accent,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(item.fileName, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(item.formattedSize, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (item.formattedDuration.isNotBlank()) {
                        Text(item.formattedDuration, style = MaterialTheme.typography.labelSmall, color = glass.accent)
                    }
                    Text(item.formattedDate, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(androidx.compose.material.icons.Icons.Outlined.MoreVert, contentDescription = "More")
                }
                androidx.compose.material3.DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    androidx.compose.material3.DropdownMenuItem(text = { Text("Details") }, onClick = { menuExpanded = false; onShowDetails() })
                    androidx.compose.material3.DropdownMenuItem(text = { Text("Rename") }, onClick = { menuExpanded = false; onRename() })
                    androidx.compose.material3.DropdownMenuItem(text = { Text("Share") }, onClick = { menuExpanded = false; onShare() })
                    androidx.compose.material3.DropdownMenuItem(text = { Text("Delete") }, onClick = { menuExpanded = false; onDelete() })
                }
            }
        }
    }
}

@Composable
private fun EmptyCollectionState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
            Icon(icon, contentDescription = null, tint = LocalNovaGlass.current.accent, modifier = Modifier.size(48.dp))
            Spacer(modifier = Modifier.height(10.dp))
            Text(title, style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(6.dp))
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun formatQueueSubtitle(
    item: DownloadEntity,
    status: DownloadStatus,
    metrics: com.example.downloads.DownloadLiveMetrics?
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
