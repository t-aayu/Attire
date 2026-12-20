package com.attire.wardrobe.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class ScoringAndProfileTest {

    @Test
    fun `default scoring weights match specification`() {
        val weights = ScoringWeights()
        assertEquals(0.30, weights.colour, 1e-6)
        assertEquals(0.15, weights.patternAndStyle, 1e-6)
        assertEquals(0.20, weights.weather, 1e-6)
        assertEquals(0.20, weights.rotation, 1e-6)
        assertEquals(0.10, weights.preference, 1e-6)
        assertEquals(0.05, weights.novelty, 1e-6)
    }

    @Test
    fun `renormalizeWithoutWeather excludes weather and preserves proportions`() {
        val renormalized = ScoringWeights().renormalizeWithoutWeather()
        assertEquals(0.0, renormalized.weather, 1e-6)
        assertEquals(0.30 / 0.80, renormalized.colour, 1e-6)
        assertEquals(0.15 / 0.80, renormalized.patternAndStyle, 1e-6)
        assertEquals(0.20 / 0.80, renormalized.rotation, 1e-6)
        assertEquals(0.10 / 0.80, renormalized.preference, 1e-6)
        assertEquals(0.05 / 0.80, renormalized.novelty, 1e-6)

        val sum = renormalized.colour +
            renormalized.patternAndStyle +
            renormalized.weather +
            renormalized.rotation +
            renormalized.preference +
            renormalized.novelty
        assertEquals(1.0, sum, 1e-6)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `scoringWeights rejects weights not summing to 1`() {
        ScoringWeights(colour = 0.50, patternAndStyle = 0.50, weather = 0.20)
    }

    @Test
    fun `styleProfile defaults to CLASSIC_FORMAL and resolves stable codes`() {
        assertEquals(StyleProfile.CLASSIC_FORMAL, StyleProfile.DEFAULT)
        assertEquals(StyleProfile.CONSERVATIVE_FORMAL, StyleProfile.fromCode("CONSERVATIVE_FORMAL"))
        assertEquals(StyleProfile.RELAXED, StyleProfile.fromCode("RELAXED"))
        assertEquals(StyleProfile.CLASSIC_FORMAL, StyleProfile.fromCode("UNKNOWN_CODE"))
    }
}
