package com.preetjani.iphonesystem.feature

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.preetjani.iphonesystem.Screen
import com.preetjani.iphonesystem.data.Prefs
import com.preetjani.iphonesystem.ui.IOS
import com.preetjani.iphonesystem.ui.IOSGroup
import com.preetjani.iphonesystem.ui.IOSHeader
import com.preetjani.iphonesystem.ui.IOSRow
import com.preetjani.iphonesystem.ui.IOSRowDivider
import com.preetjani.iphonesystem.ui.IOSEmptyState
import com.preetjani.iphonesystem.util.AlarmItem
import com.preetjani.iphonesystem.util.Alarms
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private data class CityItem(val name: String, val zoneId: String)

private val DefaultCities = listOf(
    CityItem("Delhi", "Asia/Kolkata"),
    CityItem("London", "Europe/London"),
    CityItem("New York", "America/New_York"),
    CityItem("Dubai", "Asia/Dubai"),
    CityItem("Tokyo", "Asia/Tokyo"),
    CityItem("Sydney", "Australia/Sydney"),
    CityItem("Paris", "Europe/Paris"),
    CityItem("Singapore", "Asia/Singapore"),
)

private val AddableCities = listOf(
    CityItem("Mumbai", "Asia/Kolkata"),
    CityItem("Karachi", "Asia/Karachi"),
    CityItem("Dhaka", "Asia/Dhaka"),
    CityItem("Kathmandu", "Asia/Kathmandu"),
    CityItem("Bangkok", "Asia/Bangkok"),
    CityItem("Hong Kong", "Asia/Hong_Kong"),
    CityItem("Shanghai", "Asia/Shanghai"),
    CityItem("Seoul", "Asia/Seoul"),
    CityItem("Moscow", "Europe/Moscow"),
    CityItem("Berlin", "Europe/Berlin"),
    CityItem("Rome", "Europe/Rome"),
    CityItem("Madrid", "Europe/Madrid"),
    CityItem("Toronto", "America/Toronto"),
    CityItem("Chicago", "America/Chicago"),
    CityItem("Los Angeles", "America/Los_Angeles"),
    CityItem("Mexico City", "America/Mexico_City"),
    CityItem("Sao Paulo", "America/Sao_Paulo"),
    CityItem("Cairo", "Africa/Cairo"),
    CityItem("Johannesburg", "Africa/Johannesburg"),
    CityItem("Auckland", "Pacific/Auckland"),
    CityItem("Perth", "Australia/Perth"),
    CityItem("Honolulu", "Pacific/Honolulu"),
)

private fun loadCities(context: Context): List<CityItem> {
    val raw = Prefs.getString(context, "world_clock_cities", "")
    if (raw.isEmpty()) {
        saveCities(context, DefaultCities)
        return DefaultCities
    }
    val arr = runCatching { JSONArray(raw) }.getOrElse { JSONArray() }
    val out = mutableListOf<CityItem>()
    for (i in 0 until arr.length()) {
        val o = arr.optJSONObject(i) ?: continue
        val zone = o.optString("zone")
        if (zone.isNotEmpty()) out.add(CityItem(o.optString("name", zone), zone))
    }
    return out
}

private fun saveCities(context: Context, cities: List<CityItem>) {
    val arr = JSONArray()
    cities.forEach { arr.put(JSONObject().apply { put("name", it.name); put("zone", it.zoneId) }) }
    Prefs.putJsonArray(context, "world_clock_cities", arr)
}

private enum class ClockTab(val label: String, val icon: ImageVector) {
    WORLD("World Clock", Icons.Filled.Public),
    ALARMS("Alarms", Icons.Filled.Alarm),
    STOPWATCH("Stopwatch", Icons.Filled.Timer),
    TIMER("Timer", Icons.Filled.HourglassEmpty),
}

