package com.example.ui.screens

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.AssistantLanguage
import com.example.data.GeminiModelOption
import com.example.data.IrisSettings
import com.example.ui.components.GlassHudCard
import com.example.ui.theme.IrisAmber
import com.example.ui.theme.IrisBorder
import com.example.ui.theme.IrisCrimson
import com.example.ui.theme.IrisCyan
import com.example.ui.theme.IrisEmerald
import com.example.ui.theme.IrisIceTeal
import com.example.ui.theme.IrisSurfaceHigh
import com.example.ui.theme.IrisTextMuted
import com.example.ui.theme.IrisTextPrimary
import com.example.ui.theme.IrisTextSecondary
import com.example.ui.theme.IrisVoid
import java.util.Locale

@Composable
fun SettingsScreen(
    settings: IrisSettings,
    activeVoiceLabel: String,
    micGranted: Boolean,
    locationGranted: Boolean,
    onUpdateUserName: (String) -> Unit,
    onUpdateLanguage: (AssistantLanguage) -> Unit,
    onUpdateModel: (GeminiModelOption) -> Unit,
    onUpdateAutoSpeak: (Boolean) -> Unit,
    onUpdateSpeechRate: (Float) -> Unit,
    onUpdateSpeechPitch: (Float) -> Unit,
    onTestVoice: () -> Unit,
    onToggleWakeWord: (Boolean) -> Unit,
    onUpdatePrivateMode: (Boolean) -> Unit,
    onUpdateScanlines: (Boolean) -> Unit,
    onRequestMicPermission: () -> Unit,
    onOpenAppPermissions: () -> Unit,
    onClearAllData: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    var nameInput by remember(settings.userName) { mutableStateOf(settings.userName) }
    var showWipeConfirm by remember { mutableStateOf(false) }

    if (showWipeConfirm) {
        AlertDialog(
            onDismissRequest = { showWipeConfirm = false },
            containerColor = IrisSurfaceHigh,
            title = { Text("Wipe All Local Data?", color = IrisTextPrimary) },
            text = {
                Text(
                    "This deletes all saved chat history, personal AI memories, notes, and reminders stored on this device.",
                    color = IrisTextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onClearAllData()
                        showWipeConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = IrisCrimson, contentColor = Color.White),
                    modifier = Modifier.testTag("confirm_wipe_data_button")
                ) { Text("Wipe Data") }
            },
            dismissButton = {
                TextButton(onClick = { showWipeConfirm = false }) {
                    Text("Cancel", color = IrisTextSecondary)
                }
            }
        )
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Column {
            Text("SYSTEM SETTINGS", style = MaterialTheme.typography.headlineMedium, color = IrisCyan)
            Text("AI Engine, Multilingual Voice & Privacy", style = MaterialTheme.typography.labelSmall, color = IrisTextMuted)
        }

        // AI Engine & Security Status (Firebase AI Logic — no manual API key required)
        GlassHudCard(borderColor = IrisEmerald.copy(alpha = 0.45f), modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Shield, contentDescription = null, tint = IrisEmerald)
                Spacer(modifier = Modifier.width(8.dp))
                Text("GEMINI AI SECURITY", style = MaterialTheme.typography.titleLarge, color = IrisTextPrimary)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = IrisEmerald, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Connected via Firebase AI Logic + App Check", style = MaterialTheme.typography.labelMedium, color = IrisEmerald)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "No manual API key is needed or stored on your device. Gemini calls are authenticated securely through Firebase App Check attestation.",
                style = MaterialTheme.typography.bodyMedium,
                color = IrisTextSecondary
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text("ACTIVE MODEL", style = MaterialTheme.typography.labelSmall, color = IrisCyan)
            Spacer(modifier = Modifier.height(4.dp))
            GeminiModelOption.entries.forEach { option ->
                val selected = settings.preferredModel == option
                FilterChip(
                    selected = selected,
                    onClick = { onUpdateModel(option) },
                    label = {
                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                            Text(option.title, style = MaterialTheme.typography.titleMedium)
                            Text(option.description, style = MaterialTheme.typography.labelSmall, color = IrisTextSecondary)
                        }
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = IrisCyan.copy(alpha = 0.16f),
                        selectedLabelColor = IrisCyan
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Identity & Language
        GlassHudCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Language, contentDescription = null, tint = IrisCyan)
                Spacer(modifier = Modifier.width(8.dp))
                Text("IDENTITY & LANGUAGE", style = MaterialTheme.typography.titleLarge, color = IrisTextPrimary)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text("Your name (optional)", color = IrisTextSecondary) },
                    singleLine = true,
                    colors = irisFieldColors(),
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = { onUpdateUserName(nameInput) },
                    colors = ButtonDefaults.buttonColors(containerColor = IrisCyan, contentColor = IrisVoid)
                ) { Text("Save") }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text("LANGUAGE (ENGLISH · HINDI · MALAYALAM)", style = MaterialTheme.typography.labelSmall, color = IrisCyan)
            Spacer(modifier = Modifier.height(4.dp))
            AssistantLanguage.entries.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    pair.forEach { lang ->
                        FilterChip(
                            selected = settings.language == lang,
                            onClick = { onUpdateLanguage(lang) },
                            label = {
                                Text("${lang.label}", style = MaterialTheme.typography.labelMedium)
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = IrisCyan.copy(alpha = 0.2f),
                                selectedLabelColor = IrisCyan
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Female Voice & TTS Tuning
        GlassHudCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = IrisCyan)
                Spacer(modifier = Modifier.width(8.dp))
                Text("VOICE ENGINE", style = MaterialTheme.typography.titleLarge, color = IrisTextPrimary)
            }
            Text("Active TTS profile: $activeVoiceLabel", style = MaterialTheme.typography.labelSmall, color = IrisIceTeal)
            Spacer(modifier = Modifier.height(8.dp))
            SettingSwitchRow(
                title = "Auto-Speak Responses",
                subtitle = "Read IRIS replies aloud automatically",
                checked = settings.autoSpeak,
                onCheckedChange = onUpdateAutoSpeak
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text("Speech Rate: ${String.format(Locale.US, "%.2f", settings.speechRate)}x", style = MaterialTheme.typography.labelMedium, color = IrisTextSecondary)
            Slider(
                value = settings.speechRate,
                onValueChange = onUpdateSpeechRate,
                valueRange = 0.7f..1.4f,
                colors = SliderDefaults.colors(thumbColor = IrisCyan, activeTrackColor = IrisCyan)
            )
            Text("Voice Pitch: ${String.format(Locale.US, "%.2f", settings.speechPitch)}", style = MaterialTheme.typography.labelMedium, color = IrisTextSecondary)
            Slider(
                value = settings.speechPitch,
                onValueChange = onUpdateSpeechPitch,
                valueRange = 0.8f..1.35f,
                colors = SliderDefaults.colors(thumbColor = IrisCyan, activeTrackColor = IrisCyan)
            )
            OutlinedButton(
                onClick = onTestVoice,
                border = BorderStroke(1.dp, IrisCyan),
                modifier = Modifier.fillMaxWidth().testTag("test_voice_button")
            ) {
                Text("Test Female Voice", color = IrisCyan)
            }
        }

        // Wake Word & Hologram HUD
        GlassHudCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Tune, contentDescription = null, tint = IrisCyan)
                Spacer(modifier = Modifier.width(8.dp))
                Text("INTERFACE & WAKE MODE", style = MaterialTheme.typography.titleLarge, color = IrisTextPrimary)
            }
            Spacer(modifier = Modifier.height(8.dp))
            SettingSwitchRow(
                title = "Foreground \"Hey IRIS\" Wake Mode",
                subtitle = "Opt-in continuous listening ONLY while this app is open with visible indicator",
                checked = settings.wakeWordActiveMode,
                onCheckedChange = onToggleWakeWord
            )
            Spacer(modifier = Modifier.height(8.dp))
            SettingSwitchRow(
                title = "Hologram Scanline Effects",
                subtitle = "Animate subtle cyan scan beam over the 3D avatar",
                checked = settings.hologramScanlines,
                onCheckedChange = onUpdateScanlines
            )
        }

        // Privacy & Permissions Dashboard
        GlassHudCard(borderColor = IrisAmber.copy(alpha = 0.45f), modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Security, contentDescription = null, tint = IrisAmber)
                Spacer(modifier = Modifier.width(8.dp))
                Text("PRIVACY & PERMISSIONS", style = MaterialTheme.typography.titleLarge, color = IrisTextPrimary)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                "IRIS never secretly records audio or silently accesses messages or calls. Calls and SMS always require explicit confirmation.",
                style = MaterialTheme.typography.bodyMedium,
                color = IrisTextSecondary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("Microphone Permission", style = MaterialTheme.typography.bodyMedium, color = IrisTextPrimary)
                Text(if (micGranted) "GRANTED" else "DENIED", style = MaterialTheme.typography.labelMedium, color = if (micGranted) IrisEmerald else IrisAmber)
            }
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("Coarse Location (Weather)", style = MaterialTheme.typography.bodyMedium, color = IrisTextPrimary)
                Text(if (locationGranted) "GRANTED" else "OPTIONAL", style = MaterialTheme.typography.labelMedium, color = if (locationGranted) IrisEmerald else IrisTextMuted)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!micGranted) {
                    Button(
                        onClick = onRequestMicPermission,
                        colors = ButtonDefaults.buttonColors(containerColor = IrisCyan, contentColor = IrisVoid),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Allow Mic")
                    }
                }
                OutlinedButton(
                    onClick = onOpenAppPermissions,
                    border = BorderStroke(1.dp, IrisBorder),
                    modifier = Modifier.weight(1f)
                ) { Text("App Permissions", color = IrisTextPrimary) }
            }
            Spacer(modifier = Modifier.height(8.dp))
            SettingSwitchRow(
                title = "Private Mode (No History)",
                subtitle = "Pause saving new conversations to local storage",
                checked = settings.privateModeNoHistory,
                onCheckedChange = onUpdatePrivateMode
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = { showWipeConfirm = true },
                border = BorderStroke(1.dp, IrisCrimson.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth().testTag("wipe_data_button")
            ) {
                Icon(Icons.Filled.DeleteForever, contentDescription = null, tint = IrisCrimson, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Clear All Local Data", color = IrisCrimson)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = IrisTextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = IrisTextSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = IrisVoid,
                checkedTrackColor = IrisCyan
            )
        )
    }
}
