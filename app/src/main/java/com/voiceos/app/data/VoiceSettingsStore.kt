package com.voiceos.app.data

import android.content.Context
import com.voiceos.app.core.speech.VoiceLanguage

enum class ShakeAction(val displayName: String) {
    OFF("Off"),
    LISTEN("Voice Mic"),
    FLASHLIGHT("Flashlight")
}

enum class VoiceGender(val displayName: String) {
    DEFAULT("Default"),
    MALE("Men"),
    FEMALE("Women")
}

data class VoiceSettings(
    val language: VoiceLanguage = VoiceLanguage.ENGLISH,
    val ttsEnabled: Boolean = true,
    val speechRate: Float = 1.0f,
    val voiceGender: VoiceGender = VoiceGender.DEFAULT,
    val wakeWordEnabled: Boolean = false,
    val wakeWordPhrase: String = DEFAULT_WAKE_WORD,
    val shakeAction: ShakeAction = ShakeAction.OFF,
    val soundAndHapticsEnabled: Boolean = true,
    val floatingOrbEnabled: Boolean = false,
    val backgroundShakeFlashlight: Boolean = false,
    val showQuickCommandChips: Boolean = true
) {
    companion object {
        const val DEFAULT_WAKE_WORD = "Hey Luma"
    }
}

class VoiceSettingsStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(
        "voiceos_settings",
        Context.MODE_PRIVATE
    )

    fun load(): VoiceSettings {
        val langName = prefs.getString(KEY_LANGUAGE, VoiceLanguage.ENGLISH.name)
        val language = VoiceLanguage.entries.firstOrNull { it.name == langName } ?: VoiceLanguage.ENGLISH
        val ttsEnabled = prefs.getBoolean(KEY_TTS_ENABLED, true)
        val speechRate = prefs.getFloat(KEY_SPEECH_RATE, 1.0f).coerceIn(0.6f, 1.6f)
        val voiceGenderName = prefs.getString(KEY_VOICE_GENDER, VoiceGender.DEFAULT.name)
        val voiceGender = VoiceGender.entries.firstOrNull { it.name == voiceGenderName } ?: VoiceGender.DEFAULT
        val wakeWordEnabled = prefs.getBoolean(KEY_WAKE_WORD_ENABLED, false)
        var wakeWordPhrase = prefs.getString(KEY_WAKE_WORD_PHRASE, VoiceSettings.DEFAULT_WAKE_WORD)
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: VoiceSettings.DEFAULT_WAKE_WORD

        if (!prefs.getBoolean(KEY_MIGRATED_HEY_LUMA, false)) {
            if (wakeWordPhrase.equals("Hey VoiceOS", ignoreCase = true)) {
                wakeWordPhrase = VoiceSettings.DEFAULT_WAKE_WORD
                prefs.edit().putString(KEY_WAKE_WORD_PHRASE, wakeWordPhrase).apply()
            }
            prefs.edit().putBoolean(KEY_MIGRATED_HEY_LUMA, true).apply()
        }
        val shakeActionName = prefs.getString(KEY_SHAKE_ACTION, null)
        val shakeAction = if (shakeActionName != null) {
            ShakeAction.entries.firstOrNull { it.name == shakeActionName } ?: ShakeAction.OFF
        } else if (prefs.getBoolean(KEY_SHAKE_TO_LISTEN, false)) {
            ShakeAction.LISTEN
        } else {
            ShakeAction.OFF
        }

        val backgroundShakeFlashlight = prefs.getBoolean(KEY_BG_SHAKE_FLASHLIGHT, false)
        val soundAndHapticsEnabled = prefs.getBoolean(KEY_SOUND_HAPTICS, true)
        val floatingOrbEnabled = prefs.getBoolean(KEY_FLOATING_ORB, false)
        val showQuickCommandChips = prefs.getBoolean(KEY_SHOW_QUICK_CHIPS, true)

        return VoiceSettings(
            language = language,
            ttsEnabled = ttsEnabled,
            speechRate = speechRate,
            voiceGender = voiceGender,
            wakeWordEnabled = wakeWordEnabled,
            wakeWordPhrase = wakeWordPhrase,
            shakeAction = shakeAction,
            soundAndHapticsEnabled = soundAndHapticsEnabled,
            floatingOrbEnabled = floatingOrbEnabled,
            backgroundShakeFlashlight = backgroundShakeFlashlight,
            showQuickCommandChips = showQuickCommandChips
        )
    }

    fun saveLanguage(language: VoiceLanguage) {
        prefs.edit().putString(KEY_LANGUAGE, language.name).apply()
    }

    fun saveTtsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_TTS_ENABLED, enabled).apply()
    }

    fun saveSpeechRate(rate: Float) {
        prefs.edit().putFloat(KEY_SPEECH_RATE, rate.coerceIn(0.6f, 1.6f)).apply()
    }

    fun saveVoiceGender(gender: VoiceGender) {
        prefs.edit().putString(KEY_VOICE_GENDER, gender.name).apply()
    }

    fun saveWakeWordEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_WAKE_WORD_ENABLED, enabled).apply()
    }

    fun saveWakeWordPhrase(phrase: String): String {
        val sanitized = phrase.trim().ifEmpty { VoiceSettings.DEFAULT_WAKE_WORD }
        prefs.edit().putString(KEY_WAKE_WORD_PHRASE, sanitized).apply()
        return sanitized
    }

    fun saveShakeAction(action: ShakeAction) {
        prefs.edit().putString(KEY_SHAKE_ACTION, action.name).apply()
    }

    fun saveSoundAndHaptics(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SOUND_HAPTICS, enabled).apply()
    }

    fun saveFloatingOrb(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_FLOATING_ORB, enabled).apply()
    }

    fun saveBackgroundShakeFlashlight(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BG_SHAKE_FLASHLIGHT, enabled).apply()
    }

    fun saveShowQuickCommandChips(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SHOW_QUICK_CHIPS, enabled).apply()
    }

    private companion object {
        const val KEY_LANGUAGE = "language"
        const val KEY_TTS_ENABLED = "tts_enabled"
        const val KEY_SPEECH_RATE = "speech_rate"
        const val KEY_VOICE_GENDER = "voice_gender"
        const val KEY_WAKE_WORD_ENABLED = "wake_word_enabled"
        const val KEY_WAKE_WORD_PHRASE = "wake_word_phrase"
        const val KEY_SHAKE_TO_LISTEN = "shake_to_listen"
        const val KEY_SHAKE_ACTION = "shake_action"
        const val KEY_SOUND_HAPTICS = "sound_haptics"
        const val KEY_FLOATING_ORB = "floating_orb"
        const val KEY_BG_SHAKE_FLASHLIGHT = "bg_shake_flashlight"
        const val KEY_SHOW_QUICK_CHIPS = "show_quick_chips"
        const val KEY_MIGRATED_HEY_LUMA = "migrated_hey_luma"
    }
}
