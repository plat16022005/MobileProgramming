package com.group02.mobile.viewmodel

import android.content.Context
import android.util.Log
import androidx.compose.runtime.mutableStateListOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.content
import com.group02.mobile.data.model.chat.ChatMessage
import com.group02.mobile.utils.SpeechToTextManager
import com.group02.mobile.utils.TtsManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class AiChatViewModel : ViewModel() {

    // Danh sách hiển thị bong bóng chat trên UI
    val messages = mutableStateListOf<ChatMessage>()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    // ── KHỞI TẠO BỘ SDK FIREBASE AI LOGIC TỐI TÂN ──
    // Chọn backend googleAI() để dùng Free Tier và gọi model 3.5 siêu cấp!
    private val generativeModel = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
        modelName = "gemini-3-flash-preview",
        systemInstruction = content {
            text("Mày là một trợ lý ảo dạy tiếng Nhật vui tính, thân thiện tên là Kaguya. " +
                    "Hãy giao tiếp với người dùng bằng tiếng Nhật chuẩn Tokyo ngắn gọn. " +
                    "Nếu câu nào quá phức tạp, có thể giải thích thêm một chút bằng tiếng Việt ở phía sau.")
        }
    )

    // Khởi tạo cuộc hội thoại có trạng thái nhớ ngữ cảnh ngầm định
    private val chatSession = generativeModel.startChat()

    private var speechToTextManager: SpeechToTextManager? = null

    init {
        Log.d("KAGUYA_LOG", "Firebase AI Logic với Gemini 3.5 đã thức tỉnh thành công!")
    }

    fun initSpeechToText(context: Context) {
        if (speechToTextManager == null) {
            speechToTextManager = SpeechToTextManager(context)
        }
    }

    fun startListeningToUser(context: Context, onPartialText: (String) -> Unit) {
        speechToTextManager?.startListening(
            onResult = { textFromUser ->
                if (textFromUser.isNotEmpty()) {
                    sendMessageToAi(context, textFromUser)
                }
            },
            onError = { errorMsg ->
                Log.e("KAGUYA_LOG", "Lỗi Mic: $errorMsg")
                messages.add(ChatMessage("Lỗi Mic: $errorMsg", isUser = false))
            },
            onPartialResult = { partialText ->
                onPartialText(partialText)
            }
        )
    }

    fun stopListening() {
        speechToTextManager?.stopListening()
    }

    fun sendMessageToAi(context: Context, userText: String) {
        messages.add(ChatMessage(text = userText, isUser = true))
        _isLoading.value = true

        viewModelScope.launch {
            try {
                // Gọi hàm generateContent truyền thống thông qua chatSession
                val response = chatSession.sendMessage(userText)
                val aiResponseText = response.text ?: "Ta chưa nghe rõ..."

                // Đẩy kết quả lên UI và ra lệnh cho TtsManager phát âm tiếng Nhật!
                messages.add(ChatMessage(text = aiResponseText, isUser = false))
                TtsManager.speakAiResponse(context, aiResponseText)

            } catch (e: Exception) {
                Log.e("KAGUYA_LOG", "Lỗi Firebase AI Logic: ${e.localizedMessage}", e)
                messages.add(ChatMessage(text = "Lỗi hệ thống: ${e.localizedMessage}", isUser = false))
            } finally {
                _isLoading.value = false
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        speechToTextManager?.destroy()
    }
}