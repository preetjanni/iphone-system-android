package com.preetjani.iphonesystem.feature

import android.Manifest
import android.content.ContentUris
import android.content.ContentValues
import android.content.Intent
import android.provider.CalendarContract
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.preetjani.iphonesystem.Screen
import com.preetjani.iphonesystem.ui.IOS
import com.preetjani.iphonesystem.ui.IOSGroup
import com.preetjani.iphonesystem.ui.IOSHeader
import com.preetjani.iphonesystem.ui.IOSRow
import com.preetjani.iphonesystem.ui.IOSRowDivider
import com.preetjani.iphonesystem.util.rememberPermissionState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private data class CalEvent(
    val eventId: Long,
    val title: String,
    val beginMillis: Long,
    val endMillis: Long,
    val location: String,
    val allDay: Boolean,
)

@Composable
fun CalendarScreen(onNavigate: (Screen) -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val today = remember { LocalDate.now() }
    var visibleMonth by remember { mutableStateOf(YearMonth.from(today)) }
    var selectedDay by remember { mutableStateOf(today) }
    var events by remember { mutableStateOf<List<CalEvent>>(emptyList()) }
    var refreshKey by remember { mutableIntStateOf(0) }
    var showAdd by remember { mutableStateOf(false) }

    val (readGranted, requestRead) = rememberPermissionState(Manifest.permission.READ_CALENDAR)
    val (writeGranted, requestWrite) = rememberPermissionState(Manifest.permission.WRITE_CALENDAR)

    LaunchedEffect(visibleMonth, readGranted, refreshKey) {
        events = if (readGranted) {
            withContext(Dispatchers.IO) { queryMonthEvents(context, visibleMonth) }
        } else {
            emptyList()
        }
    }

    val eventsByDay = remember(events) {
        events.groupBy { eventDate(it) }
    }
    val selectedEvents = eventsByDay[selectedDay].orEmpty()
        .sortedBy { it.beginMillis }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        IOSHeader(
            title = "Calendar",
            onBack = onBack,
            trailing = {
                IconButton(onClick = { showAdd = true }) {
                    Icon(Icons.Filled.Add, contentDescription = "Add event", tint = IOS.Red)
                }
            },
        )

        // Month title + prev/next
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                visibleMonth.month.getDisplayName(TextStyle.FULL, Locale.US) + " " + visibleMonth.year,
                style = MaterialTheme.typography.titleLarge,
                color = IOS.Red,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { visibleMonth = visibleMonth.minusMonths(1) }) {
                Icon(Icons.Filled.ChevronLeft, contentDescription = "Previous month", tint = IOS.Red)
            }
            IconButton(onClick = { visibleMonth = visibleMonth.plusMonths(1) }) {
                Icon(Icons.Filled.ChevronRight, contentDescription = "Next month", tint = IOS.Red)
            }
            TextButton(onClick = {
                visibleMonth = YearMonth.from(today)
                selectedDay = today
            }) { Text("Today", color = IOS.Red) }
        }

        // Weekday headers (Sunday first)
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
            listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat").forEach { d ->
                Text(
                    d,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
        Spacer(Modifier.height(4.dp))

        // Month grid: 6 rows x 7
        val firstOfMonth = visibleMonth.atDay(1)
        val leadingBlanks = firstOfMonth.dayOfWeek.value % 7 // Sunday(7) -> 0
        val daysInMonth = visibleMonth.lengthOfMonth()
        Column(modifier = Modifier.padding(horizontal = 12.dp)) {
            for (row in 0 until 6) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    for (col in 0 until 7) {
                        val dayNum = row * 7 + col - leadingBlanks + 1
                        Box(
                            modifier = Modifier.weight(1f).aspectRatio(1f),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (dayNum in 1..daysInMonth) {
                                val date = visibleMonth.atDay(dayNum)
                                val isToday = date == today
                                val isSelected = date == selectedDay
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                isToday -> IOS.Red
                                                isSelected -> IOS.Gray5
                                                else -> Color.Transparent
                                            }
                                        )
                                        .clickable { selectedDay = date },
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    Text(
                                        dayNum.toString(),
                                        fontSize = 17.sp,
                                        fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = when {
                                            isToday -> Color.White
                                            date.dayOfWeek == DayOfWeek.SUNDAY ->
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            else -> MaterialTheme.colorScheme.onBackground
                                        },
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (eventsByDay.containsKey(date)) {
                                                    if (isToday) Color.White else IOS.Gray
                                                } else Color.Transparent
                                            )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Text(
            selectedDay.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.US)),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
        )

        if (!readGranted) {
            IOSGroup(header = "Events") {
                IOSRow(
                    title = "Calendar permission do",
                    subtitle = "Phone ke asli events yahan dikhane ke liye permission chahiye. " +
                        "Bina permission ke sirf dates dikhengi, events nahi.",
                    icon = Icons.Filled.Event,
                    iconColors = listOf(IOS.Red, IOS.Pink),
                    onClick = { requestRead() },
                )
            }
        } else if (selectedEvents.isEmpty()) {
            Text(
                "Is din koi event nahi hai.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            )
        } else {
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(selectedEvents, key = { it.eventId.toString() + it.beginMillis }) { event ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                runCatching {
                                    val uri = ContentUris.withAppendedId(
                                        CalendarContract.Events.CONTENT_URI, event.eventId
                                    )
                                    context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                                }.onFailure {
                                    Toast.makeText(
                                        context,
                                        "Event kholne wali calendar app nahi mili.",
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                }
                            }
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height(36.dp)
                                .clip(CircleShape)
                                .background(IOS.Red)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(event.title.ifBlank { "(No title)" }, style = MaterialTheme.typography.bodyLarge)
                            val timeText = if (event.allDay) {
                                "All day"
                            } else {
                                val fmt = DateTimeFormatter.ofPattern("h:mm a", Locale.US)
                                val zone = ZoneId.systemDefault()
                                val start = Instant.ofEpochMilli(event.beginMillis).atZone(zone).format(fmt)
                                val end = Instant.ofEpochMilli(event.endMillis).atZone(zone).format(fmt)
                                "$start – $end"
                            }
                            Text(
                                listOf(timeText, event.location).filter { it.isNotBlank() }.joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    IOSRowDivider()
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }

    if (showAdd) {
        AddEventDialog(
            date = selectedDay,
            writeGranted = writeGranted,
            onRequestWrite = requestWrite,
            onDismiss = { showAdd = false },
            onSaved = {
                showAdd = false
                refreshKey++
            },
        )
    }
}

private fun eventDate(event: CalEvent): LocalDate =
    if (event.allDay) {
        Instant.ofEpochMilli(event.beginMillis).atZone(ZoneOffset.UTC).toLocalDate()
    } else {
        Instant.ofEpochMilli(event.beginMillis).atZone(ZoneId.systemDefault()).toLocalDate()
    }

private fun queryMonthEvents(context: android.content.Context, month: YearMonth): List<CalEvent> {
    val zone = ZoneId.systemDefault()
    val begin = month.atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
    val end = month.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
    val uriBuilder = CalendarContract.Instances.CONTENT_URI.buildUpon()
    ContentUris.appendId(uriBuilder, begin)
    ContentUris.appendId(uriBuilder, end)
    val projection = arrayOf(
        CalendarContract.Instances.EVENT_ID,
        CalendarContract.Instances.TITLE,
        CalendarContract.Instances.BEGIN,
        CalendarContract.Instances.END,
        CalendarContract.Instances.EVENT_LOCATION,
        CalendarContract.Instances.ALL_DAY,
    )
    val out = mutableListOf<CalEvent>()
    runCatching {
        context.contentResolver.query(
            uriBuilder.build(), projection, null, null,
            CalendarContract.Instances.BEGIN + " ASC",
        )?.use { cursor ->
            while (cursor.moveToNext()) {
                out.add(
                    CalEvent(
                        eventId = cursor.getLong(0),
                        title = cursor.getString(1) ?: "",
                        beginMillis = cursor.getLong(2),
                        endMillis = cursor.getLong(3),
                        location = cursor.getString(4) ?: "",
                        allDay = cursor.getInt(5) != 0,
                    )
                )
            }
        }
    }
    return out
}

@Composable
private fun AddEventDialog(
    date: LocalDate,
    writeGranted: Boolean,
    onRequestWrite: () -> Unit,
    onDismiss: () -> Unit,
    onSaved: () -> Unit,
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf("") }
    var startHour by remember { mutableIntStateOf(10) }
    var startMinute by remember { mutableIntStateOf(0) }
    var endHour by remember { mutableIntStateOf(11) }
    var endMinute by remember { mutableIntStateOf(0) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                "Event add karo\n" +
                    date.format(DateTimeFormatter.ofPattern("EEEE, d MMM yyyy", Locale.US))
            )
        },
        text = {
            Column {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Event ka naam") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
                TimeStepperRow(
                    label = "Start",
                    hour = startHour,
                    minute = startMinute,
                    onHour = { startHour = (startHour + it + 24) % 24 },
                    onMinute = { startMinute = (startMinute + it + 60) % 60 },
                )
                TimeStepperRow(
                    label = "End",
                    hour = endHour,
                    minute = endMinute,
                    onHour = { endHour = (endHour + it + 24) % 24 },
                    onMinute = { endMinute = (endMinute + it + 60) % 60 },
                )
                if (!writeGranted) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Event seedha save karne ke liye calendar likhne ki permission chahiye. " +
                            "Save dabane par pehle permission maangi jayegi; mana karne par " +
                            "phone ki calendar app khulegi jahan event bhar sakte ho.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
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
                    error = "Event ka naam likho."
                    return@TextButton
                }
                val zone = ZoneId.systemDefault()
                val startMillis = date.atTime(startHour, startMinute).atZone(zone).toInstant().toEpochMilli()
                var endMillis = date.atTime(endHour, endMinute).atZone(zone).toInstant().toEpochMilli()
                if (endMillis <= startMillis) endMillis = startMillis + 60 * 60 * 1000L

                if (!writeGranted) {
                    onRequestWrite()
                    // Permission dialog ke baad user dobara Save dabayega; tab tak
                    // fallback ke roop me system calendar insert kholne ka option
                    // neeche wale button se milta hai.
                    error = "Permission de di ho to dobara Save dabao."
                    return@TextButton
                }
                val calendarId = findWritableCalendarId(context)
                if (calendarId == null) {
                    // Koi calendar account nahi — system calendar app se bharwao.
                    openSystemInsert(context, title.trim(), startMillis, endMillis)
                    onDismiss()
                } else {
                    val values = ContentValues().apply {
                        put(CalendarContract.Events.DTSTART, startMillis)
                        put(CalendarContract.Events.DTEND, endMillis)
                        put(CalendarContract.Events.TITLE, title.trim())
                        put(CalendarContract.Events.CALENDAR_ID, calendarId)
                        put(CalendarContract.Events.EVENT_TIMEZONE, zone.id)
                    }
                    val inserted = runCatching {
                        context.contentResolver.insert(CalendarContract.Events.CONTENT_URI, values)
                    }.getOrNull()
                    if (inserted != null) {
                        Toast.makeText(context, "Event save ho gaya.", Toast.LENGTH_SHORT).show()
                        onSaved()
                    } else {
                        error = "Event save nahi hua. Neeche 'Calendar app me kholo' try karo."
                    }
                }
            }) { Text("Save", color = IOS.Red) }
        },
        dismissButton = {
            Row {
                TextButton(onClick = {
                    val zone = ZoneId.systemDefault()
                    val startMillis = date.atTime(startHour, startMinute).atZone(zone).toInstant().toEpochMilli()
                    var endMillis = date.atTime(endHour, endMinute).atZone(zone).toInstant().toEpochMilli()
                    if (endMillis <= startMillis) endMillis = startMillis + 60 * 60 * 1000L
                    openSystemInsert(context, title.trim(), startMillis, endMillis)
                    onDismiss()
                }) { Text("Calendar app me kholo") }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
    )
}

