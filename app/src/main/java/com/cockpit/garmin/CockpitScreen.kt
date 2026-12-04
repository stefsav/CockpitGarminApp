package com.cockpit.garmin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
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
import androidx.compose.runtime.mutableIntStateOf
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
        activities.isNotEmpty() ||
        payload.disciplines.isNotEmpty()

    val todayFormatted = remember {
        SimpleDateFormat("EEEE d MMMM yyyy", Locale.FRANCE)
            .format(Date())
            .replaceFirstChar { it.uppercase(Locale.FRANCE) }
    }

    val displayDisciplines = remember(payload.disciplines, activities) {
        buildScreenDisciplines(payload.disciplines, activities)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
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
                LeftAgendaAndWeatherColumn(
                    todayLabel = payload.agenda.dateLabel.ifBlank { todayFormatted },
                    agenda = payload.agenda,
                    weatherSaintMaurice = payload.weatherSaintMaurice,
                    weatherGrasse = payload.weatherGrasse,
                    modifier = Modifier.weight(0.95f)
                )

                HealthColumn(
                    health = health,
                    modifier = Modifier.weight(1.15f)
                )

                DisciplinesColumn(
                    disciplines = displayDisciplines,
                    modifier = Modifier.weight(1.35f)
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

        Spacer(Modifier.height(24.dp))
    }
}

private fun buildScreenDisciplines(
    fromPayload: List<DisciplineSummary>,
    activities: List<ActivityItem>
): List<DisciplineSummary> {
    val byKey = fromPayload.associateBy { it.key }
    val specs = listOf(
        Triple("run", "Course à pied", "Route & Trail"),
        Triple("bike", "Vélo", "Route & VTT"),
        Triple("strength", "Musculation", "Renfo & Gainage"),
        Triple("hike", "Randonnée", "Montagne & D+"),
        Triple("yoga", "Yoga", "Souplesse & Flow")
    )

    return specs.map { (key, title, subtitle) ->
        val existing = byKey[key]
        val filteredLatest = activities.firstOrNull { matchesStrictDiscipline(it, key) }
        val chosenLatest = filteredLatest ?: existing?.latestActivity
        existing?.copy(
            title = title,
            subtitle = subtitle,
            latestActivity = chosenLatest
        ) ?: DisciplineSummary(
            key = key,
            title = title,
            subtitle = subtitle,
            latestActivity = chosenLatest
        )
    }
}

private fun matchesStrictDiscipline(act: ActivityItem, key: String): Boolean {
    val type = act.type.lowercase(Locale.FRANCE).trim()
    val title = act.title.lowercase(Locale.FRANCE).trim()

    fun hasToken(vararg tokens: String): Boolean =
        tokens.any { t -> type.contains(t) || title.contains(t) }

    return when (key) {
        "bike" -> hasToken("vélo", "velo", "vtt", "cycl", "bike", "home trainer")
        "hike" -> hasToken("randonnée", "randonnee", "rando", "marche", "hike", "trek")
        "yoga" -> hasToken("yoga", "méditation", "meditation", "surya", "étirement", "etirement", "souplesse")
        "strength" -> {
            if (hasToken("vélo", "velo", "vtt", "cycl", "bike", "randonnée", "randonnee", "rando", "marche", "hike", "trek", "yoga", "méditation", "meditation", "surya")) {
                return false
            }
            val hasStrengthWord = hasToken("muscu", "renfo", "gainage", "strength", "fitness", "haltère", "haltere", "séance haut", "scéance haut", "séance bas", "scéance bas", "pectoraux", "jambes")
            val hasTonnage = act.tonnageKg.isNotBlank() && act.tonnageKg != "0"
            val isRunWord = type.contains("course") || type.contains("trail") || title.contains("course") || title.contains("trail") || title.contains("negative split") || title.contains("ef ")
            (hasStrengthWord || hasTonnage) && !isRunWord
        }
        "run" -> {
            if (hasToken("vélo", "velo", "vtt", "cycl", "bike", "randonnée", "randonnee", "rando", "marche", "hike", "trek", "yoga", "méditation", "meditation", "surya", "muscu", "renfo", "gainage")) {
                return false
            }
            type.contains("course") || type.contains("trail") || title.contains("course") || title.contains("trail") || act.pace.isNotBlank()
        }
        else -> false
    }
}

