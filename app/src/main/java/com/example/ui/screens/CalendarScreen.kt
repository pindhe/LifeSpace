package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.CalendarEventEntity
import com.example.data.local.TaskEntity
import com.example.localization.LocalStrings
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.components.LifeSpaceCard
import com.example.ui.theme.LocalLifeSpaceColors
import com.example.viewmodel.LifeSpaceViewModel
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private enum class CalendarViewMode { DAILY, WEEKLY, MONTHLY }

@Composable
fun CalendarScreen(
    viewModel: LifeSpaceViewModel,
    openEditorTrigger: Int = 0
) {
    val strings = LocalStrings.current
    val ext = LocalLifeSpaceColors.current
    val events by viewModel.events.collectAsStateWithLifecycle()
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()

    val today = LocalDate.now()
    var selectedDate by remember { mutableStateOf(today) }
    var viewMode by remember { mutableStateOf(CalendarViewMode.DAILY) }
    var currentMonth by remember { mutableStateOf(YearMonth.from(today)) }

    var showEditor by remember { mutableStateOf(false) }
    var editingEvent by remember { mutableStateOf<CalendarEventEntity?>(null) }
    var defaultStartHourForNew by remember { mutableIntStateOf(9) }
    var eventPendingDelete by remember { mutableStateOf<CalendarEventEntity?>(null) }

    LaunchedEffect(openEditorTrigger) {
        if (openEditorTrigger > 0) {
            editingEvent = null
            defaultStartHourForNew = 9
            showEditor = true
        }
    }

    val selectedEpoch = selectedDate.toEpochDay()

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingEvent = null
                    defaultStartHourForNew = 9
                    showEditor = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White,
                modifier = Modifier.testTag("add_event_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = strings.newEvent)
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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.navCalendar, style = MaterialTheme.typography.headlineMedium)
                TextButton(
                    onClick = {
                        selectedDate = today
                        currentMonth = YearMonth.from(today)
                    },
                    modifier = Modifier.testTag("calendar_today_button")
                ) {
                    Text(strings.today)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            // Dedicated Segmented Mode Switcher
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier.fillMaxWidth()
            ) {
                SegmentedButton(
                    selected = viewMode == CalendarViewMode.DAILY,
                    onClick = { viewMode = CalendarViewMode.DAILY },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3),
                    modifier = Modifier.testTag("calendar_tab_daily")
                ) {
                    Text(strings.dailyView, maxLines = 1)
                }
                SegmentedButton(
                    selected = viewMode == CalendarViewMode.WEEKLY,
                    onClick = { viewMode = CalendarViewMode.WEEKLY },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 3),
                    modifier = Modifier.testTag("calendar_tab_weekly")
                ) {
                    Text(strings.weeklyView, maxLines = 1)
                }
                SegmentedButton(
                    selected = viewMode == CalendarViewMode.MONTHLY,
                    onClick = { viewMode = CalendarViewMode.MONTHLY },
                    shape = SegmentedButtonDefaults.itemShape(index = 2, count = 3),
                    modifier = Modifier.testTag("calendar_tab_monthly")
                ) {
                    Text(strings.monthlyView, maxLines = 1)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            when (viewMode) {
                CalendarViewMode.DAILY -> {
                    DailyCalendarView(
                        selectedDate = selectedDate,
                        today = today,
                        events = events.filter { it.dateEpochDay == selectedEpoch },
                        tasks = tasks,
                        onPrevDay = { selectedDate = selectedDate.minusDays(1) },
                        onNextDay = { selectedDate = selectedDate.plusDays(1) },
                        onTapHourSlot = { hour ->
                            editingEvent = null
                            defaultStartHourForNew = hour
                            showEditor = true
                        },
                        onEditEvent = {
                            editingEvent = it
                            showEditor = true
                        },
                        onDeleteEvent = { eventPendingDelete = it }
                    )
                }

                CalendarViewMode.WEEKLY -> {
                    val weekStart = selectedDate.minusDays(selectedDate.dayOfWeek.value.toLong() - 1)
                    val weekEnd = weekStart.plusDays(6)
                    val weekEvents = events.filter {
                        it.dateEpochDay in weekStart.toEpochDay()..weekEnd.toEpochDay()
                    }
                    WeeklyCalendarView(
                        weekStart = weekStart,
                        selectedDate = selectedDate,
                        today = today,
                        allEvents = events,
                        weekEvents = weekEvents,
                        tasks = tasks,
                        onPrevWeek = { selectedDate = selectedDate.minusWeeks(1) },
                        onNextWeek = { selectedDate = selectedDate.plusWeeks(1) },
                        onSelectDate = { selectedDate = it },
                        onCreateEvent = {
                            editingEvent = null
                            defaultStartHourForNew = 9
                            showEditor = true
                        },
                        onEditEvent = {
                            editingEvent = it
                            showEditor = true
                        },
                        onDeleteEvent = { eventPendingDelete = it }
                    )
                }

                CalendarViewMode.MONTHLY -> {
                    val dayEvents = events.filter { it.dateEpochDay == selectedEpoch }
                    MonthlyCalendarView(
                        month = currentMonth,
                        selectedDate = selectedDate,
                        today = today,
                        allEvents = events,
                        selectedDayEvents = dayEvents,
                        tasks = tasks,
                        onPrevMonth = { currentMonth = currentMonth.minusMonths(1) },
                        onNextMonth = { currentMonth = currentMonth.plusMonths(1) },
                        onSelectDate = { selectedDate = it },
                        onCreateEvent = {
                            editingEvent = null
                            defaultStartHourForNew = 9
                            showEditor = true
                        },
                        onEditEvent = {
                            editingEvent = it
                            showEditor = true
                        },
                        onDeleteEvent = { eventPendingDelete = it }
                    )
                }
            }
        }
    }

    if (showEditor) {
        EventEditorSheet(
            initial = editingEvent,
            defaultEpochDay = selectedEpoch,
            defaultStartHour = defaultStartHourForNew,
            tasks = tasks,
            onDismiss = { showEditor = false },
            onSave = { ev, isNew ->
                viewModel.saveEvent(ev, isNew)
                showEditor = false
            }
        )
    }

    eventPendingDelete?.let { ev ->
        ConfirmDeleteDialog(
            title = strings.confirmDelete,
            message = strings.confirmDeleteMsg,
            confirmLabel = strings.delete,
            cancelLabel = strings.cancel,
            onConfirm = {
                viewModel.deleteEvent(ev.id)
                eventPendingDelete = null
            },
            onDismiss = { eventPendingDelete = null }
        )
    }
}

