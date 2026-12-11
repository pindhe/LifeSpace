package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.HabitEntity
import com.example.localization.LocalStrings
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.components.LifeSpaceCard
import com.example.ui.theme.LocalLifeSpaceColors
import com.example.viewmodel.LifeSpaceViewModel
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitsScreen(
    viewModel: LifeSpaceViewModel,
    onBack: () -> Unit
) {
    val strings = LocalStrings.current
    val ext = LocalLifeSpaceColors.current
    val habits by viewModel.habits.collectAsStateWithLifecycle()
    val habitLogs by viewModel.habitLogs.collectAsStateWithLifecycle()

    val today = LocalDate.now()
    val todayEpoch = today.toEpochDay()
    val last7Days = (6 downTo 0).map { today.minusDays(it.toLong()) }

    var showEditor by remember { mutableStateOf(false) }
    var editingHabit by remember { mutableStateOf<HabitEntity?>(null) }
    var habitPendingDelete by remember { mutableStateOf<HabitEntity?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.habitsTitle) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("habits_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingHabit = null
                    showEditor = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White,
                modifier = Modifier.testTag("add_habit_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = strings.newHabit)
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            if (habits.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    EmptyStateView(
                        icon = Icons.Outlined.TrackChanges,
                        title = strings.emptyHabitsTitle,
                        body = strings.emptyHabitsBody,
                        actionLabel = strings.newHabit,
                        onAction = {
                            editingHabit = null
                            showEditor = true
                        },
                        testTag = "empty_habits_state"
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 88.dp)
                ) {
                    items(habits, key = { it.id }) { habit ->
                        val todayCount = habitLogs.firstOrNull {
                            it.habitId == habit.id && it.dateEpochDay == todayEpoch
                        }?.completedCount ?: 0
                        val streak = viewModel.computeHabitStreak(habit.id, habitLogs, habit.targetPerDay)
                        val weekCompletedCount = last7Days.count { day ->
                            val logCount = habitLogs.firstOrNull {
                                it.habitId == habit.id && it.dateEpochDay == day.toEpochDay()
                            }?.completedCount ?: 0
                            logCount >= habit.targetPerDay
                        }
                        val completionPct = (weekCompletedCount / 7f).coerceIn(0f, 1f)

                        LifeSpaceCard(
                            onClick = {
                                editingHabit = habit
                                showEditor = true
                            },
                            modifier = Modifier.testTag("habit_card_${habit.id}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { viewModel.toggleHabitForDate(habit, todayEpoch) },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("habit_toggle_${habit.id}")
                                ) {
                                    val doneToday = todayCount >= habit.targetPerDay
                                    Icon(
                                        imageVector = if (doneToday) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                        contentDescription = habit.name,
                                        tint = if (doneToday) ext.success else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(habit.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "${habit.category} • $todayCount/${habit.targetPerDay} ${strings.today}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ext.secondaryText
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "$streak ${strings.streakDays}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ext.warning,
                                        fontWeight = FontWeight.Bold
                                    )
                                    IconButton(onClick = { habitPendingDelete = habit }) {
                                        Icon(
                                            Icons.Outlined.Delete,
                                            contentDescription = strings.delete,
                                            tint = ext.secondaryText
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            LinearProgressIndicator(
                                progress = { completionPct },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(CircleShape),
                                color = ext.success,
                                trackColor = ext.secondarySurface
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                last7Days.forEach { day ->
                                    val epoch = day.toEpochDay()
                                    val c = habitLogs.firstOrNull {
                                        it.habitId == habit.id && it.dateEpochDay == epoch
                                    }?.completedCount ?: 0
                                    val done = c >= habit.targetPerDay
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .clickable { viewModel.toggleHabitForDate(habit, epoch) }
                                            .padding(4.dp)
                                    ) {
                                        Text(
                                            text = day.dayOfWeek.name.take(1),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ext.secondaryText
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Box(
                                            modifier = Modifier
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (done) ext.success else ext.secondarySurface
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (done) {
                                                Icon(
                                                    Icons.Default.Check,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(14.dp)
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
        }
    }

    if (showEditor) {
        HabitEditorDialog(
            initial = editingHabit,
            onDismiss = { showEditor = false },
            onSave = { habit, isNew ->
                viewModel.saveHabit(habit, isNew)
                showEditor = false
            }
        )
    }

    habitPendingDelete?.let { habit ->
        ConfirmDeleteDialog(
            title = strings.confirmDelete,
            message = strings.confirmDeleteMsg,
            confirmLabel = strings.delete,
            cancelLabel = strings.cancel,
            onConfirm = {
                viewModel.deleteHabit(habit.id)
                habitPendingDelete = null
            },
            onDismiss = { habitPendingDelete = null }
        )
    }
}

@Composable
private fun HabitEditorDialog(
    initial: HabitEntity?,
    onDismiss: () -> Unit,
    onSave: (HabitEntity, Boolean) -> Unit
) {
    val strings = LocalStrings.current
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var category by remember { mutableStateOf(initial?.category ?: "Health") }
    var targetPerDay by remember { mutableStateOf(initial?.targetPerDay ?: 1) }
    var showError by remember { mutableStateOf(false) }

    val presets = listOf("Health", "Study", "Work", "Personal")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) strings.newHabit else strings.edit) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; showError = false },
                    label = { Text(strings.habitName) },
                    isError = showError,
                    supportingText = if (showError) { { Text(strings.titleRequiredError) } } else null,
                    singleLine = true,
                    modifier = Modifier.testTag("habit_name_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(strings.taskDescription) },
                    singleLine = true
                )
                Text("${strings.targetPerDay}: $targetPerDay", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1, 2, 3, 4, 8).forEach { count ->
                        FilterChip(
                            selected = targetPerDay == count,
                            onClick = { targetPerDay = count },
                            label = { Text("$count") }
                        )
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(presets) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank()) {
                        showError = true
                        return@Button
                    }
                    val entity = (initial ?: HabitEntity(name = name.trim())).copy(
                        name = name.trim(),
                        description = description.trim(),
                        category = category,
                        targetPerDay = targetPerDay
                    )
                    onSave(entity, initial == null)
                },
                modifier = Modifier.testTag("save_habit_button")
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}
