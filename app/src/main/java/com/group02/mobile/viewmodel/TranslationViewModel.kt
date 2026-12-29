package com.group02.mobile.viewmodel

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.japanese.JapaneseTextRecognizerOptions
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.group02.mobile.utils.SpeechToTextManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlin.math.max
import kotlin.math.roundToInt

enum class TranslationMode(
    val label: String,
    val fromLabel: String,
    val toLabel: String,
    val fromCode: String,
    val toCode: String,
    val sttLang: String
) {
    JA_TO_VI("Nhật → Việt", "Tiếng Nhật", "Tiếng Việt", "ja", "vi", "ja-JP"),
    VI_TO_JA("Việt → Nhật", "Tiếng Việt", "Tiếng Nhật", "vi", "ja", "vi-VN")
}

data class VocabBreakdownItem(
    val surface: String,
    val reading: String,
    val meaning: String
)

data class ImageTextBlock(
    val original: String,
    val reading: String,
    val translated: String
)

data class TranslationHistoryItem(
    val id: Long,
    val mode: TranslationMode,
    val sourceText: String,
    val translatedText: String,
    val readingKana: String,
    val romaji: String
)

data class TranslationUiState(
    val inputText: String = "",
    val translatedText: String = "",
    val readingKana: String = "",
    val romaji: String = "",
    val nuanceNote: String = "",
    val breakdown: List<VocabBreakdownItem> = emptyList(),
    val imageBlocks: List<ImageTextBlock> = emptyList(),
    val selectedImageUri: Uri? = null,
    val previewBitmap: Bitmap? = null,
    val imageWarning: String? = null,
    val translationMode: TranslationMode = TranslationMode.JA_TO_VI,
    val isTranslating: Boolean = false,
    val isReadingImage: Boolean = false,
    val isListening: Boolean = false,
    val errorMessage: String? = null,
    val history: List<TranslationHistoryItem> = emptyList()
)

private data class DecodedImageResult(
    val bitmap: Bitmap,
    val isPartialOrTruncated: Boolean
)

private data class TranslationPayload(
    val extractedText: String = "",
    val translatedText: String,
    val readingKana: String = "",
    val romaji: String = "",
    val nuanceNote: String = "",
    val breakdown: List<VocabBreakdownItem> = emptyList(),
    val imageBlocks: List<ImageTextBlock> = emptyList(),
    val isEnhanced: Boolean = true
)

class TranslationViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        private const val TAG = "TranslationVM"
        private const val PREFS_NAME = "nihonlish_translation_history"
        private const val KEY_HISTORY = "history_json"
        private const val MAX_HISTORY = 15
        private const val MAX_INPUT_LEN = 5000
        private const val MAX_IMAGE_EDGE = 2560
        private const val PREVIEW_MAX_EDGE = 1440
        private const val MAX_CACHE_SIZE = 40
        private const val GOOGLE_CHUNK_MAX_LEN = 600
        private val KNOWN_TAGS = listOf("EXTRACTED", "TRANSLATED", "KANA", "ROMAJI", "NUANCE", "BLOCKS", "VOCAB")
    }

    private val prefs = application.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .callTimeout(20, TimeUnit.SECONDS)
        .build()

    private val translatorSystemInstruction: Content by lazy {
        content {
            text(
                """
                Bạn là dịch giả cấp độ N1 chuyên dịch văn học và thực tiễn Nhật – Việt giàu kinh nghiệm.
                QUY TẮC CHẤT LƯỢNG BẮT BUỘC:
                1. Khi gặp văn bản tiếng Nhật viết toàn bằng Hiragana (ví dụ truyện thiếu nhi như むかしむかし、あるちいさなむらに...): hãy tách từ chính xác, suy luận đúng Kanji và nghĩa gốc theo ngữ cảnh trước khi dịch; phân biệt rõ tên riêng (vd: ゆき -> Yuki, không dịch máy móc là "tuyết"); TUYỆT ĐỐI không dịch từng chữ cơ học.
                2. Giữ nguyên xuống dòng giữa các đoạn và đúng sắc thái văn bản (truyện cổ tích kể chuyện, hội thoại thân mật/lịch sự, thực đơn, biển báo, văn bản công việc).
                3. Khi dịch Việt → Nhật: tạo câu tiếng Nhật tự nhiên chuẩn Tokyo, dùng đúng trợ từ, kết hợp từ và sắc thái giao tiếp tự nhiên (ưu tiên thể lịch sự tiêu chuẩn です/ます khi phù hợp ngữ cảnh).
                4. Khi đọc ảnh: đọc đầy đủ 100% văn bản có nghĩa từ dòng đầu tiên đến dòng cuối cùng, TUYỆT ĐỐI không bỏ sót, cắt bớt hay tóm tắt bất kỳ dòng/đoạn nào.
                5. Chỉ trả về đúng các khối thẻ được yêu cầu theo định dạng [TAG]...[/TAG], không thêm lời mở đầu hay giải thích bên ngoài.
                """.trimIndent()
            )
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = "gemini-3-flash-preview",
            systemInstruction = translatorSystemInstruction,
            generationConfig = generationConfig {
                temperature = 0.25f
                maxOutputTokens = 8192
            }
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = "gemini-2.5-flash",
            systemInstruction = translatorSystemInstruction,
            generationConfig = generationConfig {
                temperature = 0.25f
                maxOutputTokens = 8192
            }
        )
    }

    private val cache = object : LinkedHashMap<String, TranslationPayload>(MAX_CACHE_SIZE, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, TranslationPayload>?): Boolean {
            return size > MAX_CACHE_SIZE
        }
    }

    private var speechToTextManager: SpeechToTextManager? = null
    private var suppressClientErrorFromStop = false
    private var translateJob: Job? = null
    private var imageJob: Job? = null

    private val _uiState = MutableStateFlow(
        TranslationUiState(history = loadHistory())
    )
    val uiState: StateFlow<TranslationUiState> = _uiState.asStateFlow()

    fun onInputTextChanged(text: String) {
        val clipped = if (text.length > MAX_INPUT_LEN) text.take(MAX_INPUT_LEN) else text
        _uiState.value = _uiState.value.copy(inputText = clipped, errorMessage = null)

        translateJob?.cancel()
        if (clipped.isBlank()) {
            _uiState.value = _uiState.value.copy(
                translatedText = "",
                readingKana = "",
                romaji = "",
                nuanceNote = "",
                breakdown = emptyList(),
                isTranslating = false
            )
            return
        }

        translateJob = viewModelScope.launch {
            delay(650)
            executeTextTranslation(clipped.trim())
        }
    }

    fun translateNow(forceRefresh: Boolean = false) {
        val text = _uiState.value.inputText.trim()
        if (text.isEmpty()) {
            _uiState.value = _uiState.value.copy(errorMessage = "Vui lòng nhập hoặc chụp nội dung cần dịch.")
            return
        }
        translateJob?.cancel()
        translateJob = viewModelScope.launch {
            executeTextTranslation(text, forceRefresh = forceRefresh)
        }
    }

    fun swapLanguages() {
        val state = _uiState.value
        val nextMode = if (state.translationMode == TranslationMode.JA_TO_VI) {
            TranslationMode.VI_TO_JA
        } else {
            TranslationMode.JA_TO_VI
        }
        translateJob?.cancel()
        val carryText = if (state.translatedText.isNotBlank()) state.translatedText.take(MAX_INPUT_LEN) else state.inputText
        _uiState.value = state.copy(
            translationMode = nextMode,
            inputText = carryText,
            translatedText = "",
            readingKana = "",
            romaji = "",
            nuanceNote = "",
            breakdown = emptyList(),
            imageBlocks = emptyList(),
            selectedImageUri = null,
            previewBitmap = null,
            imageWarning = null,
            errorMessage = null
        )
        if (carryText.isNotBlank()) {
            translateJob = viewModelScope.launch {
                executeTextTranslation(carryText.trim())
            }
        }
    }

    fun clearAll() {
        translateJob?.cancel()
        imageJob?.cancel()
        _uiState.value = _uiState.value.copy(
            inputText = "",
            translatedText = "",
            readingKana = "",
            romaji = "",
            nuanceNote = "",
            breakdown = emptyList(),
            imageBlocks = emptyList(),
            selectedImageUri = null,
            previewBitmap = null,
            imageWarning = null,
            isTranslating = false,
            isReadingImage = false,
            errorMessage = null
        )
    }

    fun clearImage() {
        imageJob?.cancel()
        _uiState.value = _uiState.value.copy(
            selectedImageUri = null,
            previewBitmap = null,
            imageWarning = null,
            imageBlocks = emptyList(),
            isReadingImage = false,
            isTranslating = false
        )
    }

    fun restoreFromHistory(item: TranslationHistoryItem) {
        translateJob?.cancel()
        _uiState.value = _uiState.value.copy(
            translationMode = item.mode,
            inputText = item.sourceText,
            translatedText = item.translatedText,
            readingKana = item.readingKana,
            romaji = item.romaji,
            nuanceNote = "",
            breakdown = emptyList(),
            imageBlocks = emptyList(),
            selectedImageUri = null,
            previewBitmap = null,
            imageWarning = null,
            errorMessage = null
        )
        translateJob = viewModelScope.launch {
            executeTextTranslation(item.sourceText, saveToHistory = false)
        }
    }

    fun clearHistory() {
        prefs.edit().remove(KEY_HISTORY).apply()
        _uiState.value = _uiState.value.copy(history = emptyList())
    }

    fun startVoiceInput(context: Context) {
        if (_uiState.value.isListening) {
            stopVoiceInput()
            return
        }
        if (speechToTextManager == null) {
            speechToTextManager = SpeechToTextManager(context.applicationContext)
        }
        val lang = _uiState.value.translationMode.sttLang
        suppressClientErrorFromStop = false
        translateJob?.cancel()
        _uiState.value = _uiState.value.copy(isListening = true, errorMessage = null)

        speechToTextManager?.startListening(
            onResult = { spoken ->
                _uiState.value = _uiState.value.copy(isListening = false)
                if (spoken.isNotBlank()) {
                    val clipped = spoken.take(MAX_INPUT_LEN)
                    _uiState.value = _uiState.value.copy(inputText = clipped)
                    translateJob = viewModelScope.launch {
                        executeTextTranslation(clipped.trim())
                    }
                }
            },
            onError = { err ->
                _uiState.value = _uiState.value.copy(isListening = false)
                if (suppressClientErrorFromStop && err == "Lỗi client") {
                    suppressClientErrorFromStop = false
                    return@startListening
                }
                suppressClientErrorFromStop = false
                _uiState.value = _uiState.value.copy(errorMessage = err)
            },
            onPartialResult = { partial ->
                if (partial.isNotBlank()) {
                    _uiState.value = _uiState.value.copy(inputText = partial.take(MAX_INPUT_LEN))
                }
            },
            languageTag = lang
        )
    }

    fun stopVoiceInput() {
        if (!_uiState.value.isListening) return
        suppressClientErrorFromStop = true
        _uiState.value = _uiState.value.copy(isListening = false)
        speechToTextManager?.stopListening()
    }

    fun onImagePicked(uri: Uri, context: Context) {
        translateJob?.cancel()
        imageJob?.cancel()
        imageJob = viewModelScope.launch {
            val mode = _uiState.value.translationMode
            _uiState.value = _uiState.value.copy(
                selectedImageUri = uri,
                previewBitmap = null,
                imageWarning = null,
                isReadingImage = true,
                isTranslating = true,
                errorMessage = null,
                imageBlocks = emptyList(),
                breakdown = emptyList(),
                nuanceNote = ""
            )

            var aiBitmap: Bitmap? = null
            var previewBmp: Bitmap? = null
            try {
                val decodedResult = decodeImageSafely(context.applicationContext, uri, MAX_IMAGE_EDGE)
                    ?: throw IllegalStateException("Không thể đọc dữ liệu ảnh này.")

                val decoded = decodedResult.bitmap
                previewBmp = withContext(Dispatchers.Default) {
                    val maxDim = max(decoded.width, decoded.height)
                    if (maxDim <= PREVIEW_MAX_EDGE) {
                        decoded
                    } else {
                        val scale = PREVIEW_MAX_EDGE.toFloat() / maxDim.toFloat()
                        val w = max(1, (decoded.width * scale).roundToInt())
                        val h = max(1, (decoded.height * scale).roundToInt())
                        Bitmap.createScaledBitmap(decoded, w, h, true)
                    }
                }

                aiBitmap = if (!decodedResult.isPartialOrTruncated && decoded.hasAlpha()) {
                    withContext(Dispatchers.Default) {
                        val whiteCopy = Bitmap.createBitmap(decoded.width, decoded.height, Bitmap.Config.ARGB_8888)
                        val canvas = Canvas(whiteCopy)
                        canvas.drawColor(Color.WHITE)
                        canvas.drawBitmap(decoded, 0f, 0f, null)
                        whiteCopy
                    }
                } else {
                    decoded
                }

                if (decoded !== previewBmp && decoded !== aiBitmap && !decoded.isRecycled) {
                    decoded.recycle()
                }

                _uiState.value = _uiState.value.copy(
                    previewBitmap = previewBmp,
                    imageWarning = if (decodedResult.isPartialOrTruncated) {
                        "Tệp ảnh này bị thiếu hoặc hỏng dữ liệu ở phần dưới nên chỉ đọc được một phần. Hãy thử chụp lại màn hình hoặc lưu lại ảnh gốc rồi chọn lại."
                    } else {
                        null
                    }
                )

                // Primary: multimodal vision translation (supports vertical/horizontal Japanese, menus, signs, handwriting)
                val visionPayload = try {
                    translateImageWithAi(aiBitmap, mode)
                } catch (aiErr: Exception) {
                    Log.w(TAG, "AI vision failed, falling back to on-device recognition + translate: ${aiErr.message}")
                    translateImageWithFallback(aiBitmap, mode)
                }

                val extracted = visionPayload.extractedText.trim()
                if (extracted.isBlank() || visionPayload.translatedText.isBlank()) {
                    _uiState.value = _uiState.value.copy(
                        isReadingImage = false,
                        isTranslating = false,
                        errorMessage = "Không tìm thấy văn bản rõ ràng trong ảnh. Hãy thử chụp gần và đủ sáng hơn."
                    )
                    return@launch
                }

                _uiState.value = _uiState.value.copy(
                    inputText = extracted.take(MAX_INPUT_LEN),
                    translatedText = visionPayload.translatedText,
                    readingKana = visionPayload.readingKana,
                    romaji = visionPayload.romaji,
                    nuanceNote = visionPayload.nuanceNote,
                    breakdown = visionPayload.breakdown,
                    imageBlocks = visionPayload.imageBlocks,
                    isReadingImage = false,
                    isTranslating = false,
                    errorMessage = null
                )
                saveHistoryItem(
                    TranslationHistoryItem(
                        id = System.currentTimeMillis(),
                        mode = mode,
                        sourceText = extracted.take(MAX_INPUT_LEN),
                        translatedText = visionPayload.translatedText,
                        readingKana = visionPayload.readingKana,
                        romaji = visionPayload.romaji
                    )
                )
            } catch (e: Exception) {
                Log.e(TAG, "Image translation failed: ${e.message}", e)
                _uiState.value = _uiState.value.copy(
                    isReadingImage = false,
                    isTranslating = false,
                    errorMessage = e.message?.takeIf { it.isNotBlank() }
                        ?: "Chưa thể dịch ảnh lúc này. Vui lòng kiểm tra kết nối mạng và thử lại."
                )
            } finally {
                if (aiBitmap != null && aiBitmap !== previewBmp && !aiBitmap.isRecycled) {
                    aiBitmap.recycle()
                }
            }
        }
    }

    private suspend fun executeTextTranslation(
        text: String,
        saveToHistory: Boolean = true,
        forceRefresh: Boolean = false
    ) {
        val state = _uiState.value
        val mode = state.translationMode
        val cacheKey = "${mode.name}|$text"

        if (forceRefresh) {
            cache.remove(cacheKey)
        } else {
            cache[cacheKey]?.let { cached ->
                _uiState.value = _uiState.value.copy(
                    translatedText = cached.translatedText,
                    readingKana = cached.readingKana,
                    romaji = cached.romaji,
                    nuanceNote = cached.nuanceNote,
                    breakdown = cached.breakdown,
                    isTranslating = false,
                    errorMessage = null
                )
                return
            }
        }

        _uiState.value = _uiState.value.copy(isTranslating = true, errorMessage = null)
        try {
            val payload = try {
                translateTextWithAi(text, mode)
            } catch (aiErr: Exception) {
                Log.w(TAG, "AI translate failed, using fallback: ${aiErr.message}")
                translateTextWithGoogleFallback(text, mode)
            }

            if (payload.translatedText.isBlank()) {
                throw IllegalStateException("Chưa nhận được bản dịch hợp lệ.")
            }

            if (payload.isEnhanced) {
                cache[cacheKey] = payload
            }
            _uiState.value = _uiState.value.copy(
                translatedText = payload.translatedText,
                readingKana = payload.readingKana,
                romaji = payload.romaji,
                nuanceNote = payload.nuanceNote,
                breakdown = payload.breakdown,
                isTranslating = false,
                errorMessage = null
            )
            if (saveToHistory) {
                saveHistoryItem(
                    TranslationHistoryItem(
                        id = System.currentTimeMillis(),
                        mode = mode,
                        sourceText = text,
                        translatedText = payload.translatedText,
                        readingKana = payload.readingKana,
                        romaji = payload.romaji
                    )
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Translation failed: ${e.message}", e)
            _uiState.value = _uiState.value.copy(
                isTranslating = false,
                errorMessage = "Không thể dịch lúc này. Vui lòng kiểm tra kết nối mạng và thử lại."
            )
        }
    }

    private suspend fun generateTaggedWithFallback(
        promptBlock: Content,
        requireExtracted: Boolean
    ): TranslationPayload {
        val models = listOf("primary" to primaryModel, "fallback" to fallbackModel)
        var lastError: Exception? = null
        for ((name, model) in models) {
            try {
                val raw = model.generateContent(promptBlock).text.orEmpty()
                val parsed = parseTaggedPayload(raw)
                val valid = parsed.translatedText.isNotBlank() &&
                    (!requireExtracted || parsed.extractedText.isNotBlank())
                if (valid) {
                    return parsed.copy(isEnhanced = true)
                }
                Log.w(TAG, "$name model returned incomplete tagged payload (len=${raw.length})")
                lastError = IllegalStateException("Phản hồi từ $name model chưa đầy đủ")
            } catch (e: Exception) {
                Log.w(TAG, "$name model failed (${e.message}), trying next if available")
                lastError = e
            }
        }
        throw lastError ?: IllegalStateException("Không nhận được bản dịch hợp lệ.")
    }

    private suspend fun translateTextWithAi(
        text: String,
        mode: TranslationMode
    ): TranslationPayload {
        val isLong = text.length > 250
        val readingRule = if (isLong) {
            "Văn bản dài (>250 ký tự): để trống [KANA] và [ROMAJI] để ưu tiên bản dịch đầy đủ và tự nhiên nhất."
        } else {
            "Điền đầy đủ cách đọc Hiragana/Katakana vào [KANA] và Romaji vào [ROMAJI]."
        }

        val instruction = if (mode == TranslationMode.JA_TO_VI) {
            """
            Hãy dịch đoạn tiếng Nhật sau sang tiếng Việt tự nhiên, mượt mà, đúng ngữ cảnh và giọng văn của bản gốc.
            $readingRule

            Văn bản gốc:
            $text

            Trả về đúng định dạng sau (không thêm văn bản ngoài các thẻ):
            [TRANSLATED]
            (bản dịch tiếng Việt hoàn chỉnh, giữ nguyên ngắt đoạn)
            [/TRANSLATED]
            [KANA]
            (cách đọc Hiragana/Katakana nếu ngắn, ngược lại để trống)
            [/KANA]
            [ROMAJI]
            (cách đọc Romaji nếu ngắn, ngược lại để trống)
            [/ROMAJI]
            [NUANCE]
            (1 câu ngắn giải thích sắc thái, ngữ pháp hoặc ngữ cảnh nổi bật; hoặc để trống)
            [/NUANCE]
            [VOCAB]
            (tối đa 6 từ/cụm từ quan trọng, mỗi dòng một mục theo dạng: từ gốc ||| cách đọc hiragana ||| nghĩa tiếng Việt ngắn gọn. Nếu bản gốc viết Hiragana thì ghi kèm Kanji dạng: まずしい (貧しい) ||| まずしい ||| nghèo khó)
            [/VOCAB]
            """.trimIndent()
        } else {
            """
            Hãy dịch đoạn tiếng Việt sau sang tiếng Nhật tự nhiên, chuẩn xác (dùng thể lịch sự tiêu chuẩn です/ます khi là câu giao tiếp).
            $readingRule

            Văn bản gốc:
            $text

            Trả về đúng định dạng sau (không thêm văn bản ngoài các thẻ):
            [TRANSLATED]
            (bản dịch tiếng Nhật tự nhiên, đúng sắc thái yêu cầu)
            [/TRANSLATED]
            [KANA]
            (cách đọc Hiragana/Katakana nếu ngắn, ngược lại để trống)
            [/KANA]
            [ROMAJI]
            (cách đọc Romaji nếu ngắn, ngược lại để trống)
            [/ROMAJI]
            [NUANCE]
            (1 câu ngắn giải thích cách dùng hoặc sắc thái câu tiếng Nhật; hoặc để trống)
            [/NUANCE]
            [VOCAB]
            (tối đa 6 từ/cụm từ tiếng Nhật quan trọng, mỗi dòng một mục theo dạng: từ tiếng Nhật ||| cách đọc hiragana ||| nghĩa tiếng Việt ngắn gọn)
            [/VOCAB]
            """.trimIndent()
        }

        return generateTaggedWithFallback(
            promptBlock = content { text(instruction) },
            requireExtracted = false
        )
    }

    private suspend fun translateImageWithAi(
        bitmap: Bitmap,
        mode: TranslationMode
    ): TranslationPayload {
        val directionDesc = if (mode == TranslationMode.JA_TO_VI) {
            "Đọc TOÀN BỘ 100% chữ tiếng Nhật có nghĩa trong ảnh từ dòng ĐẦU TIÊN đến dòng CUỐI CÙNG (hỗ trợ cả chữ dọc lẫn chữ ngang, bài đọc dài, truyện cổ tích toàn Hiragana, biển báo, thực đơn, bao bì, sách báo, ảnh chụp màn hình, chữ viết tay), rồi dịch đầy đủ, tự nhiên sang tiếng Việt đúng ngữ cảnh."
        } else {
            "Đọc TOÀN BỘ 100% chữ tiếng Việt có nghĩa trong ảnh từ dòng ĐẦU TIÊN đến dòng CUỐI CÙNG, rồi dịch đầy đủ, tự nhiên sang tiếng Nhật (dùng thể lịch sự tiêu chuẩn です/ます khi phù hợp)."
        }
        val prompt = """
            $directionDesc
            QUY TẮC BẮT BUỘC:
            - TUYỆT ĐỐI KHÔNG bỏ sót, cắt bớt hoặc tóm tắt bất kỳ dòng hay đoạn nào dù ảnh có nhiều chữ.
            - Giữ nguyên thứ tự đọc từ trên xuống dưới (hoặc phải sang trái nếu là văn bản dọc tiếng Nhật).
            - Bỏ qua nhiễu nền, hình trang trí, watermark hoặc địa chỉ web trang trí không phải nội dung chính.
            - Với văn bản dài (>250 ký tự): để trống [KANA], [ROMAJI] và phần cách đọc giữa ||| trong [BLOCKS] để ưu tiên trích xuất & dịch đủ 100% nội dung.

            Trả về đúng định dạng sau (không thêm văn bản ngoài các thẻ):
            [EXTRACTED]
            (toàn bộ văn bản gốc đầy đủ từ đầu đến cuối, giữ xuống dòng giữa các đoạn)
            [/EXTRACTED]
            [TRANSLATED]
            (bản dịch đầy đủ tự nhiên từ đầu đến cuối, giữ xuống dòng tương ứng)
            [/TRANSLATED]
            [KANA]
            (cách đọc Hiragana/Katakana nếu đoạn ngắn, ngược lại để trống)
            [/KANA]
            [ROMAJI]
            (cách đọc Romaji nếu đoạn ngắn, ngược lại để trống)
            [/ROMAJI]
            [NUANCE]
            (mô tả ngắn gọn ngữ cảnh ảnh như truyện ngắn, thực đơn, biển báo... nếu hữu ích)
            [/NUANCE]
            [BLOCKS]
            (mỗi đoạn/nhãn một dòng theo dạng: văn bản gốc ||| cách đọc kana nếu ngắn ||| bản dịch đoạn đó)
            [/BLOCKS]
            [VOCAB]
            (tối đa 8 từ khóa quan trọng, mỗi dòng một mục: từ gốc ||| cách đọc hiragana ||| nghĩa tiếng Việt ngắn gọn. Nếu gốc là Hiragana thì kèm Kanji dạng: まずしい (貧しい) ||| まずしい ||| nghèo khó)
            [/VOCAB]
        """.trimIndent()

        return generateTaggedWithFallback(
            promptBlock = content {
                image(bitmap)
                text(prompt)
            },
            requireExtracted = true
        )
    }

    private suspend fun translateImageWithFallback(
        bitmap: Bitmap,
        mode: TranslationMode
    ): TranslationPayload {
        val options = if (mode == TranslationMode.JA_TO_VI) {
            JapaneseTextRecognizerOptions.Builder().build()
        } else {
            TextRecognizerOptions.DEFAULT_OPTIONS
        }
        val recognizer = TextRecognition.getClient(options)
        val visionText = try {
            recognizer.process(InputImage.fromBitmap(bitmap, 0)).await()
        } finally {
            recognizer.close()
        }

        val joiner = if (mode == TranslationMode.JA_TO_VI) "" else " "
        val sortedBlocks = visionText.textBlocks.sortedWith(
            compareBy(
                { it.boundingBox?.top ?: Int.MAX_VALUE },
                { it.boundingBox?.left ?: Int.MAX_VALUE }
            )
        )
        val rawBlocks = sortedBlocks.mapNotNull { block ->
            val cleaned = block.lines
                .sortedBy { it.boundingBox?.top ?: Int.MAX_VALUE }
                .map { line ->
                    val elements = line.elements
                    if (elements.isNotEmpty() && mode != TranslationMode.JA_TO_VI) {
                        elements.joinToString(" ") { it.text.trim() }.trim()
                    } else {
                        line.text.trim()
                    }
                }
                .filter { it.isNotBlank() }
                .joinToString(joiner)
                .trim()
            cleaned.takeIf { it.isNotBlank() }
        }

        if (rawBlocks.isEmpty()) {
            return TranslationPayload(extractedText = "", translatedText = "", isEnhanced = false)
        }

        val combined = rawBlocks.joinToString("\n")

        // Even if vision failed, still try AI text translation for superior quality
        val aiTextResult = runCatching {
            translateTextWithAi(combined, mode)
        }.onFailure {
            Log.w(TAG, "AI text retry after vision fallback also failed: ${it.message}")
        }.getOrNull()

        if (aiTextResult != null && aiTextResult.translatedText.isNotBlank()) {
            return aiTextResult.copy(
                extractedText = combined,
                isEnhanced = true
            )
        }

        val fullTranslation = translateTextWithGoogleFallback(combined, mode)
        val translatedLines = fullTranslation.translatedText
            .split("\n")
            .map { it.trim() }

        val blockTranslations = if (translatedLines.size == rawBlocks.size) {
            rawBlocks.zip(translatedLines) { orig, trans ->
                ImageTextBlock(original = orig, reading = "", translated = trans)
            }
        } else {
            // Translate grouped batches so every block keeps its exact translation cleanly
            val grouped = mutableListOf<ImageTextBlock>()
            for (batch in rawBlocks.chunked(4)) {
                val batchText = batch.joinToString("\n")
                val batchTrans = runCatching { translateTextWithGoogleFallback(batchText, mode).translatedText }
                    .getOrDefault("")
                    .split("\n")
                    .map { it.trim() }
                if (batchTrans.size == batch.size) {
                    batch.zip(batchTrans) { orig, trans ->
                        if (trans.isNotBlank()) grouped.add(ImageTextBlock(orig, "", trans))
                    }
                } else {
                    for (orig in batch) {
                        val single = runCatching { translateSingleGoogleChunk(orig, mode).translatedText }
                            .getOrDefault("")
                        if (single.isNotBlank()) grouped.add(ImageTextBlock(orig, "", single))
                    }
                }
            }
            grouped
        }

        return fullTranslation.copy(
            extractedText = combined,
            imageBlocks = blockTranslations,
            isEnhanced = false
        )
    }

    private fun splitIntoChunks(text: String, maxLen: Int): List<String> {
        val trimmed = text.take(MAX_INPUT_LEN).trim()
        if (trimmed.length <= maxLen) return listOf(trimmed)

        val chunks = mutableListOf<String>()
        val paragraphs = trimmed.split("\n")
        val current = StringBuilder()

        fun flush() {
            val s = current.toString().trimEnd('\n')
            if (s.isNotBlank()) chunks.add(s)
            current.clear()
        }

        for (para in paragraphs) {
            if (para.length <= maxLen) {
                if (current.isNotEmpty() && current.length + 1 + para.length > maxLen) {
                    flush()
                }
                if (current.isNotEmpty()) current.append('\n')
                current.append(para)
            } else {
                // Split long paragraph along Japanese/Vietnamese sentence delimiters
                if (current.isNotEmpty()) flush()
                var start = 0
                while (start < para.length) {
                    val end = (start + maxLen).coerceAtMost(para.length)
                    if (end == para.length) {
                        chunks.add(para.substring(start, end))
                        break
                    }
                    val slice = para.substring(start, end)
                    val breakIdx = max(
                        max(slice.lastIndexOf('。'), slice.lastIndexOf('.')),
                        max(slice.lastIndexOf('？'), max(slice.lastIndexOf('！'), slice.lastIndexOf(' ')))
                    )
                    val cut = if (breakIdx > maxLen / 3) start + breakIdx + 1 else end
                    chunks.add(para.substring(start, cut).trim())
                    start = cut
                }
            }
        }
        flush()
        return chunks.filter { it.isNotBlank() }
    }

    private suspend fun translateTextWithGoogleFallback(
        text: String,
        mode: TranslationMode
    ): TranslationPayload {
        val chunks = splitIntoChunks(text, GOOGLE_CHUNK_MAX_LEN)
        if (chunks.isEmpty()) return TranslationPayload(translatedText = "", isEnhanced = false)
        if (chunks.size == 1) return translateSingleGoogleChunk(chunks.first(), mode)

        val translatedParts = mutableListOf<String>()
        val romajiParts = mutableListOf<String>()
        for (chunk in chunks) {
            val part = translateSingleGoogleChunk(chunk, mode)
            if (part.translatedText.isNotBlank()) {
                translatedParts.add(part.translatedText)
            }
            if (part.romaji.isNotBlank()) {
                romajiParts.add(part.romaji)
            }
        }
        return TranslationPayload(
            translatedText = translatedParts.joinToString("\n"),
            romaji = romajiParts.joinToString(" ").take(400),
            isEnhanced = false
        )
    }

    private suspend fun translateSingleGoogleChunk(
        text: String,
        mode: TranslationMode
    ): TranslationPayload = withContext(Dispatchers.IO) {
        val encoded = URLEncoder.encode(text, "UTF-8")
        val url = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=${mode.fromCode}&tl=${mode.toCode}&dt=t&dt=rm&q=$encoded"
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (Android)")
            .build()

        httpClient.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful || body.isBlank()) {
                throw IllegalStateException("Dịch dự phòng thất bại (${response.code})")
            }
            val root = JSONArray(body)
            val segments = root.optJSONArray(0)
                ?: throw IllegalStateException("Dữ liệu dịch dự phòng không hợp lệ")
            val sb = StringBuilder()
            var romaji = ""
            for (i in 0 until segments.length()) {
                val seg = segments.optJSONArray(i) ?: continue
                val translatedPart = seg.optString(0)
                if (translatedPart.isNotEmpty() && translatedPart != "null") {
                    sb.append(translatedPart)
                }
                if (seg.length() >= 3) {
                    val rmCandidate = if (mode == TranslationMode.VI_TO_JA) seg.optString(2) else seg.optString(3)
                    if (rmCandidate.isNotBlank() && rmCandidate != "null") {
                        romaji = if (romaji.isBlank()) rmCandidate else "$romaji $rmCandidate"
                    }
                }
            }
            TranslationPayload(
                translatedText = sb.toString().trim(),
                romaji = romaji.trim(),
                isEnhanced = false
            )
        }
    }

    private fun readStreamFully(input: java.io.InputStream): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(16 * 1024)
        while (true) {
            val read = input.read(buf)
            if (read == -1) break
            out.write(buf, 0, read)
        }
        return out.toByteArray()
    }

    private fun readAllUriBytes(context: Context, uri: Uri, expectedSize: Long): ByteArray? {
        var bestBytes: ByteArray? = null
        var declaredLen = -1L

        runCatching {
            context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                declaredLen = afd.declaredLength
                afd.createInputStream().use { input ->
                    bestBytes = readStreamFully(input)
                }
            }
        }.onFailure {
            Log.w(TAG, "openAssetFileDescriptor read failed: ${it.message}")
        }

        val targetLen = max(expectedSize, declaredLen)
        val currentSize = bestBytes?.size?.toLong() ?: 0L
        if (bestBytes == null || bestBytes!!.isEmpty() || (targetLen > 0L && currentSize < targetLen)) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    val fallbackBytes = readStreamFully(input)
                    if (fallbackBytes.size > (bestBytes?.size ?: 0)) {
                        bestBytes = fallbackBytes
                    }
                }
            }.onFailure {
                Log.w(TAG, "openInputStream read failed: ${it.message}")
            }
        }

        return bestBytes?.takeIf { it.isNotEmpty() }
    }

    private fun isBottomBandTransparentZero(bitmap: Bitmap): Boolean {
        if (!bitmap.hasAlpha() || bitmap.width < 10 || bitmap.height < 20) return false
        val y1 = (bitmap.height * 0.88f).toInt().coerceIn(0, bitmap.height - 1)
        val y2 = (bitmap.height - 3).coerceIn(0, bitmap.height - 1)
        val samples = 20
        val step = max(1, bitmap.width / samples)
        var checked = 0
        for (x in 0 until bitmap.width step step) {
            if (bitmap.getPixel(x, y1) != 0 || bitmap.getPixel(x, y2) != 0) {
                return false
            }
            checked++
        }
        return checked > 0
    }

    private suspend fun decodeImageSafely(
        context: Context,
        uri: Uri,
        maxEdge: Int
    ): DecodedImageResult? = withContext(Dispatchers.IO) {
        val mimeType = runCatching { context.contentResolver.getType(uri) }.getOrNull()
        val expectedSize = runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
                val idx = c.getColumnIndex(OpenableColumns.SIZE)
                if (idx >= 0 && c.moveToFirst() && !c.isNull(idx)) c.getLong(idx) else -1L
            } ?: -1L
        }.getOrDefault(-1L)

        val bytes = readAllUriBytes(context, uri, expectedSize) ?: return@withContext null
        val cacheDir = File(context.cacheDir, "translation_photos").apply { mkdirs() }
        val tempFile = File(cacheDir, "decode_tmp_${System.currentTimeMillis()}.bin")

        var partialError: Int? = null
        var decodedBitmap: Bitmap? = null

        try {
            FileOutputStream(tempFile).use { it.write(bytes) }

            // API 28+: decode from seekable local temp file with strict partial-image reporting
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                decodedBitmap = runCatching {
                    val source = ImageDecoder.createSource(tempFile)
                    ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                        decoder.isMutableRequired = false
                        decoder.setOnPartialImageListener { ex ->
                            partialError = ex.error
                            false
                        }
                        val w = info.size.width
                        val h = info.size.height
                        val maxDim = max(w, h)
                        if (maxDim > maxEdge && maxDim > 0) {
                            val scale = maxEdge.toFloat() / maxDim.toFloat()
                            decoder.setTargetSize(
                                max(1, (w * scale).roundToInt()),
                                max(1, (h * scale).roundToInt())
                            )
                        }
                    }
                }.onFailure {
                    Log.w(TAG, "ImageDecoder failed (partialError=$partialError), falling back to BitmapFactory.decodeByteArray: ${it.message}")
                }.getOrNull()
            }

            // Fallback / API 26–27: decode directly from byte array (guaranteed seekable)
            if (decodedBitmap == null) {
                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, boundsOpts)

                val srcW = boundsOpts.outWidth
                val srcH = boundsOpts.outHeight
                if (srcW > 0 && srcH > 0) {
                    var inSampleSize = 1
                    while (max(srcW / inSampleSize, srcH / inSampleSize) > maxEdge * 1.5f) {
                        inSampleSize *= 2
                    }

                    val decodeOpts = BitmapFactory.Options().apply {
                        this.inSampleSize = inSampleSize
                        inPreferredConfig = Bitmap.Config.ARGB_8888
                    }
                    val raw = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
                    if (raw != null) {
                        val orientation = runCatching {
                            bytes.inputStream().use { stream ->
                                ExifInterface(stream).getAttributeInt(
                                    ExifInterface.TAG_ORIENTATION,
                                    ExifInterface.ORIENTATION_NORMAL
                                )
                            }
                        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

                        val matrix = Matrix()
                        when (orientation) {
                            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
                            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
                            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
                            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
                            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
                        }

                        val rotated = if (!matrix.isIdentity) {
                            val out = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
                            if (out !== raw) raw.recycle()
                            out
                        } else {
                            raw
                        }

                        val maxDim = max(rotated.width, rotated.height)
                        decodedBitmap = if (maxDim > maxEdge) {
                            val scale = maxEdge.toFloat() / maxDim.toFloat()
                            val newW = max(1, (rotated.width * scale).roundToInt())
                            val newH = max(1, (rotated.height * scale).roundToInt())
                            val scaled = Bitmap.createScaledBitmap(rotated, newW, newH, true)
                            if (scaled !== rotated) rotated.recycle()
                            scaled
                        } else {
                            rotated
                        }
                    }
                }
            }
        } finally {
            runCatching { if (tempFile.exists()) tempFile.delete() }
        }

        val finalBitmap = decodedBitmap ?: return@withContext null
        val bottomAllZero = isBottomBandTransparentZero(finalBitmap)
        val isPartial = (expectedSize > 0L && bytes.size.toLong() < expectedSize) ||
            partialError != null ||
            bottomAllZero

        Log.i(
            TAG,
            "Decoded image: mime=$mimeType, expectedBytes=$expectedSize, readBytes=${bytes.size}, dim=${finalBitmap.width}x${finalBitmap.height}, partialError=$partialError, bottomAllZero=$bottomAllZero"
        )

        DecodedImageResult(bitmap = finalBitmap, isPartialOrTruncated = isPartial)
    }

    private fun extractTagContent(raw: String, tag: String): String {
        val openPattern = Regex("\\[$tag\\]", RegexOption.IGNORE_CASE)
        val openMatch = openPattern.find(raw) ?: return ""
        val contentStart = openMatch.range.last + 1

        val closePattern = Regex("\\[/$tag\\]", RegexOption.IGNORE_CASE)
        val closeMatch = closePattern.find(raw, startIndex = contentStart)

        val nextTags = KNOWN_TAGS.filterNot { it.equals(tag, ignoreCase = true) }
        val nextOpenPattern = Regex("\\[(?:${nextTags.joinToString("|")})\\]", RegexOption.IGNORE_CASE)
        val nextOpenMatch = nextOpenPattern.find(raw, startIndex = contentStart)

        val contentEnd = when {
            closeMatch != null && nextOpenMatch != null -> minOf(closeMatch.range.first, nextOpenMatch.range.first)
            closeMatch != null -> closeMatch.range.first
            nextOpenMatch != null -> nextOpenMatch.range.first
            else -> raw.length
        }

        return if (contentEnd >= contentStart) raw.substring(contentStart, contentEnd).trim() else ""
    }

    private fun parseTaggedPayload(raw: String): TranslationPayload {
        val blocksRaw = extractTagContent(raw, "BLOCKS")
        val blocks = parsePipeBlocks(blocksRaw)
        val vocabRaw = extractTagContent(raw, "VOCAB")
        val breakdown = parsePipeBreakdown(vocabRaw)

        var extracted = extractTagContent(raw, "EXTRACTED")
        var translated = extractTagContent(raw, "TRANSLATED")
        val kana = extractTagContent(raw, "KANA")
        val romaji = extractTagContent(raw, "ROMAJI")
        val nuance = extractTagContent(raw, "NUANCE")

        if (blocks.isNotEmpty()) {
            val joinedOrig = blocks.joinToString("\n") { it.original }
            val joinedTrans = blocks.joinToString("\n") { it.translated }
            if (extracted.isBlank() || (joinedOrig.length > extracted.length * 1.25 && joinedOrig.length > 60)) {
                extracted = joinedOrig
            }
            if (translated.isBlank() || (joinedTrans.length > translated.length * 1.25 && joinedTrans.length > 60)) {
                translated = joinedTrans
            }
        }

        return TranslationPayload(
            extractedText = extracted,
            translatedText = translated,
            readingKana = kana,
            romaji = romaji,
            nuanceNote = nuance,
            breakdown = breakdown,
            imageBlocks = blocks,
            isEnhanced = true
        )
    }

    private fun parsePipeBreakdown(raw: String): List<VocabBreakdownItem> {
        if (raw.isBlank()) return emptyList()
        return raw.lines().mapNotNull { line ->
            val cleaned = line.trim().removePrefix("- ").removePrefix("* ").trim()
            if (cleaned.isEmpty() || !cleaned.contains("|||")) return@mapNotNull null
            val parts = cleaned.split("|||").map { it.trim() }
            when {
                parts.size >= 3 && parts[0].isNotEmpty() && parts[2].isNotEmpty() -> {
                    VocabBreakdownItem(surface = parts[0], reading = parts[1], meaning = parts[2])
                }
                parts.size == 2 && parts[0].isNotEmpty() && parts[1].isNotEmpty() -> {
                    VocabBreakdownItem(surface = parts[0], reading = "", meaning = parts[1])
                }
                else -> null
            }
        }
    }

    private fun parsePipeBlocks(raw: String): List<ImageTextBlock> {
        if (raw.isBlank()) return emptyList()
        return raw.lines().mapNotNull { line ->
            val cleaned = line.trim().removePrefix("- ").removePrefix("* ").trim()
            if (cleaned.isEmpty() || !cleaned.contains("|||")) return@mapNotNull null
            val parts = cleaned.split("|||").map { it.trim() }
            when {
                parts.size >= 3 && parts[0].isNotEmpty() && parts[2].isNotEmpty() -> {
                    ImageTextBlock(original = parts[0], reading = parts[1], translated = parts[2])
                }
                parts.size == 2 && parts[0].isNotEmpty() && parts[1].isNotEmpty() -> {
                    ImageTextBlock(original = parts[0], reading = "", translated = parts[1])
                }
                else -> null
            }
        }
    }

    private fun loadHistory(): List<TranslationHistoryItem> {
        return runCatching {
            val raw = prefs.getString(KEY_HISTORY, null) ?: return emptyList()
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val modeName = o.optString("mode", TranslationMode.JA_TO_VI.name)
                    val mode = runCatching { TranslationMode.valueOf(modeName) }
                        .getOrDefault(TranslationMode.JA_TO_VI)
                    val src = o.optString("sourceText").trim()
                    val dst = o.optString("translatedText").trim()
                    if (src.isNotEmpty() && dst.isNotEmpty()) {
                        add(
                            TranslationHistoryItem(
                                id = o.optLong("id", System.currentTimeMillis()),
                                mode = mode,
                                sourceText = src,
                                translatedText = dst,
                                readingKana = o.optString("readingKana").trim(),
                                romaji = o.optString("romaji").trim()
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveHistoryItem(item: TranslationHistoryItem) {
        val current = _uiState.value.history
        val deduped = listOf(item) + current.filterNot {
            it.mode == item.mode && it.sourceText.equals(item.sourceText, ignoreCase = true)
        }
        val trimmed = deduped.take(MAX_HISTORY)
        _uiState.value = _uiState.value.copy(history = trimmed)

        val arr = JSONArray()
        trimmed.forEach { h ->
            arr.put(
                JSONObject().apply {
                    put("id", h.id)
                    put("mode", h.mode.name)
                    put("sourceText", h.sourceText)
                    put("translatedText", h.translatedText)
                    put("readingKana", h.readingKana)
                    put("romaji", h.romaji)
                }
            )
        }
        prefs.edit().putString(KEY_HISTORY, arr.toString()).apply()
    }

    override fun onCleared() {
        super.onCleared()
        translateJob?.cancel()
        imageJob?.cancel()
        speechToTextManager?.destroy()
    }
}
