package com.preetjani.iphonesystem.feature

import android.Manifest
import android.app.Activity
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.widget.MediaController
import android.widget.Toast
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PhotoAlbum
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.preetjani.iphonesystem.Screen
import com.preetjani.iphonesystem.ui.IOS
import com.preetjani.iphonesystem.ui.IOSHeader
import com.preetjani.iphonesystem.ui.IOSEmptyState
import com.preetjani.iphonesystem.util.rememberPermissionsState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class MediaItem(
    val id: Long,
    val uri: Uri,
    val isVideo: Boolean,
    val mimeType: String,
    val displayName: String,
    val dateAddedSeconds: Long,
    val sizeBytes: Long,
    val width: Int,
    val height: Int,
    val durationMs: Long,
    val bucket: String,
)

private fun loadMedia(context: Context): List<MediaItem> {
    val collection = MediaStore.Files.getContentUri("external")
    val projection = mutableListOf(
        MediaStore.Files.FileColumns._ID,
        MediaStore.Files.FileColumns.MEDIA_TYPE,
        MediaStore.Files.FileColumns.MIME_TYPE,
        MediaStore.Files.FileColumns.DISPLAY_NAME,
        MediaStore.Files.FileColumns.DATE_ADDED,
        MediaStore.Files.FileColumns.SIZE,
        MediaStore.Files.FileColumns.WIDTH,
        MediaStore.Files.FileColumns.HEIGHT,
    )
    // DURATION / BUCKET_DISPLAY_NAME exist on the Files table from API 29.
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        projection.add(MediaStore.Files.FileColumns.DURATION)
        projection.add(MediaStore.Files.FileColumns.BUCKET_DISPLAY_NAME)
    }
    val selection = MediaStore.Files.FileColumns.MEDIA_TYPE + "=? OR " +
        MediaStore.Files.FileColumns.MEDIA_TYPE + "=?"
    val selectionArgs = arrayOf(
        MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE.toString(),
        MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO.toString(),
    )
    val out = mutableListOf<MediaItem>()
    runCatching {
        context.contentResolver.query(
            collection,
            projection.toTypedArray(),
            selection,
            selectionArgs,
            // Latest 1000 keep the grid fast on a 4GB phone.
            MediaStore.Files.FileColumns.DATE_ADDED + " DESC LIMIT 1000",
        )?.use { cursor ->
            fun idx(column: String) = cursor.getColumnIndex(column)
            val idIdx = idx(MediaStore.Files.FileColumns._ID)
            val typeIdx = idx(MediaStore.Files.FileColumns.MEDIA_TYPE)
            val mimeIdx = idx(MediaStore.Files.FileColumns.MIME_TYPE)
            val nameIdx = idx(MediaStore.Files.FileColumns.DISPLAY_NAME)
            val dateIdx = idx(MediaStore.Files.FileColumns.DATE_ADDED)
            val sizeIdx = idx(MediaStore.Files.FileColumns.SIZE)
            val widthIdx = idx(MediaStore.Files.FileColumns.WIDTH)
            val heightIdx = idx(MediaStore.Files.FileColumns.HEIGHT)
            val durationIdx = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                idx(MediaStore.Files.FileColumns.DURATION)
            } else -1
            val bucketIdx = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                idx(MediaStore.Files.FileColumns.BUCKET_DISPLAY_NAME)
            } else -1
            while (cursor.moveToNext()) {
                if (idIdx < 0) break
                val id = cursor.getLong(idIdx)
                val isVideo = typeIdx >= 0 &&
                    cursor.getInt(typeIdx) == MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO
                val baseUri = if (isVideo) {
                    MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                } else {
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                }
                out.add(
                    MediaItem(
                        id = id,
                        uri = ContentUris.withAppendedId(baseUri, id),
                        isVideo = isVideo,
                        mimeType = (if (mimeIdx >= 0) cursor.getString(mimeIdx) else null)
                            ?: if (isVideo) "video/*" else "image/*",
                        displayName = (if (nameIdx >= 0) cursor.getString(nameIdx) else null)
                            ?: "Photo",
                        dateAddedSeconds = if (dateIdx >= 0) cursor.getLong(dateIdx) else 0L,
                        sizeBytes = if (sizeIdx >= 0) cursor.getLong(sizeIdx) else 0L,
                        width = if (widthIdx >= 0) cursor.getInt(widthIdx) else 0,
                        height = if (heightIdx >= 0) cursor.getInt(heightIdx) else 0,
                        durationMs = if (durationIdx >= 0) cursor.getLong(durationIdx) else 0L,
                        bucket = (if (bucketIdx >= 0) cursor.getString(bucketIdx) else null)
                            ?.takeIf { it.isNotBlank() } ?: "Library",
                    )
                )
            }
        }
    }
    return out
}

private fun formatDuration(durationMs: Long): String {
    val totalSeconds = (durationMs / 1000).coerceAtLeast(0)
    val m = totalSeconds / 60
    val s = totalSeconds % 60
    return if (m >= 60) {
        "%d:%02d:%02d".format(m / 60, m % 60, s)
    } else {
        "%d:%02d".format(m, s)
    }
}

