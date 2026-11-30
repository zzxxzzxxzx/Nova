package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaPlayer
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Audiotrack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Forward10
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Replay10
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.db.DownloadCategory
import com.example.data.db.DownloadPriority
import com.example.media.MediaItem
import com.example.media.MediaLibraryManager
import com.example.ui.theme.LocalNovaGlass
import kotlinx.coroutines.delay
import java.io.File

@Composable
fun MediaPreviewDialog(
    item: MediaItem,
    onDismiss: () -> Unit,
    onOpenExternally: () -> Unit,
    onShare: () -> Unit
) {
    val context = LocalContext.current
    val glass = LocalNovaGlass.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background.copy(alpha = 0.95f))
                .testTag("media_preview_modal"),
            color = MaterialTheme.colorScheme.background.copy(alpha = 0.95f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                // Top bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("media_preview_close_btn")) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Close preview")
                    }
                    Text(
                        text = item.fileName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp)
                    )
                    Row {
                        IconButton(onClick = onShare, modifier = Modifier.testTag("media_preview_share_btn")) {
                            Icon(Icons.Outlined.Share, contentDescription = "Share media")
                        }
                        IconButton(onClick = onOpenExternally, modifier = Modifier.testTag("media_preview_open_btn")) {
                            Icon(Icons.Outlined.OpenInNew, contentDescription = "Open in external app", tint = glass.accent)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Content area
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
                        DownloadCategory.AUDIO, DownloadCategory.VIDEOS -> {
                            AudioVideoPreviewContent(context = context, item = item)
                        }
                        else -> {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    Icons.Outlined.Info,
                                    contentDescription = null,
                                    tint = glass.accent,
                                    modifier = Modifier.size(64.dp)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text("Preview not available for this file type", style = MaterialTheme.typography.bodyLarge)
                                Spacer(modifier = Modifier.height(16.dp))
                                Button(
                                    onClick = onOpenExternally,
                                    colors = ButtonDefaults.buttonColors(containerColor = glass.accent)
                                ) {
                                    Text("Open in external app")
                                }
                            }
                        }
                    }
                }

                // Bottom metadata footer
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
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
                            color = glass.accent
                        )
                    } else if (item.width > 0 && item.height > 0) {
                        Text(
                            text = "${item.width} × ${item.height} px",
                            style = MaterialTheme.typography.bodySmall,
                            color = glass.accent
                        )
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
                .clip(RoundedCornerShape(12.dp))
        )
    } else if (loadFailed) {
        Text("Could not load image preview", style = MaterialTheme.typography.bodyMedium)
    } else {
        Text("Loading image...", style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun AudioVideoPreviewContent(context: Context, item: MediaItem) {
    val glass = LocalNovaGlass.current
    var isPlaying by remember { mutableStateOf(false) }
    var currentPosMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(item.durationMs.coerceAtLeast(1L)) }
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var isInitialized by remember { mutableStateOf(false) }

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
            isInitialized = true
            player.setOnCompletionListener {
                isPlaying = false
                currentPosMs = 0L
            }
        }.onFailure {
            isInitialized = false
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
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Icon / Vinyl artwork
        Box(
            modifier = Modifier
                .size(140.dp)
                .clip(CircleShape)
                .background(glass.surfaceCard),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                if (item.category == DownloadCategory.VIDEOS) Icons.Outlined.Movie else Icons.Outlined.Audiotrack,
                contentDescription = null,
                tint = glass.accent,
                modifier = Modifier.size(64.dp)
            )
        }

        Spacer(modifier = Modifier.height(28.dp))

        // Position Slider
        Slider(
            value = if (durationMs > 0) (currentPosMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f,
            onValueChange = { frac ->
                val targetMs = (frac * durationMs).toLong()
                currentPosMs = targetMs
                mediaPlayer?.seekTo(targetMs.toInt())
            },
            colors = SliderDefaults.colors(
                thumbColor = glass.accent,
                activeTrackColor = glass.accent
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                MediaLibraryManager.formatDuration(currentPosMs),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                MediaLibraryManager.formatDuration(durationMs),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Playback Controls
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            IconButton(
                onClick = {
                    val newPos = (currentPosMs - 10000L).coerceAtLeast(0L)
                    currentPosMs = newPos
                    mediaPlayer?.seekTo(newPos.toInt())
                },
                modifier = Modifier.testTag("preview_replay_10_btn")
            ) {
                Icon(Icons.Outlined.Replay10, contentDescription = "Rewind 10s", modifier = Modifier.size(32.dp))
            }

            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(glass.accent)
                    .clickable {
                        val player = mediaPlayer ?: return@clickable
                        if (isPlaying) {
                            player.pause()
                            isPlaying = false
                        } else {
                            player.start()
                            isPlaying = true
                        }
                    }
                    .testTag("preview_play_pause_btn"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(36.dp)
                )
            }

            IconButton(
                onClick = {
                    val newPos = (currentPosMs + 10000L).coerceAtMost(durationMs)
                    currentPosMs = newPos
                    mediaPlayer?.seekTo(newPos.toInt())
                },
                modifier = Modifier.testTag("preview_forward_10_btn")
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
    val glass = LocalNovaGlass.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("File Details", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = glass.accent)
            }
        }
    )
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
    val glass = LocalNovaGlass.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Rename File", fontWeight = FontWeight.Bold) },
        text = {
            Column {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("File name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("rename_file_text_field")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (newName.isNotBlank()) onConfirmRename(newName.trim())
                },
                colors = ButtonDefaults.buttonColors(containerColor = glass.accent),
                modifier = Modifier.testTag("rename_file_confirm_btn")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun PrioritySelectionDialog(
    currentPriority: DownloadPriority,
    onDismiss: () -> Unit,
    onSelectPriority: (DownloadPriority) -> Unit
) {
    val glass = LocalNovaGlass.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Set Download Priority", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                DownloadPriority.entries.forEach { prio ->
                    val isSelected = prio == currentPriority
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectPriority(prio) },
                        color = if (isSelected) glass.accentSoft else glass.surfaceCard
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                prio.label,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) glass.accent else MaterialTheme.colorScheme.onSurface
                            )
                            if (isSelected) {
                                Text("Active", style = MaterialTheme.typography.labelSmall, color = glass.accent)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
