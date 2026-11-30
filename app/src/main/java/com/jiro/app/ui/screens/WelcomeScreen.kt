package com.jiro.app.ui.screens

import androidx.compose.foundation.background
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
    Column(
        modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF202A38), NavyBackground))).padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(76.dp))
        Text("JIRO", color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.Light, letterSpacing = 10.sp)
        Spacer(Modifier.height(8.dp))
        Text("A B LAB PRODUCT", color = MutedText, fontSize = 10.sp, letterSpacing = 2.sp)
        Spacer(Modifier.weight(1f))
        Text("Make space\nfor what matters.", color = Color.White, fontSize = 34.sp, lineHeight = 42.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
        Spacer(Modifier.height(14.dp))
        Text("Focus on your goals. Build better routines.\nMove forward, one day at a time.", color = MutedText, fontSize = 13.sp, lineHeight = 21.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.weight(1f))
        Button(onClick = onContinue, modifier = Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(16.dp), colors = ButtonDefaults.buttonColors(containerColor = AccentGrey, contentColor = NavyBackground)) {
            Text("Get started", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(12.dp))
        OutlinedButton(onClick = onContinue, modifier = Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(16.dp), colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White), border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF465160))) {
            Text("I already have an account", fontSize = 13.sp)
        }
        Spacer(Modifier.height(30.dp))
        Text("FOCUS  ·  GROW  ·  REPEAT", color = MutedText, fontSize = 9.sp, letterSpacing = 2.sp)
        Spacer(Modifier.height(26.dp))
    }
}