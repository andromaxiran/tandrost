package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.model.DailyLog
import com.example.model.FoodEntry
import com.example.model.UserProfile
import com.example.model.WorkoutDay
import com.example.model.WorkoutExercise
import com.example.model.WorkoutLog
import com.example.model.WorkoutPlan
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject

@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: String = "local_user",
    val displayName: String,
    val age: Long,
    val gender: String,
    val heightCm: Double,
    val weightKg: Double,
    val activityLevel: String,
    val goal: String,
    val equipment: String,
    val workoutDaysPerWeek: Long,
    val dailyStepGoal: Long,
    val dailyCalorieTarget: Long,
    val proteinTargetG: Long,
    val carbsTargetG: Long,
    val fatTargetG: Long,
    val fiberTargetG: Long,
    val waterTargetGlasses: Long,
    val onboardingCompleted: Boolean,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    fun toDomain() = UserProfile(
        id = id,
        userId = id,
        displayName = displayName,
        age = age,
        gender = gender,
        heightCm = heightCm,
        weightKg = weightKg,
        activityLevel = activityLevel,
        goal = goal,
        equipment = equipment,
        workoutDaysPerWeek = workoutDaysPerWeek,
        dailyStepGoal = dailyStepGoal,
        dailyCalorieTarget = dailyCalorieTarget,
        proteinTargetG = proteinTargetG,
        carbsTargetG = carbsTargetG,
        fatTargetG = fatTargetG,
        fiberTargetG = fiberTargetG,
        waterTargetGlasses = waterTargetGlasses,
        onboardingCompleted = onboardingCompleted,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis
    )
}

@Entity(tableName = "daily_logs")
data class DailyLogEntity(
    @PrimaryKey val dateKey: String,
    val sensorSteps: Long,
    val manualSteps: Long,
    val waterGlasses: Long,
    val workoutCaloriesBurned: Long,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    fun toDomain() = DailyLog(
        id = dateKey,
        userId = "local_user",
        dateKey = dateKey,
        sensorSteps = sensorSteps,
        manualSteps = manualSteps,
        waterGlasses = waterGlasses,
        workoutCaloriesBurned = workoutCaloriesBurned,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis
    )
}

@Entity(tableName = "food_entries")
data class FoodEntryEntity(
    @PrimaryKey val id: String,
    val dateKey: String,
    val mealType: String,
    val foodName: String,
    val servingLabel: String,
    val servings: Double,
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
    val sodiumMg: Double,
    val sourceType: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    fun toDomain() = FoodEntry(
        id = id,
        userId = "local_user",
        dateKey = dateKey,
        mealType = mealType,
        foodName = foodName,
        servingLabel = servingLabel,
        servings = servings,
        calories = calories,
        proteinG = proteinG,
        carbsG = carbsG,
        fatG = fatG,
        fiberG = fiberG,
        vitAMcg = vitAMcg,
        vitCMg = vitCMg,
        vitDMcg = vitDMcg,
        vitB12Mcg = vitB12Mcg,
        ironMg = ironMg,
        calciumMg = calciumMg,
        potassiumMg = potassiumMg,
        magnesiumMg = magnesiumMg,
        zincMg = zincMg,
        sodiumMg = sodiumMg,
        sourceType = sourceType,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis
    )
}

@Entity(tableName = "workout_plans")
data class WorkoutPlanEntity(
    @PrimaryKey val id: String,
    val title: String,
    val goal: String,
    val equipment: String,
    val daysPerWeek: Long,
    val summary: String,
    val generatedByAi: Boolean,
    val active: Boolean,
    val daysJson: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    fun toDomain() = WorkoutPlan(
        id = id,
        userId = "local_user",
        title = title,
        goal = goal,
        equipment = equipment,
        daysPerWeek = daysPerWeek,
        summary = summary,
        generatedByAi = generatedByAi,
        active = active,
        days = WorkoutPlanJsonCodec.decodeDays(daysJson),
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis
    )
}

@Entity(tableName = "workout_logs")
data class WorkoutLogEntity(
    @PrimaryKey val id: String,
    val dateKey: String,
    val planTitle: String,
    val dayTitle: String,
    val durationMinutes: Long,
    val caloriesBurned: Long,
    val completedExercises: Long,
    val totalExercises: Long,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    fun toDomain() = WorkoutLog(
        id = id,
        userId = "local_user",
        dateKey = dateKey,
        planTitle = planTitle,
        dayTitle = dayTitle,
        durationMinutes = durationMinutes,
        caloriesBurned = caloriesBurned,
        completedExercises = completedExercises,
        totalExercises = totalExercises,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis
    )
}

