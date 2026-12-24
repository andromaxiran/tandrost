package com.example

import android.content.Context
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.core.app.ApplicationProvider
import com.example.data.OfflineCoachEngine
import com.example.model.EquipmentType
import com.example.model.FitnessGoal
import com.example.model.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @get:Rule
  val composeTestRule = createAndroidComposeRule<MainActivity>()

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertTrue("Expected non-blank app_name", appName.isNotBlank())
  }

  @Test
  fun `main activity launches without crash`() {
    composeTestRule.waitForIdle()
    assertTrue(composeTestRule.activity.window != null)
  }

  @Test
  fun `offline coach generates tailored workout plan`() {
    val profile = UserProfile(
      goal = FitnessGoal.LOSE_WEIGHT.name,
      equipment = EquipmentType.BODYWEIGHT.name,
      workoutDaysPerWeek = 4L,
      weightKg = 80.0
    )
    val plan = OfflineCoachEngine.buildPersonalizedWorkoutPlan(profile, "روی شکم و بالاتنه")
    assertEquals(4, plan.days.size)
    assertTrue(plan.days.all { it.exercises.isNotEmpty() })
  }

  @Test
  fun `offline coach estimates multi-item persian food`() {
    val result = OfflineCoachEngine.estimateNutritionOffline("۲ عدد تخم مرغ و ۱ کف دست سنگک")
    assertTrue(result.calories > 200.0)
    assertTrue(result.proteinG > 12.0)
  }
}
