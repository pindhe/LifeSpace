package com.example.data.repository

import com.example.data.local.*
import com.example.data.preferences.UserPreferences
import com.example.data.remote.*
import com.squareup.moshi.Types
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.time.LocalDate

sealed class SyncResult {
    data class Success(val pushedCount: Int) : SyncResult()
    data class OfflineQueued(val pendingCount: Int, val reason: String) : SyncResult()
}

class LifeSpaceRepository(
    private val dao: LifeSpaceDao,
    private val prefs: UserPreferences
) {
    private val moshi = SyncApiFactory.moshi
    private val subtaskListAdapter = moshi.adapter<List<SubtaskItem>>(
        Types.newParameterizedType(List::class.java, SubtaskItem::class.java)
    )
    private val checklistAdapter = moshi.adapter<List<ChecklistItem>>(
        Types.newParameterizedType(List::class.java, ChecklistItem::class.java)
    )

    val categories: Flow<List<CategoryEntity>> = dao.observeCategories()
    val tasks: Flow<List<TaskEntity>> = dao.observeTasks()
    val notebooks: Flow<List<NotebookEntity>> = dao.observeNotebooks()
    val notes: Flow<List<NoteEntity>> = dao.observeNotes()
    val events: Flow<List<CalendarEventEntity>> = dao.observeEvents()
    val habits: Flow<List<HabitEntity>> = dao.observeHabits()
    val habitLogs: Flow<List<HabitLogEntity>> = dao.observeHabitLogs()
    val recordings: Flow<List<RecordingEntity>> = dao.observeRecordings()
    val documents: Flow<List<DocumentEntity>> = dao.observeDocuments()
    val syncQueue: Flow<List<SyncQueueEntity>> = dao.observeSyncQueue()

    suspend fun ensureDefaultCategories() {
        if (dao.countCategories() == 0) {
            dao.insertCategories(
                listOf(
                    CategoryEntity(id = "cat_work", name = "Work", colorHex = "#2563EB"),
                    CategoryEntity(id = "cat_personal", name = "Personal", colorHex = "#0EA5E9"),
                    CategoryEntity(id = "cat_study", name = "Study", colorHex = "#8B5CF6"),
                    CategoryEntity(id = "cat_health", name = "Health", colorHex = "#10B981")
                )
            )
        }
    }

    fun parseSubtasks(json: String): List<SubtaskItem> =
        runCatching { subtaskListAdapter.fromJson(json) ?: emptyList() }.getOrDefault(emptyList())

    fun serializeSubtasks(items: List<SubtaskItem>): String =
        subtaskListAdapter.toJson(items)

    fun parseChecklist(json: String): List<ChecklistItem> =
        runCatching { checklistAdapter.fromJson(json) ?: emptyList() }.getOrDefault(emptyList())

    fun serializeChecklist(items: List<ChecklistItem>): String =
        checklistAdapter.toJson(items)

    // --- Tasks ---
    suspend fun saveTask(task: TaskEntity, isNew: Boolean) {
        val now = System.currentTimeMillis()
        val updated = task.copy(
            updatedAt = now,
            syncStatus = if (isNew) SyncStatus.PENDING_CREATE.name else SyncStatus.PENDING_UPDATE.name
        )
        dao.upsertTask(updated)
        enqueue("TASK", updated.id, if (isNew) "CREATE" else "UPDATE", updated.title)
    }

    suspend fun toggleTaskComplete(task: TaskEntity) {
        val now = System.currentTimeMillis()
        val isDone = task.status == TaskStatus.COMPLETED.name
        val nextStatus = if (isDone) TaskStatus.PENDING.name else TaskStatus.COMPLETED.name
        val updated = task.copy(
            status = nextStatus,
            completedAt = if (isDone) null else now,
            updatedAt = now,
            syncStatus = SyncStatus.PENDING_UPDATE.name
        )
        dao.upsertTask(updated)
        enqueue("TASK", updated.id, "UPDATE", updated.title)
    }

    suspend fun deleteTask(taskId: String) {
        dao.deleteTaskById(taskId)
        enqueue("TASK", taskId, "DELETE", "")
    }

    // --- Notebooks & Notes ---
    suspend fun saveNotebook(notebook: NotebookEntity) {
        dao.upsertNotebook(notebook.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteNotebook(id: String) {
        dao.deleteNotebookById(id)
    }

    suspend fun saveNote(note: NoteEntity, isNew: Boolean) {
        val now = System.currentTimeMillis()
        val updated = note.copy(
            updatedAt = now,
            syncStatus = if (isNew) SyncStatus.PENDING_CREATE.name else SyncStatus.PENDING_UPDATE.name
        )
        dao.upsertNote(updated)
        enqueue("NOTE", updated.id, if (isNew) "CREATE" else "UPDATE", updated.title)
    }

    suspend fun deleteNote(noteId: String) {
        dao.deleteNoteById(noteId)
        enqueue("NOTE", noteId, "DELETE", "")
    }

    // --- Calendar Events ---
    suspend fun saveEvent(event: CalendarEventEntity, isNew: Boolean) {
        val now = System.currentTimeMillis()
        val updated = event.copy(
            updatedAt = now,
            syncStatus = if (isNew) SyncStatus.PENDING_CREATE.name else SyncStatus.PENDING_UPDATE.name
        )
        dao.upsertEvent(updated)
        enqueue("EVENT", updated.id, if (isNew) "CREATE" else "UPDATE", updated.title)
    }

    suspend fun deleteEvent(eventId: String) {
        dao.deleteEventById(eventId)
        enqueue("EVENT", eventId, "DELETE", "")
    }

    // --- Habits ---
    suspend fun saveHabit(habit: HabitEntity, isNew: Boolean) {
        val now = System.currentTimeMillis()
        val updated = habit.copy(
            updatedAt = now,
            syncStatus = if (isNew) SyncStatus.PENDING_CREATE.name else SyncStatus.PENDING_UPDATE.name
        )
        dao.upsertHabit(updated)
        enqueue("HABIT", updated.id, if (isNew) "CREATE" else "UPDATE", updated.name)
    }

    suspend fun toggleHabitForDate(habit: HabitEntity, epochDay: Long) {
        val existing = dao.getHabitLogForDate(habit.id, epochDay)
        if (existing == null) {
            dao.upsertHabitLog(
                HabitLogEntity(
                    habitId = habit.id,
                    dateEpochDay = epochDay,
                    completedCount = 1
                )
            )
        } else if (existing.completedCount < habit.targetPerDay) {
            dao.upsertHabitLog(existing.copy(completedCount = existing.completedCount + 1))
        } else {
            dao.deleteHabitLogById(existing.id)
        }
    }

    suspend fun deleteHabit(habitId: String) {
        dao.deleteLogsForHabit(habitId)
        dao.deleteHabitById(habitId)
        enqueue("HABIT", habitId, "DELETE", "")
    }

    // --- Recordings & Documents ---
    suspend fun saveRecording(recording: RecordingEntity) {
        dao.upsertRecording(recording.copy(updatedAt = System.currentTimeMillis()))
        enqueue("RECORDING", recording.id, "CREATE", recording.title)
    }

    suspend fun deleteRecording(id: String) {
        dao.deleteRecordingById(id)
        enqueue("RECORDING", id, "DELETE", "")
    }

    suspend fun saveDocument(document: DocumentEntity) {
        dao.upsertDocument(document.copy(updatedAt = System.currentTimeMillis()))
        enqueue("DOCUMENT", document.id, "CREATE", document.name)
    }

    suspend fun deleteDocument(id: String) {
        dao.deleteDocumentById(id)
        enqueue("DOCUMENT", id, "DELETE", "")
    }

    private suspend fun enqueue(type: String, entityId: String, operation: String, payload: String) {
        dao.insertSyncQueueItem(
            SyncQueueEntity(
                entityType = type,
                entityId = entityId,
                operation = operation,
                payloadJson = payload
            )
        )
    }

    // --- Synchronization ---
    suspend fun syncWithBackend(): SyncResult {
        val settings = prefs.settingsFlow.first()
        val queue = dao.getAllSyncQueue()
        if (settings.accessToken.isBlank() || settings.backendBaseUrl.isBlank()) {
            return SyncResult.OfflineQueued(
                pendingCount = queue.size,
                reason = "Offline mode active (configure Django JWT server in Profile > Sync to push)"
            )
        }
        return try {
            val api = SyncApiFactory.create(settings.backendBaseUrl)
            val bearer = "Bearer ${settings.accessToken}"
            var pushed = 0
            val allTasks = dao.observeTasks().first()
            val allNotes = dao.observeNotes().first()
            val allEvents = dao.observeEvents().first()
            val allHabits = dao.observeHabits().first()

            for (item in queue) {
                val ok = when (item.entityType) {
                    "TASK" -> {
                        if (item.operation == "DELETE") {
                            api.deleteTask(bearer, item.entityId).isSuccessful
                        } else {
                            val t = allTasks.find { it.id == item.entityId }
                            if (t != null) {
                                val dto = RemoteTaskDto(t.id, t.title, t.description, t.priority, t.status, t.updatedAt)
                                val res = if (item.operation == "CREATE") api.createTask(bearer, dto) else api.updateTask(bearer, t.id, dto)
                                res.isSuccessful
                            } else true
                        }
                    }
                    "NOTE" -> {
                        if (item.operation == "DELETE") {
                            api.deleteNote(bearer, item.entityId).isSuccessful
                        } else {
                            val n = allNotes.find { it.id == item.entityId }
                            if (n != null) {
                                val dto = RemoteNoteDto(n.id, n.title, n.content, n.folderName, n.isPinned, n.isFavorite, n.isArchived, n.updatedAt)
                                val res = if (item.operation == "CREATE") api.createNote(bearer, dto) else api.updateNote(bearer, n.id, dto)
                                res.isSuccessful
                            } else true
                        }
                    }
                    "EVENT" -> {
                        if (item.operation == "DELETE") {
                            api.deleteEvent(bearer, item.entityId).isSuccessful
                        } else {
                            val e = allEvents.find { it.id == item.entityId }
                            if (e != null) {
                                api.createEvent(bearer, RemoteEventDto(e.id, e.title, e.description, e.dateEpochDay, e.startTimeMinutes, e.endTimeMinutes, e.updatedAt)).isSuccessful
                            } else true
                        }
                    }
                    "HABIT" -> {
                        if (item.operation == "DELETE") {
                            api.deleteHabit(bearer, item.entityId).isSuccessful
                        } else {
                            val h = allHabits.find { it.id == item.entityId }
                            if (h != null) {
                                api.createHabit(bearer, RemoteHabitDto(h.id, h.name, h.description, h.category, h.targetPerDay, h.updatedAt)).isSuccessful
                            } else true
                        }
                    }
                    else -> true
                }
                if (ok) {
                    dao.deleteSyncQueueItem(item.id)
                    pushed++
                }
            }
            prefs.setLastSync(System.currentTimeMillis())
            SyncResult.Success(pushed)
        } catch (e: Exception) {
            SyncResult.OfflineQueued(
                pendingCount = queue.size,
                reason = e.localizedMessage ?: "Network unreachable"
            )
        }
    }

    suspend fun clearAllUserData() {
        dao.clearHabitLogs()
        dao.clearHabits()
        dao.clearEvents()
        dao.clearNotes()
        dao.clearNotebooks()
        dao.clearTasks()
        dao.clearRecordings()
        dao.clearDocuments()
        dao.clearSyncQueue()
        prefs.resetAccount()
    }

    suspend fun seedStarterProductivityItems() {
        val today = LocalDate.now().toEpochDay()
        saveTask(
            TaskEntity(
                title = "Plan weekly priorities",
                description = "Review sprint goals and block focused deep-work sessions.",
                priority = TaskPriority.HIGH.name,
                status = TaskStatus.IN_PROGRESS.name,
                dueDateEpochDay = today,
                startTimeLabel = "09:00",
                deadlineLabel = "10:30",
                categoryName = "Work",
                tagsCsv = "planning,focus",
                subtasksJson = serializeSubtasks(
                    listOf(
                        SubtaskItem(title = "Review open milestones", isDone = true),
                        SubtaskItem(title = "Block 2-hour deep work", isDone = false)
                    )
                )
            ),
            isNew = true
        )
        saveTask(
            TaskEntity(
                title = "Evening 20-minute reading",
                description = "Read two chapters before sleep.",
                priority = TaskPriority.MEDIUM.name,
                status = TaskStatus.COMPLETED.name,
                dueDateEpochDay = today,
                categoryName = "Personal",
                completedAt = System.currentTimeMillis()
            ),
            isNew = true
        )
        saveNote(
            NoteEntity(
                title = "Project Architecture Ideas",
                content = "• Keep offline SQLite database as single source of truth.\n• Synchronize queued changes automatically when online.\n• Maintain calm, clear visual hierarchy.",
                folderName = "Work",
                tagsCsv = "architecture,notes",
                isPinned = true
            ),
            isNew = true
        )
        saveEvent(
            CalendarEventEntity(
                title = "Deep Work Focus Block",
                description = "Distraction-free morning session",
                dateEpochDay = today,
                startTimeMinutes = 9 * 60 + 30,
                endTimeMinutes = 11 * 60
            ),
            isNew = true
        )
        val habit = HabitEntity(
            name = "Drink 2L Water",
            description = "Stay hydrated throughout the day",
            category = "Health",
            targetPerDay = 4
        )
        saveHabit(habit, isNew = true)
        toggleHabitForDate(habit, today)
        val studyHabit = HabitEntity(
            name = "Learning Programming",
            description = "30 minutes of focused practice",
            category = "Study",
            targetPerDay = 1
        )
        saveHabit(studyHabit, isNew = true)
        toggleHabitForDate(studyHabit, today)
    }
}
