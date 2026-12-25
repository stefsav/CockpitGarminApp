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

enum class FastingStatus { GREEN_18PLUS, ORANGE_12_TO_18, RED_UNDER_12, NONE }

fun classifyFastingHours(hours: Float?): FastingStatus {
    if (hours == null || hours <= 0f) return FastingStatus.NONE
    return when {
        hours >= 18f -> FastingStatus.GREEN_18PLUS
        hours >= 12f -> FastingStatus.ORANGE_12_TO_18
        else -> FastingStatus.RED_UNDER_12
    }
}

private fun parseNumberFrench(raw: String): Double? =
    raw.replace(",", ".").replace("[^0-9.-]".toRegex(), "").toDoubleOrNull()

private fun disciplineGroupKey(key: String, title: String): String? {
    val norm = "${key.lowercase(Locale.FRANCE)} ${title.lowercase(Locale.FRANCE)}"
    return when {
        norm.contains("run") || norm.contains("course") -> "course"
        norm.contains("bike") || norm.contains("velo") || norm.contains("vélo") -> "velo"
        norm.contains("hike") || norm.contains("rando") -> "randonnee"
        else -> null
    }
}

private fun computeMonthlyDistancesByGroup(
    activities: List<ActivityItem>,
    group: String,
    year: Int
): List<MonthlyDistancePoint> {
    val totals = FloatArray(12) { 0f }
    for (act in activities) {
        if (disciplineGroupKey(act.type, act.title) != group) continue
        val date = parseFlexibleLocalDate(act.date) ?: continue
        if (date.year != year) continue
        val km = (parseNumberFrench(act.distanceKm) ?: 0.0).toFloat().coerceAtLeast(0f)
        totals[date.monthValue - 1] += km
    }
    return (1..12).map { m -> MonthlyDistancePoint(m, totals[m - 1]) }
}

private fun loadManualFastingMonthHours(context: Context, yearMonth: YearMonth): Map<Int, Float> {
    val prefs = context.getSharedPreferences("cockpit_fasting_calendar", Context.MODE_PRIVATE)
    val prefix = "${yearMonth.year}-${String.format(Locale.ROOT, "%02d", yearMonth.monthValue)}-"
    return buildMap {
        for (day in 1..yearMonth.lengthOfMonth()) {
            val key = "$prefix${String.format(Locale.ROOT, "%02d", day)}"
            if (prefs.contains(key)) {
                val h = prefs.getFloat(key, -1f)
                if (h >= 0f) put(day, h)
            }
        }
    }
}

