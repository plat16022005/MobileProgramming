package com.group02.mobile.utils

import android.content.Context
import android.media.AudioAttributes
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import android.util.Log
import android.widget.Toast
import java.util.Locale

enum class TtsVoicePreset(
    val id: String,
    val labelVi: String,
    val fallbackPitch: Float
) {
    FEMALE_1("female_1", "Nữ 1", 1.06f),
    FEMALE_2("female_2", "Nữ 2", 1.15f),
    MALE_1("male_1", "Nam 1", 0.84f),
    MALE_2("male_2", "Nam 2", 0.76f);

    companion object {
        fun fromId(id: String?): TtsVoicePreset =
            entries.firstOrNull { it.id == id } ?: FEMALE_1
    }
}

object TtsManager {
    private const val PREFS_NAME = "nihonlish_audio_prefs"
    private const val KEY_SPEECH_RATE = "tts_speech_rate"
    private const val KEY_VOICE_PRESET = "tts_voice_preset"

    private var tts: TextToSpeech? = null
    private var ready = false
    private var isJapaneseSupported = false

    private val resolvedVoices = mutableMapOf<TtsVoicePreset, Voice>()
    private val resolvedPitches = mutableMapOf<TtsVoicePreset, Float>()
    private var baseJapaneseVoice: Voice? = null

    @Volatile
    var defaultSpeechRate: Float = 1.0f
        private set

    @Volatile
    var defaultVoicePreset: TtsVoicePreset = TtsVoicePreset.FEMALE_1
        private set

