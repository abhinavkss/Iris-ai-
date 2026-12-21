package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ChatMessageEntity
import com.example.ui.AssistantPhase
import com.example.ui.components.GlassHudCard
import com.example.ui.theme.IrisBorder
import com.example.ui.theme.IrisCobalt
import com.example.ui.theme.IrisCrimson
import com.example.ui.theme.IrisCyan
import com.example.ui.theme.IrisElectricBlue
import com.example.ui.theme.IrisIceTeal
import com.example.ui.theme.IrisSurfaceHigh
import com.example.ui.theme.IrisTextMuted
import com.example.ui.theme.IrisTextPrimary
import com.example.ui.theme.IrisTextSecondary
import com.example.ui.theme.IrisVoid
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val chatSuggestions = listOf(
    "Explain quantum computing simply",
    "Write a Kotlin coroutine example",
    "नमस्ते, आज आप मेरी क्या मदद कर सकती हैं?",
    "ഹലോ ഐറിസ്, ഇന്ന് എങ്ങനെ സഹായിക്കാം?"
)

@Composable
fun ChatScreen(
    messages: List<ChatMessageEntity>,
    streamingReply: String,
    phase: AssistantPhase,
    onSendMessage: (String) -> Unit,
    onMicTap: () -> Unit,
    onSpeakText: (String) -> Unit,
    onClearChat: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    var inputText by remember { mutableStateOf("") }
    var showClearDialog by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val clipboard = LocalClipboardManager.current

    LaunchedEffect(messages.size, streamingReply.length) {
        val total = messages.size + (if (streamingReply.isNotBlank() || phase == AssistantPhase.THINKING) 1 else 0)
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = IrisSurfaceHigh,
            title = { Text("Clear Chat History?", color = IrisTextPrimary) },
            text = {
                Text(
                    "All locally saved conversation messages will be deleted from this device.",
                    color = IrisTextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onClearChat()
                        showClearDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = IrisCrimson, contentColor = Color.White),
                    modifier = Modifier.testTag("confirm_clear_chat_button")
                ) { Text("Clear") }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Cancel", color = IrisTextSecondary)
                }
            }
        )
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Column {
                Text("NEURAL CHAT", style = MaterialTheme.typography.headlineMedium, color = IrisCyan)
                Text(
                    text = "${messages.size} local messages",
                    style = MaterialTheme.typography.labelSmall,
                    color = IrisTextMuted
                )
            }
            if (messages.isNotEmpty()) {
                IconButton(
                    onClick = { showClearDialog = true },
                    modifier = Modifier.testTag("clear_chat_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteSweep,
                        contentDescription = stringResource(R.string.cd_clear_chat),
                        tint = IrisTextSecondary
                    )
                }
            }
        }

        // Messages list
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (messages.isEmpty() && streamingReply.isBlank() && phase != AssistantPhase.THINKING) {
                item {
                    GlassHudCard(modifier = Modifier.fillMaxWidth()) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = IrisCyan,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Start a conversation with IRIS",
                            style = MaterialTheme.typography.titleLarge,
                            color = IrisTextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Ask in English, हिन्दी, or മലയാളം. Your chat stays stored locally on this device.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = IrisTextSecondary
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        chatSuggestions.forEach { suggestion ->
                            OutlinedButton(
                                onClick = { onSendMessage(suggestion) },
                                border = BorderStroke(1.dp, IrisBorder),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp)
                            ) {
                                Text(
                                    text = suggestion,
                                    color = IrisTextPrimary,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
            }

            items(messages, key = { it.id }) { msg ->
                ChatBubble(
                    message = msg,
                    onSpeak = { onSpeakText(msg.content) },
                    onCopy = { clipboard.setText(AnnotatedString(msg.content)) }
                )
            }

            if (streamingReply.isNotBlank()) {
                item(key = "streaming") {
                    ChatBubble(
                        message = ChatMessageEntity(
                            role = "model",
                            content = streamingReply,
                            actionSummary = "STREAMING"
                        ),
                        onSpeak = { onSpeakText(streamingReply) },
                        onCopy = { clipboard.setText(AnnotatedString(streamingReply)) }
                    )
                }
            } else if (phase == AssistantPhase.THINKING) {
                item(key = "thinking") {
                    GlassHudCard(
                        borderColor = IrisElectricBlue.copy(alpha = 0.6f),
                        modifier = Modifier.widthIn(max = 220.dp)
                    ) {
                        Text(
                            "IRIS is synthesizing...",
                            style = MaterialTheme.typography.labelMedium,
                            color = IrisCyan
                        )
                    }
                }
            }
        }

        // Bottom Composer
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            val isActiveVoice = phase == AssistantPhase.LISTENING || phase == AssistantPhase.SPEAKING
            Surface(
                onClick = onMicTap,
                shape = CircleShape,
                color = if (isActiveVoice) IrisIceTeal.copy(alpha = 0.25f) else IrisSurfaceHigh,
                border = BorderStroke(1.dp, if (isActiveVoice) IrisIceTeal else IrisBorder),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("chat_mic_button")
            ) {
                Icon(
                    imageVector = if (isActiveVoice) Icons.Filled.Stop else Icons.Filled.Mic,
                    contentDescription = stringResource(
                        if (isActiveVoice) R.string.cd_stop_button else R.string.cd_mic_button
                    ),
                    tint = if (isActiveVoice) IrisIceTeal else IrisCyan,
                    modifier = Modifier.padding(12.dp)
                )
            }

            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = { Text("Message IRIS...", color = IrisTextMuted) },
                maxLines = 3,
                shape = RoundedCornerShape(22.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(
                    onSend = {
                        if (inputText.isNotBlank()) {
                            onSendMessage(inputText)
                            inputText = ""
                        }
                    }
                ),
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
                    .testTag("chat_input_field")
            )

            Surface(
                onClick = {
                    if (inputText.isNotBlank()) {
                        onSendMessage(inputText)
                        inputText = ""
                    }
                },
                shape = CircleShape,
                color = if (inputText.isNotBlank()) IrisCyan else IrisSurfaceHigh,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("chat_send_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = stringResource(R.string.cd_send_message),
                    tint = if (inputText.isNotBlank()) IrisVoid else IrisTextMuted,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
    }
}

@Composable
private fun ChatBubble(
    message: ChatMessageEntity,
    onSpeak: () -> Unit,
    onCopy: () -> Unit
) {
    val isUser = message.role == "user"
    val isSystem = message.role == "system"
    val timeText = remember(message.timestamp) {
        SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(message.timestamp))
    }

    Row(
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
        modifier = Modifier.fillMaxWidth()
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 18.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 18.dp
            ),
            color = when {
                isUser -> IrisCobalt.copy(alpha = 0.72f)
                isSystem -> IrisCrimson.copy(alpha = 0.16f)
                else -> IrisSurfaceHigh.copy(alpha = 0.86f)
            },
            border = BorderStroke(
                width = 1.dp,
                color = when {
                    isUser -> IrisElectricBlue.copy(alpha = 0.65f)
                    isSystem -> IrisCrimson.copy(alpha = 0.6f)
                    else -> IrisBorder
                }
            ),
            modifier = Modifier.widthIn(max = 320.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (isUser) "YOU" else if (isSystem) "SYSTEM" else "IRIS",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSystem) IrisCrimson else IrisCyan
                    )
                    Text(
                        text = message.language.uppercase(Locale.ROOT),
                        style = MaterialTheme.typography.labelSmall,
                        color = IrisTextMuted
                    )
                    if (!message.actionSummary.isNullOrBlank()) {
                        Surface(
                            shape = CircleShape,
                            color = IrisCyan.copy(alpha = 0.15f)
                        ) {
                            Text(
                                text = message.actionSummary,
                                style = MaterialTheme.typography.labelSmall,
                                color = IrisIceTeal,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(5.dp))

                val hasCode = message.content.contains("```")
                Text(
                    text = message.content,
                    style = if (hasCode) {
                        MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace)
                    } else {
                        MaterialTheme.typography.bodyLarge
                    },
                    color = IrisTextPrimary
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = IrisTextMuted
                    )
                    if (!isUser) {
                        Row {
                            IconButton(onClick = onSpeak) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = stringResource(R.string.cd_speak_message),
                                    tint = IrisCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(2.dp))
                            IconButton(onClick = onCopy) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = stringResource(R.string.cd_copy_message),
                                    tint = IrisTextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
