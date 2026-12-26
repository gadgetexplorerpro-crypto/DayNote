package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.*
import com.example.data.model.MoodOption
import com.example.data.model.ThemeMode
import com.example.data.model.UserPreferences
import com.example.ui.components.*
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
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
    val isDark = when (preferences.themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    var query by remember { mutableStateOf("") }
    var contentType by remember { mutableStateOf("All") } // All, Journal, Memories, Notes, Quotes
    var dateFilter by remember { mutableStateOf("Any Date") } // Any Date, Today, This Week, This Month, Custom
    var customDateEpoch by remember { mutableStateOf<Long?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var selectedMood by remember { mutableStateOf<String?>(null) }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var selectedTag by remember { mutableStateOf<String?>(null) }
    var favoritesOnly by remember { mutableStateOf(false) }
    var pinnedOnly by remember { mutableStateOf(false) }
    var sortBy by remember { mutableStateOf("Newest") }
    var showManageOrgDialog by remember { mutableStateOf(false) }

    val today = remember { LocalDate.now() }
    val todayEpoch = remember(today) { today.toEpochDay() }
    val weekStartEpoch = remember(today) { today.minusDays(6).toEpochDay() }
    val monthStartEpoch = remember(today) { today.withDayOfMonth(1).toEpochDay() }
    val zoneId = remember { ZoneId.systemDefault() }

    fun matchesDateEpoch(epochDay: Long): Boolean = when (dateFilter) {
        "Today" -> epochDay == todayEpoch
        "This Week" -> epochDay in weekStartEpoch..todayEpoch
        "This Month" -> epochDay >= monthStartEpoch
        "Custom" -> customDateEpoch == null || epochDay == customDateEpoch
        else -> true
    }

    val matchingEntries = remember(entries, query, contentType, dateFilter, customDateEpoch, selectedMood, selectedCategory, selectedTag, favoritesOnly, pinnedOnly, sortBy) {
        if ((contentType != "All" && contentType != "Journal") || pinnedOnly) emptyList()
        else entries.filter { e ->
            val qOk = query.isBlank() ||
                e.title.contains(query, ignoreCase = true) ||
                e.content.contains(query, ignoreCase = true) ||
                e.tagsCsv.contains(query, ignoreCase = true) ||
                e.category.contains(query, ignoreCase = true)
            val dOk = matchesDateEpoch(e.dateEpochDay)
            val mOk = selectedMood == null || e.moodKey == selectedMood
            val cOk = selectedCategory == null || e.category.equals(selectedCategory, ignoreCase = true)
            val tOk = selectedTag == null || e.tagsCsv.contains(selectedTag!!, ignoreCase = true)
            val fOk = !favoritesOnly || e.isFavorite
            qOk && dOk && mOk && cOk && tOk && fOk
        }.let { list ->
            when (sortBy) {
                "Oldest" -> list.sortedBy { it.dateEpochDay }
                "Title" -> list.sortedBy { it.title.lowercase() }
                "Favorites" -> list.sortedWith(compareByDescending<JournalEntryEntity> { it.isFavorite }.thenByDescending { it.dateEpochDay })
                else -> list.sortedByDescending { it.dateEpochDay }
            }
        }
    }

    val matchingMemories = remember(memories, query, contentType, dateFilter, customDateEpoch, selectedTag, favoritesOnly, pinnedOnly) {
        if ((contentType != "All" && contentType != "Memories") || pinnedOnly) emptyList()
        else memories.filter { m ->
            val qOk = query.isBlank() || m.title.contains(query, ignoreCase = true) || m.description.contains(query, ignoreCase = true) || m.tagsCsv.contains(query, ignoreCase = true)
            val dOk = matchesDateEpoch(m.dateEpochDay)
            val tOk = selectedTag == null || m.tagsCsv.contains(selectedTag!!, ignoreCase = true)
            val fOk = !favoritesOnly || m.isFavorite
            qOk && dOk && tOk && fOk
        }
    }

    val matchingNotes = remember(notes, query, contentType, dateFilter, customDateEpoch, selectedTag, favoritesOnly, pinnedOnly, sortBy) {
        if (contentType != "All" && contentType != "Notes") emptyList()
        else notes.filter { n ->
            val noteEpoch = Instant.ofEpochMilli(n.updatedAt).atZone(zoneId).toLocalDate().toEpochDay()
            val qOk = query.isBlank() || n.title.contains(query, ignoreCase = true) || n.content.contains(query, ignoreCase = true) || n.tagsCsv.contains(query, ignoreCase = true)
            val dOk = matchesDateEpoch(noteEpoch)
            val tOk = selectedTag == null || n.tagsCsv.contains(selectedTag!!, ignoreCase = true)
            val fOk = !favoritesOnly || n.isFavorite
            val pOk = !pinnedOnly || n.isPinned
            qOk && dOk && tOk && fOk && pOk
        }.let { list ->
            when (sortBy) {
                "Oldest" -> list.sortedBy { it.updatedAt }
                "Title" -> list.sortedBy { it.title.lowercase() }
                else -> list.sortedWith(compareByDescending<NoteEntity> { it.isPinned }.thenByDescending { it.updatedAt })
            }
        }
    }

    val matchingQuotes = remember(quotes, query, contentType, favoritesOnly, pinnedOnly, dateFilter) {
        if ((contentType != "All" && contentType != "Quotes") || pinnedOnly || dateFilter != "Any Date") emptyList()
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
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SleekSearchBarField(
                    query = query,
                    onQueryChange = { query = it },
                    placeholder = "Search entries, memories, notes, quotes, tags…",
                    modifier = Modifier.testTag("global_search_input")
                )
            }

            // Content Type, Favorites & Pinned Chips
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
                        selected = pinnedOnly,
                        onClick = { pinnedOnly = !pinnedOnly },
                        label = { Text("Pinned") },
                        leadingIcon = { Icon(Icons.Outlined.PushPin, null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("search_pinned_chip")
                    )
                    FilterChip(
                        selected = favoritesOnly,
                        onClick = { favoritesOnly = !favoritesOnly },
                        label = { Text("Favorites") }
                    )
                }
            }

            // Date Range Filter Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("Any Date", "Today", "This Week", "This Month").forEach { dLabel ->
                        FilterChip(
                            selected = dateFilter == dLabel,
                            onClick = {
                                dateFilter = dLabel
                                if (dLabel != "Custom") customDateEpoch = null
                            },
                            label = { Text(dLabel) }
                        )
                    }
                    FilterChip(
                        selected = dateFilter == "Custom" && customDateEpoch != null,
                        onClick = { showDatePicker = true },
                        leadingIcon = { Icon(Icons.Outlined.Event, null, modifier = Modifier.size(16.dp)) },
                        label = {
                            Text(
                                if (dateFilter == "Custom" && customDateEpoch != null) {
                                    DayNoteDates.formatShortEpochDay(customDateEpoch!!)
                                } else {
                                    "Pick Date"
                                }
                            )
                        },
                        modifier = Modifier.testTag("search_pick_date_chip")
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
                            leadingIcon = if (cat.isPrivateCategory) {
                                { Icon(Icons.Outlined.Lock, contentDescription = "Private category", modifier = Modifier.size(16.dp)) }
                            } else null,
                            shape = RoundedCornerShape(14.dp),
                            label = { Text(cat.name) }
                        )
                    }
                    tags.forEach { t ->
                        FilterChip(
                            selected = selectedTag == t.name,
                            onClick = { selectedTag = if (selectedTag == t.name) null else t.name },
                            shape = RoundedCornerShape(14.dp),
                            label = { Text("#${t.name}") }
                        )
                    }
                    MoodOption.entries.take(6).forEach { m ->
                        FilterChip(
                            selected = selectedMood == m.key,
                            onClick = { selectedMood = if (selectedMood == m.key) null else m.key },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(Color(m.colorHex))
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            label = { Text(m.label) }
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
                    items(matchingEntries, key = { "entry_${it.id}" }) { entry ->
                        Box(modifier = Modifier.animateItem()) {
                            CompactJournalEntryCard(
                                entry = entry,
                                hidePrivatePreview = preferences.hidePrivatePreviews,
                                onClick = { onOpenEntry(entry.id) }
                            )
                        }
                    }
                }
                if (matchingMemories.isNotEmpty()) {
                    item { EditorialSectionHeader(title = "Memories (${matchingMemories.size})") }
                    items(matchingMemories, key = { "memory_${it.id}" }) { m ->
                        EditorialCard(onClick = onOpenMemories, modifier = Modifier.fillMaxWidth().animateItem()) {
                            Text("${DayNoteDates.formatMediumEpochDay(m.dateEpochDay)} • ${m.category}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            Text(m.title, style = MaterialTheme.typography.titleMedium)
                            if (m.description.isNotBlank()) Text(m.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                        }
                    }
                }
                if (matchingNotes.isNotEmpty()) {
                    item { EditorialSectionHeader(title = "Notes (${matchingNotes.size})") }
                    items(matchingNotes, key = { "note_${it.id}" }) { n ->
                        val (bgColor, borderColor) = resolveNoteCardColors(
                            n.colorLabel,
                            isDark,
                            MaterialTheme.colorScheme.surfaceContainerLowest
                        )
                        EditorialCard(
                            onClick = onOpenNotes,
                            containerColor = bgColor,
                            borderColor = borderColor,
                            modifier = Modifier.fillMaxWidth().animateItem()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (n.isPinned) {
                                    Icon(
                                        Icons.Filled.PushPin,
                                        contentDescription = "Pinned",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Text(
                                    "${n.noteType} • ${DayNoteDates.formatTimeMillis(n.updatedAt)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(n.title, style = MaterialTheme.typography.titleMedium)
                            if (n.content.isNotBlank()) Text(n.content, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                        }
                    }
                }
                if (matchingQuotes.isNotEmpty()) {
                    item { EditorialSectionHeader(title = "Quotes (${matchingQuotes.size})") }
                    items(matchingQuotes.take(8), key = { "quote_${it.id}" }) { q ->
                        EditorialCard(modifier = Modifier.fillMaxWidth().animateItem()) {
                            Text("\"${q.text}\"", style = MaterialTheme.typography.bodyMedium)
                            Text("— ${q.author}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = (customDateEpoch ?: todayEpoch) * 86_400_000L
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { ms ->
                        customDateEpoch = ms / 86_400_000L
                        dateFilter = "Custom"
                    }
                    showDatePicker = false
                }) { Text("Apply Date") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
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
