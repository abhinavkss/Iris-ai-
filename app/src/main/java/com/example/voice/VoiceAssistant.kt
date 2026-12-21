package com.example.voice

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Log
import com.example.data.AssistantLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

private const val TAG = "VoiceAssistant"

class VoiceAssistant(context: Context) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = TextToSpeech(context.applicationContext, this)
    private var isInitialized = false

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _activeVoiceLabel = MutableStateFlow("Initializing...")
    val activeVoiceLabel: StateFlow<String> = _activeVoiceLabel.asStateFlow()

    private val _ttsReady = MutableStateFlow(false)
    val ttsReady: StateFlow<Boolean> = _ttsReady.asStateFlow()

    private var speechRate = 1.0f
    private var speechPitch = 1.08f
    private var onSpeechFinishedCallback: (() -> Unit)? = null

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            isInitialized = true
            _ttsReady.value = true
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    _isSpeaking.value = true
                }

                override fun onDone(utteranceId: String?) {
                    _isSpeaking.value = false
                    onSpeechFinishedCallback?.invoke()
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    _isSpeaking.value = false
                    onSpeechFinishedCallback?.invoke()
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    _isSpeaking.value = false
                    onSpeechFinishedCallback?.invoke()
                }
            })
            applyBestFemaleVoice(Locale("en", "IN"))
        } else {
            Log.e(TAG, "TextToSpeech initialization failed with status: $status")
            _activeVoiceLabel.value = "TTS Unavailable"
            _ttsReady.value = false
        }
    }

    fun updateVoiceTuning(rate: Float, pitch: Float) {
        speechRate = rate.coerceIn(0.6f, 1.6f)
        speechPitch = pitch.coerceIn(0.7f, 1.4f)
        tts?.setSpeechRate(speechRate)
        tts?.setPitch(speechPitch)
    }

    fun setOnSpeechFinished(callback: (() -> Unit)?) {
        onSpeechFinishedCallback = callback
    }

    fun detectLanguageFromText(text: String, fallback: AssistantLanguage): String {
        val hasMalayalam = text.any { it in '\u0D00'..'\u0D7F' }
        if (hasMalayalam) return "ml"
        val hasDevanagari = text.any { it in '\u0900'..'\u097F' }
        if (hasDevanagari) return "hi"
        return when (fallback) {
            AssistantLanguage.HINDI -> "hi"
            AssistantLanguage.MALAYALAM -> "ml"
            else -> "en"
        }
    }

    fun speak(text: String, preferredLanguage: AssistantLanguage = AssistantLanguage.AUTO) {
        if (!isInitialized || text.isBlank()) return
        val cleanText = sanitizeForSpeech(text)
        if (cleanText.isBlank()) return

        val langCode = detectLanguageFromText(cleanText, preferredLanguage)
        val targetLocale = when (langCode) {
            "hi" -> Locale("hi", "IN")
            "ml" -> Locale("ml", "IN")
            else -> Locale("en", "IN")
        }

        applyBestFemaleVoice(targetLocale)
        tts?.setSpeechRate(speechRate)
        tts?.setPitch(speechPitch)

        val utteranceId = UUID.randomUUID().toString()
        tts?.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
    }

    fun stop() {
        tts?.stop()
        _isSpeaking.value = false
    }

    fun shutdown() {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (e: Exception) {
            Log.w(TAG, "Error shutting down TTS", e)
        } finally {
            tts = null
            isInitialized = false
            _isSpeaking.value = false
        }
    }

    private fun applyBestFemaleVoice(targetLocale: Locale) {
        val engine = tts ?: return
        val availableVoices = try {
            engine.voices?.toList().orEmpty()
        } catch (e: Exception) {
            emptyList()
        }

        val femaleHints = listOf("female", "woman", "samantha", "karen", "moira", "veena", "lekha", "heera", "raveena", "aditi", "-i", "-c", "-s", "ene", "eng", "hia", "mla", "network")

        val localeVoices = availableVoices.filter { voice ->
            voice.locale.language.equals(targetLocale.language, ignoreCase = true)
        }

        val chosenVoice: Voice? = localeVoices
            .sortedByDescending { voice ->
                var score = 0
                val name = voice.name.lowercase(Locale.ROOT)
                if (voice.locale.country.equals(targetLocale.country, ignoreCase = true)) score += 30
                if (femaleHints.any { it in name }) score += 20
                if (voice.quality >= Voice.QUALITY_HIGH) score += 15
                if (!voice.isNetworkConnectionRequired) score += 10
                if (name.contains("male") && !name.contains("female")) score -= 40
                score
            }
            .firstOrNull()

        if (chosenVoice != null) {
            engine.voice = chosenVoice
            _activeVoiceLabel.value = "${targetLocale.displayLanguage} (${chosenVoice.locale.country})"
        } else {
            val result = engine.setLanguage(targetLocale)
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                engine.setLanguage(Locale.US)
                _activeVoiceLabel.value = "English (US Fallback)"
            } else {
                _activeVoiceLabel.value = targetLocale.displayLanguage
            }
        }
    }

    private fun sanitizeForSpeech(raw: String): String {
        return raw
            .replace(Regex("```[\\s\\S]*?```"), " Code block displayed on screen. ")
            .replace(Regex("`([^`]*)`"), "$1")
            .replace(Regex("[*_~#>]"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(1500)
    }
}
