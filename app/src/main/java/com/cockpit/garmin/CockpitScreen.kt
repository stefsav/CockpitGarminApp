package com.cockpit.garmin

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

data class CockpitPayload(
    val summaryText: String = "",
    val rawJson: String = ""
)

data class CockpitUiState(
    val isLoading: Boolean = false,
    val payload: CockpitPayload = CockpitPayload()
)

class CockpitViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(CockpitUiState())
    val uiState: StateFlow<CockpitUiState> = _uiState.asStateFlow()

    fun refresh(endpointUrl: String) {
        if (endpointUrl.isBlank()) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            val result = withContext(Dispatchers.IO) {
                fetchEndpoint(endpointUrl)
            }
            _uiState.value = CockpitUiState(
                isLoading = false,
                payload = result
            )
        }
    }

    private fun fetchEndpoint(endpointUrl: String): CockpitPayload {
        return try {
            val url = URL(endpointUrl)
            val connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10000
                readTimeout = 10000
            }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = if (stream != null) {
                BufferedReader(InputStreamReader(stream)).use { it.readText() }
            } else {
                ""
            }
            connection.disconnect()

            if (code in 200..299) {
                CockpitPayload(
                    summaryText = "Synchronisé (HTTP $code)",
                    rawJson = body
                )
            } else {
                CockpitPayload(
                    summaryText = "Erreur réseau (HTTP $code)",
                    rawJson = body
                )
            }
        } catch (e: Exception) {
            CockpitPayload(
                summaryText = "Erreur : ${e.localizedMessage ?: "connexion impossible"}",
                rawJson = ""
            )
        }
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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

