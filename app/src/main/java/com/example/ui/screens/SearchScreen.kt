package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.*
import com.example.data.model.MoodOption
import com.example.data.model.UserPreferences
import com.example.ui.components.*

@Composable
fun SearchScreen(
    entries: List<JournalEntryEntity>,
    memories: List<MemoryEntity>,
    notes: List<NoteEntity>,
    quotes: List<QuoteEntity>,
    tags: List<JournalTagEntity>,
    categories: List<JournalCategoryEntity>,
    preferences: UserPreferences,
    onOpenEntry: (Long) -> Unit,
    onOpenMemories: () -> Unit,
    onOpenNotes: () -> Unit,
    onAddCategory: (String, Boolean) -> Unit,
    onDeleteCategory: (Long) -> Unit,
    onAddTag: (String) -> Unit,
    onDeleteTag: (Long) -> Unit,
    onNavigateBack: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var contentType by remember { mutableStateOf("All") } // All, Journal, Memories, Notes, Quotes
    var selectedMood by remember { mutableStateOf<String?>(null) }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var selectedTag by remember { mutableStateOf<String?>(null) }
    var favoritesOnly by remember { mutableStateOf(false) }
    var sortBy by remember { mutableStateOf("Newest") }
    var showManageOrgDialog by remember { mutableStateOf(false) }

    val matchingEntries = remember(entries, query, contentType, selectedMood, selectedCategory, selectedTag, favoritesOnly, sortBy) {
        if (contentType != "All" && contentType != "Journal") emptyList()
        else entries.filter { e ->
            val qOk = query.isBlank() ||
                e.title.contains(query, ignoreCase = true) ||
                e.content.contains(query, ignoreCase = true) ||
                e.tagsCsv.contains(query, ignoreCase = true) ||
                e.category.contains(query, ignoreCase = true)
            val mOk = selectedMood == null || e.moodKey == selectedMood
            val cOk = selectedCategory == null || e.category.equals(selectedCategory, ignoreCase = true)
            val tOk = selectedTag == null || e.tagsCsv.contains(selectedTag!!, ignoreCase = true)
            val fOk = !favoritesOnly || e.isFavorite
            qOk && mOk && cOk && tOk && fOk
        }.let { list ->
            when (sortBy) {
                "Oldest" -> list.sortedBy { it.dateEpochDay }
                "Title" -> list.sortedBy { it.title.lowercase() }
                "Favorites" -> list.sortedWith(compareByDescending<JournalEntryEntity> { it.isFavorite }.thenByDescending { it.dateEpochDay })
                else -> list.sortedByDescending { it.dateEpochDay }
            }
        }
    }

    val matchingMemories = remember(memories, query, contentType, selectedTag, favoritesOnly) {
        if (contentType != "All" && contentType != "Memories") emptyList()
        else memories.filter { m ->
            val qOk = query.isBlank() || m.title.contains(query, ignoreCase = true) || m.description.contains(query, ignoreCase = true) || m.tagsCsv.contains(query, ignoreCase = true)
            val tOk = selectedTag == null || m.tagsCsv.contains(selectedTag!!, ignoreCase = true)
            val fOk = !favoritesOnly || m.isFavorite
            qOk && tOk && fOk
        }
    }

    val matchingNotes = remember(notes, query, contentType, selectedTag, favoritesOnly) {
        if (contentType != "All" && contentType != "Notes") emptyList()
        else notes.filter { n ->
            val qOk = query.isBlank() || n.title.contains(query, ignoreCase = true) || n.content.contains(query, ignoreCase = true) || n.tagsCsv.contains(query, ignoreCase = true)
            val tOk = selectedTag == null || n.tagsCsv.contains(selectedTag!!, ignoreCase = true)
            val fOk = !favoritesOnly || n.isFavorite
            qOk && tOk && fOk
        }
    }

    val matchingQuotes = remember(quotes, query, contentType, favoritesOnly) {
        if (contentType != "All" && contentType != "Quotes") emptyList()
        else quotes.filter { q ->
            val qOk = query.isBlank() || q.text.contains(query, ignoreCase = true) || q.author.contains(query, ignoreCase = true)
            val fOk = !favoritesOnly || q.isFavorite
            qOk && fOk
        }
    }

    val totalResults = matchingEntries.size + matchingMemories.size + matchingNotes.size + matchingQuotes.size

    Scaffold(
        topBar = {
            DayNoteTopBar(
                title = "Search & Tags",
                subtitle = "$totalResults matching item(s)",
                onNavigateBack = onNavigateBack,
                actions = {
                    TextButton(onClick = { showManageOrgDialog = true }, modifier = Modifier.testTag("manage_tags_btn")) {
                        Text("Tags & Categories")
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
            contentPadding = PaddingValues(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search entries, memories, notes, quotes, tags…") },
                    leadingIcon = { Icon(Icons.Outlined.Search, null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("global_search_input")
                )
            }

            // Content Type Chips
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("All", "Journal", "Memories", "Notes", "Quotes").forEach { type ->
                        FilterChip(
                            selected = contentType == type,
                            onClick = { contentType = type },
                            label = { Text(type) }
                        )
                    }
                    FilterChip(
                        selected = favoritesOnly,
                        onClick = { favoritesOnly = !favoritesOnly },
                        label = { Text("Favorites") }
                    )
                }
            }

            // Category, Mood, Tag & Sort Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("Newest", "Oldest", "Title", "Favorites").forEach { s ->
                        FilterChip(selected = sortBy == s, onClick = { sortBy = s }, label = { Text("Sort: $s") })
                    }
                    categories.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat.name,
                            onClick = { selectedCategory = if (selectedCategory == cat.name) null else cat.name },
                            label = { Text(if (cat.isPrivateCategory) "🔒 ${cat.name}" else cat.name) }
                        )
                    }
                    tags.forEach { t ->
                        FilterChip(
                            selected = selectedTag == t.name,
                            onClick = { selectedTag = if (selectedTag == t.name) null else t.name },
                            label = { Text("#${t.name}") }
                        )
                    }
                    MoodOption.entries.take(6).forEach { m ->
                        FilterChip(
                            selected = selectedMood == m.key,
                            onClick = { selectedMood = if (selectedMood == m.key) null else m.key },
                            label = { Text("${m.symbol} ${m.label}") }
                        )
                    }
                }
            }

            if (totalResults == 0) {
                item {
                    EditorialEmptyState(
                        title = "No Matches Found",
                        subtitle = "Try a different keyword or relax one of the active filters.",
                        icon = Icons.Outlined.SearchOff
                    )
                }
            } else {
                if (matchingEntries.isNotEmpty()) {
                    item { EditorialSectionHeader(title = "Journal Entries (${matchingEntries.size})") }
                    items(matchingEntries.size) { i ->
                        val entry = matchingEntries[i]
                        CompactJournalEntryCard(
                            entry = entry,
                            hidePrivatePreview = preferences.hidePrivatePreviews,
                            onClick = { onOpenEntry(entry.id) }
                        )
                    }
                }
                if (matchingMemories.isNotEmpty()) {
                    item { EditorialSectionHeader(title = "Memories (${matchingMemories.size})") }
                    items(matchingMemories.size) { i ->
                        val m = matchingMemories[i]
                        EditorialCard(onClick = onOpenMemories, modifier = Modifier.fillMaxWidth()) {
                            Text("${DayNoteDates.formatMediumEpochDay(m.dateEpochDay)} • ${m.category}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            Text(m.title, style = MaterialTheme.typography.titleMedium)
                            if (m.description.isNotBlank()) Text(m.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                        }
                    }
                }
                if (matchingNotes.isNotEmpty()) {
                    item { EditorialSectionHeader(title = "Notes (${matchingNotes.size})") }
                    items(matchingNotes.size) { i ->
                        val n = matchingNotes[i]
                        EditorialCard(onClick = onOpenNotes, modifier = Modifier.fillMaxWidth()) {
                            Text(n.noteType, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            Text(n.title, style = MaterialTheme.typography.titleMedium)
                            if (n.content.isNotBlank()) Text(n.content, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                        }
                    }
                }
                if (matchingQuotes.isNotEmpty()) {
                    item { EditorialSectionHeader(title = "Quotes (${matchingQuotes.size})") }
                    items(matchingQuotes.take(8).size) { i ->
                        val q = matchingQuotes[i]
                        EditorialCard(modifier = Modifier.fillMaxWidth()) {
                            Text("\"${q.text}\"", style = MaterialTheme.typography.bodyMedium)
                            Text("— ${q.author}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }

    if (showManageOrgDialog) {
        var newCatName by remember { mutableStateOf("") }
        var isPrivateCat by remember { mutableStateOf(false) }
        var newTagName by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showManageOrgDialog = false },
            title = { Text("Custom Categories & Tags") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newCatName,
                        onValueChange = { newCatName = it },
                        label = { Text("New Category") },
                        singleLine = true,
                        trailingIcon = {
                            TextButton(enabled = newCatName.isNotBlank(), onClick = {
                                onAddCategory(newCatName, isPrivateCat)
                                newCatName = ""
                            }) { Text("Add") }
                        }
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = isPrivateCat, onCheckedChange = { isPrivateCat = it })
                        Text("Private journal category", style = MaterialTheme.typography.bodySmall)
                    }
                    OutlinedTextField(
                        value = newTagName,
                        onValueChange = { newTagName = it },
                        label = { Text("New Tag") },
                        singleLine = true,
                        trailingIcon = {
                            TextButton(enabled = newTagName.isNotBlank(), onClick = {
                                onAddTag(newTagName)
                                newTagName = ""
                            }) { Text("Add") }
                        }
                    )
                    Text("Saved Categories: ${categories.joinToString(", ") { it.name }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (tags.isNotEmpty()) {
                        Text("Saved Tags: ${tags.joinToString(", ") { "#${it.name}" }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showManageOrgDialog = false }) { Text("Done") }
            }
        )
    }
}
