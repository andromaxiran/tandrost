package com.example.data

import com.example.core.PersianFormatters
import com.example.model.ActivityLevel
import com.example.model.EquipmentType
import com.example.model.FitnessGoal
import com.example.model.FoodCatalogItem
import com.example.model.UserProfile
import com.example.model.WorkoutDay
import com.example.model.WorkoutExercise
import com.example.model.WorkoutPlan
import java.util.UUID
import kotlin.math.roundToInt

internal object OfflineCoachEngine {

    private data class ExerciseTemplate(
        val name: String,
        val muscleGroup: String,
        val category: String,
        val equipmentMask: Set<EquipmentType>,
        val defaultReps: String,
        val isHighImpact: Boolean = false
    )

    private val exerciseLibrary = listOf(
        // Chest & Push
        ExerciseTemplate("شنا سوئدی استاندارد", "سینه و پشت‌بازو", "chest", setOf(EquipmentType.BODYWEIGHT, EquipmentType.DUMBBELLS), "۱۰ تا ۱۵"),
        ExerciseTemplate("شنا سوئدی دست باز", "سینه", "chest", setOf(EquipmentType.BODYWEIGHT, EquipmentType.DUMBBELLS), "۱۰ تا ۱۴"),
        ExerciseTemplate("پرس سینه دمبل روی زمین", "سینه", "chest", setOf(EquipmentType.DUMBBELLS, EquipmentType.FULL_GYM), "۱۰ تا ۱۲"),
        ExerciseTemplate("پرس بالاسینه دمبل", "بالاسینه", "chest", setOf(EquipmentType.DUMBBELLS, EquipmentType.FULL_GYM), "۱۰ تا ۱۲"),
        ExerciseTemplate("پرس سینه هالتر", "سینه", "chest", setOf(EquipmentType.FULL_GYM), "۸ تا ۱۰"),
        ExerciseTemplate("قفسه سینه دمبل (فلای)", "سینه", "chest", setOf(EquipmentType.DUMBBELLS, EquipmentType.FULL_GYM), "۱۲ تا ۱۵"),
        ExerciseTemplate("دیپ روی نیمکت یا صندلی", "پشت‌بازو و سینه", "arms", setOf(EquipmentType.BODYWEIGHT, EquipmentType.DUMBBELLS), "۱۰ تا ۱۵"),
        ExerciseTemplate("پشت‌بازو سیم‌کش طنابی", "پشت‌بازو", "arms", setOf(EquipmentType.FULL_GYM), "۱۲ تا ۱۵"),
        ExerciseTemplate("پشت‌بازو دمبل تک‌دست بالای سر", "پشت‌بازو", "arms", setOf(EquipmentType.DUMBBELLS, EquipmentType.FULL_GYM), "۱۰ تا ۱۲"),

        // Back & Pull
        ExerciseTemplate("سوپرمن روی مت", "فیله کمر و پشت", "back", setOf(EquipmentType.BODYWEIGHT, EquipmentType.DUMBBELLS), "۱۲ تا ۱۵"),
        ExerciseTemplate("زیربغل با کش یا حوله ایزومتریک", "زیربغل و پشت", "back", setOf(EquipmentType.BODYWEIGHT, EquipmentType.DUMBBELLS), "۱۲ تا ۱۵"),
        ExerciseTemplate("زیربغل دمبل تک‌خم", "زیربغل", "back", setOf(EquipmentType.DUMBBELLS, EquipmentType.FULL_GYM), "۱۰ تا ۱۲"),
        ExerciseTemplate("پارویی دمبل خم (بنت‌اور رو)", "پشت میانی", "back", setOf(EquipmentType.DUMBBELLS, EquipmentType.FULL_GYM), "۱۰ تا ۱۲"),
        ExerciseTemplate("لت سیم‌کش دست باز", "زیربغل", "back", setOf(EquipmentType.FULL_GYM), "۱۰ تا ۱۲"),
        ExerciseTemplate("قایقی نشسته سیم‌کش", "پشت میانی", "back", setOf(EquipmentType.FULL_GYM), "۱۰ تا ۱۲"),
        ExerciseTemplate("جلوبازو دمبل ایستاده", "جلوبازو", "arms", setOf(EquipmentType.DUMBBELLS, EquipmentType.FULL_GYM), "۱۰ تا ۱۲"),
        ExerciseTemplate("جلوبازو چکشی دمبل", "جلوبازو و ساعد", "arms", setOf(EquipmentType.DUMBBELLS, EquipmentType.FULL_GYM), "۱۲"),

        // Shoulders
        ExerciseTemplate("شنا پایک (فشار شانه)", "سرشانه", "shoulders", setOf(EquipmentType.BODYWEIGHT), "۸ تا ۱۲"),
        ExerciseTemplate("پرس سرشانه دمبل نشسته", "سرشانه", "shoulders", setOf(EquipmentType.DUMBBELLS, EquipmentType.FULL_GYM), "۱۰ تا ۱۲"),
        ExerciseTemplate("نشر از جانب دمبل", "سرشانه میانی", "shoulders", setOf(EquipmentType.DUMBBELLS, EquipmentType.FULL_GYM), "۱۲ تا ۱۵"),
        ExerciseTemplate("نشر خم دمبل (پشت شانه)", "سرشانه خلفی", "shoulders", setOf(EquipmentType.DUMBBELLS, EquipmentType.FULL_GYM), "۱۲ تا ۱۵"),
        ExerciseTemplate("فیس‌پول سیم‌کش", "پشت شانه", "shoulders", setOf(EquipmentType.FULL_GYM), "۱۲ تا ۱۵"),

        // Legs & Glutes
        ExerciseTemplate("اسکوات وزن بدن", "چهارسر ران و باسن", "legs", setOf(EquipmentType.BODYWEIGHT, EquipmentType.DUMBBELLS), "۱۵ تا ۲۰"),
        ExerciseTemplate("لانگز متناوب به جلو", "پا و باسن", "legs", setOf(EquipmentType.BODYWEIGHT, EquipmentType.DUMBBELLS, EquipmentType.FULL_GYM), "۱۲ هر پا"),
        ExerciseTemplate("پل باسن (گلوت بریج)", "باسن و همسترینگ", "legs", setOf(EquipmentType.BODYWEIGHT, EquipmentType.DUMBBELLS), "۱۵ تا ۲۰"),
        ExerciseTemplate("اسکوات جام با دمبل (گابلت اسکوات)", "چهارسر ران و باسن", "legs", setOf(EquipmentType.DUMBBELLS, EquipmentType.FULL_GYM), "۱۰ تا ۱۲"),
        ExerciseTemplate("ددلیفت رومانیایی دمبل", "همسترینگ و باسن", "legs", setOf(EquipmentType.DUMBBELLS, EquipmentType.FULL_GYM), "۱۰ تا ۱۲"),
        ExerciseTemplate("اسکوات هالتر یا پرس پا دستگاه", "چهارسر ران", "legs", setOf(EquipmentType.FULL_GYM), "۸ تا ۱۲"),
        ExerciseTemplate("جلوپا دستگاه", "چهارسر ران", "legs", setOf(EquipmentType.FULL_GYM), "۱۲ تا ۱۵"),
        ExerciseTemplate("پشت‌پا دستگاه خوابیده", "همسترینگ", "legs", setOf(EquipmentType.FULL_GYM), "۱۲"),
        ExerciseTemplate("ساق پا ایستاده", "ساق پا", "legs", setOf(EquipmentType.BODYWEIGHT, EquipmentType.DUMBBELLS, EquipmentType.FULL_GYM), "۱۵ تا ۲۰"),

        // Core & Abs
        ExerciseTemplate("پلانک استاندارد", "شکم و مرکز بدن", "core", setOf(EquipmentType.BODYWEIGHT, EquipmentType.DUMBBELLS, EquipmentType.FULL_GYM), "۴۰ تا ۶۰ ثانیه"),
        ExerciseTemplate("کرانچ دوچرخه", "شکم و پهلو", "core", setOf(EquipmentType.BODYWEIGHT, EquipmentType.DUMBBELLS, EquipmentType.FULL_GYM), "۲۰ تکرار"),
        ExerciseTemplate("بالا آوردن پا خوابیده (لگ‌ریز)", "زیرشکم", "core", setOf(EquipmentType.BODYWEIGHT, EquipmentType.DUMBBELLS, EquipmentType.FULL_GYM), "۱۲ تا ۱۵"),
        ExerciseTemplate("چرخش روسی (راشن تویست)", "پهلو و مایل شکم", "core", setOf(EquipmentType.BODYWEIGHT, EquipmentType.DUMBBELLS, EquipmentType.FULL_GYM), "۲۰ تکرار"),
        ExerciseTemplate("کوهنوردی (ماونتین کلایمبر)", "شکم و چربی‌سوزی", "core", setOf(EquipmentType.BODYWEIGHT, EquipmentType.DUMBBELLS, EquipmentType.FULL_GYM), "۳۰ ثانیه", isHighImpact = true),

        // Cardio / Conditioning
        ExerciseTemplate("پروانه (جامپینگ جک)", "هوازی کل بدن", "cardio", setOf(EquipmentType.BODYWEIGHT, EquipmentType.DUMBBELLS, EquipmentType.FULL_GYM), "۴۵ ثانیه", isHighImpact = true),
        ExerciseTemplate("زانوبلند درجا", "هوازی و پایین‌تنه", "cardio", setOf(EquipmentType.BODYWEIGHT, EquipmentType.DUMBBELLS), "۴۰ ثانیه", isHighImpact = true),
        ExerciseTemplate("برپی اصلاح‌شده", "کل بدن و چربی‌سوزی", "cardio", setOf(EquipmentType.BODYWEIGHT, EquipmentType.DUMBBELLS), "۸ تا ۱۲", isHighImpact = true),
        ExerciseTemplate("راه‌رفتن تند یا تردمیل شیب‌دار", "هوازی ایمن", "cardio", setOf(EquipmentType.BODYWEIGHT, EquipmentType.DUMBBELLS, EquipmentType.FULL_GYM), "۱۲ دقیقه")
    )

