package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = PrimaryGold,
    onPrimary = DarkNavy,
    primaryContainer = CardNavy,
    onPrimaryContainer = GoldLight,
    secondary = AccentGreen,
    onSecondary = Color.White,
    background = DarkNavy,
    onBackground = TextWhite,
    surface = SurfaceNavy,
    onSurface = TextWhite,
    surfaceVariant = CardNavy,
    onSurfaceVariant = TextMuted,
    error = AccentRed,
    onError = Color.White
)

@Composable
fun ForexAcademyTheme(
    darkTheme: Boolean = true, // Forex Academy defaults to professional dark theme
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = Typography,
        content = content
    )
}

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    ForexAcademyTheme(darkTheme = darkTheme, content = content)
}
