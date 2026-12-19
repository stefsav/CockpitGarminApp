package com.cockpit.garmin

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.location.Location
import android.location.LocationManager
import android.media.AudioAttributes
import android.media.SoundPool
import android.net.Uri
import android.view.SoundEffectConstants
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
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalView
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
import androidx.core.content.res.ResourcesCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.text.Normalizer
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

private const val GARMIN_BASE_CALORIES_KCAL = 2196
private const val GARMIN_TRACES_RAW_URL =
    "https://raw.githubusercontent.com/stefsav/CockpitGarminApp/main/data/garmin_traces.json"
private val ATHLETE_BIRTH_DATE: LocalDate = LocalDate.of(1964, 10, 3)
private const val ATHLETE_GENDER_CODE = "H"

@Composable
private fun rememberCustomClickSound(
    rawResName: String = "clic_cockpit"
): () -> Unit {
    val context = LocalContext.current
    val view = LocalView.current

    val soundState = remember(context, rawResName) {
        val resId = context.resources.getIdentifier(rawResName, "raw", context.packageName)
        if (resId == 0) {
            null
        } else {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val pool = SoundPool.Builder()
                .setMaxStreams(4)
                .setAudioAttributes(attrs)
                .build()
            var loaded = false
            var pendingPlay = false
            var soundId = 0

            pool.setOnLoadCompleteListener { loadedPool, sampleId, status ->
                if (status == 0 && sampleId == soundId) {
                    loaded = true
                    if (pendingPlay) {
                        pendingPlay = false
                        loadedPool.play(soundId, 1f, 1f, 1, 0, 1f)
                    }
                }
            }
            soundId = pool.load(context, resId, 1)
            Triple(pool, soundId) {
                if (loaded && soundId != 0) {
                    pendingPlay = false
                    pool.play(soundId, 1f, 1f, 1, 0, 1f)
                } else if (soundId != 0) {
                    pendingPlay = true
                }
            }
        }
    }

    DisposableEffect(soundState) {
        onDispose {
            soundState?.first?.release()
        }
    }

    return remember(soundState, view) {
        {
            if (soundState != null) {
                soundState.third()
            } else {
                view.playSoundEffect(SoundEffectConstants.CLICK)
            }
        }
    }
}

private data class FastingStageInfo(
    val startHours: Double,
    val endHours: Double,
    val title: String,
    val subtitle: String,
    val detail: String,
    val accentColor: Color,
    val panelTint: Color
)

private data class FastingSessionRecord(
    val startEpochMs: Long,
    val endEpochMs: Long
)

private data class FastingPersistedState(
    val isRunning: Boolean,
    val startEpochMs: Long?,
    val lastEndEpochMs: Long?,
    val targetHours: Int,
    val history: List<FastingSessionRecord>
)

private val FASTING_STAGES: List<FastingStageInfo> = listOf(
    FastingStageInfo(
        startHours = 0.0,
        endHours = 12.0,
        title = "0–12H • DIGESTION",
        subtitle = "Absorption des nutriments & baisse progressive de l'insuline",
        detail = "L'organisme termine la digestion du dernier repas et utilise le glucose circulant.",
        accentColor = Color(0xFF1D4ED8),
        panelTint = Color(0xFFE8F1FE)
    ),
    FastingStageInfo(
        startHours = 12.0,
        endHours = 16.0,
        title = "12–16H • GLYCOGÉNOLYSE",
        subtitle = "Épuisement progressif du glycogène & début de cétose",
        detail = "Les réserves hépatiques diminuent et les premiers corps cétoniques apparaissent.",
        accentColor = Color(0xFF047857),
        panelTint = Color(0xFFE5F7EE)
    ),
    FastingStageInfo(
        startHours = 16.0,
        endHours = 24.0,
        title = "16–24H • AUTOPHAGIE AMORCÉE",
        subtitle = "Nettoyage digestif & recyclage cellulaire",
        detail = "Le complexe moteur migrant achève le nettoyage et l'autophagie s'amorce.",
        accentColor = Color(0xFFB45309),
        panelTint = Color(0xFFFEF3DC)
    ),
    FastingStageInfo(
        startHours = 24.0,
        endHours = 48.0,
        title = "24–48H • CÉTOSE SIGNIFICATIVE",
        subtitle = "Production soutenue de corps cétoniques",
        detail = "Les réserves de glycogène sont basses ; la faim baisse souvent sur ce palier.",
        accentColor = Color(0xFF6D28D9),
        panelTint = Color(0xFFF1E9FE)
    ),
    FastingStageInfo(
        startHours = 48.0,
        endHours = 72.0,
        title = "48–72H • CÉTOSE PROLONGÉE",
        subtitle = "Recyclage cellulaire soutenu & vigilance électrolytes",
        detail = "Privilégier l'eau, le sodium/magnésium et un repos actif très léger.",
        accentColor = Color(0xFFB91C1C),
        panelTint = Color(0xFFFEE2E2)
    ),
    FastingStageInfo(
        startHours = 72.0,
        endHours = 999.0,
        title = "72H+ • ADAPTATION MÉTABOLIQUE",
        subtitle = "Niveau maximal d'adaptation au jeûne long",
        detail = "Économie d'énergie marquée ; reprise alimentaire progressive recommandée.",
        accentColor = Color(0xFF0F766E),
        panelTint = Color(0xFFCCFBF1)
    )
)

private fun formatEpochDateTimeFr(epochMs: Long?): String {
    if (epochMs == null || epochMs <= 0L) return "—"
    val dt = LocalDateTime.ofInstant(Instant.ofEpochMilli(epochMs), ZoneId.systemDefault())
    return dt.format(DateTimeFormatter.ofPattern("EEE dd/MM • HH:mm", Locale.FRANCE))
}