    fun buildPersonalizedWorkoutPlan(profile: UserProfile, focusNote: String): WorkoutPlan {
        val goal = FitnessGoal.fromRaw(profile.goal)
        val equipment = EquipmentType.fromRaw(profile.equipment)
        val activity = ActivityLevel.fromRaw(profile.activityLevel)
        val daysCount = profile.workoutDaysPerWeek.toInt().coerceIn(2, 6)
        val normalizedNote = normalizePersian(focusNote)

        val focusAbs = anyMatch(normalizedNote, "شکم", "پهلو", "کر", "core", "abs", "میان تنه")
        val focusUpper = anyMatch(normalizedNote, "بالاتنه", "سینه", "بازو", "سرشانه", "شانه", "پشت", "زیربغل")
        val focusLower = anyMatch(normalizedNote, "پا", "باسن", "ران", "ساق", "پایین تنه")
        val focusFatLoss = anyMatch(normalizedNote, "چربی", "لاغر", "هوازی", "کاهش وزن", "hiit") || goal == FitnessGoal.LOSE_WEIGHT
        val lowImpact = anyMatch(normalizedNote, "مبتدی", "سبک", "زانو", "کمر", "بدون پرش") || profile.age >= 55

        val baseSets = when {
            lowImpact -> 3L
            goal == FitnessGoal.BUILD_MUSCLE -> 4L
            activity == ActivityLevel.SEDENTARY || activity == ActivityLevel.LIGHT -> 3L
            else -> 3L
        }
        val baseRest = when {
            focusFatLoss -> 45L
            goal == FitnessGoal.BUILD_MUSCLE -> 75L
            goal == FitnessGoal.ENDURANCE -> 40L
            else -> 60L
        }

        val available = exerciseLibrary.filter { template ->
            equipment in template.equipmentMask && !(lowImpact && template.isHighImpact)
        }

        fun pick(categories: List<String>, count: Int, seedOffset: Int): List<WorkoutExercise> {
            val pool = available.filter { it.category in categories }
            if (pool.isEmpty()) return emptyList()
            val rotated = pool.indices.map { i -> pool[(i + seedOffset) % pool.size] }
            return rotated.take(count).map { t ->
                WorkoutExercise(
                    name = t.name,
                    muscleGroup = t.muscleGroup,
                    sets = if (t.category == "core" || t.category == "cardio") 3L else baseSets,
                    reps = t.defaultReps,
                    restSeconds = if (t.category == "cardio") 35L else baseRest,
                    notes = if (lowImpact) "با کنترل کامل و بدون فشار ناگهانی به مفاصل اجرا کنید."
                    else "تنفس منظم و دامنه حرکتی کامل را حفظ کنید."
                )
            }
        }

        val dayBlueprints: List<Triple<String, String, List<String>>> = when (daysCount) {
            2 -> listOf(
                Triple("روز اول: تمام بدن (قدرت و تعادل)", "کل بدن", listOf("chest", "back", "legs", "core")),
                Triple("روز دوم: تمام بدن و چربی‌سوزی", "کل بدن و مرکزی", listOf("shoulders", "legs", "arms", "cardio", "core"))
            )
            3 -> listOf(
                Triple("روز اول: بالاتنه و شکم", "سینه، پشت و شانه", listOf("chest", "back", "shoulders", "core")),
                Triple("روز دوم: پایین‌تنه و باسن", "پا و عضلات مرکزی", listOf("legs", "core")),
                Triple("روز سوم: فول‌بادی و آمادگی جسمانی", "کل بدن", listOf("chest", "back", "legs", "arms", "cardio"))
            )
            4 -> listOf(
                Triple("روز اول: بالاتنه (فشار و بازو)", "سینه، سرشانه، پشت‌بازو", listOf("chest", "shoulders", "arms")),
                Triple("روز دوم: پایین‌تنه و شکم", "ران، باسن و شکم", listOf("legs", "core")),
                Triple("روز سوم: بالاتنه (کشش و پشت)", "زیربغل، پشت و جلوبازو", listOf("back", "arms", "shoulders")),
                Triple("روز چهارم: کل بدن و چربی‌سوزی", "کل بدن و مرکزی", listOf("legs", "chest", "cardio", "core"))
            )
            5 -> listOf(
                Triple("روز اول: سینه و پشت‌بازو", "سینه و پشت‌بازو", listOf("chest", "arms")),
                Triple("روز دوم: پشت، زیربغل و جلوبازو", "پشت و جلوبازو", listOf("back", "arms")),
                Triple("روز سوم: پایین‌تنه و باسن", "چهارسر، همسترینگ و باسن", listOf("legs")),
                Triple("روز چهارم: سرشانه و شکم تخصصی", "سرشانه و عضلات مرکزی", listOf("shoulders", "core")),
                Triple("روز پنجم: فول‌بادی و هوازی", "کل بدن", listOf("legs", "chest", "cardio", "core"))
            )
            else -> listOf(
                Triple("روز اول: فشار (سینه و سرشانه)", "سینه، شانه، پشت‌بازو", listOf("chest", "shoulders", "arms")),
                Triple("روز دوم: کشش (پشت و جلوبازو)", "زیربغل، پشت، جلوبازو", listOf("back", "arms")),
                Triple("روز سوم: پا و شکم", "پایین‌تنه و مرکزی", listOf("legs", "core")),
                Triple("روز چهارم: بالاتنه قدرتی", "بالاتنه کامل", listOf("chest", "back", "shoulders")),
                Triple("روز پنجم: باسن، همسترینگ و شکم", "پایین‌تنه و پهلو", listOf("legs", "core")),
                Triple("روز ششم: فول‌بادی و استقامت", "کل بدن و هوازی", listOf("cardio", "core", "chest", "legs"))
            )
        }

        val generatedDays = dayBlueprints.mapIndexed { idx, (title, focusArea, cats) ->
            val targetCategories = buildList {
                addAll(cats)
                if (focusAbs && "core" !in cats) add("core")
                if (focusUpper && idx % 2 == 0 && "chest" !in cats) add("chest")
                if (focusLower && idx % 2 == 1 && "legs" !in cats) add("legs")
                if (focusFatLoss && idx == dayBlueprints.lastIndex && "cardio" !in cats) add("cardio")
            }
            val exercises = pick(targetCategories, count = if (lowImpact) 4 else 5, seedOffset = idx * 2)
            val estMinutes = (exercises.size * 8L + if (focusFatLoss) 6L else 4L).coerceIn(25L, 75L)
            val weightFactor = (profile.weightKg / 70.0).coerceIn(0.65, 1.6)
            val intensity = if (focusFatLoss || goal == FitnessGoal.ENDURANCE) 7.5 else 6.2
            val estCalories = (estMinutes * intensity * weightFactor).roundToInt().toLong().coerceIn(140L, 650L)
            WorkoutDay(
                dayIndex = (idx + 1).toLong(),
                dayTitle = title,
                focusArea = if (focusAbs && "شکم" !in focusArea) "$focusArea + شکم" else focusArea,
                estimatedMinutes = estMinutes,
                estimatedCalories = estCalories,
                exercises = exercises
            )
        }

        val focusSuffix = if (focusNote.isNotBlank()) " (${focusNote.trim().take(28)})" else ""
        return WorkoutPlan(
            title = "برنامه ${PersianFormatters.formatInt(daysCount)} روزه ${goal.titleFa}$focusSuffix",
            goal = profile.goal,
            equipment = profile.equipment,
            daysPerWeek = daysCount.toLong(),
            summary = "طراحی‌شده به‌صورت آفلاین و اختصاصی برای ${equipment.titleFa} با هدف ${goal.titleFa}.",
            generatedByAi = true,
            active = true,
            days = generatedDays
        )
    }

