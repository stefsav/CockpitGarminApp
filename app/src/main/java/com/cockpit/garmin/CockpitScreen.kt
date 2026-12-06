package com.cockpit.garmin

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.Normalizer
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale
import kotlin.math.roundToInt

private const val GARMIN_BASE_CALORIES_KCAL = 2196

private data class HealthMetricEntry(
    val label: String,
    val value: String,
    val dateLabel: String = ""
)

private data class WeeklyDayWeather(
    val dayShort: String,
    val dateShort: String,
    val icon: String,
    val minTemp: String,
    val maxTemp: String,
    val rainPct: String
)

private fun formatFrenchDayMonthYear(date: LocalDate = LocalDate.now()): String {
    val dayName = date.format(DateTimeFormatter.ofPattern("EEEE", Locale.FRANCE))
        .lowercase(Locale.FRANCE)
    val shortMonthRaw = date.format(DateTimeFormatter.ofPattern("MMM", Locale.FRANCE))
        .replace(".", "")
        .trim()
    val shortMonth = shortMonthRaw.replaceFirstChar { it.uppercase(Locale.FRANCE) }
    return "$dayName ${date.dayOfMonth} $shortMonth ${date.year}"
}

private fun formatSleepHoursMinutes(rawSleep: String): String {
    val trimmed = rawSleep.trim()
    if (trimmed.isBlank()) return ""
    val dec = trimmed.replace(",", ".").toDoubleOrNull()
    if (dec != null && dec > 0.0) {
        val totalMinutes = (dec * 60.0).roundToInt()
        val h = totalMinutes / 60
        val m = totalMinutes % 60
        return String.format(Locale.FRANCE, "%dh%02d", h, m)
    }
    return "${trimmed}h"
}

