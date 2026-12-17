package com.jiro.app.ui.navigation

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.jiro.app.R

private data class JikuTourStep(
    val title: String,
    val description: String,
    val location: String
)

@Composable
fun JikuOnboarding(onDismiss: () -> Unit) {
    val steps = remember {
        listOf(
            JikuTourStep(
                "Welcome to JIRO",
                "Hi, I'm Jiku. I'll give you a quick tour so you can find your way around JIRO.",
                "A simple guide to get started"
            ),
            JikuTourStep(
                "Focus",
                "Start a focus session, choose Pomodoro or Custom, and use Start Focus when you're ready.",
                "Bottom navigation · Focus"
            ),
            JikuTourStep(
                "Habit Track",
                "Visit Habit Track to explore your habit activity and keep track of your routine.",
                "Bottom navigation · Habit Track"
            ),
            JikuTourStep(
                "Scheduling",
                "Open Scheduling to organize the tasks and plans you want to work on.",
                "Bottom navigation · Scheduling"
            ),
            JikuTourStep(
                "Insights & FAQs",
                "Tap the mascot on the Focus screen to open Insights & FAQs. You can explore JIRO information and your recorded focus insights there.",
                "Focus screen · Insights & FAQs"
            ),
            JikuTourStep(
                "Your Profile",
                "Open Profile to edit your name and username. Account Information also shows your current Google and Facebook sign-in connection status.",
                "Bottom navigation · Profile"
            ),
            JikuTourStep(
                "Privacy & App Details",
                "Profile contains Privacy & Security Terms, About JIRO, app version, and Log Out. You can review these whenever you need.",
                "Profile · Privacy & Security / About JIRO"
            )
        )
    }
    var index by remember { mutableIntStateOf(0) }
    val step = steps[index]

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            Modifier.fillMaxWidth().padding(horizontal = 22.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF172943), Color(0xFF0B1427), Color(0xFF080D18))
                        )
                    )
                    .border(1.dp, Color(0xFF526D96).copy(alpha = .62f), RoundedCornerShape(28.dp))
                    .padding(horizontal = 22.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    painter = painterResource(R.drawable.jiro_mascot),
                    contentDescription = "Jiku mascot",
                    modifier = Modifier.size(88.dp)
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    "JIRO GUIDE",
                    color = Color(0xFF9BB8E8),
                    fontSize = 9.sp,
                    letterSpacing = 2.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(9.dp))
                Text(
                    step.title,
                    color = Color(0xFFF1F5FF),
                    fontSize = 21.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    step.description,
                    color = Color(0xFFB4C3DC),
                    fontSize = 13.sp,
                    lineHeight = 20.sp
                )
                Spacer(Modifier.height(13.dp))
                Text(
                    step.location,
                    color = Color(0xFF82AFFF),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.height(22.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    steps.indices.forEach { dot ->
                        Box(
                            Modifier.padding(horizontal = 3.dp)
                                .size(if (dot == index) 7.dp else 5.dp)
                                .clip(CircleShape)
                                .background(
                                    if (dot == index) Color(0xFF8CB8FF)
                                    else Color(0xFF52627C)
                                )
                        )
                    }
                }
                Spacer(Modifier.height(20.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Skip", color = Color(0xFF9AABC6), fontSize = 12.sp)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (index > 0) {
                            TextButton(onClick = { index-- }) {
                                Text("Back", color = Color(0xFFB4C3DC), fontSize = 12.sp)
                            }
                        }
                        Button(
                            onClick = {
                                if (index == steps.lastIndex) onDismiss() else index++
                            },
                            shape = RoundedCornerShape(22.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF2857A8),
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 22.dp, vertical = 9.dp)
                        ) {
                            Text(
                                if (index == steps.lastIndex) "Finish" else "Next",
                                fontSize = 12.sp
                            )
                        }
                    }
                }
                Text(
                    "${index + 1} / ${steps.size}",
                    color = Color(0xFF7185A6),
                    fontSize = 9.sp
                )
            }
        }
    }
}
