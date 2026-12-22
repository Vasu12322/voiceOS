package com.voiceos.app

import android.Manifest
import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.voiceos.app.core.accessibility.VoiceOSAccessibilityService
import com.voiceos.app.core.commands.CommandAction
import com.voiceos.app.core.commands.CommandParser
import com.voiceos.app.core.commands.ParseOutcome
import com.voiceos.app.core.commands.ParsedCommand
import com.voiceos.app.core.commands.RingerModeTarget
import com.voiceos.app.core.device.ContactActionKind
import com.voiceos.app.core.device.ContactMatch
import com.voiceos.app.core.device.DeviceActionExecutor
import com.voiceos.app.core.device.ExecutionResult
import com.voiceos.app.core.speech.SoundAndHapticHelper
import com.voiceos.app.core.speech.SpeechEvent
import com.voiceos.app.core.speech.SpeechRecognizerManager
import com.voiceos.app.core.speech.TextToSpeechManager
import com.voiceos.app.core.speech.VoiceLanguage
import com.voiceos.app.core.speech.WakeWordBus
import com.voiceos.app.core.speech.WakeWordDetection
import com.voiceos.app.core.speech.WakeWordManager
import com.voiceos.app.core.speech.WakeWordStatus
import com.voiceos.app.data.CommandHistoryEntity
import com.voiceos.app.data.NoteEntity
import com.voiceos.app.data.RoutineEntity
import com.voiceos.app.data.ShakeAction
import com.voiceos.app.data.ShortcutEntity
import com.voiceos.app.data.VoiceGender
import com.voiceos.app.data.VoiceOSDatabase
import com.voiceos.app.data.VoiceSettings
import com.voiceos.app.data.VoiceSettingsStore
import com.voiceos.app.features.home.MicState
import com.voiceos.app.widget.FloatingOrbService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PendingContactConfirmation(
    val title: String,
    val message: String,
    val contactName: String,
    val matches: List<ContactMatch>,
    val actionKind: ContactActionKind,
    val prefillMessage: String?,
    val actionName: String,
    val rawCommand: String,
    val detectedLanguage: String
)

data class VoiceOSUiState(
    val micState: MicState = MicState.IDLE,
    val recognizedText: String = "Tap the microphone or type a command below.",
    val assistantResponse: String = "VoiceOS is ready to listen.",
    val selectedLanguage: VoiceLanguage = VoiceLanguage.ENGLISH,
    val ttsEnabled: Boolean = true,
    val speechRate: Float = 1.0f,
    val voiceGender: VoiceGender = VoiceGender.DEFAULT,
    val wakeWordEnabled: Boolean = false,
    val wakeWordPhrase: String = VoiceSettings.DEFAULT_WAKE_WORD,
    val wakeWordStatus: WakeWordStatus = WakeWordStatus.OFF,
    val wakeWordStatusMessage: String? = null,
    val shakeAction: ShakeAction = ShakeAction.OFF,
    val soundAndHapticsEnabled: Boolean = true,
    val floatingOrbEnabled: Boolean = false,
    val backgroundShakeFlashlight: Boolean = false,
    val showQuickCommandChips: Boolean = true,
    val canUndo: Boolean = false,
    val undoLabel: String? = null,
    val hasOverlayPermission: Boolean = false,
    val hasMicPermission: Boolean = false,
    val hasNotificationPermission: Boolean = true,
    val isAccessibilityEnabled: Boolean = false,
    val isSpeechAvailable: Boolean = true,
    val isTtsReady: Boolean = false,
    val isTtsAvailable: Boolean = true,
    val rmsLevel: Float = 0f,
    val lastCommand: String = "No commands executed yet",
    val isFlashlightOn: Boolean = false,
    val pendingContactConfirmation: PendingContactConfirmation? = null,
    val shouldRequestContactsPermission: Boolean = false,
    val shouldRequestCallPhonePermission: Boolean = false
)

class VoiceOSViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val settingsStore = VoiceSettingsStore(appContext)
    private val initialSettings = settingsStore.load()

    private val speechManager = SpeechRecognizerManager(appContext)
    private val ttsManager = TextToSpeechManager(appContext)
    private val wakeWordManager = WakeWordManager(appContext)
    private val commandParser = CommandParser()
    private val deviceExecutor = DeviceActionExecutor(appContext)
    private val db = VoiceOSDatabase.getInstance(appContext)
    private val historyDao = db.commandHistoryDao()
    private val noteDao = db.noteDao()
    private val routineDao = db.routineDao()
    private val shortcutDao = db.shortcutDao()
    private var pendingContactsCommand: String? = null
    private var earlyMatchJob: Job? = null
    @Volatile
    private var handledEarlyPartial = false
    private var lastUndoableAction: UndoableAction? = null

    private data class UndoableAction(
        val label: String,
        val inverseAction: CommandAction
    )

    val historyItems: StateFlow<List<CommandHistoryEntity>> = historyDao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val notes: StateFlow<List<NoteEntity>> = noteDao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val routines: StateFlow<List<RoutineEntity>> = routineDao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val shortcuts: StateFlow<List<ShortcutEntity>> = shortcutDao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _uiState = MutableStateFlow(
        VoiceOSUiState(
            selectedLanguage = initialSettings.language,
            ttsEnabled = initialSettings.ttsEnabled,
            speechRate = initialSettings.speechRate,
            voiceGender = initialSettings.voiceGender,
            wakeWordEnabled = initialSettings.wakeWordEnabled,
            wakeWordPhrase = initialSettings.wakeWordPhrase,
            shakeAction = initialSettings.shakeAction,
            soundAndHapticsEnabled = initialSettings.soundAndHapticsEnabled,
            floatingOrbEnabled = initialSettings.floatingOrbEnabled,
            backgroundShakeFlashlight = initialSettings.backgroundShakeFlashlight,
            showQuickCommandChips = initialSettings.showQuickCommandChips,
            hasOverlayPermission = Settings.canDrawOverlays(appContext),
            hasMicPermission = checkMicPermission(),
            hasNotificationPermission = checkNotificationPermission(),
            isAccessibilityEnabled = VoiceOSAccessibilityService.isConnected.value,
            isSpeechAvailable = speechManager.isAvailable
        )
    )
    val uiState: StateFlow<VoiceOSUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            seedDefaultRoutines()
            deviceExecutor.warmUp()
        }
        viewModelScope.launch {
            speechManager.events.collect { event -> handleSpeechEvent(event) }
        }
        viewModelScope.launch {
            ttsManager.isReady.collect { ready ->
                _uiState.update { it.copy(isTtsReady = ready) }
            }
        }
        viewModelScope.launch {
            ttsManager.isAvailable.collect { available ->
                _uiState.update { it.copy(isTtsAvailable = available) }
            }
        }
        viewModelScope.launch {
            WakeWordBus.status.collect { status ->
                _uiState.update { it.copy(wakeWordStatus = status) }
            }
        }
        viewModelScope.launch {
            WakeWordBus.statusMessage.collect { message ->
                _uiState.update { it.copy(wakeWordStatusMessage = message) }
            }
        }
        viewModelScope.launch {
            VoiceOSAccessibilityService.isConnected.collect { connected ->
                _uiState.update { it.copy(isAccessibilityEnabled = connected) }
            }
        }
        viewModelScope.launch {
            WakeWordBus.detections.collect { detection ->
                when (detection) {
                    WakeWordDetection.WakeOnly -> {
                        speakIfEnabled("Yes?")
                        startListening()
                    }
                    is WakeWordDetection.WithCommand -> {
                        processRecognizedCommand(detection.commandText)
                    }
                }
            }
        }
    }

    fun refreshPermissions() {
        _uiState.update {
            it.copy(
                hasMicPermission = checkMicPermission(),
                hasNotificationPermission = checkNotificationPermission(),
                hasOverlayPermission = Settings.canDrawOverlays(appContext),
                isSpeechAvailable = speechManager.isAvailable
            )
        }
    }

    fun onMicPermissionResult(granted: Boolean) {
        _uiState.update { it.copy(hasMicPermission = granted) }
        if (granted) {
            startListening()
        } else {
            _uiState.update {
                it.copy(
                    micState = MicState.ERROR,
                    assistantResponse = "Microphone permission denied. Please allow microphone access to use voice commands."
                )
            }
        }
    }

    fun onNotificationPermissionResult(granted: Boolean) {
        _uiState.update { it.copy(hasNotificationPermission = granted) }
    }

    fun onContactsPermissionResult(granted: Boolean) {
        _uiState.update { it.copy(shouldRequestContactsPermission = false) }
        val command = pendingContactsCommand ?: return
        pendingContactsCommand = null
        processRecognizedCommand(command, allowContactsPrompt = false)
    }

    fun onCallPhonePermissionResult(@Suppress("UNUSED_PARAMETER") granted: Boolean) {
        _uiState.update { it.copy(shouldRequestCallPhonePermission = false) }
        val command = pendingContactsCommand ?: return
        pendingContactsCommand = null
        processRecognizedCommand(command, allowContactsPrompt = false, allowCallPrompt = false)
    }

    fun toggleListening() {
        val current = _uiState.value.micState
        if (current == MicState.LISTENING) {
            speechManager.stopListening()
            _uiState.update {
                it.copy(micState = MicState.PROCESSING, rmsLevel = 0f)
            }
        } else {
            startListening()
        }
    }

    fun startListeningFromExternalTrigger() {
        if (_uiState.value.micState != MicState.LISTENING && _uiState.value.hasMicPermission) {
            startListening()
        }
    }

    private fun startListening() {
        refreshPermissions()
        val state = _uiState.value
        if (!state.hasMicPermission) {
            _uiState.update {
                it.copy(
                    micState = MicState.ERROR,
                    assistantResponse = "Microphone permission is required before listening."
                )
            }
            return
        }
        if (!state.isSpeechAvailable) {
            _uiState.update {
                it.copy(
                    micState = MicState.ERROR,
                    assistantResponse = "Speech recognition service is not available on this device. You can still type commands below."
                )
            }
            return
        }

        ttsManager.stop()
        earlyMatchJob?.cancel()
        handledEarlyPartial = false
        if (state.soundAndHapticsEnabled) {
            SoundAndHapticHelper.vibratePulse(appContext, 35L)
        }
        _uiState.update {
            it.copy(
                micState = MicState.LISTENING,
                recognizedText = "Listening...",
                assistantResponse = "Speak a command in ${state.selectedLanguage.displayName}.",
                rmsLevel = 0.2f
            )
        }
        speechManager.startListening(state.selectedLanguage)
    }

    fun submitTextCommand(rawText: String) {
        val cleaned = rawText.trim()
        if (cleaned.isEmpty()) return
        processRecognizedCommand(cleaned)
    }

    fun setLanguage(language: VoiceLanguage) {
        settingsStore.saveLanguage(language)
        _uiState.update { it.copy(selectedLanguage = language) }
        if (_uiState.value.wakeWordEnabled) {
            wakeWordManager.updateWakeWord(_uiState.value.wakeWordPhrase, language)
        }
    }

    fun setTtsEnabled(enabled: Boolean) {
        settingsStore.saveTtsEnabled(enabled)
        _uiState.update { it.copy(ttsEnabled = enabled) }
        if (!enabled) ttsManager.stop()
    }

    fun setSpeechRate(rate: Float) {
        val clamped = rate.coerceIn(0.6f, 1.6f)
        settingsStore.saveSpeechRate(clamped)
        _uiState.update { it.copy(speechRate = clamped) }
    }

    fun setVoiceGender(gender: VoiceGender) {
        settingsStore.saveVoiceGender(gender)
        _uiState.update { it.copy(voiceGender = gender) }
        speakIfEnabled("${gender.displayName} voice selected.")
    }

    fun setWakeWordEnabled(enabled: Boolean) {
        refreshPermissions()
        val state = _uiState.value
        if (enabled && !state.hasMicPermission) {
            settingsStore.saveWakeWordEnabled(false)
            _uiState.update {
                it.copy(
                    wakeWordEnabled = false,
                    wakeWordStatus = WakeWordStatus.ERROR,
                    wakeWordStatusMessage = "Microphone permission is required for wake-word mode."
                )
            }
            return
        }

        settingsStore.saveWakeWordEnabled(enabled)
        _uiState.update { it.copy(wakeWordEnabled = enabled) }
        if (enabled) {
            wakeWordManager.start(state.wakeWordPhrase, state.selectedLanguage, state.backgroundShakeFlashlight)
        } else {
            wakeWordManager.stop()
        }
    }

    fun updateWakeWordPhrase(newPhrase: String) {
        val saved = settingsStore.saveWakeWordPhrase(newPhrase)
        _uiState.update { it.copy(wakeWordPhrase = saved) }
        if (_uiState.value.wakeWordEnabled) {
            wakeWordManager.updateWakeWord(saved, _uiState.value.selectedLanguage, _uiState.value.backgroundShakeFlashlight)
        }
    }

    fun setShakeAction(action: ShakeAction) {
        settingsStore.saveShakeAction(action)
        _uiState.update { it.copy(shakeAction = action) }
    }

    fun setSoundAndHapticsEnabled(enabled: Boolean) {
        settingsStore.saveSoundAndHaptics(enabled)
        _uiState.update { it.copy(soundAndHapticsEnabled = enabled) }
    }

    fun setBackgroundShakeFlashlight(enabled: Boolean) {
        settingsStore.saveBackgroundShakeFlashlight(enabled)
        _uiState.update { it.copy(backgroundShakeFlashlight = enabled) }
        if (_uiState.value.wakeWordEnabled) {
            wakeWordManager.updateWakeWord(_uiState.value.wakeWordPhrase, _uiState.value.selectedLanguage, enabled)
        }
    }

    fun setShowQuickCommandChips(enabled: Boolean) {
        settingsStore.saveShowQuickCommandChips(enabled)
        _uiState.update { it.copy(showQuickCommandChips = enabled) }
    }

    fun undoLastAction() {
        val undoable = lastUndoableAction
        if (undoable == null) {
            val msg = "Nothing to undo."
            _uiState.update { it.copy(micState = MicState.ERROR, assistantResponse = msg, canUndo = false, undoLabel = null) }
            speakIfEnabled(msg)
            return
        }
        lastUndoableAction = null
        _uiState.update { it.copy(micState = MicState.EXECUTING, canUndo = false, undoLabel = null) }
        viewModelScope.launch(Dispatchers.IO) {
            when (val exec = deviceExecutor.execute(undoable.inverseAction, allowContactsPrompt = false, allowCallPrompt = false)) {
                is ExecutionResult.Success -> {
                    val response = "Undid: ${exec.message}"
                    _uiState.update {
                        it.copy(
                            micState = MicState.SUCCESS,
                            assistantResponse = response,
                            lastCommand = "Undo → ${undoable.label}",
                            isFlashlightOn = when (undoable.inverseAction) {
                                CommandAction.FlashlightOn -> true
                                CommandAction.FlashlightOff -> false
                                else -> it.isFlashlightOn
                            }
                        )
                    }
                    speakIfEnabled(response)
                    saveHistory("Undo (${undoable.label})", "English", undoable.inverseAction.actionName, response, true)
                }
                is ExecutionResult.Failure -> {
                    _uiState.update { it.copy(micState = MicState.ERROR, assistantResponse = exec.message) }
                    speakIfEnabled(exec.message)
                }
                else -> Unit
            }
        }
    }

    fun setFloatingOrbEnabled(enabled: Boolean) {
        if (enabled && !Settings.canDrawOverlays(appContext)) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:${appContext.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            appContext.startActivity(intent)
            return
        }
        settingsStore.saveFloatingOrb(enabled)
        _uiState.update { it.copy(floatingOrbEnabled = enabled, hasOverlayPermission = Settings.canDrawOverlays(appContext)) }
        if (enabled) {
            FloatingOrbService.start(appContext)
        } else {
            FloatingOrbService.stop(appContext)
        }
    }

    fun openDefaultAssistantSettings() {
        try {
            val intent = Intent(Settings.ACTION_VOICE_INPUT_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            appContext.startActivity(intent)
        } catch (_: Exception) {
            openAccessibilitySettings()
        }
    }

    fun addShortcut(phrase: String, targetCommand: String) {
        val cleanPhrase = phrase.trim()
        val cleanTarget = targetCommand.trim()
        if (cleanPhrase.isEmpty() || cleanTarget.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            shortcutDao.insert(ShortcutEntity(phrase = cleanPhrase, targetCommand = cleanTarget))
        }
    }

    fun deleteShortcut(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            shortcutDao.deleteById(id)
        }
    }

    fun openAccessibilitySettings() {
        com.voiceos.app.core.device.ScreenController(appContext).openAccessibilitySettings()
    }

    fun confirmPendingContactAction(selectedPhoneNumber: String? = null) {
        val pending = _uiState.value.pendingContactConfirmation ?: return
        val phoneToUse = selectedPhoneNumber ?: pending.matches.firstOrNull()?.phoneNumber
        _uiState.update { it.copy(pendingContactConfirmation = null, micState = MicState.EXECUTING) }
        val result = deviceExecutor.confirmContactAction(
            actionKind = pending.actionKind,
            phoneNumber = phoneToUse,
            prefillMessage = pending.prefillMessage
        )
        when (result) {
            is ExecutionResult.Success -> {
                _uiState.update {
                    it.copy(
                        micState = MicState.SUCCESS,
                        assistantResponse = result.message,
                        lastCommand = "${pending.rawCommand} → ${pending.actionName}"
                    )
                }
                speakIfEnabled(result.message)
                saveHistory(pending.rawCommand, pending.detectedLanguage, pending.actionName, result.message, true)
                if (result.autoSendPending) {
                    scheduleAutoSend()
                }
            }
            is ExecutionResult.Failure -> {
                _uiState.update {
                    it.copy(
                        micState = MicState.ERROR,
                        assistantResponse = result.message
                    )
                }
                speakIfEnabled(result.message)
                saveHistory(pending.rawCommand, pending.detectedLanguage, pending.actionName, result.message, false)
            }
            else -> Unit
        }
    }

    fun dismissPendingContactAction() {
        val pending = _uiState.value.pendingContactConfirmation ?: return
        _uiState.update {
            it.copy(
                pendingContactConfirmation = null,
                micState = MicState.IDLE,
                assistantResponse = "Action cancelled."
            )
        }
        saveHistory(pending.rawCommand, pending.detectedLanguage, pending.actionName, "Cancelled by user", false)
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            historyDao.deleteById(id)
        }
    }

    fun clearHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            historyDao.clearAll()
        }
    }

    fun toggleFlashlightTile() {
        val next = !_uiState.value.isFlashlightOn
        submitTextCommand(if (next) "Turn on flashlight" else "Turn off flashlight")
    }

    fun addNoteFromUi(text: String) {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return
        handleAddNote("Add note $cleaned", "English", cleaned)
    }

    fun deleteNote(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            noteDao.deleteById(id)
        }
    }

    fun clearAllNotes() {
        viewModelScope.launch(Dispatchers.IO) {
            noteDao.clearAll()
        }
    }

    private fun handleSpeechEvent(event: SpeechEvent) {
        when (event) {
            SpeechEvent.Idle -> Unit
            SpeechEvent.ReadyForSpeech -> {
                _uiState.update {
                    it.copy(micState = MicState.LISTENING, recognizedText = "Listening...")
                }
            }
            SpeechEvent.BeginningOfSpeech -> {
                _uiState.update {
                    it.copy(micState = MicState.LISTENING, rmsLevel = 0.35f)
                }
            }
            is SpeechEvent.RmsChanged -> {
                val normalized = ((event.rmsDb + 2f) / 12f).coerceIn(0.1f, 1f)
                _uiState.update { it.copy(rmsLevel = normalized) }
            }
            is SpeechEvent.PartialResult -> {
                _uiState.update { it.copy(recognizedText = event.text) }
                scheduleEarlyPartialExecution(event.text)
            }
            is SpeechEvent.FinalResult -> {
                earlyMatchJob?.cancel()
                if (handledEarlyPartial) {
                    handledEarlyPartial = false
                    return
                }
                processRecognizedCommand(event.text)
            }
            is SpeechEvent.Error -> {
                earlyMatchJob?.cancel()
                if (handledEarlyPartial) {
                    handledEarlyPartial = false
                    return
                }
                _uiState.update {
                    it.copy(
                        micState = MicState.ERROR,
                        rmsLevel = 0f,
                        assistantResponse = event.message
                    )
                }
            }
        }
    }

    private fun scheduleEarlyPartialExecution(partialText: String) {
        earlyMatchJob?.cancel()
        val outcome = commandParser.parse(partialText)
        if (outcome !is ParseOutcome.Matched) return
        val action = outcome.command.action
        // Wait 450ms for static/navigation/app-open commands so longer phrases like
        // "Open YouTube and search for ..." are not cut off prematurely.
        val isFastEligible = action !is CommandAction.SearchWeb &&
            action !is CommandAction.SearchInApp &&
            action !is CommandAction.SendSms &&
            action !is CommandAction.SendWhatsApp &&
            action !is CommandAction.SendEmail &&
            action !is CommandAction.AddNote &&
            action !is CommandAction.AddCalendarEvent &&
            action !is CommandAction.Calculate &&
            action !is CommandAction.NavigateTo &&
            action !is CommandAction.FindNearby
        if (!isFastEligible) return

        earlyMatchJob = viewModelScope.launch {
            delay(350L)
            if (_uiState.value.micState == MicState.LISTENING && !handledEarlyPartial) {
                handledEarlyPartial = true
                speechManager.cancel()
                processRecognizedCommand(partialText)
            }
        }
    }

    private fun processRecognizedCommand(
        commandText: String,
        allowContactsPrompt: Boolean = true,
        allowCallPrompt: Boolean = true,
        allowShortcutLookup: Boolean = true
    ) {
        // Voice confirmation for pending contact actions
        if (_uiState.value.pendingContactConfirmation != null) {
            val lower = commandText.trim().lowercase()
            if (lower in setOf("yes", "confirm", "send", "ok", "okay", "proceed", "open it")) {
                confirmPendingContactAction()
                return
            }
            if (lower in setOf("no", "cancel", "stop", "nevermind", "abort")) {
                dismissPendingContactAction()
                return
            }
        }

        if (allowShortcutLookup) {
            viewModelScope.launch(Dispatchers.IO) {
                val custom = shortcutDao.findByPhrase(commandText.trim())
                if (custom != null) {
                    processRecognizedCommand(
                        commandText = custom.targetCommand,
                        allowContactsPrompt = allowContactsPrompt,
                        allowCallPrompt = allowCallPrompt,
                        allowShortcutLookup = false
                    )
                    return@launch
                }
                executeParsedCommand(commandText, allowContactsPrompt, allowCallPrompt)
            }
            return
        }

        executeParsedCommand(commandText, allowContactsPrompt, allowCallPrompt)
    }

    private fun executeParsedCommand(
        commandText: String,
        allowContactsPrompt: Boolean,
        allowCallPrompt: Boolean
    ) {

        _uiState.update {
            it.copy(
                micState = MicState.PROCESSING,
                rmsLevel = 0f,
                recognizedText = commandText
            )
        }

        // Check for multi-step chained commands ("Turn on flashlight and open YouTube")
        val chainedCommands = parseChainedCommands(commandText)
        if (chainedCommands != null) {
            executeChainedCommands(commandText, chainedCommands, allowContactsPrompt, allowCallPrompt)
            return
        }

        when (val outcome = commandParser.parse(commandText)) {
            is ParseOutcome.Matched -> {
                val parsed = outcome.command
                when (val action = parsed.action) {
                    CommandAction.UndoLastAction -> {
                        undoLastAction()
                        return
                    }
                    CommandAction.RepeatLastResponse -> {
                        val last = _uiState.value.assistantResponse
                        _uiState.update { it.copy(micState = MicState.SUCCESS) }
                        speakIfEnabled(last)
                        return
                    }
                    is CommandAction.AddNote -> {
                        handleAddNote(commandText, parsed.detectedLanguage.label, action.text)
                        return
                    }
                    CommandAction.ReadNotes -> {
                        handleReadNotes(commandText, parsed.detectedLanguage.label)
                        return
                    }
                    CommandAction.ClearNotes -> {
                        handleClearNotes(commandText, parsed.detectedLanguage.label)
                        return
                    }
                    is CommandAction.RunRoutine -> {
                        handleRunRoutine(commandText, parsed.detectedLanguage.label, action.routineName)
                        return
                    }
                    else -> Unit
                }

                _uiState.update { it.copy(micState = MicState.EXECUTING) }
                viewModelScope.launch(Dispatchers.IO) {
                    val exec = deviceExecutor.execute(parsed.action, allowContactsPrompt, allowCallPrompt)
                    when (exec) {
                        is ExecutionResult.Success -> {
                            val undoable = computeUndoableAction(parsed.action)
                            if (undoable != null) {
                                lastUndoableAction = undoable
                            }
                            _uiState.update {
                                it.copy(
                                    micState = MicState.SUCCESS,
                                    assistantResponse = exec.message,
                                    lastCommand = "$commandText → ${parsed.action.actionName}",
                                    canUndo = lastUndoableAction != null,
                                    undoLabel = lastUndoableAction?.label,
                                    isFlashlightOn = when (parsed.action) {
                                        CommandAction.FlashlightOn -> true
                                        CommandAction.FlashlightOff -> false
                                        else -> it.isFlashlightOn
                                    }
                                )
                            }
                            speakIfEnabled(exec.message)
                            saveHistory(
                                recognizedText = commandText,
                                detectedLanguage = parsed.detectedLanguage.label,
                                actionName = parsed.action.actionName,
                                executionResult = exec.message,
                                isSuccess = true
                            )
                            if (exec.autoSendPending) {
                                scheduleAutoSend()
                            }
                        }
                        is ExecutionResult.Failure -> {
                            _uiState.update {
                                it.copy(
                                    micState = MicState.ERROR,
                                    assistantResponse = exec.message,
                                    lastCommand = "$commandText → FAILED"
                                )
                            }
                            speakIfEnabled(exec.message)
                            saveHistory(
                                recognizedText = commandText,
                                detectedLanguage = parsed.detectedLanguage.label,
                                actionName = parsed.action.actionName,
                                executionResult = exec.message,
                                isSuccess = false
                            )
                        }
                        is ExecutionResult.ContactsPermissionRequired -> {
                            pendingContactsCommand = commandText
                            _uiState.update {
                                it.copy(
                                    micState = MicState.IDLE,
                                    assistantResponse = "Please grant Contacts permission to look up \"${exec.queryName}\".",
                                    shouldRequestContactsPermission = true
                                )
                            }
                        }
                        is ExecutionResult.CallPhonePermissionRequired -> {
                            pendingContactsCommand = commandText
                            _uiState.update {
                                it.copy(
                                    micState = MicState.IDLE,
                                    assistantResponse = "Please grant Phone permission to call \"${exec.queryName}\" directly.",
                                    shouldRequestCallPhonePermission = true
                                )
                            }
                        }
                        is ExecutionResult.ConfirmationRequired -> {
                            _uiState.update {
                                it.copy(
                                    micState = MicState.IDLE,
                                    assistantResponse = exec.message,
                                    pendingContactConfirmation = PendingContactConfirmation(
                                        title = exec.title,
                                        message = exec.message,
                                        contactName = exec.contactName,
                                        matches = exec.matches,
                                        actionKind = exec.actionKind,
                                        prefillMessage = exec.prefillMessage,
                                        actionName = parsed.action.actionName,
                                        rawCommand = commandText,
                                        detectedLanguage = parsed.detectedLanguage.label
                                    )
                                )
                            }
                            speakIfEnabled(exec.message)
                        }
                    }
                }
            }
            is ParseOutcome.Ambiguous -> {
                _uiState.update {
                    it.copy(
                        micState = MicState.ERROR,
                        assistantResponse = outcome.reason
                    )
                }
                speakIfEnabled(outcome.reason)
                saveHistory(commandText, "Unknown", "AMBIGUOUS", outcome.reason, false)
            }
            is ParseOutcome.Unrecognized -> {
                val response = "Sorry, I didn't recognize \"$commandText\". Check the Commands tab for supported phrases."
                _uiState.update {
                    it.copy(
                        micState = MicState.ERROR,
                        assistantResponse = response,
                        lastCommand = "$commandText → UNRECOGNIZED"
                    )
                }
                speakIfEnabled(response)
                saveHistory(commandText, "Unknown", "UNRECOGNIZED", response, false)
            }
        }
    }

    private fun parseChainedCommands(commandText: String): List<ParsedCommand>? {
        val parts = commandText
            .split(Regex("\\s+(?:and then|then|and)\\s+", RegexOption.IGNORE_CASE))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        if (parts.size < 2) return null

        val parsed = mutableListOf<ParsedCommand>()
        for (part in parts) {
            when (val outcome = commandParser.parse(part)) {
                is ParseOutcome.Matched -> parsed.add(outcome.command)
                else -> return null
            }
        }
        return parsed
    }

    private fun executeChainedCommands(
        rawCommandText: String,
        steps: List<ParsedCommand>,
        allowContactsPrompt: Boolean,
        allowCallPrompt: Boolean
    ) {
        _uiState.update { it.copy(micState = MicState.EXECUTING) }
        viewModelScope.launch(Dispatchers.IO) {
            val summaries = mutableListOf<String>()
            var allSucceeded = true
            var flashlightState = _uiState.value.isFlashlightOn

            for ((idx, step) in steps.withIndex()) {
                when (val action = step.action) {
                    CommandAction.RepeatLastResponse -> summaries.add(_uiState.value.assistantResponse)
                    CommandAction.UndoLastAction -> {
                        val u = lastUndoableAction
                        if (u != null) {
                            lastUndoableAction = null
                            val res = deviceExecutor.execute(u.inverseAction, false, false)
                            if (res is ExecutionResult.Success) {
                                summaries.add("Undid: ${res.message}")
                            }
                        }
                    }
                    is CommandAction.AddNote -> {
                        noteDao.insert(NoteEntity(content = action.text))
                        summaries.add("Saved note")
                    }
                    CommandAction.ClearNotes -> {
                        noteDao.clearAll()
                        summaries.add("Cleared notes")
                    }
                    else -> {
                        val exec = deviceExecutor.execute(action, allowContactsPrompt, allowCallPrompt)
                        when (exec) {
                            is ExecutionResult.Success -> {
                                summaries.add(exec.message)
                                computeUndoableAction(action)?.let { lastUndoableAction = it }
                                if (action == CommandAction.FlashlightOn) flashlightState = true
                                if (action == CommandAction.FlashlightOff) flashlightState = false
                            }
                            is ExecutionResult.Failure -> {
                                allSucceeded = false
                                summaries.add(exec.message)
                            }
                            else -> summaries.add("Follow-up needed")
                        }
                    }
                }
                if (idx < steps.lastIndex) {
                    delay(250L)
                }
            }

            val combinedMessage = summaries.joinToString(" • ")
            _uiState.update {
                it.copy(
                    micState = if (allSucceeded) MicState.SUCCESS else MicState.ERROR,
                    assistantResponse = combinedMessage,
                    lastCommand = "$rawCommandText → ${steps.size} steps",
                    isFlashlightOn = flashlightState,
                    canUndo = lastUndoableAction != null,
                    undoLabel = lastUndoableAction?.label
                )
            }
            speakIfEnabled(combinedMessage)
            saveHistory(
                recognizedText = rawCommandText,
                detectedLanguage = "English",
                actionName = "CHAINED_${steps.size}_STEPS",
                executionResult = combinedMessage,
                isSuccess = allSucceeded
            )
        }
    }

    private fun computeUndoableAction(action: CommandAction): UndoableAction? = when (action) {
        CommandAction.FlashlightOn -> UndoableAction("Turn off flashlight", CommandAction.FlashlightOff)
        CommandAction.FlashlightOff -> UndoableAction("Turn on flashlight", CommandAction.FlashlightOn)
        is CommandAction.SetDnd -> UndoableAction(
            label = if (action.enabled) "Turn off DND" else "Turn on DND",
            inverseAction = CommandAction.SetDnd(!action.enabled)
        )
        CommandAction.MediaPlayPause -> UndoableAction("Toggle playback", CommandAction.MediaPlayPause)
        CommandAction.VolumeUp -> UndoableAction("Lower volume", CommandAction.VolumeDown)
        CommandAction.VolumeDown -> UndoableAction("Raise volume", CommandAction.VolumeUp)
        CommandAction.VolumeMute -> UndoableAction("Restore volume (50%)", CommandAction.SetVolumePercent(50))
        is CommandAction.SetRingerMode -> if (action.mode != RingerModeTarget.NORMAL) {
            UndoableAction("Normal ringer", CommandAction.SetRingerMode(RingerModeTarget.NORMAL))
        } else null
        else -> null
    }

    private suspend fun seedDefaultRoutines() {
        if (routineDao.count() == 0) {
            routineDao.insert(RoutineEntity(name = "Study Mode", stepsPipeSeparated = "vibrate mode|set timer for 25 minutes"))
            routineDao.insert(RoutineEntity(name = "Morning Mode", stepsPipeSeparated = "check battery|what time is it|what is the date"))
            routineDao.insert(RoutineEntity(name = "Driving Mode", stepsPipeSeparated = "open google maps|play music"))
        }
    }

    private fun handleAddNote(rawCommand: String, language: String, text: String) {
        viewModelScope.launch(Dispatchers.IO) {
            noteDao.insert(NoteEntity(content = text))
            val msg = "Added \"$text\" to your notes."
            _uiState.update {
                it.copy(
                    micState = MicState.SUCCESS,
                    assistantResponse = msg,
                    lastCommand = "$rawCommand → ADD_NOTE"
                )
            }
            speakIfEnabled(msg)
            saveHistory(rawCommand, language, "ADD_NOTE", msg, true)
        }
    }

    private fun handleReadNotes(rawCommand: String, language: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val allNotes = noteDao.getAll()
            val msg = if (allNotes.isEmpty()) {
                "Your notes list is empty."
            } else {
                "You have ${allNotes.size} items: " + allNotes.take(5).joinToString(", ") { it.content }
            }
            _uiState.update {
                it.copy(
                    micState = MicState.SUCCESS,
                    assistantResponse = msg,
                    lastCommand = "$rawCommand → READ_NOTES"
                )
            }
            speakIfEnabled(msg)
            saveHistory(rawCommand, language, "READ_NOTES", msg, true)
        }
    }

    private fun handleClearNotes(rawCommand: String, language: String) {
        viewModelScope.launch(Dispatchers.IO) {
            noteDao.clearAll()
            val msg = "Cleared all your notes."
            _uiState.update {
                it.copy(
                    micState = MicState.SUCCESS,
                    assistantResponse = msg,
                    lastCommand = "$rawCommand → CLEAR_NOTES"
                )
            }
            speakIfEnabled(msg)
            saveHistory(rawCommand, language, "CLEAR_NOTES", msg, true)
        }
    }

    private fun handleRunRoutine(rawCommand: String, language: String, routineName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val routine = routineDao.findByName(routineName)
            if (routine == null) {
                val msg = "No routine named \"$routineName\" was found."
                _uiState.update {
                    it.copy(micState = MicState.ERROR, assistantResponse = msg)
                }
                speakIfEnabled(msg)
                saveHistory(rawCommand, language, "RUN_ROUTINE", msg, false)
                return@launch
            }

            val steps = routine.stepsPipeSeparated.split("|").map { it.trim() }.filter { it.isNotEmpty() }
            val summaries = mutableListOf<String>()
            steps.forEach { stepCmd ->
                val outcome = commandParser.parse(stepCmd)
                if (outcome is ParseOutcome.Matched) {
                    when (val exec = deviceExecutor.execute(outcome.command.action, allowContactsPrompt = false)) {
                        is ExecutionResult.Success -> summaries.add(exec.message)
                        is ExecutionResult.Failure -> summaries.add(exec.message)
                        else -> Unit
                    }
                }
            }
            val finalMsg = "${routine.name}: " + if (summaries.isEmpty()) "Completed." else summaries.joinToString(" ")
            _uiState.update {
                it.copy(
                    micState = MicState.SUCCESS,
                    assistantResponse = finalMsg,
                    lastCommand = "$rawCommand → RUN_ROUTINE"
                )
            }
            speakIfEnabled(finalMsg)
            saveHistory(rawCommand, language, "RUN_ROUTINE", finalMsg, true)
        }
    }

    private fun scheduleAutoSend() {
        viewModelScope.launch {
            kotlinx.coroutines.delay(600L)
            repeat(7) {
                val clicked = VoiceOSAccessibilityService.instance?.clickSendButton() == true
                if (clicked) return@launch
                kotlinx.coroutines.delay(250L)
            }
        }
    }

    private fun saveHistory(
        recognizedText: String,
        detectedLanguage: String,
        actionName: String,
        executionResult: String,
        isSuccess: Boolean
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            historyDao.insert(
                CommandHistoryEntity(
                    recognizedText = recognizedText,
                    detectedLanguage = detectedLanguage,
                    actionName = actionName,
                    executionResult = executionResult,
                    isSuccess = isSuccess
                )
            )
        }
    }

    private fun speakIfEnabled(text: String) {
        val state = _uiState.value
        if (state.ttsEnabled && state.isTtsReady) {
            ttsManager.speak(
                text = text,
                language = state.selectedLanguage,
                speechRate = state.speechRate,
                voiceGender = state.voiceGender
            )
        }
    }

    private fun checkMicPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun checkNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    override fun onCleared() {
        super.onCleared()
        speechManager.destroy()
        ttsManager.shutdown()
    }
}
