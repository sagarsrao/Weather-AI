package com.example.myapplication.appfunctions

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StateResolverTest {

    @Test
    fun resolve_canonicalName_returnsState() {
        assertEquals("Kerala", StateResolver.resolve("Kerala")?.name)
    }

    @Test
    fun resolve_isCaseInsensitive() {
        assertEquals("Kerala", StateResolver.resolve("kerala")?.name)
        assertEquals("Kerala", StateResolver.resolve("KERALA")?.name)
    }

    @Test
    fun resolve_trimsWhitespace() {
        assertEquals("Delhi", StateResolver.resolve("  Delhi  ")?.name)
    }

    @Test
    fun resolve_jammuAlias_returnsCanonicalName() {
        assertEquals("Jammu & Kashmir", StateResolver.resolve("Jammu and Kashmir")?.name)
        assertEquals("Jammu & Kashmir", StateResolver.resolve("J&K")?.name)
    }

    @Test
    fun resolve_legacyStateNames_returnsCanonicalNames() {
        assertEquals("Odisha", StateResolver.resolve("Orissa")?.name)
        assertEquals("Uttarakhand", StateResolver.resolve("Uttaranchal")?.name)
    }

    @Test
    fun resolve_city_returnsContainingState() {
        assertEquals("Kerala", StateResolver.resolve("Kochi")?.name)
        assertEquals("Karnataka", StateResolver.resolve("Bengaluru")?.name)
        assertEquals("Maharashtra", StateResolver.resolve("Mumbai")?.name)
    }

    @Test
    fun resolve_commonTypos_usesEditDistance() {
        assertEquals("Kerala", StateResolver.resolve("Kerela")?.name)
        assertEquals("Rajasthan", StateResolver.resolve("Rajastan")?.name)
    }

    @Test
    fun resolve_touristTown_returnsContainingState() {
        assertEquals("Himachal Pradesh", StateResolver.resolve("Manali")?.name)
        assertEquals("Tamil Nadu", StateResolver.resolve("Ooty")?.name)
        assertEquals("West Bengal", StateResolver.resolve("Darjeeling")?.name)
    }

    @Test
    fun findAllIn_returnsStatesInSpokenOrder() {
        val states = StateResolver.findAllIn("compare the weather in Goa and Kerala")

        assertEquals(listOf("Goa", "Kerala"), states.map { it.name })
    }

    @Test
    fun findAllIn_usesLongestMatchAndSkipsDuplicates() {
        val states = StateResolver.findAllIn("New Delhi or Delhi")

        assertEquals(listOf("Delhi"), states.map { it.name })
    }

    @Test
    fun findAllIn_respectsWordBoundaries() {
        assertTrue(StateResolver.findAllIn("goahead with the plan").isEmpty())
        assertEquals(
            listOf("Goa"),
            StateResolver.findAllIn("tell me about goa please").map { it.name }
        )
    }

    @Test
    fun findAllIn_blank_returnsEmpty() {
        assertTrue(StateResolver.findAllIn("").isEmpty())
        assertTrue(StateResolver.findAllIn("   ").isEmpty())
    }

    @Test
    fun resolve_blank_returnsNull() {
        assertNull(StateResolver.resolve(""))
        assertNull(StateResolver.resolve("   "))
    }

    @Test
    fun resolve_unknownName_returnsNull() {
        assertNull(StateResolver.resolve("Atlantis"))
    }

    @Test
    fun allNames_containsEverySupportedState() {
        val names = StateResolver.allNames()

        assertEquals(31, names.size)
        assertNotNull(names.find { it == "Kerala" })
        assertNotNull(names.find { it == "Jammu & Kashmir" })
    }
}
