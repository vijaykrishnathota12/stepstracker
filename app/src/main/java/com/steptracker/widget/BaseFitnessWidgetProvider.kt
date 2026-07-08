package com.steptracker.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.steptracker.MainActivity
import com.steptracker.R
import com.steptracker.data.db.AppDatabase
import com.steptracker.data.repository.FitnessRepository
import com.steptracker.data.repository.WidgetSnapshot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Shared plumbing for both home-screen widgets: fetch a one-shot snapshot of
 * today's data from the same Room database the app itself reads, then hand
 * it to the subclass to lay out. `goAsync()` is required here — AppWidgetProvider
 * callbacks run on the main thread with no default background-work allowance,
 * and reading from Room is a suspend/background call.
 */
abstract class BaseFitnessWidgetProvider : AppWidgetProvider() {

    abstract fun buildRemoteViews(context: Context, snapshot: WidgetSnapshot): RemoteViews

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = FitnessRepository(AppDatabase.getInstance(context), context)
                val snapshot = repo.getWidgetSnapshot()
                appWidgetIds.forEach { id ->
                    val views = buildRemoteViews(context, snapshot)
                    views.setOnClickPendingIntent(R.id.widget_root, openAppIntent(context))
                    appWidgetManager.updateAppWidget(id, views)
                }
            } finally {
                pending.finish()
            }
        }
    }

    private fun openAppIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
