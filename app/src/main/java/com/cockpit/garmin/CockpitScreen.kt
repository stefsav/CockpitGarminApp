package com.cockpit.garmin

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.graphics.Paint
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
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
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
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.compose.ui.text.style.TextAlign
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
import com.cockpit.garmin.data.GitHubSecretsUpdater
import com.cockpit.garmin.data.GitHubTokenStore
import com.cockpit.garmin.fasting.FastingForegroundService
import com.cockpit.garmin.fasting.FastingStorage
import com.cockpit.garmin.fasting.FastingWidgetProvider
import com.cockpit.garmin.ui.GitHubGarminSettingsSection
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
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.TextStyle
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

private const val GARMIN_BASE_CALORIES_KCAL = 2148
private const val GARMIN_TRACES_RAW_URL =
    "https://raw.githubusercontent.com/stefsav/CockpitGarminApp/main/garmin_traces.json"
private val ATHLETE_BIRTH_DATE: LocalDate = LocalDate.of(1964, 10, 3)
private const val ATHLETE_GENDER_CODE = "H"

data class MonthlyDistancePoint(val monthIndex: Int, val km: Float)
data class FastingDayRecord(val dayOfMonth: Int, val hours: Float?)

enum class FastingCalendarStatus {
    GREEN_18PLUS,
    ORANGE_12_TO_16,
    AMBER_16_TO_18,
    RED_UNDER_12,
    NONE
}

fun classifyFastingCalendarHours(hours: Float?): FastingCalendarStatus {
    if (hours == null || hours <= 0f) return FastingCalendarStatus.NONE
    return when {
        hours >= 18f -> FastingCalendarStatus.GREEN_18PLUS
        hours >= 16f -> FastingCalendarStatus.AMBER_16_TO_18
        hours >= 12f -> FastingCalendarStatus.ORANGE_12_TO_16
        else -> FastingCalendarStatus.RED_UNDER_12
    }
}

private fun loadManualFastingMonthHours(context: Context, yearMonth: YearMonth): Map<Int, Float> {
    val prefs = context.getSharedPreferences("cockpit_fasting_calendar", Context.MODE_PRIVATE)
    val prefix = String.format(Locale.ROOT, "%04d-%02d-", yearMonth.year, yearMonth.monthValue)
    return buildMap {
        for (day in 1..yearMonth.lengthOfMonth()) {
            val key = prefix + String.format(Locale.ROOT, "%02d", day)
            if (prefs.contains(key)) {
                val h = prefs.getFloat(key, -1f)
                if (h >= 0f) put(day, h)
            }
        }
    }
}

private fun saveManualFastingDayHours(context: Context, yearMonth: YearMonth, day: Int, hours: Float?) {
    val key = String.format(Locale.ROOT, "%04d-%02d-%02d", yearMonth.year, yearMonth.monthValue, day)
    val editor = context.getSharedPreferences("cockpit_fasting_calendar", Context.MODE_PRIVATE).edit()
    if (hours == null) editor.remove(key) else editor.putFloat(key, hours.coerceAtLeast(0f))
    editor.apply()
}

private fun computeMonthlyDistancesByGroup(
    activities: List<ActivityItem>,
    group: String,
    year: Int
): List<MonthlyDistancePoint> {
    val totals = FloatArray(12) { 0f }
    for (act in activities) {
        if (disciplineGroupKey(act.eventType, act.title) != group) continue
        val date = parseFlexibleLocalDate(act.date) ?: continue
        if (date.year != year) continue
        val km = (parseNumberFrench(act.distanceKm) ?: 0.0).toFloat().coerceAtLeast(0f)
        totals[date.monthValue - 1] += km
    }
    return (1..12).map { m -> MonthlyDistancePoint(m, totals[m - 1]) }
}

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
    FastingStageInfo(0.0, 12.0, "0–12H • DIGESTION", "Absorption des nutriments & baisse progressive de l'insuline", "L'organisme termine la digestion du dernier repas et utilise le glucose circulant.", Color(0xFF1D4ED8), Color(0xFFE8F1FE)),
    FastingStageInfo(12.0, 16.0, "12–16H • BRÛLAGE DES GRAISSES", "Oxydation lipidique & bascule métabolique (fenêtre 16:8)", "Les réserves de glycogène diminuent et la lipolyse s'active davantage.", Color(0xFF047857), Color(0xFFE5F7EE)),
    FastingStageInfo(16.0, 18.0, "16–18H • AUTOPHAGIE", "Processus de réparation & renouvellement cellulaire", "Le renouvellement autophagique s'installe progressivement sur cette fenêtre.", Color(0xFFB45309), Color(0xFFFEF3DC)),
    FastingStageInfo(18.0, 24.0, "18–24H • CÉTOSE", "Production soutenue de corps cétoniques", "Les corps cétoniques prennent une part plus importante comme carburant énergétique.", Color(0xFF6D28D9), Color(0xFFF1E9FE)),
    FastingStageInfo(24.0, 48.0, "24–48H • CÉTOSE SIGNIFICATIVE", "Production soutenue de corps cétoniques", "Les réserves de glycogène sont basses ; la faim baisse souvent sur ce palier.", Color(0xFF4338CA), Color(0xFFE0E7FF)),
    FastingStageInfo(48.0, 72.0, "48–72H • CÉTOSE PROLONGÉE", "Recyclage cellulaire soutenu & vigilance électrolytes", "Privilégier l'eau, le sodium/magnésium et un repos actif très léger.", Color(0xFFB91C1C), Color(0xFFFEE2E2)),
    FastingStageInfo(72.0, 999.0, "72H+ • ADAPTATION MÉTABOLIQUE", "Niveau maximal d'adaptation au jeûne long", "Économie d'énergie marquée ; reprise alimentaire progressive recommandée.", Color(0xFF0F766E), Color(0xFFCCFBF1))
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
        FastingPersistedState(isRunning, startRaw, endRaw, targetHours, hist)
    }.getOrDefault(FastingPersistedState(false, null, null, 16, emptyList()))
}

