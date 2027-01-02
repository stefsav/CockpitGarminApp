package com.cockpit.garmin

import android.Manifest
import android.content.Context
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
import android.util.Log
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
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
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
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
import com.cockpit.garmin.data.GitHubSecretsUpdater
import com.cockpit.garmin.data.GitHubTokenStore
import com.cockpit.garmin.fasting.FastingForegroundService
import com.cockpit.garmin.fasting.FastingStorage
import com.cockpit.garmin.fasting.FastingWidgetProvider
import com.cockpit.garmin.ui.GitHubGarminSettingsSection
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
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
private const val YAZIO_BASE_CALORIES_KCAL = 2148
private const val GARMIN_TRACES_RAW_URL =
    "https://raw.githubusercontent.com/stefsav/CockpitGarminApp/main/data/garmin_traces.json"
private val ATHLETE_BIRTH_DATE: LocalDate = LocalDate.of(1964, 10, 3)
private const val ATHLETE_GENDER_CODE = "H"

enum class CockpitPage(val menuLabel: String) {
    FETE_METEO("Fête, Lune & Météo"),
    AGENDA("Agenda"),
    SANTE("Santé & Biométrie"),
    FORME("Forme du jour"),
    REPAS("Repas & Favoris"),
    CALENDRIER_REPAS("Calendrier repas"),
    ALCOOL("Consommation alcool"),
    HYDRATATION("Hydratation"),
    RESERVE("Micronutrition"),
    JEUNE("Jeûne intermittent"),
    CALENDRIER_JEUNE("Calendrier jeûnes"),
    COURSE("Course à pied"),
    VELO("Vélo"),
    MUSCU("Musculation"),
    YOGA("Yoga"),
    RANDO("Randonnée"),
    KM_ANNUELS("Km annuels (Run/Vélo/Rando)"),
    PARAMETRES("Paramètres GitHub")
}

private fun pageEmoji(page: CockpitPage): String = when (page) {
    CockpitPage.FETE_METEO -> "🎉"
    CockpitPage.AGENDA -> "🗓️"
    CockpitPage.REPAS -> "🍽️"
    CockpitPage.CALENDRIER_REPAS -> "📆"
    CockpitPage.ALCOOL -> "🍷"
    CockpitPage.HYDRATATION -> "💧"
    CockpitPage.JEUNE -> "⏳"
    CockpitPage.CALENDRIER_JEUNE -> "📅"
    CockpitPage.KM_ANNUELS -> "📊"
    CockpitPage.SANTE -> "❤️"
    CockpitPage.FORME -> "🔋"
    CockpitPage.COURSE -> "🏃"
    CockpitPage.VELO -> "🚴"
    CockpitPage.MUSCU -> "💪"
    CockpitPage.YOGA -> "🧘"
    CockpitPage.RANDO -> "🥾"
    CockpitPage.RESERVE -> "🥗"
    CockpitPage.PARAMETRES -> "⚙️"
}

private data class MonthlyDistancePoint(val monthIndex: Int, val km: Float)
private data class FastingDayRecord(val dayOfMonth: Int, val hours: Float?)
private data class QuadMacros(val kcal: Double, val carbs: Double, val protein: Double, val fat: Double)

data class MicroRow(
    val date: String,
    val source: String? = null,
    val mgMg: Double? = null,
    val kMg: Double? = null,
    val caMg: Double? = null,
    val feMg: Double? = null,
    val znMg: Double? = null,
    val naMg: Double? = null,
    val vitAUg: Double? = null,
    val vitCMg: Double? = null,
    val vitDUg: Double? = null,
    val vitB12Ug: Double? = null,
    val vitB9Ug: Double? = null,
    val vitEMg: Double? = null,
    val notes: String? = null
)

private val MICRO_KEYS = listOf(
    "Mg_mg", "K_mg", "Ca_mg", "Fe_mg", "Zn_mg", "Na_mg",
    "VitA_ug", "VitC_mg", "VitD_ug", "VitB12_ug", "VitB9_ug", "VitE_mg"
)

data class RefMicroCatalogEntry(
    val cle: String,
    val nom: String,
    val kcal100: Double = 0.0,
    val carbs100: Double = 0.0,
    val protein100: Double = 0.0,
    val fat100: Double = 0.0,
    val micros100: Map<String, Double> = emptyMap()
)


data class MealTemplateItemUi(
    val cle: String,
    val grammes: Double,
    val repas: String = ""
)

data class MealTemplateUi(
    val name: String,
    val repas: String,
    val items: List<MealTemplateItemUi>
)

data class MealDraftRowUi(
    val cle: String,
    val grammesText: String,
    val repas: String,
    val notes: String = ""
)

private data class OpenFoodFactsLookupResult(
    val found: Boolean,
    val suggestedKey: String = "",
    val productName: String = "",
    val notes: String = "",
    val microValues100g: Map<String, String> = emptyMap(),
    val macroValues100g: Map<String, String> = emptyMap(),
    val error: String = ""
)

private fun JSONObject.optDoubleFlexible(vararg keys: String): Double {
    for (k in keys) {
        if (!has(k) || isNull(k)) continue
        val parsed = opt(k)?.toString()?.replace(',', '.')?.trim()?.toDoubleOrNull()
        if (parsed != null) return parsed
    }
    return 0.0
}

private fun parseMicroRow(obj: JSONObject): MicroRow {
    fun numOrNull(key: String): Double? {
        if (!obj.has(key) || obj.isNull(key)) return null
        val raw = obj.opt(key)?.toString()?.trim()?.replace(',', '.') ?: return null
        return raw.toDoubleOrNull()
    }
    fun strOrNull(key: String): String? {
        if (!obj.has(key) || obj.isNull(key)) return null
        return obj.optString(key).trim().ifEmpty { null }
    }
    return MicroRow(
        date = obj.optString("Date").take(10),
        source = strOrNull("Source"),
        mgMg = numOrNull("Mg_mg"),
        kMg = numOrNull("K_mg"),
        caMg = numOrNull("Ca_mg"),
        feMg = numOrNull("Fe_mg"),
        znMg = numOrNull("Zn_mg"),
        naMg = numOrNull("Na_mg"),
        vitAUg = numOrNull("VitA_ug"),
        vitCMg = numOrNull("VitC_mg"),
        vitDUg = numOrNull("VitD_ug"),
        vitB12Ug = numOrNull("VitB12_ug"),
        vitB9Ug = numOrNull("VitB9_ug"),
        vitEMg = numOrNull("VitE_mg"),
        notes = strOrNull("Notes")
    )
}

private fun parseRefMicroCatalog(root: JSONObject?): Map<String, RefMicroCatalogEntry> {
    val arr = root?.optJSONArray("refMicro") ?: root?.optJSONArray("Ref_Micro") ?: return emptyMap()
    val map = mutableMapOf<String, RefMicroCatalogEntry>()
    for (i in 0 until arr.length()) {
        val obj = arr.optJSONObject(i) ?: continue
        val cle = obj.optString("Cle", obj.optString("cle")).trim().lowercase(Locale.FRANCE)
        if (cle.isEmpty()) continue
        val nom = obj.optString("Nom", obj.optString("nom", cle)).trim().ifBlank { cle }
        val micros = buildMap {
            MICRO_KEYS.forEach { k ->
                val v = obj.optDoubleFlexible(k, k.lowercase(Locale.FRANCE))
                if (v > 0.0) put(k, v)
            }
        }
        map[cle] = RefMicroCatalogEntry(
            cle = cle,
            nom = nom,
            kcal100 = obj.optDoubleFlexible("Kcal_100g", "kcal_100g", "Kcal", "kcal"),
            carbs100 = obj.optDoubleFlexible("Glucides_100g", "glucides_100g", "Glucides", "glucides"),
            protein100 = obj.optDoubleFlexible("Proteines_100g", "proteines_100g", "Proteines", "proteines"),
            fat100 = obj.optDoubleFlexible("Lipides_100g", "lipides_100g", "Lipides", "lipides"),
            micros100 = micros
        )
    }
    return map
}


private fun parseRepasTypesFromRoot(root: JSONObject?): List<MealTemplateUi> {
    val arr = root?.optJSONArray("repasTypes") ?: root?.optJSONArray("RepasTypes") ?: return emptyList()
    val out = mutableListOf<MealTemplateUi>()
    for (i in 0 until arr.length()) {
        val obj = arr.optJSONObject(i) ?: continue
        val name = obj.optString("name", obj.optString("Repas_Type")).trim()
        if (name.isEmpty()) continue
        val repas = obj.optString("repas", obj.optString("Repas")).trim()
        val itemsArr = obj.optJSONArray("items")
        val items = mutableListOf<MealTemplateItemUi>()
        if (itemsArr != null) {
            for (j in 0 until itemsArr.length()) {
                val it = itemsArr.optJSONObject(j) ?: continue
                val cle = it.optString("cle", it.optString("Cle")).trim().lowercase(Locale.FRANCE)
                val g = it.optDoubleFlexible("grammes", "Grammes")
                if (cle.isNotEmpty() && g > 0.0) items.add(MealTemplateItemUi(cle, g, repas))
            }
        }
        out.add(MealTemplateUi(name, repas, items))
    }
    return out
}

private fun parseRepasLogForDate(root: JSONObject?, dateIso: String): Map<String, List<MealDraftRowUi>> {
    val arr = root?.optJSONArray("repasLog") ?: root?.optJSONArray("Repas_Log") ?: return emptyMap()
    val grouped = mutableMapOf<String, MutableList<MealDraftRowUi>>()
    for (i in 0 until arr.length()) {
        val obj = arr.optJSONObject(i) ?: continue
        val d = obj.optString("Date", obj.optString("date")).take(10).trim()
        if (d != dateIso) continue
        val repas = obj.optString("Repas", obj.optString("repas", "Déjeuner")).trim().ifBlank { "Déjeuner" }
        val cle = obj.optString("Cle", obj.optString("cle")).trim().lowercase(Locale.FRANCE)
        if (cle.isEmpty()) continue
        val g = obj.optDoubleFlexible("Grammes", "grammes")
        val notes = obj.optString("Notes", obj.optString("notes")).trim()
        grouped.getOrPut(repas) { mutableListOf() }.add(
            MealDraftRowUi(
                cle = cle,
                grammesText = if (g % 1.0 == 0.0) g.toInt().toString() else g.toString(),
                repas = repas,
                notes = notes
            )
        )
    }
    return grouped
}

// Tous les repas deja enregistres (Repas_Log), groupes par date + repas :
// sert a proposer des "repas types" automatiques et les frequents par repas.
private fun parseRepasLogHistory(root: JSONObject?): List<Triple<String, String, List<MealTemplateItemUi>>> {
    val arr = root?.optJSONArray("repasLog") ?: root?.optJSONArray("Repas_Log") ?: return emptyList()
    val grouped = linkedMapOf<Pair<String, String>, MutableList<MealTemplateItemUi>>()
    for (i in 0 until arr.length()) {
        val obj = arr.optJSONObject(i) ?: continue
        val d = obj.optString("Date", obj.optString("date")).take(10).trim()
        val repas = obj.optString("Repas", obj.optString("repas", "")).trim()
        val cle = obj.optString("Cle", obj.optString("cle")).trim().lowercase(Locale.FRANCE)
        val g = obj.optDoubleFlexible("Grammes", "grammes")
        if (d.isEmpty() || repas.isEmpty() || cle.isEmpty() || g <= 0.0) continue
        grouped.getOrPut(d to repas) { mutableListOf() }.add(MealTemplateItemUi(cle, g, repas))
    }
    return grouped.entries.map { (k, items) -> Triple(k.first, k.second, items.toList()) }
        .sortedByDescending { it.first }
}

private fun slugifyKey(raw: String): String =
    Normalizer.normalize(raw.lowercase(Locale.FRANCE), Normalizer.Form.NFD)
        .replace("\\p{Mn}+".toRegex(), "")
        .replace("[^a-z0-9 ]+".toRegex(), " ")
        .trim()
        .replace("\\s+".toRegex(), " ")
        .take(40)
private suspend fun fetchProductFromOpenFoodFacts(barcode: String): OpenFoodFactsLookupResult =
    withContext(Dispatchers.IO) {
        val cleanCode = barcode.filter { it.isDigit() }
        if (cleanCode.length < 8) {
            return@withContext OpenFoodFactsLookupResult(found = false, error = "Code-barres invalide")
        }
        try {
            val url = URL("https://world.openfoodfacts.org/api/v2/product/$cleanCode.json")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 12_000
                setRequestProperty("User-Agent", "CockpitGarminApp/1.0 (Android)")
            }
            val code = conn.responseCode
            val body = if (code in 200..299) conn.inputStream.bufferedReader().use { it.readText() } else ""
            conn.disconnect()
            if (code !in 200..299 || body.isBlank()) {
                return@withContext OpenFoodFactsLookupResult(found = false, error = "HTTP $code")
            }
            val root = JSONObject(body)
            if (root.optInt("status", 0) != 1) {
                return@withContext OpenFoodFactsLookupResult(found = false, error = "Produit introuvable")
            }
            val product = root.optJSONObject("product") ?: JSONObject()
            val name = product.optString("product_name_fr").ifBlank { product.optString("product_name") }.trim()
            val brands = product.optString("brands").trim()
            val nutriments = product.optJSONObject("nutriments") ?: JSONObject()

            fun extractScaled(key100g: String, multiplier: Double): String {
                val raw = nutriments.optDouble(key100g, Double.NaN)
                if (raw.isNaN() || raw < 0.0) return ""
                val scaled = raw * multiplier
                return String.format(Locale.ROOT, "%.2f", scaled).trimEnd('0').trimEnd('.')
            }

            val microMap = mapOf(
                "Mg_mg" to extractScaled("magnesium_100g", 1000.0),
                "K_mg" to extractScaled("potassium_100g", 1000.0),
                "Ca_mg" to extractScaled("calcium_100g", 1000.0),
                "Fe_mg" to extractScaled("iron_100g", 1000.0),
                "Zn_mg" to extractScaled("zinc_100g", 1000.0),
                "Na_mg" to extractScaled("sodium_100g", 1000.0),
                "VitA_ug" to extractScaled("vitamin-a_100g", 1_000_000.0),
                "VitC_mg" to extractScaled("vitamin-c_100g", 1000.0),
                "VitD_ug" to extractScaled("vitamin-d_100g", 1_000_000.0),
                "VitB12_ug" to extractScaled("vitamin-b12_100g", 1_000_000.0),
                "VitB9_ug" to extractScaled("vitamin-b9_100g", 1_000_000.0),
                "VitE_mg" to extractScaled("vitamin-e_100g", 1000.0)
            )
            val macroMap = mapOf(
                "Kcal_100g" to extractScaled("energy-kcal_100g", 1.0),
                "Glucides_100g" to extractScaled("carbohydrates_100g", 1.0),
                "Proteines_100g" to extractScaled("proteins_100g", 1.0),
                "Lipides_100g" to extractScaled("fat_100g", 1.0)
            )
            val notes = listOfNotNull(
                "EAN $cleanCode",
                brands.takeIf { it.isNotBlank() }?.let { "OFF • $it" } ?: "Open Food Facts"
            ).joinToString(" | ")

            OpenFoodFactsLookupResult(
                found = true,
                suggestedKey = slugifyKey(name).ifBlank { cleanCode },
                productName = name.ifBlank { "Produit $cleanCode" },
                notes = notes,
                microValues100g = microMap,
                macroValues100g = macroMap
            )
        } catch (e: Exception) {
            OpenFoodFactsLookupResult(found = false, error = e.message ?: "Erreur réseau")
        }
    }

private data class OpenFoodFactsNameResult(val code: String, val result: OpenFoodFactsLookupResult)

private suspend fun searchProductsByNameOnOpenFoodFacts(query: String): List<OpenFoodFactsNameResult> =
    withContext(Dispatchers.IO) {
        val q = query.trim()
        if (q.length < 3) return@withContext emptyList()
        try {
            val encoded = URLEncoder.encode(q, "UTF-8")
            val url = URL("https://world.openfoodfacts.org/cgi/search.pl?search_terms=$encoded&search_simple=1&action=process&json=1&page_size=10&fields=code,product_name,product_name_fr,brands,nutriments")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 15_000
                setRequestProperty("User-Agent", "CockpitGarminApp/1.0 (Android)")
            }
            val code = conn.responseCode
            val body = if (code in 200..299) conn.inputStream.bufferedReader().use { it.readText() } else ""
            conn.disconnect()
            if (code !in 200..299 || body.isBlank()) return@withContext emptyList()
            val products = JSONObject(body).optJSONArray("products") ?: return@withContext emptyList()
            val out = mutableListOf<OpenFoodFactsNameResult>()
            for (i in 0 until products.length()) {
                val product = products.optJSONObject(i) ?: continue
                val name = product.optString("product_name_fr").ifBlank { product.optString("product_name") }.trim()
                if (name.isBlank()) continue
                val productCode = product.optString("code").filter { it.isDigit() }
                val brands = product.optString("brands").trim()
                val nutriments = product.optJSONObject("nutriments") ?: JSONObject()
                fun extractScaled(key100g: String, multiplier: Double): String {
                    val raw = nutriments.optDouble(key100g, Double.NaN)
                    if (raw.isNaN() || raw < 0.0) return ""
                    return String.format(Locale.ROOT, "%.2f", raw * multiplier).trimEnd('0').trimEnd('.')
                }
                val microMap = mapOf(
                    "Mg_mg" to extractScaled("magnesium_100g", 1000.0),
                    "K_mg" to extractScaled("potassium_100g", 1000.0),
                    "Ca_mg" to extractScaled("calcium_100g", 1000.0),
                    "Fe_mg" to extractScaled("iron_100g", 1000.0),
                    "Zn_mg" to extractScaled("zinc_100g", 1000.0),
                    "Na_mg" to extractScaled("sodium_100g", 1000.0),
                    "VitA_ug" to extractScaled("vitamin-a_100g", 1_000_000.0),
                    "VitC_mg" to extractScaled("vitamin-c_100g", 1000.0),
                    "VitD_ug" to extractScaled("vitamin-d_100g", 1_000_000.0),
                    "VitB12_ug" to extractScaled("vitamin-b12_100g", 1_000_000.0),
                    "VitB9_ug" to extractScaled("vitamin-b9_100g", 1_000_000.0),
                    "VitE_mg" to extractScaled("vitamin-e_100g", 1000.0)
                )
                val macroMap = mapOf(
                    "Kcal_100g" to extractScaled("energy-kcal_100g", 1.0),
                    "Glucides_100g" to extractScaled("carbohydrates_100g", 1.0),
                    "Proteines_100g" to extractScaled("proteins_100g", 1.0),
                    "Lipides_100g" to extractScaled("fat_100g", 1.0),
                    "Sucres_100g" to extractScaled("sugars_100g", 1.0),
                    "Fibres_100g" to extractScaled("fiber_100g", 1.0),
                    "AG_satures_100g" to extractScaled("saturated-fat_100g", 1.0)
                )
                val notes = listOfNotNull(
                    productCode.takeIf { it.isNotBlank() }?.let { "EAN $it" },
                    brands.takeIf { it.isNotBlank() }?.let { "OFF • $it" } ?: "Open Food Facts"
                ).joinToString(" | ")
                out.add(OpenFoodFactsNameResult(productCode, OpenFoodFactsLookupResult(
                    found = true,
                    suggestedKey = slugifyKey(name),
                    productName = name,
                    notes = notes,
                    microValues100g = microMap,
                    macroValues100g = macroMap
                )))
            }
            out
        } catch (e: Exception) {
            emptyList()
        }
    }

