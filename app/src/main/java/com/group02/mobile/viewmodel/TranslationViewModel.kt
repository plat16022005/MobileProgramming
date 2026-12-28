package com.group02.mobile.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.japanese.JapaneseTextRecognizerOptions
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URL
import java.net.URLEncoder

enum class TranslationMode(val label: String, val fromCode: String, val toCode: String) {
    JA_TO_VI("Tiếng Nhật → Tiếng Việt", "ja", "vi"),
    VI_TO_JA("Tiếng Việt → Tiếng Nhật", "vi", "ja")
}

data class TranslationUiState(
    val inputText: String = "",
    val translatedText: String = "",
    val translationMode: TranslationMode = TranslationMode.JA_TO_VI,
    val isTranslating: Boolean = false,
    val errorMessage: String? = null
)

class TranslationViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(TranslationUiState())
    val uiState: StateFlow<TranslationUiState> = _uiState.asStateFlow()

    private var translateJob: Job? = null

    fun onInputTextChanged(text: String) {
        _uiState.value = _uiState.value.copy(inputText = text, errorMessage = null)
        
        // Auto-translate with debounce
        translateJob?.cancel()
        if (text.isBlank()) {
            _uiState.value = _uiState.value.copy(translatedText = "")
            return
        }
        
        translateJob = viewModelScope.launch {
            delay(800)
            translateText(text)
        }
    }

    fun switchTranslationMode(mode: TranslationMode) {
        if (mode == _uiState.value.translationMode) return
        translateJob?.cancel()
        _uiState.value = _uiState.value.copy(
            translationMode = mode,
            translatedText = "",
            errorMessage = null
        )
        if (_uiState.value.inputText.isNotBlank()) {
            translateJob = viewModelScope.launch {
                translateText(_uiState.value.inputText)
            }
        }
    }

    private suspend fun translateText(text: String) {
        val mode = _uiState.value.translationMode
        _uiState.value = _uiState.value.copy(isTranslating = true)
        try {
            val result = callMyMemoryApi(text, mode.fromCode, mode.toCode)
            _uiState.value = _uiState.value.copy(
                translatedText = result,
                isTranslating = false
            )
        } catch (e: Exception) {
            _uiState.value = _uiState.value.copy(
                isTranslating = false,
                errorMessage = "Lỗi dịch thuật: ${e.localizedMessage}"
            )
        }
    }

    private suspend fun callMyMemoryApi(text: String, from: String, to: String): String =
        withContext(Dispatchers.IO) {
            val encoded = URLEncoder.encode(text.take(500), "UTF-8")
            val url = "https://api.mymemory.translated.net/get?q=$encoded&langpair=$from|$to"
            val response = URL(url).readText()
            val json = JSONObject(response)
            val status = json.getInt("responseStatus")
            if (status == 200) {
                json.getJSONObject("responseData").getString("translatedText")
            } else {
                throw Exception("Không thể dịch lúc này (mã $status)")
            }
        }
    
    fun clearInput() {
        _uiState.value = _uiState.value.copy(inputText = "", translatedText = "", errorMessage = null)
    }

    fun onImagePicked(uri: Uri, context: Context) {
        viewModelScope.launch {
            val mode = _uiState.value.translationMode
            _uiState.value = _uiState.value.copy(isTranslating = true, errorMessage = null)
            try {
                val options = if (mode == TranslationMode.JA_TO_VI) {
                    JapaneseTextRecognizerOptions.Builder().build()
                } else {
                    TextRecognizerOptions.DEFAULT_OPTIONS
                }
                val recognizer = TextRecognition.getClient(options)
                val image = InputImage.fromFilePath(context, uri)
                val result = recognizer.process(image).await()
                
                val detectedText = result.text.replace("\n", " ").trim()
                if (detectedText.isNotBlank()) {
                    _uiState.value = _uiState.value.copy(inputText = detectedText)
                    translateText(detectedText)
                } else {
                    _uiState.value = _uiState.value.copy(
                        isTranslating = false,
                        errorMessage = "Không tìm thấy văn bản trong ảnh."
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isTranslating = false,
                    errorMessage = "Lỗi nhận diện ảnh: ${e.localizedMessage}"
                )
            }
        }
    }
}
