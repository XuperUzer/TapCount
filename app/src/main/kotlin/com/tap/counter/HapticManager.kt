package com.tap.counter

import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import java.util.Locale

interface HapticManager {
    fun executeFeedback(display: Int, languageCode: String, useSound: Boolean, useVibration: Boolean)
    fun updateTtsLanguage(languageCode: String)
    fun shutdown()
}

class HapticManagerImpl(private val context: Context) : HapticManager {
    private var tts: TextToSpeech? = null
    
    private val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
        vibratorManager.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    }

    override fun updateTtsLanguage(languageCode: String) {
        if (tts == null) {
            tts = TextToSpeech(context) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    applyTtsSettings(languageCode)
                }
            }
        } else {
            applyTtsSettings(languageCode)
        }
    }

    private fun applyTtsSettings(languageCode: String) {
        try {
            val locale = Locale.forLanguageTag(languageCode)
            tts?.language = locale
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                val audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
                tts?.setAudioAttributes(audioAttributes)
            }
            tts?.setSpeechRate(1.1f)
        } catch (e: Exception) { e.printStackTrace() }
    }

    override fun executeFeedback(display: Int, languageCode: String, useSound: Boolean, useVibration: Boolean) {
        if (useSound) {
            val textToSpeak = if (languageCode == "hi" && display == 9) "नौ" else display.toString()
            tts?.speak(textToSpeak, TextToSpeech.QUEUE_FLUSH, null, null)
        }
        
        if (useVibration && vibrator.hasVibrator()) {
            val duration = 30L
            
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val amplitude = if (vibrator.hasAmplitudeControl()) 178 else VibrationEffect.DEFAULT_AMPLITUDE
                val effect = VibrationEffect.createOneShot(duration, amplitude)
                val attributes = VibrationAttributes.Builder()
                    .setUsage(VibrationAttributes.USAGE_MEDIA)
                    .build()
                vibrator.vibrate(effect, attributes)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val amplitude = if (vibrator.hasAmplitudeControl()) 200 else VibrationEffect.DEFAULT_AMPLITUDE
                val effect = VibrationEffect.createOneShot(duration, amplitude)
                val attributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
                vibrator.vibrate(effect, attributes)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                val attributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
                @Suppress("DEPRECATION")
                vibrator.vibrate(duration, attributes)
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(duration)
            }
        }
    }

    override fun shutdown() {
        tts?.stop()
        tts?.shutdown()
    }
}
