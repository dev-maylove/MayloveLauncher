package com.maylove.launcher.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Launcher selalu memakai tema gelap agar teks putih terbaca di atas wallpaper apa pun. */
private val DarkColors = darkColorScheme(
    primary = Color(0xFFA4D0C1),
    onPrimary = Color(0xFF0B2B26),
    background = Color(0xFF151A18),
    onBackground = Color(0xFFE2E6E1),
    surface = Color(0xFF151A18),
    onSurface = Color(0xFFE2E6E1),
    surfaceVariant = Color(0xFF29312D),
    surfaceContainerHigh = Color(0xFF29312D),
    surfaceContainerHighest = Color(0xFF313A36),
    secondary = Color(0xFFADB9B2)
)

@Composable
fun LauncherTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = DarkColors, content = content)
}