private fun saveFastingState(context: Context, state: FastingPersistedState) {
    runCatching {
        val arr = JSONArray()
        for (rec in state.history.take(15)) {
            arr.put(JSONObject().apply {
                put("start", rec.startEpochMs)
                put("end", rec.endEpochMs)
            })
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

private fun computeFastingMonthRecords(
    context: Context,
    state: FastingPersistedState,
    yearMonth: YearMonth
): List<FastingDayRecord> {
    val zone = ZoneId.systemDefault()
    val manual = loadManualFastingMonthHours(context, yearMonth)
    val computedMax = mutableMapOf<Int, Float>()

    fun addSession(startMs: Long, endMs: Long) {
        if (endMs <= startMs) return
        val startDt = Instant.ofEpochMilli(startMs).atZone(zone).toLocalDate()
        if (YearMonth.from(startDt) == yearMonth) {
            val hours = ((endMs - startMs) / 3_600_000.0).toFloat()
            val prev = computedMax[startDt.dayOfMonth] ?: 0f
            computedMax[startDt.dayOfMonth] = max(prev, hours)
        }
    }

    for (rec in state.history) addSession(rec.startEpochMs, rec.endEpochMs)
    if (state.isRunning && state.startEpochMs != null && state.startEpochMs > 0L) {
        addSession(state.startEpochMs, max(System.currentTimeMillis(), state.startEpochMs))
    }

    return (1..yearMonth.lengthOfMonth()).map { day ->
        FastingDayRecord(day, manual[day] ?: computedMax[day])
    }
}

private data class WeekDayFastingCell(val shortLetter: String, val durationMs: Long)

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

private fun computeTodayFastingSummary(state: FastingPersistedState, nowEpochMs: Long): String {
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

@Composable
private fun AnnualVolumeStatsPage(
    year: Int,
    runMonthlyKm: List<MonthlyDistancePoint>,
    bikeMonthlyKm: List<MonthlyDistancePoint>,
    hikeMonthlyKm: List<MonthlyDistancePoint>,
    palette: CockpitPalette,
    titleFontFamily: FontFamily,
    bodyFontFamily: FontFamily,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Kilomètres annuels $year",
                style = MaterialTheme.typography.titleLarge,
                fontFamily = titleFontFamily,
                color = if (palette.isDark) Color(0xFFFFFBF2) else palette.textPrimary
            )
            TextButton(onClick = onBack) {
                Text("Retour", color = Color(0xFFFBBF24), fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold)
            }
        }
        MonthlyBarChartCard("Run (km)", Color(0xFF2563EB), runMonthlyKm, palette, bodyFontFamily)
        MonthlyBarChartCard("Vélo (km)", Color(0xFF059669), bikeMonthlyKm, palette, bodyFontFamily)
        MonthlyBarChartCard("Randonnée (km)", Color(0xFFD97706), hikeMonthlyKm, palette, bodyFontFamily)
    }
}

@Composable
private fun MonthlyBarChartCard(
    title: String,
    accentColor: Color,
    data: List<MonthlyDistancePoint>,
    palette: CockpitPalette,
    bodyFontFamily: FontFamily
) {
    val labels = listOf("J", "F", "M", "A", "M", "J", "J", "A", "S", "O", "N", "D")
    val values = remember(data) {
        (1..12).map { m -> data.firstOrNull { it.monthIndex == m }?.km?.coerceAtLeast(0f) ?: 0f }
    }
    val total = remember(values) { values.sum() }
    val maxVal = remember(values) { (values.maxOrNull() ?: 1f).coerceAtLeast(1f) }

    StyledSurfaceCard(
        modifier = Modifier.fillMaxWidth(),
        border = BorderStroke(1.5.dp, palette.borderColor),
        solidColor = palette.subCardBg,
        gradient = palette.subCardGradient
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                Text(
                    text = String.format(Locale.FRANCE, "%.1f km", total),
                    style = MaterialTheme.typography.titleSmall,
                    fontFamily = bodyFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    color = accentColor
                )
            }
            Canvas(modifier = Modifier.fillMaxWidth().height(150.dp)) {
                val slotW = size.width / 12f
                val barW = slotW * 0.58f
                val bottomPad = 14.dp.toPx()
                val chartH = (size.height - bottomPad).coerceAtLeast(1f)
                drawLine(Color.Gray.copy(alpha = 0.35f), Offset(0f, chartH), Offset(size.width, chartH), 1.dp.toPx())
                values.forEachIndexed { i, km ->
                    val h = chartH * (km / maxVal).coerceIn(0f, 1f)
                    val left = i * slotW + (slotW - barW) / 2f
                    drawRoundRect(
                        color = accentColor,
                        topLeft = Offset(left, chartH - h),
                        size = Size(barW, h.coerceAtLeast(if (km > 0f) 4.dp.toPx() else 0f)),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth()) {
                labels.forEach { l ->
                    Text(l, modifier = Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, color = palette.textMuted)
                }
            }
        }
    }
}

@Composable
private fun FastingCalendarPage(
    yearMonth: YearMonth,
    records: List<FastingDayRecord>,
    palette: CockpitPalette,
    titleFontFamily: FontFamily,
    bodyFontFamily: FontFamily,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectDay: (Int) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val firstDayOfWeek = remember(yearMonth) { (yearMonth.atDay(1).dayOfWeek.value - 1) % 7 }
    val daysInMonth = remember(yearMonth) { yearMonth.lengthOfMonth() }
    val byDay = remember(records) { records.associateBy { it.dayOfMonth } }
    val greenCount = records.count { classifyFastingCalendarHours(it.hours) == FastingCalendarStatus.GREEN_18PLUS }
    val orangeCount = records.count { classifyFastingCalendarHours(it.hours) == FastingCalendarStatus.ORANGE_12_TO_16 }
    val redCount = records.count { classifyFastingCalendarHours(it.hours) == FastingCalendarStatus.RED_UNDER_12 }

    StyledSurfaceCard(
        modifier = modifier.fillMaxWidth(),
        border = BorderStroke(1.5.dp, palette.borderColor),
        solidColor = palette.subCardBg,
        gradient = palette.subCardGradient
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                val monthLabel = yearMonth.month.getDisplayName(TextStyle.FULL, Locale.FRANCE).replaceFirstChar { it.uppercase() }
                Text("Jeûnes • $monthLabel ${yearMonth.year}", style = MaterialTheme.typography.titleMedium, fontFamily = titleFontFamily, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                TextButton(onClick = onBack) { Text("Retour", color = palette.accentRed, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold) }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onPreviousMonth) { Text("◀", color = palette.textPrimary) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LegendBadge(Color(0xFF16A34A), "≥18h ($greenCount)", bodyFontFamily, palette)
                    LegendBadge(Color(0xFFF59E0B), "12–16h ($orangeCount)", bodyFontFamily, palette)
                    LegendBadge(Color(0xFFDC2626), "<12h ($redCount)", bodyFontFamily, palette)
                }
                IconButton(onClick = onNextMonth) { Text("▶", color = palette.textPrimary) }
            }
            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("Lun", "Mar", "Mer", "Jeu", "Ven", "Sam", "Dim").forEach { d ->
                    Text(d, modifier = Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, color = palette.textMuted)
                }
            }
            val rows = (firstDayOfWeek + daysInMonth + 6) / 7
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (row in 0 until rows) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (col in 0 until 7) {
                            val dayNum = row * 7 + col - firstDayOfWeek + 1
                            if (dayNum !in 1..daysInMonth) {
                                Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                            } else {
                                val hours = byDay[dayNum]?.hours
                                val status = classifyFastingCalendarHours(hours)
                                val bg = when (status) {
                                    FastingCalendarStatus.GREEN_18PLUS -> Color(0xFF16A34A)
                                    FastingCalendarStatus.ORANGE_12_TO_16 -> Color(0xFFF59E0B)
                                    FastingCalendarStatus.AMBER_16_TO_18 -> Color(0xFF84CC16)
                                    FastingCalendarStatus.RED_UNDER_12 -> Color(0xFFDC2626)
                                    FastingCalendarStatus.NONE -> Color(0xFF3F3F46)
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(bg.copy(alpha = if (status == FastingCalendarStatus.NONE) 0.35f else 0.92f))
                                        .clickable { onSelectDay(dayNum) }
                                        .padding(2.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(dayNum.toString(), color = Color.White, style = MaterialTheme.typography.bodySmall, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold)
                                        if (hours != null) {
                                            Text(String.format(Locale.FRANCE, "%.0fh", hours), color = Color.White, style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily)
                                        }
                                    }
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
private fun LegendBadge(color: Color, label: String, bodyFontFamily: FontFamily, palette: CockpitPalette) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, color = palette.textPrimary)
    }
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

private fun getMedalCropShape(context: Context, raceId: String): MedalCropShape {
    if (raceId.isBlank()) return MedalCropShape.CIRCLE
    val prefs = context.getSharedPreferences("cockpit_medal_rotations", Context.MODE_PRIVATE)
    return when (prefs.getString("crop_shape_$raceId", MedalCropShape.CIRCLE.name)) {
        MedalCropShape.SQUARE.name -> MedalCropShape.SQUARE
        else -> MedalCropShape.CIRCLE
    }
}

private fun setMedalCropShape(context: Context, raceId: String, shape: MedalCropShape) {
    if (raceId.isBlank()) return
    context.getSharedPreferences("cockpit_medal_rotations", Context.MODE_PRIVATE)
        .edit()
        .putString("crop_shape_$raceId", shape.name)
        .apply()
}

enum class MedalCropShape { CIRCLE, SQUARE }

@Composable
fun MedalCropEditor(
    bitmap: Bitmap,
    shape: MedalCropShape,
    rotationDeg: Int,
    onShapeChange: (MedalCropShape) -> Unit,
    onRotate90: () -> Unit,
    onConfirmCrop: (Bitmap, MedalCropShape) -> Unit,
    modifier: Modifier = Modifier
) {
    var scale by remember(bitmap, shape) { mutableFloatStateOf(1f) }
    var offset by remember(bitmap, shape) { mutableStateOf(Offset.Zero) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = shape == MedalCropShape.CIRCLE,
                onClick = { onShapeChange(MedalCropShape.CIRCLE) },
                label = { Text("Rond") }
            )
            FilterChip(
                selected = shape == MedalCropShape.SQUARE,
                onClick = { onShapeChange(MedalCropShape.SQUARE) },
                label = { Text("Carré") }
            )
            TextButton(onClick = {
                scale = 1f
                offset = Offset.Zero
                onRotate90()
            }) { Text("↻ 90°") }
            TextButton(onClick = {
                scale = 1f
                offset = Offset.Zero
            }) { Text("Reset") }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF1A0A0C))
                .pointerInput(bitmap, shape) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        scale = (scale * zoom).coerceIn(1f, 3.5f)
                        offset += pan
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Cadrage médaille",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        rotationZ = rotationDeg.toFloat()
                        scaleX = scale
                        scaleY = scale
                        translationX = offset.x
                        translationY = offset.y
                    }
            )

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        compositingStrategy = CompositingStrategy.Offscreen
                    }
            ) {
                val guideSize = size.minDimension * 0.82f
                val left = (size.width - guideSize) / 2f
                val top = (size.height - guideSize) / 2f

                drawRect(Color(0xAA000000))
                if (shape == MedalCropShape.CIRCLE) {
                    drawCircle(
                        color = Color.Transparent,
                        radius = guideSize / 2f,
                        center = center,
                        blendMode = BlendMode.Clear
                    )
                    drawCircle(
                        color = Color(0xFFFBBF24),
                        radius = guideSize / 2f,
                        center = center,
                        style = Stroke(width = 3.dp.toPx())
                    )
                } else {
                    drawRoundRect(
                        color = Color.Transparent,
                        topLeft = Offset(left, top),
                        size = Size(guideSize, guideSize),
                        cornerRadius = CornerRadius(12.dp.toPx()),
                        blendMode = BlendMode.Clear
                    )
                    drawRoundRect(
                        color = Color(0xFFFBBF24),
                        topLeft = Offset(left, top),
                        size = Size(guideSize, guideSize),
                        cornerRadius = CornerRadius(12.dp.toPx()),
                        style = Stroke(width = 3.dp.toPx())
                    )
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Zoom ${"%.1f".format(scale)}x", modifier = Modifier.width(84.dp))
            Slider(
                value = scale,
                onValueChange = { scale = it },
                valueRange = 1f..3.5f
            )
        }

        Button(
            onClick = {
                val cropped = renderMedalBitmap(bitmap, shape, rotationDeg, scale, offset)
                onConfirmCrop(cropped, shape)
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Valider le cadrage") }
    }
}

private fun renderMedalBitmap(
    source: Bitmap,
    shape: MedalCropShape,
    rotationDeg: Int,
    scale: Float,
    panOffset: Offset,
    outSize: Int = 512
): Bitmap {
    val normRot = ((rotationDeg % 360) + 360) % 360
    val rotated = if (normRot == 0) {
        source
    } else {
        val matrix = Matrix().apply { postRotate(normRot.toFloat()) }
        Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
    }

    val output = Bitmap.createBitmap(outSize, outSize, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(output)
    val cx = outSize / 2f
    val cy = outSize / 2f
    val guideSize = outSize * 0.82f

    canvas.save()
    val clipPath = android.graphics.Path()
    if (shape == MedalCropShape.CIRCLE) {
        clipPath.addOval(
            cx - guideSize / 2f,
            cy - guideSize / 2f,
            cx + guideSize / 2f,
            cy + guideSize / 2f,
            android.graphics.Path.Direction.CW
        )
    } else {
        val radius = outSize * 0.04f
        clipPath.addRoundRect(
            cx - guideSize / 2f,
            cy - guideSize / 2f,
            cx + guideSize / 2f,
            cy + guideSize / 2f,
            radius,
            radius,
            android.graphics.Path.Direction.CW
        )
    }
    canvas.clipPath(clipPath)

    val fitScale = minOf(outSize.toFloat() / rotated.width, outSize.toFloat() / rotated.height)
    val drawW = rotated.width * fitScale * scale
    val drawH = rotated.height * fitScale * scale
    val factor = outSize.toFloat() / 360f
    val left = cx - drawW / 2f + panOffset.x * factor
    val top = cy - drawH / 2f + panOffset.y * factor

    val dst = android.graphics.RectF(left, top, left + drawW, top + drawH)
    canvas.drawBitmap(
        rotated,
        null,
        dst,
        Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
    )
    canvas.restore()

    if (rotated !== source) {
        rotated.recycle()
    }
    return output
}

private data class TracePoint(val lat: Double, val lon: Double)

private data class DisciplineTraceData(
    val activityId: String,
    val name: String,
    val startTimeLocal: String,
    val distanceKm: Double,
    val elevationGainM: Int,
    val points: List<TracePoint>
)

private data class LoadedMapTile(val tx: Int, val ty: Int, val bitmap: ImageBitmap)

private data class MapOverlayBundle(
    val zoom: Int,
    val originWorldX: Double,
    val originWorldY: Double,
    val spanWorldX: Double,
    val spanWorldY: Double,
    val tiles: List<LoadedMapTile>
)

private data class MoonPhaseInfo(val emoji: String, val label: String, val illuminationPct: Int)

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
    val seasonEndYear = if (raceDate.monthValue >= 9) raceDate.year + 1 else raceDate.year
    val seasonAge = seasonEndYear - birthDate.year
    val code = when {
        seasonAge < 35 -> "SEN"
        seasonAge >= 90 -> "M11"
        else -> "M${(seasonAge - 35) / 5}"
    }
    return "$code$genderCode"
}

private fun formatCategoryAndRankLabel(raceDateRaw: String, categoryRank: String?): String {
    val category = computeMasterCategoryForRaceDate(raceDateRaw)
    val cleanRank = categoryRank?.trim().orEmpty()
    return if (cleanRank.isNotEmpty()) "Cat . $category : $cleanRank" else "Cat . $category"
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
    val byTitleDate = mutableMapOf<String, OfficialRace>()
    for (race in existingRaces) {
        val key = "${race.name.trim().lowercase(Locale.FRANCE)}|${race.dateLabel.trim().lowercase(Locale.FRANCE)}"
        byTitleDate.putIfAbsent(key, race)
    }

    for (act in garminRaces) {
        val titleDateKey = "${act.title.trim().lowercase(Locale.FRANCE)}|${act.date.trim().lowercase(Locale.FRANCE)}"
        val matched = byTitleDate[titleDateKey]
        val distanceFormatted = act.distanceKm
            .trim()
            .takeIf { it.isNotBlank() && it != "0,00" && it != "0.00" }
            ?.let { if (it.endsWith("km")) it else "$it km" }
            .orEmpty()

        val cleanPace = act.pace.trim().removeSuffix("/km").trim()
        val cleanKcal = act.caloriesKcal.trim()
            .takeIf { it.isNotBlank() && it != "0" }
            ?.let { if (it.endsWith("kcal", ignoreCase = true)) it else "$it kcal" }

        val timeInfo = listOfNotNull(
            act.durationSec.trim().takeIf { it.isNotBlank() },
            cleanPace.takeIf { it.isNotBlank() }?.let { "$it/km" },
            cleanKcal
        ).joinToString(" • ")

        if (matched != null) {
            val hasKcalAlready = matched.targetTime.contains("kcal", ignoreCase = true)
            val mergedTargetTime = when {
                matched.targetTime.isBlank() -> timeInfo
                timeInfo.isNotBlank() && !hasKcalAlready -> timeInfo
                else -> matched.targetTime
            }
            val updated = matched.copy(
                name = matched.name.ifBlank { act.title },
                dateLabel = matched.dateLabel.ifBlank { act.date },
                distanceLabel = matched.distanceLabel.ifBlank { distanceFormatted },
                targetTime = mergedTargetTime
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
            byTitleDate.putIfAbsent(titleDateKey, created)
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
    return MoonPhaseInfo(emoji, label, illumination)
}

@FontRes
private fun resolveTitleFontRes(context: Context): Int {
    for (name in listOf("ma_police", "leander", "title_font")) {
        val id = context.resources.getIdentifier(name, "font", context.packageName)
        if (id != 0) return id
    }
    return 0
}

@FontRes
private fun resolveBodyFontRes(context: Context): Int {
    for (name in listOf("ma_police", "leander", "body_font")) {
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
        if (resId != 0) FontFamily(Font(resId)) else FontFamily.SansSerif
    }
}

@Composable
private fun rememberBodyFontFamily(): FontFamily {
    val context = LocalContext.current
    return remember {
        val resId = resolveBodyFontRes(context)
        if (resId != 0) FontFamily(Font(resId)) else FontFamily.SansSerif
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
        screenGradient = Brush.linearGradient(listOf(Color(0xFF240B0E), Color(0xFF180C10), Color(0xFF1F120C))),
        cardBg = Color(0xFF2B1115),
        cardGradient = Brush.linearGradient(listOf(Color(0xFF331318), Color(0xFF261217), Color(0xFF2E1810))),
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
        screenGradient = Brush.linearGradient(listOf(Color(0xFFFDF6EA), Color(0xFFF8EFE0), Color(0xFFFDF2E2))),
        cardBg = Color(0xFF991B1B),
        cardGradient = Brush.linearGradient(listOf(Color(0xFFA81D1D), Color(0xFF8E1919))),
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
                goalsArr.put(JSONObject().apply {
                    put("title", g.title)
                    put("countdown", g.countdown)
                    put("dateTime", g.dateTime)
                    put("location", g.location)
                    put("description", g.description)
                })
            }
            existing.put("agenda", JSONObject().apply {
                put("dateLabel", agenda.dateLabel)
                put("nameDay", agenda.nameDay)
                put("schoolHolidays", agenda.schoolHolidays)
                put("goals", goalsArr)
            })
        }

        fun encodeWeather(block: WeatherLocationBlock): JSONObject {
            val slotsArr = JSONArray()
            for (s in block.slots) {
                slotsArr.put(JSONObject().apply {
                    put("hour", s.hour)
                    put("condition", s.condition)
                    put("tempC", s.tempC)
                    put("rainPct", s.rainPct)
                })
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
            return@runCatching CachedAgendaWeather(AgendaContext(), WeatherLocationBlock(), WeatherLocationBlock())
        }
        val root = JSONObject(f.readText())
        val agObj = root.optJSONObject("agenda")
        val goals = buildList {
            val arr = agObj?.optJSONArray("goals")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val go = arr.optJSONObject(i) ?: continue
                    add(RaceGoal(
                        title = go.optString("title", ""),
                        countdown = go.optString("countdown", ""),
                        dateTime = go.optString("dateTime", ""),
                        location = go.optString("location", ""),
                        description = go.optString("description", "")
                    ))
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
                        add(WeatherSlot(
                            hour = so.optString("hour", ""),
                            condition = so.optString("condition", ""),
                            tempC = so.optString("tempC", ""),
                            rainPct = so.optString("rainPct", "")
                        ))
                    }
                }
            }
            return WeatherLocationBlock(city = obj.optString("city", ""), slots = slots)
        }
        CachedAgendaWeather(agenda, decodeWeather(root.optJSONObject("weatherLeft")), decodeWeather(root.optJSONObject("weatherRight")))
    }.getOrDefault(CachedAgendaWeather(AgendaContext(), WeatherLocationBlock(), WeatherLocationBlock()))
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
        colors = CardDefaults.cardColors(containerColor = if (gradient != null) Color.Transparent else solidColor)
    ) {
        if (gradient != null) {
            Box(modifier = Modifier.fillMaxSize().background(gradient)) { content() }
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
                Icon(icon, contentDescription = null, tint = Color(0xFF141414), modifier = Modifier.size(13.dp))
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

    drawCircle(color = Color.Black.copy(alpha = 0.14f), radius = dialRadius, center = center + Offset(0f, 3.dp.toPx()))
    drawCircle(brush = Brush.radialGradient(listOf(creamLight, creamWarm), center, dialRadius), radius = dialRadius, center = center)
    drawCircle(color = goldBorder, radius = dialRadius * 0.95f, center = center, style = Stroke(width = 3.dp.toPx()))
    drawCircle(color = inkColor, radius = dialRadius, center = center, style = Stroke(width = 2.dp.toPx()))

    val bandOuterR = dialRadius * 0.72f
    val bandInnerR = dialRadius * 0.42f
    val bandMidR = (bandOuterR + bandInnerR) * 0.5f
    val bandStrokeW = bandOuterR - bandInnerR
    val bandTopLeft = Offset(center.x - bandMidR, center.y - bandMidR)
    val bandSize = Size(bandMidR * 2f, bandMidR * 2f)

    data class StageArcSpec(val startH: Double, val endH: Double, val color: Color)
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
        drawArc(arc.color.copy(alpha = 0.85f), composeStartDeg, sweep, false, bandTopLeft, bandSize, style = Stroke(width = bandStrokeW, cap = StrokeCap.Butt))
    }

    drawCircle(inkColor, bandOuterR, center, style = Stroke(width = 1.4.dp.toPx()))
    drawCircle(inkColor, bandInnerR, center, style = Stroke(width = 1.4.dp.toPx()))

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
        val tickLen = when { isMajorHour -> dialRadius * 0.085f; isHour -> dialRadius * 0.055f; else -> dialRadius * 0.03f }
        val tickWidth = when { isMajorHour -> 2.dp.toPx(); isHour -> 1.4.dp.toPx(); else -> 1.dp.toPx() }
        val tickColor = if (isMajorHour) Color(0xFFB91C1C) else inkColor.copy(alpha = 0.72f)
        drawLine(tickColor, Offset(center.x + cosA * (tickOuterR - tickLen), center.y + sinA * (tickOuterR - tickLen)), Offset(center.x + cosA * tickOuterR, center.y + sinA * tickOuterR), tickWidth, StrokeCap.Round)
    }

    drawIntoCanvas { canvas ->
        val native = canvas.nativeCanvas
        val majorHours = if (maxScaleHours <= 24.0) listOf(0, 4, 8, 12, 16, 20, 24) else {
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
            native.drawText("${hVal}h", tx, ty, if (hVal == 0 || hVal == 16 || hVal == 24) highlightHourPaint else hourPaint)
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

private fun DrawScope.drawCompassFastingNeedle(center: Offset, radius: Float, angleDegrees: Float) {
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
        val outlinePath = Path().apply {
            moveTo(tip.x, tip.y); lineTo(right.x, right.y); lineTo(tail.x, tail.y); lineTo(left.x, left.y); close()
        }
        drawPath(outlinePath, colorBurgundyDark)
        drawPath(Path().apply { moveTo(tip.x, tip.y); lineTo(center.x, center.y); lineTo(tail.x, tail.y); lineTo(left.x, left.y); close() }, brush = Brush.verticalGradient(listOf(colorGoldLight, colorGoldMain), tip.y, tail.y))
        drawPath(Path().apply { moveTo(tip.x, tip.y); lineTo(right.x, right.y); lineTo(tail.x, tail.y); lineTo(center.x, center.y); close() }, brush = Brush.verticalGradient(listOf(colorBurgundyLight, colorBurgundyDark), tip.y, tail.y))
        drawLine(colorCream.copy(alpha = 0.78f), Offset(center.x, tip.y + 4.dp.toPx()), Offset(center.x, tail.y - 4.dp.toPx()), 1.2.dp.toPx())
        drawPath(outlinePath, colorInk, style = Stroke(width = borderStroke))
        drawCircle(colorGoldMain, halfWidth * 0.45f, tail)
        drawCircle(colorInk, halfWidth * 0.45f, tail, style = Stroke(width = 1.6.dp.toPx()))
    }
    val hubOuterRadius = (radius * 0.085f).coerceIn(8.dp.toPx(), 16.dp.toPx())
    drawCircle(colorInk, hubOuterRadius, center)
    drawCircle(brush = Brush.radialGradient(listOf(colorGoldLight, colorGoldMain), center - Offset(hubOuterRadius * 0.25f, hubOuterRadius * 0.25f), hubOuterRadius * 1.1f), radius = hubOuterRadius - borderStroke, center = center)
    drawCircle(colorBurgundyDark, hubOuterRadius * 0.36f, center)
    drawCircle(colorCream, hubOuterRadius * 0.14f, center - Offset(hubOuterRadius * 0.12f, hubOuterRadius * 0.12f))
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
    val plannedEndMs = remember(startEpochMs, targetHours) { computePlannedEndEpochMs(startEpochMs, targetHours) }
    val plannedEndClock = remember(plannedEndMs) { if (plannedEndMs != null) formatEpochHourMinute(plannedEndMs) else "--:--" }
    val plannedEndDate = remember(plannedEndMs) { if (plannedEndMs != null) formatEpochShortDayDate(plannedEndMs) else "" }

    StyledSurfaceCard(modifier = modifier.fillMaxWidth(), border = BorderStroke(1.5.dp, palette.borderColor), solidColor = palette.subCardBg, gradient = palette.subCardGradient) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("COMPTE-TOUR • PALIERS DU JEÛNE", style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, fontWeight = FontWeight.ExtraBold, color = palette.accentRed)
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().height(275.dp)) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.5f
                    val dialRadius = min(size.width, size.height) * 0.46f
                    drawFastingDialFaceCanvas(Offset(cx, cy), dialRadius, zeroHourAngleDeg, totalSweepDeg, maxScaleHours, plannedEndClock, plannedEndDate, "${targetHours}h")
                    drawCompassFastingNeedle(Offset(cx, cy), dialRadius, needleRotationDeg)
                }
            }
            StyledSurfaceCard(modifier = Modifier.fillMaxWidth(), border = BorderStroke(1.5.dp, if (hasActiveStage) currentStage.accentColor else palette.borderColor), solidColor = if (hasActiveStage) currentStage.panelTint else palette.deepSubCardBg, gradient = null) {
                if (hasActiveStage) {
                    Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(currentStage.title, style = MaterialTheme.typography.bodySmall, fontFamily = bodyFontFamily, fontWeight = FontWeight.ExtraBold, color = currentStage.accentColor)
                        Text(currentStage.subtitle, style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                        Text(currentStage.detail, style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, color = palette.textMuted)
                    }
                } else {
                    Text("Aucun stade en cours — appuie sur Démarrer pour lancer le suivi.", style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, color = palette.textMuted, modifier = Modifier.fillMaxWidth().padding(10.dp))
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
    onOpenCalendar: () -> Unit,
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
    val elapsedMs = when {
        fastingState.isRunning && activeStartMs != null -> max(0L, nowEpochMs - activeStartMs)
        activeStartMs != null && lastEndMs != null && lastEndMs >= activeStartMs -> lastEndMs - activeStartMs
        else -> 0L
    }
    val elapsedHours = elapsedMs / 3_600_000.0
    val currentStage = FASTING_STAGES.lastOrNull { elapsedHours >= it.startHours } ?: FASTING_STAGES.first()
    val weekDayCells = remember(fastingState, nowEpochMs) { computeAlignedWeekDayCells(fastingState, nowEpochMs) }
    val weekTotalMs = remember(weekDayCells) { weekDayCells.sumOf { it.durationMs } }
    val activeDays = weekDayCells.filter { it.durationMs > 0L }
    val avgMs = if (activeDays.isNotEmpty()) weekTotalMs / activeDays.size else 0L
    val prevWeekDayCells = remember(fastingState, nowEpochMs) { computeAlignedWeekDayCells(fastingState, nowEpochMs, -1) }
    val prevWeekTotalMs = remember(prevWeekDayCells) { prevWeekDayCells.sumOf { it.durationMs } }
    val prevActiveDays = prevWeekDayCells.filter { it.durationMs > 0L }
    val prevAvgMs = if (prevActiveDays.isNotEmpty()) prevWeekTotalMs / prevActiveDays.size else 0L
    val twoWeeksTotalMs = weekTotalMs + prevWeekTotalMs

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StyledSurfaceCard(modifier = Modifier.fillMaxWidth(), border = BorderStroke(1.5.dp, palette.borderColor), solidColor = palette.cardBg, gradient = palette.cardGradient) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    SectionBadgePill("SUIVI JEÛNE INTERMITTENT", palette.accentGreen, titleFontFamily, Icons.Rounded.Favorite)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.clip(RoundedCornerShape(50)).background(Color(0xFFFBBF24)).clickable { playClick(); onOpenCalendar() }.padding(horizontal = 9.dp, vertical = 3.dp)) {
                            Text("Calendrier", style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, fontWeight = FontWeight.ExtraBold, color = Color(0xFF141414))
                        }
                        Box(modifier = Modifier.clip(RoundedCornerShape(50)).background(if (fastingState.isRunning) Color(0xFFFBBF24) else palette.subCardBg).padding(horizontal = 9.dp, vertical = 3.dp)) {
                            Text(if (fastingState.isRunning) "En cours" else "Terminé / Prêt", style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                        }
                    }
                }
                FlowRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(14, 16, 18, 20, 24, 48, 72).forEach { hoursOption ->
                        val selected = fastingState.targetHours == hoursOption
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.clip(RoundedCornerShape(50)).background(if (selected) Color(0xFFFBBF24) else palette.subCardBg).clickable {
                                playClick()
                                val updated = fastingState.copy(targetHours = hoursOption)
                                fastingState = updated
                                saveFastingState(context, updated)
                            }.padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("${hoursOption}h", style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, fontWeight = FontWeight.ExtraBold, color = palette.textPrimary)
                        }
                    }
                }
                FastingTachometerGauge(elapsedHours, fastingState.targetHours, fastingState.startEpochMs, elapsedMs, currentStage, palette, bodyFontFamily)
                StyledSurfaceCard(modifier = Modifier.fillMaxWidth(), border = BorderStroke(1.dp, palette.borderColor), solidColor = palette.subCardBg, gradient = palette.subCardGradient) {
                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Heure de début", style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, color = palette.textMuted)
                                Text(formatEpochDateTimeFr(fastingState.startEpochMs), style = MaterialTheme.typography.bodyMedium, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                            }
                            Button(onClick = {
                                playClick()
                                val now = System.currentTimeMillis()
                                nowEpochMs = now
                                val updated = fastingState.copy(isRunning = true, startEpochMs = now)
                                fastingState = updated
                                saveFastingState(context, updated)
                                FastingForegroundService.startFasting(context, now)
                            }, shape = RoundedCornerShape(50), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFBBF24), contentColor = Color(0xFF141414))) {
                                Text("Démarrer", fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold)
                            }
                        }
                        HorizontalDivider(color = palette.dividerColor)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Heure de fin", style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, color = palette.textMuted)
                                Text(formatEpochDateTimeFr(fastingState.lastEndEpochMs), style = MaterialTheme.typography.bodyMedium, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                            }
                            Button(onClick = {
                                playClick()
                                val now = System.currentTimeMillis()
                                nowEpochMs = now
                                val startVal = fastingState.startEpochMs ?: now
                                val safeEnd = max(now, startVal)
                                val updated = fastingState.copy(
                                    isRunning = false,
                                    startEpochMs = startVal,
                                    lastEndEpochMs = safeEnd,
                                    history = (listOf(FastingSessionRecord(startVal, safeEnd)) + fastingState.history).take(15)
                                )
                                fastingState = updated
                                saveFastingState(context, updated)
                                FastingStorage(context).recordCompletedSession(startVal, safeEnd)
                                FastingForegroundService.stopFasting(context)
                            }, enabled = fastingState.isRunning || fastingState.startEpochMs != null, shape = RoundedCornerShape(50), colors = ButtonDefaults.buttonColors(containerColor = palette.accentRed, contentColor = Color(0xFFFFFBF2))) {
                                Text("Terminé", fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        StyledSurfaceCard(modifier = Modifier.fillMaxWidth(), border = BorderStroke(1.5.dp, palette.borderColor), solidColor = palette.subCardBg, gradient = palette.subCardGradient) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    SectionBadgePill("2 DERNIÈRES SEMAINES", palette.accentBlue, titleFontFamily, Icons.Rounded.DateRange)
                    Text("Total : ${formatDurationHoursMinutes(twoWeeksTotalMs)}", style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, fontWeight = FontWeight.ExtraBold, color = palette.accentRed)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Semaine précédente", style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.textMuted)
                    Text(formatDurationHoursMinutes(prevWeekTotalMs), style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                }
                WeekFastingTable(prevWeekDayCells, prevAvgMs, palette, bodyFontFamily, dim = true)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Semaine en cours", style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.textMuted)
                    Text(formatDurationHoursMinutes(weekTotalMs), style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                }
                WeekFastingTable(weekDayCells, avgMs, palette, bodyFontFamily, dim = false)
            }
        }

        if (fastingState.history.isNotEmpty()) {
            StyledSurfaceCard(modifier = Modifier.fillMaxWidth(), border = BorderStroke(1.5.dp, palette.borderColor), solidColor = palette.subCardBg, gradient = palette.subCardGradient) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionBadgePill("DERNIERS JEÛNES TERMINÉS", palette.accentPurple, titleFontFamily, Icons.Rounded.DateRange)
                    fastingState.history.take(5).forEachIndexed { idx, rec ->
                        if (idx > 0) HorizontalDivider(color = palette.dividerColor)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("${formatEpochDateTimeFr(rec.startEpochMs)} → ${formatEpochHourMinute(rec.endEpochMs)}", style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, fontWeight = FontWeight.SemiBold, color = palette.textPrimary, modifier = Modifier.weight(1f))
                            Text(formatDurationHoursMinutes(rec.endEpochMs - rec.startEpochMs), style = MaterialTheme.typography.bodySmall, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.accentGreen)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeekFastingTable(
    cells: List<WeekDayFastingCell>,
    avgMs: Long,
    palette: CockpitPalette,
    bodyFontFamily: FontFamily,
    dim: Boolean
) {
    Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(palette.deepSubCardBg).padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            cells.forEach { cell ->
                Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).clip(RoundedCornerShape(6.dp)).background(Color(0xFFFBBF24).copy(alpha = if (dim) 0.72f else 1f)).padding(vertical = 4.dp)) {
                    Text(cell.shortLetter, fontSize = 10.sp, fontFamily = bodyFontFamily, fontWeight = FontWeight.ExtraBold, color = Color(0xFF141414))
                }
            }
            Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).clip(RoundedCornerShape(6.dp)).background(palette.accentRed.copy(alpha = if (dim) 0.8f else 1f)).padding(vertical = 4.dp)) {
                Text("MOY", fontSize = 10.sp, fontFamily = bodyFontFamily, fontWeight = FontWeight.ExtraBold, color = Color(0xFFFFFBF2))
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
            cells.forEach { cell ->
                Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).padding(vertical = 4.dp)) {
                    Text(if (cell.durationMs > 0L) formatDurationHoursMinutes(cell.durationMs) else "-", fontSize = 9.sp, fontFamily = bodyFontFamily, fontWeight = if (cell.durationMs > 0L) FontWeight.Bold else FontWeight.Normal, color = if (cell.durationMs > 0L) palette.textPrimary else palette.textMuted)
                }
            }
            Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).padding(vertical = 4.dp)) {
                Text(if (avgMs > 0L) formatDurationHoursMinutes(avgMs) else "-", fontSize = 9.sp, fontFamily = bodyFontFamily, fontWeight = FontWeight.ExtraBold, color = palette.accentGreen)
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
            if (health.sleepHours.isNotBlank() && (health.sleepDate.isBlank() || isTodayDateLabel(health.sleepDate, today))) {
                formatSleepHoursMinutes(health.sleepHours).takeIf { it.isNotBlank() }?.let {
                    add(StoryHighlightLine("Sommeil", it, palette.accentPurple, "BONNE NUIT"))
                }
            }
            if (fastingState.isRunning && fastingState.startEpochMs != null && fastingState.startEpochMs > 0L) {
                val elapsedMs = max(0L, nowEpochMs - fastingState.startEpochMs)
                val elapsedH = elapsedMs / 3_600_000.0
                val stageBadge = when {
                    elapsedH >= 18.0 -> "CÉTOSE"
                    elapsedH >= 16.0 -> "AUTOPHAGIE"
                    elapsedH >= 12.0 -> "LIPOLYSE"
                    else -> "DIGESTION"
                }
                add(StoryHighlightLine("Jeûne", formatDurationHoursMinutes(elapsedMs), palette.accentGreen, stageBadge))
            } else if (fastingState.startEpochMs != null && fastingState.lastEndEpochMs != null && fastingState.lastEndEpochMs >= fastingState.startEpochMs) {
                add(StoryHighlightLine("Jeûne", formatDurationHoursMinutes(fastingState.lastEndEpochMs - fastingState.startEpochMs), palette.accentGreen, "TERMINÉ"))
            }
            val todayActivities = activities.filter { isTodayDateLabel(it.date, today) }
            if (todayActivities.isNotEmpty()) {
                val actsSummary = todayActivities.joinToString(" | ") { act ->
                    listOfNotNull(
                        act.title.takeIf { it.isNotBlank() },
                        act.distanceKm.takeIf { it.isNotBlank() && it != "0,00" }?.let { "$it km" },
                        act.durationSec.takeIf { it.isNotBlank() }
                    ).joinToString(" • ")
                }
                if (actsSummary.isNotBlank()) add(StoryHighlightLine("Activités du jour", actsSummary, palette.accentRed, "GO !"))
            }
            val kcalOut = health.caloriesKcal.takeIf { it.isNotBlank() && (health.caloriesDate.isBlank() || isTodayDateLabel(health.caloriesDate, today)) }
            val kcalIn = health.nutritionCaloriesKcal.takeIf { it.isNotBlank() && (health.nutritionDate.isBlank() || isTodayDateLabel(health.nutritionDate, today)) }
            val activeKcalToday = todayActivities.sumOf { parseNumberFrench(it.caloriesKcal) ?: 0.0 }.roundToInt()
            val targetKcal = YAZIO_BASE_CALORIES_KCAL + activeKcalToday
            val repasKcalInt = parseNumberFrench(kcalIn.orEmpty())?.roundToInt() ?: 0
            val diffKcal = targetKcal - repasKcalInt
            if (kcalOut != null) add(StoryHighlightLine("Calories dépensé", "$kcalOut kcal", palette.accentRed, "BRÛLÉ !"))
            if (kcalIn != null) add(StoryHighlightLine("Calories repas", "$kcalIn kcal", palette.accentAmber, "NOM NOM"))
            add(StoryHighlightLine("Calories cible", "$targetKcal kcal", palette.accentBlue, "OBJECTIF"))
            add(
                StoryHighlightLine(
                    "Différence Calories",
                    if (diffKcal > 0) "+$diffKcal kcal" else "$diffKcal kcal",
                    palette.accentGreen,
                    if (diffKcal >= 0) "RESTE" else "SURPLUS"
                )
            )
            if (health.nutritionDate.isBlank() || isTodayDateLabel(health.nutritionDate, today)) {
                val chips = listOfNotNull(
                    health.nutritionCarbsG.takeIf { it.isNotBlank() }?.let { "G ${it}g" },
                    health.nutritionProteinG.takeIf { it.isNotBlank() }?.let { "P ${it}g" },
                    health.nutritionFatG.takeIf { it.isNotBlank() }?.let { "L ${it}g" }
                )
                if (chips.isNotEmpty()) add(StoryHighlightLine("Macros", chips.joinToString(" • "), palette.accentAmber, macroChips = chips))
            }
            if (health.hydrationL.isNotBlank() && (health.hydrationDate.isBlank() || isTodayDateLabel(health.hydrationDate, today))) {
                add(StoryHighlightLine("Hydratation", "${health.hydrationL} L", palette.accentBlue))
            }
            if (health.weightKg.isNotBlank() && (health.weightDate.isBlank() || isTodayDateLabel(health.weightDate, today))) {
                add(StoryHighlightLine("Poids", "${health.weightKg} kg", palette.accentPurple))
            }
        }
        StoryPeriod.SEMAINE -> buildList {
            runDisc?.weekTotal?.primaryValue?.takeIf { it.isNotBlank() }?.let { add(StoryHighlightLine("Course • Semaine", "$it ${runDisc.weekTotal.secondaryValue}".trim(), palette.accentBlue)) }
            bikeDisc?.weekTotal?.primaryValue?.takeIf { it.isNotBlank() }?.let { add(StoryHighlightLine("Vélo • Semaine", "$it ${bikeDisc.weekTotal.secondaryValue}".trim(), palette.accentGreen)) }
            hikeDisc?.weekTotal?.primaryValue?.takeIf { it.isNotBlank() }?.let { add(StoryHighlightLine("Rando • Semaine", "$it ${hikeDisc.weekTotal.secondaryValue}".trim(), palette.accentAmber)) }
            val weekTotalMs = computeAlignedWeekDayCells(fastingState, nowEpochMs).sumOf { it.durationMs }
            if (weekTotalMs > 0L) add(StoryHighlightLine("Jeûne • Semaine", formatDurationHoursMinutes(weekTotalMs), palette.accentPurple))
        }
        StoryPeriod.MOIS -> buildList {
            runDisc?.monthTotal?.primaryValue?.takeIf { it.isNotBlank() }?.let { add(StoryHighlightLine("Course • Mois", "$it ${runDisc.monthTotal.secondaryValue}".trim(), palette.accentBlue)) }
            bikeDisc?.monthTotal?.primaryValue?.takeIf { it.isNotBlank() }?.let { add(StoryHighlightLine("Vélo • Mois", "$it ${bikeDisc.monthTotal.secondaryValue}".trim(), palette.accentGreen)) }
            hikeDisc?.monthTotal?.primaryValue?.takeIf { it.isNotBlank() }?.let { add(StoryHighlightLine("Rando • Mois", "$it ${hikeDisc.monthTotal.secondaryValue}".trim(), palette.accentAmber)) }
            if (health.weightKg.isNotBlank()) add(StoryHighlightLine("Poids", "${health.weightKg} kg", palette.accentRed))
            if (health.vo2Max.isNotBlank()) add(StoryHighlightLine("VO2 max", health.vo2Max, palette.accentPurple))
        }
        StoryPeriod.ANNEE -> buildList {
            runDisc?.yearTotal?.primaryValue?.takeIf { it.isNotBlank() }?.let { add(StoryHighlightLine("Course • Année", "$it ${runDisc.yearTotal.secondaryValue}".trim(), palette.accentBlue)) }
            bikeDisc?.yearTotal?.primaryValue?.takeIf { it.isNotBlank() }?.let { add(StoryHighlightLine("Vélo • Année", "$it ${bikeDisc.yearTotal.secondaryValue}".trim(), palette.accentGreen)) }
            hikeDisc?.yearTotal?.primaryValue?.takeIf { it.isNotBlank() }?.let { add(StoryHighlightLine("Rando • Année", "$it ${hikeDisc.yearTotal.secondaryValue}".trim(), palette.accentAmber)) }
            runDisc?.allTimeTotal?.primaryValue?.takeIf { it.isNotBlank() }?.let { add(StoryHighlightLine("Cumul global", "${runDisc.allTimeTotal.primaryValue} (${runDisc.allTimeTotal.label})", palette.accentRed)) }
        }
    }.ifEmpty { listOf(StoryHighlightLine("Cockpit Garmin", "Aucune donnée enregistrée sur cette période", palette.accentBlue)) }
}

