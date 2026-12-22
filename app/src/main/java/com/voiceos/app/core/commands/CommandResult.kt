package com.voiceos.app.core.commands

enum class DetectedLanguage(val label: String) {
    ENGLISH("English")
}

enum class RingerModeTarget {
    SILENT,
    VIBRATE,
    NORMAL
}

enum class InAppSearchTarget {
    YOUTUBE,
    SPOTIFY,
    AMAZON,
    PLAY_STORE
}

sealed interface CommandAction {
    val actionName: String
    val requiresConfirmation: Boolean get() = false

    data class OpenApp(val appName: String) : CommandAction {
        override val actionName: String = "OPEN_APP"
    }

    data object FlashlightOn : CommandAction {
        override val actionName: String = "FLASHLIGHT_ON"
    }

    data object FlashlightOff : CommandAction {
        override val actionName: String = "FLASHLIGHT_OFF"
    }

    data object VolumeUp : CommandAction {
        override val actionName: String = "VOLUME_UP"
    }

    data object VolumeDown : CommandAction {
        override val actionName: String = "VOLUME_DOWN"
    }

    data object VolumeMute : CommandAction {
        override val actionName: String = "VOLUME_MUTE"
    }

    data class SetVolumePercent(val percent: Int) : CommandAction {
        override val actionName: String = "SET_VOLUME_PERCENT"
    }

    data class SetDnd(val enabled: Boolean) : CommandAction {
        override val actionName: String = "SET_DND"
    }

    data class SetRingerMode(val mode: RingerModeTarget) : CommandAction {
        override val actionName: String = "SET_RINGER_MODE"
    }

    data object OpenWifiSettings : CommandAction {
        override val actionName: String = "OPEN_WIFI_SETTINGS"
    }

    data object OpenBluetoothSettings : CommandAction {
        override val actionName: String = "OPEN_BLUETOOTH_SETTINGS"
    }

    data object OpenDisplaySettings : CommandAction {
        override val actionName: String = "OPEN_DISPLAY_SETTINGS"
    }

    data object OpenSoundSettings : CommandAction {
        override val actionName: String = "OPEN_SOUND_SETTINGS"
    }

    data object OpenAppSettings : CommandAction {
        override val actionName: String = "OPEN_APP_SETTINGS"
    }

    data object OpenSystemSettings : CommandAction {
        override val actionName: String = "OPEN_SYSTEM_SETTINGS"
    }

    data object OpenHotspotSettings : CommandAction {
        override val actionName: String = "OPEN_HOTSPOT_SETTINGS"
    }

    data object OpenBatterySettings : CommandAction {
        override val actionName: String = "OPEN_BATTERY_SETTINGS"
    }

    data object OpenLocationSettings : CommandAction {
        override val actionName: String = "OPEN_LOCATION_SETTINGS"
    }

    data object OpenStorageSettings : CommandAction {
        override val actionName: String = "OPEN_STORAGE_SETTINGS"
    }

    data class SetAlarm(val hour24: Int, val minute: Int) : CommandAction {
        override val actionName: String = "SET_ALARM"
    }

    data class SetRelativeAlarm(val minutesFromNow: Int) : CommandAction {
        override val actionName: String = "SET_RELATIVE_ALARM"
    }

    data class OpenTimer(val seconds: Int? = null) : CommandAction {
        override val actionName: String = "OPEN_TIMER"
    }

    data class CallContact(val contactName: String) : CommandAction {
        override val actionName: String = "CALL_CONTACT"
        override val requiresConfirmation: Boolean = true
    }

    data class SendSms(val contactName: String, val message: String? = null) : CommandAction {
        override val actionName: String = "SEND_SMS"
        override val requiresConfirmation: Boolean = true
    }

    data class SendWhatsApp(val contactName: String, val message: String? = null) : CommandAction {
        override val actionName: String = "SEND_WHATSAPP"
        override val requiresConfirmation: Boolean = true
    }

    data class SendEmail(val contactName: String, val subject: String? = null) : CommandAction {
        override val actionName: String = "SEND_EMAIL"
        override val requiresConfirmation: Boolean = true
    }

    data object CheckBattery : CommandAction {
        override val actionName: String = "CHECK_BATTERY"
    }

    data object CheckStorage : CommandAction {
        override val actionName: String = "CHECK_STORAGE"
    }

    data object CheckWifiStatus : CommandAction {
        override val actionName: String = "CHECK_WIFI_STATUS"
    }

