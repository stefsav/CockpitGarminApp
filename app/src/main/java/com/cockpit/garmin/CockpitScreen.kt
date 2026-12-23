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
import com.cockpit.garmin.fasting.FastingForegroundService
import com.cockpit.garmin.fasting.FastingStorage
import com.cockpit.garmin.fasting.FastingWidgetProvider
import com.cockpit.garmin.data.GitHubSecretsUpdater
import com.cockpit.garmin.data.GitHubTokenStore



private const val GARMIN_BASE_CALORIES_KCAL = 2196
private const val GARMIN_TRACES_RAW_URL =
    "https://raw.githubusercontent.com/stefsav/CockpitGarminApp/main/garmin_traces.json"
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
        title = "12–16H • BRÛLAGE DES GRAISSES",
        subtitle = "Oxydation lipidique & bascule métabolique (fenêtre 16:8)",
        detail = "Les réserves de glycogène diminuent et la lipolyse s'active davantage.",
        accentColor = Color(0xFF047857),
        panelTint = Color(0xFFE5F7EE)
    ),
    FastingStageInfo(
        startHours = 16.0,
        endHours = 18.0,
        title = "16–18H • AUTOPHAGIE",
        subtitle = "Processus de réparation & renouvellement cellulaire",
        detail = "Le renouvellement autophagique s'installe progressivement sur cette fenêtre.",
        accentColor = Color(0xFFB45309),
        panelTint = Color(0xFFFEF3DC)
    ),
    FastingStageInfo(
        startHours = 18.0,
        endHours = 24.0,
        title = "18–24H • CÉTOSE",
        subtitle = "Production soutenue de corps cétoniques",
        detail = "Les corps cétoniques prennent une part plus importante comme carburant énergétique.",
        accentColor = Color(0xFF6D28D9),
        panelTint = Color(0xFFF1E9FE)
    ),
    FastingStageInfo(
        startHours = 24.0,
        endHours = 48.0,
        title = "24–48H • CÉTOSE SIGNIFICATIVE",
        subtitle = "Production soutenue de corps cétoniques",
        detail = "Les réserves de glycogène sont basses ; la faim baisse souvent sur ce palier.",
        accentColor = Color(0xFF4338CA),
        panelTint = Color(0xFFE0E7FF)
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
    return startEpochMs + targetHours.coerceIn(1, 72) * 3_600_000L
}

