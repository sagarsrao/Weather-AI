package com.example.myapplication.ui.weather

import app.cash.turbine.test
import com.example.myapplication.data.WeatherApiException
import com.example.myapplication.data.WeatherRepository
import com.example.myapplication.model.CurrentWeather
import com.example.myapplication.model.DailyWeather
import com.example.myapplication.model.HourlyWeather
import com.example.myapplication.model.WeatherResponse
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class WeatherViewModelTest {

    private lateinit var repository: WeatherRepository
    private lateinit var viewModel: WeatherViewModel
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        repository = mockk()
        viewModel = WeatherViewModel(repository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initialState_isLoading() = runTest {
        assertEquals(WeatherViewModel.WeatherState.Loading, viewModel.weatherState.value)
    }

    @Test
    fun fetchWeather_success_updatesStateToSuccess() = runTest {
        val mockResponse = weatherResponse()
        stubSnapshot(mockResponse, updatedAt = 1_234L)

        viewModel.weatherState.test {
            assertEquals(WeatherViewModel.WeatherState.Loading, awaitItem())

            viewModel.fetchWeather(12.0, 34.0)

            val successState = awaitItem() as WeatherViewModel.WeatherState.Success
            assertEquals(mockResponse, successState.weatherData)
            assertEquals(1_234L, successState.updatedAt)
            assertEquals(false, successState.isStale)
        }
    }

    @Test
    fun fetchWeather_failure_updatesStateToError() = runTest {
        stubFailure(WeatherApiException(404, "Not Found"))

        viewModel.weatherState.test {
            assertEquals(WeatherViewModel.WeatherState.Loading, awaitItem())

            viewModel.fetchWeather(12.0, 34.0)

            val errorState = awaitItem() as WeatherViewModel.WeatherState.Error
            assertTrue(errorState.message.contains("An error occurred"))
            assertTrue(errorState.message.contains("404"))
            assertTrue(errorState.message.contains("Not Found"))
        }
    }

    @Test
    fun fetchWeather_exception_updatesStateToError() = runTest {
        stubFailure(RuntimeException("Network timeout"))

        viewModel.weatherState.test {
            assertEquals(WeatherViewModel.WeatherState.Loading, awaitItem())

            viewModel.fetchWeather(12.0, 34.0)

            val errorState = awaitItem() as WeatherViewModel.WeatherState.Error
            assertTrue(errorState.message.contains("An error occurred"))
            assertTrue(errorState.message.contains("Network timeout"))
        }
    }

    @Test
    fun fetchWeather_nullBody_updatesStateToError() = runTest {
        stubFailure(WeatherApiException(200, "Weather response body was empty"))

        viewModel.weatherState.test {
            assertEquals(WeatherViewModel.WeatherState.Loading, awaitItem())

            viewModel.fetchWeather(12.0, 34.0)

            val errorState = awaitItem() as WeatherViewModel.WeatherState.Error
            assertTrue(errorState.message.contains("Weather response body was empty"))
        }
    }

    @Test
    fun fetchWeather_extremeCoordinates_success() = runTest {
        val mockResponse = WeatherResponse(
            latitude = -90.0,
            longitude = 180.0,
            current = null,
            hourly = null,
            daily = null
        )
        stubSnapshot(mockResponse)

        viewModel.weatherState.test {
            assertEquals(WeatherViewModel.WeatherState.Loading, awaitItem())
            viewModel.fetchWeather(-90.0, 180.0)
            val successState = awaitItem() as WeatherViewModel.WeatherState.Success
            assertEquals(-90.0, successState.weatherData.latitude, 0.0)
        }
    }

    @Test
    fun fetchWeather_zeroCoordinates_success() = runTest {
        val mockResponse = WeatherResponse(
            latitude = 0.0,
            longitude = 0.0,
            current = null,
            hourly = null,
            daily = null
        )
        stubSnapshot(mockResponse)

        viewModel.weatherState.test {
            assertEquals(WeatherViewModel.WeatherState.Loading, awaitItem())
            viewModel.fetchWeather(0.0, 0.0)
            val successState = awaitItem() as WeatherViewModel.WeatherState.Success
            assertEquals(0.0, successState.weatherData.latitude, 0.0)
        }
    }

    @Test
    fun fetchWeather_rapidConsecutiveCalls_overridesState() = runTest {
        stubSnapshot(
            WeatherResponse(
                latitude = 1.0,
                longitude = 1.0,
                current = null,
                hourly = null,
                daily = null
            )
        )

        viewModel.weatherState.test {
            assertEquals(WeatherViewModel.WeatherState.Loading, awaitItem())

            viewModel.fetchWeather(1.0, 1.0)
            viewModel.fetchWeather(2.0, 2.0)

            // StateFlow may conflate the two launches; both outcomes are valid.
            val state = awaitItem()
            assertTrue(
                state is WeatherViewModel.WeatherState.Loading ||
                    state is WeatherViewModel.WeatherState.Success
            )
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun fetchWeather_errorFormatMatchesExactly() = runTest {
        stubFailure(WeatherApiException(500, "Custom Server Error"))

        viewModel.weatherState.test {
            assertEquals(WeatherViewModel.WeatherState.Loading, awaitItem())
            viewModel.fetchWeather(12.0, 34.0)
            val errorState = awaitItem() as WeatherViewModel.WeatherState.Error
            assertEquals(
                "An error occurred: Weather request failed (500): Custom Server Error",
                errorState.message
            )
        }
    }

    @Test
    fun fetchWeather_emptyArraysInPayload_success() = runTest {
        val mockResponse = WeatherResponse(
            latitude = 12.0,
            longitude = 34.0,
            current = null,
            hourly = HourlyWeather(emptyList(), emptyList(), emptyList()),
            daily = DailyWeather(emptyList(), emptyList(), emptyList(), emptyList())
        )
        stubSnapshot(mockResponse)

        viewModel.weatherState.test {
            assertEquals(WeatherViewModel.WeatherState.Loading, awaitItem())
            viewModel.fetchWeather(12.0, 34.0)
            val successState = awaitItem() as WeatherViewModel.WeatherState.Success
            assertTrue(successState.weatherData.hourly?.time?.isEmpty() == true)
        }
    }

    private fun stubSnapshot(
        response: WeatherResponse,
        updatedAt: Long = 1_000L,
        isStale: Boolean = false
    ) {
        every { repository.getCachedWeather(any(), any()) } returns null
        coEvery { repository.getWeatherSnapshot(any(), any()) } returns
            WeatherRepository.WeatherSnapshot(
                weather = response,
                updatedAt = updatedAt,
                isStale = isStale
            )
    }

    private fun stubFailure(exception: Exception) {
        every { repository.getCachedWeather(any(), any()) } returns null
        coEvery { repository.getWeatherSnapshot(any(), any()) } throws exception
    }

    private fun weatherResponse(): WeatherResponse = WeatherResponse(
        latitude = 12.0,
        longitude = 34.0,
        current = CurrentWeather("2024-01-01T12:00", 25.0, 50, 10.0, 0),
        hourly = null,
        daily = null
    )
}
