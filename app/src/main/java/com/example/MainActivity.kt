package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.authStateFlow
import com.example.auth.signOut
import com.example.core.configureAppCheck
import com.example.data.AiCoachService
import com.example.data.FitnessRepository
import com.example.sensor.StepSensorTracker
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.MainShell
import com.example.ui.theme.TandorostTheme
import com.example.viewmodel.TandorostViewModel
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Step 1: Configure App Check with launch intent before any UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        // Step 2: Enable Edge-to-Edge UI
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
    val isFirebaseInitialized = remember(context) {
        try {
            FirebaseApp.getApps(context).isNotEmpty() || FirebaseApp.initializeApp(context) != null
        } catch (_: Exception) {
            false
        }
    }
    if (!isFirebaseInitialized) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "پیکربندی Firebase در این نسخه یافت نشد",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "برای اجرای ورود با گوگل و ذخیره ابری، فایل app/google-services.json باید هنگام ساخت APK وجود داشته باشد.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 12.dp)
                )
            }
        }
        return
    }

    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = { /* AuthStateListener drives navigation cleanly */ })
    } else {
        val uid = user.uid
        val displayName = user.displayName.orEmpty()
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        val credentialManager = remember(context) { CredentialManager.create(context) }
        val stepTracker = remember(context) { StepSensorTracker(context) }
        val liveSensorSteps by stepTracker.todaySensorSteps.collectAsStateWithLifecycle()

        DisposableEffect(stepTracker) {
            onDispose { stepTracker.stopListening() }
        }

        key(uid) {
            val viewModel: TandorostViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        TandorostViewModel(
                            repository = FitnessRepository(db),
                            aiCoachService = AiCoachService(),
                            currentUserId = uid,
                            defaultDisplayName = displayName
                        )
                    }
                }
            )

            MainShell(
                viewModel = viewModel,
                defaultDisplayName = displayName,
                hasHardwareStepSensor = stepTracker.hasHardwareSensor,
                liveSensorSteps = liveSensorSteps,
                onStartSensor = { stepTracker.startListening() },
                onSignOut = {
                    stepTracker.stopListening()
                    signOut(credentialManager = credentialManager, scope = scope)
                }
            )
        }
    }
}
