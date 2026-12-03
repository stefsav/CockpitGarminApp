package com.cockpit.garmin

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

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

        val summary = runCatching {
            when {
                trimmed.startsWith("{") -> {
                    val root = JSONObject(trimmed)
                    val santeArr = root.optJSONArray("sante")
                    val latestHealth = santeArr?.optJSONObject(santeArr.length() - 1)
                    val activitiesArr = findActivitiesArray(root)

                    val parts = mutableListOf<String>()
                    if (latestHealth != null) {
                        val date = latestHealth.optString("Date", "")
                        val sleep = latestHealth.optString("Sommeil_h", "")
                        val sleepScore = latestHealth.optString("Score_sommeil", "")
                        val vfc = latestHealth.optString("VFC_ms", "")
                        val vfcStatut = latestHealth.optString("Statut_VFC", "")
                        val fcRepos = latestHealth.optString("FC_repos_bpm", "")
                        val weight = latestHealth.optString("Poids_kg", "")
                        val bb = latestHealth.optString("Body_battery", "")

                        val healthLine = buildList {
                            if (date.isNotBlank()) add("Santé ($date)")
                            if (sleep.isNotBlank()) add("Sommeil ${sleep}h (${sleepScore})")
                            if (vfc.isNotBlank()) add("VFC ${vfc} ms ($vfcStatut)")
                            if (fcRepos.isNotBlank()) add("FC repos $fcRepos bpm")
                            if (bb.isNotBlank()) add("BB $bb")
                            if (weight.isNotBlank()) add("Poids $weight kg")
                        }.joinToString(" • ")

                        if (healthLine.isNotBlank()) parts.add(healthLine)
                    }

                    if (activitiesArr != null && activitiesArr.length() > 0) {
                        val countToShow = minOf(4, activitiesArr.length())
                        for (i in 0 until countToShow) {
                            val act = activitiesArr.optJSONObject(i) ?: continue
                            val titre = act.optString("Titre", "Séance")
                            val dist = act.optString("Distance_km", "")
                            val allure = act.optString("Allure_moy", "")
                            val dplus = act.optString("Denivele_m", "")
                            val fc = act.optString("FC_moy", "")

                            val actLine = buildList {
                                add(titre)
                                if (dist.isNotBlank()) add("${dist} km")
                                if (allure.isNotBlank()) add(allure)
                                if (dplus.isNotBlank() && dplus != "0") add("D+${dplus}m")
                                if (fc.isNotBlank()) add("$fc bpm")
                            }.joinToString(" • ")

                            parts.add(actLine)
                        }
                    }

                    if (parts.isEmpty()) {
                        val keys = root.keys().asSequence().toList()
                        "Données reçues (${keys.size} clés : ${keys.take(4).joinToString()})"
                    } else {
                        parts.joinToString("\n")
                    }
                }
                trimmed.startsWith("[") -> {
                    val arr = JSONArray(trimmed)
                    "Données reçues (${arr.length()} éléments)"
                }
                else -> "Données reçues"
            }
        }.getOrDefault("Données reçues")

        return CockpitPayload(
            summaryText = summary,
            rawJson = raw
        )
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
