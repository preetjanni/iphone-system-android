package com.preetjani.iphonesystem.feature

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.CallLog
import android.provider.ContactsContract
import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallMissed
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.filled.Backspace
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.preetjani.iphonesystem.Screen
import com.preetjani.iphonesystem.ui.IOS
import com.preetjani.iphonesystem.ui.IOSHeader
import com.preetjani.iphonesystem.ui.IOSEmptyState
import com.preetjani.iphonesystem.util.hasPermission
import com.preetjani.iphonesystem.util.rememberPermissionState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class PhoneContact(
    val contactId: Long,
    val name: String,
    val number: String,
    val starred: Boolean,
)

private data class RecentCall(
    val number: String,
    val name: String,
    val type: Int,
    val dateMillis: Long,
    val durationSeconds: Long,
)

/** Real call: direct ACTION_CALL only when CALL_PHONE is granted,
 *  otherwise the system dialer opens pre-filled (ACTION_DIAL). */
private fun placeCall(context: Context, rawNumber: String) {
    val number = rawNumber.trim()
    if (number.isEmpty()) {
        Toast.makeText(context, "Pehle number likho", Toast.LENGTH_SHORT).show()
        return
    }
    val uri = Uri.parse("tel:" + number.replace("#", "%23"))
    val action = if (hasPermission(context, Manifest.permission.CALL_PHONE)) {
        Intent.ACTION_CALL
    } else {
        Intent.ACTION_DIAL
    }
    runCatching {
        context.startActivity(Intent(action, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }.onFailure {
        // Direct call blocked for some reason: fall back to the dialer.
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_DIAL, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }
}

private fun loadContacts(context: Context): List<PhoneContact> {
    val projection = arrayOf(
        ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
        ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
        ContactsContract.CommonDataKinds.Phone.NUMBER,
        ContactsContract.CommonDataKinds.Phone.STARRED,
    )
    val out = mutableListOf<PhoneContact>()
    runCatching {
        context.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            projection,
            null,
            null,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC",
        )?.use { cursor ->
            val idIdx = cursor.getColumnIndex(projection[0])
            val nameIdx = cursor.getColumnIndex(projection[1])
            val numberIdx = cursor.getColumnIndex(projection[2])
            val starredIdx = cursor.getColumnIndex(projection[3])
            while (cursor.moveToNext()) {
                val number = if (numberIdx >= 0) cursor.getString(numberIdx)?.trim().orEmpty() else ""
                if (number.isEmpty()) continue
                val name = if (nameIdx >= 0) cursor.getString(nameIdx)?.trim().orEmpty() else ""
                out.add(
                    PhoneContact(
                        contactId = if (idIdx >= 0) cursor.getLong(idIdx) else -1L,
                        name = name.ifEmpty { number },
                        number = number,
                        starred = starredIdx >= 0 && cursor.getInt(starredIdx) != 0,
                    )
                )
            }
        }
    }
    // Same person can appear once per SIM/account: dedupe by name+number digits.
    return out
        .distinctBy { it.name.lowercase() + "|" + it.number.filter { c -> c.isDigit() } }
        .sortedBy { it.name.lowercase() }
}

private fun loadRecents(context: Context): List<RecentCall> {
    val projection = arrayOf(
        CallLog.Calls.NUMBER,
        CallLog.Calls.CACHED_NAME,
        CallLog.Calls.TYPE,
        CallLog.Calls.DATE,
        CallLog.Calls.DURATION,
    )
    val out = mutableListOf<RecentCall>()
    runCatching {
        context.contentResolver.query(
            CallLog.Calls.CONTENT_URI,
            projection,
            null,
            null,
            CallLog.Calls.DATE + " DESC",
        )?.use { cursor ->
            val numberIdx = cursor.getColumnIndex(projection[0])
            val nameIdx = cursor.getColumnIndex(projection[1])
            val typeIdx = cursor.getColumnIndex(projection[2])
            val dateIdx = cursor.getColumnIndex(projection[3])
            val durationIdx = cursor.getColumnIndex(projection[4])
            while (cursor.moveToNext() && out.size < 300) {
                val number = if (numberIdx >= 0) cursor.getString(numberIdx)?.trim().orEmpty() else ""
                if (number.isEmpty()) continue
                out.add(
                    RecentCall(
                        number = number,
                        name = if (nameIdx >= 0) cursor.getString(nameIdx)?.trim().orEmpty() else "",
                        type = if (typeIdx >= 0) cursor.getInt(typeIdx) else CallLog.Calls.INCOMING_TYPE,
                        dateMillis = if (dateIdx >= 0) cursor.getLong(dateIdx) else 0L,
                        durationSeconds = if (durationIdx >= 0) cursor.getLong(durationIdx) else 0L,
                    )
                )
            }
        }
    }
    return out
}

@Composable
fun PhoneScreen(onNavigate: (Screen) -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    var tab by remember { mutableIntStateOf(3) } // start on Keypad, like iPhone
    val titles = listOf("Favorites", "Recents", "Contacts", "Keypad")

    val (contactsGranted, requestContacts) =
        rememberPermissionState(Manifest.permission.READ_CONTACTS)
    val (callLogGranted, requestCallLog) =
        rememberPermissionState(Manifest.permission.READ_CALL_LOG)

    var contacts by remember { mutableStateOf<List<PhoneContact>>(emptyList()) }
    var contactsLoading by remember { mutableStateOf(false) }
    var recents by remember { mutableStateOf<List<RecentCall>>(emptyList()) }
    var recentsLoading by remember { mutableStateOf(false) }

    LaunchedEffect(contactsGranted) {
        if (contactsGranted) {
            contactsLoading = true
            contacts = withContext(Dispatchers.IO) { loadContacts(context) }
            contactsLoading = false
        }
    }
    LaunchedEffect(callLogGranted) {
        if (callLogGranted) {
            recentsLoading = true
            recents = withContext(Dispatchers.IO) { loadRecents(context) }
            recentsLoading = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
    ) {
        IOSHeader(title = titles[tab], onBack = onBack)

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (tab) {
                0 -> FavoritesTab(
                    granted = contactsGranted,
                    loading = contactsLoading,
                    favorites = contacts.filter { it.starred },
                    onAllow = requestContacts,
                    onCall = { placeCall(context, it) },
                    onOpenContact = { openContact(context, it) },
                )
                1 -> RecentsTab(
                    granted = callLogGranted,
                    loading = recentsLoading,
                    recents = recents,
                    onAllow = requestCallLog,
                    onCall = { placeCall(context, it) },
                )
                2 -> ContactsTab(
                    granted = contactsGranted,
                    loading = contactsLoading,
                    contacts = contacts,
                    onAllow = requestContacts,
                    onCall = { placeCall(context, it) },
                    onOpenContact = { openContact(context, it) },
                )
                else -> KeypadTab(onCall = { placeCall(context, it) })
            }
        }

        NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface,
            modifier = Modifier.navigationBarsPadding(),
        ) {
            val items = listOf(
                Icons.Filled.Star to "Favorites",
                Icons.Filled.History to "Recents",
                Icons.Filled.Contacts to "Contacts",
                Icons.Filled.Dialpad to "Keypad",
            )
            items.forEachIndexed { index, (icon, label) ->
                NavigationBarItem(
                    selected = tab == index,
                    onClick = { tab = index },
                    icon = { Icon(icon, contentDescription = label) },
                    label = { Text(label, fontSize = 11.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = IOS.Blue,
                        selectedTextColor = IOS.Blue,
                        unselectedIconColor = IOS.Gray,
                        unselectedTextColor = IOS.Gray,
                        indicatorColor = Color.Transparent,
                    ),
                )
            }
        }
    }
}

private fun openContact(context: Context, contact: PhoneContact) {
    if (contact.contactId < 0) return
    val uri = Uri.withAppendedPath(
        ContactsContract.Contacts.CONTENT_URI,
        contact.contactId.toString(),
    )
    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }.onFailure {
        Toast.makeText(context, "Contact khul nahi paya", Toast.LENGTH_SHORT).show()
    }
}