private suspend fun postActionJson(endpointUrl: String, payload: JSONObject): Pair<Boolean, String> =
    withContext(Dispatchers.IO) {
        if (endpointUrl.isBlank()) return@withContext false to "URL /exec manquante"
        try {
            val conn = (URL(endpointUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                instanceFollowRedirects = true
                connectTimeout = 10_000
                readTimeout = 15_000
                setRequestProperty("Content-Type", "text/plain; charset=UTF-8")
                doOutput = true
                OutputStreamWriter(outputStream, Charsets.UTF_8).use { it.write(payload.toString()) }
            }
            val code = conn.responseCode
            val respText = runCatching {
                (if (code in 200..299) conn.inputStream else conn.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
            }.getOrDefault("")
            conn.disconnect()
            if (code !in 200..299) return@withContext false to "HTTP $code"
            val parsed = runCatching { JSONObject(respText) }.getOrNull()
                        val isOk = parsed != null && (
                parsed.optBoolean("ok", false) ||
                    parsed.optString("status").equals("ok", ignoreCase = true)
                )
            if (isOk) {
                val count = parsed.optInt("count", parsed.optInt("updated", parsed.optInt("inserted", 1)))
                true to "Enregistré ($count ligne(s))"
            } else {
                false to (parsed?.optString("error")?.ifBlank { null } ?: "Réponse invalide : $respText")
            }

        } catch (e: Exception) {
            false to (e.message ?: "Erreur réseau")
        }
    }

private enum class FastingCalendarStatus { GREEN_18PLUS, ORANGE_12_TO_16, RED_UNDER_12, NONE }
private fun classifyFastingCalendarHours(hours: Float?): FastingCalendarStatus = when {
    hours == null || hours <= 0f -> FastingCalendarStatus.NONE
    hours >= 18f -> FastingCalendarStatus.GREEN_18PLUS
    hours >= 12f -> FastingCalendarStatus.ORANGE_12_TO_16
    else -> FastingCalendarStatus.RED_UNDER_12
}
private fun parseNumberFrench(raw: String): Double? = raw.replace(",", ".").replace("[^0-9.-]".toRegex(), "").toDoubleOrNull()
private fun parseFlexibleLocalDate(raw: String): LocalDate? {
    if (raw.isBlank()) return null
    val prefix = raw.substringBefore("•").trim().take(10)
    val formatters = listOf(
        DateTimeFormatter.ISO_LOCAL_DATE, DateTimeFormatter.ofPattern("yyyy.MM.dd"),
        DateTimeFormatter.ofPattern("dd.MM.yyyy"), DateTimeFormatter.ofPattern("d.M.yyyy"),
        DateTimeFormatter.ofPattern("dd/MM/yyyy"), DateTimeFormatter.ofPattern("d/M/yyyy"),
        DateTimeFormatter.ofPattern("dd-MM-yyyy"), DateTimeFormatter.ofPattern("d-M-yyyy")
    )
    for (f in formatters) try { return LocalDate.parse(prefix, f) } catch (_: DateTimeParseException) {}
    return null
}
private fun parseFlexibleDateWithFrenchMonths(raw: String, fallbackYear: Int): LocalDate? {
    parseFlexibleLocalDate(raw)?.let { return it }
    val clean = Normalizer.normalize(raw.lowercase(Locale.FRANCE), Normalizer.Form.NFD).replace("\\p{Mn}+".toRegex(), "").replace(".", " ").trim()
    val monthMap = mapOf("janv" to 1, "janvier" to 1, "fevr" to 2, "fevrier" to 2, "mars" to 3, "avr" to 4, "avril" to 4, "mai" to 5, "juin" to 6, "juil" to 7, "juillet" to 7, "aout" to 8, "sept" to 9, "septembre" to 9, "oct" to 10, "octobre" to 10, "nov" to 11, "novembre" to 11, "dec" to 12, "decembre" to 12)
    Regex("(\\d{1,2})\\s+([a-z]+)(?:\\s+(\\d{4}))?").find(clean)?.let { m ->
        val d = m.groupValues[1].toIntOrNull(); val mo = monthMap[m.groupValues[2]]; val y = m.groupValues[3].toIntOrNull() ?: fallbackYear
        if (d != null && mo != null) return runCatching { LocalDate.of(y, mo, d) }.getOrNull()
    }
    return null
}
private fun disciplineGroupKey(key: String, title: String): String? {
    val norm = "${key.lowercase(Locale.FRANCE)} ${title.lowercase(Locale.FRANCE)}"
    return when {
        norm.contains("run") || norm.contains("course") || norm.contains("trail") || norm.contains("footing") -> "course"
        norm.contains("bike") || norm.contains("velo") || norm.contains("vélo") || norm.contains("cycl") -> "velo"
        norm.contains("hike") || norm.contains("rando") || norm.contains("walk") || norm.contains("marche") -> "randonnee"
        else -> null
    }
}
private fun computeMonthlyDistancesByGroup(activities: List<ActivityItem>, disciplines: List<DisciplineSummary>, group: String, year: Int): List<MonthlyDistancePoint> {
    val totals = FloatArray(12) { 0f }
        for (act in activities) {
        val detectedGroup = disciplineGroupKey(act.type, act.title) ?: disciplineGroupKey(act.eventType, act.title)
        if (detectedGroup != group) continue
        val date = parseFlexibleDateWithFrenchMonths(act.date, year) ?: continue
        if (date.year != year) continue
        totals[date.monthValue - 1] += (parseNumberFrench(act.distanceKm) ?: 0.0).toFloat().coerceAtLeast(0f)
    }
    // Totaux uniquement depuis les activités de l'année demandée.
    // L'ancien repli sur le total annuel des disciplines recopiait le
    // total de l'année précédente en janvier au changement d'année.
    return (1..12).map { m -> MonthlyDistancePoint(m, totals[m - 1]) }
}
private fun loadManualFastingMonthHours(context: Context, yearMonth: YearMonth): Map<Int, Float> {
    val prefs = context.getSharedPreferences("cockpit_fasting_calendar", Context.MODE_PRIVATE)
    val prefix = String.format(Locale.ROOT, "%04d-%02d-", yearMonth.year, yearMonth.monthValue)
    return buildMap {
        for (day in 1..yearMonth.lengthOfMonth()) {
            val key = prefix + String.format(Locale.ROOT, "%02d", day)
            if (prefs.contains(key)) { val h = prefs.getFloat(key, -1f); if (h >= 0f) put(day, h) }
        }
    }
}
private fun saveManualFastingDayHours(context: Context, yearMonth: YearMonth, day: Int, hours: Float?) {
    val key = String.format(Locale.ROOT, "%04d-%02d-%02d", yearMonth.year, yearMonth.monthValue, day)
    val editor = context.getSharedPreferences("cockpit_fasting_calendar", Context.MODE_PRIVATE).edit()
    if (hours == null) editor.remove(key) else editor.putFloat(key, hours.coerceAtLeast(0f))
    editor.apply()
}

private enum class MedalCropShape { CIRCLE, SQUARE }
private fun getMedalRotationDeg(context: Context, raceId: String): Int =
    if (raceId.isBlank()) 0 else ((context.getSharedPreferences("cockpit_medal_rotations", Context.MODE_PRIVATE).getInt("rot_$raceId", 0) % 360) + 360) % 360
private fun setMedalRotationDeg(context: Context, raceId: String, deg: Int) {
    if (raceId.isBlank()) return
    context.getSharedPreferences("cockpit_medal_rotations", Context.MODE_PRIVATE).edit().putInt("rot_$raceId", ((deg % 360) + 360) % 360).apply()
}
private fun getMedalCropShape(context: Context, raceId: String): MedalCropShape =
    if (raceId.isBlank()) MedalCropShape.CIRCLE else when (context.getSharedPreferences("cockpit_medal_rotations", Context.MODE_PRIVATE).getString("crop_shape_$raceId", MedalCropShape.CIRCLE.name)) {
        MedalCropShape.SQUARE.name -> MedalCropShape.SQUARE else -> MedalCropShape.CIRCLE
    }
private fun setMedalCropShape(context: Context, raceId: String, shape: MedalCropShape) {
    if (raceId.isBlank()) return
    context.getSharedPreferences("cockpit_medal_rotations", Context.MODE_PRIVATE).edit().putString("crop_shape_$raceId", shape.name).apply()
}
private enum class CropAspectMode { CIRCLE, SQUARE, FREE }
// Géométrie unique preview/rendu : le guide occupe 86 % de la boîte carrée
// d'aperçu (FREE : largeur 92 %, hauteur = largeur / 1,35). Le rendu mappe
// exactement le rectangle du guide vers la sortie : ce qui est dans le guide
// est ce qui sort, hors guide transparent.
private fun cropGuideSizePx(mode: CropAspectMode, boxPx: Float): Pair<Float, Float> =
    if (mode == CropAspectMode.FREE) { val w = boxPx * 0.92f; w to w / 1.35f }
    else { val d = boxPx * 0.86f; d to d }
private fun renderCroppedBitmap(rotated: Bitmap, mode: CropAspectMode, scale: Float, panOffset: Offset, previewBoxPx: Float, outSize: Int = 768): Bitmap {
    val outW = if (mode == CropAspectMode.FREE) (outSize * 1.35f).toInt() else outSize
    val outH = outSize
    val output = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(output)
    val clipPath = android.graphics.Path()
    when (mode) {
        CropAspectMode.CIRCLE -> clipPath.addOval(0f, 0f, outW.toFloat(), outH.toFloat(), android.graphics.Path.Direction.CW)
        CropAspectMode.SQUARE -> { val r = outSize * 0.05f; clipPath.addRoundRect(0f, 0f, outW.toFloat(), outH.toFloat(), r, r, android.graphics.Path.Direction.CW) }
        CropAspectMode.FREE -> { val r = outSize * 0.04f; clipPath.addRoundRect(0f, 0f, outW.toFloat(), outH.toFloat(), r, r, android.graphics.Path.Direction.CW) }
    }
    canvas.clipPath(clipPath)
    // Même échelle d'affichage que l'aperçu : Fit dans la boîte carrée.
    val box = if (previewBoxPx > 0f) previewBoxPx else 1000f
    val fitScale = minOf(box / rotated.width, box / rotated.height)
    val (guideW, _) = cropGuideSizePx(mode, box)
    val k = outW.toFloat() / guideW // px aperçu -> px sortie
    val drawW = rotated.width * fitScale * scale * k
    val drawH = rotated.height * fitScale * scale * k
    val cx = outW / 2f + panOffset.x * k
    val cy = outH / 2f + panOffset.y * k
    canvas.drawBitmap(rotated, null, android.graphics.RectF(cx - drawW / 2f, cy - drawH / 2f, cx + drawW / 2f, cy + drawH / 2f), Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
    return output
}

@Composable private fun rememberCustomClickSound(rawResName: String = "clic_cockpit"): () -> Unit {
    val context = LocalContext.current; val view = LocalView.current
    val soundState = remember(context, rawResName) {
        val resId = context.resources.getIdentifier(rawResName, "raw", context.packageName)
        if (resId == 0) null else {
            val attrs = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
            val pool = SoundPool.Builder().setMaxStreams(4).setAudioAttributes(attrs).build()
            var loaded = false; var pendingPlay = false; var soundId = 0
            pool.setOnLoadCompleteListener { loadedPool, sampleId, status ->
                if (status == 0 && sampleId == soundId) { loaded = true; if (pendingPlay) { pendingPlay = false; loadedPool.play(soundId, 1f, 1f, 1, 0, 1f) } }
            }
            soundId = pool.load(context, resId, 1)
            Triple(pool, soundId) { if (loaded && soundId != 0) { pendingPlay = false; pool.play(soundId, 1f, 1f, 1, 0, 1f) } else if (soundId != 0) pendingPlay = true }
        }
    }
    DisposableEffect(soundState) { onDispose { soundState?.first?.release() } }
    return remember(soundState, view) { { if (soundState != null) soundState.third() else view.playSoundEffect(SoundEffectConstants.CLICK) } }
}

private data class FastingStageInfo(val startHours: Double, val endHours: Double, val title: String, val subtitle: String, val detail: String, val accentColor: Color, val panelTint: Color)
private data class FastingSessionRecord(val startEpochMs: Long, val endEpochMs: Long)
private data class FastingPersistedState(val isRunning: Boolean, val startEpochMs: Long?, val lastEndEpochMs: Long?, val targetHours: Int, val history: List<FastingSessionRecord>)
private val FASTING_STAGES = listOf(
    FastingStageInfo(0.0, 12.0, "0–12H • DIGESTION", "Absorption", "Fin de digestion.", Color(0xFF1D4ED8), Color(0xFFE8F1FE)),
    FastingStageInfo(12.0, 16.0, "12–16H • BRÛLAGE", "Oxydation lipidique", "Lipolyse active.", Color(0xFF047857), Color(0xFFE5F7EE)),
    FastingStageInfo(16.0, 18.0, "16–18H • AUTOPHAGIE", "Réparation", "Renouvellement.", Color(0xFFB45309), Color(0xFFFEF3DC)),
    FastingStageInfo(18.0, 999.0, "18H+ • CÉTOSE", "Cétones", "Adaptation.", Color(0xFF6D28D9), Color(0xFFF1E9FE))
)
private fun formatEpochDateTimeFr(epochMs: Long?): String = if (epochMs == null || epochMs <= 0L) "—" else LocalDateTime.ofInstant(Instant.ofEpochMilli(epochMs), ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("EEE dd/MM • HH:mm", Locale.FRANCE))
private fun formatEpochHourMinute(epochMs: Long?): String = if (epochMs == null || epochMs <= 0L) "--:--" else LocalDateTime.ofInstant(Instant.ofEpochMilli(epochMs), ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("HH:mm", Locale.FRANCE))
private fun formatEpochShortDayDate(epochMs: Long?): String = if (epochMs == null || epochMs <= 0L) "" else LocalDateTime.ofInstant(Instant.ofEpochMilli(epochMs), ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("EEE dd/MM", Locale.FRANCE))
private fun computePlannedEndEpochMs(startEpochMs: Long?, targetHours: Int): Long? = if (startEpochMs == null || startEpochMs <= 0L) null else startEpochMs + targetHours.coerceIn(1, 72) * 3_600_000L
private fun formatDurationHoursMinutes(durationMs: Long): String { val totalMin = max(0L, durationMs) / 60_000L; return String.format(Locale.FRANCE, "%dh%02d", totalMin / 60L, totalMin % 60L) }
private fun loadFastingState(context: Context): FastingPersistedState = runCatching {
    val prefs = context.getSharedPreferences("cockpit_fasting_prefs", Context.MODE_PRIVATE)
    val isRunning = prefs.getBoolean("is_running", false)
    val startRaw = prefs.getLong("start_epoch_ms", -1L).takeIf { it > 0L }
    val endRaw = prefs.getLong("last_end_epoch_ms", -1L).takeIf { it > 0L }
    val targetHours = prefs.getInt("target_hours", 16).coerceIn(12, 96)
    val arr = JSONArray(prefs.getString("history_json", "[]") ?: "[]")
    val hist = buildList { for (i in 0 until arr.length()) { val o = arr.optJSONObject(i) ?: continue; val s = o.optLong("start", -1L); val e = o.optLong("end", -1L); if (s > 0L && e >= s) add(FastingSessionRecord(s, e)) } }
    FastingPersistedState(isRunning, startRaw, endRaw, targetHours, hist)
}.getOrDefault(FastingPersistedState(false, null, null, 16, emptyList()))
private fun saveFastingState(context: Context, state: FastingPersistedState) = runCatching {
    val arr = JSONArray().apply { state.history.take(15).forEach { put(JSONObject().put("start", it.startEpochMs).put("end", it.endEpochMs)) } }
    context.getSharedPreferences("cockpit_fasting_prefs", Context.MODE_PRIVATE).edit().putBoolean("is_running", state.isRunning).putLong("start_epoch_ms", state.startEpochMs ?: -1L).putLong("last_end_epoch_ms", state.lastEndEpochMs ?: -1L).putInt("target_hours", state.targetHours).putString("history_json", arr.toString()).apply()
}
private fun syncFastingStateToWidgetStorage(context: Context, state: FastingPersistedState) {
    // Ne doit jamais faire planter l'app : chaque appel externe est isolé.
    runCatching {
        val storage = FastingStorage(context); val startMs = state.startEpochMs ?: 0L
        if (state.isRunning && startMs > 0L && (!storage.isActive || storage.startEpochMs != startMs)) { storage.reset(); storage.startEpochMs = startMs; storage.isActive = true }
        else if (!state.isRunning && storage.isActive) { val endMs = state.lastEndEpochMs ?: 0L; if (storage.startEpochMs > 0L && endMs >= storage.startEpochMs) storage.recordCompletedSession(storage.startEpochMs, endMs); storage.reset() }
    }.onFailure { Log.w("CockpitFasting", "sync storage jeûne échouée", it) }
    runCatching { FastingWidgetProvider.updateAllWidgets(context) }
        .onFailure { Log.w("CockpitFasting", "maj widget jeûne échouée", it) }
}
private fun computeFastingMonthRecords(context: Context, state: FastingPersistedState, yearMonth: YearMonth): List<FastingDayRecord> {
    val zone = ZoneId.systemDefault(); val manual = loadManualFastingMonthHours(context, yearMonth); val computedMax = mutableMapOf<Int, Float>()
    fun addSession(startMs: Long, endMs: Long) { if (endMs <= startMs) return; val dt = Instant.ofEpochMilli(startMs).atZone(zone).toLocalDate(); if (YearMonth.from(dt) == yearMonth) { val h = ((endMs - startMs) / 3_600_000.0).toFloat(); computedMax[dt.dayOfMonth] = max(computedMax[dt.dayOfMonth] ?: 0f, h) } }
    for (rec in state.history.distinctBy { it.startEpochMs }) addSession(rec.startEpochMs, rec.endEpochMs)
    if (state.isRunning && state.startEpochMs != null && state.startEpochMs > 0L) addSession(state.startEpochMs, max(System.currentTimeMillis(), state.startEpochMs))
    return (1..yearMonth.lengthOfMonth()).map { day -> FastingDayRecord(day, manual[day] ?: computedMax[day]) }
}
private data class WeekDayFastingCell(val shortLetter: String, val durationMs: Long)
private fun computeAlignedWeekDayCells(context: Context, state: FastingPersistedState, nowEpochMs: Long, weekOffset: Int = 0): List<WeekDayFastingCell> {
    val zone = ZoneId.systemDefault(); val weekStart = Instant.ofEpochMilli(nowEpochMs).atZone(zone).toLocalDate().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).plusWeeks(weekOffset.toLong())
    val letters = listOf("Lun", "Mar", "Mer", "Jeu", "Ven", "Sam", "Dim"); val totals = LongArray(7)
    fun addSession(startMs: Long, endMs: Long) { val idx = ChronoUnit.DAYS.between(weekStart, Instant.ofEpochMilli(startMs).atZone(zone).toLocalDate()).toInt(); if (idx in 0..6) totals[idx] += max(0L, endMs - startMs) }
    for (rec in state.history.distinctBy { it.startEpochMs }) addSession(rec.startEpochMs, rec.endEpochMs)
    // Jeûne en cours : compter le temps déjà écoulé, comme le calendrier mensuel
    if (state.isRunning && state.startEpochMs != null && state.startEpochMs > 0L) addSession(state.startEpochMs, max(nowEpochMs, state.startEpochMs))
    // Heures saisies manuellement dans le calendrier : prendre le max, comme le mois
    val manualPrefs = context.getSharedPreferences("cockpit_fasting_calendar", Context.MODE_PRIVATE)
    for (idx in 0..6) {
        val date = weekStart.plusDays(idx.toLong())
        val key = String.format(Locale.ROOT, "%04d-%02d-%02d", date.year, date.monthValue, date.dayOfMonth)
        if (manualPrefs.contains(key)) { val h = manualPrefs.getFloat(key, -1f); if (h >= 0f) totals[idx] = max(totals[idx], (h * 3_600_000f).toLong()) }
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

private data class TracePoint(val lat: Double, val lon: Double)
private data class DisciplineTraceData(val activityId: String, val name: String, val startTimeLocal: String, val distanceKm: Double, val elevationGainM: Int, val points: List<TracePoint>)
private data class LoadedMapTile(val tx: Int, val ty: Int, val bitmap: ImageBitmap)
private data class MapOverlayBundle(val zoom: Int, val originWorldX: Double, val originWorldY: Double, val spanWorldX: Double, val spanWorldY: Double, val tiles: List<LoadedMapTile>)
private data class MoonPhaseInfo(val emoji: String, val label: String, val illuminationPct: Int)
private data class CachedAgendaWeather(val agenda: AgendaContext, val weatherLeft: WeatherLocationBlock, val weatherRight: WeatherLocationBlock)
private data class HealthMetricEntry(val label: String, val value: String, val dateLabel: String = "", val isMealRow: Boolean = false)
private data class HealthBlockGroup(val id: String, val title: String, val accentColor: Color, val icon: ImageVector, val items: List<HealthMetricEntry>)
private data class WeeklyDayWeather(val dayShort: String, val dateShort: String, val icon: String, val minTemp: String, val maxTemp: String, val rainPct: String)

private data class CockpitPalette(
    val isDark: Boolean, val screenBg: Color, val screenGradient: Brush, val cardBg: Color, val cardGradient: Brush?,
    val subCardBg: Color, val subCardGradient: Brush?, val deepSubCardBg: Color, val deepSubCardGradient: Brush?,
    val pillBg: Color, val pillSelectedBg: Color, val pillSelectedText: Color, val borderColor: Color, val dividerColor: Color,
    val textPrimary: Color, val textSecondary: Color, val textMuted: Color,
    val accentBlue: Color, val accentGreen: Color, val accentPurple: Color, val accentAmber: Color, val accentRed: Color
)
private fun cockpitPalette(isDark: Boolean): CockpitPalette = if (isDark) {
    CockpitPalette(true, Color(0xFF1A0A0C), Brush.linearGradient(listOf(Color(0xFF240B0E), Color(0xFF180C10))), Color(0xFF2B1115), Brush.linearGradient(listOf(Color(0xFF331318), Color(0xFF261217))), Color(0xFFF6EFE0), null, Color(0xFFEDE2CC), null, Color(0xFF3B191E), Color(0xFFFBBF24), Color(0xFF141414), Color(0xFF6B2D35), Color(0xFFD6C8AE), Color(0xFF161616), Color(0xFF2C2C2C), Color(0xFF5C554B), Color(0xFF0369A1), Color(0xFF15803D), Color(0xFF7E22CE), Color(0xFFB45309), Color(0xFFB91C1C))
} else {
    CockpitPalette(false, Color(0xFFFBF3E4), Brush.linearGradient(listOf(Color(0xFFFDF6EA), Color(0xFFF8EFE0))), Color(0xFF991B1B), Brush.linearGradient(listOf(Color(0xFFA81D1D), Color(0xFF8E1919))), Color(0xFFFFFBF2), null, Color(0xFFF3EAD8), null, Color(0xFF7F1D1D), Color(0xFFFBBF24), Color(0xFF141414), Color(0xFF7F1D1D), Color(0xFFE2D6C1), Color(0xFF161616), Color(0xFF2C2C2C), Color(0xFF5C554B), Color(0xFF0369A1), Color(0xFF15803D), Color(0xFF7E22CE), Color(0xFFB45309), Color(0xFFB91C1C))
}

private fun computeMasterCategoryForRaceDate(raceDateRaw: String, birthDate: LocalDate = ATHLETE_BIRTH_DATE, genderCode: String = ATHLETE_GENDER_CODE): String {
    val raceDate = parseFlexibleLocalDate(raceDateRaw) ?: LocalDate.now()
    val seasonEndYear = if (raceDate.monthValue >= 9) raceDate.year + 1 else raceDate.year
    val seasonAge = seasonEndYear - birthDate.year
    val code = when { seasonAge < 35 -> "SEN"; seasonAge >= 90 -> "M11"; else -> "M${(seasonAge - 35) / 5}" }
    return "$code$genderCode"
}
private fun formatCategoryAndRankLabel(raceDateRaw: String, categoryRank: String?): String {
    val category = computeMasterCategoryForRaceDate(raceDateRaw); val cleanRank = categoryRank?.trim().orEmpty()
    return if (cleanRank.isNotEmpty()) "Cat . $category : $cleanRank" else "Cat . $category"
}
private fun isOfficialRaceActivity(item: ActivityItem): Boolean = Normalizer.normalize(item.eventType.lowercase(Locale.FRANCE).trim(), Normalizer.Form.NFD).replace("\\p{Mn}+".toRegex(), "") == "course"
private fun buildOfficialRaceKey(item: ActivityItem): String = "race_${item.date.trim().lowercase(Locale.FRANCE)}_${item.title.trim().lowercase(Locale.FRANCE)}".hashCode().toString()
private fun mergeGarminOfficialRaces(existingRaces: List<OfficialRace>, garminRaces: List<ActivityItem>): List<OfficialRace> {
    val byId = existingRaces.associateBy { it.id }.toMutableMap()
    val byTitleDate = existingRaces.associateBy { "${it.name.trim().lowercase(Locale.FRANCE)}|${it.dateLabel.trim().lowercase(Locale.FRANCE)}" }.toMutableMap()
    for (act in garminRaces) {
        val key = "${act.title.trim().lowercase(Locale.FRANCE)}|${act.date.trim().lowercase(Locale.FRANCE)}"
        val matched = byTitleDate[key]
        val distanceFormatted = act.distanceKm.trim().takeIf { it.isNotBlank() && it != "0,00" && it != "0.00" }?.let { if (it.endsWith("km")) it else "$it km" }.orEmpty()
        val timeInfo = listOfNotNull(act.durationSec.trim().takeIf { it.isNotBlank() }, act.pace.trim().removeSuffix("/km").trim().takeIf { it.isNotBlank() }?.let { "$it/km" }).joinToString(" • ")
        if (matched != null) {
            val updated = matched.copy(name = matched.name.ifBlank { act.title }, dateLabel = matched.dateLabel.ifBlank { act.date }, distanceLabel = matched.distanceLabel.ifBlank { distanceFormatted }, targetTime = matched.targetTime.ifBlank { timeInfo })
            byId[updated.id] = updated; byTitleDate[key] = updated
        } else {
            val id = buildOfficialRaceKey(act)
            val created = OfficialRace(id, act.title, act.date, "", "", distanceFormatted, "", timeInfo, "")
            byId[id] = created; byTitleDate.putIfAbsent(key, created)
        }
    }
    return byId.values.toList()
}
private fun computeMoonPhaseForDate(date: LocalDate = LocalDate.now()): MoonPhaseInfo {
    val cyclePos = ((((date.toEpochDay() + 2440587.5 + 0.5 - 2451550.26) % 29.53058867) + 29.53058867) % 29.53058867)
    val illumination = (((1.0 - cos(2.0 * Math.PI * (cyclePos / 29.53058867))) / 2.0) * 100.0).roundToInt().coerceIn(0, 100)
    // Croissant/décroissant selon l'âge lunaire (avant/après la pleine lune),
    // quartier/gibbeuse selon l'illumination : après le dernier quartier
    // (~50 %), c'est un croissant décroissant, pas un "dernier croissant".
    val croissante = cyclePos < 29.53058867 / 2.0
    val (emoji, label) = when {
        illumination <= 2 -> "🌑" to "Nouvelle lune"
        illumination >= 98 -> "🌕" to "Pleine lune"
        croissante && illumination < 45 -> "🌒" to "Premier croissant"
        croissante && illumination <= 55 -> "🌓" to "Premier quartier"
        croissante -> "🌔" to "Gibbeuse croissante"
        illumination > 55 -> "🌖" to "Gibbeuse décroissante"
        illumination >= 45 -> "🌗" to "Dernier quartier"
        else -> "🌘" to "Croissant décroissant"
    }
    return MoonPhaseInfo(emoji, label, illumination)
}

@FontRes private fun resolveTitleFontRes(context: Context): Int = listOf("ma_police", "leander", "title_font").firstNotNullOfOrNull { context.resources.getIdentifier(it, "font", context.packageName).takeIf { id -> id != 0 } } ?: 0
@FontRes private fun resolveBodyFontRes(context: Context): Int = listOf("ma_police", "leander", "body_font").firstNotNullOfOrNull { context.resources.getIdentifier(it, "font", context.packageName).takeIf { id -> id != 0 } } ?: 0
@Composable private fun rememberTitleFontFamily(): FontFamily { val c = LocalContext.current; return remember { val id = resolveTitleFontRes(c); if (id != 0) FontFamily(Font(id)) else FontFamily.SansSerif } }
@Composable private fun rememberBodyFontFamily(): FontFamily { val c = LocalContext.current; return remember { val id = resolveBodyFontRes(c); if (id != 0) FontFamily(Font(id)) else FontFamily.SansSerif } }

private fun agendaWeatherCacheFile(context: Context): File = File(context.filesDir, "agenda_weather_cache.json")
private fun saveAgendaAndWeatherCache(context: Context, agenda: AgendaContext, weatherLeft: WeatherLocationBlock, weatherRight: WeatherLocationBlock) = runCatching {
    val existing = runCatching { val f = agendaWeatherCacheFile(context); if (f.exists()) JSONObject(f.readText()) else JSONObject() }.getOrDefault(JSONObject())
    // Fusion champ par champ : un payload relu du cache (fête/météo vides,
    // enrichissement externe non refait) ne doit jamais écraser les valeurs
    // déjà mémorisées. On ne remplace que par du non-vide.
    val ag = existing.optJSONObject("agenda") ?: JSONObject()
    if (agenda.dateLabel.isNotBlank()) ag.put("dateLabel", agenda.dateLabel)
    if (agenda.nameDay.isNotBlank()) ag.put("nameDay", agenda.nameDay)
    if (agenda.schoolHolidays.isNotBlank()) ag.put("schoolHolidays", agenda.schoolHolidays)
    if (agenda.goals.isNotEmpty()) ag.put("goals", JSONArray().apply { agenda.goals.forEach { put(JSONObject().put("title", it.title).put("countdown", it.countdown).put("dateTime", it.dateTime).put("location", it.location).put("description", it.description)) } })
    existing.put("agenda", ag)
    fun enc(b: WeatherLocationBlock) = JSONObject().put("city", b.city).put("slots", JSONArray().apply { b.slots.forEach { put(JSONObject().put("hour", it.hour).put("condition", it.condition).put("tempC", it.tempC).put("rainPct", it.rainPct)) } })
    if (weatherLeft.slots.isNotEmpty()) existing.put("weatherLeft", enc(weatherLeft))
    if (weatherRight.slots.isNotEmpty()) existing.put("weatherRight", enc(weatherRight))
    agendaWeatherCacheFile(context).writeText(existing.toString())
}
private fun loadAgendaAndWeatherCache(context: Context): CachedAgendaWeather {
    val fallback = CachedAgendaWeather(AgendaContext(), WeatherLocationBlock(), WeatherLocationBlock())
    val f = agendaWeatherCacheFile(context)
    if (!f.exists()) return fallback
    return runCatching {
        val root = JSONObject(f.readText())
        val ag = root.optJSONObject("agenda")
        val goals = buildList {
            ag?.optJSONArray("goals")?.let { arr ->
                for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { g ->
                    add(RaceGoal(g.optString("title"), g.optString("countdown"), g.optString("dateTime"), g.optString("location"), g.optString("description")))
                }
            }
        }
        fun dec(o: JSONObject?): WeatherLocationBlock {
            if (o == null) return WeatherLocationBlock()
            val slots = buildList {
                o.optJSONArray("slots")?.let { arr ->
                    for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { s ->
                        add(WeatherSlot(s.optString("hour"), s.optString("condition"), s.optString("tempC"), s.optString("rainPct")))
                    }
                }
            }
            return WeatherLocationBlock(
                city = o.optString("city"),
                slots = slots
            )

        }
        CachedAgendaWeather(
            AgendaContext(ag?.optString("dateLabel").orEmpty(), ag?.optString("nameDay").orEmpty(), ag?.optString("schoolHolidays").orEmpty(), goals),
            dec(root.optJSONObject("weatherLeft")),
            dec(root.optJSONObject("weatherRight"))
        )
    }.getOrElse { fallback }
}


@Composable private fun StyledSurfaceCard(modifier: Modifier = Modifier, shape: Shape = RoundedCornerShape(16.dp), border: BorderStroke? = null, solidColor: Color, gradient: Brush?, content: @Composable () -> Unit) {
    Card(modifier = modifier, shape = shape, border = border, colors = CardDefaults.cardColors(containerColor = if (gradient != null) Color.Transparent else solidColor)) {
        if (gradient != null) Box(modifier = Modifier.fillMaxSize().background(gradient)) { content() } else content()
    }
}
@Composable private fun SectionBadgePill(text: String, accentColor: Color, bodyFontFamily: FontFamily, icon: ImageVector? = null, modifier: Modifier = Modifier) {
    Box(modifier = modifier.clip(RoundedCornerShape(50)).background(Color(0xFFFBBF24)).padding(horizontal = 10.dp, vertical = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            if (icon != null) Icon(icon, null, tint = Color(0xFF141414), modifier = Modifier.size(13.dp))
            Text(text, style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, fontWeight = FontWeight.ExtraBold, color = Color(0xFF141414), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
        }
    }
}

private data class MicroTarget(val name: String, val unit: String, val value: Float, val minRec: Float, val maxRec: Float)
@Composable private fun MicronutritionPage(palette: CockpitPalette, titleFontFamily: FontFamily, bodyFontFamily: FontFamily, modifier: Modifier = Modifier, microRow: MicroRow? = null, todayIso: String = "") {
    val minerals = remember(microRow) {
        listOf(
            MicroTarget("Magnésium", "mg", microRow?.mgMg?.toFloat() ?: 0f, 350f, 450f),
            MicroTarget("Potassium", "mg", microRow?.kMg?.toFloat() ?: 0f, 3500f, 4700f),
            MicroTarget("Calcium", "mg", microRow?.caMg?.toFloat() ?: 0f, 800f, 1200f),
            MicroTarget("Fer", "mg", microRow?.feMg?.toFloat() ?: 0f, 8f, 14f),
            MicroTarget("Zinc", "mg", microRow?.znMg?.toFloat() ?: 0f, 9f, 14f),
            MicroTarget("Sodium", "mg", microRow?.naMg?.toFloat() ?: 0f, 1200f, 2300f)
        )
    }
    val vitamins = remember(microRow) {
        listOf(
            MicroTarget("Vitamine A", "µg", microRow?.vitAUg?.toFloat() ?: 0f, 750f, 1500f),
            MicroTarget("Vitamine C", "mg", microRow?.vitCMg?.toFloat() ?: 0f, 90f, 200f),
            MicroTarget("Vitamine D", "µg", microRow?.vitDUg?.toFloat() ?: 0f, 15f, 25f),
            MicroTarget("Vitamine B12", "µg", microRow?.vitB12Ug?.toFloat() ?: 0f, 2.4f, 6f),
            MicroTarget("Vitamine B9", "µg", microRow?.vitB9Ug?.toFloat() ?: 0f, 300f, 400f),
            MicroTarget("Vitamine E", "mg", microRow?.vitEMg?.toFloat() ?: 0f, 12f, 20f)
        )
    }
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(if (microRow == null) "Aujourd'hui ($todayIso) : aucun repas enregistré, compteurs à zéro." else "Aujourd'hui ($todayIso) : apports de tes repas du jour.", style = MaterialTheme.typography.bodySmall, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.textSecondary)
        MicroGroupCard("MINÉRAUX", minerals, palette.accentBlue, palette, titleFontFamily, bodyFontFamily)
        MicroGroupCard("VITAMINES", vitamins, palette.accentGreen, palette, titleFontFamily, bodyFontFamily)
    }
}
@Composable private fun MicroGroupCard(title: String, items: List<MicroTarget>, accent: Color, palette: CockpitPalette, titleFontFamily: FontFamily, bodyFontFamily: FontFamily) {
    StyledSurfaceCard(modifier = Modifier.fillMaxWidth(), border = BorderStroke(1.5.dp, palette.borderColor), solidColor = palette.cardBg, gradient = palette.cardGradient) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionBadgePill(title, accent, titleFontFamily)
            items.forEach { item ->
                val statusColor = when { item.value in item.minRec..item.maxRec -> Color(0xFF16A34A); item.value < item.minRec * 0.75f || item.value > item.maxRec * 1.25f -> Color(0xFFDC2626); else -> Color(0xFFF59E0B) }
                val statusLabel = when { item.value < item.minRec -> "Bas"; item.value > item.maxRec -> "Haut"; else -> "OK" }
                val ratio = (item.value / item.maxRec.coerceAtLeast(0.01f)).coerceIn(0f, 1f)
                StyledSurfaceCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, palette.dividerColor), solidColor = palette.subCardBg, gradient = palette.subCardGradient) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(item.name, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("${item.value} / ${item.minRec.toInt()}–${item.maxRec.toInt()} ${item.unit}", style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, color = palette.textSecondary)
                                Box(modifier = Modifier.clip(RoundedCornerShape(50)).background(statusColor).padding(horizontal = 8.dp, vertical = 2.dp)) { Text(statusLabel, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White, fontFamily = bodyFontFamily) }
                            }
                        }
                        Box(modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)).background(palette.deepSubCardBg)) { Box(modifier = Modifier.fillMaxWidth(ratio).fillMaxHeight().clip(RoundedCornerShape(50)).background(statusColor)) }
                    }
                }
            }
        }
    }
}


// Table Ciqual embarquee (assets/ciqual_mini.json, Anses 2025,
// Licence Ouverte Etalab 2.0) : recherche locale instantanee,
// comme dans Muscu Tracker. Chargee une seule fois.
private var ciqualCache: List<RefMicroCatalogEntry>? = null
private fun loadCiqualEntries(context: android.content.Context): List<RefMicroCatalogEntry> {
    ciqualCache?.let { return it }
    val out = mutableListOf<RefMicroCatalogEntry>()
    runCatching {
        val text = context.assets.open("ciqual_mini.json").bufferedReader().use { it.readText() }
        val aliments = JSONObject(text).optJSONArray("aliments")
        if (aliments != null) {
            for (i in 0 until aliments.length()) {
                val a = aliments.optJSONObject(i) ?: continue
                val nom = a.optString("nom").trim()
                if (nom.isBlank()) continue
                fun num(k: String): Double {
                    val v = a.optDouble(k, Double.NaN)
                    return if (v.isNaN() || v < 0.0) 0.0 else v
                }
                out.add(RefMicroCatalogEntry(
                    cle = slugifyKey(nom), nom = nom,
                    kcal100 = num("kcal"), carbs100 = num("glucides"),
                    protein100 = num("proteines"), fat100 = num("lipides")
                ))
            }
        }
    }
    if (out.isNotEmpty()) ciqualCache = out
    return out
}

