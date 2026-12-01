package com.sail.carlauncher.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object OemColors {
    val Background = Color(0xFF090E1A)
    val Surface = Color(0xFF111B33)
    val SurfaceElevated = Color(0xFF182442)
    val RoyalBlue = Color(0xFF1D4ED8)
    val RoyalGold = Color(0xFFD4AF37)
    val Silver = Color(0xFFCBD5E1)
    val SilverBorder = Color(0x38CBD5E1)
    val TextSecondary = Color(0xFF94A3B8)
    val AlertRed = Color(0xFFEF4444)
    val OkGreen = Color(0xFF22C55E)
}

private val OemDarkColorScheme = darkColorScheme(
    primary = OemColors.RoyalBlue,
    onPrimary = Color.White,
    secondary = OemColors.RoyalGold,
    onSecondary = OemColors.Background,
    tertiary = OemColors.Silver,
    background = OemColors.Background,
    onBackground = Color.White,
    surface = OemColors.Surface,
    onSurface = Color.White,
    surfaceVariant = OemColors.SurfaceElevated,
    onSurfaceVariant = OemColors.Silver,
    error = OemColors.AlertRed,
    onError = Color.White
)

@Composable
fun CarTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = OemDarkColorScheme,
        content = content
    )
}