private fun formatEpochHourMinute(epochMs: Long?): String {
    if (epochMs == null || epochMs <= 0L) return "--:--"
    val dt = LocalDateTime.ofInstant(Instant.ofEpochMilli(epochMs), ZoneId.systemDefault())
    return dt.format(DateTimeFormatter.ofPattern("HH:mm", Locale.FRANCE))
}

private fun formatEpochShortDayDate(epochMs: Long?): String {
    if (epochMs == null || epochMs <= 0L) return ""
    val dt = LocalDateTime.ofInstant(Instant.ofEpochMilli(epochMs), ZoneId.systemDefault())
    return dt.format(DateTimeFormatter.ofPattern("EEE dd/MM", Locale.FRANCE))
}

private fun computePlannedEndEpochMs(startEpochMs: Long?, targetHours: Int): Long? {
    if (startEpochMs == null || startEpochMs <= 0L) return null
    return startEpochMs + targetHours.coerceIn(1, 96) * 3_600_000L
}

private fun formatDurationHoursMinutes(durationMs: Long): String {
    val safeMs = max(0L, durationMs)
    val totalMinutes = safeMs / 60_000L
    val hours = totalMinutes / 60L
    val minutes = totalMinutes % 60L
    return String.format(Locale.FRANCE, "%dh%02d", hours, minutes)
}

private fun formatDurationDaysHoursMinutes(durationMs: Long): String {
    val safeMs = max(0L, durationMs)
    val totalMinutes = safeMs / 60_000L
    val days = totalMinutes / (24L * 60L)
    val hours = (totalMinutes % (24L * 60L)) / 60L
    val minutes = totalMinutes % 60L
    return if (days > 0L) {
        String.format(Locale.FRANCE, "%dj %02dh%02d", days, hours, minutes)
    } else {
        String.format(Locale.FRANCE, "%dh%02d", hours, minutes)
    }
}

private fun loadFastingState(context: Context): FastingPersistedState {
    return runCatching {
        val prefs = context.getSharedPreferences("cockpit_fasting_prefs", Context.MODE_PRIVATE)
        val isRunning = prefs.getBoolean("is_running", false)
        val startRaw = prefs.getLong("start_epoch_ms", -1L).takeIf { it > 0L }
        val endRaw = prefs.getLong("last_end_epoch_ms", -1L).takeIf { it > 0L }
        val targetHours = prefs.getInt("target_hours", 16).coerceIn(12, 96)
        val histJson = prefs.getString("history_json", "[]") ?: "[]"
        val arr = JSONArray(histJson)
        val hist = buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val s = obj.optLong("start", -1L)
                val e = obj.optLong("end", -1L)
                if (s > 0L && e >= s) {
                    add(FastingSessionRecord(startEpochMs = s, endEpochMs = e))
                }
            }
        }
        FastingPersistedState(
            isRunning = isRunning,
            startEpochMs = startRaw,
            lastEndEpochMs = endRaw,
            targetHours = targetHours,
            history = hist
        )
    }.getOrDefault(
        FastingPersistedState(
            isRunning = false,
            startEpochMs = null,
            lastEndEpochMs = null,
            targetHours = 16,
            history = emptyList()
        )
    )
}

private fun saveFastingState(context: Context, state: FastingPersistedState) {
    runCatching {
        val arr = JSONArray()
        for (rec in state.history.take(15)) {
            arr.put(
                JSONObject().apply {
                    put("start", rec.startEpochMs)
                    put("end", rec.endEpochMs)
                }
            )
        }
        context.getSharedPreferences("cockpit_fasting_prefs", Context.MODE_PRIVATE)
            .edit()
            .putBoolean("is_running", state.isRunning)
            .putLong("start_epoch_ms", state.startEpochMs ?: -1L)
            .putLong("last_end_epoch_ms", state.lastEndEpochMs ?: -1L)
            .putInt("target_hours", state.targetHours)
            .putString("history_json", arr.toString())
            .apply()
    }
}

private data class WeekDayFastingCell(
    val shortLetter: String,
    val durationMs: Long
)

private fun computeAlignedWeekDayCells(
    state: FastingPersistedState,
    nowEpochMs: Long
): List<WeekDayFastingCell> {
    val zone = ZoneId.systemDefault()
    val today = Instant.ofEpochMilli(nowEpochMs).atZone(zone).toLocalDate()
    val weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val letters = listOf("L", "M", "M", "J", "V", "S", "D")
    val totalsByDay = LongArray(7) { 0L }

    for (rec in state.history) {
        val startDate = Instant.ofEpochMilli(rec.startEpochMs).atZone(zone).toLocalDate()
        val dayIdx = ChronoUnit.DAYS.between(weekStart, startDate).toInt()
        if (dayIdx in 0..6) {
            totalsByDay[dayIdx] += max(0L, rec.endEpochMs - rec.startEpochMs)
        }
    }

    if (state.isRunning && state.startEpochMs != null && state.startEpochMs > 0L) {
        val safeNow = max(nowEpochMs, state.startEpochMs)
        val alreadyLogged = state.history.any {
            it.startEpochMs == state.startEpochMs && it.endEpochMs >= safeNow - 5_000L
        }
        if (!alreadyLogged) {
            val startDate = Instant.ofEpochMilli(state.startEpochMs).atZone(zone).toLocalDate()
            val dayIdx = ChronoUnit.DAYS.between(weekStart, startDate).toInt()
            if (dayIdx in 0..6) {
                totalsByDay[dayIdx] += (safeNow - state.startEpochMs)
            }
        }
    }

    return letters.mapIndexed { idx, letter ->
        WeekDayFastingCell(shortLetter = letter, durationMs = totalsByDay[idx])
    }
}

