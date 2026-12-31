package com.example.data.model

data class InspectedWordLog(
    val targetLanguage: String,
    val word: String,
    val reading: String,
    val romanized: String,
    val meaning: String,
    val pos: String,
    val timestamp: Long
)
