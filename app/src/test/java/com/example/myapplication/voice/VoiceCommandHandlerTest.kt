package com.example.myapplication.voice

import com.example.myapplication.appfunctions.CurrentWeatherResult
import com.example.myapplication.appfunctions.DailyForecast
import com.example.myapplication.appfunctions.WeatherAppFunctions
import com.example.myapplication.appfunctions.WeatherComparisonResult
import com.example.myapplication.appfunctions.WeatherForecastResult
import com.example.myapplication.appfunctions.WeatherQueryException
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlin.math.abs
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceCommandHandlerTest {

    private val weatherFunctions = mockk<WeatherAppFunctions>()
    private val handler = VoiceCommandHandler(weatherFunctions)

    @Test
    fun currentWeather_answersAndReturnsStateForNavigation() = runTest {
        coEvery { weatherFunctions.getCurrentWeather("Kerala") } returns currentResult("Kerala")

        val outcome = handler.handle("weather in Kerala") as VoiceOutcome.Answer

        assertTrue(outcome.spokenText.contains("Kerala"))
        assertEquals("Kerala", outcome.stateName)
    }

    @Test
    fun currentWeather_typoUsesFuzzyResolution() = runTest {
        coEvery { weatherFunctions.getCurrentWeather("Kerala") } returns currentResult("Kerala")

        val outcome = handler.handle("weather in Kerela") as VoiceOutcome.Answer

        assertEquals("Kerala", outcome.stateName)
    }

    @Test
    fun forecast_answersAndReturnsStateForNavigation() = runTest {
        coEvery { weatherFunctions.getForecast("Delhi", 3) } returns forecastResult(
            state = "Delhi",
            days = 3
        )

        val outcome = handler.handle("forecast for Delhi for 3 days") as VoiceOutcome.Answer

        assertEquals("Delhi", outcome.stateName)
        assertTrue(outcome.spokenText.contains("forecast for Delhi"))
        coVerify(exactly = 1) { weatherFunctions.getForecast("Delhi", 3) }
    }

    @Test
    fun followUpTomorrow_usesPreviousState() = runTest {
        coEvery { weatherFunctions.getCurrentWeather("Kerala") } returns currentResult("Kerala")
        coEvery { weatherFunctions.getForecast("Kerala", 2) } returns forecastResult(
            state = "Kerala",
            days = 2
        )

        handler.handle("weather in Kerala")
        val outcome = handler.handle("what about tomorrow?") as VoiceOutcome.Answer

        assertEquals("Kerala", outcome.stateName)
        assertTrue(outcome.spokenText.contains("Tomorrow in Kerala"))
        coVerify(exactly = 1) { weatherFunctions.getForecast("Kerala", 2) }
    }

    @Test
    fun followUpState_keepsPreviousForecastRequest() = runTest {
        coEvery { weatherFunctions.getForecast("Kerala", 3) } returns forecastResult(
            state = "Kerala",
            days = 3
        )
        coEvery { weatherFunctions.getForecast("Maharashtra", 3) } returns forecastResult(
            state = "Maharashtra",
            days = 3
        )

        handler.handle("forecast for Kerala for 3 days")
        val outcome = handler.handle("and in Mumbai?") as VoiceOutcome.Answer

        assertEquals("Maharashtra", outcome.stateName)
        coVerify(exactly = 1) { weatherFunctions.getForecast("Maharashtra", 3) }
    }

    @Test
    fun followUpState_afterCurrentWeatherUsesCurrentWeather() = runTest {
        coEvery { weatherFunctions.getCurrentWeather("Kerala") } returns currentResult("Kerala")
        coEvery { weatherFunctions.getCurrentWeather("Maharashtra") } returns
            currentResult("Maharashtra")

        handler.handle("weather in Kerala")
        val outcome = handler.handle("and in Mumbai?") as VoiceOutcome.Answer

        assertEquals("Maharashtra", outcome.stateName)
        coVerify(exactly = 1) { weatherFunctions.getCurrentWeather("Maharashtra") }
    }

    @Test
    fun repeat_speaksPreviousAnswerWithoutNavigating() = runTest {
        coEvery { weatherFunctions.getCurrentWeather("Kerala") } returns currentResult("Kerala")

        val first = handler.handle("weather in Kerala") as VoiceOutcome.Answer
        val repeated = handler.handle("repeat that") as VoiceOutcome.Answer

        assertEquals(first.spokenText, repeated.spokenText)
        assertNull(repeated.stateName)
    }

    @Test
    fun repeat_withoutHistory_asksForAQuestion() = runTest {
        val outcome = handler.handle("repeat that") as VoiceOutcome.Clarification

        assertTrue(outcome.spokenText.contains("haven't answered"))
    }

    @Test
    fun reset_clearsPreviousState() = runTest {
        coEvery { weatherFunctions.getCurrentWeather("Kerala") } returns currentResult("Kerala")

        handler.handle("weather in Kerala")
        val reset = handler.handle("start over") as VoiceOutcome.Clarification
        val followUp = handler.handle("what about tomorrow?") as VoiceOutcome.Clarification

        assertTrue(reset.spokenText.contains("starting fresh"))
        assertTrue(followUp.spokenText.contains("Which state"))
    }

    @Test
    fun missingState_asksWhichState() = runTest {
        val outcome = handler.handle("what's the weather?") as VoiceOutcome.Clarification

        assertTrue(outcome.spokenText.contains("Which state"))
    }

    @Test
    fun unknownState_reportsWhatWasHeard() = runTest {
        val outcome = handler.handle("weather in Atlantis") as VoiceOutcome.Clarification

        assertTrue(outcome.spokenText.contains("atlantis"))
    }

    @Test
    fun serviceFailure_reportsConnectionProblem() = runTest {
        coEvery { weatherFunctions.getCurrentWeather("Kerala") } throws
            WeatherQueryException.ServiceFailure("offline")

        val outcome = handler.handle("weather in Kerala") as VoiceOutcome.Clarification

        assertTrue(outcome.spokenText.contains("connection"))
    }

    @Test
    fun dataUnavailable_namesTheState() = runTest {
        coEvery { weatherFunctions.getCurrentWeather("Goa") } throws
            WeatherQueryException.DataUnavailable("missing")

        val outcome = handler.handle("weather in Goa") as VoiceOutcome.Clarification

        assertTrue(outcome.spokenText.contains("Goa"))
    }

    @Test
    fun listStates_readsSupportedCount() = runTest {
        coEvery { weatherFunctions.listSupportedStates() } returns
            listOf("Kerala", "Delhi", "Maharashtra", "Goa")

        val outcome = handler.handle("which states do you support?") as VoiceOutcome.Answer

        assertTrue(outcome.spokenText.contains("4 states and union territories"))
        assertNull(outcome.stateName)
    }

    @Test
    fun compareWeather_comparesAndNavigatesWarmerState() = runTest {
        coEvery { weatherFunctions.compareWeather("Kerala", "Goa") } returns
            comparison(firstTemp = 29.0, secondTemp = 32.0)

        val outcome = handler.handle("which is hotter, Kerala or Goa?") as VoiceOutcome.Answer

        assertEquals("Goa", outcome.stateName)
        assertTrue(outcome.spokenText.contains("Goa is the warmer pick"))
        assertTrue(outcome.spokenText.contains("32 degrees"))
        coVerify(exactly = 1) { weatherFunctions.compareWeather("Kerala", "Goa") }
    }

    @Test
    fun compareWeather_coolerMetricNavigatesCoolerState() = runTest {
        coEvery { weatherFunctions.compareWeather("Kerala", "Goa") } returns
            comparison(firstTemp = 29.0, secondTemp = 32.0)

        val outcome = handler.handle("which is cooler, Kerala or Goa?") as VoiceOutcome.Answer

        assertEquals("Kerala", outcome.stateName)
        assertTrue(outcome.spokenText.contains("Kerala is the cooler pick"))
    }

    @Test
    fun compareWeather_missingSecondStateAsksForIt() = runTest {
        val outcome = handler.handle("compare Kerala and Atlantis") as VoiceOutcome.Clarification

        assertTrue(outcome.spokenText.contains("compare two places"))
    }

    @Test
    fun compareWeather_sameStateAsksForTwoDifferentStates() = runTest {
        val outcome = handler.handle("compare Mumbai and Maharashtra") as
            VoiceOutcome.Clarification

        assertTrue(outcome.spokenText.contains("same place"))
    }

    @Test
    fun advice_rainUsesCurrentWeatherAndNavigates() = runTest {
        coEvery { weatherFunctions.getCurrentWeather("Kerala") } returns
            currentResult("Kerala").copy(condition = "Rainy")

        val outcome = handler.handle("should I carry an umbrella in Kerala?") as
            VoiceOutcome.Answer

        assertEquals("Kerala", outcome.stateName)
        assertTrue(outcome.spokenText.contains("definitely pop an umbrella"))
    }

    @Test
    fun advice_travelUsesSeasonAndMonth() = runTest {
        val decemberHandler = handlerWithMonth(12)
        coEvery { weatherFunctions.getCurrentWeather("Kerala") } returns
            currentResult("Kerala")

        val outcome = decemberHandler.handle("is it a good time to visit Kerala?") as
            VoiceOutcome.Answer

        assertTrue(outcome.spokenText.contains("December is a lovely time"))
        assertEquals("Kerala", outcome.stateName)
    }

    @Test
    fun recommendations_returnFirstPickForNavigation() = runTest {
        val decemberHandler = handlerWithMonth(12)

        val outcome = decemberHandler.handle("suggest a beach destination") as VoiceOutcome.Answer

        assertEquals("Goa", outcome.stateName)
        assertTrue(outcome.spokenText.contains("beach"))
        assertTrue(outcome.spokenText.contains("Goa"))
        assertTrue(outcome.spokenText.contains("December"))
    }

    @Test
    fun moreAboutState_cyclesThroughTopics() = runTest {
        val overview = handler.handle("tell me about Kerala") as VoiceOutcome.Answer
        val capital = handler.handle("tell me more") as VoiceOutcome.Answer
        val famous = handler.handle("what else?") as VoiceOutcome.Answer

        assertTrue(overview.spokenText.contains("Kerala"))
        assertTrue(capital.spokenText.contains("capital of Kerala"))
        assertTrue(famous.spokenText.contains("famous for"))
        assertEquals("Kerala", famous.stateName)
    }

    @Test
    fun followUpTopic_usesPreviousState() = runTest {
        handler.handle("tell me about Kerala")

        val outcome = handler.handle("what about its food?") as VoiceOutcome.Answer

        assertEquals("Kerala", outcome.stateName)
        assertTrue(outcome.spokenText.contains("appam"))
    }

    private fun handlerWithMonth(month: Int): VoiceCommandHandler {
        return VoiceCommandHandler(weatherFunctions, monthProvider = { month })
    }

    private fun comparison(firstTemp: Double, secondTemp: Double): WeatherComparisonResult {
        val first = currentResult("Kerala").copy(
            temperatureCelsius = firstTemp,
            humidityPercent = 78
        )
        val second = currentResult("Goa").copy(
            temperatureCelsius = secondTemp,
            humidityPercent = 60
        )
        val warmer = if (firstTemp >= secondTemp) first else second

        return WeatherComparisonResult(
            first = first,
            second = second,
            warmerState = warmer.stateName,
            temperatureDifferenceCelsius = abs(firstTemp - secondTemp)
        )
    }

    private fun currentResult(state: String): CurrentWeatherResult {
        return CurrentWeatherResult(
            stateName = state,
            temperatureCelsius = 29.0,
            condition = "Clear sky",
            humidityPercent = 70,
            windSpeedKmh = 10.0,
            observedAt = "2026-12-02T09:00"
        )
    }

    private fun forecastResult(state: String, days: Int): WeatherForecastResult {
        return WeatherForecastResult(
            stateName = state,
            days = List(days) { index ->
                DailyForecast(
                    date = "2026-12-0${index + 2}",
                    condition = "Rainy",
                    maxTemperatureCelsius = 30.0 + index,
                    minTemperatureCelsius = 22.0 + index
                )
            }
        )
    }
}
