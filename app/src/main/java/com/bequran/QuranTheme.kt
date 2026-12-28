package com.bequran

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily


val AmiriQuranFont = FontFamily(
    Font(R.font.amiri_quran)
)
private val LightColors = lightColorScheme(
    primary = Color(0xFF1B6B53),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCDE9DC),
    onPrimaryContainer = Color(0xFF0A382A),
    secondary = Color(0xFF4F6359),
    background = Color(0xFFF6F9F7),
    surface = Color(0xFFF6F9F7),
    surfaceVariant = Color(0xFFE1EAE5),
    onSurface = Color(0xFF181D1A)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF8BD6BA),
    onPrimary = Color(0xFF003828),
    primaryContainer = Color(0xFF00513B),
    onPrimaryContainer = Color(0xFFA7F3D6),
    secondary = Color(0xFFB3CCC0),
    background = Color(0xFF111513),
    surface = Color(0xFF111513),
    surfaceVariant = Color(0xFF1F2622),
    onSurface = Color(0xFFE1E6E2)
)

@Composable
fun BeQuranTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
