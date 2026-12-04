package com.jiro.app.ui.screens

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.util.Locale

private val HabitBg = Color(0xFF020817)
private val HabitBlue = Color(0xFF398BFF)
private val HabitMuted = Color(0xFF9AADD0)
private val HabitText = Color(0xFFF1F5FF)
private val HabitCard = Color(0xB30C1B39)
private val HabitBorder = Color(0xFF294477)

private data class FocusSession(val date: LocalDate, val seconds: Int)

@Composable
fun HabitScreen() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("jiro_focus_history", Context.MODE_PRIVATE) }
    var refresh by remember { mutableIntStateOf(0) }
    val focusedDays = remember(refresh) {
        prefs.getStringSet("focused_days", emptySet()).orEmpty().mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }.toSet()
    }
    val sessions = remember(refresh) {
        prefs.getStringSet("sessions", emptySet()).orEmpty().mapNotNull { raw ->
            val parts = raw.split("|")
            if (parts.size >= 2) {
                val date = runCatching { LocalDate.parse(parts[0]) }.getOrNull()
                val seconds = parts[1].toIntOrNull()
                if (date != null && seconds != null) FocusSession(date, seconds) else null
            } else null
        }
    }
    val firstFocusDate = remember(refresh) {
        prefs.getString("first_focus_date", null)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    }
    var period by remember { mutableStateOf("Month") }
    val today = LocalDate.now()
    val periodStart = when (period) {
        "Week" -> today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        "Year" -> today.withDayOfYear(1)
        else -> today.withDayOfMonth(1)
    }
    val periodEnd = when (period) {
        "Week" -> periodStart.plusDays(6)
        "Year" -> today.withDayOfYear(today.lengthOfYear())
        else -> today.withDayOfMonth(today.lengthOfMonth())
    }
    val periodSessions = sessions.filter { !it.date.isBefore(periodStart) && !it.date.isAfter(minOf(periodEnd, today)) }
    val totalSeconds = periodSessions.sumOf { it.seconds }
    val averageMinutes = if (periodSessions.isEmpty()) 0 else (periodSessions.sumOf { it.seconds } / periodSessions.size / 60)
    val longestMinutes = (periodSessions.maxOfOrNull { it.seconds } ?: 0) / 60
    val currentStreak = run {
        var cursor = if (today in focusedDays) today else today.minusDays(1)
        var count = 0
        while (cursor in focusedDays) { count++; cursor = cursor.minusDays(1) }
        count
    }
    val bestDay = sessions.groupBy { it.date.dayOfWeek }.maxByOrNull { it.value.sumOf { s -> s.seconds } }?.key
        ?.getDisplayName(java.time.format.TextStyle.SHORT, Locale.getDefault()) ?: "—"

    Column(
        Modifier.fillMaxSize().background(HabitBg)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 22.dp, bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("JIRO", color = HabitText, fontSize = 27.sp, fontWeight = FontWeight.Black, letterSpacing = 6.sp)
                    Spacer(Modifier.weight(1f))
                    Box(
                        Modifier.size(48.dp).shadow(12.dp, CircleShape, ambientColor = HabitBlue.copy(.35f))
                            .clip(CircleShape).background(Color(0xFF0B1B3A))
                            .border(1.dp, HabitBlue.copy(.75f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) { Icon(Icons.Rounded.Settings, null, tint = HabitText, modifier = Modifier.size(22.dp)) }
                }
                Spacer(Modifier.height(38.dp))
                Text("See Your Progress", color = HabitText, fontSize = 30.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                Spacer(Modifier.height(5.dp))
                Text("Track. Improve. Grow.", color = HabitMuted, fontSize = 16.sp)
                Spacer(Modifier.height(28.dp))
            }
            item {
                HabitPanel {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.QueryStats, null, tint = HabitBlue, modifier = Modifier.size(27.dp))
                        Spacer(Modifier.width(12.dp))
                        Text("Focus Insights", color = HabitText, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.weight(1f))
                        PeriodPicker(period) { period = it }
                    }
                    Spacer(Modifier.height(20.dp))
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Color(0xFF102044).copy(.78f)).padding(vertical = 20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f).padding(start = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Total Focus", color = HabitMuted, fontSize = 13.sp)
                            Spacer(Modifier.height(7.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(formatFocusHours(totalSeconds), color = HabitText, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.width(6.dp))
                                Text("Hours", color = HabitMuted, fontSize = 12.sp)
                            }
                        }
                        Box(Modifier.width(1.dp).height(64.dp).background(HabitBorder.copy(.7f)))
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.size(48.dp).background(Color(0xFF17469B), CircleShape), contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.PlayArrow, null, tint = Color(0xFF70B3FF), modifier = Modifier.size(30.dp))
                            }
                            Spacer(Modifier.height(5.dp))
                            Text("${periodSessions.size} Sessions", color = HabitMuted, fontSize = 13.sp)
                        }
                    }
                }
                Spacer(Modifier.height(22.dp))
            }
            item {
                HabitPanel {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.CalendarMonth, null, tint = HabitBlue, modifier = Modifier.size(26.dp))
                        Spacer(Modifier.width(12.dp))
                        Text("Consistency", color = HabitText, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.weight(1f))
                        PeriodPicker(period) { period = it }
                    }
                    Spacer(Modifier.height(18.dp))
                    when (period) {
                        "Week" -> WeekDots(today, focusedDays, firstFocusDate)
                        "Year" -> YearDots(today, focusedDays, firstFocusDate)
                        else -> MonthDots(today, focusedDays, firstFocusDate)
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        LegendDot(Color(0xFF24D477), "Focused")
                        Spacer(Modifier.width(17.dp))
                        LegendDot(Color(0xFFFF5364), "Missed")
                    }
                    Spacer(Modifier.height(7.dp))
                    Text(
                        when(period) { "Week" -> "This week"; "Year" -> today.year.toString(); else -> today.month.getDisplayName(java.time.format.TextStyle.FULL, Locale.getDefault()) + " " + today.year },
                        color = HabitMuted, fontSize = 11.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center
                    )
                }
                Spacer(Modifier.height(25.dp))
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.TrendingUp, null, tint = HabitBlue, modifier = Modifier.size(25.dp))
                    Spacer(Modifier.width(12.dp))
                    Text("Performance Metrics", color = HabitText, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(17.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    MetricCard("Focus Streak", "$currentStreak Days", Icons.Rounded.LocalFireDepartment, Modifier.weight(1f))
                    MetricCard("Avg Session", "$averageMinutes m", Icons.Rounded.Timer, Modifier.weight(1f))
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    MetricCard("Longest Session", "$longestMinutes m", Icons.Rounded.EmojiEvents, Modifier.weight(1f))
                    MetricCard("Best Day", bestDay, Icons.Rounded.CalendarMonth, Modifier.weight(1f))
                }
                Spacer(Modifier.height(28.dp))
            }
        }
    }
}

