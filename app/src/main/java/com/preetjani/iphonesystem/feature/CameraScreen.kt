package com.preetjani.iphonesystem.feature

import android.Manifest
import android.annotation.SuppressLint
import android.content.ContentValues
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.view.MotionEvent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.MediaStoreOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashAuto
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.preetjani.iphonesystem.Screen
import com.preetjani.iphonesystem.ui.IOS
import com.preetjani.iphonesystem.util.hasPermission
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

private enum class CameraMode { VIDEO, PHOTO }

/**
 * Real CameraX camera: PHOTO + VIDEO modes, flash cycle, flip, 1x/2x zoom,
 * tap-to-focus, saves to MediaStore (DCIM/iPhoneSystem, Movies/iPhoneSystem).
 * Photo works with only CAMERA permission; video records without audio if
 * RECORD_AUDIO was denied.
 */
@SuppressLint("MissingPermission")
@Composable
fun CameraScreen(onNavigate: (Screen) -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var cameraGranted by remember { mutableStateOf(hasPermission(context, Manifest.permission.CAMERA)) }
    var audioGranted by remember { mutableStateOf(hasPermission(context, Manifest.permission.RECORD_AUDIO)) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        cameraGranted = result[Manifest.permission.CAMERA] == true ||
            hasPermission(context, Manifest.permission.CAMERA)
        audioGranted = result[Manifest.permission.RECORD_AUDIO] == true ||
            hasPermission(context, Manifest.permission.RECORD_AUDIO)
    }
    // Re-check when returning from system settings.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        cameraGranted = hasPermission(context, Manifest.permission.CAMERA)
        audioGranted = hasPermission(context, Manifest.permission.RECORD_AUDIO)
    }

    var mode by remember { mutableStateOf(CameraMode.PHOTO) }
    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }
    var flashMode by remember { mutableIntStateOf(ImageCapture.FLASH_MODE_OFF) }
    var zoomRatio by remember { mutableFloatStateOf(1f) }
    var isRecording by remember { mutableStateOf(false) }
    var recordStartMs by remember { mutableLongStateOf(0L) }
    var recordElapsedSec by remember { mutableLongStateOf(0L) }
    var lastPhotoUri by remember { mutableStateOf<Uri?>(latestImageUri(context)) }
    var focusPoint by remember { mutableStateOf<Pair<Float, Float>?>(null) }

    // CameraX objects held in state so callbacks always see the live ones.
    val previewViewState = remember { mutableStateOf<PreviewView?>(null) }
    val providerState = remember { mutableStateOf<ProcessCameraProvider?>(null) }
    val cameraState = remember { mutableStateOf<Camera?>(null) }
    val imageCaptureState = remember { mutableStateOf<ImageCapture?>(null) }
    val videoCaptureState = remember { mutableStateOf<VideoCapture<Recorder>?>(null) }
    val recordingState = remember { mutableStateOf<Recording?>(null) }

    fun toast(msg: String) = Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()

    // ---- Bind Preview + ImageCapture + VideoCapture together ----
    LaunchedEffect(cameraGranted, lensFacing, previewViewState.value) {
        val previewView = previewViewState.value ?: return@LaunchedEffect
        if (!cameraGranted) return@LaunchedEffect
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            runCatching {
                val provider = future.get()
                providerState.value = provider
                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }
                val imageCapture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .setFlashMode(flashMode)
                    .build()
                val recorder = Recorder.Builder()
                    .setQualitySelector(
                        QualitySelector.from(
                            Quality.HD,
                            FallbackStrategy.lowerQualityOrHigherThan(Quality.HD),
                        )
                    )
                    .build()
                val videoCapture = VideoCapture.withOutput(recorder)
                val selector = CameraSelector.Builder()
                    .requireLensFacing(lensFacing)
                    .build()
                provider.unbindAll()
                var videoBound = true
                val camera = try {
                    provider.bindToLifecycle(
                        lifecycleOwner, selector, preview, imageCapture, videoCapture,
                    )
                } catch (e: Exception) {
                    // Some devices reject photo+video together on one lens:
                    // fall back to preview+photo so the camera still works.
                    videoBound = false
                    provider.unbindAll()
                    provider.bindToLifecycle(lifecycleOwner, selector, preview, imageCapture)
                }
                cameraState.value = camera
                imageCaptureState.value = imageCapture
                videoCaptureState.value = if (videoBound) videoCapture else null
                runCatching { camera.cameraControl.setZoomRatio(zoomRatio) }
            }.onFailure {
                toast("Camera khul nahi paya")
            }
        }, ContextCompat.getMainExecutor(context))
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { recordingState.value?.stop() }
            recordingState.value = null
            runCatching { providerState.value?.unbindAll() }
        }
    }

    // Recording timer.
    LaunchedEffect(isRecording) {
        if (isRecording) {
            while (true) {
                recordElapsedSec = (System.currentTimeMillis() - recordStartMs) / 1000
                delay(500)
            }
        } else {
            recordElapsedSec = 0
        }
    }

    // Focus ring disappears after a moment.
    LaunchedEffect(focusPoint) {
        if (focusPoint != null) {
            delay(900)
            focusPoint = null
        }
    }

    fun takePhoto() {
        val imageCapture = imageCaptureState.value
        if (imageCapture == null) {
            toast("Camera taiyaar nahi hai")
            return
        }
        val name = "IMG_" + SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val outputOptions: ImageCapture.OutputFileOptions =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, name)
                    put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, "DCIM/iPhoneSystem")
                }
                ImageCapture.OutputFileOptions.Builder(
                    context.contentResolver,
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    values,
                ).build()
            } else {
                val dir = File(
                    context.getExternalFilesDir(Environment.DIRECTORY_DCIM),
                    "iPhoneSystem",
                )
                dir.mkdirs()
                ImageCapture.OutputFileOptions.Builder(File(dir, "$name.jpg")).build()
            }
        imageCapture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    val uri = output.savedUri
                    if (uri != null) {
                        lastPhotoUri = uri
                    } else {
                        // Pre-API-29 file path: make it visible in the gallery.
                        val file = File(
                            File(
                                context.getExternalFilesDir(Environment.DIRECTORY_DCIM),
                                "iPhoneSystem",
                            ),
                            "$name.jpg",
                        )
                        MediaScannerConnection.scanFile(
                            context, arrayOf(file.absolutePath), arrayOf("image/jpeg"), null,
                        )
                        lastPhotoUri = Uri.fromFile(file)
                    }
                    toast("Photo save ho gaya")
                }

                override fun onError(exception: ImageCaptureException) {
                    toast("Photo save nahi hua")
                }
            },
        )
    }

    fun startRecording() {
        val videoCapture = videoCaptureState.value
        if (videoCapture == null) {
            toast("Is camera par video nahi chal paya")
            return
        }
        val name = "VID_" + SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val pending =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, name)
                    put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, "Movies/iPhoneSystem")
                }
                val options = MediaStoreOutputOptions.Builder(
                    context.contentResolver,
                    MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                ).setContentValues(values).build()
                videoCapture.output.prepareRecording(context, options)
            } else {
                val dir = File(
                    context.getExternalFilesDir(Environment.DIRECTORY_MOVIES),
                    "iPhoneSystem",
                )
                dir.mkdirs()
                val options = FileOutputOptions.Builder(File(dir, "$name.mp4")).build()
                videoCapture.output.prepareRecording(context, options)
            }
        if (audioGranted) {
            runCatching { pending.withAudioEnabled() }
        }
        recordingState.value = runCatching {
            pending.start(ContextCompat.getMainExecutor(context)) { event ->
            when (event) {
                is VideoRecordEvent.Start -> {
                    isRecording = true
                    recordStartMs = System.currentTimeMillis()
                }
                is VideoRecordEvent.Finalize -> {
                    isRecording = false
                    recordingState.value = null
                    if (event.hasError()) {
                        toast("Video save nahi hua")
                    } else {
                        val uri = event.outputResults.outputUri
                        if (uri != Uri.EMPTY) lastPhotoUri = uri
                        toast("Video save ho gaya")
                    }
                }
            }
            }
        }.onFailure { toast("Video shuru nahi hua") }.getOrNull()
    }

    fun stopRecording() {
        runCatching { recordingState.value?.stop() }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        if (!cameraGranted) {
            // Permission denied / not yet asked: real explanation + real request.
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    "Camera",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    "Photo aur video lene ke liye camera ki permission chahiye. " +
                        "Video me awaaz ke liye microphone ki permission bhi mangi jayegi — " +
                        "wo na do to video bina awaaz ke banegi, photo phir bhi chalega.",
                    fontSize = 16.sp,
                    color = Color.White.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(24.dp))
                Button(
                    onClick = {
                        permissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.CAMERA,
                                Manifest.permission.RECORD_AUDIO,
                            )
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = IOS.Blue),
                ) {
                    Text("Allow Camera", color = Color.White, fontSize = 16.sp)
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    "Band karo",
                    fontSize = 16.sp,
                    color = IOS.Blue,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onBack() }
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
            return@Box
        }

        // Live preview + tap-to-focus.
        AndroidView(
            factory = { ctx ->
                PreviewView(ctx).apply {
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                    implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                    setOnTouchListener { view, event ->
                        if (event.action == MotionEvent.ACTION_DOWN) {
                            focusPoint = event.x to event.y
                            runCatching {
                                val point = meteringPointFactory.createPoint(event.x, event.y)
                                val action = FocusMeteringAction.Builder(point).build()
                                cameraState.value?.cameraControl?.startFocusAndMetering(action)
                            }
                            view.performClick()
                        }
                        true
                    }
                    previewViewState.value = this
                }
            },
            modifier = Modifier.fillMaxSize(),
        )

        // Tap-to-focus ring.
        val fp = focusPoint
        if (fp != null) {
            val density = LocalDensity.current
            val xDp = with(density) { fp.first.toDp() }
            val yDp = with(density) { fp.second.toDp() }
            Box(
                modifier = Modifier
                    .offset(x = xDp - 36.dp, y = yDp - 36.dp)
                    .size(72.dp)
                    .border(1.5.dp, IOS.Yellow, RoundedCornerShape(4.dp)),
            )
        }

        // Top bar: close, recording timer, flash.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable {
                        if (isRecording) stopRecording()
                        onBack()
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White)
            }
            Spacer(Modifier.weight(1f))
            if (isRecording) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black.copy(alpha = 0.55f))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(IOS.Red),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        formatDuration(recordElapsedSec),
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Spacer(Modifier.weight(1f))
            }
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable {
                        flashMode = when (flashMode) {
                            ImageCapture.FLASH_MODE_OFF -> ImageCapture.FLASH_MODE_ON
                            ImageCapture.FLASH_MODE_ON -> ImageCapture.FLASH_MODE_AUTO
                            else -> ImageCapture.FLASH_MODE_OFF
                        }
                        imageCaptureState.value?.flashMode = flashMode
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    when (flashMode) {
                        ImageCapture.FLASH_MODE_ON -> Icons.Filled.FlashOn
                        ImageCapture.FLASH_MODE_AUTO -> Icons.Filled.FlashAuto
                        else -> Icons.Filled.FlashOff
                    },
                    contentDescription = "Flash",
                    tint = if (flashMode == ImageCapture.FLASH_MODE_OFF) Color.White else IOS.Yellow,
                )
            }
        }

        // Bottom controls.
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.55f))
                .navigationBarsPadding()
                .padding(top = 10.dp, bottom = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Zoom 1x / 2x (real setZoomRatio).
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.18f))
                    .padding(3.dp),
            ) {
                for (z in listOf(1f, 2f)) {
                    val selected = zoomRatio == z
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(if (selected) Color.White else Color.Transparent)
                            .clickable {
                                zoomRatio = z
                                runCatching {
                                    cameraState.value?.cameraControl?.setZoomRatio(z)
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            if (z == 1f) "1x" else "2x",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) Color.Black else Color.White,
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))

            // Mode strip: VIDEO / PHOTO (iOS yellow selected).
            Row(horizontalArrangement = Arrangement.spacedBy(26.dp)) {
                for (m in CameraMode.values()) {
                    val selected = mode == m
                    Text(
                        m.name,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (selected) IOS.Yellow else Color.White.copy(alpha = 0.85f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(enabled = !isRecording) { mode = m }
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                    )
                }
            }
            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 36.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                // Last photo thumbnail -> Photos.
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White.copy(alpha = 0.18f))
                        .border(1.5.dp, Color.White, RoundedCornerShape(8.dp))
                        .clickable { onNavigate(Screen.PHOTOS) },
                    contentAlignment = Alignment.Center,
                ) {
                    val thumb = lastPhotoUri
                    if (thumb != null) {
                        AsyncImage(
                            model = thumb,
                            contentDescription = "Photos",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }

                // Shutter.
                Box(
                    modifier = Modifier
                        .size(74.dp)
                        .clip(CircleShape)
                        .border(4.dp, Color.White, CircleShape)
                        .clickable {
                            when (mode) {
                                CameraMode.PHOTO -> takePhoto()
                                CameraMode.VIDEO ->
                                    if (isRecording) stopRecording() else startRecording()
                            }
                        }
                        .padding(6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (mode == CameraMode.VIDEO && isRecording) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(IOS.Red),
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .background(if (mode == CameraMode.VIDEO) IOS.Red else Color.White),
                        )
                    }
                }

                // Flip camera.
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.18f))
                        .clickable(enabled = !isRecording) {
                            lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                                CameraSelector.LENS_FACING_FRONT
                            } else {
                                CameraSelector.LENS_FACING_BACK
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Filled.Cameraswitch,
                        contentDescription = "Flip camera",
                        tint = Color.White,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
        }
    }
}

private fun formatDuration(totalSec: Long): String {
    val m = totalSec / 60
    val s = totalSec % 60
    return String.format(Locale.US, "%02d:%02d", m, s)
}

/** Latest image in MediaStore (own captures are readable without extra permission on API 29+). */
private fun latestImageUri(context: android.content.Context): Uri? = runCatching {
    context.contentResolver.query(
        MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
        arrayOf(MediaStore.MediaColumns._ID),
        null,
        null,
        MediaStore.MediaColumns.DATE_ADDED + " DESC",
    )?.use { cursor ->
        if (cursor.moveToFirst()) {
            val id = cursor.getLong(0)
            Uri.withAppendedPath(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id.toString())
        } else {
            null
        }
    }
}.getOrNull()
