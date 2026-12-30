package com.cockpit.garmin.fasting

import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import androidx.core.content.ContextCompat

class FastingForegroundService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var storage: FastingStorage
    private var foregroundStarted = false

    private val tickRunnable = object : Runnable {
        override fun run() {
            if (!storage.isActive || storage.startEpochMs <= 0L) {
                // Si le service a été lancé via startForegroundService, Android
                // exige un startForeground() rapide, sinon crash
                // ForegroundServiceDidNotStartInTimeException.
                ensureForeground()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return
            }

            val now = System.currentTimeMillis()
            val elapsedHours = (now - storage.startEpochMs) / 3_600_000.0
            for (m in COCKPIT_FASTING_MILESTONES) {
                if (elapsedHours >= m.hours && m.hours !in storage.notifiedHours) {
                    FastingScheduler.triggerMilestone(applicationContext, m.hours)
                }
            }

            val next = COCKPIT_FASTING_MILESTONES.firstOrNull { it.hours !in storage.notifiedHours }
            val nextText = next?.let {
                val remainingMs = (storage.startEpochMs + it.hours * 3_600_000L - now).coerceAtLeast(0L)
                val remH = remainingMs / 3_600_000L
                val remM = (remainingMs % 3_600_000L) / 60_000L
                "Prochain palier : ${it.hours}h dans ${remH}h${remM.toString().padStart(2, '0')}"
            } ?: "Tous les paliers atteints"

            val notif = FastingNotifications.buildTimerNotification(
                context = applicationContext,
                elapsedText = formatFastingElapsed(storage.startEpochMs, now),
                nextMilestoneText = nextText
            )

            if (!foregroundStarted) {
                runCatching {
                    startForeground(FastingNotifications.TIMER_NOTIFICATION_ID, notif)
                    foregroundStarted = true
                }.onFailure { Log.w(TAG, "startForeground échoué", it) }
            } else {
                val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                nm.notify(FastingNotifications.TIMER_NOTIFICATION_ID, notif)
            }

            FastingWidgetProvider.updateAllWidgets(applicationContext)
            handler.postDelayed(this, 60_000L)
        }
    }

    private fun ensureForeground() {
        if (foregroundStarted) return
        runCatching {
            val notif = FastingNotifications.buildTimerNotification(
                context = applicationContext,
                elapsedText = if (storage.startEpochMs > 0L) formatFastingElapsed(storage.startEpochMs) else "Jeûne",
                nextMilestoneText = "Suivi du jeûne"
            )
            startForeground(FastingNotifications.TIMER_NOTIFICATION_ID, notif)
            foregroundStarted = true
        }.onFailure { Log.w(TAG, "startForeground échoué", it) }
    }

    override fun onCreate() {
        super.onCreate()
        storage = FastingStorage(applicationContext)
        FastingNotifications.ensureChannels(applicationContext)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val startMs = intent.getLongExtra(EXTRA_START_EPOCH_MS, System.currentTimeMillis())
                storage.reset()
                storage.startEpochMs = startMs
                storage.isActive = true
                FastingScheduler.scheduleAllMilestones(applicationContext, startMs)
                FastingWidgetProvider.updateAllWidgets(applicationContext)
            }
            ACTION_STOP -> {
                ensureForeground()
                runCatching { FastingScheduler.cancelAllMilestones(applicationContext) }
                    .onFailure { Log.w(TAG, "annulation paliers échouée", it) }
                storage.reset()
                runCatching { FastingWidgetProvider.updateAllWidgets(applicationContext) }
                    .onFailure { Log.w(TAG, "maj widget échouée", it) }
                handler.removeCallbacks(tickRunnable)
                foregroundStarted = false
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
        }

        handler.removeCallbacks(tickRunnable)
        handler.post(tickRunnable)
        return START_STICKY
    }

    override fun onDestroy() {
        handler.removeCallbacks(tickRunnable)
        runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
        foregroundStarted = false
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_START = "com.cockpit.garmin.fasting.ACTION_START"
        const val ACTION_STOP = "com.cockpit.garmin.fasting.ACTION_STOP"
        const val EXTRA_START_EPOCH_MS = "extra_start_epoch_ms"
        private const val TAG = "CockpitFasting"

        fun startFasting(context: Context, startEpochMs: Long = System.currentTimeMillis()) {
            val storage = FastingStorage(context)
            storage.reset()
            storage.startEpochMs = startEpochMs
            storage.isActive = true

            runCatching { FastingScheduler.scheduleAllMilestones(context, startEpochMs) }
                .onFailure { Log.w(TAG, "planification paliers échouée", it) }
            val intent = Intent(context, FastingForegroundService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_START_EPOCH_MS, startEpochMs)
            }
            runCatching { ContextCompat.startForegroundService(context, intent) }
                .onFailure { Log.w(TAG, "démarrage service jeûne échoué", it) }
            runCatching { FastingWidgetProvider.updateAllWidgets(context) }
                .onFailure { Log.w(TAG, "maj widget échouée", it) }
        }

        fun stopFasting(context: Context) {
            // Ne JAMAIS relancer le service en foreground pour l'arrêter :
            // si le système l'avait déjà tué pendant le jeûne, Android
            // exigeait un startForeground() que le chemin STOP ne faisait
            // pas -> ForegroundServiceDidNotStartInTimeException, app fermée.
            runCatching { FastingScheduler.cancelAllMilestones(context) }
                .onFailure { Log.w(TAG, "annulation paliers échouée", it) }
            runCatching { FastingStorage(context).reset() }
                .onFailure { Log.w(TAG, "reset storage jeûne échoué", it) }
            runCatching {
                context.stopService(Intent(context, FastingForegroundService::class.java))
            }.onFailure { Log.w(TAG, "arrêt service jeûne échoué", it) }
            runCatching { FastingWidgetProvider.updateAllWidgets(context) }
                .onFailure { Log.w(TAG, "maj widget échouée", it) }
        }
    }
}

