package com.example.myapplication.appfunctions

import com.example.myapplication.api.WeatherApiService
import com.example.myapplication.data.WeatherApiException
import com.example.myapplication.data.WeatherCache
import com.example.myapplication.data.WeatherRepository
import com.example.myapplication.model.CurrentWeather
import com.example.myapplication.model.DailyWeather
import com.example.myapplication.model.WeatherResponse
import com.example.myapplication.model.indianStates
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import retrofit2.Response

/**
 * On-device coverage for the shared weather query layer and its state/city resolver.
 */
@Suppress("TooManyFunctions", "MagicNumber", "LongMethod")
class WeatherCoreDeviceTest {

    private val repository = mockk<WeatherRepository>()

    @Test
    fun resolver_handlesCanonicalAliasCityAndTypoQueries() {
        assertEquals("Kerala", StateResolver.resolve("Kerala")?.name)
        assertEquals("Kerala", StateResolver.resolve("  kerala  ")?.name)
        assertEquals("Odisha", StateResolver.resolve("Orissa")?.name)
        assertEquals("Jammu & Kashmir", StateResolver.resolve("J&K")?.name)
        assertEquals("Maharashtra", StateResolver.resolve("Mumbai")?.name)
        assertEquals("Karnataka", StateResolver.resolve("Bengaluru")?.name)
        assertEquals("Kerala", StateResolver.resolve("Kerela")?.name)
        assertEquals("Rajasthan", StateResolver.resolve("Rajastan")?.name)
        assertEquals("Delhi", StateResolver.resolve("New Delhi")?.name)
    }

    @Test
    fun resolver_rejectsEmptyShortAndUnknownQueries() {
        assertNull(StateResolver.resolve(""))
        assertNull(StateResolver.resolve("   "))
        assertNull(StateResolver.resolve("Go"))
        assertNull(StateResolver.resolve("Atlantis"))
        assertNull(StateResolver.findIn(""))
    }

    @Test
    fun resolver_findsStatesAnywhereInSpeech() {
        assertEquals("Kerala", StateResolver.findIn("what is the weather in Kerala")?.name)
        assertEquals("Kerala", StateResolver.findIn("Kerala weather")?.name)
        assertEquals("Kerala", StateResolver.findIn("weather Kerala")?.name)
        assertEquals("Kerala", StateResolver.findIn("Kerala")?.name)
        assertEquals("Jammu & Kashmir", StateResolver.findIn("weather in Jammu and Kashmir")?.name)
        assertEquals("Delhi", StateResolver.findIn("and in New Delhi?")?.name)
        assertNull(StateResolver.findIn("weather in Atlantis"))
    }

    @Test
    fun resolver_listsEverySupportedState() {
        val names = StateResolver.allNames()

        assertEquals(indianStates.size, names.size)
        assertTrue(names.contains("Kerala"))
        assertTrue(names.contains("Ladakh"))
    }

    @Test
    fun cache_storesRoundedCoordinatesAndExpiresEntries() {
        var now = 1_000L
        val cache = WeatherCache(ttlMillis = 100L, clock = { now })
        val weather = weatherResponse()

        assertNull(cache.get(1.234, 5.678))
        cache.put(1.23451, 5.67891, weather)
        assertEquals(weather, cache.get(1.23452, 5.67892))

        now += 101L
        assertNull(cache.get(1.23451, 5.67891))
        assertNull(cache.get(1.23451, 5.67891))

        cache.put(1.0, 2.0, weather)
        cache.clear()
        assertNull(cache.get(1.0, 2.0))
    }

    @Test
    fun queryLayer_listsStatesAndReturnsCurrentWeather() = runBlocking {
        coEvery { repository.getWeather(any(), any()) } returns weatherResponse()
        val functions = WeatherAppFunctions(repository, WeatherCache(), Dispatchers.Unconfined)

        val states = functions.listSupportedStates()
        val current = functions.getCurrentWeather("Kerala")

        assertEquals(indianStates.size, states.size)
        assertEquals("Kerala", current.stateName)
        assertEquals(29.5, current.temperatureCelsius, 0.001)
        assertEquals("Partly Cloudy", current.condition)
        assertEquals(78, current.humidityPercent)
        assertEquals(11.2, current.windSpeedKmh, 0.001)
        assertEquals("2026-12-02T09:00", current.observedAt)
    }

