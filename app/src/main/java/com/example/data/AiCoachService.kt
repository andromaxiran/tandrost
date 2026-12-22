package com.example.data

import android.util.Log
import com.example.model.ActivityLevel
import com.example.model.EquipmentType
import com.example.model.FitnessGoal
import com.example.model.FoodCatalogItem
import com.example.model.Gender
import com.example.model.UserProfile
import com.example.model.WorkoutDay
import com.example.model.WorkoutExercise
import com.example.model.WorkoutPlan
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.UUID

private const val TAG = "AiCoachService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class AiCoachService {
    private val workoutPlanSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Persian workout plan title"),
            "summary" to Schema.string(description = "Short Persian coaching summary under 200 chars"),
            "days" to Schema.array(
                description = "List of workout days matching requested daysPerWeek",
                items = Schema.obj(
                    properties = mapOf(
                        "dayIndex" to Schema.integer(description = "1-based day index"),
                        "dayTitle" to Schema.string(description = "Persian title for the day"),
                        "focusArea" to Schema.string(description = "Target muscle group in Persian"),
                        "estimatedMinutes" to Schema.integer(description = "Estimated duration in minutes"),
                        "estimatedCalories" to Schema.integer(description = "Estimated calories burned"),
                        "exercises" to Schema.array(
                            description = "4 to 6 exercises for this day",
                            items = Schema.obj(
                                properties = mapOf(
                                    "name" to Schema.string(description = "Exercise name in Persian"),
                                    "muscleGroup" to Schema.string(description = "Primary muscle in Persian"),
                                    "sets" to Schema.integer(description = "Number of sets"),
                                    "reps" to Schema.string(description = "Rep range or seconds in Persian/digits"),
                                    "restSeconds" to Schema.integer(description = "Rest seconds between sets"),
                                    "notes" to Schema.string(description = "Short form cue in Persian")
                                )
                            )
                        )
                    )
                )
            )
        )
    )

    private val foodNutritionSchema = Schema.obj(
        properties = mapOf(
            "nameFa" to Schema.string(description = "Normalized Persian food name"),
            "servingLabel" to Schema.string(description = "Serving description in Persian"),
            "calories" to Schema.double(description = "Calories in kcal"),
            "proteinG" to Schema.double(description = "Protein in grams"),
            "carbsG" to Schema.double(description = "Carbohydrates in grams"),
            "fatG" to Schema.double(description = "Fat in grams"),
            "fiberG" to Schema.double(description = "Dietary fiber in grams"),
            "vitAMcg" to Schema.double(description = "Vitamin A in mcg RAE"),
            "vitCMg" to Schema.double(description = "Vitamin C in mg"),
            "vitDMcg" to Schema.double(description = "Vitamin D in mcg"),
            "vitB12Mcg" to Schema.double(description = "Vitamin B12 in mcg"),
            "ironMg" to Schema.double(description = "Iron in mg"),
            "calciumMg" to Schema.double(description = "Calcium in mg"),
            "potassiumMg" to Schema.double(description = "Potassium in mg"),
            "magnesiumMg" to Schema.double(description = "Magnesium in mg"),
            "zincMg" to Schema.double(description = "Zinc in mg"),
            "sodiumMg" to Schema.double(description = "Sodium in mg")
        )
    )

    private fun buildConfig(schema: Schema, level: ThinkingLevel, maxTokens: Int) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = schema
        maxOutputTokens = maxTokens
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryWorkoutModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(workoutPlanSchema, ThinkingLevel.LOW, 8192)
        )
    }

    private val fallbackWorkoutModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(workoutPlanSchema, ThinkingLevel.MINIMAL, 8192)
        )
    }

    private val primaryFoodModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(foodNutritionSchema, ThinkingLevel.LOW, 4096)
        )
    }

    private val fallbackFoodModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(foodNutritionSchema, ThinkingLevel.MINIMAL, 4096)
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun streamStructuredJson(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        prompt: String
    ): String {
        suspend fun collectFrom(model: GenerativeModel): String {
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            return buffer.toString()
        }

        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { collectFrom(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { collectFrom(fallback) }
    }

    suspend fun generateWorkoutPlan(profile: UserProfile, focusNote: String): WorkoutPlan {
        val goal = FitnessGoal.fromRaw(profile.goal)
        val equipment = EquipmentType.fromRaw(profile.equipment)
        val activity = ActivityLevel.fromRaw(profile.activityLevel)
        val gender = Gender.fromRaw(profile.gender)
        val daysCount = profile.workoutDaysPerWeek.toInt().coerceIn(2, 6)

        val prompt = """
            شما یک مربی حرفه‌ای بدنسازی و تناسب اندام فارسی‌زبان هستید.
            یک برنامه تمرینی شخصی‌سازی‌شده و علمی به زبان فارسی روان برای این کاربر طراحی کنید:
            - جنسیت: ${gender.titleFa}، سن: ${profile.age} سال، قد: ${profile.heightCm} سانتی‌متر، وزن: ${profile.weightKg} کیلوگرم
            - سطح فعالیت: ${activity.titleFa}
            - هدف اصلی: ${goal.titleFa}
            - تجهیزات در دسترس: ${equipment.titleFa}
            - تعداد روز تمرین در هفته: $daysCount روز
            ${if (focusNote.isNotBlank()) "- ترجیح یا نکته کاربر: $focusNote" else ""}

            قوانین:
            - دقیقاً $daysCount روز تمرینی تولید کنید.
            - در هر روز ۴ تا ۵ حرکت کاربردی و متناسب با تجهیزات انتخاب کنید.
            - همه نام‌ها، عضلات هدف و نکات فرم صحیح کاملاً به زبان فارسی و واضح باشند.
        """.trimIndent()

        val jsonText = streamStructuredJson(primaryWorkoutModel, fallbackWorkoutModel, prompt)
        if (jsonText.isBlank()) {
            throw IllegalStateException("پاسخ خالی از هوش مصنوعی دریافت شد.")
        }

        val root = JSONObject(jsonText)
        val daysArray = root.getJSONArray("days")
        val parsedDays = (0 until daysArray.length()).map { idx ->
            val dayObj = daysArray.getJSONObject(idx)
            val exArray = dayObj.getJSONArray("exercises")
            val exercises = (0 until exArray.length()).map { exIdx ->
                val exObj = exArray.getJSONObject(exIdx)
                WorkoutExercise(
                    name = exObj.optString("name", "حرکت تمرینی"),
                    muscleGroup = exObj.optString("muscleGroup", "کل بدن"),
                    sets = exObj.optLong("sets", 3L).coerceIn(1L, 12L),
                    reps = exObj.optString("reps", "12"),
                    restSeconds = exObj.optLong("restSeconds", 60L).coerceIn(15L, 240L),
                    notes = exObj.optString("notes", "")
                )
            }
            WorkoutDay(
                dayIndex = dayObj.optLong("dayIndex", (idx + 1).toLong()),
                dayTitle = dayObj.optString("dayTitle", "روز ${idx + 1}"),
                focusArea = dayObj.optString("focusArea", "فول‌بادی"),
                estimatedMinutes = dayObj.optLong("estimatedMinutes", 35L).coerceIn(10L, 180L),
                estimatedCalories = dayObj.optLong("estimatedCalories", 220L).coerceIn(30L, 1500L),
                exercises = exercises
            )
        }

        if (parsedDays.isEmpty()) {
            throw IllegalStateException("برنامه تمرینی معتبری تولید نشد.")
        }

        return WorkoutPlan(
            title = root.optString("title", "برنامه تمرینی هوشمند").take(100),
            goal = profile.goal,
            equipment = profile.equipment,
            daysPerWeek = parsedDays.size.toLong(),
            summary = root.optString("summary", "").take(500),
            generatedByAi = true,
            active = true,
            days = parsedDays
        )
    }

    suspend fun estimateFoodNutrition(foodDescription: String): FoodCatalogItem {
        val prompt = """
            شما یک متخصص تغذیه مسلط به غذاهای ایرانی و بین‌المللی (مشابه پایگاه داده Cronometer) هستید.
            ارزش غذایی دقیق این وعده یا ماده غذایی را محاسبه و برآورد کنید:
            "$foodDescription"

            تمام مقادیر کالری، درشت‌مغذی‌ها (پروتئین، کربوهیدرات، چربی، فیبر) و ریزمغذی‌ها (ویتامین‌های A، C، D، B12 و آهن، کلسیم، پتاسیم، منیزیم، روی، سدیم) را به صورت منطقی و عددی برگردانید.
        """.trimIndent()

        val jsonText = streamStructuredJson(primaryFoodModel, fallbackFoodModel, prompt)
        if (jsonText.isBlank()) {
            throw IllegalStateException("پاسخ خالی از هوش مصنوعی دریافت شد.")
        }

        val json = JSONObject(jsonText)
        return FoodCatalogItem(
            id = "ai_${UUID.randomUUID()}",
            nameFa = json.optString("nameFa", foodDescription).take(100),
            categoryFa = "تخمین هوشمند",
            servingLabel = json.optString("servingLabel", "۱ پرس").take(60),
            calories = json.optDouble("calories", 0.0).coerceIn(0.0, 5000.0),
            proteinG = json.optDouble("proteinG", 0.0).coerceIn(0.0, 300.0),
            carbsG = json.optDouble("carbsG", 0.0).coerceIn(0.0, 600.0),
            fatG = json.optDouble("fatG", 0.0).coerceIn(0.0, 300.0),
            fiberG = json.optDouble("fiberG", 0.0).coerceIn(0.0, 100.0),
            vitAMcg = json.optDouble("vitAMcg", 0.0).coerceIn(0.0, 20000.0),
            vitCMg = json.optDouble("vitCMg", 0.0).coerceIn(0.0, 5000.0),
            vitDMcg = json.optDouble("vitDMcg", 0.0).coerceIn(0.0, 500.0),
            vitB12Mcg = json.optDouble("vitB12Mcg", 0.0).coerceIn(0.0, 500.0),
            ironMg = json.optDouble("ironMg", 0.0).coerceIn(0.0, 200.0),
            calciumMg = json.optDouble("calciumMg", 0.0).coerceIn(0.0, 5000.0),
            potassiumMg = json.optDouble("potassiumMg", 0.0).coerceIn(0.0, 10000.0),
            magnesiumMg = json.optDouble("magnesiumMg", 0.0).coerceIn(0.0, 2000.0),
            zincMg = json.optDouble("zincMg", 0.0).coerceIn(0.0, 200.0),
            sodiumMg = json.optDouble("sodiumMg", 0.0).coerceIn(0.0, 10000.0)
        )
    }
}
