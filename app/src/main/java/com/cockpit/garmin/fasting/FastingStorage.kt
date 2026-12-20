package com.cockpit.garmin.fasting

import android.content.Context

data class FastingMilestone(val hours: Int, val label: String)

val COCKPIT_FASTING_MILESTONES = listOf(
    FastingMilestone(12, "Bascule glycémique"),
    FastingMilestone(16, "Fenêtre 16:8 atteinte"),
    FastingMilestone(18, "Fenêtre 18:6 atteinte"),
    FastingMilestone(24, "Autophagie renforcée"),
    FastingMilestone(36, "Jeûne prolongé")
)

class FastingStorage(context: Context) {
    private val prefs = context.getSharedPreferences("cockpit_fasting", Context.MODE_PRIVATE)

    var isActive: Boolean
        get() = prefs.getBoolean("is_active", false)
        set(value) = prefs.edit().putBoolean("is_active", value).apply()

    var startEpochMs: Long
        get() = prefs.getLong("start_epoch_ms", 0L)
        set(value) = prefs.edit().putLong("start_epoch_ms", value).apply()

    var notifiedHours: Set<Int>
        get() = prefs.getStringSet("notified_hours", emptySet())
            ?.mapNotNull { it.toIntOrNull() }?.toSet() ?: emptySet()
        set(value) = prefs.edit()
            .putStringSet("notified_hours", value.map { it.toString() }.toSet())
            .apply()

    fun reset() {
        prefs.edit().clear().apply()
    }
}

fun formatFastingElapsed(startEpochMs: Long, nowEpochMs: Long = System.currentTimeMillis()): String {
    val totalSec = ((nowEpochMs - startEpochMs) / 1000L).coerceAtLeast(0L)
    val h = totalSec / 3600L
    val m = (totalSec % 3600L) / 60L
    val s = totalSec % 60L
    return "%02dh %02dm %02ds".format(h, m, s)
}
