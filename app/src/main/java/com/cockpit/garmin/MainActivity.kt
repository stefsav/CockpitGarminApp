package com.cockpit.garmin

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel

class CockpitViewModel : ViewModel()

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

