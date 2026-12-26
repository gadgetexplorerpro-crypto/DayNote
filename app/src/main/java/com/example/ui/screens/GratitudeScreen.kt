package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.GratitudeEntryEntity
import com.example.data.local.entity.WritingPromptEntity
import com.example.ui.components.*
import java.time.LocalDate

@Composable
fun GratitudeScreen(
    gratitudeEntries: List<GratitudeEntryEntity>,
    prompts: List<WritingPromptEntity>,
    onSaveGratitude: (GratitudeEntryEntity) -> Unit,
    onDeleteGratitude: (Long) -> Unit,
    onOpenReminders: () -> Unit,
    onNavigateBack: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val gratitudePrompts = remember(prompts) {
        prompts.filter { it.category.equals("Gratitude", ignoreCase = true) }
    }
    var itemInputs = remember { mutableStateListOf("", "", "") }
    var reflection by remember { mutableStateOf("") }
    var deletingEntry by remember { mutableStateOf<GratitudeEntryEntity?>(null) }

    Scaffold(
        topBar = {
            DayNoteTopBar(
                title = "Gratitude Journal",
                subtitle = "${gratitudeEntries.size} gratitude reflections saved",
                onNavigateBack = onNavigateBack,
                actions = {
                    IconButton(onClick = onOpenReminders) {
                        Icon(Icons.Outlined.NotificationsActive, contentDescription = "Gratitude reminders")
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Offline Gratitude Prompts Strip
            if (gratitudePrompts.isNotEmpty()) {
                item {
                    EditorialSectionHeader(title = "Gratitude Prompts")
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        gratitudePrompts.forEach { prompt ->
                            EditorialCard(
                                onClick = {
                                    if (reflection.isBlank()) reflection = "${prompt.text}\n"
                                    else reflection = "$reflection\n${prompt.text}\n"
                                },
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                modifier = Modifier.width(240.dp)
                            ) {
                                Text(prompt.text, style = MaterialTheme.typography.bodyMedium)
                                Spacer(Modifier.height(6.dp))
                                Text("Tap to reflect", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }

            // Today's Gratitude Composer (Multiple items per day)
            item {
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Today I'm Grateful For…", style = MaterialTheme.typography.titleMedium)
                        TextButton(onClick = { itemInputs.add("") }) {
                            Icon(Icons.Outlined.Add, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add Item")
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    itemInputs.forEachIndexed { idx, value ->
                        OutlinedTextField(
                            value = value,
                            onValueChange = { itemInputs[idx] = it },
                            label = { Text("Gratitude #${idx + 1}") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            trailingIcon = if (itemInputs.size > 1) {
                                {
                                    IconButton(onClick = { itemInputs.removeAt(idx) }) {
                                        Icon(Icons.Outlined.Close, contentDescription = "Remove item")
                                    }
                                }
                            } else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp)
                                .testTag("gratitude_item_input_$idx")
                        )
                    }
                    OutlinedTextField(
                        value = reflection,
                        onValueChange = { reflection = it },
                        label = { Text("Gratitude Reflection (optional)") },
                        placeholder = { Text("Why did these moments matter today?") },
                        shape = RoundedCornerShape(14.dp),
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("gratitude_reflection_input")
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        enabled = itemInputs.any { it.isNotBlank() } || reflection.isNotBlank(),
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val cleanItems = itemInputs.map { it.trim() }.filter { it.isNotEmpty() }
                            onSaveGratitude(
                                GratitudeEntryEntity(
                                    dateEpochDay = LocalDate.now().toEpochDay(),
                                    itemsSerialized = cleanItems.joinToString("\n"),
                                    reflection = reflection.trim()
                                )
                            )
                            itemInputs.clear()
                            itemInputs.addAll(listOf("", "", ""))
                            reflection = ""
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("gratitude_save_btn"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text("Save Gratitude Record")
                    }
                }
            }

            // History
            item {
                EditorialSectionHeader(title = "Gratitude History")
            }

            if (gratitudeEntries.isEmpty()) {
                item {
                    EditorialEmptyState(
                        title = "Start Your Gratitude Archive",
                        subtitle = "List a few small moments you appreciate each day to build a lasting archive of warmth.",
                        icon = Icons.Outlined.Spa
                    )
                }
            } else {
                items(gratitudeEntries, key = { it.id }) { entry ->
                    val itemsList = entry.itemsSerialized.split("\n").filter { it.isNotBlank() }
                    EditorialCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                DayNoteDates.formatMediumEpochDay(entry.dateEpochDay),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            IconButton(onClick = { deletingEntry = entry }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete gratitude record", modifier = Modifier.size(19.dp))
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        itemsList.forEachIndexed { idx, txt ->
                            Text("${idx + 1}. $txt", style = MaterialTheme.typography.bodyLarge)
                        }
                        if (entry.reflection.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                entry.reflection,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (deletingEntry != null) {
        ConfirmActionDialog(
            title = "Delete Gratitude Record?",
            message = "Remove this gratitude record from your history?",
            onConfirm = { onDeleteGratitude(deletingEntry!!.id) },
            onDismiss = { deletingEntry = null }
        )
    }
}
