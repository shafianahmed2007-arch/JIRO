package com.jiro.app.ui.screens

import androidx.compose.foundation.background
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
    val enabled = remember { mutableStateMapOf<Int, Boolean>() }

    Column(Modifier.fillMaxSize().background(NavyBackground).padding(horizontal = 22.dp)) {
        Spacer(Modifier.height(26.dp))
        Text("PLANNER", color = MutedText, fontSize = 10.sp, letterSpacing = 2.sp)
        Spacer(Modifier.height(7.dp))
        Text("Plan your day.", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(5.dp))
        Text("Give your priorities a place.", color = MutedText, fontSize = 13.sp)
        Spacer(Modifier.height(26.dp))
        Surface(color = CardGrey, shape = RoundedCornerShape(17.dp), modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth().padding(vertical = 16.dp, horizontal = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                listOf("MON" to "24", "TUE" to "25", "WED" to "26", "THU" to "27", "FRI" to "28").forEachIndexed { index, pair ->
                    val selected = index == 2
                    Column(Modifier.background(if (selected) AccentGrey else Color.Transparent, RoundedCornerShape(12.dp)).padding(horizontal = 9.dp, vertical = 9.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(pair.first, color = if (selected) NavyBackground else MutedText, fontSize = 9.sp)
                        Spacer(Modifier.height(5.dp))
                        Text(pair.second, color = if (selected) NavyBackground else Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        Spacer(Modifier.height(27.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Your schedule", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text("${repository.schedules.size} PLANNED", color = MutedText, fontSize = 9.sp, letterSpacing = 1.sp)
        }
        Spacer(Modifier.height(13.dp))
        repository.schedules.forEachIndexed { index, schedule ->
            val isEnabled = enabled[schedule.id] ?: true
            Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(9.dp).background(if (isEnabled) AccentGrey else Color(0xFF566170), CircleShape))
                    if (index != repository.schedules.lastIndex) Box(Modifier.width(1.dp).height(48.dp).background(Color(0xFF394451)))
                }
                Spacer(Modifier.width(15.dp))
                Surface(color = CardGrey, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f)) {
                    Row(Modifier.padding(horizontal = 14.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(schedule.title, color = if (isEnabled) Color.White else MutedText, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            Spacer(Modifier.height(5.dp))
                            Text(schedule.time, color = MutedText, fontSize = 11.sp)
                        }
                        Switch(checked = isEnabled, onCheckedChange = { enabled[schedule.id] = it }, colors = SwitchDefaults.colors(checkedThumbColor = NavyBackground, checkedTrackColor = AccentGrey))
                    }
                }
            }
        }
        Spacer(Modifier.height(15.dp))
        OutlinedButton(onClick = { }, modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(14.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF465160)), colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentGrey)) {
            Text("+   Add schedule", fontSize = 13.sp)
        }
        Spacer(Modifier.weight(1f))
        Text("Make time for what matters.", color = MutedText, fontSize = 12.sp, modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 20.dp))
    }
}