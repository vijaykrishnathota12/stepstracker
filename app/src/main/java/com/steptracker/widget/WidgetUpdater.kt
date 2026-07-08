package com.steptracker.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent

/**
 * Pushes an immediate refresh to any placed widgets right after steps/water
 * change, instead of waiting for Android's own (minimum 30-minute) periodic
 * widget update — otherwise the widget would lag noticeably behind what the
 * app itself shows.
 */
object WidgetUpdater {
    fun updateAll(context: Context) {
        notify(context, StepsWidgetProvider::class.java)
        notify(context, DashboardWidgetProvider::class.java)
    }

    private fun notify(context: Context, cls: Class<out AppWidgetProvider>) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, cls))
        if (ids.isEmpty()) return
        val intent = Intent(context, cls).apply {
            action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
        }
        context.sendBroadcast(intent)
    }
}
