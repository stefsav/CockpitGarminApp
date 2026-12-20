package com.cockpit.garmin.fasting

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat

class FastingWidgetReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_START -> {
                val svcIntent = Intent(context, FastingForegroundService::class.java).apply {
                    action = FastingForegroundService.ACTION_START
                    putExtra(
                        FastingForegroundService.EXTRA_START_EPOCH_MS,
                        System.currentTimeMillis()
                    )
                }
                ContextCompat.startForegroundService(context, svcIntent)
                FastingWidgetProvider.updateAllWidgets(context)
            }
            ACTION_STOP -> {
                val svcIntent = Intent(context, FastingForegroundService::class.java).apply {
                    action = FastingForegroundService.ACTION_STOP
                }
                ContextCompat.startForegroundService(context, svcIntent)
                FastingWidgetProvider.updateAllWidgets(context)
            }
            ACTION_REFRESH -> FastingWidgetProvider.updateAllWidgets(context)
        }
    }

    companion object {
        const val ACTION_START = "com.cockpit.garmin.fasting.WIDGET_START"
        const val ACTION_STOP = "com.cockpit.garmin.fasting.WIDGET_STOP"
        const val ACTION_REFRESH = "com.cockpit.garmin.fasting.WIDGET_REFRESH"
    }
}
