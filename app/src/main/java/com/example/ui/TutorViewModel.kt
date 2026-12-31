package com.example.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.NetworkMonitor
import com.example.core.ShadowRecordingState
import com.example.core.TtsManager
import com.example.core.VoiceShadowManager
import com.example.data.PendingTutorRequest
import com.example.data.TutorRepository
import com.example.data.ai.TutorJsonCodec
import com.example.data.local.TutorDatabase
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
import com.example.data.model.WordToken
import com.example.ui.theme.ThemeCatalog
import com.example.ui.theme.ThemePromptGenerator
import com.example.ui.theme.ThemeTokenCodec
import com.example.ui.theme.ThemeUrlFetcher
import com.example.ui.theme.TutorThemeTokens
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "TutorViewModel"

sealed interface SendUiState {
    data object Idle : SendUiState
    data object Loading : SendUiState
    data class Error(val message: String, val retryText: String?) : SendUiState
}

data class SelectedWordDetail(
    val targetLanguage: String,
    val token: WordToken
)

@OptIn(ExperimentalCoroutinesApi::class)
class TutorViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = TutorDatabase.getInstance(application).tutorDao()
    private val repository = TutorRepository(application, dao)
    private val ttsManager = TtsManager(application)
    private val shadowManager = VoiceShadowManager(application)
    private val networkMonitor = NetworkMonitor(application)

    private val _activeSessionId = MutableStateFlow(repository.getLastActiveSessionId())
    val activeSessionId: StateFlow<Long> = _activeSessionId.asStateFlow()

    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline
    val pendingQueue: StateFlow<List<PendingTutorRequest>> = repository.pendingQueue

    val preferences: StateFlow<TutorPreferences> = repository.preferences
    val srsMap: StateFlow<Map<String, SrsCardState>> = repository.srsMap
    val sprintProgress: StateFlow<SprintProgress> = repository.sprintProgress
    val activeTheme: StateFlow<TutorThemeTokens> = repository.activeTheme
    val feedbackEntries: StateFlow<List<FeedbackEntry>> = repository.feedbackEntries
    val shadowState: StateFlow<ShadowRecordingState> = shadowManager.state

    init {
        viewModelScope.launch {
            var wasOffline = !networkMonitor.isOnline.value
            networkMonitor.isOnline
                .collect { online ->
                    if (online && wasOffline && repository.pendingQueue.value.isNotEmpty()) {
                        _snackbarMessage.value = "Back online — sending queued message(s)…"
                        flushPendingQueue()
                    }
                    wasOffline = !online
                }
        }
    }

    val sessions: StateFlow<List<ChatSessionSummary>> = repository.sessions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val savedWords: StateFlow<List<SavedWord>> = repository.savedWords
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val savedTips: StateFlow<List<SavedTip>> = repository.savedTips
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val inspectedHistory: StateFlow<List<InspectedWordLog>> = repository.inspectedHistory

    val messages: StateFlow<List<ChatMessage>> = _activeSessionId
        .flatMapLatest { id ->
            if (id <= 0L) flowOf(emptyList()) else repository.observeMessages(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _sendState = MutableStateFlow<SendUiState>(SendUiState.Idle)
    val sendState: StateFlow<SendUiState> = _sendState.asStateFlow()

    private val _composerText = MutableStateFlow("")
    val composerText: StateFlow<String> = _composerText.asStateFlow()

    private val _selectedWord = MutableStateFlow<SelectedWordDetail?>(null)
    val selectedWord: StateFlow<SelectedWordDetail?> = _selectedWord.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    fun updateComposerText(text: String) {
        _composerText.value = text
    }

    fun sendMessage(rawText: String? = null) {
        val text = (rawText ?: _composerText.value).trim()
        if (text.isEmpty()) return

        _composerText.value = ""

        if (!networkMonitor.isOnline.value) {
            queueOfflineMessage(text = text, reason = "Saved while offline")
            return
        }

        if (_sendState.value is SendUiState.Loading) {
            queueOfflineMessage(text = text, reason = "Queued behind active reply")
            return
        }

        _sendState.value = SendUiState.Loading

        viewModelScope.launch {
            var sessionId = -1L
            try {
                sessionId = ensureActiveSession()
                repository.sendMessageAndSave(sessionId, text)
                _sendState.value = SendUiState.Idle
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Tutor request timed out", e)
                repository.enqueuePendingRequest(
                    PendingTutorRequest(
                        id = UUID.randomUUID().toString(),
                        text = text,
                        sessionId = sessionId,
                        reason = "Timed out — ready to retry"
                    )
                )
                _sendState.value = SendUiState.Error(
                    message = "Timed out — saved to queue so you can keep typing and retry anytime.",
                    retryText = text
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to generate tutor reply", e)
                val friendly = e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Could not reach live tutor"
                repository.enqueuePendingRequest(
                    PendingTutorRequest(
                        id = UUID.randomUUID().toString(),
                        text = text,
                        sessionId = sessionId,
                        reason = "Failed — saved to queue"
                    )
                )
                _sendState.value = SendUiState.Error(
                    message = "$friendly. Saved to queue — offline phrasebooks, SRS & Paste JSON stay active.",
                    retryText = text
                )
            }
        }
    }

    private fun queueOfflineMessage(text: String, reason: String) {
        repository.enqueuePendingRequest(
            PendingTutorRequest(
                id = UUID.randomUUID().toString(),
                text = text,
                sessionId = _activeSessionId.value,
                reason = reason
            )
        )
        _snackbarMessage.value = "$reason — will send when back online."
    }

    fun dismissSendError() {
        if (_sendState.value is SendUiState.Error) {
            _sendState.value = SendUiState.Idle
        }
    }

    fun flushPendingQueue() {
        if (!networkMonitor.isOnline.value) {
            _snackbarMessage.value = "Still offline — queued messages will send when you reconnect."
            return
        }
        val queued = repository.pendingQueue.value.toList()
        if (queued.isEmpty() || _sendState.value is SendUiState.Loading) return

        val next = queued.first()
        _sendState.value = SendUiState.Loading
        viewModelScope.launch {
            try {
                val targetSessionId = if (next.sessionId > 0L) next.sessionId else ensureActiveSession()
                _activeSessionId.value = targetSessionId
                repository.sendMessageAndSave(targetSessionId, next.text)
                repository.removePendingRequest(next.id)
                _sendState.value = SendUiState.Idle
                if (repository.pendingQueue.value.isNotEmpty()) {
                    flushPendingQueue()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to flush queued request", e)
                _sendState.value = SendUiState.Error(
                    message = "Queued message couldn't be sent yet. Still safely saved.",
                    retryText = next.text
                )
            }
        }
    }

    fun removePendingRequest(id: String) {
        repository.removePendingRequest(id)
    }

    fun clearPendingQueue() {
        repository.clearPendingQueue()
        _snackbarMessage.value = "Cleared queued messages"
    }

    fun retryLastMessage() {
        val errorState = _sendState.value as? SendUiState.Error ?: return
        val retryText = errorState.retryText ?: return
        if (!networkMonitor.isOnline.value) {
            _snackbarMessage.value = "Still offline — message remains queued."
            return
        }
        val sessionId = _activeSessionId.value
        if (sessionId <= 0L) {
            sendMessage(retryText)
            return
        }

        _sendState.value = SendUiState.Loading
        viewModelScope.launch {
            try {
                repository.retryFromStoredUserMessage(sessionId, retryText)
                repository.pendingQueue.value
                    .firstOrNull { it.text == retryText }
                    ?.let { repository.removePendingRequest(it.id) }
                _sendState.value = SendUiState.Idle
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Tutor retry timed out", e)
                _sendState.value = SendUiState.Error(
                    message = "Request timed out again. Message stays safely queued.",
                    retryText = retryText
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Retry failed", e)
                _sendState.value = SendUiState.Error(
                    message = e.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: "Could not reach the tutor. Message stays queued.",
                    retryText = retryText
                )
            }
        }
    }

    fun startNewChat() {
        _sendState.value = SendUiState.Idle
        _composerText.value = ""
        _activeSessionId.value = -1L
        repository.setActiveSessionId(-1L)
    }

    fun openSession(sessionId: Long, targetLanguage: String) {
        _sendState.value = SendUiState.Idle
        _activeSessionId.value = sessionId
        repository.setActiveSessionId(sessionId)
        if (targetLanguage.isNotBlank() &&
            !targetLanguage.equals(preferences.value.targetLanguage, ignoreCase = true)
        ) {
            repository.updatePreferences { it.copy(targetLanguage = targetLanguage) }
        }
    }

    fun deleteSession(sessionId: Long) {
        viewModelScope.launch {
            repository.deleteSession(sessionId)
            if (_activeSessionId.value == sessionId) {
                _activeSessionId.value = -1L
                _sendState.value = SendUiState.Idle
            }
        }
    }

    fun openWordDetail(targetLanguage: String, token: WordToken) {
        repository.recordInspectedWord(targetLanguage, token)
        _selectedWord.value = SelectedWordDetail(targetLanguage = targetLanguage, token = token)
    }

    fun closeWordDetail() {
        _selectedWord.value = null
    }

    fun clearInspectedHistory() {
        repository.clearInspectedHistory()
    }

    fun loadDemoTurn(demo: DemoTurn) {
        viewModelScope.launch {
            _sendState.value = SendUiState.Idle
            val newId = repository.saveDemoTurn(demo)
            _activeSessionId.value = newId
            _snackbarMessage.value = "Loaded ${demo.label} (${demo.subtitle}) sample"
        }
    }

    fun loadOfflinePack(pack: OfflinePack) {
        viewModelScope.launch {
            _sendState.value = SendUiState.Idle
            val newId = repository.loadOfflinePack(pack)
            _activeSessionId.value = newId
            _snackbarMessage.value = "Loaded ${pack.title} offline pack"
        }
    }

    fun importPastedJson(rawJson: String): String? {
        val result = TutorJsonCodec.validateAndParseJson(rawJson)
        val parsed = result.getOrElse { err ->
            return err.message ?: "Invalid JSON format."
        }
        viewModelScope.launch {
            val sessionId = ensureActiveSession()
            repository.saveImportedReply(sessionId = sessionId, reply = parsed)
            _sendState.value = SendUiState.Idle
            _snackbarMessage.value = "JSON turn added to chat"
        }
        return null
    }

    fun saveWordToSrs(targetLanguage: String, token: WordToken) {
        viewModelScope.launch {
            repository.saveWordToSrs(targetLanguage, token)
            _snackbarMessage.value = "Saved to SRS (Today bucket)"
        }
    }

    fun toggleSaveWord(targetLanguage: String, token: WordToken) {
        val currentlySaved = savedWords.value.any {
            it.targetLanguage.equals(targetLanguage, ignoreCase = true) && it.word == token.word
        }
        viewModelScope.launch {
            repository.toggleSaveWord(targetLanguage, token, currentlySaved)
            _snackbarMessage.value = if (currentlySaved) "Removed from SRS" else "Saved to SRS (Today)"
        }
    }

    fun gradeSrsWord(word: SavedWord, grade: SrsGrade) {
        repository.gradeSrsWord(word.targetLanguage, word.word, grade)
    }

    fun deleteSavedWord(word: SavedWord) {
        viewModelScope.launch {
            repository.deleteSavedWordById(word.id, word.targetLanguage, word.word)
        }
    }

    fun toggleSaveTip(targetLanguage: String, tipText: String, exampleSentence: String) {
        val tipKey = tipText.take(64)
        val currentlySaved = savedTips.value.any {
            it.targetLanguage.equals(targetLanguage, ignoreCase = true) && it.title == tipKey
        }
        viewModelScope.launch {
            repository.toggleSaveTip(targetLanguage, tipText, exampleSentence, currentlySaved)
            _snackbarMessage.value = if (currentlySaved) "Tip removed" else "Tip saved to Wordbook"
        }
    }

    fun deleteSavedTip(id: Long) {
        viewModelScope.launch {
            repository.deleteSavedTipById(id)
        }
    }

    fun togglePlaybackSpeed() {
        val next = if (preferences.value.playbackSpeed < 0.9f) 1.0f else 0.75f
        repository.updatePreferences { it.copy(playbackSpeed = next) }
        _snackbarMessage.value = "TTS speed: ${if (next < 0.9f) "0.75x (Slow)" else "1.0x (Normal)"}"
    }

    fun setTargetLanguage(language: String) {
        val trimmed = language.trim()
        if (trimmed.isEmpty()) return
        repository.updatePreferences { it.copy(targetLanguage = trimmed) }
        _snackbarMessage.value = "Switched to $trimmed"
    }

    fun setProficiencyLevel(level: ProficiencyLevel) {
        repository.updatePreferences { it.copy(proficiencyLevel = level) }
    }

    fun setExplanationLanguage(language: ExplanationLanguage) {
        repository.updatePreferences { it.copy(explanationLanguage = language) }
    }

    fun setShowReading(show: Boolean) {
        repository.updatePreferences { it.copy(showReading = show) }
    }

    fun setShowRomanized(show: Boolean) {
        repository.updatePreferences { it.copy(showRomanized = show) }
    }

    fun setExpandBreakdownByDefault(expand: Boolean) {
        repository.updatePreferences { it.copy(expandBreakdownByDefault = expand) }
    }

    fun advanceSprintDay() {
        repository.advanceSprintDay()
        _snackbarMessage.value = "Sprint advanced to Day ${sprintProgress.value.currentDay}/40"
    }

    fun resetSprint() {
        repository.resetSprint()
        _snackbarMessage.value = "40-Day Sprint reset to Day 1"
    }

    // Dynamic Theme Studio controls
    fun applyThemePreset(tokens: TutorThemeTokens) {
        repository.setActiveTheme(tokens)
        _snackbarMessage.value = "Theme: ${tokens.name}"
    }

    fun generateAndApplyTheme(prompt: String): Boolean {
        if (prompt.isBlank()) return false
        val generated = ThemePromptGenerator.generateFromPrompt(prompt)
        repository.setActiveTheme(generated)
        _snackbarMessage.value = "Generated theme: ${generated.name}"
        return true
    }

    fun importThemeJson(rawJson: String): String? {
        val parsed = ThemeTokenCodec.decode(rawJson).getOrElse { err ->
            return err.message ?: "Invalid theme token JSON."
        }
        repository.setActiveTheme(parsed)
        _snackbarMessage.value = "Applied theme: ${parsed.name}"
        return null
    }

    fun fetchAndApplyThemeUrl(url: String, onResult: (error: String?) -> Unit) {
        if (!networkMonitor.isOnline.value) {
            onResult("You're offline. External theme URLs need internet — use built-in presets, the prompt generator, or paste theme JSON offline.")
            return
        }
        viewModelScope.launch {
            val fetched = ThemeUrlFetcher.fetchThemeJson(url)
            val body = fetched.getOrElse { err ->
                onResult(err.message ?: "Could not fetch theme URL.")
                return@launch
            }
            val parsed = ThemeTokenCodec.decode(body).getOrElse { err ->
                onResult(err.message ?: "Fetched file is not valid theme JSON.")
                return@launch
            }
            repository.setActiveTheme(parsed)
            _snackbarMessage.value = "Applied theme: ${parsed.name}"
            onResult(null)
        }
    }

    fun resetThemeToDefault() {
        repository.setActiveTheme(ThemeCatalog.defaultTheme)
        _snackbarMessage.value = "Reset to ${ThemeCatalog.defaultTheme.name}"
    }

    // Suggestions & Complaints Log
    fun submitFeedback(
        firstName: String,
        lastName: String,
        city: String,
        contactDetail: String,
        targetLanguage: String,
        type: FeedbackEntryType,
        message: String,
        dateText: String,
        yearText: String
    ) {
        val entry = FeedbackEntry(
            id = UUID.randomUUID().toString(),
            firstName = firstName.trim(),
            lastName = lastName.trim(),
            city = city.trim(),
            contactDetail = contactDetail.trim(),
            targetLanguage = targetLanguage.trim().ifBlank { preferences.value.targetLanguage },
            type = type,
            message = message.trim(),
            dateText = dateText.trim(),
            yearText = yearText.trim(),
            status = FeedbackStatus.PENDING,
            createdAt = System.currentTimeMillis()
        )
        repository.addFeedbackEntry(entry)
        _snackbarMessage.value = "${type.label} saved to your local log"
    }

    fun setFeedbackStatus(id: String, status: FeedbackStatus) {
        repository.setFeedbackStatus(id, status)
        _snackbarMessage.value = if (status == FeedbackStatus.RESOLVED) {
            "Marked as Resolved"
        } else {
            "Marked as Pending"
        }
    }

    fun deleteFeedbackEntry(id: String) {
        repository.deleteFeedbackEntry(id)
        _snackbarMessage.value = "Entry removed"
    }

    fun importFeedbackJson(rawJson: String): String? {
        val parsed = FeedbackJsonCodec.parseEntry(rawJson).getOrElse { err ->
            return err.message ?: "Invalid feedback JSON."
        }
        repository.addFeedbackEntry(parsed)
        _snackbarMessage.value = "${parsed.type.label} imported for ${parsed.firstName}"
        return null
    }

    fun speak(text: String, languageName: String, forceSlow: Boolean = false) {
        val rate = if (forceSlow) 0.75f else preferences.value.playbackSpeed
        val notice = ttsManager.speak(text, languageName, rate)
        if (notice != null) {
            _snackbarMessage.value = notice
        }
    }

    // Shadowing audio controls
    fun startShadowRecording(messageId: Long) {
        ttsManager.stop()
        shadowManager.startRecording(messageId)
    }

    fun stopShadowRecording() {
        shadowManager.stopRecording()
    }

    fun playShadowRecording(messageId: Long) {
        ttsManager.stop()
        shadowManager.playRecording(messageId)
    }

    fun deleteShadowRecording(messageId: Long) {
        shadowManager.deleteRecording(messageId)
    }

    fun reportMicPermissionDenied() {
        shadowManager.reportPermissionDenied()
        _snackbarMessage.value = "Microphone permission denied. Enable it in Settings to shadow-record."
    }

    fun clearShadowError() {
        shadowManager.clearError()
    }

    // Full backup export/import
    fun exportBackup(onReady: (String) -> Unit) {
        viewModelScope.launch {
            runCatching { repository.exportBackupJson() }
                .onSuccess { json -> onReady(json) }
                .onFailure {
                    Log.e(TAG, "Backup export failed", it)
                    _snackbarMessage.value = "Backup export failed: ${it.localizedMessage}"
                }
        }
    }

    fun importBackup(rawJson: String) {
        viewModelScope.launch {
            repository.importBackupJson(rawJson)
                .onSuccess { newestId ->
                    _activeSessionId.value = newestId
                    _sendState.value = SendUiState.Idle
                    _snackbarMessage.value = "Backup restored successfully!"
                }
                .onFailure { err ->
                    Log.e(TAG, "Backup import failed", err)
                    _snackbarMessage.value = err.message ?: "Invalid backup JSON file."
                }
        }
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun consumeSnackbar() {
        _snackbarMessage.value = null
    }

    private suspend fun ensureActiveSession(): Long {
        val current = _activeSessionId.value
        if (current > 0L) return current
        val created = repository.createSession(preferences.value.targetLanguage)
        _activeSessionId.value = created
        return created
    }

    override fun onCleared() {
        super.onCleared()
        networkMonitor.release()
        ttsManager.shutdown()
        shadowManager.release()
    }
}