private fun saveManualFastingDayHours(context: Context, yearMonth: YearMonth, day: Int, hours: Float?) {
    val key = "${yearMonth.year}-${String.format(Locale.ROOT, "%02d", yearMonth.monthValue)}-${String.format(Locale.ROOT, "%02d", day)}"
    val editor = context.getSharedPreferences("cockpit_fasting_calendar", Context.MODE_PRIVATE).edit()
    if (hours == null) editor.remove(key) else editor.putFloat(key, hours.coerceAtLeast(0f))
    editor.apply()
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
@Composable
private fun rememberCustomClickSound(rawResName: String = "clic_cockpit"): () -> Unit {
    val context = LocalContext.current
    val view = LocalView.current
    val soundState = remember(context, rawResName) {
        val resId = context.resources.getIdentifier(rawResName, "raw", context.packageName)
        if (resId == 0) null else {
            val attrs = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
            val pool = SoundPool.Builder().setMaxStreams(4).setAudioAttributes(attrs).build()
            var loaded = false; var pendingPlay = false; var soundId = 0
            pool.setOnLoadCompleteListener { loadedPool, sampleId, status ->
                if (status == 0 && sampleId == soundId) {
                    loaded = true
                    if (pendingPlay) { pendingPlay = false; loadedPool.play(soundId, 1f, 1f, 1, 0, 1f) }
                }
            }
            soundId = pool.load(context, resId, 1)
            Triple(pool, soundId) {
                if (loaded && soundId != 0) { pendingPlay = false; pool.play(soundId, 1f, 1f, 1, 0, 1f) }
                else if (soundId != 0) pendingPlay = true
            }
        }
    }
    DisposableEffect(soundState) { onDispose { soundState?.first?.release() } }
    return remember(soundState, view) { { if (soundState != null) soundState.third() else view.playSoundEffect(SoundEffectConstants.CLICK) } }
}

private data class FastingStageInfo(val startHours: Double, val endHours: Double, val title: String, val subtitle: String, val detail: String, val accentColor: Color, val panelTint: Color)
private data class FastingSessionRecord(val startEpochMs: Long, val endEpochMs: Long)
private data class FastingPersistedState(val isRunning: Boolean, val startEpochMs: Long?, val lastEndEpochMs: Long?, val targetHours: Int, val history: List<FastingSessionRecord>)

private val FASTING_STAGES = listOf(
    FastingStageInfo(0.0, 12.0, "0–12H • DIGESTION", "Absorption des nutriments", "Fin de digestion du dernier repas.", Color(0xFF1D4ED8), Color(0xFFE8F1FE)),
    FastingStageInfo(12.0, 16.0, "12–16H • BRÛLAGE DES GRAISSES", "Oxydation lipidique (16:8)", "Lipolyse plus active.", Color(0xFF047857), Color(0xFFE5F7EE)),
    FastingStageInfo(16.0, 18.0, "16–18H • AUTOPHAGIE", "Réparation cellulaire", "Renouvellement progressif.", Color(0xFFB45309), Color(0xFFFEF3DC)),
    FastingStageInfo(18.0, 999.0, "18H+ • CÉTOSE", "Corps cétoniques soutenus", "Adaptation métabolique.", Color(0xFF6D28D9), Color(0xFFF1E9FE))
)

private fun formatEpochDateTimeFr(epochMs: Long?): String =
    if (epochMs == null || epochMs <= 0L) "—" else LocalDateTime.ofInstant(Instant.ofEpochMilli(epochMs), ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("EEE dd/MM • HH:mm", Locale.FRANCE))

private fun formatEpochHourMinute(epochMs: Long?): String =
    if (epochMs == null || epochMs <= 0L) "--:--" else LocalDateTime.ofInstant(Instant.ofEpochMilli(epochMs), ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("HH:mm", Locale.FRANCE))

private fun formatEpochShortDayDate(epochMs: Long?): String =
    if (epochMs == null || epochMs <= 0L) "" else LocalDateTime.ofInstant(Instant.ofEpochMilli(epochMs), ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("EEE dd/MM", Locale.FRANCE))

private fun computePlannedEndEpochMs(startEpochMs: Long?, targetHours: Int): Long? =
    if (startEpochMs == null || startEpochMs <= 0L) null else startEpochMs + targetHours.coerceIn(1, 72) * 3_600_000L

private fun formatDurationHoursMinutes(durationMs: Long): String {
    val totalMin = max(0L, durationMs) / 60_000L
    return String.format(Locale.FRANCE, "%dh%02d", totalMin / 60L, totalMin % 60L)
}

private fun loadFastingState(context: Context): FastingPersistedState = runCatching {
    val prefs = context.getSharedPreferences("cockpit_fasting_prefs", Context.MODE_PRIVATE)
    val isRunning = prefs.getBoolean("is_running", false)
    val startRaw = prefs.getLong("start_epoch_ms", -1L).takeIf { it > 0L }
    val endRaw = prefs.getLong("last_end_epoch_ms", -1L).takeIf { it > 0L }
    val targetHours = prefs.getInt("target_hours", 16).coerceIn(12, 96)
    val arr = JSONArray(prefs.getString("history_json", "[]") ?: "[]")
    val hist = buildList {
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val s = o.optLong("start", -1L); val e = o.optLong("end", -1L)
            if (s > 0L && e >= s) add(FastingSessionRecord(s, e))
        }
    }
    FastingPersistedState(isRunning, startRaw, endRaw, targetHours, hist)
}.getOrDefault(FastingPersistedState(false, null, null, 16, emptyList()))

private fun saveFastingState(context: Context, state: FastingPersistedState) = runCatching {
    val arr = JSONArray().apply {
        state.history.take(15).forEach { put(JSONObject().put("start", it.startEpochMs).put("end", it.endEpochMs)) }
    }
    context.getSharedPreferences("cockpit_fasting_prefs", Context.MODE_PRIVATE).edit()
        .putBoolean("is_running", state.isRunning)
        .putLong("start_epoch_ms", state.startEpochMs ?: -1L)
        .putLong("last_end_epoch_ms", state.lastEndEpochMs ?: -1L)
        .putInt("target_hours", state.targetHours)
        .putString("history_json", arr.toString())
        .apply()
}

