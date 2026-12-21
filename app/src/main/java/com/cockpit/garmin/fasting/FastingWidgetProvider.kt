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
        private data class StageVisual(
            val label: String,
            val accentColorInt: Int,
            val cardBgColorInt: Int
        )

        private fun resolveStageVisual(elapsedHours: Double): StageVisual = when {
            elapsedHours >= 72.0 -> StageVisual("72H+ • ADAPTATION", 0xFF2DD4BF.toInt(), 0xFF0B2E2C.toInt())
            elapsedHours >= 48.0 -> StageVisual("48–72H • CÉTOSE PROLONGÉE", 0xFFF87171.toInt(), 0xFF331316.toInt())
            elapsedHours >= 24.0 -> StageVisual("24–48H • CÉTOSE SIGNIF.", 0xFF818CF8.toInt(), 0xFF191C3B.toInt())
            elapsedHours >= 18.0 -> StageVisual("18–24H • CÉTOSE", 0xFFC084FC.toInt(), 0xFF2A143B.toInt())
            elapsedHours >= 16.0 -> StageVisual("16–18H • AUTOPHAGIE", 0xFFFBBF24.toInt(), 0xFF332309.toInt())
            elapsedHours >= 12.0 -> StageVisual("12–16H • LIPOLYSE", 0xFF34D399.toInt(), 0xFF0C2E22.toInt())
            else -> StageVisual("0–12H • DIGESTION", 0xFF60A5FA.toInt(), 0xFF10233F.toInt())
        }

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
            val views = RemoteViews(context.packageName, R.layout.widget_fasting)

            try {
                val storage = FastingStorage(context)
                val isActive = storage.isActive && storage.startEpochMs > 0L

                if (isActive) {
                    val now = System.currentTimeMillis()
                    val elapsedMs = (now - storage.startEpochMs).coerceAtLeast(0L)
                    val elapsedHours = elapsedMs / 3_600_000.0
                    val stage = resolveStageVisual(elapsedHours)
                    val elapsed = formatFastingElapsed(storage.startEpochMs, now)

                    val next = COCKPIT_FASTING_MILESTONES.firstOrNull { it.hours !in storage.notifiedHours }
                    val nextText = next?.let {
                        val remainingMs = (storage.startEpochMs + it.hours * 3_600_000L - now).coerceAtLeast(0L)
                        val remH = remainingMs / 3_600_000L
                        val remM = (remainingMs % 3_600_000L) / 60_000L
                        "Palier ${it.hours}h dans ${remH}h${remM.toString().padStart(2, '0')}"
                    } ?: "Tous les paliers atteints"

                    views.setTextViewText(R.id.tv_fasting_status, "JEÛNE ACTIF • ${stage.label}")
                    views.setTextColor(R.id.tv_fasting_status, stage.accentColorInt)
                    views.setTextViewText(R.id.widget_elapsed, elapsed)
                    views.setTextViewText(R.id.widget_next, nextText)
                    runCatching {
                        views.setInt(R.id.widget_stage_bar, "setBackgroundColor", stage.accentColorInt)
                        views.setInt(R.id.widget_root, "setBackgroundColor", stage.cardBgColorInt)
                    }
                } else {
                    val lastInfo = if (storage.lastDurationMs > 0L) {
                        "Dernier : ${formatFastingDurationCompact(storage.lastDurationMs)}"
                    } else {
                        "Prêt à démarrer"
                    }
                    views.setTextViewText(R.id.tv_fasting_status, "JEÛNE INACTIF")
                    views.setTextColor(R.id.tv_fasting_status, 0xFF94A3B8.toInt())
                    views.setTextViewText(R.id.widget_elapsed, "Inactif")
                    views.setTextViewText(R.id.widget_next, lastInfo)
                    runCatching {
                        views.setInt(R.id.widget_stage_bar, "setBackgroundColor", 0xFF475569.toInt())
                        views.setInt(R.id.widget_root, "setBackgroundColor", 0xFF131D33.toInt())
                    }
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
            } catch (t: Throwable) {
                val errMsg = "${t.javaClass.simpleName}: ${t.message ?: "erreur"}"
                runCatching {
                    views.setTextViewText(R.id.tv_fasting_status, "DIAG WIDGET")
                    views.setTextColor(R.id.tv_fasting_status, 0xFFF87171.toInt())
                    views.setTextViewText(R.id.widget_elapsed, "Erreur")
                    views.setTextViewText(R.id.widget_next, errMsg.take(120))
                    appWidgetManager.updateAppWidget(appWidgetId, views)
                }
            }
        }
    }
}