private fun computeTodayFastingSummary(
    state: FastingPersistedState,
    nowEpochMs: Long
): String {
    val startMs = state.startEpochMs
    if (state.isRunning && startMs != null && startMs > 0L) {
        val elapsedMs = max(0L, nowEpochMs - startMs)
        return "${formatDurationDaysHoursMinutes(elapsedMs)} (en cours)"
    }
    val endMs = state.lastEndEpochMs
    if (startMs != null && startMs > 0L && endMs != null && endMs >= startMs) {
        return formatDurationDaysHoursMinutes(endMs - startMs)
    }
    val lastRec = state.history.firstOrNull()
    if (lastRec != null && lastRec.endEpochMs >= lastRec.startEpochMs) {
        return formatDurationDaysHoursMinutes(lastRec.endEpochMs - lastRec.startEpochMs)
    }
    return "0h00"
}

private fun getMedalRotationDeg(context: Context, raceId: String): Int {
    if (raceId.isBlank()) return 0
    val prefs = context.getSharedPreferences("cockpit_medal_rotations", Context.MODE_PRIVATE)
    return ((prefs.getInt("rot_$raceId", 0) % 360) + 360) % 360
}

private fun setMedalRotationDeg(context: Context, raceId: String, deg: Int) {
    if (raceId.isBlank()) return
    val normalized = ((deg % 360) + 360) % 360
    context.getSharedPreferences("cockpit_medal_rotations", Context.MODE_PRIVATE)
        .edit()
        .putInt("rot_$raceId", normalized)
        .apply()
}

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

private enum class StoryPeriod(val label: String, val badge: String) {
    JOUR("Journée", "BILAN DU JOUR"),
    SEMAINE("Semaine", "BILAN HEBDO"),
    MOIS("Mois", "BILAN MENSUEL"),
    ANNEE("Année", "BILAN ANNUEL")
}

private data class StoryHighlightLine(
    val title: String,
    val value: String,
    val accent: Color,
    val rightBadge: String? = null,
    val macroChips: List<String> = emptyList()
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

private fun resolveNativeAppTypeface(context: Context): Typeface {
    val resId = resolveBodyFontRes(context).takeIf { it != 0 } ?: resolveTitleFontRes(context)
    if (resId != 0) {
        val loaded = runCatching { ResourcesCompat.getFont(context, resId) }.getOrNull()
        if (loaded != null) return loaded
    }
    return Typeface.SANS_SERIF
}

private fun ellipsizeToMaxWidth(text: String, paint: Paint, maxWidthPx: Float): String {
    if (text.isBlank() || maxWidthPx <= 0f) return ""
    if (paint.measureText(text) <= maxWidthPx) return text
    val ellipsis = "…"
    val avail = (maxWidthPx - paint.measureText(ellipsis)).coerceAtLeast(0f)
    if (avail <= 0f) return ellipsis
    var end = text.length
    while (end > 0 && paint.measureText(text, 0, end) > avail) {
        end--
    }
    return text.substring(0, end).trimEnd() + ellipsis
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
    val pillBg: Color,
    val pillSelectedBg: Color,
    val pillSelectedText: Color,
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
        screenBg = Color(0xFF1A0A0C),
        screenGradient = Brush.linearGradient(
            colors = listOf(
                Color(0xFF240B0E),
                Color(0xFF180C10),
                Color(0xFF1F120C)
            )
        ),
        cardBg = Color(0xFF2B1115),
        cardGradient = Brush.linearGradient(
            colors = listOf(
                Color(0xFF331318),
                Color(0xFF261217),
                Color(0xFF2E1810)
            )
        ),
        subCardBg = Color(0xFFF6EFE0),
        subCardGradient = null,
        deepSubCardBg = Color(0xFFEDE2CC),
        deepSubCardGradient = null,
        pillBg = Color(0xFF3B191E),
        pillSelectedBg = Color(0xFFFBBF24),
        pillSelectedText = Color(0xFF141414),
        borderColor = Color(0xFF6B2D35),
        dividerColor = Color(0xFFD6C8AE),
        textPrimary = Color(0xFF161616),
        textSecondary = Color(0xFF2C2C2C),
        textMuted = Color(0xFF5C554B),
        accentBlue = Color(0xFF0369A1),
        accentGreen = Color(0xFF15803D),
        accentPurple = Color(0xFF7E22CE),
        accentAmber = Color(0xFFB45309),
        accentRed = Color(0xFFB91C1C)
    )
} else {
    CockpitPalette(
        isDark = false,
        screenBg = Color(0xFFFBF3E4),
        screenGradient = Brush.linearGradient(
            colors = listOf(
                Color(0xFFFDF6EA),
                Color(0xFFF8EFE0),
                Color(0xFFFDF2E2)
            )
        ),
        cardBg = Color(0xFF991B1B),
        cardGradient = Brush.linearGradient(
            colors = listOf(
                Color(0xFFA81D1D),
                Color(0xFF8E1919)
            )
        ),
        subCardBg = Color(0xFFFFFBF2),
        subCardGradient = null,
        deepSubCardBg = Color(0xFFF3EAD8),
        deepSubCardGradient = null,
        pillBg = Color(0xFF7F1D1D),
        pillSelectedBg = Color(0xFFFBBF24),
        pillSelectedText = Color(0xFF141414),
        borderColor = Color(0xFF7F1D1D),
        dividerColor = Color(0xFFE2D6C1),
        textPrimary = Color(0xFF161616),
        textSecondary = Color(0xFF2C2C2C),
        textMuted = Color(0xFF5C554B),
        accentBlue = Color(0xFF0369A1),
        accentGreen = Color(0xFF15803D),
        accentPurple = Color(0xFF7E22CE),
        accentAmber = Color(0xFFB45309),
        accentRed = Color(0xFFB91C1C)
    )
}

