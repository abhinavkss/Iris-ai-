package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.IrisSettings
import com.example.system.BatteryTelemetry
import com.example.ui.AssistantPhase
import com.example.ui.components.GlassHudCard
import com.example.ui.components.GlowingMicButton
import com.example.ui.components.HologramAvatarView
import com.example.ui.components.StatusPillBadge
import com.example.ui.components.VoiceWaveformVisualizer
import com.example.ui.theme.IrisBorder
import com.example.ui.theme.IrisCrimson
import com.example.ui.theme.IrisCyan
import com.example.ui.theme.IrisIceTeal
import com.example.ui.theme.IrisSurfaceHigh
import com.example.ui.theme.IrisTextMuted
import com.example.ui.theme.IrisTextPrimary
import com.example.ui.theme.IrisTextSecondary
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class QuickPromptChip(val label: String, val command: String, val icon: ImageVector)

private val quickCommands = listOf(
    QuickPromptChip("YouTube", "Open YouTube", Icons.Filled.PlayArrow),
    QuickPromptChip("Weather", "What's the weather today?", Icons.Filled.Cloud),
    QuickPromptChip("Battery", "Check battery status", Icons.Filled.BatteryStd),
    QuickPromptChip("Time", "What time is it?", Icons.Filled.Schedule),
    QuickPromptChip("Device Info", "Show device info", Icons.Filled.Memory),
    QuickPromptChip("Settings", "Open settings", Icons.Filled.Settings)
)

@Composable
fun CoreScreen(
    phase: AssistantPhase,
    rmsLevel: Float,
    partialTranscript: String,
    streamingReply: String,
    lastReply: String,
    lastError: String?,
    battery: BatteryTelemetry,
    settings: IrisSettings,
    onMicTap: () -> Unit,
    onSendPrompt: (String) -> Unit,
    onReplayReply: () -> Unit,
    onOpenChat: () -> Unit,
    modifier: Modifier = Modifier
) {
    var inputText by remember { mutableStateOf("") }
    var clockText by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        while (true) {
            clockText = fmt.format(Date())
            delay(15_000L)
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val hologramSize = minOf(maxWidth * 0.72f, maxHeight * 0.37f).coerceIn(190.dp, 290.dp)

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            // Top Telemetry Bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Text(
                        text = "IRIS AI",
                        style = MaterialTheme.typography.headlineMedium,
                        color = IrisCyan
                    )
                    Text(
                        text = settings.language.label.uppercase(Locale.ROOT),
                        style = MaterialTheme.typography.labelSmall,
                        color = IrisTextMuted
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = IrisSurfaceHigh.copy(alpha = 0.8f),
                        border = BorderStroke(1.dp, IrisBorder)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Icon(
                                imageVector = if (battery.isCharging) Icons.Filled.BatteryChargingFull else Icons.Filled.BatteryStd,
                                contentDescription = "Battery level",
                                tint = if (battery.levelPercent <= 20) IrisCrimson else IrisIceTeal,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${battery.levelPercent}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = IrisTextPrimary
                            )
                        }
                    }

                    if (clockText.isNotEmpty()) {
                        Surface(
                            shape = CircleShape,
                            color = IrisSurfaceHigh.copy(alpha = 0.8f),
                            border = BorderStroke(1.dp, IrisBorder)
                        ) {
                            Text(
                                text = clockText,
                                style = MaterialTheme.typography.labelMedium,
                                color = IrisCyan,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Animated 3D Holographic Female AI Avatar
            HologramAvatarView(
                phase = phase,
                rmsLevel = rmsLevel,
                showScanlines = settings.hologramScanlines,
                avatarSize = hologramSize
            )

            StatusPillBadge(phase = phase)

            Spacer(modifier = Modifier.height(8.dp))

            // Live Reactive Voice Waveform
            VoiceWaveformVisualizer(
                phase = phase,
                rmsLevel = rmsLevel,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Live Transcript / Streaming Response Card
            val displayMessage = when {
                phase == AssistantPhase.LISTENING && partialTranscript.isNotBlank() -> partialTranscript
                phase == AssistantPhase.LISTENING -> "Listening... speak in English, हिन्दी, or മലയാളം"
                streamingReply.isNotBlank() -> streamingReply
                lastError != null && phase == AssistantPhase.ERROR -> lastError
                else -> lastReply
            }

            GlassHudCard(
                onClick = onOpenChat,
                borderColor = if (phase == AssistantPhase.ERROR) IrisCrimson.copy(alpha = 0.65f) else IrisBorder,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("core_response_card")
            ) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (phase == AssistantPhase.LISTENING) "TRANSCRIPT" else "IRIS",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (phase == AssistantPhase.ERROR) IrisCrimson else IrisCyan
                    )
                    IconButton(
                        onClick = onReplayReply,
                        modifier = Modifier.testTag("core_replay_tts_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = stringResource(R.string.cd_speak_message),
                            tint = IrisCyan,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Text(
                    text = displayMessage,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (phase == AssistantPhase.ERROR) IrisCrimson else IrisTextPrimary,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Start
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Tap to open full conversation",
                    style = MaterialTheme.typography.labelSmall,
                    color = IrisTextMuted
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Quick Action Chips
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                quickCommands.forEach { chip ->
                    AssistChip(
                        onClick = { onSendPrompt(chip.command) },
                        label = {
                            Text(
                                text = chip.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = IrisTextPrimary
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = chip.icon,
                                contentDescription = null,
                                tint = IrisCyan,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = IrisSurfaceHigh.copy(alpha = 0.72f)
                        ),
                        border = BorderStroke(1.dp, IrisBorder),
                        modifier = Modifier.testTag("quick_chip_${chip.label.lowercase(Locale.ROOT).replace(' ', '_')}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Prompt Composer + Glowing Mic Button
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = {
                        Text(
                            "Ask IRIS or give a command...",
                            color = IrisTextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (inputText.isNotBlank()) {
                                onSendPrompt(inputText)
                                inputText = ""
                            }
                        }
                    ),
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                if (inputText.isNotBlank()) {
                                    onSendPrompt(inputText)
                                    inputText = ""
                                }
                            },
                            modifier = Modifier.testTag("core_send_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = stringResource(R.string.cd_send_message),
                                tint = if (inputText.isNotBlank()) IrisCyan else IrisTextMuted
                            )
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = IrisCyan,
                        unfocusedBorderColor = IrisBorder,
                        focusedContainerColor = IrisSurfaceHigh.copy(alpha = 0.85f),
                        unfocusedContainerColor = IrisSurfaceHigh.copy(alpha = 0.65f),
                        focusedTextColor = IrisTextPrimary,
                        unfocusedTextColor = IrisTextPrimary,
                        cursorColor = IrisCyan
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("core_command_input")
                )

                GlowingMicButton(
                    phase = phase,
                    onClick = onMicTap
                )
            }

            if (settings.wakeWordActiveMode) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Wake mode active in foreground — say \"Hey IRIS\"",
                    style = MaterialTheme.typography.labelSmall,
                    color = IrisIceTeal
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
