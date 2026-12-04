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
    val lines = payload.summaryText
        .lines()
        .map { it.trim() }
        .filter { it.isNotEmpty() }

    val healthLines = lines.filter { it.startsWith("Santé") }
    val activityLines = lines.filter { !it.startsWith("Santé") }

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

        if (state.isLoading && lines.isEmpty()) {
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

        if (lines.isEmpty()) {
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
        } else if (isLandscape) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.Top
            ) {
                SummarySectionCard(
                    title = "Santé & Biométrie",
                    subtitle = "Dernier relevé",
                    items = healthLines,
                    emptyText = "Aucune donnée santé",
                    modifier = Modifier.weight(1f)
                )
                SummarySectionCard(
                    title = "Activités (${activityLines.size})",
                    subtitle = "Toutes disciplines",
                    items = activityLines,
                    emptyText = "Aucune activité récente",
                    modifier = Modifier.weight(1.5f)
                )
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                SummarySectionCard(
                    title = "Santé & Biométrie",
                    subtitle = "Dernier relevé",
                    items = healthLines,
                    emptyText = "Aucune donnée santé",
                    modifier = Modifier.fillMaxWidth()
                )
                SummarySectionCard(
                    title = "Activités (${activityLines.size})",
                    subtitle = "Toutes disciplines",
                    items = activityLines,
                    emptyText = "Aucune activité récente",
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
private fun SummarySectionCard(
    title: String,
    subtitle: String,
    items: List<String>,
    emptyText: String,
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
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF38BDF8)
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFF94A3B8)
                )
            }

            HorizontalDivider(color = Color(0xFF26354D))

            if (items.isEmpty()) {
                Text(
                    text = emptyText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF94A3B8)
                )
            } else {
                for (line in items) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B))
                    ) {
                        Text(
                            text = line,
                            modifier = Modifier.padding(12.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}
