package com.sa4ac3n.umr.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val ManasekColors = lightColorScheme(
    primary = Color(0xFF176B52),
    onPrimary = Color(0xFFFFFFFF),
    secondary = Color(0xFFB28A45),
    background = Color(0xFFF7F5EF),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF202923)
)

@Composable
fun ManasekTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ManasekColors,
        content = content
    )
}
