package com.example.viewmodel

import android.app.Application
import android.net.Uri
import android.util.Patterns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.LifeSpaceApp
import com.example.data.local.*
import com.example.data.preferences.AppLanguage
import com.example.data.preferences.ThemeMode
import com.example.data.preferences.UserSettings
import com.example.data.preferences.hashPassword
import com.example.data.remote.LoginRequest
import com.example.data.remote.RegisterRequest
import com.example.data.remote.SyncApiFactory
import com.example.data.repository.SyncResult
import com.example.files.DocumentImportResult
import com.example.media.PlaybackState
import com.example.media.RecorderState
import com.example.notifications.ReminderScheduler
import com.example.widget.LifeSpaceWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.UUID

enum class TaskSortOption { UPDATED, PRIORITY, DUE_DATE }

class LifeSpaceViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as LifeSpaceApp
    private val repo = app.repository
    private val prefs = app.preferences
    private val audio = app.audioController
    private val docs = app.documentManager

    val settings: StateFlow<UserSettings> = prefs.settingsFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), UserSettings()
    )

    val categories: StateFlow<List<CategoryEntity>> = repo.categories.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val tasks: StateFlow<List<TaskEntity>> = repo.tasks.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val notebooks: StateFlow<List<NotebookEntity>> = repo.notebooks.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val notes: StateFlow<List<NoteEntity>> = repo.notes.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val events: StateFlow<List<CalendarEventEntity>> = repo.events.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val habits: StateFlow<List<HabitEntity>> = repo.habits.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val habitLogs: StateFlow<List<HabitLogEntity>> = repo.habitLogs.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val recordings: StateFlow<List<RecordingEntity>> = repo.recordings.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val documents: StateFlow<List<DocumentEntity>> = repo.documents.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val syncQueue: StateFlow<List<SyncQueueEntity>> = repo.syncQueue.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val recorderState: StateFlow<RecorderState> = audio.recorderState
    val playbackState: StateFlow<PlaybackState> = audio.playbackState

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun showBanner(message: String) {
        _statusBanner.value = message
    }

    // Helper parsers
    fun parseSubtasks(json: String): List<SubtaskItem> = repo.parseSubtasks(json)
    fun serializeSubtasks(items: List<SubtaskItem>): String = repo.serializeSubtasks(items)
    fun parseChecklist(json: String): List<ChecklistItem> = repo.parseChecklist(json)
    fun serializeChecklist(items: List<ChecklistItem>): String = repo.serializeChecklist(items)

    // --- Tasks ---
    fun saveTask(task: TaskEntity, isNew: Boolean) {
        viewModelScope.launch {
            repo.saveTask(task, isNew)
            if (settings.value.taskRemindersEnabled && task.dueDateEpochDay != null && task.status != TaskStatus.COMPLETED.name) {
                val triggerAt = System.currentTimeMillis() + 60_000L * task.reminderMinutesBefore.coerceAtLeast(1)
                ReminderScheduler.scheduleReminder(
                    app,
                    task.id,
                    triggerAt,
                    "LifeSpace Task: ${task.title}",
                    task.description.ifBlank { task.categoryName }
                )
            }
            LifeSpaceWidgetProvider.updateAllWidgets(app)
        }
    }

    fun toggleTaskComplete(task: TaskEntity) {
        viewModelScope.launch {
            repo.toggleTaskComplete(task)
            LifeSpaceWidgetProvider.updateAllWidgets(app)
        }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            repo.deleteTask(taskId)
            LifeSpaceWidgetProvider.updateAllWidgets(app)
        }
    }

    // --- Notes & Notebooks ---
    fun saveNotebook(title: String, folderName: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repo.saveNotebook(NotebookEntity(title = title.trim(), folderName = folderName.ifBlank { "General" }))
        }
    }

    fun saveNote(note: NoteEntity, isNew: Boolean) {
        viewModelScope.launch { repo.saveNote(note, isNew) }
    }

    fun deleteNote(noteId: String) {
        viewModelScope.launch { repo.deleteNote(noteId) }
    }

    // --- Calendar Events ---
    fun saveEvent(event: CalendarEventEntity, isNew: Boolean) {
        viewModelScope.launch {
            repo.saveEvent(event, isNew)
            if (settings.value.eventRemindersEnabled) {
                val triggerAt = System.currentTimeMillis() + 60_000L * event.reminderMinutesBefore.coerceAtLeast(1)
                ReminderScheduler.scheduleReminder(
                    app,
                    event.id,
                    triggerAt,
                    "Event: ${event.title}",
                    event.description.ifBlank { "Scheduled on your LifeSpace calendar" }
                )
            }
            LifeSpaceWidgetProvider.updateAllWidgets(app)
        }
    }

    fun deleteEvent(eventId: String) {
        viewModelScope.launch {
            repo.deleteEvent(eventId)
            LifeSpaceWidgetProvider.updateAllWidgets(app)
        }
    }

    // --- Habits ---
    fun saveHabit(habit: HabitEntity, isNew: Boolean) {
        viewModelScope.launch {
            repo.saveHabit(habit, isNew)
            LifeSpaceWidgetProvider.updateAllWidgets(app)
        }
    }

    fun toggleHabitForDate(habit: HabitEntity, epochDay: Long = LocalDate.now().toEpochDay()) {
        viewModelScope.launch {
            repo.toggleHabitForDate(habit, epochDay)
            LifeSpaceWidgetProvider.updateAllWidgets(app)
        }
    }

    fun deleteHabit(habitId: String) {
        viewModelScope.launch {
            repo.deleteHabit(habitId)
            LifeSpaceWidgetProvider.updateAllWidgets(app)
        }
    }

    fun computeHabitStreak(habitId: String, logs: List<HabitLogEntity>, targetPerDay: Int): Int {
        val completedDays = logs
            .filter { it.habitId == habitId && it.completedCount >= targetPerDay }
            .map { it.dateEpochDay }
            .toSet()
        if (completedDays.isEmpty()) return 0
        var cursor = LocalDate.now().toEpochDay()
        if (cursor !in completedDays) cursor -= 1
        var streak = 0
        while (cursor in completedDays) {
            streak++
            cursor -= 1
        }
        return streak
    }

    // --- Voice Recording ---
    fun startAudioRecording(): Boolean = audio.startRecording().isSuccess
    fun pauseAudioRecording() = audio.pauseRecording()
    fun resumeAudioRecording() = audio.resumeRecording()
    fun getRecordingElapsedMs(): Long = audio.getCurrentElapsedMs()
    fun getRecordingAmplitude(): Int = audio.getMaxAmplitude()

    fun stopAndSaveRecording(titlePrefix: String = "Voice Memo") {
        val result = audio.stopRecording() ?: return
        val (path, durationMs) = result
        viewModelScope.launch {
            val count = recordings.value.size + 1
            repo.saveRecording(
                RecordingEntity(
                    title = "$titlePrefix #$count",
                    filePath = path,
                    durationMs = durationMs
                )
            )
        }
    }

    fun toggleAudioPlayback(recording: RecordingEntity) {
        audio.togglePlayback(recording.id, recording.filePath)
    }

    fun refreshPlaybackProgress() {
        audio.refreshPlaybackPosition()
    }

    fun renameRecording(recording: RecordingEntity, newTitle: String) {
        if (newTitle.isBlank()) return
        viewModelScope.launch {
            repo.saveRecording(recording.copy(title = newTitle.trim()))
        }
    }

    fun deleteRecording(recording: RecordingEntity) {
        audio.deleteFile(recording.filePath)
        viewModelScope.launch { repo.deleteRecording(recording.id) }
    }

    // --- Documents ---
    fun importDocument(uri: Uri, folderName: String = "Documents", errorMessages: Map<String, String>) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                docs.importFromUri(uri, folderName)
            }
            when (result) {
                is DocumentImportResult.Success -> repo.saveDocument(result.document)
                is DocumentImportResult.ValidationError -> {
                    _statusBanner.value = errorMessages[result.reasonKey] ?: result.reasonKey
                }
            }
        }
    }

    fun renameDocument(document: DocumentEntity, newName: String) {
        if (newName.isBlank()) return
        viewModelScope.launch { repo.saveDocument(document.copy(name = newName.trim())) }
    }

    fun deleteDocument(document: DocumentEntity) {
        docs.deleteLocalFile(document.localPath)
        viewModelScope.launch { repo.deleteDocument(document.id) }
    }

    fun readDocumentTextPreview(document: DocumentEntity): String? = docs.readTextPreview(document)
    fun openDocumentExternally(document: DocumentEntity): Boolean = docs.openExternally(document)

    // --- Settings, Account & Sync ---
    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefs.setThemeMode(mode) }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            prefs.setLanguage(language)
            LifeSpaceWidgetProvider.updateAllWidgets(app)
        }
    }

    fun updateProfile(fullName: String, email: String, photoUri: String, invalidEmailMsg: String, savedMsg: String): Boolean {
        if (fullName.isBlank() || !Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) {
            _statusBanner.value = invalidEmailMsg
            return false
        }
        viewModelScope.launch {
            prefs.updateProfile(fullName.trim(), email.trim(), photoUri)
            _statusBanner.value = savedMsg
        }
        return true
    }

    fun changePassword(current: String, next: String, errorMsg: String, successMsg: String): Boolean {
        if (hashPassword(current) != settings.value.passwordHash || next.length < 6) {
            _statusBanner.value = errorMsg
            return false
        }
        viewModelScope.launch {
            prefs.updatePassword(next)
            _statusBanner.value = successMsg
        }
        return true
    }

    fun updateNotificationPrefs(tasks: Boolean, events: Boolean, habits: Boolean, dailyPlan: Boolean) {
        viewModelScope.launch {
            prefs.setNotificationPreferences(tasks, events, habits, dailyPlan)
        }
    }

    fun setHideArchivedNotes(hide: Boolean) {
        viewModelScope.launch { prefs.setHideArchivedNotes(hide) }
    }

    fun updateSyncConfig(autoSync: Boolean, baseUrl: String) {
        viewModelScope.launch { prefs.setSyncConfig(autoSync, baseUrl) }
    }

    fun signInRemoteOrLocal(email: String, password: String, fullNameIfRegister: String? = null) {
        viewModelScope.launch {
            val currentSettings = settings.value
            val baseUrl = currentSettings.backendBaseUrl
            if (baseUrl.isNotBlank()) {
                val remoteResult = withContext(Dispatchers.IO) {
                    runCatching {
                        val api = SyncApiFactory.create(baseUrl)
                        if (fullNameIfRegister != null) {
                            api.register(RegisterRequest(fullNameIfRegister, email, password))
                        } else {
                            api.login(LoginRequest(email, password))
                        }
                    }.getOrNull()
                }
                if (remoteResult != null && remoteResult.isSuccessful && remoteResult.body() != null) {
                    val tokens = remoteResult.body()!!
                    prefs.setTokens(tokens.access, tokens.refresh)
                }
            }
            if (fullNameIfRegister != null) {
                prefs.updateProfile(fullNameIfRegister, email, currentSettings.profilePhotoUri)
                prefs.updatePassword(password)
            }
            prefs.setLoggedIn(true)
        }
    }

    fun logout() {
        viewModelScope.launch {
            prefs.setTokens("", "")
            prefs.setLoggedIn(false)
        }
    }

    fun deleteWorkspaceAndAccount() {
        viewModelScope.launch {
            repo.clearAllUserData()
            LifeSpaceWidgetProvider.updateAllWidgets(app)
        }
    }

    fun syncNow() {
        viewModelScope.launch {
            when (val res = repo.syncWithBackend()) {
                is SyncResult.Success -> _statusBanner.value = "Synced ${res.pushedCount} items with Django API"
                is SyncResult.OfflineQueued -> _statusBanner.value = "${res.pendingCount} queued — ${res.reason}"
            }
        }
    }

    fun loadStarterWorkspace() {
        viewModelScope.launch {
            repo.seedStarterProductivityItems()
            LifeSpaceWidgetProvider.updateAllWidgets(app)
        }
    }

    fun newId(): String = UUID.randomUUID().toString()
}
