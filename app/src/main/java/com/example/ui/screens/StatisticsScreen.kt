package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.model.DayNoteStats
import com.example.ui.components.*
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun StatisticsScreen(
    stats: DayNoteStats,
    onNavigateBack: () -> Unit
) {
    Scaffold(
        topBar = {
            DayNoteTopBar(
                title = "Statistics & Insights",
                subtitle = "Calculated directly from your offline database",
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Weekly Summary Highlight
            item {
                StaggeredEntrance(index = 0) {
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
                            Text("Weekly Summary", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "${stats.activeDaysThisWeek}/7 active days • ${stats.wordsThisWeek} words • ${stats.habitsCompletedThisWeek} habits",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (stats.dominantWeeklyMood.isNotBlank()) {
                            MoodBadge(stats.dominantWeeklyMood)
                        }
                    }
                }
                }
            }

            // Core Metrics Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatCardBox("Journal Entries", "${stats.totalEntries}", Modifier.weight(1f))
                        StatCardBox("Total Words", "${stats.totalWords}", Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatCardBox("Current Streak", "${stats.currentWritingStreak} days", Modifier.weight(1f))
                        StatCardBox("Longest Streak", "${stats.longestWritingStreak} days", Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatCardBox("Avg Words / Entry", "${stats.averageWordsPerEntry}", Modifier.weight(1f))
                        StatCardBox("Saved Memories", "${stats.totalMemories}", Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatCardBox("Favorite Entries", "${stats.favoriteEntriesCount}", Modifier.weight(1f))
                        StatCardBox("Habits Completed", "${stats.totalHabitsCompleted}", Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatCardBox("Goal Completion", "${stats.goalCompletionPercent}%", Modifier.weight(1f))
                        StatCardBox("This Month", "${stats.entriesThisMonth} entries", Modifier.weight(1f))
                    }
                }
            }

            // Weekly Writing Activity Chart (Last 7 Days)
            item {
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Weekly Writing Activity (Last 7 Days)", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(14.dp))
                    val primary = MaterialTheme.colorScheme.primary
                    val track = MaterialTheme.colorScheme.surfaceVariant
                    val maxVal = stats.last7DaysActivity.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1

                    Row(
                        modifier = Modifier.fillMaxWidth().height(120.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        stats.last7DaysActivity.forEach { (epochDay, count) ->
                            val date = LocalDate.ofEpochDay(epochDay)
                            val dayShort = date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())
                            val ratio = count.toFloat() / maxVal.toFloat()
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("$count", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.height(4.dp))
                                Canvas(modifier = Modifier.width(22.dp).height(76.dp)) {
                                    drawRoundRect(
                                        color = track,
                                        size = size,
                                        cornerRadius = CornerRadius(12f, 12f)
                                    )
                                    val barHeight = (size.height * ratio).coerceAtLeast(if (count > 0) 10f else 0f)
                                    drawRoundRect(
                                        color = primary,
                                        topLeft = Offset(0f, size.height - barHeight),
                                        size = Size(size.width, barHeight),
                                        cornerRadius = CornerRadius(12f, 12f)
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(dayShort, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }

            // Monthly Writing Activity Chart (Last 6 Months)
            item {
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Monthly Writing Activity (Last 6 Months)", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(14.dp))
                    val secondary = MaterialTheme.colorScheme.secondary
                    val track = MaterialTheme.colorScheme.surfaceVariant
                    val maxVal = stats.last6MonthsActivity.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1
                    Row(
                        modifier = Modifier.fillMaxWidth().height(120.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        stats.last6MonthsActivity.forEach { (monthLabel, count) ->
                            val ratio = count.toFloat() / maxVal.toFloat()
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("$count", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.height(4.dp))
                                Canvas(modifier = Modifier.width(26.dp).height(76.dp)) {
                                    drawRoundRect(color = track, size = size, cornerRadius = CornerRadius(12f, 12f))
                                    val barH = (size.height * ratio).coerceAtLeast(if (count > 0) 10f else 0f)
                                    drawRoundRect(
                                        color = secondary,
                                        topLeft = Offset(0f, size.height - barH),
                                        size = Size(size.width, barH),
                                        cornerRadius = CornerRadius(12f, 12f)
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(monthLabel, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }

            // Mood Distribution
            item {
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Mood Distribution", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    if (stats.moodCounts.isEmpty()) {
                        Text("Record moods to view your emotional landscape.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        val total = stats.moodCounts.values.sum().coerceAtLeast(1)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            stats.moodCounts.entries.sortedByDescending { it.value }.forEach { (key, count) ->
                                val pct = (count * 100) / total
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    MoodBadge(key)
                                    Text("$count ($pct%)", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }

            // Most-used Tags
            item {
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Most-Used Tags", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    if (stats.topTags.isEmpty()) {
                        Text("Add tags to journal entries or memories to surface your recurring themes.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            stats.topTags.forEach { (tag, count) ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("#$tag", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                                    Text("$count uses", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }

            if (stats.totalEntries == 0 && stats.totalMemories == 0 && stats.totalHabitsCompleted == 0) {
                item {
                    EditorialEmptyState(
                        title = "Your Insights Start with Page One",
                        subtitle = "DayNote calculates all streaks, charts, and counts strictly from your real entries — never fabricated data.",
                        icon = Icons.Outlined.BarChart
                    )
                }
            }
        }
    }
}

@Composable
private fun StatCardBox(label: String, value: String, modifier: Modifier = Modifier) {
    EditorialCard(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier
    ) {
        Text(value, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
