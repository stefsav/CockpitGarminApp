package com.cockpit.garmin

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.annotation.FontRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.text.Normalizer
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale
import java.util.UUID
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.tan

private const val GARMIN_BASE_CALORIES_KCAL = 2196
private const val GARMIN_TRACES_RAW_URL =
    "https://raw.githubusercontent.com/stefsav/CockpitGarminApp/main/garmin_traces.json"
private val ATHLETE_BIRTH_DATE: LocalDate = LocalDate.of(1964, 10, 3)
private const val ATHLETE_GENDER_CODE = "H"

private data class TracePoint(
    val lat: Double,
    val lon: Double
)

private data class DisciplineTraceData(
    val activityId: String,
    val name: String,
    val startTimeLocal: String,
    val distanceKm: Double,
    val elevationGainM: Int,
    val points: List<TracePoint>
)

private data class LoadedMapTile(
    val tx: Int,
    val ty: Int,
    val bitmap: ImageBitmap
)

private data class MapOverlayBundle(
    val zoom: Int,
    val originWorldX: Double,
    val originWorldY: Double,
    val spanWorldX: Double,
    val spanWorldY: Double,
    val tiles: List<LoadedMapTile>
)

private data class MoonPhaseInfo(
    val emoji: String,
    val label: String,
    val illuminationPct: Int
)

private fun computeMasterCategoryForRaceDate(
    raceDateRaw: String,
    birthDate: LocalDate = ATHLETE_BIRTH_DATE,
    genderCode: String = ATHLETE_GENDER_CODE
): String {
    val raceDate = parseFlexibleLocalDate(raceDateRaw) ?: LocalDate.now()
    val seasonEndYear = if (raceDate.monthValue >= 9) {
        raceDate.year + 1
    } else {
        raceDate.year
    }
    val seasonAge = seasonEndYear - birthDate.year
    val code = when {
        seasonAge < 35 -> "SEN"
        seasonAge >= 90 -> "M11"
        else -> "M${(seasonAge - 35) / 5}"
    }
    return "$code$genderCode"
}

private fun formatCategoryAndRankLabel(
    raceDateRaw: String,
    categoryRank: String?
): String {
    val category = computeMasterCategoryForRaceDate(raceDateRaw)
    val cleanRank = categoryRank?.trim().orEmpty()
    return if (cleanRank.isNotEmpty()) {
        "Cat . $category : $cleanRank"
    } else {
        "Cat . $category"
    }
}

private fun isOfficialRaceActivity(item: ActivityItem): Boolean {
    val normEvent = Normalizer.normalize(item.eventType.lowercase(Locale.FRANCE).trim(), Normalizer.Form.NFD)
        .replace("\\p{Mn}+".toRegex(), "")
    return normEvent == "course"
}

private fun officialRacesStorageFile(context: Context): File =
    File(context.filesDir, "official_races.json")

private fun legacyOfficialRaceStorageFile(context: Context): File =
    File(context.filesDir, "official_race.json")

private fun officialRaceToJson(race: OfficialRace): JSONObject = JSONObject().apply {
    put("id", race.id)
    put("name", race.name)
    put("dateLabel", race.dateLabel)
    put("bibNumber", race.bibNumber)
    put("categoryRank", race.categoryRank)
    put("distanceLabel", race.distanceLabel)
    put("location", race.location)
    put("targetTime", race.targetTime)
    put("notes", race.notes)
    put("bibPhotoPath", race.bibPhotoPath ?: JSONObject.NULL)
    put("medalPhotoPath", race.medalPhotoPath ?: JSONObject.NULL)
}

private fun jsonToOfficialRace(json: JSONObject): OfficialRace = OfficialRace(
    id = json.optString("id").ifBlank { UUID.randomUUID().toString() },
    name = json.optString("name"),
    dateLabel = json.optString("dateLabel"),
    bibNumber = json.optString("bibNumber"),
    categoryRank = json.optString("categoryRank"),
    distanceLabel = json.optString("distanceLabel"),
    location = json.optString("location"),
    targetTime = json.optString("targetTime"),
    notes = json.optString("notes"),
    bibPhotoPath = json.optString("bibPhotoPath").takeIf { it.isNotBlank() && it != "null" },
    medalPhotoPath = json.optString("medalPhotoPath").takeIf { it.isNotBlank() && it != "null" }
)

private fun saveOfficialRacesToStorage(context: Context, races: List<OfficialRace>) {
    runCatching {
        val arr = JSONArray()
        for (r in races) {
            arr.put(officialRaceToJson(r))
        }
        officialRacesStorageFile(context).writeText(arr.toString())
    }
}

private fun loadOfficialRacesFromStorage(context: Context): List<OfficialRace> {
    return runCatching {
        val listFile = officialRacesStorageFile(context)
        if (listFile.exists()) {
            val arr = JSONArray(listFile.readText())
            buildList {
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { add(jsonToOfficialRace(it)) }
                }
            }
        } else {
            val legacyFile = legacyOfficialRaceStorageFile(context)
            if (legacyFile.exists()) {
                val single = jsonToOfficialRace(JSONObject(legacyFile.readText()))
                saveOfficialRacesToStorage(context, listOf(single))
                listOf(single)
            } else {
                emptyList()
            }
        }
    }.getOrDefault(emptyList())
}

private fun buildOfficialRaceKey(item: ActivityItem): String {
    val cleanDate = item.date.trim().lowercase(Locale.FRANCE)
    val cleanTitle = item.title.trim().lowercase(Locale.FRANCE)
    return "race_${cleanDate}_${cleanTitle}".hashCode().toString()
}

private fun mergeGarminOfficialRaces(
    existingRaces: List<OfficialRace>,
    garminRaces: List<ActivityItem>
): List<OfficialRace> {
    val byId = existingRaces.associateBy { it.id }.toMutableMap()
    val byTitleDate = existingRaces.associateBy {
        "${it.name.trim().lowercase(Locale.FRANCE)}|${it.dateLabel.trim().lowercase(Locale.FRANCE)}"
    }.toMutableMap()

    for (act in garminRaces) {
        val titleDateKey = "${act.title.trim().lowercase(Locale.FRANCE)}|${act.date.trim().lowercase(Locale.FRANCE)}"
        val matched = byTitleDate[titleDateKey]
        val distanceFormatted = act.distanceKm
            .takeIf { it.isNotBlank() && it != "0,00" }
            ?.let { "$it km" }
            .orEmpty()
        val timeInfo = listOfNotNull(
            act.durationSec.takeIf { it.isNotBlank() },
            act.pace.takeIf { it.isNotBlank() }?.let { "$it/km" }
        ).joinToString(" • ")

        if (matched != null) {
            val updated = matched.copy(
                name = matched.name.ifBlank { act.title },
                dateLabel = matched.dateLabel.ifBlank { act.date },
                distanceLabel = matched.distanceLabel.ifBlank { distanceFormatted },
                targetTime = matched.targetTime.ifBlank { timeInfo }
            )
            byId[updated.id] = updated
            byTitleDate[titleDateKey] = updated
        } else {
            val newId = buildOfficialRaceKey(act)
            val created = OfficialRace(
                id = newId,
                name = act.title,
                dateLabel = act.date,
                bibNumber = "",
                categoryRank = "",
                distanceLabel = distanceFormatted,
                location = "",
                targetTime = timeInfo,
                notes = ""
            )
            byId[newId] = created
            byTitleDate[titleDateKey] = created
        }
    }

    return byId.values.toList()
}

private fun computeMoonPhaseForDate(date: LocalDate = LocalDate.now()): MoonPhaseInfo {
    val synodicMonth = 29.53058867
    val julianDay = date.toEpochDay() + 2440587.5 + 0.5
    val daysSinceNew = julianDay - 2451550.26
    val cyclePos = (((daysSinceNew % synodicMonth) + synodicMonth) % synodicMonth)
    val phaseFraction = cyclePos / synodicMonth
    val illumination = (((1.0 - cos(2.0 * Math.PI * phaseFraction)) / 2.0) * 100.0)
        .roundToInt()
        .coerceIn(0, 100)

    val (emoji, label) = when {
        cyclePos < 1.85 -> "🌑" to "Nouvelle lune"
        cyclePos < 5.54 -> "🌒" to "Premier croissant"
        cyclePos < 9.23 -> "🌓" to "Premier quartier"
        cyclePos < 12.92 -> "🌔" to "Gibbeuse croissante"
        cyclePos < 16.61 -> "🌕" to "Pleine lune"
        cyclePos < 20.30 -> "🌖" to "Gibbeuse décroissante"
        cyclePos < 23.99 -> "🌗" to "Dernier quartier"
        cyclePos < 27.68 -> "🌘" to "Dernier croissant"
        else -> "🌑" to "Nouvelle lune"
    }

    return MoonPhaseInfo(
        emoji = emoji,
        label = label,
        illuminationPct = illumination
    )
}

@FontRes
private fun resolveTitleFontRes(context: Context): Int {
    val candidates = listOf(
        "ma_police",
        "leander",
        "title_font"
    )
    for (name in candidates) {
        val id = context.resources.getIdentifier(name, "font", context.packageName)
        if (id != 0) return id
    }
    return 0
}

@FontRes
private fun resolveBodyFontRes(context: Context): Int {
    val candidates = listOf(
        "ma_police",
        "leander",
        "body_font"
    )
    for (name in candidates) {
        val id = context.resources.getIdentifier(name, "font", context.packageName)
        if (id != 0) return id
    }
    return 0
}

@Composable
private fun rememberTitleFontFamily(): FontFamily {
    val context = LocalContext.current
    return remember {
        val resId = resolveTitleFontRes(context)
        if (resId != 0) {
            FontFamily(Font(resId))
        } else {
            FontFamily.SansSerif
        }
    }
}

@Composable
private fun rememberBodyFontFamily(): FontFamily {
    val context = LocalContext.current
    return remember {
        val resId = resolveBodyFontRes(context)
        if (resId != 0) {
            FontFamily(Font(resId))
        } else {
            FontFamily.SansSerif
        }
    }
}

private data class CockpitPalette(
    val isDark: Boolean,
    val screenBg: Color,
    val screenGradient: Brush,
    val cardBg: Color,
    val cardGradient: Brush?,
    val subCardBg: Color,
    val subCardGradient: Brush?,
    val deepSubCardBg: Color,
    val deepSubCardGradient: Brush?,
    val borderColor: Color,
    val dividerColor: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accentBlue: Color,
    val accentGreen: Color,
    val accentPurple: Color,
    val accentAmber: Color,
    val accentRed: Color
)

private fun cockpitPalette(isDark: Boolean): CockpitPalette = if (isDark) {
    CockpitPalette(
        isDark = true,
        screenBg = Color(0xFF0A111A),
        screenGradient = Brush.linearGradient(
            colors = listOf(
                Color(0xFF0B1520),
                Color(0xFF0D1D1B),
                Color(0xFF1A1410)
            )
        ),
        cardBg = Color(0xFF13222B),
        cardGradient = Brush.linearGradient(
            colors = listOf(
                Color(0xFF132430),
                Color(0xFF132923),
                Color(0xFF231B14)
            )
        ),
        subCardBg = Color(0xFF1A2D36),
        subCardGradient = Brush.horizontalGradient(
            colors = listOf(
                Color(0xFF182C38),
                Color(0xFF183129),
                Color(0xFF292017)
            )
        ),
        deepSubCardBg = Color(0xFF101D24),
        deepSubCardGradient = Brush.verticalGradient(
            colors = listOf(
                Color(0xFF13242E),
                Color(0xFF122620)
            )
        ),
        borderColor = Color(0xFF2F5258),
        dividerColor = Color(0xFF254147),
        textPrimary = Color(0xFFF8FAFC),
        textSecondary = Color(0xFFCBD5E1),
        textMuted = Color(0xFF94A3B8),
        accentBlue = Color(0xFF38BDF8),
        accentGreen = Color(0xFF34D399),
        accentPurple = Color(0xFFC084FC),
        accentAmber = Color(0xFFFB923C),
        accentRed = Color(0xFFF87171)
    )
} else {
    CockpitPalette(
        isDark = false,
        screenBg = Color(0xFFDCEEE5),
        screenGradient = Brush.linearGradient(
            colors = listOf(
                Color(0xFFD6EFE3),
                Color(0xFFDCECF8),
                Color(0xFFFBE6D4)
            )
        ),
        cardBg = Color(0xFFE7F6EE),
        cardGradient = Brush.linearGradient(
            colors = listOf(
                Color(0xFFDDF3E8),
                Color(0xFFE2F0FC),
                Color(0xFFFDE9D7)
            )
        ),
        subCardBg = Color(0xFFF2FBF6),
        subCardGradient = Brush.horizontalGradient(
            colors = listOf(
                Color(0xFFE5F6ED),
                Color(0xFFE8F3FC),
                Color(0xFFFFEFE0)
            )
        ),
        deepSubCardBg = Color(0xFFD8EFE4),
        deepSubCardGradient = Brush.verticalGradient(
            colors = listOf(
                Color(0xFFDDF2E8),
                Color(0xFFDCECF8),
                Color(0xFFFBE7D5)
            )
        ),
        borderColor = Color(0xFF7FB39E),
        dividerColor = Color(0xFFB7D8C8),
        textPrimary = Color(0xFF0F172A),
        textSecondary = Color(0xFF1E293B),
        textMuted = Color(0xFF475569),
        accentBlue = Color(0xFF0284C7),
        accentGreen = Color(0xFF15803D),
        accentPurple = Color(0xFF7E22CE),
        accentAmber = Color(0xFFC2410C),
        accentRed = Color(0xFFB91C1C)
    )
}