private fun drawDiplomaMetricIcon(canvas: android.graphics.Canvas, title: String, accentArgb: Int, cx: Float, cy: Float, radius: Float) {
    val norm = Normalizer.normalize(title.lowercase(Locale.FRANCE), Normalizer.Form.NFD).replace("\\p{Mn}+".toRegex(), "")
    canvas.drawCircle(cx, cy, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentArgb })
    val fgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color(0xFFFFFBF2).toArgb()
        style = Paint.Style.STROKE
        strokeWidth = (radius * 0.14f).coerceAtLeast(3f)
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color(0xFFFFFBF2).toArgb(); style = Paint.Style.FILL }
    when {
        norm.contains("sommeil") -> {
            val r = radius * 0.48f
            canvas.drawCircle(cx - r * 0.12f, cy, r, fillPaint)
            canvas.drawCircle(cx + r * 0.35f, cy - r * 0.25f, r * 0.82f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentArgb })
        }
        else -> canvas.drawCircle(cx, cy, radius * 0.25f, fgPaint)
    }
}

private fun renderStoryBitmap9x16(context: Context, period: StoryPeriod, dateLabel: String, lines: List<StoryHighlightLine>, palette: CockpitPalette): Bitmap {
    val width = 1080
    val height = 1920
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)
    val appTypeface = resolveNativeAppTypeface(context)
    val bgColor = if (palette.isDark) Color(0xFF1A0A0C).toArgb() else Color(0xFFFBF3E4).toArgb()
    val outerCardColor = if (palette.isDark) Color(0xFF2B1115).toArgb() else Color(0xFF991B1B).toArgb()
    val goldColor = Color(0xFFFBBF24).toArgb()
    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgColor })
    canvas.drawRoundRect(42f, 76f, width - 42f, height - 76f, 44f, 44f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = outerCardColor })
    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color(0xFFFFFBF2).toArgb(); textSize = 54f; typeface = Typeface.create(appTypeface, Typeface.BOLD) }
    canvas.drawText(ellipsizeToMaxWidth("DIPLÔME • ${period.label.uppercase(Locale.FRANCE)}", titlePaint, width - 184f), 92f, 286f, titlePaint)
    val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color(0xFFE7D8C1).toArgb(); textSize = 30f; typeface = appTypeface }
    canvas.drawText(ellipsizeToMaxWidth("🗓 $dateLabel", datePaint, width - 184f), 92f, 336f, datePaint)

    val visibleLines = lines.take(10)
    val slotCount = max(visibleLines.size, 1)
    val gap = 14f
    val cardHeight = ((height - 210f - 364f - gap * (slotCount - 1)) / slotCount).coerceIn(104f, 175f)
    var cardTop = 364f
    val rowBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color(0xFFFFFBF2).toArgb() }
    val rowLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color(0xFF5C554B).toArgb(); textSize = 24f; typeface = Typeface.create(appTypeface, Typeface.BOLD) }
    val rowValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color(0xFF161616).toArgb(); textSize = 33f; typeface = Typeface.create(appTypeface, Typeface.BOLD) }

    for (line in visibleLines) {
        val bottom = cardTop + cardHeight
        canvas.drawRoundRect(86f, cardTop, width - 86f, bottom, 28f, 28f, rowBgPaint)
        drawDiplomaMetricIcon(canvas, line.title, line.accent.toArgb(), 148f, (cardTop + bottom) * 0.5f, min(cardHeight * 0.34f, 38f))
        canvas.drawText(ellipsizeToMaxWidth(line.title, rowLabelPaint, 620f), 208f, cardTop + cardHeight * 0.38f, rowLabelPaint)
        canvas.drawText(ellipsizeToMaxWidth(line.value, rowValuePaint, 620f), 208f, cardTop + cardHeight * 0.75f, rowValuePaint)
        cardTop = bottom + gap
    }
    canvas.drawCircle(width * 0.5f, height - 134f, 44f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = goldColor })
    return bitmap
}

