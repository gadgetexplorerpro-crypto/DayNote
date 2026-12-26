package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.HabitCompletionEntity
import com.example.data.local.entity.HabitEntity
import com.example.data.repository.DayNoteRepository
import com.example.ui.components.*
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

private val SUGGESTED_HABITS = listOf(
    "Reading", "Exercise", "Drinking water", "Writing",
    "Walking", "Meditation", "Sleeping on time", "Learning"
)

@Composable
fun HabitsScreen(
    habits: List<HabitEntity>,
    completions: List<HabitCompletionEntity>,
    onSaveHabit: (HabitEntity) -> Unit,
    onDeleteHabit: (Long) -> Unit,
    onToggleCompletion: (Long, Long) -> Unit,
    onNavigateBack: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    var trackingScope by remember { mutableStateOf("Daily") } // Daily, Weekly, Monthly
    var editingHabit by remember { mutableStateOf<HabitEntity?>(null) }
    var showHabitDialog by remember { mutableStateOf(false) }
    var deletingHabit by remember { mutableStateOf<HabitEntity?>(null) }

    val today = remember { LocalDate.now() }
    val todayEpoch = today.toEpochDay()
    val last7Days = remember(today) { (6 downTo 0).map { today.minusDays(it.toLong()) } }

    val completedTodayCount = remember(habits, completions, todayEpoch) {
        val doneIds = completions.filter { it.dateEpochDay == todayEpoch }.map { it.habitId }.toSet()
        habits.count { it.id in doneIds }
    }

    Scaffold(
        topBar = {
            DayNoteTopBar(
                title = "Habit Tracker",
                subtitle = "$completedTodayCount of ${habits.size} done today",
                onNavigateBack = onNavigateBack
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    editingHabit = null
                    showHabitDialog = true
                },
                shape = RoundedCornerShape(18.dp),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_habit_fab")
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Create Habit")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    listOf("Daily", "Weekly", "Monthly").forEachIndexed { idx, label ->
                        SegmentedButton(
                            selected = trackingScope == label,
                            onClick = { trackingScope = label },
                            shape = SegmentedButtonDefaults.itemShape(idx, 3)
                        ) { Text(label) }
                    }
                }
            }

            // Overall Progress Card
            item {
                val pct = if (habits.isEmpty()) 0f else completedTodayCount.toFloat() / habits.size.toFloat()
                EditorialCard(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Today's Consistency", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${(pct * 100).toInt()}% completed • ${completions.size} total check-ins",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text("${completedTodayCount}/${habits.size}", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { pct },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                    )
                }
            }

            if (habits.isEmpty()) {
                item {
                    EditorialEmptyState(
                        title = "Build Gentle Daily Rituals",
                        subtitle = "Track reading, writing, meditation, hydration, or any custom habit with calculated streaks.",
                        icon = Icons.Outlined.CheckCircle,
                        actionLabel = "Create First Habit",
                        onActionClick = { editingHabit = null; showHabitDialog = true }
                    )
                }
                item {
                    EditorialSectionHeader(title = "Quick-Add Popular Habits")
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SUGGESTED_HABITS.forEach { preset ->
                            SuggestionChip(
                                onClick = { onSaveHabit(HabitEntity(name = preset, scheduleType = "DAILY")) },
                                label = { Text("+ $preset") }
                            )
                        }
                    }
                }
            } else {
                items(habits, key = { it.id }) { habit ->
                    val habitCompletions = completions.filter { it.habitId == habit.id }
                    val completedEpochs = habitCompletions.map { it.dateEpochDay }.toSet()
                    val isDoneToday = todayEpoch in completedEpochs
                    val streak = DayNoteRepository.calculateHabitStreak(habitCompletions, habit.id, today)
                    val last30Count = (0..29).count { (todayEpoch - it) in completedEpochs }
                    val last7Count = last7Days.count { it.toEpochDay() in completedEpochs }

                    EditorialCard(modifier = Modifier.fillMaxWidth().testTag("habit_card_${habit.id}")) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onToggleCompletion(habit.id, todayEpoch)
                                    },
                                    shape = CircleShape,
                                    color = if (isDoneToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.size(48.dp).testTag("habit_toggle_${habit.id}")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = "Toggle ${habit.name}",
                                            tint = if (isDoneToday) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Column {
                                    Text(habit.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "${streak}d streak • ${habit.scheduleType.lowercase().replaceFirstChar { it.uppercase() }}" +
                                            if (habit.reminderHour != null && habit.reminderMinute != null) {
                                                " • ${DayNoteDates.formatHourMinute(habit.reminderHour, habit.reminderMinute)}"
                                            } else "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Row {
                                IconButton(onClick = { editingHabit = habit; showHabitDialog = true }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "Edit habit", modifier = Modifier.size(19.dp))
                                }
                                IconButton(onClick = { deletingHabit = habit }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete habit", modifier = Modifier.size(19.dp))
                                }
                            }
                        }

                        if (trackingScope == "Weekly" || trackingScope == "Daily") {
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                last7Days.forEach { d ->
                                    val ep = d.toEpochDay()
                                    val done = ep in completedEpochs
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onToggleCompletion(habit.id, ep)
                                            }
                                            .padding(4.dp)
                                    ) {
                                        Text(
                                            d.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Box(
                                            modifier = Modifier
                                                .size(26.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (done) MaterialTheme.colorScheme.primary
                                                    else MaterialTheme.colorScheme.surfaceVariant
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (done) {
                                                Icon(
                                                    Icons.Filled.Check,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onPrimary,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (trackingScope == "Monthly") {
                            Spacer(Modifier.height(12.dp))
                            val monthlyPct = last30Count / 30f
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Last 30 days: $last30Count / 30 days", style = MaterialTheme.typography.labelMedium)
                                Text("${(monthlyPct * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            }
                            Spacer(Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { monthlyPct },
                                modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp))
                            )
                        } else if (trackingScope == "Weekly") {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Weekly goal: $last7Count / ${habit.targetPerWeek} days",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (showHabitDialog) {
        var name by remember { mutableStateOf(editingHabit?.name ?: "") }
        var description by remember { mutableStateOf(editingHabit?.description ?: "") }
        var scheduleType by remember { mutableStateOf(editingHabit?.scheduleType ?: "DAILY") }
        var targetPerWeek by remember { mutableIntStateOf(editingHabit?.targetPerWeek ?: 7) }
        var addReminder by remember { mutableStateOf(editingHabit?.reminderHour != null) }
        var remHour by remember { mutableIntStateOf(editingHabit?.reminderHour ?: 9) }
        var remMin by remember { mutableIntStateOf(editingHabit?.reminderMinute ?: 0) }

        AlertDialog(
            onDismissRequest = { showHabitDialog = false },
            title = { Text(if (editingHabit == null) "Create Habit" else "Edit Habit") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Habit Name") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("habit_name_input"))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SUGGESTED_HABITS.take(5).forEach { s ->
                            SuggestionChip(onClick = { name = s }, label = { Text(s) })
                        }
                    }
                    OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Note or motivation") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("DAILY", "WEEKLY", "CUSTOM").forEach { sched ->
                            FilterChip(
                                selected = scheduleType == sched,
                                onClick = {
                                    scheduleType = sched
                                    if (sched == "DAILY") targetPerWeek = 7
                                    else if (sched == "WEEKLY" && targetPerWeek == 7) targetPerWeek = 4
                                },
                                label = { Text(sched.lowercase().replaceFirstChar { it.uppercase() }) }
                            )
                        }
                    }
                    if (scheduleType != "DAILY") {
                        Text("Target days per week: $targetPerWeek", style = MaterialTheme.typography.labelMedium)
                        Slider(value = targetPerWeek.toFloat(), onValueChange = { targetPerWeek = it.toInt() }, valueRange = 1f..7f, steps = 5)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = addReminder, onCheckedChange = { addReminder = it })
                        Text("Schedule reminder (${DayNoteDates.formatHourMinute(remHour, remMin)})", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = name.isNotBlank(),
                    onClick = {
                        val entity = (editingHabit ?: HabitEntity(name = "")).copy(
                            name = name.trim(),
                            description = description.trim(),
                            scheduleType = scheduleType,
                            targetPerWeek = targetPerWeek,
                            reminderHour = if (addReminder) remHour else null,
                            reminderMinute = if (addReminder) remMin else null
                        )
                        onSaveHabit(entity)
                        showHabitDialog = false
                    },
                    modifier = Modifier.testTag("habit_save_btn")
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showHabitDialog = false }) { Text("Cancel") } }
        )
    }

    if (deletingHabit != null) {
        ConfirmActionDialog(
            title = "Delete Habit?",
            message = "Remove \"${deletingHabit!!.name}\" and its completion history?",
            onConfirm = { onDeleteHabit(deletingHabit!!.id) },
            onDismiss = { deletingHabit = null }
        )
    }
}
