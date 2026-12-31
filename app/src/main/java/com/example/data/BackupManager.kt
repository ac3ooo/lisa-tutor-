package com.example.data

import com.example.data.local.ChatMessageEntity
import com.example.data.local.ChatSessionEntity
import com.example.data.local.SavedTipEntity
import com.example.data.local.SavedWordEntity
import com.example.data.model.ExplanationLanguage
import com.example.data.model.InspectedWordLog
import com.example.data.model.ProficiencyLevel
import com.example.data.model.SprintProgress
import com.example.data.model.SrsCardState
import com.example.data.model.TutorPreferences
import org.json.JSONArray
import org.json.JSONObject

data class BackupPayload(
    val preferences: TutorPreferences,
    val sprintProgress: SprintProgress,
    val srsMap: Map<String, SrsCardState>,
    val inspectedHistory: List<InspectedWordLog>,
    val sessions: List<ChatSessionEntity>,
    val messagesBySessionIndex: List<List<ChatMessageEntity>>,
    val savedWords: List<SavedWordEntity>,
    val savedTips: List<SavedTipEntity>
)

object BackupCodec {
    private const val BACKUP_VERSION = 1

    fun encode(payload: BackupPayload): String {
        val root = JSONObject().apply {
            put("app", "Lisa Tutor")
            put("version", BACKUP_VERSION)
            put("exported_at", System.currentTimeMillis())

            put(
                "preferences",
                JSONObject().apply {
                    put("target_language", payload.preferences.targetLanguage)
                    put("proficiency_level", payload.preferences.proficiencyLevel.name)
                    put("explanation_language", payload.preferences.explanationLanguage.name)
                    put("show_reading", payload.preferences.showReading)
                    put("show_romanized", payload.preferences.showRomanized)
                    put("expand_breakdown", payload.preferences.expandBreakdownByDefault)
                    put("playback_speed", payload.preferences.playbackSpeed.toDouble())
                }
            )

            put(
                "sprint_progress",
                JSONObject().apply {
                    put("current_day", payload.sprintProgress.currentDay)
                    put("streak", payload.sprintProgress.streak)
                    put("words_inspected_today", payload.sprintProgress.wordsInspectedToday)
                    put("turns_logged_today", payload.sprintProgress.turnsLoggedToday)
                    put("last_active_date", payload.sprintProgress.lastActiveDate)
                }
            )

            val srsObj = JSONObject()
            payload.srsMap.forEach { (key, state) ->
                srsObj.put(
                    key,
                    JSONObject().apply {
                        put("bucket", state.bucket)
                        put("next_review_at", state.nextReviewAt)
                    }
                )
            }
            put("srs_map", srsObj)

            val inspectedArr = JSONArray()
            payload.inspectedHistory.forEach { item ->
                inspectedArr.put(
                    JSONObject().apply {
                        put("target_language", item.targetLanguage)
                        put("word", item.word)
                        put("reading", item.reading)
                        put("romanized", item.romanized)
                        put("meaning", item.meaning)
                        put("pos", item.pos)
                        put("timestamp", item.timestamp)
                    }
                )
            }
            put("inspected_history", inspectedArr)

            val sessionsArr = JSONArray()
            payload.sessions.forEachIndexed { idx, session ->
                val msgArr = JSONArray()
                payload.messagesBySessionIndex.getOrNull(idx).orEmpty().forEach { msg ->
                    msgArr.put(
                        JSONObject().apply {
                            put("is_user", msg.isUser)
                            put("user_text", msg.userText)
                            put("reply_json", msg.replyJson ?: JSONObject.NULL)
                            put("timestamp", msg.timestamp)
                        }
                    )
                }
                sessionsArr.put(
                    JSONObject().apply {
                        put("title", session.title)
                        put("target_language", session.targetLanguage)
                        put("preview", session.preview)
                        put("updated_at", session.updatedAt)
                        put("messages", msgArr)
                    }
                )
            }
            put("sessions", sessionsArr)

            val wordsArr = JSONArray()
            payload.savedWords.forEach { w ->
                wordsArr.put(
                    JSONObject().apply {
                        put("target_language", w.targetLanguage)
                        put("word", w.word)
                        put("reading", w.reading)
                        put("romanized", w.romanized)
                        put("meaning", w.meaning)
                        put("pos", w.pos)
                        put("usage_note", w.usageNote)
                        put("saved_at", w.savedAt)
                    }
                )
            }
            put("saved_words", wordsArr)

            val tipsArr = JSONArray()
            payload.savedTips.forEach { t ->
                tipsArr.put(
                    JSONObject().apply {
                        put("target_language", t.targetLanguage)
                        put("category", t.category)
                        put("title", t.title)
                        put("content", t.content)
                        put("example_sentence", t.exampleSentence)
                        put("saved_at", t.savedAt)
                    }
                )
            }
            put("saved_tips", tipsArr)
        }
        return root.toString(2)
    }

