package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.R
import com.example.core.ShadowRecordingState
import com.example.data.PendingTutorRequest
import com.example.data.model.ChatMessage
import com.example.data.model.CoachingMistake
import com.example.data.model.DemoTurn
import com.example.data.model.DemoTurnsCatalog
import com.example.data.model.LanguageCatalog
import com.example.data.model.SprintProgress
import com.example.data.model.TutorPreferences
import com.example.data.model.WordToken
import com.example.ui.SendUiState
import com.example.ui.components.SprintProgressBar
import com.example.ui.components.TutorReplyCard

@Composable
fun ChatScreen(
    messages: List<ChatMessage>,
    preferences: TutorPreferences,
    sprintProgress: SprintProgress,
    shadowState: ShadowRecordingState,
    sendState: SendUiState,
    composerText: String,
    savedWordKeys: Set<String>,
    savedTipKeys: Set<String>,
    onComposerChange: (String) -> Unit,
    onSend: (String?) -> Unit,
    onRetry: () -> Unit,
    onNewChat: () -> Unit,
    onOpenLanguageSettings: () -> Unit,
    onOpenThemeStudio: () -> Unit,
    onOpenPasteJson: () -> Unit,
    onOpenOfflinePacks: () -> Unit,
    onLoadDemoTurn: (DemoTurn) -> Unit,
    onToggleShowReading: (Boolean) -> Unit,
    onToggleShowRomanized: (Boolean) -> Unit,
    onToggleSpeed: () -> Unit,
    onAdvanceSprintDay: () -> Unit,
    onResetSprint: () -> Unit,
    onStartShadowRecording: (Long) -> Unit,
    onStopShadowRecording: () -> Unit,
    onPlayShadowRecording: (Long) -> Unit,
    onDeleteShadowRecording: (Long) -> Unit,
    onMicPermissionDenied: () -> Unit,
    onSpeak: (text: String, language: String, forceSlow: Boolean) -> Unit,
    onCopy: (String) -> Unit,
    onWordClick: (targetLanguage: String, token: WordToken) -> Unit,
    onToggleSaveTip: (targetLanguage: String, tipText: String, example: String) -> Unit,
    onSaveMistakeToSrs: (targetLanguage: String, mistake: CoachingMistake) -> Unit = { _, _ -> },
    isOnline: Boolean = true,
    pendingQueue: List<PendingTutorRequest> = emptyList(),
    onFlushQueue: () -> Unit = {},
    onClearQueue: () -> Unit = {},
    onDismissError: () -> Unit = {},
    onStatusPillClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val listState = rememberLazyListState()
    var showDemoMenu by remember { mutableStateOf(false) }
    var pendingRecordMessageId by remember { mutableStateOf<Long?>(null) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val msgId = pendingRecordMessageId
        pendingRecordMessageId = null
        if (granted && msgId != null) {
            onStartShadowRecording(msgId)
        } else if (!granted) {
            onMicPermissionDenied()
        }
    }

    val requestRecordForMessage: (Long) -> Unit = { msgId ->
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            onStartShadowRecording(msgId)
        } else {
            pendingRecordMessageId = msgId
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    LaunchedEffect(messages.size, sendState) {
        val extra = if (sendState !is SendUiState.Idle) 1 else 0
        val targetIndex = (messages.size + extra - 1).coerceAtLeast(0)
        if (messages.isNotEmpty() || sendState !is SendUiState.Idle) {
            listState.animateScrollToItem(targetIndex)
        }
    }

    val speedLabel = if (preferences.playbackSpeed < 0.9f) {
        stringResource(R.string.speed_slow_label)
    } else {
        stringResource(R.string.speed_normal_label)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
    ) {
        // Translucent 3D HUD Top Header + 40-Day Sprint + Study Toolbar
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.72f),
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier.padding(bottom = 6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 6.dp, top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "${preferences.explanationLanguage.label} · ${preferences.proficiencyLevel.shortCode}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Surface(
                                onClick = onStatusPillClick,
                                shape = RoundedCornerShape(10.dp),
                                color = if (isOnline) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f)
                                } else {
                                    MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.85f)
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("network_status_pill")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isOnline) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.tertiary
                                            )
                                    )
                                    val statusBase = if (isOnline) {
                                        stringResource(R.string.network_online)
                                    } else {
                                        stringResource(R.string.network_offline)
                                    }
                                    val statusLabel = if (pendingQueue.isNotEmpty()) {
                                        "$statusBase · ${pendingQueue.size}"
                                    } else {
                                        statusBase
                                    }
                                    Text(
                                        text = statusLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (isOnline) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onTertiaryContainer
                                        },
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        onClick = onOpenLanguageSettings,
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("language_selector_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Translate,
                                contentDescription = stringResource(R.string.chat_target_pill_cd),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = preferences.targetLanguage,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    IconButton(
                        onClick = onOpenThemeStudio,
                        modifier = Modifier.testTag("theme_studio_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = stringResource(R.string.theme_studio_cd),
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }

                    IconButton(
                        onClick = onOpenPasteJson,
                        modifier = Modifier.testTag("paste_json_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Code,
                            contentDescription = stringResource(R.string.paste_json_cd),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    IconButton(
                        onClick = onNewChat,
                        modifier = Modifier.testTag("new_chat_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddComment,
                            contentDescription = stringResource(R.string.chat_new_session),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Compact 40-Day Sprint Progress Bar
                SprintProgressBar(
                    sprint = sprintProgress,
                    onAdvanceDay = onAdvanceSprintDay,
                    onResetSprint = onResetSprint,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                // Study Toolbar: Samples | Offline Packs | Kana toggle | Rom toggle | Speed
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item {
                        Box {
                            Surface(
                                onClick = { showDemoMenu = true },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("demo_switcher_dropdown_button")
                            ) {
                                Text(
                                    text = "${stringResource(R.string.demo_switcher_label)} ▾",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = showDemoMenu,
                                onDismissRequest = { showDemoMenu = false }
                            ) {
                                DemoTurnsCatalog.samples.forEach { sample ->
                                    DropdownMenuItem(
                                        text = { Text("${sample.label} · ${sample.subtitle}") },
                                        onClick = {
                                            showDemoMenu = false
                                            onLoadDemoTurn(sample)
                                        },
                                        modifier = Modifier.testTag("demo_menu_${sample.id}")
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Surface(
                            onClick = onOpenOfflinePacks,
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("offline_packs_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoStories,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = stringResource(R.string.offline_packs_btn),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }

                    item {
                        FilterChip(
                            selected = preferences.showReading,
                            onClick = { onToggleShowReading(!preferences.showReading) },
                            label = { Text(stringResource(R.string.toggle_kana_label)) },
                            modifier = Modifier.testTag("toolbar_toggle_kana")
                        )
                    }

                    item {
                        FilterChip(
                            selected = preferences.showRomanized,
                            onClick = { onToggleShowRomanized(!preferences.showRomanized) },
                            label = { Text(stringResource(R.string.toggle_rom_label)) },
                            modifier = Modifier.testTag("toolbar_toggle_rom")
                        )
                    }

                    item {
                        FilterChip(
                            selected = preferences.playbackSpeed < 0.9f,
                            onClick = onToggleSpeed,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Speed,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(speedLabel) },
                            modifier = Modifier.testTag("toolbar_speed_toggle")
                        )
                    }
                }
            }
        }

        // Scrollable Conversation Feed
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (messages.isEmpty()) {
                item(key = "welcome_card") {
                    WelcomeHeroCard(
                        targetLanguage = preferences.targetLanguage,
                        onSelectStarter = { starter -> onSend(starter) },
                        onLoadDemoTurn = onLoadDemoTurn,
                        onOpenOfflinePacks = onOpenOfflinePacks
                    )
                }
            } else {
                itemsIndexed(
                    items = messages,
                    key = { _, msg -> msg.id }
                ) { index, msg ->
                    val isLatestAssistant = !msg.isUser &&
                        index == messages.indexOfLast { !it.isUser }

                    if (msg.isUser) {
                        UserMessageBubble(text = msg.userText)
                    } else {
                        msg.tutorReply?.let { reply ->
                            val replyLang = reply.targetLanguage.ifBlank { preferences.targetLanguage }
                            val localSavedWords = savedWordKeys
                                .filter { it.startsWith("${replyLang.lowercase()}::") }
                                .map { it.substringAfter("::") }
                                .toSet()
                            val tipKey = "${replyLang.lowercase()}::${reply.dailyTip.take(64)}"

                            TutorReplyCard(
                                messageId = msg.id,
                                reply = reply,
                                preferences = preferences,
                                savedWordSet = localSavedWords,
                                isTipSaved = tipKey in savedTipKeys,
                                showSuggestionsByDefault = isLatestAssistant,
                                isRecordingThis = shadowState.recordingMessageId == msg.id,
                                isPlayingShadowThis = shadowState.playingMessageId == msg.id,
                                hasShadowRecording = msg.id in shadowState.savedMessageIds,
                                shadowError = if (shadowState.recordingMessageId == null && isLatestAssistant) {
                                    shadowState.errorMessage
                                } else null,
                                onToggleSpeed = onToggleSpeed,
                                onRecordShadow = { requestRecordForMessage(msg.id) },
                                onStopShadow = onStopShadowRecording,
                                onPlayShadow = { onPlayShadowRecording(msg.id) },
                                onDeleteShadow = { onDeleteShadowRecording(msg.id) },
                                onSpeak = { text, slow -> onSpeak(text, replyLang, slow) },
                                onCopy = onCopy,
                                onWordClick = { token -> onWordClick(replyLang, token) },
                                onToggleSaveTip = {
                                    onToggleSaveTip(replyLang, reply.dailyTip, reply.replyOriginal)
                                },
                                onSendSuggestion = { text -> onSend(text) },
                                onEditSuggestion = { text -> onComposerChange(text) },
                                onSaveMistakeToSrs = { mistake -> onSaveMistakeToSrs(replyLang, mistake) }
                            )
                        }
                    }
                }
            }

            if (pendingQueue.isNotEmpty()) {
                item(key = "pending_queue_card") {
                    QueuedRequestsCard(
                        pendingQueue = pendingQueue,
                        isOnline = isOnline,
                        onSendAll = onFlushQueue,
                        onClear = onClearQueue
                    )
                }
            }

            if (sendState is SendUiState.Loading) {
                item(key = "typing_indicator") {
                    TutorLoadingBubble()
                }
            }

            if (sendState is SendUiState.Error) {
                item(key = "error_card") {
                    TutorErrorCard(
                        message = sendState.message,
                        onRetry = onRetry,
                        onDismiss = onDismissError
                    )
                }
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(6.dp))
            }
        }

        // Composer Bar
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.82f),
            tonalElevation = 1.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = composerText,
                    onValueChange = onComposerChange,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_input_field"),
                    placeholder = {
                        Text(
                            text = stringResource(R.string.chat_input_placeholder),
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    shape = RoundedCornerShape(24.dp),
                    maxLines = 4,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = { onSend(null) }
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    )
                )

                FilledIconButton(
                    onClick = { onSend(null) },
                    enabled = composerText.isNotBlank(),
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("send_message_button"),
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    )
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = stringResource(R.string.chat_send),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WelcomeHeroCard(
    targetLanguage: String,
    onSelectStarter: (String) -> Unit,
    onLoadDemoTurn: (DemoTurn) -> Unit,
    onOpenOfflinePacks: () -> Unit
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_tutor_welcome)
    } else {
        null
    }

    val starters = LanguageCatalog.startersFor(targetLanguage)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 600.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column {
                AsyncImage(
                    model = R.drawable.img_tutor_welcome,
                    contentDescription = "Multilingual tutor stationery illustration",
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                )
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = "Practicing $targetLanguage",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Surface(
                            onClick = onOpenOfflinePacks,
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "4 Offline Packs →",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.chat_welcome_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.chat_welcome_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Text(
            text = stringResource(R.string.chat_welcome_starters),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp)
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            starters.forEachIndexed { idx, prompt ->
                Surface(
                    onClick = { onSelectStarter(prompt) },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.testTag("starter_chip_$idx")
                ) {
                    Text(
                        text = prompt,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                    )
                }
            }
        }

        Text(
            text = stringResource(R.string.demo_switcher_title),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp)
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            DemoTurnsCatalog.samples.forEach { sample ->
                Surface(
                    onClick = { onLoadDemoTurn(sample) },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                    modifier = Modifier.testTag("welcome_demo_${sample.id}")
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Text(
                            text = sample.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "Explained in ${sample.subtitle}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UserMessageBubble(text: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 20.dp,
                topEnd = 6.dp,
                bottomStart = 20.dp,
                bottomEnd = 20.dp
            ),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.widthIn(max = 310.dp)
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp)
            )
        }
    }
}

@Composable
private fun TutorLoadingBubble() {
    val transition = rememberInfiniteTransition(label = "dots")
    val alpha1 by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(550, easing = LinearEasing), RepeatMode.Reverse),
        label = "d1"
    )
    val alpha2 by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(550, delayMillis = 180, easing = LinearEasing),
            RepeatMode.Reverse
        ),
        label = "d2"
    )
    val alpha3 by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(550, delayMillis = 360, easing = LinearEasing),
            RepeatMode.Reverse
        ),
        label = "d3"
    )

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Box(
                    Modifier
                        .size(8.dp)
                        .alpha(alpha1)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondary)
                )
                Box(
                    Modifier
                        .size(8.dp)
                        .alpha(alpha2)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
                Box(
                    Modifier
                        .size(8.dp)
                        .alpha(alpha3)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.tertiary)
                )
            }
            Text(
                text = stringResource(R.string.chat_loading_label),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun QueuedRequestsCard(
    pendingQueue: List<PendingTutorRequest>,
    isOnline: Boolean,
    onSendAll: () -> Unit,
    onClear: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pending_queue_card"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${stringResource(R.string.queue_title)} (${pendingQueue.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
                Text(
                    text = if (isOnline) stringResource(R.string.network_online) else stringResource(R.string.network_offline),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f)
                )
            }
            pendingQueue.take(3).forEach { req ->
                Text(
                    text = "• ${req.text}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (pendingQueue.size > 3) {
                Text(
                    text = "+${pendingQueue.size - 3} more queued",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onSendAll,
                    enabled = isOnline,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("queue_send_now_button")
                ) {
                    Text(stringResource(R.string.queue_retry_all))
                }
                TextButton(
                    onClick = onClear,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("queue_clear_button")
                ) {
                    Text(stringResource(R.string.queue_clear))
                }
            }
        }
    }
}

@Composable
private fun TutorErrorCard(
    message: String,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("error_card"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer
                )
                Text(
                    text = stringResource(R.string.chat_error_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onRetry,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("retry_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.chat_retry))
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("dismiss_error_button")
                ) {
                    Text(stringResource(R.string.chat_word_sheet_close))
                }
            }
        }
    }
}