    private data class ExtraFoodSpec(
        val keywords: List<String>,
        val item: FoodCatalogItem,
        val defaultGrams: Double
    )

    private val extraFoods: List<ExtraFoodSpec> = listOf(
        ExtraFoodSpec(
            listOf("باقالی پلو", "باقالی‌پلو", "باقالاپلو"),
            FoodCatalogItem("off_baghali", "باقالی‌پلو با مرغ یا گوشت", "غذای ایرانی", "۱ پرس (۳۵۰ گرم)", 565.0, 30.0, 66.0, 19.0, 5.5, 40.0, 6.0, 0.2, 1.4, 3.2, 55.0, 490.0, 58.0, 2.4, 620.0),
            350.0
        ),
        ExtraFoodSpec(
            listOf("زرشک پلو", "زرشک‌پلو"),
            FoodCatalogItem("off_zereshk", "زرشک‌پلو با مرغ", "غذای ایرانی", "۱ پرس (۳۶۰ گرم)", 590.0, 35.0, 72.0, 17.0, 2.4, 75.0, 9.0, 0.2, 0.7, 2.3, 42.0, 510.0, 52.0, 2.1, 610.0),
            360.0
        ),
        ExtraFoodSpec(
            listOf("فسنجان", "فسنجون"),
            FoodCatalogItem("off_fesenjan", "خورشت فسنجان با برنج", "غذای ایرانی", "۱ پرس (۳۵۰ گرم)", 680.0, 23.0, 60.0, 39.0, 4.0, 28.0, 3.0, 0.2, 0.8, 3.5, 62.0, 440.0, 88.0, 2.9, 540.0),
            350.0
        ),
        ExtraFoodSpec(
            listOf("آبگوشت", "دیزی"),
            FoodCatalogItem("off_dizi", "آبگوشت (دیزی)", "غذای ایرانی", "۱ کاسه کامل (۴۰۰ گرم)", 520.0, 28.0, 44.0, 25.0, 8.2, 65.0, 14.0, 0.3, 2.2, 4.8, 72.0, 690.0, 64.0, 4.1, 780.0),
            400.0
        ),
        ExtraFoodSpec(
            listOf("کوکو سبزی", "کوکوی سبزی"),
            FoodCatalogItem("off_kookoo_sabzi", "کوکو سبزی", "غذای ایرانی", "۲ تکه متوسط (۱۶۰ گرم)", 260.0, 11.5, 9.0, 19.5, 3.6, 260.0, 22.0, 1.2, 0.8, 2.7, 92.0, 390.0, 42.0, 1.3, 390.0),
            160.0
        ),
        ExtraFoodSpec(
            listOf("کتلت", "شامی"),
            FoodCatalogItem("off_kotlet", "کتلت گوشت و سیب‌زمینی", "غذای ایرانی", "۲ عدد متوسط (۱۵۰ گرم)", 335.0, 17.0, 22.0, 20.0, 2.2, 18.0, 9.0, 0.2, 1.4, 2.4, 26.0, 380.0, 32.0, 2.7, 460.0),
            150.0
        ),
        ExtraFoodSpec(
            listOf("الویه", "سالاد الویه"),
            FoodCatalogItem("off_olivieh", "سالاد الویه", "پیش‌غذا و ساندویچ", "۱ پیش‌دستی (۲۰۰ گرم)", 390.0, 15.5, 24.0, 25.5, 2.4, 65.0, 8.0, 0.6, 0.7, 1.3, 34.0, 310.0, 26.0, 1.1, 560.0),
            200.0
        ),
        ExtraFoodSpec(
            listOf("ماکارونی", "پاستا", "اسپاگتی"),
            FoodCatalogItem("off_pasta", "ماکارونی با گوشت یا مرغ", "غذاهای محبوب", "۱ بشقاب (۳۰۰ گرم)", 470.0, 19.5, 64.0, 14.5, 3.8, 55.0, 8.0, 0.1, 1.1, 2.8, 38.0, 340.0, 44.0, 2.1, 590.0),
            300.0
        ),
        ExtraFoodSpec(
            listOf("پیتزا"),
            FoodCatalogItem("off_pizza", "پیتزا مخلوط", "فست‌فود", "۲ برش (۲۲۰ گرم)", 540.0, 23.0, 56.0, 24.0, 3.0, 95.0, 6.0, 0.4, 0.9, 2.6, 280.0, 290.0, 38.0, 2.2, 980.0),
            220.0
        ),
        ExtraFoodSpec(
            listOf("برگر", "همبرگر", "چیزبرگر"),
            FoodCatalogItem("off_burger", "همبرگر خانگی", "ساندویچ", "۱ عدد (۲۱۰ گرم)", 480.0, 26.0, 38.0, 24.0, 2.5, 30.0, 5.0, 0.3, 2.1, 3.4, 95.0, 360.0, 36.0, 4.3, 740.0),
            210.0
        ),
        ExtraFoodSpec(
            listOf("سیب زمینی", "سیب‌زمینی"),
            FoodCatalogItem("off_potato", "سیب‌زمینی آب‌پز یا تنوری", "کربوهیدرات", "۱ عدد متوسط (۱۷۰ گرم)", 148.0, 3.5, 34.0, 0.2, 3.3, 0.0, 22.0, 0.0, 0.0, 1.3, 18.0, 710.0, 42.0, 0.5, 14.0),
            170.0
        ),
        ExtraFoodSpec(
            listOf("تن ماهی"),
            FoodCatalogItem("off_tuna", "کنسرو تن ماهی (آبکش‌شده)", "پروتئین", "۱ قوطی (۱۲۰ گرم)", 185.0, 31.0, 0.0, 6.2, 0.0, 22.0, 0.0, 3.8, 2.9, 1.4, 16.0, 285.0, 36.0, 1.0, 380.0),
            120.0
        ),
        ExtraFoodSpec(
            listOf("پروتئین وی", "وی پروتئین", "مکمل پروتئین"),
            FoodCatalogItem("off_whey", "پروتئین وی", "مکمل ورزشی", "۱ اسکوپ (۳۰ گرم)", 118.0, 24.0, 2.5, 1.3, 0.0, 0.0, 0.0, 0.0, 0.5, 0.2, 130.0, 150.0, 22.0, 0.4, 55.0),
            30.0
        ),
        ExtraFoodSpec(
            listOf("کره بادام زمینی", "بادام زمینی"),
            FoodCatalogItem("off_pb", "کره بادام‌زمینی طبیعی", "چربی سالم", "۱ قاشق غذاخوری (۱۶ گرم)", 95.0, 4.0, 3.2, 8.1, 1.1, 0.0, 0.0, 0.0, 0.0, 0.3, 8.0, 105.0, 27.0, 0.5, 5.0),
            16.0
        ),
        ExtraFoodSpec(
            listOf("گردو"),
            FoodCatalogItem("off_walnut", "مغز گردو", "آجیل", "۴ عدد کامل (۱۶ گرم)", 105.0, 2.4, 2.2, 10.4, 1.1, 1.0, 0.2, 0.0, 0.0, 0.5, 16.0, 71.0, 25.0, 0.5, 0.0),
            16.0
        ),
        ExtraFoodSpec(
            listOf("نان لواش", "لواش"),
            FoodCatalogItem("off_lavash", "نان لواش", "نان و غلات", "۱ عدد کوچک (۳۰ گرم)", 82.0, 2.6, 16.5, 0.5, 0.9, 0.0, 0.0, 0.0, 0.0, 0.7, 10.0, 42.0, 11.0, 0.3, 150.0),
            30.0
        ),
        ExtraFoodSpec(
            listOf("قهوه", "اسپرسو", "آمریکانو"),
            FoodCatalogItem("off_coffee", "قهوه تلخ یا اسپرسو", "نوشیدنی", "۱ فنجان (۱۵۰ میلی‌لیتر)", 4.0, 0.3, 0.4, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 4.0, 88.0, 9.0, 0.0, 3.0),
            150.0
        ),
        ExtraFoodSpec(
            listOf("چای"),
            FoodCatalogItem("off_tea", "چای تازه دم بدون قند", "نوشیدنی", "۱ استکان (۱۵۰ میلی‌لیتر)", 2.0, 0.0, 0.4, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 55.0, 4.0, 0.0, 4.0),
            150.0
        ),
        ExtraFoodSpec(
            listOf("هندوانه"),
            FoodCatalogItem("off_watermelon", "هندوانه تازه", "میوه", "۱ قاچ متوسط (۲۰۰ گرم)", 60.0, 1.2, 15.1, 0.3, 0.8, 56.0, 16.2, 0.0, 0.0, 0.5, 14.0, 224.0, 20.0, 0.2, 2.0),
            200.0
        ),
        ExtraFoodSpec(
            listOf("حلیم"),
            FoodCatalogItem("off_halim", "حلیم گندم و بوقلمون", "صبحانه", "۱ کاسه متوسط (۳۰۰ گرم)", 390.0, 17.0, 48.0, 14.0, 4.5, 12.0, 0.0, 0.1, 0.6, 2.8, 35.0, 260.0, 48.0, 2.2, 540.0),
            300.0
        ),
        ExtraFoodSpec(
            listOf("عسل"),
            FoodCatalogItem("off_honey", "عسل طبیعی", "شیرین‌کننده", "۱ قاشق غذاخوری (۲۱ گرم)", 64.0, 0.1, 17.3, 0.0, 0.0, 0.0, 0.1, 0.0, 0.0, 0.1, 1.0, 11.0, 1.0, 0.0, 1.0),
            21.0
        ),
        ExtraFoodSpec(
            listOf("پسته"),
            FoodCatalogItem("off_pistachio", "پسته خام", "آجیل", "۱ مشت کوچک (۲۸ گرم)", 159.0, 5.7, 7.7, 12.8, 3.0, 7.0, 1.6, 0.0, 0.0, 1.1, 30.0, 291.0, 34.0, 0.6, 1.0),
            28.0
        )
    )