// Ligne aliment facon page de saisie dediee : nom, portion habituelle,
// kcal de la portion, bouton + vert pour ajout rapide. Tap sur la ligne
// = fiche detail (portion modifiable, macros, notation).
@Composable
private fun FoodEntryRow(entry: RefMicroCatalogEntry, portionG: Double, palette: CockpitPalette, bodyFontFamily: FontFamily, onOpen: () -> Unit, onQuickAdd: () -> Unit, source: String = "") {
    val portionKcal = entry.kcal100 * portionG / 100.0
    StyledSurfaceCard(
        modifier = Modifier.fillMaxWidth().clickable { onOpen() },
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, palette.dividerColor),
        solidColor = palette.cardBg,
        gradient = palette.cardGradient
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(entry.nom, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = Color(0xFFFFFBF2), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${if (portionG % 1.0 == 0.0) portionG.toInt().toString() else portionG.toString()} g • P ${entry.protein100.roundToInt()} g • G ${entry.carbs100.roundToInt()} g • L ${entry.fat100.roundToInt()} g / 100 g" + if (source.isNotBlank()) " • $source" else "", style = MaterialTheme.typography.bodySmall, fontFamily = bodyFontFamily, color = Color(0xFFE7D8C1))
            }
            Text("${portionKcal.roundToInt()} kcal", fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = Color(0xFFFFFBF2))
            Spacer(Modifier.width(8.dp))
            Surface(shape = CircleShape, color = Color(0xFF16A34A), modifier = Modifier.size(38.dp).clickable { onQuickAdd() }) {
                Box(contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Add, contentDescription = "Ajouter", tint = Color.White) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun MealsCockpitPage(
    endpointUrl: String,
    weightKg: Double,
    activeBurnedKcal: Int,
    refMicro: Map<String, RefMicroCatalogEntry>,
    templates: List<MealTemplateUi>,
    rawRootJson: JSONObject?,
    activities: List<ActivityItem>,
    palette: CockpitPalette,
    titleFontFamily: FontFamily,
    bodyFontFamily: FontFamily,
    playClick: () -> Unit,
    onSaved: () -> Unit,
    // Jour affiche et journal alcool partages avec la page Alcool
    // (etat remonte dans CockpitScreen) : meme jour, memes entrees,
    // aucun double comptage.
    selectedDateIso: String,
    onSelectedDateChange: (String) -> Unit,
    alcoholEntries: List<AlcoholEntry>,
    onOpenAlcoholPage: () -> Unit,
    onOpenHydrationPage: () -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    val mealContext = LocalContext.current
    var localFavorites by remember { mutableStateOf(loadLocalMealFavorites(mealContext)) }
    val allFavorites = remember(templates, localFavorites, rawRootJson, selectedDateIso) {
        val saved = localFavorites + templates.filter { tpl -> localFavorites.none { it.name.equals(tpl.name, ignoreCase = true) } }
        // Repas types automatiques : les repas deja enregistres les jours
        // precedents, dedoublonnes, proposes tels quels dans Favoris.
        val signatures = saved.map { tpl -> tpl.items.map { it.cle to it.grammes }.toSet() }.toMutableSet()
        val auto = mutableListOf<MealTemplateUi>()
        parseRepasLogHistory(rawRootJson).forEach { (date, repas, items) ->
            if (date == selectedDateIso || items.isEmpty()) return@forEach
            val sig = items.map { it.cle to it.grammes }.toSet()
            if (sig in signatures) return@forEach
            signatures.add(sig)
            val jour = runCatching { LocalDate.parse(date) }.getOrNull()
            val label = if (jour != null) String.format(Locale.FRANCE, "%02d/%02d", jour.dayOfMonth, jour.monthValue) else date
            auto.add(MealTemplateUi("$repas du $label", repas, items))
        }
        saved + auto.take(12)
    }
    val today = remember { LocalDate.now() }
    val selectedDate = remember(selectedDateIso) {
        val parsed = runCatching { LocalDate.parse(selectedDateIso) }.getOrDefault(today)
        if (parsed.isAfter(today)) today else parsed
    }
    val selectedIso = selectedDate.toString()
    val isToday = selectedDate == today
    // Calories actives par jour, depuis les activités synchronisées (comme le Calendrier repas)
    val activeByDay = remember(activities) {
        val map = mutableMapOf<LocalDate, Int>()
        activities.forEach { act ->
            val date = parseFlexibleDateWithFrenchMonths(act.date, today.year) ?: parseFlexibleLocalDate(act.date)
            val kcal = parseNumberFrench(act.caloriesKcal)?.roundToInt() ?: 0
            if (date != null && kcal > 0) map[date] = (map[date] ?: 0) + kcal
        }
        map
    }
    val dayActiveKcal = if (isToday) activeBurnedKcal else (activeByDay[selectedDate] ?: 0)
    var goalMode by rememberSaveable { mutableStateOf("Maintien") }
    val goalDeltaKcal = when (goalMode) {
        "Sèche" -> -250
        "Prise" -> 250
        else -> 0
    }
    val baseTargetKcal = max(1400, GARMIN_BASE_CALORIES_KCAL + goalDeltaKcal)
    val totalBudgetKcal = max(1400, baseTargetKcal + max(0, dayActiveKcal))

    // Repas du jour choisi lus dans Repas_Log ; les validations locales priment
    // le temps que la synchro de retour ramène les lignes à jour.
    var localSavedByDate by remember { mutableStateOf<Map<String, Map<String, List<MealDraftRowUi>>>>(emptyMap()) }
    val loggedByMeal = remember(rawRootJson, selectedIso, localSavedByDate) {
        parseRepasLogForDate(rawRootJson, selectedIso) + (localSavedByDate[selectedIso] ?: emptyMap())
    }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }

        fun mealTotals(rows: List<MealDraftRowUi>): QuadMacros {
        var kcal = 0.0; var carbs = 0.0; var prot = 0.0; var fat = 0.0
        rows.forEach { r ->
            val g = r.grammesText.replace(",", ".").toDoubleOrNull() ?: 0.0
            val rawKey = r.cle.trim().lowercase(Locale.FRANCE)
            val slugKey = slugifyKey(rawKey)
            val ref = refMicro[rawKey] ?: refMicro[slugKey]
            val ratio = g / 100.0
            if (ref != null) {
                kcal += ref.kcal100 * ratio
                carbs += ref.carbs100 * ratio
                prot += ref.protein100 * ratio
                fat += ref.fat100 * ratio
            }
        }
        return QuadMacros(kcal, carbs, prot, fat)
    }
fun mealMicroTotals(rows: List<MealDraftRowUi>): Map<String, Double> {
    val totals = mutableMapOf<String, Double>()
    rows.forEach { row ->
        val grams = row.grammesText.replace(',', '.').toDoubleOrNull() ?: 0.0
        if (grams <= 0.0) return@forEach
        val factor = grams / 100.0
        val keySlug = slugifyKey(row.cle)
        val refEntry = refMicro[row.cle.trim().lowercase(Locale.FRANCE)]
            ?: refMicro.entries.firstOrNull { slugifyKey(it.key) == keySlug }?.value
        if (refEntry != null) {
            refEntry.micros100.forEach { (k, v) ->
                totals[k] = (totals[k] ?: 0.0) + v * factor
            }
        }
    }
    return totals
}


    // Consommations d'alcool : journal partage (page Alcool), filtre sur
    // le jour affiche comme les repas. L'ajout se fait sur la page dediee ;
    // ici, seul le bloc compact sous les repas affiche le total du jour.
    val alcoholDayEntries = alcoholEntries.filter { it.dateIso == selectedIso }
    val alcoholDayKcal = alcoholDayEntries.sumOf { alcoholDrinkByKey(it.drinkKey)?.kcal ?: 0 }

    val allRows = loggedByMeal.values.flatten()
    val dayTotals = mealTotals(allRows)
    // Kcal alcool injectées dans les « Mangées » du jour affiché (kcal
    // seules : les macros P/G/L restent celles des repas).
    val eatenKcal = dayTotals.kcal.roundToInt() + alcoholDayKcal
    val remainingKcal = totalBudgetKcal - eatenKcal
    val progress = if (totalBudgetKcal <= 0) 0f else (eatenKcal.toFloat() / totalBudgetKcal.toFloat()).coerceIn(0f, 1.25f)

    val protTargetG = max(80.0, weightKg * 2.0)
    val fatTargetG = max(45.0, weightKg * 1.0)
    val carbsTargetG = max(50.0, (totalBudgetKcal - protTargetG * 4.0 - fatTargetG * 9.0) / 4.0)

    val meals = listOf("Petit-déjeuner", "Déjeuner", "Dîner", "En-cas")
    val mealShares = mapOf("Petit-déjeuner" to 0.25f, "Déjeuner" to 0.35f, "Dîner" to 0.30f, "En-cas" to 0.10f)

    var showEditor by remember { mutableStateOf(false) }
    var activeMeal by remember { mutableStateOf("Petit-déjeuner") }
    var templateNameInput by remember { mutableStateOf("") }
    var draftRows by remember { mutableStateOf<List<MealDraftRowUi>>(emptyList()) }
    var searchFilter by remember { mutableStateOf("") }
    var favoriteSearch by remember { mutableStateOf("") }
    var editorTab by remember { mutableStateOf("base") }
    var baseFilter by remember { mutableStateOf("frequents") }
    var editorMessage by remember { mutableStateOf<String?>(null) }
    var selectedEntry by remember { mutableStateOf<RefMicroCatalogEntry?>(null) }
    var ciqualEntries by remember { mutableStateOf<List<RefMicroCatalogEntry>>(emptyList()) }
    var offNameResults by remember { mutableStateOf<List<OpenFoodFactsNameResult>>(emptyList()) }
    var offSearching by remember { mutableStateOf(false) }
    var selectedExternal by remember { mutableStateOf<Pair<Map<String, String>, String>?>(null) }
    LaunchedEffect(showEditor) {
        if (ciqualEntries.isEmpty()) {
            ciqualEntries = withContext(Dispatchers.IO) { loadCiqualEntries(mealContext) }
        }
    }
    // Aliment Ciqual / Open Food Facts : d'abord enregistre dans Ma base
    // (Ref_Micro), puis ajoute au repas, pour que les totaux comptent.
    fun addExternalEntry(entry: RefMicroCatalogEntry, grams: Double, micros: Map<String, String>, notes: String) {
        scope.launch {
            editorMessage = "Enregistrement de ${entry.nom} dans ta base..."
            val payloadMap = mutableMapOf<String, Any?>(
                "Cle" to entry.cle, "Nom" to entry.nom, "Notes" to notes,
                "Kcal_100g" to entry.kcal100, "Glucides_100g" to entry.carbs100,
                "Proteines_100g" to entry.protein100, "Lipides_100g" to entry.fat100
            )
            MICRO_KEYS.forEach { k -> payloadMap[k] = micros[k]?.replace(',', '.')?.toDoubleOrNull() ?: 0.0 }
            val res = upsertRefMicroToAppsScript(endpointUrl, payloadMap)
            if (res.first) {
                draftRows = draftRows + MealDraftRowUi(entry.cle, if (grams % 1.0 == 0.0) grams.toInt().toString() else grams.toString(), activeMeal)
                selectedEntry = null
                selectedExternal = null
                searchFilter = ""
                offNameResults = emptyList()
                editorMessage = "${entry.nom} ajouté à ta base et au repas."
                onSaved()
            } else {
                editorMessage = "Échec d'enregistrement dans ta base : ${res.second}"
            }
        }
    }
    var portionText by remember { mutableStateOf("100") }
    // Garde-fou anti-perte : nombre de lignes enregistrées à l'ouverture et
    // suppressions explicites (corbeille) pendant l'édition.
    var editorInitialCount by remember { mutableIntStateOf(0) }
    var editorExplicitDeletions by remember { mutableIntStateOf(0) }
    var noteOpenRows by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var showNewFoodForm by rememberSaveable { mutableStateOf(false) }

    // Le bouton + et le clic sur la bande du repas ouvrent LE MEME editeur,
    // toujours pre-charge avec toutes les lignes deja enregistrees du repas
    // du jour affiche : valider renvoie la liste complete affichee, jamais
    // le seul nouvel aliment.
    fun openEditor(meal: String) {
        activeMeal = meal
        val existing = loggedByMeal[meal].orEmpty()
        draftRows = existing
        editorInitialCount = existing.count { it.cle.isNotBlank() }
        editorExplicitDeletions = 0
        editorMessage = null
        noteOpenRows = emptySet()
        templateNameInput = ""
        searchFilter = ""
        favoriteSearch = ""
        editorTab = "base"
        baseFilter = "frequents"
        selectedEntry = null
        selectedExternal = null
        offNameResults = emptyList()
        portionText = "100"
        showEditor = true
    }

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            listOf("Sèche", "Maintien", "Prise").forEach { mode ->
                FilterChip(
                    selected = goalMode == mode,
                    onClick = { playClick(); goalMode = mode },
                    label = { Text(mode, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold) }
                )
            }
        }

        statusMessage?.let { msg ->
            StyledSurfaceCard(modifier = Modifier.fillMaxWidth(), border = BorderStroke(1.dp, Color(0xFFFBBF24)), solidColor = palette.subCardBg, gradient = palette.subCardGradient) {
                Text(msg, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.textPrimary, modifier = Modifier.padding(12.dp))
            }
        }

        StyledSurfaceCard(modifier = Modifier.fillMaxWidth(), border = BorderStroke(1.5.dp, palette.borderColor), solidColor = palette.cardBg, gradient = palette.cardGradient) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFFFBBF24),
                        modifier = Modifier.size(44.dp).clickable { playClick(); onSelectedDateChange(selectedDate.minusDays(1).toString()) }
                    ) {
                        Box(contentAlignment = Alignment.Center) { Text("◀", fontFamily = titleFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = Color(0xFF141414)) }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(if (isToday) "Aujourd'hui" else formatFrenchDayMonthYear(selectedDate), style = MaterialTheme.typography.titleMedium, fontFamily = titleFontFamily, fontWeight = FontWeight.Bold, color = Color(0xFFFFFBF2), maxLines = 1)
                        if (!isToday) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0xFFFBBF24),
                                modifier = Modifier.clickable { playClick(); onSelectedDateChange(today.toString()) }
                            ) {
                                Text("↩ Revenir à aujourd'hui", style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = Color(0xFF141414), modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                            }
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (isToday) Color(0xFFFBBF24).copy(alpha = 0.35f) else Color(0xFFFBBF24),
                        modifier = Modifier.size(44.dp).clickable(enabled = !isToday) { playClick(); onSelectedDateChange(selectedDate.plusDays(1).toString()) }
                    ) {
                        Box(contentAlignment = Alignment.Center) { Text("▶", fontFamily = titleFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = Color(0xFF141414)) }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    SectionBadgePill("RÉSUMÉ • $selectedIso", palette.accentGreen, titleFontFamily)
                    Text("Base $baseTargetKcal + Act. $dayActiveKcal", style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, color = Color(0xFFFFFBF2))
                }
                if (!isToday) Text("Jour passé : budget = base + calories actives des activités synchronisées ce jour-là (Act. 0 si aucune). Tu peux ajouter les aliments oubliés, ils seront enregistrés à cette date.", style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, color = Color(0xFFE7D8C1))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$eatenKcal", style = MaterialTheme.typography.headlineSmall, fontFamily = titleFontFamily, fontWeight = FontWeight.Bold, color = Color(0xFFFFFBF2))
                        Text("Mangées", style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, color = Color(0xFFE7D8C1))
                    }
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(116.dp)) {
                        val ringColor = if (remainingKcal >= 0) Color(0xFF10B981) else Color(0xFFEF4444)
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val stroke = Stroke(width = 11.dp.toPx(), cap = StrokeCap.Round)
                            drawArc(Color.White.copy(alpha = 0.2f), 135f, 270f, false, style = stroke)
                            drawArc(ringColor, 135f, 270f * progress.coerceIn(0f, 1f), false, style = stroke)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$remainingKcal", style = MaterialTheme.typography.titleLarge, fontFamily = titleFontFamily, fontWeight = FontWeight.Bold, color = Color(0xFFFFFBF2))
                            Text("Restantes", style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, color = Color(0xFFE7D8C1))
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$dayActiveKcal", style = MaterialTheme.typography.headlineSmall, fontFamily = titleFontFamily, fontWeight = FontWeight.Bold, color = Color(0xFFFBBF24))
                        Text("Brûlées", style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, color = Color(0xFFE7D8C1))
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CockpitMacroBar("Glucides", dayTotals.carbs, carbsTargetG, Color(0xFF38BDF8), bodyFontFamily, Modifier.weight(1f))
                    CockpitMacroBar("Protéines", dayTotals.protein, protTargetG, Color(0xFF34D399), bodyFontFamily, Modifier.weight(1f))
                    CockpitMacroBar("Lipides", dayTotals.fat, fatTargetG, Color(0xFFFBBF24), bodyFontFamily, Modifier.weight(1f))
                }
                if (alcoholDayKcal > 0) Text("🍷 dont alcool : $alcoholDayKcal kcal (comptées dans les Mangées, macros des repas inchangées)", style = MaterialTheme.typography.labelMedium, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = Color(0xFFFBBF24))
            }
        }

        StyledSurfaceCard(modifier = Modifier.fillMaxWidth(), border = BorderStroke(1.5.dp, palette.borderColor), solidColor = palette.cardBg, gradient = palette.cardGradient) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionBadgePill("ALIMENTATION", palette.accentAmber, titleFontFamily)
                meals.forEach { meal ->
                    val rows = loggedByMeal[meal].orEmpty()
                    val t = mealTotals(rows)
                    val mealTarget = (totalBudgetKcal * (mealShares[meal] ?: 0.25f)).roundToInt()
                    val preview = rows.mapNotNull { r ->
                        val cle = r.cle.trim().lowercase(Locale.FRANCE)
                        if (cle.isEmpty()) return@mapNotNull null
                        val nom = refMicro[cle]?.nom ?: cle
                        "$nom (${r.grammesText}g)"
                    }.joinToString(", ")

                    StyledSurfaceCard(
                        modifier = Modifier.fillMaxWidth().clickable { playClick(); openEditor(meal) },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, palette.dividerColor),
                        solidColor = palette.subCardBg,
                        gradient = palette.subCardGradient
                    ) {
                        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("$meal  →", fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                                Text("${t.kcal.roundToInt()} / $mealTarget kcal", style = MaterialTheme.typography.bodySmall, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.accentGreen)
                                if (preview.isNotBlank()) Text(preview, style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, color = palette.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFFFBBF24),
                                modifier = Modifier.size(38.dp).clickable { playClick(); openEditor(meal) }
                            ) {
                                Box(contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Add, contentDescription = "Ajouter", tint = Color(0xFF141414)) }
                            }
                        }
                    }
                }
            }
        }

        // Bloc compact sous la liste des repas : total alcool du jour
        // affiche (deja compte dans les Mangées ci-dessus), tap = page
        // Alcool dediee ou l'on ajoute/retire les verres.
        AlcoholCompactBlock(
            dayEntries = alcoholDayEntries,
            allEntries = alcoholEntries,
            isToday = isToday,
            weightKg = weightKg,
            palette = palette,
            titleFontFamily = titleFontFamily,
            bodyFontFamily = bodyFontFamily,
            playClick = playClick,
            onOpen = onOpenAlcoholPage
        )

        Button(onClick = { playClick(); onOpenHydrationPage() }, shape = RoundedCornerShape(50), colors = ButtonDefaults.buttonColors(containerColor = palette.accentBlue, contentColor = Color.White), modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Text("💧 Hydratation", fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, fontSize = 17.sp)
        }
        Button(onClick = { playClick(); showNewFoodForm = !showNewFoodForm }, shape = RoundedCornerShape(50), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFBBF24), contentColor = Color(0xFF141414)), modifier = Modifier.fillMaxWidth()) {
            Text(if (showNewFoodForm) "Masquer le nouvel aliment" else "+ Nouvel aliment dans ma base", fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold)
        }
        if (showNewFoodForm) RefMicroEditorCard(endpointUrl, palette, titleFontFamily, bodyFontFamily) { onSaved() }
    }
    if (showEditor) {
        val draftTotals = mealTotals(draftRows)
        val draftMicros = remember(draftRows, refMicro) { mealMicroTotals(draftRows) }
        val microLabels = mapOf(
            "Mg_mg" to ("Magnésium" to "mg"), "K_mg" to ("Potassium" to "mg"),
            "Ca_mg" to ("Calcium" to "mg"), "Fe_mg" to ("Fer" to "mg"),
            "Zn_mg" to ("Zinc" to "mg"), "Na_mg" to ("Sodium" to "mg"),
            "VitA_ug" to ("Vitamine A" to "µg"), "VitC_mg" to ("Vitamine C" to "mg"),
            "VitD_ug" to ("Vitamine D" to "µg"), "VitB12_ug" to ("Vitamine B12" to "µg"),
            "VitB9_ug" to ("Vitamine B9" to "µg"), "VitE_mg" to ("Vitamine E" to "mg")
        )
        val microSummary = MICRO_KEYS.mapNotNull { key ->
            val v = draftMicros[key] ?: 0.0
            val label = microLabels[key] ?: return@mapNotNull null
            if (v <= 0.0) null else "${label.first} ${String.format(Locale.FRANCE, "%,.0f", v)} ${label.second}"
        }.joinToString(" • ")
        // Aliments frequents : ceux du jour affiche + ceux des favoris, en acces rapide.
        val frequentPortions = remember(rawRootJson, activeMeal, allFavorites, refMicro) {
            // Frequents du type de repas en cours : aliments deja pris a ce
            // repas-la, portion la plus recente, tries par frequence.
            val counts = mutableMapOf<String, Int>()
            val lastPortion = linkedMapOf<String, Double>()
            parseRepasLogHistory(rawRootJson)
                .filter { it.second.equals(activeMeal, ignoreCase = true) }
                .forEach { (_, _, items) ->
                    items.forEach { item ->
                        counts[item.cle] = (counts[item.cle] ?: 0) + 1
                        if (item.cle !in lastPortion) lastPortion[item.cle] = item.grammes
                    }
                }
            allFavorites.filter { it.repas.equals(activeMeal, ignoreCase = true) }
                .flatMap { it.items }.forEach { item ->
                    if (item.cle !in lastPortion) lastPortion[item.cle] = item.grammes
                }
            lastPortion.entries
                .sortedByDescending { counts[it.key] ?: 0 }
                .mapNotNull { (cle, g) -> (refMicro[cle] ?: refMicro[slugifyKey(cle)])?.let { it to g } }
                .take(15)
        }

        // Page dediee plein ecran pour la saisie des aliments (plus un
        // panneau qui glisse) : recherche, frequents, fiche aliment, repas.
        Dialog(onDismissRequest = { if (!isSaving) showEditor = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
          Surface(modifier = Modifier.fillMaxSize(), color = palette.screenBg) {
            Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // En-tete : repas, date, total en direct
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = CircleShape, color = palette.subCardBg, modifier = Modifier.size(40.dp).clickable(enabled = !isSaving) { playClick(); showEditor = false }) {
                        Box(contentAlignment = Alignment.Center) { Text("✕", fontFamily = titleFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = palette.textPrimary) }
                    }
                    Column(modifier = Modifier.weight(1f).padding(horizontal = 10.dp)) {
                        Text(activeMeal, style = MaterialTheme.typography.titleLarge, fontFamily = titleFontFamily, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                        Text(if (isToday) "Aujourd'hui" else formatFrenchDayMonthYear(selectedDate), style = MaterialTheme.typography.bodySmall, fontFamily = bodyFontFamily, color = palette.textSecondary)
                    }
                    Surface(shape = RoundedCornerShape(50), color = Color(0xFF16A34A)) {
                        Text("${draftTotals.kcal.roundToInt()} kcal", fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp))
                    }
                }
                if (editorInitialCount > 0) Text("$editorInitialCount aliment(s) déjà dans ce repas — ils restent, tu peux en ajouter.", style = MaterialTheme.typography.bodySmall, fontFamily = bodyFontFamily, color = palette.accentGreen, fontWeight = FontWeight.Bold)
                editorMessage?.let { msg ->
                    StyledSurfaceCard(modifier = Modifier.fillMaxWidth(), border = BorderStroke(1.dp, Color(0xFFDC2626)), solidColor = palette.cardBg, gradient = palette.cardGradient) {
                        Text(msg, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = Color(0xFFDC2626), modifier = Modifier.padding(12.dp))
                    }
                }

                // Modes de saisie en tuiles, comme une page de recherche dediee
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(
                        Triple("base", "🔍", "Recherche"),
                        Triple("favoris", "⭐", "Favoris"),
                        Triple("nouveau", "📷", "Code-barres"),
                        Triple("nouveau", "＋", "Nouvel aliment")
                    ).forEach { (key, emoji, label) ->
                        val selected = editorTab == key && (key != "nouveau" || label == "Nouvel aliment")
                        Surface(
                            onClick = { playClick(); editorTab = key; selectedEntry = null },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) palette.accentGreen else palette.dividerColor),
                            color = palette.subCardBg
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(emoji, fontSize = 24.sp)
                                Text(label, style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.textPrimary, maxLines = 1)
                            }
                        }
                    }
                }
                // Grande barre de recherche bien visible (mode Recherche uniquement)
                if (editorTab == "base") OutlinedTextField(
                    value = searchFilter,
                    onValueChange = { searchFilter = it; editorTab = "base"; selectedEntry = null },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Rechercher", tint = palette.accentGreen) },
                    textStyle = MaterialTheme.typography.titleMedium.copy(fontFamily = bodyFontFamily),
                    label = { Text(when (activeMeal) { "Petit-déjeuner" -> "Qu'as-tu mangé ce matin ?"; "Déjeuner" -> "Qu'as-tu mangé ce midi ?"; "Dîner" -> "Qu'as-tu mangé ce soir ?"; else -> "Qu'as-tu grignoté ?" }, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold) },
                    modifier = Modifier.fillMaxWidth().height(64.dp)
                )
                if (editorTab == "base") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf("aliments" to "Aliments", "frequents" to "Fréquents").forEach { (key, label) ->
                            FilterChip(
                                selected = baseFilter == key,
                                onClick = { playClick(); baseFilter = key; selectedEntry = null },
                                label = { Text(label, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold) }
                            )
                        }
                        Text("Ma base : ${refMicro.size} • Ciqual : ${ciqualEntries.size}", style = MaterialTheme.typography.labelMedium, fontFamily = bodyFontFamily, color = palette.textSecondary, modifier = Modifier.padding(top = 10.dp))
                    }
                }
                if (editorTab == "nouveau") {
                    Text("Aliment absent de ta base : crée-le ici (recherche Open Food Facts ou code-barres), il apparaîtra dans « Ma base » après la synchro.", style = MaterialTheme.typography.bodySmall, fontFamily = bodyFontFamily, color = palette.textMuted)
                    RefMicroEditorCard(endpointUrl, palette, titleFontFamily, bodyFontFamily) { onSaved() }
                }
                if (editorTab == "favoris") {
                    if (allFavorites.isEmpty()) Text("Aucun repas type pour l'instant : tes repas enregistrés apparaîtront ici automatiquement, ou compose un repas puis « Enregistrer favori » en bas.", style = MaterialTheme.typography.bodySmall, fontFamily = bodyFontFamily, color = palette.textMuted)
                    Text("Repas types — touche pour ajouter au repas, quantités modifiables ensuite", style = MaterialTheme.typography.labelLarge, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                    OutlinedTextField(
                        value = favoriteSearch,
                        onValueChange = { favoriteSearch = it },
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Rechercher", tint = palette.accentGreen) },
                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = bodyFontFamily),
                        label = { Text("Rechercher un repas enregistré", fontFamily = bodyFontFamily) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    val favQuery = slugifyKey(favoriteSearch)
                    val favMatches = allFavorites.sortedByDescending { it.repas.equals(activeMeal, ignoreCase = true) }.filter { tpl ->
                        favQuery.isBlank() || slugifyKey(tpl.name).contains(favQuery) ||
                            tpl.items.any { slugifyKey(it.cle).contains(favQuery) }
                    }
                    if (favMatches.isEmpty()) Text("Aucun repas enregistré ne correspond", style = MaterialTheme.typography.bodySmall, fontFamily = bodyFontFamily, color = palette.textMuted)
                    favMatches.forEach { tpl ->
                        val tplKcal = tpl.items.sumOf { item ->
                            val ref = refMicro[item.cle.trim().lowercase(Locale.FRANCE)] ?: refMicro[slugifyKey(item.cle)]
                            (ref?.kcal100 ?: 0.0) * item.grammes / 100.0
                        }
                        StyledSurfaceCard(
                            modifier = Modifier.fillMaxWidth().clickable {
                                playClick()
                                templateNameInput = tpl.name
                                draftRows = draftRows.filter { it.cle.isNotBlank() } + tpl.items.map { item ->
                                    MealDraftRowUi(item.cle, if (item.grammes % 1.0 == 0.0) item.grammes.toInt().toString() else item.grammes.toString(), activeMeal)
                                }
                                editorMessage = null
                            },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, palette.dividerColor),
                            solidColor = palette.cardBg,
                            gradient = palette.cardGradient
                        ) {
                            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(tpl.name, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = Color(0xFFFFFBF2))
                                    Text("${tpl.items.size} aliment(s) • " + tpl.items.mapNotNull { refMicro[it.cle]?.nom ?: it.cle }.joinToString(", "), style = MaterialTheme.typography.bodySmall, fontFamily = bodyFontFamily, color = Color(0xFFE7D8C1), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Text("${tplKcal.roundToInt()} kcal", fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = Color(0xFFFBBF24))
                                Icon(Icons.Rounded.Add, contentDescription = "Ajouter", tint = Color(0xFFFBBF24))
                            }
                        }
                    }
                }
                if (editorTab == "base") {
                    val qSlug = remember(searchFilter) { slugifyKey(searchFilter) }
                    val refMatches = remember(qSlug, refMicro) {
                        if (qSlug.length < 2) emptyList()
                        else {
                            val mots = qSlug.split(" ").filter { it.isNotBlank() }
                            refMicro.values.filter { entry ->
                                val cible = slugifyKey(entry.cle) + " " + slugifyKey(entry.nom)
                                mots.all { cible.contains(it) }
                            }.sortedBy { it.nom.lowercase(Locale.FRANCE) }
                        }
                    }
                    val detail = selectedEntry
                    if (detail != null) {
                        // Fiche aliment : portion modifiable, macros recalculees,
                        // notation simple, bouton Ajouter.
                        val portionG = portionText.replace(",", ".").toDoubleOrNull() ?: 0.0
                        val ratio = portionG / 100.0
                        fun fmt1(v: Double) = String.format(Locale.FRANCE, "%.1f", v)
                        val notations = buildList {
                            if (detail.protein100 >= 10.0) add("💚 Bonne source de protéines")
                            if (detail.fat100 <= 3.0) add("💚 Faible en matières grasses")
                            val na = detail.micros100["Na_mg"]
                            if (na != null && na <= 120.0) add("💚 Pauvre en sel")
                            if (detail.kcal100 >= 400.0) add("❗ Très riche en calories")
                            if (detail.carbs100 >= 50.0) add("❗ Très riche en glucides")
                            if (na != null && na >= 600.0) add("❗ Riche en sel")
                        }
                        StyledSurfaceCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), border = BorderStroke(1.5.dp, palette.borderColor), solidColor = palette.subCardBg, gradient = palette.subCardGradient) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(detail.nom, style = MaterialTheme.typography.titleLarge, fontFamily = titleFontFamily, fontWeight = FontWeight.Bold, color = palette.textPrimary, modifier = Modifier.weight(1f))
                                    TextButton(onClick = { playClick(); selectedEntry = null }) { Text("← Retour", fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.accentGreen) }
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) { Text("${(detail.kcal100 * ratio).roundToInt()} kcal", fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.textPrimary); Text("Calories", style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, color = palette.textSecondary) }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) { Text("${fmt1(detail.carbs100 * ratio)} g", fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.textPrimary); Text("Glucides", style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, color = palette.textSecondary) }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) { Text("${fmt1(detail.protein100 * ratio)} g", fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.textPrimary); Text("Protéines", style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, color = palette.textSecondary) }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) { Text("${fmt1(detail.fat100 * ratio)} g", fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.textPrimary); Text("Lipides", style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, color = palette.textSecondary) }
                                }
                                if (notations.isNotEmpty()) {
                                    Text("Notation de l'aliment (pour 100 g)", style = MaterialTheme.typography.labelLarge, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        notations.forEach { n -> AssistChip(onClick = {}, label = { Text(n, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold) }) }
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                    OutlinedTextField(
                                        value = portionText,
                                        onValueChange = { portionText = it },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        textStyle = MaterialTheme.typography.titleMedium.copy(fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold),
                                        label = { Text("Portion (g)", fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold) },
                                        modifier = Modifier.width(130.dp)
                                    )
                                    Button(
                                        enabled = portionG > 0.0,
                                        onClick = {
                                            playClick()
                                            val ext = selectedExternal
                                            if (ext != null && refMicro[detail.cle] == null) {
                                                addExternalEntry(detail, portionG, ext.first, ext.second)
                                            } else {
                                                draftRows = draftRows + MealDraftRowUi(detail.cle, if (portionG % 1.0 == 0.0) portionG.toInt().toString() else portionG.toString(), activeMeal)
                                                selectedEntry = null
                                                selectedExternal = null
                                                searchFilter = ""
                                                editorMessage = null
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A), contentColor = Color.White),
                                        modifier = Modifier.weight(1f).height(56.dp)
                                    ) { Text("＋ Ajouter • ${(detail.kcal100 * ratio).roundToInt()} kcal", fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp) }
                                }
                            }
                        }
                    } else if (qSlug.length < 2) {
                        if (baseFilter == "frequents") {
                            if (frequentPortions.isEmpty()) {
                                Text("Aucun fréquent pour l'instant : cherche un aliment ci-dessus, ou passe sur « Aliments ».", style = MaterialTheme.typography.bodySmall, fontFamily = bodyFontFamily, color = palette.textSecondary)
                            } else {
                                Text("Fréquents — + pour ajouter la portion habituelle, touche la ligne pour ajuster", style = MaterialTheme.typography.labelLarge, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                                frequentPortions.forEach { (entry, portionG) ->
                                    FoodEntryRow(entry, portionG, palette, bodyFontFamily,
                                        onOpen = { playClick(); selectedEntry = entry; portionText = if (portionG % 1.0 == 0.0) portionG.toInt().toString() else portionG.toString() },
                                        onQuickAdd = { playClick(); draftRows = draftRows + MealDraftRowUi(entry.cle, if (portionG % 1.0 == 0.0) portionG.toInt().toString() else portionG.toString(), activeMeal); editorMessage = null })
                                }
                            }
                        } else {
                            Text("Tous les aliments de ta base — touche une ligne pour la fiche, + pour 100 g", style = MaterialTheme.typography.labelLarge, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                            refMicro.values.sortedBy { it.nom.lowercase(Locale.FRANCE) }.take(30).forEach { entry ->
                                FoodEntryRow(entry, 100.0, palette, bodyFontFamily,
                                    onOpen = { playClick(); selectedEntry = entry; portionText = "100" },
                                    onQuickAdd = { playClick(); draftRows = draftRows + MealDraftRowUi(entry.cle, "100", activeMeal); editorMessage = null })
                            }
                            if (refMicro.size > 30) Text("… et ${refMicro.size - 30} autres : utilise la recherche.", style = MaterialTheme.typography.bodySmall, fontFamily = bodyFontFamily, color = palette.textSecondary)
                        }
                    } else {
                        val motsQ = qSlug.split(" ").filter { it.isNotBlank() }
                        val ciqualMatches = remember(qSlug, ciqualEntries, refMicro) {
                            ciqualEntries.filter { entry ->
                                refMicro[entry.cle] == null &&
                                    motsQ.all { slugifyKey(entry.nom).contains(it) }
                            }.sortedBy { it.nom.lowercase(Locale.FRANCE) }
                        }
                        if (refMatches.isNotEmpty()) {
                            Text("Ma base — ${refMatches.size} résultat(s)", style = MaterialTheme.typography.labelLarge, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.accentGreen)
                            refMatches.take(15).forEach { entry ->
                                FoodEntryRow(entry, 100.0, palette, bodyFontFamily,
                                    onOpen = { playClick(); selectedEntry = entry; selectedExternal = null; portionText = "100" },
                                    onQuickAdd = { playClick(); draftRows = draftRows + MealDraftRowUi(entry.cle, "100", activeMeal); searchFilter = ""; editorMessage = null },
                                    source = "Ma base")
                            }
                        }
                        if (ciqualMatches.isNotEmpty()) {
                            Text("Ciqual — ${ciqualMatches.size} résultat(s), + les ajoute à ta base et au repas", style = MaterialTheme.typography.labelLarge, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.accentGreen)
                            ciqualMatches.take(15).forEach { entry ->
                                FoodEntryRow(entry, 100.0, palette, bodyFontFamily,
                                    onOpen = { playClick(); selectedEntry = entry; selectedExternal = emptyMap<String, String>() to "Ciqual 2025 (Anses)"; portionText = "100" },
                                    onQuickAdd = { playClick(); addExternalEntry(entry, 100.0, emptyMap(), "Ciqual 2025 (Anses)") },
                                    source = "Ciqual")
                            }
                            if (ciqualMatches.size > 15) Text("… et ${ciqualMatches.size - 15} autres dans Ciqual : précise ta recherche.", style = MaterialTheme.typography.bodySmall, fontFamily = bodyFontFamily, color = palette.textSecondary)
                            Text("Source : Anses, Table de composition nutritionnelle des aliments Ciqual 2025, Licence Ouverte Etalab 2.0", style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, color = palette.textMuted)
                        }
                        if (refMatches.isEmpty() && ciqualMatches.isEmpty()) {
                            Text("Rien dans Ma base ni Ciqual — cherche sur Open Food Facts ci-dessous, ou « Nouvel aliment ».", style = MaterialTheme.typography.bodySmall, fontFamily = bodyFontFamily, color = palette.textMuted)
                        }
                        Button(
                            enabled = !offSearching && searchFilter.trim().length >= 3,
                            onClick = {
                                playClick(); offSearching = true
                                scope.launch {
                                    offNameResults = searchProductsByNameOnOpenFoodFacts(searchFilter)
                                    offSearching = false
                                    if (offNameResults.isEmpty()) editorMessage = "Aucun produit Open Food Facts pour cette recherche."
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accentBlue, contentColor = Color.White),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(if (offSearching) "Recherche Open Food Facts..." else "🔎 Chercher aussi sur Open Food Facts", fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold) }
                        if (offNameResults.isNotEmpty()) {
                            Text("Open Food Facts — + les ajoute à ta base et au repas", style = MaterialTheme.typography.labelLarge, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.accentGreen)
                            offNameResults.forEach { off ->
                                val r = off.result
                                fun macro(k: String) = r.macroValues100g[k]?.replace(',', '.')?.toDoubleOrNull() ?: 0.0
                                val entry = RefMicroCatalogEntry(
                                    cle = r.suggestedKey.ifBlank { slugifyKey(r.productName) },
                                    nom = r.productName,
                                    kcal100 = macro("Kcal_100g"), carbs100 = macro("Glucides_100g"),
                                    protein100 = macro("Proteines_100g"), fat100 = macro("Lipides_100g")
                                )
                                FoodEntryRow(entry, 100.0, palette, bodyFontFamily,
                                    onOpen = { playClick(); selectedEntry = entry; selectedExternal = r.microValues100g to r.notes; portionText = "100" },
                                    onQuickAdd = { playClick(); addExternalEntry(entry, 100.0, r.microValues100g, r.notes) },
                                    source = "Open Food Facts")
                            }
                        }
                    }
                }

                // Liste compacte du repas
                Text("Mon repas — ${draftRows.count { it.cle.isNotBlank() }} aliment(s) • ${draftTotals.kcal.roundToInt()} kcal", style = MaterialTheme.typography.titleSmall, fontFamily = titleFontFamily, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                if (draftRows.none { it.cle.isNotBlank() }) Text(if (editorInitialCount > 0) "Repas vidé : appuie sur « Effacer le repas » ci-dessous pour remettre ce repas à zéro partout (page Repas, calendrier et micros)." else "Repas vide : cherche un aliment ci-dessus pour commencer.", style = MaterialTheme.typography.bodySmall, fontFamily = bodyFontFamily, color = palette.textMuted)
                draftRows.forEachIndexed { idx, row ->
                    val ref = refMicro[row.cle.trim().lowercase(Locale.FRANCE)] ?: refMicro[slugifyKey(row.cle)]
                    val grams = row.grammesText.replace(",", ".").toDoubleOrNull() ?: 0.0
                    val lineKcal = (ref?.kcal100 ?: 0.0) * grams / 100.0
                    StyledSurfaceCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, palette.dividerColor),
                        solidColor = palette.cardBg,
                        gradient = palette.cardGradient
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(ref?.nom ?: row.cle.ifBlank { "Ligne manuelle" }, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (ref == null && row.cle.isNotBlank()) Text("clé : ${row.cle} (absente de Ma base)", style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, color = Color(0xFFF59E0B))
                                }
                                OutlinedTextField(
                                    row.grammesText,
                                    { v -> draftRows = draftRows.toMutableList().also { it[idx] = row.copy(grammesText = v) } },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold),
                                    label = { Text("g", fontFamily = bodyFontFamily) },
                                    modifier = Modifier.width(86.dp)
                                )
                                Text("${lineKcal.roundToInt()} kcal", fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.accentGreen)
                                IconButton(onClick = {
                                    playClick()
                                    if (idx < editorInitialCount) editorExplicitDeletions += 1
                                    draftRows = draftRows.toMutableList().also { it.removeAt(idx) }
                                    noteOpenRows = noteOpenRows.filter { it != idx }.map { if (it > idx) it - 1 else it }.toSet()
                                }) { Icon(Icons.Rounded.Delete, contentDescription = "Supprimer", tint = palette.accentRed) }
                            }
                            if (ref == null) {
                                OutlinedTextField(row.cle, { v -> draftRows = draftRows.toMutableList().also { it[idx] = row.copy(cle = v) } }, singleLine = true, textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = bodyFontFamily), label = { Text("Clé aliment (Ma base)", fontFamily = bodyFontFamily) }, modifier = Modifier.fillMaxWidth())
                            }
                            if (row.notes.isNotBlank() || idx in noteOpenRows) {
                                OutlinedTextField(row.notes, { v -> draftRows = draftRows.toMutableList().also { it[idx] = row.copy(notes = v) } }, singleLine = true, textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = bodyFontFamily), label = { Text("Note", fontFamily = bodyFontFamily) }, modifier = Modifier.fillMaxWidth())
                            } else {
                                TextButton(onClick = { noteOpenRows = noteOpenRows + idx }) {
                                    Text("+ note", style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, color = palette.textSecondary)
                                }
                            }
                        }
                    }
                }
                OutlinedButton(onClick = { playClick(); draftRows = draftRows + MealDraftRowUi("", "50", activeMeal) }, modifier = Modifier.fillMaxWidth()) {
                    Text("+ Ligne manuelle", fontFamily = bodyFontFamily, color = palette.textPrimary)
                }
                if (microSummary.isNotBlank()) Text("Micros du repas : $microSummary", style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, color = palette.textSecondary)

                // Valider : toujours visible en fin de liste, avec le total
                Button(
                    enabled = !isSaving,
                    onClick = {
                        playClick()
                        val validRows = draftRows.filter {
                            it.cle.isNotBlank() && (it.grammesText.replace(",", ".").toDoubleOrNull() ?: 0.0) > 0.0
                        }
                        // Garde-fou : ne jamais valider une liste plus courte que le repas
                        // enregistre sans suppression explicite a la corbeille.
                        if (validRows.size + editorExplicitDeletions < editorInitialCount) {
                            editorMessage = "Attention : ce repas contenait $editorInitialCount aliment(s) et la liste n'en montre que ${validRows.size}. Rien n'a été enregistré. Ferme et rouvre le repas pour retrouver la liste complète, ou supprime les lignes à la corbeille si c'est voulu."
                        } else {
                            editorMessage = null
                            val rowsToLog = validRows.map { it.copy(repas = activeMeal) }
                            val saveIso = selectedIso
                            val itemsArr = JSONArray().apply {
                                rowsToLog.forEach { r ->
                                    val c = r.cle.trim().lowercase(Locale.FRANCE)
                                    val g = r.grammesText.replace(",", ".").toDoubleOrNull() ?: 0.0
                                    put(JSONObject().put("Date", saveIso).put("Repas", activeMeal).put("Cle", c).put("Grammes", g).put("Notes", r.notes.trim()))
                                }
                            }
                            // Date + Repas au niveau supérieur : même avec items vide
                            // (repas entièrement supprimé à la corbeille), le Sheet
                            // sait quel repas effacer au lieu de garder les anciennes lignes.
                            val payload = JSONObject()
                                .put("action", "meal_log_upsert")
                                .put("Date", saveIso)
                                .put("Repas", activeMeal)
                                .put("items", itemsArr)
                            isSaving = true
                            scope.launch {
                                val (ok, msg) = postActionJson(endpointUrl, payload)
                                isSaving = false
                                if (ok) {
                                    // rowsToLog vide écrase aussi localement l'ancien repas :
                                    // l'affichage reste à zéro en attendant la synchro retour.
                                    localSavedByDate = localSavedByDate + (saveIso to ((localSavedByDate[saveIso] ?: emptyMap()) + (activeMeal to rowsToLog)))
                                    statusMessage = when {
                                        rowsToLog.isEmpty() -> "$activeMeal du $saveIso effacé"
                                        saveIso == today.toString() -> "Journal mis à jour ($msg)"
                                        else -> "Repas du $saveIso mis à jour ($msg)"
                                    }
                                    onSaved()
                                    showEditor = false
                                } else {
                                    editorMessage = "Erreur d'enregistrement : $msg. Tes aliments sont toujours affichés, réessaie."
                                }
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A), contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().height(56.dp)
                ) { Text(if (isSaving) "Envoi..." else if (draftRows.none { it.cle.isNotBlank() } && editorInitialCount > 0) "Effacer le repas • 0 kcal" else "Valider le repas • ${draftTotals.kcal.roundToInt()} kcal", fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, fontSize = 17.sp) }

                // Favori : secondaire, sous Valider
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(templateNameInput, { templateNameInput = it }, singleLine = true, textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = bodyFontFamily), label = { Text("Nom favori (ex. Bol Porridge)", fontFamily = bodyFontFamily) }, modifier = Modifier.weight(1f))
                    OutlinedButton(
                        enabled = !isSaving,
                        onClick = {
                            playClick()
                            val name = templateNameInput.trim().ifBlank { activeMeal }
                            val itemsArr = JSONArray().apply {
                                draftRows.forEach { r ->
                                    val c = r.cle.trim().lowercase(Locale.FRANCE)
                                    val g = r.grammesText.replace(",", ".").toDoubleOrNull() ?: 0.0
                                    if (c.isNotEmpty() && g > 0.0) put(JSONObject().put("Repas", activeMeal).put("Cle", c).put("Grammes", g))
                                }
                            }
                            val payload = JSONObject()
                                .put("action", "meal_template_save")
                                .put("templateName", name)
                                .put("meal", activeMeal)
                                .put("replaceExisting", true)
                                .put("items", itemsArr)
                            saveLocalMealFavorite(mealContext, name, activeMeal, draftRows)
                            localFavorites = loadLocalMealFavorites(mealContext)
                            isSaving = true
                            scope.launch {
                                val (ok, msg) = postActionJson(endpointUrl, payload)
                                isSaving = false
                                statusMessage = if (ok) "Favori « $name » enregistré" else "Favori « $name » enregistré sur le téléphone (Sheet : $msg)"
                                showEditor = false
                                if (ok) onSaved()
                            }
                        }
                    ) { Text("Enregistrer favori", fontFamily = bodyFontFamily, color = palette.textPrimary) }
                }
                Spacer(Modifier.height(16.dp))
            }
          }
        }
    }
}

@Composable
private fun CockpitMacroBar(label: String, current: Double, target: Double, color: Color, bodyFontFamily: FontFamily, modifier: Modifier = Modifier) {
    val ratio = if (target <= 0.0) 0f else (current / target).toFloat().coerceIn(0f, 1f)
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, color = Color(0xFFE7D8C1))
        LinearProgressIndicator(progress = { ratio }, color = color, trackColor = Color.White.copy(alpha = 0.2f), modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)))
        Text("${current.roundToInt()} / ${target.roundToInt()} g", style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, color = Color(0xFFFFFBF2))
    }
}

private fun parseHydrationForDate(root: JSONObject?, dateIso: String): Map<String, Int> {
    val arr = root?.optJSONArray("Hydratation_Log") ?: root?.optJSONArray("hydratationLog") ?: return emptyMap()
    val totals = mutableMapOf<String, Int>()
    for (i in 0 until arr.length()) {
        val obj = arr.optJSONObject(i) ?: continue
        val date = obj.optString("Date", obj.optString("date")).trim()
        if (!date.startsWith(dateIso)) continue
        val type = obj.optString("Type", obj.optString("type")).trim().ifBlank { "Eau" }
        val ml = obj.optDoubleFlexible("Ml", "ml").roundToInt()
        if (ml > 0) totals[type] = (totals[type] ?: 0) + ml
    }
    return totals
}

