package com.wordtranslator.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.wordtranslator.app.data.TranslationResult
import com.wordtranslator.app.data.WordEntry
import com.wordtranslator.app.data.WordRepository
import com.wordtranslator.app.notifications.NotificationSettingsStore
import com.wordtranslator.app.notifications.ReminderPrefs
import com.wordtranslator.app.notifications.ReminderScheduler
import com.wordtranslator.app.notifications.WordReminderConfig
import com.wordtranslator.app.notifications.WordReminderStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Calendar

sealed class InputUiState {
    data object Idle : InputUiState()
    data object Loading : InputUiState()
    data class Result(val entry: WordEntry, val fromCache: Boolean) : InputUiState()
    data class Error(val message: String) : InputUiState()
}

class WordViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = WordRepository()
    private val settingsStore = NotificationSettingsStore(application)
    private val wordReminderStore = WordReminderStore(application)

    private val _inputState = MutableStateFlow<InputUiState>(InputUiState.Idle)
    val inputState: StateFlow<InputUiState> = _inputState.asStateFlow()

    private val _savedWords = MutableStateFlow<List<WordEntry>>(emptyList())
    val savedWords: StateFlow<List<WordEntry>> = _savedWords.asStateFlow()

    private val _isLoadingList = MutableStateFlow(false)
    val isLoadingList: StateFlow<Boolean> = _isLoadingList.asStateFlow()

    private val _reminderPrefs = MutableStateFlow(ReminderPrefs())
    val reminderPrefs: StateFlow<ReminderPrefs> = _reminderPrefs.asStateFlow()

    private val _wordReminders = MutableStateFlow<Map<String, WordReminderConfig>>(emptyMap())
    val wordReminders: StateFlow<Map<String, WordReminderConfig>> = _wordReminders.asStateFlow()

    init {
        viewModelScope.launch {
            settingsStore.prefsFlow.collect { prefs ->
                _reminderPrefs.value = prefs
            }
        }
        viewModelScope.launch {
            wordReminderStore.prefsFlow.collect { configs ->
                _wordReminders.value = configs
            }
        }
    }

    fun translateWord(word: String) {
        viewModelScope.launch {
            _inputState.value = InputUiState.Loading
            when (val result = repository.translate(word)) {
                is TranslationResult.Success -> {
                    _inputState.value = InputUiState.Result(result.entry, result.fromCache)
                    if (!result.fromCache) {
                        val now = Calendar.getInstance()
                        val hour = now.get(Calendar.HOUR_OF_DAY)
                        val minute = now.get(Calendar.MINUTE)
                        wordReminderStore.saveForWord(result.entry.word, hour, minute)
                        if (_reminderPrefs.value.enabled) {
                            ReminderScheduler.scheduleForWord(getApplication(), result.entry, hour, minute)
                        }
                    }
                    refreshSavedWords()
                }
                is TranslationResult.Error -> {
                    _inputState.value = InputUiState.Error(result.message)
                }
            }
        }
    }

    fun resetInputState() {
        _inputState.value = InputUiState.Idle
    }

    fun refreshSavedWords() {
        viewModelScope.launch {
            _isLoadingList.value = true
            _savedWords.value = repository.listSavedWords()
            _isLoadingList.value = false
        }
    }

    fun setWordRemindersEnabled(word: String, enabled: Boolean) {
        viewModelScope.launch {
            wordReminderStore.setEnabled(word, enabled)
            if (enabled) {
                if (_reminderPrefs.value.enabled) {
                    val entry = _savedWords.value.firstOrNull { it.word == word } ?: return@launch
                    val config = _wordReminders.value[word]
                    val hour = config?.hour ?: Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                    val minute = config?.minute ?: Calendar.getInstance().get(Calendar.MINUTE)
                    ReminderScheduler.scheduleForWord(getApplication(), entry, hour, minute)
                }
            } else {
                ReminderScheduler.cancelForWord(getApplication(), word)
            }
        }
    }

    fun deleteWord(entry: WordEntry) {
        viewModelScope.launch {
            entry.id?.let { repository.deleteWord(it) }
            ReminderScheduler.cancelForWord(getApplication(), entry.word)
            wordReminderStore.removeWord(entry.word)
            refreshSavedWords()
        }
    }

    fun setRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsStore.setEnabled(enabled)
            if (enabled) {
                rescheduleAllEnabledWords()
            } else {
                ReminderScheduler.cancelAll(getApplication())
            }
        }
    }

    private suspend fun rescheduleAllEnabledWords() {
        val words = repository.listSavedWords()
        _savedWords.value = words
        words.forEach { entry ->
            val config = _wordReminders.value[entry.word]
            if (config?.enabled != false) {
                val hour = config?.hour ?: Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                val minute = config?.minute ?: Calendar.getInstance().get(Calendar.MINUTE)
                ReminderScheduler.scheduleForWord(getApplication(), entry, hour, minute)
            }
        }
    }
}
