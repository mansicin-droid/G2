package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w800dp-h411dp-land")
class MainActivityLaunchTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun mainActivityLaunchesAndNavigatesToMenuAndSettingsWithoutCrashing() {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("tutorial_overlay").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("tutorial_overlay").assertIsDisplayed()

        // Step through the 3 tutorial pages to reach the Main Menu
        composeRule.onNodeWithTag("tutorial_next_button").performClick()
        composeRule.onNodeWithTag("tutorial_next_button").performClick()
        composeRule.onNodeWithTag("tutorial_next_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("explorer_studio_card").assertExists()
        composeRule.onNodeWithTag("mode_card_adventure").assertExists()
        composeRule.onNodeWithTag("mode_card_flight").performScrollTo().assertExists().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("level_select_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("level_play_1").assertExists()
        composeRule.onNodeWithTag("level_play_2").assertExists()
        composeRule.onNodeWithTag("level_play_3").assertExists()
        composeRule.onNodeWithTag("level_select_close_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("settings_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("settings_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("toggle_auto_update").assertExists()
        composeRule.onNodeWithTag("settings_done_button").performScrollTo().performClick()
    }
}