@Composable
fun ClockScreen(onNavigate: (Screen) -> Unit, onBack: () -> Unit) {
    var tab by remember { mutableStateOf(ClockTab.WORLD) }
    var addCitySignal by remember { mutableIntStateOf(0) }
    var addAlarmSignal by remember { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        IOSHeader(
            title = tab.label,
            onBack = onBack,
            trailing = {
                if (tab == ClockTab.WORLD || tab == ClockTab.ALARMS) {
                    IconButton(onClick = {
                        if (tab == ClockTab.WORLD) addCitySignal++ else addAlarmSignal++
                    }) {
                        Icon(Icons.Filled.Add, contentDescription = "Add", tint = IOS.Orange)
                    }
                }
            },
        )
        Box(modifier = Modifier.weight(1f)) {
            when (tab) {
                ClockTab.WORLD -> WorldClockTab(addCitySignal)
                ClockTab.ALARMS -> AlarmsTab(addAlarmSignal)
                ClockTab.STOPWATCH -> StopwatchTab()
                ClockTab.TIMER -> TimerTab()
            }
        }
        NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
            ClockTab.entries.forEach { t ->
                NavigationBarItem(
                    selected = tab == t,
                    onClick = { tab = t },
                    icon = { Icon(t.icon, contentDescription = t.label) },
                    label = { Text(t.label, fontSize = 11.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = IOS.Orange,
                        selectedTextColor = IOS.Orange,
                        unselectedIconColor = IOS.Gray,
                        unselectedTextColor = IOS.Gray,
                        indicatorColor = Color.Transparent,
                    ),
                )
            }
        }
    }
}

// ---------------- World Clock ----------------

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WorldClockTab(addSignal: Int) {
    val context = LocalContext.current
    var cities by remember { mutableStateOf(loadCities(context)) }
    var showAdd by remember { mutableStateOf(false) }
    var deleteCandidate by remember { mutableStateOf<CityItem?>(null) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1000)
        }
    }
    LaunchedEffect(addSignal) { if (addSignal > 0) showAdd = true }

    if (cities.isEmpty()) {
        IOSEmptyState(
            title = "Koi city nahi",
            message = "Upar + dabakar city add karo. Time asli time zone se aayega.",
        )
    } else {
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(cities, key = { it.zoneId + it.name }) { city ->
                val zone = runCatching { ZoneId.of(city.zoneId) }.getOrNull()
                if (zone != null) {
                    val instant = Instant.ofEpochMilli(nowMillis)
                    val there = ZonedDateTime.ofInstant(instant, zone)
                    val localZone = ZoneId.systemDefault()
                    val here = ZonedDateTime.ofInstant(instant, localZone)
                    val dayLabel = when {
                        there.toLocalDate() == here.toLocalDate() -> "Today"
                        there.toLocalDate().isBefore(here.toLocalDate()) -> "Yesterday"
                        else -> "Tomorrow"
                    }
                    val diffSec = zone.rules.getOffset(instant).totalSeconds -
                        localZone.rules.getOffset(instant).totalSeconds
                    val diffLabel = formatHourDiff(diffSec)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .combinedClickable(
                                onClick = {},
                                onLongClick = { deleteCandidate = city },
                            )
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "$dayLabel, $diffLabel",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(city.name, style = MaterialTheme.typography.titleLarge)
                        }
                        Text(
                            there.format(DateTimeFormatter.ofPattern("h:mm", Locale.US)),
                            fontSize = 40.sp,
                            fontWeight = FontWeight.Light,
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            there.format(DateTimeFormatter.ofPattern("a", Locale.US)),
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(top = 14.dp),
                        )
                    }
                    IOSRowDivider()
                }
            }
            item {
                Text(
                    "City hatane ke liye us par der tak dabao (long-press).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(20.dp),
                )
            }
        }
    }

    if (showAdd) {
        val available = AddableCities.filter { c -> cities.none { it.name == c.name } }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("City add karo") },
            text = {
                Column(modifier = Modifier.height(360.dp).verticalScroll(rememberScrollState())) {
                    if (available.isEmpty()) {
                        Text("Saari cities pehle se add hain.")
                    }
                    available.forEach { city ->
                        TextButton(
                            onClick = {
                                cities = cities + city
                                saveCities(context, cities)
                                showAdd = false
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(city.name, modifier = Modifier.fillMaxWidth(), color = IOS.Orange)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } },
        )
    }

    deleteCandidate?.let { city ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("${city.name} hatayein?") },
            text = { Text("Ye city World Clock list se hat jayegi.") },
            confirmButton = {
                TextButton(onClick = {
                    cities = cities.filterNot { it == city }
                    saveCities(context, cities)
                    deleteCandidate = null
                }) { Text("Delete", color = IOS.Red) }
            },
            dismissButton = { TextButton(onClick = { deleteCandidate = null }) { Text("Cancel") } },
        )
    }
}

private fun formatHourDiff(diffSec: Int): String {
    if (diffSec == 0) return "same time"
    val sign = if (diffSec > 0) "+" else "-"
    val abs = kotlin.math.abs(diffSec)
    val h = abs / 3600
    val m = (abs % 3600) / 60
    return if (m == 0) "$sign${h}HRS" else "$sign${h}H ${m}M"
}

