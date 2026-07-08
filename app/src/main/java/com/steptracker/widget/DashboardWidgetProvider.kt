package com.steptracker.widget

import android.content.Context
import android.widget.RemoteViews
import com.steptracker.R
import com.steptracker.data.repository.WidgetSnapshot

/** Larger widget: steps + progress, plus water, calories and distance for the day. */
class DashboardWidgetProvider : BaseFitnessWidgetProvider() {
    override fun buildRemoteViews(context: Context, snapshot: WidgetSnapshot): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_dashboard)
        views.setTextViewText(R.id.widget_steps_value, "%,d".format(snapshot.steps))
        views.setTextViewText(R.id.widget_steps_goal, "/ %,d steps".format(snapshot.stepGoal))
        val progress = if (snapshot.stepGoal > 0) {
            ((snapshot.steps.toFloat() / snapshot.stepGoal) * 100).toInt().coerceIn(0, 100)
        } else 0
        views.setProgressBar(R.id.widget_progress, 100, progress, false)

        views.setTextViewText(
            R.id.widget_water_value,
            if (snapshot.waterMl >= 1000) "%.1fL".format(snapshot.waterMl / 1000f) else "${snapshot.waterMl}ml"
        )
        views.setTextViewText(R.id.widget_calories_value, "${snapshot.calories}")
        views.setTextViewText(R.id.widget_distance_value, "%.1fkm".format(snapshot.distanceKm))
        return views
    }
}
