package com.example.myapplication.ui.weather

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.myapplication.appfunctions.WeatherAppFunctions
import com.example.myapplication.voice.VoiceEvent
import com.example.myapplication.voice.VoiceUiState
import com.example.myapplication.voice.VoiceViewModel
import kotlinx.coroutines.flow.Flow

/**
 * State and callbacks for the in-app voice assistant, scoped to the current ViewModel store.
 */
data class VoiceUiActions(
    val state: VoiceUiState,
    val events: Flow<VoiceEvent>,
    val requestMic: () -> Unit,
    val stopListening: () -> Unit,
    val dismiss: () -> Unit,
    val submitText: (String) -> Unit
)

/**
 * Shows the app's single voice flow. The permission request and text fallback live here so the
 * navigation host stays small.
 */
@Composable
fun rememberVoiceUi(weatherFunctions: WeatherAppFunctions): VoiceUiActions {
    val context = LocalContext.current
    val viewModel: VoiceViewModel = viewModel(
        factory = VoiceViewModelFactory(
            application = context.applicationContext as Application,
            weatherFunctions = weatherFunctions
        )
    )
    val state by viewModel.uiState.collectAsState()

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.startListening()
        } else {
            viewModel.onPermissionDenied()
        }
    }

    val requestMic: () -> Unit = {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        if (granted) {
            viewModel.startListening()
        } else {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    return VoiceUiActions(
        state = state,
        events = viewModel.events,
        requestMic = requestMic,
        stopListening = viewModel::stopListening,
        dismiss = viewModel::dismiss,
        submitText = viewModel::handleTypedCommand
    )
}

@Suppress("UNCHECKED_CAST")
class VoiceViewModelFactory(
    private val application: Application,
    private val weatherFunctions: WeatherAppFunctions
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(VoiceViewModel::class.java)) {
            return VoiceViewModel(application, weatherFunctions) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