private fun shareStoryBitmap(context: Context, bitmap: Bitmap, period: StoryPeriod): Boolean = runCatching {
    val storiesDir = File(context.cacheDir, "stories").apply { mkdirs() }
    val file = File(storiesDir, "story_${period.name.lowercase(Locale.ROOT)}.png")
    FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 95, it); it.flush() }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_SEND).apply { type = "image/png"; putExtra(Intent.EXTRA_STREAM, uri); addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION) }
    context.startActivity(Intent.createChooser(intent, "Partager la story (${period.label})").apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
    true
}.getOrDefault(false)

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
    LaunchedEffect(Unit) { while (true) { nowEpochMs = System.currentTimeMillis(); delay(15_000L) } }
    val lines = remember(selectedPeriod, health, activities, disciplines, fastingState, nowEpochMs, palette) {
        buildStoryLinesForPeriod(selectedPeriod, health, activities, disciplines, fastingState, nowEpochMs, palette)
    }

    StyledSurfaceCard(modifier = modifier.fillMaxWidth(), border = BorderStroke(1.5.dp, palette.borderColor), solidColor = palette.cardBg, gradient = palette.cardGradient) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                SectionBadgePill("PARTAGE STORY 9:16", palette.accentRed, titleFontFamily, Icons.Rounded.Share)
                Text(selectedPeriod.label, style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = Color(0xFFFBBF24))
            }
            FlowRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                StoryPeriod.values().forEach { period ->
                    val isSel = period == selectedPeriod
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.clip(RoundedCornerShape(50)).background(if (isSel) Color(0xFFFBBF24) else palette.subCardBg).clickable { playClick(); selectedPeriod = period; shareStatus = null }.padding(horizontal = 12.dp, vertical = 6.dp)) {
                        Text(period.label, style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, fontWeight = FontWeight.ExtraBold, color = palette.textPrimary)
                    }
                }
            }
            StyledSurfaceCard(modifier = Modifier.fillMaxWidth(), border = BorderStroke(1.dp, palette.borderColor), solidColor = palette.subCardBg, gradient = palette.subCardGradient) {
                Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    lines.take(10).forEachIndexed { idx, item ->
                        if (idx > 0) HorizontalDivider(color = palette.dividerColor)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(item.title, style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, fontWeight = FontWeight.SemiBold, color = palette.textSecondary, modifier = Modifier.weight(0.9f))
                            Spacer(Modifier.width(8.dp))
                            Text(item.value, style = MaterialTheme.typography.bodySmall, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                        }
                    }
                }
            }
            Button(onClick = {
                playClick()
                val bmp = renderStoryBitmap9x16(context, selectedPeriod, dateLabel, lines, palette)
                shareStatus = if (shareStoryBitmap(context, bmp, selectedPeriod)) "Story ${selectedPeriod.label} prête au partage ✓" else "Impossible d'ouvrir le menu de partage"
            }, shape = RoundedCornerShape(50), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFBBF24), contentColor = Color(0xFF141414)), modifier = Modifier.fillMaxWidth()) {
                Text("Partager en Story (${selectedPeriod.label})", fontFamily = bodyFontFamily, fontWeight = FontWeight.ExtraBold)
            }
            if (!shareStatus.isNullOrBlank()) {
                Text(shareStatus.orEmpty(), style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = Color(0xFFFBBF24))
            }
        }
    }
}

private data class HealthMetricEntry(val label: String, val value: String, val dateLabel: String = "", val isMealRow: Boolean = false)
private data class HealthBlockGroup(val id: String, val title: String, val accentColor: Color, val icon: ImageVector, val items: List<HealthMetricEntry>)
private data class WeeklyDayWeather(val dayShort: String, val dateShort: String, val icon: String, val minTemp: String, val maxTemp: String, val rainPct: String)

private fun weeklyWeatherCacheFile(context: Context): File = File(context.filesDir, "weekly_weather_cache.json")

private fun saveWeeklyWeatherToCache(context: Context, days: List<WeeklyDayWeather>) = runCatching {
    val arr = JSONArray()
    for (d in days) {
        arr.put(JSONObject().apply {
            put("dayShort", d.dayShort); put("dateShort", d.dateShort); put("icon", d.icon); put("minTemp", d.minTemp); put("maxTemp", d.maxTemp); put("rainPct", d.rainPct)
        })
    }
    weeklyWeatherCacheFile(context).writeText(arr.toString())
}

private fun loadWeeklyWeatherFromCache(context: Context): List<WeeklyDayWeather> = runCatching {
    val file = weeklyWeatherCacheFile(context)
    if (!file.exists()) return@runCatching emptyList()
    val arr = JSONArray(file.readText())
    buildList {
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            add(WeeklyDayWeather(obj.optString("dayShort", ""), obj.optString("dateShort", ""), obj.optString("icon", "🌤️"), obj.optString("minTemp", ""), obj.optString("maxTemp", ""), obj.optString("rainPct", "")))
        }
    }
}.getOrDefault(emptyList())

private fun formatFrenchDayMonthYear(date: LocalDate = LocalDate.now()): String {
    val dayName = date.format(DateTimeFormatter.ofPattern("EEEE", Locale.FRANCE)).lowercase(Locale.FRANCE)
    val shortMonth = date.format(DateTimeFormatter.ofPattern("MMM", Locale.FRANCE)).replace(".", "").trim().replaceFirstChar { it.uppercase(Locale.FRANCE) }
    return "$dayName ${date.dayOfMonth} $shortMonth ${date.year}"
}

private fun formatSleepHoursMinutes(rawSleep: String): String {
    val trimmed = rawSleep.trim()
    if (trimmed.isBlank()) return ""
    val dec = trimmed.replace(",", ".").toDoubleOrNull()
    if (dec != null && dec > 0.0) {
        val totalMinutes = (dec * 60.0).roundToInt()
        return String.format(Locale.FRANCE, "%dh%02d", totalMinutes / 60, totalMinutes % 60)
    }
    return "${trimmed}h"
}

private fun parseFlexibleLocalDate(raw: String): LocalDate? {
    if (raw.isBlank()) return null
    val cleanPart = raw.substringBefore("•").trim()
    val prefix = cleanPart.take(10)
    for (formatter in listOf(
        DateTimeFormatter.ISO_LOCAL_DATE,
        DateTimeFormatter.ofPattern("yyyy.MM.dd"),
        DateTimeFormatter.ofPattern("dd.MM.yyyy"),
        DateTimeFormatter.ofPattern("d.M.yyyy"),
        DateTimeFormatter.ofPattern("dd/MM/yyyy"),
        DateTimeFormatter.ofPattern("d/M/yyyy"),
        DateTimeFormatter.ofPattern("dd-MM-yyyy"),
        DateTimeFormatter.ofPattern("d-M-yyyy")
    )) {
        try { return LocalDate.parse(prefix, formatter) } catch (_: DateTimeParseException) {}
    }
    return null
}

private fun parseNumberFrench(raw: String): Double? = raw.replace(",", ".").replace("[^0-9.-]".toRegex(), "").toDoubleOrNull()

private const val YAZIO_BASE_CALORIES_KCAL = 2148

private fun computeCalorieTargetAndDiff(
    health: HealthSnapshot,
    activities: List<ActivityItem>
): Pair<String, String> {
    val today = LocalDate.now()
    val activeKcalToday = activities
        .filter { isTodayDateLabel(it.date, today) }
        .sumOf { parseNumberFrench(it.caloriesKcal) ?: 0.0 }
        .roundToInt()
    val targetWithActivities = YAZIO_BASE_CALORIES_KCAL + activeKcalToday
    val intakeKcal = parseNumberFrench(health.nutritionCaloriesKcal)?.roundToInt() ?: 0
    val delta = intakeKcal - targetWithActivities
    val signText = when {
        delta > 0 -> "+$delta kcal"
        delta < 0 -> "$delta kcal"
        else -> "0 kcal"
    }
    val dateLabel = health.nutritionDate.ifBlank {
        String.format(Locale.FRANCE, "%02d/%02d", today.dayOfMonth, today.monthValue)
    }
    return "$signText (cible $targetWithActivities)" to dateLabel
}

private fun formatMealsBreakdownEntries(rawMealsSummary: String): List<HealthMetricEntry> {
    val labelsOrder = listOf("Petit-déjeuner", "Déjeuner", "Encas", "Dîner")
    val valuesByLabel = mutableMapOf<String, String>()
    if (rawMealsSummary.isNotBlank()) {
        for (token in rawMealsSummary.split("•", "|", ";", "\n")) {
            val clean = token.trim()
            if (clean.isBlank()) continue
            val lower = Normalizer.normalize(clean.lowercase(Locale.FRANCE), Normalizer.Form.NFD).replace("\\p{Mn}+".toRegex(), "")
            val formattedNum = Regex("(-?\\d+(?:[.,]\\d+)?)").find(clean)?.value?.replace(",", ".")?.toDoubleOrNull()?.roundToInt()?.toString() ?: "0"
            when {
                lower.contains("p.dej") || lower.contains("pdej") || lower.contains("petit") -> valuesByLabel["Petit-déjeuner"] = formattedNum
                lower.contains("encas") || lower.contains("coll") || lower.contains("gouter") || lower.contains("goûter") -> valuesByLabel["Encas"] = formattedNum
                lower.contains("din") || lower.contains("diner") || lower.contains("dîner") || lower.contains("soir") -> valuesByLabel["Dîner"] = formattedNum
                lower.contains("dej") -> valuesByLabel["Déjeuner"] = formattedNum
            }
        }
    }
    return labelsOrder.map { HealthMetricEntry(it, valuesByLabel[it].orEmpty().ifBlank { "0" }, isMealRow = true) }
}

private fun wmoCodeToEmoji(code: Int): String = when (code) {
    0 -> "☀️"; 1, 2 -> "🌤️"; 3 -> "☁️"; 45, 48 -> "🌫️"; in 51..57 -> "🌦️"; in 61..67, in 80..82 -> "🌧️"; in 71..77, 85, 86 -> "❄️"; in 95..99 -> "⛈️"; else -> "🌤️"
}

private fun getCurrentLocationOrFallback(context: Context): Pair<Double, Double> {
    val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    if (!hasFine && !hasCoarse) return 48.8178 to 2.4356
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return 48.8178 to 2.4356
    var best: Location? = null
    for (p in listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)) {
        val l = runCatching { lm.getLastKnownLocation(p) }.getOrNull() ?: continue
        if (best == null || l.time > best.time) best = l
    }
    return if (best != null) best.latitude to best.longitude else 48.8178 to 2.4356
}

