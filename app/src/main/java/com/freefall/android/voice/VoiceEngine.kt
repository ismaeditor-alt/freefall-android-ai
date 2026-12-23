package com.freefall.android.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import com.freefall.android.data.model.AssistantLanguage
import com.freefall.android.data.model.VoiceUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale

/**
 * Bidirectional Malay (ms-MY) & English (en-US) Voice Engine.
 * Supports:
 * - Push-to-Talk (reliable on all Android & Samsung One UI devices)
 * - "Hey Jarvis" wake-word listening loop (with automatic fallback to Push-to-Talk)
 * - Continuous conversation mode
 * - Real-time RMS dB amplitude stream for live voice orb animation
 * - Bahasa Melayu / English Text-to-Speech responses
 */
class VoiceEngine(
    private val context: Context,
    private val onCommandRecognized: (String) -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var currentLanguage: AssistantLanguage = AssistantLanguage.MALAY
    private var wakeWordMode = false
    private var continuousMode = false

    private val _voiceState = MutableStateFlow(VoiceUiState())
    val voiceState: StateFlow<VoiceUiState> = _voiceState.asStateFlow()

    init {
        initTts()
    }

    private fun initTts() {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsReady = true
                applyTtsLanguage(currentLanguage)
            }
        }
    }

    fun setLanguage(language: AssistantLanguage) {
        currentLanguage = language
        if (ttsReady) {
            applyTtsLanguage(language)
        }
    }

    private fun applyTtsLanguage(language: AssistantLanguage) {
        val locale = Locale.forLanguageTag(language.bcp47)
        val result = tts?.setLanguage(locale)
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            tts?.setLanguage(Locale.US)
        }
    }

    fun setModes(wakeWord: Boolean, continuous: Boolean) {
        wakeWordMode = wakeWord
        continuousMode = continuous
        _voiceState.update {
            it.copy(
                wakeWordActive = wakeWord,
                continuousConversation = continuous
            )
        }
    }

    fun startListening(language: AssistantLanguage = currentLanguage) {
        currentLanguage = language
        mainHandler.post {
            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                _voiceState.update {
                    it.copy(
                        isListening = false,
                        errorMessage = "SpeechRecognizer tidak tersedia pada peranti ini. Gunakan input teks atau pasang Google Speech Services."
                    )
                }
                return@post
            }

            stopTts()
            destroyRecognizer()

            val recognizer = SpeechRecognizer.createSpeechRecognizer(context.applicationContext)
            speechRecognizer = recognizer
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _voiceState.update {
                        it.copy(isListening = true, errorMessage = null, partialTranscript = "")
                    }
                }

                override fun onBeginningOfSpeech() {}

                override fun onRmsChanged(rmsdB: Float) {
                    _voiceState.update { it.copy(amplitudeDb = rmsdB.coerceIn(0f, 12f)) }
                }

                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {
                    _voiceState.update { it.copy(isListening = false, amplitudeDb = 0f) }
                }

                override fun onError(error: Int) {
                    val msg = when (error) {
                        SpeechRecognizer.ERROR_AUDIO -> "Ralat audio mikrofon"
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Kebenaran mikrofon diperlukan"
                        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Ralat rangkaian pengecaman suara"
                        SpeechRecognizer.ERROR_NO_MATCH -> "Tiada suara dikesan — tekan mikrofon untuk cuba lagi"
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Tamat masa mendengar"
                        else -> "Pengecaman suara berhenti (kod $error)"
                    }
                    _voiceState.update {
                        it.copy(isListening = false, amplitudeDb = 0f, errorMessage = msg)
                    }
                    if (wakeWordMode && error == SpeechRecognizer.ERROR_NO_MATCH) {
                        mainHandler.postDelayed({ if (wakeWordMode) startListening(currentLanguage) }, 1200L)
                    }
                }

                override fun onResults(results: Bundle?) {
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val transcript = matches?.firstOrNull()?.trim().orEmpty()
                    _voiceState.update {
                        it.copy(
                            isListening = false,
                            amplitudeDb = 0f,
                            partialTranscript = "",
                            lastTranscript = transcript
                        )
                    }
                    if (transcript.isNotBlank()) {
                        handleTranscript(transcript)
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        .orEmpty()
                    if (partial.isNotBlank()) {
                        _voiceState.update { it.copy(partialTranscript = partial) }
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, language.bcp47)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, language.bcp47)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            }
            recognizer.startListening(intent)
        }
    }

    private fun handleTranscript(transcript: String) {
        if (wakeWordMode) {
            val lower = transcript.lowercase()
            val wakeTriggers = listOf("hey jarvis", "hai jarvis", "jarvis")
            val matched = wakeTriggers.firstOrNull { lower.contains(it) }
            if (matched != null) {
                val command = transcript.replace(Regex("(?i)hey\\s+jarvis|hai\\s+jarvis|jarvis"), "").trim()
                if (command.isNotBlank()) {
                    onCommandRecognized(command)
                } else {
                    speak(
                        if (currentLanguage == AssistantLanguage.MALAY) "Ya, saya mendengar. Apa arahan anda?"
                        else "Yes, I am listening. What is your command?"
                    )
                }
            }
            if (wakeWordMode || continuousMode) {
                mainHandler.postDelayed({ if (wakeWordMode || continuousMode) startListening(currentLanguage) }, 1600L)
            }
        } else {
            onCommandRecognized(transcript)
            if (continuousMode) {
                mainHandler.postDelayed({ if (continuousMode) startListening(currentLanguage) }, 2200L)
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            wakeWordMode = false
            continuousMode = false
            runCatching { speechRecognizer?.stopListening() }
            runCatching { speechRecognizer?.cancel() }
            _voiceState.update {
                it.copy(
                    isListening = false,
                    wakeWordActive = false,
                    amplitudeDb = 0f
                )
            }
        }
    }

    fun speak(text: String) {
        if (!ttsReady || text.isBlank()) return
        mainHandler.post {
            applyTtsLanguage(currentLanguage)
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "jarvis_${System.currentTimeMillis()}")
        }
    }

    fun stopTts() {
        mainHandler.post {
            tts?.stop()
        }
    }

    private fun destroyRecognizer() {
        runCatching { speechRecognizer?.destroy() }
        speechRecognizer = null
    }

    fun release() {
        stopListening()
        stopTts()
        mainHandler.post {
            destroyRecognizer()
            tts?.shutdown()
            tts = null
        }
    }
}
