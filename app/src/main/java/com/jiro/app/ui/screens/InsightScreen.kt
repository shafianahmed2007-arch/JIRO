package com.jiro.app.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jiro.app.R
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val InsightPixel = FontFamily(Font(R.font.silkscreen_regular))
private val InsightText = Color(0xFFF1F5FF)
private val InsightMuted = Color(0xFF9AAED0)

private data class InsightMessage(val text: String, val fromUser: Boolean)

@Composable
private fun ThinkingBubble() {
    val transition = rememberInfiniteTransition(label = "jiroThinking")
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
        Row(
            modifier = Modifier.clip(RoundedCornerShape(18.dp))
                .background(Brush.horizontalGradient(listOf(Color(0xFF172943), Color(0xFF111C2D))))
                .border(1.dp, Color(0xFF536F9A).copy(alpha = .38f), RoundedCornerShape(18.dp))
                .padding(horizontal = 15.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Bot is thinking", color = InsightMuted, fontSize = 12.sp)
            Spacer(Modifier.width(9.dp))
            repeat(3) { index ->
                val progress by transition.animateFloat(
                    initialValue = 0f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 520, delayMillis = index * 150),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "thinkingDot$index"
                )
                Box(
                    Modifier.padding(horizontal = 2.dp)
                        .offset(y = (-4f * progress).dp)
                        .size(5.dp)
                        .background(Color(0xFF78A9FF).copy(alpha = .35f + .65f * progress), CircleShape)
                )
            }
        }
    }
}