// ---------------- Alarms ----------------

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun AlarmsTab(addSignal: Int) {
    val context = LocalContext.current
    var alarms by remember { mutableStateOf(Alarms.loadAlarms(context)) }
    var showAdd by remember { mutableStateOf(false) }
    var deleteCandidate by remember { mutableStateOf<AlarmItem?>(null) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(15000)
        }
    }
    LaunchedEffect(addSignal) { if (addSignal > 0) showAdd = true }

    val exactMissing = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        !(context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).canScheduleExactAlarms()

    LazyColumn(modifier = Modifier.fillMaxSize()) {
        if (exactMissing) {
            item {
                IOSGroup(header = "Permission") {
                    IOSRow(
                        title = "Exact alarm permission do",
                        subtitle = "Bina iske alarm thoda late baj sakta hai. Tap karke Settings me allow karo.",
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(
                                        Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                        Uri.parse("package:" + context.packageName),
                                    )
                                )
                            }
                        },
                    )
                }
                Spacer(Modifier.height(8.dp))
            }
        }
        if (alarms.isEmpty()) {
            item {
                IOSEmptyState(
                    title = "Koi alarm nahi",
                    message = "Upar + dabakar alarm lagao. Alarm band app me bhi bajega.",
                )
            }
        }
        items(alarms, key = { it.id }) { alarm ->
            val ringsIn = if (alarm.enabled) {
                val diff = Alarms.nextTriggerMillis(alarm.hour, alarm.minute) - nowMillis
                val totalMin = (diff / 60000).toInt()
                "rings in ${totalMin / 60}h ${totalMin % 60}m"
            } else null
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(onClick = {}, onLongClick = { deleteCandidate = alarm })
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        formatAlarmTime(alarm.hour, alarm.minute),
                        fontSize = 40.sp,
                        fontWeight = FontWeight.Light,
                        color = if (alarm.enabled) MaterialTheme.colorScheme.onBackground else IOS.Gray,
                    )
                    Text(
                        listOfNotNull(alarm.label.ifBlank { "Alarm" }, ringsIn).joinToString(" · "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (alarm.enabled) MaterialTheme.colorScheme.onSurfaceVariant else IOS.Gray,
                    )
                }
                IconButton(onClick = { deleteCandidate = alarm }) {
                    Icon(Icons.Filled.Delete, contentDescription = "Delete alarm", tint = IOS.Red)
                }
                Switch(
                    checked = alarm.enabled,
                    onCheckedChange = { on ->
                        alarms = alarms.map { if (it.id == alarm.id) it.copy(enabled = on) else it }
                        Alarms.saveAlarms(context, alarms)
                    },
                    colors = SwitchDefaults.colors(
                        checkedTrackColor = IOS.Green,
                        checkedThumbColor = Color.White,
                        uncheckedTrackColor = IOS.Gray5,
                        uncheckedThumbColor = Color.White,
                        uncheckedBorderColor = Color.Transparent,
                    ),
                )
            }
            IOSRowDivider()
        }
    }

    if (showAdd) {
        val timeState = rememberTimePickerState(initialHour = 7, initialMinute = 0, is24Hour = false)
        var label by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Alarm lagao") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    TimePicker(state = timeState)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = label,
                        onValueChange = { label = it },
                        label = { Text("Label (jaise: Subah uthna)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val newId = (alarms.maxOfOrNull { it.id } ?: 0) + 1
                    alarms = (alarms + AlarmItem(
                        id = newId,
                        hour = timeState.hour,
                        minute = timeState.minute,
                        label = label.trim().ifBlank { "Alarm" },
                        enabled = true,
                    )).sortedWith(compareBy({ it.hour }, { it.minute }))
                    Alarms.saveAlarms(context, alarms)
                    showAdd = false
                }) { Text("Save", color = IOS.Orange) }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } },
        )
    }

    deleteCandidate?.let { alarm ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Alarm delete karein?") },
            text = { Text("${formatAlarmTime(alarm.hour, alarm.minute)} — ${alarm.label}") },
            confirmButton = {
                TextButton(onClick = {
                    Alarms.cancelAlarm(context, alarm.id)
                    alarms = alarms.filterNot { it.id == alarm.id }
                    Alarms.saveAlarms(context, alarms)
                    deleteCandidate = null
                }) { Text("Delete", color = IOS.Red) }
            },
            dismissButton = { TextButton(onClick = { deleteCandidate = null }) { Text("Cancel") } },
        )
    }
}

