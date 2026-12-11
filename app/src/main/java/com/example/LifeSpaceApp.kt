package com.example

import android.app.Application
import com.example.data.local.LifeSpaceDatabase
import com.example.data.preferences.UserPreferences
import com.example.data.repository.LifeSpaceRepository
import com.example.files.DocumentStorageManager
import com.example.media.VoiceAudioController
import com.example.notifications.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class LifeSpaceApp : Application() {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var database: LifeSpaceDatabase
        private set
    lateinit var preferences: UserPreferences
        private set
    lateinit var repository: LifeSpaceRepository
        private set
    lateinit var audioController: VoiceAudioController
        private set
    lateinit var documentManager: DocumentStorageManager
        private set

    override fun onCreate() {
        super.onCreate()
        database = LifeSpaceDatabase.getInstance(this)
        preferences = UserPreferences(this)
        repository = LifeSpaceRepository(database.lifeSpaceDao(), preferences)
        audioController = VoiceAudioController(this)
        documentManager = DocumentStorageManager(this)
        ReminderScheduler.ensureChannel(this)

        appScope.launch {
            repository.ensureDefaultCategories()
        }
    }
}
