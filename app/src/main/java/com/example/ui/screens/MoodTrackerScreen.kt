package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Mood
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.entity.JournalEntryEntity
import com.example.data.local.entity.MoodRecordEntity
import com.example.data.model.MoodOption
import com.example.ui.components.*
import java.time.LocalDate

@Composable
fun MoodTrackerScreen(
    moods: List<MoodRecordEntity>,
    entries: List<JournalEntryEntity>,
    onLogMood: (moodKey: String, customLabel: String, note: String) -> Unit,
    onDeleteMood: (Long) -> Unit,
    onOpenEntry: (Long) -> Unit,
    onNavigateBack: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    var selectedMood by remember { mutableStateOf(MoodOption.CALM) }
    var customMoodText by remember { mutableStateOf("") }
    var moodNote by remember { mutableStateOf("") }
    var rangeMode by remember { mutableStateOf("Weekly") } // Weekly, Monthly, All
    var filterMoodKey by remember { mutableStateOf<String?>(null) }

    val todayEpoch = remember { LocalDate.now().toEpochDay() }
    val filteredMoods = remember(moods, rangeMode) {
        when (rangeMode) {
            "Weekly" -> moods.filter { it.dateEpochDay >= todayEpoch - 6L }
            "Monthly" -> moods.filter { it.dateEpochDay >= todayEpoch - 29L }
            else -> moods
        }
    }

    val distribution = remember(filteredMoods) {
        filteredMoods.groupingBy { it.moodKey }.eachCount().entries.sortedByDescending { it.value }
    }

    val matchingEntries = remember(entries, filterMoodKey) {
        if (filterMoodKey == null) emptyList()
        else entries.filter { it.moodKey == filterMoodKey }
    }

    Scaffold(
        topBar = {
            DayNoteTopBar(
                title = "Mood Tracker",
                subtitle = "Personal emotional reflection log",
                onNavigateBack = onNavigateBack
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Reflection disclaimer
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.mood_disclaimer),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // Record Mood Card
            item {
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Record How You Feel", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    MoodPickerStrip(
                        selectedMoodKey = selectedMood.key,
                        onSelectMood = { selectedMood = it }
                    )
                    if (selectedMood == MoodOption.CUSTOM) {
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = customMoodText,
                            onValueChange = { customMoodText = it },
                            label = { Text("Custom mood name") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = moodNote,
                        onValueChange = { moodNote = it },
                        label = { Text("Mood reflection note (optional)") },
                        placeholder = { Text("What influenced this feeling?") },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("mood_note_input"),
                        minLines = 2
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onLogMood(selectedMood.key, customMoodText, moodNote)
                            moodNote = ""
                            customMoodText = ""
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("save_mood_btn"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text("Save Mood Check-in")
                    }
                }
            }

            // Range Filter & Mood Distribution Chart
            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    listOf("Weekly", "Monthly", "All").forEachIndexed { i, label ->
                        SegmentedButton(
                            selected = rangeMode == label,
                            onClick = { rangeMode = label },
                            shape = SegmentedButtonDefaults.itemShape(i, 3)
                        ) { Text(label) }
                    }
                }
            }

            item {
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Text("$rangeMode Mood Distribution", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    if (distribution.isEmpty()) {
                        Text(
                            "No mood check-ins logged in this period yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        val maxCount = distribution.maxOf { it.value }.coerceAtLeast(1)
                        val trackColor = MaterialTheme.colorScheme.surfaceVariant
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            distribution.forEach { (key, count) ->
                                val opt = MoodOption.fromKey(key)
                                val barColor = Color(opt?.colorHex ?: 0xFF9C8CB9)
                                val fraction = count.toFloat() / maxCount.toFloat()
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(9.dp)
                                                    .clip(CircleShape)
                                                    .background(barColor)
                                            )
                                            Text(opt?.label ?: key, style = MaterialTheme.typography.labelLarge)
                                        }
                                        Text("$count", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Canvas(modifier = Modifier.fillMaxWidth().height(10.dp)) {
                                        drawRoundRect(
                                            color = trackColor,
                                            size = size,
                                            cornerRadius = CornerRadius(12f, 12f)
                                        )
                                        drawRoundRect(
                                            color = barColor,
                                            topLeft = Offset.Zero,
                                            size = Size(size.width * fraction, size.height),
                                            cornerRadius = CornerRadius(12f, 12f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Filter Journal Entries by Mood
            item {
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Filter Journal Entries by Mood", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(8.dp))
                    MoodPickerStrip(
                        selectedMoodKey = filterMoodKey ?: "",
                        onSelectMood = { m ->
                            filterMoodKey = if (filterMoodKey == m.key) null else m.key
                        }
                    )
                    if (filterMoodKey != null) {
                        Spacer(Modifier.height(10.dp))
                        if (matchingEntries.isEmpty()) {
                            Text("No journal entries tagged with this mood yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                matchingEntries.take(5).forEach { e ->
                                    Surface(
                                        onClick = { onOpenEntry(e.id) },
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(e.title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                            Text(DayNoteDates.formatShortEpochDay(e.dateEpochDay), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Mood History
            item {
                EditorialSectionHeader(title = "Mood History (${filteredMoods.size})")
            }
            if (filteredMoods.isEmpty()) {
                item {
                    EditorialEmptyState(
                        title = "No Mood Records Yet",
                        subtitle = "Log your first mood above to begin seeing personal emotional patterns over time.",
                        icon = Icons.Outlined.Mood
                    )
                }
            } else {
                items(filteredMoods, key = { it.id }) { item ->
                    EditorialCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    MoodBadge(item.moodKey, item.customLabel)
                                    Text(
                                        "${DayNoteDates.formatMediumEpochDay(item.dateEpochDay)} • ${DayNoteDates.formatTimeMillis(item.timestamp)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (item.note.isNotBlank()) {
                                    Text(item.note, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                            IconButton(onClick = { onDeleteMood(item.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete mood record")
                            }
                        }
                    }
                }
            }
        }
    }
}
