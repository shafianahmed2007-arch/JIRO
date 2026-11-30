package com.jiro.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Navy = Color(0xFF11182B)
private val Grey = Color(0xFFABB1BE)
private val Graphite = Color(0xFF1A2030)
private val White = Color(0xFFF5F6FA)
private val Orange = Color(0xFFFF7A32)

private val JIROColors = darkColorScheme(
    primary = Grey,
    onPrimary = Navy,
    secondary = Navy,
    onSecondary = White,
    tertiary = Orange,
    background = Navy,
    onBackground = White,
    surface = Graphite,
    onSurface = White,
    surfaceVariant = Color(0xFF252D40),
    outline = Color(0xFF4A5263)
)

@Composable
fun JIROTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = JIROColors, typography = Typography(), content = content)
}
