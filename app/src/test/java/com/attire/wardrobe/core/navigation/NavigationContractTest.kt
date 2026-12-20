package com.attire.wardrobe.core.navigation

import org.junit.Assert.assertEquals
import org.junit.Test

class NavigationContractTest {

    @Test
    fun `primary destinations match the four required tabs in order`() {
        assertEquals(
            listOf("today", "wardrobe", "planner", "history"),
            PrimaryDestination.entries.map { it.route }
        )
        assertEquals(
            listOf("Today", "Wardrobe", "Planner", "History"),
            PrimaryDestination.entries.map { it.label }
        )
    }

    @Test
    fun `settings route is distinct secondary destination`() {
        assertEquals("settings", AttireRoutes.SETTINGS)
    }
}