@Composable
private fun HabitPanel(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().shadow(14.dp, RoundedCornerShape(27.dp), ambientColor = HabitBlue.copy(.12f))
            .clip(RoundedCornerShape(27.dp))
            .background(Brush.verticalGradient(listOf(Color(0xB30D1D3D), Color(0x9908172F))))
            .border(1.dp, HabitBorder.copy(.75f), RoundedCornerShape(27.dp))
            .padding(20.dp),
        content = content
    )
}

@Composable
private fun PeriodPicker(value: String, onChange: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        Row(Modifier.clip(RoundedCornerShape(12.dp)).clickable { expanded = true }.padding(horizontal = 5.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("This $value", color = HabitMuted, fontSize = 12.sp)
            Spacer(Modifier.width(6.dp))
            Text("⌄", color = HabitMuted, fontSize = 18.sp)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }, containerColor = Color(0xFF102044)) {
            listOf("Week", "Month", "Year").forEach { option ->
                DropdownMenuItem(text = { Text("This $option", color = HabitText) }, onClick = { onChange(option); expanded = false })
            }
        }
    }
}

@Composable
private fun MonthDots(today: LocalDate, focused: Set<LocalDate>, first: LocalDate?) {
    val month = YearMonth.from(today)
    val offset = month.atDay(1).dayOfWeek.value - 1
    val count = month.lengthOfMonth()
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
            listOf("M", "T", "W", "T", "F", "S", "S").forEach { Text(it, color = HabitMuted, fontSize = 10.sp) }
        }
        Spacer(Modifier.height(12.dp))
        val cells = List(offset) { null } + (1..count).map { month.atDay(it) }
        cells.chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                (week + List(7 - week.size) { null }).forEach { day ->
                    Box(Modifier.weight(1f).height(31.dp), contentAlignment = Alignment.Center) {
                        if (day != null) CalendarDot(day, today, focused, first, 17.dp)
                    }
                }
            }
        }
    }
}