private fun formatAlarmTime(hour: Int, minute: Int): String {
    val h12 = when {
        hour == 0 -> 12
        hour > 12 -> hour - 12
        else -> hour
    }
    val ampm = if (hour < 12) "AM" else "PM"
    return String.format(Locale.US, "%d:%02d %s", h12, minute, ampm)
}

// ---------------- Stopwatch ----------------

private data class LapItem(val number: Int, val lapMillis: Long, val totalMillis: Long)

@Composable
private fun StopwatchTab() {
    var running by remember { mutableStateOf(false) }
    var accumulated by remember { mutableLongStateOf(0L) }
    var startedAt by remember { mutableLongStateOf(0L) }
    var displayMillis by remember { mutableLongStateOf(0L) }
    val laps = remember { mutableStateListOf<LapItem>() }

    LaunchedEffect(running) {
        while (running) {
            displayMillis = accumulated + (SystemClock.elapsedRealtime() - startedAt)
            delay(30)
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(32.dp))
        Text(
            formatStopwatch(displayMillis),
            fontSize = 64.sp,
            fontWeight = FontWeight.Light,
        )
        Spacer(Modifier.height(32.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Lap / Reset
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .combinedClickableSafe {
                        if (running) {
                            val total = accumulated + (SystemClock.elapsedRealtime() - startedAt)
                            val prevTotal = laps.firstOrNull()?.totalMillis ?: 0L
                            laps.add(0, LapItem(laps.size + 1, total - prevTotal, total))
                        } else {
                            accumulated = 0L
                            displayMillis = 0L
                            laps.clear()
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        if (running) Icons.Filled.Flag else Icons.Filled.Refresh,
                        contentDescription = if (running) "Lap" else "Reset",
                    )
                    Text(if (running) "Lap" else "Reset", style = MaterialTheme.typography.bodySmall)
                }
            }
            // Start / Stop
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(CircleShape)
                    .background(if (running) IOS.Red.copy(alpha = 0.18f) else IOS.Green.copy(alpha = 0.18f))
                    .combinedClickableSafe {
                        if (running) {
                            accumulated += SystemClock.elapsedRealtime() - startedAt
                            displayMillis = accumulated
                            running = false
                        } else {
                            startedAt = SystemClock.elapsedRealtime()
                            running = true
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        if (running) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                        contentDescription = if (running) "Stop" else "Start",
                        tint = if (running) IOS.Red else IOS.Green,
                    )
                    Text(
                        if (running) "Stop" else "Start",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (running) IOS.Red else IOS.Green,
                    )
                }
            }
        }
        Spacer(Modifier.height(24.dp))
        LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f)) {
            items(laps, key = { it.number }) { lap ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Lap ${lap.number}", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    Text(
                        formatStopwatch(lap.lapMillis),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(16.dp))
                    Text(formatStopwatch(lap.totalMillis), style = MaterialTheme.typography.bodyLarge)
                }
                IOSRowDivider()
            }
        }
    }
}

private fun formatStopwatch(millis: Long): String {
    val totalSec = millis / 1000
    val centis = (millis % 1000) / 10
    val h = totalSec / 3600
    val m = (totalSec % 3600) / 60
    val s = totalSec % 60
    return if (h > 0) {
        String.format(Locale.US, "%d:%02d:%02d.%02d", h, m, s, centis)
    } else {
        String.format(Locale.US, "%02d:%02d.%02d", m, s, centis)
    }
}