    fun estimateNutritionOffline(foodDescription: String): FoodCatalogItem {
        val cleanInput = foodDescription.trim()
        val normalizedInput = normalizePersian(cleanInput)

        // 1. Check direct exact-name match first (e.g. "قورمه‌سبزی با برنج", "عدس‌پلو با کشمش")
        findDirectCatalogOrSpecMatch(normalizedInput)?.let { (matchedItem, defaultGrams) ->
            val factor = extractQuantityFactor(normalizedInput, defaultGrams)
            return scaleFood(matchedItem, factor, cleanInput, keepOriginalName = false)
        }

        // 2. Try splitting multi-item meals (e.g. "۲ عدد تخم مرغ و ۱ کف دست سنگک")
        val segments = normalizedInput
            .split(Regex("\\s+(?:و|با|همراه)\\s+|[,،+]"))
            .map { it.trim() }
            .filter { it.length >= 2 }

        if (segments.size > 1) {
            val matchedParts = segments.mapNotNull { seg ->
                findExactOrBestMatch(seg)?.let { (item, grams) ->
                    val factor = extractQuantityFactor(seg, grams)
                    scaleFood(item, factor, seg, keepOriginalName = false)
                }
            }
            if (matchedParts.size >= 2) {
                return combineFoods(cleanInput, matchedParts)
            }
        }

        // 3. Single-item keyword alias match
        findExactOrBestMatch(normalizedInput)?.let { (matchedItem, defaultGrams) ->
            val factor = extractQuantityFactor(normalizedInput, defaultGrams)
            return scaleFood(matchedItem, factor, cleanInput, keepOriginalName = false)
        }

        // 4. Heuristic category estimator for unfamiliar dishes
        val heuristic = estimateByCategoryHeuristic(cleanInput, normalizedInput)
        val factor = extractQuantityFactor(normalizedInput, 250.0)
        return scaleFood(heuristic, factor, cleanInput, keepOriginalName = true)
    }

