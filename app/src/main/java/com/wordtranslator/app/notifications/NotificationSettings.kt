package com.wordtranslator.app.notifications

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "notification_settings")

data class ReminderPrefs(
    val enabled: Boolean = true
)

class NotificationSettingsStore(private val context: Context) {

    private object Keys {
        val ENABLED = booleanPreferencesKey("reminders_enabled")
    }

    val prefsFlow: Flow<ReminderPrefs> = context.dataStore.data.map { prefs ->
        ReminderPrefs(
            enabled = prefs[Keys.ENABLED] ?: true
        )
    }

    suspend fun setEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.ENABLED] = enabled }
    }
}