private suspend fun fetchWeeklyWeatherForDevice(context: Context): List<WeeklyDayWeather> = withContext(Dispatchers.IO) {
    runCatching {
        val (lat, lon) = getCurrentLocationOrFallback(context)
        val url = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max&timezone=Europe%2FParis&forecast_days=7"
        val conn = (URL(url).openConnection() as HttpURLConnection).apply { requestMethod = "GET"; connectTimeout = 8000; readTimeout = 10000 }
        val text = conn.inputStream.bufferedReader().use { it.readText() }
        conn.disconnect()
        val daily = JSONObject(text).optJSONObject("daily") ?: return@runCatching emptyList()
        val times = daily.optJSONArray("time") ?: return@runCatching emptyList()
        val codes = daily.optJSONArray("weather_code")
        val maxTemps = daily.optJSONArray("temperature_2m_max")
        val minTemps = daily.optJSONArray("temperature_2m_min")
        val rains = daily.optJSONArray("precipitation_probability_max")
        (0 until times.length()).map { i ->
            val dateStr = times.optString(i, "")
            val parsed = runCatching { LocalDate.parse(dateStr.take(10), DateTimeFormatter.ISO_LOCAL_DATE) }.getOrNull()
            WeeklyDayWeather(
                dayShort = parsed?.format(DateTimeFormatter.ofPattern("EEE", Locale.FRANCE))?.replace(".", "")?.replaceFirstChar { it.uppercase(Locale.FRANCE) } ?: dateStr.takeLast(5),
                dateShort = parsed?.let { String.format(Locale.FRANCE, "%02d/%02d", it.dayOfMonth, it.monthValue) } ?: "",
                icon = wmoCodeToEmoji(codes?.optInt(i, -1) ?: -1),
                minTemp = minTemps?.optDouble(i, Double.NaN)?.takeIf { !it.isNaN() }?.let { "${it.roundToInt()}°" } ?: "",
                maxTemp = maxTemps?.optDouble(i, Double.NaN)?.takeIf { !it.isNaN() }?.let { "${it.roundToInt()}°" } ?: "",
                rainPct = rains?.optDouble(i, Double.NaN)?.takeIf { !it.isNaN() }?.let { "${it.roundToInt()}%" } ?: ""
            )
        }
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

private fun tracesCacheFile(context: Context): File = File(context.filesDir, "garmin_traces_cache.json")

private fun saveTracesToCache(context: Context, traces: Map<String, DisciplineTraceData>) = runCatching {
    val tracesObj = JSONObject()
    for ((key, data) in traces) {
        val ptsArr = JSONArray().apply { data.points.forEach { put(JSONObject().apply { put("lat", it.lat); put("lon", it.lon) }) } }
        tracesObj.put(key, JSONObject().apply {
            put("activityId", data.activityId); put("name", data.name); put("startTimeLocal", data.startTimeLocal); put("distanceKm", data.distanceKm); put("elevationGainM", data.elevationGainM); put("points", ptsArr)
        })
    }
    tracesCacheFile(context).writeText(JSONObject().put("traces", tracesObj).toString())
}

private fun parseTracesFromJsonString(body: String): Map<String, DisciplineTraceData> = runCatching {
    val tracesObj = JSONObject(body).optJSONObject("traces") ?: return@runCatching emptyMap()
    buildMap {
        for (groupKey in listOf("course", "velo", "randonnee")) {
            val item = tracesObj.optJSONObject(groupKey) ?: continue
            val ptsArr = item.optJSONArray("points") ?: continue
            val points = buildList {
                for (i in 0 until ptsArr.length()) {
                    val pObj = ptsArr.optJSONObject(i) ?: continue
                    val lat = pObj.optDouble("lat", Double.NaN)
                    val lon = pObj.optDouble("lon", Double.NaN)
                    if (!lat.isNaN() && !lon.isNaN()) add(TracePoint(lat, lon))
                }
            }
            if (points.size >= 2) {
                put(groupKey, DisciplineTraceData(item.opt("activityId")?.toString().orEmpty(), item.optString("name", ""), item.optString("startTimeLocal", ""), item.optDouble("distanceKm", 0.0), item.optInt("elevationGainM", 0), points))
            }
        }
    }
}.getOrDefault(emptyMap())

private fun loadTracesFromCache(context: Context): Map<String, DisciplineTraceData> = runCatching {
    val file = tracesCacheFile(context)
    if (!file.exists()) emptyMap() else parseTracesFromJsonString(file.readText())
}.getOrDefault(emptyMap())

private suspend fun fetchGarminTracesFromGitHub(context: Context): Map<String, DisciplineTraceData> = withContext(Dispatchers.IO) {
    runCatching {
        val url = GARMIN_TRACES_RAW_URL + if (GARMIN_TRACES_RAW_URL.contains("?")) "&t=${System.currentTimeMillis()}" else "?t=${System.currentTimeMillis()}"
        val conn = (URL(url).openConnection() as HttpURLConnection).apply { requestMethod = "GET"; connectTimeout = 8000; readTimeout = 12000; useCaches = false }
        val body = conn.inputStream.bufferedReader().use { it.readText() }
        conn.disconnect()
        parseTracesFromJsonString(body).also { if (it.isNotEmpty()) saveTracesToCache(context, it) }
    }.getOrDefault(emptyMap())
}

private fun lonToWorldX(lon: Double, zoom: Int): Double = ((lon + 180.0) / 360.0) * 2.0.pow(zoom) * 256.0
private fun latToWorldY(lat: Double, zoom: Int): Double {
    val latRad = Math.toRadians(lat.coerceIn(-85.05112878, 85.05112878))
    return ((1.0 - ln(tan(latRad) + (1.0 / cos(latRad))) / Math.PI) / 2.0) * 2.0.pow(zoom) * 256.0
}

private suspend fun fetchMapOverlayForTrace(points: List<TracePoint>, viewWidthPx: Float = 900f, viewHeightPx: Float = 520f): MapOverlayBundle? = withContext(Dispatchers.IO) {
    if (points.size < 2) return@withContext null
    val minLat = points.minOf { it.lat }; val maxLat = points.maxOf { it.lat }
    val minLon = points.minOf { it.lon }; val maxLon = points.maxOf { it.lon }
    var chosenZoom = 14
    for (z in 16 downTo 10) {
        if (max(lonToWorldX(maxLon, z) - lonToWorldX(minLon, z), 64.0) <= 420.0 && max(latToWorldY(minLat, z) - latToWorldY(maxLat, z), 64.0) <= 280.0) {
            chosenZoom = z; break
        }
    }
    val centerX = (lonToWorldX(minLon, chosenZoom) + lonToWorldX(maxLon, chosenZoom)) * 0.5
    val centerY = (latToWorldY(maxLat, chosenZoom) + latToWorldY(minLat, chosenZoom)) * 0.5
    val fitScale = min((max(viewWidthPx, 200f) * 0.80) / max(lonToWorldX(maxLon, chosenZoom) - lonToWorldX(minLon, chosenZoom), 32.0), (max(viewHeightPx, 160f) * 0.80) / max(latToWorldY(minLat, chosenZoom) - latToWorldY(maxLat, chosenZoom), 32.0)).coerceAtLeast(0.05)
    val visibleWorldW = max(viewWidthPx, 200f) / fitScale
    val visibleWorldH = max(viewHeightPx, 160f) / fitScale
    val originX = centerX - visibleWorldW * 0.5
    val originY = centerY - visibleWorldH * 0.5
    val maxTileIdx = (2.0.pow(chosenZoom).toInt() - 1).coerceAtLeast(0)
    val txStart = ((originX / 256.0).toInt() - 1).coerceIn(0, maxTileIdx)
    val txEnd = (((originX + visibleWorldW) / 256.0).toInt() + 1).coerceIn(0, maxTileIdx)
    val tyStart = ((originY / 256.0).toInt() - 1).coerceIn(0, maxTileIdx)
    val tyEnd = (((originY + visibleWorldH) / 256.0).toInt() + 1).coerceIn(0, maxTileIdx)
    if ((txEnd - txStart + 1) * (tyEnd - tyStart + 1) > 25) return@withContext null
    val tiles = buildList {
        for (ty in tyStart..tyEnd) for (tx in txStart..txEnd) {
            runCatching {
                val conn = (URL("https://tile.openstreetmap.org/$chosenZoom/$tx/$ty.png").openConnection() as HttpURLConnection).apply { requestMethod = "GET"; connectTimeout = 6000; readTimeout = 8000; setRequestProperty("User-Agent", "CockpitGarminApp/1.0 (Android)") }
                val bytes = conn.inputStream.use { it.readBytes() }
                conn.disconnect()
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.let { add(LoadedMapTile(tx, ty, it.asImageBitmap())) }
            }
        }
    }
    MapOverlayBundle(chosenZoom, originX, originY, visibleWorldW, visibleWorldH, tiles)
}

@Composable
private fun TraceMapCard(trace: DisciplineTraceData, routeColor: Color, palette: CockpitPalette, bodyFontFamily: FontFamily, mapHeight: Dp = 215.dp, modifier: Modifier = Modifier) {
    val traceSignature = remember(trace) { "${trace.activityId}|${trace.startTimeLocal}|${trace.points.size}" }
    var mapBundle by remember(traceSignature) { mutableStateOf<MapOverlayBundle?>(null) }
    var boxSizePx by remember { mutableStateOf(IntSize(900, 520)) }
    LaunchedEffect(traceSignature) { mapBundle = fetchMapOverlayForTrace(trace.points, boxSizePx.width.toFloat(), boxSizePx.height.toFloat()) }
    StyledSurfaceCard(modifier = modifier.fillMaxWidth(), border = BorderStroke(1.5.dp, palette.borderColor), solidColor = palette.deepSubCardBg, gradient = palette.deepSubCardGradient) {
        Column(modifier = Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(trace.name.ifBlank { "Trace du parcours" }, style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Box(modifier = Modifier.clip(RoundedCornerShape(50)).background(Color(0xFFFBBF24)).padding(horizontal = 8.dp, vertical = 2.dp)) {
                    Text("${trace.points.size} pts", style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = Color(0xFF141414))
                }
            }
            BoxWithConstraints(modifier = Modifier.fillMaxWidth().height(mapHeight).clip(RoundedCornerShape(14.dp)).background(Color(0xFF18262E))) {
                val density = LocalDensity.current
                val wPx = with(density) { maxWidth.roundToPx() }; val hPx = with(density) { maxHeight.roundToPx() }
                LaunchedEffect(wPx, hPx) { if (wPx > 0 && hPx > 0) boxSizePx = IntSize(wPx, hPx) }
                val bundle = mapBundle
                Canvas(modifier = Modifier.fillMaxSize()) {
                    if (bundle != null && bundle.tiles.isNotEmpty()) {
                        val worldPts = trace.points.map { lonToWorldX(it.lon, bundle.zoom) to latToWorldY(it.lat, bundle.zoom) }
                        val midX = ((worldPts.minOf { it.first } + worldPts.maxOf { it.first }) * 0.5).toFloat()
                        val midY = ((worldPts.minOf { it.second } + worldPts.maxOf { it.second }) * 0.5).toFloat()
                        val scale = min((size.width * 0.80f) / max((worldPts.maxOf { it.first } - worldPts.minOf { it.first }).toFloat(), 32f), (size.height * 0.80f) / max((worldPts.maxOf { it.second } - worldPts.minOf { it.second }).toFloat(), 32f)).coerceAtLeast(0.05f)
                        fun toCanvas(wx: Double, wy: Double) = Offset(size.width * 0.5f + (wx.toFloat() - midX) * scale, size.height * 0.5f + (wy.toFloat() - midY) * scale)
                        bundle.tiles.forEach { t ->
                            val tl = toCanvas(t.tx * 256.0, t.ty * 256.0); val br = toCanvas((t.tx + 1) * 256.0, (t.ty + 1) * 256.0)
                            drawImage(t.bitmap, dstOffset = IntOffset(tl.x.roundToInt(), tl.y.roundToInt()), dstSize = IntSize(max(1, (br.x - tl.x).roundToInt()), max(1, (br.y - tl.y).roundToInt())), filterQuality = FilterQuality.High)
                        }
                        val pts = worldPts.map { toCanvas(it.first, it.second) }
                        val path = Path().apply { moveTo(pts.first().x, pts.first().y); for (i in 1 until pts.size) lineTo(pts[i].x, pts[i].y) }
                        drawPath(path, Color.White.copy(alpha = 0.85f), style = Stroke(11f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                        drawPath(path, routeColor, style = Stroke(6.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    }
                }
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
    for (name in listOf("ic_cockpit_logo", "cockpit_logo", "illu_course", "illu_rando")) {
        val id = context.resources.getIdentifier(name, "drawable", context.packageName)
        if (id != 0) return id
    }
    return 0
}

@DrawableRes
private fun resolveDisciplineIllustrationRes(context: Context, key: String, title: String): Int {
    val norm = "${key.lowercase(Locale.FRANCE)} ${title.lowercase(Locale.FRANCE)}"
    val candidates = when {
        norm.contains("run") || norm.contains("course") -> listOf("illu_course", "illu_run", "course", "ic_course")
        norm.contains("bike") || norm.contains("velo") || norm.contains("vélo") -> listOf("illu_velo", "illu_bike", "velo", "ic_velo")
        norm.contains("yoga") -> listOf("illu_yoga", "yoga", "ic_yoga")
        norm.contains("strength") || norm.contains("muscu") -> listOf("illu_muscu", "illu_strength", "muscu", "ic_muscu")
        norm.contains("hike") || norm.contains("rando") -> listOf("illu_rando", "illu_hike", "rando", "ic_rando")
        else -> listOf("illu_course", "illu_velo", "illu_yoga", "illu_muscu", "illu_rando")
    }
    for (name in candidates) {
        val id = context.resources.getIdentifier(name, "drawable", context.packageName)
        if (id != 0) return id
    }
    return 0
}

private fun orderedDisciplines(disciplines: List<DisciplineSummary>): List<DisciplineSummary> =
    disciplines.sortedBy { d ->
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

@Composable
private fun HeaderAppAvatar(palette: CockpitPalette, onClick: (() -> Unit)? = null, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val resId = remember { resolveHeaderLogoRes(context) }
    val mod = if (onClick != null) modifier.clickable(onClick = onClick) else modifier
    if (resId != 0) {
        Image(painterResource(resId), "Ouvrir le menu latéral Cockpit", contentScale = ContentScale.Crop, modifier = mod.size(46.dp).clip(CircleShape))
    } else {
        StyledSurfaceCard(modifier = mod.size(46.dp), shape = CircleShape, border = BorderStroke(1.5.dp, Color(0xFFFBBF24)), solidColor = palette.subCardBg, gradient = null) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) { Icon(Icons.Rounded.Favorite, null, tint = palette.accentRed) }
        }
    }
}

@Composable
private fun DisciplineCircleBadge(key: String, title: String, palette: CockpitPalette, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val resId = remember(key, title) { resolveDisciplineIllustrationRes(context, key, title) }
    if (resId != 0) {
        Image(painterResource(resId), title, contentScale = ContentScale.Crop, modifier = modifier.size(54.dp).clip(CircleShape))
    } else {
        StyledSurfaceCard(modifier = modifier.size(54.dp), shape = CircleShape, border = BorderStroke(1.5.dp, Color(0xFFFBBF24)), solidColor = palette.subCardBg, gradient = null) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) { Icon(disciplineIcon(key, title), null, tint = palette.accentRed) }
        }
    }
}

@Composable
private fun rememberLocalPhotoBitmap(photoPath: String?, extraRotationDeg: Int = 0): ImageBitmap? {
    val normalizedExtra = ((extraRotationDeg % 360) + 360) % 360
    return remember(photoPath, normalizedExtra) {
        if (photoPath.isNullOrBlank()) return@remember null
        runCatching {
            val file = File(photoPath)
            if (!file.exists() || file.length() <= 0L) return@remember null
            val raw = BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply { inSampleSize = 2 }) ?: return@remember null
            if (normalizedExtra != 0) {
                Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, Matrix().apply { postRotate(normalizedExtra.toFloat()) }, true)
                    .also { if (it != raw) raw.recycle() }
            } else raw
        }.getOrNull()?.asImageBitmap()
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
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    val pickFileLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let { saveRacePhotoToInternalStorage(context, it, filePrefix)?.let(onPhotoSelected) }
    }
    val takePhotoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) pendingCameraUri?.let { saveRacePhotoToInternalStorage(context, it, filePrefix)?.let(onPhotoSelected) }
        pendingCameraUri = null
    }

    StyledSurfaceCard(modifier = modifier.fillMaxWidth(), border = BorderStroke(1.5.dp, palette.borderColor), solidColor = palette.subCardBg, gradient = palette.subCardGradient) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                SectionBadgePill(title.uppercase(Locale.FRANCE), palette.accentRed, titleFontFamily)
                Row {
                    if (!photoPath.isNullOrBlank() && onRotatePhoto != null) TextButton(onClick = { playClick(); onRotatePhoto() }) { Text("↻ 90°", color = palette.accentRed, fontFamily = bodyFontFamily) }
                    if (!photoPath.isNullOrBlank()) TextButton(onClick = { playClick(); onRemovePhoto() }) { Text("Retirer", color = palette.textMuted, fontFamily = bodyFontFamily) }
                }
            }
            if (!photoPath.isNullOrBlank()) {
                AsyncImage(File(photoPath), title, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxWidth().height(200.dp).rotate(extraRotationDeg.toFloat()).clip(RoundedCornerShape(12.dp)).background(palette.deepSubCardBg))
            } else {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().height(104.dp).clip(RoundedCornerShape(12.dp)).background(palette.deepSubCardBg)) {
                    Text("Aucune photo enregistrée", fontFamily = bodyFontFamily, color = palette.textMuted)
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = {
                    playClick()
                    val tempFile = File.createTempFile("${filePrefix}_cam_", ".jpg", context.cacheDir)
                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", tempFile)
                    pendingCameraUri = uri
                    takePhotoLauncher.launch(uri)
                }, shape = RoundedCornerShape(50), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFBBF24), contentColor = Color(0xFF141414)), modifier = Modifier.weight(1f)) { Text("Appareil photo", fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold) }
                OutlinedButton(onClick = { playClick(); pickFileLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, shape = RoundedCornerShape(50), modifier = Modifier.weight(1f)) { Text("Choisir un fichier", fontFamily = bodyFontFamily, color = palette.textPrimary) }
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
    var medalRotationDeg by remember(race.id) { mutableIntStateOf(getMedalRotationDeg(context, race.id)) }
    var showMedalCropEditor by remember(race.id) { mutableStateOf(false) }
    var medalCropShape by remember(race.id) { mutableStateOf(getMedalCropShape(context, race.id)) }
    val medalSourceBitmap = remember(medalPhotoPath) {
        medalPhotoPath?.let { path -> runCatching { BitmapFactory.decodeFile(path) }.getOrNull() }
    }

    fun buildUpdated(newBib: String? = bibPhotoPath, newMedal: String? = medalPhotoPath) = race.copy(
        name = name.trim(),
        dateLabel = dateLabel.trim(),
        bibNumber = bibNumber.trim(),
        categoryRank = categoryRank.trim(),
        distanceLabel = distanceLabel.trim(),
        location = location.trim(),
        targetTime = targetTime.trim(),
        notes = notes.trim(),
        bibPhotoPath = newBib,
        medalPhotoPath = newMedal
    )

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StyledSurfaceCard(modifier = Modifier.fillMaxWidth(), border = BorderStroke(1.5.dp, palette.borderColor), solidColor = palette.cardBg, gradient = palette.cardGradient) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionBadgePill("DOSSARD & INFOS", palette.accentRed, titleFontFamily)
                OutlinedTextField(name, { name = it }, singleLine = true, label = { Text("Nom de la course") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(bibNumber, { bibNumber = it }, singleLine = true, label = { Text("N° dossard") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(categoryRank, { categoryRank = it }, singleLine = true, label = { Text("Place cat.") }, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(dateLabel, { dateLabel = it }, singleLine = true, label = { Text("Date") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(distanceLabel, { distanceLabel = it }, singleLine = true, label = { Text("Distance") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(targetTime, { targetTime = it }, singleLine = true, label = { Text("Temps / Allure / Kcal") }, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(location, { location = it }, singleLine = true, label = { Text("Lieu") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(notes, { notes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth())
                Button(onClick = { playClick(); onSaveRace(buildUpdated()) }, shape = RoundedCornerShape(50), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFBBF24), contentColor = Color(0xFF141414)), modifier = Modifier.fillMaxWidth()) {
                    Text("Sauvegarder", fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold)
                }
            }
        }
        RacePhotoSelectorCard(
            "Photo du dossard",
            bibPhotoPath,
            "dossard_${race.id}",
            palette,
            titleFontFamily,
            bodyFontFamily,
            { bibPhotoPath = it; onSaveRace(buildUpdated(newBib = it)) },
            { bibPhotoPath = null; onSaveRace(buildUpdated(newBib = null)) }
        )
        RacePhotoSelectorCard(
            "Photo de la médaille",
            medalPhotoPath,
            "medaille_${race.id}",
            palette,
            titleFontFamily,
            bodyFontFamily,
            {
                medalPhotoPath = it
                medalRotationDeg = 0
                showMedalCropEditor = false
                setMedalRotationDeg(context, race.id, 0)
                onMedalRotationChanged?.invoke(0)
                onSaveRace(buildUpdated(newMedal = it))
            },
            {
                medalPhotoPath = null
                medalRotationDeg = 0
                showMedalCropEditor = false
                setMedalRotationDeg(context, race.id, 0)
                onMedalRotationChanged?.invoke(0)
                onSaveRace(buildUpdated(newMedal = null))
            },
            extraRotationDeg = medalRotationDeg,
            onRotatePhoto = {
                val next = (medalRotationDeg + 90) % 360
                medalRotationDeg = next
                setMedalRotationDeg(context, race.id, next)
                onMedalRotationChanged?.invoke(next)
            }
        )
        if (medalSourceBitmap != null) {
            OutlinedButton(
                onClick = { showMedalCropEditor = !showMedalCropEditor },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (showMedalCropEditor) "Fermer le cadrage" else "Cadrer la médaille")
            }
        }
        if (showMedalCropEditor && medalSourceBitmap != null) {
            MedalCropEditor(
                bitmap = medalSourceBitmap,
                shape = medalCropShape,
                rotationDeg = medalRotationDeg,
                onShapeChange = { newShape ->
                    medalCropShape = newShape
                    setMedalCropShape(context, race.id, newShape)
                },
                onRotate90 = {
                    val next = (medalRotationDeg + 90) % 360
                    medalRotationDeg = next
                    setMedalRotationDeg(context, race.id, next)
                    onMedalRotationChanged?.invoke(next)
                },
                onConfirmCrop = { croppedBitmap, confirmedShape ->
                    val outDir = File(context.filesDir, "medal_crops").apply { mkdirs() }
                    val outFile = File(outDir, "medaille_${race.id}_${System.currentTimeMillis()}.png")
                    outFile.outputStream().use { out ->
                        croppedBitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
                    }
                    val savedPath = outFile.absolutePath
                    medalCropShape = confirmedShape
                    setMedalCropShape(context, race.id, confirmedShape)
                    medalPhotoPath = savedPath
                    medalRotationDeg = 0
                    setMedalRotationDeg(context, race.id, 0)
                    onMedalRotationChanged?.invoke(0)
                    showMedalCropEditor = false
                    onSaveRace(buildUpdated(newMedal = savedPath))
                }
            )
        }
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
    var rotationVersion by remember { mutableIntStateOf(0) }

    Box(modifier = modifier.fillMaxSize().background(palette.screenGradient).statusBarsPadding().navigationBarsPadding()) {
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Button(onClick = { playClick(); onBack() }, shape = RoundedCornerShape(50), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFBBF24), contentColor = Color(0xFF141414))) { Text("← Cockpit", fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold) }
                Text("Courses officielles", style = MaterialTheme.typography.titleLarge, fontFamily = titleFontFamily, color = if (palette.isDark) Color(0xFFFFFBF2) else palette.textPrimary)
                Text("${officialActivities.size}", fontFamily = titleFontFamily, fontWeight = FontWeight.ExtraBold, color = Color(0xFFFBBF24))
            }
            for (act in officialActivities) {
                val actKey = buildOfficialRaceKey(act)
                val linkedRace = savedRaces.firstOrNull { it.id == actKey || (it.name.equals(act.title, true) && it.dateLabel.equals(act.date, true)) }
                val targetId = linkedRace?.id ?: actKey
                val isExpanded = expandedRaceId == targetId
                val currentRot = remember(targetId, rotationVersion) { getMedalRotationDeg(context, targetId) }
                val bibBmp = rememberLocalPhotoBitmap(linkedRace?.bibPhotoPath)
                val medalBmp = rememberLocalPhotoBitmap(linkedRace?.medalPhotoPath, currentRot)
                val actCleanPace = act.pace.trim().removeSuffix("/km").trim()
                val actCleanKcal = act.caloriesKcal.trim()
                    .takeIf { it.isNotBlank() && it != "0" }
                    ?.let { if (it.endsWith("kcal", ignoreCase = true)) it else "$it kcal" }
                val fallbackTimeInfo = listOfNotNull(
                    act.durationSec.trim().takeIf { it.isNotBlank() },
                    actCleanPace.takeIf { it.isNotBlank() }?.let { "$it/km" },
                    actCleanKcal
                ).joinToString(" • ")
                val editableRace = linkedRace ?: OfficialRace(
                    id = actKey,
                    name = act.title,
                    dateLabel = act.date,
                    bibNumber = "",
                    categoryRank = "",
                    distanceLabel = act.distanceKm.takeIf { it.isNotBlank() && it != "0,00" }?.let { "$it km" }.orEmpty(),
                    location = "",
                    targetTime = fallbackTimeInfo,
                    notes = ""
                )

                StyledSurfaceCard(modifier = Modifier.fillMaxWidth().clickable { playClick(); expandedRaceId = if (isExpanded) null else targetId }, border = BorderStroke(1.5.dp, if (isExpanded) Color(0xFFFBBF24) else palette.borderColor), solidColor = palette.subCardBg, gradient = palette.subCardGradient) {
                    Row(modifier = Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Column(modifier = Modifier.weight(1.38f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(editableRace.name, style = MaterialTheme.typography.bodyLarge, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                            Text(formatCategoryAndRankLabel(editableRace.dateLabel, editableRace.categoryRank), style = MaterialTheme.typography.labelMedium, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.accentGreen)
                            Text("${editableRace.dateLabel} • ${editableRace.distanceLabel}", style = MaterialTheme.typography.bodySmall, fontFamily = bodyFontFamily, color = palette.textSecondary)
                            val displayStats = editableRace.targetTime.ifBlank { fallbackTimeInfo }
                            if (displayStats.isNotBlank()) {
                                Text(displayStats, style = MaterialTheme.typography.labelMedium, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.accentBlue)
                            }
                        }
                        Column(modifier = Modifier.weight(0.82f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (bibBmp != null) Image(bibBmp, "Dossard", contentScale = ContentScale.Fit, modifier = Modifier.fillMaxWidth().height(68.dp))
                            if (medalBmp != null) Image(medalBmp, "Médaille", contentScale = ContentScale.Crop, modifier = Modifier.size(72.dp).clip(CircleShape))
                        }
                    }
                }
                if (isExpanded) {
                    OfficialRaceDetailEditor(editableRace, palette, titleFontFamily, bodyFontFamily, onSaveRace, { rotationVersion += 1 })
                }
            }
        }
    }
}

private enum class CockpitPage(val menuLabel: String) {
    FETE_METEO("Fête, Objectif & Météo"),
    JEUNE("Jeûne intermittent"),
    CALENDRIER_JEUNE("Calendrier jeûnes"),
    KM_ANNUELS("Km annuels (Run/Vélo/Rando)"),
    SANTE("Santé & Biométrie"),
    COURSE("Course à pied"),
    VELO("Vélo"),
    MUSCU("Musculation"),
    YOGA("Yoga"),
    RANDO("Randonnée"),
    PARTAGE("Partage Story"),
    PARAMETRES("Paramètres GitHub")
}

@Composable
fun CockpitScreen(
    viewModel: CockpitViewModel,
    endpointUrl: String,
    autoRefreshMinutes: Long = 15L,
    githubTokenStore: GitHubTokenStore? = null,
    githubSecretsUpdater: GitHubSecretsUpdater? = null,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current
    val playClick = rememberCustomClickSound("clic_cockpit")
    val prefs = remember { context.getSharedPreferences("cockpit_prefs", Context.MODE_PRIVATE) }
    var isDarkMode by rememberSaveable { mutableStateOf(prefs.getBoolean("cockpit_dark_mode", true)) }
    val palette = remember(isDarkMode) { cockpitPalette(isDarkMode) }
    val titleFontFamily = rememberTitleFontFamily()
    val bodyFontFamily = rememberBodyFontFamily()

    val effectiveTokenStore = remember(context, githubTokenStore) { githubTokenStore ?: GitHubTokenStore(context) }
    val effectiveSecretsUpdater = remember(effectiveTokenStore, githubSecretsUpdater) { githubSecretsUpdater ?: GitHubSecretsUpdater(effectiveTokenStore) }

    var weeklyDays by remember(context) { mutableStateOf(loadWeeklyWeatherFromCache(context)) }
    var tracesByDiscipline by remember(context) { mutableStateOf(loadTracesFromCache(context)) }
    var cachedAgendaWeather by remember(context) { mutableStateOf(loadAgendaAndWeatherCache(context)) }
    var officialRaces by remember(context) { mutableStateOf(loadOrRestoreOfficialRaces(context)) }
    var showOfficialRacePage by rememberSaveable { mutableStateOf(false) }
    var currentPage by rememberSaveable { mutableStateOf(CockpitPage.FETE_METEO) }

    var fastingMonth by remember { mutableStateOf(YearMonth.now()) }
    var fastingCalendarVersion by remember { mutableIntStateOf(0) }
    var editingFastingDay by remember { mutableStateOf<Int?>(null) }
    var fastingHoursInput by remember { mutableStateOf("") }

    fun navigatePageByOffset(delta: Int) {
        val pages = CockpitPage.values()
        val currentIdx = pages.indexOf(currentPage).coerceAtLeast(0)
        val nextIdx = (currentIdx + delta).coerceIn(0, pages.lastIndex)
        if (nextIdx != currentIdx) { playClick(); currentPage = pages[nextIdx] }
    }

    if (!showOfficialRacePage && currentPage != CockpitPage.FETE_METEO) {
        BackHandler(enabled = true) { playClick(); currentPage = CockpitPage.FETE_METEO }
    }

    val officialActivities = remember(state.payload.activities) { state.payload.activities.filter(::isOfficialRaceActivity) }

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
        saveAgendaAndWeatherCache(context, state.payload.agenda, state.payload.weatherSaintMaurice, state.payload.weatherGrasse)
        val refreshed = loadAgendaAndWeatherCache(context)
        if (refreshed.agenda.nameDay.isNotBlank() || refreshed.agenda.goals.isNotEmpty() || refreshed.weatherLeft.slots.isNotEmpty()) {
            cachedAgendaWeather = refreshed
        }
    }

    suspend fun refreshWeekly() {
        val fetched = fetchWeeklyWeatherForDevice(context)
        if (fetched.isNotEmpty()) { weeklyDays = fetched; saveWeeklyWeatherToCache(context, fetched) }
    }

    suspend fun refreshTraces() {
        val fetched = fetchGarminTracesFromGitHub(context)
        if (fetched.isNotEmpty()) tracesByDiscipline = fetched
    }

    fun triggerFullSync() {
        viewModel.reloadFromCache()
        loadTracesFromCache(context).takeIf { it.isNotEmpty() }?.let { tracesByDiscipline = it }
        loadWeeklyWeatherFromCache(context).takeIf { it.isNotEmpty() }?.let { weeklyDays = it }
        val restoredRaces = loadOrRestoreOfficialRaces(context)
        if (restoredRaces.isNotEmpty()) officialRaces = mergeRacesParallel(officialRaces, restoredRaces)
        if (endpointUrl.isNotBlank()) viewModel.refresh(endpointUrl)
        coroutineScope.launch { refreshWeekly(); refreshTraces() }
    }

    LaunchedEffect(context) { triggerFullSync() }

    DisposableEffect(lifecycleOwner, endpointUrl, context) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) triggerFullSync() }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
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
        BackHandler(enabled = true) { playClick(); showOfficialRacePage = false }
        OfficialRacesPage(
            officialActivities = officialActivities,
            savedRaces = officialRaces,
            palette = palette,
            titleFontFamily = titleFontFamily,
            bodyFontFamily = bodyFontFamily,
            onBack = { showOfficialRacePage = false },
            onSaveRace = { updatedRace ->
                val updatedList = if (officialRaces.any { it.id == updatedRace.id }) officialRaces.map { if (it.id == updatedRace.id) updatedRace else it } else listOf(updatedRace) + officialRaces
                officialRaces = updatedList
                saveOfficialRacesWithAutoBackup(context, updatedList, includePhotosInBackup = true)
            },
            onReplaceAllRaces = { merged ->
                officialRaces = merged
                saveOfficialRacesWithAutoBackup(context, merged, includePhotosInBackup = true)
            },
            modifier = modifier
        )
        return
    }

    val payload = state.payload
    val effectiveAgenda = AgendaContext(
        dateLabel = payload.agenda.dateLabel.ifBlank { cachedAgendaWeather.agenda.dateLabel },
        nameDay = payload.agenda.nameDay.ifBlank { cachedAgendaWeather.agenda.nameDay },
        schoolHolidays = payload.agenda.schoolHolidays.ifBlank { cachedAgendaWeather.agenda.schoolHolidays },
        goals = payload.agenda.goals.ifEmpty { cachedAgendaWeather.agenda.goals }
    )
    val effectiveWeatherLeft = WeatherLocationBlock(
        city = payload.weatherSaintMaurice.city.ifBlank { cachedAgendaWeather.weatherLeft.city.ifBlank { "Saint-Maurice" } },
        slots = payload.weatherSaintMaurice.slots.ifEmpty { cachedAgendaWeather.weatherLeft.slots }
    )
    val effectiveWeatherRight = WeatherLocationBlock(
        city = payload.weatherGrasse.city.ifBlank { cachedAgendaWeather.weatherRight.city.ifBlank { "Grasse" } },
        slots = payload.weatherGrasse.slots.ifEmpty { cachedAgendaWeather.weatherRight.slots }
    )
    val health = payload.health
    val activities = payload.activities
    val sortedDisciplines = remember(payload.disciplines) { orderedDisciplines(payload.disciplines) }
    val hasAnyData = payload.rawJson.isNotBlank() || health.date.isNotBlank() || activities.isNotEmpty() || sortedDisciplines.isNotEmpty() || effectiveAgenda.nameDay.isNotBlank() || effectiveWeatherLeft.slots.isNotEmpty() || weeklyDays.isNotEmpty()
    val dateLabelText = effectiveAgenda.dateLabel.ifBlank { formatFrenchDayMonthYear() }

    val currentYear = remember { LocalDate.now().year }
    val runMonthlyKm = remember(activities, currentYear) { computeMonthlyDistancesByGroup(activities, "course", currentYear) }
    val bikeMonthlyKm = remember(activities, currentYear) { computeMonthlyDistancesByGroup(activities, "velo", currentYear) }
    val hikeMonthlyKm = remember(activities, currentYear) { computeMonthlyDistancesByGroup(activities, "randonnee", currentYear) }

    val fastingState = remember(context, fastingCalendarVersion) { loadFastingState(context) }
    val fastingMonthRecords = remember(context, fastingMonth, fastingState, fastingCalendarVersion) {
        computeFastingMonthRecords(context, fastingState, fastingMonth)
    }

    if (editingFastingDay != null) {
        val day = editingFastingDay!!
        AlertDialog(
            onDismissRequest = { editingFastingDay = null },
            title = { Text("Jeûne du $day/${fastingMonth.monthValue}/${fastingMonth.year}", fontFamily = bodyFontFamily) },
            text = {
                OutlinedTextField(
                    value = fastingHoursInput,
                    onValueChange = { fastingHoursInput = it },
                    singleLine = true,
                    label = { Text("Heures (vide = supprimer)") }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val parsed = fastingHoursInput.trim().replace(",", ".").toFloatOrNull()
                    saveManualFastingDayHours(context, fastingMonth, day, parsed)
                    fastingCalendarVersion++
                    editingFastingDay = null
                }) { Text("Valider") }
            },
            dismissButton = { TextButton(onClick = { editingFastingDay = null }) { Text("Annuler") } }
        )
    }

    val density = LocalDensity.current
    val swipeThresholdPx = remember(density) { with(density) { 56.dp.toPx() } }
    var horizontalDragTotal by remember { mutableFloatStateOf(0f) }
    var verticalDragTotal by remember { mutableFloatStateOf(0f) }
    var swipeTriggeredInGesture by remember { mutableStateOf(false) }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = true,
        drawerContent = {
            ModalDrawerSheet(drawerContainerColor = palette.cardBg, drawerContentColor = Color(0xFFFFFBF2), modifier = Modifier.width(295.dp)) {
                Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        HeaderAppAvatar(palette = palette)
                        Column {
                            Text("Cockpit Garmin", style = MaterialTheme.typography.titleMedium, fontFamily = titleFontFamily, fontWeight = FontWeight.Bold, color = Color(0xFFFFFBF2))
                            Text("Navigation & affichage", style = MaterialTheme.typography.bodySmall, fontFamily = bodyFontFamily, color = Color(0xFFE7D8C1))
                        }
                    }
                    HorizontalDivider(color = Color(0xFF7F1D1D))
                    NavigationDrawerItem(
                        icon = { Icon(Icons.Rounded.Star, null, tint = palette.textPrimary) },
                        label = { Text("Courses officielles (${officialActivities.size})", fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.textPrimary) },
                        selected = false,
                        onClick = { playClick(); coroutineScope.launch { drawerState.close() }; showOfficialRacePage = true },
                        shape = RoundedCornerShape(50),
                        colors = NavigationDrawerItemDefaults.colors(unselectedContainerColor = palette.subCardBg)
                    )
                    CockpitPage.values().forEach { page ->
                        val isSelected = currentPage == page
                        val pageIcon = when (page) {
                            CockpitPage.FETE_METEO, CockpitPage.CALENDRIER_JEUNE, CockpitPage.KM_ANNUELS -> Icons.Rounded.DateRange
                            CockpitPage.JEUNE, CockpitPage.SANTE, CockpitPage.YOGA -> Icons.Rounded.Favorite
                            CockpitPage.COURSE -> Icons.Rounded.PlayArrow
                            CockpitPage.VELO -> Icons.Rounded.Refresh
                            CockpitPage.MUSCU -> Icons.Rounded.Star
                            CockpitPage.RANDO -> Icons.Rounded.CheckCircle
                            CockpitPage.PARTAGE -> Icons.Rounded.Share
                            CockpitPage.PARAMETRES -> Icons.Rounded.Info
                        }
                        NavigationDrawerItem(
                            icon = { Icon(pageIcon, null, tint = if (isSelected) palette.pillSelectedText else palette.accentRed) },
                            label = { Text(page.menuLabel, fontFamily = bodyFontFamily, fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold, color = if (isSelected) palette.pillSelectedText else palette.textPrimary) },
                            selected = isSelected,
                            onClick = { playClick(); currentPage = page; coroutineScope.launch { drawerState.close() } },
                            shape = RoundedCornerShape(50),
                            colors = NavigationDrawerItemDefaults.colors(selectedContainerColor = palette.pillSelectedBg, unselectedContainerColor = palette.subCardBg)
                        )
                    }
                    NavigationDrawerItem(
                        icon = { Icon(Icons.Rounded.Info, null, tint = palette.accentAmber) },
                        label = { Text(if (isDarkMode) "Passer en mode Clair" else "Passer en mode Sombre", fontFamily = bodyFontFamily, color = palette.textPrimary) },
                        selected = false,
                        onClick = { playClick(); val next = !isDarkMode; isDarkMode = next; prefs.edit().putBoolean("cockpit_dark_mode", next).apply(); coroutineScope.launch { drawerState.close() } },
                        shape = RoundedCornerShape(50),
                        colors = NavigationDrawerItemDefaults.colors(unselectedContainerColor = palette.subCardBg)
                    )
                    NavigationDrawerItem(
                        icon = { Icon(Icons.Rounded.Refresh, null, tint = palette.accentGreen) },
                        label = { Text(if (state.isLoading) "Actualisation en cours..." else "Actualiser maintenant", fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.textPrimary) },
                        selected = false,
                        onClick = { playClick(); if (!state.isLoading) { viewModel.refresh(endpointUrl); coroutineScope.launch { refreshWeekly(); refreshTraces(); drawerState.close() } } },
                        shape = RoundedCornerShape(50),
                        colors = NavigationDrawerItemDefaults.colors(unselectedContainerColor = Color(0xFFFBBF24))
                    )
                }
            }
        }
    ) {
        BoxWithConstraints(modifier = modifier.fillMaxSize().background(palette.screenGradient).statusBarsPadding().navigationBarsPadding()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(currentPage, swipeThresholdPx) {
                        detectHorizontalDragGestures(
                            onDragStart = { horizontalDragTotal = 0f; verticalDragTotal = 0f; swipeTriggeredInGesture = false },
                            onDragEnd = { horizontalDragTotal = 0f; verticalDragTotal = 0f; swipeTriggeredInGesture = false },
                            onDragCancel = { horizontalDragTotal = 0f; verticalDragTotal = 0f; swipeTriggeredInGesture = false },
                            onHorizontalDrag = { change, dragAmount ->
                                horizontalDragTotal += dragAmount
                                verticalDragTotal += abs(change.position.y - change.previousPosition.y)
                                if (!swipeTriggeredInGesture && abs(horizontalDragTotal) >= swipeThresholdPx && abs(horizontalDragTotal) > abs(verticalDragTotal) * 1.15f) {
                                    swipeTriggeredInGesture = true
                                    navigatePageByOffset(if (horizontalDragTotal < 0f) +1 else -1)
                                }
                            }
                        )
                    }
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StyledSurfaceCard(modifier = Modifier.fillMaxWidth(), border = BorderStroke(1.5.dp, palette.borderColor), solidColor = palette.cardBg, gradient = palette.cardGradient) {
                    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        HeaderAppAvatar(palette = palette, onClick = { playClick(); coroutineScope.launch { drawerState.open() } })
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Cockpit suivie activités & biométrie", style = MaterialTheme.typography.titleMedium, fontFamily = titleFontFamily, fontWeight = FontWeight.Bold, color = Color(0xFFFFFBF2), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            SectionBadgePill(if (state.isLoading) "Synchronisation en cours..." else currentPage.menuLabel, if (state.isLoading) palette.accentAmber else palette.accentRed, bodyFontFamily)
                        }
                        Box(modifier = Modifier.clip(RoundedCornerShape(50)).background(Color(0xFFFBBF24)).clickable { playClick(); coroutineScope.launch { drawerState.open() } }.padding(horizontal = 10.dp, vertical = 6.dp)) {
                            Text("Menu", style = MaterialTheme.typography.labelSmall, fontFamily = titleFontFamily, fontWeight = FontWeight.ExtraBold, color = Color(0xFF141414))
                        }
                    }
                }

                when {
                    currentPage == CockpitPage.PARAMETRES -> {
                        GitHubGarminSettingsSection(
                            tokenStore = effectiveTokenStore,
                            secretsUpdater = effectiveSecretsUpdater,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    currentPage == CockpitPage.JEUNE -> IntermittentFastingPage(
                        palette = palette,
                        titleFontFamily = titleFontFamily,
                        bodyFontFamily = bodyFontFamily,
                        playClick = playClick,
                        onOpenCalendar = { currentPage = CockpitPage.CALENDRIER_JEUNE },
                        modifier = Modifier.fillMaxWidth()
                    )
                    currentPage == CockpitPage.CALENDRIER_JEUNE -> FastingCalendarPage(
                        yearMonth = fastingMonth,
                        records = fastingMonthRecords,
                        palette = palette,
                        titleFontFamily = titleFontFamily,
                        bodyFontFamily = bodyFontFamily,
                        onPreviousMonth = { fastingMonth = fastingMonth.minusMonths(1) },
                        onNextMonth = { fastingMonth = fastingMonth.plusMonths(1) },
                        onSelectDay = { day ->
                            editingFastingDay = day
                            fastingHoursInput = fastingMonthRecords.firstOrNull { it.dayOfMonth == day }?.hours?.let { String.format(Locale.ROOT, "%.1f", it) } ?: ""
                        },
                        onBack = { currentPage = CockpitPage.JEUNE },
                        modifier = Modifier.fillMaxWidth()
                    )
                    currentPage == CockpitPage.KM_ANNUELS -> AnnualVolumeStatsPage(
                        year = currentYear,
                        runMonthlyKm = runMonthlyKm,
                        bikeMonthlyKm = bikeMonthlyKm,
                        hikeMonthlyKm = hikeMonthlyKm,
                        palette = palette,
                        titleFontFamily = titleFontFamily,
                        bodyFontFamily = bodyFontFamily,
                        onBack = { currentPage = CockpitPage.FETE_METEO },
                        modifier = Modifier.fillMaxWidth()
                    )
                    currentPage == CockpitPage.PARTAGE -> StoryShareCard(health, activities, sortedDisciplines, dateLabelText, palette, titleFontFamily, bodyFontFamily, playClick, Modifier.fillMaxWidth())
                    state.isLoading && !hasAnyData -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { CircularProgressIndicator(color = Color(0xFFFBBF24)); Text("Récupération des données...", fontFamily = bodyFontFamily) }
                    !hasAnyData -> StyledSurfaceCard(modifier = Modifier.fillMaxWidth(), border = BorderStroke(1.5.dp, palette.borderColor), solidColor = palette.subCardBg, gradient = palette.subCardGradient) { Text("En attente de données", modifier = Modifier.padding(14.dp), fontFamily = bodyFontFamily, color = palette.textPrimary) }
                    else -> {
                        if (currentPage == CockpitPage.FETE_METEO) {
                            TopFeteVacancesObjectifRow(effectiveAgenda, dateLabelText, palette, titleFontFamily, bodyFontFamily)
                            WeatherSplitRow(effectiveWeatherLeft, effectiveWeatherRight, weeklyDays, palette, titleFontFamily, bodyFontFamily, { if (endpointUrl.isNotBlank()) viewModel.refresh(endpointUrl) })
                        }
                        if (currentPage == CockpitPage.SANTE) {
                            HealthHorizontalStrip(health, activities, palette, titleFontFamily, bodyFontFamily, Modifier.fillMaxWidth())
                        }
                        val visibleDisciplines = remember(sortedDisciplines, currentPage) {
                            when (currentPage) {
                                CockpitPage.COURSE -> sortedDisciplines.filter { disciplineGroupKey(it.key, it.title) == "course" }
                                CockpitPage.VELO -> sortedDisciplines.filter { disciplineGroupKey(it.key, it.title) == "velo" }
                                CockpitPage.MUSCU -> sortedDisciplines.filter { isStrengthDiscipline(it.key, it.title) }
                                CockpitPage.YOGA -> sortedDisciplines.filter { "${it.key.lowercase(Locale.FRANCE)} ${it.title.lowercase(Locale.FRANCE)}".contains("yoga") }
                                CockpitPage.RANDO -> sortedDisciplines.filter { disciplineGroupKey(it.key, it.title) == "randonnee" }
                                else -> emptyList()
                            }
                        }
                        if (visibleDisciplines.isNotEmpty()) ActivitiesStackColumn(visibleDisciplines, tracesByDiscipline, palette, titleFontFamily, bodyFontFamily, Modifier.fillMaxWidth())
                    }
                }

                if (payload.summaryText.startsWith("Erreur")) {
                    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF3B1A22))) {
                        Text(payload.summaryText, modifier = Modifier.padding(12.dp), fontFamily = bodyFontFamily, color = Color(0xFFFECACA))
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun TopFeteVacancesObjectifRow(agenda: AgendaContext, dateDisplay: String, palette: CockpitPalette, titleFontFamily: FontFamily, bodyFontFamily: FontFamily, modifier: Modifier = Modifier) {
    val playClick = rememberCustomClickSound("clic_cockpit")
    var goalIndex by rememberSaveable { mutableIntStateOf(0) }
    val safeGoal = agenda.goals.getOrNull(goalIndex.coerceIn(0, (agenda.goals.size - 1).coerceAtLeast(0)))
    StyledSurfaceCard(modifier = modifier.fillMaxWidth(), border = BorderStroke(1.5.dp, palette.borderColor), solidColor = palette.cardBg, gradient = palette.cardGradient) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
            if (maxWidth < 560.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FeteEtVacancesGroupBox(dateDisplay, agenda.nameDay.ifBlank { "Non renseignée" }, agenda.schoolHolidays.ifBlank { "Hors période" }, true, palette, titleFontFamily, bodyFontFamily)
                    ObjectifDetailBox(safeGoal, agenda.goals.size, goalIndex, { playClick(); if (agenda.goals.isNotEmpty()) goalIndex = (goalIndex + 1) % agenda.goals.size }, palette, titleFontFamily, bodyFontFamily)
                }
            } else {
                Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FeteEtVacancesGroupBox(dateDisplay, agenda.nameDay.ifBlank { "Non renseignée" }, agenda.schoolHolidays.ifBlank { "Hors période" }, false, palette, titleFontFamily, bodyFontFamily, Modifier.weight(1f).fillMaxHeight())
                    ObjectifDetailBox(safeGoal, agenda.goals.size, goalIndex, { playClick(); if (agenda.goals.isNotEmpty()) goalIndex = (goalIndex + 1) % agenda.goals.size }, palette, titleFontFamily, bodyFontFamily, Modifier.weight(1.25f).fillMaxHeight())
                }
            }
        }
    }
}

