package com.preetjani.iphonesystem.feature

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AirplanemodeActive
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoNotDisturb
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.ScreenLockRotation
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.preetjani.iphonesystem.Screen
import com.preetjani.iphonesystem.ui.BatteryGlyph
import com.preetjani.iphonesystem.ui.GlassPanel
import com.preetjani.iphonesystem.ui.IOS
import com.preetjani.iphonesystem.ui.IOSAppIcon
import com.preetjani.iphonesystem.ui.IOSIconTile
import com.preetjani.iphonesystem.util.SystemActions
import kotlinx.coroutines.delay

private fun sliderFraction(y: Float, heightPx: Int): Float =
    if (heightPx <= 0) 0f else (1f - y / heightPx.toFloat()).coerceIn(0f, 1f)

private fun toast(context: Context, message: String) {
    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
}

@Composable
fun ControlCenter(onNavigate: (Screen) -> Unit, onClose: () -> Unit) {
    val context = LocalContext.current

    var airplaneOn by remember { mutableStateOf(SystemActions.isAirplaneModeOn(context)) }
    var mobileDataOn by remember { mutableStateOf(SystemActions.isMobileDataConnected(context)) }
    var wifiOn by remember { mutableStateOf(SystemActions.isWifiEnabled(context)) }
    var bluetoothOn by remember { mutableStateOf(SystemActions.isBluetoothEnabled(context)) }
    var torchOn by remember { mutableStateOf(SystemActions.isTorchOn()) }
    var rotationLocked by remember { mutableStateOf(SystemActions.isRotationLocked(context)) }
    var dndOn by remember { mutableStateOf(SystemActions.isDndOn(context)) }
    var canWrite by remember { mutableStateOf(SystemActions.canWriteSettings(context)) }
    var battery by remember { mutableStateOf(SystemActions.batteryPercent(context)) }
    var charging by remember { mutableStateOf(SystemActions.isCharging(context)) }
    var brightnessValue by remember { mutableStateOf(SystemActions.brightness(context)) }
    var volumeValue by remember { mutableStateOf(SystemActions.volumeFraction(context)) }
    var brightnessDragging by remember { mutableStateOf(false) }
    var volumeDragging by remember { mutableStateOf(false) }
    var lastGrantRequestAt by remember { mutableStateOf(0L) }

    fun refresh() {
        airplaneOn = SystemActions.isAirplaneModeOn(context)
        mobileDataOn = SystemActions.isMobileDataConnected(context)
        wifiOn = SystemActions.isWifiEnabled(context)
        bluetoothOn = SystemActions.isBluetoothEnabled(context)
        torchOn = SystemActions.isTorchOn()
        rotationLocked = SystemActions.isRotationLocked(context)
        dndOn = SystemActions.isDndOn(context)
        canWrite = SystemActions.canWriteSettings(context)
        battery = SystemActions.batteryPercent(context)
        charging = SystemActions.isCharging(context)
        if (!brightnessDragging) brightnessValue = SystemActions.brightness(context)
        if (!volumeDragging) volumeValue = SystemActions.volumeFraction(context)
    }

    // Keep states live while the panel is open, so returning from a system
    // panel (Wi-Fi, Bluetooth, …) shows the new state immediately.
    LaunchedEffect(Unit) {
        refresh()
        while (true) {
            delay(2_000)
            refresh()
        }
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refresh()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val closeAction by rememberUpdatedState(onClose)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.55f))
            .pointerInput(Unit) {
                var totalDrag = 0f
                var fired = false
                detectVerticalDragGestures(
                    onDragStart = {
                        totalDrag = 0f
                        fired = false
                    },
                    onVerticalDrag = { change, dragAmount ->
                        totalDrag += dragAmount
                        if (!fired && totalDrag < -70f) {
                            fired = true
                            closeAction()
                        }
                        change.consume()
                    },
                )
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { onClose() }
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        GlassPanel(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { /* consume taps so the panel does not close */ },
            radius = 32.dp,
        ) {
            Column(
                modifier = Modifier
                    .heightIn(max = 760.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Control Center",
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.22f))
                            .clickable { onClose() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = "Close Control Center",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))

                // ---- Toggle grid: every toggle is real. ----
                Row(modifier = Modifier.fillMaxWidth()) {
                    ToggleItem(
                        label = "Airplane",
                        glyph = Icons.Filled.AirplanemodeActive,
                        active = airplaneOn,
                        activeColor = IOS.Orange,
                        modifier = Modifier.weight(1f),
                    ) { SystemActions.openAirplaneSettings(context) }
                    ToggleItem(
                        label = "Mobile Data",
                        glyph = Icons.Filled.SignalCellularAlt,
                        active = mobileDataOn,
                        activeColor = IOS.Green,
                        modifier = Modifier.weight(1f),
                    ) { SystemActions.openInternetPanel(context) }
                    ToggleItem(
                        label = "Wi-Fi",
                        glyph = Icons.Filled.Wifi,
                        active = wifiOn,
                        activeColor = IOS.Blue,
                        modifier = Modifier.weight(1f),
                    ) { SystemActions.openWifiPanel(context) }
                    ToggleItem(
                        label = "Bluetooth",
                        glyph = Icons.Filled.Bluetooth,
                        active = bluetoothOn,
                        activeColor = IOS.Blue,
                        modifier = Modifier.weight(1f),
                    ) { SystemActions.openBluetoothSettings(context) }
                }
                Spacer(Modifier.height(16.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    ToggleItem(
                        label = "Torch",
                        glyph = Icons.Filled.FlashlightOn,
                        active = torchOn,
                        activeColor = Color.White,
                        activeGlyphColor = Color.Black,
                        modifier = Modifier.weight(1f),
                    ) {
                        if (SystemActions.setTorch(context, !torchOn)) {
                            refresh()
                        } else {
                            toast(context, "Torch nahi chala")
                        }
                    }
                    ToggleItem(
                        label = "Rotation",
                        glyph = Icons.Filled.ScreenLockRotation,
                        active = rotationLocked,
                        activeColor = IOS.Red,
                        modifier = Modifier.weight(1f),
                    ) {
                        if (!SystemActions.canWriteSettings(context)) {
                            toast(context, "Rotation lock ke liye permission do")
                            SystemActions.requestWriteSettings(context)
                        } else if (
                            SystemActions.setRotationLocked(context, !rotationLocked)
                        ) {
                            refresh()
                        } else {
                            toast(context, "Rotation lock nahi badla")
                        }
                    }
                    ToggleItem(
                        label = "Do Not Disturb",
                        glyph = Icons.Filled.DoNotDisturb,
                        active = dndOn,
                        activeColor = IOS.Indigo,
                        modifier = Modifier.weight(1f),
                    ) {
                        if (!SystemActions.hasDndAccess(context)) {
                            toast(context, "Do Not Disturb ke liye permission do")
                            SystemActions.requestDndAccess(context)
                        } else if (SystemActions.setDnd(context, !dndOn)) {
                            refresh()
                        } else {
                            toast(context, "Do Not Disturb nahi badla")
                        }
                    }
                    Spacer(Modifier.weight(1f))
                }

                Spacer(Modifier.height(22.dp))

                // ---- Brightness / volume sliders + battery card ----
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    VerticalSlider(
                        label = "Brightness",
                        glyph = Icons.Filled.BrightnessHigh,
                        value = brightnessValue,
                        enabledNote = if (canWrite) null else "Permission chahiye",
                        onDragStateChange = { brightnessDragging = it },
                        onValueChange = { fraction ->
                            if (!SystemActions.canWriteSettings(context)) {
                                val now = System.currentTimeMillis()
                                if (now - lastGrantRequestAt > 3_000) {
                                    lastGrantRequestAt = now
                                    toast(
                                        context,
                                        "Brightness badalne ke liye permission do",
                                    )
                                    SystemActions.requestWriteSettings(context)
                                }
                            } else if (SystemActions.setBrightness(context, fraction)) {
                                brightnessValue = fraction
                            }
                        },
                    )
                    VerticalSlider(
                        label = "Volume",
                        glyph = Icons.Filled.VolumeUp,
                        value = volumeValue,
                        enabledNote = null,
                        onDragStateChange = { volumeDragging = it },
                        onValueChange = { fraction ->
                            volumeValue = fraction
                            SystemActions.setVolumeFraction(context, fraction)
                        },
                    )
                    // Battery card — real percentage and charging state.
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(180.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(Color.White.copy(alpha = 0.18f))
                            .padding(16.dp),
                    ) {
                        Column {
                            BatteryGlyph(
                                percent = if (battery >= 0) battery else 0,
                                charging = charging,
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                if (battery >= 0) "$battery%" else "—",
                                color = Color.White,
                                fontSize = 30.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                if (charging) "Charging ho raha hai" else "Battery",
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 13.sp,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(22.dp))

                // ---- Shortcuts ----
                Row(modifier = Modifier.fillMaxWidth()) {
                    ShortcutItem(
                        label = "Calculator",
                        glyph = Icons.Filled.Calculate,
                        colors = listOf(Color(0xFF2C2C2E), Color.Black),
                        glyphColor = IOS.Orange,
                        modifier = Modifier.weight(1f),
                    ) {
                        onClose()
                        onNavigate(Screen.CALCULATOR)
                    }
                    ShortcutItem(
                        label = "Camera",
                        glyph = Icons.Filled.PhotoCamera,
                        colors = listOf(IOS.Gray3, IOS.Gray),
                        modifier = Modifier.weight(1f),
                    ) {
                        onClose()
                        onNavigate(Screen.CAMERA)
                    }
                    ShortcutItem(
                        label = "Clock",
                        glyph = Icons.Filled.AccessTime,
                        colors = listOf(Color(0xFF2C2C2E), Color.Black),
                        modifier = Modifier.weight(1f),
                    ) {
                        onClose()
                        onNavigate(Screen.CLOCK)
                    }
                    ShortcutItem(
                        label = "Photos",
                        glyph = Icons.Filled.PhotoLibrary,
                        colors = listOf(Color.White, IOS.Gray5),
                        glyphColor = IOS.Pink,
                        modifier = Modifier.weight(1f),
                    ) {
                        onClose()
                        onNavigate(Screen.PHOTOS)
                    }
                }

                Spacer(Modifier.height(18.dp))

                Text(
                    "Wi-Fi, Bluetooth, Airplane aur Mobile Data Android ke " +
                        "system panel se on/off hote hain.",
                    color = Color.White.copy(alpha = 0.75f),
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun ToggleItem(
    label: String,
    glyph: ImageVector,
    active: Boolean,
    activeColor: Color,
    modifier: Modifier = Modifier,
    activeGlyphColor: Color = Color.White,
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(58.dp)
                .clip(CircleShape)
                .background(
                    if (active) activeColor else Color.White.copy(alpha = 0.18f)
                )
                .clickable { onClick() },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                glyph,
                contentDescription = label,
                tint = if (active) activeGlyphColor else Color.White,
                modifier = Modifier.size(27.dp),
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            label,
            color = Color.White,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        Text(
            if (active) "On" else "Off",
            color = Color.White.copy(alpha = 0.7f),
            fontSize = 10.sp,
        )
    }
}

@Composable
private fun VerticalSlider(
    label: String,
    glyph: ImageVector,
    value: Float,
    enabledNote: String?,
    onDragStateChange: (Boolean) -> Unit,
    onValueChange: (Float) -> Unit,
) {
    val fraction = value.coerceIn(0f, 1f)
    val changeAction by rememberUpdatedState(onValueChange)
    val dragStateAction by rememberUpdatedState(onDragStateChange)

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .width(64.dp)
                .height(180.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Color.White.copy(alpha = 0.18f))
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        changeAction(sliderFraction(offset.y, size.height))
                    }
                }
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            dragStateAction(true)
                            changeAction(sliderFraction(offset.y, size.height))
                        },
                        onDragEnd = { dragStateAction(false) },
                        onDragCancel = { dragStateAction(false) },
                        onDrag = { change, _ ->
                            changeAction(
                                sliderFraction(change.position.y, size.height)
                            )
                            change.consume()
                        },
                    )
                },
        ) {
            // Filled portion from the bottom.
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height((180f * fraction).dp)
                    .background(Color.White.copy(alpha = 0.92f))
            )
            Icon(
                glyph,
                contentDescription = label,
                tint = if (fraction > 0.12f) Color.Black else Color.White,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 14.dp)
                    .size(24.dp),
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(label, color = Color.White, fontSize = 12.sp)
        Text(
            enabledNote ?: "${(fraction * 100).toInt()}%",
            color = Color.White.copy(alpha = 0.75f),
            fontSize = 11.sp,
        )
    }
}

@Composable
private fun ShortcutItem(
    label: String,
    glyph: ImageVector,
    colors: List<Color>,
    modifier: Modifier = Modifier,
    glyphColor: Color = Color.White,
    onClick: () -> Unit,
) {
    Box(modifier, contentAlignment = Alignment.Center) {
        IOSAppIcon(label = label, modifier = Modifier.clickable { onClick() }) {
            IOSIconTile(glyph, colors, glyphColor = glyphColor)
        }
    }
}
