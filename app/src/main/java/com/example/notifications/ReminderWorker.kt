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
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.MainActivity
import com.example.R
import com.example.data.ReminderRule
import com.example.data.UrosnapDatabase
import com.example.data.toDomain
import java.util.Calendar
import java.util.concurrent.TimeUnit

object ReminderScheduler {
    const val CHANNEL_ID = "urosnap_reminders"
    const val KEY_REMINDER_ID = "reminder_id"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notif_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notif_channel_desc)
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun uniqueWorkName(reminderId: Long): String = "urosnap_reminder_$reminderId"

    fun schedule(context: Context, rule: ReminderRule) {
        ensureChannel(context)
        val wm = WorkManager.getInstance(context)
        if (!rule.enabled) {
            wm.cancelUniqueWork(uniqueWorkName(rule.id))
            return
        }
        val delayMs = computeNextDelayMillis(rule.hour, rule.minute, rule.daysOfWeek)
        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .setInputData(workDataOf(KEY_REMINDER_ID to rule.id))
            .build()
        wm.enqueueUniqueWork(uniqueWorkName(rule.id), ExistingWorkPolicy.REPLACE, request)
    }

    fun cancel(context: Context, reminderId: Long) {
        WorkManager.getInstance(context).cancelUniqueWork(uniqueWorkName(reminderId))
    }

    fun cancelAll(context: Context) {
        WorkManager.getInstance(context).cancelAllWork()
    }

    fun computeNextDelayMillis(
        hour: Int,
        minute: Int,
        daysOfWeek: Set<Int>,
        nowMillis: Long = System.currentTimeMillis()
    ): Long {
        val candidate = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (candidate.timeInMillis <= nowMillis + 1_000L) {
            candidate.add(Calendar.DAY_OF_YEAR, 1)
        }
        if (daysOfWeek.isNotEmpty()) {
            var guard = 0
            while (candidate.get(Calendar.DAY_OF_WEEK) !in daysOfWeek && guard < 8) {
                candidate.add(Calendar.DAY_OF_YEAR, 1)
                guard++
            }
        }
        return (candidate.timeInMillis - nowMillis).coerceAtLeast(15_000L)
    }
}

class ReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val reminderId = inputData.getLong(ReminderScheduler.KEY_REMINDER_ID, -1L)
        if (reminderId <= 0L) return Result.success()

        val dao = UrosnapDatabase.getInstance(applicationContext).urosnapDao()
        val rule = dao.getReminderById(reminderId)?.toDomain() ?: return Result.success()
        if (!rule.enabled) return Result.success()

        ReminderScheduler.ensureChannel(applicationContext)

        val canNotify = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

        if (canNotify) {
            val openIntent = Intent(applicationContext, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                applicationContext,
                reminderId.toInt(),
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(applicationContext, ReminderScheduler.CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(rule.label)
                .setContentText(rule.message)
                .setStyle(NotificationCompat.BigTextStyle().bigText(rule.message))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()

            runCatching {
                NotificationManagerCompat.from(applicationContext)
                    .notify(reminderId.toInt(), notification)
            }
        }

        // Reschedule the next occurrence according to user-selected days/time
        ReminderScheduler.schedule(applicationContext, rule)
        return Result.success()
    }
}