@Composable
private fun FeteEtVacancesGroupBox(dateDisplay: String, nameDay: String, holidays: String, stackVertically: Boolean, palette: CockpitPalette, titleFontFamily: FontFamily, bodyFontFamily: FontFamily, modifier: Modifier = Modifier) {
    val safeDateText = dateDisplay.ifBlank { formatFrenchDayMonthYear() }
    val moonPhase = remember(safeDateText) { computeMoonPhaseForDate(parseFlexibleLocalDate(safeDateText) ?: LocalDate.now()) }
    StyledSurfaceCard(modifier = modifier, border = BorderStroke(1.5.dp, palette.borderColor), solidColor = palette.subCardBg, gradient = palette.subCardGradient) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth().then(if (!stackVertically) Modifier.weight(1f) else Modifier), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SectionBadgePill("FÊTE", palette.accentPurple, titleFontFamily, Icons.Rounded.Star)
                    Text(safeDateText, style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, color = palette.textMuted)
                    Text(nameDay, style = MaterialTheme.typography.bodyMedium, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                }
                StyledSurfaceCard(modifier = Modifier.width(92.dp), shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, palette.borderColor), solidColor = palette.deepSubCardBg, gradient = palette.deepSubCardGradient) {
                    Column(modifier = Modifier.fillMaxWidth().padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(moonPhase.emoji, fontSize = 28.sp)
                        Text(moonPhase.label, fontSize = 10.sp, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${moonPhase.illuminationPct}%", fontSize = 9.sp, fontFamily = bodyFontFamily, color = palette.textMuted)
                    }
                }
            }
            HorizontalDivider(color = palette.dividerColor)
            Column(modifier = Modifier.fillMaxWidth().then(if (!stackVertically) Modifier.weight(1f) else Modifier), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SectionBadgePill("VACANCES", palette.accentAmber, titleFontFamily, Icons.Rounded.DateRange)
                Text(holidays, style = MaterialTheme.typography.bodySmall, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.textPrimary)
            }
        }
    }
}

