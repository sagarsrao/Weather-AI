package com.example.myapplication.appfunctions

import com.example.myapplication.data.WeatherApiException
import com.example.myapplication.data.WeatherCache
import com.example.myapplication.data.WeatherRepository
import com.example.myapplication.model.StateInfo
import com.example.myapplication.model.StateKnowledge
import com.example.myapplication.model.WeatherResponse
import com.example.myapplication.model.indianStates
import com.example.myapplication.model.toWeatherDescription
import java.io.IOException
import kotlin.math.abs
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Shared weather and state-guide query layer used by AppFunctions and the in-app voice assistant.
 *
 * Keeping this free of Android service types makes the behaviour unit-testable and gives every
 * caller the same validation, caching, and error semantics.
 */
class WeatherAppFunctions(
    private val repository: WeatherRepository,
    private val cache: WeatherCache = WeatherCache(),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {

    suspend fun listSupportedStates(): List<String> = withContext(ioDispatcher) {
        indianStates.map { it.name }
    }

    suspend fun getCurrentWeather(state: String): CurrentWeatherResult = withContext(ioDispatcher) {
        val stateInfo = resolveState(state)
        val weather = loadWeather(stateInfo)
        val current = weather.current ?: throw WeatherQueryException.DataUnavailable(
            "Current weather is unavailable for ${stateInfo.name}."
        )

        CurrentWeatherResult(
            stateName = stateInfo.name,
            temperatureCelsius = current.temperature,
            condition = current.weatherCode.toWeatherDescription(),
            humidityPercent = current.humidity,
            windSpeedKmh = current.windSpeed,
            observedAt = current.time
        )
    }

    suspend fun getForecast(
        state: String,
        days: Int? = null
    ): WeatherForecastResult = withContext(ioDispatcher) {
        val stateInfo = resolveState(state)
        val weather = loadWeather(stateInfo)
        val daily = weather.daily ?: throw WeatherQueryException.DataUnavailable(
            "A forecast is unavailable for ${stateInfo.name}."
        )

        val requestedDays = (days ?: DEFAULT_FORECAST_DAYS).coerceIn(1, MAX_FORECAST_DAYS)
        val availableDays = minOf(
            requestedDays,
            daily.time.size,
            daily.weatherCodes.size,
            daily.maxTemps.size,
            daily.minTemps.size
        )

        if (availableDays == 0) {
            throw WeatherQueryException.DataUnavailable(
                "The weather service returned an empty forecast for ${stateInfo.name}."
            )
        }

        val forecasts = (0 until availableDays).map { index ->
            DailyForecast(
                date = daily.time[index],
                condition = daily.weatherCodes[index].toWeatherDescription(),
                maxTemperatureCelsius = daily.maxTemps[index],
                minTemperatureCelsius = daily.minTemps[index]
            )
        }

        WeatherForecastResult(stateName = stateInfo.name, days = forecasts)
    }

    suspend fun getStateGuide(state: String): StateGuideResult = withContext(ioDispatcher) {
        val stateInfo = resolveState(state)
        val profile = StateKnowledge.profileFor(stateInfo.name)
            ?: throw WeatherQueryException.DataUnavailable(
                "A state guide is unavailable for ${stateInfo.name}."
            )

        StateGuideResult(
            stateName = profile.stateName,
            capital = profile.capital,
            region = profile.region,
            knownFor = profile.knownFor,
            cuisine = profile.cuisine,
            languages = profile.languages,
            festivals = profile.festivals,
            bestTime = profile.bestTime,
            places = profile.places,
            funFact = profile.funFact
        )
    }

    suspend fun compareWeather(
        firstState: String,
        secondState: String
    ): WeatherComparisonResult {
        val firstInfo = resolveState(firstState)
        val secondInfo = resolveState(secondState)
        val first = getCurrentWeather(firstInfo.name)
        val second = getCurrentWeather(secondInfo.name)
        val warmer = if (first.temperatureCelsius >= second.temperatureCelsius) first else second

        return WeatherComparisonResult(
            first = first,
            second = second,
            warmerState = warmer.stateName,
            temperatureDifferenceCelsius = abs(
                first.temperatureCelsius - second.temperatureCelsius
            )
        )
    }

    private fun resolveState(query: String): StateInfo {
        if (query.isBlank()) {
            throw WeatherQueryException.InvalidRequest("State name cannot be empty.")
        }

        return StateResolver.resolve(query) ?: throw WeatherQueryException.StateNotFound(
            "Unknown Indian state or union territory: \"$query\". " +
                "Call listSupportedStates to see the supported names."
        )
    }

    @Suppress("TooGenericExceptionCaught")
    private suspend fun loadWeather(stateInfo: StateInfo): WeatherResponse {
        val cached = cache.get(stateInfo.latitude, stateInfo.longitude)
        if (cached != null) return cached

        val lastSaved = cache.getCached(stateInfo.latitude, stateInfo.longitude)
        return try {
            repository
                .getWeather(stateInfo.latitude, stateInfo.longitude)
                .also { cache.put(stateInfo.latitude, stateInfo.longitude, it) }
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            lastSaved?.weather ?: throw exception.toServiceFailure()
        }
    }

    private fun Exception.toServiceFailure(): WeatherQueryException.ServiceFailure {
        return when (this) {
            is WeatherApiException -> WeatherQueryException.ServiceFailure(
                "The weather service returned $statusCode.",
                this
            )
            is IOException -> WeatherQueryException.ServiceFailure(
                "Could not reach the weather service. Check the network connection and try again.",
                this
            )
            else -> WeatherQueryException.ServiceFailure(
                "The weather service returned an unexpected response.",
                this
            )
        }
    }

    companion object {
        const val DEFAULT_FORECAST_DAYS: Int = 7
        const val MAX_FORECAST_DAYS: Int = 7
    }
}