@Composable
private fun WeekDots(today: LocalDate, focused: Set<LocalDate>, first: LocalDate?) {
    val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
            (0..6).forEach { index ->
                val date = monday.plusDays(index.toLong())
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CalendarDot(date, today, focused, first, 25.dp)
                    Spacer(Modifier.height(9.dp))
                    Text(date.dayOfWeek.getDisplayName(java.time.format.TextStyle.SHORT, Locale.getDefault()), color = HabitMuted, fontSize = 10.sp)
                }
            }
        }
    }
}

@Composable
private fun YearDots(today: LocalDate, focused: Set<LocalDate>, first: LocalDate?) {
    val start = today.withDayOfYear(1)
    val days = today.dayOfYear
    Column {
        (0 until days step 14).forEach { chunkStart ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                (chunkStart until minOf(chunkStart + 14, days)).forEach { offset ->
                    CalendarDot(start.plusDays(offset.toLong()), today, focused, first, 10.dp)
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
private fun CalendarDot(date: LocalDate, today: LocalDate, focused: Set<LocalDate>, first: LocalDate?, size: androidx.compose.ui.unit.Dp) {
    val active = first != null && !date.isBefore(first) && !date.isAfter(today)
    val color = when {
        !active -> Color(0xFF1A2A4B)
        date in focused -> Color(0xFF24D477)
        else -> Color(0xFFFF5364)
    }
    Box(
        Modifier.size(size).clip(CircleShape).background(color)
            .then(if (date == today) Modifier.border(1.5.dp, Color(0xFFB7D5FF), CircleShape) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        if (size >= 17.dp) Text(date.dayOfMonth.toString(), color = if (active) Color(0xFF071326) else HabitMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).background(color, CircleShape))
        Spacer(Modifier.width(6.dp))
        Text(label, color = HabitMuted, fontSize = 10.sp)
    }
}

@Composable
private fun MetricCard(title: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier = Modifier) {
    Column(
        modifier.height(124.dp).clip(RoundedCornerShape(22.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF101F43), Color(0xFF0A1732))))
            .border(1.dp, Color(0xFF1C3565), RoundedCornerShape(22.dp)).padding(16.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, null, tint = HabitBlue, modifier = Modifier.size(27.dp))
        Spacer(Modifier.height(9.dp))
        Text(value, color = HabitText, fontSize = 19.sp, fontWeight = FontWeight.Medium, maxLines = 1)
        Text(title, color = HabitMuted, fontSize = 11.sp, maxLines = 1)
    }
}

private fun formatFocusHours(seconds: Int): String {
    val hours = seconds / 3600
    val minutes = (seconds % 3600) / 60
    return if (hours > 0) "$hours h $minutes m" else "$minutes m"
}
