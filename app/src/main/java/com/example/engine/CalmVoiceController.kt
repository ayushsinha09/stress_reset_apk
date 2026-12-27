package com.example.engine

import android.content.Context
import android.os.Build
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

private const val VOICE_TAG = "CalmVoiceController"

/**
 * Calm spoken voice guide using the device's highest-quality local/natural TTS voice
 * (prefers warm Indian English / Hindi voices when available for natural Hinglish delivery).
 */
class CalmVoiceController(context: Context) {

    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null
    private var ready = false

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    init {
        try {
            tts = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    ready = true
                    configureBestCalmVoice(preferHinglish = true)
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            _isSpeaking.value = true
                        }
                        override fun onDone(utteranceId: String?) {
                            _isSpeaking.value = false
                        }
                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            _isSpeaking.value = false
                        }
                        override fun onError(utteranceId: String?, errorCode: Int) {
                            _isSpeaking.value = false
                        }
                    })
                } else {
                    Log.w(VOICE_TAG, "TTS init returned status=$status")
                }
            }
        } catch (e: Exception) {
            Log.e(VOICE_TAG, "Unable to initialize TextToSpeech", e)
        }
    }

    private fun configureBestCalmVoice(preferHinglish: Boolean) {
        val engine = tts ?: return
        try {
            val preferredLocales = if (preferHinglish) {
                listOf(Locale("en", "IN"), Locale("hi", "IN"), Locale.US)
            } else {
                listOf(Locale("en", "IN"), Locale("en", "GB"), Locale.US)
            }

            for (loc in preferredLocales) {
                val res = engine.setLanguage(loc)
                if (res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED) {
                    break
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                val voices = engine.voices
                if (!voices.isNullOrEmpty()) {
                    val best = voices
                        .filter { v ->
                            val lang = v.locale.language
                            lang == "en" || lang == "hi"
                        }
                        .maxByOrNull { v ->
                            var score = 0
                            if (v.locale.country.equals("IN", ignoreCase = true)) score += 30
                            if (v.name.contains("female", ignoreCase = true) ||
                                v.name.contains("en-in-x-ene", ignoreCase = true) ||
                                v.name.contains("en-in-x-enc", ignoreCase = true)
                            ) score += 10
                            if (!v.isNetworkConnectionRequired) score += 5
                            if (v.quality >= 400) score += 12 else if (v.quality >= 300) score += 6
                            score
                        }
                    if (best != null) {
                        engine.voice = best
                    }
                }
            }

            // Gentle slow warm pacing ideal for relaxation & sleep
            engine.setSpeechRate(0.84f)
            engine.setPitch(0.95f)
        } catch (e: Exception) {
            Log.w(VOICE_TAG, "Could not select preferred calm voice", e)
        }
    }

    fun speak(text: String, preferHinglish: Boolean = true, rate: Float = 0.84f) {
        val cleaned = text.trim()
        if (!ready || cleaned.isEmpty()) return
        try {
            configureBestCalmVoice(preferHinglish)
            tts?.setSpeechRate(rate.coerceIn(0.65f, 1.05f))
            val id = UUID.randomUUID().toString()
            tts?.speak(cleaned, TextToSpeech.QUEUE_FLUSH, null, id)
        } catch (e: Exception) {
            Log.e(VOICE_TAG, "TTS speak failed", e)
            _isSpeaking.value = false
        }
    }

    fun speakCue(text: String) {
        val cleaned = text.trim()
        if (!ready || cleaned.isEmpty()) return
        try {
            tts?.setSpeechRate(0.88f)
            tts?.setPitch(0.96f)
            tts?.speak(cleaned, TextToSpeech.QUEUE_FLUSH, null, "cue_${System.nanoTime()}")
        } catch (_: Exception) {
            _isSpeaking.value = false
        }
    }

    fun stop() {
        try {
            tts?.stop()
        } catch (_: Exception) {
        } finally {
            _isSpeaking.value = false
        }
    }

    fun release() {
        stop()
        try {
            tts?.shutdown()
        } catch (_: Exception) {}
        tts = null
        ready = false
    }
}
