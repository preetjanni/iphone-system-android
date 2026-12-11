package com.preetjani.iphonesystem.feature

import android.Manifest
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AirplanemodeActive
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.preetjani.iphonesystem.LockService
import com.preetjani.iphonesystem.RustBridge
import com.preetjani.iphonesystem.Screen
import com.preetjani.iphonesystem.data.Prefs
import com.preetjani.iphonesystem.ui.IOS
import com.preetjani.iphonesystem.ui.IOSGroup
import com.preetjani.iphonesystem.ui.IOSHeader
import com.preetjani.iphonesystem.ui.IOSRow
import com.preetjani.iphonesystem.ui.IOSRowDivider
import com.preetjani.iphonesystem.ui.IOSSwitchRow
import com.preetjani.iphonesystem.util.SystemActions
import com.preetjani.iphonesystem.util.hasPermission
import com.preetjani.iphonesystem.util.rememberPermissionState

private fun openSystemSettings(context: Context, action: String, fallback: String? = null) {
    val intent = Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    val resolves = context.packageManager.resolveActivity(
        intent, PackageManager.MATCH_DEFAULT_ONLY
    ) != null
    val target = if (resolves || fallback == null) intent
    else Intent(fallback).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(target) }
        .onFailure {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }
}

private fun isDefaultHomeApp(context: Context): Boolean {
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
    val resolved = context.packageManager.resolveActivity(
        intent, PackageManager.MATCH_DEFAULT_ONLY
    )
    return resolved?.activityInfo?.packageName == context.packageName
}

