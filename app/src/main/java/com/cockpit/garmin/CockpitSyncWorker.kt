package com.cockpit.garmin

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

class CockpitSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val endpointUrl = inputData.getString(KEY_ENDPOINT_URL).orEmpty()
        var atLeastOneSuccess = false

        // 1. Synchronisation du payload principal (Garmin / Yazio / Agenda / Météo 2 villes)
        if (endpointUrl.isNotBlank()) {
            val repo = CockpitRepository(applicationContext)
            val payloadResult = repo.fetchAndCache(endpointUrl)
            if (payloadResult.isSuccess) {
                atLeastOneSuccess = true
            }
        }

        // 2. Synchronisation des traces GPX depuis GitHub
        if (syncTracesCache()) {
            atLeastOneSuccess = true
        }

        // 3. Synchronisation de la météo 7 jours
        if (syncWeeklyWeatherCache()) {
            atLeastOneSuccess = true
        }

        if (atLeastOneSuccess) Result.success() else Result.retry()
    }

    private fun syncTracesCache(): Boolean {
        return runCatching {
            val url = "https://raw.githubusercontent.com/stefsav/CockpitGarminApp/main/data/garmin_traces.json?t=${System.currentTimeMillis()}"
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 12000
                instanceFollowRedirects = true
                useCaches = false
                setRequestProperty("Cache-Control", "no-cache")
                setRequestProperty("User-Agent", "CockpitGarminApp/1.0")
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()

            val root = JSONObject(body)
            val tracesObj = root.optJSONObject("traces") ?: return false
            if (tracesObj.length() == 0) return false

            File(applicationContext.filesDir, "garmin_traces_cache.json").writeText(body)
            true
        }.getOrDefault(false)
    }

    private fun syncWeeklyWeatherCache(): Boolean {
        return runCatching {
            val (lat, lon) = resolveLocationOrDefault()
            val url =
                "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
                    "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max" +
                    "&timezone=Europe%2FParis&forecast_days=7"
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 10000
                instanceFollowRedirects = true
            }
            val text = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()

            val root = JSONObject(text)
            val daily = root.optJSONObject("daily") ?: return false
            val times = daily.optJSONArray("time") ?: return false
            val codes = daily.optJSONArray("weather_code")
            val maxTemps = daily.optJSONArray("temperature_2m_max")
            val minTemps = daily.optJSONArray("temperature_2m_min")
            val rains = daily.optJSONArray("precipitation_probability_max")

            val outArr = JSONArray()
            for (i in 0 until times.length()) {
                val dateStr = times.optString(i, "")
                val parsed = runCatching {
                    LocalDate.parse(dateStr.take(10), DateTimeFormatter.ISO_LOCAL_DATE)
                }.getOrNull()
                val dayShort = parsed?.format(DateTimeFormatter.ofPattern("EEE", Locale.FRANCE))
                    ?.replace(".", "")
                    ?.replaceFirstChar { it.uppercase(Locale.FRANCE) }
                    ?: dateStr.takeLast(5)
                val dateShort = parsed?.let {
                    String.format(Locale.FRANCE, "%02d/%02d", it.dayOfMonth, it.monthValue)
                } ?: ""

                val code = codes?.optInt(i, -1) ?: -1
                val maxVal = maxTemps?.optDouble(i, Double.NaN)?.takeIf { !it.isNaN() }
                    ?.let { "${it.roundToInt()}°" } ?: ""
                val minVal = minTemps?.optDouble(i, Double.NaN)?.takeIf { !it.isNaN() }
                    ?.let { "${it.roundToInt()}°" } ?: ""
                val rainVal = rains?.optDouble(i, Double.NaN)?.takeIf { !it.isNaN() }
                    ?.let { "${it.roundToInt()}%" } ?: ""

                outArr.put(
                    JSONObject().apply {
                        put("dayShort", dayShort)
                        put("dateShort", dateShort)
                        put("icon", mapWmoToEmoji(code))
                        put("minTemp", minVal)
                        put("maxTemp", maxVal)
                        put("rainPct", rainVal)
                    }
                )
            }

            if (outArr.length() == 0) return false
            File(applicationContext.filesDir, "weekly_weather_cache.json").writeText(outArr.toString())
            true
        }.getOrDefault(false)
    }

    private fun resolveLocationOrDefault(): Pair<Double, Double> {
        val hasFine = ContextCompat.checkSelfPermission(
            applicationContext,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            applicationContext,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasFine && !hasCoarse) return 48.8178 to 2.4356

        val lm = applicationContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return 48.8178 to 2.4356
        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )
        var best: Location? = null
        for (p in providers) {
            val l = runCatching { lm.getLastKnownLocation(p) }.getOrNull() ?: continue
            if (best == null || l.time > best.time) {
                best = l
            }
        }
        return if (best != null) best.latitude to best.longitude else 48.8178 to 2.4356
    }

    private fun mapWmoToEmoji(code: Int): String = when (code) {
        0 -> "☀️"
        1, 2 -> "🌤️"
        3 -> "☁️"
        45, 48 -> "🌫️"
        51, 53, 55, 56, 57 -> "🌦️"
        61, 63, 65, 66, 67, 80, 81, 82 -> "🌧️"
        71, 73, 75, 77, 85, 86 -> "❄️"
        95, 96, 99 -> "⛈️"
        else -> "🌤️"
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "cockpit_periodic_background_sync"
        private const val KEY_ENDPOINT_URL = "endpoint_url"

        fun schedulePeriodicSync(
            context: Context,
            endpointUrl: String,
            intervalMinutes: Long = 15L
        ) {
            val safeInterval = intervalMinutes.coerceAtLeast(15L)
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val inputData = androidx.work.workDataOf(
                KEY_ENDPOINT_URL to endpointUrl
            )

            val request = PeriodicWorkRequestBuilder<CockpitSyncWorker>(
                safeInterval,
                TimeUnit.MINUTES
            )
                .setConstraints(constraints)
                .setInputData(inputData)
                .build()

            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
