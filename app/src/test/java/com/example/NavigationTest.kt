package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.ui.navigation.LifeSpaceRoutes
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NavigationTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun bottom_navigation_two_step_forms_and_calendar_views_work() {
        listOf(
            LifeSpaceRoutes.HOME,
            LifeSpaceRoutes.TASKS,
            LifeSpaceRoutes.NOTES,
            LifeSpaceRoutes.CALENDAR,
            LifeSpaceRoutes.PROFILE
        ).forEach { route ->
            composeRule.onNodeWithTag("nav_tab_$route").assertIsDisplayed()
        }

        // Tasks: open 2-step form, enter title in step 1, advance to step 2 and save
        composeRule.onNodeWithTag("nav_tab_${LifeSpaceRoutes.TASKS}").performClick()
        composeRule.onNodeWithTag("add_task_fab").performClick()
        composeRule.onNodeWithTag("task_title_input").performTextInput("Two Step Task")
        composeRule.onNodeWithTag("task_step1_next_button").performClick()
        composeRule.onNodeWithTag("save_task_button").assertIsDisplayed().performClick()

        // Notes: open 2-step form, enter title in step 1, advance to step 2 and save
        composeRule.onNodeWithTag("nav_tab_${LifeSpaceRoutes.NOTES}").performClick()
        composeRule.onNodeWithTag("add_note_fab").performClick()
        composeRule.onNodeWithTag("note_title_input").performTextInput("Two Step Note")
        composeRule.onNodeWithTag("note_step1_next_button").performClick()
        composeRule.onNodeWithTag("save_note_button").assertIsDisplayed().performClick()

        // Calendar: switch between dedicated Daily, Weekly, and Monthly views
        composeRule.onNodeWithTag("nav_tab_${LifeSpaceRoutes.CALENDAR}").performClick()
        composeRule.onNodeWithTag("daily_calendar_view").assertIsDisplayed()
        composeRule.onNodeWithTag("calendar_tab_weekly").performClick()
        composeRule.onNodeWithTag("weekly_calendar_view").assertIsDisplayed()
        composeRule.onNodeWithTag("calendar_tab_monthly").performClick()
        composeRule.onNodeWithTag("monthly_calendar_view").assertIsDisplayed()

        // Profile: verify professional profile header & edit button
        composeRule.onNodeWithTag("nav_tab_${LifeSpaceRoutes.PROFILE}").performClick()
        composeRule.onNodeWithTag("edit_profile_button").assertIsDisplayed()

        // Return Home
        composeRule.onNodeWithTag("nav_tab_${LifeSpaceRoutes.HOME}").performClick()
        composeRule.onNodeWithTag("nav_tab_${LifeSpaceRoutes.HOME}").assertIsDisplayed()
    }
}
