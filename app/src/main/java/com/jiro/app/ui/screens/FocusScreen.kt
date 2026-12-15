package com.jiro.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Check
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import android.content.Intent
import android.provider.Settings
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ComponentName
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.zIndex
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jiro.app.R
import kotlinx.coroutines.delay
import kotlin.math.max

private val FocusBg = Color(0xFF020817)
private val FocusBlue = Color(0xFF2865FF)
private val FocusBright = Color(0xFF75A7FF)
private val FocusText = Color(0xFFF1F5FF)
private val FocusMuted = Color(0xFF9AAED0)
private val FocusPixel = FontFamily(Font(R.font.silkscreen_regular))

@Composable
fun FocusScreen(onInsightClick: () -> Unit = {}) {
    var pomodoro by remember { mutableStateOf(true) }
    var customHours by remember { mutableIntStateOf(0) }
    var customMinutes by remember { mutableIntStateOf(39) }
    val context = LocalContext.current
    val focusPrefs = remember { context.getSharedPreferences("jiro_focus_lock", android.content.Context.MODE_PRIVATE) }
    val initialEndAt = remember { focusPrefs.getLong("end_at", 0L) }
    val initialActive = remember { focusPrefs.getBoolean("active", false) && initialEndAt > System.currentTimeMillis() }
    var accessibilityEnabled by remember { mutableStateOf(isJiroAccessibilityEnabled(context)) }
    LaunchedEffect(Unit) {
        while (true) {
            accessibilityEnabled = isJiroAccessibilityEnabled(context)
            delay(1000)
        }
    }
    var running by remember { mutableStateOf(initialActive) }
    val focusView = LocalView.current
    SideEffect { focusView.keepScreenOn = running }
    DisposableEffect(focusView) {
        onDispose { focusView.keepScreenOn = false }
    }
    var completed by remember { mutableStateOf(false) }
    var isBreak by remember { mutableStateOf(false) }
    var totalSeconds by remember { mutableIntStateOf(focusPrefs.getInt("total_seconds", 25 * 60)) }
    var remaining by remember { mutableIntStateOf(if (initialActive) ((initialEndAt - System.currentTimeMillis()) / 1000L).toInt().coerceAtLeast(1).coerceAtMost(totalSeconds) else 25 * 60) }
    val streakPrefs = remember { context.getSharedPreferences("jiro_focus_streak", android.content.Context.MODE_PRIVATE) }
    var streakDays by remember { mutableIntStateOf(streakPrefs.getInt("days", 0)) }
    val progress = if (totalSeconds <= 0) 0f else remaining.toFloat() / totalSeconds
    val animatedProgress by animateFloatAsState(progress, tween(700, easing = FastOutSlowInEasing), label = "focusProgress")
    val ambientMotion = rememberInfiniteTransition(label = "ambientMotion")
    val shapePhase by ambientMotion.animateFloat(0f, 1f, infiniteRepeatable(tween(18000, easing = androidx.compose.animation.core.LinearEasing), RepeatMode.Reverse), label = "shapePhase")
    val wavePhase by ambientMotion.animateFloat(0f, 1f, infiniteRepeatable(tween(2600, easing = androidx.compose.animation.core.LinearEasing), RepeatMode.Restart), label = "wavePhase")

    LaunchedEffect(running, remaining) {
        if (running && remaining > 0) {
            delay(1000)
            remaining = (remaining - 1).coerceAtLeast(0)
            focusPrefs.edit().putInt("remaining_seconds", remaining).apply()
        } else if (running && remaining == 0) {
            if (pomodoro && !isBreak) {
                isBreak = true
                totalSeconds = 5 * 60
                remaining = totalSeconds
                focusPrefs.edit().putInt("remaining_seconds", remaining).apply()
            } else {
                running = false
                focusPrefs.edit().putBoolean("active", false).remove("end_at").remove("remaining_seconds").apply()
                completed = true
                isBreak = false
                val today = java.time.LocalDate.now()
                val todayKey = today.toString()
                val historyPrefs = context.getSharedPreferences("jiro_focus_history", android.content.Context.MODE_PRIVATE)
                val completedDays = historyPrefs.getStringSet("focused_days", emptySet())?.toMutableSet() ?: mutableSetOf()
                completedDays.add(todayKey)
                val sessionRecords = historyPrefs.getStringSet("sessions", emptySet())?.toMutableSet() ?: mutableSetOf()
                val completedFocusSeconds = focusPrefs.getInt("total_seconds", totalSeconds)
                sessionRecords.add("$todayKey|$completedFocusSeconds|${System.currentTimeMillis()}")
                historyPrefs.edit().putStringSet("focused_days", completedDays).putStringSet("sessions", sessionRecords).apply()
                val lastKey = streakPrefs.getString("last_day", "") ?: ""
                if (lastKey != todayKey) {
                    val lastDay = runCatching { java.time.LocalDate.parse(lastKey) }.getOrNull()
                    streakDays = if (lastDay == today.minusDays(1)) streakDays + 1 else 1
                    streakPrefs.edit().putInt("days", streakDays).putString("last_day", todayKey).apply()
                }
            }
        }
    }

    fun applyPomodoro() {
        running = false
        completed = false
        pomodoro = true
        isBreak = false
        totalSeconds = 25 * 60
        remaining = totalSeconds
    }
    fun applyCustom() {
        val seconds = (customHours * 60 + customMinutes).coerceAtLeast(1) * 60
        running = false
        completed = false
        pomodoro = false
        isBreak = false
        totalSeconds = seconds
        remaining = seconds
    }
    fun reset() {
        if (running) return
        focusPrefs.edit().putBoolean("active", false).remove("end_at").remove("remaining_seconds").apply()
        running = false
        completed = false
        isBreak = false
        remaining = totalSeconds
    }

    fun startLockedFocus() {
        if (!accessibilityEnabled || running) return
        val durationSeconds = totalSeconds + if (pomodoro) 5 * 60 else 0
        val todayKey = java.time.LocalDate.now().toString()
        val historyPrefs = context.getSharedPreferences("jiro_focus_history", android.content.Context.MODE_PRIVATE)
        historyPrefs.edit().putString("first_focus_date", historyPrefs.getString("first_focus_date", todayKey) ?: todayKey).apply()
        focusPrefs.edit()
            .putBoolean("active", true)
            .putLong("session_started_at", System.currentTimeMillis())
            .putLong("end_at", System.currentTimeMillis() + durationSeconds * 1000L)
            .putInt("total_seconds", totalSeconds)
            .putInt("remaining_seconds", remaining)
            .apply()
        running = true
    }

    BoxWithConstraints(
        Modifier.fillMaxSize().background(FocusBg)
    ) {
        val compact = maxHeight < 780.dp
        val availableWidth = maxWidth
        val availableHeight = maxHeight
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawCircle(Brush.radialGradient(listOf(Color(0xFF102F91).copy(.35f), Color.Transparent), Offset(w * .5f, h * .28f), w * .78f), w * .78f, Offset(w * .5f, h * .28f))
            drawCircle(Brush.radialGradient(listOf(Color(0xFF09245F).copy(.26f), Color.Transparent), Offset(w, h), w * .72f), w * .72f, Offset(w, h))

            // Very subtle geometric accents, matching the Welcome / Get Started atmosphere.
            drawCircle(Color(0xFF568BFF).copy(alpha = .045f), radius = w * .24f, center = Offset(w * (.94f - .075f * shapePhase), h * (.20f + .055f * shapePhase)), style = Stroke(width = 1.2.dp.toPx()))
            drawCircle(Color(0xFF568BFF).copy(alpha = .035f), radius = w * .34f, center = Offset(w * (.96f - .035f * shapePhase), h * (.18f + .025f * shapePhase)), style = Stroke(width = 1.dp.toPx()))
            rotate(degrees = shapePhase * 42f, pivot = Offset(w * .16f, h * .58f)) {
                drawRoundRect(Color(0xFF6C9DFF).copy(alpha = .035f), topLeft = Offset(w * .05f, h * .48f), size = androidx.compose.ui.geometry.Size(w * .22f, w * .22f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(18.dp.toPx()), style = Stroke(width = 1.dp.toPx()))
            }
            drawRoundRect(Color(0xFF6C9DFF).copy(alpha = .03f), topLeft = Offset(w * (.76f + .065f * shapePhase), h * (.66f - .055f * shapePhase)), size = androidx.compose.ui.geometry.Size(w * .15f, w * .15f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(14.dp.toPx()), style = Stroke(width = 1.dp.toPx()))
            drawCircle(Color(0xFF8CB8FF).copy(alpha = .07f), radius = 2.dp.toPx(), center = Offset(w * .13f, h * (.34f + .055f * shapePhase)))
            drawCircle(Color(0xFF8CB8FF).copy(alpha = .06f), radius = 2.dp.toPx(), center = Offset(w * .86f, h * (.52f - .05f * shapePhase)))
            // Floating dust motes: each particle drifts on its own slow path and softly pulses.
            repeat(14) { i ->
                val seed = i.toFloat()
                val baseX = ((i * 73 + 31) % 997) / 997f * w
                val baseY = ((i * 137 + 83) % 991) / 991f * h
                val phase = shapePhase * 6.283f + seed * 1.71f
                val x = baseX + kotlin.math.sin(phase * .72f) * (8.dp.toPx() + (i % 4) * 2.dp.toPx())
                val y = baseY + kotlin.math.cos(phase) * (19.dp.toPx() + (i % 5) * 3.dp.toPx())
                val pulse = .075f + ((kotlin.math.sin(phase * 1.35f) + 1f) * .045f)
                val radius = (1.2f + (i % 4) * .48f).dp.toPx()
                drawCircle(Color(0xFF9BC3FF).copy(alpha = pulse * .34f), radius = radius * 3.2f, center = Offset(x, y))
                drawCircle(Color(0xFFC5DDFF).copy(alpha = pulse), radius = radius, center = Offset(x, y))
                if (i % 5 == 0) {
                    val tail = 7.dp.toPx() + (i % 3) * 2.dp.toPx()
                    drawLine(
                        Color(0xFF8AB8FF).copy(alpha = pulse * .48f),
                        Offset(x - 1.dp.toPx(), y + tail),
                        Offset(x + 1.dp.toPx(), y - tail),
                        strokeWidth = .8.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
            // Slow, soft blue nebula glows that drift independently behind the timer.
            val glowShift = kotlin.math.sin(shapePhase * 6.283f) * 18.dp.toPx()
            drawCircle(
                Brush.radialGradient(listOf(Color(0xFF2D69FF).copy(alpha = .11f), Color.Transparent), Offset(w * .16f, h * .62f + glowShift), w * .24f),
                radius = w * .24f,
                center = Offset(w * .16f, h * .62f + glowShift)
            )
            drawCircle(
                Brush.radialGradient(listOf(Color(0xFF6CA2FF).copy(alpha = .085f), Color.Transparent), Offset(w * .88f, h * .34f - glowShift), w * .20f),
                radius = w * .20f,
                center = Offset(w * .88f, h * .34f - glowShift)
            )
        }

        Box(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = if (compact) 10.dp else 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(Modifier.fillMaxWidth().height(42.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("JIRO", color = FocusText, fontFamily = FocusPixel, fontSize = 23.sp, letterSpacing = 3.5.sp)
                Spacer(Modifier.weight(1f))
                Row(
                    Modifier.clip(RoundedCornerShape(22.dp))
                        .background(Brush.horizontalGradient(listOf(Color(0xFF172943), Color(0xFF101A2D), Color(0xFF243A60))))
                        .border(1.dp, Color(0xFF6487C7).copy(alpha = .48f), RoundedCornerShape(22.dp))
                        .clickable(onClick = onInsightClick)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(27.dp).background(Brush.radialGradient(listOf(Color(0xFF438BFF).copy(alpha = .28f), Color.Transparent)), CircleShape), contentAlignment = Alignment.Center) {
                        Image(painter = painterResource(id = R.drawable.jiro_mascot), contentDescription = "JIRO mascot", modifier = Modifier.size(25.dp).graphicsLayer {
                            compositingStrategy = CompositingStrategy.Offscreen
                            blendMode = BlendMode.Screen
                        })
                    }
                    Spacer(Modifier.width(7.dp))
                    Text("INSIGHTS & FAQS", color = FocusText, fontFamily = FocusPixel, fontSize = 8.sp, letterSpacing = .2.sp)
                }
            }

            if (!accessibilityEnabled) {
                Spacer(Modifier.height(5.dp))
                Row(
                    Modifier.fillMaxWidth().height(33.dp).clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF102653).copy(alpha = .88f))
                        .border(1.dp, Color(0xFF3C75E8), RoundedCornerShape(12.dp))
                        .clickable {
                            context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }.padding(horizontal = 12.dp, vertical = 0.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = FocusBright, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Turn on Accessibility to enter Focus Mode", color = FocusText, fontSize = 9.sp, maxLines = 1, softWrap = false)
                }
            } else {
                // Keep the same reserved space after Accessibility is enabled.
                Spacer(Modifier.height(38.dp))
            }

            Spacer(Modifier.height(if (!pomodoro) 2.dp else if (compact) 8.dp else 14.dp))

            if (completed) {
                CompletionContent(onDone = { reset() })
            } else {
                // Calculate from both axes so the timer always remains a true 1:1 circle.
                val diameter = (availableWidth - 72.dp).coerceIn(190.dp, 292.dp)
                Box(Modifier.size(diameter + 40.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        val c = Offset(size.width / 2f, size.height / 2f)
                        val glowRadius = size.minDimension * .49f
                        drawCircle(
                            brush = Brush.radialGradient(
                                colorStops = arrayOf(
                                    0f to Color(0xFF2F72FF).copy(alpha = .02f),
                                    .70f to Color(0xFF2865FF).copy(alpha = .10f),
                                    .86f to Color(0xFF3983FF).copy(alpha = .24f),
                                    .96f to Color(0xFF67A6FF).copy(alpha = .17f),
                                    1f to Color.Transparent
                                ),
                                center = c,
                                radius = glowRadius
                            ),
                            radius = glowRadius,
                            center = c
                        )
                        drawCircle(
                            color = Color(0xFF4C91FF).copy(alpha = .48f),
                            radius = diameter.toPx() / 2f + 2.dp.toPx(),
                            center = c,
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
                    Box(
                        Modifier.size(diameter)
                            .shadow(38.dp, CircleShape, ambientColor = Color(0xFF2474FF).copy(alpha = .92f), spotColor = Color(0xFF5BA0FF).copy(alpha = .82f))
                            .clip(CircleShape)
                            .background(Color(0xFF030B1D))
                            .border(2.dp, Color(0xFF4C83FF), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                            Canvas(Modifier.fillMaxSize()) {
                                val fillHeight = size.height * (1f - animatedProgress)
                                val waveY = fillHeight + kotlin.math.sin((wavePhase * 2f * Math.PI).toFloat()) * 5.dp.toPx()
                                drawRect(
                                    brush = Brush.verticalGradient(listOf(Color(0xFF8CB9FF), Color(0xFF2865FF), Color(0xFF1036A8))),
                                    topLeft = Offset(0f, waveY),
                                    size = androidx.compose.ui.geometry.Size(size.width, size.height - waveY + 4f)
                                )
                                val wavePath = androidx.compose.ui.graphics.Path().apply {
                                    moveTo(0f, waveY)
                                    cubicTo(size.width * .22f, waveY - 18f + kotlin.math.sin(wavePhase * 6.28f).toFloat() * 5.dp.toPx(), size.width * .38f, waveY + 17f, size.width * .58f, waveY)
                                    cubicTo(size.width * .76f, waveY - 14f, size.width * .88f, waveY + 8f, size.width, waveY - 2f)
                                    lineTo(size.width, waveY + 5f)
                                    lineTo(0f, waveY + 5f)
                                    close()
                                }
                                drawPath(wavePath, Brush.horizontalGradient(listOf(Color(0xFFB7D4FF), Color(0xFF4D8CFF), Color(0xFF8BB8FF))))
                            }
                            TimerText(remaining, isBreak)
                        }
                    }
                }

                Spacer(Modifier.height(if (!pomodoro) 6.dp else if (compact) 42.dp else 50.dp))
            Row(
                Modifier.fillMaxWidth().height(42.dp).clip(CircleShape).background(Color(0xFF0A1530)).border(1.dp, Color(0xFF1B3268), CircleShape).padding(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ModeTab("Pomodoro", pomodoro, Modifier.weight(1f), !running && !completed) { applyPomodoro() }
                ModeTab("Custom", !pomodoro, Modifier.weight(1f), !running && !completed) {
                    pomodoro = false
                    completed = false
                    isBreak = false
                    val seconds = (customHours * 60 + customMinutes).coerceAtLeast(1) * 60
                    totalSeconds = seconds
                    remaining = seconds
                }
            }

            if (!pomodoro && !running && !completed) {
                Spacer(Modifier.height(2.dp))
                CustomDurationPicker(
                    hours = customHours,
                    minutes = customMinutes,
                    onHours = {
                        customHours = it.coerceIn(0, 9999)
                        val seconds = (customHours * 60 + customMinutes).coerceAtLeast(1) * 60
                        totalSeconds = seconds
                        remaining = seconds
                    },
                    onMinutes = {
                        customMinutes = it.coerceIn(0, 59)
                        val seconds = (customHours * 60 + customMinutes).coerceAtLeast(1) * 60
                        totalSeconds = seconds
                        remaining = seconds
                    }
                )
            } else {
                Spacer(Modifier.height(8.dp))
            }
                Spacer(Modifier.height(6.dp))
                if (pomodoro) {
                    Text(if (isBreak) "5 min Break" else "25 min Focus  •  5 min Break", color = FocusMuted, fontSize = 12.sp)
                } else {
                    Text("Custom focus session", color = FocusMuted, fontSize = 12.sp)
                }
                Spacer(Modifier.height(if (compact) 7.dp else 9.dp))
                Button(
                    onClick = { if (!running) startLockedFocus() },
                    enabled = !running && accessibilityEnabled,
                    modifier = Modifier.width(164.dp).height(44.dp).shadow(14.dp, CircleShape, ambientColor = FocusBlue.copy(alpha = .35f)),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF142B61), contentColor = FocusText, disabledContainerColor = Color(0xFF142B61), disabledContentColor = FocusText.copy(alpha = .78f))
                ) {
                    Icon(if (running) Icons.Rounded.Check else Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(7.dp))
                    Text(if (running) "Focus Locked" else "Start Focus", fontSize = 13.sp)
                }
                if (!running && remaining != totalSeconds) {
                    TextButton(onClick = { reset() }) { Text("Reset", color = FocusMuted, fontSize = 11.sp) }
                }
                Spacer(Modifier.height(9.dp))
                val dailyQuotes = listOf(
                    "Small steps. Deep focus. Real progress.",
                    "One focused hour can change your whole day.",
                    "Begin where you are. Make this session count.",
                    "Protect your attention. Build something meaningful.",
                    "Consistency turns effort into progress.",
                    "Do the work quietly. Let progress speak.",
                    "Focus on the next task, not the whole mountain."
                )
                val quote = dailyQuotes[java.time.LocalDate.now().dayOfYear % dailyQuotes.size]
                Text(
                    text = "“$quote”",
                    color = FocusMuted.copy(alpha = .82f),
                    fontSize = if (!pomodoro) 9.sp else 10.sp,
                    lineHeight = if (!pomodoro) 11.sp else 14.sp,
                    maxLines = 2,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp)
                )
                Spacer(Modifier.height(if (!pomodoro) 4.dp else if (compact) 22.dp else 34.dp))
                Row(
                    Modifier.fillMaxWidth()
                        .padding(horizontal = 22.dp)
                        .heightIn(min = 30.dp)
                        .zIndex(2f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        repeat(5) { index ->
                            val lit = index == 0
                            Box(
                                Modifier.size(if (lit) 6.dp else 5.dp)
                                    .shadow(if (lit) 7.dp else 0.dp, CircleShape)
                                    .background(if (lit) Color(0xFF18A5FF) else Color(0xFF172747), CircleShape)
                            )
                        }
                    }
                    Spacer(Modifier.width(15.dp))
                    Box(Modifier.width(1.dp).height(19.dp).background(Color(0xFF52688F).copy(alpha = .55f)))
                    Spacer(Modifier.width(15.dp))
                    Text(
                        "Focus Streak",
                        color = Color(0xFFB8C9E8),
                        fontSize = 11.sp,
                        maxLines = 1,
                        modifier = Modifier.zIndex(2f)
                    )
                    Spacer(Modifier.width(13.dp))
                    Text(
                        "$streakDays Days",
                        color = Color(0xFFF1F5FF),
                        fontFamily = FocusPixel,
                        fontSize = 11.sp,
                        letterSpacing = .2.sp,
                        maxLines = 1,
                        modifier = Modifier.zIndex(2f)
                    )
                }
            }
            if (running && !pomodoro) {
                CosmicWave(
                    modifier = Modifier.align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(42.dp)
                        .clipToBounds()
                )
            }
        }
    }
}

@Composable
private fun ModeTab(label: String, selected: Boolean, modifier: Modifier, enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier.height(36.dp).clip(CircleShape)
            .background(if (selected) Brush.horizontalGradient(listOf(Color(0xFF245DDF), Color(0xFF142D70))) else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent)))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Text(label, color = if (selected) Color.White else FocusMuted, fontSize = 12.sp) }
}

