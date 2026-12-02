package dev.tsukistudio.nova.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val NovaDark = darkColorScheme(
    primary = Color(0xFF7C9EFF),
    onPrimary = Color(0xFF0B1026),
    secondary = Color(0xFFA9B8E8),
    background = Color(0xFF0B1026),
    onBackground = Color(0xFFE8EEFF),
    surface = Color(0xFF131A36),
    onSurface = Color(0xFFE8EEFF),
    surfaceVariant = Color(0xFF1B2450),
    onSurfaceVariant = Color(0xFFC7D2F5)
)

@Composable
fun NovaTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = NovaDark, content = content)
}
