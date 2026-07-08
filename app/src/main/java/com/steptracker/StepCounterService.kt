package com.steptracker

import android.app.*
import android.content.Intent
import android.hardware.*
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.steptracker.data.db.AppDatabase
import com.steptracker.data.repository.FitnessRepository
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch

class StepCounterService : Service(), SensorEventListener {

    private lateinit var sensorManager: SensorManager
    private lateinit var repo: FitnessRepository
    private var stepSensor: Sensor? = null
    private val scope = MainScope()

    override fun onCreate() {
        super.onCreate()
        repo = FitnessRepository(AppDatabase.getInstance(this), this)
        startForeground(NOTIF_ID, buildNotification(0))
        sensorManager = getSystemService(SENSOR_SERVICE) as SensorManager
        stepSensor    = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
        stepSensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        event?.let {
            val totalSteps = it.values[0].toInt()
            scope.launch {
                // This runs for the lifetime of a long-running foreground service —
                // a single bad write must not crash the whole app/service.
                try {
                    val todaySteps = repo.addSteps(totalSteps)
                    val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
                    nm.notify(NOTIF_ID, buildNotification(todaySteps))
                } catch (e: Exception) {
                    Log.e("StepCounterService", "Failed to record step update", e)
                }
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        sensorManager.unregisterListener(this)
    }

    private fun buildNotification(steps: Int): Notification {
        // Create channel
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    "Step tracking",
                    NotificationManager.IMPORTANCE_LOW
                ).apply { description = "Tracks your steps in the background" }
            )
        }

        val intent = Intent(this, MainActivity::class.java)
        val pi     = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Orbitra is tracking your steps")
            .setContentText("Today: ${"%,d".format(steps)} steps")
            .setContentIntent(pi)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    companion object {
        const val CHANNEL_ID = "step_tracking"
        const val NOTIF_ID   = 999

        fun start(context: android.content.Context) {
            val intent = Intent(context, StepCounterService::class.java)
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }
}