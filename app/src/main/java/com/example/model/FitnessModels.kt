package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlin.math.roundToInt

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class Gender(val titleFa: String) {
    MALE("آقا"),
    FEMALE("خانم");

    companion object {
        fun fromRaw(raw: String?): Gender =
            entries.firstOrNull { it.name == raw } ?: MALE
    }
}

enum class ActivityLevel(val titleFa: String, val multiplier: Double) {
    SEDENTARY("کم‌تحرک (کار پشت‌میزی)", 1.2),
    LIGHT("تحرک سبک (۱ تا ۳ روز ورزش)", 1.375),
    MODERATE("تحرک متوسط (۳ تا ۵ روز ورزش)", 1.55),
    ACTIVE("پرتحرک (۶ تا ۷ روز ورزش)", 1.725),
    VERY_ACTIVE("ورزشکار حرفه‌ای", 1.9);

    companion object {
        fun fromRaw(raw: String?): ActivityLevel =
            entries.firstOrNull { it.name == raw } ?: MODERATE
    }
}

enum class FitnessGoal(val titleFa: String, val calorieDelta: Int) {
    LOSE_WEIGHT("کاهش وزن و چربی‌سوزی", -450),
    MAINTAIN("تناسب اندام و حفظ وزن", 0),
    BUILD_MUSCLE("عضله‌سازی و افزایش حجم", 300),
    ENDURANCE("افزایش استقامت و آمادگی", 150);

    companion object {
        fun fromRaw(raw: String?): FitnessGoal =
            entries.firstOrNull { it.name == raw } ?: MAINTAIN
    }
}

enum class EquipmentType(val titleFa: String) {
    BODYWEIGHT("تمرین در منزل (بدون وسیله)"),
    DUMBBELLS("منزل با دمبل و کش"),
    FULL_GYM("باشگاه مجهز");

    companion object {
        fun fromRaw(raw: String?): EquipmentType =
            entries.firstOrNull { it.name == raw } ?: BODYWEIGHT
    }
}

enum class MealType(val titleFa: String) {
    BREAKFAST("صبحانه"),
    LUNCH("ناهار"),
    DINNER("شام"),
    SNACK("میان‌وعده");

    companion object {
        fun fromRaw(raw: String?): MealType =
            entries.firstOrNull { it.name == raw } ?: SNACK
    }
}

enum class FoodSourceType(val titleFa: String) {
    CATALOG("بانک غذا"),
    AI_ESTIMATE("تخمین هوشمند"),
    CUSTOM("ثبت دستی");

