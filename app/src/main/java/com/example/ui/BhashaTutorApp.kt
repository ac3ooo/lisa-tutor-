package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Feedback
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Feedback
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.data.model.WordToken
import com.example.ui.components.OfflinePacksSheet
import com.example.ui.components.PasteJsonDialog
import com.example.ui.components.ThemeStudioSheet
import com.example.ui.components.WordDetailBottomSheet
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.FeedbackScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WordbookScreen
import com.example.ui.theme.BhashaTutorTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class AppTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    CHAT(R.string.nav_chat, Icons.Rounded.ChatBubble, Icons.Outlined.ChatBubbleOutline, "nav_chat"),
    WORDBOOK(R.string.nav_wordbook, Icons.Rounded.Book, Icons.Outlined.Book, "nav_wordbook"),
    FEEDBACK(R.string.nav_feedback, Icons.Rounded.Feedback, Icons.Outlined.Feedback, "nav_feedback"),
    LANGUAGES(R.string.nav_settings, Icons.Rounded.Translate, Icons.Outlined.Translate, "nav_languages")
}

@Composable
fun BhashaTutorApp(
    viewModel: TutorViewModel = viewModel()
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val activeSessionId by viewModel.activeSessionId.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val activeTheme by viewModel.activeTheme.collectAsStateWithLifecycle()
    val feedbackEntries by viewModel.feedbackEntries.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val pendingQueue by viewModel.pendingQueue.collectAsStateWithLifecycle()
    val sprintProgress by viewModel.sprintProgress.collectAsStateWithLifecycle()
    val srsMap by viewModel.srsMap.collectAsStateWithLifecycle()
    val shadowState by viewModel.shadowState.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val sessions by viewModel.sessions.collectAsStateWithLifecycle()
    val savedWords by viewModel.savedWords.collectAsStateWithLifecycle()
    val savedTips by viewModel.savedTips.collectAsStateWithLifecycle()
    val inspectedHistory by viewModel.inspectedHistory.collectAsStateWithLifecycle()
    val sendState by viewModel.sendState.collectAsStateWithLifecycle()
    val composerText by viewModel.composerText.collectAsStateWithLifecycle()
    val selectedWord by viewModel.selectedWord.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(AppTab.CHAT) }
    var showPasteJsonDialog by rememberSaveable { mutableStateOf(false) }
    var showOfflinePacksSheet by rememberSaveable { mutableStateOf(false) }
    var showThemeStudioSheet by rememberSaveable { mutableStateOf(false) }
    var pendingBackupJson by remember { mutableStateOf<String?>(null) }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val json = pendingBackupJson
        pendingBackupJson = null
        if (uri != null && json != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(json.toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                viewModel.showMessage("Backup exported successfully!")
            }.onFailure { err ->
                viewModel.showMessage("Export failed: ${err.localizedMessage}")
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: error("Could not read selected file.")
            }.onSuccess { raw ->
                viewModel.importBackup(raw)
            }.onFailure { err ->
                viewModel.showMessage("Import failed: ${err.localizedMessage}")
            }
        }
    }

    val startBackupExport: () -> Unit = {
        viewModel.exportBackup { json ->
            pendingBackupJson = json
            val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
            exportBackupLauncher.launch("lisa_tutor_backup_$stamp.json")
        }
    }

    BackHandler(enabled = currentTab != AppTab.CHAT) {
        currentTab = AppTab.CHAT
    }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    val savedWordKeys = remember(savedWords) {
        savedWords.map { "${it.targetLanguage.lowercase(Locale.ROOT)}::${it.word}" }.toSet()
    }
    val savedTipKeys = remember(savedTips) {
        savedTips.map { "${it.targetLanguage.lowercase(Locale.ROOT)}::${it.title}" }.toSet()
    }

    val copyToClipboard: (String) -> Unit = { text ->
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Lisa Tutor", text))
        viewModel.showMessage(context.getString(R.string.chat_copied))
    }

    BhashaTutorTheme(tokens = activeTheme) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .drawBehind {
                // Lightweight GPU-composited linear + dual radial HUD glow (zero WebGL overhead)
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(activeTheme.bg, activeTheme.bgEnd)
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(activeTheme.bgGlowPrimary, Color.Transparent),
                        center = Offset(size.width * 0.16f, size.height * 0.10f),
                        radius = size.maxDimension * 0.55f
                    ),
                    radius = size.maxDimension * 0.55f,
                    center = Offset(size.width * 0.16f, size.height * 0.10f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(activeTheme.bgGlowSecondary, Color.Transparent),
                        center = Offset(size.width * 0.88f, size.height * 0.22f),
                        radius = size.maxDimension * 0.52f
                    ),
                    radius = size.maxDimension * 0.52f,
                    center = Offset(size.width * 0.88f, size.height * 0.22f)
                )
            }
    ) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = activeTheme.surface.copy(alpha = 0.88f)
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = activeTheme.surface.copy(alpha = 0.88f),
                        modifier = Modifier.windowInsetsPadding(WindowInsets(0, 0, 0, 0))
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val contentModifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 760.dp)

                    when (currentTab) {
                        AppTab.CHAT -> ChatScreen(
                            messages = messages,
                            preferences = preferences,
                            sprintProgress = sprintProgress,
                            shadowState = shadowState,
                            sendState = sendState,
                            composerText = composerText,
                            savedWordKeys = savedWordKeys,
                            savedTipKeys = savedTipKeys,
                            onComposerChange = viewModel::updateComposerText,
                            onSend = viewModel::sendMessage,
                            onRetry = viewModel::retryLastMessage,
                            onNewChat = viewModel::startNewChat,
                            onOpenLanguageSettings = { currentTab = AppTab.LANGUAGES },
                            onOpenThemeStudio = { showThemeStudioSheet = true },
                            onOpenPasteJson = { showPasteJsonDialog = true },
                            onOpenOfflinePacks = { showOfflinePacksSheet = true },
                            onLoadDemoTurn = viewModel::loadDemoTurn,
                            onToggleShowReading = viewModel::setShowReading,
                            onToggleShowRomanized = viewModel::setShowRomanized,
                            onToggleSpeed = viewModel::togglePlaybackSpeed,
                            onAdvanceSprintDay = viewModel::advanceSprintDay,
                            onResetSprint = viewModel::resetSprint,
                            onStartShadowRecording = viewModel::startShadowRecording,
                            onStopShadowRecording = viewModel::stopShadowRecording,
                            onPlayShadowRecording = viewModel::playShadowRecording,
                            onDeleteShadowRecording = viewModel::deleteShadowRecording,
                            onMicPermissionDenied = viewModel::reportMicPermissionDenied,
                            onSpeak = viewModel::speak,
                            onCopy = copyToClipboard,
                            onWordClick = viewModel::openWordDetail,
                            onToggleSaveTip = viewModel::toggleSaveTip,
                            onSaveMistakeToSrs = { targetLang, mistake ->
                                val noteParts = buildList {
                                    if (mistake.wrong.isNotBlank()) add("Instead of: ${mistake.wrong}")
                                    if (mistake.grammarRule.isNotBlank()) add("Rule: ${mistake.grammarRule}")
                                    if (mistake.vocabUpgrade.isNotBlank()) add("Upgrade: ${mistake.vocabUpgrade}")
                                    if (mistake.preventTip.isNotBlank()) add("Habit: ${mistake.preventTip}")
                                }.joinToString("\n")
                                viewModel.saveWordToSrs(
                                    targetLanguage = targetLang,
                                    token = WordToken(
                                        word = mistake.better,
                                        reading = "",
                                        romanized = "",
                                        meaning = if (mistake.wrong.isNotBlank()) {
                                            "Fix for: ${mistake.wrong}"
                                        } else {
                                            mistake.vocabUpgrade.ifBlank { mistake.better }
                                        },
                                        pos = "correction",
                                        usageNote = noteParts
                                    )
                                )
                            },
                            isOnline = isOnline,
                            pendingQueue = pendingQueue,
                            onFlushQueue = viewModel::flushPendingQueue,
                            onClearQueue = viewModel::clearPendingQueue,
                            onDismissError = viewModel::dismissSendError,
                            onStatusPillClick = {
                                val infoRes = if (isOnline) {
                                    R.string.network_online_info
                                } else {
                                    R.string.network_offline_info
                                }
                                viewModel.showMessage(context.getString(infoRes))
                            },
                            modifier = contentModifier
                        )

                        AppTab.WORDBOOK -> WordbookScreen(
                            savedWords = savedWords,
                            savedTips = savedTips,
                            sessions = sessions,
                            inspectedHistory = inspectedHistory,
                            srsMap = srsMap,
                            onSpeak = viewModel::speak,
                            onGradeSrsWord = viewModel::gradeSrsWord,
                            onDeleteWord = viewModel::deleteSavedWord,
                            onDeleteTip = viewModel::deleteSavedTip,
                            onOpenSession = { id, lang ->
                                viewModel.openSession(id, lang)
                                currentTab = AppTab.CHAT
                            },
                            onClearInspectedHistory = viewModel::clearInspectedHistory,
                            modifier = contentModifier
                        )

                        AppTab.FEEDBACK -> FeedbackScreen(
                            entries = feedbackEntries,
                            defaultLanguage = preferences.targetLanguage,
                            onSubmitFeedback = viewModel::submitFeedback,
                            onSetStatus = viewModel::setFeedbackStatus,
                            onDeleteEntry = viewModel::deleteFeedbackEntry,
                            onImportFeedbackJson = viewModel::importFeedbackJson,
                            modifier = contentModifier
                        )

                        AppTab.LANGUAGES -> SettingsScreen(
                            preferences = preferences,
                            activeTheme = activeTheme,
                            sessions = sessions,
                            activeSessionId = activeSessionId,
                            onSelectLanguage = viewModel::setTargetLanguage,
                            onSelectLevel = viewModel::setProficiencyLevel,
                            onSelectExplanationLanguage = viewModel::setExplanationLanguage,
                            onToggleShowReading = viewModel::setShowReading,
                            onToggleShowRomanized = viewModel::setShowRomanized,
                            onToggleExpandBreakdown = viewModel::setExpandBreakdownByDefault,
                            onOpenThemeStudio = { showThemeStudioSheet = true },
                            onOpenSession = { id, lang ->
                                viewModel.openSession(id, lang)
                                currentTab = AppTab.CHAT
                            },
                            onDeleteSession = viewModel::deleteSession,
                            onExportBackup = startBackupExport,
                            onImportBackup = {
                                importBackupLauncher.launch(arrayOf("application/json", "text/plain"))
                            },
                            modifier = contentModifier
                        )
                    }
                }
            }
        }
    }

    selectedWord?.let { detail ->
        val wordKey = "${detail.targetLanguage.lowercase(Locale.ROOT)}::${detail.token.word}"
        val isSaved = wordKey in savedWordKeys
        WordDetailBottomSheet(
            targetLanguage = detail.targetLanguage,
            token = detail.token,
            isSaved = isSaved,
            srsState = srsMap[wordKey],
            playbackSpeed = preferences.playbackSpeed,
            showReading = preferences.showReading,
            showRomanized = preferences.showRomanized,
            onToggleSpeed = viewModel::togglePlaybackSpeed,
            onDismiss = viewModel::closeWordDetail,
            onSpeak = { text, slow -> viewModel.speak(text, detail.targetLanguage, slow) },
            onSaveToSrs = { viewModel.saveWordToSrs(detail.targetLanguage, detail.token) },
            onToggleSave = { viewModel.toggleSaveWord(detail.targetLanguage, detail.token) }
        )
    }

    if (showPasteJsonDialog) {
        PasteJsonDialog(
            onValidateAndImport = viewModel::importPastedJson,
            onDismiss = { showPasteJsonDialog = false }
        )
    }

    if (showOfflinePacksSheet) {
        OfflinePacksSheet(
            onSelectPack = { pack ->
                viewModel.loadOfflinePack(pack)
                currentTab = AppTab.CHAT
            },
            onDismiss = { showOfflinePacksSheet = false }
        )
    }

    if (showThemeStudioSheet) {
        ThemeStudioSheet(
            activeTheme = activeTheme,
            isOnline = isOnline,
            onSelectPreset = viewModel::applyThemePreset,
            onGenerateTheme = viewModel::generateAndApplyTheme,
            onImportThemeJson = viewModel::importThemeJson,
            onFetchThemeUrl = viewModel::fetchAndApplyThemeUrl,
            onResetDefault = viewModel::resetThemeToDefault,
            onDismiss = { showThemeStudioSheet = false }
        )
    }
    }
}
