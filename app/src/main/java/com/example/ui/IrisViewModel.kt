package com.example.ui

import android.app.Application
import android.content.Context
import android.location.LocationManager
import android.util.Log
import android.view.KeyEvent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.GeminiClient
import com.example.data.AssistantLanguage
import com.example.data.ChatMemoryRepository
import com.example.data.ChatMessageEntity
import com.example.data.CustomCommandEntity
import com.example.data.GeminiModelOption
import com.example.data.IrisDatabase
import com.example.data.IrisSettings
import com.example.data.MemoryFactEntity
import com.example.data.NoteEntity
import com.example.data.ReminderEntity
import com.example.data.SettingsRepository
import com.example.system.BatteryTelemetry
import com.example.system.DeviceTelemetry
import com.example.system.InstalledAppInfo
import com.example.system.PhoneActions
import com.example.system.WeatherSnapshot
import com.example.voice.SpeechRecognitionManager
import com.example.voice.VoiceAssistant
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.DecimalFormat
import java.util.Locale

private const val TAG = "IrisViewModel"

enum class AssistantPhase {
    STANDBY,
    WAKE_ARMED,
    LISTENING,
    THINKING,
    SPEAKING,
    ERROR
}

enum class AppScreen {
    CORE,
    CHAT,
    HUB,
    SETTINGS
}

sealed interface PendingConfirmation {
    data class Call(val phoneNumber: String, val displayName: String) : PendingConfirmation
    data class Sms(val phoneNumber: String, val messageBody: String) : PendingConfirmation
}

sealed interface WeatherUiState {
    data object Idle : WeatherUiState
    data object Loading : WeatherUiState
    data class Ready(val snapshot: WeatherSnapshot) : WeatherUiState
    data class Error(val message: String) : WeatherUiState
}

class IrisViewModel(application: Application) : AndroidViewModel(application) {

    private val db = IrisDatabase.getInstance(application)
    val memoryRepository = ChatMemoryRepository(db)
    private val settingsRepository = SettingsRepository(application)
    private val geminiClient = GeminiClient()
    val phoneActions = PhoneActions(application)
    private val voiceAssistant = VoiceAssistant(application)

    val speechManager = SpeechRecognitionManager(
        context = application,
        onFinalResult = { spokenText ->
            submitPrompt(spokenText)
        },
        onErrorMessage = { error ->
            _lastError.value = error
            _events.tryEmit(error)
            if (_phase.value == AssistantPhase.LISTENING) {
                _phase.value = if (settings.value.wakeWordActiveMode) AssistantPhase.WAKE_ARMED else AssistantPhase.STANDBY
            }
        }
    )