@Composable
private fun PermissionNeeded(title: String, message: String, onAllow: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        IOSEmptyState(title = title, message = message)
        Button(onClick = onAllow) { Text("Allow") }
    }
}

@Composable
private fun LoadingBox() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = IOS.Blue)
    }
}

private val avatarColors = listOf(
    IOS.Blue, IOS.Green, IOS.Orange, IOS.Purple,
    IOS.Pink, IOS.Teal, IOS.Indigo, Color(0xFF8E6E53),
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ContactRow(
    contact: PhoneContact,
    onCall: (String) -> Unit,
    onOpenContact: (PhoneContact) -> Unit,
) {
    val initials = contact.name.split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }
        .ifEmpty { "#" }
    val color = avatarColors[
        ((contact.name.hashCode() % avatarColors.size) + avatarColors.size) % avatarColors.size
    ]
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .combinedClickable(
                onClick = { onCall(contact.number) },
                onLongClick = { onOpenContact(contact) },
            )
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(42.dp).clip(CircleShape).background(color),
            contentAlignment = Alignment.Center,
        ) {
            Text(initials, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                contact.name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                contact.number,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (contact.starred) {
            Icon(Icons.Filled.Star, contentDescription = "Favourite", tint = IOS.Yellow)
        }
    }
}

@Composable
private fun FavoritesTab(
    granted: Boolean,
    loading: Boolean,
    favorites: List<PhoneContact>,
    onAllow: () -> Unit,
    onCall: (String) -> Unit,
    onOpenContact: (PhoneContact) -> Unit,
) {
    when {
        !granted -> PermissionNeeded(
            title = "Contacts permission chahiye",
            message = "Favourite contacts dikhane ke liye Contacts permission do. " +
                "Bina permission ke kuch nahi dikhega.",
            onAllow = onAllow,
        )
        loading -> LoadingBox()
        favorites.isEmpty() -> IOSEmptyState(
            title = "No Favorites",
            message = "Koi favourite nahi hai. Contacts app me star karo.",
        )
        else -> LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(favorites, key = { it.contactId.toString() + it.number }) { contact ->
                ContactRow(contact, onCall, onOpenContact)
                HorizontalDivider(
                    modifier = Modifier.padding(start = 70.dp),
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ContactsTab(
    granted: Boolean,
    loading: Boolean,
    contacts: List<PhoneContact>,
    onAllow: () -> Unit,
    onCall: (String) -> Unit,
    onOpenContact: (PhoneContact) -> Unit,
) {
    if (!granted) {
        PermissionNeeded(
            title = "Contacts permission chahiye",
            message = "Asli contacts dikhane ke liye Contacts permission do. " +
                "Bina permission ke list khaali rahegi.",
            onAllow = onAllow,
        )
        return
    }
    var query by remember { mutableStateOf("") }
    val filtered = remember(contacts, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) contacts
        else contacts.filter {
            it.name.lowercase().contains(q) || it.number.replace(" ", "").contains(q.replace(" ", ""))
        }
    }
    val grouped = remember(filtered) {
        filtered.groupBy { contact ->
            val first = contact.name.firstOrNull()?.uppercaseChar()
            if (first != null && first.isLetter()) first.toString() else "#"
        }.toSortedMap()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = IOS.Gray) },
            trailingIcon = if (query.isNotEmpty()) {
                {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Filled.Close, contentDescription = "Clear search", tint = IOS.Gray)
                    }
                }
            } else null,
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        )
        when {
            loading -> LoadingBox()
            contacts.isEmpty() -> IOSEmptyState(
                title = "No Contacts",
                message = "Phone me koi contact nahi mila. Pehle Contacts app me contact banao.",
            )
            filtered.isEmpty() -> IOSEmptyState(
                title = "No Results",
                message = "\"$query\" ke liye koi contact nahi mila.",
            )
            else -> LazyColumn(modifier = Modifier.fillMaxSize()) {
                grouped.forEach { (letter, group) ->
                    stickyHeader(key = "header-$letter") {
                        Text(
                            letter,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.background)
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                        )
                    }
                    items(group, key = { it.contactId.toString() + it.number }) { contact ->
                        ContactRow(contact, onCall, onOpenContact)
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 70.dp),
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentsTab(
    granted: Boolean,
    loading: Boolean,
    recents: List<RecentCall>,
    onAllow: () -> Unit,
    onCall: (String) -> Unit,
) {
    when {
        !granted -> PermissionNeeded(
            title = "Call log permission chahiye",
            message = "Recent calls dikhane ke liye Call Log permission do. " +
                "Bina permission ke kuch nahi dikhega.",
            onAllow = onAllow,
        )
        loading -> LoadingBox()
        recents.isEmpty() -> IOSEmptyState(
            title = "No Recents",
            message = "Abhi tak koi call nahi hui, isliye list khaali hai.",
        )
        else -> {
            val dateFormat = remember { SimpleDateFormat("d MMM, h:mm a", Locale.getDefault()) }
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(recents, key = { it.dateMillis.toString() + it.number }) { call ->
                    val missed = call.type == CallLog.Calls.MISSED_TYPE ||
                        call.type == CallLog.Calls.REJECTED_TYPE ||
                        call.type == CallLog.Calls.BLOCKED_TYPE
                    val typeLabel = when (call.type) {
                        CallLog.Calls.INCOMING_TYPE -> "Incoming"
                        CallLog.Calls.OUTGOING_TYPE -> "Outgoing"
                        CallLog.Calls.MISSED_TYPE -> "Missed"
                        CallLog.Calls.REJECTED_TYPE -> "Rejected"
                        CallLog.Calls.BLOCKED_TYPE -> "Blocked"
                        else -> "Call"
                    }
                    val typeIcon = when (call.type) {
                        CallLog.Calls.OUTGOING_TYPE -> Icons.AutoMirrored.Filled.CallMade
                        CallLog.Calls.MISSED_TYPE,
                        CallLog.Calls.REJECTED_TYPE,
                        CallLog.Calls.BLOCKED_TYPE -> Icons.AutoMirrored.Filled.CallMissed
                        else -> Icons.AutoMirrored.Filled.CallReceived
                    }
                    val durationText = if (call.durationSeconds > 0) {
                        val m = call.durationSeconds / 60
                        val s = call.durationSeconds % 60
                        if (m > 0) " • ${m}m ${s}s" else " • ${s}s"
                    } else ""
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surface)
                            .combinedClickableRow { onCall(call.number) }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            typeIcon,
                            contentDescription = typeLabel,
                            tint = if (missed) IOS.Red else IOS.Gray,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                call.name.ifEmpty { call.number },
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = if (missed) IOS.Red
                                else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                "$typeLabel • ${call.number}$durationText",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            dateFormat.format(Date(call.dateMillis)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 48.dp),
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                    )
                }
            }
        }
    }
}

