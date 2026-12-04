package com.example.myapplication.voice

import com.example.myapplication.appfunctions.CurrentWeatherResult
import com.example.myapplication.appfunctions.DailyForecast
import com.example.myapplication.appfunctions.WeatherForecastResult
import org.junit.Assert.assertTrue
import org.junit.Test

class ResponseComposerTest {

    private val composer = ResponseComposer()

    @Test
    fun currentWeather_isConversational() {
        val reply = composer.currentWeather(
            CurrentWeatherResult(
                stateName = "Kerala",
                temperatureCelsius = 29.5,
                condition = "Partly Cloudy",
                humidityPercent = 78,
                windSpeedKmh = 11.2,
                observedAt = "2026-12-02T09:00"
            )
        )

        assertTrue(reply.contains("30 degrees Celsius"))
        assertTrue(reply.contains("partly cloudy skies"))
        assertTrue(reply.contains("Kerala"))
        assertTrue(reply.contains("78 percent"))
        assertTrue(reply.contains("11 kilometres per hour"))
    }

    @Test
    fun clearSky_isSpokenNaturally() {
        val reply = composer.currentWeather(
            CurrentWeatherResult(
                stateName = "Delhi",
                temperatureCelsius = 24.0,
                condition = "Clear sky",
                humidityPercent = 40,
                windSpeedKmh = 8.0,
                observedAt = "2026-12-02T09:00"
            )
        )

        assertTrue(reply.contains("clear skies"))
        assertTrue(reply.contains("Delhi"))
    }

    @Test
    fun singleDayForecast_usesTomorrow() {
        val reply = composer.forecast(
            WeatherForecastResult(
                stateName = "Kerala",
                days = listOf(
                    day("2026-12-02", 31.0, 25.0, "Rainy"),
                    day("2026-12-03", 32.0, 26.0, "Clear sky")
                )
            ),
            startOffset = 1
        )

        assertTrue(reply.contains("Tomorrow in Kerala"))
        assertTrue(reply.contains("high of 32"))
        assertTrue(reply.contains("low of 26"))
        assertTrue(reply.contains("clear skies"))
    }

    @Test
    fun multiDayForecast_usesDayLabels() {
        val reply = composer.forecast(
            WeatherForecastResult(
                stateName = "Delhi",
                days = listOf(
                    day("2026-12-02", 31.0, 22.0, "Rainy"),
                    day("2026-12-03", 32.0, 23.0, "Clear sky"),
                    day("2026-12-04", 33.0, 24.0, "Thunderstorm")
                )
            ),
            startOffset = 0
        )

        assertTrue(reply.contains("Here's the forecast for Delhi"))
        assertTrue(reply.contains("Today"))
        assertTrue(reply.contains("Tomorrow"))
        assertTrue(reply.contains("The day after tomorrow"))
        assertTrue(reply.contains("thunderstorms"))
    }

    @Test
    fun forecast_ignoresDaysBeforeOffset() {
        val reply = composer.forecast(
            WeatherForecastResult(
                stateName = "Kerala",
                days = listOf(
                    day("2026-12-02", 31.0, 25.0, "Rainy"),
                    day("2026-12-03", 32.0, 26.0, "Clear sky")
                )
            ),
            startOffset = 2
        )

        assertTrue(reply.contains("I don't have a forecast"))
    }

    @Test
    fun listStates_mentionsCountAndExamples() {
        val reply = composer.listStates(listOf("Kerala", "Delhi", "Maharashtra", "Goa"))

        assertTrue(reply.contains("4 states and union territories"))
        assertTrue(reply.contains("Kerala, Delhi, Maharashtra"))
    }

    @Test
    fun clarificationReplies_areActionable() {
        assertTrue(composer.stateNotFound("Atlantis").contains("Kerala"))
        assertTrue(VoiceMessages.MISSING_STATE.contains("Which state"))
        assertTrue(VoiceMessages.UNKNOWN.contains("Try saying"))
        assertTrue(VoiceMessages.NOTHING_TO_REPEAT.contains("haven't answered"))
        assertTrue(VoiceMessages.RESET.contains("starting fresh"))
        assertTrue(composer.dataUnavailable("Goa").contains("Goa"))
        assertTrue(VoiceMessages.SERVICE_UNAVAILABLE.contains("connection"))
    }

    private fun day(
        date: String,
        max: Double,
        min: Double,
        condition: String
    ): DailyForecast {
        return DailyForecast(
            date = date,
            condition = condition,
            maxTemperatureCelsius = max,
            minTemperatureCelsius = min
        )
    }
}
