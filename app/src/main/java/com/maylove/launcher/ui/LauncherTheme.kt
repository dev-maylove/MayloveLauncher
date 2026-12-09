package com.maylove.launcher.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Launcher selalu memakai tema gelap agar teks putih terbaca di atas wallpaper apa pun. */
private val DarkColors = darkColorScheme(
    primary = Color(0xFF67E8F9),
    onPrimary = Color(0xFF04131F),
    background = Color(0xFF070B1D),
    onBackground = Color(0xFFE8F7FF),
    surface = Color(0xFF090F24),
    onSurface = Color(0xFFE8F7FF),
    surfaceVariant = Color(0xFF17213D),
    surfaceContainerHigh = Color(0xFF17213D),
    surfaceContainerHighest = Color(0xFF202B4B),
    secondary = Color(0xFFC4A1FF)
)

@Composable
fun LauncherTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = DarkColors, content = content)
}