@Composable
private fun LeftAgendaAndWeatherColumn(
    todayLabel: String,
    agenda: AgendaContext,
    weatherSaintMaurice: WeatherLocationBlock,
    weatherGrasse: WeatherLocationBlock,
    modifier: Modifier = Modifier
) {
    var goalIndex by remember { mutableIntStateOf(0) }
    val safeGoal = agenda.goals.getOrNull(goalIndex.coerceIn(0, (agenda.goals.size - 1).coerceAtLeast(0)))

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
                Text(
                    text = todayLabel,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                if (agenda.nameDay.isNotBlank()) {
                    InfoHighlightBox(
                        label = "FÊTE DU JOUR",
                        value = agenda.nameDay,
                        accentColor = Color(0xFFA78BFA)
                    )
                }

                if (agenda.schoolHolidays.isNotBlank()) {
                    InfoHighlightBox(
                        label = "VACANCES SCOLAIRES",
                        value = agenda.schoolHolidays,
                        accentColor = Color(0xFFFBBF24)
                    )
                }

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
                                Text(
                                    text = "PROCHAIN OBJECTIF",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF38BDF8)
                                )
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
                    Text(
                        text = "Agenda courses prêt pour l'ajout des objectifs dans le flux JSON.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF94A3B8)
                    )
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
                    Text(
                        text = "Météo",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF38BDF8),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "2 h • Saint-Maurice & Grasse",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFF94A3B8),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                HorizontalDivider(color = Color(0xFF26354D))

                WeatherCitySection(block = weatherSaintMaurice)
                WeatherCitySection(block = weatherGrasse)
            }
        }
    }
}

@Composable
private fun InfoHighlightBox(
    label: String,
    value: String,
    accentColor: Color
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B))
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = accentColor
            )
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
private fun WeatherCitySection(block: WeatherLocationBlock) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = block.city,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF38BDF8)
            )
            if (block.sideHint.isNotBlank()) {
                Text(
                    text = block.sideHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF94A3B8)
                )
            }
        }

        if (block.slots.isEmpty()) {
            Text(
                text = "En attente des créneaux météo dans le JSON",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF94A3B8)
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (slot in block.slots.take(4)) {
                    Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B))
                    ) {
                        Column(
                            modifier = Modifier.padding(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = slot.hour,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFFCBD5E1),
                                maxLines = 1
                            )
                            Text(
                                text = slot.tempC,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF38BDF8),
                                maxLines = 1
                            )
                            val sub = listOfNotNull(
                                slot.rainPct.takeIf { it.isNotBlank() },
                                slot.windKmh.takeIf { it.isNotBlank() }
                            ).joinToString(" • ")
                            if (sub.isNotBlank()) {
                                Text(
                                    text = sub,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF94A3B8),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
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
                Spacer(Modifier.width(6.dp))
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
private fun DisciplinesColumn(
    disciplines: List<DisciplineSummary>,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        for (disc in disciplines) {
            DisciplineCard(discipline = disc)
        }
    }
}

@Composable
private fun DisciplineCard(discipline: DisciplineSummary) {
    val latest = discipline.latestActivity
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = discipline.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF38BDF8),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (discipline.subtitle.isNotBlank()) {
                        Text(
                            text = discipline.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF94A3B8),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (discipline.badgeValue.isNotBlank()) {
                    Spacer(Modifier.width(8.dp))
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B))
                    ) {
                        Text(
                            text = discipline.badgeValue,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            HorizontalDivider(color = Color(0xFF26354D))

            if (latest != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B))
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "DERNIÈRE ACTIVITÉ",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF38BDF8)
                        )
                        Text(
                            text = "Nom : ${latest.title}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val statsLine = listOfNotNull(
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
                                color = Color(0xFFCBD5E1),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            } else {
                Text(
                    text = "Aucune activité enregistrée pour cette discipline",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF94A3B8)
                )
            }

            PeriodTotalRow(discipline.monthTotal)
            PeriodTotalRow(discipline.weekTotal)
            PeriodTotalRow(discipline.yearTotal)
        }
    }
}

@Composable
private fun PeriodTotalRow(total: PeriodTotal) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = total.label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF94A3B8),
                    maxLines = 1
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
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = total.primaryValue,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1,
                    softWrap = false
                )
                if (total.secondaryValue.isNotBlank()) {
                    Text(
                        text = total.secondaryValue,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFF38BDF8),
                        maxLines = 1,
                        softWrap = false
                    )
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
            Spacer(Modifier.width(8.dp))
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
