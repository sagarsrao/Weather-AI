package com.example.myapplication.data

import java.io.IOException

/**
 * Raised when the weather API responds with a non-successful status code or an empty body.
 */
class WeatherApiException(
    val statusCode: Int,
    val description: String
) : IOException("Weather request failed ($statusCode): $description")
