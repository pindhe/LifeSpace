package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.local.LifeSpaceDatabase
import com.example.data.local.TaskStatus
import com.example.data.preferences.AppLanguage
import com.example.data.preferences.UserPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

data class WidgetSnapshot(
    val dateLabel: String,
    val tasksSummary: String,
    val habitsSummary: String,
    val eventsSummary: String,
    val progressPercent: Int,
    val topPendingTasks: List<String>,
    val emptyMessage: String,
    val addTaskLabel: String,
    val addNoteLabel: String,
    val calendarLabel: String
)

class LifeSpaceWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        if (appWidgetIds.isEmpty()) return
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val snapshot = loadSnapshot(context)
                val views = buildRemoteViews(context, snapshot)
                appWidgetIds.forEach { widgetId ->
                    appWidgetManager.updateAppWidget(widgetId, views)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH_WIDGET) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, LifeSpaceWidgetProvider::class.java))
            if (ids.isNotEmpty()) {
                onUpdate(context, manager, ids)
            }
        }
    }

    companion object {
        const val ACTION_REFRESH_WIDGET = "com.example.widget.ACTION_REFRESH_WIDGET"
        const val EXTRA_WIDGET_ACTION = "extra_widget_action"
        const val WIDGET_ACTION_HOME = "home"
        const val WIDGET_ACTION_NEW_TASK = "new_task"
        const val WIDGET_ACTION_NEW_NOTE = "new_note"
        const val WIDGET_ACTION_CALENDAR = "calendar"

        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, LifeSpaceWidgetProvider::class.java))
            if (ids.isEmpty()) return
            val intent = Intent(context, LifeSpaceWidgetProvider::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
            }
            context.sendBroadcast(intent)
        }

        suspend fun loadSnapshot(context: Context): WidgetSnapshot {
            val dao = LifeSpaceDatabase.getInstance(context).lifeSpaceDao()
            val prefs = UserPreferences(context)
            val settings = runCatching { prefs.settingsFlow.first() }.getOrNull()
            val isSomali = settings?.language == AppLanguage.SO

            val tasks = dao.observeTasks().first()
            val habits = dao.observeHabits().first()
            val habitLogs = dao.observeHabitLogs().first()
            val events = dao.observeEvents().first()

            val today = LocalDate.now()
            val todayEpoch = today.toEpochDay()
            val dateLabel = today.format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault()))

            val completedTasks = tasks.count { it.status == TaskStatus.COMPLETED.name }
            val activeTasks = tasks.filter {
                it.status == TaskStatus.PENDING.name || it.status == TaskStatus.IN_PROGRESS.name
            }
            val totalTrackable = (completedTasks + activeTasks.size).coerceAtLeast(0)
            val progressPct = if (totalTrackable == 0) 0 else ((completedTasks * 100f) / totalTrackable).toInt().coerceIn(0, 100)

            val habitsDoneToday = habits.count { h ->
                val count = habitLogs.firstOrNull { it.habitId == h.id && it.dateEpochDay == todayEpoch }?.completedCount ?: 0
                count >= h.targetPerDay
            }
            val eventsToday = events.count { it.dateEpochDay == todayEpoch }

            val tasksSummary = if (isSomali) {
                "$completedTasks/$totalTrackable Hawlood"
            } else {
                "$completedTasks/$totalTrackable Tasks"
            }
            val habitsSummary = if (isSomali) {
                "$habitsDoneToday/${habits.size} Caado"
            } else {
                "$habitsDoneToday/${habits.size} Habits"
            }
            val eventsSummary = if (isSomali) {
                "$eventsToday Dhacdo"
            } else {
                "$eventsToday Events"
            }

            return WidgetSnapshot(
                dateLabel = dateLabel,
                tasksSummary = tasksSummary,
                habitsSummary = habitsSummary,
                eventsSummary = eventsSummary,
                progressPercent = progressPct,
                topPendingTasks = activeTasks.take(3).map { "• ${it.title}" },
                emptyMessage = if (isSomali) "Maanta hawlo sugayaal ma jiraan" else "All caught up for today",
                addTaskLabel = if (isSomali) "+ Hawl" else "+ Task",
                addNoteLabel = if (isSomali) "+ Qoraal" else "+ Note",
                calendarLabel = if (isSomali) "Kalandar" else "Calendar"
            )
        }

        fun buildRemoteViews(context: Context, snapshot: WidgetSnapshot): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_lifespace)
            views.setTextViewText(R.id.widget_date, snapshot.dateLabel)
            views.setTextViewText(R.id.widget_tasks_summary, snapshot.tasksSummary)
            views.setTextViewText(R.id.widget_habits_summary, snapshot.habitsSummary)
            views.setTextViewText(R.id.widget_events_summary, snapshot.eventsSummary)
            views.setProgressBar(R.id.widget_progress_bar, 100, snapshot.progressPercent, false)
            views.setTextViewText(R.id.widget_add_task_btn, snapshot.addTaskLabel)
            views.setTextViewText(R.id.widget_add_note_btn, snapshot.addNoteLabel)
            views.setTextViewText(R.id.widget_open_calendar_btn, snapshot.calendarLabel)

            val taskIds = listOf(R.id.widget_task_1, R.id.widget_task_2, R.id.widget_task_3)
            if (snapshot.topPendingTasks.isEmpty()) {
                taskIds.forEach { views.setViewVisibility(it, View.GONE) }
                views.setViewVisibility(R.id.widget_empty_text, View.VISIBLE)
                views.setTextViewText(R.id.widget_empty_text, snapshot.emptyMessage)
            } else {
                views.setViewVisibility(R.id.widget_empty_text, View.GONE)
                taskIds.forEachIndexed { idx, viewId ->
                    val line = snapshot.topPendingTasks.getOrNull(idx)
                    if (line != null) {
                        views.setViewVisibility(viewId, View.VISIBLE)
                        views.setTextViewText(viewId, line)
                    } else {
                        views.setViewVisibility(viewId, View.GONE)
                    }
                }
            }

            // Click actions
            views.setOnClickPendingIntent(
                R.id.widget_header,
                launchActivityPendingIntent(context, 100, WIDGET_ACTION_HOME)
            )
            views.setOnClickPendingIntent(
                R.id.widget_add_task_btn,
                launchActivityPendingIntent(context, 101, WIDGET_ACTION_NEW_TASK)
            )
            views.setOnClickPendingIntent(
                R.id.widget_add_note_btn,
                launchActivityPendingIntent(context, 102, WIDGET_ACTION_NEW_NOTE)
            )
            views.setOnClickPendingIntent(
                R.id.widget_open_calendar_btn,
                launchActivityPendingIntent(context, 103, WIDGET_ACTION_CALENDAR)
            )

            val refreshIntent = Intent(context, LifeSpaceWidgetProvider::class.java).apply {
                action = ACTION_REFRESH_WIDGET
            }
            val refreshPending = PendingIntent.getBroadcast(
                context,
                104,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_refresh_btn, refreshPending)

            return views
        }

        private fun launchActivityPendingIntent(
            context: Context,
            requestCode: Int,
            actionKey: String
        ): PendingIntent {
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(EXTRA_WIDGET_ACTION, actionKey)
            }
            return PendingIntent.getActivity(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}