// ---------------- Timer ----------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimerTab() {
    val context = LocalContext.current
    var pickedMinutes by remember { mutableIntStateOf(5) }
    var pickedSeconds by remember { mutableIntStateOf(0) }
    var totalMillis by remember { mutableLongStateOf(0L) }
    var remainingMillis by remember { mutableLongStateOf(0L) }
    var running by remember { mutableStateOf(false) }
    var endAtElapsed by remember { mutableLongStateOf(0L) }
    var ringing by remember { mutableStateOf(false) }
    var ringtone by remember { mutableStateOf<Ringtone?>(null) }

    fun stopRinging() {
        ringtone?.stop()
        ringtone = null
        (context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator)?.cancel()
        ringing = false
    }

    DisposableEffect(Unit) {
        onDispose {
            ringtone?.stop()
            (context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator)?.cancel()
        }
    }

    LaunchedEffect(running) {
        while (running) {
            val left = endAtElapsed - SystemClock.elapsedRealtime()
            if (left <= 0) {
                remainingMillis = 0L
                running = false
                ringing = true
                val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                ringtone = uri?.let { RingtoneManager.getRingtone(context, it) }
                ringtone?.play()
                val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                vibrator?.vibrate(
                    VibrationEffect.createWaveform(longArrayOf(0, 500, 300, 500, 300), 0)
                )
                break
            }
            remainingMillis = left
            delay(100)
        }
    }

    val started = totalMillis > 0 && (running || remainingMillis > 0 || ringing)
    val progress = if (totalMillis > 0) remainingMillis.toFloat() / totalMillis.toFloat() else 1f

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(260.dp)) {
            Canvas(modifier = Modifier.size(260.dp)) {
                val stroke = 10.dp.toPx()
                drawArc(
                    color = Color.Gray.copy(alpha = 0.25f),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
                drawArc(
                    color = IOS.Orange,
                    startAngle = -90f,
                    sweepAngle = 360f * progress.coerceIn(0f, 1f),
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            }
            Text(
                if (started) formatTimer(remainingMillis)
                else formatTimer((pickedMinutes * 60L + pickedSeconds) * 1000L),
                fontSize = 52.sp,
                fontWeight = FontWeight.Light,
            )
        }
        Spacer(Modifier.height(20.dp))

        if (ringing) {
            Text("Timer khatam!", style = MaterialTheme.typography.titleLarge, color = IOS.Orange)
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = {
                    stopRinging()
                    totalMillis = 0L
                    remainingMillis = 0L
                },
                colors = ButtonDefaults.buttonColors(containerColor = IOS.Red),
                shape = RoundedCornerShape(24.dp),
            ) { Text("Band karo", fontSize = 17.sp) }
        } else if (!started) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(1, 5, 10, 15, 30, 60).forEach { min ->
                    FilterChip(
                        selected = pickedMinutes == min && pickedSeconds == 0,
                        onClick = { pickedMinutes = min; pickedSeconds = 0 },
                        label = { Text("$min min") },
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Text("Minutes: $pickedMinutes", style = MaterialTheme.typography.bodyLarge)
            Slider(
                value = pickedMinutes.toFloat(),
                onValueChange = { pickedMinutes = it.toInt() },
                valueRange = 0f..120f,
                steps = 119,
            )
            Text("Seconds: $pickedSeconds", style = MaterialTheme.typography.bodyLarge)
            Slider(
                value = pickedSeconds.toFloat(),
                onValueChange = { pickedSeconds = it.toInt() },
                valueRange = 0f..59f,
                steps = 58,
            )
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = {
                    totalMillis = (pickedMinutes * 60L + pickedSeconds) * 1000L
                    if (totalMillis > 0) {
                        remainingMillis = totalMillis
                        endAtElapsed = SystemClock.elapsedRealtime() + totalMillis
                        running = true
                    }
                },
                enabled = pickedMinutes > 0 || pickedSeconds > 0,
                colors = ButtonDefaults.buttonColors(containerColor = IOS.Green),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Start", fontSize = 17.sp)
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                Button(
                    onClick = {
                        running = false
                        totalMillis = 0L
                        remainingMillis = 0L
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = IOS.Gray),
                    shape = RoundedCornerShape(24.dp),
                ) { Text("Cancel", fontSize = 17.sp) }
                Button(
                    onClick = {
                        if (running) {
                            remainingMillis = (endAtElapsed - SystemClock.elapsedRealtime()).coerceAtLeast(0)
                            running = false
                        } else {
                            endAtElapsed = SystemClock.elapsedRealtime() + remainingMillis
                            running = true
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (running) IOS.Orange else IOS.Green
                    ),
                    shape = RoundedCornerShape(24.dp),
                ) {
                    Icon(
                        if (running) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = null,
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (running) "Pause" else "Resume", fontSize = 17.sp)
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        Text(
            "Note: Timer app khula rehne par bajega. App band karne par timer ruk jayega — " +
                "band app me bajne ke liye Alarms use karo.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun formatTimer(millis: Long): String {
    val totalSec = (millis + 999) / 1000
    val h = totalSec / 3600
    val m = (totalSec % 3600) / 60
    val s = totalSec % 60
    return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s)
    else String.format(Locale.US, "%02d:%02d", m, s)
}

/** Plain clickable without ripple-heavy combinedClickable opt-in spread. */
@OptIn(ExperimentalFoundationApi::class)
private fun Modifier.combinedClickableSafe(onClick: () -> Unit): Modifier =
    this.combinedClickable(onClick = onClick, onLongClick = null)
