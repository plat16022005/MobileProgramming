package com.group02.mobile.utils

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.SystemClock
import android.util.Log
import com.group02.mobile.R
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap

object SoundEffectManager {
    private const val PREFS_NAME = "nihonlish_audio_prefs"
    private const val KEY_SFX_ENABLED = "sfx_enabled"
    private const val DEBOUNCE_MS = 60L

    private var soundPool: SoundPool? = null
    private var correctSoundId: Int = 0
    private var incorrectSoundId: Int = 0
    private var cardFlipSoundId: Int = 0
    private var selectSoundId: Int = 0
    private var collectSoundId: Int = 0
    private var buttonClickSoundId: Int = 0
    private var initialized = false
    private val loadedSoundIds: MutableSet<Int> = Collections.synchronizedSet(mutableSetOf())
    private val activeStreams = ConcurrentHashMap<Int, Int>()
    private val lastPlayedAtMs = ConcurrentHashMap<Int, Long>()

    @Volatile
    var isSoundEnabled: Boolean = true
        private set

    fun init(context: Context) {
        val appContext = context.applicationContext
        isSoundEnabled = appContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_SFX_ENABLED, true)

        if (initialized && soundPool != null) return

        try {
            val audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val sp = SoundPool.Builder()
                .setMaxStreams(6)
                .setAudioAttributes(audioAttributes)
                .build()

            loadedSoundIds.clear()
            sp.setOnLoadCompleteListener { _, sampleId, status ->
                if (status == 0) {
                    loadedSoundIds.add(sampleId)
                } else {
                    Log.w("SoundEffectManager", "Failed to load sound sampleId=$sampleId status=$status")
                }
            }

            correctSoundId = sp.load(appContext, R.raw.correct_sound, 1)
            incorrectSoundId = sp.load(appContext, R.raw.incorrect_sound, 1)
            cardFlipSoundId = sp.load(appContext, R.raw.card_flip_sound, 1)
            selectSoundId = sp.load(appContext, R.raw.ui_select_sound, 1)
            collectSoundId = sp.load(appContext, R.raw.collect_sound, 1)
            buttonClickSoundId = sp.load(appContext, R.raw.button_click_sound, 1)

            soundPool = sp
            initialized = true
            Log.d("SoundEffectManager", "SoundPool initialized with 6 game SFX (enabled=$isSoundEnabled)")
        } catch (e: Exception) {
            Log.e("SoundEffectManager", "Failed to initialize SoundPool: ${e.message}")
            initialized = false
        }
    }

    fun setSoundEnabled(context: Context, enabled: Boolean) {
        isSoundEnabled = enabled
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_SFX_ENABLED, enabled)
            .apply()
    }

    private fun playLoaded(soundId: Int, volume: Float = 1.0f) {
        if (!isSoundEnabled || soundId == 0) return
        try {
            val now = SystemClock.elapsedRealtime()
            val last = lastPlayedAtMs[soundId] ?: 0L
            if (now - last < DEBOUNCE_MS) return
            val sp = soundPool ?: return
            if (loadedSoundIds.contains(soundId)) {
                activeStreams[soundId]?.let { prevStreamId ->
                    sp.stop(prevStreamId)
                }
                lastPlayedAtMs[soundId] = now
                val streamId = sp.play(soundId, volume, volume, 1, 0, 1.0f)
                if (streamId != 0) {
                    activeStreams[soundId] = streamId
                }
            }
        } catch (e: Exception) {
            Log.e("SoundEffectManager", "Error playing soundId=$soundId: ${e.message}")
        }
    }

    fun playCorrectSound() {
        playLoaded(correctSoundId, 1.0f)
    }

    fun playIncorrectSound() {
        playLoaded(incorrectSoundId, 1.0f)
    }

    fun playCardFlipSound() {
        playLoaded(cardFlipSoundId, 0.95f)
    }

    fun playSelectSound() {
        playLoaded(selectSoundId, 0.75f)
    }

    fun playCollectSound() {
        playLoaded(collectSoundId, 0.9f)
    }

    fun playButtonClickSound() {
        playLoaded(buttonClickSoundId, 0.7f)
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
            loadedSoundIds.clear()
            activeStreams.clear()
            lastPlayedAtMs.clear()
            correctSoundId = 0
            incorrectSoundId = 0
            cardFlipSoundId = 0
            selectSoundId = 0
            collectSoundId = 0
            buttonClickSoundId = 0
            initialized = false
            Log.d("SoundEffectManager", "SoundPool released")
        } catch (e: Exception) {
            Log.e("SoundEffectManager", "Error releasing SoundPool: ${e.message}")
        }
    }
}
