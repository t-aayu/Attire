package com.attire.wardrobe.core.preferences

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.attire.wardrobe.core.model.StyleProfile
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class AppearancePreferencesRepositoryTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun createRepository(scope: TestScope): AppearancePreferencesRepository {
        val file = tempFolder.newFile("test_appearance.preferences_pb")
        val dataStore = PreferenceDataStoreFactory.create(
            scope = scope.backgroundScope,
            produceFile = { file }
        )
        return AppearancePreferencesRepository(dataStore)
    }

    @Test
    fun `defaults are system theme, dynamic color enabled, and classic formal`() = runTest {
        val repo = createRepository(this)
        val initial = repo.preferencesFlow.first()

        assertEquals(ThemeMode.SYSTEM, initial.themeMode)
        assertTrue(initial.useDynamicColor)
        assertEquals(StyleProfile.CLASSIC_FORMAL, initial.defaultStyleProfile)
    }

    @Test
    fun `theme mode, dynamic color, and style profile persist across updates`() = runTest {
        val repo = createRepository(this)

        repo.setThemeMode(ThemeMode.AMOLED)
        repo.setUseDynamicColor(false)
        repo.setDefaultStyleProfile(StyleProfile.CONSERVATIVE_FORMAL)

        val updated = repo.preferencesFlow.first()
        assertEquals(ThemeMode.AMOLED, updated.themeMode)
        assertFalse(updated.useDynamicColor)
        assertEquals(StyleProfile.CONSERVATIVE_FORMAL, updated.defaultStyleProfile)
    }
}