/** Simple tap handler kept separate so Recents rows stay compile-safe. */
private fun Modifier.combinedClickableRow(onClick: () -> Unit): Modifier =
    this.then(
        Modifier.combinedClickableCompat(onClick)
    )

@OptIn(ExperimentalFoundationApi::class)
private fun Modifier.combinedClickableCompat(onClick: () -> Unit): Modifier =
    this.combinedClickable(onClick = onClick, onLongClick = null)

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun KeypadTab(onCall: (String) -> Unit) {
    var number by remember { mutableStateOf("") }
    val keys = listOf(
        Triple("1", "", "1"), Triple("2", "ABC", "2"), Triple("3", "DEF", "3"),
        Triple("4", "GHI", "4"), Triple("5", "JKL", "5"), Triple("6", "MNO", "6"),
        Triple("7", "PQRS", "7"), Triple("8", "TUV", "8"), Triple("9", "WXYZ", "9"),
        Triple("*", "", "*"), Triple("0", "+", "0"), Triple("#", "", "#"),
    )
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(16.dp))
        Text(
            text = number.ifEmpty { " " },
            fontSize = if (number.length > 14) 28.sp else 40.sp,
            fontWeight = FontWeight.Light,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth().height(56.dp),
        )
        Spacer(Modifier.height(12.dp))
        keys.chunked(3).forEach { rowKeys ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                rowKeys.forEach { (label, letters, value) ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(6.dp)
                            .aspectRatio(1f)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .combinedClickable(
                                onClick = { if (number.length < 20) number += value },
                                onLongClick = {
                                    // iPhone behaviour: long-press 0 gives +.
                                    if (value == "0" && number.length < 20) number += "+"
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(label, fontSize = 30.sp, fontWeight = FontWeight.Light)
                            if (letters.isNotEmpty()) {
                                Text(
                                    letters,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Spacer(Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(6.dp)
                    .aspectRatio(1f)
                    .clip(CircleShape)
                    .background(IOS.Green)
                    .combinedClickable(onClick = { onCall(number) }, onLongClick = null),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Filled.Call,
                    contentDescription = "Call",
                    tint = Color.White,
                    modifier = Modifier.size(34.dp),
                )
            }
            Box(
                modifier = Modifier.weight(1f).padding(6.dp).aspectRatio(1f),
                contentAlignment = Alignment.Center,
            ) {
                if (number.isNotEmpty()) {
                    Icon(
                        Icons.Filled.Backspace,
                        contentDescription = "Delete digit (long-press clears all)",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .size(34.dp)
                            .combinedClickable(
                                onClick = { number = number.dropLast(1) },
                                onLongClick = { number = "" },
                            ),
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}
