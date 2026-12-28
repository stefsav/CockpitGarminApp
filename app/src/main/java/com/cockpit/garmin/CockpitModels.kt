package com.cockpit.garmin

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

data class CockpitUiState(
    val isLoading: Boolean = false,
    val payload: CockpitPayload = CockpitPayload()
)

data class CockpitPayload(
    val summaryText: String = "",
    val rawJson: String = "",
    val health: HealthSnapshot = HealthSnapshot(),
    val activities: List<ActivityItem> = emptyList(),
    val disciplines: List<DisciplineSummary> = emptyList(),
    val agenda: AgendaContext = AgendaContext(),
    val weatherSaintMaurice: WeatherLocationBlock = WeatherLocationBlock(),
    val weatherGrasse: WeatherLocationBlock = WeatherLocationBlock(),
    val totalDistanceKm: Double = 0.0,
    val totalElevationGainM: Int = 0
)

data class HealthSnapshot(
    val date: String = "",
    val weightKg: String = "",
    val weightDate: String = "",
    val bodyFatPct: String = "",
    val bodyFatDate: String = "",
    val caloriesKcal: String = "",
    val caloriesDate: String = "",
    val activeCaloriesKcal: String = "",
    val restingHrBpm: String = "",
    val restingHrDate: String = "",
    val hrvMs: String = "",
    val hrvStatus: String = "",
    val hrvDate: String = "",
    val stress: String = "",
    val stressDate: String = "",
    val bodyBattery: String = "",
    val bodyBatteryDate: String = "",
    val steps: String = "",
    val stepsDate: String = "",
    val sleepHours: String = "",
    val sleepScore: String = "",
    val sleepDate: String = "",
    val hydrationL: String = "",
    val hydrationDate: String = "",
    val bloodPressure: String = "",
    val bloodPressureDate: String = "",
    val floorsClimbed: String = "",
    val floorsDate: String = "",
    val fitnessAge: String = "",
    val fitnessAgeDate: String = "",
    val vo2Max: String = "",
    val vo2MaxDate: String = "",
    val enduranceScore: String = "",
    val enduranceScoreDate: String = "",
    val hillScore: String = "",
    val hillScoreDate: String = "",
    val nutritionDate: String = "",
    val nutritionCaloriesKcal: String = "",
    val nutritionCarbsG: String = "",
    val nutritionProteinG: String = "",
    val nutritionFatG: String = "",
    val nutritionMealsSummary: String = "",
    val spo2Pct: String = "",
    val spo2Date: String = ""
)

data class ActivityItem(
    val date: String = "",
    val title: String = "",
    val type: String = "",
    val distanceKm: String = "",
    val durationSec: String = "",
    val pace: String = "",
    val speedKmh: String = "",
    val elevationGainM: String = "",
    val avgHrBpm: String = "",
    val maxHrBpm: String = "",
    val avgCadence: String = "",
    val tonnageKg: String = "",
    val caloriesKcal: String = "",
    val primaryMuscles: String = "",
    val secondaryMuscles: String = "",
    val eventType: String = ""
)

data class DisciplineSummary(
    val key: String = "",
    val title: String = "",
    val subtitle: String = "",
    val badgeValue: String = "",
    val latestActivity: ActivityItem? = null,
    val monthTotal: PeriodTotal = PeriodTotal(),
    val weekTotal: PeriodTotal = PeriodTotal(),
    val yearTotal: PeriodTotal = PeriodTotal(),
    val allTimeTotal: PeriodTotal = PeriodTotal()
)

data class PeriodTotal(
    val label: String = "",
    val subLabel: String = "",
    val primaryValue: String = "",
    val secondaryValue: String = ""
)

data class AgendaContext(
    val dateLabel: String = "",
    val nameDay: String = "",
    val schoolHolidays: String = "",
    val goals: List<RaceGoal> = emptyList()
)

data class RaceGoal(
    val countdown: String = "",
    val indexLabel: String = "",
    val title: String = "",
    val dateTime: String = "",
    val location: String = "",
    val description: String = ""
)

data class WeatherLocationBlock(
    val city: String = "",
    val sideHint: String = "",
    val slots: List<WeatherSlot> = emptyList()
)

data class WeatherSlot(
    val hour: String = "",
    val tempC: String = "",
    val rainPct: String = "",
    val windKmh: String = "",
    val condition: String = ""
)

data class OfficialRace(
    val id: String,
    val name: String,
    val dateLabel: String,
    val bibNumber: String,
    val categoryRank: String = "",
    val distanceLabel: String = "",
    val location: String = "",
    val targetTime: String = "",
    val notes: String = "",
    val bibPhotoPath: String? = null,
    val medalPhotoPath: String? = null
)

fun saveRacePhotoToInternalStorage(
    context: Context,
    sourceUri: Uri,
    prefix: String
): String? {
    return runCatching {
        val photosDir = File(context.filesDir, "race_photos").apply { mkdirs() }
        val targetFile = File(photosDir, "${prefix}_${UUID.randomUUID()}.jpg")
        context.contentResolver.openInputStream(sourceUri)?.use { input ->
            FileOutputStream(targetFile).use { output ->
                input.copyTo(output)
            }
        } ?: return null
        targetFile.absolutePath
    }.getOrNull()
}
