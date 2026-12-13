package com.example.myapplication.ui.weather

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.myapplication.data.WeatherApiException
import com.example.myapplication.data.WeatherRepository
import com.example.myapplication.model.CurrentWeather
import com.example.myapplication.model.StateInfo
import com.example.myapplication.model.StateKnowledge
import com.example.myapplication.model.WeatherResponse
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.awaitCancellation
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class DetailScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val testStateInfo = StateInfo(
        name = "Maharashtra",
        latitude = 19.75,
        longitude = 75.71,
        imageUrl = ""
    )

    @Test
    fun detailScreen_showsLoadingState() {
        val viewModel = WeatherViewModel(pendingRepository())

        composeTestRule.setContent {
            DetailScreen(stateInfo = testStateInfo, viewModel = viewModel, onBack = {}, onMicClick = {})
        }

        composeTestRule.onNodeWithText("Maharashtra").assertIsDisplayed()
        // Wait for CircularProgressIndicator (has no default text, but we can check if it exists implicitly by assuming error/success aren't there)
        composeTestRule.onNodeWithText("Error", substring = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("Hourly Forecast").assertDoesNotExist()
    }

    @Test
    fun detailScreen_showsErrorState() {
        val mockRepo = mockk<WeatherRepository>()
        every { mockRepo.getCachedWeather(any(), any()) } returns null
        coEvery { mockRepo.getWeatherSnapshot(any(), any()) } throws
            WeatherApiException(404, "Not Found")

        val viewModel = WeatherViewModel(mockRepo)

        composeTestRule.setContent {
            DetailScreen(stateInfo = testStateInfo, viewModel = viewModel, onBack = {}, onMicClick = {})
        }

        // Wait for error text
        composeTestRule.waitUntil(timeoutMillis = 5000) {
            viewModel.weatherState.value is WeatherViewModel.WeatherState.Error
        }

        composeTestRule.onNodeWithText("An error occurred", substring = true).assertIsDisplayed()
    }

    @Test
    fun detailScreen_showsSuccessState() {
        val mockRepo = mockk<WeatherRepository>()
        val successData = WeatherResponse(
            latitude = 19.75,
            longitude = 75.71,
            current = CurrentWeather("2024-01-01T12:00", 30.0, 50, 10.0, 0),
            hourly = null,
            daily = null
        )
        every { mockRepo.getCachedWeather(any(), any()) } returns null
        coEvery { mockRepo.getWeatherSnapshot(any(), any()) } returns
            WeatherRepository.WeatherSnapshot(
                weather = successData,
                updatedAt = 1_000L,
                isStale = false
            )

        val viewModel = WeatherViewModel(mockRepo)

        composeTestRule.setContent {
            DetailScreen(stateInfo = testStateInfo, viewModel = viewModel, onBack = {}, onMicClick = {})
        }

        composeTestRule.waitUntil(timeoutMillis = 5000) {
            viewModel.weatherState.value is WeatherViewModel.WeatherState.Success
        }

        composeTestRule.onNodeWithText("30.0°C").assertIsDisplayed()
        composeTestRule.onNodeWithText("Clear sky").assertIsDisplayed()
    }

    @Test
    fun detailScreen_backButtonTriggersCallback() {
        var backPressed = false
        val viewModel = WeatherViewModel(pendingRepository())

        composeTestRule.setContent {
            DetailScreen(
                stateInfo = testStateInfo,
                viewModel = viewModel,
                onBack = { backPressed = true },
                onMicClick = {}
            )
        }

        composeTestRule.onNodeWithContentDescription("Back").performClick()
        assertTrue(backPressed)
    }

    @Test
    fun profileSection_showsStateGuide() {
        composeTestRule.setContent {
            StateProfileSection(StateKnowledge.profileFor("Maharashtra")!!)
        }

        composeTestRule.onNodeWithText("About Maharashtra").assertIsDisplayed()
        composeTestRule.onNodeWithText("Mumbai").assertIsDisplayed()
        composeTestRule.onNodeWithText("Best time to visit").assertIsDisplayed()
        composeTestRule.onNodeWithText("Fun fact", substring = true).assertIsDisplayed()
    }

    private fun pendingRepository(): WeatherRepository {
        val repository = mockk<WeatherRepository>()
        every { repository.getCachedWeather(any(), any()) } returns null
        coEvery { repository.getWeatherSnapshot(any(), any()) } coAnswers {
            awaitCancellation()
        }
        return repository
    }
}
