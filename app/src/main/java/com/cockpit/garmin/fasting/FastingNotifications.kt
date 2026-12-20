package com.cockpit.garmin.fasting

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat

object FastingNotifications {
    const val CHANNEL_TIMER = "cockpit_fasting_timer"
    const val CHANNEL_MILESTONE = "cockpit_fasting_milestone"
    const val TIMER_NOTIFICATION_ID = 4101

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val timerChannel = NotificationChannel(
            CHANNEL_TIMER,
            "Chrono de jeûne",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Temps écoulé en continu dans Cockpit"
            setShowBadge(false)
        }

        val milestoneChannel = NotificationChannel(
            CHANNEL_MILESTONE,
            "Paliers de jeûne",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alerte à chaque palier horaire atteint"
        }

        manager.createNotificationChannel(timerChannel)
        manager.createNotificationChannel(milestoneChannel)
    }

    fun buildTimerNotification(context: Context, elapsedText: String, nextMilestoneText: String) =
        NotificationCompat.Builder(context, CHANNEL_TIMER)
            .setSmallIcon(android.R.drawable.ic_menu_recent_history)
            .setContentTitle("Jeûne en cours : $elapsedText")
            .setContentText(nextMilestoneText)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build()

    fun showMilestoneNotification(context: Context, milestone: FastingMilestone) {
        ensureChannels(context)
        val openIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)
        val pendingIntent = PendingIntent.getActivity(
            context,
            milestone.hours,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notif = NotificationCompat.Builder(context, CHANNEL_MILESTONE)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Palier ${milestone.hours}h atteint")
            .setContentText(milestone.label)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(5000 + milestone.hours, notif)
    }
}
