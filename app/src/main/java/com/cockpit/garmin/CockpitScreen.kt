package com.cockpit.garmin

import android.content.res.Configuration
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.delay

@Composable
fun CockpitScreen(
    viewModel: CockpitViewModel,
    endpointUrl: String,
    autoRefreshMinutes: Long = 15L,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    var showRawJson by remember { mutableStateOf(false) }
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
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
    val hasStructured = payload.healthMetrics.isNotEmpty() || payload.activities.isNotEmpty()
    val fallbackLines = payload.summaryText
        .lines()
        .map { it.trim() }
        .filter { it.isNotEmpty() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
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

        if (state.isLoading && !hasStructured && fallbackLines.isEmpty()) {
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

        if (!hasStructured) {
            if (fallbackLines.isEmpty()) {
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
                for (line in fallbackLines) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF162033))
                    ) {
                        Text(
                            text = line,
                            modifier = Modifier.padding(14.dp),
                            color = Color.White
                        )
                    }
                }
            }
        } else if (isLandscape) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.Top
            ) {
                HealthCard(
                    healthDate = payload.healthDate,
                    metrics = payload.healthMetrics,
                    modifier = Modifier.weight(1f)
                )
                ActivitiesCard(
                    activities = payload.activities,
                    modifier = Modifier.weight(1.5f)
                )
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                HealthCard(
                    healthDate = payload.healthDate,
                    metrics = payload.healthMetrics,
                    modifier = Modifier.fillMaxWidth()
                )
                ActivitiesCard(
                    activities = payload.activities,
                    modifier = Modifier.fillMaxWidth()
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
private fun HealthCard(
    healthDate: String,
    metrics: List<HealthMetricItem>,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = Color(0xFF162033))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (healthDate.isNotBlank()) {
                    Text(
                        text = healthDate,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFF94A3B8)
                    )
                }
            }

            HorizontalDivider(color = Color(0xFF26354D))

            if (metrics.isEmpty()) {
                Text(
                    text = "Aucune donnée santé disponible",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF94A3B8)
                )
            } else {
                for (i in metrics.indices) {
                    val item = metrics[i]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFCBD5E1),
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = item.value,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                    if (i < metrics.lastIndex) {
                        HorizontalDivider(color = Color(0xFF1E2D42))
                    }
                }
            }
        }
    }
}

@Composable
private fun ActivitiesCard(
    activities: List<ActivityItem>,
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
                    color = Color(0xFF38BDF8)
                )
                Text(
                    text = "Toutes disciplines",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFF94A3B8)
                )
            }

            HorizontalDivider(color = Color(0xFF26354D))

            if (activities.isEmpty()) {
                Text(
                    text = "Aucune activité disponible",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF94A3B8)
                )
            } else {
                for (act in activities) {
                    val meta = listOfNotNull(
                        act.type.takeIf { it.isNotBlank() },
                        act.date.takeIf { it.isNotBlank() }
                    ).joinToString(" • ")

                    val stats = listOfNotNull(
                        act.distanceKm.takeIf { it.isNotBlank() },
                        act.paceOrSpeed.takeIf { it.isNotBlank() },
                        act.elevationM.takeIf { it.isNotBlank() },
                        act.hrAvg.takeIf { it.isNotBlank() },
                        act.calories.takeIf { it.isNotBlank() }
                    ).joinToString(" • ")

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (meta.isNotBlank()) {
                                Text(
                                    text = meta,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF38BDF8)
                                )
                            }
                            Text(
                                text = act.title,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                            if (stats.isNotBlank()) {
                                Text(
                                    text = stats,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFE2E8F0)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
yMedium,
                    color = Color(0xFF94A3B8)
                )
            } else {
                metrics.forEachIndexed { index, item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFCBD5E1),
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = item.value,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                    if (index < metrics.lastIndex) {
                        HorizontalDivider(color = Color(0xFF1E2D42))
                    }
                }
            }
        }
    }
}

@Composable
private fun ActivitiesSectionCard(
    activities: List<ActivityItem>,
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
                    color = Color(0xFF38BDF8)
                )
                Text(
                    text = "Toutes disciplines",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFF94A3B8)
                )
            }

            HorizontalDivider(color = Color(0xFF26354D))

            if (activities.isEmpty()) {
                Text(
                    text = "Aucune activité disponible",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF94A3B8)
                )
            } else {
                activities.forEach { act ->
                    val badge = listOfNotNull(
                        act.type.takeIf { it.isNotBlank() },
                        act.date.takeIf { it.isNotBlank() }
                    ).joinToString(" • ")

                    val stats = listOfNotNull(
                        act.distanceKm.takeIf { it.isNotBlank() },
                        act.paceOrSpeed.takeIf { it.isNotBlank() },
                        act.elevationM.takeIf { it.isNotBlank() },
                        act.hrAvg.takeIf { it.isNotBlank() },
                        act.calories.takeIf { it.isNotBlank() }
                    ).joinToString(" • ")

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (badge.isNotBlank()) {
                                Text(
                                    text = badge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF38BDF8)
                                )
                            }
                            Text(
                                text = act.title,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                            if (stats.isNotBlank()) {
                                Text(
                                    text = stats,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFE2E8F0)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