private fun syncFastingStateToWidgetStorage(context: Context, state: FastingPersistedState) {
    val storage = FastingStorage(context)
    val startMs = state.startEpochMs ?: 0L
    if (state.isRunning && startMs > 0L && (!storage.isActive || storage.startEpochMs != startMs)) {
        storage.reset(); storage.startEpochMs = startMs; storage.isActive = true
    } else if (!state.isRunning && storage.isActive) {
        val endMs = state.lastEndEpochMs ?: 0L
        if (storage.startEpochMs > 0L && endMs >= storage.startEpochMs) storage.recordCompletedSession(storage.startEpochMs, endMs)
        storage.reset()
    }
    FastingWidgetProvider.updateAllWidgets(context)
}

private data class WeekDayFastingCell(val shortLetter: String, val durationMs: Long)

private fun computeAlignedWeekDayCells(state: FastingPersistedState, nowEpochMs: Long, weekOffset: Int = 0): List<WeekDayFastingCell> {
    val zone = ZoneId.systemDefault()
    val weekStart = Instant.ofEpochMilli(nowEpochMs).atZone(zone).toLocalDate().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).plusWeeks(weekOffset.toLong())
    val letters = listOf("L", "M", "M", "J", "V", "S", "D")
    val totals = LongArray(7)
    for (rec in state.history) {
        val idx = ChronoUnit.DAYS.between(weekStart, Instant.ofEpochMilli(rec.startEpochMs).atZone(zone).toLocalDate()).toInt()
        if (idx in 0..6) totals[idx] += max(0L, rec.endEpochMs - rec.startEpochMs)
    }
    return letters.mapIndexed { idx, l -> WeekDayFastingCell(l, totals[idx]) }
}

private fun computeTodayFastingSummary(state: FastingPersistedState, nowEpochMs: Long): String {
    val s = state.startEpochMs
    if (state.isRunning && s != null && s > 0L) return "${formatDurationHoursMinutes(max(0L, nowEpochMs - s))} (en cours)"
    val e = state.lastEndEpochMs
    if (s != null && s > 0L && e != null && e >= s) return formatDurationHoursMinutes(e - s)
    return state.history.firstOrNull()?.let { formatDurationHoursMinutes(it.endEpochMs - it.startEpochMs) } ?: "0h00"
}

@Composable
fun AnnualVolumeStatsPage(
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
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Kilomètres $year", style = MaterialTheme.typography.titleLarge, fontFamily = titleFontFamily, color = if (palette.isDark) Color(0xFFFFFBF2) else palette.textPrimary)
            TextButton(onClick = onBack) { Text("Retour", color = Color(0xFFFBBF24), fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold) }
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
    val values = remember(data) { (1..12).map { m -> data.firstOrNull { it.monthIndex == m }?.km?.coerceAtLeast(0f) ?: 0f } }
    val total = remember(values) { values.sum() }
    val maxVal = remember(values) { (values.maxOrNull() ?: 1f).coerceAtLeast(1f) }
    StyledSurfaceCard(modifier = Modifier.fillMaxWidth(), border = BorderStroke(1.5.dp, palette.borderColor), solidColor = palette.subCardBg, gradient = palette.subCardGradient) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                Text(String.format(Locale.FRANCE, "%.1f km", total), style = MaterialTheme.typography.titleSmall, fontFamily = bodyFontFamily, fontWeight = FontWeight.ExtraBold, color = accentColor)
            }
            Canvas(modifier = Modifier.fillMaxWidth().height(150.dp)) {
                val slotW = size.width / 12f
                val barW = slotW * 0.58f
                val bottomPad = 16.dp.toPx()
                val chartH = (size.height - bottomPad).coerceAtLeast(1f)
                drawLine(Color.Gray.copy(alpha = 0.35f), Offset(0f, chartH), Offset(size.width, chartH), 1.dp.toPx())
                values.forEachIndexed { i, km ->
                    val h = chartH * (km / maxVal).coerceIn(0f, 1f)
                    val left = i * slotW + (slotW - barW) / 2f
                    drawRoundRect(accentColor, Offset(left, chartH - h), Size(barW, h.coerceAtLeast(if (km > 0f) 4.dp.toPx() else 0f)), CornerRadius(6.dp.toPx(), 6.dp.toPx()))
                }
            }
            Row(modifier = Modifier.fillMaxWidth()) {
                labels.forEach { l -> Text(l, modifier = Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, color = palette.textMuted) }
            }
        }
    }
}

