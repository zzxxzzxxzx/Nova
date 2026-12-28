package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.outlined.Tune
import com.example.browser.BrowserUrlUtils
import com.example.browser.SmartDesktopResolver
import com.example.browser.TabSession
import com.example.browser.WebCompatibilityProfile
import com.example.data.db.BrowserProfileEntity
import com.example.data.db.SiteDesktopPreferenceEntity
import com.example.data.settings.SearchShortcut
import com.example.data.settings.SearchShortcutValidationResult
import com.example.ui.components.NovaSwitch
import com.example.ui.theme.LocalNovaGlass
import com.example.ui.theme.contrastOn
import com.example.ui.theme.novaOutlinedTextFieldColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

val PROFILE_ICON_OPTIONS: List<Pair<String, ImageVector>> = listOf(
    "person" to Icons.Outlined.Person,
    "work" to Icons.Outlined.WorkOutline,
    "school" to Icons.Outlined.School,
    "code" to Icons.Outlined.Code,
    "shield" to Icons.Outlined.Shield,
    "public" to Icons.Outlined.Public
)

val PROFILE_ACCENT_HEXES: List<Long> = listOf(
    0xFF0EA5E9L,
    0xFF38BDF8L,
    0xFF6366F1L,
    0xFF10B981L,
    0xFFF59E0BL,
    0xFFEC4899L
)

fun profileIconForKey(iconKey: String): ImageVector {
    return PROFILE_ICON_OPTIONS.firstOrNull { it.first == iconKey }?.second ?: Icons.Outlined.Person
}