private fun agendaWeatherCacheFile(context: Context): File =
    File(context.filesDir, "agenda_weather_cache.json")

private fun saveAgendaAndWeatherCache(
    context: Context,
    agenda: AgendaContext,
    weatherLeft: WeatherLocationBlock,
    weatherRight: WeatherLocationBlock
) {
    runCatching {
        val hasAgenda = agenda.dateLabel.isNotBlank() ||
            agenda.nameDay.isNotBlank() ||
            agenda.schoolHolidays.isNotBlank() ||
            agenda.goals.isNotEmpty()
        val hasLeft = weatherLeft.city.isNotBlank() || weatherLeft.slots.isNotEmpty()
        val hasRight = weatherRight.city.isNotBlank() || weatherRight.slots.isNotEmpty()
        if (!hasAgenda && !hasLeft && !hasRight) return

        val existing = runCatching {
            val f = agendaWeatherCacheFile(context)
            if (f.exists()) JSONObject(f.readText()) else JSONObject()
        }.getOrDefault(JSONObject())

        if (hasAgenda) {
            val goalsArr = JSONArray()
            for (g in agenda.goals) {
                goalsArr.put(
                    JSONObject().apply {
                        put("title", g.title)
                        put("countdown", g.countdown)
                        put("dateTime", g.dateTime)
                        put("location", g.location)
                        put("description", g.description)
                    }
                )
            }
            existing.put(
                "agenda",
                JSONObject().apply {
                    put("dateLabel", agenda.dateLabel)
                    put("nameDay", agenda.nameDay)
                    put("schoolHolidays", agenda.schoolHolidays)
                    put("goals", goalsArr)
                }
            )
        }

        fun encodeWeather(block: WeatherLocationBlock): JSONObject {
            val slotsArr = JSONArray()
            for (s in block.slots) {
                slotsArr.put(
                    JSONObject().apply {
                        put("hour", s.hour)
                        put("condition", s.condition)
                        put("tempC", s.tempC)
                        put("rainPct", s.rainPct)
                    }
                )
            }
            return JSONObject().apply {
                put("city", block.city)
                put("slots", slotsArr)
            }
        }

        if (hasLeft) existing.put("weatherLeft", encodeWeather(weatherLeft))
        if (hasRight) existing.put("weatherRight", encodeWeather(weatherRight))

        agendaWeatherCacheFile(context).writeText(existing.toString())
    }
}

private data class CachedAgendaWeather(
    val agenda: AgendaContext,
    val weatherLeft: WeatherLocationBlock,
    val weatherRight: WeatherLocationBlock
)

private fun loadAgendaAndWeatherCache(context: Context): CachedAgendaWeather {
    return runCatching {
        val f = agendaWeatherCacheFile(context)
        if (!f.exists()) {
            return@runCatching CachedAgendaWeather(
                agenda = AgendaContext(),
                weatherLeft = WeatherLocationBlock(),
                weatherRight = WeatherLocationBlock()
            )
        }
        val root = JSONObject(f.readText())
        val agObj = root.optJSONObject("agenda")
        val goals = buildList {
            val arr = agObj?.optJSONArray("goals")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val go = arr.optJSONObject(i) ?: continue
                    add(
                        RaceGoal(
                            title = go.optString("title", ""),
                            countdown = go.optString("countdown", ""),
                            dateTime = go.optString("dateTime", ""),
                            location = go.optString("location", ""),
                            description = go.optString("description", "")
                        )
                    )
                }
            }
        }
        val agenda = AgendaContext(
            dateLabel = agObj?.optString("dateLabel", "").orEmpty(),
            nameDay = agObj?.optString("nameDay", "").orEmpty(),
            schoolHolidays = agObj?.optString("schoolHolidays", "").orEmpty(),
            goals = goals
        )

        fun decodeWeather(obj: JSONObject?): WeatherLocationBlock {
            if (obj == null) return WeatherLocationBlock()
            val slots = buildList {
                val sArr = obj.optJSONArray("slots")
                if (sArr != null) {
                    for (i in 0 until sArr.length()) {
                        val so = sArr.optJSONObject(i) ?: continue
                        add(
                            WeatherSlot(
                                hour = so.optString("hour", ""),
                                condition = so.optString("condition", ""),
                                tempC = so.optString("tempC", ""),
                                rainPct = so.optString("rainPct", "")
                            )
                        )
                    }
                }
            }
            return WeatherLocationBlock(
                city = obj.optString("city", ""),
                slots = slots
            )
        }

        CachedAgendaWeather(
            agenda = agenda,
            weatherLeft = decodeWeather(root.optJSONObject("weatherLeft")),
            weatherRight = decodeWeather(root.optJSONObject("weatherRight"))
        )
    }.getOrDefault(
        CachedAgendaWeather(
            agenda = AgendaContext(),
            weatherLeft = WeatherLocationBlock(),
            weatherRight = WeatherLocationBlock()
        )
    )
}

@Composable
private fun StyledSurfaceCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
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

