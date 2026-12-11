package com.preetjani.iphonesystem.feature

import android.Manifest
import android.os.Build
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.preetjani.iphonesystem.Screen
import com.preetjani.iphonesystem.ui.IOS
import com.preetjani.iphonesystem.ui.IOSGroup
import com.preetjani.iphonesystem.ui.IOSHeader
import com.preetjani.iphonesystem.ui.IOSRow
import com.preetjani.iphonesystem.ui.IOSRowDivider
import com.preetjani.iphonesystem.ui.IOSEmptyState
import com.preetjani.iphonesystem.util.Alarms
import com.preetjani.iphonesystem.util.ReminderItem
import com.preetjani.iphonesystem.util.rememberPermissionState
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.Date
import java.util.Locale

@Composable
fun RemindersScreen(onNavigate: (Screen) -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    var reminders by remember { mutableStateOf(Alarms.loadReminders(context)) }
    var showAdd by remember { mutableStateOf(false) }
    var deleteCandidate by remember { mutableStateOf<ReminderItem?>(null) }
    var completedExpanded by remember { mutableStateOf(false) }

    val needsNotificationPermission = Build.VERSION.SDK_INT >= 33
    val (notificationsGranted, requestNotifications) =
        rememberPermissionState(Manifest.permission.POST_NOTIFICATIONS)

    val active = reminders.filter { !it.done }
    val completed = reminders.filter { it.done }

    fun persist(updated: List<ReminderItem>) {
        reminders = updated.sortedWith(compareBy({ it.done }, { it.dueMillis }))
        Alarms.saveReminders(context, reminders)
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        IOSHeader(
            title = "Reminders",
            onBack = onBack,
            trailing = {
                IconButton(onClick = { showAdd = true }) {
                    Icon(Icons.Filled.Add, contentDescription = "Add reminder", tint = IOS.Orange)
                }
            },
        )

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            if (needsNotificationPermission && !notificationsGranted) {
                item {
                    IOSGroup(header = "Permission") {
                        IOSRow(
                            title = "Notification permission do",
                            subtitle = "Bina iske reminder ke time par notification nahi aayegi.",
                            icon = Icons.Filled.Notifications,
                            iconColors = listOf(IOS.Red, IOS.Pink),
                            onClick = { requestNotifications() },
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }

            if (reminders.isEmpty()) {
                item {
                    IOSEmptyState(
                        title = "Koi reminder nahi",
                        message = "Upar + dabakar reminder banao. Time aane par phone par notification aayegi.",
                    )
                }
            }

            items(active, key = { it.id }) { reminder ->
                ReminderRow(
                    reminder = reminder,
                    onToggle = {
                        persist(reminders.map {
                            if (it.id == reminder.id) it.copy(done = !it.done) else it
                        })
                    },
                    onLongPress = { deleteCandidate = reminder },
                )
                IOSRowDivider()
            }

            if (completed.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .combinedClickableSafe { completedExpanded = !completedExpanded }
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "Completed (${completed.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            if (completedExpanded) Icons.Filled.ExpandMore else Icons.Filled.ChevronRight,
                            contentDescription = if (completedExpanded) "Band karo" else "Kholo",
                            tint = IOS.Gray,
                        )
                    }
                }
                if (completedExpanded) {
                    items(completed, key = { it.id }) { reminder ->
                        ReminderRow(
                            reminder = reminder,
                            onToggle = {
                                persist(reminders.map {
                                    if (it.id == reminder.id) it.copy(done = !it.done) else it
                                })
                            },
                            onLongPress = { deleteCandidate = reminder },
                        )
                        IOSRowDivider()
                    }
                    item {
                        TextButton(
                            onClick = { persist(reminders.filter { !it.done }) },
                            modifier = Modifier.padding(horizontal = 12.dp),
                        ) { Text("Completed saare delete karo", color = IOS.Red) }
                    }
                }
            }

            item {
                Text(
                    "Reminder hatane ke liye us par der tak dabao (long-press). " +
                        "Time wala reminder us samay notification bhejega, app band ho tab bhi.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(20.dp),
                )
            }
        }
    }

    if (showAdd) {
        AddReminderDialog(
            onDismiss = { showAdd = false },
            onAdd = { title, dueMillis ->
                val newId = (reminders.maxOfOrNull { it.id } ?: 0) + 1
                persist(reminders + ReminderItem(newId, title, dueMillis, done = false))
                showAdd = false
            },
        )
    }

    deleteCandidate?.let { reminder ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Reminder delete karein?") },
            text = { Text(reminder.title) },
            confirmButton = {
                TextButton(onClick = {
                    persist(reminders.filterNot { it.id == reminder.id })
                    deleteCandidate = null
                }) { Text("Delete", color = IOS.Red) }
            },
            dismissButton = { TextButton(onClick = { deleteCandidate = null }) { Text("Cancel") } },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ReminderRow(
    reminder: ReminderItem,
    onToggle: () -> Unit,
    onLongPress: () -> Unit,
) {
    val overdue = !reminder.done && reminder.dueMillis in 1 until System.currentTimeMillis()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = {}, onLongClick = onLongPress)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onToggle) {
            Icon(
                if (reminder.done) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                contentDescription = if (reminder.done) "Wapas active karo" else "Complete karo",
                tint = if (reminder.done) IOS.Gray else IOS.Orange,
                modifier = Modifier.size(28.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                reminder.title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (reminder.done) IOS.Gray else MaterialTheme.colorScheme.onBackground,
                textDecoration = if (reminder.done) TextDecoration.LineThrough else null,
            )
            if (reminder.dueMillis > 0) {
                Text(
                    formatDue(reminder.dueMillis) + if (overdue) " · time nikal gaya" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (overdue) IOS.Red else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (overdue) FontWeight.SemiBold else FontWeight.Normal,
                )
            }
        }
    }
}

