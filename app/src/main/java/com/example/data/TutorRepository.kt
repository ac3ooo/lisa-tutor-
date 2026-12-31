package com.example.data

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.example.data.ai.TutorAiRepository
import com.example.data.ai.TutorJsonCodec
import com.example.data.local.ChatMessageEntity
import com.example.data.local.ChatSessionEntity
import com.example.data.local.SavedTipEntity
import com.example.data.local.SavedWordEntity
import com.example.data.local.TutorDao
import com.example.data.model.ChatMessage
import com.example.data.model.ChatSessionSummary
import com.example.data.model.DemoTurn
import com.example.data.model.ExplanationLanguage
import com.example.data.model.FeedbackEntry
import com.example.data.model.FeedbackEntryType
import com.example.data.model.FeedbackJsonCodec
import com.example.data.model.FeedbackStatus
import com.example.data.model.InspectedWordLog
import com.example.data.model.OfflinePack
import com.example.data.model.ProficiencyLevel
import com.example.data.model.SavedTip
import com.example.data.model.SavedWord
import com.example.data.model.SprintProgress
import com.example.data.model.SrsCardState
import com.example.data.model.SrsGrade
import com.example.data.model.TutorPreferences
import com.example.data.model.TutorReply
import com.example.data.model.WordToken
import com.example.ui.theme.ThemeCatalog
import com.example.ui.theme.ThemeTokenCodec
import com.example.ui.theme.TutorThemeTokens
import com.google.firebase.ai.type.content
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val TAG = "TutorRepository"
private const val PREFS_NAME = "bhasha_tutor_prefs"
private const val KEY_TARGET_LANG = "target_language"
private const val KEY_LEVEL = "proficiency_level"
private const val KEY_EXPLAIN_LANG = "explanation_language"
private const val KEY_SHOW_READING = "show_reading"
private const val KEY_SHOW_ROMANIZED = "show_romanized"
private const val KEY_EXPAND_BREAKDOWN = "expand_breakdown"
private const val KEY_PLAYBACK_SPEED = "playback_speed"
private const val KEY_ACTIVE_SESSION_ID = "active_session_id"
private const val KEY_INSPECTED_WORDS_LOG = "inspected_words_log"
private const val KEY_SRS_MAP = "srs_map_json"
private const val KEY_SPRINT_PROGRESS = "sprint_progress_json"
private const val KEY_ACTIVE_THEME_JSON = "active_theme_tokens_json"
private const val KEY_FEEDBACK_LOG_JSON = "feedback_log_json"
private const val KEY_PENDING_QUEUE_JSON = "pending_tutor_queue_json"
private const val MAX_INSPECTED_LOG_ITEMS = 100
private const val TWO_DAYS_MS = 2L * 24L * 60L * 60L * 1000L
private const val SEVEN_DAYS_MS = 7L * 24L * 60L * 60L * 1000L

data class PendingTutorRequest(
    val id: String,
    val text: String,
    val sessionId: Long,
    val reason: String,
    val createdAt: Long = System.currentTimeMillis()
)

