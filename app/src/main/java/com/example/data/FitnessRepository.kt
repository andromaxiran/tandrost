package com.example.data

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.model.DailyLog
import com.example.model.FoodEntry
import com.example.model.UserProfile
import com.example.model.WorkoutDay
import com.example.model.WorkoutExercise
import com.example.model.WorkoutLog
import com.example.model.WorkoutPlan
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FitnessRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun verifySession(expectedUserId: String) {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("ابتدا باید با حساب گوگل وارد شوید.")
        check(uid == expectedUserId) { "کاربر فعال تغییر کرده است؛ عملیات مجاز نیست." }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> =
        db.collection("users").document(userId)
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) null
                else snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    suspend fun saveUserProfile(userId: String, profile: UserProfile): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            verifySession(userId)
            val docRef = db.collection("users").document(userId)
            val existingSnap = docRef.get().await()
            val safeName = profile.displayName.trim().ifBlank { "ورزشکار" }.take(60)
            if (existingSnap.exists()) {
                val updates = mapOf(
                    "displayName" to safeName,
                    "age" to profile.age.coerceIn(13L, 110L),
                    "gender" to profile.gender,
                    "heightCm" to profile.heightCm.coerceIn(100.0, 250.0),
                    "weightKg" to profile.weightKg.coerceIn(30.0, 250.0),
                    "activityLevel" to profile.activityLevel,
                    "goal" to profile.goal,
                    "equipment" to profile.equipment,
                    "workoutDaysPerWeek" to profile.workoutDaysPerWeek.coerceIn(2L, 6L),
                    "dailyStepGoal" to profile.dailyStepGoal.coerceIn(1000L, 50000L),
                    "dailyCalorieTarget" to profile.dailyCalorieTarget.coerceIn(1000L, 6000L),
                    "proteinTargetG" to profile.proteinTargetG.coerceIn(20L, 400L),
                    "carbsTargetG" to profile.carbsTargetG.coerceIn(20L, 800L),
                    "fatTargetG" to profile.fatTargetG.coerceIn(15L, 300L),
                    "fiberTargetG" to profile.fiberTargetG.coerceIn(10L, 100L),
                    "waterTargetGlasses" to profile.waterTargetGlasses.coerceIn(4L, 20L),
                    "onboardingCompleted" to profile.onboardingCompleted,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).await()
            } else {
                val payload = mapOf(
                    "userId" to userId,
                    "displayName" to safeName,
                    "age" to profile.age.coerceIn(13L, 110L),
                    "gender" to profile.gender,
                    "heightCm" to profile.heightCm.coerceIn(100.0, 250.0),
                    "weightKg" to profile.weightKg.coerceIn(30.0, 250.0),
                    "activityLevel" to profile.activityLevel,
                    "goal" to profile.goal,
                    "equipment" to profile.equipment,
                    "workoutDaysPerWeek" to profile.workoutDaysPerWeek.coerceIn(2L, 6L),
                    "dailyStepGoal" to profile.dailyStepGoal.coerceIn(1000L, 50000L),
                    "dailyCalorieTarget" to profile.dailyCalorieTarget.coerceIn(1000L, 6000L),
                    "proteinTargetG" to profile.proteinTargetG.coerceIn(20L, 400L),
                    "carbsTargetG" to profile.carbsTargetG.coerceIn(20L, 800L),
                    "fatTargetG" to profile.fatTargetG.coerceIn(15L, 300L),
                    "fiberTargetG" to profile.fiberTargetG.coerceIn(10L, 100L),
                    "waterTargetGlasses" to profile.waterTargetGlasses.coerceIn(4L, 20L),
                    "onboardingCompleted" to profile.onboardingCompleted,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeDailyLog(userId: String, dateKey: String): Flow<DailyLog?> =
        db.collection("users").document(userId)
            .collection("dailyLogs").document(dateKey)
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) null
                else snapshot.toObject(DailyLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    fun observeRecentDailyLogs(userId: String, limitCount: Long = 7L): Flow<List<DailyLog>> =
        db.collection("users").document(userId)
            .collection("dailyLogs")
            .orderBy("dateKey", Query.Direction.DESCENDING)
            .limit(limitCount)
            .snapshots()
            .map { snap -> snap.toObjects(DailyLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    suspend fun updateSensorSteps(userId: String, dateKey: String, sensorSteps: Long): Result<Unit> =
        upsertDailyLog(userId, dateKey, sensorSteps = sensorSteps.coerceIn(0L, 200000L))

    suspend fun addManualSteps(userId: String, dateKey: String, deltaSteps: Long): Result<Unit> {
        val docPath = "users/$userId/dailyLogs/$dateKey"
        return try {
            verifySession(userId)
            val docRef = db.collection("users").document(userId).collection("dailyLogs").document(dateKey)
            val snap = docRef.get().await()
            if (snap.exists()) {
                val current = snap.getLong("manualSteps") ?: 0L
                val updated = (current + deltaSteps).coerceIn(0L, 200000L)
                docRef.update(
                    mapOf(
                        "manualSteps" to updated,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to userId,
                        "dateKey" to dateKey,
                        "sensorSteps" to 0L,
                        "manualSteps" to deltaSteps.coerceIn(0L, 200000L),
                        "waterGlasses" to 0L,
                        "workoutCaloriesBurned" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun setWaterGlasses(userId: String, dateKey: String, glasses: Long): Result<Unit> =
        upsertDailyLog(userId, dateKey, waterGlasses = glasses.coerceIn(0L, 30L))

    private suspend fun upsertDailyLog(
        userId: String,
        dateKey: String,
        sensorSteps: Long? = null,
        manualSteps: Long? = null,
        waterGlasses: Long? = null,
        workoutCaloriesBurned: Long? = null
    ): Result<Unit> {
        val docPath = "users/$userId/dailyLogs/$dateKey"
        return try {
            verifySession(userId)
            val docRef = db.collection("users").document(userId).collection("dailyLogs").document(dateKey)
            val snap = docRef.get().await()
            if (snap.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                sensorSteps?.let { updates["sensorSteps"] = it }
                manualSteps?.let { updates["manualSteps"] = it }
                waterGlasses?.let { updates["waterGlasses"] = it }
                workoutCaloriesBurned?.let { updates["workoutCaloriesBurned"] = it }
                docRef.update(updates).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to userId,
                        "dateKey" to dateKey,
                        "sensorSteps" to (sensorSteps ?: 0L),
                        "manualSteps" to (manualSteps ?: 0L),
                        "waterGlasses" to (waterGlasses ?: 0L),
                        "workoutCaloriesBurned" to (workoutCaloriesBurned ?: 0L),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeFoodEntries(userId: String, dateKey: String): Flow<List<FoodEntry>> =
        db.collection("users").document(userId)
            .collection("foodEntries")
            .whereEqualTo("dateKey", dateKey)
            .snapshots()
            .map { snap ->
                snap.toObjects(FoodEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }

    suspend fun addFoodEntry(userId: String, entry: FoodEntry): Result<Unit> {
        val docPath = "users/$userId/foodEntries"
        return try {
            verifySession(userId)
            val docRef = db.collection("users").document(userId).collection("foodEntries").document()
            val payload = mapOf(
                "userId" to userId,
                "dateKey" to entry.dateKey,
                "mealType" to entry.mealType,
                "foodName" to entry.foodName.trim().take(100),
                "servingLabel" to entry.servingLabel.trim().ifBlank { "۱ سرو" }.take(60),
                "servings" to entry.servings.coerceIn(0.1, 50.0),
                "calories" to entry.calories.coerceIn(0.0, 10000.0),
                "proteinG" to entry.proteinG.coerceIn(0.0, 500.0),
                "carbsG" to entry.carbsG.coerceIn(0.0, 1000.0),
                "fatG" to entry.fatG.coerceIn(0.0, 500.0),
                "fiberG" to entry.fiberG.coerceIn(0.0, 200.0),
                "vitAMcg" to entry.vitAMcg.coerceIn(0.0, 50000.0),
                "vitCMg" to entry.vitCMg.coerceIn(0.0, 10000.0),
                "vitDMcg" to entry.vitDMcg.coerceIn(0.0, 1000.0),
                "vitB12Mcg" to entry.vitB12Mcg.coerceIn(0.0, 1000.0),
                "ironMg" to entry.ironMg.coerceIn(0.0, 500.0),
                "calciumMg" to entry.calciumMg.coerceIn(0.0, 10000.0),
                "potassiumMg" to entry.potassiumMg.coerceIn(0.0, 20000.0),
                "magnesiumMg" to entry.magnesiumMg.coerceIn(0.0, 5000.0),
                "zincMg" to entry.zincMg.coerceIn(0.0, 500.0),
                "sodiumMg" to entry.sodiumMg.coerceIn(0.0, 20000.0),
                "sourceType" to entry.sourceType,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteFoodEntry(userId: String, entryId: String): Result<Unit> {
        val docPath = "users/$userId/foodEntries/$entryId"
        return try {
            verifySession(userId)
            require(entryId.isNotBlank()) { "شناسه غذا نامعتبر است." }
            db.collection("users").document(userId).collection("foodEntries").document(entryId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeWorkoutPlans(userId: String): Flow<List<WorkoutPlan>> =
        db.collection("users").document(userId)
            .collection("workoutPlans")
            .snapshots()
            .map { snap ->
                snap.toObjects(WorkoutPlan::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }

    private fun serializeWorkoutDays(days: List<WorkoutDay>): List<Map<String, Any>> {
        return days.take(7).map { day ->
            mapOf(
                "dayIndex" to day.dayIndex,
                "dayTitle" to day.dayTitle.take(80),
                "focusArea" to day.focusArea.take(80),
                "estimatedMinutes" to day.estimatedMinutes.coerceIn(5L, 240L),
                "estimatedCalories" to day.estimatedCalories.coerceIn(10L, 3000L),
                "exercises" to day.exercises.take(15).map { ex ->
                    mapOf(
                        "name" to ex.name.take(80),
                        "muscleGroup" to ex.muscleGroup.take(50),
                        "sets" to ex.sets.coerceIn(1L, 12L),
                        "reps" to ex.reps.take(30),
                        "restSeconds" to ex.restSeconds.coerceIn(10L, 300L),
                        "notes" to ex.notes.take(150)
                    )
                }
            )
        }
    }

    suspend fun saveNewActiveWorkoutPlan(userId: String, plan: WorkoutPlan): Result<Unit> {
        val collectionPath = "users/$userId/workoutPlans"
        return try {
            verifySession(userId)
            require(plan.days.isNotEmpty()) { "برنامه تمرینی باید حداقل یک روز داشته باشد." }
            val plansRef = db.collection("users").document(userId).collection("workoutPlans")
            val existingActive = plansRef.whereEqualTo("active", true).get().await()
            for (doc in existingActive.documents) {
                doc.reference.update(
                    mapOf("active" to false, "updatedAt" to FieldValue.serverTimestamp())
                ).await()
            }
            val newDoc = plansRef.document()
            val payload = mapOf(
                "userId" to userId,
                "title" to plan.title.trim().ifBlank { "برنامه تمرینی شخصی" }.take(100),
                "goal" to plan.goal,
                "equipment" to plan.equipment,
                "daysPerWeek" to plan.days.size.toLong().coerceIn(1L, 7L),
                "summary" to plan.summary.trim().take(500),
                "generatedByAi" to plan.generatedByAi,
                "active" to true,
                "days" to serializeWorkoutDays(plan.days),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            newDoc.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, collectionPath)
            Result.failure(e)
        }
    }

    suspend fun updateWorkoutPlanDays(userId: String, planId: String, days: List<WorkoutDay>): Result<Unit> {
        val docPath = "users/$userId/workoutPlans/$planId"
        return try {
            verifySession(userId)
            require(planId.isNotBlank() && days.isNotEmpty()) { "اطلاعات برنامه تمرینی نامعتبر است." }
            db.collection("users").document(userId).collection("workoutPlans").document(planId)
                .update(
                    mapOf(
                        "days" to serializeWorkoutDays(days),
                        "daysPerWeek" to days.size.toLong().coerceIn(1L, 7L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun observeWorkoutLogs(userId: String, limitCount: Long = 14L): Flow<List<WorkoutLog>> =
        db.collection("users").document(userId)
            .collection("workoutLogs")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(limitCount)
            .snapshots()
            .map { snap -> snap.toObjects(WorkoutLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    suspend fun logWorkoutSession(userId: String, log: WorkoutLog): Result<Unit> {
        val collectionPath = "users/$userId/workoutLogs"
        return try {
            verifySession(userId)
            val docRef = db.collection("users").document(userId).collection("workoutLogs").document()
            val calories = log.caloriesBurned.coerceIn(0L, 5000L)
            val payload = mapOf(
                "userId" to userId,
                "dateKey" to log.dateKey,
                "planTitle" to log.planTitle.trim().ifBlank { "تمرین روزانه" }.take(100),
                "dayTitle" to log.dayTitle.trim().ifBlank { "جلسه تمرین" }.take(100),
                "durationMinutes" to log.durationMinutes.coerceIn(1L, 360L),
                "caloriesBurned" to calories,
                "completedExercises" to log.completedExercises.coerceIn(0L, 50L),
                "totalExercises" to log.totalExercises.coerceIn(1L, 50L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()

            val dailyRef = db.collection("users").document(userId)
                .collection("dailyLogs").document(log.dateKey)
            val dailySnap = dailyRef.get().await()
            if (dailySnap.exists()) {
                val prevBurned = dailySnap.getLong("workoutCaloriesBurned") ?: 0L
                dailyRef.update(
                    mapOf(
                        "workoutCaloriesBurned" to (prevBurned + calories).coerceIn(0L, 10000L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                dailyRef.set(
                    mapOf(
                        "userId" to userId,
                        "dateKey" to log.dateKey,
                        "sensorSteps" to 0L,
                        "manualSteps" to 0L,
                        "waterGlasses" to 0L,
                        "workoutCaloriesBurned" to calories.coerceIn(0L, 10000L),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, collectionPath)
            Result.failure(e)
        }
    }
}
