package com.voiceos.app.core.speech

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import com.voiceos.app.data.VoiceGender
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

class TextToSpeechManager(context: Context) {

    private var tts: TextToSpeech? = null

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private val _isAvailable = MutableStateFlow(true)
    val isAvailable: StateFlow<Boolean> = _isAvailable.asStateFlow()

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                _isReady.value = true
                _isAvailable.value = true
            } else {
                _isReady.value = false
                _isAvailable.value = false
            }
        }
    }

    fun speak(
        text: String,
        language: VoiceLanguage = VoiceLanguage.ENGLISH,
        speechRate: Float = 1.0f,
        voiceGender: VoiceGender = VoiceGender.DEFAULT
    ) {
        val engine = tts ?: return
        if (!_isReady.value || text.isBlank()) return

        val targetLocale = resolveLocale(text, language)
        val langResult = engine.setLanguage(targetLocale)
        if (langResult == TextToSpeech.LANG_MISSING_DATA ||
            langResult == TextToSpeech.LANG_NOT_SUPPORTED
        ) {
            engine.setLanguage(Locale.US)
        }

        applyVoiceGender(engine, voiceGender)
        engine.setSpeechRate(speechRate.coerceIn(0.5f, 2.0f))
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "voiceos_${System.currentTimeMillis()}")
    }

    fun stop() {
        tts?.stop()
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        _isReady.value = false
    }

    private fun applyVoiceGender(engine: TextToSpeech, gender: VoiceGender) {
        when (gender) {
            VoiceGender.DEFAULT -> {
                engine.setPitch(1.0f)
                engine.defaultVoice?.let { engine.voice = it }
            }
            VoiceGender.MALE -> {
                val matched = selectBestVoice(engine, MALE_HINTS)
                if (matched != null) {
                    engine.voice = matched
                    // Keep pitch natural when a true male voice pack is selected
                    engine.setPitch(0.96f)
                } else {
                    engine.setPitch(0.86f)
                }
            }
            VoiceGender.FEMALE -> {
                val matched = selectBestVoice(engine, FEMALE_HINTS)
                if (matched != null) {
                    engine.voice = matched
                    // Keep pitch natural when a true female voice pack is selected
                    engine.setPitch(1.04f)
                } else {
                    engine.setPitch(1.14f)
                }
            }
        }
    }

    private fun selectBestVoice(engine: TextToSpeech, hints: List<String>): Voice? {
        val voices = try {
            engine.voices.orEmpty()
        } catch (_: Exception) {
            emptySet()
        }
        val englishVoices = voices.filter { it.locale?.language == "en" }
        val matching = englishVoices.filter { voice ->
            val lowerName = voice.name.lowercase(Locale.ROOT)
            hints.any { hint -> lowerName.contains(hint) }
        }
        if (matching.isEmpty()) return null

        // Prefer offline/local voices, highest quality, and en-IN / en-US
        return matching.sortedWith(
            compareByDescending<Voice> { !it.isNetworkConnectionRequired }
                .thenByDescending { it.quality }
                .thenByDescending { it.locale?.country == "IN" || it.locale?.country == "US" }
        ).firstOrNull()
    }

    private fun resolveLocale(
        @Suppress("UNUSED_PARAMETER") text: String,
        @Suppress("UNUSED_PARAMETER") language: VoiceLanguage
    ): Locale = Locale("en", "IN")

    private companion object {
        val MALE_HINTS = listOf(
            "en-in-x-end", "en-in-x-eng",
            "en-us-x-iom", "en-us-x-iol", "en-us-x-tpd",
            "en-gb-x-rjs", "male", "man", "#male"
        )
        val FEMALE_HINTS = listOf(
            "en-in-x-enc", "en-in-x-ene",
            "en-us-x-sfg", "en-us-x-iob", "en-us-x-tpf",
            "en-gb-x-gba", "female", "woman", "#female"
        )
    }
}
