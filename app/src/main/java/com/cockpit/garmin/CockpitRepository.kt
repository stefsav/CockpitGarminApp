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
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.temporal.ChronoUnit
import java.time.temporal.WeekFields
import java.util.Locale
import kotlin.math.roundToInt

class CockpitRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences("cockpit_prefs", Context.MODE_PRIVATE)

    private val cacheFile: File
        get() = File(context.filesDir, "cockpit_cache.json")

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
        val health = parseHealthSnapshot(santeArr)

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
        val agenda = if (enrichExternalData && baseAgenda.schoolHolidays.isBlank()) {
            val refDate = baseAgenda.dateLabel.parseFlexibleDateOrNull() ?: LocalDate.now()
            val fetchedHolidays = fetchSchoolHolidaysLabel(refDate, academie = "Créteil")
                ?: "Hors période scolaire"
            baseAgenda.copy(schoolHolidays = fetchedHolidays)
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

    private fun fetchSchoolHolidaysLabel(date: LocalDate, academie: String): String? {
        val iso = date.format(DateTimeFormatter.ISO_LOCAL_DATE)
        val encodedAcademie = URLEncoder.encode(academie, "UTF-8")
        val whereClause = URLEncoder.encode(
            "academie=\"$encodedAcademie\" AND start_date<=\"${iso}T23:59:59+00:00\" AND end_date>=\"${iso}T00:00:00+00:00\"",
            "UTF-8"
        )
        val url =
            "https://data.education.gouv.fr/api/explore/v2.1/catalog/datasets/fr-en-calendrier-scolaire/records?where=$whereClause&limit=3"
        val jsonText = httpGetText(url) ?: return null
        val root = runCatching { JSONObject(jsonText) }.getOrNull() ?: return null
        val results = root.optJSONArray("results") ?: return null
        if (results.length() == 0) return null

        val labels = mutableListOf<String>()
        for (i in 0 until results.length()) {
            val item = results.optJSONObject(i) ?: continue
            val desc = item.optCleanString("description")
            val zone = item.optCleanString("zones")
            val combined = if (desc.isNotBlank() && zone.isNotBlank() && !desc.contains(zone, ignoreCase = true)) {
                "$desc ($zone)"
            } else {
                desc.ifBlank { zone }
            }
            if (combined.isNotBlank() && combined !in labels) {
                labels.add(combined)
            }
        }
        return if (labels.isEmpty()) null else labels.joinToString(" • ")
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

    private fun parseSingleActivityObject(obj: JSONObject, rowIndex: Int): ActivityItem? {
        val title = obj.optCleanString("Titre")
        val dist = obj.optCleanString("Distance_km")
        val type = obj.optCleanString("Type")
        val date = obj.optCleanString("Date")
        val tonnage = obj.optCleanString("Tonnage_kg")
        val duration = obj.optCleanString("Duree_sec")
        if (title.isBlank() && dist.isBlank() && type.isBlank() && date.isBlank() && tonnage.isBlank() && duration.isBlank()) {
            return null
        }

        val denivele = obj.optCleanString("Denivele_m")
            .ifBlank { obj.optCleanString("Denivele_pos_m") }

        val parsedDate = date.parseFlexibleDateOrNull()
        val formattedDate = parsedDate?.let { formatFrenchDayMonthYear(it) } ?: date

        return ActivityItem(
            date = formattedDate,
            title = title.ifBlank { type.ifBlank { "Séance" } },
            type = type,
            distanceKm = formatDistance(dist),
            durationSec = duration,
            pace = obj.optCleanString("Allure_moy"),
            speedKmh = obj.optCleanString("Vitesse_moy"),
            elevationGainM = denivele,
            avgHrBpm = obj.optCleanString("FC_moy"),
            maxHrBpm = obj.optCleanString("FC_max"),
            avgCadence = obj.optCleanString("Cadence_moy"),
            tonnageKg = tonnage,
            caloriesKcal = obj.optCleanString("Calories_kcal")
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
        val rawDate = latest.optCleanString("Date")
        val date = rawDate.parseFlexibleDateOrNull()?.let { formatFrenchDayMonthYear(it) } ?: rawDate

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
                PeriodTotal(
                    label = label,
                    subLabel = subLabel,
                    primaryValue = String.format(Locale.FRANCE, "%.1f km", km)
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
}