@Composable
private fun CustomDurationPicker(hours: Int, minutes: Int, onHours: (Int) -> Unit, onMinutes: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF08132B).copy(alpha = .88f))
            .border(1.dp, Color(0xFF1B3268).copy(alpha = .7f), RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp, vertical = 3.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        NumberWheel(hours, 9999, "h", onHours)
        Text(":", color = FocusText, fontSize = 22.sp, modifier = Modifier.padding(horizontal = 8.dp))
        NumberWheel(minutes, 59, "min", onMinutes)
    }
}

@Composable
private fun NumberWheel(value: Int, maxValue: Int, unit: String, onValue: (Int) -> Unit) {
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = value.coerceIn(0, maxValue))
    LaunchedEffect(listState) {
        androidx.compose.runtime.snapshotFlow { listState.firstVisibleItemIndex }
            .distinctUntilChanged()
            .collect { first -> onValue(first.coerceIn(0, maxValue)) }
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(94.dp)) {
        LazyColumn(
            state = listState,
            flingBehavior = rememberSnapFlingBehavior(lazyListState = listState),
            modifier = Modifier.height(72.dp).width(82.dp),
            contentPadding = PaddingValues(vertical = 23.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            items(maxValue + 1) { index ->
                val selected = index == listState.firstVisibleItemIndex
                Box(Modifier.fillMaxWidth().height(26.dp), contentAlignment = Alignment.Center) {
                    Text(
                        "%02d".format(index),
                        color = if (selected) FocusText else FocusMuted.copy(alpha = .42f),
                        fontSize = if (selected) 20.sp else 13.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }
        }
        Text(unit, color = FocusMuted, fontSize = 9.sp)
    }
}

@Composable
private fun TimerText(seconds: Int, isBreak: Boolean) {
    val safeSeconds = seconds.coerceAtLeast(0)
    val hours = safeSeconds / 3600
    val minutes = (safeSeconds % 3600) / 60
    val secs = safeSeconds % 60
    val display = if (hours > 0) {
        "%02d:%02d:%02d".format(hours, minutes, secs)
    } else {
        "%02d:%02d".format(minutes, secs)
    }
    val timerFontSize = when {
        hours >= 1000 -> 19.sp
        hours >= 100 -> 23.sp
        hours >= 10 -> 31.sp
        hours > 0 -> 40.sp
        else -> 58.sp
    }

    Box(Modifier.fillMaxSize().padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
        Text(
            display,
            color = FocusText,
            fontFamily = FocusPixel,
            fontSize = timerFontSize,
            letterSpacing = if (hours > 0) 0.sp else 2.sp,
            maxLines = 1,
            softWrap = false
        )
        if (isBreak) Text("BREAK", modifier = Modifier.align(Alignment.Center).offset(y = 42.dp), color = FocusMuted, fontSize = 9.sp, letterSpacing = 2.sp)
    }
}

@Composable
private fun CompletionContent(onDone: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(112.dp).clip(CircleShape).background(Color(0xFF0B1B48)).border(2.dp, Color(0xFF4380FF), CircleShape), contentAlignment = Alignment.Center) {
            Box(Modifier.size(78.dp).clip(CircleShape).background(Color(0xFF102C70)), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Check, null, tint = Color(0xFFB9D5FF), modifier = Modifier.size(48.dp))
            }
        }
        Spacer(Modifier.height(28.dp))
        Text("Focus Session Complete!", color = FocusText, fontSize = 18.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(8.dp))
        Text("Great job!", color = FocusMuted, fontSize = 13.sp)
        Spacer(Modifier.height(34.dp))
        Button(onClick = onDone, modifier = Modifier.width(142.dp).height(46.dp), shape = CircleShape, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10265B), contentColor = FocusText)) {
            Text("Done", fontSize = 13.sp)
        }
    }
}


