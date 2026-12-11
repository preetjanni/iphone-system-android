package com.preetjani.iphonesystem

import android.app.KeyguardManager
import android.app.Notification
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.core.view.WindowCompat
import com.preetjani.iphonesystem.data.Prefs
import com.preetjani.iphonesystem.feature.WallpaperBackground
import com.preetjani.iphonesystem.ui.BatteryGlyph
import com.preetjani.iphonesystem.ui.IPhoneSystemTheme
import com.preetjani.iphonesystem.util.Alarms
import com.preetjani.iphonesystem.util.SystemActions
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** iPhone-look lock screen. Android does not allow replacing the secure
 *  keyguard without root, so swipe-up dismisses this screen and the device
 *  PIN/fingerprint (if set) still protects the phone. */
class LockActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }
        setContent {
            IPhoneSystemTheme(darkTheme = true) {
                LockScreenContent(
                    onUnlock = {
                        val km = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
                        if (km.isKeyguardLocked) {
                            km.requestDismissKeyguard(this, null)
                        }
                        finish()
                    },
                    onOpenCamera = {
                        startActivity(
                            Intent(this, MainActivity::class.java)
                                .putExtra("open_screen", Screen.CAMERA.name)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                        finish()
                    },
                )
            }
        }
    }
}

@Composable
fun LockScreenContent(onUnlock: () -> Unit, onOpenCamera: () -> Unit) {
    val context = LocalContext.current
    var now by remember { mutableStateOf(Date()) }
    var torchOn by remember { mutableStateOf(SystemActions.isTorchOn()) }
    var dragTotal by remember { mutableStateOf(0f) }
    LaunchedEffect(Unit) {
        while (true) {
            now = Date()
            delay(1000)
        }
    }
    val timeFormat = remember { SimpleDateFormat("h:mm", Locale.getDefault()) }
    val dateFormat = remember { SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragEnd = { if (dragTotal < -120f) onUnlock(); dragTotal = 0f },
                    onVerticalDrag = { _, amount -> dragTotal += amount },
                )
            },
    ) {
        WallpaperBackground(modifier = Modifier.fillMaxSize())
        Column(
            modifier = Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val percent = SystemActions.batteryPercent(context)
                if (percent >= 0) {
                    Text("$percent%", color = Color.White, fontSize = 14.sp)
                    Spacer(Modifier.size(6.dp))
                    BatteryGlyph(percent, SystemActions.isCharging(context))
                }
            }
            Spacer(Modifier.height(48.dp))
            Text(dateFormat.format(now), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Medium)
            Text(timeFormat.format(now), color = Color.White, fontSize = 84.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(if (torchOn) Color.White else Color.Black.copy(alpha = 0.35f))
                        .clickable {
                            val target = !torchOn
                            if (SystemActions.setTorch(context, target)) torchOn = target
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (torchOn) Icons.Filled.FlashlightOn else Icons.Filled.FlashlightOff,
                        contentDescription = "Torch",
                        tint = if (torchOn) Color.Black else Color.White,
                        modifier = Modifier.size(26.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.35f))
                        .clickable { onOpenCamera() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Filled.PhotoCamera,
                        contentDescription = "Camera",
                        tint = Color.White,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
            Spacer(Modifier.height(28.dp))
            Box(
                modifier = Modifier
                    .size(width = 140.dp, height = 5.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.9f)),
            )
            Spacer(Modifier.height(10.dp))
        }
    }
}

/** Foreground service: shows the lock screen when the screen turns on. */
class LockService : Service() {
    private var receiver: BroadcastReceiver? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        Alarms.ensureChannels(this)
        val notification: Notification = NotificationCompat.Builder(this, "lock")
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("iPhone System lock screen is on")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .build()
        startForeground(3001, notification)
        receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                if (intent.action == Intent.ACTION_SCREEN_ON &&
                    Prefs.lockScreenEnabled(context)
                ) {
                    context.startActivity(
                        Intent(context, LockActivity::class.java)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
            }
        }
        registerReceiver(receiver, IntentFilter(Intent.ACTION_SCREEN_ON))
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onDestroy() {
        receiver?.let { runCatching { unregisterReceiver(it) } }
        super.onDestroy()
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            Alarms.rescheduleAll(context)
            if (Prefs.lockScreenEnabled(context)) {
                runCatching {
                    context.startForegroundService(Intent(context, LockService::class.java))
                }
            }
        }
    }
}
