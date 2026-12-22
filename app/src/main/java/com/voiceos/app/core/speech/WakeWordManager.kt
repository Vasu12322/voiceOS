package com.voiceos.app.core.speech

import android.content.Context
import android.content.Intent
import android.speech.SpeechRecognizer
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

enum class WakeWordStatus(val label: String) {
    OFF("Off"),
    STARTING("Starting"),
    ACTIVE("Active"),
    UNAVAILABLE("Unavailable"),
    ERROR("Error")
}

sealed interface WakeWordDetection {
    data object WakeOnly : WakeWordDetection
    data class WithCommand(val commandText: String) : WakeWordDetection
}

object WakeWordMatcher {

    fun match(spokenText: String, wakeWord: String): WakeWordDetection? {
        val cleanSpoken = normalize(spokenText)
        val cleanWake = normalize(wakeWord)
        if (cleanSpoken.isEmpty() || cleanWake.isEmpty()) return null

        val index = cleanSpoken.indexOf(cleanWake)
        if (index < 0) return null

        val after = cleanSpoken.substring(index + cleanWake.length).trim()
        return if (after.isEmpty()) {
            WakeWordDetection.WakeOnly
        } else {
            WakeWordDetection.WithCommand(after)
        }
    }

    private fun normalize(text: String): String =
        text.trim()
            .lowercase(Locale.ROOT)
            .replace(Regex("[.,!?\"'।]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
}

object WakeWordBus {
    private val _status = MutableStateFlow(WakeWordStatus.OFF)
    val status: StateFlow<WakeWordStatus> = _status.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _detections = MutableSharedFlow<WakeWordDetection>(extraBufferCapacity = 4)
    val detections: SharedFlow<WakeWordDetection> = _detections.asSharedFlow()

    fun updateStatus(status: WakeWordStatus, message: String? = null) {
        _status.value = status
        _statusMessage.value = message
    }

    fun emitDetection(detection: WakeWordDetection) {
        _detections.tryEmit(detection)
    }
}

class WakeWordManager(private val context: Context) {

    val isEngineAvailable: Boolean
        get() = true

    fun start(wakeWord: String, language: VoiceLanguage, backgroundShake: Boolean = false) {
        if (!isEngineAvailable) {
            WakeWordBus.updateStatus(
                WakeWordStatus.UNAVAILABLE,
                "Speech recognition service is unavailable on this device."
            )
            return
        }

        val intent = Intent(context, WakeWordService::class.java).apply {
            action = WakeWordService.ACTION_START
            putExtra(WakeWordService.EXTRA_WAKE_WORD, wakeWord)
            putExtra(WakeWordService.EXTRA_LANGUAGE_TAG, language.localeTag)
            putExtra(WakeWordService.EXTRA_BG_SHAKE, backgroundShake)
        }
        ContextCompat.startForegroundService(context, intent)
    }

    fun updateWakeWord(wakeWord: String, language: VoiceLanguage, backgroundShake: Boolean = false) {
        if (WakeWordBus.status.value == WakeWordStatus.ACTIVE ||
            WakeWordBus.status.value == WakeWordStatus.STARTING
        ) {
            val intent = Intent(context, WakeWordService::class.java).apply {
                action = WakeWordService.ACTION_UPDATE_WAKE_WORD
                putExtra(WakeWordService.EXTRA_WAKE_WORD, wakeWord)
                putExtra(WakeWordService.EXTRA_LANGUAGE_TAG, language.localeTag)
                putExtra(WakeWordService.EXTRA_BG_SHAKE, backgroundShake)
            }
            ContextCompat.startForegroundService(context, intent)
        }
    }

    fun stop() {
        val intent = Intent(context, WakeWordService::class.java).apply {
            action = WakeWordService.ACTION_STOP
        }
        context.startService(intent)
        WakeWordBus.updateStatus(WakeWordStatus.OFF)
    }
}