    data object TellTime : CommandAction {
        override val actionName: String = "TELL_TIME"
    }

    data object TellDate : CommandAction {
        override val actionName: String = "TELL_DATE"
    }

    data object MediaPlayPause : CommandAction {
        override val actionName: String = "MEDIA_PLAY_PAUSE"
    }

    data object MediaNext : CommandAction {
        override val actionName: String = "MEDIA_NEXT"
    }

    data object MediaPrevious : CommandAction {
        override val actionName: String = "MEDIA_PREVIOUS"
    }

    data class AddNote(val text: String) : CommandAction {
        override val actionName: String = "ADD_NOTE"
    }

    data object ReadNotes : CommandAction {
        override val actionName: String = "READ_NOTES"
    }

    data object ClearNotes : CommandAction {
        override val actionName: String = "CLEAR_NOTES"
    }

    data class AddCalendarEvent(val title: String) : CommandAction {
        override val actionName: String = "ADD_CALENDAR_EVENT"
    }

    data object ReadClipboard : CommandAction {
        override val actionName: String = "READ_CLIPBOARD"
    }

    data object FlipCoin : CommandAction {
        override val actionName: String = "FLIP_COIN"
    }

    data object RollDice : CommandAction {
        override val actionName: String = "ROLL_DICE"
    }

    data class RandomNumber(val min: Int, val max: Int) : CommandAction {
        override val actionName: String = "RANDOM_NUMBER"
    }

    data object RepeatLastResponse : CommandAction {
        override val actionName: String = "REPEAT_LAST"
    }

    data object ScreenBack : CommandAction {
        override val actionName: String = "SCREEN_BACK"
    }

    data object ScreenHome : CommandAction {
        override val actionName: String = "SCREEN_HOME"
    }

    data object ScreenRecents : CommandAction {
        override val actionName: String = "SCREEN_RECENTS"
    }

    data object ScreenNotifications : CommandAction {
        override val actionName: String = "SCREEN_NOTIFICATIONS"
    }

    data object ScreenScrollDown : CommandAction {
        override val actionName: String = "SCREEN_SCROLL_DOWN"
    }

    data object ScreenScrollUp : CommandAction {
        override val actionName: String = "SCREEN_SCROLL_UP"
    }

    data class ScreenTap(val targetLabel: String) : CommandAction {
        override val actionName: String = "SCREEN_TAP"
    }

    data object ReadScreen : CommandAction {
        override val actionName: String = "READ_SCREEN"
    }

    data object ScreenTakeScreenshot : CommandAction {
        override val actionName: String = "TAKE_SCREENSHOT"
    }

    data object UndoLastAction : CommandAction {
        override val actionName: String = "UNDO_LAST_ACTION"
    }

    data class Calculate(val expression: String) : CommandAction {
        override val actionName: String = "CALCULATE"
    }

    data class SearchInApp(val target: InAppSearchTarget, val query: String) : CommandAction {
        override val actionName: String = "SEARCH_IN_APP"
    }

    data class NavigateTo(val destination: String) : CommandAction {
        override val actionName: String = "NAVIGATE_TO"
    }

    data class FindNearby(val place: String) : CommandAction {
        override val actionName: String = "FIND_NEARBY"
    }

    data class RunRoutine(val routineName: String) : CommandAction {
        override val actionName: String = "RUN_ROUTINE"
    }

    data class SearchWeb(val query: String) : CommandAction {
        override val actionName: String = "SEARCH_WEB"
    }

    data class OpenUrl(val url: String) : CommandAction {
        override val actionName: String = "OPEN_URL"
    }

    data object OpenDownloads : CommandAction {
        override val actionName: String = "OPEN_DOWNLOADS"
    }

    data object OpenCamera : CommandAction {
        override val actionName: String = "OPEN_CAMERA"
    }

    data object TakeSelfie : CommandAction {
        override val actionName: String = "TAKE_SELFIE"
    }

    data object RecordVideo : CommandAction {
        override val actionName: String = "RECORD_VIDEO"
    }
}

data class ParsedCommand(
    val rawText: String,
    val normalizedText: String,
    val detectedLanguage: DetectedLanguage,
    val action: CommandAction
)

sealed interface ParseOutcome {
    data class Matched(val command: ParsedCommand) : ParseOutcome
    data class Ambiguous(val rawText: String, val reason: String) : ParseOutcome
    data class Unrecognized(val rawText: String) : ParseOutcome
}
