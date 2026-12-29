package com.cockpit.garmin

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.Normalizer
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.temporal.ChronoUnit
import java.time.temporal.WeekFields
import java.util.Locale
import java.util.regex.Pattern
import kotlin.math.roundToInt

class CockpitRepository(private val context: Context) {

    data class TracePoint(
        val lat: Double,
        val lon: Double
    )

    data class GarminTrace(
        val activityId: String,
        val name: String,
        val startTimeLocal: String,
        val points: List<TracePoint>
    )

    private val prefs = context.getSharedPreferences("cockpit_prefs", Context.MODE_PRIVATE)

    private val cacheFile: File
        get() = File(context.filesDir, "cockpit_cache.json")

    private val tracesCacheFile: File
        get() = File(context.filesDir, "garmin_traces_cache.json")

    fun getSelectedSecondCity(): String =
        prefs.getString("selected_weather_city", "Grasse")?.trim().orEmpty().ifBlank { "Grasse" }

    fun setSelectedSecondCity(city: String) {
        val clean = city.trim().ifBlank { "Grasse" }
        prefs.edit().putString("selected_weather_city", clean).apply()
    }

    fun formatFrenchDayMonthYear(date: LocalDate): String {
        val dayName = date.format(DateTimeFormatter.ofPattern("EEEE", Locale.FRANCE))
            .lowercase(Locale.FRANCE)
        val shortMonthRaw = date.format(DateTimeFormatter.ofPattern("MMM", Locale.FRANCE))
            .replace(".", "")
            .trim()
        val shortMonth = shortMonthRaw.replaceFirstChar { it.uppercase(Locale.FRANCE) }
        return "$dayName ${date.dayOfMonth} $shortMonth ${date.year}"
    }

    fun loadCached(): CockpitPayload? {
        if (!cacheFile.exists()) return null
        return runCatching {
            val text = cacheFile.readText()
            parsePayload(text, enrichExternalData = false)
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
                if (cacheFile.exists()) cacheFile.delete()
                cacheFile.writeText(body)
                parsePayload(body, enrichExternalData = true)
            }
        }

