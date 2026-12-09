package com.maylove.launcher.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Launcher selalu memakai tema gelap agar teks putih terbaca di atas wallpaper apa pun. */
private val DarkColors = darkColorScheme(
    primary = Color(0xFFFF9EC8),
    onPrimary = Color(0xFF2A1030),
    background = Color(0xFF0B0614),
    onBackground = Color(0xFFF3E8FF),
    surface = Color(0xFF0B0614),
    onSurface = Color(0xFFF3E8FF),
    surfaceVariant = Color(0xFF1A1230),
    surfaceContainerHigh = Color(0xFF1A1230),
    surfaceContainerHighest = Color(0xFF241838),
    secondary = Color(0xFFA894C4)
)

@Composable
fun LauncherTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = DarkColors, content = content)
}
