package com.example.audio

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

/**
 * Optional Turkish voice narrator for the illustrated first-launch tutorial.
 * Gracefully silent if TTS engine or Turkish voice is unavailable on device.
 */
class TutorialNarrator(context: Context) {

    private var tts: TextToSpeech? = null
    private var ready = false

    init {
        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val trLocale = Locale("tr", "TR")
                    val res = tts?.setLanguage(trLocale)
                    ready = res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED
                    tts?.setSpeechRate(0.95f)
                    tts?.setPitch(1.08f)
                }
            }
        } catch (_: Throwable) {
            ready = false
        }
    }

    fun speak(text: String, enabled: Boolean) {
        if (!enabled || !ready) return
        try {
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "tutorial_step")
        } catch (_: Throwable) {
        }
    }

    fun stop() {
        try {
            tts?.stop()
        } catch (_: Throwable) {
        }
    }

    fun release() {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Throwable) {
        }
        tts = null
        ready = false
    }
}
