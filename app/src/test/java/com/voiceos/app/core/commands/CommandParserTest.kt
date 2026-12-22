package com.voiceos.app.core.commands

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CommandParserTest {

    private val parser = CommandParser()

    @Test
    fun `flashlight commands match in English`() {
        val inputs = listOf(
            "Turn on flashlight!",
            "Flashlight on",
            "Torch on"
        )
        inputs.forEach { input ->
            val result = parser.parse(input)
            assertTrue("Expected Matched for '$input'", result is ParseOutcome.Matched)
            assertEquals(CommandAction.FlashlightOn, (result as ParseOutcome.Matched).command.action)
        }

        val offResult = parser.parse("Turn off flashlight")
        assertTrue(offResult is ParseOutcome.Matched)
        assertEquals(CommandAction.FlashlightOff, (offResult as ParseOutcome.Matched).command.action)
    }

    @Test
    fun `open app commands normalize aliases`() {
        val yt = parser.parse("Open YouTube") as ParseOutcome.Matched
        assertEquals(CommandAction.OpenApp("youtube"), yt.command.action)
        assertEquals(DetectedLanguage.ENGLISH, yt.command.detectedLanguage)

        val insta = parser.parse("Launch insta") as ParseOutcome.Matched
        assertEquals(CommandAction.OpenApp("instagram"), insta.command.action)
    }

    @Test
    fun `volume and settings commands match`() {
        assertEquals(
            CommandAction.VolumeUp,
            (parser.parse("Increase volume") as ParseOutcome.Matched).command.action
        )
        assertEquals(
            CommandAction.OpenBluetoothSettings,
            (parser.parse("Open Bluetooth settings") as ParseOutcome.Matched).command.action
        )
        assertEquals(
            CommandAction.OpenSystemSettings,
            (parser.parse("Open settings") as ParseOutcome.Matched).command.action
        )
    }

    @Test
    fun `alarm and timer parsing extracts time and duration`() {
        val alarmAm = parser.parse("Set alarm for 5 AM") as ParseOutcome.Matched
        assertEquals(CommandAction.SetAlarm(5, 0), alarmAm.command.action)

        val alarmPm = parser.parse("Set alarm for 7:30 PM") as ParseOutcome.Matched
        assertEquals(CommandAction.SetAlarm(19, 30), alarmPm.command.action)

        val timer = parser.parse("Set timer for 10 minutes") as ParseOutcome.Matched
        assertEquals(CommandAction.OpenTimer(600), timer.command.action)
    }

    @Test
    fun `call command requires confirmation`() {
        val call = parser.parse("Call Mom") as ParseOutcome.Matched
        assertEquals(CommandAction.CallContact("mom"), call.command.action)
        assertTrue(call.command.action.requiresConfirmation)
    }

    @Test
    fun `messaging, device info, and media commands match`() {
        val sms = parser.parse("Send message to Mom saying I am home") as ParseOutcome.Matched
        assertEquals(CommandAction.SendSms("mom", "i am home"), sms.command.action)

        val wa = parser.parse("WhatsApp Rahul saying Hello") as ParseOutcome.Matched
        assertEquals(CommandAction.SendWhatsApp("rahul", "hello"), wa.command.action)

        assertEquals(
            CommandAction.CheckBattery,
            (parser.parse("Check battery") as ParseOutcome.Matched).command.action
        )
        assertEquals(
            CommandAction.TellTime,
            (parser.parse("What time is it") as ParseOutcome.Matched).command.action
        )
        assertEquals(
            CommandAction.MediaPlayPause,
            (parser.parse("Pause music") as ParseOutcome.Matched).command.action
        )
    }

    @Test
    fun `notes, math, maps, in-app search, ringer, email, and routines match`() {
        assertEquals(
            CommandAction.AddNote("milk"),
            (parser.parse("Add milk to my list") as ParseOutcome.Matched).command.action
        )
        assertEquals(
            CommandAction.ReadNotes,
            (parser.parse("Read my notes") as ParseOutcome.Matched).command.action
        )
        assertEquals(
            CommandAction.SetRingerMode(RingerModeTarget.SILENT),
            (parser.parse("Put phone on silent") as ParseOutcome.Matched).command.action
        )
        assertEquals(
            CommandAction.CheckStorage,
            (parser.parse("Check storage space") as ParseOutcome.Matched).command.action
        )
        assertEquals(
            CommandAction.NavigateTo("airport"),
            (parser.parse("Navigate to Airport") as ParseOutcome.Matched).command.action
        )
        assertEquals(
            CommandAction.SearchInApp(InAppSearchTarget.YOUTUBE, "lofi beats"),
            (parser.parse("Play lofi beats on YouTube") as ParseOutcome.Matched).command.action
        )
        assertEquals(
            CommandAction.SendEmail("john", "project update"),
            (parser.parse("Email John about project update") as ParseOutcome.Matched).command.action
        )
        assertEquals(
            CommandAction.RunRoutine("study mode"),
            (parser.parse("Study Mode") as ParseOutcome.Matched).command.action
        )
        assertTrue(
            (parser.parse("What is 18% of 2500") as ParseOutcome.Matched).command.action is CommandAction.Calculate
        )
    }

    @Test
    fun `flexible youtube, whatsapp, calendar, clipboard, and utility commands match`() {
        assertEquals(
            CommandAction.SearchInApp(InAppSearchTarget.YOUTUBE, "kotlin tutorials"),
            (parser.parse("Open YouTube and search for Kotlin tutorials") as ParseOutcome.Matched).command.action
        )
        assertEquals(
            CommandAction.SearchInApp(InAppSearchTarget.YOUTUBE, "lofi beats"),
            (parser.parse("Search on YouTube lofi beats") as ParseOutcome.Matched).command.action
        )
        assertEquals(
            CommandAction.SearchInApp(InAppSearchTarget.PLAY_STORE, "notion"),
            (parser.parse("Search Play Store for Notion") as ParseOutcome.Matched).command.action
        )
        assertEquals(
            CommandAction.SendWhatsApp("rahul", "hello"),
            (parser.parse("Message Rahul on WhatsApp saying Hello") as ParseOutcome.Matched).command.action
        )
        assertEquals(
            CommandAction.SendWhatsApp("mom", null),
            (parser.parse("Msg Mom on WhatsApp") as ParseOutcome.Matched).command.action
        )
        assertEquals(
            CommandAction.SendWhatsApp("rahul", null),
            (parser.parse("Open WhatsApp chat with Rahul") as ParseOutcome.Matched).command.action
        )
        assertEquals(
            CommandAction.SendWhatsApp("mom", "reaching in 10 minutes"),
            (parser.parse("Tell Mom on WhatsApp reaching in 10 minutes") as ParseOutcome.Matched).command.action
        )
        assertEquals(
            CommandAction.SetRelativeAlarm(30),
            (parser.parse("Wake me up in 30 minutes") as ParseOutcome.Matched).command.action
        )
        assertEquals(
            CommandAction.AddCalendarEvent("team meeting"),
            (parser.parse("Add event Team Meeting") as ParseOutcome.Matched).command.action
        )
        assertEquals(
            CommandAction.ReadClipboard,
            (parser.parse("Read clipboard") as ParseOutcome.Matched).command.action
        )
        assertEquals(
            CommandAction.FlipCoin,
            (parser.parse("Flip a coin") as ParseOutcome.Matched).command.action
        )
        assertEquals(
            CommandAction.RandomNumber(1, 100),
            (parser.parse("Pick a random number between 1 and 100") as ParseOutcome.Matched).command.action
        )
        assertEquals(
            CommandAction.RepeatLastResponse,
            (parser.parse("Repeat that") as ParseOutcome.Matched).command.action
        )
    }

    @Test
    fun `accessibility screen control commands match`() {
        assertEquals(
            CommandAction.ScreenBack,
            (parser.parse("Go back") as ParseOutcome.Matched).command.action
        )
        assertEquals(
            CommandAction.ScreenHome,
            (parser.parse("Go home") as ParseOutcome.Matched).command.action
        )
        assertEquals(
            CommandAction.ScreenRecents,
            (parser.parse("Open recent apps") as ParseOutcome.Matched).command.action
        )
        assertEquals(
            CommandAction.ScreenScrollDown,
            (parser.parse("Scroll down") as ParseOutcome.Matched).command.action
        )
        assertEquals(
            CommandAction.ScreenTap("subscribe"),
            (parser.parse("Tap Subscribe") as ParseOutcome.Matched).command.action
        )
        assertEquals(
            CommandAction.ReadScreen,
            (parser.parse("Read my screen") as ParseOutcome.Matched).command.action
        )
    }

    @Test
    fun `volume percent and do not disturb commands match`() {
        assertEquals(
            CommandAction.SetVolumePercent(50),
            (parser.parse("Set volume to 50%") as ParseOutcome.Matched).command.action
        )
        assertEquals(
            CommandAction.SetVolumePercent(100),
            (parser.parse("Max volume") as ParseOutcome.Matched).command.action
        )
        assertEquals(
            CommandAction.SetDnd(true),
            (parser.parse("Turn on Do Not Disturb") as ParseOutcome.Matched).command.action
        )
        assertEquals(
            CommandAction.SetDnd(false),
            (parser.parse("Turn off Do Not Disturb") as ParseOutcome.Matched).command.action
        )
    }

    @Test
    fun `ambiguous and unrecognized commands are handled safely`() {
        assertTrue(parser.parse("open") is ParseOutcome.Ambiguous)
        assertTrue(parser.parse("   ") is ParseOutcome.Ambiguous)
        assertTrue(parser.parse("play some random symphony on mars") is ParseOutcome.Unrecognized)
    }
}
