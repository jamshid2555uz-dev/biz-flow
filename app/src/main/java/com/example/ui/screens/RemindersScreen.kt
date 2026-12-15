package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.localization.AppLanguage
import com.example.localization.LocalStrings
import com.example.model.Reminder
import com.example.model.ReminderType
import com.example.model.UiState
import com.example.ui.components.BizCard
import com.example.ui.components.BizDatePickerDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LoadingStateView
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.util.BizFormatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemindersScreen(
    remindersState: UiState<List<Reminder>>,
    language: AppLanguage,
    onBack: () -> Unit,
    onAddReminder: () -> Unit,
    onToggleReminder: (Reminder) -> Unit,
    onDeleteReminder: (Reminder) -> Unit
) {
    val s = LocalStrings.current
    var showCompleted by remember { mutableStateOf(false) }
    var reminderToDelete by remember { mutableStateOf<Reminder?>(null) }

    BackHandler(onBack = onBack)

    reminderToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { reminderToDelete = null },
            title = { Text(s.deleteReminderConfirmTitle) },
            text = { Text(s.deleteReminderConfirmMessage) },
            confirmButton = {
                Button(
                    onClick = {
                        reminderToDelete = null
                        onDeleteReminder(target)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonError)
                ) {
                    Text(s.deleteAction)
                }
            },
            dismissButton = {
                TextButton(onClick = { reminderToDelete = null }) {
                    Text(s.cancelAction)
                }
            }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(s.remindersTitle) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("reminders_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = s.backButtonDesc)
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddReminder,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White,
                modifier = Modifier.testTag("fab_add_reminder")
            ) {
                Icon(Icons.Filled.Add, contentDescription = s.addReminderTitle)
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(6.dp))
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = !showCompleted,
                    onClick = { showCompleted = false },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                ) {
                    Text(s.activeRemindersTab)
                }
                SegmentedButton(
                    selected = showCompleted,
                    onClick = { showCompleted = true },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                ) {
                    Text(s.completedRemindersTab)
                }
            }
            Spacer(modifier = Modifier.height(10.dp))

            when (remindersState) {
                is UiState.Loading -> LoadingStateView()
                is UiState.Error -> ErrorStateView(message = remindersState.message)
                is UiState.Success -> {
                    val filtered = remember(remindersState.data, showCompleted) {
                        remindersState.data.filter { it.completed == showCompleted }
                    }
                    if (filtered.isEmpty()) {
                        EmptyStateView(
                            title = s.noRemindersTitle,
                            subtitle = s.noRemindersSubtitle,
                            actionLabel = s.addReminderTitle,
                            onAction = onAddReminder
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(top = 4.dp, bottom = 88.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(filtered, key = { it.id }) { reminder ->
                                BizCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        IconButton(onClick = { onToggleReminder(reminder) }) {
                                            Icon(
                                                imageVector = if (reminder.completed) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                                contentDescription = reminder.title,
                                                tint = if (reminder.completed) EmeraldSuccess else MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = reminder.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                textDecoration = if (reminder.completed) TextDecoration.LineThrough else null
                                            )
                                            Text(
                                                text = "${reminder.reminderType().label(s)} • ${
                                                    BizFormatters.formatDateTime(reminder.remindAtMillis, language)
                                                }",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (!reminder.notes.isNullOrBlank()) {
                                                Text(
                                                    text = reminder.notes,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        IconButton(onClick = { reminderToDelete = reminder }) {
                                            Icon(
                                                imageVector = Icons.Filled.DeleteOutline,
                                                contentDescription = s.deleteAction,
                                                tint = CrimsonError
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReminderEditorDialog(
    initialType: ReminderType = ReminderType.ORDER_DUE,
    initialTitle: String = "",
    language: AppLanguage,
    onDismiss: () -> Unit,
    onConfirm: (type: ReminderType, title: String, notes: String?, remindAtMillis: Long) -> Unit
) {
    val s = LocalStrings.current
    var type by remember { mutableStateOf(initialType) }
    var title by remember { mutableStateOf(initialTitle) }
    var notes by remember { mutableStateOf("") }
    var remindAtMillis by remember { mutableStateOf(BizFormatters.defaultDueDateMillis()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    if (showDatePicker) {
        BizDatePickerDialog(
            initialMillis = remindAtMillis,
            onDateSelected = { remindAtMillis = it },
            onDismiss = { showDatePicker = false }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(s.addReminderTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ReminderType.entries.forEach { t ->
                        FilterChip(
                            selected = type == t,
                            onClick = { type = t },
                            label = { Text(t.label(s)) }
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; errorText = null },
                    label = { Text(s.reminderTitleLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("reminder_title_input")
                )
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("${s.reminderTimeLabel}: ${BizFormatters.formatDate(remindAtMillis, language)}")
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(s.notesLabel) },
                    maxLines = 2,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorText != null) {
                    Text(
                        text = errorText.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.trim().isEmpty()) {
                        errorText = s.validationReminderTitle
                    } else {
                        onConfirm(type, title.trim(), notes.trim().takeIf { it.isNotEmpty() }, remindAtMillis)
                    }
                },
                modifier = Modifier.testTag("save_reminder_button")
            ) {
                Text(s.saveAction)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(s.cancelAction)
            }
        }
    )
}
