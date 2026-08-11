package com.wordtranslator.app.notifications

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Calendar

private val Context.wordReminderDataStore by preferencesDataStore(name = "word_reminders")

data class WordReminderConfig(
    val enabled: Boolean = true,
    val hour: Int = 0,
    val minute: Int = 0
)

/**
 * Stores per-word reminder settings (keyed by lowercase word) so each saved word
 * can be reminded at the time it was translated and toggled on/off independently.
 */
class WordReminderStore(private val context: Context) {

    private val WordsKey = stringSetPreferencesKey("words")

    private fun enabledKey(word: String) = booleanPreferencesKey("word_${word}_enabled")
    private fun hourKey(word: String) = intPreferencesKey("word_${word}_hour")
    private fun minuteKey(word: String) = intPreferencesKey("word_${word}_minute")

    val prefsFlow: Flow<Map<String, WordReminderConfig>> =
        context.wordReminderDataStore.data.map { prefs ->
            val words = prefs[WordsKey].orEmpty()
            words.associate { word ->
                val hour = prefs[hourKey(word)] ?: 0
                val minute = prefs[minuteKey(word)] ?: 0
                val enabled = prefs[enabledKey(word)] ?: true
                word to WordReminderConfig(enabled = enabled, hour = hour, minute = minute)
            }
        }

    suspend fun saveForWord(word: String, hour: Int, minute: Int, enabled: Boolean = true) {
        context.wordReminderDataStore.edit { prefs ->
            prefs[WordsKey] = prefs[WordsKey].orEmpty() + word
            prefs[enabledKey(word)] = enabled
            prefs[hourKey(word)] = hour
            prefs[minuteKey(word)] = minute
        }
    }

    suspend fun setEnabled(word: String, enabled: Boolean) {
        context.wordReminderDataStore.edit { prefs ->
            val isNew = word !in prefs[WordsKey].orEmpty()
            prefs[WordsKey] = prefs[WordsKey].orEmpty() + word
            if (isNew) {
                val now = Calendar.getInstance()
                prefs[hourKey(word)] = now.get(Calendar.HOUR_OF_DAY)
                prefs[minuteKey(word)] = now.get(Calendar.MINUTE)
            }
            prefs[enabledKey(word)] = enabled
        }
    }

    suspend fun removeWord(word: String) {
        context.wordReminderDataStore.edit { prefs ->
            val updated = prefs[WordsKey].orEmpty() - word
            if (updated.isEmpty()) prefs.remove(WordsKey) else prefs[WordsKey] = updated
            prefs.remove(enabledKey(word))
            prefs.remove(hourKey(word))
            prefs.remove(minuteKey(word))
        }
    }
}
