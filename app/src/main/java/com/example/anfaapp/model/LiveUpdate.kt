package com.example.anfaapp.model

data class LiveUpdate(
    val id: String = "",
    val text: String = "",
    val timestamp: Long = System.currentTimeMillis()
)
