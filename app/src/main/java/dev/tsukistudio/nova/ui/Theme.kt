package dev.tsukistudio.nova.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import dev.tsukistudio.nova.data.Settings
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

private val NovaLight = lightColorScheme(
    primary = Color(0xFF3457C9),
    onPrimary = Color(0xFFFFFFFF),
    secondary = Color(0xFF50608F),
    background = Color(0xFFF6F7FF),
    onBackground = Color(0xFF11142B),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF11142B),
    surfaceVariant = Color(0xFFE3E7F8),
    onSurfaceVariant = Color(0xFF3E4460)
)

@Composable
fun NovaTheme(mode: String = Settings.THEME_SYSTEM, content: @Composable () -> Unit) {
    val dark = when (mode) {
        Settings.THEME_DARK -> true
        Settings.THEME_LIGHT -> false
        else -> isSystemInDarkTheme()
    }
    MaterialTheme(colorScheme = if (dark) NovaDark else NovaLight, content = content)
}
