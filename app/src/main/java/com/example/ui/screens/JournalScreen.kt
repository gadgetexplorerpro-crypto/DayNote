package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import com.example.R
import com.example.data.local.entity.JournalCategoryEntity
import com.example.data.local.entity.JournalEntryEntity
import com.example.data.local.entity.JournalTemplateEntity
import com.example.data.model.MoodOption
import com.example.data.model.UserPreferences
import com.example.ui.components.*

@Composable
fun JournalListScreen(
    entries: List<JournalEntryEntity>,
    categories: List<JournalCategoryEntity>,
    templates: List<JournalTemplateEntity>,
    preferences: UserPreferences,
    onCreateFromTemplate: (JournalTemplateEntity?) -> Unit,
    onOpenEntry: (Long) -> Unit,
    onToggleFavorite: (JournalEntryEntity) -> Unit,
    onOpenDailyDiary: () -> Unit,
    onOpenSearch: () -> Unit,
    trashedCount: Int = 0,
    onOpenTrash: () -> Unit = {},
    onSaveCustomTemplate: (String, String, String, String, Boolean) -> Unit,
    onDeleteCustomTemplate: (Long) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    var selectedFilter by remember { mutableStateOf("All") }
    var selectedMoodFilter by remember { mutableStateOf<String?>(null) }
    var sortOption by remember { mutableStateOf("Newest") }
    var showTemplatePicker by remember { mutableStateOf(false) }
    var showCreateTemplateDialog by remember { mutableStateOf(false) }

    val filtered = remember(entries, selectedFilter, selectedMoodFilter, sortOption) {
        entries.filter { e ->
            val filterMatch = when (selectedFilter) {
                "All" -> true
                "Favorites" -> e.isFavorite
                "Private" -> e.isPrivate
                else -> e.category.equals(selectedFilter, ignoreCase = true)
            }
            val moodMatch = selectedMoodFilter == null || e.moodKey == selectedMoodFilter
            filterMatch && moodMatch
        }.let { list ->
            when (sortOption) {
                "Oldest" -> list.sortedBy { it.dateEpochDay }
                "Title" -> list.sortedBy { it.title.lowercase() }
                "Favorites" -> list.sortedWith(compareByDescending<JournalEntryEntity> { it.isFavorite }.thenByDescending { it.dateEpochDay })
                else -> list.sortedWith(compareByDescending<JournalEntryEntity> { it.dateEpochDay }.thenByDescending { it.timeMillis })
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            StaggeredEntrance(index = 0) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Journal", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            "${entries.size} total entries • Chronological timeline",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row {
                        IconButton(onClick = onOpenTrash, modifier = Modifier.testTag("journal_trash_btn")) {
                            if (trashedCount > 0) {
                                BadgedBox(badge = { Badge { Text("$trashedCount") } }) {
                                    Icon(Icons.Outlined.DeleteSweep, contentDescription = "Open Trash")
                                }
                            } else {
                                Icon(Icons.Outlined.DeleteSweep, contentDescription = "Open Trash")
                            }
                        }
                        IconButton(onClick = onOpenSearch, modifier = Modifier.testTag("journal_search_btn")) {
                            Icon(Icons.Outlined.Search, contentDescription = "Search journal")
                        }
                        IconButton(onClick = { showTemplatePicker = true }, modifier = Modifier.testTag("journal_templates_btn")) {
                            Icon(Icons.Outlined.DashboardCustomize, contentDescription = "Journal templates")
                        }
                    }
                }
            }
        }

        // Sleek Search Bar Launcher
        item {
            StaggeredEntrance(index = 1) {
                SleekSearchLauncherBar(
                    placeholder = "Search journal entries, tags, moods…",
                    onClick = onOpenSearch
                )
            }
        }

        // Daily Diary Banner + Templates Quick Launch
        item {
            StaggeredEntrance(index = 2) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    EditorialCard(
                        onClick = onOpenDailyDiary,
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                        modifier = Modifier.weight(1f).testTag("journal_daily_diary_card")
                    ) {
                        Icon(Icons.Outlined.WbSunny, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(6.dp))
                        Text("Daily Diary", style = MaterialTheme.typography.titleSmall)
                        Text("Guided sections", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    EditorialCard(
                        onClick = { showTemplatePicker = true },
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                        modifier = Modifier.weight(1f).testTag("journal_template_card")
                    ) {
                        Icon(Icons.Outlined.AutoAwesomeMosaic, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.height(6.dp))
                        Text("Templates (${templates.size})", style = MaterialTheme.typography.titleSmall)
                        Text("Blank or guided", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        // Category Filter Chips
        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val filterNames = listOf("All", "Favorites", "Private") + categories.map { it.name }.distinct()
                filterNames.forEach { chip ->
                    FilterChip(
                        selected = selectedFilter == chip,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            selectedFilter = chip
                        },
                        shape = RoundedCornerShape(14.dp),
                        label = { Text(chip) }
                    )
                }
            }
        }

        // Mood filter & Sort row (vector dots instead of emoji symbols)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedMoodFilter == null,
                        onClick = { selectedMoodFilter = null },
                        shape = RoundedCornerShape(14.dp),
                        label = { Text("Any Mood") }
                    )
                    MoodOption.entries.take(8).forEach { mood ->
                        val accent = Color(mood.colorHex)
                        FilterChip(
                            selected = selectedMoodFilter == mood.key,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedMoodFilter = if (selectedMoodFilter == mood.key) null else mood.key
                            },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(accent)
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            label = { Text(mood.label) }
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                var sortMenuOpen by remember { mutableStateOf(false) }
                Box {
                    TextButton(onClick = { sortMenuOpen = true }) {
                        Icon(Icons.Outlined.Sort, contentDescription = "Sort", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(sortOption)
                    }
                    DropdownMenu(expanded = sortMenuOpen, onDismissRequest = { sortMenuOpen = false }) {
                        listOf("Newest", "Oldest", "Title", "Favorites").forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option) },
                                onClick = { sortOption = option; sortMenuOpen = false }
                            )
                        }
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EditorialEmptyState(
                    title = if (entries.isEmpty()) "Your Journal Awaits" else "No Matching Entries",
                    subtitle = if (entries.isEmpty()) {
                        "Begin with a blank page or a guided daily diary template. Everything stays private and offline on your device."
                    } else {
                        "Try adjusting your category or mood filter to see more journal pages."
                    },
                    illustrationRes = R.drawable.img_empty_journal_1796457045369,
                    actionLabel = "Write New Entry",
                    onActionClick = { onCreateFromTemplate(null) }
                )
            }
        } else {
            itemsIndexed(filtered, key = { _, it -> it.id }) { idx, entry ->
                StaggeredEntrance(
                    index = idx,
                    modifier = Modifier.animateItem()
                ) {
                    CompactJournalEntryCard(
                        entry = entry,
                        hidePrivatePreview = preferences.hidePrivatePreviews,
                        onClick = { onOpenEntry(entry.id) },
                        onToggleFavorite = { onToggleFavorite(entry) }
                    )
                }
            }
        }
    }

    // Template Picker Modal Dialog
    if (showTemplatePicker) {
        AlertDialog(
            onDismissRequest = { showTemplatePicker = false },
            shape = MaterialTheme.shapes.extraLarge,
            title = { Text("Choose Journal Template", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    templates.forEach { tpl ->
                        Surface(
                            onClick = {
                                showTemplatePicker = false
                                onCreateFromTemplate(tpl)
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(tpl.name, style = MaterialTheme.typography.titleSmall)
                                    Text(tpl.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (!tpl.isBuiltIn) {
                                    IconButton(onClick = { onDeleteCustomTemplate(tpl.id) }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete template")
                                    }
                                }
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            showTemplatePicker = false
                            showCreateTemplateDialog = true
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Create Custom Template")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTemplatePicker = false }) { Text("Close") }
            }
        )
    }

    if (showCreateTemplateDialog) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var defaultTitle by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("# Section 1\n\n# Section 2\n") }
        var includeDaily by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showCreateTemplateDialog = false },
            shape = MaterialTheme.shapes.extraLarge,
            title = { Text("New Custom Template", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Template Name") }, singleLine = true, shape = RoundedCornerShape(14.dp))
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Short Description") }, singleLine = true, shape = RoundedCornerShape(14.dp))
                    OutlinedTextField(value = defaultTitle, onValueChange = { defaultTitle = it }, label = { Text("Default Entry Title") }, singleLine = true, shape = RoundedCornerShape(14.dp))
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Prompt / Structure") }, minLines = 3, shape = RoundedCornerShape(14.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = includeDaily, onCheckedChange = { includeDaily = it })
                        Text("Include daily diary sections", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = name.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    onClick = {
                        onSaveCustomTemplate(name, desc, defaultTitle, body, includeDaily)
                        showCreateTemplateDialog = false
                    }
                ) { Text("Save Template") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateTemplateDialog = false }) { Text("Cancel") }
            }
        )
    }
}
