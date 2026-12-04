package com.cockpit.garmin

data class HealthSnapshot(
    val date: String = "",
    val weightKg: String = "",
    val bodyFatPct: String = "",
    val caloriesKcal: String = "",
    val restingHrBpm: String = "",
    val hrvMs: String = "",
    val hrvStatus: String = "",
    val stress: String = "",
    val bodyBattery: String = "",
    val steps: String = "",
    val sleepHours: String = "",
    val sleepScore: String = "",
    val hydrationL: String = "",
    val bloodPressure: String = "",
    val floorsClimbed: String = "",
    val fitnessAge: String = "",
    val vo2Max: String = "",
    val enduranceScore: String = "",
    val hillScore: String = ""
)

data class ActivityItem(
    val date: String = "",
    val title: String = "",
    val type: String = "",
    val distanceKm: String = "",
    val durationSec: String = "",
    val pace: String = "",
    val elevationGainM: String = "",
    val avgHrBpm: String = "",
    val maxHrBpm: String = "",
    val avgCadence: String = "",
    val caloriesKcal: String = ""
)

data class CockpitPayload(
    val summaryText: String = "",
    val rawJson: String = "",
    val health: HealthSnapshot = HealthSnapshot(),
    val activities: List<ActivityItem> = emptyList(),
    val totalDistanceKm: Double = 0.0,
    val totalElevationGainM: Int = 0
)

data class CockpitUiState(
    val isLoading: Boolean = false,
    val payload: CockpitPayload = CockpitPayload()
)