class TutorRepository(
    context: Context,
    private val dao: TutorDao,
    private val aiRepository: TutorAiRepository = TutorAiRepository()
) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _preferences = MutableStateFlow(loadPreferences())
    val preferences: StateFlow<TutorPreferences> = _preferences.asStateFlow()

    private val _inspectedHistory = MutableStateFlow(loadInspectedHistory())
    val inspectedHistory: StateFlow<List<InspectedWordLog>> = _inspectedHistory.asStateFlow()

    private val _srsMap = MutableStateFlow(loadSrsMap())
    val srsMap: StateFlow<Map<String, SrsCardState>> = _srsMap.asStateFlow()

    private val _sprintProgress = MutableStateFlow(rolloverSprintIfNeeded(loadSprintProgress()))
    val sprintProgress: StateFlow<SprintProgress> = _sprintProgress.asStateFlow()

    private val _activeTheme = MutableStateFlow(loadActiveTheme())
    val activeTheme: StateFlow<TutorThemeTokens> = _activeTheme.asStateFlow()

    private val _feedbackEntries = MutableStateFlow(loadFeedbackEntries())
    val feedbackEntries: StateFlow<List<FeedbackEntry>> = _feedbackEntries.asStateFlow()

    private val _pendingQueue = MutableStateFlow(loadPendingQueue())
    val pendingQueue: StateFlow<List<PendingTutorRequest>> = _pendingQueue.asStateFlow()

    val sessions: Flow<List<ChatSessionSummary>> = dao.observeSessions().map { list ->
        list.map {
            ChatSessionSummary(
                id = it.id,
                title = it.title,
                targetLanguage = it.targetLanguage,
                updatedAt = it.updatedAt,
                preview = it.preview
            )
        }
    }

    val savedWords: Flow<List<SavedWord>> = dao.observeSavedWords().map { list ->
        list.map {
            SavedWord(
                id = it.id,
                targetLanguage = it.targetLanguage,
                word = it.word,
                reading = it.reading,
                romanized = it.romanized,
                meaning = it.meaning,
                pos = it.pos,
                usageNote = it.usageNote,
                savedAt = it.savedAt
            )
        }
    }

    val savedTips: Flow<List<SavedTip>> = dao.observeSavedTips().map { list ->
        list.map {
            SavedTip(
                id = it.id,
                targetLanguage = it.targetLanguage,
                category = it.category,
                title = it.title,
                content = it.content,
                exampleSentence = it.exampleSentence,
                savedAt = it.savedAt
            )
        }
    }

    fun observeMessages(sessionId: Long): Flow<List<ChatMessage>> {
        return dao.observeMessages(sessionId).map { entities ->
            entities.map { entity ->
                val reply = entity.replyJson?.let { raw ->
                    runCatching { TutorJsonCodec.parseTutorReply(raw) }
                        .onFailure { Log.e(TAG, "Failed to parse stored reply JSON", it) }
                        .getOrNull()
                }
                ChatMessage(
                    id = entity.id,
                    sessionId = entity.sessionId,
                    isUser = entity.isUser,
                    userText = entity.userText,
                    tutorReply = reply,
                    timestamp = entity.timestamp
                )
            }
        }
    }

    fun getLastActiveSessionId(): Long = prefs.getLong(KEY_ACTIVE_SESSION_ID, -1L)

    fun setActiveSessionId(sessionId: Long) {
        prefs.edit().putLong(KEY_ACTIVE_SESSION_ID, sessionId).apply()
    }

    suspend fun createSession(targetLanguage: String, initialTitle: String = "New practice"): Long {
        val id = dao.insertSession(
            ChatSessionEntity(
                title = initialTitle,
                targetLanguage = targetLanguage,
                preview = "Start speaking in $targetLanguage",
                updatedAt = System.currentTimeMillis()
            )
        )
        setActiveSessionId(id)
        return id
    }

    suspend fun deleteSession(sessionId: Long) {
        dao.deleteSession(sessionId)
        if (getLastActiveSessionId() == sessionId) {
            setActiveSessionId(-1L)
        }
    }

    suspend fun sendMessageAndSave(
        sessionId: Long,
        userMessage: String
    ): TutorReply {
        val currentPrefs = _preferences.value
        val existingMessages = dao.getMessagesOnce(sessionId)

        val history = existingMessages.takeLast(12).mapNotNull { entity ->
            if (entity.isUser) {
                content("user") { text(entity.userText) }
            } else {
                entity.replyJson?.let { raw -> content("model") { text(raw) } }
            }
        }

        dao.insertMessage(
            ChatMessageEntity(
                sessionId = sessionId,
                isUser = true,
                userText = userMessage,
                timestamp = System.currentTimeMillis()
            )
        )

        val isFirstTurn = existingMessages.isEmpty()
        val sessionTitle = if (isFirstTurn) {
            userMessage.take(36).trim().ifEmpty { "${currentPrefs.targetLanguage} practice" }
        } else {
            existingMessages.firstOrNull { it.isUser }?.userText?.take(36)?.trim()
                ?: "${currentPrefs.targetLanguage} practice"
        }

        val (reply, canonicalJson) = aiRepository.sendTurn(
            history = history,
            userMessage = userMessage,
            targetLanguage = currentPrefs.targetLanguage,
            proficiencyLevel = currentPrefs.proficiencyLevel,
            explanationLanguage = currentPrefs.explanationLanguage
        )

        dao.insertMessage(
            ChatMessageEntity(
                sessionId = sessionId,
                isUser = false,
                replyJson = canonicalJson,
                timestamp = System.currentTimeMillis()
            )
        )

        dao.updateSessionMeta(
            sessionId = sessionId,
            title = sessionTitle,
            targetLanguage = reply.targetLanguage.ifBlank { currentPrefs.targetLanguage },
            preview = reply.replyOriginal.take(80),
            updatedAt = System.currentTimeMillis()
        )
        incrementSprintTurns()

        return reply
    }

    suspend fun retryFromStoredUserMessage(sessionId: Long, userMessage: String): TutorReply {
        val currentPrefs = _preferences.value
        val existingMessages = dao.getMessagesOnce(sessionId)

        val historySource = if (existingMessages.lastOrNull()?.let { it.isUser && it.userText == userMessage } == true) {
            existingMessages.dropLast(1)
        } else {
            existingMessages
        }

        val history = historySource.takeLast(12).mapNotNull { entity ->
            if (entity.isUser) {
                content("user") { text(entity.userText) }
            } else {
                entity.replyJson?.let { raw -> content("model") { text(raw) } }
            }
        }

        val (reply, canonicalJson) = aiRepository.sendTurn(
            history = history,
            userMessage = userMessage,
            targetLanguage = currentPrefs.targetLanguage,
            proficiencyLevel = currentPrefs.proficiencyLevel,
            explanationLanguage = currentPrefs.explanationLanguage
        )

        dao.insertMessage(
            ChatMessageEntity(
                sessionId = sessionId,
                isUser = false,
                replyJson = canonicalJson,
                timestamp = System.currentTimeMillis()
            )
        )

        val sessionTitle = historySource.firstOrNull { it.isUser }?.userText?.take(36)?.trim()
            ?: userMessage.take(36).trim().ifEmpty { "${currentPrefs.targetLanguage} practice" }

        dao.updateSessionMeta(
            sessionId = sessionId,
            title = sessionTitle,
            targetLanguage = reply.targetLanguage.ifBlank { currentPrefs.targetLanguage },
            preview = reply.replyOriginal.take(80),
            updatedAt = System.currentTimeMillis()
        )
        incrementSprintTurns()

        return reply
    }

    suspend fun saveWordToSrs(targetLanguage: String, token: WordToken) {
        dao.insertSavedWord(
            SavedWordEntity(
                targetLanguage = targetLanguage,
                word = token.word,
                reading = token.reading,
                romanized = token.romanized,
                meaning = token.meaning,
                pos = token.pos,
                usageNote = token.usageNote,
                savedAt = System.currentTimeMillis()
            )
        )
        val key = srsKey(targetLanguage, token.word)
        if (key !in _srsMap.value) {
            updateSrsMap(_srsMap.value + (key to SrsCardState(bucket = 0, nextReviewAt = System.currentTimeMillis())))
        }
    }

    suspend fun toggleSaveWord(targetLanguage: String, token: WordToken, isCurrentlySaved: Boolean) {
        if (isCurrentlySaved) {
            dao.deleteSavedWord(targetLanguage, token.word)
            val key = srsKey(targetLanguage, token.word)
            updateSrsMap(_srsMap.value - key)
        } else {
            saveWordToSrs(targetLanguage, token)
        }
    }

    fun gradeSrsWord(targetLanguage: String, word: String, grade: SrsGrade) {
        val key = srsKey(targetLanguage, word)
        val current = _srsMap.value[key] ?: SrsCardState()
        val now = System.currentTimeMillis()
        val next = when (grade) {
            SrsGrade.AGAIN -> SrsCardState(bucket = 0, nextReviewAt = now)
            SrsGrade.GOOD -> {
                val nextBucket = (current.bucket + 1).coerceAtMost(2)
                val interval = if (nextBucket == 1) TWO_DAYS_MS else SEVEN_DAYS_MS
                SrsCardState(bucket = nextBucket, nextReviewAt = now + interval)
            }
            SrsGrade.EASY -> SrsCardState(bucket = 2, nextReviewAt = now + SEVEN_DAYS_MS)
        }
        updateSrsMap(_srsMap.value + (key to next))
    }

    suspend fun deleteSavedWordById(id: Long, targetLanguage: String = "", word: String = "") {
        dao.deleteSavedWordById(id)
        if (targetLanguage.isNotBlank() && word.isNotBlank()) {
            updateSrsMap(_srsMap.value - srsKey(targetLanguage, word))
        }
    }

    suspend fun toggleSaveTip(
        targetLanguage: String,
        tipText: String,
        exampleSentence: String,
        isCurrentlySaved: Boolean
    ) {
        val tipKey = tipText.take(64)
        if (isCurrentlySaved) {
            dao.deleteSavedTip(targetLanguage, tipKey)
        } else {
            dao.insertSavedTip(
                SavedTipEntity(
                    targetLanguage = targetLanguage,
                    category = "Daily Tip",
                    title = tipKey,
                    content = tipText,
                    exampleSentence = exampleSentence,
                    savedAt = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun deleteSavedTipById(id: Long) {
        dao.deleteSavedTipById(id)
    }

    fun updatePreferences(transform: (TutorPreferences) -> TutorPreferences) {
        val updated = transform(_preferences.value)
        _preferences.value = updated
        prefs.edit()
            .putString(KEY_TARGET_LANG, updated.targetLanguage)
            .putString(KEY_LEVEL, updated.proficiencyLevel.name)
            .putString(KEY_EXPLAIN_LANG, updated.explanationLanguage.name)
            .putBoolean(KEY_SHOW_READING, updated.showReading)
            .putBoolean(KEY_SHOW_ROMANIZED, updated.showRomanized)
            .putBoolean(KEY_EXPAND_BREAKDOWN, updated.expandBreakdownByDefault)
            .putFloat(KEY_PLAYBACK_SPEED, updated.playbackSpeed)
            .apply()
    }

    fun setActiveTheme(tokens: TutorThemeTokens) {
        _activeTheme.value = tokens
        prefs.edit().putString(KEY_ACTIVE_THEME_JSON, ThemeTokenCodec.encode(tokens)).apply()
    }

    private fun loadActiveTheme(): TutorThemeTokens {
        val raw = prefs.getString(KEY_ACTIVE_THEME_JSON, null) ?: return ThemeCatalog.defaultTheme
        return ThemeTokenCodec.decode(raw).getOrElse { ThemeCatalog.defaultTheme }
    }

    fun addFeedbackEntry(entry: FeedbackEntry) {
        val updated = listOf(entry) + _feedbackEntries.value.filterNot { it.id == entry.id }
        _feedbackEntries.value = updated
        persistFeedbackEntries(updated)
    }

    fun setFeedbackStatus(id: String, status: FeedbackStatus) {
        val updated = _feedbackEntries.value.map { item ->
            if (item.id == id) item.copy(status = status) else item
        }
        _feedbackEntries.value = updated
        persistFeedbackEntries(updated)
    }

    fun deleteFeedbackEntry(id: String) {
        val updated = _feedbackEntries.value.filterNot { it.id == id }
        _feedbackEntries.value = updated
        persistFeedbackEntries(updated)
    }

    private fun persistFeedbackEntries(items: List<FeedbackEntry>) {
        val arr = JSONArray()
        items.forEach { item -> arr.put(FeedbackJsonCodec.encodeEntry(item)) }
        prefs.edit().putString(KEY_FEEDBACK_LOG_JSON, arr.toString()).apply()
    }

    private fun loadFeedbackEntries(): List<FeedbackEntry> {
        if (!prefs.contains(KEY_FEEDBACK_LOG_JSON)) {
            val seeded = listOf(FeedbackJsonCodec.defaultSeedEntry)
            persistFeedbackEntries(seeded)
            return seeded
        }
        val raw = prefs.getString(KEY_FEEDBACK_LOG_JSON, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { idx ->
                val obj = arr.optJSONObject(idx) ?: return@mapNotNull null
                val typeName = obj.optString("type", FeedbackEntryType.SUGGESTION.name)
                    .lowercase(Locale.ROOT)
                val statusName = obj.optString("status", FeedbackStatus.PENDING.name)
                    .lowercase(Locale.ROOT)
                val yearValue = if (obj.has("year") && !obj.isNull("year")) {
                    obj.opt("year")?.toString().orEmpty()
                } else {
                    obj.optString("year_text")
                }
                FeedbackEntry(
                    id = obj.optString("id").ifBlank { "fb_$idx" },
                    firstName = obj.optString("first_name"),
                    lastName = obj.optString("surname").ifBlank { obj.optString("last_name") },
                    city = obj.optString("city"),
                    contactDetail = obj.optString("contact_optional").ifBlank {
                        obj.optString("contact_detail")
                    },
                    targetLanguage = obj.optString("language").ifBlank {
                        obj.optString("target_language")
                    },
                    type = if (typeName == "complaint") FeedbackEntryType.COMPLAINT else FeedbackEntryType.SUGGESTION,
                    message = obj.optString("message"),
                    dateText = obj.optString("date").ifBlank { obj.optString("date_text") },
                    yearText = yearValue,
                    status = if (statusName == "resolved") FeedbackStatus.RESOLVED else FeedbackStatus.PENDING,
                    createdAt = obj.optLong("created_at", System.currentTimeMillis())
                )
            }
        }.getOrElse { emptyList() }
    }

    fun enqueuePendingRequest(req: PendingTutorRequest) {
        val updated = _pendingQueue.value.filterNot { it.id == req.id } + req
        _pendingQueue.value = updated
        persistPendingQueue(updated)
    }

    fun removePendingRequest(id: String) {
        val updated = _pendingQueue.value.filterNot { it.id == id }
        _pendingQueue.value = updated
        persistPendingQueue(updated)
    }

    fun clearPendingQueue() {
        _pendingQueue.value = emptyList()
        prefs.edit().remove(KEY_PENDING_QUEUE_JSON).apply()
    }

    private fun persistPendingQueue(items: List<PendingTutorRequest>) {
        val arr = JSONArray()
        items.forEach { req ->
            arr.put(
                JSONObject().apply {
                    put("id", req.id)
                    put("text", req.text)
                    put("session_id", req.sessionId)
                    put("reason", req.reason)
                    put("created_at", req.createdAt)
                }
            )
        }
        prefs.edit().putString(KEY_PENDING_QUEUE_JSON, arr.toString()).apply()
    }

    private fun loadPendingQueue(): List<PendingTutorRequest> {
        val raw = prefs.getString(KEY_PENDING_QUEUE_JSON, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { idx ->
                val obj = arr.optJSONObject(idx) ?: return@mapNotNull null
                val text = obj.optString("text").trim()
                if (text.isEmpty()) return@mapNotNull null
                PendingTutorRequest(
                    id = obj.optString("id").ifBlank { "pq_$idx" },
                    text = text,
                    sessionId = obj.optLong("session_id", -1L),
                    reason = obj.optString("reason", "Queued offline"),
                    createdAt = obj.optLong("created_at", System.currentTimeMillis())
                )
            }
        }.getOrElse { emptyList() }
    }

    suspend fun saveImportedReply(
        sessionId: Long,
        reply: TutorReply,
        optionalUserPrompt: String? = null
    ) {
        val now = System.currentTimeMillis()
        if (!optionalUserPrompt.isNullOrBlank()) {
            dao.insertMessage(
                ChatMessageEntity(
                    sessionId = sessionId,
                    isUser = true,
                    userText = optionalUserPrompt,
                    timestamp = now
                )
            )
        }
        val canonicalJson = TutorJsonCodec.toJson(reply)
        dao.insertMessage(
            ChatMessageEntity(
                sessionId = sessionId,
                isUser = false,
                replyJson = canonicalJson,
                timestamp = now + 1
            )
        )
        val title = optionalUserPrompt?.take(36)?.trim()?.ifEmpty { null }
            ?: "${reply.targetLanguage} (${reply.explanationLanguage})"
        dao.updateSessionMeta(
            sessionId = sessionId,
            title = title,
            targetLanguage = reply.targetLanguage.ifBlank { _preferences.value.targetLanguage },
            preview = reply.replyOriginal.take(80),
            updatedAt = now + 1
        )
        updatePreferences { it.copy(targetLanguage = reply.targetLanguage.ifBlank { it.targetLanguage }) }
        incrementSprintTurns()
    }

    suspend fun saveDemoTurn(demo: DemoTurn): Long {
        val parsed = TutorJsonCodec.parseTutorReply(demo.json)
        val sessionId = createSession(
            targetLanguage = demo.targetLanguage,
            initialTitle = "${demo.label} · ${demo.subtitle}"
        )
        saveImportedReply(
            sessionId = sessionId,
            reply = parsed,
            optionalUserPrompt = demo.userPrompt
        )
        return sessionId
    }

    suspend fun loadOfflinePack(pack: OfflinePack): Long {
        val parsed = TutorJsonCodec.parseTutorReply(pack.json)
        val sessionId = createSession(
            targetLanguage = pack.targetLanguage,
            initialTitle = "${pack.title} · ${pack.targetLanguage}"
        )
        saveImportedReply(
            sessionId = sessionId,
            reply = parsed,
            optionalUserPrompt = pack.userPrompt
        )
        return sessionId
    }

    fun recordInspectedWord(targetLanguage: String, token: WordToken) {
        val entry = InspectedWordLog(
            targetLanguage = targetLanguage,
            word = token.word,
            reading = token.reading,
            romanized = token.romanized,
            meaning = token.meaning,
            pos = token.pos,
            timestamp = System.currentTimeMillis()
        )
        val updated = (listOf(entry) + _inspectedHistory.value.filterNot {
            it.targetLanguage.equals(targetLanguage, ignoreCase = true) && it.word == token.word
        }).take(MAX_INSPECTED_LOG_ITEMS)
        _inspectedHistory.value = updated
        persistInspectedHistory(updated)
        incrementSprintWords()
    }

    fun clearInspectedHistory() {
        _inspectedHistory.value = emptyList()
        prefs.edit().remove(KEY_INSPECTED_WORDS_LOG).apply()
    }

    fun advanceSprintDay() {
        val current = rolloverSprintIfNeeded(_sprintProgress.value)
        val nextDay = if (current.currentDay < 40) current.currentDay + 1 else 40
        val updated = current.copy(
            currentDay = nextDay,
            streak = current.streak + 1,
            lastActiveDate = todayKey()
        )
        persistSprint(updated)
    }

    fun resetSprint() {
        val updated = SprintProgress(
            currentDay = 1,
            streak = 1,
            wordsInspectedToday = 0,
            turnsLoggedToday = 0,
            lastActiveDate = todayKey()
        )
        persistSprint(updated)
    }

    suspend fun exportBackupJson(): String {
        val sessions = dao.getAllSessionsOnce()
        val messagesBySession = sessions.map { dao.getMessagesOnce(it.id) }
        val payload = BackupPayload(
            preferences = _preferences.value,
            sprintProgress = _sprintProgress.value,
            srsMap = _srsMap.value,
            inspectedHistory = _inspectedHistory.value,
            sessions = sessions,
            messagesBySessionIndex = messagesBySession,
            savedWords = dao.getAllSavedWordsOnce(),
            savedTips = dao.getAllSavedTipsOnce()
        )
        return BackupCodec.encode(payload)
    }

    suspend fun importBackupJson(rawJson: String): Result<Long> = runCatching {
        val payload = BackupCodec.decode(rawJson).getOrThrow()

        dao.clearSessions()
        dao.clearSavedWords()
        dao.clearSavedTips()

        var newestSessionId = -1L
        payload.sessions.forEachIndexed { idx, session ->
            val insertedId = dao.insertSession(session.copy(id = 0L))
            if (newestSessionId == -1L) newestSessionId = insertedId
            payload.messagesBySessionIndex.getOrNull(idx).orEmpty().forEach { msg ->
                dao.insertMessage(msg.copy(id = 0L, sessionId = insertedId))
            }
        }
        payload.savedWords.forEach { w -> dao.insertSavedWord(w.copy(id = 0L)) }
        payload.savedTips.forEach { t -> dao.insertSavedTip(t.copy(id = 0L)) }

        updatePreferences { payload.preferences }
        persistSprint(rolloverSprintIfNeeded(payload.sprintProgress))
        updateSrsMap(payload.srsMap)
        _inspectedHistory.value = payload.inspectedHistory.take(MAX_INSPECTED_LOG_ITEMS)
        persistInspectedHistory(_inspectedHistory.value)
        setActiveSessionId(newestSessionId)
        newestSessionId
    }

    private fun incrementSprintWords() {
        val current = rolloverSprintIfNeeded(_sprintProgress.value)
        persistSprint(
            current.copy(
                wordsInspectedToday = current.wordsInspectedToday + 1,
                lastActiveDate = todayKey()
            )
        )
    }

    private fun incrementSprintTurns() {
        val current = rolloverSprintIfNeeded(_sprintProgress.value)
        persistSprint(
            current.copy(
                turnsLoggedToday = current.turnsLoggedToday + 1,
                lastActiveDate = todayKey()
            )
        )
    }

    private fun rolloverSprintIfNeeded(progress: SprintProgress): SprintProgress {
        val today = todayKey()
        if (progress.lastActiveDate.isEmpty()) {
            return progress.copy(lastActiveDate = today)
        }
        return if (progress.lastActiveDate == today) {
            progress
        } else {
            progress.copy(
                wordsInspectedToday = 0,
                turnsLoggedToday = 0,
                lastActiveDate = today
            )
        }
    }

    private fun todayKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun srsKey(language: String, word: String): String =
        "${language.lowercase(Locale.ROOT)}::$word"

    private fun updateSrsMap(updated: Map<String, SrsCardState>) {
        _srsMap.value = updated
        val root = JSONObject()
        updated.forEach { (k, v) ->
            root.put(
                k,
                JSONObject().apply {
                    put("bucket", v.bucket)
                    put("next_review_at", v.nextReviewAt)
                }
            )
        }
        prefs.edit().putString(KEY_SRS_MAP, root.toString()).apply()
    }

    private fun loadSrsMap(): Map<String, SrsCardState> {
        val raw = prefs.getString(KEY_SRS_MAP, null) ?: return emptyMap()
        return runCatching {
            val root = JSONObject(raw)
            val result = mutableMapOf<String, SrsCardState>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val obj = root.optJSONObject(key) ?: continue
                result[key] = SrsCardState(
                    bucket = obj.optInt("bucket", 0).coerceIn(0, 2),
                    nextReviewAt = obj.optLong("next_review_at", System.currentTimeMillis())
                )
            }
            result
        }.getOrElse { emptyMap() }
    }

    private fun persistSprint(progress: SprintProgress) {
        _sprintProgress.value = progress
        val json = JSONObject().apply {
            put("current_day", progress.currentDay)
            put("streak", progress.streak)
            put("words_inspected_today", progress.wordsInspectedToday)
            put("turns_logged_today", progress.turnsLoggedToday)
            put("last_active_date", progress.lastActiveDate)
        }
        prefs.edit().putString(KEY_SPRINT_PROGRESS, json.toString()).apply()
    }

    private fun loadSprintProgress(): SprintProgress {
        val raw = prefs.getString(KEY_SPRINT_PROGRESS, null) ?: return SprintProgress(lastActiveDate = todayKey())
        return runCatching {
            val obj = JSONObject(raw)
            SprintProgress(
                currentDay = obj.optInt("current_day", 1).coerceIn(1, 40),
                streak = obj.optInt("streak", 1).coerceAtLeast(1),
                wordsInspectedToday = obj.optInt("words_inspected_today", 0).coerceAtLeast(0),
                turnsLoggedToday = obj.optInt("turns_logged_today", 0).coerceAtLeast(0),
                lastActiveDate = obj.optString("last_active_date", todayKey())
            )
        }.getOrElse { SprintProgress(lastActiveDate = todayKey()) }
    }

    private fun persistInspectedHistory(items: List<InspectedWordLog>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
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
        prefs.edit().putString(KEY_INSPECTED_WORDS_LOG, arr.toString()).apply()
    }

    private fun loadInspectedHistory(): List<InspectedWordLog> {
        val raw = prefs.getString(KEY_INSPECTED_WORDS_LOG, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { idx ->
                val obj = arr.getJSONObject(idx)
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
        }.getOrElse { emptyList() }
    }

    private fun loadPreferences(): TutorPreferences {
        val lang = prefs.getString(KEY_TARGET_LANG, "Japanese") ?: "Japanese"
        val levelName = prefs.getString(KEY_LEVEL, ProficiencyLevel.BEGINNER.name)
        val explainName = prefs.getString(KEY_EXPLAIN_LANG, ExplanationLanguage.AUTO.name)
        val savedSpeed = prefs.getFloat(KEY_PLAYBACK_SPEED, 1.0f)
        return TutorPreferences(
            targetLanguage = lang,
            proficiencyLevel = ProficiencyLevel.entries.firstOrNull { it.name == levelName }
                ?: ProficiencyLevel.BEGINNER,
            explanationLanguage = ExplanationLanguage.entries.firstOrNull { it.name == explainName }
                ?: ExplanationLanguage.AUTO,
            showReading = prefs.getBoolean(KEY_SHOW_READING, true),
            showRomanized = prefs.getBoolean(KEY_SHOW_ROMANIZED, true),
            expandBreakdownByDefault = prefs.getBoolean(KEY_EXPAND_BREAKDOWN, true),
            playbackSpeed = if (savedSpeed < 0.9f) 0.75f else 1.0f
        )
    }
}
