package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Feedback
import androidx.compose.material.icons.outlined.PendingActions
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.FeedbackEntry
import com.example.data.model.FeedbackEntryType
import com.example.data.model.FeedbackFilter
import com.example.data.model.FeedbackJsonCodec
import com.example.data.model.FeedbackStatus
import com.example.ui.theme.LocalTutorAccents
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun FeedbackScreen(
    entries: List<FeedbackEntry>,
    defaultLanguage: String,
    onSubmitFeedback: (
        firstName: String,
        lastName: String,
        city: String,
        contactDetail: String,
        targetLanguage: String,
        type: FeedbackEntryType,
        message: String,
        dateText: String,
        yearText: String
    ) -> Unit,
    onSetStatus: (id: String, status: FeedbackStatus) -> Unit,
    onDeleteEntry: (id: String) -> Unit,
    onImportFeedbackJson: (String) -> String? = { null },
    modifier: Modifier = Modifier
) {
    var selectedSection by rememberSaveable { mutableIntStateOf(0) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = stringResource(R.string.feedback_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(12.dp))

        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("feedback_section_tabs")
        ) {
            SegmentedButton(
                selected = selectedSection == 0,
                onClick = { selectedSection = 0 },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                modifier = Modifier.testTag("feedback_tab_log")
            ) {
                Text(
                    text = stringResource(R.string.feedback_tab_log),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            SegmentedButton(
                selected = selectedSection == 1,
                onClick = { selectedSection = 1 },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                modifier = Modifier.testTag("feedback_tab_about")
            ) {
                Text(
                    text = stringResource(R.string.feedback_tab_about),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (selectedSection == 0) {
            FeedbackLogContent(
                entries = entries,
                defaultLanguage = defaultLanguage,
                onSubmitFeedback = onSubmitFeedback,
                onSetStatus = onSetStatus,
                onDeleteEntry = onDeleteEntry,
                onImportFeedbackJson = onImportFeedbackJson
            )
        } else {
            AboutLisaTutorContent()
        }
    }
}

@Composable
private fun FeedbackLogContent(
    entries: List<FeedbackEntry>,
    defaultLanguage: String,
    onSubmitFeedback: (
        firstName: String,
        lastName: String,
        city: String,
        contactDetail: String,
        targetLanguage: String,
        type: FeedbackEntryType,
        message: String,
        dateText: String,
        yearText: String
    ) -> Unit,
    onSetStatus: (id: String, status: FeedbackStatus) -> Unit,
    onDeleteEntry: (id: String) -> Unit,
    onImportFeedbackJson: (String) -> String?
) {
    val accents = LocalTutorAccents.current
    val initialDate = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val initialYear = remember { SimpleDateFormat("yyyy", Locale.US).format(Date()) }
    var showImportDialog by rememberSaveable { mutableStateOf(false) }

    var firstName by rememberSaveable { mutableStateOf("") }
    var lastName by rememberSaveable { mutableStateOf("") }
    var city by rememberSaveable { mutableStateOf("") }
    var contact by rememberSaveable { mutableStateOf("") }
    var targetLanguage by rememberSaveable(defaultLanguage) { mutableStateOf(defaultLanguage) }
    var entryType by rememberSaveable { mutableStateOf(FeedbackEntryType.SUGGESTION) }
    var dateText by rememberSaveable { mutableStateOf(initialDate) }
    var yearText by rememberSaveable { mutableStateOf(initialYear) }
    var message by rememberSaveable { mutableStateOf("") }
    var validationError by rememberSaveable { mutableStateOf<String?>(null) }

    var activeFilter by rememberSaveable { mutableStateOf(FeedbackFilter.ALL) }

    val filteredEntries = remember(entries, activeFilter) {
        when (activeFilter) {
            FeedbackFilter.ALL -> entries
            FeedbackFilter.OPEN -> entries.filter { it.status == FeedbackStatus.PENDING }
            FeedbackFilter.RESOLVED -> entries.filter { it.status == FeedbackStatus.RESOLVED }
            FeedbackFilter.COMPLAINTS -> entries.filter { it.type == FeedbackEntryType.COMPLAINT }
            FeedbackFilter.SUGGESTIONS -> entries.filter { it.type == FeedbackEntryType.SUGGESTION }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "feedback_form") {
            Surface(
                shape = RoundedCornerShape(accents.cardRadius),
                color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = if (accents.isDark) 0.90f else 0.95f),
                border = BorderStroke(1.dp, accents.hudBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.feedback_form_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        TextButton(
                            onClick = { showImportDialog = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("feedback_import_json_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Code,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.feedback_import_json))
                        }
                    }

                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("feedback_type_toggle")
                    ) {
                        FeedbackEntryType.entries.forEachIndexed { idx, type ->
                            SegmentedButton(
                                selected = entryType == type,
                                onClick = { entryType = type },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = idx,
                                    count = FeedbackEntryType.entries.size
                                ),
                                modifier = Modifier.testTag("feedback_type_${type.name.lowercase(Locale.ROOT)}")
                            ) {
                                Text(type.label, maxLines = 1)
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = firstName,
                            onValueChange = {
                                firstName = it
                                validationError = null
                            },
                            label = { Text(stringResource(R.string.feedback_first_name)) },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("feedback_first_name_input")
                        )
                        OutlinedTextField(
                            value = lastName,
                            onValueChange = { lastName = it },
                            label = { Text(stringResource(R.string.feedback_last_name)) },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("feedback_last_name_input")
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = city,
                            onValueChange = { city = it },
                            label = { Text(stringResource(R.string.feedback_city)) },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("feedback_city_input")
                        )
                        OutlinedTextField(
                            value = contact,
                            onValueChange = { contact = it },
                            label = { Text(stringResource(R.string.feedback_contact)) },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("feedback_contact_input")
                        )
                    }

                    OutlinedTextField(
                        value = targetLanguage,
                        onValueChange = { targetLanguage = it },
                        label = { Text(stringResource(R.string.feedback_language)) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("feedback_language_input")
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = dateText,
                            onValueChange = { dateText = it },
                            label = { Text(stringResource(R.string.feedback_date)) },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("feedback_date_input")
                        )
                        OutlinedTextField(
                            value = yearText,
                            onValueChange = { yearText = it },
                            label = { Text(stringResource(R.string.feedback_year)) },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("feedback_year_input")
                        )
                    }

                    OutlinedTextField(
                        value = message,
                        onValueChange = {
                            message = it
                            validationError = null
                        },
                        label = { Text(stringResource(R.string.feedback_message)) },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("feedback_message_input")
                    )

                    AnimatedVisibility(visible = validationError != null) {
                        Text(
                            text = validationError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Button(
                        onClick = {
                            when {
                                firstName.isBlank() -> validationError = "Please enter your first name."
                                message.isBlank() -> validationError = "Please enter a detailed message."
                                else -> {
                                    onSubmitFeedback(
                                        firstName,
                                        lastName,
                                        city,
                                        contact,
                                        targetLanguage,
                                        entryType,
                                        message,
                                        dateText.ifBlank { initialDate },
                                        yearText.ifBlank { initialYear }
                                    )
                                    firstName = ""
                                    lastName = ""
                                    city = ""
                                    contact = ""
                                    message = ""
                                    validationError = null
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("feedback_submit_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.feedback_submit))
                    }
                }
            }
        }

        item(key = "feedback_filters") {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(FeedbackFilter.entries) { filter ->
                    val count = when (filter) {
                        FeedbackFilter.ALL -> entries.size
                        FeedbackFilter.OPEN -> entries.count { it.status == FeedbackStatus.PENDING }
                        FeedbackFilter.RESOLVED -> entries.count { it.status == FeedbackStatus.RESOLVED }
                        FeedbackFilter.COMPLAINTS -> entries.count { it.type == FeedbackEntryType.COMPLAINT }
                        FeedbackFilter.SUGGESTIONS -> entries.count { it.type == FeedbackEntryType.SUGGESTION }
                    }
                    FilterChip(
                        selected = activeFilter == filter,
                        onClick = { activeFilter = filter },
                        label = { Text("${filter.label} ($count)") },
                        modifier = Modifier.testTag("feedback_filter_${filter.name.lowercase(Locale.ROOT)}")
                    )
                }
            }
        }

        if (filteredEntries.isEmpty()) {
            item(key = "feedback_empty") {
                Surface(
                    shape = RoundedCornerShape(accents.cardRadius),
                    color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Feedback,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            text = stringResource(R.string.feedback_empty_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.feedback_empty_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(filteredEntries, key = { it.id }) { entry ->
                FeedbackEntryCard(
                    entry = entry,
                    onMarkResolved = { onSetStatus(entry.id, FeedbackStatus.RESOLVED) },
                    onMarkPending = { onSetStatus(entry.id, FeedbackStatus.PENDING) },
                    onDelete = { onDeleteEntry(entry.id) }
                )
            }
        }
    }

    if (showImportDialog) {
        ImportFeedbackJsonDialog(
            onImport = onImportFeedbackJson,
            onDismiss = { showImportDialog = false }
        )
    }
}

@Composable
private fun ImportFeedbackJsonDialog(
    onImport: (String) -> String?,
    onDismiss: () -> Unit
) {
    var jsonText by rememberSaveable { mutableStateOf("") }
    var errorText by rememberSaveable { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.feedback_import_json_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(
                        onClick = {
                            jsonText = FeedbackJsonCodec.sampleComplaintJson
                            errorText = null
                        },
                        modifier = Modifier.testTag("feedback_fill_sample_json")
                    ) {
                        Text(stringResource(R.string.paste_json_fill_sample))
                    }
                    TextButton(
                        onClick = {
                            jsonText = ""
                            errorText = null
                        }
                    ) {
                        Text(stringResource(R.string.paste_json_clear))
                    }
                }
                OutlinedTextField(
                    value = jsonText,
                    onValueChange = {
                        jsonText = it
                        errorText = null
                    },
                    placeholder = { Text(stringResource(R.string.feedback_import_json_hint)) },
                    minLines = 6,
                    maxLines = 10,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("feedback_json_input")
                )
                errorText?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val err = onImport(jsonText)
                    if (err == null) onDismiss() else errorText = err
                },
                modifier = Modifier.testTag("feedback_json_confirm_button")
            ) {
                Text(stringResource(R.string.feedback_import_json_submit))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.chat_word_sheet_close))
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FeedbackEntryCard(
    entry: FeedbackEntry,
    onMarkResolved: () -> Unit,
    onMarkPending: () -> Unit,
    onDelete: () -> Unit
) {
    val accents = LocalTutorAccents.current
    val isResolved = entry.status == FeedbackStatus.RESOLVED
    val isComplaint = entry.type == FeedbackEntryType.COMPLAINT

    Surface(
        shape = RoundedCornerShape(accents.cardRadius),
        color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = if (accents.isDark) 0.90f else 0.95f),
        border = BorderStroke(
            width = 1.dp,
            color = if (isResolved) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            else accents.hudBorder
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("feedback_entry_${entry.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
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
                        color = if (isComplaint) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer
                        }
                    ) {
                        Text(
                            text = entry.type.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isComplaint) {
                                MaterialTheme.colorScheme.onErrorContainer
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            },
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Text(
                            text = entry.targetLanguage,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                    ) {
                        val dateBadgeText = if (entry.yearText.isNotBlank() && !entry.dateText.contains(entry.yearText)) {
                            "${entry.dateText} ${entry.yearText}".trim()
                        } else {
                            entry.dateText.ifBlank { entry.yearText }
                        }
                        Text(
                            text = dateBadgeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("feedback_delete_${entry.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = stringResource(R.string.wordbook_delete_cd),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = listOf(entry.firstName, entry.lastName).filter { it.isNotBlank() }.joinToString(" "),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (entry.city.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = entry.city,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (entry.contactDetail.isNotBlank()) {
                Text(
                    text = entry.contactDetail,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = entry.message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Resolved tick toggle
                Surface(
                    onClick = onMarkResolved,
                    shape = RoundedCornerShape(10.dp),
                    color = if (isResolved) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    border = BorderStroke(
                        1.dp,
                        if (isResolved) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("feedback_resolved_${entry.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isResolved) Icons.Rounded.CheckCircle else Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = if (isResolved) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.feedback_mark_resolved),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isResolved) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (isResolved) MaterialTheme.colorScheme.onPrimaryContainer
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Pending / Unresolved tick toggle
                Surface(
                    onClick = onMarkPending,
                    shape = RoundedCornerShape(10.dp),
                    color = if (!isResolved) {
                        MaterialTheme.colorScheme.tertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    border = BorderStroke(
                        1.dp,
                        if (!isResolved) MaterialTheme.colorScheme.tertiary
                        else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("feedback_pending_${entry.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (!isResolved) Icons.Rounded.PendingActions else Icons.Outlined.PendingActions,
                            contentDescription = null,
                            tint = if (!isResolved) MaterialTheme.colorScheme.onTertiaryContainer
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.feedback_mark_pending),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (!isResolved) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (!isResolved) MaterialTheme.colorScheme.onTertiaryContainer
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AboutLisaTutorContent() {
    val accents = LocalTutorAccents.current
    val highlights = listOf(
        "Schema v2.1 Coaching",
        "4 Offline Packs",
        "Pitch Contour Graph",
        "Leitner SRS Deck",
        "40-Day Sprint",
        "Voice Shadowing",
        "3D Theme Studio",
        "Local-First Privacy"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "about_hero") {
            Surface(
                shape = RoundedCornerShape(accents.cardRadius),
                color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = if (accents.isDark) 0.90f else 0.95f),
                border = BorderStroke(1.dp, accents.hudBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("about_story_card")
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.about_mission_tag),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    Text(
                        text = stringResource(R.string.about_headline),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Text(
                        text = stringResource(R.string.about_creator_label),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))

                    Text(
                        text = stringResource(R.string.about_story),
                        style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 26.sp),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        item(key = "about_highlights") {
            Surface(
                shape = RoundedCornerShape(accents.cardRadius),
                color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Built into Lisa Tutor",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        highlights.forEach { label ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
