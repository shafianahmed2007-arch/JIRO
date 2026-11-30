package com.jiro.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
fun HabitScreen() {
    val repository = remember { JiroRepository() }
    val completed = remember { mutableStateMapOf<Int, Boolean>() }
    val done = completed.values.count { it }

    Column(Modifier.fillMaxSize().background(NavyBackground).padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(18.dp)); Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Column { Text("Habit Tracker", color = Color.White, fontSize = 20.sp); Text("Small steps. Big changes.", color = MutedText, fontSize = 12.sp) }; Text("▥", color = AccentGrey) }
        Spacer(Modifier.height(24.dp)); Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) { Column { Text("🔥", fontSize = 22.sp); Text("7", color = Color.White, fontSize = 28.sp) }; Text("↑ +1", color = MutedText, fontSize = 12.sp) }
        Text("Day streak", color = MutedText, fontSize = 11.sp)
        Spacer(Modifier.height(18.dp)); Row(Modifier.fillMaxWidth().height(150.dp).padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) { val heights = listOf(56, 88, 76, 64, 92, 126, 140); heights.forEachIndexed { i, h -> Column(horizontalAlignment = Alignment.CenterHorizontally) { Box(Modifier.width(24.dp).height(h.dp).background(if (i == 6) WarmAccent else AccentGrey.copy(alpha = 0.55f), RoundedCornerShape(4.dp))); Spacer(Modifier.height(8.dp)); Text(listOf("Mon","Tue","Wed","Thu","Fri","Sat","Sun")[i], color = MutedText, fontSize = 9.sp) } } }
        Spacer(Modifier.height(18.dp)); Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text("Today's Habits", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold); Text("$done/3", color = AccentGrey, fontSize = 14.sp) }
        Spacer(Modifier.height(10.dp))
        repository.habits.forEach { habit ->
            val isDone = completed[habit.id] == true
            Surface(onClick = { completed[habit.id] = !isDone }, color = CardGrey, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(20.dp).border(1.dp, if (isDone) WarmAccent else MutedText, CircleShape).background(if (isDone) WarmAccent else Color.Transparent, CircleShape)); Spacer(Modifier.width(12.dp)); Text(habit.icon, fontSize = 16.sp); Spacer(Modifier.width(10.dp)); Text(habit.title, color = if (isDone) MutedText else Color.White, fontSize = 13.sp) }
            }
        }
        Spacer(Modifier.height(10.dp)); Surface(onClick = {}, color = CardGrey.copy(alpha = 0.55f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) { Text("＋  Add Habit", modifier = Modifier.padding(14.dp), color = Color.White, fontSize = 13.sp) }
    }
}