    suspend fun fetchGarminTraces(
        tracesUrl: String = "https://raw.githubusercontent.com/stefsav/CockpitGarminApp/main/data/garmin_traces.json"
    ): Result<Map<String, GarminTrace>> = withContext(Dispatchers.IO) {
        runCatching {
            val sep = if (tracesUrl.contains("?")) "&" else "?"
            val cacheBustedUrl = "$tracesUrl${sep}t=${System.currentTimeMillis()}"
            val conn = (URL(cacheBustedUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10000
                readTimeout = 15000
                instanceFollowRedirects = true
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()

            if (tracesCacheFile.exists()) tracesCacheFile.delete()
            tracesCacheFile.writeText(body)

            parseGarminTraces(body)
        }
    }

    fun loadCachedGarminTraces(): Map<String, GarminTrace> {
        if (!tracesCacheFile.exists()) return emptyMap()
        return runCatching {
            parseGarminTraces(tracesCacheFile.readText())
        }.getOrDefault(emptyMap())
    }

    private fun parseGarminTraces(raw: String): Map<String, GarminTrace> {
        val root = runCatching { JSONObject(raw) }.getOrNull() ?: return emptyMap()
        val tracesObj = root.optJSONObject("traces") ?: return emptyMap()
        val result = mutableMapOf<String, GarminTrace>()

        val keys = tracesObj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val item = tracesObj.optJSONObject(key) ?: continue
            val ptsArr = item.optJSONArray("points") ?: continue

            val points = buildList {
                for (i in 0 until ptsArr.length()) {
                    val p = ptsArr.optJSONObject(i) ?: continue
                    val lat = p.optDouble("lat", Double.NaN)
                    val lon = p.optDouble("lon", Double.NaN)
                    if (!lat.isNaN() && !lon.isNaN()) {
                        add(TracePoint(lat = lat, lon = lon))
                    }
                }
            }

            if (points.size >= 2) {
                result[key] = GarminTrace(
                    activityId = item.optCleanString("activityId"),
                    name = item.optCleanString("name").ifBlank { key },
                    startTimeLocal = item.optCleanString("startTimeLocal"),
                    points = points
                )
            }
        }
        return result
    }

    private fun parsePayload(raw: String, enrichExternalData: Boolean): CockpitPayload {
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

        val santeArr = findJsonArrayByNormalizedPredicate(root) { it == "sante" }
        val nutritionArr = findJsonArrayByNormalizedPredicate(root) { it == "nutrition" || it.startsWith("nutri") }
        val health = parseHealthSnapshot(santeArr, nutritionArr)

        val runActs = parseActivitiesMatching(root) { n ->
            n == "course" || n == "courses" || n == "runs" || n.startsWith("course")
        }.sortedByLatestFirst()

        val bikeActs = parseActivitiesMatching(root) { n ->
            n == "velo" || n == "bike" || n == "cyclisme" || n == "vtt" || n.startsWith("velo")
        }.sortedByLatestFirst()

        val strengthActs = parseActivitiesMatching(root) { n ->
            n.startsWith("muscu") || n.startsWith("renfo") || n == "strength"
        }.sortedByLatestFirst()

        val hikeActs = parseActivitiesMatching(root) { n ->
            n.startsWith("rando") || n.startsWith("marche") || n == "hike" || n == "trek"
        }.sortedByLatestFirst()

        val yogaActs = parseActivitiesMatching(root) { n ->
            n == "yoga" || n.startsWith("yoga")
        }.sortedByLatestFirst()

        val allActivities = (runActs + bikeActs + strengthActs + hikeActs + yogaActs)
            .sortedByLatestFirst()

        val disciplines = listOf(
            buildDisciplineSummary(
                key = "run",
                title = "Course à pied",
                subtitle = "Route & Trail",
                items = runActs,
                isDistanceSport = true,
                badge = runActs.firstOrNull()?.pace?.takeIf { it.isNotBlank() }?.let { "Moy $it/km" } ?: ""
            ),
            buildDisciplineSummary(
                key = "bike",
                title = "Vélo",
                subtitle = "Route & VTT",
                items = bikeActs,
                isDistanceSport = true,
                badge = bikeActs.firstOrNull()?.speedKmh?.takeIf { it.isNotBlank() }?.let { "$it km/h" } ?: ""
            ),
            buildDisciplineSummary(
                key = "strength",
                title = "Musculation",
                subtitle = "Renfo & Gainage",
                items = strengthActs,
                isDistanceSport = false,
                badge = ""
            ),
            buildDisciplineSummary(
                key = "hike",
                title = "Randonnée",
                subtitle = "Montagne & D+",
                items = hikeActs,
                isDistanceSport = true,
                badge = ""
            ),
            buildDisciplineSummary(
                key = "yoga",
                title = "Yoga",
                subtitle = "Souplesse & Flow",
                items = yogaActs,
                isDistanceSport = false,
                badge = ""
            )
        )

        val baseAgenda = parseAgenda(root, health.date)
        val agenda = if (enrichExternalData) {
            val refDate = LocalDate.now()
            val resolvedNameDay = baseAgenda.nameDay.ifBlank {
                fetchNameDayLabel(refDate) ?: fallbackNameDayForDate(refDate)
            }
            val resolvedHolidays = buildSchoolHolidaysWithCountdown(
                refDate = refDate,
                rawHolidays = baseAgenda.schoolHolidays,
                academie = resolveAcademieFromLocation()
            )
            baseAgenda.copy(
                dateLabel = formatFrenchDayMonthYear(refDate),
                nameDay = resolvedNameDay,
                schoolHolidays = resolvedHolidays
            )
        } else {
            baseAgenda
        }

        val (fallbackStMaurice, fallbackGrasse) = parseWeatherBlocks(root)

        val (weatherPos, weatherSecond) = if (enrichExternalData) {
            fetchOpenMeteoPair(fallbackStMaurice, fallbackGrasse)
        } else {
            fallbackStMaurice to fallbackGrasse
        }

        val totalDistanceKm = allActivities.sumOf {
            it.distanceKm.parseDoubleFrench() ?: 0.0
        }
        val totalElevationGainM = allActivities.sumOf {
            it.elevationGainM.parseDoubleFrench()?.toInt() ?: 0
        }

        val summary = buildString {
            if (health.date.isNotBlank()) append("Santé (${health.date}) • ")
            append(
                "Course: ${runActs.size}, Vélo: ${bikeActs.size}, " +
                    "Muscu: ${strengthActs.size}, Rando: ${hikeActs.size}, Yoga: ${yogaActs.size}"
            )
        }

        return CockpitPayload(
            summaryText = summary,
            rawJson = raw,
            health = health,
            activities = allActivities,
            disciplines = disciplines,
            agenda = agenda,
            weatherSaintMaurice = weatherPos,
            weatherGrasse = weatherSecond,
            totalDistanceKm = totalDistanceKm,
            totalElevationGainM = totalElevationGainM
        )
    }

    // Académie de la position GPS : reverse geocode api-adresse.data.gouv.fr
    // -> code département -> académie. Repli Créteil (Saint-Maurice) si la
    // localisation est absente, refusée ou hors de France.
    private fun resolveAcademieFromLocation(): String {
        val loc = getBestDeviceLocation() ?: return "Créteil"
        val url = "https://api-adresse.data.gouv.fr/reverse/?lat=${loc.latitude}&lon=${loc.longitude}"
        val jsonText = httpGetText(url) ?: return "Créteil"
        val root = runCatching { JSONObject(jsonText) }.getOrNull() ?: return "Créteil"
        val features = root.optJSONArray("features") ?: return "Créteil"
        if (features.length() == 0) return "Créteil"
        val props = features.optJSONObject(0)?.optJSONObject("properties") ?: return "Créteil"
        // context = "94, Val-de-Marne, Île-de-France" ; postcode en secours
        val dept = props.optCleanString("context").substringBefore(",").trim()
            .ifBlank { props.optCleanString("postcode").take(2) }
        return ACADEMIE_PAR_DEPARTEMENT[dept] ?: "Créteil"
    }

    private fun fetchNameDayLabel(date: LocalDate): String? {
        val url = "https://fetedujour.fr/api/${date.monthValue}/${date.dayOfMonth}"
        val text = httpGetText(url) ?: return null
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return null

        if (trimmed.startsWith("{")) {
            val obj = runCatching { JSONObject(trimmed) }.getOrNull()
            val candidate = obj?.optCleanString("name")
                ?.ifBlank { obj.optCleanString("fete") }
                ?.ifBlank { obj.optCleanString("saint") }
            if (!candidate.isNullOrBlank()) return candidate
        }
        return trimmed.takeIf { !it.startsWith("<") && it.length < 80 }
    }

    private fun fallbackNameDayForDate(date: LocalDate): String {
        val key = String.format(Locale.ROOT, "%02d-%02d", date.monthValue, date.dayOfMonth)
        return FRENCH_NAME_DAYS[key] ?: "Fête du jour"
    }

    private fun buildSchoolHolidaysWithCountdown(
        refDate: LocalDate,
        rawHolidays: String,
        academie: String
    ): String {
        val periods = fetchAcademyHolidayPeriods(academie)
            .ifEmpty { if (academie == "Créteil") fallbackZoneCHolidays() else emptyList() }
        val academieSuffix = " • Académie : $academie"
        val activePeriod = periods.firstOrNull { !refDate.isBefore(it.startDate) && !refDate.isAfter(it.endDate) }

        if (rawHolidays.isNotBlank() || activePeriod != null) {
            val label = rawHolidays.ifBlank { activePeriod?.label.orEmpty() }
            val endDate = activePeriod?.endDate
            val remainingText = endDate?.let { end ->
                val daysLeft = ChronoUnit.DAYS.between(refDate, end).coerceAtLeast(0L)
                " (reprise dans $daysLeft j)"
            }.orEmpty()
            return "$label$remainingText$academieSuffix"
        }

        val nextHoliday = periods
            .filter { it.startDate.isAfter(refDate) }
            .minByOrNull { it.startDate }

        return if (nextHoliday != null) {
            val daysUntil = ChronoUnit.DAYS.between(refDate, nextHoliday.startDate).coerceAtLeast(0L)
            val whenText = when (daysUntil) {
                0L -> "aujourd'hui"
                1L -> "demain"
                else -> "dans $daysUntil j"
            }
            "Hors période scolaire • Prochaines : ${nextHoliday.label} $whenText$academieSuffix"
        } else {
            "Hors période scolaire$academieSuffix"
        }
    }

    private data class HolidayPeriod(
        val label: String,
        val startDate: LocalDate,
        val endDate: LocalDate
    )

    private fun fetchAcademyHolidayPeriods(academie: String): List<HolidayPeriod> {
        val whereClause = URLEncoder.encode("academie=\"$academie\"", "UTF-8")
        val url =
            "https://data.education.gouv.fr/api/explore/v2.1/catalog/datasets/fr-en-calendrier-scolaire/records?where=$whereClause&limit=100"
        val jsonText = httpGetText(url) ?: return emptyList()
        val root = runCatching { JSONObject(jsonText) }.getOrNull() ?: return emptyList()
        val results = root.optJSONArray("results") ?: return emptyList()

        val list = mutableListOf<HolidayPeriod>()
        for (i in 0 until results.length()) {
            val item = results.optJSONObject(i) ?: continue
            val desc = item.optCleanString("description")
            val zone = item.optCleanString("zones")
            val startStr = item.optCleanString("start_date")
            val endStr = item.optCleanString("end_date")
            val startDate = startStr.parseIsoOrDateOnly() ?: continue
            val endDate = endStr.parseIsoOrDateOnly() ?: startDate
            val label = if (desc.isNotBlank() && zone.isNotBlank() && !desc.contains(zone, ignoreCase = true)) {
                "$desc ($zone)"
            } else {
                desc.ifBlank { zone.ifBlank { "Vacances scolaires" } }
            }
            list.add(HolidayPeriod(label = label, startDate = startDate, endDate = endDate))
        }
        return list.distinctBy { "${it.label}|${it.startDate}" }
    }

    private fun fallbackZoneCHolidays(): List<HolidayPeriod> = listOf(
        HolidayPeriod("Vacances de la Toussaint (Zone C)", LocalDate.of(2026, 10, 17), LocalDate.of(2026, 11, 1)),
        HolidayPeriod("Vacances de Noël (Zone C)", LocalDate.of(2026, 12, 19), LocalDate.of(2027, 1, 3)),
        HolidayPeriod("Vacances d'Hiver (Zone C)", LocalDate.of(2027, 2, 13), LocalDate.of(2027, 2, 28)),
        HolidayPeriod("Vacances de Printemps (Zone C)", LocalDate.of(2027, 4, 10), LocalDate.of(2027, 4, 25)),
        HolidayPeriod("Vacances d'Été (Zone C)", LocalDate.of(2027, 7, 3), LocalDate.of(2027, 8, 31))
    )

    private fun String.parseIsoOrDateOnly(): LocalDate? {
        if (isBlank()) return null
        val t = trim()
        runCatching { return LocalDate.parse(t.take(10), DateTimeFormatter.ISO_LOCAL_DATE) }
        runCatching {
            val inst = Instant.parse(t)
            return inst.atZone(ZoneId.of("Europe/Paris")).toLocalDate()
        }
        return null
    }

    private fun fetchOpenMeteoPair(
        fallbackFirst: WeatherLocationBlock,
        fallbackSecond: WeatherLocationBlock
    ): Pair<WeatherLocationBlock, WeatherLocationBlock> {
        val loc = getBestDeviceLocation()
        val firstBlock = if (loc != null) {
            val cityLabel = reverseGeocodeCity(loc.latitude, loc.longitude)
                ?.uppercase(Locale.FRANCE)
                ?: "POSITION GPS"
            fetchOpenMeteoForecast(
                lat = loc.latitude,
                lon = loc.longitude,
                cityLabel = cityLabel,
                sideHint = "Gauche"
            ) ?: fallbackFirst.copy(sideHint = "Gauche")
        } else {
            fetchOpenMeteoForecast(
                lat = 48.8178,
                lon = 2.4356,
                cityLabel = "SAINT-MAURICE",
                sideHint = "Gauche"
            ) ?: fallbackFirst.copy(sideHint = "Gauche")
        }

        val chosenCity = getSelectedSecondCity()
        val geocoded = geocodeCity(chosenCity)
        val secondBlock = if (geocoded != null) {
            fetchOpenMeteoForecast(
                lat = geocoded.lat,
                lon = geocoded.lon,
                cityLabel = geocoded.name.uppercase(Locale.FRANCE),
                sideHint = "Droite"
            ) ?: fallbackSecond.copy(sideHint = "Droite")
        } else {
            fallbackSecond.copy(sideHint = "Droite")
        }

        return firstBlock to secondBlock
    }

    private fun getBestDeviceLocation(): Location? {
        val hasFine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasFine && !hasCoarse) return null

        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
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
        return best
    }