@Composable
fun FastingCalendarPage(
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
    val greenCount = records.count { classifyFastingHours(it.hours) == FastingStatus.GREEN_18PLUS }
    val orangeCount = records.count { classifyFastingHours(it.hours) == FastingStatus.ORANGE_12_TO_18 }
    val redCount = records.count { classifyFastingHours(it.hours) == FastingStatus.RED_UNDER_12 }

    StyledSurfaceCard(modifier = modifier.fillMaxWidth(), border = BorderStroke(1.5.dp, palette.borderColor), solidColor = palette.subCardBg, gradient = palette.subCardGradient) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Jeûnes • ${yearMonth.month.getDisplayName(TextStyle.FULL, Locale.FRANCE).replaceFirstChar { it.uppercase() }} ${yearMonth.year}", style = MaterialTheme.typography.titleMedium, fontFamily = titleFontFamily, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                TextButton(onClick = onBack) { Text("Retour", color = palette.accentRed, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold) }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onPreviousMonth) { Text("◀", color = palette.textPrimary) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LegendBadge(Color(0xFF16A34A), "≥18h ($greenCount)", bodyFontFamily, palette)
                    LegendBadge(Color(0xFFF59E0B), "12–18h ($orangeCount)", bodyFontFamily, palette)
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
                                val status = classifyFastingHours(hours)
                                val bg = when (status) {
                                    FastingStatus.GREEN_18PLUS -> Color(0xFF16A34A)
                                    FastingStatus.ORANGE_12_TO_18 -> Color(0xFFF59E0B)
                                    FastingStatus.RED_UNDER_12 -> Color(0xFFDC2626)
                                    FastingStatus.NONE -> Color(0xFF27272A)
                                }
                                Box(
                                    modifier = Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(10.dp))
                                        .background(bg.copy(alpha = if (status == FastingStatus.NONE) 0.35f else 0.92f))
                                        .clickable { onSelectDay(dayNum) }.padding(2.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(dayNum.toString(), color = Color.White, style = MaterialTheme.typography.bodySmall, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold)
                                        if (hours != null) Text(String.format(Locale.FRANCE, "%.0fh", hours), color = Color.White, style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily)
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
    context.getSharedPreferences("cockpit_medal_rotations", Context.MODE_PRIVATE).edit()
        .putInt("rot_$raceId", ((deg % 360) + 360) % 360).apply()
}

enum class MedalCropShape { CIRCLE, SQUARE }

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
    context.getSharedPreferences("cockpit_medal_rotations", Context.MODE_PRIVATE).edit()
        .putString("crop_shape_$raceId", shape.name).apply()
}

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
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            FilterChip(selected = shape == MedalCropShape.CIRCLE, onClick = { onShapeChange(MedalCropShape.CIRCLE) }, label = { Text("Rond") })
            FilterChip(selected = shape == MedalCropShape.SQUARE, onClick = { onShapeChange(MedalCropShape.SQUARE) }, label = { Text("Carré") })
            TextButton(onClick = { scale = 1f; offset = Offset.Zero; onRotate90() }) { Text("↻ 90°") }
            TextButton(onClick = { scale = 1f; offset = Offset.Zero }) { Text("Reset") }
        }
        Box(
            modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(16.dp)).background(Color(0xFF1A0A0C))
                .pointerInput(bitmap, shape) { detectTransformGestures { _, pan, zoom, _ -> scale = (scale * zoom).coerceIn(1f, 3.5f); offset += pan } },
            contentAlignment = Alignment.Center
        ) {
            Image(bitmap = bitmap.asImageBitmap(), contentDescription = "Cadrage médaille", contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize().graphicsLayer { rotationZ = rotationDeg.toFloat(); scaleX = scale; scaleY = scale; translationX = offset.x; translationY = offset.y })
            Canvas(modifier = Modifier.fillMaxSize().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) {
                val guideSize = size.minDimension * 0.82f
                val left = (size.width - guideSize) / 2f; val top = (size.height - guideSize) / 2f
                drawRect(Color(0xAA000000))
                if (shape == MedalCropShape.CIRCLE) {
                    drawCircle(Color.Transparent, guideSize / 2f, center, blendMode = BlendMode.Clear)
                    drawCircle(Color(0xFFFBBF24), guideSize / 2f, center, style = Stroke(3.dp.toPx()))
                } else {
                    drawRoundRect(Color.Transparent, Offset(left, top), Size(guideSize, guideSize), CornerRadius(12.dp.toPx()), blendMode = BlendMode.Clear)
                    drawRoundRect(Color(0xFFFBBF24), Offset(left, top), Size(guideSize, guideSize), CornerRadius(12.dp.toPx()), style = Stroke(3.dp.toPx()))
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(String.format(Locale.FRANCE, "Zoom %.1fx", scale), modifier = Modifier.width(84.dp))
            Slider(value = scale, onValueChange = { scale = it }, valueRange = 1f..3.5f)
        }
        Button(onClick = { onConfirmCrop(renderMedalBitmap(bitmap, shape, rotationDeg, scale, offset), shape) }, modifier = Modifier.fillMaxWidth()) {
            Text("Valider le cadrage")
        }
    }
}