private fun parseFlexibleLocalDate(raw: String): LocalDate? {
    if (raw.isBlank()) return null
    val cleanPart = raw.substringBefore("•").trim()
    val prefix = cleanPart.take(10)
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

    val normalizedFr = Normalizer.normalize(cleanPart.lowercase(Locale.FRANCE), Normalizer.Form.NFD)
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

private fun parseNumberFrench(raw: String): Double? =
    raw.replace(",", ".").replace("[^0-9.-]".toRegex(), "").toDoubleOrNull()

private fun computeCalorieTargetAndDiff(
    health: HealthSnapshot,
    activities: List<ActivityItem>
): Pair<String, String> {
    val today = LocalDate.now()

    val activeKcalToday = activities
        .filter { parseFlexibleLocalDate(it.date) == today }
        .sumOf { parseNumberFrench(it.caloriesKcal) ?: 0.0 }
        .roundToInt()

    val targetKcal = GARMIN_BASE_CALORIES_KCAL + activeKcalToday
    val yazioKcal = parseNumberFrench(health.nutritionCaloriesKcal)?.roundToInt() ?: 0

    val delta = targetKcal - yazioKcal
    val valueText = if (delta >= 0) {
        "$targetKcal kcal • -$delta kcal (sous cible)"
    } else {
        "$targetKcal kcal • +${-delta} kcal (au-dessus)"
    }

    val shortDate = String.format(
        Locale.FRANCE,
        "%02d/%02d",
        today.dayOfMonth,
        today.monthValue
    )

    return valueText to shortDate
}

private fun wmoCodeToEmoji(code: Int): String = when (code) {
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

private fun getCurrentLocationOrFallback(context: Context): Pair<Double, Double> {
    val hasFine = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_FINE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    val hasCoarse = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_COARSE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    if (!hasFine && !hasCoarse) return 48.8178 to 2.4356

    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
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

private suspend fun fetchWeeklyWeatherForDevice(context: Context): List<WeeklyDayWeather> =
    withContext(Dispatchers.IO) {
        runCatching {
            val (lat, lon) = getCurrentLocationOrFallback(context)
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
            val daily = root.optJSONObject("daily") ?: return@runCatching emptyList()
            val times = daily.optJSONArray("time") ?: return@runCatching emptyList()
            val codes = daily.optJSONArray("weather_code")
            val maxTemps = daily.optJSONArray("temperature_2m_max")
            val minTemps = daily.optJSONArray("temperature_2m_min")
            val rains = daily.optJSONArray("precipitation_probability_max")

            val out = mutableListOf<WeeklyDayWeather>()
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

                out.add(
                    WeeklyDayWeather(
                        dayShort = dayShort,
                        dateShort = dateShort,
                        icon = wmoCodeToEmoji(code),
                        minTemp = minVal,
                        maxTemp = maxVal,
                        rainPct = rainVal
                    )
                )
            }
            out
        }.getOrDefault(emptyList())
    }

private fun disciplineIcon(key: String, title: String): ImageVector {
    val norm = "${key.lowercase(Locale.FRANCE)} ${title.lowercase(Locale.FRANCE)}"
    return when {
        norm.contains("run") || norm.contains("course") -> Icons.Rounded.PlayArrow
        norm.contains("bike") || norm.contains("velo") || norm.contains("vélo") -> Icons.Rounded.Refresh
        norm.contains("strength") || norm.contains("muscu") -> Icons.Rounded.Star
        norm.contains("hike") || norm.contains("rando") -> Icons.Rounded.CheckCircle
        norm.contains("yoga") -> Icons.Rounded.Favorite
        else -> Icons.Rounded.PlayArrow
    }
}

@DrawableRes
private fun resolveDisciplineIllustrationRes(context: Context, key: String, title: String): Int {
    val norm = "${key.lowercase(Locale.FRANCE)} ${title.lowercase(Locale.FRANCE)}"
    val candidates = when {
        norm.contains("run") || norm.contains("course") ->
            listOf("illu_course", "illu_run", "course", "ic_course")
        norm.contains("bike") || norm.contains("velo") || norm.contains("vélo") ->
            listOf("illu_velo", "illu_bike", "velo", "ic_velo")
        norm.contains("strength") || norm.contains("muscu") ->
            listOf("illu_muscu", "illu_strength", "muscu", "ic_muscu")
        norm.contains("hike") || norm.contains("rando") ->
            listOf("illu_rando", "illu_hike", "rando", "ic_rando")
        norm.contains("yoga") ->
            listOf("illu_yoga", "yoga", "ic_yoga")
        else ->
            listOf("illu_course", "illu_velo", "illu_muscu", "illu_rando", "illu_yoga")
    }

    for (name in candidates) {
        val id = context.resources.getIdentifier(name, "drawable", context.packageName)
        if (id != 0) return id
    }
    return 0
}

@Composable
private fun DisciplineAvatar(
    key: String,
    title: String,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val resId = remember(key, title) {
        resolveDisciplineIllustrationRes(context, key, title)
    }
    if (resId != 0) {
        Image(
            painter = painterResource(id = resId),
            contentDescription = title,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(size)
                .clip(CircleShape)
        )
    }
}

@Composable
fun CockpitScreen(
    viewModel: CockpitViewModel,
    endpointUrl: String,
    autoRefreshMinutes: Long = 15L,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    var showRawJson by remember { mutableStateOf(false) }
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current
    var weeklyDays by remember { mutableStateOf<List<WeeklyDayWeather>>(emptyList()) }

    suspend fun refreshWeekly() {
        val fetched = fetchWeeklyWeatherForDevice(context)
        if (fetched.isNotEmpty()) {
            weeklyDays = fetched
        }
    }

    DisposableEffect(lifecycleOwner, endpointUrl) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && endpointUrl.isNotBlank()) {
                viewModel.refresh(endpointUrl)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(endpointUrl, autoRefreshMinutes, state.isLoading) {
        refreshWeekly()
        if (endpointUrl.isBlank() || autoRefreshMinutes <= 0L) return@LaunchedEffect
        while (true) {
            delay(autoRefreshMinutes * 60_000L)
            viewModel.refresh(endpointUrl)
            refreshWeekly()
        }
    }

    val payload = state.payload
    val health = payload.health
    val activities = payload.activities
    val hasAnyData = payload.rawJson.isNotBlank() ||
        health.date.isNotBlank() ||
        health.sleepHours.isNotBlank() ||
        health.nutritionCaloriesKcal.isNotBlank() ||
        activities.isNotEmpty() ||
        payload.disciplines.isNotEmpty()

    val todayFormatted = remember { formatFrenchDayMonthYear() }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        val isWideLandscape = maxWidth >= 720.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Cockpit Santé Garmin",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (state.isLoading) {
                            "Synchronisation en cours..."
                        } else {
                            "Auto-sync : ${autoRefreshMinutes} min • Prêt"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF94A3B8),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Button(
                    onClick = { viewModel.refresh(endpointUrl) },
                    enabled = !state.isLoading
                ) {
                    Text(
                        text = if (state.isLoading) "Sync..." else "Actualiser",
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            if (state.isLoading && !hasAnyData) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(color = Color.White)
                    Text(
                        text = "Récupération des données...",
                        color = Color.LightGray
                    )
                }
            }

            if (!hasAnyData) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF162033))
                ) {
                    Text(
                        text = "En attente de données",
                        modifier = Modifier.padding(14.dp),
                        color = Color.White
                    )
                }
            } else if (isWideLandscape) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    LeftAgendaAndWeatherColumn(
                        todayLabel = payload.agenda.dateLabel.ifBlank { todayFormatted },
                        agenda = payload.agenda,
                        weatherSaintMaurice = payload.weatherSaintMaurice,
                        weatherGrasse = payload.weatherGrasse,
                        weeklyDays = weeklyDays,
                        onCitySelected = {
                            if (endpointUrl.isNotBlank()) {
                                viewModel.refresh(endpointUrl)
                            }
                        },
                        modifier = Modifier.weight(0.95f)
                    )

                    DisciplinesGroupedCenterColumn(
                        disciplines = payload.disciplines,
                        modifier = Modifier.weight(2.45f)
                    )

                    HealthColumn(
                        health = health,
                        activities = activities,
                        modifier = Modifier.weight(1.2f)
                    )
                }
            } else {
                LeftAgendaAndWeatherColumn(
                    todayLabel = payload.agenda.dateLabel.ifBlank { todayFormatted },
                    agenda = payload.agenda,
                    weatherSaintMaurice = payload.weatherSaintMaurice,
                    weatherGrasse = payload.weatherGrasse,
                    weeklyDays = weeklyDays,
                    onCitySelected = {
                        if (endpointUrl.isNotBlank()) {
                            viewModel.refresh(endpointUrl)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                HealthColumn(
                    health = health,
                    activities = activities,
                    modifier = Modifier.fillMaxWidth()
                )

                DisciplinesPortraitColumn(
                    disciplines = payload.disciplines,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (payload.summaryText.startsWith("Erreur")) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF3B1A22))
                ) {
                    Text(
                        text = payload.summaryText,
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFFECACA)
                    )
                }
            }

            if (payload.rawJson.isNotBlank()) {
                OutlinedButton(
                    onClick = { showRawJson = !showRawJson },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (showRawJson) "Masquer le JSON brut" else "Afficher le JSON brut",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (showRawJson) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A))
                    ) {
                        Text(
                            text = payload.rawJson,
                            modifier = Modifier.padding(12.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFCBD5E1)
                        )
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun DisciplinesGroupedCenterColumn(
    disciplines: List<DisciplineSummary>,
    modifier: Modifier = Modifier
) {
    val mainDisciplines = disciplines.take(3)
    val secondaryDisciplines = disciplines.drop(3).take(2)
    val extraDisciplines = disciplines.drop(5)

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (mainDisciplines.isNotEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF162033))
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "DERNIÈRE ACTIVITÉ",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF38BDF8),
                        maxLines = 1,
                        softWrap = false
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        for (disc in mainDisciplines) {
                            LatestActivitySubCard(
                                discipline = disc,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat((3 - mainDisciplines.size).coerceAtLeast(0)) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF162033))
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "SUIVI PAR PÉRIODE",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF38BDF8),
                        maxLines = 1,
                        softWrap = false
                    )
                    for (disc in mainDisciplines) {
                        DisciplinePeriodsBlock(
                            discipline = disc,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        if (secondaryDisciplines.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                for (disc in secondaryDisciplines) {
                    SecondaryDisciplineCard(
                        discipline = disc,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (secondaryDisciplines.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        if (extraDisciplines.isNotEmpty()) {
            DisciplinesPortraitColumn(
                disciplines = extraDisciplines,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun LatestActivitySubCard(
    discipline: DisciplineSummary,
    modifier: Modifier = Modifier
) {
    val latest = discipline.latestActivity
    val icon = disciplineIcon(discipline.key, discipline.title)

    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B))
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color(0xFF38BDF8),
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = discipline.title,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF38BDF8),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (discipline.badgeValue.isNotBlank()) {
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = discipline.badgeValue,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFCBD5E1),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (latest != null) {
                        if (latest.date.isNotBlank()) {
                            Text(
                                text = latest.date,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF94A3B8),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "Nom : ${latest.title}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        val statsLine = listOfNotNull(
                            latest.durationSec.takeIf { it.isNotBlank() }?.let { "Temps : $it" },
                            latest.distanceKm.takeIf { it.isNotBlank() && it != "0,00" }?.let { "$it km" },
                            latest.pace.takeIf { it.isNotBlank() },
                            latest.speedKmh.takeIf { it.isNotBlank() }?.let { "$it km/h" },
                            latest.elevationGainM.takeIf { it.isNotBlank() && it != "0" }?.let { "D+ ${it}m" },
                            latest.avgHrBpm.takeIf { it.isNotBlank() }?.let { "${it} bpm" },
                            latest.tonnageKg.takeIf { it.isNotBlank() }?.let { "${it} kg" },
                            latest.caloriesKcal.takeIf { it.isNotBlank() }?.let { "${it} kcal" }
                        ).joinToString(" • ")
                        if (statsLine.isNotBlank()) {
                            Text(
                                text = statsLine,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFCBD5E1),
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        Text(
                            text = "Aucune activité récente",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF94A3B8)
                        )
                    }
                }

                DisciplineAvatar(
                    key = discipline.key,
                    title = discipline.title,
                    size = 48.dp
                )
            }
        }
    }
}

@Composable
private fun DisciplinePeriodsBlock(
    discipline: DisciplineSummary,
    modifier: Modifier = Modifier
) {
    val icon = disciplineIcon(discipline.key, discipline.title)
    val rows = listOf(
        discipline.monthTotal,
        discipline.weekTotal,
        discipline.yearTotal,
        discipline.allTimeTotal
    ).filter { it.label.isNotBlank() || it.primaryValue.isNotBlank() }

    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B))
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color(0xFF38BDF8),
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = discipline.title,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF38BDF8),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                DisciplineAvatar(
                    key = discipline.key,
                    title = discipline.title,
                    size = 28.dp
                )
            }

            rows.forEachIndexed { idx, total ->
                if (idx > 0) {
                    HorizontalDivider(color = Color(0xFF293548))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = total.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFCBD5E1),
                            maxLines = 1,
                            softWrap = false
                        )
                        if (total.subLabel.isNotBlank()) {
                            Text(
                                text = total.subLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF94A3B8),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (total.secondaryValue.isNotBlank()) {
                            Text(
                                text = total.secondaryValue,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF38BDF8),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Text(
                            text = total.primaryValue,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SecondaryDisciplineCard(
    discipline: DisciplineSummary,
    modifier: Modifier = Modifier
) {
    val latest = discipline.latestActivity
    val counter = discipline.allTimeTotal.primaryValue.ifBlank {
        discipline.yearTotal.primaryValue
    }
    val icon = disciplineIcon(discipline.key, discipline.title)

    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = Color(0xFF162033))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color(0xFF38BDF8),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = discipline.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF38BDF8),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (counter.isNotBlank()) {
                    Spacer(Modifier.width(6.dp))
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A))
                    ) {
                        Text(
                            text = counter,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFE2E8F0),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (latest != null) {
                        if (latest.date.isNotBlank()) {
                            Text(
                                text = latest.date,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF94A3B8),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "Nom : ${latest.title}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        val statsLine = listOfNotNull(
                            latest.durationSec.takeIf { it.isNotBlank() }?.let { "Temps : $it" },
                            latest.distanceKm.takeIf { it.isNotBlank() && it != "0,00" }?.let { "$it km" },
                            latest.avgHrBpm.takeIf { it.isNotBlank() }?.let { "${it} bpm" },
                            latest.caloriesKcal.takeIf { it.isNotBlank() }?.let { "${it} kcal" }
                        ).joinToString(" • ")
                        if (statsLine.isNotBlank()) {
                            Text(
                                text = statsLine,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFCBD5E1),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                DisciplineAvatar(
                    key = discipline.key,
                    title = discipline.title,
                    size = 64.dp
                )
            }

            PeriodTotalRow(discipline.monthTotal, compact = true)
            PeriodTotalRow(discipline.allTimeTotal, compact = true)
        }
    }
}

