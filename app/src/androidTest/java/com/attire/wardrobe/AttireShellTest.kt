package com.attire.wardrobe

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AttireShellTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun primaryTabsAndSettingsNavigateProperly() {
        composeRule.onNodeWithText("No daily outfit recommendation yet").assertIsDisplayed()

        composeRule.onNodeWithText("Wardrobe").performClick()
        composeRule.onNodeWithText("Your wardrobe is empty (0 items)").assertIsDisplayed()

        composeRule.onNodeWithText("Planner").performClick()
        composeRule.onNodeWithText("Outfit planner").assertIsDisplayed()

        composeRule.onNodeWithText("History").performClick()
        composeRule.onNodeWithText("Wear history").assertIsDisplayed()

        composeRule.onNodeWithContentDescription("Settings").performClick()
        composeRule.onNodeWithText("Appearance").assertIsDisplayed()
        composeRule.onNodeWithText("AMOLED Black").assertIsDisplayed()
    }
}
