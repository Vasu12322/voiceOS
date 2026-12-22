package com.voiceos.app.features.settings

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.voiceos.app.BuildConfig
import com.voiceos.app.ui.theme.VoiceOSTheme
import com.voiceos.app.VoiceOSUiState
import com.voiceos.app.core.speech.VoiceLanguage
import com.voiceos.app.core.speech.WakeWordStatus
import com.voiceos.app.data.ShakeAction
import com.voiceos.app.data.VoiceGender
import com.voiceos.app.data.VoiceSettings
import com.voiceos.app.ui.theme.CyanAccent
import com.voiceos.app.ui.theme.CyanGlow
import com.voiceos.app.ui.theme.ErrorRose
import com.voiceos.app.ui.theme.NavyBackground
import com.voiceos.app.ui.theme.NavyBorder
import com.voiceos.app.ui.theme.NavySurface
import com.voiceos.app.ui.theme.SuccessGreen
import com.voiceos.app.ui.theme.TextMuted
import com.voiceos.app.ui.theme.TextPrimary
import com.voiceos.app.ui.theme.TextSecondary
import com.voiceos.app.ui.theme.WarningAmber
import java.util.Locale

@Composable
fun SettingsScreen(
    uiState: VoiceOSUiState,
    onSelectLanguage: (VoiceLanguage) -> Unit,
    onSetTtsEnabled: (Boolean) -> Unit,
    onSetSpeechRate: (Float) -> Unit,
    onSetVoiceGender: (VoiceGender) -> Unit,
    onSetSoundAndHaptics: (Boolean) -> Unit,
    onSetWakeWordEnabled: (Boolean) -> Unit,
    onSaveWakeWordPhrase: (String) -> Unit,
    onSetBackgroundShakeFlashlight: (Boolean) -> Unit,
    onSetFloatingOrbEnabled: (Boolean) -> Unit,
    onSetShowQuickCommandChips: (Boolean) -> Unit = {},
    onSetShakeAction: (ShakeAction) -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenDefaultAssistantSettings: () -> Unit,
    onMicPermissionResult: (Boolean) -> Unit,
    onNotificationPermissionResult: (Boolean) -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    var wakeWordDraft by remember { mutableStateOf(uiState.wakeWordPhrase) }
    var wakeWordSavedFeedback by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(uiState.wakeWordPhrase) {
        wakeWordDraft = uiState.wakeWordPhrase
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onMicPermissionResult(granted)
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onNotificationPermissionResult(granted)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(NavyBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Settings",
            style = MaterialTheme.typography.headlineMedium,
            color = TextPrimary
        )
        Text(
            text = "Voice, language, custom wake word & privacy",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )
        Spacer(modifier = Modifier.height(4.dp))

        SettingsCard(title = "Language") {
            SettingInfoRow("Voice & Speech Language", "English")
        }

        SettingsCard(title = "Voice & Speech") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Text-to-Speech", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text(
                        if (uiState.isTtsAvailable) {
                            "Speak assistant confirmations aloud"
                        } else {
                            "TTS engine unavailable on this device"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
                Switch(
                    checked = uiState.ttsEnabled,
                    onCheckedChange = onSetTtsEnabled,
                    colors = SwitchDefaults.colors(checkedThumbColor = NavyBackground, checkedTrackColor = CyanAccent)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Speech Speed: ${String.format(Locale.US, "%.1fx", uiState.speechRate)}",
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary
            )
            Slider(
                value = uiState.speechRate,
                onValueChange = onSetSpeechRate,
                valueRange = 0.6f..1.6f,
                colors = SliderDefaults.colors(thumbColor = CyanAccent, activeTrackColor = CyanAccent)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Assistant Voice",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VoiceGender.entries.forEach { gender ->
                    val selected = uiState.voiceGender == gender
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) CyanAccent.copy(alpha = 0.16f) else NavyBackground,
                        border = BorderStroke(1.dp, if (selected) CyanAccent else NavyBorder),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onSetVoiceGender(gender) }
                    ) {
                        Text(
                            text = gender.displayName,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) CyanGlow else TextSecondary,
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Wake Chime & Haptics", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text(
                        "Subtle sci-fi chime and vibration on wake word",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
                Switch(
                    checked = uiState.soundAndHapticsEnabled,
                    onCheckedChange = onSetSoundAndHaptics,
                    colors = SwitchDefaults.colors(checkedThumbColor = NavyBackground, checkedTrackColor = CyanAccent)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Shake Phone Action",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            Text(
                text = "Choose what happens when you shake the phone while VoiceOS is open",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ShakeAction.entries.forEach { action ->
                    val selected = uiState.shakeAction == action
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) CyanAccent.copy(alpha = 0.16f) else NavyBackground,
                        border = BorderStroke(1.dp, if (selected) CyanAccent else NavyBorder),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onSetShakeAction(action) }
                    ) {
                        Text(
                            text = action.displayName,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) CyanGlow else TextSecondary,
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp)
                        )
                    }
                }
            }
        }

        SettingsCard(title = "Custom Wake Word") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Enable Wake-Word Mode", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text(
                        "Offline Vosk engine (works without internet)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
                Switch(
                    checked = uiState.wakeWordEnabled,
                    onCheckedChange = { enabled ->
                        if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !uiState.hasNotificationPermission) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        onSetWakeWordEnabled(enabled)
                    },
                    colors = SwitchDefaults.colors(checkedThumbColor = NavyBackground, checkedTrackColor = CyanAccent)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            val wakeStatusColor = when (uiState.wakeWordStatus) {
                WakeWordStatus.ACTIVE -> SuccessGreen
                WakeWordStatus.STARTING -> WarningAmber
                WakeWordStatus.UNAVAILABLE, WakeWordStatus.ERROR -> ErrorRose
                WakeWordStatus.OFF -> TextSecondary
            }
            SettingInfoRow(
                label = "Wake-Word Status",
                value = uiState.wakeWordStatus.label,
                valueColor = wakeStatusColor
            )
            uiState.wakeWordStatusMessage?.let { msg ->
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ErrorRose
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = wakeWordDraft,
                onValueChange = {
                    wakeWordDraft = it
                    wakeWordSavedFeedback = null
                },
                label = { Text("Wake Phrase", color = TextSecondary) },
                placeholder = { Text(VoiceSettings.DEFAULT_WAKE_WORD, color = TextMuted) },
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

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        onSaveWakeWordPhrase(wakeWordDraft)
                        wakeWordSavedFeedback = "Saved \"${wakeWordDraft.trim().ifEmpty { VoiceSettings.DEFAULT_WAKE_WORD }}\""
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CyanAccent,
                        contentColor = NavyBackground
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Save Wake Word")
                }
                OutlinedButton(
                    onClick = {
                        wakeWordDraft = VoiceSettings.DEFAULT_WAKE_WORD
                        onSaveWakeWordPhrase(VoiceSettings.DEFAULT_WAKE_WORD)
                        wakeWordSavedFeedback = "Reset to \"${VoiceSettings.DEFAULT_WAKE_WORD}\""
                    },
                    border = BorderStroke(1.dp, NavyBorder)
                ) {
                    Text("Reset", color = TextSecondary)
                }
            }

            wakeWordSavedFeedback?.let { feedback ->
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = feedback,
                    style = MaterialTheme.typography.labelMedium,
                    color = SuccessGreen
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Shake Flashlight Everywhere", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text(
                        "Allow 3-shake flashlight while Wake-Word service is active",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
                Switch(
                    checked = uiState.backgroundShakeFlashlight,
                    onCheckedChange = onSetBackgroundShakeFlashlight,
                    colors = SwitchDefaults.colors(checkedThumbColor = NavyBackground, checkedTrackColor = CyanAccent)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Floating Aurora Mini-Orb", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text(
                        "Draggable orb over other apps for 1-tap voice control",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
                Switch(
                    checked = uiState.floatingOrbEnabled,
                    onCheckedChange = onSetFloatingOrbEnabled,
                    colors = SwitchDefaults.colors(checkedThumbColor = NavyBackground, checkedTrackColor = CyanAccent)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Home Quick Command Chips", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text(
                        "Show 1-tap frosted command pills above the Home dock",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
                Switch(
                    checked = uiState.showQuickCommandChips,
                    onCheckedChange = onSetShowQuickCommandChips,
                    colors = SwitchDefaults.colors(checkedThumbColor = NavyBackground, checkedTrackColor = CyanAccent)
                )
            }
        }

        SettingsCard(title = "Hands-Free Screen Control") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Accessibility Service",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = if (uiState.isAccessibilityEnabled) {
                            "Enabled — Scroll, Back, Tap, Screenshot & Read Screen active"
                        } else {
                            "Off — Enable \"VoiceOS Screen Control\" to control other apps"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (uiState.isAccessibilityEnabled) SuccessGreen else TextSecondary
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onOpenAccessibilitySettings,
                border = BorderStroke(1.dp, CyanAccent),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (uiState.isAccessibilityEnabled) "Manage Accessibility" else "Enable Screen Control",
                    color = CyanAccent
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = onOpenDefaultAssistantSettings,
                border = BorderStroke(1.dp, NavyBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Set as Phone Default Assistant (Zero Battery)",
                    color = TextPrimary
                )
            }
        }

        SettingsCard(title = "Permissions & Data") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Microphone Permission", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    Text(
                        text = if (uiState.hasMicPermission) "Granted" else "Not granted",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (uiState.hasMicPermission) SuccessGreen else ErrorRose
                    )
                }
                if (!uiState.hasMicPermission) {
                    TextButton(onClick = { micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) }) {
                        Text("Grant", color = CyanAccent)
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            SettingInfoRow(
                "Speech Recognizer",
                if (uiState.isSpeechAvailable) "Available" else "Unavailable"
            )
            Spacer(modifier = Modifier.height(8.dp))
            SettingInfoRow(
                "Text-to-Speech",
                when {
                    !uiState.isTtsAvailable -> "Unavailable"
                    uiState.isTtsReady -> "Ready"
                    else -> "Initializing"
                }
            )
            Spacer(modifier = Modifier.height(8.dp))
            SettingInfoRow("Audio Storage", "No raw recordings stored")
            Spacer(modifier = Modifier.height(8.dp))
            SettingInfoRow("Theme", "Futuristic Dark")
            Spacer(modifier = Modifier.height(8.dp))
            SettingInfoRow("App Version", BuildConfig.VERSION_NAME)
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onClearHistory,
                border = BorderStroke(1.dp, NavyBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Clear Command History", color = TextPrimary)
            }
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = NavySurface),
        border = BorderStroke(1.dp, NavyBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = CyanAccent
            )
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun SettingInfoRow(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color = TextSecondary
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
        Text(text = value, style = MaterialTheme.typography.bodyMedium, color = valueColor)
    }
}

@Preview(showBackground = true)
@Composable
private fun SettingsScreenPreview() {
    VoiceOSTheme {
        SettingsScreen(
            uiState = VoiceOSUiState(),
            onSelectLanguage = {},
            onSetTtsEnabled = {},
            onSetSpeechRate = {},
            onSetVoiceGender = {},
            onSetSoundAndHaptics = {},
            onSetWakeWordEnabled = {},
            onSaveWakeWordPhrase = {},
            onSetBackgroundShakeFlashlight = {},
            onSetFloatingOrbEnabled = {},
            onSetShakeAction = {},
            onOpenAccessibilitySettings = {},
            onOpenDefaultAssistantSettings = {},
            onMicPermissionResult = {},
            onNotificationPermissionResult = {},
            onClearHistory = {}
        )
    }
}
