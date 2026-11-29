package com.example.ui.screens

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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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

@Composable
fun DownloadsScreen(
    downloads: List<DownloadEntity>,
    storageBytes: Long,
    wifiOnlyMode: Boolean,
    downloadLocationSummary: String = "Android Public Downloads / NOVA",
    hasCustomFolder: Boolean = false,
    onChangeDownloadFolder: () -> Unit = {},
    onRestoreDefaultDownloadFolder: () -> Unit = {},
    onPause: (Long) -> Unit,
    onResume: (Long) -> Unit,
    onCancel: (Long) -> Unit,
    onOpenFile: (DownloadEntity) -> Unit,
    onShareFile: (DownloadEntity) -> Unit = {},
    onDeleteRecord: (Long) -> Unit,
    onClearAll: () -> Unit,
    onBack: () -> Unit
) {
    val glass = LocalNovaGlass.current
    var selectedCategory by remember { mutableStateOf(DownloadCategory.ALL) }
    var searchQuery by remember { mutableStateOf("") }

    val filtered = remember(downloads, selectedCategory, searchQuery) {
        downloads.filter { dl ->
            val catMatch = selectedCategory == DownloadCategory.ALL || dl.category == selectedCategory.name
            val textMatch = searchQuery.isBlank() ||
                dl.fileName.contains(searchQuery, ignoreCase = true) ||
                dl.url.contains(searchQuery, ignoreCase = true)
            catMatch && textMatch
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
                        modifier = Modifier.testTag("downloads_back_button")
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("Downloads", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                }
                if (downloads.isNotEmpty()) {
                    GlassIconButton(
                        icon = Icons.Outlined.DeleteSweep,
                        contentDescription = "Clear download history",
                        onClick = onClearAll
                    )
                }
            }

            // Storage, Destination & Wi-Fi Summary Card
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
                            Text("Used: ${formatBytes(storageBytes)} • ${downloads.size} file(s)", style = MaterialTheme.typography.labelLarge)
                        }
                        if (wifiOnlyMode) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Wifi, null, tint = glass.successColor, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Wi-Fi only", style = MaterialTheme.typography.labelSmall, color = glass.successColor)
                            }
                        }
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
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search downloads") },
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
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.label) }
                    )
                }
            }

            if (filtered.isEmpty()) {
                EmptyCollectionState(
                    icon = Icons.Outlined.Download,
                    title = "No matching downloads",
                    subtitle = "Downloaded files are categorized automatically with integrity hashes and safety warnings."
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(filtered, key = { it.id }) { item ->
                        val status = runCatching { DownloadStatus.valueOf(item.status) }.getOrDefault(DownloadStatus.PENDING)
                        GlassCard(
                            shape = RoundedCornerShape(18.dp),
                            onClick = { if (status == DownloadStatus.COMPLETED) onOpenFile(item) }
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.fileName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            text = formatDownloadSubtitle(item, status),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (status == DownloadStatus.FAILED) glass.errorColor else if (status == DownloadStatus.COMPLETED) glass.successColor else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    when (status) {
                                        DownloadStatus.RUNNING, DownloadStatus.PENDING -> {
                                            IconButton(onClick = { onPause(item.id) }) { Icon(Icons.Outlined.Pause, contentDescription = "Pause download") }
                                            IconButton(onClick = { onCancel(item.id) }) { Icon(Icons.Outlined.Close, contentDescription = "Cancel download") }
                                        }
                                        DownloadStatus.PAUSED, DownloadStatus.FAILED -> {
                                            IconButton(onClick = { onResume(item.id) }) { Icon(Icons.Outlined.PlayArrow, contentDescription = "Resume download") }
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

                                // Badges: category + resume honesty + SHA-256
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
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
                                            text = if (item.supportsResume) "Resumable (Range)" else "No server range resume",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    item.sha256?.let { hash ->
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Outlined.VerifiedUser, null, tint = glass.successColor, modifier = Modifier.size(13.dp))
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text("SHA256: $hash", style = MaterialTheme.typography.labelSmall, color = glass.successColor)
                                        }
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
                                        LinearProgressIndicator(
                                            progress = { (item.downloadedBytes.toFloat() / item.totalBytes.toFloat()).coerceIn(0f, 1f) },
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

private fun formatDownloadSubtitle(item: DownloadEntity, status: DownloadStatus): String {
    val downloaded = formatBytes(item.downloadedBytes)
    val total = if (item.totalBytes > 0L) formatBytes(item.totalBytes) else "Unknown size"
    return when (status) {
        DownloadStatus.RUNNING -> "Downloading • $downloaded / $total"
        DownloadStatus.PAUSED -> "Paused • $downloaded / $total"
        DownloadStatus.COMPLETED -> "Completed • $total"
        DownloadStatus.FAILED -> "Failed: ${item.errorMessage ?: "Network error"}"
        DownloadStatus.CANCELLED -> "Cancelled"
        DownloadStatus.PENDING -> "Queued..."
    }
}

fun formatBytes(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024) return String.format(Locale.US, "%.1f KB", kb)
    val mb = kb / 1024.0
    return String.format(Locale.US, "%.2f MB", mb)
}
