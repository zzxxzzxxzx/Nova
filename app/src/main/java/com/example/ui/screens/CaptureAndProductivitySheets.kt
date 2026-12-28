package com.example.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.browser.BrowserUrlUtils
import com.example.browser.FullPageCaptureProgress
import com.example.browser.FullPageCaptureResult
import com.example.browser.PendingHighlightSelection
import com.example.browser.ScheduledRefreshConfig
import com.example.browser.ScheduledRefreshPauseReason
import com.example.browser.ScheduledRefreshTabState
import com.example.data.db.ClipboardEntryEntity
import com.example.data.db.HighlightColor
import com.example.ui.components.NovaSwitch
import com.example.ui.theme.GlassCard
import com.example.ui.theme.LocalNovaGlass
import com.example.ui.theme.contrastOn
import com.example.ui.theme.novaOutlinedTextFieldColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScheduledRefreshDialog(
    tabTitle: String,
    tabUrl: String,
    currentState: ScheduledRefreshTabState?,
    onApply: (enabled: Boolean, intervalSeconds: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val glass = LocalNovaGlass.current
    var enabled by remember(currentState?.tabId) {
        mutableStateOf(currentState?.enabled ?: true)
    }
    var selectedSeconds by remember(currentState?.tabId) {
        mutableIntStateOf(currentState?.intervalSeconds ?: ScheduledRefreshConfig.DEFAULT_INTERVAL_SECONDS)
    }
    var customInput by remember(currentState?.tabId) {
        mutableStateOf((currentState?.intervalSeconds ?: ScheduledRefreshConfig.DEFAULT_INTERVAL_SECONDS).toString())
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Scheduled Page Refresh", style = MaterialTheme.typography.headlineSmall)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = tabTitle.ifBlank { BrowserUrlUtils.extractDisplayHost(tabUrl).ifBlank { "Current Tab" } },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Enable for this tab", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = "Pauses automatically in background, on other tabs, or while typing",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        NovaSwitch(
                            checked = enabled,
                            onCheckedChange = { enabled = it },
                            modifier = Modifier.testTag("scheduled_refresh_enable_switch")
                        )
                    }
                }

                if (currentState?.enabled == true) {
                    val statusText = if (currentState.pauseReason == ScheduledRefreshPauseReason.NONE) {
                        "Next refresh in ${currentState.remainingSeconds}s"
                    } else {
                        currentState.pauseReason.label
                    }
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Outlined.Refresh, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                Text(statusText, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                            }
                            if (currentState.refreshCount > 0) {
                                Text(
                                    text = "${currentState.refreshCount}x",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Text("Interval", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ScheduledRefreshConfig.PRESET_INTERVALS_SECONDS.forEach { preset ->
                        FilterChip(
                            selected = selectedSeconds == preset,
                            onClick = {
                                selectedSeconds = preset
                                customInput = preset.toString()
                            },
                            label = { Text(ScheduledRefreshConfig.formatIntervalLabel(preset)) },
                            modifier = Modifier.testTag("scheduled_refresh_preset_$preset")
                        )
                    }
                }

                OutlinedTextField(
                    value = customInput,
                    onValueChange = { raw ->
                        val digits = raw.filter { it.isDigit() }.take(4)
                        customInput = digits
                        digits.toIntOrNull()?.let { parsed ->
                            selectedSeconds = ScheduledRefreshConfig.clampInterval(parsed)
                        }
                    },
                    label = { Text("Custom seconds (${ScheduledRefreshConfig.MIN_INTERVAL_SECONDS}–${ScheduledRefreshConfig.MAX_INTERVAL_SECONDS})") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = novaOutlinedTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("scheduled_refresh_custom_input")
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val parsed = customInput.toIntOrNull() ?: selectedSeconds
                    onApply(enabled, ScheduledRefreshConfig.clampInterval(parsed))
                    onDismiss()
                },
                modifier = Modifier.testTag("scheduled_refresh_apply_button")
            ) {
                Text(if (enabled) "Apply" else "Turn Off", color = glass.accent)
            }
        },
        dismissButton = {
            Row {
                if (currentState?.enabled == true) {
                    TextButton(
                        onClick = {
                            onApply(false, selectedSeconds)
                            onDismiss()
                        }
                    ) { Text("Stop", color = MaterialTheme.colorScheme.error) }
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        }
    )
}

@Composable
fun HighlightComposerDialog(
    selection: PendingHighlightSelection,
    onSave: (color: HighlightColor, annotation: String, tags: String) -> Unit,
    onDismiss: () -> Unit
) {
    val glass = LocalNovaGlass.current
    var selectedColor by remember { mutableStateOf(HighlightColor.AMBER) }
    var annotation by remember { mutableStateOf("") }
    var tags by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        title = { Text("Highlight & Note", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(selectedColor.swatchHex).copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, Color(selectedColor.swatchHex).copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "\"${selection.selectedText.take(260)}\"",
                        style = MaterialTheme.typography.bodyMedium,
                        fontStyle = FontStyle.Italic,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                Text("Highlight Color", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HighlightColor.entries.forEach { color ->
                        val isSelected = selectedColor == color
                        val swatchColor = Color(color.swatchHex)
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable { selectedColor = color }
                                .testTag("highlight_color_${color.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor)
                                    .then(
                                        if (isSelected) Modifier.border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                        else Modifier
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Outlined.Check,
                                        contentDescription = "${color.label} selected",
                                        tint = contrastOn(swatchColor),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = annotation,
                    onValueChange = { annotation = it },
                    label = { Text("Note (optional)") },
                    minLines = 2,
                    maxLines = 5,
                    colors = novaOutlinedTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("highlight_annotation_input")
                )

                OutlinedTextField(
                    value = tags,
                    onValueChange = { tags = it },
                    label = { Text("Tags (comma-separated, optional)") },
                    singleLine = true,
                    colors = novaOutlinedTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("highlight_tags_input")
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(selectedColor, annotation, tags) },
                modifier = Modifier.testTag("highlight_save_button")
            ) {
                Text("Save Highlight", color = glass.accent)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun ScreenshotCaptureOverlay(
    progress: FullPageCaptureProgress,
    onCancel: () -> Unit
) {
    val glass = LocalNovaGlass.current
    val fraction = remember(progress) {
        if (progress.totalSteps > 0) (progress.step.toFloat() / progress.totalSteps.toFloat()).coerceIn(0.05f, 1f)
        else 0.1f
    }

    AlertDialog(
        onDismissRequest = onCancel,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        title = { Text("Capturing Full Page", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = progress.statusLabel,
                    style = MaterialTheme.typography.bodyMedium
                )
                com.example.ui.components.NovaLinearProgress(
                    progress = fraction,
                    modifier = Modifier.fillMaxWidth()
                )
                if (progress.totalSteps > 1) {
                    Text(
                        text = "Section ${progress.step.coerceAtLeast(1)} of ${progress.totalSteps}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onCancel,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("screenshot_capture_cancel_button")
            ) {
                Text("Cancel", color = MaterialTheme.colorScheme.error)
            }
        }
    )
}

@Composable
fun ScreenshotPreviewDialog(
    result: FullPageCaptureResult,
    onSaveToGallery: () -> Unit,
    onShare: () -> Unit,
    onDiscard: () -> Unit
) {
    val glass = LocalNovaGlass.current
    val previewImage by produceState<ImageBitmap?>(initialValue = null, key1 = result.tempFilePath) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                BitmapFactory.decodeFile(result.tempFilePath, opts)?.asImageBitmap()
            }.getOrNull()
        }
    }

    AlertDialog(
        onDismissRequest = onDiscard,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        title = {
            Column {
                Text("Screenshot Preview", style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = "${result.widthPx} × ${result.heightPx} px",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (result.usedViewportFallback && !result.fallbackReason.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = glass.accentSoft,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = result.fallbackReason,
                            style = MaterialTheme.typography.labelSmall,
                            color = glass.onAccentSoft,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                } else if (result.isPartialTruncated) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = glass.accentSoft,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Very long page captured up to safe memory limit.",
                            style = MaterialTheme.typography.labelSmall,
                            color = glass.onAccentSoft,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 160.dp, max = 360.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(glass.glassSurface)
                        .border(1.dp, glass.glassBorder, RoundedCornerShape(14.dp))
                        .verticalScroll(rememberScrollState()),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val bmp = previewImage
                    if (bmp != null) {
                        Image(
                            bitmap = bmp,
                            contentDescription = "Captured webpage preview",
                            contentScale = ContentScale.FillWidth,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Rendering preview…", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onShare,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("screenshot_share_button")
                    ) {
                        Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share")
                    }
                    Button(
                        onClick = onSaveToGallery,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = glass.accent,
                            contentColor = contrastOn(glass.accent)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("screenshot_save_button")
                    ) {
                        Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDiscard,
                modifier = Modifier.testTag("screenshot_discard_button")
            ) {
                Text("Discard")
            }
        }
    )
}

private enum class ClipboardFilter(val label: String) {
    ALL("All"),
    URLS("URLs"),
    PINNED("Pinned")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClipboardManagerSheet(
    entries: List<ClipboardEntryEntity>,
    isPrivateMode: Boolean,
    onCaptureSystemClipboard: () -> Unit,
    onAddManualClip: (String) -> Unit,
    onCopyEntry: (ClipboardEntryEntity) -> Unit,
    onOpenUrl: (String) -> Unit,
    onTogglePin: (ClipboardEntryEntity) -> Unit,
    onDeleteEntry: (ClipboardEntryEntity) -> Unit,
    onClearHistory: (includePinned: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val glass = LocalNovaGlass.current
    var searchQuery by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(ClipboardFilter.ALL) }
    var showNewClipDialog by remember { mutableStateOf(false) }
    var showClearMenu by remember { mutableStateOf(false) }

    val filtered = remember(entries, searchQuery, filter) {
        val q = searchQuery.trim()
        entries.filter { entry ->
            val matchesFilter = when (filter) {
                ClipboardFilter.ALL -> true
                ClipboardFilter.URLS -> entry.isUrl
                ClipboardFilter.PINNED -> entry.isPinned
            }
            val matchesSearch = q.isBlank() ||
                entry.content.contains(q, ignoreCase = true) ||
                entry.sourceHost.contains(q, ignoreCase = true) ||
                entry.sourceTitle.contains(q, ignoreCase = true)
            matchesFilter && matchesSearch
        }
    }

    com.example.ui.components.NovaModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.82f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Clipboard Manager", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        text = if (isPrivateMode) {
                            "Private memory only • Cleared when session closes"
                        } else {
                            "Up to 50 items • Sensitive codes & passwords filtered"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isPrivateMode) glass.accent else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close clipboard manager")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onCaptureSystemClipboard,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("clipboard_paste_system_button")
                ) {
                    Icon(Icons.Outlined.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Paste Clipboard", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = { showNewClipDialog = true },
                    modifier = Modifier.testTag("clipboard_new_manual_button")
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("New")
                }
                Box {
                    IconButton(
                        onClick = { showClearMenu = true },
                        enabled = entries.isNotEmpty(),
                        modifier = Modifier.testTag("clipboard_clear_button")
                    ) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Clear clipboard history")
                    }
                    DropdownMenu(expanded = showClearMenu, onDismissRequest = { showClearMenu = false }) {
                        DropdownMenuItem(
                            text = { Text("Clear Unpinned Items") },
                            onClick = {
                                showClearMenu = false
                                onClearHistory(false)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Clear Everything") },
                            onClick = {
                                showClearMenu = false
                                onClearHistory(true)
                            }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search clipboard history") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                colors = novaOutlinedTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("clipboard_search_field")
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ClipboardFilter.entries.forEach { tab ->
                    FilterChip(
                        selected = filter == tab,
                        onClick = { filter = tab },
                        label = { Text(tab.label) }
                    )
                }
            }

            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                        Icon(Icons.Outlined.Shield, contentDescription = null, tint = glass.accent, modifier = Modifier.size(40.dp))
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = if (entries.isEmpty()) "No clipboard items saved yet" else "No matching clipboard items",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tap Paste Clipboard or copy links/text inside NOVA. Background clipboard snooping is never used.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filtered, key = { it.id }) { entry ->
                        GlassCard(shape = RoundedCornerShape(16.dp)) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = glass.accentSoft
                                        ) {
                                            Text(
                                                text = if (entry.isUrl) "URL" else "TEXT",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = glass.accent,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        val sourceLabel = entry.sourceHost.ifBlank { entry.sourceTitle }
                                        if (sourceLabel.isNotBlank()) {
                                            Text(
                                                text = sourceLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = { onTogglePin(entry) },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.PushPin,
                                                contentDescription = if (entry.isPinned) "Unpin item" else "Pin item",
                                                tint = if (entry.isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { onCopyEntry(entry) },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy item", modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(
                                            onClick = { onDeleteEntry(entry) },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete item", modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                                Text(
                                    text = entry.content,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (entry.isUrl) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        TextButton(
                                            onClick = { onOpenUrl(entry.content) },
                                            modifier = Modifier.testTag("clipboard_open_url_${entry.id}")
                                        ) {
                                            Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Open in NOVA")
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }
    }

    if (showNewClipDialog) {
        var clipText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewClipDialog = false },
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            title = { Text("Add Clipboard Clip") },
            text = {
                OutlinedTextField(
                    value = clipText,
                    onValueChange = { clipText = it },
                    label = { Text("Text or URL") },
                    minLines = 3,
                    maxLines = 6,
                    colors = novaOutlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    enabled = clipText.isNotBlank(),
                    onClick = {
                        onAddManualClip(clipText)
                        showNewClipDialog = false
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showNewClipDialog = false }) { Text("Cancel") }
            }
        )
    }
}