private fun renderMedalBitmap(source: Bitmap, shape: MedalCropShape, rotationDeg: Int, scale: Float, panOffset: Offset, outSize: Int = 512): Bitmap {
    val normRot = ((rotationDeg % 360) + 360) % 360
    val rotated = if (normRot == 0) source else Bitmap.createBitmap(source, 0, 0, source.width, source.height, Matrix().apply { postRotate(normRot.toFloat()) }, true)
    val output = Bitmap.createBitmap(outSize, outSize, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(output)
    val cx = outSize / 2f; val cy = outSize / 2f; val guideSize = outSize * 0.82f
    canvas.save()
    val clipPath = android.graphics.Path()
    if (shape == MedalCropShape.CIRCLE) clipPath.addOval(cx - guideSize / 2f, cy - guideSize / 2f, cx + guideSize / 2f, cy + guideSize / 2f, android.graphics.Path.Direction.CW)
    else clipPath.addRoundRect(cx - guideSize / 2f, cy - guideSize / 2f, cx + guideSize / 2f, cy + guideSize / 2f, outSize * 0.04f, outSize * 0.04f, android.graphics.Path.Direction.CW)
    canvas.clipPath(clipPath)
    val fitScale = minOf(outSize.toFloat() / rotated.width, outSize.toFloat() / rotated.height)
    val drawW = rotated.width * fitScale * scale; val drawH = rotated.height * fitScale * scale
    val factor = outSize.toFloat() / 360f
    canvas.drawBitmap(rotated, null, android.graphics.RectF(cx - drawW / 2f + panOffset.x * factor, cy - drawH / 2f + panOffset.y * factor, cx + drawW / 2f + panOffset.x * factor, cy + drawH / 2f + panOffset.y * factor), Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
    canvas.restore()
    if (rotated !== source) rotated.recycle()
    return output
}

@Composable
private fun RacePhotoSelectorCard(
    title: String, photoPath: String?, filePrefix: String, palette: CockpitPalette, titleFontFamily: FontFamily, bodyFontFamily: FontFamily,
    onPhotoSelected: (String) -> Unit, onRemovePhoto: () -> Unit, modifier: Modifier = Modifier, extraRotationDeg: Int = 0, onRotatePhoto: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val playClick = rememberCustomClickSound("clic_cockpit")
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    val pickFileLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> uri?.let { saveRacePhotoToInternalStorage(context, it, filePrefix)?.let(onPhotoSelected) } }
    val takePhotoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok -> if (ok) pendingCameraUri?.let { saveRacePhotoToInternalStorage(context, it, filePrefix)?.let(onPhotoSelected) }; pendingCameraUri = null }
    StyledSurfaceCard(modifier = modifier.fillMaxWidth(), border = BorderStroke(1.5.dp, palette.borderColor), solidColor = palette.subCardBg, gradient = palette.subCardGradient) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                SectionBadgePill(title.uppercase(Locale.FRANCE), palette.accentRed, titleFontFamily)
                Row {
                    if (!photoPath.isNullOrBlank() && onRotatePhoto != null) TextButton(onClick = { playClick(); onRotatePhoto() }) { Text("↻ 90°", color = palette.accentRed, fontFamily = bodyFontFamily) }
                    if (!photoPath.isNullOrBlank()) TextButton(onClick = { playClick(); onRemovePhoto() }) { Text("Retirer", color = palette.textMuted, fontFamily = bodyFontFamily) }
                }
            }
            if (!photoPath.isNullOrBlank()) AsyncImage(File(photoPath), title, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxWidth().height(200.dp).rotate(extraRotationDeg.toFloat()).clip(RoundedCornerShape(12.dp)).background(palette.deepSubCardBg))
            else Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().height(104.dp).clip(RoundedCornerShape(12.dp)).background(palette.deepSubCardBg)) { Text("Aucune photo enregistrée", fontFamily = bodyFontFamily, color = palette.textMuted) }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = { playClick(); val f = File.createTempFile("${filePrefix}_cam_", ".jpg", context.cacheDir); val u = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", f); pendingCameraUri = u; takePhotoLauncher.launch(u) }, shape = RoundedCornerShape(50), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFBBF24), contentColor = Color(0xFF141414)), modifier = Modifier.weight(1f)) { Text("Appareil photo", fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold) }
                OutlinedButton(onClick = { playClick(); pickFileLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, shape = RoundedCornerShape(50), modifier = Modifier.weight(1f)) { Text("Choisir un fichier", fontFamily = bodyFontFamily, color = palette.textPrimary) }
            }
        }
    }
}

