package com.example.myapplication.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StateKnowledgeTest {

    @Test
    fun profiles_coverEverySupportedState() {
        val supported = indianStates.map { it.name }
        val profiled = StateKnowledge.all().map { it.stateName }

        assertEquals(31, supported.size)
        assertEquals(supported.toSet(), profiled.toSet())
    }

    @Test
    fun profiles_haveCompleteFriendlyDetails() {
        StateKnowledge.all().forEach { profile ->
            assertTrue(profile.stateName, profile.capital.isNotBlank())
            assertTrue(profile.stateName, profile.region.isNotBlank())
            assertTrue(profile.stateName, profile.knownFor.isNotBlank())
            assertTrue(profile.stateName, profile.cuisine.isNotBlank())
            assertTrue(profile.stateName, profile.languages.isNotBlank())
            assertTrue(profile.stateName, profile.festivals.isNotBlank())
            assertTrue(profile.stateName, profile.bestTime.isNotBlank())
            assertTrue(profile.stateName, profile.places.isNotEmpty())
            assertTrue(profile.stateName, profile.funFact.isNotBlank())
            assertTrue(profile.stateName, profile.bestMonths.isNotEmpty())
        }
    }

    @Test
    fun monthsIn_parsesSimpleRange() {
        assertEquals(setOf(11, 12, 1, 2), StateKnowledge.monthsIn("November to February"))
        assertEquals(setOf(6, 7, 8, 9), StateKnowledge.monthsIn("June to September"))
    }

    @Test
    fun monthsIn_parsesTwoRanges() {
        assertEquals(
            setOf(3, 4, 5, 6, 9, 10, 11),
            StateKnowledge.monthsIn("March to June and September to November")
        )
    }

    @Test
    fun monthName_isFriendly() {
        assertEquals("January", StateKnowledge.monthName(1))
        assertEquals("December", StateKnowledge.monthName(12))
    }

    @Test
    fun recommendations_preferInSeasonDestinations() {
        val december = StateKnowledge.recommendations(DestinationCategory.BEACH, 12)

        assertTrue(december.isNotEmpty())
        assertTrue(december.all { 12 in it.bestMonths })
        assertTrue(december.any { it.stateName == "Goa" })
        assertTrue(december.size <= 3)
    }

    @Test
    fun recommendations_fallBackWhenNothingIsInSeason() {
        val july = StateKnowledge.recommendations(DestinationCategory.BEACH, 7)

        assertTrue(july.isNotEmpty())
        assertTrue(july.size <= 3)
    }

    @Test
    fun recommendations_coverEveryCategory() {
        DestinationCategory.entries.forEach { category ->
            val picks = StateKnowledge.recommendations(category, month = null)

            assertTrue(category.name, picks.isNotEmpty())
            assertTrue(category.name, picks.size <= 3)
            assertTrue(category.name, StateKnowledge.statesFor(category).isNotEmpty())
        }
    }

    @Test
    fun recommendations_withoutCategoryReturnHighlights() {
        val picks = StateKnowledge.recommendations(category = null, month = 12)

        assertTrue(picks.isNotEmpty())
        assertTrue(picks.any { it.stateName == "Kerala" })
    }
}