@Composable
fun ProfileAvatarBadge(
    profile: BrowserProfileEntity,
    size: Dp = 26.dp,
    modifier: Modifier = Modifier
) {
    val badgeColor = remember(profile.accentHex) {
        Color((profile.accentHex or 0xFF000000L).toInt())
    }
    Surface(
        shape = CircleShape,
        color = badgeColor.copy(alpha = 0.2f),
        border = BorderStroke(1.2.dp, badgeColor),
        modifier = modifier.size(size)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = profileIconForKey(profile.iconKey),
                contentDescription = null,
                tint = badgeColor,
                modifier = Modifier.size(size * 0.62f)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BrowserProfilesDialog(
    profiles: List<BrowserProfileEntity>,
    activeProfileId: String,
    isMultiProfileIsolationSupported: Boolean,
    onSwitchProfile: (String) -> Unit,
    onCreateProfile: (name: String, iconKey: String, accentHex: Long, switchImmediately: Boolean) -> Unit,
    onUpdateProfile: (profile: BrowserProfileEntity, newName: String, newIconKey: String, newAccentHex: Long, newDesktopDefault: Boolean) -> Unit,
    onDeleteProfile: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val glass = LocalNovaGlass.current
    var showCreateForm by remember { mutableStateOf(false) }
    var editingProfile by remember { mutableStateOf<BrowserProfileEntity?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        title = { Text("Browser Profiles", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = if (isMultiProfileIsolationSupported) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isMultiProfileIsolationSupported) {
                            "Each profile keeps independent tabs, history, bookmarks, favorites, and isolated WebView cookies & site storage."
                        } else {
                            "Each profile keeps independent tabs, history, bookmarks, and favorites. This Android WebView version shares normal cookies across normal profiles."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(profiles, key = { it.id }) { profile ->
                        val isActive = profile.id == activeProfileId
                        val accent = Color((profile.accentHex or 0xFF000000L).toInt())
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = if (isActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                width = if (isActive) 1.5.dp else 1.dp,
                                color = if (isActive) accent else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.large)
                                .clickable { onSwitchProfile(profile.id) }
                                .testTag("profile_item_${profile.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ProfileAvatarBadge(profile = profile, size = 34.dp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = profile.name,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (isActive) {
                                            Text(
                                                text = "Active",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                    Text(
                                        text = buildString {
                                            append(if (profile.isDefault) "Default Profile" else "Custom Profile")
                                            if (profile.desktopModeDefault) append(" • Desktop Default")
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = { editingProfile = profile },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "Edit ${profile.name}", modifier = Modifier.size(18.dp))
                                }
                                if (!profile.isDefault) {
                                    IconButton(
                                        onClick = { onDeleteProfile(profile.id) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            Icons.Outlined.DeleteOutline,
                                            contentDescription = "Delete ${profile.name}",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = { showCreateForm = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("create_profile_button")
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("New Profile")
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) { Text("Done") }
        }
    )

    if (showCreateForm) {
        ProfileEditorDialog(
            title = "Create Profile",
            initialName = "",
            initialIconKey = "work",
            initialAccentHex = PROFILE_ACCENT_HEXES[2],
            initialDesktopDefault = false,
            showDesktopDefaultToggle = false,
            confirmLabel = "Create & Switch",
            onDismiss = { showCreateForm = false },
            onSave = { name, iconKey, accentHex, _ ->
                showCreateForm = false
                onCreateProfile(name, iconKey, accentHex, true)
            }
        )
    }

    editingProfile?.let { prof ->
        ProfileEditorDialog(
            title = "Edit ${prof.name}",
            initialName = prof.name,
            initialIconKey = prof.iconKey,
            initialAccentHex = prof.accentHex,
            initialDesktopDefault = prof.desktopModeDefault,
            showDesktopDefaultToggle = true,
            confirmLabel = "Save",
            onDismiss = { editingProfile = null },
            onSave = { name, iconKey, accentHex, desktopDefault ->
                editingProfile = null
                onUpdateProfile(prof, name, iconKey, accentHex, desktopDefault)
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProfileEditorDialog(
    title: String,
    initialName: String,
    initialIconKey: String,
    initialAccentHex: Long,
    initialDesktopDefault: Boolean,
    showDesktopDefaultToggle: Boolean,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onSave: (name: String, iconKey: String, accentHex: Long, desktopDefault: Boolean) -> Unit
) {
    val glass = LocalNovaGlass.current
    var name by remember { mutableStateOf(initialName) }
    var iconKey by remember { mutableStateOf(initialIconKey) }
    var accentHex by remember { mutableLongStateOf(initialAccentHex) }
    var desktopDefault by remember { mutableStateOf(initialDesktopDefault) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        title = { Text(title, style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 28) name = it },
                    label = { Text("Profile Name") },
                    placeholder = { Text("Work, Study, Research...") },
                    singleLine = true,
                    colors = novaOutlinedTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_name_input")
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Icon", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PROFILE_ICON_OPTIONS.forEach { (key, icon) ->
                            FilterChip(
                                selected = iconKey == key,
                                onClick = { iconKey = key },
                                label = { Text(key.replaceFirstChar { it.uppercase() }) },
                                leadingIcon = { Icon(icon, null, modifier = Modifier.size(16.dp)) }
                            )
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Badge Color", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        PROFILE_ACCENT_HEXES.forEach { hex ->
                            val swatch = Color((hex or 0xFF000000L).toInt())
                            val selected = accentHex == hex
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clickable { accentHex = hex },
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = swatch,
                                    border = if (selected) {
                                        BorderStroke(2.5.dp, MaterialTheme.colorScheme.onSurface)
                                    } else {
                                        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                    },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    if (selected) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Outlined.Check, null, tint = contrastOn(swatch), modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                if (showDesktopDefaultToggle) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Desktop Mode Default", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text("Default layout for this profile", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        NovaSwitch(checked = desktopDefault, onCheckedChange = { desktopDefault = it })
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = { onSave(name.trim(), iconKey, accentHex, desktopDefault) },
                modifier = Modifier.minimumInteractiveComponentSize()
            ) { Text(confirmLabel) }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) { Text("Cancel") }
        }
    )
}

@Composable
fun TabTimelineDialog(
    tab: TabSession,
    onJumpToEntry: (String) -> Unit,
    onClearTimeline: () -> Unit,
    onDismiss: () -> Unit
) {
    val glass = LocalNovaGlass.current
    val timeFormatter = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        title = { Text("Tab History Timeline", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (tab.isIncognito) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Private timeline is memory-only and discarded when this tab closes.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                if (tab.timeline.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(30.dp)
                        )
                        Text(
                            text = "No navigation history in this tab yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(tab.timeline, key = { _, item -> item.id }) { index, entry ->
                            val isCurrent = index == tab.timelineIndex
                            val host = remember(entry.url) {
                                BrowserUrlUtils.extractDisplayHost(entry.url).ifBlank { entry.url }
                            }
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = if (isCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    width = if (isCurrent) 1.5.dp else 1.dp,
                                    color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.medium)
                                    .clickable { onJumpToEntry(entry.id) }
                                    .testTag("timeline_entry_$index")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier.size(26.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = "${index + 1}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isCurrent) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = entry.title.ifBlank { host },
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (isCurrent) {
                                                Text(
                                                    text = "Current",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                        Text(
                                            text = "$host • ${timeFormatter.format(Date(entry.visitedAt))}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) { Text("Close") }
        },
        dismissButton = {
            if (tab.timeline.isNotEmpty()) {
                TextButton(
                    onClick = onClearTimeline,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("clear_tab_timeline_button")
                ) {
                    Text("Clear Timeline", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    )
}

@Composable
fun SearchShortcutsDialog(
    shortcuts: List<SearchShortcut>,
    onUpsertShortcut: (editingId: String?, keyword: String, label: String, urlTemplate: String) -> SearchShortcutValidationResult,
    onToggleEnabled: (String) -> Unit,
    onDeleteShortcut: (String) -> Unit,
    onResetDefaults: () -> Unit,
    onDismiss: () -> Unit
) {
    val glass = LocalNovaGlass.current
    var showEditor by remember { mutableStateOf(false) }
    var editingShortcut by remember { mutableStateOf<SearchShortcut?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        title = { Text("Search Engine Shortcuts") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Type a keyword prefix like \"yt: trailers\" or \"wiki: kotlin\" in the address bar to search directly.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(shortcuts, key = { it.id }) { shortcut ->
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
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = "${shortcut.keyword}:",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = shortcut.label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = shortcut.urlTemplate,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                NovaSwitch(
                                    checked = shortcut.isEnabled,
                                    onCheckedChange = { onToggleEnabled(shortcut.id) }
                                )
                                IconButton(
                                    onClick = {
                                        editingShortcut = shortcut
                                        showEditor = true
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "Edit ${shortcut.label}", modifier = Modifier.size(18.dp))
                                }
                                if (!shortcut.isBuiltIn) {
                                    IconButton(
                                        onClick = { onDeleteShortcut(shortcut.id) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            Icons.Outlined.DeleteOutline,
                                            contentDescription = "Delete ${shortcut.label}",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = {
                        editingShortcut = null
                        showEditor = true
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("add_search_shortcut_button")
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Custom Shortcut")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        },
        dismissButton = {
            TextButton(onClick = onResetDefaults) {
                Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Reset")
            }
        }
    )

    if (showEditor) {
        var keyword by remember(editingShortcut) { mutableStateOf(editingShortcut?.keyword ?: "") }
        var label by remember(editingShortcut) { mutableStateOf(editingShortcut?.label ?: "") }
        var template by remember(editingShortcut) { mutableStateOf(editingShortcut?.urlTemplate ?: "https://") }
        var errorMsg by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showEditor = false },
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            title = { Text(if (editingShortcut == null) "New Search Shortcut" else "Edit Shortcut") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = keyword,
                        onValueChange = { keyword = it.lowercase(); errorMsg = null },
                        label = { Text("Keyword (e.g. mdn)") },
                        singleLine = true,
                        colors = novaOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = label,
                        onValueChange = { label = it; errorMsg = null },
                        label = { Text("Display Name (e.g. MDN Docs)") },
                        singleLine = true,
                        colors = novaOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = template,
                        onValueChange = { template = it; errorMsg = null },
                        label = { Text("URL Template (must include %s)") },
                        placeholder = { Text("https://developer.mozilla.org/search?q=%s") },
                        singleLine = true,
                        colors = novaOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    errorMsg?.let { err ->
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = glass.errorColor
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val result = onUpsertShortcut(editingShortcut?.id, keyword, label, template)
                        if (result.isValid) {
                            showEditor = false
                        } else {
                            errorMsg = result.errorMessage ?: "Invalid shortcut settings"
                        }
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEditor = false }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SiteDesktopRulesDialog(
    rules: List<SiteDesktopPreferenceEntity>,
    currentUrl: String,
    onSetRule: (urlOrDomain: String, enabled: Boolean?) -> Unit = { _, _ -> },
    onSaveCompatibilityRule: (
        urlOrDomain: String,
        profile: WebCompatibilityProfile,
        forceZoom: Boolean,
        applyViewportShim: Boolean
    ) -> Unit = { domain, profile, _, _ ->
        onSetRule(domain, profile == WebCompatibilityProfile.DESKTOP)
    },
    onResetRule: (urlOrDomain: String) -> Unit = { domain -> onSetRule(domain, null) },
    onToggleAntiFingerprintException: ((urlOrDomain: String) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val glass = LocalNovaGlass.current
    val initialDomain = remember(currentUrl) { SmartDesktopResolver.normalizeDomain(currentUrl) }
    var domainInput by remember(initialDomain) { mutableStateOf(initialDomain) }
    val matchingRule = remember(rules, domainInput) {
        val norm = SmartDesktopResolver.normalizeDomain(domainInput)
        rules.firstOrNull { it.domain == norm }
    }
    var selectedProfile by remember(matchingRule?.domain, matchingRule?.compatProfile, matchingRule?.desktopEnabled) {
        mutableStateOf(
            if (matchingRule != null) {
                WebCompatibilityProfile.fromStored(matchingRule.compatProfile, matchingRule.desktopEnabled)
            } else {
                WebCompatibilityProfile.DESKTOP
            }
        )
    }
    var forceZoom by remember(matchingRule?.domain, matchingRule?.forceZoom) {
        mutableStateOf(matchingRule?.forceZoom ?: false)
    }
    var applyViewportShim by remember(matchingRule?.domain, matchingRule?.applyViewportShim) {
        mutableStateOf(matchingRule?.applyViewportShim ?: false)
    }

    val selectableProfiles = remember {
        listOf(
            WebCompatibilityProfile.MOBILE,
            WebCompatibilityProfile.DESKTOP,
            WebCompatibilityProfile.ANDROID_LEGACY_COMPAT,
            WebCompatibilityProfile.MOBILE_WIDE_VIEWPORT
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        icon = { Icon(Icons.Outlined.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text("Website Compatibility Mode") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Configure per-site layout, supported User-Agent profile, and targeted rendering fixes. Changes reload the matching active tab without affecting other sites.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = domainInput,
                    onValueChange = { domainInput = it },
                    label = { Text("Domain (e.g. docs.github.com)") },
                    singleLine = true,
                    colors = novaOutlinedTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("site_compat_domain_input")
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Compatibility Profile", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        selectableProfiles.forEach { profile ->
                            FilterChip(
                                selected = selectedProfile == profile,
                                onClick = { selectedProfile = profile },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (profile == WebCompatibilityProfile.DESKTOP) {
                                            Icons.Outlined.DesktopWindows
                                        } else {
                                            Icons.Outlined.PhoneAndroid
                                        },
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text(profile.shortLabel) },
                                modifier = Modifier.testTag("site_compat_profile_${profile.name.lowercase()}")
                            )
                        }
                    }
                    Text(
                        text = selectedProfile.description,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = glass.glassSurface,
                    border = BorderStroke(1.dp, glass.glassBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Force Pinch-Zoom", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text(
                                    text = "Unlock zoom on this site only when pages block scaling.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            NovaSwitch(
                                checked = forceZoom,
                                onCheckedChange = { forceZoom = it },
                                modifier = Modifier.testTag("site_compat_force_zoom_switch")
                            )
                        }
                        HorizontalDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Viewport Reflow Fix", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text(
                                    text = "Apply targeted mobile viewport & width containment on this domain.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            NovaSwitch(
                                checked = applyViewportShim,
                                onCheckedChange = { applyViewportShim = it },
                                modifier = Modifier.testTag("site_compat_viewport_shim_switch")
                            )
                        }
                        if (onToggleAntiFingerprintException != null) {
                            val normalizedTarget = SmartDesktopResolver.normalizeDomain(domainInput)
                            HorizontalDivider()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Anti-Fingerprinting Exception", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    Text(
                                        text = "Use standard device WebView User-Agent on this domain.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                NovaSwitch(
                                    checked = matchingRule?.antiFingerprintException ?: false,
                                    enabled = normalizedTarget.isNotBlank(),
                                    onCheckedChange = {
                                        if (normalizedTarget.isNotBlank()) {
                                            onToggleAntiFingerprintException(normalizedTarget)
                                        }
                                    },
                                    modifier = Modifier.testTag("site_compat_antifingerprint_exception_switch")
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val normalizedInput = SmartDesktopResolver.normalizeDomain(domainInput)
                    if (matchingRule != null && normalizedInput.isNotBlank()) {
                        OutlinedButton(
                            onClick = { onResetRule(normalizedInput) },
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("site_compat_reset_button")
                        ) {
                            Icon(Icons.Outlined.RestartAlt, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Reset Site")
                        }
                    }
                    OutlinedButton(
                        enabled = normalizedInput.isNotBlank(),
                        onClick = {
                            onSaveCompatibilityRule(
                                normalizedInput,
                                selectedProfile,
                                forceZoom,
                                applyViewportShim
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("site_compat_save_button")
                    ) {
                        Icon(Icons.Outlined.Check, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Apply & Reload")
                    }
                }

                HorizontalDivider()

                if (rules.isEmpty()) {
                    Text(
                        text = "No per-site compatibility rules saved yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    Text(
                        text = "Saved Site Rules (${rules.size})",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        rules.forEach { rule ->
                            val ruleProfile = WebCompatibilityProfile.fromStored(rule.compatProfile, rule.desktopEnabled)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = glass.glassSurface,
                                border = BorderStroke(1.dp, glass.glassBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        domainInput = rule.domain
                                        selectedProfile = ruleProfile
                                        forceZoom = rule.forceZoom
                                        applyViewportShim = rule.applyViewportShim
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (ruleProfile == WebCompatibilityProfile.DESKTOP) {
                                            Icons.Outlined.DesktopWindows
                                        } else {
                                            Icons.Outlined.PhoneAndroid
                                        },
                                        contentDescription = null,
                                        tint = glass.accent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = rule.domain,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = buildString {
                                                append(ruleProfile.label)
                                                if (rule.forceZoom) append(" • Force Zoom")
                                                if (rule.applyViewportShim) append(" • Viewport Fix")
                                                if (rule.antiFingerprintException) append(" • Anti-FP Exempt")
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = glass.accent
                                        )
                                    }
                                    IconButton(
                                        onClick = { onResetRule(rule.domain) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            Icons.Outlined.DeleteOutline,
                                            contentDescription = "Reset ${rule.domain} to default",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        }
    )
}

