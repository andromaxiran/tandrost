package com.example.data

import android.content.Context
import androidx.room.withTransaction
import com.example.data.local.DailyLogEntity
import com.example.data.local.FoodEntryEntity
import com.example.data.local.TandorostDatabase
import com.example.data.local.UserProfileEntity
import com.example.data.local.WorkoutLogEntity
import com.example.data.local.WorkoutPlanEntity
import com.example.data.local.WorkoutPlanJsonCodec
import com.example.model.DailyLog
import com.example.model.FoodEntry
import com.example.model.UserProfile
import com.example.model.WorkoutDay
import com.example.model.WorkoutLog
import com.example.model.WorkoutPlan
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class FitnessRepository(
    private val db: TandorostDatabase
) {
    constructor(context: Context) : this(TandorostDatabase.getInstance(context))

    private val dao = db.tandorostDao()

    fun observeUserProfile(@Suppress("UNUSED_PARAMETER") userId: String): Flow<UserProfile?> =
        dao.observeUserProfile().map { it?.toDomain() }

    suspend fun saveUserProfile(@Suppress("UNUSED_PARAMETER") userId: String, profile: UserProfile): Result<Unit> {
        return try {
            val now = System.currentTimeMillis()
            val existing = dao.getUserProfileOnce()
            val safeName = profile.displayName.trim().ifBlank { "ورزشکار" }.take(60)
            val entity = UserProfileEntity(
                id = "local_user",
                displayName = safeName,
                age = profile.age.coerceIn(13L, 110L),
                gender = profile.gender,
                heightCm = profile.heightCm.coerceIn(100.0, 250.0),
                weightKg = profile.weightKg.coerceIn(30.0, 250.0),
                activityLevel = profile.activityLevel,
                goal = profile.goal,
                equipment = profile.equipment,
                workoutDaysPerWeek = profile.workoutDaysPerWeek.coerceIn(2L, 6L),
                dailyStepGoal = profile.dailyStepGoal.coerceIn(1000L, 50000L),
                dailyCalorieTarget = profile.dailyCalorieTarget.coerceIn(1000L, 6000L),
                proteinTargetG = profile.proteinTargetG.coerceIn(20L, 400L),
                carbsTargetG = profile.carbsTargetG.coerceIn(20L, 800L),
                fatTargetG = profile.fatTargetG.coerceIn(15L, 300L),
                fiberTargetG = profile.fiberTargetG.coerceIn(10L, 100L),
                waterTargetGlasses = profile.waterTargetGlasses.coerceIn(4L, 20L),
                onboardingCompleted = profile.onboardingCompleted,
                createdAtMillis = existing?.createdAtMillis ?: now,
                updatedAtMillis = now
            )
            dao.upsertUserProfile(entity)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observeDailyLog(@Suppress("UNUSED_PARAMETER") userId: String, dateKey: String): Flow<DailyLog?> =
        dao.observeDailyLog(dateKey).map { it?.toDomain() }

    fun observeRecentDailyLogs(@Suppress("UNUSED_PARAMETER") userId: String, limitCount: Long = 7L): Flow<List<DailyLog>> =
        dao.observeRecentDailyLogs(limitCount.toInt().coerceIn(1, 90))
            .map { list -> list.map { it.toDomain() } }

    suspend fun updateSensorSteps(userId: String, dateKey: String, sensorSteps: Long): Result<Unit> =
        upsertDailyLog(dateKey = dateKey, sensorSteps = sensorSteps.coerceIn(0L, 200000L))

    suspend fun addManualSteps(@Suppress("UNUSED_PARAMETER") userId: String, dateKey: String, deltaSteps: Long): Result<Unit> {
        return try {
            db.withTransaction {
                val now = System.currentTimeMillis()
                val existing = dao.getDailyLogOnce(dateKey)
                val updated = if (existing != null) {
                    existing.copy(
                        manualSteps = (existing.manualSteps + deltaSteps).coerceIn(0L, 200000L),
                        updatedAtMillis = now
                    )
                } else {
                    DailyLogEntity(
                        dateKey = dateKey,
                        sensorSteps = 0L,
                        manualSteps = deltaSteps.coerceIn(0L, 200000L),
                        waterGlasses = 0L,
                        workoutCaloriesBurned = 0L,
                        createdAtMillis = now,
                        updatedAtMillis = now
                    )
                }
                dao.upsertDailyLog(updated)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun setWaterGlasses(@Suppress("UNUSED_PARAMETER") userId: String, dateKey: String, glasses: Long): Result<Unit> =
        upsertDailyLog(dateKey = dateKey, waterGlasses = glasses.coerceIn(0L, 30L))

    private suspend fun upsertDailyLog(
        dateKey: String,
        sensorSteps: Long? = null,
        manualSteps: Long? = null,
        waterGlasses: Long? = null,
        workoutCaloriesBurned: Long? = null
    ): Result<Unit> {
        return try {
            db.withTransaction {
                val now = System.currentTimeMillis()
                val existing = dao.getDailyLogOnce(dateKey)
                val updated = if (existing != null) {
                    existing.copy(
                        sensorSteps = sensorSteps ?: existing.sensorSteps,
                        manualSteps = manualSteps ?: existing.manualSteps,
                        waterGlasses = waterGlasses ?: existing.waterGlasses,
                        workoutCaloriesBurned = workoutCaloriesBurned ?: existing.workoutCaloriesBurned,
                        updatedAtMillis = now
                    )
                } else {
                    DailyLogEntity(
                        dateKey = dateKey,
                        sensorSteps = sensorSteps ?: 0L,
                        manualSteps = manualSteps ?: 0L,
                        waterGlasses = waterGlasses ?: 0L,
                        workoutCaloriesBurned = workoutCaloriesBurned ?: 0L,
                        createdAtMillis = now,
                        updatedAtMillis = now
                    )
                }
                dao.upsertDailyLog(updated)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observeFoodEntries(@Suppress("UNUSED_PARAMETER") userId: String, dateKey: String): Flow<List<FoodEntry>> =
        dao.observeFoodEntries(dateKey).map { list -> list.map { it.toDomain() } }

    suspend fun addFoodEntry(@Suppress("UNUSED_PARAMETER") userId: String, entry: FoodEntry): Result<Unit> {
        return try {
            val now = System.currentTimeMillis()
            val entity = FoodEntryEntity(
                id = entry.id.ifBlank { UUID.randomUUID().toString() },
                dateKey = entry.dateKey,
                mealType = entry.mealType,
                foodName = entry.foodName.trim().take(100),
                servingLabel = entry.servingLabel.trim().ifBlank { "۱ سرو" }.take(60),
                servings = entry.servings.coerceIn(0.1, 50.0),
                calories = entry.calories.coerceIn(0.0, 10000.0),
                proteinG = entry.proteinG.coerceIn(0.0, 500.0),
                carbsG = entry.carbsG.coerceIn(0.0, 1000.0),
                fatG = entry.fatG.coerceIn(0.0, 500.0),
                fiberG = entry.fiberG.coerceIn(0.0, 200.0),
                vitAMcg = entry.vitAMcg.coerceIn(0.0, 50000.0),
                vitCMg = entry.vitCMg.coerceIn(0.0, 10000.0),
                vitDMcg = entry.vitDMcg.coerceIn(0.0, 1000.0),
                vitB12Mcg = entry.vitB12Mcg.coerceIn(0.0, 1000.0),
                ironMg = entry.ironMg.coerceIn(0.0, 500.0),
                calciumMg = entry.calciumMg.coerceIn(0.0, 10000.0),
                potassiumMg = entry.potassiumMg.coerceIn(0.0, 20000.0),
                magnesiumMg = entry.magnesiumMg.coerceIn(0.0, 5000.0),
                zincMg = entry.zincMg.coerceIn(0.0, 500.0),
                sodiumMg = entry.sodiumMg.coerceIn(0.0, 20000.0),
                sourceType = entry.sourceType,
                createdAtMillis = now,
                updatedAtMillis = now
            )
            dao.insertFoodEntry(entity)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteFoodEntry(@Suppress("UNUSED_PARAMETER") userId: String, entryId: String): Result<Unit> {
        return try {
            require(entryId.isNotBlank()) { "شناسه غذا نامعتبر است." }
            dao.deleteFoodEntryById(entryId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observeWorkoutPlans(@Suppress("UNUSED_PARAMETER") userId: String): Flow<List<WorkoutPlan>> =
        dao.observeWorkoutPlans().map { list -> list.map { it.toDomain() } }

    suspend fun saveNewActiveWorkoutPlan(@Suppress("UNUSED_PARAMETER") userId: String, plan: WorkoutPlan): Result<Unit> {
        return try {
            require(plan.days.isNotEmpty()) { "برنامه تمرینی باید حداقل یک روز داشته باشد." }
            db.withTransaction {
                val now = System.currentTimeMillis()
                dao.deactivateAllWorkoutPlans(now)
                val entity = WorkoutPlanEntity(
                    id = plan.id.ifBlank { UUID.randomUUID().toString() },
                    title = plan.title.trim().ifBlank { "برنامه تمرینی شخصی" }.take(100),
                    goal = plan.goal,
                    equipment = plan.equipment,
                    daysPerWeek = plan.days.size.toLong().coerceIn(1L, 7L),
                    summary = plan.summary.trim().take(500),
                    generatedByAi = plan.generatedByAi,
                    active = true,
                    daysJson = WorkoutPlanJsonCodec.encodeDays(plan.days),
                    createdAtMillis = now,
                    updatedAtMillis = now
                )
                dao.insertWorkoutPlan(entity)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateWorkoutPlanDays(@Suppress("UNUSED_PARAMETER") userId: String, planId: String, days: List<WorkoutDay>): Result<Unit> {
        return try {
            require(planId.isNotBlank() && days.isNotEmpty()) { "اطلاعات برنامه تمرینی نامعتبر است." }
            dao.updateWorkoutPlanDays(
                planId = planId,
                daysJson = WorkoutPlanJsonCodec.encodeDays(days),
                daysPerWeek = days.size.toLong().coerceIn(1L, 7L),
                updatedAtMillis = System.currentTimeMillis()
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observeWorkoutLogs(@Suppress("UNUSED_PARAMETER") userId: String, limitCount: Long = 14L): Flow<List<WorkoutLog>> =
        dao.observeWorkoutLogs(limitCount.toInt().coerceIn(1, 100))
            .map { list -> list.map { it.toDomain() } }

    suspend fun logWorkoutSession(@Suppress("UNUSED_PARAMETER") userId: String, log: WorkoutLog): Result<Unit> {
        return try {
            db.withTransaction {
                val now = System.currentTimeMillis()
                val calories = log.caloriesBurned.coerceIn(0L, 5000L)
                val entity = WorkoutLogEntity(
                    id = log.id.ifBlank { UUID.randomUUID().toString() },
                    dateKey = log.dateKey,
                    planTitle = log.planTitle.trim().ifBlank { "تمرین روزانه" }.take(100),
                    dayTitle = log.dayTitle.trim().ifBlank { "جلسه تمرین" }.take(100),
                    durationMinutes = log.durationMinutes.coerceIn(1L, 360L),
                    caloriesBurned = calories,
                    completedExercises = log.completedExercises.coerceIn(0L, 50L),
                    totalExercises = log.totalExercises.coerceIn(1L, 50L),
                    createdAtMillis = now,
                    updatedAtMillis = now
                )
                dao.insertWorkoutLog(entity)

                val existingDaily = dao.getDailyLogOnce(log.dateKey)
                val updatedDaily = if (existingDaily != null) {
                    existingDaily.copy(
                        workoutCaloriesBurned = (existingDaily.workoutCaloriesBurned + calories).coerceIn(0L, 10000L),
                        updatedAtMillis = now
                    )
                } else {
                    DailyLogEntity(
                        dateKey = log.dateKey,
                        sensorSteps = 0L,
                        manualSteps = 0L,
                        waterGlasses = 0L,
                        workoutCaloriesBurned = calories.coerceIn(0L, 10000L),
                        createdAtMillis = now,
                        updatedAtMillis = now
                    )
                }
                dao.upsertDailyLog(updatedDaily)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
