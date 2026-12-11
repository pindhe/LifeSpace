package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.*
import com.example.localization.LocalStrings
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.components.LifeSpaceCard
import com.example.ui.theme.LocalLifeSpaceColors
import com.example.viewmodel.LifeSpaceViewModel
import com.example.viewmodel.TaskSortOption
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasksScreen(
    viewModel: LifeSpaceViewModel,
    openEditorTrigger: Int = 0
) {
    val strings = LocalStrings.current
    val ext = LocalLifeSpaceColors.current
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()

    var searchQuery by remember { mutableStateOf("") }
    var selectedStatus by remember { mutableStateOf<TaskStatus?>(null) }
    var selectedPriority by remember { mutableStateOf<TaskPriority?>(null) }
    var sortOption by remember { mutableStateOf(TaskSortOption.UPDATED) }

    var showEditor by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<TaskEntity?>(null) }
    var taskPendingDelete by remember { mutableStateOf<TaskEntity?>(null) }

    LaunchedEffect(openEditorTrigger) {
        if (openEditorTrigger > 0) {
            editingTask = null
            showEditor = true
        }
    }

    val filteredTasks = remember(tasks, searchQuery, selectedStatus, selectedPriority, sortOption) {
        tasks.filter { task ->
            val matchesQuery = searchQuery.isBlank() ||
                task.title.contains(searchQuery, ignoreCase = true) ||
                task.description.contains(searchQuery, ignoreCase = true) ||
                task.tagsCsv.contains(searchQuery, ignoreCase = true)
            val matchesStatus = selectedStatus == null || task.status == selectedStatus?.name
            val matchesPriority = selectedPriority == null || task.priority == selectedPriority?.name
            matchesQuery && matchesStatus && matchesPriority
        }.let { list ->
            when (sortOption) {
                TaskSortOption.UPDATED -> list.sortedByDescending { it.updatedAt }
                TaskSortOption.PRIORITY -> list.sortedByDescending {
                    runCatching { TaskPriority.valueOf(it.priority).ordinal }.getOrDefault(0)
                }
                TaskSortOption.DUE_DATE -> list.sortedBy { it.dueDateEpochDay ?: Long.MAX_VALUE }
            }
        }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingTask = null
                    showEditor = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White,
                modifier = Modifier.testTag("add_task_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = strings.newTask)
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
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(strings.navTasks, style = MaterialTheme.typography.headlineMedium)
                var sortMenuExpanded by remember { mutableStateOf(false) }
                Box {
                    TextButton(
                        onClick = { sortMenuExpanded = true },
                        modifier = Modifier.testTag("task_sort_button")
                    ) {
                        Icon(Icons.Default.SwapVert, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            when (sortOption) {
                                TaskSortOption.UPDATED -> strings.sortByUpdated
                                TaskSortOption.PRIORITY -> strings.sortByPriority
                                TaskSortOption.DUE_DATE -> strings.sortByDueDate
                            }
                        )
                    }
                    DropdownMenu(
                        expanded = sortMenuExpanded,
                        onDismissRequest = { sortMenuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(strings.sortByUpdated) },
                            onClick = { sortOption = TaskSortOption.UPDATED; sortMenuExpanded = false }
                        )
                        DropdownMenuItem(
                            text = { Text(strings.sortByPriority) },
                            onClick = { sortOption = TaskSortOption.PRIORITY; sortMenuExpanded = false }
                        )
                        DropdownMenuItem(
                            text = { Text(strings.sortByDueDate) },
                            onClick = { sortOption = TaskSortOption.DUE_DATE; sortMenuExpanded = false }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(strings.searchTasks) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = strings.cancel)
                        }
                    }
                },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tasks_search_input")
            )

            Spacer(modifier = Modifier.height(10.dp))
            // Status Filter Chips
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedStatus == null,
                        onClick = { selectedStatus = null },
                        label = { Text(strings.all) }
                    )
                }
                items(TaskStatus.entries) { st ->
                    val label = when (st) {
                        TaskStatus.PENDING -> strings.pending
                        TaskStatus.IN_PROGRESS -> strings.inProgress
                        TaskStatus.COMPLETED -> strings.completed
                        TaskStatus.CANCELLED -> strings.cancelled
                    }
                    FilterChip(
                        selected = selectedStatus == st,
                        onClick = { selectedStatus = if (selectedStatus == st) null else st },
                        label = { Text(label) }
                    )
                }
            }

            // Priority Filter Chips
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(TaskPriority.entries) { pr ->
                    val label = when (pr) {
                        TaskPriority.LOW -> strings.low
                        TaskPriority.MEDIUM -> strings.medium
                        TaskPriority.HIGH -> strings.high
                        TaskPriority.URGENT -> strings.urgent
                    }
                    FilterChip(
                        selected = selectedPriority == pr,
                        onClick = { selectedPriority = if (selectedPriority == pr) null else pr },
                        label = { Text(label) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (filteredTasks.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    EmptyStateView(
                        icon = Icons.Outlined.TaskAlt,
                        title = strings.emptyTasksTitle,
                        body = strings.emptyTasksBody,
                        actionLabel = strings.newTask,
                        onAction = {
                            editingTask = null
                            showEditor = true
                        },
                        testTag = "empty_tasks_state"
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    items(filteredTasks, key = { it.id }) { task ->
                        val isDone = task.status == TaskStatus.COMPLETED.name
                        val priorityEnum = runCatching { TaskPriority.valueOf(task.priority) }.getOrDefault(TaskPriority.MEDIUM)
                        val priorityColor = when (priorityEnum) {
                            TaskPriority.LOW -> ext.secondaryText
                            TaskPriority.MEDIUM -> MaterialTheme.colorScheme.primary
                            TaskPriority.HIGH -> ext.warning
                            TaskPriority.URGENT -> ext.urgent
                        }
                        val subtasks = remember(task.subtasksJson) { viewModel.parseSubtasks(task.subtasksJson) }
                        val doneSubs = subtasks.count { it.isDone }

                        LifeSpaceCard(
                            onClick = {
                                editingTask = task
                                showEditor = true
                            },
                            modifier = Modifier.testTag("task_card_${task.id}")
                        ) {
                            Row(verticalAlignment = Alignment.Top) {
                                IconButton(
                                    onClick = { viewModel.toggleTaskComplete(task) },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("task_toggle_${task.id}")
                                ) {
                                    Icon(
                                        imageVector = if (isDone) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                        contentDescription = task.title,
                                        tint = if (isDone) ext.success else priorityColor
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = task.title,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None
                                        ),
                                        color = if (isDone) ext.secondaryText else MaterialTheme.colorScheme.onSurface
                                    )
                                    if (task.description.isNotBlank()) {
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = task.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ext.secondaryText,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = priorityColor.copy(alpha = 0.14f)
                                        ) {
                                            Text(
                                                text = when (priorityEnum) {
                                                    TaskPriority.LOW -> strings.low
                                                    TaskPriority.MEDIUM -> strings.medium
                                                    TaskPriority.HIGH -> strings.high
                                                    TaskPriority.URGENT -> strings.urgent
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = priorityColor,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = ext.secondarySurface
                                        ) {
                                            Text(
                                                text = task.categoryName,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ext.secondaryText,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                        if (task.dueDateEpochDay != null) {
                                            val dateText = LocalDate.ofEpochDay(task.dueDateEpochDay)
                                                .format(DateTimeFormatter.ofPattern("MMM d"))
                                            Text(
                                                text = dateText,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ext.secondaryText
                                            )
                                        }
                                        if (subtasks.isNotEmpty()) {
                                            Text(
                                                text = "$doneSubs/${subtasks.size}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                                IconButton(
                                    onClick = { taskPendingDelete = task },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        Icons.Outlined.Delete,
                                        contentDescription = strings.delete,
                                        tint = ext.secondaryText
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        TaskEditorSheet(
            initial = editingTask,
            categories = categories.map { it.name }.ifEmpty { listOf("Personal", "Work", "Study", "Health") },
            viewModel = viewModel,
            onDismiss = { showEditor = false },
            onSave = { task, isNew ->
                viewModel.saveTask(task, isNew)
                showEditor = false
            }
        )
    }

    taskPendingDelete?.let { task ->
        ConfirmDeleteDialog(
            title = strings.confirmDelete,
            message = strings.confirmDeleteMsg,
            confirmLabel = strings.delete,
            cancelLabel = strings.cancel,
            onConfirm = {
                viewModel.deleteTask(task.id)
                taskPendingDelete = null
            },
            onDismiss = { taskPendingDelete = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskEditorSheet(
    initial: TaskEntity?,
    categories: List<String>,
    viewModel: LifeSpaceViewModel,
    onDismiss: () -> Unit,
    onSave: (TaskEntity, Boolean) -> Unit
) {
    val strings = LocalStrings.current
    val ext = LocalLifeSpaceColors.current
    val todayEpoch = LocalDate.now().toEpochDay()

    var currentStep by remember { mutableIntStateOf(1) }
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var priority by remember {
        mutableStateOf(initial?.let { runCatching { TaskPriority.valueOf(it.priority) }.getOrNull() } ?: TaskPriority.MEDIUM)
    }
    var status by remember {
        mutableStateOf(initial?.let { runCatching { TaskStatus.valueOf(it.status) }.getOrNull() } ?: TaskStatus.PENDING)
    }
    var category by remember { mutableStateOf(initial?.categoryName ?: categories.first()) }
    var recurrence by remember {
        mutableStateOf(initial?.let { runCatching { RecurrenceType.valueOf(it.recurrence) }.getOrNull() } ?: RecurrenceType.NONE)
    }
    var dueDateEpoch by remember { mutableStateOf(initial?.dueDateEpochDay ?: todayEpoch) }
    var startTime by remember { mutableStateOf(initial?.startTimeLabel ?: "") }
    var deadline by remember { mutableStateOf(initial?.deadlineLabel ?: "") }
    var tagsCsv by remember { mutableStateOf(initial?.tagsCsv ?: "") }
    var subtasks by remember { mutableStateOf(initial?.let { viewModel.parseSubtasks(it.subtasksJson) } ?: emptyList()) }
    var newSubtaskTitle by remember { mutableStateOf("") }
    var showValidationError by remember { mutableStateOf(false) }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (initial == null) strings.newTask else strings.edit,
                style = MaterialTheme.typography.headlineSmall
            )

            com.example.ui.components.WizardStepHeader(
                currentStep = currentStep,
                stepOneLabel = strings.stepTaskInfo,
                stepTwoLabel = strings.stepTaskStatus,
                stepCounterLabel = if (currentStep == 1) strings.stepOneOfTwo else strings.stepTwoOfTwo,
                modifier = Modifier.testTag("task_wizard_header")
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (currentStep == 1) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it; showValidationError = false },
                        label = { Text(strings.taskTitle) },
                        isError = showValidationError,
                        supportingText = if (showValidationError) {
                            { Text(strings.titleRequiredError) }
                        } else null,
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("task_title_input")
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text(strings.taskDescription) },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(strings.category, style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(categories) { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat) }
                            )
                        }
                    }

                    Text(strings.dueDate, style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = dueDateEpoch == todayEpoch,
                            onClick = { dueDateEpoch = todayEpoch },
                            label = { Text(strings.today) }
                        )
                        FilterChip(
                            selected = dueDateEpoch == todayEpoch + 1,
                            onClick = { dueDateEpoch = todayEpoch + 1 },
                            label = { Text(strings.tomorrow) }
                        )
                        FilterChip(
                            selected = dueDateEpoch == todayEpoch + 7,
                            onClick = { dueDateEpoch = todayEpoch + 7 },
                            label = { Text("+7d") }
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = startTime,
                            onValueChange = { startTime = it },
                            label = { Text(strings.startTime) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = deadline,
                            onValueChange = { deadline = it },
                            label = { Text(strings.deadline) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(
                        value = tagsCsv,
                        onValueChange = { tagsCsv = it },
                        label = { Text(strings.tagsHint) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(strings.subtasks, style = MaterialTheme.typography.labelLarge)
                    subtasks.forEachIndexed { idx, sub ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Checkbox(
                                checked = sub.isDone,
                                onCheckedChange = { checked ->
                                    subtasks = subtasks.toMutableList().also {
                                        it[idx] = sub.copy(isDone = checked)
                                    }
                                }
                            )
                            Text(
                                text = sub.title,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = {
                                subtasks = subtasks.toMutableList().also { it.removeAt(idx) }
                            }) {
                                Icon(Icons.Default.Close, contentDescription = strings.delete)
                            }
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = newSubtaskTitle,
                            onValueChange = { newSubtaskTitle = it },
                            placeholder = { Text(strings.addSubtask) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        FilledTonalIconButton(
                            onClick = {
                                if (newSubtaskTitle.isNotBlank()) {
                                    subtasks = subtasks + SubtaskItem(title = newSubtaskTitle.trim())
                                    newSubtaskTitle = ""
                                }
                            }
                        ) {
                            Icon(Icons.Default.Add, contentDescription = strings.addSubtask)
                        }
                    }
                } else {
                    LifeSpaceCard(containerColor = ext.secondarySurface) {
                        Text(title.trim(), style = MaterialTheme.typography.titleMedium)
                        if (description.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = description.trim(),
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.secondaryText,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = category,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Text(strings.status, style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(TaskStatus.entries) { s ->
                            FilterChip(
                                selected = status == s,
                                onClick = { status = s },
                                label = {
                                    Text(
                                        when (s) {
                                            TaskStatus.PENDING -> strings.pending
                                            TaskStatus.IN_PROGRESS -> strings.inProgress
                                            TaskStatus.COMPLETED -> strings.completed
                                            TaskStatus.CANCELLED -> strings.cancelled
                                        }
                                    )
                                }
                            )
                        }
                    }

                    Text(strings.priority, style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TaskPriority.entries.forEach { p ->
                            FilterChip(
                                selected = priority == p,
                                onClick = { priority = p },
                                label = {
                                    Text(
                                        when (p) {
                                            TaskPriority.LOW -> strings.low
                                            TaskPriority.MEDIUM -> strings.medium
                                            TaskPriority.HIGH -> strings.high
                                            TaskPriority.URGENT -> strings.urgent
                                        }
                                    )
                                }
                            )
                        }
                    }

                    Text(strings.recurrence, style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(RecurrenceType.entries) { r ->
                            FilterChip(
                                selected = recurrence == r,
                                onClick = { recurrence = r },
                                label = {
                                    Text(
                                        when (r) {
                                            RecurrenceType.NONE -> strings.recNone
                                            RecurrenceType.DAILY -> strings.recDaily
                                            RecurrenceType.WEEKLY -> strings.recWeekly
                                            RecurrenceType.MONTHLY -> strings.recMonthly
                                        }
                                    )
                                }
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = ext.border)

            if (currentStep == 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("task_step1_cancel_button")
                    ) {
                        Text(strings.cancel)
                    }
                    Button(
                        onClick = {
                            if (title.isBlank()) {
                                showValidationError = true
                            } else {
                                currentStep = 2
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("task_step1_next_button")
                    ) {
                        Text(strings.next)
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextButton(
                        onClick = { currentStep = 1 },
                        modifier = Modifier.testTag("task_step2_back_button")
                    ) {
                        Text(strings.back)
                    }
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("task_step2_cancel_button")
                    ) {
                        Text(strings.cancel)
                    }
                    Button(
                        onClick = {
                            val entity = (initial ?: TaskEntity(title = title.trim())).copy(
                                title = title.trim(),
                                description = description.trim(),
                                priority = priority.name,
                                status = status.name,
                                dueDateEpochDay = dueDateEpoch,
                                startTimeLabel = startTime.trim(),
                                deadlineLabel = deadline.trim(),
                                recurrence = recurrence.name,
                                categoryName = category,
                                tagsCsv = tagsCsv.trim(),
                                subtasksJson = viewModel.serializeSubtasks(subtasks),
                                completedAt = if (status == TaskStatus.COMPLETED) {
                                    initial?.completedAt ?: System.currentTimeMillis()
                                } else null
                            )
                            onSave(entity, initial == null)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("save_task_button")
                    ) {
                        Text(strings.save)
                    }
                }
            }
        }
    }
}
