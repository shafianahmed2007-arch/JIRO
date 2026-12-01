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

@Composable fun WelcomeScreen(onContinue:()->Unit) {
 Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF263E5B),Color(0xFF101A2D),Color(0xFF080D16)))).padding(horizontal=28.dp),horizontalAlignment=Alignment.CenterHorizontally) {
  Spacer(Modifier.height(82.dp))
  Text("JIRO",color=Color.White,fontSize=38.sp,fontWeight=FontWeight.Light,letterSpacing=10.sp)
  Spacer(Modifier.height(8.dp))
  Text("A product by B - Lab",color=Color(0xFFB7C3D2),fontSize=11.sp,letterSpacing=1.5.sp)
  Spacer(Modifier.weight(1f))
  Text("Focus without\ndistraction.",color=Color.White,fontSize=34.sp,lineHeight=42.sp,fontWeight=FontWeight.Medium,textAlign=TextAlign.Center)
  Spacer(Modifier.height(13.dp))
  Text("Make room for what matters.\nBuild focus, one session at a time.",color=Color(0xFF9AAABD),fontSize=13.sp,lineHeight=21.sp,textAlign=TextAlign.Center)
  Spacer(Modifier.weight(1f))
  Button(onClick=onContinue,modifier=Modifier.fillMaxWidth().height(54.dp),shape=RoundedCornerShape(17.dp),colors=ButtonDefaults.buttonColors(containerColor=Color(0xFFD5DCE5),contentColor=Color(0xFF101A2D))){Text("Continue with Google",fontSize=14.sp,fontWeight=FontWeight.SemiBold)}
  Spacer(Modifier.height(11.dp))
  OutlinedButton(onClick=onContinue,modifier=Modifier.fillMaxWidth().height(54.dp),shape=RoundedCornerShape(17.dp),border=androidx.compose.foundation.BorderStroke(1.dp,Color(0x66FFFFFF)),colors=ButtonDefaults.outlinedButtonColors(contentColor=Color.White)){Text("Continue with Facebook",fontSize=13.sp)}
  Spacer(Modifier.height(11.dp))
  TextButton(onClick=onContinue){Text("Continue with email",color=Color(0xFFB7C3D2),fontSize=13.sp)}
  Spacer(Modifier.height(26.dp))
  Text("FOCUS  ·  GROW  ·  REPEAT",color=Color(0xFF8293A8),fontSize=9.sp,letterSpacing=2.sp)
  Spacer(Modifier.height(25.dp))
 }
}