    private data class GeocodedPlace(
        val name: String,
        val lat: Double,
        val lon: Double
    )

    private fun geocodeCity(city: String): GeocodedPlace? {
        val encoded = URLEncoder.encode(city.trim(), "UTF-8")
        val url = "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=1&language=fr&format=json"
        val jsonText = httpGetText(url) ?: return null
        val root = runCatching { JSONObject(jsonText) }.getOrNull() ?: return null
        val results = root.optJSONArray("results") ?: return null
        if (results.length() == 0) return null
        val first = results.optJSONObject(0) ?: return null
        val lat = first.optDouble("latitude", Double.NaN)
        val lon = first.optDouble("longitude", Double.NaN)
        if (lat.isNaN() || lon.isNaN()) return null
        val name = first.optCleanString("name").ifBlank { city }
        return GeocodedPlace(name = name, lat = lat, lon = lon)
    }

    private fun reverseGeocodeCity(lat: Double, lon: Double): String? {
        val url = "https://geocoding-api.open-meteo.com/v1/reverse?latitude=$lat&longitude=$lon&count=1&language=fr&format=json"
        val jsonText = httpGetText(url) ?: return null
        val root = runCatching { JSONObject(jsonText) }.getOrNull() ?: return null
        val results = root.optJSONArray("results") ?: return null
        if (results.length() == 0) return null
        return results.optJSONObject(0)?.optCleanString("name")?.takeIf { it.isNotBlank() }
    }

    private fun fetchOpenMeteoForecast(
        lat: Double,
        lon: Double,
        cityLabel: String,
        sideHint: String
    ): WeatherLocationBlock? {
        val url =
            "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
                "&hourly=temperature_2m,precipitation_probability,wind_speed_10m,weather_code" +
                "&timezone=Europe%2FParis&forecast_days=2"
        val jsonText = httpGetText(url) ?: return null
        val root = runCatching { JSONObject(jsonText) }.getOrNull() ?: return null
        val hourly = root.optJSONObject("hourly") ?: return null

        val times = hourly.optJSONArray("time") ?: return null
        val temps = hourly.optJSONArray("temperature_2m")
        val rains = hourly.optJSONArray("precipitation_probability")
        val winds = hourly.optJSONArray("wind_speed_10m")
        val codes = hourly.optJSONArray("weather_code")

        val now = LocalDateTime.now()
        val slots = mutableListOf<WeatherSlot>()

        for (i in 0 until times.length()) {
            val isoTime = times.optString(i, "")
            val dt = runCatching { LocalDateTime.parse(isoTime, DateTimeFormatter.ISO_LOCAL_DATE_TIME) }.getOrNull()
            if (dt != null && dt.isBefore(now.minusMinutes(10))) continue

            val hourLabel = dt?.let { String.format(Locale.FRANCE, "%02dh", it.hour) }
                ?: (isoTime.takeLast(5).take(2) + "h")
            val tempVal = temps?.optDouble(i, Double.NaN)?.takeIf { !it.isNaN() }
                ?.let { "${it.roundToInt()}°C" } ?: ""
            val rainVal = rains?.optDouble(i, Double.NaN)?.takeIf { !it.isNaN() }
                ?.let { "${it.roundToInt()}%" } ?: ""
            val windVal = winds?.optDouble(i, Double.NaN)?.takeIf { !it.isNaN() }
                ?.let { "${it.roundToInt()} km/h" } ?: ""
            val wCode = codes?.optInt(i, -1) ?: -1
            val condIcon = wmoCodeToIcon(wCode)

            slots.add(
                WeatherSlot(
                    hour = hourLabel,
                    tempC = tempVal,
                    rainPct = rainVal,
                    windKmh = windVal,
                    condition = condIcon
                )
            )
            if (slots.size >= 2) break
        }

        if (slots.isEmpty()) return null
        return WeatherLocationBlock(
            city = cityLabel,
            sideHint = sideHint,
            slots = slots
        )
    }

    private fun wmoCodeToIcon(code: Int): String = when (code) {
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

    private fun httpGetText(urlStr: String): String? = runCatching {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8000
            readTimeout = 10000
            instanceFollowRedirects = true
        }
        val text = conn.inputStream.bufferedReader().use { it.readText() }
        conn.disconnect()
        text
    }.getOrNull()

    private fun normalizeKey(key: String): String {
        val temp = Normalizer.normalize(key.lowercase(Locale.FRANCE).trim(), Normalizer.Form.NFD)
        return temp.replace("\\p{Mn}+".toRegex(), "")
    }

    private fun findJsonArrayByNormalizedPredicate(
        root: JSONObject,
        predicate: (String) -> Boolean
    ): JSONArray? {
        val iterator = root.keys()
        while (iterator.hasNext()) {
            val k = iterator.next()
            if (predicate(normalizeKey(k))) {
                val arr = root.optJSONArray(k)
                if (arr != null) return arr
            }
        }
        return null
    }

    private fun parseActivitiesMatching(
        root: JSONObject,
        predicate: (String) -> Boolean
    ): List<ActivityItem> {
        val iterator = root.keys()
        while (iterator.hasNext()) {
            val k = iterator.next()
            if (predicate(normalizeKey(k))) {
                val arr = root.optJSONArray(k)
                if (arr != null && arr.length() > 0) {
                    val parsed = parseActivityArray(arr)
                    if (parsed.isNotEmpty()) return parsed
                }
                val obj = root.optJSONObject(k)
                if (obj != null) {
                    val item = parseSingleActivityObject(obj, 0)
                    if (item != null) return listOf(item)
                }
            }
        }
        return emptyList()
    }

    private data class IndexedActivity(
        val indexInSheet: Int,
        val item: ActivityItem
    )

    private fun List<ActivityItem>.sortedByLatestFirst(): List<ActivityItem> {
        val indexed = mapIndexed { idx, act -> IndexedActivity(idx, act) }
        return indexed.sortedWith { a, b ->
            val da = a.item.date.parseFlexibleDateOrNull()
            val db = b.item.date.parseFlexibleDateOrNull()
            when {
                da != null && db != null && da != db -> db.compareTo(da)
                da != null && db == null -> -1
                da == null && db != null -> 1
                else -> b.indexInSheet.compareTo(a.indexInSheet)
            }
        }.map { it.item }
    }

