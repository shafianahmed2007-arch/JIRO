package com.jiro.app.ui.screens
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private val Bg=Color(0xFF101A2D)
private val White=Color(0xFFF4F6F9)
private val Muted=Color(0xFF9AAABD)
private val Track=Color(0xFF40516A)
private val Accent=Color(0xFFD5DCE5)

@Composable fun FocusScreen() {
 var pomodoro by remember { mutableStateOf(true) }
 var isBreak by remember { mutableStateOf(false) }
 var running by remember { mutableStateOf(false) }
 var customMinutes by remember { mutableIntStateOf(45) }
 var total by remember { mutableIntStateOf(1500) }
 var remaining by remember { mutableIntStateOf(1500) }
 var style by remember { mutableStateOf("Circular") }
 var showCustom by remember { mutableStateOf(false) }

 LaunchedEffect(running, remaining) {
  if (running && remaining>0) { delay(1000); remaining-=1 }
  else if (running && remaining<=0) {
   if (pomodoro && !isBreak) { isBreak=true; total=300; remaining=300 }
   else { running=false; isBreak=false; total=if(pomodoro) 1500 else customMinutes*60; remaining=total }
  }
 }
 val progress=if(total==0) 0f else remaining.toFloat()/total
 val animated by animateFloatAsState(progress,tween(650),label="timerProgress")
 if(showCustom) {
  var input by remember { mutableStateOf(customMinutes.toString()) }
  AlertDialog(onDismissRequest={showCustom=false},containerColor=Color(0xFF1B2B43),
   title={Text("Custom focus",color=White)},
   text={Column {
    Text("Set any duration in minutes",color=Muted)
    OutlinedTextField(value=input,onValueChange={input=it.filter(Char::isDigit).take(4)},singleLine=true,
     label={Text("Minutes")},colors=OutlinedTextFieldDefaults.colors(focusedTextColor=White,unfocusedTextColor=White,focusedBorderColor=Accent,unfocusedBorderColor=Muted))
   }},
   confirmButton={TextButton(onClick={val n=input.toIntOrNull(); if(n!=null && n>0){customMinutes=n;pomodoro=false;isBreak=false;total=n*60;remaining=total;running=false;showCustom=false}}){Text("Apply",color=Accent)}},
   dismissButton={TextButton(onClick={showCustom=false}){Text("Cancel",color=Muted)}})
 }
 Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF243A55),Bg,Color(0xFF080D16)))).padding(horizontal=22.dp),horizontalAlignment=Alignment.CenterHorizontally) {
  Spacer(Modifier.height(22.dp))
  Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
   Column(Modifier.weight(1f)){Text("JIRO",color=White,fontSize=13.sp,fontWeight=FontWeight.Bold,letterSpacing=3.sp);Text("FOCUS SPACE",color=Muted,fontSize=10.sp,letterSpacing=2.sp)}
   Box(Modifier.size(40.dp).background(Color(0x22FFFFFF),CircleShape).border(1.dp,Color(0x33FFFFFF),CircleShape),contentAlignment=Alignment.Center){Text("✦",color=Accent)}
  }
  Spacer(Modifier.height(25.dp))
  Column(Modifier.fillMaxWidth()){Text(if(isBreak)"Take a breath." else "Make space for focus.",color=White,fontSize=24.sp,fontWeight=FontWeight.SemiBold);Text(if(isBreak)"Your break has started." else "One task. Your full attention.",color=Muted,fontSize=13.sp)}
  Spacer(Modifier.height(18.dp))
  Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0x332D4058)).padding(4.dp)) {
   TextButton(onClick={if(!running){pomodoro=true;isBreak=false;total=1500;remaining=total}},modifier=Modifier.weight(1f),colors=ButtonDefaults.textButtonColors(containerColor=if(pomodoro)Color(0x44FFFFFF) else Color.Transparent,contentColor=White)){Text("Pomodoro · 25/5",fontSize=12.sp)}
   TextButton(onClick={showCustom=true},modifier=Modifier.weight(1f),colors=ButtonDefaults.textButtonColors(containerColor=if(!pomodoro)Color(0x44FFFFFF) else Color.Transparent,contentColor=White)){Text("Custom · ${customMinutes}m",fontSize=12.sp)}
  }
  Row(horizontalArrangement=Arrangement.spacedBy(7.dp),verticalAlignment=Alignment.CenterVertically) {
   Text("STYLE",color=Muted,fontSize=9.sp,letterSpacing=1.5.sp)
   listOf("Circular","Liquid").forEach { mode -> FilterChip(selected=style==mode,onClick={style=mode},label={Text(mode,fontSize=11.sp)},colors=FilterChipDefaults.filterChipColors(selectedContainerColor=Color(0x44FFFFFF),selectedLabelColor=White,labelColor=Muted)) }
  }
  Box(Modifier.fillMaxWidth().weight(1f).padding(vertical=12.dp),contentAlignment=Alignment.Center) {
   BoxWithConstraints(Modifier.fillMaxWidth(),contentAlignment=Alignment.Center) {
    val d=maxWidth.coerceAtMost(292.dp).coerceAtLeast(220.dp)
    if(style=="Circular") {
     Box(Modifier.size(d),contentAlignment=Alignment.Center) {
      Canvas(Modifier.fillMaxSize()) {
       val sw=10.dp.toPx()
       drawArc(Track,-90f,360f,false,style=Stroke(sw,cap=StrokeCap.Round))
       drawArc(brush=Brush.sweepGradient(listOf(Color(0xFF829CB8),Accent,Color(0xFF829CB8))),startAngle=-90f,sweepAngle=360f*animated,useCenter=false,style=Stroke(sw,cap=StrokeCap.Round))
      }
      TimerDigits(remaining,running,isBreak)
     }
    } else {
     Box(Modifier.width(d*.78f).height(d*1.08f).clip(RoundedCornerShape(42.dp)).background(Color(0x443D5C7C)).border(1.dp,Color(0x66FFFFFF),RoundedCornerShape(42.dp)),contentAlignment=Alignment.Center) {
      Box(Modifier.fillMaxWidth().fillMaxHeight(animated).align(Alignment.BottomCenter).background(Brush.verticalGradient(listOf(Color(0xFF6D8EAD),Color(0xFFB8C8D9)))))
      TimerDigits(remaining,running,isBreak)
     }
    }
   }
  }
  Button(onClick={running=!running},modifier=Modifier.fillMaxWidth().height(56.dp),shape=RoundedCornerShape(18.dp),colors=ButtonDefaults.buttonColors(containerColor=Accent,contentColor=Bg)) {
   Icon(if(running)Icons.Rounded.Pause else Icons.Rounded.PlayArrow,null);Spacer(Modifier.width(8.dp));Text(if(running)"Pause session" else "Start focus",fontWeight=FontWeight.SemiBold)
  }
  TextButton(onClick={running=false;isBreak=false;total=if(pomodoro)1500 else customMinutes*60;remaining=total}){Icon(Icons.Rounded.Refresh,null,Modifier.size(15.dp),tint=Muted);Spacer(Modifier.width(6.dp));Text("Reset session",color=Muted,fontSize=12.sp)}
  Spacer(Modifier.height(10.dp))
 }
}
@Composable private fun TimerDigits(seconds:Int,running:Boolean,isBreak:Boolean) {
 Column(horizontalAlignment=Alignment.CenterHorizontally) {
  Text(if(isBreak)"BREAK TIME" else "TIME LEFT",color=Muted,fontSize=10.sp,letterSpacing=2.sp)
  Spacer(Modifier.height(10.dp))
  Text("%02d:%02d".format(seconds/60,seconds%60),color=White,fontSize=48.sp,fontWeight=FontWeight.Light,fontFamily=FontFamily.Monospace,letterSpacing=(-1).sp)
  Spacer(Modifier.height(7.dp));Text(if(running)"Stay in the zone" else "Ready when you are",color=Muted,fontSize=12.sp)
 }
}
