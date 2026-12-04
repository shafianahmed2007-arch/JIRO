package com.jiro.app.ui.screens

import android.content.Context
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jiro.app.R
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max

private val HabitBg = Color(0xFF020817)
private val HabitBlue = Color(0xFF398BFF)
private val HabitMuted = Color(0xFF9AADD0)
private val HabitText = Color(0xFFF1F5FF)
private val HabitBorder = Color(0xFF294477)
private val HabitPixel = FontFamily(Font(R.font.silkscreen_regular))
private val HabitHeading = FontFamily(Font(R.font.space_grotesk, FontWeight.Bold))
private val HabitProgressHeading = FontFamily(Font(R.font.space_grotesk, FontWeight.ExtraBold))
private val FocusGreen = Color(0xFF24D477)
private val FocusRed = Color(0xFFFF5364)

private data class FocusSession(val date: LocalDate, val seconds: Int)

@Composable
fun HabitScreen() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("jiro_focus_history", Context.MODE_PRIVATE) }
    var refresh by remember { mutableIntStateOf(0) }
    DisposableEffect(prefs) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> refresh++ }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    // Read fresh snapshots so this screen reflects completed Focus sessions when reopened.
    val focusedDays = remember(refresh) {
        prefs.getStringSet("focused_days", emptySet()).orEmpty()
            .mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }.toSet()
    }
    val sessions = remember(refresh) {
        prefs.getStringSet("sessions", emptySet()).orEmpty().mapNotNull { raw ->
            val parts = raw.split("|")
            val date = parts.getOrNull(0)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            val seconds = parts.getOrNull(1)?.toIntOrNull()
            if (date != null && seconds != null && seconds > 0) FocusSession(date, seconds) else null
        }
    }

    val firstFocusDate = remember(refresh) {
        prefs.getString("first_focus_date", null)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    }
    var consistencyPeriod by remember { mutableStateOf("Week") }
    var insightPeriod by remember { mutableStateOf("Week") }
    var statsRange by remember { mutableStateOf("7D") }
    val today = LocalDate.now()

    val consistencyDates = when (consistencyPeriod) {
        "Month" -> (1..today.lengthOfMonth()).map { today.withDayOfMonth(it) }
        "Year" -> (1..today.lengthOfYear()).map { today.withDayOfYear(it) }
        else -> {
            val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            (0..6).map { monday.plusDays(it.toLong()) }
        }
    }

    val insightStart = when (insightPeriod) {
        "Month" -> today.withDayOfMonth(1)
        "Year" -> today.withDayOfYear(1)
        else -> today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    }
    val insightSessions = sessions.filter { !it.date.isBefore(insightStart) && !it.date.isAfter(today) }
    val insightTotalSeconds = insightSessions.sumOf { it.seconds }
    val insightSessionCount = insightSessions.size

    val statsDays = when (statsRange) { "30D" -> 30; "90D" -> 90; else -> 7 }
    val dailyMinutes = (statsDays - 1 downTo 0).map { offset ->
        val date = today.minusDays(offset.toLong())
        sessions.filter { it.date == date }.sumOf { it.seconds } / 60f
    }
    // Seven readable chart points; longer ranges are grouped into equal time buckets.
    val chartValues = if (statsDays == 7) dailyMinutes else {
        (0 until 7).map { bucket ->
            val from = bucket * statsDays / 7
            val to = ((bucket + 1) * statsDays / 7).coerceAtLeast(from + 1)
            dailyMinutes.subList(from, to.coerceAtMost(dailyMinutes.size)).average().toFloat()
        }
    }
    val maxChartValue = max(60f, ceil((chartValues.maxOrNull() ?: 0f) / 15f) * 15f)
    val allMinutes = sessions.sumOf { it.seconds } / 60
    val averageMinutes = if (sessions.isEmpty()) 0 else allMinutes / sessions.size
    val longestMinutes = (sessions.maxOfOrNull { it.seconds } ?: 0) / 60
    val currentStreak = run {
        var cursor = if (today in focusedDays) today else today.minusDays(1)
        var count = 0
        while (cursor in focusedDays) { count++; cursor = cursor.minusDays(1) }
        count
    }
    val bestDay = sessions.groupBy { it.date.dayOfWeek }
        .maxByOrNull { entry -> entry.value.sumOf { it.seconds } }?.key
        ?.getDisplayName(java.time.format.TextStyle.SHORT, Locale.getDefault()) ?: "—"

    val ambientMotion = rememberInfiniteTransition(label = "habitAmbientMotion")
    val shapePhase by ambientMotion.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(18000, easing = LinearEasing), RepeatMode.Reverse),
        label = "habitShapePhase"
    )

    Box(Modifier.fillMaxSize().background(HabitBg)) {
        // Same slow geometric accents, drifting particles and nebula glows as FocusScreen.
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawCircle(Brush.radialGradient(listOf(Color(0xFF102F91).copy(.35f), Color.Transparent), Offset(w * .5f, h * .28f), w * .78f), w * .78f, Offset(w * .5f, h * .28f))
            drawCircle(Brush.radialGradient(listOf(Color(0xFF09245F).copy(.26f), Color.Transparent), Offset(w, h), w * .72f), w * .72f, Offset(w, h))
            drawCircle(Color(0xFF568BFF).copy(alpha = .045f), radius = w * .24f, center = Offset(w * (.94f - .075f * shapePhase), h * (.20f + .055f * shapePhase)), style = Stroke(width = 1.2.dp.toPx()))
            drawCircle(Color(0xFF568BFF).copy(alpha = .035f), radius = w * .34f, center = Offset(w * (.96f - .035f * shapePhase), h * (.18f + .025f * shapePhase)), style = Stroke(width = 1.dp.toPx()))
            rotate(degrees = shapePhase * 42f, pivot = Offset(w * .16f, h * .58f)) {
                drawRoundRect(Color(0xFF6C9DFF).copy(alpha = .035f), topLeft = Offset(w * .05f, h * .48f), size = androidx.compose.ui.geometry.Size(w * .22f, w * .22f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(18.dp.toPx()), style = Stroke(width = 1.dp.toPx()))
            }
            drawRoundRect(Color(0xFF6C9DFF).copy(alpha = .03f), topLeft = Offset(w * (.76f + .065f * shapePhase), h * (.66f - .055f * shapePhase)), size = androidx.compose.ui.geometry.Size(w * .15f, w * .15f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(14.dp.toPx()), style = Stroke(width = 1.dp.toPx()))
            drawCircle(Color(0xFF8CB8FF).copy(alpha = .07f), radius = 2.dp.toPx(), center = Offset(w * .13f, h * (.34f + .055f * shapePhase)))
            drawCircle(Color(0xFF8CB8FF).copy(alpha = .06f), radius = 2.dp.toPx(), center = Offset(w * .86f, h * (.52f - .05f * shapePhase)))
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
                    drawLine(Color(0xFF8AB8FF).copy(alpha = pulse * .48f), Offset(x - 1.dp.toPx(), y + tail), Offset(x + 1.dp.toPx(), y - tail), strokeWidth = .8.dp.toPx(), cap = StrokeCap.Round)
                }
            }
            val glowShift = kotlin.math.sin(shapePhase * 6.283f) * 18.dp.toPx()
            drawCircle(Brush.radialGradient(listOf(Color(0xFF2D69FF).copy(alpha = .11f), Color.Transparent), Offset(w * .16f, h * .62f + glowShift), w * .24f), radius = w * .24f, center = Offset(w * .16f, h * .62f + glowShift))
            drawCircle(Brush.radialGradient(listOf(Color(0xFF6CA2FF).copy(alpha = .085f), Color.Transparent), Offset(w * .88f, h * .34f - glowShift), w * .20f), radius = w * .20f, center = Offset(w * .88f, h * .34f - glowShift))
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 18.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            item {
                Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("JIRO", color = HabitText, fontFamily = HabitPixel, fontSize = 22.sp, letterSpacing = 2.5.sp)
                    Spacer(Modifier.weight(1f))
                    Box(
                        Modifier.size(44.dp).shadow(10.dp, CircleShape, ambientColor = HabitBlue.copy(.25f))
                            .clip(CircleShape).background(Color(0xFF0B1B3A))
                            .border(1.dp, HabitBlue.copy(.55f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) { Icon(Icons.Outlined.Settings, null, tint = HabitText, modifier = Modifier.size(21.dp)) }
                }
                Spacer(Modifier.height(25.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("See Your ", color = HabitText, fontFamily = HabitProgressHeading, fontSize = 29.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp, maxLines = 1)
                    Text("Progress", color = Color(0xFF9DBEFF), fontFamily = HabitProgressHeading, fontSize = 29.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp, maxLines = 1)
                }
                Spacer(Modifier.height(3.dp))
                Text("Track. Improve. Grow.", color = HabitMuted, fontSize = 15.sp)
                Spacer(Modifier.height(24.dp))
            }

            item {
                HabitPanel {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.QueryStats, null, tint = HabitBlue, modifier = Modifier.size(27.dp))
                        Spacer(Modifier.width(12.dp))
                        Text("Focus Insights", color = HabitText, fontFamily = HabitHeading, fontSize = 16.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.2).sp)
                        Spacer(Modifier.weight(1f))
                        PeriodPicker(insightPeriod) { insightPeriod = it }
                    }
                    Spacer(Modifier.height(18.dp))
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(21.dp))
                            .background(Color(0xFF102044).copy(.78f)).padding(vertical = 17.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f).padding(start = 7.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Total Focus", color = HabitMuted, fontSize = 12.sp)
                            Spacer(Modifier.height(7.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(pixelNumber(insightTotalSeconds / 3600), color = HabitText, fontFamily = HabitPixel, fontSize = 24.sp)
                                Spacer(Modifier.width(5.dp))
                                Text("h", color = HabitText, fontSize = 17.sp)
                            }
                        }
                        Box(Modifier.width(1.dp).height(61.dp).background(HabitBorder.copy(.8f)))
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.size(45.dp).background(Color(0xFF17469B), CircleShape), contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.PlayArrow, null, tint = Color(0xFF70B3FF), modifier = Modifier.size(28.dp))
                            }
                            Spacer(Modifier.height(5.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(pixelNumber(insightSessionCount), color = HabitText, fontFamily = HabitPixel, fontSize = 21.sp)
                                Spacer(Modifier.width(5.dp))
                                Text("Sessions", color = HabitMuted, fontSize = 11.sp)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
            }

            item {
                HabitPanel {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.CalendarMonth, null, tint = HabitBlue, modifier = Modifier.size(25.dp))
                        Spacer(Modifier.width(11.dp))
                        Text("Consistency", color = HabitText, fontFamily = HabitHeading, fontSize = 16.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.2).sp)
                        Spacer(Modifier.weight(1f))
                        PeriodPicker(consistencyPeriod) { consistencyPeriod = it }
                    }
                    Spacer(Modifier.height(19.dp))
                    ConsistencyDots(consistencyDates, focusedDays, firstFocusDate, today)
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        LegendDot(FocusGreen, "Focused")
                        Spacer(Modifier.width(18.dp))
                        LegendDot(FocusRed, "Missed")
                    }
                }
                Spacer(Modifier.height(18.dp))
            }

            item {
                HabitPanel {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.TrendingUp, null, tint = HabitBlue, modifier = Modifier.size(26.dp))
                        Spacer(Modifier.width(11.dp))
                        Text("Statistics", color = HabitText, fontFamily = HabitHeading, fontSize = 16.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.2).sp)
                        Spacer(Modifier.weight(1f))
                        listOf("7D", "30D", "90D").forEach { option ->
                            val selected = statsRange == option
                            Box(
                                Modifier.padding(start = 3.dp).clip(CircleShape)
                                    .background(if (selected) Brush.horizontalGradient(listOf(Color(0xFF286EFF), Color(0xFF1646B5))) else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent)))
                                    .then(if (selected) Modifier.border(1.dp, Color(0xFF6EA4FF).copy(.45f), CircleShape) else Modifier)
                                    .clickable { statsRange = option }
                                    .padding(horizontal = 13.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(option, color = if (selected) Color.White else HabitMuted, fontSize = 11.sp, fontFamily = if (selected) HabitPixel else null)
                            }
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    StatisticsChart(chartValues, maxChartValue, statsRange)
                }
                Spacer(Modifier.height(18.dp))
            }

            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.TrendingUp, null, tint = HabitBlue, modifier = Modifier.size(25.dp))
                    Spacer(Modifier.width(11.dp))
                    Text("Performance Metrics", color = HabitText, fontFamily = HabitHeading, fontSize = 15.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.2).sp)
                }
                Spacer(Modifier.height(13.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                    MetricCard("Focus Streak", "\${currentStreak} Days", Icons.Rounded.LocalFireDepartment, Modifier.weight(1f))
                    MetricCard("Avg Session", "\${averageMinutes} m", Icons.Rounded.Timer, Modifier.weight(1f))
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                    MetricCard("Longest Session", "\${longestMinutes} m", Icons.Rounded.EmojiEvents, Modifier.weight(1f))
                    MetricCard("Best Day", bestDay, Icons.Rounded.CalendarMonth, Modifier.weight(1f))
                }
                Spacer(Modifier.height(22.dp))
            }
        }
    }
}

