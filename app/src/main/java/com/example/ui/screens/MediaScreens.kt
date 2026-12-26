package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaPlayer
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Audiotrack
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Forward10
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LowPriority
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Replay10
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.example.ui.theme.NovaContentMaxWidth
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.db.DownloadCategory
import com.example.data.db.DownloadPriority
import com.example.media.MediaItem
import com.example.media.MediaLibraryManager
import com.example.ui.components.NovaAlertDialog
import com.example.ui.components.NovaLoadingIndicator
import com.example.ui.components.NovaPrimaryButton
import com.example.ui.components.NovaTextField
import com.example.ui.components.NovaTopAppBar
import com.example.ui.theme.NovaSpacing
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MediaPreviewDialog(
    item: MediaItem,
    onDismiss: () -> Unit,
    onOpenExternally: () -> Unit,
    onShare: () -> Unit
) {
    val context = LocalContext.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .testTag("media_preview_modal"),
            containerColor = MaterialTheme.colorScheme.surface,
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                NovaTopAppBar(
                    title = item.fileName,
                    subtitle = "${item.formattedSize} • ${item.category.label}",
                    navigationContentDescription = "Close preview",
                    navigationIconModifier = Modifier.testTag("media_preview_close_btn"),
                    scrollBehavior = scrollBehavior,
                    onNavigateBack = onDismiss,
                    actions = {
                        IconButton(
                            onClick = onShare,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("media_preview_share_btn")
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = "Share media")
                        }
                        IconButton(
                            onClick = onOpenExternally,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("media_preview_open_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                contentDescription = "Open in external app",
                                tint = MaterialTheme.colorScheme.primary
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
                        .padding(horizontal = NovaSpacing.lg, vertical = NovaSpacing.md)
                ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    when (item.category) {
                        DownloadCategory.IMAGES -> {
                            ImagePreviewContent(context = context, item = item)
                        }
                        DownloadCategory.MEDIA -> {
                            AudioVideoPreviewContent(context = context, item = item)
                        }
                        else -> {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(NovaSpacing.md)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Info,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(56.dp)
                                )
                                Text(
                                    text = "Preview not available for this file type",
                                    style = MaterialTheme.typography.bodyLarge
                                )
                                NovaPrimaryButton(
                                    text = "Open in external app",
                                    icon = Icons.AutoMirrored.Outlined.OpenInNew,
                                    onClick = onOpenExternally
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = NovaSpacing.md),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${item.formattedSize} • ${item.category.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (item.formattedDuration.isNotBlank()) {
                        Text(
                            text = "Duration: ${item.formattedDuration}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else if (item.width > 0 && item.height > 0) {
                        Text(
                            text = "${item.width} × ${item.height} px",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun ImagePreviewContent(context: Context, item: MediaItem) {
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var loadFailed by remember { mutableStateOf(false) }

    LaunchedEffect(item.filePath) {
        val bmp = runCatching {
            if (item.filePath.startsWith("content://")) {
                context.contentResolver.openInputStream(Uri.parse(item.filePath))?.use {
                    android.graphics.BitmapFactory.decodeStream(it)
                }
            } else {
                android.graphics.BitmapFactory.decodeFile(item.filePath)
            }
        }.getOrNull()

        if (bmp != null) {
            bitmap = bmp
        } else {
            loadFailed = true
        }
    }

    if (bitmap != null) {
        Image(
            bitmap = bitmap!!.asImageBitmap(),
            contentDescription = item.fileName,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .clip(MaterialTheme.shapes.large)
        )
    } else if (loadFailed) {
        Text("Could not load image preview", style = MaterialTheme.typography.bodyMedium)
    } else {
        NovaLoadingIndicator(label = "Loading image...")
    }
}

@Composable
private fun AudioVideoPreviewContent(context: Context, item: MediaItem) {
    var isPlaying by remember { mutableStateOf(false) }
    var currentPosMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(item.durationMs.coerceAtLeast(1L)) }
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }

    DisposableEffect(item.filePath) {
        val player = MediaPlayer()
        runCatching {
            if (item.filePath.startsWith("content://")) {
                player.setDataSource(context, Uri.parse(item.filePath))
            } else {
                player.setDataSource(item.filePath)
            }
            player.prepare()
            durationMs = player.duration.toLong().coerceAtLeast(1L)
            mediaPlayer = player
            player.setOnCompletionListener {
                isPlaying = false
                currentPosMs = 0L
            }
        }

        onDispose {
            runCatching {
                player.stop()
                player.release()
            }
        }
    }

    LaunchedEffect(isPlaying) {
        while (isPlaying && mediaPlayer != null) {
            currentPosMs = mediaPlayer?.currentPosition?.toLong() ?: 0L
            delay(250)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(NovaSpacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            modifier = Modifier.size(144.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (item.mimeType.startsWith("video/")) Icons.Outlined.Movie else Icons.Outlined.Audiotrack,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(64.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(NovaSpacing.xxxl))

        Slider(
            value = if (durationMs > 0) (currentPosMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f,
            onValueChange = { frac ->
                val targetMs = (frac * durationMs).toLong()
                currentPosMs = targetMs
                mediaPlayer?.seekTo(targetMs.toInt())
            },
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = MediaLibraryManager.formatDuration(currentPosMs),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = MediaLibraryManager.formatDuration(durationMs),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(NovaSpacing.xl))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(NovaSpacing.xl)
        ) {
            IconButton(
                onClick = {
                    val newPos = (currentPosMs - 10000L).coerceAtLeast(0L)
                    currentPosMs = newPos
                    mediaPlayer?.seekTo(newPos.toInt())
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("preview_replay_10_btn")
            ) {
                Icon(Icons.Outlined.Replay10, contentDescription = "Rewind 10s", modifier = Modifier.size(32.dp))
            }

            FilledIconButton(
                onClick = {
                    val player = mediaPlayer ?: return@FilledIconButton
                    if (isPlaying) {
                        player.pause()
                        isPlaying = false
                    } else {
                        player.start()
                        isPlaying = true
                    }
                },
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .size(64.dp)
                    .testTag("preview_play_pause_btn")
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    modifier = Modifier.size(36.dp)
                )
            }

            IconButton(
                onClick = {
                    val newPos = (currentPosMs + 10000L).coerceAtMost(durationMs)
                    currentPosMs = newPos
                    mediaPlayer?.seekTo(newPos.toInt())
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("preview_forward_10_btn")
            ) {
                Icon(Icons.Outlined.Forward10, contentDescription = "Forward 10s", modifier = Modifier.size(32.dp))
            }
        }
    }
}

@Composable
fun MediaDetailsDialog(
    item: MediaItem,
    onDismiss: () -> Unit
) {
    NovaAlertDialog(
        title = "File Details",
        icon = Icons.Outlined.Info,
        onDismissRequest = onDismiss,
        confirmText = "Close",
        dismissText = null,
        onConfirm = onDismiss
    ) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(NovaSpacing.sm)
        ) {
            DetailRow("Name", item.fileName)
            DetailRow("Category", item.category.label)
            DetailRow("Size", item.formattedSize)
            DetailRow("MIME Type", item.mimeType)
            DetailRow("Saved Date", item.formattedDate)
            if (item.width > 0 && item.height > 0) {
                DetailRow("Resolution", "${item.width} × ${item.height} px")
            }
            if (item.formattedDuration.isNotBlank()) {
                DetailRow("Duration", item.formattedDuration)
            }
            if (!item.sha256.isNullOrBlank()) {
                DetailRow("SHA-256", item.sha256)
            }
            DetailRow("Path", item.filePath)
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun MediaRenameDialog(
    currentName: String,
    onDismiss: () -> Unit,
    onConfirmRename: (String) -> Unit
) {
    var newName by remember { mutableStateOf(currentName) }

    NovaAlertDialog(
        title = "Rename File",
        icon = Icons.Outlined.Edit,
        onDismissRequest = onDismiss,
        confirmText = "Save",
        confirmEnabled = newName.isNotBlank(),
        confirmModifier = Modifier.testTag("rename_file_confirm_btn"),
        onConfirm = {
            if (newName.isNotBlank()) onConfirmRename(newName.trim())
        }
    ) {
        NovaTextField(
            value = newName,
            onValueChange = { newName = it },
            label = "File name",
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("rename_file_text_field")
        )
    }
}

@Composable
fun PrioritySelectionDialog(
    currentPriority: DownloadPriority,
    onDismiss: () -> Unit,
    onSelectPriority: (DownloadPriority) -> Unit
) {
    NovaAlertDialog(
        title = "Set Download Priority",
        icon = Icons.Outlined.LowPriority,
        onDismissRequest = onDismiss,
        confirmText = "Cancel",
        dismissText = null,
        onConfirm = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(NovaSpacing.sm)) {
            DownloadPriority.entries.forEach { prio ->
                val isSelected = prio == currentPriority
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(MaterialTheme.shapes.medium)
                        .clickable { onSelectPriority(prio) },
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = NovaSpacing.md, vertical = NovaSpacing.md),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = prio.label,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                        if (isSelected) {
                            Text(
                                text = "Active",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }
        }
    }
}