@Composable
private fun SectionBadgePill(
    text: String,
    accentColor: Color,
    bodyFontFamily: FontFamily,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(Color(0xFFFBBF24))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color(0xFF141414),
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = bodyFontFamily,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF141414),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun DrawScope.drawFastingDialFaceCanvas(
    center: Offset,
    dialRadius: Float,
    zeroHourAngleDeg: Float,
    totalSweepDeg: Float,
    maxScaleHours: Double,
    plannedEndTimeText: String,
    plannedEndDateText: String,
    targetHoursLabel: String
) {
    val inkColor = Color(0xFF1E140E)
    val creamLight = Color(0xFFFAF2E1)
    val creamWarm = Color(0xFFF0E2C4)
    val goldBorder = Color(0xFFD99B16)

    drawCircle(
        color = Color.Black.copy(alpha = 0.14f),
        radius = dialRadius,
        center = center + Offset(0f, 3.dp.toPx())
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(creamLight, creamWarm),
            center = center,
            radius = dialRadius
        ),
        radius = dialRadius,
        center = center
    )
    drawCircle(
        color = goldBorder,
        radius = dialRadius * 0.95f,
        center = center,
        style = Stroke(width = 3.dp.toPx())
    )
    drawCircle(
        color = inkColor,
        radius = dialRadius,
        center = center,
        style = Stroke(width = 2.dp.toPx())
    )

    val bandOuterR = dialRadius * 0.72f
    val bandInnerR = dialRadius * 0.42f
    val bandMidR = (bandOuterR + bandInnerR) * 0.5f
    val bandStrokeW = bandOuterR - bandInnerR
    val bandTopLeft = Offset(center.x - bandMidR, center.y - bandMidR)
    val bandSize = Size(bandMidR * 2f, bandMidR * 2f)

    data class StageArcSpec(
        val startH: Double,
        val endH: Double,
        val color: Color
    )

    val stageArcs = if (maxScaleHours <= 24.0) {
        listOf(
            StageArcSpec(0.0, 12.0, Color(0xFF3B82F6)),
            StageArcSpec(12.0, 16.0, Color(0xFF10B981)),
            StageArcSpec(16.0, 18.0, Color(0xFFF59E0B)),
            StageArcSpec(18.0, 24.0, Color(0xFF8B5CF6))
        )
    } else {
        listOf(
            StageArcSpec(0.0, 12.0, Color(0xFF3B82F6)),
            StageArcSpec(12.0, 24.0, Color(0xFFF59E0B)),
            StageArcSpec(24.0, 48.0, Color(0xFF8B5CF6)),
            StageArcSpec(48.0, 72.0, Color(0xFFDC2626)),
            StageArcSpec(72.0, maxScaleHours, Color(0xFF0F766E))
        )
    }

    for (arc in stageArcs) {
        val startFrac = (arc.startH / maxScaleHours).toFloat().coerceIn(0f, 1f)
        val endFrac = (arc.endH / maxScaleHours).toFloat().coerceIn(0f, 1f)
        val sweep = ((endFrac - startFrac) * totalSweepDeg).coerceAtLeast(0f)
        val composeStartDeg = (zeroHourAngleDeg - 90f) + startFrac * totalSweepDeg

        drawArc(
            color = arc.color.copy(alpha = 0.85f),
            startAngle = composeStartDeg,
            sweepAngle = sweep,
            useCenter = false,
            topLeft = bandTopLeft,
            size = bandSize,
            style = Stroke(width = bandStrokeW, cap = StrokeCap.Butt)
        )
    }

    drawCircle(
        color = inkColor,
        radius = bandOuterR,
        center = center,
        style = Stroke(width = 1.4.dp.toPx())
    )
    drawCircle(
        color = inkColor,
        radius = bandInnerR,
        center = center,
        style = Stroke(width = 1.4.dp.toPx())
    )

    val totalTicks = 48
    val tickOuterR = dialRadius * 0.94f
    for (i in 0..totalTicks) {
        val frac = i.toFloat() / totalTicks.toFloat()
        val angleFromTopDeg = zeroHourAngleDeg + frac * totalSweepDeg
        val rad = Math.toRadians((angleFromTopDeg - 90f).toDouble())
        val cosA = cos(rad).toFloat()
        val sinA = sin(rad).toFloat()

        val isMajor = i % 8 == 0
        val isMid = i % 4 == 0

        val tickLen = when {
            isMajor -> dialRadius * 0.085f
            isMid -> dialRadius * 0.055f
            else -> dialRadius * 0.03f
        }
        val tickWidth = when {
            isMajor -> 2.dp.toPx()
            isMid -> 1.4.dp.toPx()
            else -> 1.dp.toPx()
        }
        val tickColor = if (isMajor) Color(0xFFB91C1C) else inkColor.copy(alpha = 0.72f)

        val startPt = Offset(center.x + cosA * (tickOuterR - tickLen), center.y + sinA * (tickOuterR - tickLen))
        val endPt = Offset(center.x + cosA * tickOuterR, center.y + sinA * tickOuterR)
        drawLine(
            color = tickColor,
            start = startPt,
            end = endPt,
            strokeWidth = tickWidth,
            cap = StrokeCap.Round
        )
    }

    drawIntoCanvas { canvas ->
        val native = canvas.nativeCanvas
        val majorHours = if (maxScaleHours <= 24.0) {
            listOf(0, 4, 8, 12, 16, 20, 24)
        } else {
            val step = (maxScaleHours / 6.0).roundToInt().coerceAtLeast(1)
            (0..6).map { (it * step).coerceAtMost(maxScaleHours.roundToInt()) }.distinct()
        }
        val labelR = dialRadius * 0.81f

        val hourPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor.toArgb()
            textSize = (dialRadius * 0.095f).coerceIn(15f, 28f)
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }

        val highlightHourPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color(0xFFB91C1C).toArgb()
            textSize = (dialRadius * 0.102f).coerceIn(16f, 30f)
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }

        for (hVal in majorHours) {
            val frac = (hVal.toFloat() / maxScaleHours.toFloat()).coerceIn(0f, 1f)
            val angleFromTopDeg = zeroHourAngleDeg + frac * totalSweepDeg
            val rad = Math.toRadians((angleFromTopDeg - 90f).toDouble())
            val tx = center.x + (cos(rad) * labelR).toFloat()
            val ty = center.y + (sin(rad) * labelR).toFloat() + (hourPaint.textSize * 0.35f)
            val p = if (hVal == 0 || hVal == 16 || hVal == 24 || hVal == 48 || hVal == 72) {
                highlightHourPaint
            } else {
                hourPaint
            }
            native.drawText("${hVal}h", tx, ty, p)
        }

        val bottomY = center.y + dialRadius * 0.57f
        val endHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color(0xFFB91C1C).toArgb()
            textSize = (dialRadius * 0.066f).coerceIn(11f, 19f)
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val endClockPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor.toArgb()
            textSize = (dialRadius * 0.105f).coerceIn(17f, 30f)
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val endDatePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color(0xFF5C554B).toArgb()
            textSize = (dialRadius * 0.062f).coerceIn(10f, 18f)
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }

        native.drawText("FIN ($targetHoursLabel)", center.x, bottomY - endClockPaint.textSize * 0.72f, endHeaderPaint)
        native.drawText(plannedEndTimeText, center.x, bottomY + endClockPaint.textSize * 0.25f, endClockPaint)
        if (plannedEndDateText.isNotBlank()) {
            native.drawText(plannedEndDateText, center.x, bottomY + endClockPaint.textSize * 0.92f, endDatePaint)
        }
    }
}