@Composable
private fun TimeStepperRow(
    label: String,
    hour: Int,
    minute: Int,
    onHour: (Int) -> Unit,
    onMinute: (Int) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, modifier = Modifier.width(52.dp), style = MaterialTheme.typography.bodyLarge)
        IconButton(onClick = { onHour(-1) }) {
            Icon(Icons.Filled.Remove, contentDescription = "$label hour kam")
        }
        Text(
            String.format(Locale.US, "%02d", hour),
            fontSize = 20.sp,
            fontWeight = FontWeight.SemiBold,
        )
        IconButton(onClick = { onHour(1) }) {
            Icon(Icons.Filled.Add, contentDescription = "$label hour zyada")
        }
        Text(":", fontSize = 20.sp)
        IconButton(onClick = { onMinute(-15) }) {
            Icon(Icons.Filled.Remove, contentDescription = "$label minute kam")
        }
        Text(
            String.format(Locale.US, "%02d", minute),
            fontSize = 20.sp,
            fontWeight = FontWeight.SemiBold,
        )
        IconButton(onClick = { onMinute(15) }) {
            Icon(Icons.Filled.Add, contentDescription = "$label minute zyada")
        }
    }
}

private fun findWritableCalendarId(context: android.content.Context): Long? {
    val projection = arrayOf(
        CalendarContract.Calendars._ID,
        CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL,
        CalendarContract.Calendars.VISIBLE,
    )
    var fallback: Long? = null
    runCatching {
        context.contentResolver.query(
            CalendarContract.Calendars.CONTENT_URI, projection, null, null, null,
        )?.use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getLong(0)
                val access = cursor.getInt(1)
                val visible = cursor.getInt(2) != 0
                // 500 = contributor, 600 = editor, 700 = owner
                if (access >= 500) {
                    if (visible) return id
                    if (fallback == null) fallback = id
                }
            }
        }
    }
    return fallback
}

private fun openSystemInsert(
    context: android.content.Context,
    title: String,
    startMillis: Long,
    endMillis: Long,
) {
    val intent = Intent(Intent.ACTION_INSERT).apply {
        data = CalendarContract.Events.CONTENT_URI
        putExtra(CalendarContract.Events.TITLE, title)
        putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMillis)
        putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMillis)
    }
    runCatching { context.startActivity(intent) }.onFailure {
        Toast.makeText(context, "Calendar app nahi mili.", Toast.LENGTH_SHORT).show()
    }
}
