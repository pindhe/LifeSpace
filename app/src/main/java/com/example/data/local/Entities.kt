package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.squareup.moshi.JsonClass
import java.util.UUID

enum class TaskPriority { LOW, MEDIUM, HIGH, URGENT }
enum class TaskStatus { PENDING, IN_PROGRESS, COMPLETED, CANCELLED }
enum class RecurrenceType { NONE, DAILY, WEEKLY, MONTHLY }
enum class NoteType { TEXT, CHECKLIST }
enum class SyncStatus { SYNCED, PENDING_CREATE, PENDING_UPDATE, PENDING_DELETE }

@JsonClass(generateAdapter = true)
data class SubtaskItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val isDone: Boolean = false
)

@JsonClass(generateAdapter = true)
data class ChecklistItem(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val isChecked: Boolean = false
)

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val colorHex: String = "#2563EB",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val description: String = "",
    val priority: String = TaskPriority.MEDIUM.name,
    val status: String = TaskStatus.PENDING.name,
    val dueDateEpochDay: Long? = null,
    val startTimeLabel: String = "",
    val deadlineLabel: String = "",
    val recurrence: String = RecurrenceType.NONE.name,
    val categoryName: String = "Personal",
    val tagsCsv: String = "",
    val subtasksJson: String = "[]",
    val reminderMinutesBefore: Int = 15,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null,
    val syncStatus: String = SyncStatus.PENDING_CREATE.name
)

@Entity(tableName = "notebooks")
data class NotebookEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val folderName: String = "General",
    val colorHex: String = "#2563EB",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: String = SyncStatus.PENDING_CREATE.name
)

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val notebookId: String? = null,
    val folderName: String = "General",
    val title: String,
    val content: String = "",
    val noteType: String = NoteType.TEXT.name,
    val checklistJson: String = "[]",
    val tagsCsv: String = "",
    val attachmentUrisCsv: String = "",
    val linkedRecordingId: String? = null,
    val isPinned: Boolean = false,
    val isFavorite: Boolean = false,
    val isArchived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: String = SyncStatus.PENDING_CREATE.name
)

@Entity(tableName = "calendar_events")
data class CalendarEventEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val description: String = "",
    val dateEpochDay: Long,
    val startTimeMinutes: Int = 9 * 60,
    val endTimeMinutes: Int = 10 * 60,
    val linkedTaskId: String? = null,
    val reminderMinutesBefore: Int = 15,
    val colorHex: String = "#2563EB",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: String = SyncStatus.PENDING_CREATE.name
)

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val description: String = "",
    val category: String = "Health",
    val scheduleDaysCsv: String = "1,2,3,4,5,6,7",
    val targetPerDay: Int = 1,
    val colorHex: String = "#2563EB",
    val reminderTimeLabel: String = "08:00",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: String = SyncStatus.PENDING_CREATE.name
)

@Entity(tableName = "habit_logs")
data class HabitLogEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val habitId: String,
    val dateEpochDay: Long,
    val completedCount: Int = 1,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "recordings")
data class RecordingEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val filePath: String,
    val durationMs: Long = 0L,
    val folderName: String = "Voice Memos",
    val linkedNoteId: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: String = SyncStatus.PENDING_CREATE.name
)

@Entity(tableName = "documents")
data class DocumentEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val mimeType: String,
    val sizeBytes: Long,
    val localPath: String,
    val folderName: String = "Documents",
    val linkedNoteId: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: String = SyncStatus.PENDING_CREATE.name
)

@Entity(tableName = "sync_queue")
data class SyncQueueEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val entityType: String,
    val entityId: String,
    val operation: String,
    val payloadJson: String,
    val errorMessage: String? = null,
    val retryCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)
