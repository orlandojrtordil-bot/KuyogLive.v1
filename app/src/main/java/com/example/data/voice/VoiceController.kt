package com.example.data.voice

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.data.prefs.AppLanguage
import com.example.data.prefs.VoiceGender
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID
import kotlin.math.PI
import kotlin.math.sin

class VoiceController(context: Context) {

    private var tts: TextToSpeech? = null
    private var isReady = false

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private var currentLanguage: AppLanguage = AppLanguage.ENGLISH
    private var currentGender: VoiceGender = VoiceGender.FEMALE

    init {
        val appContext = context.applicationContext
        tts = TextToSpeech(appContext) { status ->
            isReady = status == TextToSpeech.SUCCESS
            if (isReady) {
                applyVoiceProfile(currentLanguage, currentGender)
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
                Log.w("VoiceController", "TextToSpeech init returned status=$status")
            }
        }
    }

    fun updateSettings(language: AppLanguage, gender: VoiceGender) {
        currentLanguage = language
        currentGender = gender
        if (isReady) {
            applyVoiceProfile(language, gender)
        }
    }

    private fun applyVoiceProfile(language: AppLanguage, gender: VoiceGender) {
        val engine = tts ?: return
        val preferredLocale = when (language) {
            AppLanguage.ENGLISH -> Locale.US
            AppLanguage.TAGALOG -> Locale.forLanguageTag("fil-PH")
            AppLanguage.BISAYA -> Locale.forLanguageTag("ceb-PH")
        }
        val langResult = engine.setLanguage(preferredLocale)
        if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
            engine.setLanguage(Locale.US)
        }
        // Calm human-like pacing and warm pitch
        engine.setSpeechRate(0.92f)
        engine.setPitch(if (gender == VoiceGender.FEMALE) 1.03f else 0.94f)

        try {
            val voices = engine.voices.orEmpty()
            val targetHint = gender.profileName.lowercase() // "equinox" or "eris"
            val matched = voices.firstOrNull { v ->
                v.name.lowercase().contains(targetHint)
            } ?: voices.firstOrNull { v ->
                val name = v.name.lowercase()
                val localeMatch = v.locale.language == preferredLocale.language || v.locale.language == "en"
                val genderMatch = if (gender == VoiceGender.FEMALE) {
                    name.contains("female") || name.contains("sfg") || name.contains("tpf") || name.contains("wavenet-f") || name.contains("local")
                } else {
                    name.contains("male") || name.contains("sfb") || name.contains("tpc") || name.contains("wavenet-d")
                }
                localeMatch && genderMatch
            }
            if (matched != null) {
                engine.voice = matched
            }
        } catch (e: Exception) {
            Log.w("VoiceController", "Voice selection fallback used", e)
        }
    }

    fun speak(text: String) {
        val clean = text.replace("#", "").replace("*", "").trim()
        if (clean.isEmpty() || !isReady) return
        applyVoiceProfile(currentLanguage, currentGender)
        val params = Bundle()
        val id = UUID.randomUUID().toString()
        _isSpeaking.value = true
        tts?.speak(clean, TextToSpeech.QUEUE_FLUSH, params, id)
    }

    fun stop() {
        _isSpeaking.value = false
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
    }

    fun release() {
        stop()
        try {
            tts?.shutdown()
        } catch (_: Exception) {
        }
        tts = null
        isReady = false
    }
}

object ChimeHelper {
    private val scope = CoroutineScope(Dispatchers.Default)

    fun playCalmChime(muted: Boolean) {
        if (muted) return
        scope.launch {
            try {
                val sampleRate = 22050
                val notes = listOf(523.25 to 0.14, 659.25 to 0.22)
                val totalSamples = (notes.sumOf { it.second } * sampleRate).toInt()
                val buffer = ShortArray(totalSamples)
                var offset = 0
                for ((freq, durationSec) in notes) {
                    val count = (durationSec * sampleRate).toInt()
                    for (i in 0 until count) {
                        val env = kotlin.math.sin(PI * i / count)
                        val sample = sin(2.0 * PI * freq * i / sampleRate) * env * 0.25
                        buffer[offset + i] = (sample * Short.MAX_VALUE).toInt().toShort()
                    }
                    offset += count
                }
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(sampleRate)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(buffer.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(buffer, 0, buffer.size)
                track.play()
                kotlinx.coroutines.delay(450)
                track.stop()
                track.release()
            } catch (_: Exception) {
            }
        }
    }
}
