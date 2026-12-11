package com.preetjani.iphonesystem.feature

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import android.widget.Toast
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.preetjani.iphonesystem.Screen
import com.preetjani.iphonesystem.ui.IOS
import com.preetjani.iphonesystem.ui.IOSHeader
import com.preetjani.iphonesystem.ui.IOSRowDivider
import com.preetjani.iphonesystem.ui.IOSEmptyState
import com.preetjani.iphonesystem.util.rememberPermissionsState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class LocationItem(val name: String, val dir: File, val icon: ImageVector, val color: Color)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FilesScreen(onNavigate: (Screen) -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current

    val storagePermissions = remember {
        if (Build.VERSION.SDK_INT >= 33) {
            listOf(
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.READ_MEDIA_AUDIO,
            )
        } else {
            listOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }
    val (storageGranted, requestStorage) = rememberPermissionsState(storagePermissions)

    val locations = remember {
        listOf(
            LocationItem(
                "Downloads",
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                Icons.Filled.Download, IOS.Blue,
            ),
            LocationItem(
                "Pictures",
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                Icons.Filled.Image, IOS.Pink,
            ),
            LocationItem(
                "DCIM (Camera)",
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM),
                Icons.Filled.PhotoLibrary, IOS.Orange,
            ),
            LocationItem(
                "Documents",
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS),
                Icons.Filled.Description, IOS.Indigo,
            ),
            LocationItem(
                "Music",
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC),
                Icons.Filled.MusicNote, IOS.Red,
            ),
            LocationItem(
                "Movies",
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES),
                Icons.Filled.Movie, IOS.Purple,
            ),
            LocationItem(
                "App Files",
                context.getExternalFilesDir(null) ?: context.filesDir,
                Icons.Filled.PhoneAndroid, IOS.Gray,
            ),
        )
    }

    var rootDir by remember { mutableStateOf<File?>(null) }
    var currentDir by remember { mutableStateOf<File?>(null) }
    var entries by remember { mutableStateOf<List<File>?>(null) } // null = khul nahi paya / permission nahi
    var loading by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var refreshKey by remember { mutableIntStateOf(0) }
    var actionCandidate by remember { mutableStateOf<File?>(null) }

    LaunchedEffect(currentDir, refreshKey, storageGranted) {
        val dir = currentDir
        if (dir == null) {
            entries = null
            loading = false
        } else {
            loading = true
            entries = withContext(Dispatchers.IO) {
                runCatching {
                    dir.listFiles()
                        ?.sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() }))
                }.getOrNull()
            }
            loading = false
        }
    }

    fun goUp() {
        val dir = currentDir ?: return
        val root = rootDir
        if (root == null || dir.absolutePath == root.absolutePath) {
            currentDir = null
            rootDir = null
            query = ""
        } else {
            currentDir = dir.parentFile ?: root
            query = ""
        }
    }

    BackHandler(enabled = currentDir != null) { goUp() }

    val title = currentDir?.name?.ifBlank { "Files" } ?: "Files"
    val filtered = entries?.filter {
        query.isBlank() || it.name.contains(query, ignoreCase = true)
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        IOSHeader(
            title = title,
            onBack = { if (currentDir != null) goUp() else onBack() },
        )

        if (currentDir == null) {
            // Locations list
            Text(
                "LOCATIONS",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 32.dp, top = 8.dp, bottom = 6.dp),
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                locations.forEachIndexed { index, location ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .combinedClickable(
                                onClick = {
                                    rootDir = location.dir
                                    currentDir = location.dir
                                    query = ""
                                },
                                onLongClick = null,
                            )
                            .padding(horizontal = 16.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            location.icon,
                            contentDescription = null,
                            tint = location.color,
                            modifier = Modifier.size(28.dp),
                        )
                        Spacer(Modifier.width(14.dp))
                        Text(
                            location.name,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = IOS.Gray3)
                    }
                    if (index < locations.lastIndex) IOSRowDivider()
                }
            }
            if (!storageGranted) {
                Spacer(Modifier.height(16.dp))
                Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                    Text(
                        "Downloads/Pictures jaise folders dekhne ke liye storage permission chahiye. " +
                            "App Files bina permission ke khulta hai.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = requestStorage,
                        colors = ButtonDefaults.buttonColors(containerColor = IOS.Blue),
                        shape = RoundedCornerShape(20.dp),
                    ) { Text("Storage allow karo") }
                }
            }
        } else {
            // Breadcrumb / up row
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    currentDir!!.absolutePath,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = { goUp() }) {
                    Icon(Icons.Filled.ArrowUpward, contentDescription = null, tint = IOS.Blue)
                    Spacer(Modifier.width(4.dp))
                    Text("Upar", color = IOS.Blue)
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Is folder me search") },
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

            when {
                loading -> {
                    Text(
                        "Folder khul raha hai...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(28.dp),
                    )
                }
                entries == null -> {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            "Ye folder khul nahi paya",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Android ki security ki wajah se bina storage permission ke ye folder " +
                                "nahi dikhta, ya folder phone me hai hi nahi.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (!storageGranted) {
                            Spacer(Modifier.height(16.dp))
                            Button(
                                onClick = requestStorage,
                                colors = ButtonDefaults.buttonColors(containerColor = IOS.Blue),
                                shape = RoundedCornerShape(20.dp),
                            ) { Text("Storage allow karo") }
                        }
                    }
                }
                filtered.isNullOrEmpty() -> {
                    IOSEmptyState(
                        title = if (query.isBlank()) "Folder khaali hai" else "Kuch nahi mila",
                        message = if (query.isBlank()) {
                            "Is folder me koi file nahi hai."
                        } else {
                            "\"$query\" se koi file match nahi hui."
                        },
                    )
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surface)
                    ) {
                        items(filtered, key = { it.absolutePath }) { file ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .combinedClickable(
                                        onClick = {
                                            if (file.isDirectory) {
                                                currentDir = file
                                                query = ""
                                            } else {
                                                openFile(context, file)
                                            }
                                        },
                                        onLongClick = { actionCandidate = file },
                                    )
                                    .padding(horizontal = 16.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    fileIcon(file),
                                    contentDescription = null,
                                    tint = fileIconColor(file),
                                    modifier = Modifier.size(30.dp),
                                )
                                Spacer(Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        file.name,
                                        style = MaterialTheme.typography.bodyLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        fileSubtitle(file),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (file.isDirectory) {
                                    Icon(
                                        Icons.Filled.ChevronRight,
                                        contentDescription = null,
                                        tint = IOS.Gray3,
                                    )
                                }
                            }
                            IOSRowDivider()
                        }
                    }
                    Text(
                        "File par der tak dabane (long-press) se delete ka option milega.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp),
                    )
                }
            }
        }
    }

    actionCandidate?.let { file ->
        AlertDialog(
            onDismissRequest = { actionCandidate = null },
            title = { Text(file.name) },
            text = { Text(fileSubtitle(file) + "\n" + file.absolutePath) },
            confirmButton = {
                if (!file.isDirectory) {
                    TextButton(onClick = {
                        actionCandidate = null
                        openFile(context, file)
                    }) { Text("Kholo", color = IOS.Blue) }
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        val deleted = runCatching {
                            if (file.isDirectory) {
                                // Sirf khaali folder delete hoga; bhara folder Android rok dega.
                                file.delete()
                            } else {
                                file.delete()
                            }
                        }.getOrDefault(false)
                        Toast.makeText(
                            context,
                            if (deleted) {
                                "\"${file.name}\" delete ho gaya."
                            } else {
                                "Delete nahi hua. Android is file/folder ko yahan se delete nahi karne deta."
                            },
                            Toast.LENGTH_LONG,
                        ).show()
                        actionCandidate = null
                        if (deleted) refreshKey++
                    }) { Text("Delete", color = IOS.Red) }
                    TextButton(onClick = { actionCandidate = null }) { Text("Cancel") }
                }
            },
        )
    }
}

