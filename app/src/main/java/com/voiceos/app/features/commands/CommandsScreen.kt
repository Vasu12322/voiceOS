package com.voiceos.app.features.commands

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NoteAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.voiceos.app.data.ShortcutEntity
import com.voiceos.app.ui.theme.CyanAccent
import com.voiceos.app.ui.theme.NavyBackground
import com.voiceos.app.ui.theme.NavyBorder
import com.voiceos.app.ui.theme.NavySurface
import com.voiceos.app.ui.theme.NavySurfaceVariant
import com.voiceos.app.ui.theme.TextMuted
import com.voiceos.app.ui.theme.TextPrimary
import com.voiceos.app.ui.theme.TextSecondary
import com.voiceos.app.ui.theme.VoiceOSTheme

private data class CommandCategory(
    val title: String,
    val icon: ImageVector,
    val examples: List<String>
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CommandsScreen(
    shortcuts: List<ShortcutEntity> = emptyList(),
    onAddShortcut: (String, String) -> Unit = { _, _ -> },
    onDeleteShortcut: (Long) -> Unit = {},
    onRunCommand: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var shortcutPhrase by remember { mutableStateOf("") }
    var shortcutTarget by remember { mutableStateOf("") }

    val categories = remember {
        listOf(
            CommandCategory(
                title = "App Control",
                icon = Icons.Rounded.Apps,
                examples = listOf(
                    "Open YouTube",
                    "Open WhatsApp",
                    "Open Instagram",
                    "Open Chrome",
                    "Open Google Maps",
                    "Open Camera",
                    "Open Calculator",
                    "Open Downloads"
                )
            ),
            CommandCategory(
                title = "Flashlight",
                icon = Icons.Rounded.FlashlightOn,
                examples = listOf(
                    "Turn on flashlight",
                    "Turn off flashlight"
                )
            ),
            CommandCategory(
                title = "Volume & Sound",
                icon = Icons.AutoMirrored.Rounded.VolumeUp,
                examples = listOf(
                    "Increase volume",
                    "Decrease volume",
                    "Mute media volume",
                    "Set volume to 50%",
                    "Max volume",
                    "Turn on Do Not Disturb",
                    "Turn off Do Not Disturb"
                )
            ),
            CommandCategory(
                title = "Phone Settings",
                icon = Icons.Rounded.Settings,
                examples = listOf(
                    "Open Wi-Fi settings",
                    "Open Bluetooth settings",
                    "Open hotspot settings",
                    "Open battery settings",
                    "Open location settings",
                    "Open storage settings"
                )
            ),
            CommandCategory(
                title = "Alarms, Timers & Calendar",
                icon = Icons.Rounded.Alarm,
                examples = listOf(
                    "Set alarm for 5 AM",
                    "Wake me up in 30 minutes",
                    "Set timer for 10 minutes",
                    "Add event Team Meeting"
                )
            ),
            CommandCategory(
                title = "Saved Contacts (Call, SMS, WhatsApp, Email)",
                icon = Icons.Rounded.Call,
                examples = listOf(
                    "Call Mom",
                    "Send message to Mom saying I am on my way",
                    "Message Rahul on WhatsApp saying Hello",
                    "Email John about project update"
                )
            ),
            CommandCategory(
                title = "Voice Notes & Shopping List",
                icon = Icons.Rounded.NoteAlt,
                examples = listOf(
                    "Add milk to my list",
                    "Save note call dentist",
                    "Read my notes",
                    "Clear my list"
                )
            ),
            CommandCategory(
                title = "Calculator & Unit Converter",
                icon = Icons.Rounded.Calculate,
                examples = listOf(
                    "Calculate 245 times 18",
                    "What is 18% of 2500",
                    "Convert 10 kg to pounds",
                    "Convert 5 miles to km"
                )
            ),
            CommandCategory(
                title = "Maps, Camera & In-App Search",
                icon = Icons.Rounded.Map,
                examples = listOf(
                    "Open YouTube and search for Kotlin tutorials",
                    "Search on YouTube lofi beats",
                    "Search Play Store for Notion",
                    "Navigate to Airport",
                    "Find nearby coffee shops",
                    "Take a selfie",
                    "Record a video"
                )
            ),
            CommandCategory(
                title = "Hands-Free Screen Control",
                icon = Icons.Rounded.TouchApp,
                examples = listOf(
                    "Go back",
                    "Go home",
                    "Open recent apps",
                    "Pull down notifications",
                    "Scroll down",
                    "Scroll up",
                    "Tap Search",
                    "Read my screen"
                )
            ),
            CommandCategory(
                title = "Routines, Clipboard & Utilities",
                icon = Icons.Rounded.AutoAwesome,
                examples = listOf(
                    "Study Mode",
                    "Morning Mode",
                    "Driving Mode",
                    "Silent mode",
                    "Vibrate mode",
                    "Read clipboard",
                    "Check battery",
                    "Check storage",
                    "Flip a coin",
                    "Roll a dice",
                    "Pick a random number between 1 and 100",
                    "Repeat that"
                )
            ),
            CommandCategory(
                title = "Media Playback",
                icon = Icons.Rounded.MusicNote,
                examples = listOf(
                    "Pause music",
                    "Play music",
                    "Next song",
                    "Previous song"
                )
            )
        )
    }

    val filteredCategories = remember(searchQuery, categories) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) {
            categories
        } else {
            categories.mapNotNull { cat ->
                val matchingExamples = cat.examples.filter { it.lowercase().contains(q) }
                if (cat.title.lowercase().contains(q)) {
                    cat
                } else if (matchingExamples.isNotEmpty()) {
                    cat.copy(examples = matchingExamples)
                } else {
                    null
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(NavyBackground)
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Text(
            text = "Supported Commands",
            style = MaterialTheme.typography.headlineMedium,
            color = TextPrimary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Tap any command chip to run it instantly",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )
        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search commands (e.g. youtube, whatsapp)...", color = TextMuted) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = CyanAccent
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear search",
                            tint = TextMuted
                        )
                    }
                }
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = NavySurface,
                unfocusedContainerColor = NavySurface,
                focusedBorderColor = CyanAccent,
                unfocusedBorderColor = NavyBorder,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(14.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            item(key = "custom_shortcuts_card") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = NavySurface),
                    border = BorderStroke(1.dp, NavyBorder)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = null,
                                tint = CyanAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "My Custom Voice Shortcuts",
                                style = MaterialTheme.typography.titleMedium,
                                color = CyanAccent
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = shortcutPhrase,
                            onValueChange = { shortcutPhrase = it },
                            placeholder = { Text("When I say (e.g. Gym time)", color = TextMuted) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = NavyBackground,
                                unfocusedContainerColor = NavyBackground,
                                focusedBorderColor = CyanAccent,
                                unfocusedBorderColor = NavyBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = shortcutTarget,
                            onValueChange = { shortcutTarget = it },
                            placeholder = { Text("Run command (e.g. Play workout on Spotify)", color = TextMuted) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = NavyBackground,
                                unfocusedContainerColor = NavyBackground,
                                focusedBorderColor = CyanAccent,
                                unfocusedBorderColor = NavyBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = {
                                if (shortcutPhrase.isNotBlank() && shortcutTarget.isNotBlank()) {
                                    onAddShortcut(shortcutPhrase, shortcutTarget)
                                    shortcutPhrase = ""
                                    shortcutTarget = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CyanAccent,
                                contentColor = NavyBackground
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Save Shortcut")
                        }
                        if (shortcuts.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            shortcuts.forEach { sc ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onRunCommand(sc.phrase) }
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "\"${sc.phrase}\" → ${sc.targetCommand}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(onClick = { onDeleteShortcut(sc.id) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Delete shortcut",
                                            tint = TextMuted
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            items(filteredCategories, key = { it.title }) { category ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = NavySurface),
                    border = BorderStroke(1.dp, NavyBorder)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = category.icon,
                                contentDescription = null,
                                tint = CyanAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = category.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = CyanAccent
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            category.examples.forEach { example ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = NavySurfaceVariant,
                                    border = BorderStroke(1.dp, NavyBorder),
                                    modifier = Modifier.clickable { onRunCommand(example) }
                                ) {
                                    Text(
                                        text = example,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextPrimary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun CommandsScreenPreview() {
    VoiceOSTheme {
        CommandsScreen()
    }
}
