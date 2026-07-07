package com.steptracker

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import com.steptracker.data.db.AppDatabase
import com.steptracker.data.repository.FitnessRepository
import com.steptracker.notifications.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

// AlarmManager alarms and the foreground step-counter service both die on
// reboot. Without this receiver the app would silently stop tracking steps
// and stop firing reminders until the user happened to reopen it.
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return

        val hasActivityPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ||
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.ACTIVITY_RECOGNITION
            ) == PackageManager.PERMISSION_GRANTED

        if (hasActivityPermission) {
            StepCounterService.start(context)
        }

        // A manifest-registered receiver's process can be killed the instant
        // onReceive() returns — goAsync() defers that until finish() is called,
        // so the DB read + alarm rescheduling below actually gets to complete.
        val pendingResult = goAsync()
        val repo = FitnessRepository(AppDatabase.getInstance(context), context)
        CoroutineScope(Dispatchers.IO).launch {
            try {
                NotificationHelper.syncReminders(context, repo.getRemindersOnce())
            } catch (e: Exception) {
                Log.e("BootReceiver", "Failed to resync reminders after boot", e)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
