package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.*
import com.example.data.preferences.UserPreferences
import com.example.data.repository.LifeSpaceRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var db: LifeSpaceDatabase
    private lateinit var repo: LifeSpaceRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, LifeSpaceDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = LifeSpaceRepository(db.lifeSpaceDao(), UserPreferences(context))
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun app_name_is_lifespace() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("LifeSpace", appName)
    }

    @Test
    fun offline_task_note_and_habit_persist_and_queue_sync() = runTest {
        val today = LocalDate.now().toEpochDay()
        val task = TaskEntity(id = "t1", title = "Write tests", priority = TaskPriority.HIGH.name)
        repo.saveTask(task, isNew = true)
        repo.toggleTaskComplete(task)

        val tasks = repo.tasks.first()
        assertEquals(1, tasks.size)
        assertEquals(TaskStatus.COMPLETED.name, tasks.first().status)

        val note = NoteEntity(id = "n1", title = "Architecture", content = "Offline first")
        repo.saveNote(note, isNew = true)
        assertEquals(1, repo.notes.first().size)

        val habit = HabitEntity(id = "h1", name = "Reading", targetPerDay = 1)
        repo.saveHabit(habit, isNew = true)
        repo.toggleHabitForDate(habit, today)
        assertEquals(1, repo.habitLogs.first().size)

        val queued = repo.syncQueue.first()
        assertTrue(queued.size >= 4)
    }
}
