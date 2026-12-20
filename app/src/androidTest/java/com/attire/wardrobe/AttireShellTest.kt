package com.attire.wardrobe

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AttireShellTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun clearDatabase() {
        val app = ApplicationProvider.getApplicationContext<AttireApplication>()
        app.container.database.clearAllTables()
    }

    @Test
    fun primaryTabsAndSettingsNavigateProperly() {
        composeRule.onNodeWithText("Your wardrobe is ready to begin").assertIsDisplayed()

        composeRule.onNodeWithText("Wardrobe").performClick()
        composeRule.onNodeWithText("Your wardrobe is empty").assertIsDisplayed()

        composeRule.onNodeWithText("Planner").performClick()
        composeRule.onNodeWithText("Outfit planner").assertIsDisplayed()

        composeRule.onNodeWithText("History").performClick()
        composeRule.onNodeWithText("Wear history").assertIsDisplayed()

        composeRule.onNodeWithContentDescription("Settings").performClick()
        composeRule.onNodeWithText("Appearance").assertIsDisplayed()
        composeRule.onNodeWithText("AMOLED Black").assertIsDisplayed()
    }

    @Test
    fun addGarmentWithoutPhotoAndOpenDetails() {
        composeRule.onNodeWithText("Wardrobe").performClick()
        composeRule.onNodeWithContentDescription("Add garment").performClick()

        composeRule.onNodeWithText("Add garment").assertIsDisplayed()
        composeRule.onNodeWithText("Navy").performScrollTo().performClick()
        composeRule.onNodeWithTag("editor_save_button").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("1 active garments").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Navy Shirt").assertIsDisplayed()
        composeRule.onNodeWithText("Navy Shirt").performClick()
        composeRule.onNodeWithText("Primary: Navy").assertIsDisplayed()
    }
}
