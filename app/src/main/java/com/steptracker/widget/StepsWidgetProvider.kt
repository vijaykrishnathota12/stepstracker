package com.steptracker.widget

import android.content.Context
import android.widget.RemoteViews
import com.steptracker.R
import com.steptracker.data.repository.WidgetSnapshot

/** Compact widget: step count + progress toward the daily goal. */
class StepsWidgetProvider : BaseFitnessWidgetProvider() {
    override fun buildRemoteViews(context: Context, snapshot: WidgetSnapshot): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_steps_compact)
        views.setTextViewText(R.id.widget_steps_value, "%,d".format(snapshot.steps))
        views.setTextViewText(R.id.widget_steps_goal, "of %,d steps".format(snapshot.stepGoal))
        val progress = if (snapshot.stepGoal > 0) {
            ((snapshot.steps.toFloat() / snapshot.stepGoal) * 100).toInt().coerceIn(0, 100)
        } else 0
        views.setProgressBar(R.id.widget_progress, 100, progress, false)
        return views
    }
}
