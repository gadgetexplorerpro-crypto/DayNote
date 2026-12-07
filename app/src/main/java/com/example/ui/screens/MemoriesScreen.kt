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
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.entity.*
import com.example.data.media.AttachmentStorageManager
import com.example.ui.components.*
import java.io.File
import java.time.LocalDate

private val MEMORY_CATEGORIES = listOf(
    "Special moments", "Birthdays", "Anniversaries", "Travel memories",
    "Family moments", "Friend memories", "Achievements", "Milestones", "Custom"
)

@Composable
fun MemoriesScreen(
    memories: List<MemoryEntity>,
    albums: List<MemoryAlbumEntity>,
    albumItems: List<MemoryAlbumItemEntity>,
    attachments: List<AttachmentEntity>,
    attachmentStorage: AttachmentStorageManager,
    onSaveMemory: (MemoryEntity, List<Long>, List<AttachmentEntity>) -> Unit,
    onDeleteMemory: (Long) -> Unit,
    onToggleFavorite: (MemoryEntity) -> Unit,
    onCreateAlbum: (String, String) -> Unit,
    onDeleteAlbum: (Long) -> Unit,
    onShareMemoryCard: (String, String) -> Unit,
    onNotify: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedAlbumId by remember { mutableStateOf<Long?>(null) }
    var favoritesOnly by remember { mutableStateOf(false) }
    var scrapbookGridMode by remember { mutableStateOf(true) }

    var editingMemory by remember { mutableStateOf<MemoryEntity?>(null) }
    var showMemoryDialog by remember { mutableStateOf(false) }
    var showAlbumDialog by remember { mutableStateOf(false) }
    var deletingMemory by remember { mutableStateOf<MemoryEntity?>(null) }

    val filteredMemories = remember(memories, albumItems, selectedAlbumId, favoritesOnly, searchQuery) {
        val allowedIds = selectedAlbumId?.let { aid ->
            albumItems.filter { it.albumId == aid }.map { it.memoryId }.toSet()
        }
        memories.filter { m ->
            val albumOk = allowedIds == null || m.id in allowedIds
            val favOk = !favoritesOnly || m.isFavorite
            val queryOk = searchQuery.isBlank() ||
                m.title.contains(searchQuery, ignoreCase = true) ||
                m.description.contains(searchQuery, ignoreCase = true) ||
                m.tagsCsv.contains(searchQuery, ignoreCase = true) ||
                m.category.contains(searchQuery, ignoreCase = true)
            albumOk && favOk && queryOk
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Memories", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "${memories.size} saved keepsakes • ${albums.size} collections",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row {
                    IconButton(onClick = { scrapbookGridMode = !scrapbookGridMode }) {
                        Icon(
                            if (scrapbookGridMode) Icons.Outlined.ViewAgenda else Icons.Outlined.GridView,
                            contentDescription = "Toggle scrapbook layout"
                        )
                    }
                    FilledTonalButton(
                        onClick = {
                            editingMemory = null
                            showMemoryDialog = true
                        },
                        modifier = Modifier.testTag("add_memory_btn")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Memory")
                    }
                }
            }
        }

        // Memory Search Bar
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search memories, tags, milestones…") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().testTag("memories_search_input")
            )
        }

        // Collections / Albums Strip
        item {
            EditorialSectionHeader(
                title = "Collections & Albums",
                actionLabel = "+ Collection",
                onActionClick = { showAlbumDialog = true }
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedAlbumId == null && !favoritesOnly,
                    onClick = { selectedAlbumId = null; favoritesOnly = false },
                    label = { Text("All (${memories.size})") }
                )
                FilterChip(
                    selected = favoritesOnly,
                    onClick = { favoritesOnly = !favoritesOnly },
                    label = { Text("Favorites") },
                    leadingIcon = { Icon(Icons.Filled.Favorite, null, modifier = Modifier.size(14.dp)) }
                )
                albums.forEach { album ->
                    val count = albumItems.count { it.albumId == album.id }
                    FilterChip(
                        selected = selectedAlbumId == album.id,
                        onClick = { selectedAlbumId = if (selectedAlbumId == album.id) null else album.id },
                        label = { Text("${album.name} ($count)") }
                    )
                }
            }
        }

        if (filteredMemories.isEmpty()) {
            item {
                EditorialEmptyState(
                    title = if (memories.isEmpty()) "Your Scrapbook is Ready" else "No Matching Memories",
                    subtitle = if (memories.isEmpty()) {
                        "Preserve birthdays, travels, quiet family moments, and milestones with photos and notes."
                    } else {
                        "Try clearing your search or selecting another album collection."
                    },
                    illustrationRes = R.drawable.img_empty_memories_1796457047309,
                    actionLabel = "Save First Memory",
                    onActionClick = {
                        editingMemory = null
                        showMemoryDialog = true
                    }
                )
            }
        } else if (scrapbookGridMode) {
            items(filteredMemories.chunked(2)) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { memory ->
                        ScrapbookMemoryCard(
                            memory = memory,
                            mediaCount = attachments.count { it.ownerType == "MEMORY" && it.ownerId == memory.id },
                            onClick = { editingMemory = memory; showMemoryDialog = true },
                            onToggleFavorite = { onToggleFavorite(memory) },
                            onShare = {
                                onShareMemoryCard(
                                    memory.title,
                                    "DayNote Memory • ${DayNoteDates.formatMediumEpochDay(memory.dateEpochDay)}\n\n${memory.title}\n${memory.description}"
                                )
                            },
                            onDelete = { deletingMemory = memory },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        } else {
            items(filteredMemories, key = { it.id }) { memory ->
                ScrapbookMemoryCard(
                    memory = memory,
                    mediaCount = attachments.count { it.ownerType == "MEMORY" && it.ownerId == memory.id },
                    onClick = { editingMemory = memory; showMemoryDialog = true },
                    onToggleFavorite = { onToggleFavorite(memory) },
                    onShare = {
                        onShareMemoryCard(
                            memory.title,
                            "DayNote Memory • ${DayNoteDates.formatMediumEpochDay(memory.dateEpochDay)}\n\n${memory.title}\n${memory.description}"
                        )
                    },
                    onDelete = { deletingMemory = memory },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    if (showMemoryDialog) {
        MemoryEditorDialog(
            initial = editingMemory,
            albums = albums,
            initialAlbumIds = editingMemory?.let { m ->
                albumItems.filter { it.memoryId == m.id }.map { it.albumId }
            } ?: listOfNotNull(selectedAlbumId),
            attachmentStorage = attachmentStorage,
            onDismiss = { showMemoryDialog = false },
            onSave = { memory, chosenAlbums, newAtts ->
                onSaveMemory(memory, chosenAlbums, newAtts)
                showMemoryDialog = false
            },
            onNotify = onNotify
        )
    }

    if (showAlbumDialog) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAlbumDialog = false },
            title = { Text("New Memory Collection") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Collection Name") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(enabled = name.isNotBlank(), onClick = {
                    onCreateAlbum(name, desc)
                    showAlbumDialog = false
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showAlbumDialog = false }) { Text("Cancel") } }
        )
    }

    if (deletingMemory != null) {
        ConfirmActionDialog(
            title = "Delete Memory?",
            message = "Remove \"${deletingMemory!!.title}\" from your scrapbook?",
            onConfirm = { onDeleteMemory(deletingMemory!!.id) },
            onDismiss = { deletingMemory = null }
        )
    }
}

