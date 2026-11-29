package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.browser.BrowserUrlUtils
import com.example.browser.PageIntelligenceResult
import com.example.browser.WebHighlightEngine
import com.example.data.db.HighlightColor
import com.example.data.db.ReadingListEntity
import com.example.data.db.WebNoteEntity
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GlassIconButton
import com.example.ui.theme.LocalNovaGlass
import com.example.ui.theme.contrastOn
import com.example.ui.theme.novaOutlinedTextFieldColors

@Composable
fun ReadingListScreen(
    items: List<ReadingListEntity>,
    onOpenUrl: (String) -> Unit,
    onToggleRead: (Long, Boolean) -> Unit,
    onDelete: (Long) -> Unit,
    onBack: () -> Unit
) {
    var showUnreadOnly by remember { mutableStateOf(false) }
    val filtered = remember(items, showUnreadOnly) {
        if (showUnreadOnly) items.filter { !it.isRead } else items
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
                        modifier = Modifier.testTag("reading_list_back_button")
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("Reading List", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                }
                FilterChip(
                    selected = showUnreadOnly,
                    onClick = { showUnreadOnly = !showUnreadOnly },
                    label = { Text(if (showUnreadOnly) "Unread" else "All (${items.size})") }
                )
            }

            if (filtered.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                        Icon(
                            Icons.AutoMirrored.Outlined.MenuBook,
                            contentDescription = null,
                            tint = LocalNovaGlass.current.accent,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("No saved articles", style = MaterialTheme.typography.titleLarge)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "Save any webpage from the browser menu to read later.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(filtered, key = { it.id }) { item ->
                        GlassCard(
                            shape = RoundedCornerShape(18.dp),
                            onClick = { onOpenUrl(item.url) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(onClick = { onToggleRead(item.id, !item.isRead) }) {
                                    Icon(
                                        imageVector = if (item.isRead) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                        contentDescription = if (item.isRead) "Mark unread" else "Mark read",
                                        tint = if (item.isRead) LocalNovaGlass.current.successColor else LocalNovaGlass.current.accent
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        textDecoration = if (item.isRead) TextDecoration.LineThrough else TextDecoration.None,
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
                                    if (item.excerpt.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = item.excerpt,
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                IconButton(onClick = { onDelete(item.id) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private enum class NotesFilter(val label: String) {
    ALL("All"),
    HIGHLIGHTS("Highlights"),
    CLIPS("Clips"),
    NOTES("Notes")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WebNotesScreen(
    notes: List<WebNoteEntity>,
    activePageUrl: String,
    activePageTitle: String,
    onOpenUrl: (String) -> Unit,
    onLocateHighlight: (WebNoteEntity) -> Unit = { onOpenUrl(it.linkedUrl) },
    onSaveNote: (title: String, content: String, linkedUrl: String, linkedTitle: String) -> Unit,
    onUpdateNote: (WebNoteEntity) -> Unit,
    onDeleteNote: (Long) -> Unit,
    onBack: () -> Unit
) {
    val glass = LocalNovaGlass.current
    var editingNote by remember { mutableStateOf<WebNoteEntity?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(NotesFilter.ALL) }

    val filteredNotes = remember(notes, searchQuery, selectedFilter) {
        val q = searchQuery.trim()
        notes.filter { note ->
            val matchesFilter = when (selectedFilter) {
                NotesFilter.ALL -> true
                NotesFilter.HIGHLIGHTS -> note.isHighlight
                NotesFilter.CLIPS -> note.isClip && !note.isHighlight
                NotesFilter.NOTES -> !note.isClip && !note.isHighlight
            }
            val matchesSearch = q.isBlank() ||
                note.title.contains(q, ignoreCase = true) ||
                note.content.contains(q, ignoreCase = true) ||
                note.annotation.contains(q, ignoreCase = true) ||
                note.tags.contains(q, ignoreCase = true) ||
                note.linkedUrl.contains(q, ignoreCase = true) ||
                note.linkedTitle.contains(q, ignoreCase = true)
            matchesFilter && matchesSearch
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
                        modifier = Modifier.testTag("notes_back_button")
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("Notes & Highlights", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                }
                GlassIconButton(
                    icon = Icons.Outlined.Add,
                    contentDescription = "Create note",
                    onClick = { showCreateDialog = true },
                    modifier = Modifier.testTag("notes_add_button")
                )
            }

            if (notes.isNotEmpty()) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search notes, highlights, or tags") },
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
                        .testTag("notes_search_field")
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NotesFilter.entries.forEach { f ->
                        FilterChip(
                            selected = selectedFilter == f,
                            onClick = { selectedFilter = f },
                            label = { Text(f.label) },
                            modifier = Modifier.testTag("notes_filter_${f.name.lowercase()}")
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            if (filteredNotes.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                        Icon(
                            Icons.Outlined.EditNote,
                            contentDescription = null,
                            tint = glass.accent,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = if (notes.isEmpty()) "No notes or highlights yet" else "No matching notes",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (notes.isEmpty()) {
                                "Select text on any webpage to highlight or clip it, create research notes, or tap + above."
                            } else {
                                "Try clearing your search query or switching filter tabs."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(filteredNotes, key = { it.id }) { note ->
                        val highlightSwatchColor = remember(note.isHighlight, note.highlightColor) {
                            if (note.isHighlight) Color(WebHighlightEngine.resolveHighlightColor(note.highlightColor).swatchHex)
                            else glass.accent
                        }
                        GlassCard(
                            shape = RoundedCornerShape(18.dp),
                            onClick = { editingNote = note }
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (note.isHighlight) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(highlightSwatchColor)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(
                                                text = note.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (note.isHighlight) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = highlightSwatchColor.copy(alpha = 0.20f)
                                                ) {
                                                    Text(
                                                        text = "HIGHLIGHT",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = highlightSwatchColor,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            } else if (note.isClip) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = glass.accentSoft
                                                ) {
                                                    Text(
                                                        text = "CLIP",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = glass.accent,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    IconButton(onClick = { onDeleteNote(note.id) }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete note")
                                    }
                                }

                                if (note.isHighlight) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = highlightSwatchColor.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, highlightSwatchColor.copy(alpha = 0.35f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "\"${note.content}\"",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontStyle = FontStyle.Italic,
                                            maxLines = 4,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                    if (note.annotation.isNotBlank()) {
                                        Text(
                                            text = note.annotation,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                    if (note.contextSnippet.isNotBlank()) {
                                        Text(
                                            text = note.contextSnippet,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                } else {
                                    Text(
                                        text = note.content,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 4,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                val parsedTags = remember(note.tags) {
                                    note.tags.split(",").map { it.trim() }.filter { it.isNotBlank() }
                                }
                                if (parsedTags.isNotEmpty()) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        parsedTags.forEach { tag ->
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = glass.glassSurface,
                                                border = BorderStroke(1.dp, glass.glassBorder)
                                            ) {
                                                Text(
                                                    text = "#$tag",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = glass.accent,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                if (note.linkedUrl.isNotBlank()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        AssistChip(
                                            onClick = { onOpenUrl(note.linkedUrl) },
                                            leadingIcon = { Icon(Icons.Outlined.Link, null, modifier = Modifier.size(16.dp)) },
                                            label = {
                                                Text(
                                                    note.linkedTitle.ifBlank { BrowserUrlUtils.extractDisplayHost(note.linkedUrl) },
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            },
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (note.isHighlight && BrowserUrlUtils.isAllowedWebUrl(note.linkedUrl)) {
                                            TextButton(
                                                onClick = { onLocateHighlight(note) },
                                                modifier = Modifier.testTag("locate_highlight_${note.id}")
                                            ) {
                                                Icon(Icons.Outlined.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Locate")
                                            }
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

    if (showCreateDialog) {
        NoteEditorDialog(
            initialTitle = "",
            initialContent = "",
            linkedUrlHint = activePageUrl,
            isHighlight = false,
            initialHighlightColor = HighlightColor.AMBER,
            initialAnnotation = "",
            initialTags = "",
            onDismiss = { showCreateDialog = false },
            onSave = { t, c, linkToPage, _, _, _ ->
                onSaveNote(
                    t,
                    c,
                    if (linkToPage) activePageUrl else "",
                    if (linkToPage) activePageTitle else ""
                )
                showCreateDialog = false
            }
        )
    }

    editingNote?.let { note ->
        NoteEditorDialog(
            initialTitle = note.title,
            initialContent = note.content,
            linkedUrlHint = note.linkedUrl,
            isHighlight = note.isHighlight,
            initialHighlightColor = WebHighlightEngine.resolveHighlightColor(note.highlightColor),
            initialAnnotation = note.annotation,
            initialTags = note.tags,
            onDismiss = { editingNote = null },
            onSave = { t, c, _, hlColor, hlAnnotation, hlTags ->
                onUpdateNote(
                    note.copy(
                        title = t,
                        content = c,
                        highlightColor = if (note.isHighlight) hlColor.name else note.highlightColor,
                        annotation = hlAnnotation.trim(),
                        tags = hlTags.trim()
                    )
                )
                editingNote = null
            }
        )
    }
}

@Composable
private fun NoteEditorDialog(
    initialTitle: String,
    initialContent: String,
    linkedUrlHint: String,
    isHighlight: Boolean,
    initialHighlightColor: HighlightColor,
    initialAnnotation: String,
    initialTags: String,
    onDismiss: () -> Unit,
    onSave: (String, String, Boolean, HighlightColor, String, String) -> Unit
) {
    var title by remember { mutableStateOf(initialTitle) }
    var content by remember { mutableStateOf(initialContent) }
    var attachPage by remember { mutableStateOf(linkedUrlHint.startsWith("http")) }
    var selectedColor by remember { mutableStateOf(initialHighlightColor) }
    var annotation by remember { mutableStateOf(initialAnnotation) }
    var tags by remember { mutableStateOf(initialTags) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                when {
                    isHighlight -> "Edit Highlight"
                    initialTitle.isBlank() -> "New Note"
                    else -> "Edit Note"
                }
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    colors = novaOutlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text(if (isHighlight) "Highlighted Text" else "Content") },
                    minLines = 3,
                    maxLines = 7,
                    colors = novaOutlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                if (isHighlight) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HighlightColor.entries.forEach { color ->
                            val isSelected = selectedColor == color
                            val swatch = Color(color.swatchHex)
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .clickable { selectedColor = color },
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(swatch)
                                        .then(
                                            if (isSelected) Modifier.border(2.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                            else Modifier
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            Icons.Outlined.Check,
                                            contentDescription = color.label,
                                            tint = contrastOn(swatch),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = annotation,
                        onValueChange = { annotation = it },
                        label = { Text("Note / Annotation") },
                        minLines = 2,
                        maxLines = 5,
                        colors = novaOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = tags,
                    onValueChange = { tags = it },
                    label = { Text("Tags (comma-separated)") },
                    singleLine = true,
                    colors = novaOutlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                if (linkedUrlHint.startsWith("http") && initialTitle.isBlank()) {
                    FilterChip(
                        selected = attachPage,
                        onClick = { attachPage = !attachPage },
                        label = { Text("Link to current page") }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = content.isNotBlank(),
                onClick = { onSave(title.ifBlank { "Note" }, content, attachPage, selectedColor, annotation, tags) }
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

private enum class ReaderPaperTheme(val label: String) {
    DEFAULT("Theme"),
    SEPIA("Sepia"),
    NIGHT("Night")
}

@Composable
fun ReaderModeOverlay(
    title: String,
    content: String,
    isSpeaking: Boolean,
    pageUrl: String = "",
    onReadAloud: () -> Unit,
    onStopReading: () -> Unit,
    onSaveToNotes: () -> Unit,
    onCopyLink: (String) -> Unit = {},
    onShowToast: (String) -> Unit = {},
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val glass = LocalNovaGlass.current
    var fontSizeSp by remember { mutableFloatStateOf(17f) }
    var useSerifFont by remember { mutableStateOf(true) }
    var paperTheme by remember { mutableStateOf(ReaderPaperTheme.DEFAULT) }

    val readerBg = when (paperTheme) {
        ReaderPaperTheme.DEFAULT -> MaterialTheme.colorScheme.background
        ReaderPaperTheme.SEPIA -> Color(0xFFF6EFE2)
        ReaderPaperTheme.NIGHT -> Color(0xFF0E1015)
    }
    val readerFg = when (paperTheme) {
        ReaderPaperTheme.DEFAULT -> MaterialTheme.colorScheme.onBackground
        ReaderPaperTheme.SEPIA -> Color(0xFF33291E)
        ReaderPaperTheme.NIGHT -> Color(0xFFE7EBF3)
    }
    val readerMuted = readerFg.copy(alpha = 0.68f)
    val wordCount = remember(content) {
        content.trim().split(Regex("\\s+")).count { it.isNotBlank() }
    }
    val estimatedMinutes = remember(wordCount) { ((wordCount + 199) / 200).coerceAtLeast(1) }
    val readerFontFamily = if (useSerifFont) FontFamily.Serif else FontFamily.SansSerif

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = readerBg,
        contentColor = readerFg
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .widthIn(max = 680.dp)
                    .padding(horizontal = 18.dp, vertical = 10.dp)
            ) {
                GlassCard(shape = RoundedCornerShape(20.dp), elevated = true) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.AutoMirrored.Outlined.MenuBook, contentDescription = null, tint = glass.accent)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Reader Mode", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = if (isSpeaking) onStopReading else onReadAloud) {
                                Icon(
                                    imageVector = if (isSpeaking) Icons.Outlined.Stop else Icons.Outlined.RecordVoiceOver,
                                    contentDescription = if (isSpeaking) "Stop reading aloud" else "Read aloud",
                                    tint = glass.accent
                                )
                            }
                            if (pageUrl.isNotBlank()) {
                                IconButton(
                                    onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("Article URL", pageUrl))
                                        onCopyLink(pageUrl)
                                        onShowToast("Link copied to clipboard")
                                    },
                                    modifier = Modifier.testTag("reader_copy_link_button")
                                ) {
                                    Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy article link")
                                }
                                IconButton(
                                    onClick = {
                                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, title)
                                            putExtra(Intent.EXTRA_TEXT, pageUrl)
                                        }
                                        context.startActivity(Intent.createChooser(sendIntent, "Share article"))
                                    },
                                    modifier = Modifier.testTag("reader_share_link_button")
                                ) {
                                    Icon(Icons.Outlined.Share, contentDescription = "Share article")
                                }
                            }
                            IconButton(onClick = onSaveToNotes) {
                                Icon(Icons.Outlined.EditNote, contentDescription = "Save article to Notes")
                            }
                            IconButton(onClick = onClose, modifier = Modifier.testTag("reader_close_button")) {
                                Icon(Icons.Outlined.Close, contentDescription = "Exit Reader Mode")
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = useSerifFont,
                        onClick = { useSerifFont = !useSerifFont },
                        label = { Text(if (useSerifFont) "Serif" else "Sans") }
                    )
                    ReaderPaperTheme.entries.forEach { theme ->
                        FilterChip(
                            selected = paperTheme == theme,
                            onClick = { paperTheme = theme },
                            label = { Text(theme.label) }
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Text Size", style = MaterialTheme.typography.labelMedium, color = readerMuted)
                    Spacer(modifier = Modifier.width(12.dp))
                    Slider(
                        value = fontSizeSp,
                        onValueChange = { fontSizeSp = it },
                        valueRange = 14f..24f,
                        modifier = Modifier.weight(1f)
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineMedium.copy(fontFamily = readerFontFamily),
                        fontWeight = FontWeight.Bold,
                        color = readerFg
                    )
                    val hostLabel = if (pageUrl.isNotBlank()) BrowserUrlUtils.extractDisplayHost(pageUrl) else ""
                    Text(
                        text = if (hostLabel.isNotBlank()) "$hostLabel • ~$estimatedMinutes min read" else "~$estimatedMinutes min read",
                        style = MaterialTheme.typography.labelMedium,
                        color = readerMuted
                    )
                    HorizontalDivider(color = readerMuted.copy(alpha = 0.25f))
                    content.split("\n\n").forEach { block ->
                        val trimmed = block.trim()
                        if (trimmed.startsWith("## ")) {
                            Text(
                                text = trimmed.removePrefix("## "),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontSize = (fontSizeSp + 3f).sp,
                                    fontFamily = readerFontFamily
                                ),
                                fontWeight = FontWeight.SemiBold,
                                color = glass.accent
                            )
                        } else if (trimmed.isNotBlank()) {
                            Text(
                                text = trimmed,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontSize = fontSizeSp.sp,
                                    lineHeight = (fontSizeSp * 1.55f).sp,
                                    fontFamily = readerFontFamily
                                ),
                                color = readerFg
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PageIntelligenceSheet(
    result: PageIntelligenceResult,
    isLoading: Boolean,
    onSearchKeyword: (String) -> Unit,
    onSaveTableNote: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val glass = LocalNovaGlass.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Outline", "Tables (${result.tables.size})", "Units (${result.unitConversions.size})", "Insights")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = glass.solidDialogBg,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.78f)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Page Intelligence Tools", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close tools")
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                tabs.forEachIndexed { idx, label ->
                    FilterChip(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        label = { Text(label) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when (selectedTab) {
                        0 -> {
                            if (result.outline.isEmpty()) {
                                item { Text("No section headings found on this page.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                            } else {
                                items(result.outline) { item ->
                                    GlassCard(shape = RoundedCornerShape(14.dp)) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = ((item.level - 1).coerceAtLeast(0) * 14 + 12).dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Outlined.Description, null, tint = glass.accent, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("H${item.level}: ${item.text}", style = MaterialTheme.typography.bodyMedium)
                                        }
                                    }
                                }
                            }
                        }

                        1 -> {
                            if (result.tables.isEmpty()) {
                                item { Text("No HTML data tables found on this page.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                            } else {
                                items(result.tables) { tbl ->
                                    GlassCard(shape = RoundedCornerShape(16.dp)) {
                                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(Icons.Outlined.TableChart, null, tint = glass.accent, modifier = Modifier.size(18.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(tbl.caption, fontWeight = FontWeight.SemiBold)
                                                }
                                                TextButton(onClick = {
                                                    val csv = buildString {
                                                        if (tbl.headers.isNotEmpty()) appendLine(tbl.headers.joinToString(" | "))
                                                        tbl.rows.forEach { appendLine(it.joinToString(" | ")) }
                                                    }
                                                    onSaveTableNote(tbl.caption, csv)
                                                }) { Text("Save Note") }
                                            }
                                            if (tbl.headers.isNotEmpty()) {
                                                Text(
                                                    tbl.headers.joinToString("  •  "),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = glass.accent
                                                )
                                            }
                                            tbl.rows.take(8).forEach { row ->
                                                Text(row.joinToString("  |  "), style = MaterialTheme.typography.bodySmall)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        2 -> {
                            if (result.unitConversions.isEmpty()) {
                                item {
                                    Text(
                                        "No measurements (°C/°F, km/mi, kg/lb, cm/in) detected on this page.",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } else {
                                items(result.unitConversions) { conv ->
                                    GlassCard(shape = RoundedCornerShape(14.dp)) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column {
                                                Text(conv.category, style = MaterialTheme.typography.labelSmall, color = glass.accent)
                                                Text("${conv.sourceExpression}  →  ${conv.convertedExpression}", fontWeight = FontWeight.SemiBold)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        3 -> {
                            item {
                                GlassCard(shape = RoundedCornerShape(16.dp)) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text("Page Metrics", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                        Text("Word count: ${result.metrics.wordCount}")
                                        Text("DOM nodes: ${result.metrics.domNodes}")
                                        Text("Estimated JS heap: ${result.metrics.estimatedHeapMb} MB")
                                    }
                                }
                            }
                            if (result.keywords.isNotEmpty()) {
                                item {
                                    Text("Detected Keywords (Tap to search web)", style = MaterialTheme.typography.titleSmall)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        result.keywords.forEach { kw ->
                                            AssistChip(
                                                onClick = { onSearchKeyword(kw) },
                                                leadingIcon = { Icon(Icons.Outlined.Search, null, modifier = Modifier.size(16.dp)) },
                                                label = { Text(kw) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(20.dp)) }
                }
            }
        }
    }
}