private fun formatDurationHoursMinutes(durationMs: Long): String {
    val safeMs = max(0L, durationMs)
    val totalMinutes = safeMs / 60_000L
    val hours = totalMinutes / 60L
    val minutes = totalMinutes % 60L
    return String.format(Locale.FRANCE, "%dh%02d", hours, minutes)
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
private fun syncFastingStateToWidgetStorage(context: Context, state: FastingPersistedState) {
    val storage = FastingStorage(context)
    val startMs = state.startEpochMs ?: 0L

    if (state.isRunning && startMs > 0L) {
        if (!storage.isActive || storage.startEpochMs != startMs) {
            storage.reset()
            storage.startEpochMs = startMs
            storage.isActive = true
        }
    } else if (!state.isRunning && storage.isActive) {
        val endMs = state.lastEndEpochMs ?: 0L
        if (storage.startEpochMs > 0L && endMs >= storage.startEpochMs) {
            storage.recordCompletedSession(storage.startEpochMs, endMs)
        }
        storage.reset()
    }

    val fromStorage = storage.getCompletedSessions(limit = 30).map {
        FastingSessionRecord(startEpochMs = it.startEpochMs, endEpochMs = it.endEpochMs)
    }
    if (fromStorage.isNotEmpty()) {
        val merged = (state.history + fromStorage)
            .distinctBy { "${it.startEpochMs}_${it.endEpochMs}" }
            .sortedByDescending { it.endEpochMs }
            .take(15)
        if (merged != state.history) {
            saveFastingState(context, state.copy(history = merged))
        }
    }

    FastingWidgetProvider.updateAllWidgets(context)
}


private data class WeekDayFastingCell(
    val shortLetter: String,
    val durationMs: Long
)

private fun computeAlignedWeekDayCells(
    state: FastingPersistedState,
    nowEpochMs: Long,
    weekOffset: Int = 0
): List<WeekDayFastingCell> {
    val zone = ZoneId.systemDefault()
    val today = Instant.ofEpochMilli(nowEpochMs).atZone(zone).toLocalDate()
    val weekStart = today
        .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        .plusWeeks(weekOffset.toLong())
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
        return "${formatDurationHoursMinutes(elapsedMs)} (en cours)"
    }
    val endMs = state.lastEndEpochMs
    if (startMs != null && startMs > 0L && endMs != null && endMs >= startMs) {
        return formatDurationHoursMinutes(endMs - startMs)
    }
    val lastRec = state.history.firstOrNull()
    if (lastRec != null && lastRec.endEpochMs >= lastRec.startEpochMs) {
        return formatDurationHoursMinutes(lastRec.endEpochMs - lastRec.startEpochMs)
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

        val stageArcs = listOf(
        StageArcSpec(0.0, 12.0, Color(0xFF3B82F6)),
        StageArcSpec(12.0, 16.0, Color(0xFF10B981)),
        StageArcSpec(16.0, 18.0, Color(0xFFF59E0B)),
        StageArcSpec(18.0, 24.0, Color(0xFF8B5CF6)),
        StageArcSpec(24.0, 48.0, Color(0xFF4338CA)),
        StageArcSpec(48.0, 72.0, Color(0xFFDC2626)),
        StageArcSpec(72.0, maxScaleHours, Color(0xFF0F766E))
    )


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

        val isHour = i % 2 == 0
        val hourVal = i / 2
        val isMajorHour = isHour && hourVal % 4 == 0

        val tickLen = when {
            isMajorHour -> dialRadius * 0.085f
            isHour -> dialRadius * 0.055f
            else -> dialRadius * 0.03f
        }
        val tickWidth = when {
            isMajorHour -> 2.dp.toPx()
            isHour -> 1.4.dp.toPx()
            else -> 1.dp.toPx()
        }
        val tickColor = if (isMajorHour) Color(0xFFB91C1C) else inkColor.copy(alpha = 0.72f)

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
            val step = if (maxScaleHours <= 48.0) 12 else 24
            (0..maxScaleHours.toInt() step step).toList()
        }

        val labelR = dialRadius * 0.81f

        val hourPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor.toArgb()
            textSize = (dialRadius * 0.095f).coerceIn(16f, 29f)
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }

        val highlightHourPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color(0xFFB91C1C).toArgb()
            textSize = (dialRadius * 0.102f).coerceIn(17f, 31f)
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }

        for (hVal in majorHours) {
            val frac = (hVal.toFloat() / maxScaleHours.toFloat()).coerceIn(0f, 1f)
            val angleFromTopDeg = zeroHourAngleDeg + frac * totalSweepDeg
            val rad = Math.toRadians((angleFromTopDeg - 90f).toDouble())
            val tx = center.x + (cos(rad) * labelR).toFloat()
            val ty = center.y + (sin(rad) * labelR).toFloat() + (hourPaint.textSize * 0.35f)
            val p = if (hVal == 0 || hVal == 16 || hVal == 24) highlightHourPaint else hourPaint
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
    val dayIndex = (elapsedHours / 24.0).toInt()
    val clampedForNeedle = elapsedHours.coerceIn(0.0, maxScaleHours)
    val zeroHourAngleDeg = 225f
    val totalSweepDeg = 270f
    val needleRotationDeg = zeroHourAngleDeg + ((clampedForNeedle / maxScaleHours).toFloat() * totalSweepDeg)
    val hasActiveStage = elapsedMs > 0L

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
            Text(
                text = "COMPTE-TOUR • PALIERS DU JEÛNE",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = bodyFontFamily,
                fontWeight = FontWeight.ExtraBold,
                color = palette.accentRed,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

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
                            zeroHourAngleDeg + ((targetHours.coerceIn(0, 24) / maxScaleHours).toFloat() * totalSweepDeg)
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
        LaunchedEffect(context, fastingState.isRunning, fastingState.startEpochMs, fastingState.lastEndEpochMs) {
        syncFastingStateToWidgetStorage(context, fastingState)
    }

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
        val prevWeekDayCells = remember(fastingState, nowEpochMs) {
        computeAlignedWeekDayCells(fastingState, nowEpochMs, weekOffset = -1)
    }
    val prevWeekTotalMs = remember(prevWeekDayCells) {
        prevWeekDayCells.sumOf { it.durationMs }
    }
    val prevActiveDays = prevWeekDayCells.filter { it.durationMs > 0L }
    val prevAvgMs = if (prevActiveDays.isNotEmpty()) {
        prevWeekTotalMs / prevActiveDays.size
    } else {
        0L
    }
    val twoWeeksTotalMs = weekTotalMs + prevWeekTotalMs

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
                        text = "SUIVI JEÛNE INTERMITTENT",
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
                                    FastingForegroundService.startFasting(context, now)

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
                                    FastingStorage(context).recordCompletedSession(startVal, safeEnd)
                                    FastingForegroundService.stopFasting(context)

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
                        text = "2 DERNIÈRES SEMAINES",
                        accentColor = palette.accentBlue,
                        bodyFontFamily = titleFontFamily,
                        icon = Icons.Rounded.DateRange
                    )
                    Text(
                        text = "Total : ${formatDurationHoursMinutes(twoWeeksTotalMs)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = bodyFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.accentRed,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                // --- Semaine précédente (S-1) ---
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Semaine précédente",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = bodyFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = palette.textMuted
                    )
                    Text(
                        text = formatDurationHoursMinutes(prevWeekTotalMs),
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = bodyFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary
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
                        prevWeekDayCells.forEach { cell ->
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFFFBBF24).copy(alpha = 0.72f))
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
                                .background(palette.accentRed.copy(alpha = 0.8f))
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
                        prevWeekDayCells.forEach { cell ->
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
                                text = if (prevAvgMs > 0L) formatDurationHoursMinutes(prevAvgMs) else "-",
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

                // --- Semaine en cours (S) ---
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Semaine en cours",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = bodyFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = palette.textMuted
                    )
                    Text(
                        text = formatDurationHoursMinutes(weekTotalMs),
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = bodyFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary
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
                                text = formatDurationHoursMinutes(rec.endEpochMs - rec.startEpochMs),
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

private fun isTodayDateLabel(rawDate: String, today: LocalDate): Boolean {
    val parsed = parseFlexibleLocalDate(rawDate)
    if (parsed != null) return parsed == today
    val clean = rawDate.trim()
    if (clean.isBlank()) return false
    val shortToday = String.format(Locale.FRANCE, "%02d/%02d", today.dayOfMonth, today.monthValue)
    return clean.contains(shortToday)
}

private fun buildStoryLinesForPeriod(
    period: StoryPeriod,
    health: HealthSnapshot,
    activities: List<ActivityItem>,
    disciplines: List<DisciplineSummary>,
    fastingState: FastingPersistedState,
    nowEpochMs: Long,
    palette: CockpitPalette
): List<StoryHighlightLine> {
    val today = Instant.ofEpochMilli(nowEpochMs).atZone(ZoneId.systemDefault()).toLocalDate()
    val runDisc = disciplines.firstOrNull { disciplineGroupKey(it.key, it.title) == "course" }
    val bikeDisc = disciplines.firstOrNull { disciplineGroupKey(it.key, it.title) == "velo" }
    val hikeDisc = disciplines.firstOrNull { disciplineGroupKey(it.key, it.title) == "randonnee" }

    return when (period) {
        StoryPeriod.JOUR -> buildList {
            // 1. Sommeil (durée uniquement)
            if (health.sleepHours.isNotBlank() && (health.sleepDate.isBlank() || isTodayDateLabel(health.sleepDate, today))) {
                val sleepDuration = formatSleepHoursMinutes(health.sleepHours)
                if (sleepDuration.isNotBlank()) {
                    add(
                        StoryHighlightLine(
                            title = "Sommeil",
                            value = sleepDuration,
                            accent = palette.accentPurple,
                            rightBadge = "BONNE NUIT"
                        )
                    )
                }
            }

            // 2. Jeûne (temps écoulé uniquement)
            if (fastingState.isRunning && fastingState.startEpochMs != null && fastingState.startEpochMs > 0L) {
                val elapsedMs = max(0L, nowEpochMs - fastingState.startEpochMs)
                val elapsedH = elapsedMs / 3_600_000.0
                val stageBadge = when {
                    elapsedH >= 18.0 -> "CÉTOSE"
                    elapsedH >= 16.0 -> "AUTOPHAGIE"
                    elapsedH >= 12.0 -> "LIPOLYSE"
                    else -> "DIGESTION"
                }
                add(
                    StoryHighlightLine(
                        title = "Jeûne",
                        value = formatDurationHoursMinutes(elapsedMs),
                        accent = palette.accentGreen,
                        rightBadge = stageBadge
                    )
                )
            } else if (fastingState.startEpochMs != null && fastingState.lastEndEpochMs != null && fastingState.lastEndEpochMs >= fastingState.startEpochMs) {
                add(
                    StoryHighlightLine(
                        title = "Jeûne",
                        value = formatDurationHoursMinutes(fastingState.lastEndEpochMs - fastingState.startEpochMs),
                        accent = palette.accentGreen,
                        rightBadge = "TERMINÉ"
                    )
                )
            }

            // 3. Activités de la journée
            val todayActivities = activities.filter { isTodayDateLabel(it.date, today) }
            if (todayActivities.isNotEmpty()) {
                val actsSummary = todayActivities.joinToString(" | ") { act ->
                    listOfNotNull(
                        act.title.takeIf { it.isNotBlank() },
                        act.distanceKm.takeIf { it.isNotBlank() && it != "0,00" }?.let { "$it km" },
                        act.durationSec.takeIf { it.isNotBlank() }
                    ).joinToString(" • ")
                }
                if (actsSummary.isNotBlank()) {
                    add(
                        StoryHighlightLine(
                            title = "Activités du jour",
                            value = actsSummary,
                            accent = palette.accentRed,
                            rightBadge = "GO !"
                        )
                    )
                }
            }

            // 4. Calories dépensé / repas / cible / différence
            val kcalOut = health.caloriesKcal
                .takeIf { it.isNotBlank() && (health.caloriesDate.isBlank() || isTodayDateLabel(health.caloriesDate, today)) }
            val kcalIn = health.nutritionCaloriesKcal
                .takeIf { it.isNotBlank() && (health.nutritionDate.isBlank() || isTodayDateLabel(health.nutritionDate, today)) }

            val activeKcalToday = todayActivities
                .sumOf { parseNumberFrench(it.caloriesKcal) ?: 0.0 }
                .roundToInt()
            val targetKcal = GARMIN_BASE_CALORIES_KCAL + activeKcalToday
            val repasKcalInt = parseNumberFrench(kcalIn.orEmpty())?.roundToInt() ?: 0
            val diffKcal = repasKcalInt - targetKcal
            val diffFormatted = if (diffKcal > 0) "+$diffKcal kcal" else "$diffKcal kcal"

            if (kcalOut != null) {
                add(
                    StoryHighlightLine(
                        title = "Calories dépensé",
                        value = "$kcalOut kcal",
                        accent = palette.accentRed,
                        rightBadge = "BRÛLÉ !"
                    )
                )
            }
            if (kcalIn != null) {
                add(
                    StoryHighlightLine(
                        title = "Calories repas",
                        value = "$kcalIn kcal",
                        accent = palette.accentAmber,
                        rightBadge = "NOM NOM"
                    )
                )
            }
            add(
                StoryHighlightLine(
                    title = "Calories cible",
                    value = "$targetKcal kcal",
                    accent = palette.accentBlue,
                    rightBadge = "OBJECTIF"
                )
            )
            add(
                StoryHighlightLine(
                    title = "Différence Calories",
                    value = diffFormatted,
                    accent = palette.accentGreen,
                    rightBadge = if (diffKcal < 0) "DÉFICIT" else "SURPLUS"
                )
            )

            // 5. Macros
            if (health.nutritionDate.isBlank() || isTodayDateLabel(health.nutritionDate, today)) {
                val chips = listOfNotNull(
                    health.nutritionCarbsG.takeIf { it.isNotBlank() }?.let { "G ${it}g" },
                    health.nutritionProteinG.takeIf { it.isNotBlank() }?.let { "P ${it}g" },
                    health.nutritionFatG.takeIf { it.isNotBlank() }?.let { "L ${it}g" }
                )
                if (chips.isNotEmpty()) {
                    add(
                        StoryHighlightLine(
                            title = "Macros",
                            value = chips.joinToString(" • "),
                            accent = palette.accentAmber,
                            macroChips = chips
                        )
                    )
                }
            }

            // 6. Hydratation
            if (health.hydrationL.isNotBlank() && (health.hydrationDate.isBlank() || isTodayDateLabel(health.hydrationDate, today))) {
                add(
                    StoryHighlightLine(
                        title = "Hydratation",
                        value = "${health.hydrationL} L",
                        accent = palette.accentBlue
                    )
                )
            }

            // 7. Poids
            if (health.weightKg.isNotBlank() && (health.weightDate.isBlank() || isTodayDateLabel(health.weightDate, today))) {
                add(
                    StoryHighlightLine(
                        title = "Poids",
                        value = "${health.weightKg} kg",
                        accent = palette.accentPurple
                    )
                )
            }
        }

        StoryPeriod.SEMAINE -> buildList {
            runDisc?.weekTotal?.primaryValue?.takeIf { it.isNotBlank() }?.let {
                add(StoryHighlightLine("Course • Semaine", "$it ${runDisc.weekTotal.secondaryValue}".trim(), palette.accentBlue))
            }
            bikeDisc?.weekTotal?.primaryValue?.takeIf { it.isNotBlank() }?.let {
                add(StoryHighlightLine("Vélo • Semaine", "$it ${bikeDisc.weekTotal.secondaryValue}".trim(), palette.accentGreen))
            }
            hikeDisc?.weekTotal?.primaryValue?.takeIf { it.isNotBlank() }?.let {
                add(StoryHighlightLine("Rando • Semaine", "$it ${hikeDisc.weekTotal.secondaryValue}".trim(), palette.accentAmber))
            }
            val weekTotalMs = computeAlignedWeekDayCells(fastingState, nowEpochMs).sumOf { it.durationMs }
            if (weekTotalMs > 0L) {
                add(StoryHighlightLine("Jeûne • Semaine", formatDurationHoursMinutes(weekTotalMs), palette.accentPurple))
            }
        }

        StoryPeriod.MOIS -> buildList {
            runDisc?.monthTotal?.primaryValue?.takeIf { it.isNotBlank() }?.let {
                add(StoryHighlightLine("Course • Mois", "$it ${runDisc.monthTotal.secondaryValue}".trim(), palette.accentBlue))
            }
            bikeDisc?.monthTotal?.primaryValue?.takeIf { it.isNotBlank() }?.let {
                add(StoryHighlightLine("Vélo • Mois", "$it ${bikeDisc.monthTotal.secondaryValue}".trim(), palette.accentGreen))
            }
            hikeDisc?.monthTotal?.primaryValue?.takeIf { it.isNotBlank() }?.let {
                add(StoryHighlightLine("Rando • Mois", "$it ${hikeDisc.monthTotal.secondaryValue}".trim(), palette.accentAmber))
            }
            if (health.weightKg.isNotBlank()) add(StoryHighlightLine("Poids", "${health.weightKg} kg", palette.accentRed))
            if (health.vo2Max.isNotBlank()) add(StoryHighlightLine("VO2 max", health.vo2Max, palette.accentPurple))
        }

        StoryPeriod.ANNEE -> buildList {
            runDisc?.yearTotal?.primaryValue?.takeIf { it.isNotBlank() }?.let {
                add(StoryHighlightLine("Course • Année", "$it ${runDisc.yearTotal.secondaryValue}".trim(), palette.accentBlue))
            }
            bikeDisc?.yearTotal?.primaryValue?.takeIf { it.isNotBlank() }?.let {
                add(StoryHighlightLine("Vélo • Année", "$it ${bikeDisc.yearTotal.secondaryValue}".trim(), palette.accentGreen))
            }
            hikeDisc?.yearTotal?.primaryValue?.takeIf { it.isNotBlank() }?.let {
                add(StoryHighlightLine("Rando • Année", "$it ${hikeDisc.yearTotal.secondaryValue}".trim(), palette.accentAmber))
            }
            runDisc?.allTimeTotal?.primaryValue?.takeIf { it.isNotBlank() }?.let {
                add(StoryHighlightLine("Cumul global", "${runDisc.allTimeTotal.primaryValue} (${runDisc.allTimeTotal.label})", palette.accentRed))
            }
        }
    }.ifEmpty {
        listOf(StoryHighlightLine("Cockpit Garmin", "Aucune donnée enregistrée sur cette période", palette.accentBlue))
    }
}

private fun drawDiplomaMetricIcon(
    canvas: android.graphics.Canvas,
    title: String,
    accentArgb: Int,
    cx: Float,
    cy: Float,
    radius: Float
) {
    val norm = Normalizer.normalize(title.lowercase(Locale.FRANCE), Normalizer.Form.NFD)
        .replace("\\p{Mn}+".toRegex(), "")

    canvas.drawCircle(cx, cy, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentArgb })

    val fgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color(0xFFFFFBF2).toArgb()
        style = Paint.Style.STROKE
        strokeWidth = (radius * 0.14f).coerceAtLeast(3f)
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color(0xFFFFFBF2).toArgb()
        style = Paint.Style.FILL
    }

    when {
        norm.contains("sommeil") -> {
            val r = radius * 0.48f
            canvas.drawCircle(cx - r * 0.12f, cy, r, fillPaint)
            canvas.drawCircle(
                cx + r * 0.35f,
                cy - r * 0.25f,
                r * 0.82f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentArgb }
            )
        }
        norm.contains("jeune") -> {
            val w = radius * 0.56f
            val h = radius * 0.72f
            canvas.drawLine(cx - w, cy - h, cx + w, cy - h, fgPaint)
            canvas.drawLine(cx - w, cy + h, cx + w, cy + h, fgPaint)
            val p = android.graphics.Path().apply {
                moveTo(cx - w * 0.75f, cy - h)
                lineTo(cx + w * 0.75f, cy - h)
                lineTo(cx, cy)
                lineTo(cx + w * 0.75f, cy + h)
                lineTo(cx - w * 0.75f, cy + h)
                lineTo(cx, cy)
                close()
            }
            canvas.drawPath(p, fgPaint)
        }
        norm.contains("activit") -> {
            val barW = radius * 0.65f
            canvas.drawLine(cx - barW, cy, cx + barW, cy, fgPaint)
            canvas.drawLine(cx - barW * 0.65f, cy - radius * 0.42f, cx - barW * 0.65f, cy + radius * 0.42f, fgPaint)
            canvas.drawLine(cx + barW * 0.65f, cy - radius * 0.42f, cx + barW * 0.65f, cy + radius * 0.42f, fgPaint)
        }
        norm.contains("depense") -> {
            val flame = android.graphics.Path().apply {
                moveTo(cx, cy - radius * 0.58f)
                cubicTo(cx + radius * 0.55f, cy - radius * 0.1f, cx + radius * 0.42f, cy + radius * 0.58f, cx, cy + radius * 0.58f)
                cubicTo(cx - radius * 0.42f, cy + radius * 0.58f, cx - radius * 0.55f, cy - radius * 0.1f, cx, cy - radius * 0.58f)
                close()
            }
            canvas.drawPath(flame, fillPaint)
        }
        norm.contains("repas") -> {
            val r = radius * 0.55f
            canvas.drawCircle(cx, cy, r, fgPaint)
            canvas.drawLine(cx - r * 0.35f, cy - r * 0.45f, cx - r * 0.35f, cy + r * 0.45f, fgPaint)
            canvas.drawLine(cx + r * 0.35f, cy - r * 0.45f, cx + r * 0.35f, cy + r * 0.45f, fgPaint)
        }
        norm.contains("cible") -> {
            canvas.drawCircle(cx, cy, radius * 0.54f, fgPaint)
            canvas.drawCircle(cx, cy, radius * 0.24f, fgPaint)
            canvas.drawLine(cx - radius * 0.72f, cy, cx + radius * 0.72f, cy, fgPaint)
            canvas.drawLine(cx, cy - radius * 0.72f, cx, cy + radius * 0.72f, fgPaint)
        }
        norm.contains("difference") -> {
            canvas.drawCircle(cx, cy, radius * 0.54f, fgPaint)
            canvas.drawLine(cx, cy - radius * 0.28f, cx, cy + radius * 0.28f, fgPaint)
            canvas.drawLine(cx - radius * 0.22f, cy + radius * 0.06f, cx, cy + radius * 0.28f, fgPaint)
            canvas.drawLine(cx + radius * 0.22f, cy + radius * 0.06f, cx, cy + radius * 0.28f, fgPaint)
        }
        else -> {
            val bW = radius * 0.22f
            canvas.drawRect(cx - radius * 0.52f, cy + radius * 0.05f, cx - radius * 0.52f + bW, cy + radius * 0.48f, fillPaint)
            canvas.drawRect(cx - bW * 0.5f, cy - radius * 0.22f, cx + bW * 0.5f, cy + radius * 0.48f, fillPaint)
            canvas.drawRect(cx + radius * 0.52f - bW, cy - radius * 0.48f, cx + radius * 0.52f, cy + radius * 0.48f, fillPaint)
        }
    }
}

