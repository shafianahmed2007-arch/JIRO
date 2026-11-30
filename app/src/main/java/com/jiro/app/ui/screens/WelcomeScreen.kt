package com.jiro.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jiro.app.ui.theme.*

@Composable
fun WelcomeScreen(onContinue: () -> Unit) {
    Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF20283A), NavyBackground))).padding(horizontal = 28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(72.dp)); Text("JIRO", color = Color.White, fontSize = 38.sp, fontWeight = FontWeight.Light, letterSpacing = 12.sp)
        Text("A product by B Lab", color = MutedText, fontSize = 12.sp)
        Spacer(Modifier.weight(1f)); Text("Productivity with\nzero distraction.", color = Color.White, fontSize = 18.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(48.dp)); Text("Focus today,\nBuid a better tomorrow.", color = MutedText, fontSize = 13.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(46.dp))
        Button(onClick = onContinue, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(26.dp), colors = ButtonDefaults.buttonColors(containerColor = AccentGrey, contentColor = NavyBackground)) { Text("Sign Up") }
        Spacer(Modifier.height(12.dp)); OutlinedButton(onClick = onContinue, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(26.dp), colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)) { Text("Log In") }
        Spacer(Modifier.height(18.dp)); Text("or continue with", color = MutedText, fontSize = 12.sp)
        Spacer(Modifier.height(18.dp)); Row(horizontalArrangement = Arrangement.spacedBy(32.dp)) { listOf("G", "f").forEach { Text(it, color = if (it == "G") Color(0xFF4285F4) else Color(0xFF1877F2), fontSize = 22.sp, fontWeight = FontWeight.Bold) } }
        Spacer(Modifier.height(30.dp)); Text("Focus. Grow. Better You.", color = MutedText, fontSize = 11.sp); Spacer(Modifier.height(24.dp))
    }
}
