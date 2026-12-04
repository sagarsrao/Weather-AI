package com.example.myapplication.appfunctions

import androidx.appfunctions.AppFunctionSerializable

/**
 * Current weather conditions for an Indian state or union territory.
 */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class CurrentWeatherResult(
    /** Canonical name of the Indian state or union territory. */
    val stateName: String,
    /** Current temperature in degrees Celsius. */
    val temperatureCelsius: Double,
    /** Human-readable weather condition, for example "Partly Cloudy". */
    val condition: String,
    /** Relative humidity as a percentage from 0 to 100. */
    val humidityPercent: Int,
    /** Wind speed in kilometres per hour. */
    val windSpeedKmh: Double,
    /** Local time of the observation in ISO-8601 format. */
    val observedAt: String
)

/**
 * One day of the multi-day weather forecast.
 */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class DailyForecast(
    /** Calendar date of the forecast in ISO-8601 format (YYYY-MM-DD). */
    val date: String,
    /** Human-readable weather condition, for example "Rainy". */
    val condition: String,
    /** Forecast maximum temperature in degrees Celsius. */
    val maxTemperatureCelsius: Double,
    /** Forecast minimum temperature in degrees Celsius. */
    val minTemperatureCelsius: Double
)

/**
 * Multi-day forecast for an Indian state or union territory.
 */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class WeatherForecastResult(
    /** Canonical name of the Indian state or union territory. */
    val stateName: String,
    /** Ordered forecast, starting with the first available day. */
    val days: List<DailyForecast>
)

/**
 * Friendly offline guide to an Indian state or union territory.
 */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class StateGuideResult(
    /** Canonical name of the Indian state or union territory. */
    val stateName: String,
    /** Capital city, or the shared capital for Jammu & Kashmir. */
    val capital: String,
    /** Region of India, for example "southern" or "north-eastern". */
    val region: String,
    /** What the state is best known for. */
    val knownFor: String,
    /** Signature dishes and food experiences. */
    val cuisine: String,
    /** Main languages spoken. */
    val languages: String,
    /** Major festivals and celebrations. */
    val festivals: String,
    /** Best months or season to visit. */
    val bestTime: String,
    /** Must-see places. */
    val places: List<String>,
    /** One memorable fact about the state. */
    val funFact: String
)

/**
 * Side-by-side current weather for two Indian states or union territories.
 */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class WeatherComparisonResult(
    /** Current weather for the first requested state. */
    val first: CurrentWeatherResult,
    /** Current weather for the second requested state. */
    val second: CurrentWeatherResult,
    /** Canonical name of the warmer of the two states. */
    val warmerState: String,
    /** Absolute temperature difference between the two states, in degrees Celsius. */
    val temperatureDifferenceCelsius: Double
)
