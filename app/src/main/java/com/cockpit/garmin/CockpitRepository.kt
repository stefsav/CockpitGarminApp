package com.cockpit.garmin

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

class CockpitRepository(private val context: Context) {

    private val cacheFile: File
        get() = File(context.filesDir, "cockpit_cache.json")

    fun loadCached(): CockpitPayload? {
        if (!cacheFile.exists()) return null
        return runCatching {
            val text = cacheFile.readText()
            parsePayload(text)
        }.getOrNull()
    }

    suspend fun fetchAndCache(endpointUrl: String): Result<CockpitPayload> =
        withContext(Dispatchers.IO) {
            runCatching {
                val conn = (URL(endpointUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 15000
                    readTimeout = 20000
                    instanceFollowRedirects = true
                }
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                conn.disconnect()
                cacheFile.writeText(body)
                parsePayload(body)
            }
        }

    private fun parsePayload(raw: String): CockpitPayload {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            return CockpitPayload(
                summaryText = "Réponse vide",
                rawJson = ""
            )
        }

        val root = runCatching {
            if (trimmed.startsWith("{")) JSONObject(trimmed) else null
        }.getOrNull()

        if (root == null) {
            val countInfo = if (trimmed.startsWith("[")) {
                "Données reçues (${JSONArray(trimmed).length()} éléments)"
            } else {
                "Données reçues"
            }
            return CockpitPayload(
                summaryText = countInfo,
                rawJson = raw
            )
        }

        val santeArr = root.optJSONArray("sante")
        val health = parseHealthSnapshot(santeArr)

        val activitiesArr = findActivitiesArray(root)
        val activities = parseActivities(activitiesArr)

        val totalDistanceKm = activities.sumOf {
            it.distanceKm.replace(",", ".").toDoubleOrNull() ?: 0.0
        }
        val totalElevationGainM = activities.sumOf {
            it.elevationGainM.replace(",", ".").toDoubleOrNull()?.toInt() ?: 0
        }

        val parts = mutableListOf<String>()
        if (health.date.isNotBlank() || health.sleepHours.isNotBlank() || health.restingHrBpm.isNotBlank()) {
            val healthLine = buildList {
                if (health.date.isNotBlank()) add("Santé (${health.date})")
                if (health.sleepHours.isNotBlank()) add("Sommeil ${health.sleepHours}h (${health.sleepScore})")
                if (health.hrvMs.isNotBlank()) add("VFC ${health.hrvMs} ms (${health.hrvStatus})")
                if (health.restingHrBpm.isNotBlank()) add("FC repos ${health.restingHrBpm} bpm")
                if (health.bodyBattery.isNotBlank()) add("BB ${health.bodyBattery}")
                if (health.weightKg.isNotBlank()) add("Poids ${health.weightKg} kg")
            }.joinToString(" • ")
            if (healthLine.isNotBlank()) parts.add(healthLine)
        }

        for (act in activities.take(4)) {
            val actLine = buildList {
                if (act.title.isNotBlank()) add(act.title)
                if (act.distanceKm.isNotBlank()) add("${act.distanceKm} km")
                if (act.pace.isNotBlank()) add(act.pace)
                if (act.elevationGainM.isNotBlank() && act.elevationGainM != "0") {
                    add("D+${act.elevationGainM}m")
                }
                if (act.avgHrBpm.isNotBlank()) add("${act.avgHrBpm} bpm")
            }.joinToString(" • ")
            if (actLine.isNotBlank()) parts.add(actLine)
        }

        val summary = if (parts.isEmpty()) {
            val keys = root.keys().asSequence().toList()
            "Données reçues (${keys.size} clés : ${keys.take(4).joinToString()})"
        } else {
            parts.joinToString("\n")
        }

        return CockpitPayload(
            summaryText = summary,
            rawJson = raw,
            health = health,
            activities = activities,
            totalDistanceKm = totalDistanceKm,
            totalElevationGainM = totalElevationGainM
        )
    }

