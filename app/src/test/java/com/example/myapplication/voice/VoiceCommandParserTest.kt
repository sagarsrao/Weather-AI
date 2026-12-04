package com.example.myapplication.voice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceCommandParserTest {

    private val parser = VoiceCommandParser()

    @Test
    fun currentWeather_canonicalState() {
        val intent = parser.parse("What's the weather in Kerala?") as VoiceIntent.CurrentWeather

        assertEquals("Kerala", intent.location)
    }

    @Test
    fun currentWeather_cityAliasMapsToState() {
        val intent = parser.parse("temperature in Bengaluru") as VoiceIntent.CurrentWeather

        assertEquals("Karnataka", intent.location)
    }

    @Test
    fun currentWeather_withoutLocationUsesContext() {
        val intent = parser.parse("how is the humidity?") as VoiceIntent.CurrentWeather

        assertEquals(null, intent.location)
    }

    @Test
    fun currentWeather_typoKeepsRawLocationForFuzzyResolution() {
        val intent = parser.parse("weather in Kerela") as VoiceIntent.CurrentWeather

        assertEquals("kerela", intent.location)
    }

    @Test
    fun currentWeather_unknownPlaceKeepsRawLocation() {
        val intent = parser.parse("weather in Atlantis") as VoiceIntent.CurrentWeather

        assertEquals("atlantis", intent.location)
    }

    @Test
    fun currentWeather_legacyStateNameResolves() {
        val intent = parser.parse("weather in Orissa") as VoiceIntent.CurrentWeather

        assertEquals("Odisha", intent.location)
    }

    @Test
    fun currentWeather_unionTerritory() {
        val intent = parser.parse("weather in Jammu and Kashmir") as VoiceIntent.CurrentWeather

        assertEquals("Jammu & Kashmir", intent.location)
    }

    @Test
    fun forecast_defaultsToThreeDays() {
        val intent = parser.parse("forecast for Delhi") as VoiceIntent.Forecast

        assertEquals("Delhi", intent.location)
        assertEquals(3, intent.days)
        assertEquals(0, intent.startOffset)
    }

    @Test
    fun forecast_parsesWordDayCount() {
        val intent = parser.parse("forecast for Delhi for five days") as VoiceIntent.Forecast

        assertEquals(5, intent.days)
    }

    @Test
    fun forecast_parsesDigitDayCount() {
        val intent = parser.parse("Delhi forecast next 5 days") as VoiceIntent.Forecast

        assertEquals(5, intent.days)
    }

    @Test
    fun forecast_parsesHyphenatedDayCount() {
        val intent = parser.parse("5-day forecast in Delhi") as VoiceIntent.Forecast

        assertEquals(5, intent.days)
    }

    @Test
    fun forecast_tomorrowSetsOffset() {
        val intent = parser.parse("what about tomorrow?") as VoiceIntent.Forecast

        assertEquals(null, intent.location)
        assertEquals(1, intent.days)
        assertEquals(1, intent.startOffset)
    }

    @Test
    fun forecast_dayAfterTomorrowSetsOffset() {
        val intent = parser.parse("day after tomorrow in Mumbai") as VoiceIntent.Forecast

        assertEquals("Maharashtra", intent.location)
        assertEquals(1, intent.days)
        assertEquals(2, intent.startOffset)
    }

    @Test
    fun forecast_nextWeekUsesSevenDays() {
        val intent = parser.parse("next week") as VoiceIntent.Forecast

        assertEquals(7, intent.days)
    }

    @Test
    fun forecast_withExplicitDaysAndTomorrow() {
        val intent = parser.parse("forecast for Delhi tomorrow for 3 days") as VoiceIntent.Forecast

        assertEquals("Delhi", intent.location)
        assertEquals(3, intent.days)
        assertEquals(1, intent.startOffset)
    }

    @Test
    fun locationOnly_isResolvedAgainstContext() {
        val intent = parser.parse("and in Mumbai?") as VoiceIntent.ResolveLocation

        assertEquals("Maharashtra", intent.location)
    }

    @Test
    fun bareLocation_isResolvedAgainstContext() {
        val intent = parser.parse("Kochi") as VoiceIntent.ResolveLocation

        assertEquals("Kerala", intent.location)
    }

    @Test
    fun repeatCommand() {
        assertEquals(VoiceIntent.Repeat, parser.parse("repeat that"))
        assertEquals(VoiceIntent.Repeat, parser.parse("say it again"))
    }

    @Test
    fun resetCommand() {
        assertEquals(VoiceIntent.Reset, parser.parse("start over"))
        assertEquals(VoiceIntent.Reset, parser.parse("new question"))
    }

    @Test
    fun listStatesCommand() {
        assertEquals(VoiceIntent.ListStates, parser.parse("which states do you support?"))
        assertEquals(VoiceIntent.ListStates, parser.parse("list supported states"))
    }

    @Test
    fun blankTranscript_isUnknown() {
        assertEquals(VoiceIntent.Unknown, parser.parse(""))
        assertEquals(VoiceIntent.Unknown, parser.parse("   "))
    }

    @Test
    fun weatherInNewDelhi_mapsToDelhi() {
        val intent = parser.parse("weather in New Delhi") as VoiceIntent.CurrentWeather

        assertEquals("Delhi", intent.location)
    }

    @Test
    fun rainQuestion_isCurrentWeather() {
        val intent = parser.parse("will it rain in Mumbai?") as VoiceIntent.CurrentWeather

        assertEquals("Maharashtra", intent.location)
    }

    @Test
    fun dayCountOnly_isForecast() {
        val intent = parser.parse("Delhi for 2 days") as VoiceIntent.Forecast

        assertEquals("Delhi", intent.location)
        assertEquals(2, intent.days)
    }

    @Test
    fun forecast_clampsDayCountToSeven() {
        val intent = parser.parse("delhi for 20 days") as VoiceIntent.Forecast

        assertEquals(7, intent.days)
    }

    @Test
    fun currentWeather_withoutAnyLocationKeyword() {
        val intent = parser.parse("weather Kerala") as VoiceIntent.CurrentWeather

        assertEquals("Kerala", intent.location)
    }

    @Test
    fun stopWordsDoNotBecomeLocations() {
        val intent = parser.parse("what is the weather like?")

        assertTrue(intent is VoiceIntent.CurrentWeather)
        assertEquals(null, (intent as VoiceIntent.CurrentWeather).location)
    }
}
