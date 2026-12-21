package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.irisDataStore: DataStore<Preferences> by preferencesDataStore(name = "iris_settings")

enum class AssistantLanguage(val code: String, val label: String, val nativeLabel: String, val bcp47: String) {
    AUTO("auto", "Auto Detect", "English · हिन्दी · മലയാളം", "en-IN"),
    ENGLISH("en", "English", "English", "en-US"),
    HINDI("hi", "Hindi", "हिन्दी", "hi-IN"),
    MALAYALAM("ml", "Malayalam", "മലയാളം", "ml-IN");

    companion object {
        fun fromCode(code: String?): AssistantLanguage =
            entries.firstOrNull { it.code == code } ?: AUTO
    }
}

enum class GeminiModelOption(val modelId: String, val title: String, val description: String) {
    HYDROGEN("gemini-4-hydrogen", "Gemini 4 Hydrogen", "Balanced intelligence & speed (LOW thinking)"),
    FLASH_LITE("gemini-3.5-flash-lite", "Gemini 3.5 Flash-Lite", "Ultra-fast responses (MINIMAL thinking)");

    companion object {
        fun fromId(id: String?): GeminiModelOption =
            entries.firstOrNull { it.modelId == id } ?: HYDROGEN
    }
}

data class IrisSettings(
    val userName: String = "",
    val language: AssistantLanguage = AssistantLanguage.AUTO,
    val preferredModel: GeminiModelOption = GeminiModelOption.HYDROGEN,
    val autoSpeak: Boolean = true,
    val speechRate: Float = 1.0f,
    val speechPitch: Float = 1.08f,
    val wakeWordActiveMode: Boolean = false,
    val privateModeNoHistory: Boolean = false,
    val hologramScanlines: Boolean = true,
    val defaultWeatherCity: String = "Kochi"
)

class SettingsRepository(private val context: Context) {
    private object Keys {
        val USER_NAME = stringPreferencesKey("user_name")
        val LANGUAGE = stringPreferencesKey("language")
        val MODEL = stringPreferencesKey("preferred_model")
        val AUTO_SPEAK = booleanPreferencesKey("auto_speak")
        val SPEECH_RATE = floatPreferencesKey("speech_rate")
        val SPEECH_PITCH = floatPreferencesKey("speech_pitch")
        val WAKE_WORD = booleanPreferencesKey("wake_word_active_mode")
        val PRIVATE_MODE = booleanPreferencesKey("private_mode_no_history")
        val SCANLINES = booleanPreferencesKey("hologram_scanlines")
        val WEATHER_CITY = stringPreferencesKey("default_weather_city")
    }

    val settings: Flow<IrisSettings> = context.irisDataStore.data.map { prefs ->
        IrisSettings(
            userName = prefs[Keys.USER_NAME].orEmpty(),
            language = AssistantLanguage.fromCode(prefs[Keys.LANGUAGE]),
            preferredModel = GeminiModelOption.fromId(prefs[Keys.MODEL]),
            autoSpeak = prefs[Keys.AUTO_SPEAK] ?: true,
            speechRate = (prefs[Keys.SPEECH_RATE] ?: 1.0f).coerceIn(0.6f, 1.6f),
            speechPitch = (prefs[Keys.SPEECH_PITCH] ?: 1.08f).coerceIn(0.7f, 1.4f),
            wakeWordActiveMode = prefs[Keys.WAKE_WORD] ?: false,
            privateModeNoHistory = prefs[Keys.PRIVATE_MODE] ?: false,
            hologramScanlines = prefs[Keys.SCANLINES] ?: true,
            defaultWeatherCity = prefs[Keys.WEATHER_CITY]?.ifBlank { "Kochi" } ?: "Kochi"
        )
    }

    suspend fun setUserName(name: String) {
        context.irisDataStore.edit { it[Keys.USER_NAME] = name.trim() }
    }

    suspend fun setLanguage(language: AssistantLanguage) {
        context.irisDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setPreferredModel(model: GeminiModelOption) {
        context.irisDataStore.edit { it[Keys.MODEL] = model.modelId }
    }

    suspend fun setAutoSpeak(enabled: Boolean) {
        context.irisDataStore.edit { it[Keys.AUTO_SPEAK] = enabled }
    }

    suspend fun setSpeechRate(rate: Float) {
        context.irisDataStore.edit { it[Keys.SPEECH_RATE] = rate.coerceIn(0.6f, 1.6f) }
    }

    suspend fun setSpeechPitch(pitch: Float) {
        context.irisDataStore.edit { it[Keys.SPEECH_PITCH] = pitch.coerceIn(0.7f, 1.4f) }
    }

    suspend fun setWakeWordActiveMode(enabled: Boolean) {
        context.irisDataStore.edit { it[Keys.WAKE_WORD] = enabled }
    }

    suspend fun setPrivateModeNoHistory(enabled: Boolean) {
        context.irisDataStore.edit { it[Keys.PRIVATE_MODE] = enabled }
    }

    suspend fun setHologramScanlines(enabled: Boolean) {
        context.irisDataStore.edit { it[Keys.SCANLINES] = enabled }
    }

    suspend fun setDefaultWeatherCity(city: String) {
        context.irisDataStore.edit { it[Keys.WEATHER_CITY] = city.trim().ifBlank { "Kochi" } }
    }
}
