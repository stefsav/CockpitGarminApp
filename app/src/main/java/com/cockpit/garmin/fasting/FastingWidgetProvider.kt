package com.cockpit.garmin.fasting

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.widget.RemoteViews
import com.cockpit.garmin.R


class FastingWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId)
        }
    }

    companion object {
        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, FastingWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isNotEmpty()) {
                for (id in ids) {
                    updateWidget(context, manager, id)
                }
            }
        }

        private fun updateWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val storage = FastingStorage(context)
            val views = RemoteViews(context.packageName, R.layout.widget_fasting)

            if (storage.isActive && storage.startEpochMs > 0L) {
                val now = System.currentTimeMillis()
                val elapsed = formatFastingElapsed(storage.startEpochMs, now)
                val next = COCKPIT_FASTING_MILESTONES.firstOrNull { it.hours !in storage.notifiedHours }
                val nextText = next?.let {
                    val remainingMs = (storage.startEpochMs + it.hours * 3600_000L - now).coerceAtLeast(0L)
                    val remH = remainingMs / 3600_000L
                    val remM = (remainingMs % 3600_000L) / 60_000L
                    "Palier ${it.hours}h dans ${remH}h${remM.toString().padStart(2, '0')}"
                } ?: "Tous les paliers atteints"

                views.setTextViewText(R.id.widget_elapsed, elapsed)
                views.setTextViewText(R.id.widget_next, nextText)
            } else {
                views.setTextViewText(R.id.widget_elapsed, "Inactif")
                views.setTextViewText(R.id.widget_next, "Démarrer dans Cockpit")
            }

            val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)
            if (launchIntent != null) {
                val pendingIntent = PendingIntent.getActivity(
                    context,
                    7001,
                    launchIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)
            }

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
