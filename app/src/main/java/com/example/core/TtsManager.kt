package com.example.core

import android.content.Context
import android.speech.tts.TextToSpeech
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

private const val TAG = "TtsManager"

class TtsManager(context: Context) {
    private var tts: TextToSpeech? = null
    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            _isReady.value = status == TextToSpeech.SUCCESS
            if (status != TextToSpeech.SUCCESS) {
                Log.w(TAG, "TextToSpeech initialization returned status=$status")
            }
        }
    }

    fun speak(text: String, languageName: String, speed: Float = 1.0f): String? {
        val engine = tts ?: return "Text-to-speech is unavailable on this device."
        if (text.isBlank()) return null
        if (!_isReady.value) {
            return "Voice engine is still starting up. Try again in a moment."
        }

        val locale = resolveLocale(languageName)
        var notice: String? = null
        val availability = runCatching { engine.isLanguageAvailable(locale) }
            .getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
        if (availability == TextToSpeech.LANG_MISSING_DATA ||
            availability == TextToSpeech.LANG_NOT_SUPPORTED
        ) {
            Log.w(TAG, "TTS language not available for $locale ($languageName), using fallback")
            notice = "$languageName offline voice isn't installed — using default device voice."
        } else {
            engine.language = locale
        }

        engine.setSpeechRate(speed.coerceIn(0.5f, 1.5f))
        val result = runCatching {
            engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "lisa_tts_${System.currentTimeMillis()}")
        }.getOrDefault(TextToSpeech.ERROR)
        if (result == TextToSpeech.ERROR) {
            return "Could not play audio right now. Check device TTS settings."
        }
        return notice
    }

    fun stop() {
        tts?.stop()
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
    }

    private fun resolveLocale(languageName: String): Locale {
        val lower = languageName.lowercase(Locale.ROOT)
        return when {
            "japanese" in lower || "日本語" in lower -> Locale.JAPAN
            "korean" in lower || "한국어" in lower -> Locale.KOREA
            "mandarin" in lower || "chinese" in lower || "中文" in lower -> Locale.SIMPLIFIED_CHINESE
            "spanish" in lower || "español" in lower -> Locale.forLanguageTag("es-ES")
            "french" in lower || "français" in lower -> Locale.FRANCE
            "german" in lower || "deutsch" in lower -> Locale.GERMANY
            "italian" in lower || "italiano" in lower -> Locale.ITALY
            "arabic" in lower || "العربية" in lower -> Locale.forLanguageTag("ar-SA")
            "portuguese" in lower -> Locale.forLanguageTag("pt-BR")
            "russian" in lower -> Locale.forLanguageTag("ru-RU")
            "hindi" in lower || "हिन्दी" in lower -> Locale.forLanguageTag("hi-IN")
            "marathi" in lower || "मराठी" in lower -> Locale.forLanguageTag("mr-IN")
            "tamil" in lower -> Locale.forLanguageTag("ta-IN")
            "telugu" in lower -> Locale.forLanguageTag("te-IN")
            "bengali" in lower -> Locale.forLanguageTag("bn-IN")
            "thai" in lower -> Locale.forLanguageTag("th-TH")
            else -> Locale.US
        }
    }
}
