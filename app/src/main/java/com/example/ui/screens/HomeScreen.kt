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
    draft: JournalDraftEntity?,
    memories: List<MemoryEntity>,
    moods: List<MoodRecordEntity>,
    reminders: List<ReminderEntity>,
    prompts: List<WritingPromptEntity>,
    quotes: List<QuoteEntity>,
    onQuickWrite: (promptText: String?) -> Unit,
    onResumeDraft: () -> Unit,
    onOpenEntry: (Long) -> Unit,
    onOpenDailyDiary: () -> Unit,
    onRefreshPrompt: () -> Unit,
    onLogQuickMood: (MoodOption) -> Unit,
    onNavigateToRoute: (String) -> Unit
) {
    val todayEpoch = remember { LocalDate.now().toEpochDay() }
    val todayEntries = remember(entries, todayEpoch) { entries.filter { it.dateEpochDay == todayEpoch } }
    val latestTodayMood = remember(moods, todayEpoch) { moods.firstOrNull { it.dateEpochDay == todayEpoch } }
    val recentEntries = remember(entries) { entries.take(3) }
    val recentMemories = remember(memories) { memories.take(5) }
    val favoriteMemories = remember(memories) { memories.filter { it.isFavorite }.take(4) }
    val upcomingReminders = remember(reminders) { reminders.filter { it.isEnabled && !it.isCompleted }.take(3) }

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
                            modifier = Modifier.weight(1f).testTag("home_quick_write_btn"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Quick Write")
                        }
                        OutlinedButton(
                            onClick = onOpenDailyDiary,
                            modifier = Modifier.testTag("home_daily_diary_btn"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Daily Diary")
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
