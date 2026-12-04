package com.maylove.launcher.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Aurora Glass palette shared by Material components and launcher surfaces. */
private val AuroraColors = darkColorScheme(
    primary = Color(0xFFFFA8D0),
    onPrimary = Color(0xFF301329),
    secondary = Color(0xFFC5A6F5),
    onSecondary = Color(0xFF241239),
    tertiary = Color(0xFF8ED8E8),
    background = Color(0xFF10091D),
    onBackground = Color(0xFFF7EDFF),
    surface = Color(0xFF171025),
    onSurface = Color(0xFFF7EDFF),
    surfaceVariant = Color(0xFF281A3B),
    onSurfaceVariant = Color(0xFFD0C0E2),
    surfaceContainerHigh = Color(0xFF241632),
    surfaceContainerHighest = Color(0xFF30203F)
)

@Composable
fun LauncherTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = AuroraColors, content = content)
}