    private fun findDirectCatalogOrSpecMatch(normalizedText: String): Pair<FoodCatalogItem, Double>? {
        for (item in IranianFoodCatalog.items) {
            val normName = normalizePersian(item.nameFa)
            if (normName == normalizedText || normName in normalizedText) {
                val grams = extractGramsFromLabel(item.servingLabel) ?: 150.0
                return item to grams
            }
        }
        return null
    }

    private fun findExactOrBestMatch(normalizedText: String): Pair<FoodCatalogItem, Double>? {
        val catalogPairs = IranianFoodCatalog.items.map { item ->
            val normName = normalizePersian(item.nameFa)
            val grams = extractGramsFromLabel(item.servingLabel) ?: 150.0
            Triple(item, normName, grams)
        }

        // Match extra keyword specs first when exact keyword appears
        for (spec in extraFoods) {
            if (spec.keywords.any { normalizePersian(it) in normalizedText }) {
                return spec.item to spec.defaultGrams
            }
        }

        // Match IranianFoodCatalog by name or primary keywords
        val directCatalog = catalogPairs.firstOrNull { (_, normName, _) ->
            normName in normalizedText || normalizedText in normName
        }
        if (directCatalog != null) {
            return directCatalog.first to directCatalog.third
        }

        val keywordAliases = listOf(
            "قورمه" to "ghormeh_sabzi_rice",
            "کوبیده" to "chelo_kabab_koobideh",
            "جوجه" to "joojeh_kabab_rice",
            "عدس پلو" to "adas_polo",
            "آش" to "ash_reshteh",
            "کشک بادمجان" to "kashke_bademjan",
            "میرزا" to "mirza_ghasemi",
            "قیمه" to "gheymeh_rice",
            "سنگک" to "sangak_bread",
            "بربری" to "barbari_bread",
            "برنج" to "kateh_rice",
            "چلو" to "kateh_rice",
            "کته" to "kateh_rice",
            "جو دوسر" to "oats_cooked",
            "تخم مرغ" to "boiled_egg",
            "پنیر" to "cheese_walnut",
            "املت" to "omelette_tomato",
            "مرغ" to "chicken_breast_grilled",
            "ماهی" to "trout_grilled",
            "قزل" to "trout_grilled",
            "ماست" to "greek_yogurt",
            "شیر" to "milk_lowfat",
            "دوغ" to "doogh_mint",
            "سالاد" to "shirazi_salad",
            "موز" to "banana",
            "سیب" to "apple",
            "پرتقال" to "orange",
            "خرما" to "dates_bam",
            "بادام" to "almonds",
            "عدسی" to "lentil_soup"
        )
        for ((kw, catalogId) in keywordAliases) {
            if (normalizePersian(kw) in normalizedText) {
                val found = catalogPairs.firstOrNull { it.first.id == catalogId }
                if (found != null) return found.first to found.third
            }
        }
        return null
    }

