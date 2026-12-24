package com.example.data

import com.example.model.FoodCatalogItem
import com.example.model.UserProfile
import com.example.model.WorkoutPlan
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AiCoachService {
    suspend fun generateWorkoutPlan(profile: UserProfile, focusNote: String): WorkoutPlan =
        withContext(Dispatchers.Default) {
            OfflineCoachEngine.buildPersonalizedWorkoutPlan(profile, focusNote)
        }

    suspend fun estimateFoodNutrition(foodDescription: String): FoodCatalogItem =
        withContext(Dispatchers.Default) {
            OfflineCoachEngine.estimateNutritionOffline(foodDescription)
        }
}