private fun DrawScope.drawCompassFastingNeedle(
    center: Offset,
    radius: Float,
    angleDegrees: Float
) {
    val needleLength = radius * 0.78f
    val tailLength = radius * 0.22f
    val halfWidth = (radius * 0.068f).coerceIn(6.dp.toPx(), 14.dp.toPx())
    val borderStroke = 2.dp.toPx()

    val colorGoldLight = Color(0xFFFFE066)
    val colorGoldMain = Color(0xFFF4B400)
    val colorBurgundyLight = Color(0xFFC62828)
    val colorBurgundyDark = Color(0xFF8E1418)
    val colorInk = Color(0xFF1E140E)
    val colorCream = Color(0xFFFAF2E1)

    rotate(degrees = angleDegrees, pivot = center) {
        val tip = Offset(center.x, center.y - needleLength)
        val tail = Offset(center.x, center.y + tailLength)
        val left = Offset(center.x - halfWidth, center.y)
        val right = Offset(center.x + halfWidth, center.y)

        val shadowOffset = Offset(3.dp.toPx(), 4.dp.toPx())
        val shadowPath = Path().apply {
            moveTo(tip.x + shadowOffset.x, tip.y + shadowOffset.y)
            lineTo(right.x + shadowOffset.x, right.y + shadowOffset.y)
            lineTo(tail.x + shadowOffset.x, tail.y + shadowOffset.y)
            lineTo(left.x + shadowOffset.x, left.y + shadowOffset.y)
            close()
        }
        drawPath(path = shadowPath, color = Color.Black.copy(alpha = 0.28f))

        val leftHalfPath = Path().apply {
            moveTo(tip.x, tip.y)
            lineTo(center.x, center.y)
            lineTo(tail.x, tail.y)
            lineTo(left.x, left.y)
            close()
        }
        drawPath(
            path = leftHalfPath,
            brush = Brush.verticalGradient(
                colors = listOf(colorGoldLight, colorGoldMain),
                startY = tip.y,
                endY = tail.y
            )
        )

        val rightHalfPath = Path().apply {
            moveTo(tip.x, tip.y)
            lineTo(right.x, right.y)
            lineTo(tail.x, tail.y)
            lineTo(center.x, center.y)
            close()
        }
        drawPath(
            path = rightHalfPath,
            brush = Brush.verticalGradient(
                colors = listOf(colorBurgundyLight, colorBurgundyDark),
                startY = tip.y,
                endY = tail.y
            )
        )

        drawLine(
            color = colorCream.copy(alpha = 0.78f),
            start = Offset(center.x, tip.y + 4.dp.toPx()),
            end = Offset(center.x, tail.y - 4.dp.toPx()),
            strokeWidth = 1.2.dp.toPx()
        )

        val outlinePath = Path().apply {
            moveTo(tip.x, tip.y)
            lineTo(right.x, right.y)
            lineTo(tail.x, tail.y)
            lineTo(left.x, left.y)
            close()
        }
        drawPath(
            path = outlinePath,
            color = colorInk,
            style = Stroke(width = borderStroke)
        )

        drawCircle(
            color = colorGoldMain,
            radius = halfWidth * 0.45f,
            center = tail
        )
        drawCircle(
            color = colorInk,
            radius = halfWidth * 0.45f,
            center = tail,
            style = Stroke(width = 1.6.dp.toPx())
        )
    }

    val hubOuterRadius = (radius * 0.085f).coerceIn(8.dp.toPx(), 16.dp.toPx())
    drawCircle(
        color = Color.Black.copy(alpha = 0.25f),
        radius = hubOuterRadius,
        center = center + Offset(1.5.dp.toPx(), 2.5.dp.toPx())
    )
    drawCircle(
        color = colorInk,
        radius = hubOuterRadius,
        center = center
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(colorGoldLight, colorGoldMain),
            center = center - Offset(hubOuterRadius * 0.25f, hubOuterRadius * 0.25f),
            radius = hubOuterRadius * 1.1f
        ),
        radius = hubOuterRadius - borderStroke,
        center = center
    )
    drawCircle(
        color = colorBurgundyDark,
        radius = hubOuterRadius * 0.36f,
        center = center
    )
    drawCircle(
        color = colorCream,
        radius = hubOuterRadius * 0.14f,
        center = center - Offset(hubOuterRadius * 0.12f, hubOuterRadius * 0.12f)
    )
}