    fun decode(rawJson: String): Result<BackupPayload> = runCatching {
        val root = try {
            JSONObject(rawJson.trim())
        } catch (e: Exception) {
            throw IllegalArgumentException("Invalid backup JSON syntax: ${e.message}")
        }

        if (!root.has("preferences") && !root.has("sessions") && !root.has("saved_words")) {
            throw IllegalArgumentException(
                "This file does not look like a Lisa Tutor backup."
            )
        }

        val prefsObj = root.optJSONObject("preferences")
        val prefs = TutorPreferences(
            targetLanguage = prefsObj?.optString("target_language", "Japanese")?.ifBlank { "Japanese" }
                ?: "Japanese",
            proficiencyLevel = ProficiencyLevel.entries.firstOrNull {
                it.name == prefsObj?.optString("proficiency_level")
            } ?: ProficiencyLevel.BEGINNER,
            explanationLanguage = ExplanationLanguage.entries.firstOrNull {
                it.name == prefsObj?.optString("explanation_language")
            } ?: ExplanationLanguage.AUTO,
            showReading = prefsObj?.optBoolean("show_reading", true) ?: true,
            showRomanized = prefsObj?.optBoolean("show_romanized", true) ?: true,
            expandBreakdownByDefault = prefsObj?.optBoolean("expand_breakdown", true) ?: true,
            playbackSpeed = prefsObj?.optDouble("playback_speed", 1.0)?.toFloat()
                ?.takeIf { it in 0.5f..1.5f } ?: 1.0f
        )

        val sprintObj = root.optJSONObject("sprint_progress")
        val sprint = SprintProgress(
            currentDay = (sprintObj?.optInt("current_day", 1) ?: 1).coerceIn(1, 40),
            streak = (sprintObj?.optInt("streak", 1) ?: 1).coerceAtLeast(1),
            wordsInspectedToday = (sprintObj?.optInt("words_inspected_today", 0) ?: 0).coerceAtLeast(0),
            turnsLoggedToday = (sprintObj?.optInt("turns_logged_today", 0) ?: 0).coerceAtLeast(0),
            lastActiveDate = sprintObj?.optString("last_active_date", "") ?: ""
        )

        val srsMap = mutableMapOf<String, SrsCardState>()
        val srsObj = root.optJSONObject("srs_map")
        if (srsObj != null) {
            val keys = srsObj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val obj = srsObj.optJSONObject(key) ?: continue
                srsMap[key] = SrsCardState(
                    bucket = obj.optInt("bucket", 0).coerceIn(0, 2),
                    nextReviewAt = obj.optLong("next_review_at", System.currentTimeMillis())
                )
            }
        }

        val inspectedArr = root.optJSONArray("inspected_history") ?: JSONArray()
        val inspectedList = (0 until inspectedArr.length()).mapNotNull { i ->
            val obj = inspectedArr.optJSONObject(i) ?: return@mapNotNull null
            InspectedWordLog(
                targetLanguage = obj.optString("target_language"),
                word = obj.optString("word"),
                reading = obj.optString("reading"),
                romanized = obj.optString("romanized"),
                meaning = obj.optString("meaning"),
                pos = obj.optString("pos", "word"),
                timestamp = obj.optLong("timestamp", System.currentTimeMillis())
            )
        }

        val sessionsArr = root.optJSONArray("sessions") ?: JSONArray()
        val sessions = mutableListOf<ChatSessionEntity>()
        val messagesBySession = mutableListOf<List<ChatMessageEntity>>()
        for (i in 0 until sessionsArr.length()) {
            val sObj = sessionsArr.optJSONObject(i) ?: continue
            sessions.add(
                ChatSessionEntity(
                    title = sObj.optString("title", "Practice"),
                    targetLanguage = sObj.optString("target_language", "Japanese"),
                    preview = sObj.optString("preview", ""),
                    updatedAt = sObj.optLong("updated_at", System.currentTimeMillis())
                )
            )
            val mArr = sObj.optJSONArray("messages") ?: JSONArray()
            val mList = (0 until mArr.length()).mapNotNull { j ->
                val mObj = mArr.optJSONObject(j) ?: return@mapNotNull null
                val rawReply = if (mObj.isNull("reply_json")) null else mObj.optString("reply_json")
                ChatMessageEntity(
                    sessionId = 0L,
                    isUser = mObj.optBoolean("is_user", false),
                    userText = mObj.optString("user_text", ""),
                    replyJson = rawReply,
                    timestamp = mObj.optLong("timestamp", System.currentTimeMillis())
                )
            }
            messagesBySession.add(mList)
        }

        val wordsArr = root.optJSONArray("saved_words") ?: JSONArray()
        val savedWords = (0 until wordsArr.length()).mapNotNull { i ->
            val w = wordsArr.optJSONObject(i) ?: return@mapNotNull null
            SavedWordEntity(
                targetLanguage = w.optString("target_language"),
                word = w.optString("word"),
                reading = w.optString("reading"),
                romanized = w.optString("romanized"),
                meaning = w.optString("meaning"),
                pos = w.optString("pos", "word"),
                usageNote = w.optString("usage_note", ""),
                savedAt = w.optLong("saved_at", System.currentTimeMillis())
            )
        }

        val tipsArr = root.optJSONArray("saved_tips") ?: JSONArray()
        val savedTips = (0 until tipsArr.length()).mapNotNull { i ->
            val t = tipsArr.optJSONObject(i) ?: return@mapNotNull null
            SavedTipEntity(
                targetLanguage = t.optString("target_language"),
                category = t.optString("category", "Daily Tip"),
                title = t.optString("title"),
                content = t.optString("content"),
                exampleSentence = t.optString("example_sentence", ""),
                savedAt = t.optLong("saved_at", System.currentTimeMillis())
            )
        }

        BackupPayload(
            preferences = prefs,
            sprintProgress = sprint,
            srsMap = srsMap,
            inspectedHistory = inspectedList,
            sessions = sessions,
            messagesBySessionIndex = messagesBySession,
            savedWords = savedWords,
            savedTips = savedTips
        )
    }
}
