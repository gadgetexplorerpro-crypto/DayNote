package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.entity.AttachmentEntity
import com.example.data.local.entity.NoteEntity
import com.example.data.media.AttachmentStorageManager
import com.example.data.model.NoteColorLabel
import com.example.data.model.ThemeMode
import com.example.data.model.UserPreferences
import com.example.ui.components.*
import kotlinx.coroutines.delay

private val NOTE_TYPES = listOf(
    "Quick notes", "Personal thoughts", "Ideas", "To-do notes",
    "Important information", "Work notes", "Study notes", "Custom"
)

@Composable
fun NotesScreen(
    notes: List<NoteEntity>,
    attachments: List<AttachmentEntity>,
    preferences: UserPreferences,
    trashedCount: Int,
    attachmentStorage: AttachmentStorageManager,
    onSaveNote: (NoteEntity, List<AttachmentEntity>, Boolean) -> Unit,
    onSaveNoteDraft: (String, String, String, String, String) -> Unit,
    onClearNoteDraft: () -> Unit,
    onDeleteNote: (Long) -> Unit,
    onOpenTrash: () -> Unit,
    onNotify: (String) -> Unit,
    onNavigateBack: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val isDark = when (preferences.themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    var searchQuery by remember { mutableStateOf("") }
    var selectedTab by remember { mutableStateOf("Active") } // Active, Favorites, Archived
    var selectedType by remember { mutableStateOf<String?>(null) }
    var selectedColorFilter by remember { mutableStateOf<String?>(null) }
    var pinnedOnly by remember { mutableStateOf(false) }
    var sortNewest by remember { mutableStateOf(true) }

    var editingNote by remember { mutableStateOf<NoteEntity?>(null) }
    var showNoteDialog by remember { mutableStateOf(false) }
    var deletingNote by remember { mutableStateOf<NoteEntity?>(null) }

    val filteredNotes = remember(notes, searchQuery, selectedTab, selectedType, selectedColorFilter, pinnedOnly, sortNewest) {
        notes.filter { n ->
            val tabOk = when (selectedTab) {
                "Archived" -> n.isArchived
                "Favorites" -> !n.isArchived && n.isFavorite
                else -> !n.isArchived
            }
            val typeOk = selectedType == null || n.noteType == selectedType
            val colorOk = selectedColorFilter == null || n.colorLabel == selectedColorFilter
            val pinOk = !pinnedOnly || n.isPinned
            val qOk = searchQuery.isBlank() ||
                n.title.contains(searchQuery, ignoreCase = true) ||
                n.content.contains(searchQuery, ignoreCase = true) ||
                n.tagsCsv.contains(searchQuery, ignoreCase = true)
            tabOk && typeOk && colorOk && pinOk && qOk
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
                    IconButton(onClick = onOpenTrash, modifier = Modifier.testTag("notes_trash_btn")) {
                        if (trashedCount > 0) {
                            BadgedBox(badge = { Badge { Text("$trashedCount") } }) {
                                Icon(Icons.Outlined.DeleteSweep, contentDescription = "Open Trash")
                            }
                        } else {
                            Icon(Icons.Outlined.DeleteSweep, contentDescription = "Open Trash")
                        }
                    }
                    IconButton(onClick = { sortNewest = !sortNewest }) {
                        Icon(Icons.Outlined.SwapVert, contentDescription = "Toggle date sort")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    editingNote = null
                    showNoteDialog = true
                },
                shape = RoundedCornerShape(18.dp),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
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
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (preferences.noteDraftContent.isNotBlank() || preferences.noteDraftTitle.isNotBlank()) {
                item {
                    EditorialCard(
                        onClick = { editingNote = null; showNoteDialog = true },
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth().testTag("note_draft_banner")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Unsaved Note Draft", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                Text(
                                    preferences.noteDraftTitle.ifBlank { preferences.noteDraftContent.take(50) },
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1
                                )
                            }
                            TextButton(onClick = { editingNote = null; showNoteDialog = true }) {
                                Text("Resume")
                            }
                        }
                    }
                }
            }

            item {
                SleekSearchBarField(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "Search notes, checklists, tags…"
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
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = pinnedOnly,
                        onClick = { pinnedOnly = !pinnedOnly },
                        shape = RoundedCornerShape(14.dp),
                        label = { Text("Pinned") },
                        leadingIcon = { Icon(Icons.Outlined.PushPin, null, modifier = Modifier.size(16.dp)) }
                    )
                    FilterChip(
                        selected = selectedType == null,
                        onClick = { selectedType = null },
                        shape = RoundedCornerShape(14.dp),
                        label = { Text("All Types") }
                    )
                    NOTE_TYPES.forEach { t ->
                        FilterChip(
                            selected = selectedType == t,
                            onClick = { selectedType = if (selectedType == t) null else t },
                            shape = RoundedCornerShape(14.dp),
                            label = { Text(t) }
                        )
                    }
                }
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = selectedColorFilter == null,
                        onClick = { selectedColorFilter = null },
                        shape = RoundedCornerShape(14.dp),
                        label = { Text("All Colors") }
                    )
                    NoteColorLabel.entries.filter { it != NoteColorLabel.DEFAULT }.forEach { colorOpt ->
                        FilterChip(
                            selected = selectedColorFilter == colorOpt.key,
                            onClick = {
                                selectedColorFilter = if (selectedColorFilter == colorOpt.key) null else colorOpt.key
                            },
                            shape = RoundedCornerShape(14.dp),
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .background(Color(colorOpt.swatchHex), CircleShape)
                                )
                            },
                            label = { Text(colorOpt.label) }
                        )
                    }
                }
            }

            if (filteredNotes.isEmpty()) {
                item {
                    EditorialEmptyState(
                        title = "No Notes Here",
                        subtitle = "Capture quick thoughts, color-coded lists, or checklists offline.",
                        icon = Icons.Outlined.Description,
                        actionLabel = "Create Note",
                        onActionClick = { editingNote = null; showNoteDialog = true }
                    )
                }
            } else {
                itemsIndexed(filteredNotes, key = { _, it -> it.id }) { idx, note ->
                    val attCount = attachments.count { it.ownerType == "NOTE" && it.ownerId == note.id }
                    val (cardBg, cardBorder) = resolveNoteCardColors(
                        note.colorLabel,
                        isDark,
                        MaterialTheme.colorScheme.surfaceContainerLowest
                    )
                    val swatch = NoteColorLabel.fromKey(note.colorLabel).swatchHex
                    StaggeredEntrance(
                        index = idx,
                        modifier = Modifier.animateItem()
                    ) {
                        EditorialCard(
                            onClick = { editingNote = note; showNoteDialog = true },
                            containerColor = cardBg,
                            borderColor = cardBorder,
                            modifier = Modifier.fillMaxWidth().testTag("note_card_${note.id}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (note.colorLabel.isNotBlank()) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(Color(swatch))
                                        )
                                    }
                                    if (note.isPinned) {
                                        Icon(
                                            Icons.Filled.PushPin,
                                            contentDescription = "Pinned",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    Text(
                                        "${note.noteType} • ${DayNoteDates.formatTimeMillis(note.updatedAt)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Row {
                                    IconButton(
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSaveNote(note.copy(isPinned = !note.isPinned), emptyList(), false)
                                        }
                                    ) {
                                        Icon(
                                            if (note.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                            contentDescription = "Pin note",
                                            tint = if (note.isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSaveNote(note.copy(isFavorite = !note.isFavorite), emptyList(), false)
                                        }
                                    ) {
                                        Icon(
                                            if (note.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                            contentDescription = "Favorite note",
                                            tint = if (note.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onSaveNote(note.copy(isArchived = !note.isArchived), emptyList(), false) }
                                    ) {
                                        Icon(
                                            if (note.isArchived) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                                            contentDescription = "Archive note",
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    IconButton(onClick = { deletingNote = note }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Move note to Trash", modifier = Modifier.size(19.dp))
                                    }
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(note.title.ifBlank { "Untitled Note" }, style = MaterialTheme.typography.titleMedium)
                            if (note.content.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                InteractiveRichNoteContent(
                                    raw = note.content,
                                    onToggleChecklist = { lineIdx ->
                                        val updatedContent = toggleChecklistLine(note.content, lineIdx)
                                        onSaveNote(note.copy(content = updatedContent), emptyList(), true)
                                    },
                                    maxLines = 6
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
    }

    if (showNoteDialog) {
        val isNewNote = editingNote == null
        var title by remember { mutableStateOf(editingNote?.title ?: preferences.noteDraftTitle) }
        var content by remember { mutableStateOf(editingNote?.content ?: preferences.noteDraftContent) }
        var noteType by remember {
            mutableStateOf(editingNote?.noteType ?: preferences.noteDraftType.ifBlank { NOTE_TYPES.first() })
        }
        var tags by remember { mutableStateOf(editingNote?.tagsCsv ?: preferences.noteDraftTags) }
        var colorLabel by remember { mutableStateOf(editingNote?.colorLabel ?: preferences.noteDraftColor) }
        var isPinned by remember { mutableStateOf(editingNote?.isPinned ?: false) }
        var showPreview by remember { mutableStateOf(false) }
        var autosaveNoteStatus by remember { mutableStateOf("") }
        val picked = remember { mutableStateListOf<AttachmentEntity>() }

        LaunchedEffect(title, content, noteType, tags, colorLabel, isPinned) {
            if (title.isBlank() && content.isBlank()) return@LaunchedEffect
            delay(800)
            if (isNewNote) {
                onSaveNoteDraft(title, content, noteType, tags, colorLabel)
                autosaveNoteStatus = "Draft autosaved"
            } else {
                val base = editingNote!!
                onSaveNote(
                    base.copy(
                        title = title.trim().ifBlank { "Quick Note" },
                        content = content,
                        noteType = noteType,
                        tagsCsv = tags.trim(),
                        colorLabel = colorLabel,
                        isPinned = isPinned
                    ),
                    emptyList(),
                    true
                )
                autosaveNoteStatus = "Autosaved"
            }
        }

        val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) {
                attachmentStorage.copyPickedMediaToPrivateStorage(uri, "PHOTO")?.let {
                    picked.add(it)
                    onNotify("Image attached to note")
                }
            }
        }

        fun appendFormat(snippet: String) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            content = if (content.isBlank() || content.endsWith("\n")) "$content$snippet" else "$content\n$snippet"
        }

        Dialog(
            onDismissRequest = { showNoteDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 20.dp)
                    .imePadding(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                tonalElevation = 2.dp,
                shadowElevation = 12.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Composer header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 18.dp, end = 8.dp, top = 12.dp, bottom = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = if (isNewNote) "New Note" else "Edit Note",
                                style = MaterialTheme.typography.titleLarge
                            )
                            if (autosaveNoteStatus.isNotBlank()) {
                                Text(
                                    autosaveNoteStatus,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    isPinned = !isPinned
                                }
                            ) {
                                Icon(
                                    if (isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                    contentDescription = "Pin note to top",
                                    tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { showNoteDialog = false }) {
                                Icon(Icons.Outlined.Close, contentDescription = "Close note editor")
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .heightIn(max = 460.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Distraction-free Title & Body Canvas
                        TextField(
                            value = title,
                            onValueChange = { title = it },
                            placeholder = { Text("Note title…", style = MaterialTheme.typography.titleLarge) },
                            textStyle = MaterialTheme.typography.titleLarge,
                            singleLine = true,
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("note_title_input")
                        )

                        if (showPreview) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(modifier = Modifier.padding(14.dp)) {
                                    InteractiveRichNoteContent(
                                        raw = content.ifBlank { "Nothing written yet." },
                                        onToggleChecklist = { idx -> content = toggleChecklistLine(content, idx) }
                                    )
                                }
                            }
                        } else {
                            TextField(
                                value = content,
                                onValueChange = { content = it },
                                placeholder = { Text("Write notes or use - [ ] for checklists…") },
                                minLines = 5,
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.55f),
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.55f),
                                    focusedIndicatorColor = Color.Transparent,
                                    unfocusedIndicatorColor = Color.Transparent
                                ),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth().testTag("note_content_input")
                            )
                        }

                        Text("Color Label", style = MaterialTheme.typography.labelLarge)
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            NoteColorLabel.entries.forEach { opt ->
                                val selected = colorLabel == opt.key
                                FilterChip(
                                    selected = selected,
                                    onClick = { colorLabel = opt.key },
                                    shape = RoundedCornerShape(14.dp),
                                    leadingIcon = {
                                        Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .background(Color(opt.swatchHex), CircleShape)
                                        )
                                    },
                                    label = { Text(opt.label) }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            NOTE_TYPES.forEach { t ->
                                FilterChip(
                                    selected = noteType == t,
                                    onClick = { noteType = t },
                                    shape = RoundedCornerShape(14.dp),
                                    label = { Text(t) }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = tags,
                            onValueChange = { tags = it },
                            label = { Text("Tags (comma separated)") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedButton(
                            onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Outlined.AttachFile, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (picked.isEmpty()) "Attach Photo" else "${picked.size} photo(s) attached")
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                    // Minimal formatting toolbar + floating Save pill
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { content = "$content**bold**" }) {
                                Icon(Icons.Outlined.FormatBold, contentDescription = "Insert bold")
                            }
                            IconButton(onClick = { content = "$content*italic*" }) {
                                Icon(Icons.Outlined.FormatItalic, contentDescription = "Insert italic")
                            }
                            IconButton(onClick = { appendFormat("- ") }) {
                                Icon(Icons.AutoMirrored.Outlined.FormatListBulleted, contentDescription = "Insert bullet")
                            }
                            IconButton(onClick = { appendFormat("- [ ] ") }) {
                                Icon(Icons.Outlined.CheckBox, contentDescription = "Insert checklist item")
                            }
                            FilterChip(
                                selected = showPreview,
                                onClick = { showPreview = !showPreview },
                                shape = RoundedCornerShape(14.dp),
                                label = { Text(if (showPreview) "Edit" else "Preview") }
                            )
                        }
                        Button(
                            enabled = title.isNotBlank() || content.isNotBlank(),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("note_save_btn"),
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                val entity = (editingNote ?: NoteEntity(title = "", content = "")).copy(
                                    title = title.trim().ifBlank { "Quick Note" },
                                    content = content.trim(),
                                    noteType = noteType,
                                    tagsCsv = tags.trim(),
                                    colorLabel = colorLabel,
                                    isPinned = isPinned
                                )
                                onSaveNote(entity, picked.toList(), false)
                                if (isNewNote) onClearNoteDraft()
                                showNoteDialog = false
                            }
                        ) {
                            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Save")
                        }
                    }
                }
            }
        }
    }

    if (deletingNote != null) {
        ConfirmActionDialog(
            title = "Move Note to Trash?",
            message = "Move \"${deletingNote!!.title}\" to Trash? You can restore it anytime from Trash.",
            confirmLabel = "Move to Trash",
            onConfirm = { onDeleteNote(deletingNote!!.id) },
            onDismiss = { deletingNote = null }
        )
    }
}
