package com.group02.mobile.utils

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.util.Log
import com.group02.mobile.R

object SoundEffectManager {
    private var soundPool: SoundPool? = null
    private var correctSoundId: Int = 0
    private var incorrectSoundId: Int = 0
    private var initialized = false
    private var soundsAvailable = false

    fun init(context: Context) {
        if (initialized) return

        try {
            val audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            soundPool = SoundPool.Builder()
                .setMaxStreams(2)
                .setAudioAttributes(audioAttributes)
                .build()

            soundPool?.let { sp ->
                try {
                    // Try to load sound resources by name if they exist
                    val correctResId = context.resources.getIdentifier("correct_sound", "raw", context.packageName)
                    val incorrectResId = context.resources.getIdentifier("incorrect_sound", "raw", context.packageName)
                    
                    if (correctResId != 0) correctSoundId = sp.load(context, correctResId, 1)
                    if (incorrectResId != 0) incorrectSoundId = sp.load(context, incorrectResId, 1)
                    soundsAvailable = correctSoundId != 0 && incorrectSoundId != 0
                    Log.d("SoundEffectManager", "SoundPool initialized - Sounds available: $soundsAvailable")
                } catch (e: Exception) {
                    Log.w("SoundEffectManager", "Sound files not found - add correct_sound.wav and incorrect_sound.wav to res/raw/: ${e.message}")
                    soundsAvailable = false
                }
                initialized = true
            }
        } catch (e: Exception) {
            Log.e("SoundEffectManager", "Failed to initialize SoundPool: ${e.message}")
            initialized = true // Mark as initialized to prevent repeated attempts
        }
    }

    fun playCorrectSound() {
        try {
            if (soundsAvailable && correctSoundId != 0) {
                soundPool?.play(correctSoundId, 1.0f, 1.0f, 1, 0, 1.0f)
                Log.d("SoundEffectManager", "Correct sound played")
            }
        } catch (e: Exception) {
            Log.e("SoundEffectManager", "Error playing correct sound: ${e.message}")
        }
    }

    fun playIncorrectSound() {
        try {
            if (soundsAvailable && incorrectSoundId != 0) {
                soundPool?.play(incorrectSoundId, 1.0f, 1.0f, 1, 0, 1.0f)
                Log.d("SoundEffectManager", "Incorrect sound played")
            }
        } catch (e: Exception) {
            Log.e("SoundEffectManager", "Error playing incorrect sound: ${e.message}")
        }
    }

    fun playSound(isCorrect: Boolean) {
        if (isCorrect) {
            playCorrectSound()
        } else {
            playIncorrectSound()
        }
    }

    fun release() {
        try {
            soundPool?.release()
            soundPool = null
            initialized = false
            Log.d("SoundEffectManager", "SoundPool released")
        } catch (e: Exception) {
            Log.e("SoundEffectManager", "Error releasing SoundPool: ${e.message}")
        }
    }
}
