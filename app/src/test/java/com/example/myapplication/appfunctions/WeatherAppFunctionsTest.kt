package com.example.myapplication.appfunctions

import com.example.myapplication.data.WeatherApiException
import com.example.myapplication.data.WeatherCache
import com.example.myapplication.data.WeatherRepository
import com.example.myapplication.model.CurrentWeather
import com.example.myapplication.model.DailyWeather
import com.example.myapplication.model.HourlyWeather
import com.example.myapplication.model.WeatherResponse
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import java.io.IOException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class WeatherAppFunctionsTest {

    private val repository = mockk<WeatherRepository>()
    private var now = 1_000L
    private val cache = WeatherCache(
        ttlMillis = 60_000L,
        clock = { now }
    )
    private val functions = WeatherAppFunctions(
        repository = repository,
        cache = cache,
        ioDispatcher = UnconfinedTestDispatcher()
    )

    @Test
    fun listSupportedStates_returnsEveryState() = runTest {
        val states = functions.listSupportedStates()

        assertEquals(31, states.size)
        assertTrue(states.contains("Kerala"))
        assertTrue(states.contains("Ladakh"))
    }

    @Test
    fun getCurrentWeather_mapsApiResponse() = runTest {
        coEvery { repository.getWeather(any(), any()) } returns weatherResponse()

        val result = functions.getCurrentWeather("kerala")

        assertEquals("Kerala", result.stateName)
        assertEquals(29.5, result.temperatureCelsius, 0.0)
        assertEquals("Clear sky", result.condition)
        assertEquals(78, result.humidityPercent)
        assertEquals(11.2, result.windSpeedKmh, 0.0)
        assertEquals("2026-12-02T09:00", result.observedAt)
    }

    @Test
    fun getCurrentWeather_resolvesCityToState() = runTest {
        coEvery { repository.getWeather(any(), any()) } returns weatherResponse()

        val result = functions.getCurrentWeather("Kochi")

        assertEquals("Kerala", result.stateName)
    }

    @Test
    fun getCurrentWeather_cachesRepeatedRequests() = runTest {
        coEvery { repository.getWeather(any(), any()) } returns weatherResponse()

        functions.getCurrentWeather("Kerala")
        functions.getCurrentWeather("Kerala")

        coVerify(exactly = 1) { repository.getWeather(any(), any()) }
    }

    @Test
    fun getCurrentWeather_refreshesAfterCacheExpiry() = runTest {
        coEvery { repository.getWeather(any(), any()) } returns weatherResponse()

        functions.getCurrentWeather("Kerala")
        now += WeatherCache.DEFAULT_TTL_MILLIS + 1
        functions.getCurrentWeather("Kerala")

        coVerify(exactly = 2) { repository.getWeather(any(), any()) }
    }

    @Test(expected = WeatherQueryException.InvalidRequest::class)
    fun getCurrentWeather_blankState_throwsInvalidRequest() = runTest {
        functions.getCurrentWeather("   ")
    }

    @Test(expected = WeatherQueryException.StateNotFound::class)
    fun getCurrentWeather_unknownState_throwsStateNotFound() = runTest {
        functions.getCurrentWeather("Atlantis")
    }

    @Test(expected = WeatherQueryException.DataUnavailable::class)
    fun getCurrentWeather_missingCurrentBlock_throwsDataUnavailable() = runTest {
        coEvery { repository.getWeather(any(), any()) } returns weatherResponse(current = null)

        functions.getCurrentWeather("Kerala")
    }

    @Test
    fun getForecast_defaultsToSevenDays() = runTest {
        coEvery { repository.getWeather(any(), any()) } returns weatherResponse(days = 10)

        val result = functions.getForecast("Delhi")

        assertEquals("Delhi", result.stateName)
        assertEquals(WeatherAppFunctions.DEFAULT_FORECAST_DAYS, result.days.size)
        assertEquals("2026-12-02", result.days.first().date)
        assertEquals("Rainy", result.days.first().condition)
        assertEquals(31.0, result.days.first().maxTemperatureCelsius, 0.0)
        assertEquals(22.0, result.days.first().minTemperatureCelsius, 0.0)
    }

    @Test
    fun getForecast_clampsRequestedDays() = runTest {
        coEvery { repository.getWeather(any(), any()) } returns weatherResponse(days = 10)

        assertEquals(1, functions.getForecast("Delhi", days = 0).days.size)
        assertEquals(2, functions.getForecast("Delhi", days = 2).days.size)
        assertEquals(7, functions.getForecast("Delhi", days = 99).days.size)
    }

    @Test
    fun getForecast_usesShortestArrayLength() = runTest {
        coEvery { repository.getWeather(any(), any()) } returns weatherResponse(
            days = 3,
            maxTemps = listOf(30.0, 31.0)
        )

        val result = functions.getForecast("Delhi")

        assertEquals(2, result.days.size)
    }

    @Test
    fun getStateGuide_mapsProfileAndResolvesCity() = runTest {
        val guide = functions.getStateGuide("Mumbai")

        assertEquals("Maharashtra", guide.stateName)
        assertEquals("Mumbai", guide.capital)
        assertEquals("western", guide.region)
        assertTrue(guide.places.contains("Mumbai"))
        assertTrue(guide.cuisine.contains("vada pav"))
        assertTrue(guide.funFact.isNotBlank())
    }

    @Test(expected = WeatherQueryException.InvalidRequest::class)
    fun getStateGuide_blankState_throwsInvalidRequest() = runTest {
        functions.getStateGuide(" ")
    }

    @Test(expected = WeatherQueryException.StateNotFound::class)
    fun getStateGuide_unknownState_throwsStateNotFound() = runTest {
        functions.getStateGuide("Atlantis")
    }

    @Test
    fun compareWeather_returnsBothReadingsAndWarmerState() = runTest {
        coEvery { repository.getWeather(any(), any()) } returnsMany listOf(
            weatherResponse(current = currentWeather(temperature = 29.5, humidity = 78)),
            weatherResponse(current = currentWeather(temperature = 34.0, humidity = 55))
        )

        val result = functions.compareWeather("Kerala", "Delhi")

        assertEquals("Kerala", result.first.stateName)
        assertEquals("Delhi", result.second.stateName)
        assertEquals("Delhi", result.warmerState)
        assertEquals(4.5, result.temperatureDifferenceCelsius, 0.001)
    }

    @Test
    fun compareWeather_resolvesAliasesAndTiesToFirstState() = runTest {
        coEvery { repository.getWeather(any(), any()) } returns weatherResponse()

        val result = functions.compareWeather("Kochi", "Mumbai")

        assertEquals("Kerala", result.first.stateName)
        assertEquals("Maharashtra", result.second.stateName)
        assertEquals("Kerala", result.warmerState)
        assertEquals(0.0, result.temperatureDifferenceCelsius, 0.001)
    }

    @Test(expected = WeatherQueryException.StateNotFound::class)
    fun compareWeather_unknownState_throwsStateNotFound() = runTest {
        functions.compareWeather("Kerala", "Atlantis")
    }

    @Test(expected = WeatherQueryException.DataUnavailable::class)
    fun getForecast_missingDailyBlock_throwsDataUnavailable() = runTest {
        coEvery { repository.getWeather(any(), any()) } returns weatherResponse(daily = null)

        functions.getForecast("Delhi")
    }

    @Test(expected = WeatherQueryException.ServiceFailure::class)
    fun getCurrentWeather_apiError_mapsToServiceFailure() = runTest {
        coEvery { repository.getWeather(any(), any()) } throws WeatherApiException(503, "Unavailable")

        functions.getCurrentWeather("Kerala")
    }

    @Test(expected = WeatherQueryException.ServiceFailure::class)
    fun getCurrentWeather_networkError_mapsToServiceFailure() = runTest {
        coEvery { repository.getWeather(any(), any()) } throws IOException("No network")

        functions.getCurrentWeather("Kerala")
    }

    private fun currentWeather(temperature: Double, humidity: Int): CurrentWeather {
        return CurrentWeather(
            time = "2026-12-02T09:00",
            temperature = temperature,
            humidity = humidity,
            windSpeed = 11.2,
            weatherCode = 0
        )
    }

    private fun weatherResponse(
        current: CurrentWeather? = CurrentWeather(
            time = "2026-12-02T09:00",
            temperature = 29.5,
            humidity = 78,
            windSpeed = 11.2,
            weatherCode = 0
        ),
        days: Int = 7,
        maxTemps: List<Double> = List(days) { 31.0 + it },
        daily: DailyWeather? = defaultDaily(days, maxTemps)
    ): WeatherResponse {
        return WeatherResponse(
            latitude = 15.5,
            longitude = 75.0,
            current = current,
            hourly = HourlyWeather(emptyList(), emptyList(), emptyList()),
            daily = daily
        )
    }

    private fun defaultDaily(
        days: Int,
        maxTemps: List<Double>
    ): DailyWeather {
        return DailyWeather(
            time = List(days) { "2026-12-${(it + 2).toString().padStart(2, '0')}" },
            weatherCodes = List(days) { 61 },
            maxTemps = maxTemps,
            minTemps = List(days) { 22.0 + it }
        )
    }
}
