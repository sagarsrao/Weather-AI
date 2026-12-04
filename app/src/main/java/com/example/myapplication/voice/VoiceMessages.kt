package com.example.myapplication.voice

/**
 * Fixed spoken replies that do not depend on weather data.
 */
object VoiceMessages {

    const val MISSING_STATE =
        "Which state would you like to explore? Try Kerala, Delhi, or Maharashtra."

    const val UNKNOWN =
        "I didn't quite catch that. Try saying, what's the weather in Kerala, or tell me " +
            "about Rajasthan."

    const val NOTHING_TO_REPEAT =
        "I haven't answered anything yet. Ask me about the weather or any Indian state, " +
            "and I'll happily repeat it."

    const val RESET =
        "Okay, starting fresh! Ask me about the weather, food, festivals, or places in any " +
            "Indian state."

    const val SERVICE_UNAVAILABLE =
        "I'm having trouble reaching the weather service right now. Check your connection " +
            "and give it another go."
}
