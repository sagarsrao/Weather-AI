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
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * On-device coverage for the deterministic voice pipeline. The same cases run as JVM unit tests;
 * these also count toward the instrumented coverage gate.
 */
@Suppress("TooManyFunctions", "MagicNumber")
class VoiceCoreDeviceTest {

    private val parser = VoiceCommandParser()
    private val composer = ResponseComposer()

    @Test
    fun parser_resolvesCurrentWeatherPhrasings() {
        val cases = mapOf(
            "What's the weather in Kerala?" to "Kerala",
            "temperature in Bengaluru" to "Karnataka",
            "humidity in Kochi" to "Kerala",
            "will it rain in Mumbai" to "Maharashtra",
            "weather in Orissa" to "Odisha",
            "weather in New Delhi" to "Delhi",
            "weather in Jammu and Kashmir" to "Jammu & Kashmir",
            "weather calendar for Goa" to "Goa"
        )

        cases.forEach { (transcript, expected) ->
            val intent = parser.parse(transcript)
            assertTrue(transcript, intent is VoiceIntent.CurrentWeather)
            assertEquals(transcript, expected, (intent as VoiceIntent.CurrentWeather).location)
        }
    }

    @Test
    fun parser_keepsUnknownLocationsForFuzzyResolution() {
        val typo = parser.parse("weather in Kerela") as VoiceIntent.CurrentWeather
        val unknown = parser.parse("weather in Atlantis") as VoiceIntent.CurrentWeather
        val missing = parser.parse("what is the weather like?") as VoiceIntent.CurrentWeather

        assertEquals("kerela", typo.location)
        assertEquals("atlantis", unknown.location)
        assertNull(missing.location)
    }

    @Test
    fun parser_resolvesForecastPhrasings() {
        val cases = listOf(
            Triple("forecast for Delhi", 3, 0),
            Triple("forecast for Delhi for five days", 5, 0),
            Triple("Delhi forecast next 5 days", 5, 0),
            Triple("5-day forecast in Delhi", 5, 0),
            Triple("what about tomorrow?", 1, 1),
            Triple("day after tomorrow in Mumbai", 1, 2),
            Triple("next week", 7, 0),
            Triple("forecast for Delhi tomorrow for 3 days", 3, 1),
            Triple("delhi for 20 days", 7, 0)
        )

        cases.forEach { (transcript, days, offset) ->
            val intent = parser.parse(transcript)
            assertTrue(transcript, intent is VoiceIntent.Forecast)
            intent as VoiceIntent.Forecast
            assertEquals(transcript, days, intent.days)
            assertEquals(transcript, offset, intent.startOffset)
        }
    }

    @Test
    fun parser_resolvesLocationFollowUpsAndCommands() {
        assertEquals("Maharashtra", (parser.parse("and in Mumbai?") as VoiceIntent.ResolveLocation).location)
        assertEquals("Kerala", (parser.parse("Kochi") as VoiceIntent.ResolveLocation).location)
        assertEquals(VoiceIntent.Repeat, parser.parse("repeat that"))
        assertEquals(VoiceIntent.Repeat, parser.parse("say it again"))
        assertEquals(VoiceIntent.Reset, parser.parse("start over"))
        assertEquals(VoiceIntent.Reset, parser.parse("forget that"))
        assertEquals(VoiceIntent.ListStates, parser.parse("which states do you support?"))
        assertEquals(VoiceIntent.ListStates, parser.parse("list supported states"))
        assertEquals(VoiceIntent.Unknown, parser.parse(""))
        assertEquals(VoiceIntent.Unknown, parser.parse("   "))
        assertEquals(VoiceIntent.Greeting, parser.parse("hello there"))
    }

    @Test
    fun composer_phrasesEveryConditionNaturally() {
        val conditions = mapOf(
            "Clear sky" to "clear skies",
            "Partly Cloudy" to "partly cloudy skies",
            "Foggy" to "fog",
            "Drizzle" to "light drizzle",
            "Rainy" to "rain",
            "Snowy" to "snow",
            "Rain Showers" to "rain showers",
            "Thunderstorm" to "thunderstorms",
            "Unknown" to "unknown"
        )

        conditions.forEach { (condition, phrase) ->
            val reply = composer.currentWeather(currentResult(condition))
            assertTrue(reply, reply.contains(phrase))
            assertTrue(reply, reply.contains("Kerala"))
        }
    }

    @Test
    fun composer_labelsForecastDays() {
        val result = WeatherForecastResult(
            stateName = "Delhi",
            days = listOf(
                forecastDay("2026-12-02", "Rainy", 31.0, 22.0),
                forecastDay("2026-12-03", "Clear sky", 32.0, 23.0),
                forecastDay("2026-12-04", "Thunderstorm", 33.0, 24.0)
            )
        )

        val reply = composer.forecast(result, startOffset = 0)

        assertTrue(reply.contains("Today"))
        assertTrue(reply.contains("Tomorrow"))
        assertTrue(reply.contains("The day after tomorrow"))
        assertTrue(reply.contains("thunderstorms"))
        assertFalse(reply.contains("Day 4"))
    }

