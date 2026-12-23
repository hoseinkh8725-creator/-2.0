package com.example.widget

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.updateAll

class SmartCalendarWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SmartCalendarWidget()
}

object SmartCalendarWidgetUpdater {
    suspend fun updateAll(context: Context) {
        try {
            SmartCalendarWidget().updateAll(context)
        } catch (_: Exception) {
            // Safe no-op if launcher has not placed any widgets yet
        }
    }
}