@Composable private fun HydrationPage(endpointUrl: String, todayIso: String, initialTotals: Map<String, Int>, activeBurnedKcal: Int, palette: CockpitPalette, titleFontFamily: FontFamily, bodyFontFamily: FontFamily, playClick: () -> Unit, onSaved: () -> Unit = {}) {
    val scope = rememberCoroutineScope()
    var localAdds by remember(todayIso) { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var feedback by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    val types = listOf(
        Triple("Eau", "💧 Eau", listOf(250, 500, 800, 1000)),
        Triple("Café", "☕ Café", listOf(160, 180)),
        Triple("Infusion", "🍵 Infusion", listOf(250))
    )
    val typeColors = mapOf("Eau" to palette.accentBlue, "Café" to Color(0xFF92400E), "Infusion" to palette.accentGreen)
    fun totalFor(type: String) = (initialTotals[type] ?: 0) + (localAdds[type] ?: 0)
    val totalMl = types.sumOf { totalFor(it.first) }
    val baseMl = 2500
    val activityBonusMl = max(0, activeBurnedKcal).coerceAtMost(1500)
    val goalMl = baseMl + activityBonusMl
    val remainingMl = max(0, goalMl - totalMl)
    val pct = if (goalMl > 0) (totalMl * 100 / goalMl) else 0

    fun addDrink(type: String, ml: Int) {
        if (ml <= 0) return
        playClick()
        localAdds = localAdds + (type to ((localAdds[type] ?: 0) + ml))
        scope.launch {
            val now = java.time.LocalTime.now()
            val payload = JSONObject()
                .put("action", "hydratation_add")
                .put("Date", todayIso)
                .put("Heure", String.format(Locale.ROOT, "%02d:%02d", now.hour, now.minute))
                .put("Type", type)
                .put("Ml", ml)
            val res = postActionJson(endpointUrl, payload)
            feedback = if (res.first) true to "$type +$ml ml enregistré" else false to "Envoi impossible : ${res.second}"
            // Pas de rafraîchissement immédiat : le total local inclut déjà l'ajout,
            // un rechargement compterait la boisson deux fois. Le Sheet est relu au prochain lancement/rafraîchissement.
        }
    }

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StyledSurfaceCard(modifier = Modifier.fillMaxWidth(), border = BorderStroke(1.5.dp, palette.borderColor), solidColor = palette.subCardBg, gradient = palette.subCardGradient) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionBadgePill("HYDRATATION • $todayIso", palette.accentBlue, titleFontFamily)
                Text("$totalMl / $goalMl ml", style = MaterialTheme.typography.headlineMedium, fontFamily = titleFontFamily, fontWeight = FontWeight.ExtraBold, color = palette.textPrimary)
                Text("Base $baseMl ml + activité $activityBonusMl ml ($activeBurnedKcal kcal actives, 1 ml/kcal, max +1500)", style = MaterialTheme.typography.bodySmall, fontFamily = bodyFontFamily, color = palette.textSecondary)
                Box(modifier = Modifier.fillMaxWidth().height(28.dp).clip(RoundedCornerShape(50)).background(palette.deepSubCardBg)) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        var usedFrac = 0f
                        types.forEach { (type, _, _) ->
                            val frac = if (goalMl > 0) (totalFor(type).toFloat() / goalMl).coerceIn(0f, 1f - usedFrac) else 0f
                            if (frac > 0f) { Box(modifier = Modifier.fillMaxHeight().weight(frac).background(typeColors[type] ?: palette.accentBlue)); usedFrac += frac }
                        }
                        if (usedFrac < 1f) Spacer(modifier = Modifier.weight(1f - usedFrac))
                    }
                }
                Text(if (remainingMl > 0) "$pct% • encore $remainingMl ml" else "$pct% • objectif atteint 🎉", fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = if (remainingMl > 0) palette.accentBlue else palette.accentGreen)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    types.forEach { (type, label, _) ->
                        Text("$label : ${totalFor(type)} ml", style = MaterialTheme.typography.bodySmall, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = typeColors[type] ?: palette.textPrimary)
                    }
                }
            }
        }
        types.forEach { (type, label, amounts) ->
            var manualInput by remember(type) { mutableStateOf("") }
            StyledSurfaceCard(modifier = Modifier.fillMaxWidth(), border = BorderStroke(1.5.dp, palette.borderColor), solidColor = palette.subCardBg, gradient = palette.subCardGradient) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(label, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        amounts.forEach { ml ->
                            Button(onClick = { addDrink(type, ml) }, shape = RoundedCornerShape(50), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 2.dp, vertical = 8.dp), colors = ButtonDefaults.buttonColors(containerColor = typeColors[type] ?: palette.accentBlue, contentColor = Color.White), modifier = Modifier.weight(1f)) { Text("+$ml", fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1) }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(value = manualInput, onValueChange = { manualInput = it.filter { ch -> ch.isDigit() } }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = bodyFontFamily), label = { Text("Quantité libre (ml)", fontFamily = bodyFontFamily) }, modifier = Modifier.weight(1f))
                        Button(enabled = (manualInput.toIntOrNull() ?: 0) > 0, onClick = { addDrink(type, manualInput.toIntOrNull() ?: 0); manualInput = "" }, shape = RoundedCornerShape(50), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFBBF24), contentColor = Color(0xFF141414))) { Text("Ajouter", fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
        feedback?.let { (ok, msg) -> Text(msg, style = MaterialTheme.typography.bodySmall, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = if (ok) palette.accentGreen else palette.accentRed) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RefMicroEditorCard(endpointUrl: String, palette: CockpitPalette, titleFontFamily: FontFamily, bodyFontFamily: FontFamily, onSaved: () -> Unit = {}) {
    val context = LocalContext.current; val scope = rememberCoroutineScope()
    var barcodeInput by remember { mutableStateOf("") }; var isLookingUp by remember { mutableStateOf(false) }
    var nameInput by remember { mutableStateOf("") }; var isSearchingName by remember { mutableStateOf(false) }
    var nameResults by remember { mutableStateOf<List<OpenFoodFactsNameResult>>(emptyList()) }
    var cle by remember { mutableStateOf("") }; var nom by remember { mutableStateOf("") }; var notes by remember { mutableStateOf("") }
    val macroFields = remember {
    listOf(
        "Kcal_100g" to "Kcal (/100g)",
        "Glucides_100g" to "Glucides (g)",
        "Proteines_100g" to "Protéines (g)",
        "Lipides_100g" to "Lipides (g)",
        "Sucres_100g" to "Sucres (g)",
        "Fibres_100g" to "Fibres (g)",
        "AG_satures_100g" to "AGS (g)"
    )
}

    val fields = remember {
        listOf("Mg_mg" to "Magnésium (mg)", "K_mg" to "Potassium (mg)", "Ca_mg" to "Calcium (mg)", "Fe_mg" to "Fer (mg)", "Zn_mg" to "Zinc (mg)", "Na_mg" to "Sodium (mg)",
            "VitA_ug" to "Vitamine A (µg)", "VitC_mg" to "Vitamine C (mg)", "VitD_ug" to "Vitamine D (µg)", "VitB12_ug" to "Vitamine B12 (µg)", "VitB9_ug" to "Vitamine B9 (µg)", "VitE_mg" to "Vitamine E (mg)")
    }
    var macroValues by remember { mutableStateOf(macroFields.associate { it.first to "" }) }
    var values by remember { mutableStateOf(fields.associate { it.first to "" }) }
    var isSaving by remember { mutableStateOf(false) }; var feedback by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    fun lookupBarcode(rawCode: String, fromScan: Boolean) {
        val clean = rawCode.filter { it.isDigit() }
        if (clean.length < 8) { feedback = false to "Code-barres invalide"; return }
        scope.launch {
            isLookingUp = true; feedback = null
            val res = fetchProductFromOpenFoodFacts(clean)
            isLookingUp = false
            if (res.found) {
                if (cle.isBlank()) cle = res.suggestedKey; nom = res.productName; notes = res.notes
                val mm = macroValues.toMutableMap(); res.macroValues100g.forEach { (k, v) -> if (v.isNotBlank()) mm[k] = v }; macroValues = mm
                val vm = values.toMutableMap(); res.microValues100g.forEach { (k, v) -> if (v.isNotBlank()) vm[k] = v }; values = vm
                feedback = true to if (fromScan) "Scanné & pré-rempli" else "Pré-rempli"
            } else feedback = false to "Scan : ${res.error}"
        }
    }

    fun applyLookupResult(res: OpenFoodFactsLookupResult, code: String) {
        if (code.isNotBlank()) barcodeInput = code
        cle = res.suggestedKey; nom = res.productName; notes = res.notes
        val mm = macroValues.toMutableMap(); res.macroValues100g.forEach { (k, v) -> if (v.isNotBlank()) mm[k] = v }; macroValues = mm
        val vm = values.toMutableMap(); res.microValues100g.forEach { (k, v) -> if (v.isNotBlank()) vm[k] = v }; values = vm
        nameResults = emptyList()
        feedback = true to "Pré-rempli, vérifie puis enregistre"
    }

    StyledSurfaceCard(modifier = Modifier.fillMaxWidth(), border = BorderStroke(1.5.dp, Color(0xFFFBBF24)), solidColor = palette.subCardBg, gradient = palette.subCardGradient) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionBadgePill("NOUVEL ALIMENT • VALEURS POUR 100 G", palette.accentAmber, titleFontFamily)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = bodyFontFamily),
                    label = { Text("Rechercher par nom", fontFamily = bodyFontFamily) },
                    modifier = Modifier.weight(1f)
                )
                Button(enabled = !isSearchingName && nameInput.trim().length >= 3, onClick = {
                    scope.launch {
                        isSearchingName = true; feedback = null
                        nameResults = searchProductsByNameOnOpenFoodFacts(nameInput)
                        isSearchingName = false
                        if (nameResults.isEmpty()) feedback = false to "Aucun résultat pour ce nom"
                    }
                }, shape = RoundedCornerShape(50), colors = ButtonDefaults.buttonColors(containerColor = palette.accentBlue, contentColor = Color.White)) { Text(if (isSearchingName) "..." else "Chercher", fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold) }
            }
            nameResults.forEach { item ->
                Surface(onClick = { applyLookupResult(item.result, item.code) }, shape = RoundedCornerShape(16.dp), color = palette.deepSubCardBg, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Text(item.result.productName, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                        Text(item.result.notes, style = MaterialTheme.typography.bodySmall, fontFamily = bodyFontFamily, color = palette.textSecondary)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
    value = barcodeInput,
    onValueChange = { barcodeInput = it.filter { ch -> ch.isDigit() } },
    singleLine = true,
    textStyle =  MaterialTheme.typography.bodyMedium.copy(fontFamily = bodyFontFamily),
    label = { Text("EAN / Code", fontFamily = bodyFontFamily) },
    modifier = Modifier.weight(1f)
)

                Button(enabled = !isLookingUp, onClick = {
                    val options = GmsBarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_EAN_13, Barcode.FORMAT_EAN_8, Barcode.FORMAT_UPC_A).build()
                    GmsBarcodeScanning.getClient(context, options).startScan()
                        .addOnSuccessListener { b -> val raw = b.rawValue?.filter { it.isDigit() }.orEmpty(); if (raw.isNotBlank()) { barcodeInput = raw; lookupBarcode(raw, true) } }
                        .addOnFailureListener { e -> feedback = false to (e.message ?: "Scan annulé") }
                }, shape = RoundedCornerShape(50), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF141414), contentColor = Color(0xFFFBBF24))) { Text("Scanner", fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold) }
                Button(enabled = !isLookingUp && barcodeInput.length >= 8, onClick = { lookupBarcode(barcodeInput, false) }, shape = RoundedCornerShape(50), colors = ButtonDefaults.buttonColors(containerColor = palette.accentBlue, contentColor = Color.White)) { Text(if (isLookingUp) "..." else "Chercher", fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold) }
            }
            OutlinedTextField(value = cle, onValueChange = { cle = it }, singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = bodyFontFamily),
            label = { Text("Clé (ex. germe de ble)", fontFamily = bodyFontFamily) }, modifier = Modifier.fillMaxWidth())
            macroFields.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    pair.forEach { (k, l) -> OutlinedTextField(macroValues[k].orEmpty(), { v -> macroValues = macroValues + (k to v) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = bodyFontFamily), label = { Text(l, fontFamily = bodyFontFamily, maxLines = 1, overflow = TextOverflow.Ellipsis) }, modifier = Modifier.weight(1f)) }
                }
            }
            fields.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    pair.forEach { (k, l) -> OutlinedTextField(values[k].orEmpty(), { v -> values = values + (k to v) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = bodyFontFamily), label = { Text(l, fontFamily = bodyFontFamily, maxLines = 1, overflow = TextOverflow.Ellipsis) }, modifier = Modifier.weight(1f)) }
                }
            }
            OutlinedTextField(
            value = nom,
            onValueChange = { nom = it },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = bodyFontFamily),
            label = { Text("Nom affiché", fontFamily = bodyFontFamily) },
            modifier = Modifier.fillMaxWidth())
            Button(enabled = !isSaving && cle.isNotBlank(), onClick = {
                scope.launch {
                    isSaving = true; feedback = null
                    val payloadMap = mutableMapOf<String, Any?>("Cle" to cle.trim().lowercase(Locale.FRANCE), "Nom" to nom.trim(), "Notes" to notes.trim())
                    macroFields.forEach { (k, _) -> payloadMap[k] = macroValues[k]?.trim()?.replace(',', '.')?.toDoubleOrNull() ?: 0.0 }
                    fields.forEach { (k, _) -> payloadMap[k] = values[k]?.trim()?.replace(',', '.')?.toDoubleOrNull() ?: 0.0 }
                    val res = upsertRefMicroToAppsScript(endpointUrl, payloadMap)
                    feedback = res; isSaving = false
                    if (res.first) { barcodeInput = ""; cle = ""; nom = ""; notes = ""; macroValues = macroValues.mapValues { "" }; values = values.mapValues { "" }; onSaved() }
                }
            }, shape = RoundedCornerShape(50), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFBBF24), contentColor = Color(0xFF141414)), modifier = Modifier.fillMaxWidth()) {
                Text(if (isSaving) "Envoi..." else "Enregistrer dans ma base", fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold)
            }
            feedback?.let { (ok, msg) -> Text(msg, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = if (ok) palette.accentGreen else palette.accentRed) }
        }
    }
}

@Composable private fun AnnualVolumeStatsPage(year: Int, runMonthlyKm: List<MonthlyDistancePoint>, bikeMonthlyKm: List<MonthlyDistancePoint>, hikeMonthlyKm: List<MonthlyDistancePoint>, palette: CockpitPalette, titleFontFamily: FontFamily, bodyFontFamily: FontFamily, onBack: () -> Unit, activitiesCount: Int = 0, onPreviousYear: () -> Unit = {}, onNextYear: () -> Unit = {}, canGoNextYear: Boolean = false, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column { Text("Kilomètres annuels $year", style = MaterialTheme.typography.titleLarge, fontFamily = titleFontFamily, color = if (palette.isDark) Color(0xFFFFFBF2) else palette.textPrimary); Text("Activités chargées : $activitiesCount", style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, color = Color(0xFFFBBF24)) }
            TextButton(onClick = onBack) { Text("Retour", color = Color(0xFFFBBF24), fontWeight = FontWeight.Bold) }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onPreviousYear) { Text("◀ ${year - 1}", color = Color(0xFFFBBF24), fontWeight = FontWeight.Bold, fontFamily = bodyFontFamily) }
            Text("$year", fontFamily = bodyFontFamily, fontWeight = FontWeight.ExtraBold, color = palette.textPrimary)
            TextButton(onClick = onNextYear, enabled = canGoNextYear) { Text("${year + 1} ▶", color = if (canGoNextYear) Color(0xFFFBBF24) else palette.textMuted, fontWeight = FontWeight.Bold, fontFamily = bodyFontFamily) }
        }
        MonthlyBarChartCard("Run (km)", Color(0xFF2563EB), runMonthlyKm, palette, bodyFontFamily)
        MonthlyBarChartCard("Vélo (km)", Color(0xFF059669), bikeMonthlyKm, palette, bodyFontFamily)
        MonthlyBarChartCard("Randonnée (km)", Color(0xFFD97706), hikeMonthlyKm, palette, bodyFontFamily)
    }
}
@Composable private fun MonthlyBarChartCard(title: String, accentColor: Color, data: List<MonthlyDistancePoint>, palette: CockpitPalette, bodyFontFamily: FontFamily) {
    val labels = listOf("J", "F", "M", "A", "M", "J", "J", "A", "S", "O", "N", "D")
    val values = remember(data) { (1..12).map { m -> data.firstOrNull { it.monthIndex == m }?.km?.coerceAtLeast(0f) ?: 0f } }
    val total = remember(values) { values.sum() }; val maxVal = remember(values) { (values.maxOrNull() ?: 1f).coerceAtLeast(1f) }
    StyledSurfaceCard(modifier = Modifier.fillMaxWidth(), border = BorderStroke(1.5.dp, palette.borderColor), solidColor = palette.subCardBg, gradient = palette.subCardGradient) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text(title, style = MaterialTheme.typography.titleMedium, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.textPrimary); Text(String.format(Locale.FRANCE, "%.1f km", total), style = MaterialTheme.typography.titleSmall, fontFamily = bodyFontFamily, fontWeight = FontWeight.ExtraBold, color = accentColor) }
            Canvas(modifier = Modifier.fillMaxWidth().height(150.dp)) {
                val slotW = size.width / 12f; val barW = slotW * 0.58f; val bottomPad = 14.dp.toPx(); val chartH = (size.height - bottomPad).coerceAtLeast(1f)
                drawLine(Color.Gray.copy(alpha = 0.35f), Offset(0f, chartH), Offset(size.width, chartH), 1.dp.toPx())
                values.forEachIndexed { i, km -> val h = chartH * (km / maxVal).coerceIn(0f, 1f); drawRoundRect(accentColor, Offset(i * slotW + (slotW - barW) / 2f, chartH - h), Size(barW, h.coerceAtLeast(if (km > 0f) 4.dp.toPx() else 0f)), CornerRadius(6.dp.toPx(), 6.dp.toPx())) }
            }
            Row(modifier = Modifier.fillMaxWidth()) { labels.forEach { l -> Text(l, modifier = Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, color = palette.textMuted) } }
        }
    }
}

@Composable private fun FastingCalendarPage(yearMonth: YearMonth, records: List<FastingDayRecord>, palette: CockpitPalette, titleFontFamily: FontFamily, bodyFontFamily: FontFamily, onPreviousMonth: () -> Unit, onNextMonth: () -> Unit, onSelectDay: (Int) -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val firstDayOfWeek = remember(yearMonth) { (yearMonth.atDay(1).dayOfWeek.value - 1) % 7 }; val daysInMonth = remember(yearMonth) { yearMonth.lengthOfMonth() }; val byDay = remember(records) { records.associateBy { it.dayOfMonth } }
    val greenCount = records.count { classifyFastingCalendarHours(it.hours) == FastingCalendarStatus.GREEN_18PLUS }; val orangeCount = records.count { classifyFastingCalendarHours(it.hours) == FastingCalendarStatus.ORANGE_12_TO_16 }; val redCount = records.count { classifyFastingCalendarHours(it.hours) == FastingCalendarStatus.RED_UNDER_12 }
    StyledSurfaceCard(modifier = modifier.fillMaxWidth(), border = BorderStroke(1.5.dp, palette.borderColor), solidColor = palette.subCardBg, gradient = palette.subCardGradient) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                val monthLabel = yearMonth.month.getDisplayName(TextStyle.FULL, Locale.FRANCE).replaceFirstChar { it.uppercase() }
                Text("Jeûnes • $monthLabel ${yearMonth.year}", style = MaterialTheme.typography.titleMedium, fontFamily = titleFontFamily, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                TextButton(onClick = onBack) { Text("Retour", color = palette.accentRed, fontWeight = FontWeight.Bold) }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onPreviousMonth) { Text("◀", color = palette.textPrimary) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { LegendBadge(Color(0xFF16A34A), "≥18h ($greenCount)", bodyFontFamily, palette); LegendBadge(Color(0xFFF59E0B), "12–18h ($orangeCount)", bodyFontFamily, palette); LegendBadge(Color(0xFFDC2626), "<12h ($redCount)", bodyFontFamily, palette) }
                IconButton(onClick = onNextMonth) { Text("▶", color = palette.textPrimary) }
            }
            Row(modifier = Modifier.fillMaxWidth()) { listOf("Lun", "Mar", "Mer", "Jeu", "Ven", "Sam", "Dim").forEach { d -> Text(d, modifier = Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, color = palette.textMuted) } }
            val rows = (firstDayOfWeek + daysInMonth + 6) / 7
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (row in 0 until rows) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (col in 0 until 7) {
                            val dayNum = row * 7 + col - firstDayOfWeek + 1
                            if (dayNum !in 1..daysInMonth) Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                            else {
                                val hours = byDay[dayNum]?.hours; val totalMinutes = hours?.let { (it * 60.0).roundToInt().coerceAtLeast(0) }; val hasData = totalMinutes != null
                                val bg = when { totalMinutes == null -> Color(0xFFEAE2D3); totalMinutes >= 18 * 60 -> Color(0xFF16A34A); totalMinutes >= 12 * 60 -> Color(0xFFF59E0B); else -> Color(0xFFDC2626) }
                                val durationLabel = totalMinutes?.let { min -> val h = min / 60; val m = min % 60; if (m == 0) "${h}h" else "${h}h%02d".format(Locale.FRANCE, m) }
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(10.dp)).background(bg).clickable { onSelectDay(dayNum) }) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) { Text(dayNum.toString(), color = if (hasData) Color.White else palette.textPrimary, fontFamily = bodyFontFamily, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold); if (durationLabel != null) Text(durationLabel, color = Color.White, fontFamily = bodyFontFamily, style = MaterialTheme.typography.labelSmall) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
@Composable private fun LegendBadge(color: Color, label: String, bodyFontFamily: FontFamily, palette: CockpitPalette) { Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) { Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(color)); Text(label, style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, color = palette.textPrimary) } }

private fun DrawScope.drawFastingDialFaceCanvas(center: Offset, dialRadius: Float, zeroHourAngleDeg: Float, totalSweepDeg: Float, maxScaleHours: Double, plannedEndTimeText: String, plannedEndDateText: String, targetHoursLabel: String) {
    val inkColor = Color(0xFF1E140E); val creamLight = Color(0xFFFAF2E1); val creamWarm = Color(0xFFF0E2C4); val goldBorder = Color(0xFFD99B16)
    drawCircle(Color.Black.copy(alpha = 0.14f), dialRadius, center + Offset(0f, 3.dp.toPx())); drawCircle(Brush.radialGradient(listOf(creamLight, creamWarm), center, dialRadius), dialRadius, center); drawCircle(goldBorder, dialRadius * 0.95f, center, style = Stroke(3.dp.toPx())); drawCircle(inkColor, dialRadius, center, style = Stroke(2.dp.toPx()))
    val bandOuterR = dialRadius * 0.72f; val bandInnerR = dialRadius * 0.42f; val bandMidR = (bandOuterR + bandInnerR) * 0.5f; val bandStrokeW = bandOuterR - bandInnerR
    val bandTopLeft = Offset(center.x - bandMidR, center.y - bandMidR); val bandSize = Size(bandMidR * 2f, bandMidR * 2f)
    listOf(Triple(0.0, 12.0, Color(0xFF3B82F6)), Triple(12.0, 16.0, Color(0xFF10B981)), Triple(16.0, 18.0, Color(0xFFF59E0B)), Triple(18.0, 24.0, Color(0xFF8B5CF6)), Triple(24.0, maxScaleHours, Color(0xFFDC2626))).forEach { (s, e, col) ->
        val sf = (s / maxScaleHours).toFloat().coerceIn(0f, 1f); val ef = (e / maxScaleHours).toFloat().coerceIn(0f, 1f)
        drawArc(col.copy(alpha = 0.85f), (zeroHourAngleDeg - 90f) + sf * totalSweepDeg, ((ef - sf) * totalSweepDeg).coerceAtLeast(0f), false, bandTopLeft, bandSize, style = Stroke(bandStrokeW, cap = StrokeCap.Butt))
    }
    val tickStep = if (maxScaleHours > 48.0) 12 else if (maxScaleHours > 24.0) 6 else 3; val maxHourInt = maxScaleHours.toInt().coerceAtLeast(1)
    for (h in 0..maxHourInt) {
        val fraction = (h.toDouble() / maxScaleHours).toFloat().coerceIn(0f, 1f); val rad = Math.toRadians(((zeroHourAngleDeg - 90f) + fraction * totalSweepDeg).toDouble()); val cosA = cos(rad).toFloat(); val sinA = sin(rad).toFloat(); val isMajor = h % tickStep == 0 || h == maxHourInt
        drawLine(inkColor.copy(alpha = if (isMajor) 0.85f else 0.4f), Offset(center.x + cosA * (if (isMajor) dialRadius * 0.78f else dialRadius * 0.83f), center.y + sinA * (if (isMajor) dialRadius * 0.78f else dialRadius * 0.83f)), Offset(center.x + cosA * dialRadius * 0.89f, center.y + sinA * dialRadius * 0.89f), if (isMajor) 2.2.dp.toPx() else 1.1.dp.toPx(), StrokeCap.Round)
    }
    drawIntoCanvas { c ->
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = inkColor.toArgb(); textSize = (dialRadius * 0.085f).coerceIn(13f, 22f); typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD); textAlign = Paint.Align.CENTER }
        for (h in 0..maxHourInt step tickStep) { val frac = (h.toDouble() / maxScaleHours).toFloat().coerceIn(0f, 1f); val rad = Math.toRadians(((zeroHourAngleDeg - 90f) + frac * totalSweepDeg).toDouble()); c.nativeCanvas.drawText("${h}h", center.x + cos(rad).toFloat() * dialRadius * 1.14f, center.y + sin(rad).toFloat() * dialRadius * 1.14f + labelPaint.textSize * 0.35f, labelPaint) }
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = inkColor.toArgb(); textSize = (dialRadius * 0.105f).coerceIn(17f, 30f); typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD); textAlign = Paint.Align.CENTER }
        c.nativeCanvas.drawText("FIN ($targetHoursLabel) • $plannedEndTimeText", center.x, center.y + dialRadius * 0.58f, p)
        if (plannedEndDateText.isNotBlank()) c.nativeCanvas.drawText(plannedEndDateText, center.x, center.y + dialRadius * 0.72f, p)
    }
}
private fun DrawScope.drawCompassFastingNeedle(center: Offset, radius: Float, angleDegrees: Float) { rotate(angleDegrees, center) { drawLine(Color(0xFFB91C1C), center, Offset(center.x, center.y - radius * 0.75f), 6.dp.toPx(), StrokeCap.Round) }; drawCircle(Color(0xFFFBBF24), 10.dp.toPx(), center) }
@Composable private fun FastingTachometerGauge(elapsedHours: Double, targetHours: Int, startEpochMs: Long?, elapsedMs: Long, currentStage: FastingStageInfo, palette: CockpitPalette, bodyFontFamily: FontFamily) {
    val maxScaleHours = if (targetHours > 24 || elapsedHours > 24.0) max(24.0, targetHours.toDouble()) else 24.0; val angle = 225f + ((elapsedHours.coerceIn(0.0, maxScaleHours) / maxScaleHours).toFloat() * 270f)
    val endMs = remember(startEpochMs, targetHours) { computePlannedEndEpochMs(startEpochMs, targetHours) }; val remainingMs = max(0L, targetHours * 3_600_000L - elapsedMs); val pct = ((elapsedHours / targetHours.coerceAtLeast(1)) * 100.0).roundToInt().coerceIn(0, 999)
    StyledSurfaceCard(modifier = Modifier.fillMaxWidth(), border = BorderStroke(1.5.dp, palette.borderColor), solidColor = palette.subCardBg, gradient = palette.subCardGradient) {
        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(modifier = Modifier.fillMaxWidth().height(230.dp)) { Canvas(modifier = Modifier.fillMaxSize()) { val r = min(size.width, size.height) * 0.45f; drawFastingDialFaceCanvas(center, r, 225f, 270f, maxScaleHours, endMs?.let(::formatEpochHourMinute) ?: "--:--", endMs?.let(::formatEpochShortDayDate).orEmpty(), "${targetHours}h"); drawCompassFastingNeedle(center, r, angle) } }
            Text("${formatDurationHoursMinutes(elapsedMs)} / ${targetHours}h ($pct%) • Reste ${formatDurationHoursMinutes(remainingMs)}", style = MaterialTheme.typography.bodyMedium, fontFamily = bodyFontFamily, fontWeight = FontWeight.ExtraBold, color = palette.textPrimary)
            Text("Début : ${startEpochMs?.let(::formatEpochDateTimeFr) ?: "—"}  •  Fin : ${endMs?.let(::formatEpochDateTimeFr) ?: "—"}", style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, color = palette.textSecondary)
            if (elapsedMs > 0L) Text("${currentStage.title} — ${currentStage.subtitle}", style = MaterialTheme.typography.bodySmall, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = currentStage.accentColor)
        }
    }
}
@OptIn(ExperimentalLayoutApi::class)
@Composable private fun IntermittentFastingPage(palette: CockpitPalette, titleFontFamily: FontFamily, bodyFontFamily: FontFamily, playClick: () -> Unit, onOpenCalendar: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current; var fastingState by remember(context) { mutableStateOf(loadFastingState(context)) }; var nowEpochMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(context, fastingState.isRunning, fastingState.startEpochMs, fastingState.lastEndEpochMs) { syncFastingStateToWidgetStorage(context, fastingState) }
    LaunchedEffect(fastingState.isRunning) { while (true) { nowEpochMs = System.currentTimeMillis(); delay(if (fastingState.isRunning) 1_000L else 15_000L) } }
    val startMs = fastingState.startEpochMs; val endMs = fastingState.lastEndEpochMs
    // Cadran à zéro dès que le jeûne est terminé : seul un jeûne
    // en cours fait avancer l'aiguille.
    val elapsedMs = if (fastingState.isRunning && startMs != null) max(0L, nowEpochMs - startMs) else 0L
    val elapsedH = elapsedMs / 3_600_000.0; val stage = FASTING_STAGES.lastOrNull { elapsedH >= it.startHours } ?: FASTING_STAGES.first()
    val weekCells = remember(fastingState, nowEpochMs) { computeAlignedWeekDayCells(context, fastingState, nowEpochMs) }; val weekTotalMs = weekCells.sumOf { it.durationMs }; val avgMs = weekCells.filter { it.durationMs > 0L }.let { if (it.isEmpty()) 0L else weekTotalMs / it.size }
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StyledSurfaceCard(modifier = Modifier.fillMaxWidth(), border = BorderStroke(1.5.dp, palette.borderColor), solidColor = palette.cardBg, gradient = palette.cardGradient) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    SectionBadgePill("SUIVI JEÛNE INTERMITTENT", palette.accentGreen, titleFontFamily, Icons.Rounded.Favorite)
                    Box(modifier = Modifier.clip(RoundedCornerShape(50)).background(Color(0xFFFBBF24)).clickable { playClick(); onOpenCalendar() }.padding(horizontal = 10.dp, vertical = 4.dp)) { Text("Calendrier", style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, fontWeight = FontWeight.ExtraBold, color = Color(0xFF141414)) }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(14, 16, 18, 20, 24, 48, 72).forEach { h -> Box(modifier = Modifier.clip(RoundedCornerShape(50)).background(if (fastingState.targetHours == h) Color(0xFFFBBF24) else palette.subCardBg).clickable { playClick(); fastingState = fastingState.copy(targetHours = h).also { saveFastingState(context, it) } }.padding(horizontal = 12.dp, vertical = 6.dp)) { Text("${h}h", style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, fontWeight = FontWeight.ExtraBold, color = palette.textPrimary) } }
                }
                FastingTachometerGauge(elapsedH, fastingState.targetHours, if (fastingState.isRunning) fastingState.startEpochMs else null, elapsedMs, stage, palette, bodyFontFamily)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(enabled = !fastingState.isRunning, onClick = { playClick(); val now = System.currentTimeMillis(); fastingState = fastingState.copy(isRunning = true, startEpochMs = now).also { saveFastingState(context, it) }; runCatching { FastingForegroundService.startFasting(context, now) }.onFailure { Log.w("CockpitFasting", "démarrage service jeûne échoué", it) } }, shape = RoundedCornerShape(50), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFBBF24), contentColor = Color(0xFF141414)), modifier = Modifier.weight(1f)) { Text("Démarrer", fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold) }
                    Button(enabled = fastingState.isRunning, onClick = { playClick(); val now = System.currentTimeMillis(); val s = fastingState.startEpochMs ?: now; val e = max(now, s); fastingState = fastingState.copy(isRunning = false, startEpochMs = s, lastEndEpochMs = e, history = (listOf(FastingSessionRecord(s, e)) + fastingState.history.filter { it.startEpochMs != s }).take(15)).also { saveFastingState(context, it) }; runCatching { FastingStorage(context).recordCompletedSession(s, e) }.onFailure { Log.w("CockpitFasting", "enregistrement fin de jeûne échoué", it) }; runCatching { FastingForegroundService.stopFasting(context) }.onFailure { Log.w("CockpitFasting", "arrêt service jeûne échoué", it) } }, shape = RoundedCornerShape(50), colors = ButtonDefaults.buttonColors(containerColor = palette.accentRed, contentColor = Color.White), modifier = Modifier.weight(1f)) { Text("Terminé", fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold) }
                }
                var showEditTimes by remember { mutableStateOf(false) }
                OutlinedButton(onClick = { playClick(); showEditTimes = true }, shape = RoundedCornerShape(50), modifier = Modifier.fillMaxWidth()) { Text("✏️ Corriger les heures de début / fin", fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.textPrimary) }
                if (showEditTimes) {
                    val fmt = java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
                    val zone = java.time.ZoneId.systemDefault()
                    fun fmtMs(ms: Long?): String = ms?.let { java.time.Instant.ofEpochMilli(it).atZone(zone).format(fmt) } ?: ""
                    var startText by remember { mutableStateOf(fmtMs(fastingState.startEpochMs)) }
                    var endText by remember { mutableStateOf(fmtMs(if (fastingState.isRunning) null else fastingState.lastEndEpochMs)) }
                    var editError by remember { mutableStateOf<String?>(null) }
                    AlertDialog(onDismissRequest = { showEditTimes = false },
                        title = { Text("Corriger le jeûne", fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold) },
                        text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Format : JJ/MM/AAAA HH:MM", style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, color = palette.textMuted)
                            OutlinedTextField(value = startText, onValueChange = { startText = it }, singleLine = true, label = { Text("Début", fontFamily = bodyFontFamily) }, textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = bodyFontFamily))
                            if (!fastingState.isRunning) OutlinedTextField(value = endText, onValueChange = { endText = it }, singleLine = true, label = { Text("Fin", fontFamily = bodyFontFamily) }, textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = bodyFontFamily))
                            editError?.let { Text(it, color = palette.accentRed, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold) }
                        } },
                        confirmButton = { TextButton(onClick = {
                            fun parseMs(t: String): Long? = runCatching { java.time.LocalDateTime.parse(t.trim(), fmt).atZone(zone).toInstant().toEpochMilli() }.getOrNull()
                            val newStart = parseMs(startText)
                            val newEnd = if (fastingState.isRunning) fastingState.lastEndEpochMs else parseMs(endText)
                            when {
                                newStart == null -> editError = "Début illisible (JJ/MM/AAAA HH:MM)"
                                !fastingState.isRunning && newEnd == null -> editError = "Fin illisible (JJ/MM/AAAA HH:MM)"
                                newEnd != null && newEnd <= newStart -> editError = "La fin doit être après le début"
                                else -> {
                                    val newHistory = if (!fastingState.isRunning && newEnd != null && fastingState.history.isNotEmpty())
                                        listOf(FastingSessionRecord(newStart, newEnd)) + fastingState.history.drop(1)
                                    else fastingState.history
                                    fastingState = fastingState.copy(startEpochMs = newStart, lastEndEpochMs = newEnd, history = newHistory).also { saveFastingState(context, it) }
                                    if (fastingState.isRunning) runCatching { FastingForegroundService.startFasting(context, newStart) }
                                    showEditTimes = false
                                }
                            }
                        }) { Text("Enregistrer", fontWeight = FontWeight.Bold) } },
                        dismissButton = { TextButton(onClick = { showEditTimes = false }) { Text("Annuler") } })
                }
                WeekFastingTable(weekCells, avgMs, palette, bodyFontFamily)
            }
        }
    }
}
@Composable private fun WeekFastingTable(cells: List<WeekDayFastingCell>, avgMs: Long, palette: CockpitPalette, bodyFontFamily: FontFamily) {
    Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(palette.deepSubCardBg).padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) { cells.forEach { Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).background(Color(0xFFFBBF24), RoundedCornerShape(6.dp)).padding(vertical = 4.dp)) { Text(it.shortLetter, fontFamily = bodyFontFamily, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF141414)) } }; Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).background(palette.accentRed, RoundedCornerShape(6.dp)).padding(vertical = 4.dp)) { Text("MOY", fontFamily = bodyFontFamily, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = Color.White) } }
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) { cells.forEach { Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).padding(vertical = 4.dp)) { Text(if (it.durationMs > 0L) formatDurationHoursMinutes(it.durationMs) else "-", fontFamily = bodyFontFamily, fontSize = 9.sp, color = palette.textPrimary) } }; Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).padding(vertical = 4.dp)) { Text(if (avgMs > 0L) formatDurationHoursMinutes(avgMs) else "-", fontFamily = bodyFontFamily, fontSize = 9.sp, color = palette.accentGreen) } }
    }
}

private fun isTodayDateLabel(rawDate: String, today: LocalDate): Boolean {
    if (rawDate.isBlank()) return false
    val parsed = parseFlexibleDateWithFrenchMonths(rawDate, today.year)
    if (parsed == today) return true
    val mmDd = String.format(Locale.FRANCE, "%02d/%02d", today.dayOfMonth, today.monthValue)
    if (rawDate.contains(mmDd)) return true
    val clean = Normalizer.normalize(rawDate.lowercase(Locale.FRANCE), Normalizer.Form.NFD)
        .replace("\\p{Mn}+".toRegex(), "")
    val monthShort = today.month.getDisplayName(TextStyle.SHORT, Locale.FRANCE)
        .lowercase(Locale.FRANCE).removeSuffix(".")
    val monthFull = today.month.getDisplayName(TextStyle.FULL, Locale.FRANCE)
        .lowercase(Locale.FRANCE)
    return Regex("\\b${today.dayOfMonth}\\b").containsMatchIn(clean) &&
        (clean.contains(monthShort) || clean.contains(monthFull)) &&
        (!Regex("\\b20\\d{2}\\b").containsMatchIn(clean) || clean.contains(today.year.toString()))
}

