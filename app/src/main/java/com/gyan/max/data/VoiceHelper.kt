package com.gyan.max.data

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Wraps Android TextToSpeech (the phone's own voices — no download,
 * no account). One instance per screen that needs it; call [shutdown]
 * when the screen goes away.
 *
 * Voice choice and speech rate come from SettingsStore and are applied
 * here, so the Settings screen and Live voice mode always agree.
 */
class VoiceSpeaker(context: Context) {

    /** True once the TTS engine has initialised successfully. */
    private val _ready = MutableStateFlow(false)
    val ready: StateFlow<Boolean> = _ready.asStateFlow()

    /** Names of the voices installed on this phone, for the Settings list. */
    private val _voiceNames = MutableStateFlow<List<String>>(emptyList())
    val voiceNames: StateFlow<List<String>> = _voiceNames.asStateFlow()

    private var tts: TextToSpeech? = null
    private var voiceName: String? = null
    private var speechRate: Float = 1.0f
    private var pendingText: String? = null

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val engine = tts ?: return@TextToSpeech
                // Prefer Hindi (India) — the user chats in Hinglish — and fall
                // back to the device default when Hindi is not installed.
                val hindi = engine.setLanguage(Locale("hi", "IN"))
                if (hindi == TextToSpeech.LANG_MISSING_DATA ||
                    hindi == TextToSpeech.LANG_NOT_SUPPORTED
                ) {
                    engine.setLanguage(Locale.getDefault())
                }
                CoroutineScope(Dispatchers.Main).launch {
                    _voiceNames.value = engine.voices
                        ?.map { it.name }
                        ?.sorted()
                        ?: emptyList()
                }
                applyVoiceAndRate()
                _ready.value = true
                pendingText?.let { text ->
                    pendingText = null
                    speakNow(text)
                }
            } else {
                _ready.value = false
            }
        }
    }

    /** Apply the saved voice + rate (call after init, or any time they change). */
    fun configure(voiceName: String?, speechRate: Float) {
        this.voiceName = voiceName
        this.speechRate = speechRate.coerceIn(0.5f, 1.5f)
        if (_ready.value) applyVoiceAndRate()
    }

    private fun applyVoiceAndRate() {
        val engine = tts ?: return
        engine.setSpeechRate(speechRate)
        val wanted: Voice? = voiceName?.let { name ->
            engine.voices?.firstOrNull { it.name == name }
        }
        if (wanted != null) engine.voice = wanted
    }

    /** Speak now; if the engine is not ready yet, speak as soon as it is. */
    fun speak(text: String) {
        val clean = text
            .replace(Regex("[#*`_\"“”]"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(500)
        if (clean.isEmpty()) return
        if (!_ready.value) {
            pendingText = clean
            return
        }
        speakNow(clean)
    }

    private fun speakNow(text: String) {
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "max-utterance")
    }

    fun stop() {
        tts?.stop()
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
