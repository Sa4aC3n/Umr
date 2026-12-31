package com.sa4ac3n.umr.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val ManasekColors = lightColorScheme(
    primary = Color(0xFF176B52),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD6EDE3),
    onPrimaryContainer = Color(0xFF0A3A2B),
    secondary = Color(0xFFB28A45),
    secondaryContainer = Color(0xFFF5ECD6),
    onSecondaryContainer = Color(0xFF3E2E10),
    background = Color(0xFFF7F5EF),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF202923)
)

private val HighContrastColors = lightColorScheme(
    primary = Color(0xFF0B4635),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFC2E5D6),
    onPrimaryContainer = Color(0xFF001F16),
    secondary = Color(0xFF6B4F16),
    secondaryContainer = Color(0xFFEDE0BE),
    onSecondaryContainer = Color(0xFF241800),
    background = Color(0xFFFFFFFF),
    surface = Color(0xFFF4F6F4),
    onSurface = Color(0xFF0D1410),
    onSurfaceVariant = Color(0xFF27302B)
)

@Composable
fun ManasekTheme(
    highContrast: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (highContrast) HighContrastColors else ManasekColors,
        content = content
    )
}
