@file:Suppress("MissingPermission")
package com.steptracker.notifications

import android.annotation.SuppressLint
import android.app.*
import android.content.*
import android.os.Build
import androidx.core.app.NotificationCompat
import com.steptracker.MainActivity
import com.steptracker.R
import com.steptracker.data.model.ReminderConfig
import java.util.Calendar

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

    // Schedules (or cancels, if disabled) the exact daily alarm for one reminder.
    // Each fired alarm reschedules itself for the next day from ReminderReceiver —
    // this is the standard reliable-daily-alarm pattern and avoids the drift/
    // throttling that setRepeating suffers under Doze on modern Android.
    @SuppressLint("MissingPermission", "InlinedApi")
    fun scheduleReminder(context: Context, reminder: ReminderConfig) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = buildPendingIntent(context, reminder)

        if (!reminder.enabled) {
            am.cancel(pi)
            return
        }

        val triggerAt = nextTriggerMillis(reminder.hour, reminder.minute)
        try {
            val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
            if (canExact) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            } else {
                am.set(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            }
        } catch (e: SecurityException) {
            am.set(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        }
    }

    fun syncReminders(context: Context, reminders: List<ReminderConfig>) {
        reminders.forEach { scheduleReminder(context, it) }
    }

    @SuppressLint("MissingPermission")
    fun showNotification(context: Context, notifId: Int, title: String, message: String) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context, notifId, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notif = NotificationCompat.Builder(context, CH_REMINDERS)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()
        nm.notify(notifId, notif)
    }

    private fun nextTriggerMillis(hour: Int, minute: Int): Long {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }

    // Request code / target component / action must match for AlarmManager.cancel()
    // to find an equivalent PendingIntent — extras don't need to match, so this also
    // works to look up and cancel an existing alarm by id alone.
    private fun buildPendingIntent(context: Context, reminder: ReminderConfig): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra("notif_id", reminder.id)
            putExtra("title", reminder.title)
            putExtra("message", reminder.message)
            putExtra("hour", reminder.hour)
            putExtra("minute", reminder.minute)
        }
        return PendingIntent.getBroadcast(
            context, reminder.id, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id      = intent.getIntExtra("notif_id", 0)
        val title   = intent.getStringExtra("title") ?: "Orbitra"
        val message = intent.getStringExtra("message") ?: "Time to move!"
        val hour    = intent.getIntExtra("hour", -1)
        val minute  = intent.getIntExtra("minute", -1)

        NotificationHelper.showNotification(context, id, title, message)

        if (hour in 0..23 && minute in 0..59) {
            NotificationHelper.scheduleReminder(
                context,
                ReminderConfig(id, hour, minute, title, message, enabled = true)
            )
        }
    }
}