private fun renderStoryBitmap9x16(
    context: Context,
    period: StoryPeriod,
    dateLabel: String,
    lines: List<StoryHighlightLine>,
    palette: CockpitPalette
): Bitmap {
    val width = 1080
    val height = 1920
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)
    val appTypeface = resolveNativeAppTypeface(context)

    val bgColor = if (palette.isDark) Color(0xFF1A0A0C).toArgb() else Color(0xFFFBF3E4).toArgb()
    val outerCardColor = if (palette.isDark) Color(0xFF2B1115).toArgb() else Color(0xFF991B1B).toArgb()
    val goldColor = Color(0xFFFBBF24).toArgb()
    val goldSoft = Color(0xFFE5A91C).toArgb()
    val creamCardColor = Color(0xFFFFFBF2).toArgb()
    val inkColor = Color(0xFF161616).toArgb()
    val mutedColor = Color(0xFF5C554B).toArgb()
    val headerLight = Color(0xFFFFFBF2).toArgb()
    val headerSub = Color(0xFFE7D8C1).toArgb()

    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = bgColor
    })

    val cardLeft = 42f
    val cardTopMain = 76f
    val cardRight = width - 42f
    val cardBottomMain = height - 76f
    canvas.drawRoundRect(
        cardLeft, cardTopMain, cardRight, cardBottomMain, 44f, 44f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = outerCardColor }
    )
    canvas.drawRoundRect(
        cardLeft, cardTopMain, cardRight, cardBottomMain, 44f, 44f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = goldColor
            style = Paint.Style.STROKE
            strokeWidth = 5f
        }
    )
    canvas.drawRoundRect(
        cardLeft + 16f, cardTopMain + 16f, cardRight - 16f, cardBottomMain - 16f, 34f, 34f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = goldSoft
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
    )

    val cornerLen = 46f
    val cornerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = goldColor
        style = Paint.Style.STROKE
        strokeWidth = 7f
        strokeCap = Paint.Cap.ROUND
    }
    val lCorner = cardLeft + 26f
    val rCorner = cardRight - 26f
    val tCorner = cardTopMain + 26f
    val bCorner = cardBottomMain - 26f
    canvas.drawLine(lCorner, tCorner, lCorner + cornerLen, tCorner, cornerPaint)
    canvas.drawLine(lCorner, tCorner, lCorner, tCorner + cornerLen, cornerPaint)
    canvas.drawLine(rCorner, tCorner, rCorner - cornerLen, tCorner, cornerPaint)
    canvas.drawLine(rCorner, tCorner, rCorner, tCorner + cornerLen, cornerPaint)
    canvas.drawLine(lCorner, bCorner, lCorner + cornerLen, bCorner, cornerPaint)
    canvas.drawLine(lCorner, bCorner, lCorner, bCorner - cornerLen, cornerPaint)
    canvas.drawLine(rCorner, bCorner, rCorner - cornerLen, bCorner, cornerPaint)
    canvas.drawLine(rCorner, bCorner, rCorner, bCorner - cornerLen, cornerPaint)

    val logoResId = resolveHeaderLogoRes(context)
    if (logoResId != 0) {
        val rawLogo = runCatching { BitmapFactory.decodeResource(context.resources, logoResId) }.getOrNull()
        if (rawLogo != null) {
            val avatarRect = RectF(92f, 122f, 196f, 226f)
            val saveCount = canvas.save()
            val clipPath = android.graphics.Path().apply {
                addOval(avatarRect, android.graphics.Path.Direction.CW)
            }
            canvas.clipPath(clipPath)
            canvas.drawBitmap(
                rawLogo,
                Rect(0, 0, rawLogo.width, rawLogo.height),
                avatarRect,
                Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            )
            canvas.restoreToCount(saveCount)
            canvas.drawOval(
                avatarRect,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = goldColor
                    style = Paint.Style.STROKE
                    strokeWidth = 3.5f
                }
            )
            rawLogo.recycle()
        }
    }

    val badgeLeft = if (logoResId != 0) 216f else 92f
    canvas.drawRoundRect(
        badgeLeft, 134f, badgeLeft + 340f, 192f, 30f, 30f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = goldColor }
    )
    val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = inkColor
        textSize = 24f
        typeface = Typeface.create(appTypeface, Typeface.BOLD)
    }
    canvas.drawText(
        ellipsizeToMaxWidth("✦ ${period.badge}", badgeTextPaint, 300f),
        badgeLeft + 20f,
        171f,
        badgeTextPaint
    )

    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = headerLight
        textSize = 54f
        typeface = Typeface.create(appTypeface, Typeface.BOLD)
    }
    canvas.drawText(
        ellipsizeToMaxWidth("DIPLÔME • ${period.label.uppercase(Locale.FRANCE)}", titlePaint, width - 184f),
        92f,
        286f,
        titlePaint
    )

    val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = headerSub
        textSize = 30f
        typeface = Typeface.create(appTypeface, Typeface.NORMAL)
    }
    canvas.drawText(
        ellipsizeToMaxWidth("🗓 $dateLabel", datePaint, width - 184f),
        92f,
        336f,
        datePaint
    )

    val visibleLines = lines.take(10)
    val topArea = 364f
    val bottomArea = height - 210f
    val gap = 14f
    val slotCount = max(visibleLines.size, 1)
    val cardHeight = ((bottomArea - topArea - gap * (slotCount - 1)) / slotCount).coerceIn(104f, 175f)

    var cardTop = topArea
    val rowBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = creamCardColor }
    val rowLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = mutedColor
        textSize = 24f
        typeface = Typeface.create(appTypeface, Typeface.BOLD)
    }
    val rowValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = inkColor
        textSize = 33f
        typeface = Typeface.create(appTypeface, Typeface.BOLD)
    }
    val rightBadgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color(0xFFFFFBF2).toArgb()
        textSize = 21f
        typeface = Typeface.create(appTypeface, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }

    for (line in visibleLines) {
        val bottom = cardTop + cardHeight
        val cardL = 86f
        val cardR = width - 86f
        canvas.drawRoundRect(cardL, cardTop, cardR, bottom, 28f, 28f, rowBgPaint)

        val iconRadius = min(cardHeight * 0.34f, 38f)
        val iconCx = cardL + 62f
        val iconCy = (cardTop + bottom) * 0.5f
        drawDiplomaMetricIcon(
            canvas = canvas,
            title = line.title,
            accentArgb = line.accent.toArgb(),
            cx = iconCx,
            cy = iconCy,
            radius = iconRadius
        )

        val hasBadge = !line.rightBadge.isNullOrBlank()
        val badgeW = if (hasBadge) 172f else 0f
        val badgeH = if (hasBadge) min(cardHeight * 0.44f, 52f) else 0f
        val textStartX = iconCx + iconRadius + 22f
        val textMaxW = (cardR - 24f - (if (hasBadge) badgeW + 18f else 0f)) - textStartX

        if (line.macroChips.isNotEmpty()) {
            canvas.drawText(
                ellipsizeToMaxWidth(line.title, rowLabelPaint, textMaxW),
                textStartX,
                cardTop + cardHeight * 0.30f,
                rowLabelPaint
            )
            canvas.drawText(
                ellipsizeToMaxWidth(line.value, rowValuePaint, textMaxW),
                textStartX,
                cardTop + cardHeight * 0.60f,
                rowValuePaint
            )
            val chipTop = cardTop + cardHeight * 0.70f
            val chipBottom = bottom - 10f
            if (chipBottom > chipTop + 14f) {
                val chipGap = 10f
                val chipW = ((textMaxW - chipGap * (line.macroChips.size - 1)) / line.macroChips.size)
                    .coerceAtLeast(60f)
                val chipPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = line.accent.toArgb() }
                val chipTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color(0xFFFFFBF2).toArgb()
                    textSize = 18f
                    typeface = Typeface.create(appTypeface, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                }
                line.macroChips.forEachIndexed { cIdx, chipLabel ->
                    val cL = textStartX + cIdx * (chipW + chipGap)
                    val cR = cL + chipW
                    canvas.drawRoundRect(cL, chipTop, cR, chipBottom, 12f, 12f, chipPaint)
                    canvas.drawText(
                        ellipsizeToMaxWidth(chipLabel, chipTextPaint, chipW - 10f),
                        (cL + cR) * 0.5f,
                        (chipTop + chipBottom) * 0.5f + 6f,
                        chipTextPaint
                    )
                }
            }
        } else {
            canvas.drawText(
                ellipsizeToMaxWidth(line.title, rowLabelPaint, textMaxW),
                textStartX,
                cardTop + cardHeight * 0.38f,
                rowLabelPaint
            )
            canvas.drawText(
                ellipsizeToMaxWidth(line.value, rowValuePaint, textMaxW),
                textStartX,
                cardTop + cardHeight * 0.75f,
                rowValuePaint
            )
        }

        if (hasBadge) {
            val bR = cardR - 20f
            val bL = bR - badgeW
            val bT = iconCy - badgeH * 0.5f
            val bB = iconCy + badgeH * 0.5f
            canvas.drawRoundRect(
                bL, bT, bR, bB, badgeH * 0.5f, badgeH * 0.5f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = line.accent.toArgb() }
            )
            canvas.drawText(
                ellipsizeToMaxWidth(line.rightBadge.orEmpty(), rightBadgeTextPaint, badgeW - 16f),
                (bL + bR) * 0.5f,
                (bT + bB) * 0.5f + 7f,
                rightBadgeTextPaint
            )
        }

        cardTop = bottom + gap
    }

    val sealCy = height - 134f
    val sealCx = width * 0.5f
    canvas.drawCircle(sealCx, sealCy, 44f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = goldColor })
    canvas.drawCircle(
        sealCx, sealCy, 37f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = outerCardColor
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }
    )
    val sealTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = inkColor
        textSize = 17f
        typeface = Typeface.create(appTypeface, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }
    canvas.drawText("COCKPIT", sealCx, sealCy + 6f, sealTextPaint)

    return bitmap
}