private fun formatFrenchDayMonthYear(date: LocalDate = LocalDate.now()): String = date.format(DateTimeFormatter.ofPattern("EEEE dd MMM yyyy", Locale.FRANCE))
private fun formatSleepHoursMinutes(rawSleep: String): String { val trimmed = rawSleep.trim(); if (trimmed.isBlank()) return ""; val dec = trimmed.replace(",", ".").toDoubleOrNull(); return if (dec != null && dec > 0.0) String.format(Locale.FRANCE, "%dh%02d", (dec * 60.0).roundToInt() / 60, (dec * 60.0).roundToInt() % 60) else "${trimmed}h" }
private fun computeCalorieTargetAndDiff(health: HealthSnapshot, activities: List<ActivityItem>): Pair<String, String> { val today = LocalDate.now(); val activeKcalToday = activities.filter { isTodayDateLabel(it.date, today) }.sumOf { parseNumberFrench(it.caloriesKcal) ?: 0.0 }.roundToInt(); val targetWithActivities = YAZIO_BASE_CALORIES_KCAL + activeKcalToday; val intakeKcal = parseNumberFrench(health.nutritionCaloriesKcal)?.roundToInt() ?: 0; val delta = intakeKcal - targetWithActivities; val signText = when { delta > 0 -> "+$delta kcal"; delta < 0 -> "$delta kcal"; else -> "0 kcal" }; val dateLabel = health.nutritionDate.ifBlank { String.format(Locale.FRANCE, "%02d/%02d", today.dayOfMonth, today.monthValue) }; return "$signText (cible $targetWithActivities)" to dateLabel }
private fun formatMealsBreakdownEntries(rawMealsSummary: String): List<HealthMetricEntry> { val labelsOrder = listOf("Petit-déjeuner", "Déjeuner", "Encas", "Dîner"); val valuesByLabel = mutableMapOf<String, String>(); if (rawMealsSummary.isNotBlank()) for (token in rawMealsSummary.split("•", "|", ";", "\n")) { val clean = token.trim(); if (clean.isBlank()) continue; val lower = Normalizer.normalize(clean.lowercase(Locale.FRANCE), Normalizer.Form.NFD).replace("\\p{Mn}+".toRegex(), ""); val num = Regex("(-?\\d+(?:[.,]\\d+)?)").find(clean)?.value?.replace(",", ".")?.toDoubleOrNull()?.roundToInt()?.toString() ?: "0"; when { lower.contains("p.dej") || lower.contains("pdej") || lower.contains("petit") -> valuesByLabel["Petit-déjeuner"] = num; lower.contains("encas") || lower.contains("coll") || lower.contains("gouter") || lower.contains("goûter") -> valuesByLabel["Encas"] = num; lower.contains("din") || lower.contains("diner") || lower.contains("dîner") || lower.contains("soir") -> valuesByLabel["Dîner"] = num; lower.contains("dej") -> valuesByLabel["Déjeuner"] = num } }; return labelsOrder.map { HealthMetricEntry(it, valuesByLabel[it].orEmpty().ifBlank { "0" }, isMealRow = true) } }
private fun wmoCodeToEmoji(code: Int): String = when (code) { 0 -> "☀️"; 1, 2 -> "🌤️"; 3 -> "☁️"; 45, 48 -> "🌫️"; in 51..57 -> "🌦️"; in 61..67, in 80..82 -> "🌧️"; in 71..77, 85, 86 -> "❄️"; in 95..99 -> "⛈️"; else -> "🌤️" }
private fun getCurrentLocationOrFallback(context: Context): Pair<Double, Double> { val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED; val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED; if (!hasFine && !hasCoarse) return 48.8178 to 2.4356; val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return 48.8178 to 2.4356; var best: Location? = null; for (p in listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)) { val l = runCatching { lm.getLastKnownLocation(p) }.getOrNull() ?: continue; if (best == null || l.time > best.time) best = l }; return if (best != null) best.latitude to best.longitude else 48.8178 to 2.4356 }
private fun weeklyWeatherCacheFile(context: Context): File = File(context.filesDir, "weekly_weather_cache.json")
private fun saveWeeklyWeatherToCache(context: Context, days: List<WeeklyDayWeather>) = runCatching { weeklyWeatherCacheFile(context).writeText(JSONArray().apply { days.forEach { put(JSONObject().put("dayShort", it.dayShort).put("dateShort", it.dateShort).put("icon", it.icon).put("minTemp", it.minTemp).put("maxTemp", it.maxTemp).put("rainPct", it.rainPct)) } }.toString()) }
private fun loadWeeklyWeatherFromCache(context: Context): List<WeeklyDayWeather> = runCatching { val f = weeklyWeatherCacheFile(context); if (!f.exists()) return@runCatching emptyList(); val arr = JSONArray(f.readText()); buildList { for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { add(WeeklyDayWeather(it.optString("dayShort"), it.optString("dateShort"), it.optString("icon", "🌤️"), it.optString("minTemp"), it.optString("maxTemp"), it.optString("rainPct"))) } } }.getOrDefault(emptyList())
private suspend fun fetchWeeklyWeatherForDevice(context: Context): List<WeeklyDayWeather> = withContext(Dispatchers.IO) { runCatching { val (lat, lon) = getCurrentLocationOrFallback(context); val conn = (URL("https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max&timezone=Europe%2FParis&forecast_days=7").openConnection() as HttpURLConnection).apply { requestMethod = "GET"; connectTimeout = 8000; readTimeout = 10000 }; val text = conn.inputStream.bufferedReader().use { it.readText() }; conn.disconnect(); val daily = JSONObject(text).optJSONObject("daily") ?: return@runCatching emptyList(); val times = daily.optJSONArray("time") ?: return@runCatching emptyList(); val codes = daily.optJSONArray("weather_code"); val maxTemps = daily.optJSONArray("temperature_2m_max"); val minTemps = daily.optJSONArray("temperature_2m_min"); val rains = daily.optJSONArray("precipitation_probability_max"); (0 until times.length()).map { i -> val dateStr = times.optString(i, ""); val parsed = runCatching { LocalDate.parse(dateStr.take(10), DateTimeFormatter.ISO_LOCAL_DATE) }.getOrNull(); WeeklyDayWeather(parsed?.format(DateTimeFormatter.ofPattern("EEE", Locale.FRANCE))?.replace(".", "")?.replaceFirstChar { it.uppercase(Locale.FRANCE) } ?: dateStr.takeLast(5), parsed?.let { String.format(Locale.FRANCE, "%02d/%02d", it.dayOfMonth, it.monthValue) } ?: "", wmoCodeToEmoji(codes?.optInt(i, -1) ?: -1), minTemps?.optDouble(i, Double.NaN)?.takeIf { !it.isNaN() }?.let { "${it.roundToInt()}°" } ?: "", maxTemps?.optDouble(i, Double.NaN)?.takeIf { !it.isNaN() }?.let { "${it.roundToInt()}°" } ?: "", rains?.optDouble(i, Double.NaN)?.takeIf { !it.isNaN() }?.let { "${it.roundToInt()}%" } ?: "") } }.getOrDefault(emptyList()) }
private fun tracesCacheFile(context: Context): File = File(context.filesDir, "garmin_traces_cache.json")
private fun saveTracesToCache(context: Context, traces: Map<String, DisciplineTraceData>) = runCatching { val obj = JSONObject(); for ((k, d) in traces) obj.put(k, JSONObject().put("activityId", d.activityId).put("name", d.name).put("startTimeLocal", d.startTimeLocal).put("distanceKm", d.distanceKm).put("elevationGainM", d.elevationGainM).put("points", JSONArray().apply { d.points.forEach { put(JSONObject().put("lat", it.lat).put("lon", it.lon)) } })); tracesCacheFile(context).writeText(JSONObject().put("traces", obj).toString()) }
private fun parseTracesFromJsonString(body: String): Map<String, DisciplineTraceData> = runCatching { val obj = JSONObject(body).optJSONObject("traces") ?: return@runCatching emptyMap(); buildMap { for (k in listOf("course", "velo", "randonnee")) { val item = obj.optJSONObject(k) ?: continue; val arr = item.optJSONArray("points") ?: continue; val pts = buildList { for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { p -> val lat = p.optDouble("lat", Double.NaN); val lon = p.optDouble("lon", Double.NaN); if (!lat.isNaN() && !lon.isNaN()) add(TracePoint(lat, lon)) } }; if (pts.size >= 2) put(k, DisciplineTraceData(item.opt("activityId")?.toString().orEmpty(), item.optString("name"), item.optString("startTimeLocal"), item.optDouble("distanceKm", 0.0), item.optInt("elevationGainM", 0), pts)) } } }.getOrDefault(emptyMap())
private fun loadTracesFromCache(context: Context): Map<String, DisciplineTraceData> = runCatching { val f = tracesCacheFile(context); if (!f.exists()) emptyMap() else parseTracesFromJsonString(f.readText()) }.getOrDefault(emptyMap())
private suspend fun fetchGarminTracesFromGitHub(context: Context): Map<String, DisciplineTraceData> = withContext(Dispatchers.IO) { runCatching { val url = GARMIN_TRACES_RAW_URL + if (GARMIN_TRACES_RAW_URL.contains("?")) "&t=${System.currentTimeMillis()}" else "?t=${System.currentTimeMillis()}"; val conn = (URL(url).openConnection() as HttpURLConnection).apply { requestMethod = "GET"; connectTimeout = 8000; readTimeout = 12000; useCaches = false }; val body = conn.inputStream.bufferedReader().use { it.readText() }; conn.disconnect(); parseTracesFromJsonString(body).also { if (it.isNotEmpty()) saveTracesToCache(context, it) } }.getOrDefault(emptyMap()) }
private fun lonToWorldX(lon: Double, zoom: Int): Double = ((lon + 180.0) / 360.0) * 2.0.pow(zoom) * 256.0
private fun latToWorldY(lat: Double, zoom: Int): Double { val r = Math.toRadians(lat.coerceIn(-85.05112878, 85.05112878)); return ((1.0 - ln(tan(r) + (1.0 / cos(r))) / Math.PI) / 2.0) * 2.0.pow(zoom) * 256.0 }
private suspend fun fetchMapOverlayForTrace(points: List<TracePoint>, viewWidthPx: Float = 900f, viewHeightPx: Float = 520f): MapOverlayBundle? = withContext(Dispatchers.IO) { if (points.size < 2) return@withContext null; val minLat = points.minOf { it.lat }; val maxLat = points.maxOf { it.lat }; val minLon = points.minOf { it.lon }; val maxLon = points.maxOf { it.lon }; var chosenZoom = 14; for (z in 16 downTo 10) if (max(lonToWorldX(maxLon, z) - lonToWorldX(minLon, z), 64.0) <= 420.0 && max(latToWorldY(minLat, z) - latToWorldY(maxLat, z), 64.0) <= 280.0) { chosenZoom = z; break }; val centerX = (lonToWorldX(minLon, chosenZoom) + lonToWorldX(maxLon, chosenZoom)) * 0.5; val centerY = (latToWorldY(maxLat, chosenZoom) + latToWorldY(minLat, chosenZoom)) * 0.5; val fitScale = min((max(viewWidthPx, 200f) * 0.80) / max(lonToWorldX(maxLon, chosenZoom) - lonToWorldX(minLon, chosenZoom), 32.0), (max(viewHeightPx, 160f) * 0.80) / max(latToWorldY(minLat, chosenZoom) - latToWorldY(maxLat, chosenZoom), 32.0)).coerceAtLeast(0.05); val visibleWorldW = max(viewWidthPx, 200f) / fitScale; val visibleWorldH = max(viewHeightPx, 160f) / fitScale; val originX = centerX - visibleWorldW * 0.5; val originY = centerY - visibleWorldH * 0.5; val maxTileIdx = (2.0.pow(chosenZoom).toInt() - 1).coerceAtLeast(0); val txStart = ((originX / 256.0).toInt() - 1).coerceIn(0, maxTileIdx); val txEnd = (((originX + visibleWorldW) / 256.0).toInt() + 1).coerceIn(0, maxTileIdx); val tyStart = ((originY / 256.0).toInt() - 1).coerceIn(0, maxTileIdx); val tyEnd = (((originY + visibleWorldH) / 256.0).toInt() + 1).coerceIn(0, maxTileIdx); if ((txEnd - txStart + 1) * (tyEnd - tyStart + 1) > 25) return@withContext null; val tiles = buildList { for (ty in tyStart..tyEnd) for (tx in txStart..txEnd) runCatching { val conn = (URL("https://tile.openstreetmap.org/$chosenZoom/$tx/$ty.png").openConnection() as HttpURLConnection).apply { requestMethod = "GET"; connectTimeout = 6000; readTimeout = 8000; setRequestProperty("User-Agent", "CockpitGarminApp/1.0 (Android)") }; val bytes = conn.inputStream.use { it.readBytes() }; conn.disconnect(); BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.let { add(LoadedMapTile(tx, ty, it.asImageBitmap())) } } }; MapOverlayBundle(chosenZoom, originX, originY, visibleWorldW, visibleWorldH, tiles) }
@Composable private fun TraceMapCard(trace: DisciplineTraceData, routeColor: Color, palette: CockpitPalette, bodyFontFamily: FontFamily, mapHeight: Dp = 215.dp, modifier: Modifier = Modifier) {
    val sig = remember(trace) { "${trace.activityId}|${trace.startTimeLocal}|${trace.points.size}" }; var mapBundle by remember(sig) { mutableStateOf<MapOverlayBundle?>(null) }; var boxSizePx by remember { mutableStateOf(IntSize(900, 520)) }
    LaunchedEffect(sig) { mapBundle = fetchMapOverlayForTrace(trace.points, boxSizePx.width.toFloat(), boxSizePx.height.toFloat()) }
    StyledSurfaceCard(modifier = modifier.fillMaxWidth(), border = BorderStroke(1.5.dp, palette.borderColor), solidColor = palette.deepSubCardBg, gradient = palette.deepSubCardGradient) {
        Column(modifier = Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) { Text(trace.name.ifBlank { "Trace du parcours" }, style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)); Box(modifier = Modifier.clip(RoundedCornerShape(50)).background(Color(0xFFFBBF24)).padding(horizontal = 8.dp, vertical = 2.dp)) { Text("${trace.points.size} pts", style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = Color(0xFF141414)) } }
            BoxWithConstraints(modifier = Modifier.fillMaxWidth().height(mapHeight).clip(RoundedCornerShape(14.dp)).background(Color(0xFF18262E))) {
                val density = LocalDensity.current; val wPx = with(density) { maxWidth.roundToPx() }; val hPx = with(density) { maxHeight.roundToPx() }
                LaunchedEffect(wPx, hPx) { if (wPx > 0 && hPx > 0) boxSizePx = IntSize(wPx, hPx) }
                val bundle = mapBundle
                Canvas(modifier = Modifier.fillMaxSize()) {
                    if (bundle != null && bundle.tiles.isNotEmpty()) {
                        val worldPts = trace.points.map { lonToWorldX(it.lon, bundle.zoom) to latToWorldY(it.lat, bundle.zoom) }
                        val midX = ((worldPts.minOf { it.first } + worldPts.maxOf { it.first }) * 0.5).toFloat(); val midY = ((worldPts.minOf { it.second } + worldPts.maxOf { it.second }) * 0.5).toFloat()
                        val scale = min((size.width * 0.80f) / max((worldPts.maxOf { it.first } - worldPts.minOf { it.first }).toFloat(), 32f), (size.height * 0.80f) / max((worldPts.maxOf { it.second } - worldPts.minOf { it.second }).toFloat(), 32f)).coerceAtLeast(0.05f)
                        fun toCanvas(wx: Double, wy: Double) = Offset(size.width * 0.5f + (wx.toFloat() - midX) * scale, size.height * 0.5f + (wy.toFloat() - midY) * scale)
                        bundle.tiles.forEach { t -> val tl = toCanvas(t.tx * 256.0, t.ty * 256.0); val br = toCanvas((t.tx + 1) * 256.0, (t.ty + 1) * 256.0); drawImage(t.bitmap, dstOffset = IntOffset(tl.x.roundToInt(), tl.y.roundToInt()), dstSize = IntSize(max(1, (br.x - tl.x).roundToInt()), max(1, (br.y - tl.y).roundToInt())), filterQuality = FilterQuality.High) }
                        val pts = worldPts.map { toCanvas(it.first, it.second) }; val path = Path().apply { moveTo(pts.first().x, pts.first().y); for (i in 1 until pts.size) lineTo(pts[i].x, pts[i].y) }
                        drawPath(path, Color.White.copy(alpha = 0.85f), style = Stroke(11f, cap = StrokeCap.Round, join = StrokeJoin.Round)); drawPath(path, routeColor, style = Stroke(6.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    }
                }
            }
        }
    }
}
private fun disciplineIcon(key: String, title: String): ImageVector { val norm = "${key.lowercase(Locale.FRANCE)} ${title.lowercase(Locale.FRANCE)}"; return when { norm.contains("run") || norm.contains("course") -> Icons.Rounded.PlayArrow; norm.contains("bike") || norm.contains("velo") || norm.contains("vélo") -> Icons.Rounded.Refresh; norm.contains("yoga") -> Icons.Rounded.Favorite; norm.contains("strength") || norm.contains("muscu") -> Icons.Rounded.Star; norm.contains("hike") || norm.contains("rando") -> Icons.Rounded.CheckCircle; else -> Icons.Rounded.PlayArrow } }
@DrawableRes private fun resolveHeaderLogoRes(context: Context): Int = listOf("ic_cockpit_logo", "cockpit_logo", "illu_course", "illu_rando").firstNotNullOfOrNull { context.resources.getIdentifier(it, "drawable", context.packageName).takeIf { id -> id != 0 } } ?: 0
@DrawableRes private fun resolveDisciplineIllustrationRes(context: Context, key: String, title: String): Int { val norm = "${key.lowercase(Locale.FRANCE)} ${title.lowercase(Locale.FRANCE)}"; val candidates = when { norm.contains("run") || norm.contains("course") -> listOf("illu_course", "illu_run", "course", "ic_course"); norm.contains("bike") || norm.contains("velo") || norm.contains("vélo") -> listOf("illu_velo", "illu_bike", "velo", "ic_velo"); norm.contains("yoga") -> listOf("illu_yoga", "yoga", "ic_yoga"); norm.contains("strength") || norm.contains("muscu") -> listOf("illu_muscu", "illu_strength", "muscu", "ic_muscu"); norm.contains("hike") || norm.contains("rando") -> listOf("illu_rando", "illu_hike", "rando", "ic_rando"); else -> listOf("illu_course", "illu_velo", "illu_yoga", "illu_muscu", "illu_rando") }; return candidates.firstNotNullOfOrNull { context.resources.getIdentifier(it, "drawable", context.packageName).takeIf { id -> id != 0 } } ?: 0 }
private fun orderedDisciplines(disciplines: List<DisciplineSummary>): List<DisciplineSummary> = disciplines.sortedBy { d -> val norm = "${d.key.lowercase(Locale.FRANCE)} ${d.title.lowercase(Locale.FRANCE)}"; when { norm.contains("run") || norm.contains("course") -> 0; norm.contains("bike") || norm.contains("velo") || norm.contains("vélo") -> 1; norm.contains("yoga") -> 2; norm.contains("strength") || norm.contains("muscu") -> 3; norm.contains("hike") || norm.contains("rando") -> 4; else -> 5 } }
@Composable private fun HeaderAppAvatar(palette: CockpitPalette, onClick: (() -> Unit)? = null, modifier: Modifier = Modifier) { val context = LocalContext.current; val resId = remember { resolveHeaderLogoRes(context) }; val mod = if (onClick != null) modifier.clickable(onClick = onClick) else modifier; if (resId != 0) Image(painterResource(resId), "Ouvrir le menu latéral Cockpit", contentScale = ContentScale.Crop, modifier = mod.size(46.dp).clip(CircleShape)) else StyledSurfaceCard(modifier = mod.size(46.dp), shape = CircleShape, border = BorderStroke(1.5.dp, Color(0xFFFBBF24)), solidColor = palette.subCardBg, gradient = null) { Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) { Icon(Icons.Rounded.Favorite, null, tint = palette.accentRed) } } }
@Composable private fun DisciplineCircleBadge(key: String, title: String, palette: CockpitPalette, modifier: Modifier = Modifier) { val context = LocalContext.current; val resId = remember(key, title) { resolveDisciplineIllustrationRes(context, key, title) }; if (resId != 0) Image(painterResource(resId), title, contentScale = ContentScale.Crop, modifier = modifier.size(54.dp).clip(CircleShape)) else StyledSurfaceCard(modifier = modifier.size(54.dp), shape = CircleShape, border = BorderStroke(1.5.dp, Color(0xFFFBBF24)), solidColor = palette.subCardBg, gradient = null) { Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) { Icon(disciplineIcon(key, title), null, tint = palette.accentRed) } } }
@Composable private fun rememberLocalPhotoBitmap(photoPath: String?, extraRotationDeg: Int = 0): ImageBitmap? { val normalizedExtra = ((extraRotationDeg % 360) + 360) % 360; return remember(photoPath, normalizedExtra) { if (photoPath.isNullOrBlank()) return@remember null; runCatching { val file = File(photoPath); if (!file.exists() || file.length() <= 0L) return@remember null; val raw = BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply { inSampleSize = 2 }) ?: return@remember null; if (normalizedExtra != 0) Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, Matrix().apply { postRotate(normalizedExtra.toFloat()) }, true).also { if (it != raw) raw.recycle() } else raw }.getOrNull()?.asImageBitmap() } }
@Composable private fun RacePhotoSelectorCard(title: String, photoPath: String?, filePrefix: String, palette: CockpitPalette, titleFontFamily: FontFamily, bodyFontFamily: FontFamily, onPhotoSelected: (String) -> Unit, onRemovePhoto: () -> Unit, modifier: Modifier = Modifier, extraRotationDeg: Int = 0, onRotatePhoto: (() -> Unit)? = null) { val context = LocalContext.current; val playClick = rememberCustomClickSound("clic_cockpit"); var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }; val pickFileLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> uri?.let { saveRacePhotoToInternalStorage(context, it, filePrefix)?.let(onPhotoSelected) } }; val takePhotoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok -> if (ok) pendingCameraUri?.let { saveRacePhotoToInternalStorage(context, it, filePrefix)?.let(onPhotoSelected) }; pendingCameraUri = null }; StyledSurfaceCard(modifier = modifier.fillMaxWidth(), border = BorderStroke(1.5.dp, palette.borderColor), solidColor = palette.subCardBg, gradient = palette.subCardGradient) { Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) { SectionBadgePill(title.uppercase(Locale.FRANCE), palette.accentRed, titleFontFamily); Row { if (!photoPath.isNullOrBlank() && onRotatePhoto != null) TextButton(onClick = { playClick(); onRotatePhoto() }) { Text("↻ 90°", color = palette.accentRed) }; if (!photoPath.isNullOrBlank()) TextButton(onClick = { playClick(); onRemovePhoto() }) { Text("Retirer", color = palette.textMuted) } } }; if (!photoPath.isNullOrBlank()) AsyncImage(File(photoPath), title, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxWidth().height(200.dp).rotate(extraRotationDeg.toFloat()).clip(RoundedCornerShape(12.dp)).background(palette.deepSubCardBg)) else Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().height(104.dp).clip(RoundedCornerShape(12.dp)).background(palette.deepSubCardBg)) { Text("Aucune photo enregistrée", color = palette.textMuted) }; Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) { Button(onClick = { playClick(); val tempFile = File.createTempFile("${filePrefix}_cam_", ".jpg", context.cacheDir); val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", tempFile); pendingCameraUri = uri; takePhotoLauncher.launch(uri) }, shape = RoundedCornerShape(50), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFBBF24), contentColor = Color(0xFF141414)), modifier = Modifier.weight(1f)) { Text("Appareil photo", fontWeight = FontWeight.Bold) }; OutlinedButton(onClick = { playClick(); pickFileLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, shape = RoundedCornerShape(50), modifier = Modifier.weight(1f)) { Text("Choisir un fichier", color = palette.textPrimary) } } } } }
@Composable private fun OfficialRaceDetailEditor(race: OfficialRace, palette: CockpitPalette, titleFontFamily: FontFamily, bodyFontFamily: FontFamily, onSaveRace: (OfficialRace) -> Unit, onMedalRotationChanged: ((Int) -> Unit)? = null, modifier: Modifier = Modifier) {
    val context = LocalContext.current; val playClick = rememberCustomClickSound("clic_cockpit")
    var name by remember(race.id) { mutableStateOf(race.name) }; var dateLabel by remember(race.id) { mutableStateOf(race.dateLabel) }; var bibNumber by remember(race.id) { mutableStateOf(race.bibNumber) }; var categoryRank by remember(race.id) { mutableStateOf(race.categoryRank) }; var distanceLabel by remember(race.id) { mutableStateOf(race.distanceLabel) }; var location by remember(race.id) { mutableStateOf(race.location) }; var targetTime by remember(race.id) { mutableStateOf(race.targetTime) }; var notes by remember(race.id) { mutableStateOf(race.notes) }; var bibPhotoPath by remember(race.id) { mutableStateOf(race.bibPhotoPath) }; var medalPhotoPath by remember(race.id) { mutableStateOf(race.medalPhotoPath) }; var medalRotationDeg by remember(race.id) { mutableIntStateOf(getMedalRotationDeg(context, race.id)) }; var medalCropShape by remember(race.id) { mutableStateOf(getMedalCropShape(context, race.id)) }
    fun buildUpdated(newBib: String? = bibPhotoPath, newMedal: String? = medalPhotoPath) = race.copy(name = name.trim(), dateLabel = dateLabel.trim(), bibNumber = bibNumber.trim(), categoryRank = categoryRank.trim(), distanceLabel = distanceLabel.trim(), location = location.trim(), targetTime = targetTime.trim(), notes = notes.trim(), bibPhotoPath = newBib, medalPhotoPath = newMedal)
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StyledSurfaceCard(modifier = Modifier.fillMaxWidth(), border = BorderStroke(1.5.dp, palette.borderColor), solidColor = palette.cardBg, gradient = palette.cardGradient) { Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { SectionBadgePill("DOSSARD & INFOS", palette.accentRed, titleFontFamily); OutlinedTextField(name, { name = it }, singleLine = true, textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = bodyFontFamily), label = { Text("Nom de la course", fontFamily = bodyFontFamily) }, modifier = Modifier.fillMaxWidth()); Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { OutlinedTextField(bibNumber, { bibNumber = it }, singleLine = true, textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = bodyFontFamily), label = { Text("N° dossard", fontFamily = bodyFontFamily) }, modifier = Modifier.weight(1f)); OutlinedTextField(categoryRank, { categoryRank = it }, singleLine = true, textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = bodyFontFamily), label = { Text("Place cat.", fontFamily = bodyFontFamily) }, modifier = Modifier.weight(1f)) }; OutlinedTextField(dateLabel, { dateLabel = it }, singleLine = true, textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = bodyFontFamily), label = { Text("Date", fontFamily = bodyFontFamily) }, modifier = Modifier.fillMaxWidth()); Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { OutlinedTextField(distanceLabel, { distanceLabel = it }, singleLine = true, textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = bodyFontFamily), label = { Text("Distance", fontFamily = bodyFontFamily) }, modifier = Modifier.weight(1f)); OutlinedTextField(targetTime, { targetTime = it }, singleLine = true, textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = bodyFontFamily), label = { Text("Temps / Allure / Kcal", fontFamily = bodyFontFamily) }, modifier = Modifier.weight(1f)) }; OutlinedTextField(location, { location = it }, singleLine = true, textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = bodyFontFamily), label = { Text("Lieu", fontFamily = bodyFontFamily) }, modifier = Modifier.fillMaxWidth()); OutlinedTextField(notes, { notes = it }, textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = bodyFontFamily), label = { Text("Notes", fontFamily = bodyFontFamily) }, modifier = Modifier.fillMaxWidth()); Button(onClick = { playClick(); onSaveRace(buildUpdated()) }, shape = RoundedCornerShape(50), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFBBF24), contentColor = Color(0xFF141414)), modifier = Modifier.fillMaxWidth()) { Text("Sauvegarder", fontWeight = FontWeight.Bold) } } }
        var cropTarget by remember(race.id) { mutableStateOf<String?>(null) }; var cropMode by remember(race.id) { mutableStateOf(CropAspectMode.FREE) }; var cropRotationDeg by remember(race.id) { mutableIntStateOf(0) }; var cropScale by remember(race.id) { mutableFloatStateOf(1f) }; var cropOffset by remember(race.id) { mutableStateOf(Offset.Zero) }
        var cropBoxPx by remember(race.id) { mutableFloatStateOf(0f) }
        val activeBitmap = remember(cropTarget, bibPhotoPath, medalPhotoPath) { when (cropTarget) { "bib" -> bibPhotoPath?.let { runCatching { BitmapFactory.decodeFile(it) }.getOrNull() }; "medal" -> medalPhotoPath?.let { runCatching { BitmapFactory.decodeFile(it) }.getOrNull() }; else -> null } }
        val rotatedBitmap = remember(activeBitmap, cropRotationDeg) { val bmp = activeBitmap; val rot = ((cropRotationDeg % 360) + 360) % 360; if (bmp == null || rot == 0) bmp else runCatching { Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, Matrix().apply { postRotate(rot.toFloat()) }, true) }.getOrNull() ?: bmp }
        RacePhotoSelectorCard("Photo du dossard", bibPhotoPath, "dossard_${race.id}", palette, titleFontFamily, bodyFontFamily, { path -> bibPhotoPath = path; onSaveRace(buildUpdated(newBib = path)); cropMode = CropAspectMode.FREE; cropRotationDeg = 0; cropScale = 0.86f; cropOffset = Offset.Zero; cropTarget = "bib" }, { bibPhotoPath = null; if (cropTarget == "bib") cropTarget = null; onSaveRace(buildUpdated(newBib = null)) })
        if (!bibPhotoPath.isNullOrBlank()) OutlinedButton(onClick = { playClick(); cropMode = CropAspectMode.FREE; cropRotationDeg = 0; cropScale = 0.86f; cropOffset = Offset.Zero; cropTarget = "bib" }, modifier = Modifier.fillMaxWidth()) { Text("Cadrer le dossard") }
        RacePhotoSelectorCard("Photo de la médaille", medalPhotoPath, "medaille_${race.id}", palette, titleFontFamily, bodyFontFamily, { path -> medalPhotoPath = path; medalRotationDeg = 0; setMedalRotationDeg(context, race.id, 0); onMedalRotationChanged?.invoke(0); onSaveRace(buildUpdated(newMedal = path)); cropMode = if (medalCropShape == MedalCropShape.SQUARE) CropAspectMode.SQUARE else CropAspectMode.CIRCLE; cropRotationDeg = 0; cropScale = 0.86f; cropOffset = Offset.Zero; cropTarget = "medal" }, { medalPhotoPath = null; medalRotationDeg = 0; if (cropTarget == "medal") cropTarget = null; setMedalRotationDeg(context, race.id, 0); onMedalRotationChanged?.invoke(0); onSaveRace(buildUpdated(newMedal = null)) }, extraRotationDeg = medalRotationDeg, onRotatePhoto = { val next = (medalRotationDeg + 90) % 360; medalRotationDeg = next; setMedalRotationDeg(context, race.id, next); onMedalRotationChanged?.invoke(next) })
        if (!medalPhotoPath.isNullOrBlank()) OutlinedButton(onClick = { playClick(); cropMode = if (medalCropShape == MedalCropShape.SQUARE) CropAspectMode.SQUARE else CropAspectMode.CIRCLE; cropRotationDeg = medalRotationDeg; cropScale = 0.86f; cropOffset = Offset.Zero; cropTarget = "medal" }, modifier = Modifier.fillMaxWidth()) { Text(if (cropTarget == "medal") "Fermer le cadrage" else "Cadrer la médaille") }
        if (cropTarget != null && rotatedBitmap != null) {
            StyledSurfaceCard(modifier = Modifier.fillMaxWidth(), border = BorderStroke(1.5.dp, Color(0xFFFBBF24)), solidColor = palette.subCardBg, gradient = palette.subCardGradient) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { FilterChip(selected = cropMode == CropAspectMode.CIRCLE, onClick = { cropMode = CropAspectMode.CIRCLE }, label = { Text("Rond") }); FilterChip(selected = cropMode == CropAspectMode.SQUARE, onClick = { cropMode = CropAspectMode.SQUARE }, label = { Text("Carré") }); FilterChip(selected = cropMode == CropAspectMode.FREE, onClick = { cropMode = CropAspectMode.FREE }, label = { Text("Libre") }); TextButton(onClick = { cropRotationDeg = (cropRotationDeg + 90) % 360 }) { Text("↻ 90°") } }
                    Text("Pince pour zoomer/dézoomer, glisse pour déplacer. Ce qui est dans le cadre jaune est ce qui sera gardé.", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                    Box(modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(16.dp)).background(Color(0xFF1A0A0C)).onSizeChanged { cropBoxPx = it.width.toFloat() }.pointerInput(cropTarget, cropMode, rotatedBitmap) { detectTransformGestures { _, pan, zoom, _ -> val box = size.width.toFloat(); val fit = minOf(box / rotatedBitmap.width, box / rotatedBitmap.height); val dispW = rotatedBitmap.width * fit; val dispH = rotatedBitmap.height * fit; val (gW, gH) = cropGuideSizePx(cropMode, box); cropScale = (cropScale * zoom).coerceIn(0.5f, 4f); val maxX = ((dispW * cropScale + gW) / 2f - box * 0.06f).coerceAtLeast(0f); val maxY = ((dispH * cropScale + gH) / 2f - box * 0.06f).coerceAtLeast(0f); cropOffset = Offset((cropOffset.x + pan.x).coerceIn(-maxX, maxX), (cropOffset.y + pan.y).coerceIn(-maxY, maxY)) } }, contentAlignment = Alignment.Center) {
                        Image(bitmap = rotatedBitmap.asImageBitmap(), contentDescription = "Cadrage", contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().graphicsLayer { scaleX = cropScale; scaleY = cropScale; translationX = cropOffset.x; translationY = cropOffset.y })
                        Canvas(modifier = Modifier.fillMaxSize().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) {
                            val (guideW, guideH) = cropGuideSizePx(cropMode, size.width); val left = (size.width - guideW) / 2f; val top = (size.height - guideH) / 2f
                            drawRect(Color(0xAA000000))
                            when (cropMode) {
                                CropAspectMode.CIRCLE -> { val r = guideW / 2f; drawCircle(Color.Transparent, r, center, blendMode = BlendMode.Clear); drawCircle(Color(0xFFFBBF24), r, center, style = Stroke(3.dp.toPx())) }
                                CropAspectMode.SQUARE, CropAspectMode.FREE -> { drawRoundRect(Color.Transparent, Offset(left, top), Size(guideW, guideH), CornerRadius(12.dp.toPx()), blendMode = BlendMode.Clear); drawRoundRect(Color(0xFFFBBF24), Offset(left, top), Size(guideW, guideH), CornerRadius(12.dp.toPx()), style = Stroke(3.dp.toPx())) }
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) { Text(String.format(Locale.FRANCE, "Zoom %.1fx", cropScale), modifier = Modifier.width(84.dp)); Slider(value = cropScale, onValueChange = { cropScale = it }, valueRange = 0.5f..4f, modifier = Modifier.weight(1f)); TextButton(onClick = { cropScale = 0.86f; cropOffset = Offset.Zero }) { Text("Recentrer") } }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { cropTarget = null }, modifier = Modifier.weight(1f)) { Text("Annuler") }
                        Button(onClick = { val cropped = renderCroppedBitmap(rotatedBitmap, cropMode, cropScale, cropOffset, cropBoxPx); val outDir = File(context.filesDir, "medal_crops").apply { mkdirs() }; val prefix = if (cropTarget == "bib") "dossard" else "medaille"; val outFile = File(outDir, "${prefix}_${race.id}_${System.currentTimeMillis()}.png"); outFile.outputStream().use { cropped.compress(Bitmap.CompressFormat.PNG, 95, it) }; if (cropTarget == "bib") { bibPhotoPath = outFile.absolutePath; onSaveRace(buildUpdated(newBib = outFile.absolutePath)) } else { val mappedShape = if (cropMode == CropAspectMode.SQUARE) MedalCropShape.SQUARE else MedalCropShape.CIRCLE; medalCropShape = mappedShape; setMedalCropShape(context, race.id, mappedShape); medalPhotoPath = outFile.absolutePath; medalRotationDeg = 0; setMedalRotationDeg(context, race.id, 0); onMedalRotationChanged?.invoke(0); onSaveRace(buildUpdated(newMedal = outFile.absolutePath)) }; cropTarget = null }, modifier = Modifier.weight(1f)) { Text("Valider le cadrage") }
                    }
                }
            }
        }
    }
}
@Composable private fun OfficialRacesPage(officialActivities: List<ActivityItem>, savedRaces: List<OfficialRace>, palette: CockpitPalette, titleFontFamily: FontFamily, bodyFontFamily: FontFamily, onBack: () -> Unit, onSaveRace: (OfficialRace) -> Unit, onReplaceAllRaces: (List<OfficialRace>) -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current; val playClick = rememberCustomClickSound("clic_cockpit"); var expandedRaceId by rememberSaveable { mutableStateOf<String?>(null) }; var rotationVersion by remember { mutableIntStateOf(0) }
    Box(modifier = modifier.fillMaxSize().background(palette.screenGradient).statusBarsPadding().navigationBarsPadding()) {
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) { Button(onClick = { playClick(); onBack() }, shape = RoundedCornerShape(50), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFBBF24), contentColor = Color(0xFF141414))) { Text("← Cockpit", fontWeight = FontWeight.Bold) }; Text("Courses officielles", style = MaterialTheme.typography.titleLarge, fontFamily = titleFontFamily, color = if (palette.isDark) Color(0xFFFFFBF2) else palette.textPrimary); Text("${officialActivities.size}", fontFamily = titleFontFamily, fontWeight = FontWeight.ExtraBold, color = Color(0xFFFBBF24)) }
            for (act in officialActivities) {
                val actKey = buildOfficialRaceKey(act); val linkedRace = savedRaces.firstOrNull { it.id == actKey || (it.name.equals(act.title, true) && it.dateLabel.equals(act.date, true)) }; val targetId = linkedRace?.id ?: actKey; val isExpanded = expandedRaceId == targetId
                val currentRot = remember(targetId, rotationVersion) { getMedalRotationDeg(context, targetId) }; val bibBmp = rememberLocalPhotoBitmap(linkedRace?.bibPhotoPath); val medalBmp = rememberLocalPhotoBitmap(linkedRace?.medalPhotoPath, currentRot)
                val fallbackTimeInfo = listOfNotNull(act.durationSec.trim().takeIf { it.isNotBlank() }, act.pace.trim().removeSuffix("/km").trim().takeIf { it.isNotBlank() }?.let { "$it/km" }).joinToString(" • ")
                val editableRace = linkedRace ?: OfficialRace(actKey, act.title, act.date, "", "", act.distanceKm.takeIf { it.isNotBlank() && it != "0,00" }?.let { "$it km" }.orEmpty(), "", fallbackTimeInfo, "")
                StyledSurfaceCard(modifier = Modifier.fillMaxWidth().clickable { playClick(); expandedRaceId = if (isExpanded) null else targetId }, border = BorderStroke(1.5.dp, if (isExpanded) Color(0xFFFBBF24) else palette.borderColor), solidColor = palette.subCardBg, gradient = palette.subCardGradient) {
                    Row(modifier = Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1.38f), verticalArrangement = Arrangement.spacedBy(4.dp)) { Text(editableRace.name, style = MaterialTheme.typography.bodyLarge, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.textPrimary); Text(formatCategoryAndRankLabel(editableRace.dateLabel, editableRace.categoryRank), style = MaterialTheme.typography.labelMedium, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.accentGreen); Text("${editableRace.dateLabel} • ${editableRace.distanceLabel}", style = MaterialTheme.typography.bodySmall, fontFamily = bodyFontFamily, color = palette.textSecondary); val displayStats = editableRace.targetTime.ifBlank { fallbackTimeInfo }; if (displayStats.isNotBlank()) Text(displayStats, style = MaterialTheme.typography.labelMedium, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.accentBlue) }
                        Column(modifier = Modifier.weight(0.82f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) { if (bibBmp != null) Image(bibBmp, "Dossard", contentScale = ContentScale.Fit, modifier = Modifier.fillMaxWidth().height(68.dp)); if (medalBmp != null) Image(medalBmp, "Médaille", contentScale = ContentScale.Crop, modifier = Modifier.size(72.dp).clip(CircleShape)) }
                    }
                }
                if (isExpanded) OfficialRaceDetailEditor(editableRace, palette, titleFontFamily, bodyFontFamily, onSaveRace, { rotationVersion += 1 })
            }
        }
    }
}