@Composable
private fun ScrapbookMemoryCard(
    memory: MemoryEntity,
    mediaCount: Int,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    EditorialCard(onClick = onClick, modifier = modifier.testTag("memory_card_${memory.id}")) {
        if (memory.coverAttachmentPath.isNotBlank() && File(memory.coverAttachmentPath).exists()) {
            AsyncImage(
                model = File(memory.coverAttachmentPath),
                contentDescription = memory.title,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp)
                    .clip(RoundedCornerShape(12.dp)),
                contentScale = ContentScale.Crop
            )
            Spacer(Modifier.height(10.dp))
        }
        Text(
            text = "${DayNoteDates.formatShortEpochDay(memory.dateEpochDay)} • ${memory.category}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(4.dp))
        Text(memory.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (memory.description.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                memory.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (mediaCount > 0) {
                Text("$mediaCount media", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Spacer(Modifier.width(4.dp))
            }
            Row {
                IconButton(onClick = onToggleFavorite, modifier = Modifier.size(32.dp)) {
                    Icon(
                        if (memory.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "Favorite memory",
                        tint = if (memory.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onShare, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Outlined.Share, contentDescription = "Share memory card", modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete memory", modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun MemoryEditorDialog(
    initial: MemoryEntity?,
    albums: List<MemoryAlbumEntity>,
    initialAlbumIds: List<Long>,
    attachmentStorage: AttachmentStorageManager,
    onDismiss: () -> Unit,
    onSave: (MemoryEntity, List<Long>, List<AttachmentEntity>) -> Unit,
    onNotify: (String) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var category by remember { mutableStateOf(initial?.category ?: MEMORY_CATEGORIES.first()) }
    var tags by remember { mutableStateOf(initial?.tagsCsv ?: "") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var isFavorite by remember { mutableStateOf(initial?.isFavorite ?: false) }
    val selectedAlbums = remember { mutableStateListOf<Long>().apply { addAll(initialAlbumIds) } }
    val pickedAttachments = remember { mutableStateListOf<AttachmentEntity>() }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            attachmentStorage.copyPickedMediaToPrivateStorage(uri, "PHOTO")?.let {
                pickedAttachments.add(it)
                onNotify("Photo added to memory")
            }
        }
    }

    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            attachmentStorage.copyPickedMediaToPrivateStorage(uri, "VIDEO")?.let {
                pickedAttachments.add(it)
                onNotify("Video added to memory")
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Save Memory" else "Edit Memory") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Memory Title") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("memory_title_input"))
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Story & Details") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MEMORY_CATEGORIES.forEach { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.Image, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Photo")
                    }
                    OutlinedButton(
                        onClick = { videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.Videocam, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Video")
                    }
                }
                if (pickedAttachments.isNotEmpty()) {
                    Text("${pickedAttachments.size} media item(s) attached", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
                if (albums.isNotEmpty()) {
                    Text("Collections", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        albums.forEach { album ->
                            val included = album.id in selectedAlbums
                            FilterChip(
                                selected = included,
                                onClick = {
                                    if (included) selectedAlbums.remove(album.id) else selectedAlbums.add(album.id)
                                },
                                label = { Text(album.name) }
                            )
                        }
                    }
                }
                OutlinedTextField(value = tags, onValueChange = { tags = it }, label = { Text("Tags (comma separated)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Additional Notes") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isFavorite, onCheckedChange = { isFavorite = it })
                    Text("Mark as favorite memory", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank(),
                onClick = {
                    val entity = (initial ?: MemoryEntity(
                        title = "",
                        description = "",
                        dateEpochDay = LocalDate.now().toEpochDay()
                    )).copy(
                        title = title.trim(),
                        description = description.trim(),
                        category = category,
                        tagsCsv = tags.trim(),
                        notes = notes.trim(),
                        isFavorite = isFavorite
                    )
                    onSave(entity, selectedAlbums.toList(), pickedAttachments.toList())
                },
                modifier = Modifier.testTag("memory_save_btn")
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
