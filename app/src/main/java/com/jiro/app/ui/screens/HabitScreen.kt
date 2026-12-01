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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable fun HabitScreen() {
 var goal by remember { mutableIntStateOf(2) }
 var marked by remember { mutableStateOf(false) }
 Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF243A55),Color(0xFF101A2D)))).padding(horizontal=22.dp)) {
  Spacer(Modifier.height(26.dp))
  Text("YOUR CONSISTENCY",color=Color(0xFF9AAABD),fontSize=10.sp,letterSpacing=2.sp)
  Spacer(Modifier.height(7.dp))
  Text("One habit. Real progress.",color=Color.White,fontSize=24.sp,fontWeight=FontWeight.SemiBold)
  Text("Build the ability to protect your focus.",color=Color(0xFF9AAABD),fontSize=13.sp)
  Spacer(Modifier.height(24.dp))
  Surface(color=Color(0x332D4058),shape=RoundedCornerShape(24.dp),modifier=Modifier.fillMaxWidth().border(1.dp,Color(0x33FFFFFF),RoundedCornerShape(24.dp))) {
   Column(Modifier.padding(20.dp)) {
    Row(verticalAlignment=Alignment.CenterVertically) {
     Box(Modifier.size(42.dp).background(Color(0x33FFFFFF),CircleShape),contentAlignment=Alignment.Center){Text("◷",color=Color.White,fontSize=22.sp)}
     Spacer(Modifier.width(12.dp))
     Column(Modifier.weight(1f)){Text("DAILY FOCUS",color=Color(0xFF9AAABD),fontSize=10.sp,letterSpacing=1.5.sp);Text("Stay distraction-free",color=Color.White,fontSize=16.sp,fontWeight=FontWeight.SemiBold)}
     Text(if(marked)"DONE" else "TODAY",color=Color(0xFF9AAABD),fontSize=10.sp)
    }
    Spacer(Modifier.height(24.dp))
    Text("${goal} hours",color=Color.White,fontSize=38.sp,fontWeight=FontWeight.Light)
    Text("Daily focus target",color=Color(0xFF9AAABD),fontSize=12.sp)
    Spacer(Modifier.height(18.dp))
    LinearProgressIndicator(progress={if(marked)1f else 0f},modifier=Modifier.fillMaxWidth().height(7.dp).clip(CircleShape),color=Color(0xFFD5DCE5),trackColor=Color(0x445A6D84))
    Spacer(Modifier.height(12.dp))
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(if(marked)"Daily target completed" else "Keep your focus session going",color=Color(0xFF9AAABD),fontSize=11.sp);Text(if(marked)"100%" else "0%",color=Color.White,fontSize=11.sp)}
   }
  }
  Spacer(Modifier.height(22.dp))
  Text("DAILY TARGET",color=Color(0xFF9AAABD),fontSize=10.sp,letterSpacing=1.5.sp)
  Spacer(Modifier.height(10.dp))
  Row(horizontalArrangement=Arrangement.spacedBy(9.dp)) {
   listOf(1,2,3,4).forEach { h -> Surface(onClick={goal=h;marked=false},color=if(goal==h)Color(0xFFD5DCE5) else Color(0x332D4058),shape=RoundedCornerShape(13.dp),modifier=Modifier.weight(1f).height(48.dp).border(1.dp,Color(0x33FFFFFF),RoundedCornerShape(13.dp))) {Box(contentAlignment=Alignment.Center){Text("${h}h",color=if(goal==h)Color(0xFF101A2D) else Color.White,fontWeight=FontWeight.SemiBold)}}}
  }
  Spacer(Modifier.height(20.dp))
  Surface(color=Color(0x22FFFFFF),shape=RoundedCornerShape(18.dp),modifier=Modifier.fillMaxWidth()) {Column(Modifier.padding(17.dp)){Text("YOUR RULE",color=Color(0xFF9AAABD),fontSize=10.sp,letterSpacing=1.5.sp);Spacer(Modifier.height(7.dp));Text("Keep your phone away. Let your attention do the work.",color=Color.White,fontSize=14.sp,lineHeight=21.sp)}}
  Spacer(Modifier.weight(1f))
  OutlinedButton(onClick={marked=!marked},modifier=Modifier.fillMaxWidth().height(52.dp),shape=RoundedCornerShape(16.dp),border=androidx.compose.foundation.BorderStroke(1.dp,Color(0x66FFFFFF)),colors=ButtonDefaults.outlinedButtonColors(contentColor=Color.White)){Text(if(marked)"Undo completion" else "Mark today's target complete")}
  Spacer(Modifier.height(20.dp))
 }
}
