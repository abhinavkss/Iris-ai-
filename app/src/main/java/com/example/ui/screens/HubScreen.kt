package com.example.ui.screens

import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CustomCommandEntity
import com.example.data.MemoryFactEntity
import com.example.data.NoteEntity
import com.example.data.ReminderEntity
import com.example.system.BatteryTelemetry
import com.example.system.DeviceTelemetry
import com.example.system.InstalledAppInfo
import com.example.system.PhoneActions
import com.example.ui.WeatherUiState
import com.example.ui.components.GlassHudCard
import com.example.ui.theme.IrisAmber
import com.example.ui.theme.IrisBorder
import com.example.ui.theme.IrisCrimson
import com.example.ui.theme.IrisCyan
import com.example.ui.theme.IrisElectricBlue
import com.example.ui.theme.IrisIceTeal
import com.example.ui.theme.IrisSurfaceHigh
import com.example.ui.theme.IrisTextMuted
import com.example.ui.theme.IrisTextPrimary
import com.example.ui.theme.IrisTextSecondary
import com.example.ui.theme.IrisVoid
import java.util.Locale

private enum class HubTab(val label: String) {
    CONTROL("Control"),
    TOOLS("Tools"),
    MEMORY("Memory"),
    APPS("Apps")
}

@Composable
fun HubScreen(
    battery: BatteryTelemetry,
    device: DeviceTelemetry,
    installedApps: List<InstalledAppInfo>,
    weatherState: WeatherUiState,
    calcExpression: String,
    calcResult: String?,
    translationResult: String?,
    isTranslating: Boolean,
    reminders: List<ReminderEntity>,
    notes: List<NoteEntity>,
    memoryFacts: List<MemoryFactEntity>,
    customCommands: List<CustomCommandEntity>,
    phoneActions: PhoneActions,
    onRefreshTelemetry: () -> Unit,
    onRefreshApps: () -> Unit,
    onFetchWeatherCity: (String) -> Unit,
    onRequestLocationWeather: () -> Unit,
    onEvaluateCalc: (String) -> Unit,
    onTranslate: (String, String) -> Unit,
    onRequestCall: (String, String) -> Unit,
    onRequestSms: (String, String) -> Unit,
    onAddReminder: (String, String) -> Unit,
    onToggleReminder: (ReminderEntity) -> Unit,
    onDeleteReminder: (ReminderEntity) -> Unit,
    onAddNote: (String, String) -> Unit,
    onDeleteNote: (NoteEntity) -> Unit,
    onAddMemoryFact: (String) -> Unit,
    onDeleteMemoryFact: (MemoryFactEntity) -> Unit,
    onAddCustomCommand: (String, String, String, String) -> Unit,
    onDeleteCustomCommand: (CustomCommandEntity) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    var selectedTab by remember { mutableStateOf(HubTab.CONTROL) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp)
        ) {
            Column {
                Text("COMMAND HUB", style = MaterialTheme.typography.headlineMedium, color = IrisCyan)
                Text("Controls, Smart Tools & Local Memory", style = MaterialTheme.typography.labelSmall, color = IrisTextMuted)
            }
            IconButton(
                onClick = {
                    onRefreshTelemetry()
                    onRefreshApps()
                },
                modifier = Modifier.testTag("hub_refresh_button")
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = "Refresh device info", tint = IrisCyan)
            }
        }

        // Segmented Tabs
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            HubTab.entries.forEach { tab ->
                FilterChip(
                    selected = selectedTab == tab,
                    onClick = { selectedTab = tab },
                    label = {
                        Text(
                            tab.label,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = IrisCyan.copy(alpha = 0.22f),
                        selectedLabelColor = IrisCyan,
                        containerColor = IrisSurfaceHigh.copy(alpha = 0.6f),
                        labelColor = IrisTextSecondary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selectedTab == tab,
                        borderColor = IrisBorder,
                        selectedBorderColor = IrisCyan
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("hub_tab_${tab.name.lowercase(Locale.ROOT)}")
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            when (selectedTab) {
                HubTab.CONTROL -> ControlSection(
                    battery = battery,
                    device = device,
                    phoneActions = phoneActions,
                    onRequestCall = onRequestCall,
                    onRequestSms = onRequestSms
                )
                HubTab.TOOLS -> ToolsSection(
                    weatherState = weatherState,
                    calcExpression = calcExpression,
                    calcResult = calcResult,
                    translationResult = translationResult,
                    isTranslating = isTranslating,
                    phoneActions = phoneActions,
                    onFetchWeatherCity = onFetchWeatherCity,
                    onRequestLocationWeather = onRequestLocationWeather,
                    onEvaluateCalc = onEvaluateCalc,
                    onTranslate = onTranslate
                )
                HubTab.MEMORY -> HubMemorySection(
                    reminders = reminders,
                    notes = notes,
                    memoryFacts = memoryFacts,
                    customCommands = customCommands,
                    onAddReminder = onAddReminder,
                    onToggleReminder = onToggleReminder,
                    onDeleteReminder = onDeleteReminder,
                    onAddNote = onAddNote,
                    onDeleteNote = onDeleteNote,
                    onAddMemoryFact = onAddMemoryFact,
                    onDeleteMemoryFact = onDeleteMemoryFact,
                    onAddCustomCommand = onAddCustomCommand,
                    onDeleteCustomCommand = onDeleteCustomCommand
                )
                HubTab.APPS -> AppsLauncherSection(
                    apps = installedApps,
                    onLaunchApp = { phoneActions.launchAppByPackage(it.packageName) }
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun ControlSection(
    battery: BatteryTelemetry,
    device: DeviceTelemetry,
    phoneActions: PhoneActions,
    onRequestCall: (String, String) -> Unit,
    onRequestSms: (String, String) -> Unit
) {
    var youtubeQuery by remember { mutableStateOf("") }
    var dialNumber by remember { mutableStateOf("") }
    var smsBody by remember { mutableStateOf("") }

    // Battery Telemetry Card
    GlassHudCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (battery.isCharging) Icons.Filled.BatteryChargingFull else Icons.Filled.BatteryStd,
                    contentDescription = "Battery",
                    tint = if (battery.levelPercent <= 20) IrisCrimson else IrisIceTeal
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("POWER TELEMETRY", style = MaterialTheme.typography.titleLarge, color = IrisTextPrimary)
            }
            Text(
                "${battery.levelPercent}%",
                style = MaterialTheme.typography.headlineMedium,
                color = if (battery.levelPercent <= 20) IrisCrimson else IrisCyan
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { (battery.levelPercent / 100f).coerceIn(0f, 1f) },
            color = if (battery.levelPercent <= 20) IrisCrimson else IrisCyan,
            trackColor = IrisSurfaceHigh,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            "${battery.statusLabel} · ${String.format(Locale.US, "%.1f", battery.temperatureCelsius)}°C · ${battery.voltageMillivolts}mV · Health: ${battery.healthLabel}",
            style = MaterialTheme.typography.labelMedium,
            color = IrisTextSecondary
        )
    }

    // Device Info Card
    GlassHudCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Memory, contentDescription = null, tint = IrisCyan)
            Spacer(modifier = Modifier.width(8.dp))
            Text("DEVICE DIAGNOSTICS", style = MaterialTheme.typography.titleLarge, color = IrisTextPrimary)
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text("${device.manufacturer} ${device.model}", style = MaterialTheme.typography.titleMedium, color = IrisCyan)
        Text(
            "Android ${device.androidVersion} (API ${device.sdkInt}) · ${device.architecture} · Uptime ${device.uptimeLabel}",
            style = MaterialTheme.typography.labelMedium,
            color = IrisTextSecondary
        )
        Spacer(modifier = Modifier.height(6.dp))
        val ramRatio = if (device.ramTotalGb > 0f) (device.ramUsedGb / device.ramTotalGb).coerceIn(0f, 1f) else 0f
        Text(
            "RAM: ${String.format(Locale.US, "%.1f", device.ramUsedGb)} / ${String.format(Locale.US, "%.1f", device.ramTotalGb)} GB",
            style = MaterialTheme.typography.labelSmall,
            color = IrisTextSecondary
        )
        LinearProgressIndicator(progress = { ramRatio }, color = IrisElectricBlue, trackColor = IrisSurfaceHigh, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            "Storage Free: ${String.format(Locale.US, "%.1f", device.storageFreeGb)} / ${String.format(Locale.US, "%.1f", device.storageTotalGb)} GB",
            style = MaterialTheme.typography.labelSmall,
            color = IrisTextSecondary
        )
    }

    // Media Controls
    GlassHudCard(modifier = Modifier.fillMaxWidth()) {
        Text("MEDIA PLAYBACK", style = MaterialTheme.typography.titleLarge, color = IrisTextPrimary)
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            horizontalArrangement = Arrangement.SpaceEvenly,
            modifier = Modifier.fillMaxWidth()
        ) {
            MediaActionBtn(Icons.Filled.SkipPrevious, "Previous") { phoneActions.sendMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS) }
            MediaActionBtn(Icons.Filled.PlayArrow, "Play/Pause") { phoneActions.sendMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) }
            MediaActionBtn(Icons.Filled.SkipNext, "Next") { phoneActions.sendMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT) }
            MediaActionBtn(Icons.AutoMirrored.Filled.VolumeDown, "Vol -") { phoneActions.adjustMediaVolume(android.media.AudioManager.ADJUST_LOWER) }
            MediaActionBtn(Icons.AutoMirrored.Filled.VolumeUp, "Vol +") { phoneActions.adjustMediaVolume(android.media.AudioManager.ADJUST_RAISE) }
        }
    }

    // YouTube Control
    GlassHudCard(modifier = Modifier.fillMaxWidth()) {
        Text("YOUTUBE LAUNCH & SEARCH", style = MaterialTheme.typography.titleLarge, color = IrisTextPrimary)
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = youtubeQuery,
            onValueChange = { youtubeQuery = it },
            placeholder = { Text("Search videos or music...", color = IrisTextMuted) },
            singleLine = true,
            colors = irisFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = {
                    if (youtubeQuery.isNotBlank()) phoneActions.searchYouTube(youtubeQuery)
                    else phoneActions.openYouTube()
                },
                colors = ButtonDefaults.buttonColors(containerColor = IrisCyan, contentColor = IrisVoid),
                modifier = Modifier.weight(1f).testTag("hub_youtube_search_button")
            ) { Text(if (youtubeQuery.isBlank()) "Open YouTube" else "Search & Play") }
            OutlinedButton(
                onClick = { phoneActions.setAlarm(7, 30, "IRIS Morning Alarm") },
                border = BorderStroke(1.dp, IrisBorder),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Filled.Alarm, contentDescription = null, tint = IrisCyan, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Alarm", color = IrisTextPrimary)
            }
            OutlinedButton(
                onClick = { phoneActions.setTimer(300, "IRIS 5m Timer") },
                border = BorderStroke(1.dp, IrisBorder)
            ) {
                Icon(Icons.Filled.Timer, contentDescription = "Start 5-minute timer", tint = IrisCyan, modifier = Modifier.size(16.dp))
            }
        }
    }

    // Safe Confirmed Call & SMS
    GlassHudCard(borderColor = IrisAmber.copy(alpha = 0.5f), modifier = Modifier.fillMaxWidth()) {
        Text("SAFE CALL & MESSAGE", style = MaterialTheme.typography.titleLarge, color = IrisAmber)
        Text("Always asks for your explicit confirmation before opening Dialer or Messages.", style = MaterialTheme.typography.bodyMedium, color = IrisTextSecondary)
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = dialNumber,
            onValueChange = { dialNumber = it },
            placeholder = { Text("Phone number", color = IrisTextMuted) },
            singleLine = true,
            colors = irisFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(
            value = smsBody,
            onValueChange = { smsBody = it },
            placeholder = { Text("Message text (optional for call)", color = IrisTextMuted) },
            singleLine = true,
            colors = irisFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = { onRequestCall(dialNumber, dialNumber) },
                colors = ButtonDefaults.buttonColors(containerColor = IrisAmber, contentColor = IrisVoid),
                modifier = Modifier.weight(1f).testTag("hub_call_button")
            ) {
                Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Call")
            }
            OutlinedButton(
                onClick = { onRequestSms(dialNumber, smsBody) },
                border = BorderStroke(1.dp, IrisAmber),
                modifier = Modifier.weight(1f).testTag("hub_sms_button")
            ) {
                Icon(Icons.Filled.Sms, contentDescription = null, tint = IrisAmber, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("SMS", color = IrisAmber)
            }
        }
    }

    // System Settings Shortcuts
    GlassHudCard(modifier = Modifier.fillMaxWidth()) {
        Text("SYSTEM SETTINGS", style = MaterialTheme.typography.titleLarge, color = IrisTextPrimary)
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            SettingsShortcutTile(Icons.Filled.Settings, "Settings", Modifier.weight(1f)) { phoneActions.openSystemSettings("main") }
            SettingsShortcutTile(Icons.Filled.Wifi, "Wi-Fi", Modifier.weight(1f)) { phoneActions.openSystemSettings("wifi") }
            SettingsShortcutTile(Icons.Filled.Bluetooth, "Bluetooth", Modifier.weight(1f)) { phoneActions.openSystemSettings("bluetooth") }
            SettingsShortcutTile(Icons.Filled.Brightness6, "Display", Modifier.weight(1f)) { phoneActions.openSystemSettings("display") }
        }
    }
}