@Composable
fun CockpitScreen(viewModel: CockpitViewModel, endpointUrl: String, autoRefreshMinutes: Long = 15L, githubTokenStore: GitHubTokenStore? = null, githubSecretsUpdater: GitHubSecretsUpdater? = null, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsState()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current
    val playClick = rememberCustomClickSound("clic_cockpit")
    val prefs = remember { context.getSharedPreferences("cockpit_prefs", Context.MODE_PRIVATE) }
    var isDarkMode by rememberSaveable { mutableStateOf(prefs.getBoolean("cockpit_dark_mode", true)) }
    val palette = remember(isDarkMode) { cockpitPalette(isDarkMode) }
    val titleFontFamily = rememberTitleFontFamily(); val bodyFontFamily = rememberBodyFontFamily()
    val effectiveTokenStore = remember(context, githubTokenStore) { githubTokenStore ?: GitHubTokenStore(context) }
    val effectiveSecretsUpdater = remember(effectiveTokenStore, githubSecretsUpdater) { githubSecretsUpdater ?: GitHubSecretsUpdater(effectiveTokenStore) }

    var weeklyDays by remember(context) { mutableStateOf(loadWeeklyWeatherFromCache(context)) }
    var tracesByDiscipline by remember(context) { mutableStateOf(loadTracesFromCache(context)) }
    var cachedAgendaWeather by remember(context) { mutableStateOf(loadAgendaAndWeatherCache(context)) }
    var officialRaces by remember(context) { mutableStateOf(loadOrRestoreOfficialRaces(context)) }
    var showOfficialRacePage by rememberSaveable { mutableStateOf(false) }
    var currentPageName by rememberSaveable { mutableStateOf(CockpitPage.FETE_METEO.name) }
    val currentPage = remember(currentPageName) {
        CockpitPage.values().firstOrNull { it.name == currentPageName } ?: CockpitPage.FETE_METEO
    }

    // Jour affiche partage Repas <-> page Alcool, et journal alcool
    // partage (meme SharedPreferences cockpit_alcool) : un verre ajoute
    // sur la page Alcool se reflete immediatement dans le bloc compact
    // Repas, les Mangées et le Calendrier repas, sans double comptage.
    var sharedMealDateIso by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    var alcoholEntries by remember(context) { mutableStateOf(loadAlcoholEntries(context)) }
    fun alcoholEffectiveDate(): LocalDate {
        val today = LocalDate.now()
        val parsed = runCatching { LocalDate.parse(sharedMealDateIso) }.getOrDefault(today)
        return if (parsed.isAfter(today)) today else parsed
    }
    fun addAlcohol(drink: AlcoholDrink) {
        val date = alcoholEffectiveDate()
        // Jour courant : heure actuelle. Jour passe : midi ce jour-la
        // (heure neutre, la jauge ne concerne que le jour courant).
        val ts = if (date == LocalDate.now()) System.currentTimeMillis()
            else date.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val updated = alcoholEntries + AlcoholEntry(date.toString(), ts, drink.key)
        alcoholEntries = updated
        saveAlcoholEntries(context, updated)
    }
    fun removeLastAlcohol(drink: AlcoholDrink) {
        val iso = alcoholEffectiveDate().toString()
        val last = alcoholEntries.filter { it.dateIso == iso && it.drinkKey == drink.key }
            .maxByOrNull { it.timestampMs } ?: return
        val updated = alcoholEntries - last
        alcoholEntries = updated
        saveAlcoholEntries(context, updated)
    }

    var fastingMonth by remember { mutableStateOf(YearMonth.now()) }
    var fastingCalendarVersion by remember { mutableIntStateOf(0) }
    var editingFastingDay by remember { mutableStateOf<Int?>(null) }
    var fastingHoursInput by remember { mutableStateOf("") }

    val drawerPages = remember { CockpitPage.values().asList() }
    fun navigatePageByOffset(delta: Int) { val idx = drawerPages.indexOf(currentPage).coerceAtLeast(0); val next = (idx + delta).coerceIn(0, drawerPages.lastIndex); if (next != idx) { playClick(); currentPageName = drawerPages[next].name } }
    if (!showOfficialRacePage && currentPage != CockpitPage.FETE_METEO) BackHandler(true) { playClick(); currentPageName = CockpitPage.FETE_METEO.name }

    val officialActivities = remember(state.payload.activities) { state.payload.activities.filter(::isOfficialRaceActivity) }
    LaunchedEffect(officialActivities) { if (officialActivities.isNotEmpty()) { val merged = mergeGarminOfficialRaces(officialRaces, officialActivities); if (merged != officialRaces) { officialRaces = merged; withContext(Dispatchers.IO) { saveOfficialRacesWithAutoBackup(context, merged, true) } } } }
    LaunchedEffect(state.payload.agenda, state.payload.weatherSaintMaurice, state.payload.weatherGrasse) { val refreshed = withContext(Dispatchers.IO) { saveAgendaAndWeatherCache(context, state.payload.agenda, state.payload.weatherSaintMaurice, state.payload.weatherGrasse); loadAgendaAndWeatherCache(context) }; if (refreshed.agenda.nameDay.isNotBlank() || refreshed.agenda.goals.isNotEmpty() || refreshed.weatherLeft.slots.isNotEmpty()) cachedAgendaWeather = refreshed }
    suspend fun refreshWeekly() { val f = fetchWeeklyWeatherForDevice(context); if (f.isNotEmpty()) { weeklyDays = f; saveWeeklyWeatherToCache(context, f) } }
    suspend fun refreshTraces() {
        // Les traces viennent de GitHub (fichier commité par le
        // workflow), pas du tableur : elles arrivent souvent après
        // les données. On réessaie toutes les 30 s (6 fois max)
        // jusqu'à ce qu'une trace change.
        val before = tracesByDiscipline.mapValues { it.value.activityId }
        repeat(6) { attempt ->
            val f = fetchGarminTracesFromGitHub(context)
            if (f.isNotEmpty()) {
                tracesByDiscipline = f
                if (f.mapValues { it.value.activityId } != before) return
            }
            if (attempt < 5) delay(30_000L)
        }
    }
    // Synchro réseau espacée : météo toutes les 2 h, fêtes une fois par jour
    // (changement de date = synchro forcée). Le bouton "Actualiser maintenant" reste immédiat.
    fun triggerFullSync(force: Boolean = false) {
        // Lecture/analyse des caches (traces GPS volumineuses) hors fil principal,
        // sinon Android affiche "fermer l'application ou attendre" (ANR).
        coroutineScope.launch(Dispatchers.IO) {
            viewModel.reloadFromCache()
            val cachedTraces = loadTracesFromCache(context)
            val cachedWeekly = loadWeeklyWeatherFromCache(context)
            val restored = loadOrRestoreOfficialRaces(context)
            withContext(Dispatchers.Main) {
                if (cachedTraces.isNotEmpty()) tracesByDiscipline = cachedTraces
                if (cachedWeekly.isNotEmpty()) weeklyDays = cachedWeekly
                if (restored.isNotEmpty()) officialRaces = mergeRacesParallel(officialRaces, restored)
            }
        }
        val nowMs = System.currentTimeMillis()
        val todayStr = LocalDate.now().toString()
        val lastSyncMs = prefs.getLong("last_network_sync_ms", 0L)
        val lastSyncDate = prefs.getString("last_network_sync_date", "") ?: ""
        val weatherDue = nowMs - lastSyncMs >= 2 * 60 * 60 * 1000L
        val fetesDue = lastSyncDate != todayStr
        // Cache fête/météo vide (premier lancement, cache effacé) : synchro
        // immédiate malgré l'espacement, sinon "En attente" pendant 2 h.
        val cacheVide = (cachedAgendaWeather.agenda.nameDay.isBlank() ||
            cachedAgendaWeather.weatherLeft.slots.isEmpty()) &&
            nowMs - lastSyncMs >= 10 * 60 * 1000L
        if (!force && !weatherDue && !fetesDue && !cacheVide) return
        prefs.edit().putLong("last_network_sync_ms", nowMs).putString("last_network_sync_date", todayStr).apply()
        if (endpointUrl.isNotBlank()) viewModel.refresh(endpointUrl)
        coroutineScope.launch { refreshWeekly(); refreshTraces() }
    }
    LaunchedEffect(context) { triggerFullSync() }
    DisposableEffect(lifecycleOwner, endpointUrl, context) { val obs = LifecycleEventObserver { _, ev -> if (ev == Lifecycle.Event.ON_RESUME) triggerFullSync() }; lifecycleOwner.lifecycle.addObserver(obs); onDispose { lifecycleOwner.lifecycle.removeObserver(obs) } }
    LaunchedEffect(endpointUrl, autoRefreshMinutes) { if (endpointUrl.isBlank() || autoRefreshMinutes <= 0L) return@LaunchedEffect; while (true) { delay(60_000L); triggerFullSync() } }

    if (showOfficialRacePage) {
        BackHandler(true) { playClick(); showOfficialRacePage = false }
        OfficialRacesPage(officialActivities, officialRaces, palette, titleFontFamily, bodyFontFamily, { showOfficialRacePage = false }, { r -> val l = if (officialRaces.any { it.id == r.id }) officialRaces.map { if (it.id == r.id) r else it } else listOf(r) + officialRaces; officialRaces = l; saveOfficialRacesWithAutoBackup(context, l, true) }, { m -> officialRaces = m; saveOfficialRacesWithAutoBackup(context, m, true) }, modifier)
        return
    }

    val payload = state.payload
    val effectiveAgenda = AgendaContext(payload.agenda.dateLabel.ifBlank { cachedAgendaWeather.agenda.dateLabel }, payload.agenda.nameDay.ifBlank { cachedAgendaWeather.agenda.nameDay }, payload.agenda.schoolHolidays.ifBlank { cachedAgendaWeather.agenda.schoolHolidays }, payload.agenda.goals.ifEmpty { cachedAgendaWeather.agenda.goals })
    val effectiveWeatherLeft = WeatherLocationBlock(
        city = payload.weatherSaintMaurice.city.ifBlank { cachedAgendaWeather.weatherLeft.city.ifBlank { "Saint-Maurice" } },
        slots = payload.weatherSaintMaurice.slots.ifEmpty { cachedAgendaWeather.weatherLeft.slots }
    )
    val effectiveWeatherRight = WeatherLocationBlock(
        city = payload.weatherGrasse.city.ifBlank { cachedAgendaWeather.weatherRight.city.ifBlank { "Grasse" } },
        slots = payload.weatherGrasse.slots.ifEmpty { cachedAgendaWeather.weatherRight.slots }
    )
    val health = payload.health; val activities = payload.activities
    val sortedDisciplines = remember(payload.disciplines) { orderedDisciplines(payload.disciplines) }
    val hasAnyData = payload.rawJson.isNotBlank() || health.date.isNotBlank() || activities.isNotEmpty() || sortedDisciplines.isNotEmpty() || effectiveAgenda.nameDay.isNotBlank() || effectiveWeatherLeft.slots.isNotEmpty() || weeklyDays.isNotEmpty()
    val currentYear = remember { LocalDate.now().year }
    var selectedKmYear by remember { mutableStateOf(currentYear) }
    val todayIso = remember { LocalDate.now().toString() }
    val runMonthlyKm = remember(activities, payload.disciplines, selectedKmYear) { computeMonthlyDistancesByGroup(activities, payload.disciplines, "course", selectedKmYear) }
    val bikeMonthlyKm = remember(activities, payload.disciplines, selectedKmYear) { computeMonthlyDistancesByGroup(activities, payload.disciplines, "velo", selectedKmYear) }
    val hikeMonthlyKm = remember(activities, payload.disciplines, selectedKmYear) { computeMonthlyDistancesByGroup(activities, payload.disciplines, "randonnee", selectedKmYear) }
    val fastingState = remember(context, fastingCalendarVersion) { loadFastingState(context) }
    val fastingMonthRecords = remember(context, fastingMonth, fastingState, fastingCalendarVersion) { computeFastingMonthRecords(context, fastingState, fastingMonth) }
    val rawRootJson = remember(payload.rawJson) { if (payload.rawJson.isBlank()) null else runCatching { JSONObject(payload.rawJson) }.getOrNull() }
    val microRows = remember(rawRootJson) {
        val arr = rawRootJson?.optJSONArray("Micro") ?: return@remember emptyList()
        buildList { for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { add(parseMicroRow(it)) } }
    }
    val refMicroCatalog = remember(rawRootJson) { parseRefMicroCatalog(rawRootJson) }
    val mealTemplates = remember(rawRootJson) { parseRepasTypesFromRoot(rawRootJson) }
    val hydrationToday = remember(rawRootJson, todayIso) { parseHydrationForDate(rawRootJson, todayIso) }
        val activeBurnedToday = remember(health, activities, todayIso) {
        val today = LocalDate.now()
        val fromHealthActive = if (
            health.activeCaloriesKcal.isNotBlank() &&
            (health.caloriesDate.isBlank() || isTodayDateLabel(health.caloriesDate, today))
        ) {
            parseNumberFrench(health.activeCaloriesKcal)?.roundToInt() ?: 0
        } else 0
        val fromActs = activities
            .filter { isTodayDateLabel(it.date, today) }
            .sumOf { parseNumberFrench(it.caloriesKcal) ?: 0.0 }
            .roundToInt()
        max(fromHealthActive, fromActs)
    }


    val athleteWeightKg = remember(health.weightKg) { parseNumberFrench(health.weightKg) ?: 62.5 }

    if (editingFastingDay != null) {
        val day = editingFastingDay!!
        AlertDialog(onDismissRequest = { editingFastingDay = null }, title = { Text("Jeûne du $day/${fastingMonth.monthValue}/${fastingMonth.year}", fontFamily = bodyFontFamily) }, text = { OutlinedTextField(fastingHoursInput, { fastingHoursInput = it }, singleLine = true, textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = bodyFontFamily), label = { Text("Heures (vide = supprimer)", fontFamily = bodyFontFamily) }) }, confirmButton = { TextButton(onClick = { saveManualFastingDayHours(context, fastingMonth, day, fastingHoursInput.trim().replace(",", ".").toFloatOrNull()); fastingCalendarVersion++; editingFastingDay = null }) { Text("Valider") } }, dismissButton = { TextButton(onClick = { editingFastingDay = null }) { Text("Annuler") } })
    }

    val density = LocalDensity.current; val swipeThresholdPx = remember(density) { with(density) { 56.dp.toPx() } }
    var hDrag by remember { mutableFloatStateOf(0f) }; var vDrag by remember { mutableFloatStateOf(0f) }; var triggered by remember { mutableStateOf(false) }
    val syncPrefs = remember(context) { context.getSharedPreferences("cockpit_sync_prefs", Context.MODE_PRIVATE) }
    var githubToken by remember { mutableStateOf(syncPrefs.getString("github_actions_token", "") ?: "") }

    ModalNavigationDrawer(drawerState = drawerState, gesturesEnabled = true, drawerContent = {
        ModalDrawerSheet(drawerContainerColor = palette.cardBg, drawerContentColor = Color(0xFFFFFBF2), modifier = Modifier.width(295.dp)) {
            Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) { HeaderAppAvatar(palette); Column { Text("Cockpit Garmin", style = MaterialTheme.typography.titleMedium, fontFamily = titleFontFamily, fontWeight = FontWeight.Bold, color = Color(0xFFFFFBF2)); Text("Navigation & affichage", style = MaterialTheme.typography.bodySmall, fontFamily = bodyFontFamily, color = Color(0xFFE7D8C1)) } }
                HorizontalDivider(color = Color(0xFF7F1D1D))
                for (page in drawerPages) {
                    if (page == CockpitPage.PARAMETRES) {
                NavigationDrawerItem(icon = { Icon(Icons.Rounded.Star, null, tint = palette.textPrimary) }, label = { Text("Courses officielles (${officialActivities.size})", fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.textPrimary) }, selected = false, onClick = { playClick(); coroutineScope.launch { drawerState.close() }; showOfficialRacePage = true }, shape = RoundedCornerShape(50), colors = NavigationDrawerItemDefaults.colors(unselectedContainerColor = palette.subCardBg))
                    }
                    val isSelected = currentPage == page
                    NavigationDrawerItem(icon = { Text(pageEmoji(page), fontSize = 18.sp) }, label = { Text(page.menuLabel, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = if (isSelected) Color(0xFF141414) else palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis) }, selected = isSelected, onClick = { playClick(); currentPageName = page.name; coroutineScope.launch { drawerState.close() } }, shape = RoundedCornerShape(50), colors = NavigationDrawerItemDefaults.colors(unselectedContainerColor = palette.subCardBg, selectedContainerColor = Color(0xFFFBBF24)))
                }
                NavigationDrawerItem(icon = { Icon(Icons.Rounded.Info, null, tint = palette.accentAmber) }, label = { Text(if (isDarkMode) "Passer en mode Clair" else "Passer en mode Sombre", fontFamily = bodyFontFamily, color = palette.textPrimary) }, selected = false, onClick = { playClick(); val next = !isDarkMode; isDarkMode = next; prefs.edit().putBoolean("cockpit_dark_mode", next).apply(); coroutineScope.launch { drawerState.close() } }, shape = RoundedCornerShape(50), colors = NavigationDrawerItemDefaults.colors(unselectedContainerColor = palette.subCardBg))
                NavigationDrawerItem(icon = { Icon(Icons.Rounded.Refresh, null, tint = palette.accentGreen) }, label = { Text(if (state.isLoading) "Actualisation en cours..." else "Actualiser maintenant", fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.textPrimary) }, selected = false, onClick = { playClick(); if (!state.isLoading) { triggerFullSync(force = true); coroutineScope.launch { drawerState.close() } } }, shape = RoundedCornerShape(50), colors = NavigationDrawerItemDefaults.colors(unselectedContainerColor = Color(0xFFFBBF24)))
                HorizontalDivider(color = Color(0xFF7F1D1D))
                var showTokenField by remember { mutableStateOf(false) }
                Surface(onClick = { showTokenField = !showTokenField }, shape = RoundedCornerShape(50), color = Color(0xFFFFFBF2), modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp)) {
                    Text(if (githubToken.isBlank()) "Configurer le token Sync" else "Token Sync configuré ✓", fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = Color(0xFF161616), modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp))
                }
                if (showTokenField) {
                    OutlinedTextField(value = githubToken, onValueChange = { githubToken = it.trim(); syncPrefs.edit().putString("github_actions_token", githubToken).apply() }, singleLine = true, textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = bodyFontFamily), label = { Text("Token GitHub (Actions)", fontFamily = bodyFontFamily) }, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().background(Color(0xFFFFFBF2), RoundedCornerShape(16.dp)).padding(horizontal = 4.dp, vertical = 4.dp))
                }
            }
        }
    }) {
        BoxWithConstraints(modifier = modifier.fillMaxSize().background(palette.screenGradient).statusBarsPadding().navigationBarsPadding()) {
            Column(modifier = Modifier.fillMaxSize().pointerInput(currentPage, swipeThresholdPx) { detectHorizontalDragGestures(onDragStart = { hDrag = 0f; vDrag = 0f; triggered = false }, onDragEnd = { hDrag = 0f; vDrag = 0f; triggered = false }, onDragCancel = { hDrag = 0f; vDrag = 0f; triggered = false }, onHorizontalDrag = { ch, amt -> hDrag += amt; vDrag += abs(ch.position.y - ch.previousPosition.y); if (!triggered && abs(hDrag) >= swipeThresholdPx && abs(hDrag) > abs(vDrag) * 1.15f) { triggered = true; navigatePageByOffset(if (hDrag < 0f) 1 else -1) } }) }.verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                StyledSurfaceCard(modifier = Modifier.fillMaxWidth(), border = BorderStroke(1.5.dp, palette.borderColor), solidColor = palette.cardBg, gradient = palette.cardGradient) {
                    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        HeaderAppAvatar(palette, onClick = { playClick(); coroutineScope.launch { drawerState.open() } })
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Cockpit suivie activités & biométrie", style = MaterialTheme.typography.titleMedium, fontFamily = titleFontFamily, fontWeight = FontWeight.Bold, color = Color(0xFFFFFBF2), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            SectionBadgePill(if (state.isLoading) "Synchronisation en cours..." else currentPage.menuLabel, if (state.isLoading) palette.accentAmber else palette.accentRed, bodyFontFamily)
                        }
                        var isSyncing by remember { mutableStateOf(false) }; var syncStatus by remember { mutableStateOf<String?>(null) }
                        val syncBg = when { isSyncing -> Color(0xFFFFF097); syncStatus == "OK" -> Color(0xFF2E7D32); syncStatus == "Erreur" -> Color(0xFFB71C1C); else -> Color(0xFFFFBF24) }
                        val syncFg = if (syncStatus == "OK" || syncStatus == "Erreur") Color.White else Color(0xFF1A1A1A)
                        Surface(onClick = { if (isSyncing) return@Surface; coroutineScope.launch { isSyncing = true; syncStatus = "Envoi..."; val okGarmin = triggerGitHubWorkflow("stefsav", "garmin-sync", "sync.yml", githubToken); val okCockpit = triggerGitHubWorkflow("stefsav", "CockpitGarminApp", "sync.yml", githubToken); if (okGarmin || okCockpit) { syncStatus = "1 min..."; delay(60_000L); triggerFullSync(force = true) }; syncStatus = when { okGarmin && okCockpit -> "OK"; okGarmin || okCockpit -> "Partiel"; else -> "Erreur" }; isSyncing = false } }, enabled = !isSyncing, shape = RoundedCornerShape(50), color = syncBg, border = BorderStroke(1.dp, palette.borderColor.copy(alpha = 0.35f)), modifier = Modifier.height(34.dp)) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) { Text(if (isSyncing) (syncStatus ?: "...") else (syncStatus ?: "Sync"), fontFamily = bodyFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = syncFg, maxLines = 1, softWrap = false) }
                        }
                        Box(modifier = Modifier.clip(RoundedCornerShape(50)).background(Color(0xFFFBBF24)).clickable { playClick(); coroutineScope.launch { drawerState.open() } }.padding(horizontal = 10.dp, vertical = 6.dp)) { Text("Menu", style = MaterialTheme.typography.labelSmall, fontFamily = titleFontFamily, fontWeight = FontWeight.ExtraBold, color = Color(0xFF141414)) }
                    }
                }
                when (currentPage) {
                    CockpitPage.PARAMETRES -> GitHubGarminSettingsSection(effectiveTokenStore, effectiveSecretsUpdater, Modifier.fillMaxWidth())
                    CockpitPage.REPAS -> MealsCockpitPage(
                        endpointUrl = endpointUrl,
                        weightKg = athleteWeightKg,
                        activeBurnedKcal = activeBurnedToday,
                        refMicro = refMicroCatalog,
                        templates = mealTemplates,
                        rawRootJson = rawRootJson,
                        activities = activities,
                        palette = palette,
                        titleFontFamily = titleFontFamily,
                        bodyFontFamily = bodyFontFamily,
                        playClick = playClick,
                        onSaved = { if (endpointUrl.isNotBlank()) viewModel.refresh(endpointUrl) },
                        selectedDateIso = sharedMealDateIso,
                        onSelectedDateChange = { sharedMealDateIso = it },
                        alcoholEntries = alcoholEntries,
                        onOpenAlcoholPage = { currentPageName = CockpitPage.ALCOOL.name },
                        onOpenHydrationPage = { currentPageName = CockpitPage.HYDRATATION.name }
                    )
                    CockpitPage.AGENDA -> AgendaPage(effectiveAgenda, rawRootJson, activities, palette, titleFontFamily, bodyFontFamily, Modifier.fillMaxWidth())
                    CockpitPage.FORME -> FormeDuJourPage(health, rawRootJson, palette, titleFontFamily, bodyFontFamily, Modifier.fillMaxWidth())
                    CockpitPage.CALENDRIER_REPAS -> MealCalendarPage(rawRootJson, refMicroCatalog, activities, athleteWeightKg, alcoholEntries, palette, titleFontFamily, bodyFontFamily, Modifier.fillMaxWidth())
                    CockpitPage.ALCOOL -> AlcoholPage(
                        selectedDateIso = sharedMealDateIso,
                        onSelectedDateChange = { sharedMealDateIso = it },
                        allEntries = alcoholEntries,
                        weightKg = athleteWeightKg,
                        palette = palette,
                        titleFontFamily = titleFontFamily,
                        bodyFontFamily = bodyFontFamily,
                        playClick = playClick,
                        onAdd = { addAlcohol(it) },
                        onRemoveLast = { removeLastAlcohol(it) }
                    )
                    CockpitPage.HYDRATATION -> HydrationPage(endpointUrl, todayIso, hydrationToday, activeBurnedToday, palette, titleFontFamily, bodyFontFamily, playClick) { if (endpointUrl.isNotBlank()) viewModel.refresh(endpointUrl) }
                    CockpitPage.JEUNE -> IntermittentFastingPage(palette, titleFontFamily, bodyFontFamily, playClick, { currentPageName = CockpitPage.CALENDRIER_JEUNE.name }, Modifier.fillMaxWidth())
                    CockpitPage.CALENDRIER_JEUNE -> FastingCalendarPage(fastingMonth, fastingMonthRecords, palette, titleFontFamily, bodyFontFamily, { fastingMonth = fastingMonth.minusMonths(1) }, { fastingMonth = fastingMonth.plusMonths(1) }, { day -> editingFastingDay = day; fastingHoursInput = fastingMonthRecords.firstOrNull { it.dayOfMonth == day }?.hours?.let { String.format(Locale.ROOT, "%.1f", it) } ?: "" }, { currentPageName = CockpitPage.JEUNE.name }, Modifier.fillMaxWidth())
                    CockpitPage.KM_ANNUELS -> AnnualVolumeStatsPage(selectedKmYear, runMonthlyKm, bikeMonthlyKm, hikeMonthlyKm, palette, titleFontFamily, bodyFontFamily, { currentPageName = CockpitPage.FETE_METEO.name }, activities.size, { selectedKmYear -= 1 }, { if (selectedKmYear < currentYear) selectedKmYear += 1 }, selectedKmYear < currentYear, Modifier.fillMaxWidth())
                    CockpitPage.RESERVE -> {
                        val microDuJour = microRows.firstOrNull { it.date == todayIso }
                        MicronutritionPage(palette, titleFontFamily, bodyFontFamily, Modifier.fillMaxWidth(), microRow = microDuJour, todayIso = todayIso)
                    }
                    else -> {
                        when {
                            state.isLoading && !hasAnyData -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { CircularProgressIndicator(color = Color(0xFFFBBF24)); Text("Récupération des données...", fontFamily = bodyFontFamily) }
                            !hasAnyData -> StyledSurfaceCard(modifier = Modifier.fillMaxWidth(), border = BorderStroke(1.5.dp, palette.borderColor), solidColor = palette.subCardBg, gradient = palette.subCardGradient) { Text("En attente de données", modifier = Modifier.padding(14.dp), fontFamily = bodyFontFamily, color = palette.textPrimary) }
                            else -> {
                                if (currentPage == CockpitPage.FETE_METEO) {
                                    FeteLuneMeteoPage(effectiveAgenda, effectiveWeatherLeft, effectiveWeatherRight, weeklyDays, palette, titleFontFamily, bodyFontFamily, { if (endpointUrl.isNotBlank()) viewModel.refresh(endpointUrl) }, Modifier.fillMaxWidth())
                                }
                                if (currentPage == CockpitPage.SANTE) {
                                    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        HealthHorizontalStrip(health, activities, rawRootJson, refMicroCatalog, palette, titleFontFamily, bodyFontFamily, Modifier.fillMaxWidth())
                                    }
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
                                if (visibleDisciplines.isNotEmpty()) ActivitiesStackColumn(visibleDisciplines, tracesByDiscipline, rawRootJson, palette, titleFontFamily, bodyFontFamily, Modifier.fillMaxWidth())
                            }
                        }
                    }
                }
                if (payload.summaryText.startsWith("Erreur")) Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF3B1A22))) { Text(payload.summaryText, modifier = Modifier.padding(12.dp), fontFamily = bodyFontFamily, color = Color(0xFFFECACA)) }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

// ---------- Page Fête, Lune & Météo ----------
@Composable private fun FeteLuneMeteoPage(agenda: AgendaContext, weatherLeft: WeatherLocationBlock, weatherRight: WeatherLocationBlock, weeklyDays: List<WeeklyDayWeather>, palette: CockpitPalette, titleFontFamily: FontFamily, bodyFontFamily: FontFamily, onCitySelected: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        DateHeureFeteCard(agenda.nameDay, palette, titleFontFamily, bodyFontFamily)
        VacancesCard(agenda.schoolHolidays, palette, titleFontFamily, bodyFontFamily)
        WeatherSplitRow(weatherLeft, weatherRight, weeklyDays, palette, titleFontFamily, bodyFontFamily, onCitySelected, Modifier.fillMaxWidth())
        MoonWeekCard(palette, titleFontFamily, bodyFontFamily)
    }
}
@Composable private fun DateHeureFeteCard(nameDay: String, palette: CockpitPalette, titleFontFamily: FontFamily, bodyFontFamily: FontFamily, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var histoire by remember(nameDay) { mutableStateOf("") }
    LaunchedEffect(nameDay) { if (nameDay.isNotBlank()) histoire = fetchSaintHistoire(context, nameDay) }
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) { while (true) { delay(60_000L - (System.currentTimeMillis() % 60_000L) + 250L); now = LocalDateTime.now() } }
    val dateText = remember(now.toLocalDate()) { now.format(DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.FRANCE)).replaceFirstChar { it.uppercase(Locale.FRANCE) } }
    StyledSurfaceCard(modifier = modifier.fillMaxWidth(), border = BorderStroke(1.5.dp, palette.borderColor), solidColor = palette.subCardBg, gradient = palette.subCardGradient) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            SectionBadgePill("DATE, HEURE & FÊTE", palette.accentBlue, titleFontFamily, Icons.Rounded.DateRange)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(dateText, style = MaterialTheme.typography.titleMedium, fontFamily = titleFontFamily, fontWeight = FontWeight.Bold, color = palette.textPrimary, modifier = Modifier.weight(1f))
                Text(now.format(DateTimeFormatter.ofPattern("HH:mm", Locale.FRANCE)), style = MaterialTheme.typography.headlineMedium, fontFamily = titleFontFamily, fontWeight = FontWeight.ExtraBold, color = palette.accentRed)
            }
            Text("Fête : ${nameDay.ifBlank { "Non renseignée" }}", style = MaterialTheme.typography.titleMedium, fontFamily = titleFontFamily, fontWeight = FontWeight.Bold, color = palette.textPrimary)
            if (histoire.isNotBlank()) Text(histoire, style = MaterialTheme.typography.bodySmall, fontFamily = bodyFontFamily, color = palette.textSecondary)
        }
    }
}
@Composable private fun MoonWeekCard(palette: CockpitPalette, titleFontFamily: FontFamily, bodyFontFamily: FontFamily, modifier: Modifier = Modifier) {
    val today = remember { LocalDate.now() }
    StyledSurfaceCard(modifier = modifier.fillMaxWidth(), border = BorderStroke(1.5.dp, palette.borderColor), solidColor = palette.subCardBg, gradient = palette.subCardGradient) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionBadgePill("LUNE • 5 JOURS", palette.accentPurple, titleFontFamily, Icons.Rounded.Star)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (offset in 0..4) {
                    val day = today.plusDays(offset.toLong()); val moon = computeMoonPhaseForDate(day)
                    StyledSurfaceCard(modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp), border = BorderStroke(if (offset == 0) 1.5.dp else 1.dp, if (offset == 0) Color(0xFFFBBF24) else palette.dividerColor), solidColor = palette.deepSubCardBg, gradient = palette.deepSubCardGradient) {
                        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp, horizontal = 2.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(day.format(DateTimeFormatter.ofPattern("EEE", Locale.FRANCE)).replace(".", "").replaceFirstChar { it.uppercase(Locale.FRANCE) }, fontSize = 12.sp, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.textPrimary, maxLines = 1)
                            Text(String.format(Locale.FRANCE, "%02d/%02d", day.dayOfMonth, day.monthValue), fontSize = 11.sp, fontFamily = bodyFontFamily, color = palette.textMuted, maxLines = 1)
                            Text(moon.emoji, fontSize = 26.sp)
                            Text("${moon.illuminationPct}%", fontSize = 12.sp, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.accentPurple, maxLines = 1)
                            Text(moon.label, fontSize = 10.sp, fontFamily = bodyFontFamily, color = palette.textSecondary, maxLines = 2, textAlign = TextAlign.Center)
                        }
                    }
                }
            }
        }
    }
}
@Composable private fun VacancesCard(holidays: String, palette: CockpitPalette, titleFontFamily: FontFamily, bodyFontFamily: FontFamily, modifier: Modifier = Modifier) {
    StyledSurfaceCard(modifier = modifier.fillMaxWidth(), border = BorderStroke(1.5.dp, palette.borderColor), solidColor = palette.subCardBg, gradient = palette.subCardGradient) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SectionBadgePill("VACANCES SCOLAIRES", palette.accentAmber, titleFontFamily, Icons.Rounded.DateRange)
            Text(holidays.ifBlank { "Hors période" }, style = MaterialTheme.typography.bodyMedium, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.textPrimary)
        }
    }
}
// Petit historique du saint : résumé Wikipédia FR, mis en cache par jour + nom
// pour ne pas refaire la requête à chaque ouverture. Échec = texte vide.
private suspend fun fetchSaintHistoire(context: Context, nameDay: String): String = withContext(Dispatchers.IO) {
    val cacheFile = File(context.filesDir, "saint_histoire_cache_v2.json")
    val todayStr = LocalDate.now().toString()
    runCatching {
        if (cacheFile.exists()) {
            val cached = JSONObject(cacheFile.readText())
            if (cached.optString("date") == todayStr && cached.optString("name") == nameDay) return@withContext cached.optString("text")
        }
    }
    val clean = nameDay.trim()
    val prenom = clean.removePrefix("Saint ").removePrefix("Sainte ").removePrefix("St ").removePrefix("Ste ")
        .substringBefore(",").substringBefore(" et ").trim().substringBefore(" ")
    if (prenom.isBlank()) return@withContext ""
    val candidates = when {
        clean.startsWith("Sainte") || clean.startsWith("Ste ") -> listOf("Sainte $prenom", prenom)
        clean.startsWith("Saint") || clean.startsWith("St ") -> listOf("Saint $prenom", prenom)
        else -> listOf("Saint $prenom", "Sainte $prenom", prenom)
    }
    var result = ""
    for (title in candidates) {
        val extract = runCatching {
            val encoded = URLEncoder.encode(title, "UTF-8")
            val url = "https://fr.wikipedia.org/w/api.php?action=query&prop=extracts&exintro=1&explaintext=1&redirects=1&format=json&titles=$encoded"
            val conn = (URL(url).openConnection() as HttpURLConnection).apply { requestMethod = "GET"; connectTimeout = 8000; readTimeout = 10000; setRequestProperty("User-Agent", "CockpitGarminApp/1.0 (Android)") }
            val text = conn.inputStream.bufferedReader().use { it.readText() }; conn.disconnect()
            val pages = JSONObject(text).optJSONObject("query")?.optJSONObject("pages") ?: return@runCatching ""
            val keys = pages.keys(); if (!keys.hasNext()) return@runCatching ""
            pages.optJSONObject(keys.next())?.optString("extract").orEmpty()
        }.getOrDefault("")
        val flat = extract.replace("\n", " ").replace(Regex("\\s+"), " ").trim()
        // Écarter pages d'homonymie et résumés sans rapport avec un saint
        val lower = flat.lowercase(Locale.FRANCE)
        if (flat.length < 40 || lower.contains("peut désigner") || lower.contains("peut faire référence") ||
            lower.contains("désigne de nombreux") || lower.contains("désigne plusieurs") ||
            lower.contains("désigne notamment") || lower.contains("homonymie")) continue
        if (!lower.contains("saint") && !lower.contains("sainte") && !lower.contains("martyr") && !lower.contains("évêque") && !lower.contains("abbé") && !lower.contains("religie")) continue
        // 2 à 3 phrases maximum
        val sentences = flat.split(Regex("(?<=[.!?])\\s+")).filter { it.isNotBlank() }
        result = sentences.take(3).joinToString(" ").take(420).trim()
        break
    }
    runCatching { cacheFile.writeText(JSONObject().put("date", todayStr).put("name", nameDay).put("text", result).toString()) }
    result
}

