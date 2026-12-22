package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.PersianFormatters
import com.example.data.AiCoachService
import com.example.data.FitnessRepository
import com.example.model.ActivityLevel
import com.example.model.DailyLog
import com.example.model.EquipmentType
import com.example.model.FitnessGoal
import com.example.model.FoodCatalogItem
import com.example.model.FoodEntry
import com.example.model.FoodSourceType
import com.example.model.Gender
import com.example.model.MealType
import com.example.model.NutritionCalculator
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.WorkoutDay
import com.example.model.WorkoutExercise
import com.example.model.WorkoutLog
import com.example.model.WorkoutPlan
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "TandorostVM"
private const val STOP_TIMEOUT_MS = 5000L

@OptIn(ExperimentalCoroutinesApi::class)
class TandorostViewModel(
    private val repository: FitnessRepository,
    private val aiCoachService: AiCoachService,
    private val currentUserId: String,
    private val defaultDisplayName: String
) : ViewModel() {

    private val _selectedDateKey = MutableStateFlow(PersianFormatters.todayDateKey())
    val selectedDateKey: StateFlow<String> = _selectedDateKey.asStateFlow()

    private val _aiFoodState = MutableStateFlow<UiState<FoodCatalogItem?>>(UiState.Success(null))
    val aiFoodState: StateFlow<UiState<FoodCatalogItem?>> = _aiFoodState.asStateFlow()

    private val _aiWorkoutState = MutableStateFlow<UiState<Unit?>>(UiState.Success(null))
    val aiWorkoutState: StateFlow<UiState<Unit?>> = _aiWorkoutState.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private var lastSyncedSensorSteps: Long = -1L

    private fun unwrapFirestoreError(error: Throwable): Throwable {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        return firestoreError ?: error
    }

    val profileState: StateFlow<UiState<UserProfile?>> = repository.observeUserProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error)
            Log.w(TAG, "Failed observing user profile", root)
            emit(UiState.Error(root.message ?: "خطا در دریافت پروفایل کاربری"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val dailyLogState: StateFlow<UiState<DailyLog?>> = _selectedDateKey
        .flatMapLatest { dateKey -> repository.observeDailyLog(currentUserId, dateKey) }
        .map<DailyLog?, UiState<DailyLog?>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error)
            Log.w(TAG, "Failed observing daily log", root)
            emit(UiState.Error(root.message ?: "خطا در دریافت آمار روزانه"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val recentDailyLogsState: StateFlow<UiState<List<DailyLog>>> = repository.observeRecentDailyLogs(currentUserId, 7L)
        .map<List<DailyLog>, UiState<List<DailyLog>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error)
            Log.w(TAG, "Failed observing recent daily logs", root)
            emit(UiState.Error(root.message ?: "خطا در دریافت روند هفتگی"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val foodEntriesState: StateFlow<UiState<List<FoodEntry>>> = _selectedDateKey
        .flatMapLatest { dateKey -> repository.observeFoodEntries(currentUserId, dateKey) }
        .map<List<FoodEntry>, UiState<List<FoodEntry>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error)
            Log.w(TAG, "Failed observing food entries", root)
            emit(UiState.Error(root.message ?: "خطا در دریافت لیست غذاها"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val workoutPlansState: StateFlow<UiState<List<WorkoutPlan>>> = repository.observeWorkoutPlans(currentUserId)
        .map<List<WorkoutPlan>, UiState<List<WorkoutPlan>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error)
            Log.w(TAG, "Failed observing workout plans", root)
            emit(UiState.Error(root.message ?: "خطا در دریافت برنامه‌های تمرینی"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val workoutLogsState: StateFlow<UiState<List<WorkoutLog>>> = repository.observeWorkoutLogs(currentUserId, 14L)
        .map<List<WorkoutLog>, UiState<List<WorkoutLog>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error)
            Log.w(TAG, "Failed observing workout logs", root)
            emit(UiState.Error(root.message ?: "خطا در دریافت سابقه تمرین‌ها"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    fun selectDate(dateKey: String) {
        _selectedDateKey.value = dateKey
    }

    fun consumeSnackbar() {
        _snackbarMessage.value = null
    }

    fun resetAiFoodEstimate() {
        _aiFoodState.value = UiState.Success(null)
    }

    fun saveOnboardingOrProfile(
        displayName: String,
        age: Int,
        gender: Gender,
        heightCm: Double,
        weightKg: Double,
        activityLevel: ActivityLevel,
        goal: FitnessGoal,
        equipment: EquipmentType,
        workoutDaysPerWeek: Int,
        onComplete: () -> Unit = {}
    ) {
        val targets = NutritionCalculator.computeTargets(
            age = age,
            gender = gender,
            heightCm = heightCm,
            weightKg = weightKg,
            activityLevel = activityLevel,
            goal = goal
        )
        val profile = UserProfile(
            userId = currentUserId,
            displayName = displayName.trim().ifBlank { defaultDisplayName.ifBlank { "ورزشکار" } },
            age = age.toLong(),
            gender = gender.name,
            heightCm = heightCm,
            weightKg = weightKg,
            activityLevel = activityLevel.name,
            goal = goal.name,
            equipment = equipment.name,
            workoutDaysPerWeek = workoutDaysPerWeek.toLong(),
            dailyStepGoal = targets.dailyStepGoal.toLong(),
            dailyCalorieTarget = targets.dailyCalorieTarget.toLong(),
            proteinTargetG = targets.proteinTargetG.toLong(),
            carbsTargetG = targets.carbsTargetG.toLong(),
            fatTargetG = targets.fatTargetG.toLong(),
            fiberTargetG = targets.fiberTargetG.toLong(),
            waterTargetGlasses = targets.waterTargetGlasses.toLong(),
            onboardingCompleted = true
        )
        viewModelScope.launch {
            val res = repository.saveUserProfile(currentUserId, profile)
            if (res.isSuccess) {
                _snackbarMessage.value = "اطلاعات و اهداف شخصی شما ذخیره شد."
                onComplete()
            } else {
                _snackbarMessage.value = res.exceptionOrNull()?.localizedMessage ?: "خطا در ذخیره پروفایل"
            }
        }
    }

    fun syncHardwareSteps(steps: Long) {
        if (steps <= 0L || steps == lastSyncedSensorSteps) return
        lastSyncedSensorSteps = steps
        val today = PersianFormatters.todayDateKey()
        viewModelScope.launch {
            repository.updateSensorSteps(currentUserId, today, steps)
        }
    }

    fun addManualSteps(deltaSteps: Long) {
        val dateKey = _selectedDateKey.value
        viewModelScope.launch {
            val res = repository.addManualSteps(currentUserId, dateKey, deltaSteps)
            if (res.isSuccess) {
                _snackbarMessage.value = "${PersianFormatters.formatLong(deltaSteps)} قدم به گزارش اضافه شد."
            } else {
                _snackbarMessage.value = res.exceptionOrNull()?.localizedMessage ?: "خطا در ثبت قدم‌ها"
            }
        }
    }

    fun updateWaterGlasses(newCount: Long) {
        val dateKey = _selectedDateKey.value
        viewModelScope.launch {
            val res = repository.setWaterGlasses(currentUserId, dateKey, newCount.coerceIn(0L, 30L))
            if (res.isFailure) {
                _snackbarMessage.value = res.exceptionOrNull()?.localizedMessage ?: "خطا در ثبت آب مصرفی"
            }
        }
    }

    fun logFoodFromCatalog(
        item: FoodCatalogItem,
        servings: Double,
        mealType: MealType,
        sourceType: FoodSourceType = FoodSourceType.CATALOG
    ) {
        val dateKey = _selectedDateKey.value
        val multiplier = servings.coerceIn(0.1, 20.0)
        val entry = FoodEntry(
            userId = currentUserId,
            dateKey = dateKey,
            mealType = mealType.name,
            foodName = item.nameFa,
            servingLabel = item.servingLabel,
            servings = multiplier,
            calories = item.calories * multiplier,
            proteinG = item.proteinG * multiplier,
            carbsG = item.carbsG * multiplier,
            fatG = item.fatG * multiplier,
            fiberG = item.fiberG * multiplier,
            vitAMcg = item.vitAMcg * multiplier,
            vitCMg = item.vitCMg * multiplier,
            vitDMcg = item.vitDMcg * multiplier,
            vitB12Mcg = item.vitB12Mcg * multiplier,
            ironMg = item.ironMg * multiplier,
            calciumMg = item.calciumMg * multiplier,
            potassiumMg = item.potassiumMg * multiplier,
            magnesiumMg = item.magnesiumMg * multiplier,
            zincMg = item.zincMg * multiplier,
            sodiumMg = item.sodiumMg * multiplier,
            sourceType = sourceType.name
        )
        viewModelScope.launch {
            val res = repository.addFoodEntry(currentUserId, entry)
            if (res.isSuccess) {
                _snackbarMessage.value = "«${item.nameFa}» در ${mealType.titleFa} ثبت شد."
            } else {
                _snackbarMessage.value = res.exceptionOrNull()?.localizedMessage ?: "خطا در ثبت غذا"
            }
        }
    }

    fun deleteFoodEntry(entryId: String) {
        viewModelScope.launch {
            val res = repository.deleteFoodEntry(currentUserId, entryId)
            if (res.isSuccess) {
                _snackbarMessage.value = "آیتم غذایی حذف شد."
            } else {
                _snackbarMessage.value = res.exceptionOrNull()?.localizedMessage ?: "خطا در حذف غذا"
            }
        }
    }

    fun estimateFoodWithAi(description: String) {
        val clean = description.trim()
        if (clean.length < 2) {
            _aiFoodState.value = UiState.Error("لطفاً نام و مقدار غذا را واضح‌تر وارد کنید.")
            return
        }
        viewModelScope.launch {
            _aiFoodState.value = UiState.Loading
            try {
                val estimated = aiCoachService.estimateFoodNutrition(clean)
                _aiFoodState.value = UiState.Success(estimated)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI food estimation timed out", e)
                _aiFoodState.value = UiState.Error("زمان پاسخ‌گویی هوش مصنوعی به پایان رسید. دوباره تلاش کنید.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI food estimation failed", e)
                _aiFoodState.value = UiState.Error(e.localizedMessage ?: "خطا در تحلیل تغذیه‌ای غذا")
            }
        }
    }

    fun generateAiWorkoutPlan(profile: UserProfile, focusNote: String) {
        viewModelScope.launch {
            _aiWorkoutState.value = UiState.Loading
            try {
                val generatedPlan = aiCoachService.generateWorkoutPlan(profile, focusNote)
                val saveRes = repository.saveNewActiveWorkoutPlan(currentUserId, generatedPlan)
                if (saveRes.isSuccess) {
                    _aiWorkoutState.value = UiState.Success(Unit)
                    _snackbarMessage.value = "برنامه تمرینی هوشمند شما آماده و فعال شد!"
                } else {
                    val err = saveRes.exceptionOrNull()?.localizedMessage ?: "خطا در ذخیره برنامه تمرینی"
                    _aiWorkoutState.value = UiState.Error(err)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI workout plan timed out", e)
                _aiWorkoutState.value = UiState.Error("زمان طراحی برنامه به پایان رسید. لطفاً دوباره امتحان کنید.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI workout generation failed", e)
                _aiWorkoutState.value = UiState.Error(e.localizedMessage ?: "خطا در تولید برنامه تمرینی")
            }
        }
    }

    fun updateExerciseInPlan(
        plan: WorkoutPlan,
        dayIdx: Int,
        exerciseIdx: Int,
        updated: WorkoutExercise
    ) {
        viewModelScope.launch {
            val newDays = plan.days.mapIndexed { dIdx, day ->
                if (dIdx != dayIdx) day
                else day.copy(
                    exercises = day.exercises.mapIndexed { eIdx, ex ->
                        if (eIdx == exerciseIdx) updated else ex
                    }
                )
            }
            val res = repository.updateWorkoutPlanDays(currentUserId, plan.id, newDays)
            if (res.isSuccess) {
                _snackbarMessage.value = "حرکت تمرینی با موفقیت ویرایش شد."
            } else {
                _snackbarMessage.value = res.exceptionOrNull()?.localizedMessage ?: "خطا در ویرایش برنامه"
            }
        }
    }

    fun addExerciseToDay(plan: WorkoutPlan, dayIdx: Int, exercise: WorkoutExercise) {
        viewModelScope.launch {
            val newDays = plan.days.mapIndexed { dIdx, day ->
                if (dIdx != dayIdx) day
                else day.copy(exercises = day.exercises + exercise)
            }
            val res = repository.updateWorkoutPlanDays(currentUserId, plan.id, newDays)
            if (res.isSuccess) {
                _snackbarMessage.value = "حرکت جدید به روز تمرین اضافه شد."
            } else {
                _snackbarMessage.value = res.exceptionOrNull()?.localizedMessage ?: "خطا در افزودن حرکت"
            }
        }
    }

    fun logWorkoutCompletion(
        planTitle: String,
        day: WorkoutDay,
        durationMinutes: Int,
        completedExercises: Int
    ) {
        val dateKey = _selectedDateKey.value
        val totalEx = day.exercises.size.coerceAtLeast(1)
        val completionRatio = (completedExercises.toDouble() / totalEx.toDouble()).coerceIn(0.2, 1.2)
        val burned = (day.estimatedCalories * completionRatio).toLong().coerceAtLeast(30L)
        val log = WorkoutLog(
            userId = currentUserId,
            dateKey = dateKey,
            planTitle = planTitle,
            dayTitle = day.dayTitle,
            durationMinutes = durationMinutes.toLong().coerceIn(1L, 360L),
            caloriesBurned = burned,
            completedExercises = completedExercises.toLong(),
            totalExercises = totalEx.toLong()
        )
        viewModelScope.launch {
            val res = repository.logWorkoutSession(currentUserId, log)
            if (res.isSuccess) {
                _snackbarMessage.value = "تمرین ثبت شد! ${PersianFormatters.formatLong(burned)} کالری سوزانده شد."
            } else {
                _snackbarMessage.value = res.exceptionOrNull()?.localizedMessage ?: "خطا در ثبت تمرین"
            }
        }
    }
}
