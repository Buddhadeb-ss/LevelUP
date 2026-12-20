package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.NoteAlt
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.NoteAccent
import com.example.data.NoteEntity
import com.example.ui.BaseLayerUiState
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.StatusTagChip
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.LocalBaseLayerColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun NotesScreen(
    state: BaseLayerUiState,
    openEditorForNoteId: Long?,
    onClearOpenRequest: () -> Unit,
    onSaveNote: (NoteEntity) -> Unit,
    onTogglePin: (NoteEntity) -> Unit,
    onDeleteNote: (NoteEntity) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalBaseLayerColors.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("ALL") } // "ALL", "PINNED", or tag name
    var isGridView by remember { mutableStateOf(true) }
    var activeEditorNote by remember { mutableStateOf<NoteEntity?>(null) }
    var isEditorOpen by remember { mutableStateOf(false) }

    // Open requested note from Today screen quick card
    androidx.compose.runtime.LaunchedEffect(openEditorForNoteId) {
        if (openEditorForNoteId != null) {
            if (openEditorForNoteId == -1L) {
                activeEditorNote = null
                isEditorOpen = true
                onClearOpenRequest()
            } else {
                val found = state.notes.firstOrNull { it.id == openEditorForNoteId }
                if (found != null) {
                    activeEditorNote = found
                    isEditorOpen = true
                }
                onClearOpenRequest()
            }
        }
    }

    val filteredNotes = remember(state.notes, searchQuery, selectedFilter) {
        val q = searchQuery.trim().lowercase()
        state.notes.filter { note ->
            val matchFilter = when (selectedFilter) {
                "ALL" -> true
                "PINNED" -> note.isPinned
                else -> note.tag.equals(selectedFilter, ignoreCase = true)
            }
            val matchQuery = q.isEmpty() ||
                note.title.lowercase().contains(q) ||
                note.content.lowercase().contains(q) ||
                note.tag.lowercase().contains(q)
            matchFilter && matchQuery
        }
    }

    if (isEditorOpen) {
        NoteEditorFullView(
            initial = activeEditorNote,
            existingTags = state.availableNoteTags,
            onBack = { isEditorOpen = false },
            onSave = { updated ->
                onSaveNote(updated)
                isEditorOpen = false
            },
            onDelete = activeEditorNote?.let { existing ->
                {
                    onDeleteNote(existing)
                    isEditorOpen = false
                }
            },
            onNotify = onNotify
        )
        return
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Notes", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = "${state.notes.size} saved · Keep anything you want",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
                IconButton(
                    onClick = { isGridView = !isGridView },
                    modifier = Modifier.testTag("notes_layout_toggle")
                ) {
                    Icon(
                        imageVector = if (isGridView) Icons.Outlined.ViewAgenda else Icons.Outlined.GridView,
                        contentDescription = if (isGridView) "Switch to list view" else "Switch to grid view",
                        tint = colors.textSecondary
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search notes, lists, ideas…") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = "Search notes") },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("notes_search_input")
            )

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedFilter == "ALL",
                    onClick = { selectedFilter = "ALL" },
                    label = { Text("All (${state.notes.size})") }
                )
                FilterChip(
                    selected = selectedFilter == "PINNED",
                    onClick = { selectedFilter = "PINNED" },
                    label = { Text("Pinned (${state.pinnedNotes.size})") }
                )
                state.availableNoteTags.forEach { tag ->
                    FilterChip(
                        selected = selectedFilter.equals(tag, ignoreCase = true),
                        onClick = { selectedFilter = if (selectedFilter.equals(tag, ignoreCase = true)) "ALL" else tag },
                        label = { Text(tag) }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            if (filteredNotes.isEmpty()) {
                EmptyStatePanel(
                    title = if (state.notes.isEmpty()) "Your notebook is open" else "No matching notes",
                    description = if (state.notes.isEmpty()) {
                        "Write down anything — quick thoughts, checklists, study reminders, quotes, or plans."
                    } else {
                        "Try clearing your search or switching tags."
                    },
                    icon = { Icon(Icons.Outlined.NoteAlt, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(34.dp)) },
                    actionLabel = if (state.notes.isEmpty()) "Write First Note" else "Clear Search",
                    onAction = {
                        if (state.notes.isEmpty()) {
                            activeEditorNote = null
                            isEditorOpen = true
                        } else {
                            searchQuery = ""
                            selectedFilter = "ALL"
                        }
                    }
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(if (isGridView) 2 else 1),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 110.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("notes_grid")
                ) {
                    items(filteredNotes, key = { it.id }) { note ->
                        FreeformNoteCard(
                            note = note,
                            compact = isGridView,
                            onClick = {
                                activeEditorNote = note
                                isEditorOpen = true
                            },
                            onTogglePin = { onTogglePin(note) }
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                activeEditorNote = null
                isEditorOpen = true
            },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 20.dp)
                .testTag("new_note_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "New Note")
        }
    }
}

@Composable
private fun noteAccentColor(key: String): Color {
    val colors = LocalBaseLayerColors.current
    return when (NoteAccent.fromKey(key)) {
        NoteAccent.SLATE -> colors.cardBorderStrong
        NoteAccent.EMERALD -> colors.emerald
        NoteAccent.AMBER -> colors.amber
        NoteAccent.CYAN -> CyanAccent
        NoteAccent.ROSE -> colors.rose
        NoteAccent.INDIGO -> IndigoAccent
    }
}

@Composable
private fun FreeformNoteCard(
    note: NoteEntity,
    compact: Boolean,
    onClick: () -> Unit,
    onTogglePin: () -> Unit
) {
    val colors = LocalBaseLayerColors.current
    val accent = noteAccentColor(note.accentColor)
    val isSlate = NoteAccent.fromKey(note.accentColor) == NoteAccent.SLATE

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = 1.dp,
            color = if (isSlate) colors.cardBorder else accent.copy(alpha = 0.45f)
        ),
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("note_card_${note.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Subtle color header bar
            if (!isSlate) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .background(accent)
                )
            }
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = note.title.ifBlank { "Untitled" },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = if (compact) 2 else 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onTogglePin,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = if (note.isPinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                            contentDescription = if (note.isPinned) "Unpin note" else "Pin note",
                            tint = if (note.isPinned) colors.amber else colors.textMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                if (note.content.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = note.content,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        maxLines = if (compact) 5 else 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (note.tag.isNotBlank()) {
                        StatusTagChip(
                            text = note.tag,
                            foreground = if (isSlate) colors.textSecondary else accent,
                            background = if (isSlate) MaterialTheme.colorScheme.surfaceContainerHigh else accent.copy(alpha = 0.14f)
                        )
                    } else {
                        Spacer(Modifier.width(1.dp))
                    }
                    Text(
                        text = formatRelativeMillis(note.updatedAtMillis),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun NoteEditorFullView(
    initial: NoteEntity?,
    existingTags: List<String>,
    onBack: () -> Unit,
    onSave: (NoteEntity) -> Unit,
    onDelete: (() -> Unit)?,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val colors = LocalBaseLayerColors.current

    var title by remember { mutableStateOf(initial?.title ?: "") }
    var content by remember { mutableStateOf(initial?.content ?: "") }
    var tag by remember { mutableStateOf(initial?.tag ?: "Personal") }
    var accentKey by remember { mutableStateOf(initial?.accentColor ?: NoteAccent.SLATE.key) }
    var isPinned by remember { mutableStateOf(initial?.isPinned ?: false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val quickTags = remember(existingTags) {
        (listOf("Personal", "Study", "Ideas", "Lists") + existingTags).distinctBy { it.lowercase() }
    }

    fun saveAndClose() {
        val hasContent = title.isNotBlank() || content.isNotBlank()
        if (hasContent) {
            onSave(
                (initial ?: NoteEntity()).copy(
                    title = title.trim(),
                    content = content,
                    tag = tag.trim().ifBlank { "Personal" },
                    accentColor = accentKey,
                    isPinned = isPinned
                )
            )
        } else {
            onBack()
        }
    }

    BackHandler { saveAndClose() }

    val accent = noteAccentColor(accentKey)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .widthIn(max = 720.dp)
            .padding(horizontal = 12.dp)
    ) {
        // Editor Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = { saveAndClose() }) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Save and go back")
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { isPinned = !isPinned }) {
                    Icon(
                        imageVector = if (isPinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                        contentDescription = if (isPinned) "Unpin" else "Pin",
                        tint = if (isPinned) colors.amber else colors.textSecondary
                    )
                }
                IconButton(onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    val combined = if (title.isNotBlank()) "$title\n\n$content" else content
                    clipboard.setPrimaryClip(ClipData.newPlainText("LevelUP Note", combined))
                    onNotify("Copied note text")
                }) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy note", tint = colors.textSecondary)
                }
                IconButton(onClick = {
                    val combined = if (title.isNotBlank()) "$title\n\n$content" else content
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, title.ifBlank { "LevelUP Note" })
                        putExtra(Intent.EXTRA_TEXT, combined)
                    }
                    context.startActivity(Intent.createChooser(intent, "Share Note"))
                }) {
                    Icon(Icons.Outlined.Share, contentDescription = "Share note", tint = colors.textSecondary)
                }
                if (onDelete != null) {
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete note", tint = colors.rose)
                    }
                }
                Button(
                    onClick = { saveAndClose() },
                    modifier = Modifier
                        .height(48.dp)
                        .padding(start = 4.dp)
                        .testTag("save_note_button")
                ) {
                    Text("Save")
                }
            }
        }

        // Scrollable freeform writing canvas
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 8.dp)
        ) {
            // Color dot picker
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 12.dp)
            ) {
                NoteAccent.entries.forEach { preset ->
                    val dotColor = noteAccentColor(preset.key)
                    val selected = accentKey == preset.key
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable { accentKey = preset.key },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(dotColor),
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    Icons.Rounded.Check,
                                    contentDescription = "Selected color",
                                    tint = if (preset == NoteAccent.SLATE) Color.White else Color(0xFF041A12),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Title input
            BasicTextField(
                value = title,
                onValueChange = { title = it },
                textStyle = MaterialTheme.typography.headlineSmall.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                ),
                cursorBrush = SolidColor(accent),
                decorationBox = { inner ->
                    Box(modifier = Modifier.fillMaxWidth()) {
                        if (title.isEmpty()) {
                            Text(
                                text = "Title",
                                style = MaterialTheme.typography.headlineSmall,
                                color = colors.textMuted
                            )
                        }
                        inner()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("note_title_input")
            )

            Spacer(Modifier.height(14.dp))

            // Body input
            BasicTextField(
                value = content,
                onValueChange = { content = it },
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = MaterialTheme.colorScheme.onSurface
                ),
                cursorBrush = SolidColor(accent),
                decorationBox = { inner ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 260.dp)
                    ) {
                        if (content.isEmpty()) {
                            Text(
                                text = "Write anything here — thoughts, plans, lists, links, study notes…",
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.textMuted
                            )
                        }
                        inner()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("note_content_input")
            )

            Spacer(Modifier.height(16.dp))

            // Tag selector
            Text("Tag", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickTags.forEach { t ->
                    FilterChip(
                        selected = tag.equals(t, ignoreCase = true),
                        onClick = { tag = t },
                        label = { Text(t) }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = tag,
                onValueChange = { if (it.length <= 18) tag = it },
                label = { Text("Custom Tag") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(24.dp))
        }

        // Handy formatting toolbar
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, colors.cardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TextButton(
                    onClick = {
                        content = if (content.isEmpty() || content.endsWith("\n")) "$content☐ " else "$content\n☐ "
                    },
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Outlined.CheckBox, contentDescription = "Insert checklist", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Checklist")
                }
                TextButton(
                    onClick = {
                        content = if (content.isEmpty() || content.endsWith("\n")) "$content• " else "$content\n• "
                    },
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Outlined.FormatListBulleted, contentDescription = "Insert bullet", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Bullet")
                }
                Spacer(Modifier.weight(1f))
                Text(
                    text = "${content.length} chars",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                    modifier = Modifier.padding(end = 8.dp)
                )
            }
        }
    }

    if (showDeleteConfirm && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete this note?") },
            text = { Text("This note will be permanently removed from your device.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.rose)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

private fun formatRelativeMillis(millis: Long): String {
    val diff = System.currentTimeMillis() - millis
    val mins = diff / 60_000L
    val hours = diff / 3_600_000L
    val days = diff / 86_400_000L
    return when {
        mins < 1 -> "Now"
        mins < 60 -> "${mins}m"
        hours < 24 -> "${hours}h"
        days < 7 -> "${days}d"
        else -> SimpleDateFormat("MMM d", Locale.US).format(Date(millis))
    }
}
