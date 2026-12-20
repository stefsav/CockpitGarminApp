package com.cockpit.garmin.fasting

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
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
        for (id in appWidgetIds) {
            updateWidget(context, appWidgetManager, id)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_START -> {
                val startIntent = Intent(context, FastingForegroundService::class.java).apply {
                    action = FastingForegroundService.ACTION_START // adapte au nom réel de ta constante
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(startIntent)
                } else {
                    context.startService(startIntent)
                }
                refreshAll(context)
            }
            ACTION_STOP -> {
                val stopIntent = Intent(context, FastingForegroundService::class.java).apply {
                    action = FastingForegroundService.ACTION_STOP // adapte au nom réel de ta constante
                }
                context.startService(stopIntent)
                refreshAll(context)
            }
            ACTION_REFRESH -> refreshAll(context)
        }
    }

    companion object {
        const val ACTION_START = "com.cockpit.garmin.fasting.WIDGET_START"
        const val ACTION_STOP = "com.cockpit.garmin.fasting.WIDGET_STOP"
        const val ACTION_REFRESH = "com.cockpit.garmin.fasting.WIDGET_REFRESH"

        fun refreshAll(context: Context) {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(
                android.content.ComponentName(context, FastingWidgetProvider::class.java)
            )
            for (id in ids) {
                updateWidget(context, mgr, id)
            }
        }

        private fun updateWidget(context: Context, mgr: AppWidgetManager, widgetId: Int) {
            val storage = FastingStorage(context)
            val active = storage.isActive && storage.startEpochMs > 0L
            val elapsed = if (active) {
                formatFastingElapsed(storage.startEpochMs, System.currentTimeMillis())
            } else {
                "--h --m"
            }
            val hours = if (active) {
                ((System.currentTimeMillis() - storage.startEpochMs) / 3_600_000L).toInt()
            } else {
                0
            }
            val milestone = when {
                !active -> "Inactif"
                hours >= 18 -> "Palier 18h atteint"
                hours >= 16 -> "Palier 16h atteint"
                hours >= 14 -> "Palier 14h atteint"
                hours >= 12 -> "Palier 12h atteint"
                else -> "Objectif 16h"
            }

            val views = RemoteViews(context.packageName, R.layout.widget_fasting)
            views.setTextViewText(R.id.tv_fasting_status, if (active) "JEÛNE ACTIF" else "JEÛNE INACTIF")
            views.setTextViewText(R.id.tv_fasting_elapsed, elapsed)
            views.setTextViewText(R.id.tv_fasting_milestone, milestone)
            views.setTextViewText(R.id.btn_fasting_toggle, if (active) "Arrêter" else "Démarrer")

            val toggleAction = if (active) ACTION_STOP else ACTION_START
            val toggleIntent = Intent(context, FastingWidgetProvider::class.java).apply {
                action = toggleAction
            }
            val togglePending = PendingIntent.getBroadcast(
                context,
                if (active) 2 else 1,
                toggleIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.btn_fasting_toggle, togglePending)

            val refreshIntent = Intent(context, FastingWidgetProvider::class.java).apply {
                action = ACTION_REFRESH
            }
            val refreshPending = PendingIntent.getBroadcast(
                context,
                3,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.tv_fasting_elapsed, refreshPending)

            mgr.updateAppWidget(widgetId, views)
        }
    }
}
