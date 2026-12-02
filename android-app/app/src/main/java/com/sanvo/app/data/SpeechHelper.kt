package com.sanvo.app.data

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

class SpeechHelper(context: Context) {
    private var tts: TextToSpeech? = null
    private var ready = false
    private var pendingText: String? = null
    private var pendingLocale: Locale? = null

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            ready = (status == TextToSpeech.SUCCESS)
            if (ready) {
                val text = pendingText
                val loc = pendingLocale
                pendingText = null
                pendingLocale = null
                if (text != null && loc != null) {
                    speakNow(text, loc)
                }
            }
        }
    }

    fun speak(text: String, language: AppLanguage) {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return
        if (!ready) {
            pendingText = cleaned
            pendingLocale = language.locale
            return
        }
        speakNow(cleaned, language.locale)
    }

    private fun speakNow(text: String, locale: Locale) {
        val engine = tts ?: return
        val res = engine.setLanguage(locale)
        if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
            engine.setLanguage(Locale.US)
        }
        engine.setSpeechRate(0.92f)
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "sanvo_${System.currentTimeMillis()}")
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
