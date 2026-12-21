package com.cockpit.garmin.fasting

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class FastingMilestone(val hours: Int, val label: String)

data class FastingSessionRecord(
    val startEpochMs: Long,
    val endEpochMs: Long
) {
    val durationMs: Long get() = (endEpochMs - startEpochMs).coerceAtLeast(0L)
}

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

    var lastStartEpochMs: Long
        get() = prefs.getLong("last_start_epoch_ms", 0L)
        set(value) = prefs.edit().putLong("last_start_epoch_ms", value).apply()

    var lastEndEpochMs: Long
        get() = prefs.getLong("last_end_epoch_ms", 0L)
        set(value) = prefs.edit().putLong("last_end_epoch_ms", value).apply()

    var lastDurationMs: Long
        get() = prefs.getLong("last_duration_ms", 0L)
        set(value) = prefs.edit().putLong("last_duration_ms", value).apply()

    fun getCompletedSessions(limit: Int = 60): List<FastingSessionRecord> {
        val raw = prefs.getString("history_json", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val start = obj.optLong("startEpochMs", 0L)
                    val end = obj.optLong("endEpochMs", 0L)
                    if (start > 0L && end >= start) {
                        add(FastingSessionRecord(start, end))
                    }
                }
            }
                .sortedByDescending { it.endEpochMs }
                .take(limit)
        }.getOrElse { emptyList() }
    }

    fun recordCompletedSession(startMs: Long, endMs: Long = System.currentTimeMillis()) {
        if (startMs <= 0L || endMs < startMs) return

        lastStartEpochMs = startMs
        lastEndEpochMs = endMs
        lastDurationMs = endMs - startMs

        val updated = (listOf(FastingSessionRecord(startMs, endMs)) + getCompletedSessions(limit = 120))
            .distinctBy { "${it.startEpochMs}_${it.endEpochMs}" }
            .sortedByDescending { it.endEpochMs }
            .take(100)

        val arr = JSONArray()
        for (item in updated) {
            arr.put(
                JSONObject().apply {
                    put("startEpochMs", item.startEpochMs)
                    put("endEpochMs", item.endEpochMs)
                }
            )
        }
        prefs.edit().putString("history_json", arr.toString()).apply()
    }

    fun reset() {
        prefs.edit()
            .putBoolean("is_active", false)
            .putLong("start_epoch_ms", 0L)
            .remove("notified_hours")
            .apply()
    }
}

fun formatFastingElapsed(startEpochMs: Long, nowEpochMs: Long = System.currentTimeMillis()): String {
    val totalSec = ((nowEpochMs - startEpochMs) / 1000L).coerceAtLeast(0L)
    val h = totalSec / 3600L
    val m = (totalSec % 3600L) / 60L
    val s = totalSec % 60L
    return "%02dh %02dm %02ds".format(h, m, s)
}

fun formatFastingDurationCompact(durationMs: Long): String {
    val totalMin = (durationMs / 60_000L).coerceAtLeast(0L)
    val h = totalMin / 60L
    val m = totalMin % 60L
    return "${h}h${m.toString().padStart(2, '0')}"
}
