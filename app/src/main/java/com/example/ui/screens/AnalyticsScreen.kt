package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.TaskStatus
import com.example.localization.LocalStrings
import com.example.ui.components.LifeSpaceCard
import com.example.ui.components.ProductivityRing
import com.example.ui.components.WeeklyBarChart
import com.example.ui.theme.LocalLifeSpaceColors
import com.example.viewmodel.LifeSpaceViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalyticsScreen(
    viewModel: LifeSpaceViewModel,
    onBack: () -> Unit
) {
    val strings = LocalStrings.current
    val ext = LocalLifeSpaceColors.current
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val habits by viewModel.habits.collectAsStateWithLifecycle()
    val habitLogs by viewModel.habitLogs.collectAsStateWithLifecycle()

    val today = LocalDate.now()
    val todayEpoch = today.toEpochDay()

    val completedTasks = tasks.filter { it.status == TaskStatus.COMPLETED.name }
    val completedToday = completedTasks.count { t ->
        t.completedAt != null && Instant.ofEpochMilli(t.completedAt)
            .atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay() == todayEpoch
    }
    val taskRate = if (tasks.isEmpty()) 0f else completedTasks.size.toFloat() / tasks.size.toFloat()

    val weekDays = (6 downTo 0).map { today.minusDays(it.toLong()) }
    val weekLabels = weekDays.map { it.dayOfWeek.name.take(3) }
    val weekTaskCounts = weekDays.map { d ->
        val ep = d.toEpochDay()
        completedTasks.count { t ->
            t.completedAt != null && Instant.ofEpochMilli(t.completedAt)
                .atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay() == ep
        }
    }

    val weekHabitPct = if (habits.isEmpty()) 0f else {
        val totalSlots = habits.size * 7
        val doneSlots = weekDays.sumOf { d ->
            val ep = d.toEpochDay()
            habits.count { h ->
                (habitLogs.firstOrNull { it.habitId == h.id && it.dateEpochDay == ep }?.completedCount ?: 0) >= h.targetPerDay
            }
        }
        doneSlots.toFloat() / totalSlots.toFloat()
    }

    val monthCompletedTasks = completedTasks.count { t ->
        t.completedAt != null && Instant.ofEpochMilli(t.completedAt)
            .atZone(ZoneId.systemDefault()).toLocalDate().month == today.month
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.analyticsTitle) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("analytics_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    LifeSpaceCard(modifier = Modifier.weight(1f)) {
                        Text(strings.taskCompletionRate, style = MaterialTheme.typography.labelMedium, color = ext.secondaryText)
                        Spacer(Modifier.height(10.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                Text("${completedTasks.size}/${tasks.size}", style = MaterialTheme.typography.headlineSmall)
                                Text("${strings.dailyCompleted}: $completedToday", style = MaterialTheme.typography.bodySmall, color = ext.secondaryText)
                            }
                            ProductivityRing(progress = taskRate, centerLabel = "${(taskRate * 100).toInt()}%")
                        }
                    }

                    LifeSpaceCard(modifier = Modifier.weight(1f)) {
                        Text(strings.habitCompletionPct, style = MaterialTheme.typography.labelMedium, color = ext.secondaryText)
                        Spacer(Modifier.height(10.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                Text("${habits.size}", style = MaterialTheme.typography.headlineSmall)
                                Text("${strings.monthlyProductivity}: $monthCompletedTasks", style = MaterialTheme.typography.bodySmall, color = ext.secondaryText)
                            }
                            ProductivityRing(
                                progress = weekHabitPct,
                                centerLabel = "${(weekHabitPct * 100).toInt()}%",
                                color = ext.success
                            )
                        }
                    }
                }
            }

            item {
                LifeSpaceCard {
                    Text(strings.weeklyCompletion, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(14.dp))
                    WeeklyBarChart(labels = weekLabels, values = weekTaskCounts)
                }
            }

            item {
                Text(strings.activityHistory, style = MaterialTheme.typography.titleMedium)
            }

            val historyItems = (completedTasks.map {
                "${strings.completed}: ${it.title}" to (it.completedAt ?: it.updatedAt)
            } + notes.take(5).map {
                "${strings.newNote}: ${it.title}" to it.updatedAt
            }).sortedByDescending { it.second }.take(10)

            items(historyItems) { (label, ts) ->
                val dateText = Instant.ofEpochMilli(ts)
                    .atZone(ZoneId.systemDefault())
                    .format(DateTimeFormatter.ofPattern("MMM d, HH:mm"))
                LifeSpaceCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Outlined.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(10.dp))
                            Text(label, style = MaterialTheme.typography.bodyMedium)
                        }
                        Text(dateText, style = MaterialTheme.typography.labelSmall, color = ext.secondaryText)
                    }
                }
            }
        }
    }
}