@Composable
private fun OfficialRaceDetailEditor(race: OfficialRace, palette: CockpitPalette, titleFontFamily: FontFamily, bodyFontFamily: FontFamily, onSaveRace: (OfficialRace) -> Unit, onMedalRotationChanged: ((Int) -> Unit)? = null, modifier: Modifier = Modifier) {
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
    val medalSourceBitmap = remember(medalPhotoPath) { medalPhotoPath?.let { runCatching { BitmapFactory.decodeFile(it) }.getOrNull() } }
    fun buildUpdated(newBib: String? = bibPhotoPath, newMedal: String? = medalPhotoPath) = race.copy(name = name.trim(), dateLabel = dateLabel.trim(), bibNumber = bibNumber.trim(), categoryRank = categoryRank.trim(), distanceLabel = distanceLabel.trim(), location = location.trim(), targetTime = targetTime.trim(), notes = notes.trim(), bibPhotoPath = newBib, medalPhotoPath = newMedal)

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
                Button(onClick = { playClick(); onSaveRace(buildUpdated()) }, shape = RoundedCornerShape(50), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFBBF24), contentColor = Color(0xFF141414)), modifier = Modifier.fillMaxWidth()) { Text("Sauvegarder", fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold) }
            }
        }
        RacePhotoSelectorCard("Photo du dossard", bibPhotoPath, "dossard_${race.id}", palette, titleFontFamily, bodyFontFamily, { bibPhotoPath = it; onSaveRace(buildUpdated(newBib = it)) }, { bibPhotoPath = null; onSaveRace(buildUpdated(newBib = null)) })
        RacePhotoSelectorCard(
            "Photo de la médaille", medalPhotoPath, "medaille_${race.id}", palette, titleFontFamily, bodyFontFamily,
            { medalPhotoPath = it; medalRotationDeg = 0; showMedalCropEditor = false; setMedalRotationDeg(context, race.id, 0); onMedalRotationChanged?.invoke(0); onSaveRace(buildUpdated(newMedal = it)) },
            { medalPhotoPath = null; medalRotationDeg = 0; showMedalCropEditor = false; setMedalRotationDeg(context, race.id, 0); onMedalRotationChanged?.invoke(0); onSaveRace(buildUpdated(newMedal = null)) },
            extraRotationDeg = medalRotationDeg,
            onRotatePhoto = { val next = (medalRotationDeg + 90) % 360; medalRotationDeg = next; setMedalRotationDeg(context, race.id, next); onMedalRotationChanged?.invoke(next) }
        )
        if (medalSourceBitmap != null) {
            OutlinedButton(onClick = { showMedalCropEditor = !showMedalCropEditor }, modifier = Modifier.fillMaxWidth()) {
                Text(if (showMedalCropEditor) "Fermer le cadrage" else "Cadrer la médaille")
            }
        }
        if (showMedalCropEditor && medalSourceBitmap != null) {
            MedalCropEditor(
                bitmap = medalSourceBitmap, shape = medalCropShape, rotationDeg = medalRotationDeg,
                onShapeChange = { medalCropShape = it; setMedalCropShape(context, race.id, it) },
                onRotate90 = { val next = (medalRotationDeg + 90) % 360; medalRotationDeg = next; setMedalRotationDeg(context, race.id, next); onMedalRotationChanged?.invoke(next) },
                onConfirmCrop = { croppedBitmap, confirmedShape ->
                    val outDir = File(context.filesDir, "medal_crops").apply { mkdirs() }
                    val outFile = File(outDir, "medaille_${race.id}_${System.currentTimeMillis()}.png")
                    outFile.outputStream().use { croppedBitmap.compress(Bitmap.CompressFormat.PNG, 95, it) }
                    medalCropShape = confirmedShape; setMedalCropShape(context, race.id, confirmedShape)
                    medalPhotoPath = outFile.absolutePath; medalRotationDeg = 0; setMedalRotationDeg(context, race.id, 0)
                    onMedalRotationChanged?.invoke(0); showMedalCropEditor = false
                    onSaveRace(buildUpdated(newMedal = outFile.absolutePath))
                }
            )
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
    var fastingVersion by remember { mutableIntStateOf(0) }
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

    val payload = state.payload
    val activities = payload.activities
    val sortedDisciplines = remember(payload.disciplines) { orderedDisciplines(payload.disciplines) }
    val officialActivities = remember(activities) { activities.filter(::isOfficialRaceActivity) }

    val currentYear = remember { LocalDate.now().year }
    val runMonthlyKm = remember(activities, currentYear) { computeMonthlyDistancesByGroup(activities, "course", currentYear) }
    val bikeMonthlyKm = remember(activities, currentYear) { computeMonthlyDistancesByGroup(activities, "velo", currentYear) }
    val hikeMonthlyKm = remember(activities, currentYear) { computeMonthlyDistancesByGroup(activities, "randonnee", currentYear) }

    val fastingState = remember(context, fastingVersion) { loadFastingState(context) }
    val fastingMonthRecords = remember(context, fastingMonth, fastingState, fastingVersion) {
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
                    fastingVersion++
                    editingFastingDay = null
                }) { Text("Valider") }
            },
            dismissButton = { TextButton(onClick = { editingFastingDay = null }) { Text("Annuler") } }
        )
    }

    if (showOfficialRacePage) {
        BackHandler(enabled = true) { playClick(); showOfficialRacePage = false }
        OfficialRacesPage(officialActivities, officialRaces, palette, titleFontFamily, bodyFontFamily, { showOfficialRacePage = false },
            { updatedRace ->
                val list = if (officialRaces.any { it.id == updatedRace.id }) officialRaces.map { if (it.id == updatedRace.id) updatedRace else it } else listOf(updatedRace) + officialRaces
                officialRaces = list; saveOfficialRacesWithAutoBackup(context, list, includePhotosInBackup = true)
            },
            { merged -> officialRaces = merged; saveOfficialRacesWithAutoBackup(context, merged, includePhotosInBackup = true) },
            modifier
        )
        return
    }

    val effectiveAgenda = AgendaContext(
        dateLabel = payload.agenda.dateLabel.ifBlank { cachedAgendaWeather.agenda.dateLabel },
        nameDay = payload.agenda.nameDay.ifBlank { cachedAgendaWeather.agenda.nameDay },
        schoolHolidays = payload.agenda.schoolHolidays.ifBlank { cachedAgendaWeather.agenda.schoolHolidays },
        goals = payload.agenda.goals.ifEmpty { cachedAgendaWeather.agenda.goals }
    )
    val effectiveWeatherLeft = WeatherLocationBlock(payload.weatherSaintMaurice.city.ifBlank { cachedAgendaWeather.weatherLeft.city.ifBlank { "Saint-Maurice" } }, payload.weatherSaintMaurice.slots.ifEmpty { cachedAgendaWeather.weatherLeft.slots })
    val effectiveWeatherRight = WeatherLocationBlock(payload.weatherGrasse.city.ifBlank { cachedAgendaWeather.weatherRight.city.ifBlank { "Grasse" } }, payload.weatherGrasse.slots.ifEmpty { cachedAgendaWeather.weatherRight.slots })
    val health = payload.health
    val dateLabelText = effectiveAgenda.dateLabel.ifBlank { formatFrenchDayMonthYear() }
    val density = LocalDensity.current
    val swipeThresholdPx = remember(density) { with(density) { 56.dp.toPx() } }
    var horizontalDragTotal by remember { mutableFloatStateOf(0f) }
    var verticalDragTotal by remember { mutableFloatStateOf(0f) }
    var swipeTriggeredInGesture by remember { mutableStateOf(false) }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(drawerContainerColor = palette.cardBg, drawerContentColor = Color(0xFFFFFBF2), modifier = Modifier.width(295.dp)) {
                Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Cockpit Garmin", style = MaterialTheme.typography.titleMedium, fontFamily = titleFontFamily, color = Color(0xFFFFFBF2))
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
                        NavigationDrawerItem(
                            icon = { Icon(Icons.Rounded.DateRange, null, tint = if (isSelected) palette.pillSelectedText else palette.accentRed) },
                            label = { Text(page.menuLabel, fontFamily = bodyFontFamily, fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold, color = if (isSelected) palette.pillSelectedText else palette.textPrimary) },
                            selected = isSelected,
                            onClick = { playClick(); currentPage = page; coroutineScope.launch { drawerState.close() } },
                            shape = RoundedCornerShape(50),
                            colors = NavigationDrawerItemDefaults.colors(selectedContainerColor = palette.pillSelectedBg, unselectedContainerColor = palette.subCardBg)
                        )
                    }
                }
            }
        }
    ) {
        BoxWithConstraints(modifier = modifier.fillMaxSize().background(palette.screenGradient).statusBarsPadding().navigationBarsPadding()) {
            Column(
                modifier = Modifier.fillMaxSize()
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
                    .verticalScroll(rememberScrollState()).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StyledSurfaceCard(modifier = Modifier.fillMaxWidth(), border = BorderStroke(1.5.dp, palette.borderColor), solidColor = palette.cardBg, gradient = palette.cardGradient) {
                    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        HeaderAppAvatar(palette = palette, onClick = { playClick(); coroutineScope.launch { drawerState.open() } })
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Cockpit suivie activités & biométrie", style = MaterialTheme.typography.titleMedium, fontFamily = titleFontFamily, fontWeight = FontWeight.Bold, color = Color(0xFFFFFBF2), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            SectionBadgePill(currentPage.menuLabel, palette.accentRed, bodyFontFamily)
                        }
                        Box(modifier = Modifier.clip(RoundedCornerShape(50)).background(Color(0xFFFBBF24)).clickable { playClick(); coroutineScope.launch { drawerState.open() } }.padding(horizontal = 10.dp, vertical = 6.dp)) {
                            Text("Menu", style = MaterialTheme.typography.labelSmall, fontFamily = titleFontFamily, fontWeight = FontWeight.ExtraBold, color = Color(0xFF141414))
                        }
                    }
                }

                when (currentPage) {
                    CockpitPage.PARAMETRES -> GitHubGarminSettingsSection(effectiveTokenStore, effectiveSecretsUpdater, Modifier.fillMaxWidth())
                    CockpitPage.JEUNE -> IntermittentFastingPage(palette, titleFontFamily, bodyFontFamily, playClick, Modifier.fillMaxWidth())
                    CockpitPage.CALENDRIER_JEUNE -> FastingCalendarPage(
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
                        onBack = { currentPage = CockpitPage.JEUNE }
                    )
                    CockpitPage.KM_ANNUELS -> AnnualVolumeStatsPage(
                        year = currentYear,
                        runMonthlyKm = runMonthlyKm,
                        bikeMonthlyKm = bikeMonthlyKm,
                        hikeMonthlyKm = hikeMonthlyKm,
                        palette = palette,
                        titleFontFamily = titleFontFamily,
                        bodyFontFamily = bodyFontFamily,
                        onBack = { currentPage = CockpitPage.FETE_METEO }
                    )
                    CockpitPage.PARTAGE -> StoryShareCard(health, activities, sortedDisciplines, dateLabelText, palette, titleFontFamily, bodyFontFamily, playClick, Modifier.fillMaxWidth())
                    CockpitPage.SANTE -> HealthHorizontalStrip(health, activities, palette, titleFontFamily, bodyFontFamily, Modifier.fillMaxWidth())
                    CockpitPage.FETE_METEO -> {
                        TopFeteVacancesObjectifRow(effectiveAgenda, dateLabelText, palette, titleFontFamily, bodyFontFamily)
                        WeatherSplitRow(effectiveWeatherLeft, effectiveWeatherRight, weeklyDays, palette, titleFontFamily, bodyFontFamily) { if (endpointUrl.isNotBlank()) viewModel.refresh(endpointUrl) }
                    }
                    else -> {
                        val visibleDisciplines = sortedDisciplines.filter {
                            when (currentPage) {
                                CockpitPage.COURSE -> disciplineGroupKey(it.key, it.title) == "course"
                                CockpitPage.VELO -> disciplineGroupKey(it.key, it.title) == "velo"
                                CockpitPage.MUSCU -> isStrengthDiscipline(it.key, it.title)
                                CockpitPage.YOGA -> "${it.key.lowercase(Locale.FRANCE)} ${it.title.lowercase(Locale.FRANCE)}".contains("yoga")
                                CockpitPage.RANDO -> disciplineGroupKey(it.key, it.title) == "randonnee"
                                else -> false
                            }
                        }
                        if (visibleDisciplines.isNotEmpty()) ActivitiesStackColumn(visibleDisciplines, tracesByDiscipline, palette, titleFontFamily, bodyFontFamily, Modifier.fillMaxWidth())
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