// ---------- Page Agenda : Objectifs + séances Campus de la semaine ----------
private data class CampusSeance(val date: LocalDate, val titre: String, val detail: String, val duree: String, val distance: String)
private fun parseCampusSeances(rawRootJson: JSONObject?): List<CampusSeance> {
    val arr = rawRootJson?.optJSONArray("Entrainements") ?: rawRootJson?.optJSONArray("entrainements") ?: return emptyList()
    fun normKey(k: String): String = Normalizer.normalize(k.lowercase(Locale.FRANCE).trim(), Normalizer.Form.NFD).replace("\\p{Mn}+".toRegex(), "").replace(Regex("[^a-z0-9]"), "")
    fun field(obj: JSONObject, vararg names: String): String {
        val keys = obj.keys(); val byNorm = mutableMapOf<String, String>()
        while (keys.hasNext()) { val k = keys.next(); byNorm[normKey(k)] = obj.opt(k)?.toString()?.trim().orEmpty() }
        for (n in names) { val v = byNorm[normKey(n)]; if (!v.isNullOrBlank() && v != "null") return v }
        return ""
    }
    return buildList {
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val date = parseFlexibleDateWithFrenchMonths(field(obj, "Date", "Jour", "date_seance"), LocalDate.now().year) ?: continue
            val titre = field(obj, "Titre", "Title", "Nom", "Seance", "Name", "Type").ifBlank { "Séance" }
            add(CampusSeance(date, titre, field(obj, "Detail", "Description", "Contenu", "Consignes"), field(obj, "Duree", "Duration", "Temps"), field(obj, "Distance", "Km", "Distance_km")))
        }
    }.sortedBy { it.date }
}
@Composable private fun AgendaPage(agenda: AgendaContext, rawRootJson: JSONObject?, activities: List<ActivityItem>, palette: CockpitPalette, titleFontFamily: FontFamily, bodyFontFamily: FontFamily, modifier: Modifier = Modifier) {
    val playClick = rememberCustomClickSound("clic_cockpit"); var goalIndex by rememberSaveable { mutableIntStateOf(0) }
    val safeGoal = agenda.goals.getOrNull(goalIndex.coerceIn(0, (agenda.goals.size - 1).coerceAtLeast(0)))
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ObjectifDetailBox(safeGoal, agenda.goals.size, goalIndex, { playClick(); if (agenda.goals.isNotEmpty()) goalIndex = (goalIndex + 1) % agenda.goals.size }, palette, titleFontFamily, bodyFontFamily, Modifier.fillMaxWidth())
        CampusWeekCard(rawRootJson, activities, palette, titleFontFamily, bodyFontFamily)
    }
}
@Composable private fun CampusWeekCard(rawRootJson: JSONObject?, activities: List<ActivityItem>, palette: CockpitPalette, titleFontFamily: FontFamily, bodyFontFamily: FontFamily, modifier: Modifier = Modifier) {
    val today = remember { LocalDate.now() }
    // Fenêtre glissante : aujourd'hui en haut, les 6 jours suivants en dessous.
    // Dès qu'un jour est passé, il disparaît et le suivant prend sa place.
    val monday = today
    val seances = remember(rawRootJson) { parseCampusSeances(rawRootJson) }
    val weekSeances = seances.filter { !it.date.isBefore(monday) && !it.date.isAfter(monday.plusDays(6)) }
    StyledSurfaceCard(modifier = modifier.fillMaxWidth(), border = BorderStroke(1.5.dp, palette.borderColor), solidColor = palette.subCardBg, gradient = palette.subCardGradient) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                SectionBadgePill("AGENDA CAMPUS • SEMAINE", palette.accentGreen, titleFontFamily, Icons.Rounded.PlayArrow)
                Text("${String.format(Locale.FRANCE, "%02d/%02d", monday.dayOfMonth, monday.monthValue)} → ${String.format(Locale.FRANCE, "%02d/%02d", monday.plusDays(6).dayOfMonth, monday.plusDays(6).monthValue)}", style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.textMuted)
            }
            if (seances.isEmpty()) {
                Text("Aucune séance Campus synchronisée — exporte tes séances de la semaine vers Garmin puis lance une synchro", style = MaterialTheme.typography.bodySmall, fontFamily = bodyFontFamily, color = palette.textSecondary)
            } else if (weekSeances.isEmpty()) {
                Text("Aucune séance Campus dans les 7 prochains jours — exporte tes séances vers Garmin puis lance une synchro", style = MaterialTheme.typography.bodySmall, fontFamily = bodyFontFamily, color = palette.textSecondary)
            } else {
                for (offset in 0..6) {
                    val day = monday.plusDays(offset.toLong())
                    val daySeances = weekSeances.filter { it.date == day }
                    val done = activities.any { disciplineGroupKey(it.eventType, it.title) == "course" && (parseFlexibleDateWithFrenchMonths(it.date, day.year) == day || isTodayDateLabel(it.date, day)) }
                    StyledSurfaceCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), border = BorderStroke(if (day == today) 1.5.dp else 1.dp, if (day == today) Color(0xFFFBBF24) else palette.dividerColor), solidColor = palette.deepSubCardBg, gradient = palette.deepSubCardGradient) {
                        Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(day.format(DateTimeFormatter.ofPattern("EEEE d MMM", Locale.FRANCE)).replaceFirstChar { it.uppercase(Locale.FRANCE) } + if (day == today) " • aujourd'hui" else "", style = MaterialTheme.typography.bodySmall, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                                if (daySeances.isNotEmpty() && done) Text("✅ Fait", style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.accentGreen)
                            }
                            if (daySeances.isEmpty()) Text("Repos", style = MaterialTheme.typography.bodySmall, fontFamily = bodyFontFamily, color = palette.textMuted)
                            else daySeances.forEach { seance ->
                                Text((if (done) "✅ " else "🏃 ") + seance.titre, style = MaterialTheme.typography.bodyMedium, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                                val meta = listOf(seance.detail, seance.duree, seance.distance).filter { it.isNotBlank() }.joinToString(" • ")
                                if (meta.isNotBlank()) Text(meta, style = MaterialTheme.typography.bodySmall, fontFamily = bodyFontFamily, color = palette.textSecondary)
                            }
                        }
                    }
                }
            }
        }
    }
}
@Composable private fun ObjectifDetailBox(goal: RaceGoal?, totalGoals: Int, goalIndex: Int, onNextGoal: () -> Unit, palette: CockpitPalette, titleFontFamily: FontFamily, bodyFontFamily: FontFamily, modifier: Modifier = Modifier) {
    StyledSurfaceCard(modifier = modifier, border = BorderStroke(1.5.dp, palette.borderColor), solidColor = palette.subCardBg, gradient = palette.subCardGradient) {
        Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) { SectionBadgePill("OBJECTIF", palette.accentBlue, titleFontFamily, Icons.Rounded.CheckCircle); if (totalGoals > 1) Box(modifier = Modifier.clip(RoundedCornerShape(50)).background(Color(0xFFFBBF24)).clickable(onClick = onNextGoal).padding(horizontal = 8.dp, vertical = 3.dp)) { Text("${goalIndex + 1}/$totalGoals →", style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = Color(0xFF141414)) } }
            if (goal != null) { Text(goal.title, style = MaterialTheme.typography.bodyMedium, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.textPrimary); val meta = listOfNotNull(goal.countdown.takeIf { it.isNotBlank() }, goal.dateTime.takeIf { it.isNotBlank() }, goal.location.takeIf { it.isNotBlank() }).joinToString(" • "); if (meta.isNotBlank()) Text(meta, style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, color = palette.textSecondary); if (goal.description.isNotBlank()) Text(goal.description, style = MaterialTheme.typography.bodySmall, fontFamily = bodyFontFamily, color = palette.textMuted) } else Text("Aucun objectif planifié", style = MaterialTheme.typography.bodySmall, fontFamily = bodyFontFamily, color = palette.textMuted)
        }
    }
}
@Composable private fun WeatherSplitRow(weatherLeft: WeatherLocationBlock, weatherRight: WeatherLocationBlock, weeklyDays: List<WeeklyDayWeather>, palette: CockpitPalette, titleFontFamily: FontFamily, bodyFontFamily: FontFamily, onCitySelected: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current; val playClick = rememberCustomClickSound("clic_cockpit"); val prefs = remember { context.getSharedPreferences("cockpit_prefs", Context.MODE_PRIVATE) }
    var showCityDialog by remember { mutableStateOf(false) }; var cityInput by remember { mutableStateOf(prefs.getString("selected_weather_city", "Grasse") ?: "Grasse") }
    if (showCityDialog) AlertDialog(onDismissRequest = { showCityDialog = false }, title = { Text("Ville du 2e bloc météo", fontFamily = bodyFontFamily) }, text = { OutlinedTextField(cityInput, { cityInput = it }, singleLine = true, textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = bodyFontFamily), label = { Text("Nom de la ville", fontFamily = bodyFontFamily) }) }, confirmButton = { TextButton(onClick = { playClick(); prefs.edit().putString("selected_weather_city", cityInput.trim().ifBlank { "Grasse" }).apply(); showCityDialog = false; onCitySelected() }) { Text("Valider") } }, dismissButton = { TextButton(onClick = { playClick(); showCityDialog = false }) { Text("Annuler") } })
    StyledSurfaceCard(modifier = modifier.fillMaxWidth(), border = BorderStroke(1.5.dp, palette.borderColor), solidColor = palette.cardBg, gradient = palette.cardGradient) {
        Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            TwoMeteoCard(weatherLeft, weatherRight, palette, titleFontFamily, bodyFontFamily, { playClick(); showCityDialog = true })
            MeteoSemaineCard(weatherLeft.city.ifBlank { "POSITION" }, weeklyDays, palette, titleFontFamily, bodyFontFamily, Modifier.fillMaxWidth())
        }
    }
}
@Composable private fun TwoMeteoCard(weatherLeft: WeatherLocationBlock, weatherRight: WeatherLocationBlock, palette: CockpitPalette, titleFontFamily: FontFamily, bodyFontFamily: FontFamily, onEditCity2: () -> Unit, modifier: Modifier = Modifier) {
    StyledSurfaceCard(modifier = modifier, border = BorderStroke(1.5.dp, palette.borderColor), solidColor = palette.subCardBg, gradient = palette.subCardGradient) {
        Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) { SectionBadgePill("2 MÉTÉO", palette.accentBlue, titleFontFamily, Icons.Rounded.Info); Box(modifier = Modifier.clip(RoundedCornerShape(50)).background(palette.deepSubCardBg).clickable(onClick = onEditCity2).padding(horizontal = 8.dp, vertical = 3.dp)) { Text("Ville 2", style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.textPrimary) } }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { WeatherMiniColumn(weatherLeft, palette.accentBlue, palette, bodyFontFamily, Modifier.weight(1f)); WeatherMiniColumn(weatherRight, palette.accentGreen, palette, bodyFontFamily, Modifier.weight(1f)) }
        }
    }
}
@Composable private fun WeatherMiniColumn(block: WeatherLocationBlock, titleColor: Color, palette: CockpitPalette, bodyFontFamily: FontFamily, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(block.city, style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = titleColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (block.slots.isEmpty()) Text("En attente", style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, color = palette.textMuted)
        else Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { for (slot in block.slots.take(2)) StyledSurfaceCard(modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, palette.dividerColor), solidColor = palette.deepSubCardBg, gradient = palette.deepSubCardGradient) { Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp, horizontal = 3.dp), horizontalAlignment = Alignment.CenterHorizontally) { Text(slot.hour, style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, color = palette.textSecondary); Text(slot.condition.ifBlank { "🌤️" }, fontSize = 18.sp); Text(slot.tempC, style = MaterialTheme.typography.labelLarge, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.accentRed); if (slot.rainPct.isNotBlank()) Text(slot.rainPct, fontSize = 10.sp, fontFamily = bodyFontFamily, color = palette.textSecondary) } } }
    }
}
@Composable private fun MeteoSemaineCard(locationLabel: String, days: List<WeeklyDayWeather>, palette: CockpitPalette, titleFontFamily: FontFamily, bodyFontFamily: FontFamily, modifier: Modifier = Modifier) {
    StyledSurfaceCard(modifier = modifier, border = BorderStroke(1.5.dp, palette.borderColor), solidColor = palette.subCardBg, gradient = palette.subCardGradient) {
        Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { SectionBadgePill("MÉTÉO SEMAINE • $locationLabel", palette.accentBlue, titleFontFamily); Text("7 j", style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.textMuted) }
            if (days.isEmpty()) Text("Chargement des prévisions sur 7 jours...", style = MaterialTheme.typography.bodySmall, fontFamily = bodyFontFamily, color = palette.textMuted)
            else Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { for (day in days.take(7)) StyledSurfaceCard(modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, palette.dividerColor), solidColor = palette.deepSubCardBg, gradient = palette.deepSubCardGradient) { Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp, horizontal = 2.dp), horizontalAlignment = Alignment.CenterHorizontally) { Text(day.dayShort, style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.textPrimary); Text(day.icon, fontSize = 16.sp); Text("${day.maxTemp}/${day.minTemp}", fontSize = 10.sp, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.accentRed) } } }
        }
    }
}
// ---------- Forme du jour ----------
private data class FormeIndicateur(val label: String, val detail: String, val points: Double, val poids: Double)
// Points progressifs : interpolation linéaire entre des ancres (valeur -> points),
// pour éviter les paliers qui donnaient 45 pts d'office même en mauvaise forme.
private fun pointsProgressifs(x: Double, vararg ancres: Pair<Double, Double>): Double {
    if (x <= ancres.first().first) return ancres.first().second
    if (x >= ancres.last().first) return ancres.last().second
    for (i in 1 until ancres.size) {
        val (x1, y1) = ancres[i - 1]
        val (x2, y2) = ancres[i]
        if (x <= x2) return y1 + (y2 - y1) * (x - x1) / (x2 - x1)
    }
    return ancres.last().second
}
private fun moyenneRecenteSante(rawRootJson: JSONObject?, cle: String, exclureDernier: Boolean = true): Double? {
    val arr = rawRootJson?.optJSONArray("sante") ?: rawRootJson?.optJSONArray("Sante") ?: return null
    val valeurs = mutableListOf<Double>()
    for (i in 0 until arr.length()) { val o = arr.optJSONObject(i) ?: continue; parseNumberFrench(o.optString(cle))?.let { if (it > 0) valeurs.add(it) } }
    val retenues = (if (exclureDernier && valeurs.size > 1) valeurs.dropLast(1) else valeurs).takeLast(14)
    return if (retenues.size >= 3) retenues.average() else null
}
@Composable private fun FormeDuJourCard(health: HealthSnapshot, rawRootJson: JSONObject?, palette: CockpitPalette, titleFontFamily: FontFamily, bodyFontFamily: FontFamily, modifier: Modifier = Modifier) {
    // Alcool de la veille (journal local Cockpit) : verres de la veille a
    // partir de midi + ceux d'apres minuit jusqu'a 5 h. Penalite progressive
    // en points, moderee car sommeil/VFC/FC portent deja une partie de l'effet.
    val context = LocalContext.current
    val alcoolVeille = remember(context) {
        val entries = loadAlcoholEntries(context)
        val now = LocalDateTime.now()
        val debut = now.toLocalDate().minusDays(1).atTime(12, 0)
        val fin = now.toLocalDate().atTime(5, 0)
        val zone = ZoneId.systemDefault()
        val debutMs = debut.atZone(zone).toInstant().toEpochMilli()
        val finMs = fin.atZone(zone).toInstant().toEpochMilli()
        val veille = entries.filter { it.timestampMs in debutMs..finMs }
        val grammes = veille.sumOf { alcoholDrinkByKey(it.drinkKey)?.alcoholGrams ?: 0.0 }
        val penalite = pointsProgressifs(grammes, 0.0 to 0.0, 12.0 to 3.0, 24.0 to 6.0, 36.0 to 10.0, 48.0 to 14.0, 60.0 to 18.0, 84.0 to 25.0, 120.0 to 32.0)
        Triple(veille.size, grammes, penalite)
    }
    val indicateurs = remember(health, rawRootJson) {
        buildList {
            val scoreSommeil = parseNumberFrench(health.sleepScore)?.takeIf { it > 0 }
            val heuresSommeil = parseNumberFrench(health.sleepHours)?.takeIf { it > 0 }
            if (scoreSommeil != null || heuresSommeil != null) {
                val points = scoreSommeil?.coerceIn(0.0, 100.0) ?: pointsProgressifs(heuresSommeil!!, 4.0 to 10.0, 5.0 to 25.0, 5.5 to 40.0, 6.0 to 55.0, 6.5 to 70.0, 7.0 to 85.0, 7.5 to 100.0)
                val detail = listOfNotNull(heuresSommeil?.let { formatSleepHoursMinutes(health.sleepHours) }, scoreSommeil?.let { "score ${it.roundToInt()}" }).joinToString(" • ")
                add(FormeIndicateur("Sommeil", detail, points, 0.30))
            }
            val vfc = parseNumberFrench(health.hrvMs)?.takeIf { it > 0 }
            val vfcMoy = moyenneRecenteSante(rawRootJson, "VFC_ms")
            if (vfc != null && vfcMoy != null) {
                val ratio = vfc / vfcMoy
                val points = pointsProgressifs(ratio, 0.70 to 5.0, 0.75 to 15.0, 0.80 to 25.0, 0.85 to 35.0, 0.90 to 50.0, 0.95 to 65.0, 1.0 to 80.0, 1.05 to 95.0, 1.10 to 100.0)
                add(FormeIndicateur("VFC", "${vfc.roundToInt()} ms (moy. ${vfcMoy.roundToInt()})", points, 0.25))
            } else if (vfc != null && health.hrvStatus.isNotBlank()) {
                val statut = health.hrvStatus.lowercase(Locale.FRANCE)
                val points = when { statut.contains("balanced") || statut.contains("équilibr") || statut.contains("equilibr") -> 85.0; statut.contains("unbalanced") || statut.contains("déséquilibr") || statut.contains("desequilibr") -> 45.0; statut.contains("low") || statut.contains("bas") -> 25.0; else -> 60.0 }
                add(FormeIndicateur("VFC", "${vfc.roundToInt()} ms • ${health.hrvStatus}", points, 0.25))
            }
            val fc = parseNumberFrench(health.restingHrBpm)?.takeIf { it > 0 }
            val fcMoy = moyenneRecenteSante(rawRootJson, "FC_repos_bpm")
            if (fc != null && fcMoy != null) {
                val ecart = fc - fcMoy
                val points = pointsProgressifs(ecart, -4.0 to 100.0, -2.0 to 95.0, 0.0 to 85.0, 2.0 to 65.0, 4.0 to 45.0, 6.0 to 25.0, 8.0 to 10.0, 10.0 to 5.0)
                add(FormeIndicateur("FC repos", "${fc.roundToInt()} bpm (moy. ${fcMoy.roundToInt()})", points, 0.15))
            }
            val batterie = parseNumberFrench(health.bodyBattery)?.takeIf { it > 0 }
            if (batterie != null) add(FormeIndicateur("Body Battery", "${batterie.roundToInt()}", batterie.coerceIn(0.0, 100.0), 0.20))
            val stress = parseNumberFrench(health.stress)?.takeIf { it > 0 }
            if (stress != null) add(FormeIndicateur("Stress", "${stress.roundToInt()}", pointsProgressifs(stress, 10.0 to 95.0, 20.0 to 90.0, 35.0 to 65.0, 50.0 to 40.0, 65.0 to 20.0, 80.0 to 5.0), 0.10))
        }
    }
    if (indicateurs.isEmpty()) {
        StyledSurfaceCard(modifier = modifier, border = BorderStroke(1.5.dp, palette.borderColor), solidColor = palette.subCardBg, gradient = palette.subCardGradient) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionBadgePill("FORME DU JOUR", palette.accentGreen, titleFontFamily, Icons.Rounded.Favorite)
                Text("Pas encore de données de forme : lance une synchro après le réveil pour récupérer sommeil, VFC et Body Battery.", style = MaterialTheme.typography.bodyMedium, fontFamily = bodyFontFamily, color = palette.textSecondary)
            }
        }
        return
    }
    val scoreBrut = indicateurs.sumOf { it.points * it.poids } / indicateurs.sumOf { it.poids }
    val score = (scoreBrut - alcoolVeille.third).coerceAtLeast(0.0).roundToInt()
    val (verdict, couleur) = when { score >= 75 -> "Prêt pour l'intensité" to Color(0xFF16A34A); score >= 55 -> "Endurance facile conseillée" to Color(0xFFF59E0B); else -> "Récupération conseillée" to Color(0xFFDC2626) }
    StyledSurfaceCard(modifier = modifier, border = BorderStroke(1.5.dp, palette.borderColor), solidColor = palette.subCardBg, gradient = palette.subCardGradient) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionBadgePill("FORME DU JOUR", couleur, titleFontFamily, Icons.Rounded.Favorite)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(verdict, style = MaterialTheme.typography.titleLarge, fontFamily = titleFontFamily, fontWeight = FontWeight.Bold, color = palette.textPrimary, modifier = Modifier.weight(1f))
                Text("$score/100", style = MaterialTheme.typography.headlineMedium, fontFamily = titleFontFamily, fontWeight = FontWeight.Bold, color = couleur)
            }
            indicateurs.forEach { ind ->
                val c = when { ind.points >= 75 -> Color(0xFF16A34A); ind.points >= 55 -> Color(0xFFF59E0B); else -> Color(0xFFDC2626) }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("● ${ind.label}", style = MaterialTheme.typography.bodyMedium, fontFamily = bodyFontFamily, color = c, modifier = Modifier.weight(1f))
                    Text(ind.detail, style = MaterialTheme.typography.bodyMedium, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                }
            }
            if (alcoolVeille.first > 0) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("● 🍷 Alcool veille", style = MaterialTheme.typography.bodyMedium, fontFamily = bodyFontFamily, color = if (alcoolVeille.third >= 10.0) Color(0xFFDC2626) else Color(0xFFF59E0B), modifier = Modifier.weight(1f))
                    Text("${alcoolVeille.first} verre${if (alcoolVeille.first > 1) "s" else ""} • ${alcoolVeille.second.roundToInt()} g • −${alcoolVeille.third.roundToInt()} pts", style = MaterialTheme.typography.bodyMedium, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                }
            }
            // Personnage selon le niveau de forme : seuils 75 / 60 / 45
            // (recalibrés le 01/01/2027 : sous 45, repos conseillé).
            val (personnageRes, personnageDesc) = when {
                score >= 75 -> R.drawable.forme_pleine to "Personnage en pleine forme, batterie à 100 %"
                score >= 60 -> R.drawable.forme_moyenne to "Personnage en forme mais pas trop, batterie à 60 %"
                score >= 45 -> R.drawable.forme_legere to "Personnage fatigué, que du léger, batterie à 25 %"
                else -> R.drawable.forme_repos to "Personnage au repos, batterie vide"
            }
            Image(
                painter = painterResource(personnageRes),
                contentDescription = personnageDesc,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxWidth().height(340.dp).clip(RoundedCornerShape(16.dp)).background(Color.White)
            )
        }
    }
}
@Composable private fun FormeDuJourPage(health: HealthSnapshot, rawRootJson: JSONObject?, palette: CockpitPalette, titleFontFamily: FontFamily, bodyFontFamily: FontFamily, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        FormeDuJourCard(health, rawRootJson, palette, titleFontFamily, bodyFontFamily, Modifier.fillMaxWidth())
        Text("Verdict surtout fiable après une synchro du matin : la Body Battery baisse au fil de la journée.", style = MaterialTheme.typography.bodySmall, fontFamily = bodyFontFamily, color = palette.textMuted)
    }
}
@Composable private fun HealthHorizontalStrip(health: HealthSnapshot, activities: List<ActivityItem>, rawRootJson: JSONObject?, refMicroCatalog: Map<String, RefMicroCatalogEntry>, palette: CockpitPalette, titleFontFamily: FontFamily, bodyFontFamily: FontFamily, modifier: Modifier = Modifier) {
    val context = LocalContext.current; val fastingState = remember(context) { loadFastingState(context) }; val todayFastingLabel = remember(fastingState) { computeTodayFastingSummary(fastingState, System.currentTimeMillis()) }; val todayShortDate = remember { val now = LocalDate.now(); String.format(Locale.FRANCE, "%02d/%02d", now.dayOfMonth, now.monthValue) }
    val todayIso = remember { LocalDate.now().toString() }
    val todayMeals = remember(rawRootJson, refMicroCatalog) { parseMealMonthTotals(rawRootJson, refMicroCatalog)[LocalDate.now()] }
    val todayIntakeKcal = todayMeals?.kcal?.roundToInt() ?: 0
    val todayHydrationMl = remember(rawRootJson) { val arr = rawRootJson?.optJSONArray("Hydratation_Log"); var sum = 0; if (arr != null) for (i in 0 until arr.length()) { val o = arr.optJSONObject(i) ?: continue; if (o.optString("Date").take(10) == todayIso) sum += o.optInt("Ml", 0) }; sum }
    val groups = listOf(
        HealthBlockGroup("sleep", "SOMMEIL", palette.accentPurple, Icons.Rounded.Refresh, buildList { if (health.sleepHours.isNotBlank()) add(HealthMetricEntry("Sommeil", formatSleepHoursMinutes(health.sleepHours), health.sleepDate)); if (health.hrvMs.isNotBlank()) add(HealthMetricEntry("VFC", "${health.hrvMs} ms", health.hrvDate)); if (health.bodyBattery.isNotBlank()) add(HealthMetricEntry("Body Battery", health.bodyBattery, health.bodyBatteryDate)); if (health.stress.isNotBlank()) add(HealthMetricEntry("Stress", health.stress, health.stressDate)) }),
        HealthBlockGroup("cardio", "CARDIO", palette.accentRed, Icons.Rounded.Favorite, buildList { if (health.restingHrBpm.isNotBlank()) add(HealthMetricEntry("FC repos", "${health.restingHrBpm} bpm", health.restingHrDate)); if (health.bloodPressure.isNotBlank()) add(HealthMetricEntry("Tension", health.bloodPressure, health.bloodPressureDate)); if (health.spo2Pct.isNotBlank()) add(HealthMetricEntry("SpO2", "${health.spo2Pct} %", health.spo2Date)) }),
        HealthBlockGroup("activities", "ACTIVITÉS", palette.accentAmber, Icons.Rounded.PlayArrow, buildList { if (health.steps.isNotBlank()) add(HealthMetricEntry("Pas", health.steps, health.stepsDate)); if (health.caloriesKcal.isNotBlank()) add(HealthMetricEntry("Dépense", "${health.caloriesKcal} kcal", health.caloriesDate)); if (todayHydrationMl > 0) add(HealthMetricEntry("Hydratation", String.format(Locale.FRANCE, "%.2f L", todayHydrationMl / 1000.0), todayShortDate)) else if (health.hydrationL.isNotBlank()) add(HealthMetricEntry("Hydratation", "${health.hydrationL} L", health.hydrationDate)) }),
        HealthBlockGroup("performance", "PERFORMANCE", palette.accentBlue, Icons.Rounded.Star, buildList { if (health.vo2Max.isNotBlank()) add(HealthMetricEntry("VO2 max", health.vo2Max, health.vo2MaxDate)); if (health.enduranceScore.isNotBlank()) add(HealthMetricEntry("Endurance", health.enduranceScore, health.enduranceScoreDate)); if (health.fitnessAge.isNotBlank()) add(HealthMetricEntry("Âge physique", "${health.fitnessAge} ans", health.fitnessAgeDate)) }),
        HealthBlockGroup("nutrition", "COMPOSITION & NUTRITION", palette.accentGreen, Icons.Rounded.CheckCircle, buildList { if (health.weightKg.isNotBlank()) add(HealthMetricEntry("Poids", "${health.weightKg} kg", health.weightDate)); add(HealthMetricEntry("Apports repas", "$todayIntakeKcal kcal", todayShortDate)); val activeToday = activities.filter { isTodayDateLabel(it.date, LocalDate.now()) }.sumOf { parseNumberFrench(it.caloriesKcal) ?: 0.0 }.roundToInt(); val cible = GARMIN_BASE_CALORIES_KCAL + activeToday; val delta = todayIntakeKcal - cible; add(HealthMetricEntry("Écart cible", "${if (delta > 0) "+" else ""}$delta kcal (cible $cible)", todayShortDate)); add(HealthMetricEntry("Jeûne du jour", todayFastingLabel, todayShortDate)); listOf("Petit-déjeuner", "Déjeuner", "En-cas", "Dîner").forEach { label -> add(HealthMetricEntry(label, "${todayMeals?.repas?.get(label)?.kcal?.roundToInt() ?: 0}", isMealRow = true)) } })
    ).filter { it.items.isNotEmpty() }
    StyledSurfaceCard(modifier = modifier, border = BorderStroke(1.5.dp, palette.borderColor), solidColor = palette.cardBg, gradient = palette.cardGradient) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            groups.forEach { g -> StyledSurfaceCard(modifier = Modifier.fillMaxWidth(), border = BorderStroke(1.5.dp, palette.borderColor), solidColor = palette.subCardBg, gradient = palette.subCardGradient) { Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { SectionBadgePill(g.title, g.accentColor, titleFontFamily, g.icon); g.items.forEachIndexed { i, e -> if (i > 0) HorizontalDivider(color = palette.dividerColor); Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text(e.label, style = MaterialTheme.typography.bodySmall, fontFamily = bodyFontFamily, color = palette.textSecondary, modifier = Modifier.weight(1f)); Text(e.value, style = MaterialTheme.typography.bodySmall, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.textPrimary) } } } } }
        }
    }
}
private fun isStrengthDiscipline(key: String, title: String): Boolean = "${key.lowercase(Locale.FRANCE)} ${title.lowercase(Locale.FRANCE)}".let { it.contains("strength") || it.contains("muscu") || it.contains("renfo") }
@Composable private fun ActivitiesStackColumn(disciplines: List<DisciplineSummary>, tracesByDiscipline: Map<String, DisciplineTraceData>, rawRootJson: JSONObject?, palette: CockpitPalette, titleFontFamily: FontFamily, bodyFontFamily: FontFamily, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        for (disc in disciplines) {
            val traceGroup = disciplineGroupKey(disc.key, disc.title); val routeColor = when (traceGroup) { "course" -> palette.accentBlue; "velo" -> palette.accentGreen; "randonnee" -> palette.accentAmber; else -> palette.accentBlue }; val trace = traceGroup?.let { tracesByDiscipline[it] }
            StyledSurfaceCard(modifier = Modifier.fillMaxWidth(), border = BorderStroke(1.5.dp, palette.borderColor), solidColor = palette.cardBg, gradient = palette.cardGradient) {
                Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StyledSurfaceCard(modifier = Modifier.fillMaxWidth(), border = BorderStroke(1.5.dp, palette.borderColor), solidColor = palette.subCardBg, gradient = palette.subCardGradient) { Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) { Column(modifier = Modifier.weight(1f)) { Text(disc.title, style = MaterialTheme.typography.titleMedium, fontFamily = titleFontFamily, fontWeight = FontWeight.Bold, color = palette.textPrimary); if (disc.badgeValue.isNotBlank()) Text(disc.badgeValue, style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, color = palette.accentAmber) }; DisciplineCircleBadge(disc.key, disc.title, palette) } }
                    disc.latestActivity?.let { latest -> StyledSurfaceCard(modifier = Modifier.fillMaxWidth(), border = BorderStroke(1.5.dp, palette.borderColor), solidColor = palette.subCardBg, gradient = palette.subCardGradient) { Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { SectionBadgePill("Dernière Activité", palette.accentBlue, titleFontFamily); Text(latest.title, style = MaterialTheme.typography.bodyMedium, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.textPrimary); val parts = buildList { latest.date.trim().takeIf { it.isNotBlank() }?.let(::add); latest.distanceKm.trim().takeIf { it.isNotBlank() && it != "0,00" }?.let { add("$it km") }; latest.durationSec.trim().takeIf { it.isNotBlank() }?.let(::add); latest.elevationGainM.trim().takeIf { it.isNotBlank() && it != "0" }?.let { add("D+ $it m") }; latest.caloriesKcal.trim().takeIf { it.isNotBlank() && it != "0" }?.let { add("$it kcal") } }; if (parts.isNotEmpty()) Text(parts.joinToString(" • "), style = MaterialTheme.typography.bodySmall, fontFamily = bodyFontFamily, color = palette.textSecondary); if (trace != null && trace.points.size >= 2) TraceMapCard(trace, routeColor, palette, bodyFontFamily); if (isStrengthDiscipline(disc.key, disc.title)) MuscleMapCard(rawRootJson, palette, titleFontFamily, bodyFontFamily, Modifier.fillMaxWidth()) } } }
                    val rows = listOf(disc.monthTotal, disc.weekTotal, disc.yearTotal, disc.allTimeTotal).filter { it.label.isNotBlank() || it.primaryValue.isNotBlank() }
                    StyledSurfaceCard(modifier = Modifier.fillMaxWidth(), border = BorderStroke(1.5.dp, palette.borderColor), solidColor = palette.subCardBg, gradient = palette.subCardGradient) { Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { SectionBadgePill("Suivi par période", palette.accentBlue, titleFontFamily); rows.forEachIndexed { idx, t -> if (idx > 0) HorizontalDivider(color = palette.dividerColor); Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text(t.label, style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, color = palette.textSecondary); Text("${t.secondaryValue} ${t.primaryValue}".trim(), style = MaterialTheme.typography.bodySmall, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.textPrimary) } } } }
                }
            }
        }
    }
}
private suspend fun upsertRefMicroToAppsScript(endpointUrl: String, item: Map<String, Any?>): Pair<Boolean, String> = withContext(Dispatchers.IO) {
    if (endpointUrl.isBlank()) return@withContext false to "URL /exec manquante"
    try {
        val bodyJson = JSONObject().apply {
            put("action", "ref_micro_upsert")
            put("item", JSONObject().apply {
                item.forEach { (k, v) -> put(k, v ?: JSONObject.NULL) }
            })
        }.toString()
        val conn = (URL(endpointUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            instanceFollowRedirects = true
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("Content-Type", "text/plain; charset=UTF-8")
            doOutput = true
            outputStream.use { it.write(bodyJson.toByteArray(Charsets.UTF_8)) }
        }
        val code = conn.responseCode
        val respText = runCatching {
            (if (code in 200..299) conn.inputStream else conn.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
        }.getOrDefault("")
        conn.disconnect()
        if (code !in 200..299) return@withContext false to "HTTP $code"
        val parsed = runCatching { JSONObject(respText) }.getOrNull()
        val isOk = parsed != null && (
            parsed.optBoolean("ok", false) ||
                parsed.optString("status").equals("ok", ignoreCase = true)
            )
        if (isOk) {
            val act = parsed.optString("action", "")
            val cle = parsed.optString("cle", item["Cle"]?.toString().orEmpty())
            when (act) {
                "updated" -> true to "Mis à jour : $cle"
                "saved" -> true to "Enregistré : $cle"
                else -> true to if (cle.isNotBlank()) "Enregistré : $cle" else "OK"
            }
        } else {
            false to (parsed?.optString("error")?.ifBlank { null } ?: "Réponse invalide : $respText")
        }
    } catch (e: Exception) {
        false to (e.message ?: "Erreur réseau")
    }
}
private suspend fun triggerGitHubWorkflow(
    owner: String,
    repo: String,
    workflowFile: String,
    token: String
): Boolean = withContext(Dispatchers.IO) {
    if (token.isBlank()) return@withContext false
    try {
        val conn = (URL("https://api.github.com/repos/$owner/$repo/actions/workflows/$workflowFile/dispatches")
            .openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("Authorization", "Bearer $token")
            setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
            setRequestProperty("Content-Type", "application/json")
            doOutput = true
            outputStream.use { it.write("""{"ref":"main"}""".toByteArray(Charsets.UTF_8)) }
        }
        val code = conn.responseCode
        conn.disconnect()
        code == 204
    } catch (_: Exception) {
        false
    }
}


private fun muscleLayerSuffix(raw: String): String? {
    val s = slugifyKey(raw)
    return when {
        s.contains("pector") || s.contains("chest") -> "pectoraux"
        s.contains("dors") || s.contains("back") || s.contains("lat") -> "dorsaux"
        s.contains("delto") || s.contains("epaule") || s.contains("shoulder") -> "deltoides"
        s.contains("biceps") -> "biceps"
        s.contains("triceps") -> "triceps"
        s.contains("avant bras") || s.contains("forearm") -> "avant_bras"
        s.contains("abdo") || s.contains("abs") || s.contains("core") -> "abdominaux"
        s.contains("oblique") -> "obliques"
        s.contains("lombaire") || s.contains("lower back") -> "lombaires"
        s.contains("trapeze") || s.contains("trap") -> "trapezes"
        s.contains("fessier") || s.contains("glute") -> "fessiers"
        s.contains("quadriceps") || s.contains("quad") -> "quadriceps"
        s.contains("ischio") || s.contains("hamstring") -> "ischios"
        s.contains("mollet") || s.contains("calf") || s.contains("calves") -> "mollets"
        else -> null
    }
}

@Composable
private fun MuscleMapCard(root: JSONObject?, palette: CockpitPalette, titleFontFamily: FontFamily, bodyFontFamily: FontFamily, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val session = remember(root) {
        val arr = root?.optJSONArray("Muscu") ?: return@remember null
        var best: JSONObject? = null
        var bestKey = ""
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val key = obj.optString("Date").take(10) + " " + obj.optString("Heure")
            if (key >= bestKey) { bestKey = key; best = obj }
        }
        best
    }
    fun layers(field: String): List<String> {
        val raw = session?.optString(field).orEmpty()
        return raw.split(",", ";", "/", "|", "+").mapNotNull { muscleLayerSuffix(it.trim()) }.distinct()
    }
    val primary = remember(session) { layers("Muscles_principaux") }
    val secondary = remember(session) { layers("Muscles_secondaires").filter { it !in primary } }
    fun resId(name: String): Int = context.resources.getIdentifier(name, "drawable", context.packageName)
    StyledSurfaceCard(modifier = modifier, border = BorderStroke(1.5.dp, palette.borderColor), solidColor = palette.subCardBg, gradient = palette.subCardGradient) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionBadgePill("CARTE MUSCULAIRE", palette.accentRed, titleFontFamily)
            if (session == null) {
                Text("Aucune séance de musculation synchronisée", style = MaterialTheme.typography.bodySmall, fontFamily = bodyFontFamily, color = palette.textMuted)
            } else {
                Box(modifier = Modifier.fillMaxWidth().aspectRatio(1f)) {
                    val baseId = resId("carte_musculaire_base")
                    if (baseId != 0) Image(painterResource(baseId), "Carte musculaire", contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
                    secondary.forEach { suffix ->
                        val id = resId("calque_sec_$suffix")
                        if (id != 0) Image(painterResource(id), null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
                    }
                    primary.forEach { suffix ->
                        val id = resId("calque_pri_$suffix")
                        if (id != 0) Image(painterResource(id), null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
                    }
                }
                if (primary.isEmpty() && secondary.isEmpty()) {
                    Text("Muscles non renseignés pour cette séance", style = MaterialTheme.typography.bodySmall, fontFamily = bodyFontFamily, color = palette.textMuted)
                } else {
                    if (primary.isNotEmpty()) Text("Principaux : " + primary.joinToString(", ") { it.replace("_", " ") }, style = MaterialTheme.typography.bodySmall, fontFamily = bodyFontFamily, color = palette.textPrimary)
                    if (secondary.isNotEmpty()) Text("Secondaires : " + secondary.joinToString(", ") { it.replace("_", " ") }, style = MaterialTheme.typography.bodySmall, fontFamily = bodyFontFamily, color = palette.textSecondary)
                }
            }
        }
    }
}

private data class MealDayTotals(val kcal: Double, val carbs: Double, val protein: Double, val fat: Double, val repas: Map<String, QuadMacros>)

private fun parseMealMonthTotals(root: JSONObject?, refMicro: Map<String, RefMicroCatalogEntry>): Map<LocalDate, MealDayTotals> {
    val arr = root?.optJSONArray("repasLog") ?: root?.optJSONArray("Repas_Log") ?: return emptyMap()
    val byDay = mutableMapOf<LocalDate, MutableMap<String, QuadMacros>>()
    for (i in 0 until arr.length()) {
        val obj = arr.optJSONObject(i) ?: continue
        val date = parseFlexibleLocalDate(obj.optString("Date", obj.optString("date"))) ?: continue
        val repas = obj.optString("Repas", obj.optString("repas", "Déjeuner")).trim().ifBlank { "Déjeuner" }
        val cle = obj.optString("Cle", obj.optString("cle")).trim().lowercase(Locale.FRANCE)
        val g = obj.optDoubleFlexible("Grammes", "grammes")
        if (cle.isEmpty() || g <= 0.0) continue
        val ref = refMicro[cle] ?: refMicro[slugifyKey(cle)] ?: continue
        val ratio = g / 100.0
        val meals = byDay.getOrPut(date) { mutableMapOf() }
        val cur = meals[repas] ?: QuadMacros(0.0, 0.0, 0.0, 0.0)
        meals[repas] = QuadMacros(cur.kcal + ref.kcal100 * ratio, cur.carbs + ref.carbs100 * ratio, cur.protein + ref.protein100 * ratio, cur.fat + ref.fat100 * ratio)
    }
    return byDay.mapValues { (_, meals) ->
        MealDayTotals(meals.values.sumOf { it.kcal }, meals.values.sumOf { it.carbs }, meals.values.sumOf { it.protein }, meals.values.sumOf { it.fat }, meals)
    }
}

@Composable
private fun MealCalendarPage(root: JSONObject?, refMicro: Map<String, RefMicroCatalogEntry>, activities: List<ActivityItem>, weightKg: Double, alcoholEntries: List<AlcoholEntry>, palette: CockpitPalette, titleFontFamily: FontFamily, bodyFontFamily: FontFamily, modifier: Modifier = Modifier) {
    var month by remember { mutableStateOf(YearMonth.now()) }
    var selected by remember { mutableStateOf(LocalDate.now()) }
    // Kcal alcool du journal partage ajoutées aux totaux du calendrier
    // (kcal seules, macros inchangées), y compris les jours sans repas.
    val alcoholKcalByDay = alcoholEntries.groupBy { it.dateIso }.mapValues { (_, list) ->
        list.sumOf { alcoholDrinkByKey(it.drinkKey)?.kcal ?: 0 }
    }
    val totals = remember(root, refMicro, alcoholEntries) {
        val merged = parseMealMonthTotals(root, refMicro).toMutableMap()
        alcoholKcalByDay.forEach { (iso, kcal) ->
            val date = runCatching { LocalDate.parse(iso) }.getOrNull() ?: return@forEach
            val cur = merged[date]
            merged[date] = if (cur == null) MealDayTotals(kcal.toDouble(), 0.0, 0.0, 0.0, emptyMap())
                else cur.copy(kcal = cur.kcal + kcal)
        }
        merged.toMap()
    }
    val activeByDay = remember(activities) {
        val map = mutableMapOf<LocalDate, Int>()
        activities.forEach { act ->
            val date = parseFlexibleDateWithFrenchMonths(act.date, LocalDate.now().year) ?: parseFlexibleLocalDate(act.date)
            val kcal = parseNumberFrench(act.caloriesKcal)?.roundToInt() ?: 0
            if (date != null && kcal > 0) map[date] = (map[date] ?: 0) + kcal
        }
        map
    }
    fun budgetFor(date: LocalDate): Int = GARMIN_BASE_CALORIES_KCAL + (activeByDay[date] ?: 0)
    val first = month.atDay(1)
    val leadBlanks = first.dayOfWeek.value - 1
    val daysInMonth = month.lengthOfMonth()
    val monthDays = totals.filterKeys { YearMonth.from(it) == month }
    val respected = monthDays.count { (date, t) -> t.kcal <= budgetFor(date) }
    StyledSurfaceCard(modifier = modifier, border = BorderStroke(1.5.dp, palette.borderColor), solidColor = palette.subCardBg, gradient = palette.subCardGradient) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("‹", style = MaterialTheme.typography.titleLarge, fontFamily = titleFontFamily, color = palette.textPrimary, modifier = Modifier.clickable { month = month.minusMonths(1) }.padding(horizontal = 10.dp))
                Text("Repas • " + month.month.getDisplayName(TextStyle.FULL, Locale.FRANCE).replaceFirstChar { it.uppercase(Locale.FRANCE) } + " " + month.year, style = MaterialTheme.typography.titleMedium, fontFamily = titleFontFamily, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                Text("›", style = MaterialTheme.typography.titleLarge, fontFamily = titleFontFamily, color = palette.textPrimary, modifier = Modifier.clickable { month = month.plusMonths(1) }.padding(horizontal = 10.dp))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { LegendBadge(Color(0xFF16A34A), "Respecté ($respected)", bodyFontFamily, palette); LegendBadge(Color(0xFFF59E0B), "Léger dépassement", bodyFontFamily, palette); LegendBadge(Color(0xFFDC2626), "Dépassé", bodyFontFamily, palette) }
            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("L", "M", "M", "J", "V", "S", "D").forEach { Text(it, modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, color = palette.textMuted, textAlign = androidx.compose.ui.text.style.TextAlign.Center) }
            }
            val cells = leadBlanks + daysInMonth
            val rows = (cells + 6) / 7
            for (r in 0 until rows) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (c in 0 until 7) {
                        val idx = r * 7 + c
                        val dayNum = idx - leadBlanks + 1
                        if (dayNum < 1 || dayNum > daysInMonth) {
                            Spacer(modifier = Modifier.weight(1f).aspectRatio(0.8f))
                        } else {
                            val date = month.atDay(dayNum)
                            val t = totals[date]
                            val bg = when {
                                t == null -> Color(0xFFEAE2D3)
                                t.kcal <= budgetFor(date) -> Color(0xFF16A34A)
                                t.kcal <= budgetFor(date) * 1.1 -> Color(0xFFF59E0B)
                                else -> Color(0xFFDC2626)
                            }
                            Column(
                                modifier = Modifier.weight(1f).aspectRatio(0.8f).clip(RoundedCornerShape(8.dp)).background(bg)
                                    .then(if (date == LocalDate.now()) Modifier.background(Color.Transparent) else Modifier)
                                    .clickable { selected = date }.padding(2.dp),
                                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
                            ) {
                                Text("$dayNum", style = MaterialTheme.typography.bodySmall, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = if (t != null) Color.White else palette.textPrimary)
                                if (t != null) Text("${t.kcal.roundToInt()}", style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, color = Color.White)
                            }
                        }
                    }
                }
            }
            val sel = totals[selected]
            HorizontalDivider(color = palette.dividerColor)
            Text(selected.format(DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.FRANCE)).replaceFirstChar { it.uppercase(Locale.FRANCE) }, style = MaterialTheme.typography.bodyMedium, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.textPrimary)
            if (sel == null) {
                Text("Aucun repas ni alcool saisi ce jour-là", style = MaterialTheme.typography.bodySmall, fontFamily = bodyFontFamily, color = palette.textMuted)
            } else {
                val budget = budgetFor(selected)
                Text("${sel.kcal.roundToInt()} / $budget kcal" + if (sel.kcal <= budget) "  ✓ respecté" else "  ✗ dépassé de ${(sel.kcal - budget).roundToInt()} kcal", style = MaterialTheme.typography.bodyMedium, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = if (sel.kcal <= budget) palette.accentGreen else palette.accentRed)
                Text("Glucides ${sel.carbs.roundToInt()} g • Protéines ${sel.protein.roundToInt()} / ${(weightKg * 2).roundToInt()} g • Lipides ${sel.fat.roundToInt()} / ${weightKg.roundToInt()} g", style = MaterialTheme.typography.bodySmall, fontFamily = bodyFontFamily, color = palette.textSecondary)
                sel.repas.entries.sortedBy { it.key }.forEach { (meal, mt) ->
                    Text("$meal : ${mt.kcal.roundToInt()} kcal (G ${mt.carbs.roundToInt()} • P ${mt.protein.roundToInt()} • L ${mt.fat.roundToInt()})", style = MaterialTheme.typography.bodySmall, fontFamily = bodyFontFamily, color = palette.textSecondary)
                }
                val selAlcoholKcal = alcoholKcalByDay[selected.toString()] ?: 0
                if (selAlcoholKcal > 0) Text("🍷 dont alcool : $selAlcoholKcal kcal", style = MaterialTheme.typography.bodySmall, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = palette.textSecondary)
            }
            Text("Budget du jour = base $GARMIN_BASE_CALORIES_KCAL kcal + calories actives des activités synchronisées ce jour-là.", style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, color = palette.textMuted)
        }
    }
}