    private fun estimateByCategoryHeuristic(rawName: String, norm: String): FoodCatalogItem {
        return when {
            anyMatch(norm, "خورشت", "خورش", "پلو", "چلو") -> FoodCatalogItem(
                "est_stew", rawName, "برآورد آفلاین", "۱ پرس (۳۲۰ گرم)",
                510.0, 22.0, 62.0, 19.0, 4.5, 90.0, 10.0, 0.2, 1.2, 3.1, 60.0, 460.0, 48.0, 2.5, 620.0
            )
            anyMatch(norm, "کباب", "استیک", "گوشت", "بره", "فیله") -> FoodCatalogItem(
                "est_grill", rawName, "برآورد آفلاین", "۱ پرس (۲۰۰ گرم)",
                360.0, 36.0, 4.0, 22.0, 0.5, 25.0, 4.0, 0.3, 2.6, 3.5, 28.0, 420.0, 38.0, 4.8, 490.0
            )
            anyMatch(norm, "سوپ", "آش", "خوراک") -> FoodCatalogItem(
                "est_soup", rawName, "برآورد آفلاین", "۱ کاسه (۲۸۰ گرم)",
                240.0, 12.0, 32.0, 7.0, 5.2, 110.0, 14.0, 0.1, 0.4, 2.6, 65.0, 420.0, 40.0, 1.5, 580.0
            )
            anyMatch(norm, "سالاد", "سبزی", "کاهو", "خیار", "گوجه") -> FoodCatalogItem(
                "est_salad", rawName, "برآورد آفلاین", "۱ کاسه (۲۰۰ گرم)",
                85.0, 2.8, 12.0, 3.0, 3.8, 160.0, 28.0, 0.0, 0.0, 1.1, 48.0, 390.0, 28.0, 0.4, 140.0
            )
            anyMatch(norm, "ساندویچ", "اسنک", "سمبوسه", "فلافل") -> FoodCatalogItem(
                "est_sandwich", rawName, "برآورد آفلاین", "۱ عدد (۲۲۰ گرم)",
                430.0, 16.0, 48.0, 19.0, 4.2, 45.0, 9.0, 0.1, 0.6, 2.4, 72.0, 310.0, 34.0, 1.6, 690.0
            )
            anyMatch(norm, "کیک", "شیرینی", "بیسکویت", "شکلات", "بستنی", "دسر") -> FoodCatalogItem(
                "est_sweet", rawName, "برآورد آفلاین", "۱ تکه (۸۰ گرم)",
                285.0, 4.0, 38.0, 13.0, 1.1, 35.0, 0.0, 0.1, 0.2, 0.8, 45.0, 110.0, 18.0, 0.4, 160.0
            )
            anyMatch(norm, "آبمیوه", "شربت", "نوشابه", "اسموتی") -> FoodCatalogItem(
                "est_drink", rawName, "برآورد آفلاین", "۱ لیوان (۲۴۰ میلی‌لیتر)",
                120.0, 1.0, 29.0, 0.2, 0.6, 18.0, 36.0, 0.0, 0.0, 0.2, 22.0, 240.0, 14.0, 0.1, 15.0
            )
            else -> FoodCatalogItem(
                "est_general", rawName, "برآورد آفلاین", "۱ پرس متوسط (۲۰۰ گرم)",
                280.0, 11.0, 34.0, 11.0, 3.2, 45.0, 8.0, 0.2, 0.5, 1.8, 48.0, 290.0, 30.0, 1.2, 340.0
            )
        }
    }

