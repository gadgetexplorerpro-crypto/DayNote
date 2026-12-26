package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.JournalEntryEntity
import com.example.data.local.entity.MemoryEntity
import com.example.data.local.entity.NoteEntity
import com.example.ui.components.*

@Composable
fun TrashScreen(
    trashedEntries: List<JournalEntryEntity>,
    trashedNotes: List<NoteEntity>,
    trashedMemories: List<MemoryEntity>,
    onRestoreEntry: (Long) -> Unit,
    onDeleteEntryForever: (Long) -> Unit,
    onRestoreNote: (Long) -> Unit,
    onDeleteNoteForever: (Long) -> Unit,
    onRestoreMemory: (Long) -> Unit,
    onDeleteMemoryForever: (Long) -> Unit,
    onEmptyTrash: () -> Unit,
    onNavigateBack: () -> Unit
) {
    var filterTab by remember { mutableStateOf("All") }
    var showEmptyConfirm by remember { mutableStateOf(false) }

    val totalCount = trashedEntries.size + trashedNotes.size + trashedMemories.size
    val showEntries = filterTab == "All" || filterTab == "Journal"
    val showNotes = filterTab == "All" || filterTab == "Notes"
    val showMemories = filterTab == "All" || filterTab == "Memories"

    Scaffold(
        topBar = {
            DayNoteTopBar(
                title = "Trash",
                subtitle = "$totalCount recoverable item(s)",
                onNavigateBack = onNavigateBack,
                actions = {
                    if (totalCount > 0) {
                        TextButton(
                            onClick = { showEmptyConfirm = true },
                            modifier = Modifier.testTag("empty_trash_btn")
                        ) {
                            Text("Empty Trash", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    listOf("All", "Journal", "Notes", "Memories").forEachIndexed { idx, label ->
                        SegmentedButton(
                            selected = filterTab == label,
                            onClick = { filterTab = label },
                            shape = SegmentedButtonDefaults.itemShape(idx, 4)
                        ) { Text(label) }
                    }
                }
            }

            if (totalCount == 0) {
                item {
                    EditorialEmptyState(
                        title = "Trash is Empty",
                        subtitle = "Deleted journal entries, notes, and memories land here first so you can restore them anytime.",
                        icon = Icons.Outlined.RestoreFromTrash
                    )
                }
            } else {
                if (showEntries && trashedEntries.isNotEmpty()) {
                    item { EditorialSectionHeader(title = "Journal Entries (${trashedEntries.size})") }
                    items(trashedEntries, key = { "entry_${it.id}" }) { entry ->
                        TrashItemCard(
                            badge = "Journal • ${DayNoteDates.formatMediumEpochDay(entry.dateEpochDay)}",
                            title = entry.title.ifBlank { "Untitled Entry" },
                            preview = entry.content,
                            onRestore = { onRestoreEntry(entry.id) },
                            onDeleteForever = { onDeleteEntryForever(entry.id) },
                            modifier = Modifier.animateItem()
                        )
                    }
                }

                if (showNotes && trashedNotes.isNotEmpty()) {
                    item { EditorialSectionHeader(title = "Personal Notes (${trashedNotes.size})") }
                    items(trashedNotes, key = { "note_${it.id}" }) { note ->
                        TrashItemCard(
                            badge = "Note • ${note.noteType}",
                            title = note.title.ifBlank { "Untitled Note" },
                            preview = note.content,
                            onRestore = { onRestoreNote(note.id) },
                            onDeleteForever = { onDeleteNoteForever(note.id) },
                            modifier = Modifier.animateItem()
                        )
                    }
                }

                if (showMemories && trashedMemories.isNotEmpty()) {
                    item { EditorialSectionHeader(title = "Memories (${trashedMemories.size})") }
                    items(trashedMemories, key = { "memory_${it.id}" }) { memory ->
                        TrashItemCard(
                            badge = "Memory • ${DayNoteDates.formatMediumEpochDay(memory.dateEpochDay)}",
                            title = memory.title.ifBlank { "Untitled Memory" },
                            preview = memory.description,
                            onRestore = { onRestoreMemory(memory.id) },
                            onDeleteForever = { onDeleteMemoryForever(memory.id) },
                            modifier = Modifier.animateItem()
                        )
                    }
                }
            }
        }
    }

    if (showEmptyConfirm) {
        ConfirmActionDialog(
            title = "Empty Trash Permanently?",
            message = "This will permanently delete all $totalCount item(s) currently in Trash and cannot be undone.",
            confirmLabel = "Empty Trash",
            onConfirm = onEmptyTrash,
            onDismiss = { showEmptyConfirm = false }
        )
    }
}

@Composable
private fun TrashItemCard(
    badge: String,
    title: String,
    preview: String,
    onRestore: () -> Unit,
    onDeleteForever: () -> Unit,
    modifier: Modifier = Modifier
) {
    EditorialCard(modifier = modifier.fillMaxWidth()) {
        Text(badge, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(4.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (preview.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                preview,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.height(10.dp))
        val haptics = LocalHapticFeedback.current
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
        ) {
            TextButton(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onDeleteForever()
                },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(Icons.Outlined.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                Spacer(Modifier.width(4.dp))
                Text("Delete Forever", color = MaterialTheme.colorScheme.error)
            }
            FilledTonalButton(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onRestore()
                },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Restore")
            }
        }
    }
}