@Composable
private fun FastingTachometerGauge(
    elapsedHours: Double,
    targetHours: Int,
    startEpochMs: Long?,
    elapsedMs: Long,
    currentStage: FastingStageInfo,
    palette: CockpitPalette,
    bodyFontFamily: FontFamily,
    modifier: Modifier = Modifier
) {
    val isLongMode = targetHours > 24 || elapsedHours > 24.0
    val maxScaleHours = if (isLongMode) max(24.0, targetHours.toDouble()) else 24.0
    val clampedForNeedle = elapsedHours.coerceIn(0.0, maxScaleHours)
    val zeroHourAngleDeg = 225f
    val totalSweepDeg = 270f
    val needleRotationDeg = zeroHourAngleDeg + ((clampedForNeedle / maxScaleHours).toFloat() * totalSweepDeg)
    val hasActiveStage = elapsedMs > 0L
    val dayIndex = (elapsedHours / 24.0).toInt()

    val plannedEndMs = remember(startEpochMs, targetHours) {
        computePlannedEndEpochMs(startEpochMs, targetHours)
    }
    val plannedEndClock = remember(plannedEndMs) {
        if (plannedEndMs != null) formatEpochHourMinute(plannedEndMs) else "--:--"
    }
    val plannedEndDate = remember(plannedEndMs) {
        if (plannedEndMs != null) formatEpochShortDayDate(plannedEndMs) else ""
    }

    StyledSurfaceCard(
        modifier = modifier.fillMaxWidth(),
        border = BorderStroke(1.5.dp, palette.borderColor),
        solidColor = palette.subCardBg,
        gradient = palette.subCardGradient
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isLongMode) "COMPTE-TOUR • JEÛNE LONG (${targetHours}h)" else "COMPTE-TOUR • PALIERS DU JEÛNE",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = bodyFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.accentRed,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFFFBBF24))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "J+$dayIndex • ${formatDurationDaysHoursMinutes(elapsedMs)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = bodyFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF141414),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(275.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val cx = w * 0.5f
                    val cy = h * 0.5f
                    val dialRadius = min(w, h) * 0.46f

                    drawFastingDialFaceCanvas(
                        center = Offset(cx, cy),
                        dialRadius = dialRadius,
                        zeroHourAngleDeg = zeroHourAngleDeg,
                        totalSweepDeg = totalSweepDeg,
                        maxScaleHours = maxScaleHours,
                        plannedEndTimeText = plannedEndClock,
                        plannedEndDateText = plannedEndDate,
                        targetHoursLabel = "${targetHours}h"
                    )

                    if (hasActiveStage) {
                        val targetAngleClockwiseFromTop =
                            zeroHourAngleDeg + ((targetHours.toDouble() / maxScaleHours).toFloat() * totalSweepDeg)
                        val targetRad = Math.toRadians((targetAngleClockwiseFromTop - 90f).toDouble())
                        drawCircle(
                            color = Color(0xFFDC2626),
                            radius = 6f,
                            center = Offset(
                                cx + (cos(targetRad) * (dialRadius * 0.90f)).toFloat(),
                                cy + (sin(targetRad) * (dialRadius * 0.90f)).toFloat()
                            )
                        )
                    }

                    drawCompassFastingNeedle(
                        center = Offset(cx, cy),
                        radius = dialRadius,
                        angleDegrees = needleRotationDeg
                    )
                }
            }

            StyledSurfaceCard(
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(
                    width = 1.5.dp,
                    color = if (hasActiveStage) currentStage.accentColor else palette.borderColor
                ),
                solidColor = if (hasActiveStage) currentStage.panelTint else palette.deepSubCardBg,
                gradient = null
            ) {
                if (hasActiveStage) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = currentStage.title,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = bodyFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            color = currentStage.accentColor
                        )
                        Text(
                            text = currentStage.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = bodyFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.textPrimary
                        )
                        Text(
                            text = currentStage.detail,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = bodyFontFamily,
                            color = palette.textMuted
                        )
                    }
                } else {
                    Text(
                        text = "Aucun stade en cours — appuie sur Démarrer pour lancer le suivi.",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = bodyFontFamily,
                        color = palette.textMuted,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IntermittentFastingPage(
    palette: CockpitPalette,
    titleFontFamily: FontFamily,
    bodyFontFamily: FontFamily,
    playClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var fastingState by remember(context) { mutableStateOf(loadFastingState(context)) }
    var nowEpochMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(fastingState.isRunning) {
        while (true) {
            nowEpochMs = System.currentTimeMillis()
            delay(if (fastingState.isRunning) 1_000L else 15_000L)
        }
    }

    val activeStartMs = fastingState.startEpochMs
    val lastEndMs = fastingState.lastEndEpochMs
    val elapsedMs = if (fastingState.isRunning && activeStartMs != null) {
        max(0L, nowEpochMs - activeStartMs)
    } else if (activeStartMs != null && lastEndMs != null && lastEndMs >= activeStartMs) {
        lastEndMs - activeStartMs
    } else {
        0L
    }

    val elapsedHours = elapsedMs / 3_600_000.0
    val currentStage = FASTING_STAGES.lastOrNull { elapsedHours >= it.startHours } ?: FASTING_STAGES.first()
    val weekDayCells = remember(fastingState, nowEpochMs) {
        computeAlignedWeekDayCells(fastingState, nowEpochMs)
    }
    val weekTotalMs = remember(weekDayCells) {
        weekDayCells.sumOf { it.durationMs }
    }
    val activeDays = weekDayCells.filter { it.durationMs > 0L }
    val avgMs = if (activeDays.isNotEmpty()) {
        weekTotalMs / activeDays.size
    } else {
        0L
    }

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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionBadgePill(
                        text = "SUIVI JEÛNE",
                        accentColor = palette.accentGreen,
                        bodyFontFamily = titleFontFamily,
                        icon = Icons.Rounded.Favorite
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (fastingState.isRunning) Color(0xFFFBBF24) else palette.subCardBg)
                            .padding(horizontal = 9.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = if (fastingState.isRunning) "En cours" else "Terminé / Prêt",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = bodyFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(14, 16, 18, 20, 24, 48, 72).forEach { hoursOption ->
                        val selected = fastingState.targetHours == hoursOption
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (selected) Color(0xFFFBBF24) else palette.subCardBg)
                                .clickable {
                                    playClick()
                                    val updated = fastingState.copy(targetHours = hoursOption)
                                    fastingState = updated
                                    saveFastingState(context, updated)
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "${hoursOption}h",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = bodyFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                color = palette.textPrimary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                FastingTachometerGauge(
                    elapsedHours = elapsedHours,
                    targetHours = fastingState.targetHours,
                    startEpochMs = fastingState.startEpochMs,
                    elapsedMs = elapsedMs,
                    currentStage = currentStage,
                    palette = palette,
                    bodyFontFamily = bodyFontFamily
                )

                StyledSurfaceCard(
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, palette.borderColor),
                    solidColor = palette.subCardBg,
                    gradient = palette.subCardGradient
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Heure de début",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = bodyFontFamily,
                                    color = palette.textMuted
                                )
                                Text(
                                    text = formatEpochDateTimeFr(fastingState.startEpochMs),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontFamily = bodyFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary
                                )
                            }
                            Button(
                                onClick = {
                                    playClick()
                                    val now = System.currentTimeMillis()
                                    nowEpochMs = now
                                    val updated = fastingState.copy(
                                        isRunning = true,
                                        startEpochMs = now
                                    )
                                    fastingState = updated
                                    saveFastingState(context, updated)
                                },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFFBBF24),
                                    contentColor = Color(0xFF141414)
                                )
                            ) {
                                Text(
                                    text = "Démarrer",
                                    fontFamily = bodyFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        HorizontalDivider(color = palette.dividerColor)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Heure de fin",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = bodyFontFamily,
                                    color = palette.textMuted
                                )
                                Text(
                                    text = formatEpochDateTimeFr(fastingState.lastEndEpochMs),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontFamily = bodyFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary
                                )
                            }
                            Button(
                                onClick = {
                                    playClick()
                                    val now = System.currentTimeMillis()
                                    nowEpochMs = now
                                    val startVal = fastingState.startEpochMs ?: now
                                    val safeEnd = max(now, startVal)
                                    val newHistory = listOf(
                                        FastingSessionRecord(
                                            startEpochMs = startVal,
                                            endEpochMs = safeEnd
                                        )
                                    ) + fastingState.history
                                    val updated = fastingState.copy(
                                        isRunning = false,
                                        startEpochMs = startVal,
                                        lastEndEpochMs = safeEnd,
                                        history = newHistory.take(15)
                                    )
                                    fastingState = updated
                                    saveFastingState(context, updated)
                                },
                                enabled = fastingState.isRunning || fastingState.startEpochMs != null,
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.accentRed,
                                    contentColor = Color(0xFFFFFBF2)
                                )
                            ) {
                                Text(
                                    text = "Terminé",
                                    fontFamily = bodyFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }

        StyledSurfaceCard(
            modifier = Modifier.fillMaxWidth(),
            border = BorderStroke(1.5.dp, palette.borderColor),
            solidColor = palette.subCardBg,
            gradient = palette.subCardGradient
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionBadgePill(
                        text = "SEMAINE EN COURS",
                        accentColor = palette.accentBlue,
                        bodyFontFamily = titleFontFamily,
                        icon = Icons.Rounded.DateRange
                    )
                    Text(
                        text = "Total : ${formatDurationDaysHoursMinutes(weekTotalMs)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = bodyFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.accentRed,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.deepSubCardBg)
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        weekDayCells.forEach { cell ->
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFFFBBF24))
                                    .padding(vertical = 4.dp)
                            ) {
                                Text(
                                    text = cell.shortLetter,
                                    fontSize = 10.sp,
                                    fontFamily = bodyFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF141414),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(6.dp))
                                .background(palette.accentRed)
                                .padding(vertical = 4.dp)
                        ) {
                            Text(
                                text = "MOY",
                                fontSize = 10.sp,
                                fontFamily = bodyFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFFFFFBF2),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        weekDayCells.forEach { cell ->
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(vertical = 4.dp)
                            ) {
                                Text(
                                    text = if (cell.durationMs > 0L) formatDurationHoursMinutes(cell.durationMs) else "-",
                                    fontSize = 9.sp,
                                    fontFamily = bodyFontFamily,
                                    fontWeight = if (cell.durationMs > 0L) FontWeight.Bold else FontWeight.Normal,
                                    color = if (cell.durationMs > 0L) palette.textPrimary else palette.textMuted,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .padding(vertical = 4.dp)
                        ) {
                            Text(
                                text = if (avgMs > 0L) formatDurationHoursMinutes(avgMs) else "-",
                                fontSize = 9.sp,
                                fontFamily = bodyFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                color = palette.accentGreen,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }

        if (fastingState.history.isNotEmpty()) {
            StyledSurfaceCard(
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.5.dp, palette.borderColor),
                solidColor = palette.subCardBg,
                gradient = palette.subCardGradient
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SectionBadgePill(
                        text = "DERNIERS JEÛNES TERMINÉS",
                        accentColor = palette.accentPurple,
                        bodyFontFamily = titleFontFamily,
                        icon = Icons.Rounded.DateRange
                    )
                    fastingState.history.take(5).forEachIndexed { idx, rec ->
                        if (idx > 0) {
                            HorizontalDivider(color = palette.dividerColor)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${formatEpochDateTimeFr(rec.startEpochMs)} → ${formatEpochHourMinute(rec.endEpochMs)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = bodyFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = formatDurationDaysHoursMinutes(rec.endEpochMs - rec.startEpochMs),
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = bodyFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = palette.accentGreen,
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