    private fun extractGramsFromLabel(label: String): Double? {
        val norm = normalizePersian(label)
        val match = Regex("(\\d+(?:\\.\\d+)?)\\s*(?:گرم|میلی‌لیتر|میلی لیتر|g|ml)").find(norm)
        return match?.groupValues?.getOrNull(1)?.toDoubleOrNull()
    }

    private fun extractQuantityFactor(normText: String, defaultGrams: Double): Double {
        // Explicit grams/ml overrides serving count
        val gramMatch = Regex("(\\d+(?:\\.\\d+)?)\\s*(?:گرم|گرمی|g|میلی‌لیتر|میلی لیتر|ml)").find(normText)
        if (gramMatch != null) {
            val grams = gramMatch.groupValues[1].toDoubleOrNull()
            if (grams != null && grams > 0.0) {
                return (grams / defaultGrams.coerceAtLeast(10.0)).coerceIn(0.2, 10.0)
            }
        }
        if ("یک و نیم" in normText || "۱.۵" in normText || "1.5" in normText) return 1.5
        if ("نصف" in normText || "نیم" in normText) return 0.5

        val numMatch = Regex("^(\\d+(?:\\.\\d+)?)\\b|\\b(\\d+(?:\\.\\d+)?)\\s+(?:عدد|پرس|بشقاب|کاسه|لیوان|کفگیر|قاشق|تکه|برش|سیخ|کف دست)").find(normText)
        val rawNum = numMatch?.groupValues?.drop(1)?.firstOrNull { it.isNotBlank() }?.toDoubleOrNull()
        if (rawNum != null && rawNum in 0.25..10.0) {
            return rawNum
        }
        return 1.0
    }