private fun formatDue(millis: Long): String {
    val date = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()
    val today = LocalDate.now()
    val time = SimpleDateFormat("h:mm a", Locale.US).format(Date(millis))
    return when (date) {
        today -> "Today, $time"
        today.plusDays(1) -> "Tomorrow, $time"
        today.minusDays(1) -> "Yesterday, $time"
        else -> SimpleDateFormat("EEE, d MMM, h:mm a", Locale.US).format(Date(millis))
    }
}

private enum class DueChoice { NONE, TODAY_EVENING, TOMORROW, CUSTOM }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddReminderDialog(
    onDismiss: () -> Unit,
    onAdd: (String, Long) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var choice by remember { mutableStateOf(DueChoice.TODAY_EVENING) }
    var customDate by remember { mutableStateOf<LocalDate?>(null) }
    var customHour by remember { mutableStateOf(9) }
    var customMinute by remember { mutableStateOf(0) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun dueMillis(): Long {
        val zone = ZoneId.systemDefault()
        return when (choice) {
            DueChoice.NONE -> 0L
            DueChoice.TODAY_EVENING -> {
                var dt = LocalDateTime.now().withHour(18).withMinute(0).withSecond(0).withNano(0)
                if (dt.isBefore(LocalDateTime.now())) dt = dt.plusDays(1)
                dt.atZone(zone).toInstant().toEpochMilli()
            }
            DueChoice.TOMORROW -> LocalDate.now().plusDays(1).atTime(9, 0)
                .atZone(zone).toInstant().toEpochMilli()
            DueChoice.CUSTOM -> {
                val date = customDate ?: LocalDate.now()
                date.atTime(customHour, customMinute).atZone(zone).toInstant().toEpochMilli()
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Reminder banao") },
        text = {
            Column {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Kya yaad dilana hai?") },
                    singleLine = false,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(14.dp))
                Text("Kab yaad dilayein?", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(8.dp))
                Row {
                    FilterChip(
                        selected = choice == DueChoice.NONE,
                        onClick = { choice = DueChoice.NONE },
                        label = { Text("No time") },
                    )
                    Spacer(Modifier.size(8.dp))
                    FilterChip(
                        selected = choice == DueChoice.TODAY_EVENING,
                        onClick = { choice = DueChoice.TODAY_EVENING },
                        label = { Text("Aaj shaam 6") },
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row {
                    FilterChip(
                        selected = choice == DueChoice.TOMORROW,
                        onClick = { choice = DueChoice.TOMORROW },
                        label = { Text("Kal subah 9") },
                    )
                    Spacer(Modifier.size(8.dp))
                    FilterChip(
                        selected = choice == DueChoice.CUSTOM,
                        onClick = {
                            choice = DueChoice.CUSTOM
                            showDatePicker = true
                        },
                        label = { Text("Apni date/time") },
                    )
                }
                if (choice == DueChoice.CUSTOM) {
                    Spacer(Modifier.height(10.dp))
                    val label = if (customDate == null) {
                        "Date chuno"
                    } else {
                        formatDue(dueMillis())
                    }
                    TextButton(onClick = { showDatePicker = true }) {
                        Text(label, color = IOS.Orange, fontSize = 16.sp)
                    }
                }
                error?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it, color = IOS.Red, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (title.isBlank()) {
                    error = "Reminder ka naam likho."
                } else if (choice == DueChoice.CUSTOM && customDate == null) {
                    error = "Pehle date chuno."
                    showDatePicker = true
                } else {
                    onAdd(title.trim(), dueMillis())
                }
            }) { Text("Add", color = IOS.Orange) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )

    if (showDatePicker) {
        val dateState = rememberDatePickerState(
            initialSelectedDateMillis = (customDate ?: LocalDate.now())
                .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    dateState.selectedDateMillis?.let { millis ->
                        customDate = Instant.ofEpochMilli(millis)
                            .atZone(ZoneOffset.UTC).toLocalDate()
                    }
                    showDatePicker = false
                    showTimePicker = true
                }) { Text("OK", color = IOS.Orange) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            },
        ) {
            DatePicker(state = dateState)
        }
    }

    if (showTimePicker) {
        val timeState = rememberTimePickerState(
            initialHour = customHour,
            initialMinute = customMinute,
            is24Hour = false,
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Time chuno") },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                TextButton(onClick = {
                    customHour = timeState.hour
                    customMinute = timeState.minute
                    showTimePicker = false
                }) { Text("OK", color = IOS.Orange) }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Cancel") }
            },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
private fun Modifier.combinedClickableSafe(onClick: () -> Unit): Modifier =
    this.combinedClickable(onClick = onClick, onLongClick = null)
