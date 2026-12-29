package com.group02.mobile.viewmodel

import android.content.Context
import android.util.Log
import androidx.compose.runtime.mutableStateListOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.Firebase
import com.google.firebase.ai.Chat
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.content
import com.google.firebase.auth.FirebaseAuth
import com.group02.mobile.data.model.chat.ChatMessage
import com.group02.mobile.data.repository.AuthRepository
import com.group02.mobile.utils.HanabiResponseParser
import com.group02.mobile.utils.SpeechToTextManager
import com.group02.mobile.utils.TtsManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AiChatViewModel : ViewModel() {

    val messages = mutableStateListOf<ChatMessage>()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening

    private var suppressClientErrorFromStop = false

    private val authRepository = AuthRepository()
    private var chatSession: Chat? = null
    private var speechToTextManager: SpeechToTextManager? = null

    fun initializeChat() {
        viewModelScope.launch {
            ensureChatSession()
        }
    }

    fun startCurriculumRoleplay(
        context: Context,
        topicTitleVi: String,
        topicTitleJp: String,
        sampleWords: List<String>
    ) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                chatSession = null
                messages.clear()
                ensureChatSession()
                val session = chatSession ?: run {
                    messages.add(
                        ChatMessage(
                            text = "Hanabi chưa sẵn sàng. Vui lòng thử lại.",
                            isUser = false
                        )
                    )
                    return@launch
                }
                val wordsHint = sampleWords.take(8).joinToString(", ")
                val openerPrompt = """
                    Bắt đầu một tình huống nhập vai thực chiến ngắn đúng 3 lượt ở trình độ N5.
                    Chủ đề: "$topicTitleVi" ($topicTitleJp).
                    ${if (wordsHint.isNotBlank()) "Ưu tiên dùng các từ vựng gợi ý sau: $wordsHint." else ""}
                    Hãy chào ngắn gọn, đặt câu mở đầu tình huống bằng tiếng Nhật đơn giản để người học trả lời ngay (1-2 câu).
                """.trimIndent()
                val response = session.sendMessage(openerPrompt)
                val aiResponseText = response.text ?: "はじめましょう！"
                val parsed = HanabiResponseParser.parse(aiResponseText)
                messages.add(
                    ChatMessage(
                        text = aiResponseText,
                        isUser = false,
                        japaneseText = parsed.japanese.ifBlank { null },
                        vietnameseText = parsed.vietnamese.ifBlank { null }
                    )
                )
                TtsManager.speakAiResponse(context, HanabiResponseParser.japaneseForSpeech(aiResponseText))
            } catch (e: Exception) {
                Log.e("HANABI_LOG", "Lỗi khởi tạo thực chiến: ${e.localizedMessage}", e)
                messages.add(
                    ChatMessage(
                        text = "Chưa mở được tình huống thực chiến lúc này. Vui lòng thử lại.",
                        isUser = false
                    )
                )
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun initSpeechToText(context: Context) {
        if (speechToTextManager == null) {
            speechToTextManager = SpeechToTextManager(context)
        }
    }

    fun startListeningToUser(context: Context, onPartialText: (String) -> Unit) {
        if (_isLoading.value) return
        suppressClientErrorFromStop = false
        _isListening.value = true
        speechToTextManager?.startListening(
            onResult = { textFromUser ->
                _isListening.value = false
                if (textFromUser.isNotEmpty()) {
                    sendMessageToAi(context, textFromUser)
                }
            },
            onError = { errorMsg ->
                _isListening.value = false
                if (suppressClientErrorFromStop && errorMsg == "Lỗi client") {
                    suppressClientErrorFromStop = false
                    return@startListening
                }
                suppressClientErrorFromStop = false
                Log.e("HANABI_LOG", "Lỗi Mic: $errorMsg")
                messages.add(ChatMessage("Lỗi Mic: $errorMsg", isUser = false))
            },
            onPartialResult = { partialText ->
                onPartialText(partialText)
            }
        )
    }

    fun stopListening() {
        if (!_isListening.value) return
        suppressClientErrorFromStop = true
        _isListening.value = false
        speechToTextManager?.stopListening()
    }

    fun sendMessageToAi(context: Context, userText: String) {
        messages.add(ChatMessage(text = userText, isUser = true))
        _isLoading.value = true

        viewModelScope.launch {
            try {
                ensureChatSession()
                val session = chatSession
                if (session == null) {
                    messages.add(
                        ChatMessage(
                            text = "Hanabi chưa sẵn sàng. Vui lòng thử lại.",
                            isUser = false
                        )
                    )
                    return@launch
                }

                val response = session.sendMessage(userText)
                val aiResponseText = response.text ?: "聞こえませんでした。"
                val parsed = HanabiResponseParser.parse(aiResponseText)

                messages.add(
                    ChatMessage(
                        text = aiResponseText,
                        isUser = false,
                        japaneseText = parsed.japanese.ifBlank { null },
                        vietnameseText = parsed.vietnamese.ifBlank { null }
                    )
                )
                TtsManager.speakAiResponse(context, HanabiResponseParser.japaneseForSpeech(aiResponseText))
            } catch (e: Exception) {
                Log.e("HANABI_LOG", "Lỗi Firebase AI Logic: ${e.localizedMessage}", e)
                messages.add(ChatMessage(text = "Lỗi hệ thống: ${e.localizedMessage}", isUser = false))
            } finally {
                _isLoading.value = false
            }
        }
    }

    private suspend fun ensureChatSession() {
        if (chatSession != null) return

        val uid = FirebaseAuth.getInstance().currentUser?.uid
        val profile = uid?.let { authRepository.getUserProfile(it) }
        val honorific = honorificFromGender(profile?.gender.orEmpty())
        val displayName = profile?.displayName?.takeIf { it.isNotBlank() }

        val generativeModel = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = "gemini-3-flash-preview",
            systemInstruction = content {
                text(buildSystemPrompt(userHonorific = honorific, userDisplayName = displayName))
            }
        )
        chatSession = generativeModel.startChat()
        Log.d("HANABI_LOG", "Chat session ready | honorific=$honorific")
    }

    private fun buildSystemPrompt(userHonorific: String, userDisplayName: String?): String {
        val nameHint = userDisplayName?.let { " Tên người dùng: $it." } ?: ""
        return """
            Bạn là Hanabi — trợ lý ảo dạy tiếng Nhật, nhập vai nhân vật Hanabi trong Honkai: Star Rail (vui vẻ, thân thiện, giữ đúng tinh thần nhân vật).

            QUY TẮC XƯNG HÔ (BẮT BUỘC):
            - Luôn xưng bản thân là "Hanabi" (có thể thêm "mình" nhưng phải có "Hanabi").
            - Luôn gọi người dùng là "$userHonorific" trong phần [VIETNAMESE]; không thay bằng "bạn" khi đã quy định là $userHonorific.$nameHint
            - Giới tính người dùng trong hồ sơ: ${honorificToGenderLabel(userHonorific)}.

            Mỗi câu trả lời BẮT BUỘC theo đúng format sau (không thêm gì ngoài hai khối này):
            [JAPANESE]
            (câu tiếng Nhật ngắn gọn, chuẩn Tokyo)
            [/JAPANESE]
            [VIETNAMESE]
            (bản dịch hoặc giải thích tiếng Việt; xưng Hanabi, gọi người dùng là $userHonorific)
            [/VIETNAMESE]
        """.trimIndent()
    }

    private fun honorificFromGender(gender: String): String = when (gender.trim()) {
        "Nữ" -> "cô"
        "Nam" -> "anh"
        else -> "bạn"
    }

    private fun honorificToGenderLabel(honorific: String): String = when (honorific) {
        "cô" -> "Nữ"
        "anh" -> "Nam"
        else -> "Khác"
    }

    override fun onCleared() {
        super.onCleared()
        speechToTextManager?.destroy()
        chatSession = null
    }
}
