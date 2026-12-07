package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.AttachmentEntity
import com.example.data.local.entity.NoteEntity
import com.example.data.media.AttachmentStorageManager
import com.example.ui.components.*

private val NOTE_TYPES = listOf(
    "Quick notes", "Personal thoughts", "Ideas", "To-do notes",
    "Important information", "Work notes", "Study notes", "Custom"
)

@Composable
fun NotesScreen(
    notes: List<NoteEntity>,
    attachments: List<AttachmentEntity>,
    attachmentStorage: AttachmentStorageManager,
    onSaveNote: (NoteEntity, List<AttachmentEntity>) -> Unit,
    onDeleteNote: (Long) -> Unit,
    onNotify: (String) -> Unit,
    onNavigateBack: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedTab by remember { mutableStateOf("Active") } // Active, Favorites, Archived
    var selectedType by remember { mutableStateOf<String?>(null) }
    var sortNewest by remember { mutableStateOf(true) }

    var editingNote by remember { mutableStateOf<NoteEntity?>(null) }
    var showNoteDialog by remember { mutableStateOf(false) }
    var deletingNote by remember { mutableStateOf<NoteEntity?>(null) }

    val filteredNotes = remember(notes, searchQuery, selectedTab, selectedType, sortNewest) {
        notes.filter { n ->
            val tabOk = when (selectedTab) {
                "Archived" -> n.isArchived
                "Favorites" -> !n.isArchived && n.isFavorite
                else -> !n.isArchived
            }
            val typeOk = selectedType == null || n.noteType == selectedType
            val qOk = searchQuery.isBlank() ||
                n.title.contains(searchQuery, ignoreCase = true) ||
                n.content.contains(searchQuery, ignoreCase = true) ||
                n.tagsCsv.contains(searchQuery, ignoreCase = true)
            tabOk && typeOk && qOk
        }.let { list ->
            if (sortNewest) list.sortedWith(compareByDescending<NoteEntity> { it.isPinned }.thenByDescending { it.updatedAt })
            else list.sortedWith(compareByDescending<NoteEntity> { it.isPinned }.thenBy { it.updatedAt })
        }
    }

    Scaffold(
        topBar = {
            DayNoteTopBar(
                title = "Personal Notes",
                subtitle = "${notes.count { !it.isArchived }} active • ${notes.count { it.isArchived }} archived",
                onNavigateBack = onNavigateBack,
                actions = {
                    IconButton(onClick = { sortNewest = !sortNewest }) {
                        Icon(Icons.Outlined.SwapVert, contentDescription = "Toggle date sort")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editingNote = null; showNoteDialog = true },
                modifier = Modifier.testTag("add_note_fab")
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Add Note")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search notes, ideas, tags…") },
                    leadingIcon = { Icon(Icons.Outlined.Search, null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    listOf("Active", "Favorites", "Archived").forEachIndexed { idx, label ->
                        SegmentedButton(
                            selected = selectedTab == label,
                            onClick = { selectedTab = label },
                            shape = SegmentedButtonDefaults.itemShape(idx, 3)
                        ) { Text(label) }
                    }
                }
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(selected = selectedType == null, onClick = { selectedType = null }, label = { Text("All Types") })
                    NOTE_TYPES.forEach { t ->
                        FilterChip(
                            selected = selectedType == t,
                            onClick = { selectedType = if (selectedType == t) null else t },
                            label = { Text(t) }
                        )
                    }
                }
            }
            if (filteredNotes.isEmpty()) {
                item {
                    EditorialEmptyState(
                        title = "No Notes Here",
                        subtitle = "Capture quick thoughts, ideas, to-dos, or study notes offline.",
                        icon = Icons.Outlined.Description,
                        actionLabel = "Create Note",
                        onActionClick = { editingNote = null; showNoteDialog = true }
                    )
                }
            } else {
                items(filteredNotes, key = { it.id }) { note ->
                    val attCount = attachments.count { it.ownerType == "NOTE" && it.ownerId == note.id }
                    EditorialCard(
                        onClick = { editingNote = note; showNoteDialog = true },
                        modifier = Modifier.fillMaxWidth().testTag("note_card_${note.id}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${note.noteType} • ${DayNoteDates.formatTimeMillis(note.updatedAt)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Row {
                                IconButton(
                                    onClick = { onSaveNote(note.copy(isPinned = !note.isPinned), emptyList()) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        if (note.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                        contentDescription = "Pin note",
                                        tint = if (note.isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onSaveNote(note.copy(isFavorite = !note.isFavorite), emptyList()) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        if (note.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                        contentDescription = "Favorite note",
                                        tint = if (note.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onSaveNote(note.copy(isArchived = !note.isArchived), emptyList()) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        if (note.isArchived) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                                        contentDescription = "Archive note",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { deletingNote = note },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete note", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(note.title.ifBlank { "Untitled Note" }, style = MaterialTheme.typography.titleMedium)
                        if (note.content.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                note.content,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (note.tagsCsv.isNotBlank() || attCount > 0) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                buildString {
                                    if (note.tagsCsv.isNotBlank()) append("Tags: ${note.tagsCsv}")
                                    if (attCount > 0) {
                                        if (isNotEmpty()) append("  •  ")
                                        append("$attCount attachment(s)")
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (showNoteDialog) {
        var title by remember { mutableStateOf(editingNote?.title ?: "") }
        var content by remember { mutableStateOf(editingNote?.content ?: "") }
        var noteType by remember { mutableStateOf(editingNote?.noteType ?: NOTE_TYPES.first()) }
        var tags by remember { mutableStateOf(editingNote?.tagsCsv ?: "") }
        var isPinned by remember { mutableStateOf(editingNote?.isPinned ?: false) }
        val picked = remember { mutableStateListOf<AttachmentEntity>() }

        val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) {
                attachmentStorage.copyPickedMediaToPrivateStorage(uri, "PHOTO")?.let {
                    picked.add(it)
                    onNotify("Image attached to note")
                }
            }
        }

        AlertDialog(
            onDismissRequest = { showNoteDialog = false },
            title = { Text(if (editingNote == null) "New Note" else "Edit Note") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("note_title_input"))
                    OutlinedTextField(value = content, onValueChange = { content = it }, label = { Text("Note Content") }, minLines = 4, modifier = Modifier.fillMaxWidth().testTag("note_content_input"))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        NOTE_TYPES.forEach { t ->
                            FilterChip(selected = noteType == t, onClick = { noteType = t }, label = { Text(t) })
                        }
                    }
                    OutlinedTextField(value = tags, onValueChange = { tags = it }, label = { Text("Tags (comma separated)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedButton(
                        onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.AttachFile, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (picked.isEmpty()) "Attach Photo" else "${picked.size} photo(s) attached")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = isPinned, onCheckedChange = { isPinned = it })
                        Text("Pin note to top", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = title.isNotBlank() || content.isNotBlank(),
                    onClick = {
                        val entity = (editingNote ?: NoteEntity(title = "", content = "")).copy(
                            title = title.trim().ifBlank { "Quick Note" },
                            content = content.trim(),
                            noteType = noteType,
                            tagsCsv = tags.trim(),
                            isPinned = isPinned
                        )
                        onSaveNote(entity, picked.toList())
                        showNoteDialog = false
                    },
                    modifier = Modifier.testTag("note_save_btn")
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showNoteDialog = false }) { Text("Cancel") } }
        )
    }

    if (deletingNote != null) {
        ConfirmActionDialog(
            title = "Delete Note?",
            message = "Delete \"${deletingNote!!.title}\" permanently?",
            onConfirm = { onDeleteNote(deletingNote!!.id) },
            onDismiss = { deletingNote = null }
        )
    }
}
