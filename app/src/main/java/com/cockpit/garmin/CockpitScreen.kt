package com.cockpit.garmin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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

    LaunchedEffect(endpointUrl, autoRefreshMinutes) {
        if (endpointUrl.isBlank() || autoRefreshMinutes <= 0L) return@LaunchedEffect
        while (true) {
            delay(autoRefreshMinutes * 60_000L)
            viewModel.refresh(endpointUrl)
        }
    }

    val payload = state.payload
    val health = payload.health
    val activities = payload.activities
    val hasAnyData = payload.rawJson.isNotBlank() ||
        health.date.isNotBlank() ||
        health.sleepHours.isNotBlank() ||
        activities.isNotEmpty()

    val todayFormatted = remember {
        SimpleDateFormat("EEEE d MMMM yyyy", Locale.FRANCE)
            .format(Date())
            .replaceFirstChar { it.uppercase(Locale.FRANCE) }
    }

    Column(
        modifier = modifier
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
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                LeftContextColumn(
                    todayLabel = todayFormatted,
                    healthDate = health.date,
                    activitiesCount = activities.size,
                    modifier = Modifier.weight(0.85f)
                )

                HealthColumn(
                    health = health,
                    modifier = Modifier.weight(1.25f)
                )

                ActivitiesColumn(
                    activities = activities,
                    totalDistanceKm = payload.totalDistanceKm,
                    totalElevationGainM = payload.totalElevationGainM,
                    modifier = Modifier.weight(1.3f)
                )
            }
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
    }
}

@Composable
private fun LeftContextColumn(
    todayLabel: String,
    healthDate: String,
    activitiesCount: Int,
    modifier: Modifier = Modifier
) {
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
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Aujourd'hui",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF38BDF8),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                HorizontalDivider(color = Color(0xFF26354D))
                Text(
                    text = todayLabel,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = Color.White
                )
                if (healthDate.isNotBlank()) {
                    Text(
                        text = "Relevé Garmin : $healthDate",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF94A3B8)
                    )
                }
                Text(
                    text = "Séances chargées : $activitiesCount",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF94A3B8)
                )
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF162033))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Météo & Repères",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF38BDF8),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                HorizontalDivider(color = Color(0xFF26354D))
                Text(
                    text = "Emplacement prêt pour la météo et les objectifs dès ajout dans le flux JSON.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF94A3B8)
                )
            }
        }
    }
}

@Composable
private fun HealthColumn(
    health: HealthSnapshot,
    modifier: Modifier = Modifier
) {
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
                Text(
                    text = "Santé & Biométrie",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF38BDF8),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "Dernier relevé",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFF94A3B8),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }

            HorizontalDivider(color = Color(0xFF26354D))

            val metrics = buildList {
                if (health.weightKg.isNotBlank()) add("Poids" to "${health.weightKg} kg")
                if (health.bodyFatPct.isNotBlank()) add("Masse grasse" to "${health.bodyFatPct} %")
                if (health.restingHrBpm.isNotBlank()) add("FC repos" to "${health.restingHrBpm} bpm")
                if (health.hrvMs.isNotBlank()) {
                    val vfcText = if (health.hrvStatus.isNotBlank()) {
                        "${health.hrvMs} ms (${health.hrvStatus})"
                    } else {
                        "${health.hrvMs} ms"
                    }
                    add("VFC" to vfcText)
                }
                if (health.bodyBattery.isNotBlank()) add("Body Battery" to health.bodyBattery)
                if (health.stress.isNotBlank()) add("Stress" to health.stress)
                if (health.sleepHours.isNotBlank()) {
                    val sleepText = if (health.sleepScore.isNotBlank()) {
                        "${health.sleepHours}h (score ${health.sleepScore})"
                    } else {
                        "${health.sleepHours}h"
                    }
                    add("Sommeil" to sleepText)
                }
                if (health.steps.isNotBlank()) add("Pas" to health.steps)
                if (health.caloriesKcal.isNotBlank()) add("Calories" to "${health.caloriesKcal} kcal")
                if (health.hydrationL.isNotBlank()) add("Hydratation" to "${health.hydrationL} L")
                if (health.bloodPressure.isNotBlank()) add("Tension" to health.bloodPressure)
                if (health.floorsClimbed.isNotBlank()) add("Étages" to health.floorsClimbed)
                if (health.vo2Max.isNotBlank()) add("VO2 max" to health.vo2Max)
                if (health.fitnessAge.isNotBlank()) add("Âge physique" to health.fitnessAge)
                if (health.enduranceScore.isNotBlank()) add("Score endurance" to health.enduranceScore)
                if (health.hillScore.isNotBlank()) add("Score montée" to health.hillScore)
            }

            if (metrics.isEmpty()) {
                Text(
                    text = "Aucune donnée santé",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF94A3B8)
                )
            } else {
                for ((label, value) in metrics) {
                    MetricRowCard(label = label, value = value)
                }
            }
        }
    }
}

@Composable
private fun ActivitiesColumn(
    activities: List<ActivityItem>,
    totalDistanceKm: Double,
    totalElevationGainM: Int,
    modifier: Modifier = Modifier
) {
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
                Text(
                    text = "Activités (${activities.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF38BDF8),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "Tout sport",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFF94A3B8),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }

            HorizontalDivider(color = Color(0xFF26354D))

            if (activities.isNotEmpty()) {
                val distFormatted = String.format(Locale.FRANCE, "%.1f km", totalDistanceKm)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Cumul : $distFormatted",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                        Text(
                            text = "D+ : ${totalElevationGainM}m",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF38BDF8)
                        )
                    }
                }
            }

            if (activities.isEmpty()) {
                Text(
                    text = "Aucune activité récente",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF94A3B8)
                )
            } else {
                for (act in activities.take(6)) {
                    val details = buildList {
                        if (act.date.isNotBlank()) add(act.date)
                        if (act.distanceKm.isNotBlank()) add("${act.distanceKm} km")
                        if (act.pace.isNotBlank()) add(act.pace)
                        if (act.elevationGainM.isNotBlank() && act.elevationGainM != "0") {
                            add("D+${act.elevationGainM}m")
                        }
                        if (act.avgHrBpm.isNotBlank()) add("${act.avgHrBpm} bpm")
                    }.joinToString(" • ")

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = act.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                            if (details.isNotBlank()) {
                                Text(
                                    text = details,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFCBD5E1)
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
private fun MetricRowCard(
    label: String,
    value: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFF94A3B8),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