    @Test
    fun queryLayer_handlesForecastLimitsAndDefaults() = runBlocking {
        coEvery { repository.getWeather(any(), any()) } returns weatherResponse()
        val functions = WeatherAppFunctions(repository, WeatherCache(), Dispatchers.Unconfined)

        assertEquals(3, functions.getForecast("Delhi", 3).days.size)
        assertEquals(1, functions.getForecast("Delhi", 0).days.size)
        assertEquals(7, functions.getForecast("Delhi", 20).days.size)
        assertEquals(7, functions.getForecast("Delhi").days.size)

        coEvery { repository.getWeather(any(), any()) } returns shortWeatherResponse()
        val short = functions.getForecast("Goa", 7)
        assertEquals(2, short.days.size)
        assertEquals("2026-12-02", short.days.first().date)
        assertEquals(32.0, short.days.first().maxTemperatureCelsius, 0.001)
        assertEquals(24.0, short.days.first().minTemperatureCelsius, 0.001)
    }

    @Test
    fun queryLayer_resolvesAliasesBeforeFetching() = runBlocking {
        coEvery { repository.getWeather(any(), any()) } returns weatherResponse()
        val functions = WeatherAppFunctions(repository, WeatherCache(), Dispatchers.Unconfined)

        assertEquals("Kerala", functions.getCurrentWeather("Kochi").stateName)
        assertEquals("Delhi", functions.getCurrentWeather("New Delhi").stateName)
        assertEquals("Kerala", functions.getCurrentWeather("Kerela").stateName)
    }

    @Test
    fun queryLayer_returnsStateGuideForCityAlias() = runBlocking {
        val guide = freshFunctions().getStateGuide("Mumbai")

        assertEquals("Maharashtra", guide.stateName)
        assertEquals("Mumbai", guide.capital)
        assertEquals("western", guide.region)
        assertTrue(guide.places.contains("Mumbai"))
        assertTrue(guide.funFact.isNotBlank())
    }

    @Test
    fun queryLayer_reportsUnknownStateGuide(): Unit = runBlocking {
        assertFailure<WeatherQueryException.StateNotFound> {
            freshFunctions().getStateGuide("Atlantis")
        }
    }

    @Test
    fun queryLayer_comparesWeatherAndValidatesBothStates(): Unit = runBlocking {
        coEvery { repository.getWeather(any(), any()) } returnsMany listOf(
            weatherResponse(current = currentWeather(temperature = 29.5, humidity = 78)),
            weatherResponse(current = currentWeather(temperature = 33.0, humidity = 60))
        )

        val result = freshFunctions().compareWeather("Kerala", "Delhi")

        assertEquals("Kerala", result.first.stateName)
        assertEquals("Delhi", result.second.stateName)
        assertEquals("Delhi", result.warmerState)
        assertEquals(3.5, result.temperatureDifferenceCelsius, 0.001)

        assertFailure<WeatherQueryException.StateNotFound> {
            freshFunctions().compareWeather("Kerala", "Atlantis")
        }
    }

    @Test
    fun queryLayer_reusesCachedWeather() = runBlocking {
        coEvery { repository.getWeather(any(), any()) } returns weatherResponse()
        val functions = WeatherAppFunctions(repository, WeatherCache(), Dispatchers.Unconfined)

        functions.getCurrentWeather("Kerala")
        functions.getForecast("Kerala", 3)

        coVerify(exactly = 1) { repository.getWeather(any(), any()) }
    }

    @Test
    fun queryLayer_reportsInvalidAndUnknownStates(): Unit = runBlocking {
        val functions = WeatherAppFunctions(repository, WeatherCache(), Dispatchers.Unconfined)

        assertFailure<WeatherQueryException.InvalidRequest> { functions.getCurrentWeather(" ") }
        assertFailure<WeatherQueryException.StateNotFound> {
            functions.getForecast("Atlantis", 3)
        }
    }

