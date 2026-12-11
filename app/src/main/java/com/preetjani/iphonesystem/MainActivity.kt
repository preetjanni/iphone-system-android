package com.preetjani.iphonesystem

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import com.preetjani.iphonesystem.feature.AppStoreScreen
import com.preetjani.iphonesystem.feature.BrowserScreen
import com.preetjani.iphonesystem.feature.CalculatorScreen
import com.preetjani.iphonesystem.feature.CalendarScreen
import com.preetjani.iphonesystem.feature.CameraScreen
import com.preetjani.iphonesystem.feature.ClockScreen
import com.preetjani.iphonesystem.feature.ControlCenter
import com.preetjani.iphonesystem.feature.FilesScreen
import com.preetjani.iphonesystem.feature.HomeScreen
import com.preetjani.iphonesystem.feature.NotesScreen
import com.preetjani.iphonesystem.feature.PhoneScreen
import com.preetjani.iphonesystem.feature.PhotosScreen
import com.preetjani.iphonesystem.feature.RemindersScreen
import com.preetjani.iphonesystem.feature.SettingsScreen
import com.preetjani.iphonesystem.feature.VoiceMemosScreen
import com.preetjani.iphonesystem.feature.WeatherScreen
import com.preetjani.iphonesystem.ui.IPhoneSystemTheme
import com.preetjani.iphonesystem.util.Alarms

enum class Screen {
    HOME, STORE, CAMERA, BROWSER, PHONE, PHOTOS, SETTINGS, CALCULATOR,
    CLOCK, CALENDAR, NOTES, WEATHER, REMINDERS, MEMOS, FILES,
}

class MainActivity : ComponentActivity() {
    private var homeResetSignal = mutableStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        Alarms.ensureChannels(this)
        val startScreen = intent?.getStringExtra("open_screen")
            ?.let { runCatching { Screen.valueOf(it) }.getOrNull() } ?: Screen.HOME
        setContent {
            IPhoneSystemTheme {
                AppRoot(startScreen, homeResetSignal.value)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        // Pressing Home while already home: return to home screen like iPhone.
        homeResetSignal.value++
    }
}

@Composable
private fun AppRoot(startScreen: Screen, homeResetSignal: Int) {
    var screen by remember { mutableStateOf(startScreen) }
    var controlCenterOpen by remember { mutableStateOf(false) }
    var lastReset by remember { mutableStateOf(homeResetSignal) }
    if (homeResetSignal != lastReset) {
        lastReset = homeResetSignal
        screen = Screen.HOME
        controlCenterOpen = false
    }

    val navigate: (Screen) -> Unit = { screen = it; controlCenterOpen = false }
    val back: () -> Unit = { screen = Screen.HOME }

    BackHandler(enabled = controlCenterOpen) { controlCenterOpen = false }
    BackHandler(enabled = !controlCenterOpen && screen != Screen.HOME) { back() }
    // On HOME, back does nothing (iPhone behaviour).

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        when (screen) {
            Screen.HOME -> HomeScreen(
                onNavigate = navigate,
                onOpenControlCenter = { controlCenterOpen = true },
            )
            Screen.STORE -> AppStoreScreen(onNavigate = navigate, onBack = back)
            Screen.CAMERA -> CameraScreen(onNavigate = navigate, onBack = back)
            Screen.BROWSER -> BrowserScreen(onNavigate = navigate, onBack = back)
            Screen.PHONE -> PhoneScreen(onNavigate = navigate, onBack = back)
            Screen.PHOTOS -> PhotosScreen(onNavigate = navigate, onBack = back)
            Screen.SETTINGS -> SettingsScreen(onNavigate = navigate, onBack = back)
            Screen.CALCULATOR -> CalculatorScreen(onNavigate = navigate, onBack = back)
            Screen.CLOCK -> ClockScreen(onNavigate = navigate, onBack = back)
            Screen.CALENDAR -> CalendarScreen(onNavigate = navigate, onBack = back)
            Screen.NOTES -> NotesScreen(onNavigate = navigate, onBack = back)
            Screen.WEATHER -> WeatherScreen(onNavigate = navigate, onBack = back)
            Screen.REMINDERS -> RemindersScreen(onNavigate = navigate, onBack = back)
            Screen.MEMOS -> VoiceMemosScreen(onNavigate = navigate, onBack = back)
            Screen.FILES -> FilesScreen(onNavigate = navigate, onBack = back)
        }

        AnimatedVisibility(
            visible = controlCenterOpen,
            enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
        ) {
            ControlCenter(
                onNavigate = navigate,
                onClose = { controlCenterOpen = false },
            )
        }
    }
}
