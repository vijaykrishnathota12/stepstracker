@file:Suppress("MissingPermission")
package com.steptracker.notifications

import android.Manifest
import android.annotation.SuppressLint
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.*
import java.util.Calendar
import java.util.concurrent.TimeUnit

object NotificationHelper {

    private const val CH_REMINDERS    = "reminders"
    private const val CH_ACHIEVEMENTS = "achievements"

    fun setup(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(
                NotificationChannel(CH_REMINDERS, "Activity Reminders", NotificationManager.IMPORTANCE_DEFAULT)
            )
            nm.createNotificationChannel(
                NotificationChannel(CH_ACHIEVEMENTS, "Achievements", NotificationManager.IMPORTANCE_HIGH)
            )
        }
    }

    @SuppressLint("MissingPermission", "InlinedApi")
    fun scheduleAllReminders(context: Context) {
        scheduleAlarm(context, 7,  30, 101, "Good morning!", "Start walking toward your step goal!")
        scheduleAlarm(context, 12,  0, 102, "Midday check-in", "How is your water intake?")
        scheduleAlarm(context, 15,  0, 103, "Afternoon nudge", "Take a short walk!")
        scheduleAlarm(context, 20,  0, 104, "Evening summary", "Check today's goal progress!")
        scheduleAlarm(context, 21, 30, 105, "Goal check", "How did you do today?")
    }

    fun cancelReminder(context: Context, notifId: Int) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.cancel(buildPendingIntent(context, notifId, "", ""))
    }

    @SuppressLint("MissingPermission")
    fun showNotification(context: Context, notifId: Int, title: String, message: String) {
        val intent = Intent(context, Class.forName("com.steptracker.MainActivity")).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context, notifId, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notif = NotificationCompat.Builder(context, CH_REMINDERS)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()
        nm.notify(notifId, notif)
    }

    private fun scheduleAlarm(
        context: Context, hour: Int, minute: Int,
        id: Int, title: String, msg: String
    ) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            if (timeInMillis <= System.currentTimeMillis())
                add(Calendar.DAY_OF_YEAR, 1)
        }
        try {
            am.setRepeating(
                AlarmManager.RTC_WAKEUP,
                cal.timeInMillis,
                AlarmManager.INTERVAL_DAY,
                buildPendingIntent(context, id, title, msg)
            )
        } catch (e: SecurityException) {
            e.printStackTrace()
        }
    }

    private fun buildPendingIntent(
        context: Context, id: Int, title: String, msg: String
    ): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra("notif_id", id)
            putExtra("title", title)
            putExtra("message", msg)
        }
        return PendingIntent.getBroadcast(
            context, id, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        NotificationHelper.showNotification(
            context,
            intent.getIntExtra("notif_id", 0),
            intent.getStringExtra("title") ?: "Step Tracker",
            intent.getStringExtra("message") ?: "Time to move!"
        )
    }
}

class DailySummaryWorker(
    ctx: Context,
    params: WorkerParameters
) : CoroutineWorker(ctx, params) {

    override suspend fun doWork(): Result {
        NotificationHelper.showNotification(
            applicationContext, 200,
            "Daily Summary",
            "You are doing great! Keep up the streak!"
        )
        return Result.success()
    }

    companion object {
        fun schedule(context: Context) {
            val delay = run {
                val now = System.currentTimeMillis()
                val target = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, 21)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    if (timeInMillis <= now) add(Calendar.DAY_OF_YEAR, 1)
                }.timeInMillis
                target - now
            }
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "daily_summary",
                ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<DailySummaryWorker>(1, TimeUnit.DAYS)
                    .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                    .build()
            )
        }
    }
}