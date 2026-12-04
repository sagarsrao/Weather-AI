package com.example.myapplication.voice

import com.example.myapplication.model.DestinationCategory

/**
 * A request understood from a spoken or typed phrase.
 *
 * [location] keeps the caller's words instead of a canonical state so the command handler can
 * report an unknown place accurately.
 */
sealed interface VoiceIntent {

    /** Current conditions for [location], or for the last discussed state when null. */
    data class CurrentWeather(val location: String?) : VoiceIntent

    /** A forecast for [location] starting [startOffset] days from today. */
    data class Forecast(
        val location: String?,
        val days: Int,
        val startOffset: Int = 0
    ) : VoiceIntent

    /** A side-by-side current weather comparison of two states. */
    data class CompareWeather(
        val firstLocation: String?,
        val secondLocation: String?,
        val metric: ComparisonMetric = ComparisonMetric.GENERAL
    ) : VoiceIntent

    /** Practical advice for [location], focused on [topic]. */
    data class WeatherAdvice(
        val location: String?,
        val topic: AdviceTopic
    ) : VoiceIntent

    /** Destination ideas, optionally for a holiday [category] and calendar [month]. */
    data class RecommendDestinations(
        val category: DestinationCategory? = null,
        val month: Int? = null
    ) : VoiceIntent

    /** A friendly fact or guide answer about [location], focused on [topic]. */
    data class AboutState(
        val location: String?,
        val topic: StateTopic
    ) : VoiceIntent

    /** Continue the last state guide with another topic. */
    data object MoreAboutState : VoiceIntent

    /** A bare location such as "and in Mumbai?", resolved against the previous request. */
    data class ResolveLocation(val location: String?) : VoiceIntent

    /** List the states and union territories the app supports. */
    data object ListStates : VoiceIntent

    /** Speak the previous answer again. */
    data object Repeat : VoiceIntent

    /** Forget the previous conversation. */
    data object Reset : VoiceIntent

    /** A hello, good morning, or similar opening. */
    data object Greeting : VoiceIntent

    /** The user asked how the assistant is doing. */
    data object HowAreYou : VoiceIntent

    /** The user said thank you. */
    data object Thanks : VoiceIntent

    /** The user said goodbye. */
    data object Goodbye : VoiceIntent

    /** The user asked what the assistant can do. */
    data object Help : VoiceIntent

    /** The user asked who or what the assistant is. */
    data object Identity : VoiceIntent

    /** The user complimented the assistant. */
    data object Compliment : VoiceIntent

    /** The user asked for a joke. */
    data object Joke : VoiceIntent

    /** Nothing weather-related was recognized. */
    data object Unknown : VoiceIntent
}

/**
 * Topics the assistant can discuss for each supported state.
 */
enum class StateTopic {
    OVERVIEW,
    CAPITAL,
    FAMOUS,
    FOOD,
    BEST_TIME,
    LANGUAGES,
    FESTIVALS,
    PLACES,
    REGION,
    FUN_FACT
}

/**
 * What the user wants to know when comparing two states.
 */
enum class ComparisonMetric {
    GENERAL,
    WARMER,
    COOLER,
    WETTER,
    DRIER
}

/**
 * Practical weather advice the assistant can give for a state.
 */
enum class AdviceTopic {
    PACKING,
    RAIN,
    HEAT,
    COLD,
    OUTDOOR,
    TRAVEL
}
