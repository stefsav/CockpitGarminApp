package com.cockpit.garmin

import android.Manifest
import android.app.Application
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cockpit.garmin.fasting.FastingForegroundService
import com.cockpit.garmin.fasting.FastingStorage
import com.cockpit.garmin.fasting.formatFastingElapsed
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

data class FastingUiState(
    val isActive: Boolean = false,
    val startEpochMs: Long = 0L,
    val elapsedText: String = "00h 00m 00s"
)

class CockpitViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = CockpitRepository(application.applicationContext)
    private val fastingStorage = FastingStorage(application.applicationContext)

    private val _garminTraces = MutableStateFlow(repository.loadCachedGarminTraces())
    val garminTraces = _garminTraces.asStateFlow()

    private val _fastingState = MutableStateFlow(readFastingState())
    val fastingState: StateFlow<FastingUiState> = _fastingState.asStateFlow()

    private val _uiState = MutableStateFlow(
        CockpitUiState(
            isLoading = false,
            payload = repository.loadCached() ?: CockpitPayload()
        )
    )
    val uiState: StateFlow<CockpitUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            while (true) {
                _fastingState.value = readFastingState()
                delay(1_000L)
            }
        }
    }

    private fun readFastingState(): FastingUiState {
        val active = fastingStorage.isActive && fastingStorage.startEpochMs > 0L
        val elapsed = if (active) {
            formatFastingElapsed(fastingStorage.startEpochMs, System.currentTimeMillis())
        } else {
            "00h 00m 00s"
        }
        return FastingUiState(
            isActive = active,
            startEpochMs = fastingStorage.startEpochMs,
            elapsedText = elapsed
        )
    }

    fun startFasting(startEpochMs: Long = System.currentTimeMillis()) {
        FastingForegroundService.startFasting(getApplication(), startEpochMs)
        _fastingState.value = readFastingState()
    }

    fun stopFasting() {
        FastingForegroundService.stopFasting(getApplication())
        _fastingState.value = readFastingState()
    }

    fun reloadFromCache() {
        val cached = repository.loadCached() ?: return
        _uiState.value = _uiState.value.copy(payload = cached)
        _garminTraces.value = repository.loadCachedGarminTraces()
        _fastingState.value = readFastingState()
    }

    fun refresh(endpointUrl: String) {
        if (endpointUrl.isBlank()) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)

            val fetchedTraces: Map<String, CockpitRepository.GarminTrace> =
                repository.fetchGarminTraces().getOrDefault(emptyMap())
            if (fetchedTraces.isNotEmpty()) {
                _garminTraces.value = fetchedTraces
            }

            val result = repository.fetchAndCache(endpointUrl)
            result.fold(
                onSuccess = { parsedPayload ->
                    val current = _uiState.value.payload
                    val mergedPayload = parsedPayload.copy(
                        health = if (parsedPayload.health.date.isNotBlank() ||
                            parsedPayload.health.sleepHours.isNotBlank() ||
                            parsedPayload.health.nutritionCaloriesKcal.isNotBlank()
                        ) {
                            parsedPayload.health
                        } else {
                            current.health
                        },
                        activities = parsedPayload.activities.ifEmpty { current.activities },
                        disciplines = parsedPayload.disciplines.ifEmpty { current.disciplines },
                        agenda = if (parsedPayload.agenda.nameDay.isNotBlank() ||
                            parsedPayload.agenda.schoolHolidays.isNotBlank() ||
                            parsedPayload.agenda.goals.isNotEmpty()
                        ) {
                            parsedPayload.agenda
                        } else {
                            current.agenda
                        },
                        weatherSaintMaurice = if (parsedPayload.weatherSaintMaurice.slots.isNotEmpty()) {
                            parsedPayload.weatherSaintMaurice
                        } else {
                            current.weatherSaintMaurice
                        },
                        weatherGrasse = if (parsedPayload.weatherGrasse.slots.isNotEmpty()) {
                            parsedPayload.weatherGrasse
                        } else {
                            current.weatherGrasse
                        },
                        rawJson = parsedPayload.rawJson.ifBlank { current.rawJson },
                        totalDistanceKm = if (parsedPayload.totalDistanceKm > 0.0) {
                            parsedPayload.totalDistanceKm
                        } else {
                            current.totalDistanceKm
                        },
                        totalElevationGainM = if (parsedPayload.totalElevationGainM > 0) {
                            parsedPayload.totalElevationGainM
                        } else {
                            current.totalElevationGainM
                        }
                    )
                    _uiState.value = CockpitUiState(
                        isLoading = false,
                        payload = mergedPayload
                    )
                },
                onFailure = { err ->
                    val fallback = _uiState.value.payload
                    val msg = err.localizedMessage ?: "connexion impossible"
                    _uiState.value = CockpitUiState(
                        isLoading = false,
                        payload = fallback.copy(
                            summaryText = "Erreur : $msg"
                        )
                    )
                }
            )
        }
    }
}

class MainActivity : ComponentActivity() {

    private var pendingStartFasting = false

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            val shouldStart = pendingStartFasting
            pendingStartFasting = false
            if (isGranted && shouldStart) {
                FastingForegroundService.startFasting(this)
            }
        }

    private fun startFastingWithPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                pendingStartFasting = true
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }
        FastingForegroundService.startFasting(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR
        val endpointUrl = "https://script.google.com/macros/s/AKfycbxcKmQCfayY6NSV-rSWoszJAKeHjNxZRYAfC-NPEzPxUOG_1R98BNu2A0wKPT06ukaf/exec"

        CockpitSyncWorker.schedulePeriodicSync(
            context = this,
            endpointUrl = endpointUrl,
            intervalMinutes = 15L
        )

                setContent {
            Surface(color = Color(0xFF0B1220)) {
                MaterialTheme {
                    val vm: CockpitViewModel = viewModel()
                    val fastingState by vm.fastingState.collectAsState()

                    Column {
                        FastingControlCard(
                            state = fastingState,
                            onStart = {
                                startFastingWithPermission()
                                vm.reloadFromCache()
                            },
                            onStop = {
                                vm.stopFasting()
                            }
                        )
                        CockpitScreen(
                            viewModel = vm,
                            endpointUrl = endpointUrl
                        )
                    }
                    )
                }
            }
        }
    }
    @androidx.compose.runtime.Composable
fun FastingControlCard(
    state: FastingUiState,
    onStart: () -> Unit,
    onStop: () -> Unit
) {
    Card(
        colors = CardDefaults.CardColors(containerColor = Color(0xFF131D33))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = if (state.isActive) "JEÛNE EN COURS" else "JEÛNE INACTIF",
                style = androidx.compose.material3.MaterialTheme.typography.labelMedium,
                color = Color(0xFF93C5FD)
            )
            Text(
                text = if (state.isActive) state.elapsedText else "--h --m --s",
                style = androidx.compose.material3.MaterialTheme.typography.headlineSmall,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!state.isActive) {
                    Button(onClick = onStart) { Text("Démarrer") }
                } else {
                    Button(onClick = onStop) { Text("Arrêter") }
                }
            }
        }
    }
}

}