    private fun parseHealthSnapshot(santeArr: JSONArray?): HealthSnapshot {
        if (santeArr == null || santeArr.length() == 0) return HealthSnapshot()

        val objects = buildList {
            for (i in 0 until santeArr.length()) {
                val obj = santeArr.optJSONObject(i)
                if (obj != null) add(obj)
            }
        }
        if (objects.isEmpty()) return HealthSnapshot()

        val latest = objects.last()
        val date = latest.optCleanString("Date")

        val sys = latest.optCleanString("Tension_sys").ifBlank { findLatestValue(objects, "Tension_sys") }
        val dia = latest.optCleanString("Tension_dia").ifBlank { findLatestValue(objects, "Tension_dia") }
        val bp = if (sys.isNotBlank() && dia.isNotBlank()) "$sys/$dia" else sys.ifBlank { dia }

        return HealthSnapshot(
            date = date,
            weightKg = latest.optCleanString("Poids_kg").ifBlank { findLatestValue(objects, "Poids_kg") },
            bodyFatPct = latest.optCleanString("Masse_grasse_pct").ifBlank { findLatestValue(objects, "Masse_grasse_pct") },
            caloriesKcal = latest.optCleanString("Calories_kcal").ifBlank { findLatestValue(objects, "Calories_kcal") },
            restingHrBpm = latest.optCleanString("FC_repos_bpm").ifBlank { findLatestValue(objects, "FC_repos_bpm") },
            hrvMs = latest.optCleanString("VFC_ms").ifBlank { findLatestValue(objects, "VFC_ms") },
            hrvStatus = latest.optCleanString("Statut_VFC").ifBlank { findLatestValue(objects, "Statut_VFC") },
            stress = latest.optCleanString("Stress").ifBlank { findLatestValue(objects, "Stress") },
            bodyBattery = latest.optCleanString("Body_battery").ifBlank { findLatestValue(objects, "Body_battery") },
            steps = latest.optCleanString("Pas").ifBlank { findLatestValue(objects, "Pas") },
            sleepHours = latest.optCleanString("Sommeil_h").ifBlank { findLatestValue(objects, "Sommeil_h") },
            sleepScore = latest.optCleanString("Score_sommeil").ifBlank { findLatestValue(objects, "Score_sommeil") },
            hydrationL = latest.optCleanString("Hydratation_L").ifBlank { findLatestValue(objects, "Hydratation_L") },
            bloodPressure = bp,
            floorsClimbed = latest.optCleanString("Etages_montes").ifBlank { findLatestValue(objects, "Etages_montes") },
            fitnessAge = latest.optCleanString("Age_physique").ifBlank { findLatestValue(objects, "Age_physique") },
            vo2Max = latest.optCleanString("VO2max").ifBlank { findLatestValue(objects, "VO2max") },
            enduranceScore = latest.optCleanString("Score_endurance").ifBlank { findLatestValue(objects, "Score_endurance") },
            hillScore = latest.optCleanString("Score_montee").ifBlank { findLatestValue(objects, "Score_montee") }
        )
    }

    private fun findLatestValue(objects: List<JSONObject>, key: String): String {
        for (i in objects.indices.reversed()) {
            val value = objects[i].optCleanString(key)
            if (value.isNotBlank()) return value
        }
        return ""
    }

    private fun parseActivities(arr: JSONArray?): List<ActivityItem> {
        if (arr == null || arr.length() == 0) return emptyList()
        val result = mutableListOf<ActivityItem>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val title = obj.optCleanString("Titre")
            val dist = obj.optCleanString("Distance_km")
            val type = obj.optCleanString("Type")
            if (title.isBlank() && dist.isBlank() && type.isBlank()) continue

            result.add(
                ActivityItem(
                    date = obj.optCleanString("Date"),
                    title = title.ifBlank { type.ifBlank { "Séance" } },
                    type = type,
                    distanceKm = formatDistance(dist),
                    durationSec = obj.optCleanString("Duree_sec"),
                    pace = obj.optCleanString("Allure_moy"),
                    elevationGainM = obj.optCleanString("Denivele_m"),
                    avgHrBpm = obj.optCleanString("FC_moy"),
                    maxHrBpm = obj.optCleanString("FC_max"),
                    avgCadence = obj.optCleanString("Cadence_moy"),
                    caloriesKcal = obj.optCleanString("Calories_kcal")
                )
            )
        }
        return result
    }

    private fun formatDistance(rawDist: String): String {
        val parsed = rawDist.replace(",", ".").toDoubleOrNull() ?: return rawDist
        return String.format(Locale.FRANCE, "%.2f", parsed)
    }

    private fun JSONObject.optCleanString(key: String): String {
        if (isNull(key)) return ""
        val value = opt(key)?.toString()?.trim() ?: return ""
        return if (value.equals("null", ignoreCase = true)) "" else value
    }

    private fun findActivitiesArray(root: JSONObject): JSONArray? {
        val candidateKeys = listOf("activites", "activities", "seances", "runs", "courses", "data")
        for (key in candidateKeys) {
            val arr = root.optJSONArray(key)
            if (arr != null && arr.length() > 0) return arr
        }
        for (key in root.keys()) {
            if (key == "sante") continue
            val arr = root.optJSONArray(key)
            if (arr != null && arr.length() > 0) return arr
        }
        return null
    }
}
