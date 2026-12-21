package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.configureAppCheck
import com.example.ui.AppScreen
import com.example.ui.AssistantPhase
import com.example.ui.IrisViewModel
import com.example.ui.components.ConfirmationModalDialog
import com.example.ui.components.IrisBackground
import com.example.ui.components.IrisBottomNav
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.CoreScreen
import com.example.ui.screens.HubScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.IrisAiTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before any UI or ViewModel creation.
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        setContent {
            IrisAiTheme {
                IrisRootApp()
            }
        }
    }
}

@Composable
fun IrisRootApp(viewModel: IrisViewModel = viewModel()) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val screen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val phase by viewModel.phase.collectAsStateWithLifecycle()
    val rmsLevel by viewModel.rmsLevel.collectAsStateWithLifecycle()
    val partialTranscript by viewModel.partialTranscript.collectAsStateWithLifecycle()
    val streamingReply by viewModel.streamingReply.collectAsStateWithLifecycle()
    val lastReply by viewModel.lastAssistantReply.collectAsStateWithLifecycle()
    val lastError by viewModel.lastError.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val battery by viewModel.battery.collectAsStateWithLifecycle()
    val device by viewModel.device.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val weatherState by viewModel.weatherState.collectAsStateWithLifecycle()
    val calcExpression by viewModel.calcExpression.collectAsStateWithLifecycle()
    val calcResult by viewModel.calcResult.collectAsStateWithLifecycle()
    val translationResult by viewModel.translationResult.collectAsStateWithLifecycle()
    val isTranslating by viewModel.isTranslating.collectAsStateWithLifecycle()
    val reminders by viewModel.reminders.collectAsStateWithLifecycle()
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val memoryFacts by viewModel.memoryFacts.collectAsStateWithLifecycle()
    val customCommands by viewModel.customCommands.collectAsStateWithLifecycle()
    val pendingConfirmation by viewModel.pendingConfirmation.collectAsStateWithLifecycle()
    val activeVoiceLabel by viewModel.activeVoiceLabel.collectAsStateWithLifecycle()

    var micGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }
    var locationGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }
    var pendingWakeEnable by remember { mutableStateOf(false) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        micGranted = granted
        if (granted) {
            viewModel.onMicPermissionGranted(autoStartWake = pendingWakeEnable)
        } else {
            viewModel.onMicPermissionDenied()
        }
        pendingWakeEnable = false
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        locationGranted = granted
        if (granted) {
            viewModel.fetchWeatherFromCurrentLocation()
        } else {
            viewModel.fetchWeather(settings.defaultWeatherCity)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            snackbarHostState.showSnackbar(event)
        }
    }

    val handleMicTap: () -> Unit = {
        val active = phase == AssistantPhase.LISTENING || phase == AssistantPhase.SPEAKING || phase == AssistantPhase.THINKING
        if (active) {
            viewModel.stopVoiceOrSpeech()
        } else {
            val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
            micGranted = hasMic
            if (hasMic) {
                viewModel.startVoiceListening()
            } else {
                pendingWakeEnable = false
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    ConfirmationModalDialog(
        confirmation = pendingConfirmation,
        onConfirm = viewModel::confirmPendingAction,
        onDismiss = viewModel::dismissConfirmation
    )

    IrisBackground {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                IrisBottomNav(
                    currentScreen = screen,
                    onSelect = viewModel::navigateTo
                )
            },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            modifier = Modifier.fillMaxSize()
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                    .padding(bottom = innerPadding.calculateBottomPadding())
            ) {
                Crossfade(targetState = screen, label = "screen_transition") { current ->
                    when (current) {
                        AppScreen.CORE -> CoreScreen(
                            phase = phase,
                            rmsLevel = rmsLevel,
                            partialTranscript = partialTranscript,
                            streamingReply = streamingReply,
                            lastReply = lastReply,
                            lastError = lastError,
                            battery = battery,
                            settings = settings,
                            onMicTap = handleMicTap,
                            onSendPrompt = viewModel::submitPrompt,
                            onReplayReply = { viewModel.speakText(lastReply) },
                            onOpenChat = { viewModel.navigateTo(AppScreen.CHAT) }
                        )
                        AppScreen.CHAT -> ChatScreen(
                            messages = messages,
                            streamingReply = streamingReply,
                            phase = phase,
                            onSendMessage = viewModel::submitPrompt,
                            onMicTap = handleMicTap,
                            onSpeakText = viewModel::speakText,
                            onClearChat = viewModel::clearChatHistory,
                            onBack = { viewModel.navigateTo(AppScreen.CORE) }
                        )
                        AppScreen.HUB -> HubScreen(
                            battery = battery,
                            device = device,
                            installedApps = installedApps,
                            weatherState = weatherState,
                            calcExpression = calcExpression,
                            calcResult = calcResult,
                            translationResult = translationResult,
                            isTranslating = isTranslating,
                            reminders = reminders,
                            notes = notes,
                            memoryFacts = memoryFacts,
                            customCommands = customCommands,
                            phoneActions = viewModel.phoneActions,
                            onRefreshTelemetry = viewModel::refreshTelemetry,
                            onRefreshApps = viewModel::refreshInstalledApps,
                            onFetchWeatherCity = viewModel::fetchWeather,
                            onRequestLocationWeather = {
                                val hasLoc = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                ) == PackageManager.PERMISSION_GRANTED
                                locationGranted = hasLoc
                                if (hasLoc) viewModel.fetchWeatherFromCurrentLocation()
                                else locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                            },
                            onEvaluateCalc = viewModel::evaluateCalculator,
                            onTranslate = viewModel::translate,
                            onRequestCall = viewModel::requestCallConfirmation,
                            onRequestSms = viewModel::requestSmsConfirmation,
                            onAddReminder = viewModel::addReminder,
                            onToggleReminder = viewModel::toggleReminder,
                            onDeleteReminder = viewModel::deleteReminder,
                            onAddNote = viewModel::addNote,
                            onDeleteNote = viewModel::deleteNote,
                            onAddMemoryFact = viewModel::addMemoryFact,
                            onDeleteMemoryFact = viewModel::deleteMemoryFact,
                            onAddCustomCommand = viewModel::addCustomCommand,
                            onDeleteCustomCommand = viewModel::deleteCustomCommand,
                            onBack = { viewModel.navigateTo(AppScreen.CORE) }
                        )
                        AppScreen.SETTINGS -> SettingsScreen(
                            settings = settings,
                            activeVoiceLabel = activeVoiceLabel,
                            micGranted = micGranted,
                            locationGranted = locationGranted,
                            onUpdateUserName = viewModel::updateUserName,
                            onUpdateLanguage = viewModel::updateLanguage,
                            onUpdateModel = viewModel::updatePreferredModel,
                            onUpdateAutoSpeak = viewModel::updateAutoSpeak,
                            onUpdateSpeechRate = viewModel::updateSpeechRate,
                            onUpdateSpeechPitch = viewModel::updateSpeechPitch,
                            onTestVoice = viewModel::testFemaleVoice,
                            onToggleWakeWord = { enable ->
                                if (enable) {
                                    val hasMic = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    micGranted = hasMic
                                    if (hasMic) {
                                        viewModel.toggleWakeWord(true)
                                    } else {
                                        pendingWakeEnable = true
                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                } else {
                                    viewModel.toggleWakeWord(false)
                                }
                            },
                            onUpdatePrivateMode = viewModel::updatePrivateMode,
                            onUpdateScanlines = viewModel::updateScanlines,
                            onRequestMicPermission = {
                                pendingWakeEnable = false
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            },
                            onOpenAppPermissions = { viewModel.phoneActions.openSystemSettings("permissions") },
                            onClearAllData = viewModel::clearAllLocalData,
                            onBack = { viewModel.navigateTo(AppScreen.CORE) }
                        )
                    }
                }
            }
        }
    }
}
