package com.steptracker

import android.app.Application
import com.steptracker.notifications.NotificationHelper

class StepTrackerApp : Application() {
    override fun onCreate() {
        super.onCreate()
        NotificationHelper.setup(this)
    }
}