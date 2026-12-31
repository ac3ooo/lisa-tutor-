package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.CoachingMistake
import com.example.data.model.CorrectionFeedback
import com.example.data.model.NextReplyOption
import com.example.data.model.TutorPreferences
import com.example.data.model.TutorReply
import com.example.data.model.WordToken
import com.example.ui.theme.LocalTutorAccents

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TutorReplyCard(
    messageId: Long,
    reply: TutorReply,
    preferences: TutorPreferences,
    savedWordSet: Set<String>,
    isTipSaved: Boolean,
    showSuggestionsByDefault: Boolean,
    isRecordingThis: Boolean,
    isPlayingShadowThis: Boolean,
    hasShadowRecording: Boolean,
    shadowError: String?,
    onToggleSpeed: () -> Unit,
    onRecordShadow: () -> Unit,
    onStopShadow: () -> Unit,
    onPlayShadow: () -> Unit,
    onDeleteShadow: () -> Unit,
    onSpeak: (text: String, forceSlow: Boolean) -> Unit,
    onCopy: (String) -> Unit,
    onWordClick: (WordToken) -> Unit,
    onToggleSaveTip: () -> Unit,
    onSendSuggestion: (String) -> Unit,
    onEditSuggestion: (String) -> Unit,
    onSaveMistakeToSrs: (CoachingMistake) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val accents = LocalTutorAccents.current
    var breakdownExpanded by rememberSaveable(reply.replyOriginal) {
        mutableStateOf(preferences.expandBreakdownByDefault)
    }
    var suggestionsExpanded by rememberSaveable(reply.replyOriginal, showSuggestionsByDefault) {
        mutableStateOf(showSuggestionsByDefault)
    }

    val variants = reply.politenessVariants
    var selectedVariantLevel by rememberSaveable(reply.replyOriginal) {
        mutableStateOf(
            if (variants.any { it.level == reply.politenessLevel }) reply.politenessLevel
            else variants.firstOrNull()?.level ?: reply.politenessLevel
        )
    }
    val activeVariant = variants.firstOrNull { it.level == selectedVariantLevel }

    val displayText = activeVariant?.text ?: reply.replyOriginal
    val displayReading = when {
        activeVariant == null -> reply.replyReading
        activeVariant.phoneticScript.isNotBlank() -> activeVariant.phoneticScript
        activeVariant.level == reply.politenessLevel -> reply.replyReading
        else -> ""
    }
    val displayRomanized = activeVariant?.romanized ?: reply.replyRomanized
    val displayMeaning = activeVariant?.meaning?.takeIf { it.isNotBlank() } ?: reply.replyMeaning
    val displayLevel = activeVariant?.level ?: reply.politenessLevel
    val displayWhenToUse = activeVariant?.whenToUse.orEmpty()

    val showPhonetic = preferences.showReading &&
        displayReading.isNotBlank() &&
        displayReading.trim() != displayText.trim()

    val speedLabel = if (preferences.playbackSpeed < 0.9f) {
        stringResource(R.string.speed_slow_label)
    } else {
        stringResource(R.string.speed_normal_label)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("tutor_reply_card"),
        shape = RoundedCornerShape(
            topStart = 6.dp,
            topEnd = accents.cardRadius,
            bottomEnd = accents.cardRadius,
            bottomStart = accents.cardRadius
        ),
        color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = if (accents.isDark) 0.90f else 0.94f),
        border = BorderStroke(1.dp, accents.hudBorder),
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header row: language + politeness badges + speed/audio/copy controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FlowRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "${reply.targetLanguage} · ${reply.explanationLanguage}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    PolitenessBadge(level = displayLevel)
                }

                // Persistent speed toggle (0.75x / 1.0x)
                Surface(
                    onClick = onToggleSpeed,
                    shape = RoundedCornerShape(8.dp),
                    color = if (preferences.playbackSpeed < 0.9f) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("card_speed_toggle_$messageId")
                ) {
                    Text(
                        text = speedLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (preferences.playbackSpeed < 0.9f) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp)
                    )
                }

                IconButton(
                    onClick = { onSpeak(displayText, false) },
                    modifier = Modifier.testTag("listen_reply_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = stringResource(R.string.chat_listen),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = { onCopy(displayText) },
                    modifier = Modifier.testTag("copy_reply_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = stringResource(R.string.chat_copy),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Per-turn Correction & Coaching Panel (only shown when errors detected)
            reply.correction?.takeIf { it.hasErrors && it.mistakes.isNotEmpty() }?.let { correction ->
                CorrectionCoachingCard(
                    correction = correction,
                    savedWordSet = savedWordSet,
                    onSpeakBetter = { text -> onSpeak(text, false) },
                    onSaveMistakeToSrs = onSaveMistakeToSrs
                )
            }

            // Optional Politeness Variant Tabs (Casual / Polite / Formal)
            if (variants.size >= 2) {
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("politeness_variant_tabs")
                ) {
                    variants.forEachIndexed { idx, variant ->
                        val tabLabel = when (variant.level.lowercase()) {
                            "casual" -> stringResource(R.string.chat_politeness_casual)
                            "formal" -> stringResource(R.string.chat_politeness_formal)
                            else -> stringResource(R.string.chat_politeness_polite)
                        }
                        SegmentedButton(
                            selected = selectedVariantLevel == variant.level,
                            onClick = { selectedVariantLevel = variant.level },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = variants.size),
                            modifier = Modifier.testTag("politeness_tab_${variant.level}")
                        ) {
                            Text(tabLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                if (displayWhenToUse.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("politeness_when_to_use_banner")
                    ) {
                        Text(
                            text = "${stringResource(R.string.chat_when_to_use)}: $displayWhenToUse",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Main Target Language Reply
            Text(
                text = displayText,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = 21.sp,
                    lineHeight = 30.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = MaterialTheme.colorScheme.onSurface
            )

            // Phonetic Reading (controlled by global Kana toggle)
            if (showPhonetic) {
                Text(
                    text = displayReading,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            // Romanized / Transliteration (controlled by global Rom toggle)
            if (preferences.showRomanized && displayRomanized.isNotBlank()) {
                Text(
                    text = displayRomanized,
                    style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Meaning Box
            if (displayMeaning.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                        Text(
                            text = stringResource(R.string.chat_meaning_label).uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = displayMeaning,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Shadowing / Voice Recording Bar
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isRecordingThis) {
                    MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                },
                border = BorderStroke(
                    1.dp,
                    if (isRecordingThis) MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            onClick = { if (isRecordingThis) onStopShadow() else onRecordShadow() },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isRecordingThis) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("shadow_record_button_$messageId")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = if (isRecordingThis) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                    contentDescription = null,
                                    tint = if (isRecordingThis) MaterialTheme.colorScheme.onError
                                    else MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (isRecordingThis) stringResource(R.string.shadow_stop)
                                    else stringResource(R.string.shadow_record),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isRecordingThis) MaterialTheme.colorScheme.onError
                                    else MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }

                        if (isRecordingThis) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.shadow_recording_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        } else if (hasShadowRecording) {
                            Surface(
                                onClick = onPlayShadow,
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("shadow_play_button_$messageId")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isPlayingShadowThis) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = if (isPlayingShadowThis) stringResource(R.string.shadow_stop)
                                        else stringResource(R.string.shadow_play),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.weight(1f))
                            IconButton(
                                onClick = onDeleteShadow,
                                modifier = Modifier.testTag("shadow_delete_button_$messageId")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = stringResource(R.string.shadow_delete_cd),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else {
                            Text(
                                text = "Shadow & compare with TTS",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (!shadowError.isNullOrBlank()) {
                        Text(
                            text = shadowError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }

            // Word-by-Word Breakdown
            if (reply.wordBreakdown.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .minimumInteractiveComponentSize()
                        .clickable { breakdownExpanded = !breakdownExpanded }
                        .padding(vertical = 4.dp)
                        .testTag("toggle_breakdown_row"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${stringResource(R.string.chat_breakdown_title)} (${reply.wordBreakdown.size})",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.chat_breakdown_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = if (breakdownExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                AnimatedVisibility(
                    visible = breakdownExpanded,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        reply.wordBreakdown.forEachIndexed { idx, token ->
                            val isSaved = token.word in savedWordSet
                            WordBreakdownChip(
                                token = token,
                                isSaved = isSaved,
                                showReading = preferences.showReading,
                                showRomanized = preferences.showRomanized,
                                onClick = { onWordClick(token) },
                                modifier = Modifier.testTag("word_chip_$idx")
                            )
                        }
                    }
                }
            }

            // Daily Tip Card
            if (reply.dailyTip.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = accents.tipContainer,
                    border = BorderStroke(1.dp, accents.tipBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Lightbulb,
                                contentDescription = null,
                                tint = accents.tipContent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.chat_daily_tip_title).uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = accents.tipContent,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = onToggleSaveTip,
                                modifier = Modifier.testTag("save_tip_button")
                            ) {
                                Icon(
                                    imageVector = if (isTipSaved) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkAdd,
                                    contentDescription = if (isTipSaved) {
                                        stringResource(R.string.chat_tip_saved)
                                    } else {
                                        stringResource(R.string.chat_save_tip)
                                    },
                                    tint = accents.tipContent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Text(
                            text = reply.dailyTip,
                            style = MaterialTheme.typography.bodyMedium,
                            color = accents.tipContent.copy(alpha = 0.94f),
                            modifier = Modifier.padding(end = 10.dp)
                        )
                    }
                }
            }

            // 3 Realistic Next Reply Suggestions
            if (reply.nextReplies.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .minimumInteractiveComponentSize()
                        .clickable { suggestionsExpanded = !suggestionsExpanded }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.chat_next_replies_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = if (suggestionsExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                AnimatedVisibility(
                    visible = suggestionsExpanded,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        reply.nextReplies.forEachIndexed { idx, opt ->
                            NextReplySuggestionRow(
                                option = opt,
                                showRomanized = preferences.showRomanized,
                                onSend = { onSendSuggestion(opt.text) },
                                onEdit = { onEditSuggestion(opt.text) },
                                modifier = Modifier.testTag("next_reply_$idx")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PolitenessBadge(level: String) {
    val (label, containerColor, contentColor) = when (level.lowercase()) {
        "casual" -> Triple(
            stringResource(R.string.chat_politeness_casual),
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer
        )
        "formal" -> Triple(
            stringResource(R.string.chat_politeness_formal),
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer
        )
        else -> Triple(
            stringResource(R.string.chat_politeness_polite),
            MaterialTheme.colorScheme.surfaceContainerHigh,
            MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = containerColor,
        modifier = Modifier.testTag("politeness_level_badge")
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun WordBreakdownChip(
    token: WordToken,
    isSaved: Boolean,
    showReading: Boolean,
    showRomanized: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.minimumInteractiveComponentSize(),
        shape = RoundedCornerShape(12.dp),
        color = if (isSaved) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (isSaved) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
            else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = token.word,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                    val pitchLabel = token.pitchAccent?.let { p ->
                        p.contourString.ifBlank { p.pattern }
                    }.orEmpty()
                    if (pitchLabel.isNotBlank()) {
                        Text(
                            text = pitchLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
                if (showReading && token.reading.isNotBlank() && token.reading != token.word) {
                    Text(
                        text = token.reading,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1
                    )
                } else if (showRomanized && token.romanized.isNotBlank()) {
                    Text(
                        text = token.romanized,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, fontStyle = FontStyle.Italic),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
                Text(
                    text = token.meaning,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (isSaved) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
            }
        }
    }
}

@Composable
private fun NextReplySuggestionRow(
    option: NextReplyOption,
    showRomanized: Boolean,
    onSend: () -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (label, containerColor, contentColor) = when (option.style.lowercase()) {
        "polite" -> Triple(
            stringResource(R.string.chat_reply_polite),
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer
        )
        "casual" -> Triple(
            stringResource(R.string.chat_reply_casual),
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer
        )
        else -> Triple(
            stringResource(R.string.chat_reply_reaction),
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer
        )
    }

    Surface(
        onClick = onSend,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = containerColor
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = contentColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    if (showRomanized && option.romanized.isNotBlank()) {
                        Text(
                            text = option.romanized,
                            style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = option.text,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (option.meaning.isNotBlank()) {
                    Text(
                        text = option.meaning,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(onClick = onEdit) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = stringResource(R.string.chat_edit_reply),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(onClick = onSend) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Send,
                    contentDescription = stringResource(R.string.chat_send),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun CorrectionCoachingCard(
    correction: CorrectionFeedback,
    savedWordSet: Set<String>,
    onSpeakBetter: (String) -> Unit,
    onSaveMistakeToSrs: (CoachingMistake) -> Unit
) {
    var expanded by rememberSaveable(correction.mistakes.size, correction.mistakes.firstOrNull()?.wrong) {
        mutableStateOf(true)
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.28f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("correction_coaching_card")
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .minimumInteractiveComponentSize()
                    .clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoFixHigh,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "${stringResource(R.string.coaching_title)} (${correction.mistakes.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (correction.summary.isNotBlank()) {
                        Text(
                            text = correction.summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.testTag("coaching_summary_text")
                        )
                    }
                    correction.mistakes.forEachIndexed { idx, mistake ->
                        CoachingMistakeRow(
                            mistake = mistake,
                            isSavedToSrs = mistake.better in savedWordSet,
                            onSpeakBetter = onSpeakBetter,
                            onSaveMistakeToSrs = { onSaveMistakeToSrs(mistake) },
                            saveButtonTag = "save_mistake_srs_$idx",
                            modifier = Modifier.testTag("coaching_mistake_$idx")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CoachingMistakeRow(
    mistake: CoachingMistake,
    isSavedToSrs: Boolean,
    onSpeakBetter: (String) -> Unit,
    onSaveMistakeToSrs: () -> Unit,
    saveButtonTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (mistake.wrong.isNotBlank()) {
                        Text(
                            text = mistake.wrong,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                textDecoration = TextDecoration.LineThrough
                            ),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = mistake.better,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                if (mistake.better.isNotBlank()) {
                    IconButton(onClick = { onSpeakBetter(mistake.better) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = stringResource(R.string.coaching_better_listen_cd),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (mistake.grammarRule.isNotBlank()) {
                Text(
                    text = "${stringResource(R.string.coaching_grammar_rule)}: ${mistake.grammarRule}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            if (mistake.vocabUpgrade.isNotBlank()) {
                Text(
                    text = "${stringResource(R.string.coaching_vocab_upgrade)}: ${mistake.vocabUpgrade}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            if (mistake.preventTip.isNotBlank()) {
                Text(
                    text = "${stringResource(R.string.coaching_prevent_tip)}: ${mistake.preventTip}",
                    style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (mistake.better.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Surface(
                    onClick = onSaveMistakeToSrs,
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSavedToSrs) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f)
                    },
                    border = BorderStroke(
                        1.dp,
                        if (isSavedToSrs) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                        else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag(saveButtonTag)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = if (isSavedToSrs) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkAdd,
                            contentDescription = null,
                            tint = if (isSavedToSrs) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            },
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (isSavedToSrs) {
                                stringResource(R.string.coaching_mistake_saved)
                            } else {
                                stringResource(R.string.coaching_save_mistake_srs)
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isSavedToSrs) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            }
                        )
                    }
                }
            }
        }
    }
}
