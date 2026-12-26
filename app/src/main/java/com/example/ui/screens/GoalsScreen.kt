package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.GoalEntity
import com.example.data.local.entity.GoalMilestoneEntity
import com.example.ui.components.*
import java.time.LocalDate

private val GOAL_CATEGORIES = listOf(
    "Personal", "Fitness", "Learning", "Career",
    "Financial", "Relationships", "Travel", "Custom"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalsScreen(
    goals: List<GoalEntity>,
    milestones: List<GoalMilestoneEntity>,
    onSaveGoal: (GoalEntity, List<String>) -> Unit,
    onDeleteGoal: (Long) -> Unit,
    onToggleGoalCompleted: (GoalEntity) -> Unit,
    onAddMilestone: (Long, String) -> Unit,
    onToggleMilestone: (GoalMilestoneEntity) -> Unit,
    onDeleteMilestone: (Long) -> Unit,
    onNavigateBack: () -> Unit
) {
    var filterTab by remember { mutableStateOf("Active") } // Active, Completed, All
    var editingGoal by remember { mutableStateOf<GoalEntity?>(null) }
    var showGoalDialog by remember { mutableStateOf(false) }
    var deletingGoal by remember { mutableStateOf<GoalEntity?>(null) }
    var addMilestoneForGoal by remember { mutableStateOf<GoalEntity?>(null) }

    val filteredGoals = remember(goals, filterTab) {
        when (filterTab) {
            "Active" -> goals.filter { !it.isCompleted }
            "Completed" -> goals.filter { it.isCompleted }
            else -> goals
        }
    }

    Scaffold(
        topBar = {
            DayNoteTopBar(
                title = "Personal Goals",
                subtitle = "${goals.count { it.isCompleted }} of ${goals.size} completed",
                onNavigateBack = onNavigateBack
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editingGoal = null; showGoalDialog = true },
                shape = RoundedCornerShape(18.dp),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_goal_fab")
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Create Goal")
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
                    listOf("Active", "Completed", "All").forEachIndexed { idx, label ->
                        SegmentedButton(
                            selected = filterTab == label,
                            onClick = { filterTab = label },
                            shape = SegmentedButtonDefaults.itemShape(idx, 3)
                        ) { Text(label) }
                    }
                }
            }

            if (filteredGoals.isEmpty()) {
                item {
                    EditorialEmptyState(
                        title = if (goals.isEmpty()) "Set Meaningful Personal Goals" else "No Goals in This View",
                        subtitle = "Break big aspirations into gentle milestones, attach notes, and track real progress.",
                        icon = Icons.Outlined.Flag,
                        actionLabel = "Create Goal",
                        onActionClick = { editingGoal = null; showGoalDialog = true }
                    )
                }
            } else {
                items(filteredGoals, key = { it.id }) { goal ->
                    val goalMs = milestones.filter { it.goalId == goal.id }
                    val progress = when {
                        goal.isCompleted -> 1f
                        goalMs.isEmpty() -> 0f
                        else -> goalMs.count { it.isCompleted }.toFloat() / goalMs.size.toFloat()
                    }
                    EditorialCard(modifier = Modifier.fillMaxWidth().testTag("goal_card_${goal.id}")) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                buildString {
                                    append(goal.category)
                                    goal.targetDateEpochDay?.let {
                                        append(" • Target ${DayNoteDates.formatMediumEpochDay(it)}")
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Row {
                                IconButton(onClick = { onToggleGoalCompleted(goal) }) {
                                    Icon(
                                        if (goal.isCompleted) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                        contentDescription = "Toggle goal complete",
                                        tint = if (goal.isCompleted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                                IconButton(onClick = { editingGoal = goal; showGoalDialog = true }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "Edit goal", modifier = Modifier.size(19.dp))
                                }
                                IconButton(onClick = { deletingGoal = goal }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete goal", modifier = Modifier.size(19.dp))
                                }
                            }
                        }

                        Text(goal.title, style = MaterialTheme.typography.titleLarge)
                        if (goal.description.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(goal.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }

                        Spacer(Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Progress", style = MaterialTheme.typography.labelMedium)
                            Text("${(progress * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                        Spacer(Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp))
                        )

                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Milestones (${goalMs.count { it.isCompleted }}/${goalMs.size})", style = MaterialTheme.typography.labelLarge)
                            TextButton(onClick = { addMilestoneForGoal = goal }) {
                                Text("+ Milestone")
                            }
                        }

                        goalMs.forEach { ms ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(checked = ms.isCompleted, onCheckedChange = { onToggleMilestone(ms) })
                                Text(
                                    text = ms.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    textDecoration = if (ms.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                                    color = if (ms.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { onDeleteMilestone(ms.id) }) {
                                    Icon(Icons.Outlined.Close, contentDescription = "Remove milestone", modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        if (goal.notes.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text("Notes: ${goal.notes}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }

    if (showGoalDialog) {
        var title by remember { mutableStateOf(editingGoal?.title ?: "") }
        var description by remember { mutableStateOf(editingGoal?.description ?: "") }
        var category by remember { mutableStateOf(editingGoal?.category ?: GOAL_CATEGORIES.first()) }
        var notes by remember { mutableStateOf(editingGoal?.notes ?: "") }
        var targetEpoch by remember { mutableStateOf(editingGoal?.targetDateEpochDay) }
        var firstMilestone by remember { mutableStateOf("") }
        var showTargetDatePicker by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showGoalDialog = false },
            title = { Text(if (editingGoal == null) "New Personal Goal" else "Edit Goal") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Goal Title") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("goal_title_input"))
                    OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        GOAL_CATEGORIES.forEach { c ->
                            FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) })
                        }
                    }
                    OutlinedButton(onClick = { showTargetDatePicker = true }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Outlined.Event, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(targetEpoch?.let { "Target: ${DayNoteDates.formatMediumEpochDay(it)}" } ?: "Set Target Date (optional)")
                    }
                    if (editingGoal == null) {
                        OutlinedTextField(value = firstMilestone, onValueChange = { firstMilestone = it }, label = { Text("First Milestone (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    enabled = title.isNotBlank(),
                    onClick = {
                        val entity = (editingGoal ?: GoalEntity(title = "")).copy(
                            title = title.trim(),
                            description = description.trim(),
                            category = category,
                            targetDateEpochDay = targetEpoch,
                            notes = notes.trim()
                        )
                        onSaveGoal(entity, listOfNotNull(firstMilestone.takeIf { it.isNotBlank() }))
                        showGoalDialog = false
                    },
                    modifier = Modifier.testTag("goal_save_btn")
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showGoalDialog = false }) { Text("Cancel") } }
        )

        if (showTargetDatePicker) {
            val state = rememberDatePickerState(initialSelectedDateMillis = (targetEpoch ?: LocalDate.now().plusMonths(1).toEpochDay()) * 86_400_000L)
            DatePickerDialog(
                onDismissRequest = { showTargetDatePicker = false },
                confirmButton = {
                    TextButton(onClick = {
                        state.selectedDateMillis?.let { targetEpoch = it / 86_400_000L }
                        showTargetDatePicker = false
                    }) { Text("Set Date") }
                },
                dismissButton = { TextButton(onClick = { showTargetDatePicker = false }) { Text("Cancel") } }
            ) { DatePicker(state = state) }
        }
    }

    if (addMilestoneForGoal != null) {
        var msTitle by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { addMilestoneForGoal = null },
            title = { Text("Add Milestone") },
            text = {
                OutlinedTextField(value = msTitle, onValueChange = { msTitle = it }, label = { Text("Milestone description") }, singleLine = true)
            },
            confirmButton = {
                Button(enabled = msTitle.isNotBlank(), onClick = {
                    onAddMilestone(addMilestoneForGoal!!.id, msTitle)
                    addMilestoneForGoal = null
                }) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { addMilestoneForGoal = null }) { Text("Cancel") } }
        )
    }

    if (deletingGoal != null) {
        ConfirmActionDialog(
            title = "Delete Goal?",
            message = "Delete \"${deletingGoal!!.title}\" and all its milestones?",
            onConfirm = { onDeleteGoal(deletingGoal!!.id) },
            onDismiss = { deletingGoal = null }
        )
    }
}
