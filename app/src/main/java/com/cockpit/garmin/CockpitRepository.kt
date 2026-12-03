package com.cockpit.garmin

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class CockpitPayload(
    val rawJson: String = "",
    val summaryText: String = "En attente de synchronisation"
)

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

    suspend fun fetchAndCache(endpointUrl: String): Result<CockpitPayload> = withContext(Dispatchers.IO) {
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
        if (trimmed.isEmpty()) return CockpitPayload("", "Réponse vide")
        val summary = runCatching {
            when {
                trimmed.startsWith("{") -> {
                    val obj = JSONObject(trimmed)
                    val keys = obj.keys().asSequence().toList()
                    "Données reçues (${keys.size} clés : ${keys.take(4).joinToString()})"
                }
                trimmed.startsWith("[") -> {
                    val arr = JSONArray(trimmed)
                    "Données reçues (${arr.length()} éléments)"
                }
                else -> "Données reçues"
            }
        }.getOrDefault("Données reçues")
        return CockpitPayload(rawJson = raw, summaryText = summary)
    }
}
