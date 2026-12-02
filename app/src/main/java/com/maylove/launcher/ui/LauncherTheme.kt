package com.maylove.launcher.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF315C55),
    onPrimary = Color.White,
    background = Color(0xFFF7F8F5),
    onBackground = Color(0xFF1A1C1A),
    surface = Color(0xFFF7F8F5),
    onSurface = Color(0xFF1A1C1A),
    surfaceVariant = Color(0xFFE9EDE7),
    surfaceContainerHigh = Color(0xFFE9EDE7),
    surfaceContainerHighest = Color(0xFFE3E8E1),
    secondary = Color(0xFF68756E)
)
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
    val dark = isSystemInDarkTheme()
    MaterialTheme(colorScheme = if (dark) DarkColors else LightColors, content = content)
}