private fun formatSize(bytes: Long): String = when {
    bytes <= 0 -> "Unknown"
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> "%.0f KB".format(bytes / 1024.0)
    else -> "%.1f MB".format(bytes / (1024.0 * 1024.0))
}

@Composable
fun PhotosScreen(onNavigate: (Screen) -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val permissions = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            listOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO)
        } else {
            listOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }
    val (granted, requestPermission) = rememberPermissionsState(permissions)

    var tab by remember { mutableIntStateOf(0) } // 0 Library, 1 Albums
    var items by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var refreshTick by remember { mutableIntStateOf(0) }
    var selectedAlbum by remember { mutableStateOf<String?>(null) }
    var viewerItems by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var viewerIndex by remember { mutableIntStateOf(-1) }

    LaunchedEffect(granted, refreshTick) {
        if (granted) {
            loading = true
            items = withContext(Dispatchers.IO) { loadMedia(context) }
            loading = false
        }
    }

    BackHandler(enabled = viewerIndex >= 0) { viewerIndex = -1 }
    BackHandler(enabled = viewerIndex < 0 && selectedAlbum != null) { selectedAlbum = null }

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
            IOSHeader(
                title = when {
                    selectedAlbum != null -> selectedAlbum!!
                    tab == 0 -> "Library"
                    else -> "Albums"
                },
                onBack = {
                    if (selectedAlbum != null) selectedAlbum = null else onBack()
                },
            )

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when {
                    !granted -> Column(
                        modifier = Modifier.fillMaxSize().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        IOSEmptyState(
                            title = "Photos permission chahiye",
                            message = "Asli photos aur videos dikhane ke liye permission do. " +
                                "Bina permission ke kuch nahi dikhega.",
                        )
                        Button(onClick = requestPermission) { Text("Allow") }
                    }
                    loading -> Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) { CircularProgressIndicator(color = IOS.Blue) }
                    items.isEmpty() -> IOSEmptyState(
                        title = "No Photos",
                        message = "Phone me koi photo ya video nahi mila.",
                    )
                    selectedAlbum != null -> {
                        val albumItems = items.filter { it.bucket == selectedAlbum }
                        MediaGrid(albumItems) { index ->
                            viewerItems = albumItems
                            viewerIndex = index
                        }
                    }
                    tab == 0 -> MediaGrid(items) { index ->
                        viewerItems = items
                        viewerIndex = index
                    }
                    else -> AlbumsGrid(items) { album -> selectedAlbum = album }
                }
            }

            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier.navigationBarsPadding(),
            ) {
                NavigationBarItem(
                    selected = tab == 0,
                    onClick = { tab = 0; selectedAlbum = null },
                    icon = { Icon(Icons.Filled.PhotoLibrary, contentDescription = "Library") },
                    label = { Text("Library", fontSize = 11.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = IOS.Blue,
                        selectedTextColor = IOS.Blue,
                        unselectedIconColor = IOS.Gray,
                        unselectedTextColor = IOS.Gray,
                        indicatorColor = Color.Transparent,
                    ),
                )
                NavigationBarItem(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    icon = { Icon(Icons.Filled.PhotoAlbum, contentDescription = "Albums") },
                    label = { Text("Albums", fontSize = 11.sp) },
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

        if (viewerIndex >= 0 && viewerItems.isNotEmpty()) {
            MediaViewer(
                items = viewerItems,
                initialIndex = viewerIndex.coerceIn(0, viewerItems.lastIndex),
                onClose = { viewerIndex = -1 },
                onDeleted = {
                    viewerIndex = -1
                    refreshTick++
                },
            )
        }
    }
}

@Composable
private fun MediaGrid(items: List<MediaItem>, onTap: (Int) -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        itemsIndexed(items, key = { _, item -> item.uri.toString() }) { index, item ->
            Box(
                modifier = Modifier
                    .aspectRatio(1f)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .clickable { onTap(index) },
            ) {
                AsyncImage(
                    model = item.uri,
                    contentDescription = item.displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                if (item.isVideo) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(4.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.Black.copy(alpha = 0.55f))
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Filled.PlayArrow,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp),
                        )
                        if (item.durationMs > 0) {
                            Text(
                                formatDuration(item.durationMs),
                                color = Color.White,
                                fontSize = 11.sp,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AlbumsGrid(items: List<MediaItem>, onTap: (String) -> Unit) {
    val albums = remember(items) {
        items.groupBy { it.bucket }
            .map { (name, group) -> Triple(name, group.size, group.first()) }
            .sortedByDescending { it.second }
    }
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        itemsIndexed(albums, key = { _, album -> album.first }) { _, (name, count, cover) ->
            Column(modifier = Modifier.clickable { onTap(name) }) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                ) {
                    AsyncImage(
                        model = cover.uri,
                        contentDescription = name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "$count",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MediaViewer(
    items: List<MediaItem>,
    initialIndex: Int,
    onClose: () -> Unit,
    onDeleted: () -> Unit,
) {
    val context = LocalContext.current
    val pagerState = rememberPagerState(initialPage = initialIndex) { items.size }
    val current = items[pagerState.currentPage.coerceIn(0, items.lastIndex)]
    var showInfo by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    // Android 11+: system delete-request dialog (user confirms there).
    val deleteLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            Toast.makeText(context, "Delete ho gaya", Toast.LENGTH_SHORT).show()
            onDeleted()
        }
    }

    fun deleteCurrent() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching {
                val pendingIntent = MediaStore.createDeleteRequest(
                    context.contentResolver,
                    listOf(current.uri),
                )
                deleteLauncher.launch(
                    IntentSenderRequest.Builder(pendingIntent.intentSender).build()
                )
            }.onFailure {
                Toast.makeText(context, "Delete nahi ho paya", Toast.LENGTH_SHORT).show()
            }
        } else {
            val deleted = runCatching {
                context.contentResolver.delete(current.uri, null, null)
            }.getOrDefault(0)
            if (deleted > 0) {
                Toast.makeText(context, "Delete ho gaya", Toast.LENGTH_SHORT).show()
                onDeleted()
            } else {
                Toast.makeText(context, "Delete nahi ho paya", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            val item = items[page]
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                if (item.isVideo) {
                    VideoPlayer(
                        uri = item.uri,
                        isCurrent = page == pagerState.currentPage,
                    )
                } else {
                    AsyncImage(
                        model = item.uri,
                        contentDescription = item.displayName,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onClose) {
                Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White)
            }
            Text(
                "${pagerState.currentPage + 1} of ${items.size}",
                color = Color.White,
                fontSize = 15.sp,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { showInfo = true }) {
                Icon(Icons.Filled.Info, contentDescription = "Info", tint = Color.White)
            }
            IconButton(onClick = {
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = current.mimeType
                    putExtra(Intent.EXTRA_STREAM, current.uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                runCatching {
                    context.startActivity(Intent.createChooser(send, "Share"))
                }.onFailure {
                    Toast.makeText(context, "Share nahi ho paya", Toast.LENGTH_SHORT).show()
                }
            }) {
                Icon(Icons.Filled.Share, contentDescription = "Share", tint = Color.White)
            }
            IconButton(onClick = { showDeleteConfirm = true }) {
                Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = Color.White)
            }
        }
    }

    if (showInfo) {
        val dateText = if (current.dateAddedSeconds > 0) {
            SimpleDateFormat("d MMM yyyy, h:mm a", Locale.getDefault())
                .format(Date(current.dateAddedSeconds * 1000))
        } else "Unknown"
        AlertDialog(
            onDismissRequest = { showInfo = false },
            title = { Text(current.displayName) },
            text = {
                Column {
                    Text("Type: ${if (current.isVideo) "Video" else "Photo"} (${current.mimeType})")
                    Text("Date: $dateText")
                    Text("Size: ${formatSize(current.sizeBytes)}")
                    if (current.width > 0 && current.height > 0) {
                        Text("Dimensions: ${current.width} × ${current.height}")
                    }
                    if (current.isVideo && current.durationMs > 0) {
                        Text("Duration: ${formatDuration(current.durationMs)}")
                    }
                    Text("Album: ${current.bucket}")
                }
            },
            confirmButton = {
                TextButton(onClick = { showInfo = false }) { Text("OK") }
            },
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete karo?") },
            text = {
                Text(
                    "\"${current.displayName}\" phone se delete ho jayega. " +
                        "Ye wapas nahi aayega."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    deleteCurrent()
                }) { Text("Delete", color = IOS.Red) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun VideoPlayer(uri: Uri, isCurrent: Boolean) {
    var videoView by remember(uri) { mutableStateOf<VideoView?>(null) }
    var autoStarted by remember(uri) { mutableStateOf(false) }

    DisposableEffect(uri) {
        onDispose {
            runCatching { videoView?.stopPlayback() }
        }
    }

    AndroidView(
        factory = { ctx ->
            VideoView(ctx).apply {
                val controller = MediaController(ctx)
                controller.setAnchorView(this)
                setMediaController(controller)
                setVideoURI(uri)
                setOnPreparedListener { player ->
                    player.isLooping = false
                    if (isCurrent) start()
                }
                setOnClickListener {
                    if (isPlaying) pause() else start()
                }
                videoView = this
            }
        },
        update = { view ->
            // Only the visible page plays; swiping away pauses it. A page
            // prepared while off-screen starts once it becomes current
            // (only once, so a manual pause is not overridden).
            if (!isCurrent && view.isPlaying) view.pause()
            if (isCurrent && !autoStarted && view.duration > 0 && !view.isPlaying) {
                view.start()
                autoStarted = true
            }
            if (view.isPlaying) autoStarted = true
        },
        modifier = Modifier.fillMaxSize(),
    )
}
