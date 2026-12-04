package com.example.myapplication.ui.weather

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.example.myapplication.voice.VoiceUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class VoiceSheetTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun sheet_showsListeningPrompt() {
        composeTestRule.setContent {
            VoiceSheet(
                state = VoiceUiState(isListening = true),
                onStartListening = {},
                onStopListening = {},
                onDismiss = {},
                onSubmitText = {}
            )
        }

        composeTestRule.onNodeWithText("Voice assistant").assertIsDisplayed()
        composeTestRule.onNodeWithText("Listening…", substring = true).assertIsDisplayed()
    }

    @Test
    fun sheet_showsSpokenReplyAndSendsTypedFallback() {
        var submitted = ""
        composeTestRule.setContent {
            VoiceSheet(
                state = VoiceUiState(reply = "It's 26 degrees Celsius in Kerala."),
                onStartListening = {},
                onStopListening = {},
                onDismiss = {},
                onSubmitText = { submitted = it }
            )
        }

        composeTestRule.onNodeWithText("It's 26 degrees Celsius in Kerala.")
            .assertIsDisplayed()

        composeTestRule.onNode(hasSetTextAction()).performTextInput("weather in Goa")
        composeTestRule.onNodeWithContentDescription("Send question").performClick()

        assertEquals("weather in Goa", submitted)
    }

    @Test
    fun sheet_offersBroadAssistantSuggestions() {
        composeTestRule.setContent {
            VoiceSheet(
                state = VoiceUiState(reply = "Hello!"),
                onStartListening = {},
                onStopListening = {},
                onDismiss = {},
                onSubmitText = {}
            )
        }

        composeTestRule.onNodeWithText("Compare Kerala and Goa").assertIsDisplayed()
    }
}
