package com.example.myapplication.voice

import com.example.myapplication.appfunctions.CurrentWeatherResult
import com.example.myapplication.appfunctions.WeatherComparisonResult
import com.example.myapplication.model.DestinationCategory
import com.example.myapplication.model.StateKnowledge
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ResponseComposerAssistantTest {

    private val composer = ResponseComposer()
    private val kerala = StateKnowledge.profileFor("Kerala")!!
    private val rajasthan = StateKnowledge.profileFor("Rajasthan")!!

    @Test
    fun comparison_warmerAndCoolerNameTheRightState() {
        val result = comparison(firstTemp = 29.0, secondTemp = 34.0)

        val warmer = composer.comparison(result, ComparisonMetric.WARMER)
        val cooler = composer.comparison(result, ComparisonMetric.COOLER)

        assertTrue(warmer.contains("Goa is the warmer pick"))
        assertTrue(cooler.contains("Kerala is the cooler pick"))
        assertTrue(warmer.contains("5 degrees"))
    }

    @Test
    fun comparison_handlesHumidityAndTies() {
        val result = comparison(firstTemp = 29.0, secondTemp = 34.0)

        val wetter = composer.comparison(result, ComparisonMetric.WETTER)
        val drier = composer.comparison(result, ComparisonMetric.DRIER)
        val tie = composer.comparison(result.copy(
            second = result.second.copy(temperatureCelsius = 29.0),
            temperatureDifferenceCelsius = 0.0
        ), ComparisonMetric.GENERAL)

        assertTrue(wetter.contains("Kerala feels more humid at 78 percent"))
        assertTrue(drier.contains("Goa is drier at 55 percent"))
        assertTrue(tie.contains("exactly tied"))
    }

    @Test
    fun advice_rainSuggestsUmbrellaWhenWet() {
        val wet = composer.advice(
            result = current(condition = "Rainy", temperature = 27.0),
            profile = kerala,
            topic = AdviceTopic.RAIN,
            month = 7
        )
        val dry = composer.advice(
            result = current(condition = "Clear sky", temperature = 31.0),
            profile = kerala,
            topic = AdviceTopic.RAIN,
            month = 7
        )

        assertTrue(wet.contains("definitely pop an umbrella"))
        assertTrue(dry.contains("probably don't need an umbrella"))
    }

    @Test
    fun advice_heatAndColdScaleWithTemperature() {
        val hot = composer.advice(
            current(condition = "Clear sky", temperature = 39.0),
            rajasthan,
            AdviceTopic.HEAT,
            month = 5
        )
        val warm = composer.advice(
            current(condition = "Clear sky", temperature = 33.0),
            rajasthan,
            AdviceTopic.HEAT,
            month = 5
        )
        val mild = composer.advice(
            current(condition = "Clear sky", temperature = 26.0),
            rajasthan,
            AdviceTopic.HEAT,
            month = 5
        )
        val freezing = composer.advice(
            current(condition = "Snowy", temperature = 2.0),
            rajasthan,
            AdviceTopic.COLD,
            month = 1
        )
        val cool = composer.advice(
            current(condition = "Foggy", temperature = 12.0),
            rajasthan,
            AdviceTopic.COLD,
            month = 1
        )

        assertTrue(hot.contains("properly hot"))
        assertTrue(warm.contains("quite warm"))
        assertTrue(mild.contains("comfortable"))
        assertTrue(freezing.contains("really chilly"))
        assertTrue(cool.contains("on the cool side"))
    }

    @Test
    fun advice_packingCombinesWeatherAndPlace() {
        val reply = composer.advice(
            result = current(condition = "Rainy", temperature = 33.0),
            profile = kerala,
            topic = AdviceTopic.PACKING,
            month = 7
        )

        assertTrue(reply.contains("umbrella or raincoat"))
        assertTrue(reply.contains("light cottons"))
        assertTrue(reply.contains("Munnar"))
    }

    @Test
    fun advice_outdoorAndTravelMatchConditions() {
        val rainy = composer.advice(
            current(condition = "Thunderstorm", temperature = 28.0),
            kerala,
            AdviceTopic.OUTDOOR,
            month = 7
        )
        val lovely = composer.advice(
            current(condition = "Clear sky", temperature = 24.0),
            kerala,
            AdviceTopic.OUTDOOR,
            month = 7
        )
        val inSeason = composer.advice(
            current(condition = "Clear sky", temperature = 28.0),
            kerala,
            AdviceTopic.TRAVEL,
            month = 12
        )
        val offSeason = composer.advice(
            current(condition = "Rainy", temperature = 28.0),
            kerala,
            AdviceTopic.TRAVEL,
            month = 7
        )

        assertTrue(rainy.contains("indoors"))
        assertTrue(lovely.contains("lovely day to get outside"))
        assertTrue(inSeason.contains("December is a lovely time"))
        assertTrue(offSeason.contains("ideal window"))
        assertTrue(offSeason.contains("a little outside"))
    }

    @Test
    fun recommendations_namePicksAndFirstHighlight() {
        val picks = StateKnowledge.recommendations(DestinationCategory.BEACH, 12)

        val reply = composer.recommendations(picks, DestinationCategory.BEACH, 12)

        assertTrue(reply.contains("beach"))
        assertTrue(reply.contains("Goa"))
        assertTrue(reply.contains("December"))
        assertTrue(reply.contains("known for"))
    }

    @Test
    fun recommendations_handleEmptyAndSinglePick() {
        val empty = composer.recommendations(emptyList(), null, 12)
        val single = composer.recommendations(listOf(kerala), null, 12)

        assertTrue(empty.contains("couldn't find a match"))
        assertTrue(single.contains("Kerala"))
        assertFalse(single.contains(" or "))
    }

    @Test
    fun clarificationReplies_areHelpful() {
        assertTrue(composer.missingComparison().contains("compare the weather"))
        assertTrue(composer.sameStateComparison().contains("same place"))
        assertTrue(composer.help().contains("compare"))
        assertTrue(composer.help().contains("pack"))
    }

    private fun current(condition: String, temperature: Double): CurrentWeatherResult {
        return CurrentWeatherResult(
            stateName = "Kerala",
            temperatureCelsius = temperature,
            condition = condition,
            humidityPercent = 78,
            windSpeedKmh = 10.0,
            observedAt = "2026-12-02T09:00"
        )
    }

    private fun comparison(firstTemp: Double, secondTemp: Double): WeatherComparisonResult {
        val first = CurrentWeatherResult(
            stateName = "Kerala",
            temperatureCelsius = firstTemp,
            condition = "Partly Cloudy",
            humidityPercent = 78,
            windSpeedKmh = 10.0,
            observedAt = "2026-12-02T09:00"
        )
        val second = CurrentWeatherResult(
            stateName = "Goa",
            temperatureCelsius = secondTemp,
            condition = "Clear sky",
            humidityPercent = 55,
            windSpeedKmh = 12.0,
            observedAt = "2026-12-02T09:00"
        )
        val warmer = if (firstTemp >= secondTemp) first else second

        return WeatherComparisonResult(
            first = first,
            second = second,
            warmerState = warmer.stateName,
            temperatureDifferenceCelsius = kotlin.math.abs(firstTemp - secondTemp)
        )
    }
}