@Composable
fun SettingsScreen(onNavigate: (Screen) -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    var refreshTick by remember { mutableIntStateOf(0) }
    var showAbout by remember { mutableStateOf(false) }
    var wallpaperUri by remember { mutableStateOf(Prefs.wallpaperUri(context)) }
    var lockEnabled by remember { mutableStateOf(Prefs.lockScreenEnabled(context)) }
    var pendingLockEnable by remember { mutableStateOf(false) }

    fun enableLockScreen() {
        Prefs.setLockScreenEnabled(context, true)
        lockEnabled = true
        pendingLockEnable = false
        runCatching {
            context.startForegroundService(Intent(context, LockService::class.java))
        }
    }

    // Re-read real system state whenever we come back from a settings page.
    // If the user just granted overlay permission, finish enabling the lock.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshTick++
                wallpaperUri = Prefs.wallpaperUri(context)
                lockEnabled = Prefs.lockScreenEnabled(context)
                if (pendingLockEnable && Settings.canDrawOverlays(context)) {
                    enableLockScreen()
                    Toast.makeText(context, "Lock screen on ho gaya", Toast.LENGTH_SHORT).show()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val wallpaperPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            Prefs.setWallpaperUri(context, uri.toString())
            wallpaperUri = uri.toString()
            Toast.makeText(context, "Wallpaper lag gaya", Toast.LENGTH_SHORT).show()
        }
    }

    val roleLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { refreshTick++ }

    // Reading refreshTick makes every value below re-read real system state.
    val tick = refreshTick
    val airplaneOn = remember(tick) { SystemActions.isAirplaneModeOn(context) }
    val wifiConnected = remember(tick) { SystemActions.isWifiConnected(context) }
    val wifiEnabled = remember(tick) { SystemActions.isWifiEnabled(context) }
    val bluetoothOn = remember(tick) { SystemActions.isBluetoothEnabled(context) }
    val mobileConnected = remember(tick) { SystemActions.isMobileDataConnected(context) }
    val defaultHome = remember(tick) { isDefaultHomeApp(context) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
    ) {
        IOSHeader(title = "Settings", onBack = onBack)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = 32.dp),
        ) {
            // ---- Profile card ----
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .clickable { showAbout = true }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier.size(60.dp).clip(CircleShape).background(IOS.Gray2),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "PJ",
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Preet Jani",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        "iPhone System",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                androidx.compose.material3.Icon(
                    Icons.Filled.ChevronRight,
                    contentDescription = null,
                    tint = IOS.Gray3,
                )
            }

            // ---- Connectivity (real state, real system panels) ----
            IOSGroup {
                IOSRow(
                    title = "Airplane Mode",
                    value = if (airplaneOn) "On" else "Off",
                    icon = Icons.Filled.AirplanemodeActive,
                    iconColors = listOf(IOS.Orange, Color(0xFFD97A00)),
                    onClick = { SystemActions.openAirplaneSettings(context) },
                )
                IOSRowDivider()
                IOSRow(
                    title = "Wi-Fi",
                    value = when {
                        wifiConnected -> "Connected"
                        wifiEnabled -> "On"
                        else -> "Off"
                    },
                    icon = Icons.Filled.Wifi,
                    iconColors = listOf(IOS.Blue, Color(0xFF0055CC)),
                    onClick = { SystemActions.openWifiPanel(context) },
                )
                IOSRowDivider()
                IOSRow(
                    title = "Bluetooth",
                    value = if (bluetoothOn) "On" else "Off",
                    icon = Icons.Filled.Bluetooth,
                    iconColors = listOf(IOS.Blue, IOS.Indigo),
                    onClick = { SystemActions.openBluetoothSettings(context) },
                )
                IOSRowDivider()
                IOSRow(
                    title = "Mobile Data",
                    value = if (mobileConnected) "Connected" else "Not connected",
                    icon = Icons.Filled.SignalCellularAlt,
                    iconColors = listOf(IOS.Green, Color(0xFF248A3D)),
                    onClick = { SystemActions.openInternetPanel(context) },
                )
            }

            // ---- System settings pages ----
            IOSGroup {
                IOSRow(
                    title = "Notifications",
                    icon = Icons.Filled.Notifications,
                    iconColors = listOf(IOS.Red, Color(0xFFD92B20)),
                    onClick = {
                        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        runCatching { context.startActivity(intent) }
                            .onFailure { openSystemSettings(context, Settings.ACTION_SETTINGS) }
                    },
                )
                IOSRowDivider()
                IOSRow(
                    title = "Sounds",
                    icon = Icons.Filled.VolumeUp,
                    iconColors = listOf(IOS.Pink, Color(0xFFD92B4F)),
                    onClick = { openSystemSettings(context, Settings.ACTION_SOUND_SETTINGS) },
                )
                IOSRowDivider()
                IOSRow(
                    title = "Display & Brightness",
                    icon = Icons.Filled.Brightness6,
                    iconColors = listOf(IOS.Blue, IOS.Teal),
                    onClick = { openSystemSettings(context, Settings.ACTION_DISPLAY_SETTINGS) },
                )
                IOSRowDivider()
                IOSRow(
                    title = "Battery",
                    icon = Icons.Filled.BatteryFull,
                    iconColors = listOf(IOS.Green, Color(0xFF248A3D)),
                    onClick = {
                        openSystemSettings(
                            context,
                            Settings.ACTION_BATTERY_SAVER_SETTINGS,
                            fallback = Settings.ACTION_SETTINGS,
                        )
                    },
                )
                IOSRowDivider()
                IOSRow(
                    title = "Privacy",
                    icon = Icons.Filled.Lock,
                    iconColors = listOf(IOS.Indigo, IOS.Purple),
                    onClick = { openSystemSettings(context, Settings.ACTION_PRIVACY_SETTINGS) },
                )
            }

            // ---- iPhone System options ----
            IOSGroup(header = "iPhone System") {
                IOSRow(
                    title = "Wallpaper",
                    value = if (wallpaperUri.isNotEmpty()) "Set" else "Not set",
                    icon = Icons.Filled.Wallpaper,
                    iconColors = listOf(IOS.Teal, IOS.Blue),
                    onClick = {
                        wallpaperPicker.launch(
                            PickVisualMediaRequest(
                                ActivityResultContracts.PickVisualMedia.ImageOnly
                            )
                        )
                    },
                )
                if (wallpaperUri.isNotEmpty()) {
                    IOSRowDivider()
                    IOSRow(
                        title = "Remove Wallpaper",
                        titleColor = IOS.Red,
                        showChevron = false,
                        onClick = {
                            runCatching {
                                context.contentResolver.releasePersistableUriPermission(
                                    Uri.parse(wallpaperUri),
                                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                                )
                            }
                            Prefs.setWallpaperUri(context, "")
                            wallpaperUri = ""
                            Toast.makeText(
                                context, "Wallpaper hat gaya", Toast.LENGTH_SHORT
                            ).show()
                        },
                    )
                }
                IOSRowDivider()
                IOSSwitchRow(
                    title = "Lock Screen",
                    checked = lockEnabled,
                    onCheckedChange = { wantOn ->
                        if (wantOn) {
                            if (Settings.canDrawOverlays(context)) {
                                enableLockScreen()
                            } else {
                                // Do not enable until overlay permission is granted;
                                // ON_RESUME above re-checks and finishes the job.
                                pendingLockEnable = true
                                Toast.makeText(
                                    context,
                                    "Pehle \"dusre apps ke upar dikhane\" ki permission do",
                                    Toast.LENGTH_LONG,
                                ).show()
                                runCatching {
                                    context.startActivity(
                                        Intent(
                                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                            Uri.parse("package:" + context.packageName),
                                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }
                            }
                        } else {
                            pendingLockEnable = false
                            Prefs.setLockScreenEnabled(context, false)
                            lockEnabled = false
                            runCatching {
                                context.stopService(Intent(context, LockService::class.java))
                            }
                        }
                    },
                    icon = Icons.Filled.Lock,
                    iconColors = listOf(IOS.Gray, Color(0xFF636366)),
                )
                IOSRowDivider()
                IOSRow(
                    title = "Default Home App",
                    value = if (defaultHome) "iPhone System" else "Not set",
                    icon = Icons.Filled.Home,
                    iconColors = listOf(IOS.Orange, IOS.Pink),
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            val roleManager = context.getSystemService(RoleManager::class.java)
                            if (roleManager != null &&
                                roleManager.isRoleAvailable(RoleManager.ROLE_HOME) &&
                                !roleManager.isRoleHeld(RoleManager.ROLE_HOME)
                            ) {
                                runCatching {
                                    roleLauncher.launch(
                                        roleManager.createRequestRoleIntent(
                                            RoleManager.ROLE_HOME
                                        )
                                    )
                                }.onFailure {
                                    openSystemSettings(context, "android.settings.HOME_SETTINGS")
                                }
                            } else if (roleManager != null &&
                                roleManager.isRoleHeld(RoleManager.ROLE_HOME)
                            ) {
                                Toast.makeText(
                                    context,
                                    "iPhone System pehle se hi default home app hai",
                                    Toast.LENGTH_SHORT,
                                ).show()
                            } else {
                                openSystemSettings(context, "android.settings.HOME_SETTINGS")
                            }
                        } else {
                            openSystemSettings(context, "android.settings.HOME_SETTINGS")
                        }
                    },
                )
            }
            Text(
                "Android me asli lock (PIN/fingerprint) phone ka hi rahega, " +
                    "ye sirf iPhone jaisi screen hai.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 32.dp, vertical = 8.dp),
            )

            // ---- Permissions (real status; tap requests or opens app settings) ----
            IOSGroup(header = "Permissions") {
                PermissionRow(
                    title = "Camera",
                    permission = Manifest.permission.CAMERA,
                    icon = Icons.Filled.CameraAlt,
                    iconColors = listOf(IOS.Gray, Color(0xFF636366)),
                    refreshTick = tick,
                )
                IOSRowDivider()
                PermissionRow(
                    title = "Contacts",
                    permission = Manifest.permission.READ_CONTACTS,
                    icon = Icons.Filled.Contacts,
                    iconColors = listOf(IOS.Gray, Color(0xFF636366)),
                    refreshTick = tick,
                )
                IOSRowDivider()
                PermissionRow(
                    title = "Photos",
                    permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        Manifest.permission.READ_MEDIA_IMAGES
                    } else {
                        Manifest.permission.READ_EXTERNAL_STORAGE
                    },
                    icon = Icons.Filled.Image,
                    iconColors = listOf(IOS.Pink, IOS.Purple),
                    refreshTick = tick,
                )
                IOSRowDivider()
                PermissionRow(
                    title = "Microphone",
                    permission = Manifest.permission.RECORD_AUDIO,
                    icon = Icons.Filled.Mic,
                    iconColors = listOf(IOS.Orange, IOS.Red),
                    refreshTick = tick,
                )
                IOSRowDivider()
                PermissionRow(
                    title = "Location",
                    permission = Manifest.permission.ACCESS_FINE_LOCATION,
                    icon = Icons.Filled.LocationOn,
                    iconColors = listOf(IOS.Blue, IOS.Teal),
                    refreshTick = tick,
                )
                IOSRowDivider()
                PermissionRow(
                    title = "Calendar",
                    permission = Manifest.permission.READ_CALENDAR,
                    icon = Icons.Filled.CalendarMonth,
                    iconColors = listOf(IOS.Red, IOS.Orange),
                    refreshTick = tick,
                )
                IOSRowDivider()
                IOSRow(
                    title = "App Settings",
                    subtitle = "Saari permissions system settings me",
                    icon = Icons.Filled.Info,
                    iconColors = listOf(IOS.Gray, Color(0xFF636366)),
                    onClick = {
                        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                            .setData(Uri.parse("package:" + context.packageName))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        runCatching { context.startActivity(intent) }
                    },
                )
            }

            // ---- About ----
            IOSGroup {
                IOSRow(
                    title = "About",
                    value = "1.0",
                    icon = Icons.Filled.Info,
                    iconColors = listOf(IOS.Gray, Color(0xFF636366)),
                    onClick = { showAbout = true },
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (showAbout) {
        AlertDialog(
            onDismissRequest = { showAbout = false },
            title = { Text("iPhone System") },
            text = {
                Column {
                    Text("Developer: Preet Jani")
                    Text("Version: 1.0")
                    Text("Core: ${RustBridge.version()}")
                    Text(
                        "Rust native loaded: " +
                            if (RustBridge.isNativeLoaded) "Yes" else "No (Kotlin fallback chal raha hai)"
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Ye Android phone par iPhone jaisa look deta hai. " +
                            "Asli iPhone apps Android par nahi chal sakte."
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showAbout = false }) { Text("OK") }
            },
        )
    }
}

@Composable
private fun PermissionRow(
    title: String,
    permission: String,
    icon: ImageVector,
    iconColors: List<Color>,
    refreshTick: Int,
) {
    val context = LocalContext.current
    val (granted, request) = rememberPermissionState(permission)
    // Re-check after returning from system settings.
    val rechecked = remember(refreshTick, permission) {
        hasPermission(context, permission)
    }
    val reallyGranted = granted || rechecked
    IOSRow(
        title = title,
        value = if (reallyGranted) "Granted" else "Not granted",
        icon = icon,
        iconColors = iconColors,
        onClick = {
            if (reallyGranted) {
                // Already granted: system app settings is where it can be changed.
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                    .setData(Uri.parse("package:" + context.packageName))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                runCatching { context.startActivity(intent) }
            } else {
                request()
            }
        },
    )
}