    private fun scaleFood(
        item: FoodCatalogItem,
        factor: Double,
        displayName: String,
        keepOriginalName: Boolean
    ): FoodCatalogItem {
        val label = if (factor != 1.0) {
            "${PersianFormatters.formatDecimal(factor, 1)} × ${item.servingLabel}"
        } else {
            item.servingLabel
        }
        return FoodCatalogItem(
            id = "offline_${UUID.randomUUID()}",
            nameFa = if (keepOriginalName) displayName else item.nameFa,
            categoryFa = "برآورد هوشمند آفلاین",
            servingLabel = label,
            calories = item.calories * factor,
            proteinG = item.proteinG * factor,
            carbsG = item.carbsG * factor,
            fatG = item.fatG * factor,
            fiberG = item.fiberG * factor,
            vitAMcg = item.vitAMcg * factor,
            vitCMg = item.vitCMg * factor,
            vitDMcg = item.vitDMcg * factor,
            vitB12Mcg = item.vitB12Mcg * factor,
            ironMg = item.ironMg * factor,
            calciumMg = item.calciumMg * factor,
            potassiumMg = item.potassiumMg * factor,
            magnesiumMg = item.magnesiumMg * factor,
            zincMg = item.zincMg * factor,
            sodiumMg = item.sodiumMg * factor
        )
    }

    private fun combineFoods(originalQuery: String, parts: List<FoodCatalogItem>): FoodCatalogItem {
        return FoodCatalogItem(
            id = "offline_${UUID.randomUUID()}",
            nameFa = originalQuery.take(100),
            categoryFa = "برآورد هوشمند آفلاین",
            servingLabel = "${PersianFormatters.formatInt(parts.size)} قلم ترکیبی",
            calories = parts.sumOf { it.calories },
            proteinG = parts.sumOf { it.proteinG },
            carbsG = parts.sumOf { it.carbsG },
            fatG = parts.sumOf { it.fatG },
            fiberG = parts.sumOf { it.fiberG },
            vitAMcg = parts.sumOf { it.vitAMcg },
            vitCMg = parts.sumOf { it.vitCMg },
            vitDMcg = parts.sumOf { it.vitDMcg },
            vitB12Mcg = parts.sumOf { it.vitB12Mcg },
            ironMg = parts.sumOf { it.ironMg },
            calciumMg = parts.sumOf { it.calciumMg },
            potassiumMg = parts.sumOf { it.potassiumMg },
            magnesiumMg = parts.sumOf { it.magnesiumMg },
            zincMg = parts.sumOf { it.zincMg },
            sodiumMg = parts.sumOf { it.sodiumMg }
        )
    }

    private fun anyMatch(text: String, vararg keywords: String): Boolean =
        keywords.any { normalizePersian(it) in text }

    private fun normalizePersian(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input.lowercase()) {
            sb.append(
                when (ch) {
                    '۰' -> '0'
                    '۱' -> '1'
                    '۲' -> '2'
                    '۳' -> '3'
                    '۴' -> '4'
                    '۵' -> '5'
                    '۶' -> '6'
                    '۷' -> '7'
                    '۸' -> '8'
                    '۹' -> '9'
                    'ي' -> 'ی'
                    'ك' -> 'ک'
                    'ة' -> 'ه'
                    '\u200C' -> ' '
                    else -> ch
                }
            )
        }
        return sb.toString().replace(Regex("\\s+"), " ").trim()
    }
}
