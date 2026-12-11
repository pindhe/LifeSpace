package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.security.MessageDigest

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "lifespace_prefs")

enum class ThemeMode { LIGHT, DARK, SYSTEM }
enum class AppLanguage(val code: String) { EN("en"), SO("so") }

data class UserSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val language: AppLanguage = AppLanguage.EN,
    val fullName: String = "Amina Hassan",
    val email: String = "amina@lifespace.app",
    val profilePhotoUri: String = "",
    val passwordHash: String = hashPassword("LifeSpace2026!"),
    val isLoggedIn: Boolean = true,
    val taskRemindersEnabled: Boolean = true,
    val eventRemindersEnabled: Boolean = true,
    val habitRemindersEnabled: Boolean = true,
    val dailyPlanReminderEnabled: Boolean = true,
    val hideArchivedNotes: Boolean = false,
    val autoSyncEnabled: Boolean = true,
    val backendBaseUrl: String = "http://10.0.2.2:8000",
    val accessToken: String = "",
    val refreshToken: String = "",
    val lastSyncEpochMs: Long = 0L
)

fun hashPassword(raw: String): String {
    val bytes = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray())
    return bytes.joinToString("") { "%02x".format(it) }
}

class UserPreferences(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE = stringPreferencesKey("language")
        val FULL_NAME = stringPreferencesKey("full_name")
        val EMAIL = stringPreferencesKey("email")
        val PHOTO_URI = stringPreferencesKey("profile_photo_uri")
        val PASSWORD_HASH = stringPreferencesKey("password_hash")
        val IS_LOGGED_IN = booleanPreferencesKey("is_logged_in")
        val TASK_REMINDERS = booleanPreferencesKey("task_reminders")
        val EVENT_REMINDERS = booleanPreferencesKey("event_reminders")
        val HABIT_REMINDERS = booleanPreferencesKey("habit_reminders")
        val DAILY_PLAN_REMINDER = booleanPreferencesKey("daily_plan_reminder")
        val HIDE_ARCHIVED_NOTES = booleanPreferencesKey("hide_archived_notes")
        val AUTO_SYNC = booleanPreferencesKey("auto_sync")
        val BACKEND_URL = stringPreferencesKey("backend_url")
        val ACCESS_TOKEN = stringPreferencesKey("access_token")
        val REFRESH_TOKEN = stringPreferencesKey("refresh_token")
        val LAST_SYNC = longPreferencesKey("last_sync")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.SYSTEM,
            language = prefs[Keys.LANGUAGE]?.let { code -> AppLanguage.entries.find { it.code == code } } ?: AppLanguage.EN,
            fullName = prefs[Keys.FULL_NAME] ?: "Amina Hassan",
            email = prefs[Keys.EMAIL] ?: "amina@lifespace.app",
            profilePhotoUri = prefs[Keys.PHOTO_URI] ?: "",
            passwordHash = prefs[Keys.PASSWORD_HASH] ?: hashPassword("LifeSpace2026!"),
            isLoggedIn = prefs[Keys.IS_LOGGED_IN] ?: true,
            taskRemindersEnabled = prefs[Keys.TASK_REMINDERS] ?: true,
            eventRemindersEnabled = prefs[Keys.EVENT_REMINDERS] ?: true,
            habitRemindersEnabled = prefs[Keys.HABIT_REMINDERS] ?: true,
            dailyPlanReminderEnabled = prefs[Keys.DAILY_PLAN_REMINDER] ?: true,
            hideArchivedNotes = prefs[Keys.HIDE_ARCHIVED_NOTES] ?: false,
            autoSyncEnabled = prefs[Keys.AUTO_SYNC] ?: true,
            backendBaseUrl = prefs[Keys.BACKEND_URL] ?: "http://10.0.2.2:8000",
            accessToken = prefs[Keys.ACCESS_TOKEN] ?: "",
            refreshToken = prefs[Keys.REFRESH_TOKEN] ?: "",
            lastSyncEpochMs = prefs[Keys.LAST_SYNC] ?: 0L
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun updateProfile(fullName: String, email: String, photoUri: String) {
        context.dataStore.edit {
            it[Keys.FULL_NAME] = fullName
            it[Keys.EMAIL] = email
            it[Keys.PHOTO_URI] = photoUri
        }
    }

    suspend fun updatePassword(newPassword: String) {
        context.dataStore.edit { it[Keys.PASSWORD_HASH] = hashPassword(newPassword) }
    }

    suspend fun setLoggedIn(loggedIn: Boolean) {
        context.dataStore.edit { it[Keys.IS_LOGGED_IN] = loggedIn }
    }

    suspend fun setNotificationPreferences(
        tasks: Boolean,
        events: Boolean,
        habits: Boolean,
        dailyPlan: Boolean
    ) {
        context.dataStore.edit {
            it[Keys.TASK_REMINDERS] = tasks
            it[Keys.EVENT_REMINDERS] = events
            it[Keys.HABIT_REMINDERS] = habits
            it[Keys.DAILY_PLAN_REMINDER] = dailyPlan
        }
    }

    suspend fun setHideArchivedNotes(hide: Boolean) {
        context.dataStore.edit { it[Keys.HIDE_ARCHIVED_NOTES] = hide }
    }

    suspend fun setSyncConfig(autoSync: Boolean, baseUrl: String) {
        context.dataStore.edit {
            it[Keys.AUTO_SYNC] = autoSync
            it[Keys.BACKEND_URL] = baseUrl.trim().trimEnd('/')
        }
    }

    suspend fun setTokens(access: String, refresh: String) {
        context.dataStore.edit {
            it[Keys.ACCESS_TOKEN] = access
            it[Keys.REFRESH_TOKEN] = refresh
        }
    }

    suspend fun setLastSync(timestampMs: Long) {
        context.dataStore.edit { it[Keys.LAST_SYNC] = timestampMs }
    }

    suspend fun resetAccount() {
        context.dataStore.edit {
            it[Keys.ACCESS_TOKEN] = ""
            it[Keys.REFRESH_TOKEN] = ""
            it[Keys.IS_LOGGED_IN] = false
            it[Keys.LAST_SYNC] = 0L
        }
    }
}
