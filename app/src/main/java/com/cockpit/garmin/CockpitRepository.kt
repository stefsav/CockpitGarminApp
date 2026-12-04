package com.cockpit.garmin

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.WeekFields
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

        val runActs = parseActivitiesFromKey(root, listOf("Course", "course", "courses", "runs"))
            .filter { !isExplicitNonRun(it) }
            .sortedByDescending { it.date }

        val bikeActs = parseActivitiesFromKey(root, listOf("Vélo", "Velo", "vélo", "velo", "bike"))
            .filter { isBikeActivity(it) }
            .sortedByDescending { it.date }

        val strengthActs = parseActivitiesFromKey(root, listOf("Musculation", "musculation", "strength"))
            .sortedByDescending { it.date }

        val hikeActs = parseActivitiesFromKey(root, listOf("Randonnée", "Randonnee", "randonnée", "randonnee", "Marche", "marche", "hike"))
            .filter { isHikeActivity(it) }
            .sortedByDescending { it.date }

        val yogaActs = parseActivitiesFromKey(root, listOf("Yoga", "yoga"))
            .sortedByDescending { it.date }

        val allActivities = (runActs + bikeActs + strengthActs + hikeActs + yogaActs)
            .sortedByDescending { it.date }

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

        val agenda = parseAgenda(root, health.date)
        val (weatherStMaurice, weatherGrasse) = parseWeatherBlocks(root)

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
            weatherSaintMaurice = weatherStMaurice,
            weatherGrasse = weatherGrasse,
            totalDistanceKm = totalDistanceKm,
            totalElevationGainM = totalElevationGainM
        )
    }

    private fun isBikeActivity(act: ActivityItem): Boolean {
        val text = "${act.type} ${act.title}".lowercase(Locale.FRANCE)
        return text.contains("vélo") || text.contains("velo") || text.contains("vtt") ||
            text.contains("cycl") || text.contains("bike") || text.contains("home trainer")
    }

    private fun isHikeActivity(act: ActivityItem): Boolean {
        val type = act.type.lowercase(Locale.FRANCE)
        val title = act.title.lowercase(Locale.FRANCE)
        if (type.contains("course") || type.contains("trail") || type.contains("vélo") || type.contains("velo")) {
            return false
        }
        return type.contains("rando") || type.contains("marche") || type.contains("hike") || type.contains("trek") ||
            title.contains("rando") || title.contains("marche") || title.contains("hike") || title.contains("trek") || title.contains("balade")
    }

    private fun isExplicitNonRun(act: ActivityItem): Boolean {
        val type = act.type.lowercase(Locale.FRANCE)
        return type.contains("vélo") || type.contains("velo") || type.contains("vtt") ||
            type.contains("rando") || type.contains("marche") || type.contains("yoga") || type.contains("muscu")
    }

    private fun parseActivitiesFromKey(root: JSONObject, keys: List<String>): List<ActivityItem> {
        for (key in keys) {
            val arr = root.optJSONArray(key)
            if (arr != null && arr.length() > 0) {
                return parseActivityArray(arr)
            }
            val obj = root.optJSONObject(key)
            if (obj != null) {
                val item = parseSingleActivityObject(obj)
                if (item != null) return listOf(item)
            }
        }
        return emptyList()
    }

    private fun parseActivityArray(arr: JSONArray): List<ActivityItem> {
        val result = mutableListOf<ActivityItem>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val item = parseSingleActivityObject(obj)
            if (item != null) result.add(item)
        }
        return result
    }

    private fun parseSingleActivityObject(obj: JSONObject): ActivityItem? {
        val title = obj.optCleanString("Titre")
        val dist = obj.optCleanString("Distance_km")
        val type = obj.optCleanString("Type")
        val date = obj.optCleanString("Date")
        val tonnage = obj.optCleanString("Tonnage_kg")
        val duration = obj.optCleanString("Duree_sec")
        if (title.isBlank() && dist.isBlank() && type.isBlank() && date.isBlank() && tonnage.isBlank() && duration.isBlank()) {
            return null
        }

        val denivele = obj.optCleanString("Denivele_m").ifBlank {
            obj.optCleanString("Denivele_pos_m")
        }

        return ActivityItem(
            date = date,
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

    private fun buildDisciplineSummary(
        key: String,
        title: String,
        subtitle: String,
        items: List<ActivityItem>,
        isDistanceSport: Boolean,
        badge: String
    ): DisciplineSummary {
        val latest = items.firstOrNull()
        val referenceDate = items.mapNotNull { it.date.parseIsoDateOrNull() }.maxOrNull()
            ?: LocalDate.now()
        val weekFields = WeekFields.of(Locale.FRANCE)
        val refWeek = referenceDate.get(weekFields.weekOfWeekBasedYear())
        val refWeekYear = referenceDate.get(weekFields.weekBasedYear())
        val monthLabel = referenceDate.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.FRANCE))
            .replaceFirstChar { it.uppercase(Locale.FRANCE) }
        val weekLabel = "S$refWeek"

        val monthActs = items.filter { act ->
            val d = act.date.parseIsoDateOrNull() ?: return@filter false
            d.year == referenceDate.year && d.month == referenceDate.month
        }
        val weekActs = items.filter { act ->
            val d = act.date.parseIsoDateOrNull() ?: return@filter false
            d.get(weekFields.weekBasedYear()) == refWeekYear &&
                d.get(weekFields.weekOfWeekBasedYear()) == refWeek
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
            yearTotal = makeTotal("ANNÉE / TOTAL", "Historique", items)
        )
    }

    private fun parseAgenda(root: JSONObject, fallbackDate: String): AgendaContext {
        val agendaObj = root.optJSONObject("agenda") ?: root.optJSONObject("infos") ?: JSONObject()
        val dateLabel = agendaObj.optCleanString("date").ifBlank { fallbackDate }
        val nameDay = agendaObj.optCleanString("fete").ifBlank { root.optCleanString("fete") }
        val holidays = agendaObj.optCleanString("vacances").ifBlank { root.optCleanString("vacances") }

        val goalsArr = agendaObj.optJSONArray("objectifs")
            ?: agendaObj.optJSONArray("courses")
            ?: root.optJSONArray("objectifs")
            ?: root.optJSONArray("courses")

        val goals = mutableListOf<RaceGoal>()
        if (goalsArr != null) {
            for (i in 0 until goalsArr.length()) {
                val obj = goalsArr.optJSONObject(i) ?: continue
                val title = obj.optCleanString("titre").ifBlank { obj.optCleanString("nom") }
                if (title.isBlank()) continue
                goals.add(
                    RaceGoal(
                        countdown = obj.optCleanString("compte_a_rebours").ifBlank { obj.optCleanString("j_moins") },
                        indexLabel = "${i + 1} / ${goalsArr.length()}",
                        title = title,
                        dateTime = obj.optCleanString("date_heure").ifBlank { obj.optCleanString("date") },
                        location = obj.optCleanString("lieu"),
                        description = obj.optCleanString("description")
                    )
                )
            }
        }

        return AgendaContext(
            dateLabel = dateLabel,
            nameDay = nameDay,
            schoolHolidays = holidays,
            goals = goals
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
        return WeatherLocationBlock(city = city, sideHint = sideHint, slots = slots)
    }

    private fun formatDistance(rawDist: String): String {
        val parsed = rawDist.parseDoubleFrench() ?: return rawDist
        return String.format(Locale.FRANCE, "%.2f", parsed)
    }

    private fun String.parseDoubleFrench(): Double? =
        replace(",", ".").replace("[^0-9.-]".toRegex(), "").toDoubleOrNull()

    private fun String.parseIsoDateOrNull(): LocalDate? {
        if (isBlank()) return null
        val clean = take(10)
        return runCatching { LocalDate.parse(clean, DateTimeFormatter.ISO_LOCAL_DATE) }.getOrNull()
    }

    private fun JSONObject.optCleanString(key: String): String {
        if (isNull(key)) return ""
        val value = opt(key)?.toString()?.trim() ?: return ""
        return if (value.equals("null", ignoreCase = true)) "" else value
    }
}
