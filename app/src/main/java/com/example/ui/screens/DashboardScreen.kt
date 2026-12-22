package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.core.PersianFormatters
import com.example.model.DailyLog
import com.example.model.FoodEntry
import com.example.model.NutritionCalculator
import com.example.model.UserProfile
import com.example.ui.components.EnergyBalanceRing
import com.example.ui.components.MacroProgressBar
import com.example.ui.theme.BurnCoral
import com.example.ui.theme.CarbsColor
import com.example.ui.theme.FatColor
import com.example.ui.theme.FiberColor
import com.example.ui.theme.ProteinColor
import com.example.ui.theme.WaterBlue
import kotlin.math.roundToInt

@Composable
fun DashboardScreen(
    profile: UserProfile,
    selectedDateKey: String,
    dailyLog: DailyLog?,
    foodEntries: List<FoodEntry>,
    hasHardwareStepSensor: Boolean,
    liveSensorSteps: Long,
    onSelectDate: (String) -> Unit,
    onSyncSensorSteps: (Long) -> Unit,
    onStartSensor: () -> Unit,
    onAddManualSteps: (Long) -> Unit,
    onUpdateWater: (Long) -> Unit,
    onNavigateToNutrition: () -> Unit,
    onNavigateToWorkout: () -> Unit
) {
    val context = LocalContext.current
    val needsActivityPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
    var hasPermission by remember {
        mutableStateOf(
            !needsActivityPermission || ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACTIVITY_RECOGNITION
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
        if (granted) onStartSensor()
    }

    DisposableEffect(hasPermission, hasHardwareStepSensor) {
        if (hasPermission && hasHardwareStepSensor) {
            onStartSensor()
        }
        onDispose { }
    }

    LaunchedEffect(liveSensorSteps) {
        if (liveSensorSteps > 0L) {
            onSyncSensorSteps(liveSensorSteps)
        }
    }

    var showManualStepDialog by remember { mutableStateOf(false) }

    val dateOptions = remember {
        listOf(
            PersianFormatters.todayDateKey(),
            PersianFormatters.dateKeyOffsetDays(-1),
            PersianFormatters.dateKeyOffsetDays(-2)
        )
    }

    val isToday = selectedDateKey == PersianFormatters.todayDateKey()
    val sensorSteps = if (isToday) maxOf(dailyLog?.sensorSteps ?: 0L, liveSensorSteps) else (dailyLog?.sensorSteps ?: 0L)
    val manualSteps = dailyLog?.manualSteps ?: 0L
    val totalSteps = sensorSteps + manualSteps
    val stepCalories = NutritionCalculator.stepCaloriesBurned(totalSteps, profile.weightKg)
    val stepDistanceKm = NutritionCalculator.stepDistanceKm(totalSteps, profile.heightCm)
    val workoutCalories = (dailyLog?.workoutCaloriesBurned ?: 0L).toInt()
    val totalBurned = stepCalories + workoutCalories

    val consumedCalories = foodEntries.sumOf { it.calories }.roundToInt()
    val proteinG = foodEntries.sumOf { it.proteinG }
    val carbsG = foodEntries.sumOf { it.carbsG }
    val fatG = foodEntries.sumOf { it.fatG }
    val fiberG = foodEntries.sumOf { it.fiberG }
    val waterGlasses = dailyLog?.waterGlasses ?: 0L

    val micronutrients = remember(profile, foodEntries) {
        NutritionCalculator.computeMicronutrients(profile, foodEntries)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "سلام، ${profile.displayName}",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    dateOptions.forEach { date ->
                        FilterChip(
                            selected = selectedDateKey == date,
                            onClick = { onSelectDate(date) },
                            label = { Text(PersianFormatters.friendlyDateLabel(date)) }
                        )
                    }
                }
            }
        }

        // 1. Cronometer-style Energy & Macro Card
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "تعادل انرژی روزانه",
                            style = MaterialTheme.typography.titleLarge
                        )
                        FilledTonalButton(
                            onClick = onNavigateToNutrition,
                            modifier = Modifier.testTag("dashboard_add_food_btn")
                        ) {
                            Icon(Icons.Rounded.Restaurant, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("ثبت غذا")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        EnergyBalanceRing(
                            consumedCalories = consumedCalories,
                            burnedCalories = totalBurned,
                            targetCalories = profile.dailyCalorieTarget.toInt()
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            EnergyStatLine("هدف پایه", "${PersianFormatters.formatLong(profile.dailyCalorieTarget)} kcal")
                            EnergyStatLine("دریافتی غذا", "${PersianFormatters.formatInt(consumedCalories)} kcal")
                            EnergyStatLine(
                                "سوخته (قدم + تمرین)",
                                "${PersianFormatters.formatInt(totalBurned)} kcal",
                                highlightCoral = true
                            )
                        }
                    }

                    MacroProgressBar(
                        label = "پروتئین",
                        consumedG = proteinG,
                        targetG = profile.proteinTargetG.toInt(),
                        barColor = ProteinColor
                    )
                    MacroProgressBar(
                        label = "کربوهیدرات",
                        consumedG = carbsG,
                        targetG = profile.carbsTargetG.toInt(),
                        barColor = CarbsColor
                    )
                    MacroProgressBar(
                        label = "چربی",
                        consumedG = fatG,
                        targetG = profile.fatTargetG.toInt(),
                        barColor = FatColor
                    )
                    MacroProgressBar(
                        label = "فیبر غذایی",
                        consumedG = fiberG,
                        targetG = profile.fiberTargetG.toInt(),
                        barColor = FiberColor
                    )
                }
            }
        }

        // 2. Step Counter Card
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DirectionsWalk,
                                    contentDescription = "قدم‌شمار",
                                    tint = BurnCoral,
                                    modifier = Modifier.padding(8.dp)
                                )
                            }
                            Column {
                                Text("قدم‌شمار امروز", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "${PersianFormatters.formatDecimal(stepDistanceKm, 2)} کیلومتر • ${PersianFormatters.formatInt(stepCalories)} کالری",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(
                            text = "${PersianFormatters.formatLong(totalSteps)} / ${PersianFormatters.formatLong(profile.dailyStepGoal)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    val stepProgress = (totalSteps.toFloat() / profile.dailyStepGoal.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
                    LinearProgressIndicator(
                        progress = { stepProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(50.dp)),
                        color = BurnCoral,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )

                    if (needsActivityPermission && !hasPermission) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.step_permission_rationale),
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Button(
                                    onClick = {
                                        permissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
                                    },
                                    modifier = Modifier.testTag("grant_step_permission_btn")
                                ) {
                                    Text(stringResource(R.string.step_permission_grant))
                                }
                            }
                        }
                    } else if (!hasHardwareStepSensor) {
                        Text(
                            text = stringResource(R.string.step_no_sensor),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onAddManualSteps(1000L) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("add_1000_steps_btn")
                        ) {
                            Text("+ ۱۰۰۰ قدم")
                        }
                        OutlinedButton(
                            onClick = { showManualStepDialog = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("custom_steps_btn")
                        ) {
                            Text("ثبت پیاده‌روی")
                        }
                    }
                }
            }
        }

        // 3. Water & Workout Quick Actions Row
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.size(42.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WaterDrop,
                                contentDescription = "آب مصرفی",
                                tint = WaterBlue,
                                modifier = Modifier.padding(9.dp)
                            )
                        }
                        Column {
                            Text("آب مصرفی امروز", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${PersianFormatters.formatLong(waterGlasses)} از ${PersianFormatters.formatLong(profile.waterTargetGlasses)} لیوان",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { onUpdateWater((waterGlasses - 1L).coerceAtLeast(0L)) },
                            modifier = Modifier.testTag("water_minus_btn")
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = "کاهش آب", modifier = Modifier.size(22.dp))
                        }
                        IconButton(
                            onClick = { onUpdateWater(waterGlasses + 1L) },
                            modifier = Modifier.testTag("water_plus_btn")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "افزودن لیوان آب", modifier = Modifier.size(22.dp))
                        }
                    }
                }
            }
        }

        // 4. Key Micronutrients & Workout Callout
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Science, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("وضعیت ریزمغذی‌های کلیدی", style = MaterialTheme.typography.titleMedium)
                        }
                        TextButton(onClick = onNavigateToNutrition) {
                            Text("مشاهده کامل")
                        }
                    }

                    val top4 = micronutrients.take(4)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        top4.forEach { micro ->
                            val pct = PersianFormatters.formatPercent(micro.consumed, micro.target)
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "${PersianFormatters.formatInt(pct)}٪",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = micro.nameFa,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    Button(
                        onClick = onNavigateToWorkout,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("dashboard_workout_cta"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Rounded.FitnessCenter, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("رفتن به برنامه تمرینی امروز")
                    }
                }
            }
        }
    }

    if (showManualStepDialog) {
        var stepInput by remember { mutableStateOf("2500") }
        AlertDialog(
            onDismissRequest = { showManualStepDialog = false },
            title = { Text("ثبت پیاده‌روی دستی") },
            text = {
                OutlinedTextField(
                    value = stepInput,
                    onValueChange = { stepInput = it.filter(Char::isDigit).take(6) },
                    label = { Text("تعداد قدم") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    val steps = stepInput.toLongOrNull() ?: 0L
                    if (steps > 0L) onAddManualSteps(steps)
                    showManualStepDialog = false
                }) {
                    Text("ثبت")
                }
            },
            dismissButton = {
                TextButton(onClick = { showManualStepDialog = false }) {
                    Text("انصراف")
                }
            }
        )
    }
}

@Composable
private fun EnergyStatLine(
    label: String,
    value: String,
    highlightCoral: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (highlightCoral) {
                Icon(
                    imageVector = Icons.Rounded.LocalFireDepartment,
                    contentDescription = null,
                    tint = BurnCoral,
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                color = if (highlightCoral) BurnCoral else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
