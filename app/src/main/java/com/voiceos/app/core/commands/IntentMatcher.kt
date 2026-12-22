package com.voiceos.app.core.commands

import java.util.Locale

class IntentMatcher {

    fun normalize(input: String): String {
        return input
            .trim()
            .lowercase(Locale.ROOT)
            .replace("-", " ")
            .replace(Regex("[.,!?\"']+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun detectLanguage(@Suppress("UNUSED_PARAMETER") normalized: String): DetectedLanguage {
        return DetectedLanguage.ENGLISH
    }

    fun matchStaticRule(normalized: String): CommandAction? {
        return CommandRegistry.staticRules
            .firstOrNull { normalized in it.phrases }
            ?.action
    }

    fun normalizeAppAlias(rawAppName: String): String {
        val cleaned = rawAppName.trim().lowercase(Locale.ROOT)
        return CommandRegistry.appNameAliases[cleaned] ?: cleaned
    }
}
