package com.group02.mobile.data.model.chat

data class ChatMessage(
    val text: String,
    val isUser: Boolean,
    val japaneseText: String? = null,
    val vietnameseText: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)
