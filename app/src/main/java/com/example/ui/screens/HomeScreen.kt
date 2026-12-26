package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.entity.*
import com.example.data.model.DayNoteStats
import com.example.data.model.MoodOption
import com.example.data.model.UserPreferences
import com.example.ui.components.*
import java.io.File
import java.time.LocalDate

@Composable
fun HomeScreen(
    preferences: UserPreferences,
    stats: DayNoteStats,
    entries: List<JournalEntryEntity>,
    notes: List<NoteEntity>,
    draft: JournalDraftEntity?,
    memories: List<MemoryEntity>,
    moods: List<MoodRecordEntity>,
    reminders: List<ReminderEntity>,
    prompts: List<WritingPromptEntity>,
    quotes: List<QuoteEntity>,
    onQuickWrite: (promptText: String?) -> Unit,
    onQuickAddNote: (title: String, content: String, colorLabel: String) -> Unit,
    onToggleNoteChecklist: (NoteEntity, Int) -> Unit,
    onResumeDraft: () -> Unit,
    onOpenEntry: (Long) -> Unit,
    onOpenDailyDiary: () -> Unit,
    onRefreshPrompt: () -> Unit,
    onLogQuickMood: (MoodOption) -> Unit,
    onNavigateToRoute: (String) -> Unit
) {
    val isDark = when (preferences.themeMode) {
        com.example.data.model.ThemeMode.LIGHT -> false
        com.example.data.model.ThemeMode.DARK -> true
        com.example.data.model.ThemeMode.SYSTEM -> androidx.compose.foundation.isSystemInDarkTheme()
    }
    val todayEpoch = remember { LocalDate.now().toEpochDay() }
    val todayEntries = remember(entries, todayEpoch) { entries.filter { it.dateEpochDay == todayEpoch } }
    val todayNotes = remember(notes, todayEpoch) {
        val zone = java.time.ZoneId.systemDefault()
        notes.filter { n ->
            !n.isArchived && (n.isPinned ||
                java.time.Instant.ofEpochMilli(n.updatedAt).atZone(zone).toLocalDate().toEpochDay() == todayEpoch)
        }.take(4)
    }
    val latestTodayMood = remember(moods, todayEpoch) { moods.firstOrNull { it.dateEpochDay == todayEpoch } }
    val recentEntries = remember(entries) { entries.take(3) }
    val recentMemories = remember(memories) { memories.take(5) }
    val favoriteMemories = remember(memories) { memories.filter { it.isFavorite }.take(4) }
    val upcomingReminders = remember(reminders) { reminders.filter { it.isEnabled && !it.isCompleted }.take(3) }

    var quickNoteText by remember { mutableStateOf("") }
    var quickNoteColor by remember { mutableStateOf("") }

    val dailyPrompt = remember(prompts, preferences.dailyPromptOffset, todayEpoch) {
        if (prompts.isEmpty()) null
        else {
            val idx = ((todayEpoch.toInt() + preferences.dailyPromptOffset) % prompts.size + prompts.size) % prompts.size
            prompts[idx]
        }
    }

    val dailyQuote = remember(quotes, todayEpoch) {
        if (quotes.isEmpty()) null else quotes[(todayEpoch % quotes.size).toInt()]
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Editorial Greeting Header + Search Icon
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = DayNoteDates.formatFullDate().uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${DayNoteDates.greetingForHour()}, ${preferences.profileName}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = { onNavigateToRoute("search") },
                        modifier = Modifier.testTag("home_search_btn")
                    ) {
                        Icon(Icons.Outlined.Search, contentDescription = "Global Search")
                    }
                    IconButton(
                        onClick = { onNavigateToRoute("reminders") },
                        modifier = Modifier.testTag("home_reminders_btn")
                    ) {
                        Icon(Icons.Outlined.Notifications, contentDescription = "Reminders")
                    }
                }
            }
        }

        // Unsaved Draft Recovery Banner
        if (draft != null && (draft.title.isNotBlank() || draft.content.isNotBlank())) {
            item {
                EditorialCard(
                    onClick = onResumeDraft,
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth().testTag("resume_draft_card")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Unsaved Draft Recovered", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            Text(
                                text = draft.title.ifBlank { draft.content.take(60) },
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        FilledTonalButton(onClick = onResumeDraft) {
                            Text("Resume")
                        }
                    }
                }
            }
        }

        // Hero Editorial Daily Writing Prompt & Quick Write Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                tonalElevation = 1.dp,
                shadowElevation = 1.dp
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(148.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_editorial_banner_1796457045883),
                            contentDescription = "DayNote morning desk",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.Transparent,
                                            MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.92f)
                                        )
                                    )
                                )
                        )
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp)
                        ) {
                            FilledTonalIconButton(
                                onClick = onRefreshPrompt,
                                modifier = Modifier.testTag("refresh_prompt_btn")
                            ) {
                                Icon(Icons.Outlined.Refresh, contentDescription = "Next writing prompt")
                            }
                        }
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = "DAILY INSPIRATION • ${(dailyPrompt?.category ?: "Reflection").uppercase()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = dailyPrompt?.text ?: "What quiet moment made today meaningful?",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { onQuickWrite(dailyPrompt?.text) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("home_quick_write_btn"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Quick Write")
                        }
                        OutlinedButton(
                            onClick = onOpenDailyDiary,
                            modifier = Modifier.heightIn(min = 48.dp).testTag("home_daily_diary_btn"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Daily Diary")
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "What happened today?",
                            "One thing I learned",
                            "Best moment today"
                        ).forEach { microPrompt ->
                            SuggestionChip(
                                onClick = { onQuickWrite(microPrompt) },
                                label = { Text(microPrompt, style = MaterialTheme.typography.labelMedium) }
                            )
                        }
                    }
                }
            }
        }

        // Writing Streak & Activity Metrics (100% Real DB Stats)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricTile(
                    label = "Streak",
                    value = "${stats.currentWritingStreak}d",
                    icon = Icons.Outlined.LocalFireDepartment,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateToRoute("statistics") }
                )
                MetricTile(
                    label = "Entries",
                    value = "${stats.totalEntries}",
                    icon = Icons.Outlined.MenuBook,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateToRoute("statistics") }
                )
                MetricTile(
                    label = "This Month",
                    value = "${stats.entriesThisMonth}",
                    icon = Icons.Outlined.CalendarMonth,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateToRoute("statistics") }
                )
            }
        }

        // Weekly Summary At a Glance
        item {
            EditorialCard(
                onClick = { onNavigateToRoute("statistics") },
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth().testTag("home_weekly_summary_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Weekly Summary", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "${stats.activeDaysThisWeek}/7 active days • ${stats.wordsThisWeek} words • ${stats.habitsCompletedThisWeek} habits",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (stats.dominantWeeklyMood.isNotBlank()) {
                        MoodBadge(stats.dominantWeeklyMood)
                    }
                }
                if (stats.last7DaysActivity.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        stats.last7DaysActivity.forEach { (epochDay, count) ->
                            val dayName = LocalDate.ofEpochDay(epochDay).dayOfWeek
                                .getDisplayName(java.time.format.TextStyle.NARROW, java.util.Locale.getDefault())
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (count > 0) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.surfaceVariant
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (count > 0) "$count" else "·",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (count > 0) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(dayName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        // Quick-Add Note on Home Screen
        item {
            EditorialCard(modifier = Modifier.fillMaxWidth().testTag("home_quick_note_card")) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Quick Note", style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = { onNavigateToRoute("notes") }) {
                        Text("All Notes (${notes.count { !it.isArchived }})")
                    }
                }
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = quickNoteText,
                    onValueChange = { quickNoteText = it },
                    placeholder = { Text("Jot down a thought, reminder, or - [ ] checklist…") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("home_quick_note_input")
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        com.example.data.model.NoteColorLabel.entries.take(5).forEach { colorOpt ->
                            val selected = quickNoteColor == colorOpt.key
                            Surface(
                                onClick = { quickNoteColor = colorOpt.key },
                                shape = CircleShape,
                                color = Color(colorOpt.swatchHex).copy(alpha = if (selected) 0.9f else 0.35f),
                                border = if (selected) androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.onSurface) else null,
                                modifier = Modifier.size(28.dp)
                            ) {}
                        }
                    }
                    FilledTonalButton(
                        enabled = quickNoteText.isNotBlank(),
                        onClick = {
                            val firstLine = quickNoteText.lineSequence().firstOrNull()?.take(42).orEmpty().ifBlank { "Quick Note" }
                            onQuickAddNote(firstLine, quickNoteText.trim(), quickNoteColor)
                            quickNoteText = ""
                            quickNoteColor = ""
                        },
                        modifier = Modifier.heightIn(min = 44.dp).testTag("home_quick_note_save_btn")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Save Note")
                    }
                }
            }
        }

        // Current Mood Check-in
        item {
            EditorialCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("How does today feel?", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = if (latestTodayMood != null) {
                                "Current mood: ${latestTodayMood.customLabel.ifBlank { MoodOption.fromKey(latestTodayMood.moodKey)?.label ?: latestTodayMood.moodKey }}"
                            } else {
                                "Tap to record a gentle mood check-in"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(onClick = { onNavigateToRoute("mood_tracker") }) {
                        Text("Mood Log")
                    }
                }
                Spacer(Modifier.height(10.dp))
                MoodPickerStrip(
                    selectedMoodKey = latestTodayMood?.moodKey ?: "",
                    onSelectMood = onLogQuickMood
                )
            }
        }

        // Quick Access Hub (Notes, Gratitude, Habits, Goals, Prompts, Stats)
        item {
            EditorialSectionHeader(title = "Life Organizer")
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickShortcutPill("Notes", Icons.Outlined.Description, "shortcut_notes") { onNavigateToRoute("notes") }
                QuickShortcutPill("Gratitude", Icons.Outlined.Spa, "shortcut_gratitude") { onNavigateToRoute("gratitude") }
                QuickShortcutPill("Habits", Icons.Outlined.CheckCircle, "shortcut_habits") { onNavigateToRoute("habits") }
                QuickShortcutPill("Goals", Icons.Outlined.Flag, "shortcut_goals") { onNavigateToRoute("goals") }
                QuickShortcutPill("Prompts", Icons.Outlined.FormatQuote, "shortcut_prompts") { onNavigateToRoute("prompts") }
                QuickShortcutPill("Stats", Icons.Outlined.BarChart, "shortcut_stats") { onNavigateToRoute("statistics") }
            }
        }

        // Today's Notes & Pinned At a Glance
        item {
            EditorialSectionHeader(
                title = "Today's & Pinned Notes",
                actionLabel = "Open Notes",
                onActionClick = { onNavigateToRoute("notes") }
            )
            Spacer(Modifier.height(6.dp))
            if (todayNotes.isEmpty()) {
                EditorialCard(
                    onClick = { onNavigateToRoute("notes") },
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "No notes pinned or updated today. Use Quick Note above or open Notes for checklists & color labels.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    todayNotes.forEach { note ->
                        val (bgColor, borderColor) = resolveNoteCardColors(
                            note.colorLabel,
                            isDark,
                            MaterialTheme.colorScheme.surfaceContainerLowest
                        )
                        EditorialCard(
                            onClick = { onNavigateToRoute("notes") },
                            containerColor = bgColor,
                            borderColor = borderColor,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (note.isPinned) {
                                    Icon(
                                        Icons.Filled.PushPin,
                                        contentDescription = "Pinned",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                                Text(
                                    text = "${note.noteType} • ${DayNoteDates.formatTimeMillis(note.updatedAt)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(note.title.ifBlank { "Untitled Note" }, style = MaterialTheme.typography.titleMedium)
                            if (note.content.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                InteractiveRichNoteContent(
                                    raw = note.content,
                                    onToggleChecklist = { lineIdx -> onToggleNoteChecklist(note, lineIdx) },
                                    maxLines = 4
                                )
                            }
                        }
                    }
                }
            }
        }

        // Today's Journal Entry Section
        item {
            EditorialSectionHeader(
                title = "Today's Pages",
                actionLabel = if (todayEntries.isEmpty()) "Write Today" else "Add Another",
                onActionClick = { onQuickWrite(null) }
            )
            Spacer(Modifier.height(6.dp))
            if (todayEntries.isEmpty()) {
                EditorialCard(
                    onClick = { onQuickWrite(null) },
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.AutoStories, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("No entry written today yet", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Capture a thought, highlight, or reflection before the day fades.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    todayEntries.forEach { entry ->
                        CompactJournalEntryCard(
                            entry = entry,
                            hidePrivatePreview = preferences.hidePrivatePreviews,
                            onClick = { onOpenEntry(entry.id) }
                        )
                    }
                }
            }
        }

        // Recent Journal Entries
        if (recentEntries.isNotEmpty()) {
            item {
                EditorialSectionHeader(
                    title = "Recent Journal Entries",
                    actionLabel = "View All",
                    onActionClick = { onNavigateToRoute("tab_journal") }
                )
                Spacer(Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    recentEntries.forEach { entry ->
                        CompactJournalEntryCard(
                            entry = entry,
                            hidePrivatePreview = preferences.hidePrivatePreviews,
                            onClick = { onOpenEntry(entry.id) }
                        )
                    }
                }
            }
        }

        // Recent & Favorite Memories Strip
        item {
            EditorialSectionHeader(
                title = if (favoriteMemories.isNotEmpty()) "Favorite & Recent Memories" else "Recent Memories",
                actionLabel = "Scrapbook",
                onActionClick = { onNavigateToRoute("tab_memories") }
            )
            Spacer(Modifier.height(6.dp))
            val showcase = (favoriteMemories + recentMemories).distinctBy { it.id }.take(5)
            if (showcase.isEmpty()) {
                EditorialCard(
                    onClick = { onNavigateToRoute("tab_memories") },
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Save milestones, travel moments, and photos in your private scrapbook.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    showcase.forEach { memory ->
                        EditorialCard(
                            onClick = { onNavigateToRoute("tab_memories") },
                            modifier = Modifier.width(196.dp)
                        ) {
                            if (memory.coverAttachmentPath.isNotBlank() && File(memory.coverAttachmentPath).exists()) {
                                AsyncImage(
                                    model = File(memory.coverAttachmentPath),
                                    contentDescription = memory.title,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(92.dp)
                                        .clip(RoundedCornerShape(10.dp)),
                                    contentScale = ContentScale.Crop
                                )
                                Spacer(Modifier.height(8.dp))
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = DayNoteDates.formatShortEpochDay(memory.dateEpochDay),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (memory.isFavorite) {
                                    Icon(Icons.Filled.Favorite, contentDescription = "Favorite", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(memory.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                memory.description.ifBlank { memory.category },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Upcoming Reminders
        item {
            EditorialSectionHeader(
                title = "Upcoming Reminders",
                actionLabel = "Manage",
                onActionClick = { onNavigateToRoute("reminders") }
            )
            Spacer(Modifier.height(6.dp))
            if (upcomingReminders.isEmpty()) {
                EditorialCard(
                    onClick = { onNavigateToRoute("reminders") },
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "No active reminders scheduled. Set a gentle evening reminder to keep your streak alive.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    upcomingReminders.forEach { reminder ->
                        EditorialCard(
                            onClick = { onNavigateToRoute("reminders") },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(reminder.title, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${reminder.category} • ${reminder.recurrence.lowercase().replaceFirstChar { it.uppercase() }}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    DayNoteDates.formatHourMinute(reminder.hour, reminder.minute),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Quiet Daily Quote Footer
        if (dailyQuote != null) {
            item {
                EditorialCard(
                    onClick = { onNavigateToRoute("prompts") },
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "\"${dailyQuote.text}\"",
                        style = MaterialTheme.typography.bodyLarge,
                        fontStyle = FontStyle.Italic
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "— ${dailyQuote.author}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    EditorialCard(
        onClick = onClick,
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.height(8.dp))
        Text(value, style = MaterialTheme.typography.headlineSmall)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun QuickShortcutPill(
    label: String,
    icon: ImageVector,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
fun CompactJournalEntryCard(
    entry: JournalEntryEntity,
    hidePrivatePreview: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: (() -> Unit)? = null
) {
    EditorialCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().testTag("journal_entry_card_${entry.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = DayNoteDates.formatMediumEpochDay(entry.dateEpochDay),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "• ${entry.category}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (entry.isPrivate) {
                    Icon(Icons.Outlined.Lock, contentDescription = "Private", modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                }
            }
            if (onToggleFavorite != null) {
                IconButton(onClick = onToggleFavorite, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = if (entry.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "Toggle favorite",
                        tint = if (entry.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            } else if (entry.isFavorite) {
                Icon(Icons.Filled.Favorite, contentDescription = "Favorite", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = entry.title.ifBlank { "Untitled Reflection" },
            style = MaterialTheme.typography.titleLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(6.dp))
        if (entry.isPrivate && hidePrivatePreview) {
            PrivateHiddenPlaceholder()
        } else {
            Text(
                text = parseRichEditorialText(entry.content.ifBlank { entry.gratitudeText.ifBlank { "No text content" } }),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (entry.moodKey.isNotBlank()) {
                    MoodBadge(entry.moodKey, entry.customMoodLabel)
                }
                if (entry.dayRating > 0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            Icons.Filled.Star,
                            contentDescription = "Rating",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "${entry.dayRating}/5",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                if (entry.weather.isNotBlank()) {
                    Text(entry.weather, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Text(
                text = "${entry.wordCount} words • ${entry.readingTimeMinutes} min",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
