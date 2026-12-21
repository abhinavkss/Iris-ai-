package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.NoteAlt
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CustomCommandEntity
import com.example.data.MemoryFactEntity
import com.example.data.NoteEntity
import com.example.data.ReminderEntity
import com.example.ui.components.GlassHudCard
import com.example.ui.theme.IrisCyan
import com.example.ui.theme.IrisIceTeal
import com.example.ui.theme.IrisTextMuted
import com.example.ui.theme.IrisTextPrimary
import com.example.ui.theme.IrisTextSecondary
import com.example.ui.theme.IrisVoid

@Composable
fun HubMemorySection(
    reminders: List<ReminderEntity>,
    notes: List<NoteEntity>,
    memoryFacts: List<MemoryFactEntity>,
    customCommands: List<CustomCommandEntity>,
    onAddReminder: (String, String) -> Unit,
    onToggleReminder: (ReminderEntity) -> Unit,
    onDeleteReminder: (ReminderEntity) -> Unit,
    onAddNote: (String, String) -> Unit,
    onDeleteNote: (NoteEntity) -> Unit,
    onAddMemoryFact: (String) -> Unit,
    onDeleteMemoryFact: (MemoryFactEntity) -> Unit,
    onAddCustomCommand: (String, String, String, String) -> Unit,
    onDeleteCustomCommand: (CustomCommandEntity) -> Unit
) {
    var reminderTitle by remember { mutableStateOf("") }
    var reminderDue by remember { mutableStateOf("") }
    var noteTitle by remember { mutableStateOf("") }
    var noteBody by remember { mutableStateOf("") }
    var factInput by remember { mutableStateOf("") }
    var cmdTrigger by remember { mutableStateOf("") }
    var cmdPayload by remember { mutableStateOf("") }
    var cmdType by remember { mutableStateOf("YOUTUBE_SEARCH") }

    // Reminders Card
    GlassHudCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.TaskAlt, contentDescription = null, tint = IrisCyan)
            Spacer(modifier = Modifier.width(8.dp))
            Text("REMINDERS (${reminders.size})", style = MaterialTheme.typography.titleLarge, color = IrisTextPrimary)
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = reminderTitle,
                onValueChange = { reminderTitle = it },
                placeholder = { Text("Remind me to...", color = IrisTextMuted) },
                singleLine = true,
                colors = irisFieldColors(),
                modifier = Modifier.weight(1.4f)
            )
            OutlinedTextField(
                value = reminderDue,
                onValueChange = { reminderDue = it },
                placeholder = { Text("When", color = IrisTextMuted) },
                singleLine = true,
                colors = irisFieldColors(),
                modifier = Modifier.weight(0.8f)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Button(
            onClick = {
                onAddReminder(reminderTitle, reminderDue)
                reminderTitle = ""
                reminderDue = ""
            },
            colors = ButtonDefaults.buttonColors(containerColor = IrisCyan, contentColor = IrisVoid),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Spacer(modifier = Modifier.width(4.dp))
            Text("Add Reminder")
        }
        reminders.forEach { r ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Checkbox(
                    checked = r.isCompleted,
                    onCheckedChange = { onToggleReminder(r) },
                    colors = CheckboxDefaults.colors(checkedColor = IrisCyan, checkmarkColor = IrisVoid)
                )
                Text(
                    text = "${r.title} (${r.dueLabel})",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        textDecoration = if (r.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = if (r.isCompleted) IrisTextMuted else IrisTextPrimary,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { onDeleteReminder(r) }) {
                    Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.cd_delete_item), tint = IrisTextMuted)
                }
            }
        }
    }

    // Notes Card
    GlassHudCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.NoteAlt, contentDescription = null, tint = IrisCyan)
            Spacer(modifier = Modifier.width(8.dp))
            Text("LOCAL NOTES (${notes.size})", style = MaterialTheme.typography.titleLarge, color = IrisTextPrimary)
        }
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = noteTitle,
            onValueChange = { noteTitle = it },
            placeholder = { Text("Note title", color = IrisTextMuted) },
            singleLine = true,
            colors = irisFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(
            value = noteBody,
            onValueChange = { noteBody = it },
            placeholder = { Text("Write a note...", color = IrisTextMuted) },
            colors = irisFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(6.dp))
        Button(
            onClick = {
                onAddNote(noteTitle, noteBody)
                noteTitle = ""
                noteBody = ""
            },
            colors = ButtonDefaults.buttonColors(containerColor = IrisCyan, contentColor = IrisVoid),
            modifier = Modifier.fillMaxWidth()
        ) { Text("Save Note") }
        notes.forEach { n ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                androidx.compose.foundation.layout.Column(modifier = Modifier.weight(1f)) {
                    Text(n.title, style = MaterialTheme.typography.titleMedium, color = IrisCyan)
                    if (n.body.isNotBlank()) Text(n.body, style = MaterialTheme.typography.bodyMedium, color = IrisTextSecondary)
                }
                IconButton(onClick = { onDeleteNote(n) }) {
                    Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.cd_delete_item), tint = IrisTextMuted)
                }
            }
        }
    }

    // Personal AI Memory Facts
    GlassHudCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Psychology, contentDescription = null, tint = IrisIceTeal)
            Spacer(modifier = Modifier.width(8.dp))
            Text("AI MEMORY (${memoryFacts.size})", style = MaterialTheme.typography.titleLarge, color = IrisTextPrimary)
        }
        Text("Facts IRIS keeps in local memory to personalize replies.", style = MaterialTheme.typography.bodyMedium, color = IrisTextSecondary)
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = factInput,
                onValueChange = { factInput = it },
                placeholder = { Text("e.g. I prefer concise Kotlin examples", color = IrisTextMuted) },
                singleLine = true,
                colors = irisFieldColors(),
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = {
                    onAddMemoryFact(factInput)
                    factInput = ""
                },
                colors = ButtonDefaults.buttonColors(containerColor = IrisIceTeal, contentColor = IrisVoid)
            ) { Text("Save") }
        }
        memoryFacts.forEach { fact ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text("• ${fact.fact}", style = MaterialTheme.typography.bodyMedium, color = IrisTextPrimary, modifier = Modifier.weight(1f))
                IconButton(onClick = { onDeleteMemoryFact(fact) }) {
                    Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.cd_delete_item), tint = IrisTextMuted)
                }
            }
        }
    }

    // Custom Voice Commands
    GlassHudCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.RecordVoiceOver, contentDescription = null, tint = IrisCyan)
            Spacer(modifier = Modifier.width(8.dp))
            Text("CUSTOM VOICE COMMANDS", style = MaterialTheme.typography.titleLarge, color = IrisTextPrimary)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("YOUTUBE_SEARCH" to "YouTube", "OPEN_URL" to "URL", "APP_OPEN" to "App").forEach { (type, label) ->
                FilterChip(
                    selected = cmdType == type,
                    onClick = { cmdType = type },
                    label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = IrisCyan.copy(alpha = 0.2f),
                        selectedLabelColor = IrisCyan
                    )
                )
            }
        }
        OutlinedTextField(
            value = cmdTrigger,
            onValueChange = { cmdTrigger = it },
            placeholder = { Text("Trigger phrase (e.g. coding mode)", color = IrisTextMuted) },
            singleLine = true,
            colors = irisFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(
            value = cmdPayload,
            onValueChange = { cmdPayload = it },
            placeholder = {
                Text(
                    when (cmdType) {
                        "OPEN_URL" -> "https://github.com"
                        "APP_OPEN" -> "Installed app name"
                        else -> "YouTube search query"
                    },
                    color = IrisTextMuted
                )
            },
            singleLine = true,
            colors = irisFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(6.dp))
        Button(
            onClick = {
                onAddCustomCommand(cmdTrigger, cmdType, cmdPayload, cmdTrigger)
                cmdTrigger = ""
                cmdPayload = ""
            },
            colors = ButtonDefaults.buttonColors(containerColor = IrisCyan, contentColor = IrisVoid),
            modifier = Modifier.fillMaxWidth()
        ) { Text("Create Command") }
        customCommands.forEach { cmd ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(
                    "\"${cmd.triggerPhrase}\" → ${cmd.actionPayload}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = IrisTextPrimary,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { onDeleteCustomCommand(cmd) }) {
                    Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.cd_delete_item), tint = IrisTextMuted)
                }
            }
        }
    }
}