@Composable
private fun ObjectifDetailBox(goal: RaceGoal?, totalGoals: Int, goalIndex: Int, onNextGoal: () -> Unit, palette: CockpitPalette, titleFontFamily: FontFamily, bodyFontFamily: FontFamily, modifier: Modifier = Modifier) {
    StyledSurfaceCard(modifier = modifier, border = BorderStroke(1.5.dp, palette.borderColor), solidColor = palette.subCardBg, gradient = palette.subCardGradient) {
        Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                SectionBadgePill("OBJECTIF", palette.accentBlue, titleFontFamily, Icons.Rounded.CheckCircle)
                if (totalGoals > 1) {
                    Box(modifier = Modifier.clip(RoundedCornerShape(50)).background(Color(0xFFFBBF24)).clickable(onClick = onNextGoal).padding(horizontal = 8.dp, vertical = 3.dp)) {
                        Text("${goalIndex + 1}/$totalGoals →", style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = Color(0xFF141414))
                    }
                }
            }
            if (goal != null) {
                Text(goal.title, style = MaterialTheme.typography.bodyMedium, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                val meta = listOfNotNull(goal.countdown.takeIf { it.isNotBlank() }, goal.dateTime.takeIf { it.isNotBlank() }, goal.location.takeIf { it.isNotBlank() }).joinToString(" • ")
                if (meta.isNotBlank()) Text(meta, style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, color = palette.textSecondary)
                if (goal.description.isNotBlank()) Text(goal.description, style = MaterialTheme.typography.bodySmall, fontFamily = bodyFontFamily, color = palette.textMuted)
            } else {
                Text("Aucun objectif planifié", style = MaterialTheme.typography.bodySmall, fontFamily = bodyFontFamily, color = palette.textMuted)
            }
        }
    }
}

