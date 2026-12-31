package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TutorDao {
    // Sessions
    @Query("SELECT * FROM chat_sessions ORDER BY updatedAt DESC")
    fun observeSessions(): Flow<List<ChatSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: ChatSessionEntity): Long

    @Query("UPDATE chat_sessions SET preview = :preview, updatedAt = :updatedAt, title = :title, targetLanguage = :targetLanguage WHERE id = :sessionId")
    suspend fun updateSessionMeta(
        sessionId: Long,
        title: String,
        targetLanguage: String,
        preview: String,
        updatedAt: Long
    )

    @Query("DELETE FROM chat_sessions WHERE id = :sessionId")
    suspend fun deleteSession(sessionId: Long)

    // Messages
    @Query("SELECT * FROM chat_messages WHERE sessionId = :sessionId ORDER BY timestamp ASC, id ASC")
    fun observeMessages(sessionId: Long): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages WHERE sessionId = :sessionId ORDER BY timestamp ASC, id ASC")
    suspend fun getMessagesOnce(sessionId: Long): List<ChatMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessageEntity): Long

    // Saved Words
    @Query("SELECT * FROM saved_words ORDER BY savedAt DESC")
    fun observeSavedWords(): Flow<List<SavedWordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSavedWord(word: SavedWordEntity): Long

    @Query("DELETE FROM saved_words WHERE id = :id")
    suspend fun deleteSavedWordById(id: Long)

    @Query("DELETE FROM saved_words WHERE targetLanguage = :language AND word = :word")
    suspend fun deleteSavedWord(language: String, word: String)

    // Saved Tips
    @Query("SELECT * FROM saved_tips ORDER BY savedAt DESC")
    fun observeSavedTips(): Flow<List<SavedTipEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSavedTip(tip: SavedTipEntity): Long

    @Query("DELETE FROM saved_tips WHERE id = :id")
    suspend fun deleteSavedTipById(id: Long)

    @Query("DELETE FROM saved_tips WHERE targetLanguage = :language AND title = :title")
    suspend fun deleteSavedTip(language: String, title: String)

    // Backup helpers
    @Query("SELECT * FROM chat_sessions ORDER BY updatedAt DESC")
    suspend fun getAllSessionsOnce(): List<ChatSessionEntity>

    @Query("SELECT * FROM saved_words ORDER BY savedAt DESC")
    suspend fun getAllSavedWordsOnce(): List<SavedWordEntity>

    @Query("SELECT * FROM saved_tips ORDER BY savedAt DESC")
    suspend fun getAllSavedTipsOnce(): List<SavedTipEntity>

    @Query("DELETE FROM chat_sessions")
    suspend fun clearSessions()

    @Query("DELETE FROM saved_words")
    suspend fun clearSavedWords()

    @Query("DELETE FROM saved_tips")
    suspend fun clearSavedTips()
}
