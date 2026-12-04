package com.example.myapplication.voice

/**
 * The user-visible result of one voice turn.
 *
 * [stateName] is set when the UI should open that state's detail screen.
 */
sealed interface VoiceOutcome {

    val spokenText: String

    data class Answer(
        override val spokenText: String,
        val stateName: String?
    ) : VoiceOutcome

    data class Clarification(
        override val spokenText: String
    ) : VoiceOutcome
}
