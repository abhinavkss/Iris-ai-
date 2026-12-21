package com.example.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import com.example.data.AssistantLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

private const val TAG = "SpeechRecManager"

class SpeechRecognitionManager(
    private val context: Context,
    private val onFinalResult: (String) -> Unit,
    private val onErrorMessage: (String) -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var shouldLoopWakeWord = false
    private var isWakeWordPass = false
    private var activeLanguage: AssistantLanguage = AssistantLanguage.AUTO

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _partialText = MutableStateFlow("")
    val partialText: StateFlow<String> = _partialText.asStateFlow()

    private val _rmsLevel = MutableStateFlow(0f)
    val rmsLevel: StateFlow<Float> = _rmsLevel.asStateFlow()

    private val _isWakeArmed = MutableStateFlow(false)
    val isWakeArmed: StateFlow<Boolean> = _isWakeArmed.asStateFlow()

    private val _isAvailable = MutableStateFlow(SpeechRecognizer.isRecognitionAvailable(context))
    val isAvailable: StateFlow<Boolean> = _isAvailable.asStateFlow()

    private val wakeKeywords = listOf(
        "hey iris", "ok iris", "hello iris", "iris",
        "हे आइरिस", "आइरिस", "ഹേ ഐറിസ്", "ഐറിസ്"
    )

    private fun ensureRecognizer(): SpeechRecognizer? {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            _isAvailable.value = false
            return null
        }
        _isAvailable.value = true
        if (recognizer == null) {
            recognizer = SpeechRecognizer.createSpeechRecognizer(context.applicationContext).apply {
                setRecognitionListener(listener)
            }
        }
        return recognizer
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            _isListening.value = true
            _rmsLevel.value = 0.08f
        }

        override fun onBeginningOfSpeech() {
            _isListening.value = true
        }

        override fun onRmsChanged(rmsdB: Float) {
            // Normalize typical speech dB (-2..10) into smooth 0f..1f range
            val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
            _rmsLevel.value = normalized
        }

        override fun onBufferReceived(buffer: ByteArray?) = Unit

        override fun onEndOfSpeech() {
            _rmsLevel.value = 0f
            _isListening.value = false
        }

        override fun onError(error: Int) {
            _isListening.value = false
            _rmsLevel.value = 0f
            _partialText.value = ""

            val message = when (error) {
                SpeechRecognizer.ERROR_AUDIO -> "Audio recording error."
                SpeechRecognizer.ERROR_CLIENT -> "Speech client cancelled."
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required."
                SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network error during speech recognition."
                SpeechRecognizer.ERROR_NO_MATCH -> "Didn't catch that. Please try again."
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Speech recognizer is busy."
                SpeechRecognizer.ERROR_SERVER -> "Speech recognition server error."
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech detected."
                else -> "Speech recognition error ($error)."
            }

            if (shouldLoopWakeWord && isWakeWordPass &&
                error != SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS &&
                error != SpeechRecognizer.ERROR_AUDIO
            ) {
                scheduleWakeRestart(delayMs = if (error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY) 1200L else 550L)
            } else {
                if (error != SpeechRecognizer.ERROR_CLIENT && error != SpeechRecognizer.ERROR_NO_MATCH) {
                    onErrorMessage(message)
                } else if (error == SpeechRecognizer.ERROR_NO_MATCH) {
                    onErrorMessage(message)
                }
                isWakeWordPass = false
            }
        }

        override fun onResults(results: Bundle?) {
            _isListening.value = false
            _rmsLevel.value = 0f
            val spoken = results
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            _partialText.value = ""

            if (spoken.isBlank()) {
                if (shouldLoopWakeWord && isWakeWordPass) scheduleWakeRestart(550L)
                return
            }

            if (isWakeWordPass) {
                val lower = spoken.lowercase(Locale.ROOT)
                val matchedKeyword = wakeKeywords.firstOrNull { lower.contains(it) }
                if (matchedKeyword != null) {
                    val idx = lower.indexOf(matchedKeyword)
                    val remainder = spoken.substring((idx + matchedKeyword.length).coerceAtMost(spoken.length))
                        .trim(' ', ',', '.', '?', '!')
                    isWakeWordPass = false
                    if (remainder.isNotBlank()) {
                        onFinalResult(remainder)
                    } else {
                        // Wake phrase heard alone -> start active command capture
                        mainHandler.postDelayed({ startSingleCommand(activeLanguage) }, 250L)
                    }
                } else if (shouldLoopWakeWord) {
                    scheduleWakeRestart(500L)
                }
            } else {
                onFinalResult(spoken)
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val partial = partialResults
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                .orEmpty()
            _partialText.value = partial
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }

    private fun buildRecognizerIntent(language: AssistantLanguage): Intent {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, language.bcp47)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, language.bcp47)
        }
        return intent
    }

    fun startSingleCommand(language: AssistantLanguage) {
        activeLanguage = language
        isWakeWordPass = false
        mainHandler.post {
            try {
                val rec = ensureRecognizer()
                if (rec == null) {
                    onErrorMessage("Speech recognition is not available on this device.")
                    return@post
                }
                rec.cancel()
                rec.startListening(buildRecognizerIntent(language))
                _isListening.value = true
                _partialText.value = ""
            } catch (e: Exception) {
                Log.e(TAG, "Failed to start listening", e)
                _isListening.value = false
                onErrorMessage("Could not access microphone recognition.")
            }
        }
    }

    fun setWakeWordEnabled(enabled: Boolean, language: AssistantLanguage) {
        activeLanguage = language
        shouldLoopWakeWord = enabled
        _isWakeArmed.value = enabled
        if (enabled) {
            scheduleWakeRestart(300L)
        } else {
            isWakeWordPass = false
            stop()
        }
    }

    fun resumeWakeWordIfArmed(language: AssistantLanguage) {
        activeLanguage = language
        if (shouldLoopWakeWord && !_isListening.value) {
            scheduleWakeRestart(400L)
        }
    }

    private fun scheduleWakeRestart(delayMs: Long) {
        mainHandler.removeCallbacks(wakeRestartRunnable)
        mainHandler.postDelayed(wakeRestartRunnable, delayMs)
    }

    private val wakeRestartRunnable = Runnable {
        if (!shouldLoopWakeWord) return@Runnable
        try {
            val rec = ensureRecognizer() ?: return@Runnable
            isWakeWordPass = true
            rec.cancel()
            rec.startListening(buildRecognizerIntent(activeLanguage))
        } catch (e: Exception) {
            Log.w(TAG, "Wake loop restart failed", e)
        }
    }

    fun stop() {
        mainHandler.removeCallbacks(wakeRestartRunnable)
        mainHandler.post {
            try {
                recognizer?.cancel()
            } catch (e: Exception) {
                Log.w(TAG, "Error stopping recognizer", e)
            }
            _isListening.value = false
            _rmsLevel.value = 0f
            _partialText.value = ""
        }
    }

    fun destroy() {
        shouldLoopWakeWord = false
        _isWakeArmed.value = false
        mainHandler.removeCallbacksAndMessages(null)
        mainHandler.post {
            try {
                recognizer?.destroy()
            } catch (e: Exception) {
                Log.w(TAG, "Error destroying recognizer", e)
            } finally {
                recognizer = null
                _isListening.value = false
                _rmsLevel.value = 0f
            }
        }
    }
}
