package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.*
import com.example.data.model.MoodOption
import com.example.data.model.UserPreferences
import com.example.ui.components.*
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    entries: List<JournalEntryEntity>,
    moods: List<MoodRecordEntity>,
    memories: List<MemoryEntity>,
    reminders: List<ReminderEntity>,
    habits: List<HabitEntity>,
    habitCompletions: List<HabitCompletionEntity>,
    preferences: UserPreferences,
    onCreateEntryForDate: (Long) -> Unit,
    onOpenEntry: (Long) -> Unit,
    onOpenMemories: () -> Unit,
    notes: List<NoteEntity> = emptyList(),
    onOpenNotes: () -> Unit = {}
) {
    var viewMode by remember { mutableStateOf("Monthly") } // Monthly, Weekly, Daily
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    var visibleMonth by remember { mutableStateOf(YearMonth.from(selectedDate)) }
    var contentFilter by remember { mutableStateOf("All") } // All, Journal, Notes, Memories, Moods, Habits
    var showJumpDatePicker by remember { mutableStateOf(false) }

    val selectedEpoch = selectedDate.toEpochDay()
    val zoneId = remember { java.time.ZoneId.systemDefault() }
    val entriesByDay = remember(entries) { entries.groupBy { it.dateEpochDay } }
    val notesByDay = remember(notes) {
        notes.filter { !it.isArchived }.groupBy { n ->
            java.time.Instant.ofEpochMilli(n.updatedAt).atZone(zoneId).toLocalDate().toEpochDay()
        }
    }
    val moodsByDay = remember(moods) { moods.groupBy { it.dateEpochDay } }
    val memoriesByDay = remember(memories) { memories.groupBy { it.dateEpochDay } }
    val completionsByDay = remember(habitCompletions) { habitCompletions.groupBy { it.dateEpochDay } }

    val dayEntries = entriesByDay[selectedEpoch].orEmpty()
    val dayNotes = notesByDay[selectedEpoch].orEmpty()
    val dayMoods = moodsByDay[selectedEpoch].orEmpty()
    val dayMemories = memoriesByDay[selectedEpoch].orEmpty()
    val dayCompletions = completionsByDay[selectedEpoch].orEmpty()
    val dayReminders = remember(reminders, selectedEpoch) {
        reminders.filter { it.isEnabled && (it.recurrence == "DAILY" || it.triggerDateEpochDay == selectedEpoch) }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Calendar", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        DayNoteDates.formatMonthYear(visibleMonth.atDay(1)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = { showJumpDatePicker = true }, modifier = Modifier.testTag("calendar_jump_date")) {
                        Icon(Icons.Outlined.Event, contentDescription = "Search or jump to date")
                    }
                    TextButton(onClick = {
                        selectedDate = LocalDate.now()
                        visibleMonth = YearMonth.now()
                    }) {
                        Text("Today")
                    }
                }
            }
        }

        // View Mode Switcher (Monthly / Weekly / Daily)
        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                listOf("Monthly", "Weekly", "Daily").forEachIndexed { idx, mode ->
                    SegmentedButton(
                        selected = viewMode == mode,
                        onClick = { viewMode = mode },
                        shape = SegmentedButtonDefaults.itemShape(idx, 3)
                    ) {
                        Text(mode)
                    }
                }
            }
        }

        // Calendar Grid (Monthly or Weekly)
        if (viewMode != "Daily") {
            item {
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                if (viewMode == "Monthly") {
                                    visibleMonth = visibleMonth.minusMonths(1)
                                } else {
                                    selectedDate = selectedDate.minusWeeks(1)
                                    visibleMonth = YearMonth.from(selectedDate)
                                }
                            },
                            modifier = Modifier.testTag("calendar_prev_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = "Previous")
                        }
                        Text(
                            text = if (viewMode == "Monthly") {
                                DayNoteDates.formatMonthYear(visibleMonth.atDay(1))
                            } else {
                                "Week of ${DayNoteDates.formatShortEpochDay(selectedDate.with(DayOfWeek.MONDAY).toEpochDay())}"
                            },
                            style = MaterialTheme.typography.titleMedium
                        )
                        IconButton(
                            onClick = {
                                if (viewMode == "Monthly") {
                                    visibleMonth = visibleMonth.plusMonths(1)
                                } else {
                                    selectedDate = selectedDate.plusWeeks(1)
                                    visibleMonth = YearMonth.from(selectedDate)
                                }
                            },
                            modifier = Modifier.testTag("calendar_next_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = "Next")
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    // Weekday headers
                    Row(modifier = Modifier.fillMaxWidth()) {
                        listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").forEach { d ->
                            Text(
                                text = d,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    val cells: List<LocalDate?> = if (viewMode == "Monthly") {
                        val first = visibleMonth.atDay(1)
                        val offset = first.dayOfWeek.value - 1
                        val daysInMonth = visibleMonth.lengthOfMonth()
                        buildList {
                            repeat(offset) { add(null) }
                            for (day in 1..daysInMonth) add(visibleMonth.atDay(day))
                            while (size % 7 != 0) add(null)
                        }
                    } else {
                        val monday = selectedDate.with(DayOfWeek.MONDAY)
                        (0..6).map { monday.plusDays(it.toLong()) }
                    }

                    cells.chunked(7).forEach { week ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            week.forEach { date ->
                                if (date == null) {
                                    Spacer(Modifier.weight(1f).height(46.dp))
                                } else {
                                    val ep = date.toEpochDay()
                                    val isSelected = date == selectedDate
                                    val isToday = date == LocalDate.now()
                                    val hasEntry = entriesByDay[ep]?.isNotEmpty() == true
                                    val hasNote = notesByDay[ep]?.isNotEmpty() == true
                                    val moodForDay = moodsByDay[ep]?.firstOrNull()?.moodKey
                                        ?: entriesByDay[ep]?.firstOrNull { it.moodKey.isNotBlank() }?.moodKey
                                    val hasMemory = memoriesByDay[ep]?.isNotEmpty() == true
                                    val hasHabit = completionsByDay[ep]?.isNotEmpty() == true

                                    val moodDotColor = moodForDay?.let { MoodOption.fromKey(it)?.colorHex }?.let { Color(it) }

                                    val tileBg by animateColorAsState(
                                        targetValue = when {
                                            isSelected -> MaterialTheme.colorScheme.primary
                                            isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                            else -> Color.Transparent
                                        },
                                        animationSpec = tween(200),
                                        label = "calendar_tile_bg"
                                    )

                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(tileBg)
                                            .then(
                                                if (isToday && !isSelected) {
                                                    Modifier.border(1.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(14.dp))
                                                } else Modifier
                                            )
                                            .clickable { selectedDate = date },
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = "${date.dayOfMonth}",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                            if (hasEntry || hasNote) {
                                                Box(
                                                    Modifier
                                                        .size(5.dp)
                                                        .clip(CircleShape)
                                                        .background(if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary)
                                                )
                                            }
                                            if (moodDotColor != null) {
                                                Box(
                                                    Modifier
                                                        .size(5.dp)
                                                        .clip(CircleShape)
                                                        .background(if (isSelected) MaterialTheme.colorScheme.onPrimary else moodDotColor)
                                                )
                                            }
                                            if (hasMemory || hasHabit) {
                                                Box(
                                                    Modifier
                                                        .size(5.dp)
                                                        .clip(CircleShape)
                                                        .background(if (isSelected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f) else MaterialTheme.colorScheme.tertiary)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Daily switcher bar
            item {
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { selectedDate = selectedDate.minusDays(1) }) {
                            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = "Previous day")
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(selectedDate.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault()), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            Text(DayNoteDates.formatMediumEpochDay(selectedEpoch), style = MaterialTheme.typography.titleLarge)
                        }
                        IconButton(onClick = { selectedDate = selectedDate.plusDays(1) }) {
                            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = "Next day")
                        }
                    }
                }
            }
        }

        // Content Filters
        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("All", "Journal", "Notes", "Memories", "Moods", "Habits").forEach { filter ->
                    FilterChip(
                        selected = contentFilter == filter,
                        onClick = { contentFilter = filter },
                        label = { Text(filter) }
                    )
                }
            }
        }

        // Selected Date Summary Header + Quick Create Entry for Date
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(DayNoteDates.formatFullDate(selectedDate), style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${dayEntries.size} entries • ${dayNotes.size} notes • ${dayMemories.size} memories • ${dayCompletions.size} habits",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FilledTonalButton(
                    onClick = { onCreateEntryForDate(selectedEpoch) },
                    modifier = Modifier.testTag("calendar_write_for_date_btn")
                ) {
                    Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Write")
                }
            }
        }

        // Journal entries for selected date
        if (contentFilter == "All" || contentFilter == "Journal") {
            if (dayEntries.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        dayEntries.forEach { entry ->
                            CompactJournalEntryCard(
                                entry = entry,
                                hidePrivatePreview = preferences.hidePrivatePreviews,
                                onClick = { onOpenEntry(entry.id) }
                            )
                        }
                    }
                }
            }
        }

        // Moods for selected date
        if ((contentFilter == "All" || contentFilter == "Moods") && dayMoods.isNotEmpty()) {
            item {
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Mood Check-ins", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(8.dp))
                    dayMoods.forEach { mood ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MoodBadge(mood.moodKey, mood.customLabel)
                            Text(
                                mood.note.ifBlank { DayNoteDates.formatTimeMillis(mood.timestamp) },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Memories for selected date
        if ((contentFilter == "All" || contentFilter == "Memories") && dayMemories.isNotEmpty()) {
            item {
                EditorialCard(onClick = onOpenMemories, modifier = Modifier.fillMaxWidth()) {
                    Text("Memories on this Day", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(8.dp))
                    dayMemories.forEach { m ->
                        Text(m.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        if (m.description.isNotBlank()) {
                            Text(m.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                }
            }
        }

        // Habits completed on selected date
        if ((contentFilter == "All" || contentFilter == "Habits") && dayCompletions.isNotEmpty()) {
            item {
                val habitMap = habits.associateBy { it.id }
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Completed Habits (${dayCompletions.size})", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(6.dp))
                    dayCompletions.forEach { c ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(vertical = 2.dp)
                        ) {
                            Icon(
                                Icons.Filled.Check,
                                contentDescription = "Completed",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(habitMap[c.habitId]?.name ?: "Habit", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }

        // Reminders for selected date
        if (contentFilter == "All" && dayReminders.isNotEmpty()) {
            item {
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Scheduled Reminders", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(6.dp))
                    dayReminders.forEach { r ->
                        Text(
                            "${DayNoteDates.formatHourMinute(r.hour, r.minute)} — ${r.title}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Notes updated on selected date
        if ((contentFilter == "All" || contentFilter == "Notes") && dayNotes.isNotEmpty()) {
            item {
                EditorialCard(onClick = onOpenNotes, modifier = Modifier.fillMaxWidth()) {
                    Text("Notes Updated (${dayNotes.size})", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(8.dp))
                    dayNotes.forEach { n ->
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
                                text = n.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (n.content.isNotBlank()) {
                            Text(
                                n.content,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                }
            }
        }

        // Empty day state
        if (dayEntries.isEmpty() && dayNotes.isEmpty() && dayMoods.isEmpty() && dayMemories.isEmpty() && dayCompletions.isEmpty()) {
            item {
                EditorialEmptyState(
                    title = "Quiet Page on ${DayNoteDates.formatShortEpochDay(selectedEpoch)}",
                    subtitle = "No journal entries, notes, moods, or memories recorded for this date yet.",
                    icon = Icons.Outlined.EditCalendar,
                    actionLabel = "Create Entry for This Date",
                    onActionClick = { onCreateEntryForDate(selectedEpoch) }
                )
            }
        }
    }

    if (showJumpDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = selectedEpoch * 86_400_000L)
        DatePickerDialog(
            onDismissRequest = { showJumpDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { ms ->
                        selectedDate = LocalDate.ofEpochDay(ms / 86_400_000L)
                        visibleMonth = YearMonth.from(selectedDate)
                    }
                    showJumpDatePicker = false
                }) { Text("Go to Date") }
            },
            dismissButton = { TextButton(onClick = { showJumpDatePicker = false }) { Text("Cancel") } }
        ) {
            DatePicker(state = state)
        }
    }
}
