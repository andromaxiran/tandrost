package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.configureAppCheck
import com.example.data.AiCoachService
import com.example.data.FitnessRepository
import com.example.data.local.TandorostDatabase
import com.example.sensor.StepSensorTracker
import com.example.ui.screens.MainShell
import com.example.ui.theme.TandorostTheme
import com.example.viewmodel.TandorostViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure App Check for Firebase AI Logic before UI or AI calls
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            TandorostTheme {
                TandorostAppRoot()
            }
        }
    }
}

@Composable
fun TandorostAppRoot() {
    val context = LocalContext.current
    val stepTracker = remember(context) { StepSensorTracker(context) }
    val liveSensorSteps by stepTracker.todaySensorSteps.collectAsStateWithLifecycle()

    DisposableEffect(stepTracker) {
        onDispose { stepTracker.stopListening() }
    }

    val viewModel: TandorostViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val db = TandorostDatabase.getInstance(app)
                TandorostViewModel(
                    repository = FitnessRepository(db),
                    aiCoachService = AiCoachService(),
                    currentUserId = "local_user",
                    defaultDisplayName = "ورزشکار"
                )
            }
        }
    )

    MainShell(
        viewModel = viewModel,
        defaultDisplayName = "ورزشکار",
        hasHardwareStepSensor = stepTracker.hasHardwareSensor,
        liveSensorSteps = liveSensorSteps,
        onStartSensor = { stepTracker.startListening() }
    )
}