    private fun parseActivityArray(arr: JSONArray): List<ActivityItem> {
        val result = mutableListOf<ActivityItem>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val item = parseSingleActivityObject(obj, i)
            if (item != null) result.add(item)
        }
        return result
    }

    private fun extractTimeLabel(rawDateOrTime: String): String {
        val trimmed = rawDateOrTime.trim()
        if (trimmed.isBlank()) return ""

        val matcher = Pattern.compile("(?<!\\d)([01]?\\d|2[0-3])[:h]([0-5]\\d)(?::[0-5]\\d)?(?!\\d)").matcher(trimmed)
        if (matcher.find()) {
            val h = matcher.group(1)?.toIntOrNull() ?: return ""
            val m = matcher.group(2)?.toIntOrNull() ?: return ""
            if (h == 0 && m == 0 && (trimmed.contains("T00:00") || trimmed.endsWith(" 00:00") || trimmed.endsWith(" 00:00:00"))) {
                return ""
            }
            return String.format(Locale.FRANCE, "%02dh%02d", h, m)
        }

        runCatching {
            val ldt = LocalDateTime.parse(trimmed, DateTimeFormatter.ISO_LOCAL_DATE_TIME)
            if (ldt.toLocalTime() != LocalTime.MIDNIGHT) {
                return String.format(Locale.FRANCE, "%02dh%02d", ldt.hour, ldt.minute)
            }
        }
        return ""
    }

    private fun formatDurationLabel(rawDuration: String): String {
        if (rawDuration.isBlank()) return ""
        val trimmed = rawDuration.trim()
        if (trimmed.startsWith("1899-12-30")) {
            val timePart = extractTimeLabel(trimmed)
            return if (timePart.isNotBlank()) timePart.replace("h", " min ") + " s" else ""
        }
        if (trimmed.contains("min", ignoreCase = true) || trimmed.contains("h", ignoreCase = true)) {
            return trimmed
        }
        val num = trimmed.parseDoubleFrench() ?: return trimmed
        val totalSec = num.roundToInt()
        if (totalSec <= 0) return ""
        val hours = totalSec / 3600
        val minutes = (totalSec % 3600) / 60
        return if (hours > 0) {
            String.format(Locale.FRANCE, "%dh%02d", hours, minutes)
        } else {
            val remSec = totalSec % 60
            if (minutes > 0) "${minutes} min" else "${remSec} s"
        }
    }

    private fun parseSingleActivityObject(obj: JSONObject, rowIndex: Int): ActivityItem? {
        val title = obj.optCleanString("Titre")
        val dist = obj.optCleanString("Distance_km")
        val type = obj.optCleanString("Type")
        val date = obj.optCleanString("Date")
        val tonnage = obj.optCleanString("Tonnage_kg")
        val duration = obj.optCleanString("Duree_sec")
            .ifBlank { obj.optCleanString("Duree") }
            .ifBlank { obj.optCleanString("Temps") }
        if (title.isBlank() && dist.isBlank() && type.isBlank() && date.isBlank() && tonnage.isBlank() && duration.isBlank()) {
            return null
        }

        val denivele = obj.optCleanString("Denivele_m")
            .ifBlank { obj.optCleanString("Denivele_pos_m") }

        val rawHour = obj.optCleanString("Heure")
            .ifBlank { obj.optCleanString("Heure_debut") }
            .ifBlank { obj.optCleanString("Start_time") }
            .ifBlank { obj.optCleanString("startTimeLocal") }
            .ifBlank { obj.optCleanString("Date_heure") }
        val timeLabel = extractTimeLabel(rawHour).ifBlank { extractTimeLabel(date) }

        val parsedDate = date.parseFlexibleDateOrNull()
        val baseDateLabel = parsedDate?.let { formatFrenchDayMonthYear(it) } ?: date
        val formattedDate = if (timeLabel.isNotBlank() && !baseDateLabel.contains(timeLabel)) {
            "$baseDateLabel • $timeLabel"
        } else {
            baseDateLabel
        }

        val durationFormatted = formatDurationLabel(duration)
        val eventType = obj.optCleanString("Type_evenement")

        return ActivityItem(
            date = formattedDate,
            title = title.ifBlank { type.ifBlank { "Séance" } },
            type = type,
            distanceKm = formatDistance(dist),
            durationSec = durationFormatted,
            pace = obj.optCleanString("Allure_moy"),
            speedKmh = obj.optCleanString("Vitesse_moy"),
            elevationGainM = denivele,
            avgHrBpm = obj.optCleanString("FC_moy"),
            maxHrBpm = obj.optCleanString("FC_max"),
            avgCadence = obj.optCleanString("Cadence_moy"),
            tonnageKg = tonnage,
            caloriesKcal = obj.optCleanString("Calories_kcal"),
            primaryMuscles = obj.optCleanString("Muscles_principaux"),
            secondaryMuscles = obj.optCleanString("Muscles_secondaires"),
            eventType = eventType
        )
    }

    private data class DatedMetricValue(
        val value: String,
        val shortDate: String
    )

    private fun formatShortDate(rawDate: String): String {
        val parsed = rawDate.parseFlexibleDateOrNull() ?: return ""
        return String.format(Locale.FRANCE, "%02d/%02d", parsed.dayOfMonth, parsed.monthValue)
    }

    private fun findLatestValueWithDate(objects: List<JSONObject>, key: String): DatedMetricValue {
        for (i in objects.indices.reversed()) {
            val obj = objects[i]
            val value = obj.optCleanString(key)
            if (value.isNotBlank()) {
                return DatedMetricValue(
                    value = value,
                    shortDate = formatShortDate(obj.optCleanString("Date"))
                )
            }
        }
        return DatedMetricValue(value = "", shortDate = "")
    }

    private fun parseHealthSnapshot(
        santeArr: JSONArray?,
        nutritionArr: JSONArray? = null
    ): HealthSnapshot {
        val santeObjects = if (santeArr != null && santeArr.length() > 0) {
            buildList {
                for (i in 0 until santeArr.length()) {
                    val obj = santeArr.optJSONObject(i)
                    if (obj != null) add(obj)
                }
            }
        } else {
            emptyList()
        }

        val nutriObjects = if (nutritionArr != null && nutritionArr.length() > 0) {
            buildList {
                for (i in 0 until nutritionArr.length()) {
                    val obj = nutritionArr.optJSONObject(i)
                    if (obj != null) add(obj)
                }
            }
        } else {
            emptyList()
        }

        if (santeObjects.isEmpty() && nutriObjects.isEmpty()) return HealthSnapshot()

        val latest = santeObjects.lastOrNull() ?: JSONObject()
        val rawDate = latest.optCleanString("Date")
        val date = rawDate.parseFlexibleDateOrNull()?.let { formatFrenchDayMonthYear(it) } ?: rawDate

        val sysMetric = findLatestValueWithDate(santeObjects, "Tension_sys")
        val diaMetric = findLatestValueWithDate(santeObjects, "Tension_dia")
        val bp = if (sysMetric.value.isNotBlank() && diaMetric.value.isNotBlank()) {
            "${sysMetric.value}/${diaMetric.value}"
        } else {
            sysMetric.value.ifBlank { diaMetric.value }
        }
        val bpDate = sysMetric.shortDate.ifBlank { diaMetric.shortDate }

        val weightMetric = findLatestValueWithDate(santeObjects, "Poids_kg")
        val bodyFatMetric = findLatestValueWithDate(santeObjects, "Masse_grasse_pct")
        val caloriesMetric = findLatestValueWithDate(santeObjects, "Calories_kcal")
        val restingHrMetric = findLatestValueWithDate(santeObjects, "FC_repos_bpm")
        val hrvMetric = findLatestValueWithDate(santeObjects, "VFC_ms")
        val hrvStatusMetric = findLatestValueWithDate(santeObjects, "Statut_VFC")
        val stressMetric = findLatestValueWithDate(santeObjects, "Stress")
        val bodyBatteryMetric = findLatestValueWithDate(santeObjects, "Body_battery")
        val stepsMetric = findLatestValueWithDate(santeObjects, "Pas")
        val sleepMetric = findLatestValueWithDate(santeObjects, "Sommeil_h")
        val sleepScoreMetric = findLatestValueWithDate(santeObjects, "Score_sommeil")
        val hydrationMetric = findLatestValueWithDate(santeObjects, "Hydratation_L")
        val floorsMetric = findLatestValueWithDate(santeObjects, "Etages_montes")
        val fitnessAgeMetric = findLatestValueWithDate(santeObjects, "Age_physique")
        val vo2MaxMetric = findLatestValueWithDate(santeObjects, "VO2max")
        val enduranceMetric = findLatestValueWithDate(santeObjects, "Score_endurance")
        val hillMetric = findLatestValueWithDate(santeObjects, "Score_montee")
        val spo2Metric = findLatestValueWithDate(santeObjects, "SpO2").takeIf { it.value.isNotBlank() }
            ?: findLatestValueWithDate(santeObjects, "SpO2_pct").takeIf { it.value.isNotBlank() }
            ?: findLatestValueWithDate(santeObjects, "Saturation_O2")

        val today = LocalDate.now()
        val todayShort = String.format(Locale.FRANCE, "%02d/%02d", today.dayOfMonth, today.monthValue)

        val todayNutriObj = nutriObjects.lastOrNull { obj ->
            obj.optCleanString("Date").parseFlexibleDateOrNull() == today
        }

        val nutriDateFormatted = todayShort
        val nutriKcal = todayNutriObj?.optCleanString("Calories_kcal")?.ifBlank { "0" } ?: "0"
        val nutriCarbs = todayNutriObj?.optCleanString("Glucides_g").orEmpty()
        val nutriProtein = todayNutriObj?.optCleanString("Proteines_g").orEmpty()
        val nutriFat = todayNutriObj?.optCleanString("Lipides_g").orEmpty()
        val mealsSummary = buildMealsSummary(todayNutriObj)

        return HealthSnapshot(
            date = date,
            weightKg = weightMetric.value,
            weightDate = weightMetric.shortDate,
            bodyFatPct = bodyFatMetric.value,
            bodyFatDate = bodyFatMetric.shortDate,
            caloriesKcal = caloriesMetric.value,
            caloriesDate = caloriesMetric.shortDate,
            restingHrBpm = restingHrMetric.value,
            restingHrDate = restingHrMetric.shortDate,
            hrvMs = hrvMetric.value,
            hrvStatus = hrvStatusMetric.value,
            hrvDate = hrvMetric.shortDate.ifBlank { hrvStatusMetric.shortDate },
            stress = stressMetric.value,
            stressDate = stressMetric.shortDate,
            bodyBattery = bodyBatteryMetric.value,
            bodyBatteryDate = bodyBatteryMetric.shortDate,
            steps = stepsMetric.value,
            stepsDate = stepsMetric.shortDate,
            sleepHours = sleepMetric.value,
            sleepScore = sleepScoreMetric.value,
            sleepDate = sleepMetric.shortDate.ifBlank { sleepScoreMetric.shortDate },
            hydrationL = hydrationMetric.value,
            hydrationDate = hydrationMetric.shortDate,
            bloodPressure = bp,
            bloodPressureDate = bpDate,
            floorsClimbed = floorsMetric.value,
            floorsDate = floorsMetric.shortDate,
            fitnessAge = fitnessAgeMetric.value,
            fitnessAgeDate = fitnessAgeMetric.shortDate,
            vo2Max = vo2MaxMetric.value,
            vo2MaxDate = vo2MaxMetric.shortDate,
            enduranceScore = enduranceMetric.value,
            enduranceScoreDate = enduranceMetric.shortDate,
            hillScore = hillMetric.value,
            hillScoreDate = hillMetric.shortDate,
            nutritionDate = nutriDateFormatted,
            nutritionCaloriesKcal = nutriKcal,
            nutritionCarbsG = nutriCarbs,
            nutritionProteinG = nutriProtein,
            nutritionFatG = nutriFat,
            nutritionMealsSummary = mealsSummary,
            spo2Pct = spo2Metric.value,
            spo2Date = spo2Metric.shortDate
        )
    }

    private fun buildMealsSummary(nutriObj: JSONObject?): String {
        if (nutriObj == null) return ""
        val parts = mutableListOf<String>()

        fun addMeal(prefix: String, label: String) {
            val kcal = nutriObj.optCleanString("${prefix}_kcal").parseDoubleFrench()
            if (kcal != null && kcal > 0.0) {
                parts.add("$label ${kcal.roundToInt()}")
            }
        }

        addMeal("Pdej", "P.déj")
        addMeal("Dej", "Déj")
        addMeal("Encas", "Encas")
        addMeal("Diner", "Dîner")

        return parts.joinToString(" • ")
    }

    private fun buildDisciplineSummary(
        key: String,
        title: String,
        subtitle: String,
        items: List<ActivityItem>,
        isDistanceSport: Boolean,
        badge: String
    ): DisciplineSummary {
        val latest = items.firstOrNull()
        val referenceDate = items.mapNotNull { it.date.parseFlexibleDateOrNull() }.maxOrNull()
            ?: LocalDate.now()
        val weekFields = WeekFields.of(Locale.FRANCE)
        val refWeek = referenceDate.get(weekFields.weekOfWeekBasedYear())
        val refWeekYear = referenceDate.get(weekFields.weekBasedYear())
        val monthLabel = referenceDate.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.FRANCE))
            .replaceFirstChar { it.uppercase(Locale.FRANCE) }
        val weekLabel = "S$refWeek"
        val yearLabel = "Année ${referenceDate.year}"

        val monthActs = items.filter { act ->
            val d = act.date.parseFlexibleDateOrNull() ?: return@filter false
            d.year == referenceDate.year && d.month == referenceDate.month
        }
        val weekActs = items.filter { act ->
            val d = act.date.parseFlexibleDateOrNull() ?: return@filter false
            d.get(weekFields.weekBasedYear()) == refWeekYear &&
                d.get(weekFields.weekOfWeekBasedYear()) == refWeek
        }
        val yearActs = items.filter { act ->
            val d = act.date.parseFlexibleDateOrNull() ?: return@filter false
            d.year == referenceDate.year
        }

        fun makeTotal(label: String, subLabel: String, list: List<ActivityItem>): PeriodTotal {
            return if (isDistanceSport) {
                val km = list.sumOf { it.distanceKm.parseDoubleFrench() ?: 0.0 }
                val denivele = list.sumOf { it.elevationGainM.parseDoubleFrench() ?: 0.0 }
                PeriodTotal(
                    label = label,
                    subLabel = subLabel,
                    primaryValue = String.format(Locale.FRANCE, "%.1f km", km),
                    secondaryValue = if (denivele > 0.0) String.format(Locale.FRANCE, "D+ %.0f m", denivele) else ""
                )
            } else {
                val tonnage = list.sumOf { it.tonnageKg.parseDoubleFrench() ?: 0.0 }
                val secText = if (tonnage > 0.0) {
                    String.format(Locale.FRANCE, "%.0f kg", tonnage)
                } else {
                    ""
                }
                PeriodTotal(
                    label = label,
                    subLabel = subLabel,
                    primaryValue = "${list.size} séances",
                    secondaryValue = secText
                )
            }
        }

        return DisciplineSummary(
            key = key,
            title = title,
            subtitle = subtitle,
            badgeValue = badge,
            latestActivity = latest,
            monthTotal = makeTotal("MOIS", monthLabel, monthActs),
            weekTotal = makeTotal("SEMAINE", weekLabel, weekActs),
            yearTotal = makeTotal("ANNÉE EN COURS", yearLabel, yearActs),
            allTimeTotal = makeTotal("TOTAL", "Depuis le début", items)
        )
    }

    private fun parseAgenda(root: JSONObject, fallbackDate: String): AgendaContext {
        val agendaObj = root.optJSONObject("agenda") ?: root.optJSONObject("infos") ?: JSONObject()
        val rawDate = agendaObj.optCleanString("date")
            .ifBlank { root.optCleanString("date") }
            .ifBlank { fallbackDate }
        val parsedRefDate = rawDate.parseFlexibleDateOrNull() ?: LocalDate.now()
        val dateLabel = formatFrenchDayMonthYear(parsedRefDate)

        val nameDay = agendaObj.optCleanString("fete")
            .ifBlank { agendaObj.optCleanString("fete_du_jour") }
            .ifBlank { agendaObj.optCleanString("saint") }
            .ifBlank { root.optCleanString("fete") }

        val holidays = agendaObj.optCleanString("vacances")
            .ifBlank { agendaObj.optCleanString("vacances_scolaires") }
            .ifBlank { agendaObj.optCleanString("zone") }
            .ifBlank { root.optCleanString("vacances") }

        val goalsArr = agendaObj.optJSONArray("objectifs")
            ?: agendaObj.optJSONArray("courses")
            ?: agendaObj.optJSONArray("evenements")
            ?: root.optJSONArray("objectifs")
            ?: root.optJSONArray("courses")
            ?: root.optJSONArray("evenements")

        data class SortableGoal(val targetDate: LocalDate?, val goal: RaceGoal)

        val rawGoals = mutableListOf<SortableGoal>()
        if (goalsArr != null) {
            for (i in 0 until goalsArr.length()) {
                val obj = goalsArr.optJSONObject(i) ?: continue
                val title = obj.optCleanString("titre").ifBlank { obj.optCleanString("nom") }
                if (title.isBlank()) continue

                val rawGoalDate = obj.optCleanString("date_heure").ifBlank { obj.optCleanString("date") }
                val parsedGoalDate = rawGoalDate.parseFlexibleDateOrNull()
                val formattedGoalDate = parsedGoalDate?.let { formatFrenchDayMonthYear(it) } ?: rawGoalDate

                val explicitCountdown = obj.optCleanString("compte_a_rebours")
                    .ifBlank { obj.optCleanString("j_moins") }

                val computedCountdown = explicitCountdown.ifBlank {
                    if (parsedGoalDate != null) {
                        val days = ChronoUnit.DAYS.between(parsedRefDate, parsedGoalDate)
                        when {
                            days > 0L -> "J-$days"
                            days == 0L -> "Aujourd'hui"
                            else -> "J+${-days}"
                        }
                    } else {
                        ""
                    }
                }

                rawGoals.add(
                    SortableGoal(
                        targetDate = parsedGoalDate,
                        goal = RaceGoal(
                            countdown = computedCountdown,
                            indexLabel = "",
                            title = title,
                            dateTime = formattedGoalDate,
                            location = obj.optCleanString("lieu"),
                            description = obj.optCleanString("description")
                        )
                    )
                )
            }
        }

        val sortedGoals = rawGoals
            .sortedWith { a, b ->
                when {
                    a.targetDate != null && b.targetDate != null -> a.targetDate.compareTo(b.targetDate)
                    a.targetDate != null && b.targetDate == null -> -1
                    a.targetDate == null && b.targetDate != null -> 1
                    else -> 0
                }
            }
            .mapIndexed { idx, entry ->
                entry.goal.copy(indexLabel = "${idx + 1} / ${rawGoals.size}")
            }

        return AgendaContext(
            dateLabel = dateLabel,
            nameDay = nameDay,
            schoolHolidays = holidays,
            goals = sortedGoals
        )
    }

    private fun parseWeatherBlocks(root: JSONObject): Pair<WeatherLocationBlock, WeatherLocationBlock> {
        val meteoObj = root.optJSONObject("meteo") ?: JSONObject()
        val stMauriceBlock = parseSingleWeatherBlock(
            obj = meteoObj.optJSONObject("saint_maurice") ?: meteoObj.optJSONObject("saintMaurice"),
            defaultCity = "SAINT-MAURICE",
            sideHint = "Gauche"
        )
        val grasseBlock = parseSingleWeatherBlock(
            obj = meteoObj.optJSONObject("grasse"),
            defaultCity = "GRASSE",
            sideHint = "Droite"
        )
        return stMauriceBlock to grasseBlock
    }

    private fun parseSingleWeatherBlock(
        obj: JSONObject?,
        defaultCity: String,
        sideHint: String
    ): WeatherLocationBlock {
        if (obj == null) {
            return WeatherLocationBlock(city = defaultCity, sideHint = sideHint)
        }
        val city = obj.optCleanString("ville").ifBlank { defaultCity }.uppercase(Locale.FRANCE)
        val slotsArr = obj.optJSONArray("creneaux") ?: obj.optJSONArray("horaires") ?: obj.optJSONArray("slots")
        val slots = mutableListOf<WeatherSlot>()
        if (slotsArr != null) {
            for (i in 0 until slotsArr.length()) {
                val slotObj = slotsArr.optJSONObject(i) ?: continue
                slots.add(
                    WeatherSlot(
                        hour = slotObj.optCleanString("heure"),
                        tempC = slotObj.optCleanString("temp_c").ifBlank { slotObj.optCleanString("temperature") },
                        rainPct = slotObj.optCleanString("pluie_pct").ifBlank { slotObj.optCleanString("pluie") },
                        windKmh = slotObj.optCleanString("vent_kmh").ifBlank { slotObj.optCleanString("vent") },
                        condition = slotObj.optCleanString("condition").ifBlank { slotObj.optCleanString("icone") }
                    )
                )
            }
        }
        return WeatherLocationBlock(city = city, sideHint = sideHint, slots = slots.take(2))
    }

    private fun formatDistance(rawDist: String): String {
        val parsed = rawDist.parseDoubleFrench() ?: return rawDist
        return String.format(Locale.FRANCE, "%.2f", parsed)
    }

    private fun String.parseDoubleFrench(): Double? =
        replace(",", ".").replace("[^0-9.-]".toRegex(), "").toDoubleOrNull()

    private fun String.parseFlexibleDateOrNull(): LocalDate? {
        if (isBlank()) return null
        val trimmedVal = trim()
        val prefix = trimmedVal.take(10)
        val numericPatterns = listOf(
            DateTimeFormatter.ISO_LOCAL_DATE,
            DateTimeFormatter.ofPattern("yyyy.MM.dd"),
            DateTimeFormatter.ofPattern("dd.MM.yyyy"),
            DateTimeFormatter.ofPattern("d.M.yyyy"),
            DateTimeFormatter.ofPattern("dd/MM/yyyy"),
            DateTimeFormatter.ofPattern("d/M/yyyy"),
            DateTimeFormatter.ofPattern("dd-MM-yyyy"),
            DateTimeFormatter.ofPattern("d-M-yyyy")
        )
        for (formatter in numericPatterns) {
            try {
                return LocalDate.parse(prefix, formatter)
            } catch (_: DateTimeParseException) {
            }
        }

        val normalizedFr = Normalizer.normalize(trimmedVal.lowercase(Locale.FRANCE), Normalizer.Form.NFD)
            .replace("\\p{Mn}+".toRegex(), "")
            .replace(".", "")
            .replace(",", " ")
            .replace("\\s+".toRegex(), " ")
            .trim()

        val monthAliases = mapOf(
            "janv" to "janvier",
            "fevr" to "fevrier",
            "mars" to "mars",
            "avr" to "avril",
            "mai" to "mai",
            "juin" to "juin",
            "juil" to "juillet",
            "aout" to "aout",
            "sept" to "septembre",
            "oct" to "octobre",
            "nov" to "novembre",
            "dec" to "decembre"
        )

        val withoutDay = normalizedFr.replace(
            "^(lundi|mardi|mercredi|jeudi|vendredi|samedi|dimanche)\\s+".toRegex(),
            ""
        )
        val parts = withoutDay.split(" ")
        if (parts.size >= 3) {
            val day = parts[0].toIntOrNull()
            val rawMonth = parts[1]
            val year = parts[2].toIntOrNull()
            val fullMonth = monthAliases[rawMonth] ?: rawMonth
            val monthNum = when (fullMonth) {
                "janvier" -> 1
                "fevrier" -> 2
                "mars" -> 3
                "avril" -> 4
                "mai" -> 5
                "juin" -> 6
                "juillet" -> 7
                "aout" -> 8
                "septembre" -> 9
                "octobre" -> 10
                "novembre" -> 11
                "decembre" -> 12
                else -> null
            }
            if (day != null && monthNum != null && year != null) {
                runCatching { return LocalDate.of(year, monthNum, day) }
            }
        }
        return null
    }

    private fun JSONObject.optCleanString(key: String): String {
        if (isNull(key)) return ""
        val value = opt(key)?.toString()?.trim() ?: return ""
        return if (value.equals("null", ignoreCase = true)) "" else value
    }

    companion object {

        val ACADEMIE_PAR_DEPARTEMENT: Map<String, String> = mapOf(
            "01" to "Lyon", "02" to "Amiens", "03" to "Clermont-Ferrand",
            "04" to "Aix-Marseille", "05" to "Aix-Marseille", "06" to "Nice",
            "07" to "Grenoble", "08" to "Reims", "09" to "Toulouse",
            "10" to "Reims", "11" to "Montpellier", "12" to "Toulouse",
            "13" to "Aix-Marseille", "14" to "Normandie", "15" to "Clermont-Ferrand",
            "16" to "Poitiers", "17" to "Poitiers", "18" to "Orléans-Tours",
            "19" to "Limoges", "2A" to "Corse", "2B" to "Corse",
            "21" to "Dijon", "22" to "Rennes", "23" to "Limoges",
            "24" to "Bordeaux", "25" to "Besançon", "26" to "Grenoble",
            "27" to "Normandie", "28" to "Orléans-Tours", "29" to "Rennes",
            "30" to "Montpellier", "31" to "Toulouse", "32" to "Toulouse",
            "33" to "Bordeaux", "34" to "Montpellier", "35" to "Rennes",
            "36" to "Orléans-Tours", "37" to "Orléans-Tours", "38" to "Grenoble",
            "39" to "Besançon", "40" to "Bordeaux", "41" to "Orléans-Tours",
            "42" to "Lyon", "43" to "Clermont-Ferrand", "44" to "Nantes",
            "45" to "Orléans-Tours", "46" to "Toulouse", "47" to "Bordeaux",
            "48" to "Montpellier", "49" to "Nantes", "50" to "Normandie",
            "51" to "Reims", "52" to "Reims", "53" to "Nantes",
            "54" to "Nancy-Metz", "55" to "Nancy-Metz", "56" to "Rennes",
            "57" to "Nancy-Metz", "58" to "Dijon", "59" to "Lille",
            "60" to "Amiens", "61" to "Normandie", "62" to "Lille",
            "63" to "Clermont-Ferrand", "64" to "Bordeaux", "65" to "Toulouse",
            "66" to "Montpellier", "67" to "Strasbourg", "68" to "Strasbourg",
            "69" to "Lyon", "70" to "Besançon", "71" to "Dijon",
            "72" to "Nantes", "73" to "Grenoble", "74" to "Grenoble",
            "75" to "Paris", "76" to "Normandie", "77" to "Créteil",
            "78" to "Versailles", "79" to "Poitiers", "80" to "Amiens",
            "81" to "Toulouse", "82" to "Toulouse", "83" to "Nice",
            "84" to "Aix-Marseille", "85" to "Nantes", "86" to "Poitiers",
            "87" to "Limoges", "88" to "Nancy-Metz", "89" to "Dijon",
            "90" to "Besançon", "91" to "Versailles", "92" to "Versailles",
            "93" to "Créteil", "94" to "Créteil", "95" to "Versailles",
            "971" to "Guadeloupe", "972" to "Martinique", "973" to "Guyane",
            "974" to "La Réunion", "976" to "Mayotte"
        )
            private val FRENCH_NAME_DAYS = mapOf(
            "01-01" to "Jour de l'An • Marie", "01-02" to "Basile", "01-03" to "Geneviève", "01-04" to "Odilon",
            "01-05" to "Édouard", "01-06" to "Mélanie", "01-07" to "Raymond", "01-08" to "Lucien",
            "01-09" to "Alix", "01-10" to "Guillaume", "01-11" to "Paulin", "01-12" to "Tatiana",
            "01-13" to "Yvette", "01-14" to "Nina", "01-15" to "Rémi", "01-16" to "Marcel",
            "01-17" to "Roseline", "01-18" to "Prisca", "01-19" to "Marius", "01-20" to "Sébastien",
            "01-21" to "Agnès", "01-22" to "Vincent", "01-23" to "Barnard", "01-24" to "François",
            "01-25" to "Éric", "01-26" to "Séverin", "01-27" to "Adèle", "01-28" to "Thomas",
            "01-29" to "Gildas", "01-30" to "Martine", "01-31" to "Marcelle",
            "02-01" to "Ella", "02-02" to "Théophane", "02-03" to "Blaise", "02-04" to "Véronique",
            "02-05" to "Agathe", "02-06" to "Gaston", "02-07" to "Eugénie", "02-08" to "Jacqueline",
            "02-09" to "Apolline", "02-10" to "Arnaud", "02-11" to "Notre-Dame de Lourdes", "02-12" to "Félix",
            "02-13" to "Béatrice", "02-14" to "Valentin", "02-15" to "Claude", "02-16" to "Julienne",
            "02-17" to "Alexis", "02-18" to "Bernadette", "02-19" to "Gabin", "02-20" to "Aimée",
            "02-21" to "Damien", "02-22" to "Isabelle", "02-23" to "Lazare", "02-24" to "Modeste",
            "02-25" to "Roméo", "02-26" to "Nestor", "02-27" to "Honorine", "02-28" to "Romain", "02-29" to "Auguste",
            "03-01" to "Aubin", "03-02" to "Charles", "03-03" to "Guénolé", "03-04" to "Casimir",
            "03-05" to "Olive", "03-06" to "Colette", "03-07" to "Félicité", "03-08" to "Jean de Dieu",
            "03-09" to "Françoise", "03-10" to "Vivien", "03-11" to "Rosine", "03-12" to "Justine",
            "03-13" to "Rodrigue", "03-14" to "Mathilde", "03-15" to "Louise", "03-16" to "Bénédicte",
            "03-17" to "Patrick", "03-18" to "Cyrille", "03-19" to "Joseph", "03-20" to "Herbert",
            "03-21" to "Clémence", "03-22" to "Léa", "03-23" to "Victorien", "03-24" to "Catherine",
            "03-25" to "Humbert", "03-26" to "Larissa", "03-27" to "Habib", "03-28" to "Gontran",
            "03-29" to "Gwladys", "03-30" to "Amédée", "03-31" to "Benjamin",
            "04-01" to "Hugues", "04-02" to "Sandrine", "04-03" to "Richard", "04-04" to "Isidore",
            "04-05" to "Irène", "04-06" to "Marcellin", "04-07" to "Jean-Baptiste", "04-08" to "Julie",
            "04-09" to "Gautier", "04-10" to "Fulbert", "04-11" to "Stanislas", "04-12" to "Jules",
            "04-13" to "Ida", "04-14" to "Maxime", "04-15" to "Paterne", "04-16" to "Benoît-Joseph",
            "04-17" to "Anicet", "04-18" to "Parfait", "04-19" to "Emma", "04-20" to "Odette",
            "04-21" to "Anselme", "04-22" to "Alexandre", "04-23" to "Georges", "04-24" to "Fidèle",
            "04-25" to "Marc", "04-26" to "Alida", "04-27" to "Zita", "04-28" to "Valérie",
            "04-29" to "Catherine", "04-30" to "Robert",
            "05-01" to "Jérémie • Fête du Travail", "05-02" to "Boris", "05-03" to "Philippe", "05-04" to "Sylvain",
            "05-05" to "Judith", "05-06" to "Prudence", "05-07" to "Gisèle", "05-08" to "Désiré",
            "05-09" to "Pacôme", "05-10" to "Solange", "05-11" to "Estelle", "05-12" to "Achille",
            "05-13" to "Rolande", "05-14" to "Matthias", "05-15" to "Denise", "05-16" to "Honoré",
            "05-17" to "Pascal", "05-18" to "Éric", "05-19" to "Yves", "05-20" to "Bernardin",
            "05-21" to "Constantin", "05-22" to "Émile", "05-23" to "Didier", "05-24" to "Donatien",
            "05-25" to "Sophie", "05-26" to "Bérenger", "05-27" to "Augustin", "05-28" to "Germain",
            "05-29" to "Aymard", "05-30" to "Ferdinand", "05-31" to "Perrine",
            "06-01" to "Justin", "06-02" to "Blandine", "06-03" to "Kévin", "06-04" to "Clotilde",
            "06-05" to "Igor", "06-06" to "Norbert", "06-07" to "Gilbert", "06-08" to "Médard",
            "06-09" to "Diane", "06-10" to "Landry", "06-11" to "Barnabé", "06-12" to "Guy",
            "06-13" to "Antoine", "06-14" to "Élisée", "06-15" to "Germaine", "06-16" to "Jean-François",
            "06-17" to "Hervé", "06-18" to "Léonce", "06-19" to "Romuald", "06-20" to "Silvère",
            "06-21" to "Rodolphe • Fête de la Musique", "06-22" to "Alban", "06-23" to "Audrey", "06-24" to "Jean-Baptiste",
            "06-25" to "Prosper", "06-26" to "Anthelme", "06-27" to "Fernand", "06-28" to "Irénée",
            "06-29" to "Pierre", "06-30" to "Martial",
            "07-01" to "Thierry", "07-02" to "Martinien", "07-03" to "Thomas", "07-04" to "Florent",
            "07-05" to "Antoine", "07-06" to "Mariette", "07-07" to "Raoul", "07-08" to "Thibault",
            "07-09" to "Amandine", "07-10" to "Ulrich", "07-11" to "Benoît", "07-12" to "Olivier",
            "07-13" to "Henri", "07-14" to "Camille • Fête Nationale", "07-15" to "Donald", "07-16" to "Carmen",
            "07-17" to "Charlotte", "07-18" to "Frédéric", "07-19" to "Arsène", "07-20" to "Marina",
            "07-21" to "Victor", "07-22" to "Marie-Madeleine", "07-23" to "Brigitte", "07-24" to "Christine",
            "07-25" to "Jacques", "07-26" to "Anne", "07-27" to "Nathalie", "07-28" to "Samson",
            "07-29" to "Marthe", "07-30" to "Juliette", "07-31" to "Ignace",
            "08-01" to "Alphonse", "08-02" to "Julien", "08-03" to "Lydie", "08-04" to "Jean-Marie",
            "08-05" to "Abel", "08-06" to "Octavien", "08-07" to "Gaétan", "08-08" to "Dominique",
            "08-09" to "Amour", "08-10" to "Laurent", "08-11" to "Claire", "08-12" to "Clarisse",
            "08-13" to "Hippolyte", "08-14" to "Évrard", "08-15" to "Marie • Assomption", "08-16" to "Armel",
            "08-17" to "Hyacinthe", "08-18" to "Hélène", "08-19" to "Jean-Eudes", "08-20" to "Bernard",
            "08-21" to "Christophe", "08-22" to "Fabrice", "08-23" to "Rose", "08-24" to "Barthélemy",
            "08-25" to "Louis", "08-26" to "Natacha", "08-27" to "Monique", "08-28" to "Augustin",
            "08-29" to "Sabine", "08-30" to "Fiacre", "08-31" to "Aristide",
            "09-01" to "Gilles", "09-02" to "Ingrid", "09-03" to "Grégoire", "09-04" to "Rosalie",
            "09-05" to "Raïssa", "09-06" to "Bertrand", "09-07" to "Reine", "09-08" to "Adrien",
            "09-09" to "Alain", "09-10" to "Inès", "09-11" to "Adelphe", "09-12" to "Apollinaire",
            "09-13" to "Aimé", "09-14" to "Lubain", "09-15" to "Roland", "09-16" to "Édith",
            "09-17" to "Renaud", "09-18" to "Nadège", "09-19" to "Émilie", "09-20" to "Davy",
            "09-21" to "Matthieu", "09-22" to "Maurice", "09-23" to "Constant", "09-24" to "Thècle",
            "09-25" to "Hermann", "09-26" to "Côme", "09-27" to "Vincent", "09-28" to "Venceslas",
            "09-29" to "Michel", "09-30" to "Jérôme",
            "10-01" to "Thérèse", "10-02" to "Léger", "10-03" to "Gérard", "10-04" to "François",
            "10-05" to "Fleur", "10-06" to "Bruno", "10-07" to "Serge", "10-08" to "Pélagie",
            "10-09" to "Denis", "10-10" to "Ghislain", "10-11" to "Firmin", "10-12" to "Wilfried",
            "10-13" to "Géraud", "10-14" to "Juste", "10-15" to "Thérèse", "10-16" to "Edwige",
            "10-17" to "Baudouin", "10-18" to "Luc", "10-19" to "René", "10-20" to "Adeline",
            "10-21" to "Céline", "10-22" to "Élodie", "10-23" to "Jean de Capistran", "10-24" to "Florentin",
            "10-25" to "Crépin", "10-26" to "Dimitri", "10-27" to "Émeline", "10-28" to "Simon",
            "10-29" to "Narcisse", "10-30" to "Bienvenue", "10-31" to "Quentin",
            "11-01" to "Toussaint", "11-02" to "Défunts", "11-03" to "Hubert", "11-04" to "Charles",
            "11-05" to "Sylvie", "11-06" to "Bertille", "11-07" to "Carine", "11-08" to "Geoffroy",
            "11-09" to "Théodore", "11-10" to "Léon", "11-11" to "Martin • Armistice", "11-12" to "Christian",
            "11-13" to "Brice", "11-14" to "Sidoine", "11-15" to "Albert", "11-16" to "Marguerite",
            "11-17" to "Élisabeth", "11-18" to "Aude", "11-19" to "Tanguy", "11-20" to "Edmond",
            "11-21" to "Présence de Marie", "11-22" to "Cécile", "11-23" to "Clément", "11-24" to "Flora",
            "11-25" to "Catherine", "11-26" to "Delphine", "11-27" to "Séverin", "11-28" to "Jacques",
            "11-29" to "Saturnin", "11-30" to "André",
            "12-01" to "Florence", "12-02" to "Viviane", "12-03" to "François-Xavier", "12-04" to "Barbara",
            "12-05" to "Gérald", "12-06" to "Nicolas", "12-07" to "Ambroise", "12-08" to "Frida",
            "12-09" to "Pierre Fourier", "12-10" to "Romaric", "12-11" to "Daniel", "12-12" to "Chantal",
            "12-13" to "Lucie", "12-14" to "Odile", "12-15" to "Ninon", "12-16" to "Alice",
            "12-17" to "Gaël", "12-18" to "Gatien", "12-19" to "Urbain", "12-20" to "Théophile",
            "12-21" to "Pierre Canisius", "12-22" to "Françoise-Xavière", "12-23" to "Armand", "12-24" to "Adèle",
            "12-25" to "Noël", "12-26" to "Étienne", "12-27" to "Jean", "12-28" to "Innocents",
            "12-29" to "David", "12-30" to "Roger", "12-31" to "Sylvestre"
        )
    }
}
