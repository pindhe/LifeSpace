package com.example

import android.app.Application
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.CalendarEventEntity
import com.example.data.local.HabitEntity
import com.example.data.local.LifeSpaceDatabase
import com.example.data.local.TaskEntity
import com.example.data.local.TaskStatus
import com.example.data.preferences.AppLanguage
import com.example.data.preferences.UserPreferences
import com.example.widget.LifeSpaceWidgetProvider
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LifeSpaceWidgetTest {

    @Test
    fun widget_snapshot_and_remote_views_render_room_data_and_language() = runTest {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = LifeSpaceDatabase.getInstance(app)
        val dao = db.lifeSpaceDao()
        dao.clearTasks()
        dao.clearHabits()
        dao.clearEvents()

        val today = LocalDate.now().toEpochDay()
        dao.upsertTask(TaskEntity(title = "Finish report", status = TaskStatus.COMPLETED.name, dueDateEpochDay = today))
        dao.upsertTask(TaskEntity(title = "Review backlog", status = TaskStatus.PENDING.name, dueDateEpochDay = today))
        dao.upsertHabit(HabitEntity(name = "Reading"))
        dao.upsertEvent(CalendarEventEntity(title = "Standup", dateEpochDay = today))

        val prefs = UserPreferences(app)
        prefs.setLanguage(AppLanguage.EN)

        val enSnapshot = LifeSpaceWidgetProvider.loadSnapshot(app)
        assertEquals("1/2 Tasks", enSnapshot.tasksSummary)
        assertEquals("0/1 Habits", enSnapshot.habitsSummary)
        assertEquals("1 Events", enSnapshot.eventsSummary)
        assertEquals(50, enSnapshot.progressPercent)
        assertEquals(listOf("• Review backlog"), enSnapshot.topPendingTasks)

        val remoteViews = LifeSpaceWidgetProvider.buildRemoteViews(app, enSnapshot)
        val inflated = remoteViews.apply(app, null)
        val tasksText = inflated.findViewById<TextView>(R.id.widget_tasks_summary).text.toString()
        val task1 = inflated.findViewById<TextView>(R.id.widget_task_1)
        val emptyView = inflated.findViewById<TextView>(R.id.widget_empty_text)
        val progressBar = inflated.findViewById<ProgressBar>(R.id.widget_progress_bar)

        assertEquals("1/2 Tasks", tasksText)
        assertEquals(View.VISIBLE, task1.visibility)
        assertEquals("• Review backlog", task1.text.toString())
        assertEquals(View.GONE, emptyView.visibility)
        assertEquals(50, progressBar.progress)

        prefs.setLanguage(AppLanguage.SO)
        val soSnapshot = LifeSpaceWidgetProvider.loadSnapshot(app)
        assertTrue(soSnapshot.tasksSummary.contains("Hawlood"))
        assertEquals("+ Hawl", soSnapshot.addTaskLabel)
    }
}
