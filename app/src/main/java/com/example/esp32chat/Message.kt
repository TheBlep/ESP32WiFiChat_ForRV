package com.example.esp32chat

enum class MessageType { SENT, RECEIVED, SYSTEM }

data class Message(
    val text: String,
    val type: MessageType,
    val timestamp: Long = System.currentTimeMillis(),
)
