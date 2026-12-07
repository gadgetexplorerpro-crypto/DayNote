package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.*
import com.example.MainActivity
import com.example.R
import com.example.data.local.entity.ReminderEntity
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

class ReminderWorker(
    private val appContext: Context,
    workerParams: WorkerParameters
) : Worker(appContext, workerParams) {

    override fun doWork(): Result {
        val reminderId = inputData.getLong(KEY_REMINDER_ID, 0L)
        val title = inputData.getString(KEY_TITLE) ?: "DayNote Reminder"
        val category = inputData.getString(KEY_CATEGORY) ?: "Journal"
        val recurrence = inputData.getString(KEY_RECURRENCE) ?: "ONCE"
        val hour = inputData.getInt(KEY_HOUR, 20)
        val minute = inputData.getInt(KEY_MINUTE, 0)

        ReminderScheduler.ensureChannel(appContext)

        val canNotify = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        if (canNotify) {
            val openIntent = Intent(appContext, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                appContext,
                reminderId.toInt(),
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            // Privacy-first notification: never displays private journal entry contents
            val notification = NotificationCompat.Builder(appContext, ReminderScheduler.CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText("$category • Open DayNote when you're ready for a quiet moment.")
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()

            runCatching {
                NotificationManagerCompat.from(appContext).notify(reminderId.toInt() + 1000, notification)
            }
        }

        // Reschedule recurring reminders cleanly without duplicates
        if (recurrence != "ONCE" && reminderId > 0L) {
            val nextDelayMinutes = when (recurrence) {
                "DAILY" -> 24L * 60L
                "WEEKLY" -> 7L * 24L * 60L
                "MONTHLY" -> 30L * 24L * 60L
                else -> 0L
            }
            if (nextDelayMinutes > 0L) {
                ReminderScheduler.scheduleRaw(
                    context = appContext,
                    reminderId = reminderId,
                    title = title,
                    category = category,
                    recurrence = recurrence,
                    hour = hour,
                    minute = minute,
                    delayMillis = TimeUnit.MINUTES.toMillis(nextDelayMinutes)
                )
            }
        }

        return Result.success()
    }

    companion object {
        const val KEY_REMINDER_ID = "reminder_id"
        const val KEY_TITLE = "title"
        const val KEY_CATEGORY = "category"
        const val KEY_RECURRENCE = "recurrence"
        const val KEY_HOUR = "hour"
        const val KEY_MINUTE = "minute"
    }
}

object ReminderScheduler {
    const val CHANNEL_ID = "daynote_reminders_channel"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "DayNote Reminders",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Gentle reminders for journaling, gratitude, habits, and personal events."
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    fun scheduleReminder(context: Context, reminder: ReminderEntity) {
        if (!reminder.isEnabled || reminder.isCompleted) {
            cancelReminder(context, reminder.id)
            return
        }
        ensureChannel(context)
        val now = LocalDateTime.now()
        val targetDate = reminder.triggerDateEpochDay?.let { LocalDate.ofEpochDay(it) } ?: LocalDate.now()
        var trigger = LocalDateTime.of(targetDate, LocalTime.of(reminder.hour.coerceIn(0, 23), reminder.minute.coerceIn(0, 59)))
        if (!trigger.isAfter(now)) {
            trigger = when (reminder.recurrence) {
                "WEEKLY" -> trigger.plusWeeks(1)
                "MONTHLY" -> trigger.plusMonths(1)
                else -> now.toLocalDate().plusDays(1).atTime(reminder.hour.coerceIn(0, 23), reminder.minute.coerceIn(0, 59))
            }
        }
        val delayMillis = Duration.between(now, trigger).toMillis().coerceAtLeast(60_000L)
        scheduleRaw(
            context = context,
            reminderId = reminder.id,
            title = reminder.title,
            category = reminder.category,
            recurrence = reminder.recurrence,
            hour = reminder.hour,
            minute = reminder.minute,
            delayMillis = delayMillis
        )
    }

    fun scheduleRaw(
        context: Context,
        reminderId: Long,
        title: String,
        category: String,
        recurrence: String,
        hour: Int,
        minute: Int,
        delayMillis: Long
    ) {
        val data = workDataOf(
            ReminderWorker.KEY_REMINDER_ID to reminderId,
            ReminderWorker.KEY_TITLE to title,
            ReminderWorker.KEY_CATEGORY to category,
            ReminderWorker.KEY_RECURRENCE to recurrence,
            ReminderWorker.KEY_HOUR to hour,
            ReminderWorker.KEY_MINUTE to minute
        )
        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .setInputData(data)
            .addTag("daynote_reminder")
            .build()

        // Unique work name prevents duplicate scheduling for the same reminder
        WorkManager.getInstance(context).enqueueUniqueWork(
            uniqueWorkName(reminderId),
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun cancelReminder(context: Context, reminderId: Long) {
        WorkManager.getInstance(context).cancelUniqueWork(uniqueWorkName(reminderId))
    }

    fun cancelAll(context: Context) {
        WorkManager.getInstance(context).cancelAllWorkByTag("daynote_reminder")
    }

    private fun uniqueWorkName(reminderId: Long) = "daynote_reminder_$reminderId"
}
