package com.jiro.app.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jiro.app.ui.theme.*
import kotlinx.coroutines.delay

@Composable
fun FocusScreen() {
    var totalSeconds by remember { mutableIntStateOf(25 * 60) }
    var remaining by remember { mutableIntStateOf(totalSeconds) }
    var running by remember { mutableStateOf(false) }
    var custom by remember { mutableStateOf(false) }

    LaunchedEffect(running) { while (running && remaining > 0) { delay(1000); remaining-- }; if (remaining == 0) running = false }
    LaunchedEffect(custom) { totalSeconds = if (custom) 45 * 60 else 25 * 60; remaining = totalSeconds; running = false }

    Column(Modifier.fillMaxSize().background(NavyBackground).padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(18.dp)); Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text("Good Morning,\nJikun", color = Color.White, fontSize = 14.sp); Text("👤", color = Color.White) }
        Spacer(Modifier.height(30.dp))
        Box(Modifier.size(300.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val stroke = 16.dp.toPx(); val radius = size.minDimension / 2 - stroke
                drawCircle(Color(0xFF252C3C), radius, style = Stroke(stroke))
                drawArc(Brush.linearGradient(listOf(Color(0xFFABB4C4), Color(0xFF1E2535))), 210f, -210f * remaining.toFloat() / totalSeconds, false, style = Stroke(stroke, cap = StrokeCap.Round))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) { val m = remaining / 60; val s = remaining % 60; Text("%02d:%02d".format(m, s), color = Color.White, fontSize = 42.sp, fontWeight = FontWeight.Light); Text(if (custom) "Custom" else "Pomodoro", color = MutedText, fontSize = 12.sp) }
        }
        Spacer(Modifier.height(18.dp))
        Row(Modifier.fillMaxWidth().height(54.dp).background(CardGrey, RoundedCornerShape(27.dp)), verticalAlignment = Alignment.CenterVertically) {
            listOf(false, true).forEachIndexed { i, isCustom -> TextButton(onClick = { custom = isCustom }, modifier = Modifier.weight(1f).fillMaxHeight(), colors = ButtonDefaults.textButtonColors(containerColor = if (custom == isCustom) Color(0xFF333C50) else Color.Transparent, contentColor = Color.White), shape = RoundedCornerShape(27.dp)) { Text(if (i == 0) "Pomodoro" else "Custom") } }
        }
        Spacer(Modifier.height(20.dp)); Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FilledIconButton(onClick = { running = !running }, modifier = Modifier.size(70.dp), colors = IconButtonDefaults.filledIconButtonColors(containerColor = CardGrey)) { Icon(if (running) Icons.Default.Pause else Icons.Default.PlayArrow, null, tint = Color.White) }
            FilledIconButton(onClick = { remaining = totalSeconds; running = false }, modifier = Modifier.size(70.dp), colors = IconButtonDefaults.filledIconButtonColors(containerColor = CardGrey)) { Icon(Icons.Default.Refresh, null, tint = MutedText) }
        }
        Spacer(Modifier.weight(1f)); Row(Modifier.fillMaxWidth().padding(bottom = 24.dp), horizontalArrangement = Arrangement.End) { Text("Breathe. Begin.", color = MutedText, fontSize = 12.sp) }
    }
}