object WorkoutPlanJsonCodec {
    fun encodeDays(days: List<WorkoutDay>): String {
        val array = JSONArray()
        days.take(7).forEach { day ->
            val exercisesArray = JSONArray()
            day.exercises.take(15).forEach { ex ->
                exercisesArray.put(
                    JSONObject().apply {
                        put("name", ex.name.take(80))
                        put("muscleGroup", ex.muscleGroup.take(50))
                        put("sets", ex.sets.coerceIn(1L, 12L))
                        put("reps", ex.reps.take(30))
                        put("restSeconds", ex.restSeconds.coerceIn(10L, 300L))
                        put("notes", ex.notes.take(150))
                    }
                )
            }
            array.put(
                JSONObject().apply {
                    put("dayIndex", day.dayIndex)
                    put("dayTitle", day.dayTitle.take(80))
                    put("focusArea", day.focusArea.take(80))
                    put("estimatedMinutes", day.estimatedMinutes.coerceIn(5L, 240L))
                    put("estimatedCalories", day.estimatedCalories.coerceIn(10L, 3000L))
                    put("exercises", exercisesArray)
                }
            )
        }
        return array.toString()
    }

    fun decodeDays(rawJson: String): List<WorkoutDay> {
        return runCatching {
            val array = JSONArray(rawJson)
            (0 until array.length()).map { idx ->
                val obj = array.getJSONObject(idx)
                val exArray = obj.optJSONArray("exercises") ?: JSONArray()
                val exercises = (0 until exArray.length()).map { exIdx ->
                    val exObj = exArray.getJSONObject(exIdx)
                    WorkoutExercise(
                        name = exObj.optString("name", "حرکت تمرینی"),
                        muscleGroup = exObj.optString("muscleGroup", ""),
                        sets = exObj.optLong("sets", 3L),
                        reps = exObj.optString("reps", "12"),
                        restSeconds = exObj.optLong("restSeconds", 60L),
                        notes = exObj.optString("notes", "")
                    )
                }
                WorkoutDay(
                    dayIndex = obj.optLong("dayIndex", (idx + 1).toLong()),
                    dayTitle = obj.optString("dayTitle", "روز ${idx + 1}"),
                    focusArea = obj.optString("focusArea", ""),
                    estimatedMinutes = obj.optLong("estimatedMinutes", 35L),
                    estimatedCalories = obj.optLong("estimatedCalories", 220L),
                    exercises = exercises
                )
            }
        }.getOrDefault(emptyList())
    }
}

@Dao
interface TandorostDao {
    @Query("SELECT * FROM user_profile WHERE id = 'local_user' LIMIT 1")
    fun observeUserProfile(): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profile WHERE id = 'local_user' LIMIT 1")
    suspend fun getUserProfileOnce(): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUserProfile(entity: UserProfileEntity)

    @Query("SELECT * FROM daily_logs WHERE dateKey = :dateKey LIMIT 1")
    fun observeDailyLog(dateKey: String): Flow<DailyLogEntity?>

    @Query("SELECT * FROM daily_logs WHERE dateKey = :dateKey LIMIT 1")
    suspend fun getDailyLogOnce(dateKey: String): DailyLogEntity?

    @Query("SELECT * FROM daily_logs ORDER BY dateKey DESC LIMIT :limitCount")
    fun observeRecentDailyLogs(limitCount: Int): Flow<List<DailyLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyLog(entity: DailyLogEntity)

    @Query("SELECT * FROM food_entries WHERE dateKey = :dateKey ORDER BY createdAtMillis DESC")
    fun observeFoodEntries(dateKey: String): Flow<List<FoodEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFoodEntry(entity: FoodEntryEntity)

    @Query("DELETE FROM food_entries WHERE id = :entryId")
    suspend fun deleteFoodEntryById(entryId: String)

    @Query("SELECT * FROM workout_plans ORDER BY createdAtMillis DESC")
    fun observeWorkoutPlans(): Flow<List<WorkoutPlanEntity>>

    @Query("UPDATE workout_plans SET active = 0, updatedAtMillis = :updatedAtMillis WHERE active = 1")
    suspend fun deactivateAllWorkoutPlans(updatedAtMillis: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkoutPlan(entity: WorkoutPlanEntity)

    @Query("UPDATE workout_plans SET daysJson = :daysJson, daysPerWeek = :daysPerWeek, updatedAtMillis = :updatedAtMillis WHERE id = :planId")
    suspend fun updateWorkoutPlanDays(planId: String, daysJson: String, daysPerWeek: Long, updatedAtMillis: Long)

    @Query("SELECT * FROM workout_logs ORDER BY createdAtMillis DESC LIMIT :limitCount")
    fun observeWorkoutLogs(limitCount: Int): Flow<List<WorkoutLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkoutLog(entity: WorkoutLogEntity)
}

@Database(
    entities = [
        UserProfileEntity::class,
        DailyLogEntity::class,
        FoodEntryEntity::class,
        WorkoutPlanEntity::class,
        WorkoutLogEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class TandorostDatabase : RoomDatabase() {
    abstract fun tandorostDao(): TandorostDao

    companion object {
        @Volatile
        private var INSTANCE: TandorostDatabase? = null

        fun getInstance(context: Context): TandorostDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TandorostDatabase::class.java,
                    "tandorost_local.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
