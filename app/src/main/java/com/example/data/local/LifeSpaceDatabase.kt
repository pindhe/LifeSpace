package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        CategoryEntity::class,
        TaskEntity::class,
        NotebookEntity::class,
        NoteEntity::class,
        CalendarEventEntity::class,
        HabitEntity::class,
        HabitLogEntity::class,
        RecordingEntity::class,
        DocumentEntity::class,
        SyncQueueEntity::class,
    ],
    version = 1,
    exportSchema = false
)
abstract class LifeSpaceDatabase : RoomDatabase() {
    abstract fun lifeSpaceDao(): LifeSpaceDao

    companion object {
        @Volatile
        private var INSTANCE: LifeSpaceDatabase? = null

        fun getInstance(context: Context): LifeSpaceDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LifeSpaceDatabase::class.java,
                    "lifespace_offline.db"
                ).fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
