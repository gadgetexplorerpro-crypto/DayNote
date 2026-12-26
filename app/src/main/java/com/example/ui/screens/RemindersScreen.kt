package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.local.entity.ReminderEntity
import com.example.ui.components.*

private val REMINDER_CATEGORIES = listOf(
    "Daily journaling", "Gratitude writing", "Habit tracking",
    "Personal goals", "Special dates", "Important events", "Custom activities"
)

@Composable
fun RemindersScreen(
    reminders: List<ReminderEntity>,
    onSaveReminder: (ReminderEntity) -> Unit,
    onDeleteReminder: (Long) -> Unit,
    onNotify: (String) -> Unit,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    var hasNotifPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            } else true
        )
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasNotifPermission = granted
        onNotify(if (granted) "Notification permission granted" else "Notifications denied — reminders remain visible in DayNote")
    }

    var editingReminder by remember { mutableStateOf<ReminderEntity?>(null) }
    var showReminderDialog by remember { mutableStateOf(false) }
    var deletingReminder by remember { mutableStateOf<ReminderEntity?>(null) }

    Scaffold(
        topBar = {
            DayNoteTopBar(
                title = "Reminders",
                subtitle = "${reminders.count { it.isEnabled && !it.isCompleted }} active schedules",
                onNavigateBack = onNavigateBack
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editingReminder = null; showReminderDialog = true },
                shape = RoundedCornerShape(18.dp),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_reminder_fab")
            ) {
                Icon(Icons.Outlined.AddAlert, contentDescription = "Add reminder")
            }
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
            if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                item {
                    EditorialCard(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Enable Notification Delivery", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Allow notifications so DayNote can send gentle reminders. Private journal content is never shown in notifications.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = { notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                            Text("Allow Notifications")
                        }
                    }
                }
            }

            if (reminders.isEmpty()) {
                item {
                    EditorialEmptyState(
                        title = "No Reminders Scheduled",
                        subtitle = "Create gentle daily journaling, gratitude, habit, or special-date reminders scheduled offline with WorkManager.",
                        icon = Icons.Outlined.NotificationsNone,
                        actionLabel = "Create Reminder",
                        onActionClick = { editingReminder = null; showReminderDialog = true }
                    )
                }
            } else {
                items(reminders, key = { it.id }) { rem ->
                    EditorialCard(
                        onClick = { editingReminder = rem; showReminderDialog = true },
                        modifier = Modifier.fillMaxWidth().testTag("reminder_card_${rem.id}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${DayNoteDates.formatHourMinute(rem.hour, rem.minute)} • ${rem.recurrence.lowercase().replaceFirstChar { it.uppercase() }}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    rem.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    textDecoration = if (rem.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                                )
                                Text(
                                    rem.category + if (rem.description.isNotBlank()) " • ${rem.description}" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = rem.isEnabled && !rem.isCompleted,
                                onCheckedChange = { enabled ->
                                    onSaveReminder(rem.copy(isEnabled = enabled, isCompleted = if (enabled) false else rem.isCompleted))
                                }
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = {
                                onSaveReminder(rem.copy(isCompleted = !rem.isCompleted, isEnabled = rem.isCompleted))
                            }) {
                                Text(if (rem.isCompleted) "Reopen" else "Mark Complete")
                            }
                            TextButton(onClick = { deletingReminder = rem }) {
                                Text("Delete", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showReminderDialog) {
        var title by remember { mutableStateOf(editingReminder?.title ?: "Evening Journal Check-in") }
        var desc by remember { mutableStateOf(editingReminder?.description ?: "") }
        var category by remember { mutableStateOf(editingReminder?.category ?: REMINDER_CATEGORIES.first()) }
        var hour by remember { mutableIntStateOf(editingReminder?.hour ?: 20) }
        var minute by remember { mutableIntStateOf(editingReminder?.minute ?: 0) }
        var recurrence by remember { mutableStateOf(editingReminder?.recurrence ?: "DAILY") }

        AlertDialog(
            onDismissRequest = { showReminderDialog = false },
            title = { Text(if (editingReminder == null) "New Reminder" else "Edit Reminder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Reminder Title") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("reminder_title_input"))
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Note (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        REMINDER_CATEGORIES.forEach { cat ->
                            FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Time: ${DayNoteDates.formatHourMinute(hour, minute)}", style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            OutlinedButton(onClick = { hour = (hour + 1) % 24 }, contentPadding = PaddingValues(horizontal = 10.dp)) { Text("+1h") }
                            OutlinedButton(onClick = { minute = (minute + 15) % 60 }, contentPadding = PaddingValues(horizontal = 10.dp)) { Text("+15m") }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("ONCE", "DAILY", "WEEKLY", "MONTHLY").forEach { rec ->
                            FilterChip(
                                selected = recurrence == rec,
                                onClick = { recurrence = rec },
                                label = { Text(rec.lowercase().replaceFirstChar { it.uppercase() }) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = title.isNotBlank(),
                    onClick = {
                        val entity = (editingReminder ?: ReminderEntity(title = "")).copy(
                            title = title.trim(),
                            description = desc.trim(),
                            category = category,
                            hour = hour,
                            minute = minute,
                            recurrence = recurrence,
                            isEnabled = true
                        )
                        onSaveReminder(entity)
                        showReminderDialog = false
                    },
                    modifier = Modifier.testTag("reminder_save_btn")
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showReminderDialog = false }) { Text("Cancel") } }
        )
    }

    if (deletingReminder != null) {
        ConfirmActionDialog(
            title = "Delete Reminder?",
            message = "Cancel and delete \"${deletingReminder!!.title}\"?",
            onConfirm = { onDeleteReminder(deletingReminder!!.id) },
            onDismiss = { deletingReminder = null }
        )
    }
}