    @Test
    fun composer_handlesSingleDayAndMissingOffsetDays() {
        val result = WeatherForecastResult(
            stateName = "Kerala",
            days = listOf(
                forecastDay("2026-12-02", "Rainy", 31.0, 25.0),
                forecastDay("2026-12-03", "Clear sky", 32.0, 26.0)
            )
        )

        val single = composer.forecast(result, startOffset = 1)
        val beyond = composer.forecast(result, startOffset = 5)

        assertTrue(single.contains("Tomorrow in Kerala"))
        assertTrue(single.contains("high of 32"))
        assertTrue(beyond.contains("I don't have a forecast"))
    }

    @Test
    fun composer_handlesStateListsAndClarifications() {
        val list = composer.listStates(listOf("Kerala", "Delhi", "Maharashtra", "Goa"))
        val single = composer.listStates(listOf("Goa"))

        assertTrue(list.contains("4 states and union territories"))
        assertTrue(list.contains("Kerala, Delhi, Maharashtra"))
        assertTrue(single.contains("1 state or union territory"))
        assertTrue(composer.stateNotFound("Atlantis").contains("Atlantis"))
        assertTrue(composer.dataUnavailable("Goa").contains("Goa"))
    }

    @Test
    fun handler_answersCurrentWeatherAndForecastFollowUps() = runBlocking {
        val functions = mockk<WeatherAppFunctions>()
        coEvery { functions.getCurrentWeather("Kerala") } returns currentResult("Clear sky")
        coEvery { functions.getForecast("Kerala", 2) } returns forecastResult("Kerala", 2)
        val handler = VoiceCommandHandler(functions)

        val current = handler.handle("weather in Kerala") as VoiceOutcome.Answer
        val tomorrow = handler.handle("what about tomorrow?") as VoiceOutcome.Answer

        assertEquals("Kerala", current.stateName)
        assertTrue(current.spokenText.contains("Kerala"))
        assertEquals("Kerala", tomorrow.stateName)
        assertTrue(tomorrow.spokenText.contains("Tomorrow in Kerala"))
        coVerify(exactly = 1) { functions.getForecast("Kerala", 2) }
    }

    @Test
    fun handler_negatesOnResetAndRepeatAndMissingState() = runBlocking {
        val functions = mockk<WeatherAppFunctions>()
        coEvery { functions.getCurrentWeather("Kerala") } returns currentResult("Clear sky")
        coEvery { functions.listSupportedStates() } returns listOf("Kerala", "Goa")
        val handler = VoiceCommandHandler(functions)

        val first = handler.handle("weather in Kerala") as VoiceOutcome.Answer
        val repeated = handler.handle("repeat that") as VoiceOutcome.Answer
        val list = handler.handle("which states do you support?") as VoiceOutcome.Answer
        val reset = handler.handle("start over") as VoiceOutcome.Clarification
        val afterReset = handler.handle("what about tomorrow?") as VoiceOutcome.Clarification

        assertEquals(first.spokenText, repeated.spokenText)
        assertNull(repeated.stateName)
        assertTrue(list.spokenText.contains("2 states"))
        assertTrue(reset.spokenText.contains("starting fresh"))
        assertTrue(afterReset.spokenText.contains("Which state"))
    }

    @Test
    fun handler_reportsErrorsAndUnknownInput() = runBlocking {
        val functions = mockk<WeatherAppFunctions>()
        coEvery { functions.getCurrentWeather("Kerala") } throws
            WeatherQueryException.ServiceFailure("offline")
        coEvery { functions.getCurrentWeather("Goa") } throws
            WeatherQueryException.DataUnavailable("missing")
        coEvery { functions.getCurrentWeather("Delhi") } throws
            WeatherQueryException.InvalidRequest("blank")
        coEvery { functions.getCurrentWeather("Odisha") } throws
            WeatherQueryException.StateNotFound("unknown")
        val handler = VoiceCommandHandler(functions)

        val offline = handler.handle("weather in Kerala") as VoiceOutcome.Clarification
        val data = handler.handle("weather in Goa") as VoiceOutcome.Clarification
        val invalid = handler.handle("weather in Delhi") as VoiceOutcome.Clarification
        val notFound = handler.handle("weather in Odisha") as VoiceOutcome.Clarification
        val unknown = handler.handle("   ") as VoiceOutcome.Clarification
        val noHistory = handler.handle("repeat that") as VoiceOutcome.Clarification

        assertTrue(offline.spokenText.contains("connection"))
        assertTrue(data.spokenText.contains("Goa"))
        assertTrue(invalid.spokenText.contains("Which state"))
        assertTrue(notFound.spokenText.contains("Odisha"))
        assertTrue(unknown.spokenText.contains("didn't quite catch"))
        assertTrue(noHistory.spokenText.contains("haven't answered"))
    }

