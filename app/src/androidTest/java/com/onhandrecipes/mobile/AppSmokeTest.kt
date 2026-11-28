package com.onhandrecipes.mobile

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Launches the real [MainActivity] on the device and drives the bottom
 * navigation. These assertions target UI that renders regardless of the
 * network, so the test is deterministic.
 */
@RunWith(AndroidJUnit4::class)
class AppSmokeTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun app_launches_with_three_tabs() {
        composeRule.onNodeWithText("Discover").assertIsDisplayed()
        composeRule.onNodeWithText("Find").assertIsDisplayed()
        composeRule.onNodeWithText("Saved").assertIsDisplayed()
    }

    @Test
    fun discover_shows_the_hero() {
        composeRule.onNodeWithText("Good food starts", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("YOUR KITCHEN. ENDLESS POSSIBILITIES.").assertIsDisplayed()
    }

    @Test
    fun tapping_find_opens_the_ingredient_finder() {
        composeRule.onNodeWithText("Find").performClick()

        composeRule.onNodeWithText("What's in your kitchen?", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Find my recipe").assertIsDisplayed()
        composeRule.onNodeWithText("YOUR INGREDIENTS").assertIsDisplayed()
    }

    @Test
    fun tapping_saved_opens_the_saved_tab() {
        composeRule.onNodeWithText("Saved").performClick()

        composeRule.onNodeWithText("Your cookbook", substring = true).assertIsDisplayed()
    }

    @Test
    fun tabs_can_be_switched_back_and_forth() {
        composeRule.onNodeWithText("Saved").performClick()
        composeRule.onNodeWithText("Your cookbook", substring = true).assertIsDisplayed()

        composeRule.onNodeWithText("Discover").performClick()
        composeRule.onNodeWithText("Good food starts", substring = true).assertIsDisplayed()
    }
}