@Composable
private fun StyledSurfaceCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(12.dp),
    border: BorderStroke? = null,
    solidColor: Color,
    gradient: Brush?,
    content: @Composable () -> Unit
) {
    Card(
        modifier = modifier,
        shape = shape,
        border = border,
        colors = CardDefaults.cardColors(
            containerColor = if (gradient != null) Color.Transparent else solidColor
        )
    ) {
        if (gradient != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(gradient)
            ) {
                content()
            }
        } else {
            content()
        }
    }
}

private data class HealthMetricEntry(
    val label: String,
    val value: String,
    val dateLabel: String = "",
    val isMealRow: Boolean = false
)

private data class HealthBlockGroup(
    val id: String,
    val title: String,
    val accentColor: Color,
    val icon: ImageVector,
    val items: List<HealthMetricEntry>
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

    val diff = yazioKcal - targetKcal
    val signText = if (diff > 0) "+$diff kcal" else "$diff kcal"
    val valueText = "$signText (cible $targetKcal)"

    val shortDate = String.format(
        Locale.FRANCE,
        "%02d/%02d",
        today.dayOfMonth,
        today.monthValue
    )

    return valueText to shortDate
}

private fun formatMealsBreakdownEntries(rawMealsSummary: String): List<HealthMetricEntry> {
    val labelsOrder = listOf("Petit-déjeuner", "Déjeuner", "Encas", "Dîner")
    val valuesByLabel = mutableMapOf<String, String>()

    if (rawMealsSummary.isNotBlank()) {
        val tokens = rawMealsSummary.split("•", "|", ";", "\n")
        for (token in tokens) {
            val clean = token.trim()
            if (clean.isBlank()) continue
            val lower = Normalizer.normalize(clean.lowercase(Locale.FRANCE), Normalizer.Form.NFD)
                .replace("\\p{Mn}+".toRegex(), "")
            val numMatch = Regex("(-?\\d+(?:[.,]\\d+)?)").find(clean)?.value
            val formattedNum = numMatch?.replace(",", ".")?.toDoubleOrNull()?.roundToInt()?.toString()
                ?: clean.substringAfterLast(" ").trim()

            when {
                lower.contains("p.dej") || lower.contains("pdej") || lower.contains("petit") ->
                    valuesByLabel["Petit-déjeuner"] = formattedNum
                lower.contains("encas") || lower.contains("coll") || lower.contains("gouter") || lower.contains("goûter") ->
                    valuesByLabel["Encas"] = formattedNum
                lower.contains("din") || lower.contains("diner") || lower.contains("dîner") || lower.contains("soir") ->
                    valuesByLabel["Dîner"] = formattedNum
                lower.contains("dej") ->
                    valuesByLabel["Déjeuner"] = formattedNum
            }
        }
    }

    return labelsOrder.map { lbl ->
        val v = valuesByLabel[lbl].orEmpty().ifBlank { "0" }
        HealthMetricEntry(
            label = lbl,
            value = v,
            dateLabel = "",
            isMealRow = true
        )
    }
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

private fun disciplineGroupKey(key: String, title: String): String? {
    val norm = "${key.lowercase(Locale.FRANCE)} ${title.lowercase(Locale.FRANCE)}"
    return when {
        norm.contains("run") || norm.contains("course") -> "course"
        norm.contains("bike") || norm.contains("velo") || norm.contains("vélo") -> "velo"
        norm.contains("hike") || norm.contains("rando") -> "randonnee"
        else -> null
    }
}

private suspend fun fetchGarminTracesFromGitHub(): Map<String, DisciplineTraceData> =
    withContext(Dispatchers.IO) {
        runCatching {
            val cacheBuster = if (GARMIN_TRACES_RAW_URL.contains("?")) {
                "&t=${System.currentTimeMillis()}"
            } else {
                "?t=${System.currentTimeMillis()}"
            }
            val conn = (URL(GARMIN_TRACES_RAW_URL + cacheBuster).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 12000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "CockpitGarminApp/1.0")
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()

            val root = JSONObject(body)
            val tracesObj = root.optJSONObject("traces") ?: return@runCatching emptyMap()
            val out = mutableMapOf<String, DisciplineTraceData>()

            for (groupKey in listOf("course", "velo", "randonnee")) {
                val item = tracesObj.optJSONObject(groupKey) ?: continue
                val ptsArr = item.optJSONArray("points") ?: continue
                val points = mutableListOf<TracePoint>()
                for (i in 0 until ptsArr.length()) {
                    val pObj = ptsArr.optJSONObject(i) ?: continue
                    val lat = pObj.optDouble("lat", Double.NaN)
                    val lon = pObj.optDouble("lon", Double.NaN)
                    if (!lat.isNaN() && !lon.isNaN() && lat in -90.0..90.0 && lon in -180.0..180.0) {
                        points.add(TracePoint(lat = lat, lon = lon))
                    }
                }
                if (points.size >= 2) {
                    out[groupKey] = DisciplineTraceData(
                        activityId = item.opt("activityId")?.toString().orEmpty(),
                        name = item.optString("name", ""),
                        startTimeLocal = item.optString("startTimeLocal", ""),
                        distanceKm = item.optDouble("distanceKm", 0.0),
                        elevationGainM = item.optInt("elevationGainM", 0),
                        points = points
                    )
                }
            }
            out
        }.getOrDefault(emptyMap())
    }

private fun lonToWorldX(lon: Double, zoom: Int): Double {
    val n = 2.0.pow(zoom)
    return ((lon + 180.0) / 360.0) * n * 256.0
}

private fun latToWorldY(lat: Double, zoom: Int): Double {
    val clampedLat = lat.coerceIn(-85.05112878, 85.05112878)
    val latRad = Math.toRadians(clampedLat)
    val n = 2.0.pow(zoom)
    return ((1.0 - ln(tan(latRad) + (1.0 / cos(latRad))) / Math.PI) / 2.0) * n * 256.0
}

private suspend fun fetchMapOverlayForTrace(
    points: List<TracePoint>,
    viewWidthPx: Float = 900f,
    viewHeightPx: Float = 520f
): MapOverlayBundle? =
    withContext(Dispatchers.IO) {
        if (points.size < 2) return@withContext null

        val minLat = points.minOf { it.lat }
        val maxLat = points.maxOf { it.lat }
        val minLon = points.minOf { it.lon }
        val maxLon = points.maxOf { it.lon }

        var chosenZoom = 13
        for (z in 15 downTo 9) {
            val x1 = lonToWorldX(minLon, z)
            val x2 = lonToWorldX(maxLon, z)
            val y1 = latToWorldY(maxLat, z)
            val y2 = latToWorldY(minLat, z)
            val spanX = max(x2 - x1, 64.0)
            val spanY = max(y2 - y1, 64.0)
            if (spanX <= 520.0 && spanY <= 340.0) {
                chosenZoom = z
                break
            }
        }

        val rawMinX = lonToWorldX(minLon, chosenZoom)
        val rawMaxX = lonToWorldX(maxLon, chosenZoom)
        val rawMinY = latToWorldY(maxLat, chosenZoom)
        val rawMaxY = latToWorldY(minLat, chosenZoom)

        val centerX = (rawMinX + rawMaxX) * 0.5
        val centerY = (rawMinY + rawMaxY) * 0.5
        val traceSpanX = max(rawMaxX - rawMinX, 32.0)
        val traceSpanY = max(rawMaxY - rawMinY, 32.0)

        val safeW = max(viewWidthPx, 200f).toDouble()
        val safeH = max(viewHeightPx, 160f).toDouble()
        val fitScale = min((safeW * 0.80) / traceSpanX, (safeH * 0.80) / traceSpanY)
            .coerceAtLeast(0.05)

        val visibleWorldW = safeW / fitScale
        val visibleWorldH = safeH / fitScale

        val originX = centerX - visibleWorldW * 0.5
        val originY = centerY - visibleWorldH * 0.5

        val maxTileIdx = (2.0.pow(chosenZoom).toInt() - 1).coerceAtLeast(0)
        val txStart = ((originX / 256.0).toInt() - 1).coerceIn(0, maxTileIdx)
        val txEnd = (((originX + visibleWorldW) / 256.0).toInt() + 1).coerceIn(0, maxTileIdx)
        val tyStart = ((originY / 256.0).toInt() - 1).coerceIn(0, maxTileIdx)
        val tyEnd = (((originY + visibleWorldH) / 256.0).toInt() + 1).coerceIn(0, maxTileIdx)

        if ((txEnd - txStart + 1) * (tyEnd - tyStart + 1) > 25) {
            return@withContext null
        }

        val tiles = mutableListOf<LoadedMapTile>()
        for (ty in tyStart..tyEnd) {
            for (tx in txStart..txEnd) {
                runCatching {
                    val tileUrl = "https://tile.openstreetmap.org/$chosenZoom/$tx/$ty.png"
                    val conn = (URL(tileUrl).openConnection() as HttpURLConnection).apply {
                        requestMethod = "GET"
                        connectTimeout = 6000
                        readTimeout = 8000
                        instanceFollowRedirects = true
                        setRequestProperty("User-Agent", "CockpitGarminApp/1.0 (Android)")
                    }
                    val bytes = conn.inputStream.use { it.readBytes() }
                    conn.disconnect()
                    val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    if (bmp != null) {
                        tiles.add(
                            LoadedMapTile(
                                tx = tx,
                                ty = ty,
                                bitmap = bmp.asImageBitmap()
                            )
                        )
                    }
                }
            }
        }

        MapOverlayBundle(
            zoom = chosenZoom,
            originWorldX = originX,
            originWorldY = originY,
            spanWorldX = visibleWorldW,
            spanWorldY = visibleWorldH,
            tiles = tiles
        )
    }

@Composable
private fun TraceMapCard(
    trace: DisciplineTraceData,
    routeColor: Color,
    palette: CockpitPalette,
    bodyFontFamily: FontFamily,
    mapHeight: Dp = 215.dp,
    modifier: Modifier = Modifier
) {
    var mapBundle by remember(trace.activityId, trace.points.size) {
        mutableStateOf<MapOverlayBundle?>(null)
    }
    var boxSizePx by remember { mutableStateOf(IntSize(900, 520)) }

    LaunchedEffect(trace.activityId, trace.points, boxSizePx) {
        mapBundle = fetchMapOverlayForTrace(
            points = trace.points,
            viewWidthPx = boxSizePx.width.toFloat(),
            viewHeightPx = boxSizePx.height.toFloat()
        )
    }

    StyledSurfaceCard(
        modifier = modifier.fillMaxWidth(),
        border = BorderStroke(1.dp, palette.borderColor),
        solidColor = palette.deepSubCardBg,
        gradient = palette.deepSubCardGradient
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = trace.name.ifBlank { "Trace du parcours" },
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = bodyFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "${trace.points.size} pts",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = bodyFontFamily,
                    color = palette.textMuted,
                    maxLines = 1,
                    softWrap = false
                )
            }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(mapHeight)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF18262E))
            ) {
                val density = LocalDensity.current
                val wPx = with(density) { maxWidth.roundToPx() }
                val hPx = with(density) { maxHeight.roundToPx() }
                LaunchedEffect(wPx, hPx) {
                    if (wPx > 0 && hPx > 0) {
                        boxSizePx = IntSize(wPx, hPx)
                    }
                }

                val bundle = mapBundle
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val canvasW = size.width
                    val canvasH = size.height
                    if (canvasW <= 1f || canvasH <= 1f) return@Canvas

                    if (bundle != null && bundle.tiles.isNotEmpty()) {
                        val traceWorldPts = trace.points.map { pt ->
                            lonToWorldX(pt.lon, bundle.zoom) to latToWorldY(pt.lat, bundle.zoom)
                        }
                        val traceMinX = traceWorldPts.minOf { it.first }
                        val traceMaxX = traceWorldPts.maxOf { it.first }
                        val traceMinY = traceWorldPts.minOf { it.second }
                        val traceMaxY = traceWorldPts.maxOf { it.second }

                        val traceMidX = ((traceMinX + traceMaxX) * 0.5).toFloat()
                        val traceMidY = ((traceMinY + traceMaxY) * 0.5).toFloat()
                        val traceSpanX = max((traceMaxX - traceMinX).toFloat(), 32f)
                        val traceSpanY = max((traceMaxY - traceMinY).toFloat(), 32f)

                        val fitScale = min(
                            (canvasW * 0.80f) / traceSpanX,
                            (canvasH * 0.80f) / traceSpanY
                        ).coerceAtLeast(0.05f)

                        val canvasMidX = canvasW * 0.5f
                        val canvasMidY = canvasH * 0.5f

                        fun worldToCanvas(wx: Double, wy: Double): Offset = Offset(
                            x = canvasMidX + (wx.toFloat() - traceMidX) * fitScale,
                            y = canvasMidY + (wy.toFloat() - traceMidY) * fitScale
                        )

                        for (tile in bundle.tiles) {
                            val topLeft = worldToCanvas(tile.tx * 256.0, tile.ty * 256.0)
                            val bottomRight = worldToCanvas((tile.tx + 1) * 256.0, (tile.ty + 1) * 256.0)

                            drawImage(
                                image = tile.bitmap,
                                dstOffset = IntOffset(
                                    topLeft.x.roundToInt(),
                                    topLeft.y.roundToInt()
                                ),
                                dstSize = IntSize(
                                    width = max(1, (bottomRight.x - topLeft.x).roundToInt()),
                                    height = max(1, (bottomRight.y - topLeft.y).roundToInt())
                                )
                            )
                        }

                        val screenPts = traceWorldPts.map { (wx, wy) -> worldToCanvas(wx, wy) }
                        if (screenPts.size >= 2) {
                            val haloPath = Path().apply {
                                moveTo(screenPts.first().x, screenPts.first().y)
                                for (i in 1 until screenPts.size) {
                                    lineTo(screenPts[i].x, screenPts[i].y)
                                }
                            }
                            drawPath(
                                path = haloPath,
                                color = Color.White.copy(alpha = 0.85f),
                                style = Stroke(
                                    width = 11f,
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                            drawPath(
                                path = haloPath,
                                color = routeColor,
                                style = Stroke(
                                    width = 6.5f,
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                            drawCircle(color = Color(0xFF16A34A), radius = 9f, center = screenPts.first())
                            drawCircle(color = Color.White, radius = 4f, center = screenPts.first())
                            drawCircle(color = Color(0xFFDC2626), radius = 9f, center = screenPts.last())
                            drawCircle(color = Color.White, radius = 4f, center = screenPts.last())
                        }
                    } else {
                        val minLat = trace.points.minOf { it.lat }
                        val maxLat = trace.points.maxOf { it.lat }
                        val minLon = trace.points.minOf { it.lon }
                        val maxLon = trace.points.maxOf { it.lon }
                        val spanLat = max(maxLat - minLat, 0.0005)
                        val spanLon = max(maxLon - minLon, 0.0005)
                        val pad = 24f
                        val usableW = max(canvasW - pad * 2f, 10f)
                        val usableH = max(canvasH - pad * 2f, 10f)
                        val geoScale = min(usableW / spanLon.toFloat(), usableH / spanLat.toFloat())
                        val traceW = spanLon.toFloat() * geoScale
                        val traceH = spanLat.toFloat() * geoScale
                        val startX = (canvasW - traceW) * 0.5f
                        val startY = (canvasH - traceH) * 0.5f

                        val pts = trace.points.map { pt ->
                            val nx = ((pt.lon - minLon) * geoScale).toFloat()
                            val ny = ((maxLat - pt.lat) * geoScale).toFloat()
                            Offset(
                                x = startX + nx,
                                y = startY + ny
                            )
                        }
                        if (pts.size >= 2) {
                            val path = Path().apply {
                                moveTo(pts.first().x, pts.first().y)
                                for (i in 1 until pts.size) {
                                    lineTo(pts[i].x, pts[i].y)
                                }
                            }
                            drawPath(
                                path = path,
                                color = routeColor,
                                style = Stroke(
                                    width = 6f,
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                            drawCircle(color = Color(0xFF16A34A), radius = 8f, center = pts.first())
                            drawCircle(color = Color(0xFFDC2626), radius = 8f, center = pts.last())
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "● Départ",
                        fontSize = 10.sp,
                        fontFamily = bodyFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF15803D)
                    )
                    Text(
                        text = "● Arrivée",
                        fontSize = 10.sp,
                        fontFamily = bodyFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFB91C1C)
                    )
                }

                Text(
                    text = "© OpenStreetMap",
                    fontSize = 9.sp,
                    fontFamily = bodyFontFamily,
                    color = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .background(Color.Black.copy(alpha = 0.45f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                )
            }
        }
    }
}

private fun disciplineIcon(key: String, title: String): ImageVector {
    val norm = "${key.lowercase(Locale.FRANCE)} ${title.lowercase(Locale.FRANCE)}"
    return when {
        norm.contains("run") || norm.contains("course") -> Icons.Rounded.PlayArrow
        norm.contains("bike") || norm.contains("velo") || norm.contains("vélo") -> Icons.Rounded.Refresh
        norm.contains("yoga") -> Icons.Rounded.Favorite
        norm.contains("strength") || norm.contains("muscu") -> Icons.Rounded.Star
        norm.contains("hike") || norm.contains("rando") -> Icons.Rounded.CheckCircle
        else -> Icons.Rounded.PlayArrow
    }
}

@DrawableRes
private fun resolveHeaderLogoRes(context: Context): Int {
    val candidates = listOf(
        "ic_cockpit_logo",
        "cockpit_logo",
        "illu_course",
        "illu_rando"
    )
    for (name in candidates) {
        val id = context.resources.getIdentifier(name, "drawable", context.packageName)
        if (id != 0) return id
    }
    return 0
}

@DrawableRes
private fun resolveDisciplineIllustrationRes(context: Context, key: String, title: String): Int {
    val norm = "${key.lowercase(Locale.FRANCE)} ${title.lowercase(Locale.FRANCE)}"
    val candidates = when {
        norm.contains("run") || norm.contains("course") ->
            listOf("illu_course", "illu_run", "course", "ic_course")
        norm.contains("bike") || norm.contains("velo") || norm.contains("vélo") ->
            listOf("illu_velo", "illu_bike", "velo", "ic_velo")
        norm.contains("yoga") ->
            listOf("illu_yoga", "yoga", "ic_yoga")
        norm.contains("strength") || norm.contains("muscu") ->
            listOf("illu_muscu", "illu_strength", "muscu", "ic_muscu")
        norm.contains("hike") || norm.contains("rando") ->
            listOf("illu_rando", "illu_hike", "rando", "ic_rando")
        else ->
            listOf("illu_course", "illu_velo", "illu_yoga", "illu_muscu", "illu_rando")
    }

    for (name in candidates) {
        val id = context.resources.getIdentifier(name, "drawable", context.packageName)
        if (id != 0) return id
    }
    return 0
}

private fun orderedDisciplines(disciplines: List<DisciplineSummary>): List<DisciplineSummary> {
    val orderRank: (DisciplineSummary) -> Int = { d ->
        val norm = "${d.key.lowercase(Locale.FRANCE)} ${d.title.lowercase(Locale.FRANCE)}"
        when {
            norm.contains("run") || norm.contains("course") -> 0
            norm.contains("bike") || norm.contains("velo") || norm.contains("vélo") -> 1
            norm.contains("yoga") -> 2
            norm.contains("strength") || norm.contains("muscu") -> 3
            norm.contains("hike") || norm.contains("rando") -> 4
            else -> 5
        }
    }
    return disciplines.sortedBy(orderRank)
}

@Composable
private fun HeaderAppAvatar(
    palette: CockpitPalette,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val resId = remember { resolveHeaderLogoRes(context) }
    val clickModifier = if (onClick != null) {
        modifier.clickable(onClick = onClick)
    } else {
        modifier
    }

    if (resId != 0) {
        Image(
            painter = painterResource(id = resId),
            contentDescription = "Menu Cockpit Santé Garmin",
            contentScale = ContentScale.Crop,
            modifier = clickModifier
                .size(46.dp)
                .clip(CircleShape)
        )
    } else {
        StyledSurfaceCard(
            modifier = clickModifier.size(46.dp),
            shape = CircleShape,
            border = BorderStroke(1.dp, palette.borderColor),
            solidColor = palette.cardBg,
            gradient = palette.cardGradient
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Favorite,
                    contentDescription = null,
                    tint = palette.accentBlue,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun DisciplineCircleBadge(
    key: String,
    title: String,
    palette: CockpitPalette,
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
                .size(54.dp)
                .clip(CircleShape)
        )
    } else {
        StyledSurfaceCard(
            modifier = modifier.size(54.dp),
            shape = CircleShape,
            border = BorderStroke(1.dp, palette.borderColor),
            solidColor = palette.subCardBg,
            gradient = palette.subCardGradient
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = disciplineIcon(key, title),
                    contentDescription = null,
                    tint = palette.accentBlue,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun OfficialRaceCard(
    officialActivities: List<ActivityItem>,
    palette: CockpitPalette,
    titleFontFamily: FontFamily,
    bodyFontFamily: FontFamily,
    onOpenRacePage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val latestOfficial = officialActivities.firstOrNull()

    StyledSurfaceCard(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenRacePage),
        border = BorderStroke(1.5.dp, palette.borderColor),
        solidColor = palette.cardBg,
        gradient = palette.cardGradient
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "COURSES OFFICIELLES (${officialActivities.size})",
                style = MaterialTheme.typography.labelMedium,
                fontFamily = titleFontFamily,
                fontWeight = FontWeight.Bold,
                color = palette.accentBlue,
                maxLines = 1,
                softWrap = false
            )
            Text(
                text = latestOfficial?.title ?: "Accéder aux courses officielles",
                style = MaterialTheme.typography.bodyLarge,
                fontFamily = bodyFontFamily,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Toucher pour ouvrir la page dédiée (dossards & photos)",
                style = MaterialTheme.typography.bodySmall,
                fontFamily = bodyFontFamily,
                color = palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun rememberLocalPhotoBitmap(photoPath: String?): ImageBitmap? {
    return remember(photoPath) {
        if (photoPath.isNullOrBlank()) return@remember null
        runCatching {
            val file = File(photoPath)
            if (!file.exists() || file.length() <= 0L) return@remember null
            val options = BitmapFactory.Options().apply {
                inSampleSize = 2
            }
            BitmapFactory.decodeFile(file.absolutePath, options)?.asImageBitmap()
        }.getOrNull()
    }
}

@Composable
private fun RacePhotoSelectorCard(
    title: String,
    photoPath: String?,
    filePrefix: String,
    palette: CockpitPalette,
    titleFontFamily: FontFamily,
    bodyFontFamily: FontFamily,
    onPhotoSelected: (String) -> Unit,
    onRemovePhoto: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showSourceDialog by remember { mutableStateOf(false) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val pickFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            saveRacePhotoToInternalStorage(context, uri, filePrefix)?.let(onPhotoSelected)
        }
    }

    val takePhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success: Boolean ->
        val cameraUri = pendingCameraUri
        if (success && cameraUri != null) {
            saveRacePhotoToInternalStorage(context, cameraUri, filePrefix)?.let(onPhotoSelected)
        }
        pendingCameraUri = null
    }

    fun launchCamera() {
        val tempFile = File.createTempFile("${filePrefix}_cam_", ".jpg", context.cacheDir)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            tempFile
        )
        pendingCameraUri = uri
        takePhotoLauncher.launch(uri)
    }

    fun launchFilePicker() {
        pickFileLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    if (showSourceDialog) {
        AlertDialog(
            onDismissRequest = { showSourceDialog = false },
            title = { Text(text = title, fontFamily = bodyFontFamily) },
            text = {
                Text(
                    text = "Prendre une photo avec l'appareil photo ou choisir un fichier existant :",
                    fontFamily = bodyFontFamily
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showSourceDialog = false
                        launchCamera()
                    }
                ) {
                    Text("Appareil photo", fontFamily = bodyFontFamily)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showSourceDialog = false
                        launchFilePicker()
                    }
                ) {
                    Text("Choisir un fichier", fontFamily = bodyFontFamily)
                }
            }
        )
    }

    StyledSurfaceCard(
        modifier = modifier.fillMaxWidth(),
        border = BorderStroke(1.dp, palette.borderColor),
        solidColor = palette.subCardBg,
        gradient = palette.subCardGradient
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title.uppercase(Locale.FRANCE),
                    style = MaterialTheme.typography.labelLarge,
                    fontFamily = titleFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = palette.accentBlue,
                    maxLines = 1,
                    softWrap = false
                )
                if (!photoPath.isNullOrBlank()) {
                    TextButton(onClick = onRemovePhoto) {
                        Text(
                            text = "Retirer",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = bodyFontFamily,
                            color = palette.textMuted,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            if (!photoPath.isNullOrBlank()) {
                AsyncImage(
                    model = File(photoPath),
                    contentDescription = title,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.deepSubCardBg)
                        .clickable { showSourceDialog = true }
                )
            } else {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.deepSubCardBg)
                        .clickable { showSourceDialog = true }
                ) {
                    Text(
                        text = "Aucune photo enregistrée",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = bodyFontFamily,
                        color = palette.textMuted
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { launchCamera() },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "Appareil photo",
                        fontFamily = bodyFontFamily,
                        color = palette.textPrimary,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                OutlinedButton(
                    onClick = { launchFilePicker() },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "Choisir un fichier",
                        fontFamily = bodyFontFamily,
                        color = palette.textPrimary,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
private fun OfficialRaceDetailEditor(
    race: OfficialRace,
    palette: CockpitPalette,
    titleFontFamily: FontFamily,
    bodyFontFamily: FontFamily,
    onSaveRace: (OfficialRace) -> Unit,
    modifier: Modifier = Modifier
) {
    var name by remember(race.id) { mutableStateOf(race.name) }
    var dateLabel by remember(race.id) { mutableStateOf(race.dateLabel) }
    var bibNumber by remember(race.id) { mutableStateOf(race.bibNumber) }
    var categoryRank by remember(race.id) { mutableStateOf(race.categoryRank) }
    var distanceLabel by remember(race.id) { mutableStateOf(race.distanceLabel) }
    var location by remember(race.id) { mutableStateOf(race.location) }
    var targetTime by remember(race.id) { mutableStateOf(race.targetTime) }
    var notes by remember(race.id) { mutableStateOf(race.notes) }
    var bibPhotoPath by remember(race.id) { mutableStateOf(race.bibPhotoPath) }
    var medalPhotoPath by remember(race.id) { mutableStateOf(race.medalPhotoPath) }
    var savedBanner by remember(race.id) { mutableStateOf(false) }

    val computedCategory = remember(dateLabel) {
        computeMasterCategoryForRaceDate(dateLabel)
    }

    LaunchedEffect(race) {
        name = race.name
        dateLabel = race.dateLabel
        bibNumber = race.bibNumber
        categoryRank = race.categoryRank
        distanceLabel = race.distanceLabel
        location = race.location
        targetTime = race.targetTime
        notes = race.notes
        bibPhotoPath = race.bibPhotoPath
        medalPhotoPath = race.medalPhotoPath
    }

    val fieldColors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
        focusedTextColor = palette.textPrimary,
        unfocusedTextColor = palette.textPrimary,
        focusedLabelColor = palette.accentBlue,
        unfocusedLabelColor = palette.textSecondary,
        focusedBorderColor = palette.accentBlue,
        unfocusedBorderColor = palette.borderColor,
        cursorColor = palette.accentBlue
    )

    fun buildUpdatedRace(
        newBibPhoto: String? = bibPhotoPath,
        newMedalPhoto: String? = medalPhotoPath
    ): OfficialRace = race.copy(
        name = name.trim(),
        dateLabel = dateLabel.trim(),
        bibNumber = bibNumber.trim(),
        categoryRank = categoryRank.trim(),
        distanceLabel = distanceLabel.trim(),
        location = location.trim(),
        targetTime = targetTime.trim(),
        notes = notes.trim(),
        bibPhotoPath = newBibPhoto,
        medalPhotoPath = newMedalPhoto
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        StyledSurfaceCard(
            modifier = Modifier.fillMaxWidth(),
            border = BorderStroke(1.5.dp, palette.borderColor),
            solidColor = palette.cardBg,
            gradient = palette.cardGradient
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "DOSSARD & INFOS DE COURSE",
                    style = MaterialTheme.typography.labelLarge,
                    fontFamily = titleFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = palette.accentBlue
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        savedBanner = false
                    },
                    singleLine = true,
                    colors = fieldColors,
                    label = { Text("Nom de la course", fontFamily = bodyFontFamily) },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = bibNumber,
                        onValueChange = {
                            bibNumber = it
                            savedBanner = false
                        },
                        singleLine = true,
                        colors = fieldColors,
                        label = { Text("N° dossard", fontFamily = bodyFontFamily) },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = categoryRank,
                        onValueChange = {
                            categoryRank = it
                            savedBanner = false
                        },
                        singleLine = true,
                        colors = fieldColors,
                        label = { Text("Place $computedCategory (ex. 13e)", fontFamily = bodyFontFamily) },
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = dateLabel,
                    onValueChange = {
                        dateLabel = it
                        savedBanner = false
                    },
                    singleLine = true,
                    colors = fieldColors,
                    label = { Text("Date (catégorie auto : $computedCategory)", fontFamily = bodyFontFamily) },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = distanceLabel,
                        onValueChange = {
                            distanceLabel = it
                            savedBanner = false
                        },
                        singleLine = true,
                        colors = fieldColors,
                        label = { Text("Distance", fontFamily = bodyFontFamily) },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = targetTime,
                        onValueChange = {
                            targetTime = it
                            savedBanner = false
                        },
                        singleLine = true,
                        colors = fieldColors,
                        label = { Text("Temps / Allure", fontFamily = bodyFontFamily) },
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = location,
                    onValueChange = {
                        location = it
                        savedBanner = false
                    },
                    singleLine = true,
                    colors = fieldColors,
                    label = { Text("Lieu", fontFamily = bodyFontFamily) },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = {
                        notes = it
                        savedBanner = false
                    },
                    colors = fieldColors,
                    label = { Text("Notes (SAS, ravitaillement, ressenti...)", fontFamily = bodyFontFamily) },
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        onSaveRace(buildUpdatedRace())
                        savedBanner = true
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accentBlue,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (savedBanner) "Enregistré ✓" else "Enregistrer",
                        fontFamily = bodyFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        RacePhotoSelectorCard(
            title = "Photo du dossard",
            photoPath = bibPhotoPath,
            filePrefix = "dossard_${race.id}",
            palette = palette,
            titleFontFamily = titleFontFamily,
            bodyFontFamily = bodyFontFamily,
            onPhotoSelected = { savedPath ->
                bibPhotoPath = savedPath
                onSaveRace(buildUpdatedRace(newBibPhoto = savedPath))
                savedBanner = true
            },
            onRemovePhoto = {
                bibPhotoPath = null
                onSaveRace(buildUpdatedRace(newBibPhoto = null))
                savedBanner = true
            }
        )

        RacePhotoSelectorCard(
            title = "Photo de la médaille",
            photoPath = medalPhotoPath,
            filePrefix = "medaille_${race.id}",
            palette = palette,
            titleFontFamily = titleFontFamily,
            bodyFontFamily = bodyFontFamily,
            onPhotoSelected = { savedPath ->
                medalPhotoPath = savedPath
                onSaveRace(buildUpdatedRace(newMedalPhoto = savedPath))
                savedBanner = true
            },
            onRemovePhoto = {
                medalPhotoPath = null
                onSaveRace(buildUpdatedRace(newMedalPhoto = null))
                savedBanner = true
            }
        )
    }
}

@Composable
private fun OfficialRacesPage(
    officialActivities: List<ActivityItem>,
    savedRaces: List<OfficialRace>,
    palette: CockpitPalette,
    titleFontFamily: FontFamily,
    bodyFontFamily: FontFamily,
    onBack: () -> Unit,
    onSaveRace: (OfficialRace) -> Unit,
    modifier: Modifier = Modifier
) {
    val firstActivityKey = remember(officialActivities) {
        officialActivities.firstOrNull()?.let(::buildOfficialRaceKey)
    }
    var selectedRaceId by remember(firstActivityKey) {
        mutableStateOf(firstActivityKey ?: savedRaces.firstOrNull()?.id)
    }

    val activeRace = remember(savedRaces, selectedRaceId, officialActivities) {
        savedRaces.firstOrNull { it.id == selectedRaceId }
            ?: officialActivities.firstOrNull()?.let { act ->
                val key = buildOfficialRaceKey(act)
                savedRaces.firstOrNull { it.id == key } ?: OfficialRace(
                    id = key,
                    name = act.title,
                    dateLabel = act.date,
                    bibNumber = "",
                    categoryRank = "",
                    distanceLabel = act.distanceKm.takeIf { it.isNotBlank() && it != "0,00" }?.let { "$it km" }.orEmpty(),
                    location = "",
                    targetTime = listOfNotNull(
                        act.durationSec.takeIf { it.isNotBlank() },
                        act.pace.takeIf { it.isNotBlank() }?.let { "$it/km" }
                    ).joinToString(" • "),
                    notes = ""
                )
            }
            ?: savedRaces.firstOrNull()
    }

    val totalKm = remember(officialActivities) {
        officialActivities.sumOf { parseNumberFrench(it.distanceKm) ?: 0.0 }
    }
    val totalElevation = remember(officialActivities) {
        officialActivities.sumOf { parseNumberFrench(it.elevationGainM)?.toInt() ?: 0 }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.screenGradient)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onBack) {
                    Text(
                        text = "← Cockpit",
                        fontFamily = bodyFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.accentBlue,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                Text(
                    text = "Courses officielles",
                    style = MaterialTheme.typography.titleLarge,
                    fontFamily = titleFontFamily,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = "${officialActivities.size}",
                    style = MaterialTheme.typography.labelLarge,
                    fontFamily = titleFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = palette.accentBlue,
                    maxLines = 1,
                    softWrap = false
                )
            }

            StyledSurfaceCard(
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.5.dp, palette.borderColor),
                solidColor = palette.cardBg,
                gradient = palette.cardGradient
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "COURSES (Type_evenement = Course)",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = bodyFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = palette.accentBlue
                        )
                        Text(
                            text = "${officialActivities.size} courses • ${String.format(Locale.FRANCE, "%.1f km", totalKm)}" +
                                if (totalElevation > 0) " • D+ ${totalElevation}m" else "",
                            style = MaterialTheme.typography.bodyMedium,
                            fontFamily = bodyFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.textPrimary
                        )
                    }
                }
            }

            if (officialActivities.isEmpty()) {
                StyledSurfaceCard(
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, palette.borderColor),
                    solidColor = palette.subCardBg,
                    gradient = palette.subCardGradient
                ) {
                    Text(
                        text = "Aucune activité avec Type_evenement = \"Course\" trouvée pour l'instant.",
                        modifier = Modifier.padding(14.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        fontFamily = bodyFontFamily,
                        color = palette.textMuted
                    )
                }
            } else {
                for (act in officialActivities) {
                    val actKey = buildOfficialRaceKey(act)
                    val linkedRace = savedRaces.firstOrNull { r ->
                        r.id == actKey ||
                            (r.name.trim().equals(act.title.trim(), ignoreCase = true) &&
                                r.dateLabel.trim().equals(act.date.trim(), ignoreCase = true))
                    }
                    val isSelected = activeRace?.id == (linkedRace?.id ?: actKey)
                    val bibBmp = rememberLocalPhotoBitmap(linkedRace?.bibPhotoPath)
                    val medalBmp = rememberLocalPhotoBitmap(linkedRace?.medalPhotoPath)
                    val effectiveDate = linkedRace?.dateLabel?.takeIf { it.isNotBlank() } ?: act.date
                    val categoryLine = formatCategoryAndRankLabel(
                        raceDateRaw = effectiveDate,
                        categoryRank = linkedRace?.categoryRank
                    )

                    StyledSurfaceCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedRaceId = linkedRace?.id ?: actKey
                            },
                        border = BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) palette.accentBlue else palette.borderColor
                        ),
                        solidColor = palette.subCardBg,
                        gradient = palette.subCardGradient
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min)
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            // Colonne gauche : Description de la course + catégorie/place + dossard + infos ajoutées
                            Column(
                                modifier = Modifier
                                    .weight(1.38f)
                                    .fillMaxHeight(),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Text(
                                        text = linkedRace?.name?.takeIf { it.isNotBlank() } ?: act.title,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontFamily = bodyFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.textPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (!linkedRace?.bibNumber.isNullOrBlank()) {
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "#${linkedRace!!.bibNumber}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontFamily = titleFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.accentBlue,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }

                                Text(
                                    text = categoryLine,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontFamily = bodyFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.accentGreen,
                                    maxLines = 1,
                                    softWrap = false
                                )

                                val details = listOfNotNull(
                                    effectiveDate.takeIf { it.isNotBlank() },
                                    linkedRace?.distanceLabel?.takeIf { it.isNotBlank() }
                                        ?: act.distanceKm.takeIf { it.isNotBlank() && it != "0,00" }?.let { "$it km" },
                                    linkedRace?.targetTime?.takeIf { it.isNotBlank() }
                                        ?: listOfNotNull(
                                            act.durationSec.takeIf { it.isNotBlank() },
                                            act.pace.takeIf { it.isNotBlank() }?.let { "$it/km" }
                                        ).joinToString(" • ").takeIf { it.isNotBlank() },
                                    act.elevationGainM.takeIf { it.isNotBlank() && it != "0" }?.let { "D+ ${it}m" },
                                    act.avgHrBpm.takeIf { it.isNotBlank() }?.let { "${it} bpm" }
                                ).joinToString(" • ")

                                if (details.isNotBlank()) {
                                    Text(
                                        text = details,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = bodyFontFamily,
                                        color = palette.textSecondary
                                    )
                                }

                                val extraInfo = listOfNotNull(
                                    linkedRace?.location?.takeIf { it.isNotBlank() },
                                    linkedRace?.notes?.takeIf { it.isNotBlank() }
                                ).joinToString(" • ")

                                if (extraInfo.isNotBlank()) {
                                    Text(
                                        text = extraInfo,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = bodyFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.accentAmber,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            // Colonne droite : 2 blocs empilés (Dossard en haut, Médaille en bas)
                            Column(
                                modifier = Modifier
                                    .weight(0.82f)
                                    .fillMaxHeight(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StyledSurfaceCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(68.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, palette.borderColor),
                                    solidColor = palette.deepSubCardBg,
                                    gradient = palette.deepSubCardGradient
                                ) {
                                    if (bibBmp != null) {
                                        Image(
                                            bitmap = bibBmp,
                                            contentDescription = "Dossard",
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.fillMaxSize()
                                        ) {
                                            Text(
                                                text = "Dossard",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontFamily = bodyFontFamily,
                                                color = palette.textMuted,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }

                                StyledSurfaceCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(68.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, palette.borderColor),
                                    solidColor = palette.deepSubCardBg,
                                    gradient = palette.deepSubCardGradient
                                ) {
                                    if (medalBmp != null) {
                                        Image(
                                            bitmap = medalBmp,
                                            contentDescription = "Médaille",
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.fillMaxSize()
                                        ) {
                                            Text(
                                                text = "Médaille",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontFamily = bodyFontFamily,
                                                color = palette.textMuted,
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

            if (activeRace != null) {
                OfficialRaceDetailEditor(
                    race = activeRace,
                    palette = palette,
                    titleFontFamily = titleFontFamily,
                    bodyFontFamily = bodyFontFamily,
                    onSaveRace = onSaveRace
                )
            }

            Spacer(Modifier.height(24.dp))
        }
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
    var headerMenuExpanded by remember { mutableStateOf(false) }
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("cockpit_prefs", Context.MODE_PRIVATE) }
    var isDarkMode by remember {
        mutableStateOf(prefs.getBoolean("cockpit_dark_mode", true))
    }
    val palette = remember(isDarkMode) { cockpitPalette(isDarkMode) }
    val titleFontFamily = rememberTitleFontFamily()
    val bodyFontFamily = rememberBodyFontFamily()
    var weeklyDays by remember { mutableStateOf<List<WeeklyDayWeather>>(emptyList()) }
    var tracesByDiscipline by remember { mutableStateOf(emptyMap<String, DisciplineTraceData>()) }
    var officialRaces by remember(context) {
        mutableStateOf(loadOfficialRacesFromStorage(context))
    }
    var showOfficialRacePage by remember { mutableStateOf(false) }

    val officialActivities = remember(state.payload.activities) {
        state.payload.activities.filter(::isOfficialRaceActivity)
    }

    LaunchedEffect(officialActivities) {
        if (officialActivities.isNotEmpty()) {
            val merged = mergeGarminOfficialRaces(officialRaces, officialActivities)
            if (merged != officialRaces) {
                officialRaces = merged
                saveOfficialRacesToStorage(context, merged)
            }
        }
    }

    suspend fun refreshWeekly() {
        val fetched = fetchWeeklyWeatherForDevice(context)
        if (fetched.isNotEmpty()) {
            weeklyDays = fetched
        }
    }

    suspend fun refreshTraces() {
        val fetchedTraces = fetchGarminTracesFromGitHub()
        if (fetchedTraces.isNotEmpty()) {
            tracesByDiscipline = fetchedTraces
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
        refreshTraces()
        if (endpointUrl.isBlank() || autoRefreshMinutes <= 0L) return@LaunchedEffect
        while (true) {
            delay(autoRefreshMinutes * 60_000L)
            viewModel.refresh(endpointUrl)
            refreshWeekly()
            refreshTraces()
        }
    }

    if (showOfficialRacePage) {
        BackHandler(enabled = true) {
            showOfficialRacePage = false
        }

        OfficialRacesPage(
            officialActivities = officialActivities,
            savedRaces = officialRaces,
            palette = palette,
            titleFontFamily = titleFontFamily,
            bodyFontFamily = bodyFontFamily,
            onBack = { showOfficialRacePage = false },
            onSaveRace = { updatedRace ->
                val updatedList = if (officialRaces.any { it.id == updatedRace.id }) {
                    officialRaces.map { if (it.id == updatedRace.id) updatedRace else it }
                } else {
                    listOf(updatedRace) + officialRaces
                }
                officialRaces = updatedList
                saveOfficialRacesToStorage(context, updatedList)
            },
            modifier = modifier
        )
        return
    }

    val payload = state.payload
    val health = payload.health
    val activities = payload.activities
    val sortedDisciplines = remember(payload.disciplines) {
        orderedDisciplines(payload.disciplines)
    }
    val hasAnyData = payload.rawJson.isNotBlank() ||
        health.date.isNotBlank() ||
        health.sleepHours.isNotBlank() ||
        health.nutritionCaloriesKcal.isNotBlank() ||
        activities.isNotEmpty() ||
        sortedDisciplines.isNotEmpty()

    val todayFormatted = remember { formatFrenchDayMonthYear() }
    val dateLabelText = payload.agenda.dateLabel.ifBlank { todayFormatted }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(palette.screenGradient)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box {
                    HeaderAppAvatar(
                        palette = palette,
                        onClick = { headerMenuExpanded = true }
                    )

                    DropdownMenu(
                        expanded = headerMenuExpanded,
                        onDismissRequest = { headerMenuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Courses officielles (${officialActivities.size})",
                                    fontFamily = bodyFontFamily,
                                    color = palette.accentBlue
                                )
                            },
                            onClick = {
                                headerMenuExpanded = false
                                showOfficialRacePage = true
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = if (isDarkMode) "Mode Clair" else "Mode Sombre",
                                    fontFamily = bodyFontFamily,
                                    color = palette.textPrimary
                                )
                            },
                            onClick = {
                                val next = !isDarkMode
                                isDarkMode = next
                                prefs.edit().putBoolean("cockpit_dark_mode", next).apply()
                                headerMenuExpanded = false
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = if (state.isLoading) "Actualisation en cours..." else "Actualiser",
                                    fontFamily = bodyFontFamily,
                                    color = palette.textPrimary
                                )
                            },
                            enabled = !state.isLoading,
                            onClick = {
                                headerMenuExpanded = false
                                viewModel.refresh(endpointUrl)
                            }
                        )
                        HorizontalDivider(color = palette.dividerColor)
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Auto ${autoRefreshMinutes} min",
                                    fontFamily = bodyFontFamily,
                                    color = palette.textMuted
                                )
                            },
                            enabled = false,
                            onClick = {}
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Cockpit Santé Garmin",
                        style = MaterialTheme.typography.headlineSmall,
                        fontFamily = titleFontFamily,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (state.isLoading) {
                        Text(
                            text = "Synchronisation en cours...",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = bodyFontFamily,
                            color = palette.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (state.isLoading && !hasAnyData) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(color = palette.accentBlue)
                    Text(
                        text = "Récupération des données...",
                        fontFamily = bodyFontFamily,
                        color = palette.textSecondary
                    )
                }
            }

            OfficialRaceCard(
                officialActivities = officialActivities,
                palette = palette,
                titleFontFamily = titleFontFamily,
                bodyFontFamily = bodyFontFamily,
                onOpenRacePage = { showOfficialRacePage = true }
            )

            if (!hasAnyData) {
                StyledSurfaceCard(
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, palette.borderColor),
                    solidColor = palette.cardBg,
                    gradient = palette.cardGradient
                ) {
                    Text(
                        text = "En attente de données",
                        modifier = Modifier.padding(14.dp),
                        fontFamily = bodyFontFamily,
                        color = palette.textPrimary
                    )
                }
            } else {
                TopFeteVacancesObjectifRow(
                    agenda = payload.agenda,
                    dateDisplay = dateLabelText,
                    palette = palette,
                    titleFontFamily = titleFontFamily,
                    bodyFontFamily = bodyFontFamily
                )

                WeatherSplitRow(
                    weatherLeft = payload.weatherSaintMaurice,
                    weatherRight = payload.weatherGrasse,
                    weeklyDays = weeklyDays,
                    palette = palette,
                    titleFontFamily = titleFontFamily,
                    bodyFontFamily = bodyFontFamily,
                    onCitySelected = {
                        if (endpointUrl.isNotBlank()) {
                            viewModel.refresh(endpointUrl)
                        }
                    }
                )

                HealthHorizontalStrip(
                    health = health,
                    activities = activities,
                    palette = palette,
                    titleFontFamily = titleFontFamily,
                    bodyFontFamily = bodyFontFamily,
                    modifier = Modifier.fillMaxWidth()
                )

                ActivitiesStackColumn(
                    disciplines = sortedDisciplines,
                    tracesByDiscipline = tracesByDiscipline,
                    palette = palette,
                    titleFontFamily = titleFontFamily,
                    bodyFontFamily = bodyFontFamily,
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
                        fontFamily = bodyFontFamily,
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
                        fontFamily = bodyFontFamily,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (showRawJson) {
                    StyledSurfaceCard(
                        modifier = Modifier.fillMaxWidth(),
                        solidColor = palette.deepSubCardBg,
                        gradient = palette.deepSubCardGradient
                    ) {
                        Text(
                            text = payload.rawJson,
                            modifier = Modifier.padding(12.dp),
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = bodyFontFamily,
                            color = palette.textSecondary
                        )
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun TopFeteVacancesObjectifRow(
    agenda: AgendaContext,
    dateDisplay: String,
    palette: CockpitPalette,
    titleFontFamily: FontFamily,
    bodyFontFamily: FontFamily,
    modifier: Modifier = Modifier
) {
    var goalIndex by remember { mutableIntStateOf(0) }
    val safeGoal = agenda.goals.getOrNull(goalIndex.coerceIn(0, (agenda.goals.size - 1).coerceAtLeast(0)))

    StyledSurfaceCard(
        modifier = modifier.fillMaxWidth(),
        border = BorderStroke(1.5.dp, palette.borderColor),
        solidColor = palette.cardBg,
        gradient = palette.cardGradient
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp)
        ) {
            val stackVertically = maxWidth < 560.dp

            if (stackVertically) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FeteEtVacancesGroupBox(
                        dateDisplay = dateDisplay,
                        nameDay = agenda.nameDay.ifBlank { "Non renseignée" },
                        holidays = agenda.schoolHolidays.ifBlank { "Hors période" },
                        stackVertically = true,
                        palette = palette,
                        titleFontFamily = titleFontFamily,
                        bodyFontFamily = bodyFontFamily,
                        modifier = Modifier.fillMaxWidth()
                    )
                    ObjectifDetailBox(
                        goal = safeGoal,
                        totalGoals = agenda.goals.size,
                        goalIndex = goalIndex,
                        onNextGoal = {
                            if (agenda.goals.isNotEmpty()) {
                                goalIndex = (goalIndex + 1) % agenda.goals.size
                            }
                        },
                        palette = palette,
                        titleFontFamily = titleFontFamily,
                        bodyFontFamily = bodyFontFamily,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    FeteEtVacancesGroupBox(
                        dateDisplay = dateDisplay,
                        nameDay = agenda.nameDay.ifBlank { "Non renseignée" },
                        holidays = agenda.schoolHolidays.ifBlank { "Hors période" },
                        stackVertically = false,
                        palette = palette,
                        titleFontFamily = titleFontFamily,
                        bodyFontFamily = bodyFontFamily,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                    ObjectifDetailBox(
                        goal = safeGoal,
                        totalGoals = agenda.goals.size,
                        goalIndex = goalIndex,
                        onNextGoal = {
                            if (agenda.goals.isNotEmpty()) {
                                goalIndex = (goalIndex + 1) % agenda.goals.size
                            }
                        },
                        palette = palette,
                        titleFontFamily = titleFontFamily,
                        bodyFontFamily = bodyFontFamily,
                        modifier = Modifier
                            .weight(1.25f)
                            .fillMaxHeight()
                    )
                }
            }
        }
    }
}

@Composable
private fun FeteEtVacancesGroupBox(
    dateDisplay: String,
    nameDay: String,
    holidays: String,
    stackVertically: Boolean,
    palette: CockpitPalette,
    titleFontFamily: FontFamily,
    bodyFontFamily: FontFamily,
    modifier: Modifier = Modifier
) {
    val fallbackDate = remember { formatFrenchDayMonthYear() }
    val safeDateText = dateDisplay.ifBlank { fallbackDate }
    val targetDate = remember(safeDateText) {
        parseFlexibleLocalDate(safeDateText) ?: LocalDate.now()
    }
    val moonPhase = remember(targetDate) {
        computeMoonPhaseForDate(targetDate)
    }

    StyledSurfaceCard(
        modifier = modifier,
        border = BorderStroke(1.dp, palette.borderColor),
        solidColor = palette.subCardBg,
        gradient = palette.subCardGradient
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (!stackVertically) Modifier.weight(1f) else Modifier),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = palette.accentPurple,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "FÊTE",
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = titleFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = palette.accentPurple,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    Text(
                        text = safeDateText,
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = bodyFontFamily,
                        color = palette.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = nameDay,
                        style = MaterialTheme.typography.bodyMedium,
                        fontFamily = bodyFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                StyledSurfaceCard(
                    modifier = Modifier.width(88.dp),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, palette.borderColor),
                    solidColor = palette.deepSubCardBg,
                    gradient = palette.deepSubCardGradient
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = moonPhase.emoji,
                            fontSize = 30.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                        Text(
                            text = moonPhase.label,
                            fontSize = 10.sp,
                            fontFamily = bodyFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.textPrimary,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${moonPhase.illuminationPct}%",
                            fontSize = 9.sp,
                            fontFamily = bodyFontFamily,
                            color = palette.textMuted,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            HorizontalDivider(color = palette.dividerColor)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (!stackVertically) Modifier.weight(1f) else Modifier),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DateRange,
                        contentDescription = null,
                        tint = palette.accentAmber,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "VACANCES",
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = titleFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = palette.accentAmber,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                Text(
                    text = holidays,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = bodyFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary
                )
            }
        }
    }
}

@Composable
private fun ObjectifDetailBox(
    goal: RaceGoal?,
    totalGoals: Int,
    goalIndex: Int,
    onNextGoal: () -> Unit,
    palette: CockpitPalette,
    titleFontFamily: FontFamily,
    bodyFontFamily: FontFamily,
    modifier: Modifier = Modifier
) {
    StyledSurfaceCard(
        modifier = modifier,
        border = BorderStroke(1.dp, palette.borderColor),
        solidColor = palette.subCardBg,
        gradient = palette.subCardGradient
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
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
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = palette.accentBlue,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "OBJECTIF",
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = titleFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = palette.accentBlue,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                if (totalGoals > 1) {
                    TextButton(onClick = onNextGoal) {
                        Text(
                            text = "${goalIndex + 1}/$totalGoals →",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = bodyFontFamily,
                            color = palette.accentBlue,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            if (goal != null) {
                Text(
                    text = goal.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontFamily = bodyFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
                val meta = listOfNotNull(
                    goal.countdown.takeIf { it.isNotBlank() },
                    goal.dateTime.takeIf { it.isNotBlank() },
                    goal.location.takeIf { it.isNotBlank() }
                ).joinToString(" • ")
                if (meta.isNotBlank()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = bodyFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textSecondary
                    )
                }
                if (goal.description.isNotBlank()) {
                    Text(
                        text = goal.description,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = bodyFontFamily,
                        color = palette.textMuted
                    )
                }
            } else {
                Text(
                    text = "Aucun objectif planifié",
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = bodyFontFamily,
                    color = palette.textMuted
                )
            }
        }
    }
}

@Composable
private fun WeatherSplitRow(
    weatherLeft: WeatherLocationBlock,
    weatherRight: WeatherLocationBlock,
    weeklyDays: List<WeeklyDayWeather>,
    palette: CockpitPalette,
    titleFontFamily: FontFamily,
    bodyFontFamily: FontFamily,
    onCitySelected: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("cockpit_prefs", Context.MODE_PRIVATE) }
    var showCityDialog by remember { mutableStateOf(false) }
    var cityInput by remember {
        mutableStateOf(prefs.getString("selected_weather_city", "Grasse") ?: "Grasse")
    }

    if (showCityDialog) {
        val quickCities = listOf("Grasse", "Nice", "Chamonix", "Annecy", "Le Havre", "Paris")
        AlertDialog(
            onDismissRequest = { showCityDialog = false },
            title = { Text("Ville du 2e bloc météo", fontFamily = bodyFontFamily) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = cityInput,
                        onValueChange = { cityInput = it },
                        singleLine = true,
                        label = { Text("Nom de la ville", fontFamily = bodyFontFamily) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        quickCities.take(3).forEach { c ->
                            TextButton(onClick = { cityInput = c }) {
                                Text(c, fontFamily = bodyFontFamily, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        quickCities.drop(3).forEach { c ->
                            TextButton(onClick = { cityInput = c }) {
                                Text(c, fontFamily = bodyFontFamily, maxLines = 1, softWrap = false)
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
                    Text("Valider", fontFamily = bodyFontFamily)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCityDialog = false }) {
                    Text("Annuler", fontFamily = bodyFontFamily)
                }
            }
        )
    }

    StyledSurfaceCard(
        modifier = modifier.fillMaxWidth(),
        border = BorderStroke(1.5.dp, palette.borderColor),
        solidColor = palette.cardBg,
        gradient = palette.cardGradient
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp)
        ) {
            val stackVertically = maxWidth < 620.dp

            if (stackVertically) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TwoMeteoCard(
                        weatherLeft = weatherLeft,
                        weatherRight = weatherRight,
                        palette = palette,
                        titleFontFamily = titleFontFamily,
                        bodyFontFamily = bodyFontFamily,
                        onEditCity2 = {
                            cityInput = prefs.getString("selected_weather_city", "Grasse") ?: "Grasse"
                            showCityDialog = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    MeteoSemaineCard(
                        locationLabel = weatherLeft.city.ifBlank { "POSITION" },
                        days = weeklyDays,
                        palette = palette,
                        titleFontFamily = titleFontFamily,
                        bodyFontFamily = bodyFontFamily,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    TwoMeteoCard(
                        weatherLeft = weatherLeft,
                        weatherRight = weatherRight,
                        palette = palette,
                        titleFontFamily = titleFontFamily,
                        bodyFontFamily = bodyFontFamily,
                        onEditCity2 = {
                            cityInput = prefs.getString("selected_weather_city", "Grasse") ?: "Grasse"
                            showCityDialog = true
                        },
                        modifier = Modifier
                            .weight(1.05f)
                            .fillMaxHeight()
                    )
                    MeteoSemaineCard(
                        locationLabel = weatherLeft.city.ifBlank { "POSITION" },
                        days = weeklyDays,
                        palette = palette,
                        titleFontFamily = titleFontFamily,
                        bodyFontFamily = bodyFontFamily,
                        modifier = Modifier
                            .weight(1.25f)
                            .fillMaxHeight()
                    )
                }
            }
        }
    }
}

@Composable
private fun TwoMeteoCard(
    weatherLeft: WeatherLocationBlock,
    weatherRight: WeatherLocationBlock,
    palette: CockpitPalette,
    titleFontFamily: FontFamily,
    bodyFontFamily: FontFamily,
    onEditCity2: () -> Unit,
    modifier: Modifier = Modifier
) {
    StyledSurfaceCard(
        modifier = modifier,
        border = BorderStroke(1.dp, palette.borderColor),
        solidColor = palette.subCardBg,
        gradient = palette.subCardGradient
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = palette.accentBlue,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "2 MÉTÉO",
                        style = MaterialTheme.typography.titleSmall,
                        fontFamily = titleFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = palette.accentBlue,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                TextButton(onClick = onEditCity2) {
                    Text(
                        text = "Ville 2",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = bodyFontFamily,
                        color = palette.textMuted,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                WeatherMiniColumn(
                    block = weatherLeft,
                    titleColor = palette.accentBlue,
                    palette = palette,
                    bodyFontFamily = bodyFontFamily,
                    modifier = Modifier.weight(1f)
                )
                WeatherMiniColumn(
                    block = weatherRight,
                    titleColor = palette.accentGreen,
                    palette = palette,
                    bodyFontFamily = bodyFontFamily,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun WeatherMiniColumn(
    block: WeatherLocationBlock,
    titleColor: Color,
    palette: CockpitPalette,
    bodyFontFamily: FontFamily,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = block.city,
            style = MaterialTheme.typography.labelSmall,
            fontFamily = bodyFontFamily,
            fontWeight = FontWeight.Bold,
            color = titleColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        if (block.slots.isEmpty()) {
            Text(
                text = "En attente",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = bodyFontFamily,
                color = palette.textMuted
            )
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                for (slot in block.slots.take(2)) {
                    StyledSurfaceCard(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        solidColor = palette.deepSubCardBg,
                        gradient = palette.deepSubCardGradient
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp, horizontal = 3.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = slot.hour,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = bodyFontFamily,
                                color = palette.textSecondary,
                                maxLines = 1,
                                softWrap = false
                            )
                            Text(
                                text = slot.condition.ifBlank { "🌤️" },
                                fontSize = 18.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                            Text(
                                text = slot.tempC,
                                style = MaterialTheme.typography.labelLarge,
                                fontFamily = bodyFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = palette.accentBlue,
                                maxLines = 1,
                                softWrap = false
                            )
                            if (slot.rainPct.isNotBlank()) {
                                Text(
                                    text = slot.rainPct,
                                    fontSize = 10.sp,
                                    fontFamily = bodyFontFamily,
                                    color = palette.textSecondary,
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
private fun MeteoSemaineCard(
    locationLabel: String,
    days: List<WeeklyDayWeather>,
    palette: CockpitPalette,
    titleFontFamily: FontFamily,
    bodyFontFamily: FontFamily,
    modifier: Modifier = Modifier
) {
    StyledSurfaceCard(
        modifier = modifier,
        border = BorderStroke(1.dp, palette.borderColor),
        solidColor = palette.subCardBg,
        gradient = palette.subCardGradient
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "MÉTÉO SEMAINE • $locationLabel",
                    style = MaterialTheme.typography.titleSmall,
                    fontFamily = titleFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = palette.accentBlue,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "7 j",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = bodyFontFamily,
                    color = palette.textMuted,
                    maxLines = 1,
                    softWrap = false
                )
            }

            if (days.isEmpty()) {
                Text(
                    text = "Chargement des prévisions sur 7 jours...",
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = bodyFontFamily,
                    color = palette.textMuted
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    for (day in days.take(7)) {
                        StyledSurfaceCard(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            solidColor = palette.deepSubCardBg,
                            gradient = palette.deepSubCardGradient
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
                                    fontFamily = bodyFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                if (day.dateShort.isNotBlank()) {
                                    Text(
                                        text = day.dateShort,
                                        fontSize = 10.sp,
                                        fontFamily = bodyFontFamily,
                                        color = palette.textMuted,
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
                                    fontFamily = bodyFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.accentBlue,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                if (day.rainPct.isNotBlank()) {
                                    Text(
                                        text = day.rainPct,
                                        fontSize = 10.sp,
                                        fontFamily = bodyFontFamily,
                                        color = palette.textSecondary,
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
}

@Composable
private fun HealthHorizontalStrip(
    health: HealthSnapshot,
    activities: List<ActivityItem>,
    palette: CockpitPalette,
    titleFontFamily: FontFamily,
    bodyFontFamily: FontFamily,
    modifier: Modifier = Modifier
) {
    val sleepMetrics = buildList {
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
        val spo2Value = health.spo2Pct.trim()
        if (spo2Value.isNotBlank()) {
            val formattedSpo2 = if (spo2Value.endsWith("%")) spo2Value else "$spo2Value %"
            add(HealthMetricEntry("SpO2", formattedSpo2, health.spo2Date))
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
        val (targetDiffText, targetDateLabel) = computeCalorieTargetAndDiff(health, activities)
        add(
            HealthMetricEntry(
                label = "Besoin",
                value = targetDiffText,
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
        addAll(formatMealsBreakdownEntries(health.nutritionMealsSummary))
    }

    val sleepGroup = HealthBlockGroup("sleep", "SOMMEIL", palette.accentPurple, Icons.Rounded.Refresh, sleepMetrics)
    val cardioGroup = HealthBlockGroup("cardio", "CARDIO", palette.accentRed, Icons.Rounded.Favorite, cardioMetrics)
    val activityGroup = HealthBlockGroup("activities", "ACTIVITÉS", palette.accentAmber, Icons.Rounded.PlayArrow, dailyActivityMetrics)
    val perfGroup = HealthBlockGroup("performance", "PERFORMANCE", palette.accentBlue, Icons.Rounded.Star, performanceMetrics)
    val nutritionGroup = HealthBlockGroup("nutrition", "COMPOSITION ET NUTRITION", palette.accentGreen, Icons.Rounded.CheckCircle, bodyAndNutritionMetrics)

    val leftGroups = listOf(sleepGroup, cardioGroup, activityGroup, perfGroup).filter { it.items.isNotEmpty() }
    val hasRightNutrition = nutritionGroup.items.isNotEmpty()
    val hasAnyHealthBlock = leftGroups.isNotEmpty() || hasRightNutrition

    StyledSurfaceCard(
        modifier = modifier,
        border = BorderStroke(1.5.dp, palette.borderColor),
        solidColor = palette.cardBg,
        gradient = palette.cardGradient
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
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
                        tint = palette.accentBlue,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Santé & Biométrie",
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = titleFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.accentBlue,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = health.date.ifBlank { "Dernier relevé" },
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = bodyFontFamily,
                    color = palette.textMuted,
                    maxLines = 1,
                    softWrap = false
                )
                Spacer(Modifier.width(8.dp))
                HeaderAppAvatar(
                    palette = palette,
                    modifier = Modifier.size(34.dp)
                )
            }

            HorizontalDivider(color = palette.dividerColor)

            if (!hasAnyHealthBlock) {
                Text(
                    text = "Aucune donnée santé",
                    style = MaterialTheme.typography.bodyMedium,
                    fontFamily = bodyFontFamily,
                    color = palette.textMuted
                )
            } else {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val stackMain = maxWidth < 680.dp

                    if (stackMain) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            leftGroups.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Max),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    for (g in pair) {
                                        HealthGroupCard(
                                            group = g,
                                            palette = palette,
                                            titleFontFamily = titleFontFamily,
                                            bodyFontFamily = bodyFontFamily,
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                        )
                                    }
                                    if (pair.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                            if (hasRightNutrition) {
                                HealthGroupCard(
                                    group = nutritionGroup,
                                    palette = palette,
                                    titleFontFamily = titleFontFamily,
                                    bodyFontFamily = bodyFontFamily,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1.45f)
                                    .fillMaxHeight(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val topRow = listOfNotNull(
                                    sleepGroup.takeIf { it.items.isNotEmpty() },
                                    cardioGroup.takeIf { it.items.isNotEmpty() }
                                )
                                val bottomRow = listOfNotNull(
                                    activityGroup.takeIf { it.items.isNotEmpty() },
                                    perfGroup.takeIf { it.items.isNotEmpty() }
                                )

                                if (topRow.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        for (g in topRow) {
                                            HealthGroupCard(
                                                group = g,
                                                palette = palette,
                                                titleFontFamily = titleFontFamily,
                                                bodyFontFamily = bodyFontFamily,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxHeight()
                                            )
                                        }
                                        if (topRow.size == 1) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }

                                if (bottomRow.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        for (g in bottomRow) {
                                            HealthGroupCard(
                                                group = g,
                                                palette = palette,
                                                titleFontFamily = titleFontFamily,
                                                bodyFontFamily = bodyFontFamily,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxHeight()
                                            )
                                        }
                                        if (bottomRow.size == 1) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }

                            if (hasRightNutrition) {
                                HealthGroupCard(
                                    group = nutritionGroup,
                                    palette = palette,
                                    titleFontFamily = titleFontFamily,
                                    bodyFontFamily = bodyFontFamily,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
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
private fun HealthGroupCard(
    group: HealthBlockGroup,
    palette: CockpitPalette,
    titleFontFamily: FontFamily,
    bodyFontFamily: FontFamily,
    modifier: Modifier = Modifier
) {
    StyledSurfaceCard(
        modifier = modifier,
        border = BorderStroke(1.dp, palette.borderColor),
        solidColor = palette.subCardBg,
        gradient = palette.subCardGradient
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = group.icon,
                    contentDescription = null,
                    tint = group.accentColor,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = group.title,
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = titleFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = group.accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            group.items.forEachIndexed { index, entry ->
                if (index > 0) {
                    HorizontalDivider(color = palette.dividerColor)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val leftText = if (entry.isMealRow) {
                        entry.label
                    } else if (entry.dateLabel.isNotBlank()) {
                        "${entry.label} • ${entry.dateLabel}"
                    } else {
                        entry.label
                    }
                    Text(
                        text = leftText,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = bodyFontFamily,
                        color = palette.textMuted,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = entry.value,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = bodyFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun ActivitiesStackColumn(
    disciplines: List<DisciplineSummary>,
    tracesByDiscipline: Map<String, DisciplineTraceData>,
    palette: CockpitPalette,
    titleFontFamily: FontFamily,
    bodyFontFamily: FontFamily,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        for (disc in disciplines) {
            val traceGroup = disciplineGroupKey(disc.key, disc.title)
            val trace = traceGroup?.let { tracesByDiscipline[it] }
            val routeColor = when (traceGroup) {
                "course" -> palette.accentBlue
                "velo" -> palette.accentGreen
                "randonnee" -> palette.accentAmber
                else -> palette.accentBlue
            }

            SketchDisciplineCard(
                discipline = disc,
                trace = trace,
                routeColor = routeColor,
                palette = palette,
                titleFontFamily = titleFontFamily,
                bodyFontFamily = bodyFontFamily,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

private fun isStrengthDiscipline(key: String, title: String): Boolean {
    val norm = "${key.lowercase(Locale.FRANCE)} ${title.lowercase(Locale.FRANCE)}"
    return norm.contains("strength") || norm.contains("muscu") || norm.contains("renfo")
}

private fun inferMusclesFromTitle(
    title: String,
    primaryFromData: String,
    secondaryFromData: String
): Pair<String, String> {
    if (primaryFromData.isNotBlank() || secondaryFromData.isNotBlank()) {
        return primaryFromData to secondaryFromData
    }
    val norm = Normalizer.normalize(title.lowercase(Locale.FRANCE), Normalizer.Form.NFD)
        .replace("\\p{Mn}+".toRegex(), "")

    return when {
        norm.contains("abdo") || norm.contains("gainage") || norm.contains("core") ->
            "Abdominaux, Obliques" to "Fléchisseurs de hanche, Lombaires"
        norm.contains("pec") || norm.contains("pector") || norm.contains("developpe") ->
            "Pectoraux" to "Triceps, Deltoïdes"
        norm.contains("dos") || norm.contains("dorsal") || norm.contains("tirage") || norm.contains("row") ->
            "Dorsaux, Trapèzes" to "Biceps, Lombaires"
        norm.contains("epaule") || norm.contains("delto") ->
            "Deltoïdes" to "Trapèzes, Triceps"
        norm.contains("jambe") || norm.contains("cuisse") || norm.contains("quadri") || norm.contains("squat") || norm.contains("fente") ->
            "Quadriceps, Fessiers" to "Ischio-jambiers, Mollets"
        norm.contains("bras") || norm.contains("bicep") || norm.contains("tricep") ->
            "Biceps, Triceps" to "Avant-bras"
        else -> "" to ""
    }
}

@Composable
private fun SketchDisciplineCard(
    discipline: DisciplineSummary,
    trace: DisciplineTraceData?,
    routeColor: Color,
    palette: CockpitPalette,
    titleFontFamily: FontFamily,
    bodyFontFamily: FontFamily,
    modifier: Modifier = Modifier
) {
    val latest = discipline.latestActivity
    val isStrength = isStrengthDiscipline(discipline.key, discipline.title)
    val (effectivePrimary, effectiveSecondary) = remember(
        latest?.title,
        latest?.primaryMuscles,
        latest?.secondaryMuscles
    ) {
        if (latest != null) {
            inferMusclesFromTitle(
                title = latest.title,
                primaryFromData = latest.primaryMuscles,
                secondaryFromData = latest.secondaryMuscles
            )
        } else {
            "" to ""
        }
    }
    val hasTrace = trace != null && trace.points.size >= 2
    val hasMuscles = isStrength && latest != null &&
        (effectivePrimary.isNotBlank() || effectiveSecondary.isNotBlank())
    val hasCenterVisual = hasTrace || hasMuscles

    StyledSurfaceCard(
        modifier = modifier,
        border = BorderStroke(1.5.dp, palette.borderColor),
        solidColor = palette.cardBg,
        gradient = palette.cardGradient
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StyledSurfaceCard(
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, palette.borderColor),
                solidColor = palette.subCardBg,
                gradient = palette.subCardGradient
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = discipline.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = titleFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (discipline.badgeValue.isNotBlank()) {
                            Text(
                                text = discipline.badgeValue,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = bodyFontFamily,
                                color = palette.accentBlue,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    DisciplineCircleBadge(
                        key = discipline.key,
                        title = discipline.title,
                        palette = palette
                    )
                }
            }

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val useThreeColumnsLandscape = maxWidth >= 680.dp && hasCenterVisual
                val useTwoColumns = maxWidth >= 460.dp

                if (useThreeColumnsLandscape) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        DerniereActiviteSubBox(
                            latest = latest,
                            trace = null,
                            showMuscleCard = false,
                            routeColor = routeColor,
                            palette = palette,
                            titleFontFamily = titleFontFamily,
                            bodyFontFamily = bodyFontFamily,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                        if (hasMuscles && latest != null) {
                            MuscleMapCard(
                                primaryMuscles = effectivePrimary,
                                secondaryMuscles = effectiveSecondary,
                                palette = palette,
                                titleFontFamily = titleFontFamily,
                                bodyFontFamily = bodyFontFamily,
                                mapHeight = 265.dp,
                                modifier = Modifier
                                    .weight(1.15f)
                                    .fillMaxHeight()
                            )
                        } else if (trace != null) {
                            TraceMapCard(
                                trace = trace,
                                routeColor = routeColor,
                                palette = palette,
                                bodyFontFamily = bodyFontFamily,
                                mapHeight = 225.dp,
                                modifier = Modifier
                                    .weight(1.1f)
                                    .fillMaxHeight()
                            )
                        }
                        SuiviParPeriodeSubBox(
                            discipline = discipline,
                            palette = palette,
                            titleFontFamily = titleFontFamily,
                            bodyFontFamily = bodyFontFamily,
                            modifier = Modifier
                                .weight(0.95f)
                                .fillMaxHeight()
                        )
                    }
                } else if (useTwoColumns) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        DerniereActiviteSubBox(
                            latest = latest,
                            trace = trace,
                            routeColor = routeColor,
                            palette = palette,
                            titleFontFamily = titleFontFamily,
                            bodyFontFamily = bodyFontFamily,
                            modifier = Modifier
                                .weight(1.12f)
                                .fillMaxHeight()
                        )
                        SuiviParPeriodeSubBox(
                            discipline = discipline,
                            palette = palette,
                            titleFontFamily = titleFontFamily,
                            bodyFontFamily = bodyFontFamily,
                            modifier = Modifier
                                .weight(0.95f)
                                .fillMaxHeight()
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DerniereActiviteSubBox(
                            latest = latest,
                            trace = trace,
                            routeColor = routeColor,
                            palette = palette,
                            titleFontFamily = titleFontFamily,
                            bodyFontFamily = bodyFontFamily,
                            modifier = Modifier.fillMaxWidth()
                        )
                        SuiviParPeriodeSubBox(
                            discipline = discipline,
                            palette = palette,
                            titleFontFamily = titleFontFamily,
                            bodyFontFamily = bodyFontFamily,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DerniereActiviteSubBox(
    latest: ActivityItem?,
    trace: DisciplineTraceData?,
    routeColor: Color,
    palette: CockpitPalette,
    titleFontFamily: FontFamily,
    bodyFontFamily: FontFamily,
    modifier: Modifier = Modifier,
    showMuscleCard: Boolean = true
) {
    StyledSurfaceCard(
        modifier = modifier,
        border = BorderStroke(1.dp, palette.borderColor),
        solidColor = palette.subCardBg,
        gradient = palette.subCardGradient
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "Dernière Activité",
                style = MaterialTheme.typography.labelLarge,
                fontFamily = titleFontFamily,
                fontWeight = FontWeight.Bold,
                color = palette.accentBlue,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (latest != null) {
                if (latest.date.isNotBlank()) {
                    Text(
                        text = latest.date,
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = bodyFontFamily,
                        color = palette.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = latest.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontFamily = bodyFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary,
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
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = bodyFontFamily,
                        color = palette.textSecondary
                    )
                }

                val (effectivePrimary, effectiveSecondary) = inferMusclesFromTitle(
                    title = latest.title,
                    primaryFromData = latest.primaryMuscles,
                    secondaryFromData = latest.secondaryMuscles
                )

                if (effectivePrimary.isNotBlank() || effectiveSecondary.isNotBlank()) {
                    HorizontalDivider(
                        color = palette.dividerColor,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                    if (effectivePrimary.isNotBlank()) {
                        Text(
                            text = "Principaux : $effectivePrimary",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = bodyFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.accentAmber
                        )
                    }
                    if (effectiveSecondary.isNotBlank()) {
                        Text(
                            text = "Secondaires : $effectiveSecondary",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = bodyFontFamily,
                            color = palette.textSecondary
                        )
                    }
                    if (showMuscleCard) {
                        Spacer(Modifier.height(6.dp))
                        MuscleMapCard(
                            primaryMuscles = effectivePrimary,
                            secondaryMuscles = effectiveSecondary,
                            palette = palette,
                            titleFontFamily = titleFontFamily,
                            bodyFontFamily = bodyFontFamily,
                            mapHeight = 265.dp
                        )
                    }
                }
            } else {
                Text(
                    text = "Aucune activité récente",
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = bodyFontFamily,
                    color = palette.textMuted
                )
            }

            if (trace != null && trace.points.size >= 2) {
                Spacer(Modifier.height(4.dp))
                TraceMapCard(
                    trace = trace,
                    routeColor = routeColor,
                    palette = palette,
                    bodyFontFamily = bodyFontFamily,
                    mapHeight = 200.dp
                )
            }
        }
    }
}

@Composable
private fun SuiviParPeriodeSubBox(
    discipline: DisciplineSummary,
    palette: CockpitPalette,
    titleFontFamily: FontFamily,
    bodyFontFamily: FontFamily,
    modifier: Modifier = Modifier
) {
    val rows = listOf(
        discipline.monthTotal,
        discipline.weekTotal,
        discipline.yearTotal,
        discipline.allTimeTotal
    ).filter { it.label.isNotBlank() || it.primaryValue.isNotBlank() }

    StyledSurfaceCard(
        modifier = modifier,
        border = BorderStroke(1.dp, palette.borderColor),
        solidColor = palette.subCardBg,
        gradient = palette.subCardGradient
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "Suivi par période",
                style = MaterialTheme.typography.labelLarge,
                fontFamily = titleFontFamily,
                fontWeight = FontWeight.Bold,
                color = palette.accentBlue,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            rows.forEachIndexed { idx, total ->
                if (idx > 0) {
                    HorizontalDivider(color = palette.dividerColor)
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
                            fontFamily = bodyFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = palette.textSecondary,
                            maxLines = 2
                        )
                        if (total.subLabel.isNotBlank()) {
                            Text(
                                text = total.subLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = bodyFontFamily,
                                color = palette.textMuted,
                                maxLines = 2
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (total.secondaryValue.isNotBlank()) {
                            Text(
                                text = total.secondaryValue,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = bodyFontFamily,
                                color = palette.accentBlue,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Text(
                            text = total.primaryValue,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = bodyFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.textPrimary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

@DrawableRes
private fun resolveMuscleMapRes(
    context: Context,
    primaryMuscles: String,
    secondaryMuscles: String = ""
): Int {
    val norm = Normalizer.normalize(
        "$primaryMuscles $secondaryMuscles".lowercase(Locale.FRANCE),
        Normalizer.Form.NFD
    ).replace("\\p{Mn}+".toRegex(), "")

    val targetName = when {
        norm.contains("abdo") || norm.contains("gainage") || norm.contains("core") || norm.contains("oblique") ->
            "carte_musculaire_abdos"
        norm.contains("pec") || norm.contains("poitrine") || norm.contains("developpe") ->
            "carte_musculaire_pecs"
        norm.contains("dos") || norm.contains("dorsal") || norm.contains("trapez") || norm.contains("tirage") || norm.contains("lombair") ->
            "carte_musculaire_dos"
        norm.contains("bicep") || norm.contains("tricep") || norm.contains("bras") || norm.contains("epaule") || norm.contains("delto") ->
            "carte_musculaire_bras"
        norm.contains("jambe") || norm.contains("cuisse") || norm.contains("quadri") || norm.contains("fessier") || norm.contains("squat") || norm.contains("ischio") || norm.contains("mollet") ->
            "carte_musculaire_jambes"
        norm.isNotBlank() ->
            "carte_musculaire_neutre"
        else ->
            "carte_musculaire_neutre"
    }

    val candidates = listOf(
        targetName,
        "carte_musculaire_neutre",
        "carte_musculaire_base",
        "carte_musculaire",
        "illu_carte_musculaire",
        "muscle_map"
    )
    for (name in candidates) {
        val id = context.resources.getIdentifier(name, "drawable", context.packageName)
        if (id != 0) return id
    }
    return 0
}

@Composable
private fun MuscleMapCard(
    primaryMuscles: String,
    secondaryMuscles: String,
    palette: CockpitPalette,
    titleFontFamily: FontFamily,
    bodyFontFamily: FontFamily,
    mapHeight: Dp = 265.dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val muscleMapResId = remember(primaryMuscles, secondaryMuscles) {
        resolveMuscleMapRes(context, primaryMuscles, secondaryMuscles)
    }

    StyledSurfaceCard(
        modifier = modifier.fillMaxWidth(),
        border = BorderStroke(1.dp, palette.borderColor),
        solidColor = palette.deepSubCardBg,
        gradient = palette.deepSubCardGradient
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Carte musculaire",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = titleFontFamily,
                fontWeight = FontWeight.SemiBold,
                color = palette.textSecondary,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )

            if (muscleMapResId != 0) {
                Image(
                    painter = painterResource(id = muscleMapResId),
                    contentDescription = "Carte musculaire : $primaryMuscles",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(mapHeight)
                        .clip(RoundedCornerShape(10.dp))
                )
            } else {
                CarteMusculaireCanvas(
                    musclesPrincipaux = primaryMuscles,
                    musclesSecondaires = secondaryMuscles,
                    isDark = palette.isDark,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(mapHeight)
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .background(Color(0xFFE32528), CircleShape)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "Muscles principaux",
                            fontSize = 10.sp,
                            fontFamily = bodyFontFamily,
                            color = palette.textPrimary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .background(Color(0xFFF7C308), CircleShape)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "Muscles secondaires",
                            fontSize = 10.sp,
                            fontFamily = bodyFontFamily,
                            color = palette.textPrimary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .background(Color(0xFF3B3B3E), CircleShape)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "Muscles non ciblés",
                        fontSize = 10.sp,
                        fontFamily = bodyFontFamily,
                        color = palette.textMuted,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

private typealias Pts = List<Pair<Float, Float>>

private fun smoothClosedPath(pts: List<Offset>): Path {
    val n = pts.size
    val path = Path()
    if (n < 3) return path
    fun mid(a: Offset, b: Offset) = Offset((a.x + b.x) / 2f, (a.y + b.y) / 2f)
    val start = mid(pts[n - 1], pts[0])
    path.moveTo(start.x, start.y)
    for (i in 0 until n) {
        val p = pts[i]
        val m = mid(p, pts[(i + 1) % n])
        path.quadraticBezierTo(p.x, p.y, m.x, m.y)
    }
    path.close()
    return path
}

private val muscularBodyRight: Pts = listOf(
    0f to 0.004f,
    0.032f to 0.012f, 0.048f to 0.044f, 0.042f to 0.088f, 0.030f to 0.110f, 0.025f to 0.126f,
    0.028f to 0.148f,
    0.086f to 0.168f, 0.142f to 0.182f, 0.168f to 0.204f, 0.174f to 0.252f,
    0.180f to 0.305f, 0.204f to 0.382f, 0.232f to 0.452f, 0.258f to 0.502f,
    0.276f to 0.518f, 0.282f to 0.548f, 0.264f to 0.558f, 0.252f to 0.542f, 0.244f to 0.526f,
    0.218f to 0.490f, 0.192f to 0.430f, 0.164f to 0.370f, 0.142f to 0.310f, 0.122f to 0.274f,
    0.110f to 0.320f, 0.104f to 0.372f, 0.112f to 0.432f, 0.120f to 0.484f,
    0.124f to 0.544f, 0.120f to 0.624f, 0.114f to 0.704f, 0.106f to 0.774f, 0.112f to 0.834f,
    0.100f to 0.902f, 0.092f to 0.950f, 0.108f to 0.985f, 0.102f to 1.000f, 0.064f to 1.000f,
    0.062f to 0.970f, 0.054f to 0.930f, 0.048f to 0.850f, 0.044f to 0.780f, 0.038f to 0.700f,
    0.032f to 0.620f, 0.024f to 0.530f, 0.010f to 0.500f,
    0f to 0.495f
)

private fun muscularBodyPoints(cx: Float, topY: Float, u: Float): List<Offset> {
    val right = muscularBodyRight.map { Offset(cx + it.first * u, topY + it.second * u) }
    val left = muscularBodyRight.drop(1).dropLast(1).reversed()
        .map { Offset(cx - it.first * u, topY + it.second * u) }
    return right + left
}

private val muscFrontDelt: Pts = listOf(
    0.078f to 0.174f, 0.134f to 0.182f, 0.166f to 0.204f, 0.172f to 0.248f,
    0.158f to 0.268f, 0.136f to 0.234f, 0.102f to 0.204f
)
private val muscFrontPec: Pts = listOf(
    0.004f to 0.202f, 0.058f to 0.196f, 0.114f to 0.212f, 0.134f to 0.238f,
    0.118f to 0.276f, 0.070f to 0.292f, 0.004f to 0.282f
)
private val muscFrontUpperArm: Pts = listOf(
    0.136f to 0.272f, 0.164f to 0.262f, 0.178f to 0.312f, 0.194f to 0.378f,
    0.168f to 0.382f, 0.148f to 0.322f
)
private val muscFrontForearm: Pts = listOf(
    0.168f to 0.390f, 0.194f to 0.390f, 0.224f to 0.452f, 0.246f to 0.502f,
    0.226f to 0.502f, 0.202f to 0.460f, 0.176f to 0.416f
)
private val muscFrontOblique: Pts = listOf(
    0.052f to 0.298f, 0.100f to 0.294f, 0.112f to 0.362f, 0.110f to 0.432f,
    0.072f to 0.460f, 0.052f to 0.400f
)
private val muscFrontGroin: Pts = listOf(
    0.054f to 0.466f, 0.114f to 0.466f, 0.118f to 0.504f, 0.088f to 0.540f,
    0.044f to 0.544f, 0.008f to 0.506f, 0.032f to 0.486f
)
private val muscFrontQuad: Pts = listOf(
    0.068f to 0.548f, 0.104f to 0.562f, 0.114f to 0.624f, 0.104f to 0.684f,
    0.078f to 0.704f, 0.052f to 0.672f, 0.044f to 0.602f
)
private val muscFrontShin: Pts = listOf(
    0.068f to 0.762f, 0.098f to 0.776f, 0.100f to 0.842f, 0.086f to 0.902f,
    0.066f to 0.902f, 0.058f to 0.842f
)

private val muscBackLat: Pts = listOf(
    0.046f to 0.268f, 0.090f to 0.220f, 0.128f to 0.262f, 0.116f to 0.332f,
    0.070f to 0.362f, 0.046f to 0.340f
)
private val muscBackTrap: Pts = listOf(
    0.004f to 0.146f, 0.034f to 0.156f, 0.096f to 0.176f, 0.152f to 0.194f,
    0.172f to 0.222f, 0.140f to 0.214f, 0.116f to 0.252f, 0.082f to 0.214f,
    0.046f to 0.276f, 0.004f to 0.322f
)
private val muscBackRearDelt: Pts = listOf(
    0.124f to 0.188f, 0.166f to 0.204f, 0.174f to 0.250f, 0.160f to 0.270f,
    0.138f to 0.240f
)
private val muscBackLowerBack: Pts = listOf(
    0.004f to 0.330f, 0.048f to 0.350f, 0.072f to 0.402f, 0.072f to 0.472f,
    0.004f to 0.482f
)
private val muscBackGlute: Pts = listOf(
    0.004f to 0.492f, 0.072f to 0.480f, 0.110f to 0.512f, 0.106f to 0.554f,
    0.058f to 0.574f, 0.004f to 0.548f
)
private val muscBackHamstring: Pts = listOf(
    0.056f to 0.588f, 0.108f to 0.582f, 0.114f to 0.642f, 0.102f to 0.702f,
    0.070f to 0.702f, 0.048f to 0.642f
)
private val muscBackCalf: Pts = listOf(
    0.064f to 0.746f, 0.104f to 0.756f, 0.108f to 0.822f, 0.090f to 0.882f,
    0.066f to 0.882f, 0.054f to 0.812f
)

@Composable
fun CarteMusculaireCanvas(
    musclesPrincipaux: String,
    musclesSecondaires: String,
    isDark: Boolean = true,
    modifier: Modifier = Modifier
) {
    val principauxNorm = remember(musclesPrincipaux) {
        Normalizer.normalize(musclesPrincipaux.lowercase(Locale.FRANCE), Normalizer.Form.NFD)
            .replace("\\p{Mn}+".toRegex(), "")
    }
    val secondairesNorm = remember(musclesSecondaires) {
        Normalizer.normalize(musclesSecondaires.lowercase(Locale.FRANCE), Normalizer.Form.NFD)
            .replace("\\p{Mn}+".toRegex(), "")
    }

    val cPrimary = Color(0xFFE32528)
    val cSecondary = Color(0xFFF7C308)
    val cUntargeted = if (isDark) Color(0xFF3B3B3E) else Color(0xFF94A3B8)
    val cBodyFill = if (isDark) Color(0xFF121214) else Color(0xFFF1F5F9)
    val cBodyOutline = if (isDark) Color(0xFF9A9CA2) else Color(0xFF334155)
    val cSeam = if (isDark) Color(0xFF0A0A0B) else Color(0xFFCBD5E1)

    fun muscleColor(vararg keywords: String): Color {
        val isMain = keywords.any { principauxNorm.contains(it) }
        val isSec = keywords.any { secondairesNorm.contains(it) }
        return when {
            isMain -> cPrimary
            isSec -> cSecondary
            else -> cUntargeted
        }
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas

        val u = min(h * 0.97f, w * 0.68f)
        val topY = (h - u) * 0.5f
        val frontCx = w * 0.255f
        val backCx = w * 0.745f
        val seamW = max(1.2f, u * 0.006f)
        val outlineW = max(1.2f, u * 0.0045f)

        fun DrawScope.part(cx: Float, color: Color, pts: Pts) {
            listOf(-1f, 1f).forEach { dir ->
                val path = smoothClosedPath(pts.map { Offset(cx + dir * it.first * u, topY + it.second * u) })
                drawPath(path, color)
                drawPath(path, cSeam, style = Stroke(width = seamW, join = StrokeJoin.Round))
            }
        }

        val frontBody = smoothClosedPath(muscularBodyPoints(frontCx, topY, u))
        val backBody = smoothClosedPath(muscularBodyPoints(backCx, topY, u))
        drawPath(frontBody, cBodyFill)
        drawPath(backBody, cBodyFill)

        val colShoulder = muscleColor("epaule", "delto")
        val colPec = muscleColor("pector", "pec")
        val colArm = muscleColor("bicep", "bras")
        val colForearm = muscleColor("avant-bras", "bras")
        val colAbs = muscleColor("abdo", "gainage", "core", "ceinture")
        val colOblique = muscleColor("oblique", "abdo", "gainage", "core")
        val colGroin = muscleColor("flechisseur", "hanche", "psoas", "adduct")
        val colQuad = muscleColor("quadri", "cuisse", "jambe")
        val colShin = muscleColor("tibia", "mollet", "jambe")

        part(frontCx, colArm, muscFrontUpperArm)
        part(frontCx, colForearm, muscFrontForearm)
        part(frontCx, colPec, muscFrontPec)
        part(frontCx, colShoulder, muscFrontDelt)
        part(frontCx, colOblique, muscFrontOblique)
        part(frontCx, colGroin, muscFrontGroin)
        part(frontCx, colQuad, muscFrontQuad)
        part(frontCx, colShin, muscFrontShin)

        val rowH = 0.036f
        val rowGap = 0.007f
        for (row in 0 until 4) {
            val y1 = 0.290f + row * (rowH + rowGap)
            val y2 = y1 + rowH
            listOf(-1f, 1f).forEach { dir ->
                val xa = frontCx + dir * 0.005f * u
                val xb = frontCx + dir * 0.048f * u
                val rect = RoundRect(
                    left = min(xa, xb),
                    top = topY + y1 * u,
                    right = max(xa, xb),
                    bottom = topY + y2 * u,
                    cornerRadius = CornerRadius(u * 0.008f, u * 0.008f)
                )
                val p = Path().apply { addRoundRect(rect) }
                drawPath(p, colAbs)
                drawPath(p, cSeam, style = Stroke(width = seamW, join = StrokeJoin.Round))
            }
        }

        val colTrap = muscleColor("trapez", "dos", "epaule", "delto")
        val colLat = muscleColor("dorsal", "dos")
        val colLower = muscleColor("lombair", "dos", "gainage", "core")
        val colGlute = muscleColor("fessier", "glute", "hanche")
        val colHam = muscleColor("ischio", "cuisse", "jambe")
        val colCalf = muscleColor("mollet", "jambe")
        val colTriceps = muscleColor("tricep", "bras")
        val colForearmBack = muscleColor("avant-bras", "bras")

        part(backCx, colTriceps, muscFrontUpperArm)
        part(backCx, colForearmBack, muscFrontForearm)
        part(backCx, colLat, muscBackLat)
        part(backCx, colTrap, muscBackRearDelt)
        part(backCx, colTrap, muscBackTrap)
        part(backCx, colLower, muscBackLowerBack)
        part(backCx, colGlute, muscBackGlute)
        part(backCx, colHam, muscBackHamstring)
        part(backCx, colCalf, muscBackCalf)

        drawPath(frontBody, cBodyOutline, style = Stroke(width = outlineW, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(backBody, cBodyOutline, style = Stroke(width = outlineW, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}