    companion object {
        fun fromRaw(raw: String?): FoodSourceType =
            entries.firstOrNull { it.name == raw } ?: CATALOG
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val age: Long = 28L,
    val gender: String = Gender.MALE.name,
    val heightCm: Double = 175.0,
    val weightKg: Double = 75.0,
    val activityLevel: String = ActivityLevel.MODERATE.name,
    val goal: String = FitnessGoal.MAINTAIN.name,
    val equipment: String = EquipmentType.BODYWEIGHT.name,
    val workoutDaysPerWeek: Long = 4L,
    val dailyStepGoal: Long = 8000L,
    val dailyCalorieTarget: Long = 2100L,
    val proteinTargetG: Long = 130L,
    val carbsTargetG: Long = 240L,
    val fatTargetG: Long = 68L,
    val fiberTargetG: Long = 30L,
    val waterTargetGlasses: Long = 8L,
    val onboardingCompleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DailyLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val sensorSteps: Long = 0L,
    val manualSteps: Long = 0L,
    val waterGlasses: Long = 0L,
    val workoutCaloriesBurned: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val totalSteps: Long get() = (sensorSteps + manualSteps).coerceAtLeast(0L)
}

@Keep
@IgnoreExtraProperties
data class FoodEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val mealType: String = MealType.LUNCH.name,
    val foodName: String = "",
    val servingLabel: String = "",
    val servings: Double = 1.0,
    val calories: Double = 0.0,
    val proteinG: Double = 0.0,
    val carbsG: Double = 0.0,
    val fatG: Double = 0.0,
    val fiberG: Double = 0.0,
    val vitAMcg: Double = 0.0,
    val vitCMg: Double = 0.0,
    val vitDMcg: Double = 0.0,
    val vitB12Mcg: Double = 0.0,
    val ironMg: Double = 0.0,
    val calciumMg: Double = 0.0,
    val potassiumMg: Double = 0.0,
    val magnesiumMg: Double = 0.0,
    val zincMg: Double = 0.0,
    val sodiumMg: Double = 0.0,
    val sourceType: String = FoodSourceType.CATALOG.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WorkoutExercise(
    val name: String = "",
    val muscleGroup: String = "",
    val sets: Long = 3L,
    val reps: String = "12",
    val restSeconds: Long = 60L,
    val notes: String = ""
)

@Keep
@IgnoreExtraProperties
data class WorkoutDay(
    val dayIndex: Long = 1L,
    val dayTitle: String = "",
    val focusArea: String = "",
    val estimatedMinutes: Long = 35L,
    val estimatedCalories: Long = 220L,
    val exercises: List<WorkoutExercise> = emptyList()
)

@Keep
@IgnoreExtraProperties
data class WorkoutPlan(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val goal: String = FitnessGoal.MAINTAIN.name,
    val equipment: String = EquipmentType.BODYWEIGHT.name,
    val daysPerWeek: Long = 4L,
    val summary: String = "",
    val generatedByAi: Boolean = false,
    val active: Boolean = true,
    val days: List<WorkoutDay> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WorkoutLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val planTitle: String = "",
    val dayTitle: String = "",
    val durationMinutes: Long = 30L,
    val caloriesBurned: Long = 200L,
    val completedExercises: Long = 0L,
    val totalExercises: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class MicronutrientTarget(
    val key: String,
    val nameFa: String,
    val unitFa: String,
    val target: Double,
    val consumed: Double,
    val isUpperLimit: Boolean = false
)

data class FoodCatalogItem(
    val id: String,
    val nameFa: String,
    val categoryFa: String,
    val servingLabel: String,
    val calories: Double,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val fiberG: Double,
    val vitAMcg: Double,
    val vitCMg: Double,
    val vitDMcg: Double,
    val vitB12Mcg: Double,
    val ironMg: Double,
    val calciumMg: Double,
    val potassiumMg: Double,
    val magnesiumMg: Double,
    val zincMg: Double,
    val sodiumMg: Double
)

object NutritionCalculator {
    fun computeTargets(
        age: Int,
        gender: Gender,
        heightCm: Double,
        weightKg: Double,
        activityLevel: ActivityLevel,
        goal: FitnessGoal
    ): CalculatedTargets {
        val genderOffset = if (gender == Gender.MALE) 5.0 else -161.0
        val bmr = (10.0 * weightKg) + (6.25 * heightCm) - (5.0 * age) + genderOffset
        val tdee = bmr * activityLevel.multiplier
        val rawCalories = (tdee + goal.calorieDelta).roundToInt().coerceIn(1200, 4800)

        val proteinFactor = when (goal) {
            FitnessGoal.BUILD_MUSCLE -> 2.0
            FitnessGoal.LOSE_WEIGHT -> 1.8
            FitnessGoal.ENDURANCE -> 1.6
            FitnessGoal.MAINTAIN -> 1.5
        }
        val proteinG = (weightKg * proteinFactor).roundToInt().coerceIn(50, 260)
        val fatRatio = if (goal == FitnessGoal.ENDURANCE) 0.25 else 0.28
        val fatG = ((rawCalories * fatRatio) / 9.0).roundToInt().coerceIn(35, 160)
        val remainingCals = (rawCalories - (proteinG * 4) - (fatG * 9)).coerceAtLeast(160)
        val carbsG = (remainingCals / 4.0).roundToInt().coerceIn(50, 550)
        val fiberG = ((rawCalories / 1000.0) * 14.0).roundToInt().coerceIn(22, 55)
        val waterGlasses = ((weightKg * 0.033) / 0.25).roundToInt().coerceIn(6, 16)
        val stepGoal = when (goal) {
            FitnessGoal.LOSE_WEIGHT -> 10000
            FitnessGoal.ENDURANCE -> 11000
            FitnessGoal.MAINTAIN -> 8500
            FitnessGoal.BUILD_MUSCLE -> 7500
        }

        return CalculatedTargets(
            dailyCalorieTarget = rawCalories,
            proteinTargetG = proteinG,
            carbsTargetG = carbsG,
            fatTargetG = fatG,
            fiberTargetG = fiberG,
            waterTargetGlasses = waterGlasses,
            dailyStepGoal = stepGoal
        )
    }

    fun stepCaloriesBurned(steps: Long, weightKg: Double): Int {
        if (steps <= 0L) return 0
        val kcalPerStep = 0.04 * (weightKg / 70.0)
        return (steps * kcalPerStep).roundToInt().coerceAtLeast(0)
    }

    fun stepDistanceKm(steps: Long, heightCm: Double): Double {
        if (steps <= 0L) return 0.0
        val strideMeters = (heightCm * 0.415) / 100.0
        return (steps * strideMeters) / 1000.0
    }

    fun computeMicronutrients(profile: UserProfile, entries: List<FoodEntry>): List<MicronutrientTarget> {
        val isMale = Gender.fromRaw(profile.gender) == Gender.MALE
        val age = profile.age.toInt()
        return listOf(
            MicronutrientTarget(
                key = "vitC",
                nameFa = "ویتامین C",
                unitFa = "میلی‌گرم",
                target = if (isMale) 90.0 else 75.0,
                consumed = entries.sumOf { it.vitCMg }
            ),
            MicronutrientTarget(
                key = "vitD",
                nameFa = "ویتامین D",
                unitFa = "میکروگرم",
                target = if (age > 70) 20.0 else 15.0,
                consumed = entries.sumOf { it.vitDMcg }
            ),
            MicronutrientTarget(
                key = "vitA",
                nameFa = "ویتامین A",
                unitFa = "میکروگرم",
                target = if (isMale) 900.0 else 700.0,
                consumed = entries.sumOf { it.vitAMcg }
            ),
            MicronutrientTarget(
                key = "vitB12",
                nameFa = "ویتامین B12",
                unitFa = "میکروگرم",
                target = 2.4,
                consumed = entries.sumOf { it.vitB12Mcg }
            ),
            MicronutrientTarget(
                key = "iron",
                nameFa = "آهن",
                unitFa = "میلی‌گرم",
                target = if (!isMale && age < 51) 18.0 else 8.0,
                consumed = entries.sumOf { it.ironMg }
            ),
            MicronutrientTarget(
                key = "calcium",
                nameFa = "کلسیم",
                unitFa = "میلی‌گرم",
                target = if (age > 50 && !isMale) 1200.0 else 1000.0,
                consumed = entries.sumOf { it.calciumMg }
            ),
            MicronutrientTarget(
                key = "potassium",
                nameFa = "پتاسیم",
                unitFa = "میلی‌گرم",
                target = if (isMale) 3400.0 else 2600.0,
                consumed = entries.sumOf { it.potassiumMg }
            ),
            MicronutrientTarget(
                key = "magnesium",
                nameFa = "منیزیم",
                unitFa = "میلی‌گرم",
                target = if (isMale) 420.0 else 320.0,
                consumed = entries.sumOf { it.magnesiumMg }
            ),
            MicronutrientTarget(
                key = "zinc",
                nameFa = "روی (زینک)",
                unitFa = "میلی‌گرم",
                target = if (isMale) 11.0 else 8.0,
                consumed = entries.sumOf { it.zincMg }
            ),
            MicronutrientTarget(
                key = "sodium",
                nameFa = "سدیم (حداکثر مجاز)",
                unitFa = "میلی‌گرم",
                target = 2300.0,
                consumed = entries.sumOf { it.sodiumMg },
                isUpperLimit = true
            )
        )
    }

    data class CalculatedTargets(
        val dailyCalorieTarget: Int,
        val proteinTargetG: Int,
        val carbsTargetG: Int,
        val fatTargetG: Int,
        val fiberTargetG: Int,
        val waterTargetGlasses: Int,
        val dailyStepGoal: Int
    )
}
