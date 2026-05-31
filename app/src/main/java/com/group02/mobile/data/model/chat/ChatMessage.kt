package com.group02.mobile.data.model.chat

data class ChatMessage(
    val text : String,
    val isUser : Boolean,
    val timestamp : Long = System.currentTimeMillis()
)
