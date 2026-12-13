package com.example.myapplication.data

import com.example.myapplication.api.WeatherApiService
import com.example.myapplication.model.WeatherResponse
import kotlinx.coroutines.CancellationException
import retrofit2.Response

class WeatherRepository(
    private val apiService: WeatherApiService,
    private val cache: WeatherCache = WeatherCache()
) {

    data class WeatherSnapshot(
        val weather: WeatherResponse,
        val updatedAt: Long,
        val isStale: Boolean
    )

    fun getCachedWeather(lat: Double, lon: Double): WeatherSnapshot? =
        cache.getCached(lat, lon)?.let { cached ->
            WeatherSnapshot(
                weather = cached.weather,
                updatedAt = cached.storedAt,
                isStale = !cache.isFresh(cached)
            )
        }

    /** Fetch fresh data, falling back to the last saved forecast if the request fails. */
    @Suppress("TooGenericExceptionCaught")
    suspend fun getWeatherSnapshot(lat: Double, lon: Double): WeatherSnapshot {
        return try {
            val weather = fetchWeather(lat, lon)
            cache.put(lat, lon, weather)
            WeatherSnapshot(weather, System.currentTimeMillis(), isStale = false)
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            val cached = cache.getCached(lat, lon) ?: throw exception
            WeatherSnapshot(cached.weather, cached.storedAt, isStale = true)
        }
    }

    private suspend fun fetchWeather(lat: Double, lon: Double): WeatherResponse {
        val response = apiService.getFullWeather(lat, lon)
        if (!response.isSuccessful) {
            throw WeatherApiException(
                statusCode = response.code(),
                description = response.message().ifBlank { "HTTP ${response.code()}" }
            )
        }

        return response.body() ?: throw WeatherApiException(
            statusCode = response.code(),
            description = "Weather response body was empty"
        )
    }

    suspend fun getFullWeather(
        lat: Double,
        lon: Double
    ): Response<WeatherResponse> {
        return apiService.getFullWeather(lat, lon)
    }

    /**
     * Fetches weather data and throws a [WeatherApiException] when the request cannot be fulfilled.
     *
     * This is the variant used by non-UI clients such as AppFunctions, where a failed request
     * should surface as an exception instead of a [Response] that every caller has to inspect.
     */
    suspend fun getWeather(
        lat: Double,
        lon: Double
    ): WeatherResponse {
        val response = apiService.getFullWeather(lat, lon)
        if (!response.isSuccessful) {
            throw WeatherApiException(
                statusCode = response.code(),
                description = response.message().ifBlank { "HTTP ${response.code()}" }
            )
        }

        return response.body() ?: throw WeatherApiException(
            statusCode = response.code(),
            description = "Weather response body was empty"
        )
    }
}
