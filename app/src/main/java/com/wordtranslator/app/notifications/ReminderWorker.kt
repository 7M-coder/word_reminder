package com.wordtranslator.app.notifications

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.wordtranslator.app.MainActivity
import com.wordtranslator.app.R
import com.wordtranslator.app.WordTranslatorApp
import kotlinx.coroutines.flow.first

class ReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    companion object {
        const val KEY_WORD = "word"
        const val KEY_TRANSLATIONS = "translations"
        const val KEY_DAY_INDEX = "day_index"
    }

    override suspend fun doWork(): Result {
        val word = inputData.getString(KEY_WORD) ?: return Result.failure()
        val translations = inputData.getString(KEY_TRANSLATIONS) ?: ""
        val dayIndex = inputData.getInt(KEY_DAY_INDEX, 0)

        val context = applicationContext

        if (!shouldShow(context, word)) return Result.success()

        showNotification(context, word, translations, dayIndex)
        return Result.success()
    }

    /** Skips the notification if reminders are globally off or this word is toggled off. */
    private suspend fun shouldShow(context: Context, word: String): Boolean {
        if (!NotificationSettingsStore(context).prefsFlow.first().enabled) return false
        val config = WordReminderStore(context).prefsFlow.first()[word]
        return config?.enabled != false
    }

    private fun showNotification(context: Context, word: String, translations: String, dayIndex: Int) {
        if (ActivityCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val intent = android.content.Intent(context, MainActivity::class.java).apply {
            flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            word.hashCode() + dayIndex,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(context, WordTranslatorApp.REMINDER_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Remember: $word")
            .setContentText(translations)
            .setStyle(NotificationCompat.BigTextStyle().bigText(translations))
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        NotificationManagerCompat.from(context)
            .notify(word.hashCode() + dayIndex, notification)
    }
}
