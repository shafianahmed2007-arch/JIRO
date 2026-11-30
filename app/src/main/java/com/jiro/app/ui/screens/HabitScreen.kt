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
fun HabitScreen() {
    val repository = remember { JiroRepository() }
    val completed = remember { mutableStateMapOf<Int, Boolean>() }
    val done = repository.habits.count { completed[it.id] == true }
    val total = repository.habits.size
    val progress = if (total == 0) 0f else done.toFloat() / total

    Column(Modifier.fillMaxSize().background(NavyBackground).padding(horizontal = 22.dp)) {
        Spacer(Modifier.height(26.dp))
        Text("YOUR ROUTINE", color = MutedText, fontSize = 10.sp, letterSpacing = 2.sp)
        Spacer(Modifier.height(7.dp))
        Text("Build consistency.", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(5.dp))
        Text("Small actions, repeated daily.", color = MutedText, fontSize = 13.sp)
        Spacer(Modifier.height(24.dp))
        Surface(color = CardGrey, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("TODAY'S PROGRESS", color = MutedText, fontSize = 10.sp, letterSpacing = 1.5.sp)
                        Spacer(Modifier.height(7.dp))
                        Text("$done of $total completed", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Text("${(progress * 100).toInt()}%", color = AccentGrey, fontSize = 23.sp, fontWeight = FontWeight.Medium)
                }
                Spacer(Modifier.height(16.dp))
                LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(6.dp), color = AccentGrey, trackColor = Color(0xFF3A4553))
            }
        }
        Spacer(Modifier.height(28.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Daily habits", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text("$done/$total", color = MutedText, fontSize = 12.sp)
        }
        Spacer(Modifier.height(12.dp))
        repository.habits.forEach { habit ->
            val checked = completed[habit.id] == true
            Surface(onClick = { completed[habit.id] = !checked }, color = if (checked) Color(0xFF26313C) else CardGrey, shape = RoundedCornerShape(15.dp), modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                Row(Modifier.padding(horizontal = 15.dp, vertical = 17.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(habit.icon, fontSize = 19.sp)
                    Spacer(Modifier.width(13.dp))
                    Text(habit.title, modifier = Modifier.weight(1f), color = if (checked) MutedText else Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    Box(Modifier.size(23.dp).border(1.dp, if (checked) AccentGrey else Color(0xFF697584), CircleShape).background(if (checked) AccentGrey else Color.Transparent, CircleShape), contentAlignment = Alignment.Center) {
                        if (checked) Text("✓", color = NavyBackground, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        OutlinedButton(onClick = { }, modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(14.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF465160)), colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentGrey)) {
            Text("+   Add a habit", fontSize = 13.sp)
        }
        Spacer(Modifier.weight(1f))
        Text("Consistency beats intensity.", color = MutedText, fontSize = 12.sp, modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 20.dp))
    }
}