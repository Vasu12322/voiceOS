package com.voiceos.app.core.commands

data class PhraseCommandRule(
    val phrases: Set<String>,
    val action: CommandAction
)

object CommandRegistry {

    val staticRules: List<PhraseCommandRule> = listOf(
        PhraseCommandRule(
            phrases = setOf(
                "turn on flashlight", "flashlight on", "torch on", "turn on torch",
                "enable flashlight", "switch on flashlight"
            ),
            action = CommandAction.FlashlightOn
        ),
        PhraseCommandRule(
            phrases = setOf(
                "turn off flashlight", "flashlight off", "torch off", "turn off torch",
                "disable flashlight", "switch off flashlight"
            ),
            action = CommandAction.FlashlightOff
        ),
        PhraseCommandRule(
            phrases = setOf(
                "increase volume", "volume up", "turn up volume", "raise volume"
            ),
            action = CommandAction.VolumeUp
        ),
        PhraseCommandRule(
            phrases = setOf(
                "decrease volume", "volume down", "turn down volume", "lower volume"
            ),
            action = CommandAction.VolumeDown
        ),
        PhraseCommandRule(
            phrases = setOf(
                "mute volume", "mute media", "mute media volume", "mute sound", "mute"
            ),
            action = CommandAction.VolumeMute
        ),
        PhraseCommandRule(
            phrases = setOf(
                "max volume", "full volume", "maximum volume"
            ),
            action = CommandAction.SetVolumePercent(100)
        ),
        PhraseCommandRule(
            phrases = setOf(
                "turn on do not disturb", "enable do not disturb", "do not disturb on", "dnd on"
            ),
            action = CommandAction.SetDnd(true)
        ),
        PhraseCommandRule(
            phrases = setOf(
                "turn off do not disturb", "disable do not disturb", "do not disturb off", "dnd off"
            ),
            action = CommandAction.SetDnd(false)
        ),
        PhraseCommandRule(
            phrases = setOf(
                "put phone on silent", "silent mode", "enable silent mode", "set silent mode"
            ),
            action = CommandAction.SetRingerMode(RingerModeTarget.SILENT)
        ),
        PhraseCommandRule(
            phrases = setOf(
                "vibrate mode", "put phone on vibrate", "enable vibrate mode", "set vibrate mode"
            ),
            action = CommandAction.SetRingerMode(RingerModeTarget.VIBRATE)
        ),
        PhraseCommandRule(
            phrases = setOf(
                "ring mode", "normal mode", "unmute ringer", "turn on ringer"
            ),
            action = CommandAction.SetRingerMode(RingerModeTarget.NORMAL)
        ),
        PhraseCommandRule(
            phrases = setOf(
                "open wifi settings", "open wi fi settings", "wifi settings", "wi fi settings",
                "turn on wifi", "turn on wi fi"
            ),
            action = CommandAction.OpenWifiSettings
        ),
        PhraseCommandRule(
            phrases = setOf(
                "open bluetooth settings", "bluetooth settings", "turn on bluetooth"
            ),
            action = CommandAction.OpenBluetoothSettings
        ),
        PhraseCommandRule(
            phrases = setOf(
                "open display settings", "display settings", "open brightness settings", "brightness settings"
            ),
            action = CommandAction.OpenDisplaySettings
        ),
        PhraseCommandRule(
            phrases = setOf(
                "open sound settings", "sound settings"
            ),
            action = CommandAction.OpenSoundSettings
        ),
        PhraseCommandRule(
            phrases = setOf(
                "open app settings", "app settings", "application settings"
            ),
            action = CommandAction.OpenAppSettings
        ),
        PhraseCommandRule(
            phrases = setOf(
                "open settings", "open phone settings", "settings"
            ),
            action = CommandAction.OpenSystemSettings
        ),
        PhraseCommandRule(
            phrases = setOf(
                "open hotspot settings", "hotspot settings", "open tethering settings"
            ),
            action = CommandAction.OpenHotspotSettings
        ),
        PhraseCommandRule(
            phrases = setOf(
                "open battery settings", "battery settings", "battery saver settings"
            ),
            action = CommandAction.OpenBatterySettings
        ),
        PhraseCommandRule(
            phrases = setOf(
                "open location settings", "location settings", "gps settings"
            ),
            action = CommandAction.OpenLocationSettings
        ),
        PhraseCommandRule(
            phrases = setOf(
                "open storage settings", "storage settings"
            ),
            action = CommandAction.OpenStorageSettings
        ),
        PhraseCommandRule(
            phrases = setOf(
                "read clipboard", "what did i copy", "read copied text"
            ),
            action = CommandAction.ReadClipboard
        ),
        PhraseCommandRule(
            phrases = setOf(
                "flip a coin", "toss a coin", "coin flip"
            ),
            action = CommandAction.FlipCoin
        ),
        PhraseCommandRule(
            phrases = setOf(
                "roll a dice", "roll dice", "roll a die"
            ),
            action = CommandAction.RollDice
        ),
        PhraseCommandRule(
            phrases = setOf(
                "repeat that", "say that again", "repeat", "say again"
            ),
            action = CommandAction.RepeatLastResponse
        ),
        PhraseCommandRule(
            phrases = setOf(
                "go back", "back"
            ),
            action = CommandAction.ScreenBack
        ),
        PhraseCommandRule(
            phrases = setOf(
                "go home", "home screen", "go to home screen"
            ),
            action = CommandAction.ScreenHome
        ),
        PhraseCommandRule(
            phrases = setOf(
                "open recent apps", "recent apps", "recents", "show recent apps"
            ),
            action = CommandAction.ScreenRecents
        ),
        PhraseCommandRule(
            phrases = setOf(
                "pull down notifications", "open notifications", "show notifications", "notifications"
            ),
            action = CommandAction.ScreenNotifications
        ),
        PhraseCommandRule(
            phrases = setOf(
                "scroll down", "page down"
            ),
            action = CommandAction.ScreenScrollDown
        ),
        PhraseCommandRule(
            phrases = setOf(
                "scroll up", "page up"
            ),
            action = CommandAction.ScreenScrollUp
        ),
        PhraseCommandRule(
            phrases = setOf(
                "read my screen", "read screen", "what is on my screen", "whats on my screen"
            ),
            action = CommandAction.ReadScreen
        ),
        PhraseCommandRule(
            phrases = setOf(
                "take a screenshot", "take screenshot", "screenshot", "capture screen", "capture screenshot"
            ),
            action = CommandAction.ScreenTakeScreenshot
        ),
        PhraseCommandRule(
            phrases = setOf(
                "undo", "undo last action", "undo that", "cancel last action", "revert last action"
            ),
            action = CommandAction.UndoLastAction
        ),
        PhraseCommandRule(
            phrases = setOf(
                "open camera", "launch camera", "take a photo", "camera"
            ),
            action = CommandAction.OpenCamera
        ),
        PhraseCommandRule(
            phrases = setOf(
                "take a selfie", "open front camera", "selfie camera"
            ),
            action = CommandAction.TakeSelfie
        ),
        PhraseCommandRule(
            phrases = setOf(
                "record a video", "record video", "open video camera"
            ),
            action = CommandAction.RecordVideo
        ),
        PhraseCommandRule(
            phrases = setOf(
                "open downloads", "open my downloads", "downloads", "open files"
            ),
            action = CommandAction.OpenDownloads
        ),
        PhraseCommandRule(
            phrases = setOf(
                "check battery", "battery level", "battery percentage", "battery status"
            ),
            action = CommandAction.CheckBattery
        ),
        PhraseCommandRule(
            phrases = setOf(
                "check storage", "check storage space", "storage space", "storage status"
            ),
            action = CommandAction.CheckStorage
        ),
        PhraseCommandRule(
            phrases = setOf(
                "check wifi status", "wifi status", "what is my ip address", "my ip address", "check ip"
            ),
            action = CommandAction.CheckWifiStatus
        ),
        PhraseCommandRule(
            phrases = setOf(
                "what time is it", "tell me the time", "current time", "time"
            ),
            action = CommandAction.TellTime
        ),
        PhraseCommandRule(
            phrases = setOf(
                "what is the date", "today date", "tell me the date", "current date"
            ),
            action = CommandAction.TellDate
        ),
        PhraseCommandRule(
            phrases = setOf(
                "pause music", "play music", "pause song", "play song", "resume music"
            ),
            action = CommandAction.MediaPlayPause
        ),
        PhraseCommandRule(
            phrases = setOf(
                "next song", "next track", "skip song"
            ),
            action = CommandAction.MediaNext
        ),
        PhraseCommandRule(
            phrases = setOf(
                "previous song", "previous track", "last song"
            ),
            action = CommandAction.MediaPrevious
        ),
        PhraseCommandRule(
            phrases = setOf(
                "read my notes", "read notes", "show my list", "show my notes", "what is on my list"
            ),
            action = CommandAction.ReadNotes
        ),
        PhraseCommandRule(
            phrases = setOf(
                "clear my notes", "clear notes", "clear my list", "clear shopping list"
            ),
            action = CommandAction.ClearNotes
        )
    )

    val appNameAliases: Map<String, String> = mapOf(
        "youtube" to "youtube",
        "yt" to "youtube",
        "insta" to "instagram",
        "instagram" to "instagram",
        "whatsapp" to "whatsapp",
        "chrome" to "chrome",
        "maps" to "google maps",
        "google maps" to "google maps",
        "calculator" to "calculator",
        "gallery" to "gallery",
        "spotify" to "spotify",
        "amazon" to "amazon"
    )
}