@Composable
private fun ToolsSection(
    weatherState: WeatherUiState,
    calcExpression: String,
    calcResult: String?,
    translationResult: String?,
    isTranslating: Boolean,
    phoneActions: PhoneActions,
    onFetchWeatherCity: (String) -> Unit,
    onRequestLocationWeather: () -> Unit,
    onEvaluateCalc: (String) -> Unit,
    onTranslate: (String, String) -> Unit
) {
    var cityInput by remember { mutableStateOf("") }
    var mathInput by remember { mutableStateOf(calcExpression) }
    var translateInput by remember { mutableStateOf("") }
    var targetLang by remember { mutableStateOf("Malayalam") }
    var webQuery by remember { mutableStateOf("") }

    // Live Weather (Open-Meteo, no API key required)
    GlassHudCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Cloud, contentDescription = null, tint = IrisCyan)
                Spacer(modifier = Modifier.width(8.dp))
                Text("LIVE WEATHER", style = MaterialTheme.typography.titleLarge, color = IrisTextPrimary)
            }
            IconButton(onClick = onRequestLocationWeather) {
                Icon(Icons.Filled.MyLocation, contentDescription = "Use current location for weather", tint = IrisIceTeal)
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        when (weatherState) {
            is WeatherUiState.Idle -> Text("Search any city or tap location.", style = MaterialTheme.typography.bodyMedium, color = IrisTextSecondary)
            is WeatherUiState.Loading -> CircularProgressIndicator(color = IrisCyan, modifier = Modifier.size(24.dp))
            is WeatherUiState.Error -> Text(weatherState.message, style = MaterialTheme.typography.bodyMedium, color = IrisCrimson)
            is WeatherUiState.Ready -> {
                val w = weatherState.snapshot
                Text("${w.city} · ${String.format(Locale.US, "%.1f", w.temperatureC)}°C", style = MaterialTheme.typography.headlineMedium, color = IrisCyan)
                Text(
                    "${w.condition} · Feels ${String.format(Locale.US, "%.1f", w.feelsLikeC)}°C · Humidity ${w.humidityPercent}% · Wind ${String.format(Locale.US, "%.1f", w.windKmh)} km/h",
                    style = MaterialTheme.typography.labelMedium,
                    color = IrisTextSecondary
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = cityInput,
                onValueChange = { cityInput = it },
                placeholder = { Text("Enter city...", color = IrisTextMuted) },
                singleLine = true,
                colors = irisFieldColors(),
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = { onFetchWeatherCity(cityInput) },
                colors = ButtonDefaults.buttonColors(containerColor = IrisCyan, contentColor = IrisVoid)
            ) { Text("Check") }
        }
    }

    // Built-in Safe Calculator
    GlassHudCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Calculate, contentDescription = null, tint = IrisCyan)
            Spacer(modifier = Modifier.width(8.dp))
            Text("CALCULATOR", style = MaterialTheme.typography.titleLarge, color = IrisTextPrimary)
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = mathInput,
                onValueChange = { mathInput = it },
                placeholder = { Text("e.g. (125 * 4) + sqrt(81)", color = IrisTextMuted) },
                singleLine = true,
                colors = irisFieldColors(),
                modifier = Modifier.weight(1f).testTag("calculator_input")
            )
            Button(
                onClick = { onEvaluateCalc(mathInput) },
                colors = ButtonDefaults.buttonColors(containerColor = IrisCyan, contentColor = IrisVoid),
                modifier = Modifier.testTag("calculator_eval_button")
            ) { Text("=") }
        }
        if (!calcResult.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text("Result: $calcResult", style = MaterialTheme.typography.headlineMedium, color = IrisIceTeal)
        }
    }

    // Multilingual Translator (Gemini-powered)
    GlassHudCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Translate, contentDescription = null, tint = IrisCyan)
            Spacer(modifier = Modifier.width(8.dp))
            Text("AI TRANSLATOR", style = MaterialTheme.typography.titleLarge, color = IrisTextPrimary)
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Malayalam", "Hindi", "English").forEach { lang ->
                FilterChip(
                    selected = targetLang == lang,
                    onClick = { targetLang = lang },
                    label = { Text(lang, style = MaterialTheme.typography.labelMedium) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = IrisCyan.copy(alpha = 0.2f),
                        selectedLabelColor = IrisCyan
                    )
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(
            value = translateInput,
            onValueChange = { translateInput = it },
            placeholder = { Text("Text to translate...", color = IrisTextMuted) },
            colors = irisFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))
        Button(
            onClick = { onTranslate(translateInput, targetLang) },
            enabled = !isTranslating && translateInput.isNotBlank(),
            colors = ButtonDefaults.buttonColors(containerColor = IrisCyan, contentColor = IrisVoid),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (isTranslating) "Translating..." else "Translate to $targetLang")
        }
        if (!translationResult.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(translationResult, style = MaterialTheme.typography.bodyLarge, color = IrisIceTeal)
        }
    }

    // Web Search & Open URL
    GlassHudCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Search, contentDescription = null, tint = IrisCyan)
            Spacer(modifier = Modifier.width(8.dp))
            Text("WEB SEARCH / URL", style = MaterialTheme.typography.titleLarge, color = IrisTextPrimary)
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = webQuery,
                onValueChange = { webQuery = it },
                placeholder = { Text("Search query or example.com", color = IrisTextMuted) },
                singleLine = true,
                colors = irisFieldColors(),
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = {
                    if (webQuery.isNotBlank()) phoneActions.openUrl(webQuery)
                },
                colors = ButtonDefaults.buttonColors(containerColor = IrisElectricBlue, contentColor = Color.White)
            ) { Text("Go") }
        }
    }
}