    val settings: StateFlow<IrisSettings> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, IrisSettings())

    val messages: StateFlow<List<ChatMessageEntity>> = memoryRepository.messages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val memoryFacts: StateFlow<List<MemoryFactEntity>> = memoryRepository.memoryFacts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notes: StateFlow<List<NoteEntity>> = memoryRepository.notes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reminders: StateFlow<List<ReminderEntity>> = memoryRepository.reminders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customCommands: StateFlow<List<CustomCommandEntity>> = memoryRepository.customCommands
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _currentScreen = MutableStateFlow(AppScreen.CORE)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private val _phase = MutableStateFlow(AssistantPhase.STANDBY)
    val phase: StateFlow<AssistantPhase> = _phase.asStateFlow()

    private val _streamingReply = MutableStateFlow("")
    val streamingReply: StateFlow<String> = _streamingReply.asStateFlow()

    private val _lastAssistantReply = MutableStateFlow("Good to see you. How can I assist?")
    val lastAssistantReply: StateFlow<String> = _lastAssistantReply.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError.asStateFlow()

    private val _battery = MutableStateFlow(phoneActions.getBatteryTelemetry())
    val battery: StateFlow<BatteryTelemetry> = _battery.asStateFlow()

    private val _device = MutableStateFlow(phoneActions.getDeviceTelemetry())
    val device: StateFlow<DeviceTelemetry> = _device.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

    private val _weatherState = MutableStateFlow<WeatherUiState>(WeatherUiState.Idle)
    val weatherState: StateFlow<WeatherUiState> = _weatherState.asStateFlow()

    private val _calcExpression = MutableStateFlow("")
    val calcExpression: StateFlow<String> = _calcExpression.asStateFlow()

    private val _calcResult = MutableStateFlow<String?>(null)
    val calcResult: StateFlow<String?> = _calcResult.asStateFlow()

    private val _translationResult = MutableStateFlow<String?>(null)
    val translationResult: StateFlow<String?> = _translationResult.asStateFlow()

    private val _isTranslating = MutableStateFlow(false)
    val isTranslating: StateFlow<Boolean> = _isTranslating.asStateFlow()

    private val _pendingConfirmation = MutableStateFlow<PendingConfirmation?>(null)
    val pendingConfirmation: StateFlow<PendingConfirmation?> = _pendingConfirmation.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    val isSpeaking: StateFlow<Boolean> = voiceAssistant.isSpeaking
    val activeVoiceLabel: StateFlow<String> = voiceAssistant.activeVoiceLabel
    val isListening: StateFlow<Boolean> = speechManager.isListening
    val partialTranscript: StateFlow<String> = speechManager.partialText
    val rmsLevel: StateFlow<Float> = speechManager.rmsLevel
    val isWakeArmed: StateFlow<Boolean> = speechManager.isWakeArmed

    init {
        voiceAssistant.setOnSpeechFinished {
            if (_phase.value == AssistantPhase.SPEAKING) {
                _phase.value = if (settings.value.wakeWordActiveMode) AssistantPhase.WAKE_ARMED else AssistantPhase.STANDBY
                speechManager.resumeWakeWordIfArmed(settings.value.language)
            }
        }

        viewModelScope.launch {
            settings.collect { current ->
                voiceAssistant.updateVoiceTuning(current.speechRate, current.speechPitch)
            }
        }

        viewModelScope.launch {
            voiceAssistant.isSpeaking.collect { speaking ->
                if (speaking) {
                    _phase.value = AssistantPhase.SPEAKING
                } else if (_phase.value == AssistantPhase.SPEAKING) {
                    _phase.value = if (settings.value.wakeWordActiveMode) AssistantPhase.WAKE_ARMED else AssistantPhase.STANDBY
                }
            }
        }

        viewModelScope.launch {
            speechManager.isListening.collect { listening ->
                if (listening) {
                    _phase.value = AssistantPhase.LISTENING
                } else if (_phase.value == AssistantPhase.LISTENING) {
                    _phase.value = if (settings.value.wakeWordActiveMode) AssistantPhase.WAKE_ARMED else AssistantPhase.STANDBY
                }
            }
        }

        refreshTelemetry()
        refreshInstalledApps()
        fetchWeather(settings.value.defaultWeatherCity)

        // Periodic live battery refresh while app is alive
        viewModelScope.launch {
            while (true) {
                delay(30_000L)
                refreshTelemetry()
            }
        }
    }

    fun navigateTo(screen: AppScreen) {
        _currentScreen.value = screen
    }

    fun refreshTelemetry() {
        _battery.value = phoneActions.getBatteryTelemetry()
        _device.value = phoneActions.getDeviceTelemetry()
    }

    fun refreshInstalledApps() {
        viewModelScope.launch {
            _installedApps.value = phoneActions.getInstalledLaunchableApps()
        }
    }

    fun startVoiceListening() {
        _lastError.value = null
        voiceAssistant.stop()
        speechManager.startSingleCommand(settings.value.language)
    }

    fun stopVoiceOrSpeech() {
        speechManager.stop()
        voiceAssistant.stop()
        _phase.value = if (settings.value.wakeWordActiveMode) AssistantPhase.WAKE_ARMED else AssistantPhase.STANDBY
    }

    fun onMicPermissionGranted(autoStartWake: Boolean = false) {
        if (autoStartWake) {
            toggleWakeWord(true)
        } else {
            startVoiceListening()
        }
    }

    fun onMicPermissionDenied() {
        _events.tryEmit("Microphone permission is needed for voice commands.")
        viewModelScope.launch { settingsRepository.setWakeWordActiveMode(false) }
    }

    fun toggleWakeWord(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setWakeWordActiveMode(enabled)
            speechManager.setWakeWordEnabled(enabled, settings.value.language)
            _phase.value = if (enabled) AssistantPhase.WAKE_ARMED else AssistantPhase.STANDBY
            _events.tryEmit(
                if (enabled) "Wake mode armed while IRIS is open (say \"Hey IRIS\")."
                else "Wake mode turned off."
            )
        }
    }

    fun speakText(text: String) {
        voiceAssistant.speak(text, settings.value.language)
    }

    fun testFemaleVoice() {
        val sample = when (settings.value.language) {
            AssistantLanguage.HINDI -> "नमस्ते, मैं आइरिस हूँ। आपकी सहायता के लिए तैयार हूँ।"
            AssistantLanguage.MALAYALAM -> "നമസ്കാരം, ഞാൻ ഐറിസ് ആണ്. നിങ്ങളെ സഹായിക്കാൻ തയ്യാറാണ്."
            else -> "Hello, I am IRIS, your personal AI assistant. All holographic systems are online."
        }
        voiceAssistant.speak(sample, settings.value.language)
    }

    fun dismissConfirmation() {
        _pendingConfirmation.value = null
    }

    fun confirmPendingAction() {
        when (val pending = _pendingConfirmation.value) {
            is PendingConfirmation.Call -> {
                val ok = phoneActions.openDialerWithConfirmation(pending.phoneNumber)
                val msg = if (ok) "Opening dialer for ${pending.displayName} (${pending.phoneNumber})."
                else "Unable to launch phone dialer."
                _events.tryEmit(msg)
            }
            is PendingConfirmation.Sms -> {
                val ok = phoneActions.openSmsComposerWithConfirmation(pending.phoneNumber, pending.messageBody)
                val msg = if (ok) "Opening message composer for ${pending.phoneNumber}."
                else "Unable to launch messaging app."
                _events.tryEmit(msg)
            }
            null -> Unit
        }
        _pendingConfirmation.value = null
    }

    fun requestCallConfirmation(number: String, displayName: String = number) {
        val digits = number.filter { it.isDigit() || it == '+' }
        if (digits.isBlank()) {
            _events.tryEmit("Please enter a valid phone number.")
            return
        }
        _pendingConfirmation.value = PendingConfirmation.Call(digits, displayName)
    }

    fun requestSmsConfirmation(number: String, message: String) {
        val digits = number.filter { it.isDigit() || it == '+' }
        if (digits.isBlank() || message.isBlank()) {
            _events.tryEmit("Enter both a recipient number and message.")
            return
        }
        _pendingConfirmation.value = PendingConfirmation.Sms(digits, message)
    }

    fun submitPrompt(rawInput: String) {
        val input = rawInput.trim()
        if (input.isBlank()) return
        _lastError.value = null
        speechManager.stop()
        voiceAssistant.stop()

        viewModelScope.launch {
            val langCode = voiceAssistant.detectLanguageFromText(input, settings.value.language)
            if (!settings.value.privateModeNoHistory) {
                memoryRepository.addMessage(role = "user", content = input, language = langCode)
            }

            // 1. Check custom voice commands first
            val customHandled = tryExecuteCustomCommand(input)
            if (customHandled != null) {
                respondWithLocalAction(customHandled.first, customHandled.second, langCode)
                return@launch
            }

            // 2. Check instant local Android phone controls & smart features
            val localAction = tryHandleBuiltInCommand(input)
            if (localAction != null) {
                respondWithLocalAction(localAction.first, localAction.second, langCode)
                return@launch
            }

            // 3. Otherwise route to Gemini AI brain with conversation history + personal memory
            _phase.value = AssistantPhase.THINKING
            _streamingReply.value = ""
            try {
                val history = if (!settings.value.privateModeNoHistory) {
                    memoryRepository.getRecentConversation(limit = 16)
                } else emptyList()
                val facts = memoryRepository.getMemoryFactsSnapshot()

                val reply = geminiClient.streamChatReply(
                    prompt = input,
                    historyEntities = history,
                    memoryFacts = facts,
                    language = settings.value.language,
                    userName = settings.value.userName,
                    preferredModel = settings.value.preferredModel,
                    onPartialText = { partial ->
                        _streamingReply.value = partial
                        if (_phase.value == AssistantPhase.THINKING) {
                            _phase.value = AssistantPhase.SPEAKING
                        }
                    }
                )

                _streamingReply.value = ""
                if (reply.isNotBlank()) {
                    _lastAssistantReply.value = reply
                    val replyLang = voiceAssistant.detectLanguageFromText(reply, settings.value.language)
                    if (!settings.value.privateModeNoHistory) {
                        memoryRepository.addMessage(role = "model", content = reply, language = replyLang)
                    }
                    if (settings.value.autoSpeak) {
                        voiceAssistant.speak(reply, settings.value.language)
                    } else {
                        _phase.value = if (settings.value.wakeWordActiveMode) AssistantPhase.WAKE_ARMED else AssistantPhase.STANDBY
                    }
                } else {
                    _lastError.value = "IRIS received an empty response. Please try again."
                    _phase.value = AssistantPhase.ERROR
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini request timed out", e)
                val msg = "Connection timed out. Please check your network and retry."
                _streamingReply.value = ""
                _lastError.value = msg
                _phase.value = AssistantPhase.ERROR
                if (!settings.value.privateModeNoHistory) {
                    memoryRepository.addMessage(role = "system", content = msg)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini inference failed", e)
                val msg = e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Unable to reach Gemini right now."
                _streamingReply.value = ""
                _lastError.value = msg
                _phase.value = AssistantPhase.ERROR
                if (!settings.value.privateModeNoHistory) {
                    memoryRepository.addMessage(role = "system", content = msg)
                }
            }
        }
    }

    private suspend fun respondWithLocalAction(reply: String, actionBadge: String, langCode: String) {
        _lastAssistantReply.value = reply
        _streamingReply.value = ""
        if (!settings.value.privateModeNoHistory) {
            memoryRepository.addMessage(
                role = "model",
                content = reply,
                language = langCode,
                actionSummary = actionBadge
            )
        }
        if (settings.value.autoSpeak) {
            voiceAssistant.speak(reply, settings.value.language)
        } else {
            _phase.value = if (settings.value.wakeWordActiveMode) AssistantPhase.WAKE_ARMED else AssistantPhase.STANDBY
        }
    }

    private suspend fun tryExecuteCustomCommand(input: String): Pair<String, String>? {
        val lower = input.lowercase(Locale.ROOT)
        val commands = memoryRepository.getCustomCommandsSnapshot()
        val matched = commands.firstOrNull { lower.contains(it.triggerPhrase) } ?: return null
        return when (matched.actionType) {
            "OPEN_URL" -> {
                phoneActions.openUrl(matched.actionPayload)
                "Running custom command \"${matched.label}\" — opening ${matched.actionPayload}." to "CUSTOM: URL"
            }
            "YOUTUBE_SEARCH" -> {
                phoneActions.searchYouTube(matched.actionPayload)
                "Playing \"${matched.actionPayload}\" on YouTube." to "CUSTOM: YOUTUBE"
            }
            "APP_OPEN" -> {
                val app = phoneActions.launchAppByName(matched.actionPayload)
                if (app != null) "Launching ${app.label}." to "CUSTOM: APP"
                else "Couldn't find an installed app matching ${matched.actionPayload}." to "CUSTOM: APP"
            }
            "SYSTEM_SETTINGS" -> {
                phoneActions.openSystemSettings(matched.actionPayload)
                "Opening ${matched.actionPayload} settings." to "CUSTOM: SETTINGS"
            }
            else -> null
        }
    }

    private suspend fun tryHandleBuiltInCommand(input: String): Pair<String, String>? {
        val lower = input.lowercase(Locale.ROOT).trim()

        // Remember personal fact
        if (lower.startsWith("remember that ") || lower.startsWith("remember ") || lower.startsWith("save memory ")) {
            val fact = input.replace(Regex("^(remember that|remember|save memory)\\s+", RegexOption.IGNORE_CASE), "").trim()
            if (fact.length >= 3) {
                memoryRepository.addMemoryFact(fact, category = "Personal")
                return "Saved to your local memory: \"$fact\"." to "MEMORY SAVED"
            }
        }

        // Save note
        if (lower.startsWith("take a note ") || lower.startsWith("save note ") || lower.startsWith("note ")) {
            val body = input.replace(Regex("^(take a note|save note|note)\\s+", RegexOption.IGNORE_CASE), "").trim()
            if (body.isNotBlank()) {
                val title = body.split(" ").take(4).joinToString(" ").replaceFirstChar { it.uppercase() }
                memoryRepository.addNote(title = title, body = body)
                return "Note saved locally under \"$title\"." to "NOTE SAVED"
            }
        }

        // Reminders
        if (lower.startsWith("remind me to ") || lower.startsWith("add reminder ")) {
            val clean = input.replace(Regex("^(remind me to|add reminder)\\s+", RegexOption.IGNORE_CASE), "").trim()
            if (clean.isNotBlank()) {
                val parts = clean.split(Regex("\\s+(at|on|in)\\s+", RegexOption.IGNORE_CASE), limit = 2)
                val title = parts[0].trim()
                val due = if (parts.size > 1) parts[1].trim() else "Today"
                memoryRepository.addReminder(title = title, dueLabel = due)
                return "Reminder added: \"$title\" ($due)." to "REMINDER SET"
            }
        }

        // Battery info
        if (lower.contains("battery") && (lower.contains("status") || lower.contains("level") || lower.contains("percent") || lower.contains("how") || lower.contains("check") || lower == "battery")) {
            refreshTelemetry()
            val b = _battery.value
            return "Battery is at ${b.levelPercent}% (${b.statusLabel}). Temperature ${String.format(Locale.US, "%.1f", b.temperatureCelsius)}°C, health: ${b.healthLabel}." to "BATTERY: ${b.levelPercent}%"
        }

        // Device info
        if (lower.contains("device info") || lower.contains("phone info") || lower.contains("system specs") || lower.contains("ram status")) {
            refreshTelemetry()
            val d = _device.value
            return "${d.manufacturer} ${d.model}, Android ${d.androidVersion} (API ${d.sdkInt}). RAM ${String.format(Locale.US, "%.1f", d.ramUsedGb)}/${String.format(Locale.US, "%.1f", d.ramTotalGb)} GB, storage free ${String.format(Locale.US, "%.1f", d.storageFreeGb)} GB." to "DEVICE INFO"
        }

        // Date & Time
        if (lower.contains("what time") || lower.contains("current time") || lower.contains("date and time") || lower.contains("what date") || lower.contains("today's date")) {
            val now = phoneActions.getCurrentDateTimeLabel()
            return "It is $now." to "DATE & TIME"
        }

        // YouTube search / play
        if (lower.contains("youtube")) {
            val query = lower
                .replace(Regex("(play|search|open|find|watch|on youtube|in youtube|youtube|for|videos?)"), " ")
                .replace(Regex("\\s+"), " ")
                .trim()
            return if (query.length >= 2) {
                phoneActions.searchYouTube(query)
                "Searching and opening \"$query\" in YouTube." to "YOUTUBE SEARCH"
            } else {
                phoneActions.openYouTube()
                "Launching YouTube." to "YOUTUBE"
            }
        }

        // Web search
        if (lower.startsWith("search web for ") || lower.startsWith("google ") || lower.startsWith("search for ")) {
            val query = input.replace(Regex("^(search web for|google|search for)\\s+", RegexOption.IGNORE_CASE), "").trim()
            if (query.isNotBlank()) {
                phoneActions.webSearch(query)
                return "Searching the web for \"$query\"." to "WEB SEARCH"
            }
        }

        // Open website
        if (lower.startsWith("open website ") || (lower.startsWith("open ") && lower.contains("."))) {
            val target = input.replace(Regex("^open (website\\s+)?", RegexOption.IGNORE_CASE), "").trim()
            if (target.contains(".")) {
                phoneActions.openUrl(target)
                return "Opening $target." to "OPEN URL"
            }
        }

        // Settings
        if (lower.contains("open settings") || lower == "settings") {
            phoneActions.openSystemSettings("main")
            return "Opening Android Settings." to "SETTINGS"
        }
        if (lower.contains("wifi settings") || lower.contains("wi-fi settings")) {
            phoneActions.openSystemSettings("wifi")
            return "Opening Wi-Fi Settings." to "WI-FI SETTINGS"
        }
        if (lower.contains("bluetooth settings")) {
            phoneActions.openSystemSettings("bluetooth")
            return "Opening Bluetooth Settings." to "BLUETOOTH"
        }

        // Media playback controls
        if (lower.contains("pause music") || lower.contains("play music") || lower.contains("pause media") || lower.contains("resume music")) {
            phoneActions.sendMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
            return "Toggled media playback." to "MEDIA PLAY/PAUSE"
        }
        if (lower.contains("next track") || lower.contains("next song") || lower.contains("skip song")) {
            phoneActions.sendMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
            return "Skipping to the next track." to "MEDIA NEXT"
        }
        if (lower.contains("previous track") || lower.contains("previous song")) {
            phoneActions.sendMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
            return "Returning to the previous track." to "MEDIA PREV"
        }
        if (lower.contains("volume up") || lower.contains("increase volume")) {
            phoneActions.adjustMediaVolume(android.media.AudioManager.ADJUST_RAISE)
            return "Increased media volume." to "VOLUME UP"
        }
        if (lower.contains("volume down") || lower.contains("decrease volume") || lower.contains("lower volume")) {
            phoneActions.adjustMediaVolume(android.media.AudioManager.ADJUST_LOWER)
            return "Lowered media volume." to "VOLUME DOWN"
        }

        // Confirmed Call (ALWAYS asks user confirmation first!)
        if (lower.startsWith("call ")) {
            val numberCandidate = input.removePrefix("call ").removePrefix("Call ").trim()
            val digits = numberCandidate.filter { it.isDigit() || it == '+' }
            if (digits.length >= 3) {
                requestCallConfirmation(digits, numberCandidate)
                return "Please confirm in the dialog before I open the dialer for $digits." to "CONFIRM CALL"
            }
        }

        // Confirmed SMS (ALWAYS asks user confirmation first!)
        if (lower.startsWith("send message to ") || lower.startsWith("text ")) {
            val rest = input.replace(Regex("^(send message to|text)\\s+", RegexOption.IGNORE_CASE), "").trim()
            val parts = rest.split(Regex("\\s+(saying|message|body)\\s+", RegexOption.IGNORE_CASE), limit = 2)
            val targetDigits = parts[0].filter { it.isDigit() || it == '+' }
            if (targetDigits.length >= 3 && parts.size == 2) {
                requestSmsConfirmation(targetDigits, parts[1].trim())
                return "Please review and confirm the message to $targetDigits before opening SMS." to "CONFIRM SMS"
            }
        }

        // Weather query
        if (lower.contains("weather")) {
            val city = lower
                .replace(Regex("(what's|whats|is|the|weather|in|at|today|now|check|show|forecast)"), " ")
                .replace(Regex("\\s+"), " ")
                .trim()
                .ifBlank { settings.value.defaultWeatherCity }
            val result = phoneActions.fetchWeatherByCity(city)
            return result.fold(
                onSuccess = { w ->
                    _weatherState.value = WeatherUiState.Ready(w)
                    "Weather in ${w.city}: ${String.format(Locale.US, "%.1f", w.temperatureC)}°C, ${w.condition}. Feels like ${String.format(Locale.US, "%.1f", w.feelsLikeC)}°C, humidity ${w.humidityPercent}%." to "WEATHER: ${w.city.uppercase()}"
                },
                onFailure = {
                    "Couldn't fetch weather for \"$city\" right now: ${it.localizedMessage}" to "WEATHER ERROR"
                }
            )
        }

        // Quick calculator
        if (lower.startsWith("calculate ") || lower.startsWith("calc ") || lower.startsWith("compute ")) {
            val expr = input.replace(Regex("^(calculate|calc|compute)\\s+", RegexOption.IGNORE_CASE), "").trim()
            val result = phoneActions.evaluateMath(expr)
            result.onSuccess { value ->
                val formatted = DecimalFormat("#.######").format(value)
                _calcExpression.value = expr
                _calcResult.value = formatted
                return "$expr = $formatted" to "CALC: $formatted"
            }
        }

        // Open installed app
        if (lower.startsWith("open ")) {
            val appName = input.removePrefix("open ").removePrefix("Open ").trim()
            if (appName.isNotBlank() && appName.lowercase(Locale.ROOT) != "iris") {
                val app = phoneActions.launchAppByName(appName)
                if (app != null) {
                    return "Launching ${app.label}." to "APP: ${app.label.uppercase()}"
                }
            }
        }

        return null
    }

    fun fetchWeather(city: String) {
        val target = city.trim().ifBlank { settings.value.defaultWeatherCity }
        _weatherState.value = WeatherUiState.Loading
        viewModelScope.launch {
            settingsRepository.setDefaultWeatherCity(target)
            val res = phoneActions.fetchWeatherByCity(target)
            _weatherState.value = res.fold(
                onSuccess = { WeatherUiState.Ready(it) },
                onFailure = { WeatherUiState.Error(it.localizedMessage ?: "Failed to load weather.") }
            )
        }
    }

    fun fetchWeatherFromCurrentLocation() {
        _weatherState.value = WeatherUiState.Loading
        viewModelScope.launch {
            try {
                val lm = getApplication<Application>().getSystemService(Context.LOCATION_SERVICE) as LocationManager
                val loc = try {
                    lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                        ?: lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                } catch (_: SecurityException) {
                    null
                }
                if (loc == null) {
                    _weatherState.value = WeatherUiState.Error("Location unavailable. Search by city name instead.")
                    return@launch
                }
                val res = phoneActions.fetchWeatherByCoordinates(loc.latitude, loc.longitude, "Your Location")
                _weatherState.value = res.fold(
                    onSuccess = { WeatherUiState.Ready(it) },
                    onFailure = { WeatherUiState.Error(it.localizedMessage ?: "Weather unavailable.") }
                )
            } catch (e: Exception) {
                _weatherState.value = WeatherUiState.Error(e.localizedMessage ?: "Location error.")
            }
        }
    }

    fun evaluateCalculator(expression: String) {
        _calcExpression.value = expression
        val res = phoneActions.evaluateMath(expression)
        _calcResult.value = res.fold(
            onSuccess = { DecimalFormat("#.########").format(it) },
            onFailure = { "Invalid expression" }
        )
    }

    fun translate(sourceText: String, targetLanguage: String) {
        if (sourceText.isBlank()) return
        _isTranslating.value = true
        _translationResult.value = null
        viewModelScope.launch {
            try {
                val out = geminiClient.translateText(sourceText.trim(), targetLanguage)
                _translationResult.value = out
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _translationResult.value = "Translation error: ${e.localizedMessage ?: "Please retry."}"
            } finally {
                _isTranslating.value = false
            }
        }
    }

    // Memory / Notes / Reminders / Custom Commands CRUD
    fun addNote(title: String, body: String) {
        if (title.isBlank() && body.isBlank()) return
        viewModelScope.launch {
            memoryRepository.addNote(title.ifBlank { "Quick Note" }, body)
            _events.tryEmit("Note saved locally.")
        }
    }

    fun deleteNote(note: NoteEntity) {
        viewModelScope.launch { memoryRepository.deleteNote(note) }
    }

    fun addReminder(title: String, dueLabel: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            memoryRepository.addReminder(title, dueLabel.ifBlank { "Today" })
            _events.tryEmit("Reminder added.")
        }
    }

    fun toggleReminder(reminder: ReminderEntity) {
        viewModelScope.launch { memoryRepository.toggleReminder(reminder.id, !reminder.isCompleted) }
    }

    fun deleteReminder(reminder: ReminderEntity) {
        viewModelScope.launch { memoryRepository.deleteReminder(reminder) }
    }

    fun addMemoryFact(fact: String, category: String = "Personal") {
        if (fact.isBlank()) return
        viewModelScope.launch {
            memoryRepository.addMemoryFact(fact, category)
            _events.tryEmit("Saved to IRIS local memory.")
        }
    }

    fun deleteMemoryFact(fact: MemoryFactEntity) {
        viewModelScope.launch { memoryRepository.deleteMemoryFact(fact) }
    }

    fun addCustomCommand(triggerPhrase: String, actionType: String, payload: String, label: String) {
        if (triggerPhrase.isBlank() || payload.isBlank()) return
        viewModelScope.launch {
            memoryRepository.addCustomCommand(
                triggerPhrase = triggerPhrase,
                actionType = actionType,
                actionPayload = payload,
                label = label.ifBlank { triggerPhrase }
            )
            _events.tryEmit("Custom voice command saved.")
        }
    }

    fun deleteCustomCommand(command: CustomCommandEntity) {
        viewModelScope.launch { memoryRepository.deleteCustomCommand(command) }
    }

    fun clearChatHistory() {
        viewModelScope.launch {
            memoryRepository.clearChat()
            _events.tryEmit("Chat history cleared.")
        }
    }

    fun clearAllLocalData() {
        viewModelScope.launch {
            memoryRepository.clearAllLocalData()
            _events.tryEmit("All local memory cleared.")
        }
    }

    // Settings mutators
    fun updateUserName(name: String) = viewModelScope.launch { settingsRepository.setUserName(name) }
    fun updateLanguage(language: AssistantLanguage) = viewModelScope.launch {
        settingsRepository.setLanguage(language)
        if (settings.value.wakeWordActiveMode) {
            speechManager.setWakeWordEnabled(true, language)
        }
    }
    fun updatePreferredModel(model: GeminiModelOption) = viewModelScope.launch { settingsRepository.setPreferredModel(model) }
    fun updateAutoSpeak(enabled: Boolean) = viewModelScope.launch { settingsRepository.setAutoSpeak(enabled) }
    fun updateSpeechRate(rate: Float) = viewModelScope.launch { settingsRepository.setSpeechRate(rate) }
    fun updateSpeechPitch(pitch: Float) = viewModelScope.launch { settingsRepository.setSpeechPitch(pitch) }
    fun updatePrivateMode(enabled: Boolean) = viewModelScope.launch { settingsRepository.setPrivateModeNoHistory(enabled) }
    fun updateScanlines(enabled: Boolean) = viewModelScope.launch { settingsRepository.setHologramScanlines(enabled) }

    override fun onCleared() {
        super.onCleared()
        speechManager.destroy()
        voiceAssistant.shutdown()
    }
}