    fun init(context: Context) {
        val appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        defaultSpeechRate = prefs
            .getFloat(KEY_SPEECH_RATE, 1.0f)
            .coerceIn(0.6f, 1.4f)
        defaultVoicePreset = TtsVoicePreset.fromId(prefs.getString(KEY_VOICE_PRESET, null))

        if (tts != null) return

        // Cố gắng khởi tạo với Google TTS Engine trước
        tts = TextToSpeech(appContext, { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                val locale = Locale.JAPANESE
                val result = tts?.setLanguage(locale)
                if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                    Log.e("TTS", "Japanese not available – falling back to English")
                    tts?.setLanguage(Locale.ENGLISH)
                    isJapaneseSupported = false
                } else {
                    isJapaneseSupported = true
                    tts?.let { mapJapaneseVoices(it) }
                    Log.d(
                        "TTS",
                        "TTS ready with Japanese (defaultRate=$defaultSpeechRate, preset=$defaultVoicePreset, nativeVoices=${resolvedVoices.values.map { it.name }.distinct().size})"
                    )
                }
                ready = true
            } else {
                Log.e("TTS", "TTS init failed: $status")
            }
        }, "com.google.android.tts")
    }

    private fun mapJapaneseVoices(engine: TextToSpeech) {
        resolvedVoices.clear()
        resolvedPitches.clear()
        baseJapaneseVoice = null

        val allJa = runCatching {
            engine.voices
                ?.filter { it.locale?.language.equals("ja", ignoreCase = true) }
                .orEmpty()
        }.getOrDefault(emptyList())

        val offlineJa = allJa.filter { !it.isNetworkConnectionRequired }
        val pool = if (offlineJa.isNotEmpty()) offlineJa else allJa
        if (pool.isEmpty()) {
            TtsVoicePreset.entries.forEach { resolvedPitches[it] = it.fallbackPitch }
            return
        }

        // Prioritize higher quality voices and keep deterministic order
        val sortedPool = pool.sortedWith(
            compareByDescending<Voice> { it.quality }.thenBy { it.name }
        )
        baseJapaneseVoice = sortedPool.firstOrNull()

        val femaleHints = listOf("jab", "htm", "female", "f00", "sfg")
        val maleHints = listOf("jac", "jad", "male", "m00")

        val maleCandidates = sortedPool.filter { v ->
            val lower = v.name.lowercase(Locale.US)
            maleHints.any { lower.contains(it) }
        }
        val femaleCandidates = sortedPool.filter { v ->
            val lower = v.name.lowercase(Locale.US)
            femaleHints.any { lower.contains(it) } && v !in maleCandidates
        }
        val remaining = sortedPool.filter { it !in femaleCandidates && it !in maleCandidates }

        val females = (femaleCandidates + remaining).distinct()
        val males = maleCandidates.distinct()

        // Assign distinct native voices when available; otherwise fall back to base voice + distinct pitch
        val f1 = females.getOrNull(0) ?: baseJapaneseVoice
        val f2 = females.getOrNull(1) ?: remaining.firstOrNull { it != f1 } ?: f1
        val m1 = males.getOrNull(0) ?: remaining.firstOrNull { it != f1 && it != f2 } ?: baseJapaneseVoice
        val m2 = males.getOrNull(1) ?: m1

        val assigned = linkedMapOf(
            TtsVoicePreset.FEMALE_1 to f1,
            TtsVoicePreset.FEMALE_2 to f2,
            TtsVoicePreset.MALE_1 to m1,
            TtsVoicePreset.MALE_2 to m2
        )

        val usedNativeCounts = mutableMapOf<String, Int>()
        assigned.forEach { (_, v) ->
            if (v != null) usedNativeCounts[v.name] = (usedNativeCounts[v.name] ?: 0) + 1
        }

        assigned.forEach { (preset, voice) ->
            if (voice != null) {
                resolvedVoices[preset] = voice
                val isShared = (usedNativeCounts[voice.name] ?: 0) > 1
                val pitch = when {
                    !isShared -> 1.0f
                    preset == TtsVoicePreset.FEMALE_1 -> 1.04f
                    preset == TtsVoicePreset.FEMALE_2 -> 1.15f
                    preset == TtsVoicePreset.MALE_1 -> 0.84f
                    else -> 0.76f
                }
                // Extra safety when a male slot had to borrow a female voice (no native male installed)
                val finalPitch = if (
                    (preset == TtsVoicePreset.MALE_1 || preset == TtsVoicePreset.MALE_2) &&
                    voice !in males &&
                    !isShared
                ) {
                    preset.fallbackPitch
                } else {
                    pitch
                }
                resolvedPitches[preset] = finalPitch
            } else {
                resolvedPitches[preset] = preset.fallbackPitch
            }
        }
    }

    private fun applyVoice(engine: TextToSpeech, preset: TtsVoicePreset) {
        if (!isJapaneseSupported) {
            engine.setPitch(1.0f)
            return
        }
        val voice = resolvedVoices[preset] ?: baseJapaneseVoice
        if (voice != null) {
            runCatching { engine.voice = voice }
        }
        val pitch = resolvedPitches[preset] ?: preset.fallbackPitch
        engine.setPitch(pitch.coerceIn(0.65f, 1.35f))
    }

    fun hasDistinctNativeVoices(): Boolean =
        resolvedVoices.values.map { it.name }.distinct().size >= 2

    fun nativeVoiceCount(): Int =
        resolvedVoices.values.map { it.name }.distinct().size

    fun setDefaultSpeechRate(context: Context, rate: Float) {
        val clamped = rate.coerceIn(0.6f, 1.4f)
        defaultSpeechRate = clamped
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putFloat(KEY_SPEECH_RATE, clamped)
            .apply()
    }

    fun setDefaultVoicePreset(context: Context, preset: TtsVoicePreset) {
        defaultVoicePreset = preset
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_VOICE_PRESET, preset.id)
            .apply()
    }

    fun speak(
        context: Context,
        japanese: String,
        romaji: String,
        speechRate: Float = 1.0f,
        voicePreset: TtsVoicePreset? = null
    ) {
        val effectiveRate = (speechRate * defaultSpeechRate).coerceIn(0.4f, 1.5f)
        val preset = voicePreset ?: defaultVoicePreset
        Log.d("TTS", "speak() called | ready=$ready | isJp=$isJapaneseSupported | rate=$effectiveRate | preset=${preset.id}")
        val engine = tts
        if (engine == null || !ready) {
            Toast.makeText(
                context, "Đang tải giọng đọc, thử lại sau giây lát…",
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        engine.stop()
        engine.setSpeechRate(effectiveRate)
        applyVoice(engine, preset)

        if (isJapaneseSupported) {
            // Đọc chuẩn tiếng Nhật
            engine.speak(japanese, TextToSpeech.QUEUE_FLUSH, null, "utt_${System.currentTimeMillis()}")
        } else {
            // Máy không hỗ trợ tiếng Nhật -> Đọc Romaji bằng tiếng Anh
            engine.speak(romaji.ifEmpty { japanese }, TextToSpeech.QUEUE_FLUSH, null, "utt_${System.currentTimeMillis()}")
            Toast.makeText(
                context, "Chưa có dữ liệu tiếng Nhật, đang phát âm tạm Romaji.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun speakAiResponse(context: Context, japaneseText: String) {
        val engine = tts
        if (engine == null || !ready || japaneseText.isBlank()) {
            return
        }
        engine.stop()
        engine.setSpeechRate(defaultSpeechRate.coerceIn(0.4f, 1.5f))
        applyVoice(engine, defaultVoicePreset)
        engine.speak(
            japaneseText,
            TextToSpeech.QUEUE_FLUSH,
            null,
            "ai_utt_${System.currentTimeMillis()}"
        )
    }

    fun stop() {
        tts?.stop()
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        ready = false
        resolvedVoices.clear()
        resolvedPitches.clear()
        baseJapaneseVoice = null
    }
}