@Composable
fun InsightScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val messages = remember { mutableStateListOf<InsightMessage>() }
    var input by remember { mutableStateOf("") }
    var isThinking by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val faqQuestions = listOf(
        "What is JIRO?",
        "What is the purpose of JIRO?",
        "Who built JIRO?"
    )

    fun answerFor(question: String): String {
        val prefs = context.getSharedPreferences("jiro_focus_history", android.content.Context.MODE_PRIVATE)
        val sessions = prefs.getStringSet("sessions", emptySet()).orEmpty()
        val parsed = sessions.mapNotNull { record ->
            val parts = record.split("|")
            if (parts.size < 2) null else parts[1].toLongOrNull()?.let { parts[0] to it }
        }
        val totalMinutes = parsed.sumOf { it.second } / 60
        val totalHours = totalMinutes / 60
        val remainingMinutes = totalMinutes % 60
        val days = prefs.getStringSet("focused_days", emptySet()).orEmpty().size
        val q = question.lowercase(Locale.ROOT)

        return when {
            q.contains("what is jiro") ->
                "JIRO is a productivity app that brings Focus sessions together with AI-generated insights to help users understand and improve the way they work."
            q.contains("purpose of jiro") || q.contains("why was jiro created") || q.contains("why create jiro") ->
                "JIRO's purpose is to help people build better focus habits through focused work sessions and AI-generated guidance, making productivity easier to understand and improve."
            q.contains("who built jiro") || q.contains("who founded jiro") || q.contains("who is the founder") ->
                "JIRO is built by B-Lab, a psychology-focused startup founded by young founders. Developer: Shafian Ahmed, Co-founder and CTO of B-Lab, with AI-assisted development."
            q.contains("how secure") || q.contains("security") ->
                "Jiro is being developed with a focus on privacy, data protection, and security. Our goal is to make Jiro one of the most secure platforms in the productivity space; that claim should be treated as an ambition until independently verified."
            q.contains("statistics") || q.contains("total users") || q.contains("community") ->
                "Jiro can show personal statistics such as completed focus sessions, focus duration, and active days from recorded activity. Community-wide figures such as total users and total focus hours should appear only when verified aggregate data is available."
            listOf("week", "total", "how much", "hours", "duration").any { it in q } ->
                if (parsed.isEmpty()) "You don't have any completed Focus sessions recorded yet. Complete a session and your progress will appear here."
                else "Your recorded Focus time is " + totalHours + "h " + remainingMinutes + "m across " + parsed.size + " completed sessions. You've focused on " + days + " recorded days."
            listOf("productive", "best time", "when", "peak", "hour").any { it in q } ->
                if (parsed.isEmpty()) "I need completed Focus sessions before I can identify your most productive time. Your session history will build this insight."
                else "Your Focus history currently contains " + parsed.size + " completed sessions. More session time-of-day data is needed before I can reliably identify your peak hours."
            listOf("consistency", "streak", "habit", "regular").any { it in q } ->
                if (days == 0) "Your consistency history hasn't started yet. Complete a Focus session to begin building your record."
                else "You've recorded Focus activity on " + days + " days. Keep logging sessions consistently to build a clearer picture of your routine."
            listOf("focus", "performance", "progress", "session", "study").any { it in q } ->
                if (parsed.isEmpty()) "No completed Focus sessions are recorded yet. Once you complete sessions, I can summarize your Focus progress."
                else "You've completed " + parsed.size + " recorded Focus sessions for a total of " + totalHours + "h " + remainingMinutes + "m. Your current recorded activity spans " + days + " days."
            else -> "I can help with JIRO Focus, completed sessions, focus time, consistency, and productivity insights. Try asking about one of those topics."
        }
    }

    fun askJiro(question: String) {
        if (question.isBlank() || isThinking) return
        messages.add(InsightMessage(question, true))
        isThinking = true
        scope.launch {
            delay(2200)
            messages.add(InsightMessage(answerFor(question), false))
            isThinking = false
        }
    }

    Box(Modifier.fillMaxSize().background(Color(0xFF080A0E))) {
        Box(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(Color(0xFF1B3765).copy(alpha = .62f), Color.Transparent), radius = 1050f)))
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp)) {
            Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(38.dp).clip(CircleShape).background(Color(0xFF172943)).border(1.dp, Color(0xFF526F9F), CircleShape).clickable(onClick = onBack), contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = InsightText, modifier = Modifier.size(19.dp))
                }
                Spacer(Modifier.width(13.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                    Text("INSIGHTS & FAQS", color = InsightText, fontFamily = InsightPixel, fontSize = 11.sp, letterSpacing = .5.sp)
                    Text("About Jiro and your focus progress", color = InsightMuted, fontSize = 10.sp)
                }
                Box(Modifier.size(36.dp).background(Brush.radialGradient(listOf(Color(0xFF438BFF).copy(alpha = .24f), Color.Transparent)), CircleShape), contentAlignment = Alignment.Center) {
                    AnimatedMascot(contentDescription = "JIRO mascot", modifier = Modifier.size(34.dp))
                }
            }

            if (messages.isEmpty()) {
                Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(Modifier.height(18.dp))
                    Box(Modifier.size(132.dp).background(Brush.radialGradient(listOf(Color(0xFF2865FF).copy(alpha = .18f), Color(0xFF183A78).copy(alpha = .08f), Color.Transparent)), CircleShape), contentAlignment = Alignment.Center) {
                        AnimatedMascot(contentDescription = "JIRO official mascot", modifier = Modifier.size(116.dp))
                    }
                    Spacer(Modifier.height(20.dp))
                    Text("Explore Jiro.", color = InsightText, fontSize = 25.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))
                    Text("Frequently asked questions", color = InsightMuted, fontSize = 12.sp)
                    Spacer(Modifier.height(16.dp))
                    faqQuestions.forEach { question ->
                        Box(Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(17.dp))
                            .background(Color(0xFF14243B).copy(alpha = .88f))
                            .border(1.dp, Color(0xFF405A80).copy(alpha = .55f), RoundedCornerShape(17.dp))
                            .clickable { askJiro(question) }.padding(horizontal = 15.dp, vertical = 13.dp)) {
                            Text(question, color = Color(0xFFDCE7F8), fontSize = 12.sp)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }
            } else {
                LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(vertical = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    items(messages) { message ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = if (message.fromUser) Arrangement.End else Arrangement.Start) {
                            Box(Modifier.widthIn(max = 300.dp).clip(RoundedCornerShape(18.dp))
                                .background(if (message.fromUser) Brush.horizontalGradient(listOf(Color(0xFF294A7A), Color(0xFF1C355A))) else Brush.horizontalGradient(listOf(Color(0xFF172943), Color(0xFF111C2D))))
                                .border(1.dp, Color(0xFF536F9A).copy(alpha = .38f), RoundedCornerShape(18.dp))
                                .padding(horizontal = 15.dp, vertical = 13.dp)) {
                                Text(message.text, color = InsightText, fontSize = 13.sp, lineHeight = 20.sp)
                            }
                        }
                    }
                    item {
                        if (isThinking) ThinkingBubble()
                    }
                }
            }

            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
                .background(Brush.horizontalGradient(listOf(Color(0xFF172943), Color(0xFF101A2D), Color(0xFF243A60))))
                .border(1.dp, Color(0xFF607DAA).copy(alpha = .62f), RoundedCornerShape(28.dp))
                .padding(start = 17.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                BasicTextField(value = input, onValueChange = { input = it }, modifier = Modifier.weight(1f),
                    textStyle = androidx.compose.ui.text.TextStyle(color = InsightText, fontSize = 13.sp),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(Color(0xFF9FC5FF)),
                    decorationBox = { inner ->
                        Box {
                            if (input.isBlank()) Text("Ask about your focus or habits...", color = InsightMuted, fontSize = 12.sp)
                            inner()
                        }
                    })
                Spacer(Modifier.width(8.dp))
                Box(Modifier.size(40.dp).clip(CircleShape).background(Brush.linearGradient(listOf(Color(0xFF527EBB), Color(0xFF294A7A)))).clickable {
                    val question = input.trim()
                    if (question.isNotEmpty() && !isThinking) {
                        askJiro(question)
                        input = ""
                    }
                }, contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send", tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }
            Spacer(Modifier.height(8.dp))
            Text("Insights are based on your recorded JIRO activity.", color = InsightMuted.copy(alpha = .72f), fontSize = 9.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
        }
    }
}
