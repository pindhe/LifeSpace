package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.TaskStatus
import com.example.localization.LocalStrings
import com.example.ui.components.LifeSpaceCard
import com.example.ui.components.ProductivityRing
import com.example.ui.components.SectionHeader
import com.example.ui.components.WeeklyBarChart
import com.example.ui.theme.LocalLifeSpaceColors
import com.example.viewmodel.LifeSpaceViewModel
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HomeScreen(
    viewModel: LifeSpaceViewModel,
    onNavigateTab: (String) -> Unit,
    onNavigateFeature: (String) -> Unit,
    onQuickCreateTask: () -> Unit,
    onQuickCreateNote: () -> Unit,
    onQuickCreateEvent: () -> Unit
) {
    val strings = LocalStrings.current
    val ext = LocalLifeSpaceColors.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val events by viewModel.events.collectAsStateWithLifecycle()
    val habits by viewModel.habits.collectAsStateWithLifecycle()
    val habitLogs by viewModel.habitLogs.collectAsStateWithLifecycle()

    val today = LocalDate.now()
    val todayEpoch = today.toEpochDay()
    val hour = LocalTime.now().hour
    val greeting = when {
        hour < 12 -> strings.goodMorning
        hour < 17 -> strings.goodAfternoon
        else -> strings.goodEvening
    }
    val formattedDate = today.format(DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.getDefault()))

    val completedTasksCount = tasks.count { it.status == TaskStatus.COMPLETED.name }
    val pendingTasksCount = tasks.count { it.status == TaskStatus.PENDING.name || it.status == TaskStatus.IN_PROGRESS.name }
    val totalActiveCount = (completedTasksCount + pendingTasksCount).coerceAtLeast(1)
    val taskProgress = if (tasks.isEmpty()) 0f else completedTasksCount.toFloat() / totalActiveCount.toFloat()

    val todayEvents = events.filter { it.dateEpochDay == todayEpoch }
    val upcomingEvents = events.filter { it.dateEpochDay >= todayEpoch }.take(4)

    val completedHabitsToday = habits.count { h ->
        val count = habitLogs.firstOrNull { it.habitId == h.id && it.dateEpochDay == todayEpoch }?.completedCount ?: 0
        count >= h.targetPerDay
    }
    val habitProgress = if (habits.isEmpty()) 0f else completedHabitsToday.toFloat() / habits.size.toFloat()

    // Last 7 days completed tasks count
    val weekDays = (6 downTo 0).map { today.minusDays(it.toLong()) }
    val weekLabels = weekDays.map { it.dayOfWeek.name.take(3) }
    val weekValues = weekDays.map { day ->
        val dayEpoch = day.toEpochDay()
        val tasksDoneOnDay = tasks.count { t ->
            t.completedAt != null &&
                java.time.Instant.ofEpochMilli(t.completedAt)
                    .atZone(java.time.ZoneId.systemDefault())
                    .toLocalDate()
                    .toEpochDay() == dayEpoch
        }
        val habitsDoneOnDay = habitLogs.count { it.dateEpochDay == dayEpoch }
        tasksDoneOnDay + habitsDoneOnDay
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Greeting Card
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_home_hero),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alpha = 0.22f,
                        modifier = Modifier.matchParentSize()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.90f),
                                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.72f)
                                    )
                                )
                            )
                    )
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = formattedDate,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "$greeting, ${settings.fullName.substringBefore(" ")}",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = strings.tagline,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                        if (tasks.isEmpty() && notes.isEmpty() && habits.isEmpty()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            FilledTonalButton(
                                onClick = { viewModel.loadStarterWorkspace() },
                                modifier = Modifier.testTag("home_seed_workspace_button"),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = Color.White,
                                    contentColor = MaterialTheme.colorScheme.primary
                                )
                            ) {
                                Icon(Icons.Default.AutoAwesomeMosaic, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(strings.populateSample)
                            }
                        }
                    }
                }
            }
        }

        // Daily Productivity Overview Cards
        item {
            SectionHeader(
                title = strings.dailyOverview,
                actionLabel = strings.analyticsTitle,
                onAction = { onNavigateFeature("analytics") }
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LifeSpaceCard(
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateTab("tasks") }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.tasksCompleted,
                                style = MaterialTheme.typography.labelMedium,
                                color = ext.secondaryText
                            )
                            Text(
                                text = "$completedTasksCount",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${strings.pendingTasks}: $pendingTasksCount",
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.secondaryText
                            )
                        }
                        ProductivityRing(
                            progress = taskProgress,
                            centerLabel = "${(taskProgress * 100).toInt()}%"
                        )
                    }
                }

                LifeSpaceCard(
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateFeature("habits") }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.habitsTitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = ext.secondaryText
                            )
                            Text(
                                text = "$completedHabitsToday/${habits.size}",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = strings.today,
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.success
                            )
                        }
                        ProductivityRing(
                            progress = habitProgress,
                            centerLabel = "${(habitProgress * 100).toInt()}%",
                            color = ext.success
                        )
                    }
                }
            }
        }

        // Quick Actions Row
        item {
            SectionHeader(title = strings.quickActions)
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    QuickActionTile(
                        icon = Icons.Outlined.AddTask,
                        label = strings.newTask,
                        tint = MaterialTheme.colorScheme.primary,
                        tag = "quick_new_task",
                        onClick = onQuickCreateTask
                    )
                }
                item {
                    QuickActionTile(
                        icon = Icons.Outlined.EditNote,
                        label = strings.newNote,
                        tint = ext.purple,
                        tag = "quick_new_note",
                        onClick = onQuickCreateNote
                    )
                }
                item {
                    QuickActionTile(
                        icon = Icons.Outlined.Event,
                        label = strings.newEvent,
                        tint = ext.cyan,
                        tag = "quick_new_event",
                        onClick = onQuickCreateEvent
                    )
                }
                item {
                    QuickActionTile(
                        icon = Icons.Outlined.Mic,
                        label = strings.voiceMemo,
                        tint = ext.warning,
                        tag = "quick_voice_memo",
                        onClick = { onNavigateFeature("recordings") }
                    )
                }
                item {
                    QuickActionTile(
                        icon = Icons.Outlined.FolderOpen,
                        label = strings.filesTitle,
                        tint = ext.success,
                        tag = "quick_documents",
                        onClick = { onNavigateFeature("documents") }
                    )
                }
                item {
                    QuickActionTile(
                        icon = Icons.Outlined.TrackChanges,
                        label = strings.habitsTitle,
                        tint = MaterialTheme.colorScheme.secondary,
                        tag = "quick_habits",
                        onClick = { onNavigateFeature("habits") }
                    )
                }
            }
        }

        // Weekly Productivity Overview Chart
        item {
            LifeSpaceCard(onClick = { onNavigateFeature("analytics") }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.weeklyProductivity,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Icon(
                        imageVector = Icons.Default.BarChart,
                        contentDescription = strings.analyticsTitle,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                WeeklyBarChart(labels = weekLabels, values = weekValues)
            }
        }

        // Today's Schedule / Upcoming Events
        item {
            SectionHeader(
                title = "${strings.todaySchedule} (${todayEvents.size})",
                actionLabel = strings.navCalendar,
                onAction = { onNavigateTab("calendar") }
            )
            Spacer(modifier = Modifier.height(6.dp))
            LifeSpaceCard {
                if (upcomingEvents.isEmpty()) {
                    Text(
                        text = strings.noScheduleToday,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ext.secondaryText
                    )
                } else {
                    upcomingEvents.forEachIndexed { index, event ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = event.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${formatMinutes(event.startTimeMinutes)} - ${formatMinutes(event.endTimeMinutes)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ext.secondaryText
                                )
                            }
                            if (event.dateEpochDay == todayEpoch) {
                                AssistChip(
                                    onClick = { onNavigateTab("calendar") },
                                    label = { Text(strings.today, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                        if (index < upcomingEvents.lastIndex) {
                            HorizontalDivider(color = ext.border)
                        }
                    }
                }
            }
        }

        // Habit Completion Summary
        item {
            SectionHeader(
                title = strings.habitSummary,
                actionLabel = strings.habitsTitle,
                onAction = { onNavigateFeature("habits") }
            )
            Spacer(modifier = Modifier.height(6.dp))
            LifeSpaceCard {
                if (habits.isEmpty()) {
                    Text(
                        text = strings.noHabitsYet,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ext.secondaryText
                    )
                } else {
                    habits.take(4).forEach { habit ->
                        val count = habitLogs.firstOrNull {
                            it.habitId == habit.id && it.dateEpochDay == todayEpoch
                        }?.completedCount ?: 0
                        val done = count >= habit.targetPerDay
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.toggleHabitForDate(habit, todayEpoch) }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (done) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                contentDescription = habit.name,
                                tint = if (done) ext.success else ext.secondaryText,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(habit.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "$count / ${habit.targetPerDay}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ext.secondaryText
                                )
                            }
                            val streak = viewModel.computeHabitStreak(habit.id, habitLogs, habit.targetPerDay)
                            if (streak > 0) {
                                Text(
                                    text = "${streak}d",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ext.warning,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Recent Notes
        item {
            SectionHeader(
                title = strings.recentNotes,
                actionLabel = strings.navNotes,
                onAction = { onNavigateTab("notes") }
            )
            Spacer(modifier = Modifier.height(6.dp))
            if (notes.isEmpty()) {
                LifeSpaceCard {
                    Text(
                        text = strings.noRecentNotes,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ext.secondaryText
                    )
                }
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(notes.filter { !it.isArchived }.take(5), key = { it.id }) { note ->
                        LifeSpaceCard(
                            modifier = Modifier.width(210.dp),
                            onClick = { onNavigateTab("notes") }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = note.folderName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (note.isPinned) {
                                    Icon(
                                        Icons.Filled.PushPin,
                                        contentDescription = strings.pinned,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = note.title,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = note.content.ifBlank { strings.checklistNote },
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.secondaryText,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    tint: Color,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, LocalLifeSpaceColors.current.border),
        modifier = Modifier
            .width(104.dp)
            .minimumInteractiveComponentSize()
            .testTag(tag)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = label, tint = tint)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

fun formatMinutes(totalMinutes: Int): String {
    val h = (totalMinutes / 60).coerceIn(0, 23)
    val m = (totalMinutes % 60).coerceIn(0, 59)
    return "%02d:%02d".format(h, m)
}
