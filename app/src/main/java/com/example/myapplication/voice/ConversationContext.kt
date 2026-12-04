package com.example.myapplication.voice

import com.example.myapplication.model.StateInfo

/**
 * Bounded, single-conversation memory for follow-up questions.
 *
 * This is intentionally small: enough to resolve "what about tomorrow?" and "and in Mumbai?"
 * without an LLM or a persistent store.
 */
data class ConversationContext(
    val lastStateName: String? = null,
    val lastStateInfo: StateInfo? = null,
    val lastRequest: WeatherRequest? = null,
    val lastTopic: StateTopic? = null,
    val lastSpokenText: String? = null
) {

    sealed interface WeatherRequest {
        data object Current : WeatherRequest

        data class Forecast(
            val days: Int,
            val startOffset: Int
        ) : WeatherRequest
    }
}
