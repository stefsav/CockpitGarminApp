package com.cockpit.garmin.fasting

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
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
            val isActive = storage.isActive && storage.startEpochMs > 0L
            val views = RemoteViews(context.packageName, R.layout.widget_fasting)

            if (isActive) {
                val now = System.currentTimeMillis()
                val elapsed = formatFastingElapsed(storage.startEpochMs, now)
                val next = COCKPIT_FASTING_MILESTONES.firstOrNull { it.hours !in storage.notifiedHours }
                val nextText = next?.let {
                    val remainingMs = (storage.startEpochMs + it.hours * 3600_000L - now).coerceAtLeast(0L)
                    val remH = remainingMs / 3600_000L
                    val remM = (remainingMs % 3600_000L) / 60_000L
                    "Palier ${it.hours}h dans ${remH}h${remM.toString().padStart(2, '0')}"
                } ?: "Tous les paliers atteints"

                views.setTextViewText(R.id.tv_fasting_status, "JEÛNE ACTIF")
                views.setTextViewText(R.id.widget_elapsed, elapsed)
                views.setTextViewText(R.id.widget_next, nextText)
            } else {
                val lastInfo = if (storage.lastDurationMs > 0L) {
                    "Dernier : ${formatFastingDurationCompact(storage.lastDurationMs)}"
                } else {
                    "Prêt à démarrer"
                }
                views.setTextViewText(R.id.tv_fasting_status, "JEÛNE INACTIF")
                views.setTextViewText(R.id.widget_elapsed, "Inactif")
                views.setTextViewText(R.id.widget_next, lastInfo)
            }

            val startIntent = Intent(context, FastingForegroundService::class.java).apply {
                action = FastingForegroundService.ACTION_START
                putExtra(FastingForegroundService.EXTRA_START_EPOCH_MS, System.currentTimeMillis())
            }
            val startPending = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                PendingIntent.getForegroundService(
                    context,
                    7002,
                    startIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            } else {
                PendingIntent.getService(
                    context,
                    7002,
                    startIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            }
            views.setOnClickPendingIntent(R.id.widget_start, startPending)

            val finishIntent = Intent(context, FastingForegroundService::class.java).apply {
                action = FastingForegroundService.ACTION_STOP
            }
            val finishPending = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                PendingIntent.getForegroundService(
                    context,
                    7003,
                    finishIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            } else {
                PendingIntent.getService(
                    context,
                    7003,
                    finishIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            }
            views.setOnClickPendingIntent(R.id.widget_finish, finishPending)

            views.setBoolean(R.id.widget_start, "setEnabled", !isActive)
            views.setBoolean(R.id.widget_finish, "setEnabled", isActive)
            views.setFloat(R.id.widget_start, "setAlpha", if (isActive) 0.45f else 1f)
            views.setFloat(R.id.widget_finish, "setAlpha", if (isActive) 1f else 0.45f)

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