private fun loadLocalMealFavorites(context: Context): List<MealTemplateUi> {
    val prefs = context.getSharedPreferences("cockpit_meal_favorites", Context.MODE_PRIVATE)
    val raw = prefs.getString("favorites_json", "[]") ?: "[]"
    return runCatching {
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val name = obj.optString("name").trim()
                val repas = obj.optString("repas").trim()
                val itemsArr = obj.optJSONArray("items") ?: continue
                val items = buildList {
                    for (j in 0 until itemsArr.length()) {
                        val it = itemsArr.optJSONObject(j) ?: continue
                        val cle = it.optString("cle").trim()
                        val g = it.optDouble("grammes", 0.0)
                        if (cle.isNotEmpty() && g > 0.0) add(MealTemplateItemUi(cle, g, repas))
                    }
                }
                if (name.isNotEmpty() && items.isNotEmpty()) add(MealTemplateUi(name, repas, items))
            }
        }
    }.getOrDefault(emptyList())
}

private fun saveLocalMealFavorite(context: Context, name: String, repas: String, rows: List<MealDraftRowUi>) {
    val items = rows.mapNotNull { r ->
        val cle = r.cle.trim().lowercase(Locale.FRANCE)
        val g = r.grammesText.replace(",", ".").toDoubleOrNull() ?: 0.0
        if (cle.isEmpty() || g <= 0.0) null else JSONObject().put("cle", cle).put("grammes", g)
    }
    if (items.isEmpty()) return
    val existing = loadLocalMealFavorites(context).filterNot { it.name.equals(name, ignoreCase = true) }
    val arr = JSONArray()
    existing.forEach { tpl ->
        arr.put(JSONObject().put("name", tpl.name).put("repas", tpl.repas).put("items", JSONArray().apply {
            tpl.items.forEach { put(JSONObject().put("cle", it.cle).put("grammes", it.grammes)) }
        }))
    }
    arr.put(JSONObject().put("name", name).put("repas", repas).put("items", JSONArray(items)))
    context.getSharedPreferences("cockpit_meal_favorites", Context.MODE_PRIVATE).edit().putString("favorites_json", arr.toString()).apply()
}

// ─────────────────────────────────────────────────────────────────────────
// Consommation alcool (page dediee + bloc compact page Repas)
// Base de boissons standard, journal local horodaté, kcal injectées dans
// le résumé du jour et le calendrier repas, jauge d'alcoolémie estimée
// (Widmark) pour le jour courant.
// ─────────────────────────────────────────────────────────────────────────

private data class AlcoholDrink(
    val key: String,
    val name: String,
    val volumeLabel: String,
    val degreeLabel: String,
    val kcal: Int,
    val alcoholGrams: Double
)

// Valeurs standard arrondies (estimations) : grammes d'alcool pur =
// volume (ml) × degré × 0,789 ; kcal = alcool (7 kcal/g) + sucres/glucides.
private val ALCOHOL_DRINKS = listOf(
    AlcoholDrink("vin_rouge", "Vin rouge", "12,5 cl", "12,5 %", 100, 12.3),
    AlcoholDrink("vin_blanc", "Vin blanc", "12,5 cl", "12 %", 95, 11.8),
    AlcoholDrink("vin_rose", "Vin rosé", "12,5 cl", "12,5 %", 100, 12.3),
    AlcoholDrink("demi_biere", "Demi-bière", "25 cl", "5 %", 110, 9.9),
    AlcoholDrink("desperados", "Desperados", "33 cl", "5,9 %", 190, 15.4),
    // Aperol Spritz standard : 9 cl prosecco 11 % + 6 cl Aperol 11 % + soda
    // = 18 cl, ~13 g d'alcool pur, ~160 kcal. Avant le digestif (apero).
    AlcoholDrink("aperol_spritz", "Aperol Spritz", "18 cl", "≈ 9 %", 160, 13.0),
    // Coupe de champagne standard : 12,5 cl a 12 % = ~11,8 g
    // d'alcool pur, ~90 kcal. Avant le digestif.
    AlcoholDrink("champagne", "Coupe de champagne", "12,5 cl", "12 %", 90, 11.8),
    // Gin tonic standard : 4 cl de gin a 40 % + 15 cl de tonic
    // = 19 cl, ~12,6 g d'alcool pur, ~140 kcal (gin + sucre du tonic).
    AlcoholDrink("gin_tonic", "Gin tonic", "19 cl", "≈ 7 %", 140, 12.6),
    AlcoholDrink("digestif", "Digestif", "4 cl", "40 %", 100, 12.6)
)

private fun alcoholDrinkByKey(key: String): AlcoholDrink? = ALCOHOL_DRINKS.firstOrNull { it.key == key }

private data class AlcoholEntry(val dateIso: String, val timestampMs: Long, val drinkKey: String)

private fun loadAlcoholEntries(context: Context): List<AlcoholEntry> {
    val prefs = context.getSharedPreferences("cockpit_alcool", Context.MODE_PRIVATE)
    val raw = prefs.getString("entries_json", "[]") ?: "[]"
    return runCatching {
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val dateIso = obj.optString("date").trim()
                val ts = obj.optLong("ts", 0L)
                val key = obj.optString("boisson").trim()
                if (dateIso.isNotEmpty() && ts > 0L && alcoholDrinkByKey(key) != null) {
                    add(AlcoholEntry(dateIso, ts, key))
                }
            }
        }.sortedBy { it.timestampMs }
    }.getOrDefault(emptyList())
}

private fun saveAlcoholEntries(context: Context, entries: List<AlcoholEntry>) {
    val arr = JSONArray()
    entries.sortedBy { it.timestampMs }.forEach { e ->
        arr.put(JSONObject().put("date", e.dateIso).put("ts", e.timestampMs).put("boisson", e.drinkKey))
    }
    context.getSharedPreferences("cockpit_alcool", Context.MODE_PRIVATE)
        .edit().putString("entries_json", arr.toString()).apply()
}

// Alcoolémie estimée (g/L) à l'instant atMs, modèle de Widmark simplifié :
// absorption rapide sur ~15 min par consommation (alignée sur Tchin-Tchin,
// choix de Stephane le 2027-01-01 : jauge réactive, surestime le début),
// coefficient homme 0,68,
// élimination 0,15 g/L par heure, jamais négatif. Simulation minute par
// minute depuis la première consommation des dernières 48 h, pour que
// l'élimination ne « crédite » pas les périodes déjà revenues à zéro.
private fun estimateBacGL(entries: List<AlcoholEntry>, weightKg: Double, atMs: Long): Double {
    val weight = if (weightKg > 30.0) weightKg else 63.0
    val recent = entries.filter { it.timestampMs in (atMs - 48L * 3600_000L)..atMs }
        .sortedBy { it.timestampMs }
    if (recent.isEmpty()) return 0.0
    val absorptionMinutes = 15.0
    var bac = 0.0
    var t = recent.first().timestampMs
    while (t < atMs) {
        val stepMs = min(60_000L, atMs - t)
        val stepMin = stepMs / 60_000.0
        var absorbedGrams = 0.0
        recent.forEach { e ->
            val drink = alcoholDrinkByKey(e.drinkKey) ?: return@forEach
            val elapsedMin = (t - e.timestampMs) / 60_000.0
            if (elapsedMin >= 0.0) {
                val tau = absorptionMinutes / 3.0
                absorbedGrams += drink.alcoholGrams *
                    (kotlin.math.exp(-elapsedMin / tau) - kotlin.math.exp(-(elapsedMin + stepMin) / tau))
            }
        }
        bac += absorbedGrams / (0.68 * weight)
        bac = max(0.0, bac - 0.15 * (stepMin / 60.0))
        t += stepMs
    }
    return bac
}

// Instant estimé où l'alcoolémie repasse sous le seuil (ou null si déjà
// dessous / au-delà de 48 h). Recherche par pas de 5 minutes.
private fun bacBelowThresholdAt(entries: List<AlcoholEntry>, weightKg: Double, fromMs: Long, threshold: Double): Long? {
    if (estimateBacGL(entries, weightKg, fromMs) < threshold) return null
    var t = fromMs
    val limit = fromMs + 48L * 3600_000L
    while (t < limit) {
        t += 5L * 60_000L
        if (estimateBacGL(entries, weightKg, t) < threshold) return t
    }
    return null
}

// Page dediee « Consommation alcool » (menu + swipe, juste apres le
// Calendrier repas) : grille complete des cases BD de Stephane, compteurs,
// bouton -, jauge. Meme jour affiche partage que la page Repas
// (navigation ◀ ▶ identique, pas de jour futur).
@Composable
private fun AlcoholPage(
    selectedDateIso: String,
    onSelectedDateChange: (String) -> Unit,
    allEntries: List<AlcoholEntry>,
    weightKg: Double,
    palette: CockpitPalette,
    titleFontFamily: FontFamily,
    bodyFontFamily: FontFamily,
    playClick: () -> Unit,
    onAdd: (AlcoholDrink) -> Unit,
    onRemoveLast: (AlcoholDrink) -> Unit
) {
    val today = remember { LocalDate.now() }
    val selectedDate = remember(selectedDateIso) {
        val parsed = runCatching { LocalDate.parse(selectedDateIso) }.getOrDefault(today)
        if (parsed.isAfter(today)) today else parsed
    }
    val selectedIso = selectedDate.toString()
    val isToday = selectedDate == today
    val dayEntries = allEntries.filter { it.dateIso == selectedIso }

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        StyledSurfaceCard(modifier = Modifier.fillMaxWidth(), border = BorderStroke(1.5.dp, palette.borderColor), solidColor = palette.cardBg, gradient = palette.cardGradient) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFFFBBF24),
                        modifier = Modifier.size(38.dp).clickable { playClick(); onSelectedDateChange(selectedDate.minusDays(1).toString()) }
                    ) {
                        Box(contentAlignment = Alignment.Center) { Text("◀", fontFamily = titleFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = Color(0xFF141414)) }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(if (isToday) "Aujourd'hui" else formatFrenchDayMonthYear(selectedDate), style = MaterialTheme.typography.titleMedium, fontFamily = titleFontFamily, fontWeight = FontWeight.Bold, color = Color(0xFFFFFBF2), maxLines = 1)
                        if (!isToday) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0xFFFBBF24),
                                modifier = Modifier.clickable { playClick(); onSelectedDateChange(today.toString()) }
                            ) {
                                Text("↩ Revenir à aujourd'hui", style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = Color(0xFF141414), modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                            }
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (isToday) Color(0xFFFBBF24).copy(alpha = 0.35f) else Color(0xFFFBBF24),
                        modifier = Modifier.size(38.dp).clickable(enabled = !isToday) { playClick(); onSelectedDateChange(selectedDate.plusDays(1).toString()) }
                    ) {
                        Box(contentAlignment = Alignment.Center) { Text("▶", fontFamily = titleFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = Color(0xFF141414)) }
                    }
                }
            }
        }
        AlcoholBlock(
            dayEntries = dayEntries,
            allEntries = allEntries,
            isToday = isToday,
            weightKg = weightKg,
            palette = palette,
            titleFontFamily = titleFontFamily,
            bodyFontFamily = bodyFontFamily,
            playClick = playClick,
            onAdd = onAdd,
            onRemoveLast = onRemoveLast
        )
    }
}

// Bloc compact sous la liste des repas (page Repas) : total alcool du jour
// affiche, deja compte dans les Mangées. Tap = ouvre la page Alcool
// dediee (pas d'ajout rapide ici, pour eviter les taps accidentels).
@Composable
private fun AlcoholCompactBlock(
    dayEntries: List<AlcoholEntry>,
    allEntries: List<AlcoholEntry>,
    isToday: Boolean,
    weightKg: Double,
    palette: CockpitPalette,
    titleFontFamily: FontFamily,
    bodyFontFamily: FontFamily,
    playClick: () -> Unit,
    onOpen: () -> Unit
) {
    val dayKcal = dayEntries.sumOf { alcoholDrinkByKey(it.drinkKey)?.kcal ?: 0 }
    val shortNames = mapOf(
        "vin_rouge" to "Rouge", "vin_blanc" to "Blanc", "vin_rose" to "Rosé",
        "demi_biere" to "Demi", "desperados" to "Desperados",
        "aperol_spritz" to "Spritz", "champagne" to "Champagne", "gin_tonic" to "Gin tonic",
        "digestif" to "Digestif"
    )
    val detail = ALCOHOL_DRINKS.mapNotNull { drink ->
        val count = dayEntries.count { it.drinkKey == drink.key }
        if (count > 0) "${shortNames[drink.key] ?: drink.name} ×$count" else null
    }.joinToString(" • ")
    // Alcoolemie du moment (jour courant uniquement), rafraichie chaque minute.
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(allEntries) { nowMs = System.currentTimeMillis() }
    LaunchedEffect(isToday) {
        if (isToday) {
            while (true) {
                delay(100L)
                nowMs = System.currentTimeMillis()
            }
        }
    }
    val bac = if (isToday) estimateBacGL(allEntries, weightKg, nowMs) else 0.0
    val bacColor = when {
        bac >= 0.5 -> Color(0xFFDC2626)
        bac >= 0.2 -> Color(0xFFF59E0B)
        else -> Color(0xFF16A34A)
    }
    StyledSurfaceCard(
        modifier = Modifier.fillMaxWidth().clickable { playClick(); onOpen() },
        border = BorderStroke(1.5.dp, palette.borderColor),
        solidColor = palette.cardBg,
        gradient = palette.cardGradient
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                SectionBadgePill("🍷 CONSO ALCOOL", Color(0xFF7C2D12), titleFontFamily)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (dayKcal > 0) {
                        Surface(shape = RoundedCornerShape(50), color = Color(0xFFFBBF24)) {
                            Text(
                                "+$dayKcal kcal",
                                fontFamily = bodyFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp,
                                color = Color(0xFF141414), modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Text("→", fontFamily = titleFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = Color(0xFFFFFBF2))
                }
            }
            if (dayEntries.isEmpty()) {
                Text(
                    "Aucun verre ${if (isToday) "aujourd'hui" else "ce jour-là"} • touche pour ouvrir la page alcool et ajouter.",
                    style = MaterialTheme.typography.bodySmall, fontFamily = bodyFontFamily, color = Color(0xFFE7D8C1)
                )
            } else {
                Text(
                    "${dayEntries.size} verre${if (dayEntries.size > 1) "s" else ""} • +$dayKcal kcal comptées dans les Mangées",
                    style = MaterialTheme.typography.bodyMedium, fontFamily = bodyFontFamily,
                    fontWeight = FontWeight.Bold, color = Color(0xFFFFFBF2)
                )
                if (detail.isNotBlank()) {
                    Text(detail, style = MaterialTheme.typography.bodySmall, fontFamily = bodyFontFamily, color = Color(0xFFE7D8C1))
                }
            }
            if (isToday) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    AlcoholFace(bac, Modifier.width(44.dp).height(57.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "Alcoolémie estimée : ${String.format(Locale.FRANCE, "%.3f", bac)} g/L • ${alcoholFaceLabel(bac)}",
                            style = MaterialTheme.typography.labelMedium, fontFamily = bodyFontFamily,
                            fontWeight = FontWeight.Bold, color = Color(0xFFFFFBF2), maxLines = 1
                        )
                        // Mini-jauge 0 → 1,0 g/L, zones vert / orange / rouge.
                        Box(modifier = Modifier.fillMaxWidth().height(12.dp)) {
                            Row(modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(50)).background(Color.White)) {
                                Box(modifier = Modifier.weight(0.2f).fillMaxHeight().background(Color(0xFF16A34A)))
                                Box(modifier = Modifier.weight(0.3f).fillMaxHeight().background(Color(0xFFF59E0B)))
                                Box(modifier = Modifier.weight(0.5f).fillMaxHeight().background(Color(0xFFDC2626)))
                            }
                            Box(modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(50))) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val x = size.width * (bac / 1.0).coerceIn(0.0, 1.0).toFloat()
                                    drawLine(Color(0xFF141414), Offset(x, 0f), Offset(x, size.height), strokeWidth = 4.dp.toPx(), cap = StrokeCap.Round)
                                    drawCircle(bacColor, radius = 4.5.dp.toPx(), center = Offset(x, size.height / 2f))
                                    drawCircle(Color(0xFF141414), radius = 4.5.dp.toPx(), center = Offset(x, size.height / 2f), style = Stroke(width = 2.dp.toPx()))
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
private fun AlcoholBlock(
    dayEntries: List<AlcoholEntry>,
    allEntries: List<AlcoholEntry>,
    isToday: Boolean,
    weightKg: Double,
    palette: CockpitPalette,
    titleFontFamily: FontFamily,
    bodyFontFamily: FontFamily,
    playClick: () -> Unit,
    onAdd: (AlcoholDrink) -> Unit,
    onRemoveLast: (AlcoholDrink) -> Unit
) {
    val dayKcal = dayEntries.sumOf { alcoholDrinkByKey(it.drinkKey)?.kcal ?: 0 }
    val dayGrams = dayEntries.sumOf { alcoholDrinkByKey(it.drinkKey)?.alcoholGrams ?: 0.0 }
    StyledSurfaceCard(modifier = Modifier.fillMaxWidth(), border = BorderStroke(1.5.dp, palette.borderColor), solidColor = palette.cardBg, gradient = palette.cardGradient) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                SectionBadgePill("🍷 CONSOMMATION ALCOOL", Color(0xFF7C2D12), titleFontFamily)
                Text(
                    if (dayEntries.isNotEmpty()) "${dayEntries.size} conso • $dayKcal kcal • ${String.format(Locale.FRANCE, "%.0f", dayGrams)} g"
                    else "Touche un verre pour l'ajouter",
                    style = MaterialTheme.typography.labelMedium, fontFamily = bodyFontFamily,
                    fontWeight = FontWeight.Bold, color = Color(0xFFFFFBF2), maxLines = 1
                )
            }
            // Jauge + visage EN HAUT, avant la grille des verres.
            if (isToday) {
                AlcoholBacGauge(allEntries, weightKg, palette, titleFontFamily, bodyFontFamily)
            } else {
                Text(
                    "Jauge d'alcoolémie : uniquement pour aujourd'hui. Jour passé : consommations enregistrées à midi, kcal dans les Mangées de ce jour-là.",
                    style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, color = Color(0xFFE7D8C1)
                )
            }
            // Grille 3 colonnes compacte : les 8 cases BD de Stephane
            // tiennent sur la hauteur d'écran (S24) sans scroll, jauge
            // comprise. Banderole = nom de la boisson.
            ALCOHOL_DRINKS.chunked(3).forEach { rowDrinks ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    rowDrinks.forEach { drink ->
                        val count = dayEntries.count { it.drinkKey == drink.key }
                        StyledSurfaceCard(
                            modifier = Modifier.weight(1f).clickable { playClick(); onAdd(drink) },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(if (count > 0) 2.dp else 1.dp, if (count > 0) Color(0xFF7C2D12) else palette.dividerColor),
                            solidColor = Color(0xFFFFFBF2),
                            gradient = palette.subCardGradient
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 5.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                AlcoholDrinkDrawing(
                                    drink.key,
                                    Modifier.fillMaxWidth().height(90.dp).clip(RoundedCornerShape(8.dp))
                                )
                                Text(
                                    "${drink.volumeLabel} • ${drink.kcal} kcal",
                                    fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp, color = Color(0xFF7C2D12), maxLines = 1
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth().height(26.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (count > 0) {
                                        Surface(shape = RoundedCornerShape(50), color = Color(0xFFDC2626)) {
                                            Text(
                                                "×$count",
                                                fontFamily = bodyFontFamily, fontWeight = FontWeight.ExtraBold,
                                                fontSize = 12.sp, color = Color.White,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                                            )
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        Surface(
                                            shape = CircleShape, color = Color(0xFF141414),
                                            modifier = Modifier.size(26.dp)
                                                .clickable { playClick(); onRemoveLast(drink) }
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text("−", fontFamily = titleFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = Color.White)
                                            }
                                        }
                                    } else {
                                        Text(
                                            "+ ajouter",
                                            fontSize = 11.sp,
                                            fontFamily = bodyFontFamily, color = Color(0xFF57534E), maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                    repeat(3 - rowDrinks.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

// Visage de Stephane selon le niveau d'alcoolémie estimé, seuils
// alignés sur les zones de la jauge : sobre < 0,2, éméché 0,2-0,5,
// fatigué >= 0,5 g/L. Dessins fournis par Stephane, tels quels.
private fun alcoholFaceLabel(bac: Double): String = when {
    bac >= 0.5 -> "Limite atteinte — on arrête"
    bac >= 0.2 -> "Ça commence à piquer"
    else -> "Tout va bien"
}

@Composable
private fun AlcoholFace(bac: Double, modifier: Modifier = Modifier) {
    val (resId, description) = when {
        bac >= 0.5 -> R.drawable.alcool_visage_fatigue to "Visage fatigué"
        bac >= 0.2 -> R.drawable.alcool_visage_emeche to "Visage éméché"
        else -> R.drawable.alcool_visage_sobre to "Visage sobre"
    }
    Image(
        painter = painterResource(resId),
        contentDescription = description,
        modifier = modifier.clip(RoundedCornerShape(14.dp)).background(Color.White),
        contentScale = ContentScale.Fit
    )
}

@Composable
private fun AlcoholBacGauge(
    allEntries: List<AlcoholEntry>,
    weightKg: Double,
    palette: CockpitPalette,
    titleFontFamily: FontFamily,
    bodyFontFamily: FontFamily
) {
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    // Jauge réactive comme Tchin-Tchin : recalcul dès qu'un verre change,
    // puis 10 fois par seconde pour voir le chiffre monter.
    LaunchedEffect(allEntries) { nowMs = System.currentTimeMillis() }
    LaunchedEffect(Unit) {
        while (true) {
            delay(100L)
            nowMs = System.currentTimeMillis()
        }
    }
    val weight = if (weightKg > 30.0) weightKg else 63.0
    val bac = estimateBacGL(allEntries, weight, nowMs)
    val bacColor = when {
        bac >= 0.5 -> Color(0xFFDC2626)
        bac >= 0.2 -> Color(0xFFF59E0B)
        else -> Color(0xFF16A34A)
    }
    val timeFmt = DateTimeFormatter.ofPattern("HH:mm", Locale.FRANCE)
    fun formatReturn(ms: Long?): String? {
        if (ms == null) return null
        val dt = LocalDateTime.ofInstant(Instant.ofEpochMilli(ms), ZoneId.systemDefault())
        val prefix = if (dt.toLocalDate() == LocalDate.now()) "" else "demain "
        return prefix + dt.format(timeFmt)
    }
    val minuteBucket = nowMs / 60_000L
    val below05 = remember(allEntries, minuteBucket) {
        if (estimateBacGL(allEntries, weight, nowMs) >= 0.5) formatReturn(bacBelowThresholdAt(allEntries, weight, nowMs, 0.5)) else null
    }
    val below00 = remember(allEntries, minuteBucket) {
        if (estimateBacGL(allEntries, weight, nowMs) > 0.005) formatReturn(bacBelowThresholdAt(allEntries, weight, nowMs, 0.005)) else null
    }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            AlcoholFace(bac, Modifier.width(88.dp).height(114.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(alcoholFaceLabel(bac), fontFamily = bodyFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = Color(0xFFFFFBF2), maxLines = 1)
                    Surface(shape = RoundedCornerShape(50), color = bacColor) {
                        Text(
                            "${String.format(Locale.FRANCE, "%.3f", bac)} g/L",
                            fontFamily = titleFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp,
                            color = Color.White, modifier = Modifier.padding(horizontal = 12.dp, vertical = 3.dp)
                        )
                    }
                }
                // Jauge BD : échelle 0 → 1,0 g/L, zones vert / orange /
                // rouge, marqueur noir épais à la valeur estimée.
                Box(modifier = Modifier.fillMaxWidth().height(22.dp)) {
                    Row(modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(50)).background(Color.White)) {
                        Box(modifier = Modifier.weight(0.2f).fillMaxHeight().background(Color(0xFF16A34A)))
                        Box(modifier = Modifier.weight(0.3f).fillMaxHeight().background(Color(0xFFF59E0B)))
                        Box(modifier = Modifier.weight(0.5f).fillMaxHeight().background(Color(0xFFDC2626)))
                    }
                    Box(modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(50))) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val x = size.width * (bac / 1.0).coerceIn(0.0, 1.0).toFloat()
                            drawLine(Color(0xFF141414), Offset(x, 0f), Offset(x, size.height), strokeWidth = 5.dp.toPx(), cap = StrokeCap.Round)
                            drawCircle(Color.White, radius = 6.dp.toPx(), center = Offset(x, size.height / 2f))
                            drawCircle(Color(0xFF141414), radius = 6.dp.toPx(), center = Offset(x, size.height / 2f), style = Stroke(width = 2.5.dp.toPx()))
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth()) {
                    Text("0", style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, color = Color(0xFFE7D8C1), modifier = Modifier.weight(0.2f))
                    Text("0,2", style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, color = Color(0xFFE7D8C1), modifier = Modifier.weight(0.3f))
                    Text("0,5 limite légale", style = MaterialTheme.typography.labelSmall, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = Color(0xFFFBBF24), modifier = Modifier.weight(0.5f))
                }
                if (bac <= 0.005) {
                    Text("Aucune alcoolémie estimée pour l'instant.", style = MaterialTheme.typography.bodySmall, fontFamily = bodyFontFamily, color = Color(0xFFE7D8C1), maxLines = 1)
                } else {
                    val parts = mutableListOf<String>()
                    if (below05 != null) parts += "retour sous 0,5 vers $below05"
                    if (below00 != null) parts += "retour à ~0 vers $below00"
                    if (parts.isNotEmpty()) {
                        Text("⏳ " + parts.joinToString(" • "), style = MaterialTheme.typography.bodySmall, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = Color(0xFFFFFBF2), maxLines = 1)
                    }
                }
            }
        }
        Text(
            "⚠️ Estimation indicative (Widmark, ${String.format(Locale.FRANCE, "%.0f", weight)} kg) — ne remplace pas un éthylotest. Ne conduis pas après avoir bu.",
            fontSize = 11.sp, fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold, color = Color(0xFFFBBF24)
        )
    }
}

// Cases bande dessinee fournies par Stephane (planche decoupee telle
// quelle, banderoles et onomatopées conservees), drawables alcool_*
// dans app/src/main/res/drawable-nodpi/.
@Composable
private fun AlcoholDrinkDrawing(drinkKey: String, modifier: Modifier = Modifier) {
    val (resId, description) = when (drinkKey) {
        "vin_rouge" -> R.drawable.alcool_vin_rouge to "Verre de vin rouge"
        "vin_blanc" -> R.drawable.alcool_vin_blanc to "Verre de vin blanc"
        "vin_rose" -> R.drawable.alcool_vin_rose to "Verre de vin rosé"
        "demi_biere" -> R.drawable.alcool_demi_biere to "Chope de bière"
        "desperados" -> R.drawable.alcool_desperados to "Bouteille de Desperados"
        "aperol_spritz" -> R.drawable.alcool_aperol_spritz to "Verre d'Aperol Spritz"
        "champagne" -> R.drawable.alcool_champagne to "Coupe de champagne"
        "gin_tonic" -> R.drawable.alcool_gin_tonic to "Verre de gin tonic"
        else -> R.drawable.alcool_digestif to "Verre de digestif"
    }
    Image(
        painter = painterResource(resId),
        contentDescription = description,
        modifier = modifier,
        contentScale = ContentScale.Fit
    )
}