private fun shareStoryBitmap(context: Context, bitmap: Bitmap, period: StoryPeriod): Boolean {
    return runCatching {
        val storiesDir = File(context.cacheDir, "stories").apply { mkdirs() }
        val file = File(storiesDir, "story_${period.name.lowercase(Locale.ROOT)}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
            out.flush()
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Partager la story (${period.label})").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
        true
    }.getOrDefault(false)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StoryShareCard(
    health: HealthSnapshot,
    activities: List<ActivityItem>,
    disciplines: List<DisciplineSummary>,
    dateLabel: String,
    palette: CockpitPalette,
    titleFontFamily: FontFamily,
    bodyFontFamily: FontFamily,
    playClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedPeriod by rememberSaveable { mutableStateOf(StoryPeriod.JOUR) }
    var shareStatus by remember { mutableStateOf<String?>(null) }

    val fastingState = remember(context) { loadFastingState(context) }
        var nowEpochMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowEpochMs = System.currentTimeMillis()
            delay(15_000L)
        }
    }

    val lines = remember(selectedPeriod, health, activities, disciplines, fastingState, nowEpochMs, palette) {
        buildStoryLinesForPeriod(
            period = selectedPeriod,
            health = health,
            activities = activities,
            disciplines = disciplines,
            fastingState = fastingState,
            nowEpochMs = nowEpochMs,
            palette = palette
        )
    }

    StyledSurfaceCard(
        modifier = modifier.fillMaxWidth(),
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
                    text = "PARTAGE STORY 9:16",
                    accentColor = palette.accentRed,
                    bodyFontFamily = titleFontFamily,
                    icon = Icons.Rounded.Share
                )
                Text(
                    text = selectedPeriod.label,
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = bodyFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFBBF24),
                    maxLines = 1,
                    softWrap = false
                )
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StoryPeriod.entries.forEach { period ->
                    val isSel = period == selectedPeriod
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (isSel) Color(0xFFFBBF24) else palette.subCardBg)
                            .clickable {
                                playClick()
                                selectedPeriod = period
                                shareStatus = null
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = period.label,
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

            StyledSurfaceCard(
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, palette.borderColor),
                solidColor = palette.subCardBg,
                gradient = palette.subCardGradient
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    lines.take(10).forEachIndexed { idx, item ->
                        if (idx > 0) HorizontalDivider(color = palette.dividerColor)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = bodyFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(0.9f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = item.value,
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = bodyFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1.2f, fill = false)
                            )
                        }
                    }
                }
            }

            Button(
                onClick = {
                    playClick()
                    val bmp = renderStoryBitmap9x16(
                        context = context,
                        period = selectedPeriod,
                        dateLabel = dateLabel,
                        lines = lines,
                        palette = palette
                    )
                    val ok = shareStoryBitmap(context, bmp, selectedPeriod)
                    shareStatus = if (ok) {
                        "Story ${selectedPeriod.label} prête au partage ✓"
                    } else {
                        "Impossible d'ouvrir le menu de partage"
                    }
                },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFFBBF24),
                    contentColor = Color(0xFF141414)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Partager en Story (${selectedPeriod.label})",
                    fontFamily = bodyFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    softWrap = false
                )
            }

            if (!shareStatus.isNullOrBlank()) {
                Text(
                    text = shareStatus.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = bodyFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFBBF24)
                )
            }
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

private fun weeklyWeatherCacheFile(context: Context): File =
    File(context.filesDir, "weekly_weather_cache.json")

private fun saveWeeklyWeatherToCache(context: Context, days: List<WeeklyDayWeather>) {
    runCatching {
        val arr = JSONArray()
        for (d in days) {
            arr.put(
                JSONObject().apply {
                    put("dayShort", d.dayShort)
                    put("dateShort", d.dateShort)
                    put("icon", d.icon)
                    put("minTemp", d.minTemp)
                    put("maxTemp", d.maxTemp)
                    put("rainPct", d.rainPct)
                }
            )
        }
        weeklyWeatherCacheFile(context).writeText(arr.toString())
    }
}

private fun loadWeeklyWeatherFromCache(context: Context): List<WeeklyDayWeather> {
    return runCatching {
        val file = weeklyWeatherCacheFile(context)
        if (!file.exists()) return@runCatching emptyList()
        val arr = JSONArray(file.readText())
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                add(
                    WeeklyDayWeather(
                        dayShort = obj.optString("dayShort", ""),
                        dateShort = obj.optString("dateShort", ""),
                        icon = obj.optString("icon", "🌤️"),
                        minTemp = obj.optString("minTemp", ""),
                        maxTemp = obj.optString("maxTemp", ""),
                        rainPct = obj.optString("rainPct", "")
                    )
                )
            }
        }
    }.getOrDefault(emptyList())
}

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

private fun tracesCacheFile(context: Context): File =
    File(context.filesDir, "garmin_traces_cache.json")

private fun saveTracesToCache(context: Context, traces: Map<String, DisciplineTraceData>) {
    runCatching {
        val tracesObj = JSONObject()
        for ((key, data) in traces) {
            val ptsArr = JSONArray()
            for (pt in data.points) {
                ptsArr.put(
                    JSONObject().apply {
                        put("lat", pt.lat)
                        put("lon", pt.lon)
                    }
                )
            }
            tracesObj.put(
                key,
                JSONObject().apply {
                    put("activityId", data.activityId)
                    put("name", data.name)
                    put("startTimeLocal", data.startTimeLocal)
                    put("distanceKm", data.distanceKm)
                    put("elevationGainM", data.elevationGainM)
                    put("points", ptsArr)
                }
            )
        }
        val root = JSONObject().apply {
            put("traces", tracesObj)
        }
        tracesCacheFile(context).writeText(root.toString())
    }
}

