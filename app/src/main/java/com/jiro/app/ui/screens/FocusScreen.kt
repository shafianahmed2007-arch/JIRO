package com.jiro.app.ui.screens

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private val FocusBackground = Color(0xFF10151D)
private val FocusPanel = Color(0xFF1A222D)
private val FocusPanelActive = Color(0xFF2B3745)
private val FocusText = Color(0xFFF3F5F7)
private val FocusMuted = Color(0xFF9AA6B4)
private val FocusTrack = Color(0xFF303B48)
private val FocusAccent = Color(0xFFC5D0DC)

@Composable
fun FocusScreen() {
    var custom by remember { mutableStateOf(false) }
    var totalSeconds by remember { mutableIntStateOf(25 * 60) }
    var remaining by remember { mutableIntStateOf(25 * 60) }
    var running by remember { mutableStateOf(false) }

    LaunchedEffect(running) {
        while (running && remaining > 0) {
            delay(1000)
            remaining -= 1
        }
        if (remaining <= 0) running = false
    }

    LaunchedEffect(custom) {
        totalSeconds = if (custom) 45 * 60 else 25 * 60
        remaining = totalSeconds
        running = false
    }

    val progress = if (totalSeconds == 0) 0f else remaining.toFloat() / totalSeconds.toFloat()
    val minutes = remaining / 60
    val seconds = remaining % 60

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FocusBackground)
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(28.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("JIRO", color = FocusText, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                Spacer(Modifier.height(5.dp))
                Text("FOCUS", color = FocusMuted, fontSize = 11.sp, letterSpacing = 2.sp)
            }
            Surface(shape = CircleShape, color = FocusPanel, modifier = Modifier.size(42.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Text("✦", color = FocusAccent, fontSize = 18.sp)
                }
            }
        }

        Spacer(Modifier.height(34.dp))
        Column(Modifier.fillMaxWidth()) {
            Text("Make this hour count.", color = FocusText, fontSize = 25.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(7.dp))
            Text("One task. Your full attention.", color = FocusMuted, fontSize = 14.sp)
        }

        Spacer(Modifier.height(32.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .background(FocusPanel, RoundedCornerShape(16.dp))
                .padding(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(false, true).forEach { isCustom ->
                val selected = custom == isCustom
                TextButton(
                    onClick = { if (!running) custom = isCustom },
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.textButtonColors(
                        containerColor = if (selected) FocusPanelActive else Color.Transparent,
                        contentColor = if (selected) FocusText else FocusMuted
                    )
                ) {
                    Text(if (isCustom) "Custom · 45 min" else "Pomodoro · 25 min", fontSize = 12.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
                }
            }
        }

        Spacer(Modifier.height(28.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(278.dp)) {
                Canvas(Modifier.fillMaxSize()) {
                    val stroke = 9.dp.toPx()
                    val inset = stroke / 2f
                    val arcSize = androidx.compose.ui.geometry.Size(size.width - stroke, size.height - stroke)
                    drawArc(
                        color = FocusTrack,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = FocusAccent,
                        startAngle = -90f,
                        sweepAngle = 360f * progress,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("TIME LEFT", color = FocusMuted, fontSize = 10.sp, letterSpacing = 2.sp)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "%02d:%02d".format(minutes, seconds),
                        color = FocusText,
                        fontSize = 49.sp,
                        fontWeight = FontWeight.Light,
                        letterSpacing = (-1).sp
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(if (running) "Stay in the zone" else "Ready when you are", color = FocusMuted, fontSize = 13.sp)
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        Button(
            onClick = { running = !running },
            modifier = Modifier.fillMaxWidth().height(58.dp),
            shape = RoundedCornerShape(17.dp),
            colors = ButtonDefaults.buttonColors(containerColor = FocusText, contentColor = FocusBackground)
        ) {
            Icon(if (running) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = null)
            Spacer(Modifier.width(9.dp))
            Text(if (running) "Pause session" else "Start focus", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(12.dp))
        TextButton(
            onClick = { running = false; remaining = totalSeconds },
            modifier = Modifier.height(44.dp),
            colors = ButtonDefaults.textButtonColors(contentColor = FocusMuted)
        ) {
            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(7.dp))
            Text("Reset session", fontSize = 13.sp)
        }
        Spacer(Modifier.height(18.dp))
    }
}
