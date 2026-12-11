package com.preetjani.iphonesystem.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** iOS system colors (see THEME.md). Original implementation, iOS-inspired. */
object IOS {
    val Blue = Color(0xFF007AFF)
    val BlueDark = Color(0xFF0A84FF)
    val Green = Color(0xFF34C759)
    val GreenDark = Color(0xFF30D158)
    val Red = Color(0xFFFF3B30)
    val Orange = Color(0xFFFF9500)
    val Yellow = Color(0xFFFFCC00)
    val Purple = Color(0xFFAF52DE)
    val Pink = Color(0xFFFF2D55)
    val Teal = Color(0xFF5AC8FA)
    val Indigo = Color(0xFF5856D6)
    val Gray = Color(0xFF8E8E93)
    val Gray2 = Color(0xFFAEAEB2)
    val Gray3 = Color(0xFFC7C7CC)
    val Gray4 = Color(0xFFD1D1D6)
    val Gray5 = Color(0xFFE5E5EA)
    val Gray6 = Color(0xFFF2F2F7)
    val Label = Color(0xFF000000)
    val SecondaryLabel = Color(0x993C3C43)
    val Separator = Color(0x4A3C3C43)
    val CardDark = Color(0xFF1C1C1E)
    val ElevatedDark = Color(0xFF2C2C2E)
    val GlassLight = Color(0x47FFFFFF)
    val GlassBorder = Color(0x33FFFFFF)
}

private val LightScheme = lightColorScheme(
    primary = IOS.Blue,
    onPrimary = Color.White,
    secondary = IOS.Green,
    background = IOS.Gray6,
    onBackground = IOS.Label,
    surface = Color.White,
    onSurface = IOS.Label,
    surfaceVariant = IOS.Gray5,
    onSurfaceVariant = IOS.SecondaryLabel,
    error = IOS.Red,
    outline = IOS.Gray3,
)

private val DarkScheme = darkColorScheme(
    primary = IOS.BlueDark,
    onPrimary = Color.White,
    secondary = IOS.GreenDark,
    background = Color.Black,
    onBackground = Color.White,
    surface = IOS.CardDark,
    onSurface = Color.White,
    surfaceVariant = IOS.ElevatedDark,
    onSurfaceVariant = IOS.Gray2,
    error = Color(0xFFFF453A),
    outline = Color(0xFF38383A),
)

private val IOSTypography = Typography(
    displayLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 34.sp),
    headlineMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 28.sp),
    titleLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 20.sp),
    titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 17.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 17.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 15.sp),
    bodySmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 13.sp),
    labelSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 12.sp),
)

@Composable
fun IPhoneSystemTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkScheme else LightScheme,
        typography = IOSTypography,
        content = content,
    )
}