@Composable
private fun DisciplinesPortraitColumn(
    disciplines: List<DisciplineSummary>,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        for (disc in disciplines) {
            SecondaryDisciplineCard(
                discipline = disc,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun LeftAgendaAndWeatherColumn(
    todayLabel: String,
    agenda: AgendaContext,
    weatherSaintMaurice: WeatherLocationBlock,
    weatherGrasse: WeatherLocationBlock,
    weeklyDays: List<WeeklyDayWeather>,
    onCitySelected: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("cockpit_prefs", Context.MODE_PRIVATE) }
    var goalIndex by remember { mutableIntStateOf(0) }
    var showCityDialog by remember { mutableStateOf(false) }
    var cityInput by remember {
        mutableStateOf(prefs.getString("selected_weather_city", "Grasse") ?: "Grasse")
    }
    val safeGoal = agenda.goals.getOrNull(goalIndex.coerceIn(0, (agenda.goals.size - 1).coerceAtLeast(0)))

    if (showCityDialog) {
        val quickCities = listOf("Grasse", "Nice", "Chamonix", "Annecy", "Le Havre", "Paris")
        AlertDialog(
            onDismissRequest = { showCityDialog = false },
            title = { Text("Ville du 2e bloc météo") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = cityInput,
                        onValueChange = { cityInput = it },
                        singleLine = true,
                        label = { Text("Nom de la ville") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        quickCities.take(3).forEach { c ->
                            TextButton(onClick = { cityInput = c }) {
                                Text(c, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        quickCities.drop(3).forEach { c ->
                            TextButton(onClick = { cityInput = c }) {
                                Text(c, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val clean = cityInput.trim().ifBlank { "Grasse" }
                        prefs.edit().putString("selected_weather_city", clean).apply()
                        showCityDialog = false
                        onCitySelected()
                    }
                ) {
                    Text("Valider")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCityDialog = false }) {
                    Text("Annuler")
                }
            }
        )
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF162033))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DateRange,
                            contentDescription = null,
                            tint = Color(0xFF38BDF8),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Agenda",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF38BDF8),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = todayLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                HorizontalDivider(color = Color(0xFF26354D))

                InfoHighlightBox(
                    label = "FÊTE DU JOUR",
                    value = agenda.nameDay.ifBlank { "Non renseignée" },
                    accentColor = Color(0xFFA78BFA),
                    icon = Icons.Rounded.Star
                )

                InfoHighlightBox(
                    label = "VACANCES SCOLAIRES",
                    value = agenda.schoolHolidays.ifBlank { "Hors période / Non renseigné" },
                    accentColor = Color(0xFFFBBF24),
                    icon = Icons.Rounded.DateRange
                )

                if (safeGoal != null) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = Color(0xFF38BDF8),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "PROCHAIN OBJECTIF",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF38BDF8)
                                    )
                                }
                                if (agenda.goals.size > 1) {
                                    Text(
                                        text = "${goalIndex + 1} / ${agenda.goals.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF94A3B8)
                                    )
                                }
                            }
                            Text(
                                text = safeGoal.title,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                            val meta = listOfNotNull(
                                safeGoal.countdown.takeIf { it.isNotBlank() },
                                safeGoal.dateTime.takeIf { it.isNotBlank() },
                                safeGoal.location.takeIf { it.isNotBlank() }
                            ).joinToString(" • ")
                            if (meta.isNotBlank()) {
                                Text(
                                    text = meta,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFCBD5E1)
                                )
                            }
                            if (safeGoal.description.isNotBlank()) {
                                Text(
                                    text = safeGoal.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF94A3B8)
                                )
                            }
                            if (agenda.goals.size > 1) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    OutlinedButton(
                                        onClick = { goalIndex = (goalIndex + 1) % agenda.goals.size }
                                    ) {
                                        Text("Suivant", maxLines = 1, softWrap = false)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B))
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = Color(0xFF38BDF8),
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "PROCHAIN OBJECTIF",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF38BDF8)
                                )
                            }
                            Text(
                                text = "Aucun objectif à venir dans le flux JSON.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF94A3B8)
                            )
                        }
                    }
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF162033))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = Color(0xFF38BDF8),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Météo",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF38BDF8),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    TextButton(
                        onClick = {
                            cityInput = prefs.getString("selected_weather_city", "Grasse") ?: "Grasse"
                            showCityDialog = true
                        }
                    ) {
                        Text(
                            text = "2 h • Ville 2",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFF94A3B8),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                HorizontalDivider(color = Color(0xFF26354D))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    WeatherCitySection(
                        block = weatherSaintMaurice,
                        titleColor = Color(0xFF38BDF8),
                        modifier = Modifier.weight(1f)
                    )
                    WeatherCitySection(
                        block = weatherGrasse,
                        titleColor = Color(0xFF34D399),
                        modifier = Modifier.weight(1f)
                    )
                }

                if (weeklyDays.isNotEmpty()) {
                    HorizontalDivider(color = Color(0xFF26354D))
                    WeeklyWeatherBanner(
                        locationLabel = weatherSaintMaurice.city.ifBlank { "POSITION" },
                        days = weeklyDays
                    )
                }
            }
        }
    }
}