    @Test
    fun handler_switchesStateForFollowUpRequest() = runBlocking {
        val functions = mockk<WeatherAppFunctions>()
        coEvery { functions.getForecast("Kerala", 3) } returns forecastResult("Kerala", 3)
        coEvery { functions.getForecast("Maharashtra", 3) } returns forecastResult("Maharashtra", 3)
        coEvery { functions.getCurrentWeather("Kerala") } returns currentResult("Clear sky")
        coEvery { functions.getCurrentWeather("Maharashtra") } returns currentResult("Clear sky")
        val handler = VoiceCommandHandler(functions)

        handler.handle("forecast for Kerala for 3 days")
        val forecastSwitch = handler.handle("and in Mumbai?") as VoiceOutcome.Answer
        handler.handle("weather in Kerala")
        val currentSwitch = handler.handle("and in Mumbai?") as VoiceOutcome.Answer

        assertEquals("Maharashtra", forecastSwitch.stateName)
        assertEquals("Maharashtra", currentSwitch.stateName)
    }

    @Test
    fun parser_resolvesAssistantQuestions() {
        val compare = parser.parse("which is hotter, Kerala or Goa?") as
            VoiceIntent.CompareWeather
        val advice = parser.parse("should I pack for Rajasthan?") as VoiceIntent.WeatherAdvice
        val recommend = parser.parse("suggest a beach destination in December") as
            VoiceIntent.RecommendDestinations

        assertEquals("Kerala", compare.firstLocation)
        assertEquals("Goa", compare.secondLocation)
        assertEquals(ComparisonMetric.WARMER, compare.metric)
        assertEquals("Rajasthan", advice.location)
        assertEquals(AdviceTopic.PACKING, advice.topic)
        assertEquals("beach", recommend.category?.label)
        assertEquals(12, recommend.month)
        assertEquals(VoiceIntent.MoreAboutState, parser.parse("tell me more"))
        assertEquals(VoiceIntent.Help, parser.parse("what else can you do?"))
    }

    @Test
    fun handler_comparesAdvisesAndRecommends() = runBlocking {
        val functions = mockk<WeatherAppFunctions>()
        coEvery { functions.compareWeather("Kerala", "Goa") } returns comparisonResult()
        coEvery { functions.getCurrentWeather("Kerala") } returns currentResult("Rainy")
        val handler = VoiceCommandHandler(functions, monthProvider = { 12 })

        val compare = handler.handle("which is hotter, Kerala or Goa?") as VoiceOutcome.Answer
        val advice = handler.handle("should I carry an umbrella in Kerala?") as
            VoiceOutcome.Answer
        val recommend = handler.handle("suggest a beach destination") as VoiceOutcome.Answer

        assertEquals("Goa", compare.stateName)
        assertTrue(compare.spokenText.contains("warmer pick"))
        assertEquals("Kerala", advice.stateName)
        assertTrue(advice.spokenText.contains("umbrella"))
        assertEquals("Goa", recommend.stateName)
        assertTrue(recommend.spokenText.contains("beach"))
    }

    @Test
    fun handler_cyclesThroughStateTopics() = runBlocking {
        val functions = mockk<WeatherAppFunctions>()
        val handler = VoiceCommandHandler(functions)

        handler.handle("tell me about Kerala")
        val capital = handler.handle("tell me more") as VoiceOutcome.Answer
        val food = handler.handle("what about its food?") as VoiceOutcome.Answer

        assertTrue(capital.spokenText.contains("capital of Kerala"))
        assertTrue(food.spokenText.contains("appam"))
        assertEquals("Kerala", food.stateName)
    }

    private fun comparisonResult(): WeatherComparisonResult {
        val first = currentResult("Partly Cloudy").copy(
            stateName = "Kerala",
            temperatureCelsius = 29.0,
            humidityPercent = 78
        )
        val second = currentResult("Clear sky").copy(
            stateName = "Goa",
            temperatureCelsius = 33.0,
            humidityPercent = 60
        )

        return WeatherComparisonResult(
            first = first,
            second = second,
            warmerState = "Goa",
            temperatureDifferenceCelsius = 4.0
        )
    }

    private fun currentResult(condition: String): CurrentWeatherResult {
        return CurrentWeatherResult(
            stateName = "Kerala",
            temperatureCelsius = 29.5,
            condition = condition,
            humidityPercent = 78,
            windSpeedKmh = 11.2,
            observedAt = "2026-12-02T09:00"
        )
    }

    private fun forecastDay(
        date: String,
        condition: String,
        max: Double,
        min: Double
    ): DailyForecast {
        return DailyForecast(
            date = date,
            condition = condition,
            maxTemperatureCelsius = max,
            minTemperatureCelsius = min
        )
    }

    private fun forecastResult(state: String, days: Int): WeatherForecastResult {
        return WeatherForecastResult(
            stateName = state,
            days = List(days) { index ->
                forecastDay("2026-12-0${index + 2}", "Rainy", 30.0 + index, 22.0 + index)
            }
        )
    }
}