private fun parseTracesFromJsonString(body: String): Map<String, DisciplineTraceData> {
    return runCatching {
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

private fun loadTracesFromCache(context: Context): Map<String, DisciplineTraceData> {
    return runCatching {
        val file = tracesCacheFile(context)
        if (!file.exists()) return@runCatching emptyMap()
        parseTracesFromJsonString(file.readText())
    }.getOrDefault(emptyMap())
}

private suspend fun fetchGarminTracesFromGitHub(context: Context): Map<String, DisciplineTraceData> =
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
                useCaches = false
                setRequestProperty("Cache-Control", "no-cache")
                setRequestProperty("User-Agent", "CockpitGarminApp/1.0")
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()

            val parsed = parseTracesFromJsonString(body)
            if (parsed.isNotEmpty()) {
                saveTracesToCache(context, parsed)
            }
            parsed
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

        var chosenZoom = 14
        for (z in 16 downTo 10) {
            val x1 = lonToWorldX(minLon, z)
            val x2 = lonToWorldX(maxLon, z)
            val y1 = latToWorldY(maxLat, z)
            val y2 = latToWorldY(minLat, z)
            val spanX = max(x2 - x1, 64.0)
            val spanY = max(y2 - y1, 64.0)
            if (spanX <= 420.0 && spanY <= 280.0) {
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
fun CockpitScreen(
    viewModel: CockpitViewModel,
    endpointUrl: String,
    autoRefreshMinutes: Long = 15L,
    githubTokenStore: GitHubTokenStore? = null,
    githubSecretsUpdater: GitHubSecretsUpdater? = null,
    modifier: Modifier = Modifier
)

@Composable
private fun TraceMapCard(
    trace: DisciplineTraceData,
    routeColor: Color,
    palette: CockpitPalette,
    bodyFontFamily: FontFamily,
    mapHeight: Dp = 215.dp,
    modifier: Modifier = Modifier
) {
    val traceSignature = remember(trace) {
        "${trace.activityId}|${trace.startTimeLocal}|${trace.points.size}|" +
            "${trace.points.firstOrNull()?.lat},${trace.points.firstOrNull()?.lon}|" +
            "${trace.points.lastOrNull()?.lat},${trace.points.lastOrNull()?.lon}"
    }
    var mapBundle by remember(traceSignature) {
        mutableStateOf<MapOverlayBundle?>(null)
    }
    var boxSizePx by remember { mutableStateOf(IntSize(900, 520)) }

    LaunchedEffect(traceSignature) {
        mapBundle = fetchMapOverlayForTrace(
            points = trace.points,
            viewWidthPx = boxSizePx.width.toFloat(),
            viewHeightPx = boxSizePx.height.toFloat()
        )
    }

    StyledSurfaceCard(
        modifier = modifier.fillMaxWidth(),
        border = BorderStroke(1.5.dp, palette.borderColor),
        solidColor = palette.deepSubCardBg,
        gradient = palette.deepSubCardGradient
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
                    text = trace.name.ifBlank { "Trace du parcours" },
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = bodyFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFFFBBF24))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "${trace.points.size} pts",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = bodyFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF141414),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(mapHeight)
                    .clip(RoundedCornerShape(14.dp))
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

                        fun worldToCanvas(wx: Double, wy: Double): Offset =
                            Offset(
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
                                ),
                                filterQuality = FilterQuality.High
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
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .background(Color(0xFFFFFBF2).copy(alpha = 0.92f), RoundedCornerShape(50))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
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
                        .padding(6.dp)
                        .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(50))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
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
            contentDescription = "Ouvrir le menu latéral Cockpit",
            contentScale = ContentScale.Crop,
            modifier = clickModifier
                .size(46.dp)
                .clip(CircleShape)
        )
    } else {
        StyledSurfaceCard(
            modifier = clickModifier.size(46.dp),
            shape = CircleShape,
            border = BorderStroke(1.5.dp, Color(0xFFFBBF24)),
            solidColor = palette.subCardBg,
            gradient = null
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Favorite,
                    contentDescription = null,
                    tint = palette.accentRed,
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
            border = BorderStroke(1.5.dp, Color(0xFFFBBF24)),
            solidColor = palette.subCardBg,
            gradient = null
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = disciplineIcon(key, title),
                    contentDescription = null,
                    tint = palette.accentRed,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun rememberLocalPhotoBitmap(
    photoPath: String?,
    extraRotationDeg: Int = 0
): ImageBitmap? {
    val normalizedExtra = ((extraRotationDeg % 360) + 360) % 360
    return remember(photoPath, normalizedExtra) {
        if (photoPath.isNullOrBlank()) return@remember null
        runCatching {
            val file = File(photoPath)
            if (!file.exists() || file.length() <= 0L) return@remember null

            val options = BitmapFactory.Options().apply {
                inSampleSize = 2
            }
            val rawBitmap = BitmapFactory.decodeFile(file.absolutePath, options)
                ?: return@remember null

            val finalBitmap = if (normalizedExtra != 0) {
                val matrix = Matrix().apply {
                    postRotate(normalizedExtra.toFloat())
                }
                Bitmap.createBitmap(
                    rawBitmap,
                    0,
                    0,
                    rawBitmap.width,
                    rawBitmap.height,
                    matrix,
                    true
                ).also { created ->
                    if (created != rawBitmap) {
                        rawBitmap.recycle()
                    }
                }
            } else {
                rawBitmap
            }

            finalBitmap.asImageBitmap()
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
    modifier: Modifier = Modifier,
    extraRotationDeg: Int = 0,
    onRotatePhoto: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val playClick = rememberCustomClickSound("clic_cockpit")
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
                        playClick()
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
                        playClick()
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
        border = BorderStroke(1.5.dp, palette.borderColor),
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
                SectionBadgePill(
                    text = title.uppercase(Locale.FRANCE),
                    accentColor = palette.accentRed,
                    bodyFontFamily = titleFontFamily
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (!photoPath.isNullOrBlank() && onRotatePhoto != null) {
                        TextButton(
                            onClick = {
                                playClick()
                                onRotatePhoto()
                            }
                        ) {
                            Text(
                                text = "↻ 90°",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = bodyFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = palette.accentRed,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                    if (!photoPath.isNullOrBlank()) {
                        TextButton(
                            onClick = {
                                playClick()
                                onRemovePhoto()
                            }
                        ) {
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
            }

            if (!photoPath.isNullOrBlank()) {
                AsyncImage(
                    model = File(photoPath),
                    contentDescription = title,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .rotate(extraRotationDeg.toFloat())
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.deepSubCardBg)
                        .clickable {
                            playClick()
                            showSourceDialog = true
                        }
                )
            } else {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.deepSubCardBg)
                        .clickable {
                            playClick()
                            showSourceDialog = true
                        }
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
                Button(
                    onClick = {
                        playClick()
                        launchCamera()
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFFBBF24),
                        contentColor = Color(0xFF141414)
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "Appareil photo",
                        fontFamily = bodyFontFamily,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                OutlinedButton(
                    onClick = {
                        playClick()
                        launchFilePicker()
                    },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "Choisir un fichier",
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

@Composable
private fun OfficialRaceDetailEditor(
    race: OfficialRace,
    palette: CockpitPalette,
    titleFontFamily: FontFamily,
    bodyFontFamily: FontFamily,
    onSaveRace: (OfficialRace) -> Unit,
    onMedalRotationChanged: ((Int) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val playClick = rememberCustomClickSound("clic_cockpit")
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
    var medalRotationDeg by remember(race.id) {
        mutableIntStateOf(getMedalRotationDeg(context, race.id))
    }
    var autoSavedTick by remember(race.id) { mutableIntStateOf(0) }
    var hasUserEditedText by remember(race.id) { mutableStateOf(false) }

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
        medalRotationDeg = getMedalRotationDeg(context, race.id)
        hasUserEditedText = false
    }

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

    LaunchedEffect(
        name,
        dateLabel,
        bibNumber,
        categoryRank,
        distanceLabel,
        location,
        targetTime,
        notes,
        hasUserEditedText
    ) {
        if (!hasUserEditedText) return@LaunchedEffect
        delay(600L)
        onSaveRace(buildUpdatedRace())
        autoSavedTick += 1
    }

    val fieldColors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
        focusedTextColor = palette.textPrimary,
        unfocusedTextColor = palette.textPrimary,
        focusedContainerColor = palette.subCardBg,
        unfocusedContainerColor = palette.subCardBg,
        focusedLabelColor = palette.accentRed,
        unfocusedLabelColor = palette.textSecondary,
        focusedBorderColor = Color(0xFFFBBF24),
        unfocusedBorderColor = palette.borderColor,
        cursorColor = palette.accentRed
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionBadgePill(
                        text = "DOSSARD & INFOS",
                        accentColor = palette.accentRed,
                        bodyFontFamily = titleFontFamily
                    )
                    Text(
                        text = if (autoSavedTick > 0) "Sauvegarde auto ✓" else "Sauvegarde auto active",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = bodyFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFBBF24),
                        maxLines = 1,
                        softWrap = false
                    )
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        hasUserEditedText = true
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
                            hasUserEditedText = true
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
                            hasUserEditedText = true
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
                        hasUserEditedText = true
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
                            hasUserEditedText = true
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
                            hasUserEditedText = true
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
                        hasUserEditedText = true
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
                        hasUserEditedText = true
                    },
                    colors = fieldColors,
                    label = { Text("Notes (SAS, ravitaillement, ressenti...)", fontFamily = bodyFontFamily) },
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        playClick()
                        onSaveRace(buildUpdatedRace())
                        autoSavedTick += 1
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFFBBF24),
                        contentColor = Color(0xFF141414)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (autoSavedTick > 0) "Sauvegardé automatiquement ✓" else "Sauvegarder maintenant",
                        fontFamily = bodyFontFamily,
                        fontWeight = FontWeight.Bold,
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
                autoSavedTick += 1
            },
            onRemovePhoto = {
                bibPhotoPath = null
                onSaveRace(buildUpdatedRace(newBibPhoto = null))
                autoSavedTick += 1
            }
        )

        RacePhotoSelectorCard(
            title = "Photo de la médaille",
            photoPath = medalPhotoPath,
            filePrefix = "medaille_${race.id}",
            palette = palette,
            titleFontFamily = titleFontFamily,
            bodyFontFamily = bodyFontFamily,
            extraRotationDeg = medalRotationDeg,
            onRotatePhoto = {
                val nextDeg = (medalRotationDeg + 90) % 360
                medalRotationDeg = nextDeg
                setMedalRotationDeg(context, race.id, nextDeg)
                onMedalRotationChanged?.invoke(nextDeg)
                autoSavedTick += 1
            },
            onPhotoSelected = { savedPath ->
                medalPhotoPath = savedPath
                medalRotationDeg = 0
                setMedalRotationDeg(context, race.id, 0)
                onMedalRotationChanged?.invoke(0)
                onSaveRace(buildUpdatedRace(newMedalPhoto = savedPath))
                autoSavedTick += 1
            },
            onRemovePhoto = {
                medalPhotoPath = null
                medalRotationDeg = 0
                setMedalRotationDeg(context, race.id, 0)
                onMedalRotationChanged?.invoke(0)
                onSaveRace(buildUpdatedRace(newMedalPhoto = null))
                autoSavedTick += 1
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
    onReplaceAllRaces: (List<OfficialRace>) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val playClick = rememberCustomClickSound("clic_cockpit")
    var expandedRaceId by rememberSaveable { mutableStateOf<String?>(null) }
    var backupStatusMessage by remember { mutableStateOf<String?>(null) }
    var rotationVersion by remember { mutableIntStateOf(0) }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            val ok = exportBackupToUri(context, uri, savedRaces)
            backupStatusMessage = if (ok) {
                "Sauvegarde de secours exportée (${savedRaces.size} courses + photos)"
            } else {
                "Échec de l'export de secours"
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val imported = importBackupFromUri(context, uri)
            if (imported.isNotEmpty()) {
                val merged = mergeRacesParallel(savedRaces, imported)
                onReplaceAllRaces(merged)
                backupStatusMessage = "Sauvegarde restaurée et fusionnée (${merged.size} courses)"
            } else {
                backupStatusMessage = "Aucune donnée valide trouvée dans le fichier"
            }
        }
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
                Button(
                    onClick = {
                        playClick()
                        onBack()
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFFBBF24),
                        contentColor = Color(0xFF141414)
                    )
                ) {
                    Text(
                        text = "← Cockpit",
                        fontFamily = bodyFontFamily,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                Text(
                    text = "Courses officielles",
                    style = MaterialTheme.typography.titleLarge,
                    fontFamily = titleFontFamily,
                    color = if (palette.isDark) Color(0xFFFFFBF2) else palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFFFBBF24))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${officialActivities.size}",
                        style = MaterialTheme.typography.labelLarge,
                        fontFamily = titleFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF141414),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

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
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SectionBadgePill(
                        text = "COURSES OFFICIELLES",
                        accentColor = palette.accentRed,
                        bodyFontFamily = titleFontFamily
                    )
                    Text(
                        text = "${officialActivities.size} courses • ${String.format(Locale.FRANCE, "%.1f km", totalKm)}" +
                            if (totalElevation > 0) " • D+ ${totalElevation}m" else "",
                        style = MaterialTheme.typography.bodyMedium,
                        fontFamily = bodyFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFFFBF2)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                playClick()
                                exportBackupLauncher.launch("cockpit_courses_secours.json")
                            },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFFBBF24),
                                contentColor = Color(0xFF141414)
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "Exporter secours",
                                fontFamily = bodyFontFamily,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Button(
                            onClick = {
                                playClick()
                                importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.subCardBg,
                                contentColor = palette.textPrimary
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "Importer / Fusionner",
                                fontFamily = bodyFontFamily,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                    if (!backupStatusMessage.isNullOrBlank()) {
                        Text(
                            text = backupStatusMessage.orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = bodyFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFBBF24)
                        )
                    }
                }
            }

            if (officialActivities.isEmpty()) {
                StyledSurfaceCard(
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.5.dp, palette.borderColor),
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
                    val targetId = linkedRace?.id ?: actKey
                    val isExpanded = expandedRaceId == targetId
                    val currentMedalRot = remember(targetId, rotationVersion) {
                        getMedalRotationDeg(context, targetId)
                    }
                    val bibBmp = rememberLocalPhotoBitmap(linkedRace?.bibPhotoPath)
                    val medalBmp = rememberLocalPhotoBitmap(
                        photoPath = linkedRace?.medalPhotoPath,
                        extraRotationDeg = currentMedalRot
                    )
                    val effectiveDate = linkedRace?.dateLabel?.takeIf { it.isNotBlank() } ?: act.date
                    val categoryLine = formatCategoryAndRankLabel(
                        raceDateRaw = effectiveDate,
                        categoryRank = linkedRace?.categoryRank
                    )

                    val editableRace = linkedRace ?: OfficialRace(
                        id = actKey,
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

                    StyledSurfaceCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                playClick()
                                expandedRaceId = if (isExpanded) null else targetId
                            },
                        border = BorderStroke(
                            width = if (isExpanded) 2.dp else 1.5.dp,
                            color = if (isExpanded) Color(0xFFFBBF24) else palette.borderColor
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
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .background(Color(0xFFFBBF24))
                                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = "#${linkedRace!!.bibNumber}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontFamily = titleFontFamily,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Color(0xFF141414),
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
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

                                Text(
                                    text = if (isExpanded) "▲ Fermer la saisie" else "▼ Saisir infos & photos",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = bodyFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.accentRed,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }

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
                                    shape = RoundedCornerShape(10.dp),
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

                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(74.dp)
                                ) {
                                    StyledSurfaceCard(
                                        modifier = Modifier.size(72.dp),
                                        shape = CircleShape,
                                        border = BorderStroke(1.5.dp, palette.borderColor),
                                        solidColor = palette.deepSubCardBg,
                                        gradient = palette.deepSubCardGradient
                                    ) {
                                        if (medalBmp != null) {
                                            Image(
                                                bitmap = medalBmp,
                                                contentDescription = "Médaille",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .clip(CircleShape)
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

                    if (isExpanded) {
                        OfficialRaceDetailEditor(
                            race = editableRace,
                            palette = palette,
                            titleFontFamily = titleFontFamily,
                            bodyFontFamily = bodyFontFamily,
                            onSaveRace = onSaveRace,
                            onMedalRotationChanged = { rotationVersion += 1 }
                        )
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

private enum class CockpitPage(val menuLabel: String) {
    FETE_METEO("Fête, Objectif & Météo"),
    JEUNE("Jeûne intermittent"),
    SANTE("Santé & Biométrie"),
    COURSE("Course à pied"),
    VELO("Vélo"),
    MUSCU("Musculation"),
    YOGA("Yoga"),
    RANDO("Randonnée"),
    PARTAGE("Partage Story")
}

@Composable
fun CockpitScreen(
    viewModel: CockpitViewModel,
    endpointUrl: String,
    autoRefreshMinutes: Long = 15L,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current
    val playClick = rememberCustomClickSound("clic_cockpit")
    val prefs = remember { context.getSharedPreferences("cockpit_prefs", Context.MODE_PRIVATE) }
    var isDarkMode by rememberSaveable {
        mutableStateOf(prefs.getBoolean("cockpit_dark_mode", true))
    }
    val palette = remember(isDarkMode) { cockpitPalette(isDarkMode) }
    val titleFontFamily = rememberTitleFontFamily()
    val bodyFontFamily = rememberBodyFontFamily()
    var weeklyDays by remember(context) {
        mutableStateOf(loadWeeklyWeatherFromCache(context))
    }
    var tracesByDiscipline by remember(context) {
        mutableStateOf(loadTracesFromCache(context))
    }
    var cachedAgendaWeather by remember(context) {
        mutableStateOf(loadAgendaAndWeatherCache(context))
    }
    var officialRaces by remember(context) {
        mutableStateOf(loadOrRestoreOfficialRaces(context))
    }
    var showOfficialRacePage by rememberSaveable { mutableStateOf(false) }
    var currentPage by rememberSaveable { mutableStateOf(CockpitPage.FETE_METEO) }

    fun navigatePageByOffset(delta: Int) {
        val pages = CockpitPage.entries
        val currentIdx = pages.indexOf(currentPage).coerceAtLeast(0)
        val nextIdx = (currentIdx + delta).coerceIn(0, pages.lastIndex)
        if (nextIdx != currentIdx) {
            playClick()
            currentPage = pages[nextIdx]
        }
    }

    if (!showOfficialRacePage && currentPage != CockpitPage.FETE_METEO) {
        BackHandler(enabled = true) {
            playClick()
            currentPage = CockpitPage.FETE_METEO
        }
    }

    val officialActivities = remember(state.payload.activities) {
        state.payload.activities.filter(::isOfficialRaceActivity)
    }

    LaunchedEffect(officialActivities) {
        if (officialActivities.isNotEmpty()) {
            val merged = mergeGarminOfficialRaces(officialRaces, officialActivities)
            if (merged != officialRaces) {
                officialRaces = merged
                saveOfficialRacesWithAutoBackup(context, merged, includePhotosInBackup = true)
            }
        }
    }

    LaunchedEffect(state.payload.agenda, state.payload.weatherSaintMaurice, state.payload.weatherGrasse) {
        saveAgendaAndWeatherCache(
            context = context,
            agenda = state.payload.agenda,
            weatherLeft = state.payload.weatherSaintMaurice,
            weatherRight = state.payload.weatherGrasse
        )
        val refreshedCache = loadAgendaAndWeatherCache(context)
        if (refreshedCache.agenda.nameDay.isNotBlank() ||
            refreshedCache.agenda.schoolHolidays.isNotBlank() ||
            refreshedCache.agenda.goals.isNotEmpty() ||
            refreshedCache.weatherLeft.slots.isNotEmpty() ||
            refreshedCache.weatherRight.slots.isNotEmpty()
        ) {
            cachedAgendaWeather = refreshedCache
        }
    }

    suspend fun refreshWeekly() {
        val fetched = fetchWeeklyWeatherForDevice(context)
        if (fetched.isNotEmpty()) {
            weeklyDays = fetched
            saveWeeklyWeatherToCache(context, fetched)
        }
    }

    suspend fun refreshTraces() {
        val fetchedTraces = fetchGarminTracesFromGitHub(context)
        if (fetchedTraces.isNotEmpty()) {
            tracesByDiscipline = fetchedTraces
        }
    }

    fun triggerFullSync() {
        viewModel.reloadFromCache()
        val cachedTraces = loadTracesFromCache(context)
        if (cachedTraces.isNotEmpty()) {
            tracesByDiscipline = cachedTraces
        }
        val cachedWeekly = loadWeeklyWeatherFromCache(context)
        if (cachedWeekly.isNotEmpty()) {
            weeklyDays = cachedWeekly
        }
        val restoredAgendaWeather = loadAgendaAndWeatherCache(context)
        if (restoredAgendaWeather.agenda.nameDay.isNotBlank() ||
            restoredAgendaWeather.agenda.schoolHolidays.isNotBlank() ||
            restoredAgendaWeather.agenda.goals.isNotEmpty() ||
            restoredAgendaWeather.weatherLeft.slots.isNotEmpty() ||
            restoredAgendaWeather.weatherRight.slots.isNotEmpty()
        ) {
            cachedAgendaWeather = restoredAgendaWeather
        }
        val restoredRaces = loadOrRestoreOfficialRaces(context)
        if (restoredRaces.isNotEmpty()) {
            officialRaces = mergeRacesParallel(officialRaces, restoredRaces)
        }

        if (endpointUrl.isNotBlank()) {
            viewModel.refresh(endpointUrl)
        }
        coroutineScope.launch {
            refreshWeekly()
            refreshTraces()
        }
    }

    LaunchedEffect(context) {
        triggerFullSync()
    }

    DisposableEffect(lifecycleOwner, endpointUrl, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                triggerFullSync()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(endpointUrl, autoRefreshMinutes) {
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
            playClick()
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
                saveOfficialRacesWithAutoBackup(context, updatedList, includePhotosInBackup = true)
            },
            onReplaceAllRaces = { mergedList ->
                officialRaces = mergedList
                saveOfficialRacesWithAutoBackup(context, mergedList, includePhotosInBackup = true)
            },
            modifier = modifier
        )
        return
    }

    val payload = state.payload
    val effectiveAgenda = remember(payload.agenda, cachedAgendaWeather.agenda) {
        val pAgenda = payload.agenda
        val cAgenda = cachedAgendaWeather.agenda
        AgendaContext(
            dateLabel = pAgenda.dateLabel.ifBlank { cAgenda.dateLabel },
            nameDay = pAgenda.nameDay.ifBlank { cAgenda.nameDay },
            schoolHolidays = pAgenda.schoolHolidays.ifBlank { cAgenda.schoolHolidays },
            goals = pAgenda.goals.ifEmpty { cAgenda.goals }
        )
    }
    val effectiveWeatherLeft = remember(payload.weatherSaintMaurice, cachedAgendaWeather.weatherLeft) {
        val pLeft = payload.weatherSaintMaurice
        val cLeft = cachedAgendaWeather.weatherLeft
        WeatherLocationBlock(
            city = pLeft.city.ifBlank { cLeft.city.ifBlank { "Saint-Maurice" } },
            slots = pLeft.slots.ifEmpty { cLeft.slots }
        )
    }
    val effectiveWeatherRight = remember(payload.weatherGrasse, cachedAgendaWeather.weatherRight) {
        val pRight = payload.weatherGrasse
        val cRight = cachedAgendaWeather.weatherRight
        WeatherLocationBlock(
            city = pRight.city.ifBlank { cRight.city.ifBlank { "Grasse" } },
            slots = pRight.slots.ifEmpty { cRight.slots }
        )
    }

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
        sortedDisciplines.isNotEmpty() ||
        effectiveAgenda.nameDay.isNotBlank() ||
        effectiveAgenda.schoolHolidays.isNotBlank() ||
        effectiveAgenda.goals.isNotEmpty() ||
        effectiveWeatherLeft.slots.isNotEmpty() ||
        effectiveWeatherRight.slots.isNotEmpty() ||
        weeklyDays.isNotEmpty()

    val todayFormatted = remember { formatFrenchDayMonthYear() }
    val dateLabelText = effectiveAgenda.dateLabel.ifBlank { todayFormatted }

    val density = LocalDensity.current
    val swipeThresholdPx = remember(density) { with(density) { 56.dp.toPx() } }
    var horizontalDragTotal by remember { mutableFloatStateOf(0f) }
    var verticalDragTotal by remember { mutableFloatStateOf(0f) }
    var swipeTriggeredInGesture by remember { mutableStateOf(false) }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = true,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = palette.cardBg,
                drawerContentColor = Color(0xFFFFFBF2),
                modifier = Modifier.width(295.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HeaderAppAvatar(palette = palette)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Cockpit Garmin",
                                style = MaterialTheme.typography.titleMedium,
                                fontFamily = titleFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFFFBF2),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Navigation & affichage",
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = bodyFontFamily,
                                color = Color(0xFFE7D8C1),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    HorizontalDivider(
                        color = Color(0xFF7F1D1D),
                        modifier = Modifier.padding(vertical = 4.dp)
                    )

                    NavigationDrawerItem(
                        icon = {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = palette.textPrimary
                            )
                        },
                        label = {
                            Text(
                                text = "Courses officielles (${officialActivities.size})",
                                fontFamily = bodyFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary
                            )
                        },
                        selected = false,
                        onClick = {
                            playClick()
                            coroutineScope.launch { drawerState.close() }
                            showOfficialRacePage = true
                        },
                        shape = RoundedCornerShape(50),
                        colors = NavigationDrawerItemDefaults.colors(
                            unselectedContainerColor = palette.subCardBg
                        )
                    )

                    CockpitPage.entries.forEach { page ->
                        val isSelected = currentPage == page
                        val pageIcon = when (page) {
                            CockpitPage.FETE_METEO -> Icons.Rounded.DateRange
                            CockpitPage.JEUNE -> Icons.Rounded.Favorite
                            CockpitPage.SANTE -> Icons.Rounded.Favorite
                            CockpitPage.COURSE -> Icons.Rounded.PlayArrow
                            CockpitPage.VELO -> Icons.Rounded.Refresh
                            CockpitPage.MUSCU -> Icons.Rounded.Star
                            CockpitPage.YOGA -> Icons.Rounded.Favorite
                            CockpitPage.RANDO -> Icons.Rounded.CheckCircle
                            CockpitPage.PARTAGE -> Icons.Rounded.Share
                        }
                        NavigationDrawerItem(
                            icon = {
                                Icon(
                                    imageVector = pageIcon,
                                    contentDescription = null,
                                    tint = if (isSelected) palette.pillSelectedText else palette.accentRed
                                )
                            },
                            label = {
                                Text(
                                    text = page.menuLabel,
                                    fontFamily = bodyFontFamily,
                                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    color = if (isSelected) palette.pillSelectedText else palette.textPrimary
                                )
                            },
                            selected = isSelected,
                            onClick = {
                                playClick()
                                currentPage = page
                                coroutineScope.launch { drawerState.close() }
                            },
                            shape = RoundedCornerShape(50),
                            colors = NavigationDrawerItemDefaults.colors(
                                selectedContainerColor = palette.pillSelectedBg,
                                unselectedContainerColor = palette.subCardBg,
                                selectedIconColor = palette.pillSelectedText,
                                selectedTextColor = palette.pillSelectedText
                            )
                        )
                    }

                    NavigationDrawerItem(
                        icon = {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = palette.accentAmber
                            )
                        },
                        label = {
                            Text(
                                text = if (isDarkMode) "Passer en mode Clair" else "Passer en mode Sombre",
                                fontFamily = bodyFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textPrimary
                            )
                        },
                        selected = false,
                        onClick = {
                            playClick()
                            val next = !isDarkMode
                            isDarkMode = next
                            prefs.edit().putBoolean("cockpit_dark_mode", next).apply()
                            coroutineScope.launch { drawerState.close() }
                        },
                        shape = RoundedCornerShape(50),
                        colors = NavigationDrawerItemDefaults.colors(
                            unselectedContainerColor = palette.subCardBg
                        )
                    )

                    NavigationDrawerItem(
                        icon = {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                tint = palette.accentGreen
                            )
                        },
                        label = {
                            Text(
                                text = if (state.isLoading) "Actualisation en cours..." else "Actualiser maintenant",
                                fontFamily = bodyFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = if (state.isLoading) palette.textMuted else palette.textPrimary
                            )
                        },
                        selected = false,
                        onClick = {
                            playClick()
                            if (!state.isLoading) {
                                viewModel.refresh(endpointUrl)
                                coroutineScope.launch {
                                    refreshWeekly()
                                    refreshTraces()
                                    drawerState.close()
                                }
                            }
                        },
                        shape = RoundedCornerShape(50),
                        colors = NavigationDrawerItemDefaults.colors(
                            unselectedContainerColor = Color(0xFFFBBF24)
                        )
                    )

                    Spacer(modifier = Modifier.weight(1f))

                    HorizontalDivider(color = Color(0xFF7F1D1D))

                    Text(
                        text = "Synchro auto : toutes les ${autoRefreshMinutes} min",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = bodyFontFamily,
                        color = Color(0xFFE7D8C1),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    ) {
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
                    .pointerInput(currentPage, swipeThresholdPx) {
                        detectHorizontalDragGestures(
                            onDragStart = {
                                horizontalDragTotal = 0f
                                verticalDragTotal = 0f
                                swipeTriggeredInGesture = false
                            },
                            onDragEnd = {
                                horizontalDragTotal = 0f
                                verticalDragTotal = 0f
                                swipeTriggeredInGesture = false
                            },
                            onDragCancel = {
                                horizontalDragTotal = 0f
                                verticalDragTotal = 0f
                                swipeTriggeredInGesture = false
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                horizontalDragTotal += dragAmount
                                verticalDragTotal += abs(change.position.y - change.previousPosition.y)
                                if (!swipeTriggeredInGesture &&
                                    abs(horizontalDragTotal) >= swipeThresholdPx &&
                                    abs(horizontalDragTotal) > abs(verticalDragTotal) * 1.15f
                                ) {
                                    swipeTriggeredInGesture = true
                                    if (horizontalDragTotal < 0f) {
                                        navigatePageByOffset(+1)
                                    } else {
                                        navigatePageByOffset(-1)
                                    }
                                }
                            }
                        )
                    }
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StyledSurfaceCard(
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.5.dp, palette.borderColor),
                    solidColor = palette.cardBg,
                    gradient = palette.cardGradient
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HeaderAppAvatar(
                            palette = palette,
                            onClick = {
                                playClick()
                                coroutineScope.launch { drawerState.open() }
                            }
                        )

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Cockpit suivie activités & biométrie",
                                style = MaterialTheme.typography.titleMedium,
                                fontFamily = titleFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFFFBF2),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (state.isLoading) {
                                SectionBadgePill(
                                    text = "Synchronisation en cours...",
                                    accentColor = palette.accentAmber,
                                    bodyFontFamily = bodyFontFamily
                                )
                            } else {
                                SectionBadgePill(
                                    text = currentPage.menuLabel,
                                    accentColor = palette.accentRed,
                                    bodyFontFamily = bodyFontFamily
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xFFFBBF24))
                                .clickable {
                                    playClick()
                                    coroutineScope.launch { drawerState.open() }
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "Menu",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = titleFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF141414),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                if (currentPage == CockpitPage.JEUNE) {
                    IntermittentFastingPage(
                        palette = palette,
                        titleFontFamily = titleFontFamily,
                        bodyFontFamily = bodyFontFamily,
                        playClick = playClick,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else if (currentPage == CockpitPage.PARTAGE) {
                    StoryShareCard(
                        health = health,
                        activities = activities,
                        disciplines = sortedDisciplines,
                        dateLabel = dateLabelText,
                        palette = palette,
                        titleFontFamily = titleFontFamily,
                        bodyFontFamily = bodyFontFamily,
                        playClick = playClick,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else if (state.isLoading && !hasAnyData) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(color = Color(0xFFFBBF24))
                        Text(
                            text = "Récupération des données...",
                            fontFamily = bodyFontFamily,
                            color = if (palette.isDark) Color(0xFFFFFBF2) else palette.textSecondary
                        )
                    }
                } else if (!hasAnyData) {
                    StyledSurfaceCard(
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.5.dp, palette.borderColor),
                        solidColor = palette.subCardBg,
                        gradient = palette.subCardGradient
                    ) {
                        Text(
                            text = "En attente de données",
                            modifier = Modifier.padding(14.dp),
                            fontFamily = bodyFontFamily,
                            color = palette.textPrimary
                        )
                    }
                } else {
                    if (currentPage == CockpitPage.FETE_METEO) {
                        TopFeteVacancesObjectifRow(
                            agenda = effectiveAgenda,
                            dateDisplay = dateLabelText,
                            palette = palette,
                            titleFontFamily = titleFontFamily,
                            bodyFontFamily = bodyFontFamily
                        )

                        WeatherSplitRow(
                            weatherLeft = effectiveWeatherLeft,
                            weatherRight = effectiveWeatherRight,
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
                    }

                    if (currentPage == CockpitPage.SANTE) {
                        HealthHorizontalStrip(
                            health = health,
                            activities = activities,
                            palette = palette,
                            titleFontFamily = titleFontFamily,
                            bodyFontFamily = bodyFontFamily,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    val visibleDisciplines = remember(sortedDisciplines, currentPage) {
                        when (currentPage) {
                            CockpitPage.COURSE -> sortedDisciplines.filter {
                                disciplineGroupKey(it.key, it.title) == "course"
                            }
                            CockpitPage.VELO -> sortedDisciplines.filter {
                                disciplineGroupKey(it.key, it.title) == "velo"
                            }
                            CockpitPage.MUSCU -> sortedDisciplines.filter {
                                isStrengthDiscipline(it.key, it.title)
                            }
                            CockpitPage.YOGA -> sortedDisciplines.filter {
                                val norm = "${it.key.lowercase(Locale.FRANCE)} ${it.title.lowercase(Locale.FRANCE)}"
                                norm.contains("yoga")
                            }
                            CockpitPage.RANDO -> sortedDisciplines.filter {
                                disciplineGroupKey(it.key, it.title) == "randonnee"
                            }
                            else -> emptyList()
                        }
                    }

                    if (visibleDisciplines.isNotEmpty()) {
                        ActivitiesStackColumn(
                            disciplines = visibleDisciplines,
                            tracesByDiscipline = tracesByDiscipline,
                            palette = palette,
                            titleFontFamily = titleFontFamily,
                            bodyFontFamily = bodyFontFamily,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                if (payload.summaryText.startsWith("Erreur")) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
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

                Spacer(Modifier.height(24.dp))
            }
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
    val playClick = rememberCustomClickSound("clic_cockpit")
    var goalIndex by rememberSaveable { mutableIntStateOf(0) }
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
                    verticalArrangement = Arrangement.spacedBy(10.dp)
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
                            playClick()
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
                            playClick()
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
        border = BorderStroke(1.5.dp, palette.borderColor),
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
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (!stackVertically) Modifier.weight(1f) else Modifier),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    SectionBadgePill(
                        text = "FÊTE",
                        accentColor = palette.accentPurple,
                        bodyFontFamily = titleFontFamily,
                        icon = Icons.Rounded.Star
                    )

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
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                StyledSurfaceCard(
                    modifier = Modifier.width(92.dp),
                    shape = RoundedCornerShape(14.dp),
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
                            fontSize = 28.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                        Text(
                            text = moonPhase.label,
                            fontSize = 10.sp,
                            fontFamily = bodyFontFamily,
                            fontWeight = FontWeight.Bold,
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
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                SectionBadgePill(
                    text = "VACANCES",
                    accentColor = palette.accentAmber,
                    bodyFontFamily = titleFontFamily,
                    icon = Icons.Rounded.DateRange
                )
                Text(
                    text = holidays,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = bodyFontFamily,
                    fontWeight = FontWeight.Bold,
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
        border = BorderStroke(1.5.dp, palette.borderColor),
        solidColor = palette.subCardBg,
        gradient = palette.subCardGradient
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionBadgePill(
                    text = "OBJECTIF",
                    accentColor = palette.accentBlue,
                    bodyFontFamily = titleFontFamily,
                    icon = Icons.Rounded.CheckCircle
                )
                if (totalGoals > 1) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFFFBBF24))
                            .clickable(onClick = onNextGoal)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "${goalIndex + 1}/$totalGoals →",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = bodyFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF141414),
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
    val playClick = rememberCustomClickSound("clic_cockpit")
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
                            TextButton(
                                onClick = {
                                    playClick()
                                    cityInput = c
                                }
                            ) {
                                Text(c, fontFamily = bodyFontFamily, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        quickCities.drop(3).forEach { c ->
                            TextButton(
                                onClick = {
                                    playClick()
                                    cityInput = c
                                }
                            ) {
                                Text(c, fontFamily = bodyFontFamily, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        playClick()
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
                TextButton(
                    onClick = {
                        playClick()
                        showCityDialog = false
                    }
                ) {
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
                            playClick()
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
                            playClick()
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
        border = BorderStroke(1.5.dp, palette.borderColor),
        solidColor = palette.subCardBg,
        gradient = palette.subCardGradient
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionBadgePill(
                    text = "2 MÉTÉO",
                    accentColor = palette.accentBlue,
                    bodyFontFamily = titleFontFamily,
                    icon = Icons.Rounded.Info
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(palette.deepSubCardBg)
                        .clickable(onClick = onEditCity2)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "Ville 2",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = bodyFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary,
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
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, palette.dividerColor),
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
                                color = palette.accentRed,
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
        border = BorderStroke(1.5.dp, palette.borderColor),
        solidColor = palette.subCardBg,
        gradient = palette.subCardGradient
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionBadgePill(
                    text = "MÉTÉO SEMAINE • $locationLabel",
                    accentColor = palette.accentBlue,
                    bodyFontFamily = titleFontFamily,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "7 j",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = bodyFontFamily,
                    fontWeight = FontWeight.Bold,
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
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, palette.dividerColor),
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
                                    fontWeight = FontWeight.Bold,
                                    color = palette.accentRed,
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
    val context = LocalContext.current
    val fastingState = remember(context) { loadFastingState(context) }
    val todayFastingLabel = remember(fastingState) {
        computeTodayFastingSummary(fastingState, System.currentTimeMillis())
    }
    val todayShortDate = remember {
        val now = LocalDate.now()
        String.format(Locale.FRANCE, "%02d/%02d", now.dayOfMonth, now.monthValue)
    }

    val sleepMetrics = buildList {
        if (health.sleepHours.isNotBlank()) {
            val formattedSleep = formatSleepHoursMinutes(health.sleepHours)
            val sleepText = if (health.sleepScore.isNotBlank()) {
                "$formattedSleep • score ${health.sleepScore}"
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
            add(HealthMetricEntry("Endurance", health.enduranceScore, health.enduranceScoreDate))
        }
        if (health.hillScore.isNotBlank()) {
            add(HealthMetricEntry("Montée", health.hillScore, health.hillScoreDate))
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
            add(HealthMetricEntry("Étages", health.floorsClimbed, health.floorsDate))
        }
        if (health.caloriesKcal.isNotBlank()) {
            add(HealthMetricEntry("Dépense", "${health.caloriesKcal} kcal", health.caloriesDate))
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
                label = "Écart cible",
                value = targetDiffText,
                dateLabel = health.nutritionDate.ifBlank { targetDateLabel }
            )
        )
        add(
            HealthMetricEntry(
                label = "Jeûne du jour",
                value = todayFastingLabel,
                dateLabel = todayShortDate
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
    val nutritionGroup = HealthBlockGroup("nutrition", "COMPOSITION & NUTRITION", palette.accentGreen, Icons.Rounded.CheckCircle, bodyAndNutritionMetrics)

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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionBadgePill(
                    text = "Santé & Biométrie",
                    accentColor = palette.accentRed,
                    bodyFontFamily = titleFontFamily,
                    icon = Icons.Rounded.Favorite,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = health.date.ifBlank { "Dernier relevé" },
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = bodyFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFFFFBF2),
                    maxLines = 1,
                    softWrap = false
                )
                Spacer(Modifier.width(8.dp))
                HeaderAppAvatar(
                    palette = palette,
                    modifier = Modifier.size(32.dp)
                )
            }

            if (!hasAnyHealthBlock) {
                StyledSurfaceCard(
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, palette.borderColor),
                    solidColor = palette.subCardBg,
                    gradient = palette.subCardGradient
                ) {
                    Text(
                        text = "Aucune donnée santé",
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        fontFamily = bodyFontFamily,
                        color = palette.textMuted
                    )
                }
            } else {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val stackMain = maxWidth < 680.dp

                    if (stackMain) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            leftGroups.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Max),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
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
                                verticalArrangement = Arrangement.spacedBy(10.dp)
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
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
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
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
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
        border = BorderStroke(1.5.dp, palette.borderColor),
        solidColor = palette.subCardBg,
        gradient = palette.subCardGradient
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SectionBadgePill(
                text = group.title,
                accentColor = group.accentColor,
                bodyFontFamily = titleFontFamily,
                icon = group.icon
            )

            group.items.forEachIndexed { index, entry ->
                if (index > 0) {
                    HorizontalDivider(color = palette.dividerColor)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(0.95f),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Text(
                            text = entry.label,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = bodyFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.textSecondary,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!entry.isMealRow && entry.dateLabel.isNotBlank()) {
                            Text(
                                text = entry.dateLabel,
                                fontSize = 10.sp,
                                fontFamily = bodyFontFamily,
                                color = palette.textMuted,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    Spacer(Modifier.width(8.dp))

                    Text(
                        text = entry.value,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = bodyFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1.15f, fill = false)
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
                border = BorderStroke(1.5.dp, palette.borderColor),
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
                        verticalArrangement = Arrangement.spacedBy(4.dp)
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
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(Color(0xFFFBBF24))
                                    .padding(horizontal = 9.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = discipline.badgeValue,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = bodyFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF141414),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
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
                                title = latest.title,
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
        border = BorderStroke(1.5.dp, palette.borderColor),
        solidColor = palette.subCardBg,
        gradient = palette.subCardGradient
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SectionBadgePill(
                text = "Dernière Activité",
                accentColor = palette.accentBlue,
                bodyFontFamily = titleFontFamily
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
                    fontWeight = FontWeight.Bold,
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
                            fontWeight = FontWeight.Bold,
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
                            title = latest.title,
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
        border = BorderStroke(1.5.dp, palette.borderColor),
        solidColor = palette.subCardBg,
        gradient = palette.subCardGradient
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SectionBadgePill(
                text = "Suivi par période",
                accentColor = palette.accentBlue,
                bodyFontFamily = titleFontFamily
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
                                fontWeight = FontWeight.Bold,
                                color = palette.accentRed,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Text(
                            text = total.primaryValue,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = bodyFontFamily,
                            fontWeight = FontWeight.Bold,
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

private data class MuscleLayersRes(
    @DrawableRes val baseResId: Int,
    @DrawableRes val secondaryResIds: List<Int>,
    @DrawableRes val primaryResIds: List<Int>
)

private val muscleCanonicalAliases: List<Pair<String, List<String>>> = listOf(
    "pectoraux" to listOf("pector", "pec", "poitrine"),
    "dorsaux" to listOf("dorsal", "dos", "grand dorsal", "rhomboid"),
    "trapezes" to listOf("trapez"),
    "deltoides" to listOf("deltoid", "epaule"),
    "biceps" to listOf("bicep"),
    "triceps" to listOf("tricep"),
    "avant_bras" to listOf("avant-bras", "avant bras"),
    "abdominaux" to listOf("abdo", "grand droit", "core", "gainage"),
    "obliques" to listOf("oblique"),
    "lombaires" to listOf("lombair", "bas du dos"),
    "quadriceps" to listOf("quadri", "cuisse"),
    "ischios" to listOf("ischio"),
    "fessiers" to listOf("fessier", "glute"),
    "mollets" to listOf("mollet", "tibia")
)

private fun normalizeMuscleStr(input: String): String =
    Normalizer.normalize(input.lowercase(Locale.FRANCE), Normalizer.Form.NFD)
        .replace("\\p{Mn}+".toRegex(), "")

private fun extractOrderedMuscleKeys(rawList: String): List<String> {
    if (rawList.isBlank()) return emptyList()
    val norm = normalizeMuscleStr(rawList)
    val tokens = norm.split(",", ";", "/", "|", "\n")
    val found = mutableListOf<String>()

    for (token in tokens) {
        val cleanToken = token.trim()
        if (cleanToken.isBlank()) continue
        for ((canonicalKey, aliases) in muscleCanonicalAliases) {
            if (aliases.any { cleanToken.contains(it) } && canonicalKey !in found) {
                found.add(canonicalKey)
            }
        }
    }
    return found
}

private fun findDrawableId(context: Context, vararg names: String): Int {
    for (name in names) {
        val id = context.resources.getIdentifier(name, "drawable", context.packageName)
        if (id != 0) return id
    }
    return 0
}

private fun resolveMuscleLayers(
    context: Context,
    primaryMuscles: String,
    secondaryMuscles: String
): MuscleLayersRes {
    val baseResId = findDrawableId(
        context,
        "carte_musculaire_base",
        "carte_musculaire_neutre"
    )

    val primaryKeys = extractOrderedMuscleKeys(primaryMuscles)
    val secondaryKeys = extractOrderedMuscleKeys(secondaryMuscles)
        .filterNot { it in primaryKeys }

    val primaryResIds = primaryKeys.mapNotNull { key ->
        findDrawableId(context, "calque_pri_$key").takeIf { it != 0 }
    }.distinct()

    val secondaryResIds = secondaryKeys.mapNotNull { key ->
        findDrawableId(context, "calque_sec_$key").takeIf { it != 0 }
    }.distinct()

    return MuscleLayersRes(
        baseResId = baseResId,
        secondaryResIds = secondaryResIds,
        primaryResIds = primaryResIds
    )
}

@Composable
private fun MuscleMapCard(
    primaryMuscles: String,
    secondaryMuscles: String,
    palette: CockpitPalette,
    titleFontFamily: FontFamily,
    bodyFontFamily: FontFamily,
    mapHeight: Dp = 265.dp,
    title: String = "",
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val layers = remember(primaryMuscles, secondaryMuscles, title) {
        resolveMuscleLayers(context, primaryMuscles, secondaryMuscles)
    }
    val hasAnyVisual = layers.baseResId != 0 ||
        layers.primaryResIds.isNotEmpty() ||
        layers.secondaryResIds.isNotEmpty()

    StyledSurfaceCard(
        modifier = modifier.fillMaxWidth(),
        border = BorderStroke(1.5.dp, palette.borderColor),
        solidColor = palette.deepSubCardBg,
        gradient = palette.deepSubCardGradient
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            SectionBadgePill(
                text = "Carte musculaire",
                accentColor = palette.accentRed,
                bodyFontFamily = titleFontFamily,
                modifier = Modifier.align(Alignment.Start)
            )

            if (hasAnyVisual) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(mapHeight)
                ) {
                    if (layers.baseResId != 0) {
                        Image(
                            painter = painterResource(id = layers.baseResId),
                            contentDescription = "Silhouette musculaire",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    layers.secondaryResIds.forEach { resId ->
                        Image(
                            painter = painterResource(id = resId),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    layers.primaryResIds.forEach { resId ->
                        Image(
                            painter = painterResource(id = resId),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            } else {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(mapHeight)
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.subCardBg)
                ) {
                    Text(
                        text = "Carte musculaire indisponible",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = bodyFontFamily,
                        color = palette.textMuted
                    )
                }
            }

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
                        text = "Principaux",
                        fontSize = 10.sp,
                        fontFamily = bodyFontFamily,
                        fontWeight = FontWeight.SemiBold,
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
                        text = "Secondaires",
                        fontSize = 10.sp,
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
