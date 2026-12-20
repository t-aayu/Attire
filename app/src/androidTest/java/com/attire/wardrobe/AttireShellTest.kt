package com.attire.wardrobe

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.attire.wardrobe.core.model.ColorSource
import com.attire.wardrobe.core.model.ColorSpec
import com.attire.wardrobe.core.model.Garment
import com.attire.wardrobe.core.model.GarmentCategory
import com.attire.wardrobe.core.model.GarmentColor
import com.attire.wardrobe.core.model.GarmentPattern
import kotlinx.coroutines.runBlocking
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
        composeRule.onNodeWithText("Your wardrobe is empty").assertIsDisplayed()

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

    @Test
    fun phase2GenerateLockRegenerateAndSaveTodayOutfit(): Unit = runBlocking {
        val app = ApplicationProvider.getApplicationContext<AttireApplication>()
        val repo = app.container.wardrobeRepository
        val now = System.currentTimeMillis()
        val seed = listOf(
            Garment("s1", GarmentCategory.SHIRT, displayName = "White Shirt", primaryColor = ColorSpec(GarmentColor.WHITE, source = ColorSource.MANUAL, isConfirmed = true), pattern = GarmentPattern.SOLID, createdAtEpochMs = now, updatedAtEpochMs = now),
            Garment("s2", GarmentCategory.SHIRT, displayName = "Light Blue Shirt", primaryColor = ColorSpec(GarmentColor.LIGHT_BLUE, source = ColorSource.MANUAL, isConfirmed = true), pattern = GarmentPattern.SOLID, createdAtEpochMs = now, updatedAtEpochMs = now),
            Garment("t1", GarmentCategory.TROUSERS, displayName = "Grey Trousers", primaryColor = ColorSpec(GarmentColor.LIGHT_GREY, source = ColorSource.MANUAL, isConfirmed = true), pattern = GarmentPattern.SOLID, createdAtEpochMs = now, updatedAtEpochMs = now),
            Garment("b1", GarmentCategory.BLAZER, displayName = "Navy Blazer", primaryColor = ColorSpec(GarmentColor.NAVY, source = ColorSource.MANUAL, isConfirmed = true), pattern = GarmentPattern.SOLID, createdAtEpochMs = now, updatedAtEpochMs = now),
            Garment("tie1", GarmentCategory.TIE, displayName = "Maroon Tie", primaryColor = ColorSpec(GarmentColor.MAROON, source = ColorSource.MANUAL, isConfirmed = true), pattern = GarmentPattern.SOLID, createdAtEpochMs = now, updatedAtEpochMs = now),
            Garment("sh1", GarmentCategory.SHOES, displayName = "Black Shoes", primaryColor = ColorSpec(GarmentColor.BLACK, source = ColorSource.MANUAL, isConfirmed = true), pattern = GarmentPattern.SOLID, createdAtEpochMs = now, updatedAtEpochMs = now)
        )
        seed.forEach { repo.saveGarment(it, emptyList()) }

        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("Generate Outfit").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Generate Outfit").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("Navy Blazer").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Navy Blazer").assertIsDisplayed()

        // Lock Navy Blazer and Regenerate
        composeRule.onNodeWithContentDescription("Lock Navy Blazer").performClick()
        composeRule.onNodeWithText("Regenerate").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Navy Blazer").assertIsDisplayed()

        // Save selection
        composeRule.onNodeWithText("Use This Outfit").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("Selected").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithText("Selected").onFirst().assertIsDisplayed()
    }

    @Test
    fun navigateToWeatherSettingsAndAddSuggestedLocation() {
        composeRule.onNodeWithContentDescription("Settings").performClick()
        composeRule.onNodeWithText("Weather Settings (WeatherAPI.com)").performScrollTo().performClick()

        composeRule.onNodeWithText("Weather Settings").assertIsDisplayed()
        composeRule.onNodeWithText("Use suggested: Mussoorie, Uttarakhand, India").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("Mussoorie, Uttarakhand, India").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Mussoorie, Uttarakhand, India").assertIsDisplayed()
    }
}
