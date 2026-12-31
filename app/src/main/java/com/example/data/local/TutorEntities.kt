package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "chat_sessions")
data class ChatSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val targetLanguage: String,
    val preview: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "chat_messages",
    foreignKeys = [
        ForeignKey(
            entity = ChatSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("sessionId")]
)
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val isUser: Boolean,
    val userText: String = "",
    val replyJson: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "saved_words",
    indices = [Index(value = ["targetLanguage", "word"], unique = true)]
)
data class SavedWordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val targetLanguage: String,
    val word: String,
    val reading: String,
    val romanized: String,
    val meaning: String,
    val pos: String,
    val usageNote: String,
    val savedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "saved_tips",
    indices = [Index(value = ["targetLanguage", "title"], unique = true)]
)
data class SavedTipEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val targetLanguage: String,
    val category: String,
    val title: String,
    val content: String,
    val exampleSentence: String,
    val savedAt: Long = System.currentTimeMillis()
)
