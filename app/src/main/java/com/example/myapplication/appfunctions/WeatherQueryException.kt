package com.example.myapplication.appfunctions

/**
 * Domain failures from the weather query layer.
 *
 * These are deliberately free of Android dependencies so the query logic can be tested on the JVM.
 * The AppFunction service maps them to the agent-visible AppFunction exceptions.
 */
sealed class WeatherQueryException(
    message: String,
    cause: Throwable? = null
) : Exception(message, cause) {

    /** The caller supplied a value that cannot be processed, such as a blank state name. */
    class InvalidRequest(message: String) : WeatherQueryException(message)

    /** No supported state or union territory matched the caller's input. */
    class StateNotFound(message: String) : WeatherQueryException(message)

    /** The weather service responded, but the requested data was missing. */
    class DataUnavailable(message: String) : WeatherQueryException(message)

    /** The weather service could not be reached or returned an error. */
    class ServiceFailure(
        message: String,
        cause: Throwable? = null
    ) : WeatherQueryException(message, cause)
}