@Composable
private fun DailyCalendarView(
    selectedDate: LocalDate,
    today: LocalDate,
    events: List<CalendarEventEntity>,
    tasks: List<TaskEntity>,
    onPrevDay: () -> Unit,
    onNextDay: () -> Unit,
    onTapHourSlot: (Int) -> Unit,
    onEditEvent: (CalendarEventEntity) -> Unit,
    onDeleteEvent: (CalendarEventEntity) -> Unit
) {
    val strings = LocalStrings.current
    val ext = LocalLifeSpaceColors.current
    val dateLabel = selectedDate.format(DateTimeFormatter.ofPattern("EEEE, MMM d"))

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("daily_calendar_view")
    ) {
        LifeSpaceCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onPrevDay) {
                    Icon(Icons.Default.ChevronLeft, contentDescription = "Previous day")
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(strings.dailyTimeline, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Text(
                        text = if (selectedDate == today) "$dateLabel (${strings.today})" else dateLabel,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                IconButton(onClick = onNextDay) {
                    Icon(Icons.Default.ChevronRight, contentDescription = "Next day")
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 88.dp)
        ) {
            items((6..22).toList()) { hour ->
                val slotStart = hour * 60
                val slotEnd = (hour + 1) * 60
                val hourEvents = events.filter {
                    it.startTimeMinutes in slotStart until slotEnd
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = "%02d:00".format(hour),
                        style = MaterialTheme.typography.labelMedium,
                        color = ext.secondaryText,
                        modifier = Modifier
                            .width(54.dp)
                            .padding(top = 10.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (hourEvents.isEmpty()) {
                            Surface(
                                onClick = { onTapHourSlot(hour) },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                                border = BorderStroke(1.dp, ext.border.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(42.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 12.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    Text(
                                        text = "+ ${strings.newEvent}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ext.secondaryText.copy(alpha = 0.65f)
                                    )
                                }
                            }
                        } else {
                            hourEvents.forEach { ev ->
                                EventAgendaCard(
                                    event = ev,
                                    linkedTask = tasks.find { it.id == ev.linkedTaskId },
                                    showDateBadge = false,
                                    onEdit = { onEditEvent(ev) },
                                    onDelete = { onDeleteEvent(ev) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeeklyCalendarView(
    weekStart: LocalDate,
    selectedDate: LocalDate,
    today: LocalDate,
    allEvents: List<CalendarEventEntity>,
    weekEvents: List<CalendarEventEntity>,
    tasks: List<TaskEntity>,
    onPrevWeek: () -> Unit,
    onNextWeek: () -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    onCreateEvent: () -> Unit,
    onEditEvent: (CalendarEventEntity) -> Unit,
    onDeleteEvent: (CalendarEventEntity) -> Unit
) {
    val strings = LocalStrings.current
    val ext = LocalLifeSpaceColors.current
    val weekEnd = weekStart.plusDays(6)
    val fmt = DateTimeFormatter.ofPattern("MMM d")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("weekly_calendar_view")
    ) {
        LifeSpaceCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onPrevWeek) {
                    Icon(Icons.Default.ChevronLeft, contentDescription = "Previous week")
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(strings.weeklyAgenda, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Text(
                        text = "${weekStart.format(fmt)} – ${weekEnd.format(fmt)}",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                IconButton(onClick = onNextWeek) {
                    Icon(Icons.Default.ChevronRight, contentDescription = "Next week")
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                (0..6).forEach { offset ->
                    val date = weekStart.plusDays(offset.toLong())
                    val isSelected = date == selectedDate
                    val isToday = date == today
                    val count = allEvents.count { it.dateEpochDay == date.toEpochDay() }
                    Surface(
                        onClick = { onSelectDate(date) },
                        shape = RoundedCornerShape(14.dp),
                        color = when {
                            isSelected -> MaterialTheme.colorScheme.primary
                            isToday -> MaterialTheme.colorScheme.primaryContainer
                            else -> ext.secondarySurface
                        },
                        modifier = Modifier.width(42.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(2),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) Color.White else ext.secondaryText
                            )
                            Text(
                                text = "${date.dayOfMonth}",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                            if (count > 0) {
                                Text(
                                    text = "•$count",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        if (weekEvents.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                EmptyStateView(
                    icon = Icons.Outlined.DateRange,
                    title = strings.weeklyAgenda,
                    body = strings.noEventsOnDate,
                    actionLabel = strings.newEvent,
                    onAction = onCreateEvent,
                    testTag = "empty_weekly_calendar"
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 88.dp)
            ) {
                items(weekEvents, key = { it.id }) { ev ->
                    EventAgendaCard(
                        event = ev,
                        linkedTask = tasks.find { it.id == ev.linkedTaskId },
                        showDateBadge = true,
                        onEdit = { onEditEvent(ev) },
                        onDelete = { onDeleteEvent(ev) }
                    )
                }
            }
        }
    }
}

@Composable
private fun MonthlyCalendarView(
    month: YearMonth,
    selectedDate: LocalDate,
    today: LocalDate,
    allEvents: List<CalendarEventEntity>,
    selectedDayEvents: List<CalendarEventEntity>,
    tasks: List<TaskEntity>,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    onCreateEvent: () -> Unit,
    onEditEvent: (CalendarEventEntity) -> Unit,
    onDeleteEvent: (CalendarEventEntity) -> Unit
) {
    val strings = LocalStrings.current
    val ext = LocalLifeSpaceColors.current
    val eventDays = remember(allEvents) { allEvents.map { it.dateEpochDay }.toSet() }
    val firstDay = month.atDay(1)
    val startOffset = (firstDay.dayOfWeek.value - 1)
    val totalDays = month.lengthOfMonth()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("monthly_calendar_view")
    ) {
        LifeSpaceCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onPrevMonth) {
                    Icon(Icons.Default.ChevronLeft, contentDescription = "Previous month")
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(strings.monthlyOverview, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Text(
                        text = month.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                IconButton(onClick = onNextMonth) {
                    Icon(Icons.Default.ChevronRight, contentDescription = "Next month")
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                DayOfWeek.entries.forEach { dow ->
                    Text(
                        text = dow.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.secondaryText,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            val rows = ((startOffset + totalDays) + 6) / 7
            for (row in 0 until rows) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    for (col in 0 until 7) {
                        val cellIndex = row * 7 + col
                        val dayNum = cellIndex - startOffset + 1
                        if (dayNum in 1..totalDays) {
                            val date = month.atDay(dayNum)
                            val isSelected = date == selectedDate
                            val isToday = date == today
                            val hasDot = date.toEpochDay() in eventDays
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        when {
                                            isSelected -> MaterialTheme.colorScheme.primary
                                            isToday -> MaterialTheme.colorScheme.primaryContainer
                                            else -> Color.Transparent
                                        }
                                    )
                                    .clickable { onSelectDate(date) }
                                    .padding(vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "$dayNum",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center
                                )
                                if (hasDot) {
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(if (isSelected) Color.White else MaterialTheme.colorScheme.primary)
                                    )
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Text(
            text = selectedDate.format(DateTimeFormatter.ofPattern("EEEE, MMM d")),
            style = MaterialTheme.typography.titleSmall,
            color = ext.secondaryText
        )
        Spacer(Modifier.height(6.dp))

        if (selectedDayEvents.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                EmptyStateView(
                    icon = Icons.Outlined.CalendarMonth,
                    title = strings.upcomingEvents,
                    body = strings.noEventsOnDate,
                    actionLabel = strings.newEvent,
                    onAction = onCreateEvent,
                    testTag = "empty_monthly_calendar"
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 88.dp)
            ) {
                items(selectedDayEvents, key = { it.id }) { ev ->
                    EventAgendaCard(
                        event = ev,
                        linkedTask = tasks.find { it.id == ev.linkedTaskId },
                        showDateBadge = false,
                        onEdit = { onEditEvent(ev) },
                        onDelete = { onDeleteEvent(ev) }
                    )
                }
            }
        }
    }
}

@Composable
private fun EventAgendaCard(
    event: CalendarEventEntity,
    linkedTask: TaskEntity?,
    showDateBadge: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val strings = LocalStrings.current
    val ext = LocalLifeSpaceColors.current
    val dayLabel = LocalDate.ofEpochDay(event.dateEpochDay)
        .format(DateTimeFormatter.ofPattern("EEE, MMM d"))

    LifeSpaceCard(
        onClick = onEdit,
        modifier = Modifier.testTag("event_card_${event.id}")
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(
                modifier = Modifier
                    .width(68.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .padding(vertical = 8.dp, horizontal = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = formatMinutes(event.startTimeMinutes),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = formatMinutes(event.endTimeMinutes),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = event.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (showDateBadge) {
                    Text(dayLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
                if (event.description.isNotBlank()) {
                    Text(
                        text = event.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.secondaryText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (linkedTask != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${strings.linkTask}: ${linkedTask.title}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.success
                    )
                }
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Outlined.Delete, contentDescription = strings.delete, tint = ext.secondaryText)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventEditorSheet(
    initial: CalendarEventEntity?,
    defaultEpochDay: Long,
    defaultStartHour: Int = 9,
    tasks: List<TaskEntity>,
    onDismiss: () -> Unit,
    onSave: (CalendarEventEntity, Boolean) -> Unit
) {
    val strings = LocalStrings.current
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var dateEpoch by remember { mutableStateOf(initial?.dateEpochDay ?: defaultEpochDay) }
    var startHour by remember { mutableIntStateOf((initial?.startTimeMinutes ?: (defaultStartHour * 60)) / 60) }
    var endHour by remember {
        mutableIntStateOf(
            ((initial?.endTimeMinutes ?: ((defaultStartHour + 1) * 60)) / 60).coerceAtLeast(startHour + 1)
        )
    }
    var linkedTaskId by remember { mutableStateOf(initial?.linkedTaskId) }
    var reminderMinutes by remember { mutableIntStateOf(initial?.reminderMinutesBefore ?: 15) }
    var showError by remember { mutableStateOf(false) }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (initial == null) strings.newEvent else strings.edit,
                style = MaterialTheme.typography.headlineSmall
            )
            OutlinedTextField(
                value = title,
                onValueChange = { title = it; showError = false },
                label = { Text(strings.eventTitle) },
                isError = showError,
                supportingText = if (showError) { { Text(strings.titleRequiredError) } } else null,
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("event_title_input")
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text(strings.eventDescription) },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val todayEpoch = LocalDate.now().toEpochDay()
                FilterChip(
                    selected = dateEpoch == todayEpoch,
                    onClick = { dateEpoch = todayEpoch },
                    label = { Text(strings.today) }
                )
                FilterChip(
                    selected = dateEpoch == todayEpoch + 1,
                    onClick = { dateEpoch = todayEpoch + 1 },
                    label = { Text(strings.tomorrow) }
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("${strings.startTime}: %02d:00".format(startHour), style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = startHour.toFloat(),
                        onValueChange = {
                            startHour = it.toInt()
                            if (endHour <= startHour) endHour = (startHour + 1).coerceAtMost(23)
                        },
                        valueRange = 6f..22f
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("${strings.endTime}: %02d:00".format(endHour), style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = endHour.toFloat(),
                        onValueChange = { endHour = it.toInt().coerceAtLeast(startHour + 1) },
                        valueRange = 7f..23f
                    )
                }
            }

            Text("${strings.reminderLabel}: ${reminderMinutes}m", style = MaterialTheme.typography.labelMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(5, 15, 30, 60).forEach { mins ->
                    FilterChip(
                        selected = reminderMinutes == mins,
                        onClick = { reminderMinutes = mins },
                        label = { Text("${mins}m") }
                    )
                }
            }

            if (tasks.isNotEmpty()) {
                Text(strings.linkTask, style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = linkedTaskId == null,
                            onClick = { linkedTaskId = null },
                            label = { Text(strings.noLinkedTask) }
                        )
                    }
                    items(tasks.take(6)) { t ->
                        FilterChip(
                            selected = linkedTaskId == t.id,
                            onClick = { linkedTaskId = t.id },
                            label = { Text(t.title, maxLines = 1) }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                    Text(strings.cancel)
                }
                Button(
                    onClick = {
                        if (title.isBlank()) {
                            showError = true
                            return@Button
                        }
                        val entity = (initial ?: CalendarEventEntity(title = title.trim(), dateEpochDay = dateEpoch)).copy(
                            title = title.trim(),
                            description = description.trim(),
                            dateEpochDay = dateEpoch,
                            startTimeMinutes = startHour * 60,
                            endTimeMinutes = endHour * 60,
                            linkedTaskId = linkedTaskId,
                            reminderMinutesBefore = reminderMinutes
                        )
                        onSave(entity, initial == null)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("save_event_button")
                ) {
                    Text(strings.save)
                }
            }
        }
    }
}