@Composable
private fun AppsLauncherSection(
    apps: List<InstalledAppInfo>,
    onLaunchApp: (InstalledAppInfo) -> Unit
) {
    var search by remember { mutableStateOf("") }
    val filtered = remember(apps, search) {
        if (search.isBlank()) apps
        else apps.filter { it.label.contains(search.trim(), ignoreCase = true) }
    }

    OutlinedTextField(
        value = search,
        onValueChange = { search = it },
        placeholder = { Text("Search ${apps.size} installed apps...", color = IrisTextMuted) },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = IrisCyan) },
        singleLine = true,
        colors = irisFieldColors(),
        modifier = Modifier.fillMaxWidth().testTag("apps_search_input")
    )

    if (filtered.isEmpty()) {
        GlassHudCard(modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.Apps, contentDescription = null, tint = IrisTextMuted)
            Spacer(modifier = Modifier.height(6.dp))
            Text("No matching launchable apps found.", color = IrisTextSecondary)
        }
    } else {
        filtered.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                pair.forEach { app ->
                    GlassHudCard(
                        onClick = { onLaunchApp(app) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.titleMedium,
                            color = IrisTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = app.packageName,
                            style = MaterialTheme.typography.labelSmall,
                            color = IrisTextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun MediaActionBtn(icon: ImageVector, label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = IrisSurfaceHigh,
        border = BorderStroke(1.dp, IrisBorder),
        modifier = Modifier.size(52.dp)
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = IrisCyan, modifier = Modifier.padding(14.dp))
    }
}

@Composable
private fun SettingsShortcutTile(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = IrisSurfaceHigh,
        border = BorderStroke(1.dp, IrisBorder),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp)
        ) {
            Icon(imageVector = icon, contentDescription = label, tint = IrisCyan, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.height(4.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = IrisTextPrimary, maxLines = 1)
        }
    }
}

@Composable
fun irisFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = IrisCyan,
    unfocusedBorderColor = IrisBorder,
    focusedContainerColor = IrisSurfaceHigh.copy(alpha = 0.85f),
    unfocusedContainerColor = IrisSurfaceHigh.copy(alpha = 0.55f),
    focusedTextColor = IrisTextPrimary,
    unfocusedTextColor = IrisTextPrimary,
    cursorColor = IrisCyan
)
