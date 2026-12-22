package com.voiceos.app.core.commands

class CommandParser(
    private val matcher: IntentMatcher = IntentMatcher()
) {

    fun parse(rawInput: String): ParseOutcome {
        val normalized = matcher.normalize(rawInput)
        if (normalized.isEmpty()) {
            return ParseOutcome.Ambiguous(rawInput, "Command was empty. Please speak or type a command.")
        }

        val language = matcher.detectLanguage(normalized)

        // 1. Exact static phrase match
        matcher.matchStaticRule(normalized)?.let { action ->
            return ParseOutcome.Matched(
                ParsedCommand(rawInput, normalized, language, action)
            )
        }

        // 2. Ambiguous bare verbs
        if (normalized in setOf("open", "launch", "start", "call", "set alarm", "alarm", "navigate", "email")) {
            return ParseOutcome.Ambiguous(
                rawInput,
                "Please specify what you want to open, call, or set."
            )
        }

        // 3. Alarm, relative alarm, volume percent & timer patterns
        parseVolumePercent(normalized)?.let { action ->
            return ParseOutcome.Matched(ParsedCommand(rawInput, normalized, language, action))
        }
        parseRelativeAlarm(normalized)?.let { action ->
            return ParseOutcome.Matched(ParsedCommand(rawInput, normalized, language, action))
        }
        parseAlarm(normalized)?.let { action ->
            return ParseOutcome.Matched(ParsedCommand(rawInput, normalized, language, action))
        }
        parseTimer(normalized)?.let { action ->
            return ParseOutcome.Matched(ParsedCommand(rawInput, normalized, language, action))
        }

        // 4. Routines / Macros & Calendar
        parseRoutine(normalized)?.let { action ->
            return ParseOutcome.Matched(ParsedCommand(rawInput, normalized, language, action))
        }
        parseCalendar(normalized)?.let { action ->
            return ParseOutcome.Matched(ParsedCommand(rawInput, normalized, language, action))
        }

        // 5. Notes & Shopping List
        parseNote(normalized)?.let { action ->
            return ParseOutcome.Matched(ParsedCommand(rawInput, normalized, language, action))
        }

        // 6. Calculator, Unit Converter & Random Number
        parseRandomNumber(normalized)?.let { action ->
            return ParseOutcome.Matched(ParsedCommand(rawInput, normalized, language, action))
        }
        parseCalculation(rawInput, normalized)?.let { action ->
            return ParseOutcome.Matched(ParsedCommand(rawInput, normalized, language, action))
        }

        // 7. Call, Email & Messaging patterns
        parseCall(normalized)?.let { action ->
            return ParseOutcome.Matched(ParsedCommand(rawInput, normalized, language, action))
        }
        parseEmail(normalized)?.let { action ->
            return ParseOutcome.Matched(ParsedCommand(rawInput, normalized, language, action))
        }
        parseMessaging(normalized)?.let { action ->
            return ParseOutcome.Matched(ParsedCommand(rawInput, normalized, language, action))
        }

        // 8. Screen Control (Tap/Click) & Maps Navigation
        parseScreenTap(normalized)?.let { action ->
            return ParseOutcome.Matched(ParsedCommand(rawInput, normalized, language, action))
        }
        parseMaps(normalized)?.let { action ->
            return ParseOutcome.Matched(ParsedCommand(rawInput, normalized, language, action))
        }

        // 9. In-app search (YouTube, Spotify, Amazon)
        parseInAppSearch(normalized)?.let { action ->
            return ParseOutcome.Matched(ParsedCommand(rawInput, normalized, language, action))
        }

        // 10. Browser search / URL patterns
        parseBrowser(normalized)?.let { action ->
            return ParseOutcome.Matched(ParsedCommand(rawInput, normalized, language, action))
        }

        // 11. Open app patterns
        parseOpenApp(normalized)?.let { action ->
            return ParseOutcome.Matched(ParsedCommand(rawInput, normalized, language, action))
        }

        return ParseOutcome.Unrecognized(rawInput)
    }

    private fun parseVolumePercent(normalized: String): CommandAction.SetVolumePercent? {
        val volMatch = Regex("""^(?:set\s+)?volume\s+(?:to\s+)?(\d{1,3})\s*(?:%|percent)?$""")
            .find(normalized) ?: return null
        val pct = volMatch.groupValues[1].toIntOrNull()?.coerceIn(0, 100) ?: return null
        return CommandAction.SetVolumePercent(pct)
    }

    private fun parseRelativeAlarm(normalized: String): CommandAction.SetRelativeAlarm? {
        val relMatch = Regex("""^(?:wake me up|set (?:an )?alarm)\s+in\s+(\d+)\s*(minute|minutes|min|hour|hours|hr)$""")
            .find(normalized) ?: return null
        val amount = relMatch.groupValues[1].toIntOrNull() ?: return null
        if (amount <= 0) return null
        val unit = relMatch.groupValues[2]
        val minutes = if (unit.startsWith("h")) amount * 60 else amount
        return CommandAction.SetRelativeAlarm(minutes)
    }

    private fun parseCalendar(normalized: String): CommandAction.AddCalendarEvent? {
        val calMatch = Regex("""^(?:add calendar event|create calendar event|add event|schedule)\s+(.+)$""")
            .find(normalized) ?: return null
        val title = calMatch.groupValues[1].trim()
        return if (title.isNotEmpty()) CommandAction.AddCalendarEvent(title) else null
    }

    private fun parseAlarm(normalized: String): CommandAction.SetAlarm? {
        if (!normalized.contains("alarm")) return null

        val timeRegex = Regex("""(\d{1,2})(?::(\d{2}))?\s*(am|pm)?""")
        val match = timeRegex.find(normalized) ?: return null
        val rawHour = match.groupValues[1].toIntOrNull() ?: return null
        val minute = match.groupValues[2].toIntOrNull() ?: 0
        val meridiem = match.groupValues[3]

        if (minute !in 0..59) return null

        val hour24 = when {
            rawHour in 1..11 && meridiem == "pm" -> rawHour + 12
            rawHour == 12 && meridiem == "am" -> 0
            rawHour in 0..23 -> rawHour
            else -> return null
        }

        return CommandAction.SetAlarm(hour24 = hour24, minute = minute)
    }

    private fun parseTimer(normalized: String): CommandAction.OpenTimer? {
        if (!normalized.contains("timer")) return null

        val durationRegex = Regex("""(\d+)\s*(second|seconds|sec|minute|minutes|min)""")
        val match = durationRegex.find(normalized)
        val seconds = match?.let {
            val value = it.groupValues[1].toIntOrNull() ?: return@let null
            val unit = it.groupValues[2]
            if (unit.startsWith("min")) value * 60 else value
        }

        return CommandAction.OpenTimer(seconds = seconds)
    }

    private fun parseRoutine(normalized: String): CommandAction.RunRoutine? {
        val explicit = Regex("""^(?:start|run|activate)?\s*(study mode|morning mode|driving mode)$""").find(normalized)
        if (explicit != null) {
            return CommandAction.RunRoutine(explicit.groupValues[1])
        }
        val custom = Regex("""^(?:run|start|activate)\s+routine\s+(.+)$""").find(normalized)
        if (custom != null) {
            val name = custom.groupValues[1].trim()
            if (name.isNotEmpty()) return CommandAction.RunRoutine(name)
        }
        return null
    }

    private fun parseNote(normalized: String): CommandAction.AddNote? {
        val listMatch = Regex("""^add\s+(.+?)\s+to\s+(?:my\s+)?(?:list|notes|shopping list)$""").find(normalized)
        if (listMatch != null) {
            val item = listMatch.groupValues[1].trim()
            if (item.isNotEmpty()) return CommandAction.AddNote(item)
        }

        val noteMatch = Regex("""^(?:save note|take note|add note|note)\s+(.+)$""").find(normalized)
        if (noteMatch != null) {
            val text = noteMatch.groupValues[1].trim()
            if (text.isNotEmpty()) return CommandAction.AddNote(text)
        }
        return null
    }

    private fun parseRandomNumber(normalized: String): CommandAction.RandomNumber? {
        val rangeMatch = Regex("""^(?:pick|choose|give me|generate)?\s*(?:a\s+)?random number\s+(?:between|from)\s+(\d+)\s+(?:and|to)\s+(\d+)$""")
            .find(normalized)
        if (rangeMatch != null) {
            val a = rangeMatch.groupValues[1].toIntOrNull() ?: 1
            val b = rangeMatch.groupValues[2].toIntOrNull() ?: 100
            val min = minOf(a, b)
            val max = maxOf(a, b)
            return CommandAction.RandomNumber(min, max)
        }
        if (normalized == "random number" || normalized == "pick a random number") {
            return CommandAction.RandomNumber(1, 100)
        }
        return null
    }

    private fun parseCalculation(rawInput: String, normalized: String): CommandAction.Calculate? {
        if (normalized.startsWith("calculate ") || normalized.startsWith("convert ")) {
            return CommandAction.Calculate(rawInput.trim())
        }
        if (Regex("""^what is\s+\d+(?:\.\d+)?%?\s+(?:of|plus|minus|times|divided by|\+|-|\*|x|/)\s+\d+""").containsMatchIn(normalized)) {
            return CommandAction.Calculate(rawInput.trim())
        }
        if (Regex("""^\d+(?:\.\d+)?\s*(?:\+|-|\*|/)\s*\d+(?:\.\d+)?$""").matches(rawInput.trim())) {
            return CommandAction.Calculate(rawInput.trim())
        }
        return null
    }

    private fun parseCall(normalized: String): CommandAction.CallContact? {
        val enPrefix = Regex("""^(?:call|dial|phone)\s+(.+)$""").find(normalized)
        if (enPrefix != null) {
            val target = enPrefix.groupValues[1].trim()
            if (target.isNotEmpty()) return CommandAction.CallContact(target)
        }
        return null
    }

    private fun parseEmail(normalized: String): CommandAction.SendEmail? {
        val withSubject = Regex("""^(?:send email to|email)\s+(.+?)\s+(?:about|subject)\s+(.+)$""").find(normalized)
        if (withSubject != null) {
            return CommandAction.SendEmail(
                contactName = withSubject.groupValues[1].trim(),
                subject = withSubject.groupValues[2].trim()
            )
        }
        val simple = Regex("""^(?:send email to|email)\s+(.+)$""").find(normalized)
        if (simple != null) {
            val target = simple.groupValues[1].trim()
            if (target.isNotEmpty()) return CommandAction.SendEmail(target)
        }
        return null
    }

    private fun parseMessaging(normalized: String): CommandAction? {
        // Open WhatsApp chat directly: "open whatsapp chat with rahul" / "open chat with mom on whatsapp"
        val openWaChat = Regex("""^(?:open\s+)?(?:whatsapp\s+chat\s+with|chat\s+with)\s+(.+?)(?:\s+on\s+whatsapp)?$""")
            .find(normalized)
        if (openWaChat != null) {
            val target = openWaChat.groupValues[1].trim()
            if (target.isNotEmpty()) return CommandAction.SendWhatsApp(target, null)
        }

        // "tell rahul on whatsapp hello"
        val tellWa = Regex("""^tell\s+(.+?)\s+on\s+whatsapp\s+(?:that\s+)?(.+)$""").find(normalized)
        if (tellWa != null) {
            return CommandAction.SendWhatsApp(
                contactName = tellWa.groupValues[1].trim(),
                message = tellWa.groupValues[2].trim()
            )
        }

        // Flexible WhatsApp patterns:
        // "message rahul on whatsapp saying hello" / "msg mom on whatsapp hello"
        val onWaWithSaying = Regex("""^(?:send\s+)?(?:message|msg|text)\s+(?:to\s+)?(.+?)\s+on\s+whatsapp\s+(?:saying|that|:)\s+(.+)$""")
            .find(normalized)
        if (onWaWithSaying != null) {
            return CommandAction.SendWhatsApp(
                contactName = onWaWithSaying.groupValues[1].trim(),
                message = onWaWithSaying.groupValues[2].trim()
            )
        }

        val onWaSimple = Regex("""^(?:send\s+)?(?:message|msg|text)\s+(?:to\s+)?(.+?)\s+on\s+whatsapp$""")
            .find(normalized)
        if (onWaSimple != null) {
            val target = onWaSimple.groupValues[1].trim()
            if (target.isNotEmpty()) return CommandAction.SendWhatsApp(target)
        }

        val waWithMsg = Regex("""^(?:open whatsapp and\s+)?(?:send whatsapp(?:\s+message|\s+msg)?\s+to|whatsapp(?:\s+message|\s+msg)?)\s+(.+?)\s+(?:saying|that|:)\s+(.+)$""")
            .find(normalized)
        if (waWithMsg != null) {
            return CommandAction.SendWhatsApp(
                contactName = waWithMsg.groupValues[1].trim(),
                message = waWithMsg.groupValues[2].trim()
            )
        }

        val waSimple = Regex("""^(?:open whatsapp and\s+)?(?:send whatsapp(?:\s+message|\s+msg)?\s+to|whatsapp(?:\s+message|\s+msg)?)\s+(.+)$""")
            .find(normalized)
        if (waSimple != null) {
            val target = waSimple.groupValues[1].trim()
            if (target.isNotEmpty()) return CommandAction.SendWhatsApp(target)
        }

        val smsWithMsg = Regex("""^(?:send\s+(?:message|msg|sms)\s+to|message|msg|text|sms)\s+(.+?)\s+(?:saying|that|:)\s+(.+)$""")
            .find(normalized)
        if (smsWithMsg != null) {
            return CommandAction.SendSms(
                contactName = smsWithMsg.groupValues[1].trim(),
                message = smsWithMsg.groupValues[2].trim()
            )
        }

        val smsSimple = Regex("""^(?:send\s+(?:message|msg|sms)\s+to|message|msg|text|sms)\s+(.+)$""")
            .find(normalized)
        if (smsSimple != null) {
            val target = smsSimple.groupValues[1].trim()
            if (target.isNotEmpty()) return CommandAction.SendSms(target)
        }

        return null
    }

    private fun parseScreenTap(normalized: String): CommandAction.ScreenTap? {
        val tapMatch = Regex("""^(?:tap|click|press)\s+(.+)$""").find(normalized) ?: return null
        val target = tapMatch.groupValues[1].trim()
        return if (target.isNotEmpty()) CommandAction.ScreenTap(target) else null
    }

    private fun parseMaps(normalized: String): CommandAction? {
        val navMatch = Regex("""^(?:navigate to|directions to|take me to)\s+(.+)$""").find(normalized)
        if (navMatch != null) {
            val dest = navMatch.groupValues[1].trim()
            if (dest.isNotEmpty()) return CommandAction.NavigateTo(dest)
        }

        val nearbyMatch = Regex("""^(?:find nearby|nearby|nearest)\s+(.+)$""").find(normalized)
        if (nearbyMatch != null) {
            val place = nearbyMatch.groupValues[1].trim()
            if (place.isNotEmpty()) return CommandAction.FindNearby(place)
        }
        return null
    }

    private fun parseInAppSearch(normalized: String): CommandAction.SearchInApp? {
        // YouTube: "open youtube and search for ...", "search on youtube ...", "play ... on youtube"
        val ytOpenAnd = Regex("""^open youtube and\s+(?:search(?:\s+for)?|play|find)\s+(.+)$""").find(normalized)
        if (ytOpenAnd != null) {
            return CommandAction.SearchInApp(InAppSearchTarget.YOUTUBE, ytOpenAnd.groupValues[1].trim())
        }
        val ytPrefix = Regex("""^(?:search(?: on)? youtube(?:\s+for)?|youtube search)\s+(.+)$""").find(normalized)
        if (ytPrefix != null) {
            return CommandAction.SearchInApp(InAppSearchTarget.YOUTUBE, ytPrefix.groupValues[1].trim())
        }
        val ytOnSuffix = Regex("""^(?:play|search|find|watch)\s+(.+?)\s+on\s+youtube$""").find(normalized)
        if (ytOnSuffix != null) {
            return CommandAction.SearchInApp(InAppSearchTarget.YOUTUBE, ytOnSuffix.groupValues[1].trim())
        }

        // Spotify
        val spotifyOpenAnd = Regex("""^open spotify and\s+(?:search(?:\s+for)?|play)\s+(.+)$""").find(normalized)
        if (spotifyOpenAnd != null) {
            return CommandAction.SearchInApp(InAppSearchTarget.SPOTIFY, spotifyOpenAnd.groupValues[1].trim())
        }
        val spotifyPrefix = Regex("""^(?:search(?: on)? spotify(?:\s+for)?|spotify search)\s+(.+)$""").find(normalized)
        if (spotifyPrefix != null) {
            return CommandAction.SearchInApp(InAppSearchTarget.SPOTIFY, spotifyPrefix.groupValues[1].trim())
        }
        val spotifyMatch = Regex("""^(?:play|search)\s+(.+?)\s+on\s+spotify$""").find(normalized)
        if (spotifyMatch != null) {
            return CommandAction.SearchInApp(InAppSearchTarget.SPOTIFY, spotifyMatch.groupValues[1].trim())
        }

        // Amazon
        val amazonOpenAnd = Regex("""^open amazon and\s+(?:search(?:\s+for)?|find)\s+(.+)$""").find(normalized)
        if (amazonOpenAnd != null) {
            return CommandAction.SearchInApp(InAppSearchTarget.AMAZON, amazonOpenAnd.groupValues[1].trim())
        }
        val amazonPrefix = Regex("""^(?:search(?: on)? amazon(?:\s+for)?|amazon search)\s+(.+)$""").find(normalized)
        if (amazonPrefix != null) {
            return CommandAction.SearchInApp(InAppSearchTarget.AMAZON, amazonPrefix.groupValues[1].trim())
        }
        val amazonMatch = Regex("""^(?:search|find|buy)\s+(.+?)\s+on\s+amazon$""").find(normalized)
        if (amazonMatch != null) {
            return CommandAction.SearchInApp(InAppSearchTarget.AMAZON, amazonMatch.groupValues[1].trim())
        }

        // Play Store
        val playStoreMatch = Regex("""^(?:search(?: on)? play store(?:\s+for)?|find\s+(.+?)\s+on play store)\s*(.*)$""")
            .find(normalized)
        if (playStoreMatch != null) {
            val q = (playStoreMatch.groupValues[1].ifBlank { playStoreMatch.groupValues[2] }).trim()
            if (q.isNotEmpty()) return CommandAction.SearchInApp(InAppSearchTarget.PLAY_STORE, q)
        }
        return null
    }

    private fun parseBrowser(normalized: String): CommandAction? {
        val searchRegex = Regex("""^(?:search google for|search for|search|google)\s+(.+)$""").find(normalized)
        if (searchRegex != null) {
            val query = searchRegex.groupValues[1].trim()
            if (query.isNotEmpty()) return CommandAction.SearchWeb(query)
        }

        val urlRegex = Regex("""^(?:open|go to)\s+([a-z0-9.-]+\.[a-z]{2,}(?:/\S*)?)$""").find(normalized)
        if (urlRegex != null) {
            val rawUrl = urlRegex.groupValues[1]
            val fullUrl = if (rawUrl.startsWith("http")) rawUrl else "https://$rawUrl"
            return CommandAction.OpenUrl(fullUrl)
        }

        return null
    }

    private fun parseOpenApp(normalized: String): CommandAction.OpenApp? {
        val enPrefix = Regex("""^(?:open|launch|start)\s+(.+)$""").find(normalized)
        if (enPrefix != null) {
            val app = matcher.normalizeAppAlias(enPrefix.groupValues[1])
            if (app.isNotEmpty()) return CommandAction.OpenApp(app)
        }
        return null
    }
}
