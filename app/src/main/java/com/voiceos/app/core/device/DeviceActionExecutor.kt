package com.voiceos.app.core.device

import android.content.Context
import android.view.KeyEvent
import com.voiceos.app.core.commands.CommandAction

class DeviceActionExecutor(context: Context) {

    private val flashlightController = FlashlightController(context)
    private val volumeController = VolumeController(context)
    private val appLauncher = AppLauncher(context)
    private val alarmController = AlarmController(context)
    private val settingsController = SettingsController(context)
    private val callController = CallController(context)
    private val deviceInfoController = DeviceInfoController(context)
    private val screenController = ScreenController(context)

    fun warmUp() {
        appLauncher.warmUpCache()
    }

    fun execute(
        action: CommandAction,
        allowContactsPrompt: Boolean = true,
        allowCallPrompt: Boolean = true
    ): ExecutionResult = when (action) {
        is CommandAction.OpenApp -> appLauncher.launchApp(action.appName)
        CommandAction.FlashlightOn -> flashlightController.setFlashlight(true)
        CommandAction.FlashlightOff -> flashlightController.setFlashlight(false)
        CommandAction.VolumeUp -> volumeController.increaseVolume()
        CommandAction.VolumeDown -> volumeController.decreaseVolume()
        CommandAction.VolumeMute -> volumeController.muteMedia()
        is CommandAction.SetVolumePercent -> volumeController.setVolumePercent(action.percent)
        is CommandAction.SetDnd -> deviceInfoController.setDoNotDisturb(action.enabled)
        CommandAction.OpenWifiSettings -> settingsController.openWifiSettings()
        CommandAction.OpenBluetoothSettings -> settingsController.openBluetoothSettings()
        CommandAction.OpenDisplaySettings -> settingsController.openDisplaySettings()
        CommandAction.OpenSoundSettings -> settingsController.openSoundSettings()
        CommandAction.OpenAppSettings -> settingsController.openAppSettings()
        CommandAction.OpenSystemSettings -> settingsController.openSystemSettings()
        CommandAction.OpenHotspotSettings -> settingsController.openHotspotSettings()
        CommandAction.OpenBatterySettings -> settingsController.openBatterySettings()
        CommandAction.OpenLocationSettings -> settingsController.openLocationSettings()
        CommandAction.OpenStorageSettings -> settingsController.openStorageSettings()
        is CommandAction.SetAlarm -> alarmController.setAlarm(action.hour24, action.minute)
        is CommandAction.SetRelativeAlarm -> alarmController.setRelativeAlarm(action.minutesFromNow)
        is CommandAction.OpenTimer -> alarmController.openTimer(action.seconds)
        is CommandAction.CallContact -> callController.prepareContactAction(
            contactName = action.contactName,
            actionKind = ContactActionKind.CALL,
            allowPermissionPrompt = allowContactsPrompt,
            allowCallPrompt = allowCallPrompt
        )
        is CommandAction.SendSms -> callController.prepareContactAction(
            contactName = action.contactName,
            actionKind = ContactActionKind.SMS,
            prefillMessage = action.message,
            allowPermissionPrompt = allowContactsPrompt
        )
        is CommandAction.SendWhatsApp -> callController.prepareContactAction(
            contactName = action.contactName,
            actionKind = ContactActionKind.WHATSAPP,
            prefillMessage = action.message,
            allowPermissionPrompt = allowContactsPrompt
        )
        is CommandAction.SendEmail -> callController.prepareContactAction(
            contactName = action.contactName,
            actionKind = ContactActionKind.EMAIL,
            prefillMessage = action.subject,
            allowPermissionPrompt = allowContactsPrompt
        )
        CommandAction.CheckBattery -> deviceInfoController.checkBattery()
        CommandAction.CheckStorage -> deviceInfoController.checkStorage()
        CommandAction.CheckWifiStatus -> deviceInfoController.checkWifiStatus()
        is CommandAction.SetRingerMode -> deviceInfoController.setRingerMode(action.mode)
        CommandAction.TellTime -> deviceInfoController.tellTime()
        CommandAction.TellDate -> deviceInfoController.tellDate()
        CommandAction.MediaPlayPause -> deviceInfoController.sendMediaKey(
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
            "Toggled media playback."
        )
        CommandAction.MediaNext -> deviceInfoController.sendMediaKey(
            KeyEvent.KEYCODE_MEDIA_NEXT,
            "Skipped to next track."
        )
        CommandAction.MediaPrevious -> deviceInfoController.sendMediaKey(
            KeyEvent.KEYCODE_MEDIA_PREVIOUS,
            "Returned to previous track."
        )
        is CommandAction.Calculate -> MathAndUnitController.evaluate(action.expression)
        is CommandAction.SearchInApp -> settingsController.searchInApp(action.target, action.query)
        is CommandAction.NavigateTo -> settingsController.navigateTo(action.destination)
        is CommandAction.FindNearby -> settingsController.findNearby(action.place)
        is CommandAction.SearchWeb -> settingsController.searchWeb(action.query)
        is CommandAction.OpenUrl -> settingsController.openUrl(action.url)
        CommandAction.OpenDownloads -> settingsController.openDownloads()
        CommandAction.OpenCamera -> settingsController.openCamera()
        CommandAction.TakeSelfie -> settingsController.takeSelfie()
        CommandAction.RecordVideo -> settingsController.recordVideo()
        is CommandAction.AddCalendarEvent -> settingsController.addCalendarEvent(action.title)
        CommandAction.ReadClipboard -> deviceInfoController.readClipboard()
        CommandAction.FlipCoin -> deviceInfoController.flipCoin()
        CommandAction.RollDice -> deviceInfoController.rollDice()
        is CommandAction.RandomNumber -> deviceInfoController.randomNumber(action.min, action.max)
        CommandAction.ScreenBack -> screenController.goBack()
        CommandAction.ScreenHome -> screenController.goHome()
        CommandAction.ScreenRecents -> screenController.openRecents()
        CommandAction.ScreenNotifications -> screenController.openNotifications()
        CommandAction.ScreenScrollDown -> screenController.scroll(down = true)
        CommandAction.ScreenScrollUp -> screenController.scroll(down = false)
        is CommandAction.ScreenTap -> screenController.tapTarget(action.targetLabel)
        CommandAction.ReadScreen -> screenController.readScreen()
        CommandAction.ScreenTakeScreenshot -> screenController.takeScreenshot()
        CommandAction.UndoLastAction,
        CommandAction.RepeatLastResponse,
        is CommandAction.AddNote,
        CommandAction.ReadNotes,
        CommandAction.ClearNotes,
        is CommandAction.RunRoutine -> ExecutionResult.Failure("Handled by VoiceOSViewModel.")
    }

    fun confirmContactAction(
        actionKind: ContactActionKind,
        phoneNumber: String?,
        prefillMessage: String? = null
    ): ExecutionResult = callController.executeConfirmedAction(actionKind, phoneNumber, prefillMessage)
}
