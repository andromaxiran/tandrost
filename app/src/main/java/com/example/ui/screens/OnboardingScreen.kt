package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.PersianFormatters
import com.example.model.ActivityLevel
import com.example.model.EquipmentType
import com.example.model.FitnessGoal
import com.example.model.Gender
import com.example.model.NutritionCalculator
import com.example.model.UserProfile
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    existingProfile: UserProfile?,
    defaultName: String,
    onSaveProfile: (
        displayName: String,
        age: Int,
        gender: Gender,
        heightCm: Double,
        weightKg: Double,
        activityLevel: ActivityLevel,
        goal: FitnessGoal,
        equipment: EquipmentType,
        workoutDaysPerWeek: Int
    ) -> Unit
) {
    var name by remember(existingProfile) {
        mutableStateOf(existingProfile?.displayName?.ifBlank { defaultName } ?: defaultName.ifBlank { "ورزشکار" })
    }
    var ageText by remember(existingProfile) {
        mutableStateOf((existingProfile?.age ?: 28L).toString())
    }
    var heightText by remember(existingProfile) {
        mutableStateOf((existingProfile?.heightCm ?: 172.0).roundToInt().toString())
    }
    var weightText by remember(existingProfile) {
        mutableStateOf((existingProfile?.weightKg ?: 70.0).toString())
    }
    var gender by remember(existingProfile) {
        mutableStateOf(Gender.fromRaw(existingProfile?.gender))
    }
    var activityLevel by remember(existingProfile) {
        mutableStateOf(ActivityLevel.fromRaw(existingProfile?.activityLevel))
    }
    var goal by remember(existingProfile) {
        mutableStateOf(FitnessGoal.fromRaw(existingProfile?.goal))
    }
    var equipment by remember(existingProfile) {
        mutableStateOf(EquipmentType.fromRaw(existingProfile?.equipment))
    }
    var workoutDays by remember(existingProfile) {
        mutableFloatStateOf((existingProfile?.workoutDaysPerWeek ?: 4L).toFloat())
    }

    val age = ageText.toIntOrNull()?.coerceIn(13, 110) ?: 28
    val height = heightText.toDoubleOrNull()?.coerceIn(100.0, 250.0) ?: 172.0
    val weight = weightText.toDoubleOrNull()?.coerceIn(30.0, 250.0) ?: 70.0
    val previewTargets = NutritionCalculator.computeTargets(age, gender, height, weight, activityLevel, goal)

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 600.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (existingProfile == null) {
                    Image(
                        painter = painterResource(id = R.drawable.img_auth_hero),
                        contentDescription = "تصویر خوش‌آمدگویی تندرست",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(RoundedCornerShape(24.dp)),
                        contentScale = ContentScale.Crop
                    )
                }
                Text(
                    text = if (existingProfile == null) "به تندرست خوش آمدید" else "تنظیم مشخصات و اهداف شخصی",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "تندرست بر اساس اطلاعات بدنی شما، بودجه کالری، نیاز ریزمغذی‌ها و برنامه تمرینی اختصاصی را محاسبه می‌کند.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("نام نمایشی") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_name_input")
                )

                Text("جنسیت", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Gender.entries.forEach { item ->
                        FilterChip(
                            selected = gender == item,
                            onClick = { gender = item },
                            label = { Text(item.titleFa) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = ageText,
                        onValueChange = { ageText = it.filter(Char::isDigit).take(3) },
                        label = { Text("سن") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = heightText,
                        onValueChange = { heightText = it.filter(Char::isDigit).take(3) },
                        label = { Text("قد (cm)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = weightText,
                        onValueChange = { weightText = it },
                        label = { Text("وزن (kg)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text("هدف اصلی شما", style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FitnessGoal.entries.forEach { item ->
                        FilterChip(
                            selected = goal == item,
                            onClick = { goal = item },
                            label = { Text(item.titleFa) }
                        )
                    }
                }

                Text("سطح تحرک روزانه", style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ActivityLevel.entries.forEach { item ->
                        FilterChip(
                            selected = activityLevel == item,
                            onClick = { activityLevel = item },
                            label = { Text(item.titleFa) }
                        )
                    }
                }

                Text("تجهیزات تمرینی", style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EquipmentType.entries.forEach { item ->
                        FilterChip(
                            selected = equipment == item,
                            onClick = { equipment = item },
                            label = { Text(item.titleFa) }
                        )
                    }
                }

                Column {
                    Text(
                        text = "روزهای تمرین در هفته: ${PersianFormatters.formatInt(workoutDays.roundToInt())} روز",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Slider(
                        value = workoutDays,
                        onValueChange = { workoutDays = it },
                        valueRange = 2f..6f,
                        steps = 3
                    )
                }

                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    ),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "برآورد اهداف روزانه شما",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "کالری هدف: ${PersianFormatters.formatInt(previewTargets.dailyCalorieTarget)} کیلوکالری  •  قدم هدف: ${PersianFormatters.formatInt(previewTargets.dailyStepGoal)} قدم",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "پروتئین ${PersianFormatters.formatInt(previewTargets.proteinTargetG)} گرم  •  کربوهیدرات ${PersianFormatters.formatInt(previewTargets.carbsTargetG)} گرم  •  چربی ${PersianFormatters.formatInt(previewTargets.fatTargetG)} گرم",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                Button(
                    onClick = {
                        onSaveProfile(
                            name,
                            age,
                            gender,
                            height,
                            weight,
                            activityLevel,
                            goal,
                            equipment,
                            workoutDays.roundToInt().coerceIn(2, 6)
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("save_onboarding_button"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        text = "ذخیره و ورود به برنامه",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = stringResource(R.string.developer_credit),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