private fun isJiroAccessibilityEnabled(context: android.content.Context): Boolean {
    val expected = ComponentName(context, com.jiro.app.focus.FocusBlockerService::class.java).flattenToString()
    val enabled = Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
    return enabled.split(':').any { it.equals(expected, ignoreCase = true) }
}


@Composable
private fun CosmicWave(modifier: Modifier = Modifier) {
    val motion = rememberInfiniteTransition(label = "cosmicWave")
    val phase by motion.animateFloat(
        initialValue = 0f,
        targetValue = (2f * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 10500, easing = androidx.compose.animation.core.LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "cosmicWavePhase"
    )
    val shimmer by motion.animateFloat(
        initialValue = 0.82f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cosmicWaveShimmer"
    )

    Canvas(modifier.clipToBounds()) {
        val w = size.width
        val h = size.height
        val centerY = h * 0.52f
        val tau = (2f * Math.PI).toFloat()
        val blue = Color(0xFF4388FF)
        val bright = Color(0xFF9CC8FF)

        fun wavePath(amplitude: Float, cycles: Float, phaseOffset: Float): androidx.compose.ui.graphics.Path {
            val path = androidx.compose.ui.graphics.Path()
            val steps = 100
            for (step in 0..steps) {
                val xRatio = step.toFloat() / steps
                val x = w * xRatio
                val y = centerY +
                    kotlin.math.sin(xRatio * cycles * tau + phase + phaseOffset) * amplitude
                if (step == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            return path
        }

        val mainPath = wavePath(h * 0.29f, 1.18f, 0f)
        val fillPath = androidx.compose.ui.graphics.Path().apply {
            addPath(mainPath)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(
            fillPath,
            Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF4388FF).copy(alpha = 0.13f * shimmer),
                    Color(0xFF173C91).copy(alpha = 0.045f * shimmer),
                    Color.Transparent
                ),
                startY = centerY - h * 0.32f,
                endY = h
            )
        )

        // Soft outer glow, then a crisp luminous crest.
        drawPath(
            mainPath,
            color = blue.copy(alpha = 0.20f * shimmer),
            style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
        )
        drawPath(
            mainPath,
            color = bright.copy(alpha = 0.72f * shimmer),
            style = Stroke(width = 1.65.dp.toPx(), cap = StrokeCap.Round)
        )

        val secondaryPath = wavePath(h * 0.18f, 1.62f, 1.9f)
        drawPath(
            secondaryPath,
            color = blue.copy(alpha = 0.42f * shimmer),
            style = Stroke(width = 1.15.dp.toPx(), cap = StrokeCap.Round)
        )

        val finePath = wavePath(h * 0.10f, 2.05f, 3.1f)
        drawPath(
            finePath,
            color = Color(0xFF6EA7FF).copy(alpha = 0.28f * shimmer),
            style = Stroke(width = 0.8.dp.toPx(), cap = StrokeCap.Round)
        )

        // A few restrained glints follow the moving wave.
        repeat(4) { index ->
            val xRatio = (index + 1) / 5f
            val y = centerY +
                kotlin.math.sin(xRatio * 1.18f * tau + phase) * (h * 0.29f)
            drawCircle(
                color = bright.copy(alpha = 0.34f * shimmer),
                radius = 1.dp.toPx(),
                center = Offset(w * xRatio, y)
            )
        }
    }
}
