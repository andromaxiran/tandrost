package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DirectionsRun
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.UiState
import com.example.viewmodel.TandorostViewModel

private data class NavTab(
    val titleRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
)

private val mainTabs = listOf(
    NavTab(R.string.nav_today, Icons.Rounded.DirectionsRun, Icons.Outlined.DirectionsRun, "tab_today"),
    NavTab(R.string.nav_nutrition, Icons.Rounded.Restaurant, Icons.Outlined.Restaurant, "tab_nutrition"),
    NavTab(R.string.nav_workout, Icons.Rounded.FitnessCenter, Icons.Outlined.FitnessCenter, "tab_workout"),
    NavTab(R.string.nav_profile, Icons.Rounded.Person, Icons.Outlined.Person, "tab_profile")
)

@Composable
fun MainShell(
    viewModel: TandorostViewModel,
    defaultDisplayName: String,
    hasHardwareStepSensor: Boolean,
    liveSensorSteps: Long,
    onStartSensor: () -> Unit,
    onSignOut: () -> Unit
) {
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val dailyLogState by viewModel.dailyLogState.collectAsStateWithLifecycle()
    val recentLogsState by viewModel.recentDailyLogsState.collectAsStateWithLifecycle()
    val foodEntriesState by viewModel.foodEntriesState.collectAsStateWithLifecycle()
    val workoutPlansState by viewModel.workoutPlansState.collectAsStateWithLifecycle()
    val workoutLogsState by viewModel.workoutLogsState.collectAsStateWithLifecycle()
    val selectedDateKey by viewModel.selectedDateKey.collectAsStateWithLifecycle()
    val aiFoodState by viewModel.aiFoodState.collectAsStateWithLifecycle()
    val aiWorkoutState by viewModel.aiWorkoutState.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var isEditingProfile by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    when (val pState = profileState) {
        is UiState.Loading -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        }
        is UiState.Error -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = pState.message,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.error
                )
                Button(
                    onClick = onSignOut,
                    modifier = Modifier.padding(top = 16.dp)
                ) {
                    Text(stringResource(R.string.sign_out))
                }
            }
        }
        is UiState.Success -> {
            val profile = pState.data
            if (profile == null || !profile.onboardingCompleted || isEditingProfile) {
                if (isEditingProfile) {
                    BackHandler { isEditingProfile = false }
                }
                OnboardingScreen(
                    existingProfile = profile,
                    defaultName = defaultDisplayName,
                    onSaveProfile = { name, age, gender, height, weight, activity, goal, equipment, days ->
                        viewModel.saveOnboardingOrProfile(
                            displayName = name,
                            age = age,
                            gender = gender,
                            heightCm = height,
                            weightKg = weight,
                            activityLevel = activity,
                            goal = goal,
                            equipment = equipment,
                            workoutDaysPerWeek = days,
                            onComplete = { isEditingProfile = false }
                        )
                    }
                )
            } else {
                val dailyLog = (dailyLogState as? UiState.Success)?.data
                val foodEntries = (foodEntriesState as? UiState.Success)?.data.orEmpty()
                val recentLogs = (recentLogsState as? UiState.Success)?.data.orEmpty()
                val workoutPlans = (workoutPlansState as? UiState.Success)?.data.orEmpty()
                val workoutLogs = (workoutLogsState as? UiState.Success)?.data.orEmpty()

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 600.dp

                    Scaffold(
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        contentWindowInsets = WindowInsets.safeDrawing,
                        bottomBar = {
                            if (!useRail) {
                                NavigationBar(
                                    windowInsets = WindowInsets.navigationBars
                                ) {
                                    mainTabs.forEachIndexed { idx, tab ->
                                        val selected = selectedTab == idx
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { selectedTab = idx },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = stringResource(tab.titleRes)
                                                )
                                            },
                                            label = { Text(stringResource(tab.titleRes)) },
                                            modifier = Modifier.testTag(tab.tag)
                                        )
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            if (useRail) {
                                NavigationRail {
                                    mainTabs.forEachIndexed { idx, tab ->
                                        val selected = selectedTab == idx
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = { selectedTab = idx },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = stringResource(tab.titleRes)
                                                )
                                            },
                                            label = { Text(stringResource(tab.titleRes)) },
                                            modifier = Modifier.testTag(tab.tag)
                                        )
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                Box(modifier = Modifier.widthIn(max = 760.dp)) {
                                    when (selectedTab) {
                                        0 -> DashboardScreen(
                                            profile = profile,
                                            selectedDateKey = selectedDateKey,
                                            dailyLog = dailyLog,
                                            foodEntries = foodEntries,
                                            hasHardwareStepSensor = hasHardwareStepSensor,
                                            liveSensorSteps = liveSensorSteps,
                                            onSelectDate = viewModel::selectDate,
                                            onSyncSensorSteps = viewModel::syncHardwareSteps,
                                            onStartSensor = onStartSensor,
                                            onAddManualSteps = viewModel::addManualSteps,
                                            onUpdateWater = viewModel::updateWaterGlasses,
                                            onNavigateToNutrition = { selectedTab = 1 },
                                            onNavigateToWorkout = { selectedTab = 2 }
                                        )
                                        1 -> NutritionScreen(
                                            profile = profile,
                                            foodEntries = foodEntries,
                                            aiFoodState = aiFoodState,
                                            onLogFood = viewModel::logFoodFromCatalog,
                                            onDeleteFoodEntry = viewModel::deleteFoodEntry,
                                            onEstimateFoodWithAi = viewModel::estimateFoodWithAi,
                                            onResetAiEstimate = viewModel::resetAiFoodEstimate
                                        )
                                        2 -> WorkoutScreen(
                                            profile = profile,
                                            plans = workoutPlans,
                                            aiWorkoutState = aiWorkoutState,
                                            onGenerateAiPlan = { focus -> viewModel.generateAiWorkoutPlan(profile, focus) },
                                            onUpdateExercise = viewModel::updateExerciseInPlan,
                                            onAddExercise = viewModel::addExerciseToDay,
                                            onCompleteWorkout = viewModel::logWorkoutCompletion
                                        )
                                        else -> ProfileScreen(
                                            profile = profile,
                                            recentLogs = recentLogs,
                                            workoutLogs = workoutLogs,
                                            onEditProfile = { isEditingProfile = true },
                                            onSignOut = onSignOut
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
