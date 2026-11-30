package com.jiro.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jiro.app.data.repository.JiroRepository
import com.jiro.app.ui.theme.*

@Composable
fun ScheduleScreen() {
    val repository = remember { JiroRepository() }
    val enabled = remember { mutableStateMapOf(1 to true) }

    Column(Modifier.fillMaxSize().background(NavyBackground).padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(18.dp)); Text("Scheduling", color = Color.White, fontSize = 20.sp); Text("Plan ahead. Stay consistent.", color = MutedText, fontSize = 12.sp)
        Spacer(Modifier.height(24.dp)); Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { listOf("Mon\n21","Tue\n22","Wed\n23","Thu\n24","Fri\n25").forEachIndexed { i, day -> Surface(shape = RoundedCornerShape(12.dp), color = if (i == 2) AccentGrey else CardGrey, modifier = Modifier.size(54.dp)) { Column(Modifier.fillMaxSize(), Arrangement.Center, Alignment.CenterHorizontally) { Text(day, color = if (i == 2) NavyBackground else MutedText, textAlign = androidx.compose.ui.text.style.TextAlign.Center, fontSize = 12.sp) } } } }
        Spacer(Modifier.height(18.dp)); Surface(color = CardGrey, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) { Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(10.dp).background(WarmAccent, CircleShape)); Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text("Study Session", color = Color.White, fontSize = 14.sp); Text("3:00 PM – 5:00 PM", color = MutedText, fontSize = 11.sp) }; Switch(checked = enabled[1] != false, onCheckedChange = { enabled[1] = it }, colors = SwitchDefaults.colors(checkedTrackColor = WarmAccent)) } }
        Spacer(Modifier.height(12.dp)); OutlinedButton(onClick = {}, modifier = Modifier.fillMaxWidth().height(44.dp), shape = RoundedCornerShape(12.dp), border = androidx.compose.foundation.BorderStroke(1.dp, CardGrey)) { Text("＋  Add Schedule", color = Color.White) }
        Spacer(Modifier.height(24.dp)); Text("Upcoming", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        repository.schedules.drop(1).forEach { schedule -> Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(10.dp).background(WarmAccent, CircleShape)); Spacer(Modifier.width(12.dp)); Column { Text(schedule.title, color = Color.White, fontSize = 13.sp); Text(schedule.time, color = MutedText, fontSize = 11.sp) } } }
        Spacer(Modifier.weight(1f)); Text("A focused mind\nbuilds a greater future.", color = MutedText, fontSize = 12.sp, modifier = Modifier.padding(bottom = 18.dp))
    }
}