@Composable
private fun HabitPanel(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().shadow(13.dp, RoundedCornerShape(25.dp), ambientColor = HabitBlue.copy(.10f))
            .clip(RoundedCornerShape(25.dp))
            .background(Brush.verticalGradient(listOf(Color(0xB30D1D3D), Color(0x9908172F))))
            .border(1.dp, HabitBorder.copy(.66f), RoundedCornerShape(25.dp))
            .padding(17.dp),
        content = content
    )
}

@Composable
private fun PeriodPicker(value: String, onChange: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        Row(Modifier.clip(RoundedCornerShape(12.dp)).clickable { expanded = true }.padding(horizontal = 4.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("This $value", color = HabitMuted, fontSize = 11.sp)
            Spacer(Modifier.width(5.dp))
            Text("⌄", color = HabitMuted, fontSize = 16.sp)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }, containerColor = Color(0xFF102044)) {
            listOf("Week", "Month", "Year").forEach { option ->
                DropdownMenuItem(text = { Text("This $option", color = HabitText) }, onClick = { onChange(option); expanded = false })
            }
        }
    }
}

@Composable
private fun ConsistencyDots(dates: List<LocalDate>, focused: Set<LocalDate>, firstFocusDate: LocalDate?, today: LocalDate) {
    val columns = when (dates.size) { 7 -> 7; 30 -> 10; else -> 15 }
    val dotSize: Dp = when (dates.size) { 7 -> 17.dp; 30 -> 16.dp; else -> 8.dp }
    Column(verticalArrangement = Arrangement.spacedBy(if (dates.size == 365) 4.dp else 9.dp)) {
        dates.chunked(columns).forEach { rowDates ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround, verticalAlignment = Alignment.CenterVertically) {
                rowDates.forEach { date ->
                    val trackingStarted = firstFocusDate != null && !date.isBefore(firstFocusDate) && !date.isAfter(today)
                    val color = when {
                        !trackingStarted -> Color(0xFF1A2A4B)
                        date in focused -> FocusGreen
                        else -> FocusRed
                    }
                    Box(Modifier.weight(1f).height(dotSize + 2.dp), contentAlignment = Alignment.Center) {
                        Box(
                            Modifier.size(dotSize).shadow(if (date in focused) 5.dp else 0.dp, CircleShape, ambientColor = FocusGreen.copy(.35f))
                                .clip(CircleShape).background(color)
                        )
                    }
                }
                repeat(columns - rowDates.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun StatisticsChart(values: List<Float>, maxValue: Float, range: String) {
    val labels = if (range == "7D") listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        else if (range == "30D") listOf("1", "5", "10", "15", "20", "25", "30")
        else listOf("1", "15", "30", "45", "60", "75", "90")
    Column {
        Row(Modifier.fillMaxWidth().height(132.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.width(30.dp).fillMaxHeight(), verticalArrangement = Arrangement.SpaceBetween, horizontalAlignment = Alignment.End) {
                listOf(maxValue.toInt(), (maxValue * 2 / 3).toInt(), (maxValue / 3).toInt(), 0).forEach { value ->
                    Text(value.toString(), color = HabitMuted, fontSize = 8.sp, fontFamily = HabitPixel)
                }
            }
            Spacer(Modifier.width(8.dp))
            Canvas(Modifier.weight(1f).fillMaxHeight()) {
                val left = 2.dp.toPx()
                val right = size.width - 2.dp.toPx()
                val top = 4.dp.toPx()
                val bottom = size.height - 4.dp.toPx()
                val chartHeight = bottom - top
                val chartWidth = right - left
                for (i in 0..3) {
                    val y = top + chartHeight * i / 3f
                    drawLine(Color(0xFF45608D).copy(alpha = .20f), Offset(left, y), Offset(right, y), 1.dp.toPx())
                }
                for (i in 0..4) {
                    val x = left + chartWidth * i / 4f
                    drawLine(Color(0xFF45608D).copy(alpha = .12f), Offset(x, top), Offset(x, bottom), 1.dp.toPx())
                }
                val points = values.mapIndexed { index, value ->
                    val x = left + chartWidth * index / (values.size - 1).coerceAtLeast(1)
                    val y = bottom - (value / maxValue.coerceAtLeast(1f)).coerceIn(0f, 1f) * chartHeight
                    Offset(x, y)
                }
                if (points.size > 1) {
                    val line = Path().apply {
                        moveTo(points.first().x, points.first().y)
                        for (i in 0 until points.lastIndex) {
                            val p0 = points[i]
                            val p1 = points[i + 1]
                            val midX = (p0.x + p1.x) / 2f
                            cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                        }
                    }
                    val fill = Path().apply {
                        addPath(line)
                        lineTo(points.last().x, bottom)
                        lineTo(points.first().x, bottom)
                        close()
                    }
                    drawPath(fill, Brush.verticalGradient(listOf(Color(0xFF367DFF).copy(.25f), Color(0xFF367DFF).copy(.015f)), top, bottom))
                    drawPath(line, Color(0xFF5B91FF), style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
                    points.forEachIndexed { index, point ->
                        drawCircle(Color(0xFF5D9AFF).copy(.18f), 7.dp.toPx(), point)
                        drawCircle(if (index == points.lastIndex) Color.White else Color(0xFF5D91FF), 3.7.dp.toPx(), point)
                    }
                }
            }
        }
        Spacer(Modifier.height(9.dp))
        Row(Modifier.fillMaxWidth().padding(start = 37.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            labels.forEach { label -> Text(label, color = HabitMuted, fontSize = 9.sp) }
        }
    }
}

@Composable
private fun MetricCard(title: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier = Modifier) {
    Row(
        modifier.height(78.dp).clip(RoundedCornerShape(20.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF101F43), Color(0xFF0A1732))))
            .border(1.dp, Color(0xFF1C3565), RoundedCornerShape(20.dp))
            .padding(horizontal = 13.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = HabitBlue, modifier = Modifier.size(29.dp))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
            Text(value, color = HabitText, fontSize = 15.sp, fontFamily = HabitPixel, maxLines = 1, softWrap = false)
            Spacer(Modifier.height(4.dp))
            Text(title, color = HabitMuted, fontSize = 9.sp, maxLines = 1, softWrap = false)
        }
        Icon(Icons.Rounded.ChevronRight, null, tint = Color(0xFF88A8E8), modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(6.dp))
        Text(label, color = HabitMuted, fontSize = 10.sp)
    }
}

private fun pixelNumber(value: Int): String = value.toString().padStart(1, '0')
