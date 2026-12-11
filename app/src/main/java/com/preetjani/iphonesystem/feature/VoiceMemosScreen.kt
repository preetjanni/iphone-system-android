package com.preetjani.iphonesystem.feature

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.SystemClock
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.preetjani.iphonesystem.Screen
import com.preetjani.iphonesystem.ui.IOS
import com.preetjani.iphonesystem.ui.IOSHeader
import com.preetjani.iphonesystem.ui.IOSEmptyState
import com.preetjani.iphonesystem.util.rememberPermissionState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class MemoItem(val file: File, val durationMillis: Long)

private fun memosDir(context: Context): File =
    File(context.filesDir, "memos").apply { mkdirs() }

private fun loadMemos(context: Context): List<MemoItem> {
    val files = memosDir(context).listFiles { f -> f.isFile && f.name.endsWith(".m4a") }
        ?: return emptyList()
    return files.sortedByDescending { it.lastModified() }.map { file ->
        val duration = runCatching {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(file.absolutePath)
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull() ?: 0L
            } finally {
                retriever.release()
            }
        }.getOrDefault(0L)
        MemoItem(file, duration)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun VoiceMemosScreen(onNavigate: (Screen) -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val (micGranted, requestMic) = rememberPermissionState(Manifest.permission.RECORD_AUDIO)

    var memos by remember { mutableStateOf<List<MemoItem>>(emptyList()) }
    var refreshKey by remember { mutableIntStateOf(0) }
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var recordingFile by remember { mutableStateOf<File?>(null) }
    var recordStartedAt by remember { mutableLongStateOf(0L) }
    var recordElapsed by remember { mutableLongStateOf(0L) }
    var deleteCandidate by remember { mutableStateOf<MemoItem?>(null) }

    // Playback state
    val player = remember { MediaPlayer() }
    var playingPath by remember { mutableStateOf<String?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var playPosition by remember { mutableIntStateOf(0) }
    var playDuration by remember { mutableIntStateOf(0) }

    LaunchedEffect(refreshKey) {
        memos = withContext(Dispatchers.IO) { loadMemos(context) }
    }

    LaunchedEffect(recorder) {
        while (recorder != null) {
            recordElapsed = SystemClock.elapsedRealtime() - recordStartedAt
            delay(200)
        }
    }

    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            playPosition = runCatching { player.currentPosition }.getOrDefault(0)
            delay(250)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { recorder?.release() }
            runCatching { player.release() }
        }
    }

    fun stopPlayback() {
        runCatching { player.stop() }
        runCatching { player.reset() }
        playingPath = null
        isPlaying = false
        playPosition = 0
        playDuration = 0
    }

    fun togglePlay(memo: MemoItem) {
        if (playingPath == memo.file.absolutePath) {
            if (isPlaying) {
                runCatching { player.pause() }
                isPlaying = false
            } else {
                runCatching { player.start() }
                isPlaying = true
            }
            return
        }
        runCatching {
            player.reset()
            player.setDataSource(memo.file.absolutePath)
            player.setOnCompletionListener {
                isPlaying = false
                playPosition = playDuration
            }
            player.prepare()
            playDuration = player.duration
            playPosition = 0
            playingPath = memo.file.absolutePath
            player.start()
            isPlaying = true
        }.onFailure {
            Toast.makeText(context, "Ye recording chal nahi payi.", Toast.LENGTH_SHORT).show()
            stopPlayback()
        }
    }

    fun startRecording() {
        if (!micGranted) {
            requestMic()
            return
        }
        stopPlayback()
        val file = File(memosDir(context), "memo_${System.currentTimeMillis()}.m4a")
        val rec = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION") MediaRecorder()
        }
        val ok = runCatching {
            rec.setAudioSource(MediaRecorder.AudioSource.MIC)
            rec.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            rec.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            rec.setAudioEncodingBitRate(128000)
            rec.setAudioSamplingRate(44100)
            rec.setOutputFile(file.absolutePath)
            rec.prepare()
            rec.start()
        }.isSuccess
        if (ok) {
            recorder = rec
            recordingFile = file
            recordStartedAt = SystemClock.elapsedRealtime()
            recordElapsed = 0L
        } else {
            runCatching { rec.release() }
            file.delete()
            Toast.makeText(
                context,
                "Recording shuru nahi hui. Mic koi aur app use kar raha hoga.",
                Toast.LENGTH_LONG,
            ).show()
        }
    }

    fun stopRecording() {
        val rec = recorder ?: return
        val file = recordingFile
        val stoppedOk = runCatching { rec.stop() }.isSuccess
        runCatching { rec.release() }
        recorder = null
        recordingFile = null
        if (!stoppedOk || file == null || !file.exists() || file.length() == 0L) {
            file?.delete()
            Toast.makeText(
                context,
                "Recording bahut chhoti thi, save nahi hui.",
                Toast.LENGTH_SHORT,
            ).show()
        } else {
            Toast.makeText(context, "Recording save ho gayi.", Toast.LENGTH_SHORT).show()
        }
        refreshKey++
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        IOSHeader(title = "Voice Memos", onBack = onBack)

        if (!micGranted) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
            ) {
                Text(
                    "Recording ke liye mic permission chahiye. Neeche laal button dabane par " +
                        "permission maangi jayegi. Purani recordings bina permission ke bhi sun sakte ho.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = requestMic,
                    colors = ButtonDefaults.buttonColors(containerColor = IOS.Red),
                    shape = RoundedCornerShape(20.dp),
                ) { Text("Mic allow karo") }
            }
        }

        if (memos.isEmpty() && recorder == null) {
            IOSEmptyState(
                title = "Koi recording nahi",
                message = "Neeche laal button dabakar apni awaaz record karo.",
                modifier = Modifier.weight(1f),
            )
        } else {
            LazyColumn(modifier = Modifier.weight(1f).padding(horizontal = 16.dp)) {
                items(memos, key = { it.file.absolutePath }) { memo ->
                    val isThis = playingPath == memo.file.absolutePath
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .combinedClickable(
                                onClick = { togglePlay(memo) },
                                onLongClick = { deleteCandidate = memo },
                            )
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(IOS.Red.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    if (isThis && isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = if (isThis && isPlaying) "Pause" else "Play",
                                    tint = IOS.Red,
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    memoTitle(memo.file),
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    formatMemoDuration(memo.durationMillis),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(onClick = { shareMemo(context, memo.file) }) {
                                Icon(
                                    Icons.Filled.Share,
                                    contentDescription = "Share",
                                    tint = IOS.Blue,
                                )
                            }
                            IconButton(onClick = { deleteCandidate = memo }) {
                                Icon(
                                    Icons.Filled.Delete,
                                    contentDescription = "Delete",
                                    tint = IOS.Red,
                                )
                            }
                        }
                        if (isThis && playDuration > 0) {
                            Spacer(Modifier.height(10.dp))
                            LinearProgressIndicator(
                                progress = { (playPosition.toFloat() / playDuration).coerceIn(0f, 1f) },
                                color = IOS.Red,
                                trackColor = IOS.Gray5,
                                modifier = Modifier.fillMaxWidth().height(4.dp),
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    formatMemoDuration(playPosition.toLong()),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    formatMemoDuration(playDuration.toLong()),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
            }
        }

        // Record bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (recorder != null) {
                Text(
                    formatMemoDuration(recordElapsed),
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Light,
                    color = IOS.Red,
                )
                Spacer(Modifier.height(10.dp))
            }
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .padding(4.dp)
                    .clip(CircleShape)
                    .background(if (recorder != null) IOS.Red else Color.Transparent)
                    .combinedClickable(
                        onClick = { if (recorder != null) stopRecording() else startRecording() },
                        onLongClick = null,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (recorder != null) {
                    Icon(Icons.Filled.Stop, contentDescription = "Stop recording", tint = Color.White, modifier = Modifier.size(32.dp))
                } else {
                    Box(
                        modifier = Modifier.size(60.dp).clip(CircleShape).background(IOS.Red),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.Mic, contentDescription = "Record", tint = Color.White, modifier = Modifier.size(30.dp))
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                if (recorder != null) "Recording ho rahi hai — band karne ke liye dabao"
                else "Record karne ke liye dabao",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    deleteCandidate?.let { memo ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Recording delete karein?") },
            text = { Text(memoTitle(memo.file) + " hamesha ke liye delete ho jayegi.") },
            confirmButton = {
                TextButton(onClick = {
                    if (playingPath == memo.file.absolutePath) stopPlayback()
                    val deleted = memo.file.delete()
                    Toast.makeText(
                        context,
                        if (deleted) "Recording delete ho gayi." else "Delete nahi hui.",
                        Toast.LENGTH_SHORT,
                    ).show()
                    deleteCandidate = null
                    refreshKey++
                }) { Text("Delete", color = IOS.Red) }
            },
            dismissButton = { TextButton(onClick = { deleteCandidate = null }) { Text("Cancel") } },
        )
    }
}

private fun memoTitle(file: File): String {
    val ts = file.name.removePrefix("memo_").removeSuffix(".m4a").toLongOrNull()
        ?: file.lastModified()
    return SimpleDateFormat("d MMM yyyy, h:mm a", Locale.US).format(Date(ts))
}

private fun formatMemoDuration(millis: Long): String {
    val totalSec = millis / 1000
    val m = totalSec / 60
    val s = totalSec % 60
    return String.format(Locale.US, "%d:%02d", m, s)
}

/**
 * Share ke liye recording ko MediaStore (Music/VoiceMemos) me copy karke
 * uska content Uri share karta hai — FileProvider configured nahi hai.
 */
private fun shareMemo(context: Context, file: File) {
    val uri = runCatching { insertIntoMediaStore(context, file) }.getOrNull()
    if (uri == null) {
        Toast.makeText(
            context,
            "Share nahi ho paya. Recording app ke andar hi sun sakte ho.",
            Toast.LENGTH_LONG,
        ).show()
        return
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "audio/mp4"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    runCatching {
        context.startActivity(Intent.createChooser(intent, "Recording share karo"))
    }.onFailure {
        Toast.makeText(context, "Share karne wali app nahi mili.", Toast.LENGTH_SHORT).show()
    }
}

private fun insertIntoMediaStore(context: Context, file: File): Uri? {
    val resolver = context.contentResolver
    val values = ContentValues().apply {
        put(MediaStore.Audio.Media.DISPLAY_NAME, file.name)
        put(MediaStore.Audio.Media.MIME_TYPE, "audio/mp4")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            put(
                MediaStore.Audio.Media.RELATIVE_PATH,
                Environment.DIRECTORY_MUSIC + "/VoiceMemos",
            )
            put(MediaStore.Audio.Media.IS_PENDING, 1)
        } else {
            @Suppress("DEPRECATION")
            put(MediaStore.Audio.Media.DATA, file.absolutePath)
        }
    }
    val uri = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values) ?: return null
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val copied = runCatching {
            resolver.openOutputStream(uri)?.use { out ->
                file.inputStream().use { input -> input.copyTo(out) }
            } ?: throw IllegalStateException("stream null")
        }.isSuccess
        if (!copied) {
            runCatching { resolver.delete(uri, null, null) }
            return null
        }
        values.clear()
        values.put(MediaStore.Audio.Media.IS_PENDING, 0)
        resolver.update(uri, values, null, null)
    }
    return uri
}