private fun fileIcon(file: File): ImageVector {
    if (file.isDirectory) return Icons.Filled.Folder
    val ext = file.extension.lowercase()
    return when (ext) {
        "jpg", "jpeg", "png", "gif", "webp", "bmp", "heic" -> Icons.Filled.Image
        "mp4", "mkv", "mov", "avi", "webm", "3gp" -> Icons.Filled.Movie
        "mp3", "m4a", "aac", "wav", "ogg", "flac" -> Icons.Filled.MusicNote
        "pdf" -> Icons.Filled.PictureAsPdf
        "txt", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "md" -> Icons.Filled.Description
        else -> Icons.Filled.InsertDriveFile
    }
}

private fun fileIconColor(file: File): Color {
    if (file.isDirectory) return IOS.Blue
    return when (fileIcon(file)) {
        Icons.Filled.Image -> IOS.Pink
        Icons.Filled.Movie -> IOS.Purple
        Icons.Filled.MusicNote -> IOS.Red
        Icons.Filled.PictureAsPdf -> IOS.Red
        Icons.Filled.Description -> IOS.Indigo
        else -> IOS.Gray
    }
}

private fun fileSubtitle(file: File): String {
    val date = SimpleDateFormat("d MMM yyyy", Locale.US).format(Date(file.lastModified()))
    return if (file.isDirectory) {
        "Folder · $date"
    } else {
        "${formatFileSize(file.length())} · $date"
    }
}

private fun formatFileSize(bytes: Long): String = when {
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
    bytes < 1024L * 1024 * 1024 -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024))
    else -> String.format(Locale.US, "%.2f GB", bytes / (1024.0 * 1024 * 1024))
}

/**
 * FileProvider configured nahi hai, isliye file ko MediaStore ke content Uri
 * se kholte hain. Uri na mile to imaandari se bata dete hain.
 */
private fun openFile(context: Context, file: File) {
    val ext = file.extension.lowercase()
    val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "*/*"
    val uri = mediaStoreUriFor(context, file, mime)
    if (uri == null) {
        Toast.makeText(
            context,
            "Ye file dusri app me khul nahi sakti — Android ki security is file ka " +
                "seedha rasta dusri app ko nahi deti. Photo/video/gaana wali files khul jati hain.",
            Toast.LENGTH_LONG,
        ).show()
        return
    }
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, mime)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    runCatching { context.startActivity(intent) }.onFailure {
        Toast.makeText(
            context,
            "Is file ko kholne wali app phone me nahi mili.",
            Toast.LENGTH_LONG,
        ).show()
    }
}

private fun mediaStoreUriFor(context: Context, file: File, mime: String): Uri? {
    val collections = mutableListOf<Uri>()
    when {
        mime.startsWith("image/") -> collections.add(MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
        mime.startsWith("video/") -> collections.add(MediaStore.Video.Media.EXTERNAL_CONTENT_URI)
        mime.startsWith("audio/") -> collections.add(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI)
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        collections.add(MediaStore.Downloads.EXTERNAL_CONTENT_URI)
    }
    collections.add(MediaStore.Files.getContentUri("external"))

    for (collection in collections) {
        val uri = runCatching {
            context.contentResolver.query(
                collection,
                arrayOf(MediaStore.MediaColumns._ID),
                MediaStore.MediaColumns.DATA + " = ?",
                arrayOf(file.absolutePath),
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    ContentUris.withAppendedId(collection, cursor.getLong(0))
                } else null
            }
        }.getOrNull()
        if (uri != null) return uri
    }
    return null
}
