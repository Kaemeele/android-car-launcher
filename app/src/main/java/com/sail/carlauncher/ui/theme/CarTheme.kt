package com.sail.carlauncher.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object SaberColors {
    val MidnightDeep = Color(0xFF090E1A)
    val MidnightSurface = Color(0xFF111B33)
    val MidnightElevated = Color(0xFF162240)
    val RoyalBlue = Color(0xFF1D4ED8)
    val RoyalBlueBright = Color(0xFF2563EB)
    val RoyalGold = Color(0xFFD4AF37)
    val RoyalGoldBright = Color(0xFFFACC15)
    val MetallicSilver = Color(0xFFCBD5E1)
    val TextSecondary = Color(0xFF94A3B8)
    val AlertRed = Color(0xFFEF4444)
    val EmeraldOk = Color(0xFF22C55E)
    val CrimsonYouTube = Color(0xFFB91C1C)
}

private val SaberDarkColorScheme = darkColorScheme(
    primary = SaberColors.RoyalBlueBright,
    onPrimary = Color.White,
    secondary = SaberColors.RoyalGold,
    onSecondary = SaberColors.MidnightDeep,
    tertiary = SaberColors.MetallicSilver,
    background = SaberColors.MidnightDeep,
    onBackground = Color.White,
    surface = SaberColors.MidnightSurface,
    onSurface = Color.White,
    surfaceVariant = SaberColors.MidnightElevated,
    onSurfaceVariant = SaberColors.MetallicSilver,
    error = SaberColors.AlertRed,
    onError = Color.White
)

@Composable
fun CarTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SaberDarkColorScheme,
        content = content
    )
}
