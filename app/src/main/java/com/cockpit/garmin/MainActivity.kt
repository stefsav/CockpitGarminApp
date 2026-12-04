package com.cockpit.garmin

import android.app.Application
import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class CockpitViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = CockpitRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(
        CockpitUiState(
            isLoading = false,
            payload = repository.loadCached() ?: CockpitPayload()
        )
    )
    val uiState: StateFlow<CockpitUiState> = _uiState.asStateFlow()

    fun refresh(endpointUrl: String) {
        if (endpointUrl.isBlank()) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            val result = repository.fetchAndCache(endpointUrl)
            result.fold(
                onSuccess = { parsedPayload ->
                    _uiState.value = CockpitUiState(
                        isLoading = false,
                        payload = parsedPayload
                    )
                },
                onFailure = { err ->
                    val fallback = _uiState.value.payload
                    val msg = err.localizedMessage ?: "connexion impossible"
                    _uiState.value = CockpitUiState(
                        isLoading = false,
                        payload = CockpitPayload(
                            summaryText = "Erreur : $msg",
                            rawJson = fallback.rawJson,
                            health = fallback.health,
                            activities = fallback.activities,
                            totalDistanceKm = fallback.totalDistanceKm,
                            totalElevationGainM = fallback.totalElevationGainM
                        )
                    )
                }
            )
        }
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        val endpointUrl = "https://script.google.com/macros/s/AKfycbxcKmQCfayY6NSV-rSWoszJAKeHjNxZRYAfC-NPEzPxUOG_1R98BNu2A0wKPT06ukaf/exec"

        setContent {
            Surface(color = Color(0xFF0B1220)) {
                MaterialTheme {
                    val vm: CockpitViewModel = viewModel()
                    CockpitScreen(
                        viewModel = vm,
                        endpointUrl = endpointUrl
                    )
                }
            }
        }
    }
}