    @Test
    fun queryLayer_reportsMissingCurrentAndForecastData(): Unit = runBlocking {
        coEvery { repository.getWeather(any(), any()) } returns
            weatherResponse(current = null)
        assertFailure<WeatherQueryException.DataUnavailable> {
            freshFunctions().getCurrentWeather("Kerala")
        }

        coEvery { repository.getWeather(any(), any()) } returns
            weatherResponse(daily = null)
        assertFailure<WeatherQueryException.DataUnavailable> {
            freshFunctions().getForecast("Kerala", 3)
        }

        coEvery { repository.getWeather(any(), any()) } returns
            weatherResponse(daily = emptyDaily())
        assertFailure<WeatherQueryException.DataUnavailable> {
            freshFunctions().getForecast("Kerala", 3)
        }
    }

    @Test
    fun queryLayer_mapsTransportFailures(): Unit = runBlocking {
        val functions = WeatherAppFunctions(repository, WeatherCache(), Dispatchers.Unconfined)

        coEvery { repository.getWeather(any(), any()) } throws IOException("offline")
        assertFailure<WeatherQueryException.ServiceFailure> {
            functions.getCurrentWeather("Kerala")
        }

        coEvery { repository.getWeather(any(), any()) } throws
            WeatherApiException(503, "unavailable")
        assertFailure<WeatherQueryException.ServiceFailure> {
            functions.getCurrentWeather("Goa")
        }

        coEvery { repository.getWeather(any(), any()) } throws IllegalStateException("boom")
        assertFailure<WeatherQueryException.ServiceFailure> {
            functions.getCurrentWeather("Delhi")
        }
    }

    @Test
    fun repository_returnsBodyForSuccessfulResponse() = runBlocking {
        val api = mockk<WeatherApiService>()
        coEvery { api.getFullWeather(any(), any(), any(), any(), any(), any()) } returns
            Response.success(weatherResponse())
        val repository = WeatherRepository(api)

        val weather = repository.getWeather(1.0, 2.0)

        assertEquals(29.5, weather.current?.temperature ?: 0.0, 0.001)
    }

    @Test
    fun repository_throwsForHttpErrorsAndEmptyBodies() = runBlocking {
        val api = mockk<WeatherApiService>()
        val repository = WeatherRepository(api)

        coEvery { api.getFullWeather(any(), any(), any(), any(), any(), any()) } returns Response.error(
            500,
            "failure".toResponseBody("text/plain".toMediaType())
        )
        val failure = assertFailure<WeatherApiException> { repository.getWeather(1.0, 2.0) }
        assertEquals(500, failure.statusCode)

        coEvery { api.getFullWeather(any(), any(), any(), any(), any(), any()) } returns
            Response.success<WeatherResponse>(null)
        val empty = assertFailure<WeatherApiException> { repository.getWeather(1.0, 2.0) }
        assertFalse(empty.description.isBlank())
    }

    private suspend inline fun <reified T : Throwable> assertFailure(
        block: suspend () -> Unit
    ): T {
        try {
            block()
        } catch (throwable: Throwable) {
            if (throwable is T) {
                return throwable
            }
            throw AssertionError(
                "Expected ${T::class.java.simpleName} but was ${throwable::class.java.simpleName}",
                throwable
            )
        }
        fail("Expected ${T::class.java.simpleName}")
        error("unreachable")
    }

    private fun freshFunctions(): WeatherAppFunctions {
        return WeatherAppFunctions(repository, WeatherCache(), Dispatchers.Unconfined)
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
            weatherCode = 2
        ),
        daily: DailyWeather? = fullDaily()
    ): WeatherResponse {
        return WeatherResponse(
            latitude = 10.85,
            longitude = 76.27,
            current = current,
            hourly = null,
            daily = daily
        )
    }

    private fun shortWeatherResponse(): WeatherResponse {
        return weatherResponse(
            daily = DailyWeather(
                time = listOf("2026-12-02", "2026-12-03"),
                weatherCodes = listOf(0, 2),
                maxTemps = listOf(32.0, 33.0),
                minTemps = listOf(24.0, 25.0)
            )
        )
    }

    private fun fullDaily(): DailyWeather {
        return DailyWeather(
            time = (2..8).map { day -> "2026-12-0$day" },
            weatherCodes = List(7) { 2 },
            maxTemps = List(7) { 30.0 + it },
            minTemps = List(7) { 22.0 + it }
        )
    }

    private fun emptyDaily(): DailyWeather {
        return DailyWeather(
            time = emptyList(),
            weatherCodes = emptyList(),
            maxTemps = emptyList(),
            minTemps = emptyList()
        )
    }
}
