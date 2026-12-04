package com.example.myapplication.data

import com.example.myapplication.api.WeatherApiService
import com.example.myapplication.model.WeatherResponse
import retrofit2.Response

class WeatherRepository(private val apiService: WeatherApiService) {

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
