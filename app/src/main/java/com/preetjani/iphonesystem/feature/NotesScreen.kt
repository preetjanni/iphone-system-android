package com.preetjani.iphonesystem.feature

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.preetjani.iphonesystem.Screen
import com.preetjani.iphonesystem.data.Prefs
import com.preetjani.iphonesystem.ui.IOS
import com.preetjani.iphonesystem.ui.IOSHeader
import com.preetjani.iphonesystem.ui.IOSRowDivider
import com.preetjani.iphonesystem.ui.IOSEmptyState
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class NoteItem(
    val id: Long,
    val title: String,
    val body: String,
    val updated: Long,
)

private fun loadNotes(context: android.content.Context): List<NoteItem> {
    val arr = Prefs.getJsonArray(context, "notes")
    val out = mutableListOf<NoteItem>()
    for (i in 0 until arr.length()) {
        val o = arr.optJSONObject(i) ?: continue
        out.add(
            NoteItem(
                id = o.optLong("id"),
                title = o.optString("title"),
                body = o.optString("body"),
                updated = o.optLong("updated"),
            )
        )
    }
    return out.sortedByDescending { it.updated }
}

private fun saveNotes(context: android.content.Context, notes: List<NoteItem>) {
    val arr = JSONArray()
    notes.forEach { n ->
        arr.put(JSONObject().apply {
            put("id", n.id)
            put("title", n.title)
            put("body", n.body)
            put("updated", n.updated)
        })
    }
    Prefs.putJsonArray(context, "notes", arr)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NotesScreen(onNavigate: (Screen) -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    // Holder taaki editor ke save/delete callbacks hamesha taaza list par kaam karein
    // (dispose-save delete hue note ko wapas na la sake).
    val notesState = remember { mutableStateOf(loadNotes(context)) }
    var notes by notesState
    var query by remember { mutableStateOf("") }
    var editingId by remember { mutableStateOf<Long?>(null) }
    var deleteCandidate by remember { mutableStateOf<NoteItem?>(null) }

    val editing = notes.firstOrNull { it.id == editingId }

    if (editing != null) {
        NoteEditor(
            note = editing,
            onSave = { title, body ->
                if (notesState.value.any { it.id == editing.id }) {
                    notesState.value = notesState.value.map {
                        if (it.id == editing.id) {
                            it.copy(title = title, body = body, updated = System.currentTimeMillis())
                        } else it
                    }.sortedByDescending { it.updated }
                    saveNotes(context, notesState.value)
                }
            },
            onDelete = {
                notesState.value = notesState.value.filterNot { it.id == editing.id }
                saveNotes(context, notesState.value)
                editingId = null
            },
            onClose = {
                // Khaali note band karne par hata do, taaki list me khaali note na rahe.
                val current = notesState.value.firstOrNull { it.id == editing.id }
                if (current != null && current.title.isBlank() && current.body.isBlank()) {
                    notesState.value = notesState.value.filterNot { it.id == editing.id }
                    saveNotes(context, notesState.value)
                }
                editingId = null
            },
        )
        return
    }

    val filtered = if (query.isBlank()) notes else notes.filter {
        it.title.contains(query, ignoreCase = true) || it.body.contains(query, ignoreCase = true)
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        IOSHeader(
            title = "Notes",
            onBack = onBack,
            trailing = {
                IconButton(onClick = {
                    val note = NoteItem(
                        id = System.currentTimeMillis(),
                        title = "",
                        body = "",
                        updated = System.currentTimeMillis(),
                    )
                    notes = listOf(note) + notes
                    saveNotes(context, notes)
                    editingId = note.id
                }) {
                    Icon(Icons.Filled.Edit, contentDescription = "New note", tint = IOS.Yellow)
                }
            },
        )

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = IOS.Gray) },
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                unfocusedBorderColor = Color.Transparent,
                focusedBorderColor = Color.Transparent,
            ),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        )

        Text(
            "${notes.size} Notes",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
        )

        if (notes.isEmpty()) {
            IOSEmptyState(
                title = "Koi note nahi",
                message = "Upar pen wale button se pehla note banao. Notes sirf is phone me save hote hain.",
            )
        } else if (filtered.isEmpty()) {
            IOSEmptyState(
                title = "Kuch nahi mila",
                message = "\"$query\" se koi note match nahi hua.",
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                items(filtered, key = { it.id }) { note ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .combinedClickable(
                                onClick = { editingId = note.id },
                                onLongClick = { deleteCandidate = note },
                            )
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Text(
                            note.title.ifBlank { note.body.lineSequence().firstOrNull()?.take(60) ?: "New Note" },
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(2.dp))
                        Row {
                            Text(
                                formatNoteDate(note.updated),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            val preview = note.body.replace('\n', ' ').trim()
                            if (preview.isNotEmpty()) {
                                Text(
                                    "  $preview",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    IOSRowDivider()
                }
            }
            Text(
                "Note delete karne ke liye us par der tak dabao (long-press), ya note kholkar dustbin dabao.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(20.dp),
            )
        }
    }

    deleteCandidate?.let { note ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Note delete karein?") },
            text = { Text(note.title.ifBlank { "Ye note" } + " hamesha ke liye delete ho jayega.") },
            confirmButton = {
                TextButton(onClick = {
                    notes = notes.filterNot { it.id == note.id }
                    saveNotes(context, notes)
                    deleteCandidate = null
                }) { Text("Delete", color = IOS.Red) }
            },
            dismissButton = { TextButton(onClick = { deleteCandidate = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun NoteEditor(
    note: NoteItem,
    onSave: (String, String) -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit,
) {
    var title by remember(note.id) { mutableStateOf(note.title) }
    var body by remember(note.id) { mutableStateOf(note.body) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val latestTitle by rememberUpdatedState(title)
    val latestBody by rememberUpdatedState(body)
    val latestSave by rememberUpdatedState(onSave)

    // Type karte hi thodi der me auto-save.
    LaunchedEffect(title, body) {
        delay(600)
        if (title != note.title || body != note.body) onSave(title, body)
    }
    // Screen band hote waqt aakhri changes save.
    DisposableEffect(note.id) {
        onDispose { latestSave(latestTitle, latestBody) }
    }

    BackHandler {
        onSave(title, body)
        onClose()
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        IOSHeader(
            title = "Note",
            onBack = {
                onSave(title, body)
                onClose()
            },
            trailing = {
                IconButton(onClick = { showDeleteConfirm = true }) {
                    Icon(Icons.Filled.Delete, contentDescription = "Delete note", tint = IOS.Red)
                }
            },
        )
        Text(
            formatNoteDate(note.updated),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            placeholder = { Text("Title", fontSize = 24.sp, fontWeight = FontWeight.Bold) },
            textStyle = MaterialTheme.typography.headlineMedium.copy(fontSize = 24.sp),
            singleLine = false,
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedBorderColor = Color.Transparent,
                focusedBorderColor = Color.Transparent,
            ),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        )
        OutlinedTextField(
            value = body,
            onValueChange = { body = it },
            placeholder = { Text("Yahan likho...") },
            textStyle = MaterialTheme.typography.bodyLarge,
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedBorderColor = Color.Transparent,
                focusedBorderColor = Color.Transparent,
            ),
            modifier = Modifier.fillMaxWidth().weight(1f).padding(horizontal = 8.dp),
        )
        Text(
            "Note apne aap save hota hai.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(20.dp),
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Note delete karein?") },
            text = { Text("Ye note hamesha ke liye delete ho jayega.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDelete()
                }) { Text("Delete", color = IOS.Red) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            },
        )
    }
}

private fun formatNoteDate(millis: Long): String =
    SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(Date(millis))
