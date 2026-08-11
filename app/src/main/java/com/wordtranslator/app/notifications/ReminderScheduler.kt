package com.wordtranslator.app.notifications

import android.content.Context
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.wordtranslator.app.data.WordEntry
import java.util.Calendar
import java.util.concurrent.TimeUnit

object ReminderScheduler {

    private const val DAYS_TO_REMIND = 7

    /** Schedules one notification per day for the next 7 days for a newly saved word. */
    fun scheduleForWord(context: Context, word: WordEntry, hour: Int, minute: Int) {
        val workManager = WorkManager.getInstance(context)
        val translationsText = word.translations.joinToString(", ")
        val wordTag = tagForWord(word.word)

        for (dayOffset in 1..DAYS_TO_REMIND) {
            val delay = delayMillisFor(dayOffset, hour, minute)

            val data = Data.Builder()
                .putString(ReminderWorker.KEY_WORD, word.word)
                .putString(ReminderWorker.KEY_TRANSLATIONS, translationsText)
                .putInt(ReminderWorker.KEY_DAY_INDEX, dayOffset)
                .build()

            val request = OneTimeWorkRequestBuilder<ReminderWorker>()
                .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                .setInputData(data)
                .addTag(REMINDER_TAG)
                .addTag(wordTag)
                .build()

            val uniqueName = "reminder_${word.word}_day$dayOffset"
            workManager.enqueueUniqueWork(uniqueName, ExistingWorkPolicy.REPLACE, request)
        }
    }

    /** Cancels all pending reminders for a single word. */
    fun cancelForWord(context: Context, word: String) {
        WorkManager.getInstance(context).cancelAllWorkByTag(tagForWord(word))
    }

    /** Cancels all pending reminders (used when the user disables notifications). */
    fun cancelAll(context: Context) {
        WorkManager.getInstance(context).cancelAllWorkByTag(REMINDER_TAG)
    }

    private fun tagForWord(word: String) = "${REMINDER_TAG}_${word.lowercase()}"

    private fun delayMillisFor(dayOffset: Int, hour: Int, minute: Int): Long {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, dayOffset)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return (target.timeInMillis - now.timeInMillis).coerceAtLeast(60_000L)
    }

    const val REMINDER_TAG = "word_reminder"
}
