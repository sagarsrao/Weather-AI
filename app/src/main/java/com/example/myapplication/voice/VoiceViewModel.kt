package com.example.myapplication.voice

import android.app.Application
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.appfunctions.WeatherAppFunctions
import java.util.Locale
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Owns the Android speech recognizer and text-to-speech engine for the in-app voice assistant.
 *
 * Parsing, conversation context, and reply wording live in [VoiceCommandHandler] so they remain
 * testable without Android.
 */
@Suppress("TooManyFunctions")
class VoiceViewModel(
    application: Application,
    weatherFunctions: WeatherAppFunctions
) : AndroidViewModel(application), RecognitionListener, TextToSpeech.OnInitListener {

    private val commandHandler = VoiceCommandHandler(weatherFunctions)

    private val _uiState = MutableStateFlow(VoiceUiState())
    val uiState: StateFlow<VoiceUiState> = _uiState.asStateFlow()

    private val _events = Channel<VoiceEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var preferOfflineRecognition = false
    private var forceStandardRecognizer = false
    private var pendingSpeech: String? = null
    private var audioFocusRequest: AudioFocusRequest? = null

    private val audioManager =
        application.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private val audioFocusListener = AudioManager.OnAudioFocusChangeListener { change ->
        if (change == AudioManager.AUDIOFOCUS_LOSS ||
            change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT
        ) {
            stopSpeaking()
        }
    }

    init {
        tts = TextToSpeech(application, this)
    }

    @Suppress("TooGenericExceptionCaught")
    fun startListening() {
        if (_uiState.value.isProcessing) {
            return
        }

        stopSpeaking()
        val recognizer = ensureRecognizer() ?: return
        _uiState.update {
            it.copy(
                isListening = true,
                isProcessing = false,
                transcript = "",
                reply = null,
                error = null
            )
        }

        try {
            recognizer.startListening(recognitionIntent())
        } catch (exception: RuntimeException) {
            onRecognitionError(exception)
        }
    }

    fun stopListening() {
        speechRecognizer?.stopListening()
        _uiState.update { it.copy(isListening = false) }
    }

    fun dismiss() {
        speechRecognizer?.cancel()
        stopSpeaking()
        _uiState.value = VoiceUiState()
    }

    fun onPermissionDenied() {
        _uiState.update {
            it.copy(
                isListening = false,
                error = "Microphone permission is needed for voice questions. " +
                    "You can type your question instead."
            )
        }
    }

    fun handleTypedCommand(text: String) {
        val command = text.trim()
        if (command.isEmpty()) {
            _uiState.update { it.copy(error = "Type a weather question first.") }
            return
        }

        speechRecognizer?.cancel()
        stopSpeaking()
        _uiState.update {
            it.copy(
                isListening = false,
                transcript = command,
                reply = null,
                error = null
            )
        }
        processTranscript(command)
    }

    override fun onInit(status: Int) {
        val engine = tts
        if (status != TextToSpeech.SUCCESS || engine == null) {
            ttsReady = false
            return
        }

        ttsReady = selectInstalledLocalEnglishVoice(engine) ||
            selectFallbackEnglishLanguage(engine)
        if (!ttsReady) return

        engine.setOnUtteranceProgressListener(
            object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    _uiState.update { it.copy(isSpeaking = true) }
                }

                override fun onDone(utteranceId: String?) {
                    finishSpeaking()
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    finishSpeaking()
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    finishSpeaking()
                }
            }
        )

        pendingSpeech?.let { pending ->
            pendingSpeech = null
            speak(pending)
        }
    }

    override fun onReadyForSpeech(params: Bundle?) {
        _uiState.update { it.copy(isListening = true) }
    }

    override fun onBeginningOfSpeech() = Unit

    override fun onRmsChanged(rmsdB: Float) = Unit

    override fun onBufferReceived(buffer: ByteArray?) = Unit

    override fun onEndOfSpeech() {
        _uiState.update { it.copy(isListening = false, isProcessing = true) }
    }

    override fun onError(error: Int) {
        if (retryWithStandardRecognizer(error)) return

        _uiState.update {
            it.copy(
                isListening = false,
                isProcessing = false,
                error = recognitionErrorMessage(error)
            )
        }
    }

    /**
     * Some devices expose on-device speech recognition but do not have the English (India)
     * model installed. In that case the on-device recognizer reports a language error before
     * listening starts, so switch to the standard recognizer and retry once.
     */
    private fun retryWithStandardRecognizer(error: Int): Boolean {
        val languageMissing = error == SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE ||
            error == SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED
        if (!preferOfflineRecognition || !languageMissing) return false

        speechRecognizer?.destroy()
        speechRecognizer = null
        forceStandardRecognizer = true
        _uiState.update { it.copy(isListening = false, isProcessing = false, error = null) }
        startListening()
        return true
    }

    override fun onResults(results: Bundle?) {
        val transcript = results
            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            ?.firstOrNull()
            ?.trim()

        if (transcript.isNullOrEmpty()) {
            onError(SpeechRecognizer.ERROR_NO_MATCH)
            return
        }

        _uiState.update {
            it.copy(
                isListening = false,
                transcript = transcript,
                error = null
            )
        }
        processTranscript(transcript)
    }

    override fun onPartialResults(partialResults: Bundle?) {
        val partial = partialResults
            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            ?.firstOrNull()
            ?.trim()

        if (!partial.isNullOrEmpty()) {
            _uiState.update { it.copy(transcript = partial) }
        }
    }

    override fun onEvent(eventType: Int, params: Bundle?) = Unit

    override fun onCleared() {
        speechRecognizer?.destroy()
        speechRecognizer = null
        tts?.stop()
        tts?.shutdown()
        tts = null
        abandonAudioFocus()
        super.onCleared()
    }

    private fun processTranscript(transcript: String) {
        _uiState.update { it.copy(isProcessing = true) }

        viewModelScope.launch {
            val outcome = runCommand(transcript)
            _uiState.update {
                it.copy(
                    isProcessing = false,
                    reply = outcome.spokenText,
                    error = null
                )
            }

            if (outcome is VoiceOutcome.Answer && outcome.stateName != null) {
                _events.send(VoiceEvent.NavigateToState(outcome.stateName))
            }

            speak(outcome.spokenText)
        }
    }

    @Suppress("TooGenericExceptionCaught", "SwallowedException")
    private suspend fun runCommand(transcript: String): VoiceOutcome {
        return try {
            commandHandler.handle(transcript)
        } catch (exception: Exception) {
            VoiceOutcome.Clarification(
                "Something went wrong while checking the weather. Please try again."
            )
        }
    }

    private fun speak(text: String) {
        _uiState.update { it.copy(reply = text) }

        if (!ttsReady) {
            pendingSpeech = text
            return
        }

        requestAudioFocus()
        val result = tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, UTTERANCE_ID)
        if (result == TextToSpeech.ERROR) {
            finishSpeaking()
        }
    }

    private fun stopSpeaking() {
        pendingSpeech = null
        tts?.stop()
        abandonAudioFocus()
        _uiState.update { it.copy(isSpeaking = false) }
    }

    private fun finishSpeaking() {
        abandonAudioFocus()
        _uiState.update { it.copy(isSpeaking = false) }
    }

    private fun ensureRecognizer(): SpeechRecognizer? {
        if (speechRecognizer == null) {
            speechRecognizer = createRecognizerSafely()?.also { it.setRecognitionListener(this) }
        }
        return speechRecognizer
    }

    @Suppress("TooGenericExceptionCaught")
    private fun createRecognizerSafely(): SpeechRecognizer? {
        val context = getApplication<Application>()
        return try {
            createRecognizer(context) ?: run {
                _uiState.update {
                    it.copy(
                        error = "Speech recognition is not available on this device. " +
                            "Type your question instead."
                    )
                }
                null
            }
        } catch (exception: RuntimeException) {
            onRecognitionError(exception)
            null
        }
    }

    private fun createRecognizer(context: Application): SpeechRecognizer? {
        val onDeviceAvailable = !forceStandardRecognizer &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            SpeechRecognizer.isOnDeviceRecognitionAvailable(context)
        if (onDeviceAvailable) {
            preferOfflineRecognition = true
            return SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
        }

        preferOfflineRecognition = false
        return if (SpeechRecognizer.isRecognitionAvailable(context)) {
            SpeechRecognizer.createSpeechRecognizer(context)
        } else {
            null
        }
    }

    private fun recognitionIntent(): Intent {
        return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, LANGUAGE_TAG)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, LANGUAGE_TAG)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, MAX_RESULTS)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, preferOfflineRecognition)
        }
    }

    private fun onRecognitionError(exception: RuntimeException) {
        _uiState.update {
            it.copy(
                isListening = false,
                isProcessing = false,
                error = "I couldn't start speech recognition. " +
                    "Try again or type your question instead. (${exception.message})"
            )
        }
    }

    private fun recognitionErrorMessage(error: Int): String {
        return when (error) {
            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                "Microphone permission is needed for voice questions. " +
                    "You can type your question instead."
            SpeechRecognizer.ERROR_NO_MATCH,
            SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                "I didn't catch that. Tap the microphone and try again, or type your question."
            SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED ->
                "This device's speech recognizer doesn't support English (India). " +
                    "Type your question instead."
            SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE ->
                "English (India) isn't set up for speech recognition on this device. " +
                    "Type your question instead."
            SpeechRecognizer.ERROR_NETWORK,
            SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                "Speech recognition couldn't complete. Check your connection, or type your question."
            SpeechRecognizer.ERROR_RECOGNIZER_BUSY ->
                "Speech recognition is busy. Try again in a moment."
            SpeechRecognizer.ERROR_AUDIO ->
                "I couldn't access the microphone. Check that no other app is using it."
            else ->
                "The speech recognizer couldn't process that request. Check that an " +
                    "English (India) speech model is available, or type your question."
        }
    }

    private fun selectFallbackEnglishLanguage(engine: TextToSpeech): Boolean {
        val locales = listOf(
            INDIA_ENGLISH,
            Locale.UK,
            Locale.US,
            Locale.ENGLISH,
        )
        return locales.any { locale ->
            val result = engine.setLanguage(locale)
            result != TextToSpeech.LANG_MISSING_DATA &&
                result != TextToSpeech.LANG_NOT_SUPPORTED
        }
    }

    private fun selectInstalledLocalEnglishVoice(engine: TextToSpeech): Boolean {
        val voice = engine.voices
            ?.asSequence()
            ?.filter { candidate ->
                candidate.locale.language == ENGLISH_LANGUAGE &&
                    !candidate.isNetworkConnectionRequired &&
                    TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED !in candidate.features
            }
            ?.sortedBy { candidate ->
                when (candidate.locale.country) {
                    INDIA_COUNTRY -> 0
                    UK_COUNTRY -> 1
                    US_COUNTRY -> 2
                    else -> 3
                }
            }
            ?.firstOrNull()
            ?: return false

        return engine.setVoice(voice) == TextToSpeech.SUCCESS
    }

    @Suppress("DEPRECATION")
    private fun requestAudioFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val request = audioFocusRequest ?: AudioFocusRequest
                .Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setOnAudioFocusChangeListener(audioFocusListener)
                .build()
                .also { audioFocusRequest = it }

            audioManager.requestAudioFocus(request)
        } else {
            audioManager.requestAudioFocus(
                audioFocusListener,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
            )
        }
    }

    @Suppress("DEPRECATION")
    private fun abandonAudioFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            audioFocusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
        } else {
            audioManager.abandonAudioFocus(audioFocusListener)
        }
    }

    private companion object {
        const val LANGUAGE_TAG = "en-IN"
        const val ENGLISH_LANGUAGE = "en"
        const val INDIA_COUNTRY = "IN"
        const val UK_COUNTRY = "GB"
        const val US_COUNTRY = "US"
        const val MAX_RESULTS = 3
        const val UTTERANCE_ID = "weather_reply"
        val INDIA_ENGLISH: Locale = Locale.forLanguageTag(LANGUAGE_TAG)
    }
}

/**
 * Observable state for the voice sheet.
 */
data class VoiceUiState(
    val isListening: Boolean = false,
    val isProcessing: Boolean = false,
    val transcript: String = "",
    val reply: String? = null,
    val error: String? = null,
    val isSpeaking: Boolean = false
) {
    val isActive: Boolean
        get() = isListening || isProcessing || reply != null || error != null
}

/**
 * One-shot signals that must not be replayed when the UI recomposes.
 */
sealed interface VoiceEvent {
    data class NavigateToState(val stateName: String) : VoiceEvent
}
