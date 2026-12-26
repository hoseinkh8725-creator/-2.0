package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SmartCalendarWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SmartCalendarWidget()

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action
        if (action == ACTION_DATA_CHANGED ||
            action == Intent.ACTION_DATE_CHANGED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED
        ) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    SmartCalendarWidgetUpdater.updateAll(context.applicationContext)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    companion object {
        const val ACTION_DATA_CHANGED = "com.example.widget.ACTION_DATA_CHANGED"
    }
}

object SmartCalendarWidgetUpdater {
    /**
     * Immediately pushes fresh data to all placed Glance widgets without waiting for
     * updatePeriodMillis. Skips work completely if no widgets are currently pinned.
     */
    suspend fun updateAll(context: Context) {
        try {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            val component = ComponentName(appContext, SmartCalendarWidgetReceiver::class.java)
            val widgetIds = manager.getAppWidgetIds(component)
            if (widgetIds.isEmpty()) return

            SmartCalendarWidget().updateAll(appContext)
        } catch (_: Exception) {
            // Safe no-op if launcher provider is unavailable or widgets are not placed
        }
    }

    /** Sends an explicit broadcast to refresh placed widgets from non-suspend callers. */
    fun sendRefreshBroadcast(context: Context) {
        try {
            val appContext = context.applicationContext
            val intent = Intent(appContext, SmartCalendarWidgetReceiver::class.java).apply {
                action = SmartCalendarWidgetReceiver.ACTION_DATA_CHANGED
            }
            appContext.sendBroadcast(intent)
        } catch (_: Exception) {
            // Safe no-op
        }
    }
}
