package dev.quill.app

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Dark = darkColorScheme(
    primary = Color(0xFFE0B25A),
    onPrimary = Color(0xFF1A1305),
    background = Color(0xFF0B1220),
    onBackground = Color(0xFFE8ECF4),
    surface = Color(0xFF0B1220),
    onSurface = Color(0xFFE8ECF4),
    surfaceVariant = Color(0xFF16213A),
    onSurfaceVariant = Color(0xFF9FB0C8),
    secondaryContainer = Color(0xFF2A3550),
    onSecondaryContainer = Color(0xFFE8ECF4),
    outline = Color(0xFF3A4A6A),
)

private val Light = lightColorScheme(
    primary = Color(0xFF8A5A00),
    onPrimary = Color(0xFFFFFFFF),
    background = Color(0xFFFAF7F0),
    onBackground = Color(0xFF1B1B1F),
    surface = Color(0xFFFAF7F0),
    onSurface = Color(0xFF1B1B1F),
    surfaceVariant = Color(0xFFEFE8D8),
    onSurfaceVariant = Color(0xFF5B5546),
    secondaryContainer = Color(0xFFE9DDBF),
    onSecondaryContainer = Color(0xFF1B1B1F),
    outline = Color(0xFFB7AE98),
)

@Composable
fun QuillTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, content = content)
}
