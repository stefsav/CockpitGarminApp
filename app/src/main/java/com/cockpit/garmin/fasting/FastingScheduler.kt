package com.cockpit.garmin.fasting

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build

object FastingScheduler {
    const val EXTRA_HOURS = "extra_milestone_hours"

    fun scheduleAllMilestones(context: Context, startEpochMs: Long) {
        val storage = FastingStorage(context)
        val notified = storage.notifiedHours
        val now = System.currentTimeMillis()
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        for (milestone in COCKPIT_FASTING_MILESTONES) {
            if (milestone.hours in notified) continue
            val triggerAt = startEpochMs + milestone.hours * 3600_000L
            if (triggerAt <= now) {
                triggerMilestone(context, milestone.hours)
                continue
            }

            val intent = Intent(context, FastingMilestoneReceiver::class.java).apply {
                putExtra(EXTRA_HOURS, milestone.hours)
            }
            val pi = PendingIntent.getBroadcast(
                context,
                milestone.hours,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            }
        }
    }

    fun cancelAllMilestones(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        for (milestone in COCKPIT_FASTING_MILESTONES) {
            val intent = Intent(context, FastingMilestoneReceiver::class.java)
            val pi = PendingIntent.getBroadcast(
                context,
                milestone.hours,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.cancel(pi)
        }
    }

    fun triggerMilestone(context: Context, hours: Int) {
        val storage = FastingStorage(context)
        if (!storage.isActive) return
        val currentNotified = storage.notifiedHours
        if (hours in currentNotified) return

        val milestone = COCKPIT_FASTING_MILESTONES.firstOrNull { it.hours == hours } ?: return
        storage.notifiedHours = currentNotified + hours
        FastingNotifications.showMilestoneNotification(context, milestone)
    }
}

class FastingMilestoneReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val hours = intent.getIntExtra(FastingScheduler.EXTRA_HOURS, -1)
        if (hours > 0) {
            FastingScheduler.triggerMilestone(context, hours)
        }
    }
}

class FastingBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val storage = FastingStorage(context)
        if (!storage.isActive || storage.startEpochMs <= 0L) return

        FastingScheduler.scheduleAllMilestones(context, storage.startEpochMs)
        val serviceIntent = Intent(context, FastingForegroundService::class.java)
        context.startForegroundService(serviceIntent)
    }
}
