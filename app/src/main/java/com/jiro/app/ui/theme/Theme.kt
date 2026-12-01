package com.jiro.app.ui.theme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
private val JIROColors = darkColorScheme(
 primary=AccentGrey, onPrimary=NavyBackground, secondary=NavyLight, onSecondary=Color.White,
 tertiary=MutedText, background=NavyBackground, onBackground=Color(0xFFF4F6F9),
 surface=NavyMid, onSurface=Color(0xFFF4F6F9), surfaceVariant=Color(0xFF34445A),
 outline=Color(0xFF68788D)
)
@Composable fun JIROTheme(content: @Composable () -> Unit) {
 MaterialTheme(colorScheme=JIROColors, typography=Typography(), content=content)
}
