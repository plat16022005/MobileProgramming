package com.group02.mobile.utils

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

class SpeechToTextManager(private val context: Context) {
    private var speechRecognizer: SpeechRecognizer? = null

    fun startListening(
        onResult: (String) -> Unit,
        onError: (String) -> Unit,
        onPartialResult: (String) -> Unit = {},
        languageTag: String = "ja-JP",
        onAllResults: (List<String>) -> Unit = {},
        shortUtterance: Boolean = false,
        onReady: () -> Unit = {},
        onRmsChanged: (Float) -> Unit = {}
    ) {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            onError("Thiết bị chưa hỗ trợ nhận diện giọng nói")
            return
        }

        speechRecognizer?.destroy()
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context)

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, languageTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, false)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 8)
            putExtra(
                RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS,
                if (shortUtterance) 1500L else 2000L
            )
            putExtra(
                RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS,
                if (shortUtterance) 1200L else 1600L
            )
            putExtra(
                RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS,
                if (shortUtterance) 900L else 1200L
            )
        }

        var lastPartials: List<String> = emptyList()
        var delivered = false

        fun deliver(texts: List<String>) {
            if (delivered) return
            delivered = true
            val best = texts.firstOrNull().orEmpty()
            onAllResults(texts)
            onResult(best)
        }

        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onResults(results: Bundle?) {
                val texts = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    .orEmpty()
                    .filter { it.isNotBlank() }
                val finalTexts = (texts + lastPartials).distinct()
                deliver(finalTexts)
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val partials = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    .orEmpty()
                    .filter { it.isNotBlank() }
                if (partials.isNotEmpty()) {
                    lastPartials = partials
                    onPartialResult(partials.first())
                }
            }

            override fun onError(error: Int) {
                if (delivered) return
                if ((error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) &&
                    lastPartials.isNotEmpty()
                ) {
                    deliver(lastPartials)
                    return
                }
                delivered = true
                onError(mapError(error))
            }

            override fun onReadyForSpeech(params: Bundle?) {
                onReady()
            }

            override fun onRmsChanged(rmsdB: Float) {
                onRmsChanged(rmsdB)
            }

            override fun onBeginningOfSpeech() {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        speechRecognizer?.startListening(intent)
    }

    fun stopListening() {
        speechRecognizer?.stopListening()
    }

    fun destroy() {
        speechRecognizer?.destroy()
        speechRecognizer = null
    }

    private fun mapError(code: Int) = when (code) {
        SpeechRecognizer.ERROR_NO_MATCH -> "Không nhận ra giọng nói"
        SpeechRecognizer.ERROR_NETWORK -> "Lỗi mạng"
        SpeechRecognizer.ERROR_AUDIO -> "Lỗi microphone"
        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Không phát hiện giọng nói"
        SpeechRecognizer.ERROR_CLIENT -> "Lỗi thiết bị"
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Thiếu quyền ghi âm"
        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Hết thời gian kết nối"
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Micro đang bận"
        SpeechRecognizer.ERROR_SERVER -> "Lỗi kết nối hệ thống"
        else -> "Lỗi không xác định ($code)"
    }
}