@Composable
private fun WeeklyWeatherBanner(
    locationLabel: String,
    days: List<WeeklyDayWeather>,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "MÉTÉO SEMAINE • $locationLabel",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF38BDF8),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "7 j",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF94A3B8),
                maxLines = 1,
                softWrap = false
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            for (day in days.take(7)) {
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp, horizontal = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = day.dayShort,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false
                        )
                        if (day.dateShort.isNotBlank()) {
                            Text(
                                text = day.dateShort,
                                fontSize = 10.sp,
                                color = Color(0xFF94A3B8),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Text(
                            text = day.icon,
                            fontSize = 16.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                        Text(
                            text = "${day.maxTemp}/${day.minTemp}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF38BDF8),
                            maxLines = 1,
                            softWrap = false
                        )
                        if (day.rainPct.isNotBlank()) {
                            Text(
                                text = day.rainPct,
                                fontSize = 10.sp,
                                color = Color(0xFFCBD5E1),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoHighlightBox(
    label: String,
    value: String,
    accentColor: Color,
    icon: ImageVector
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B))
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            )
        }
    }
}

@Composable
private fun WeatherCitySection(
    block: WeatherLocationBlock,
    titleColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = block.city,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (block.sideHint.isNotBlank()) {
                Spacer(Modifier.width(4.dp))
                Text(
                    text = block.sideHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF94A3B8),
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        if (block.slots.isEmpty()) {
            Text(
                text = "En attente des créneaux météo",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF94A3B8)
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (slot in block.slots.take(2)) {
                    Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B))
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = slot.hour,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFCBD5E1),
                                maxLines = 1,
                                softWrap = false
                            )
                            Text(
                                text = slot.condition.ifBlank { "🌤️" },
                                fontSize = 24.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                            Text(
                                text = slot.tempC,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF38BDF8),
                                maxLines = 1,
                                softWrap = false
                            )
                            if (slot.rainPct.isNotBlank()) {
                                Text(
                                    text = "Pluie ${slot.rainPct}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFCBD5E1),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            if (slot.windKmh.isNotBlank()) {
                                Text(
                                    text = "Vent ${slot.windKmh}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF94A3B8),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HealthColumn(
    health: HealthSnapshot,
    activities: List<ActivityItem>,
    modifier: Modifier = Modifier
) {
    val recoveryMetrics = buildList {
        if (health.sleepHours.isNotBlank()) {
            val formattedSleep = formatSleepHoursMinutes(health.sleepHours)
            val sleepText = if (health.sleepScore.isNotBlank()) {
                "$formattedSleep (score ${health.sleepScore})"
            } else {
                formattedSleep
            }
            add(HealthMetricEntry("Sommeil", sleepText, health.sleepDate))
        }
        if (health.hrvMs.isNotBlank()) {
            val vfcText = if (health.hrvStatus.isNotBlank()) {
                "${health.hrvMs} ms (${health.hrvStatus})"
            } else {
                "${health.hrvMs} ms"
            }
            add(HealthMetricEntry("VFC", vfcText, health.hrvDate))
        }
        if (health.bodyBattery.isNotBlank()) {
            add(HealthMetricEntry("Body Battery", health.bodyBattery, health.bodyBatteryDate))
        }
        if (health.stress.isNotBlank()) {
            add(HealthMetricEntry("Stress", health.stress, health.stressDate))
        }
    }

    val cardioMetrics = buildList {
        if (health.restingHrBpm.isNotBlank()) {
            add(HealthMetricEntry("FC repos", "${health.restingHrBpm} bpm", health.restingHrDate))
        }
        if (health.bloodPressure.isNotBlank()) {
            add(HealthMetricEntry("Tension", health.bloodPressure, health.bloodPressureDate))
        }
    }

    val performanceMetrics = buildList {
        if (health.vo2Max.isNotBlank()) {
            add(HealthMetricEntry("VO2 max", health.vo2Max, health.vo2MaxDate))
        }
        if (health.enduranceScore.isNotBlank()) {
            add(HealthMetricEntry("Score endurance", health.enduranceScore, health.enduranceScoreDate))
        }
        if (health.hillScore.isNotBlank()) {
            add(HealthMetricEntry("Score montée", health.hillScore, health.hillScoreDate))
        }
        if (health.fitnessAge.isNotBlank()) {
            add(HealthMetricEntry("Âge physique", "${health.fitnessAge} ans", health.fitnessAgeDate))
        }
    }

    val dailyActivityMetrics = buildList {
        if (health.steps.isNotBlank()) {
            add(HealthMetricEntry("Pas", health.steps, health.stepsDate))
        }
        if (health.floorsClimbed.isNotBlank()) {
            add(HealthMetricEntry("Étages montés", health.floorsClimbed, health.floorsDate))
        }
        if (health.caloriesKcal.isNotBlank()) {
            add(HealthMetricEntry("Dépense kcal", "${health.caloriesKcal} kcal", health.caloriesDate))
        }
        if (health.hydrationL.isNotBlank()) {
            add(HealthMetricEntry("Hydratation", "${health.hydrationL} L", health.hydrationDate))
        }
    }

    val bodyAndNutritionMetrics = buildList {
        if (health.weightKg.isNotBlank()) {
            add(HealthMetricEntry("Poids", "${health.weightKg} kg", health.weightDate))
        }
        if (health.bodyFatPct.isNotBlank()) {
            add(HealthMetricEntry("Masse grasse", "${health.bodyFatPct} %", health.bodyFatDate))
        }
        if (health.nutritionCaloriesKcal.isNotBlank()) {
            add(
                HealthMetricEntry(
                    label = "Apports Yazio",
                    value = "${health.nutritionCaloriesKcal} kcal",
                    dateLabel = health.nutritionDate
                )
            )
        }
        val (targetAndDiffText, targetDateLabel) = computeCalorieTargetAndDiff(health, activities)
        add(
            HealthMetricEntry(
                label = "Besoin / Écart",
                value = targetAndDiffText,
                dateLabel = health.nutritionDate.ifBlank { targetDateLabel }
            )
        )
        val macroParts = listOfNotNull(
            health.nutritionCarbsG.takeIf { it.isNotBlank() }?.let { "G ${it}g" },
            health.nutritionProteinG.takeIf { it.isNotBlank() }?.let { "P ${it}g" },
            health.nutritionFatG.takeIf { it.isNotBlank() }?.let { "L ${it}g" }
        )
        if (macroParts.isNotEmpty()) {
            add(HealthMetricEntry("Macros", macroParts.joinToString(" • "), health.nutritionDate))
        }
        if (health.nutritionMealsSummary.isNotBlank()) {
            add(HealthMetricEntry("Repas", health.nutritionMealsSummary, health.nutritionDate))
        }
    }

    val hasAnyHealthBlock = recoveryMetrics.isNotEmpty() ||
        cardioMetrics.isNotEmpty() ||
        performanceMetrics.isNotEmpty() ||
        dailyActivityMetrics.isNotEmpty() ||
        bodyAndNutritionMetrics.isNotEmpty()

    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = Color(0xFF162033))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = null,
                        tint = Color(0xFF38BDF8),
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Santé & Biométrie",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF38BDF8),
                        maxLines = 1,
                        softWrap = false
                    )
                }
                Spacer(Modifier.width(6.dp))
                Text(
                    text = health.date.ifBlank { "Dernier relevé" },
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFF94A3B8),
                    maxLines = 1,
                    softWrap = false
                )
            }

            HorizontalDivider(color = Color(0xFF26354D))

            if (!hasAnyHealthBlock) {
                Text(
                    text = "Aucune donnée santé",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF94A3B8)
                )
            } else {
                HealthCategoryBlock(
                    title = "SOMMEIL & RÉCUPÉRATION",
                    accentColor = Color(0xFFA78BFA),
                    icon = Icons.Rounded.Refresh,
                    items = recoveryMetrics
                )
                HealthCategoryBlock(
                    title = "CARDIO & TENSION",
                    accentColor = Color(0xFFF87171),
                    icon = Icons.Rounded.Favorite,
                    items = cardioMetrics
                )
                HealthCategoryBlock(
                    title = "PERFORMANCE & CAPACITÉ",
                    accentColor = Color(0xFF38BDF8),
                    icon = Icons.Rounded.Star,
                    items = performanceMetrics
                )
                HealthCategoryBlock(
                    title = "ACTIVITÉ & HYDRATATION",
                    accentColor = Color(0xFFFBBF24),
                    icon = Icons.Rounded.PlayArrow,
                    items = dailyActivityMetrics
                )
                HealthCategoryBlock(
                    title = "COMPOSITION & NUTRITION",
                    accentColor = Color(0xFF34D399),
                    icon = Icons.Rounded.CheckCircle,
                    items = bodyAndNutritionMetrics
                )
            }
        }
    }
}

@Composable
private fun HealthCategoryBlock(
    title: String,
    accentColor: Color,
    icon: ImageVector,
    items: List<HealthMetricEntry>
) {
    if (items.isEmpty()) return

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B))
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                )
            }
            items.forEachIndexed { index, entry ->
                if (index > 0) {
                    HorizontalDivider(color = Color(0xFF293548))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val leftText = if (entry.dateLabel.isNotBlank()) {
                        "${entry.label} • ${entry.dateLabel}"
                    } else {
                        entry.label
                    }
                    Text(
                        text = leftText,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF94A3B8),
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = entry.value,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun PeriodTotalRow(total: PeriodTotal, compact: Boolean) {
    if (total.label.isBlank() && total.primaryValue.isBlank()) return
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 9.dp, vertical = if (compact) 6.dp else 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = total.label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF94A3B8),
                    maxLines = 1,
                    softWrap = false
                )
                if (total.subLabel.isNotBlank()) {
                    Text(
                        text = total.subLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF64748B),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.width(6.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = total.primaryValue,
                    style = if (compact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1,
                    softWrap = false
                )
                if (total.secondaryValue.isNotBlank()) {
                    Text(
                        text = total.secondaryValue,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF38BDF8),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}