@Composable
private fun WeatherSplitRow(weatherLeft: WeatherLocationBlock, weatherRight: WeatherLocationBlock, weeklyDays: List<WeeklyDayWeather>, palette: CockpitPalette, titleFontFamily: FontFamily, bodyFontFamily: FontFamily, onCitySelected: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val playClick = rememberCustomClickSound("clic_cockpit")
    val prefs = remember { context.getSharedPreferences("cockpit_prefs", Context.MODE_PRIVATE) }
    var showCityDialog by remember { mutableStateOf(false) }
    var cityInput by remember { mutableStateOf(prefs.getString("selected_weather_city", "Grasse") ?: "Grasse") }
    if (showCityDialog) {
        AlertDialog(onDismissRequest = { showCityDialog = false }, title = { Text("Ville du 2e bloc météo", fontFamily = bodyFontFamily) }, text = { OutlinedTextField(cityInput, { cityInput = it }, singleLine = true, label = { Text("Nom de la ville") }) }, confirmButton = { TextButton(onClick = { playClick(); prefs.edit().putString("selected_weather_city", cityInput.trim().ifBlank { "Grasse" }).apply(); showCityDialog = false; onCitySelected() }) { Text("Valider") } }, dismissButton = { TextButton(onClick = { playClick(); showCityDialog = false }) { Text("Annuler") } })
    }
    StyledSurfaceCard(modifier = modifier.fillMaxWidth(), border = BorderStroke(1.5.dp, palette.borderColor), solidColor = palette.cardBg, gradient = palette.cardGradient) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
            if (maxWidth < 620.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    TwoMeteoCard(weatherLeft, weatherRight, palette, titleFontFamily, bodyFontFamily, { playClick(); showCityDialog = true })
                    MeteoSemaineCard(weatherLeft.city.ifBlank { "POSITION" }, weeklyDays, palette, titleFontFamily, bodyFontFamily)
                }
            } else {
                Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TwoMeteoCard(weatherLeft, weatherRight, palette, titleFontFamily, bodyFontFamily, { playClick(); showCityDialog = true }, Modifier.weight(1.05f).fillMaxHeight())
                    MeteoSemaineCard(weatherLeft.city.ifBlank { "POSITION" }, weeklyDays, palette, titleFontFamily, bodyFontFamily, Modifier.weight(1.25f).fillMaxHeight())
                }
            }
        }
    }
}

@Composable
private fun TwoMeteoCard(weatherLeft: WeatherLocationBlock, weatherRight: WeatherLocationBlock, palette: CockpitPalette, titleFontFamily: FontFamily, bodyFontFamily: FontFamily, onEditCity2: () -> Unit, modifier: Modifier = Modifier) {
    StyledSurfaceCard(modifier = modifier, border = BorderStroke(1.5.dp, palette.borderColor), solidColor = palette.subCardBg, gradient = palette.subCardGradient) {
        Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                SectionBadgePill("2 MÉTÉO", palette.accentBlue, titleFontFamily, Icons.Rounded.Info)
                Box(modifier = Modifier.clip(RoundedCornerShape(50)).background(palette.deepSubCardBg).clickable(onClick = onEditCity2).padding(horizontal = 8.dp, vertical = 3.dp)) { Text("Ville 2", style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.textPrimary) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WeatherMiniColumn(weatherLeft, palette.accentBlue, palette, bodyFontFamily, Modifier.weight(1f))
                WeatherMiniColumn(weatherRight, palette.accentGreen, palette, bodyFontFamily, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun WeatherMiniColumn(block: WeatherLocationBlock, titleColor: Color, palette: CockpitPalette, bodyFontFamily: FontFamily, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(block.city, style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = titleColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (block.slots.isEmpty()) Text("En attente", style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, color = palette.textMuted)
        else Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            for (slot in block.slots.take(2)) {
                StyledSurfaceCard(modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, palette.dividerColor), solidColor = palette.deepSubCardBg, gradient = palette.deepSubCardGradient) {
                    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp, horizontal = 3.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(slot.hour, style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, color = palette.textSecondary)
                        Text(slot.condition.ifBlank { "🌤️" }, fontSize = 18.sp)
                        Text(slot.tempC, style = MaterialTheme.typography.labelLarge, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.accentRed)
                        if (slot.rainPct.isNotBlank()) Text(slot.rainPct, fontSize = 10.sp, fontFamily = bodyFontFamily, color = palette.textSecondary)
                    }
                }
            }
        }
    }
}

@Composable
private fun MeteoSemaineCard(locationLabel: String, days: List<WeeklyDayWeather>, palette: CockpitPalette, titleFontFamily: FontFamily, bodyFontFamily: FontFamily, modifier: Modifier = Modifier) {
    StyledSurfaceCard(modifier = modifier, border = BorderStroke(1.5.dp, palette.borderColor), solidColor = palette.subCardBg, gradient = palette.subCardGradient) {
        Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                SectionBadgePill("MÉTÉO SEMAINE • $locationLabel", palette.accentBlue, titleFontFamily)
                Text("7 j", style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.textMuted)
            }
            if (days.isEmpty()) Text("Chargement des prévisions sur 7 jours...", style = MaterialTheme.typography.bodySmall, fontFamily = bodyFontFamily, color = palette.textMuted)
            else Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (day in days.take(7)) {
                    StyledSurfaceCard(modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, palette.dividerColor), solidColor = palette.deepSubCardBg, gradient = palette.deepSubCardGradient) {
                        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp, horizontal = 2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(day.dayShort, style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                            Text(day.icon, fontSize = 16.sp)
                            Text("${day.maxTemp}/${day.minTemp}", fontSize = 10.sp, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.accentRed)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HealthHorizontalStrip(health: HealthSnapshot, activities: List<ActivityItem>, palette: CockpitPalette, titleFontFamily: FontFamily, bodyFontFamily: FontFamily, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val fastingState = remember(context) { loadFastingState(context) }
    val todayFastingLabel = remember(fastingState) { computeTodayFastingSummary(fastingState, System.currentTimeMillis()) }
    val todayShortDate = remember { val now = LocalDate.now(); String.format(Locale.FRANCE, "%02d/%02d", now.dayOfMonth, now.monthValue) }

    val sleepGroup = HealthBlockGroup("sleep", "SOMMEIL", palette.accentPurple, Icons.Rounded.Refresh, buildList {
        if (health.sleepHours.isNotBlank()) add(HealthMetricEntry("Sommeil", formatSleepHoursMinutes(health.sleepHours), health.sleepDate))
        if (health.hrvMs.isNotBlank()) add(HealthMetricEntry("VFC", "${health.hrvMs} ms", health.hrvDate))
        if (health.bodyBattery.isNotBlank()) add(HealthMetricEntry("Body Battery", health.bodyBattery, health.bodyBatteryDate))
        if (health.stress.isNotBlank()) add(HealthMetricEntry("Stress", health.stress, health.stressDate))
    })
    val cardioGroup = HealthBlockGroup("cardio", "CARDIO", palette.accentRed, Icons.Rounded.Favorite, buildList {
        if (health.restingHrBpm.isNotBlank()) add(HealthMetricEntry("FC repos", "${health.restingHrBpm} bpm", health.restingHrDate))
        if (health.bloodPressure.isNotBlank()) add(HealthMetricEntry("Tension", health.bloodPressure, health.bloodPressureDate))
        if (health.spo2Pct.isNotBlank()) add(HealthMetricEntry("SpO2", "${health.spo2Pct} %", health.spo2Date))
    })
    val activityGroup = HealthBlockGroup("activities", "ACTIVITÉS", palette.accentAmber, Icons.Rounded.PlayArrow, buildList {
        if (health.steps.isNotBlank()) add(HealthMetricEntry("Pas", health.steps, health.stepsDate))
        if (health.caloriesKcal.isNotBlank()) add(HealthMetricEntry("Dépense", "${health.caloriesKcal} kcal", health.caloriesDate))
        if (health.hydrationL.isNotBlank()) add(HealthMetricEntry("Hydratation", "${health.hydrationL} L", health.hydrationDate))
    })
    val perfGroup = HealthBlockGroup("performance", "PERFORMANCE", palette.accentBlue, Icons.Rounded.Star, buildList {
        if (health.vo2Max.isNotBlank()) add(HealthMetricEntry("VO2 max", health.vo2Max, health.vo2MaxDate))
        if (health.enduranceScore.isNotBlank()) add(HealthMetricEntry("Endurance", health.enduranceScore, health.enduranceScoreDate))
        if (health.fitnessAge.isNotBlank()) add(HealthMetricEntry("Âge physique", "${health.fitnessAge} ans", health.fitnessAgeDate))
    })
    val nutritionGroup = HealthBlockGroup("nutrition", "COMPOSITION & NUTRITION", palette.accentGreen, Icons.Rounded.CheckCircle, buildList {
        if (health.weightKg.isNotBlank()) add(HealthMetricEntry("Poids", "${health.weightKg} kg", health.weightDate))
        if (health.nutritionCaloriesKcal.isNotBlank()) add(HealthMetricEntry("Apports Yazio", "${health.nutritionCaloriesKcal} kcal", health.nutritionDate))
        val (targetDiffText, targetDateLabel) = computeCalorieTargetAndDiff(health, activities)
        add(HealthMetricEntry("Écart cible", targetDiffText, health.nutritionDate.ifBlank { targetDateLabel }))
        add(HealthMetricEntry("Jeûne du jour", todayFastingLabel, todayShortDate))
        addAll(formatMealsBreakdownEntries(health.nutritionMealsSummary))
    })

    StyledSurfaceCard(modifier = modifier, border = BorderStroke(1.5.dp, palette.borderColor), solidColor = palette.cardBg, gradient = palette.cardGradient) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(sleepGroup, cardioGroup, activityGroup, perfGroup, nutritionGroup).filter { it.items.isNotEmpty() }.forEach { g ->
                HealthGroupCard(g, palette, titleFontFamily, bodyFontFamily)
            }
        }
    }
}

@Composable
private fun HealthGroupCard(group: HealthBlockGroup, palette: CockpitPalette, titleFontFamily: FontFamily, bodyFontFamily: FontFamily, modifier: Modifier = Modifier) {
    StyledSurfaceCard(modifier = modifier.fillMaxWidth(), border = BorderStroke(1.5.dp, palette.borderColor), solidColor = palette.subCardBg, gradient = palette.subCardGradient) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionBadgePill(group.title, group.accentColor, titleFontFamily, group.icon)
            group.items.forEachIndexed { index, entry ->
                if (index > 0) HorizontalDivider(color = palette.dividerColor)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(entry.label, style = MaterialTheme.typography.bodySmall, fontFamily = bodyFontFamily, color = palette.textSecondary, modifier = Modifier.weight(1f))
                    Text(entry.value, style = MaterialTheme.typography.bodySmall, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                }
            }
        }
    }
}

@Composable
private fun ActivitiesStackColumn(disciplines: List<DisciplineSummary>, tracesByDiscipline: Map<String, DisciplineTraceData>, palette: CockpitPalette, titleFontFamily: FontFamily, bodyFontFamily: FontFamily, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        for (disc in disciplines) {
            val traceGroup = disciplineGroupKey(disc.key, disc.title)
            val routeColor = when (traceGroup) { "course" -> palette.accentBlue; "velo" -> palette.accentGreen; "randonnee" -> palette.accentAmber; else -> palette.accentBlue }
            SketchDisciplineCard(disc, traceGroup?.let { tracesByDiscipline[it] }, routeColor, palette, titleFontFamily, bodyFontFamily)
        }
    }
}

private fun isStrengthDiscipline(key: String, title: String): Boolean {
    val norm = "${key.lowercase(Locale.FRANCE)} ${title.lowercase(Locale.FRANCE)}"
    return norm.contains("strength") || norm.contains("muscu") || norm.contains("renfo")
}

private fun inferMusclesFromTitle(title: String, primaryFromData: String, secondaryFromData: String): Pair<String, String> {
    if (primaryFromData.isNotBlank() || secondaryFromData.isNotBlank()) return primaryFromData to secondaryFromData
    val norm = Normalizer.normalize(title.lowercase(Locale.FRANCE), Normalizer.Form.NFD).replace("\\p{Mn}+".toRegex(), "")
    return when {
        norm.contains("abdo") || norm.contains("gainage") || norm.contains("core") -> "Abdominaux, Obliques" to "Fléchisseurs de hanche, Lombaires"
        norm.contains("pec") || norm.contains("pector") -> "Pectoraux" to "Triceps, Deltoïdes"
        norm.contains("dos") || norm.contains("dorsal") -> "Dorsaux, Trapèzes" to "Biceps, Lombaires"
        else -> "" to ""
    }
}

@Composable
private fun SketchDisciplineCard(discipline: DisciplineSummary, trace: DisciplineTraceData?, routeColor: Color, palette: CockpitPalette, titleFontFamily: FontFamily, bodyFontFamily: FontFamily, modifier: Modifier = Modifier) {
    val latest = discipline.latestActivity
    StyledSurfaceCard(modifier = modifier.fillMaxWidth(), border = BorderStroke(1.5.dp, palette.borderColor), solidColor = palette.cardBg, gradient = palette.cardGradient) {
        Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            StyledSurfaceCard(modifier = Modifier.fillMaxWidth(), border = BorderStroke(1.5.dp, palette.borderColor), solidColor = palette.subCardBg, gradient = palette.subCardGradient) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(discipline.title, style = MaterialTheme.typography.titleMedium, fontFamily = titleFontFamily, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                        if (discipline.badgeValue.isNotBlank()) Text(discipline.badgeValue, style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, color = palette.accentAmber)
                    }
                    DisciplineCircleBadge(discipline.key, discipline.title, palette)
                }
            }
            DerniereActiviteSubBox(latest, trace, routeColor, palette, titleFontFamily, bodyFontFamily)
            SuiviParPeriodeSubBox(discipline, palette, titleFontFamily, bodyFontFamily)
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
    modifier: Modifier = Modifier
) {
    StyledSurfaceCard(
        modifier = modifier.fillMaxWidth(),
        border = BorderStroke(1.5.dp, palette.borderColor),
        solidColor = palette.subCardBg,
        gradient = palette.subCardGradient
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SectionBadgePill("Dernière Activité", palette.accentBlue, titleFontFamily)
            if (latest != null) {
                Text(
                    text = latest.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontFamily = bodyFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )

                val cleanPace = latest.pace.trim().removeSuffix("/km").trim()
                val cleanTonnage = latest.tonnageKg.trim().replace(",", ".")
                val tonnageValue = cleanTonnage.toDoubleOrNull()
                val detailParts = buildList {
                    latest.date.trim().takeIf { it.isNotBlank() }?.let { add(it) }
                    latest.distanceKm.trim()
                        .takeIf { it.isNotBlank() && it != "0" && it != "0.0" && it != "0,00" && it != "0.00" }
                        ?.let { add(if (it.endsWith("km")) it else "$it km") }
                    latest.durationSec.trim().takeIf { it.isNotBlank() }?.let { add(it) }
                    cleanPace.takeIf { it.isNotBlank() }?.let { add("$it/km") }
                    latest.caloriesKcal.trim()
                        .takeIf { it.isNotBlank() && it != "0" }
                        ?.let { add("$it kcal") }
                    if (tonnageValue != null && tonnageValue > 0.0) {
                        add(if (cleanTonnage.endsWith("kg", ignoreCase = true)) cleanTonnage else "${latest.tonnageKg.trim()} kg")
                    }
                }
                if (detailParts.isNotEmpty()) {
                    Text(
                        text = detailParts.joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = bodyFontFamily,
                        color = palette.textSecondary
                    )
                }

                val (p, s) = inferMusclesFromTitle(latest.title, latest.primaryMuscles, latest.secondaryMuscles)
                if (p.isNotBlank() || s.isNotBlank()) {
                    MuscleMapCard(p, s, palette, titleFontFamily, bodyFontFamily, title = latest.title)
                }
            }
            if (trace != null && trace.points.size >= 2) {
                TraceMapCard(trace, routeColor, palette, bodyFontFamily)
            }
        }
    }
}

@Composable
private fun SuiviParPeriodeSubBox(discipline: DisciplineSummary, palette: CockpitPalette, titleFontFamily: FontFamily, bodyFontFamily: FontFamily, modifier: Modifier = Modifier) {
    val rows = listOf(discipline.monthTotal, discipline.weekTotal, discipline.yearTotal, discipline.allTimeTotal).filter { it.label.isNotBlank() || it.primaryValue.isNotBlank() }
    StyledSurfaceCard(modifier = modifier.fillMaxWidth(), border = BorderStroke(1.5.dp, palette.borderColor), solidColor = palette.subCardBg, gradient = palette.subCardGradient) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionBadgePill("Suivi par période", palette.accentBlue, titleFontFamily)
            rows.forEachIndexed { idx, total ->
                if (idx > 0) HorizontalDivider(color = palette.dividerColor)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(total.label, style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, color = palette.textSecondary)
                    Text("${total.secondaryValue} ${total.primaryValue}".trim(), style = MaterialTheme.typography.bodySmall, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                }
            }
        }
    }
}

@Composable
private fun MuscleMapCard(primaryMuscles: String, secondaryMuscles: String, palette: CockpitPalette, titleFontFamily: FontFamily, bodyFontFamily: FontFamily, mapHeight: Dp = 200.dp, title: String = "", modifier: Modifier = Modifier) {
    StyledSurfaceCard(modifier = modifier.fillMaxWidth(), border = BorderStroke(1.5.dp, palette.borderColor), solidColor = palette.deepSubCardBg, gradient = palette.deepSubCardGradient) {
        Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            SectionBadgePill("Carte musculaire", palette.accentRed, titleFontFamily)
            if (primaryMuscles.isNotBlank()) Text("Principaux : $primaryMuscles", style = MaterialTheme.typography.bodySmall, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.accentAmber)
            if (secondaryMuscles.isNotBlank()) Text("Secondaires : $secondaryMuscles", style = MaterialTheme.typography.bodySmall, fontFamily = bodyFontFamily, color = palette.textSecondary)
        }
    }
}
