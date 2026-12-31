package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.ChatSessionSummary
import com.example.data.model.InspectedWordLog
import com.example.data.model.SavedTip
import com.example.data.model.SavedWord
import com.example.data.model.SrsCardState
import com.example.data.model.SrsGrade
import com.example.ui.theme.LocalTutorAccents
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun WordbookScreen(
    savedWords: List<SavedWord>,
    savedTips: List<SavedTip>,
    sessions: List<ChatSessionSummary>,
    inspectedHistory: List<InspectedWordLog>,
    srsMap: Map<String, SrsCardState>,
    onSpeak: (text: String, language: String, forceSlow: Boolean) -> Unit,
    onGradeSrsWord: (SavedWord, SrsGrade) -> Unit,
    onDeleteWord: (SavedWord) -> Unit,
    onDeleteTip: (Long) -> Unit,
    onOpenSession: (sessionId: Long, targetLanguage: String) -> Unit,
    onClearInspectedHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Words, 1 = Tips, 2 = Daily Log
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var languageFilter by rememberSaveable { mutableStateOf("All") }
    var showReviewDeck by rememberSaveable { mutableStateOf(false) }

    val availableLanguages = remember(savedWords, savedTips, selectedTab) {
        val source = if (selectedTab == 0) {
            savedWords.map { it.targetLanguage }
        } else {
            savedTips.map { it.targetLanguage }
        }
        listOf("All") + source.distinct().sorted()
    }

    val filteredWords = remember(savedWords, searchQuery, languageFilter) {
        savedWords.filter { word ->
            val matchesLang = languageFilter == "All" ||
                word.targetLanguage.equals(languageFilter, ignoreCase = true)
            val q = searchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                word.word.contains(q, ignoreCase = true) ||
                word.romanized.contains(q, ignoreCase = true) ||
                word.meaning.contains(q, ignoreCase = true)
            matchesLang && matchesQuery
        }
    }

    val dueWords = remember(filteredWords, srsMap) {
        val now = System.currentTimeMillis()
        filteredWords.filter { w ->
            val key = "${w.targetLanguage.lowercase(Locale.ROOT)}::${w.word}"
            (srsMap[key] ?: SrsCardState()).isDue(now)
        }
    }

    val filteredTips = remember(savedTips, searchQuery, languageFilter) {
        savedTips.filter { tip ->
            val matchesLang = languageFilter == "All" ||
                tip.targetLanguage.equals(languageFilter, ignoreCase = true)
            val q = searchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                tip.title.contains(q, ignoreCase = true) ||
                tip.content.contains(q, ignoreCase = true) ||
                tip.category.contains(q, ignoreCase = true)
            matchesLang && matchesQuery
        }
    }

    Column(
        modifier = modifier.fillMaxSize()
    ) {
        // Header + SRS Review Deck Trigger
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.wordbook_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${savedWords.size} SRS words · ${dueWords.size} due today",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (selectedTab == 0 && filteredWords.isNotEmpty()) {
                Button(
                    onClick = { showReviewDeck = true },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("practice_flashcards_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Style,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.srs_review_deck_btn))
                }
            }
        }

        // Segmented Tabs
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            SegmentedButton(
                selected = selectedTab == 0,
                onClick = {
                    selectedTab = 0
                    languageFilter = "All"
                },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3),
                modifier = Modifier.testTag("wordbook_tab_words")
            ) {
                Text(stringResource(R.string.wordbook_tab_words), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            SegmentedButton(
                selected = selectedTab == 1,
                onClick = {
                    selectedTab = 1
                    languageFilter = "All"
                },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 3),
                modifier = Modifier.testTag("wordbook_tab_tips")
            ) {
                Text(stringResource(R.string.wordbook_tab_tips), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            SegmentedButton(
                selected = selectedTab == 2,
                onClick = {
                    selectedTab = 2
                    languageFilter = "All"
                },
                shape = SegmentedButtonDefaults.itemShape(index = 2, count = 3),
                modifier = Modifier.testTag("wordbook_tab_log")
            ) {
                Text(stringResource(R.string.wordbook_tab_log), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Search
        val hasAnyItems = when (selectedTab) {
            0 -> savedWords.isNotEmpty()
            1 -> savedTips.isNotEmpty()
            else -> false
        }
        if (hasAnyItems) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("wordbook_search_field"),
                placeholder = {
                    Text(
                        text = stringResource(R.string.wordbook_search_hint),
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(20.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                )
            )
        }

        // Language Filter Chips
        if (selectedTab != 2 && availableLanguages.size > 2) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(availableLanguages) { lang ->
                    FilterChip(
                        selected = languageFilter == lang,
                        onClick = { languageFilter = lang },
                        label = { Text(lang) }
                    )
                }
            }
        } else {
            Spacer(modifier = Modifier.height(8.dp))
        }

        // List / Empty State
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (selectedTab == 0) {
                if (filteredWords.isEmpty()) {
                    item {
                        WordbookEmptyState(
                            title = stringResource(R.string.wordbook_empty_words_title),
                            body = stringResource(R.string.wordbook_empty_words_body)
                        )
                    }
                } else {
                    items(filteredWords, key = { it.id }) { item ->
                        val srsKey = "${item.targetLanguage.lowercase(Locale.ROOT)}::${item.word}"
                        val srs = srsMap[srsKey] ?: SrsCardState()
                        SavedWordCard(
                            word = item,
                            srsState = srs,
                            onSpeak = { onSpeak(item.word, item.targetLanguage, false) },
                            onDelete = { onDeleteWord(item) }
                        )
                    }
                }
            } else if (selectedTab == 1) {
                if (filteredTips.isEmpty()) {
                    item {
                        WordbookEmptyState(
                            title = stringResource(R.string.wordbook_empty_tips_title),
                            body = stringResource(R.string.wordbook_empty_tips_body)
                        )
                    }
                } else {
                    items(filteredTips, key = { it.id }) { tip ->
                        SavedTipCard(
                            tip = tip,
                            onSpeak = { onSpeak(tip.exampleSentence, tip.targetLanguage, false) },
                            onDelete = { onDeleteTip(tip.id) }
                        )
                    }
                }
            } else {
                if (sessions.isEmpty() && inspectedHistory.isEmpty()) {
                    item {
                        WordbookEmptyState(
                            title = stringResource(R.string.activity_log_empty_title),
                            body = stringResource(R.string.activity_log_empty_body)
                        )
                    }
                } else {
                    if (sessions.isNotEmpty()) {
                        item {
                            Text(
                                text = stringResource(R.string.activity_log_recent_chats),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        items(sessions.take(10), key = { "log_session_${it.id}" }) { session ->
                            DailySessionLogRow(
                                session = session,
                                onClick = { onOpenSession(session.id, session.targetLanguage) }
                            )
                        }
                    }

                    if (inspectedHistory.isNotEmpty()) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${stringResource(R.string.activity_log_inspected_words)} (${inspectedHistory.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = onClearInspectedHistory) {
                                    Text(stringResource(R.string.activity_log_clear_inspected))
                                }
                            }
                        }
                        items(
                            items = inspectedHistory,
                            key = { "inspected_${it.targetLanguage}_${it.word}" }
                        ) { entry ->
                            InspectedWordLogRow(
                                entry = entry,
                                onSpeak = { onSpeak(entry.word, entry.targetLanguage, false) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showReviewDeck && filteredWords.isNotEmpty()) {
        SrsReviewDeckDialog(
            words = if (dueWords.isNotEmpty()) dueWords else filteredWords,
            srsMap = srsMap,
            onSpeak = { word, lang -> onSpeak(word, lang, false) },
            onGrade = onGradeSrsWord,
            onDismiss = { showReviewDeck = false }
        )
    }
}

@Composable
private fun SavedWordCard(
    word: SavedWord,
    srsState: SrsCardState,
    onSpeak: () -> Unit,
    onDelete: () -> Unit
) {
    var expanded by rememberSaveable(word.id) { mutableStateOf(false) }

    val (bucketBg, bucketFg) = when (srsState.bucket) {
        0 -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        1 -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded },
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = word.targetLanguage,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = bucketBg
                        ) {
                            Text(
                                text = srsState.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = bucketFg,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = word.pos.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = word.word,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (word.reading.isNotBlank() && word.reading != word.word) {
                        Text(
                            text = word.reading,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (word.romanized.isNotBlank()) {
                        Text(
                            text = word.romanized,
                            style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onSpeak) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = stringResource(R.string.chat_listen),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = stringResource(R.string.wordbook_delete_cd),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = word.meaning,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(end = 12.dp)
            )

            AnimatedVisibility(visible = expanded && word.usageNote.isNotBlank()) {
                Column(modifier = Modifier.padding(top = 10.dp, end = 12.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = word.usageNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun SavedTipCard(
    tip: SavedTip,
    onSpeak: () -> Unit,
    onDelete: () -> Unit
) {
    val accents = LocalTutorAccents.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = accents.tipContainer,
        border = BorderStroke(1.dp, accents.tipBorder)
    ) {
        Column(modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 14.dp, end = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Lightbulb,
                    contentDescription = null,
                    tint = accents.tipContent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "${tip.targetLanguage} · ${tip.category.replaceFirstChar { it.uppercase() }}",
                    style = MaterialTheme.typography.labelSmall,
                    color = accents.tipContent,
                    modifier = Modifier.weight(1f)
                )
                if (tip.exampleSentence.isNotBlank()) {
                    IconButton(onClick = onSpeak) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = stringResource(R.string.chat_listen),
                            tint = accents.tipContent
                        )
                    }
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = stringResource(R.string.wordbook_delete_cd),
                        tint = accents.tipContent
                    )
                }
            }
            if (tip.title.isNotBlank() && !tip.content.startsWith(tip.title)) {
                Text(
                    text = tip.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = accents.tipContent,
                    modifier = Modifier.padding(end = 12.dp)
                )
                Spacer(modifier = Modifier.height(4.dp))
            }
            Text(
                text = tip.content,
                style = MaterialTheme.typography.bodyMedium,
                color = accents.tipContent.copy(alpha = 0.92f),
                modifier = Modifier.padding(end = 12.dp)
            )
            if (tip.exampleSentence.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Example: ${tip.exampleSentence}",
                    style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                    color = accents.tipContent.copy(alpha = 0.85f),
                    modifier = Modifier.padding(end = 12.dp)
                )
            }
        }
    }
}

@Composable
private fun DailySessionLogRow(
    session: ChatSessionSummary,
    onClick: () -> Unit
) {
    val timeLabel = remember(session.updatedAt) {
        SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()).format(Date(session.updatedAt))
    }
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Forum,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = session.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${session.targetLanguage} · $timeLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun InspectedWordLogRow(
    entry: InspectedWordLog,
    onSpeak: () -> Unit
) {
    val timeLabel = remember(entry.timestamp) {
        SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()).format(Date(entry.timestamp))
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.History,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = entry.word,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                    )
                    Text(
                        text = entry.pos.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "${entry.meaning} · ${entry.romanized}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${entry.targetLanguage} · $timeLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                )
            }
            IconButton(onClick = onSpeak) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = stringResource(R.string.chat_listen),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun WordbookEmptyState(
    title: String,
    body: String
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_empty_wordbook)
    } else {
        null
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 28.dp, horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AsyncImage(
            model = R.drawable.img_empty_wordbook,
            contentDescription = "Open vocabulary notebook illustration",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .widthIn(max = 280.dp)
                .fillMaxWidth(0.8f)
                .aspectRatio(4f / 3f)
                .clip(RoundedCornerShape(22.dp))
        )
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun SrsReviewDeckDialog(
    words: List<SavedWord>,
    srsMap: Map<String, SrsCardState>,
    onSpeak: (String, String) -> Unit,
    onGrade: (SavedWord, SrsGrade) -> Unit,
    onDismiss: () -> Unit
) {
    var index by rememberSaveable { mutableIntStateOf(0) }
    var revealed by rememberSaveable { mutableStateOf(false) }
    val current = words[index.coerceIn(0, words.lastIndex)]
    val srsKey = "${current.targetLanguage.lowercase(Locale.ROOT)}::${current.word}"
    val currentSrs = srsMap[srsKey] ?: SrsCardState()

    val advanceCard: (SrsGrade) -> Unit = { grade ->
        onGrade(current, grade)
        revealed = false
        index = if (index < words.lastIndex) index + 1 else 0
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.srs_review_title),
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "${index + 1} / ${words.size} · Bucket: ${currentSrs.label}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.flashcard_done)
                        )
                    }
                }

                // Interactive Flip Card
                Surface(
                    onClick = { revealed = !revealed },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 230.dp)
                        .testTag("flashcard_surface"),
                    shape = RoundedCornerShape(24.dp),
                    color = if (revealed) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLowest
                    },
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    AnimatedContent(
                        targetState = revealed,
                        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(180)) },
                        label = "flashcard_flip"
                    ) { isBack ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            if (!isBack) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = current.pos.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = current.word,
                                    style = MaterialTheme.typography.displaySmall.copy(fontSize = 36.sp),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                IconButton(
                                    onClick = { onSpeak(current.word, current.targetLanguage) }
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                        contentDescription = stringResource(R.string.chat_listen),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = stringResource(R.string.flashcard_tap_reveal),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Text(
                                    text = current.word,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (current.reading.isNotBlank() && current.reading != current.word) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = current.reading,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                if (current.romanized.isNotBlank()) {
                                    Text(
                                        text = current.romanized,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = current.meaning,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center
                                )
                                if (current.usageNote.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = current.usageNote,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }

                // Leitner SRS Grading Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { advanceCard(SrsGrade.AGAIN) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("srs_grade_again_button")
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(stringResource(R.string.srs_grade_again), style = MaterialTheme.typography.labelLarge)
                            Text("Today", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    Button(
                        onClick = { advanceCard(SrsGrade.GOOD) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("srs_grade_good_button")
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(stringResource(R.string.srs_grade_good), style = MaterialTheme.typography.labelLarge)
                            Text(
                                text = if (currentSrs.bucket == 0) "2 days" else "7 days",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                    Button(
                        onClick = { advanceCard(SrsGrade.EASY) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.tertiary,
                            contentColor = MaterialTheme.colorScheme.onTertiary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("srs_grade_easy_button")
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(stringResource(R.string.srs_grade_easy), style = MaterialTheme.typography.labelLarge)
                            Text("7 days", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}
